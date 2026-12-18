package de.swfdtf.demo.act2;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.tools.AutomatedPlaythroughRunner.ChoiceStrategy;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

/**
 * Test-Hilfe: spielt das Akt-2-Projekt headless durch und liefert End-Zustand, besuchte Labels und Dialogzeilen.
 */
final class ActTwoPlayer {

    /** Obergrenze der Interaktionsschritte je Durchlauf. */
    static final int MAX_STEPS = 4000;

    private ActTwoPlayer() {
    }

    /**
     * Ergebnis eines Durchlaufs.
     *
     * @param variables Variablen am Ende
     * @param labels    besuchte Labels in Reihenfolge (ohne direkte Wiederholungen)
     * @param dialogues interpolierte Dialogzeilen in Reihenfolge
     * @param ended     {@code true}, wenn die Laufzeit {@code ENDED} erreicht hat
     */
    record Result(Map<String, Object> variables, List<String> labels, List<String> dialogues, boolean ended) {
    }

    /**
     * Spielt mit einer Standard-Auswahlstrategie vom Projekteinstieg bis zum Ende.
     *
     * @param project  Akt-2-Projektverzeichnis
     * @param strategy Strategie
     * @return Ergebnis
     */
    static Result play(Path project, ChoiceStrategy strategy) {
        int[] taken = {0};
        return play(project, null, Map.of(), null, (menu, options) -> switch (strategy) {
            case FIRST_CHOICE -> 0;
            case LAST_CHOICE -> options.size() - 1;
            case ROUND_ROBIN -> taken[0]++ % options.size();
        });
    }

    /**
     * Spielt mit einer festen Folge von Menü-Indizes (danach immer die erste Option).
     *
     * @param project   Akt-2-Projektverzeichnis
     * @param entry     Startlabel oder {@code null}
     * @param variables vorbelegte Variablen
     * @param stop      Abbruchlabel oder {@code null}
     * @param picks     Indizes (bezogen auf die sichtbaren, aktiven Optionen) in Menü-Reihenfolge
     * @return Ergebnis
     */
    static Result playPicks(Path project, String entry, Map<String, Object> variables, String stop,
                            List<Integer> picks) {
        int[] next = {0};
        return play(project, entry, variables, stop,
                (menu, options) -> next[0] < picks.size() ? picks.get(next[0]++) : 0);
    }

    /**
     * Spielt ab einem Label mit vorbelegten Variablen und frei wählbarer Auswahl.
     *
     * @param project   Akt-2-Projektverzeichnis
     * @param entry     Startlabel oder {@code null} für den Projekteinstieg
     * @param variables vorbelegte Variablen
     * @param stop      optionales Abbruchlabel: der Lauf endet, sobald es erreicht wird (sonst bis ENDED)
     * @param chooser   liefert den 0-basierten Index der gewählten, sichtbaren und aktiven Option
     * @return Ergebnis
     */
    static Result play(Path project, String entry, Map<String, Object> variables, String stop,
                       BiFunction<ScriptRuntime.MenuPrompt, List<ScriptRuntime.ChoiceOption>, Integer> chooser) {
        EngineAPI engine = new EngineAPI(EngineConfig.builder().projectDir(project).headless(true).build());
        engine.getLogger().setConsoleOutputEnabled(false);
        ScriptRuntime runtime = new ScriptRuntime(ProjectScanner.scan(project), engine);
        runtime.getStateStore().restoreMap(variables);
        if (entry == null) {
            runtime.start();
        } else {
            runtime.start(entry);
        }
        List<String> labels = new ArrayList<>();
        List<String> dialogues = new ArrayList<>();
        for (int step = 0; step < MAX_STEPS && runtime.getStatus() != ScriptRuntime.Status.ENDED; step++) {
            String label = runtime.getCurrentLabel();
            if (label != null && (labels.isEmpty() || !labels.get(labels.size() - 1).equals(label))) {
                labels.add(label);
            }
            if (stop != null && stop.equals(label)) {
                break;
            }
            switch (runtime.getStatus()) {
                case WAITING_MENU -> {
                    ScriptRuntime.MenuPrompt menu = runtime.getActiveMenu();
                    List<ScriptRuntime.ChoiceOption> options = menu.options().stream()
                            .filter(o -> o.visible() && o.enabled()).toList();
                    runtime.choose(options.get(chooser.apply(menu, options)).index());
                }
                case WAITING_DIALOGUE -> {
                    dialogues.add(runtime.getActiveDialogue().interpolatedText());
                    runtime.advance();
                }
                default -> runtime.advance();
            }
        }
        return new Result(runtime.getStateStore().snapshotMap(), labels, dialogues,
                runtime.getStatus() == ScriptRuntime.Status.ENDED);
    }
}
