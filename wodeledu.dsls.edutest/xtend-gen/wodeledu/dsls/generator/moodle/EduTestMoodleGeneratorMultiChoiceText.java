package wodeledu.dsls.generator.moodle;

import edutest.Mode;
import edutest.MultiChoiceText;
import edutest.Program;
import edutest.Test;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.xtext.xbase.lib.Exceptions;
import wodel.utils.manager.ModelManager;
import wodeledu.dsls.generator.EduTestSuperGenerator;

@SuppressWarnings("all")
public class EduTestMoodleGeneratorMultiChoiceText {
  private MultiChoiceText exercise;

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

  public String setUpAndCompile(final EduTestSuperGenerator generator, final MultiChoiceText exercise, final Program program, final Resource resource, final List<Integer> li, final List<EClass> roots) {
    this.projectPath = EduTestMoodleGeneratorMultiChoiceText.projectOf(resource).getLocation().toFile().getAbsolutePath();
    this.generator = generator;
    this.exercise = exercise;
    this.li = li;
    this.roots = roots;
    return this.compile(resource).toString();
  }

  public CharSequence compile(final Resource resource) {
    try {
      final StringBuilder out = new StringBuilder();
      final EClass answers = this.rootFor(this.exercise.getConfig().getAnswers());
      final EClass statement = this.rootFor(this.exercise.getConfig().getStatement());
      Mode _mode = this.exercise.getConfig().getMode();
      final boolean checkbox = (_mode == Mode.CHECKBOX);
      final List<String> solutions = this.generator.getSolutionsMap().get(this.exercise);
      int i = (this.li.get(0)).intValue();
      EList<Test> _tests = this.exercise.getTests();
      for (final Test test : _tests) {
        {
          Map<Test, Map<EClass, List<String>>> _get = this.generator.getPrograms().get(this.exercise);
          Map<EClass, List<String>> _get_1 = null;
          if (_get!=null) {
            _get_1=_get.get(test);
          }
          List<String> _get_2 = null;
          if (_get_1!=null) {
            _get_2=_get_1.get(answers);
          }
          final List<String> files = _get_2;
          String xml = MoodleMultiChoice.text(this.projectPath, test.getSource(), 
            answers.getName(), files, solutions, test.getQuestion(), (i + 1), checkbox, 1.0);
          if ((xml == null)) {
            xml = this.diagramQuestion(resource, test, statement, answers, (i + 1), checkbox);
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

  private EClass rootFor(final List<EClass> requested) {
    if (((requested != null) && (!requested.isEmpty()))) {
      for (final EClass root : this.roots) {
        String _name = requested.get(0).getName();
        String _name_1 = root.getName();
        boolean _equals = Objects.equals(_name, _name_1);
        if (_equals) {
          return root;
        }
      }
    }
    int _size = this.roots.size();
    int _minus = (_size - 1);
    return this.roots.get(_minus);
  }

  private String diagramQuestion(final Resource resource, final Test test, final EClass statement, final EClass answers, final int number, final boolean checkbox) {
    try {
      Map<Test, Map<EClass, List<String>>> _get = this.generator.getDiagrams().get(this.exercise);
      Map<EClass, List<String>> _get_1 = null;
      if (_get!=null) {
        _get_1=_get.get(test);
      }
      final Map<EClass, List<String>> diagrams = _get_1;
      if ((diagrams == null)) {
        return null;
      }
      final List<String> shown = diagrams.get(statement);
      final List<String> files = diagrams.get(answers);
      if (((((shown == null) || shown.isEmpty()) || (files == null)) || files.isEmpty())) {
        return null;
      }
      final String folder = test.getSource().replace(".model", "");
      final String id = this.exercise.getConfig().getIdentifier();
      String _expression = MoodleLogicCircuit.expression(id, test.getQuestion());
      final MoodleMultiChoice.Question q = new MoodleMultiChoice.Question(_expression, number, checkbox, 1.0);
      final String path = MoodleMultiChoice.reference(shown, statement.getName(), folder);
      q.diagram(this.generator.getStringBase64(((("diagrams/" + folder) + "/") + path)));
      final String solution = MoodleMultiChoice.reference(files, answers.getName(), folder);
      for (final String file : files) {
        {
          final String model = MoodleMultiChoice.modelPath(file, answers.getName());
          final boolean correct = (Objects.equals(file, solution) || MoodleMultiChoice.marked(file, this.generator.getSolutionsMap().get(this.exercise)));
          String _xifexpression = null;
          boolean _equals = Objects.equals(file, solution);
          if (_equals) {
            String _modelsFolder = ModelManager.getModelsFolder();
            String _plus = (_modelsFolder + "/");
            String _source = test.getSource();
            _xifexpression = (_plus + _source);
          } else {
            String _outputPath = ModelManager.getOutputPath();
            String _plus_1 = (_outputPath + "/");
            String _plus_2 = (_plus_1 + folder);
            String _plus_3 = (_plus_2 + "/");
            _xifexpression = (_plus_3 + model);
          }
          final String input = _xifexpression;
          q.addText(MoodleLogicCircuit.expression(id, this.generator.getText(id, input, resource)), correct);
        }
      }
      return q.xml();
    } catch (Throwable _e) {
      throw Exceptions.sneakyThrow(_e);
    }
  }
}
