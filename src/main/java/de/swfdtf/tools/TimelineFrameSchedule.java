package de.swfdtf.tools;

import java.util.Locale;
import java.util.Objects;

/**
 * Deterministischer Bildplan für den Timeline-Batch-Export ({@code #1358}): ein Intervall wird bei fester
 * Bildrate in Frame-Zeitpunkte zerlegt, unabhängig von der Renderlaufzeit. Das Rendern selbst (offscreen, ohne
 * UI-Chrome) liegt außerhalb dieser Klasse.
 */
public final class TimelineFrameSchedule {

    private static final long MICROS_PER_SECOND = 1_000_000L;

    private TimelineFrameSchedule() {
    }

    /**
     * Anzahl der Frames im Intervall {@code [startMicros, endMicros)}.
     *
     * @param startMicros Intervallbeginn in Mikrosekunden
     * @param endMicros   Intervallende in Mikrosekunden, exklusiv
     * @param fps         feste Bildrate
     * @return Zahl der Frames
     */
    public static long frameCount(long startMicros, long endMicros, int fps) {
        requireFps(fps);
        if (endMicros < startMicros) {
            throw new IllegalArgumentException("Intervallende vor Intervallbeginn");
        }
        return (endMicros - startMicros) * fps / MICROS_PER_SECOND;
    }

    /**
     * Zeitpunkt des Frames mit dem Index innerhalb des Intervalls.
     *
     * @param startMicros Intervallbeginn in Mikrosekunden
     * @param index       Frame-Index ab 0
     * @param fps         feste Bildrate
     * @return Zeitpunkt in Mikrosekunden
     */
    public static long frameTimeMicros(long startMicros, long index, int fps) {
        requireFps(fps);
        return startMicros + index * MICROS_PER_SECOND / fps;
    }

    /**
     * Dateiname eines Frames, fünfstellig nullgefüllt.
     *
     * @param prefix Präfix, z. B. {@code cutscene}
     * @param index  Frame-Index ab 0
     * @param ext    Dateiendung ohne Punkt, z. B. {@code png}
     * @return Dateiname
     */
    public static String frameFileName(String prefix, long index, String ext) {
        return String.format(Locale.ROOT, "%s_%05d.%s", Objects.requireNonNull(prefix, "prefix"), index,
                Objects.requireNonNull(ext, "ext"));
    }

    private static void requireFps(int fps) {
        if (fps <= 0) {
            throw new IllegalArgumentException("fps muss positiv sein");
        }
    }
}
