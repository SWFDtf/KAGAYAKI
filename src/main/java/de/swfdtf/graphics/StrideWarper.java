package de.swfdtf.graphics;

import org.joml.Vector3f;

import java.util.Objects;

/**
 * Orientierungs- und Stride-Warping für Zweibeiner ({@code #4855}).
 *
 * <p>Skaliert die horizontale Schrittauslenkung beider Füße relativ zur Hüftprojektion gemäß dem Verhältnis aus
 * tatsächlicher Laufgeschwindigkeit und Clip-Geschwindigkeit und richtet die Schrittachse bei Bedarf auf die
 * gewünschte Bewegungsrichtung aus. Standfüße werden über analytische Zwei-Gelenk-IK ({@link RigPose}) auf dem
 * gewarpten Bodenpunkt gehalten; falls die vergrößerte Schrittweite die Beinreichweite überschreitet, wird das
 * Becken passend abgesenkt.</p>
 *
 * <p>Nicht thread-sicher (nutzt eine interne {@link RigPose}).</p>
 */
public final class StrideWarper {

    private static final float MIN_CLIP_SPEED = 1e-4f;
    private static final float MAX_STRIDE_SCALE = 2.5f;

    private final RigPose rig;
    private final int hips;
    private final int upLegL;
    private final int legL;
    private final int footL;
    private final int upLegR;
    private final int legR;
    private final int footR;
    private final float stanceHeightThreshold;

    /**
     * Erzeugt einen Stride-Warper mit Standard-Standfußschwelle ({@code 0.08 m}).
     *
     * @param skeleton Skelett
     * @param hips Hüft-/Becken-Bone
     * @param upLegL linker Oberschenkel
     * @param legL linker Unterschenkel
     * @param footL linker Fuß
     * @param upLegR rechter Oberschenkel
     * @param legR rechter Unterschenkel
     * @param footR rechter Fuß
     * @throws IllegalArgumentException bei unbekannten Bone-Namen
     */
    public StrideWarper(SkeletonAsset skeleton, String hips, String upLegL, String legL, String footL,
                        String upLegR, String legR, String footR) {
        this(skeleton, hips, upLegL, legL, footL, upLegR, legR, footR, 0.08f);
    }

    /**
     * Erzeugt einen Stride-Warper mit konfigurierbarer Standfußschwelle.
     *
     * @param skeleton Skelett
     * @param hips Hüft-/Becken-Bone
     * @param upLegL linker Oberschenkel
     * @param legL linker Unterschenkel
     * @param footL linker Fuß
     * @param upLegR rechter Oberschenkel
     * @param legR rechter Unterschenkel
     * @param footR rechter Fuß
     * @param stanceHeightThreshold Höhe über dem Boden in Metern, bis zu der ein Fuß als Standfuß gilt
     * @throws IllegalArgumentException bei unbekannten Bone-Namen oder negativer Schwelle
     */
    public StrideWarper(SkeletonAsset skeleton, String hips, String upLegL, String legL, String footL,
                        String upLegR, String legR, String footR, float stanceHeightThreshold) {
        Objects.requireNonNull(skeleton, "skeleton");
        if (stanceHeightThreshold < 0f) {
            throw new IllegalArgumentException("stanceHeightThreshold muss >= 0 sein");
        }
        this.rig = new RigPose(skeleton);
        this.hips = RigPose.require(skeleton, hips);
        this.upLegL = RigPose.require(skeleton, upLegL);
        this.legL = RigPose.require(skeleton, legL);
        this.footL = RigPose.require(skeleton, footL);
        this.upLegR = RigPose.require(skeleton, upLegR);
        this.legR = RigPose.require(skeleton, legR);
        this.footR = RigPose.require(skeleton, footR);
        this.stanceHeightThreshold = stanceHeightThreshold;
    }

    /**
     * Passt Schrittweite und Laufrichtung einer abgetasteten Pose in-place an.
     *
     * <p>Die Schrittauslenkung entlang der horizontalen Clip-Richtung {@code (clipDirX, clipDirZ)} wird mit
     * {@code actualSpeed / clipSpeed} skaliert und auf die gewünschte Laufrichtung
     * {@code (moveDirX, moveDirZ)} gedreht (Orientierungs-Warping). Die seitliche Spurbreite bleibt erhalten.</p>
     *
     * @param pose Pose-Puffer (wird in-place verändert)
     * @param poseIndex Index der Pose
     * @param clipSpeed Geschwindigkeit des Clips in m/s
     * @param actualSpeed tatsächliche Geschwindigkeit des Charakters in m/s
     * @param clipDirX horizontale Vorwärtsrichtung X des Clips
     * @param clipDirZ horizontale Vorwärtsrichtung Z des Clips
     * @param moveDirX tatsächliche Bewegungsrichtung X im Modellraum
     * @param moveDirZ tatsächliche Bewegungsrichtung Z im Modellraum
     * @param groundY Bodenhöhe im Modellraum
     * @return verwendeter Stride-Faktor
     */
    public float warp(PoseBuffer pose, int poseIndex, float clipSpeed, float actualSpeed,
                      float clipDirX, float clipDirZ, float moveDirX, float moveDirZ, float groundY) {
        Objects.requireNonNull(pose, "pose");
        float scale = clipSpeed > MIN_CLIP_SPEED
                ? Math.max(0f, Math.min(MAX_STRIDE_SCALE, actualSpeed / clipSpeed))
                : 0f;

        float clipLen = (float) Math.hypot(clipDirX, clipDirZ);
        float cfx = clipLen > 1e-6f ? clipDirX / clipLen : 0f;
        float cfz = clipLen > 1e-6f ? clipDirZ / clipLen : 1f;
        // Rechts-Vektor in der XZ-Ebene: cross(forward, up) = (-cfz, cfx) bzw. orthogonale Achse
        float crx = cfz;
        float crz = -cfx;

        float moveLen = (float) Math.hypot(moveDirX, moveDirZ);
        float mfx = moveLen > 1e-6f ? moveDirX / moveLen : cfx;
        float mfz = moveLen > 1e-6f ? moveDirZ / moveLen : cfz;
        float mrx = mfz;
        float mrz = -mfx;

        rig.load(pose, poseIndex);
        Vector3f footPosL = new Vector3f(rig.position[footL]);
        Vector3f footPosR = new Vector3f(rig.position[footR]);
        Vector3f poleL = new Vector3f(rig.position[legL]);
        Vector3f poleR = new Vector3f(rig.position[legR]);

        Vector3f targetL = warpFootTarget(footPosL, scale, cfx, cfz, crx, crz, mfx, mfz, mrx, mrz, groundY);
        Vector3f targetR = warpFootTarget(footPosR, scale, cfx, cfz, crx, crz, mfx, mfz, mrx, mrz, groundY);

        float dropL = rig.dropNeeded(upLegL, legL, footL, targetL);
        float dropR = rig.dropNeeded(upLegR, legR, footR, targetR);
        float drop = Math.max(dropL, dropR);
        if (drop > 0f) {
            Vector3f hipPos = new Vector3f(rig.position[hips]);
            hipPos.y -= drop;
            rig.setWorldPosition(hips, hipPos);
            poleL.y -= drop;
            poleR.y -= drop;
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
        return scale;
    }

    private Vector3f warpFootTarget(Vector3f foot, float scale, float cfx, float cfz, float crx, float crz,
                                    float mfx, float mfz, float mrx, float mrz, float groundY) {
        float forward = foot.x * cfx + foot.z * cfz;
        float lateral = foot.x * crx + foot.z * crz;
        float warpedForward = forward * scale;
        float tx = mfx * warpedForward + mrx * lateral;
        float tz = mfz * warpedForward + mrz * lateral;
        float ty = foot.y <= groundY + stanceHeightThreshold ? groundY : foot.y;
        return new Vector3f(tx, ty, tz);
    }
}
