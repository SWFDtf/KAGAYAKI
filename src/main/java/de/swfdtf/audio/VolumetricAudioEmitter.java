package de.swfdtf.audio;

import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.List;

/**
 * Volumetrische Schallquelle ({@code #2035}) als Linie (Fluss, Straße), Box oder Polygon (Feuerfläche). Pro
 * Aufruf wird der dem Hörer nächste Punkt der Quelle bestimmt und daraus Position, Distanz, Stereo-Panning
 * und Breite abgeleitet. Das Panning wird durch eine Weichzeichnung {@code softness} (halbe Quellbreite in m)
 * stetig: direkt auf der Quelle laufen Panning und Richtung kontinuierlich gegen die Mitte, statt zu springen.
 */
public final class VolumetricAudioEmitter {

    /**
     * Ergebnis einer Projektion.
     *
     * @param point    nächster Quellpunkt
     * @param distance Distanz Hörer → nächster Punkt in m
     * @param pan      Stereo-Panning in {@code [-1, 1]} (negativ = links)
     * @param spread   Breite in {@code [0, 1]} (0 = Punktquelle, gegen 1 = Hörer inmitten der Quelle)
     */
    public record Projection(Vector3fc point, double distance, float pan, float spread) {
    }

    private enum Kind { POLYLINE, BOX, POLYGON }

    private final Kind kind;
    private final List<Vector3f> points;
    private final float softness;

    private VolumetricAudioEmitter(Kind kind, List<Vector3f> points, float softness) {
        if (!(softness > 0f)) {
            throw new IllegalArgumentException("softness must be > 0");
        }
        this.kind = kind;
        this.points = points;
        this.softness = softness;
    }

    /**
     * Linienquelle über einen Polygonzug (z. B. abgetasteter Fluss-Spline).
     *
     * @param vertices mindestens zwei Stützpunkte
     * @param softness halbe Quellbreite in m ({@code > 0})
     * @return Emitter
     */
    public static VolumetricAudioEmitter line(List<? extends Vector3fc> vertices, float softness) {
        if (vertices.size() < 2) {
            throw new IllegalArgumentException("a line needs >= 2 points");
        }
        return new VolumetricAudioEmitter(Kind.POLYLINE, copy(vertices), softness);
    }

    /**
     * Quader (achsenparallel); liegt der Hörer darin, ist die Distanz 0.
     *
     * @param min      Minimum-Ecke
     * @param max      Maximum-Ecke
     * @param softness halbe Quellbreite in m ({@code > 0})
     * @return Emitter
     */
    public static VolumetricAudioEmitter box(Vector3fc min, Vector3fc max, float softness) {
        return new VolumetricAudioEmitter(Kind.BOX, copy(List.of(min, max)), softness);
    }

    /**
     * Gefülltes, horizontales Polygon (Grundriss in der XZ-Ebene auf der Höhe des ersten Punkts).
     *
     * @param vertices mindestens drei Eckpunkte (Y wird auf den ersten Punkt projiziert)
     * @param softness halbe Quellbreite in m ({@code > 0})
     * @return Emitter
     */
    public static VolumetricAudioEmitter polygon(List<? extends Vector3fc> vertices, float softness) {
        if (vertices.size() < 3) {
            throw new IllegalArgumentException("a polygon needs >= 3 points");
        }
        return new VolumetricAudioEmitter(Kind.POLYGON, copy(vertices), softness);
    }

    private static List<Vector3f> copy(List<? extends Vector3fc> src) {
        return src.stream().map(Vector3f::new).toList();
    }

    /**
     * Bestimmt den nächsten Quellpunkt zum Hörer.
     *
     * @param listener Hörerposition
     * @return nächster Punkt
     */
    public Vector3f closestPoint(Vector3fc listener) {
        return switch (kind) {
            case POLYLINE -> closestOnPolyline(listener, false);
            case BOX -> new Vector3f(
                    Math.clamp(listener.x(), points.get(0).x, points.get(1).x),
                    Math.clamp(listener.y(), points.get(0).y, points.get(1).y),
                    Math.clamp(listener.z(), points.get(0).z, points.get(1).z));
            case POLYGON -> insidePolygon(listener)
                    ? new Vector3f(listener.x(), points.get(0).y, listener.z())
                    : closestOnPolyline(listener, true);
        };
    }

    /**
     * Projiziert den Hörer auf die Quelle und berechnet Panning und Breite.
     *
     * @param listener Hörerposition
     * @param forward  Blickrichtung des Hörers
     * @param up       Aufwärtsvektor des Hörers
     * @return Projektion
     */
    public Projection project(Vector3fc listener, Vector3fc forward, Vector3fc up) {
        Vector3f p = closestPoint(listener);
        Vector3f dir = p.sub(listener, new Vector3f());
        double dist = dir.length();
        Vector3f right = forward.cross(up, new Vector3f());
        if (right.lengthSquared() < 1e-12f) {
            right.set(1f, 0f, 0f);
        } else {
            right.normalize();
        }
        double soft = Math.sqrt(dist * dist + (double) softness * softness);
        float pan = (float) Math.clamp(dir.dot(right) / soft, -1.0, 1.0);
        float spread = (float) (softness / soft);
        return new Projection(p, dist, pan, spread);
    }

    private boolean insidePolygon(Vector3fc q) {
        boolean inside = false;
        int n = points.size();
        for (int i = 0, j = n - 1; i < n; j = i++) {
            Vector3f a = points.get(i);
            Vector3f b = points.get(j);
            if ((a.z > q.z()) != (b.z > q.z())
                    && q.x() < (b.x - a.x) * (q.z() - a.z) / (b.z - a.z) + a.x) {
                inside = !inside;
            }
        }
        return inside;
    }

    private Vector3f closestOnPolyline(Vector3fc q, boolean closed) {
        Vector3f best = null;
        double bestDist = Double.POSITIVE_INFINITY;
        int n = points.size();
        int segments = closed ? n : n - 1;
        for (int i = 0; i < segments; i++) {
            Vector3f a = points.get(i);
            Vector3f b = points.get((i + 1) % n);
            Vector3f ab = b.sub(a, new Vector3f());
            float len2 = ab.lengthSquared();
            float t = len2 <= 0f ? 0f : Math.clamp(q.sub(a, new Vector3f()).dot(ab) / len2, 0f, 1f);
            Vector3f c = a.fma(t, ab, new Vector3f());
            double d = c.distanceSquared(q);
            if (d < bestDist) {
                bestDist = d;
                best = c;
            }
        }
        return best;
    }
}
