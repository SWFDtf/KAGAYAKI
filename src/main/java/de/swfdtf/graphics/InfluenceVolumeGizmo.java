package de.swfdtf.graphics;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Gizmo mit Kanten-Griffen für Decal-, Probe- und Portal-Volumen ({@code #1685}).
 *
 * <p>Das Volumen ist ein orientierter Quader (Mitte, Rotation, halbe Ausdehnungen) mit Falloff-Hülle. Eine
 * Portal-Ebene ist ein Quader mit Ausdehnung {@code 0} in Z. Wird eine Kante gezogen, ändern sich nur die zwei
 * Ausdehnungen quer zur Kante, symmetrisch um die Mitte: Die Position bleibt unverändert.</p>
 */
public final class InfluenceVolumeGizmo {

    /**
     * Kanten-Griff.
     *
     * @param axis Achse der Kante (0 = X, 1 = Y, 2 = Z)
     * @param signA Vorzeichen auf der ersten Querachse
     * @param signB Vorzeichen auf der zweiten Querachse
     */
    public record Edge(int axis, int signA, int signB) {
    }

    private final Vector3f center;
    private final Quaternionf rotation;
    private final Vector3f extents;
    private final float falloff;

    /**
     * Erzeugt das Gizmo.
     *
     * @param center Mitte (Probe-Position)
     * @param rotation Orientierung
     * @param extents halbe Ausdehnungen
     * @param falloff Breite der Falloff-Hülle
     */
    public InfluenceVolumeGizmo(Vector3f center, Quaternionf rotation, Vector3f extents, float falloff) {
        this.center = new Vector3f(center);
        this.rotation = new Quaternionf(rotation);
        this.extents = new Vector3f(extents);
        this.falloff = falloff;
    }

    /**
     * Liefert: Mitte des Volumens.
     *
     * @return Mitte des Volumens
     */
    public Vector3f center() {
        return new Vector3f(center);
    }

    /**
     * Liefert: halbe Ausdehnungen.
     *
     * @return halbe Ausdehnungen
     */
    public Vector3f extents() {
        return new Vector3f(extents);
    }

    /**
     * Liefert: alle zwölf Kanten.
     *
     * @return alle zwölf Kanten
     */
    public static List<Edge> edges() {
        List<Edge> edges = new ArrayList<>(12);
        for (int axis = 0; axis < 3; axis++) {
            for (int a = -1; a <= 1; a += 2) {
                for (int b = -1; b <= 1; b += 2) {
                    edges.add(new Edge(axis, a, b));
                }
            }
        }
        return edges;
    }

    /**
     * Endpunkte einer Kante in Weltkoordinaten.
     *
     * @param edge Kante
     * @param hull {@code true} für die Falloff-Hülle
     * @return Anfang und Ende
     */
    public Vector3f[] edgeSegment(Edge edge, boolean hull) {
        Vector3f[] result = new Vector3f[2];
        float grow = hull ? falloff : 0f;
        for (int i = 0; i < 2; i++) {
            Vector3f p = new Vector3f();
            p.setComponent(edge.axis(), (i == 0 ? -1 : 1) * (extents.get(edge.axis()) + grow));
            int a = (edge.axis() + 1) % 3;
            int b = (edge.axis() + 2) % 3;
            p.setComponent(a, edge.signA() * (extents.get(a) + grow));
            p.setComponent(b, edge.signB() * (extents.get(b) + grow));
            result[i] = rotation.transform(p).add(center);
        }
        return result;
    }

    /**
     * Wählt die Kante, die dem Strahl am nächsten liegt.
     *
     * @param origin Strahlursprung
     * @param direction Strahlrichtung
     * @param tolerance größter erlaubter Abstand
     * @return Kante oder {@code null}
     */
    public Edge pick(Vector3f origin, Vector3f direction, float tolerance) {
        Vector3f dir = new Vector3f(direction).normalize();
        Edge best = null;
        float bestDistance = tolerance;
        for (Edge edge : edges()) {
            Vector3f[] s = edgeSegment(edge, false);
            Vector3f along = new Vector3f(s[1]).sub(s[0]);
            Vector3f w = new Vector3f(s[0]).sub(origin);
            float b = along.dot(dir);
            float denom = along.lengthSquared() - b * b;
            float t = denom < 1e-9f ? 0f : Math.clamp((b * dir.dot(w) - along.dot(w)) / denom, 0f, 1f);
            Vector3f point = new Vector3f(along).mul(t).add(s[0]);
            float ray = Math.max(0f, new Vector3f(point).sub(origin).dot(dir));
            float distance = point.distance(new Vector3f(dir).mul(ray).add(origin));
            if (distance <= bestDistance) {
                bestDistance = distance;
                best = edge;
            }
        }
        return best;
    }

    /**
     * Zieht eine Kante auf den Punkt unter dem Mauszeiger.
     *
     * @param edge gezogene Kante
     * @param worldPoint Zielpunkt in Weltkoordinaten
     */
    public void drag(Edge edge, Vector3f worldPoint) {
        Vector3f local = rotation.transformInverse(new Vector3f(worldPoint).sub(center));
        int a = (edge.axis() + 1) % 3;
        int b = (edge.axis() + 2) % 3;
        if (extents.get(a) > 0f) {
            extents.setComponent(a, Math.max(0.01f, edge.signA() * local.get(a)));
        }
        if (extents.get(b) > 0f) {
            extents.setComponent(b, Math.max(0.01f, edge.signB() * local.get(b)));
        }
    }

    /**
     * Linien der Falloff-Vorschau (je Kante Anfang und Ende).
     *
     * @return 24 Punkte der Hülle
     */
    public List<Vector3f> falloffPreview() {
        List<Vector3f> lines = new ArrayList<>(24);
        for (Edge edge : edges()) {
            lines.addAll(List.of(edgeSegment(edge, true)));
        }
        return lines;
    }
}
