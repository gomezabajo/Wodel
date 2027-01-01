package wodel.semantic.validation.lc.run;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.eclipse.core.resources.IProject;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.util.InternalEList;
import org.eclipse.emf.ecore.xmi.XMLHelper;
import org.eclipse.emf.ecore.xmi.XMLResource;
import org.eclipse.emf.ecore.xmi.impl.EcoreResourceFactoryImpl;
import org.eclipse.emf.ecore.xmi.impl.XMIHelperImpl;
import org.eclipse.emf.ecore.xmi.impl.XMIResourceImpl;

import wodel.semantic.validation.run.SemanticValidation;

/**
 * Semantic validation for Wodel's LogicCircuit models.
 * Each call checks one candidate. LCSemanticComparison handles equivalence.
 * All mutable validation state is local to the call.
 */
public class LCSemanticValidation extends SemanticValidation {
    private static final String NS_URI = "http://lc/1.0";

    public enum Profile {
        /** One self-contained circuit, Ecore structure and the four OCL invariants. */
        METAMODEL,
        /** Also require a named, acyclic, single-output circuit for CircuitUtils. */
        CIRCUIT_UTILS
    }

    private final Profile profile;

    /** Wodel constructs the extension through this public no-argument constructor. */
    public LCSemanticValidation() {
        this(Profile.CIRCUIT_UTILS);
    }

    public LCSemanticValidation(Profile profile) {
        this.profile = Objects.requireNonNull(profile);
    }

    @Override
    public String getName() {
        return "Logic circuit semantic validation";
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
                    || !NS_URI.equals(pkg.getNsURI()) || pkg.getEClassifier("LogicCircuit") == null) {
                return List.of("Expected LogicCircuit.ecore with namespace " + NS_URI);
            }
            resources.getPackageRegistry().put(NS_URI, pkg);

            Resource candidate = new CircuitResource(location(model, project));
            resources.getResources().add(candidate);
            // Handle forward references even when only one end of a wire is serialized.
            candidate.load(Map.of(XMLResource.OPTION_DEFER_IDREF_RESOLUTION, Boolean.TRUE));
            return findProblems(candidate);
        } catch (IOException | RuntimeException ex) {
            Throwable detail = ex;
            while (detail.getCause() != null && detail.getCause() != detail) {
                detail = detail.getCause();
            }
            return List.of("Cannot validate " + model + " using " + metamodel + " ("
                    + detail.getClass().getSimpleName() + "): " + detail.getMessage());
        } finally {
            // Release only resources created in this call, candidate before schema.
            List<Resource> owned = resources.getResources();
            for (int i = owned.size() - 1; i >= 0; i--) {
                owned.get(i).unload();
            }
            owned.clear();
        }
    }

    /**
     * EMF can silently replace a single-valued link on assignment, including
     * its inverse. Detect conflicts while loading, before that evidence is lost.
     */
    private static final class CircuitResource extends XMIResourceImpl {
        CircuitResource(URI uri) {
            super(uri);
        }

        @Override
        public void setID(EObject object, String id) {
            if (id != null) {
                EObject previous = getIDToEObjectMap().get(id);
                if (previous != null && previous != object) {
                    throw new IllegalArgumentException("Duplicate xmi:id '" + id + "'");
                }
            }
            super.setID(object, id);
        }

        @Override
        protected XMLHelper createXMLHelper() {
            return new XMIHelperImpl(this) {
                @Override
                public void setValue(EObject owner, EStructuralFeature feature, Object value, int position) {
                    if (feature instanceof EReference ref && value instanceof EObject other) {
                        checkSingle(owner, ref, other);
                        EReference inverse = ref.getEOpposite();
                        if (inverse != null && !other.eIsProxy() && ref.getEReferenceType().isInstance(other)) {
                            checkSingle(other, inverse, owner);
                        }
                    }
                    super.setValue(owner, feature, value, position);
                }
            };
        }

        private static void checkSingle(EObject owner, EReference ref, EObject target) {
            if (ref.isMany()) return;
            Object existing = owner.eGet(ref, false);
            if (existing != null && existing != target) {
                throw new IllegalArgumentException("Conflicting targets for "
                        + owner.eClass().getName() + "." + ref.getName());
            }
        }
    }

    /** Validate an already loaded resource without modifying or unloading it. */
    public List<String> findProblems(Resource model) {
        if (model == null) return List.of("No logic circuit model supplied");
        if (!model.getErrors().isEmpty()) {
            return List.of("XMI: " + model.getErrors().get(0).getMessage());
        }
        if (model.getContents().size() != 1 || !isType(model.getContents().get(0), "LogicCircuit")) {
            return List.of("Expected exactly one LogicCircuit::LogicCircuit root");
        }
        try {
            return new Inspection(model.getContents().get(0), profile).check();
        } catch (IllegalArgumentException | ClassCastException ex) {
            return List.of("Invalid circuit structure: " + ex.getMessage());
        }
    }

    /** A fresh instance is used for each model, including calls from parallel blocks. */
    private static final class Inspection {
        private final EObject root;
        private final boolean forComparison;
        private final List<String> problems = new ArrayList<>();
        private final Map<String, String> namedItems = new HashMap<>();
        private final Map<EObject, EObject> successor = new IdentityHashMap<>();
        private final Set<EObject> inputPins = identitySet();
        private final Set<EObject> outputPins = identitySet();
        private final Set<EObject> inputValues = identitySet();
        private final Set<EObject> outputValues = identitySet();
        private int finalOutputs;

        Inspection(EObject root, Profile profile) {
            this.root = root;
            forComparison = profile == Profile.CIRCUIT_UTILS;
        }

        List<String> check() {
            List<EObject> gates = children(root, "gates", "AND", "OR", "NOT");
            indexValues("inputValues", "InputValue", inputValues);
            indexValues("outputValues", "OutputValue", outputValues);

            // Index every pin before checking wires. A gate may refer to a later gate.
            for (int i = 0; i < gates.size(); i++) {
                checkGate(gates.get(i), "gates[" + i + "]");
            }
            for (EObject gate : gates) {
                for (Object in : many(gate, "input")) {
                    checkWire((EObject) in, "src", outputPins, "tar");
                }
                if (value(gate, "output") instanceof EObject out && outputPins.contains(out)) {
                    if (value(out, "tar") == null) {
                        finalOutputs++;
                    } else {
                        EObject target = checkWire(out, "tar", inputPins, "src");
                        if (target != null) successor.put(gate, target.eContainer());
                    }
                }
            }

            if (forComparison) {
                if (finalOutputs != 1) {
                    problems.add("single_output: expected one OutputPin without tar, found " + finalOutputs);
                }
                checkCycles(gates);
            }
            return List.copyOf(problems);
        }

        private void indexValues(String feature, String type, Set<EObject> local) {
            List<EObject> values = children(root, feature, type);
            for (int i = 0; i < values.size(); i++) {
                local.add(values.get(i));
                checkName(values.get(i), feature + "[" + i + "]", false);
            }
        }

        private void checkGate(EObject gate, String path) {
            String type = gate.eClass().getName();
            checkName(gate, path, true);
            List<EObject> inputs = children(gate, "input", "InputPin");
            int expected = type.equals("NOT") ? 1 : 2;
            if (inputs.size() != expected) {
                String rule = switch (type) {
                    case "AND" -> "and_two_input_pins";
                    case "OR" -> "or_two_input_pins";
                    default -> "not_one_input_pin";
                };
                problems.add(rule + ": " + describe(gate) + " expects " + expected
                        + " input pin(s), found " + inputs.size());
            }
            for (int i = 0; i < inputs.size(); i++) {
                EObject pin = inputs.get(i);
                inputPins.add(pin);
                checkName(pin, path + ".input[" + i + "]", true);
            }

            if (value(gate, "output") instanceof EObject pin && isType(pin, "OutputPin")
                    && pin.eContainer() == gate) {
                outputPins.add(pin);
                checkName(pin, path + ".output", true);
            } else {
                problems.add("Gate.output: " + describe(gate) + " requires one contained OutputPin");
            }

            // InputValue and OutputValue are optional. They do not designate terminal pins.
            for (Object ref : many(gate, "inputValue")) {
                if (!inputValues.contains(ref)) {
                    problems.add(path + ".inputValue must reference a local InputValue");
                }
            }
            Object ref = value(gate, "outputValue");
            if (ref != null && !outputValues.contains(ref)) {
                problems.add(path + ".outputValue must reference a local OutputValue");
            }
        }

        private void checkName(EObject item, String path, boolean usedByConverter) {
            String name = (String) value(item, "name");
            // NamedItem.name has lower bound zero. Two absent names still compare equal.
            String previous = namedItems.putIfAbsent(name, path);
            if (previous != null) {
                problems.add("diff_names: " + previous + " and " + path + " share "
                        + (name == null ? "an unset name" : "the name '" + name + "'"));
            }
            if (forComparison && usedByConverter && (name == null || name.isBlank())) {
                problems.add("circuit_name: " + path + " needs a nonblank gate or pin name");
            }
        }

        private EObject checkWire(EObject pin, String feature, Set<EObject> allowed, String inverse) {
            Object ref = value(pin, feature);
            if (ref == null) return null;  // A free pin is an external input or output.
            if (!(ref instanceof EObject other) || other.eIsProxy() || !allowed.contains(other)) {
                problems.add(describe(pin) + "." + feature + " is unresolved or outside this circuit");
                return null;
            }
            if (value(other, inverse) != pin) {
                problems.add("opposite: " + describe(pin) + "." + feature + " and "
                        + describe(other) + "." + inverse + " disagree");
                return null;
            }
            return other;
        }

        private void checkCycles(List<EObject> gates) {
            // Each gate has at most one successor. With one terminal and no cycles,
            // all gates necessarily feed the same result. Walk iteratively to handle
            // long chains and disconnected feedback loops without recursive evaluation.
            Set<EObject> done = identitySet();
            for (EObject start : gates) {
                if (done.contains(start)) continue;
                Set<EObject> path = identitySet();
                EObject gate = start;
                while (gate != null && !done.contains(gate)) {
                    if (!path.add(gate)) {
                        problems.add("cycle: feedback through " + describe(gate));
                        break;
                    }
                    gate = successor.get(gate);
                }
                done.addAll(path);
            }
        }
    }

    private static String describe(EObject obj) {
        return obj.eClass().getName() + " '" + value(obj, "name") + "'";
    }

    private static List<?> many(EObject owner, String feature) {
        Object raw = value(owner, feature);
        // Iterate without resolving proxies into resources outside the candidate.
        if (raw instanceof InternalEList<?> items) return items.basicList();
        if (raw instanceof List<?> list) return list;
        throw new IllegalArgumentException("Expected a collection for " + feature);
    }

    private static List<EObject> children(EObject parent, String feature, String... types) {
        List<EObject> result = new ArrayList<>();
        for (Object raw : many(parent, feature)) {
            if (!(raw instanceof EObject child) || child.eIsProxy() || child.eContainer() != parent) {
                throw new IllegalArgumentException("Invalid containment in " + feature);
            }
            boolean allowed = false;
            for (String type : types) {
                if (isType(child, type)) {
                    allowed = true;
                    break;
                }
            }
            if (!allowed) throw new IllegalArgumentException("Unexpected type in " + feature);
            result.add(child);
        }
        return result;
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

    /** Accept ordinary paths, file URIs and Eclipse project paths, including /C:/... . */
    private static URI location(String path, IProject project) {
        if (path == null || path.isBlank()) throw new IllegalArgumentException("Missing file path");
        String name = path.replace('\\', '/');
        if (name.startsWith("file:")) {
            name = URI.createURI(name).toFileString();
            if (name == null) throw new IllegalArgumentException("Invalid file URI " + path);
        } else if (name.startsWith("platform:/resource/")) {
            URI platform = URI.createURI(name);
            name = platform.toPlatformString(true);
            if (project == null || project.getLocation() == null || name == null
                    || !name.startsWith("/" + project.getName() + "/")) return platform;
            return URI.createFileURI(new File(project.getLocation().toFile(),
                    name.substring(project.getName().length() + 2)).getAbsolutePath());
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
