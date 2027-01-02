package de.swfdtf.state;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Removes device entries that a confirmed cloud checkpoint already covers ({@code #2319}).
 *
 * <p>Before comparing a compacted clock, merge the checkpoint clock into it.</p>
 */
public final class VectorClockCompactor {

    /** Size the clock is kept below. */
    public static final int MAX_BYTES = 2048;

    private static final Duration INACTIVE = Duration.ofDays(90);

    private VectorClockCompactor() {
    }

    /**
     * Compacts a clock. Covered entries are dropped when inactive for 90 days, and oldest first while the clock
     * is larger than {@link #MAX_BYTES}. Entries the checkpoint does not cover always stay.
     *
     * @param clock      clock of a save
     * @param checkpoint clock confirmed by the cloud
     * @param lastSeen   last activity per device
     * @param now        current time
     * @return compacted clock
     */
    public static VectorClock compact(VectorClock clock, VectorClock checkpoint, Map<String, Instant> lastSeen,
                                      Instant now) {
        Map<String, Long> kept = new LinkedHashMap<>(clock.counters());
        List<String> covered = kept.keySet().stream()
                .filter(device -> kept.get(device) <= checkpoint.get(device))
                .sorted(Comparator.comparing((String device) -> lastSeen.getOrDefault(device, Instant.EPOCH))
                        .thenComparing(Comparator.naturalOrder()))
                .toList();
        int size = kept.keySet().stream().mapToInt(VectorClockCompactor::bytes).sum();
        for (String device : covered) {
            boolean inactive = lastSeen.getOrDefault(device, Instant.EPOCH).isBefore(now.minus(INACTIVE));
            if (inactive || size >= MAX_BYTES) {
                kept.remove(device);
                size -= bytes(device);
            }
        }
        return VectorClock.of(kept);
    }

    /** Length prefix, id and counter. */
    private static int bytes(String device) {
        return 2 + device.getBytes(StandardCharsets.UTF_8).length + Long.BYTES;
    }
}
