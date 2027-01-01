<p align="center">
  <a href="https://gomezabajo.github.io/Wodel/">
    <img src="https://gomezabajo.github.io/Wodel/images/wodel_w_red.png" width="173" height="120" alt="Wodel logo" />
  </a>
</p>

<h1 align="center">Wodel</h1>

<p align="center"><i>A domain-specific language for model mutation</i></p>

<p align="center">
  <img src="https://img.shields.io/badge/Wodel-3.2.0-blue" alt="Wodel 3.2.0">
  <img src="https://img.shields.io/badge/Wodel_AI_Assistant-1.0.0-blueviolet" alt="Wodel AI Assistant 1.0.0">
  <a href="https://github.com/gomezabajo/Wodel/graphs/contributors"><img src="https://img.shields.io/github/contributors/gomezabajo/Wodel" alt="Contributors"></a>
  <a href="https://github.com/gomezabajo/Wodel/network/members"><img src="https://img.shields.io/github/forks/gomezabajo/Wodel" alt="Forks"></a>
  <a href="https://github.com/gomezabajo/Wodel/stargazers"><img src="https://img.shields.io/github/stars/gomezabajo/Wodel" alt="Stars"></a>
  <a href="LICENSE"><img src="https://img.shields.io/github/license/gomezabajo/Wodel" alt="License"></a>
</p>

<p align="center">
  <a href="https://gomezabajo.github.io/Wodel/">Website</a> &middot;
  <a href="https://github.com/gomezabajo/Wodel/wiki/1.-Get-Started">Tutorial</a> &middot;
  <a href="#whats-new-in-320">Release notes</a> &middot;
  <a href="https://github.com/gomezabajo/Wodel/issues">Report a bug</a>
</p>

---

## Overview

Wodel is a domain-specific language for **model mutation**. A Wodel program describes how to
change a *seed model* to produce variants called *mutants*. For example, a single command can
redirect a transition in a finite automaton. The same language can change a gate in a logic
circuit or replace an operator in a Python abstract syntax tree (AST).

Wodel works with [Eclipse Modeling Framework (EMF)](https://eclipse.dev/modeling/emf/)
metamodels. Its Eclipse plug-ins let you write mutation programs, generate mutants, check
constraints and inspect the changes made to each model.

| Tool | What you can do |
| --- | --- |
| [Wodel](#mutation-and-validation) | Define mutation operators, run them on seed models and inspect the mutation registry. |
| [Wodel AI Assistant](#wodel-ai-assistant) | Run project commands in Eclipse, analyze results and use an optional language model to draft programs or generate seeds. |
| [Wodel-Edu](#wodel-edu) | Turn seeds and mutants into exercises, including Moodle quizzes. |
| [Wodel-Test](#wodel-test) | Build a mutation testing tool for a language and measure how well a test suite detects changes. |

[Wodel4diac](https://github.com/gomezabajo/Wodel4diac) supports [Eclipse 4diac](https://eclipse.dev/4diac/)
and IEC 61499 in a separate repository.

## What's new in 3.2.0

**January 1, 2027**

- **Semantic validation.** New validators check deterministic finite automata (DFAs) for
  unreachable states and missing transitions, and logic circuits for invalid wiring and cycles.
- **Python mutations.** A new [Python AST example](#python-operators) demonstrates exhaustive
  operator replacement. [Wodel extended features](wodel.additions/feature.xml) now includes
  a Python validator that checks compilation with CPython and a comparator that detects
  trivial compiler equivalence (TCE).
- **Moodle export.** [Wodel-Edu](#wodel-edu) groups DFA alternatives by the language they accept,
  pairs circuit diagrams with Boolean expressions and preserves indentation in Python questions.
- **Mutation engine.** Object creation now resolves types and references against the model
  being mutated. The exhaustive generator handles attribute assignments after operations and
  checks both ends of a named reference swap.
- **Mutation testing.** [Wodel-Test](#wodel-test) adds a Python update-site wizard and includes
  validators when packaging tools for automata and circuits. ATL validation finds metamodels
  in nested project folders. Java comparison reads the complete class file.
  Five [ATL example programs](wodeltest.extension.examples/mutator/atl) now use exhaustive generation.
- **Eclipse packaging.** The build settings now include `plugin.xml` for the DFA, logic
  circuit and Python validators, the Python TCE comparator and Wodel-Edu's Python
  code generator. Eclipse uses these files to register the extensions.
- **Tooling.** Wodel and Wodel-Edu now use Xtext 2.45.0 for code generation.
  Circuit diagram rendering now uses Apache Batik 1.20.

[Install Wodel](#installation) · [Run the first example](#getting-started) ·
[Browse the source](#repository-guide) · [Cite Wodel](#citing-wodel)

## Requirements

- Use **Java 21** with Eclipse Modeling Tools or an Eclipse IDE configured for Java and DSL
  development. Wodel uses EMF, EMF Compare, OCL and Xtext.
- For a source build, use **Xtext 2.45.0** to match the generated code.
  The [assistant manifest](wodel.ai.assistant/META-INF/MANIFEST.MF) requires Xtext 2.44 or
  later in the 2.x series. The [DFA](wodel.semantic.validation.dfa/META-INF/MANIFEST.MF)
  and [circuit](wodel.semantic.validation.lc/META-INF/MANIFEST.MF) validators require EMF
  Ecore 2.44 and Ecore XMI 2.41 or later in their respective 2.x series.
- For Python compiler checks, use [CPython](#python-operators). Only the assistant's
  [generative features](#wodel-ai-assistant) require an API key.

## Installation

### Eclipse update site

1. Open **Help → Install New Software…** and choose **Add…**.
2. Enter `Wodel` as the name and use the following location.

   ```text
   https://gomezabajo.github.io/Wodel/update-site/
   ```

3. Select **Wodel core**, **EMF model validation**, **EMF model comparison** and
   **Wodel examples** for the quick start. Add the features you need from the table below.
4. Review the dependencies, complete the wizard and restart Eclipse when prompted.

| To use | Select |
| --- | --- |
| Semantic validation and comparison for DFAs, logic circuits and Python | **Wodel extended features** |
| Mutation metrics | **Mutation footprints views** |
| Native seed generation with USE/Kodkod | **Seed automated synthesis** |
| Exercise generation, sample projects and Python code rendering | **Wodel-Edu core** and **Wodel-Edu extended features** |
| Mutation testing, examples and update-site wizards | **Wodel-Test core** and **Wodel-Test extended features** |

- **Check Python mutants.** The [Wodel extended features](wodel.additions/feature.xml)
  package includes the Python validator and TCE comparator. Both require `wodeltest.extension`.
  If Eclipse reports that bundle as missing, select [Wodel-Test core](wodel.wodeltest/feature.xml)
  from the same update site.
- **Display Python code in exercises.** The [Wodel-Edu extended features](wodeledu.additions/feature.xml)
  package includes the [Python model-to-text plug-in](wodeledu.model2text.py). See the
  [Moodle example](#generate-moodle-questions) for how to use it.

The [update site](https://gomezabajo.github.io/Wodel/update-site/) serves published builds.
The [project website](https://gomezabajo.github.io/Wodel/) also links to preconfigured
distributions. Check the build you are installing if you need a specific release.

### From source

Clone the [repository](https://github.com/gomezabajo/Wodel) and import the required projects
through **File → Import… → General → Existing Projects into Workspace** in Eclipse with the
Plug-in Development Environment (PDE). Use the [feature definitions](#repository-guide) to
choose the projects. Resolve the target platform and local JARs listed in each bundle's
`META-INF/MANIFEST.MF` and `.classpath` before launching an Eclipse Application.
For example, the [Wodel utilities project](wodel.utils/.classpath) references
`lib/jython-standalone-2.7.5.jar`, and [ATL comparison](wodel.semantic.comparison.atl/.classpath)
references `lib/xmlunit-core-2.14.1.jar`.

## Getting started

1. Open **File → New → Other… → Wodel → Examples → Finite Automata (1)**.
2. Accept the defaults. The wizard creates the `fa1` project, a program in
   `src/fa1.mutator` and [seed models](wodel.project.examples/models/automata) in `data/model/`.
3. Right-click `src/fa1.mutator` and select **Wodel… → Execute Mutations**.
4. Open `data/out/` to inspect the generated models. To trace a change, enable
   **Generate registry** in **Preferences → Wodel** before running the program.

For your own metamodel, choose **File → New → Other… → Wodel → New Wodel Project**.
See the [tutorial](https://github.com/gomezabajo/Wodel/wiki/1.-Get-Started) and
[additional examples](https://gomezabajo.github.io/Wodel/samples.html).

![Wodel editor and mutation views in Eclipse](https://gomezabajo.github.io/Wodel/images/wodelIDE.png)

## Mutation and validation

### Redirect a transition

This smaller program uses the default `fa1` project paths. It requests two mutants. Each
application selects a transition and redirects its `tar` reference to a different state.

```text
generate 2 mutants
in "data/out/"
from "data/model/"
metamodel "/fa1/data/model/DFAAutomaton.ecore"

with commands {
    modify target tar from one Transition to other State
}
```

For example, [`dfa1.model`](wodel.project.examples/models/automata/dfa1.model) has a transition
from `s0` to the final state `s1` on input `a`. Redirecting that transition to `s0` makes the
automaton reject the one-letter word `a`. Validation and duplicate filtering can reduce the
number of mutants saved.

Wodel's nine mutation primitives cover object and reference creation and deletion, reference
redirection, attribute changes, cloning and retyping. Use `with blocks` to name groups of
commands, `from` to chain blocks and `constraints` to add OCL invariants. Use
`generate exhaustive mutants` to enumerate applicable choices. See the
[Wodel grammar](wodel.dsls.wodel/src/wodel/dsls/Wodel.xtext) for the full syntax.

<details>
<summary>Chain two blocks and require every state to be reachable</summary>

The second block renames a state in a mutant produced by the first block. The OCL constraint
follows incoming transitions to check that each state is reachable from an initial state.

```text
generate mutants
in "data/out/"
from "data/model/dfa1.model"
metamodel "/fa1/data/model/DFAAutomaton.ecore"

with blocks {
    redirect {
        modify target tar from one Transition to other State
    } [2]
    rename from redirect repeat=no {
        modify one State with { name = random-string(4,6) }
    } [3]
}
constraints {
    context State connected:: "isInitial or Set{self}->
        closure(s | Transition.allInstances()->
        select(t | t.tar=s)->collect(src))->exists(s | s.isInitial)"
}
```

</details>

### Python operators

Under **File → New → Other… → Wodel → Examples**, choose the Python example.
The [wizard](wodel.project.examples/src/wodel/project/examples/wizards/PythonWizard.java)
creates a project called `python` by default. It includes a [Python 3.14 AST metamodel](wodel.project.examples/models/py/python.ecore)
and a [seed model](wodel.project.examples/models/py/bits.model) with five bitwise operations.
The following program isolates one block from that example.

```text
generate exhaustive mutants
in "data/out/"
from "data/model/"
metamodel "/python/data/model/python.ecore"

with blocks {
    bwor_lshift {
        retype one LShift as [RShift, BitOr, BitXor, BitAnd]
    }
}
```

For `x << n`, the four candidate replacements are `x >> n`, `x | n`, `x ^ n` and `x & n`.
The [Python validator](wodel.semantic.validation.py) compiles a Python file or the source
rendered from an AST. The [TCE comparator](wodel.semantic.comparison.py) compares normalized
CPython bytecode. Neither check imports or runs the candidate module. A bytecode difference
alone cannot establish that two programs behave differently.

Set the JVM property `wodel.python.executable` or the environment variable `WODEL_PYTHON`
to the CPython executable. The property takes precedence. The defaults are `python` on
Windows and `python3` elsewhere.

With **Wodel extended features** installed, select the Python project and open
**Preferences → Wodel**. Choose **Python program semantic validation** to check compilation.
To filter compiler-equivalent mutants, enable **Discard semantic equivalent mutants** and
select **Python program semantic comparison (TCE)**.

### Choose the checks for your model

Select the project and open **Preferences → Wodel**. The available extensions depend on the
metamodel namespace and installed plug-ins.
Choose a domain validator under **Mutants valid programs extension**. To filter equivalent
mutants, enable **Discard semantic equivalent mutants** and select a comparator.
Validation checks a candidate on its own. Comparison can tell you whether it differs from the seed.

| Domain | Validation | Comparison |
| --- | --- | --- |
| EMF | [Model conformance](wodel.syntactic.validation.emf) and configured constraints | [Syntactic duplicate detection](wodel.syntactic.comparison.emf) |
| DFA | [Six DFA rules](wodel.semantic.validation.dfa) cover initial and final states, unique state names and alphabet symbols, reachability and deterministic, complete transitions. | [Accepted languages](wodel.semantic.comparison.dfa) |
| Logic circuits | [Gate arity, names and wiring](wodel.semantic.validation.lc). The default profile also requires an acyclic circuit with one output. | [Generated Boolean expressions](wodel.semantic.comparison.lc) |
| Python | [EMF checks and CPython compilation](wodel.semantic.validation.py) | [Trivial compiler equivalence](wodel.semantic.comparison.py) |
| Java | [Java program validation](wodel.semantic.validation.java) | [Compiled class files](wodel.semantic.comparison.java) |
| ATL | [Transformation analysis with anATLyzer](wodel.semantic.validation.atl) | [Compiled ATL modules (.asm)](wodel.semantic.comparison.atl) |

The introductory automata include partial transition tables. The DFA validator requires exactly
one outgoing transition per symbol at every state. For that check, use the
[complete DFA examples](wodel.project.examples/models/wodeledufa) with their accompanying
`DFAAutomaton.ecore`. Both sets of examples use the same namespace.

## Wodel AI Assistant

**Wodel AI Assistant 1.0.0** is part of Wodel core. With a Wodel project selected, open
**Window → Show View → Other… → Wodel → Chat** and type `/help`. Project inspection, source
validation and mutation execution work without an API key.

For the default `fa1` example, enter these commands one at a time. Wait for generation to
finish before checking coverage.

```text
/validate
/blocks
/generate program=fa1.mutator mutants=10 attempts=5 seed=42 registry=true
/adequacy program=fa1.mutator
```

Here, `seed=42` controls the random number generator. A *seed model* is the input model
that Wodel mutates. The registry records which commands ran and which objects they changed.

| Task | Commands |
| --- | --- |
| Inspect the project and installation | `/project`, `/blocks`, `/validate`, `/doctor` |
| Execute one program, all programs or a configured run | `/run`, `/all`, `/generate` |
| Open the mutant or operator generation wizard | `/mutants`, `/operators` |
| Analyze changes and coverage | `/explain-mutant`, `/adequacy`, `/why-no-mutants`, `/metrics` |
| Compare results and record a run | `/compare-mutants`, `/equivalents`, `/compare-seeds`, `/reproduce` |
| Use installed Wodel-Test features | `/test`, `/test-results`, `/survivors`, `/optimise-mutants` |
| Clear generated files or registry data | `/clean-output`, `/clean-registry` |

### Author programs and generate seeds

Use `/seeds 3` for native synthesis with the optional USE/Kodkod synthesizer. This command
works without an API key.

For generative tasks, set **gen-AI API Key** in **Preferences → Wodel** or set
`OPENAI_API_KEY` before starting Eclipse. The assistant can send source code, metamodel
information and example models to the configured API. Use project data you can share with that service.

- Use `/explain` and `/diagnose` to investigate a program. Use `/author`, `/suggest` or
  `/repair` to request source changes. Review the proposed repair first. The assistant writes
  a repair only when you explicitly add `apply=true` and Xtext reports no errors.
- Use `/seeds-ai 3` to request three XMI models. The assistant uses the metamodel and
  Wodel program as context, checks candidates with EMF and Wodel, retries invalid output
  and rejects duplicate fingerprints. Accepted models use the name `<program>_aiN.model`.
- After a run with `registry=true`, use `/improve-seeds` to request models targeting uncovered
  mutation commands. Rerun generation and use `/adequacy` to see whether coverage improved.

## Wodel-Edu

Wodel-Edu turns mutation blocks into exercises. With the example plug-ins installed, open
**File → New → Other… → Wodel → Wodel-Edu** and choose
[Finite Automata](wodeledu.extension.examples/models/wodeledufa),
[Logic Circuits](wodeledu.extension.examples/models/wodeledulc),
[UML Class Diagrams](wodeledu.extension.examples/models/wodeleducd) or
[Python Programming](wodeledu.extension.examples/models/wodeledupy).

The [EduTest grammar](wodeledu.dsls.edutest/src/wodeledu/dsls/EduTest.xtext) defines
seven exercise types. Alternative responses have separate keywords for diagrams and text.

| Exercise | EduTest keyword | Student task |
| --- | --- | --- |
| Alternative response | `AlternativeResponse`, `AlternativeTextResponse` | Decide whether a diagram or textual representation is correct. |
| Diagram choice | `MultiChoiceDiagram` | Select the correct diagram. |
| Text choice | `MultiChoiceText` | Select the correct text or program. |
| Emendation | `MultiChoiceEmendation` | Identify the edits that correct a diagram or program. |
| Matching | `MatchPairs` | Match each variant to its description. |
| Missing words | `MissingWords` | Choose an option for each gap. |
| Drag and drop | `DragAndDropText` | Drag items into the correct positions. |

### Generate Moodle questions

Choose **Preferences → Wodel-Edu → Wodel-Edu mode → Moodle**. Generate the mutants for
the example, then save the corresponding `.test` file. With the default output settings,
look for the Moodle XML in `src-gen/xml/`. Other modes include Web, HotPotatoes, PoLyGloT,
AndroidApp and iOSApp.

- **DFA matching.** For a `reg-exp` question, Wodel-Edu excludes mutants that recognize
  the seed language and keeps one representative per distinct changed language. Each question
  needs at least two such languages over the seed's alphabet.
- **Logic circuits.** A `bool-exp` true/false question uses the original Boolean expression
  even when the displayed diagram is a mutant. Repair questions can ask students to identify
  a gate change.
- **Python.** In an EduTest `.test` file, use `text='py-code'` to display Python source
  generated from a Python 3.14 AST. For example, the
  [Python Programming wizard](wodeledu.extension.examples/src/wodeledu/extension/examples/wizards/WodelEduPythonWizard.java)
  uses [`max2.model`](wodeledu.extension.examples/models/wodeledupy/max2.model) to ask students
  which function returns the larger of two integers. Matching questions pair code variants
  with their edits. Missing-word questions draw alternatives from a single token position.
  Drag-and-drop questions can ask students to restore the order of assignments.
  The multiple-choice generator removes duplicate answers and balances positive and negative
  credit for checkbox questions.

[Wodel-Edu website](https://gomezabajo.github.io/Wodel/wodel-edu.html) ·
[Wodel-Edu tutorial](https://github.com/gomezabajo/Wodel/wiki/2.-Get-Started-with-Wodel-Edu)

## Wodel-Test

Wodel-Test generates an Eclipse plug-in for mutation testing in a target language. You
provide a metamodel, mutation operators and the code that connects the language to its
test runner. The resulting tool creates mutants, runs the test suite and reports which
mutants the tests killed and which survived.

Under **File → New → Other… → Wodel**, select **Wodel-Test** to create an example project
or **Wodel-Test update-sites** to package a tool. The example wizards cover Java, ATL,
finite automata (FA), logic circuits (LC), chatbots and Python.

### Try the Python example

Choose **Wodel-Test → Python**. The [example runner](wodeltest.extension.examples/wodeltest/py/WodelTest.java)
invokes `python -m pytest`. Ensure that Eclipse can find `python` on its path and that
this interpreter has `pytest` installed. The `WODEL_PYTHON` setting applies to the compiler
checks only.

The example pairs [`bits.py`](wodeltest.extension.examples/wodeltest/sample/py/sut/bits.py)
with [`test_bits.py`](wodeltest.extension.examples/wodeltest/sample/py/test/test_bits.py).
For instance, a test expects `desplazar_izquierda(4, 1)` to return `8`. Replacing `<<` with
`>>` returns `2`, so that test kills the mutant.

### Package a Python mutation testing tool

To distribute your own tool, choose **Wodel-Test update-sites → Wodel-Test for Python**.
The [wizard](wodeltest.extension.examples/src/wodeltest/extension/examples/wizards/generators/updatesite/WodelTest4PyUpdateSiteWizard.java)
selects `wodel.semantic.validation.py` and `wodel.semantic.comparison.py` for the generated
update site. To use these checks in an existing Eclipse installation, select
**Wodel extended features** from the [main Wodel update site](#eclipse-update-site).

[Wodel-Test website](https://gomezabajo.github.io/Wodel/Wodel-Test/) ·
[Companion repository](https://github.com/gomezabajo/Wodel-Test) ·
[Designer tutorial](https://github.com/gomezabajo/Wodel-Test/wiki/Get-Started-with-Wodel%E2%80%90Test-Designer)

## Repository guide

The [main Wodel update site](wodel.updatesite/site.xml), [Wodel-Edu](wodeledu.updatesite/site.xml),
[Wodel-Test Designer](wodeltest.designer/site.xml) and [Wodel-Test](wodeltest.updatesite/site.xml)
each have a `site.xml` descriptor. Each feature's `feature.xml` identifies its plug-ins.

When exporting a plug-in that contributes an Eclipse extension, include its `plugin.xml`
in the `bin.includes` list in `build.properties`. For example, the Python renderer's
[extension declaration](wodeledu.model2text.py/plugin.xml) registers the class that
generates code, and its [build settings](wodeledu.model2text.py/build.properties)
include that declaration in the binary build.

| Area | Source and feature definitions |
| --- | --- |
| Wodel | [Core](wodel.core/feature.xml), [DSL](wodel.dsls.wodel), [project wizards](wodel.project), [execution](wodel.run), [runtime utilities](wodel.utils), [examples](wodel.examples/feature.xml) |
| Domain checks | [Wodel extended features](wodel.additions/feature.xml) for DFAs, logic circuits and Python. [Wodel-Test extended features](wodeltest.additions/feature.xml) for Java and ATL. |
| Extension points | [Semantic validation](wodel.semantic.validation), [semantic comparison](wodel.semantic.comparison), [post-processors](wodel.postprocessor), [JSON output](wodel.json/feature.xml) |
| Analysis and generation | [Registry](wodel.registry), [footprints](wodel.footprints/feature.xml), [seed synthesis](wodel.seed.synthesis/feature.xml), [AI assistant](wodel.ai.assistant) |
| ASPLE | [ASPLE](wodel.asple/feature.xml), [ASPLE grammar](wodel.dsls.asple/src/wodel/dsls/ASPLE.xtext) |
| Wodel-Edu | [Core](wodel.wodeledu/feature.xml), [extensions](wodeledu.additions/feature.xml), [Moodle generators](wodeledu.dsls.edutest/src/wodeledu/dsls/generator/moodle), [ModelDraw](wodeledu.dsls.modeldraw), [ModelText](wodeledu.dsls.modeltext), [MutaText](wodeledu.dsls.mutatext) |
| Wodel-Test | [Core](wodel.wodeltest/feature.xml), [extensions](wodeltest.additions/feature.xml), [designer](wodeltest.designer), [examples](wodeltest.extension.examples), [subsumption optimizer](wodeltest.optimiser.subsumption) |

## Roadmap

Further work includes measuring structural diversity among seed models, connecting mutation
traces to test results and evaluating seed generation on a wider range of metamodels.

## Acknowledgements and third-party components

Wodel builds on [Xtext](https://eclipse.dev/Xtext/), [Sirius](https://eclipse.dev/sirius/)
and [Epsilon](https://eclipse.dev/epsilon/). The repository includes components from
[anATLyzer](https://github.com/anatlyzer/anatlyzer) for ATL analysis,
[eFinder](https://github.com/jesusc/efinder) for model finding and constraint solving,
and [tinytools](https://github.com/jesusc/tiny-tools) for EMF utilities.

## Citing Wodel

If you use Wodel, Wodel-Edu or Wodel-Test in academic work, please cite the relevant publications.

<details>
<summary>BibTeX entries for Wodel, Wodel-Edu and Wodel-Test</summary>

```bibtex
@inproceedings{GomezAbajo2016Wodel,
  author    = {G\'omez-Abajo, Pablo and Guerra, Esther and de Lara, Juan},
  title     = {Wodel: A Domain-Specific Language for Model Mutation},
  booktitle = {Proceedings of the 31st Annual ACM Symposium on Applied Computing (SAC)},
  pages     = {1968--1973},
  year      = {2016},
  doi       = {10.1145/2851613.2851751}
}

@article{GomezAbajo2017Exercises,
  author  = {G\'omez-Abajo, Pablo and Guerra, Esther and de Lara, Juan},
  title   = {A Domain-Specific Language for Model Mutation and Its Application
             to the Automated Generation of Exercises},
  journal = {Computer Languages, Systems \& Structures},
  volume  = {49},
  pages   = {152--173},
  year    = {2017}
}

@article{GomezAbajo2018Tool,
  author  = {G\'omez-Abajo, Pablo and Guerra, Esther and de Lara, Juan and Merayo, Mercedes G.},
  title   = {A Tool for Domain-Independent Model Mutation},
  journal = {Science of Computer Programming},
  volume  = {163},
  pages   = {85--92},
  year    = {2018}
}

@article{GomezAbajo2021WodelTest,
  author  = {G\'omez-Abajo, Pablo and Guerra, Esther and de Lara, Juan and Merayo, Mercedes G.},
  title   = {Wodel-Test: A Model-Based Framework for Language-Independent Mutation Testing},
  journal = {Software and Systems Modeling},
  volume  = {20},
  pages   = {767--793},
  year    = {2021},
  doi     = {10.1007/s10270-020-00827-0}
}

@article{GomezAbajo2025WodelTestSoftwareX,
  author  = {G\'omez-Abajo, Pablo and Guerra, Esther and de Lara, Juan},
  title   = {Wodel-Test: A Model-Based Framework for Engineering
             Language-Specific Mutation Testing Tools},
  journal = {SoftwareX},
  volume  = {31},
  year    = {2025},
  issn    = {2352-7110},
  publisher = {Elsevier}
}
```

</details>

## Funding

This work has been funded by the Spanish Ministry of Science (RTI2018-095255-B-I00, project
"MASSIVE") and the R&D programme of Madrid (P2018/TCS-4314, project
"[FORTE](https://antares.sip.ucm.es/forte-cm/)").

## License

The Wodel plug-ins developed by this project are distributed under the
[**Eclipse Public License 2.0 (EPL-2.0)**](LICENSE). Bundled third-party components,
including the `anatlyzer.*` projects, retain their original licenses. See the license
headers and notices in each project.

## Credits

The [miso research group](http://www.miso.es/) at Universidad Autónoma de Madrid started
Wodel in September 2013. Víctor López Rivero implemented the initial IDE. Pablo Gómez-Abajo
has developed Wodel since March 2015, with supervision from Esther Guerra and Juan de Lara
and, during his doctoral studies, Mercedes G. Merayo. The project includes work carried out
at Universidad Autónoma de Madrid and Universidad de Murcia.

Thanks to [@jameseb7](https://github.com/jameseb7) for helping resolve the Ubuntu/Linux
compatibility issue.
