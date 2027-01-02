package de.swfdtf.graphics;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Objects;

/**
 * Additive Impulsantwort für prozedurale Treffer-Reaktionen ({@code #4860}).
 *
 * <p>Speichert je Bone eine gedämpfte Drehfederschwingung (Achse-Winkel-Auslenkung {@code theta} und
 * Winkelgeschwindigkeit {@code omega} im Modellraum). Ein Treffer berechnet das Drehmoment physikalisch über das
 * Kreuzprodukt {@code r × impulse} vom Gelenk zum Trefferpunkt, verteilt es auf Wunsch auf den getroffenen Bone
 * und dessen Elternkette und klingt anschließend glatt auf null ab. Nicht thread-sicher.</p>
 */
public final class HitReactionLayer {

    private static final float MAX_SUBSTEP = 1f / 240f;

    private final SkeletonAsset skeleton;
    private final RigPose rig;
    private final int boneCount;
    private final Vector3f[] theta;
    private final Vector3f[] omega;
    private final float stiffness;
    private final float damping;
    private final float maxAngleRad;

    private final Quaternionf deltaQuat = new Quaternionf();
    private final Quaternionf worldQuat = new Quaternionf();

    /**
     * Erzeugt eine Treffer-Schicht mit Standard-Federwerten ({@code stiffness = 120}, kritische Dämpfung,
     * Maximalwinkel {@code 45°}).
     *
     * @param skeleton Skelett
     */
    public HitReactionLayer(SkeletonAsset skeleton) {
        this(skeleton, 120f, (float) (2.0 * Math.sqrt(120.0)), (float) Math.toRadians(45.0));
    }

    /**
     * Erzeugt eine Treffer-Schicht mit konfigurierbaren Federparametern.
     *
     * @param skeleton Skelett
     * @param stiffness Federsteifigkeit (&gt; 0)
     * @param damping Dämpfung (&ge; 0)
     * @param maxAngleRad maximal erlaubter Auslenkungswinkel je Bone in Radiant (&gt; 0)
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public HitReactionLayer(SkeletonAsset skeleton, float stiffness, float damping, float maxAngleRad) {
        this.skeleton = Objects.requireNonNull(skeleton, "skeleton");
        if (!(stiffness > 0f) || !(damping >= 0f) || !(maxAngleRad > 0f)) {
            throw new IllegalArgumentException("stiffness > 0, damping >= 0 und maxAngleRad > 0 erforderlich");
        }
        this.rig = new RigPose(skeleton);
        this.boneCount = skeleton.boneCount();
        this.theta = new Vector3f[boneCount];
        this.omega = new Vector3f[boneCount];
        for (int b = 0; b < boneCount; b++) {
            theta[b] = new Vector3f();
            omega[b] = new Vector3f();
        }
        this.stiffness = stiffness;
        this.damping = damping;
        this.maxAngleRad = maxAngleRad;
    }

    /**
     * Fügt einem Bone einen Trefferimpuls anhand einer Basispose hinzu und verteilt ihn entlang der Elternkette.
     *
     * <p>Das Drehmoment ergibt sich aus {@code (hitWorldPos - jointWorldPos) × impulse}. Je weiter der
     * Trefferpunkt vom Gelenk entfernt ist und je stärker der Impuls, desto größer fällt die Drehbewegung aus.</p>
     *
     * @param basePose aktuelle Pose zur Berechnung der Gelenk- und Trefferpositionen
     * @param poseIndex Pose-Index in {@code basePose}
     * @param hitBone Index des getroffenen Bones
     * @param impulseX Impuls X im Modellraum
     * @param impulseY Impuls Y im Modellraum
     * @param impulseZ Impuls Z im Modellraum
     * @param chainDepth Anzahl der übergeordneten Gelenke (inkl. {@code hitBone}), die anteilig reagieren (&ge; 1)
     * @param falloff Gewichtsabfall je Stufe nach oben in {@code (0, 1]}
     * @throws IllegalArgumentException bei ungültigem {@code chainDepth} oder {@code falloff}
     */
    public void addHit(PoseBuffer basePose, int poseIndex, int hitBone,
                       float impulseX, float impulseY, float impulseZ,
                       int chainDepth, float falloff) {
        Objects.requireNonNull(basePose, "basePose");
        if (chainDepth < 1 || !(falloff > 0f && falloff <= 1f)) {
            throw new IllegalArgumentException("chainDepth >= 1 und falloff in (0, 1] erforderlich");
        }
        rig.load(basePose, poseIndex);
        Vector3f hitPos = new Vector3f(rig.position[hitBone]);
        Vector3f impulse = new Vector3f(impulseX, impulseY, impulseZ);
        Vector3f lever = new Vector3f();
        Vector3f torque = new Vector3f();

        int current = hitBone;
        float weight = 1f;
        for (int i = 0; i < chainDepth && current >= 0; i++) {
            lever.set(hitPos).sub(rig.position[current]);
            lever.cross(impulse, torque);
            omega[current].fma(weight, torque);
            current = skeleton.parent(current);
            weight *= falloff;
        }
    }

    /**
     * Fügt einem einzelnen Bone direkt einen Drehimpuls (Achse × Stärke) im Modellraum hinzu.
     *
     * @param bone Bone-Index
     * @param angularImpulseX Drehimpuls X in rad/s
     * @param angularImpulseY Drehimpuls Y in rad/s
     * @param angularImpulseZ Drehimpuls Z in rad/s
     */
    public void addAngularImpulse(int bone, float angularImpulseX, float angularImpulseY, float angularImpulseZ) {
        omega[bone].add(angularImpulseX, angularImpulseY, angularImpulseZ);
    }

    /**
     * Simuliert alle Federn um {@code dt} Sekunden weiter (mit Substepping für Stabilität).
     *
     * @param dt Zeitschritt in Sekunden (&ge; 0)
     */
    public void update(float dt) {
        if (!(dt > 0f)) {
            return;
        }
        int substeps = Math.max(1, (int) Math.ceil(dt / MAX_SUBSTEP));
        float h = dt / substeps;
        for (int s = 0; s < substeps; s++) {
            for (int b = 0; b < boneCount; b++) {
                Vector3f t = theta[b];
                Vector3f w = omega[b];
                if (t.lengthSquared() < 1e-12f && w.lengthSquared() < 1e-12f) {
                    t.zero();
                    w.zero();
                    continue;
                }
                w.x += (-stiffness * t.x - damping * w.x) * h;
                w.y += (-stiffness * t.y - damping * w.y) * h;
                w.z += (-stiffness * t.z - damping * w.z) * h;
                t.fma(h, w);
                float len = t.length();
                if (len > maxAngleRad) {
                    t.mul(maxAngleRad / len);
                }
            }
        }
    }

    /**
     * Addiert die aktuellen Feder-Auslenkungen in-place auf die übergebene Pose.
     *
     * @param pose Pose-Puffer (wird in-place verändert)
     * @param poseIndex Pose-Index
     */
    public void apply(PoseBuffer pose, int poseIndex) {
        Objects.requireNonNull(pose, "pose");
        boolean anyActive = false;
        for (int b = 0; b < boneCount; b++) {
            if (theta[b].lengthSquared() > 1e-12f) {
                anyActive = true;
                break;
            }
        }
        if (!anyActive) {
            return;
        }
        rig.load(pose, poseIndex);
        for (int b = 0; b < boneCount; b++) {
            Vector3f t = theta[b];
            float angle = t.length();
            if (angle <= 1e-6f) {
                continue;
            }
            float half = 0.5f * angle;
            float sHalf = (float) Math.sin(half) / angle;
            deltaQuat.set(t.x * sHalf, t.y * sHalf, t.z * sHalf, (float) Math.cos(half));
            worldQuat.set(deltaQuat).mul(rig.rotation[b]);
            rig.setWorldRotation(b, worldQuat);
        }
        rig.storeRotations(pose, poseIndex);
    }

    /**
     * Liefert die aktuelle Auslenkung eines Bones in Radiant (Achse-Winkel-Vektor im Modellraum).
     *
     * @param bone Bone-Index
     * @return Kopie des Auslenkungsvektors
     */
    public Vector3f deflection(int bone) {
        return new Vector3f(theta[bone]);
    }

    /**
     * Prüft, ob mindestens ein Bone noch spürbar schwingt.
     *
     * @return {@code true}, solange eine Auslenkung oder Geschwindigkeit aktiv ist
     */
    public boolean isActive() {
        for (int b = 0; b < boneCount; b++) {
            if (theta[b].lengthSquared() > 1e-8f || omega[b].lengthSquared() > 1e-6f) {
                return true;
            }
        }
        return false;
    }

    /**
     * Setzt alle Feder-Auslenkungen und Geschwindigkeiten auf null zurück.
     */
    public void reset() {
        for (int b = 0; b < boneCount; b++) {
            theta[b].zero();
            omega[b].zero();
        }
    }

    /**
     * Liefert das Skelett.
     *
     * @return Skelett
     */
    public SkeletonAsset skeleton() {
        return skeleton;
    }
}
