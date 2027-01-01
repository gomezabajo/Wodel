package wodel.utils.manager;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URL;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.random.RandomGenerator;
import java.util.LinkedHashSet;
import java.util.regex.Pattern;

import mutatorenvironment.AttributeOperation;
import mutatorenvironment.CloneObjectMutator;
import mutatorenvironment.CompleteTypeSelection;
import mutatorenvironment.CompositeMutator;
import mutatorenvironment.CreateObjectMutator;
import mutatorenvironment.LogicOperator;
import mutatorenvironment.MaxValueType;
import mutatorenvironment.MinValueType;
import mutatorenvironment.ModifyInformationMutator;
import mutatorenvironment.Mutator;
import mutatorenvironment.MutatorEnvironment;
import mutatorenvironment.ObSelectionStrategy;
import mutatorenvironment.ObjectEmitter;
import mutatorenvironment.Program;
import mutatorenvironment.RemoveObjectMutator;
import mutatorenvironment.RetypeObjectMutator;
import mutatorenvironment.SelectObjectMutator;
import mutatorenvironment.SelectSampleMutator;
import mutatorenvironment.SpecificClosureSelection;
import mutatorenvironment.SpecificObjectSelection;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.FileLocator;
import org.eclipse.core.runtime.IConfigurationElement;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.InvalidRegistryObjectException;
import org.eclipse.core.runtime.Platform;
import org.eclipse.emf.common.util.TreeIterator;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.ocl.pivot.ExpressionInOCL;
import org.eclipse.ocl.pivot.utilities.OCL;
import org.eclipse.ocl.pivot.utilities.ParserException;
import org.eclipse.ocl.pivot.utilities.PivotConstants;
import org.eclipse.ocl.xtext.essentialocl.EssentialOCLStandaloneSetup;
import org.osgi.framework.Bundle;
import wodel.registry.run.IRegistryPostprocessor;
import wodel.utils.commands.selection.strategies.RandomTypeSelection;
import wodel.utils.commands.strategies.AttributeConfigurationStrategy;
import wodel.utils.commands.strategies.MaxValueConfigurationStrategy;
import wodel.utils.commands.strategies.MinValueConfigurationStrategy;
import wodel.utils.commands.strategies.ReferenceConfigurationStrategy;
import wodel.utils.exceptions.AbstractCreationException;
import wodel.utils.exceptions.MaxSmallerThanMinException;
import wodel.utils.exceptions.MetaModelNotFoundException;
import wodel.utils.exceptions.ModelNotFoundException;
import wodel.utils.exceptions.ObjectNoTargetableException;
import wodel.utils.exceptions.ObjectNotContainedException;
import wodel.utils.exceptions.ReferenceNonExistingException;
import wodel.utils.exceptions.WrongAttributeTypeException;
import appliedMutations.AppMutation;
import appliedMutations.AppliedMutationsFactory;
import appliedMutations.AttributeChanged;
import appliedMutations.InformationChanged;
import appliedMutations.Mutations;
import appliedMutations.ObjectCloned;
import appliedMutations.ObjectCreated;
import appliedMutations.ObjectRemoved;
import appliedMutations.ObjectRetyped;
import appliedMutations.ReferenceChanged;
import appliedMutations.ReferenceSwap;
import appliedMutations.TargetReferenceChanged;

/**
 * @author Pablo Gomez-Abajo
 * 
 * MutatorUtils methods to get information of
 * the mutations
 * 
 */

public class MutatorUtils {
	
	private static final Object EPACKAGE_REGISTRY_LOCK = new Object();
	
	private static final Object CLASSES_LOCK = new Object();
	

	public static String[] mutatorTypeNames = {
			"CreateObjectMutator",
			"RemoveObjectMutator",
			"CreateReferenceMutator",
			"ModifySourceReferenceMutator",
			"ModifyTargetReferenceMutator",
			"RemoveRandomReferenceMutator",
			"RemoveSpecificReferenceMutator",
			"RemoveCompleteReferenceMutator",
			"ModifyInformationMutator",
			"SelectObjectMutator",
			"SelectSampleMutator",
			"CloneObjectMutator",
			"RetypeObjectMutator"
	};

	private static String[] mutatorOfClassTypeNames = {
			"CreateObjectMutator",
			"RemoveObjectMutator",
			"ModifyInformationMutator",
			"SelectObjectMutator",
			"SelectSampleMutator",
			"CloneObjectMutator",
			"RetypeObjectMutator"
	};
	
	private static String[] creationMutatorTypeNames = {
			"CreateObjectMutator",
			"CloneObjectMutator",
			"RetypeObjectMutator"
	};
	
	private static String[] modificationMutatorTypeNames = {
			"ModifyInformationMutator"
	};
	
	private static String[] referenceModificationMutatorTypeNames = {
			"ModifyInformationMutator",
			"ModifySourceReferenceMutator",
			"ModifyTargetReferenceMutator"
	};

	private static String[] deletionMutatorTypeNames = {
			"RemoveObjectMutator",
			"RetypeObjectMutator"
	};
	
	private static String[] mutatorWithStrategyTypeNames = {
		"RemoveObjectMutator",
		"CloneObjectMutator",
		"ModifyInformationMutator",
		"SelectObjectMutator",
		"ModifySourceReferenceMutator",
		"ModifyTargetReferenceMutator",
		"RetypeObjectMutator"
	};
	
	private static String[] registryMutationTypes = {
		"ObjectCreated",
		"ObjectRemoved",
		"ObjectCloned",
		"ObjectRetyped",
		"SourceReferenceChanged",
		"TargetReferenceChanged",
		"ReferenceCreated",
		"ReferenceRemoved",
		"InformationChanged",
		"AttributeChanged",
		"ReferenceSwap",
		"AttributeSwap"			
	};

	protected static class Operator {
		public String type;

		public Operator() {

		}
	}

	protected static class AttributeEvaluation extends Evaluation {
		public List<Object> values;
		public String type;

		public AttributeEvaluation() {

		}
	}

	protected static class ReferenceEvaluation extends Evaluation {
		public String attName;
		public String refName;
		public String refRefName;
		public Object value;
		public boolean container;
//		public int size;

		public ReferenceEvaluation() {

		}
	}

	protected static class Evaluation {
		public String name;
		public String operator;
	}

	protected static class Expression {
		public Evaluation first;
		public List<Operator> operator;
		public List<Evaluation> second;

		public Expression() {

		}
	}
	
	public static class MutationResults {
		private int numMutatorsApplied;
		private int numMutantsGenerated;
		
		private List<String> mutatorsApplied;
		
		public MutationResults() {
			
		}
		
		public int getNumMutatorsApplied() {
			return numMutatorsApplied;
		}
		
		public int getNumMutantsGenerated() {
			return numMutantsGenerated;
		}
		
		public List<String> getMutatorsApplied() {
			return mutatorsApplied;
		}
		public void setNumMutatorsApplied(int value) {
			numMutatorsApplied = value;
		}
		
		public void setNumMutantsGenerated(int value) {
			numMutantsGenerated = value;
		}
		
		public void setMutatorsApplied(List<String> value) {
			mutatorsApplied = value;
		}
	}
	
	protected static class MutatorConfiguration {
		public Map<String, List<AttributeConfigurationStrategy>> attsList;
		public Map<String, List<ReferenceConfigurationStrategy>> refsList;
		public Map<String, List<AttributeConfigurationStrategy>> attsRefList;
		public List<EObject> objsAttRef;
		
		public MutatorConfiguration() {
			
		}
	}
	
	public static void disposeResource(
	        Resource resource) {

	    if (resource == null) {
	        return;
	    }

	    ResourceSet resourceSet =
	        resource.getResourceSet();

	    try {
	        if (resource.isLoaded()) {
	            resource.unload();
	        }
	    }
	    finally {
	        if (resourceSet != null) {
	            resourceSet
	                .getResources()
	                .remove(resource);
	        }
	    }
	}
	
	public static final class OwnedResourceScope implements AutoCloseable {

		private final Set<Resource> resources = Collections.newSetFromMap(new IdentityHashMap<>());

		public OwnedResourceScope() {
		}

		public <T extends Resource> T own(T resource) {

			if (resource != null) {

				resources.add(resource);
			}

			return resource;
		}

		public void release(Resource resource) {

			if (resource == null) {
				return;
			}

			if (resources.remove(resource)) {

				disposeTemporaryResource(resource);
			}
		}

		@Override
		public void close() {

			/*
			 * Dispose in reverse ownership order. This is generally friendlier to
			 * dependency chains.
			 */
			List<Resource> snapshot = new ArrayList<>(resources);

			Collections.reverse(snapshot);

			for (Resource resource : snapshot) {

				disposeTemporaryResource(resource);
			}

			resources.clear();
		}
	}
	
	/**
	 * Gets a random int in the given range
	 * @param range
	 * @return
	 */
	protected int getRandom(
	        int range) {

	    if (range <= 0) {

	        throw new IllegalArgumentException(
	            "range must be greater than zero");
	    }

	    if (range == 1) {

	        return 0;
	    }

	    return WodelRandomContext
	        .currentOrDefault()
	        .nextInt(
	            range);
	}
	/**
	 * Gets a random string
	 * @param min
	 * @param max
	 * @return
	 */
	public static String getRandomString(
	        int min,
	        int max) {

	    RandomGenerator random =
	        WodelRandomContext
	            .currentOrDefault();

	    int size =
	        random.nextInt(
	            min,
	            max);

	    StringBuilder value =
	        new StringBuilder(
	            size);

	    for (int i = 0;
	         i < size;
	         i++) {

	        int newChar =
	            random.nextInt(
	                32,
	                126);

	        while (!Character.isLetter(
	                newChar)) {

	            newChar =
	                random.nextInt(
	                    32,
	                    126);
	        }

	        value.append(
	            (char) newChar);
	    }

	    return value.toString();
	}

	/**
	 * Gets a random int in the min,max interval
	 * @param min
	 * @param max
	 * @return
	 */
	public static int getRandomInt(
	        int min,
	        int max) {

	    if (min == 0
	            && max == 0) {

	        return 0;
	    }

	    if (max <= min) {

	        throw new IllegalArgumentException(
	            "max must be greater than min");
	    }

	    return WodelRandomContext
	        .currentOrDefault()
	        .nextInt(
	            min,
	            max);
	}
	/**
	 * Gets a random int in the min,max interval
	 * @param min
	 * @param max
	 * @return
	 */
	public static int getRandomInt(int min, int max, List<Double> skipValues) {
		int value = 0;
		if (min == 0 && max == 0) {
			value = 0;
		}
		else {
			List<Integer> values = new ArrayList<Integer>();
			for (int m = min; m < max; m++) {
				if (!skipValues.contains(1.0 * m)) {
					values.add(m);
				}
			}
			if (values.size() > 0) {
				value = values.get(ModelManager.getRandomIndex(values));
			}
			else {
				value = Integer.MIN_VALUE;
			}
		}
		return value;
	}
	
	/**
	 * Gets a random double in the min,max interval
	 * @param min
	 * @param max
	 * @return
	 */
	public static double getRandomDouble(double min, double max) {
		double value = 0.0;
		if (min == 0.0 && max == 0.0) {
			value = 0.0;
		}
		else {
			int minInt = (int) Math.floor(min * 100);
			int maxInt = (int) Math.floor(max * 100);
			if (minInt == 0 && maxInt == 0) {
				value = 0.0;
			}
			else {
				int rn = ModelManager.rn.nextInt(maxInt - minInt) + minInt;
				value = rn / 100.0;
			}
		}
		return value;
	}
	
	public static EObject recoverLocalObject(
	        Resource targetResource,
	        EObject sourceObject) {

	    if (targetResource == null
	            || sourceObject == null) {

	        return null;
	    }

	    EObject recovered =
	        MutatorUtils.recoverObject(
	            targetResource,
	            sourceObject);

	    if (recovered == null) {

	        recovered =
	            ModelManager.getObject(
	                targetResource,
	                sourceObject);
	    }

	    /*
	     * Crucial:
	     *
	     * For a clone-local recovery we must NEVER silently fall
	     * back to an EObject belonging to an older Resource.
	     */
	    if (recovered == null) {

	        return null;
	    }

	    if (recovered.eResource()
	            != targetResource) {

	        return null;
	    }

	    return recovered;
	}
	
	public static EObject recoverLocalObject(
	        List<Resource> targetResources,
	        EObject sourceObject) {

	    if (targetResources == null
	            || sourceObject == null) {
	        return null;
	    }

	    for (Resource targetResource :
	            targetResources) {

	        EObject recovered =
	            recoverLocalObject(
	                targetResource,
	                sourceObject);

	        if (recovered != null) {
	            return recovered;
	        }
	    }

	    return null;
	}

	public static EObject recoverObject(
	        Resource currentModel,
	        EObject storedObject) {

	    if (storedObject == null) {
	        return null;
	    }

	    EObject recovered =
	        ModelManager.getObject(
	            currentModel,
	            storedObject);

	    return recovered != null
	        ? recovered
	        : storedObject;
	}
	
	public static EObject recoverObject(
	        List<Resource> currentModels,
	        EObject storedObject) {

	    if (storedObject == null) {
	        return null;
	    }
	    
	    for (Resource currentModel : currentModels) {

	    EObject recovered =
	        ModelManager.getObject(
	            currentModel,
	            storedObject);
	    if (recovered != null) {
	    	return recovered;
	    }
	    }
	    return null;
	}
	
	public static String debugEObject(
	        EObject object) {

	    if (object == null) {
	        return "null";
	    }

	    StringBuilder result =
	        new StringBuilder();

	    result.append(
	        object.eClass().getName());

	    Resource resource =
	        object.eResource();

	    if (resource != null) {

	        result.append("#");

	        try {
	            result.append(
	                resource.getURIFragment(
	                    object));
	        }
	        catch (Exception e) {
	            result.append(
	                "<no-fragment>");
	        }
	    }


	    EStructuralFeature nameFeature =
	        object.eClass()
	            .getEStructuralFeature(
	                "name");

	    if (nameFeature != null) {

	        Object name =
	            object.eGet(
	                nameFeature);

	        result.append(
	            "[name=")
	            .append(name)
	            .append("]");
	    }

	    return result.toString();
	}
	
	public static Resource currentModel(
	        List<Resource> models) {

	    if (models == null || models.isEmpty()) {
	        return null;
	    }

	    for (int i = models.size() - 1;
	            i >= 0;
	            i--) {

	        Resource model = models.get(i);

	        if (model != null) {
	            return model;
	        }
	    }

	    return null;
	}
	
	/**
	 * Returns true when the selection/mutation represented by {@code object}
	 * depends, directly or indirectly, on an additional read-only resource
	 * declared with:
	 *
	 *     from <resource> resources
	 *
	 * The dependency may arise either:
	 *
	 * 1. through the selection/container chain:
	 *
	 *     cl  = select one EClass from output resources
	 *     att = select one EAttribute in cl->eAllAttributes
	 *
	 * or:
	 *
	 * 2. through a predicate/expression that refers to a variable previously
	 *    selected from an additional resource:
	 *
	 *     iiv = select one IntentIntentValue
	 *           from annotation resources
	 *
	 *     i2 = select one Intent
	 *          where {self = iiv->intent2}
	 *
	 * In the second example, i2 itself is selected from the mutable model, but
	 * its predicate depends on iiv and therefore on the "annotation" resource.
	 *
	 * @param object mutator, selection, expression or container from which the
	 *               dependency chain is to be inspected
	 * @return true if the complete semantic dependency chain reaches an
	 *         additional resource
	 */
	public static boolean closureHasAdditionalResources(
	        EObject object) {

	    Set<EObject> visited =
	        Collections.newSetFromMap(
	            new IdentityHashMap<EObject, Boolean>());

	    return closureHasAdditionalResources(
	        object,
	        visited);
	}


	/**
	 * Recursive implementation of closureHasAdditionalResources.
	 */
	private static boolean closureHasAdditionalResources(
	        EObject object,
	        Set<EObject> visited) {

	    if (object == null) {
	        return false;
	    }

	    /*
	     * Avoid loops caused by cross-references between
	     * expressions, mutators and selection strategies.
	     */
	    if (!visited.add(object)) {
	        return false;
	    }

	    String className =
	        object.eClass().getName();

	    /*
	     * ---------------------------------------------------------
	     * 1. Direct origin from an additional resource
	     * ---------------------------------------------------------
	     *
	     * Example:
	     *
	     *   cl = select one EClass from output resources
	     *
	     * A RandomTypeSelection with a non-null "resource"
	     * directly introduces an additional read-only resource.
	     */
	    if ("RandomTypeSelection".equals(className)) {

	        EStructuralFeature resourceFeature =
	            object.eClass()
	                  .getEStructuralFeature("resource");

	        if (resourceFeature != null) {

	            Object resource =
	                object.eGet(resourceFeature);

	            if (resource instanceof String) {
	                if (!((String) resource).isBlank()) {
	                    return true;
	                }
	            }
	            else if (resource instanceof List<?>) {
	                if (!((List<?>) resource).isEmpty()) {
	                    return true;
	                }
	            }
	            else if (resource != null) {
	                return true;
	            }
	        }
	    }

	    /*
	     * ---------------------------------------------------------
	     * 2. Explicit Wodel selection dependencies
	     * ---------------------------------------------------------
	     */

	    /*
	     * A specific selection normally refers to the object
	     * produced by another selection/mutator.
	     *
	     * Example:
	     *
	     *   cl  = select one EClass from output resources
	     *   att = select one EAttribute in cl->eAllAttributes
	     */
	    if ("SpecificObjectSelection".equals(className)
	            || "SpecificClosureSelection".equals(className)) {

	        EObject objSel =
	            getEObjectFeature(
	                object,
	                "objSel");

	        if (closureHasAdditionalResources(
	                objSel,
	                visited)) {

	            return true;
	        }
	    }

	    /*
	     * A SelectObjectMutator may depend on its object selection
	     * and/or on its container selection.
	     *
	     * IMPORTANT:
	     *
	     * We do not return immediately after checking these fields
	     * because the mutator may additionally depend on an
	     * additional resource through its where-expression.
	     */
	    if ("SelectObjectMutator".equals(className)) {

	        EObject selection =
	            getEObjectFeature(
	                object,
	                "object");

	        if (closureHasAdditionalResources(
	                selection,
	                visited)) {

	            return true;
	        }

	        EObject container =
	            getEObjectFeature(
	                object,
	                "container");

	        if (closureHasAdditionalResources(
	                container,
	                visited)) {

	            return true;
	        }
	    }

	    /*
	     * A sample selection may itself depend on a resource-based
	     * selection.
	     */
	    if ("SelectSampleMutator".equals(className)) {

	        EObject selection =
	            getEObjectFeature(
	                object,
	                "object");

	        if (closureHasAdditionalResources(
	                selection,
	                visited)) {

	            return true;
	        }
	    }

	    /*
	     * ---------------------------------------------------------
	     * 3. Walk the contained semantic/expression tree
	     * ---------------------------------------------------------
	     *
	     * This is what enables cases such as:
	     *
	     *   self = iiv->intent2
	     *
	     * The expression is contained somewhere below the current
	     * selection/mutator, even though it is not its container.
	     *
	     * eContents() is deliberately used instead of eContainer():
	     * we descend only through this operation's semantic subtree
	     * and never walk upwards to Program, which would make every
	     * resource declaration visible and create false positives.
	     */
	    for (EObject child : object.eContents()) {

	        if (closureHasAdditionalResources(
	                child,
	                visited)) {

	            return true;
	        }
	    }

	    /*
	     * ---------------------------------------------------------
	     * 4. Follow semantic cross-references
	     * ---------------------------------------------------------
	     *
	     * Expression nodes such as the one representing:
	     *
	     *     iiv->intent2
	     *
	     * normally contain a cross-reference to the declaration /
	     * mutator that produced iiv.
	     *
	     * eContents() cannot follow that reference because it is
	     * non-containment, so inspect non-containment references too.
	     *
	     * We intentionally do NOT follow arbitrary Ecore references
	     * such as the structuralFeature corresponding to "intent2".
	     * What matters is the Wodel semantic dependency on iiv.
	     */
	    for (EReference reference :
	            object.eClass().getEAllReferences()) {

	        if (reference.isContainment()
	                || reference.isContainer()) {

	            continue;
	        }

	        Object value;

	        try {
	            /*
	             * false avoids unnecessarily resolving unrelated
	             * external proxies while walking the Wodel AST.
	             */
	            value = object.eGet(reference, false);
	        }
	        catch (RuntimeException exception) {
	            continue;
	        }

	        if (value instanceof EObject) {

	            EObject target =
	                (EObject) value;

	            if (isWodelSemanticDependency(
	                    object,
	                    target)
	                    && closureHasAdditionalResources(
	                        target,
	                        visited)) {

	                return true;
	            }
	        }
	        else if (value instanceof List<?>) {

	            for (Object element :
	                    (List<?>) value) {

	                if (!(element instanceof EObject)) {
	                    continue;
	                }

	                EObject target =
	                    (EObject) element;

	                if (isWodelSemanticDependency(
	                        object,
	                        target)
	                        && closureHasAdditionalResources(
	                            target,
	                            visited)) {

	                    return true;
	                }
	            }
	        }
	    }

	    return false;
	}


	/**
	 * Returns true when {@code target} is a semantic element of the Wodel
	 * specification that should be followed while computing dependency
	 * provenance.
	 *
	 * References into Ecore (EClass, EReference, EAttribute, ...), such as
	 * the structural feature "intent2", are deliberately ignored. What we
	 * want to follow is the reference from the expression to the Wodel
	 * variable/mutator that produced "iiv".
	 */
	private static boolean isWodelSemanticDependency(
	        EObject source,
	        EObject target) {

	    if (target == null
	            || target.eClass() == null) {

	        return false;
	    }

	    EPackage targetPackage =
	        target.eClass().getEPackage();

	    /*
	     * Ignore references into Ecore itself.
	     *
	     * For:
	     *
	     *     iiv->intent2
	     *
	     * "intent2" may resolve to an EReference from the
	     * Annotation metamodel. That is not the dependency we are
	     * looking for.
	     */
	    if (targetPackage != null
	            && "http://www.eclipse.org/emf/2002/Ecore"
	                .equals(targetPackage.getNsURI())) {

	        return false;
	    }

	    /*
	     * Normally references between variables, selections,
	     * expressions and mutators belong to the same Wodel
	     * specification Resource.
	     */
	    if (source != null
	            && source.eResource() != null
	            && target.eResource() != null
	            && source.eResource()
	                     != target.eResource()) {

	        return false;
	    }

	    return true;
	}


	/**
	 * Safely obtains an EObject-valued structural feature.
	 */
	private static EObject getEObjectFeature(
	        EObject object,
	        String featureName) {

	    if (object == null
	            || featureName == null) {

	        return null;
	    }

	    EStructuralFeature feature =
	        object.eClass()
	              .getEStructuralFeature(
	                  featureName);

	    if (feature == null) {
	        return null;
	    }

	    Object value =
	        object.eGet(feature);

	    return value instanceof EObject
	        ? (EObject) value
	        : null;
	}
	
	/**
	 * Returns true when the selection chain represented by {@code object}
	 * ultimately depends on a RandomTypeSelection that selects objects from
	 * an additional read-only resource declared with:
	 *
	 *     from <resource> resources
	 *
	 * Typical example:
	 *
	 *     cl  = select one EClass from output resources
	 *     att = select one EAttribute in cl->eAllAttributes
	 *
	 * Calling this method with the container selection of {@code att}
	 * returns true because {@code cl} originates from the additional
	 * resource "output".
	 *
	 * @param object selection object / container from which the dependency
	 *               chain is to be inspected
	 * @return true if the chain originates from an additional resource
	 */
	
	/*public static boolean closureHasAdditionalResources(
	public static boolean selectionOriginatesFromAdditionalResources(
	        EObject object) {

	    Set<EObject> visited =
	        Collections.newSetFromMap(
	            new IdentityHashMap<EObject, Boolean>());

	    return closureHasAdditionalResources(
	        object,
	        visited);
	}
	*/

	/**
	 * Recursive implementation of closureHasAdditionalResources.
	 */
	//private static boolean closureHasAdditionalResources(
	private static boolean selectionOriginatesFromAdditionalResources(
	        EObject object,
	        Set<EObject> visited) {

	    if (object == null) {
	        return false;
	    }

	    /*
	     * Avoid loops caused by cross references between
	     * mutators and selection strategies.
	     */
	    if (!visited.add(object)) {
	        return false;
	    }

	    String className =
	        object.eClass().getName();
	    /*
	     * This is the construct that directly introduces
	     * an additional read-only resource:
	     *
	     *   select one EClass from output resources
	     */
	    if ("RandomTypeSelection".equals(className)) {

	        EStructuralFeature resourceFeature =
	            object.eClass()
	                  .getEStructuralFeature("resource");

	        if (resourceFeature != null) {

	            Object resource =
	                object.eGet(resourceFeature);

	            if (resource != null) {
	                return true;
	            }
	        }

	        return false;
	    }

	    /*
	     * A specific selection refers to an object emitted
	     * by a previous mutator:
	     *
	     *   cl->eAllAttributes
	     *
	     * Follow cl back to the mutator that selected it.
	     */
	    if ("SpecificObjectSelection".equals(className)
	            || "SpecificClosureSelection".equals(className)) {

	        EObject objSel =
	            getEObjectFeature(
	                object,
	                "objSel");

	        return closureHasAdditionalResources(
	            objSel,
	            visited);
	    }

	    /*
	     * A SelectObjectMutator can obtain its selected
	     * EObject either directly from its object selection
	     * or indirectly through its container.
	     *
	     * Example:
	     *
	     *   cl =
	     *      select one EClass
	     *      from output resources
	     *
	     * object -> RandomTypeSelection(resource=output)
	     */
	    if ("SelectObjectMutator".equals(className)) {

	        EObject selection =
	            getEObjectFeature(
	                object,
	                "object");

	        if (closureHasAdditionalResources(
	                selection,
	                visited)) {

	            return true;
	        }

	        EObject container =
	            getEObjectFeature(
	                object,
	                "container");

	        return closureHasAdditionalResources(
	            container,
	            visited);
	    }

	    /*
	     * A sample selection may itself depend on a
	     * resource-based selection.
	     */
	    if ("SelectSampleMutator".equals(className)) {

	        EObject selection =
	            getEObjectFeature(
	                object,
	                "object");

	        return closureHasAdditionalResources(
	            selection,
	            visited);
	    }

	    return false;
	}


	/**
	 * Safely obtains an EObject-valued structural feature.
	 */
/*	private static EObject getEObjectFeature(
	        EObject object,
	        String featureName) {

	    if (object == null
	            || featureName == null) {

	        return null;
	    }

	    EStructuralFeature feature =
	        object.eClass()
	              .getEStructuralFeature(
	                  featureName);

	    if (feature == null) {
	        return null;
	    }

	    Object value =
	        object.eGet(feature);

	    return value instanceof EObject
	        ? (EObject) value
	        : null;
	}
*/
	
	/**
	 * TRUE only when the EObject selected by this mutator
	 * actually originates from an additional resource.
	 *
	 * Examples:
	 *
	 * cl  = select one EClass from output resources    -> true
	 * att = select one EAttribute in cl->...           -> true
	 *
	 * i2  = select one Intent
	 *       where self = iiv->intent2                  -> false
	 */
	public static boolean
	selectionOriginatesFromAdditionalResources(
	        EObject object) {

	    Set<EObject> visited =
	        Collections.newSetFromMap(
	            new IdentityHashMap<>());

	    return selectionOriginatesFromAdditionalResources(
	        object,
	        visited);
	}
	/**
	 * evaluateFirstAttribute evaluates the attribute expression
	 * @param attev
	 * @param candidates
	 * @param selected
	 */
	private static void evaluateFirstAttribute(AttributeEvaluation attev, List<EObject> candidates, Set<EObject> selected) {
		for (EObject candidate : candidates) {
			if (attev.operator.equals("equals")) {
				for (EAttribute att : candidate.eClass().getEAllAttributes()) {
					if (att.getName().equals(attev.name)) {
						if (candidate.eGet(att) != null) {
							for (Object value : attev.values) {
								if (value == null) {
									continue;
								}
								if (candidate.eGet(att).equals(value) || candidate.eGet(att).toString().equals(value.toString())) {
									if (!selected.contains(candidate)) {
										selected.add(candidate);
									}
								}
							}
						}
					}
				}
			}
			if (attev.operator.equals("different")) {
				for (EAttribute att :
		            candidate.eClass()
		                     .getEAllAttributes()) {

		        if (!att.getName()
		                .equals(attev.name)) {
		            continue;
		        }

		        Object actual =
		            candidate.eGet(att);

		        if (actual == null) {
		            continue;
		        }

		        boolean differentFromAll =
		            true;

		        for (Object value :
		                attev.values) {

		            if (value == null) {
		                continue;
		            }

		            if (actual.equals(value)
		                    ||
		                actual.toString()
		                      .equals(
		                          value.toString())) {

		                differentFromAll =
		                    false;

		                break;
		            }
		        }

		        if (differentFromAll
		                &&
		            !selected.contains(
		                candidate)) {

		            selected.add(candidate);
		        }
		    }
			}
			if (attev.operator.equals("in")) {
				for (int i = 0; i < attev.values.size(); i++) {
					for (EAttribute att : candidate.eClass().getEAllAttributes()) {
						if (att.getName().equals(attev.name)) {
							if (candidate.eGet(att) != null) {
								if (candidate.eGet(att).equals(attev.values.get(i)) || candidate.eGet(att).toString().equals(attev.values.get(i).toString())) {
									if (!selected.contains(candidate)) {
										selected.add(candidate);
									}
								}
							}
						}
					}
				}
			}
		}		
	}
	
	/**
	 * evaluateFirstReferenceEquals evaluates the reference expression
	 * when the operator is '='
	 * @param refev
	 * @param candidate
	 * @param selected
	 */
	private static void evaluateFirstReferenceEquals(ReferenceEvaluation refev, EObject candidate, Set<EObject> selected) {
//		if (refev.size != 0) {
//			EObject container = candidate.eContainer();
//			EReference ref = ModelManager.getReferenceBetweenObjects(container, candidate);
//			Object ob = container.eGet(ref);
//			if (ob instanceof EObject) {
//				if (refev.size == 1) {
//					selected.add(candidate);
//				}
//			}
//			if (ob instanceof List<?>) {
//				List<EObject> values = (List<EObject>) ob;
//				if (values.size() == refev.size) {
//					selected.add(candidate);
//				}
//			}
//			return;
//		}
		if (refev.name == null) {
			if (refev.container == false) {
				if (refev.value instanceof EObject) {
					if (EcoreUtil.equals(candidate, (EObject) refev.value)) {
						if (!selected.contains(candidate)) {
							selected.add(candidate);
						}
					}
					else if (candidate.eIsProxy()) {
						EObject resolve = EcoreUtil.resolve((EObject) refev.value, candidate.eResource().getResourceSet());
						if (resolve != null && EcoreUtil.equals(candidate, resolve)) {
							if (!selected.contains(candidate)) {
								selected.add(candidate);
							}
						}
					}
					else if (((EObject) refev.value).eIsProxy()) {
						EObject resolve = EcoreUtil.resolve((EObject) refev.value, candidate.eResource().getResourceSet());
						if (resolve != null && EcoreUtil.equals(candidate, resolve)) {
							if (!selected.contains(candidate)) {
								selected.add(candidate);
							}
						}
					}
				}
				if (refev.value instanceof List<?>) {
					for (EObject refevvalue : (List<EObject>) refev.value) { 
						if (EcoreUtil.equals(candidate, refevvalue)) {
							if (!selected.contains(candidate)) {
								selected.add(candidate);
							}
						}
						else if (candidate.eIsProxy()) {
							EObject resolve = EcoreUtil.resolve(refevvalue, candidate.eResource().getResourceSet());
							if (resolve != null && EcoreUtil.equals(candidate, resolve)) {
								if (!selected.contains(candidate)) {
									selected.add(candidate);
								}
							}
						}
						else if (refevvalue.eIsProxy()) {
							EObject resolve = EcoreUtil.resolve(refevvalue, candidate.eResource().getResourceSet());
							if (resolve != null && EcoreUtil.equals(candidate, resolve)) {
								if (!selected.contains(candidate)) {
									selected.add(candidate);
								}
							}
						}
					}
				}
			}
			else {
				if (refev.value instanceof EObject) {
					if (candidate.eContainer() != null) {
						if (EcoreUtil.equals(candidate.eContainer(), (EObject) refev.value)) {
							if (!selected.contains(candidate)) {
								selected.add(candidate);
							}
						}
						else if (candidate.eIsProxy()) {
							EObject resolve = EcoreUtil.resolve((EObject) refev.value, candidate.eResource().getResourceSet());
							if (resolve != null && EcoreUtil.equals(candidate.eContainer(), resolve)) {
								if (!selected.contains(candidate)) {
									selected.add(candidate);
								}
							}
						}
						else if (((EObject) refev.value).eIsProxy()) {
							EObject resolve = EcoreUtil.resolve((EObject) refev.value, candidate.eResource().getResourceSet());
							if (resolve != null && EcoreUtil.equals(candidate.eContainer(), resolve)) {
								if (!selected.contains(candidate)) {
									selected.add(candidate);
								}
							}
						}
					}
				}
				if (refev.value instanceof List<?>) {
					for (EObject refevvalue : (List<EObject>) refev.value) {
						if (EcoreUtil.equals(candidate.eContainer(), refevvalue)) {
							if (!selected.contains(candidate)) {
								selected.add(candidate);
							}
						}
						else if (candidate.eIsProxy()) {
							EObject resolve = EcoreUtil.resolve(refevvalue, candidate.eResource().getResourceSet());
							if (resolve != null && EcoreUtil.equals(candidate.eContainer(), resolve)) {
								if (!selected.contains(candidate)) {
									selected.add(candidate);
								}
							}
						}
						else if (refevvalue.eIsProxy()) {
							EObject resolve = EcoreUtil.resolve(refevvalue, candidate.eResource().getResourceSet());
							if (resolve != null && EcoreUtil.equals(candidate.eContainer(), resolve)) {
								if (!selected.contains(candidate)) {
									selected.add(candidate);
								}
							}
						}
					}
				}
			}
		} else {
			if (refev.refName == null) {
				if (refev.attName == null) {
					for (EReference ref : candidate.eClass().getEAllReferences()) {
						if (ref.getName().equals(refev.name)) {
							if (refev.value == null) {
								if (candidate.eGet(ref) instanceof List<?>) {
									List<EObject> objects = (List<EObject>) candidate.eGet(ref);
									if (objects.size() == 0) {
										if (!selected.contains(candidate)) {
											selected.add(candidate);
										}
									}
								}
								else {
									if (candidate.eGet(ref) == null) {
										if (!selected.contains(candidate)) {
											selected.add(candidate);
										}
									}
								}
							} else {
								if (candidate.eGet(ref) instanceof List<?>) {
									List<EObject> objects = new ArrayList<EObject>();
									objects.addAll((List<EObject>) candidate.eGet(ref));
									if (refev.value instanceof List<?>) {
										boolean b = true;
										for (EObject obj : (List<EObject>) refev.value) {
											if (!objects.contains(obj)) {
												b = false;
												break;
											}
											objects.remove(obj);
										}
										if (b == true && objects.size() == 0) {
											if (!selected.contains(candidate)) {
												selected.add(candidate);
											}
										}
										else if (b == false && candidate.eIsProxy()) {
											objects.clear();
											objects.addAll((List<EObject>) candidate.eGet(ref));
											b = true;
											for (EObject obj : (List<EObject>) refev.value) {
												EObject resolve = EcoreUtil.resolve(obj, candidate.eResource().getResourceSet());
												if (resolve != null) {
													if (!objects.contains(resolve)) {
														b = false;
														break;
													}
													objects.remove(resolve);
												}
											}
											if (b == true && objects.size() == 0) {
												if (!selected.contains(candidate)) {
													selected.add(candidate);
												}
											}
										}
										else if (b == false) {
											objects.clear();
											objects.addAll((List<EObject>) candidate.eGet(ref));
											b = true;
											for (EObject refevvalue : (List<EObject>) refev.value) {
												if (refevvalue.eIsProxy()) {
													EObject resolve = EcoreUtil.resolve(refevvalue, candidate.eResource().getResourceSet());
													if (resolve != null) {
														if (!objects.contains(resolve)) {
															b = false;
															break;
														}
														objects.remove(resolve);
													}
												}
											}
											if (b == true && objects.size() == 0) {
												if (!selected.contains(candidate)) {
													selected.add(candidate);
												}
											}
										}
									}
									else {
										EObject object = (EObject) refev.value;
										if (objects.contains(object)) {
											if (!selected.contains(candidate)) {
												selected.add(candidate);
											}
										}
										else if (candidate.eIsProxy()) {
											EObject resolve = EcoreUtil.resolve(object, candidate.eResource().getResourceSet());
											if (resolve != null && objects.contains(resolve)) {
												if (!selected.contains(candidate)) {
													selected.add(candidate);
												}
											}
										}
										else if (object.eIsProxy()) {
											EObject resolve = EcoreUtil.resolve(object, candidate.eResource().getResourceSet());
											if (resolve != null && objects.contains(resolve)) {
												if (!selected.contains(candidate)) {
													selected.add(candidate);
												}
											}
										}
									}
								}
								else {
									if (candidate.eGet(ref) instanceof EObject) {
										EObject object = (EObject) candidate.eGet(ref);
										if (refev.value instanceof List<?>) {
											List<EObject> objects = (List<EObject>) refev.value;
											if (objects.contains(object)) {
												if (!selected.contains(candidate)) {
													selected.add(candidate);
												}
											}
											else if (candidate.eIsProxy()) {
												EObject resolve = EcoreUtil.resolve(object, candidate.eResource().getResourceSet());
												if (resolve != null && objects.contains(resolve)) {
													if (!selected.contains(candidate)) {
														selected.add(candidate);
													}
												}
											}
											else if (object.eIsProxy()) {
												EObject resolve = EcoreUtil.resolve(object, candidate.eResource().getResourceSet());
												if (resolve != null && objects.contains(resolve)) {
													if (!selected.contains(candidate)) {
														selected.add(candidate);
													}
												}
											}
										}
										else if (refev.value instanceof EObject) {
											if (EcoreUtil.equals(object, (EObject) refev.value)) {
												if (!selected.contains(candidate)) {
													selected.add(candidate);
												}
											}
											else if (object.eIsProxy()) {
												EObject resolve = EcoreUtil.resolve(object, ((EObject) refev.value).eResource().getResourceSet());
												if (resolve != null && EcoreUtil.equals((EObject) refev.value, resolve)) {
													if (!selected.contains(candidate)) {
														selected.add(candidate);
													}
												}
											}
											else if (((EObject) refev.value).eIsProxy()) {
												EObject resolve = EcoreUtil.resolve((EObject) refev.value, candidate.eResource().getResourceSet());
												if (resolve != null && EcoreUtil.equals(object, resolve)) {
													if (!selected.contains(candidate)) {
														selected.add(candidate);
													}
												}
											}
										}
									}
								}
							}
						}
					}
				}
				else {
					for (EReference ref : candidate.eClass().getEAllReferences()) {
						if (ref.getName().equals(refev.name)) {
							if (candidate.eGet(ref) != null) {
								if (candidate.eGet(ref) instanceof EObject) {
									EObject object = (EObject) candidate.eGet(ref);
									for (EAttribute att : object.eClass().getEAllAttributes()) {
										if (att.getName().equals(refev.attName)) {
											if (refev.value == null) {
												if (object.eGet(att) == null) {
													if (!selected.contains(candidate)) {
														selected.add(candidate);
													}
												}
											}
											else {
												Object val = object.eGet(att);
												if (val instanceof EEnumLiteral) {
													val = ((EEnumLiteral) val).getLiteral();
												}
												if (val.equals(refev.value)) {
													if (!selected.contains(candidate)) {
														selected.add(candidate);
													}
												}
											}
										}
									}
								}
								if (candidate.eGet(ref) instanceof List<?>) {
									List<EObject> objects = (List<EObject>) candidate.eGet(ref);
									for (EObject object : objects) {
										for (EAttribute att : object.eClass().getEAllAttributes()) {
											if (att.getName().equals(refev.attName)) {
												if (refev.value == null) {
													if (object.eGet(att) == null) {
														if (!selected.contains(candidate)) {
															selected.add(candidate);
														}
													}
												}
												else {
													Object val = object.eGet(att);
													if (val instanceof EEnumLiteral) {
														val = ((EEnumLiteral) val).getLiteral();
													}
													if (val.equals(refev.value)) {
														if (!selected.contains(candidate)) {
															selected.add(candidate);
														}
													}
												}
											}
										}
									}
								}
							}
						}
					}
				}
			}
			else {
				if (refev.refRefName == null) {
					for (EReference ref : candidate.eClass().getEAllReferences()) {
						if (ref.getName().equals(refev.name)) {
							if (candidate.eGet(ref) != null) {
								if (candidate.eGet(ref) instanceof EObject) {
									EObject object = (EObject) candidate.eGet(ref);
									for (EReference reff : object.eClass().getEAllReferences()) {
										if (reff.getName().equals(refev.refName)) {
											if (refev.value == null) {
												if (object.eGet(reff) instanceof EObject) {
													EObject obj = (EObject) object.eGet(reff);
													if (obj == null) {
														if (!selected.contains(candidate)) {
															selected.add(candidate);
														}
													}
												}
												if (object.eGet(reff) instanceof List<?>) {
													List<EObject> objs = (List<EObject>) object.eGet(reff);
													if (objs.size() == 0) {
														if (!selected.contains(candidate)) {
															selected.add(candidate);
														}
													}
												}
											}
											else {
												if (object.eGet(reff) instanceof EObject) {
													EObject obj = (EObject) object.eGet(reff);
													if (refev.value instanceof List<?>) {
														List<EObject> objects = (List<EObject>) refev.value;
														if (objects.contains(obj)) {
															if (!selected.contains(candidate)) {
																selected.add(candidate);
															}
														}
													}
													else if (refev.value instanceof EObject) {
														if (EcoreUtil.equals(obj, (EObject) refev.value)) {
															if (!selected.contains(candidate)) {
																selected.add(candidate);
															}
														}
													}
												}
												if (object.eGet(reff) instanceof List<?>) {
													List<EObject> objs = (List<EObject>) object.eGet(reff);
													if (refev.value instanceof List<?>) {
														List<EObject> objects = new ArrayList<EObject>();
														objects.addAll((List<EObject>) refev.value);
														boolean b = true;
														for (EObject obj : objs) {
															if (!objects.contains(obj)) {
																b = false;
																break;
															}
															objects.remove(obj);
														}
														if (b == true && objects.size() == 0) {
															if (!selected.contains(candidate)) {
																selected.add(candidate);
															}
														}
													}
													else if (refev.value instanceof EObject) {
														for (EObject obj : objs) {
															if (EcoreUtil.equals(obj, (EObject) refev.value)) {
																if (!selected.contains(candidate)) {
																	selected.add(candidate);
																}
															}
														}
													}
												}
											}
										}
									}
								}
								if (candidate.eGet(ref) instanceof List<?>) {
									List<EObject> objects = (List<EObject>) candidate.eGet(ref);
									for (EObject object : objects) {
										for (EReference reff : object.eClass().getEAllReferences()) {
											if (reff.getName().equals(refev.refName)) {
												if (refev.value == null) {
													if (object.eGet(reff) instanceof EObject) {
														EObject obj = (EObject) object.eGet(reff);
														if (obj == null) {
															if (!selected.contains(candidate)) {
																selected.add(candidate);
															}
														}
													}
													if (object.eGet(reff) instanceof List<?>) {
														List<EObject> objs = (List<EObject>) object.eGet(reff);
														if (objs.size() == 0) {
															if (!selected.contains(candidate)) {
																selected.add(candidate);
															}
														}
													}
												}
												else {
													if (object.eGet(reff) instanceof EObject) {
														EObject obj = (EObject) object.eGet(reff);
														if (refev.value instanceof List<?>) {
															List<EObject> objs = (List<EObject>) refev.value;
															if (objs.contains(obj)) {
																if (!selected.contains(candidate)) {
																	selected.add(candidate);
																}
															}
														}
														else if (refev.value instanceof EObject) {
															if (EcoreUtil.equals(obj, (EObject) refev.value)) {
																if (!selected.contains(candidate)) {
																	selected.add(candidate);
																}
															}
														}
													}
													if (object.eGet(reff) instanceof List<?>) {
														List<EObject> objs = (List<EObject>) object.eGet(reff);
														if (refev.value instanceof List<?>) {
															List<EObject> lobjects = new ArrayList<EObject>();
															lobjects.addAll((List<EObject>) refev.value);
															boolean b = true;
															for (EObject obj : objs) {
																if (!lobjects.contains(obj)) {
																	b = false;
																	break;
																}
																lobjects.remove(obj);
															}
															if (b == true && lobjects.size() == 0) {
																if (!selected.contains(candidate)) {
																	selected.add(candidate);
																}
															}
														}
														else if (refev.value instanceof EObject) {
															for (EObject obj : objs) {
																if (EcoreUtil.equals(obj, (EObject) refev.value)) {
																	if (!selected.contains(candidate)) {
																		selected.add(candidate);
																	}
																}
															}
														}
													}
												}
											}
										}
									}
								}
							}
						}
					}
				}
				else {
					for (EReference ref : candidate.eClass().getEAllReferences()) {
						if (ref.getName().equals(refev.name)) {
							if (candidate.eGet(ref) != null) {
								if (candidate.eGet(ref) instanceof EObject) {
									EObject object = (EObject) candidate.eGet(ref);
									for (EReference reff : object.eClass().getEAllReferences()) {
										if (reff.getName().equals(refev.refName)) {
											if (object.eGet(reff) instanceof EObject) {
												EObject obj = (EObject) object.eGet(reff);
												for (EReference refff : obj.eClass().getEAllReferences()) {
													if (refff.getName().equals(refev.refRefName)) {
														if (refev.value == null) {
															if (obj.eGet(refff) instanceof EObject) {
																EObject o = (EObject) obj.eGet(refff);
																if (o == null) {
																	if (!selected.contains(candidate)) {
																		selected.add(candidate);
																	}
																}
															}
															if (obj.eGet(refff) instanceof List<?>) {
																List<EObject> oo = (List<EObject>) obj.eGet(refff);
																if (oo.size() == 0) {
																	if (!selected.contains(candidate)) {
																		selected.add(candidate);
																	}
																}
																
															}
														}
														else {
															if (obj.eGet(refff) instanceof EObject) {
																EObject o = (EObject) obj.eGet(refff);
																if (refev.value instanceof List<?>) {
																	List<EObject> objects = (List<EObject>) refev.value;
																	if (objects.contains(o)) {
																		if (!selected.contains(candidate)) {
																			selected.add(candidate);
																		}
																	}
																}
																else {
																	if (refev.value instanceof EObject) {
																		if (EcoreUtil.equals(o, (EObject) refev.value)) {
																			if (!selected.contains(candidate)) {
																				selected.add(candidate);
																			}
																		}
																	}
																}
															}
														}
													}
												}
											}
											else {
												if (object.eGet(reff) instanceof List<?>) {
													List<EObject> objects = (List<EObject>) object.eGet(reff);
													for (EObject obj : objects) {
														for (EReference refff : obj.eClass().getEAllReferences()) {
															if (refff.getName().equals(refev.refRefName)) {
																if (refev.value == null) {
																	if (obj.eGet(refff) instanceof EObject) {
																		EObject o = (EObject) obj.eGet(refff);
																		if (o == null) {
																			if (!selected.contains(candidate)) {
																				selected.add(candidate);
																			}
																		}
																	}
																	if (obj.eGet(refff) instanceof List<?>) {
																		List<EObject> oo = (List<EObject>) obj.eGet(refff);
																		if (oo.size() == 0) {
																			if (!selected.contains(candidate)) {
																				selected.add(candidate);
																			}
																		}
																		
																	}
																}
																else {
																	if (obj.eGet(refff) instanceof EObject) {
																		EObject o = (EObject) obj.eGet(refff);
																		if (refev.value instanceof List<?>) {
																			List<EObject> objs = (List<EObject>) refev.value;
																			if (objs.contains(o)) {
																				if (!selected.contains(candidate)) {
																					selected.add(candidate);
																				}
																			}
																		}
																		else if (refev.value instanceof EObject) {
																			if (EcoreUtil.equals(o, (EObject) refev.value)) {
																				if (!selected.contains(candidate)) {
																					selected.add(candidate);
																				}
																			}
																		}
																	}
																}
															}
														}
													}
												}
											}
										}
									}
								}
								if (candidate.eGet(ref) instanceof List<?>) {
									List<EObject> objects = (List<EObject>) candidate.eGet(ref);
									for (EObject object : objects) {
										for (EReference reff : object.eClass().getEAllReferences()) {
											if (reff.getName().equals(refev.refName)) {
												if (object.eGet(reff) instanceof EObject) {
													EObject obj = (EObject) object.eGet(reff);
													for (EReference refff : obj.eClass().getEAllReferences()) {
														if (refff.getName().equals(refev.refRefName)) {
															if (refev.value == null) {
																if (obj.eGet(refff) instanceof EObject) {
																	EObject o = (EObject) obj.eGet(refff);
																	if (o == null) {
																		if (!selected.contains(candidate)) {
																			selected.add(candidate);
																		}
																	}
																}
																if (obj.eGet(refff) instanceof EObject) {
																	List<EObject> oo = (List<EObject>) obj.eGet(refff);
																	if (oo.size() == 0) {
																		if (!selected.contains(candidate)) {
																			selected.add(candidate);
																		}
																	}
																}
															}
															else {
																if (obj.eGet(refff) instanceof EObject) {
																	EObject o = (EObject) obj.eGet(refff);
																	if (refev.value instanceof List<?>) {
																		List<EObject> objs = (List<EObject>) refev.value;
																		if (objs.contains(o)) {
																			if (!selected.contains(candidate)) {
																				selected.add(candidate);
																			}
																		}
																	}
																	else if (refev.value instanceof EObject) {
																		if (EcoreUtil.equals(o, (EObject) refev.value)) {
																			if (!selected.contains(candidate)) {
																				selected.add(candidate);
																			}
																		}
																	}
																}
																if (obj.eGet(refff) instanceof List<?>) {
																	List<EObject> oo = (List<EObject>) obj.eGet(refff);
																	if (refev.value instanceof List<?>) {
																		List<EObject> lobjects = new ArrayList<EObject>();
																		lobjects.addAll((List<EObject>) refev.value);
																		boolean b = true;
																		for (EObject o : oo) {
																			if (!lobjects.contains(o)) {
																				b = false;
																				break;
																			}
																			lobjects.remove(o);
																		}
																		if (b == true && lobjects.size() == 0) {
																			if (!selected.contains(candidate)) {
																				selected.add(candidate);
																			}
																		}
																	}
																	else {
																		if (refev.value instanceof EObject) {
																			for (EObject o : oo) {
																				if (EcoreUtil.equals(o, (EObject) refev.value)) {
																					if (!selected.contains(candidate)) {
																						selected.add(candidate);
																					}
																				}
																			}
																		}
																	}
																}
															}
														}
													}
												}
											}
										}
									}
								}
							}
						}
					}
				}
			}
		}
	}
	
	/**
	 * evaluateFirstReferenceDifferent evaluates the reference expression
	 * when the operator is '<>'
	 * @param refev
	 * @param candidate
	 * @param selected
	 */
	private static void evaluateFirstReferenceDifferent(ReferenceEvaluation refev, EObject candidate, Set<EObject> selected) {
//		if (refev.size != 0) {
//			EObject container = candidate.eContainer();
//			EReference ref = ModelManager.getReferenceBetweenObjects(container, candidate);
//			Object ob = container.eGet(ref);
//			if (ob instanceof EObject) {
//				if (refev.size != 1) {
//					selected.add(candidate);
//				}
//			}
//			if (ob instanceof List<?>) {
//				List<EObject> values = (List<EObject>) ob;
//				if (values.size() != refev.size) {
//					selected.add(candidate);
//				}
//			}
//			return;
//		}
		if (refev.name == null) {
			if (refev.container == false) {
				if (refev.value instanceof EObject) {
					if (!EcoreUtil.equals(candidate, (EObject) refev.value)) {
						if (!selected.contains(candidate)) {
							selected.add(candidate);
						}
					}
				}
				if (refev.value instanceof List<?>) {
					boolean found = false;
					for (EObject refevvalue : (List<EObject>) refev.value) { 
						if (EcoreUtil.equals(candidate, refevvalue)) {
							found = true;
							break;
						}
					}
					if (!found) {
						if (!selected.contains(candidate)) {
							selected.add(candidate);
						}
					}
				}
			}
			else {
				if (refev.value instanceof EObject) {
					if (candidate.eContainer() != null && EcoreUtil.equals(candidate.eContainer(), (EObject) refev.value)) {
						if (!selected.contains(candidate)) {
							selected.add(candidate);
						}
					}	
				}
				if (refev.value instanceof List<?>) {
					boolean found = false;
					for (EObject refevvalue : (List<EObject>) refev.value) {
						if (EcoreUtil.equals(candidate.eContainer(), refevvalue)) {
							found = true;
							break;
						}
					}
					if (!found) {
						if (!selected.contains(candidate)) {
							selected.add(candidate);
						}
					}
				}
			}
		} else {
			if (refev.refName == null) {
				if (refev.attName == null) {
					for (EReference ref : candidate.eClass().getEAllReferences()) {
						if (ref.getName().equals(refev.name)) {
							if (refev.value == null) {
								if (candidate.eGet(ref) instanceof List<?>) {
									List<EObject> objects = (List<EObject>) candidate.eGet(ref);
									if (objects.size() > 0) {
										if (!selected.contains(candidate)) {
											selected.add(candidate);
										}
									}
								}
								else {
									if (candidate.eGet(ref) != null) {
										if (!selected.contains(candidate)) {
											selected.add(candidate);
										}
									}
								}
							}
							else {
								if (candidate.eGet(ref) instanceof List<?>) {
									List<EObject> objects = new ArrayList<EObject>();
									objects.addAll((List<EObject>) candidate.eGet(ref));
									if (refev.value instanceof List<?>) {
										List<EObject> objs = (List<EObject>) refev.value;
										boolean b = true;
										for (EObject obj : objs) {
											if (!objects.contains(obj)) {
												b = false;
												break;
											}
											objects.remove(obj);
										}
										if (b == false || objects.size() > 0) {
											if (!selected.contains(candidate)) {
												selected.add(candidate);
											}
										}
									}
									else {
										EObject obj = (EObject) refev.value;
										if (!objects.contains(obj)) {
											if (!selected.contains(candidate)) {
												selected.add(candidate);
											}
										}
									}
								}
								else {
									if (candidate.eGet(ref) instanceof EObject) {
										EObject object = (EObject) candidate.eGet(ref);
										if (refev.value instanceof List<?>) {
											List<EObject> objects = (List<EObject>) refev.value;
											if (!objects.contains(object)) {
												if (!selected.contains(candidate)) {
													selected.add(candidate);
												}
											}
										}
										else {
											if (refev.value instanceof EObject) {
												if (!EcoreUtil.equals(object, (EObject) refev.value)) {
													if (!selected.contains(candidate)) {
														selected.add(candidate);
													}
												}
											}
										}
									}
									else if (candidate.eGet(ref) == null) {
										selected.add(candidate);
									}
								}
							}
						}
					}
				}
				else {
					for (EReference ref : candidate.eClass().getEAllReferences()) {
						if (ref.getName().equals(refev.name)) {
							if (candidate.eGet(ref) != null) {
								if (candidate.eGet(ref) instanceof EObject) {
									EObject object = (EObject) candidate.eGet(ref);
									for (EAttribute att : object.eClass().getEAllAttributes()) {
										if (att.getName().equals(refev.attName)) {
											if (refev.value == null) {
												if (object.eGet(att) != null) {
													if (!selected.contains(candidate)) {
														selected.add(candidate);
													}
												}
											}
											else {
												Object val = object.eGet(att);
												if (val instanceof EEnumLiteral) {
													val = ((EEnumLiteral) val).getLiteral();
												}
												if (!val.equals(refev.value)) {
													if (!selected.contains(candidate)) {
														selected.add(candidate);
													}
												}
											}
										}
									}
								}
								if (candidate.eGet(ref) instanceof List<?>) {
									List<EObject> objects = (List<EObject>) candidate.eGet(ref);
									for (EObject object : objects) {
										for (EAttribute att : object.eClass().getEAllAttributes()) {
											if (att.getName().equals(refev.attName)) {
												if (refev.value == null) {
													if (object.eGet(att) != null) {
														if (!selected.contains(candidate)) {
															selected.add(candidate);
														}
													}
												}
												else {
													Object val = object.eGet(att);
													if (val instanceof EEnumLiteral) {
														val = ((EEnumLiteral) val).getLiteral();
													}
													if (!val.equals(refev.value)) {
														if (!selected.contains(candidate)) {
															selected.add(candidate);
														}
													}
												}
											}
										}
									}
								}
							}
						}
					}
				}
			}
			else {
				if (refev.refRefName == null) {
					for (EReference ref : candidate.eClass().getEAllReferences()) {
						if (ref.getName().equals(refev.name)) {
							if (candidate.eGet(ref) != null) {
								if (candidate.eGet(ref) instanceof EObject) {
									EObject object = (EObject) candidate.eGet(ref);
									for (EReference reff : object.eClass().getEAllReferences()) {
										if (reff.getName().equals(refev.refName)) {
											if (refev.value == null) {
												if (object.eGet(reff) instanceof EObject) {
													EObject obj = (EObject) object.eGet(reff);
													if (obj != null) {
														if (!selected.contains(candidate)) {
															selected.add(candidate);
														}
													}
												}
												if (object.eGet(reff) instanceof List<?>) {
													List<EObject> objs = (List<EObject>) object.eGet(reff);
													if (objs.size() > 0) {
														if (!selected.contains(candidate)) {
															selected.add(candidate);
														}
													}
												}
											} else {
												if (object.eGet(reff) instanceof EObject) {
													EObject obj = (EObject) object.eGet(reff);
													if (obj != null) {
														if (refev.value instanceof List<?>) {
															List<EObject> objects = (List<EObject>) refev.value;
															if (!objects.contains(obj)) {
																if (!selected.contains(candidate)) {
																	selected.add(candidate);
																}
															}
														}
														else {
															if (refev.value instanceof EObject) {
																if (!EcoreUtil.equals(obj, (EObject) refev.value)) {
																	if (!selected.contains(candidate)) {
																		selected.add(candidate);
																	}
																}
															}
														}
													}
												}
												if (object.eGet(reff) instanceof List<?>) {
													List<EObject> objs = (List<EObject>) object.eGet(reff);
													if (refev.value instanceof List<?>) {
														List<EObject> objects = new ArrayList<EObject>();
														objects.addAll((List<EObject>) refev.value);
														boolean b = true;
														for (EObject obj : objs) {
															if (!objects.contains(obj)) {
																b = false;
																break;
															}
															objects.remove(obj);
														}
														if (b == false || objects.size() > 0) {
															if (!selected.contains(candidate)) {
																selected.add(candidate);
															}
														}
													}
													else {
														if (refev.value instanceof EObject) {
															boolean exists = false;
															for (EObject obj : objs) {
																if (EcoreUtil.equals(obj, (EObject) refev.value)) {
																	exists = true;
																	break;
																}
															}
															if (exists == true) {
																if (!selected.contains(candidate)) {
																	selected.add(candidate);
																}
															}
														}
													}
												}
												if (object.eGet(reff) == null) {
													selected.add(candidate);
												}
											}
										}
									}
								}
								if (candidate.eGet(ref) instanceof List<?>) {
									List<EObject> objects = (List<EObject>) candidate.eGet(ref);
									for (EObject object : objects) {
										for (EReference reff : object.eClass().getEAllReferences()) {
											if (reff.getName().equals(refev.refName)) {
												if (refev.value == null) {
													if (object.eGet(reff) instanceof EObject) {
														EObject obj = (EObject) object.eGet(reff);
														if (obj != null) {
															if (!selected.contains(candidate)) {
																selected.add(candidate);
															}
														}
													}
													if (object.eGet(reff) instanceof List<?>) {
														List<EObject> objs = (List<EObject>) object.eGet(reff);
														if (objs.size() > 0) {
															if (!selected.contains(candidate)) {
																selected.add(candidate);
															}
														}
													}
												} else {
													if (object.eGet(reff) instanceof EObject) {
														EObject obj = (EObject) object.eGet(reff);
														if (obj != null) {
															if (refev.value instanceof List<?>) {
																List<EObject> objs = (List<EObject>) refev.value;
																if (!objs.contains(obj)) {
																	if (!selected.contains(candidate)) {
																		selected.add(candidate);
																	}
																}
															}
															else {
																if (refev.value instanceof EObject) {
																	if (!EcoreUtil.equals(obj, (EObject) refev.value)) {
																		if (!selected.contains(candidate)) {
																			selected.add(candidate);
																		}
																	}
																}
															}
														}
													}
													if (object.eGet(reff) instanceof List<?>) {
														List<EObject> objs = (List<EObject>) object.eGet(reff);
														if (refev.value instanceof List<?>) {
															List<EObject> lobjects = new ArrayList<EObject>();
															lobjects.addAll((List<EObject>) refev.value);
															boolean b = true;
															for (EObject obj : objs) {
																if (!lobjects.contains(obj)) {
																	b = false;
																	break;
																}
																lobjects.remove(obj);
															}
															if (b == false || lobjects.size() > 0) {
																if (!selected.contains(candidate)) {
																	selected.add(candidate);
																}
															}
														}
														else {
															if (refev.value instanceof EObject) {
																boolean exists = false;
																for (EObject obj : objs) {
																	if (EcoreUtil.equals(obj, (EObject) refev.value)) {
																		exists = true;
																		break;
																	}
																}
																if (exists == false) {
																	if (!selected.contains(candidate)) {
																		selected.add(candidate);
																	}
																}
															}
														}
													}
													if (object.eGet(reff) == null) {
														selected.add(candidate);
													}
												}
											}
										}
									}
								}
							}
						}
					}
				}
				else {
					for (EReference ref : candidate.eClass().getEAllReferences()) {
						if (ref.getName().equals(refev.name)) {
							if (candidate.eGet(ref) != null) {
								if (candidate.eGet(ref) instanceof EObject) {
									EObject object = (EObject) candidate.eGet(ref);
									for (EReference reff : object.eClass().getEAllReferences()) {
										if (reff.getName().equals(refev.refName)) {
											if (object.eGet(reff) instanceof EObject) {
												EObject obj = (EObject) object.eGet(reff);
												for (EReference refff : obj.eClass().getEAllReferences()) {
													if (refff.getName().equals(refev.refRefName)) {
														if (refev.value == null) {
															if (obj.eGet(refff) instanceof EObject) {
																EObject o = (EObject) obj.eGet(refff);
																if (o != null) {
																	if (!selected.contains(candidate)) {
																		selected.add(candidate);
																	}
																}
															}
															if (obj.eGet(refff) instanceof List<?>) {
																List<EObject> oo = (List<EObject>) obj.eGet(refff);
																if (oo.size() > 0) {
																	if (!selected.contains(candidate)) {
																		selected.add(candidate);
																	}
																}

															}
														}
														else {
															if (obj.eGet(refff) instanceof EObject) {
																EObject o = (EObject) obj.eGet(refff);
																if (refev.value instanceof List<?>) {
																	List<EObject> objects = (List<EObject>) refev.value;
																	if (!objects.contains(o)) {
																		if (!selected.contains(candidate)) {
																			selected.add(candidate);
																		}
																	}
																}
																else {
																	if (refev.value instanceof EObject) {
																		if (!EcoreUtil.equals(o, (EObject) refev.value)) {
																			if (!selected.contains(candidate)) {
																				selected.add(candidate);
																			}
																		}
																	}
																}
															}
														}
													}
												}
											}
											else {
												if (object.eGet(reff) instanceof List<?>) {
													List<EObject> objects = (List<EObject>) object.eGet(reff);
													for (EObject obj : objects) {
														for (EReference refff : obj.eClass().getEAllReferences()) {
															if (refff.getName().equals(refev.refRefName)) {
																if (refev.value == null) {
																	if (obj.eGet(refff) instanceof EObject) {
																		EObject o = (EObject) obj.eGet(refff);
																		if (o != null) {
																			if (!selected.contains(candidate)) {
																				selected.add(candidate);
																			}
																		}
																	}
																	if (obj.eGet(refff) instanceof List<?>) {
																		List<EObject> oo = (List<EObject>) obj.eGet(refff);
																		if (oo.size() > 0) {
																			if (!selected.contains(candidate)) {
																				selected.add(candidate);
																			}
																		}

																	}
																}
																else {
																	if (obj.eGet(refff) instanceof EObject) {
																		EObject o = (EObject) obj.eGet(refff);
																		if (refev.value instanceof List<?>) {
																			List<EObject> objs = (List<EObject>) refev.value;
																			if (!objs.contains(o)) {
																				if (!selected.contains(candidate)) {
																					selected.add(candidate);
																				}
																			}
																		}
																		else {
																			if (refev.value instanceof EObject) {
																				if (!EcoreUtil.equals(o, (EObject) refev.value)) {
																					if (!selected.contains(candidate)) {
																						selected.add(candidate);
																					}
																				}
																			}
																		}
																	}
																}
															}
														}
													}
												}
											}
										}
									}
								}
								if (candidate.eGet(ref) instanceof List<?>) {
									List<EObject> objects = (List<EObject>) candidate.eGet(ref);
									for (EObject object : objects) {
										for (EReference reff : object.eClass().getEAllReferences()) {
											if (reff.getName().equals(refev.refName)) {
												if (object.eGet(reff) instanceof EObject) {
													EObject obj = (EObject) object.eGet(reff);
													for (EReference refff : obj.eClass().getEAllReferences()) {
														if (refff.getName().equals(refev.refRefName)) {
															if (refev.value == null) {
																if (obj.eGet(refff) instanceof EObject) {
																	EObject o = (EObject) obj.eGet(refff);
																	if (o != null) {
																		if (!selected.contains(candidate)) {
																			selected.add(candidate);
																		}
																	}
																}
																if (obj.eGet(refff) instanceof EObject) {
																	List<EObject> oo = (List<EObject>) obj.eGet(refff);
																	if (oo.size() > 0) {
																		if (!selected.contains(candidate)) {
																			selected.add(candidate);
																		}
																	}
																}
															}
															else {
																if (obj.eGet(refff) instanceof EObject) {
																	EObject o = (EObject) obj.eGet(refff);
																	if (refev.value instanceof List<?>) {
																		List<EObject> objs = (List<EObject>) refev.value;
																		if (!objs.contains(o)) {
																			if (!selected.contains(candidate)) {
																				selected.add(candidate);
																			}
																		}
																	}
																	else {
																		if (refev.value instanceof EObject) {
																			if (!EcoreUtil.equals(o, (EObject) refev.value)) {
																				if (!selected.contains(candidate)) {
																					selected.add(candidate);
																				}
																			}
																		}
																	}
																}
																else {
																	List<EObject> oo = (List<EObject>) obj.eGet(refff);
																	if (refev.value instanceof List<?>) {
																		List<EObject> lobjects = new ArrayList<EObject>();
																		lobjects.addAll((List<EObject>) refev.value);
																		boolean b = true;
																		for (EObject o : oo) {
																			if (!lobjects.contains(o)) {
																				b = false;
																				break;
																			}
																			lobjects.remove(o);
																		}
																		if (b == false || lobjects.size() > 0) {
																			if (!selected.contains(candidate)) {
																				selected.add(candidate);
																			}
																		}
																	}
																	else {
																		if (refev.value instanceof EObject) {
																			boolean exists = false;
																			for (EObject o : oo) {
																				if (EcoreUtil.equals(o, (EObject) refev.value)) {
																					exists = true;
																					break;
																				}
																			}
																			if (exists == false) {
																				if (!selected.contains(candidate)) {
																					selected.add(candidate);
																				}
																			}
																			
																		}
																	}																	
																}
															}
														}
													}
												}
											}
										}
									}
								}
							}
						}
					}
				}
			}
		}
	}
	
	/**
	 * evaluateFirstReferenceIn evaluates the reference expression
	 * when the operator is 'in'
	 * @param refev
	 * @param candidate
	 * @param selected
	 */

	private static void evaluateFirstReferenceIn(ReferenceEvaluation refev, EObject candidate, Set<EObject> selected) {
		if (refev.name != null) {
			if (refev.refName == null) {
				if (refev.attName == null) {
					for (EReference ref : candidate.eClass().getEAllReferences()) {
						if (ref.getName().equals(refev.name)) {
							if (refev.value != null) {
								if (candidate.eGet(ref) instanceof List<?>) {
									List<EObject> objects = new ArrayList<EObject>();
									objects.addAll((List<EObject>) candidate.eGet(ref));
									if (refev.value instanceof List<?>) {
										boolean b = true;
										for (EObject obj : (List<EObject>) refev.value) {
											if (!objects.contains(obj)) {
												b = false;
												break;
											}
											objects.remove(obj);
										}
										if (b == true && objects.size() == 0) {
											if (!selected.contains(candidate)) {
												selected.add(candidate);
											}
										}
									}
									else {
										EObject object = (EObject) refev.value;
										if (objects.contains(object)) {
											if (!selected.contains(candidate)) {
												selected.add(candidate);
											}
										}
									}
								}
								else {
									if (candidate.eGet(ref) instanceof EObject) {
										EObject object = (EObject) candidate.eGet(ref);
										if (refev.value instanceof List<?>) {
											List<EObject> objects = (List<EObject>) refev.value;
											if (objects.contains(object)) {
												if (!selected.contains(candidate)) {
													selected.add(candidate);
												}
											}
										}
										else {
											if (refev.value instanceof EObject) {
												if (EcoreUtil.equals(object, (EObject) refev.value)) { 
													if (!selected.contains(candidate)) {
														selected.add(candidate);
													}
												}
											}
										}
									}
								}
							}
						}
					}
				}
				else {
					for (EReference ref : candidate.eClass().getEAllReferences()) {
						if (ref.getName().equals(refev.name)) {
							if (candidate.eGet(ref) != null) {
								if (candidate.eGet(ref) instanceof EObject) {
									EObject object = (EObject) candidate.eGet(ref);
									for (EAttribute att : object.eClass().getEAllAttributes()) {
										if (att.getName().equals(refev.attName)) {
											if (refev.value == null) {
												if (object.eGet(att) == null) {
													if (!selected.contains(candidate)) {
														selected.add(candidate);
													}
												}
											}
											else {
												Object val = object.eGet(att);
												if (val instanceof EEnumLiteral) {
													val = ((EEnumLiteral) val).getLiteral();
												}
												if (val.equals(refev.value)) {
													if (!selected.contains(candidate)) {
														selected.add(candidate);
													}
												}
											}
										}
									}
								}
								if (candidate.eGet(ref) instanceof List<?>) {
									List<EObject> objects = (List<EObject>) candidate.eGet(ref);
									for (EObject object : objects) {
										for (EAttribute att : object.eClass().getEAllAttributes()) {
											if (att.getName().equals(refev.attName)) {
												if (refev.value == null) {
													if (object.eGet(att) == null) {
														if (!selected.contains(candidate)) {
															selected.add(candidate);
														}
													}
												}
												else {
													Object val = object.eGet(att);
													if (val instanceof EEnumLiteral) {
														val = ((EEnumLiteral) val).getLiteral();
													}
													if (val.equals(refev.value)) {
														if (!selected.contains(candidate)) {
															selected.add(candidate);
														}
													}
												}
											}
										}
									}
								}
							}
						}
					}
				}
			}
			else {
				if (refev.refRefName == null) {
					for (EReference ref : candidate.eClass().getEAllReferences()) {
						if (ref.getName().equals(refev.name)) {
							if (candidate.eGet(ref) != null) {
								if (candidate.eGet(ref) instanceof EObject) {
									EObject object = (EObject) candidate.eGet(ref);
									for (EReference reff : object.eClass().getEAllReferences()) {
										if (reff.getName().equals(refev.refName)) {
											if (refev.value != null) {
												if (object.eGet(reff) instanceof EObject) {
													EObject obj = (EObject) object.eGet(reff);
													if (refev.value instanceof List<?>) {
														List<EObject> objects = (List<EObject>) refev.value;
														if (objects.contains(obj)) {
															if (!selected.contains(candidate)) {
																selected.add(candidate);
															}
														}
													}
													else {
														Object objReff = obj.eGet(reff);
														if (refev.value instanceof EObject && objReff instanceof EObject) {
															if (EcoreUtil.equals((EObject) objReff, (EObject) refev.value)) {
																if (!selected.contains(candidate)) {
																	selected.add(candidate);
																}
															}
														}
													}
												}
												if (object.eGet(reff) instanceof List<?>) {
													List<EObject> objs = (List<EObject>) object.eGet(reff);
													if (refev.value instanceof List<?>) {
														List<EObject> objects = new ArrayList<EObject>();
														objects.addAll((List<EObject>) refev.value);
														boolean b = true;
														for (EObject obj : objs) {
															if (!objects.contains(obj)) {
																b = false;
																break;
															}
															objects.remove(obj);
														}
														if (b == true && objects.size() == 0) {
															if (!selected.contains(candidate)) {
																selected.add(candidate);
															}
														}
													}
													else {
														if (refev.value instanceof EObject) {
															for (EObject obj : objs) {
																if (EcoreUtil.equals(obj, (EObject) refev.value)) {
																	if (!selected.contains(candidate)) {
																		selected.add(candidate);
																	}
																}
															}
														}
													}
												}
											}
										}
									}
								}
								if (candidate.eGet(ref) instanceof List<?>) {
									List<EObject> objects = (List<EObject>) candidate.eGet(ref);
									for (EObject object : objects) {
										for (EReference reff : object.eClass().getEAllReferences()) {
											if (reff.getName().equals(refev.refName)) {
												if (refev.value != null) {
													if (object.eGet(reff) instanceof EObject) {
														EObject obj = (EObject) object.eGet(reff);
														if (refev.value instanceof List<?>) {
															List<EObject> objs = (List<EObject>) refev.value;
															if (objs.contains(obj)) {
																if (!selected.contains(candidate)) {
																	selected.add(candidate);
																}
															}
														}
														else {
															if (refev.value instanceof EObject) {
																if (EcoreUtil.equals(obj, (EObject) refev.value)) {
																	if (!selected.contains(candidate)) {
																		selected.add(candidate);
																	}
																}
															}
														}
													}
													if (object.eGet(reff) instanceof List<?>) {
														List<EObject> objs = (List<EObject>) object.eGet(reff);
														if (refev.value instanceof List<?>) {
															List<EObject> lobjects = new ArrayList<EObject>();
															lobjects.addAll((List<EObject>) refev.value);
															boolean b = true;
															for (EObject obj : objs) {
																if (!lobjects.contains(obj)) {
																	b = false;
																	break;
																}
																lobjects.remove(obj);
															}
															if (b == true && lobjects.size() == 0) {
																if (!selected.contains(candidate)) {
																	selected.add(candidate);
																}
															}
														}
														else {
															if (refev.value instanceof EObject) {
																for (EObject obj : objs) {
																	if (EcoreUtil.equals(obj, (EObject) refev.value)) {
																		if (!selected.contains(candidate)) {
																			selected.add(candidate);
																		}
																	}
																}
															}
														}
													}
												}
											}
										}
									}
								}
							}
						}
					}
				}
				else {
					for (EReference ref : candidate.eClass().getEAllReferences()) {
						if (ref.getName().equals(refev.name)) {
							if (candidate.eGet(ref) != null) {
								if (candidate.eGet(ref) instanceof EObject) {
									EObject object = (EObject) candidate.eGet(ref);
									for (EReference reff : object.eClass().getEAllReferences()) {
										if (reff.getName().equals(refev.refName)) {
											if (object.eGet(reff) instanceof EObject) {
												EObject obj = (EObject) object.eGet(reff);
												for (EReference refff : obj.eClass().getEAllReferences()) {
													if (refff.getName().equals(refev.refRefName)) {
														if (refev.value != null) {
															if (obj.eGet(refff) instanceof EObject) {
																EObject o = (EObject) obj.eGet(refff);
																if (refev.value instanceof List<?>) {
																	List<EObject> objects = (List<EObject>) refev.value;
																	if (objects.contains(o)) {
																		if (!selected.contains(candidate)) {
																			selected.add(candidate);
																		}
																	}
																}
																else {
																	if (refev.value instanceof EObject) {
																		if (EcoreUtil.equals(object, (EObject) refev.value)) {
																			if (!selected.contains(candidate)) {
																				selected.add(candidate);
																			}
																		}
																	}
																}
															}
														}
													}
												}
											}
											else {
												if (object.eGet(reff) instanceof List<?>) {
													List<EObject> objects = (List<EObject>) object.eGet(reff);
													for (EObject obj : objects) {
														for (EReference refff : obj.eClass().getEAllReferences()) {
															if (refff.getName().equals(refev.refRefName)) {
																if (refev.value != null) {
																	if (obj.eGet(refff) instanceof EObject) {
																		EObject o = (EObject) obj.eGet(refff);
																		if (refev.value instanceof List<?>) {
																			List<EObject> objs = (List<EObject>) refev.value;
																			if (objs.contains(o)) {
																				if (!selected.contains(candidate)) {
																					selected.add(candidate);
																				}
																			}
																		}
																		else {
																			if (refev.value instanceof EObject) {
																				if (EcoreUtil.equals(o, (EObject) refev.value)) {
																					if (!selected.contains(candidate)) {
																						selected.add(candidate);
																					}
																				}
																			}
																		}
																	}
																}
															}
														}
													}
												}
											}
										}
									}
								}
								if (candidate.eGet(ref) instanceof List<?>) {
									List<EObject> objects = (List<EObject>) candidate.eGet(ref);
									for (EObject object : objects) {
										for (EReference reff : object.eClass().getEAllReferences()) {
											if (reff.getName().equals(refev.refName)) {
												if (object.eGet(reff) instanceof EObject) {
													EObject obj = (EObject) object.eGet(reff);
													for (EReference refff : obj.eClass().getEAllReferences()) {
														if (refff.getName().equals(refev.refRefName)) {
															if (refev.value != null) {
																if (obj.eGet(refff) instanceof EObject) {
																	EObject o = (EObject) obj.eGet(refff);
																	if (refev.value instanceof List<?>) {
																		List<EObject> objs = (List<EObject>) refev.value;
																		if (objs.contains(o)) {
																			if (!selected.contains(candidate)) {
																				selected.add(candidate);
																			}
																		}
																	}
																	else {
																		if (refev.value instanceof EObject) {
																			if (EcoreUtil.equals(o, (EObject) refev.value)) {
																				if (!selected.contains(candidate)) {
																					selected.add(candidate);
																				}
																			}
																		}
																	}
																}
																if (obj.eGet(refff) instanceof List<?>) {
																	List<EObject> oo = (List<EObject>) obj.eGet(refff);
																	if (refev.value instanceof List<?>) {
																		List<EObject> lobjects = new ArrayList<EObject>();
																		lobjects.addAll((List<EObject>) refev.value);
																		boolean b = true;
																		for (EObject o : oo) {
																			if (!lobjects.contains(o)) {
																				b = false;
																				break;
																			}
																			lobjects.remove(o);
																		}
																		if (b == true && lobjects.size() == 0) {
																			if (!selected.contains(candidate)) {
																				selected.add(candidate);
																			}
																		}
																	}
																	else {
																		if (refev.value instanceof EObject) {
																			if (EcoreUtil.equals(object, (EObject) refev.value)) {
																				if (!selected.contains(candidate)) {
																					selected.add(candidate);
																				}
																			}
																		}
																	}
																}
															}
														}
													}
												}
											}
										}
									}
								}
							}
						}
					}
				}
			}
		}
	}

	/**
	 * evaluateFirstReferenceIs evaluates the reference expression
	 * when the operator is 'is'
	 * @param refev
	 * @param candidate
	 * @param selected
	 */
	private static void evaluateFirstReferenceIs(ReferenceEvaluation refev, EObject candidate, Set<EObject> selected) {
		if (refev.name == null) {
			if (refev.container == false) {
				if (refev.value != null && EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) candidate).eClass())) {
					selected.add(candidate);
				}
			}
			else if (candidate.eContainer() != null && refev.value != null && EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) candidate).eContainer().eClass())) {
				selected.add(candidate);
			}
		}
		else {
			Object obj = ModelManager.getReferredObject(refev.name, candidate);
			if (obj instanceof EObject) {
				if (refev.refName == null) {
					if (refev.attName == null) {
						if (refev.value != null && EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) obj).eClass())) {
							selected.add(candidate);
						}
					}
				}
				else {
					if (refev.refRefName == null) {
						Object refObj = ModelManager.getReferredObject(refev.refName, (EObject) obj);
						if (refObj != null) {
							if (refObj instanceof EObject) {
								if (refev.value != null && EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) refObj).eClass())) {
									selected.add(candidate);
								}
							}
							else {
								List<EObject> objects = (List<EObject>) refObj;
								for (EObject object : objects) {
									if (refev.value != null && EcoreUtil.equals(((EObject) refev.value).eClass(), object.eClass())) {
										selected.add(candidate);
										break;
									}
								}
							}
						}
					}
					else {
						Object refObj = ModelManager.getReferredObject(refev.refName, (EObject) obj);
						if (refObj != null) {
							if (refObj instanceof EObject) {
								Object refRefObj = ModelManager.getReferredObject(refev.refRefName, (EObject) refObj);
								if (refev.value != null && refRefObj != null && EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) refRefObj).eClass())) {
									selected.add(candidate);
								}
							}
							else {
								List<EObject> objects = (List<EObject>) refObj;
								for (EObject object : objects) {
									Object refRefObj = ModelManager.getReferredObject(refev.refRefName, object);
									if (refev.value != null && refRefObj != null && EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) refRefObj).eClass())) {
										selected.add(candidate);
										break;
									}
								}
							}
						}
					}
				}
			}
			if (obj instanceof List<?>) {
				List<EObject> objects = (List<EObject>) obj;
				for (EObject object : objects) {
					if (refev.refName == null) {
						if (refev.attName == null) {
							if (refev.value != null && EcoreUtil.equals(((EObject) refev.value).eClass(), object.eClass())) {
								selected.add(candidate);
								break;
							}
						}
					}
					else {
						if (refev.refRefName == null) {
							Object refObj = ModelManager.getReferredObject(refev.refName, object);
							if (refObj != null) {
								if (refObj instanceof EObject) {
									if (refev.value != null && EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) refObj).eClass())) {
										selected.add(candidate);
										break;
									}
								}
								else {
									List<EObject> refObjects = (List<EObject>) refObj;
									boolean found = false;
									for (EObject refOb : refObjects) {
										if (refev.value != null && EcoreUtil.equals(((EObject) refev.value).eClass(), refOb.eClass())) {
											selected.add(candidate);
											found = true;
											break;
										}
									}
									if (found == true) {
										break;
									}
								}
							}
						}
						else {
							Object refObj = ModelManager.getReferredObject(refev.refName, object);
							if (refObj != null) {
								if (refObj instanceof EObject) {
									Object refRefObj = ModelManager.getReferredObject(refev.refRefName, (EObject) refObj);
									if (refev.value != null && refRefObj != null && EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) refRefObj).eClass())) {
										selected.add(candidate);
										break;
									}
								}
								else {
									List<EObject> refObjects = (List<EObject>) refObj;
									boolean found = false;
									for (EObject refOb : refObjects) {
										Object refRefObj = ModelManager.getReferredObject(refev.refRefName, (EObject) refOb);
										if (refev.value != null && refRefObj != null && EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) refRefObj).eClass())) {
											selected.add(candidate);
											found = true;
											break;
										}
									}
									if (found == true) {
										break;
									}
								}
							}
						}
					}
				}
			}
		}
	}
	
	/**
	 * evaluateFirstReferenceNot evaluates the reference expression
	 * when the operator is 'not'
	 * @param refev
	 * @param candidate
	 * @param selected
	 */
	private static void evaluateFirstReferenceNot(ReferenceEvaluation refev, EObject candidate, Set<EObject> selected) {
		if (refev.name == null) {
			if (refev.container == false) {
				if (refev.value != null && EcoreUtil.equals(((EObject) refev.value).eClass(), candidate.eClass())) {
					selected.remove(candidate);
				}
			}
			else if (candidate.eContainer() != null && refev.value != null && EcoreUtil.equals(((EObject) refev.value).eClass(), candidate.eContainer().eClass())) {
				selected.remove(candidate);
			}
			return;
		}
		Object obj = ModelManager.getReferredObject(refev.name, candidate);
		if (obj instanceof EObject) {
			if (refev.refName == null) {
				if (refev.attName == null) {
					if (refev.value != null && EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) obj).eClass())) {
						selected.remove(candidate);
					}
				}
			}
			else {
				if (refev.refRefName == null) {
					Object refObj = ModelManager.getReferredObject(refev.refName, (EObject) obj);
					if (refObj != null) {
						if (refObj instanceof EObject) {
							if (refev.value != null && EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) refObj).eClass())) {
								selected.remove(candidate);
							}
						}
						else {
							List<EObject> objects = (List<EObject>) refObj;
							for (EObject object : objects) {
								if (refev.value != null && EcoreUtil.equals(((EObject) refev.value).eClass(), object.eClass())) {
									selected.remove(candidate);
									break;
								}
							}
						}
					}
				}
				else {
					Object refObj = ModelManager.getReferredObject(refev.refName, (EObject) obj);
					if (refObj != null) {
						if (refObj instanceof EObject) {
							Object refRefObj = ModelManager.getReferredObject(refev.refRefName, (EObject) refObj);
							if (refev.value != null && refRefObj != null && EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) refRefObj).eClass())) {
								selected.remove(candidate);
							}
						}
						else {
							List<EObject> objects = (List<EObject>) refObj;
							for (EObject object : objects) {
								Object refRefObj = ModelManager.getReferredObject(refev.refRefName, object);
								if (refev.value != null && refRefObj != null && EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) refRefObj).eClass())) {
									selected.remove(candidate);
									break;
								}
							}
						}
					}
				}
			}
		}
		if (obj instanceof List<?>) {
			List<EObject> objects = (List<EObject>) obj;
			for (EObject object : objects) {
				if (refev.refName == null) {
					if (refev.attName == null) {
						if (refev.value != null && EcoreUtil.equals(((EObject) refev.value).eClass(), object.eClass())) {
							selected.remove(candidate);
							break;
						}
					}
				}
				else {
					if (refev.refRefName == null) {
						Object refObj = ModelManager.getReferredObject(refev.refName, object.eClass());
						if (refObj != null) {
							if (refObj instanceof EObject) {
								if (refev.value != null && EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) refObj).eClass())) {
									selected.remove(candidate);
									break;
								}
							}
							else {
								List<EObject> refObjects = (List<EObject>) refObj;
								boolean found = false;
								for (EObject refOb : refObjects) {
									if (refev.value != null && EcoreUtil.equals(((EObject) refev.value).eClass(), refOb.eClass())) {
										selected.remove(candidate);
										found = true;
										break;
									}
								}
								if (found == true) {
									break;
								}
							}
						}
					}
					else {
						Object refObj = ModelManager.getReferredObject(refev.refName, object);
						if (refObj != null) {
							if (refObj instanceof EObject) {
								Object refRefObj = ModelManager.getReferredObject(refev.refRefName, (EObject) refObj);
								if (refev.value != null && refRefObj != null && EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) refRefObj).eClass())) {
									selected.remove(candidate);
									break;
								}
							}
							else {
								List<EObject> refObjects = (List<EObject>) refObj;
								boolean found = false;
								for (EObject refOb : refObjects) {
									Object refRefObj = ModelManager.getReferredObject(refev.refRefName, (EObject) refOb);
									if (refev.value != null && refRefObj != null && EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) refRefObj).eClass())) {
										selected.remove(candidate);
										found = true;
										break;
									}
								}
								if (found == true) {
									break;
								}
							}
						}
					}
				}
			}
		}
	}

//	private static void evaluateFirstReferenceGreater(ReferenceEvaluation refev, EObject candidate, Set<EObject> selected) {
//		if (refev.size != 0) {
//			EObject container = candidate.eContainer();
//			EReference ref = ModelManager.getReferenceBetweenObjects(container, candidate);
//			Object ob = container.eGet(ref);
//			if (ob instanceof List<?>) {
//				List<EObject> values = (List<EObject>) ob;
//				if (values.size() > refev.size) {
//					selected.add(candidate);
//				}
//			}
//		}
//	}

//	private static void evaluateFirstReferenceGreaterOrEquals(ReferenceEvaluation refev, EObject candidate, Set<EObject> selected) {
//		if (refev.size != 0) {
//			EObject container = candidate.eContainer();
//			EReference ref = ModelManager.getReferenceBetweenObjects(container, candidate);
//			Object ob = container.eGet(ref);
//			if (ob instanceof EObject) {
//				if (refev.size == 1) {
//					selected.add(candidate);
//				}
//			}
//			if (ob instanceof List<?>) {
//				List<EObject> values = (List<EObject>) ob;
//				if (values.size() >= refev.size) {
//					selected.add(candidate);
//				}
//			}
//		}
//	}
//	
//	private static void evaluateFirstReferenceLower(ReferenceEvaluation refev, EObject candidate, Set<EObject> selected) {
//		if (refev.size != 0) {
//			EObject container = candidate.eContainer();
//			EReference ref = ModelManager.getReferenceBetweenObjects(container, candidate);
//			Object ob = container.eGet(ref);
//			if (ob instanceof List<?>) {
//				List<EObject> values = (List<EObject>) ob;
//				if (values.size() < refev.size) {
//					selected.add(candidate);
//				}
//			}
//		}
//	}
//
//	private static void evaluateFirstReferenceLowerOrEquals(ReferenceEvaluation refev, EObject candidate, Set<EObject> selected) {
//		if (refev.size != 0) {
//			EObject container = candidate.eContainer();
//			EReference ref = ModelManager.getReferenceBetweenObjects(container, candidate);
//			Object ob = container.eGet(ref);
//			if (ob instanceof EObject) {
//				if (refev.size == 1) {
//					selected.add(candidate);
//				}
//			}
//			if (ob instanceof List<?>) {
//				List<EObject> values = (List<EObject>) ob;
//				if (values.size() <= refev.size) {
//					selected.add(candidate);
//				}
//			}
//		}
//	}

	/**
	 * evaluateReference evaluates the reference expression
	 * @param refev
	 * @param candidates
	 * @param selected
	 */
	private static void evaluateFirstReference(ReferenceEvaluation refev, List<EObject> candidates, Set<EObject> selected) {
		if (refev.operator.equals("not")) {
			selected.addAll(candidates);
		}
		for (EObject candidate : candidates) {
			if (refev.operator.equals("equals")) {
				evaluateFirstReferenceEquals(refev, candidate, selected);
			}
			if (refev.operator.equals("different")) {
				evaluateFirstReferenceDifferent(refev, candidate, selected);
			}
			if (refev.operator.equals("in")) {
				evaluateFirstReferenceIn(refev, candidate, selected);
			}
			if (refev.operator.equals("is")) {
				evaluateFirstReferenceIs(refev, candidate, selected);
			}
			if (refev.operator.equals("not")) {
				evaluateFirstReferenceNot(refev, candidate, selected);
			}
//			if (refev.operator.equals("gt")) {
//				evaluateFirstReferenceGreater(refev, candidate, selected);
//			}
//			if (refev.operator.equals("gte")) {
//				evaluateFirstReferenceGreaterOrEquals(refev, candidate, selected);
//			}
//			if (refev.operator.equals("lt")) {
//				evaluateFirstReferenceLower(refev, candidate, selected);
//			}
//			if (refev.operator.equals("lte")) {
//				evaluateFirstReferenceLowerOrEquals(refev, candidate, selected);
//			}
		}		
	}
	
	/**
	 * evaluateSecondAttributeAnd evaluates the second and
	 * next attribute expressions preceded by an 'and' operator
	 * @param attev
	 * @param candidates
	 * @param selected
	 * @param selected_tmp
	 */
	private static void evaluateSecondAttributeAnd(AttributeEvaluation attev, List<EObject> candidates, Set<EObject> selected, Set<EObject> selected_tmp) {
		for (EObject candidate : selected) {
			if (attev.operator.equals("equals")) {
				for (EAttribute att : candidate.eClass()
						.getEAllAttributes()) {
					if (att.getName().equals(attev.name)) {
						if (candidate.eGet(att) != null) {
							for (Object value : attev.values) { 
								if (!(candidate.eGet(att).equals(value) || candidate.eGet(att).toString().equals(value.toString()))) {
									selected_tmp.remove(candidate);
								}
							}
						}
					}
				}
			}
			if (attev.operator.equals("different")) {
				for (EAttribute att : candidate.eClass().getEAllAttributes()) {
					if (att.getName().equals(attev.name)) {
						if (candidate.eGet(att) != null) {
							for (Object value : attev.values) { 
								if (!(candidate.eGet(att).equals(value) || candidate.eGet(att).toString().equals(value.toString()))) {
									selected_tmp.remove(candidate);
								}
							}
						}
					}
				}
			}
			if (attev.operator.equals("in")) {
				for (int i = 0; i < attev.values.size(); i++) {
					for (EAttribute att : candidate.eClass().getEAllAttributes()) {
						if (att.getName().equals(attev.name)) {
							// CASO DE QUE SEA STRING
							if (candidate.eGet(att) != null) {
								if (!(candidate.eGet(att).equals(attev.values.get(i)) || candidate.eGet(att).toString().equals(attev.values.get(i).toString()))) {
									selected_tmp.remove(candidate);
								}
							}
						}
					}
				}
			}
		}
	}
	
	/**
	 * evaluateSecondAttributeOr evaluates the second and
	 * next attribute expressions preceded by an 'or' operator
	 * @param attev
	 * @param candidates
	 * @param selected
	 * @param selected_tmp
	 */
	private static void evaluateSecondAttributeOr(AttributeEvaluation attev, List<EObject> candidates, Set<EObject> selected, Set<EObject> selected_tmp) {
		for (EObject candidate : candidates) {
			if (attev.operator.equals("equals")) {
				for (EAttribute att : candidate.eClass().getEAllAttributes()) {
					if (att.getName().equals(attev.name)) {
						if (candidate.eGet(att) != null) {
							for (Object value : attev.values) {
								if (candidate.eGet(att).equals(value) || candidate.eGet(att).toString().equals(value.toString())) {
									if (!selected_tmp.contains(candidate)) {
										selected_tmp.add(candidate);
									}
								}
							}
						}
					}
				}
			}
			if (attev.operator.equals("different")) {
				for (EAttribute att : candidate.eClass().getEAllAttributes()) {
					if (att.getName().equals(attev.name)) {
						for (Object value : attev.values) {
							if (candidate.eGet(att).equals(value) || candidate.eGet(att).toString().equals(value.toString())) {
								if (!selected_tmp.contains(candidate)) {
									selected_tmp.add(candidate);
								}
							}
						}
					}
				}
			}
			if (attev.operator.equals("in")) {
				List<Object> tmp_values = new ArrayList<Object>();
				tmp_values.addAll(attev.values);
				do {
					int n = ModelManager.getRandomIndex(tmp_values);
					for (EAttribute att : candidate.eClass().getEAllAttributes()) {
						if (att.getName().equals(attev.name)) {
							if ((candidate.eGet(att)).equals(tmp_values.get(n)) || candidate.eGet(att).toString().equals(tmp_values.get(n).toString())) {
								if (!selected_tmp.contains(candidate)) {
									selected_tmp.add(candidate);
								}
							}
						}
					}
				} while (selected.size() == selected_tmp.size()
						&& tmp_values.size() > 0);
			}
		}
	}
	
	/**
	 * evaluateSecondReferenceAndEquals evaluates
	 * the second reference expression and next when
	 * the link is an 'and' with operator '='
	 * @param refev
	 * @param candidate
	 * @param selected
	 * @param selected_tmp
	 */
	private static void evaluateSecondReferenceAndEquals(ReferenceEvaluation refev, EObject candidate, Set<EObject> selected, Set<EObject> selected_tmp) {
//		if (refev.size != 0) {
//			EObject container = candidate.eContainer();
//			EReference ref = ModelManager.getReferenceBetweenObjects(container, candidate);
//			Object ob = container.eGet(ref);
//			if (ob instanceof EObject) {
//				if (refev.size != 1) {
//					selected_tmp.remove(candidate);
//				}
//			}
//			if (ob instanceof List<?>) {
//				List<EObject> values = (List<EObject>) ob;
//				if (values.size() != refev.size) {
//					selected_tmp.remove(candidate);
//				}
//			}
//			return;
//		}
		if (refev.name == null) {
			if (refev.container == false) {
				if (refev.value instanceof EObject) {
					boolean found = false;
					if (EcoreUtil.equals(candidate, (EObject) refev.value)) {
						found = true;
					}
					else if (candidate.eIsProxy()){
						EObject resolve = EcoreUtil.resolve((EObject) refev.value, candidate.eResource().getResourceSet());
						if (resolve != null && EcoreUtil.equals(candidate, resolve)) {
							found = true;
						}
					}
					else if (((EObject) refev.value).eIsProxy()){
						EObject resolve = EcoreUtil.resolve(((EObject) refev.value), candidate.eResource().getResourceSet());
						if (resolve != null && EcoreUtil.equals(candidate, resolve)) {
							found = true;
						}
					}
					if (found == false) {
						selected_tmp.remove(candidate);
					}
				}
				if (refev.value instanceof List<?>) {
					boolean found = false;
					for (EObject refevvalue : (List<EObject>) refev.value) {
						if (EcoreUtil.equals(candidate, refevvalue)) {
							found = true;
							break;
						}
						else if (candidate.eIsProxy()) {
							EObject resolve = EcoreUtil.resolve(refevvalue, candidate.eResource().getResourceSet());
							if (resolve != null && EcoreUtil.equals(candidate, resolve)) {
								found = true;
								break;
							}
						}
						else if (refevvalue.eIsProxy()) {
							EObject resolve = EcoreUtil.resolve(refevvalue, candidate.eResource().getResourceSet());
							if (resolve != null && EcoreUtil.equals(candidate, resolve)) {
								found = true;
								break;
							}
						}
					}
					if (!found) {
						selected_tmp.remove(candidate);
					}
				}
			}
			else {
				if (refev.value instanceof EObject) {
					if (candidate.eContainer() != null) {
						boolean found = false;
						if (EcoreUtil.equals(candidate.eContainer(), (EObject) refev.value)) {
							found = true;
						}
						else if (candidate.eIsProxy()) {
							EObject resolve = EcoreUtil.resolve((EObject) refev.value, candidate.eResource().getResourceSet());
							if (resolve != null && EcoreUtil.equals(candidate.eContainer(), resolve)) {
								found = true;
							}
						}
						else if (((EObject) refev.value).eIsProxy()){
							EObject resolve = EcoreUtil.resolve(((EObject) refev.value), candidate.eResource().getResourceSet());
							if (resolve != null && EcoreUtil.equals(candidate.eContainer(), resolve)) {
								found = true;
							}
						}
						if (!found) {
							selected_tmp.remove(candidate);
						}

					}
				}
				if (refev.value instanceof List<?>) {
					boolean found = false;
					for (EObject refevvalue : (List<EObject>) refev.value) {
						if (EcoreUtil.equals(candidate.eContainer(), refevvalue)) {
							found = true;
							break;
						}
						else if (candidate.eIsProxy()) {
							EObject resolve = EcoreUtil.resolve(refevvalue, candidate.eResource().getResourceSet());
							if (resolve != null && EcoreUtil.equals(candidate.eContainer(), resolve)) {
								found = true;
								break;
							}
						}
						else if (refevvalue.eIsProxy()) {
							EObject resolve = EcoreUtil.resolve(refevvalue, candidate.eResource().getResourceSet());
							if (resolve != null && EcoreUtil.equals(candidate.eContainer(), resolve)) {
								found = true;
								break;
							}
						}
					}
					if (!found) {
						selected_tmp.remove(candidate);
					}
				}				
			}
		} else {
			if (refev.refName == null) {
				if (refev.attName == null) {
					for (EReference ref : candidate.eClass().getEAllReferences()) {
						if (ref.getName().equals(refev.name)) {
							if (refev.value == null) {
								if (candidate.eGet(ref) instanceof List<?>) {
									List<EObject> objects = (List<EObject>) candidate.eGet(ref);
									if (objects.size() > 0) {
										selected_tmp.remove(candidate);
									}
								}
								else {
									if (candidate.eGet(ref) != null) {
										selected_tmp.remove(candidate);
									}
								}
							} else {
								if (candidate.eGet(ref) instanceof List<?>) {
									List<EObject> objects = new ArrayList<EObject>();
									objects.addAll((List<EObject>) candidate.eGet(ref));
									if (refev.value instanceof List<?>) {
										boolean b = true;
										for (EObject obj : (List<EObject>) refev.value) {
											if (!objects.contains(obj)) {
												b = false;
												break;
											}
											objects.remove(obj);
										}
										if (b == false || objects.size() > 0) {
											selected_tmp.remove(candidate);
										}
									}
									else {
										EObject object = (EObject) refev.value;
										if (!objects.contains(object)) {
											selected_tmp.remove(candidate);
										}
									}
								}
								else {
									if (candidate.eGet(ref) instanceof EObject) {
										EObject object = (EObject) candidate.eGet(ref);
										if (refev.value instanceof List<?>) {
											List<EObject> objects = (List<EObject>) refev.value;
											if (!objects.contains(object)) {
												selected_tmp.remove(candidate);
											}
										}
										else {
											if (refev.value instanceof EObject) {
												boolean found = false;
												if (EcoreUtil.equals(object, (EObject) refev.value)) {
													found = true;
												}
												else if (object.eIsProxy()) {
													EObject resolve = EcoreUtil.resolve(object, ((EObject) refev.value).eResource().getResourceSet());
													if (resolve != null && EcoreUtil.equals((EObject) refev.value, resolve)) {
														found = true;
													}
												}
												else if (((EObject) refev.value).eIsProxy()) {
													EObject resolve = EcoreUtil.resolve(((EObject) refev.value), candidate.eResource().getResourceSet());
													if (resolve != null && EcoreUtil.equals(object, resolve)) {
														found = true;
													}
												}
												if (found == false) {
													selected_tmp.remove(candidate);
												}
											}
										}
									}
								}
							}
						}
					}
				}
				else {
					for (EReference ref : candidate.eClass().getEAllReferences()) {
						if (ref.getName().equals(refev.name)) {
							if (candidate.eGet(ref) != null) {
								if (candidate.eGet(ref) instanceof EObject) {
									EObject object = (EObject) candidate.eGet(ref);
									for (EAttribute att : object.eClass().getEAllAttributes()) {
										if (att.getName().equals(refev.attName)) {
											if (refev.value == null) {
												if (object.eGet(att) != null) {
													selected_tmp.remove(candidate);
												}
											}
											else {
												Object val = object.eGet(att);
												if (val instanceof EEnumLiteral) {
													val = ((EEnumLiteral) val).getLiteral();
												}
												if (!val.equals(refev.value)) {
													selected_tmp.remove(candidate);
												}
											}
										}
									}
								}
								if (candidate.eGet(ref) instanceof List<?>) {
									List<EObject> objects = (List<EObject>) candidate.eGet(ref);
									for (EObject object : objects) {
										for (EAttribute att : object.eClass().getEAllAttributes()) {
											if (att.getName().equals(refev.attName)) {
												if (refev.value == null) {
													if (object.eGet(att) != null) {
														selected_tmp.remove(candidate);
													}
												}
												else {
													Object val = object.eGet(att);
													if (val instanceof EEnumLiteral) {
														val = ((EEnumLiteral) val).getLiteral();
													}
													if (!val.equals(refev.value)) {
														selected_tmp.remove(candidate);
													}
												}
											}
										}
									}
								}
							}
						}
					}
				}
			}
			else {
				if (refev.refRefName == null) {
					for (EReference ref : candidate.eClass().getEAllReferences()) {
						if (ref.getName().equals(refev.name)) {
							if (candidate.eGet(ref) != null) {
								if (candidate.eGet(ref) instanceof EObject) {
									EObject object = (EObject) candidate.eGet(ref);
									for (EReference reff : object.eClass().getEAllReferences()) {
										if (reff.getName().equals(refev.refName)) {
											if (refev.value == null) {
												if (object.eGet(reff) instanceof EObject) {
													EObject obj = (EObject) object.eGet(reff);
													if (obj != null) {
														if (!selected_tmp.contains(candidate)) {
															selected_tmp.add(candidate);
														}
													}
												}
												if (object.eGet(reff) instanceof List<?>) {
													List<EObject> objs = (List<EObject>) object.eGet(reff);
													if (objs.size() > 0) {
														if (!selected_tmp.contains(candidate)) {
															selected_tmp.add(candidate);
														}
													}
												}
											} else {
												if (object.eGet(reff) instanceof EObject) {
													EObject obj = (EObject) object.eGet(reff);
													if (obj != null) {
														if (refev.value instanceof List<?>) {
															List<EObject> objects = (List<EObject>) refev.value;
															if (!objects.contains(obj)) {
																if (!selected_tmp.contains(candidate)) {
																	selected_tmp.add(candidate);
																}
															}

														}
														else {
															if (refev.value instanceof EObject) {
																if (!EcoreUtil.equals(obj, (EObject) refev.value)) {
																	if (!selected_tmp.contains(candidate)) {
																		selected_tmp.add(candidate);
																	}
																}
															}
														}
													}
												}
												if (object.eGet(reff) instanceof List<?>) {
													List<EObject> objs = (List<EObject>) object.eGet(reff);
													if (refev.value instanceof List<?>) {
														List<EObject> objects = new ArrayList<EObject>();
														objects.addAll((List<EObject>) refev.value);
														boolean b = true;
														for (EObject obj : objs) {
															if (!objects.contains(obj)) {
																b = false;
																break;
															}
															objects.remove(obj);
														}
														if (b == false || objects.size() > 0) {
															if (!selected_tmp.contains(candidate)) {
																selected_tmp.add(candidate);
															}
														}
													}
													else {
														if (refev.value instanceof EObject) {
															boolean exists = false;
															for (EObject obj : objs) {
																if (EcoreUtil.equals(obj, (EObject) refev.value)) {
																	exists = true;
																	break;
																}
															}
															if (exists == true) {
																if (!selected_tmp.contains(candidate)) {
																	selected_tmp.add(candidate);
																}
															}
														}
													}
												}
											}
										}
									}
								}
								if (candidate.eGet(ref) instanceof List<?>) {
									List<EObject> objects = (List<EObject>) candidate.eGet(ref);
									for (EObject object : objects) {
										for (EReference reff : object.eClass().getEAllReferences()) {
											if (reff.getName().equals(refev.refName)) {
												if (refev.value == null) {
													if (object.eGet(reff) instanceof EObject) {
														EObject obj = (EObject) object.eGet(reff);
														if (obj == null) {
															if (!selected_tmp.contains(candidate)) {
																selected_tmp.add(candidate);
															}
														}
													}
													if (object.eGet(reff) instanceof List<?>) {
														List<EObject> objs = (List<EObject>) object.eGet(reff);
														if (objs.size() == 0) {
															if (!selected_tmp.contains(candidate)) {
																selected_tmp.add(candidate);
															}
														}
													}
												}
												else {
													if (object.eGet(reff) instanceof EObject) {
														EObject obj = (EObject) object.eGet(reff);
														if (refev.value instanceof List<?>) {
															List<EObject> objs = (List<EObject>) refev.value;
															if (objs.contains(obj)) {
																if (!selected_tmp.contains(candidate)) {
																	selected_tmp.add(candidate);
																}
															}
														}
														else {
															if (refev.value instanceof EObject) {
																if (EcoreUtil.equals(obj, (EObject) refev.value)) {
																	if (!selected_tmp.contains(candidate)) {
																		selected_tmp.add(candidate);
																	}
																}
															}
														}
													}
													if (object.eGet(reff) instanceof List<?>) {
														List<EObject> objs = (List<EObject>) object.eGet(reff);
														if (refev.value instanceof List<?>) {
															List<EObject> lobjects = new ArrayList<EObject>();
															lobjects.addAll((List<EObject>) refev.value);
															boolean b = true;
															for (EObject obj : objs) {
																if (!lobjects.contains(obj)) {
																	b = false;
																	break;
																}
																lobjects.remove(obj);
															}
															if (b == true && lobjects.size() == 0) {
																if (!selected_tmp.contains(candidate)) {
																	selected_tmp.add(candidate);
																}
															}
														}
														else {
															if (refev.value instanceof EObject) {
																for (EObject obj : objs) {
																	if (EcoreUtil.equals(obj, (EObject) refev.value)) {
																		if (!selected_tmp.contains(candidate)) {
																			selected_tmp.add(candidate);
																		}
																	}
																}
															}
														}
													}
												}
											}
										}
									}
								}
							}
						}
					}
				}
				else {
					for (EReference ref : candidate.eClass().getEAllReferences()) {
						if (ref.getName().equals(refev.name)) {
							if (candidate.eGet(ref) != null) {
								if (candidate.eGet(ref) instanceof EObject) {
									EObject object = (EObject) candidate.eGet(ref);
									for (EReference reff : object.eClass().getEAllReferences()) {
										if (reff.getName().equals(refev.refName)) {
											if (object.eGet(reff) instanceof EObject) {
												EObject obj = (EObject) object.eGet(reff);
												for (EReference refff : obj.eClass().getEAllReferences()) {
													if (refff.getName().equals(refev.refRefName)) {
														if (refev.value == null) {
															if (obj.eGet(refff) instanceof EObject) {
																EObject o = (EObject) obj.eGet(refff);
																if (o == null) {
																	if (!selected_tmp.contains(candidate)) {
																		selected_tmp.add(candidate);
																	}
																}
															}
															if (obj.eGet(refff) instanceof List<?>) {
																List<EObject> oo = (List<EObject>) obj.eGet(refff);
																if (oo.size() == 0) {
																	if (!selected_tmp.contains(candidate)) {
																		selected_tmp.add(candidate);
																	}
																}
																
															}
														}
														else {
															if (obj.eGet(refff) instanceof EObject) {
																EObject o = (EObject) obj.eGet(refff);
																if (refev.value instanceof List<?>) {
																	List<EObject> objects = (List<EObject>) refev.value;
																	if (objects.contains(o)) {
																		if (!selected_tmp.contains(candidate)) {
																			selected_tmp.add(candidate);
																		}
																	}
																}
																else {
																	if (refev.value instanceof EObject) {
																		if (EcoreUtil.equals(o, (EObject) refev.value)) {
																			if (!selected_tmp.contains(candidate)) {
																				selected_tmp.add(candidate);
																			}
																		}
																	}
																}
															}
														}
													}
												}
											}
											else {
												if (object.eGet(reff) instanceof List<?>) {
													List<EObject> objects = (List<EObject>) object.eGet(reff);
													for (EObject obj : objects) {
														for (EReference refff : obj.eClass().getEAllReferences()) {
															if (refff.getName().equals(refev.refRefName)) {
																if (refev.value == null) {
																	if (obj.eGet(refff) instanceof EObject) {
																		EObject o = (EObject) obj.eGet(refff);
																		if (o == null) {
																			if (!selected_tmp.contains(candidate)) {
																				selected_tmp.add(candidate);
																			}
																		}
																	}
																	if (obj.eGet(refff) instanceof List<?>) {
																		List<EObject> oo = (List<EObject>) obj.eGet(refff);
																		if (oo.size() == 0) {
																			if (!selected_tmp.contains(candidate)) {
																				selected_tmp.add(candidate);
																			}
																		}
																		
																	}
																}
																else {
																	if (obj.eGet(refff) instanceof EObject) {
																		EObject o = (EObject) obj.eGet(refff);
																		if (refev.value instanceof List<?>) {
																			List<EObject> objs = (List<EObject>) refev.value;
																			if (objs.contains(o)) {
																				if (!selected_tmp.contains(candidate)) {
																					selected_tmp.add(candidate);
																				}
																			}
																		}
																		else {
																			if (refev.value instanceof EObject) {
																				if (EcoreUtil.equals(o, (EObject) refev.value)) {
																					if (!selected_tmp.contains(candidate)) {
																						selected_tmp.add(candidate);
																					}
																				}
																			}
																		}
																	}
																}
															}
														}
													}
												}
											}
										}
									}
								}
								if (candidate.eGet(ref) instanceof List<?>) {
									List<EObject> objects = (List<EObject>) candidate.eGet(ref);
									for (EObject object : objects) {
										for (EReference reff : object.eClass().getEAllReferences()) {
											if (reff.getName().equals(refev.refName)) {
												if (object.eGet(reff) instanceof EObject) {
													EObject obj = (EObject) object.eGet(reff);
													for (EReference refff : obj.eClass().getEAllReferences()) {
														if (refff.getName().equals(refev.refRefName)) {
															if (refev.value == null) {
																if (obj.eGet(refff) instanceof EObject) {
																	EObject o = (EObject) obj.eGet(refff);
																	if (o == null) {
																		if (!selected_tmp.contains(candidate)) {
																			selected_tmp.add(candidate);
																		}
																	}
																}
																if (obj.eGet(refff) instanceof EObject) {
																	List<EObject> oo = (List<EObject>) obj.eGet(refff);
																	if (oo.size() == 0) {
																		if (!selected_tmp.contains(candidate)) {
																			selected_tmp.add(candidate);
																		}
																	}
																}
															}
															else {
																if (obj.eGet(refff) instanceof EObject) {
																	EObject o = (EObject) obj.eGet(refff);
																	if (refev.value instanceof List<?>) {
																		List<EObject> objs = (List<EObject>) refev.value;
																		if (objs.contains(o)) {
																			if (!selected_tmp.contains(candidate)) {
																				selected_tmp.add(candidate);
																			}
																		}
																	}
																	else {
																		if (refev.value instanceof EObject) {
																			if (EcoreUtil.equals(o, (EObject) refev.value)) {
																				if (!selected_tmp.contains(candidate)) {
																					selected_tmp.add(candidate);
																				}
																			}
																		}
																	}
																}
																if (obj.eGet(refff) instanceof List<?>) {
																	List<EObject> oo = (List<EObject>) obj.eGet(refff);
																	if (refev.value instanceof List<?>) {
																		List<EObject> lobjects = new ArrayList<EObject>();
																		lobjects.addAll((List<EObject>) refev.value);
																		boolean b = true;
																		for (EObject o : oo) {
																			if (!lobjects.contains(o)) {
																				b = false;
																				break;
																			}
																			lobjects.remove(o);
																		}
																		if (b == true && lobjects.size() == 0) {
																			if (!selected_tmp.contains(candidate)) {
																				selected_tmp.add(candidate);
																			}
																		}
																	}
																	else {
																		if (refev.value instanceof EObject) {
																			for (EObject o : oo) {
																				if (EcoreUtil.equals(o, (EObject) refev.value)) {
																					if (!selected_tmp.contains(candidate)) {
																						selected_tmp.add(candidate);
																					}
																				}
																			}
																		}
																	}
																}
															}
														}
													}
												}
											}
										}
									}
								}
							}
						}
					}
				}
			}
		}		
	}
	
	/**
	 * evaluateSecondReferenceAndDifferent evaluates
	 * the second reference expression and next when
	 * the link is an 'and' with operator '<>'
	 * @param refev
	 * @param candidate
	 * @param selected
	 * @param selected_tmp
	 */
	private static void evaluateSecondReferenceAndDifferent(ReferenceEvaluation refev, EObject candidate, Set<EObject> selected, Set<EObject> selected_tmp) {
//		if (refev.size != 0) {
//			EObject container = candidate.eContainer();
//			EReference ref = ModelManager.getReferenceBetweenObjects(container, candidate);
//			Object ob = container.eGet(ref);
//			if (ob instanceof EObject) {
//				if (refev.size == 1) {
//					selected_tmp.remove(candidate);
//				}
//			}
//			if (ob instanceof List<?>) {
//				List<EObject> values = (List<EObject>) ob;
//				if (values.size() == refev.size) {
//					selected_tmp.remove(candidate);
//				}
//			}
//			return;
//		}
		if (refev.name == null) {
			if (refev.container == false) {
				if (refev.value instanceof EObject) {
					if (EcoreUtil.equals(candidate, (EObject) refev.value)) {
						selected_tmp.remove(candidate);
					}
				}
				if (refev.value instanceof List<?>) {
					boolean found = false;
					for (EObject refevvalue : (List<EObject>) refev.value) { 
						if (EcoreUtil.equals(candidate, refevvalue)) {
							found = true;
						}
					}
					if (found) {
						selected_tmp.remove(candidate);
					}
				}
			}
			else {
				if (refev.value instanceof EObject) {
					if (candidate.eContainer() != null && EcoreUtil.equals(candidate.eContainer(), (EObject) refev.value)) {
						selected_tmp.remove(candidate);
					}	
				}
				if (refev.value instanceof List<?>) {
					boolean found = false;
					for (EObject refevvalue : (List<EObject>) refev.value) {
						if (EcoreUtil.equals(candidate.eContainer(), refevvalue)) {
							found = true;
						}
					}
					if (found) {
						selected_tmp.remove(candidate);
					}
				}
			}
		} else {
			if (refev.refName == null) {
				if (refev.attName == null) {
					for (EReference ref : candidate.eClass().getEAllReferences()) {
						if (ref.getName().equals("null")) {
							if (refev.value == null) {
								if (candidate.eGet(ref) instanceof List<?>) {
									List<EObject> objects = (List<EObject>) candidate.eGet(ref);
									if (objects.size() == 0) {
										selected_tmp.remove(candidate);
									}
								}
								else {
									if (candidate.eGet(ref) == null) {
										selected_tmp.remove(candidate);
									}
								}
							}
						} else {
							if (ref.getName().equals(refev.name)) {
								if (candidate.eGet(ref) instanceof List<?>) {
									List<EObject> objects = new ArrayList<EObject>();
									objects.addAll((List<EObject>) candidate.eGet(ref));
									if (refev.value instanceof List<?>) {
										List<EObject> objs = (List<EObject>) refev.value;
										boolean b = true;
										for (EObject obj : objs) {
											if (!objects.contains(obj)) {
												b = false;
												break;
											}
											objects.remove(obj);
										}
										if (b == true && objects.size() == 0) {
											selected_tmp.remove(candidate);
										}
									}
									else {
										EObject obj = (EObject) refev.value;
										if (objects.contains(obj)) {
											selected_tmp.remove(candidate);
										}
									}
								}
								else {
									if (candidate.eGet(ref) instanceof EObject) {
										EObject object = (EObject) candidate.eGet(ref);
										if (refev.value instanceof List<?>) {
											List<EObject> objects = (List<EObject>) refev.value;
											if (objects.contains(object)) {
												selected_tmp.remove(candidate);
											}
										}
										else {
											if (refev.value instanceof EObject) {
												if (EcoreUtil.equals(object, (EObject) refev.value)) {
													selected_tmp.remove(candidate);
												}
											}
										}
									}
								}
							}
						}
					}
				}
				else {
					for (EReference ref : candidate.eClass().getEAllReferences()) {
						if (ref.getName().equals(refev.name)) {
							if (candidate.eGet(ref) != null) {
								if (candidate.eGet(ref) instanceof EObject) {
									EObject object = (EObject) candidate.eGet(ref);
									for (EAttribute att : object.eClass().getEAllAttributes()) {
										if (att.getName().equals(refev.attName)) {
											if (refev.value == null) {
												if (object.eGet(att) == null) {
													selected_tmp.remove(candidate);
												}
											}
											else {
												Object val = object.eGet(att);
												if (val instanceof EEnumLiteral) {
													val = ((EEnumLiteral) val).getLiteral();
												}
												if (val.equals(refev.value)) {
													selected_tmp.remove(candidate);
												}
											}
										}
									}
								}
								if (candidate.eGet(ref) instanceof List<?>) {
									List<EObject> objects = (List<EObject>) candidate.eGet(ref);
									for (EObject object : objects) {
										for (EAttribute att : object.eClass().getEAllAttributes()) {
											if (att.getName().equals(refev.attName)) {
												if (refev.value == null) {
													if (object.eGet(att) == null) {
														selected_tmp.remove(candidate);
													}
												}
												else {
													Object val = object.eGet(att);
													if (val instanceof EEnumLiteral) {
														val = ((EEnumLiteral) val).getLiteral();
													}
													if (val.equals(refev.value)) {
														selected_tmp.remove(candidate);
													}
												}
											}
										}
									}
								}
							}
						}
					}
				}
			}
			else {
				if (refev.refRefName == null) {
					for (EReference ref : candidate.eClass().getEAllReferences()) {
						if (ref.getName().equals("null")) {
							if (candidate.eGet(ref) != null) {
								if (candidate.eGet(ref) instanceof EObject) {
									EObject object = (EObject) candidate.eGet(ref);
									for (EReference reff : object.eClass().getEAllReferences()) {
										if (reff.getName().equals(refev.refName)) {
											if (refev.value == null) {
												if (object.eGet(reff) instanceof EObject) {
													EObject obj = (EObject) object.eGet(reff);
													if (obj == null) {
														selected_tmp.remove(candidate);
													}
												}
												if (object.eGet(reff) instanceof List<?>) {
													List<EObject> objs = (List<EObject>) object.eGet(reff);
													if (objs.size() == 0) {
														selected_tmp.remove(candidate);
													}
												}
											}
										}
									}
								}
								if (candidate.eGet(ref) instanceof List<?>) {
									List<EObject> objects = (List<EObject>) candidate.eGet(ref);
									for (EObject object : objects) {
										for (EReference reff : object.eClass().getEAllReferences()) {
											if (reff.getName().equals(refev.refName)) {
												if (refev.value == null) {
													if (object.eGet(reff) instanceof EObject) {
														EObject obj = (EObject) object.eGet(reff);
														if (obj == null) {
															selected_tmp.remove(candidate);
														}
													}
													if (object.eGet(reff) instanceof List<?>) {
														List<EObject> objs = (List<EObject>) object.eGet(reff);
														if (objs.size() == 0) {
															selected_tmp.remove(candidate);
														}
													}
												}
											}
										}
									}
								}
							}
						} else {
							if (ref.getName().equals(refev.name)) {
								if (candidate.eGet(ref) != null) {
									if (candidate.eGet(ref) instanceof EObject) {
										EObject object = (EObject) candidate.eGet(ref);
										for (EReference reff : object.eClass().getEAllReferences()) {
											if (reff.getName().equals(refev.refName)) {
												if (refev.value != null) {
													if (object.eGet(reff) instanceof EObject) {
														EObject obj = (EObject) object.eGet(reff);
														if (obj != null) {
															if (refev.value instanceof List<?>) {
																List<EObject> objects = (List<EObject>) refev.value;
																if (objects.contains(obj)) {
																	selected_tmp.remove(candidate);
																}
															}
															else {
																if (refev.value instanceof EObject) {
																	if (EcoreUtil.equals(obj, (EObject) refev.value)) {
																		selected_tmp.remove(candidate);
																	}
																}
															}
														}
													}
													if (object.eGet(reff) instanceof List<?>) {
														List<EObject> objs = (List<EObject>) object.eGet(reff);
														if (refev.value instanceof List<?>) {
															List<EObject> objects = new ArrayList<EObject>();
															objects.addAll((List<EObject>) refev.value);
															boolean b = true;
															for (EObject obj : objs) {
																if (!objects.contains(obj)) {
																	b = false;
																	break;
																}
																objects.remove(obj);
															}
															if (b == true && objects.size() == 0) {
																selected_tmp.remove(candidate);
															}
														}
														else {
															if (refev.value instanceof EObject) {
																for (EObject obj : objs) {
																	if (EcoreUtil.equals(obj, (EObject) refev.value)) {
																		selected_tmp.remove(candidate);
																	}
																}
															}
														}
													}
												}
											}
										}
									}
									if (candidate.eGet(ref) instanceof List<?>) {
										List<EObject> objects = (List<EObject>) candidate.eGet(ref);
										for (EObject object : objects) {
											for (EReference reff : object.eClass().getEAllReferences()) {
												if (reff.getName().equals(refev.refName)) {
													if (refev.value != null) {
														if (object.eGet(reff) instanceof EObject && refev.value instanceof EObject) {
															EObject obj = (EObject) object.eGet(reff);
															if (EcoreUtil.equals(obj, (EObject) refev.value)) {
																selected_tmp.remove(candidate);
															}
														}
														if (object.eGet(reff) instanceof List<?>) {
															List<EObject> objs = (List<EObject>) object.eGet(reff);
															if (refev.value instanceof EObject) {
																for (EObject obj : objs) {
																	if (EcoreUtil.equals(obj, (EObject) refev.value)) {
																		selected_tmp.remove(candidate);
																	}
																}
															}
														}
													}
												}
											}
										}
									}
								}
							}
						}
					}
				}
				else {
					for (EReference ref : candidate.eClass().getEAllReferences()) {
						if (ref.getName().equals(refev.name)) {
							if (candidate.eGet(ref) != null) {
								if (candidate.eGet(ref) instanceof EObject) {
									EObject object = (EObject) candidate.eGet(ref);
									for (EReference reff : object.eClass().getEAllReferences()) {
										if (reff.getName().equals(refev.refName)) {
											if (object.eGet(reff) instanceof EObject) {
												EObject obj = (EObject) object.eGet(reff);
												for (EReference refff : obj.eClass().getEAllReferences()) {
													if (refff.getName().equals(refev.refRefName)) {
														if (refev.value == null) {
															if (obj.eGet(refff) instanceof EObject) {
																EObject o = (EObject) obj.eGet(refff);
																if (o == null) {
																	selected_tmp.remove(candidate);
																}
															}
															if (obj.eGet(refff) instanceof List<?>) {
																List<EObject> oo = (List<EObject>) obj.eGet(refff);
																if (oo.size() == 0) {
																	selected_tmp.remove(candidate);
																}
															}
														}
														else {
															if (obj.eGet(refff) instanceof EObject) {
																EObject o = (EObject) obj.eGet(refff);
																if (refev.value instanceof List<?>) {
																	List<EObject> objects = (List<EObject>) refev.value;
																	if (objects.contains(o)) {
																		selected_tmp.remove(candidate);
																	}
																}
																else {
																	if (refev.value instanceof EObject) {
																		if (EcoreUtil.equals(o, (EObject) refev.value)) {
																			selected_tmp.remove(candidate);
																		}
																	}
																}
															}
														}
													}
												}
											}
											else {
												if (object.eGet(reff) instanceof List<?>) {
													List<EObject> objects = (List<EObject>) object.eGet(reff);
													for (EObject obj : objects) {
														for (EReference refff : obj.eClass().getEAllReferences()) {
															if (refff.getName().equals(refev.refRefName)) {
																if (refev.value == null) {
																	if (obj.eGet(refff) instanceof EObject) {
																		EObject o = (EObject) obj.eGet(refff);
																		if (o == null) {
																			selected_tmp.remove(candidate);
																		}
																	}
																	if (obj.eGet(refff) instanceof List<?>) {
																		List<EObject> oo = (List<EObject>) obj.eGet(refff);
																		if (oo.size() == 0) {
																			selected_tmp.remove(candidate);
																		}
																	}
																}
																else {
																	if (obj.eGet(refff) instanceof EObject) {
																		EObject o = (EObject) obj.eGet(refff);
																		if (refev.value instanceof List<?>) {
																			List<EObject> objs = (List<EObject>) refev.value;
																			if (objs.contains(o)) {
																				selected_tmp.remove(candidate);
																			}
																		}
																		else {
																			if (refev.value instanceof EObject) {
																				if (EcoreUtil.equals(o, (EObject) refev.value)) {
																					selected_tmp.remove(candidate);
																				}
																			}
																		}
																	}
																}
															}
														}
													}
												}
											}
										}
									}
								}
								if (candidate.eGet(ref) instanceof List<?>) {
									List<EObject> objects = (List<EObject>) candidate.eGet(ref);
									for (EObject object : objects) {
										for (EReference reff : object.eClass().getEAllReferences()) {
											if (reff.getName().equals(refev.refName)) {
												if (object.eGet(reff) instanceof EObject) {
													EObject obj = (EObject) object.eGet(reff);
													for (EReference refff : obj.eClass().getEAllReferences()) {
														if (refff.getName().equals(refev.refRefName)) {
															if (refev.value == null) {
																if (obj.eGet(refff) instanceof EObject) {
																	EObject o = (EObject) obj.eGet(refff);
																	if (o == null) {
																		selected_tmp.remove(candidate);
																	}
																}
																if (obj.eGet(refff) instanceof EObject) {
																	List<EObject> oo = (List<EObject>) obj.eGet(refff);
																	if (oo.size() == 0) {
																		selected_tmp.remove(candidate);
																	}
																}
															}
															else {
																if (obj.eGet(refff) instanceof EObject) {
																	EObject o = (EObject) obj.eGet(refff);
																	if (refev.value instanceof List<?>) {
																		List<EObject> objs = (List<EObject>) refev.value;
																		if (objs.contains(o)) {
																			selected_tmp.remove(candidate);
																		}
																	}
																	else {
																		if (refev.value instanceof EObject) {
																			if (EcoreUtil.equals(o, (EObject) refev.value)) {
																				selected_tmp.remove(candidate);
																			}
																		}
																	}
																}
																if (obj.eGet(refff) instanceof List<?>) {
																	List<EObject> oo = (List<EObject>) obj.eGet(refff);
																	if (refev.value instanceof List<?>) {
																		List<EObject> lobjects = new ArrayList<EObject>();
																		lobjects.addAll((List<EObject>) refev.value);
																		boolean b = true;
																		for (EObject o : oo) {
																			if (!lobjects.contains(o)) {
																				b = false;
																				break;
																			}
																			lobjects.remove(o);
																		}
																		if (b == true && lobjects.size() == 0) {
																			selected_tmp.remove(candidate);
																		}
																	}
																	else {
																		if (refev.value instanceof EObject) {
																			for (EObject o : oo) {
																				if (EcoreUtil.equals(o, (EObject) refev.value)) {
																					selected_tmp.remove(candidate);
																				}
																			}
																		}
																	}
																}
															}
														}
													}
												}
											}
										}
									}
								}
							}
						}
					}
				}
			}
		}
	}
	
	/**
	 * evaluateSecondReferenceAndIn evaluates
	 * the second reference expression and next when
	 * the link is an 'and' with operator 'in'
	 * @param refev
	 * @param candidate
	 * @param selected
	 * @param selected_tmp
	 */
	private static void evaluateSecondReferenceAndIn(ReferenceEvaluation refev, EObject candidate, Set<EObject> selected, Set<EObject> selected_tmp) {
		if (refev.name != null) {
			if (refev.refName == null) {
				if (refev.attName == null) {
					for (EReference ref : candidate.eClass().getEAllReferences()) {
						if (ref.getName().equals(refev.name)) {
							if (refev.value != null) {
								if (candidate.eGet(ref) instanceof List<?>) {
									List<EObject> objects = new ArrayList<EObject>();
									objects.addAll((List<EObject>) candidate.eGet(ref));
									if (refev.value instanceof List<?>) {
										boolean b = true;
										for (EObject obj : (List<EObject>) refev.value) {
											if (!objects.contains(obj)) {
												b = false;
												break;
											}
											objects.remove(obj);
										}
										if (b == false || objects.size() > 0) {
											selected_tmp.remove(candidate);
										}
									}
									else {
										EObject object = (EObject) refev.value;
										if (!objects.contains(object)) {
											selected_tmp.remove(candidate);
										}
									}
								}
								else {
									if (candidate.eGet(ref) instanceof EObject) {
										EObject object = (EObject) candidate.eGet(ref);
										if (refev.value instanceof List<?>) {
											List<EObject> objects = (List<EObject>) refev.value;
											if (!objects.contains(object)) {
												selected_tmp.remove(candidate);
											}
										}
										else {
											if (refev.value instanceof EObject) {
												if (!EcoreUtil.equals(object, (EObject) refev.value)) {
													selected_tmp.remove(candidate);
												}
											}
										}
									}
								}
							}
						}
					}
				}
				else {
					for (EReference ref : candidate.eClass().getEAllReferences()) {
						if (ref.getName().equals(refev.name)) {
							if (candidate.eGet(ref) != null) {
								if (candidate.eGet(ref) instanceof EObject) {
									EObject object = (EObject) candidate.eGet(ref);
									for (EAttribute att : object.eClass().getEAllAttributes()) {
										if (att.getName().equals(refev.attName)) {
											if (refev.value != null) {
												Object val = object.eGet(att);
												if (val instanceof EEnumLiteral) {
													val = ((EEnumLiteral) val).getLiteral();
												}
												if (!val.equals(refev.value)) {
													selected_tmp.remove(candidate);
												}
											}
										}
									}
								}
								if (candidate.eGet(ref) instanceof List<?>) {
									List<EObject> objects = (List<EObject>) candidate.eGet(ref);
									for (EObject object : objects) {
										for (EAttribute att : object.eClass().getEAllAttributes()) {
											if (att.getName().equals(refev.attName)) {
												if (refev.value != null) {
													Object val = object.eGet(att);
													if (val instanceof EEnumLiteral) {
														val = ((EEnumLiteral) val).getLiteral();
													}
													if (!val.equals(refev.value)) {
														selected_tmp.remove(candidate);
													}
												}
											}
										}
									}
								}
							}
						}
					}
				}
			}
			else {
				if (refev.refRefName == null) {
					for (EReference ref : candidate.eClass().getEAllReferences()) {
						if (ref.getName().equals(refev.name)) {
							if (candidate.eGet(ref) != null) {
								if (candidate.eGet(ref) instanceof EObject) {
									EObject object = (EObject) candidate.eGet(ref);
									for (EReference reff : object.eClass().getEAllReferences()) {
										if (reff.getName().equals(refev.refName)) {
											if (refev.value != null) {
												if (object.eGet(reff) instanceof EObject) {
													EObject obj = (EObject) object.eGet(reff);
													if (obj != null) {
														if (refev.value instanceof List<?>) {
															List<EObject> objects = (List<EObject>) refev.value;
															if (!objects.contains(obj)) {
																if (!selected_tmp.contains(candidate)) {
																	selected_tmp.add(candidate);
																}
															}

														}
														else {
															if (refev.value instanceof EObject) {
																if (!EcoreUtil.equals(obj, (EObject) refev.value)) {
																	if (!selected_tmp.contains(candidate)) {
																		selected_tmp.add(candidate);
																	}
																}
															}
														}
													}
												}
												if (object.eGet(reff) instanceof List<?>) {
													List<EObject> objs = (List<EObject>) object.eGet(reff);
													if (refev.value instanceof List<?>) {
														List<EObject> objects = new ArrayList<EObject>();
														objects.addAll((List<EObject>) refev.value);
														boolean b = true;
														for (EObject obj : objs) {
															if (!objects.contains(obj)) {
																b = false;
																break;
															}
															objects.remove(obj);
														}
														if (b == false || objects.size() > 0) {
															if (!selected_tmp.contains(candidate)) {
																selected_tmp.add(candidate);
															}
														}
													}
													else {
														if (refev.value instanceof EObject) {
															boolean exists = false;
															for (EObject obj : objs) {
																if (EcoreUtil.equals(obj, (EObject) refev.value)) {
																	exists = true;
																	break;
																}
															}
															if (exists == true) {
																if (!selected_tmp.contains(candidate)) {
																	selected_tmp.add(candidate);
																}
															}
														}
													}
												}
											}
										}
									}
								}
								if (candidate.eGet(ref) instanceof List<?>) {
									List<EObject> objects = (List<EObject>) candidate.eGet(ref);
									for (EObject object : objects) {
										for (EReference reff : object.eClass().getEAllReferences()) {
											if (reff.getName().equals(refev.refName)) {
												if (refev.value != null) {
													if (object.eGet(reff) instanceof EObject) {
														EObject obj = (EObject) object.eGet(reff);
														if (refev.value instanceof List<?>) {
															List<EObject> objs = (List<EObject>) refev.value;
															if (objs.contains(obj)) {
																if (!selected_tmp.contains(candidate)) {
																	selected_tmp.add(candidate);
																}
															}
														}
														else {
															if (refev.value instanceof EObject) {
																if (EcoreUtil.equals(obj, (EObject) refev.value)) {
																	if (!selected_tmp.contains(candidate)) {
																		selected_tmp.add(candidate);
																	}
																}
															}
														}
													}
													if (object.eGet(reff) instanceof List<?>) {
														List<EObject> objs = (List<EObject>) object.eGet(reff);
														if (refev.value instanceof List<?>) {
															List<EObject> lobjects = new ArrayList<EObject>();
															lobjects.addAll((List<EObject>) refev.value);
															boolean b = true;
															for (EObject obj : objs) {
																if (!lobjects.contains(obj)) {
																	b = false;
																	break;
																}
																lobjects.remove(obj);
															}
															if (b == true && lobjects.size() == 0) {
																if (!selected_tmp.contains(candidate)) {
																	selected_tmp.add(candidate);
																}
															}
														}
														else {
															if (refev.value instanceof EObject) {
																for (EObject obj : objs) {
																	if (EcoreUtil.equals(obj, (EObject) refev.value)) {
																		if (!selected_tmp.contains(candidate)) {
																			selected_tmp.add(candidate);
																		}
																	}
																}
															}
														}
													}
												}
											}
										}
									}
								}
							}
						}
					}
				}
				else {
					for (EReference ref : candidate.eClass().getEAllReferences()) {
						if (ref.getName().equals(refev.name)) {
							if (candidate.eGet(ref) != null) {
								if (candidate.eGet(ref) instanceof EObject) {
									EObject object = (EObject) candidate.eGet(ref);
									for (EReference reff : object.eClass().getEAllReferences()) {
										if (reff.getName().equals(refev.refName)) {
											if (object.eGet(reff) instanceof EObject) {
												EObject obj = (EObject) object.eGet(reff);
												for (EReference refff : obj.eClass().getEAllReferences()) {
													if (refff.getName().equals(refev.refRefName)) {
														if (refev.value != null) {
															if (obj.eGet(refff) instanceof EObject) {
																EObject o = (EObject) obj.eGet(refff);
																if (refev.value instanceof List<?>) {
																	List<EObject> objects = (List<EObject>) refev.value;
																	if (objects.contains(o)) {
																		if (!selected_tmp.contains(candidate)) {
																			selected_tmp.add(candidate);
																		}
																	}
																}
																else {
																	if (refev.value instanceof EObject) {
																		if (EcoreUtil.equals(o, (EObject) refev.value)) {
																			if (!selected_tmp.contains(candidate)) {
																				selected_tmp.add(candidate);
																			}
																		}
																	}
																}
															}
														}
													}
												}
											}
											else {
												if (object.eGet(reff) instanceof List<?>) {
													List<EObject> objects = (List<EObject>) object.eGet(reff);
													for (EObject obj : objects) {
														for (EReference refff : obj.eClass().getEAllReferences()) {
															if (refff.getName().equals(refev.refRefName)) {
																if (refev.value != null) {
																	if (obj.eGet(refff) instanceof EObject) {
																		EObject o = (EObject) obj.eGet(refff);
																		if (refev.value instanceof List<?>) {
																			List<EObject> objs = (List<EObject>) refev.value;
																			if (objs.contains(o)) {
																				if (!selected_tmp.contains(candidate)) {
																					selected_tmp.add(candidate);
																				}
																			}
																		}
																		else {
																			if (refev.value instanceof EObject) {
																				if (EcoreUtil.equals(o, (EObject) refev.value)) {
																					if (!selected_tmp.contains(candidate)) {
																						selected_tmp.add(candidate);
																					}
																				}
																			}
																		}
																	}
																}
															}
														}
													}
												}
											}
										}
									}
								}
								if (candidate.eGet(ref) instanceof List<?>) {
									List<EObject> objects = (List<EObject>) candidate.eGet(ref);
									for (EObject object : objects) {
										for (EReference reff : object.eClass().getEAllReferences()) {
											if (reff.getName().equals(refev.refName)) {
												if (object.eGet(reff) instanceof EObject) {
													EObject obj = (EObject) object.eGet(reff);
													for (EReference refff : obj.eClass().getEAllReferences()) {
														if (refff.getName().equals(refev.refRefName)) {
															if (refev.value != null) {
																if (obj.eGet(refff) instanceof EObject) {
																	EObject o = (EObject) obj.eGet(refff);
																	if (refev.value instanceof List<?>) {
																		List<EObject> objs = (List<EObject>) refev.value;
																		if (objs.contains(o)) {
																			if (!selected_tmp.contains(candidate)) {
																				selected_tmp.add(candidate);
																			}
																		}
																	}
																	else {
																		if (refev.value instanceof EObject) {
																			if (EcoreUtil.equals(o, (EObject) refev.value)) {
																				if (!selected_tmp.contains(candidate)) {
																					selected_tmp.add(candidate);
																				}
																			}
																		}
																	}
																}
																if (obj.eGet(refff) instanceof List<?>) {
																	List<EObject> oo = (List<EObject>) obj.eGet(refff);
																	if (refev.value instanceof List<?>) {
																		List<EObject> lobjects = new ArrayList<EObject>();
																		lobjects.addAll((List<EObject>) refev.value);
																		boolean b = true;
																		for (EObject o : oo) {
																			if (!lobjects.contains(o)) {
																				b = false;
																				break;
																			}
																			lobjects.remove(o);
																		}
																		if (b == true && lobjects.size() == 0) {
																			if (!selected_tmp.contains(candidate)) {
																				selected_tmp.add(candidate);
																			}
																		}
																	}
																	else {
																		if (refev.value instanceof EObject) {
																			for (EObject o : oo) {
																				if (EcoreUtil.equals(o, (EObject) refev.value)) {
																					if (!selected_tmp.contains(candidate)) {
																						selected_tmp.add(candidate);
																					}
																				}
																			}
																			
																		}
																	}
																}
															}
														}
													}
												}
											}
										}
									}
								}
							}
						}
					}
				}
			}
		}
	}

	/**
	 * evaluateSecondReferenceIs evaluates the second reference expression
	 * when the operator is 'is'
	 * @param refev
	 * @param candidate
	 * @param selected
	 */
	private static void evaluateSecondReferenceAndIs(ReferenceEvaluation refev, EObject candidate, Set<EObject> selected, Set<EObject> selected_tmp) {
		if (refev.name == null) {
			if (refev.container == false) {
				if (refev.value != null && !EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) candidate).eClass())) {
					selected_tmp.remove(candidate);
				}
			}
			else if (candidate.eContainer() != null && refev.value != null && !EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) candidate).eContainer().eClass()) ) {
				selected_tmp.remove(candidate);
			}
		}
		else {
			Object obj = ModelManager.getReferredObject(refev.name, candidate);
			if (obj instanceof EObject) {
				if (refev.refName == null) {
					if (refev.attName == null) {
						if (refev.value != null && !EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) obj).eClass())) {
							selected_tmp.remove(candidate);
						}
					}
				}
				else {
					if (refev.refRefName == null) {
						Object refObj = ModelManager.getReferredObject(refev.refName, (EObject) obj);
						if (refObj != null) {
							if (refObj instanceof EObject) {
								if (refev.value != null && !EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) refObj).eClass())) {
									selected_tmp.remove(candidate);
								}
							}
							else {
								List<EObject> objects = (List<EObject>) refObj;
								for (EObject object : objects) {
									if (refev.value != null && !EcoreUtil.equals(((EObject) refev.value).eClass(), object.eClass())) {
										selected_tmp.remove(candidate);
										break;
									}
								}
							}
						}
					}
					else {
						Object refObj = ModelManager.getReferredObject(refev.refName, (EObject) obj);
						if (refObj != null) {
							if (refObj instanceof EObject) {
								Object refRefObj = ModelManager.getReferredObject(refev.refRefName, (EObject) refObj);
								if (refev.value != null && refRefObj != null && !EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) refRefObj).eClass())) {
									selected_tmp.remove(candidate);
								}
							}
							else {
								List<EObject> objects = (List<EObject>) refObj;
								for (EObject object : objects) {
									Object refRefObj = ModelManager.getReferredObject(refev.refRefName, (EObject) object);
									if (refev.value != null && refRefObj != null && !EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) refRefObj).eClass())) {
										selected_tmp.remove(candidate);
										break;
									}
								}
							}
						}
					}
				}
			}
			if (obj instanceof List<?>) {
				List<EObject> objects = (List<EObject>) obj;
				for (EObject object : objects) {
					if (refev.refName == null) {
						if (refev.attName == null) {
							if (!EcoreUtil.equals((EObject) refev.value, object)) {
								selected_tmp.remove(candidate);
								break;
							}
						}
					}
					else {
						if (refev.refRefName == null) {
							Object refObj = ModelManager.getReferredObject(refev.refName, object);
							if (refObj != null) {
								if (refObj instanceof EObject) {
									Object refRefObj = ModelManager.getReferredObject(refev.refRefName, (EObject) refObj);
									if (refev.value != null && refRefObj != null && !EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) refRefObj).eClass())) {
										selected_tmp.remove(candidate);
										break;
									}
								}
								else {
									List<EObject> refObjects = (List<EObject>) refObj;
									boolean found = false;
									for (EObject refOb : refObjects) {
										Object refRefObj = ModelManager.getReferredObject(refev.refRefName, (EObject) refOb);
										if (refev.value != null && refRefObj != null && !EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) refRefObj).eClass())) {
											selected_tmp.remove(candidate);
											found = true;
											break;
										}
									}
									if (found == true) {
										break;
									}
								}
							}
						}
					}
				}
			}
		}
	}

	/**
	 * evaluateSecondReferenceIs evaluates the second reference expression
	 * when the operator is 'is'
	 * @param refev
	 * @param candidate
	 * @param selected
	 */
	private static void evaluateSecondReferenceOrIs(ReferenceEvaluation refev, EObject candidate, Set<EObject> selected, Set<EObject> selected_tmp) {
		if (refev.name == null) {
			if (refev.container == false) {
				if (refev.value != null && EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) candidate).eClass())) {
					selected_tmp.add(candidate);
				}
			}
			else if (candidate.eContainer() != null && refev.value != null && EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) candidate).eContainer().eClass()) ) {
				selected_tmp.add(candidate);
			}
		}
		else {
			Object obj = ModelManager.getReferredObject(refev.name, candidate);
			if (obj instanceof EObject) {
				if (refev.refName == null) {
					if (refev.attName == null) {
						if (refev.value != null && EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) obj).eClass())) {
							selected_tmp.add(candidate);
						}
					}
				}
				else {
					if (refev.refRefName == null) {
						Object refObj = ModelManager.getReferredObject(refev.refName, (EObject) obj);
						if (refObj != null) {
							if (refObj instanceof EObject) {
								if (refev.value != null && EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) refObj).eClass())) {
									selected_tmp.add(candidate);
								}
							}
							else {
								List<EObject> objects = (List<EObject>) refObj;
								for (EObject object : objects) {
									if (refev.value != null && EcoreUtil.equals(((EObject) refev.value).eClass(), object)) {
										selected_tmp.add(candidate);
										break;
									}
								}
							}
						}
					}
					else {
						Object refObj = ModelManager.getReferredObject(refev.refName, (EObject) obj);
						if (refObj != null) {
							if (refObj instanceof EObject) {
								Object refRefObj = ModelManager.getReferredObject(refev.refRefName, (EObject) refObj);
								if (refev.value != null && refRefObj != null && EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) refRefObj).eClass())) {
									selected_tmp.add(candidate);
								}
							}
							else {
								List<EObject> objects = (List<EObject>) refObj;
								for (EObject object : objects) {
									Object refRefObj = ModelManager.getReferredObject(refev.refRefName, (EObject) object);
									if (refev.value != null && refRefObj != null && EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) refRefObj).eClass())) {
										selected_tmp.add(candidate);
										break;
									}
								}
							}
						}
					}
				}
			}
			if (obj instanceof List<?>) {
				List<EObject> objects = (List<EObject>) obj;
				for (EObject object : objects) {
					if (refev.refName == null) {
						if (refev.attName == null) {
							if (refev.value != null && EcoreUtil.equals(((EObject) refev.value).eClass(), object.eClass())) {
								selected_tmp.add(candidate);
								break;
							}
						}
					}
					else {
						if (refev.refRefName == null) {
							Object refObj = ModelManager.getReferredObject(refev.refName, object);
							if (refObj != null) {
								if (refObj instanceof EObject) {
									Object refRefObj = ModelManager.getReferredObject(refev.refRefName, (EObject) refObj);
									if (refev.value != null && refRefObj != null && EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) refRefObj).eClass())) {
										selected_tmp.add(candidate);
										break;
									}
								}
								else {
									List<EObject> refObjects = (List<EObject>) refObj;
									boolean found = false;
									for (EObject refOb : refObjects) {
										Object refRefObj = ModelManager.getReferredObject(refev.refRefName, (EObject) refOb);
										if (refev.value != null && refRefObj != null && EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) refRefObj).eClass())) {
											selected_tmp.add(candidate);
											found = true;
											break;
										}
									}
									if (found == true) {
										break;
									}
								}
							}
						}
					}
				}
			}
		}
	}

	/**
	 * evaluateSecondReferenceNot evaluates the second reference expression
	 * when the operator is 'not'
	 * @param refev
	 * @param candidate
	 * @param selected
	 */
	private static void evaluateSecondReferenceAndNot(ReferenceEvaluation refev, EObject candidate, Set<EObject> selected, Set<EObject> selected_tmp) {
		if (refev.name == null) {
			if (refev.container == false) {
				if (refev.value != null && EcoreUtil.equals(((EObject) refev.value).eClass(), candidate.eClass())) {
					selected_tmp.remove(candidate);
				}
			}
			else if (candidate.eContainer() != null && refev.value != null && EcoreUtil.equals(((EObject) refev.value).eClass(), candidate.eContainer().eClass()) ) {
				selected_tmp.remove(candidate);
			}
			return;
		}
		Object obj = ModelManager.getReferredObject(refev.name, candidate);
		if (obj instanceof EObject) {
			if (refev.refName == null) {
				if (refev.attName == null) {
					if (refev.value != null && EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) obj).eClass())) {
						selected_tmp.remove(candidate);
					}
				}
			}
			else {
				if (refev.refRefName == null) {
					Object refObj = ModelManager.getReferredObject(refev.refName, (EObject) obj);
					if (refObj != null) {
						if (refObj instanceof EObject) {
							if (refev.value != null && EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) refObj).eClass())) {
								selected_tmp.remove(candidate);
							}
						}
						else {
							List<EObject> objects = (List<EObject>) refObj;
							for (EObject object : objects) {
								if (refev.value != null && EcoreUtil.equals(((EObject) refev.value).eClass(), object.eClass())) {
									selected_tmp.remove(candidate);
									break;
								}
							}
						}
					}
				}
				else {
					Object refObj = ModelManager.getReferredObject(refev.refName, (EObject) obj);
					if (refObj != null) {
						if (refObj instanceof EObject) {
							Object refRefObj = ModelManager.getReferredObject(refev.refRefName, (EObject) refObj);
							if (refev.value != null && refRefObj != null && EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) refRefObj).eClass())) {
								selected_tmp.remove(candidate);
							}
						}
						else {
							List<EObject> objects = (List<EObject>) refObj;
							for (EObject object : objects) {
								Object refRefObj = ModelManager.getReferredObject(refev.refRefName, (EObject) object);
								if (refev.value != null && refRefObj != null && EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) refRefObj).eClass())) {
									selected_tmp.remove(candidate);
									break;
								}
							}
						}
					}
				}
			}
		}
		if (obj instanceof List<?>) {
			List<EObject> objects = (List<EObject>) obj;
			for (EObject object : objects) {
				if (refev.refName == null) {
					if (refev.attName == null) {
						if (refev.value != null && EcoreUtil.equals(((EObject) refev.value).eClass(), object.eClass())) {
							selected_tmp.remove(candidate);
							break;
						}
					}
				}
				else {
					if (refev.refRefName == null) {
						Object refObj = ModelManager.getReferredObject(refev.refName, object);
						if (refObj != null) {
							if (refObj instanceof EObject) {
								Object refRefObj = ModelManager.getReferredObject(refev.refRefName, (EObject) refObj);
								if (refev.value != null && refRefObj != null && EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) refRefObj).eClass())) {
									selected_tmp.remove(candidate);
									break;
								}
							}
							else {
								List<EObject> refObjects = (List<EObject>) refObj;
								boolean found = false;
								for (EObject refOb : refObjects) {
									Object refRefObj = ModelManager.getReferredObject(refev.refRefName, (EObject) refOb);
									if (refev.value != null && refRefObj != null && EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) refRefObj).eClass())) {
										selected_tmp.remove(candidate);
										found = true;
										break;
									}
								}
								if (found == true) {
									break;
								}
							}
						}
					}
				}
			}
		}
	}

	/**
	 * evaluateSecondReferenceNot evaluates the second reference expression
	 * when the operator is 'not'
	 * @param refev
	 * @param candidate
	 * @param selected
	 */
	private static void evaluateSecondReferenceOrNot(ReferenceEvaluation refev, EObject candidate, Set<EObject> selected, Set<EObject> selected_tmp) {
		if (refev.name == null) {
			if (refev.container == false) {
				if (refev.value != null && !EcoreUtil.equals(((EObject) refev.value).eClass(), candidate.eClass())) {
					selected_tmp.add(candidate);
				}
			}
			else if (candidate.eContainer() != null && refev.value != null && !EcoreUtil.equals(((EObject) refev.value).eClass(), candidate.eContainer().eClass())) {
				selected_tmp.add(candidate);
			}
			return;
		}
		Object obj = ModelManager.getReferredObject(refev.name, candidate);
		if (obj instanceof EObject) {
			if (refev.refName == null) {
				if (refev.attName == null) {
					if (refev.value != null && !EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) obj).eClass())) {
						selected_tmp.add(candidate);
					}
				}
			}
			else {
				if (refev.refRefName == null) {
					Object refObj = ModelManager.getReferredObject(refev.refName, (EObject) obj);
					if (refObj != null) {
						if (refObj instanceof EObject) {
							if (refev.value != null && !EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) refObj).eClass())) {
								selected_tmp.add(candidate);
							}
						}
						else {
							List<EObject> objects = (List<EObject>) refObj;
							for (EObject object : objects) {
								if (refev.value != null && !EcoreUtil.equals(((EObject) refev.value).eClass(), object.eClass())) {
									selected_tmp.add(candidate);
									break;
								}
							}
						}
					}
				}
				else {
					Object refObj = ModelManager.getReferredObject(refev.refName, (EObject) obj);
					if (refObj != null) {
						if (refObj instanceof EObject) {
							Object refRefObj = ModelManager.getReferredObject(refev.refRefName, (EObject) refObj);
							if (refev.value != null && refRefObj != null && !EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) refRefObj).eClass())) {
								selected_tmp.add(candidate);
							}
						}
						else {
							List<EObject> objects = (List<EObject>) refObj;
							for (EObject object : objects) {
								Object refRefObj = ModelManager.getReferredObject(refev.refRefName, (EObject) object);
								if (refev.value != null && refRefObj != null && !EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) refRefObj).eClass())) {
									selected_tmp.add(candidate);
									break;
								}
							}
						}
					}
				}
			}
		}
		if (obj instanceof List<?>) {
			List<EObject> objects = (List<EObject>) obj;
			for (EObject object : objects) {
				if (refev.refName == null) {
					if (refev.attName == null) {
						if (refev.value != null && !EcoreUtil.equals(((EObject) refev.value).eClass(), object.eClass())) {
							selected_tmp.add(candidate);
							break;
						}
					}
				}
				else {
					if (refev.refRefName == null) {
						Object refObj = ModelManager.getReferredObject(refev.refName, object);
						if (refObj != null) {
							if (refObj instanceof EObject) {
								Object refRefObj = ModelManager.getReferredObject(refev.refRefName, (EObject) refObj);
								if (refev.value != null && refRefObj != null && !EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) refRefObj).eClass())) {
									selected_tmp.add(candidate);
									break;
								}
							}
							else {
								List<EObject> refObjects = (List<EObject>) refObj;
								boolean found = false;
								for (EObject refOb : refObjects) {
									Object refRefObj = ModelManager.getReferredObject(refev.refRefName, (EObject) refOb);
									if (refev.value != null && refRefObj != null && !EcoreUtil.equals(((EObject) refev.value).eClass(), ((EObject) refRefObj).eClass())) {
										selected_tmp.add(candidate);
										found = true;
										break;
									}
								}
								if (found == true) {
									break;
								}
							}
						}
					}
				}
			}
		}
	}

//	private static void evaluateSecondReferenceAndGreater(ReferenceEvaluation refev, EObject candidate, Set<EObject> selected, Set<EObject> selected_tmp) {
//		if (refev.size != 0) {
//			EObject container = candidate.eContainer();
//			EReference ref = ModelManager.getReferenceBetweenObjects(container, candidate);
//			Object ob = container.eGet(ref);
//			if (ob instanceof EObject) {
//				if (refev.size <= 1) {
//					selected_tmp.remove(candidate);
//				}
//			}
//			if (ob instanceof List<?>) {
//				List<EObject> values = (List<EObject>) ob;
//				if (values.size() <= refev.size) {
//					selected_tmp.remove(candidate);
//				}
//			}
//		}
//	}

//	private static void evaluateSecondReferenceAndGreaterOrEquals(ReferenceEvaluation refev, EObject candidate, Set<EObject> selected, Set<EObject> selected_tmp) {
//		if (refev.size != 0) {
//			EObject container = candidate.eContainer();
//			EReference ref = ModelManager.getReferenceBetweenObjects(container, candidate);
//			Object ob = container.eGet(ref);
//			if (ob instanceof List<?>) {
//				List<EObject> values = (List<EObject>) ob;
//				if (values.size() < refev.size) {
//					selected_tmp.remove(candidate);
//				}
//			}
//		}
//	}
	
//	private static void evaluateSecondReferenceAndLower(ReferenceEvaluation refev, EObject candidate, Set<EObject> selected, Set<EObject> selected_tmp) {
//		if (refev.size != 0) {
//			EObject container = candidate.eContainer();
//			EReference ref = ModelManager.getReferenceBetweenObjects(container, candidate);
//			Object ob = container.eGet(ref);
//			if (ob instanceof EObject) {
//				if (refev.size >= 1) {
//					selected_tmp.remove(candidate);
//				}
//			}
//			if (ob instanceof List<?>) {
//				List<EObject> values = (List<EObject>) ob;
//				if (values.size() >= refev.size) {
//					selected_tmp.remove(candidate);
//				}
//			}
//		}
//	}

//	private static void evaluateSecondReferenceAndLowerOrEquals(ReferenceEvaluation refev, EObject candidate, Set<EObject> selected, Set<EObject> selected_tmp) {
//		if (refev.size != 0) {
//			EObject container = candidate.eContainer();
//			EReference ref = ModelManager.getReferenceBetweenObjects(container, candidate);
//			Object ob = container.eGet(ref);
//			if (ob instanceof List<?>) {
//				List<EObject> values = (List<EObject>) ob;
//				if (values.size() > refev.size) {
//					selected_tmp.remove(candidate);
//				}
//			}
//		}
//	}
	
	/**
	 * evaluateSecondReferenceAnd evaluates second reference
	 * expression and next when preceded by an 'and' operator
	 * @param refev
	 * @param candidates
	 * @param selected
	 * @param selected_tmp
	 */
	private static void evaluateSecondReferenceAnd(ReferenceEvaluation refev, List<EObject> candidates, Set<EObject> selected, Set<EObject> selected_tmp) {
		for (EObject candidate : selected) {
			if (refev.operator.equals("equals")) {
				evaluateSecondReferenceAndEquals(refev, candidate, selected, selected_tmp);
			}
			if (refev.operator.equals("different")) {
				evaluateSecondReferenceAndDifferent(refev, candidate, selected, selected_tmp);
			}
			if (refev.operator.equals("in")) {
				evaluateSecondReferenceAndIn(refev, candidate, selected, selected_tmp);
			}
			if (refev.operator.equals("is")) {
				evaluateSecondReferenceAndIs(refev, candidate, selected, selected_tmp);
			}
			if (refev.operator.equals("not")) {
				evaluateSecondReferenceAndNot(refev, candidate, selected, selected_tmp);
			}
//			if (refev.operator.equals("gt")) {
//				evaluateSecondReferenceAndGreater(refev, candidate, selected, selected_tmp);
//			}
//			if (refev.operator.equals("gte")) {
//				evaluateSecondReferenceAndGreaterOrEquals(refev, candidate, selected, selected_tmp);
//			}
//			if (refev.operator.equals("lt")) {
//				evaluateSecondReferenceAndLower(refev, candidate, selected, selected_tmp);
//			}
//			if (refev.operator.equals("lte")) {
//				evaluateSecondReferenceAndLowerOrEquals(refev, candidate, selected, selected_tmp);
//			}
		}		
	}
	
	/**
	 * evaluateSecondReferenceOrEquals evaluates
	 * the second reference expression and next when
	 * the link is an 'or' with operator '='
	 * @param refev
	 * @param candidate
	 * @param selected
	 * @param selected_tmp
	 */
	protected static void evaluateSecondReferenceOrEquals(ReferenceEvaluation refev, EObject candidate, Set<EObject> selected, Set<EObject> selected_tmp) {
//		if (refev.size != 0) {
//			EObject container = candidate.eContainer();
//			EReference ref = ModelManager.getReferenceBetweenObjects(container, candidate);
//			Object ob = container.eGet(ref);
//			if (ob instanceof EObject) {
//				if (refev.size == 1) {
//					selected_tmp.add(candidate);
//				}
//			}
//			if (ob instanceof List<?>) {
//				List<EObject> values = (List<EObject>) ob;
//				if (values.size() == refev.size) {
//					selected_tmp.add(candidate);
//				}
//			}
//			return;
//		}
		if (refev.name == null) {
			if (refev.container == false) {
				if (refev.value instanceof EObject) {
					boolean found = false;
					if (EcoreUtil.equals(candidate, (EObject) refev.value)) {
						found = true;
					}
					else if (candidate.eIsProxy()){
						EObject resolve = EcoreUtil.resolve((EObject) refev.value, candidate.eResource().getResourceSet());
						if (resolve != null && EcoreUtil.equals(candidate, resolve)) {
							found = true;
						}
					}
					else if (((EObject) refev.value).eIsProxy()){
						EObject resolve = EcoreUtil.resolve(((EObject) refev.value), candidate.eResource().getResourceSet());
						if (resolve != null && EcoreUtil.equals(candidate, resolve)) {
							found = true;
						}
					}
					if (found) {
						if (!selected_tmp.contains(candidate)) {
							selected_tmp.add(candidate);
						}
					}
				}
				if (refev.value instanceof List<?>) {
					boolean found = false;
					for (EObject refevvalue : (List<EObject>) refev.value) { 
						if (EcoreUtil.equals(candidate, refevvalue)) {
							found = true;
							break;
						}
						else if (candidate.eIsProxy()) {
							EObject resolve = EcoreUtil.resolve(refevvalue, candidate.eResource().getResourceSet());
							if (resolve != null && EcoreUtil.equals(candidate, resolve)) {
								found = true;
								break;
							}
						}
						else if (refevvalue.eIsProxy()) {
							EObject resolve = EcoreUtil.resolve(refevvalue, candidate.eResource().getResourceSet());
							if (resolve != null && EcoreUtil.equals(candidate, resolve)) {
								found = true;
								break;
							}
						}
					}
					if (found) {
						if (!selected_tmp.contains(candidate)) {
							selected_tmp.add(candidate);
						}
					}
				}
			}
			else {
				if (refev.value instanceof EObject) {
					if (candidate.eContainer() != null) {
						boolean found = false;
						if (EcoreUtil.equals(candidate.eContainer(), (EObject) refev.value)) {
							found = true;
						}
						else if (candidate.eIsProxy()) {
							EObject resolve = EcoreUtil.resolve((EObject) refev.value, candidate.eResource().getResourceSet());
							if (resolve != null && EcoreUtil.equals(candidate.eContainer(), resolve)) {
								found = true;
							}
						}
						else if (((EObject) refev.value).eIsProxy()){
							EObject resolve = EcoreUtil.resolve(((EObject) refev.value), candidate.eResource().getResourceSet());
							if (resolve != null && EcoreUtil.equals(candidate.eContainer(), resolve)) {
								found = true;
							}
						}
						if (found) {
							if (!selected_tmp.contains(candidate)) {
								selected_tmp.add(candidate);
							}
						}
					}
				}
				if (refev.value instanceof List<?>) {
					boolean found = false;
					for (EObject refevvalue : (List<EObject>) refev.value) {
						if (EcoreUtil.equals(candidate.eContainer(), refevvalue)) {
							found = true;
							break;
						}
						else if (candidate.eIsProxy()) {
							EObject resolve = EcoreUtil.resolve(refevvalue, candidate.eResource().getResourceSet());
							if (resolve != null && EcoreUtil.equals(candidate.eContainer(), resolve)) {
								found = true;
								break;
							}
						}
						else if (refevvalue.eIsProxy()) {
							EObject resolve = EcoreUtil.resolve(refevvalue, candidate.eResource().getResourceSet());
							if (resolve != null && EcoreUtil.equals(candidate.eContainer(), resolve)) {
								found = true;
								break;
							}
						}
					}
					if (found) {
						if (!selected_tmp.contains(candidate)) {
							selected_tmp.add(candidate);
						}
					}
				}
			}
		} else {
			if (refev.refName == null) {
				if (refev.attName == null) {
					for (EReference ref : candidate.eClass().getEAllReferences()) {
						if (ref.getName().equals(refev.name)) {
							if (refev.value == null) {
								if (candidate.eGet(ref) instanceof List<?>) {
									List<EObject> objects = (List<EObject>) candidate.eGet(ref);
									if (objects.size() == 0) {
										if (!selected_tmp.contains(candidate)) {
											selected_tmp.add(candidate);
										}
									}
								}
								else {
									if (candidate.eGet(ref) == null) {
										if (!selected_tmp.contains(candidate)) {
											selected_tmp.add(candidate);
										}
									}
								}
							} else {
								if (candidate.eGet(ref) instanceof List<?>) {
									List<EObject> objects = new ArrayList<EObject>();
									objects.addAll((List<EObject>) candidate.eGet(ref));
									if (refev.value instanceof List<?>) {
										boolean b = true;
										for (EObject obj : (List<EObject>) refev.value) {
											if (!objects.contains(obj)) {
												b = false;
												break;
											}
											objects.remove(obj);
										}
										if (b == true && objects.size() == 0) {
											if (!selected_tmp.contains(candidate)) {
												selected_tmp.add(candidate);
											}
										}
										else if (b == false && candidate.eIsProxy()) {
											objects.clear();
											objects.addAll((List<EObject>) candidate.eGet(ref));
											b = true;
											for (EObject obj : (List<EObject>) refev.value) {
												EObject resolve = EcoreUtil.resolve(obj, candidate.eResource().getResourceSet());
												if (resolve != null) {
													if (!objects.contains(resolve)) {
														b = false;
														break;
													}
													objects.remove(resolve);
												}
											}
											if (b == true && objects.size() == 0) {
												if (!selected_tmp.contains(candidate)) {
													selected_tmp.add(candidate);
												}
											}
										}
										else if (b == false) {
											objects.clear();
											objects.addAll((List<EObject>) candidate.eGet(ref));
											b = true;
											for (EObject refevvalue : (List<EObject>) refev.value) {
												if (refevvalue.eIsProxy()) {
													EObject resolve = EcoreUtil.resolve(refevvalue, candidate.eResource().getResourceSet());
													if (resolve != null) {
														if (!objects.contains(resolve)) {
															b = false;
															break;
														}
														objects.remove(resolve);
													}
												}
											}
											if (b == true && objects.size() == 0) {
												if (!selected_tmp.contains(candidate)) {
													selected_tmp.add(candidate);
												}
											}
										}
									}
									else {
										EObject object = (EObject) refev.value;
										if (objects.contains(object)) {
											if (!selected_tmp.contains(candidate)) {
												selected_tmp.add(candidate);
											}
										}
										else if (candidate.eIsProxy()) {
											EObject resolve = EcoreUtil.resolve(object, candidate.eResource().getResourceSet());
											if (resolve != null && objects.contains(resolve)) {
												if (!selected_tmp.contains(candidate)) {
													selected_tmp.add(candidate);
												}
											}
										}
										else if (object.eIsProxy()) {
											EObject resolve = EcoreUtil.resolve(object, candidate.eResource().getResourceSet());
											if (resolve != null && objects.contains(resolve)) {
												if (!selected_tmp.contains(candidate)) {
													selected_tmp.add(candidate);
												}
											}
										}
									}
								}
								else {
									if (candidate.eGet(ref) instanceof EObject) {
										EObject object = (EObject) candidate.eGet(ref);
										if (refev.value instanceof List<?>) {
											List<EObject> objects = (List<EObject>) refev.value;
											if (objects.contains(object)) {
												if (!selected_tmp.contains(candidate)) {
													selected_tmp.add(candidate);
												}
											}
											else if (candidate.eIsProxy()) {
												EObject resolve = EcoreUtil.resolve(object, candidate.eResource().getResourceSet());
												if (resolve != null && objects.contains(resolve)) {
													if (!selected_tmp.contains(candidate)) {
														selected_tmp.add(candidate);
													}
												}
											}
											else if (object.eIsProxy()) {
												EObject resolve = EcoreUtil.resolve(object, candidate.eResource().getResourceSet());
												if (resolve != null && objects.contains(resolve)) {
													if (!selected_tmp.contains(candidate)) {
														selected_tmp.add(candidate);
													}
												}
											}
										}
										else {
											if (refev.value instanceof EObject) { 
												if (EcoreUtil.equals(object, (EObject) refev.value)) {
													if (!selected_tmp.contains(candidate)) {
														selected_tmp.add(candidate);
													}
												}
												else if (object.eIsProxy()) {
													EObject resolve = EcoreUtil.resolve(object, ((EObject) refev.value).eResource().getResourceSet());
													if (resolve != null && EcoreUtil.equals((EObject) refev.value, resolve)) {
														if (!selected_tmp.contains(candidate)) {
															selected_tmp.add(candidate);
														}
													}
												}
												else if (((EObject) refev.value).eIsProxy()) {
													EObject resolve = EcoreUtil.resolve((EObject) refev.value, candidate.eResource().getResourceSet());
													if (resolve != null && EcoreUtil.equals(object, resolve)) {
														if (!selected_tmp.contains(candidate)) {
															selected_tmp.add(candidate);
														}
													}
												}
											}
										}
									}
								}
							}
						}
					}
				}
				else {
					for (EReference ref : candidate.eClass().getEAllReferences()) {
						if (ref.getName().equals(refev.name)) {
							if (candidate.eGet(ref) != null) {
								if (candidate.eGet(ref) instanceof EObject) {
									EObject object = (EObject) candidate.eGet(ref);
									for (EAttribute att : object.eClass().getEAllAttributes()) {
										if (att.getName().equals(refev.attName)) {
											if (refev.value == null) {
												if (object.eGet(att) == null) {
													if (!selected_tmp.contains(candidate)) {
														selected_tmp.add(candidate);
													}
												}
											}
											else {
												Object val = object.eGet(att);
												if (val instanceof EEnumLiteral) {
													val = ((EEnumLiteral) val).getLiteral();
												}
												if (val.equals(refev.value)) {
													if (!selected_tmp.contains(candidate)) {
														selected_tmp.add(candidate);
													}
												}
											}
										}
									}
								}
								if (candidate.eGet(ref) instanceof List<?>) {
									List<EObject> objects = (List<EObject>) candidate.eGet(ref);
									for (EObject object : objects) {
										for (EAttribute att : object.eClass().getEAllAttributes()) {
											if (att.getName().equals(refev.attName)) {
												if (refev.value == null) {
													if (object.eGet(att) == null) {
														if (!selected_tmp.contains(candidate)) {
															selected_tmp.add(candidate);
														}
													}
												}
												else {
													Object val = object.eGet(att);
													if (val instanceof EEnumLiteral) {
														val = ((EEnumLiteral) val).getLiteral();
													}
													if (val.equals(refev.value)) {
														if (!selected_tmp.contains(candidate)) {
															selected_tmp.add(candidate);
														}
													}
												}
											}
										}
									}
								}
							}
						}
					}
				}
			}
			else {
				for (EReference ref : candidate.eClass().getEAllReferences()) {
					if (ref.getName().equals(refev.name)) {
						if (candidate.eGet(ref) != null) {
							if (candidate.eGet(ref) instanceof EObject) {
								EObject object = (EObject) candidate.eGet(ref);
								for (EReference reff : object.eClass().getEAllReferences()) {
									if (reff.getName().equals(refev.refName)) {
										if (refev.value == null) {
											if (object.eGet(reff) instanceof EObject) {
												EObject obj = (EObject) object.eGet(ref);
												if (obj == null) {
													if (!selected_tmp.contains(candidate)) {
														selected_tmp.add(candidate);
													}
												}
											}
											if (object.eGet(reff) instanceof List<?>) {
												List<EObject> objs = (List<EObject>) object.eGet(ref);
												if (objs.size() == 0) {
													if (!selected_tmp.contains(candidate)) {
														selected_tmp.add(candidate);
													}
												}
											}
										} else {
											if (object.eGet(reff) instanceof EObject) {
												EObject obj = (EObject) object.eGet(ref);
												if (refev.value instanceof List<?>) {
													List<EObject> objects = (List<EObject>) refev.value;
													if (objects.contains(obj)) {
														if (!selected_tmp.contains(candidate)) {
															selected_tmp.add(candidate);
														}
													}
												}
												else {
													if (refev.value instanceof EObject) {
														if (EcoreUtil.equals(obj, (EObject) refev.value)) {
															if (!selected_tmp.contains(candidate)) {
																selected_tmp.add(candidate);
															}
														}
													}
												}
											}
											if (object.eGet(reff) instanceof List<?>) {
												List<EObject> objs = (List<EObject>) object.eGet(ref);
												if (refev.value instanceof List<?>) {
													List<EObject> objects = new ArrayList<EObject>();
													objects.addAll((List<EObject>) refev.value);
													boolean b = true;
													for (EObject obj : objs) {
														if (!objects.contains(obj)) {
															b = false;
															break;
														}
														objects.remove(obj);
													}
													if (b == true && objects.size() == 0) {
														if (!selected_tmp.contains(candidate)) {
															selected_tmp.add(candidate);
														}
													}
												}
												else {
													if (refev.value instanceof EObject) {
														boolean exists = false;
														for (EObject obj : objs) {
															if (EcoreUtil.equals(obj, (EObject) refev.value)) {
																exists = true;
																break;
															}
														}
														if (exists == true) {
															if (!selected_tmp.contains(candidate)) {
																selected_tmp.add(candidate);
															}
														}
													}
												}
											}
										}
									}
								}
							}
							if (candidate.eGet(ref) instanceof List<?>) {
								List<EObject> objects = (List<EObject>) candidate.eGet(ref);
								for (EObject object : objects) {
									for (EReference reff : object.eClass().getEAllReferences()) {
										if (reff.getName().equals(refev.refName)) {
											if (refev.value == null) {
												if (object.eGet(reff) instanceof EObject) {
													EObject obj = (EObject) object.eGet(ref);
													if (obj == null) {
														if (!selected_tmp.contains(candidate)) {
															selected_tmp.add(candidate);
														}
													}
												}
												if (object.eGet(reff) instanceof List<?>) {
													List<EObject> objs = (List<EObject>) object.eGet(ref);
													if (objs.size() == 0) {
														if (!selected_tmp.contains(candidate)) {
															selected_tmp.add(candidate);
														}
													}
												}
											} else {
												if (object.eGet(reff) instanceof EObject) {
													EObject obj = (EObject) object.eGet(reff);
													if (refev.value instanceof List<?>) {
														List<EObject> objs = (List<EObject>) refev.value;
														if (objs.contains(obj)) {
															if (!selected_tmp.contains(candidate)) {
																selected_tmp.add(candidate);
															}
														}
													}
													else {
														if (refev.value instanceof EObject) {
															if (EcoreUtil.equals(obj, (EObject) refev.value)) {
																if (!selected_tmp.contains(candidate)) {
																	selected_tmp.add(candidate);
																}
															}
														}
													}
												}
												if (object.eGet(reff) instanceof List<?>) {
													List<EObject> objs = (List<EObject>) object.eGet(reff);
													if (refev.value instanceof List<?>) {
														List<EObject> lobjects = new ArrayList<EObject>();
														lobjects.addAll((List<EObject>) refev.value);
														boolean b = true;
														for (EObject obj : objs) {
															if (!lobjects.contains(obj)) {
																b = false;
																break;
															}
															lobjects.remove(obj);
														}
														if (b == true && lobjects.size() == 0) {
															if (!selected_tmp.contains(candidate)) {
																selected_tmp.add(candidate);
															}
														}
													}
													else {
														if (refev.value instanceof EObject) {
															boolean found = false;
															for (EObject obj : objs) {
																if (EcoreUtil.equals(obj, (EObject) refev.value)) {
																	found = true;
																	break;
																}
															}
															if (found) {
																if (!selected_tmp.contains(candidate)) {
																	selected_tmp.add(candidate);
																}
															}
														}
													}
												}
											}
										}
									}
								}
							}
						}
					}
				}
			}
		}
	}
	
	/**
	 * evaluateSecondReferenceOrDifferent evaluates
	 * the second reference expression and next when
	 * the link is an 'or' with operator '<>'
	 * @param refev
	 * @param candidate
	 * @param selected
	 * @param selected_tmp
	 */
	private static void evaluateSecondReferenceOrDifferent(ReferenceEvaluation refev, EObject candidate, Set<EObject> selected, Set<EObject> selected_tmp) {
//		if (refev.size != 0) {
//			EObject container = candidate.eContainer();
//			EReference ref = ModelManager.getReferenceBetweenObjects(container, candidate);
//			Object ob = container.eGet(ref);
//			if (ob instanceof EObject) {
//				if (refev.size != 1) {
//					selected_tmp.add(candidate);
//				}
//			}
//			if (ob instanceof List<?>) {
//				List<EObject> values = (List<EObject>) ob;
//				if (values.size() != refev.size) {
//					selected_tmp.add(candidate);
//				}
//			}
//			return;
//		}
		if (refev.name == null) {
			if (refev.container == false) {
				if (refev.value instanceof EObject) {
					if (!EcoreUtil.equals(candidate, (EObject) refev.value)) {
						if (!selected_tmp.contains(candidate)) {
							selected_tmp.add(candidate);
						}
					}
				}
				if (refev.value instanceof List<?>) 
				{
					boolean found = false;
					for (EObject refevvalue : (List<EObject>) refev.value) { 
						if (EcoreUtil.equals(candidate, refevvalue)) {
							found = true;
							break;
						}
					}
					if (!found) {
						if (!selected_tmp.contains(candidate)) {
							selected_tmp.add(candidate);
						}
					}
				}
			}
			else {
				if (refev.value instanceof EObject) {
					if (candidate.eContainer() != null && !EcoreUtil.equals(candidate.eContainer(), (EObject) refev.value)) {
						if (!selected_tmp.contains(candidate)) {
							selected_tmp.add(candidate);
						}
					}	
				}
				if (refev.value instanceof List<?>) {
					boolean found = false;
					for (EObject refevvalue : (List<EObject>) refev.value) {
						if (EcoreUtil.equals(candidate.eContainer(), refevvalue)) {
							found = true;
							break;
						}
					}
					if (!found) {
						if (!selected_tmp.contains(candidate)) {
							selected_tmp.add(candidate);
						}
					}
				}
			}
		} else {
			if (refev.refName == null) {
				if (refev.attName == null) {
					for (EReference ref : candidate.eClass().getEAllReferences()) {
						if (refev.value == null) {
							if (candidate.eGet(ref) != null) {
								if (candidate.eGet(ref) instanceof List<?>) {
									List<EObject> objects = (List<EObject>) candidate.eGet(ref);
									if (objects.size() > 0) {
										if (!selected_tmp.contains(candidate)) {
											selected_tmp.add(candidate);
										}
									}
								}
								else {
									if (candidate.eGet(ref) == null) {
										if (!selected_tmp.contains(candidate)) {
											selected_tmp.add(candidate);
										}
									}
								}
							}
						} else {
							if (ref.getName().equals(refev.name)) {
								if (candidate.eGet(ref) instanceof List<?>) {
									List<EObject> objects = new ArrayList<EObject>();
									objects.addAll((List<EObject>) candidate.eGet(ref));
									if (refev.value instanceof List<?>) {
										List<EObject> objs = (List<EObject>) refev.value;
										boolean b = true;
										for (EObject obj : objs) {
											if (!objects.contains(obj)) {
												b = false;
												break;
											}
											objects.remove(obj);
										}
										if (b == false || objects.size() > 0) {
											if (!selected_tmp.contains(candidate)) {
												selected_tmp.add(candidate);
											}
										}
									}
									else {
										EObject obj = (EObject) refev.value;
										if (!objects.contains(obj)) {
											if (!selected_tmp.contains(candidate)) {
												selected_tmp.add(candidate);
											}
										}
									}
								}
								else {
									if (candidate.eGet(ref) instanceof EObject) {
										EObject object = (EObject) candidate.eGet(ref);
										if (refev.value instanceof List<?>) {
											List<EObject> objects = (List<EObject>) refev.value;
											if (!objects.contains(object)) {
												if (!selected_tmp.contains(candidate)) {
													selected_tmp.add(candidate);
												}
											}
										}
										if (refev.value instanceof EObject) {
											if (!EcoreUtil.equals(object, (EObject) refev.value)) {
												if (!selected_tmp.contains(candidate)) {
													selected_tmp.add(candidate);
												}
											}
										}
									}
								}
							}
						}
					}
				}
				else {
					for (EReference ref : candidate.eClass().getEAllReferences()) {
						if (ref.getName().equals(refev.name)) {
							if (candidate.eGet(ref) != null) {
								if (candidate.eGet(ref) instanceof EObject) {
									EObject object = (EObject) candidate.eGet(ref);
									for (EAttribute att : object.eClass().getEAllAttributes()) {
										if (att.getName().equals(refev.attName)) {
											if (refev.value == null) {
												if (object.eGet(att) != null) {
													if (!selected_tmp.contains(candidate)) {
														selected_tmp.add(candidate);
													}
												}
											}
											else {
												Object val = object.eGet(att);
												if (val instanceof EEnumLiteral) {
													val = ((EEnumLiteral) val).getLiteral();
												}
												if (!val.equals(refev.value)) {
													if (!selected_tmp.contains(candidate)) {
														selected_tmp.add(candidate);
													}
												}
											}
										}
									}
								}
								if (candidate.eGet(ref) instanceof List<?>) {
									List<EObject> objects = (List<EObject>) candidate.eGet(ref);
									for (EObject object : objects) {
										for (EAttribute att : object.eClass().getEAllAttributes()) {
											if (att.getName().equals(refev.attName)) {
												if (refev.value == null) {
													if (object.eGet(att) != null) {
														if (!selected_tmp.contains(candidate)) {
															selected_tmp.add(candidate);
														}
													}
												}
												else {
													Object val = object.eGet(att);
													if (val instanceof EEnumLiteral) {
														val = ((EEnumLiteral) val).getLiteral();
													}
													if (!val.equals(refev.value)) {
														if (!selected_tmp.contains(candidate)) {
															selected_tmp.add(candidate);
														}
													}
												}
											}
										}
									}
								}
							}
						}
					}
				}
			}
			else {
				for (EReference ref : candidate.eClass().getEAllReferences()) {
					if (ref.getName().equals(refev.name)) {
						if (candidate.eGet(ref) != null) {
							if (candidate.eGet(ref) instanceof EObject) {
								EObject object = (EObject) candidate.eGet(ref);
								for (EReference reff : object.eClass().getEAllReferences()) {
									if (refev.value == null) {
										if (object.eGet(reff) instanceof EObject) {
											EObject obj = (EObject) object.eGet(reff);
											if (obj != null) {
												if (!selected_tmp.contains(candidate)) {
													selected_tmp.add(candidate);
												}
											}
										}
										if (object.eGet(reff) instanceof List<?>) {
											List<EObject> objs = (List<EObject>) object.eGet(reff);
											boolean exists = false;
											for (EObject obj : objs) {
												if (obj.equals(refev.value)) {
													exists = true;
													break;
												}
											}
											if (exists == false) {
												if (!selected_tmp.contains(candidate)) {
													selected_tmp.add(candidate);
												}
											}
										}
									}
								}
							}
							if (candidate.eGet(ref) instanceof List<?>) {
								List<EObject> objects = (List<EObject>) candidate.eGet(ref);
								for (EObject object : objects) {
									for (EReference reff : object.eClass().getEAllReferences()) {
										if (refev.value == null) {
											if (object.eGet(reff) instanceof EObject) {
												EObject obj = (EObject) object.eGet(reff);
												if (obj != null) {
													if (!selected_tmp.contains(candidate)) {
														selected_tmp.add(candidate);
													}
												}
											}
											if (object.eGet(reff) instanceof List<?>) {
												List<EObject> objs = (List<EObject>) object.eGet(reff);
												for (EObject obj : objs) {
													if (obj != null) {
														if (!selected_tmp.contains(candidate)) {
															selected_tmp.add(candidate);
														}
													}
												}
											}
										} else {
											if (object.eGet(reff) instanceof EObject) {
												EObject obj = (EObject) object.eGet(reff);
												if (refev.value instanceof List<?>) {
													List<EObject> objs = (List<EObject>) refev.value;
													if (!objs.contains(obj)) {
														if (!selected_tmp.contains(candidate)) {
															selected_tmp.add(candidate);
														}
													}
												}
												else {
													if (refev.value instanceof EObject) {
														if (!EcoreUtil.equals(obj, (EObject) refev.value)) {
															if (!selected_tmp.contains(candidate)) {
																selected_tmp.add(candidate);
															}
														}
													}
												}
											}
											if (object.eGet(reff) instanceof List<?>) {
												List<EObject> objs = (List<EObject>) object.eGet(reff);
												if (refev.value instanceof List<?>) {
													List<EObject> lobjects = new ArrayList<EObject>();
													lobjects.addAll((List<EObject>) refev.value);
													boolean b = true;
													for (EObject obj : objs) {
														if (!lobjects.contains(obj)) {
															b = false;
															break;
														}
														lobjects.remove(obj);
													}
													if (b == false || lobjects.size() > 0) {
														if (!selected_tmp.contains(candidate)) {
															selected_tmp.add(candidate);
														}
													}
												}
												else {
													if (refev.value instanceof EObject) {
														boolean exists = false;
														for (EObject obj : objs) {
															if (EcoreUtil.equals(obj, (EObject) refev.value)) {
																exists = true;
																break;
															}
														}
														if (exists == false) {
															if (!selected_tmp.contains(candidate)) {
																selected_tmp.add(candidate);
															}
														}
													}
												}
											}
										}
									}
								}
							}
						}
					}
				}
			}
		}
	}
	
	/**
	 * evaluateSecondReferenceOrIn evaluates
	 * the second reference expression and next when
	 * the link is an 'or' with operator 'in'
	 * @param refev
	 * @param candidate
	 * @param selected
	 * @param selected_tmp
	 */
	private static void evaluateSecondReferenceOrIn(ReferenceEvaluation refev, EObject candidate, Set<EObject> selected, Set<EObject> selected_tmp) {
		if (refev.name != null) {
			if (refev.refName == null) {
				if (refev.attName == null) {
					for (EReference ref : candidate.eClass().getEAllReferences()) {
						if (ref.getName().equals(refev.name)) {
							if (refev.value != null) {
								if (candidate.eGet(ref) instanceof List<?>) {
									List<EObject> objects = new ArrayList<EObject>();
									objects.addAll((List<EObject>) candidate.eGet(ref));
									if (refev.value instanceof List<?>) {
										boolean b = true;
										for (EObject obj : (List<EObject>) refev.value) {
											if (!objects.contains(obj)) {
												b = false;
												break;
											}
											objects.remove(obj);
										}
										if (b == true && objects.size() == 0) {
											if (!selected_tmp.contains(candidate)) {
												selected_tmp.add(candidate);
											}
										}
									}
									else {
										EObject object = (EObject) refev.value;
										if (objects.contains(object)) {
											if (!selected_tmp.contains(candidate)) {
												selected_tmp.add(candidate);
											}
										}
									}
								}
								else {
									if (candidate.eGet(ref) instanceof EObject) {
										EObject object = (EObject) candidate.eGet(ref);
										if (refev.value instanceof List<?>) {
											List<EObject> objects = (List<EObject>) refev.value;
											if (objects.contains(object)) {
												if (!selected_tmp.contains(candidate)) {
													selected_tmp.add(candidate);
												}
											}
										}
										else {
											if (refev.value instanceof EObject) {
												if (EcoreUtil.equals(object, (EObject) refev.value)) {
													if (!selected_tmp.contains(candidate)) {
														selected_tmp.add(candidate);
													}
												}
											}
										}
									}
								}
							}
						}
					}
				}
				else {
					for (EReference ref : candidate.eClass().getEAllReferences()) {
						if (ref.getName().equals(refev.name)) {
							if (candidate.eGet(ref) != null) {
								if (candidate.eGet(ref) instanceof EObject) {
									EObject object = (EObject) candidate.eGet(ref);
									for (EAttribute att : object.eClass().getEAllAttributes()) {
										if (att.getName().equals(refev.attName)) {
											if (refev.value == null) {
												if (object.eGet(att) == null) {
													if (!selected_tmp.contains(candidate)) {
														selected_tmp.add(candidate);
													}
												}
											}
											else {
												Object val = object.eGet(att);
												if (val instanceof EEnumLiteral) {
													val = ((EEnumLiteral) val).getLiteral();
												}
												if (val.equals(refev.value)) {
													if (!selected_tmp.contains(candidate)) {
														selected_tmp.add(candidate);
													}
												}
											}
										}
									}
								}
								if (candidate.eGet(ref) instanceof List<?>) {
									List<EObject> objects = (List<EObject>) candidate.eGet(ref);
									for (EObject object : objects) {
										for (EAttribute att : object.eClass().getEAllAttributes()) {
											if (att.getName().equals(refev.attName)) {
												if (refev.value == null) {
													if (object.eGet(att) == null) {
														if (!selected_tmp.contains(candidate)) {
															selected_tmp.add(candidate);
														}
													}
												}
												else {
													Object val = object.eGet(att);
													if (val instanceof EEnumLiteral) {
														val = ((EEnumLiteral) val).getLiteral();
													}
													if (val.equals(refev.value)) {
														if (!selected_tmp.contains(candidate)) {
															selected_tmp.add(candidate);
														}
													}
												}
											}
										}
									}
								}
							}
						}
					}
				}
			}
			else {
				for (EReference ref : candidate.eClass().getEAllReferences()) {
					if (ref.getName().equals(refev.name)) {
						if (candidate.eGet(ref) != null) {
							if (candidate.eGet(ref) instanceof EObject) {
								EObject object = (EObject) candidate.eGet(ref);
								for (EReference reff : object.eClass().getEAllReferences()) {
									if (reff.getName().equals(refev.refName)) {
										if (refev.value != null) {
											if (object.eGet(reff) instanceof EObject) {
												EObject obj = (EObject) object.eGet(ref);
												if (refev.value instanceof List<?>) {
													List<EObject> objects = (List<EObject>) refev.value;
													if (objects.contains(obj)) {
														if (!selected_tmp.contains(candidate)) {
															selected_tmp.add(candidate);
														}
													}
												}
												else {
													if (refev.value instanceof EObject) {
														if (EcoreUtil.equals(obj, (EObject) refev.value)) {
															if (!selected_tmp.contains(candidate)) {
																selected_tmp.add(candidate);
															}
														}
													}
												}
											}
											if (object.eGet(reff) instanceof List<?>) {
												List<EObject> objs = (List<EObject>) object.eGet(ref);
												if (refev.value instanceof List<?>) {
													List<EObject> objects = new ArrayList<EObject>();
													objects.addAll((List<EObject>) refev.value);
													boolean b = true;
													for (EObject obj : objs) {
														if (!objects.contains(obj)) {
															b = false;
															break;
														}
														objects.remove(obj);
													}
													if (b == true && objects.size() == 0) {
														if (!selected_tmp.contains(candidate)) {
															selected_tmp.add(candidate);
														}
													}
												}
												else {
													if (refev.value instanceof EObject) {
														boolean exists = false;
														for (EObject obj : objs) {
															if (EcoreUtil.equals(obj, (EObject) refev.value)) {
																exists = true;
																break;
															}
														}
														if (exists == true) {
															if (!selected_tmp.contains(candidate)) {
																selected_tmp.add(candidate);
															}
														}
													}
												}
											}
										}
									}
								}
							}
							if (candidate.eGet(ref) instanceof List<?>) {
								List<EObject> objects = (List<EObject>) candidate.eGet(ref);
								for (EObject object : objects) {
									for (EReference reff : object.eClass().getEAllReferences()) {
										if (reff.getName().equals(refev.refName)) {
											if (refev.value != null) {
												if (object.eGet(reff) instanceof EObject) {
													EObject obj = (EObject) object.eGet(reff);
													if (refev.value instanceof List<?>) {
														List<EObject> objs = (List<EObject>) refev.value;
														if (objs.contains(obj)) {
															if (!selected_tmp.contains(candidate)) {
																selected_tmp.add(candidate);
															}
														}
													}
													else {
														if (refev.value instanceof EObject) {
															if (EcoreUtil.equals(obj, (EObject) refev.value)) {
																if (!selected_tmp.contains(candidate)) {
																	selected_tmp.add(candidate);
																}
															}
														}
													}
												}
												if (object.eGet(reff) instanceof List<?>) {
													List<EObject> objs = (List<EObject>) object.eGet(reff);
													if (refev.value instanceof List<?>) {
														List<EObject> lobjects = new ArrayList<EObject>();
														lobjects.addAll((List<EObject>) refev.value);
														boolean b = true;
														for (EObject obj : objs) {
															if (!lobjects.contains(obj)) {
																b = false;
																break;
															}
															lobjects.remove(obj);
														}
														if (b == true && lobjects.size() == 0) {
															if (!selected_tmp.contains(candidate)) {
																selected_tmp.add(candidate);
															}
														}
													}
													else {
														if (refev.value instanceof EObject) {
															boolean found = false;
															for (EObject obj : objs) {
																if (EcoreUtil.equals(obj, (EObject) refev.value)) {
																	found = true;
																	break;
																}
															}
															if (found) {
																if (!selected_tmp.contains(candidate)) {
																	selected_tmp.add(candidate);
																}
															}
														}
													}
												}
											}
										}
									}
								}
							}
						}
					}
				}
			}
		}
	}
	
//	private static void evaluateSecondReferenceOrGreater(ReferenceEvaluation refev, EObject candidate, Set<EObject> selected, Set<EObject> selected_tmp) {
//		if (refev.size != 0) {
//			EObject container = candidate.eContainer();
//			EReference ref = ModelManager.getReferenceBetweenObjects(container, candidate);
//			Object ob = container.eGet(ref);
//			if (ob instanceof List<?>) {
//				List<EObject> values = (List<EObject>) ob;
//				if (values.size() > refev.size) {
//					selected_tmp.add(candidate);
//				}
//			}
//		}
//	}

//	private static void evaluateSecondReferenceOrGreaterOrEquals(ReferenceEvaluation refev, EObject candidate, Set<EObject> selected, Set<EObject> selected_tmp) {
//		if (refev.size != 0) {
//			EObject container = candidate.eContainer();
//			EReference ref = ModelManager.getReferenceBetweenObjects(container, candidate);
//			Object ob = container.eGet(ref);
//			if (ob instanceof EObject) {
//				if (refev.size == 1) {
//					selected_tmp.add(candidate);
//				}
//			}
//			if (ob instanceof List<?>) {
//				List<EObject> values = (List<EObject>) ob;
//				if (values.size() >= refev.size) {
//					selected_tmp.add(candidate);
//				}
//			}
//		}
//	}
	
//	private static void evaluateSecondReferenceOrLower(ReferenceEvaluation refev, EObject candidate, Set<EObject> selected, Set<EObject> selected_tmp) {
//		if (refev.size != 0) {
//			EObject container = candidate.eContainer();
//			EReference ref = ModelManager.getReferenceBetweenObjects(container, candidate);
//			Object ob = container.eGet(ref);
//			if (ob instanceof List<?>) {
//				List<EObject> values = (List<EObject>) ob;
//				if (values.size() < refev.size) {
//					selected_tmp.add(candidate);
//				}
//			}
//		}
//	}

//	private static void evaluateSecondReferenceOrLowerOrEquals(ReferenceEvaluation refev, EObject candidate, Set<EObject> selected, Set<EObject> selected_tmp) {
//		if (refev.size != 0) {
//			EObject container = candidate.eContainer();
//			EReference ref = ModelManager.getReferenceBetweenObjects(container, candidate);
//			Object ob = container.eGet(ref);
//			if (ob instanceof EObject) {
//				if (refev.size == 1) {
//					selected_tmp.add(candidate);
//				}
//			}
//			if (ob instanceof List<?>) {
//				List<EObject> values = (List<EObject>) ob;
//				if (values.size() <= refev.size) {
//					selected_tmp.add(candidate);
//				}
//			}
//		}
//	}

	/**
	 * evaluateSecondReferenceOr evaluates second reference
	 * expression and next when preceded by an 'or' operator
	 * @param refev
	 * @param candidates
	 * @param selected
	 * @param selected_tmp
	 */
	private static void evaluateSecondReferenceOr(ReferenceEvaluation refev, List<EObject> candidates, Set<EObject> selected, Set<EObject> selected_tmp) {
		for (EObject candidate : candidates) {
			if (refev.operator.equals("equals")) {
				evaluateSecondReferenceOrEquals(refev, candidate, selected, selected_tmp);
			}
			if (refev.operator.equals("different")) {
				evaluateSecondReferenceOrDifferent(refev, candidate, selected, selected_tmp);
			}
			if (refev.operator.equals("in")) {
				evaluateSecondReferenceOrIn(refev, candidate, selected, selected_tmp);
			}
			if (refev.operator.equals("is")) {
				evaluateSecondReferenceOrIs(refev, candidate, selected, selected_tmp);
			}
			if (refev.operator.equals("not")) {
				evaluateSecondReferenceOrNot(refev, candidate, selected, selected_tmp);
			}
//			if (refev.operator.equals("gt")) {
//				evaluateSecondReferenceOrGreater(refev, candidate, selected, selected_tmp);
//			}
//			if (refev.operator.equals("gte")) {
//				evaluateSecondReferenceOrGreaterOrEquals(refev, candidate, selected, selected_tmp);
//			}
//			if (refev.operator.equals("lt")) {
//				evaluateSecondReferenceOrLower(refev, candidate, selected, selected_tmp);
//			}
//			if (refev.operator.equals("lte")) {
//				evaluateSecondReferenceOrLowerOrEquals(refev, candidate, selected, selected_tmp);
//			}
		}
	}
		
	/**
	 * evaluate returns the objects that matches the given expression
	 * @param candidates
	 * @param exp
	 * @return
	 */
	protected static List<EObject> evaluate(List<EObject> candidates, Expression exp) {
		Set<EObject> selected = new LinkedHashSet<EObject>();
		Set<EObject> selected_tmp = null;
//		Map<EObject, EObject> dictionary = new HashMap<EObject, EObject>();

		List<EObject> ret = new ArrayList<EObject>();
		if (candidates == null) {
			return ret;
		}
//		List<EObject> candidates_tmp = new ArrayList<EObject>();
//		for (EObject candidate : candidates) {
//			EObject candidate_tmp = EcoreUtil.copy(candidate);
//			candidates_tmp.add(candidate_tmp);
//			dictionary.put(candidate_tmp, candidate);
//		}
		if (exp.first instanceof AttributeEvaluation) {
			evaluateFirstAttribute((AttributeEvaluation) exp.first, candidates/*candidates_tmp*/, selected);
		}
		if (exp.first instanceof ReferenceEvaluation) {
			evaluateFirstReference((ReferenceEvaluation) exp.first, candidates/*candidates_tmp*/, selected);
		}

		selected_tmp = new LinkedHashSet<EObject>();
		selected_tmp.addAll(selected);

		if (exp.operator.size() > 0) {
			int i = 0;
			for (Evaluation ev : exp.second) {
				if (ev instanceof AttributeEvaluation) {
					if (exp.operator.get(i).type.equals("and")) {
						evaluateSecondAttributeAnd((AttributeEvaluation) ev, candidates/*candidates_tmp*/, selected, selected_tmp);
					}
					if (exp.operator.get(i).type.equals("or")) {
						evaluateSecondAttributeOr((AttributeEvaluation) ev, candidates/*candidates_tmp*/, selected, selected_tmp);
					}
				}
				if (ev instanceof ReferenceEvaluation) {
					if (exp.operator.get(i).type.equals("and")) {
						evaluateSecondReferenceAnd((ReferenceEvaluation) ev, candidates/*candidates_tmp*/, selected, selected_tmp);
					}
					if (exp.operator.get(i).type.equals("or")) {
						evaluateSecondReferenceOr((ReferenceEvaluation) ev, candidates/*candidates_tmp*/, selected, selected_tmp);
					}
				}
				i++;
			}
		}

		for (EObject sel : selected_tmp) {
			ret.add(sel/*dictionary.get(sel)*/);
		}
		
		return ret;
	}
	
	private static int check(EObject root) {

	    if (root == null) {
	        return 1;
	    }

	    /*
	     * Check the root itself first.
	     */
	    if (!checkObject(root)) {
	        return 1;
	    }

	    /*
	     * Then check every contained EObject.
	     */
	    TreeIterator<EObject> iterator =
	        root.eAllContents();

	    while (iterator.hasNext()) {

	        EObject object =
	            iterator.next();

	        if (!checkObject(object)) {
	            return 1;
	        }
	    }

	    return 0;
	}
	
	private static int check(
	        List<EObject> objects) {

	    if (objects == null) {
	        return 1;
	    }

	    for (EObject object : objects) {

	        if (check(object) != 0) {
	            return 1;
	        }
	    }

	    return 0;
	}

	private static boolean checkObject(
	        EObject object) {

	    try {

	        for (EAttribute attribute :
	                object.eClass()
	                      .getEAllAttributes()) {

	            if (!checkFeature(
	                    object,
	                    attribute)) {

	                return false;
	            }
	        }

	        for (EReference reference :
	                object.eClass()
	                      .getEAllReferences()) {

	            if (!checkFeature(
	                    object,
	                    reference)) {

	                return false;
	            }
	        }

	        return true;
	    }
	    catch (RuntimeException e) {

	        System.err.println(
	            "Structural validation failed for "
	            + object.eClass().getName()
	            + ": "
	            + e.getClass().getName()
	            + ": "
	            + e.getMessage());

	        return false;
	    }
	}
	
	private static boolean checkFeature(
	        EObject object,
	        EStructuralFeature feature) {

	    int lowerBound =
	        feature.getLowerBound();

	    /*
	     * Optional feature.
	     */
	    if (lowerBound <= 0) {
	        return true;
	    }

	    /*
	     * Do not force proxy resolution.
	     */
	    Object value =
	        object.eGet(
	            feature,
	            false);

	    if (feature.isMany()) {

	        if (!(value instanceof Collection<?>)) {
	            return false;
	        }

	        Collection<?> values =
	            (Collection<?>) value;

	        return values.size()
	            >= lowerBound;
	    }

	    /*
	     * For required single-valued features,
	     * eIsSet is generally a better structural test.
	     */
	    if (!object.eIsSet(feature)) {
	        return false;
	    }

	    return value != null;
	}
	/**
	 * Checks whether the model is a valid program
	 * It uses the model validation extension
	 * @param metamodel
	 * @param model
	 * @return
	 * @throws ModelNotFoundException
	 */
	protected boolean validate(String metamodel, String seed, String model, Class<?> cls, IProject project) throws ModelNotFoundException {
		boolean isValid = true;
		String extensionName = getPreference("Mutants valid programs extension", "");
		if (extensionName.equals("")) {
			return true;
		}
		if (Platform.getExtensionRegistry() != null) {
			IConfigurationElement[] extensions = Platform
					.getExtensionRegistry().getConfigurationElementsFor(
							"wodel.semantic.validation.MutSemanticValidation");

			try {
				IConfigurationElement appropriateExtension = null;
				for (IConfigurationElement extension : extensions) {
					Class<?> extensionClass = Platform.getBundle(extension.getDeclaringExtension().getContributor().getName()).loadClass(extension.getAttribute("class"));
					Object validation =  extensionClass.getDeclaredConstructor().newInstance();
					Method getURI = extensionClass.getDeclaredMethod("getURI");
					List<EPackage> packages = ModelManager.loadMetaModel(metamodel, cls);
					String uri = (String) getURI.invoke(validation);
					Method getName = extensionClass.getDeclaredMethod("getName");
					String name = (String) getName.invoke(validation);
					if (uri.equals(packages.get(0).getNsURI())) {
						appropriateExtension = extension;
						break;
					}
				}
				if (appropriateExtension != null) {
					Class<?> extensionClass = Platform.getBundle(appropriateExtension.getDeclaringExtension().getContributor().getName()).loadClass(appropriateExtension.getAttribute("class"));
					Object validation =  extensionClass.getDeclaredConstructor().newInstance();
					Method getName = extensionClass.getDeclaredMethod("getName");
					Method validate = extensionClass.getDeclaredMethod("isValid", new Class[]{String.class, String.class, String.class, Class.class, IProject.class});
					isValid = (boolean) validate.invoke(validation, metamodel, seed, model, cls, project);
				}
			} catch (InstantiationException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			} catch (IllegalAccessException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			} catch (ClassNotFoundException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			} catch (InvalidRegistryObjectException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			} catch (NoSuchMethodException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			} catch (SecurityException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			} catch (IllegalArgumentException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			} catch (InvocationTargetException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			} catch (MetaModelNotFoundException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
		}
		return isValid;
	}
	
	private static String getPreference(
	        String key,
	        String defaultValue) {

	    try {
	        if (Platform.getPreferencesService() != null) {
	            return Platform.getPreferencesService()
	                    .getString(
	                        "wodel.dsls.Wodel",
	                        key,
	                        defaultValue,
	                        null);
	        }
	    }
	    catch (Throwable ignored) {
	        // Plain java -jar / non-OSGi execution.
	    }

	    return defaultValue;
	}
	
	private static boolean getBooleanPreference(
	        String key,
	        boolean defaultValue) {

	    try {
	        if (Platform.getPreferencesService() != null) {
	            return Platform.getPreferencesService()
	                    .getBoolean(
	                        "wodel.dsls.Wodel",
	                        key,
	                        defaultValue,
	                        null);
	        }
	    }
	    catch (Throwable ignored) {
	        // Plain java -jar / non-OSGi execution.
	    }

	    return defaultValue;
	}
	
	private static boolean hasEclipseExtensionRegistry() {
	    try {
	        return Platform.getExtensionRegistry() != null;
	    }
	    catch (Throwable ignored) {
	        return false;
	    }
	}
	
	private boolean validationHeadless(String projectName,
	        String metamodel,
	        String uri,
	        Class<?> cls)
	        throws ModelNotFoundException {

	    try {

	        List<EPackage> packages =
	            ModelManager.loadMetaModelNoException(projectName, metamodel);
	        
	        if (packages == null ||
	            packages.isEmpty()) {

	            System.err.println(
	                "Cannot validate model: "
	                + "metamodel contains no EPackages: "
	                + metamodel);

	            return false;
	        }

	        Resource model =
	            ModelManager.loadModelNoException(
	                packages,
	                uri);

	        if (model == null) {

	            System.err.println(
	                "Cannot validate model: "
	                + uri);

	            return false;
	        }

	        if (!model.getErrors().isEmpty()) {

	            for (Resource.Diagnostic error :
	                    model.getErrors()) {

	                System.err.println(
	                    "EMF model error: "
	                    + error.getMessage());
	            }

	            return false;
	        }

	        /*
	         * Reuse the structural validation already
	         * present in MutatorUtils.
	         *
	         * check(...) verifies mandatory EAttributes
	         * and EReferences.
	         */
	        for (EObject root :
	                model.getContents()) {

	            if (check(root) != 0) {
	                return false;
	            }
	        }

	        return true;
	    }
	    catch (Throwable e) {

	        System.err.println(
	            "Headless EMF validation failed for "
	            + "mm: " + metamodel + " and m: " + uri);

	        System.err.println(
	            "  Exception: "
	            + e.getClass().getName());

	        System.err.println(
	            "  Message: "
	            + e.getMessage());

	        e.printStackTrace(
	            System.err);

	        return false;
	    }
	}
	
	protected boolean validationStandalone(
	        Resource resource) {

	    if (resource == null) {
	        return false;
	    }

	    if (resource.getContents().isEmpty()) {
	        return false;
	    }

	    /*
	     * Loading/parsing errors already indicate
	     * that this cannot be a valid candidate.
	     */
	    if (!resource.getErrors().isEmpty()) {

	        for (Resource.Diagnostic error :
	                resource.getErrors()) {

	            System.err.println(
	                "[Wodel standalone validation] "
	                + error.getMessage());
	        }

	        return false;
	    }

	    return true;
	}

	/**
	 * Checks whether the model is valid
	 * It uses the model validation extension
	 * @param metamodel
	 * @param model
	 * @return
	 * @throws ModelNotFoundException
	 */
	protected boolean validation(String projectName,
	        String metamodel,
	        String uri,
	        Class<?> cls)
	        throws ModelNotFoundException {

	    String extensionName =
		        Platform
		            .getPreferencesService()
		            .getString(
		                "wodel.dsls.Wodel",
		                "Mutants validation extension",
		                "EMF model validation",
		                null);

		    /*
		     * Explicitly disabled validation.
		     */
		    if (extensionName == null
		            || extensionName.isBlank()) {

		        return true;
		    }

		    /*
		     * HEADLESS MODE
		     *
		     * No Eclipse extension registry exists in a
		     * plain JVM/JUnit execution.
		     *
		     * Absence of the optional validation extension
		     * must NOT mean that every model is invalid.
		     *
		     * For M1, accept the model here.
		     *
		     * We can replace this later with a pure-EMF
		     * Diagnostician-based validator.
		     */
		    if (Platform.getExtensionRegistry() == null) {

		        System.out.println(
		            "[Wodel] Headless validation: "
		            + "no Eclipse extension registry; "
		            + "accepting model "
		            + uri);

		        return true;
		    }

		    boolean isValid =
		        false;

		    IConfigurationElement[] extensions =
		        Platform
		            .getExtensionRegistry()
		            .getConfigurationElementsFor(
		                "wodel.syntactic.validation."
		                + "MutSyntacticValidation");

		    try {

		        for (IConfigurationElement extension :
		                extensions) {

		            Class<?> extensionClass =
		                Platform
		                    .getBundle(
		                        extension
		                            .getDeclaringExtension()
		                            .getContributor()
		                            .getName())
		                    .loadClass(
		                        extension.getAttribute(
		                            "class"));

		            Object validation =
		                extensionClass
		                    .getDeclaredConstructor()
		                    .newInstance();

		                Method validate =
		                    extensionClass.getDeclaredMethod(
		                        "isValid",
		                        new Class<?>[] {
		                            String.class,
		                            String.class,
		                            Class.class
		                        });

		                isValid = (boolean)
		                    validate.invoke(
		                        validation,
		                        metamodel,
		                        uri,
		                        cls);

		            break;
		        }
		    }
		    catch (InstantiationException
		            | IllegalAccessException
		            | ClassNotFoundException
		            | InvalidRegistryObjectException
		            | SecurityException
		            | IllegalArgumentException
		            | NoSuchMethodException
		            | InvocationTargetException e) {

		        e.printStackTrace();
		    }

		    return isValid;
	}

	/**
	 * Checks whether the model is different to the given set
	 * It uses the model comparison extension
	 * @param metamodel
	 * @param model
	 * @param hashset_mutants
	 * @return
	 * @throws ModelNotFoundException
	 */
	protected boolean different(String metamodel, String model,
			Set<String> hashset_mutants, IProject project, Class<?> cls) throws ModelNotFoundException {
		boolean isRepeated = false;
		boolean discardDuplicate = getBooleanPreference("Discard syntactic duplicate mutants", true);
		if (discardDuplicate == true) {
			String extensionName = getPreference("Duplicate mutants detection extension", "EMF model comparison");
			if (Platform.getExtensionRegistry() != null) {
				IConfigurationElement[] extensions = Platform
						.getExtensionRegistry().getConfigurationElementsFor(
								"wodel.syntactic.comparison.MutSyntacticComparison");

				try {
					IConfigurationElement appropriateExtension = null;
					for (IConfigurationElement extension : extensions) {
						Class<?> extensionClass = Platform.getBundle(extension.getDeclaringExtension().getContributor().getName()).loadClass(extension.getAttribute("class"));
						Object comparison =  extensionClass.getDeclaredConstructor().newInstance();
						Method getURI = extensionClass.getDeclaredMethod("getURI");
						List<EPackage> packages = ModelManager.loadMetaModel(metamodel, cls);
						String uri = (String) getURI.invoke(comparison);
						Method getName = extensionClass.getDeclaredMethod("getName");
						String name = (String) getName.invoke(comparison);
						if (name.equals(extensionName) && uri.equals("")) {
							appropriateExtension = extension;
							break;
						}
						if (name.equals(extensionName) && uri.equals(packages.get(0).getNsURI())) {
							appropriateExtension = extension;
							break;
						}
						if (uri.equals("")) {
							appropriateExtension = extension;
						}
					}
					if (appropriateExtension != null) {
						Class<?> extensionClass = Platform.getBundle(appropriateExtension.getDeclaringExtension().getContributor().getName()).loadClass(appropriateExtension.getAttribute("class"));
						Object comparison =  extensionClass.getDeclaredConstructor().newInstance();
						Method getName = extensionClass.getDeclaredMethod("getName");
						if (getName.invoke(comparison).equals(extensionName)) {
							Method doCompare = extensionClass.getDeclaredMethod("doCompare", String.class, String.class, String.class, IProject.class, Class.class);
							for (String mutFilename : hashset_mutants) {
								String model2 = mutFilename.replace("\\", "/");
								isRepeated = (boolean) doCompare.invoke(comparison, metamodel, model, model2, project, cls);
								if (isRepeated == true) {
									break;
								}
							}
						}
					}
				} catch (InstantiationException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				} catch (IllegalAccessException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				} catch (ClassNotFoundException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				} catch (InvalidRegistryObjectException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				} catch (NoSuchMethodException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				} catch (SecurityException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				} catch (IllegalArgumentException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				} catch (InvocationTargetException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				} catch (MetaModelNotFoundException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
			}
		}
		return isRepeated;
	}
	
	/**
	 * Checks whether the model is different to the given set
	 * It uses the model comparison extension
	 * @param metamodel
	 * @param model
	 * @param hashset_mutants
	 * @return
	 * @throws ModelNotFoundException
	 */
	protected boolean equivalent(List<String> metamodels, String model,
			String seed, IProject project, Class<?> cls) throws ModelNotFoundException {
		boolean isRepeated = false;
		boolean discardEquivalent = Platform.getPreferencesService().getBoolean("wodel.dsls.Wodel", "Discard semantic equivalent mutants", false, null);
		if (discardEquivalent == true) {
			String extensionName = Platform.getPreferencesService().getString("wodel.dsls.Wodel", "Semantic equivalent mutants detection extension", "", null);
			if (Platform.getExtensionRegistry() != null) {
				IConfigurationElement[] extensions = Platform
						.getExtensionRegistry().getConfigurationElementsFor(
								"wodel.semantic.comparison.MutSemanticComparison");

				try {
					IConfigurationElement appropriateExtension = null;
					for (IConfigurationElement extension : extensions) {
						Class<?> extensionClass = Platform.getBundle(extension.getDeclaringExtension().getContributor().getName()).loadClass(extension.getAttribute("class"));
						Object equivalence =  extensionClass.getDeclaredConstructor().newInstance();
						Method getURI = extensionClass.getDeclaredMethod("getURI");
						List<EPackage> packages = ModelManager.loadMetaModels(metamodels, cls);
						String uri = (String) getURI.invoke(equivalence);
						Method getName = extensionClass.getDeclaredMethod("getName");
						String name = (String) getName.invoke(equivalence);
						if (name.equals(extensionName) && uri.equals("")) {
							appropriateExtension = extension;
							break;
						}
						if (name.equals(extensionName) && uri.equals(packages.get(0).getNsURI())) {
							appropriateExtension = extension;
							break;
						}
						if (uri.equals("")) {
							appropriateExtension = extension;
						}
					}
					if (appropriateExtension != null) {
						Class<?> extensionClass = Platform.getBundle(appropriateExtension.getDeclaringExtension().getContributor().getName()).loadClass(appropriateExtension.getAttribute("class"));
						Object equivalence =  extensionClass.getDeclaredConstructor().newInstance();
						Method getName = extensionClass.getDeclaredMethod("getName");
						if (getName.invoke(equivalence).equals(extensionName)) {
							boolean[] processed = new boolean[1];
							processed[0] = false;
							Method doCompare = extensionClass.getDeclaredMethod("doCompare", new Class[]{List.class, String.class, String.class, IProject.class, boolean[].class, Class.class});
							isRepeated = (boolean) doCompare.invoke(equivalence, metamodels, model, seed, project, processed, cls);
						}
					}
				} catch (InstantiationException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				} catch (IllegalAccessException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				} catch (ClassNotFoundException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				} catch (InvalidRegistryObjectException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				} catch (NoSuchMethodException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				} catch (SecurityException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				} catch (IllegalArgumentException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				} catch (InvocationTargetException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				} catch (MetaModelNotFoundException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
			}
		}
		return isRepeated;
	}
	
	private static volatile boolean oclInitialized = false;

	private static final Object OCL_INITIALIZATION_LOCK =
	        new Object();

	public static void initializeOCL() {

	    if (oclInitialized) {
	        return;
	    }

	    synchronized (OCL_INITIALIZATION_LOCK) {

	        if (oclInitialized) {
	            return;
	        }

	        EssentialOCLStandaloneSetup.doSetup();

	        oclInitialized = true;
	    }
	}
	
	
	private static void debugEssentialOCL(Resource model) {

		ResourceSet rs = model.getResourceSet();

		org.osgi.framework.Bundle bundle = Platform.getBundle("org.eclipse.ocl.xtext.essentialocl");

		System.err.println(">>> EssentialOCL bundle = " + bundle);

		if (bundle != null) {
			System.err.println(">>> EssentialOCL bundle state = " + bundle.getState());
		}

		URI probe = URI.createURI("probe.essentialocl");

		Resource.Factory.Registry local = rs.getResourceFactoryRegistry();

		Resource.Factory.Registry global = Resource.Factory.Registry.INSTANCE;

		System.err.println(">>> local essentialocl entry = " + local.getExtensionToFactoryMap().get("essentialocl"));

		System.err.println(">>> global essentialocl entry = " + global.getExtensionToFactoryMap().get("essentialocl"));

		Resource.Factory factory = null;

		try {
			factory = local.getFactory(probe);
		} catch (Throwable t) {
			System.err.println(">>> ERROR resolving essentialocl factory");
			t.printStackTrace();
		}

		System.err.println(">>> resolved essentialocl factory = " + factory);

		if (factory != null) {
			System.err.println(">>> factory class = " + factory.getClass().getName());

			System.err.println(">>> factory loader = " + factory.getClass().getClassLoader());

			try {
				Resource test = factory.createResource(probe);

				System.err.println(">>> created resource = " + test);

				if (test != null) {
					System.err.println(">>> resource class = " + test.getClass().getName());

					System.err.println(">>> resource loader = " + test.getClass().getClassLoader());
				}
			} catch (Throwable t) {
				System.err.println(">>> ERROR creating essentialocl resource");
				t.printStackTrace();
			}
		}

		System.err.println(">>> Pivot OCL loader = " + OCL.class.getClassLoader());
	}
	
	private static void ensureEssentialOCLResourceFactory(ResourceSet resourceSet) {

		Map<String, Object> localMap = resourceSet.getResourceFactoryRegistry().getExtensionToFactoryMap();

		Map<String, Object> globalMap = Resource.Factory.Registry.INSTANCE.getExtensionToFactoryMap();

		Object essentialOCLDescriptor = globalMap.get("essentialocl");

		if (essentialOCLDescriptor != null) {
			localMap.put("essentialocl", essentialOCLDescriptor);
		}
	}
	
	/**
	 * Checks whether the model matches the OCL rules
	 * @param model
	 * @param rules
	 * @return
	 */
	protected boolean matchesOCL(Resource model, Map<String, List<String>> rules) {
	    boolean matches = true;
	    /*
	     * Important:
	     *
	     * Use the Pivot evaluator because the metamodel annotations
	     * inspected below use:
	     *
	     * http://www.eclipse.org/emf/2002/Ecore/OCL/Pivot
	     *
	     * Also bind OCL to the model ResourceSet so that metamodel
	     * and model resolution use the same EMF environment.
	     */
	    //debugEssentialOCL(model);
	    ResourceSet resourceSet = model.getResourceSet();
	    ensureEssentialOCLResourceFactory(resourceSet);
	    OCL ocl = OCL.newInstance(resourceSet);

	    try {

	        // for each object in the model
	    	for (EObject eObject : ModelManager.getAllObjects(model)) {

	    	    Set<EClass> metaclasses = new LinkedHashSet<EClass>();

	    	    EClass concreteClass = eObject.eClass();

	    	    metaclasses.add(concreteClass);
	    	    metaclasses.addAll(concreteClass.getEAllSuperTypes()
	    	    );

	    	    for (EClass cl : metaclasses) {
	    	        for (EAnnotation annotation : cl.getEAnnotations()) {

	    	            if (!PivotConstants.OCL_DELEGATE_URI_PIVOT.equals(annotation.getSource())) {
	    	                continue;
	    	            }

	    	            for (Map.Entry<String, String> detail : annotation.getDetails()) {

	    	                String key = detail.getKey();

	    	                if (key.endsWith("$message")) {
	    	                    continue;
	    	                }

	    	                String invariant = detail.getValue();

	    	                try {
	    	                    System.err.println(">>> Parsing " + cl.getName() + "::" + key);

	    	                    ExpressionInOCL expression = ocl.createInvariant(cl, invariant);

	    	                    boolean valid = ocl.check(eObject, expression);

	    	                    if (!valid) {
	    	                        return false;
	    	                    }
	    	                }
	    	                catch (ParserException e) {
	    	                    System.err.println(">>> ERROR parsing " + cl.getName() + "::" + key);
	    	                    System.err.println(">>> " + invariant);
	    	                    System.err.println(">>> Parser message: " + e.getMessage());
	    	                    e.printStackTrace();
	    	                    return false;
	    	                }
	    	            }
	    	        }
	    	    }
	    	}
	    }
	    finally {
	        /*
	         * Do not share this OCL instance between block
	         * workers. It belongs only to this matchesOCL()
	         * invocation.
	         */
	        ocl.dispose();
	    }

	    return matches;
	}

	/**
	 * Checks whether the model matches the OCL rules
	 * @param model
	 * @param rules
	 * @return
	 */
/*
	protected boolean matchesOCL(Resource model,
			Map<String, List<String>> rules) {
		boolean matches = true;
		// for each object in the model
		// for (EObject eObject : model.getContents()) {
		for (EObject eObject : ModelManager.getAllObjects(model)) {

			// get metaclasses of object (metaclass and ancestors)
			Set<EClass> metaclasses = new LinkedHashSet<EClass>();
			EClass metaclass = eObject.eClass();
			metaclasses.add(metaclass);
			metaclasses.addAll(metaclass.getEAllSuperTypes());

			// for each ocl invariant in the metaclasses...
			for (EClass cl : metaclasses) {
				for (EAnnotation an : cl.getEAnnotations()) {
					if (an.getSource().equals(
							OCLConstants.OCL_DELEGATE_URI + "/Pivot")) {
						if (an.getDetails().keySet() != null) {
							for (String key : an.getDetails().keySet()) {

								// ...evaluate invariant in the object
								Object context = eObject;
								String invariant = an.getDetails().get(key);
								OCL ocl = OCL.newInstanceAbstract(org.eclipse.ocl.ecore.EcoreEnvironmentFactory.INSTANCE);
								OCLHelper helper = ocl.createOCLHelper();
								helper.setInstanceContext(context);
								try {
									OCLExpression exp = helper.createQuery(invariant);
									Query<?, ?, ?> query = OCL.newInstanceAbstract(org.eclipse.ocl.ecore.EcoreEnvironmentFactory.INSTANCE).createQuery(exp);
									Object eval = query.evaluate(context);

									// check if the constraint failed
									if (eval instanceof Boolean && ((Boolean) eval).booleanValue() == false) {
										System.out.println(">>> ERROR: constraint "	+ key + " does not hold");
										matches = false;
									}
								} catch (ParserException e) {
									e.printStackTrace();
								}
								ocl.dispose();
							}
						}
					}
					if (rules.get(cl.getName()) != null) {
						for (String invariant : rules.get(cl.getName())) {
							// ...evaluate invariant in the object
							Object context = eObject;
							OCL ocl = OCL.newInstanceAbstract(org.eclipse.ocl.ecore.EcoreEnvironmentFactory.INSTANCE);
							OCLHelper helper = ocl.createOCLHelper();
							helper.setInstanceContext(context);
							try {
								OCLExpression exp = helper.createQuery(invariant);
								Query<?, ?, ?> query = OCL.newInstanceAbstract(org.eclipse.ocl.ecore.EcoreEnvironmentFactory.INSTANCE).createQuery(exp);
								Object eval = query.evaluate(context);

								// check if the constraint failed
								if (eval instanceof Boolean	&& ((Boolean) eval).booleanValue() == false) {
									System.out.println(">>> ERROR: constraint "	+ invariant + " does not hold");
									matches = false;
								}
							} catch (ParserException e) {
								e.printStackTrace();
							}
							ocl.dispose();
						}
					}
				}
			}
		}
		return matches;
	}
*/
	
	/**
	 * Gets Wodel variable names and its corresponding mutation
	 * @param objects
	 * @return
	 */
	protected static Map<String, Object> getMutatorNames(List<Object> objects) {
		Map<String, Object> mutators = new LinkedHashMap<String, Object>();
		if (objects.size() > 0) {
			if (objects.get(0) instanceof EObject) {
				for (Object obj : objects) {
					String name = ((EObject) obj).eClass().getName();
					for (String mutatorTypeName : mutatorTypeNames) {
						if (name.equals(mutatorTypeName)) {
							Mutator mut = (Mutator) obj;
							if (mut.getName() != null) {
								mutators.put(mut.getName(), obj);
							}
							break;
						}
					}
					if (((EObject) obj).eContainer() != null) {
						if (((EObject) obj).eContainer().eClass().getName()
								.equals("MutatorEnvironment")) {
							if (name.equals("CompositeMutator")) {
								Mutator mut = (Mutator) obj;
								if (mut.getName() != null) {
									mutators.put(mut.getName(), obj);
								}
							}
						}
					}
				}
			}
			if (objects.get(0) instanceof Mutator) {
				int counter = 0;
				for (Object obj : objects) {
					Mutator mut = (Mutator) obj;
					String name = mut.eClass().getName();
					for (String mutatorTypeName : mutatorTypeNames) {
						if (name.equals(mutatorTypeName)) {
							if (mut.getName() != null) {
								mutators.put(mut.getName(), mut);
							}
							break;
						}
					}
					if (mut.eContainer() != null) {
						if (mut.eContainer().eClass().getName()
								.equals("MutatorEnvironment")) {
							if (name.equals("CompositeMutator")) {
								if (mut.getName() != null) {
									mutators.put(mut.getName(), mut);
								}
							}
						}
					}
				}

			}
		}
		return mutators;
	}

	/**
	 * Gets Wodel variable name for the given mutation
	 * @param mut
	 * @return
	 */
	public static String getMutatorName(Mutator mut) {
		String name = mut.eClass().getName();
		for (String mutatorTypeName : mutatorTypeNames) {
			if (name.equals(mutatorTypeName)) {
				if (mut.getName() != null) {
					return mut.getName();
				}
				break;
			}
		}
		if (mut.eContainer() != null) {
			if (mut.eContainer().eClass().getName()
					.equals("MutatorEnvironment")) {
				if (name.equals("CompositeMutator")) {
					if (mut.getName() != null) {
						return mut.getName();
					}
				}
			}
		}
		return null;
	}
	
	public static List<String> getMutators(File[] files) {
		List<String> mutators = new ArrayList<String>();
		int i = 0;
		while (files != null && i < files.length) {
			File file = files[i];
			if (file.isFile() == true) {
				if (file.getName().endsWith(".mutator")) {
					String mutator = file.getName().replaceAll(".mutator", "");
					if (!mutators.contains(mutator)) {
						mutators.add(mutator);
					}
				}
			}
			else if (file.isDirectory() == true) {
				List<String> nextMutators = new ArrayList<String>();
				nextMutators.addAll(getMutators(file.listFiles()));
				for (String nextMutator : nextMutators) {
					if (!mutators.contains(nextMutator)) {
						mutators.add(nextMutator);
					}
				}
			}
			i++;
		}
		return mutators;
	}
	
	/**
	 * Creates a map with all the mutations in the Wodel program
	 * This method assigns a unique name for each mutation
	 * @param objects
	 * @return
	 */
	protected static Map<String, EObject> getMutators(List<EObject> objects) {
		Map<String, EObject> mutators = new LinkedHashMap<String, EObject>();
		int counter = 0;
		for (EObject obj : objects) {
			String name = obj.eClass().getName();
			for (String mutatorTypeName : mutatorTypeNames) {
				if (name.equals(mutatorTypeName)) {
					counter++;
					mutators.put("m" + counter, obj);
					break;
				}
			}
			if (obj.eContainer() != null) {
				if (obj.eContainer().eClass().getName()
						.equals("MutatorEnvironment")) {
					if (name.equals("CompositeMutator")) {
						counter++;
						mutators.put("m" + counter, obj);
					}
				}
			}
		}
		
		return mutators;
	}
	
	/**
	 * Creates a map with all the mutations in the Wodel program
	 * This method assigns a unique name for each mutation
	 * @param objects
	 * @return
	 */
	protected static Map<String, EObject> getMutatorsByBlock(List<EObject> objects, String blockName) {
		Map<String, EObject> mutators = new LinkedHashMap<String, EObject>();
		try {
			int counter = 0;
			for (EObject obj : objects) {
				if (obj.eClass().getName().equals("Block")) {
					EObject block = obj;
					if (ModelManager.getStringAttribute("name", block).equals(blockName)) {
						List<EObject> muts = ModelManager.getReferences("commands", block);
						for (EObject mut : muts) {
							String name = mut.eClass().getName();
							for (String mutatorTypeName : mutatorTypeNames) {
								if (name.equals(mutatorTypeName)) {
									counter++;
									mutators.put("m" + counter, mut);
									break;
								}
							}
							if (name.equals("CompositeMutator")) {
								counter++;
								mutators.put("m" + counter, mut);
							}
						}
					}
				}
			}
		} catch (ReferenceNonExistingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		return mutators;
	}
	
	/**
	 * Gets the mutator list
	 * @param objects
	 * @return
	 */
	public static List<EObject> getMutatorList(List<EObject> objects) {
		List<EObject> mutators = new ArrayList<EObject>();
		int counter = 0;
		for (EObject obj : objects) {
			String name = obj.eClass().getName();
			for (String mutatorTypeName : mutatorTypeNames) {
				if (name.equals(mutatorTypeName)) {
					counter++;
					mutators.add(obj);
					break;
				}
			}
			if (obj.eContainer() != null) {
				if (obj.eContainer().eClass().getName()
						.equals("MutatorEnvironment")) {
					if (name.equals("CompositeMutator")) {
						counter++;
						mutators.add(obj);
					}
				}
			}
		}

		return mutators;
	}

	/**
	 * Generates the path folder structure for the mutants
	 * @param fromName
	 * @param mutFile
	 * @param folderName
	 * @param hashmapModelFilenames
	 * @param hashmapModelFolders
	 * @param hashmapSeedModelFilenames
	 * @param modelsURI
	 * @param modelFile
	 */
	public static void generateModelPaths(String fromName, File mutFile, String folderName,
		Map<String, String> hashmapModelFilenames,
		Map<String, String> hashmapModelFolders,
		Map<String, String> hashmapSeedModelFilenames,
		String modelsURI, File modelFile) {
		if ((mutFile.getName().equals("registry") || mutFile.getName().endsWith("vs")) != true) {
			File[] blockFolders = mutFile.listFiles();
			for (int i = 0; i < blockFolders.length; i++) {
				File[] blockMutFiles = blockFolders[i].listFiles();
				for (int j = 0; j < blockMutFiles.length; j++) {
					if (blockMutFiles[j].isFile() == true) {
						String pathfile = blockMutFiles[j].getPath();
						if (pathfile.endsWith(".model") == true) {
							hashmapModelFilenames.put(pathfile,	modelsURI + modelFile.getName().
									substring(0, modelFile.getName().length() - ".model".length()));
							hashmapModelFolders.put(pathfile, fromName + "/" + folderName + "/"	+ blockFolders[i].getName()	+ 
									"/" + blockMutFiles[j].getName().substring(0,	blockMutFiles[j].getName().length()	- ".model".length()));
							hashmapSeedModelFilenames.put(pathfile,
									modelFile.getPath());
						}
					} else {
						generateModelPaths(fromName, blockMutFiles[j], 
							folderName + "/" + blockFolders[i].getName()
								+ "/" + blockMutFiles[j].getName(),
								hashmapModelFilenames, hashmapModelFolders,
								hashmapSeedModelFilenames, modelsURI, modelFile);
					}
				}
			}
		}
	}

	/**
	 * Generates the path structure for the mutants
	 * @param block
	 * @param packages
	 * @param hashmap_postproc
	 * @throws ModelNotFoundException
	 */
	public static void generatePostprocessingPaths(File block,
			List<EPackage> packages,
			Map<Resource, String> hashmap_postproc)
			throws ModelNotFoundException {
		if (block.getName().equals("registry") != true) {
			File[] folderBlock = block.listFiles();
			for (int i = 0; i < folderBlock.length; i++) {
				if (folderBlock[i].isFile() == true) {
					String pathfileblock = folderBlock[i].getPath();
					if (pathfileblock.endsWith(".model") == true) {
						Resource modelfileblock = ModelManager.loadModel(
								packages, pathfileblock);
						hashmap_postproc.put(modelfileblock, pathfileblock);
					}
				} else {
					generatePostprocessingPaths(folderBlock[i], packages,
							hashmap_postproc);
				}
			}
		}
	}
	
	/**
	 * Generates the path structure for the mutants
	 * @param block
	 * @param packages
	 * @throws ModelNotFoundException
	 * @throws InvocationTargetException 
	 * @throws IllegalArgumentException 
	 * @throws IllegalAccessException 
	 */
	public static void generatePostprocessingPaths(File block,
			List<EPackage> packages, Method doProcess, Object postprocessing, String metamodelpath, List<String> metamodels)
			throws ModelNotFoundException, IllegalAccessException, IllegalArgumentException, InvocationTargetException {
		if (block.getName().equals("registry") != true) {
			File[] folderBlock = block.listFiles();
			for (int i = 0; i < folderBlock.length; i++) {
				if (folderBlock[i].isFile() == true) {
					String pathfileblock = folderBlock[i].getPath();
					if (pathfileblock.endsWith(".model") == true) {
						Resource modelfileblock = ModelManager.loadModel(
								packages, pathfileblock);
						File f = new File(pathfileblock);
						if(!f.isDirectory()) {
							if (doProcess != null) {
								doProcess.invoke(postprocessing, metamodelpath, metamodels, modelfileblock, pathfileblock);
							}
						}
					}
				} else {
					generatePostprocessingPaths(folderBlock[i], packages, doProcess, postprocessing, metamodelpath, metamodels);
				}
			}
		}
	}

	/**
	 * Generates the path structure for the mutants
	 * @param block
	 * @param packages
	 * @param hashmap_postproc
	 * @throws ModelNotFoundException
	 */
	public static void generateLiveMutantPaths(File block,
			List<EPackage> packages,
			Map<Resource, String> hashmap_postproc, Set<String> liveMutantPaths)
			throws ModelNotFoundException {
		if (block.getName().equals("registry") != true) {
			File[] folderBlock = block.listFiles();
			for (int i = 0; i < folderBlock.length; i++) {
				if (folderBlock[i].isFile() == true) {
					String pathfileblock = folderBlock[i].getPath();
					if (pathfileblock.endsWith(".model") == true && !pathfileblock.contains("_")) {
						String mutantName = pathfileblock.substring(pathfileblock.lastIndexOf("\\"));
						mutantName = mutantName.substring(1, mutantName.indexOf(".model"));
						String mutatorName = folderBlock[i].getName();
						String mutantPath = mutatorName + "/" + mutantName;
						for (String liveMutantPath : liveMutantPaths) {
							if (liveMutantPath.contains(mutantPath)) {
								Resource modelfileblock = ModelManager.loadModel(
										packages, pathfileblock);
								hashmap_postproc.put(modelfileblock, pathfileblock);
								break;
							}
						}
					}
				} else {
					generateLiveMutantPaths(folderBlock[i], packages,
							hashmap_postproc, liveMutantPaths);
				}
			}
		}
	}

	/**
	 * Generates the path structure for the mutants
	 * @param block
	 * @param packages
	 * @param hashmap_postproc
	 * @throws ModelNotFoundException
	 * @throws InvocationTargetException 
	 * @throws IllegalArgumentException 
	 * @throws IllegalAccessException 
	 */
	public static String generateLiveMutantPaths(File block,
			List<EPackage> packages, Set<String> liveMutantPaths, Method doCompare, Object equivalence, List<String> metamodels, String targetfile, IProject sourceProject, String outputPath)
			throws ModelNotFoundException, IllegalAccessException, IllegalArgumentException, InvocationTargetException {
		String equivalentPaths = "";
		if (block.getName().equals("registry") != true) {
			File[] folderBlock = block.listFiles();
			for (int i = 0; i < folderBlock.length; i++) {
				if (folderBlock[i].isFile() == true) {
					String pathfileblock = folderBlock[i].getPath();
					if (pathfileblock.endsWith(".model") == true && !pathfileblock.contains("_")) {
						String mutantName = pathfileblock.substring(pathfileblock.lastIndexOf("\\"));
						mutantName = mutantName.substring(1, mutantName.indexOf(".model"));
						String mutatorName = folderBlock[i].getName();
						String mutantPath = mutatorName + "/" + mutantName;
						for (String liveMutantPath : liveMutantPaths) {
							if (liveMutantPath.contains(mutantPath)) {
								Resource modelfileblock = ModelManager.loadModel(
										packages, pathfileblock);
								File f = new File(pathfileblock);
								if(!f.isDirectory() && !f.getName().contains("_")) {
									boolean[] processed = new boolean[1];
									processed[0] = false;
									boolean result = (boolean) doCompare.invoke(equivalence, metamodels, targetfile, pathfileblock, processed, sourceProject);
									if (result == true) {
										String equivalentPath = pathfileblock.replaceAll("\\\\", "/");
										equivalentPath = equivalentPath.substring(equivalentPath.indexOf(outputPath) + outputPath.length(), equivalentPath.length()).replace(".model", "") + "/src/";
										equivalentPaths += equivalentPath + "|";
									}
								}
								break;
							}
						}
					}
				} else {
					equivalentPaths = generateLiveMutantPaths(folderBlock[i], packages,	liveMutantPaths, doCompare, equivalence, metamodels, targetfile, sourceProject, outputPath);
				}
			}
		}
		return equivalentPaths;
	}
	
	/**
	 * Generates the registry paths
	 * @param block
	 * @param packages
	 * @param hashmap_postproc
	 * @param hashmap_mutpostproc
	 * @param file
	 * @param blockModelFolder
	 * @throws ModelNotFoundException
	 */
	public static void generateRegistryPaths(File block,
			List<EPackage> packages, File file,
			String blockModelFolder, IRegistryPostprocessor postprocessor) throws ModelNotFoundException {
		File[] folderBlock = block.listFiles();
		for (int i = 0; i < folderBlock.length; i++) {
			if (folderBlock[i].isDirectory() == true) {
				if (folderBlock[i].getName().equals("registry") == true) {
					File[] regfiles = folderBlock[i].listFiles();
					for (int j = 0; j < regfiles.length; j++) {
						String pathfileblock = regfiles[j].getPath();
						if (pathfileblock.endsWith(".model") == true && (new File(blockModelFolder + ".model")).exists()) {
							Resource blockmodelfile = ModelManager.loadModel(packages, blockModelFolder + ".model");
							Resource mutant = ModelManager.loadModel(packages,	block.getPath()	+ "/" + regfiles[j].getName().replace("Registry", ""));
							postprocessor.doProcess(blockmodelfile, mutant, pathfileblock);
						}
					}
				} else {
					generateRegistryPaths(folderBlock[i], packages,	file, blockModelFolder + "/" + folderBlock[i].getName(), postprocessor);
				}
			}
		}
	}
	
	/**
	 * Generates the registry paths
	 * @param block
	 * @param packages
	 * @param file
	 * @param blockModelFolder
	 * @throws ModelNotFoundException
	 */
	public static void generateRegistryPaths(File block,
			List<EPackage> packages,
			Map<String, Resource> hashmap_postproc,
			Map<String, Resource> hashmap_mutpostproc, File file,
			String blockModelFolder) throws ModelNotFoundException {
		File[] folderBlock = block.listFiles();
		for (int i = 0; i < folderBlock.length; i++) {
			if (folderBlock[i].isDirectory() == true) {
				if (folderBlock[i].getName().equals("registry") == true) {
					File[] regfiles = folderBlock[i].listFiles();
					for (int j = 0; j < regfiles.length; j++) {
						String pathfileblock = regfiles[j].getPath();
						if (pathfileblock.endsWith(".model") == true && (new File(blockModelFolder + ".model")).exists()) {
							Resource blockmodelfile = ModelManager.loadModel(packages, blockModelFolder + ".model");
							hashmap_postproc.put(pathfileblock, blockmodelfile);
							File check = new File(block.getPath()	+ "/" + regfiles[j].getName().replace("Registry", ""));
							if (check.exists()) {
								Resource mutant = ModelManager.loadModel(packages,	block.getPath()	+ "/" + regfiles[j].getName().replace("Registry", ""));
								hashmap_mutpostproc.put(pathfileblock, mutant);
							}
						}
					}
				} else {
					generateRegistryPaths(folderBlock[i], packages,
							hashmap_postproc, hashmap_mutpostproc, file,
							blockModelFolder + "/" + folderBlock[i].getName());
				}
			}
		}
	}

	/**
	 * Gets the registry models
	 * @param folder
	 * @param packages
	 * @param registryModels
	 * @throws ModelNotFoundException
	 */
	public static void getRegistryModels(File folder, List<EPackage> packages, Map<String, Resource> registryModels) throws ModelNotFoundException {
		File[] files = folder.listFiles();
		for (int i = 0; i < files.length; i++) {
			if (files[i].isDirectory() == true) {
				if (files[i].getName().equals("registry") == true) {
					File[] regfiles = files[i].listFiles();
					for (int j = 0; j < regfiles.length; j++) {
						String pathfile = regfiles[j].getPath();
						if (pathfile.endsWith(".model") == true) {
							Resource registrymodel = ModelManager.loadModel(packages, pathfile);
							registryModels.put(pathfile, registrymodel);
						}
					}
				} else {
					if (!files[i].getName().endsWith("vs")) {
						getRegistryModels(files[i], packages, registryModels);
					}
				}
			}
		}
	}

	/**
	 * Gets the seed path from the registry filename
	 * @param registryFilename
	 * @return
	 */
	public static String getSeedFromRegistry(String registryFilename) {
		int start = registryFilename.indexOf("out" + File.separator) + ("out" + File.separator).length();
		int end = start + registryFilename.substring(start, registryFilename.length()).indexOf(File.separator); 
		return ModelManager.getMetaModelPath() + "/" + registryFilename.substring(start, end) + ".model";
	}
	
	/**
	 * Gets the mutant paths from the registry filename
	 * @param registryFilename
	 * @return
	 */
	public static List<String> getMutantsFromRegistry(String registryFilename) {
		int end = registryFilename.indexOf("registry" + File.separator) + ("registry" + File.separator).length();
		String path = registryFilename.substring(0, registryFilename.indexOf("registry" + File.separator));
		File folder = new File(path);
		List<String> mutantFilenames = new ArrayList<String>();
		for (File file : folder.listFiles()) {
			if (file.isFile() && file.getName().endsWith(".model")) {
				mutantFilenames.add(file.getPath().replace(File.separator, "/"));
			}
		}
		return mutantFilenames;
	}
	
	/**
	 * Creates the mutant version registry
	 * @param packages
	 * @param seeds
	 * @param model
	 * @param versionPath
	 * @param mut
	 */
	/*
	public void createMutantVersionRegistry(List<EPackage> packages, List<Resource> seeds, Resource model, String versionPath, AppMutation mut) {
		File outputFolder = new File(versionPath.substring(0, versionPath.lastIndexOf("/")) + "/registry");
		if (outputFolder.exists() != true) {
			outputFolder.mkdir();
		}
		if (mut instanceof ObjectCreated) {
			List<EObject> emuts = ((ObjectCreated) mut).getObject();
			if (emuts.size() > 0) {
				EObject emutated = emuts.get(0);
				if (ModelManager.getObject(model, emutated) != null) {
					emuts.set(0, ModelManager.getObject(model, emutated));
				}
			}
		}
		if (mut instanceof ObjectCloned) {
			List<EObject> emuts = ((ObjectCloned) mut).getObject();
			if (emuts.size() > 0) {
				EObject emutated = emuts.get(0);
				if (ModelManager.getObject(model, emutated) != null) {
					emuts.set(0, ModelManager.getObject(model, emutated));
				}
			}
		}
		if (mut instanceof ObjectRemoved) {
			List<EObject> emuts = ((ObjectRemoved) mut).getObject();
			if (emuts.size() > 0) {
				EObject emutated = emuts.get(0);
				boolean found = false;
				for (Resource seed : seeds) {
					if (ModelManager.getObject(seed, emutated) != null) {
						found = true;
						emuts.set(0, ModelManager.getObject(seed, emutated));
						break;
					}
				}
				if (found == false) {
					if (ModelManager.getObject(model, emutated) != null) {
						emuts.set(0, ModelManager.getObject(model, emutated));
					}
				}
				
			}
		}
		if (mut instanceof ObjectRetyped) {
			List<EObject> emuts = ((ObjectRetyped) mut).getRemovedObject();
			if (emuts.size() > 0) {
				EObject emutated = emuts.get(0);
				boolean found = false;
				for (Resource seed : seeds) {
					if (ModelManager.getObject(seed, emutated) != null) {
						found = true;
						emuts.set(0, ModelManager.getObject(seed, emutated));
						break;
					}
				}
				if (found == false) {
					if (ModelManager.getObject(model, emutated) != null) {
						emuts.set(0, ModelManager.getObject(model, emutated));
					}
				}
				
			}
		}
		if (mut instanceof InformationChanged) {
			EObject emutated = ((InformationChanged) mut).getObject();
			if (ModelManager.getObject(model, emutated) == null) {
				EObject object = ModelManager.getObject(model, emutated);
				if (object != null) {
					((InformationChanged) mut).setObject(object);
				}
			}
		}
		String registryFilename = versionPath.substring(0, versionPath.lastIndexOf("/")) + "/registry/" + versionPath.substring(versionPath.lastIndexOf("/") + 1, versionPath.length()).replace(".model", "Registry.model");
		Mutations muts = AppliedMutationsFactory.eINSTANCE.createMutations();
		muts.getMuts().add(EcoreUtil.copy(mut));
		ModelManager.createModel(muts, registryFilename);
	}
	*/
	
	private static void rebindFirstObject(
	        List<EObject> objects,
	        Resource resource) {

	    if (objects == null
	            || objects.isEmpty()
	            || resource == null) {

	        return;
	    }

	    EObject original =
	        objects.get(0);

	    EObject rebound =
	        ModelManager.getObject(
	            resource,
	            original);

	    if (rebound != null) {

	        objects.set(
	            0,
	            rebound);
	    }
	}


	private static void rebindFirstObject(
	        List<EObject> objects,
	        List<Resource> previousVersions,
	        Resource activeVersion) {

	    if (objects == null
	            || objects.isEmpty()) {

	        return;
	    }

	    EObject original =
	        objects.get(0);


	    if (previousVersions != null) {

	        for (Resource previous :
	                previousVersions) {

	            if (previous == null) {
	                continue;
	            }

	            EObject rebound =
	                ModelManager.getObject(
	                    previous,
	                    original);

	            if (rebound != null) {

	                objects.set(
	                    0,
	                    rebound);

	                return;
	            }
	        }
	    }


	    rebindFirstObject(
	        objects,
	        activeVersion);
	}
	public void createMutantVersionRegistry(
	        List<EPackage> packages,
	        List<Resource> previousVersions,
	        Resource activeVersion,
	        String versionPath,
	        AppMutation mutation) {

	    Objects.requireNonNull(
	        activeVersion,
	        "activeVersion");

	    Objects.requireNonNull(
	        mutation,
	        "mutation");


	    File outputFolder =
	        new File(
	            versionPath.substring(
	                0,
	                versionPath.lastIndexOf('/'))
	            + "/registry");

	    if (!outputFolder.exists()
	            && !outputFolder.mkdirs()
	            && !outputFolder.isDirectory()) {

	        throw new IllegalStateException(
	            "Cannot create registry directory "
	            + outputFolder);
	    }


	    if (mutation instanceof ObjectCreated created) {

	        rebindFirstObject(
	            created.getObject(),
	            activeVersion);
	    }


	    if (mutation instanceof ObjectCloned cloned) {

	        rebindFirstObject(
	            cloned.getObject(),
	            activeVersion);
	    }


	    if (mutation instanceof ObjectRemoved removed) {

	        rebindFirstObject(
	            removed.getObject(),
	            previousVersions,
	            activeVersion);
	    }


	    if (mutation instanceof ObjectRetyped retyped) {

	        rebindFirstObject(
	            retyped.getRemovedObject(),
	            previousVersions,
	            activeVersion);
	    }


	    if (mutation instanceof InformationChanged changed) {

	        EObject original =
	            changed.getObject();

	        if (original != null) {

	            EObject rebound =
	                ModelManager.getObject(
	                    activeVersion,
	                    original);

	            if (rebound == null
	                    && previousVersions != null) {

	                for (Resource previous :
	                        previousVersions) {

	                    rebound =
	                        ModelManager.getObject(
	                            previous,
	                            original);

	                    if (rebound != null) {
	                        break;
	                    }
	                }
	            }

	            if (rebound != null) {

	                changed.setObject(
	                    rebound);
	            }
	        }
	    }


	    String registryFilename =
	        versionPath.substring(
	            0,
	            versionPath.lastIndexOf('/'))
	        + "/registry/"
	        + versionPath.substring(
	            versionPath.lastIndexOf('/') + 1)
	            .replace(
	                ".model",
	                "Registry.model");


	    Mutations singleMutationRegistry =
	        AppliedMutationsFactory
	            .eINSTANCE
	            .createMutations();

	    singleMutationRegistry
	        .getMuts()
	        .add(
	            EcoreUtil.copy(
	                mutation));

	    ModelManager.createModel(
	        singleMutationRegistry,
	        registryFilename);
	}
	
	
	/**
	 * Gets the class mutators
	 * @param packages
	 * @return
	 */
	public static List<EClass> getClassMutators(List<EPackage> packages) {
		List<EClass> mutators = new ArrayList<EClass>();
		List<EObject> objects = ModelManager.getAllObjects(packages);
		for (EObject obj : objects) {
			if (obj instanceof EClass) {
				EClass eClass = (EClass) obj;
				String name = eClass.getName();
				for (String mutatorTypeName : mutatorOfClassTypeNames) {
					if (name.equals(mutatorTypeName)) {
						mutators.add(eClass);
						break;
					}
				}
			}
		}
		return mutators;
	}
	
	/**
	 * Gets the creation mutators
	 * @param packages
	 * @return
	 */
	public static List<EClass> getCreationClassMutators(List<EPackage> packages) {
		List<EClass> mutators = new ArrayList<EClass>();
		List<EObject> objects = ModelManager.getAllObjects(packages);
		for (EObject obj : objects) {
			if (obj instanceof EClass) {
				EClass eClass = (EClass) obj;
				String name = eClass.getName();
				for (String mutatorTypeName : creationMutatorTypeNames) {
					if (name.equals(mutatorTypeName)) {
						mutators.add(eClass);
						break;
					}
				}
			}
		}
		return mutators;
	}
	
	/**
	 * Gets the modification mutators
	 * @param packages
	 * @return
	 */
	public static List<EClass> getModificationClassMutators(List<EPackage> packages) {
		List<EClass> mutators = new ArrayList<EClass>();
		List<EObject> objects = ModelManager.getAllObjects(packages);
		for (EObject obj : objects) {
			if (obj instanceof EClass) {
				EClass eClass = (EClass) obj;
				String name = eClass.getName();
				for (String mutatorTypeName : modificationMutatorTypeNames) {
					if (name.equals(mutatorTypeName)) {
						mutators.add(eClass);
						break;
					}
				}
			}
		}
		return mutators;
	}

	/**
	 * Gets the reference modification mutators
	 * @param packages
	 * @return
	 */
	public static List<EClass> getModificationReferenceClassMutators(List<EPackage> packages) {
		List<EClass> mutators = new ArrayList<EClass>();
		List<EObject> objects = ModelManager.getAllObjects(packages);
		for (EObject obj : objects) {
			if (obj instanceof EClass) {
				EClass eClass = (EClass) obj;
				String name = eClass.getName();
				for (String mutatorTypeName : referenceModificationMutatorTypeNames) {
					if (name.equals(mutatorTypeName)) {
						mutators.add(eClass);
						break;
					}
				}
			}
		}
		return mutators;
	}

	/**
	 * Gets the deletion mutators
	 * @param packages
	 * @return
	 */
	public static List<EClass> getDeletionClassMutators(List<EPackage> packages) {
		List<EClass> mutators = new ArrayList<EClass>();
		List<EObject> objects = ModelManager.getAllObjects(packages);
		for (EObject obj : objects) {
			if (obj instanceof EClass) {
				EClass eClass = (EClass) obj;
				String name = eClass.getName();
				for (String mutatorTypeName : deletionMutatorTypeNames) {
					if (name.equals(mutatorTypeName)) {
						mutators.add(eClass);
						break;
					}
				}
			}
		}
		return mutators;
	}

	/**
	 * Gets the mutator strategies
	 * @param packages
	 * @return
	 */
	public static List<EClass> getMutatorStrategies(List<EPackage> packages, String className) {
		List<EClass> strategies = new ArrayList<EClass>();
		List<EObject> objects = ModelManager.getAllObjects(packages);
		for (String mutatorTypeName : mutatorWithStrategyTypeNames) {
			if (className.equals(mutatorTypeName)) {
				for (EObject obj : objects) {
					if (obj instanceof EClass) {
						EClass eClass = (EClass) obj;
						String name = eClass.getName();
						if (name.equals("RandomTypeSelection") ||
								name.equals("CompleteTypeSelection")) {
							strategies.add(eClass);
						}
					}
				}
				break;
			}
		}
		return strategies;
	}
	
	/**
	 * Gets the blocks in the Wodel program
	 * @param model
	 * @return
	 */
	public static List<EObject> getBlocks(Resource model) {
		return ModelManager.getObjectsOfType("Block", model);
	}

	/**
	 * Gets the blocks in the Wodel program
	 * @param model
	 * @return
	 */
	public static List<EObject> getBlocks(List<Resource> models) {
		List<EObject> blocks = new ArrayList<EObject>();
		for (Resource model : models) {
			blocks.addAll(getBlocks(model));
		}
		return blocks;
	}

	/**
	 * Gets the block with the given name
	 * @param model
	 * @param blockName
	 * @return
	 */
	public static EObject getBlock(Resource model, String blockName) {
		EObject block = null;
		List<EObject> blocks = getBlocks(model);
		for (EObject obj : blocks) {
			String name = ModelManager.getStringAttribute("name", obj);
			if (name.equals(blockName)) {
				block = obj;
				break;
			}
		}
		return block;
	}

	/**
	 * Gets the mutator container type
	 * @param model
	 * @param name
	 * @return
	 */
	public static EClass getMutatorContainerType(Resource model, String name) {
		EClass eClass = null;
		List<EObject> objects = ModelManager.getAllObjects(model);
		Map<String, EObject> mutators = getMutators(objects);
		for (String mutatorClassName : mutators.keySet()) {
			EObject mutator = mutators.get(mutatorClassName);
			if (mutator instanceof CreateObjectMutator) {
				CreateObjectMutator mut = (CreateObjectMutator) mutator;
				if (mut.getName() != null) {
					if (mut.getName().equals(name)) {
						//eClass = MutatorUtils.getType(mut);
						ObSelectionStrategy container = mut.getContainer();
						if (container != null) {
							if (container instanceof SpecificObjectSelection) {
								SpecificObjectSelection selection = (SpecificObjectSelection) container;
								eClass = MutatorUtils.getMutatorType(model, selection.getObjSel().getName());
							}
							else {
								eClass = container.getType();
							}
							break;
						}
					}
				}
			}
			if (mutator instanceof CloneObjectMutator) {
				CloneObjectMutator mut = (CloneObjectMutator) mutator;
				if (mut.getName() != null) {
					if (mut.getName().equals(name)) {
						//eClass = MutatorUtils.getStrategyType(mut.getObject());
						ObSelectionStrategy container = mut.getContainer();
						if (container != null) {
							if (container instanceof SpecificObjectSelection) {
								SpecificObjectSelection selection = (SpecificObjectSelection) container;
								eClass = MutatorUtils.getMutatorType(model, selection.getObjSel().getName());
							}
							else {
								eClass = container.getType();
							}
							break;
						}
					}
				}
			}
			if (mutator instanceof RetypeObjectMutator) {
				RetypeObjectMutator mut = (RetypeObjectMutator) mutator;
				if (mut.getName() != null) {
					if (mut.getName().equals(name)) {
//						eClass = MutatorUtils.getStrategyType(mut.getObject());
						ObSelectionStrategy container = mut.getContainer();
						if (container != null) {
							if (container instanceof SpecificObjectSelection) {
								SpecificObjectSelection selection = (SpecificObjectSelection) container;
								eClass = MutatorUtils.getMutatorType(model, selection.getObjSel().getName());
							}
							else {
								eClass = container.getType();
							}
							break;
						}
					}
				}
			}
			if (mutator instanceof mutatorenvironment.SelectObjectMutator) {
				mutatorenvironment.SelectObjectMutator mut = (mutatorenvironment.SelectObjectMutator) mutator;
				if (mut.getName() != null) {
					if (mut.getName().equals(name)) {
						ObSelectionStrategy container = mut.getContainer();
						if (container != null) {
							if (container instanceof SpecificObjectSelection) {
								SpecificObjectSelection selection = (SpecificObjectSelection) container;
								eClass = MutatorUtils.getMutatorType(model, selection.getObjSel().getName());
							}
							else {
								eClass = container.getType();
							}
							break;
						}
					}
				}
			}
		}
		return eClass;
	}

	/**
	 * Gets the mutator container type
	 * @param model
	 * @param name
	 * @return
	 */
	public static EClass getMutatorObjectType(Resource model, String name) {
		EClass eClass = null;
		List<EObject> objects = ModelManager.getAllObjects(model);
		Map<String, EObject> mutators = getMutators(objects);
		for (String mutatorClassName : mutators.keySet()) {
			EObject mutator = mutators.get(mutatorClassName);
			if (mutator instanceof CloneObjectMutator) {
				CloneObjectMutator mut = (CloneObjectMutator) mutator;
				if (mut.getName() != null) {
					if (mut.getName().equals(name)) {
						eClass = MutatorUtils.getStrategyType(mut.getObject());
						break;
					}
				}
			}
			if (mutator instanceof RetypeObjectMutator) {
				RetypeObjectMutator mut = (RetypeObjectMutator) mutator;
				if (mut.getName() != null) {
					if (mut.getName().equals(name)) {
						eClass = MutatorUtils.getStrategyType(mut.getObject());
						break;
					}
				}
			}
			if (mutator instanceof mutatorenvironment.SelectObjectMutator) {
				mutatorenvironment.SelectObjectMutator mut = (mutatorenvironment.SelectObjectMutator) mutator;
				if (mut.getName() != null) {
					if (mut.getName().equals(name)) {
						eClass = MutatorUtils.getStrategyType(mut.getObject());
						break;
					}
				}
			}
		}
		return eClass;
	}

	/**
	 * Gets the mutator type
	 * @param model
	 * @param name
	 * @return
	 */
	public static EClass getMutatorType(Resource model, String name) {
		EClass eClass = null;
		List<EObject> objects = ModelManager.getAllObjects(model);
		List<Object> objs = new ArrayList<Object>();
		objs.addAll(objects);
		Map<String, Object> mutators = getMutatorNames(objs);
		for (String mutatorClassName : mutators.keySet()) {
			Object obj = mutators.get(mutatorClassName);
			if (obj instanceof EObject) {
				EObject mutator = (EObject) obj;
				if (mutator instanceof CreateObjectMutator) {
					CreateObjectMutator mut = (CreateObjectMutator) mutator;
					if (mut.getName().equals(name)) {
						eClass = mut.getType();
						break;
					}
				}
				if (mutator instanceof CloneObjectMutator) {
					CloneObjectMutator mut = (CloneObjectMutator) mutator;
					if (mut.getName().equals(name)) {
						eClass = mut.getType();
						break;
					}
				}
				if (mutator instanceof RetypeObjectMutator) {
					RetypeObjectMutator mut = (RetypeObjectMutator) mutator;
					if (mut.getName().equals(name)) {
						eClass = mut.getType();
						break;
					}
				}
				if (mutator instanceof mutatorenvironment.SelectObjectMutator) {
					mutatorenvironment.SelectObjectMutator mut = (mutatorenvironment.SelectObjectMutator) mutator;
					if (mut.getName().equals(name)) {
						if (mut.getType() != null) {
							eClass = mut.getType();
						}
						else {
							if (mut.getObject() != null) {
								mutatorenvironment.ObSelectionStrategy object = mut.getObject();
								if (object instanceof mutatorenvironment.SpecificObjectSelection) {
									mutatorenvironment.SpecificObjectSelection selection = (mutatorenvironment.SpecificObjectSelection) object;
									if (selection.getRefType() == null) {
										eClass = getMutatorType(model, selection.getObjSel().getName());
									}
									else {
										eClass = (EClass) selection.getRefType().getEType();
									}
								}
								if (object instanceof mutatorenvironment.RandomTypeSelection) {
									mutatorenvironment.RandomTypeSelection selection = (mutatorenvironment.RandomTypeSelection) object;
									eClass = selection.getType();
									
								}
								if (object instanceof mutatorenvironment.CompleteTypeSelection) {
									mutatorenvironment.CompleteTypeSelection selection = (mutatorenvironment.CompleteTypeSelection) object;
									eClass = selection.getType();
									
								}
								if (object instanceof mutatorenvironment.OtherTypeSelection) {
									mutatorenvironment.OtherTypeSelection selection = (mutatorenvironment.OtherTypeSelection) object;
									eClass = selection.getType();
									
								}
							}
							else {
								if (mut.getContainer() != null) {
									mutatorenvironment.ObSelectionStrategy container = mut.getContainer();
									if (container instanceof mutatorenvironment.SpecificObjectSelection) {
										mutatorenvironment.SpecificObjectSelection selection = (mutatorenvironment.SpecificObjectSelection) container;
										if (selection.getRefType() == null) {
											eClass = getMutatorType(model, selection.getObjSel().getName());
										}
										else {
											eClass = (EClass) selection.getRefType().getEType();
										}
									}
									if (container instanceof mutatorenvironment.RandomTypeSelection) {
										mutatorenvironment.RandomTypeSelection selection = (mutatorenvironment.RandomTypeSelection) container;
										eClass = selection.getType();
										
									}
									if (container instanceof mutatorenvironment.CompleteTypeSelection) {
										mutatorenvironment.CompleteTypeSelection selection = (mutatorenvironment.CompleteTypeSelection) container;
										eClass = selection.getType();
										
									}
									if (container instanceof mutatorenvironment.OtherTypeSelection) {
										mutatorenvironment.OtherTypeSelection selection = (mutatorenvironment.OtherTypeSelection) container;
										eClass = selection.getType();
										
									}
								}
							}
						}
						break;
					}
				}
				if (mutator instanceof mutatorenvironment.SelectSampleMutator) {
					mutatorenvironment.SelectSampleMutator mut = (mutatorenvironment.SelectSampleMutator) mutator;
					if (mut.getName().equals(name)) {
						if (mut.getType() != null) {
							eClass = mut.getType();
						}
						else {
							if (mut.getObject() != null) {
								mutatorenvironment.ObSelectionStrategy object = mut.getObject();
								if (object instanceof mutatorenvironment.SpecificObjectSelection) {
									mutatorenvironment.SpecificObjectSelection selection = (mutatorenvironment.SpecificObjectSelection) object;
									if (selection.getRefType() == null) {
										eClass = getMutatorType(model, selection.getObjSel().getName());
									}
									else {
										eClass = (EClass) selection.getRefType().getEType();
									}
								}
								if (object instanceof mutatorenvironment.RandomTypeSelection) {
									mutatorenvironment.RandomTypeSelection selection = (mutatorenvironment.RandomTypeSelection) object;
									eClass = selection.getType();
									
								}
								if (object instanceof mutatorenvironment.CompleteTypeSelection) {
									mutatorenvironment.CompleteTypeSelection selection = (mutatorenvironment.CompleteTypeSelection) object;
									eClass = selection.getType();
									
								}
								if (object instanceof mutatorenvironment.OtherTypeSelection) {
									mutatorenvironment.OtherTypeSelection selection = (mutatorenvironment.OtherTypeSelection) object;
									eClass = selection.getType();
									
								}
							}
						}
						break;
					}
				}
			}
		}
		return eClass;
	}

	/**
	 * Gets the mutator type
	 * @param mutator
	 * @return
	 */
	public static EClass getMutatorType(Mutator mutator) {
		EClass eClass = null;
		if (mutator instanceof CreateObjectMutator) {
			CreateObjectMutator mut = (CreateObjectMutator) mutator;
			eClass = mut.getType();
		}
		if (mutator instanceof CloneObjectMutator) {
			CloneObjectMutator mut = (CloneObjectMutator) mutator;
			eClass = mut.getType();
		}
		if (mutator instanceof RetypeObjectMutator) {
			RetypeObjectMutator mut = (RetypeObjectMutator) mutator;
			eClass = mut.getType();
		}
		if (mutator instanceof mutatorenvironment.SelectObjectMutator) {
			mutatorenvironment.SelectObjectMutator mut = (mutatorenvironment.SelectObjectMutator) mutator;
			if (mut.getType() != null) {
				eClass = mut.getType();
			}
			else {
				if (mut.getObject() != null) {
					mutatorenvironment.ObSelectionStrategy object = mut.getObject();
					if (object instanceof mutatorenvironment.SpecificObjectSelection) {
						mutatorenvironment.SpecificObjectSelection selection = (mutatorenvironment.SpecificObjectSelection) object;
						if (selection.getRefType() == null) {
							eClass = getMutatorType((Mutator) selection.getObjSel());
						}
						else {
							eClass = (EClass) selection.getRefType().getEType();
						}
					}
					if (object instanceof mutatorenvironment.RandomTypeSelection) {
						mutatorenvironment.RandomTypeSelection selection = (mutatorenvironment.RandomTypeSelection) object;
						eClass = selection.getType();
					}
					if (object instanceof mutatorenvironment.CompleteTypeSelection) {
						mutatorenvironment.CompleteTypeSelection selection = (mutatorenvironment.CompleteTypeSelection) object;
						eClass = selection.getType();
					}
					if (object instanceof mutatorenvironment.OtherTypeSelection) {
						mutatorenvironment.OtherTypeSelection selection = (mutatorenvironment.OtherTypeSelection) object;
						eClass = selection.getType();
					}
				}
				else {
					if (mut.getContainer() != null) {
						mutatorenvironment.ObSelectionStrategy container = mut.getContainer();
						if (container instanceof mutatorenvironment.SpecificObjectSelection) {
							mutatorenvironment.SpecificObjectSelection selection = (mutatorenvironment.SpecificObjectSelection) container;
							if (selection.getRefType() == null) {
								eClass = getMutatorType((Mutator) selection.getObjSel());
							}
							else {
								eClass = (EClass) selection.getRefType().getEType();
							}
						}
						if (container instanceof mutatorenvironment.RandomTypeSelection) {
							mutatorenvironment.RandomTypeSelection selection = (mutatorenvironment.RandomTypeSelection) container;
							eClass = selection.getType();
						}
						if (container instanceof mutatorenvironment.CompleteTypeSelection) {
							mutatorenvironment.CompleteTypeSelection selection = (mutatorenvironment.CompleteTypeSelection) container;
							eClass = selection.getType();
						}
						if (container instanceof mutatorenvironment.OtherTypeSelection) {
							mutatorenvironment.OtherTypeSelection selection = (mutatorenvironment.OtherTypeSelection) container;
							eClass = selection.getType();
						}
					}
				}
			}
		}
		if (mutator instanceof mutatorenvironment.SelectSampleMutator) {
			mutatorenvironment.SelectSampleMutator mut = (mutatorenvironment.SelectSampleMutator) mutator;
			if (mut.getType() != null) {
				eClass = mut.getType();
			}
			else {
				if (mut.getObject() != null) {
					mutatorenvironment.ObSelectionStrategy object = mut.getObject();
					if (object instanceof mutatorenvironment.SpecificObjectSelection) {
						mutatorenvironment.SpecificObjectSelection selection = (mutatorenvironment.SpecificObjectSelection) object;
						if (selection.getRefType() == null) {
							eClass = getMutatorType((Mutator) selection.getObjSel());
						}
						else {
							eClass = (EClass) selection.getRefType().getEType();
						}
					}
					if (object instanceof mutatorenvironment.RandomTypeSelection) {
						mutatorenvironment.RandomTypeSelection selection = (mutatorenvironment.RandomTypeSelection) object;
						eClass = selection.getType();
					}
					if (object instanceof mutatorenvironment.CompleteTypeSelection) {
						mutatorenvironment.CompleteTypeSelection selection = (mutatorenvironment.CompleteTypeSelection) object;
						eClass = selection.getType();
					}
					if (object instanceof mutatorenvironment.OtherTypeSelection) {
						mutatorenvironment.OtherTypeSelection selection = (mutatorenvironment.OtherTypeSelection) object;
						eClass = selection.getType();
					}
				}
			}
		}
		return eClass;
	}
	
	/**
	 * Gets the mutator type
	 * @param mutator
	 * @return
	 */
	public static List<EClass> getMutatorTypes(Mutator mutator) {
		List<EClass> eClasses = new ArrayList<EClass>();
		if (mutator instanceof CreateObjectMutator) {
			CreateObjectMutator mut = (CreateObjectMutator) mutator;
			eClasses.addAll(mut.getTypes());
		}
		if (mutator instanceof CloneObjectMutator) {
			CloneObjectMutator mut = (CloneObjectMutator) mutator;
			eClasses.addAll(mut.getTypes());
		}
		if (mutator instanceof RetypeObjectMutator) {
			RetypeObjectMutator mut = (RetypeObjectMutator) mutator;
			eClasses.addAll(mut.getTypes());
		}
		if (mutator instanceof mutatorenvironment.SelectObjectMutator) {
			mutatorenvironment.SelectObjectMutator mut = (mutatorenvironment.SelectObjectMutator) mutator;
			if (mut.getType() != null) {
				eClasses.addAll(mut.getTypes());
			}
			else {
				if (mut.getObject() != null) {
					mutatorenvironment.ObSelectionStrategy object = mut.getObject();
					if (object instanceof mutatorenvironment.SpecificObjectSelection) {
						mutatorenvironment.SpecificObjectSelection selection = (mutatorenvironment.SpecificObjectSelection) object;
						if (selection.getRefType() == null) {
							eClasses = getMutatorTypes((Mutator) selection.getObjSel());
						}
						else {
							eClasses.add((EClass) selection.getRefType().getEType());
						}
					}
					if (object instanceof mutatorenvironment.RandomTypeSelection) {
						mutatorenvironment.RandomTypeSelection selection = (mutatorenvironment.RandomTypeSelection) object;
						eClasses.add(selection.getType());
						eClasses.addAll(selection.getTypes());
					}
					if (object instanceof mutatorenvironment.CompleteTypeSelection) {
						mutatorenvironment.CompleteTypeSelection selection = (mutatorenvironment.CompleteTypeSelection) object;
						eClasses.add(selection.getType());
						eClasses.addAll(selection.getTypes());
					}
					if (object instanceof mutatorenvironment.OtherTypeSelection) {
						mutatorenvironment.OtherTypeSelection selection = (mutatorenvironment.OtherTypeSelection) object;
						eClasses.add(selection.getType());
						eClasses.addAll(selection.getTypes());
					}
				}
				else {
					if (mut.getContainer() != null) {
						mutatorenvironment.ObSelectionStrategy container = mut.getContainer();
						if (container instanceof mutatorenvironment.SpecificObjectSelection) {
							mutatorenvironment.SpecificObjectSelection selection = (mutatorenvironment.SpecificObjectSelection) container;
							if (selection.getRefType() == null) {
								eClasses = getMutatorTypes((Mutator) selection.getObjSel());
							}
							else {
								eClasses.add((EClass) selection.getRefType().getEType());
							}
						}
						if (container instanceof mutatorenvironment.RandomTypeSelection) {
							mutatorenvironment.RandomTypeSelection selection = (mutatorenvironment.RandomTypeSelection) container;
							eClasses.add(selection.getType());
							eClasses.addAll(selection.getTypes());
						}
						if (container instanceof mutatorenvironment.CompleteTypeSelection) {
							mutatorenvironment.CompleteTypeSelection selection = (mutatorenvironment.CompleteTypeSelection) container;
							eClasses.add(selection.getType());
							eClasses.addAll(selection.getTypes());
						}
						if (container instanceof mutatorenvironment.OtherTypeSelection) {
							mutatorenvironment.OtherTypeSelection selection = (mutatorenvironment.OtherTypeSelection) container;
							eClasses.add(selection.getType());
							eClasses.addAll(selection.getTypes());
						}
					}
				}
			}
		}
		if (mutator instanceof mutatorenvironment.SelectSampleMutator) {
			mutatorenvironment.SelectSampleMutator mut = (mutatorenvironment.SelectSampleMutator) mutator;
			if (mut.getType() != null) {
				eClasses.addAll(mut.getTypes());
			}
			else {
				if (mut.getObject() != null) {
					mutatorenvironment.ObSelectionStrategy object = mut.getObject();
					if (object instanceof mutatorenvironment.SpecificObjectSelection) {
						mutatorenvironment.SpecificObjectSelection selection = (mutatorenvironment.SpecificObjectSelection) object;
						if (selection.getRefType() == null) {
							eClasses.addAll(getMutatorTypes((Mutator) selection.getObjSel()));
						}
						else {
							eClasses.add((EClass) selection.getRefType().getEType());
						}
					}
					if (object instanceof mutatorenvironment.RandomTypeSelection) {
						mutatorenvironment.RandomTypeSelection selection = (mutatorenvironment.RandomTypeSelection) object;
						eClasses.add(selection.getType());
						eClasses.addAll(selection.getTypes());
					}
					if (object instanceof mutatorenvironment.CompleteTypeSelection) {
						mutatorenvironment.CompleteTypeSelection selection = (mutatorenvironment.CompleteTypeSelection) object;
						eClasses.add(selection.getType());
						eClasses.addAll(selection.getTypes());
					}
					if (object instanceof mutatorenvironment.OtherTypeSelection) {
						mutatorenvironment.OtherTypeSelection selection = (mutatorenvironment.OtherTypeSelection) object;
						eClasses.add(selection.getType());
					}
				}
			}
		}
		return eClasses;
	}

	/**
	 * Gets the type name string
	 * @param e
	 * @return
	 */
	public static String getTypeName(MinValueType e) {
		String className = null;
		Mutator mut = null;
		EObject container = e.eContainer();
		while (container instanceof Mutator == false && container != null) {
			container = container.eContainer();
		}
		if (container != null) {
			mut = (Mutator) container;
			if (mut instanceof CreateObjectMutator) {
				className = mut.getType().getName();
			}
			if (mut instanceof mutatorenvironment.CloneObjectMutator) {
				mutatorenvironment.CloneObjectMutator mutCln = (mutatorenvironment.CloneObjectMutator) mut;
				if (mutCln.getObject() instanceof SpecificObjectSelection) {
					SpecificObjectSelection selection = (SpecificObjectSelection) mutCln.getObject();
					if (selection.getRefType() == null) {
						if (selection.getObjSel() instanceof CreateObjectMutator) {
							className = selection.getObjSel().getType().getName();
						}
						if (selection.getObjSel() instanceof mutatorenvironment.SelectObjectMutator) {
							className = ((ObSelectionStrategy) ((mutatorenvironment.SelectObjectMutator) selection.getObjSel()).getObject()).getType().getName();
						}
						if (selection.getObjSel() instanceof mutatorenvironment.SelectSampleMutator) {
							className = ((ObSelectionStrategy) ((mutatorenvironment.SelectSampleMutator) selection.getObjSel()).getObject()).getType().getName();
						}
						if (selection.getObjSel() instanceof CloneObjectMutator) {
							className = selection.getObjSel().getType().getName();
						}
						if (selection.getObjSel() instanceof RetypeObjectMutator) {
							className = selection.getObjSel().getType().getName();
						}
					}
					else {
						className = selection.getRefType().getEType().getName();
					}
				}
				if (mutCln.getObject() instanceof mutatorenvironment.RandomTypeSelection) {
					mutatorenvironment.RandomTypeSelection selection = (mutatorenvironment.RandomTypeSelection) mutCln.getObject();
       				className = selection.getType().getName();
       			}
       			if (mutCln.getObject() instanceof mutatorenvironment.CompleteTypeSelection) {
       				mutatorenvironment.CompleteTypeSelection selection = (mutatorenvironment.CompleteTypeSelection) mutCln.getObject();
       				className = selection.getType().getName();
       			}
			}
			if (mut instanceof mutatorenvironment.SelectObjectMutator) {
				mutatorenvironment.SelectObjectMutator mutSel = (mutatorenvironment.SelectObjectMutator) mut;
				if (mutSel.getObject() instanceof SpecificObjectSelection) {
					SpecificObjectSelection selection = (SpecificObjectSelection) mutSel.getObject();
					if (selection.getRefType() == null) {
						if (selection.getObjSel() instanceof CreateObjectMutator) {
							className = selection.getObjSel().getType().getName();
						}
						if (selection.getObjSel() instanceof mutatorenvironment.SelectObjectMutator) {
							className = ((ObSelectionStrategy) ((mutatorenvironment.SelectObjectMutator) selection.getObjSel()).getObject()).getType().getName();
						}
						if (selection.getObjSel() instanceof mutatorenvironment.SelectSampleMutator) {
							className = ((ObSelectionStrategy) ((mutatorenvironment.SelectSampleMutator) selection.getObjSel()).getObject()).getType().getName();
						}
						if (selection.getObjSel() instanceof CloneObjectMutator) {
							className = selection.getObjSel().getType().getName();
						}
						if (selection.getObjSel() instanceof RetypeObjectMutator) {
							className = selection.getObjSel().getType().getName();
						}
					}
					else {
						className = selection.getRefType().getEType().getName();
					}
				}
				if (mutSel.getObject() instanceof mutatorenvironment.RandomTypeSelection) {
					mutatorenvironment.RandomTypeSelection selection = (mutatorenvironment.RandomTypeSelection) mutSel.getObject();
       				className = selection.getType().getName();
       			}
       			if (mutSel.getObject() instanceof mutatorenvironment.CompleteTypeSelection) {
       				mutatorenvironment.CompleteTypeSelection selection = (mutatorenvironment.CompleteTypeSelection) mutSel.getObject();
       				className = selection.getType().getName();
       			}
			}
			if (mut instanceof mutatorenvironment.SelectSampleMutator) {
				mutatorenvironment.SelectSampleMutator mutSel = (mutatorenvironment.SelectSampleMutator) mut;
				if (mutSel.getObject() instanceof SpecificObjectSelection) {
					SpecificObjectSelection selection = (SpecificObjectSelection) mutSel.getObject();
					if (selection.getRefType() == null) {
						if (selection.getObjSel() instanceof CreateObjectMutator) {
							className = selection.getObjSel().getType().getName();
						}
						if (selection.getObjSel() instanceof mutatorenvironment.SelectObjectMutator) {
							className = ((ObSelectionStrategy) ((mutatorenvironment.SelectObjectMutator) selection.getObjSel()).getObject()).getType().getName();
						}
						if (selection.getObjSel() instanceof mutatorenvironment.SelectSampleMutator) {
							className = ((ObSelectionStrategy) ((mutatorenvironment.SelectSampleMutator) selection.getObjSel()).getObject()).getType().getName();
						}
						if (selection.getObjSel() instanceof CloneObjectMutator) {
							className = selection.getObjSel().getType().getName();
						}
						if (selection.getObjSel() instanceof RetypeObjectMutator) {
							className = selection.getObjSel().getType().getName();
						}
					}
					else {
						className = selection.getRefType().getEType().getName();
					}
				}
				if (mutSel.getObject() instanceof mutatorenvironment.RandomTypeSelection) {
					mutatorenvironment.RandomTypeSelection selection = (mutatorenvironment.RandomTypeSelection) mutSel.getObject();
       				className = selection.getType().getName();
       			}
       			if (mutSel.getObject() instanceof mutatorenvironment.CompleteTypeSelection) {
       				mutatorenvironment.CompleteTypeSelection selection = (mutatorenvironment.CompleteTypeSelection) mutSel.getObject();
       				className = selection.getType().getName();
       			}
			}
			if (mut instanceof mutatorenvironment.ModifyInformationMutator) {
				mutatorenvironment.ModifyInformationMutator mutMod = (mutatorenvironment.ModifyInformationMutator) mut;
				if (mutMod.getObject() instanceof SpecificObjectSelection) {
					SpecificObjectSelection selection = (SpecificObjectSelection) mutMod.getObject();
					if (selection.getRefType() == null) {
						if (selection.getObjSel() instanceof CreateObjectMutator) {
							className = selection.getObjSel().getType().getName();
						}
						if (selection.getObjSel() instanceof mutatorenvironment.SelectObjectMutator) {
							className = ((ObSelectionStrategy) ((mutatorenvironment.SelectObjectMutator) selection.getObjSel()).getObject()).getType().getName();
						}
						if (selection.getObjSel() instanceof mutatorenvironment.SelectSampleMutator) {
							className = ((ObSelectionStrategy) ((mutatorenvironment.SelectSampleMutator) selection.getObjSel()).getObject()).getType().getName();
						}
						if (selection.getObjSel() instanceof CloneObjectMutator) {
							className = selection.getObjSel().getType().getName();
						}
						if (selection.getObjSel() instanceof RetypeObjectMutator) {
							className = selection.getObjSel().getType().getName();
						}
					}
					else {
						className = selection.getRefType().getEType().getName();
					}
				}
				if (mutMod.getObject() instanceof mutatorenvironment.RandomTypeSelection) {
					mutatorenvironment.RandomTypeSelection selection = (mutatorenvironment.RandomTypeSelection) mutMod.getObject();
       				className = selection.getType().getName();
       			}
       			if (mutMod.getObject() instanceof mutatorenvironment.CompleteTypeSelection) {
       				mutatorenvironment.CompleteTypeSelection selection = (mutatorenvironment.CompleteTypeSelection) mutMod.getObject();
       				className = selection.getType().getName();
       			}
			}
		}
		return className;
	}
	
	/**
	 * Gets the type name as string
	 * @param e
	 * @return
	 */
	public static String getTypeName(MaxValueType e) {
		String className = null;
		Mutator mut = null;
		EObject container = e.eContainer();
		while (container instanceof Mutator == false && container != null) {
			container = container.eContainer();
		}
		if (container != null) {
			mut = (Mutator) container;
			if (mut instanceof CreateObjectMutator) {
				className = mut.getType().getName();
			}
			if (mut instanceof mutatorenvironment.CloneObjectMutator) {
				mutatorenvironment.CloneObjectMutator mutCln = (mutatorenvironment.CloneObjectMutator) mut;
				if (mutCln.getObject() instanceof SpecificObjectSelection) {
					SpecificObjectSelection selection = (SpecificObjectSelection) mutCln.getObject();
					if (selection.getRefType() == null) {
						if (selection.getObjSel() instanceof CreateObjectMutator) {
							className = selection.getObjSel().getType().getName();
						}
						if (selection.getObjSel() instanceof mutatorenvironment.SelectObjectMutator) {
							className = ((ObSelectionStrategy) ((mutatorenvironment.SelectObjectMutator) selection.getObjSel()).getObject()).getType().getName();
						}
						if (selection.getObjSel() instanceof mutatorenvironment.SelectSampleMutator) {
							className = ((ObSelectionStrategy) ((mutatorenvironment.SelectSampleMutator) selection.getObjSel()).getObject()).getType().getName();
						}
						if (selection.getObjSel() instanceof CloneObjectMutator) {
							className = selection.getObjSel().getType().getName();
						}
						if (selection.getObjSel() instanceof RetypeObjectMutator) {
							className = selection.getObjSel().getType().getName();
						}
					}
					else {
						className = selection.getRefType().getEType().getName();
					}
				}
				if (mutCln.getObject() instanceof mutatorenvironment.RandomTypeSelection) {
					mutatorenvironment.RandomTypeSelection selection = (mutatorenvironment.RandomTypeSelection) mutCln.getObject();
       				className = selection.getType().getName();
       			}
       			if (mutCln.getObject() instanceof mutatorenvironment.CompleteTypeSelection) {
       				mutatorenvironment.CompleteTypeSelection selection = (mutatorenvironment.CompleteTypeSelection) mutCln.getObject();
       				className = selection.getType().getName();
       			}
			}
			if (mut instanceof mutatorenvironment.SelectObjectMutator) {
				mutatorenvironment.SelectObjectMutator mutSel = (mutatorenvironment.SelectObjectMutator) mut;
				if (mutSel.getObject() instanceof SpecificObjectSelection) {
					SpecificObjectSelection selection = (SpecificObjectSelection) mutSel.getObject();
					if (selection.getRefType() == null) {
						if (selection.getObjSel() instanceof CreateObjectMutator) {
							className = selection.getObjSel().getType().getName();
						}
						if (selection.getObjSel() instanceof mutatorenvironment.SelectObjectMutator) {
							className = ((ObSelectionStrategy) ((mutatorenvironment.SelectObjectMutator) selection.getObjSel()).getObject()).getType().getName();
						}
						if (selection.getObjSel() instanceof mutatorenvironment.SelectSampleMutator) {
							className = ((ObSelectionStrategy) ((mutatorenvironment.SelectSampleMutator) selection.getObjSel()).getObject()).getType().getName();
						}
						if (selection.getObjSel() instanceof CloneObjectMutator) {
							className = selection.getObjSel().getType().getName();
						}
						if (selection.getObjSel() instanceof RetypeObjectMutator) {
							className = selection.getObjSel().getType().getName();
						}
					}
					else {
						className = selection.getRefType().getEType().getName();
					}
				}
				if (mutSel.getObject() instanceof mutatorenvironment.RandomTypeSelection) {
					mutatorenvironment.RandomTypeSelection selection = (mutatorenvironment.RandomTypeSelection) mutSel.getObject();
       				className = selection.getType().getName();
       			}
       			if (mutSel.getObject() instanceof mutatorenvironment.CompleteTypeSelection) {
       				mutatorenvironment.CompleteTypeSelection selection = (mutatorenvironment.CompleteTypeSelection) mutSel.getObject();
       				className = selection.getType().getName();
       			}
			}
			if (mut instanceof mutatorenvironment.SelectSampleMutator) {
				mutatorenvironment.SelectSampleMutator mutSel = (mutatorenvironment.SelectSampleMutator) mut;
				if (mutSel.getObject() instanceof SpecificObjectSelection) {
					SpecificObjectSelection selection = (SpecificObjectSelection) mutSel.getObject();
					if (selection.getRefType() == null) {
						if (selection.getObjSel() instanceof CreateObjectMutator) {
							className = selection.getObjSel().getType().getName();
						}
						if (selection.getObjSel() instanceof mutatorenvironment.SelectObjectMutator) {
							className = ((ObSelectionStrategy) ((mutatorenvironment.SelectObjectMutator) selection.getObjSel()).getObject()).getType().getName();
						}
						if (selection.getObjSel() instanceof mutatorenvironment.SelectSampleMutator) {
							className = ((ObSelectionStrategy) ((mutatorenvironment.SelectSampleMutator) selection.getObjSel()).getObject()).getType().getName();
						}
						if (selection.getObjSel() instanceof CloneObjectMutator) {
							className = selection.getObjSel().getType().getName();
						}
						if (selection.getObjSel() instanceof RetypeObjectMutator) {
							className = selection.getObjSel().getType().getName();
						}
					}
					else {
						className = selection.getRefType().getEType().getName();
					}
				}
				if (mutSel.getObject() instanceof mutatorenvironment.RandomTypeSelection) {
					mutatorenvironment.RandomTypeSelection selection = (mutatorenvironment.RandomTypeSelection) mutSel.getObject();
       				className = selection.getType().getName();
       			}
       			if (mutSel.getObject() instanceof mutatorenvironment.CompleteTypeSelection) {
       				mutatorenvironment.CompleteTypeSelection selection = (mutatorenvironment.CompleteTypeSelection) mutSel.getObject();
       				className = selection.getType().getName();
       			}
			}
			if (mut instanceof mutatorenvironment.ModifyInformationMutator) {
				mutatorenvironment.ModifyInformationMutator mutMod = (mutatorenvironment.ModifyInformationMutator) mut;
				if (mutMod.getObject() instanceof SpecificObjectSelection) {
					SpecificObjectSelection selection = (SpecificObjectSelection) mutMod.getObject();
					if (selection.getRefType() == null) {
						if (selection.getObjSel() instanceof CreateObjectMutator) {
							className = selection.getObjSel().getType().getName();
						}
						if (selection.getObjSel() instanceof mutatorenvironment.SelectObjectMutator) {
							className = ((ObSelectionStrategy) ((mutatorenvironment.SelectObjectMutator) selection.getObjSel()).getObject()).getType().getName();
						}
						if (selection.getObjSel() instanceof mutatorenvironment.SelectSampleMutator) {
							className = ((ObSelectionStrategy) ((mutatorenvironment.SelectSampleMutator) selection.getObjSel()).getObject()).getType().getName();
						}
						if (selection.getObjSel() instanceof CloneObjectMutator) {
							className = selection.getObjSel().getType().getName();
						}
						if (selection.getObjSel() instanceof RetypeObjectMutator) {
							className = selection.getObjSel().getType().getName();
						}
					}
					else {
						className = selection.getRefType().getEType().getName();
					}
				}
				if (mutMod.getObject() instanceof mutatorenvironment.RandomTypeSelection) {
					mutatorenvironment.RandomTypeSelection selection = (mutatorenvironment.RandomTypeSelection) mutMod.getObject();
       				className = selection.getType().getName();
       			}
       			if (mutMod.getObject() instanceof mutatorenvironment.CompleteTypeSelection) {
       				mutatorenvironment.CompleteTypeSelection selection = (mutatorenvironment.CompleteTypeSelection) mutMod.getObject();
       				className = selection.getType().getName();
       			}
			}
		}
		return className;
	}

	/**
	 * Gets the type name string
	 * @param e
	 * @return
	 */
	public static String getMinTypeName(EObject e) {
		String className = null;
		EObject mut = null;
		EObject container = e.eContainer();
		try {
			while (container.eClass().getName().equals("Mutator") == false && container != null) {
				container = container.eContainer();
			}
			if (container != null) {
				mut = container;
				if (mut.eClass().getName().equals("CreateObjectMutator")) {
					EObject type = ModelManager.getReference("type", mut);
					className = ModelManager.getStringAttribute("name", type);
				}
				if (mut.eClass().getName().equals("CloneObjectMutator")) {
					EObject object = ModelManager.getReference("object", mut);
					if (object.eClass().getName().equals("SpecificObjectSelection")) {
						EObject refType = ModelManager.getReference("refType", object);
						EObject objSel = ModelManager.getReference("objSel", object);
						if (refType == null) {
							if (objSel.eClass().getName().equals("CreateObjectMutator")) {
								EObject type = ModelManager.getReference("type", objSel);
								className = ModelManager.getStringAttribute("name", type);
							}
							if (objSel.eClass().getName().equals("SelectObjectMutator")) {
								EObject obj = ModelManager.getReference("object", objSel);
								EObject type = ModelManager.getReference("type", obj);
								className = ModelManager.getStringAttribute("name", type);
							}
							if (objSel.eClass().getName().equals("SelectSampleMutator")) {
								EObject obj = ModelManager.getReference("object", objSel);
								EObject type = ModelManager.getReference("type", obj);
								className = ModelManager.getStringAttribute("name", type);
							}
							if (objSel.eClass().getName().equals("CloneObjectMutator")) {
								EObject type = ModelManager.getReference("type", objSel);
								className = ModelManager.getStringAttribute("name", type);
							}
							if (objSel.eClass().getName().equals("RetypeObjectMutator")) {
								EObject type = ModelManager.getReference("type", objSel);
								className = ModelManager.getStringAttribute("name", type);
							}
						}
						else {
							EReference ref = (EReference) refType;
							className = ref.getEType().getName();
						}
					}
					if (object.eClass().getName().equals("RandomTypeSelection")) {
						EObject obj = ModelManager.getReference("object", object);
						EObject type = ModelManager.getReference("type", obj);
						className = ModelManager.getStringAttribute("name", type);
					}
					if (object.eClass().getName().equals("CompleteTypeSelection")) {
						EObject obj = ModelManager.getReference("object", object);
						EObject type = ModelManager.getReference("type", obj);
						className = ModelManager.getStringAttribute("name", type);
					}
				}
				if (mut.eClass().getName().equals("SelectObjectMutator")) {
					EObject object = ModelManager.getReference("object", mut);
					if (object.eClass().getName().equals("SpecificObjectSelection")) {
						EObject refType = ModelManager.getReference("refType", object);
						EObject objSel = ModelManager.getReference("objSel", object);
						if (refType == null) {
							if (objSel.eClass().getName().equals("CreateObjectMutator")) {
								EObject type = ModelManager.getReference("type", objSel);
								className = ModelManager.getStringAttribute("name", type);
							}
							if (objSel.eClass().getName().equals("SelectObjectMutator")) {
								EObject obj = ModelManager.getReference("object", objSel);
								EObject type = ModelManager.getReference("type", obj);
								className = ModelManager.getStringAttribute("name", type);
							}
							if (objSel.eClass().getName().equals("SelectSampleMutator")) {
								EObject obj = ModelManager.getReference("object", objSel);
								EObject type = ModelManager.getReference("type", obj);
								className = ModelManager.getStringAttribute("name", type);
							}
							if (objSel.eClass().getName().equals("CloneObjectMutator")) {
								EObject type = ModelManager.getReference("type", objSel);
								className = ModelManager.getStringAttribute("name", type);
							}
							if (objSel.eClass().getName().equals("RetypeObjectMutator")) {
								EObject type = ModelManager.getReference("type", objSel);
								className = ModelManager.getStringAttribute("name", type);
							}
						}
						else {
							EReference ref = (EReference) refType;
							className = ref.getEType().getName();
						}
					}
					if (object.eClass().getName().equals("RandomTypeSelection")) {
						EObject obj = ModelManager.getReference("object", object);
						EObject type = ModelManager.getReference("type", obj);
						className = ModelManager.getStringAttribute("name", type);
					}
					if (object.eClass().getName().equals("CompleteTypeSelection")) {
						EObject obj = ModelManager.getReference("object", object);
						EObject type = ModelManager.getReference("type", obj);
						className = ModelManager.getStringAttribute("name", type);
					}
				}
				if (mut.eClass().getName().equals("SelectSampleMutator")) {
					EObject object = ModelManager.getReference("object", mut);
					if (object.eClass().getName().equals("SpecificObjectSelection")) {
						EObject refType = ModelManager.getReference("refType", object);
						EObject objSel = ModelManager.getReference("objSel", object);
						if (refType == null) {
							if (objSel.eClass().getName().equals("CreateObjectMutator")) {
								EObject type = ModelManager.getReference("type", objSel);
								className = ModelManager.getStringAttribute("name", type);
							}
							if (objSel.eClass().getName().equals("SelectObjectMutator")) {
								EObject obj = ModelManager.getReference("object", objSel);
								EObject type = ModelManager.getReference("type", obj);
								className = ModelManager.getStringAttribute("name", type);
							}
							if (objSel.eClass().getName().equals("SelectSampleMutator")) {
								EObject obj = ModelManager.getReference("object", objSel);
								EObject type = ModelManager.getReference("type", obj);
								className = ModelManager.getStringAttribute("name", type);
							}
							if (objSel.eClass().getName().equals("CloneObjectMutator")) {
								EObject type = ModelManager.getReference("type", objSel);
								className = ModelManager.getStringAttribute("name", type);
							}
							if (objSel.eClass().getName().equals("RetypeObjectMutator")) {
								EObject type = ModelManager.getReference("type", objSel);
								className = ModelManager.getStringAttribute("name", type);
							}
						}
						else {
							EReference ref = (EReference) refType;
							className = ref.getEType().getName();
						}
					}
					if (object.eClass().getName().equals("RandomTypeSelection")) {
						EObject obj = ModelManager.getReference("object", object);
						EObject type = ModelManager.getReference("type", obj);
						className = ModelManager.getStringAttribute("name", type);
					}
					if (object.eClass().getName().equals("CompleteTypeSelection")) {
						EObject obj = ModelManager.getReference("object", object);
						EObject type = ModelManager.getReference("type", obj);
						className = ModelManager.getStringAttribute("name", type);
					}
				}
				if (mut.eClass().getName().equals("ModifyInformationMutator")) {
					EObject object = ModelManager.getReference("object", mut);
					if (object.eClass().getName().equals("SpecificObjectSelection")) {
						EObject refType = ModelManager.getReference("refType", object);
						EObject objSel = ModelManager.getReference("objSel", object);
						if (refType == null) {
							if (objSel.eClass().getName().equals("CreateObjectMutator")) {
								EObject type = ModelManager.getReference("type", objSel);
								className = ModelManager.getStringAttribute("name", type);
							}
							if (objSel.eClass().getName().equals("SelectObjectMutator")) {
								EObject obj = ModelManager.getReference("object", objSel);
								EObject type = ModelManager.getReference("type", obj);
								className = ModelManager.getStringAttribute("name", type);
							}
							if (objSel.eClass().getName().equals("SelectSampleMutator")) {
								EObject obj = ModelManager.getReference("object", objSel);
								EObject type = ModelManager.getReference("type", obj);
								className = ModelManager.getStringAttribute("name", type);
							}
							if (objSel.eClass().getName().equals("CloneObjectMutator")) {
								EObject type = ModelManager.getReference("type", objSel);
								className = ModelManager.getStringAttribute("name", type);
							}
							if (objSel.eClass().getName().equals("RetypeObjectMutator")) {
								EObject type = ModelManager.getReference("type", objSel);
								className = ModelManager.getStringAttribute("name", type);
							}
						}
						else {
							EReference ref = (EReference) refType;
							className = ref.getEType().getName();
						}
					}
					if (object.eClass().getName().equals("RandomTypeSelection")) {
						EObject obj = ModelManager.getReference("object", object);
						EObject type = ModelManager.getReference("type", obj);
						className = ModelManager.getStringAttribute("name", type);
					}
					if (object.eClass().getName().equals("CompleteTypeSelection")) {
						EObject obj = ModelManager.getReference("object", object);
						EObject type = ModelManager.getReference("type", obj);
						className = ModelManager.getStringAttribute("name", type);
					}
				}
			}
		} catch (ReferenceNonExistingException e1) {
			// TODO Auto-generated catch block
			e1.printStackTrace();
		}
		return className;
	}

	/**
	 * Gets the type name as string
	 * @param e
	 * @return
	 */
	public static String getMaxTypeName(EObject e) {
		String className = null;
		EObject mut = null;
		EObject container = e.eContainer();
		try {
			while (container.eClass().getName().equals("Mutator") == false && container != null) {
				container = container.eContainer();
			}
			if (container != null) {
				mut = container;
				if (mut.eClass().getName().equals("CreateObjectMutator")) {
					EObject type = ModelManager.getReference("type", mut);
					className = ModelManager.getStringAttribute("name", type);
				}
				if (mut.eClass().getName().equals("CloneObjectMutator")) {
					EObject object = ModelManager.getReference("object", mut);
					if (object.eClass().getName().equals("SpecificObjectSelection")) {
						EObject refType = ModelManager.getReference("refType", object);
						EObject objSel = ModelManager.getReference("objSel", object);
						if (refType == null) {
							if (objSel.eClass().getName().equals("CreateObjectMutator")) {
								EObject type = ModelManager.getReference("type", objSel);
								className = ModelManager.getStringAttribute("name", type);
							}
							if (objSel.eClass().getName().equals("SelectObjectMutator")) {
								EObject obj = ModelManager.getReference("object", objSel);
								EObject type = ModelManager.getReference("type", obj);
								className = ModelManager.getStringAttribute("name", type);
							}
							if (objSel.eClass().getName().equals("SelectSampleMutator")) {
								EObject obj = ModelManager.getReference("object", objSel);
								EObject type = ModelManager.getReference("type", obj);
								className = ModelManager.getStringAttribute("name", type);
							}
							if (objSel.eClass().getName().equals("CloneObjectMutator")) {
								EObject type = ModelManager.getReference("type", objSel);
								className = ModelManager.getStringAttribute("name", type);
							}
							if (objSel.eClass().getName().equals("RetypeObjectMutator")) {
								EObject type = ModelManager.getReference("type", objSel);
								className = ModelManager.getStringAttribute("name", type);
							}
						}
						else {
							EReference ref = (EReference) refType;
							className = ref.getEType().getName();
						}
					}
					if (object.eClass().getName().equals("RandomTypeSelection")) {
						EObject obj = ModelManager.getReference("object", object);
						EObject type = ModelManager.getReference("type", obj);
						className = ModelManager.getStringAttribute("name", type);
					}
					if (object.eClass().getName().equals("CompleteTypeSelection")) {
						EObject obj = ModelManager.getReference("object", object);
						EObject type = ModelManager.getReference("type", obj);
						className = ModelManager.getStringAttribute("name", type);
					}
				}
				if (mut.eClass().getName().equals("SelectObjectMutator")) {
					EObject object = ModelManager.getReference("object", mut);
					if (object.eClass().getName().equals("SpecificObjectSelection")) {
						EObject refType = ModelManager.getReference("refType", object);
						EObject objSel = ModelManager.getReference("objSel", object);
						if (refType == null) {
							if (objSel.eClass().getName().equals("CreateObjectMutator")) {
								EObject type = ModelManager.getReference("type", objSel);
								className = ModelManager.getStringAttribute("name", type);
							}
							if (objSel.eClass().getName().equals("SelectObjectMutator")) {
								EObject obj = ModelManager.getReference("object", objSel);
								EObject type = ModelManager.getReference("type", obj);
								className = ModelManager.getStringAttribute("name", type);
							}
							if (objSel.eClass().getName().equals("SelectSampleMutator")) {
								EObject obj = ModelManager.getReference("object", objSel);
								EObject type = ModelManager.getReference("type", obj);
								className = ModelManager.getStringAttribute("name", type);
							}
							if (objSel.eClass().getName().equals("CloneObjectMutator")) {
								EObject type = ModelManager.getReference("type", objSel);
								className = ModelManager.getStringAttribute("name", type);
							}
							if (objSel.eClass().getName().equals("RetypeObjectMutator")) {
								EObject type = ModelManager.getReference("type", objSel);
								className = ModelManager.getStringAttribute("name", type);
							}
						}
						else {
							EReference ref = (EReference) refType;
							className = ref.getEType().getName();
						}
					}
					if (object.eClass().getName().equals("RandomTypeSelection")) {
						EObject obj = ModelManager.getReference("object", object);
						EObject type = ModelManager.getReference("type", obj);
						className = ModelManager.getStringAttribute("name", type);
					}
					if (object.eClass().getName().equals("CompleteTypeSelection")) {
						EObject obj = ModelManager.getReference("object", object);
						EObject type = ModelManager.getReference("type", obj);
						className = ModelManager.getStringAttribute("name", type);
					}
				}
				if (mut.eClass().getName().equals("SelectSampleMutator")) {
					EObject object = ModelManager.getReference("object", mut);
					if (object.eClass().getName().equals("SpecificObjectSelection")) {
						EObject refType = ModelManager.getReference("refType", object);
						EObject objSel = ModelManager.getReference("objSel", object);
						if (refType == null) {
							if (objSel.eClass().getName().equals("CreateObjectMutator")) {
								EObject type = ModelManager.getReference("type", objSel);
								className = ModelManager.getStringAttribute("name", type);
							}
							if (objSel.eClass().getName().equals("SelectObjectMutator")) {
								EObject obj = ModelManager.getReference("object", objSel);
								EObject type = ModelManager.getReference("type", obj);
								className = ModelManager.getStringAttribute("name", type);
							}
							if (objSel.eClass().getName().equals("SelectSampleMutator")) {
								EObject obj = ModelManager.getReference("object", objSel);
								EObject type = ModelManager.getReference("type", obj);
								className = ModelManager.getStringAttribute("name", type);
							}
							if (objSel.eClass().getName().equals("CloneObjectMutator")) {
								EObject type = ModelManager.getReference("type", objSel);
								className = ModelManager.getStringAttribute("name", type);
							}
							if (objSel.eClass().getName().equals("RetypeObjectMutator")) {
								EObject type = ModelManager.getReference("type", objSel);
								className = ModelManager.getStringAttribute("name", type);
							}
						}
						else {
							EReference ref = (EReference) refType;
							className = ref.getEType().getName();
						}
					}
					if (object.eClass().getName().equals("RandomTypeSelection")) {
						EObject obj = ModelManager.getReference("object", object);
						EObject type = ModelManager.getReference("type", obj);
						className = ModelManager.getStringAttribute("name", type);
					}
					if (object.eClass().getName().equals("CompleteTypeSelection")) {
						EObject obj = ModelManager.getReference("object", object);
						EObject type = ModelManager.getReference("type", obj);
						className = ModelManager.getStringAttribute("name", type);
					}
				}
				if (mut.eClass().getName().equals("ModifyInformationMutator")) {
					EObject object = ModelManager.getReference("object", mut);
					if (object.eClass().getName().equals("SpecificObjectSelection")) {
						EObject refType = ModelManager.getReference("refType", object);
						EObject objSel = ModelManager.getReference("objSel", object);
						if (refType == null) {
							if (objSel.eClass().getName().equals("CreateObjectMutator")) {
								EObject type = ModelManager.getReference("type", objSel);
								className = ModelManager.getStringAttribute("name", type);
							}
							if (objSel.eClass().getName().equals("SelectObjectMutator")) {
								EObject obj = ModelManager.getReference("object", objSel);
								EObject type = ModelManager.getReference("type", obj);
								className = ModelManager.getStringAttribute("name", type);
							}
							if (objSel.eClass().getName().equals("SelectSampleMutator")) {
								EObject obj = ModelManager.getReference("object", objSel);
								EObject type = ModelManager.getReference("type", obj);
								className = ModelManager.getStringAttribute("name", type);
							}
							if (objSel.eClass().getName().equals("CloneObjectMutator")) {
								EObject type = ModelManager.getReference("type", objSel);
								className = ModelManager.getStringAttribute("name", type);
							}
							if (objSel.eClass().getName().equals("RetypeObjectMutator")) {
								EObject type = ModelManager.getReference("type", objSel);
								className = ModelManager.getStringAttribute("name", type);
							}
						}
						else {
							EReference ref = (EReference) refType;
							className = ref.getEType().getName();
						}
					}
					if (object.eClass().getName().equals("RandomTypeSelection")) {
						EObject obj = ModelManager.getReference("object", object);
						EObject type = ModelManager.getReference("type", obj);
						className = ModelManager.getStringAttribute("name", type);
					}
					if (object.eClass().getName().equals("CompleteTypeSelection")) {
						EObject obj = ModelManager.getReference("object", object);
						EObject type = ModelManager.getReference("type", obj);
						className = ModelManager.getStringAttribute("name", type);
					}
				}
			}
		} catch (ReferenceNonExistingException e1) {
			// TODO Auto-generated catch block
			e1.printStackTrace();
		}
		return className;
	}

	/**
	 * Gets the type name as string 
	 * @param op
	 * @return
	 */
	public static String getTypeName(AttributeOperation op) {
		String className = null;
		Mutator mut = null;
		EObject container = op.eContainer();
		while (container instanceof Mutator == false && container != null) {
			container = container.eContainer();
		}
		if (container != null) {
			mut = (Mutator) container;
			if (mut instanceof CreateObjectMutator) {
				className = mut.getType().getName();
			}
			if (mut instanceof mutatorenvironment.CloneObjectMutator) {
				mutatorenvironment.CloneObjectMutator mutCln = (mutatorenvironment.CloneObjectMutator) mut;
				if (mutCln.getObject() instanceof SpecificObjectSelection) {
					SpecificObjectSelection selection = (SpecificObjectSelection) mutCln.getObject();
					if (selection.getRefType() == null) {
						if (selection.getObjSel() instanceof CreateObjectMutator) {
							className = selection.getObjSel().getType().getName();
						}
						if (selection.getObjSel() instanceof mutatorenvironment.SelectObjectMutator) {
							className = ((ObSelectionStrategy) ((mutatorenvironment.SelectObjectMutator) selection.getObjSel()).getObject()).getType().getName();
						}
						if (selection.getObjSel() instanceof mutatorenvironment.SelectSampleMutator) {
							className = ((ObSelectionStrategy) ((mutatorenvironment.SelectSampleMutator) selection.getObjSel()).getObject()).getType().getName();
						}
						if (selection.getObjSel() instanceof CloneObjectMutator) {
							className = selection.getObjSel().getType().getName();
						}
						if (selection.getObjSel() instanceof RetypeObjectMutator) {
							className = selection.getObjSel().getType().getName();
						}
					}
					else {
						className = selection.getRefType().getEType().getName();
					}
				}
				if (mutCln.getObject() instanceof mutatorenvironment.RandomTypeSelection) {
					mutatorenvironment.RandomTypeSelection selection = (mutatorenvironment.RandomTypeSelection) mutCln.getObject();
       				className = selection.getType().getName();
       			}
       			if (mutCln.getObject() instanceof mutatorenvironment.CompleteTypeSelection) {
       				mutatorenvironment.CompleteTypeSelection selection = (mutatorenvironment.CompleteTypeSelection) mutCln.getObject();
       				className = selection.getType().getName();
       			}
			}
			if (mut instanceof mutatorenvironment.SelectObjectMutator) {
				mutatorenvironment.SelectObjectMutator mutSel = (mutatorenvironment.SelectObjectMutator) mut;
				if (mutSel.getObject() instanceof SpecificObjectSelection) {
					SpecificObjectSelection selection = (SpecificObjectSelection) mutSel.getObject();
					if (selection.getRefType() == null) {
						if (selection.getObjSel() instanceof CreateObjectMutator) {
							className = selection.getObjSel().getType().getName();
						}
						if (selection.getObjSel() instanceof mutatorenvironment.SelectObjectMutator) {
							className = ((ObSelectionStrategy) ((mutatorenvironment.SelectObjectMutator) selection.getObjSel()).getObject()).getType().getName();
						}
						if (selection.getObjSel() instanceof mutatorenvironment.SelectSampleMutator) {
							className = ((ObSelectionStrategy) ((mutatorenvironment.SelectSampleMutator) selection.getObjSel()).getObject()).getType().getName();
						}
						if (selection.getObjSel() instanceof CloneObjectMutator) {
							className = selection.getObjSel().getType().getName();
						}
						if (selection.getObjSel() instanceof RetypeObjectMutator) {
							className = selection.getObjSel().getType().getName();
						}
					}
					else {
						className = selection.getRefType().getEType().getName();
					}
				}
				if (mutSel.getObject() instanceof mutatorenvironment.RandomTypeSelection) {
					mutatorenvironment.RandomTypeSelection selection = (mutatorenvironment.RandomTypeSelection) mutSel.getObject();
       				className = selection.getType().getName();
       			}
       			if (mutSel.getObject() instanceof mutatorenvironment.CompleteTypeSelection) {
       				mutatorenvironment.CompleteTypeSelection selection = (mutatorenvironment.CompleteTypeSelection) mutSel.getObject();
       				className = selection.getType().getName();
       			}
			}
			if (mut instanceof mutatorenvironment.SelectSampleMutator) {
				mutatorenvironment.SelectSampleMutator mutSel = (mutatorenvironment.SelectSampleMutator) mut;
				if (mutSel.getObject() instanceof SpecificObjectSelection) {
					SpecificObjectSelection selection = (SpecificObjectSelection) mutSel.getObject();
					if (selection.getRefType() == null) {
						if (selection.getObjSel() instanceof CreateObjectMutator) {
							className = selection.getObjSel().getType().getName();
						}
						if (selection.getObjSel() instanceof mutatorenvironment.SelectObjectMutator) {
							className = ((ObSelectionStrategy) ((mutatorenvironment.SelectObjectMutator) selection.getObjSel()).getObject()).getType().getName();
						}
						if (selection.getObjSel() instanceof mutatorenvironment.SelectSampleMutator) {
							className = ((ObSelectionStrategy) ((mutatorenvironment.SelectSampleMutator) selection.getObjSel()).getObject()).getType().getName();
						}
						if (selection.getObjSel() instanceof CloneObjectMutator) {
							className = selection.getObjSel().getType().getName();
						}
						if (selection.getObjSel() instanceof RetypeObjectMutator) {
							className = selection.getObjSel().getType().getName();
						}
					}
					else {
						className = selection.getRefType().getEType().getName();
					}
				}
				if (mutSel.getObject() instanceof mutatorenvironment.RandomTypeSelection) {
					mutatorenvironment.RandomTypeSelection selection = (mutatorenvironment.RandomTypeSelection) mutSel.getObject();
       				className = selection.getType().getName();
       			}
       			if (mutSel.getObject() instanceof mutatorenvironment.CompleteTypeSelection) {
       				mutatorenvironment.CompleteTypeSelection selection = (mutatorenvironment.CompleteTypeSelection) mutSel.getObject();
       				className = selection.getType().getName();
       			}
			}
			if (mut instanceof mutatorenvironment.ModifyInformationMutator) {
				mutatorenvironment.ModifyInformationMutator mutMod = (mutatorenvironment.ModifyInformationMutator) mut;
				if (mutMod.getObject() instanceof SpecificObjectSelection) {
					SpecificObjectSelection selection = (SpecificObjectSelection) mutMod.getObject();
					if (selection.getRefType() == null) {
						if (selection.getObjSel() instanceof CreateObjectMutator) {
							className = selection.getObjSel().getType().getName();
						}
						if (selection.getObjSel() instanceof mutatorenvironment.SelectObjectMutator) {
							className = ((ObSelectionStrategy) ((mutatorenvironment.SelectObjectMutator) selection.getObjSel()).getObject()).getType().getName();
						}
						if (selection.getObjSel() instanceof mutatorenvironment.SelectSampleMutator) {
							className = ((ObSelectionStrategy) ((mutatorenvironment.SelectSampleMutator) selection.getObjSel()).getObject()).getType().getName();
						}
						if (selection.getObjSel() instanceof CloneObjectMutator) {
							className = selection.getObjSel().getType().getName();
						}
						if (selection.getObjSel() instanceof RetypeObjectMutator) {
							className = selection.getObjSel().getType().getName();
						}
					}
					else {
						className = selection.getRefType().getEType().getName();
					}
				}
				if (mutMod.getObject() instanceof mutatorenvironment.RandomTypeSelection) {
					mutatorenvironment.RandomTypeSelection selection = (mutatorenvironment.RandomTypeSelection) mutMod.getObject();
       				className = selection.getType().getName();
       			}
       			if (mutMod.getObject() instanceof mutatorenvironment.CompleteTypeSelection) {
       				mutatorenvironment.CompleteTypeSelection selection = (mutatorenvironment.CompleteTypeSelection) mutMod.getObject();
       				className = selection.getType().getName();
       			}
			}
		}
		return className;
	}
	
	/**
	 * Gets the type name as string
	 * @param oe
	 * @return
	 */
	public static String getTypeName(ObjectEmitter oe) {
		String type = null;
		if (oe instanceof ObjectEmitter) {
			if (oe instanceof SpecificObjectSelection) {
				type = getTypeName(((SpecificObjectSelection) oe).getObjSel());
			}
			if (oe instanceof mutatorenvironment.RandomTypeSelection) {
				type = ((mutatorenvironment.RandomTypeSelection) oe).getType().getName();
			}
			if (oe instanceof mutatorenvironment.CompleteTypeSelection) {
				type = ((mutatorenvironment.CompleteTypeSelection) oe).getType().getName();
			}
			if (oe instanceof mutatorenvironment.OtherTypeSelection) {
				type = ((mutatorenvironment.OtherTypeSelection) oe).getType().getName();
			}
			if (oe instanceof mutatorenvironment.SpecificClosureSelection) {
				type = ((mutatorenvironment.SpecificClosureSelection) oe).getRefType().getEType().getName();
			}
			if (oe instanceof mutatorenvironment.SelectObjectMutator) {
				type = getTypeName((ObjectEmitter) ((mutatorenvironment.SelectObjectMutator) oe).getObject());
			}
			if (oe instanceof mutatorenvironment.SelectSampleMutator) {
				type = getTypeName((ObjectEmitter) ((mutatorenvironment.SelectSampleMutator) oe).getObject());
			}
			if (oe instanceof mutatorenvironment.CreateObjectMutator) {
				type = ((mutatorenvironment.CreateObjectMutator) oe).getType().getName();
			}
			if (oe instanceof mutatorenvironment.CloneObjectMutator) {
				type = ((mutatorenvironment.CloneObjectMutator) oe).getType().getName();
			}
			if (oe instanceof mutatorenvironment.RetypeObjectMutator) {
				type = ((mutatorenvironment.RetypeObjectMutator) oe).getType().getName();
			}
		}
		return type;
	}

	/**
	 * Gets the type name as string
	 * @param oe
	 * @return
	 */
	public static List<String> getTypeNames(ObjectEmitter oe) {
		List<String> types = new ArrayList<String>();
		if (oe instanceof ObjectEmitter) {
			if (oe instanceof SpecificObjectSelection) {
				types.addAll(getTypeNames(((SpecificObjectSelection) oe).getObjSel()));
			}
			if (oe instanceof mutatorenvironment.RandomTypeSelection) {
				for (EClass type : ((mutatorenvironment.RandomTypeSelection) oe).getTypes()) {
					types.add(type.getName());
				}
			}
			if (oe instanceof mutatorenvironment.CompleteTypeSelection) {
				for (EClass type : ((mutatorenvironment.CompleteTypeSelection) oe).getTypes()) {
					types.add(type.getName());
				}
			}
			if (oe instanceof mutatorenvironment.OtherTypeSelection) {
				for (EClass type : ((mutatorenvironment.OtherTypeSelection) oe).getTypes()) {
					types.add(type.getName());
				}
			}
			if (oe instanceof mutatorenvironment.SpecificClosureSelection) {
				types.add(((mutatorenvironment.SpecificClosureSelection) oe).getRefType().getEType().getName());
			}
			if (oe instanceof mutatorenvironment.SelectObjectMutator) {
				types.addAll(getTypeNames((ObjectEmitter) ((mutatorenvironment.SelectObjectMutator) oe).getObject()));
			}
			if (oe instanceof mutatorenvironment.SelectSampleMutator) {
				types.addAll(getTypeNames((ObjectEmitter) ((mutatorenvironment.SelectSampleMutator) oe).getObject()));
			}
			if (oe instanceof mutatorenvironment.CreateObjectMutator) {
				for (EClass type : ((mutatorenvironment.CreateObjectMutator) oe).getTypes()) {
					types.add(type.getName());
				}
			}
			if (oe instanceof mutatorenvironment.CloneObjectMutator) {
				for (EClass type : ((mutatorenvironment.CloneObjectMutator) oe).getTypes()) {
					types.add(type.getName());
				}
			}
			if (oe instanceof mutatorenvironment.RetypeObjectMutator) {
				for (EClass type : ((mutatorenvironment.RetypeObjectMutator) oe).getTypes()) {
					types.add(type.getName());
				}
			}
		}
		return types;
	}

	/**
	 * Gets the type of the objectemitter
	 * @param oe
	 * @return
	 */
	public static EClass getType(ObjectEmitter oe) {
		EClass type = null;
		if (oe instanceof CreateObjectMutator) {
			type = ((CreateObjectMutator) oe).getType();
		}
		if (oe instanceof SelectObjectMutator) {
			if (((SelectObjectMutator) oe).getObject() instanceof mutatorenvironment.SpecificObjectSelection) {
				type = getType(((SpecificObjectSelection) ((SelectObjectMutator) oe).getObject()).getObjSel());
			}
			if (((SelectObjectMutator) oe).getObject() instanceof mutatorenvironment.RandomTypeSelection) {
				type = ((SelectObjectMutator) oe).getObject().getType();
			}
			if (((SelectObjectMutator) oe).getObject() instanceof mutatorenvironment.CompleteTypeSelection) {
				type = ((SelectObjectMutator) oe).getObject().getType();
			}
			if (((SelectObjectMutator) oe).getObject() instanceof mutatorenvironment.OtherTypeSelection) {
				type = ((SelectObjectMutator) oe).getObject().getType();
			}
			if (((SelectObjectMutator) oe).getObject() instanceof mutatorenvironment.SpecificClosureSelection) {
				type = (EClass) ((SelectObjectMutator) oe).getObject().getRefType().getEType();
			}
			if (((SelectObjectMutator) oe).getObject() instanceof mutatorenvironment.SelectObjectMutator) {
				type = getType((ObjectEmitter) ((mutatorenvironment.SelectObjectMutator) oe).getObject());
			}
			if (((SelectObjectMutator) oe).getObject() instanceof mutatorenvironment.SelectSampleMutator) {
				type = getType((ObjectEmitter) ((SelectObjectMutator) oe).getObject());
			}
			if (((SelectObjectMutator) oe).getObject() instanceof mutatorenvironment.CreateObjectMutator) {
				type = ((CreateObjectMutator) ((mutatorenvironment.SelectObjectMutator) oe).getObject()).getType();
			}
			if (((SelectObjectMutator) oe).getObject() instanceof mutatorenvironment.CloneObjectMutator) {
				type = ((CloneObjectMutator) ((mutatorenvironment.SelectObjectMutator) oe).getObject()).getType();
			}
			if (((SelectObjectMutator) oe).getObject() instanceof mutatorenvironment.RetypeObjectMutator) {
				type = ((RetypeObjectMutator) ((mutatorenvironment.SelectObjectMutator) oe).getObject()).getType();
			}
		}
		if (oe instanceof RemoveObjectMutator) {
			if (((RemoveObjectMutator) oe).getObject() instanceof mutatorenvironment.SpecificObjectSelection) {
				type = getType(((SpecificObjectSelection) ((RemoveObjectMutator) oe).getObject()).getObjSel());
			}
			if (((RemoveObjectMutator) oe).getObject() instanceof mutatorenvironment.RandomTypeSelection) {
				type = ((RemoveObjectMutator) oe).getObject().getType();
			}
			if (((RemoveObjectMutator) oe).getObject() instanceof mutatorenvironment.CompleteTypeSelection) {
				type = ((RemoveObjectMutator) oe).getObject().getType();
			}
			if (((RemoveObjectMutator) oe).getObject() instanceof mutatorenvironment.OtherTypeSelection) {
				type = ((RemoveObjectMutator) oe).getObject().getType();
			}
			if (((RemoveObjectMutator) oe).getObject() instanceof mutatorenvironment.SpecificClosureSelection) {
				type = (EClass) ((RemoveObjectMutator) oe).getObject().getRefType().getEType();
			}
			if (((RemoveObjectMutator) oe).getObject() instanceof mutatorenvironment.SelectObjectMutator) {
				type = getType((ObjectEmitter) ((mutatorenvironment.RemoveObjectMutator) oe).getObject());
			}
			if (((RemoveObjectMutator) oe).getObject() instanceof mutatorenvironment.SelectSampleMutator) {
				type = getType((ObjectEmitter) ((RemoveObjectMutator) oe).getObject());
			}
			if (((RemoveObjectMutator) oe).getObject() instanceof mutatorenvironment.CreateObjectMutator) {
				type = ((CreateObjectMutator) ((mutatorenvironment.RemoveObjectMutator) oe).getObject()).getType();
			}
			if (((RemoveObjectMutator) oe).getObject() instanceof mutatorenvironment.CloneObjectMutator) {
				type = ((CloneObjectMutator) ((mutatorenvironment.RemoveObjectMutator) oe).getObject()).getType();
			}
			if (((RemoveObjectMutator) oe).getObject() instanceof mutatorenvironment.RetypeObjectMutator) {
				type = ((RetypeObjectMutator) ((mutatorenvironment.RemoveObjectMutator) oe).getObject()).getType();
			}
		}
		if (oe instanceof ModifyInformationMutator) {
			if (((ModifyInformationMutator) oe).getObject() instanceof mutatorenvironment.SpecificObjectSelection) {
				type = ((SpecificObjectSelection) ((ModifyInformationMutator) oe).getObject()).getType();
			}
			if (((ModifyInformationMutator) oe).getObject() instanceof mutatorenvironment.RandomTypeSelection) {
				type = ((ModifyInformationMutator) oe).getObject().getType();
			}
			if (((ModifyInformationMutator) oe).getObject() instanceof mutatorenvironment.CompleteTypeSelection) {
				type = ((ModifyInformationMutator) oe).getObject().getType();
			}
			if (((ModifyInformationMutator) oe).getObject() instanceof mutatorenvironment.OtherTypeSelection) {
				type = ((ModifyInformationMutator) oe).getObject().getType();
			}
			if (((ModifyInformationMutator) oe).getObject() instanceof mutatorenvironment.SpecificClosureSelection) {
				type = (EClass) ((ModifyInformationMutator) oe).getObject().getRefType().getEType();
			}
			if (((ModifyInformationMutator) oe).getObject() instanceof mutatorenvironment.SelectObjectMutator) {
				type = getType((ObjectEmitter) ((mutatorenvironment.ModifyInformationMutator) oe).getObject());
			}
			if (((ModifyInformationMutator) oe).getObject() instanceof mutatorenvironment.SelectSampleMutator) {
				type = getType((ObjectEmitter) ((ModifyInformationMutator) oe).getObject());
			}
			if (((ModifyInformationMutator) oe).getObject() instanceof mutatorenvironment.CreateObjectMutator) {
				type = ((CreateObjectMutator) ((mutatorenvironment.ModifyInformationMutator) oe).getObject()).getType();
			}
			if (((ModifyInformationMutator) oe).getObject() instanceof mutatorenvironment.CloneObjectMutator) {
				type = ((CloneObjectMutator) ((mutatorenvironment.ModifyInformationMutator) oe).getObject()).getType();
			}
			if (((ModifyInformationMutator) oe).getObject() instanceof mutatorenvironment.RetypeObjectMutator) {
				type = ((RetypeObjectMutator) ((mutatorenvironment.ModifyInformationMutator) oe).getObject()).getType();
			}
		}
		if (oe instanceof SelectSampleMutator) {
			if (((SelectSampleMutator) oe).getObject() instanceof mutatorenvironment.SpecificObjectSelection) {
				type = getType(((SpecificObjectSelection) ((SelectSampleMutator) oe).getObject()).getObjSel());
			}
			if (((SelectSampleMutator) oe).getObject() instanceof mutatorenvironment.RandomTypeSelection) {
				type = ((SelectObjectMutator) oe).getObject().getType();
			}
			if (((SelectSampleMutator) oe).getObject() instanceof mutatorenvironment.CompleteTypeSelection) {
				type = ((SelectSampleMutator) oe).getObject().getType();
			}
			if (((SelectSampleMutator) oe).getObject() instanceof mutatorenvironment.OtherTypeSelection) {
				type = ((SelectSampleMutator) oe).getObject().getType();
			}
			if (((SelectSampleMutator) oe).getObject() instanceof mutatorenvironment.SpecificClosureSelection) {
				type = (EClass) ((SelectSampleMutator) oe).getObject().getRefType().getEType();
			}
			if (((SelectSampleMutator) oe).getObject() instanceof mutatorenvironment.SelectObjectMutator) {
				type = getType((ObjectEmitter) ((mutatorenvironment.SelectSampleMutator) oe).getObject());
			}
			if (((SelectSampleMutator) oe).getObject() instanceof mutatorenvironment.SelectSampleMutator) {
				type = getType((ObjectEmitter) ((SelectSampleMutator) oe).getObject());
			}
			if (((SelectSampleMutator) oe).getObject() instanceof mutatorenvironment.CreateObjectMutator) {
				type = ((CreateObjectMutator) ((mutatorenvironment.SelectSampleMutator) oe).getObject()).getType();
			}
			if (((SelectSampleMutator) oe).getObject() instanceof mutatorenvironment.CloneObjectMutator) {
				type = ((CloneObjectMutator) ((mutatorenvironment.SelectSampleMutator) oe).getObject()).getType();
			}
			if (((SelectSampleMutator) oe).getObject() instanceof mutatorenvironment.RetypeObjectMutator) {
				type = ((RetypeObjectMutator) ((mutatorenvironment.SelectSampleMutator) oe).getObject()).getType();
			}
		}
		if (oe instanceof CloneObjectMutator) {
			if (((CloneObjectMutator) oe).getObject() instanceof mutatorenvironment.SpecificObjectSelection) {
				type = getType(((SpecificObjectSelection) ((CloneObjectMutator) oe).getObject()).getObjSel());
			}
			if (((CloneObjectMutator) oe).getObject() instanceof mutatorenvironment.RandomTypeSelection) {
				type = ((CloneObjectMutator) oe).getObject().getType();
			}
			if (((CloneObjectMutator) oe).getObject() instanceof mutatorenvironment.CompleteTypeSelection) {
				type = ((CloneObjectMutator) oe).getObject().getType();
			}
			if (((CloneObjectMutator) oe).getObject() instanceof mutatorenvironment.OtherTypeSelection) {
				type = ((CloneObjectMutator) oe).getObject().getType();
			}
			if (((CloneObjectMutator) oe).getObject() instanceof mutatorenvironment.SpecificClosureSelection) {
				type = (EClass) ((CloneObjectMutator) oe).getObject().getRefType().getEType();
			}
			if (((CloneObjectMutator) oe).getObject() instanceof mutatorenvironment.SelectObjectMutator) {
				type = getType((ObjectEmitter) ((mutatorenvironment.CloneObjectMutator) oe).getObject());
			}
			if (((CloneObjectMutator) oe).getObject() instanceof mutatorenvironment.SelectSampleMutator) {
				type = getType((ObjectEmitter) ((CloneObjectMutator) oe).getObject());
			}
			if (((CloneObjectMutator) oe).getObject() instanceof mutatorenvironment.CreateObjectMutator) {
				type = ((CreateObjectMutator) ((mutatorenvironment.CloneObjectMutator) oe).getObject()).getType();
			}
			if (((CloneObjectMutator) oe).getObject() instanceof mutatorenvironment.CloneObjectMutator) {
				type = ((CloneObjectMutator) ((mutatorenvironment.CloneObjectMutator) oe).getObject()).getType();
			}
			if (((CloneObjectMutator) oe).getObject() instanceof mutatorenvironment.RetypeObjectMutator) {
				type = ((RetypeObjectMutator) ((mutatorenvironment.CloneObjectMutator) oe).getObject()).getType();
			}
		}
		if (oe instanceof RetypeObjectMutator) {
			type = ((RetypeObjectMutator) oe).getType();
		}
		return type;
	}
	
	/**
	 * Gets the type of the objectemitter
	 * @param oe
	 * @return
	 */
	public static List<EClass> getTypes(ObjectEmitter oe) {
		List<EClass> types = new ArrayList<EClass>();
		if (oe instanceof CreateObjectMutator) {
			types.addAll(((CreateObjectMutator) oe).getTypes());
		}
		if (oe instanceof SelectObjectMutator) {
			if (((SelectObjectMutator) oe).getObject() instanceof mutatorenvironment.SpecificObjectSelection) {
				types.addAll(getTypes(((SpecificObjectSelection) ((SelectObjectMutator) oe).getObject()).getObjSel()));
			}
			if (((SelectObjectMutator) oe).getObject() instanceof mutatorenvironment.RandomTypeSelection) {
				types.add(((SelectObjectMutator) oe).getObject().getType());
				types.addAll(((SelectObjectMutator) oe).getObject().getTypes());
			}
			if (((SelectObjectMutator) oe).getObject() instanceof mutatorenvironment.CompleteTypeSelection) {
				types.add(((SelectObjectMutator) oe).getObject().getType());
				types.addAll(((SelectObjectMutator) oe).getObject().getTypes());
			}
			if (((SelectObjectMutator) oe).getObject() instanceof mutatorenvironment.OtherTypeSelection) {
				types.add(((SelectObjectMutator) oe).getObject().getType());
				types.addAll(((SelectObjectMutator) oe).getObject().getTypes());
			}
			if (((SelectObjectMutator) oe).getObject() instanceof mutatorenvironment.SpecificClosureSelection) {
				types.add((EClass) ((SelectObjectMutator) oe).getObject().getRefType().getEType());
			}
			if (((SelectObjectMutator) oe).getObject() instanceof mutatorenvironment.SelectObjectMutator) {
				types.add(getType((ObjectEmitter) ((mutatorenvironment.SelectObjectMutator) oe).getObject()));
				types.addAll(getTypes((ObjectEmitter) ((mutatorenvironment.SelectObjectMutator) oe).getObject()));
			}
			if (((SelectObjectMutator) oe).getObject() instanceof mutatorenvironment.SelectSampleMutator) {
				types.add(getType((ObjectEmitter) ((SelectObjectMutator) oe).getObject()));
				types.addAll(getTypes((ObjectEmitter) ((SelectObjectMutator) oe).getObject()));
			}
			if (((SelectObjectMutator) oe).getObject() instanceof mutatorenvironment.CreateObjectMutator) {
				types.add(((CreateObjectMutator) ((mutatorenvironment.SelectObjectMutator) oe).getObject()).getType());
				types.addAll(((CreateObjectMutator) ((mutatorenvironment.SelectObjectMutator) oe).getObject()).getTypes());
			}
			if (((SelectObjectMutator) oe).getObject() instanceof mutatorenvironment.CloneObjectMutator) {
				types.add(((CloneObjectMutator) ((mutatorenvironment.SelectObjectMutator) oe).getObject()).getType());
				types.addAll(((CloneObjectMutator) ((mutatorenvironment.SelectObjectMutator) oe).getObject()).getTypes());
			}
			if (((SelectObjectMutator) oe).getObject() instanceof mutatorenvironment.RetypeObjectMutator) {
				types.add(((RetypeObjectMutator) ((mutatorenvironment.SelectObjectMutator) oe).getObject()).getType());
				types.addAll(((RetypeObjectMutator) ((mutatorenvironment.SelectObjectMutator) oe).getObject()).getTypes());
			}
		}
		if (oe instanceof RemoveObjectMutator) {
			if (((RemoveObjectMutator) oe).getObject() instanceof mutatorenvironment.SpecificObjectSelection) {
				types.add(getType(((SpecificObjectSelection) ((RemoveObjectMutator) oe).getObject()).getObjSel()));
			}
			if (((RemoveObjectMutator) oe).getObject() instanceof mutatorenvironment.RandomTypeSelection) {
				types.add(((RemoveObjectMutator) oe).getObject().getType());
				types.addAll(((RemoveObjectMutator) oe).getObject().getTypes());
			}
			if (((RemoveObjectMutator) oe).getObject() instanceof mutatorenvironment.CompleteTypeSelection) {
				types.add(((RemoveObjectMutator) oe).getObject().getType());
				types.addAll(((RemoveObjectMutator) oe).getObject().getTypes());
			}
			if (((RemoveObjectMutator) oe).getObject() instanceof mutatorenvironment.OtherTypeSelection) {
				types.add(((RemoveObjectMutator) oe).getObject().getType());
				types.addAll(((RemoveObjectMutator) oe).getObject().getTypes());
			}
			if (((RemoveObjectMutator) oe).getObject() instanceof mutatorenvironment.SpecificClosureSelection) {
				types.add((EClass) ((RemoveObjectMutator) oe).getObject().getRefType().getEType());
			}
			if (((RemoveObjectMutator) oe).getObject() instanceof mutatorenvironment.SelectObjectMutator) {
				types.add(getType((ObjectEmitter) ((mutatorenvironment.RemoveObjectMutator) oe).getObject()));
				types.addAll(getTypes((ObjectEmitter) ((mutatorenvironment.RemoveObjectMutator) oe).getObject()));
			}
			if (((RemoveObjectMutator) oe).getObject() instanceof mutatorenvironment.SelectSampleMutator) {
				types.add(getType((ObjectEmitter) ((RemoveObjectMutator) oe).getObject()));
			}
			if (((RemoveObjectMutator) oe).getObject() instanceof mutatorenvironment.CreateObjectMutator) {
				types.add(((CreateObjectMutator) ((mutatorenvironment.RemoveObjectMutator) oe).getObject()).getType());
				types.addAll(((CreateObjectMutator) ((mutatorenvironment.RemoveObjectMutator) oe).getObject()).getTypes());
			}
			if (((RemoveObjectMutator) oe).getObject() instanceof mutatorenvironment.CloneObjectMutator) {
				types.add(((CloneObjectMutator) ((mutatorenvironment.RemoveObjectMutator) oe).getObject()).getType());
				types.addAll(((CloneObjectMutator) ((mutatorenvironment.RemoveObjectMutator) oe).getObject()).getTypes());
			}
			if (((RemoveObjectMutator) oe).getObject() instanceof mutatorenvironment.RetypeObjectMutator) {
				types.add(((RetypeObjectMutator) ((mutatorenvironment.RemoveObjectMutator) oe).getObject()).getType());
				types.addAll(((RetypeObjectMutator) ((mutatorenvironment.RemoveObjectMutator) oe).getObject()).getTypes());
			}
		}
		if (oe instanceof ModifyInformationMutator) {
			if (((ModifyInformationMutator) oe).getObject() instanceof mutatorenvironment.SpecificObjectSelection) {
				types.add(((SpecificObjectSelection) ((ModifyInformationMutator) oe).getObject()).getType());
				types.addAll(((SpecificObjectSelection) ((ModifyInformationMutator) oe).getObject()).getTypes());
			}
			if (((ModifyInformationMutator) oe).getObject() instanceof mutatorenvironment.RandomTypeSelection) {
				types.add(((ModifyInformationMutator) oe).getObject().getType());
				types.addAll(((ModifyInformationMutator) oe).getObject().getTypes());
			}
			if (((ModifyInformationMutator) oe).getObject() instanceof mutatorenvironment.CompleteTypeSelection) {
				types.add(((ModifyInformationMutator) oe).getObject().getType());
				types.addAll(((ModifyInformationMutator) oe).getObject().getTypes());
			}
			if (((ModifyInformationMutator) oe).getObject() instanceof mutatorenvironment.OtherTypeSelection) {
				types.add(((ModifyInformationMutator) oe).getObject().getType());
				types.addAll(((ModifyInformationMutator) oe).getObject().getTypes());
			}
			if (((ModifyInformationMutator) oe).getObject() instanceof mutatorenvironment.SpecificClosureSelection) {
				types.add((EClass) ((ModifyInformationMutator) oe).getObject().getRefType().getEType());
			}
			if (((ModifyInformationMutator) oe).getObject() instanceof mutatorenvironment.SelectObjectMutator) {
				types.add(getType((ObjectEmitter) ((mutatorenvironment.ModifyInformationMutator) oe).getObject()));
				types.addAll(getTypes((ObjectEmitter) ((mutatorenvironment.ModifyInformationMutator) oe).getObject()));
			}
			if (((ModifyInformationMutator) oe).getObject() instanceof mutatorenvironment.SelectSampleMutator) {
				types.add(getType((ObjectEmitter) ((ModifyInformationMutator) oe).getObject()));
				types.addAll(getTypes((ObjectEmitter) ((ModifyInformationMutator) oe).getObject()));
			}
			if (((ModifyInformationMutator) oe).getObject() instanceof mutatorenvironment.CreateObjectMutator) {
				types.add(((CreateObjectMutator) ((mutatorenvironment.ModifyInformationMutator) oe).getObject()).getType());
				types.addAll(((CreateObjectMutator) ((mutatorenvironment.ModifyInformationMutator) oe).getObject()).getTypes());
			}
			if (((ModifyInformationMutator) oe).getObject() instanceof mutatorenvironment.CloneObjectMutator) {
				types.add(((CloneObjectMutator) ((mutatorenvironment.ModifyInformationMutator) oe).getObject()).getType());
				types.addAll(((CloneObjectMutator) ((mutatorenvironment.ModifyInformationMutator) oe).getObject()).getTypes());
			}
			if (((ModifyInformationMutator) oe).getObject() instanceof mutatorenvironment.RetypeObjectMutator) {
				types.add(((RetypeObjectMutator) ((mutatorenvironment.ModifyInformationMutator) oe).getObject()).getType());
				types.addAll(((RetypeObjectMutator) ((mutatorenvironment.ModifyInformationMutator) oe).getObject()).getTypes());
			}
		}
		if (oe instanceof SelectSampleMutator) {
			if (((SelectSampleMutator) oe).getObject() instanceof mutatorenvironment.SpecificObjectSelection) {
				types.add(getType(((SpecificObjectSelection) ((SelectSampleMutator) oe).getObject()).getObjSel()));
				types.addAll(getTypes(((SpecificObjectSelection) ((SelectSampleMutator) oe).getObject()).getObjSel()));
			}
			if (((SelectSampleMutator) oe).getObject() instanceof mutatorenvironment.RandomTypeSelection) {
				types.add(((SelectObjectMutator) oe).getObject().getType());
				types.addAll(((SelectObjectMutator) oe).getObject().getTypes());
			}
			if (((SelectSampleMutator) oe).getObject() instanceof mutatorenvironment.CompleteTypeSelection) {
				types.add(((SelectSampleMutator) oe).getObject().getType());
				types.addAll(((SelectSampleMutator) oe).getObject().getTypes());
			}
			if (((SelectSampleMutator) oe).getObject() instanceof mutatorenvironment.OtherTypeSelection) {
				types.add(((SelectSampleMutator) oe).getObject().getType());
				types.addAll(((SelectSampleMutator) oe).getObject().getTypes());
			}
			if (((SelectSampleMutator) oe).getObject() instanceof mutatorenvironment.SpecificClosureSelection) {
				types.add((EClass) ((SelectSampleMutator) oe).getObject().getRefType().getEType());
			}
			if (((SelectSampleMutator) oe).getObject() instanceof mutatorenvironment.SelectObjectMutator) {
				types.add(getType((ObjectEmitter) ((mutatorenvironment.SelectSampleMutator) oe).getObject()));
				types.addAll(getTypes((ObjectEmitter) ((mutatorenvironment.SelectSampleMutator) oe).getObject()));
			}
			if (((SelectSampleMutator) oe).getObject() instanceof mutatorenvironment.SelectSampleMutator) {
				types.add(getType((ObjectEmitter) ((SelectSampleMutator) oe).getObject()));
				types.addAll(getTypes((ObjectEmitter) ((SelectSampleMutator) oe).getObject()));
			}
			if (((SelectSampleMutator) oe).getObject() instanceof mutatorenvironment.CreateObjectMutator) {
				types.add(((CreateObjectMutator) ((mutatorenvironment.SelectSampleMutator) oe).getObject()).getType());
				types.addAll(((CreateObjectMutator) ((mutatorenvironment.SelectSampleMutator) oe).getObject()).getTypes());
			}
			if (((SelectSampleMutator) oe).getObject() instanceof mutatorenvironment.CloneObjectMutator) {
				types.add(((CloneObjectMutator) ((mutatorenvironment.SelectSampleMutator) oe).getObject()).getType());
				types.addAll(((CloneObjectMutator) ((mutatorenvironment.SelectSampleMutator) oe).getObject()).getTypes());
			}
			if (((SelectSampleMutator) oe).getObject() instanceof mutatorenvironment.RetypeObjectMutator) {
				types.add(((RetypeObjectMutator) ((mutatorenvironment.SelectSampleMutator) oe).getObject()).getType());
				types.addAll(((RetypeObjectMutator) ((mutatorenvironment.SelectSampleMutator) oe).getObject()).getTypes());
			}
		}
		if (oe instanceof CloneObjectMutator) {
			if (((CloneObjectMutator) oe).getObject() instanceof mutatorenvironment.SpecificObjectSelection) {
				types.add(getType(((SpecificObjectSelection) ((CloneObjectMutator) oe).getObject()).getObjSel()));
				types.addAll(getTypes(((SpecificObjectSelection) ((CloneObjectMutator) oe).getObject()).getObjSel()));
			}
			if (((CloneObjectMutator) oe).getObject() instanceof mutatorenvironment.RandomTypeSelection) {
				types.add(((CloneObjectMutator) oe).getObject().getType());
			}
			if (((CloneObjectMutator) oe).getObject() instanceof mutatorenvironment.CompleteTypeSelection) {
				types.add(((CloneObjectMutator) oe).getObject().getType());
				types.addAll(((CloneObjectMutator) oe).getObject().getTypes());
			}
			if (((CloneObjectMutator) oe).getObject() instanceof mutatorenvironment.OtherTypeSelection) {
				types.add(((CloneObjectMutator) oe).getObject().getType());
				types.addAll(((CloneObjectMutator) oe).getObject().getTypes());
			}
			if (((CloneObjectMutator) oe).getObject() instanceof mutatorenvironment.SpecificClosureSelection) {
				types.add((EClass) ((CloneObjectMutator) oe).getObject().getRefType().getEType());
			}
			if (((CloneObjectMutator) oe).getObject() instanceof mutatorenvironment.SelectObjectMutator) {
				types.add(getType((ObjectEmitter) ((mutatorenvironment.CloneObjectMutator) oe).getObject()));
				types.addAll(getTypes((ObjectEmitter) ((mutatorenvironment.CloneObjectMutator) oe).getObject()));
			}
			if (((CloneObjectMutator) oe).getObject() instanceof mutatorenvironment.SelectSampleMutator) {
				types.add(getType((ObjectEmitter) ((CloneObjectMutator) oe).getObject()));
				types.addAll(getTypes((ObjectEmitter) ((CloneObjectMutator) oe).getObject()));
			}
			if (((CloneObjectMutator) oe).getObject() instanceof mutatorenvironment.CreateObjectMutator) {
				types.add(((CreateObjectMutator) ((mutatorenvironment.CloneObjectMutator) oe).getObject()).getType());
				types.addAll(((CreateObjectMutator) ((mutatorenvironment.CloneObjectMutator) oe).getObject()).getTypes());
			}
			if (((CloneObjectMutator) oe).getObject() instanceof mutatorenvironment.CloneObjectMutator) {
				types.add(((CloneObjectMutator) ((mutatorenvironment.CloneObjectMutator) oe).getObject()).getType());
				types.addAll(((CloneObjectMutator) ((mutatorenvironment.CloneObjectMutator) oe).getObject()).getTypes());
			}
			if (((CloneObjectMutator) oe).getObject() instanceof mutatorenvironment.RetypeObjectMutator) {
				types.add(((RetypeObjectMutator) ((mutatorenvironment.CloneObjectMutator) oe).getObject()).getType());
				types.addAll(((RetypeObjectMutator) ((mutatorenvironment.CloneObjectMutator) oe).getObject()).getTypes());
			}
		}
		if (oe instanceof RetypeObjectMutator) {
			types.add(((RetypeObjectMutator) oe).getType());
			types.addAll(((RetypeObjectMutator) oe).getTypes());
		}
		return types;
	}

	/**
	 * Gets the mutator for the given name
	 * @param model
	 * @param name
	 * @return
	 */
	public static EObject getMutator(Resource model, String name) {
		List<EObject> objects = ModelManager.getAllObjects(model);
		List<Object> objs = new ArrayList<Object>();
		objs.addAll(objects);
		Map<String, Object> mutators = getMutatorNames(objs);
		Object mut = mutators.get(name);
		if (mut instanceof EObject) {
			return (EObject) mut;
		}
		return null;
	}

	/**
	 * Gets the type of the given strategy
	 * @param strategy
	 * @return
	 */
	public static EClass getStrategyType(ObSelectionStrategy strategy) {
		EClass type = null;
		
		if (strategy instanceof mutatorenvironment.SpecificObjectSelection) {
			mutatorenvironment.SpecificObjectSelection selection = (mutatorenvironment.SpecificObjectSelection) strategy;
			type = getType(selection.getObjSel());
		}
		if (strategy instanceof mutatorenvironment.RandomTypeSelection) {
			mutatorenvironment.RandomTypeSelection selection = (mutatorenvironment.RandomTypeSelection) strategy;
			type = selection.getType();
			
		}
		if (strategy instanceof mutatorenvironment.CompleteTypeSelection) {
			mutatorenvironment.CompleteTypeSelection selection = (mutatorenvironment.CompleteTypeSelection) strategy;
			type = selection.getType();
			
		}
		if (strategy instanceof mutatorenvironment.OtherTypeSelection) {
			mutatorenvironment.OtherTypeSelection selection = (mutatorenvironment.OtherTypeSelection) strategy;
			type = selection.getType();
		}
		return type;
	}
	
	/**
	 * Gets the type of the given strategy
	 * @param strategy
	 * @return
	 */
	public static List<EClass> getStrategyTypes(ObSelectionStrategy strategy) {
		List<EClass> types = new ArrayList<EClass>();
		
		if (strategy instanceof mutatorenvironment.SpecificObjectSelection) {
			mutatorenvironment.SpecificObjectSelection selection = (mutatorenvironment.SpecificObjectSelection) strategy;
			types.addAll(getTypes(selection.getObjSel()));
		}
		if (strategy instanceof mutatorenvironment.RandomTypeSelection) {
			mutatorenvironment.RandomTypeSelection selection = (mutatorenvironment.RandomTypeSelection) strategy;
			if (selection.getType() != null) {
				types.add(selection.getType());
			}
			types.addAll(selection.getTypes());
			
		}
		if (strategy instanceof mutatorenvironment.CompleteTypeSelection) {
			mutatorenvironment.CompleteTypeSelection selection = (mutatorenvironment.CompleteTypeSelection) strategy;
			if (selection.getType() != null) {
				types.add(selection.getType());
			}
			types.addAll(selection.getTypes());
			
		}
		if (strategy instanceof mutatorenvironment.OtherTypeSelection) {
			mutatorenvironment.OtherTypeSelection selection = (mutatorenvironment.OtherTypeSelection) strategy;
			if (selection.getType() != null) {
				types.add(selection.getType());
			}
			types.addAll(selection.getTypes());
		}
		return types;
	}

	/**
	 * Gets the total number of seed models
	 * @param e
	 * @param path
	 * @return
	 */
	public static int getNumberOfSeedModels(MutatorEnvironment e, String path) {
		int total = 0;
	   	String modelURI = path + '/' + ((Program) e.getDefinition()).getSource().getPath();
		List<File> files = new ArrayList<File>();
		File folder = new File(modelURI);
		if (modelURI.endsWith("/")) {
			if (folder.listFiles() != null) {
				for (File file : folder.listFiles()) {
					files.add(file);
				}
			}
		}
		else {
			files.add(folder);
		}
		for (int i = 0; i < files.size(); i++) {
			if (files.get(i).isFile()== true) {
				String pathfile = files.get(i).getPath();
				if (pathfile.endsWith(".model") == true) {
					total++;
				}
			}
		}
		return total;
	}
	
	/**
	 * Gets the type of the SelectSampleMutator
	 * as a string
	 * @param com
	 * @return
	 */
	public static String selectModifyInformationMutatorHelperName(ModifyInformationMutator com) {
		String className = null;
		if (com.getObject() instanceof ObSelectionStrategy) {
        	if (com.getObject() instanceof mutatorenvironment.RandomTypeSelection) {
       			className = ((mutatorenvironment.RandomTypeSelection) com.getObject()).getType().getName();
       		}
       		if (com.getObject() instanceof CompleteTypeSelection) {
       			className = ((CompleteTypeSelection) com.getObject()).getType().getName();
       		}
			if (com.getObject() instanceof SpecificObjectSelection) {
				SpecificObjectSelection selection = (SpecificObjectSelection) com.getObject();
				if (selection.getObjSel() instanceof CreateObjectMutator) {
					className = selection.getObjSel().getType().getName();
				}
				if (selection.getObjSel() instanceof SelectObjectMutator) {
					className = ((SelectObjectMutator) selection.getObjSel()).getObject().getType().getName();
				}
				if (selection.getObjSel() instanceof SelectSampleMutator) {
					className = selectSampleMutatorHelperName((SelectSampleMutator) selection.getObjSel());
				}
				if (selection.getObjSel() instanceof CloneObjectMutator) {
					className = selection.getObjSel().getType().getName();
				}
				if (selection.getObjSel() instanceof RetypeObjectMutator) {
					className = selection.getObjSel().getType().getName();
				}
				if (selection.getObjSel() instanceof ModifyInformationMutator) {
					className = selectModifyInformationMutatorHelperName((ModifyInformationMutator) selection.getObjSel());
				}
			}
       		if (com.getObject() instanceof SpecificClosureSelection) {
       			SpecificClosureSelection selection = (SpecificClosureSelection) com.getObject();
     			if (selection.getObjSel() instanceof CreateObjectMutator) {
       				className = selection.getObjSel().getType().getName();
       			}
       			if (selection.getObjSel() instanceof SelectObjectMutator) {
       				className = ((SelectObjectMutator) selection.getObjSel()).getObject().getType().getName();
       			}
       			if (selection.getObjSel() instanceof SelectSampleMutator) {
					className = selectSampleMutatorHelperName((SelectSampleMutator) selection.getObjSel());
				}
       			if (selection.getObjSel() instanceof CloneObjectMutator) {
       				className = selection.getObjSel().getType().getName();
       			}
				if (selection.getObjSel() instanceof RetypeObjectMutator) {
					className = selection.getObjSel().getType().getName();
				}
				if (selection.getObjSel() instanceof ModifyInformationMutator) {
					className = selectModifyInformationMutatorHelperName((ModifyInformationMutator) selection.getObjSel());
				}
       		}
		}
		return className;
	}
	
	/**
	 * Gets the type of the SelectSampleMutator
	 * @param com
	 * @return
	 */
	public static EClass selectModifyInformationMutatorHelperType(ModifyInformationMutator com) {
		EClass eClass = null;
		if (com.getObject() instanceof ObSelectionStrategy) {
        	if (com.getObject() instanceof mutatorenvironment.RandomTypeSelection) {
       			eClass = ((mutatorenvironment.RandomTypeSelection) com.getObject()).getType();
       		}
       		if (com.getObject() instanceof CompleteTypeSelection) {
       			eClass = ((CompleteTypeSelection) com.getObject()).getType();
       		}
			if (com.getObject() instanceof SpecificObjectSelection) {
				SpecificObjectSelection selection = (SpecificObjectSelection) com.getObject();
				if (selection.getObjSel() instanceof CreateObjectMutator) {
					eClass = selection.getObjSel().getType();
				}
				if (selection.getObjSel() instanceof SelectObjectMutator) {
					eClass = ((SelectObjectMutator) selection.getObjSel()).getObject().getType();
				}
				if (selection.getObjSel() instanceof SelectSampleMutator) {
					eClass = selectSampleMutatorHelperType((SelectSampleMutator) selection.getObjSel());
				}
				if (selection.getObjSel() instanceof CloneObjectMutator) {
					eClass = selection.getObjSel().getType();
				}
				if (selection.getObjSel() instanceof RetypeObjectMutator) {
					eClass = selection.getObjSel().getType();
				}
				if (selection.getObjSel() instanceof ModifyInformationMutator) {
					eClass = selectModifyInformationMutatorHelperType((ModifyInformationMutator) selection.getObjSel());
				}
			}
       		if (com.getObject() instanceof SpecificClosureSelection) {
       			SpecificClosureSelection selection = (SpecificClosureSelection) com.getObject();
     			if (selection.getObjSel() instanceof CreateObjectMutator) {
       				eClass = selection.getObjSel().getType();
       			}
       			if (selection.getObjSel() instanceof SelectObjectMutator) {
       				eClass = ((SelectObjectMutator) selection.getObjSel()).getObject().getType();
       			}
       			if (selection.getObjSel() instanceof SelectSampleMutator) {
					eClass = selectSampleMutatorHelperType((SelectSampleMutator) selection.getObjSel());
				}
       			if (selection.getObjSel() instanceof CloneObjectMutator) {
       				eClass = selection.getObjSel().getType();
       			}
				if (selection.getObjSel() instanceof RetypeObjectMutator) {
					eClass = selection.getObjSel().getType();
				}
				if (selection.getObjSel() instanceof ModifyInformationMutator) {
					eClass = selectModifyInformationMutatorHelperType((ModifyInformationMutator) selection.getObjSel());
				}
       		}
		}
		return eClass;
	}

	/**
	 * Gets the type of the SelectSampleMutator
	 * as a string
	 * @param com
	 * @return
	 */
	public static String selectObjectMutatorHelperName(SelectObjectMutator com) {
		String className = null;
		if (com.getObject() instanceof ObSelectionStrategy) {
        	if (com.getObject() instanceof mutatorenvironment.RandomTypeSelection) {
       			className = ((mutatorenvironment.RandomTypeSelection) com.getObject()).getType().getName();
       		}
       		if (com.getObject() instanceof CompleteTypeSelection) {
       			className = ((CompleteTypeSelection) com.getObject()).getType().getName();
       		}
			if (com.getObject() instanceof SpecificObjectSelection) {
				SpecificObjectSelection selection = (SpecificObjectSelection) com.getObject();
				if (selection.getObjSel() instanceof CreateObjectMutator) {
					className = selection.getObjSel().getType().getName();
				}
				if (selection.getObjSel() instanceof SelectObjectMutator) {
					className = selectObjectMutatorHelperName((SelectObjectMutator) selection.getObjSel());
				}
				if (selection.getObjSel() instanceof SelectSampleMutator) {
					className = selectSampleMutatorHelperName((SelectSampleMutator) selection.getObjSel());
				}
				if (selection.getObjSel() instanceof CloneObjectMutator) {
					className = selection.getObjSel().getType().getName();
				}
				if (selection.getObjSel() instanceof RetypeObjectMutator) {
					className = selection.getObjSel().getType().getName();
				}
				if (selection.getObjSel() instanceof ModifyInformationMutator) {
					className = selectModifyInformationMutatorHelperName((ModifyInformationMutator) selection.getObjSel());
				}
			}
       		if (com.getObject() instanceof SpecificClosureSelection) {
       			SpecificClosureSelection selection = (SpecificClosureSelection) com.getObject();
     			if (selection.getObjSel() instanceof CreateObjectMutator) {
       				className = selection.getObjSel().getType().getName();
       			}
       			if (selection.getObjSel() instanceof SelectObjectMutator) {
       				className = selectObjectMutatorHelperName((SelectObjectMutator) selection.getObjSel());
       			}
       			if (selection.getObjSel() instanceof SelectSampleMutator) {
					className = selectSampleMutatorHelperName((SelectSampleMutator) selection.getObjSel());
				}
       			if (selection.getObjSel() instanceof CloneObjectMutator) {
       				className = selection.getObjSel().getType().getName();
       			}
				if (selection.getObjSel() instanceof RetypeObjectMutator) {
					className = selection.getObjSel().getType().getName();
				}
				if (selection.getObjSel() instanceof ModifyInformationMutator) {
					className = selectModifyInformationMutatorHelperName((ModifyInformationMutator) selection.getObjSel());
				}
       		}
		}
		return className;
	}

	/**
	 * Gets the type of the SelectSampleMutator
	 * as a string
	 * @param com
	 * @return
	 */
	public static String selectSampleMutatorHelperName(SelectSampleMutator com) {
		String className = null;
		if (com.getObject() instanceof ObSelectionStrategy) {
        	if (com.getObject() instanceof mutatorenvironment.RandomTypeSelection) {
       			className = ((mutatorenvironment.RandomTypeSelection) com.getObject()).getType().getName();
       		}
       		if (com.getObject() instanceof CompleteTypeSelection) {
       			className = ((CompleteTypeSelection) com.getObject()).getType().getName();
       		}
			if (com.getObject() instanceof SpecificObjectSelection) {
				SpecificObjectSelection selection = (SpecificObjectSelection) com.getObject();
				if (selection.getObjSel() instanceof CreateObjectMutator) {
					className = selection.getObjSel().getType().getName();
				}
				if (selection.getObjSel() instanceof SelectObjectMutator) {
					className = ((SelectObjectMutator) selection.getObjSel()).getObject().getType().getName();
				}
				if (selection.getObjSel() instanceof SelectSampleMutator) {
					className = selectSampleMutatorHelperName((SelectSampleMutator) selection.getObjSel());
				}
				if (selection.getObjSel() instanceof CloneObjectMutator) {
					className = selection.getObjSel().getType().getName();
				}
				if (selection.getObjSel() instanceof RetypeObjectMutator) {
					className = selection.getObjSel().getType().getName();
				}
				if (selection.getObjSel() instanceof ModifyInformationMutator) {
					className = selectModifyInformationMutatorHelperName((ModifyInformationMutator) selection.getObjSel());
				}
			}
       		if (com.getObject() instanceof SpecificClosureSelection) {
       			SpecificClosureSelection selection = (SpecificClosureSelection) com.getObject();
     			if (selection.getObjSel() instanceof CreateObjectMutator) {
       				className = selection.getObjSel().getType().getName();
       			}
       			if (selection.getObjSel() instanceof SelectObjectMutator) {
       				className = ((SelectObjectMutator) selection.getObjSel()).getObject().getType().getName();
       			}
       			if (selection.getObjSel() instanceof SelectSampleMutator) {
					className = selectSampleMutatorHelperName((SelectSampleMutator) selection.getObjSel());
				}
       			if (selection.getObjSel() instanceof CloneObjectMutator) {
       				className = selection.getObjSel().getType().getName();
       			}
				if (selection.getObjSel() instanceof RetypeObjectMutator) {
					className = selection.getObjSel().getType().getName();
				}
				if (selection.getObjSel() instanceof ModifyInformationMutator) {
					className = selectModifyInformationMutatorHelperName((ModifyInformationMutator) selection.getObjSel());
				}
       		}
		}
		return className;
	}
	
	/**
	 * Gets the type of the SelectSampleMutator
	 * @param com
	 * @return
	 */
	public static EClass selectSampleMutatorHelperType(SelectSampleMutator com) {
		EClass eClass = null;
		if (com.getObject() instanceof ObSelectionStrategy) {
        	if (com.getObject() instanceof mutatorenvironment.RandomTypeSelection) {
       			eClass = ((mutatorenvironment.RandomTypeSelection) com.getObject()).getType();
       		}
       		if (com.getObject() instanceof CompleteTypeSelection) {
       			eClass = ((CompleteTypeSelection) com.getObject()).getType();
       		}
			if (com.getObject() instanceof SpecificObjectSelection) {
				SpecificObjectSelection selection = (SpecificObjectSelection) com.getObject();
				if (selection.getObjSel() instanceof CreateObjectMutator) {
					eClass = selection.getObjSel().getType();
				}
				if (selection.getObjSel() instanceof SelectObjectMutator) {
					eClass = ((SelectObjectMutator) selection.getObjSel()).getObject().getType();
				}
				if (selection.getObjSel() instanceof SelectSampleMutator) {
					eClass = selectSampleMutatorHelperType((SelectSampleMutator) selection.getObjSel());
				}
				if (selection.getObjSel() instanceof CloneObjectMutator) {
					eClass = selection.getObjSel().getType();
				}
				if (selection.getObjSel() instanceof RetypeObjectMutator) {
					eClass = selection.getObjSel().getType();
				}
				if (selection.getObjSel() instanceof ModifyInformationMutator) {
					eClass = selectModifyInformationMutatorHelperType((ModifyInformationMutator) selection.getObjSel());
				}
			}
       		if (com.getObject() instanceof SpecificClosureSelection) {
       			SpecificClosureSelection selection = (SpecificClosureSelection) com.getObject();
     			if (selection.getObjSel() instanceof CreateObjectMutator) {
       				eClass = selection.getObjSel().getType();
       			}
       			if (selection.getObjSel() instanceof SelectObjectMutator) {
       				eClass = ((SelectObjectMutator) selection.getObjSel()).getObject().getType();
       			}
       			if (selection.getObjSel() instanceof SelectSampleMutator) {
					eClass = selectSampleMutatorHelperType((SelectSampleMutator) selection.getObjSel());
				}
       			if (selection.getObjSel() instanceof CloneObjectMutator) {
       				eClass = selection.getObjSel().getType();
       			}
				if (selection.getObjSel() instanceof RetypeObjectMutator) {
					eClass = selection.getObjSel().getType();
				}
				if (selection.getObjSel() instanceof ModifyInformationMutator) {
					eClass = selectModifyInformationMutatorHelperType((ModifyInformationMutator) selection.getObjSel());
				}
       		}
		}
		return eClass;
	}
	
//	private static void replaceURI(EObject object, String stringURI) {
//		URI newURI = URI.createURI(stringURI);
//		if (object.eResource() != null && !object.eResource().getURI().equals(newURI)) {
//			object.eResource().setURI(URI.createURI(stringURI));
//			for (EReference ref : object.eClass().getEAllReferences()) {
//				Object ob = object.eGet(ref);
//				if (ob != null) {
//					if (ob instanceof EObject) {
//						replaceURI((EObject) ob, stringURI);
//					}
//					if (ob instanceof List<?>) {
//						for (EObject o : (List<EObject>) ob) {
//							replaceURI((EObject) o, stringURI);
//						}
//					}
//				}
//			}
//		}
//	}
	
//	private static String getNewURI(EObject mut, String stringURI) {
//		String newURI = mut.eResource().getURI().toFileString();
//		String fileNameURI = "";
//		if (newURI != null) {
//			if (newURI.indexOf("/") != -1) {
//				if (newURI.indexOf("/registry") != -1) {
//					newURI = newURI.substring(0, newURI.indexOf("/registry"));
//				}
//				fileNameURI = newURI.substring(newURI.lastIndexOf("/") + 1, newURI.length());
//			}
//			else if (newURI.indexOf("\\") != -1) {
//				if (newURI.indexOf("\\registry") != -1) {
//					newURI = newURI.substring(0, newURI.indexOf("\\registry"));
//				}
//				fileNameURI = newURI.substring(newURI.lastIndexOf("\\") + 1, newURI.length());
//			}
//		}
//		String newFileNameURI = "";
//		if (stringURI.indexOf("/") != -1) {
//			newFileNameURI = stringURI.substring(stringURI.lastIndexOf("/") + 1, stringURI.length());
//		}
//		if (stringURI.indexOf("\\") != -1) {
//			newFileNameURI = stringURI.substring(stringURI.lastIndexOf("\\") + 1, stringURI.length());
//		}
//		if (fileNameURI.length() > 0) {
//			fileNameURI = fileNameURI.substring(0, fileNameURI.indexOf("."));
//			newFileNameURI = "../../../../model/" + newFileNameURI.replace(newFileNameURI, fileNameURI + ".model");
//		}
//		else {
//			newFileNameURI = "../../../../model/" + newFileNameURI;
//		}
//		return newFileNameURI;
//	}
	
	/**
	 * @param model
	 *            Model one wants to output
	 * @param outputURI
	 *            URI of the new created Model
	 */
//	public static void createModelWithURI(String stringURI, Mutations muts, String outputURI) {
//		ResourceSet rs = new ResourceSetImpl();
//		rs.getResourceFactoryRegistry().getExtensionToFactoryMap()
//				.put("*", new XMLResourceFactoryImpl());
//		URI uri = URI.createFileURI(outputURI);
//		Resource resource = rs.createResource(uri);
//		Map<Object, Object> saveOptions = ((XMLResource) resource)
//				.getDefaultSaveOptions();
//		saveOptions.put(XMLResource.OPTION_CONFIGURATION_CACHE, Boolean.TRUE);
//		saveOptions.put(XMLResource.OPTION_USE_CACHED_LOOKUP_TABLE,	new ArrayList<Object>());
//		saveOptions.put(XMLResource.OPTION_PROCESS_DANGLING_HREF, "DISCARD");
//		for (AppMutation mut : muts.getMuts()) {
//			if (mut instanceof ObjectCreated) {
//				List<EObject> emuts = ((ObjectCreated) mut).getObject();
//				for (EObject emut : emuts) {
//					String newFileNameURI = MutatorUtils.getNewURI(emut, stringURI);
//					replaceURI(emut, newFileNameURI);
//				}
//			}
//			if (mut instanceof ObjectCloned) {
//				List<EObject> emuts = ((ObjectCloned) mut).getObject();
//				for (EObject emut : emuts) {
//					String newFileNameURI = MutatorUtils.getNewURI(emut, stringURI);
//					replaceURI(emut, newFileNameURI);
//				}
//			}
//			if (mut instanceof ObjectRemoved) {
//				List<EObject> emuts = ((ObjectRemoved) mut).getObject();
//				for (EObject emut : emuts) {
//					String newFileNameURI = MutatorUtils.getNewURI(emut, stringURI);
//					replaceURI(emut, newFileNameURI);
//				}
//			}
//			if (mut instanceof InformationChanged) {
//				EObject emutated = ((InformationChanged) mut).getObject();
//				String newFileNameURI = MutatorUtils.getNewURI(emutated, stringURI);
//				replaceURI(emutated, newFileNameURI);
//			}
//			if (mut instanceof ObjectRetyped) {
//				List<EObject> emuts = ((ObjectRetyped) mut).getObject();
//				for (EObject emut : emuts) {
//					String newFileNameURI = MutatorUtils.getNewURI(emut, stringURI);
//					replaceURI(emut, newFileNameURI);
//				}
//			}
//		}
//		resource.getContents().add(muts);
//		try {
//			resource.save(saveOptions);
//		} catch (IOException e) {
//			throw new RuntimeException(e);
//		}
//	}
	
	
	private static void unregisterMetamodels(Map<String, EPackage> registeredPackages, Map<String, EPackage> localRegisteredPackages) {

	    /*
	     * Reverse registration order.
	     */
	    if (localRegisteredPackages != null) {
	        List<EPackage> packages = new ArrayList<EPackage>(localRegisteredPackages.values());
	        ModelManager.unregisterMetaModel(packages);
	    }

	    if (registeredPackages != null) {
	        List<EPackage> packages = new ArrayList<EPackage>(registeredPackages.values());
	        ModelManager.unregisterMetaModel(packages);
	    }
	}
	
	private static void registerMetamodels(Map<String, EPackage> registeredPackages, Map<String, EPackage> localRegisteredPackages) {

	    if (registeredPackages != null) {
	        ModelManager.registerMetaModel(registeredPackages);
	    }

	    if (localRegisteredPackages != null) {
	        ModelManager.registerMetaModel(localRegisteredPackages);
	    }
	}
	
	private static void disposeTemporaryResource(
	        Resource resource) {

	    if (resource == null) {
	        return;
	    }

	    ResourceSet resourceSet =
	        resource.getResourceSet();

	    try {

	        if (resource.isLoaded()) {
	            resource.unload();
	        }
	    }
	    catch (RuntimeException e) {

	        System.err.println(
	            "[Wodel] Cannot unload temporary resource "
	            + resource.getURI()
	            + ": "
	            + e.getMessage());
	    }
	    finally {

	        if (resourceSet != null) {

	            resourceSet
	                .getResources()
	                .remove(
	                    resource);
	        }
	    }
	}


	private static void disposeTemporaryResources(
	        Iterable<Resource> resources) {

	    if (resources == null) {
	        return;
	    }

	    Set<Resource> disposed =
	        Collections.newSetFromMap(
	            new IdentityHashMap<>());

	    for (Resource resource : resources) {

	        if (resource != null
	                && disposed.add(resource)) {

	            disposeTemporaryResource(
	                resource);
	        }
	    }
	}
	
	private static Resource getOrLoadVersion(
	        String path,
	        List<EPackage> packages,
	        Map<String, Resource> cache) {

	    if (path == null
	            || path.isBlank()) {

	        return null;
	    }

	    Resource cached =
	        cache.get(path);

	    if (cached != null) {
	        return cached;
	    }

	    Resource loaded = null;
		try {
			loaded = getOrLoadRegistryLookupResource(
			    packages,
			    path);
		} catch (ModelNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	    
	    if (loaded != null) {

	        cache.put(
	            path,
	            loaded);
	    }

	    return loaded;
	}
	
	private static EObject recoverRegistryObject(
	        Resource resource,
	        EObject object) {

	    if (resource == null
	            || object == null) {
	        return null;
	    }

	    EObject found =
	        ModelManager.getObject(
	            resource,
	            object);

	    if (found != null) {
	        return found;
	    }

	    found =
	        ModelManager.getObjectByName(
	            resource,
	            object);

	    if (found != null) {
	        return found;
	    }

	    try {

	        URI uri =
	            EcoreUtil.getURI(
	                object);

	        if (uri != null) {

	            found =
	                ModelManager.getObjectByURIEnding(
	                    resource,
	                    uri);

	            if (found != null) {
	                return found;
	            }
	        }
	    }
	    catch (Exception ignored) {
	        // continue with identification
	    }

	    try {

	        String id =
	            EcoreUtil.getIdentification(
	                object);

	        if (id != null
	                && !id.isBlank()) {

	            found =
	                ModelManager.getObjectByPartialID(
	                    resource,
	                    id);

	            if (found != null) {
	                return found;
	            }
	        }
	    }
	    catch (Exception ignored) {
	        // no usable logical identification
	    }

	    return null;
	}
	
	private static String bindVersionedObject(
	        List<EObject> mutationObjects,
	        Resource proxyContext,
	        Resource first,
	        Resource second,
	        String currentMutantPath,
	        List<String> previousPaths,
	        List<EPackage> packages,
	        Map<String, Resource> versionCache) {

	    if (mutationObjects == null
	            || mutationObjects.isEmpty()) {

	        return null;
	    }

	    EObject mutationObject =
	        mutationObjects.get(0);

	    if (mutationObject == null) {
	        return null;
	    }

	    EObject target =
	        mutationObject;

	    if (target.eIsProxy()
	            && proxyContext != null) {

	        target =
	            EcoreUtil.resolve(
	                target,
	                proxyContext);
	    }


	    /*
	     * Current seed/final-mutant resources are already
	     * owned outside the version cache.
	     */
/*
	    if (first != null) {

	        EObject object =
	            ModelManager.getObjectByName(
	                first,
	                target);

	        if (object != null) {

	            mutationObjects.set(
	                0,
	                object);

	            return currentMutantPath;
	        }
	    }


	    if (second != null) {

	        EObject object =
	            ModelManager.getObjectByName(
	                second,
	                target);

	        if (object != null) {

	            mutationObjects.set(
	                0,
	                object);

	            return currentMutantPath;
	        }
	    }
*/
	    /*
	    if (first != null) {

	        EObject object =
	            findRegistryObjectInResource(
	                first,
	                target,
	                mutationObject);

	        if (object != null) {

	            mutationObjects.set(
	                0,
	                object);

	            return currentMutantPath;
	        }
	    }
	    */
	    if (first != null) {
	    	EObject object =
	    		    recoverRegistryObject(
	    		        first,
	    		        target);

	    		if (object != null) {

	    		    mutationObjects.set(
	    		        0,
	    		        object);

	    		    return currentMutantPath;
	    		}
	    }
	    
	    if (second != null) {
	    	EObject object =
	    		    recoverRegistryObject(
	    		        second,
	    		        target);

	    		if (object != null) {

	    		    mutationObjects.set(
	    		        0,
	    		        object);

	    		    return currentMutantPath;
	    		}
	    }

	    /*
	    if (second != null) {

	        EObject object =
	            findRegistryObjectInResource(
	                second,
	                target,
	                mutationObject);

	        if (object != null) {

	            mutationObjects.set(
	                0,
	                object);

	            return currentMutantPath;
	        }
	    }
	    */

	    /*
	     * Search previous mutation versions.
	     *
	     * Unlike the original implementation, every loaded
	     * resource is kept in versionCache until registry
	     * serialization has finished. Thus no EObject ever
	     * points into a prematurely unloaded Resource.
	     */
	    if (previousPaths != null
	            && packages != null) {

	        for (String previousPath :
	                previousPaths) {

	            Resource previous =
	                getOrLoadVersion(
	                    previousPath,
	                    packages,
	                    versionCache);

	            if (previous == null) {
	                continue;
	            }
	            
	            EObject object =
	            	    recoverRegistryObject(
	            	        previous,
	            	        target);

	            	if (object != null) {

	            	    mutationObjects.set(
	            	        0,
	            	        object);

	            	    return previousPath;
	            	}
	            	/*
	            EObject object =
	                ModelManager.getObject(
	                    previous,
	                    target);
	                   

	            if (object != null) {

	                mutationObjects.set(
	                    0,
	                    object);

	                return previousPath;
	            }
	            */
	        }
	    }

	    return null;
	}
	
	private static String prepareVersionedMutation(
	        AppMutation mutation,
	        Resource seed,
	        Resource model,
	        Resource mutant,
	        String mutFilename,
	        List<String> mutPaths,
	        List<EPackage> packages,
	        Map<String, Resource> versionCache) {

	    if (mutation instanceof ObjectCreated created) {

	        return bindVersionedObject(
	            created.getObject(),
	            model,
	            mutant,
	            seed,
	            mutFilename,
	            mutPaths,
	            packages,
	            versionCache);
	    }


	    if (mutation instanceof ObjectCloned cloned) {

	        return bindVersionedObject(
	            cloned.getObject(),
	            model,
	            seed,
	            mutant,
	            mutFilename,
	            mutPaths,
	            packages,
	            versionCache);
	    }


	    if (mutation instanceof ObjectRemoved removed) {

	        return bindVersionedObject(
	            removed.getObject(),
	            seed,
	            seed,
	            mutant,
	            mutFilename,
	            mutPaths,
	            packages,
	            versionCache);
	    }


	    if (mutation instanceof ObjectRetyped retyped) {

	        return bindVersionedObject(
	            retyped.getObject(),
	            seed,
	            seed,
	            mutant,
	            mutFilename,
	            mutPaths,
	            packages,
	            versionCache);
	    }


	    return null;
	}
	
	private static void rebindObjectList(
	        List<EObject> objects,
	        Resource resource) {

	    if (objects == null
	            || resource == null
	            || objects.isEmpty()) {

	        return;
	    }

	    List<EObject> rebound =
	        new ArrayList<>(
	            objects.size());

	    for (EObject object :
	            objects) {

	        EObject replacement =
	            ModelManager.getObjectByName(
	                resource,
	                object);

	        rebound.add(
	            replacement != null
	                ? replacement
	                : object);
	    }

	    objects.clear();
	    objects.addAll(
	        rebound);
	}
	
	private static void rebindReferenceChange(
	        ReferenceChanged reference,
	        Resource seed,
	        Resource mutant) {

	    if (reference == null) {
	        return;
	    }


	    EObject from =
	        reference.getFrom();

	    if (from != null) {

	        EObject rebound =
	            ModelManager.getObjectByName(
	                mutant,
	                from);

	        if (rebound == null) {

	            rebound =
	                ModelManager.getObjectByName(
	                    seed,
	                    from);
	        }

	        if (rebound != null) {

	            reference.setFrom(
	                rebound);
	        }
	    }


	    EObject mutantFrom =
	        reference.getMutantFrom();

	    if (mutantFrom != null) {

	        EObject rebound =
	            ModelManager.getObjectByName(
	                mutant,
	                mutantFrom);

	        if (rebound == null) {

	            rebound =
	                ModelManager.getObjectByName(
	                    seed,
	                    mutantFrom);
	        }

	        if (rebound != null) {

	            reference.setMutantFrom(
	                rebound);
	        }
	    }


	    EObject to =
	        reference.getTo();

	    if (to != null) {

	        EObject rebound =
	            ModelManager.getObjectByPartialID(
	                seed,
	                EcoreUtil.getIdentification(
	                    to));

	        if (rebound != null) {

	            reference.setTo(
	                rebound);
	        }
	    }


	    EObject mutantTo =
	        reference.getMutantTo();

	    if (mutantTo != null) {

	        EObject rebound =
	            ModelManager.getObjectByName(
	                mutant,
	                mutantTo);

	        if (rebound != null) {

	            reference.setMutantTo(
	                rebound);
	        }
	    }


	    if (reference instanceof ReferenceSwap swap) {

	        EObject otherFrom =
	            swap.getOtherFrom();

	        if (otherFrom != null) {

	            EObject rebound =
	                ModelManager.getObjectByPartialID(
	                    seed,
	                    EcoreUtil.getIdentification(
	                        otherFrom));

	            if (rebound != null) {

	                swap.setOtherFrom(
	                    rebound);
	            }
	        }


	        EObject otherTo =
	            swap.getOtherTo();

	        if (otherTo != null) {

	            EObject rebound =
	                ModelManager.getObjectByPartialID(
	                    seed,
	                    EcoreUtil.getIdentification(
	                        otherTo));

	            if (rebound != null) {

	                swap.setOtherTo(
	                    rebound);
	            }
	        }
	    }


	    rebindObjectList(
	        reference.getObject(),
	        seed);

	    rebindObjectList(
	        reference.getMutantObject(),
	        mutant);
	}
	
	private static void prepareInformationChanged(
	        InformationChanged changed,
	        Resource seed,
	        Resource mutant) {

	    if (changed == null) {
	        return;
	    }


	    EObject affected =
	        changed.getObject();

	    if (affected != null) {

	        EObject rebound =
	            ModelManager.getObjectByName(
	                seed,
	                affected);

	        if (rebound == null) {

	            rebound =
	                ModelManager.getObjectByName(
	                    mutant,
	                    affected);
	        }

	        if (rebound != null) {

	            changed.setObject(
	                rebound);
	        }
	    }


	    for (ReferenceChanged reference :
	            changed.getRefChanges()) {

	        rebindReferenceChange(
	            reference,
	            seed,
	            mutant);
	    }
	}
	
	private void writeRegistryWithManagedVersions(
	        List<EPackage> packages,
	        Resource seed,
	        Resource model,
	        Mutations mutations,
	        String mutFilename,
	        List<String> mutPaths,
	        String registryFilename) {

	    Map<String, Resource> versionCache =
	        new LinkedHashMap<>();

	    List<Resource> pastVersions =
	        new ArrayList<>();

	    pastVersions.add(
	        seed);

	    Resource mutant =
	        null;

	    try {

	        mutant =
	            getOrLoadVersion(
	                mutFilename,
	                packages,
	                versionCache);

	        if (mutant == null) {

	            throw new IllegalStateException(
	                "Cannot load generated mutant "
	                + mutFilename);
	        }


	        for (AppMutation mutation :
	                mutations.getMuts()) {

	            String mutationVersion =
	                prepareVersionedMutation(
	                    mutation,
	                    seed,
	                    model,
	                    mutant,
	                    mutFilename,
	                    mutPaths,
	                    packages,
	                    versionCache);


	            if (mutation
	                    instanceof InformationChanged changed) {

	                prepareInformationChanged(
	                    changed,
	                    seed,
	                    mutant);
	            }


	            if (mutationVersion == null
	                    || mutationVersion.isBlank()) {

	                continue;
	            }


	            Resource activeVersion =
	                getOrLoadVersion(
	                    mutationVersion,
	                    packages,
	                    versionCache);

	            if (activeVersion == null) {

	                throw new IllegalStateException(
	                    "Cannot load mutation version "
	                    + mutationVersion);
	            }


	            /*
	             * All resources in pastVersions are still loaded here.
	             */
	            createMutantVersionRegistry(
	                packages,
	                pastVersions,
	                activeVersion,
	                mutationVersion,
	                mutation);


	            if (!pastVersions.contains(
	                    activeVersion)) {

	                pastVersions.add(
	                    activeVersion);
	            }
	        }


	        /*
	         * CRITICAL LIFETIME BOUNDARY
	         * ==========================
	         *
	         * Do this BEFORE unloading mutant/activeVersion.
	         *
	         * The mutation registry contains cross references to
	         * objects belonging to those resources, therefore EMF
	         * must be allowed to compute their URI fragments while
	         * those resources are alive.
	         */
	        ModelManager.createModel(
	            mutations,
	            registryFilename);
	    }
	    finally {

	        /*
	         * seed and model are deliberately NOT in this cache.
	         */
	        pastVersions.clear();

	        disposeTemporaryResources(
	            versionCache.values());

	        versionCache.clear();
	    }
	}
	
	private static void rememberMutationVersions(
	        Map<String, List<String>> versionsByMutant,
	        String mutantFilename,
	        List<String> mutationPaths) {

	    if (versionsByMutant == null
	            || mutantFilename == null) {

	        return;
	    }

	    List<String> versions =
	        versionsByMutant.computeIfAbsent(
	            mutantFilename,
	            ignored -> new ArrayList<>());

	    if (mutationPaths == null) {
	        return;
	    }

	    for (String path :
	            mutationPaths) {

	        if (path != null
	                && !versions.contains(path)) {

	            versions.add(path);
	        }
	    }
	}

	private static String buildRegistryFilename(
	        Map<String, String> modelFilenames,
	        Map<String, String> modelFolders,
	        String modelFilename,
	        String block,
	        List<String> fromBlocks,
	        String mutantFilename) {

	    String base =
	        modelFilenames.get(
	            modelFilename);

	    /*
	     * A blank block represents the ordinary,
	     * non-block Wodel mutation process.
	     */
	    if (block != null
	            && !block.isBlank()) {

	        base += "/" + block;
	    }

	    if (fromBlocks != null
	            && !fromBlocks.isEmpty()) {

	        if (modelFolders == null) {

	            throw new IllegalArgumentException(
	                "modelFolders is required when "
	                + "fromBlocks is not empty");
	        }

	        base += "/"
	            + modelFolders.get(
	                modelFilename);
	    }

	    File registryFolder =
	        new File(
	            base,
	            "registry");

	    if (!registryFolder.exists()
	            && !registryFolder.mkdirs()
	            && !registryFolder.isDirectory()) {

	        throw new IllegalStateException(
	            "Cannot create registry directory: "
	            + registryFolder);
	    }

	    String normalized =
	        mutantFilename.replace(
	            '\\',
	            '/');

	    String filename =
	        normalized.substring(
	            normalized.lastIndexOf('/') + 1);

	    int outputStart =
	        filename.lastIndexOf("Output");

	    int extension =
	        filename.lastIndexOf(".model");

	    if (outputStart < 0
	            || extension <= outputStart) {

	        throw new IllegalArgumentException(
	            "Unexpected mutant filename: "
	            + mutantFilename);
	    }

	    int mutantIndex =
	        Integer.parseInt(
	            filename.substring(
	                outputStart
	                    + "Output".length(),
	                extension));

	    return new File(
	        registryFolder,
	        "Output"
	            + mutantIndex
	            + "Registry.model")
	        .getPath()
	        .replace(
	            '\\',
	            '/');
	}
	
	private static void applyReverseMutation(
	        List<EPackage> packages,
	        Resource mutant,
	        EObject mutation) {

	    if (mutation instanceof InformationChanged changed) {

	        EObject changedObject =
	            changed.getObject();

	        if (changedObject != null) {

	            EObject target =
	                ModelManager.getObjectByURIEnding(
	                    mutant,
	                    EcoreUtil.getURI(
	                        changedObject));

	            if (target != null) {

	                for (AttributeChanged attribute :
	                        changed.getAttChanges()) {

	                    EMFUtils.setAttribute(
	                        packages.get(0),
	                        target,
	                        attribute.getAttName(),
	                        attribute.getOldVal());
	                }
	            }
	        }
	    }


	    if (mutation
	            instanceof TargetReferenceChanged changed) {

	        if (!changed.getObject().isEmpty()) {

	            EObject owner =
	                changed.getObject().get(0);

	            EObject target =
	                ModelManager.getObjectByURIEnding(
	                    mutant,
	                    EcoreUtil.getURI(
	                        owner));

	            if (target != null) {

	                EObject oldTarget =
	                    changed.getOldTo() != null
	                    ? ModelManager.getObject(
	                        mutant,
	                        changed.getOldTo())
	                    : null;

	                EMFUtils.setReference(
	                    packages.get(0),
	                    target,
	                    changed.getRefName(),
	                    oldTarget);
	            }
	        }
	    }
	}
	
	private static String resolveMetamodelPath(
	        String metamodel,
	        Resource seed) {

	    if (metamodel == null
	            || metamodel.isBlank()) {

	        throw new IllegalArgumentException(
	            "Metamodel path must not be null or blank");
	    }

	    String normalized =
	        metamodel.replace(
	            '\\',
	            '/');


	    /*
	     * Important on Windows: also test the native-path
	     * representation.
	     */
	    File direct =
	        new File(
	            normalized);

	    File nativeFile =
	        new File(
	            normalized.replace(
	                '/',
	                File.separatorChar));


	    if (direct.isAbsolute()
	            || nativeFile.isAbsolute()) {

	        return normalized;
	    }


	    String metamodelName =
	        normalized.substring(
	            normalized.lastIndexOf('/') + 1);


	    if (seed == null
	            || seed.getURI() == null
	            || seed.getURI().toFileString() == null) {

	        return metamodelName;
	    }


	    String seedPath =
	        seed.getURI()
	            .toFileString()
	            .replace(
	                '\\',
	                '/');

	    int separator =
	        seedPath.lastIndexOf('/');

	    if (separator < 0) {
	        return metamodelName;
	    }


	    return seedPath.substring(
	        0,
	        separator + 1)
	        + metamodelName;
	}
	
	private static String getFileBaseName(
	        String path) {

	    if (path == null
	            || path.isBlank()) {

	        return "";
	    }

	    String normalized =
	        path.replace('\\', '/');

	    int slash =
	        normalized.lastIndexOf('/');

	    String filename =
	        slash >= 0
	            ? normalized.substring(slash + 1)
	            : normalized;

	    int dot =
	        filename.lastIndexOf('.');

	    return dot > 0
	        ? filename.substring(0, dot)
	        : filename;
	}
	
	public static void validateRegistryMutation(
	        AppMutation mutation) {

	    if (mutation instanceof ObjectRemoved removed
	            && removed.getObject().isEmpty()) {

	        throw new IllegalStateException(
	            "Cannot serialize ObjectRemoved: "
	            + "removed EObject was not preserved");
	    }
	}
	
	/**
	 * Mutant registry generation
	 * (Wodel program with no blocks)
	 * @param metamodel
	 * @param packages
	 * @param registeredPackages
	 * @param seed
	 * @param model
	 * @param rules
	 * @param muts
	 * @param modelFilename
	 * @param mutFilename
	 * @param registry
	 * @param hashsetMutants
	 * @param hashmapModelFilenames
	 * @param n
	 * @param mutPaths
	 * @param hashmapMutVersions
	 * @param project
	 * @return
	 * @throws ModelNotFoundException
	 */
	public boolean registryMutant(String metamodel, List<EPackage> packages, Map<String, EPackage> registeredPackages, Map<String, EPackage> localRegisteredPackages, 
			Resource seed, Resource model, Map<String, List<String>> rules,
			Mutations muts, String modelFilename, String mutFilename, 
			boolean registry, Set<String> hashsetMutants,
			Map<String, String> hashmapModelFilenames,
			int[] n, List<String> mutPaths, Map<String,
			List<String>> hashmapMutVersions, IProject project,
			boolean serialize, IWodelTest test, Map<String, List<String>> classes, Class<?> cls, boolean save) throws MetaModelNotFoundException, ModelNotFoundException {
		boolean isRepeated = false;
		boolean isEquivalent = false;

		/*
		 * Important: true is intentional.
		 *
		 * Some validation paths are conditional. Initialising this
		 * to false would reject mutants when those optional checks
		 * are disabled.
		 */
		boolean isValid = true;

		boolean valid = false;
		
		final String resolvedMetamodel =
			    resolveMetamodelPath(
			        metamodel,
			        seed);

		final IProject wodelProject = test == null ? project : ModelManager.getProject(test.getClass(), project);

		synchronized (EPACKAGE_REGISTRY_LOCK) {
			registerMetamodels(registeredPackages, localRegisteredPackages);
			try {
				valid = validation(wodelProject.getName(), resolvedMetamodel, seed.getURI().toFileString().replace("\\", "/"), cls);
			}
			finally {
				unregisterMetamodels(registeredPackages, localRegisteredPackages);
			}
		}
		if (valid == false) {
			return true;
		}
		if (serialize == false) {
			String className =
				    getFileBaseName(
				        modelFilename);

				String mutantName =
				    getFileBaseName(
				        mutFilename);
				boolean value = false;
			synchronized (EPACKAGE_REGISTRY_LOCK) {
				registerMetamodels(registeredPackages, localRegisteredPackages);
				try {
					value = test.modelToProject(className, model, "", mutantName, wodelProject, null);
				}
				finally {
					unregisterMetamodels(registeredPackages, localRegisteredPackages);
				}
			}
			if (value == false) {
				return true;
			}
			if (value) {
				synchronized (CLASSES_LOCK) {
					if (classes != null && classes.size() > 0) {
						String projectPath = Platform.getLocation().toFile().getPath().replace("\\", "/") + "/" + wodelProject.getName() + "/" + className + "/" + mutantName + "/src/";
						WodelUtils.addPathToClasses(wodelProject.getName(), classes, projectPath);
					}
				}
			}
		}
		else {

	        /*
	         * matchesOCL
	         * save mutant
	         * validation
	         * repeated check
	         * equivalence check
	         * registry generation
	         */

			boolean value = false;
			synchronized (EPACKAGE_REGISTRY_LOCK) {
				registerMetamodels(registeredPackages, localRegisteredPackages);
				try {
					value = matchesOCL(model, rules);
				}
				finally {
					unregisterMetamodels(registeredPackages, localRegisteredPackages);
				}
			}
			if (value == false) {
				isRepeated = true;
				return isRepeated;
			}
			else {
				File outputFolder =
					    new File(
					        hashmapModelFilenames.get(
					            modelFilename));

					if (!outputFolder.exists()
					        && !outputFolder.mkdirs()
					        && !outputFolder.isDirectory()) {

					    throw new IllegalStateException(
					        "Cannot create mutant output directory: "
					        + outputFolder);
					}
				if (save == true) {
					ModelManager.saveOutModel(
						    model,
						    mutFilename);

						if (!new File(mutFilename).isFile()) {

						    return true;
						}
				}
				// VERIFY IF MUTANT IS VALID
				boolean isActive = Platform.getPreferencesService().getBoolean("wodel.dsls.Wodel", "Discard invalid mutants", false, null);
				if (isActive == true) {
					synchronized (EPACKAGE_REGISTRY_LOCK) {
						registerMetamodels(registeredPackages, localRegisteredPackages);
						try {
							isValid = validation(wodelProject.getName(), resolvedMetamodel, seed.getURI().toFileString().replace("\\", "/"), cls);
						}
						finally {
							unregisterMetamodels(registeredPackages, localRegisteredPackages);
						}
					}
					if (isValid == false) {
						IOUtils.deleteFile(mutFilename);
						isRepeated = true;
					}
				}
				if (isValid == true) {
					synchronized (EPACKAGE_REGISTRY_LOCK) {
						registerMetamodels(registeredPackages, localRegisteredPackages);
						try {
							isValid = validate(resolvedMetamodel, seed.getURI().toFileString().replace("\\", "/"), mutFilename.replace("\\", "/"), cls, wodelProject);
						}
						finally {
							unregisterMetamodels(registeredPackages, localRegisteredPackages);
						}
					}
					if (isValid == false) {
						IOUtils.deleteFile(mutFilename);
						isRepeated = true;
					}
				}
				// VERIFY IF MUTANT IS DIFFERENT
				if (isValid == true) {
					synchronized (EPACKAGE_REGISTRY_LOCK) {
						registerMetamodels(registeredPackages, localRegisteredPackages);
						try {
							isRepeated = different(resolvedMetamodel, mutFilename, hashsetMutants, wodelProject, cls);
						}
						finally {
							unregisterMetamodels(registeredPackages, localRegisteredPackages);
						}
					}
					if (isRepeated == true) {
						IOUtils.deleteFile(mutFilename);
						return isRepeated;
					}
				}
				if (isValid == true && isRepeated == false) {
					// VERIFY IF MUTANT IS EQUIVALENT
					List<String> metamodels = new ArrayList<String>();
					metamodels.add(resolvedMetamodel);
					synchronized (EPACKAGE_REGISTRY_LOCK) {
						registerMetamodels(registeredPackages, localRegisteredPackages);
						try {
							isEquivalent = equivalent(metamodels, modelFilename, mutFilename, wodelProject, cls);
						}
						finally {
							unregisterMetamodels(registeredPackages, localRegisteredPackages);
						}
					}
					if (isEquivalent == true) {
						IOUtils.deleteFile(mutFilename);
						isRepeated = true;
						return isRepeated;
					}
				}
				// IF MUTANT IS VALID AND DIFFERENT STORES IT AND PROCEEDS
				if (isValid == true && isRepeated == false && isEquivalent == false) {
					hashsetMutants.add(mutFilename);
					if (registry && muts != null) {

					    /*
					     * Remember the physical mutation versions associated
					     * with this final mutant.
					     *
					     * The helper is null-safe for mutPaths.
					     */
					    rememberMutationVersions(
					        hashmapMutVersions,
					        mutFilename,
					        mutPaths);


					    String registryFilename =
					        buildRegistryFilename(
					            hashmapModelFilenames,
					            null,
					            modelFilename,
					            "",
					            null,
					            mutFilename);


//					    if (muts.getMuts().isEmpty()) {
//
//					        /*
//					         * Preserve the old behaviour: an empty registry can
//					         * still be serialized if registry generation was
//					         * explicitly requested.
//					         */
//					        ModelManager.createModel(
//					            muts,
//					            registryFilename);
//					    }
//					    else {
//
//					        /*
//					         * The helper owns all model-version Resources that it
//					         * loads internally and keeps them alive until the final
//					         * registry has been serialized.
//					         */
//					        writeRegistryWithManagedVersions(
//					            packages,
//					            seed,
//					            model,
//					            muts,
//					            mutFilename,
//					            mutPaths,
//					            registryFilename);
//					    }
					    Mutations registrySnapshot =
					    	    copyMutationsForRegistry(
					    	        muts);

					    	if (registrySnapshot == null) {
					    	    throw new IllegalStateException(
					    	        "Cannot create registry snapshot");
					    	}

					    	if (registrySnapshot.getMuts()
					    	        .isEmpty()) {

					    	    ModelManager.createModel(
					    	        registrySnapshot,
					    	        registryFilename);
					    	}
					    	else {

					    	    writeRegistryWithManagedVersions(
					    	        packages,
					    	        seed,
					    	        model,
					    	        registrySnapshot,
					    	        mutFilename,
					    	        mutPaths,
					    	        registryFilename);
					    	}
					}
				}
				//else {
					// CODE TO DELETE STORED MUTANT VERSIONS
				//}
			}
	    }
		return isRepeated;
	}

	/**
	 * Mutant registry generation
	 * (Wodel program with no blocks)
	 * @param metamodel
	 * @param packages
	 * @param registeredPackages
	 * @param seed
	 * @param model
	 * @param rules
	 * @param muts
	 * @param modelFilename
	 * @param mutFilename
	 * @param registry
	 * @param hashsetMutants
	 * @param hashmapModelFilenames
	 * @param n
	 * @param mutPaths
	 * @param hashmapMutVersions
	 * @param project
	 * @return
	 * @throws ModelNotFoundException
	 */
/*
	public boolean registryMutantStandalone(String metamodel, List<EPackage> packages, Map<String, EPackage> registeredPackages, Map<String, EPackage> localRegisteredPackages, 
			Resource seed, Resource model, Map<String, List<String>> rules,
			Mutations muts, String modelFilename, String mutFilename, 
			boolean registry, Set<String> hashsetMutants,
			Map<String, String> hashmapModelFilenames,
			int[] n, List<String> mutPaths, Map<String,
			List<String>> hashmapMutVersions, String projectName, boolean serialize, IWodelTest test, Map<String, List<String>> classes, Class<?> cls, boolean save) throws MetaModelNotFoundException, ModelNotFoundException {
		boolean isRepeated = false;
		boolean isEquivalent = false;
		boolean isValid = true;
		boolean isSaved = false;
		
		boolean valid = false;
		
		synchronized (EPACKAGE_REGISTRY_LOCK) {
			registerMetamodels(registeredPackages, localRegisteredPackages);
			try {
				metamodel = metamodel.replace("\\", "/");

				String resolvedMetamodel;

				if (new File(metamodel).isAbsolute() || new File(metamodel.replace("/", "\\")).isAbsolute()) {
				    // Absolute Windows path: NEVER prefix it
				    resolvedMetamodel = metamodel;
				}
				else {
					metamodel = metamodel.substring(metamodel.lastIndexOf("/") + 1);

				    String path = seed.getURI().toFileString().replace("\\", "/");

				    path = path.substring(0, path.lastIndexOf("/"));

				    resolvedMetamodel = path + "/" + metamodel;
				}
				valid = validationStandalone(seed);
			}
			finally {
				unregisterMetamodels(registeredPackages, localRegisteredPackages);
			}
		}
		if (valid == false) {
			return true;
		}
		if (serialize == false) {
			String className = modelFilename.replace(".model", "").substring(modelFilename.lastIndexOf(File.separator) + File.separator.length(), modelFilename.lastIndexOf("."));
			String mutantName = mutFilename.substring(mutFilename.lastIndexOf("/") + 1, mutFilename.length()).replace(".model", "");
			boolean value = false;
			synchronized (EPACKAGE_REGISTRY_LOCK) {
				registerMetamodels(registeredPackages, localRegisteredPackages);
				try {
					value = test.modelToProject(className, model, "", mutantName, projectName, null);
				}
				finally {
					unregisterMetamodels(registeredPackages, localRegisteredPackages);
				}
			}
			if (value == false) {
				return true;
			}
			if (value) {
				synchronized (CLASSES_LOCK) {
					if (classes != null && classes.size() > 0) {
						String projectPath = Platform.getLocation().toFile().getPath().replace("\\", "/") + "/" + projectName + "/" + className + "/" + mutantName + "/src/";
						WodelUtils.addPathToClasses(projectName, classes, projectPath);
					}
				}
			}
		}
		else {
			boolean value = false;
			synchronized (EPACKAGE_REGISTRY_LOCK) {
				registerMetamodels(registeredPackages, localRegisteredPackages);
				try {
					value = matchesOCL(model, rules);
				}
				finally {
					unregisterMetamodels(registeredPackages, localRegisteredPackages);
				}
			}
			if (value == false) {
				isRepeated = true;
				return isRepeated;
			}
			else {
				File outputFolder = new File(hashmapModelFilenames.get(modelFilename));
				if (outputFolder.exists() != true) {
					outputFolder.mkdir();
				}
				if (save == true) {
					ModelManager.saveOutModel(
						    model,
						    mutFilename);

						if (!new File(mutFilename).isFile()) {

						    return true;
						}
				}
				// VERIFY IF MUTANT IS VALID
				isValid = true;
				isRepeated = false;
				isEquivalent = false;
				// IF MUTANT IS VALID AND DIFFERENT STORES IT AND PROCEEDS
				if (isValid == true && isRepeated == false && isEquivalent == false) {
					hashsetMutants.add(mutFilename);
					if (registry == true) {
						List<String> mutVersions = null;
						if (hashmapMutVersions.containsKey(mutFilename) == true) {
							mutVersions = hashmapMutVersions.get(mutFilename);
						}
						else {
							mutVersions = new ArrayList<String>();
						}
						mutVersions.addAll(mutPaths);
						hashmapMutVersions.put(mutFilename, mutVersions);
						List<Resource> pastVersions = new ArrayList<Resource>();
						pastVersions.add(seed);
						Resource lastVersion = seed;
						Resource mutant = ModelManager.loadModelNoException(packages, mutFilename);
						for (AppMutation mut : muts.getMuts()) {
							String mutVersion = "";
							if (mut instanceof ObjectCreated) {
								List<EObject> emuts = ((ObjectCreated) mut).getObject();
								if (emuts.size() > 0) {
									EObject emutated = null;
									if (emuts.get(0).eIsProxy()) {
										emutated = EcoreUtil.resolve(emuts.get(0), model);
									}
									else {
										emutated = emuts.get(0);
									}
									EObject object = ModelManager.getObjectByName(mutant, emutated);
									if (object != null) {
										emuts.set(0, object);
										mutVersion = mutFilename;
									}
									else {
										object = ModelManager.getObjectByName(seed, emutated);
										if (object != null) {
											emuts.set(0, object);
											mutVersion = mutFilename;
										}
										else {
											if ((mutPaths != null) && (packages != null)) {
												object = null;
												for (String mutatorPath : mutPaths) {
													Resource mutantvs = ModelManager.loadModelNoException(packages, mutatorPath);
													object = ModelManager.getObject(mutantvs, emutated);
													if (object != null) {
														mutVersion = mutatorPath;
														break;
													}
													try {
														mutantvs.unload();
													} catch (Exception e) {}
												}
												if (object != null) {
													emuts.set(0, object);
												}
											}
										}
									}
								}
							}
							if (mut instanceof ObjectCloned) {
								List<EObject> emuts = ((ObjectCloned) mut).getObject();
								if (emuts.size() > 0) {
									EObject emutated = null;
									if (emuts.get(0).eIsProxy()) {
										emutated = EcoreUtil.resolve(emuts.get(0), model);
									}
									else {
										emutated = emuts.get(0);
									}
									EObject object = ModelManager.getObjectByName(seed, emutated);
									if (object != null) {
										emuts.set(0, object);
										mutVersion = mutFilename;
									}
									else {
										object = ModelManager.getObjectByName(mutant, emutated);
										if (object != null) {
											emuts.set(0, object);
											mutVersion = mutFilename;
										}
										else {
											if ((mutPaths != null) && (packages != null)) {
												object = null;
												for (String mutatorPath : mutPaths) {
													Resource mutantvs = ModelManager.loadModelNoException(packages, mutatorPath);
													object = ModelManager.getObject(mutantvs, emutated);
													if (object != null) {
														mutVersion = mutatorPath;
														break;
													}
													try {
														mutantvs.unload();
													} catch (Exception e) {}
												}
												if (object != null) {
													emuts.set(0, object);
												}
											}
										}
									}
								}
							}
							if (mut instanceof ObjectRemoved) {
								List<EObject> emuts = ((ObjectRemoved) mut).getObject();
								if (emuts.size() > 0) {
									EObject emutated = null;
									if (emuts.get(0).eIsProxy()) {
										emutated = EcoreUtil.resolve(emuts.get(0), seed);
									}
									else {
										emutated = emuts.get(0);
									}
									EObject object = ModelManager.getObjectByName(seed, emutated);
									if (object != null) {
										emuts.set(0, object);
										mutVersion = mutFilename;
									}
									else {
										object = ModelManager.getObjectByName(mutant, emutated);
										if (object != null) {
											emuts.set(0, object);
											mutVersion = mutFilename;
										}
										else {
											if ((mutPaths != null) && (packages != null)) {
												object = null;
												for (String mutatorPath : mutPaths) {
													Resource mutantvs = ModelManager.loadModelNoException(packages, mutatorPath);
													object = ModelManager.getObject(mutantvs, emutated);
													if (object != null) {
														mutVersion = mutatorPath;
														break;
													}
													try {
														mutantvs.unload();
													} catch (Exception e) {}
												}
											}
											if (object != null) {
												emuts.set(0, object);
											}
										}
									}
								}
							}
							if (mut instanceof InformationChanged) {
								EObject emutated = ((InformationChanged) mut).getObject();
								EObject object = ModelManager.getObjectByName(seed, emutated);
								if (object != null) {
									((InformationChanged) mut).setObject(object);
								}
								for (ReferenceChanged mutRef : ((InformationChanged) mut).getRefChanges()) {
									if (mutRef instanceof ReferenceChanged) {
										EObject emutatedFrom = mutRef.getFrom();
										if (emutatedFrom != null) {
											EObject objectFrom =  ModelManager.getObjectByName(mutant, emutatedFrom);
											if (objectFrom != null) {
												mutRef.setFrom(objectFrom);
											}
											else {
												objectFrom =  ModelManager.getObjectByName(seed, emutatedFrom);
												if (objectFrom != null) {
													mutRef.setFrom(objectFrom);
												}
											}
										}
										EObject emutatedMutantFrom = mutRef.getMutantFrom();
										if (emutatedMutantFrom != null) {
											EObject objectMutantFrom =  ModelManager.getObjectByName(mutant, emutatedMutantFrom);
											if (objectMutantFrom != null) {
												mutRef.setMutantFrom(objectMutantFrom);
											}
											else {
												objectMutantFrom =  ModelManager.getObjectByName(seed, emutatedMutantFrom);
												if (objectMutantFrom != null) {
													mutRef.setMutantFrom(objectMutantFrom);
												}
											}
										}
										EObject emutatedTo = mutRef.getTo();
										if (emutatedTo != null) {
											EObject objectTo =  ModelManager.getObjectByPartialID(seed, EcoreUtil.getIdentification(emutatedTo));
											if (objectTo != null) {
												mutRef.setTo(objectTo);
											}
										}
										EObject emutatedMutantTo = mutRef.getMutantTo();
										if (emutatedMutantTo != null) {
											EObject objectMutantTo =  ModelManager.getObjectByPartialID(mutant, EcoreUtil.getIdentification(emutatedMutantTo));
											if (objectMutantTo != null) {
												mutRef.setMutantTo(objectMutantTo);
											}
										}
										if (mutRef instanceof ReferenceSwap) {
											EObject emutatedOtherFrom = ((ReferenceSwap) mutRef).getOtherFrom();
											if (emutatedOtherFrom != null) {
												EObject objectOtherFrom = ModelManager.getObjectByPartialID(seed, EcoreUtil.getIdentification(emutatedOtherFrom));
												if (objectOtherFrom != null) {
													((ReferenceSwap) mutRef).setOtherFrom(objectOtherFrom);
												}
											}
											EObject emutatedOtherTo = ((ReferenceSwap) mutRef).getOtherTo();
											if (emutatedOtherTo != null) {
												EObject objectOtherTo = ModelManager.getObjectByPartialID(seed, EcoreUtil.getIdentification(emutatedOtherTo));
												if (objectOtherTo != null) {
													((ReferenceSwap) mutRef).setOtherTo(objectOtherTo);
												}
											}
										}
										List<EObject> emutatedObjects = new ArrayList<EObject>();
										for (EObject emutatedOb : mutRef.getObject()) {
											EObject ob = ModelManager.getObjectByName(seed, emutatedOb);
											if (ob != null) {
												emutatedObjects.add(ob);
											}
											else {
												emutatedObjects.add(emutatedOb);
											}
										}
										mutRef.getObject().clear();
										mutRef.getObject().addAll(emutatedObjects);
										List<EObject> emutatedMutantObjects = new ArrayList<EObject>();
										for (EObject emutatedMutantOb : mutRef.getMutantObject()) {
											EObject ob = ModelManager.getObjectByName(mutant, emutatedMutantOb);
											if (ob != null) {
												emutatedMutantObjects.add(ob);
											}
											else {
												emutatedMutantObjects.add(emutatedMutantOb);
											}
										}
										mutRef.getMutantObject().clear();
										mutRef.getMutantObject().addAll(emutatedMutantObjects);
									}
								}
							}
							if (mut instanceof ObjectRetyped) {
								List<EObject> emuts = ((ObjectRetyped) mut).getObject();
								if (emuts.size() > 0) {
									EObject emutated = null;
									if (emuts.get(0).eIsProxy()) {
										emutated = EcoreUtil.resolve(emuts.get(0), seed);
									}
									else {
										emutated = emuts.get(0);
									}
									EObject object = ModelManager.getObjectByName(seed, emutated);
									if (object != null) {
										emuts.set(0, object);
										mutVersion = mutFilename;
									}
									else {
										object = ModelManager.getObject(mutant, emutated);
										if (object != null) {
											emuts.set(0, object);
											mutVersion = mutFilename;
										}
										else {
											if ((mutPaths != null) && (packages != null)) {
												object = null;
												for (String mutatorPath : mutPaths) {
													Resource mutantvs = ModelManager.loadModelNoException(packages, mutatorPath);
													object = ModelManager.getObject(mutantvs, emutated);
													if (object != null) {
														mutVersion = mutatorPath;
														break;
													}
													try {
														mutantvs.unload();
													} catch (Exception e) {}
												}
												if (object != null) {
													emuts.set(0, object);
												}
											}
										}
									}
								}
							}
							if (mutVersion.length() > 0) {
								Resource activeVersion = ModelManager.loadModelNoException(packages, mutVersion);
								createMutantVersionRegistry(packages, pastVersions, activeVersion, mutVersion, mut);
								pastVersions.add(activeVersion);
								lastVersion = activeVersion;
							}
						}
						try {
							lastVersion.unload();
						} catch (Exception e) {}
						File registryFolder = new File(hashmapModelFilenames.get(modelFilename) + "/registry");
						if (registryFolder.exists() != true) {
							registryFolder.mkdir();
						}
						int mutIndex = Integer.parseInt(mutFilename.substring(mutFilename.lastIndexOf("Output") + "Output".length(), mutFilename.indexOf(".model")));
						String registryFilename = hashmapModelFilenames.get(modelFilename) + "/registry/" + "Output" + mutIndex + "Registry.model";
						ModelManager.createModel(muts, registryFilename);
					}
				}
				else {
					// CODE TO DELETE STORED MUTANT VERSIONS
				}
			}
		}
		return isRepeated;
	}
*/
	/**
	 * Mutant registry generation
	 * (standalone Wodel program with no blocks)
	 *
	 * @param metamodel
	 *            Metamodel path. Retained for API compatibility with the
	 *            non-standalone registry methods.
	 * @param packages
	 *            Domain metamodel packages.
	 * @param registeredPackages
	 *            Globally registered EPackages.
	 * @param localRegisteredPackages
	 *            Locally registered EPackages.
	 * @param seed
	 *            Original seed model. This method does NOT own this Resource.
	 * @param model
	 *            Generated mutant model. This method does NOT own this Resource.
	 * @param rules
	 *            OCL constraints to check.
	 * @param muts
	 *            Applied-mutation registry.
	 * @param modelFilename
	 *            Seed model filename.
	 * @param mutFilename
	 *            Generated mutant filename.
	 * @param registry
	 *            Whether mutation registry generation is enabled.
	 * @param hashsetMutants
	 *            Set of accepted mutant filenames.
	 * @param hashmapModelFilenames
	 *            Mapping from seed model names to output directories.
	 * @param n
	 *            Mutant index holder. Retained for API compatibility.
	 * @param mutPaths
	 *            Intermediate mutation-version paths.
	 * @param hashmapMutVersions
	 *            Mapping from final mutant to intermediate versions.
	 * @param projectName
	 *            Standalone project name.
	 * @param serialize
	 *            Whether models are serialized to disk.
	 * @param test
	 *            Wodel-Test integration.
	 * @param classes
	 *            Generated classes by project.
	 * @param cls
	 *            Generated standalone mutator class.
	 * @param save
	 *            Whether the final mutant has to be written to disk.
	 *
	 * @return true if the mutant must be discarded; false otherwise.
	 *
	 * @throws MetaModelNotFoundException
	 * @throws ModelNotFoundException
	 */
	public boolean registryMutantStandalone(
	        String metamodel,
	        List<EPackage> packages,
	        Map<String, EPackage> registeredPackages,
	        Map<String, EPackage> localRegisteredPackages,
	        Resource seed,
	        Resource model,
	        Map<String, List<String>> rules,
	        Mutations muts,
	        String modelFilename,
	        String mutFilename,
	        boolean registry,
	        Set<String> hashsetMutants,
	        Map<String, String> hashmapModelFilenames,
	        int[] n,
	        List<String> mutPaths,
	        Map<String, List<String>> hashmapMutVersions,
	        String projectName,
	        boolean serialize,
	        IWodelTest test,
	        Map<String, List<String>> classes,
	        Class<?> cls,
	        boolean save)
	        throws MetaModelNotFoundException,
	               ModelNotFoundException {

	    /*
	     * ------------------------------------------------------------------
	     * 1. Validate the seed model.
	     *
	     * Standalone validation works directly on the already-loaded seed
	     * Resource, so resolving the textual metamodel path is unnecessary
	     * here.
	     * ------------------------------------------------------------------
	     */

	    boolean valid;

	    synchronized (EPACKAGE_REGISTRY_LOCK) {

	        registerMetamodels(
	            registeredPackages,
	            localRegisteredPackages);

	        try {

	            valid =
	                validationStandalone(
	                    seed);
	        }
	        finally {

	            unregisterMetamodels(
	                registeredPackages,
	                localRegisteredPackages);
	        }
	    }

	    if (!valid) {
	        return true;
	    }


	    /*
	     * ------------------------------------------------------------------
	     * 2. Non-serialized Wodel-Test path.
	     * ------------------------------------------------------------------
	     */

	    if (!serialize) {

	        String className =
	            getFileBaseName(
	                modelFilename);

	        String mutantName =
	            getFileBaseName(
	                mutFilename);

	        boolean generated;

	        synchronized (EPACKAGE_REGISTRY_LOCK) {

	            registerMetamodels(
	                registeredPackages,
	                localRegisteredPackages);

	            try {

	                generated =
	                    test.modelToProject(
	                        className,
	                        model,
	                        "",
	                        mutantName,
	                        projectName,
	                        null);
	            }
	            finally {

	                unregisterMetamodels(
	                    registeredPackages,
	                    localRegisteredPackages);
	            }
	        }

	        if (!generated) {
	            return true;
	        }


	        if (classes != null
	                && !classes.isEmpty()) {

	            String projectPath =
	                Platform.getLocation()
	                    .toFile()
	                    .getPath()
	                    .replace('\\', '/')
	                + "/"
	                + projectName
	                + "/"
	                + className
	                + "/"
	                + mutantName
	                + "/src/";

	            synchronized (CLASSES_LOCK) {

	                WodelUtils.addPathToClasses(
	                    projectName,
	                    classes,
	                    projectPath);
	            }
	        }

	        return false;
	    }


	    /*
	     * ------------------------------------------------------------------
	     * 3. Check Wodel/OCL constraints.
	     * ------------------------------------------------------------------
	     */

	    boolean matches;

	    synchronized (EPACKAGE_REGISTRY_LOCK) {

	        registerMetamodels(
	            registeredPackages,
	            localRegisteredPackages);

	        try {

	            matches =
	                matchesOCL(
	                    model,
	                    rules);
	        }
	        finally {

	            unregisterMetamodels(
	                registeredPackages,
	                localRegisteredPackages);
	        }
	    }

	    if (!matches) {
	        return true;
	    }


	    /*
	     * ------------------------------------------------------------------
	     * 4. Ensure the output folder exists.
	     * ------------------------------------------------------------------
	     */

	    String outputPath =
	        hashmapModelFilenames.get(
	            modelFilename);

	    if (outputPath == null
	            || outputPath.isBlank()) {

	        throw new IllegalStateException(
	            "No output folder is registered for model: "
	            + modelFilename);
	    }

	    File outputFolder =
	        new File(
	            outputPath);

	    if (!outputFolder.exists()
	            && !outputFolder.mkdirs()
	            && !outputFolder.isDirectory()) {

	        throw new IllegalStateException(
	            "Cannot create mutant output directory: "
	            + outputFolder);
	    }


	    /*
	     * ------------------------------------------------------------------
	     * 5. Serialize the mutant if requested.
	     *
	     * IMPORTANT:
	     * Neither model nor seed is unloaded here. They are caller-owned.
	     * ------------------------------------------------------------------
	     */

	    if (save) {

	        ModelManager.saveOutModel(
	            model,
	            mutFilename);

	        if (!new File(mutFilename).isFile()) {
	            return true;
	        }
	    }
	    else {

	        /*
	         * All subsequent registry processing is file-based.
	         * Therefore save == false is meaningful only if the mutant has
	         * already been serialized by the caller.
	         */
	        if (registry
	                && !new File(mutFilename).isFile()) {

	            throw new IllegalStateException(
	                "Registry generation requires an existing mutant "
	                + "file when save == false: "
	                + mutFilename);
	        }
	    }


	    /*
	     * ------------------------------------------------------------------
	     * 6. Accept the mutant.
	     *
	     * Unlike registryMutant(...), the standalone implementation has no
	     * project-based validity/difference/equivalence pipeline here.
	     * ------------------------------------------------------------------
	     */

	    hashsetMutants.add(
	        mutFilename);


	    /*
	     * ------------------------------------------------------------------
	     * 7. Generate the applied-mutation registry.
	     *
	     * writeRegistryWithManagedVersions(...) owns ONLY Resources that it
	     * loads internally. It keeps them alive until createModel(...) has
	     * serialized all EObject references, and disposes them afterwards.
	     * ------------------------------------------------------------------
	     */

	    if (registry
	            && muts != null) {

	        rememberMutationVersions(
	            hashmapMutVersions,
	            mutFilename,
	            mutPaths);


	        String registryFilename =
	            buildRegistryFilename(
	                hashmapModelFilenames,
	                null,
	                modelFilename,
	                "",
	                null,
	                mutFilename);


//	        if (muts.getMuts().isEmpty()) {
//
//	            /*
//	             * Preserve the previous behaviour for an explicitly
//	             * requested but empty applied-mutation registry.
//	             */
//	            ModelManager.createModel(
//	                muts,
//	                registryFilename);
//	        }
//	        else {
//
//	            writeRegistryWithManagedVersions(
//	                packages,
//	                seed,
//	                model,
//	                muts,
//	                mutFilename,
//	                mutPaths,
//	                registryFilename);
//	        }
	        
	        Mutations registrySnapshot =
	        	    copyMutationsForRegistry(
	        	        muts);

	        	if (registrySnapshot == null) {
	        	    throw new IllegalStateException(
	        	        "Cannot create registry snapshot");
	        	}

	        	if (registrySnapshot.getMuts()
	        	        .isEmpty()) {

	        	    ModelManager.createModel(
	        	        registrySnapshot,
	        	        registryFilename);
	        	}
	        	else {

	        	    writeRegistryWithManagedVersions(
	        	        packages,
	        	        seed,
	        	        model,
	        	        registrySnapshot,
	        	        mutFilename,
	        	        mutPaths,
	        	        registryFilename);
	        	}
	    }


	    return false;
	}

	/**
	 * Mutant registry generation
	 * (Wodel program with blocks)
	 * @param metamodel
	 * @param packages
	 * @param seed
	 * @param model
	 * @param rules
	 * @param muts
	 * @param modelFilename
	 * @param mutFilename
	 * @param registry
	 * @param hashsetMutantsBlock
	 * @param hashmapModelFilenames
	 * @param hashmapModelFolders
	 * @param block
	 * @param fromBlocks
	 * @param n
	 * @param mutPaths
	 * @param hashmapMutVersions
	 * @param project
	 * @return
	 * @throws ModelNotFoundException
	 * @throws ReferenceNonExistingException 
	 * @throws IOException 
	 */
/*
	public boolean registryMutantWithBlocks(String metamodel, List<EPackage> packages,
			Map<String, EPackage> registeredPackages, Map<String, EPackage> localRegisteredPackages, 
			Resource seed, Resource model, Map<String, List<String>> rules,
			Mutations muts, String modelFilename, String mutFilename, 
			boolean registry, Set<String> hashsetMutantsBlock,
			Map<String, String> hashmapModelFilenames,
			Map<String, String> hashmapModelFolders, String block,
			List<String> fromBlocks, int[] n, List<String> mutPaths,
			Map<String, List<String>> hashmapMutVersions, IProject project,
			boolean serialize, IWodelTest test, Map<String, List<String>> classes, Class<?> cls, boolean save, boolean reverse) throws MetaModelNotFoundException, ModelNotFoundException, ReferenceNonExistingException, IOException {
		boolean isRepeated = false;
		boolean isEquivalent = false;
		boolean isValid = true;
		boolean isSaved = false;
		
		boolean valid = false;
		
		synchronized (EPACKAGE_REGISTRY_LOCK) {
			registerMetamodels(registeredPackages, localRegisteredPackages);
			try {
				metamodel = metamodel.replace("\\", "/");

				String resolvedMetamodel;

				if (new File(metamodel).isAbsolute() || new File(metamodel.replace("/", "\\")).isAbsolute()) {
				    // Absolute Windows path: NEVER prefix it
				    resolvedMetamodel = metamodel;
				}
				else {
					metamodel = metamodel.substring(metamodel.lastIndexOf("/") + 1);

				    String path = seed.getURI().toFileString().replace("\\", "/");

				    path = path.substring(0, path.lastIndexOf("/"));

				    resolvedMetamodel = path + "/" + metamodel;
				}
				valid = validation(project.getName(), resolvedMetamodel, seed.getURI().toFileString().replace("\\", "/"), cls);
			}
			finally {
				unregisterMetamodels(registeredPackages, localRegisteredPackages);
			}
		}
		if (valid == false) {
			return true;
		}
		if (serialize == false) {
			String className = modelFilename.replace(".model", "").substring(modelFilename.lastIndexOf(File.separator) + File.separator.length(), modelFilename.lastIndexOf("."));
			String mutantName = mutFilename.substring(mutFilename.lastIndexOf("/") + 1, mutFilename.length()).replace(".model", "");
			boolean value = false;
			synchronized (EPACKAGE_REGISTRY_LOCK) {
				registerMetamodels(registeredPackages, localRegisteredPackages);
				try {
					value = test.modelToProject(className, model, block, mutantName, project, null);
				}
				finally {
					unregisterMetamodels(registeredPackages, localRegisteredPackages);
				}
			}
			if (value == false) {
				return true;
			}
			if (value) {
				synchronized (CLASSES_LOCK) {
					if (classes != null && classes.size() > 0) {
						String projectPath = Platform.getLocation().toFile().getPath().replace("\\", "/") + "/" + project.getName() + "/" + className + "/" + block + "/" + mutantName + "/src/";
						WodelUtils.addPathToClasses(project.getName(), classes, projectPath);
					}
				}
			}
		}
		else {
			boolean value = false;
			synchronized (EPACKAGE_REGISTRY_LOCK) {
				registerMetamodels(registeredPackages, localRegisteredPackages);
				try {
					value = matchesOCL(model, rules);
				}
				finally {
					unregisterMetamodels(registeredPackages, localRegisteredPackages);
				}
			}
			if (value == false) {
				isRepeated = true;
				return isRepeated;
			}
			else {
				File outputFolder = new File(hashmapModelFilenames.get(modelFilename));
				if (outputFolder.exists() != true) {
					outputFolder.mkdir();
				}
				if (save == true) {
					ModelManager.saveOutModel(model, mutFilename);
					if (new File(mutFilename).exists() == true) {
						isSaved = true;
						//Frees memory
						try {
							model.unload();
						} catch (Exception e) {}
					}
					else {
						isRepeated = true;
						try {
							model.unload();
						} catch (Exception e) {}
						return isRepeated;
					}
				}
				// VERIFY IF MUTANT IS VALID
				boolean isActive = Platform.getPreferencesService().getBoolean("wodel.dsls.Wodel", "Discard invalid mutants", false, null);
				if (isActive == true) {
					synchronized (EPACKAGE_REGISTRY_LOCK) {
						registerMetamodels(registeredPackages, localRegisteredPackages);
						try {
							metamodel = metamodel.replace("\\", "/");

							String resolvedMetamodel;

							if (new File(metamodel).isAbsolute() || new File(metamodel.replace("/", "\\")).isAbsolute()) {
							    // Absolute Windows path: NEVER prefix it
							    resolvedMetamodel = metamodel;
							}
							else {
								metamodel = metamodel.substring(metamodel.lastIndexOf("/") + 1);

							    String path = seed.getURI().toFileString().replace("\\", "/");

							    path = path.substring(0, path.lastIndexOf("/"));

							    resolvedMetamodel = path + "/" + metamodel;
							}
							isValid = validation(project.getName(), resolvedMetamodel, seed.getURI().toFileString().replace("\\", "/"), cls);
						}
						finally {
							unregisterMetamodels(registeredPackages, localRegisteredPackages);
						}
					}
					if (isValid == false) {
						IOUtils.deleteFile(mutFilename);
						isRepeated = true;
					}
				}
				if (isValid == true) {
					synchronized (EPACKAGE_REGISTRY_LOCK) {
						registerMetamodels(registeredPackages, localRegisteredPackages);
						try {
							metamodel = metamodel.replace("\\", "/");

							String resolvedMetamodel;

							if (new File(metamodel).isAbsolute() || new File(metamodel.replace("/", "\\")).isAbsolute()) {
							    // Absolute Windows path: NEVER prefix it
							    resolvedMetamodel = metamodel;
							}
							else {
								metamodel = metamodel.substring(metamodel.lastIndexOf("/") + 1);

							    String path = seed.getURI().toFileString().replace("\\", "/");

							    path = path.substring(0, path.lastIndexOf("/"));

							    resolvedMetamodel = path + "/" + metamodel;
							}
							isValid = validate(resolvedMetamodel, seed.getURI().toFileString(), mutFilename, cls, project);
						}
						finally {
							unregisterMetamodels(registeredPackages, localRegisteredPackages);
						}
					}
					if (isValid == false) {
						IOUtils.deleteFile(mutFilename);
						isRepeated = true;
					}
				}
				// VERIFY IF MUTANT IS DIFFERENT
				if (isValid == true) {
					synchronized (EPACKAGE_REGISTRY_LOCK) {
						registerMetamodels(registeredPackages, localRegisteredPackages);
						try {
							metamodel = metamodel.replace("\\", "/");

							String resolvedMetamodel;

							if (new File(metamodel).isAbsolute() || new File(metamodel.replace("/", "\\")).isAbsolute()) {
							    // Absolute Windows path: NEVER prefix it
							    resolvedMetamodel = metamodel;
							}
							else {
								metamodel = metamodel.substring(metamodel.lastIndexOf("/") + 1);

							    String path = seed.getURI().toFileString().replace("\\", "/");

							    path = path.substring(0, path.lastIndexOf("/"));

							    resolvedMetamodel = path + "/" + metamodel;
							}
							isRepeated = different(resolvedMetamodel, mutFilename, hashsetMutantsBlock, project, cls);
						}
						finally {
							unregisterMetamodels(registeredPackages, localRegisteredPackages);
						}
					}
					if (isRepeated == true) {
						IOUtils.deleteFile(mutFilename);
						return isRepeated;
					}
				}
				if (isValid == true && isRepeated == false) {
					// VERIFY IF MUTANT IS EQUIVALENT
					List<String> metamodels = new ArrayList<String>();
					String resolvedMetamodel;

					if (new File(metamodel).isAbsolute() || new File(metamodel.replace("/", "\\")).isAbsolute()) {
					    // Absolute Windows path: NEVER prefix it
					    resolvedMetamodel = metamodel;
					}
					else {
						metamodel = metamodel.substring(metamodel.lastIndexOf("/") + 1);

					    String path = seed.getURI().toFileString().replace("\\", "/");

					    path = path.substring(0, path.lastIndexOf("/"));

					    resolvedMetamodel = path + "/" + metamodel;
					}
					metamodels.add(resolvedMetamodel);
					synchronized (EPACKAGE_REGISTRY_LOCK) {
						registerMetamodels(registeredPackages, localRegisteredPackages);
						try {
							isEquivalent = equivalent(metamodels, modelFilename, mutFilename, project, cls);
						}
						finally {
							unregisterMetamodels(registeredPackages, localRegisteredPackages);
						}
					}
					if (isEquivalent == true) {
						IOUtils.deleteFile(mutFilename);
						isRepeated = true;
						return isRepeated;
					}
				}

				// IF MUTANT IS VALID AND DIFFERENT STORES IT AND PROCEEDS
				if (isValid == true && isRepeated == false && isEquivalent == false) {
					hashsetMutantsBlock.add(mutFilename);
					if (registry == true) {
						List<String> mutVersions = null;
						if (hashmapMutVersions.containsKey(mutFilename) == true) {
							mutVersions = hashmapMutVersions.get(mutFilename);
						}
						else {
							mutVersions = new ArrayList<String>();
						}
						mutVersions.addAll(mutPaths);
						hashmapMutVersions.put(mutFilename, mutVersions);
						List<Resource> pastVersions = new ArrayList<Resource>();
						pastVersions.add(seed);
						Resource lastVersion = seed;
						Resource mutant = ModelManager.loadModel(packages, mutFilename);
						for (AppMutation mut : muts.getMuts()) {
							String mutVersion = "";
							if (mut instanceof ObjectCreated) {
								List<EObject> emuts = ((ObjectCreated) mut).getObject();
								if (emuts.size() > 0) {
									EObject emutated = null;
									if (emuts.get(0).eIsProxy()) {
										emutated = EcoreUtil.resolve(emuts.get(0), model);
									}
									else {
										emutated = emuts.get(0);
									}
									EObject object = ModelManager.getObjectByName(mutant, emutated);
									if (object != null) {
										emuts.set(0, object);
										mutVersion = mutFilename;
									}
									else {
										object = ModelManager.getObjectByName(seed, emutated);
										if (object != null) {
											emuts.set(0, object);
											mutVersion = mutFilename;
										}
										else {
											if ((mutPaths != null) && (packages != null)) {
												object = null;
												for (String mutatorPath : mutPaths) {
													Resource mutantvs = ModelManager.loadModel(packages, mutatorPath);
													object = ModelManager.getObject(mutantvs, emutated);
													if (object != null) {
														mutVersion = mutatorPath;
														break;
													}
													try {
														mutantvs.unload();
													} catch (Exception e) {}
												}
												if (object != null) {
													emuts.set(0, object);
												}
											}
										}
									}
								}
							}
							if (mut instanceof ObjectCloned) {
								List<EObject> emuts = ((ObjectCloned) mut).getObject();
								if (emuts.size() > 0) {
									EObject emutated = null;
									if (emuts.get(0).eIsProxy()) {
										emutated = EcoreUtil.resolve(emuts.get(0), model);
									}
									else {
										emutated = emuts.get(0);
									}
									EObject object = ModelManager.getObjectByName(seed, emutated);
									if (object != null) {
										emuts.set(0, object);
										mutVersion = mutFilename;
									}
									else {
										object = ModelManager.getObjectByName(mutant, emutated);
										if (object != null) {
											emuts.set(0, object);
											mutVersion = mutFilename;
										}
										else {
											if ((mutPaths != null) && (packages != null)) {
												object = null;
												for (String mutatorPath : mutPaths) {
													Resource mutantvs = ModelManager.loadModel(packages, mutatorPath);
													object = ModelManager.getObject(mutantvs, emutated);
													if (object != null) {
														mutVersion = mutatorPath;
														break;
													}
													try {
														mutantvs.unload();
													} catch (Exception e) {}
												}
												if (object != null) {
													emuts.set(0, object);
												}
											}
										}
									}
								}
							}
							if (mut instanceof ObjectRemoved) {
								List<EObject> emuts = ((ObjectRemoved) mut).getObject();
								if (emuts.size() > 0) {
									EObject emutated = null;
									if (emuts.get(0).eIsProxy()) {
										emutated = EcoreUtil.resolve(emuts.get(0), seed);
									}
									else {
										emutated = emuts.get(0);
									}
									EObject object = ModelManager.getObjectByName(seed, emutated);
									if (object != null) {
										emuts.set(0, object);
										mutVersion = mutFilename;
									}
									else {
										object = ModelManager.getObjectByName(mutant, emutated);
										if (object != null) {
											emuts.set(0, object);
											mutVersion = mutFilename;
										}
										else {
											if ((mutPaths != null) && (packages != null)) {
												object = null;
												for (String mutatorPath : mutPaths) {
													Resource mutantvs = ModelManager.loadModel(packages, mutatorPath);
													object = ModelManager.getObject(mutantvs, emutated);
													if (object != null) {
														mutVersion = mutatorPath;
														break;
													}
													try {
														mutantvs.unload();
													} catch (Exception e) {}
												}
											}
											if (object != null) {
												emuts.set(0, object);
											}
										}
									}
								}
							}
							if (mut instanceof InformationChanged) {
								EObject emutated = ((InformationChanged) mut).getObject();
								EObject object = ModelManager.getObjectByName(seed, emutated);
								if (object != null) {
									((InformationChanged) mut).setObject(object);
								}
								for (ReferenceChanged mutRef : ((InformationChanged) mut).getRefChanges()) {
									if (mutRef instanceof ReferenceChanged) {
										EObject emutatedFrom = mutRef.getFrom();
										if (emutatedFrom != null) {
											EObject objectFrom =  ModelManager.getObjectByName(mutant, emutatedFrom);
											if (objectFrom != null) {
												mutRef.setFrom(objectFrom);
											}
											else {
												objectFrom =  ModelManager.getObjectByName(seed, emutatedFrom);
												if (objectFrom != null) {
													mutRef.setFrom(objectFrom);
												}
											}
										}
										EObject emutatedMutantFrom = mutRef.getMutantFrom();
										if (emutatedMutantFrom != null) {
											EObject objectMutantFrom =  ModelManager.getObjectByName(mutant, emutatedMutantFrom);
											if (objectMutantFrom != null) {
												mutRef.setMutantFrom(objectMutantFrom);
											}
											else {
												objectMutantFrom =  ModelManager.getObjectByName(seed, emutatedMutantFrom);
												if (objectMutantFrom != null) {
													mutRef.setMutantFrom(objectMutantFrom);
												}
											}
										}
										EObject emutatedTo = mutRef.getTo();
										if (emutatedTo != null) {
											EObject objectTo =  ModelManager.getObjectByPartialID(seed, EcoreUtil.getIdentification(emutatedTo));
											if (objectTo != null) {
												mutRef.setTo(objectTo);
											}
										}
										EObject emutatedMutantTo = mutRef.getMutantTo();
										if (emutatedMutantTo != null) {
											EObject objectMutantTo =  ModelManager.getObjectByName(mutant, emutatedMutantTo);
											if (objectMutantTo != null) {
												mutRef.setMutantTo(objectMutantTo);
											}
										}
										if (mutRef instanceof ReferenceSwap) {
											EObject emutatedOtherFrom = ((ReferenceSwap) mutRef).getOtherFrom();
											if (emutatedOtherFrom != null) {
												EObject objectOtherFrom = ModelManager.getObjectByPartialID(seed, EcoreUtil.getIdentification(emutatedOtherFrom));
												if (objectOtherFrom != null) {
													((ReferenceSwap) mutRef).setOtherFrom(objectOtherFrom);
												}
											}
											EObject emutatedOtherTo = ((ReferenceSwap) mutRef).getOtherTo();
											if (emutatedOtherTo != null) {
												EObject objectOtherTo = ModelManager.getObjectByPartialID(seed, EcoreUtil.getIdentification(emutatedOtherTo));
												if (objectOtherTo != null) {
													((ReferenceSwap) mutRef).setOtherTo(objectOtherTo);
												}
											}
										}
										List<EObject> emutatedObjects = new ArrayList<EObject>();
										for (EObject emutatedOb : mutRef.getObject()) {
											EObject ob = ModelManager.getObjectByName(seed, emutatedOb);
											if (ob != null) {
												emutatedObjects.add(ob);
											}
											else {
												emutatedObjects.add(emutatedOb);
											}
										}
										mutRef.getObject().clear();
										mutRef.getObject().addAll(emutatedObjects);
										List<EObject> emutatedMutantObjects = new ArrayList<EObject>();
										for (EObject emutatedMutantOb : mutRef.getMutantObject()) {
											EObject ob = ModelManager.getObjectByName(mutant, emutatedMutantOb);
											if (ob != null) {
												emutatedMutantObjects.add(ob);
											}
											else {
												emutatedMutantObjects.add(emutatedMutantOb);
											}
										}
										mutRef.getMutantObject().clear();
										mutRef.getMutantObject().addAll(emutatedMutantObjects);
									}
								}
							}
							if (mut instanceof ObjectRetyped) {
								List<EObject> emuts = ((ObjectRetyped) mut).getObject();
								if (emuts.size() > 0) {
									EObject emutated = null;
									if (emuts.get(0).eIsProxy()) {
										emutated = EcoreUtil.resolve(emuts.get(0), seed);
									}
									else {
										emutated = emuts.get(0);
									}
									EObject object = ModelManager.getObjectByName(seed, emutated);
									if (object != null) {
										emuts.set(0, object);
										mutVersion = mutFilename;
									}
									else {
										object = ModelManager.getObject(mutant, emutated);
										if (object != null) {
											emuts.set(0, object);
											mutVersion = mutFilename;
										}
										else {
											if ((mutPaths != null) && (packages != null)) {
												object = null;
												for (String mutatorPath : mutPaths) {
													Resource mutantvs = ModelManager.loadModel(packages, mutatorPath);
													object = ModelManager.getObject(mutantvs, emutated);
													if (object != null) {
														mutVersion = mutatorPath;
														break;
													}
													try {
														mutantvs.unload();
													} catch (Exception e) {}
												}
												if (object != null) {
													emuts.set(0, object);
												}
											}
										}
									}
								}
							}
							if (mutVersion.length() > 0) {
								Resource activeVersion = ModelManager.loadModel(packages, mutVersion);
								createMutantVersionRegistry(packages, pastVersions, activeVersion, mutVersion, mut);
								pastVersions.add(activeVersion);
								lastVersion = activeVersion;
							}
						}
						try {
							lastVersion.unload();
						} catch (Exception e) {}
						File registryFolder = null;
						if (fromBlocks.size() == 0) {
							registryFolder = new File(
									hashmapModelFilenames.get(modelFilename) + "/" + block + "/registry");
						} else {
							registryFolder = new File(hashmapModelFilenames.get(modelFilename) + "/" + block + '/' + hashmapModelFolders.get(modelFilename) + "/registry");
						}
						if (registryFolder.exists() != true) {
							registryFolder.mkdir();
						}
						String registryFilename = null;
						int mutIndex = Integer.parseInt(mutFilename.substring(mutFilename.lastIndexOf("Output") + "Output".length(), mutFilename.indexOf(".model")));
						if (fromBlocks.size() == 0) {
							registryFilename = hashmapModelFilenames.get(modelFilename)	+ "/" + block + "/registry/" + "Output" + mutIndex + "Registry.model";
						} else {
							registryFilename = hashmapModelFilenames.get(modelFilename) + "/" + block + '/'	+ hashmapModelFolders.get(modelFilename) + "/registry/" + "Output" + mutIndex + "Registry.model";
						}
						ModelManager.createModel(muts, registryFilename);

						if (reverse == true && save == true) {
							List<EPackage> registryPackages = new ArrayList<EPackage>();
							if (muts.getMuts().size() > 0) {
								registryPackages.add(muts.getMuts().get(0).eClass().getEPackage());
								Resource currentRegistry = ModelManager.loadModel(registryPackages, registryFilename);
								List<EObject> mutations = MutatorUtils.getMutations(ModelManager.getObjects(currentRegistry));
								for (EObject mutation : mutations) {
									String text = "";
									List<EClass> superTypes = mutation.eClass().getEAllSuperTypes();
									boolean flag = false;
									for (EClass cl : superTypes) {
										if (cl.getName().equals("AppMutation")) {
											flag = true;
											break;
										}
									}
									if (flag == true) {
										if (mutation instanceof InformationChanged) {
											InformationChanged modify = (InformationChanged) mutation;
											EObject modifiedObject = ModelManager.getObjectByURIEnding(mutant, EcoreUtil.getURI(modify.getObject())); 
											List<AttributeChanged> attChanges = modify.getAttChanges();
											for (AttributeChanged attChange : attChanges) {
												EMFUtils.setAttribute(packages.get(0), modifiedObject, attChange.getAttName(), attChange.getOldVal());
											}
										}
										if (mutation instanceof TargetReferenceChanged) {
											TargetReferenceChanged modifyRef = (TargetReferenceChanged) mutation;
											EObject modifiedObject = ModelManager.getObjectByURIEnding(mutant, EcoreUtil.getURI(modifyRef.getObject().get(0)));
											//ModelManager.setReference(modifyRef.getRefName(), modifiedObject, modifyRef.getOldTo());
											EMFUtils.setReference(packages.get(0), modifiedObject, modifyRef.getRefName(), ModelManager.getObject(mutant, modifyRef.getOldTo()));
										}
									}
									String reverseFilename = mutFilename.replace(".model", "/" + block + "/Reverse.model");
									ModelManager.saveOutModel(mutant, reverseFilename);
								}
								
								for (String fromBlock : fromBlocks) {
									String previousRegistryFilename = modelFilename.replaceAll("\\\\", "/");
									previousRegistryFilename = previousRegistryFilename.substring(0, previousRegistryFilename.lastIndexOf("/")) + "/registry/" + previousRegistryFilename.substring(previousRegistryFilename.lastIndexOf("/") + "/".length(), previousRegistryFilename.length());
									previousRegistryFilename = previousRegistryFilename.replace(".model", "Registry.model");
									Resource previousRegistry = ModelManager.loadModel(registryPackages, previousRegistryFilename);
									mutations = MutatorUtils.getMutations(ModelManager.getObjects(previousRegistry));
									mutant = ModelManager.loadModel(packages, mutFilename);
									for (EObject mutation : mutations) {
										String text = "";
										List<EClass> superTypes = mutation.eClass().getEAllSuperTypes();
										boolean flag = false;
										for (EClass cl : superTypes) {
											if (cl.getName().equals("AppMutation")) {
												flag = true;
												break;
											}
										}
										if (flag == true) {
											if (mutation instanceof InformationChanged) {
												InformationChanged modify = (InformationChanged) mutation;
												EObject modifiedObject = ModelManager.getObjectByURIEnding(mutant, EcoreUtil.getURI(modify.getObject())); 
												List<AttributeChanged> attChanges = modify.getAttChanges();
												for (AttributeChanged attChange : attChanges) {
													EMFUtils.setAttribute(packages.get(0), modifiedObject, attChange.getAttName(), attChange.getOldVal());
												}
											}
											if (mutation instanceof TargetReferenceChanged) {
												TargetReferenceChanged modifyRef = (TargetReferenceChanged) mutation;
												EObject modifiedObject = ModelManager.getObjectByURIEnding(mutant, EcoreUtil.getURI(modifyRef.getObject().get(0)));
												//ModelManager.setReference(modifyRef.getRefName(), modifiedObject, modifyRef.getOldTo());
												EMFUtils.setReference(packages.get(0), modifiedObject, modifyRef.getRefName(), ModelManager.getObject(mutant, modifyRef.getOldTo()));
											}
										}
										String reverseFilename = mutFilename.replace(".model", "/" + fromBlock + "/Reverse.model");
										ModelManager.saveOutModel(mutant, reverseFilename);
									}
									Bundle bundle = Platform.getBundle("wodel.models");
									URL fileURL = bundle.getEntry("/model/MutatorEnvironment.ecore");
									String ecore = FileLocator.resolve(fileURL).getFile();
									List<EPackage> ecorePackages = ModelManager.loadMetaModel(ecore);
									String xmiFileName = "file:/" + ModelManager.getOutputPath(cls) + "/" + ModelManager.getMutatorName(cls).replace(".mutator", ".model");
									Resource program = ModelManager.loadModel(ecorePackages, URI.createURI(xmiFileName).toFileString());
									List<EObject> blocks = ModelManager.getObjectsOfType("Block", program);
									for (String prevBlock : fromBlocks) {
										EObject previousBlock = null;
										for (EObject b : blocks) {
											if (ModelManager.getStringAttribute("name", b).equals(prevBlock)) {
												previousBlock = b;
												break;
											}
										}
										String iterateModelFilename = modelFilename;
										String iterateFromBlock = fromBlock;
										while (previousBlock != null) {
											List<EObject> from = ModelManager.getReferences("from", previousBlock);
											if (from.size() == 0) {
												break;
											}
											for (EObject f : from) {
												String fName = ModelManager.getStringAttribute("name", f);
												String previousModelFilename = iterateModelFilename.replaceAll("\\\\", "/");
												previousModelFilename = previousModelFilename.substring(0, previousModelFilename.lastIndexOf("/"));
												previousModelFilename = previousModelFilename.replace("/" + iterateFromBlock + "/", "/");
												previousModelFilename = previousModelFilename + ".model";
												if (previousModelFilename.contains("/" + fName + "/")) {
													previousRegistryFilename = previousModelFilename.substring(0, previousModelFilename.lastIndexOf("/")) + "/registry/" + previousModelFilename.substring(previousModelFilename.lastIndexOf("/") + "/".length(), previousModelFilename.length());
													previousRegistryFilename = previousRegistryFilename.replace(".model", "Registry.model");
													Resource previousRegistryF = ModelManager.loadModel(registryPackages, previousRegistryFilename);
													mutations = MutatorUtils.getMutations(ModelManager.getObjects(previousRegistryF));
													Resource mutantF = ModelManager.loadModel(packages, mutFilename);
													for (EObject mutation : mutations) {
														String text = "";
														List<EClass> superTypes = mutation.eClass().getEAllSuperTypes();
														boolean flag = false;
														for (EClass cl : superTypes) {
															if (cl.getName().equals("AppMutation")) {
																flag = true;
																break;
															}
														}
														if (flag == true) {
															if (mutation instanceof InformationChanged) {
																InformationChanged modify = (InformationChanged) mutation;
																EObject modifiedObject = ModelManager.getObjectByURIEnding(mutantF, EcoreUtil.getURI(modify.getObject())); 
																List<AttributeChanged> attChanges = modify.getAttChanges();
																for (AttributeChanged attChange : attChanges) {
																	EMFUtils.setAttribute(packages.get(0), modifiedObject, attChange.getAttName(), attChange.getOldVal());
																}
															}
															if (mutation instanceof TargetReferenceChanged) {
																TargetReferenceChanged modifyRef = (TargetReferenceChanged) mutation;
																EObject modifiedObject = ModelManager.getObjectByURIEnding(mutantF, EcoreUtil.getURI(modifyRef.getObject().get(0)));
																//ModelManager.setReference(modifyRef.getRefName(), modifiedObject, modifyRef.getOldTo());
																EMFUtils.setReference(packages.get(0), modifiedObject, modifyRef.getRefName(), ModelManager.getObject(mutantF, modifyRef.getOldTo()));
															}
														}
														String reverseFilename = mutFilename.replace(".model", "/" + fName + "/Reverse.model");
														ModelManager.saveOutModel(mutantF, reverseFilename);
														try {
															mutantF.unload();
														} catch (Exception e) {}
														previousRegistryF.unload();
													}
													for (EObject b : blocks) {
														if (ModelManager.getStringAttribute("name", b).equals(fName)) {
															previousBlock = b;
															break;
														}
													}
													iterateModelFilename = previousModelFilename;
													iterateFromBlock = fName;
												}
											}
										}
									}
									try {
										program.unload();
										mutant.unload();
										previousRegistry.unload();
									} catch (Exception e) {}
								}
								try {
									currentRegistry.unload();
								} catch (Exception e) {}
							}
						}
					}
				}
				else {
					// CODE TO DELETE STORED MUTANT VERSIONS
				}
			}
		}
		return isRepeated;
	}
*/
	
	private static record ReverseTraversalState(
	        EObject block,
	        String modelFilename,
	        String blockName) {
	}
	
	private static void applyReverseMutations(
	        List<EPackage> packages,
	        Resource mutant,
	        Iterable<? extends EObject> mutations) {

	    if (packages == null
	            || packages.isEmpty()
	            || mutant == null
	            || mutations == null) {

	        return;
	    }


	    for (EObject mutation :
	            mutations) {

	        if (mutation == null) {
	            continue;
	        }


	        /*
	         * --------------------------------------------------------
	         * Reverse attribute changes.
	         *
	         * This deliberately preserves the behaviour of the
	         * original implementation.
	         * --------------------------------------------------------
	         */

	        if (mutation
	                instanceof InformationChanged changed) {

	            EObject registryObject =
	                changed.getObject();

	            if (registryObject != null) {

	                EObject modifiedObject =
	                    ModelManager.getObjectByURIEnding(
	                        mutant,
	                        EcoreUtil.getURI(
	                            registryObject));

	                if (modifiedObject != null) {

	                    for (AttributeChanged attributeChange :
	                            changed.getAttChanges()) {

	                        EMFUtils.setAttribute(
	                            packages.get(0),
	                            modifiedObject,
	                            attributeChange.getAttName(),
	                            attributeChange.getOldVal());
	                    }
	                }
	            }
	        }


	        /*
	         * --------------------------------------------------------
	         * Reverse target-reference changes.
	         * --------------------------------------------------------
	         */

	        if (mutation
	                instanceof TargetReferenceChanged changed) {

	            if (changed.getObject() == null
	                    || changed.getObject().isEmpty()) {

	                continue;
	            }


	            EObject registryObject =
	                changed.getObject().get(0);

	            if (registryObject == null) {
	                continue;
	            }


	            EObject modifiedObject =
	                ModelManager.getObjectByURIEnding(
	                    mutant,
	                    EcoreUtil.getURI(
	                        registryObject));

	            if (modifiedObject == null) {
	                continue;
	            }


	            EObject oldTarget =
	                null;

	            if (changed.getOldTo() != null) {

	                oldTarget =
	                    ModelManager.getObject(
	                        mutant,
	                        changed.getOldTo());
	            }


	            EMFUtils.setReference(
	                packages.get(0),
	                modifiedObject,
	                changed.getRefName(),
	                oldTarget);
	        }
	    }
	}
	
	private static String normalizePath(
	        String path) {

	    return path == null
	        ? ""
	        : path.replace(
	            '\\',
	            '/');
	}
	
	private static String buildReverseFilename(
	        String mutantFilename,
	        String blockName) {

	    if (mutantFilename == null
	            || mutantFilename.isBlank()) {

	        throw new IllegalArgumentException(
	            "Mutant filename must not be null or blank");
	    }

	    if (blockName == null
	            || blockName.isBlank()) {

	        throw new IllegalArgumentException(
	            "Block name must not be null or blank");
	    }


	    String normalized =
	        normalizePath(
	            mutantFilename);


	    int extension =
	        normalized.lastIndexOf(
	            ".model");

	    String base =
	        extension >= 0
	            ? normalized.substring(
	                0,
	                extension)
	            : normalized;


	    return base
	        + "/"
	        + blockName
	        + "/Reverse.model";
	}
	
	private static String buildRegistryFilenameForModel(
	        String modelFilename) {

	    if (modelFilename == null
	            || modelFilename.isBlank()) {

	        throw new IllegalArgumentException(
	            "Model filename must not be null or blank");
	    }


	    String normalized =
	        normalizePath(
	            modelFilename);


	    int slash =
	        normalized.lastIndexOf('/');

	    if (slash < 0) {

	        throw new IllegalArgumentException(
	            "Model filename has no parent directory: "
	            + modelFilename);
	    }


	    String directory =
	        normalized.substring(
	            0,
	            slash);

	    String filename =
	        normalized.substring(
	            slash + 1);


	    if (filename.endsWith(
	            ".model")) {

	        filename =
	            filename.substring(
	                0,
	                filename.length()
	                    - ".model".length())
	            + "Registry.model";
	    }
	    else {

	        filename +=
	            "Registry.model";
	    }


	    return directory
	        + "/registry/"
	        + filename;
	}
	
	private static String derivePreviousModelFilename(
	        String modelFilename,
	        String currentBlock) {

	    if (modelFilename == null
	            || modelFilename.isBlank()
	            || currentBlock == null
	            || currentBlock.isBlank()) {

	        return null;
	    }


	    String normalized =
	        normalizePath(
	            modelFilename);


	    int slash =
	        normalized.lastIndexOf('/');

	    if (slash < 0) {
	        return null;
	    }


	    /*
	     * Remove the current model filename.
	     */
	    String previous =
	        normalized.substring(
	            0,
	            slash);


	    /*
	     * Preserve the directory convention of the old code while
	     * also handling the case where the current block is the last
	     * path segment.
	     */
	    String embeddedBlock =
	        "/"
	        + currentBlock
	        + "/";

	    previous =
	        previous.replace(
	            embeddedBlock,
	            "/");


	    String trailingBlock =
	        "/"
	        + currentBlock;

	    if (previous.endsWith(
	            trailingBlock)) {

	        previous =
	            previous.substring(
	                0,
	                previous.length()
	                    - trailingBlock.length());
	    }


	    return previous
	        + ".model";
	}
	
	private static boolean containsBlockPath(
	        String path,
	        String blockName) {

	    if (path == null
	            || blockName == null
	            || blockName.isBlank()) {

	        return false;
	    }


	    String normalized =
	        normalizePath(
	            path);

	    String block =
	        blockName.replace(
	            '\\',
	            '/');


	    return normalized.contains(
	        "/"
	        + block
	        + "/")
	        || normalized.endsWith(
	            "/"
	            + block
	            + ".model");
	}
	
	private static void ensureParentDirectory(
	        String filename) {

	    File file =
	        new File(
	            filename);

	    File parent =
	        file.getParentFile();

	    if (parent == null) {
	        return;
	    }


	    if (!parent.exists()
	            && !parent.mkdirs()
	            && !parent.isDirectory()) {

	        throw new IllegalStateException(
	            "Cannot create reverse-model directory: "
	            + parent);
	    }
	}
	
	private static void generateReverseModelFromRegistry(
	        List<EPackage> packages,
	        List<EPackage> registryPackages,
	        String registryFilename,
	        String mutantFilename,
	        String reverseFilename)
	        throws ModelNotFoundException {

	    if (registryFilename == null
	            || registryFilename.isBlank()) {

	        return;
	    }


	    File registryFile =
	        new File(
	            registryFilename);

	    if (!registryFile.isFile()) {

	        /*
	         * A missing predecessor registry means that there is
	         * nothing reliable to reverse for this dependency.
	         *
	         * Prefer an explicit diagnostic over a mysterious
	         * ModelNotFoundException several calls deeper.
	         */
	        System.err.println(
	            "[Wodel] Reverse registry not found: "
	            + registryFilename);

	        return;
	    }


	    Resource registry =
	        null;

	    Resource mutant =
	        null;

	    try {

	        registry =
	            ModelManager.loadModel(
	                registryPackages,
	                registryFilename);


	        List<EObject> mutations =
	            MutatorUtils.getMutations(
	                ModelManager.getObjects(
	                    registry));


	        if (mutations == null
	                || mutations.isEmpty()) {

	            return;
	        }


	        mutant =
	            ModelManager.loadModel(
	                packages,
	                mutantFilename);


	        applyReverseMutations(
	            packages,
	            mutant,
	            mutations);


	        ensureParentDirectory(
	            reverseFilename);


	        /*
	         * Again: exactly ONE serialization.
	         */
	        ModelManager.saveOutModel(
	            mutant,
	            reverseFilename);
	    }
	    finally {

	        /*
	         * Both Resources were loaded locally by this helper.
	         */
	        disposeTemporaryResource(
	            mutant);

	        disposeTemporaryResource(
	            registry);
	    }
	}
	
	private static void generateReverseModel(
	        List<EPackage> packages,
	        String mutantFilename,
	        String reverseFilename,
	        Iterable<? extends EObject> mutations)
	        throws ModelNotFoundException {

	    Resource mutant =
	        null;

	    try {

	        /*
	         * Always start from a fresh copy of the FINAL mutant.
	         *
	         * Thus reverse files for different blocks are independent
	         * of one another.
	         */
	        mutant =
	            ModelManager.loadModel(
	                packages,
	                mutantFilename);


	        applyReverseMutations(
	            packages,
	            mutant,
	            mutations);


	        ensureParentDirectory(
	            reverseFilename);


	        /*
	         * Save ONCE, after every reverse mutation has been applied.
	         */
	        ModelManager.saveOutModel(
	            mutant,
	            reverseFilename);
	    }
	    finally {

	        disposeTemporaryResource(
	            mutant);
	    }
	}
	
	private void generateReverseModels(
	        List<EPackage> packages,
	        Mutations muts,
	        String registryFilename,
	        String modelFilename,
	        String mutFilename,
	        String block,
	        List<String> fromBlocks,
	        Class<?> cls)
	        throws MetaModelNotFoundException,
	               ModelNotFoundException,
	               ReferenceNonExistingException,
	               IOException {

	    if (packages == null
	            || packages.isEmpty()
	            || muts == null
	            || muts.getMuts().isEmpty()) {

	        return;
	    }

	    if (mutFilename == null
	            || mutFilename.isBlank()) {

	        return;
	    }

	    File mutantFile =
	        new File(
	            mutFilename);

	    if (!mutantFile.isFile()) {

	        throw new IllegalStateException(
	            "Cannot generate reverse models because "
	            + "the final mutant does not exist: "
	            + mutFilename);
	    }


	    /*
	     * The registry should already have been serialized before
	     * reverse generation starts.
	     */
	    if (registryFilename == null
	            || registryFilename.isBlank()
	            || !new File(registryFilename).isFile()) {

	        throw new IllegalStateException(
	            "Cannot generate reverse models because "
	            + "the mutation registry does not exist: "
	            + registryFilename);
	    }


	    /*
	     * All applied-mutation registries use the same
	     * AppliedMutations EPackage.
	     */
	    EPackage registryPackage =
	        muts.getMuts()
	            .get(0)
	            .eClass()
	            .getEPackage();

	    List<EPackage> registryPackages =
	        new ArrayList<>();

	    registryPackages.add(
	        registryPackage);


	    /*
	     * Keep track of reverse files already generated.
	     *
	     * This prevents duplicate work when the same ancestor block
	     * can be reached through several dependency paths.
	     */
	    Set<String> generatedReverseFiles =
	        new LinkedHashSet<>();


	    /*
	     * ------------------------------------------------------------
	     * 1. Reverse the CURRENT block.
	     *
	     * We already have its Mutations model in memory, therefore
	     * there is no reason to reload registryFilename.
	     * ------------------------------------------------------------
	     */

	    if (block != null
	            && !block.isBlank()) {

	        String reverseFilename =
	            buildReverseFilename(
	                mutFilename,
	                block);

	        generateReverseModel(
	            packages,
	            mutFilename,
	            reverseFilename,
	            muts.getMuts());

	        generatedReverseFiles.add(
	            normalizePath(
	                reverseFilename));
	    }


	    /*
	     * Nothing else to traverse.
	     */
	    if (fromBlocks == null
	            || fromBlocks.isEmpty()) {

	        return;
	    }


	    /*
	     * ------------------------------------------------------------
	     * 2. Reverse each DIRECT predecessor block.
	     *
	     * Preserve the semantics of the original implementation:
	     * every predecessor reverse starts from a fresh load of the
	     * final mutant.
	     * ------------------------------------------------------------
	     */

	    String directPreviousRegistry =
	        buildRegistryFilenameForModel(
	            modelFilename);

	    for (String fromBlock :
	            fromBlocks) {

	        if (fromBlock == null
	                || fromBlock.isBlank()) {

	            continue;
	        }

	        String reverseFilename =
	            buildReverseFilename(
	                mutFilename,
	                fromBlock);

	        String normalizedReverse =
	            normalizePath(
	                reverseFilename);

	        if (generatedReverseFiles.add(
	                normalizedReverse)) {

	            generateReverseModelFromRegistry(
	                packages,
	                registryPackages,
	                directPreviousRegistry,
	                mutFilename,
	                reverseFilename);
	        }
	    }


	    /*
	     * ------------------------------------------------------------
	     * 3. Load the Wodel program once to discover transitive
	     *    predecessor blocks.
	     * ------------------------------------------------------------
	     */

	    Resource program =
	        null;

	    try {

	        Bundle bundle =
	            Platform.getBundle(
	                "wodel.models");

	        if (bundle == null) {

	            throw new IllegalStateException(
	                "Cannot resolve bundle wodel.models");
	        }


	        URL fileURL =
	            bundle.getEntry(
	                "/model/MutatorEnvironment.ecore");

	        if (fileURL == null) {

	            throw new IllegalStateException(
	                "Cannot locate "
	                + "/model/MutatorEnvironment.ecore");
	        }


	        String ecore =
	            FileLocator.resolve(
	                fileURL)
	                .getFile();


	        List<EPackage> mutatorPackages =
	            ModelManager.loadMetaModel(
	                ecore);


	        String mutatorName =
	            ModelManager.getMutatorName(
	                cls);

	        if (mutatorName == null
	                || mutatorName.isBlank()) {

	            throw new IllegalStateException(
	                "Cannot determine Wodel mutator name for "
	                + cls);
	        }


	        String mutatorModelName =
	            mutatorName.endsWith(
	                ".mutator")
	                ? mutatorName.substring(
	                    0,
	                    mutatorName.length()
	                        - ".mutator".length())
	                    + ".model"
	                : mutatorName + ".model";


	        String xmiFileName =
	            ModelManager.getOutputPath(
	                cls)
	            + "/"
	            + mutatorModelName;


	        program =
	            ModelManager.loadModel(
	                mutatorPackages,
	                URI.createFileURI(
	                    new File(
	                        xmiFileName)
	                        .getAbsolutePath())
	                    .toFileString().replace("\\", "/"));


	        List<EObject> blocks =
	            ModelManager.getObjectsOfType(
	                "Block",
	                program);


	        /*
	         * Name -> Block gives deterministic O(1) lookup and avoids
	         * repeatedly scanning the complete block collection.
	         */
	        Map<String, EObject> blocksByName =
	            new LinkedHashMap<>();

	        for (EObject candidate :
	                blocks) {

	            String name =
	                ModelManager.getStringAttribute(
	                    "name",
	                    candidate);

	            if (name != null
	                    && !name.isBlank()) {

	                blocksByName.put(
	                    name,
	                    candidate);
	            }
	        }


	        /*
	         * --------------------------------------------------------
	         * 4. Traverse transitive block dependencies.
	         *
	         * The old code used:
	         *
	         *     while (previousBlock != null)
	         *
	         * and could retain the same previousBlock forever if no
	         * path matched. The queue + visited set guarantees progress.
	         * --------------------------------------------------------
	         */

	        Deque<ReverseTraversalState> pending =
	            new ArrayDeque<>();

	        for (String fromBlock :
	                fromBlocks) {

	            if (fromBlock == null
	                    || fromBlock.isBlank()) {

	                continue;
	            }

	            EObject previousBlock =
	                blocksByName.get(
	                    fromBlock);

	            if (previousBlock != null) {

	                pending.addLast(
	                    new ReverseTraversalState(
	                        previousBlock,
	                        modelFilename,
	                        fromBlock));
	            }
	        }


	        Set<String> visited =
	            new LinkedHashSet<>();


	        while (!pending.isEmpty()) {

	            ReverseTraversalState state =
	                pending.removeFirst();


	            String visitKey =
	                state.blockName()
	                + "|"
	                + normalizePath(
	                    state.modelFilename());

	            if (!visited.add(
	                    visitKey)) {

	                continue;
	            }


	            List<EObject> predecessors =
	                ModelManager.getReferences(
	                    "from",
	                    state.block());

	            if (predecessors == null
	                    || predecessors.isEmpty()) {

	                continue;
	            }


	            for (EObject predecessor :
	                    predecessors) {

	                String predecessorName =
	                    ModelManager.getStringAttribute(
	                        "name",
	                        predecessor);

	                if (predecessorName == null
	                        || predecessorName.isBlank()) {

	                    continue;
	                }


	                String previousModelFilename =
	                    derivePreviousModelFilename(
	                        state.modelFilename(),
	                        state.blockName());


	                /*
	                 * Preserve the path consistency test used by the
	                 * original implementation.
	                 */
	                if (previousModelFilename == null
	                        || !containsBlockPath(
	                            previousModelFilename,
	                            predecessorName)) {

	                    continue;
	                }


	                String previousRegistryFilename =
	                    buildRegistryFilenameForModel(
	                        previousModelFilename);


	                String reverseFilename =
	                    buildReverseFilename(
	                        mutFilename,
	                        predecessorName);


	                String normalizedReverse =
	                    normalizePath(
	                        reverseFilename);


	                if (generatedReverseFiles.add(
	                        normalizedReverse)) {

	                    generateReverseModelFromRegistry(
	                        packages,
	                        registryPackages,
	                        previousRegistryFilename,
	                        mutFilename,
	                        reverseFilename);
	                }


	                /*
	                 * Continue walking upwards from this predecessor.
	                 */
	                EObject predecessorBlock =
	                    blocksByName.get(
	                        predecessorName);

	                if (predecessorBlock != null) {

	                    pending.addLast(
	                        new ReverseTraversalState(
	                            predecessorBlock,
	                            previousModelFilename,
	                            predecessorName));
	                }
	            }
	        }
	    }
	    finally {

	        /*
	         * program was loaded by this method and is therefore
	         * owned by this method.
	         */
	        disposeTemporaryResource(
	            program);
	    }
	}
	/**
	 * Mutant registry generation
	 * (Wodel program with blocks)
	 *
	 * @param metamodel
	 *            Metamodel path.
	 * @param packages
	 *            Domain metamodel packages.
	 * @param registeredPackages
	 *            Globally registered EPackages.
	 * @param localRegisteredPackages
	 *            Locally registered EPackages.
	 * @param seed
	 *            Original seed model. This method does NOT own this Resource.
	 * @param model
	 *            Generated mutant model. This method does NOT own this Resource.
	 * @param rules
	 *            OCL constraints.
	 * @param muts
	 *            Applied-mutation registry.
	 * @param modelFilename
	 *            Source model filename.
	 * @param mutFilename
	 *            Generated mutant filename.
	 * @param registry
	 *            Whether mutation registry generation is enabled.
	 * @param hashsetMutantsBlock
	 *            Mutants already generated for this block.
	 * @param hashmapModelFilenames
	 *            Output folders by model.
	 * @param hashmapModelFolders
	 *            Block-dependent model folders.
	 * @param block
	 *            Current mutation block.
	 * @param fromBlocks
	 *            Blocks on which the current block depends.
	 * @param n
	 *            Mutant index holder. Retained for API compatibility.
	 * @param mutPaths
	 *            Intermediate mutation-version paths.
	 * @param hashmapMutVersions
	 *            Mutation versions associated with each final mutant.
	 * @param project
	 *            Eclipse project.
	 * @param serialize
	 *            Whether generated models are serialized.
	 * @param test
	 *            Wodel-Test integration.
	 * @param classes
	 *            Generated classes.
	 * @param cls
	 *            Generated mutator class.
	 * @param save
	 *            Whether the final mutant must be saved.
	 * @param reverse
	 *            Whether reverse models must be generated.
	 *
	 * @return true if the mutant must be discarded; false otherwise.
	 *
	 * @throws MetaModelNotFoundException
	 * @throws ModelNotFoundException
	 * @throws ReferenceNonExistingException
	 * @throws IOException
	 */
	public boolean registryMutantWithBlocks(
	        String metamodel,
	        List<EPackage> packages,
	        Map<String, EPackage> registeredPackages,
	        Map<String, EPackage> localRegisteredPackages,
	        Resource seed,
	        Resource model,
	        Map<String, List<String>> rules,
	        Mutations muts,
	        String modelFilename,
	        String mutFilename,
	        boolean registry,
	        Set<String> hashsetMutantsBlock,
	        Map<String, String> hashmapModelFilenames,
	        Map<String, String> hashmapModelFolders,
	        String block,
	        List<String> fromBlocks,
	        int[] n,
	        List<String> mutPaths,
	        Map<String, List<String>> hashmapMutVersions,
	        IProject project,
	        boolean serialize,
	        IWodelTest test,
	        Map<String, List<String>> classes,
	        Class<?> cls,
	        boolean save,
	        boolean reverse)
	        throws MetaModelNotFoundException,
	               ModelNotFoundException,
	               ReferenceNonExistingException,
	               IOException {

	    boolean isRepeated = false;
	    boolean isEquivalent = false;

	    /*
	     * Important:
	     *
	     * This is intentionally true because the optional
	     * "Discard invalid mutants" validation may be disabled.
	     */
	    boolean isValid = true;

	    boolean valid = false;


	    /*
	     * Resolve this exactly once.
	     *
	     * The old implementation repeatedly modified the metamodel
	     * parameter itself in several validation stages.
	     */
	    final String resolvedMetamodel =
	        resolveMetamodelPath(
	            metamodel,
	            seed);
	    
	    final IProject wodelProject = test == null ? project : ModelManager.getProject(test.getClass(), project);


	    /*
	     * ------------------------------------------------------------
	     * 1. Validate the seed/environment.
	     * ------------------------------------------------------------
	     */

	    synchronized (EPACKAGE_REGISTRY_LOCK) {

	        registerMetamodels(
	            registeredPackages,
	            localRegisteredPackages);

	        try {

	            valid =
	                validation(
	                    wodelProject.getName(),
	                    resolvedMetamodel,
	                    seed.getURI()
	                        .toFileString()
	                        .replace('\\', '/'),
	                    cls);
	        }
	        finally {

	            unregisterMetamodels(
	                registeredPackages,
	                localRegisteredPackages);
	        }
	    }

	    if (!valid) {
	        return true;
	    }


	    /*
	     * ------------------------------------------------------------
	     * 2. Non-serialized Wodel-Test generation.
	     * ------------------------------------------------------------
	     */

	    if (!serialize) {

	        String className =
	            getFileBaseName(
	                modelFilename);

	        String mutantName =
	            getFileBaseName(
	                mutFilename);

	        boolean generated;

	        synchronized (EPACKAGE_REGISTRY_LOCK) {

	            registerMetamodels(
	                registeredPackages,
	                localRegisteredPackages);

	            try {

	                generated =
	                    test.modelToProject(
	                        className,
	                        model,
	                        block,
	                        mutantName,
	                        wodelProject,
	                        null);
	            }
	            finally {

	                unregisterMetamodels(
	                    registeredPackages,
	                    localRegisteredPackages);
	            }
	        }

	        if (!generated) {
	            return true;
	        }


	        if (classes != null
	                && !classes.isEmpty()) {

	            String projectPath =
	                Platform.getLocation()
	                    .toFile()
	                    .getPath()
	                    .replace('\\', '/')
	                + "/"
	                + wodelProject.getName()
	                + "/"
	                + className
	                + "/"
	                + block
	                + "/"
	                + mutantName
	                + "/src/";

	            synchronized (CLASSES_LOCK) {

	                WodelUtils.addPathToClasses(
	                    wodelProject.getName(),
	                    classes,
	                    projectPath);
	            }
	        }

	        return false;
	    }


	    /*
	     * ------------------------------------------------------------
	     * 3. Verify Wodel/OCL constraints.
	     * ------------------------------------------------------------
	     */

	    boolean matches;

	    synchronized (EPACKAGE_REGISTRY_LOCK) {

	        registerMetamodels(
	            registeredPackages,
	            localRegisteredPackages);

	        try {

	            matches =
	                matchesOCL(
	                    model,
	                    rules);
	        }
	        finally {

	            unregisterMetamodels(
	                registeredPackages,
	                localRegisteredPackages);
	        }
	    }

	    if (!matches) {
	        return true;
	    }


	    /*
	     * ------------------------------------------------------------
	     * 4. Ensure the output folder exists.
	     * ------------------------------------------------------------
	     */

	    String outputPath =
	        hashmapModelFilenames.get(
	            modelFilename);

	    if (outputPath == null
	            || outputPath.isBlank()) {

	        throw new IllegalStateException(
	            "No output folder is registered for model: "
	            + modelFilename);
	    }


	    File outputFolder =
	        new File(
	            outputPath);

	    if (!outputFolder.exists()
	            && !outputFolder.mkdirs()
	            && !outputFolder.isDirectory()) {

	        throw new IllegalStateException(
	            "Cannot create mutant output directory: "
	            + outputFolder);
	    }


	    /*
	     * ------------------------------------------------------------
	     * 5. Save the mutant.
	     *
	     * IMPORTANT:
	     *
	     * model is caller-owned. Do NOT unload it here.
	     *
	     * Registry generation and reverse-model generation may still
	     * need its EObject graph.
	     * ------------------------------------------------------------
	     */

	    if (save) {

	        ModelManager.saveOutModel(
	            model,
	            mutFilename);

	        if (!new File(mutFilename).isFile()) {
	            return true;
	        }
	    }
	    else if (!new File(mutFilename).isFile()) {

	        /*
	         * The remaining validation/difference/equivalence stages
	         * operate on mutFilename, therefore the file must already
	         * exist if this method was asked not to save it itself.
	         */
	        throw new IllegalStateException(
	            "Block mutant processing requires an existing "
	            + "mutant file when save == false: "
	            + mutFilename);
	    }


	    /*
	     * ------------------------------------------------------------
	     * 6. Optional validity check.
	     * ------------------------------------------------------------
	     */

	    boolean discardInvalid =
	        Platform.getPreferencesService()
	            .getBoolean(
	                "wodel.dsls.Wodel",
	                "Discard invalid mutants",
	                false,
	                null);

	    if (discardInvalid) {

	        synchronized (EPACKAGE_REGISTRY_LOCK) {

	            registerMetamodels(
	                registeredPackages,
	                localRegisteredPackages);

	            try {

	                isValid =
	                    validation(
	                        wodelProject.getName(),
	                        resolvedMetamodel,
	                        mutFilename,
	                        cls);
	            }
	            finally {

	                unregisterMetamodels(
	                    registeredPackages,
	                    localRegisteredPackages);
	            }
	        }

	        if (!isValid) {

	            IOUtils.deleteFile(
	                mutFilename);

	            return true;
	        }
	    }


	    /*
	     * ------------------------------------------------------------
	     * 7. Validate the generated mutant itself.
	     * ------------------------------------------------------------
	     */

	    synchronized (EPACKAGE_REGISTRY_LOCK) {

	        registerMetamodels(
	            registeredPackages,
	            localRegisteredPackages);

	        try {

	            isValid =
	                validate(
	                    resolvedMetamodel,
	                    seed.getURI()
	                        .toFileString().replace("\\", "/"),
	                    mutFilename.replace("\\", "/"),
	                    cls,
	                    wodelProject);
	        }
	        finally {

	            unregisterMetamodels(
	                registeredPackages,
	                localRegisteredPackages);
	        }
	    }

	    if (!isValid) {

	        IOUtils.deleteFile(
	            mutFilename);

	        return true;
	    }


	    /*
	     * ------------------------------------------------------------
	     * 8. Reject repeated mutants within the block.
	     * ------------------------------------------------------------
	     */

	    synchronized (EPACKAGE_REGISTRY_LOCK) {

	        registerMetamodels(
	            registeredPackages,
	            localRegisteredPackages);

	        try {

	            isRepeated =
	                different(
	                    resolvedMetamodel,
	                    mutFilename,
	                    hashsetMutantsBlock,
	                    wodelProject,
	                    cls);
	        }
	        finally {

	            unregisterMetamodels(
	                registeredPackages,
	                localRegisteredPackages);
	        }
	    }

	    if (isRepeated) {

	        IOUtils.deleteFile(
	            mutFilename);

	        return true;
	    }


	    /*
	     * ------------------------------------------------------------
	     * 9. Reject equivalent mutants.
	     * ------------------------------------------------------------
	     */

	    List<String> metamodels =
	        new ArrayList<>();

	    metamodels.add(
	        resolvedMetamodel);

	    synchronized (EPACKAGE_REGISTRY_LOCK) {

	        registerMetamodels(
	            registeredPackages,
	            localRegisteredPackages);

	        try {

	            isEquivalent =
	                equivalent(
	                    metamodels,
	                    modelFilename,
	                    mutFilename,
	                    wodelProject,
	                    cls);
	        }
	        finally {

	            unregisterMetamodels(
	                registeredPackages,
	                localRegisteredPackages);
	        }
	    }

	    if (isEquivalent) {

	        IOUtils.deleteFile(
	            mutFilename);

	        return true;
	    }


	    /*
	     * ------------------------------------------------------------
	     * 10. Accept the mutant.
	     * ------------------------------------------------------------
	     */

	    hashsetMutantsBlock.add(
	        mutFilename);


	    /*
	     * ------------------------------------------------------------
	     * 11. Generate the mutation registry.
	     *
	     * The managed helper keeps every internally loaded mutation
	     * version alive until the final registry has been serialized.
	     *
	     * seed and model remain caller-owned.
	     * ------------------------------------------------------------
	     */

	    if (registry
	            && muts != null) {

	        rememberMutationVersions(
	            hashmapMutVersions,
	            mutFilename,
	            mutPaths);


	        String registryFilename =
	            buildRegistryFilename(
	                hashmapModelFilenames,
	                hashmapModelFolders,
	                modelFilename,
	                block,
	                fromBlocks,
	                mutFilename);


//	        if (muts.getMuts().isEmpty()) {
//
//	            ModelManager.createModel(
//	                muts,
//	                registryFilename);
//	        }
//	        else {
//
//	            writeRegistryWithManagedVersions(
//	                packages,
//	                seed,
//	                model,
//	                muts,
//	                mutFilename,
//	                mutPaths,
//	                registryFilename);
//	        }
	        
	        Mutations registrySnapshot =
	        	    copyMutationsForRegistry(
	        	        muts);

	        	if (registrySnapshot == null) {
	        	    throw new IllegalStateException(
	        	        "Cannot create registry snapshot");
	        	}

	        	if (registrySnapshot.getMuts()
	        	        .isEmpty()) {

	        	    ModelManager.createModel(
	        	        registrySnapshot,
	        	        registryFilename);
	        	}
	        	else {

	        	    writeRegistryWithManagedVersions(
	        	        packages,
	        	        seed,
	        	        model,
	        	        registrySnapshot,
	        	        mutFilename,
	        	        mutPaths,
	        	        registryFilename);
	        	}


	        /*
	         * --------------------------------------------------------
	         * 12. Generate reverse models.
	         *
	         * Reverse generation deliberately happens AFTER the
	         * registry has been serialized. Its implementation must
	         * own and dispose every Resource it loads.
	         * --------------------------------------------------------
	         */

	        if (reverse
	                && save
	                && !muts.getMuts().isEmpty()) {

	            generateReverseModels(
	                packages,
	                muts,
	                registryFilename,
	                modelFilename,
	                mutFilename,
	                block,
	                fromBlocks != null
	                    ? fromBlocks
	                    : Collections.emptyList(),
	                cls);
	        }
	    }


	    return false;
	}
	/**
	 * Mutant registry generation
	 * (Wodel program with blocks)
	 * @param metamodel
	 * @param packages
	 * @param seed
	 * @param model
	 * @param rules
	 * @param muts
	 * @param modelFilename
	 * @param mutFilename
	 * @param registry
	 * @param hashsetMutantsBlock
	 * @param hashmapModelFilenames
	 * @param hashmapModelFolders
	 * @param block
	 * @param fromBlocks
	 * @param n
	 * @param mutPaths
	 * @param hashmapMutVersions
	 * @param project
	 * @return
	 * @throws ModelNotFoundException
	 * @throws ReferenceNonExistingException 
	 * @throws IOException 
	 */
/*
	public boolean registryMutantWithBlocksStandalone(String metamodel, List<EPackage> packages,
			Map<String, EPackage> registeredPackages, Map<String, EPackage> localRegisteredPackages, 
			Resource seed, Resource model, Map<String, List<String>> rules,
			Mutations muts, String modelFilename, String mutFilename, 
			boolean registry, Set<String> hashsetMutantsBlock,
			Map<String, String> hashmapModelFilenames,
			Map<String, String> hashmapModelFolders, String block,
			List<String> fromBlocks, int[] n, List<String> mutPaths,
			Map<String, List<String>> hashmapMutVersions, String projectName,
			boolean serialize, IWodelTest test, Map<String, List<String>> classes, Class<?> cls, boolean save, boolean reverse) throws MetaModelNotFoundException, ModelNotFoundException, ReferenceNonExistingException, IOException {
		boolean isRepeated = false;
		boolean isEquivalent = false;
		boolean isValid = true;
		boolean isSaved = false;
		
		boolean valid = false;
		synchronized (EPACKAGE_REGISTRY_LOCK) {
			registerMetamodels(registeredPackages, localRegisteredPackages);
			try {
				metamodel = metamodel.replace("\\", "/");

				String resolvedMetamodel;

				if (new File(metamodel).isAbsolute() || new File(metamodel.replace("/", "\\")).isAbsolute()) {
				    // Absolute Windows path: NEVER prefix it
				    resolvedMetamodel = metamodel;
				}
				else {
					metamodel = metamodel.substring(metamodel.lastIndexOf("/") + 1);

				    String path = seed.getURI().toFileString().replace("\\", "/");

				    path = path.substring(0, path.lastIndexOf("/"));

				    resolvedMetamodel = path + "/" + metamodel;
				}
				valid = validationStandalone(seed);
			}
			finally {
				unregisterMetamodels(registeredPackages, localRegisteredPackages);
			}
		}
		if (valid == false) {
			return true;
		}
		if (serialize == false) {
			String className = modelFilename.replace(".model", "").substring(modelFilename.lastIndexOf(File.separator) + File.separator.length(), modelFilename.lastIndexOf("."));
			String mutantName = mutFilename.substring(mutFilename.lastIndexOf("/") + 1, mutFilename.length()).replace(".model", "");
			boolean value = false;
			synchronized (EPACKAGE_REGISTRY_LOCK) {
				registerMetamodels(registeredPackages, localRegisteredPackages);
				try {
					value = test.modelToProject(className, model, block, mutantName, projectName, null);
				}
				finally {
					unregisterMetamodels(registeredPackages, localRegisteredPackages);
				}
			}
			if (value == false) {
				return true;
			}
			if (value) {
				synchronized (CLASSES_LOCK) {
					if (classes != null && classes.size() > 0) {
						String projectPath = Platform.getLocation().toFile().getPath().replace("\\", "/") + "/" + projectName + "/" + className + "/" + block + "/" + mutantName + "/src/";
						WodelUtils.addPathToClasses(projectName, classes, projectPath);
					}
				}
			}
		}
		else {
			File outputFolder = new File(
					hashmapModelFilenames.get(modelFilename));
			if (outputFolder.exists() != true) {
				outputFolder.mkdir();
			}
			outputFolder = new File(
					hashmapModelFilenames.get(modelFilename) + '/' + block);
			if (outputFolder.exists() != true) {
				outputFolder.mkdir();
			}
			if (fromBlocks.size() > 0) {
				outputFolder = new File(hashmapModelFilenames.get(modelFilename) + '/' + block + '/' + hashmapModelFolders.get(modelFilename));
				if (outputFolder.exists() != true) {
					outputFolder.mkdir();
				}
			}
			if (save == true) {
				ModelManager.saveOutModel(model, mutFilename);
				if (new File(mutFilename).exists() == true) {
					try {
						model.unload();
					} catch (Exception e) {
					}
					isSaved = true;
				}
				else {
					isRepeated = true;
					try {
						model.unload();
					} catch (Exception e) {
					}
					return isRepeated;
				}
			}
			// VERIFY IF MUTANT IS VALID
			isValid = true;
			isRepeated = false;
			isEquivalent = false;
			synchronized (EPACKAGE_REGISTRY_LOCK) {
				registerMetamodels(registeredPackages, localRegisteredPackages);
				try {
					metamodel = metamodel.replace("\\", "/");

					String resolvedMetamodel;

					if (new File(metamodel).isAbsolute() || new File(metamodel.replace("/", "\\")).isAbsolute()) {
					    // Absolute Windows path: NEVER prefix it
					    resolvedMetamodel = metamodel;
					}
					else {
						metamodel = metamodel.substring(metamodel.lastIndexOf("/") + 1);

					    String path = seed.getURI().toFileString().replace("\\", "/");

					    path = path.substring(0, path.lastIndexOf("/"));

					    resolvedMetamodel = path + "/" + metamodel;
					}
					valid = validationStandalone(seed);
				}
				finally {
					unregisterMetamodels(registeredPackages, localRegisteredPackages);
				}
			}
			if (isValid == false) {
				IOUtils.deleteFile(mutFilename);
				isRepeated = true;
				return isRepeated;
			}

			// IF MUTANT IS VALID AND DIFFERENT STORES IT AND PROCEEDS
			if (isValid == true && isRepeated == false && isEquivalent == false) {
				hashsetMutantsBlock.add(mutFilename);
				if (registry == true) {
					List<String> mutVersions = null;
					if (hashmapMutVersions.containsKey(mutFilename) == true) {
						mutVersions = hashmapMutVersions.get(mutFilename);
					}
					else {
						mutVersions = new ArrayList<String>();
					}
					mutVersions.addAll(mutPaths);
					hashmapMutVersions.put(mutFilename, mutVersions);
					List<Resource> pastVersions = new ArrayList<Resource>();
					pastVersions.add(seed);
					Resource lastVersion = seed;
					Resource mutant = ModelManager.loadModelNoException(packages, mutFilename);
					for (AppMutation mut : muts.getMuts()) {
						String mutVersion = "";
						if (mut instanceof ObjectCreated) {
							List<EObject> emuts = ((ObjectCreated) mut).getObject();
							if (emuts.size() > 0) {
								EObject emutated = null;
								if (emuts.get(0).eIsProxy()) {
									emutated = EcoreUtil.resolve(emuts.get(0), model);
								}
								else {
									emutated = emuts.get(0);
								}
								EObject object = ModelManager.getObjectByName(mutant, emutated);
								if (object != null) {
									emuts.set(0, object);
									mutVersion = mutFilename;
								}
								else {
									object = ModelManager.getObjectByName(seed, emutated);
									if (object != null) {
										emuts.set(0, object);
										mutVersion = mutFilename;
									}
									else {
										if ((mutPaths != null) && (packages != null)) {
											object = null;
											for (String mutatorPath : mutPaths) {
												Resource mutantvs = ModelManager.loadModelNoException(packages, mutatorPath);
												object = ModelManager.getObject(mutantvs, emutated);
												if (object != null) {
													mutVersion = mutatorPath;
													break;
												}
												try {
													mutantvs.unload();
												} catch (Exception e) {
												}
											}
											if (object != null) {
												emuts.set(0, object);
											}
										}
									}
								}
							}
						}
						if (mut instanceof ObjectCloned) {
							List<EObject> emuts = ((ObjectCloned) mut).getObject();
							if (emuts.size() > 0) {
								EObject emutated = null;
								if (emuts.get(0).eIsProxy()) {
									emutated = EcoreUtil.resolve(emuts.get(0), model);
								}
								else {
									emutated = emuts.get(0);
								}
								EObject object = ModelManager.getObjectByName(seed, emutated);
								if (object != null) {
									emuts.set(0, object);
									mutVersion = mutFilename;
								}
								else {
									object = ModelManager.getObjectByName(mutant, emutated);
									if (object != null) {
										emuts.set(0, object);
										mutVersion = mutFilename;
									}
									else {
										if ((mutPaths != null) && (packages != null)) {
											object = null;
											for (String mutatorPath : mutPaths) {
												Resource mutantvs = ModelManager.loadModelNoException(packages, mutatorPath);
												object = ModelManager.getObject(mutantvs, emutated);
												if (object != null) {
													mutVersion = mutatorPath;
													break;
												}
												try {
													mutantvs.unload();
												} catch (Exception e) {
												}
											}
											if (object != null) {
												emuts.set(0, object);
											}
										}
									}
								}
							}
						}
						if (mut instanceof ObjectRemoved) {
							List<EObject> emuts = ((ObjectRemoved) mut).getObject();
							if (emuts.size() > 0) {
								EObject emutated = null;
								if (emuts.get(0).eIsProxy()) {
									emutated = EcoreUtil.resolve(emuts.get(0), seed);
								}
								else {
									emutated = emuts.get(0);
								}
								EObject object = ModelManager.getObjectByName(seed, emutated);
								if (object != null) {
									emuts.set(0, object);
									mutVersion = mutFilename;
								}
								else {
									object = ModelManager.getObjectByName(mutant, emutated);
									if (object != null) {
										emuts.set(0, object);
										mutVersion = mutFilename;
									}
									else {
										if ((mutPaths != null) && (packages != null)) {
											object = null;
											for (String mutatorPath : mutPaths) {
												Resource mutantvs = ModelManager.loadModelNoException(packages, mutatorPath);
												object = ModelManager.getObject(mutantvs, emutated);
												if (object != null) {
													mutVersion = mutatorPath;
													break;
												}
												try {
													mutantvs.unload();
												} catch (Exception e) {
												}
											}
										}
										if (object != null) {
											emuts.set(0, object);
										}
									}
								}
							}
						}
						if (mut instanceof InformationChanged) {
							EObject emutated = ((InformationChanged) mut).getObject();
							EObject object = ModelManager.getObjectByName(seed, emutated);
							if (object != null) {
								((InformationChanged) mut).setObject(object);
							}
							for (ReferenceChanged mutRef : ((InformationChanged) mut).getRefChanges()) {
								if (mutRef instanceof ReferenceChanged) {
									EObject emutatedFrom = mutRef.getFrom();
									if (emutatedFrom != null) {
										EObject objectFrom =  ModelManager.getObjectByName(mutant, emutatedFrom);
										if (objectFrom != null) {
											mutRef.setFrom(objectFrom);
										}
										else {
											objectFrom =  ModelManager.getObjectByName(seed, emutatedFrom);
											if (objectFrom != null) {
												mutRef.setFrom(objectFrom);
											}
										}
									}
									EObject emutatedMutantFrom = mutRef.getMutantFrom();
									if (emutatedMutantFrom != null) {
										EObject objectMutantFrom =  ModelManager.getObjectByName(mutant, emutatedMutantFrom);
										if (objectMutantFrom != null) {
											mutRef.setMutantFrom(objectMutantFrom);
										}
										else {
											objectMutantFrom =  ModelManager.getObjectByName(seed, emutatedMutantFrom);
											if (objectMutantFrom != null) {
												mutRef.setMutantFrom(objectMutantFrom);
											}
										}
									}
									EObject emutatedTo = mutRef.getTo();
									if (emutatedTo != null) {
										EObject objectTo =  ModelManager.getObjectByPartialID(seed, EcoreUtil.getIdentification(emutatedTo));
										if (objectTo != null) {
											mutRef.setTo(objectTo);
										}
									}
									EObject emutatedMutantTo = mutRef.getMutantTo();
									if (emutatedMutantTo != null) {
										EObject objectMutantTo =  ModelManager.getObjectByName(mutant, emutatedMutantTo);
										if (objectMutantTo != null) {
											mutRef.setMutantTo(objectMutantTo);
										}
									}
									if (mutRef instanceof ReferenceSwap) {
										EObject emutatedOtherFrom = ((ReferenceSwap) mutRef).getOtherFrom();
										if (emutatedOtherFrom != null) {
											EObject objectOtherFrom = ModelManager.getObjectByPartialID(seed, EcoreUtil.getIdentification(emutatedOtherFrom));
											if (objectOtherFrom != null) {
												((ReferenceSwap) mutRef).setOtherFrom(objectOtherFrom);
											}
										}
										EObject emutatedOtherTo = ((ReferenceSwap) mutRef).getOtherTo();
										if (emutatedOtherTo != null) {
											EObject objectOtherTo = ModelManager.getObjectByPartialID(seed, EcoreUtil.getIdentification(emutatedOtherTo));
											if (objectOtherTo != null) {
												((ReferenceSwap) mutRef).setOtherTo(objectOtherTo);
											}
										}
									}
									List<EObject> emutatedObjects = new ArrayList<EObject>();
									for (EObject emutatedOb : mutRef.getObject()) {
										EObject ob = ModelManager.getObjectByName(seed, emutatedOb);
										if (ob != null) {
											emutatedObjects.add(ob);
										}
										else {
											emutatedObjects.add(emutatedOb);
										}
									}
									mutRef.getObject().clear();
									mutRef.getObject().addAll(emutatedObjects);
									List<EObject> emutatedMutantObjects = new ArrayList<EObject>();
									for (EObject emutatedMutantOb : mutRef.getMutantObject()) {
										EObject ob = ModelManager.getObjectByName(mutant, emutatedMutantOb);
										if (ob != null) {
											emutatedMutantObjects.add(ob);
										}
										else {
											emutatedMutantObjects.add(emutatedMutantOb);
										}
									}
									mutRef.getMutantObject().clear();
									mutRef.getMutantObject().addAll(emutatedMutantObjects);
								}
							}
						}
						if (mut instanceof ObjectRetyped) {
							List<EObject> emuts = ((ObjectRetyped) mut).getObject();
							if (emuts.size() > 0) {
								EObject emutated = null;
								if (emuts.get(0).eIsProxy()) {
									emutated = EcoreUtil.resolve(emuts.get(0), seed);
								}
								else {
									emutated = emuts.get(0);
								}
								EObject object = ModelManager.getObjectByName(seed, emutated);
								if (object != null) {
									emuts.set(0, object);
									mutVersion = mutFilename;
								}
								else {
									object = ModelManager.getObject(mutant, emutated);
									if (object != null) {
										emuts.set(0, object);
										mutVersion = mutFilename;
									}
									else {
										if ((mutPaths != null) && (packages != null)) {
											object = null;
											for (String mutatorPath : mutPaths) {
												Resource mutantvs = ModelManager.loadModelNoException(packages, mutatorPath);
												object = ModelManager.getObject(mutantvs, emutated);
												if (object != null) {
													mutVersion = mutatorPath;
													break;
												}
												try {
													mutantvs.unload();
												} catch (Exception e) {
												}
											}
											if (object != null) {
												emuts.set(0, object);
											}
										}
									}
								}
							}
						}
						if (mutVersion.length() > 0) {
							Resource activeVersion = ModelManager.loadModelNoException(packages, mutVersion);
							createMutantVersionRegistry(packages, pastVersions, activeVersion, mutVersion, mut);
							pastVersions.add(activeVersion);
							lastVersion = activeVersion;
						}
						try {
							lastVersion.unload();
						} catch (Exception e) {
						}
					}
					try {
						mutant.unload();
					} catch (Exception e) {
					}
					File registryFolder = null;
					if (fromBlocks.size() == 0) {
						registryFolder = new File(
								hashmapModelFilenames.get(modelFilename) + "/" + block + "/registry");
					} else {
						registryFolder = new File(hashmapModelFilenames.get(modelFilename) + "/" + block + '/' + hashmapModelFolders.get(modelFilename) + "/registry");
					}
					if (registryFolder.exists() != true) {
						registryFolder.mkdir();
					}
					String registryFilename = null;
					int mutIndex = Integer.parseInt(mutFilename.substring(mutFilename.lastIndexOf("Output") + "Output".length(), mutFilename.indexOf(".model")));
					if (fromBlocks.size() == 0) {
						registryFilename = hashmapModelFilenames.get(modelFilename)	+ "/" + block + "/registry/" + "Output" + mutIndex + "Registry.model";
					} else {
						registryFilename = hashmapModelFilenames.get(modelFilename) + "/" + block + '/'	+ hashmapModelFolders.get(modelFilename) + "/registry/" + "Output" + mutIndex + "Registry.model";
					}
					ModelManager.createModel(muts, registryFilename);

					if (reverse == true && save == true) {
						List<EPackage> registryPackages = new ArrayList<EPackage>();
						if (muts.getMuts().size() > 0) {
							registryPackages.add(muts.getMuts().get(0).eClass().getEPackage());
							Resource currentRegistry = ModelManager.loadModelNoException(registryPackages, registryFilename);
							List<EObject> mutations = MutatorUtils.getMutations(ModelManager.getObjects(currentRegistry));
							for (EObject mutation : mutations) {
								String text = "";
								List<EClass> superTypes = mutation.eClass().getEAllSuperTypes();
								boolean flag = false;
								for (EClass cl : superTypes) {
									if (cl.getName().equals("AppMutation")) {
										flag = true;
										break;
									}
								}
								if (flag == true) {
									if (mutation instanceof InformationChanged) {
										InformationChanged modify = (InformationChanged) mutation;
										EObject modifiedObject = ModelManager.getObjectByURIEnding(mutant, EcoreUtil.getURI(modify.getObject())); 
										List<AttributeChanged> attChanges = modify.getAttChanges();
										for (AttributeChanged attChange : attChanges) {
											EMFUtils.setAttribute(packages.get(0), modifiedObject, attChange.getAttName(), attChange.getOldVal());
										}
									}
									if (mutation instanceof TargetReferenceChanged) {
										TargetReferenceChanged modifyRef = (TargetReferenceChanged) mutation;
										EObject modifiedObject = ModelManager.getObjectByURIEnding(mutant, EcoreUtil.getURI(modifyRef.getObject().get(0)));
										//ModelManager.setReference(modifyRef.getRefName(), modifiedObject, modifyRef.getOldTo());
										EMFUtils.setReference(packages.get(0), modifiedObject, modifyRef.getRefName(), ModelManager.getObject(mutant, modifyRef.getOldTo()));
									}
								}
								String reverseFilename = mutFilename.replace(".model", "/" + block + "/Reverse.model");
								ModelManager.saveOutModel(mutant, reverseFilename);
							}

							for (String fromBlock : fromBlocks) {
								String previousRegistryFilename = modelFilename.replaceAll("\\\\", "/");
								previousRegistryFilename = previousRegistryFilename.substring(0, previousRegistryFilename.lastIndexOf("/")) + "/registry/" + previousRegistryFilename.substring(previousRegistryFilename.lastIndexOf("/") + "/".length(), previousRegistryFilename.length());
								previousRegistryFilename = previousRegistryFilename.replace(".model", "Registry.model");
								Resource previousRegistry = ModelManager.loadModelNoException(registryPackages, previousRegistryFilename);
								mutations = MutatorUtils.getMutations(ModelManager.getObjects(previousRegistry));
								mutant = ModelManager.loadModelNoException(packages, mutFilename);
								for (EObject mutation : mutations) {
									String text = "";
									List<EClass> superTypes = mutation.eClass().getEAllSuperTypes();
									boolean flag = false;
									for (EClass cl : superTypes) {
										if (cl.getName().equals("AppMutation")) {
											flag = true;
											break;
										}
									}
									if (flag == true) {
										if (mutation instanceof InformationChanged) {
											InformationChanged modify = (InformationChanged) mutation;
											EObject modifiedObject = ModelManager.getObjectByURIEnding(mutant, EcoreUtil.getURI(modify.getObject())); 
											List<AttributeChanged> attChanges = modify.getAttChanges();
											for (AttributeChanged attChange : attChanges) {
												EMFUtils.setAttribute(packages.get(0), modifiedObject, attChange.getAttName(), attChange.getOldVal());
											}
										}
										if (mutation instanceof TargetReferenceChanged) {
											TargetReferenceChanged modifyRef = (TargetReferenceChanged) mutation;
											EObject modifiedObject = ModelManager.getObjectByURIEnding(mutant, EcoreUtil.getURI(modifyRef.getObject().get(0)));
											//ModelManager.setReference(modifyRef.getRefName(), modifiedObject, modifyRef.getOldTo());
											EMFUtils.setReference(packages.get(0), modifiedObject, modifyRef.getRefName(), ModelManager.getObject(mutant, modifyRef.getOldTo()));
										}
									}
									String reverseFilename = mutFilename.replace(".model", "/" + fromBlock + "/Reverse.model");
									ModelManager.saveOutModel(mutant, reverseFilename);
								}
								Bundle bundle = Platform.getBundle("wodel.models");
								URL fileURL = bundle.getEntry("/model/MutatorEnvironment.ecore");
								String ecore = FileLocator.resolve(fileURL).getFile();
								List<EPackage> ecorePackages = ModelManager.loadMetaModel(ecore);
								String xmiFileName = "file:/" + ModelManager.getOutputPath(cls) + "/" + ModelManager.getMutatorName(cls).replace(".mutator", ".model");
								Resource program = ModelManager.loadModelNoException(ecorePackages, URI.createURI(xmiFileName).toFileString());
								List<EObject> blocks = ModelManager.getObjectsOfType("Block", program);
								for (String prevBlock : fromBlocks) {
									EObject previousBlock = null;
									for (EObject b : blocks) {
										if (ModelManager.getStringAttribute("name", b).equals(prevBlock)) {
											previousBlock = b;
											break;
										}
									}
									String iterateModelFilename = modelFilename;
									String iterateFromBlock = fromBlock;
									while (previousBlock != null) {
										List<EObject> from = ModelManager.getReferences("from", previousBlock);
										if (from.size() == 0) {
											break;
										}
										for (EObject f : from) {
											String fName = ModelManager.getStringAttribute("name", f);
											String previousModelFilename = iterateModelFilename.replaceAll("\\\\", "/");
											previousModelFilename = previousModelFilename.substring(0, previousModelFilename.lastIndexOf("/"));
											previousModelFilename = previousModelFilename.replace("/" + iterateFromBlock + "/", "/");
											previousModelFilename = previousModelFilename + ".model";
											if (previousModelFilename.contains("/" + fName + "/")) {
												previousRegistryFilename = previousModelFilename.substring(0, previousModelFilename.lastIndexOf("/")) + "/registry/" + previousModelFilename.substring(previousModelFilename.lastIndexOf("/") + "/".length(), previousModelFilename.length());
												previousRegistryFilename = previousRegistryFilename.replace(".model", "Registry.model");
												Resource previousRegistryF = ModelManager.loadModelNoException(registryPackages, previousRegistryFilename);
												mutations = MutatorUtils.getMutations(ModelManager.getObjects(previousRegistryF));
												Resource mutantF = ModelManager.loadModelNoException(packages, mutFilename);
												for (EObject mutation : mutations) {
													String text = "";
													List<EClass> superTypes = mutation.eClass().getEAllSuperTypes();
													boolean flag = false;
													for (EClass cl : superTypes) {
														if (cl.getName().equals("AppMutation")) {
															flag = true;
															break;
														}
													}
													if (flag == true) {
														if (mutation instanceof InformationChanged) {
															InformationChanged modify = (InformationChanged) mutation;
															EObject modifiedObject = ModelManager.getObjectByURIEnding(mutantF, EcoreUtil.getURI(modify.getObject())); 
															List<AttributeChanged> attChanges = modify.getAttChanges();
															for (AttributeChanged attChange : attChanges) {
																EMFUtils.setAttribute(packages.get(0), modifiedObject, attChange.getAttName(), attChange.getOldVal());
															}
														}
														if (mutation instanceof TargetReferenceChanged) {
															TargetReferenceChanged modifyRef = (TargetReferenceChanged) mutation;
															EObject modifiedObject = ModelManager.getObjectByURIEnding(mutantF, EcoreUtil.getURI(modifyRef.getObject().get(0)));
															//ModelManager.setReference(modifyRef.getRefName(), modifiedObject, modifyRef.getOldTo());
															EMFUtils.setReference(packages.get(0), modifiedObject, modifyRef.getRefName(), ModelManager.getObject(mutantF, modifyRef.getOldTo()));
														}
													}
													String reverseFilename = mutFilename.replace(".model", "/" + fName + "/Reverse.model");
													ModelManager.saveOutModel(mutantF, reverseFilename);
												}
												for (EObject b : blocks) {
													if (ModelManager.getStringAttribute("name", b).equals(fName)) {
														previousBlock = b;
														break;
													}
												}
												iterateModelFilename = previousModelFilename;
												iterateFromBlock = fName;
												try {
													previousRegistryF.unload();
													mutantF.unload();
												} catch (Exception e) {
												}
											}
										}
									}
								}
								try {
									program.unload();
									previousRegistry.unload();
									mutant.unload();
								} catch (Exception e) {
								}
							}
							try {
								currentRegistry.unload();
							} catch (Exception e) {
							}
						}
					}
				}
			}
			else {
				// CODE TO DELETE STORED MUTANT VERSIONS
			}
		}
		return isRepeated;

	}
*/

	
	/**
	 * Finds the object for the registry
	 * @param seed
	 * @param object
	 * @param objectByID
	 * @param objectByURI
	 * @param mutPaths
	 * @param packages
	 * @return
	 */
	/*
	public static EObject findEObjectForRegistry(Resource seed, Resource mutant, EObject object, EObject objectByID, EObject objectByURI, List<String> mutPaths, List<EPackage> packages) {
		if (object != null && ModelManager.getObject(seed, object) != null) {
			return ModelManager.getObject(seed, object);
		}
		if (objectByID != null && ModelManager.getObject(seed, objectByID) != null) {
			EObject o = ModelManager.getObject(seed, objectByID);
			if (o != null) {
				if (o.eIsProxy()) {
					return EcoreUtil.resolve(o, seed);
				}
				else {
					return o;
				}
			}
		}
		if (objectByURI != null && ModelManager.getObject(seed, objectByURI) != null) {
			EObject o = ModelManager.getObject(seed, objectByURI);
			if (o != null) {
				if (o.eIsProxy()) {
					return EcoreUtil.resolve(o, seed);
				}
				else {
					return o;
				}
			}
		}
		if (object != null && ModelManager.getObject(mutant, object) != null) {
			return ModelManager.getObject(mutant, object);
		}
		if (objectByID != null && ModelManager.getObject(mutant, objectByID) != null) {
			EObject o = ModelManager.getObject(mutant, objectByID);
			if (o != null) {
				if (o.eIsProxy()) {
					return EcoreUtil.resolve(o, mutant);
				}
				else {
					return o;
				}
			}
		}
		if (objectByURI != null && ModelManager.getObject(mutant, objectByURI) != null) {
			EObject o = ModelManager.getObject(mutant, objectByURI);
			if (o != null) {
				if (o.eIsProxy()) {
					return EcoreUtil.resolve(o, mutant);
				}
				else {
					return o;
				}
			}
		}
		if ((mutPaths != null) && (packages != null)) {
			try {
				Resource mtnt = null;
				EObject obj = null;
				for (String mutatorPath : mutPaths) {
					mtnt = ModelManager.loadModel(packages, mutatorPath);
					if (object != null) {
						obj = ModelManager.getObject(mtnt, object);
						if (obj != null) {
							break;
						}
					}
					if (obj == null && objectByID != null)  {
						EObject o = ModelManager.getObject(mtnt, objectByID);
						if (o != null) {
							if (o.eIsProxy()) {
								obj = EcoreUtil.resolve(o, mtnt);
							}
							else {
								obj = o;
							}
						}
					}
					if (obj == null && objectByURI != null)  {
						EObject o = ModelManager.getObject(mtnt, objectByURI);
						if (o != null) {
							if (o.eIsProxy()) {
								obj = EcoreUtil.resolve(o, mtnt);
							}
							else {
								obj = o;
							}
						}
					}
					//Reload input
					try {
						mtnt.unload();
						mtnt.load(null); 
					} catch (Exception e) {}
				}
				if (obj != null) {
					return obj;
				}
				else if (object != null) {
					for (String mutatorPath : mutPaths) {
						mtnt = ModelManager.loadModel(packages, mutatorPath);
						EMFDiff.ModelDelta delta = EMFDiff.findAddedAndRemovedEObjects(seed, mtnt);
						if (delta != null && delta.getAdded().size() > 0) {
							return delta.getAdded().get(0);
						}
						if (delta != null && delta.getRemoved().size() > 0) {
							return delta.getRemoved().get(0);
						}
						IComparisonScope scope = new DefaultComparisonScope(seed, mtnt, null);
						Comparison comparison = EMFCompare.builder().build().compare(scope);
						List<Diff> differences = comparison.getDifferences();
						for (Diff diff : differences) {
							if (diff instanceof ReferenceChange) {
								obj = ((ReferenceChange) diff).getValue();
								if (obj != null) {
									if (obj.eClass().getName().equals(object.eClass().getName())) {
										return obj;
									}
								}
							}
						}
						//Reload input
						try {
							mtnt.unload();
							mtnt.load(null); 
						} catch (Exception e) {}
					}
				}
			} catch (ModelNotFoundException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
		}
		return null;
	}
	*/
	
	/**
	 * Mutant registry generation
	 * (standalone Wodel program with blocks)
	 *
	 * @param metamodel
	 *            Metamodel path. Retained for API compatibility.
	 * @param packages
	 *            Domain metamodel packages.
	 * @param registeredPackages
	 *            Globally registered EPackages.
	 * @param localRegisteredPackages
	 *            Locally registered EPackages.
	 * @param seed
	 *            Original seed model. Caller-owned Resource.
	 * @param model
	 *            Generated mutant model. Caller-owned Resource.
	 * @param rules
	 *            OCL constraints.
	 * @param muts
	 *            Applied mutations.
	 * @param modelFilename
	 *            Source model filename.
	 * @param mutFilename
	 *            Generated mutant filename.
	 * @param registry
	 *            Whether registry generation is enabled.
	 * @param hashsetMutantsBlock
	 *            Mutants generated for this block.
	 * @param hashmapModelFilenames
	 *            Output directories by source model.
	 * @param hashmapModelFolders
	 *            Block-dependent model folders.
	 * @param block
	 *            Current mutation block.
	 * @param fromBlocks
	 *            Blocks on which the current block depends.
	 * @param n
	 *            Mutant index holder. Retained for API compatibility.
	 * @param mutPaths
	 *            Intermediate mutation-version paths.
	 * @param hashmapMutVersions
	 *            Mutation versions associated with final mutants.
	 * @param projectName
	 *            Standalone project name.
	 * @param serialize
	 *            Whether generated models are serialized.
	 * @param test
	 *            Wodel-Test integration.
	 * @param classes
	 *            Generated classes.
	 * @param cls
	 *            Generated standalone mutator class.
	 * @param save
	 *            Whether the final mutant must be written to disk.
	 * @param reverse
	 *            Whether reverse models must be generated.
	 *
	 * @return true if the mutant must be discarded; false otherwise.
	 *
	 * @throws MetaModelNotFoundException
	 * @throws ModelNotFoundException
	 * @throws ReferenceNonExistingException
	 * @throws IOException
	 */
	public boolean registryMutantWithBlocksStandalone(
	        String metamodel,
	        List<EPackage> packages,
	        Map<String, EPackage> registeredPackages,
	        Map<String, EPackage> localRegisteredPackages,
	        Resource seed,
	        Resource model,
	        Map<String, List<String>> rules,
	        Mutations muts,
	        String modelFilename,
	        String mutFilename,
	        boolean registry,
	        Set<String> hashsetMutantsBlock,
	        Map<String, String> hashmapModelFilenames,
	        Map<String, String> hashmapModelFolders,
	        String block,
	        List<String> fromBlocks,
	        int[] n,
	        List<String> mutPaths,
	        Map<String, List<String>> hashmapMutVersions,
	        String projectName,
	        boolean serialize,
	        IWodelTest test,
	        Map<String, List<String>> classes,
	        Class<?> cls,
	        boolean save,
	        boolean reverse)
	        throws MetaModelNotFoundException,
	               ModelNotFoundException,
	               ReferenceNonExistingException,
	               IOException {

	    /*
	     * ------------------------------------------------------------
	     * 1. Validate the seed/environment.
	     *
	     * Standalone validation operates directly on the loaded seed.
	     * The textual metamodel path is therefore not needed here.
	     * ------------------------------------------------------------
	     */

	    boolean valid;

	    synchronized (EPACKAGE_REGISTRY_LOCK) {

	        registerMetamodels(
	            registeredPackages,
	            localRegisteredPackages);

	        try {

	            valid =
	                validationStandalone(
	                    seed);
	        }
	        finally {

	            unregisterMetamodels(
	                registeredPackages,
	                localRegisteredPackages);
	        }
	    }

	    if (!valid) {
	        return true;
	    }


	    /*
	     * ------------------------------------------------------------
	     * 2. Non-serialized Wodel-Test path.
	     * ------------------------------------------------------------
	     */

	    if (!serialize) {

	        String className =
	            getFileBaseName(
	                modelFilename);

	        String mutantName =
	            getFileBaseName(
	                mutFilename);

	        boolean generated;

	        synchronized (EPACKAGE_REGISTRY_LOCK) {

	            registerMetamodels(
	                registeredPackages,
	                localRegisteredPackages);

	            try {

	                generated =
	                    test.modelToProject(
	                        className,
	                        model,
	                        block,
	                        mutantName,
	                        projectName,
	                        null);
	            }
	            finally {

	                unregisterMetamodels(
	                    registeredPackages,
	                    localRegisteredPackages);
	            }
	        }

	        if (!generated) {
	            return true;
	        }


	        if (classes != null
	                && !classes.isEmpty()) {

	            String projectPath =
	                Platform.getLocation()
	                    .toFile()
	                    .getPath()
	                    .replace('\\', '/')
	                + "/"
	                + projectName
	                + "/"
	                + className
	                + "/"
	                + block
	                + "/"
	                + mutantName
	                + "/src/";

	            synchronized (CLASSES_LOCK) {

	                WodelUtils.addPathToClasses(
	                    projectName,
	                    classes,
	                    projectPath);
	            }
	        }

	        return false;
	    }


	    /*
	     * ------------------------------------------------------------
	     * 3. Check Wodel/OCL constraints.
	     *
	     * This makes the block-aware standalone method consistent
	     * with registryMutantStandalone(...).
	     * ------------------------------------------------------------
	     */

	    boolean matches;

	    synchronized (EPACKAGE_REGISTRY_LOCK) {

	        registerMetamodels(
	            registeredPackages,
	            localRegisteredPackages);

	        try {

	            matches =
	                matchesOCL(
	                    model,
	                    rules);
	        }
	        finally {

	            unregisterMetamodels(
	                registeredPackages,
	                localRegisteredPackages);
	        }
	    }

	    if (!matches) {
	        return true;
	    }


	    /*
	     * ------------------------------------------------------------
	     * 4. Ensure the final mutant destination exists.
	     *
	     * Creating the parent of mutFilename is safer than rebuilding
	     * the block hierarchy manually in several steps.
	     * ------------------------------------------------------------
	     */

	    File mutantFile =
	        new File(
	            mutFilename);

	    File mutantFolder =
	        mutantFile.getParentFile();

	    if (mutantFolder != null
	            && !mutantFolder.exists()
	            && !mutantFolder.mkdirs()
	            && !mutantFolder.isDirectory()) {

	        throw new IllegalStateException(
	            "Cannot create mutant output directory: "
	            + mutantFolder);
	    }


	    /*
	     * ------------------------------------------------------------
	     * 5. Save the final mutant.
	     *
	     * IMPORTANT:
	     *
	     * model and seed are caller-owned. Neither Resource is
	     * unloaded here.
	     * ------------------------------------------------------------
	     */

	    if (save) {

	        ModelManager.saveOutModel(
	            model,
	            mutFilename);

	        if (!mutantFile.isFile()) {
	            return true;
	        }
	    }


	    /*
	     * If registry/reverse generation requires the disk model,
	     * ensure that it exists when the caller requested save=false.
	     */
	    if (!save
	            && (registry || reverse)
	            && !mutantFile.isFile()) {

	        throw new IllegalStateException(
	            "Registry/reverse generation requires an existing "
	            + "mutant file when save == false: "
	            + mutFilename);
	    }


	    /*
	     * ------------------------------------------------------------
	     * 6. The standalone variant performs no project-specific
	     *    different/equivalent validation here.
	     *
	     * The old implementation simply forced:
	     *
	     *     isValid      = true;
	     *     isRepeated   = false;
	     *     isEquivalent = false;
	     *
	     * so these state variables are unnecessary.
	     * ------------------------------------------------------------
	     */

	    if (hashsetMutantsBlock != null) {

	        hashsetMutantsBlock.add(
	            mutFilename);
	    }


	    /*
	     * ------------------------------------------------------------
	     * 7. Registry generation.
	     *
	     * writeRegistryWithManagedVersions(...) owns ONLY Resources
	     * that it loads internally.
	     *
	     * All such Resources remain alive until the registry has been
	     * completely serialized.
	     * ------------------------------------------------------------
	     */

	    if (registry
	            && muts != null) {

	        rememberMutationVersions(
	            hashmapMutVersions,
	            mutFilename,
	            mutPaths);


	        List<String> safeFromBlocks =
	            fromBlocks != null
	                ? fromBlocks
	                : Collections.emptyList();


	        String registryFilename =
	            buildRegistryFilename(
	                hashmapModelFilenames,
	                hashmapModelFolders,
	                modelFilename,
	                block,
	                safeFromBlocks,
	                mutFilename);


//	        if (muts.getMuts().isEmpty()) {
//
//	            /*
//	             * Preserve support for explicitly requested empty
//	             * mutation registries.
//	             */
//	            ModelManager.createModel(
//	                muts,
//	                registryFilename);
//	        }
//	        else {
//
//	            writeRegistryWithManagedVersions(
//	                packages,
//	                seed,
//	                model,
//	                muts,
//	                mutFilename,
//	                mutPaths,
//	                registryFilename);
//	        }
	        
	        Mutations registrySnapshot =
	        	    copyMutationsForRegistry(
	        	        muts);

	        	if (registrySnapshot == null) {
	        	    throw new IllegalStateException(
	        	        "Cannot create registry snapshot");
	        	}

	        	if (registrySnapshot.getMuts()
	        	        .isEmpty()) {

	        	    ModelManager.createModel(
	        	        registrySnapshot,
	        	        registryFilename);
	        	}
	        	else {

	        	    writeRegistryWithManagedVersions(
	        	        packages,
	        	        seed,
	        	        model,
	        	        registrySnapshot,
	        	        mutFilename,
	        	        mutPaths,
	        	        registryFilename);
	        	}


	        /*
	         * --------------------------------------------------------
	         * 8. Reverse generation.
	         *
	         * This uses the common resource-safe implementation we
	         * extracted from registryMutantWithBlocks(...).
	         * --------------------------------------------------------
	         */

	        if (reverse
	                && save
	                && !muts.getMuts().isEmpty()) {

	            generateReverseModels(
	                packages,
	                muts,
	                registryFilename,
	                modelFilename,
	                mutFilename,
	                block,
	                safeFromBlocks,
	                cls);
	        }
	    }


	    return false;
	}
	
	private static EObject findRegistryObjectInResource(
	        Resource resource,
	        EObject... candidates) {

	    if (resource == null
	            || candidates == null) {

	        return null;
	    }


	    for (EObject candidate :
	            candidates) {

	        if (candidate == null) {
	            continue;
	        }


	        EObject found =
	            ModelManager.getObject(
	                resource,
	                candidate);

	        if (found == null) {
	            continue;
	        }


	        if (found.eIsProxy()) {

	            EObject resolved =
	                EcoreUtil.resolve(
	                    found,
	                    resource);

	            if (resolved != null
	                    && !resolved.eIsProxy()) {

	                found = resolved;
	            }
	        }


	        /*
	         * Do not accidentally return an EObject from a foreign
	         * Resource. The caller expects a seed/mutant-local object.
	         */
	        if (found.eResource() == resource) {
	            return found;
	        }
	    }


	    return null;
	}
	
	private static final ThreadLocal<Map<String, Resource>> REGISTRY_LOOKUP_RESOURCES = new ThreadLocal<Map<String, Resource>>();

	public static void beginRegistryLookupResources() {
		endRegistryLookupResources();
		REGISTRY_LOOKUP_RESOURCES.set(new LinkedHashMap<String, Resource>());
	}

	private static Resource getOrLoadRegistryLookupResource(List<EPackage> packages, String path)
			throws ModelNotFoundException {

		if (path == null || path.isBlank()) {
			return null;
		}

		Map<String, Resource> cache = REGISTRY_LOOKUP_RESOURCES.get();

		if (cache == null) {
			cache = new LinkedHashMap<String, Resource>();
			REGISTRY_LOOKUP_RESOURCES.set(cache);
		}

		Resource resource = cache.get(path);

		if (resource == null) {
			resource = ModelManager.loadModelNoException(packages, path);

			if (resource != null) {
				cache.put(path, resource);
			}
		}

		return resource;
	}

	public static void endRegistryLookupResources() {

		Map<String, Resource> cache = REGISTRY_LOOKUP_RESOURCES.get();

		try {
			if (cache != null) {
				disposeTemporaryResources(cache.values());

				cache.clear();
			}
		} finally {
			REGISTRY_LOOKUP_RESOURCES.remove();
		}
	}
	
	public static int mutationMark(
	        Mutations muts) {

	    return muts == null
	        ? 0
	        : muts.getMuts().size();
	}

	public static void rollbackMutations(
	        Mutations muts,
	        int mark) {

	    if (muts == null) {
	        return;
	    }

	    while (muts.getMuts().size() > mark) {
	        muts.getMuts().remove(
	            muts.getMuts().size() - 1);
	    }
	}
	
	public static Mutations copyMutationsForRegistry(
	        Mutations source) {

	    if (source == null) {
	        return null;
	    }

	    EcoreUtil.Copier copier =
	        new EcoreUtil.Copier(
	            true,
	            true);

	    Mutations copy =
	        (Mutations) copier.copy(source);

	    copier.copyReferences();

	    return copy;
	}

	/**
	 * Finds an EObject corresponding to a mutated object so that it can
	 * be stored in the applied-mutation registry.
	 *
	 * <p>The lookup order is deliberately:</p>
	 *
	 * <ol>
	 *   <li>Direct object in the seed.</li>
	 *   <li>Object identified by ID in the seed.</li>
	 *   <li>Object identified by URI in the seed.</li>
	 *   <li>Direct object in the mutant.</li>
	 *   <li>Object identified by ID in the mutant.</li>
	 *   <li>Object identified by URI in the mutant.</li>
	 *   <li>Intermediate mutation models.</li>
	 *   <li>Structural EMF comparison as a last resort.</li>
	 * </ol>
	 *
	 * <p>Trying the seed first is especially important for deletion
	 * operators because the deleted EObject no longer exists in the
	 * resulting mutant.</p>
	 *
	 * @param seed
	 *     original model resource
	 * @param mutant
	 *     mutated model resource
	 * @param object
	 *     directly referenced mutated object
	 * @param objectByID
	 *     alternative identification of the object by ID
	 * @param objectByURI
	 *     alternative identification of the object by URI
	 * @param mutPaths
	 *     optional intermediate mutation-model paths
	 * @param packages
	 *     metamodel packages used for loading intermediate models
	 *
	 * @return
	 *     the recovered EObject, or {@code null} if it cannot be found
	 */
	public static EObject findEObjectForRegistry(
	        Resource seed,
	        Resource mutant,
	        EObject object,
	        EObject objectByID,
	        EObject objectByURI,
	        List<String> mutPaths,
	        List<EPackage> packages) {

	    /*
	     * Important ownership rule:
	     *
	     * This helper must NOT load mutation-version Resources.
	     *
	     * If the EObject cannot be recovered from the already-owned
	     * seed or mutant, return the best logical handle available.
	     *
	     * writeRegistryWithManagedVersions(...) will later resolve
	     * that handle against mutPaths using its managed Resource cache.
	     */

	    EObject found =
	        findRegistryObjectInResource(
	            seed,
	            object,
	            objectByID,
	            objectByURI);

	    if (found != null) {
	        return found;
	    }


	    found =
	        findRegistryObjectInResource(
	            mutant,
	            object,
	            objectByID,
	            objectByURI);

	    if (found != null) {
	        return found;
	    }


	    /*
	     * Prefer an identification/URI representation if available,
	     * because it normally survives model cloning better than an
	     * arbitrary detached EObject.
	     */
	    if (objectByURI != null) {
	        return objectByURI;
	    }

	    if (objectByID != null) {
	        return objectByID;
	    }

	    return object;
	}

	/**
	 * Finds the objects for the registry
	 * @param seed
	 * @param mut
	 * @param mutPaths
	 * @param packages
	 * @return
	 */
/*
	public static List<EObject> findEObjectsForRegistry(Resource seed, Resource mutant, wodel.utils.commands.Mutator mut, List<String> mutPaths, List<EPackage> packages) {
		List<EObject> objects = new ArrayList<EObject>();
		List<EObject> direct = mut.getObjects();
		List<EObject> referenced = mut.getObjectsByIdentification();
		int i = 0;
		for (EObject obj : mut.getObjects()) {
			if (ModelManager.getObject(seed, obj) != null) {
				objects.add(ModelManager.getObject(seed, obj));
			}
			else if (referenced != null && referenced.size() > i) {
				EObject oo = ModelManager.getObject(seed, referenced.get(i));
				if (oo != null) {
					if (oo.eIsProxy()) {
						objects.add(EcoreUtil.resolve(oo, seed));
					}
					else {
						objects.add(oo);
					}
				}
				else if (ModelManager.getObject(mutant, obj) != null) {
					objects.add(ModelManager.getObject(mutant, obj));
				}
				else if (referenced != null && referenced.size() > i) {
					EObject ooo = ModelManager.getObject(mutant, referenced.get(i));
					if (ooo != null) {
						if (ooo.eIsProxy()) {
							objects.add(EcoreUtil.resolve(oo, mutant));
						}
						else {
							objects.add(oo);
						}
					}
					else {
						if ((mutPaths != null) && (packages != null)) {
							try {
								Resource mtnt = null;
								EObject object = null;
								for (String mutatorPath : mutPaths) {
									mtnt = ModelManager.loadModel(packages, mutatorPath);
									object = ModelManager.getObject(mtnt, obj);
									if (object != null) {
										break;
									}
									else {
										List<EObject> lo = mut.getObjectsByIdentification();
										for (EObject ob : lo) {
											EObject o = ModelManager.getObject(mtnt, ob);
											if (o != null) {
												if (o.eIsProxy()) {
													object = EcoreUtil.resolve(o, mtnt);
												}
												else {
													object = o;
												}
											}
										}
									}
									//Reload input
									try {
										mtnt.unload();
										mtnt.load(null); 
									} catch (Exception e) {}
								}
								if (object != null) {
									objects.add(object);
								}
							} catch (ModelNotFoundException e) {
								// TODO Auto-generated catch block
								e.printStackTrace();
							}
						}
					}
				}
			}
			i++;
		}
		return objects;
	}
*/
	/**
	 * Finds the EObjects associated with a mutator for inclusion
	 * in the applied-mutation registry.
	 *
	 * <p>The lookup order for each mutated object is:</p>
	 *
	 * <ol>
	 *   <li>Direct object in the seed model.</li>
	 *   <li>Identification object in the seed model.</li>
	 *   <li>Direct object in the mutant model.</li>
	 *   <li>Identification object in the mutant model.</li>
	 *   <li>Direct/identified object in one of the mutation-path models.</li>
	 * </ol>
	 *
	 * <p>This ordering is important. In particular, removed objects
	 * should normally still be recoverable from the seed, whereas
	 * newly created objects may only exist in the mutant.</p>
	 *
	 * @param seed
	 *     original seed resource
	 * @param mutant
	 *     generated mutant resource
	 * @param mut
	 *     Wodel mutator containing the affected objects
	 * @param mutPaths
	 *     optional paths to intermediate mutation models
	 * @param packages
	 *     metamodel packages used to load intermediate models
	 *
	 * @return
	 *     the objects that could be recovered for the registry
	 */
	public static List<EObject> findEObjectsForRegistry(
	        Resource seed,
	        Resource mutant,
	        wodel.utils.commands.Mutator mut,
	        List<String> mutPaths,
	        List<EPackage> packages) {

	    List<EObject> result =
	        new ArrayList<>();

	    if (mut == null) {
	        return result;
	    }


	    List<EObject> directObjects =
	        mut.getObjects();

	    if (directObjects == null
	            || directObjects.isEmpty()) {

	        return result;
	    }


	    List<EObject> identifiedObjects =
	        mut.getObjectsByIdentification();


	    for (int i = 0;
	            i < directObjects.size();
	            i++) {

	        EObject direct =
	            directObjects.get(i);

	        EObject identified =
	            identifiedObjects != null
	                    && i < identifiedObjects.size()
	                ? identifiedObjects.get(i)
	                : null;


	        EObject found =
	            findRegistryObjectInResource(
	                seed,
	                direct,
	                identified);

	        if (found == null) {

	            found =
	                findRegistryObjectInResource(
	                    mutant,
	                    direct,
	                    identified);
	        }


	        /*
	         * If it cannot yet be resolved, retain a logical handle.
	         *
	         * Do NOT load mutPaths here.
	         */
	        if (found == null) {

	            found =
	                identified != null
	                    ? identified
	                    : direct;
	        }


	        if (found != null) {

	            result.add(
	                found);
	        }
	    }


	    return result;
	}
	
	/**
	 * Counts the number of commands inside the composite mutator.
	 */
	public static int mutatorSize(CompositeMutator cmut) {
		int count = 0;
		for (Mutator c : cmut.getCommands()) {
			if (c instanceof CompositeMutator) {
				count += mutatorSize((CompositeMutator) c);
			} else {
				count++;
			}
		}
		return count;
	}

	/**
	 * Counts the number of composite mutators inside the composite mutator.
	 */
	public static int compositeMutatorSize(CompositeMutator cmut) {
		int count = 1;
		for (Mutator c : cmut.getCommands()) {
			if (c instanceof CompositeMutator) {
				count += compositeMutatorSize((CompositeMutator) c);
			}
		}
		return count;
	}

	/**
	 * Counts the number of commands inside the Wodel program.
	 */
	public static int mutatorEnvironmentSize(MutatorEnvironment env) {
		int count = 0;
		for (Mutator c : env.getCommands()) {
			if (c instanceof CompositeMutator) {
				count++;
				count += compositeMutatorSize((CompositeMutator) c);
			}
		}
		return count;
	}
	
	/**
	 * Gets mutation objects from the registry
	 */
	public static List<EObject> getMutations(List<EObject> objects) {
		List<EObject> mutations = new ArrayList<EObject>();
		for (EObject obj : objects) {
			String name = obj.eClass().getName();
			for (String registryMutationType : registryMutationTypes) {
				if (name.equals(registryMutationType)) {
					mutations.add(obj);
					break;
				}
			}
		}
		
		return mutations;
	}
	
	/**
	 * Gets mutator commands by block
	 */
	public static Map<String, List<EObject>> getBlockCommands(Resource program) {
		Map<String, List<EObject>> commands = new LinkedHashMap<String, List<EObject>>();
		try {
			EObject root = ModelManager.getRoot(program);
			List<EObject> blocks = ModelManager.getReferences("blocks", root);
			if (blocks != null) {
				if (blocks.size() > 0) {
					for (EObject block : blocks) {
						String name = null;
						List<EObject> listEObjects = null;
						for (EAttribute att : block.eClass().getEAllAttributes()) {
							if (att.getName().equals("name")) {
								name = (String) block.eGet(att);
								break;
							}
						}
						if (commands.containsKey(name) == true) {
							listEObjects = commands.get(name);
						}
						else {
							listEObjects = new ArrayList<EObject>();
						}
						List<EObject> coms = ModelManager.getReferences("commands", block);
						if (coms != null) {
							if (coms.size() > 0) {
								for (EObject com : coms) {
									listEObjects.add(com);
								}
							}
						}
						commands.put(name, listEObjects);
					}
				}
			}
		} catch (ReferenceNonExistingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		return commands;
	}
	
	/**
	 * Gets mutator commands
	 */
	public static List<EObject> getCommands(Resource program) {
		List<EObject> commands = new ArrayList<EObject>();
		try {
			EObject root = ModelManager.getRoot(program);
			List<EObject> coms = ModelManager.getReferences("commands", root);
			if (coms != null) {
				if (coms.size() > 0) {
					for (EObject com : coms) {
						commands.add(com);
					}
				}
			}
		} catch (ReferenceNonExistingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		return commands;
	}
	
	/**
	 * Gets the corresponding seed model for the given mutant
	 */
	public static File getSeedModel(File seed, File mutant, String output) {
		File ret = null;
		String outputPath = output.endsWith("/") ? output.replace("/", File.separator) + seed.getName().replace(".model", "") : output.replace("/", File.separator) + File.separator + seed.getName().replace(".model", "");
		String mutantPath = mutant.getPath();
		String mutantFolder = mutantPath.substring(0, mutantPath.lastIndexOf(File.separator));
		int sub1 = outputPath.length() + 1;
		int sub2 = mutantFolder.length();
		if (sub1 < sub2) {
			String mutantHierarchy = mutantFolder.substring(sub1, sub2);
			if (mutantHierarchy.indexOf(File.separator) != -1) {
				String[] levels = mutantHierarchy.split(Pattern.quote(File.separator));
				if (levels.length == 1) {
					ret = seed;
				}
				else {
					String folders = "";
					for (int i = 1; i < levels.length - 1; i++) {
						folders += levels[i] + File.separator;
					}
					ret = new File(outputPath + File.separator + folders + File.separator + levels[levels.length - 1] + ".model");
				}
			}
			else {
				ret = seed;
			}
		}
		else {
			ret = seed;
		}
		return ret;
	}
	
	private static Expression transformExpression(List<EPackage> packages, Resource model, EObject mutatorExpression, Map<String, EObject> hmObjects) {
		Expression expression = new Expression();
		
		try {
			EObject first = ModelManager.getReference("first", mutatorExpression);
			if (first.eClass().getName().equals("AttributeEvaluation")) {
				EObject value = ModelManager.getReference("value", first);
				if (value.eClass().equals("ObjectAttributeType")) {
					expression.first = new AttributeEvaluation();
					EObject name = ModelManager.getReference("name", first);
					expression.first.operator = String.valueOf(ModelManager.getAttribute("operator", value));
					((AttributeEvaluation) expression.first).values = new ArrayList<Object>();
				}
				else {
					expression.first = new AttributeEvaluation();
					EObject name = ModelManager.getReference("name", first);
					expression.first.name = (String) ModelManager.getStringAttribute("name", name);
					expression.first.operator = String.valueOf(ModelManager.getAttribute("operator", value));
					((AttributeEvaluation) expression.first).values = new ArrayList<Object>();
					((AttributeEvaluation) expression.first).values.add(String.valueOf(value));
					if (value.eClass().getName().equals("StringType")) {
						((AttributeEvaluation) expression.first).type = "String";
					}
					if (value.eClass().getName().equals("DoubleType")) {
						((AttributeEvaluation) expression.first).type = "double";
					}
					if (value.eClass().getName().equals("BooleanType")) {
						((AttributeEvaluation) expression.first).type = "Boolean";
					}
					if (value.eClass().getName().equals("IntegerType")) {
						((AttributeEvaluation) expression.first).type = "int";
					}
					if (value.eClass().getName().equals("MinValueType")) {
						EAttribute att = (EAttribute) ModelManager.getAttribute("attribute", value);
						MinValueConfigurationStrategy min = new MinValueConfigurationStrategy(packages, model, MutatorUtils.getMinTypeName(value), att.getName());
						if (att.getEType().getName().equals("EInt")) {
							((AttributeEvaluation) expression.first).type = "int";
						}
						if (att.getEType().getName().equals("EDouble")) {
							((AttributeEvaluation) expression.first).type = "double";
						}
					}
					if (value.eClass().getName().equals("MaxValueType")) {
						EAttribute att = (EAttribute) ModelManager.getAttribute("attribute", value);
						MaxValueConfigurationStrategy min = new MaxValueConfigurationStrategy(packages, model, MutatorUtils.getMaxTypeName(value), att.getName());
						((AttributeEvaluation) expression.first).values.add(min.getValue().toString());
						if (att.getEType().getName().equals("EInt")) {
							((AttributeEvaluation) expression.first).type = "int";
						}
						if (att.getEType().getName().equals("EDouble")) {
							((AttributeEvaluation) expression.first).type = "double";
						}
					}
					if (value.eClass().getName().equals("ListStringType")) {
						List<String> list = (List<String>) ModelManager.getListStringAttribute("value", value);
						for (String item : list) {
							((AttributeEvaluation) expression.first).values.add(item);
						}
						((AttributeEvaluation) expression.first).type = "String";
					}
					if (value.eClass().getName().equals("ListType")) {
						List<EObject> list = (List<EObject>) ModelManager.getReferences("value", value);
						for (EObject item : list) {
							((AttributeEvaluation) expression.first).values.add(String.valueOf(item));
						}
						((AttributeEvaluation) expression.first).type = "String";
					}
				}
			}
			if (first.eClass().getName().equals("ReferenceEvaluation")) {
				expression.first = new ReferenceEvaluation();
				EObject name = ModelManager.getReference("name", first);
				if (name != null) {
					expression.first.name = ModelManager.getStringAttribute("name", name);
				}
				else {
					expression.first.name = null;
				}
				EObject refName = ModelManager.getReference("refName", first);
				if (refName != null) {
					((ReferenceEvaluation) expression.first).refName = ModelManager.getStringAttribute("name", refName);
					EObject refRefName = ModelManager.getReference("refRefName", first);
					if (refRefName != null) {
						((ReferenceEvaluation) expression.first).refRefName = ModelManager.getStringAttribute("name", refRefName);
					}
				}
				else {
					((ReferenceEvaluation) expression.first).refName = null;
				}
				EObject value = ModelManager.getReference("value", first);
				expression.first.operator = String.valueOf(ModelManager.getAttribute("operator", value));
				if (value == null) {
					((ReferenceEvaluation) expression.first).value = null;
				}
				else if (value.eClass().getName().equals("SpecificObjectSelection")) {
					EObject refType = ModelManager.getReference("refType", first);
					EObject valueRefType = ModelManager.getReference("refType", value);
					EObject objSel = ModelManager.getReference("objSel", value);
					String objSelName = ModelManager.getStringAttribute("name", objSel);
					if (refType == null && valueRefType == null) {
						((ReferenceEvaluation) expression.first).value = new wodel.utils.commands.selection.strategies.SpecificObjectSelection(packages, model, hmObjects.get(objSelName)).getObject();
					}
					else {
						if (refType != null) {
							EObject srcObjExp = hmObjects.get(objSelName);
							String refTypeName = ModelManager.getStringAttribute("name", refType);
					   		for (EReference ref : srcObjExp.eClass().getEAllReferences()) {
					   			if (ref.getName().equals(refTypeName)) {
					   				((ReferenceEvaluation) expression.first).value = srcObjExp.eGet(ref);
					   			}
					   		}
						}
						if (valueRefType != null) {
							EObject srcObjExp = hmObjects.get(objSelName);
							String valueRefTypeName = ModelManager.getStringAttribute("name", valueRefType);
					   		for (EReference ref : srcObjExp.eClass().getEAllReferences()) {
					   			if (ref.getName().equals(valueRefTypeName)) {
					   				((ReferenceEvaluation) expression.first).value = srcObjExp.eGet(ref);
					   			}
					   		}
						}
					}
				}
			}
			expression.operator = new ArrayList<Operator>();
			List<EObject> operators = ModelManager.getReferences("operator", mutatorExpression);
			for (EObject op : operators) {
				Operator operator = new Operator();
				Object literal = ModelManager.getEEnumAttribute("type", op);
				if (literal instanceof EEnumLiteral) {
					operator.type = ((EEnumLiteral) literal).getLiteral();
				}
				else if (literal instanceof LogicOperator) {
					operator.type = ((LogicOperator) literal).getLiteral();
				}
				expression.operator.add(operator);
			}
			expression.second = new ArrayList<Evaluation>();
			List<EObject> secondEvaluations = ModelManager.getReferences("second", mutatorExpression);
			for (EObject mutatorEv : secondEvaluations) {
				Evaluation second = null;
				if (mutatorEv.eClass().getName().equals("AttributeEvaluation")) {
					EObject value = ModelManager.getReference("value", mutatorEv);
					if (value.eClass().getName().equals("ObjectAttributeType")) {
						second = new AttributeEvaluation();
						EObject name = ModelManager.getReference("name", mutatorEv);
						second.name = (String) ModelManager.getStringAttribute("name", name);
						second.operator = String.valueOf(ModelManager.getAttribute("operator", value));
						((AttributeEvaluation) second).values = new ArrayList<Object>();
					}
					else {
						second = new AttributeEvaluation();
						EObject name = ModelManager.getReference("name", mutatorEv);
						second.name = (String) ModelManager.getStringAttribute("name", name);
						second.operator = String.valueOf(ModelManager.getAttribute("operator", value));
						((AttributeEvaluation) second).values = new ArrayList<Object>();
						((AttributeEvaluation) second).values.add(String.valueOf(value));
						if (value.eClass().getName().equals("StringType")) {
							((AttributeEvaluation) second).type = "String";
						}
						if (value.eClass().getName().equals("DoubleType")) {
							((AttributeEvaluation) second).type = "double";
						}
						if (value.eClass().getName().equals("BooleanType")) {
							((AttributeEvaluation) second).type = "Boolean";
						}
						if (value.eClass().getName().equals("IntegerType")) {
							((AttributeEvaluation) second).type = "int";
						}
						if (value.eClass().getName().equals("MinValueType")) {
							EAttribute att = (EAttribute) ModelManager.getAttribute("attribute", value);
							MinValueConfigurationStrategy min = new MinValueConfigurationStrategy(packages, model, MutatorUtils.getMinTypeName(value), att.getName());
							if (att.getEType().getName().equals("EInt")) {
								((AttributeEvaluation) second).type = "int";
							}
							if (att.getEType().getName().equals("EDouble")) {
								((AttributeEvaluation) second).type = "double";
							}
						}
						if (value.eClass().getName().equals("MaxValueType")) {
							EAttribute att = (EAttribute) ModelManager.getAttribute("attribute", value);
							MaxValueConfigurationStrategy min = new MaxValueConfigurationStrategy(packages, model, MutatorUtils.getMaxTypeName(value), att.getName());
							((AttributeEvaluation) second).values.add(min.getValue().toString());
							if (att.getEType().getName().equals("EInt")) {
								((AttributeEvaluation) second).type = "int";
							}
							if (att.getEType().getName().equals("EDouble")) {
								((AttributeEvaluation) second).type = "double";
							}
						}
						if (value.eClass().getName().equals("ListStringType")) {
							List<String> list = (List<String>) ModelManager.getListStringAttribute("value", value);
							for (String item : list) {
								((AttributeEvaluation) second).values.add(item);
							}
							((AttributeEvaluation) second).type = "String";
						}
						if (value.eClass().getName().equals("ListType")) {
							List<EObject> list = (List<EObject>) ModelManager.getReferences("value", value);
							for (EObject item : list) {
								((AttributeEvaluation) second).values.add(String.valueOf(item));
							}
							((AttributeEvaluation) second).type = "String";
						}
					}
				}
				if (mutatorEv.eClass().getName().equals("ReferenceEvaluation")) {
					second = new ReferenceEvaluation();
					EObject name = ModelManager.getReference("name", mutatorEv);
					if (name != null) {
						second.name = ModelManager.getStringAttribute("name", name);
					}
					else {
						second.name = null;
					}
					EObject refName = ModelManager.getReference("refName", mutatorEv);
					if (refName != null) {
						((ReferenceEvaluation) second).refName = ModelManager.getStringAttribute("name", refName);
						EObject refRefName = ModelManager.getReference("refRefName", mutatorEv);
						if (refRefName != null) {
							((ReferenceEvaluation) second).refRefName = ModelManager.getStringAttribute("name", refRefName);
						}
					}
					else {
						((ReferenceEvaluation) second).refName = null;
					}
					Object literal = ModelManager.getEEnumAttribute("operator", mutatorEv);
					if (literal instanceof EEnumLiteral) {
						second.operator = ((EEnumLiteral) literal).getLiteral();
					}
					else if (literal instanceof mutatorenvironment.Operator) {
						second.operator = ((mutatorenvironment.Operator) literal).getLiteral();
					}
					EObject value = ModelManager.getReference("value", mutatorEv);
					if (value == null) {
						((ReferenceEvaluation) second).value = null;
					}
					else if (value.eClass().getName().equals("SpecificObjectSelection")) {
						EObject refType = ModelManager.getReference("refType", mutatorEv);
						EObject valueRefType = ModelManager.getReference("refType", value);
						EObject objSel = ModelManager.getReference("objSel", value);
						String objSelName = ModelManager.getStringAttribute("name", objSel);
						if (refType == null && valueRefType == null) {
							((ReferenceEvaluation) second).value = new wodel.utils.commands.selection.strategies.SpecificObjectSelection(packages, model, hmObjects.get(objSelName)).getObject();
						}
						else {
							if (refType != null) {
								EObject srcObjExp = hmObjects.get(objSelName);
								String refTypeName = ModelManager.getStringAttribute("name", refType);
						   		for (EReference ref : srcObjExp.eClass().getEAllReferences()) {
						   			if (ref.getName().equals(refTypeName)) {
						   				((ReferenceEvaluation) second).value = srcObjExp.eGet(ref);
						   			}
						   		}
							}
							if (valueRefType != null) {
								EObject srcObjExp = hmObjects.get(objSelName);
								String valueRefTypeName = ModelManager.getStringAttribute("name", valueRefType);
						   		for (EReference ref : srcObjExp.eClass().getEAllReferences()) {
						   			if (ref.getName().equals(valueRefTypeName)) {
						   				((ReferenceEvaluation) second).value = srcObjExp.eGet(ref);
						   			}
						   		}
							}
						}
					}
				}
				expression.second.add(second);
			}
		} catch (ReferenceNonExistingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
		return expression;
	}
	
	private static int getNumMutantsByStrategy(List<EPackage> packages, EObject strategy, Resource model, Map<String, EObject> hmObjects) {
		int numMutants = 0;
		
		try {
			if (strategy.eClass().getName().equals("RandomTypeSelection")) {
				EObject type = ModelManager.getReference("type", strategy);
				RandomTypeSelection selection = new RandomTypeSelection(packages, model, ((EClass) type).getName());
				List<EObject> objects = selection.getObjects();
				EObject mutatorExpression = ModelManager.getReference("expression", strategy);
				Expression expression = transformExpression(packages, model, mutatorExpression, hmObjects);

				objects = evaluate(objects, expression);
				numMutants += objects.size();
			}
		} catch (ReferenceNonExistingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
		return numMutants;
	}
	
	private static int getNumMutants(List<EPackage> packages, EObject mutator, Resource model, Map<String, EObject> hmObjects) {
		int numMutants = 0;
		
		try {
			if (mutator.eClass().getName().equals("ModifyInformationMutator")) {
				EObject strategy = ModelManager.getReference("object", mutator);
				numMutants += getNumMutantsByStrategy(packages, strategy, model, hmObjects);
			}
			if (mutator.eClass().getName().equals("RemoveObjectMutator")) {
				EObject strategy = ModelManager.getReference("object", mutator);
				numMutants += getNumMutantsByStrategy(packages, strategy, model, hmObjects);
			}
		} catch (ReferenceNonExistingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
		return numMutants;
	}
	
	private static int getNumMutants(List<EPackage> packages, EObject mutator, Set<String> modelFilenames, Map<String, EObject> hmObjects) {
		int numMutants = 0;
		
		try {
			for (String modelFilename : modelFilenames) {
				Resource model = ModelManager.loadModel(packages, modelFilename);
				numMutants += getNumMutants(packages, mutator, model, hmObjects);
			}
		} catch (ModelNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
		return numMutants;
	}
	
	private static int getNumMutantsBySeedModel(List<EPackage> packages, EObject mutator, String modelFilename, Map<String, EObject> hmObjects) {
		int numMutants = 0;
		
		try {
			Resource model = ModelManager.loadModel(packages, modelFilename);
			numMutants += getNumMutants(packages, mutator, model, hmObjects);
		} catch (ModelNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
		return numMutants;
	}

	protected static int getNumMutants(List<EPackage> packages, String xmiFileName, Set<String> modelFilenames, Map<String, EObject> hmObjects) {
		int numMutants = 0;
		
   		try {
   			Bundle bundle = Platform.getBundle("wodel.models");
   	   		URL fileURL = bundle.getEntry("/model/MutatorEnvironment.ecore");
   			String ecore = FileLocator.resolve(fileURL).getFile();
   			List<EPackage> mutatorecore = ModelManager.loadMetaModel(ecore);
   			Resource model = ModelManager.loadModel(mutatorecore, URI.createURI(xmiFileName).toFileString());
   			List<EObject> objects = ModelManager.getAllObjects(model);
   			Map<String, EObject> mutators = MutatorUtils.getMutators(objects);
   			for (String mutatorName : mutators.keySet()) {
   				EObject mutator = mutators.get(mutatorName);
   				numMutants += getNumMutants(packages, mutator, modelFilenames, hmObjects);
   			}
   			
   		} catch (MetaModelNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (ModelNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		return numMutants;
	}

	protected static int getNumMutantsBySeedModel(List<EPackage> packages, String xmiFileName, String modelFilename, Map<String, EObject> hmObjects) {
		int numMutants = 0;
		
   		try {
   			Bundle bundle = Platform.getBundle("wodel.models");
   	   		URL fileURL = bundle.getEntry("/model/MutatorEnvironment.ecore");
   			String ecore = FileLocator.resolve(fileURL).getFile();
   			List<EPackage> mutatorecore = ModelManager.loadMetaModel(ecore);
   			Resource model = ModelManager.loadModel(mutatorecore, URI.createURI(xmiFileName).toFileString());
   			List<EObject> objects = ModelManager.getAllObjects(model);
   			Map<String, EObject> mutators = MutatorUtils.getMutators(objects);
   			for (String mutatorName : mutators.keySet()) {
   				EObject mutator = mutators.get(mutatorName);
   				numMutants += getNumMutantsBySeedModel(packages, mutator, modelFilename, hmObjects);
   			}
   			
   		} catch (MetaModelNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (ModelNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		return numMutants;
	}

	protected static int getNumMutants(List<EPackage> packages, String xmiFileName, String modelFilename, Map<String, EObject> hmObjects) {
		int numMutants = 0;
		
   		try {
   			Bundle bundle = Platform.getBundle("wodel.models");
   	   		URL fileURL = bundle.getEntry("/model/MutatorEnvironment.ecore");
   			String ecore = FileLocator.resolve(fileURL).getFile();
   			List<EPackage> mutatorecore = ModelManager.loadMetaModel(ecore);
   			Resource model = ModelManager.loadModel(mutatorecore, URI.createURI(xmiFileName).toFileString());
   			List<EObject> objects = ModelManager.getAllObjects(model);
   			Map<String, EObject> mutators = MutatorUtils.getMutators(objects);
   			for (String mutatorName : mutators.keySet()) {
   				EObject mutator = mutators.get(mutatorName);
   				numMutants += getNumMutantsBySeedModel(packages, mutator, modelFilename, hmObjects);
   			}
   			
   		} catch (MetaModelNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (ModelNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		return numMutants;
	}

	protected static int getNumMutants(List<EPackage> packages, String xmiFileName, String modelFilename, Map<String, EObject> hmObjects, String blockName) {
		int numMutants = 0;
		
   		try {
   			Bundle bundle = Platform.getBundle("wodel.models");
   	   		URL fileURL = bundle.getEntry("/model/MutatorEnvironment.ecore");
   			String ecore = FileLocator.resolve(fileURL).getFile();
   			List<EPackage> mutatorecore = ModelManager.loadMetaModel(ecore);
   			Resource model = ModelManager.loadModel(mutatorecore, URI.createURI(xmiFileName).toFileString());
   			List<EObject> objects = ModelManager.getAllObjects(model);
   			Map<String, EObject> mutators = MutatorUtils.getMutatorsByBlock(objects, blockName);
   			for (String mutatorName : mutators.keySet()) {
   				EObject mutator = mutators.get(mutatorName);
   				numMutants += getNumMutantsBySeedModel(packages, mutator, modelFilename, hmObjects);
   			}
   			
   		} catch (MetaModelNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (ModelNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		return numMutants;
	}
	
	/**
	 * Returns the Mutator that contains the specified selection strategy.
	 *
	 * First tries the normal EMF containment chain. If the selection is
	 * detached from that chain but still belongs to a Resource, a fallback
	 * Resource scan is performed.
	 *
	 * @param selection the selection strategy
	 * @return the containing Mutator, or null
	 */
	public static Mutator getMutator(
	        ObSelectionStrategy selection) {

	    if (selection == null) {
	        return null;
	    }

	    /*
	     * ---------------------------------------------------------
	     * 1. Normal case: follow EMF containment upwards.
	     * ---------------------------------------------------------
	     */
	    EObject current =
	        selection;

	    while (current != null) {

	        if (current instanceof Mutator) {
	            return (Mutator) current;
	        }

	        current =
	            current.eContainer();
	    }

	    /*
	     * ---------------------------------------------------------
	     * 2. Defensive fallback.
	     * ---------------------------------------------------------
	     */
	    Resource resource =
	        selection.eResource();

	    if (resource == null) {
	        return null;
	    }

	    for (EObject root :
	            resource.getContents()) {

	        Mutator result =
	            findContainingMutator(
	                root,
	                selection);

	        if (result != null) {
	            return result;
	        }
	    }

	    return null;
	}


	/**
	 * Searches the containment tree rooted at {@code object}.
	 */
	private static Mutator findContainingMutator(
	        EObject object,
	        ObSelectionStrategy selection) {

	    if (object == null) {
	        return null;
	    }

	    if (object instanceof Mutator) {

	        if (containsEObject(
	                object,
	                selection)) {

	            return (Mutator) object;
	        }
	    }

	    for (EObject child :
	            object.eContents()) {

	        Mutator result =
	            findContainingMutator(
	                child,
	                selection);

	        if (result != null) {
	            return result;
	        }
	    }

	    return null;
	}


	/**
	 * Returns whether target belongs to the containment subtree rooted
	 * at object.
	 */
	private static boolean containsEObject(
	        EObject object,
	        EObject target) {

	    if (object == target) {
	        return true;
	    }

	    for (EObject child :
	            object.eContents()) {

	        if (containsEObject(
	                child,
	                target)) {

	            return true;
	        }
	    }

	    return false;
	}
	
	public MutationResults execute(int maxAttempts, int numMutants, boolean registry, boolean metrics, boolean debugMetrics, List<EPackage> packages, Map<String, EPackage> registeredPackages, Map<String, EPackage> localRegisteredPackages, String[] blockNames, IProject project, IProgressMonitor monitor, boolean serialize, IWodelTest test, Map<String, List<String>> classes, long executionSeed)
			throws ReferenceNonExistingException, WrongAttributeTypeException, 
			MaxSmallerThanMinException, AbstractCreationException, ObjectNoTargetableException, 
			ObjectNotContainedException, MetaModelNotFoundException, ModelNotFoundException, IOException {
		return null;
	}

	public MutationResults execute(int maxAttempts, int numMutants, boolean registry, boolean metrics, boolean debugMetrics, List<EPackage> packages, Map<String, EPackage> registeredPackages, Map<String, EPackage> localRegisteredPackages, String[] blockNames, IProgressMonitor monitor, boolean serialize, IWodelTest test, Map<String, List<String>> classes, long executionSeed)
			throws ReferenceNonExistingException, WrongAttributeTypeException, 
			MaxSmallerThanMinException, AbstractCreationException, ObjectNoTargetableException, 
			ObjectNotContainedException, MetaModelNotFoundException, ModelNotFoundException, IOException {
		return null;
	}
}