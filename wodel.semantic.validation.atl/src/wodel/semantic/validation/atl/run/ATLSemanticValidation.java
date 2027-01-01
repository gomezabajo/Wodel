package wodel.semantic.validation.atl.run;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.eclipse.core.resources.IFolder;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.core.runtime.Path;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.m2m.atl.common.ATL.ATLPackage;
import org.eclipse.m2m.atl.core.IInjector;
import org.eclipse.m2m.atl.core.IModel;
import org.eclipse.m2m.atl.core.IReferenceModel;
import org.eclipse.m2m.atl.core.ModelFactory;
import org.eclipse.m2m.atl.core.emf.EMFInjector;
import org.eclipse.m2m.atl.core.emf.EMFModelFactory;
import org.eclipse.m2m.atl.engine.parser.AtlParser;
import org.eclipse.m2m.atl.engine.parser.AtlSourceManager;

import anatlyzer.atl.analyser.AnalyserInternalError;
import anatlyzer.atl.analyser.AnalysisResult;
import anatlyzer.atl.errors.Problem;
import anatlyzer.atl.errors.ProblemStatus;
import anatlyzer.atl.errors.atl_error.LocalProblem;
import anatlyzer.atl.tests.api.AnalysisLoader;
import anatlyzer.atl.tests.api.AtlLoader;
import anatlyzer.atl.tests.api.AtlLoader.LoadException;
import anatlyzer.atl.tests.api.StandaloneUSEWitnessFinder;
import wodel.semantic.validation.run.SemanticValidation;

public class ATLSemanticValidation extends SemanticValidation {

	@Override
	public String getName() {
		return "ATL program semantic validation";
	}

	@Override
	public String getURI() {
		return "http://www.eclipse.org/gmt/2005/ATL";
	}
	
	private String getIn(String trafo) {
		String in = "";
		try {
			AtlSourceManager manager = new AtlSourceManager();
			manager.updateDataSource(new FileInputStream(trafo));
			for (Iterator<?> iterator = manager.getInputModels().entrySet().iterator(); iterator.hasNext();) {
				Entry<?, ?> entry = (Entry<?, ?>)iterator.next();
				String modelName = (String) entry.getKey();
				if (modelName.equals("IN")) {
					in = (String) entry.getValue();
				}
			}
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		return in;
	}
	
	private String getOut(String trafo) {
		String out = "";
		try {
			AtlSourceManager manager = new AtlSourceManager();
			manager.updateDataSource(new FileInputStream(trafo));
			for (Iterator<?> iterator = manager.getOutputModels().entrySet().iterator(); iterator.hasNext();) {
				Entry<?, ?> entry = (Entry<?, ?>)iterator.next();
				String modelName = (String) entry.getKey();
				if (modelName.equals("OUT")) {
					out = (String) entry.getValue();
				}
			}
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		return out;
		
	}
//	public List<Problem> findProblems(IProject project) {
//		List<Problem> problems = new ArrayList<Problem>();
//		
//		try {
//			String projectPath = project.getLocation().toFile().getPath().replace("\\", "/");
//			File folder = new File(projectPath + "/temp");
//			for (File atl_file : folder.listFiles()) {
//				if (atl_file.isFile() && atl_file.getName().endsWith(".atl") && atl_file.length() > 0) {
//					Resource atlTrafo = AtlLoader.load(atl_file.getPath());
//					
//					String in = getIn(atl_file.getPath());
//					String inMetamodel = "file:/" + projectPath + "/data/model/in/" + in + ".ecore";
//					if (!new File(inMetamodel).exists()) {
//						inMetamodel = "file:/" + projectPath + "/" + in + ".ecore";
//					}
//					String out = getOut(atl_file.getPath());
//					String outMetamodel = "file:/" + projectPath + "/data/model/out/" + out + ".ecore";
//					if (!new File(outMetamodel).exists()) {
//						outMetamodel = "file:/" + projectPath + "/" + out + ".ecore";
//					}
//					// The analyser is configured with the paths to the meta-models (WF_METAMODEL and PN_METAMODEL)
//					// and the logical names (as two arrays)
//					AnalysisLoader loader = AnalysisLoader.fromResource(atlTrafo, 
//							new Object[] { inMetamodel, outMetamodel },  
//							new String[] { in, out });
//
//					// The analysis result is wrapped into AnalysisResult
//					AnalysisResult result = loader.analyse();
//
//					// Check which problems needs to be confirmed by the constraint solver
//					for (Problem problem : result.getProblems()) {
//						if ( problem.getStatus() == ProblemStatus.WITNESS_REQUIRED ) {
//							// Launchs the constraint solver and (hopefully) confirms or discard
//							// the proble, updating the problem status
//							ProblemStatus status = StandaloneUSEWitnessFinder.confirmOrDiscard(problem, result);
//							System.out.println(status);
//						}
//					}
//
//					System.out.println("Confirmed problems (either statically or by the constraint solver):");
//					for (Problem p : result.getConfirmedProblems()) {
//						String location = (p instanceof LocalProblem) ? ((LocalProblem) p).getLocation() : "-";
//						System.out.println(location + ": " + p.getDescription());
//					}
//				}
//			}
//		} catch (AnalyserInternalError e) {
//			problems.add(null);
//		} catch (LoadException e) {
//			// TODO Auto-generated catch block
//			e.printStackTrace();
//		}
//		return problems;
//	}
	
	public List<Problem> findProblems(IProject project) {
	    if (project == null || !project.isAccessible() || project.getLocation() == null) {
	        throw new IllegalArgumentException("An open local Eclipse project is required.");
	    }

	    List<Problem> problems = new ArrayList<>();
	    java.nio.file.Path root = project.getLocation().toFile().toPath().toAbsolutePath().normalize();
	    File temp = root.resolve("temp").toFile();

	    // Only the metamodel search is recursive.
	    File[] atlFiles = temp.listFiles(file -> file.isFile()
	            && file.getName().endsWith(".atl") && file.length() > 0);
	    if (atlFiles == null) {
	        throw new IllegalStateException("Missing or unreadable ATL folder: " + temp);
	    }
	    if (atlFiles.length == 0) {
	        return problems;
	    }

	    Map<String, List<java.nio.file.Path>> metamodels = indexMetamodels(root);

	    for (File atlFile : atlFiles) {
	        try {
	            String path = atlFile.getPath();
	            String in = getIn(path);
	            String out = getOut(path);

	            String inMetamodel = resolveMetamodel(root, metamodels, in, "in");
	            String outMetamodel = resolveMetamodel(root, metamodels, out, "out");

	            Resource atlTrafo = AtlLoader.load(path);
	            AnalysisLoader loader = AnalysisLoader.fromResource(
	                    atlTrafo,
	                    new Object[] { inMetamodel, outMetamodel },
	                    new String[] { in, out });

	            AnalysisResult result = loader.analyse();
	            for (Problem problem : result.getProblems()) {
	                if (problem.getStatus() == ProblemStatus.WITNESS_REQUIRED) {
	                    ProblemStatus status =
	                            StandaloneUSEWitnessFinder.confirmOrDiscard(problem, result);
	                    System.out.println(status);
	                }
	            }

	            System.out.println("Confirmed problems for " + atlFile.getName() + ":");
	            for (Problem p : result.getConfirmedProblems()) {
	                String location = (p instanceof LocalProblem)
	                        ? ((LocalProblem) p).getLocation() : "-";
	                System.out.println(location + ": " + p.getDescription());
	                //problems.add(p);
	            }
	        } catch (AnalyserInternalError e) {
	            System.err.println("Analysis failed for " + atlFile + ": " + e.getMessage());
	            problems.add(null);
	        } catch (LoadException e) {
	            e.printStackTrace();
	            problems.add(null);
	        } catch (IOException e) {
	            System.err.println(atlFile + ": " + e.getMessage());
	            problems.add(null);
	        }
	    }
	    return problems;
	}

	private static Map<String, List<java.nio.file.Path>> indexMetamodels(java.nio.file.Path root) {
	    // Read the project tree once per call, even when temp contains many mutants.
	    try (Stream<java.nio.file.Path> files = Files.find(root, Integer.MAX_VALUE,
	            (path, attrs) -> attrs.isRegularFile()
	                    && path.getFileName().toString().toLowerCase(java.util.Locale.ROOT)
	                            .endsWith(".ecore"))) {
	        return files.collect(Collectors.groupingBy(
	                path -> path.getFileName().toString(),
	                () -> new TreeMap<String, List<java.nio.file.Path>>(String.CASE_INSENSITIVE_ORDER),
	                Collectors.toList()));
	    } catch (IOException | UncheckedIOException e) {
	        throw new IllegalStateException("Cannot search for metamodels under " + root, e);
	    }
	}

	private static String resolveMetamodel(java.nio.file.Path root, Map<String, List<java.nio.file.Path>> index,
	        String name, String role) throws IOException {

	    if (name == null || name.trim().isEmpty()) {
	        throw new IOException("Missing ATL metamodel name for " + role);
	    }

	    String fileName = name.trim() + ".ecore";
	    List<java.nio.file.Path> matches = index.getOrDefault(fileName, Collections.emptyList());
	    if (matches.isEmpty()) {
	        throw new IOException("Cannot find " + role + " metamodel " + fileName
	                + " under " + root);
	    }

	    // Prefer the project root, then the original role-specific folder.
	    // Otherwise accept a unique match at any depth.
	    if (matches.size() > 1) {
	        java.nio.file.Path conventional = root.resolve("data/model").resolve(role);
	        for (java.nio.file.Path folder : new java.nio.file.Path[] { root, conventional }) {
	            List<java.nio.file.Path> preferred = matches.stream()
	                    .filter(path -> folder.equals(path.getParent()))
	                    .collect(Collectors.toList());
	            if (!preferred.isEmpty()) {
	                matches = preferred;
	                break;
	            }
	        }
	    }

	    if (matches.size() != 1) {
	        throw new IOException("Ambiguous " + role + " metamodel " + fileName
	                + ". Candidates: " + matches);
	    }
	    return matches.get(0).toUri().toASCIIString();
	}

	private void modelToProject(File modelFile, String projectName) {
		ATLPackage.eINSTANCE.eClass();
		try {
			ModelFactory modelFactory = new EMFModelFactory();
			IReferenceModel atlMetamodel = AtlParser.getDefault().getAtlMetamodel();
			IModel atlModel = modelFactory.newModel(atlMetamodel);
			String path = modelFile.getPath().replace("\\", "/");
			//System.out.println("ATL modelToProject(path--> " +  path + ")");
			IInjector injector = new EMFInjector();
			injector.inject(atlModel, "file:/" + path);

			String projectPath = ResourcesPlugin.getWorkspace().getRoot().getProject(projectName).getLocation().toFile().getPath().replace("\\", "/");
			String outputPath = projectPath + "/temp/";
			File outputFolder = new File(outputPath);
			if (!outputFolder.exists()) {
				outputFolder.mkdir();
			}
			AtlParser atlParser = new AtlParser();
			atlParser.extract(atlModel, outputPath + modelFile.getName().replace(".model", ".atl"));
		} catch (org.eclipse.m2m.atl.core.ATLCoreException e) {
			//e.printStackTrace();
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}

	@Override
	public boolean isValid(String metamodel, String seed, String model, Class<?> cls, IProject project) {
		boolean isValid = false;
		
		try {
			final IFolder iFolder = project.getFolder(new Path("temp"));
			if (iFolder.exists() == false) {
				iFolder.create(true, true, new NullProgressMonitor());
			}
			File modelFile = new File(model);
			modelToProject(modelFile, project.getName());
			List<Problem> problems = findProblems(project);
			isValid = problems.size() == 0;
		} catch (CoreException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}

		return isValid;
	}

}
