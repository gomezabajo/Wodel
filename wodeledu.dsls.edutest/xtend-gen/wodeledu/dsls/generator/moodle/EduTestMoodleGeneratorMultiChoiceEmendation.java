package wodeledu.dsls.generator.moodle;

import edutest.MarkedBlock;
import edutest.Mode;
import edutest.MultiChoiceEmConfig;
import edutest.MultiChoiceEmendation;
import edutest.Program;
import edutest.Test;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.xtext.xbase.lib.Exceptions;
import org.eclipse.xtext.xbase.lib.Functions.Function1;
import org.eclipse.xtext.xbase.lib.IterableExtensions;
import wodeledu.dsls.generator.EduTestSuperGenerator;
import wodeledu.dsls.generator.TestOption;

@SuppressWarnings("all")
public class EduTestMoodleGeneratorMultiChoiceEmendation {
  private MultiChoiceEmendation exercise;

  private EduTestSuperGenerator generator;

  private List<Integer> li;

  private List<EClass> roots;

  private String projectPath;

  protected static IProject projectOf(final Resource r) {
    final URI uri = r.getURI();
    if (((uri != null) && uri.isPlatformResource())) {
      return ResourcesPlugin.getWorkspace().getRoot().getProject(uri.segment(1));
    }
    return null;
  }

  public String setUpAndCompile(final EduTestSuperGenerator generator, final MultiChoiceEmendation exercise, final Program program, final Resource resource, final List<Integer> li, final List<EClass> roots) {
    this.projectPath = EduTestMoodleGeneratorMultiChoiceEmendation.projectOf(resource).getLocation().toFile().getAbsolutePath();
    this.generator = generator;
    this.exercise = exercise;
    this.li = li;
    this.roots = roots;
    return this.compile(resource).toString();
  }

  public CharSequence compile(final Resource resource) {
    try {
      final StringBuilder out = new StringBuilder();
      final ArrayList<String> blocks = new ArrayList<String>();
      EList<MarkedBlock> _markedBlocks = this.exercise.getMarkedBlocks();
      for (final MarkedBlock mark : _markedBlocks) {
        blocks.add(mark.getBlock().getName());
      }
      final List<String> solutions = this.generator.getSolutionsMap().get(this.exercise);
      final MultiChoiceEmConfig config = this.exercise.getConfig();
      Mode _mode = config.getMode();
      final boolean checkbox = (_mode == Mode.CHECKBOX);
      EClass _xifexpression = null;
      boolean _isEmpty = config.getStatement().isEmpty();
      if (_isEmpty) {
        _xifexpression = this.roots.get(0);
      } else {
        _xifexpression = config.getStatement().get(0);
      }
      final EClass statement = _xifexpression;
      final EStructuralFeature feature = config.eClass().getEStructuralFeature("penalty");
      double _xifexpression_1 = (double) 0;
      if ((feature == null)) {
        _xifexpression_1 = 0.3333333;
      } else {
        _xifexpression_1 = MoodleMultiChoice.penalty(config.eGet(feature));
      }
      final double penalty = _xifexpression_1;
      int i = (this.li.get(0)).intValue();
      EList<Test> _tests = this.exercise.getTests();
      for (final Test test : _tests) {
        {
          String xml = MoodleMultiChoice.emendation(this.projectPath, test.getSource(), statement.getName(), blocks, solutions, test.getQuestion(), (i + 1), checkbox, penalty);
          if ((xml == null)) {
            xml = this.diagramQuestion(test, (i + 1), checkbox, penalty);
          }
          if (((xml != null) && (!xml.isEmpty()))) {
            out.append(xml);
            i++;
          }
        }
      }
      this.li.set(0, Integer.valueOf(i));
      return out;
    } catch (Throwable _e) {
      throw Exceptions.sneakyThrow(_e);
    }
  }

  private String diagramQuestion(final Test test, final int number, final boolean checkbox, final double penalty) {
    Map<Test, List<List<TestOption>>> _get = this.generator.getOptions().get(this.exercise);
    List<List<TestOption>> _get_1 = null;
    if (_get!=null) {
      _get_1=_get.get(test);
    }
    final List<List<TestOption>> groups = _get_1;
    if (((groups == null) || groups.isEmpty())) {
      return null;
    }
    final ArrayList<String> names = new ArrayList<String>();
    boolean _isEmpty = this.exercise.getConfig().getStatement().isEmpty();
    if (_isEmpty) {
      for (final EClass root : this.roots) {
        names.add(root.getName());
      }
    } else {
      EList<EClass> _statement = this.exercise.getConfig().getStatement();
      for (final EClass root_1 : _statement) {
        names.add(root_1.getName());
      }
    }
    boolean _isEmpty_1 = this.exercise.getConfig().getAnswers().isEmpty();
    boolean _not = (!_isEmpty_1);
    if (_not) {
      names.add(this.exercise.getConfig().getAnswers().get(0).getName());
    }
    for (final List<TestOption> group : groups) {
      {
        final Function1<TestOption, Boolean> _function = (TestOption it) -> {
          return Boolean.valueOf((((it.solution && (it.path != null)) && (it.text != null)) && (!it.text.isEmpty())));
        };
        final TestOption selected = IterableExtensions.<TestOption>findFirst(group, _function);
        if ((selected != null)) {
          String _question = test.getQuestion();
          final MoodleMultiChoice.Question q = new MoodleMultiChoice.Question(_question, number, checkbox, penalty);
          final List<String> paths = MoodleMultiChoice.diagramPaths(this.projectPath, selected.path, names);
          boolean _isEmpty_2 = paths.isEmpty();
          boolean _not_1 = (!_isEmpty_2);
          if (_not_1) {
            for (final String path : paths) {
              q.diagram(this.generator.getStringBase64(path));
            }
            for (final TestOption opt : group) {
              if (((opt.text != null) && ((!opt.solution) || Objects.equals(opt.path, selected.path)))) {
                Collection<List<String>> _values = opt.text.values();
                for (final List<String> values : _values) {
                  for (final String value : values) {
                    q.addText(value, opt.solution);
                  }
                }
              }
            }
            boolean _ready = q.ready();
            if (_ready) {
              return q.xml();
            }
          }
        }
      }
    }
    return null;
  }
}
