package de.swfdtf.demo.bench;

/**
 * CPU-Referenz des Shadow-Map-Passes ({@code #3048}): eine 1D-Winkel-Schattenkarte je Punktlicht. Für jeden der
 * {@code angles} Winkel wird der nächste Treffer des Strahls mit den Kanten der Schattenwurf-Polygone bestimmt
 * (höchstens der Lichtradius). Der GL-Pass ({@link DynamicLighting2DRenderer#SHADOW_FRAGMENT_SHADER}) rechnet
 * dieselbe Strahl-Segment-Schnittformel.
 */
public final class ShadowMap2D {

    private ShadowMap2D() {
    }

    /**
     * Berechnet die Schattenkarte.
     *
     * @param lights   {@code x, y, radius, unbenutzt} je Licht
     * @param segments {@code x1, y1, x2, y2} je Polygonkante
     * @param angles   Winkelauflösung je Licht
     * @return Distanzen {@code [licht * angles + winkel]}; Winkel {@code a} liegt bei {@code (a + 0,5) / angles * 2π}
     */
    public static float[] build(float[] lights, float[] segments, int angles) {
        int lightCount = lights.length / 4;
        int segmentCount = segments.length / 4;
        float[] out = new float[lightCount * angles];
        for (int l = 0; l < lightCount; l++) {
            float lx = lights[l * 4];
            float ly = lights[l * 4 + 1];
            float radius = lights[l * 4 + 2];
            for (int a = 0; a < angles; a++) {
                float angle = (a + 0.5f) / angles * 6.2831853f;
                float dx = (float) Math.cos(angle);
                float dy = (float) Math.sin(angle);
                float best = radius;
                for (int s = 0; s < segmentCount; s++) {
                    float ax = segments[s * 4] - lx;
                    float ay = segments[s * 4 + 1] - ly;
                    float ex = segments[s * 4 + 2] - segments[s * 4];
                    float ey = segments[s * 4 + 3] - segments[s * 4 + 1];
                    float den = dx * ey - dy * ex;
                    if (Math.abs(den) < 1e-6f) {
                        continue;
                    }
                    float t = (ax * ey - ay * ex) / den;
                    float u = (ax * dy - ay * dx) / den;
                    if (t > 0f && u >= 0f && u <= 1f && t < best) {
                        best = t;
                    }
                }
                out[l * angles + a] = best;
            }
        }
        return out;
    }
}
