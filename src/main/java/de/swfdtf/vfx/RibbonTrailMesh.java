package de.swfdtf.vfx;

/**
 * Glatte Catmull-Rom-Dreiecksbänder für Ribbon- und Schwert-Schlitz-Spuren ({@code #1476}).
 *
 * <p>Die Mittellinie ist eine uniforme Catmull-Rom-Kurve durch die Kontrollpunkte, je Segment mit
 * {@code subdivisions} Teilstücken. Die Querschnitte stehen senkrecht zur analytischen Tangente und sind
 * konstant breit, bevor sie mit {@code taper} zum Ende hin schmaler werden. Jeder Querschnitt bildet ein
 * linkes und ein rechtes Vertex. Die Normale wird nie gemittelt oder gespiegelt, deshalb kreuzen sich die
 * Querschnitte nicht und es entstehen keine verdrehten Bow-Tie-Dreiecke, solange die Breite kleiner als der
 * Krümmungsradius ist. Die Texturkoordinaten sind {@code u} (Bogenlänge mal {@code uvStretch}) und
 * {@code v} (0 links, 1 rechts). Das Ergebnis ist ein Vertexarray mit vier Floats je Vertex {@code (x, y, u, v)}
 * und ein Indexarray mit zwei Dreiecken je Teilstück.</p>
 */
public final class RibbonTrailMesh {

    private final float[] vertices;
    private final int[] indices;

    private RibbonTrailMesh(float[] vertices, int[] indices) {
        this.vertices = vertices;
        this.indices = indices;
    }

    /**
     * Baut das Band aus Kontrollpunkten.
     *
     * @param controlPoints Kontrollpunkte als Paare {@code (x, y)}, mindestens zwei Punkte
     * @param width Breite am Anfang ({@code > 0})
     * @param taper Verjüngung bis zum Ende in {@code [0, 1)}; {@code 0} heißt konstant breit
     * @param uvStretch Dehnung der Textur je Längeneinheit ({@code > 0})
     * @param subdivisions Teilstücke je Kontrollsegment ({@code >= 1})
     * @return das Band
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public static RibbonTrailMesh build(float[] controlPoints, float width, float taper, float uvStretch,
                                        int subdivisions) {
        int count = controlPoints.length / 2;
        if (controlPoints.length % 2 != 0 || count < 2 || !(width > 0f) || !(taper >= 0f && taper < 1f)
                || !(uvStretch > 0f) || subdivisions < 1) {
            throw new IllegalArgumentException("Ungültige Ribbon-Parameter");
        }
        int spans = count - 1;
        int samples = spans * subdivisions + 1;
        float[] verts = new float[samples * 2 * 4];
        float arc = 0f;
        float lastX = 0f;
        float lastY = 0f;
        for (int s = 0; s < samples; s++) {
            int seg = Math.min(s / subdivisions, spans - 1);
            float t = (s - seg * (float) subdivisions) / subdivisions;
            float px = splineCoord(controlPoints, count, seg, t, 0);
            float py = splineCoord(controlPoints, count, seg, t, 1);
            float tx = splineTangent(controlPoints, count, seg, t, 0);
            float ty = splineTangent(controlPoints, count, seg, t, 1);
            float len = (float) Math.hypot(tx, ty);
            if (len == 0f) {
                tx = 1f;
                ty = 0f;
                len = 1f;
            }
            tx /= len;
            ty /= len;
            if (s > 0) {
                arc += (float) Math.hypot(px - lastX, py - lastY);
            }
            lastX = px;
            lastY = py;
            float halfWidth = 0.5f * width * (1f - taper * s / (float) (samples - 1));
            float nx = -ty * halfWidth;
            float ny = tx * halfWidth;
            int base = s * 8;
            verts[base] = px + nx;
            verts[base + 1] = py + ny;
            verts[base + 2] = arc * uvStretch;
            verts[base + 3] = 0f;
            verts[base + 4] = px - nx;
            verts[base + 5] = py - ny;
            verts[base + 6] = arc * uvStretch;
            verts[base + 7] = 1f;
        }
        int[] idx = new int[(samples - 1) * 6];
        for (int s = 0; s < samples - 1; s++) {
            int a = 2 * s;
            int o = s * 6;
            idx[o] = a;
            idx[o + 1] = a + 1;
            idx[o + 2] = a + 2;
            idx[o + 3] = a + 1;
            idx[o + 4] = a + 3;
            idx[o + 5] = a + 2;
        }
        return new RibbonTrailMesh(verts, idx);
    }

    /**
     * Liefert die Vertexdaten.
     *
     * @return Kopie des Arrays aus {@code (x, y, u, v)} je Vertex
     */
    public float[] vertices() {
        return vertices.clone();
    }

    /**
     * Liefert die Indexdaten.
     *
     * @return Kopie des Dreiecks-Indexarrays
     */
    public int[] indices() {
        return indices.clone();
    }

    private static float splineCoord(float[] p, int count, int seg, float t, int axis) {
        int i0 = Math.max(seg - 1, 0);
        int i1 = seg;
        int i2 = seg + 1;
        int i3 = Math.min(seg + 2, count - 1);
        float p0 = p[2 * i0 + axis];
        float p1 = p[2 * i1 + axis];
        float p2 = p[2 * i2 + axis];
        float p3 = p[2 * i3 + axis];
        float t2 = t * t;
        float t3 = t2 * t;
        return 0.5f * ((2f * p1) + (-p0 + p2) * t
                + (2f * p0 - 5f * p1 + 4f * p2 - p3) * t2
                + (-p0 + 3f * p1 - 3f * p2 + p3) * t3);
    }

    private static float splineTangent(float[] p, int count, int seg, float t, int axis) {
        int i0 = Math.max(seg - 1, 0);
        int i1 = seg;
        int i2 = seg + 1;
        int i3 = Math.min(seg + 2, count - 1);
        float p0 = p[2 * i0 + axis];
        float p1 = p[2 * i1 + axis];
        float p2 = p[2 * i2 + axis];
        float p3 = p[2 * i3 + axis];
        return 0.5f * ((-p0 + p2) + 2f * (2f * p0 - 5f * p1 + 4f * p2 - p3) * t
                + 3f * (-p0 + 3f * p1 - 3f * p2 + p3) * t * t);
    }
}
