package de.swfdtf.graphics.stage3d;

import org.joml.Intersectionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Kollisionsformen der platzierten Objekte: Kaesten (um Y gedreht), senkrechte Zylinder oder Dreiecke.
 * Drehungen um X und Z bleiben bei Kaesten unberuecksichtigt.
 */
final class Stage3DColliders {

    /** Flaechen bekommen Dicke nach unten, damit nichts hindurchfaellt. */
    static final float PLANE_THICKNESS = 0.5f;
    private static final float WALKABLE_NORMAL_Y = 0.7f;

    /** Raster ueber die Dreiecke in der XZ-Ebene, damit Raummodelle nicht jedes Mal ganz durchsucht werden. */
    static final class Grid {
        private static final float CELL = 1;
        private static final int[] EMPTY = new int[0];
        private final Map<Long, int[]> cells = new HashMap<>();

        Grid(float[] t) {
            Map<Long, List<Integer>> filling = new HashMap<>();
            for (int i = 0; i + 8 < t.length; i += 9) {
                for (int x = cell(Math.min(t[i], Math.min(t[i + 3], t[i + 6])));
                        x <= cell(Math.max(t[i], Math.max(t[i + 3], t[i + 6]))); x++) {
                    for (int z = cell(Math.min(t[i + 2], Math.min(t[i + 5], t[i + 8])));
                            z <= cell(Math.max(t[i + 2], Math.max(t[i + 5], t[i + 8]))); z++) {
                        filling.computeIfAbsent(key(x, z), k -> new ArrayList<>()).add(i);
                    }
                }
            }
            filling.forEach((k, v) -> cells.put(k, v.stream().mapToInt(Integer::intValue).toArray()));
        }

        private static int cell(float v) {
            return (int) Math.floor(v / CELL);
        }

        private static long key(int x, int z) {
            return (long) x << 32 | z & 0xffffffffL;
        }

        /** Startindizes der Dreiecke nahe x/z; ein Dreieck kann mehrfach vorkommen. */
        int[] near(float x, float z, float radius) {
            int[] out = EMPTY;
            for (int cx = cell(x - radius); cx <= cell(x + radius); cx++) {
                for (int cz = cell(z - radius); cz <= cell(z + radius); cz++) {
                    int[] found = cells.get(key(cx, cz));
                    if (found != null) {
                        int size = out.length;
                        out = Arrays.copyOf(out, size + found.length);
                        System.arraycopy(found, 0, out, size, found.length);
                    }
                }
            }
            return out;
        }
    }

    /** Eine Form im Weltraum. */
    static final class Shape {
        final String id;
        boolean solid;
        boolean clickable;
        boolean dynamic;
        boolean round;
        float cx;
        float cz;
        float bottom;
        float top;
        float halfX;
        float halfZ;
        float cos = 1;
        float sin;
        /** Weltdreiecke oder {@code null}. */
        float[] triangles;
        Grid grid;
        float minX;
        float maxX;
        float minZ;
        float maxZ;

        Shape(String id) {
            this.id = id;
        }

        /** Kasten mit Mitte und Halbmassen; {@code yaw} in Grad. */
        void box(float x, float z, float y0, float y1, float hx, float hz, float yaw) {
            cx = x;
            cz = z;
            bottom = y0;
            top = y1;
            halfX = hx;
            halfZ = hz;
            double radians = Math.toRadians(yaw);
            cos = (float) StrictMath.cos(radians);
            sin = (float) StrictMath.sin(radians);
            float ex = Math.abs(cos) * hx + Math.abs(sin) * hz;
            float ez = Math.abs(sin) * hx + Math.abs(cos) * hz;
            minX = x - ex;
            maxX = x + ex;
            minZ = z - ez;
            maxZ = z + ez;
        }

        private void bounds() {
            minX = Float.MAX_VALUE;
            minZ = Float.MAX_VALUE;
            bottom = Float.MAX_VALUE;
            maxX = -Float.MAX_VALUE;
            maxZ = -Float.MAX_VALUE;
            top = -Float.MAX_VALUE;
            for (int i = 0; i < triangles.length; i += 3) {
                minX = Math.min(minX, triangles[i]);
                maxX = Math.max(maxX, triangles[i]);
                bottom = Math.min(bottom, triangles[i + 1]);
                top = Math.max(top, triangles[i + 1]);
                minZ = Math.min(minZ, triangles[i + 2]);
                maxZ = Math.max(maxZ, triangles[i + 2]);
            }
        }
    }

    private record Placed(float[] model, List<Float> transform, float[] world, Grid grid) {
    }

    private final Map<String, float[]> local = new HashMap<>();
    private final Map<String, Placed> placed = new HashMap<>();
    /** Ecken je Modell: kleinstes x, y, z, groesstes x, y, z. */
    private final Map<String, float[]> extents = new HashMap<>();
    private Stage3DMeshes meshes;

    void setMeshes(Stage3DMeshes source) {
        if (meshes != source) {
            meshes = source;
            local.clear();
            placed.clear();
            extents.clear();
        }
    }

    private float[] triangles(String path) {
        return local.computeIfAbsent(path, p -> meshes == null ? new float[0] : meshes.triangles(p));
    }

    /**
     * Formen aller sichtbaren Objekte ausser {@code skip}.
     *
     * @param stage Buehne
     * @param exact Dreiecke statt Kaesten fuer Modelle
     * @param skip  ausgelassene id (Spielfigur)
     * @return Formen in Einfuegereihenfolge
     */
    List<Shape> collect(Stage3D stage, boolean exact, String skip, String room) {
        return collect(stage, exact, skip, room, java.util.Set.of());
    }

    /** Wie oben; {@code extra} sind auch ohne {@code onclick} anklickbar. */
    List<Shape> collect(Stage3D stage, boolean exact, String skip, String room, java.util.Set<String> extra) {
        List<Shape> shapes = new ArrayList<>();
        for (Stage3D.Instance instance : stage.instances()) {
            if (instance.id().equals(skip)) {
                continue;
            }
            Shape shape = shape(stage, instance, exact || instance.id().equals(room), extra.contains(instance.id()));
            if (shape != null) {
                shapes.add(shape);
            }
        }
        return shapes;
    }

    /** Form eines Objekts oder {@code null}, wenn es weder blockiert noch anklickbar ist. */
    Shape shape(Stage3D stage, Stage3D.Instance instance, boolean exact) {
        return shape(stage, instance, exact, false);
    }

    private Shape shape(Stage3D stage, Stage3D.Instance instance, boolean exact, boolean extra) {
        Object3D object = stage.object(instance.object());
        float scale = object == null ? 0 : Math.abs(object.scale() * instance.scale());
        if (scale == 0 || !instance.visible()) {
            return null;
        }
        boolean clickable = extra || !object.onClickLabel().isEmpty();
        if (!object.solid() && !clickable) {
            return null;
        }
        Shape shape = new Shape(instance.id());
        shape.solid = object.solid();
        shape.clickable = clickable;
        shape.dynamic = object.dynamic();
        Vector3f p = instance.position();
        float yaw = instance.rotation().y;
        if (object.shape() == Object3D.Shape.MESH) {
            float[] model = triangles(object.meshPath());
            if (model.length >= 9) {
                if (exact) {
                    Placed world = placed(model, instance, scale);
                    shape.triangles = world.world();
                    shape.grid = world.grid();
                    shape.bounds();
                } else {
                    boxFromModel(shape, extents.computeIfAbsent(object.meshPath(), k -> extent(model)), p, yaw, scale);
                }
                return shape;
            }
        }
        float hx = object.sizeX() * scale / 2;
        float hz = object.sizeZ() * scale / 2;
        boolean plane = object.shape() == Object3D.Shape.PLANE;
        float y0 = plane ? p.y - PLANE_THICKNESS : p.y;
        float y1 = plane ? p.y : p.y + object.sizeY() * scale;
        boolean circular = object.shape() == Object3D.Shape.CYLINDER || object.shape() == Object3D.Shape.SPHERE
                || object.shape() == Object3D.Shape.BILLBOARD;
        shape.box(p.x, p.z, y0, y1, hx, circular ? hx : hz, yaw);
        shape.round = circular && !object.dynamic();
        return shape;
    }

    /** Weltdreiecke, nur bei geaenderter Lage neu gerechnet. */
    private Placed placed(float[] model, Stage3D.Instance instance, float scale) {
        Vector3f p = instance.position();
        Vector3f r = instance.rotation();
        List<Float> transform = List.of(p.x, p.y, p.z, r.x, r.y, r.z, scale);
        Placed known = placed.get(instance.id());
        if (known == null || known.model() != model || !known.transform().equals(transform)) {
            float[] world = world(model, instance, scale);
            known = new Placed(model, transform, world, new Grid(world));
            placed.put(instance.id(), known);
        }
        return known;
    }

    private static float[] extent(float[] model) {
        float[] e = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE,
            -Float.MAX_VALUE};
        for (int i = 0; i + 2 < model.length; i += 3) {
            for (int c = 0; c < 3; c++) {
                e[c] = Math.min(e[c], model[i + c]);
                e[c + 3] = Math.max(e[c + 3], model[i + c]);
            }
        }
        return e;
    }

    private static void boxFromModel(Shape shape, float[] e, Vector3f p, float yaw, float scale) {
        double radians = Math.toRadians(yaw);
        float cos = (float) StrictMath.cos(radians);
        float sin = (float) StrictMath.sin(radians);
        float mx = (e[0] + e[3]) / 2 * scale;
        float mz = (e[2] + e[5]) / 2 * scale;
        shape.box(p.x + cos * mx + sin * mz, p.z - sin * mx + cos * mz, p.y + e[1] * scale, p.y + e[4] * scale,
                (e[3] - e[0]) / 2 * scale, (e[5] - e[2]) / 2 * scale, yaw);
    }

    private static float[] world(float[] model, Stage3D.Instance instance, float scale) {
        Vector3f r = instance.rotation();
        float rx = (float) Math.toRadians(r.x);
        float ry = (float) Math.toRadians(r.y);
        float rz = (float) Math.toRadians(r.z);
        float[] out = new float[model.length];
        Vector3f v = new Vector3f();
        for (int i = 0; i + 2 < model.length; i += 3) {
            // Wie der Renderer: skalieren, um Z, X, Y drehen, verschieben. Ohne Matrix4f (Web-Build).
            v.set(model[i], model[i + 1], model[i + 2]).mul(scale).rotateZ(rz).rotateX(rx).rotateY(ry)
                    .add(instance.position());
            out[i] = v.x;
            out[i + 1] = v.y;
            out[i + 2] = v.z;
        }
        return out;
    }

    // ---- Figur ----

    /**
     * Schiebt einen stehenden Zylinder waagerecht aus allen festen Formen.
     *
     * @param pos    Fusspunkt, wird geaendert
     * @param radius Radius
     * @param low    unterste blockierende Hoehe (Stufen darunter werden bestiegen)
     * @param high   oberste blockierende Hoehe
     */
    static void pushOut(List<Shape> shapes, Vector3f pos, float radius, float low, float high) {
        for (int pass = 0; pass < 3; pass++) {
            boolean moved = false;
            for (Shape shape : shapes) {
                if (!shape.solid || shape.dynamic || shape.top <= low || shape.bottom >= high
                        || pos.x + radius <= shape.minX || pos.x - radius >= shape.maxX
                        || pos.z + radius <= shape.minZ || pos.z - radius >= shape.maxZ) {
                    continue;
                }
                moved |= shape.triangles == null ? pushFromSolid(shape, pos, radius)
                        : pushFromTriangles(shape, pos, radius, low, high);
            }
            if (!moved) {
                return;
            }
        }
    }

    private static boolean pushFromSolid(Shape shape, Vector3f pos, float radius) {
        float dx = pos.x - shape.cx;
        float dz = pos.z - shape.cz;
        if (shape.round) {
            float reach = radius + shape.halfX;
            float distance = (float) Math.sqrt(dx * dx + dz * dz);
            if (distance >= reach) {
                return false;
            }
            float ux = distance > 1e-6f ? dx / distance : 1;
            float uz = distance > 1e-6f ? dz / distance : 0;
            pos.x = shape.cx + ux * reach;
            pos.z = shape.cz + uz * reach;
            return true;
        }
        // In den Kastenraum drehen (Umkehrung der Y-Drehung).
        float lx = shape.cos * dx - shape.sin * dz;
        float lz = shape.sin * dx + shape.cos * dz;
        float nx = Math.max(-shape.halfX, Math.min(shape.halfX, lx));
        float nz = Math.max(-shape.halfZ, Math.min(shape.halfZ, lz));
        float ox = lx - nx;
        float oz = lz - nz;
        float squared = ox * ox + oz * oz;
        if (squared >= radius * radius) {
            return false;
        }
        if (squared > 1e-10f) {
            float distance = (float) Math.sqrt(squared);
            lx = nx + ox / distance * radius;
            lz = nz + oz / distance * radius;
        } else if (shape.halfX - Math.abs(lx) < shape.halfZ - Math.abs(lz)) {
            lx = Math.copySign(shape.halfX + radius, lx);
        } else {
            lz = Math.copySign(shape.halfZ + radius, lz);
        }
        pos.x = shape.cx + shape.cos * lx + shape.sin * lz;
        pos.z = shape.cz - shape.sin * lx + shape.cos * lz;
        return true;
    }

    private static boolean pushFromTriangles(Shape shape, Vector3f pos, float radius, float low, float high) {
        float[] t = shape.triangles;
        boolean moved = false;
        float[] polygon = new float[15];
        float[] clipped = new float[15];
        Vector3f normal = new Vector3f();
        for (int i : shape.grid.near(pos.x, pos.z, radius)) {
            if (apart(t, i, 0, pos.x, radius) || apart(t, i, 2, pos.z, radius)) {
                continue;
            }
            normal(t, i, normal);
            if (Math.abs(normal.y) >= WALKABLE_NORMAL_Y) {
                continue;
            }
            System.arraycopy(t, i, polygon, 0, 9);
            int count = clip(polygon, 3, clipped, low, 1);
            count = clip(clipped, count, polygon, high, -1);
            if (count == 0) {
                continue;
            }
            float best = Float.MAX_VALUE;
            float bx = 0;
            float bz = 0;
            for (int k = 0; k < count; k++) {
                float ax = polygon[k * 3];
                float az = polygon[k * 3 + 2];
                float ex = polygon[(k + 1) % count * 3] - ax;
                float ez = polygon[(k + 1) % count * 3 + 2] - az;
                float length = ex * ex + ez * ez;
                float s = length > 1e-12f ? Math.max(0, Math.min(1, ((pos.x - ax) * ex + (pos.z - az) * ez) / length))
                        : 0;
                float dx = pos.x - ax - ex * s;
                float dz = pos.z - az - ez * s;
                if (dx * dx + dz * dz < best) {
                    best = dx * dx + dz * dz;
                    bx = dx;
                    bz = dz;
                }
            }
            if (best >= radius * radius) {
                continue;
            }
            float distance = (float) Math.sqrt(best);
            float flat = (float) Math.sqrt(normal.x * normal.x + normal.z * normal.z);
            if (distance > 1e-5f) {
                float push = (radius - distance) / distance;
                pos.x += bx * push;
                pos.z += bz * push;
                moved = true;
            } else if (flat > 1e-5f) {
                pos.x += normal.x / flat * radius;
                pos.z += normal.z / flat * radius;
                moved = true;
            }
        }
        return moved;
    }

    /** Ob das Dreieck auf einer Achse ausser Reichweite liegt. */
    private static boolean apart(float[] t, int i, int axis, float centre, float radius) {
        float a = t[i + axis];
        float b = t[i + 3 + axis];
        float c = t[i + 6 + axis];
        return Math.min(a, Math.min(b, c)) >= centre + radius || Math.max(a, Math.max(b, c)) <= centre - radius;
    }

    /** Schneidet ein Polygon an der Ebene {@code y = limit}; {@code sign} +1 behaelt oben, -1 unten. */
    private static int clip(float[] in, int count, float[] out, float limit, int sign) {
        int size = 0;
        for (int k = 0; k < count; k++) {
            int a = k * 3;
            int b = (k + 1) % count * 3;
            float da = (in[a + 1] - limit) * sign;
            float db = (in[b + 1] - limit) * sign;
            if (da >= 0 && size < 5) {
                System.arraycopy(in, a, out, size++ * 3, 3);
            }
            if ((da > 0 && db < 0 || da < 0 && db > 0) && size < 5) {
                float s = da / (da - db);
                for (int c = 0; c < 3; c++) {
                    out[size * 3 + c] = in[a + c] + (in[b + c] - in[a + c]) * s;
                }
                size++;
            }
        }
        return size;
    }

    private static void normal(float[] t, int i, Vector3f out) {
        out.set(t[i + 3] - t[i], t[i + 4] - t[i + 1], t[i + 5] - t[i + 2])
                .cross(t[i + 6] - t[i], t[i + 7] - t[i + 1], t[i + 8] - t[i + 2]);
        if (out.lengthSquared() > 0) {
            out.normalize();
        }
    }

    /**
     * Hoechster Boden unter einer Kreisflaeche, der nicht ueber {@code limit} liegt.
     *
     * @return Hoehe oder {@link Float#NEGATIVE_INFINITY}
     */
    static float ground(List<Shape> shapes, float x, float z, float radius, float limit) {
        float best = Float.NEGATIVE_INFINITY;
        for (Shape shape : shapes) {
            if (!shape.solid || shape.bottom > limit || x + radius <= shape.minX || x - radius >= shape.maxX
                    || z + radius <= shape.minZ || z - radius >= shape.maxZ) {
                continue;
            }
            if (shape.triangles != null) {
                best = Math.max(best, triangleGround(shape, x, z, radius, limit));
            } else if (shape.top <= limit && shape.top > best && overlaps(shape, x, z, radius)) {
                best = shape.top;
            }
        }
        return best;
    }

    private static boolean overlaps(Shape shape, float x, float z, float radius) {
        float dx = x - shape.cx;
        float dz = z - shape.cz;
        if (shape.round) {
            return dx * dx + dz * dz < (radius + shape.halfX) * (radius + shape.halfX);
        }
        float lx = shape.cos * dx - shape.sin * dz;
        float lz = shape.sin * dx + shape.cos * dz;
        float ox = lx - Math.max(-shape.halfX, Math.min(shape.halfX, lx));
        float oz = lz - Math.max(-shape.halfZ, Math.min(shape.halfZ, lz));
        return ox * ox + oz * oz < radius * radius;
    }

    private static float triangleGround(Shape shape, float x, float z, float radius, float limit) {
        float[] t = shape.triangles;
        float best = Float.NEGATIVE_INFINITY;
        Vector3f normal = new Vector3f();
        float side = radius * 0.7f;
        float[] offsets = {0, 0, side, 0, -side, 0, 0, side, 0, -side};
        for (int i : shape.grid.near(x, z, side)) {
            if (apart(t, i, 0, x, radius) || apart(t, i, 2, z, radius)) {
                continue;
            }
            normal(t, i, normal);
            if (Math.abs(normal.y) < WALKABLE_NORMAL_Y) {
                continue;
            }
            for (int o = 0; o < offsets.length; o += 2) {
                float px = x + offsets[o];
                float pz = z + offsets[o + 1];
                if (inside(t, i, px, pz)) {
                    float y = t[i + 1] - (normal.x * (px - t[i]) + normal.z * (pz - t[i + 2])) / normal.y;
                    if (y <= limit) {
                        best = Math.max(best, y);
                    }
                }
            }
        }
        return best;
    }

    private static boolean inside(float[] t, int i, float x, float z) {
        float a = (t[i + 3] - t[i]) * (z - t[i + 2]) - (t[i + 5] - t[i + 2]) * (x - t[i]);
        float b = (t[i + 6] - t[i + 3]) * (z - t[i + 5]) - (t[i + 8] - t[i + 5]) * (x - t[i + 3]);
        float c = (t[i] - t[i + 6]) * (z - t[i + 8]) - (t[i + 2] - t[i + 8]) * (x - t[i + 6]);
        return a >= 0 && b >= 0 && c >= 0 || a <= 0 && b <= 0 && c <= 0;
    }

    // ---- Strahl ----

    /**
     * Abstand bis zum ersten Treffer. Zylinder und Kugeln zaehlen als Kasten.
     *
     * @param direction Einheitsvektor
     * @return Abstand oder {@link Float#POSITIVE_INFINITY}
     */
    static float ray(Shape shape, Vector3f origin, Vector3f direction) {
        if (shape.triangles != null) {
            float best = Float.POSITIVE_INFINITY;
            float[] t = shape.triangles;
            for (int i = 0; i + 8 < t.length; i += 9) {
                float hit = Intersectionf.intersectRayTriangle(origin.x, origin.y, origin.z, direction.x,
                        direction.y, direction.z, t[i], t[i + 1], t[i + 2], t[i + 3], t[i + 4], t[i + 5],
                        t[i + 6], t[i + 7], t[i + 8], 1e-6f);
                if (hit >= 0) {
                    best = Math.min(best, hit);
                }
            }
            return best;
        }
        float dx = origin.x - shape.cx;
        float dz = origin.z - shape.cz;
        float[] o = {shape.cos * dx - shape.sin * dz, origin.y, shape.sin * dx + shape.cos * dz};
        float[] d = {shape.cos * direction.x - shape.sin * direction.z, direction.y,
            shape.sin * direction.x + shape.cos * direction.z};
        float[] min = {-shape.halfX, shape.bottom, -shape.halfZ};
        float[] max = {shape.halfX, shape.top, shape.halfZ};
        float near = 0;
        float far = Float.POSITIVE_INFINITY;
        for (int i = 0; i < 3; i++) {
            if (Math.abs(d[i]) < 1e-8f) {
                if (o[i] < min[i] || o[i] > max[i]) {
                    return Float.POSITIVE_INFINITY;
                }
                continue;
            }
            float a = (min[i] - o[i]) / d[i];
            float b = (max[i] - o[i]) / d[i];
            near = Math.max(near, Math.min(a, b));
            far = Math.min(far, Math.max(a, b));
        }
        return near <= far ? near : Float.POSITIVE_INFINITY;
    }
}
