package wodeledu.dsls.generator.moodle;

import edutest.AlternativeText;
import edutest.Program;
import edutest.Test;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.xtend2.lib.StringConcatenation;
import org.eclipse.xtext.xbase.lib.Exceptions;
import wodel.utils.manager.ModelManager;
import wodeledu.dsls.generator.EduTestSuperGenerator;

@SuppressWarnings("all")
public class EduTestMoodleGeneratorAlternativeText {
  private AlternativeText exercise;

  private IProject project;

  private String projectPath;

  private String outputFolder;

  private String projectName;

  private String workspacePath;

  private EduTestSuperGenerator generator;

  private Program program;

  private List<Integer> li;

  private List<EClass> roots;

  protected static IProject projectOf(final Resource r) {
    URI uri = r.getURI();
    if (((uri != null) && uri.isPlatformResource())) {
      String projectName = uri.segment(1);
      return ResourcesPlugin.getWorkspace().getRoot().getProject(projectName);
    }
    return null;
  }

  public String setUpAndCompile(final EduTestSuperGenerator generator, final AlternativeText exercise, final Program program, final Resource resource, final List<Integer> li, final List<EClass> roots) {
    this.project = EduTestMoodleGeneratorAlternativeText.projectOf(resource);
    String _xifexpression = null;
    if ((this.project != null)) {
      _xifexpression = this.project.getLocation().toFile().getPath().replace("\\", "/");
    } else {
      _xifexpression = null;
    }
    this.projectPath = _xifexpression;
    this.outputFolder = ModelManager.getOutputFolder();
    String _xifexpression_1 = null;
    if ((this.project != null)) {
      _xifexpression_1 = this.project.getName();
    } else {
      _xifexpression_1 = null;
    }
    this.projectName = _xifexpression_1;
    this.workspacePath = ResourcesPlugin.getWorkspace().getRoot().getLocation().toString().replace("\\", "/");
    this.generator = generator;
    this.exercise = exercise;
    this.program = program;
    this.li = li;
    this.roots = roots;
    return this.compile(resource).toString();
  }

  public CharSequence compile(final Resource resource) {
    try {
      StringConcatenation _builder = new StringConcatenation();
      _builder.append("<!-- ");
      EClass answersClass = null;
      _builder.append("-->");
      _builder.newLineIfNotEmpty();
      _builder.append("<!-- ");
      EClass statementClass = null;
      _builder.append("-->");
      _builder.newLineIfNotEmpty();
      {
        for(final EClass root : this.roots) {
          {
            if (((this.exercise.getConfig().getAnswers() != null) && (this.exercise.getConfig().getAnswers().size() > 0))) {
              {
                boolean _equals = this.exercise.getConfig().getAnswers().get(0).getName().equals(root.getName());
                if (_equals) {
                  String _xblockexpression = null;
                  {
                    answersClass = root;
                    _xblockexpression = "";
                  }
                  _builder.append(_xblockexpression);
                  _builder.newLineIfNotEmpty();
                }
              }
            } else {
              if (((this.exercise.getConfig().getAnswers() != null) && (this.exercise.getConfig().getAnswers().size() == 0))) {
                String _xblockexpression_1 = null;
                {
                  answersClass = root;
                  _xblockexpression_1 = "";
                }
                _builder.append(_xblockexpression_1);
                _builder.newLineIfNotEmpty();
              }
            }
          }
          {
            if (((this.exercise.getConfig().getStatement() != null) && (this.exercise.getConfig().getStatement().size() > 0))) {
              {
                boolean _equals_1 = this.exercise.getConfig().getStatement().get(0).getName().equals(root.getName());
                if (_equals_1) {
                  String _xblockexpression_2 = null;
                  {
                    statementClass = root;
                    _xblockexpression_2 = "";
                  }
                  _builder.append(_xblockexpression_2);
                  _builder.newLineIfNotEmpty();
                }
              }
            } else {
              if (((this.exercise.getConfig().getStatement() != null) && (this.exercise.getConfig().getStatement().size() == 0))) {
                String _xblockexpression_3 = null;
                {
                  statementClass = root;
                  _xblockexpression_3 = "";
                }
                _builder.append(_xblockexpression_3);
                _builder.newLineIfNotEmpty();
              }
            }
          }
        }
      }
      {
        if ((answersClass == null)) {
          String _xblockexpression_4 = null;
          {
            int _size = this.roots.size();
            int _minus = (_size - 1);
            answersClass = this.roots.get(_minus);
            _xblockexpression_4 = "";
          }
          _builder.append(_xblockexpression_4);
          _builder.newLineIfNotEmpty();
        }
      }
      {
        if ((statementClass == null)) {
          {
            int _size = this.roots.size();
            boolean _greaterThan = (_size > 1);
            if (_greaterThan) {
              String _xblockexpression_5 = null;
              {
                statementClass = this.roots.get(1);
                _xblockexpression_5 = "";
              }
              _builder.append(_xblockexpression_5);
              _builder.newLineIfNotEmpty();
            } else {
              String _xblockexpression_6 = null;
              {
                statementClass = this.roots.get(0);
                _xblockexpression_6 = "";
              }
              _builder.append(_xblockexpression_6);
              _builder.newLineIfNotEmpty();
            }
          }
        }
      }
      {
        EList<Test> _tests = this.exercise.getTests();
        for(final Test test : _tests) {
          List<String> answers = new ArrayList<String>();
          _builder.newLineIfNotEmpty();
          Set<String> answersSet = new LinkedHashSet<String>();
          _builder.newLineIfNotEmpty();
          {
            if (((this.generator.getDiagrams().get(this.exercise).get(test).get(answersClass) != null) && (this.generator.getDiagrams().get(this.exercise).get(test).get(answersClass).size() > 0))) {
              String _xblockexpression_7 = null;
              {
                answersSet.addAll(this.generator.getDiagrams().get(this.exercise).get(test).get(answersClass));
                _xblockexpression_7 = "";
              }
              _builder.append(_xblockexpression_7);
              _builder.newLineIfNotEmpty();
              String _xblockexpression_8 = null;
              {
                answers.addAll(answersSet);
                _xblockexpression_8 = "";
              }
              _builder.append(_xblockexpression_8);
              _builder.newLineIfNotEmpty();
              final boolean circuit = (MoodleLogicCircuit.supports(answersClass) && Objects.equals(this.exercise.getConfig().getIdentifier(), "bool-exp"));
              _builder.newLineIfNotEmpty();
              String _xifexpression = null;
              if (circuit) {
                _xifexpression = MoodleMultiChoice.reference(answers, answersClass.getName(), test.getSource().replace(".model", ""));
              } else {
                _xifexpression = answers.get(0);
              }
              final String solution = _xifexpression;
              _builder.newLineIfNotEmpty();
              String _xblockexpression_9 = null;
              {
                Collections.shuffle(answers);
                _xblockexpression_9 = "";
              }
              _builder.append(_xblockexpression_9);
              _builder.newLineIfNotEmpty();
              _builder.append("<!-- ");
              String diagram = answers.get(0);
              _builder.append("-->");
              _builder.newLineIfNotEmpty();
              _builder.append("<!--");
              String _replace = test.getSource().replace(".model", "");
              String _plus = ((this.projectPath + "/src-gen/html/diagrams/") + _replace);
              String _plus_1 = (_plus + "/");
              String _plus_2 = (_plus_1 + diagram);
              File file = new File(_plus_2);
              _builder.append("-->");
              _builder.newLineIfNotEmpty();
              {
                if ((file.isFile() && file.exists())) {
                  _builder.append("<question type=\"truefalse\">");
                  _builder.newLine();
                  _builder.append("<name>");
                  _builder.newLine();
                  _builder.append("<text><![CDATA[<p>");
                  String _replace_1 = test.getQuestion().replace("\"", "\'");
                  _builder.append(_replace_1);
                  _builder.append("<br></p>]]></text>");
                  _builder.newLineIfNotEmpty();
                  _builder.append("</name>");
                  _builder.newLine();
                  _builder.append("<questiontext format=\"html\">");
                  _builder.newLine();
                  String _modelsFolder = ModelManager.getModelsFolder();
                  String _plus_3 = (_modelsFolder + "/");
                  String _source = test.getSource();
                  final String seedPath = (_plus_3 + _source);
                  _builder.newLineIfNotEmpty();
                  final String expression = this.generator.getText(this.exercise.getConfig().getIdentifier(), seedPath, resource);
                  _builder.newLineIfNotEmpty();
                  String _replace_2 = test.getSource().replace(".model", "");
                  String _plus_4 = ("diagrams/" + _replace_2);
                  String _plus_5 = (_plus_4 + "/");
                  String _plus_6 = (_plus_5 + diagram);
                  final String png = this.generator.getStringBase64(_plus_6);
                  _builder.newLineIfNotEmpty();
                  {
                    if (circuit) {
                      _builder.append("<text><![CDATA[");
                      String _alternativeBody = MoodleLogicCircuit.alternativeBody(test.getQuestion(), expression, png);
                      _builder.append(_alternativeBody);
                      _builder.append("]]></text>");
                      _builder.newLineIfNotEmpty();
                    } else {
                      _builder.append("<text><![CDATA[<p>");
                      String _replace_3 = test.getQuestion().replace("\"", "\'");
                      _builder.append(_replace_3);
                      _builder.append("</p><p><img alt=\"Diagram\" style=\"max-width:100%;height:auto;\" src=\"data:image/png;base64,");
                      _builder.append(png);
                      _builder.append("\"></p><p>");
                      String _html = MoodleLogicCircuit.html(expression);
                      _builder.append(_html);
                      _builder.append("</p>]]></text>");
                      _builder.newLineIfNotEmpty();
                    }
                  }
                  _builder.append("</questiontext>");
                  _builder.newLine();
                  _builder.append("<generalfeedback format=\"html\">");
                  _builder.newLine();
                  _builder.append("<text></text>");
                  _builder.newLine();
                  _builder.append("</generalfeedback>");
                  _builder.newLine();
                  _builder.append("<defaultgrade>1.0000000</defaultgrade>");
                  _builder.newLine();
                  _builder.append("<penalty>1.0000000</penalty>");
                  _builder.newLine();
                  _builder.append("<hidden>0</hidden>");
                  _builder.newLine();
                  _builder.append("<idnumber></idnumber>");
                  _builder.newLine();
                  {
                    boolean _equals_2 = diagram.equals(solution.replace(".model", ".png"));
                    if (_equals_2) {
                      _builder.append("<answer fraction=\"100\" format=\"moodle_auto_format\">");
                      _builder.newLine();
                      _builder.append("<text>true</text>");
                      _builder.newLine();
                      _builder.append("<feedback format=\"html\">");
                      _builder.newLine();
                      _builder.append("<text></text>");
                      _builder.newLine();
                      _builder.append("</feedback>");
                      _builder.newLine();
                      _builder.append("</answer>");
                      _builder.newLine();
                      _builder.append("<answer fraction=\"0\" format=\"moodle_auto_format\">");
                      _builder.newLine();
                      _builder.append("<text>false</text>");
                      _builder.newLine();
                      _builder.append("<feedback format=\"html\">");
                      _builder.newLine();
                      _builder.append("<text></text>");
                      _builder.newLine();
                      _builder.append("</feedback>");
                      _builder.newLine();
                      _builder.append("</answer>");
                      _builder.newLine();
                    } else {
                      _builder.append("<answer fraction=\"0\" format=\"moodle_auto_format\">");
                      _builder.newLine();
                      _builder.append("<text>true</text>");
                      _builder.newLine();
                      _builder.append("<feedback format=\"html\">");
                      _builder.newLine();
                      _builder.append("<text></text>");
                      _builder.newLine();
                      _builder.append("</feedback>");
                      _builder.newLine();
                      _builder.append("</answer>");
                      _builder.newLine();
                      _builder.append("<answer fraction=\"100\" format=\"moodle_auto_format\">");
                      _builder.newLine();
                      _builder.append("<text>false</text>");
                      _builder.newLine();
                      _builder.append("<feedback format=\"html\">");
                      _builder.newLine();
                      _builder.append("<text></text>");
                      _builder.newLine();
                      _builder.append("</feedback>");
                      _builder.newLine();
                      _builder.append("</answer>");
                      _builder.newLine();
                    }
                  }
                  _builder.append("</question>");
                  _builder.newLine();
                }
              }
            }
          }
        }
      }
      return _builder;
    } catch (Throwable _e) {
      throw Exceptions.sneakyThrow(_e);
    }
  }
}
