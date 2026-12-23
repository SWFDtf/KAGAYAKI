package de.swfdtf.graphics;

/**
 * Tiefenabhängige Hitzeverzerrung ({@code #1768}, CPU-Modell): Hintergrundpixel hinter einem Hitze-Volumen werden
 * entlang eines animierten 2D-Value-Noise-Felds verschoben. Pixel vor oder auf der Volumen-Nahebene bleiben exakt
 * unverzerrt.
 */
public final class HeatHazeField {

    private final float volumeNear;
    private final float volumeFar;
    private final float strengthPixels;
    private final float noiseScale;

    /**
     * Erzeugt ein Hitze-Volumen zwischen zwei Tiefen.
     *
     * @param volumeNear     Tiefe der Volumen-Vorderkante ({@code >= 0})
     * @param volumeFar      Tiefe, ab der die Verzerrung voll wirkt ({@code > volumeNear})
     * @param strengthPixels maximale Verschiebung in Pixeln ({@code >= 0})
     * @param noiseScale     Skalierung des Noise-Felds in Pixeln je Einheit ({@code > 0})
     * @throws IllegalArgumentException wenn ein Parameter außerhalb seines Bereichs liegt
     */
    public HeatHazeField(float volumeNear, float volumeFar, float strengthPixels, float noiseScale) {
        if (!(volumeNear >= 0.0f) || !(volumeFar > volumeNear)) {
            throw new IllegalArgumentException("volumeNear >= 0 und volumeFar > volumeNear erforderlich");
        }
        if (!(strengthPixels >= 0.0f) || !(noiseScale > 0.0f)) {
            throw new IllegalArgumentException("strengthPixels >= 0 und noiseScale > 0 erforderlich");
        }
        this.volumeNear = volumeNear;
        this.volumeFar = volumeFar;
        this.strengthPixels = strengthPixels;
        this.noiseScale = noiseScale;
    }

    /**
     * Berechnet die Verschiebung eines Pixels in Pixeln als {@code {dx, dy}}.
     * Pixel mit einer Szenentiefe {@code <= volumeNear} erhalten exakt {@code {0, 0}}.
     *
     * @param px         Pixel X
     * @param py         Pixel Y
     * @param sceneDepth Szenentiefe des Pixels
     * @param time       Zeit in Sekunden für die Animation
     * @return Verschiebung {@code {dx, dy}} in Pixeln
     */
    public double[] offsetAt(int px, int py, float sceneDepth, double time) {
        if (!(sceneDepth > volumeNear)) {
            return new double[] {0.0, 0.0};
        }
        double weight = Math.min(1.0, (sceneDepth - volumeNear) / (volumeFar - volumeNear));
        double sx = px / (double) noiseScale;
        double sy = py / (double) noiseScale + time * 0.7;
        double dx = (valueNoise(sx, sy) - 0.5) * 2.0 * strengthPixels * weight;
        double dy = (valueNoise(sx + 17.3, sy - 9.1) - 0.5) * 2.0 * strengthPixels * weight;
        return new double[] {dx, dy};
    }

    /**
     * Deterministisches 2D-Value-Noise mit Werten in {@code [0, 1]}.
     *
     * @param x Koordinate X
     * @param y Koordinate Y
     * @return Rauschwert in {@code [0, 1]}
     */
    public static double valueNoise(double x, double y) {
        int x0 = (int) Math.floor(x);
        int y0 = (int) Math.floor(y);
        double fx = smooth(x - x0);
        double fy = smooth(y - y0);
        double top = lerp(hash(x0, y0), hash(x0 + 1, y0), fx);
        double bottom = lerp(hash(x0, y0 + 1), hash(x0 + 1, y0 + 1), fx);
        return lerp(top, bottom, fy);
    }

    private static double hash(int x, int y) {
        int h = x * 374761393 + y * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0x7fffffff) / (double) 0x7fffffff;
    }

    private static double smooth(double t) {
        return t * t * (3.0 - 2.0 * t);
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }
}
