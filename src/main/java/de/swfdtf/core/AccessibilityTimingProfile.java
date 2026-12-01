package de.swfdtf.core;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Barrierefreiheits-Erweiterungsprofil für Eingabe-Zeitfenster ({@code #2451}): ein globaler Faktor skaliert
 * Action-Buffer (Basis 120 ms, begrenzt auf {@code 120..500 ms}), Coyote-Time (Basis 80 ms, begrenzt auf
 * {@code 80..350 ms}) und QTE-Fenster, ohne dass Spielskripte ihre Werte ändern müssen.
 *
 * <p>Skripte und Spiellogik fragen ihre Fenster immer über das Profil ab (z. B. {@link JumpAssistTimer} oder
 * {@link #scaleQteWindowNanos(long)} mit dem im Skript notierten Basiswert); mit {@link #STANDARD}
 * (Faktor {@code 1.0}) ergeben sich exakt die Basiswerte. Alle Rechnungen erfolgen ganzzahlig in Nanosekunden und
 * sind damit deterministisch.</p>
 *
 * @param factor Erweiterungsfaktor {@code 1.0..5.0}
 */
public record AccessibilityTimingProfile(double factor) {

    /** Basis-Action-Buffer (120 ms). */
    public static final long BASE_ACTION_BUFFER_NANOS = 120_000_000L;

    /** Obergrenze Action-Buffer (500 ms). */
    public static final long MAX_ACTION_BUFFER_NANOS = 500_000_000L;

    /** Basis-Coyote-Time (80 ms). */
    public static final long BASE_COYOTE_NANOS = 80_000_000L;

    /** Obergrenze Coyote-Time (350 ms). */
    public static final long MAX_COYOTE_NANOS = 350_000_000L;

    /** Kleinster Faktor. */
    public static final double MIN_FACTOR = 1.0;

    /** Größter Faktor. */
    public static final double MAX_FACTOR = 5.0;

    /** Standardprofil ohne Erweiterung. */
    public static final AccessibilityTimingProfile STANDARD = new AccessibilityTimingProfile(1.0);

    private static final AtomicReference<AccessibilityTimingProfile> GLOBAL = new AtomicReference<>(STANDARD);

    /**
     * Validiert den Faktor.
     *
     * @param factor Erweiterungsfaktor
     * @throws IllegalArgumentException außerhalb von {@code 1.0..5.0}
     */
    public AccessibilityTimingProfile {
        if (!Double.isFinite(factor) || factor < MIN_FACTOR || factor > MAX_FACTOR) {
            throw new IllegalArgumentException("factor muss in [1.0, 5.0] liegen: " + factor);
        }
    }

    /**
     * Aktives globales Profil (Standard: {@link #STANDARD}).
     *
     * @return globales Profil
     */
    public static AccessibilityTimingProfile global() {
        return GLOBAL.get();
    }

    /**
     * Setzt das globale Profil (z. B. aus den Barrierefreiheits-Einstellungen).
     *
     * @param profile neues Profil
     * @return vorheriges Profil
     */
    public static AccessibilityTimingProfile setGlobal(AccessibilityTimingProfile profile) {
        return GLOBAL.getAndSet(Objects.requireNonNull(profile, "profile"));
    }

    /**
     * Skaliertes Action-Buffer-Fenster.
     *
     * @return Fenster in ns ({@code 120..500 ms})
     */
    public long actionBufferNanos() {
        return clamp(scale(BASE_ACTION_BUFFER_NANOS), BASE_ACTION_BUFFER_NANOS, MAX_ACTION_BUFFER_NANOS);
    }

    /**
     * Skalierte Coyote-Time.
     *
     * @return Fenster in ns ({@code 80..350 ms})
     */
    public long coyoteNanos() {
        return clamp(scale(BASE_COYOTE_NANOS), BASE_COYOTE_NANOS, MAX_COYOTE_NANOS);
    }

    /**
     * Skaliert ein im Skript festgelegtes QTE-Fenster.
     *
     * @param scriptWindowNanos Basisfenster aus dem Skript in ns (&ge; 0)
     * @return erweitertes Fenster in ns (nie kleiner als die Basis)
     * @throws IllegalArgumentException bei negativem Fenster
     */
    public long scaleQteWindowNanos(long scriptWindowNanos) {
        if (scriptWindowNanos < 0) {
            throw new IllegalArgumentException("scriptWindowNanos < 0: " + scriptWindowNanos);
        }
        return Math.max(scriptWindowNanos, scale(scriptWindowNanos));
    }

    private long scale(long nanos) {
        // Faktor auf 1/1000 gerundet, dann ganzzahlig: plattformunabhängig bitgleich.
        long milli = Math.round(factor * 1000.0);
        return nanos > Long.MAX_VALUE / milli ? Long.MAX_VALUE : nanos * milli / 1000L;
    }

    private static long clamp(long value, long min, long max) {
        return Math.max(min, Math.min(max, value));
    }
}
