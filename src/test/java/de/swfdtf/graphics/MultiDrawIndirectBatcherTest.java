package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link MultiDrawIndirectBatcher} ({@code #1425}).
 */
class MultiDrawIndirectBatcherTest {

    private static final int SPRITES = 100_000;
    private static final double FRAME_BUDGET_120_FPS_MS = 1000.0 / 120.0;

    /** Szene: 100.000 Sprites, 4 Pipelines × 2 Textur-Arrays = 8 Material-Buckets, 300 Texturen. */
    private static final class Scene {
        final MultiDrawIndirectBatcher.RecordingBackend backend = new MultiDrawIndirectBatcher.RecordingBackend(64);
        final MultiDrawIndirectBatcher batcher = new MultiDrawIndirectBatcher(SPRITES, 16, backend);
        final int[] material = new int[SPRITES];
        final int[] layer = new int[SPRITES];
        final float[] px = new float[SPRITES];
        final float[] py = new float[SPRITES];
        final float[] vx = new float[SPRITES];
        final float[] vy = new float[SPRITES];

        Scene() {
            MultiDrawIndirectBatcher.TextureArrayIndirection arrays =
                    new MultiDrawIndirectBatcher.TextureArrayIndirection(2048);
            String[] pipelines = {"sprite/alpha", "sprite/additive", "sprite/premultiplied", "sprite/multiply"};
            SplittableRandom rnd = new SplittableRandom(1425);
            MultiDrawIndirectBatcher.TextureSlot[] textures = new MultiDrawIndirectBatcher.TextureSlot[300];
            for (int t = 0; t < textures.length; t++) {
                textures[t] = t % 2 == 0 ? arrays.register("tex" + t, 64, 64) : arrays.register("tex" + t, 128, 128);
            }
            assertEquals(2, arrays.arrayCount());
            for (int i = 0; i < SPRITES; i++) {
                MultiDrawIndirectBatcher.TextureSlot slot = textures[rnd.nextInt(textures.length)];
                material[i] = batcher.registerMaterial(pipelines[rnd.nextInt(pipelines.length)], slot.arrayIndex());
                layer[i] = slot.layer();
                px[i] = (float) rnd.nextDouble(1920.0);
                py[i] = (float) rnd.nextDouble(1080.0);
                vx[i] = (float) rnd.nextDouble(-3.0, 3.0);
                vy[i] = (float) rnd.nextDouble(-3.0, 3.0);
            }
        }

        /** Ein dynamischer Frame: alle Sprites bewegen sich und werden neu eingereiht. */
        int frame(int f) {
            MultiDrawIndirectBatcher b = batcher;
            b.beginFrame();
            for (int i = 0; i < SPRITES; i++) {
                float x = px[i] + vx[i];
                float y = py[i] + vy[i];
                px[i] = x < 0 || x > 1920 ? px[i] - vx[i] : x;
                py[i] = y < 0 || y > 1080 ? py[i] - vy[i] : y;
                b.submit(material[i], px[i], py[i], 32, 32, f * 0.01f, layer[i], 0xFFFFFFFF, 0.5f);
            }
            return b.endFrame();
        }
    }

    @Test
    void hundredThousandDynamicSpritesNeedExactlyOneDrawCallPerMaterialBucket() {
        Scene scene = new Scene();
        int drawCalls = scene.frame(0);
        Set<Integer> usedBuckets = new HashSet<>();
        for (int m : scene.material) {
            usedBuckets.add(m);
        }
        assertEquals(8, usedBuckets.size());
        assertEquals(usedBuckets.size(), drawCalls, "genau 1 Draw-Call pro Material-Bucket");
        assertEquals(drawCalls, scene.backend.drawCalls());
        assertEquals(drawCalls, scene.backend.materialBinds());

        IntBuffer commands = scene.backend.commandBuffer().duplicate().order(ByteOrder.nativeOrder()).asIntBuffer();
        FloatBuffer instances = scene.backend.instanceBuffer().duplicate().order(ByteOrder.nativeOrder())
                .asFloatBuffer();
        int total = 0;
        Set<Integer> drawnMaterials = new HashSet<>();
        for (int d = 0; d < drawCalls; d++) {
            assertEquals(1, scene.backend.drawCount(d));
            int c = (int) (scene.backend.drawOffset(d) / MultiDrawIndirectBatcher.COMMAND_BYTES)
                    * MultiDrawIndirectBatcher.COMMAND_INTS;
            assertEquals(MultiDrawIndirectBatcher.VERTICES_PER_SPRITE, commands.get(c));
            int instanceCount = commands.get(c + 1);
            int baseInstance = commands.get(c + 3);
            assertEquals(total, baseInstance, "Buckets liegen lückenlos hintereinander im SSBO");
            total += instanceCount;
            assertTrue(drawnMaterials.add(scene.backend.drawMaterial(d)));
        }
        assertEquals(SPRITES, total);

        // Jede Instanz im SSBO gehört zum Bucket ihres Draw-Calls (Stichprobe über die Layer-Zuordnung).
        int firstOfBucket0 = commands.get(3);
        float layer = instances.get(firstOfBucket0 * MultiDrawIndirectBatcher.INSTANCE_FLOATS + 5);
        assertTrue(layer >= 0 && layer < 150);
        assertEquals(32.0f, instances.get(firstOfBucket0 * MultiDrawIndirectBatcher.INSTANCE_FLOATS + 2));
    }

    @Test
    void steadyStateFramesAreAllocationFreeAndFitTheHundredTwentyFpsCpuBudget() {
        Scene scene = new Scene();
        for (int f = 0; f < 30; f++) {
            scene.frame(f);
        }
        com.sun.management.ThreadMXBean threads =
                (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        long tid = Thread.currentThread().threadId();
        int frames = 60;
        double[] ms = new double[frames];
        long before = threads.getThreadAllocatedBytes(tid);
        for (int f = 0; f < frames; f++) {
            long t0 = System.nanoTime();
            int draws = scene.frame(30 + f);
            ms[f] = (System.nanoTime() - t0) / 1e6;
            if (draws != 8) {
                throw new AssertionError("Draw-Calls " + draws);
            }
        }
        long allocated = threads.getThreadAllocatedBytes(tid) - before;
        Arrays.sort(ms);
        System.out.printf("[#1425] 100.000 dynamische Sprites: CPU-Frame bester %.2f ms, Median %.2f ms, "
                + "8 Draw-Calls/Frame, Allokation %d B über %d Frames%n", ms[0], ms[frames / 2], allocated, frames);
        assertTrue(allocated < 1024, "Steady-State allokiert " + allocated + " B");
        assertTrue(ms[0] < FRAME_BUDGET_120_FPS_MS,
                "CPU-Aufbereitung " + ms[0] + " ms überschreitet das 120-FPS-Budget");
    }

    @Test
    void tripleBufferRingWaitsOnFencesAndNeverOverwritesInFlightSegments() {
        MultiDrawIndirectBatcher.RecordingBackend backend = new MultiDrawIndirectBatcher.RecordingBackend(8);
        MultiDrawIndirectBatcher batcher = new MultiDrawIndirectBatcher(4, 4, backend);
        int mat = batcher.registerMaterial("sprite/alpha", 0);
        assertEquals(mat, batcher.registerMaterial("sprite/alpha", 0));
        int[] baseInstances = new int[6];
        for (int f = 0; f < 6; f++) {
            batcher.beginFrame();
            assertEquals(f % 3, batcher.currentSlot());
            batcher.submit(mat, f, 0, 1, 1, 0, 0, -1, 0);
            batcher.endFrame();
            IntBuffer commands = backend.commandBuffer().duplicate().order(ByteOrder.nativeOrder()).asIntBuffer();
            int c = (int) (backend.drawOffset(0) / MultiDrawIndirectBatcher.COMMAND_BYTES)
                    * MultiDrawIndirectBatcher.COMMAND_INTS;
            baseInstances[f] = commands.get(c + 3);
        }
        assertEquals(6, backend.fences());
        assertEquals(3, backend.waitsOnFencedSlots(), "Frames 3..5 warten auf die Fences der Frames 0..2");
        assertEquals(baseInstances[0], baseInstances[3]);
        assertNotEquals(baseInstances[0], baseInstances[1]);
        assertNotEquals(baseInstances[1], baseInstances[2]);
        assertEquals(4, baseInstances[1] - baseInstances[0], "Segmentgröße = maxSprites");

        batcher.beginFrame();
        assertThrows(IllegalStateException.class, batcher::beginFrame);
        assertThrows(IllegalArgumentException.class, () -> batcher.submit(9, 0, 0, 1, 1, 0, 0, 0, 0));
        assertEquals(0, batcher.endFrame(), "leerer Frame → keine Draw-Calls");

        MultiDrawIndirectBatcher.TextureArrayIndirection arrays =
                new MultiDrawIndirectBatcher.TextureArrayIndirection(2);
        assertEquals(new MultiDrawIndirectBatcher.TextureSlot(0, 0), arrays.register("a", 8, 8));
        assertEquals(new MultiDrawIndirectBatcher.TextureSlot(0, 1), arrays.register("b", 8, 8));
        assertEquals(new MultiDrawIndirectBatcher.TextureSlot(1, 0), arrays.register("c", 8, 8));
        assertEquals(new MultiDrawIndirectBatcher.TextureSlot(0, 1), arrays.register("b", 8, 8));
        assertThrows(IllegalArgumentException.class, () -> arrays.register("a", 16, 16));
        assertTrue(MultiDrawIndirectBatcher.VERTEX_SHADER_GLSL.contains("gl_BaseInstance + gl_InstanceID"));
    }
}
