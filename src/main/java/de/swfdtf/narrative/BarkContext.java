package de.swfdtf.narrative;

import java.util.Objects;
import java.util.Set;

/**
 * Abfragekontext der Bark-Engine ({@code #4224}).
 *
 * @param location    aktueller Ort
 * @param weather     aktuelles Wetter
 * @param minuteOfDay Tageszeit in Minuten {@code [0, 1440)}
 * @param party       anwesende Gruppenmitglieder
 * @param flags       gesetzte Story-Flags
 */
public record BarkContext(String location, String weather, int minuteOfDay, Set<String> party, Set<String> flags) {

    /** Prüft und kopiert die Komponenten. */
    public BarkContext {
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(weather, "weather");
        if (minuteOfDay < 0 || minuteOfDay >= BarkRule.MINUTES_PER_DAY) {
            throw new IllegalArgumentException("minuteOfDay außerhalb [0, 1440): " + minuteOfDay);
        }
        party = Set.copyOf(party == null ? Set.of() : party);
        flags = Set.copyOf(flags == null ? Set.of() : flags);
    }
}
