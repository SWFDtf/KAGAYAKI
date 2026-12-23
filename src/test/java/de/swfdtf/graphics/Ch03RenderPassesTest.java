package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Ch03RenderPassesTest {

    private static float[] gray(int w, int h, java.util.function.IntBinaryOperator milli) {
        float[] out = new float[w * h * 3];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                for (int k = 0; k < 3; k++) {
                    out[(y * w + x) * 3 + k] = milli.applyAsInt(x, y) / 1000f;
                }
            }
        }
        return out;
    }

    @Test
    void halationOnlyAlongStrongContrastEdges() {
        AnalogFilmPass.Settings s = new AnalogFilmPass.Settings(0.3f, 0.5f, 0f, 0f, 1);
        float[] hard = gray(64, 32, (x, y) -> x >= 20 && x < 44 ? 900 : 100);
        float[] mask = AnalogFilmPass.halationMask(hard, 64, 32, s);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 64; x++) {
                boolean dark = x >= 16 && x < 20 || x >= 44 && x < 48;
                assertEquals(dark, mask[y * 64 + x] > 0f, "x=" + x);
            }
        }
        float[] out = AnalogFilmPass.apply(hard, 64, 32, 3, s);
        assertEquals(0.9f, out[(3 * 64 + 30) * 3], 0f, "Innenfläche unverändert");
        assertTrue(out[(5 * 64 + 19) * 3] > out[(5 * 64 + 19) * 3 + 2], "roter Hof");
        for (float[] calm : new float[][] {gray(64, 32, (x, y) -> x * 15), gray(64, 32, (x, y) -> x < 30 ? 100 : 350),
                gray(64, 32, (x, y) -> 800)}) {
            for (float m : AnalogFilmPass.halationMask(calm, 64, 32, s)) {
                assertEquals(0f, m, 0f);
            }
        }
        float[] weave = AnalogFilmPass.weaveOffset(5, new AnalogFilmPass.Settings(0.3f, 0f, 0f, 1.5f, 7));
        assertTrue(Math.abs(weave[0]) <= 1.5f && Math.abs(weave[1]) <= 1.5f);
    }

    @Test
    void gutterExtrudesEdgePixelsAndAligns() {
        byte[] sprite = new byte[13 * 7 * 4];
        java.util.Arrays.fill(sprite, (byte) 50);
        AtlasGutterGenerator.Padded p = AtlasGutterGenerator.extrude(13, 7, sprite);
        assertEquals(32, p.width());
        assertEquals(24, p.height());
        for (byte b : p.rgba()) {
            assertEquals(50, b);
        }
    }

    @Test
    void sceneScaleConvergesUntilTargetHoldsAndStopsAtHalf() {
        DynamicScalePass pass = new DynamicScalePass(1920, 1080);
        float s = 1f;
        for (int i = 0; i < 60; i++) {
            float next = pass.onFrameTime((long) (30_000_000L * s * s));
            assertTrue(next >= 0.5f && next <= 1f);
            s = next;
        }
        assertTrue(30_000_000L * s * s <= DynamicScalePass.TARGET_NANOS, "Faktor " + s);
        assertTrue(s > 0.6f);
        assertEquals(Math.round(1920 * s), pass.sceneWidth(), 1);
        for (int i = 0; i < 20; i++) {
            s = pass.onFrameTime(200_000_000L);
        }
        assertEquals(0.5f, s, 0f);
    }

    @Test
    void stateTrackerDropsAtLeastSeventyPercentAndRebindsDeletedIds() {
        List<String> log = new ArrayList<>();
        GlStateTracker t = new GlStateTracker(new GlStateTracker.Calls() {
            @Override
            public void useProgram(int p) {
                log.add("p" + p);
            }

            @Override
            public void bindFramebuffer(int f) {
                log.add("f" + f);
            }

            @Override
            public void blend(boolean e) {
                log.add("b" + e);
            }

            @Override
            public void blendFunc(int s, int d) {
                log.add("bf");
            }
        });
        for (int i = 0; i < 1000; i++) {
            t.bindFramebuffer(i / 500);
            t.useProgram(1 + i / 100);
            t.blend(true);
            t.blendFunc(1, i % 250 < 200 ? 771 : 1);
        }
        assertTrue(t.issuedCalls() <= t.requestedCalls() * 0.3, t.issuedCalls() + "/" + t.requestedCalls());
        int before = log.size();
        t.useProgram(10);
        assertEquals(before, log.size());
        t.programDeleted(10);
        t.useProgram(10);
        assertEquals(before + 1, log.size());
    }

    private static final class ArrayCopier implements AtlasDefragmenter.Copier {
        private int[] front = new int[256 * 256];
        private int[] back = new int[256 * 256];

        @Override
        public void copy(int sx, int sy, int dx, int dy, int w, int h) {
            for (int y = 0; y < h; y++) {
                System.arraycopy(front, (sy + y) * 256 + sx, back, (dy + y) * 256 + dx, w);
            }
        }

        @Override
        public void swap() {
            int[] t = front;
            front = back;
            back = t;
        }
    }

    private static void paint(ArrayCopier c, AtlasDefragmenter.Slot s, int id) {
        for (int y = 0; y < s.height(); y++) {
            java.util.Arrays.fill(c.front, (s.y() + y) * 256 + s.x(), (s.y() + y) * 256 + s.x() + s.width(), id);
        }
    }

    @Test
    void defragmentationReclaimsFortyPercentWithinBudget() {
        ArrayCopier copier = new ArrayCopier();
        AtlasDefragmenter d = new AtlasDefragmenter(256, 4096, copier);
        Map<String, Integer> live = new HashMap<>();
        for (int i = 0; i < 60; i++) {
            paint(copier, d.allocate("s" + i, 32, 24), i + 1);
            live.put("s" + i, i + 1);
        }
        for (int i = 0; i < 60; i += 5) {
            for (String k : new String[] {"s" + i, "s" + (i + 2)}) {
                d.free(k);
                live.remove(k);
            }
        }
        assertTrue(d.fragmentation() >= 0.4, "vorher " + d.fragmentation());
        int rows = d.freeRows();
        d.startDefrag();
        AtlasDefragmenter.Slot old = d.slot("s59");
        assertTrue(d.step() <= 4096);
        assertEquals(old, d.slot("s59"), "UVs erst nach dem Kopieren umschalten");
        paint(copier, d.allocate("neu", 16, 16), 99);
        live.put("neu", 99);
        d.free("s1");
        live.remove("s1");
        for (int i = 0; d.isRunning(); i++) {
            assertTrue(d.step() <= 4096);
            assertTrue(i < 100);
        }
        assertTrue(d.freeRows() > rows);
        assertTrue(d.fragmentation() < 0.15, "nachher " + d.fragmentation());
        live.forEach((k, id) -> {
            AtlasDefragmenter.Slot s = d.slot(k);
            assertNotNull(s);
            assertEquals(id.intValue(), copier.front[s.y() * 256 + s.x()]);
            assertEquals(id.intValue(), copier.front[(s.y() + s.height() - 1) * 256 + s.x() + s.width() - 1]);
        });
    }

    @Test
    void opaqueFrontToBackThenTransparentBackToFront() {
        List<String> order = FrontToBackSorter.sort(List.of("o3", "t1", "o1", "t5", "o2"),
                v -> v.charAt(1) - '0', v -> v.startsWith("o"));
        assertEquals(List.of("o1", "o2", "o3", "t5", "t1"), order);
        assertEquals(BindlessTexturePool.Path.TEXTURE_2D_ARRAY, BindlessTexturePool.choose(false));
    }

    @Test
    void profilerAccountsPassesPlusOverheadAgainstSeparateFrameQuery() {
        Map<Integer, Long> results = new HashMap<>();
        long[] clock = {0};
        RenderGraphProfiler p = new RenderGraphProfiler(new RenderGraphProfiler.Queries() {
            private int next;
            private long start;

            @Override
            public int beginTime() {
                start = clock[0];
                return ++next;
            }

            @Override
            public void endTime() {
                results.put(next, clock[0] - start);
            }

            @Override
            public int beginSamples() {
                results.put(1000 + next, 200L);
                return 1000 + next;
            }

            @Override
            public void endSamples() {
            }

            @Override
            public boolean available(int handle) {
                return results.containsKey(handle);
            }

            @Override
            public long result(int handle) {
                return results.get(handle);
            }
        });
        for (int f = 0; f < 2; f++) {
            p.beginFrame();
            clock[0] += 50;
            p.pass("Szene", 100, 1 << 20, 3, () -> clock[0] += 700);
            p.pass("UI", 100, 1 << 10, 1, () -> clock[0] += 250);
            p.endFrame();
        }
        RenderGraphProfiler.Timeline t = p.timeline();
        assertEquals(1000, t.frameNanos());
        assertEquals(1000, t.accountedNanos());
        assertEquals(50, t.overheadNanos());
        assertEquals(2.0, t.passes().get(0).overdraw(), 0.0);
        assertEquals(3, t.passes().get(0).drawCalls());
        assertEquals(1 << 20, t.passes().get(0).vramBytes());
        assertEquals(2, p.hudRows().size());
        List<Float> bars = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        p.drawHud(new RenderGraphProfiler.HudCanvas() {
            @Override
            public void rect(float x, float y, float width, float height, float[] rgba) {
                bars.add(width);
            }

            @Override
            public void text(float x, float y, String text) {
                labels.add(text);
            }
        }, 0, 0, 1000);
        assertEquals(List.of(1000f, 700f, 250f), bars);
        assertTrue(labels.get(0).startsWith("Szene"));
    }

    @Test
    void debugMarkersNestWithClearTextNames() {
        List<String> log = new ArrayList<>();
        GpuDebugMarker m = new GpuDebugMarker(new DebugUtilsBackend() {
            @Override
            public void setObjectName(VulkanObjectType type, long handle, String name) {
            }

            @Override
            public void beginLabel(String name) {
                log.add("+" + name);
            }

            @Override
            public void endLabel() {
                log.add("-");
            }
        });
        FrameGraph2D graph = new FrameGraph2D();
        try (GpuDebugMarker.Group frame = m.group("Frame")) {
            graph.addPass("Szene", m.labeled(c -> log.add("work"))).sideEffect();
            graph.compile(java.util.Set.of(GpuTextureFormat.values())).execute();
        }
        assertEquals(List.of("+Frame", "+Szene", "work", "-", "-"), log);
        GpuDebugMarker off = new GpuDebugMarker(null);
        assertFalse(off.isActive());
        off.group("x").close();
    }

    @Test
    void tileCacheStaysInPoolAndFallsBackToCoarseTiles() {
        VirtualTileMap2D cache = new VirtualTileMap2D(24);
        for (int step = 0; step <= 200; step++) {
            float c = step * VirtualTileMap2D.WORLD_SIZE / 200f;
            var need = VirtualTileMap2D.visibleTiles(c, c, 1f, 640, 360);
            assertTrue(cache.update(need, 4).size() <= 4);
            assertTrue(cache.residentCount() <= 24);
            need.forEach(t -> assertNotNull(cache.resolve(t)));
        }
        var need = VirtualTileMap2D.visibleTiles(16000, 16000, 1f, 640, 360);
        cache.update(need, 24);
        need.forEach(t -> assertEquals(t, cache.resolve(t)));
        assertEquals(VirtualTileMap2D.root(), cache.resolve(new VirtualTileMap2D.TileId(0, 0, 127)));
    }

    private static float[] lines(int w, int h, double cameraX, double[] jitter) {
        float[] out = new float[w * h * 3];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double world = x + 0.5 - jitter[0] + cameraX;
                if (Math.floorMod((int) Math.floor(world), 8) == 3) {
                    for (int k = 0; k < 3; k++) {
                        out[(y * w + x) * 3 + k] = 1f;
                    }
                }
            }
        }
        return out;
    }

    @Test
    void thinLinesStopFlickeringUnderSlowCameraMotionWithoutGhostTrail() {
        int w = 48;
        int h = 6;
        double speed = 0.1;
        float[] velocity = new float[w * h * 2];
        for (int i = 0; i < w * h; i++) {
            velocity[i * 2] = (float) -speed;
        }
        Taa2DPass taa = new Taa2DPass(w, h, TemporalAntiAliasing.Params.defaults());
        double rawJump = 0;
        double taaJump = 0;
        float[] lastRaw = null;
        float[] last = null;
        for (int f = 0; f < 120; f++) {
            float[] raw = lines(w, h, f * speed, new double[2]);
            float[] out = taa.resolve(lines(w, h, f * speed, taa.jitter()), velocity);
            if (f > 40) {
                for (int x = 8; x < w - 8; x++) {
                    rawJump = Math.max(rawJump, Math.abs(raw[x * 3] - lastRaw[x * 3]));
                    taaJump = Math.max(taaJump, Math.abs(out[x * 3] - last[x * 3]));
                    double dist = Math.abs(Math.floorMod((int) Math.floor(x + 0.5 + f * speed), 8) - 3);
                    if (dist >= 3) {
                        assertTrue(out[x * 3] < 0.1f, "Ghosting " + out[x * 3] + " bei x=" + x);
                    }
                }
            }
            lastRaw = raw;
            last = out;
        }
        assertEquals(1.0, rawJump, 1e-6);
        assertTrue(taaJump < 0.3, "Flimmern mit TAA " + taaJump);
        float[] ortho = new float[16];
        float[] jittered = taa.jitteredOrtho(ortho);
        assertTrue(jittered[12] != 0f && jittered[8] == 0f);
    }

    @Test
    void fastBrightObjectLeavesNoGhostTrail() {
        int w = 64;
        Taa2DPass taa = new Taa2DPass(w, 8, TemporalAntiAliasing.Params.defaults());
        for (int f = 0; f < 10; f++) {
            int left = 4 + 5 * f;
            float[] image = gray(w, 8, (x, y) -> x >= left && x < left + 6 ? 1000 : 0);
            float[] velocity = new float[w * 8 * 2];
            for (int i = 0; i < w * 8; i++) {
                if (i % w >= left && i % w < left + 6) {
                    velocity[i * 2] = 5f;
                }
            }
            float[] out = taa.resolve(image, velocity);
            for (int x = 0; x < left - 1; x++) {
                assertTrue(out[(4 * w + x) * 3] < 0.02f, "Schweif bei x=" + x + " Bild " + f);
            }
        }
    }

    @Test
    void stationaryIsZeroAndMovingSpriteWritesTen() {
        VelocityBuffer2D buffer = new VelocityBuffer2D();
        buffer.track("still", new VelocityBuffer2D.Quad(1, 1, 8, 8));
        buffer.track("move", new VelocityBuffer2D.Quad(20, 1, 8, 8));
        buffer.endFrame();
        float[] v = VelocityBuffer2D.rasterize(List.of(
                buffer.track("still", new VelocityBuffer2D.Quad(1, 1, 8, 8)),
                buffer.track("move", new VelocityBuffer2D.Quad(30, 1, 8, 8))), 48, 12);
        assertEquals(0f, v[(3 * 48 + 3) * 2], 0f);
        assertEquals(0f, v[(3 * 48 + 3) * 2 + 1], 0f);
        assertEquals(10f, v[(3 * 48 + 33) * 2], 0f);
        assertEquals(0f, v[(3 * 48 + 33) * 2 + 1], 0f);
    }

    @Test
    void motionBlurSmearsOnlyTheProjectile() {
        int w = 64;
        float[] background = gray(w, 16, (x, y) -> (x + y) % 2 * 500);
        float[] sprite = new float[6 * 6 * 4];
        java.util.Arrays.fill(sprite, 1f);
        float[] out = background.clone();
        ObjectMotionBlurPass.composite(out, w, 16, sprite, new VelocityBuffer2D.Motion(
                new VelocityBuffer2D.Quad(20, 4, 6, 6), new VelocityBuffer2D.Quad(40, 4, 6, 6)));
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < w; x++) {
                if (y < 4 || y >= 10 || x < 20 || x >= 46) {
                    assertEquals(background[(y * w + x) * 3], out[(y * w + x) * 3], 0f, x + "," + y);
                }
            }
        }
        float mid = out[(6 * w + 33) * 3];
        assertTrue(mid > background[(6 * w + 33) * 3] && mid < 1f, "Spur " + mid);
        float[] still = background.clone();
        VelocityBuffer2D.Quad q = new VelocityBuffer2D.Quad(10, 4, 6, 6);
        ObjectMotionBlurPass.composite(still, w, 16, sprite, new VelocityBuffer2D.Motion(q, q));
        assertEquals(1f, still[(6 * w + 12) * 3], 0f);
        assertArrayEquals(new float[] {background[(6 * w + 9) * 3]}, new float[] {still[(6 * w + 9) * 3]});
    }

    static float[] room(int w, int h) {
        return gray(w, h, (x, y) -> {
            boolean bright = x % 4 < 2;
            return x < w / 2 ? (bright ? 12 : 6) : (bright ? 12000 : 6000);
        });
    }

    @Test
    void shadowsKeepStructureWhileWindowDoesNotClip() {
        int w = 64;
        int h = 32;
        float[] hdr = room(w, h);
        float[] out = LaplacianToneMap.apply(hdr, w, h, LaplacianToneMap.Params.defaults());
        float dHi = out[(8 * w + 8) * 3];
        float dLo = out[(8 * w + 10) * 3];
        float bHi = out[(8 * w + 52) * 3];
        float bLo = out[(8 * w + 54) * 3];
        assertTrue(dHi > 0.05f && dHi / dLo > 1.5f, "Schatten " + dLo + " " + dHi);
        assertTrue(bHi < 0.99f && bHi / bLo > 1.3f, "Fenster " + bLo + " " + bHi);
        float globalShadow = 0.012f / 1.012f;
        float globalWindow = 12f / 13f - 6f / 7f;
        assertTrue(globalShadow < 0.05f && globalWindow < bHi - bLo, "Kontrolle: globaler Operator scheitert");
    }
}
