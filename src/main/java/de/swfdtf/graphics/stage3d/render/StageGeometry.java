package de.swfdtf.graphics.stage3d.render;

import de.swfdtf.graphics.stage3d.Object3D;

import java.util.ArrayList;
import java.util.List;

/**
 * Grundformen mit Fusspunkt im Ursprung. Vertex: Lage, Normale, UV. UVs sind in Metern (v nach unten), damit die
 * Textur unabhaengig von der Groesse gleich gross kachelt. Aussenseiten sind gegen den Uhrzeigersinn.
 */
final class StageGeometry {

    /** Gleitkommawerte je Vertex. */
    static final int STRIDE = 8;
    private static final int SEGMENTS = 32;
    private static final int RINGS = 16;

    /** Netzdaten vor dem Hochladen. */
    record Data(float[] vertices, int[] indices) {
    }

    private final List<float[]> vertices = new ArrayList<>();
    private final List<Integer> indices = new ArrayList<>();

    private StageGeometry() {
    }

    static Data of(Object3D.Shape shape, float x, float y, float z) {
        StageGeometry g = new StageGeometry();
        float hx = x / 2;
        float hz = z / 2;
        switch (shape) {
            case PLANE -> g.face(-hx, 0, hz, x, 0, 0, 0, 0, -z, 0, 1, 0);
            case SPHERE -> g.sphere(hx, y / 2);
            case BILLBOARD -> g.billboard(hx, y);
            case CYLINDER -> g.cylinder(hx, y);
            default -> {
                g.face(-hx, 0, hz, x, 0, 0, 0, y, 0, 0, 0, 1);
                g.face(hx, 0, -hz, -x, 0, 0, 0, y, 0, 0, 0, -1);
                g.face(hx, 0, hz, 0, 0, -z, 0, y, 0, 1, 0, 0);
                g.face(-hx, 0, -hz, 0, 0, z, 0, y, 0, -1, 0, 0);
                g.face(-hx, y, hz, x, 0, 0, 0, 0, -z, 0, 1, 0);
                g.face(-hx, 0, -hz, x, 0, 0, 0, 0, z, 0, -1, 0);
            }
        }
        return g.data();
    }

    /** Das ganze Bild einmal (UV 0..1); Normale nach oben, damit die Sonne es unabhaengig vom Blick gleich trifft. */
    private void billboard(float hx, float height) {
        int a = vertex(-hx, 0, 0, 0, 1, 0, 0, 1);
        int b = vertex(hx, 0, 0, 0, 1, 0, 1, 1);
        int c = vertex(hx, height, 0, 0, 1, 0, 1, 0);
        int d = vertex(-hx, height, 0, 0, 1, 0, 0, 0);
        triangle(a, b, c);
        triangle(a, c, d);
    }

    /** Rechteck ab der linken unteren Ecke mit Kanten {@code u} (rechts) und {@code v} (oben). */
    private void face(float px, float py, float pz, float ux, float uy, float uz, float vx, float vy, float vz,
                      float nx, float ny, float nz) {
        float width = (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
        float height = (float) Math.sqrt(vx * vx + vy * vy + vz * vz);
        int a = vertex(px, py, pz, nx, ny, nz, 0, height);
        int b = vertex(px + ux, py + uy, pz + uz, nx, ny, nz, width, height);
        int c = vertex(px + ux + vx, py + uy + vy, pz + uz + vz, nx, ny, nz, width, 0);
        int d = vertex(px + vx, py + vy, pz + vz, nx, ny, nz, 0, 0);
        triangle(a, b, c);
        triangle(a, c, d);
    }

    private void sphere(float radius, float halfHeight) {
        for (int ring = 0; ring <= RINGS; ring++) {
            double polar = Math.PI * ring / RINGS;
            float sin = (float) Math.sin(polar);
            float cos = (float) Math.cos(polar);
            for (int segment = 0; segment <= SEGMENTS; segment++) {
                double angle = 2 * Math.PI * segment / SEGMENTS;
                float x = sin * (float) Math.sin(angle);
                float z = sin * (float) Math.cos(angle);
                // Normale des Ellipsoids: durch die Halbachsen geteilt.
                float nx = x / radius;
                float ny = cos / halfHeight;
                float nz = z / radius;
                float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                vertex(x * radius, halfHeight + cos * halfHeight, z * radius, nx / length, ny / length, nz / length,
                        (float) angle * radius, (float) polar * halfHeight);
            }
        }
        for (int ring = 0; ring < RINGS; ring++) {
            for (int segment = 0; segment < SEGMENTS; segment++) {
                int a = ring * (SEGMENTS + 1) + segment;
                int b = a + SEGMENTS + 1;
                triangle(a, b, b + 1);
                triangle(a, b + 1, a + 1);
            }
        }
    }

    private void cylinder(float radius, float height) {
        for (int segment = 0; segment <= SEGMENTS; segment++) {
            double angle = 2 * Math.PI * segment / SEGMENTS;
            float x = (float) Math.sin(angle);
            float z = (float) Math.cos(angle);
            vertex(x * radius, height, z * radius, x, 0, z, (float) angle * radius, 0);
            vertex(x * radius, 0, z * radius, x, 0, z, (float) angle * radius, height);
        }
        for (int segment = 0; segment < SEGMENTS; segment++) {
            int a = segment * 2;
            triangle(a, a + 1, a + 3);
            triangle(a, a + 3, a + 2);
        }
        cap(radius, height, 1);
        cap(radius, 0, -1);
    }

    private void cap(float radius, float y, float normal) {
        int centre = vertex(0, y, 0, 0, normal, 0, 0, 0);
        for (int segment = 0; segment <= SEGMENTS; segment++) {
            double angle = 2 * Math.PI * segment / SEGMENTS;
            float x = (float) Math.sin(angle) * radius;
            float z = (float) Math.cos(angle) * radius;
            vertex(x, y, z, 0, normal, 0, x, z);
        }
        for (int segment = 0; segment < SEGMENTS; segment++) {
            int a = centre + 1 + segment;
            if (normal > 0) {
                triangle(centre, a, a + 1);
            } else {
                triangle(centre, a + 1, a);
            }
        }
    }

    private int vertex(float x, float y, float z, float nx, float ny, float nz, float u, float v) {
        vertices.add(new float[] {x, y, z, nx, ny, nz, u, v});
        return vertices.size() - 1;
    }

    private void triangle(int a, int b, int c) {
        indices.add(a);
        indices.add(b);
        indices.add(c);
    }

    private Data data() {
        float[] flat = new float[vertices.size() * STRIDE];
        for (int i = 0; i < vertices.size(); i++) {
            System.arraycopy(vertices.get(i), 0, flat, i * STRIDE, STRIDE);
        }
        return new Data(flat, indices.stream().mapToInt(Integer::intValue).toArray());
    }
}
