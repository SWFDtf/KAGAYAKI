package de.swfdtf.platform;

import java.time.Duration;
import java.util.Objects;

/**
 * Leerlauf-Überwachung des Kiosk- und Messemodus ({@code #5596}).
 *
 * <p>Meldet, sobald die konfigurierte Zeit ohne Eingabe verstrichen ist; der Aufrufer setzt daraufhin das Spiel auf
 * den Titelbildschirm zurück. Nach jedem Zurücksetzen beginnt die Frist neu. Die Uhr ist injizierbar, damit die
 * Logik ohne echte Wartezeit prüfbar ist. Nicht thread-sicher; Eingaben und {@link #poll()} kommen vom
 * Haupt-Thread.</p>
 */
public final class KioskMode {

    /** Standardfrist ohne Eingabe: zwei Minuten. */
    public static final Duration DEFAULT_IDLE_TIMEOUT = Duration.ofMinutes(2);

    private final MonotonicClock clock;
    private final long idleNanos;
    private final Runnable onIdleReset;
    private long lastInputNanos;

    /**
     * Erzeugt die Überwachung. Der Zähler startet mit dem Zeitpunkt der Erzeugung.
     *
     * @param clock       monotone Uhr
     * @param idleTimeout Frist ohne Eingabe; muss positiv sein
     * @param onIdleReset Aufruf bei Ablauf der Frist (z. B. Rückkehr zum Titel)
     */
    public KioskMode(MonotonicClock clock, Duration idleTimeout, Runnable onIdleReset) {
        this.clock = Objects.requireNonNull(clock, "clock");
        Objects.requireNonNull(idleTimeout, "idleTimeout");
        Objects.requireNonNull(onIdleReset, "onIdleReset");
        if (idleTimeout.isNegative() || idleTimeout.isZero()) {
            throw new IllegalArgumentException("idleTimeout muss positiv sein: " + idleTimeout);
        }
        this.idleNanos = idleTimeout.toNanos();
        this.onIdleReset = onIdleReset;
        this.lastInputNanos = clock.nanoTime();
    }

    /** Registriert eine Benutzereingabe und setzt die Frist zurück. */
    public void onInput() {
        lastInputNanos = clock.nanoTime();
    }

    /**
     * Prüft die Frist. Ist sie abgelaufen, wird {@code onIdleReset} genau einmal aufgerufen und die Frist beginnt neu.
     *
     * @return {@code true}, wenn das Zurücksetzen in diesem Aufruf ausgelöst wurde
     */
    public boolean poll() {
        if (clock.nanoTime() - lastInputNanos < idleNanos) {
            return false;
        }
        lastInputNanos = clock.nanoTime();
        onIdleReset.run();
        return true;
    }
}
