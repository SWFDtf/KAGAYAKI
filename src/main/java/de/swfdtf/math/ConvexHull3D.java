package de.swfdtf.math;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Minimale konvexe Hülle einer 3D-Punktmenge nach dem inkrementellen Verfahren ({@code #1747}).
 *
 * <p>Ausgehend von einem Tetraeder werden Punkte außerhalb der Hülle eingefügt: Sichtbare Flächen werden entfernt und
 * die Horizontkanten mit dem neuen Punkt verbunden. Alle Dreiecke sind nach außen orientiert (Rechte-Hand-Regel).
 * Die Laufzeit ist quadratisch in der Punktzahl, passend für Requisitenmodelle und Testdaten.</p>
 */
public final class ConvexHull3D {

    private static final double RELATIVE_EPSILON = 1e-12;

    private final Vec3[] points;
    private final List<int[]> faces;

    private ConvexHull3D(Vec3[] points, List<int[]> faces) {
        this.points = points;
        this.faces = faces;
    }

    /**
     * Berechnet die konvexe Hülle.
     *
     * @param input Punktmenge, mindestens vier nicht komplanare Punkte
     * @return Hülle mit nach außen orientierten Dreiecken
     * @throws IllegalArgumentException bei weniger als vier Punkten oder wenn alle Punkte in einer Ebene liegen
     */
    public static ConvexHull3D of(Vec3[] input) {
        if (input.length < 4) {
            throw new IllegalArgumentException("Mindestens vier Punkte erforderlich");
        }
        double scale = 0.0;
        for (Vec3 p : input) {
            scale = Math.max(scale, p.length());
        }
        double eps = RELATIVE_EPSILON * Math.max(1.0, scale);
        int[] seed = initialTetrahedron(input, eps);
        List<int[]> faces = new ArrayList<>();
        addFace(faces, input, seed[0], seed[1], seed[2], seed[3]);
        addFace(faces, input, seed[0], seed[1], seed[3], seed[2]);
        addFace(faces, input, seed[0], seed[2], seed[3], seed[1]);
        addFace(faces, input, seed[1], seed[3], seed[2], seed[0]);
        for (int i = 0; i < input.length; i++) {
            insert(faces, input, i, eps);
        }
        return new ConvexHull3D(input.clone(), faces);
    }

    /**
     * Liefert die Dreiecke der Hülle als Indexdreiergruppen in der Eingabereihenfolge.
     *
     * @return Kopie der Dreiecksliste, jedes Dreieck nach außen orientiert
     */
    public List<int[]> faces() {
        List<int[]> copy = new ArrayList<>(faces.size());
        for (int[] f : faces) {
            copy.add(f.clone());
        }
        return copy;
    }

    /**
     * Anzahl der Eckpunkte der Hülle (nur Punkte, die auf der Hülle liegen).
     *
     * @return Eckenzahl
     */
    public int vertexCount() {
        Set<Integer> used = new HashSet<>();
        for (int[] f : faces) {
            used.add(f[0]);
            used.add(f[1]);
            used.add(f[2]);
        }
        return used.size();
    }

    /**
     * Anzahl der Kanten der Hülle; jede Kante gehört zu genau zwei Dreiecken.
     *
     * @return Kantenzahl
     */
    public int edgeCount() {
        return faces.size() * 3 / 2;
    }

    /**
     * Prüft, ob ein Punkt in der Hülle liegt (innen oder auf dem Rand, bis auf Toleranz).
     *
     * @param p   Prüfpunkt
     * @param tol nichtnegative Toleranz in Längeneinheiten
     * @return {@code true}, wenn der Punkt innerhalb aller Flächenebenen liegt
     */
    public boolean contains(Vec3 p, double tol) {
        for (int[] f : faces) {
            Vec3 n = normal(points, f);
            if (p.sub(points[f[0]]).dot(n) > tol * n.length()) {
                return false;
            }
        }
        return true;
    }

    /**
     * Gesamtfläche der Hülle.
     *
     * @return Summe der Dreiecksflächen
     */
    public double surfaceArea() {
        double sum = 0.0;
        for (int[] f : faces) {
            sum += 0.5 * normal(points, f).length();
        }
        return sum;
    }

    /**
     * Liefert die Eckpunkte der Hülle in Eingabereihenfolge.
     *
     * @param faceIndex Index eines Dreiecks
     * @return Kopien der drei Eckpunkte des Dreiecks
     */
    public Vec3[] triangle(int faceIndex) {
        int[] f = faces.get(faceIndex);
        return new Vec3[] {points[f[0]], points[f[1]], points[f[2]]};
    }

    /**
     * Liefert die Anzahl der Dreiecke.
     *
     * @return Flächenzahl
     */
    public int faceCount() {
        return faces.size();
    }

    static Vec3 normal(Vec3[] pts, int[] f) {
        return pts[f[1]].sub(pts[f[0]]).cross(pts[f[2]].sub(pts[f[0]]));
    }

    private static int[] initialTetrahedron(Vec3[] pts, double eps) {
        int i0 = 0;
        int i1 = -1;
        for (int i = 1; i < pts.length && i1 < 0; i++) {
            if (pts[i].sub(pts[i0]).length() > eps) {
                i1 = i;
            }
        }
        int i2 = -1;
        for (int i = 0; i < pts.length && i2 < 0 && i1 >= 0; i++) {
            if (pts[i1].sub(pts[i0]).cross(pts[i].sub(pts[i0])).length() > eps) {
                i2 = i;
            }
        }
        int i3 = -1;
        for (int i = 0; i < pts.length && i3 < 0 && i2 >= 0; i++) {
            double vol = pts[i1].sub(pts[i0]).cross(pts[i2].sub(pts[i0])).dot(pts[i].sub(pts[i0]));
            if (Math.abs(vol) > eps) {
                i3 = i;
            }
        }
        if (i3 < 0) {
            throw new IllegalArgumentException("Punkte liegen in einer Ebene");
        }
        return new int[] {i0, i1, i2, i3};
    }

    private static void addFace(List<int[]> faces, Vec3[] pts, int a, int b, int c, int opposite) {
        int[] f = {a, b, c};
        if (normal(pts, f).dot(pts[opposite].sub(pts[a])) > 0.0) {
            f = new int[] {a, c, b};
        }
        faces.add(f);
    }

    private static void insert(List<int[]> faces, Vec3[] pts, int p, double eps) {
        List<int[]> visible = new ArrayList<>();
        for (int[] f : faces) {
            Vec3 n = normal(pts, f);
            if (pts[p].sub(pts[f[0]]).dot(n) > eps * n.length()) {
                visible.add(f);
            }
        }
        if (visible.isEmpty()) {
            return;
        }
        Set<Long> visibleEdges = new HashSet<>();
        for (int[] f : visible) {
            for (int e = 0; e < 3; e++) {
                visibleEdges.add(key(f[e], f[(e + 1) % 3]));
            }
        }
        faces.removeIf(f -> visible.stream().anyMatch(v -> v == f));
        for (int[] f : visible) {
            for (int e = 0; e < 3; e++) {
                int a = f[e];
                int b = f[(e + 1) % 3];
                if (!visibleEdges.contains(key(b, a))) {
                    faces.add(new int[] {a, b, p});
                }
            }
        }
    }

    private static long key(int a, int b) {
        return ((long) a << 32) | (b & 0xFFFFFFFFL);
    }
}
