package de.swfdtf.gpu;

import de.swfdtf.graphics.CubeLut3DPass;
import de.swfdtf.graphics.DebugVisualizerPass;
import de.swfdtf.graphics.FrameGraph2D;
import de.swfdtf.graphics.FrameGraph3D;
import de.swfdtf.graphics.GpuTextureFormat;
import de.swfdtf.graphics.LutZoneGrading;
import de.swfdtf.graphics.ParallaxOcclusionPass;
import de.swfdtf.graphics.PixelSnapCamera3D;
import de.swfdtf.graphics.SpecularOcclusion;
import de.swfdtf.graphics.SubsurfaceBlurPass;
import de.swfdtf.graphics.TransmissionPass;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ziele {@code #1696}, {@code #1710}, {@code #1711}, {@code #1717}–{@code #1719}, {@code #1722} auf echter GPU. */
class Ch04A4PassGpuTest {

    private static int tex(int w, int h, float[] data) {
        return GlPassSupport.texture(GL30.GL_RGBA32F, w, h, GL11.GL_RGBA, data);
    }

    private static float[] read(int fbo, int w, int h) {
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        return GlPassSupport.read(w, h, GL11.GL_RGBA, 4);
    }

    @Test
    void subsurfaceMaskPreventsAnyBleedIntoArmor() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int w = 64;
            float[] color = new float[w * w * 4];
            float[] mat = new float[w * w * 4];
            for (int i = 0; i < w * w; i++) {
                boolean skin = i % w < 32;
                mat[i * 4] = (skin ? 1 : 2) / 255f;
                color[i * 4] = skin ? 1 : 0;
                color[i * 4 + 1] = skin ? (i / w % 2) : 0;
                color[i * 4 + 2] = skin ? 0 : 1;
                color[i * 4 + 3] = 1;
            }
            int c = tex(w, w, color);
            int m = tex(w, w, mat);
            int out = tex(w, w, null);
            int fbo = GlPassSupport.framebuffer(out, w, w);
            try (SubsurfaceBlurPass pass = new SubsurfaceBlurPass(w, w)) {
                pass.render(c, m, 1, 8, fbo);
                float[] r = read(fbo, w, w);
                for (int i = 0; i < w * w; i++) {
                    if (i % w >= 32) {
                        for (int k = 0; k < 4; k++) {
                            assertEquals(color[i * 4 + k], r[i * 4 + k], 0f, "Metall unverändert");
                        }
                    } else {
                        assertEquals(1f, r[i * 4], 1e-5f, "Haut ohne dunkles Metall-Rot");
                        assertEquals(0f, r[i * 4 + 2], 0f, "Haut ohne Metall-Blau");
                    }
                }
                assertTrue(r[(10 * w + 5) * 4 + 1] > 0.05f && r[(10 * w + 5) * 4 + 1] < 0.95f, "Haut wird gefiltert");
                pass.render(c, m, 1, 8, fbo, false);
                float[] leak = read(fbo, w, w);
                assertTrue(leak[(10 * w + 31) * 4 + 2] > 0.01f, "Gegenprobe ohne Maske blutet");
            }
            gl.assertNoGlError();
        }
    }

    @Test
    void identityLutKeepsEveryValueAndZonesBlendWarmToCool() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int w = 64;
            float[] src = new float[w * w * 4];
            Random rnd = new Random(1);
            for (int i = 0; i < src.length; i++) {
                src[i] = rnd.nextInt(256) / 255f;
            }
            CubeLut3DPass.Lut id = CubeLut3DPass.identity(32);
            CubeLut3DPass.Lut warm = tinted(1f, 0.9f, 0.7f);
            CubeLut3DPass.Lut cool = tinted(0.6f, 0.8f, 1f);
            int s = tex(w, w, src);
            int fbo = GlPassSupport.framebuffer(tex(w, w, null), w, w);
            try (LutZoneGrading.GlPass pass = new LutZoneGrading.GlPass()) {
                LutZoneGrading neutral = new LutZoneGrading(
                        List.of(new LutZoneGrading.Zone(10, 0, 20, 10, CubeLut3DPass.identity(32))), id, 1);
                neutral.update(15, 5, 0.37f);
                assertEquals(0.37f, neutral.blend(), 1e-6);
                pass.render(s, w, w, fbo, neutral);
                assertArrayEquals(src, read(fbo, w, w), 0f, "maxDelta == 0");

                LutZoneGrading zones = new LutZoneGrading(
                        List.of(new LutZoneGrading.Zone(10, 0, 20, 10, cool)), warm, 1);
                zones.update(0, 0, 1);
                zones.update(15, 5, 0.5f);
                pass.render(s, w, w, fbo, zones);
                float[] mid = read(fbo, w, w);
                zones.update(15, 5, 1);
                pass.render(s, w, w, fbo, zones);
                float[] end = read(fbo, w, w);
                for (int i = 0; i < src.length; i += 4) {
                    assertEquals(src[i] * 0.8f, mid[i], 2e-4f);
                    assertEquals(src[i] * 0.6f, end[i], 2e-4f);
                    assertEquals(src[i + 2] * 0.85f, mid[i + 2], 2e-4f);
                }
            }
            gl.assertNoGlError();
        }
    }

    private static CubeLut3DPass.Lut tinted(float r, float g, float b) {
        StringBuilder sb = new StringBuilder("LUT_3D_SIZE 32\n");
        for (int z = 0; z < 32; z++) {
            for (int y = 0; y < 32; y++) {
                for (int x = 0; x < 32; x++) {
                    sb.append(x / 31f * r).append(' ').append(y / 31f * g).append(' ').append(z / 31f * b).append('\n');
                }
            }
        }
        return CubeLut3DPass.parse(sb.toString());
    }

    @Test
    void debugModesSwitchByUniformAndReleaseRegistersNothing() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int w = 16;
            float[] grey = new float[w * w * 4];
            float[] depth = new float[w * w * 4];
            float[] counts = new float[4 * 8 * 4];
            for (int i = 0; i < w * w; i++) {
                grey[i * 4] = 0.5f;
                depth[i * 4] = 1 + i % w;
            }
            for (int i = 0; i < 32; i++) {
                counts[i * 4] = 32;
            }
            DebugVisualizerPass.Inputs in = new DebugVisualizerPass.Inputs(tex(w, w, grey), tex(w, w, depth),
                    tex(4, 8, counts), tex(w, w, depth), 4, 4, 2, 1, 100, new float[] {4, 8, 12, 100}, 0);
            int fbo = GlPassSupport.framebuffer(tex(w, w, null), w, w);
            try (DebugVisualizerPass pass = new DebugVisualizerPass()) {
                List<String> images = new ArrayList<>();
                int program = 0;
                for (DebugVisualizerPass.Mode mode : DebugVisualizerPass.Mode.values()) {
                    pass.setMode(mode);
                    pass.render(in, w, w, fbo);
                    images.add(java.util.Arrays.toString(read(fbo, w, w)));
                    if (program == 0) {
                        program = pass.programId();
                    }
                    assertEquals(program, pass.programId(), "kein neues Programm");
                }
                assertEquals(4, images.stream().distinct().count(), "jeder Modus sieht anders aus");
            }
            FrameGraph3D graph = new FrameGraph3D();
            FrameGraph2D.ResourceHandle target = graph.createColorTarget("out", w, w, GpuTextureFormat.RGBA8);
            AtomicInteger built = new AtomicInteger();
            assertFalse(DebugVisualizerPass.register(graph, false, target, () -> {
                built.incrementAndGet();
                return ctx -> { };
            }));
            assertEquals(0, built.get());
            assertTrue(graph.compile(java.util.EnumSet.allOf(GpuTextureFormat.class)).passOrder().isEmpty());
            assertTrue(DebugVisualizerPass.register(graph, true, target, () -> ctx -> { }));
            gl.assertNoGlError();
        }
    }

    @Test
    void parallaxOcclusionHidesShadowsAndCutsSilhouette() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int n = 128;
            float[] albedo = new float[n * n * 4];
            float[] stone = new float[n * n * 4];
            float[] floor = new float[n * n * 4];
            for (int i = 0; i < n * n; i++) {
                float u = (i % n + 0.5f) / n;
                boolean red = u >= 0.45f && u < 0.55f;
                albedo[i * 4] = 1;
                albedo[i * 4 + 1] = red ? 0 : 1;
                stone[i * 4] = u >= 0.55f && u < 0.65f ? 1 : 0;
            }
            int a = tex(n, n, albedo);
            int hs = tex(n, n, stone);
            int hf = tex(n, n, floor);
            int w = 256;
            int fbo = GlPassSupport.framebuffer(tex(w, w, null), w, w);
            try (ParallaxOcclusionPass pass = new ParallaxOcclusionPass()) {
                Vector3f grazing = new Vector3f(4, 0, 0.9f);
                Vector3f top = new Vector3f(0, 0, 4);
                float[] flat = shot(pass, fbo, w, grazing, 0, a, hs, top, false);
                float[] relief = shot(pass, fbo, w, grazing, 0.4f, a, hs, top, false);
                assertTrue(red(flat) > 200, "flach sichtbar: " + red(flat));
                assertTrue(red(relief) < red(flat) / 3, "Stein verdeckt: " + red(relief));
                Vector3f low = new Vector3f(1, 0, 0.5f);
                float noShadow = sum(shot(pass, fbo, w, top, 0.4f, a, hs, low, false));
                float shadow = sum(shot(pass, fbo, w, top, 0.4f, a, hs, low, true));
                assertTrue(shadow < noShadow * 0.97f, "Selbstschatten");
                int flatCover = covered(shot(pass, fbo, w, grazing, 0, a, hf, top, false));
                int reliefCover = covered(shot(pass, fbo, w, grazing, 0.4f, a, hf, top, false));
                assertTrue(reliefCover < flatCover * 0.9, "Silhouette " + reliefCover + "/" + flatCover);
            }
            gl.assertNoGlError();
        }
    }

    private static float[] shot(ParallaxOcclusionPass pass, int fbo, int w, Vector3f cam, float scale, int albedo,
            int height, Vector3f light, boolean shadow) {
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL11.glViewport(0, 0, w, w);
        GL11.glClearColor(0, 0, 0, 0);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
        Matrix4f vp = new Matrix4f().perspective((float) Math.toRadians(40), 1, 0.1f, 20)
                .lookAt(cam, new Vector3f(), new Vector3f(0, 1, 0));
        pass.draw(vp, cam, light, scale, albedo, height, shadow);
        return read(fbo, w, w);
    }

    private static int red(float[] px) {
        int n = 0;
        for (int i = 0; i < px.length; i += 4) {
            n += px[i + 3] > 0.5f && px[i] > 0.1f && px[i + 1] < 0.1f ? 1 : 0;
        }
        return n;
    }

    private static int covered(float[] px) {
        int n = 0;
        for (int i = 3; i < px.length; i += 4) {
            n += px[i] > 0.5f ? 1 : 0;
        }
        return n;
    }

    private static float sum(float[] px) {
        float s = 0;
        for (int i = 0; i < px.length; i += 4) {
            s += px[i];
        }
        return s;
    }

    @Test
    void deepNicheMetalShowsNoSkyGlint() {
        float[] niche = niche(0.5f, 4);
        SpecularOcclusion.Sample deep = SpecularOcclusion.bake(niche, new Vector3f(), new Vector3f(0, 0, 1), 512);
        SpecularOcclusion.Sample open = SpecularOcclusion.bake(new float[0], new Vector3f(), new Vector3f(0, 0, 1),
                512);
        assertTrue(deep.visibility() < 0.1f, "Nische ist dunkel: " + deep.visibility());
        Vector3f up = new Vector3f(0, 0.87f, 0.5f);
        assertEquals(0f, SpecularOcclusion.occlusion(deep, up, 0.25f), 0f);
        assertTrue(SpecularOcclusion.occlusion(open, up, 0.25f) > 0.9f);
        String fs = "#version 330 core\n" + SpecularOcclusion.GLSL + """
                uniform sampler2D uBent;
                out vec4 c;
                void main() {
                    vec4 b = texelFetch(uBent, ivec2(gl_FragCoord.xy), 0);
                    vec3 refl = normalize(vec3(0.0, 0.87, 0.5));
                    vec3 sky = vec3(8.0);
                    c = vec4(sky * specularOcclusion(b.xyz, b.a, refl, 0.25), 1.0);
                }
                """;
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            Vector3f d = deep.bentNormal();
            Vector3f o = open.bentNormal();
            int bent = tex(2, 1, new float[] {d.x, d.y, d.z, deep.visibility(), o.x, o.y, o.z, open.visibility()});
            int fbo = GlPassSupport.framebuffer(tex(2, 1, null), 2, 1);
            int prog = GlPassSupport.program(GlPassSupport.FULLSCREEN_VERTEX, fs);
            GL20.glUseProgram(prog);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, bent);
            GL30.glBindVertexArray(GL30.glGenVertexArrays());
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
            float[] r = read(fbo, 2, 1);
            assertEquals(0f, r[0], 0f, "Nische ohne Himmel");
            assertTrue(r[4] > 7f, "offene Fläche spiegelt Himmel: " + r[4]);
            gl.assertNoGlError();
        }
    }

    /** Vier Wände einer vorn offenen Nische um den Ursprung. */
    private static float[] niche(float h, float depth) {
        float[][] c = {{-h, -h}, {h, -h}, {h, h}, {-h, h}};
        float[] out = new float[4 * 18];
        int k = 0;
        for (int i = 0; i < 4; i++) {
            float[] a = c[i];
            float[] b = c[(i + 1) % 4];
            float[] quad = {a[0], a[1], -0.01f, b[0], b[1], -0.01f, b[0], b[1], depth,
                a[0], a[1], -0.01f, b[0], b[1], depth, a[0], a[1], depth};
            System.arraycopy(quad, 0, out, k, 18);
            k += 18;
        }
        return out;
    }

    @Test
    void transmissionRefractsAndBlursTheFigureLikeKhr() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int w = 512;
            int h = 256;
            float[] scene = new float[w * h * 4];
            float[] surf = new float[w * h * 4];
            float nx = 0.5f;
            float nz = 0.8660254f;
            for (int i = 0; i < w * h; i++) {
                float v = i % w >= w / 2 ? 1 : 0;
                scene[i * 4] = v;
                scene[i * 4 + 1] = v;
                scene[i * 4 + 2] = v;
                scene[i * 4 + 3] = 1;
                surf[i * 4] = nx;
                surf[i * 4 + 2] = nz;
                surf[i * 4 + 3] = 1.0f;
            }
            int s = tex(w, h, scene);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            int sceneFbo = GlPassSupport.framebuffer(s, w, h);
            int m = tex(w, h, surf);
            int fbo = GlPassSupport.framebuffer(tex(w, h, null), w, h);
            float tan = 0.5f;
            float dist = 3;
            try (TransmissionPass pass = new TransmissionPass(w, h)) {
                float[] sharp = row(pass, sceneFbo, s, m, dist, tan, fbo, w, h, 1.5f, 0);
                float[] rough = row(pass, sceneFbo, s, m, dist, tan, fbo, w, h, 1.5f, 0.25f);
                float[] air = row(pass, sceneFbo, s, m, dist, tan, fbo, w, h, 1f, 0);
                double expected = expectedEdge(w, h, dist, tan, 1.5, nx, nz, 1.0);
                double measured = edge(sharp);
                assertEquals(expected, measured, 1.5, "Brechungsversatz");
                assertTrue(Math.abs(expected - w / 2.0) > 10, "sichtbarer Versatz");
                assertEquals(w / 2.0, edge(air), 1.0, "IOR 1 bricht nicht");
                assertTrue(partial(rough, measured) >= partial(sharp, measured) + 4,
                        partial(rough, measured) + " vs " + partial(sharp, measured));
                assertTrue(sharp[w / 2 + 60] > 0.9f && sharp[w / 2 + 60] < 1f, "Fresnel nimmt Energie, ergänzt keine");
            }
            gl.assertNoGlError();
        }
    }

    private static float[] row(TransmissionPass pass, int sceneFbo, int s, int m, float dist, float tan, int fbo,
            int w, int h, float ior, float rough) {
        pass.render(sceneFbo, s, m, dist, tan, new TransmissionPass.Glass(ior, rough, 1, 1, 1, 1), fbo);
        float[] px = read(fbo, w, h);
        float[] out = new float[w];
        for (int x = 0; x < w; x++) {
            out[x] = px[(h / 2 * w + x) * 4];
        }
        return out;
    }

    private static double edge(float[] row) {
        for (int x = 0; x < row.length; x++) {
            if (row[x] > 0.45f) {
                return x;
            }
        }
        return -1;
    }

    /** Übergangspixel im Fenster um die Kante (Fresnel am Bildrand bleibt außen vor). */
    private static int partial(float[] row, double edge) {
        int n = 0;
        for (int x = (int) edge - 60; x <= edge + 60; x++) {
            n += row[x] > 0.05f && row[x] < 0.85f ? 1 : 0;
        }
        return n;
    }

    /** Unabhängige Referenz über Einfalls- und Brechungswinkel (Snellius) in der XZ-Ebene. */
    private static double expectedEdge(int w, int h, double dist, double tan, double ior, double nx, double nz,
            double thickness) {
        double aspect = (double) w / h;
        for (int x = 0; x < w; x++) {
            double px = ((x + 0.5) / w * 2 - 1) * tan * aspect * dist;
            double ray = Math.atan2(px, dist);
            double normal = Math.atan2(nx, nz);
            double incidence = ray + normal;
            double out = Math.asin(Math.sin(incidence) / ior) - normal;
            double ex = px + Math.sin(out) * thickness;
            double ez = dist + Math.cos(out) * thickness;
            if (ex / ez / (tan * aspect) * 0.5 + 0.5 >= 0.5) {
                return x;
            }
        }
        return -1;
    }

    @Test
    void pixelSnappedCameraOnlyShiftsWholePixels() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int w = 160;
            int h = 90;
            PixelSnapCamera3D cam = new PixelSnapCamera3D(w, h, 9);
            Random rnd = new Random(7);
            float[] tris = new float[60 * 9];
            for (int t = 0; t < 60; t++) {
                float x = rnd.nextFloat() * 14 - 7;
                float y = rnd.nextFloat() * 8 - 4;
                float z = -rnd.nextFloat() * 4;
                for (int v = 0; v < 3; v++) {
                    tris[t * 9 + v * 3] = x + rnd.nextFloat() * 1.5f;
                    tris[t * 9 + v * 3 + 1] = y + rnd.nextFloat() * 1.5f;
                    tris[t * 9 + v * 3 + 2] = z;
                }
            }
            int vao = GL30.glGenVertexArrays();
            GL30.glBindVertexArray(vao);
            GL20.glBindBuffer(GL20.GL_ARRAY_BUFFER, GL20.glGenBuffers());
            GL20.glBufferData(GL20.GL_ARRAY_BUFFER, tris, GL20.GL_STATIC_DRAW);
            GL20.glEnableVertexAttribArray(0);
            GL20.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, 0, 0);
            int prog = GlPassSupport.program("""
                    #version 330 core
                    layout(location = 0) in vec3 p;
                    uniform mat4 m;
                    flat out float id;
                    void main() { id = float(gl_VertexID / 3 + 1) / 64.0; gl_Position = m * vec4(p, 1.0); }
                    """, """
                    #version 330 core
                    flat in float id;
                    out vec4 c;
                    void main() { c = vec4(id, 0.0, 0.0, 1.0); }
                    """);
            GL20.glUseProgram(prog);
            int fbo = GlPassSupport.framebuffer(tex(w, h, null), w, h);
            Vector3f fwd = new Vector3f(0, 0, -1);
            Vector3f up = new Vector3f(0, 1, 0);
            int snappedMismatch = 0;
            int rawMismatch = 0;
            PixelSnapCamera3D.Snap first = null;
            float[] base = null;
            float[] rawBase = null;
            for (int frame = 0; frame < 40; frame++) {
                Vector3f pos = new Vector3f(0.013f + frame * 0.017f, 0.021f + frame * 0.007f, 10);
                PixelSnapCamera3D.Snap snap = cam.snap(pos, fwd, up);
                float[] img = draw(prog, fbo, w, h, cam.viewProjection(snap.position(), fwd, up));
                float[] raw = draw(prog, fbo, w, h, cam.viewProjection(pos, fwd, up));
                if (base == null) {
                    first = snap;
                    base = img;
                    rawBase = raw;
                    continue;
                }
                int dx = (int) (snap.pixelX() - first.pixelX());
                int dy = (int) (snap.pixelY() - first.pixelY());
                snappedMismatch += mismatch(base, img, dx, dy, w, h);
                int best = Integer.MAX_VALUE;
                for (int ox = dx - 1; ox <= dx + 1; ox++) {
                    for (int oy = dy - 1; oy <= dy + 1; oy++) {
                        best = Math.min(best, mismatch(rawBase, raw, ox, oy, w, h));
                    }
                }
                rawMismatch += best;
            }
            assertEquals(0, snappedMismatch, "gerastert: nur ganze Pixel verschoben");
            assertTrue(rawMismatch > 100, "Gegenprobe flimmert: " + rawMismatch);
            gl.assertNoGlError();
        }
    }

    private static float[] draw(int prog, int fbo, int w, int h, Matrix4f m) {
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL11.glViewport(0, 0, w, h);
        GL11.glClearColor(0, 0, 0, 0);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
        GL20.glUniformMatrix4fv(GL20.glGetUniformLocation(prog, "m"), false, m.get(new float[16]));
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 180);
        return read(fbo, w, h);
    }

    private static int mismatch(float[] a, float[] b, int dx, int dy, int w, int h) {
        int n = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (x + dx >= 0 && x + dx < w && y + dy >= 0 && y + dy < h
                        && b[(y * w + x) * 4] != a[((y + dy) * w + x + dx) * 4]) {
                    n++;
                }
            }
        }
        return n;
    }
}
