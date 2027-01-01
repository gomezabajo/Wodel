package wodeledu.dsls.generator.moodle

import edutest.Mode
import edutest.MultiChoiceText
import edutest.Program
import edutest.Test
import java.util.List
import org.eclipse.core.resources.IProject
import org.eclipse.core.resources.ResourcesPlugin
import org.eclipse.emf.ecore.EClass
import org.eclipse.emf.ecore.resource.Resource
import wodel.utils.manager.ModelManager
import wodeledu.dsls.generator.EduTestSuperGenerator
import wodeledu.dsls.generator.moodle.MoodleMultiChoice.Question

class EduTestMoodleGeneratorMultiChoiceText {
    var MultiChoiceText exercise
    var EduTestSuperGenerator generator
    var List<Integer> li
    var List<EClass> roots
    var String projectPath

    def protected static IProject projectOf(Resource r) {
        val uri = r.getURI()
        if (uri !== null && uri.isPlatformResource)
            return ResourcesPlugin.getWorkspace().getRoot().getProject(uri.segment(1))
        return null
    }

    def String setUpAndCompile(EduTestSuperGenerator generator, MultiChoiceText exercise,
            Program program, Resource resource, List<Integer> li, List<EClass> roots) {
        this.projectPath = projectOf(resource).getLocation().toFile().getAbsolutePath()
        this.generator = generator
        this.exercise = exercise
        this.li = li
        this.roots = roots
        return compile(resource).toString
    }

    def CharSequence compile(Resource resource) {
        val out = new StringBuilder
        val answers = rootFor(exercise.config.answers)
        val statement = rootFor(exercise.config.statement)
        val checkbox = exercise.config.mode === Mode.CHECKBOX
        val solutions = generator.solutionsMap.get(exercise)
        var int i = li.get(0)
        for (test : exercise.tests) {
            val files = generator.programs.get(exercise)?.get(test)?.get(answers)
            // Only the choices contain code. The emendation layout shows the reference.
            var String xml = MoodleMultiChoice.text(projectPath, test.source,
                answers.name, files, solutions, test.question, i + 1, checkbox, 1.0)
            if (xml === null) {
                xml = diagramQuestion(resource, test, statement, answers, i + 1, checkbox)
            }
            if (xml !== null && !xml.empty) {
                out.append(xml)
                i++
            }
        }
        li.set(0, i)
        return out
    }

    private def EClass rootFor(List<EClass> requested) {
        if (requested !== null && !requested.empty) {
            for (root : roots) {
                if (requested.get(0).name == root.name) return root
            }
        }
        return roots.get(roots.size - 1)
    }

    // Diagram-to-text exercises use the configured Model2Text extension.
    private def String diagramQuestion(Resource resource, Test test, EClass statement,
            EClass answers, int number, boolean checkbox) {
        val diagrams = generator.diagrams.get(exercise)?.get(test)
        if (diagrams === null) return null
        val shown = diagrams.get(statement)
        val files = diagrams.get(answers)
        if (shown === null || shown.empty || files === null || files.empty) return null
        val folder = test.source.replace(".model", "")
        val id = exercise.config.identifier
        val q = new Question(MoodleLogicCircuit.expression(id, test.question), number, checkbox, 1.0)
        val path = MoodleMultiChoice.reference(shown, statement.name, folder)
        q.diagram(generator.getStringBase64("diagrams/" + folder + "/" + path))
        val solution = MoodleMultiChoice.reference(files, answers.name, folder)
        for (file : files) {
            val model = MoodleMultiChoice.modelPath(file, answers.name)
            val correct = file == solution || MoodleMultiChoice.marked(file, generator.solutionsMap.get(exercise))
            val input = if (file == solution) ModelManager.getModelsFolder() + "/" + test.source
                        else ModelManager.getOutputPath() + "/" + folder + "/" + model
            q.addText(MoodleLogicCircuit.expression(id, generator.getText(id, input, resource)), correct)
        }
        return q.xml()
    }
}
