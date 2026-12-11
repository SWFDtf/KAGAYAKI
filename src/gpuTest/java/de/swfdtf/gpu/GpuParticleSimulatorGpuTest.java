package de.swfdtf.gpu;

import com.sun.management.ThreadMXBean;
import de.swfdtf.graphics.GlParticleDevice;
import de.swfdtf.vfx.EmitterAsset;
import de.swfdtf.vfx.GpuEmitterExecutor;
import de.swfdtf.vfx.GpuParticleSimulator;
import de.swfdtf.vfx.VfxModule;
import de.swfdtf.vfx.VfxModuleType;
import de.swfdtf.vfx.VfxParam;
import de.swfdtf.vfx.VfxSimTarget;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.lang.management.ManagementFactory;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Echte GPU-Prüfung des Transform-Feedback-Ersatzwegs zu {@code #1441} und {@code #4842}. Die 0,5 ms aus
 * {@code #4842} werden nur gemessen: sie gelten für Compute-Kernel, die OpenGL 4.1 nicht kennt.
 */
class GpuParticleSimulatorGpuTest {

    private static EmitterAsset burst(int count) {
        return new EmitterAsset("gpu", VfxSimTarget.GPU, 1, count, 1000f, false, List.of(
                VfxModule.of(VfxModuleType.SPAWN_RATE, Map.of("rate", new VfxParam.FloatValue(0f))),
                VfxModule.of(VfxModuleType.SPAWN_BURST, Map.of("count", new VfxParam.IntValue(count))),
                VfxModule.of(VfxModuleType.INIT_LIFETIME, Map.of("min", new VfxParam.FloatValue(500f),
                        "max", new VfxParam.FloatValue(600f))),
                VfxModule.of(VfxModuleType.INIT_POSITION_SPHERE),
                VfxModule.of(VfxModuleType.INIT_VELOCITY_CONE, Map.of("speedMin", new VfxParam.FloatValue(0.01f),
                        "speedMax", new VfxParam.FloatValue(0.05f))),
                VfxModule.of(VfxModuleType.UPDATE_GRAVITY,
                        Map.of("acceleration", new VfxParam.Vec3Value(0f, -0.01f, 0f))),
                VfxModule.of(VfxModuleType.UPDATE_DRAG),
                VfxModule.of(VfxModuleType.RENDER_SPRITE)));
    }

    private static int alive(GlParticleDevice device, int capacity) {
        float[] data = new float[capacity * 4];
        device.readPositionAge(data);
        int alive = 0;
        for (int i = 0; i < capacity; i++) {
            if (data[i * 4 + 3] < 1f) {
                alive++;
            }
        }
        return alive;
    }

    @Test
    @Timeout(value = 120, unit = TimeUnit.SECONDS)
    void integratesGravityAndExpiresParticles() {
        EmitterAsset fall = new EmitterAsset("fall", VfxSimTarget.GPU, 1, 100, 10f, false, List.of(
                VfxModule.of(VfxModuleType.SPAWN_RATE, Map.of("rate", new VfxParam.FloatValue(0f))),
                VfxModule.of(VfxModuleType.SPAWN_BURST, Map.of("count", new VfxParam.IntValue(40))),
                VfxModule.of(VfxModuleType.INIT_LIFETIME, Map.of("min", new VfxParam.FloatValue(1f),
                        "max", new VfxParam.FloatValue(1f))),
                VfxModule.of(VfxModuleType.UPDATE_GRAVITY),
                VfxModule.of(VfxModuleType.RENDER_SPRITE)));
        GlParticleDevice device = new GlParticleDevice();
        try (GlTestContext gl = GlTestContext.create(64, 64);
             GpuEmitterExecutor executor = new GpuEmitterExecutor(fall, 100, device)) {
            for (int i = 0; i < 5; i++) {
                executor.update(0.1f);
            }
            float[] data = new float[400];
            device.readPositionAge(data);
            assertEquals(40, alive(device, 100));
            // semi-implizites Euler: y = -g·dt²·(1+2+3+4+5)
            assertEquals(-9.81f * 0.01f * 15f, data[1], 1e-4f);
            assertEquals(0.5f, data[3], 1e-5f);
            for (int i = 0; i < 6; i++) {
                executor.update(0.1f);
            }
            assertEquals(0, alive(device, 100));
            gl.assertNoGlError();
        }
    }

    @Test
    @Timeout(value = 120, unit = TimeUnit.SECONDS)
    void fiveHundredThousandParticlesRenderWithoutHeapAllocation() {
        int count = GpuParticleSimulator.DEFAULT_CAPACITY;
        GlParticleDevice device = new GlParticleDevice();
        try (GlTestContext gl = GlTestContext.create(64, 64);
             GpuParticleSimulator simulator = new GpuParticleSimulator(burst(count), count, device)) {
            int texture = GlPassSupport.texture(GL30.GL_RGBA8, 1920, 1080, GL11.GL_RGBA, null);
            GlPassSupport.framebuffer(texture, 1920, 1080);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE);
            for (int i = 0; i < 60; i++) {
                simulator.step(1f / 60f);
                simulator.draw();
            }
            GL11.glFinish();
            assertEquals(count, alive(device, count));
            ThreadMXBean bean = (ThreadMXBean) ManagementFactory.getThreadMXBean();
            long thread = Thread.currentThread().threadId();
            long baseline = Long.MAX_VALUE;
            long allocated = Long.MAX_VALUE;
            long best = Long.MAX_VALUE;
            for (int round = 0; round < 5; round++) {
                long a = bean.getThreadAllocatedBytes(thread);
                long b = bean.getThreadAllocatedBytes(thread);
                baseline = Math.min(baseline, b - a);
                long t0 = System.nanoTime();
                for (int i = 0; i < 60; i++) {
                    simulator.step(1f / 60f);
                    simulator.draw();
                    GL11.glFinish();
                }
                best = Math.min(best, (System.nanoTime() - t0) / 60);
                allocated = Math.min(allocated, bean.getThreadAllocatedBytes(thread) - b);
            }
            System.out.println("#1441 500.000 Partikel: " + best + " ns je Frame (inkl. glFinish), Heap je 60 Frames: "
                    + allocated + " B (Messrauschen " + baseline + " B), " + gl.renderer());
            int cores = Runtime.getRuntime().availableProcessors();
            double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
            if (cores >= 8 && load >= 0 && load < 0.5 * cores) {
                assertTrue(best < 16_666_667L, "60 FPS: " + best);
            }
            assertTrue(allocated < 1024, "0 KB Heap: " + allocated);
            gl.assertNoGlError();
        }
    }

    @Test
    @Timeout(value = 120, unit = TimeUnit.SECONDS)
    void measuresOneMillionParticleUpdate() {
        int count = 1_000_000;
        GlParticleDevice device = new GlParticleDevice();
        try (GlTestContext gl = GlTestContext.create(64, 64);
             GpuEmitterExecutor executor = new GpuEmitterExecutor(burst(count), count, device)) {
            for (int i = 0; i < 20; i++) {
                executor.update(1f / 60f);
            }
            GL11.glFinish();
            assertEquals(count, alive(device, count));
            // GL_TIME_ELAPSED liefert auf Apple für reine Vertex-/Feedback-Arbeit unbrauchbare (auch negative) Werte;
            // gemessen wird daher zusätzlich die Wanduhr über 20 Updates samt glFinish.
            long query = gl.gpuTimeNanos(() -> executor.update(1f / 60f));
            GL11.glFinish();
            long best = Long.MAX_VALUE;
            for (int round = 0; round < 10; round++) {
                long t0 = System.nanoTime();
                for (int i = 0; i < 20; i++) {
                    executor.update(1f / 60f);
                }
                GL11.glFinish();
                best = Math.min(best, (System.nanoTime() - t0) / 20);
            }
            System.out.println("#4842 1 Mio. Partikel, Update: " + best + " ns Wanduhr (Ziel 500000 ns GPU), "
                    + "Timer-Query: " + query + " ns");
            assertEquals(count, alive(device, count));
            gl.assertNoGlError();
        }
    }
}
