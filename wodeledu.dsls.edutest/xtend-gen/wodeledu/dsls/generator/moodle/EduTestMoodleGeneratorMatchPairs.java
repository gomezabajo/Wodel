package wodeledu.dsls.generator.moodle;

import edutest.MatchPairs;
import edutest.Program;
import edutest.Test;
import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IWorkspaceRoot;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.IPath;
import org.eclipse.core.runtime.Path;
import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.xtext.xbase.lib.Exceptions;
import org.eclipse.xtext.xbase.lib.Functions.Function1;
import org.eclipse.xtext.xbase.lib.IterableExtensions;
import wodeledu.dsls.generator.EduTestSuperGenerator;
import wodeledu.dsls.generator.TestOption;

@SuppressWarnings("all")
public class EduTestMoodleGeneratorMatchPairs {
  private MatchPairs exercise;

  private EduTestSuperGenerator generator;

  private List<Integer> li;

  private List<EClass> roots;

  protected static IProject projectOf(final Resource r) {
    final URI uri = r.getURI();
    if (((uri != null) && uri.isPlatformResource())) {
      return ResourcesPlugin.getWorkspace().getRoot().getProject(uri.segment(1));
    }
    return null;
  }

  public String setUpAndCompile(final EduTestSuperGenerator generator, final MatchPairs exercise, final Program program, final Resource resource, final List<Integer> li, final List<EClass> roots) {
    this.generator = generator;
    this.exercise = exercise;
    this.li = li;
    this.roots = roots;
    return this.compile(resource).toString();
  }

  public CharSequence compile(final Resource resource) {
    final StringBuilder out = new StringBuilder();
    int number = (this.li.get(0)).intValue();
    EList<Test> _tests = this.exercise.getTests();
    for (final Test test : _tests) {
      {
        Map<Test, List<List<TestOption>>> _get = this.generator.getOptions().get(this.exercise);
        List<List<TestOption>> _get_1 = null;
        if (_get!=null) {
          _get_1=_get.get(test);
        }
        final List<List<TestOption>> groups = _get_1;
        List<TestOption> _findFirst = null;
        if (groups!=null) {
          final Function1<List<TestOption>, Boolean> _function = (List<TestOption> it) -> {
            return Boolean.valueOf(((it != null) && (!it.isEmpty())));
          };
          _findFirst=IterableExtensions.<List<TestOption>>findFirst(groups, _function);
        }
        final List<TestOption> group = _findFirst;
        if ((group != null)) {
          try {
            out.append(this.render(resource, test, group, (number + 1)));
            number++;
          } catch (final Throwable _t) {
            if (_t instanceof IllegalArgumentException) {
              final IllegalArgumentException ex = (IllegalArgumentException)_t;
              String _source = test.getSource();
              String _plus = ("MatchPairs " + _source);
              String _plus_1 = (_plus + " - ");
              String _message = ex.getMessage();
              String _plus_2 = (_plus_1 + _message);
              throw new IllegalArgumentException(_plus_2, ex);
            } else {
              throw Exceptions.sneakyThrow(_t);
            }
          }
        }
      }
    }
    this.li.set(0, Integer.valueOf(number));
    return out;
  }

  private String render(final Resource resource, final Test test, final List<TestOption> group, final int number) {
    try {
      final Function1<TestOption, Boolean> _function = (TestOption it) -> {
        return Boolean.valueOf((((it == null) || (it.entry == null)) || (it.entry.getKey() == null)));
      };
      boolean _exists = IterableExtensions.<TestOption>exists(group, _function);
      if (_exists) {
        throw new IllegalArgumentException("Missing mutant model in option group");
      }
      final TestOption first = group.get(0);
      final String identifier = this.exercise.getConfig().getIdentifier();
      String _xifexpression = null;
      boolean _equals = Objects.equals(identifier, "py-code");
      if (_equals) {
        _xifexpression = null;
      } else {
        _xifexpression = this.diagram(resource, first.path);
      }
      final String image = _xifexpression;
      final boolean dfa = (Objects.equals(identifier, "reg-exp") && DfaMatchPairs.supports(first.seed));
      if ((dfa && (image == null))) {
        throw new IllegalArgumentException(("Missing DFA reference diagram for " + first.path));
      }
      if ((image != null)) {
        final LinkedHashMap<String, String> pairs = new LinkedHashMap<String, String>();
        List<TestOption> _xifexpression_1 = null;
        if (dfa) {
          _xifexpression_1 = DfaMatchPairs.select(group);
        } else {
          _xifexpression_1 = group;
        }
        final List<TestOption> candidates = _xifexpression_1;
        for (final TestOption opt : candidates) {
          {
            final String row = this.generator.getText(identifier, this.modelFile(opt.entry.getKey()), resource);
            MoodleMatchPairs.addText(pairs, MoodleLogicCircuit.expression(identifier, row), 
              MoodleLogicCircuit.descriptions(identifier, opt));
          }
        }
        return MoodleMatchPairs.diagram(number, MoodleLogicCircuit.expression(identifier, test.getQuestion()), this.generator.getStringBase64(image), pairs);
      }
      final String original = this.generator.getText(identifier, this.modelFile(first.seed), resource);
      final ArrayList<String> programs = new ArrayList<String>();
      for (final TestOption opt_1 : group) {
        programs.add(this.generator.getText(identifier, this.modelFile(opt_1.entry.getKey()), resource));
      }
      return MoodleMatchPairs.python(number, test.getQuestion(), original, programs);
    } catch (Throwable _e) {
      throw Exceptions.sneakyThrow(_e);
    }
  }

  private String modelFile(final Resource model) {
    URI _uRI = null;
    if (model!=null) {
      _uRI=model.getURI();
    }
    final URI uri = _uRI;
    if (((uri != null) && uri.isFile())) {
      return uri.toFileString();
    }
    if (((uri != null) && uri.isPlatformResource())) {
      IWorkspaceRoot _root = ResourcesPlugin.getWorkspace().getRoot();
      String _platformString = uri.toPlatformString(true);
      Path _path = new Path(_platformString);
      final IFile file = _root.getFile(_path);
      IPath _location = file.getLocation();
      boolean _tripleNotEquals = (_location != null);
      if (_tripleNotEquals) {
        return file.getLocation().toFile().getAbsolutePath();
      }
    }
    throw new IllegalArgumentException(("Cannot locate model " + uri));
  }

  private String diagram(final Resource resource, final String path) {
    final IProject project = EduTestMoodleGeneratorMatchPairs.projectOf(resource);
    if ((((project == null) || (project.getLocation() == null)) || (path == null))) {
      return null;
    }
    File _file = project.getLocation().toFile();
    final File folder = new File(_file, "src-gen/html");
    int _lastIndexOf = path.lastIndexOf("/");
    final int split = (_lastIndexOf + 1);
    final ArrayList<String> names = new ArrayList<String>();
    boolean _isEmpty = this.exercise.getConfig().getStatement().isEmpty();
    boolean _not = (!_isEmpty);
    if (_not) {
      names.add(this.exercise.getConfig().getStatement().get(0).getName());
    }
    boolean _isEmpty_1 = this.exercise.getConfig().getAnswers().isEmpty();
    boolean _not_1 = (!_isEmpty_1);
    if (_not_1) {
      names.add(this.exercise.getConfig().getAnswers().get(0).getName());
    }
    if (((this.roots != null) && (!this.roots.isEmpty()))) {
      int _size = this.roots.size();
      int _minus = (_size - 1);
      names.add(this.roots.get(_minus).getName());
    }
    for (final String name : names) {
      {
        String _substring = path.substring(0, split);
        String _plus = (_substring + name);
        String _plus_1 = (_plus + "_");
        String _substring_1 = path.substring(split);
        final String file = (_plus_1 + _substring_1);
        boolean _isFile = new File(folder, file).isFile();
        if (_isFile) {
          return file;
        }
      }
    }
    return null;
  }
}
