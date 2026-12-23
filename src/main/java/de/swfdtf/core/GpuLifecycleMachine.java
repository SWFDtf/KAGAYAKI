package de.swfdtf.core;

import java.util.List;

/**
 * Formale Spezifikation der GPU-Lebenszyklus-Übergänge Suspend, Resume und Kontextverlust als reine
 * Übergangsfunktion ({@code #5607}). Dieselbe Funktion prüft der {@link GpuLifecycleModelChecker} und führt der
 * {@link GpuLifecycleController} aus. Annahme: Plattformereignisse werden auf dem Render-Thread zugestellt, also
 * zwischen (nicht innerhalb) einzelner GPU-Befehlsfolgen.
 */
public final class GpuLifecycleMachine {

    /** Plattform- und Frame-Ereignisse. */
    public enum Event {
        /** App geht in den Hintergrund. */
        SUSPEND,
        /** App kommt in den Vordergrund. */
        RESUME,
        /** Der GL-Kontext ist verloren. */
        CONTEXT_LOST,
        /** Ein neuer GL-Kontext ist aktuell. */
        CONTEXT_RESTORED,
        /** Ein Frame beginnt. */
        FRAME_BEGIN,
        /** Im Frame wird gezeichnet. */
        DRAW,
        /** Der Frame endet. */
        FRAME_END
    }

    /** GPU-Aktionen, die ein Übergang auslöst. */
    public enum Action {
        /** Alte Handles verwerfen und alle Ressourcen neu erzeugen (braucht Kontext). */
        RESTORE,
        /** Mit den Ressourcen zeichnen (braucht Kontext und gültige Ressourcen). */
        DRAW
    }

    /**
     * Zustand der Maschine.
     *
     * @param suspended      App ist im Hintergrund
     * @param contextAlive   Kontext ist vorhanden
     * @param resourcesValid Ressourcen gehören zum aktuellen Kontext
     * @param inFrame        ein Frame läuft
     */
    public record State(boolean suspended, boolean contextAlive, boolean resourcesValid, boolean inFrame) {

        /** Startzustand: Vordergrund, Kontext und Ressourcen vorhanden, kein Frame. */
        public static final State INITIAL = new State(false, true, true, false);
    }

    /**
     * Ergebnis eines Übergangs.
     *
     * @param next    Folgezustand
     * @param actions auszuführende GPU-Aktionen
     */
    public record Transition(State next, List<Action> actions) {
    }

    private GpuLifecycleMachine() {
    }

    /**
     * Totale Übergangsfunktion: jedes Ereignis ist in jedem Zustand definiert.
     *
     * @param s     Zustand
     * @param event Ereignis
     * @return Übergang
     */
    public static Transition next(State s, Event event) {
        return switch (event) {
            case SUSPEND -> stay(new State(true, s.contextAlive(), s.resourcesValid(), false));
            case RESUME -> restoreIfDue(new State(false, s.contextAlive(), s.resourcesValid(), s.inFrame()));
            case CONTEXT_LOST -> stay(new State(s.suspended(), false, false, false));
            case CONTEXT_RESTORED -> restoreIfDue(
                    new State(s.suspended(), true, s.contextAlive() && s.resourcesValid(), s.inFrame()));
            case FRAME_BEGIN -> stay(!s.suspended() && s.contextAlive() && s.resourcesValid()
                    ? new State(false, true, true, true) : s);
            case DRAW -> new Transition(s, s.inFrame() ? List.of(Action.DRAW) : List.of());
            case FRAME_END -> stay(new State(s.suspended(), s.contextAlive(), s.resourcesValid(), false));
        };
    }

    private static Transition restoreIfDue(State s) {
        if (!s.suspended() && s.contextAlive() && !s.resourcesValid()) {
            return new Transition(new State(false, true, true, false), List.of(Action.RESTORE));
        }
        return stay(s);
    }

    private static Transition stay(State s) {
        return new Transition(s, List.of());
    }
}
