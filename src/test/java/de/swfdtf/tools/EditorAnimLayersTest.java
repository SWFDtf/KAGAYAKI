package de.swfdtf.tools;

import de.swfdtf.graphics.ClipAsset;
import de.swfdtf.graphics.PoseBuffer;
import de.swfdtf.graphics.SkeletonAsset;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Akzeptanztest für {@code #4977}: Ausblenden der Korrekturebene stellt Originalclip exakt wieder her.
 */
class EditorAnimLayersTest {

    private static SkeletonAsset rig() {
        float[] bind = {0f, 0f, 0f, 0f, 0f, 0f, 1f, 1f, 1f, 1f};
        return new SkeletonAsset("rig", new String[] {"root"}, new int[] {-1}, bind, null);
    }

    private static ClipAsset flatClip(String name, float tx) {
        float[] samples = new float[4 * PoseBuffer.FLOATS_PER_BONE];
        for (int f = 0; f < 4; f++) {
            int o = f * PoseBuffer.FLOATS_PER_BONE;
            samples[o + PoseBuffer.TX] = tx;
            samples[o + PoseBuffer.QW] = 1f;
            samples[o + PoseBuffer.SX] = 1f;
            samples[o + PoseBuffer.SY] = 1f;
            samples[o + PoseBuffer.SZ] = 1f;
        }
        return new ClipAsset(name, 1, 4, 10f, samples);
    }

    @Test
    void hidingCorrectiveLayerRestoresOriginalClipExactly() {
        SkeletonAsset skeleton = rig();
        ClipAsset original = flatClip("mocap", 1.25f);
        ClipAsset tweak = flatClip("tweak", 3.25f);

        EditorAnimLayers stack = new EditorAnimLayers(original);
        EditorAnimLayers.Layer layer = stack.addLayer("offset", tweak, 0.5f, true);

        PoseBuffer out = new PoseBuffer(skeleton, 1);
        PoseBuffer scratch = new PoseBuffer(skeleton, 1);
        PoseBuffer ref = new PoseBuffer(skeleton, 1);

        // Sichtbar mit Gewicht 0.5 -> exakt gemischt (2.25)
        stack.evaluate(0.1f, out, 0, scratch);
        assertEquals(2.25f, out.get(PoseBuffer.TX, 0, 0), 1e-5f);

        // Ausgeblendet -> bitidentisch zum Originalclip
        layer.setVisible(false);
        stack.evaluate(0.1f, out, 0, scratch);
        original.sample(0.1f, ref, 0);
        for (int c = 0; c < PoseBuffer.FLOATS_PER_BONE; c++) {
            assertEquals(
                    Float.floatToRawIntBits(ref.get(c, 0, 0)),
                    Float.floatToRawIntBits(out.get(c, 0, 0)));
        }
    }
}
