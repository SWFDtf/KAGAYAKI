package de.swfdtf.tools;

import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.VJavaAst;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Spielt alle Menüpfade eines importierten Projekts mit der echten {@link ScriptRuntime} durch. */
final class ImportedStoryRunner {

    private ImportedStoryRunner() {
    }

    /** Liest das Projekt, verlangt fehlerfreies Linting und liefert je Pfad das Protokoll. */
    static List<String> playAll(Path project) {
        VJavaLinter.LintReport report = VJavaLinter.lint(project);
        assertTrue(!report.hasErrors(), report.toString());
        VJavaAst.ProjectAst ast = ProjectScanner.scan(project);
        List<String> transcripts = new ArrayList<>();
        Deque<List<Integer>> open = new ArrayDeque<>(List.of(List.of()));
        while (!open.isEmpty()) {
            List<Integer> choices = open.pop();
            ScriptRuntime runtime = new ScriptRuntime(ast);
            runtime.start();
            StringBuilder log = new StringBuilder();
            int taken = 0;
            int steps = 0;
            while (runtime.getStatus() != ScriptRuntime.Status.ENDED) {
                assertTrue(++steps < 500, "Endlosschleife: " + log);
                if (runtime.getStatus() == ScriptRuntime.Status.WAITING_MENU) {
                    List<ScriptRuntime.ChoiceOption> visible = runtime.getActiveMenu().options().stream()
                            .filter(ScriptRuntime.ChoiceOption::visible).toList();
                    if (taken == choices.size()) {
                        for (int i = visible.size() - 1; i >= 0; i--) {
                            List<Integer> next = new ArrayList<>(choices);
                            next.add(i);
                            open.push(next);
                        }
                        log = null;
                        break;
                    }
                    ScriptRuntime.ChoiceOption chosen = visible.get(choices.get(taken++));
                    log.append("> ").append(chosen.text()).append('\n');
                    runtime.choose(chosen.index());
                } else {
                    if (runtime.getStatus() == ScriptRuntime.Status.WAITING_DIALOGUE) {
                        log.append(runtime.getActiveDialogue().speakerName()).append(": ")
                                .append(runtime.getActiveDialogue().interpolatedText()).append('\n');
                    } else {
                        assertEquals(ScriptRuntime.Status.PAUSING, runtime.getStatus());
                    }
                    runtime.advance();
                }
            }
            if (log != null) {
                transcripts.add(log.toString());
            }
        }
        return transcripts;
    }
}
