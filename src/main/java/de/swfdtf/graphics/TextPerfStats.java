package de.swfdtf.graphics;

import java.util.ArrayDeque;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Messwerte der Text-Pipeline ({@code #2757}): Zeiten werden laufend addiert und je Frame mit {@link #endFrame()}
 * abgeholt. Die Zeiten sind CPU-Zeiten; die GPU-Arbeit nach dem Absenden zählt nicht mit.
 */
public final class TextPerfStats {

    /** Ab so vielen Atlas-Uploads je Sekunde gilt der Atlas als überlastet. */
    public static final int THRASHING_UPLOADS = 50;

    private static final AtomicLong SHAPING = new AtomicLong();
    private static final AtomicLong BREAKING = new AtomicLong();
    private static final AtomicLong RASTER = new AtomicLong();
    private static final AtomicLong UPLOAD = new AtomicLong();
    private static final AtomicLong LAYOUTS = new AtomicLong();
    private static final ArrayDeque<Long> UPLOAD_TIMES = new ArrayDeque<>();

    private TextPerfStats() {
    }

    /**
     * Ein Frame.
     *
     * @param shapingMicros  Glyphen und Positionen
     * @param breakingMicros Zeilenumbruch
     * @param uploadMicros   Atlas-Uploads
     * @param rasterMicros   Zeichnen der Glyphen
     * @param layouts        neu geformte Texte; 0 heißt, alles kam aus dem Cache ({@code #2720})
     */
    public record Frame(long shapingMicros, long breakingMicros, long uploadMicros, long rasterMicros,
            long layouts) {
    }

    static void shaping(long nanos) {
        LAYOUTS.incrementAndGet();
        SHAPING.addAndGet(nanos);
    }

    static void breaking(long nanos) {
        BREAKING.addAndGet(nanos);
    }

    static void raster(long nanos) {
        RASTER.addAndGet(nanos);
    }

    static void upload(long nanos) {
        UPLOAD.addAndGet(nanos);
        uploadAt(System.nanoTime());
    }

    static synchronized void uploadAt(long now) {
        UPLOAD_TIMES.addLast(now);
        trim(now);
    }

    /**
     * Uploads der letzten Sekunde.
     *
     * @param now {@link System#nanoTime()}
     * @return Anzahl
     */
    public static synchronized int uploadsPerSecond(long now) {
        trim(now);
        return UPLOAD_TIMES.size();
    }

    private static void trim(long now) {
        while (!UPLOAD_TIMES.isEmpty() && now - UPLOAD_TIMES.peekFirst() > 1_000_000_000L) {
            UPLOAD_TIMES.removeFirst();
        }
    }

    /**
     * Liefert die Werte seit dem letzten Aufruf und beginnt von vorn.
     *
     * @return Werte in Mikrosekunden
     */
    public static Frame endFrame() {
        return new Frame(SHAPING.getAndSet(0) / 1000, BREAKING.getAndSet(0) / 1000, UPLOAD.getAndSet(0) / 1000,
                RASTER.getAndSet(0) / 1000, LAYOUTS.getAndSet(0));
    }
}
