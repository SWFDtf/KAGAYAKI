package de.swfdtf.tools;

import de.swfdtf.graphics.ClipAsset;
import de.swfdtf.graphics.PoseBuffer;
import de.swfdtf.graphics.SkeletonAsset;

import java.util.Objects;

/**
 * Erzeugt links-rechts gespiegelte Kopien von {@link ClipAsset}s an der YZ-Spiegelebene ({@code #4972}).
 *
 * <p>Ordnet Bones paarweise über {@link RigPoseLibrary#mirrorBoneName(String)} zu und negiert exakt {@code tx},
 * {@code qy} und {@code qz}. Da diese Spiegelung eine exakte Involution ist, liefert zweimaliges Spiegeln den
 * Original-Clip bitidentisch zurück.</p>
 */
public final class ClipMirrorTool {

    private static final int F = PoseBuffer.FLOATS_PER_BONE;

    /**
     * Erzeugt ein neues Spiegel-Werkzeug.
     */
    public ClipMirrorTool() {
    }

    /**
     * Spiegelt einen {@link ClipAsset} an der YZ-Ebene.
     *
     * @param clip Quell-Clip
     * @param skeleton zugehöriges Skelett
     * @param outputName Name des gespiegelten Clips
     * @return gespiegelter Clip
     * @throws IllegalArgumentException bei abweichender Bone-Anzahl
     */
    public ClipAsset mirror(ClipAsset clip, SkeletonAsset skeleton, String outputName) {
        Objects.requireNonNull(clip, "clip");
        Objects.requireNonNull(skeleton, "skeleton");
        Objects.requireNonNull(outputName, "outputName");
        int bones = skeleton.boneCount();
        if (clip.boneCount() != bones) {
            throw new IllegalArgumentException("Clip und Skelett haben unterschiedliche Bone-Anzahl");
        }

        int[] mirrorMap = buildMirrorMap(skeleton);
        int frames = clip.frameCount();
        float[] srcFrame = new float[bones * F];
        float[] dstSamples = new float[frames * bones * F];

        for (int f = 0; f < frames; f++) {
            clip.readFrame(f, srcFrame, 0);
            int dstFrameOffset = f * bones * F;
            for (int b = 0; b < bones; b++) {
                int targetBone = mirrorMap[b];
                int s = b * F;
                int d = dstFrameOffset + targetBone * F;
                dstSamples[d + PoseBuffer.TX] = -srcFrame[s + PoseBuffer.TX];
                dstSamples[d + PoseBuffer.TY] = srcFrame[s + PoseBuffer.TY];
                dstSamples[d + PoseBuffer.TZ] = srcFrame[s + PoseBuffer.TZ];
                dstSamples[d + PoseBuffer.QX] = srcFrame[s + PoseBuffer.QX];
                dstSamples[d + PoseBuffer.QY] = -srcFrame[s + PoseBuffer.QY];
                dstSamples[d + PoseBuffer.QZ] = -srcFrame[s + PoseBuffer.QZ];
                dstSamples[d + PoseBuffer.QW] = srcFrame[s + PoseBuffer.QW];
                dstSamples[d + PoseBuffer.SX] = srcFrame[s + PoseBuffer.SX];
                dstSamples[d + PoseBuffer.SY] = srcFrame[s + PoseBuffer.SY];
                dstSamples[d + PoseBuffer.SZ] = srcFrame[s + PoseBuffer.SZ];
            }
        }
        return new ClipAsset(outputName, bones, frames, clip.frameRate(), dstSamples);
    }

    /**
     * Erzeugt die Bone-Paarungs-Abbildung für ein Skelett (unpaarige Bones bilden auf sich selbst ab).
     *
     * @param skeleton Skelett
     * @return Index-Abbildung der Länge {@code boneCount}
     */
    public static int[] buildMirrorMap(SkeletonAsset skeleton) {
        int bones = skeleton.boneCount();
        int[] map = new int[bones];
        for (int b = 0; b < bones; b++) {
            String mirroredName = RigPoseLibrary.mirrorBoneName(skeleton.boneName(b));
            int idx = skeleton.indexOf(mirroredName);
            map[b] = idx >= 0 ? idx : b;
        }
        return map;
    }
}
