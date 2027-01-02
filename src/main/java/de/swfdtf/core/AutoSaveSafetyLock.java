package de.swfdtf.core;

import java.util.Objects;

/**
 * Verschiebt automatische Speicherungen, solange ein QTE- oder Combo-Fenster läuft, höchstens 2 s
 * ({@code #2506}). Nicht thread-sicher.
 */
public final class AutoSaveSafetyLock {

    /** Längste Verzögerung. */
    public static final long MAX_DELAY_MS = 2000L;

    private boolean critical;
    private Runnable pending;
    private long requestedAtMs;

    /** Erstellt die Sperre. */
    public AutoSaveSafetyLock() {
    }

    /**
     * Öffnet oder schließt das kritische Fenster; beim Schließen läuft eine wartende Speicherung sofort.
     *
     * @param inWindow {@code true} während des Fensters
     */
    public void setCriticalInputWindow(boolean inWindow) {
        critical = inWindow;
        if (!critical) {
            flush();
        }
    }

    /**
     * Gibt an, ob ein kritisches Fenster läuft.
     *
     * @return {@code true} im Fenster
     */
    public boolean inCriticalInputWindow() {
        return critical;
    }

    /**
     * Fordert eine Speicherung an; mehrere Anforderungen im Fenster werden zur letzten zusammengefasst.
     *
     * @param save   Speicheraktion
     * @param timeMs monotone Zeit in Millisekunden
     */
    public void request(Runnable save, long timeMs) {
        Objects.requireNonNull(save, "save");
        if (!critical) {
            save.run();
            return;
        }
        if (pending == null) {
            requestedAtMs = timeMs;
        }
        pending = save;
    }

    /**
     * Führt eine zu lange wartende Speicherung aus.
     *
     * @param timeMs monotone Zeit in Millisekunden
     */
    public void update(long timeMs) {
        if (pending != null && timeMs - requestedAtMs >= MAX_DELAY_MS) {
            flush();
        }
    }

    private void flush() {
        Runnable save = pending;
        pending = null;
        if (save != null) {
            save.run();
        }
    }
}
