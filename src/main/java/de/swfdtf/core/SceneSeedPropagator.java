package de.swfdtf.core;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * Leitet deterministische Teil-Seeds aus einem Szenen-Seed ab und platziert prozedurale Bäume ({@code #1792}).
 *
 * <p>Ableitung und Platzierung verwenden nur {@link Xxh3} und IEEE-754-Grundrechenarten. Trigonometrische
 * Funktionen aus {@link Math} werden nicht genutzt, weil ihre letzte Stelle zwischen Plattformen abweichen kann.
 * Gleicher Seed ergibt damit identische Werte bitgenau.
 */
public final class SceneSeedPropagator {

    private static final double UNIT_SCALE = 0x1.0p-53;

    private SceneSeedPropagator() {
    }

    /**
     * Leitet einen benannten, unabhängigen Teil-Seed ab (z. B. {@code "forest"}, {@code "wind"}, {@code "particles"}).
     *
     * @param sceneSeed Szenen-Seed
     * @param label     Name des Teilstroms
     * @return abgeleiteter Seed; hängt nur von Szenen-Seed und Name ab
     */
    public static long derive(long sceneSeed, String label) {
        Objects.requireNonNull(label, "label");
        byte[] bytes = label.getBytes(StandardCharsets.UTF_8);
        return Xxh3.hash64(bytes, 0, bytes.length, sceneSeed);
    }

    /**
     * Platziert Bäume auf einer quadratischen Fläche mit zufälliger Blickrichtung.
     *
     * @param streamSeed Teil-Seed, z. B. aus {@link #derive(long, String)}
     * @param count      Anzahl der Bäume, nicht negativ
     * @param extent     Kantenlänge der Fläche in Metern, positiv
     * @return Array mit je drei Werten pro Baum: X, Z und Yaw in Radiant ({@code 3 * count} Einträge)
     * @throws IllegalArgumentException bei negativer Anzahl oder nicht-positiver Fläche
     */
    public static double[] placeTrees(long streamSeed, int count, double extent) {
        if (count < 0) {
            throw new IllegalArgumentException("count muss >= 0 sein");
        }
        if (!(extent > 0.0) || !Double.isFinite(extent)) {
            throw new IllegalArgumentException("extent muss endlich und positiv sein");
        }
        double[] placements = new double[count * 3];
        for (int i = 0; i < count; i++) {
            placements[i * 3] = unit(streamSeed, i, 0) * extent;
            placements[i * 3 + 1] = unit(streamSeed, i, 1) * extent;
            placements[i * 3 + 2] = unit(streamSeed, i, 2) * 2.0 * Math.PI;
        }
        return placements;
    }

    private static double unit(long streamSeed, int index, int channel) {
        ByteBuffer buffer = ByteBuffer.allocate(Long.BYTES * 2);
        buffer.putLong(index).putLong(channel);
        long hash = Xxh3.hash64(buffer.array(), 0, buffer.capacity(), streamSeed);
        return (hash >>> 11) * UNIT_SCALE;
    }
}
