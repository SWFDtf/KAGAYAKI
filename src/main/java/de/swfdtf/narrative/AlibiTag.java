package de.swfdtf.narrative;

import java.util.Objects;

/**
 * Behaupteter Aufenthalt einer Person in einem Zeitfenster ({@code #4230}).
 *
 * @param suspectId  Person
 * @param locationId Ort
 * @param fromMinute Beginn in Spielminuten (inklusive)
 * @param toMinute   Ende in Spielminuten (exklusive)
 */
public record AlibiTag(String suspectId, String locationId, int fromMinute, int toMinute) {

    /** Prüft die Komponenten. */
    public AlibiTag {
        Objects.requireNonNull(suspectId, "suspectId");
        Objects.requireNonNull(locationId, "locationId");
        if (toMinute <= fromMinute) {
            throw new IllegalArgumentException("Leeres Zeitfenster: " + fromMinute + ".." + toMinute);
        }
    }

    /**
     * Prüft, ob sich zwei Alibis ausschließen (selbe Person, anderer Ort, überlappende Zeit).
     *
     * @param other anderes Alibi
     * @return {@code true} bei Widerspruch
     */
    public boolean conflictsWith(AlibiTag other) {
        return suspectId.equals(other.suspectId) && !locationId.equals(other.locationId)
                && fromMinute < other.toMinute && other.fromMinute < toMinute;
    }
}
