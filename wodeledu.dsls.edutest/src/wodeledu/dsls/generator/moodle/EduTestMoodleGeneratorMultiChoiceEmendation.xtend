package wodeledu.dsls.generator.moodle

import edutest.Mode
import edutest.MultiChoiceEmendation
import edutest.Program
import edutest.Test
import java.util.ArrayList
import java.util.List
import org.eclipse.core.resources.IProject
import org.eclipse.core.resources.ResourcesPlugin
import org.eclipse.emf.ecore.EClass
import org.eclipse.emf.ecore.resource.Resource
import wodeledu.dsls.generator.EduTestSuperGenerator
import wodeledu.dsls.generator.moodle.MoodleMultiChoice.Question

class EduTestMoodleGeneratorMultiChoiceEmendation {
    var MultiChoiceEmendation exercise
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

    def String setUpAndCompile(EduTestSuperGenerator generator, MultiChoiceEmendation exercise,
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
        val blocks = new ArrayList<String>()
        for (mark : exercise.markedBlocks) blocks.add(mark.block.name)
        val solutions = generator.solutionsMap.get(exercise)
        val config = exercise.config
        val checkbox = config.mode === Mode.CHECKBOX
        val statement = if (config.statement.empty) roots.get(0) else config.statement.get(0)
        val feature = config.eClass().getEStructuralFeature("penalty")
        val penalty = if (feature === null) 0.3333333 else MoodleMultiChoice.penalty(config.eGet(feature))
        var int i = li.get(0)
        for (test : exercise.tests) {
            var String xml = MoodleMultiChoice.emendation(projectPath, test.source, statement.name,
                blocks, solutions, test.question, i + 1, checkbox, penalty)
            if (xml === null) {
                xml = diagramQuestion(test, i + 1, checkbox, penalty)
            }
            if (xml !== null && !xml.empty) {
                out.append(xml)
                i++
            }
        }
        li.set(0, i)
        return out
    }

    // A non-Python exercise keeps the model's natural-language edit descriptions.
    private def String diagramQuestion(Test test, int number, boolean checkbox, double penalty) {
        val groups = generator.options.get(exercise)?.get(test)
        if (groups === null || groups.empty) return null
        val names = new ArrayList<String>()
        if (exercise.config.statement.empty) {
            for (root : roots) names.add(root.name)
        } else {
            for (root : exercise.config.statement) names.add(root.name)
        }
        if (!exercise.config.answers.empty) names.add(exercise.config.answers.get(0).name)
        for (group : groups) {
            val selected = group.findFirst [ it.solution && it.path !== null && it.text !== null && !it.text.empty ]
            if (selected !== null) {
                val q = new Question(test.question, number, checkbox, penalty)
                val paths = MoodleMultiChoice.diagramPaths(projectPath, selected.path, names)
                if (!paths.empty) {
                    for (path : paths) q.diagram(generator.getStringBase64(path))
                    for (opt : group) {
                        if (opt.text !== null && (!opt.solution || opt.path == selected.path)) {
                            for (values : opt.text.values) {
                                for (value : values) q.addText(value, opt.solution)
                            }
                        }
                    }
                    if (q.ready()) return q.xml()
                }
            }
        }
        return null
    }
}
