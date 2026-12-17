package de.swfdtf.liveops;

import java.util.function.LongSupplier;

/**
 * Misst Sitzungsdauer und Pausen über einen monotonen Takt, ohne Uhrzeit oder Ortszeit ({@code #5838}).
 *
 * <p>Die Sitzungsdauer ({@code sessionMillis}) zählt nur die aktive Spielzeit; Pausen werden getrennt als
 * {@link TelemetryEvents.SessionPause} gemeldet.
 */
public final class SessionTimer {

    private static final long NANOS_PER_MILLI = 1_000_000L;

    private final LongSupplier nanoClock;
    private long startedAt;
    private long pausedAt;
    private long pausedNanos;
    private boolean running;
    private boolean paused;

    /**
     * Erstellt einen Timer über einem monotonen Nanosekunden-Takt.
     *
     * @param nanoClock Takt in Nanosekunden, z. B. {@code System::nanoTime}
     */
    public SessionTimer(LongSupplier nanoClock) {
        this.nanoClock = nanoClock;
    }

    /**
     * Startet die Sitzung.
     *
     * @throws IllegalStateException wenn die Sitzung bereits läuft
     */
    public void start() {
        if (running) {
            throw new IllegalStateException("Sitzung läuft bereits");
        }
        startedAt = nanoClock.getAsLong();
        pausedNanos = 0L;
        running = true;
        paused = false;
    }

    /**
     * Beginnt eine Pause.
     *
     * @throws IllegalStateException wenn keine Sitzung läuft oder bereits pausiert ist
     */
    public void pause() {
        if (!running || paused) {
            throw new IllegalStateException("Pause nur während einer laufenden Sitzung");
        }
        pausedAt = nanoClock.getAsLong();
        paused = true;
    }

    /**
     * Beendet die Pause und liefert deren Dauer.
     *
     * @return Pausenereignis
     * @throws IllegalStateException wenn keine Pause läuft
     */
    public TelemetryEvents.SessionPause resume() {
        if (!paused) {
            throw new IllegalStateException("Keine laufende Pause");
        }
        long pause = nanoClock.getAsLong() - pausedAt;
        pausedNanos += pause;
        paused = false;
        return new TelemetryEvents.SessionPause(pause / NANOS_PER_MILLI);
    }

    /**
     * Beendet die Sitzung und liefert die aktive Dauer ohne Pausen.
     *
     * @return Sitzungsende
     * @throws IllegalStateException wenn keine Sitzung läuft
     */
    public TelemetryEvents.SessionEnd end() {
        if (!running) {
            throw new IllegalStateException("Keine laufende Sitzung");
        }
        long now = nanoClock.getAsLong();
        long active = now - startedAt - pausedNanos - (paused ? now - pausedAt : 0L);
        running = false;
        paused = false;
        return new TelemetryEvents.SessionEnd(active / NANOS_PER_MILLI);
    }
}
