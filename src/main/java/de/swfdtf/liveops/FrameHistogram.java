package de.swfdtf.liveops;

import java.nio.charset.StandardCharsets;

/**
 * Lokales Frame-Zeit-Histogramm einer Szene mit festen Zweierpotenz-Buckets in Mikrosekunden ({@code #5839}).
 *
 * <p>Bucket {@code b} zählt Frames mit {@code 2^(b-1) ≤ µs < 2^b} (Bucket 0: 0 µs, letzter Bucket: alles darüber).
 * Nur die Zählwerte verlassen das Gerät, nie einzelne Messungen.
 */
public final class FrameHistogram {

    /** Anzahl fester Buckets. */
    public static final int BUCKETS = 24;

    /** Ereignisname des Aggregat-Pakets. */
    public static final String EVENT_NAME = "frame_histogram";

    /** Schemaversion des Aggregat-Pakets. */
    public static final int VERSION = 1;

    private final long[] counts = new long[BUCKETS];
    private long samples;

    /** Erstellt ein leeres Histogramm. */
    public FrameHistogram() {
        // leer
    }

    /**
     * Zählt eine Frame-Zeit.
     *
     * @param frameMicros Frame-Zeit in Mikrosekunden (negative Werte zählen als 0)
     */
    public void record(long frameMicros) {
        int bucket = bucketOf(Math.max(0L, frameMicros));
        counts[bucket]++;
        samples++;
    }

    /**
     * Anzahl gezählter Frames.
     *
     * @return Anzahl der Messungen
     */
    public long samples() {
        return samples;
    }

    /**
     * Zählwert eines Buckets.
     *
     * @param bucket Bucket-Index zwischen 0 und {@link #BUCKETS} − 1
     * @return Anzahl der Frames im Bucket
     */
    public long count(int bucket) {
        return counts[bucket];
    }

    /**
     * Bucket einer Frame-Zeit.
     *
     * @param micros Frame-Zeit in Mikrosekunden (nicht negativ)
     * @return Bucket-Index
     */
    static int bucketOf(long micros) {
        return Math.min(BUCKETS - 1, 64 - Long.numberOfLeadingZeros(micros));
    }

    /**
     * Kodiert das Histogramm als kompaktes JSON-Paket für eine Szene.
     *
     * @param scene Szenen-Index
     * @return UTF-8-Bytes des Pakets
     */
    public byte[] toPacket(int scene) {
        StringBuilder json = new StringBuilder(256);
        json.append("{\"event\":\"").append(EVENT_NAME).append("\",\"v\":").append(VERSION)
                .append(",\"scene\":").append(scene).append(",\"buckets\":[");
        for (int i = 0; i < BUCKETS; i++) {
            if (i > 0) {
                json.append(',');
            }
            json.append(counts[i]);
        }
        return json.append("]}").toString().getBytes(StandardCharsets.UTF_8);
    }
}
