package de.swfdtf.vfx;

/**
 * Richtungsabhängige Beleuchtung eines 2D-Dichtefeldes mit Selbstabschattung ({@code #1519}).
 *
 * <p>Für jede Zelle wird die optische Tiefe {@code tau} entlang der Strecke zur Lichtquelle integriert:
 * {@code tau = absorption · Σ dichte · Schritt}. Die direkte Helligkeit ist {@code exp(−tau)}, sodass der Kern
 * einer dichten Wolke dunkel bleibt und die lichtzugewandte Außenkante hell. Zusätzlich leuchten Konturen, deren
 * Dichtegradient zum Licht zeigt, mit {@code rimGain}. Die Dichte wird als Feld {@code width · height} übergeben,
 * beispielsweise aus {@code FluidSim2D}. Das Ergebnis ist eine RGB-Helligkeit je Zelle. Die Klasse ist
 * zustandslos.</p>
 */
public final class LitSmokeFluid2D {

    private final float absorption;
    private final int lightSteps;
    private final float rimGain;

    /**
     * Erstellt den Beleuchter.
     *
     * @param absorption Absorptionsdichte je Zelle ({@code > 0})
     * @param lightSteps Schritte der Lichtmarschierung ({@code >= 2})
     * @param rimGain Zusatzhelligkeit lichtzugewandter Konturen ({@code >= 0})
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public LitSmokeFluid2D(float absorption, int lightSteps, float rimGain) {
        if (!(absorption > 0f) || lightSteps < 2 || !(rimGain >= 0f)) {
            throw new IllegalArgumentException("Ungültige Licht-Parameter");
        }
        this.absorption = absorption;
        this.lightSteps = lightSteps;
        this.rimGain = rimGain;
    }

    /**
     * Beleuchtet das Dichtefeld.
     *
     * @param density Dichte je Zelle, Länge {@code width * height}, Werte {@code >= 0}
     * @param width Breite des Feldes
     * @param height Höhe des Feldes
     * @param lightX Lichtposition X in Zellen
     * @param lightY Lichtposition Y in Zellen
     * @param rgbOut Ziel mit drei Floats je Zelle, Länge {@code width * height * 3}
     * @throws IllegalArgumentException bei falschen Längen
     */
    public void shade(float[] density, int width, int height, float lightX, float lightY, float[] rgbOut) {
        if (width <= 0 || height <= 0 || density.length != width * height || rgbOut.length != width * height * 3) {
            throw new IllegalArgumentException("Puffergrößen passen nicht zur Feldgröße");
        }
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int p = y * width + x;
                float cx = x + 0.5f;
                float cy = y + 0.5f;
                float dx = lightX - cx;
                float dy = lightY - cy;
                float dist = (float) Math.sqrt(dx * dx + dy * dy);
                double tau = 0;
                if (dist > 0f) {
                    float step = dist / lightSteps;
                    for (int k = 1; k <= lightSteps; k++) {
                        float t = k * step / dist;
                        tau += sampleDensity(density, width, height, cx + dx * t, cy + dy * t) * absorption * step;
                    }
                }
                double transmittance = Math.exp(-tau);
                float gx = (sampleDensity(density, width, height, cx + 1, cy)
                        - sampleDensity(density, width, height, cx - 1, cy)) * 0.5f;
                float gy = (sampleDensity(density, width, height, cx, cy + 1)
                        - sampleDensity(density, width, height, cx, cy - 1)) * 0.5f;
                float facing = dist > 0f ? Math.max(0f, (dx * -gx + dy * -gy) / dist) : 0f;
                float value = (float) (transmittance + rimGain * facing * Math.min(1.0, density[p]));
                rgbOut[3 * p] = value;
                rgbOut[3 * p + 1] = value;
                rgbOut[3 * p + 2] = value;
            }
        }
    }

    private static float sampleDensity(float[] density, int width, int height, float sx, float sy) {
        int x = (int) Math.floor(sx);
        int y = (int) Math.floor(sy);
        if (x < 0 || y < 0 || x >= width || y >= height) {
            return 0f;
        }
        return density[y * width + x];
    }
}
