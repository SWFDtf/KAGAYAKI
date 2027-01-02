package de.swfdtf.core;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.OptionalInt;

/**
 * Zählt prellende Tasten und schlägt eine Entprellzeit vor ({@code #2533}). Nicht thread-sicher.
 */
public final class BounceTelemetry {

    private static final long BOUNCE_MS = 25L;
    private static final long WINDOW_MS = 10_000L;
    private static final int LIMIT = 5;

    private record Bounce(long timeMs, long intervalMs) {
    }

    private final Map<Integer, Long> lastPress = new HashMap<>();
    private final Deque<Bounce> bounces = new ArrayDeque<>();

    /** Erstellt die Zählung. */
    public BounceTelemetry() {
    }

    /**
     * Meldet einen Tastendruck.
     *
     * @param key    Taste
     * @param timeMs monotone Zeit
     * @return beim fünften Preller in 10 s der Vorschlag für {@code minClickIntervalMs}
     */
    public OptionalInt press(int key, long timeMs) {
        Long previous = lastPress.put(key, timeMs);
        if (previous == null || timeMs - previous >= BOUNCE_MS) {
            return OptionalInt.empty();
        }
        bounces.add(new Bounce(timeMs, timeMs - previous));
        while (timeMs - bounces.getFirst().timeMs() > WINDOW_MS) {
            bounces.removeFirst();
        }
        if (bounces.size() < LIMIT) {
            return OptionalInt.empty();
        }
        long longest = bounces.stream().mapToLong(Bounce::intervalMs).max().orElse(0);
        bounces.clear();
        return OptionalInt.of((int) ((longest + 4) / 5 * 5) + 10);
    }
}
