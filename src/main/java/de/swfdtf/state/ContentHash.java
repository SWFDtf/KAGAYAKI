package de.swfdtf.state;

import java.util.Arrays;
import java.util.HexFormat;

/**
 * Unveränderliche 32-Byte-{@code BLAKE3}-Inhaltsadresse für Payloads und Knoten des {@link MerkleTimelineDag}
 * ({@code #2224}). Gleichheit ist Byte-Gleichheit; die natürliche Ordnung ist vorzeichenlos lexikografisch.
 */
public final class ContentHash implements Comparable<ContentHash> {

    private final byte[] bytes;
    private final int hashCode;

    private ContentHash(byte[] bytes) {
        this.bytes = bytes;
        this.hashCode = Arrays.hashCode(bytes);
    }

    /**
     * Hasht beliebige Daten mit {@link Blake3}.
     *
     * @param data Eingabedaten
     * @return Inhaltsadresse
     */
    public static ContentHash of(byte[] data) {
        return new ContentHash(Blake3.hash(data));
    }

    /**
     * Übernimmt einen bereits berechneten 32-Byte-Hash (Kopie).
     *
     * @param hashBytes genau 32 Byte
     * @return Inhaltsadresse
     */
    public static ContentHash fromBytes(byte[] hashBytes) {
        if (hashBytes.length != Blake3.HASH_LENGTH) {
            throw new IllegalArgumentException("BLAKE3-Hash muss 32 Byte lang sein: " + hashBytes.length);
        }
        return new ContentHash(hashBytes.clone());
    }

    /**
     * Liefert eine Kopie der 32 Hash-Bytes.
     *
     * @return Hash-Bytes
     */
    public byte[] toBytes() {
        return bytes.clone();
    }

    /**
     * Liefert die Hex-Darstellung (64 Kleinbuchstaben-Zeichen).
     *
     * @return Hex-String
     */
    public String toHex() {
        return HexFormat.of().formatHex(bytes);
    }

    @Override
    public int compareTo(ContentHash other) {
        return Arrays.compareUnsigned(bytes, other.bytes);
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof ContentHash other && Arrays.equals(bytes, other.bytes);
    }

    @Override
    public int hashCode() {
        return hashCode;
    }

    @Override
    public String toString() {
        return toHex();
    }
}
