package de.swfdtf.platform;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Misst den Frame-Abstands-Jitter über ein gleitendes Fenster von Anzeigezeitpunkten ({@code #5531}).
 *
 * <p>Der Jitter ist die größte Abweichung eines Frame-Abstands vom mittleren Abstand im Fenster, in
 * Millisekunden. Die Synchronisation über {@code CAMetalDisplayLink} gehört zur Metal-Anbindung und ist hier
 * nicht enthalten; diese Klasse liefert nur die Messgröße.</p>
 *
 * <p><b>Nicht belegt:</b> Die Abnahme verlangt einen Jitter unter 0,5 ms in einem Messlauf unter iOS und macOS.
 * Dieser Messlauf und die Metal-Bindung fehlen, es gibt dafür keine Java-Bibliothek ohne Objective-C-Brücke.</p>
 */
public final class FramePacingJitter {

    /** Nanosekunden pro Millisekunde. */
    private static final double NANOS_PER_MILLI = 1_000_000.0;

    private final int windowSize;
    private final Deque<Long> intervals = new ArrayDeque<>();
    private long lastShown = Long.MIN_VALUE;

    /**
     * Erzeugt die Messung.
     *
     * @param windowSize Zahl der Abstände im Fenster, mindestens 2
     * @throws IllegalArgumentException bei zu kleinem Fenster
     */
    public FramePacingJitter(int windowSize) {
        if (windowSize < 2) {
            throw new IllegalArgumentException("Fenster braucht mindestens 2 Abstände: " + windowSize);
        }
        this.windowSize = windowSize;
    }

    /**
     * Registriert den Anzeigezeitpunkt eines Frames.
     *
     * @param timestampNanos Anzeigezeitpunkt in Nanosekunden, monoton steigend
     */
    public void frameShown(long timestampNanos) {
        if (lastShown != Long.MIN_VALUE) {
            intervals.addLast(timestampNanos - lastShown);
            if (intervals.size() > windowSize) {
                intervals.removeFirst();
            }
        }
        lastShown = timestampNanos;
    }

    /**
     * Liefert den Jitter im Fenster.
     *
     * @return größte Abweichung vom mittleren Abstand in Millisekunden, 0 bei weniger als zwei Abständen
     */
    public double jitterMillis() {
        if (intervals.size() < 2) {
            return 0.0;
        }
        double mean = intervals.stream().mapToLong(Long::longValue).average().orElse(0.0);
        double worst = 0.0;
        for (long interval : intervals) {
            worst = Math.max(worst, Math.abs(interval - mean));
        }
        return worst / NANOS_PER_MILLI;
    }

    /**
     * Prüft, ob der Jitter unter der Grenze liegt.
     *
     * @param limitMillis Grenze in Millisekunden
     * @return {@code true}, wenn der Jitter kleiner als die Grenze ist
     */
    public boolean withinLimit(double limitMillis) {
        return jitterMillis() < limitMillis;
    }
}
