package wodeledu.dsls.generator.moodle;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.resource.Resource;

import wodel.utils.manager.DFA2Regex;
import wodel.utils.manager.DFA2Regex.Language;
import wodel.utils.manager.DFAUtils;
import wodeledu.dsls.generator.TestOption;

/** Select alternatives for one DFA question, never across different seeds. */
public final class DfaMatchPairs {
    private static final String NS = "http://dfaAutomaton/1.0";

    private DfaMatchPairs() {}

    public static boolean supports(Resource model) {
        return model != null && model.getContents().size() == 1
                && NS.equals(model.getContents().get(0).eClass().getEPackage().getNsURI());
    }

    private static Language language(Resource model) {
        if (!supports(model) || !model.getErrors().isEmpty())
            throw new IllegalArgumentException("Expected a loaded DFA model: "
                    + (model == null ? "null" : model.getURI()));
        EPackage pkg = model.getContents().get(0).eClass().getEPackage();
        return DFA2Regex.languageOf(DFAUtils.convertToDFA(List.of(pkg), model));
    }

    /**
     * Keep a single genuine edit per changed language. Prefer a stable
     * description and URI, even when the shared generator shuffles options.
     * Each returned option retains its own model, seed and registry text.
     */
    public static List<TestOption> select(List<TestOption> group) {
        if (group == null || group.isEmpty() || group.get(0) == null)
            throw new IllegalArgumentException("Empty DFA option group");
        Resource seed = group.get(0).seed;
        Language original = language(seed);
        Map<Language, List<TestOption>> groups = new LinkedHashMap<>();
        int unchanged = 0;
        for (TestOption opt : group) {
            if (opt == null || opt.entry == null || opt.entry.getKey() == null)
                throw new IllegalArgumentException("Missing DFA mutant model");
            if (opt.seed != seed && (opt.seed == null || seed.getURI() == null
                    || !seed.getURI().equals(opt.seed.getURI())))
                throw new IllegalArgumentException("Mixed DFA seeds in the same question");
            Language changed = language(opt.entry.getKey());
            if (!original.alphabet().equals(changed.alphabet()))
                throw new IllegalArgumentException("The mutant changes the DFA alphabet: " + opt.entry.getKey().getURI());
            if (original.equals(changed)) {
                unchanged++;
                continue;
            }
            groups.computeIfAbsent(changed, k -> new ArrayList<>()).add(opt);
        }
        if (groups.size() < 2)
            throw new IllegalArgumentException("Need two distinct changed DFA languages. Found "
                    + groups.size() + " from " + group.size() + " options, including " + unchanged
                    + " equivalent to the seed. Generate additional distinct mutants.");

        List<TestOption> selected = new ArrayList<>();
        Comparator<TestOption> order = Comparator.comparing((TestOption o) ->
                MoodleMatchPairs.description(o.text)).thenComparing(o -> String.valueOf(o.entry.getKey().getURI()));
        TreeSet<String> answers = new TreeSet<>();
        for (List<TestOption> alternatives : groups.values()) {
            TestOption representative = alternatives.stream().min(order).orElseThrow();
            String label = MoodleMatchPairs.description(representative.text);
            if (!answers.add(label))
                throw new IllegalArgumentException("Different DFA languages share the answer '" + label
                        + "'. Check the mutation registries and description templates.");
            selected.add(representative);
        }
        return selected;
    }
}
