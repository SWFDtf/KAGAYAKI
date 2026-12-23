package de.swfdtf.math;

/**
 * Stapelweise 2D-Transformation von Sprites mit AABB-Bounds auf SoA-Arrays ({@code #1511}, skalarer Pfad).
 *
 * <p>Je Sprite gilt die Transformation {@code T(x, y) · R(rot) · S(sx, sy)} mit Ursprung {@code (x, y)}. Die
 * Bounds umfassen das um {@code (halfW, halfH)} aufgespannte Rechteck in Sprite-Koordinaten nach der Transformation.
 * Die Schleifen sind lineare Scans ohne Verzweigung im Inneren.</p>
 *
 * <p>Offen: Ein Vector-API-Pfad über {@code jdk.incubator.vector} ist nicht umgesetzt, weil das Modul im Build
 * nicht freigeschaltet ist. Der Faktor 3,0 gegen eine skalare Schleife ist nicht per JMH gemessen.</p>
 */
public final class SimdTransform2D {

    private SimdTransform2D() {
    }

    /**
     * Berechnet die AABB-Bounds für {@code n} Sprites.
     *
     * @param x     Ursprung x je Sprite
     * @param y     Ursprung y je Sprite
     * @param rot   Rotation in Radiant je Sprite
     * @param sx    Skalierung x je Sprite
     * @param sy    Skalierung y je Sprite
     * @param halfW halbe Breite je Sprite (nicht negativ)
     * @param halfH halbe Höhe je Sprite (nicht negativ)
     * @param out   Ziel mit {@code 4·n} Einträgen: {@code [minX, minY, maxX, maxY]} je Sprite
     * @param n     Anzahl der Sprites
     * @throws IllegalArgumentException bei zu kurzen Arrays
     */
    public static void bounds(float[] x, float[] y, float[] rot, float[] sx, float[] sy,
                              float[] halfW, float[] halfH, float[] out, int n) {
        if (x.length < n || y.length < n || rot.length < n || sx.length < n || sy.length < n
                || halfW.length < n || halfH.length < n || out.length < 4 * n) {
            throw new IllegalArgumentException("Arrays kürzer als Sprite-Anzahl");
        }
        for (int i = 0; i < n; i++) {
            float c = (float) Math.cos(rot[i]);
            float s = (float) Math.sin(rot[i]);
            float ex = halfW[i] * Math.abs(sx[i]);
            float ey = halfH[i] * Math.abs(sy[i]);
            // Halbachsen des transformierten Rechtecks: Projektion von R·S auf die Weltachsen.
            float ext = Math.abs(c) * ex + Math.abs(s) * ey;
            float eyw = Math.abs(s) * ex + Math.abs(c) * ey;
            out[4 * i] = x[i] - ext;
            out[4 * i + 1] = y[i] - eyw;
            out[4 * i + 2] = x[i] + ext;
            out[4 * i + 3] = y[i] + eyw;
        }
    }
}
