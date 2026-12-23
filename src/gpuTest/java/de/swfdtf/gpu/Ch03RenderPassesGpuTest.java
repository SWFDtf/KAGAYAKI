package de.swfdtf.gpu;

import de.swfdtf.graphics.AnalogFilmPass;
import de.swfdtf.graphics.AtlasDefragmenter;
import de.swfdtf.graphics.AtlasGutterGenerator;
import de.swfdtf.graphics.BindlessTexturePool;
import de.swfdtf.graphics.DynamicScalePass;
import de.swfdtf.graphics.DynamicTextureAtlas;
import de.swfdtf.graphics.FrontToBackSorter;
import de.swfdtf.graphics.GlStateTracker;
import de.swfdtf.graphics.GpuDebugMarker;
import de.swfdtf.graphics.LaplacianToneMap;
import de.swfdtf.graphics.ObjectMotionBlurPass;
import de.swfdtf.graphics.RenderGraphProfiler;
import de.swfdtf.graphics.Taa2DPass;
import de.swfdtf.graphics.TemporalAntiAliasing;
import de.swfdtf.graphics.VelocityBuffer2D;
import de.swfdtf.graphics.VirtualTileMap2D;
import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Ch03RenderPassesGpuTest {

    private static float[] rgba(float[] rgb) {
        float[] out = new float[rgb.length / 3 * 4];
        for (int i = 0; i < rgb.length / 3; i++) {
            System.arraycopy(rgb, i * 3, out, i * 4, 3);
            out[i * 4 + 3] = 1f;
        }
        return out;
    }

    private static int floatTex(int w, int h, float[] data) {
        return GlPassSupport.texture(GL30.GL_RGBA32F, w, h, GL11.GL_RGBA, data);
    }

    private static int[] target(int w, int h) {
        int tex = floatTex(w, h, null);
        return new int[] {tex, GlPassSupport.framebuffer(tex, w, h)};
    }

    private static float[] read(int fbo, int w, int h) {
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        return GlPassSupport.read(w, h, GL11.GL_RGBA, 4);
    }

    private static int solid(String body) {
        return GlPassSupport.program(GlPassSupport.FULLSCREEN_VERTEX,
                "#version 330 core\nuniform vec4 uColor;\nuniform int uIter;\nout vec4 color;\nvoid main() {\n"
                        + body + "\n}\n");
    }

    private static void fullscreen(int program, int vao, float r, float g, float b) {
        GL20.glUseProgram(program);
        GL20.glUniform4f(GL20.glGetUniformLocation(program, "uColor"), r, g, b, 1f);
        GL30.glBindVertexArray(vao);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
    }

    @Test
    void filmPassMatchesCpuReference() {
        try (GlTestContext gl = GlTestContext.create(64, 32);
             AnalogFilmPass.GlPass pass = new AnalogFilmPass.GlPass()) {
            float[] rgb = new float[64 * 32 * 3];
            for (int i = 0; i < 64 * 32; i++) {
                Arrays.fill(rgb, i * 3, i * 3 + 3, i % 64 >= 20 && i % 64 < 44 ? 0.9f : 0.1f);
            }
            AnalogFilmPass.Settings s = new AnalogFilmPass.Settings(0.3f, 0.5f, 0.05f, 1.5f, 3);
            int src = floatTex(64, 32, rgba(rgb));
            int[] dst = target(64, 32);
            pass.render(src, dst[1], 64, 32, 7, s);
            float[] out = read(dst[1], 64, 32);
            assertArrayEquals(rgba(AnalogFilmPass.apply(rgb, 64, 32, 7, s)), out, 1e-4f);
            gl.assertNoGlError();
        }
    }

    @Test
    void mipLevelThreeShowsNoNeighbourColour() {
        try (GlTestContext gl = GlTestContext.create(64, 64);
             DynamicTextureAtlas atlas = AtlasGutterGenerator.createAtlas(256, 256)) {
            int[][] sizes = {{13, 7}, {21, 19}, {9, 30}, {33, 11}, {5, 5}, {40, 17}};
            for (int i = 0; i < sizes.length; i++) {
                byte[] data = new byte[sizes[i][0] * sizes[i][1] * 4];
                for (int p = 0; p < data.length; p += 4) {
                    data[p + i % 3] = (byte) 255;
                    data[p + 3] = (byte) 255;
                }
                AtlasGutterGenerator.pack(atlas, "s" + i, sizes[i][0], sizes[i][1], data);
            }
            atlas.uploadToOpenGl();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, atlas.getGlTextureId());
            GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR_MIPMAP_NEAREST);
            int program = GlPassSupport.program(GlPassSupport.FULLSCREEN_VERTEX, """
                    #version 330 core
                    uniform sampler2D uAtlas;
                    uniform vec4 uRect;
                    in vec2 vUv;
                    out vec4 color;
                    void main() {
                        color = textureLod(uAtlas, uRect.xy + vUv * uRect.zw, 3.0);
                    }
                    """);
            int vao = GL30.glGenVertexArrays();
            for (int i = 0; i < sizes.length; i++) {
                int[] dst = target(64, 64);
                Rect2f uv = AtlasGutterGenerator.contentUv(atlas, "s" + i, sizes[i][0], sizes[i][1]);
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, atlas.getGlTextureId());
                GL20.glUseProgram(program);
                GL20.glUniform4f(GL20.glGetUniformLocation(program, "uRect"), uv.x(), uv.y(), uv.width(),
                        uv.height());
                GL30.glBindVertexArray(vao);
                GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
                float[] out = read(dst[1], 64, 64);
                for (int p = 0; p < 64 * 64; p++) {
                    for (int k = 0; k < 3; k++) {
                        assertEquals(k == i % 3 ? 1f : 0f, out[p * 4 + k], 0.005f, "Sprite " + i);
                    }
                }
            }
            gl.assertNoGlError();
        }
    }

    @Test
    void scaledSceneKeepsUiNative() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            DynamicScalePass scale = new DynamicScalePass(64, 64);
            for (int i = 0; i < 10; i++) {
                scale.onFrameTime(100_000_000L);
            }
            assertEquals(32, scale.sceneWidth());
            int[] dst = target(64, 64);
            try (DynamicScalePass.GlPass pass = new DynamicScalePass.GlPass(scale)) {
                pass.beginScene();
                GL11.glClearColor(0f, 1f, 0f, 1f);
                GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
                pass.present(dst[1]);
                GL11.glEnable(GL11.GL_SCISSOR_TEST);
                GL11.glScissor(11, 0, 1, 64);
                GL11.glClearColor(1f, 0f, 0f, 1f);
                GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
                GL11.glDisable(GL11.GL_SCISSOR_TEST);
                float[] out = read(dst[1], 64, 64);
                assertEquals(1f, out[(5 * 64 + 63) * 4 + 1], 0.01f, "Szene füllt das native Ziel");
                assertEquals(1f, out[(5 * 64 + 11) * 4], 0f);
                assertEquals(0f, out[(5 * 64 + 10) * 4], 0f, "UI 1 px scharf");
                assertEquals(0f, out[(5 * 64 + 12) * 4], 0f);
            }
            gl.assertNoGlError();
        }
    }

    @Test
    void arrayPathWorksOnAppleSilicon() {
        try (GlTestContext gl = GlTestContext.create(16, 16);
             BindlessTexturePool pool = new BindlessTexturePool(2)) {
            assertEquals(GL.getCapabilities().GL_ARB_bindless_texture ? BindlessTexturePool.Path.BINDLESS
                    : BindlessTexturePool.Path.TEXTURE_2D_ARRAY, pool.path());
            System.out.println("#1504: " + gl.renderer() + " -> " + pool.path());
            List<BindlessTexturePool.Ref> refs = new ArrayList<>();
            for (int i = 0; i < 3; i++) {
                ByteBuffer data = BufferUtils.createByteBuffer(8 * 8 * 4);
                for (int p = 0; p < 64; p++) {
                    data.put(p * 4, (byte) (50 * (i + 1))).put(p * 4 + 3, (byte) 255);
                }
                refs.add(pool.register(8, 8, data));
            }
            if (pool.path() == BindlessTexturePool.Path.TEXTURE_2D_ARRAY) {
                assertEquals(2, pool.pageCount());
                GL11.glBindTexture(GL30.GL_TEXTURE_2D_ARRAY, refs.get(1).texture());
                ByteBuffer all = BufferUtils.createByteBuffer(8 * 8 * 2 * 4);
                GL11.glGetTexImage(GL30.GL_TEXTURE_2D_ARRAY, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, all);
                assertEquals(100, all.get(refs.get(1).layer() * 256) & 0xFF);
            }
            gl.assertNoGlError();
        }
    }

    @Test
    void trackedStateRendersIdenticallyWithFarFewerCalls() {
        try (GlTestContext gl = GlTestContext.create(32, 32)) {
            int a = solid("color = uColor;");
            int b = solid("color = uColor.bgra;");
            int vao = GL30.glGenVertexArrays();
            int[] one = target(32, 32);
            int[] two = target(32, 32);
            GlStateTracker.Calls real = GlStateTracker.openGl();
            GlStateTracker tracker = new GlStateTracker(real);
            float[][] images = new float[2][];
            for (int run = 0; run < 2; run++) {
                for (int[] t : new int[][] {one, two}) {
                    GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, t[1]);
                    GL11.glClearColor(0f, 0f, 0f, 0f);
                    GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
                }
                GL11.glViewport(0, 0, 32, 32);
                tracker.invalidate();
                for (int i = 0; i < 200; i++) {
                    int fbo = (i / 25 % 2 == 0 ? one : two)[1];
                    int program = i / 4 % 2 == 0 ? a : b;
                    int destination = i / 5 % 2 == 0 ? GL11.GL_ONE_MINUS_SRC_ALPHA : GL11.GL_ONE;
                    if (run == 0) {
                        real.bindFramebuffer(fbo);
                        real.useProgram(program);
                        real.blend(true);
                        real.blendFunc(GL11.GL_ONE, destination);
                    } else {
                        tracker.bindFramebuffer(fbo);
                        tracker.useProgram(program);
                        tracker.blend(true);
                        tracker.blendFunc(GL11.GL_ONE, destination);
                    }
                    GL20.glUniform4f(GL20.glGetUniformLocation(program, "uColor"), (i % 7) / 7f, 0.3f, 0.1f, 0.5f);
                    GL30.glBindVertexArray(vao);
                    GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
                }
                images[run] = read(two[1], 32, 32);
            }
            assertArrayEquals(images[0], images[1], 0f);
            assertTrue(tracker.issuedCalls() <= tracker.requestedCalls() * 0.3);
            gl.assertNoGlError();
        }
    }

    private static void upload(AtlasDefragmenter.GlCopier copier, AtlasDefragmenter.Slot slot, int id) {
        ByteBuffer data = BufferUtils.createByteBuffer(slot.width() * slot.height() * 4);
        for (int p = 0; p < slot.width() * slot.height(); p++) {
            data.put((byte) id).put((byte) (id >> 8)).put((byte) 7).put((byte) 255);
        }
        data.flip();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, copier.frontTexture());
        GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, slot.x(), slot.y(), slot.width(), slot.height(), GL11.GL_RGBA,
                GL11.GL_UNSIGNED_BYTE, data);
    }

    @Test
    void defragStepStaysUnderHalfMillisecond() {
        try (GlTestContext gl = GlTestContext.create(16, 16);
             AtlasDefragmenter.GlCopier copier = new AtlasDefragmenter.GlCopier(2048)) {
            AtlasDefragmenter d = new AtlasDefragmenter(2048, 8192, copier);
            int n = 0;
            for (AtlasDefragmenter.Slot s = d.allocate("s0", 128, 96); s != null;
                    s = d.allocate("s" + n, 128, 96)) {
                upload(copier, s, n++);
            }
            List<Long> synced = new ArrayList<>();
            List<Long> cpu = new ArrayList<>();
            List<Long> empty = new ArrayList<>();
            for (int round = 0; round < 2; round++) {
                for (int i = 0; i < n; i += 5) {
                    d.free("s" + i);
                    d.free("s" + (i + 2));
                }
                d.startDefrag();
                while (d.isRunning()) {
                    GL11.glFinish();
                    long start = System.nanoTime();
                    d.step();
                    long issued = System.nanoTime() - start;
                    GL11.glFinish();
                    long done = System.nanoTime() - start;
                    long idle = System.nanoTime();
                    GL11.glFinish();
                    if (round == 1) {
                        cpu.add(issued);
                        synced.add(done);
                        empty.add(System.nanoTime() - idle);
                    }
                }
                ByteBuffer pixel = BufferUtils.createByteBuffer(4);
                GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, copier.frontFramebuffer());
                for (int i = 0; i < n; i++) {
                    AtlasDefragmenter.Slot s = d.slot("s" + i);
                    if (s == null) {
                        continue;
                    }
                    for (int[] at : new int[][] {{s.x(), s.y()}, {s.x() + 127, s.y() + 95}}) {
                        GL11.glReadPixels(at[0], at[1], 1, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixel);
                        assertEquals(i, (pixel.get(0) & 0xFF) | (pixel.get(1) & 0xFF) << 8, "Sprite " + i);
                    }
                }
                for (int i = 0; i < n; i++) {
                    if (d.slot("s" + i) == null) {
                        upload(copier, d.allocate("s" + i, 128, 96), i);
                    }
                }
            }
            synced.sort(null);
            cpu.sort(null);
            empty.sort(null);
            long p95 = synced.get(synced.size() * 95 / 100);
            System.out.println("#1506: Bilder " + synced.size() + ", inkl. glFinish Median/p95/Max ns "
                    + synced.get(synced.size() / 2) + "/" + p95 + "/" + synced.get(synced.size() - 1)
                    + ", CPU Max " + cpu.get(cpu.size() - 1) + ", leeres glFinish Median/Max "
                    + empty.get(empty.size() / 2) + "/" + empty.get(empty.size() - 1));
            assertTrue(cpu.get(cpu.size() - 1) < 500_000L, "CPU-Maximum");
            assertTrue(p95 < 500_000L, "p95 " + p95);
            gl.assertNoGlError();
        }
    }

    @Test
    void frontToBackHalvesShadedSamples() {
        try (GlTestContext gl = GlTestContext.create(128, 128)) {
            int program = GlPassSupport.program("""
                    #version 330 core
                    uniform float uZ;
                    void main() {
                        vec2 p = vec2(float((gl_VertexID << 1) & 2), float(gl_VertexID & 2));
                        gl_Position = vec4(p * 2.0 - 1.0, uZ, 1.0);
                    }
                    """, """
                    #version 330 core
                    out vec4 color;
                    void main() {
                        color = vec4(1.0);
                    }
                    """);
            int depth = GL30.glGenRenderbuffers();
            int[] dst = target(128, 128);
            GL30.glBindRenderbuffer(GL30.GL_RENDERBUFFER, depth);
            GL30.glRenderbufferStorage(GL30.GL_RENDERBUFFER, GL30.GL_DEPTH_COMPONENT24, 128, 128);
            GL30.glFramebufferRenderbuffer(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL30.GL_RENDERBUFFER,
                    depth);
            int vao = GL30.glGenVertexArrays();
            GL30.glBindVertexArray(vao);
            GL20.glUseProgram(program);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            List<Float> layers = List.of(0.8f, 0.5f, 0.2f);
            long[] samples = new long[2];
            for (int run = 0; run < 2; run++) {
                List<Float> order = run == 0 ? layers : FrontToBackSorter.sort(layers, z -> z, z -> true);
                GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_COLOR_BUFFER_BIT);
                int query = GL15.glGenQueries();
                GL15.glBeginQuery(GL15.GL_SAMPLES_PASSED, query);
                for (float z : order) {
                    GL20.glUniform1f(GL20.glGetUniformLocation(program, "uZ"), z);
                    GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
                }
                GL15.glEndQuery(GL15.GL_SAMPLES_PASSED);
                samples[run] = GL15.glGetQueryObjecti(query, GL15.GL_QUERY_RESULT);
            }
            System.out.println("#1507: ARB_pipeline_statistics_query="
                    + GL.getCapabilities().GL_ARB_pipeline_statistics_query + ", GL_SAMPLES_PASSED " + samples[0] + " -> " + samples[1]);
            assertTrue(samples[1] < samples[0] * 0.5);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            gl.assertNoGlError();
        }
    }

    @Test
    void passTimesPlusOverheadMatchFrameWithinFivePercent() {
        try (GlTestContext gl = GlTestContext.create(16, 16)) {
            int program = solid("float a = 0.0; for (int i = 0; i < uIter; i++) { a += sin(float(i) + a "
                    + "+ gl_FragCoord.x); } color = vec4(fract(a)) + uColor;");
            int vao = GL30.glGenVertexArrays();
            int[][] targets = {target(1024, 1024), target(1024, 1024), target(1024, 1024)};
            int scaleLoad = 4;
            int[] iterations = {120 * scaleLoad, 60 * scaleLoad, 30 * scaleLoad};
            RenderGraphProfiler profiler = new RenderGraphProfiler(RenderGraphProfiler.openGl());
            List<Long> frames = new ArrayList<>();
            List<Long> accounted = new ArrayList<>();
            GL11.glViewport(0, 0, 1024, 1024);
            for (int f = 0; f < 80; f++) {
                profiler.beginFrame();
                for (int p = 0; p < 3; p++) {
                    int pass = p;
                    profiler.pass("Pass" + p, 1024 * 1024, 16 << 20, 1, () -> {
                        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, targets[pass][1]);
                        GL20.glUseProgram(program);
                        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uIter"), iterations[pass]);
                        fullscreen(program, vao, 0f, 0f, 0f);
                    });
                }
                profiler.endFrame();
                GL11.glFinish();
                profiler.collect();
                if (f >= 20 && f % 2 == 1) {
                    frames.add(profiler.timeline().frameNanos());
                    accounted.add(profiler.timeline().accountedNanos());
                }
            }
            frames.sort(null);
            accounted.sort(null);
            System.out.println("#1508: Frames " + frames + " Summen " + accounted + " Overhead "
                    + profiler.timeline().overheadNanos());
            double frame = frames.get(frames.size() / 2);
            double sum = accounted.get(accounted.size() / 2);
            System.out.println("#1508: Frame " + frame + " ns, Passes+Overhead " + sum + " ns, "
                    + profiler.hudRows());
            assertEquals(1.0, sum / frame, 0.05);
            for (RenderGraphProfiler.PassStats stats : profiler.timeline().passes()) {
                assertTrue(stats.nanos() > 0, stats.toString());
            }
            assertEquals(1.0, profiler.timeline().passes().get(0).overdraw(), 0.001);
            gl.assertNoGlError();
        }
    }

    @Test
    void debugMarkerIsHarmlessOnThisDriver() {
        try (GlTestContext gl = GlTestContext.create(16, 16)) {
            GpuDebugMarker marker = GpuDebugMarker.openGl();
            try (GpuDebugMarker.Group outer = marker.group("Frame"); GpuDebugMarker.Group inner = marker.group("A")) {
                GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            }
            System.out.println("#1510: KHR_debug aktiv = " + marker.isActive());
            gl.assertNoGlError();
        }
    }

    @Test
    void fastPanOverWholeMapStaysUnder128Mb() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int[] dst = target(640, 360);
            assertThrows(IllegalArgumentException.class,
                    () -> new VirtualTileMap2D.GlPass(640, 360, 512, (level, x, y) -> 0));
            try (VirtualTileMap2D.GlPass map = new VirtualTileMap2D.GlPass(640, 360, 64,
                    (level, x, y) -> level << 16 | 0x40 << 8 | 0x80)) {
                long peak = 0;
                for (int i = 0; i <= 120; i++) {
                    float c = i * 32768f / 120f;
                    map.render(c, c, 1f, 4, dst[1]);
                    peak = Math.max(peak, map.vramBytes());
                    assertTrue(map.cache().residentCount() <= 64);
                }
                for (int i = 0; i < 6; i++) {
                    map.render(10000f, 20000f, 1f, 8, dst[1]);
                }
                float[] out = read(dst[1], 640, 360);
                System.out.println("#1512: Spitzen-VRAM " + peak + " Bytes");
                assertTrue(peak <= 128L * 1024 * 1024);
                for (int p = 0; p < 640 * 360; p += 997) {
                    assertEquals(0f, out[p * 4], 0.01f, "Stufe 0 geladen");
                    assertEquals(0x80 / 255f, out[p * 4 + 2], 0.01f);
                }
                map.render(16384f, 16384f, 64f, 8, dst[1]);
                assertEquals(6 / 255f, read(dst[1], 640, 360)[(180 * 640 + 320) * 4], 0.001f, "Mip-Stufe 6");
            }
            gl.assertNoGlError();
        }
    }

    @Test
    void velocityTaaAndMotionBlurOnGpu() {
        try (GlTestContext gl = GlTestContext.create(64, 16);
             VelocityBuffer2D.GlPass velocity = new VelocityBuffer2D.GlPass(64, 16);
             ObjectMotionBlurPass.GlPass blur = new ObjectMotionBlurPass.GlPass();
             Taa2DPass.GlPass taa = new Taa2DPass.GlPass(64, 16)) {
            VelocityBuffer2D.Quad still = new VelocityBuffer2D.Quad(1, 4, 6, 6);
            VelocityBuffer2D.Motion fast = new VelocityBuffer2D.Motion(new VelocityBuffer2D.Quad(20, 4, 6, 6),
                    new VelocityBuffer2D.Quad(30, 4, 6, 6));
            velocity.render(List.of(new VelocityBuffer2D.Motion(still, still), fast));
            float[] v = read(velocity.framebuffer(), 64, 16);
            assertEquals(0f, v[(6 * 64 + 3) * 4], 0f);
            assertEquals(0f, v[(6 * 64 + 3) * 4 + 1], 0f);
            assertEquals(10f, v[(6 * 64 + 33) * 4], 0f);
            assertEquals(0f, v[(6 * 64 + 33) * 4 + 1], 0f);

            float[] background = new float[64 * 16 * 3];
            for (int i = 0; i < 64 * 16; i++) {
                Arrays.fill(background, i * 3, i * 3 + 3, (i + i / 64) % 2 * 0.5f);
            }
            float[] sprite = new float[6 * 6 * 4];
            Arrays.fill(sprite, 1f);
            int spriteTex = floatTex(6, 6, sprite);
            int[] dst = target(64, 16);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, dst[0]);
            GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 64, 16, GL11.GL_RGBA, GL11.GL_FLOAT,
                    rgba(background));
            blur.render(spriteTex, fast, dst[1], 64, 16);
            float[] out = read(dst[1], 64, 16);
            ObjectMotionBlurPass.composite(background, 64, 16, sprite, fast);
            assertArrayEquals(rgba(background), out, 1e-4f);

            TemporalAntiAliasing.Params params = TemporalAntiAliasing.Params.defaults();
            velocity.render(List.of());
            float[] white = new float[64 * 16 * 4];
            Arrays.fill(white, 1f);
            int current = floatTex(64, 16, white);
            taa.resolve(current, velocity.texture(), params);
            taa.resolve(current, velocity.texture(), params);
            assertEquals(1f, read(taa.resultFramebuffer(), 64, 16)[0], 0.01f);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
            GL12.glBindTexture(GL11.GL_TEXTURE_2D, 0);
            gl.assertNoGlError();
        }
    }

    @Test
    void laplacianPyramidMatchesCpuReference() {
        try (GlTestContext gl = GlTestContext.create(16, 16);
             LaplacianToneMap.GlPass pass = new LaplacianToneMap.GlPass(64, 32)) {
            float[] hdr = new float[64 * 32 * 3];
            for (int i = 0; i < 64 * 32; i++) {
                float base = i % 64 < 32 ? 0.006f : 6f;
                Arrays.fill(hdr, i * 3, i * 3 + 3, i % 4 < 2 ? 2 * base : base);
            }
            int src = floatTex(64, 32, rgba(hdr));
            int[] dst = target(64, 32);
            pass.render(src, dst[1], LaplacianToneMap.Params.defaults());
            assertArrayEquals(rgba(LaplacianToneMap.apply(hdr, 64, 32, LaplacianToneMap.Params.defaults())),
                    read(dst[1], 64, 32), 0.01f);
            gl.assertNoGlError();
        }
    }

    @Test
    void gpuTaaStopsThinLineFlickerThroughItsOwnJitter() {
        try (GlTestContext gl = GlTestContext.create(64, 8);
             VelocityBuffer2D.GlPass velocity = new VelocityBuffer2D.GlPass(64, 8);
             Taa2DPass.GlPass taa = new Taa2DPass.GlPass(64, 8)) {
            int program = GlPassSupport.program(GlPassSupport.FULLSCREEN_VERTEX, """
                    #version 330 core
                    uniform float uOffset;
                    out vec4 color;
                    void main() {
                        color = vec4(vec3(mod(floor(gl_FragCoord.x + uOffset), 8.0) == 3.0 ? 1.0 : 0.0), 1.0);
                    }
                    """);
            int vao = GL30.glGenVertexArrays();
            int[] image = target(64, 8);
            float[] ortho = {2f / 64, 0, 0, 0, 0, 2f / 8, 0, 0, 0, 0, -1, 0, -1, -1, 0, 1};
            velocity.render(List.of());
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, velocity.texture());
            float[] slow = new float[64 * 8 * 2];
            for (int i = 0; i < 64 * 8; i++) {
                slow[i * 2] = -0.1f;
            }
            GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 64, 8, GL30.GL_RG, GL11.GL_FLOAT, slow);
            double rawJump = 0;
            double taaJump = 0;
            float[] lastRaw = null;
            float[] last = null;
            for (int f = 0; f < 100; f++) {
                float shift = (taa.jitteredOrtho(ortho)[12] - ortho[12]) * 32f;
                float[][] out = new float[2][];
                GL30.glBindVertexArray(vao);
                GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, image[1]);
                GL11.glViewport(0, 0, 64, 8);
                GL20.glUseProgram(program);
                GL20.glUniform1f(GL20.glGetUniformLocation(program, "uOffset"), f * 0.1f);
                GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
                out[0] = read(image[1], 64, 8);
                GL20.glUniform1f(GL20.glGetUniformLocation(program, "uOffset"), f * 0.1f - shift);
                GL30.glBindVertexArray(vao);
                GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
                taa.resolve(image[0], velocity.texture(), TemporalAntiAliasing.Params.defaults());
                out[1] = read(taa.resultFramebuffer(), 64, 8);
                if (f > 40) {
                    for (int x = 8; x < 56; x++) {
                        rawJump = Math.max(rawJump, Math.abs(out[0][x * 4] - lastRaw[x * 4]));
                        taaJump = Math.max(taaJump, Math.abs(out[1][x * 4] - last[x * 4]));
                    }
                }
                lastRaw = out[0];
                last = out[1];
            }
            System.out.println("#1513: GPU-Sprung ohne/mit TAA " + rawJump + "/" + taaJump);
            assertEquals(1.0, rawJump, 1e-6);
            assertTrue(taaJump < 0.3, "Flimmern " + taaJump);
            gl.assertNoGlError();
        }
    }
}
