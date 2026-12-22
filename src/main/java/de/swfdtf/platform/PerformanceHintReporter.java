package de.swfdtf.platform;

import java.util.Objects;

/**
 * Meldet Ziel- und Ist-Arbeitszeit eines Frames an ein Performance-Hint-Ziel ({@code #5528}).
 *
 * <p>Die Ziel-Frametime folgt aus der Bildrate ({@code 1e9 / fps} ns). Jeder abgeschlossene Frame meldet seine
 * tatsächliche Arbeitszeit. Unter Android ist das Ziel die ADPF-{@code PerformanceHintManager}-Sitzung; hier
 * wird ausschließlich die {@link PerformanceHintSink}-Schnittstelle bedient.</p>
 *
 * <p><b>Nicht belegt:</b> Die Abnahme verlangt eine gemessene Verringerung der Frame-Zeit-Varianz um 20 % auf
 * unterstützten Android-Geräten. Ohne Gerät und Messlauf ist sie nicht erfüllt. Diese Klasse prüft nur, dass
 * die richtigen Werte an die Schnittstelle gehen.</p>
 */
public final class PerformanceHintReporter {

    /** Eine Sekunde in Nanosekunden. */
    private static final long NANOS_PER_SECOND = 1_000_000_000L;

    /** Ziel für die Performance-Hint-Anbindung. */
    public interface PerformanceHintSink {

        /**
         * Setzt die Ziel-Frametime.
         *
         * @param targetNanos Ziel in Nanosekunden
         */
        void updateTarget(long targetNanos);

        /**
         * Meldet die tatsächliche Arbeitszeit eines Frames.
         *
         * @param actualNanos Arbeitszeit in Nanosekunden
         */
        void reportActual(long actualNanos);
    }

    private final PerformanceHintSink sink;
    private long targetNanos;
    private long frames;

    /**
     * Erzeugt den Reporter und setzt das Ziel.
     *
     * @param sink      Ziel für die Meldungen
     * @param targetFps Bildrate, muss positiv sein
     */
    public PerformanceHintReporter(PerformanceHintSink sink, int targetFps) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.targetNanos = targetNanosFor(targetFps);
        sink.updateTarget(targetNanos);
    }

    /**
     * Berechnet die Ziel-Frametime einer Bildrate.
     *
     * @param fps Bildrate, muss positiv sein
     * @return Frametime in Nanosekunden
     * @throws IllegalArgumentException bei nicht positiver Bildrate
     */
    static long targetNanosFor(int fps) {
        if (fps <= 0) {
            throw new IllegalArgumentException("Bildrate muss positiv sein: " + fps);
        }
        return NANOS_PER_SECOND / fps;
    }

    /**
     * Ändert die Bildrate und meldet das neue Ziel.
     *
     * @param fps neue Bildrate, muss positiv sein
     */
    public void setTargetFps(int fps) {
        targetNanos = targetNanosFor(fps);
        sink.updateTarget(targetNanos);
    }

    /**
     * Meldet die Arbeitszeit eines abgeschlossenen Frames.
     *
     * @param workNanos tatsächliche Arbeitszeit, nicht negativ
     * @throws IllegalArgumentException bei negativer Arbeitszeit
     */
    public void frameFinished(long workNanos) {
        if (workNanos < 0) {
            throw new IllegalArgumentException("Arbeitszeit darf nicht negativ sein: " + workNanos);
        }
        sink.reportActual(workNanos);
        frames++;
    }

    /**
     * Liefert das aktuelle Ziel.
     *
     * @return Ziel-Frametime in Nanosekunden
     */
    public long targetNanos() {
        return targetNanos;
    }

    /**
     * Liefert die Zahl der gemeldeten Frames.
     *
     * @return Frames
     */
    public long frames() {
        return frames;
    }
}
