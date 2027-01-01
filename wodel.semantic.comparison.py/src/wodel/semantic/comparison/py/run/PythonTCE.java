package wodel.semantic.comparison.py.run;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import java.util.Comparator;
import java.util.concurrent.TimeUnit;

/**
 * Trivial compiler equivalence for one Python module. Java controls compilation,
 * checks and normalizes the artifacts, and compares their complete contents.
 * CPython only compiles the input. No seed or mutant module is imported.
 */
public final class PythonTCE {
    private static final int HEADER_SIZE = 16;
    private static final String MODULE = "program.py";
    private final String executable;
    private final long timeoutMillis;

    public PythonTCE() {
        this(defaultInterpreter(), Duration.ofSeconds(30));
    }

    /** The executable is one path or command name, without extra arguments. */
    public PythonTCE(String executable, Duration timeout) {
        if (executable == null || executable.isBlank() || timeout.toMillis() < 1) {
            throw new IllegalArgumentException("Expected a Python executable and a positive timeout.");
        }
        this.executable = executable;
        this.timeoutMillis = timeout.toMillis();
    }

    private static String defaultInterpreter() {
        String configured = System.getProperty("wodel.python.executable");
        if (configured == null || configured.isBlank()) configured = System.getenv("WODEL_PYTHON");
        if (configured != null && !configured.isBlank()) return configured;
        return java.io.File.separatorChar == '\\' ? "python" : "python3";
    }

    /** An exception means that no TCE decision was possible. */
    public boolean equivalent(Path seed, Path mutant) throws IOException, InterruptedException {
        byte[] left = compile(Files.readAllBytes(seed));
        byte[] right = compile(Files.readAllBytes(mutant));
        return Arrays.equals(left, right);
    }

    /**
     * Return a normalized CPython comparison artifact. Never install it as a .pyc.
     * Raw source bytes preserve Python encoding declarations for original files.
     */
    public byte[] compile(byte[] source) throws IOException, InterruptedException {
        if (Thread.currentThread().isInterrupted()) {
            throw new InterruptedException("TCE compilation cancelled");
        }
        try (Workspace work = new Workspace(Files.createTempDirectory("wodel-python-tce-"))) {
            Path dir = work.directory();
            Path log = dir.resolve("compiler.log");
            Files.write(dir.resolve(MODULE), source);

            // The common virtual filename keeps the temporary location out of
            // all code objects, including nested functions and comprehensions.
            Process compiler = new ProcessBuilder(executable, "-I", "-S", "-B",
                    "-X", "no_debug_ranges", "-m", "compileall", "-q", "-f", "-b",
                    "-o", "0", "--invalidation-mode", "timestamp", "-d", "wodel", MODULE)
                    .directory(dir.toFile()).redirectErrorStream(true)
                    .redirectOutput(log.toFile()).start();
            try {
                compiler.getOutputStream().close();
                if (!compiler.waitFor(timeoutMillis, TimeUnit.MILLISECONDS)) {
                    throw new IOException("CPython compilation timed out after " + timeoutMillis + " ms");
                }
                if (compiler.exitValue() != 0) {
                    throw new IOException("CPython compileall exited with " + compiler.exitValue()
                            + ": " + diagnostic(log));
                }
            } finally {
                if (compiler.isAlive()) {
                    compiler.destroyForcibly();
                    compiler.waitFor(5, TimeUnit.SECONDS);
                }
            }

            byte[] pyc = Files.readAllBytes(dir.resolve(MODULE + "c"));
            // PEP 552 timestamp layout. Require a CPython file marker, zero
            // flags and a marshalled code object ('c', optionally flagged).
            if (pyc.length <= HEADER_SIZE || pyc[2] != 13 || pyc[3] != 10
                    || (pyc[4] | pyc[5] | pyc[6] | pyc[7]) != 0
                    || (pyc[HEADER_SIZE] & 0x7f) != 'c') {
                throw new IOException("Unexpected CPython bytecode format");
            }
            // Ignore only mtime and source length. Retain the magic number,
            // constants, names, flags, nested code, line and exception tables.
            Arrays.fill(pyc, 8, HEADER_SIZE, (byte) 0);
            return pyc;
        }
    }

    private static String diagnostic(Path log) throws IOException {
        try (var stream = Files.newInputStream(log)) {
            return new String(stream.readNBytes(2048), StandardCharsets.UTF_8).strip();
        }
    }

    private record Workspace(Path directory) implements AutoCloseable {
        @Override public void close() throws IOException {
            // Close the directory stream before deleting files on Windows.
            java.util.List<Path> paths;
            try (var entries = Files.walk(directory)) {
                paths = entries.sorted(Comparator.reverseOrder()).toList();
            }
            for (Path path : paths) Files.deleteIfExists(path);
        }
    }

    public static void main(String[] args) {
        if (args.length != 2) {
            System.err.println("Usage: PythonTCE seed.py mutant.py");
            System.exit(2);
        }
        try {
            boolean same = new PythonTCE().equivalent(Path.of(args[0]), Path.of(args[1]));
            System.out.println(same ? "TCE_MATCH" : "TCE_DIFFERENT");
            if (!same) System.exit(1);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            System.err.println("NOT_PROCESSED: interrupted");
            System.exit(2);
        } catch (IOException | RuntimeException ex) {
            System.err.println("NOT_PROCESSED: " + ex.getMessage());
            System.exit(2);
        }
    }
}
