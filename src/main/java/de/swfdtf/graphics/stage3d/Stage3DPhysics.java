package de.swfdtf.graphics.stage3d;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Einfache deterministische Physik fuer {@code dynamic}-Objekte: Schwerkraft, Fallen, Stossen und Stapeln von
 * Kisten und Kugeln. Koerper verschieben sich nur, sie kippen und rollen nicht; Gelenke gibt es nicht.
 */
final class Stage3DPhysics {

    static final float GRAVITY = 9.81f;
    /** Gewicht der Figur beim Schieben. */
    private static final float PLAYER_MASS = 70;
    private static final float FRICTION = 8;
    private static final float FALL_LIMIT = -50;
    private static final int PASSES = 4;

    /** Ein bewegter Koerper; {@code last} erkennt Verschiebungen durch das Skript. */
    static final class Body {
        final Vector3f velocity = new Vector3f();
        final Vector3f last = new Vector3f(Float.NaN);
        private Stage3D.Instance instance;
        private Vector3f position;
        private boolean sphere;
        private float halfX;
        private float halfZ;
        private float height;
        private float mass;
        private boolean supported;
    }

    final Map<String, Body> bodies = new LinkedHashMap<>();

    void clear() {
        bodies.clear();
    }

    /**
     * Ein fester Zeitschritt.
     *
     * @param stage   Buehne
     * @param statics feste Formen
     * @param moving  Formen der {@code dynamic}-Objekte
     */
    void step(Stage3D stage, List<Stage3DColliders.Shape> statics, List<Stage3DColliders.Shape> moving, float dt) {
        List<Body> active = new ArrayList<>(moving.size());
        boolean groundless = statics.stream().noneMatch(s -> s.solid);
        for (Stage3DColliders.Shape shape : moving) {
            Stage3D.Instance instance = stage.instance(shape.id);
            Body body = bodies.computeIfAbsent(shape.id, id -> new Body());
            body.instance = instance;
            body.position = instance.position();
            body.sphere = stage.object(instance.object()).shape() == Object3D.Shape.SPHERE;
            body.halfX = (shape.maxX - shape.minX) / 2;
            body.halfZ = (shape.maxZ - shape.minZ) / 2;
            body.height = shape.top - shape.bottom;
            body.mass = Math.max(0.01f, stage.object(instance.object()).mass());
            body.supported = false;
            if (!body.position.equals(body.last)) {
                body.velocity.zero();
            }
            active.add(body);
        }
        for (Body body : active) {
            if (body.position.y < FALL_LIMIT) {
                body.velocity.zero();
                continue;
            }
            float before = body.position.y;
            body.velocity.y -= GRAVITY * dt;
            body.position.fma(dt, body.velocity);
            againstStatics(body, statics, before, groundless);
        }
        for (int pass = 0; pass < PASSES; pass++) {
            List<Body> sorted = new ArrayList<>(active);
            sorted.sort(Comparator.comparingDouble(b -> b.position.y));
            for (int i = 1; i < sorted.size(); i++) {
                for (int k = 0; k < i; k++) {
                    between(sorted.get(i), sorted.get(k));
                }
            }
        }
        float damping = Math.max(0, 1 - FRICTION * dt);
        for (Body body : active) {
            if (body.supported) {
                body.velocity.x *= damping;
                body.velocity.z *= damping;
            }
            body.last.set(body.position);
        }
    }

    private static void againstStatics(Body body, List<Stage3DColliders.Shape> statics, float before,
                                       boolean groundless) {
        float radius = Math.min(body.halfX, body.halfZ);
        Vector3f p = body.position;
        float floor = groundless ? 0
                : Stage3DColliders.ground(statics, p.x, p.z, radius * 0.9f, Math.max(before, p.y) + 0.02f);
        if (p.y <= floor) {
            p.y = floor;
            body.velocity.y = 0;
            body.supported = true;
        }
        float x = p.x;
        float z = p.z;
        Stage3DColliders.pushOut(statics, p, radius, p.y + 0.02f, p.y + body.height);
        if (p.x != x) {
            body.velocity.x = 0;
        }
        if (p.z != z) {
            body.velocity.z = 0;
        }
    }

    /** Trennt zwei Koerper; {@code upper} liegt nicht tiefer als {@code lower}. */
    private static void between(Body upper, Body lower) {
        Vector3f normal = new Vector3f();
        float depth = contact(upper, lower, normal);
        if (depth <= 0) {
            return;
        }
        if (normal.y > 0.7f) {
            // Stapel: nur der obere weicht, sonst sackt der Turm ein.
            upper.position.fma(depth, normal);
            if (upper.velocity.y < lower.velocity.y) {
                upper.velocity.y = lower.velocity.y;
            }
            upper.supported = true;
            return;
        }
        float total = upper.mass + lower.mass;
        upper.position.fma(depth * lower.mass / total, normal);
        lower.position.fma(-depth * upper.mass / total, normal);
        float a = upper.velocity.dot(normal);
        float b = lower.velocity.dot(normal);
        if (a - b < 0) {
            float common = (a * upper.mass + b * lower.mass) / total;
            upper.velocity.fma(common - a, normal);
            lower.velocity.fma(common - b, normal);
        }
    }

    /** Eindringtiefe; {@code normal} zeigt von {@code b} nach {@code a}. */
    private static float contact(Body a, Body b, Vector3f normal) {
        if (a.sphere && b.sphere) {
            normal.set(a.position).add(0, a.halfX, 0).sub(b.position).sub(0, b.halfX, 0);
            float distance = normal.length();
            if (distance < 1e-5f) {
                normal.set(0, 1, 0);
            } else {
                normal.div(distance);
            }
            return a.halfX + b.halfX - distance;
        }
        if (a.sphere || b.sphere) {
            Body ball = a.sphere ? a : b;
            Body box = a.sphere ? b : a;
            float cy = ball.position.y + ball.halfX;
            float nx = clamp(ball.position.x, box.position.x - box.halfX, box.position.x + box.halfX);
            float ny = clamp(cy, box.position.y, box.position.y + box.height);
            float nz = clamp(ball.position.z, box.position.z - box.halfZ, box.position.z + box.halfZ);
            normal.set(ball.position.x - nx, cy - ny, ball.position.z - nz);
            float distance = normal.length();
            if (distance > 1e-5f) {
                normal.div(distance);
                if (ball == b) {
                    normal.negate();
                }
                return ball.halfX - distance;
            }
        }
        float x = a.halfX + b.halfX - Math.abs(a.position.x - b.position.x);
        float y = Math.min(a.position.y + a.height, b.position.y + b.height) - Math.max(a.position.y, b.position.y);
        float z = a.halfZ + b.halfZ - Math.abs(a.position.z - b.position.z);
        if (x <= 1e-5f || y <= 1e-5f || z <= 1e-5f) {
            return 0;
        }
        if (y <= x && y <= z) {
            normal.set(0, a.position.y * 2 + a.height >= b.position.y * 2 + b.height ? 1 : -1, 0);
            return y;
        }
        if (x <= z) {
            normal.set(a.position.x >= b.position.x ? 1 : -1, 0, 0);
            return x;
        }
        normal.set(0, 0, a.position.z >= b.position.z ? 1 : -1);
        return z;
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    /**
     * Die Figur schiebt Koerper vor sich her; schwere halten sie auf.
     *
     * @param pos    Fusspunkt der Figur, wird bei schweren Koerpern geaendert
     * @param radius Radius der Figur
     */
    void push(List<Stage3DColliders.Shape> moving, Vector3f pos, float radius, float step, float height,
              float speed) {
        for (Stage3DColliders.Shape shape : moving) {
            Body body = bodies.get(shape.id);
            if (body == null || body.position == null) {
                continue;
            }
            Vector3f p = body.position;
            if (p.y + body.height <= pos.y + step || p.y >= pos.y + height) {
                continue;
            }
            float dx = p.x - pos.x;
            float dz = p.z - pos.z;
            float nx = dx - clamp(dx, -body.halfX, body.halfX);
            float nz = dz - clamp(dz, -body.halfZ, body.halfZ);
            float distance = (float) Math.sqrt(nx * nx + nz * nz);
            if (distance >= radius) {
                continue;
            }
            if (distance < 1e-5f) {
                nx = dx;
                nz = dz;
                float length = (float) Math.sqrt(nx * nx + nz * nz);
                nx = length > 1e-5f ? nx / length : 1;
                nz = length > 1e-5f ? nz / length : 0;
            } else {
                nx /= distance;
                nz /= distance;
            }
            float depth = radius - distance;
            float share = PLAYER_MASS / (PLAYER_MASS + body.mass);
            p.x += nx * depth * share;
            p.z += nz * depth * share;
            pos.x -= nx * depth * (1 - share);
            pos.z -= nz * depth * (1 - share);
            body.velocity.x = nx * speed * share;
            body.velocity.z = nz * speed * share;
            body.last.set(p);
        }
    }
}
