package de.swfdtf.narrative;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Deterministischer Timed-Choice- und Interrupt-Scheduler ({@code #4226}).
 *
 * <p>Die Zeit läuft in festen Ticks ({@code ticksPerSecond}). Jeder Tick trägt den aktuellen Zeitfaktor in Promille
 * ({@code 1000} = Echtzeit, {@code 500} = Slow-Mo halbe Geschwindigkeit, {@code 0} bzw. {@link #pause()} = Stillstand)
 * zur Timer-Summe bei. Der Timer einer {@link TimedChoice} läuft ab, sobald
 * {@code Σ promille ≥ timeoutMillis · ticksPerSecond} — reine Ganzzahlarithmetik, daher feuert die Fallback-Kante
 * reproduzierbar in exakt demselben Tick. Zeitfaktor-, Pause- und Interrupt-Ereignisse lassen sich für einen Tick
 * vorplanen; sie wirken am Anfang des Ticks, vor der Timer-Fortschreibung.</p>
 *
 * <p>Interrupts ({@code @onInterrupt}): Für einfallende NPC-Repliken ({@link Interjection}) werden alle
 * registrierten {@link InterruptHook}s in Registrierungsreihenfolge befragt; die stärkste Entscheidung gilt
 * ({@link InterruptDecision#CANCEL_CHOICE} vor {@link InterruptDecision#SUSPEND_TIMER} vor
 * {@link InterruptDecision#IGNORE}). {@code SUSPEND_TIMER} hält den Timer für die Dauer der Replik an.</p>
 */
public final class TimedChoiceScheduler {

    /** Zeitfaktor für Echtzeit in Promille. */
    public static final int REAL_TIME_PERMILLE = 1000;

    /**
     * Einfallende NPC-Replik.
     *
     * @param speaker       Sprecher
     * @param line          Text
     * @param durationTicks Dauer der Replik in Ticks ({@code ≥ 0})
     */
    public record Interjection(String speaker, String line, int durationTicks) {
        /** Prüft die Komponenten. */
        public Interjection {
            Objects.requireNonNull(speaker, "speaker");
            Objects.requireNonNull(line, "line");
            if (durationTicks < 0) {
                throw new IllegalArgumentException("durationTicks < 0");
            }
        }
    }

    /** Entscheidung eines Interrupt-Hooks. */
    public enum InterruptDecision {
        /** Timer läuft unverändert weiter. */
        IGNORE,
        /** Timer ruht für die Dauer der Replik. */
        SUSPEND_TIMER,
        /** Auswahl wird abgebrochen ({@link Cause#INTERRUPTED}). */
        CANCEL_CHOICE
    }

    /** Rückruf für {@code @onInterrupt}. */
    @FunctionalInterface
    public interface InterruptHook {
        /**
         * Reagiert auf eine einfallende Replik.
         *
         * @param tick         aktueller Tick
         * @param interjection Replik
         * @param active       aktive Auswahl oder {@code null}
         * @return Entscheidung
         */
        InterruptDecision onInterrupt(long tick, Interjection interjection, TimedChoice active);
    }

    /** Grund einer Auflösung. */
    public enum Cause {
        /** Spielerauswahl. */
        PLAYER,
        /** Timer abgelaufen, Fallback-Kante gewählt. */
        TIMEOUT,
        /** Durch Interrupt abgebrochen. */
        INTERRUPTED
    }

    /**
     * Auflösung einer Auswahl.
     *
     * @param choiceId Kennung der Auswahl
     * @param cause    Grund
     * @param edge     gewählte Kante ({@code null} bei Abbruch)
     * @param tick     Tick der Auflösung
     */
    public record Resolution(String choiceId, Cause cause, ChoiceEdge edge, long tick) {
    }

    private sealed interface Event permits ScaleEvent, PauseEvent, InterruptEvent {
    }

    private record ScaleEvent(int permille) implements Event {
    }

    private record PauseEvent(boolean paused) implements Event {
    }

    private record InterruptEvent(Interjection interjection) implements Event {
    }

    private final int ticksPerSecond;
    private final TreeMap<Long, List<Event>> scheduled = new TreeMap<>();
    private final List<InterruptHook> hooks = new ArrayList<>();
    private final List<Resolution> resolutions = new ArrayList<>();
    private long tick;
    private int permille = REAL_TIME_PERMILLE;
    private boolean paused;
    private int suspendedTicks;
    private TimedChoice active;
    private long elapsed;
    private long threshold;

    /**
     * Erzeugt einen Scheduler.
     *
     * @param ticksPerSecond feste Tickrate ({@code > 0})
     */
    public TimedChoiceScheduler(int ticksPerSecond) {
        if (ticksPerSecond <= 0) {
            throw new IllegalArgumentException("ticksPerSecond muss > 0 sein");
        }
        this.ticksPerSecond = ticksPerSecond;
    }

    /**
     * Registriert einen {@code @onInterrupt}-Hook.
     *
     * @param hook Hook
     */
    public void onInterrupt(InterruptHook hook) {
        hooks.add(Objects.requireNonNull(hook, "hook"));
    }

    /**
     * Öffnet eine zeitbegrenzte Auswahl; der Timer beginnt mit dem nächsten Tick.
     *
     * @param choice Auswahl
     * @throws IllegalStateException wenn bereits eine Auswahl aktiv ist
     */
    public void open(TimedChoice choice) {
        Objects.requireNonNull(choice, "choice");
        if (active != null) {
            throw new IllegalStateException("Auswahl bereits aktiv: " + active.choiceId());
        }
        active = choice;
        elapsed = 0;
        threshold = Math.multiplyExact(choice.timeoutMillis(), (long) ticksPerSecond);
    }

    /**
     * Löst die aktive Auswahl durch den Spieler auf.
     *
     * @param edge gewählte Kante
     * @return Auflösung
     * @throws IllegalStateException ohne aktive Auswahl
     */
    public Resolution select(ChoiceEdge edge) {
        if (active == null) {
            throw new IllegalStateException("keine aktive Auswahl");
        }
        return resolve(Cause.PLAYER, Objects.requireNonNull(edge, "edge"));
    }

    /** Pausiert den Timer ab dem nächsten Tick. */
    public void pause() {
        paused = true;
    }

    /** Setzt den Timer ab dem nächsten Tick fort. */
    public void resume() {
        paused = false;
    }

    /**
     * Setzt den Zeitfaktor ab dem nächsten Tick.
     *
     * @param newPermille Zeitfaktor in Promille ({@code ≥ 0})
     */
    public void setTimeScalePermille(int newPermille) {
        if (newPermille < 0) {
            throw new IllegalArgumentException("Zeitfaktor < 0");
        }
        permille = newPermille;
    }

    /**
     * Plant eine Zeitfaktor-Änderung, die am Anfang von {@code atTick} wirkt.
     *
     * @param atTick      Ziel-Tick ({@code > currentTick})
     * @param newPermille Zeitfaktor in Promille
     */
    public void scheduleTimeScale(long atTick, int newPermille) {
        if (newPermille < 0) {
            throw new IllegalArgumentException("Zeitfaktor < 0");
        }
        schedule(atTick, new ScaleEvent(newPermille));
    }

    /**
     * Plant Pause/Fortsetzen am Anfang von {@code atTick}.
     *
     * @param atTick    Ziel-Tick ({@code > currentTick})
     * @param pauseFlag {@code true} = pausieren
     */
    public void schedulePause(long atTick, boolean pauseFlag) {
        schedule(atTick, new PauseEvent(pauseFlag));
    }

    /**
     * Plant eine einfallende NPC-Replik am Anfang von {@code atTick}.
     *
     * @param atTick       Ziel-Tick ({@code > currentTick})
     * @param interjection Replik
     */
    public void scheduleInterrupt(long atTick, Interjection interjection) {
        schedule(atTick, new InterruptEvent(Objects.requireNonNull(interjection, "interjection")));
    }

    /**
     * Führt einen Tick aus: geplante Ereignisse, dann Timer-Fortschreibung.
     *
     * @return Auflösung in diesem Tick oder leer
     */
    public Optional<Resolution> tick() {
        tick++;
        int before = resolutions.size();
        List<Event> events = scheduled.remove(tick);
        if (events != null) {
            for (Event e : events) {
                switch (e) {
                    case ScaleEvent s -> permille = s.permille();
                    case PauseEvent p -> paused = p.paused();
                    case InterruptEvent i -> interrupt(i.interjection());
                }
            }
        }
        if (active != null) {
            if (suspendedTicks > 0) {
                suspendedTicks--;
            } else if (!paused) {
                elapsed += permille;
                if (elapsed >= threshold) {
                    resolve(Cause.TIMEOUT, active.fallback());
                }
            }
        }
        return resolutions.size() > before ? Optional.of(resolutions.get(resolutions.size() - 1)) : Optional.empty();
    }

    /**
     * Sagt den Ablauf-Tick unter den aktuellen Einstellungen voraus (ohne künftige geplante Ereignisse).
     *
     * @return Ablauf-Tick oder {@code -1}, falls der Timer steht bzw. keine Auswahl aktiv ist
     */
    public long predictTimeoutTick() {
        if (active == null || paused || permille == 0) {
            return -1;
        }
        long remaining = threshold - elapsed;
        long ticks = (remaining + permille - 1) / permille;
        return tick + suspendedTicks + Math.max(ticks, 1);
    }

    /**
     * Liefert die verbleibende Antwortzeit in Millisekunden Spielzeit.
     *
     * @return verbleibende Zeit oder 0 ohne aktive Auswahl
     */
    public long remainingMillis() {
        if (active == null) {
            return 0;
        }
        return Math.max(0, (threshold - elapsed) / ticksPerSecond);
    }

    /**
     * Liefert den verbleibenden Anteil der Antwortzeit ({@code #4242}).
     *
     * @return Anteil in {@code [0, 1]}; 0 ohne aktive Auswahl
     */
    public double remainingRatio() {
        return active == null ? 0.0 : Math.max(0L, threshold - elapsed) / (double) threshold;
    }

    /**
     * Liefert die jüngste Auflösung.
     *
     * @return Auflösung oder leer
     */
    public Optional<Resolution> lastResolution() {
        return resolutions.isEmpty() ? Optional.empty() : Optional.of(resolutions.get(resolutions.size() - 1));
    }

    /**
     * Liefert den aktuellen Tick.
     *
     * @return Tick (0 vor dem ersten {@link #tick()})
     */
    public long currentTick() {
        return tick;
    }

    /**
     * Liefert die aktive Auswahl.
     *
     * @return aktive Auswahl oder leer
     */
    public Optional<TimedChoice> active() {
        return Optional.ofNullable(active);
    }

    /**
     * Liefert alle bisherigen Auflösungen.
     *
     * @return unveränderliche Liste
     */
    public List<Resolution> resolutions() {
        return List.copyOf(resolutions);
    }

    private void interrupt(Interjection interjection) {
        InterruptDecision decision = InterruptDecision.IGNORE;
        for (InterruptHook hook : hooks) {
            InterruptDecision d = Objects.requireNonNull(hook.onInterrupt(tick, interjection, active),
                    "InterruptHook lieferte null");
            if (d.ordinal() > decision.ordinal()) {
                decision = d;
            }
        }
        if (active == null) {
            return;
        }
        if (decision == InterruptDecision.CANCEL_CHOICE) {
            resolve(Cause.INTERRUPTED, null);
        } else if (decision == InterruptDecision.SUSPEND_TIMER) {
            suspendedTicks = Math.max(suspendedTicks, interjection.durationTicks());
        }
    }

    private Resolution resolve(Cause cause, ChoiceEdge edge) {
        Resolution r = new Resolution(active.choiceId(), cause, edge, tick);
        resolutions.add(r);
        active = null;
        elapsed = 0;
        suspendedTicks = 0;
        return r;
    }

    private void schedule(long atTick, Event event) {
        if (atTick <= tick) {
            throw new IllegalArgumentException("Tick " + atTick + " liegt nicht in der Zukunft");
        }
        scheduled.computeIfAbsent(atTick, t -> new ArrayList<>()).add(event);
    }

    /**
     * Liefert die Anzahl noch geplanter Ereignisse.
     *
     * @return Anzahl
     */
    public int pendingEvents() {
        int n = 0;
        for (Map.Entry<Long, List<Event>> e : scheduled.entrySet()) {
            n += e.getValue().size();
        }
        return n;
    }
}
