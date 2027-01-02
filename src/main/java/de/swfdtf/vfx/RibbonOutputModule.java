package de.swfdtf.vfx;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Verbindet geordnete Partikelpositionen zu einem verdrehungsfreien Ribbon-Band mit Breiten-, UV- und
 * Twist-Korrektur ({@code #4959}).
 *
 * <p>Nutzt Parallel-Transport (Bishop-Frame) entlang der Tangente statt Frenet-Normalen, sodass auch bei
 * 180°-Richtungswechseln kein Umklappen und keine Selbstüberschneidung des Bandes auftritt.</p>
 */
public final class RibbonOutputModule {

    /**
     * Ein Querschnitt des erzeugten Bandes.
     *
     * @param lx linker Rand X
     * @param ly linker Rand Y
     * @param lz linker Rand Z
     * @param rx rechter Rand X
     * @param ry rechter Rand Y
     * @param rz rechter Rand Z
     * @param u Laufkoordinate entlang des Bandes in {@code [0, 1]}
     * @param width verwendete Breite
     */
    public record RibbonVertexPair(float lx, float ly, float lz, float rx, float ry, float rz, float u, float width) {
    }

    /**
     * Erzeugt ein Ribbon-Output-Modul.
     */
    public RibbonOutputModule() {
    }

    /**
     * Erzeugt ein verdrehungsfreies Band entlang der übergebenen Partikelkette.
     *
     * @param points Partikelpositionen ({@code 3 * count} Floats, mindestens 2 Punkte)
     * @param widthCurve Breitenkurve über {@code u ∈ [0, 1]}
     * @param twistRadAtCurve optionaler Zusatz-Twist in Radiant (kann {@code null} sein)
     * @return geordnete Querschnitte des Bandes
     */
    public List<RibbonVertexPair> buildRibbon(float[] points, BezierCurve widthCurve, BezierCurve twistRadAtCurve) {
        Objects.requireNonNull(points, "points");
        Objects.requireNonNull(widthCurve, "widthCurve");
        if (points.length < 6 || points.length % 3 != 0) {
            throw new IllegalArgumentException("Mindestens 2 3D-Punkte erforderlich");
        }
        int count = points.length / 3;
        List<RibbonVertexPair> out = new ArrayList<>(count);

        float[] prevT = tangentAt(points, count, 0);
        float[] side = initialSideVector(prevT);

        for (int i = 0; i < count; i++) {
            float u = i / (float) (count - 1);
            float[] curT = tangentAt(points, count, i);
            if (i > 0) {
                side = parallelTransport(side, prevT, curT);
            }
            float twist = twistRadAtCurve == null ? 0f : twistRadAtCurve.evaluate(u);
            float[] oriented = rotateAroundAxis(side, curT, twist);
            float width = Math.max(0f, widthCurve.evaluate(u));
            float halfW = width * 0.5f;

            int o = i * 3;
            float px = points[o];
            float py = points[o + 1];
            float pz = points[o + 2];
            out.add(new RibbonVertexPair(
                    px - oriented[0] * halfW, py - oriented[1] * halfW, pz - oriented[2] * halfW,
                    px + oriented[0] * halfW, py + oriented[1] * halfW, pz + oriented[2] * halfW,
                    u, width));
            prevT = curT;
        }
        return out;
    }

    /**
     * Prüft, ob benachbarte Band-Querschnitte konsistent orientiert sind (keine Twist-Umklappung /
     * Selbstüberschneidung).
     *
     * @param ribbon erzeugtes Band
     * @return {@code true}, wenn alle aufeinanderfolgenden Seitenvektoren ein positives Skalarprodukt haben
     */
    public static boolean isTwistFree(List<RibbonVertexPair> ribbon) {
        for (int i = 1; i < ribbon.size(); i++) {
            RibbonVertexPair a = ribbon.get(i - 1);
            RibbonVertexPair b = ribbon.get(i);
            float ax = a.rx() - a.lx();
            float ay = a.ry() - a.ly();
            float az = a.rz() - a.lz();
            float bx = b.rx() - b.lx();
            float by = b.ry() - b.ly();
            float bz = b.rz() - b.lz();
            if (ax * bx + ay * by + az * bz <= 0f) {
                return false;
            }
        }
        return true;
    }

    private static float[] tangentAt(float[] pts, int count, int i) {
        int a = Math.max(0, i - 1) * 3;
        int b = Math.min(count - 1, i + 1) * 3;
        float tx = pts[b] - pts[a];
        float ty = pts[b + 1] - pts[a + 1];
        float tz = pts[b + 2] - pts[a + 2];
        return normalize(tx, ty, tz);
    }

    private static float[] initialSideVector(float[] tangent) {
        float[] up = Math.abs(tangent[1]) < 0.9f ? new float[] {0f, 1f, 0f} : new float[] {1f, 0f, 0f};
        return normalize(
                tangent[1] * up[2] - tangent[2] * up[1],
                tangent[2] * up[0] - tangent[0] * up[2],
                tangent[0] * up[1] - tangent[1] * up[0]);
    }

    private static float[] parallelTransport(float[] v, float[] t0, float[] t1) {
        float dot = Math.max(-1f, Math.min(1f, t0[0] * t1[0] + t0[1] * t1[1] + t0[2] * t1[2]));
        if (dot > 0.9999f) {
            return v;
        }
        float ax = t0[1] * t1[2] - t0[2] * t1[1];
        float ay = t0[2] * t1[0] - t0[0] * t1[2];
        float az = t0[0] * t1[1] - t0[1] * t1[0];
        float len = (float) Math.sqrt(ax * ax + ay * ay + az * az);
        if (len < 1e-6f) {
            return v;
        }
        float angle = (float) Math.acos(dot);
        return rotateAroundAxis(v, new float[] {ax / len, ay / len, az / len}, angle);
    }

    private static float[] rotateAroundAxis(float[] v, float[] axis, float angleRad) {
        if (Math.abs(angleRad) < 1e-7f) {
            return v;
        }
        float c = (float) Math.cos(angleRad);
        float s = (float) Math.sin(angleRad);
        float d = axis[0] * v[0] + axis[1] * v[1] + axis[2] * v[2];
        float cx = axis[1] * v[2] - axis[2] * v[1];
        float cy = axis[2] * v[0] - axis[0] * v[2];
        float cz = axis[0] * v[1] - axis[1] * v[0];
        return normalize(
                v[0] * c + cx * s + axis[0] * d * (1f - c),
                v[1] * c + cy * s + axis[1] * d * (1f - c),
                v[2] * c + cz * s + axis[2] * d * (1f - c));
    }

    private static float[] normalize(float x, float y, float z) {
        float len = (float) Math.sqrt(x * x + y * y + z * z);
        if (len < 1e-7f) {
            return new float[] {1f, 0f, 0f};
        }
        return new float[] {x / len, y / len, z / len};
    }
}
