package de.swfdtf.graphics;

import org.joml.Vector3f;

import java.util.Objects;

/**
 * Auswahl der passenden Aufsteh-Animation nach einer Ragdoll-Phase ({@code #4859}).
 *
 * <p>Bestimmt aus der Weltorientierung eines Referenz-Bones (z. B. Becken oder Brust), ob der Charakter auf dem
 * Rücken ({@link LyingOrientation#FACE_UP}) oder auf dem Bauch ({@link LyingOrientation#FACE_DOWN}) liegt, wählt
 * den zugehörigen Aufsteh-Clip samt horizontaler Ausrichtungsdrehung ({@code alignYaw}) und blendet die
 * Aufsteh-Animation sprungsicher aus der Ragdoll-Pose ein.</p>
 */
public final class GetUpPoseMatcher {

    /** Erkannte Liegelage nach einem Sturz. */
    public enum LyingOrientation {
        /** Vorderseite zeigt nach oben (Rückenlage). */
        FACE_UP,
        /** Vorderseite zeigt nach unten (Bauchlage). */
        FACE_DOWN
    }

    /**
     * Ergebnis der Aufsteh-Auswahl.
     *
     * @param orientation erkannte Liegelage
     * @param clip ausgewählter Aufsteh-Clip
     * @param alignYaw empfohlene horizontale Ausrichtung (Yaw) in Radiant
     * @param blendDuration Einblenddauer in Sekunden (&ge; 0)
     */
    public record MatchResult(LyingOrientation orientation, PoseSource clip, float alignYaw, float blendDuration) {
    }

    private final SkeletonAsset skeleton;
    private final RigPose rig;
    private final int referenceBone;
    private final Vector3f localForward;
    private final Vector3f localUp;
    private final PoseSource faceUpClip;
    private final PoseSource faceDownClip;
    private final PoseBuffer clipScratch;

    /**
     * Erzeugt einen Matcher mit lokaler Vorwärtsachse {@code +Z} und lokaler Oben-Achse {@code +Y}.
     *
     * @param skeleton Skelett
     * @param referenceBone Name des Becken- oder Brust-Bones
     * @param faceUpClip Aufsteh-Clip aus Rückenlage
     * @param faceDownClip Aufsteh-Clip aus Bauchlage
     * @throws IllegalArgumentException bei unbekanntem Bone oder unpassender Bone-Anzahl
     */
    public GetUpPoseMatcher(SkeletonAsset skeleton, String referenceBone, PoseSource faceUpClip,
                            PoseSource faceDownClip) {
        this(skeleton, referenceBone, 0f, 0f, 1f, 0f, 1f, 0f, faceUpClip, faceDownClip);
    }

    /**
     * Erzeugt einen Matcher mit frei wählbaren lokalen Bezugsachsen des Referenz-Bones.
     *
     * @param skeleton Skelett
     * @param referenceBone Name des Becken- oder Brust-Bones
     * @param localForwardX lokale Vorderseiten-Achse X (Brust/Blick)
     * @param localForwardY lokale Vorderseiten-Achse Y
     * @param localForwardZ lokale Vorderseiten-Achse Z
     * @param localUpX lokale Rumpf-Längsachse X (Richtung Kopf)
     * @param localUpY lokale Rumpf-Längsachse Y
     * @param localUpZ lokale Rumpf-Längsachse Z
     * @param faceUpClip Aufsteh-Clip aus Rückenlage
     * @param faceDownClip Aufsteh-Clip aus Bauchlage
     * @throws IllegalArgumentException bei unbekanntem Bone, Nullachse oder unpassender Bone-Anzahl
     */
    public GetUpPoseMatcher(SkeletonAsset skeleton, String referenceBone,
                            float localForwardX, float localForwardY, float localForwardZ,
                            float localUpX, float localUpY, float localUpZ,
                            PoseSource faceUpClip, PoseSource faceDownClip) {
        this.skeleton = Objects.requireNonNull(skeleton, "skeleton");
        this.faceUpClip = Objects.requireNonNull(faceUpClip, "faceUpClip");
        this.faceDownClip = Objects.requireNonNull(faceDownClip, "faceDownClip");
        if (faceUpClip.boneCount() != skeleton.boneCount() || faceDownClip.boneCount() != skeleton.boneCount()) {
            throw new IllegalArgumentException("Aufsteh-Clips passen nicht zum Skelett");
        }
        this.localForward = new Vector3f(localForwardX, localForwardY, localForwardZ);
        this.localUp = new Vector3f(localUpX, localUpY, localUpZ);
        if (this.localForward.lengthSquared() < 1e-8f || this.localUp.lengthSquared() < 1e-8f) {
            throw new IllegalArgumentException("Bezugsachsen dürfen nicht null sein");
        }
        this.localForward.normalize();
        this.localUp.normalize();
        this.rig = new RigPose(skeleton);
        this.referenceBone = RigPose.require(skeleton, referenceBone);
        this.clipScratch = new PoseBuffer(skeleton, 1);
    }

    /**
     * Ermittelt die Liegelage (Bauch oder Rücken) aus der gegebenen Ragdoll-Pose.
     *
     * @param ragdollPose Ragdoll-Pose
     * @param poseIndex Pose-Index
     * @return {@link LyingOrientation#FACE_UP} oder {@link LyingOrientation#FACE_DOWN}
     */
    public LyingOrientation detectOrientation(PoseBuffer ragdollPose, int poseIndex) {
        Objects.requireNonNull(ragdollPose, "ragdollPose");
        rig.load(ragdollPose, poseIndex);
        Vector3f worldForward = new Vector3f(localForward).rotate(rig.rotation[referenceBone]);
        return worldForward.y >= 0f ? LyingOrientation.FACE_UP : LyingOrientation.FACE_DOWN;
    }

    /**
     * Wählt die passende Aufsteh-Animation samt horizontalem Ausrichtungswinkel.
     *
     * @param ragdollPose Ragdoll-Pose
     * @param poseIndex Pose-Index
     * @param blendDuration Einblenddauer in Sekunden (&ge; 0)
     * @return Auswahl-Ergebnis
     * @throws IllegalArgumentException bei negativer Einblenddauer
     */
    public MatchResult selectGetUp(PoseBuffer ragdollPose, int poseIndex, float blendDuration) {
        if (blendDuration < 0f) {
            throw new IllegalArgumentException("blendDuration muss >= 0 sein");
        }
        LyingOrientation orientation = detectOrientation(ragdollPose, poseIndex);
        Vector3f worldSpine = new Vector3f(localUp).rotate(rig.rotation[referenceBone]);
        // In Rückenlage zeigen Füße nach vorn (entgegengesetzt zum Kopf), in Bauchlage zeigt der Kopf nach vorn
        float dirX = orientation == LyingOrientation.FACE_UP ? -worldSpine.x : worldSpine.x;
        float dirZ = orientation == LyingOrientation.FACE_UP ? -worldSpine.z : worldSpine.z;
        float alignYaw = Math.hypot(dirX, dirZ) > 1e-5f ? (float) Math.atan2(dirX, dirZ) : 0f;
        PoseSource clip = orientation == LyingOrientation.FACE_UP ? faceUpClip : faceDownClip;
        return new MatchResult(orientation, clip, alignYaw, blendDuration);
    }

    /**
     * Tastet die gewählte Aufsteh-Animation ab und blendet sie per Smoothstep aus der Ragdoll-Pose ein.
     *
     * @param ragdollPose eingefrorene Ragdoll-Pose am Übergangsbeginn
     * @param ragdollIndex Pose-Index in {@code ragdollPose}
     * @param match Auswahl aus {@link #selectGetUp}
     * @param time Zeit seit Beginn des Aufstehens in Sekunden (&ge; 0)
     * @param out Zielpuffer
     * @param outIndex Pose-Index in {@code out}
     */
    public void sampleBlended(PoseBuffer ragdollPose, int ragdollIndex, MatchResult match, float time,
                              PoseBuffer out, int outIndex) {
        Objects.requireNonNull(ragdollPose, "ragdollPose");
        Objects.requireNonNull(match, "match");
        Objects.requireNonNull(out, "out");
        float t = Math.max(0f, time);
        match.clip().sample(t, clipScratch, 0);
        float w;
        if (match.blendDuration() <= 0f || t >= match.blendDuration()) {
            w = 1f;
        } else {
            float u = t / match.blendDuration();
            w = u * u * (3f - 2f * u);
        }
        out.blend(ragdollPose, ragdollIndex, clipScratch, 0, w, outIndex);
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
