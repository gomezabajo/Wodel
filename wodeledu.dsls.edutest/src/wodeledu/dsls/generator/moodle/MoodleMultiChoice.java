package wodeledu.dsls.generator.moodle;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Moodle fragments for MultiChoiceText and MultiChoiceEmendation.
 * No generated code is run. Read UTF-8 .py sources before Pygments or
 * HTML normalization can change indentation or insert page-wide CSS.
 */
public final class MoodleMultiChoice {
    private MoodleMultiChoice() {}

    // Independent of the Moodle retry penalty. Set to false for zero-credit
    // distractors in checkbox items, in which case ticking all earns full credit.
    private static final boolean BALANCE_CHECKBOX_FRACTIONS = true;

    private static final String MONO =
        "font-family:Consolas,'Liberation Mono',monospace;font-size:0.94rem;line-height:1.55;";
    private static final String PANEL =
        "margin:0.35em 0 0.6em;padding:0.7em 0.95em;max-width:100%;box-sizing:border-box;"
      + "background:#f6f8fb;color:#17263d;border:1px solid #d6deea;border-radius:6px;"
      + "white-space:pre;overflow-x:auto;tab-size:4;";
    private static final Pattern SYNTAX = Pattern.compile(
        "#.*|\"(?:\\\\.|[^\"\\\\])*\"|'(?:\\\\.|[^'\\\\])*'"
      + "|\\b(?:def|return|if|else|elif|for|in|while|and|or|not|is|from|import|as|class|"
      + "pass|continue|break|try|except|raise|with|yield|lambda|True|False|None)\\b"
      + "|\\b[0-9]+(?:\\.[0-9]+)?\\b");

    private static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String highlight(String line) {
        StringBuilder s = new StringBuilder();
        Matcher m = SYNTAX.matcher(line);
        int start = 0;
        while (m.find()) {
            s.append(esc(line.substring(start, m.start())));
            char c = m.group().charAt(0);
            String color = c == '#' ? "#526577" : c == '\'' || c == '"' ? "#126548"
                         : Character.isDigit(c) ? "#995103" : "#5835a0";
            s.append("<span style=\"color:").append(color).append(";\">")
             .append(esc(m.group())).append("</span>");
            start = m.end();
        }
        return s.append(esc(line.substring(start))).toString();
    }

    private static String program(String source, int edit) {
        StringBuilder s = new StringBuilder("<pre style=\"").append(PANEL).append(MONO);
        if (edit >= 0) s.append("border-left:4px solid #ac5a20;");
        s.append("\"><code style=\"font:inherit;color:inherit;white-space:inherit;background:transparent;padding:0;\">");
        String[] lines = source.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            if (i != 0) s.append('\n');
            if (i == edit) s.append("<span style=\"background:#ffe7cc;\">");
            s.append(highlight(lines[i]));
            if (i == edit) s.append("</span>");
        }
        return s.append("</code></pre>").toString();
    }

    private static String inline(String text) {
        return "<code style=\"" + MONO
             + "color:#17263d;white-space:pre-wrap;overflow-wrap:anywhere;background:#eef2f7;"
             + "padding:0.15em 0.4em;border-radius:4px;\">" + highlight(text) + "</code>";
    }

    private static String read(Path file) throws IOException {
        String code = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        if (code.startsWith("\uFEFF")) code = code.substring(1);
        code = code.replace("\r\n", "\n").replace('\r', '\n').stripTrailing();
        if (code.isBlank()) throw new IOException("Empty program: " + file);
        return code;
    }

    private static Path child(Path parent, String relative) {
        Path p = parent.resolve(relative.replace('\\', '/')).normalize();
        if (!p.startsWith(parent) || p.equals(parent)) {
            throw new IllegalArgumentException("Invalid relative project path: " + relative);
        }
        return p;
    }

    private static Path folder(String project, String kind, String source) {
        Path base = Paths.get(project, "src-gen", "html", kind).toAbsolutePath().normalize();
        return child(base, source.replaceFirst("\\.model$", ""));
    }

    private static Path seed(Path folder, String root) {
        Path primary = child(folder, root + "_" + folder.getFileName() + ".py");
        Path plain = child(folder, folder.getFileName() + ".py");
        return Files.isRegularFile(primary) || !Files.isRegularFile(plain) ? primary : plain;
    }

    public static double penalty(Object value) {
        if (value == null || value.toString().trim().isEmpty()) return 0.3333333;
        double result = Double.parseDouble(value.toString());
        if (!Double.isFinite(result) || result < 0 || result > 1)
            throw new IllegalArgumentException("Expected a penalty between 0 and 1: " + value);
        return result;
    }

    public static String reference(List<String> files, String root, String folder) {
        String expected = root + "_" + folder + ".png";
        if (files.contains(expected)) return expected;
        for (String file : files) {
            if (!file.replace('\\', '/').contains("/")) return file;
        }
        throw new IllegalArgumentException("Missing reference diagram " + expected);
    }

    public static String modelPath(String image, String root) {
        String file = image.replace('\\', '/');
        int offset = file.lastIndexOf('/') + 1;
        String name = file.substring(offset);
        if (name.startsWith(root + "_")) name = name.substring(root.length() + 1);
        return file.substring(0, offset) + name.replaceFirst("\\.png$", ".model");
    }

    public static List<String> diagramPaths(String project, String path, List<String> roots) {
        String file = path.replace('\\', '/');
        int data = file.lastIndexOf("/data/out/");
        if (data >= 0) file = file.substring(data + "/data/out/".length());
        else file = file.replaceFirst("^diagrams/+", "");
        Path base = Paths.get(project, "src-gen", "html", "diagrams").toAbsolutePath().normalize();
        int offset = file.lastIndexOf('/') + 1;
        List<String> result = new ArrayList<>();
        for (String root : roots) {
            String name = file.substring(offset);
            if (!name.startsWith(root + "_")) name = root + "_" + name;
            String candidate = file.substring(0, offset) + name;
            if (Files.isRegularFile(child(base, candidate)) && !result.contains("diagrams/" + candidate))
                result.add("diagrams/" + candidate);
        }
        return result;
    }

    public static boolean marked(String relative, Collection<String> solutions) {
        if (solutions == null) return false;
        String[] parts = relative.replace('\\', '/').split("/");
        for (int i = 0; i < parts.length - 1; i++) if (solutions.contains(parts[i])) return true;
        return false;
    }

    /** Selection exercise: the prompt contains only the description. Code is shown in the choices. */
    public static String text(String project, String source, String answerRoot,
            Collection<String> files, Collection<String> solutions, String prompt, int number,
            boolean checkbox, double penalty) throws IOException {
        Path dir = folder(project, "code", source);
        Path correct = seed(dir, answerRoot);
        if (!Files.isRegularFile(correct) && (files == null || files.isEmpty())) return null;
        String key = read(correct);
        Question q = new Question(prompt, number, checkbox, penalty);
        Map<String, Boolean> programs = new TreeMap<>();
        programs.put(key, true);
        if (files != null) {
            for (String file : files) {
                String relative = file.replace('\\', '/');
                if (!relative.endsWith(".py") || !relative.contains("/")) continue;
                Path path = child(dir, relative);
                if (!path.getFileName().toString().startsWith(answerRoot + "_")) continue;
                programs.merge(read(path), marked(relative, solutions), Boolean::logicalOr);
            }
        }
        programs.forEach((value, right) -> q.add(program(value, -1), right));
        return q.xml();
    }

    private static List<Path> outputs(Path dir, String root, boolean nested) throws IOException {
        if (!Files.isDirectory(dir)) return Collections.emptyList();
        try (Stream<Path> stream = Files.walk(dir, nested ? 5 : 1)) {
            return stream.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().startsWith(root + "_"))
                    .filter(p -> p.getFileName().toString().endsWith(".py"))
                    .sorted().collect(Collectors.toList());
        }
    }

    /** Only one changed logical line with the same indentation is a line replacement. */
    private static int edit(String[] before, String[] after) {
        int changed = -1;
        if (before.length != after.length) return -1;
        for (int i = 0; i < before.length; i++) {
            String a = before[i].stripTrailing(), b = after[i].stripTrailing();
            if (a.equals(b)) continue;
            if (changed >= 0 || a.isBlank() || b.isBlank() || a.stripLeading().startsWith("#")
                    || b.stripLeading().startsWith("#")) return -1;
            if (!a.substring(0, a.length() - a.stripLeading().length())
                    .equals(b.substring(0, b.length() - b.stripLeading().length()))) return -1;
            changed = i;
        }
        return changed;
    }

    private static final class Repair {
        final String[] faulty;
        final String[] seed;
        final int index;
        final Set<String> alternatives = new TreeSet<>();
        Repair(String[] faulty, String[] seed, int index) {
            this.faulty = faulty;
            this.seed = seed;
            this.index = index;
        }

        void consider(String replacement) {
            String line = replacement.strip();
            if (line.isEmpty() || line.equals(seed[index].strip()) || line.equals(faulty[index].strip())) return;
            if (line.endsWith(":") != seed[index].strip().endsWith(":")) return;
            alternatives.add(line);
        }

        String render(String prompt, int number, boolean checkbox, double penalty) {
            Question q = new Question(prompt, number, checkbox, penalty);
            // Use the seed for grading only. The prompt shows the faulty program once.
            q.body("<strong style=\"display:block;font-size:0.92em;color:#87411b;\">Program to repair</strong>"
                 + program(String.join("\n", faulty), index)
                 + "<p style=\"margin:0.3em 0;\">Choose the replacement for <strong>line " + (index + 1)
                 + "</strong>.</p>");
            String key = seed[index].strip();
            // A singleton block has no sibling replacement. Keep the question
            // usable with a syntactically valid fallback for simple statements.
            // Neither the faulty line itself nor a blank can become an answer.
            if (alternatives.isEmpty()) {
                if (key.startsWith("return ")) {
                    consider("return 0");
                    consider("return None");
                } else if (!key.endsWith(":")) {
                    consider("pass");
                }
            }
            Set<String> lines = new TreeSet<>(alternatives);
            lines.add(key);
            for (String line : lines) q.add(inline(line), line.equals(key));
            return q.xml();
        }
    }

    // Different branch tests can be observationally equivalent at the equality boundary.
    // Prefer a different operator for the displayed bug when the block supplies one.
    private static boolean boundaryOnly(String a, String b) {
        return !a.equals(b) && a.replace("<=", "<").replace(">=", ">")
                .equals(b.replace("<=", "<").replace(">=", ">"));
    }

    /**
     * Derive a concrete repair from the marked first-order block. The registry
     * may pool texts from unrelated mutants, including reversed or empty edits.
     * Here every choice is a replacement for the same line of the same program.
     */
    public static String emendation(String project, String source, String root,
            List<String> blocks, List<String> solutions, String prompt, int number,
            boolean checkbox, double penalty) throws IOException {
        Path dir = folder(project, "code", source);
        Path original = seed(dir, root);
        if (!Files.isRegularFile(original)) {
            if (!Files.isDirectory(dir)) return null;
            try (Stream<Path> paths = Files.walk(dir, 2)) {
                if (paths.noneMatch(p -> p.getFileName().toString().endsWith(".py"))) return null;
            }
        }
        if (blocks == null || blocks.isEmpty()) throw new IllegalArgumentException(source + ": no mutation block");
        String[] lines = read(original).split("\n", -1);
        Collection<String> primary = solutions == null || solutions.isEmpty()
                ? Collections.singletonList(blocks.get(0)) : solutions;
        List<Repair> candidates = new ArrayList<>();
        List<String[]> secondary = new ArrayList<>();
        for (String block : blocks) {
            boolean solutionBlock = primary.contains(block);
            for (Path file : outputs(child(dir, block), root, !solutionBlock)) {
                String[] other = read(file).split("\n", -1);
                if (!solutionBlock) { secondary.add(other); continue; }
                int at = edit(lines, other);
                if (at >= 0) candidates.add(new Repair(other, lines, at));
            }
        }
        if (candidates.isEmpty()) throw new IllegalArgumentException(
                source + ": no single-line Python mutant in solution blocks " + primary);
        Repair best = null;
        for (Repair r : candidates) {
            for (Repair other : candidates) {
                if (other.index == r.index && !boundaryOnly(lines[r.index], other.faulty[r.index])) {
                    r.consider(other.faulty[r.index]);
                }
            }
            for (String[] other : secondary) {
                if (edit(r.faulty, other) == r.index && !boundaryOnly(lines[r.index], other[r.index])) {
                    r.consider(other[r.index]);
                }
            }
            if (best == null || priority(r) > priority(best)) best = r;
        }
        return best.render(prompt, number, checkbox, penalty);
    }

    private static int priority(Repair r) {
        return (boundaryOnly(r.seed[r.index], r.faulty[r.index]) ? 0 : 1000)
                + Math.min(999, r.alternatives.size());
    }

    /** One question writer for code and diagram variants. All fractions are
     * calculated from final, nonempty, deduplicated choices before export. */
    public static final class Question {
        private final String prompt;
        private final int number;
        private final boolean checkbox;
        private final double penalty;
        private final StringBuilder content = new StringBuilder();
        private final Map<String, Boolean> choices = new LinkedHashMap<>();

        public Question(String prompt, int number, boolean checkbox, double penalty) {
            this.prompt = prompt;
            this.number = number;
            this.checkbox = checkbox;
            this.penalty = penalty;
        }

        void body(String html) { content.append(html); }

        public void add(String html, boolean correct) {
            if (html != null && !html.isBlank()) choices.merge(html.strip(), correct, Boolean::logicalOr);
        }

        public void addText(String text, boolean correct) {
            if (text != null && !text.isBlank()) add(esc(text.strip()), correct);
        }

        public void diagram(String data) {
            if (data == null || data.isBlank()) throw new IllegalArgumentException("Missing question diagram");
            content.append("<img alt=\"Diagram\" style=\"max-width:100%;height:auto;\" src=\"data:image/png;base64,")
                   .append(data).append("\" />");
        }

        public boolean ready() {
            return content.length() > 0 && choices.containsValue(true) && choices.containsValue(false);
        }

        public String xml() {
            int yes = Collections.frequency(choices.values(), true);
            int no = choices.size() - yes;
            if (prompt == null || prompt.isBlank() || yes == 0 || no == 0) {
                throw new IllegalArgumentException("Question " + number + " needs a prompt, solution and distinct distractor: " + prompt);
            }
            StringBuilder xml = new StringBuilder();
            xml.append("<question type=\"multichoice\">\n<name><text>Question ").append(number)
               .append("</text></name>\n<questiontext format=\"html\"><text><![CDATA[<p>")
               .append(esc(prompt)).append("</p>").append(content).append("]]></text></questiontext>\n")
               .append("<generalfeedback format=\"html\"><text></text></generalfeedback>\n")
               .append("<defaultgrade>1</defaultgrade>\n<penalty>").append(penalty)
               .append("</penalty>\n<hidden>0</hidden>\n<idnumber></idnumber>\n<single>")
               .append(!checkbox).append("</single>\n<shuffleanswers>true</shuffleanswers>\n")
               .append("<answernumbering>abc</answernumbering>\n")
               .append("<correctfeedback format=\"html\"><text>Correct.</text></correctfeedback>\n")
               .append("<partiallycorrectfeedback format=\"html\"><text>Partially correct.</text></partiallycorrectfeedback>\n")
               .append("<incorrectfeedback format=\"html\"><text>Incorrect.</text></incorrectfeedback>\n");
            for (Map.Entry<String, Boolean> choice : choices.entrySet()) {
                String grade = choice.getValue() ? (checkbox ? fraction(yes) : "100")
                        : (checkbox && BALANCE_CHECKBOX_FRACTIONS ? "-" + fraction(no) : "0");
                xml.append("<answer fraction=\"").append(grade).append("\" format=\"html\"><text><![CDATA[")
                   .append(choice.getKey()).append("]]></text><feedback format=\"html\"><text></text></feedback></answer>\n");
            }
            return xml.append("</question>\n").toString();
        }

        private static String fraction(int count) {
            return BigDecimal.valueOf(100).divide(BigDecimal.valueOf(count), 5, RoundingMode.HALF_UP)
                    .stripTrailingZeros().toPlainString();
        }
    }
}
