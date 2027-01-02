package de.swfdtf.assets;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Schätzt den Ladefortschritt anhand erwarteter Bytegrößen und Dekodierkosten statt nach bloßer
 * Asset-Anzahl ({@code #5696}).
 *
 * <p>Ein einzelnes 40-MB-Asset wiegt entsprechend mehr als viele 10-KB-Dateien, sodass der Fortschrittsbalken
 * annähernd linear zur tatsächlichen Ladezeit verläuft. Der gemeldete Fortschritt ist monoton steigend in
 * {@code [0.0, 1.0]}. Nicht thread-sicher.</p>
 */
public final class ByteLoadProgressEstimator {

    private static final class Entry {
        private final double totalCost;
        private long bytesLoaded;
        private final long expectedBytes;
        private final double decodeWeight;
        private boolean completed;

        private Entry(long expectedBytes, double decodeWeight) {
            this.expectedBytes = expectedBytes;
            this.decodeWeight = decodeWeight;
            this.totalCost = Math.max(0.0, expectedBytes * decodeWeight);
        }

        private double completedCost() {
            if (completed) {
                return totalCost;
            }
            long clamped = Math.min(bytesLoaded, expectedBytes);
            return clamped * decodeWeight;
        }
    }

    private final Map<String, Entry> entries = new LinkedHashMap<>();
    private double totalCost;
    private double highWaterMark;

    /** Erzeugt einen leeren Fortschrittsschätzer. */
    public ByteLoadProgressEstimator() {
    }

    /**
     * Registriert ein zu ladendes Asset mit Dekodiergewicht {@code 1.0}.
     *
     * @param assetId eindeutige Asset-Kennung
     * @param expectedBytes erwartete Bytegröße (&ge; 0)
     */
    public void register(String assetId, long expectedBytes) {
        register(assetId, expectedBytes, 1.0);
    }

    /**
     * Registriert ein zu ladendes Asset mit Bytegröße und Dekodierkostenfaktor.
     *
     * @param assetId eindeutige Asset-Kennung
     * @param expectedBytes erwartete Bytegröße (&ge; 0)
     * @param decodeCostFactor Faktor für Dekodieraufwand (&gt; 0, z. B. {@code 1.0} roh, {@code 2.0} komprimiert)
     */
    public void register(String assetId, long expectedBytes, double decodeCostFactor) {
        Objects.requireNonNull(assetId, "assetId");
        if (expectedBytes < 0) {
            throw new IllegalArgumentException("expectedBytes darf nicht negativ sein: " + expectedBytes);
        }
        if (!Double.isFinite(decodeCostFactor) || decodeCostFactor <= 0.0) {
            throw new IllegalArgumentException("decodeCostFactor muss positiv und endlich sein: " + decodeCostFactor);
        }
        Entry previous = entries.put(assetId, new Entry(expectedBytes, decodeCostFactor));
        if (previous != null) {
            totalCost -= previous.totalCost;
        }
        totalCost += expectedBytes * decodeCostFactor;
    }

    /**
     * Meldet gelesene Bytes für ein registriertes Asset (werden auf {@code expectedBytes} begrenzt).
     *
     * @param assetId Asset-Kennung
     * @param bytesLoaded bisher geladene Bytes (&ge; 0)
     */
    public void reportBytesLoaded(String assetId, long bytesLoaded) {
        Entry entry = requireEntry(assetId);
        if (bytesLoaded < 0) {
            throw new IllegalArgumentException("bytesLoaded darf nicht negativ sein: " + bytesLoaded);
        }
        if (!entry.completed) {
            entry.bytesLoaded = Math.max(entry.bytesLoaded, Math.min(bytesLoaded, entry.expectedBytes));
        }
    }

    /**
     * Markiert ein Asset als vollständig geladen und dekodiert.
     *
     * @param assetId Asset-Kennung
     */
    public void markCompleted(String assetId) {
        Entry entry = requireEntry(assetId);
        entry.completed = true;
        entry.bytesLoaded = entry.expectedBytes;
    }

    /**
     * Berechnet den geschätzten Gesamtfortschritt in {@code [0.0, 1.0]} (monoton nicht fallend).
     *
     * @return Fortschrittswert; {@code 1.0}, wenn keine Kosten registriert sind
     */
    public double progress() {
        if (totalCost <= 0.0) {
            return 1.0;
        }
        double done = 0.0;
        for (Entry entry : entries.values()) {
            done += entry.completedCost();
        }
        double value = Math.max(0.0, Math.min(1.0, done / totalCost));
        if (value > highWaterMark) {
            highWaterMark = value;
        }
        return highWaterMark;
    }

    /**
     * Liefert die gewichteten Gesamtkosten aller registrierten Assets.
     *
     * @return Gesamtkosten
     */
    public double totalCost() {
        return totalCost;
    }

    private Entry requireEntry(String assetId) {
        Entry entry = entries.get(Objects.requireNonNull(assetId, "assetId"));
        if (entry == null) {
            throw new IllegalArgumentException("Unbekanntes Asset: " + assetId);
        }
        return entry;
    }
}
