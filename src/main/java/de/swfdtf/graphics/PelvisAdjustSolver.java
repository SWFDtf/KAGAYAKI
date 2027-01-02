package de.swfdtf.graphics;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Objects;

/**
 * Körperneigung und Hüftausgleich auf Hängen ({@code #4862}).
 *
 * <p>Senkt das Becken auf den tieferen Fuß ab (mit kleiner Beuge-Reserve, damit die Knie unter einem konfigurierbaren
 * Maximalwinkel, Standard {@code 172°}, bleiben), neigt den Oberkörper bergauf und platziert beide Füße per
 * analytischer Zwei-Gelenk-IK ({@link RigPose}) exakt auf dem Hang.</p>
 *
 * <p>Nicht thread-sicher (nutzt eine interne {@link RigPose}).</p>
 */
public final class PelvisAdjustSolver {

    private final RigPose rig;
    private final int hips;
    private final int spine;
    private final int upLegL;
    private final int legL;
    private final int footL;
    private final int upLegR;
    private final int legR;
    private final int footR;
    private final float cosMaxKnee;
    private final float slopeLeanFactor;

    /**
     * Ergebnis des Hangausgleichs.
     *
     * @param pelvisDrop Absenkung des Beckens in Metern (&ge; 0)
     * @param spineTiltRad Oberkörper-Neigung bergauf in Radiant
     * @param leftKneeAngleDeg Innenwinkel des linken Knies in Grad
     * @param rightKneeAngleDeg Innenwinkel des rechten Knies in Grad
     */
    public record Result(float pelvisDrop, float spineTiltRad, float leftKneeAngleDeg, float rightKneeAngleDeg) {
    }

    /**
     * Erzeugt einen Solver mit Standardwerten ({@code maxKneeAngleDeg = 172°}, {@code slopeLeanFactor = 0.5}).
     *
     * @param skeleton Skelett
     * @param hips Hüft-/Becken-Bone
     * @param spine unterer Wirbelsäulen-Bone
     * @param upLegL linker Oberschenkel
     * @param legL linker Unterschenkel
     * @param footL linker Fuß
     * @param upLegR rechter Oberschenkel
     * @param legR rechter Unterschenkel
     * @param footR rechter Fuß
     */
    public PelvisAdjustSolver(SkeletonAsset skeleton, String hips, String spine,
                              String upLegL, String legL, String footL,
                              String upLegR, String legR, String footR) {
        this(skeleton, hips, spine, upLegL, legL, footL, upLegR, legR, footR, 172f, 0.5f);
    }

    /**
     * Erzeugt einen konfigurierbaren Hangausgleich-Solver.
     *
     * @param skeleton Skelett
     * @param hips Hüft-/Becken-Bone
     * @param spine unterer Wirbelsäulen-Bone
     * @param upLegL linker Oberschenkel
     * @param legL linker Unterschenkel
     * @param footL linker Fuß
     * @param upLegR rechter Oberschenkel
     * @param legR rechter Unterschenkel
     * @param footR rechter Fuß
     * @param maxKneeAngleDeg maximaler Knie-Innenwinkel in Grad (in {@code (90, 179]})
     * @param slopeLeanFactor Anteil der Hangneigung, um den der Oberkörper bergauf geneigt wird
     * @throws IllegalArgumentException bei ungültigen Parametern oder unbekannten Bones
     */
    public PelvisAdjustSolver(SkeletonAsset skeleton, String hips, String spine,
                              String upLegL, String legL, String footL,
                              String upLegR, String legR, String footR,
                              float maxKneeAngleDeg, float slopeLeanFactor) {
        Objects.requireNonNull(skeleton, "skeleton");
        if (!(maxKneeAngleDeg > 90f && maxKneeAngleDeg <= 179f)) {
            throw new IllegalArgumentException("maxKneeAngleDeg muss in (90, 179] liegen");
        }
        this.rig = new RigPose(skeleton);
        this.hips = RigPose.require(skeleton, hips);
        this.spine = RigPose.require(skeleton, spine);
        this.upLegL = RigPose.require(skeleton, upLegL);
        this.legL = RigPose.require(skeleton, legL);
        this.footL = RigPose.require(skeleton, footL);
        this.upLegR = RigPose.require(skeleton, upLegR);
        this.legR = RigPose.require(skeleton, legR);
        this.footR = RigPose.require(skeleton, footR);
        this.cosMaxKnee = (float) Math.cos(Math.toRadians(maxKneeAngleDeg));
        this.slopeLeanFactor = slopeLeanFactor;
    }

    /**
     * Passt Becken, Oberkörperneigung und beide Beine in-place an die Hanghöhen an.
     *
     * @param pose Pose-Puffer (wird verändert)
     * @param poseIndex Pose-Index
     * @param leftGroundY Bodenhöhe unter dem linken Fuß
     * @param rightGroundY Bodenhöhe unter dem rechten Fuß
     * @param slopeAngleRad Hangwinkel in Radiant (positiv = ansteigend in {@code +Z})
     * @return berechnete Absenkung, Neigung und Knie-Innenwinkel
     */
    public Result solve(PoseBuffer pose, int poseIndex, float leftGroundY, float rightGroundY, float slopeAngleRad) {
        Objects.requireNonNull(pose, "pose");
        rig.load(pose, poseIndex);

        Vector3f targetL = new Vector3f(rig.position[footL].x, leftGroundY, rig.position[footL].z);
        Vector3f targetR = new Vector3f(rig.position[footR].x, rightGroundY, rig.position[footR].z);
        Vector3f poleL = new Vector3f(rig.position[upLegL].x, rig.position[legL].y, rig.position[upLegL].z + 0.5f);
        Vector3f poleR = new Vector3f(rig.position[upLegR].x, rig.position[legR].y, rig.position[upLegR].z + 0.5f);

        float dropL = dropForMaxKnee(upLegL, legL, footL, targetL);
        float dropR = dropForMaxKnee(upLegR, legR, footR, targetR);
        float drop = Math.max(dropL, dropR);

        if (drop > 0f) {
            Vector3f hipPos = new Vector3f(rig.position[hips]);
            hipPos.y -= drop;
            rig.setWorldPosition(hips, hipPos);
            poleL.y -= drop;
            poleR.y -= drop;
        }

        float tilt = slopeAngleRad * slopeLeanFactor;
        if (Math.abs(tilt) > 1e-6f) {
            // Positive X-Rotation neigt den Oberkörper (+Y) in Richtung +Z (bergauf)
            rig.rotateWorld(spine, new Quaternionf().rotateX(tilt));
        }

        rig.solveTwoBone(upLegL, legL, footL, targetL, poleL);
        rig.solveTwoBone(upLegR, legR, footR, targetR, poleR);

        rig.storeRotations(pose, poseIndex);
        if (drop > 0f) {
            int ho = hips * PoseBuffer.FLOATS_PER_BONE;
            pose.set(PoseBuffer.TX, poseIndex, hips, rig.local[ho + PoseBuffer.TX]);
            pose.set(PoseBuffer.TY, poseIndex, hips, rig.local[ho + PoseBuffer.TY]);
            pose.set(PoseBuffer.TZ, poseIndex, hips, rig.local[ho + PoseBuffer.TZ]);
        }

        float kneeL = kneeAngleDeg(upLegL, legL, footL);
        float kneeR = kneeAngleDeg(upLegR, legR, footR);
        return new Result(drop, tilt, kneeL, kneeR);
    }

    /** Berechnet die nötige Beckenabsenkung, sodass der Knie-Innenwinkel &le; maxKneeAngleDeg bleibt. */
    private float dropForMaxKnee(int root, int mid, int end, Vector3f target) {
        float a = rig.position[root].distance(rig.position[mid]);
        float b = rig.position[mid].distance(rig.position[end]);
        float maxDist = (float) Math.sqrt(Math.max(1e-6f, a * a + b * b - 2f * a * b * cosMaxKnee));
        Vector3f r = rig.position[root];
        float dx = r.x - target.x;
        float dz = r.z - target.z;
        float horizSq = dx * dx + dz * dz;
        if (horizSq >= maxDist * maxDist) {
            return Math.max(0f, r.y - target.y);
        }
        float maxDy = (float) Math.sqrt(maxDist * maxDist - horizSq);
        return Math.max(0f, (r.y - target.y) - maxDy);
    }

    private float kneeAngleDeg(int root, int mid, int end) {
        Vector3f v1 = new Vector3f(rig.position[root]).sub(rig.position[mid]).normalize();
        Vector3f v2 = new Vector3f(rig.position[end]).sub(rig.position[mid]).normalize();
        float dot = Math.max(-1f, Math.min(1f, v1.dot(v2)));
        return (float) Math.toDegrees(Math.acos(dot));
    }
}
