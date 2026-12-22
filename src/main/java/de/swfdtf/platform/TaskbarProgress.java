package de.swfdtf.platform;

import java.util.Objects;

/**
 * Fortschrittsanzeige in der Taskleiste bzw. am Dock für lange Exporte und Builds ({@code #5457}).
 *
 * <p>Der Fortschritt ist monoton: Werte werden auf 0 bis 1 geklammert, Rückschritte und {@code NaN} ignoriert.
 * {@link #finish()} und {@link #fail()} entfernen die Anzeige. Die nativen Anbindungen (Windows
 * {@code ITaskbarList3}, macOS {@code NSDockTile}) implementiert {@link ProgressSink}. Unter Wine/Proton wird die
 * Senke nicht aufgerufen ({@code #5554}). Nicht thread-sicher.</p>
 */
public final class TaskbarProgress {

    /** Native Anzeige (Taskleiste oder Dock). */
    public interface ProgressSink {

        /**
         * Zeigt den Fortschritt an.
         *
         * @param fraction Anteil zwischen 0 und 1
         */
        void show(double fraction);

        /** Entfernt die Anzeige. */
        void clear();
    }

    private final ProgressSink sink;
    private boolean active;
    private double last;

    /**
     * Erzeugt die Anzeige für eine native Senke.
     *
     * @param sink native Anzeige
     */
    public TaskbarProgress(ProgressSink sink) {
        this(sink, WineRuntime.isCurrentProcess());
    }

    /**
     * Erzeugt die Anzeige mit vorgegebener Wine-Erkennung.
     *
     * @param sink native Anzeige
     * @param wine {@code true} unter Wine oder Proton; dann bleibt die Senke unberührt
     */
    public TaskbarProgress(ProgressSink sink, boolean wine) {
        Objects.requireNonNull(sink, "sink");
        this.sink = wine ? new ProgressSink() {
            @Override
            public void show(double fraction) {
                // ITaskbarList3 ist unter Wine nicht verlässlich.
            }

            @Override
            public void clear() {
                // siehe show
            }
        } : sink;
    }

    /** Beginnt eine Anzeige bei 0 %; eine laufende Anzeige wird neu gestartet. */
    public void begin() {
        active = true;
        last = 0.0;
        sink.show(0.0);
    }

    /**
     * Meldet den Fortschritt. Ohne vorheriges {@link #begin()} wird nichts angezeigt.
     *
     * @param fraction Anteil; Werte über 1 gelten als 1, Werte unter 0 als 0, {@code NaN} wird ignoriert
     */
    public void update(double fraction) {
        if (!active || Double.isNaN(fraction)) {
            return;
        }
        double clamped = Math.min(1.0, Math.max(0.0, fraction));
        if (clamped <= last) {
            return;
        }
        last = clamped;
        sink.show(clamped);
    }

    /** Beendet die Anzeige nach erfolgreichem Vorgang. */
    public void finish() {
        clear();
    }

    /** Beendet die Anzeige nach einem Fehler. */
    public void fail() {
        clear();
    }

    /**
     * Zuletzt angezeigter Anteil seit dem letzten {@link #begin()}.
     *
     * @return Anteil zwischen 0 und 1
     */
    public double lastFraction() {
        return last;
    }

    private void clear() {
        if (active) {
            active = false;
            last = 0.0;
            sink.clear();
        }
    }
}
