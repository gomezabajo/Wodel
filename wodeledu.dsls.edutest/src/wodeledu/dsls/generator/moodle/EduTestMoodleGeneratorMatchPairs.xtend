package wodeledu.dsls.generator.moodle

import edutest.MatchPairs
import edutest.Program
import edutest.Test
import java.io.File
import java.util.ArrayList
import java.util.LinkedHashMap
import java.util.List
import org.eclipse.core.resources.IProject
import org.eclipse.core.resources.ResourcesPlugin
import org.eclipse.core.runtime.Path
import org.eclipse.emf.ecore.EClass
import org.eclipse.emf.ecore.resource.Resource
import wodeledu.dsls.generator.EduTestSuperGenerator
import wodeledu.dsls.generator.TestOption

class EduTestMoodleGeneratorMatchPairs {
    var MatchPairs exercise
    var EduTestSuperGenerator generator
    var List<Integer> li
    var List<EClass> roots

    def protected static IProject projectOf(Resource r) {
        val uri = r.getURI()
        if (uri !== null && uri.isPlatformResource)
            return ResourcesPlugin.getWorkspace().getRoot().getProject(uri.segment(1))
        return null
    }

    def String setUpAndCompile(EduTestSuperGenerator generator, MatchPairs exercise,
            Program program, Resource resource, List<Integer> li, List<EClass> roots) {
        this.generator = generator
        this.exercise = exercise
        this.li = li
        this.roots = roots
        return compile(resource).toString
    }

    def CharSequence compile(Resource resource) {
        val out = new StringBuilder
        var int number = li.get(0)
        for (test : exercise.tests) {
            val groups = generator.options.get(exercise)?.get(test)
            // Keep the seed, programs and labels in the same option group.
            val group = groups?.findFirst [ it !== null && !it.empty ]
            if (group !== null) {
                try {
                    out.append(render(resource, test, group, number + 1))
                    number++
                } catch (IllegalArgumentException ex) {
                    throw new IllegalArgumentException("MatchPairs " + test.source + " - " + ex.message, ex)
                }
            }
        }
        li.set(0, number)
        return out
    }

    private def String render(Resource resource, Test test, List<TestOption> group, int number) {
        if (group.exists [ it === null || it.entry === null || it.entry.key === null ])
            throw new IllegalArgumentException("Missing mutant model in option group")
        val first = group.get(0)
        val identifier = exercise.config.identifier
        val image = if (identifier == "py-code") null else diagram(resource, first.path)
        val dfa = identifier == "reg-exp" && DfaMatchPairs.supports(first.seed)
        if (dfa && image === null)
            throw new IllegalArgumentException("Missing DFA reference diagram for " + first.path)
        if (image !== null) {
            val pairs = new LinkedHashMap<String, String>()
            val candidates = if (dfa) DfaMatchPairs.select(group) else group
            for (opt : candidates) {
                val row = generator.getText(identifier, modelFile(opt.entry.key), resource)
                MoodleMatchPairs.addText(pairs, MoodleLogicCircuit.expression(identifier, row),
                    MoodleLogicCircuit.descriptions(identifier, opt))
            }
            return MoodleMatchPairs.diagram(number, MoodleLogicCircuit.expression(identifier, test.question), generator.getStringBase64(image), pairs)
        }

        // Render both sides through the same Model2Text extension. The registry's
        // natural-language retype description can resolve both objects on the seed.
        val original = generator.getText(identifier, modelFile(first.seed), resource)
        val programs = new ArrayList<String>()
        for (opt : group) {
            programs.add(generator.getText(identifier, modelFile(opt.entry.key), resource))
        }
        return MoodleMatchPairs.python(number, test.question, original, programs)
    }

    private def String modelFile(Resource model) {
        val uri = model?.getURI()
        if (uri !== null && uri.isFile) return uri.toFileString()
        if (uri !== null && uri.isPlatformResource) {
            val file = ResourcesPlugin.getWorkspace().getRoot().getFile(new Path(uri.toPlatformString(true)))
            if (file.location !== null) return file.location.toFile().getAbsolutePath()
        }
        throw new IllegalArgumentException("Cannot locate model " + uri)
    }

    private def String diagram(Resource resource, String path) {
        val project = projectOf(resource)
        if (project === null || project.location === null || path === null) return null
        val folder = new File(project.location.toFile(), "src-gen/html")
        val split = path.lastIndexOf("/") + 1
        val names = new ArrayList<String>()
        if (!exercise.config.statement.empty) names.add(exercise.config.statement.get(0).name)
        if (!exercise.config.answers.empty) names.add(exercise.config.answers.get(0).name)
        if (roots !== null && !roots.empty) names.add(roots.get(roots.size - 1).name)
        for (name : names) {
            val file = path.substring(0, split) + name + "_" + path.substring(split)
            if (new File(folder, file).isFile) return file
        }
        return null
    }
}
