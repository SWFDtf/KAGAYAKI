package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Animationsebenen mit Bone-Masken über einer Basispose ({@code #4832}).
 *
 * <p>Jede Ebene hat einen Clip, eine Maske (Gewicht je Bone), ein Ebenengewicht und einen Modus:
 * {@link Mode#OVERRIDE} blendet die Pose zum Clip, {@link Mode#ADDITIVE} addiert die Differenz des Clips zu seiner
 * Referenzpose. Die Ebenen werden in Anlege-Reihenfolge angewendet. Die Maske wirkt auf die <em>lokalen</em>
 * Bone-Transformationen: Bones mit effektivem Gewicht 0 werden nicht angefasst (bitgleich zur Basis); im Modellraum
 * folgen Kinder maskierter Bones naturgemäß ihren Eltern. Nicht thread-sicher.</p>
 */
public final class AnimLayerStack {

    /** Verknüpfung einer Ebene mit der darunterliegenden Pose. */
    public enum Mode {
        /** Ersetzt die Pose anteilig durch die Clip-Pose. */
        OVERRIDE,
        /** Addiert {@code Clip − Referenz} anteilig. */
        ADDITIVE
    }

    private static final int F = PoseBuffer.FLOATS_PER_BONE;

    private final SkeletonAsset skeleton;
    private final List<Layer> layers = new ArrayList<>();
    private final PoseBuffer clipPose;
    private final float[] base = new float[F];
    private final float[] clip = new float[F];
    private final float[] quat = new float[4];

    /**
     * Erzeugt einen leeren Stapel.
     *
     * @param skeleton Skelett aller Posen
     */
    public AnimLayerStack(SkeletonAsset skeleton) {
        this.skeleton = Objects.requireNonNull(skeleton, "skeleton");
        this.clipPose = new PoseBuffer(skeleton, 1);
    }

    /**
     * Erzeugt eine Maske mit Gewicht 1 auf den genannten Bones und 0 sonst.
     *
     * @param skeleton Skelett
     * @param boneNames Bone-Namen
     * @return Gewicht je Bone
     * @throws IllegalArgumentException bei unbekanntem Bone
     */
    public static float[] mask(SkeletonAsset skeleton, String... boneNames) {
        float[] mask = new float[skeleton.boneCount()];
        for (String name : boneNames) {
            int bone = skeleton.indexOf(name);
            if (bone < 0) {
                throw new IllegalArgumentException("Unbekannter Bone: " + name);
            }
            mask[bone] = 1f;
        }
        return mask;
    }

    /**
     * Legt eine Ebene an (Ebenengewicht 1). Bei {@link Mode#ADDITIVE} ist die Referenzpose die Clip-Pose zur Zeit
     * {@code referenceTime}.
     *
     * @param source Clip der Ebene
     * @param mode Verknüpfung
     * @param mask Gewicht je Bone ({@code 0..1}, wird kopiert)
     * @param referenceTime Zeit der Referenzpose in Sekunden (nur additiv)
     * @return Ebenenindex
     * @throws IllegalArgumentException wenn Clip oder Maske nicht zum Skelett passen
     */
    public int addLayer(PoseSource source, Mode mode, float[] mask, float referenceTime) {
        if (source.boneCount() != skeleton.boneCount() || mask.length != skeleton.boneCount()) {
            throw new IllegalArgumentException("Clip oder Maske passt nicht zum Skelett");
        }
        Layer layer = new Layer(source, Objects.requireNonNull(mode, "mode"), mask.clone());
        if (mode == Mode.ADDITIVE) {
            source.sample(referenceTime, clipPose, 0);
            layer.reference = new float[skeleton.boneCount() * F];
            clipPose.readPose(0, layer.reference, 0);
        }
        layers.add(layer);
        return layers.size() - 1;
    }

    /**
     * Setzt das Ebenengewicht.
     *
     * @param layer Ebene
     * @param weight Gewicht ({@code 0..1}, wird geklemmt)
     */
    public void setWeight(int layer, float weight) {
        layers.get(layer).weight = Math.max(0f, Math.min(1f, weight));
    }

    /**
     * Setzt die Abspielzeit einer Ebene.
     *
     * @param layer Ebene
     * @param time Zeit in Sekunden
     */
    public void setTime(int layer, float time) {
        layers.get(layer).time = time;
    }

    /**
     * Wendet alle Ebenen auf eine Pose an (in place).
     *
     * @param pose Puffer mit der Basispose
     * @param index Pose-Index
     */
    public void apply(PoseBuffer pose, int index) {
        for (Layer layer : layers) {
            if (layer.weight <= 0f) {
                continue;
            }
            layer.source.sample(layer.time, clipPose, 0);
            for (int b = 0; b < skeleton.boneCount(); b++) {
                float a = layer.weight * layer.mask[b];
                if (a <= 0f) {
                    continue;
                }
                for (int ch = 0; ch < F; ch++) {
                    base[ch] = pose.get(ch, index, b);
                    clip[ch] = clipPose.get(ch, 0, b);
                }
                if (layer.mode == Mode.ADDITIVE) {
                    addDelta(layer.reference, b * F, a);
                } else {
                    override(a);
                }
                pose.setBone(index, b, base[0], base[1], base[2], base[3], base[4], base[5], base[6], base[7],
                        base[8], base[9]);
            }
        }
    }

    private void override(float a) {
        if (a >= 1f) {
            System.arraycopy(clip, 0, base, 0, F);
            return;
        }
        float dot = base[3] * clip[3] + base[4] * clip[4] + base[5] * clip[5] + base[6] * clip[6];
        for (int ch = 0; ch < F; ch++) {
            float w = ch >= PoseBuffer.QX && ch <= PoseBuffer.QW && dot < 0f ? -a : a;
            base[ch] = base[ch] * (1f - a) + clip[ch] * w;
        }
        PoseMath.normalize(base, PoseBuffer.QX);
    }

    private void addDelta(float[] ref, int r, float a) {
        for (int ch = PoseBuffer.TX; ch <= PoseBuffer.TZ; ch++) {
            base[ch] += a * (clip[ch] - ref[r + ch]);
        }
        for (int ch = PoseBuffer.SX; ch <= PoseBuffer.SZ; ch++) {
            base[ch] *= ref[r + ch] == 0f ? 1f : 1f + a * (clip[ch] / ref[r + ch] - 1f);
        }
        // Delta = Referenz⁻¹ · Clip, anteilig von der Identität aus
        PoseMath.quatMul(-ref[r + 3], -ref[r + 4], -ref[r + 5], ref[r + 6], clip[3], clip[4], clip[5], clip[6],
                quat, 0);
        float s = quat[3] < 0f ? -a : a;
        quat[0] *= s;
        quat[1] *= s;
        quat[2] *= s;
        quat[3] = 1f - a + quat[3] * s;
        PoseMath.normalize(quat, 0);
        PoseMath.quatMul(base[3], base[4], base[5], base[6], quat[0], quat[1], quat[2], quat[3], base, PoseBuffer.QX);
    }

    /** Daten einer Ebene. */
    private static final class Layer {
        private final PoseSource source;
        private final Mode mode;
        private final float[] mask;
        private float[] reference;
        private float weight = 1f;
        private float time;

        Layer(PoseSource source, Mode mode, float[] mask) {
            this.source = source;
            this.mode = mode;
            this.mask = mask;
        }
    }
}
