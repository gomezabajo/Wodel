package wodeledu.dsls.generator.moodle;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Pure Moodle XML renderer. Inputs are Model2Text strings, never executable code. */
public final class MoodleMatchPairs {
    private MoodleMatchPairs() {}

    // Longest operators first: replacing > with >= is a substitution, not an inserted =.
    private static final Pattern TOKEN = Pattern.compile(
        "#[^\\n]*|\"(?:\\\\.|[^\"\\\\\\n])*\"|'(?:\\\\.|[^'\\\\\\n])*'"
      + "|[\\p{L}_][\\p{L}\\p{N}_]*|[0-9]+(?:\\.[0-9]+)?"
      + "|\\*\\*=?|//=?|<<=?|>>=?|==|!=|<=|>=|:=|[-+*/%&|^@]=|->|\\S");
    private static final Set<String> KEYWORDS = Set.of("def", "return", "if", "elif", "else", "for",
            "while", "in", "and", "or", "not", "is", "True", "False", "None", "pass", "yield",
            "break", "continue", "try", "except", "finally", "raise", "class", "from", "import");

    public static String python(int number, String prompt, String original, Collection<String> programs) {
        String seed = source(original);
        Map<String, String> pairs = new LinkedHashMap<>();
        Set<String> seen = new HashSet<>();
        seen.add(seed);
        for (String raw : programs) {
            String program = source(raw);
            if (!seen.add(program)) continue;
            String answer = edit(seed, program);
            if (answer != null) pairs.put(code(program, false), answer);
        }
        if (new HashSet<>(pairs.values()).size() != pairs.size())
            throw new IllegalArgumentException("Two different programs have the same edit description");
        return xml(number, prompt, "<strong>Original program</strong>" + code(seed, true), pairs, null);
    }

    private static String source(String raw) {
        if (raw == null || raw.isBlank()) throw new IllegalArgumentException("Empty Model2Text output");
        String text = raw.replaceFirst("^\\uFEFF", "").replace("\r\n", "\n").replace('\r', '\n')
                .replaceFirst("^(?:[ \\t]*\\n)+", "").stripTrailing();
        if (text.isBlank()) throw new IllegalArgumentException("Empty Model2Text output");
        // One legacy export loses a whole indentation level on a five-line
        // function with two return branches. Never indent a following caller.
        String[] lines = text.split("\n", -1);
        if (lines.length == 5 && lines[0].startsWith("def ") && lines[0].endsWith(":")
                && lines[1].startsWith("if ") && lines[1].endsWith(":") && "else:".equals(lines[3])
                && lines[2].matches("[ \\t]+return\\b.*") && lines[4].matches("[ \\t]+return\\b.*")) {
            for (int i = 1; i < lines.length; i++) lines[i] = "    " + lines[i];
            text = String.join("\n", lines);
        }
        return text;
    }

    private static List<String> tokens(String line) {
        List<String> result = new ArrayList<>();
        Matcher matcher = TOKEN.matcher(line);
        while (matcher.find()) result.add(matcher.group());
        return result;
    }

    private static String edit(String before, String after) {
        String[] oldLines = before.split("\n"), newLines = after.split("\n");
        if (oldLines.length != newLines.length)
            throw new IllegalArgumentException("Cannot label an insertion or deletion of lines");
        int changed = -1;
        for (int i = 0; i < oldLines.length; i++) {
            if (oldLines[i].stripTrailing().equals(newLines[i].stripTrailing())) continue;
            if (changed >= 0) throw new IllegalArgumentException("Expected one changed line per Python variant");
            changed = i;
        }
        if (changed < 0) return null;
        String oldLine = oldLines[changed], newLine = newLines[changed];
        if (!indent(oldLine).equals(indent(newLine)))
            throw new IllegalArgumentException("Indentation changed on line " + (changed + 1));
        List<String> a = tokens(oldLine), b = tokens(newLine);
        if (a.equals(b)) return null;
        if (a.size() == b.size()) {
            int index = 0;
            while (a.get(index).equals(b.get(index))) index++;
            if (a.subList(index + 1, a.size()).equals(b.subList(index + 1, b.size()))) {
                String oldToken = a.get(index);
                String label = "Replace " + oldToken + " with " + b.get(index);
                // Repeated operators at different sites need an unambiguous location.
                int count = 0;
                for (String line : oldLines)
                    for (String token : tokens(line)) if (oldToken.equals(token)) count++;
                if (count > 1) {
                    Matcher position = TOKEN.matcher(oldLine);
                    for (int i = 0; i <= index; i++) position.find();
                    label += " (line " + (changed + 1) + ", column " + (position.start() + 1) + ")";
                }
                return label;
            }
        }
        // A single changed expression can span several tokens, e.g. xs[0] -> xs[-1].
        return "Set line " + (changed + 1) + " to " + newLine.strip();
    }

    private static String indent(String line) {
        return line.substring(0, line.length() - line.stripLeading().length());
    }

    /** Retain the configured descriptions for non-Python diagram exercises. */
    public static void addText(Map<String, String> pairs, String row, Map<String, List<String>> descriptions) {
        if (row == null || row.isBlank() || descriptions == null)
            throw new IllegalArgumentException("Missing diagram row or mutation description");
        String label = description(descriptions);
        String key = "<p>" + esc(row.trim()) + "</p>";
        String prior = pairs.putIfAbsent(key, label);
        if (prior != null && !prior.equals(label))
            throw new IllegalArgumentException("Conflicting descriptions for " + row);
    }

    static String description(Map<String, List<String>> descriptions) {
        if (descriptions == null)
            throw new IllegalArgumentException("Missing mutation description");
        Set<String> edits = new LinkedHashSet<>();
        for (List<String> values : descriptions.values()) {
            if (values == null) continue;
            for (String text : values) {
                if (text == null) continue;
                String value = text.replaceAll("(?i)<br\\s*/?>", " ").replaceAll("\\s+", " ").trim();
                if (!value.isEmpty()) edits.add(value);
            }
        }
        if (edits.isEmpty()) throw new IllegalArgumentException("Empty matching answer");
        return String.join("; ", edits);
    }

    public static String diagram(int number, String prompt, String png, Map<String, String> pairs) {
        if (png == null || png.isBlank()) throw new IllegalArgumentException("Missing reference diagram");
        if (pairs.size() < 2)
            throw new IllegalArgumentException("Need at least two distinct diagram rows, found " + pairs.size());
        for (String row : pairs.keySet()) {
            if (row == null || row.isBlank()) throw new IllegalArgumentException("Empty diagram row");
        }
        // Moodle accepts two prompts and three choices. The unmatched choice
        // has an empty prompt and therefore adds no graded row or invented edit.
        String distractor = null;
        if (pairs.size() == 2) {
            distractor = "None of the listed changes";
            for (String answer : pairs.values()) {
                if (answer != null && distractor.equalsIgnoreCase(answer.strip()))
                    throw new IllegalArgumentException("The extra choice duplicates a diagram answer");
            }
        }
        return xml(number, prompt, "<img alt=\"Reference diagram\" style=\"max-width:100%;height:auto;\""
                + " src=\"data:image/png;base64," + png + "\"/>", pairs, distractor);
    }

    private static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String highlight(String source) {
        StringBuilder html = new StringBuilder();
        Matcher m = TOKEN.matcher(source);
        int offset = 0;
        while (m.find()) {
            html.append(esc(source.substring(offset, m.start())));
            String token = m.group();
            char c = token.charAt(0);
            String color = KEYWORDS.contains(token) ? "#5835a0" : c == '#' ? "#526577"
                    : c == '\'' || c == '"' ? "#126548" : Character.isDigit(c) ? "#995103" : null;
            if (color != null) html.append("<span style=\"color:").append(color).append(";\">");
            html.append(esc(token));
            if (color != null) html.append("</span>");
            offset = m.end();
        }
        return html.append(esc(source.substring(offset))).toString();
    }

    private static String code(String source, boolean reference) {
        String border = reference ? "#227464" : "#cbd5e1";
        // Keep blank lines even if a later Wodel XML pass removes empty physical lines.
        String body = highlight(source).replace("\n", "&#10;");
        return "<pre style=\"margin:0.35em 0;padding:0.65em 0.9em;background:#f6f8fb;"
            + "color:#17263d;border:1px solid #d6deea;border-left:4px solid " + border + ";border-radius:6px;"
            + "max-width:100%;overflow-x:auto;white-space:pre;tab-size:4;line-height:1.45;"
            + "font-family:Consolas,'Liberation Mono',monospace;font-size:0.94rem;\">"
            + "<code style=\"font:inherit;color:inherit;white-space:inherit;background:transparent;padding:0;\">"
            + body + "</code></pre>";
    }

    private static String xml(int number, String prompt, String reference,
            Map<String, String> pairs, String distractor) {
        // Python still requires three real programs. Validate real answers
        // before adding the optional diagram distractor.
        if (distractor == null && pairs.size() < 3)
            throw new IllegalArgumentException("Need at least three distinct pairs, found " + pairs.size());
        if (new HashSet<>(pairs.values()).size() < 2)
            throw new IllegalArgumentException("All rows have the same answer");
        StringBuilder out = new StringBuilder("<question type=\"matching\">\n<name><text>Question ")
            .append(number).append("</text></name>\n<questiontext format=\"html\"><text><![CDATA[<p>")
            .append(esc(prompt.trim())).append("</p>").append(reference)
            .append("]]></text></questiontext>\n")
            .append("<generalfeedback format=\"html\"><text></text></generalfeedback>\n")
            .append("<defaultgrade>1.0000000</defaultgrade>\n<penalty>0.3333333</penalty>\n")
            .append("<hidden>0</hidden>\n<idnumber></idnumber>\n<shuffleanswers>true</shuffleanswers>\n")
            .append("<correctfeedback format=\"html\"><text>Right answer.</text></correctfeedback>\n")
            .append("<partiallycorrectfeedback format=\"html\"><text>Partially right answer.</text></partiallycorrectfeedback>\n")
            .append("<incorrectfeedback format=\"html\"><text>Wrong answer.</text></incorrectfeedback>\n")
            .append("<shownumcorrect/>\n");
        for (Map.Entry<String, String> pair : pairs.entrySet()) {
            String label = pair.getValue();
            if (label == null || label.isBlank())
                throw new IllegalArgumentException("Empty matching answer");
            // Moodle formats the imported choice as a short HTML string. Keep
            // &lt; intact through XML parsing so a trailing '<' survives filtering.
            String choice = esc(label);
            if (choice.codePointCount(0, choice.length()) > 255)
                throw new IllegalArgumentException("Matching answer exceeds 255 characters: " + label);
            out.append("<subquestion format=\"html\"><text><![CDATA[").append(pair.getKey())
               .append("]]></text>\n<answer><text>");
            if (choice.equals(label)) out.append(choice);
            else out.append("<![CDATA[").append(choice).append("]]>");
            out.append("</text></answer></subquestion>\n");
        }
        if (distractor != null) {
            out.append("<subquestion format=\"html\"><text></text>\n<answer><text>")
               .append(esc(distractor)).append("</text></answer></subquestion>\n");
        }
        return out.append("</question>\n").toString();
    }
}
