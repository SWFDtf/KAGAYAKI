package de.swfdtf.graphics;

import de.swfdtf.core.Gl33RenderDevice;
import de.swfdtf.core.RenderBlendMode;
import de.swfdtf.core.RenderTarget;
import de.swfdtf.core.RenderTargetFormat;
import de.swfdtf.core.SoftwareRasterizer;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4623}: 100 000 Texturen werden gebunden und ohne Set-Rebind gezeichnet; freigegebene
 * Handles recyceln ihre Slots erst nach dem Frame-Retire.
 */
class BindlessDescriptorHeapTest {

    private static final int TEXTURES = 100_000;

    @Test
    void stressTestBindsOneHundredThousandTexturesRendersWithoutRebindAndRecyclesAfterRetire() {
        BindlessDescriptorHeap heap = new BindlessDescriptorHeap(BindlessDescriptorHeap.MAX_DESCRIPTORS);
        assertTrue(heap.layout().stream().allMatch(b -> b.flags().contains("UPDATE_AFTER_BIND")
                && b.flags().contains("PARTIALLY_BOUND") && b.count() == 500_000));
        int[] handles = new int[TEXTURES];
        for (int i = 0; i < TEXTURES; i++) {
            handles[i] = heap.allocate(BindlessDescriptorHeap.DescriptorType.SAMPLED_IMAGE, "texture-" + i);
        }
        assertEquals(TEXTURES, heap.liveCount(BindlessDescriptorHeap.DescriptorType.SAMPLED_IMAGE));
        assertEquals(TEXTURES, heap.highWaterMark(BindlessDescriptorHeap.DescriptorType.SAMPLED_IMAGE));

        FrameGraph3D graph = new FrameGraph3D();
        FrameGraph2D.ResourceHandle target = graph.importTarget("backbuffer", 64, 64, GpuTextureFormat.RGBA8);
        graph.addPass("sprites", FrameGraph3D.PassKind.FORWARD_PLUS, ctx -> { }).writes(target);
        FrameGraph3D.Compiled plan = graph.compile(EnumSet.of(GpuTextureFormat.RGBA8));
        RenderTarget backbuffer = new Gl33RenderDevice().createRenderTarget(64, 64, RenderTargetFormat.RGBA8);
        float[] quad = {-0.1f, -0.1f, 1, 1, 1, 1, 0.1f, -0.1f, 1, 1, 1, 1, 0f, 0.1f, 1, 1, 1, 1};

        // Frame 1: alle 100 000 Texturen in einem Command-Buffer, Set genau einmal gebunden.
        DynamicRenderingEncoder enc = new DynamicRenderingEncoder(plan);
        enc.beginRendering("sprites", 64, 64, Map.of(target, new DynamicRenderingEncoder.ClearValue(0, 0, 0, 1)));
        enc.bindPipeline(1L, RenderBlendMode.PREMULTIPLIED_ALPHA);
        for (int h : handles) {
            enc.bindDescriptorHeap(heap, 42L);
            enc.pushConstants(h);
            enc.draw(quad);
        }
        enc.endRendering();
        long setBindCommands = enc.commands().stream()
                .filter(c -> c instanceof DynamicRenderingEncoder.BindDescriptorSet).count();
        assertEquals(1, setBindCommands);
        assertEquals(1, heap.setBindCount());
        int draws = DynamicRenderingEncoder.replay(enc.commands(), n -> backbuffer, new SoftwareRasterizer(false),
                heap);
        assertEquals(TEXTURES, draws, "jede Textur wird über ihr Handle aufgelöst und gezeichnet");

        // Freigabe in Frame 1: Slots bleiben belegt, bis Frame 1 retired ist (Frames-in-Flight lesen noch).
        long releaseFrame = 1;
        for (int i = 0; i < TEXTURES; i += 2) {
            heap.release(handles[i], releaseFrame);
        }
        int fresh = heap.allocate(BindlessDescriptorHeap.DescriptorType.SAMPLED_IMAGE, "new-before-retire");
        assertEquals(TEXTURES, BindlessDescriptorHeap.indexOf(fresh), "kein Recycling vor dem Retire");
        assertTrue(heap.isValid(handles[0]), "noch nicht retired → Handle gültig");
        assertEquals(0, heap.retireFrames(0));
        assertEquals(TEXTURES / 2, heap.pendingReleaseCount());

        assertEquals(TEXTURES / 2, heap.retireFrames(releaseFrame));
        assertFalse(heap.isValid(handles[0]));
        assertThrows(IllegalStateException.class, () -> heap.resolve(handles[0]));

        Set<Integer> recycledSlots = new HashSet<>();
        for (int i = 0; i < TEXTURES / 2; i++) {
            int h = heap.allocate(BindlessDescriptorHeap.DescriptorType.SAMPLED_IMAGE, "reuse-" + i);
            assertEquals(1, BindlessDescriptorHeap.generationOf(h));
            recycledSlots.add(BindlessDescriptorHeap.indexOf(h));
        }
        for (int i = 0; i < TEXTURES; i += 2) {
            assertTrue(recycledSlots.contains(BindlessDescriptorHeap.indexOf(handles[i])));
        }
        assertEquals(TEXTURES + 1, heap.highWaterMark(BindlessDescriptorHeap.DescriptorType.SAMPLED_IMAGE),
                "Recycling statt Wachstum");

        // Frame 2: neues Command-Buffer, wieder genau ein Set-Bind trotz Update-after-bind-Schreibvorgängen.
        DynamicRenderingEncoder enc2 = new DynamicRenderingEncoder(plan);
        enc2.beginRendering("sprites", 64, 64, Map.of());
        enc2.bindPipeline(1L, RenderBlendMode.PREMULTIPLIED_ALPHA);
        enc2.bindDescriptorHeap(heap, 42L);
        enc2.bindDescriptorHeap(heap, 42L);
        enc2.pushConstants(handles[1]);
        enc2.draw(quad);
        enc2.endRendering();
        assertEquals(1, enc2.descriptorSetBinds());
        assertEquals(2, heap.setBindCount(), "ein Bind je Frame-Command-Buffer, keiner zwischen Draws");
    }

    @Test
    void handleEncodingTypesAndCapacityLimits() {
        BindlessDescriptorHeap heap = new BindlessDescriptorHeap(4);
        int buffer = heap.allocate(BindlessDescriptorHeap.DescriptorType.STORAGE_BUFFER, "ssbo");
        int sampler = heap.allocate(BindlessDescriptorHeap.DescriptorType.SAMPLER, "linear");
        assertEquals(BindlessDescriptorHeap.DescriptorType.STORAGE_BUFFER, BindlessDescriptorHeap.typeOf(buffer));
        assertEquals(BindlessDescriptorHeap.DescriptorType.SAMPLER, BindlessDescriptorHeap.typeOf(sampler));
        assertNotEquals(buffer, sampler);
        heap.update(buffer, "ssbo-v2");
        assertEquals("ssbo-v2", heap.resolve(buffer));
        for (int i = 0; i < 3; i++) {
            heap.allocate(BindlessDescriptorHeap.DescriptorType.SAMPLER, "s" + i);
        }
        assertThrows(IllegalStateException.class,
                () -> heap.allocate(BindlessDescriptorHeap.DescriptorType.SAMPLER, "overflow"));
        heap.release(sampler, 5);
        assertThrows(IllegalStateException.class, () -> heap.release(sampler, 5));
        assertThrows(IllegalArgumentException.class, () -> heap.release(buffer, 4));
        assertThrows(IllegalArgumentException.class, () -> new BindlessDescriptorHeap(500_001));
    }
}
