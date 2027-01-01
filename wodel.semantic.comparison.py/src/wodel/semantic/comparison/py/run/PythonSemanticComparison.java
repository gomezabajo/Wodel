package wodel.semantic.comparison.py.run;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import org.eclipse.core.resources.IProject;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.jdt.core.JavaCore;

import wodel.project.builder.WodelNature;
import wodel.semantic.comparison.run.SemanticComparison;
import wodel.utils.manager.ModelManager;
import wodel.utils.manager.Py2Code;

/** Eclipse extension for the Python AST metamodel used by Wodel-Test. */
public final class PythonSemanticComparison extends SemanticComparison {
    private static final String NS_URI = "http://www.python.org/pythonast/3.14";
    private static final System.Logger LOG =
            System.getLogger(PythonSemanticComparison.class.getName());

    private final PythonTCE compiler = new PythonTCE();
    private byte[] lastSeedSource;

    @Override public String getName() {
        return "Python program semantic comparison (TCE)";
    }

    @Override public String getURI() {
        return NS_URI;
    }

    /**
     * Wodel-Test passes the seed and mutant model paths. A failed compilation
     * never discards a mutant. Only a completed TCE pair sets processed[0].
     */
    @Override
    public synchronized boolean doCompare(List<String> metamodels, String model1, String model2,
            IProject project, boolean[] processed, Class<?> cls) {
        if (processed == null || processed.length == 0) return false;
        processed[0] = false;
        if (model1 == null || model2 == null || Thread.currentThread().isInterrupted()) {
            return false;
        }
        try {
            if (model1.endsWith(".py") && model2.endsWith(".py")) {
                Path first = sourcePath(model1, project);
                Path second = sourcePath(model2, project);
                return applyTCE(first.toString(), Files.readAllBytes(first),
                        Files.readAllBytes(second), processed);
            }

            List<EPackage> packages = cls == null
                    ? ModelManager.loadMetaModels(metamodels)
                    : ModelManager.loadMetaModels(metamodels, cls);
            if (packages == null || packages.stream().noneMatch(p -> NS_URI.equals(p.getNsURI()))) {
                throw new IOException("Missing Wodel Python AST metamodel " + NS_URI);
            }

            // Each load owns its resource. Closing the first also works if the second fails.
            try (Loaded first = load(packages, model1); Loaded second = load(packages, model2)) {
                if (project != null && project.hasNature(JavaCore.NATURE_ID)
                        && project.hasNature(WodelNature.NATURE_ID)) {
                    // Preserve JavaSemanticComparison's designer-side syntactic comparison.
                    return ModelManager.compareModels(first.resource(), second.resource());
                }

                String left = render(first.root());
                String right = render(second.root());
                if (left.equals(right) && !EcoreUtil.equals(first.root(), second.root())) {
                    // A change which disappeared during rendering is not evidence of TCE.
                    throw new IOException("Distinct models produced identical Python text");
                }

                // Prefer the actual system under test for a data/model/<seed>.model.
                // Never substitute an original .py for an Output*.model under data/out.
                byte[] seed = originalOrRendered(project, model1, left);
                byte[] mutant = originalOrRendered(project, model2, right);
                return applyTCE(model1, seed, mutant, processed);
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (Exception ex) {
            LOG.log(System.Logger.Level.WARNING, "TCE skipped " + model1 + " / " + model2
                    + " (" + ex.getClass().getSimpleName() + "): " + ex.getMessage());
        }
        processed[0] = false;
        return false;
    }

    private boolean applyTCE(String path, byte[] seed, byte[] mutant, boolean[] processed)
            throws IOException, InterruptedException {
        // Equality of the path alone would reuse stale code after editing a seed.
        byte[] left;
        if (path.equals(getSeedPath()) && Arrays.equals(lastSeedSource, seed)
                && getSeedCompiled() instanceof byte[] cached && cached.length > 16) {
            left = cached;
        } else {
            left = compiler.compile(seed);
            setSeedPath(path);
            setSeedCompiled(left);
            lastSeedSource = seed;
        }
        byte[] right = compiler.compile(mutant);
        processed[0] = true;
        return Arrays.equals(left, right);
    }

    private static Path sourcePath(String file, IProject project) {
        if (file.startsWith("file:")) return Path.of(java.net.URI.create(file));
        Path path = Path.of(file);
        if (!path.isAbsolute() && project != null && project.getLocation() != null) {
            path = project.getLocation().toFile().toPath().resolve(path);
        }
        return path.toAbsolutePath().normalize();
    }

    private static byte[] originalOrRendered(IProject project, String model, String rendered)
            throws IOException {
        String name = model.replace('\\', '/');
        if (project != null && project.getLocation() != null && name.endsWith(".model")
                && name.matches("(?:.*/)?data/model/[^/]+[.]model")) {
            String base = name.substring(name.lastIndexOf('/') + 1, name.length() - ".model".length());
            Path root = project.getLocation().toFile().toPath();
            Path match = null;
            for (String folder : List.of("", "src", "data/model")) {
                Path candidate = root.resolve(folder).resolve(base + ".py");
                if (!Files.isRegularFile(candidate)) continue;
                if (match != null && !Files.isSameFile(match, candidate)) {
                    throw new IOException("Multiple source files for " + model);
                }
                match = candidate;
            }
            if (match != null) return Files.readAllBytes(match);
        }
        return rendered.getBytes(StandardCharsets.UTF_8);
    }

    private static String render(EObject root) throws IOException {
        String text = Py2Code.toPython(root);
        // Py2Code may use comment placeholders for unimplemented AST nodes.
        if (text == null || text.isBlank() || text.contains("# TODO:") || text.contains("#<")) {
            throw new IOException("Incomplete Python rendering from Py2Code");
        }
        return text;
    }

    private static Loaded load(List<EPackage> packages, String path) throws Exception {
        Resource model = ModelManager.loadModel(packages, path);
        if (model == null) throw new IOException("Cannot load " + path);
        try {
            if (!model.getErrors().isEmpty() || model.getContents().size() != 1) {
                throw new IOException("Expected one Python module in " + path);
            }
            EObject root = ModelManager.getRoot(model);
            if (root == null || !NS_URI.equals(root.eClass().getEPackage().getNsURI())
                    || !"Module".equals(root.eClass().getName())) {
                throw new IOException("Expected a pyast:Module root in " + path);
            }
            return new Loaded(model, root);
        } catch (IOException | RuntimeException ex) {
            model.unload();
            throw ex;
        }
    }

    private record Loaded(Resource resource, EObject root) implements AutoCloseable {
        @Override public void close() {
            resource.unload();
        }
    }
}
