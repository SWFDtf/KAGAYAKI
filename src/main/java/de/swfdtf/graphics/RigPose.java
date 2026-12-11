package de.swfdtf.graphics;

import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Paketinterne Arbeitspose für die IK-/Retargeting-Klassen ({@code #4834}–{@code #4837}): lokale TRS-Werte plus
 * Vorwärtskinematik im Modellraum. Setzt gleichförmige Skalierung je Bone voraus (es zählt {@code SX}).
 */
final class RigPose {

    private static final int F = PoseBuffer.FLOATS_PER_BONE;
    /** Anteil der Kettenlänge, ab dem ein Ziel als außer Reichweite gilt. */
    private static final float MAX_REACH = 0.99999f;

    final SkeletonAsset skeleton;
    final float[] local;
    final Quaternionf[] rotation;
    final Vector3f[] position;
    private final float[] scale;

    RigPose(SkeletonAsset skeleton) {
        this.skeleton = skeleton;
        int n = skeleton.boneCount();
        this.local = skeleton.bindLocalPose();
        this.rotation = new Quaternionf[n];
        this.position = new Vector3f[n];
        this.scale = new float[n];
        for (int i = 0; i < n; i++) {
            rotation[i] = new Quaternionf();
            position[i] = new Vector3f();
        }
        update();
    }

    static int require(SkeletonAsset skeleton, String bone) {
        int i = skeleton.indexOf(bone);
        if (i < 0) {
            throw new IllegalArgumentException("Unbekannter Bone: " + bone);
        }
        return i;
    }

    void load(PoseBuffer pose, int poseIndex) {
        pose.readPose(poseIndex, local, 0);
        update();
    }

    /** Schreibt ausschließlich die Rotationskanäle zurück; Translationen und Skalierungen bleiben bitgleich. */
    void storeRotations(PoseBuffer pose, int poseIndex) {
        for (int b = 0; b < skeleton.boneCount(); b++) {
            for (int ch = PoseBuffer.QX; ch <= PoseBuffer.QW; ch++) {
                pose.set(ch, poseIndex, b, local[b * F + ch]);
            }
        }
    }

    void update() {
        for (int b = 0; b < skeleton.boneCount(); b++) {
            int o = b * F;
            int p = skeleton.parent(b);
            position[b].set(local[o], local[o + 1], local[o + 2]);
            localRotation(b, rotation[b]);
            scale[b] = local[o + PoseBuffer.SX];
            if (p >= 0) {
                position[b].mul(scale[p]).rotate(rotation[p]).add(position[p]);
                rotation[b].premul(rotation[p]);
                scale[b] *= scale[p];
            }
        }
    }

    Quaternionf localRotation(int bone, Quaternionf out) {
        int o = bone * F;
        return out.set(local[o + 3], local[o + 4], local[o + 5], local[o + 6]);
    }

    void setLocalRotation(int bone, Quaternionf q) {
        int o = bone * F;
        local[o + 3] = q.x;
        local[o + 4] = q.y;
        local[o + 5] = q.z;
        local[o + 6] = q.w;
    }

    void setWorldRotation(int bone, Quaternionf world) {
        int p = skeleton.parent(bone);
        Quaternionf q = new Quaternionf(world);
        if (p >= 0) {
            q.premul(new Quaternionf(rotation[p]).conjugate());
        }
        setLocalRotation(bone, q.normalize());
        update();
    }

    void rotateWorld(int bone, Quaternionf delta) {
        setWorldRotation(bone, new Quaternionf(delta).mul(rotation[bone]));
    }

    void setWorldPosition(int bone, Vector3f world) {
        int p = skeleton.parent(bone);
        Vector3f t = new Vector3f(world);
        if (p >= 0) {
            t.sub(position[p]).rotate(new Quaternionf(rotation[p]).conjugate()).div(scale[p]);
        }
        local[bone * F] = t.x;
        local[bone * F + 1] = t.y;
        local[bone * F + 2] = t.z;
        update();
    }

    /** Begrenzt die lokale Rotation auf {@code maxAngle} Radiant Abstand zu {@code reference}. */
    void clampRotation(int bone, Quaternionf reference, float maxAngle) {
        Quaternionf delta = new Quaternionf(reference).conjugate().mul(localRotation(bone, new Quaternionf()));
        float angle = angle(delta);
        if (angle > maxAngle) {
            Quaternionf limited = new Quaternionf().slerp(delta, maxAngle / angle);
            setLocalRotation(bone, new Quaternionf(reference).mul(limited).normalize());
            update();
        }
    }

    /** Drehwinkel eines Quaternions in {@code [0, π]}. */
    static float angle(Quaternionf q) {
        double v = Math.sqrt((double) q.x * q.x + (double) q.y * q.y + (double) q.z * q.z);
        return (float) (2.0 * Math.atan2(v, Math.abs(q.w)));
    }

    float chainLength(int root, int mid, int end) {
        return position[root].distance(position[mid]) + position[mid].distance(position[end]);
    }

    /**
     * Wie weit {@code root} abgesenkt werden muss, damit die Kette {@code target} erreicht (0, wenn erreichbar
     * oder auch durch Absenken nicht erreichbar).
     */
    float dropNeeded(int root, int mid, int end, Vector3f target) {
        float reach = chainLength(root, mid, end) * MAX_REACH;
        Vector3f r = position[root];
        float dx = r.x - target.x;
        float dz = r.z - target.z;
        float horizontal = dx * dx + dz * dz;
        if (r.distance(target) <= reach || horizontal >= reach * reach) {
            return 0f;
        }
        return Math.max(0f, r.y - target.y - (float) Math.sqrt(reach * reach - horizontal));
    }

    /**
     * Analytische Zwei-Gelenk-IK (Kosinussatz): dreht {@code root} und {@code mid} so, dass {@code end} das Ziel
     * erreicht und {@code mid} in der Ebene zum Pole-Punkt liegt.
     */
    void solveTwoBone(int root, int mid, int end, Vector3f target, Vector3f pole) {
        float a = position[root].distance(position[mid]);
        float b = position[mid].distance(position[end]);
        Vector3f dir = new Vector3f(target).sub(position[root]);
        float raw = dir.length();
        if (a < 1e-6f || b < 1e-6f || raw < 1e-6f) {
            return;
        }
        dir.div(raw);
        float d = Math.max(Math.abs(a - b), Math.min(raw, a + b));
        Vector3f normal = new Vector3f(pole).sub(position[root]);
        normal.sub(new Vector3f(dir).mul(normal.dot(dir)));
        if (normal.lengthSquared() < 1e-10f) {
            normal.set(Math.abs(dir.x) < 0.9f ? 1f : 0f, Math.abs(dir.x) < 0.9f ? 0f : 1f, 0f);
            normal.sub(new Vector3f(dir).mul(normal.dot(dir)));
        }
        normal.normalize();
        double cos = Math.max(-1.0, Math.min(1.0, ((double) a * a + (double) d * d - (double) b * b) / (2.0 * a * d)));
        float sin = (float) Math.sqrt(1.0 - cos * cos);
        Vector3f newMid = new Vector3f(dir).mul(a * (float) cos).add(normal.mul(a * sin)).add(position[root]);
        Vector3f newEnd = new Vector3f(dir).mul(d).add(position[root]);
        aim(root, mid, newMid);
        aim(mid, end, newEnd);
    }

    private void aim(int joint, int child, Vector3f wanted) {
        Vector3f from = new Vector3f(position[child]).sub(position[joint]).normalize();
        Vector3f to = new Vector3f(wanted).sub(position[joint]).normalize();
        rotateWorld(joint, new Quaternionf().rotationTo(from, to));
    }
}
