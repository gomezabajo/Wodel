package wodel.semantic.validation.py.run;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import org.eclipse.core.resources.IProject;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.util.Diagnostician;
import org.eclipse.emf.ecore.util.EObjectValidator;

import wodel.semantic.validation.run.SemanticValidation;
import wodel.utils.manager.ModelManager;
import wodel.utils.manager.Py2Code;

/**
 * Wodel validation of one Python mutant. Uses CPython's compiler without
 * importing the module, running it, or replacing any file in the project.
 */
public final class PythonSemanticValidation extends SemanticValidation {
    private static final String NS_URI = "http://www.python.org/pythonast/3.14";
    private static final System.Logger LOG =
            System.getLogger(PythonSemanticValidation.class.getName());
    private static final Pattern COMPILER_ERROR = Pattern.compile(
            "(?m)^(?:Sorry: )?(?:SyntaxError|IndentationError|TabError):");
    
    private static final Pattern WINDOWS_DRIVE_PATH =
            Pattern.compile("^/[A-Za-z]:[/\\\\]");

    public enum Status { VALID, INVALID, NOT_CHECKED }
    public record Result(Status status, String diagnostic) {}

    private final String executable;
    private final long timeoutMillis;

    /** Public no-argument constructor required by Eclipse and Wodel. */
    public PythonSemanticValidation() {
        this(defaultInterpreter(), Duration.ofSeconds(30));
    }

    public PythonSemanticValidation(String executable, Duration timeout) {
        if (executable == null || executable.isBlank() || timeout.toMillis() < 1) {
            throw new IllegalArgumentException("Expected a Python executable and a positive timeout.");
        }
        this.executable = executable;
        this.timeoutMillis = timeout.toMillis();
    }

    private static String defaultInterpreter() {
        String value = System.getProperty("wodel.python.executable");
        if (value == null || value.isBlank()) value = System.getenv("WODEL_PYTHON");
        if (value != null && !value.isBlank()) return value;
        return java.io.File.separatorChar == '\\' ? "python" : "python3";
    }

    @Override public String getName() {
        return "Python program semantic validation";
    }

    @Override public String getURI() {
        return NS_URI;
    }

    /**
     * Wodel may delete a mutant on false. Only a diagnosed invalid candidate
     * warrants false. An unavailable check has no boolean verdict.
     * @throws IllegalStateException if the validation could not be completed
     */
    @Override
    public boolean isValid(String metamodel, String seed, String model,
            Class<?> cls, IProject project) {
        Result result = check(metamodel, model, cls, project);
        String label = "Python validation [" + model + ", seed " + seed + "] ";
        if (result.status() == Status.NOT_CHECKED) {
            throw new IllegalStateException(label + "not checked: " + result.diagnostic());
        }
        if (!result.diagnostic().isBlank()) {
            LOG.log(result.status() == Status.INVALID ? System.Logger.Level.ERROR
                    : System.Logger.Level.WARNING, label + result.diagnostic());
        }
        return result.status() == Status.VALID;
    }

    /** Accept a Wodel .model or an existing .py file. Only the mutant is read. */
    public Result check(String metamodel, String model, Class<?> cls, IProject project) {
        if (model == null || model.isBlank()) return unavailable("Missing mutant path");
        if (Thread.currentThread().isInterrupted()) return unavailable("Interrupted");
        try {
            String path = localPath(model, project);
            if (path.endsWith(".py")) {
                return checkBytes(Files.readAllBytes(Path.of(path)));
            }
            if (metamodel == null || metamodel.isBlank()) {
                return unavailable("A Python metamodel is required for an EMF resource");
            }
            String ecore = localPath(metamodel, project);
            List<EPackage> packages = cls == null
                    ? ModelManager.loadMetaModel(ecore)
                    : ModelManager.loadMetaModel(ecore, cls);
            if (packages == null || packages.stream().noneMatch(p -> NS_URI.equals(p.getNsURI()))) {
                return unavailable("Expected a metamodel with namespace " + NS_URI);
            }

            Resource resource = ModelManager.loadModel(packages, path);
            if (resource == null) return unavailable("Could not load " + path);
            try {
                return checkResource(resource);
            } finally {
                resource.unload();
            }
        } catch (Exception ex) {
            return failure(ex);
        }
    }

    private static String localPath(String input, IProject project) {

        if (input.startsWith("file:")) {
            return Path.of(URI.create(input)).toString();
        }

        if (input.startsWith("platform:")) {
            return input;
        }

        // Remove the additional leading slash before
        // an absolute Windows drive path.
        if (java.io.File.separatorChar == '\\'
                && WINDOWS_DRIVE_PATH.matcher(input).lookingAt()) {

            return Path.of(input.substring(1))
                    .toString()
                    .replace('\\', '/');
        }

        if (project != null
                && project.getLocation() != null
                && !Path.of(input).isAbsolute()) {

            Path local = project.getLocation()
                    .toFile()
                    .toPath()
                    .resolve(input)
                    .normalize();

            if (input.endsWith(".py") || Files.isRegularFile(local)) {
                return local.toString();
            }
        }

        return input;
    }

    /** The caller retains ownership of an in-memory resource. */
    public Result checkResource(Resource resource) {
        if (resource == null) return unavailable("No resource supplied");
        try {
            if (!resource.getErrors().isEmpty()) {
                return unavailable("EMF load error: " + resource.getErrors().get(0).getMessage());
            }
            if (resource.getContents().size() != 1) {
                return invalid("Expected exactly one module root");
            }
            EObject root = ModelManager.getRoot(resource);
            if (root == null || !NS_URI.equals(root.eClass().getEPackage().getNsURI())
                    || !"Module".equals(root.eClass().getName())) {
                return unavailable("Expected a pyast:Module from " + NS_URI);
            }

            Diagnostic diagnostic = Diagnostician.INSTANCE.validate(root);
            if (diagnostic.getSeverity() == Diagnostic.CANCEL) return unavailable("EMF cancelled");
            Diagnostic error = firstError(diagnostic);
            if (error != null) return invalid(error.getMessage());

            String source = Py2Code.toPython(root);
            if (source == null || (source.isBlank() && !root.eContents().isEmpty())) {
                return unavailable("Py2Code returned no source for a nonempty module");
            }
            // The Wodel renderer emits comments for nodes it cannot convert.
            // Compiling a comment alone would falsely validate a lost statement.
            if (hasPlaceholder(source)) {
                return unavailable("Py2Code emitted a placeholder for an unsupported AST node");
            }
            return checkSource(source);
        } catch (RuntimeException ex) {
            return failure(ex);
        }
    }

    private static Diagnostic firstError(Diagnostic diagnostic) {
        if (diagnostic.getSeverity() != Diagnostic.ERROR) return null;
        if (!diagnostic.getChildren().isEmpty()) {
            for (Diagnostic child : diagnostic.getChildren()) {
                Diagnostic error = firstError(child);
                if (error != null) return error;
            }
            return null;
        }

        // Code2Py represents None by leaving Constant.value unset. Py2Code
        // explicitly renders that case as None. Keep all other EMF errors.
        List<?> data = diagnostic.getData();
        if (EObjectValidator.DIAGNOSTIC_SOURCE.equals(diagnostic.getSource())
                && diagnostic.getCode() == EObjectValidator.EOBJECT__EVERY_MULTIPCITY_CONFORMS
                && data.size() >= 2 && data.get(0) instanceof EObject node
                && data.get(1) instanceof EAttribute attribute
                && "Constant".equals(node.eClass().getName())
                && "value".equals(attribute.getName()) && node.eGet(attribute) == null) {
            return null;
        }
        return diagnostic;
    }

    // Py2Code uses escaped double-quoted strings. Ignore markers inside them.
    private static boolean hasPlaceholder(String source) {
        boolean quoted = false;
        for (int i = 0; i < source.length(); i++) {
            char c = source.charAt(i);
            if (quoted && c == '\\') {
                i++;
            } else if (c == '"') {
                quoted = !quoted;
            } else if (!quoted && c == '#' &&
                    (source.startsWith("# TODO:", i) || source.startsWith("#<", i))) {
                return true;
            }
        }
        return false;
    }

    /** Compile generated UTF-8 module text. An empty Python module is legal. */
    public Result checkSource(String source) {
        if (source == null) return unavailable("No Python source supplied");
        return checkBytes(source.getBytes(StandardCharsets.UTF_8));
    }

    private Result checkBytes(byte[] source) {
        if (Thread.currentThread().isInterrupted()) return unavailable("Interrupted");
        try (Scratch scratch = new Scratch(Files.createTempDirectory("wodel-py-validate-"))) {
            Path dir = scratch.directory();
            Path log = dir.resolve("compiler.log");
            Files.write(dir.resolve("mutant.py"), source);

            // No shell and no import of the candidate. Keep compiler warnings.
            Process compiler = new ProcessBuilder(executable, "-I", "-S", "-B", "-X", "utf8",
                    "-W", "default", "-m", "py_compile", "mutant.py")
                    .directory(dir.toFile()).redirectErrorStream(true)
                    .redirectOutput(log.toFile()).start();
            try {
                compiler.getOutputStream().close();
                if (!compiler.waitFor(timeoutMillis, TimeUnit.MILLISECONDS)) {
                    return unavailable("Compilation timed out after " + timeoutMillis + " ms");
                }
            } finally {
                if (compiler.isAlive()) {
                    compiler.destroyForcibly();
                    compiler.waitFor(5, TimeUnit.SECONDS);
                }
            }

            String message;
            try (var stream = Files.newInputStream(log)) {
                message = new String(stream.readNBytes(32768), StandardCharsets.UTF_8).strip();
            }
            if (compiler.exitValue() != 0) {
                if (COMPILER_ERROR.matcher(message).find()) return invalid(message);
                return unavailable("CPython exited with " + compiler.exitValue() + ": " + message);
            }
            // A successful launcher must have produced the expected module artifact.
            try (var files = Files.newDirectoryStream(dir.resolve("__pycache__"), "mutant.*.pyc")) {
                for (Path file : files) {
                    if (Files.isRegularFile(file) && Files.size(file) > 16) {
                        return new Result(Status.VALID, message);
                    }
                }
            }
            return unavailable("CPython produced no compiled module");
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return unavailable("Compilation interrupted");
        } catch (IOException | RuntimeException ex) {
            return failure(ex);
        }
    }

    private static Result invalid(String reason) {
        return new Result(Status.INVALID, reason);
    }

    private static Result unavailable(String reason) {
        return new Result(Status.NOT_CHECKED, reason);
    }

    private static Result failure(Exception ex) {
        return unavailable(ex.getClass().getSimpleName() + ": " + ex.getMessage());
    }

    private record Scratch(Path directory) implements AutoCloseable {
        @Override public void close() throws IOException {
            List<Path> paths;
            try (var files = Files.walk(directory)) {
                paths = files.sorted(Comparator.reverseOrder()).toList();
            }
            for (Path path : paths) Files.deleteIfExists(path);
        }
    }
}
