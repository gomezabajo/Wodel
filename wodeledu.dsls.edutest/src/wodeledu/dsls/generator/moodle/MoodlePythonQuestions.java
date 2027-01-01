package wodeledu.dsls.generator.moodle;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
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
 * Render one Moodle question from the original Python program and the .py
 * outputs for a marked block. No Python program is executed. A null result
 * means that this is a diagram exercise, handled by the existing template.
 */
public final class MoodlePythonQuestions {
    private MoodlePythonQuestions() {}

    public static String missingWords(String project, String source, String root,
                                      String block, String question) {
        return generate(project, source, root, block, question, false);
    }

    public static String dragAndDropText(String project, String source, String root,
                                        String block, String question) {
        return generate(project, source, root, block, question, true);
    }

    private static String generate(String project, String source, String root, String block,
                                   String question, boolean drag) {
        if (project == null || source == null || block == null || block.isEmpty()) return null;
        String model = source.replace('\\', '/').replaceFirst("\\.model$", "");
        Path base = Paths.get(project, "src-gen", "html", "code").toAbsolutePath().normalize();
        Path folder = base.resolve(model).normalize();
        Path outputs = folder.resolve(block).normalize();
        if (!folder.startsWith(base) || !outputs.startsWith(folder) || outputs.equals(folder)) {
            throw new IllegalArgumentException("Invalid seed or mutation path: " + source + " / " + block);
        }
        String prefix = root + "_";
        Path seed = folder.resolve(prefix + folder.getFileName() + ".py");
        Path plain = folder.resolve(folder.getFileName() + ".py");
        if (!Files.isRegularFile(seed) && Files.isRegularFile(plain)) seed = plain;
        try {
            List<Path> files = new ArrayList<>();
            if (Files.isDirectory(outputs)) {
                try (Stream<Path> paths = Files.list(outputs)) {
                    files = paths.filter(Files::isRegularFile).filter(p -> {
                        String name = p.getFileName().toString();
                        return name.startsWith(prefix) && name.endsWith(".py");
                    }).sorted().collect(Collectors.toList());
                }
            }
            if (!Files.isRegularFile(seed) && files.isEmpty()) return null;
            if (!Files.isRegularFile(seed)) {
                throw new IllegalArgumentException("Missing Python seed: " + seed);
            }
            if (files.isEmpty()) {
                throw new IllegalArgumentException("No " + prefix + "*.py mutants in " + outputs);
            }
            String code = read(seed);
            Plan plan = drag ? assignments(code, files) : missing(code, files);
            return render(question, code, plan, drag);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read Python output for " + source + " / " + block, e);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(source + " / " + block + ": " + e.getMessage(), e);
        }
    }

    private static String read(Path file) throws IOException {
        String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        if (text.startsWith("\uFEFF")) text = text.substring(1);
        return text.replace("\r\n", "\n").replace('\r', '\n');
    }

    // Offsets always refer to the unmodified seed, never to HTML or a mutant.
    private static final class Span {
        final int start, end;
        final String text;
        Span(String code, int start, int end) {
            this.start = start;
            this.end = end;
            this.text = code.substring(start, end);
        }
    }

    private static final class Plan {
        final List<Span> slots = new ArrayList<>();
        final Set<String> choices = new TreeSet<>();
        void add(Span span) {
            slots.add(span);
            choices.add(span.text);
        }
    }

    // The Wodel Python printer emits simple statements. Keep strings, comments,
    // comparison operators and signed integer subscripts intact when finding edits.
    private static final Pattern TOKEN = Pattern.compile(
        "#[^\\n]*|\"(?:\\\\.|[^\"\\\\\\n])*\"|'(?:\\\\.|[^'\\\\\\n])*'"
        + "|[\\p{L}_][\\p{L}\\p{N}_]*|[0-9]+(?:\\.[0-9]+)?"
        + "|\\*\\*=?|//=?|<<=?|>>=?|==|!=|<=|>=|:=|[-+*/%&|^@]=|->|\\S");

    private static List<Span> tokens(String code) {
        List<Span> result = new ArrayList<>();
        Matcher matcher = TOKEN.matcher(code);
        while (matcher.find()) {
            String token = matcher.group();
            if (token.startsWith("#")) continue;
            if (result.size() >= 2 && token.charAt(0) >= '0' && token.charAt(0) <= '9') {
                Span sign = result.get(result.size() - 1);
                String before = result.get(result.size() - 2).text;
                if (sign.text.equals("-") && sign.end == matcher.start()
                        && (before.equals("[") || before.equals("(") || before.equals(","))) {
                    result.remove(result.size() - 1);
                    result.add(new Span(code, sign.start, matcher.end()));
                    continue;
                }
            }
            result.add(new Span(code, matcher.start(), matcher.end()));
        }
        return result;
    }

    private static Plan missing(String code, List<Path> files) throws IOException {
        List<Span> original = tokens(code);
        Map<Integer, Set<String>> alternatives = new TreeMap<>();
        for (Path file : files) {
            List<Span> changed = tokens(read(file));
            if (original.size() != changed.size()) continue;
            int index = -1;
            for (int i = 0; i < original.size(); i++) {
                if (!original.get(i).text.equals(changed.get(i).text)) {
                    if (index >= 0) { index = -1; break; } // Several edits cannot key one blank.
                    index = i;
                }
            }
            if (index >= 0) {
                alternatives.computeIfAbsent(index, k -> new TreeSet<>()).add(changed.get(index).text);
            }
        }
        // One prompt asks for one token. Never mix distractors from different sites.
        int best = -1;
        for (int site : alternatives.keySet()) {
            if (best < 0 || alternatives.get(site).size() > alternatives.get(best).size()) best = site;
        }
        if (best < 0) throw new IllegalArgumentException("No distinct single-token replacement in block");
        Plan result = new Plan();
        result.add(original.get(best));
        result.choices.addAll(alternatives.get(best));
        return result;
    }

    private static final Set<String> ASSIGN = Set.of(
            "=", "+=", "-=", "*=", "/=", "//=", "%=", "**=", "@=", "&=", "|=", "^=", "<<=", ">>=");

    // Locate the function affected by the block. The mutant may have lost the
    // very assignment needed for a correct answer, so extract the lines from the seed.
    private static Plan assignments(String code, List<Path> files) throws IOException {
        if (code.contains("\"\"\"") || code.contains("'''")) {
            throw new IllegalArgumentException("Assignment reordering does not support triple-quoted strings");
        }
        List<Span> original = tokens(code);
        int edit = -1;
        for (Path file : files) {
            List<Span> other = tokens(read(file));
            int i = 0;
            while (i < original.size() && i < other.size()
                    && original.get(i).text.equals(other.get(i).text)) i++;
            if (i < original.size()) { edit = original.get(i).start; break; }
        }
        if (edit < 0) throw new IllegalArgumentException("No distinct deletion or reordering in block");
        int start = 0, end = code.length();
        Matcher functions = Pattern.compile("(?m)^(?:async[ \\t]+)?def[ \\t]+").matcher(code);
        while (functions.find()) {
            if (functions.start() <= edit) start = functions.start();
            else { end = functions.start(); break; }
        }
        Plan result = new Plan();
        int depth = 0;
        for (int pos = start; pos < end;) {
            int stop = code.indexOf('\n', pos);
            if (stop < 0 || stop > end) stop = end;
            String line = code.substring(pos, stop);
            List<Span> parts = tokens(line);
            boolean assignment = false;
            boolean simple = depth == 0;
            for (Span part : parts) {
                String s = part.text;
                if ("(".equals(s) || "[".equals(s) || "{".equals(s)) depth++;
                else if (")".equals(s) || "]".equals(s) || "}".equals(s)) depth--;
                else if (depth == 0 && ASSIGN.contains(s)) assignment = true;
                else if (depth == 0 && (";".equals(s) || "\\".equals(s))) simple = false;
            }
            if (assignment) {
                if (!simple || depth != 0) throw new IllegalArgumentException("Expected one assignment per line");
                int first = pos + parts.get(0).start;
                int last = pos + parts.get(parts.size() - 1).end;
                result.add(new Span(code, first, last));
            }
            pos = stop + 1;
        }
        if (result.choices.size() < 2) {
            throw new IllegalArgumentException("Reordering needs at least two distinct assignments");
        }
        return result;
    }

    // Encode literal brackets separately so Python lists like [[1]] cannot
    // create Moodle slots. Only markers inserted below are left unescaped.
    private static String html(String value) {
        return xml(value).replace("[", "&#91;").replace("]", "&#93;");
    }

    private static String xml(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String render(String question, String code, Plan plan, boolean drag) {
        String type = drag ? "ddwtos" : "gapselect";
        String tag = drag ? "dragbox" : "selectoption";
        // Choice indices are 1-based positions in the serialized XML, before shuffling.
        List<String> choices = new ArrayList<>(plan.choices);
        Map<String, Integer> uses = new LinkedHashMap<>();
        StringBuilder body = new StringBuilder();
        int pos = 0;
        for (Span slot : plan.slots) {
            int index = Collections.binarySearch(choices, slot.text) + 1;
            if (index < 1 || slot.start < pos) throw new IllegalStateException("Invalid answer span");
            body.append(html(code.substring(pos, slot.start))).append("[[").append(index).append("]]");
            uses.merge(slot.text, 1, Integer::sum);
            pos = slot.end;
        }
        body.append(html(code.substring(pos)));
        StringBuilder out = new StringBuilder();
        out.append("<question type=\"").append(type).append("\">\n")
           .append("<name><text>").append(xml(question)).append("</text></name>\n")
           .append("<questiontext format=\"html\"><text><![CDATA[<p>").append(html(question))
           .append("</p><pre><code>").append(body).append("</code></pre>]]></text></questiontext>\n")
           .append("<generalfeedback format=\"html\"><text></text></generalfeedback>\n")
           .append("<defaultgrade>1.0000000</defaultgrade>\n<penalty>0.3333333</penalty>\n")
           .append("<hidden>0</hidden>\n<idnumber></idnumber>\n<shuffleanswers>1</shuffleanswers>\n")
           .append("<correctfeedback format=\"html\"><text>Right answer.</text></correctfeedback>\n")
           .append("<partiallycorrectfeedback format=\"html\"><text>Partially right answer.</text></partiallycorrectfeedback>\n")
           .append("<incorrectfeedback format=\"html\"><text>Wrong answer.</text></incorrectfeedback>\n")
           .append("<shownumcorrect/>\n");
        for (String choice : choices) {
            // Moodle interprets option text as limited HTML, inside the XML text node.
            out.append('<').append(tag).append("><text><![CDATA[").append(html(choice)).append("]]>")
               .append("</text><group>1</group>");
            if (drag && uses.getOrDefault(choice, 0) > 1) out.append("<infinite/>");
            out.append("</").append(tag).append(">\n");
        }
        return out.append("</question>\n").toString();
    }
}
