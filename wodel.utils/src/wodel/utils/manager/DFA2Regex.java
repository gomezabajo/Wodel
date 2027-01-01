package wodel.utils.manager;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import wodel.utils.manager.DFAUtils.DFA;
import wodel.utils.manager.DFAUtils.State;
import wodel.utils.manager.DFAUtils.Symbol;
import wodel.utils.manager.DFAUtils.Transition;

/**
 * Deterministic DFA conversion for Wodel. The structural key is independent
 * of state names, EMF IDs, state order, transition order and unreachable states.
 * No generated code is run and the caller's DFA is never modified.
 */
public final class DFA2Regex {
    public record Row(boolean accepting, List<Integer> targets) {
        public Row { targets = List.copyOf(targets); }
    }

    /** Minimal complete DFA in breadth-first order. State 0 is initial. */
    public record Language(List<String> alphabet, List<Row> rows) {
        public Language {
            alphabet = List.copyOf(alphabet);
            rows = List.copyOf(rows);
        }
    }

    /** Compare keys only for the same alphabet, as in a MatchPairs exercise. */
    public static Language languageOf(DFA dfa) {
        if (dfa == null || dfa.states == null || dfa.alphabet == null || dfa.transitions == null)
            throw new IllegalArgumentException("Expected a DFA with states, alphabet and transitions");
        int n = dfa.states.size(), initial = -1;
        Map<State, Integer> index = new IdentityHashMap<>();
        boolean[] accepting = new boolean[n + 1];
        for (int i = 0; i < n; i++) {
            State q = dfa.states.get(i);
            if (q == null || index.put(q, i) != null)
                throw new IllegalArgumentException("Null or duplicate state");
            if (q.isInitial) {
                if (initial >= 0) throw new IllegalArgumentException("Multiple initial states");
                initial = i;
            }
            accepting[i] = q.isFinal;
        }
        if (initial < 0) throw new IllegalArgumentException("Missing initial state");

        TreeSet<String> sorted = new TreeSet<>();
        for (Symbol a : dfa.alphabet) {
            if (a == null || a.symbol == null || a.symbol.isEmpty() || !sorted.add(a.symbol))
                throw new IllegalArgumentException("Missing, empty or duplicate alphabet symbol");
        }
        List<String> alphabet = List.copyOf(sorted);
        Map<String, Integer> columns = new HashMap<>();
        for (int i = 0; i < alphabet.size(); i++) columns.put(alphabet.get(i), i);

        // A missing transition leads to rejecting sink n. The sink disappears
        // from the canonical result if the original automaton was complete.
        int[][] delta = new int[n + 1][alphabet.size()];
        for (int[] row : delta) Arrays.fill(row, n);
        for (Transition t : dfa.transitions) {
            if (t == null || t.symbol == null || !columns.containsKey(t.symbol.symbol)
                    || !index.containsKey(t.src) || !index.containsKey(t.tar))
                throw new IllegalArgumentException("DFA transition with unknown state or symbol");
            int q = index.get(t.src), a = columns.get(t.symbol.symbol);
            if (delta[q][a] != n)
                throw new IllegalArgumentException("Duplicate transition from " + t.src.name + " on " + t.symbol.symbol);
            delta[q][a] = index.get(t.tar);
        }

        // Refine by finality and the class reached on each letter until stable.
        int[] classes = new int[n + 1];
        for (int q = 0; q <= n; q++) classes[q] = accepting[q] ? 1 : 0;
        while (true) {
            Map<List<Integer>, Integer> partition = new LinkedHashMap<>();
            int[] next = new int[n + 1];
            for (int q = 0; q <= n; q++) {
                List<Integer> signature = new ArrayList<>(alphabet.size() + 1);
                signature.add(classes[q]);
                for (int target : delta[q]) signature.add(classes[target]);
                next[q] = partition.computeIfAbsent(signature, k -> partition.size());
            }
            if (Arrays.equals(classes, next)) break;
            classes = next;
        }

        // Number reachable equivalence classes by their first access word.
        Map<Integer, Integer> number = new HashMap<>();
        List<Integer> queue = new ArrayList<>();
        List<Row> rows = new ArrayList<>();
        number.put(classes[initial], 0);
        queue.add(initial);
        for (int i = 0; i < queue.size(); i++) {
            int q = queue.get(i);
            List<Integer> targets = new ArrayList<>(alphabet.size());
            for (int t : delta[q]) {
                int group = classes[t];
                if (!number.containsKey(group)) {
                    number.put(group, queue.size());
                    queue.add(t);
                }
                targets.add(number.get(group));
            }
            rows.add(new Row(accepting[q], targets));
        }
        return new Language(alphabet, rows);
    }

    // Precedence prevents deleting parentheses that affect the language.
    // null represents the empty language. EPS is a path consuming no symbol.
    private record Expr(String text, int precedence) {
        String in(int context) { return precedence < context ? "(" + text + ")" : text; }
    }
    private static final Expr EPS = new Expr("λ", 4);

    private static Expr literal(String s) {
        // Letters in the eduFA examples are printed literally. Quote longer
        // token names as single symbols and escape the notation's operators.
        if (s.codePointCount(0, s.length()) != 1 || Character.isWhitespace(s.codePointAt(0)))
            return new Expr("'" + s.replace("\\", "\\\\").replace("'", "\\'")
                    .replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t") + "'", 4);
        return new Expr("\\()|*+?[]{}.^$'λ∅".contains(s) ? "\\" + s : s, 4);
    }

    private static Expr union(Expr a, Expr b) {
        if (a == null) return b;
        if (b == null || a.equals(b)) return a;
        return new Expr(a.text + "|" + b.text, 1);
    }

    private static Expr concat(Expr a, Expr b) {
        if (a == null || b == null) return null;
        if (a == EPS) return b;
        if (b == EPS) return a;
        return new Expr(a.in(2) + b.in(2), 2);
    }

    private static Expr star(Expr a) {
        if (a == null || a == EPS) return EPS;
        if (a.precedence == 3) return a;
        return new Expr(a.in(3) + "*", 3);
    }

    /** Existing entry point used by DFAModel2Text. */
    public static String toRegExp(DFA automata) {
        Language d = languageOf(automata);
        int n = d.rows.size(), start = n, end = n + 1;
        Expr[][] r = new Expr[n + 2][n + 2];
        r[start][0] = EPS;
        for (int q = 0; q < n; q++) {
            Row row = d.rows.get(q);
            if (row.accepting) r[q][end] = EPS;
            for (int a = 0; a < d.alphabet.size(); a++) {
                int t = row.targets.get(a);
                r[q][t] = union(r[q][t], literal(d.alphabet.get(a)));
            }
        }
        // Eliminate k by adding i->k (k->k)* k->j to each surviving i->j.
        // Synthetic endpoints handle accepting initial states, including λ.
        for (int k = n - 1; k >= 0; k--) {
            Expr loop = star(r[k][k]);
            for (int i = 0; i <= start; i++) {
                if (i == k || r[i][k] == null) continue;
                Expr prefix = concat(r[i][k], loop);
                for (int j = 0; j <= end; j++) {
                    if (j != k && r[k][j] != null)
                        r[i][j] = union(r[i][j], concat(prefix, r[k][j]));
                }
            }
            Arrays.fill(r[k], null);
            for (Expr[] row : r) row[k] = null;
        }
        return r[start][end] == null ? "∅" : r[start][end].text;
    }
}
