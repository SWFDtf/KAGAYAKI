package de.swfdtf.assets;

import java.security.SecureRandom;
import java.util.Objects;
import java.util.UUID;

/**
 * Stabile, global eindeutige Asset-Kennung im UUIDv7-Format (RFC 9562) ({@code #5623}).
 *
 * <p>Die oberen 48 Bit enthalten den Unix-Zeitstempel in Millisekunden, die nächsten 12 Bit einen monoton
 * steigenden Zähler innerhalb derselben Millisekunde und die unteren 62 Bit Zufall. Dadurch sind innerhalb eines
 * Prozesses erzeugte GUIDs strikt aufsteigend sortiert. Die natürliche Ordnung vergleicht vorzeichenlos.</p>
 *
 * @param uuid zugrunde liegende UUID
 */
public record AssetGuid(UUID uuid) implements Comparable<AssetGuid> {

    /**
     * Prüft die Komponente.
     *
     * @param uuid zugrunde liegende UUID
     */
    public AssetGuid {
        Objects.requireNonNull(uuid, "uuid");
    }

    /**
     * Erzeugt eine neue UUIDv7-GUID mit der aktuellen Systemzeit.
     *
     * @return neue GUID
     */
    public static AssetGuid newGuid() {
        return Generator.next(System.currentTimeMillis());
    }

    /**
     * Parst die kanonische 36-Zeichen-Textform.
     *
     * @param text UUID-Text, z. B. {@code 0190f3a2-...}
     * @return GUID
     * @throws IllegalArgumentException wenn der Text keine gültige UUID ist
     */
    public static AssetGuid parse(String text) {
        Objects.requireNonNull(text, "text");
        String trimmed = text.trim();
        if (trimmed.length() != 36) {
            throw new IllegalArgumentException("Keine gültige Asset-GUID: " + text);
        }
        return new AssetGuid(UUID.fromString(trimmed));
    }

    /**
     * Liefert die UUID-Version (7 für mit {@link #newGuid()} erzeugte GUIDs).
     *
     * @return Versionsnummer
     */
    public int version() {
        return uuid.version();
    }

    /**
     * Liefert den eingebetteten Unix-Zeitstempel (nur für Version 7 sinnvoll).
     *
     * @return Millisekunden seit der Epoche
     */
    public long timestampMillis() {
        return uuid.getMostSignificantBits() >>> 16;
    }

    @Override
    public int compareTo(AssetGuid other) {
        int cmp = Long.compareUnsigned(uuid.getMostSignificantBits(), other.uuid.getMostSignificantBits());
        return cmp != 0 ? cmp
                : Long.compareUnsigned(uuid.getLeastSignificantBits(), other.uuid.getLeastSignificantBits());
    }

    @Override
    public String toString() {
        return uuid.toString();
    }

    /** Monotoner UUIDv7-Generator (RFC 9562, Methode 1: Zähler in {@code rand_a}). */
    private static final class Generator {
        private static final SecureRandom RANDOM = new SecureRandom();
        private static long lastMillis = Long.MIN_VALUE;
        private static int counter;

        private Generator() {
        }

        static synchronized AssetGuid next(long nowMillis) {
            long millis = Math.max(nowMillis, lastMillis);
            if (millis == lastMillis) {
                counter++;
                if (counter > 0xFFF) {
                    millis++;
                    counter = RANDOM.nextInt(0x800);
                }
            } else {
                counter = RANDOM.nextInt(0x800);
            }
            lastMillis = millis;
            long msb = ((millis & 0xFFFF_FFFF_FFFFL) << 16) | 0x7000L | (counter & 0xFFFL);
            long lsb = (RANDOM.nextLong() & 0x3FFF_FFFF_FFFF_FFFFL) | 0x8000_0000_0000_0000L;
            return new AssetGuid(new UUID(msb, lsb));
        }
    }
}
