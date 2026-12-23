package de.swfdtf.core;

import java.util.Objects;

/**
 * Führt {@link GpuLifecycleMachine} an der {@link GpuRecipeRegistry} aus: GPU-Arbeit läuft nur, wenn der geprüfte
 * Übergang sie freigibt ({@code #5607}). Nicht thread-sicher; alle Aufrufe auf dem Render-Thread.
 */
public final class GpuLifecycleController {

    private final GpuRecipeRegistry recipes;
    private GpuLifecycleMachine.State state = GpuLifecycleMachine.State.INITIAL;
    private GpuRecipeRegistry.Report lastRestore;

    /**
     * Erzeugt den Controller; die Ressourcen müssen im aktuellen Kontext bereits existieren.
     *
     * @param recipes Wiederherstellungsrezepte
     */
    public GpuLifecycleController(GpuRecipeRegistry recipes) {
        this.recipes = Objects.requireNonNull(recipes, "recipes");
    }

    /**
     * Meldet ein Plattform- oder Frame-Ereignis; fällige Wiederherstellung läuft dabei sofort.
     *
     * @param event Ereignis ({@link GpuLifecycleMachine.Event#DRAW} über {@link #draw(Runnable)})
     */
    public void signal(GpuLifecycleMachine.Event event) {
        apply(event, null);
    }

    /**
     * Führt GPU-Zeichenarbeit aus, sofern ein Frame mit gültigem Kontext läuft.
     *
     * @param work GPU-Arbeit
     * @return {@code true}, wenn gezeichnet wurde
     */
    public boolean draw(Runnable work) {
        return apply(GpuLifecycleMachine.Event.DRAW, Objects.requireNonNull(work, "work"));
    }

    /**
     * Aktueller Zustand.
     *
     * @return Zustand
     */
    public GpuLifecycleMachine.State state() {
        return state;
    }

    /**
     * Bericht der letzten Wiederherstellung.
     *
     * @return Bericht oder {@code null}
     */
    public GpuRecipeRegistry.Report lastRestore() {
        return lastRestore;
    }

    private boolean apply(GpuLifecycleMachine.Event event, Runnable work) {
        GpuLifecycleMachine.Transition t = GpuLifecycleMachine.next(state, event);
        state = t.next();
        boolean drawn = false;
        for (GpuLifecycleMachine.Action action : t.actions()) {
            if (action == GpuLifecycleMachine.Action.RESTORE) {
                lastRestore = recipes.restoreAfterContextLoss();
            } else if (work != null) {
                work.run();
                drawn = true;
            }
        }
        return drawn;
    }
}
