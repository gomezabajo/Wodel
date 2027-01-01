package wodel.semantic.validation.dfa.run;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.eclipse.core.resources.IProject;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.xmi.impl.EcoreResourceFactoryImpl;
import org.eclipse.emf.ecore.xmi.impl.XMIResourceFactoryImpl;

import wodel.semantic.validation.run.SemanticValidation;

/**
 * Wodel semantic validator for the six constraints of DFAAutomaton.ecore.
 * Each invocation validates the candidate in isolation. Language equivalence
 * with the seed is the responsibility of DFASemanticComparison.
 */
public class DFASemanticValidation extends SemanticValidation {
    private static final String NS_URI = "http://dfaAutomaton/1.0";

    @Override
    public String getName() {
        return "DFA semantic validation";
    }

    @Override
    public String getURI() {
        return NS_URI;
    }

    @Override
    public boolean isValid(String metamodel, String seed, String model, Class<?> cls, IProject project) {
        return findProblems(metamodel, model, cls, project).isEmpty();
    }

    /**
     * Load the Ecore and candidate XMI using local EMF registrations.
     * A load failure is reported as a problem so reflection cannot turn it
     * into an accepted mutant. The seed is deliberately never opened.
     */
    public List<String> findProblems(String metamodel, String model, Class<?> cls, IProject project) {
        ResourceSetImpl resources = new ResourceSetImpl();
        try {
            resources.getPackageRegistry().put(EcorePackage.eNS_URI, EcorePackage.eINSTANCE);
            URI schemaURI = location(metamodel, project);
            Resource schema = new EcoreResourceFactoryImpl().createResource(schemaURI);
            resources.getResources().add(schema);
            if (schemaURI.isFile() && !new File(schemaURI.toFileString()).isFile() && cls != null) {
                // Some standalone Wodel launchers package the Ecore on the classpath.
                String path = metamodel.replace('\\', '/');
                try (InputStream in = cls.getResourceAsStream(path.startsWith("/") ? path : "/" + path)) {
                    if (in == null) return List.of("Cannot locate metamodel " + metamodel);
                    schema.load(in, Collections.emptyMap());
                }
            } else {
                schema.load(Collections.emptyMap());
            }

            if (!schema.getErrors().isEmpty() || schema.getContents().size() != 1
                    || !(schema.getContents().get(0) instanceof EPackage pkg)
                    || !NS_URI.equals(pkg.getNsURI()) || pkg.getEClassifier("Automaton") == null) {
                return List.of("Expected DFAAutomaton.ecore with namespace " + NS_URI);
            }
            resources.getPackageRegistry().put(NS_URI, pkg);

            Resource candidate = new XMIResourceFactoryImpl().createResource(location(model, project));
            resources.getResources().add(candidate);
            candidate.load(Collections.emptyMap());
            return findProblems(candidate);
        } catch (IOException | RuntimeException ex) {
            return List.of("Cannot validate " + model + " using " + metamodel + " ("
                    + ex.getClass().getSimpleName() + "): " + ex.getMessage());
        } finally {
            // Release only resources created in this call, candidate before schema.
            List<Resource> owned = resources.getResources();
            for (int i = owned.size() - 1; i >= 0; i--) {
                owned.get(i).unload();
            }
            owned.clear();
        }
    }

    /** Validate an already loaded resource without modifying or unloading it. */
    public List<String> findProblems(Resource model) {
        if (model == null) return List.of("No DFA model supplied");
        if (!model.getErrors().isEmpty()) {
            return List.of("XMI: " + model.getErrors().get(0).getMessage());
        }
        if (model.getContents().size() != 1 || !isType(model.getContents().get(0), "Automaton")) {
            return List.of("Expected exactly one DFAAutomaton::Automaton root");
        }
        try {
            return inspect(model.getContents().get(0));
        } catch (IllegalArgumentException ex) {
            return List.of("Invalid DFA structure: " + ex.getMessage());
        }
    }

    private static final class Row {
        final Set<EObject> labels = identitySet();
        final List<EObject> targets = new ArrayList<>();
    }

    private static List<String> inspect(EObject automaton) {
        List<String> problems = new ArrayList<>();
        if (!(value(automaton, "name") instanceof String)) {
            problems.add("Automaton.name is required");
        }
        List<EObject> states = children(automaton, "states", "State");
        List<EObject> alphabet = children(automaton, "alphabet", "Symbol");
        List<EObject> transitions = children(automaton, "transitions", "Transition");

        Map<EObject, Row> rows = new IdentityHashMap<>();
        Set<String> names = new HashSet<>();
        EObject initial = null;
        int initialCount = 0;
        boolean hasFinal = false;
        for (EObject state : states) {
            rows.put(state, new Row());
            Object name = value(state, "name");
            if (!(name instanceof String text)) {
                problems.add("State.name is required");
            } else if (!names.add(text)) {
                problems.add("diff_states_names: duplicate state '" + text + "'");
            }
            // An omitted EBoolean has its EMF default value (false).
            if (flag(state, "isInitial")) {
                initial = state;
                initialCount++;
            }
            if (flag(state, "isFinal")) hasFinal = true;
        }
        if (initialCount != 1) {
            problems.add("one_initial: expected exactly one initial state, found " + initialCount);
        }
        if (!hasFinal) problems.add("some_final: expected at least one final state");

        Set<EObject> symbols = identitySet();
        Set<String> values = new HashSet<>();
        for (EObject symbol : alphabet) {
            symbols.add(symbol);
            Object label = value(symbol, "symbol");
            if (!(label instanceof String text)) {
                problems.add("Symbol.symbol is required");
            } else if (!values.add(text)) {
                problems.add("alphabet: duplicate symbol '" + text + "'");
            }
        }

        int index = 0;
        for (EObject t : transitions) {
            String id = "Transition[" + index++ + "]";
            EObject src = reference(t, "src", rows.keySet(), id, problems);
            EObject tar = reference(t, "tar", rows.keySet(), id, problems);
            EObject label = reference(t, "symbol", symbols, id, problems);
            if (src == null) continue;
            Row row = rows.get(src);
            if (tar != null) row.targets.add(tar);
            if (label != null && !row.labels.add(label)) {
                problems.add("deterministic: " + id + " repeats symbol '" + value(label, "symbol")
                        + "' at state '" + value(src, "name") + "'");
            }
        }

        // Local membership and uniqueness make this cardinality check sufficient
        // for exactly one transition for each (state, symbol) pair.
        for (EObject state : states) {
            int count = rows.get(state).labels.size();
            if (count != alphabet.size()) {
                problems.add("deterministic: state '" + value(state, "name") + "' covers "
                        + count + " of " + alphabet.size() + " alphabet symbols");
            }
        }

        // The inverse of the OCL predecessor closure is a single forward BFS.
        if (initialCount == 1) {
            Set<EObject> visited = identitySet();
            ArrayDeque<EObject> pending = new ArrayDeque<>();
            visited.add(initial);
            pending.add(initial);
            while (!pending.isEmpty()) {
                for (EObject next : rows.get(pending.removeFirst()).targets) {
                    if (visited.add(next)) pending.addLast(next);
                }
            }
            for (EObject state : states) {
                if (!visited.contains(state)) {
                    problems.add("connected: state '" + value(state, "name")
                            + "' is unreachable from '" + value(initial, "name") + "'");
                }
            }
        }
        return List.copyOf(problems);
    }

    private static Set<EObject> identitySet() {
        return Collections.newSetFromMap(new IdentityHashMap<>());
    }

    private static boolean isType(EObject object, String type) {
        return object != null && !object.eIsProxy() && type.equals(object.eClass().getName())
                && object.eClass().getEPackage() != null
                && NS_URI.equals(object.eClass().getEPackage().getNsURI());
    }

    private static Object value(EObject owner, String feature) {
        var f = owner.eClass().getEStructuralFeature(feature);
        if (f == null) throw new IllegalArgumentException(owner.eClass().getName() + "." + feature + " missing");
        return owner.eGet(f, false);
    }

    private static boolean flag(EObject state, String feature) {
        if (value(state, feature) instanceof Boolean b) return b;
        throw new IllegalArgumentException("Expected a Boolean for State." + feature);
    }

    private static List<EObject> children(EObject parent, String feature, String type) {
        if (!(value(parent, feature) instanceof List<?> list)) {
            throw new IllegalArgumentException("Expected a collection for Automaton." + feature);
        }
        List<EObject> result = new ArrayList<>(list.size());
        for (Object element : list) {
            if (!(element instanceof EObject child) || !isType(child, type) || child.eContainer() != parent) {
                throw new IllegalArgumentException("Expected a local " + type + " in Automaton." + feature);
            }
            result.add(child);
        }
        return result;
    }

    private static EObject reference(EObject t, String feature, Set<EObject> local,
            String id, List<String> problems) {
        if (value(t, feature) instanceof EObject ref && !ref.eIsProxy() && local.contains(ref)) {
            return ref;
        }
        problems.add(id + "." + feature + " is missing, unresolved or outside this automaton");
        return null;
    }

    /** Accept ordinary paths, file URIs and Eclipse project paths, including /C:/... . */
    private static URI location(String path, IProject project) {
        if (path == null || path.isBlank()) throw new IllegalArgumentException("Missing file path");
        String name = path.replace('\\', '/');
        if (name.startsWith("file:")) {
            name = URI.createURI(name).toFileString();
            if (name == null) throw new IllegalArgumentException("Invalid file URI " + path);
        } else if (name.startsWith("platform:/resource/")) {
            URI platform = URI.createURI(name);
            if (project == null || !project.getName().equals(platform.segment(1))) return platform;
            name = platform.toPlatformString(true);
        }
        if (File.separatorChar == '\\') name = name.replaceFirst("^/+(?=[A-Za-z]:/)", "");
        File file = new File(name);
        if (project != null && project.getLocation() != null) {
            String prefix = "/" + project.getName() + "/";
            if (name.startsWith(prefix) && !file.isFile()) {
                file = new File(project.getLocation().toFile(), name.substring(prefix.length()));
            } else if (!file.isAbsolute()) {
                file = new File(project.getLocation().toFile(), name);
            }
        }
        return URI.createFileURI(file.getAbsolutePath());
    }
}
