package de.swfdtf.graphics.stage3d.render;

import de.swfdtf.graphics.GltfModel;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class StagePoseTest {

    private static final float S45 = (float) Math.sqrt(0.5);

    /** Elternknoten bei x=1 (Skalierung 2), Kind bei y=1. */
    private static StageModel model() {
        List<GltfModel.Node> nodes = List.of(
                new GltfModel.Node("a", -1, new int[] {1}, new float[] {1, 0, 0, 0, 0, 0, 1, 2, 2, 2}, -1, -1, -1),
                new GltfModel.Node("b", 0, new int[0], new float[] {0, 1, 0, 0, 0, 0, 1, 1, 1, 1}, -1, -1, -1));
        return new StageModel(nodes, Map.of(
                "linear", animation("linear", "translation", "LINEAR", new float[] {0, 0, 0, 4, 0, 0}),
                "step", animation("step", "translation", "STEP", new float[] {0, 0, 0, 4, 0, 0}),
                "cubic", animation("cubic", "translation", "CUBICSPLINE",
                        new float[] {0, 0, 0, 0, 0, 0, 8, 0, 0, 0, 0, 0, 4, 0, 0, 0, 0, 0}),
                "turn", animation("turn", "rotation", "LINEAR", new float[] {0, 0, 0, 1, 0, 0, S45, S45})),
                List.of());
    }

    private static GltfModel.Animation animation(String name, String path, String interpolation, float[] values) {
        return new GltfModel.Animation(name,
                List.of(new GltfModel.Channel(1, path, interpolation, new float[] {0, 2}, values)));
    }

    private static float x(float[][] pose) {
        return pose[1][0];
    }

    @Test
    @DisplayName("linear, step und cubicspline, in Schleife; unbekannt ist die Ruhelage")
    void samplesAndLoops() {
        StageModel model = model();
        assertEquals(1, x(StagePose.sample(model, "linear", 0.5f)), 1e-5);
        assertEquals(1, x(StagePose.sample(model, "linear", 4.5f)), 1e-5);
        assertEquals(0, x(StagePose.sample(model, "step", 1.9f)), 1e-5);
        // Hermite bei u=0.25 mit Ausgangstangente 8, dt=2: 0.140625*16 + 0.15625*4.
        assertEquals(2.875f, x(StagePose.sample(model, "cubic", 0.5f)), 1e-5);
        assertEquals(1, StagePose.sample(model, "gibtsnicht", 1)[1][1], 1e-5);
    }

    @Test
    @DisplayName("Knoten werden mit ihren Eltern zusammengesetzt")
    void composesHierarchy() {
        StageModel model = model();
        Matrix4f[] world = StagePose.world(model.nodes(), StagePose.sample(model, "", 0));
        assertArrayEquals(new float[] {1, 2, 0}, array(world[1].getTranslation(new Vector3f())), 1e-5f);
    }

    @Test
    @DisplayName("Wechsel blendet von der gezeigten Pose aus, auch mitten in einer Blende; ohne Animation sofort")
    void blends() {
        StageModel model = model();
        StagePose poses = new StagePose();
        Object key = new Object();
        assertEquals(1, x(poses.pose(key, model, "linear", 0.5f)), 1e-5);
        float half = StagePose.BLEND_SECONDS / 2;
        assertEquals(1, x(poses.pose(key, model, "step", 0)), 1e-5);
        assertEquals(0.5f, x(poses.pose(key, model, "step", half)), 1e-5);
        // Wechsel mitten in der Blende: Start ist die halbe Pose.
        assertEquals(0.5f, x(poses.pose(key, model, "linear", 0)), 1e-5);
        assertEquals((0.5f + 2 * half) / 2, x(poses.pose(key, model, "linear", half)), 1e-5);
        assertEquals(2 * StagePose.BLEND_SECONDS, x(poses.pose(key, model, "linear", StagePose.BLEND_SECONDS)), 1e-5);
        assertEquals(0, x(poses.pose(key, model, "", 0)), 1e-5);
    }

    @Test
    @DisplayName("Drehungen blenden ueber den Winkel")
    void blendsRotation() {
        StageModel model = model();
        StagePose poses = new StagePose();
        poses.pose(this, model, "linear", 0);
        poses.pose(this, model, "turn", 2 - StagePose.BLEND_SECONDS / 2);
        float[] q = poses.pose(this, model, "turn", 2 - 1e-3f)[1];
        assertEquals(1, q[5] * q[5] + q[6] * q[6], 1e-4);
        // Halbe Blende zwischen 0 und knapp 90 Grad um Z.
        assertEquals(Math.sin(Math.toRadians(22.5)), q[5], 0.01);
    }

    private static float[] array(Vector3f v) {
        return new float[] {v.x, v.y, v.z};
    }
}
