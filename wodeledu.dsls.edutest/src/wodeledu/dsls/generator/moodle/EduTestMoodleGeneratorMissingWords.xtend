package wodeledu.dsls.generator.moodle

import org.eclipse.emf.ecore.resource.Resource
import org.eclipse.emf.ecore.EClass
import java.util.List
import wodel.utils.manager.ModelManager
import edutest.Program
import wodeledu.dsls.generator.EduTestSuperGenerator
import org.eclipse.core.resources.IProject
import org.eclipse.emf.common.util.URI
import org.eclipse.core.resources.ResourcesPlugin
import edutest.MissingWords
import edutest.Test
import wodeledu.dsls.generator.TestOption
import wodeledu.dsls.generator.ComparableSimpleEntry
import java.util.AbstractMap.SimpleEntry
import java.io.File
import wodeledu.utils.manager.WodelEduManager

class EduTestMoodleGeneratorMissingWords {
	var MissingWords exercise
	var IProject project
	var String projectPath
	var String outputFolder
	var String projectName
	var String workspacePath
	var EduTestSuperGenerator generator
	var Program program
	var List<Integer> li
	var List<EClass> roots
	
	def protected static IProject projectOf(Resource r) {
		var URI uri = r.getURI()
		if (uri !== null && uri.isPlatformResource()) {
			var String projectName = uri.segment(1)
			return ResourcesPlugin.getWorkspace().getRoot().getProject(projectName)
		}
		return null
	}
	def String setUpAndCompile(EduTestSuperGenerator generator, MissingWords exercise, Program program, Resource resource, List<Integer> li, List<EClass> roots) {
		this.project = projectOf(resource)
		this.projectPath = (project !== null) ? project.getLocation().toFile().getPath().replace("\\", "/") : null
		this.outputFolder = ModelManager.getOutputFolder()
		this.projectName = project !== null ? project.getName() : null
		this.workspacePath = ResourcesPlugin.getWorkspace().getRoot().getLocation().toString().replace("\\", "/")
		this.generator = generator
		this.exercise = exercise
		this.program = program
		this.li = li
		this.roots = roots
		return resource.compile().toString()		
	}

	// Single gate retypes require one location and type on each side.
	// Keep the existing Python and general diagram branches for other exercises.
	private def String renderSpecial(Test test, EClass statementClass) {
		if (exercise.markedBlocks.empty) return null
		if (MoodleLogicCircuit.supports(statementClass) && exercise.markedBlocks.size == 1) {
			val rendered = MoodleLogicCircuit.repair("gapselect", projectPath, ModelManager.getOutputPath(),
				test.source, exercise.markedBlocks.get(0).block.name, test.question,
				generator.options.get(exercise)?.get(test), li.get(0) + 1, false, 0.3333333)
			li.set(0, li.get(0) + 1)
			return rendered
		}
		return MoodlePythonQuestions.missingWords(projectPath, test.source,
			statementClass.name, exercise.markedBlocks.get(0).block.name, test.question)
	}

	def compile(Resource resource) '''
<!-- «var EClass answersClass = null»-->
<!-- «var EClass statementClass = null»-->
«FOR EClass root : roots»
«IF exercise.config.answers !== null && exercise.config.answers.size() > 0»
«IF exercise.config.answers.get(0).name.equals(root.name)»
«{answersClass = root; ""}»
«ENDIF»
«ELSEIF exercise.config.answers !== null && exercise.config.answers.size() === 0»
«{answersClass = root; ""}»
«ENDIF»
«IF exercise.config.statement !== null && exercise.config.statement.size() > 0»
«IF exercise.config.statement.get(0).name.equals(root.name)»
«{statementClass = root; ""}»
«ENDIF»
«ELSEIF exercise.config.statement !== null && exercise.config.statement.size() === 0»
«{statementClass = root; ""}»
«ENDIF»
«ENDFOR»
«IF answersClass === null»
«{answersClass = roots.get(roots.size() - 1); ""}»
«ENDIF»
«IF statementClass === null»
«IF roots.size() > 1»
«{statementClass = roots.get(1); ""}»
«ELSE»
«{statementClass = roots.get(0); ""}»
«ENDIF»
«ENDIF»
«FOR Test test : exercise.tests»
«val String specialQuestion = renderSpecial(test, statementClass)»
«IF specialQuestion !== null»
«specialQuestion»
«ELSE»
<!-- «var int k = 0»-->
<!-- «var int solution = 0»-->
<!-- «var String textWithGaps = ""»-->
<!-- «var TestOption op = null»-->
«IF !exercise.markedBlocks.empty && generator.options.get(exercise) !== null && generator.options.get(exercise).get(test) !== null && !generator.options.get(exercise).get(test).empty»
«var int rndIndex = WodelEduManager.getRandomIndex(generator.options.get(exercise).get(test))»
«FOR TestOption opt : generator.options.get(exercise).get(test).get(rndIndex)»
«IF opt.path !== null && opt.path.contains(exercise.markedBlocks.get(0).block.name)»
«{op = opt; ""}»
«ENDIF»
«ENDFOR»
«IF op !== null»
<!-- «var String diagram = op.path»-->
«IF op.options !== null»
«FOR String key : op.options.keySet()»
<!-- «var int tmp = k»-->
<!--«var String opWithGaps = ""»-->
«FOR String text : op.text.get(key)»
<!--«k++»-->
<!--«opWithGaps += text + "%" + k + " "»-->
«ENDFOR»
<!-- «k = tmp»-->
<!-- «var List<ComparableSimpleEntry<String, SimpleEntry<EClass, SimpleEntry<String, SimpleEntry<Integer, Boolean>>>>> entries = op.options.get(key)»-->
«FOR ComparableSimpleEntry<String, SimpleEntry<EClass, SimpleEntry<String, SimpleEntry<Integer, Boolean>>>> entry : entries»
<!--«solution++»-->
«IF entry.getValue().getValue().getValue().getValue() == true»
<!-- «k++»-->
<!-- «opWithGaps = opWithGaps.replace("%" + k, "[[" + solution + "]]")»-->
«ENDIF»
«ENDFOR»
<!-- «k++»-->
<!-- «opWithGaps = opWithGaps.replace(" %" + k, "")»-->
<!-- «textWithGaps += opWithGaps.trim() + ".<br>"»-->
«ENDFOR»
«IF diagram.length > 0»
<!--«var String data = diagram.substring(diagram.indexOf("/data/out/") + ("/data/out/").length, diagram.lastIndexOf("/"))»-->
<!--«var String model = data.substring(0, data.lastIndexOf("/"))»-->
<!--«var String mutOperator = data.substring(data.indexOf(model + "/") + (model + "/").length(), data.length())»-->
<!--«{diagram = "diagrams/" + model + "/" + mutOperator + "/" + statementClass.name + "_" + diagram.substring(diagram.lastIndexOf("/") + 1, diagram.length())}»-->
<!--«var File file = new File(workspacePath + "/" + projectName +  "/src-gen/html/" + diagram)»-->
«IF file.isFile && file.exists()»
<question type="gapselect">
<name>
<text><![CDATA[<p>«test.question.replace("\"", "'")»<br></p>]]></text>
</name>
<questiontext format="html">
<text><![CDATA[<p>«test.question.replace("\"", "'")»</p><p>«textWithGaps.trim()»</p><p><img alt="Diagram" style="max-width:100%;height:auto;" src="data:image/png;base64,«generator.getStringBase64(diagram)»"></p>]]></text>
</questiontext>
<generalfeedback format="html">
<text></text>
</generalfeedback>
<defaultgrade>1.0000000</defaultgrade>
<penalty>0.3333333</penalty>
<hidden>0</hidden>
<idnumber></idnumber>
<shuffleanswers>0</shuffleanswers>
<correctfeedback format="html">
<!--<text>Respuesta correcta</text>-->
<text>Right answer.</text>
</correctfeedback>
<partiallycorrectfeedback format="html">
<!--<text>Respuesta parcialmente correcta.</text>-->
<text>Partially right answer.</text>
</partiallycorrectfeedback>
<incorrectfeedback format="html">
<!--<text>Respuesta incorrecta.</text>-->
<text>Wrong answer.</text>
</incorrectfeedback>
<shownumcorrect/>
«FOR String key : op.options.keySet()»
<!-- «var List<ComparableSimpleEntry<String, SimpleEntry<EClass, SimpleEntry<String, SimpleEntry<Integer, Boolean>>>>> entries = op.options.get(key)»-->
«FOR ComparableSimpleEntry<String, SimpleEntry<EClass, SimpleEntry<String, SimpleEntry<Integer, Boolean>>>> entry : entries»
<selectoption>
<text>«entry.getKey().trim()»</text>
<group>«entry.getValue().getValue().getValue().getKey()»</group>
</selectoption>
«ENDFOR»
«ENDFOR»
</question>
«ENDIF»
«ENDIF»
«ENDIF»
«ENDIF»
«ENDIF»
«ENDIF»
«ENDFOR»
'''
}
