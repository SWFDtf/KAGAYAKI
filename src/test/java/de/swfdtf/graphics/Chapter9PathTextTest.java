package de.swfdtf.graphics;

import de.swfdtf.math.Vec2f;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2716}: Text auf dem Pfad. */
class Chapter9PathTextTest {

    private static final float ADVANCE = 14.0f;
    private static final float ASCENT = 18.0f;

    // Halbkreis mit Radius r als Bézier; Bogen nach unten offen oder oben offen
    private static BezierPathTextLayout arc(float r, float side) {
        float k = 4.0f / 3.0f * r;
        return new BezierPathTextLayout(new Vec2f(0, 0), new Vec2f(0, side * k), new Vec2f(2 * r, side * k),
                new Vec2f(2 * r, 0));
    }

    @Test
    void glyphsKeepEvenSpacingAndNeverOverlapOnTightArcs() {
        float[] advances = new float[12];
        Arrays.fill(advances, ADVANCE);
        for (float r : new float[] {40, 80, 300}) {
            for (float side : new float[] {-1, 1}) {
                List<BezierPathTextLayout.Placement> placed = arc(r, side).layout(advances, ASCENT, 0);

                float step = placed.get(2).length() - placed.get(1).length();
                for (int i = 1; i < placed.size(); i++) {
                    assertFalse(overlap(placed.get(i - 1), placed.get(i)), "r=" + r + " Seite " + side + " bei " + i);
                }
                assertTrue(placed.size() >= 4, "r=" + r + ": " + placed.size());
                if (r == 300) {
                    for (int i = 2; i < placed.size(); i++) {
                        assertEquals(step, placed.get(i).length() - placed.get(i - 1).length(), 0.6f);
                    }
                }
            }
        }
    }

    // Trennachsentest der beiden gedrehten Zeichenkästen, mit 0,5 px Spiel
    private static boolean overlap(BezierPathTextLayout.Placement a, BezierPathTextLayout.Placement b) {
        float[][] first = box(a);
        float[][] second = box(b);
        for (float angle : new float[] {a.angle(), b.angle()}) {
            for (double axis : new double[] {angle, angle + Math.PI / 2}) {
                double[] range = {1e9, -1e9, 1e9, -1e9};
                for (int i = 0; i < 4; i++) {
                    double p = first[i][0] * Math.cos(axis) + first[i][1] * Math.sin(axis);
                    double q = second[i][0] * Math.cos(axis) + second[i][1] * Math.sin(axis);
                    range[0] = Math.min(range[0], p);
                    range[1] = Math.max(range[1], p);
                    range[2] = Math.min(range[2], q);
                    range[3] = Math.max(range[3], q);
                }
                if (range[1] <= range[2] + 0.5 || range[3] <= range[0] + 0.5) {
                    return false;
                }
            }
        }
        return true;
    }

    private static float[][] box(BezierPathTextLayout.Placement p) {
        float tx = (float) Math.cos(p.angle()) * ADVANCE / 2;
        float ty = (float) Math.sin(p.angle()) * ADVANCE / 2;
        float ux = (float) Math.sin(p.angle()) * ASCENT;
        float uy = (float) -Math.cos(p.angle()) * ASCENT;
        float x = p.position().x();
        float y = p.position().y();
        return new float[][] {{x - tx, y - ty}, {x + tx, y + ty}, {x + tx + ux, y + ty + uy},
            {x - tx + ux, y - ty + uy}};
    }
}
