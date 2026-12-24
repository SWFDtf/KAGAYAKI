package de.swfdtf.tools;

import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.VJavaAst;

import java.util.ArrayList;
import java.util.List;

/** Treibt die echte {@link ScriptRuntime} von Entscheidung zu Entscheidung ({@code #5408}, {@code #5409}). */
final class StoryDriver {

    /** Obergrenze der Schritte zwischen zwei Entscheidungen (Schutz vor Dialog-Endlosschleifen). */
    private static final int MAX_STEPS = 10_000;

    private final ScriptRuntime runtime;
    private int steps;

    StoryDriver(VJavaAst.ProjectAst project, String entryLabel, long seed) {
        runtime = new ScriptRuntime(project);
        runtime.setRandomSeed(seed);
        runtime.start(entryLabel);
        settle();
    }

    ScriptRuntime runtime() {
        return runtime;
    }

    /** Anzahl gezeigter Dialogzeilen, Menüs und Eingaben. */
    int steps() {
        return steps;
    }

    /** Indizes der wählbaren Optionen des offenen Menüs. */
    List<Integer> selectable() {
        List<Integer> out = new ArrayList<>();
        if (runtime.getActiveMenu() == null) {
            return out;
        }
        for (ScriptRuntime.ChoiceOption option : runtime.getActiveMenu().options()) {
            if (option.visible() && option.enabled()) {
                out.add(option.index());
            }
        }
        return out;
    }

    void apply(StoryDecision decision) {
        steps++;
        switch (decision.kind()) {
            case CHOICE -> runtime.choose(decision.option());
            case INPUT -> runtime.submitInput(decision.text());
            case TIMEOUT -> runtime.update(runtime.getActiveMenu().remainingSeconds() + 1.0);
        }
        settle();
    }

    private void settle() {
        for (int i = 0; i < MAX_STEPS; i++) {
            switch (runtime.getStatus()) {
                case WAITING_DIALOGUE -> {
                    steps++;
                    runtime.advance();
                }
                case PAUSING -> {
                    runtime.update(60.0);
                    runtime.advance();
                }
                case READY -> runtime.advance();
                default -> {
                    return;
                }
            }
        }
        throw new IllegalStateException("Keine Entscheidung nach " + MAX_STEPS + " Schritten bei Label '"
                + runtime.getCurrentLabel() + "'");
    }
}
