package de.swfdtf.physics;

import de.swfdtf.math.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Geschlossene konvexe Hüllfläche in Half-Edge-Darstellung ({@code #3647}).
 *
 * <p>Jede Fläche ist ein (ggf. durch Epsilon-Coplanar-Merging vergrößertes) konvexes Polygon mit gegen den
 * Uhrzeigersinn (von außen gesehen) geordneten Ecken. Jede Kante besteht aus zwei gerichteten Half-Edges
 * ({@code twin}); {@code next} verkettet die Half-Edges einer Fläche zyklisch.</p>
 */
public final class HullMesh {

    private final Vec3[] vertices;
    private final int[] origin;
    private final int[] next;
    private final int[] twin;
    private final int[] face;
    private final int[] faceEdge;
    private final Vec3[] faceNormal;
    private final double[] faceOffset;

    /**
     * Baut die Half-Edge-Struktur aus Polygon-Flächen.
     *
     * @param vertices Eckpunkte
     * @param loops    Flächen als Eckenindex-Schleifen (gegen den Uhrzeigersinn von außen)
     * @param normals  Flächennormalen (Einheitslänge, nach außen)
     * @param offsets  Ebenenabstände {@code n·p} je Fläche
     */
    HullMesh(Vec3[] vertices, int[][] loops, Vec3[] normals, double[] offsets) {
        this.vertices = vertices;
        int edges = 0;
        for (int[] loop : loops) {
            edges += loop.length;
        }
        origin = new int[edges];
        next = new int[edges];
        twin = new int[edges];
        face = new int[edges];
        faceEdge = new int[loops.length];
        faceNormal = normals;
        faceOffset = offsets;
        Map<Long, Integer> byEnds = new HashMap<>(edges * 2);
        int h = 0;
        for (int f = 0; f < loops.length; f++) {
            int[] loop = loops[f];
            faceEdge[f] = h;
            for (int i = 0; i < loop.length; i++) {
                origin[h] = loop[i];
                next[h] = h - i + (i + 1) % loop.length;
                face[h] = f;
                byEnds.put(key(loop[i], loop[(i + 1) % loop.length]), h);
                h++;
            }
        }
        for (int e = 0; e < edges; e++) {
            Integer t = byEnds.get(key(origin[next[e]], origin[e]));
            twin[e] = t == null ? -1 : t;
        }
    }

    private static long key(int from, int to) {
        return ((long) from << 32) | (to & 0xFFFF_FFFFL);
    }

    /**
     * Anzahl der Ecken.
     *
     * @return Eckenzahl {@code V}
     */
    public int vertexCount() {
        return vertices.length;
    }

    /**
     * Anzahl der (ungerichteten) Kanten.
     *
     * @return Kantenzahl {@code E}
     */
    public int edgeCount() {
        return origin.length / 2;
    }

    /**
     * Anzahl der Flächen.
     *
     * @return Flächenzahl {@code F}
     */
    public int faceCount() {
        return faceEdge.length;
    }

    /**
     * Anzahl der gerichteten Half-Edges ({@code 2·E}, wenn die Hülle geschlossen ist).
     *
     * @return Half-Edge-Zahl
     */
    public int halfEdgeCount() {
        return origin.length;
    }

    /**
     * Eckpunkt.
     *
     * @param index Eckenindex
     * @return Position
     */
    public Vec3 vertex(int index) {
        return vertices[index];
    }

    /**
     * Alle Eckpunkte.
     *
     * @return unveränderliche Liste
     */
    public List<Vec3> vertices() {
        return List.of(vertices);
    }

    /**
     * Startecke einer Half-Edge.
     *
     * @param halfEdge Half-Edge-Index
     * @return Eckenindex
     */
    public int origin(int halfEdge) {
        return origin[halfEdge];
    }

    /**
     * Nächste Half-Edge derselben Fläche.
     *
     * @param halfEdge Half-Edge-Index
     * @return Index der Nachfolger-Half-Edge
     */
    public int next(int halfEdge) {
        return next[halfEdge];
    }

    /**
     * Gegenläufige Half-Edge der Nachbarfläche.
     *
     * @param halfEdge Half-Edge-Index
     * @return Index oder {@code -1}, wenn die Kante offen ist
     */
    public int twin(int halfEdge) {
        return twin[halfEdge];
    }

    /**
     * Fläche einer Half-Edge.
     *
     * @param halfEdge Half-Edge-Index
     * @return Flächenindex
     */
    public int face(int halfEdge) {
        return face[halfEdge];
    }

    /**
     * Eine Half-Edge der Fläche.
     *
     * @param face Flächenindex
     * @return Half-Edge-Index
     */
    public int faceEdge(int face) {
        return faceEdge[face];
    }

    /**
     * Nach außen zeigende Flächennormale.
     *
     * @param face Flächenindex
     * @return Einheitsnormale
     */
    public Vec3 faceNormal(int face) {
        return faceNormal[face];
    }

    /**
     * Ebenenabstand {@code n·p} der Fläche.
     *
     * @param face Flächenindex
     * @return Abstand vom Ursprung
     */
    public double faceOffset(int face) {
        return faceOffset[face];
    }

    /**
     * Eckenindizes einer Fläche in Umlaufreihenfolge.
     *
     * @param face Flächenindex
     * @return Eckenindizes
     */
    public int[] faceVertices(int face) {
        int start = faceEdge[face];
        int count = 1;
        for (int e = next[start]; e != start; e = next[e]) {
            count++;
        }
        int[] out = new int[count];
        int e = start;
        for (int i = 0; i < count; i++) {
            out[i] = origin[e];
            e = next[e];
        }
        return out;
    }

    /**
     * Euler-Charakteristik {@code V - E + F} (2 für eine geschlossene Kugel-Topologie).
     *
     * @return {@code V - E + F}
     */
    public int eulerCharacteristic() {
        return vertexCount() - edgeCount() + faceCount();
    }

    /**
     * Prüft die Half-Edge-Topologie: jede Half-Edge hat eine Zwillingskante, deren Zwilling sie selbst ist und die
     * in entgegengesetzter Richtung dieselben Ecken verbindet.
     *
     * @return {@code true}, wenn die Hülle geschlossen und konsistent ist
     */
    public boolean isClosed() {
        for (int e = 0; e < origin.length; e++) {
            int t = twin[e];
            if (t < 0 || twin[t] != e || origin[t] != origin[next[e]] || origin[next[t]] != origin[e]) {
                return false;
            }
        }
        return origin.length % 2 == 0;
    }

    /**
     * Prüft die Konvexität: Alle Ecken liegen hinter oder auf jeder Flächenebene.
     *
     * @param tolerance erlaubte Überschreitung in Metern
     * @return {@code true}, wenn die Hülle konvex ist
     */
    public boolean isConvex(double tolerance) {
        for (int f = 0; f < faceEdge.length; f++) {
            Vec3 n = faceNormal[f];
            double off = faceOffset[f];
            for (Vec3 v : vertices) {
                if (n.dot(v) - off > tolerance) {
                    return false;
                }
            }
        }
        return true;
    }
}
