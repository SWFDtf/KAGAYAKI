package de.swfdtf.graphics;

import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

/** Headless-Referenz zu {@code #4833}. */
class ComputeSkinningPassTest {

    @Test
    void cpuReferenceBlendsBoneMatrices() {
        float[] palette = new float[32];
        new Matrix4f().get(palette, 0);
        new Matrix4f().translation(2f, 4f, 6f).get(palette, 16);
        float[] mesh = {1f, 1f, 1f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 0.5f, 0.5f, 0f, 0f};
        float[] out = new float[ComputeSkinningPass.OUTPUT_FLOATS];
        ComputeSkinningPass.skinCpu(mesh, palette, 0, out, 0);
        assertArrayEquals(new float[] {2f, 3f, 4f, 0f, 1f, 0f}, out, 1e-6f);
    }
}
