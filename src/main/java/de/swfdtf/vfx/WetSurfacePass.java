package de.swfdtf.vfx;

import java.util.ArrayList;
import java.util.List;

/**
 * Screen-Space-Regenwellen, Pfützen und Nass-Roughness für Böden ({@code #1545}).
 *
 * <p>Die Nässe je Pixel ist {@code rain · (1 − occlusion)}. Überdachte Pixel, deren Occlusion-Maske 1 ist, bleiben
 * vollständig trocken: Albedo und Roughness werden unverändert übernommen. Auf nassen Pixeln sinkt die Roughness
 * zu einem glatten Wert nahe 0,05, die Albedo wird dunkler. Regentropfen erzeugen Kreiswellen: Eine Welle breitet
 * sich mit konstanter Geschwindigkeit aus und klingt mit dem Alter ab. Die Wellenhöhe wird als Helligkeitsänderung
 * auf nassen Pixeln addiert. Das Modell ist ein CPU-Referenzpfad.</p>
 */
public final class WetSurfacePass {

    /** Glatte Roughness einer nassen Oberfläche. */
    public static final float WET_ROUGHNESS = 0.05f;

    /** Ausbreitungsgeschwindigkeit der Kreiswellen in Pixeln je Sekunde. */
    private static final float RIPPLE_SPEED = 40f;
    /** Breite des Wellenkamms in Pixeln. */
    private static final float RIPPLE_WIDTH = 2.5f;
    /** Abklingzeit der Welle in Sekunden. */
    private static final float RIPPLE_DECAY = 1.2f;
    /** Wellenlänge der Kreiswelle in Pixeln. */
    private static final float RIPPLE_WAVELENGTH = 9f;

    private final int width;
    private final int height;
    private final float[] occlusion;
    private final List<float[]> drops = new ArrayList<>();

    /**
     * Erstellt den Pass.
     *
     * @param width Breite in Pixeln ({@code > 0})
     * @param height Höhe in Pixeln ({@code > 0})
     * @param occlusion Occlusion-Maske, 1 = überdacht, Länge {@code width * height}
     * @throws IllegalArgumentException bei ungültigen Größen
     */
    public WetSurfacePass(int width, int height, float[] occlusion) {
        if (width <= 0 || height <= 0 || occlusion.length != width * height) {
            throw new IllegalArgumentException("Ungültige Oberflächengröße");
        }
        this.width = width;
        this.height = height;
        this.occlusion = occlusion.clone();
    }

    /**
     * Fügt einen Regentropfen hinzu, der zum Zeitpunkt {@code birth} auf {@code (x, y)} auftrifft.
     *
     * @param x Position X in Pixeln
     * @param y Position Y in Pixeln
     * @param birth Zeitpunkt des Aufschlags in Sekunden
     */
    public void addDrop(float x, float y, float birth) {
        drops.add(new float[]{x, y, birth});
    }

    /**
     * Berechnet die Nass-Ausgabe.
     *
     * @param albedo Albedo RGB je Pixel, Länge {@code width * height * 3}
     * @param roughness Roughness je Pixel, Länge {@code width * height}
     * @param rain Regenstärke im Bereich {@code [0, 1]}
     * @param time Zeit in Sekunden
     * @param outAlbedo Ziel für Albedo, gleiche Länge wie {@code albedo}
     * @param outRoughness Ziel für Roughness, gleiche Länge wie {@code roughness}
     * @throws IllegalArgumentException bei falschen Längen oder {@code rain} außerhalb von [0, 1]
     */
    public void apply(float[] albedo, float[] roughness, float rain, float time, float[] outAlbedo,
                      float[] outRoughness) {
        int n = width * height;
        if (albedo.length != n * 3 || roughness.length != n || outAlbedo.length != n * 3
                || outRoughness.length != n) {
            throw new IllegalArgumentException("Puffergrößen passen nicht zur Oberfläche");
        }
        if (!(rain >= 0f && rain <= 1f)) {
            throw new IllegalArgumentException("rain muss in [0, 1] liegen");
        }
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int p = y * width + x;
                float covered = occlusion[p];
                float wetness = rain * (1f - covered);
                outRoughness[p] = roughness[p] * (1f - wetness) + WET_ROUGHNESS * wetness;
                float ripple = wetness > 0f ? ripple(x + 0.5f, y + 0.5f, time) : 0f;
                for (int c = 0; c < 3; c++) {
                    float dark = albedo[3 * p + c] * (1f - 0.35f * wetness);
                    float value = dark + 0.08f * wetness * ripple;
                    outAlbedo[3 * p + c] = Math.min(1f, Math.max(0f, value));
                }
            }
        }
    }

    /**
     * Summiert die Kreiswellen aller Tropfen an einer Pixelposition.
     *
     * @param x Pixel X (Mitte)
     * @param y Pixel Y (Mitte)
     * @param time Zeit in Sekunden
     * @return Wellenhöhe im Bereich {@code [-1, 1]}
     */
    public float ripple(float x, float y, float time) {
        float sum = 0f;
        for (float[] drop : drops) {
            float age = time - drop[2];
            if (age < 0f) {
                continue;
            }
            float d = (float) Math.hypot(x - drop[0], y - drop[1]);
            float front = age * RIPPLE_SPEED;
            float q = (d - front) / RIPPLE_WIDTH;
            float envelope = (float) Math.exp(-q * q) * (float) Math.exp(-age / RIPPLE_DECAY);
            sum += envelope * (float) Math.sin(2 * Math.PI * (d - front) / RIPPLE_WAVELENGTH);
        }
        return Math.max(-1f, Math.min(1f, sum));
    }
}
