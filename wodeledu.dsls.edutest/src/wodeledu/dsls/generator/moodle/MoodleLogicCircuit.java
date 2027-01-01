package wodeledu.dsls.generator.moodle;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.xmi.impl.XMIResourceFactoryImpl;

import wodeledu.dsls.generator.TestOption;

/** Moodle adapters for the LogicCircuit example. All state belongs to one question. */
public final class MoodleLogicCircuit {
    private MoodleLogicCircuit() {}

    public static boolean supports(EClass type) {
        return type != null && "LogicCircuit".equals(type.getName()) && type.getEPackage() != null
                && "http://lc/1.0".equals(type.getEPackage().getNsURI());
    }

    /** Normalize only the Boolean alphabet before the regular HTML writer escapes the text. */
    public static String expression(String id, String text) {
        if (!"bool-exp".equals(id) || text == null) return text;
        return text.replaceAll("(?i)&(?:amp;)?#(?:0*172|x0*ac);", "\u00ac")
                   .replaceAll("(?i)&(?:amp;)?#(?:0*8743|x0*2227);", "\u2227")
                   .replaceAll("(?i)&(?:amp;)?#(?:0*8744|x0*2228);", "\u2228");
    }

    public static String html(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /** The expression always comes from the seed, even when the picture is a mutant. */
    public static String alternativeBody(String prompt, String seedText, String data) {
        if (seedText == null || seedText.isBlank())
            throw new IllegalArgumentException("Empty bool-exp for " + prompt);
        if (data == null || data.isBlank())
            throw new IllegalArgumentException("Missing circuit image for " + prompt);
        return "<p>" + html(expression("bool-exp", prompt)) + "</p><p><strong>"
                + html(expression("bool-exp", seedText.trim())) + "</strong></p>"
                + picture(data);
    }

    private static String picture(String data) {
        return "<p><img alt=\"Logic circuit\" style=\"max-width:100%;height:auto;\""
                + " src=\"data:image/png;base64," + data + "\" /></p>";
    }

    private static Object get(EObject o, String feature) {
        return o.eGet(o.eClass().getEStructuralFeature(feature), false);
    }

    private static EObject root(Resource resource) {
        if (resource == null || resource.getContents().size() != 1
                || !supports(resource.getContents().get(0).eClass()))
            throw new IllegalArgumentException("Expected one LogicCircuit in " +
                    (resource == null ? "missing resource" : resource.getURI()));
        return resource.getContents().get(0);
    }

    private record Gate(String type, String location, String position) {
        String alternative() { return "AND".equals(type) ? "OR" : "AND"; }
        String edit() { return "Change the " + type + " gate " + location + " to " + alternative(); }
    }
    private record Term(String structure, String text) {}

    /** A tree key ignores gate IDs, XMI order and commutative input order.
     * Retain the NOT nodes and primary inputs, masking only AND versus OR. */
    private static final class Circuit {
        final Map<String, Gate> gates = new LinkedHashMap<>();
        final Set<EObject> seen = new HashSet<>();
        final Set<String> variables = new HashSet<>();
        final String shape;

        Circuit(Resource model) {
            var all = (List<?>) get(root(model), "gates");
            EObject top = null;
            for (Object element : all) {
                EObject gate = (EObject) element;
                if (get((EObject) get(gate, "output"), "tar") == null) {
                    if (top != null) throw new IllegalArgumentException("Multiple output gates");
                    top = gate;
                }
            }
            if (top == null) throw new IllegalArgumentException("No circuit output");
            shape = visit(top, true).structure();
            if (seen.size() != all.size()) throw new IllegalArgumentException("Disconnected circuit");
        }

        private Term visit(EObject gate, boolean output) {
            if (gate == null || gate.eIsProxy() || !seen.add(gate))
                throw new IllegalArgumentException("Invalid circuit connection");
            String type = gate.eClass().getName();
            List<Term> args = new ArrayList<>();
            boolean primaryInput = false;
            for (Object value : (List<?>) get(gate, "input")) {
                EObject pin = (EObject) value;
                EObject src = (EObject) get(pin, "src");
                if (src == null) {
                    primaryInput = true;
                    String name = (String) get(pin, "name");
                    if (name == null || name.isBlank() || !variables.add(name))
                        throw new IllegalArgumentException("Missing or repeated primary input " + name);
                    args.add(new Term(name.length() + ":" + name, name));
                } else {
                    args.add(visit(src.eContainer(), false));
                }
            }
            if ("NOT".equals(type) && args.size() == 1)
                return new Term("!" + args.get(0).structure(), "\u00ac" + args.get(0).text());
            if (!("AND".equals(type) || "OR".equals(type)) || args.size() != 2)
                throw new IllegalArgumentException("Unexpected gate or arity for " + type);
            args.sort(Comparator.comparing(t -> t.text().replace("\u00ac", "")));
            String a = args.get(0).text(), b = args.get(1).text();
            List<String> keys = args.stream().map(Term::structure).sorted().toList();
            String key = "(" + keys.get(0) + "," + keys.get(1) + ")";
            String location = output ? "at the output" : "fed by " + a + " and " + b;
            // Preserve the two location selectors even for a gate with no direct input or output.
            String position = output ? "output" : primaryInput ? "input" : "internal";
            gates.put(key, new Gate(type, location, position));
            return new Term(key, "(" + a + ("AND".equals(type) ? "\u2227" : "\u2228") + b + ")");
        }

        Gate changedTo(Circuit destination) {
            if (!shape.equals(destination.shape) || !gates.keySet().equals(destination.gates.keySet()))
                throw new IllegalArgumentException("Circuit wiring or primary inputs changed");
            List<Gate> diff = gates.entrySet().stream()
                    .filter(e -> !e.getValue().type().equals(destination.gates.get(e.getKey()).type()))
                    .map(Map.Entry::getValue).toList();
            if (diff.size() != 1)
                throw new IllegalArgumentException("Expected one AND/OR retype, found " + diff.size());
            return diff.get(0);
        }
    }

    /** Matching goes from the displayed seed to a mutant. Repairs go the other way. */
    public static Map<String, List<String>> descriptions(String id, TestOption opt) {
        if (!"bool-exp".equals(id) || opt.seed == null || opt.seed.getContents().isEmpty()
                || !supports(opt.seed.getContents().get(0).eClass())) return opt.text;
        Gate change = new Circuit(opt.seed).changedTo(new Circuit(opt.entry.getKey()));
        return Map.of("edit", List.of(change.edit()));
    }

    /** Older gap options only store the mutant's path. Load that exact model in isolation. */
    private static Circuit shown(TestOption opt, String outputFolder, String relative) {
        if (opt.mutant != null && !opt.mutant.getContents().isEmpty()) return new Circuit(opt.mutant);
        String folder = outputFolder;
        if (File.separatorChar == '\\') folder = folder.replaceFirst("^/+(?=[A-Za-z]:)", "");
        Path base = Path.of(folder).toAbsolutePath().normalize();
        Path file = base.resolve(relative + ".model").normalize();
        if (!file.startsWith(base) || !Files.isRegularFile(file))
            throw new IllegalArgumentException("Missing circuit mutant " + file);
        var set = new ResourceSetImpl();
        var pkg = root(opt.seed).eClass().getEPackage();
        set.getPackageRegistry().put(pkg.getNsURI(), pkg);
        set.getResourceFactoryRegistry().getExtensionToFactoryMap().put("model", new XMIResourceFactoryImpl());
        Resource own = set.getResource(URI.createFileURI(file.toString()), true);
        try {
            return new Circuit(own);
        } finally {
            own.unload();
        }
    }

    public static String repair(String kind, String project, String outputFolder, String source,
            String block, String prompt, List<List<TestOption>> groups, int number,
            boolean checkbox, double penalty) {
        String seed = source.replace('\\', '/').replaceFirst("\\.model$", "");
        String prefix = seed + "/" + block + "/";
        Path base = Path.of(project, "src-gen", "html", "diagrams").toAbsolutePath().normalize();
        String error = "No matching option for " + prefix;
        if (groups != null) for (List<TestOption> group : groups) {
            if (group == null) continue;
            for (TestOption opt : group) {
                if (opt == null || !opt.solution || opt.path == null) continue;
                // Wodel may include a drive, workspace and /data/out/ before the seed.
                String path = opt.path.replace('\\', '/').replaceFirst("^diagrams/*", "")
                        .replaceFirst("^[A-Za-z]:", "").replaceAll("/+", "/");
                path = "/" + path;
                int slash = path.lastIndexOf('/');
                if (slash < 0 || !path.substring(0, slash + 1).endsWith("/" + prefix)
                        || !path.endsWith(".png")) continue;
                String name = path.substring(slash + 1, path.length() - 4).replaceFirst("^LogicCircuit_", "");
                if (opt.mutant != null && opt.mutant.getURI() != null
                        && !((name + ".model").equals(opt.mutant.getURI().lastSegment()))) {
                    error = "Diagram and model disagree for " + path;
                    continue;
                }
                Path png = base.resolve(prefix + "LogicCircuit_" + name + ".png").normalize();
                if (!png.startsWith(base) || !Files.isRegularFile(png)) {
                    error = "Missing diagram " + png;
                    continue;
                }
                try {
                    Circuit from = shown(opt, outputFolder, prefix + name);
                    Gate edit = from.changedTo(new Circuit(opt.seed));
                    String data = Base64.getEncoder().encodeToString(Files.readAllBytes(png));
                    String question = expression("bool-exp", prompt);
                    if ("emendation".equals(kind)) {
                        var q = new MoodleMultiChoice.Question(question, number, checkbox, penalty);
                        q.diagram(data);
                        for (Gate gate : from.gates.values()) q.addText(gate.edit(), gate == edit);
                        return q.xml();
                    }
                    return gaps(kind, seed, question, data, edit, penalty);
                } catch (IOException | IllegalArgumentException ex) {
                    error = opt.path + " - " + ex.getMessage();
                }
            }
        }
        throw new IllegalArgumentException("LogicCircuit " + kind + " " + source + " - " + error);
    }

    /** Moodle counts every occurrence in questiontext, even inside HTML comments.
     * Emit an index and the corresponding options together, once per visible field. */
    private static String select(StringBuilder options, List<String> labels, int group,
            int offset, String selected) {
        int index = labels.indexOf(selected);
        if (index < 0) throw new IllegalArgumentException("Unknown choice " + selected);
        for (String label : labels) {
            options.append("<selectoption><text>").append(html(label))
                   .append("</text><group>").append(group).append("</group></selectoption>\n");
        }
        return "[[" + (offset + index + 1) + "]]";
    }

    private static String gaps(String kind, String seed, String prompt, String data, Gate edit, double penalty) {
        boolean drag = "ddwtos".equals(kind);
        if (!drag && !"gapselect".equals(kind)) throw new IllegalArgumentException("Invalid gap kind");
        StringBuilder options = new StringBuilder();
        String exercise;
        if (drag) {
            List<String> types = List.of("AND", "NOT", "OR");
            int before = types.indexOf(edit.type()) + 1;
            int after = types.indexOf(edit.alternative()) + 1;
            exercise = picture(data) + "<p>Change the [[" + before + "]] gate "
                    + html(edit.location()) + " to [[" + after + "]].</p>";
            for (String type : types)
                options.append("<dragbox><text>").append(type)
                       .append("</text><group>1</group><infinite/></dragbox>\n");
        } else {
            List<String> positions = List.of("internal", "input", "output");
            List<String> types = List.of("OR", "AND", "NOT");
            int side = positions.size() + types.size();
            String where = select(options, positions, 1, 0, edit.position());
            String before = select(options, types, 2, positions.size(), edit.type());
            String samePlace = select(options, positions, 3, side, edit.position());
            String after = select(options, types, 4, side + positions.size(), edit.alternative());
            exercise = "<p>Change " + where + " " + before + " gate to " + samePlace + " " + after
                    + " gate.</p>" + picture(data);
        }
        return "<question type=\"" + kind + "\">\n<name><text>" + html(seed)
                + (drag ? " - Drag gates" : " - Select gates")
                + "</text></name>\n<questiontext format=\"html\"><text><![CDATA[<p>"
                + html(prompt) + "</p>" + exercise + "]]></text></questiontext>\n"
                + "<defaultgrade>1</defaultgrade><penalty>" + penalty + "</penalty><hidden>0</hidden>\n"
                + "<shuffleanswers>" + (drag ? 1 : 0) + "</shuffleanswers><shownumcorrect/>\n"
                + options + "</question>\n";
    }
}
