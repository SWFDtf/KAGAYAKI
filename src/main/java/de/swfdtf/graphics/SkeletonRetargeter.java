package de.swfdtf.graphics;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;
import java.util.Map;

/**
 * Überträgt Clips zwischen Skeletten ({@code #4837}) anhand von Bone-Mapping und Referenz-Posen (Bind-Posen).
 *
 * <p>Je Frame: Rotationen werden als Abweichung von der Referenz-Pose im Modellraum übertragen, die
 * Hüftbewegung wird mit dem Beinlängenverhältnis skaliert. Anschließend folgt die Proportionskorrektur: die
 * Füße werden per Zwei-Gelenk-IK auf die skalierte Quellbahn gesetzt (ein in der Quelle stehender Fuß steht
 * damit auch im Ziel), die Hände auf die mit dem Armlängenverhältnis skalierte Bahn. Reichen die Zielbeine nicht,
 * wird die Hüfte abgesenkt. Boden ist die XZ-Ebene, oben ist +Y.</p>
 */
public final class SkeletonRetargeter {

    private static final int F = PoseBuffer.FLOATS_PER_BONE;

    /**
     * Eine Gliedmaße in Bone-Namen des Quellskeletts.
     *
     * @param upper Oberschenkel bzw. Oberarm
     * @param lower Unterschenkel bzw. Unterarm
     * @param end Fuß bzw. Hand
     */
    public record Limb(String upper, String lower, String end) {
    }

    private record Chain(int sourceUpper, int sourceLower, int sourceEnd, int upper, int lower, int end, float ratio) {
    }

    private final RigPose source;
    private final RigPose target;
    private final RigPose sourceReference;
    private final RigPose targetReference;
    private final int[] sourceOf;
    private final int sourceHips;
    private final int targetHips;
    private final Chain[] legs;
    private final Chain[] arms;
    private final float legRatio;
    private boolean limbCorrection = true;

    /**
     * Erstellt den Retargeter.
     *
     * @param sourceSkeleton Quellskelett (Bind-Pose = Referenz-Pose)
     * @param targetSkeleton Zielskelett (Bind-Pose = Referenz-Pose in derselben Körperhaltung)
     * @param boneMapping Quell-Bone → Ziel-Bone
     * @param hips Hüft-Bone der Quelle
     * @param legs Beine (mindestens eines)
     * @param arms Arme
     * @throws IllegalArgumentException bei unbekannten oder nicht gemappten Bones
     */
    public SkeletonRetargeter(SkeletonAsset sourceSkeleton, SkeletonAsset targetSkeleton,
                              Map<String, String> boneMapping, String hips, List<Limb> legs, List<Limb> arms) {
        if (legs.isEmpty()) {
            throw new IllegalArgumentException("Mindestens ein Bein nötig");
        }
        this.source = new RigPose(sourceSkeleton);
        this.target = new RigPose(targetSkeleton);
        this.sourceReference = new RigPose(sourceSkeleton);
        this.targetReference = new RigPose(targetSkeleton);
        this.sourceOf = new int[targetSkeleton.boneCount()];
        java.util.Arrays.fill(sourceOf, -1);
        boneMapping.forEach((from, to) -> sourceOf[RigPose.require(targetSkeleton, to)] =
                RigPose.require(sourceSkeleton, from));
        this.sourceHips = RigPose.require(sourceSkeleton, hips);
        this.targetHips = mapped(boneMapping, hips);
        this.legs = chains(boneMapping, legs);
        this.arms = chains(boneMapping, arms);
        float sum = 0f;
        for (Chain leg : this.legs) {
            sum += leg.ratio();
        }
        this.legRatio = sum / this.legs.length;
    }

    /**
     * Liefert das Beinlängenverhältnis Ziel/Quelle (zugleich Skalierung der Fortbewegung).
     *
     * @return Verhältnis
     */
    public float legRatio() {
        return legRatio;
    }

    /**
     * Schaltet die Proportionskorrektur der Gliedmaßen ab (nur Rotationsübertragung).
     *
     * @param enabled Standard {@code true}
     */
    public void setLimbCorrection(boolean enabled) {
        this.limbCorrection = enabled;
    }

    /**
     * Überträgt einen Clip.
     *
     * @param clip Clip des Quellskeletts
     * @return Clip des Zielskeletts mit gleicher Frame-Zahl und -Rate
     * @throws IllegalArgumentException wenn die Bone-Anzahl nicht zum Quellskelett passt
     */
    public ClipAsset retarget(ClipAsset clip) {
        if (clip.boneCount() != source.skeleton.boneCount()) {
            throw new IllegalArgumentException("Clip passt nicht zum Quellskelett");
        }
        int n = target.skeleton.boneCount();
        float[] samples = new float[clip.frameCount() * n * F];
        for (int frame = 0; frame < clip.frameCount(); frame++) {
            clip.readFrame(frame, source.local, 0);
            source.update();
            retargetFrame();
            System.arraycopy(target.local, 0, samples, frame * n * F, n * F);
        }
        return new ClipAsset(clip.name(), n, clip.frameCount(), clip.frameRate(), samples);
    }

    private void retargetFrame() {
        System.arraycopy(targetReference.local, 0, target.local, 0, target.local.length);
        target.update();
        for (int bone = 0; bone < sourceOf.length; bone++) {
            int s = sourceOf[bone];
            if (s >= 0) {
                Quaternionf delta = new Quaternionf(source.rotation[s])
                        .mul(new Quaternionf(sourceReference.rotation[s]).conjugate());
                target.setWorldRotation(bone, delta.mul(targetReference.rotation[bone]));
            }
        }
        target.setWorldPosition(targetHips, scaled(sourceHips, targetHips, legRatio));
        if (!limbCorrection) {
            return;
        }
        float drop = 0f;
        for (Chain leg : legs) {
            drop = Math.max(drop, target.dropNeeded(leg.upper(), leg.lower(), leg.end(),
                    scaled(leg.sourceEnd(), leg.end(), legRatio)));
        }
        if (drop > 0f) {
            target.setWorldPosition(targetHips, new Vector3f(target.position[targetHips]).sub(0f, drop, 0f));
        }
        for (Chain leg : legs) {
            solve(leg, scaled(leg.sourceEnd(), leg.end(), legRatio), new Vector3f(0f, 0f, 1f));
        }
        for (Chain arm : arms) {
            Vector3f hand = new Vector3f(source.position[arm.sourceEnd()]).sub(source.position[arm.sourceUpper()])
                    .mul(arm.ratio()).add(target.position[arm.upper()]);
            solve(arm, hand, new Vector3f(0f, 0f, -1f));
        }
    }

    private Vector3f scaled(int sourceBone, int targetBone, float ratio) {
        return new Vector3f(source.position[sourceBone]).sub(sourceReference.position[sourceBone]).mul(ratio)
                .add(targetReference.position[targetBone]);
    }

    private void solve(Chain chain, Vector3f goal, Vector3f bendBias) {
        Quaternionf endRotation = new Quaternionf(target.rotation[chain.end()]);
        // Pole aus der Quellhaltung; die kleine Vorgabe entscheidet bei gestreckter Gliedmaße die Beugerichtung.
        Vector3f pole = new Vector3f(source.position[chain.sourceLower()]).sub(source.position[chain.sourceUpper()])
                .mul(chain.ratio()).add(target.position[chain.upper()])
                .add(bendBias.mul(0.01f * target.chainLength(chain.upper(), chain.lower(), chain.end())));
        target.solveTwoBone(chain.upper(), chain.lower(), chain.end(), goal, pole);
        target.setWorldRotation(chain.end(), endRotation);
    }

    private int mapped(Map<String, String> mapping, String sourceBone) {
        String name = mapping.get(sourceBone);
        if (name == null) {
            throw new IllegalArgumentException("Bone nicht gemappt: " + sourceBone);
        }
        return RigPose.require(target.skeleton, name);
    }

    private Chain[] chains(Map<String, String> mapping, List<Limb> limbs) {
        Chain[] out = new Chain[limbs.size()];
        for (int i = 0; i < out.length; i++) {
            Limb limb = limbs.get(i);
            int su = RigPose.require(source.skeleton, limb.upper());
            int sl = RigPose.require(source.skeleton, limb.lower());
            int se = RigPose.require(source.skeleton, limb.end());
            int tu = mapped(mapping, limb.upper());
            int tl = mapped(mapping, limb.lower());
            int te = mapped(mapping, limb.end());
            float ratio = targetReference.chainLength(tu, tl, te) / sourceReference.chainLength(su, sl, se);
            out[i] = new Chain(su, sl, se, tu, tl, te, ratio);
        }
        return out;
    }
}
