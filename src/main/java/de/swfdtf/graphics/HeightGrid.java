package de.swfdtf.graphics;

import java.util.Objects;

/**
 * Importierte Höhenkarte ({@code #3834}): {@code width × height} Höhenwerte zeilenweise (Zeile 0 zuerst).
 *
 * <p>Der Import ist verlustfrei: 16-Bit-Ganzzahlen werden zu {@code v / 65535} normalisiert (in {@code float}
 * eindeutig umkehrbar, siehe {@link #toR16()}), 32-Bit-Gleitkommawerte aus EXR bleiben unverändert.</p>
 *
 * @param width         Breite in Samples
 * @param height        Höhe in Samples
 * @param samples       Werte, Länge {@code width · height}
 * @param integerSource {@code true}, wenn die Quelle 16-Bit-Ganzzahlen waren (Werte in {@code [0, 1]})
 */
public record HeightGrid(int width, int height, float[] samples, boolean integerSource) {

    /**
     * Prüft die Maße.
     *
     * @throws IllegalArgumentException bei nicht positiven Maßen oder falscher Arraylänge
     */
    public HeightGrid {
        Objects.requireNonNull(samples, "samples");
        if (width <= 0 || height <= 0 || samples.length != Math.multiplyExact(width, height)) {
            throw new IllegalArgumentException("Höhenkarte: Maße passen nicht zur Datenlänge");
        }
    }

    /**
     * Wert eines Samples.
     *
     * @param x Spalte
     * @param y Zeile
     * @return Höhe (normalisiert bzw. wie in der Quelle)
     */
    public float at(int x, int y) {
        return samples[y * width + x];
    }

    /**
     * Rückumwandlung in 16-Bit-Ganzzahlen ({@code round(v · 65535)}); für Ganzzahl-Quellen exakt die Originalwerte.
     *
     * @return Werte {@code 0..65535} als {@code short}-Bitmuster
     */
    public short[] toR16() {
        short[] out = new short[samples.length];
        for (int i = 0; i < out.length; i++) {
            out[i] = (short) Math.round(Math.max(0f, Math.min(1f, samples[i])) * 65535f);
        }
        return out;
    }
}
