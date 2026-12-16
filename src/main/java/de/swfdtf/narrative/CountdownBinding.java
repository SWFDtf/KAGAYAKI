package de.swfdtf.narrative;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Entkoppeltes State-Binding zwischen {@link TimedChoiceScheduler} und UI-Renderer ({@code #4242}).
 *
 * <p>Der Renderer registriert einen {@link Renderer}; nach jedem Scheduler-Tick ruft der Host {@link #publish()} auf.
 * Phasen: {@code CALM} über {@link #WARNING_RATIO}, {@code WARNING} über {@link #CRITICAL_RATIO}, darunter
 * {@code CRITICAL}; {@code EXPIRED} genau dann, wenn der Scheduler per Timeout aufgelöst hat.</p>
 */
public final class CountdownBinding {

    /** Ab diesem Restanteil gilt {@code WARNING}. */
    public static final double WARNING_RATIO = 0.5;
    /** Ab diesem Restanteil gilt {@code CRITICAL} (wie die Warnfarbe in {@code ChoiceMenuScreen}). */
    public static final double CRITICAL_RATIO = 0.25;

    /** Empfängerseite des Protokolls. */
    public interface Renderer {
        /**
         * Neuer Countdown-Zustand.
         *
         * @param state Zustand
         */
        void render(CountdownState state);

        /** Countdown ohne Ablauf beendet (Spielerauswahl oder Abbruch). */
        void dismiss();
    }

    private final TimedChoiceScheduler scheduler;
    private final List<Renderer> renderers = new ArrayList<>();
    private String choiceId;
    private String defaultChoiceId;
    private CountdownState last;

    /**
     * Erzeugt das Binding.
     *
     * @param scheduler Timer-Scheduler
     */
    public CountdownBinding(TimedChoiceScheduler scheduler) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    /**
     * Registriert einen Renderer.
     *
     * @param renderer Renderer
     */
    public void bind(Renderer renderer) {
        renderers.add(Objects.requireNonNull(renderer, "renderer"));
    }

    /**
     * Öffnet die Auswahl im Scheduler und veröffentlicht den Anfangszustand.
     *
     * @param choice    zeitbegrenzte Auswahl
     * @param defaultId Standardauswahl bei Ablauf
     */
    public void open(TimedChoice choice, String defaultId) {
        Objects.requireNonNull(defaultId, "defaultId");
        scheduler.open(choice);
        choiceId = choice.choiceId();
        defaultChoiceId = defaultId;
        last = null;
        publish();
    }

    /**
     * Veröffentlicht den aktuellen Zustand, falls er sich geändert hat.
     *
     * @return aktueller Zustand; leer ohne laufenden oder abgelaufenen Countdown
     */
    public Optional<CountdownState> publish() {
        if (choiceId == null) {
            return Optional.ofNullable(last);
        }
        boolean running = scheduler.active().map(c -> c.choiceId().equals(choiceId)).orElse(false);
        CountdownState state;
        if (running) {
            double ratio = scheduler.remainingRatio();
            state = new CountdownState(ratio, phase(ratio), defaultChoiceId);
        } else {
            boolean expired = scheduler.lastResolution()
                    .map(r -> r.choiceId().equals(choiceId) && r.cause() == TimedChoiceScheduler.Cause.TIMEOUT)
                    .orElse(false);
            choiceId = null;
            if (!expired) {
                last = null;
                renderers.forEach(Renderer::dismiss);
                return Optional.empty();
            }
            state = new CountdownState(0.0, CountdownState.UrgencyPhase.EXPIRED, defaultChoiceId);
        }
        if (!state.equals(last)) {
            last = state;
            renderers.forEach(r -> r.render(state));
        }
        return Optional.of(state);
    }

    private static CountdownState.UrgencyPhase phase(double ratio) {
        if (ratio > WARNING_RATIO) {
            return CountdownState.UrgencyPhase.CALM;
        }
        return ratio > CRITICAL_RATIO
                ? CountdownState.UrgencyPhase.WARNING
                : CountdownState.UrgencyPhase.CRITICAL;
    }
}
