package de.swfdtf.gpu;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.swfdtf.graphics.MorphTargetGpu;
import de.swfdtf.graphics.ObbDecalPass;
import de.swfdtf.graphics.SnowHeightSplat;
import de.swfdtf.graphics.ToonRampShading;
import de.swfdtf.graphics.TriplanarMapping;
import de.swfdtf.graphics.WeatherSurfaceOverlay;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

/** Oberflächen-Shader der Ziele #1681 bis #1684, #1688 und #1692 auf echtem OpenGL. */
class Ch04A3SurfaceGpuTest {

    private static float[] fill(int w, int h, java.util.function.BiFunction<Integer, Integer, float[]> texel) {
        float[] data = new float[w * h * 4];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                System.arraycopy(texel.apply(x, y), 0, data, (y * w + x) * 4, 4);
            }
        }
        return data;
    }

    private static int rgba(int w, int h, float[] data) {
        return GlPassSupport.texture(GL30.GL_RGBA32F, w, h, GL11.GL_RGBA, data);
    }

    private static int target(int w, int h) {
        return GlPassSupport.framebuffer(rgba(w, h, null), w, h);
    }

    private static void bind(int program, String name, int unit, int textureTarget, int texture) {
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + unit);
        GL11.glBindTexture(textureTarget, texture);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, name), unit);
    }

    private static void uniform(int program, String name, float... v) {
        int l = GL20.glGetUniformLocation(program, name);
        if (v.length == 1) {
            GL20.glUniform1f(l, v[0]);
        } else if (v.length == 2) {
            GL20.glUniform2f(l, v[0], v[1]);
        } else {
            GL20.glUniform3f(l, v[0], v[1], v[2]);
        }
    }

    private static float[] draw(int program, int w, int h) {
        int vao = GL30.glGenVertexArrays();
        GL30.glBindVertexArray(vao);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
        return GlPassSupport.read(w, h, GL11.GL_RGBA, 4);
    }

    @Test
    void snowCollectsInPavementJointsFirst() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int array = GL11.glGenTextures();
            GL11.glBindTexture(GL30.GL_TEXTURE_2D_ARRAY, array);
            GL11.glTexParameteri(GL30.GL_TEXTURE_2D_ARRAY, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL30.GL_TEXTURE_2D_ARRAY, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
            float[] layers = new float[8 * 8 * 4 * 4];
            for (int l = 0; l < 4; l++) {
                for (int i = 0; i < 64; i++) {
                    // Fels: Fugen in Spalte 0 und 4 (Höhe 0,1), sonst Steinkuppen (0,8)
                    float height = l == 2 ? (i % 4 == 0 ? 0.1f : 0.8f) : 0.5f;
                    float tone = l == 1 ? 1f : 0.3f;
                    System.arraycopy(new float[] {tone, tone, tone, height}, 0, layers, (l * 64 + i) * 4, 4);
                }
            }
            GL12.glTexImage3D(GL30.GL_TEXTURE_2D_ARRAY, 0, GL30.GL_RGBA32F, 8, 8, 4, 0, GL11.GL_RGBA,
                    GL11.GL_FLOAT, layers);
            int splat = rgba(1, 1, new float[] {0, 0.35f, 1, 0});
            int program = GlPassSupport.program(GlPassSupport.FULLSCREEN_VERTEX, SnowHeightSplat.FRAGMENT_GLSL);
            target(8, 8);
            GL20.glUseProgram(program);
            bind(program, "uAlbedoHeight", 0, GL30.GL_TEXTURE_2D_ARRAY, array);
            bind(program, "uSplat", 1, GL11.GL_TEXTURE_2D, splat);
            uniform(program, "uViewport", 8, 8);
            uniform(program, "uDepth", 0.2f);
            float[] out = draw(program, 8, 8);
            for (int x = 0; x < 8; x++) {
                if (x % 4 == 0) {
                    assertTrue(out[x * 4] > 0.95f, "Fuge verschneit: " + out[x * 4]);
                } else {
                    assertTrue(out[x * 4] < 0.35f, "Stein frei: " + out[x * 4]);
                }
            }
            gl.assertNoGlError();
        }
    }

    private static final String SCENE_VERTEX = """
            #version 330 core
            layout(location = 0) in vec3 aPos;
            uniform mat4 uViewProjection;
            void main() { gl_Position = uViewProjection * vec4(aPos, 1.0); }
            """;

    private static final String SCENE_FRAGMENT = """
            #version 330 core
            out vec4 color;
            void main() { color = vec4(0.5); }
            """;

    private static float[] sample(Matrix4f viewProjection, float[] image, float x, float y, float z) {
        Vector4f p = viewProjection.transform(new Vector4f(x, y, z, 1));
        int px = (int) ((p.x / p.w * 0.5f + 0.5f) * 256);
        int py = (int) ((p.y / p.w * 0.5f + 0.5f) * 256);
        int i = (py * 256 + px) * 4;
        return new float[] {image[i], image[i + 1], image[i + 2], image[i + 3]};
    }

    @Test
    void decalWrapsNinetyDegreeStairWithoutExtraGeometry() {
        try (GlTestContext gl = GlTestContext.create(64, 64); ObbDecalPass pass = new ObbDecalPass()) {
            float[] stairs = {
                -1, 0, 1, 1, 0, 1, 1, 0, 0, -1, 0, 1, 1, 0, 0, -1, 0, 0,
                -1, 0, 0, 1, 0, 0, 1, 1, 0, -1, 0, 0, 1, 1, 0, -1, 1, 0,
                -1, 1, 0, 1, 1, 0, 1, 1, -1, -1, 1, 0, 1, 1, -1, -1, 1, -1};
            Matrix4f viewProjection = new Matrix4f().perspective(0.8f, 1, 0.5f, 20)
                    .lookAt(0, 4, 3, 0, 0.5f, 0, 0, 1, 0);
            int depth = GlPassSupport.texture(GL14.GL_DEPTH_COMPONENT32, 256, 256, GL11.GL_DEPTH_COMPONENT, null);
            int sceneFbo = target(256, 256);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL11.GL_TEXTURE_2D, depth, 0);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
            int scene = GlPassSupport.program(SCENE_VERTEX, SCENE_FRAGMENT);
            GL20.glUseProgram(scene);
            GL20.glUniformMatrix4fv(GL20.glGetUniformLocation(scene, "uViewProjection"), false,
                    viewProjection.get(new float[16]));
            GL30.glBindVertexArray(GL30.glGenVertexArrays());
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, GL15.glGenBuffers());
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER, stairs, GL15.GL_STATIC_DRAW);
            GL20.glEnableVertexAttribArray(0);
            GL20.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, 0, 0);
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 18);

            int[] textures = {rgba(256, 256, null), rgba(256, 256, null), rgba(256, 256, null)};
            int gbuffer = GL30.glGenFramebuffers();
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, gbuffer);
            for (int i = 0; i < 3; i++) {
                GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0 + i, GL11.GL_TEXTURE_2D,
                        textures[i], 0);
            }
            org.lwjgl.opengl.GL20.glDrawBuffers(new int[] {GL30.GL_COLOR_ATTACHMENT0,
                GL30.GL_COLOR_ATTACHMENT0 + 1, GL30.GL_COLOR_ATTACHMENT0 + 2});
            GL11.glClearColor(0.25f, 0.25f, 0.25f, 1);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            // Decal-Farbe = (u, v), damit die Stetigkeit über die Kante messbar ist
            int decal = rgba(64, 64, fill(64, 64, (x, y) -> new float[] {(x + 0.5f) / 64, (y + 0.5f) / 64, 0, 1}));
            Matrix4f box = new Matrix4f().translation(0, 0.5f, 0).rotateX((float) -Math.PI / 4)
                    .scale(0.6f, 0.8f, 0.8f);
            pass.apply(gbuffer, 256, 256, depth, decal, viewProjection, box, new float[] {1, 0, 0}, 1, 0.05f);

            float[][] images = new float[3][];
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, gbuffer);
            for (int i = 0; i < 3; i++) {
                GL11.glReadBuffer(GL30.GL_COLOR_ATTACHMENT0 + i);
                images[i] = GlPassSupport.read(256, 256, GL11.GL_RGBA, 4);
            }
            for (float[] point : new float[][] {{0, 0, 0.5f}, {0, 0.5f, 0}, {0, 1, -0.5f}}) {
                assertEquals(0, sample(viewProjection, images[0], point[0], point[1], point[2])[2], 1e-3f);
                assertArrayEquals(new float[] {1, 0.5f, 0.5f},
                        java.util.Arrays.copyOf(sample(viewProjection, images[1], point[0], point[1], point[2]), 3),
                        1e-2f);
                assertEquals(0.05f, sample(viewProjection, images[2], point[0], point[1], point[2])[0], 1e-3f);
            }
            float[] below = sample(viewProjection, images[0], 0, 0, 0.04f);
            float[] above = sample(viewProjection, images[0], 0, 0.04f, 0);
            assertEquals(below[1], above[1], 0.08f, "UV an der Kante stetig");
            assertEquals(0.25f, sample(viewProjection, images[0], 0.9f, 0, 0.5f)[0], 1e-3f);
            assertEquals(0.25f, sample(viewProjection, images[2], 0, 0, 0.97f)[0], 1e-3f);
            assertTrue(sceneFbo != gbuffer);
            gl.assertNoGlError();
        }
    }

    private static int transitions(float[] image, int size, boolean alongX) {
        int count = 0;
        float last = -1;
        for (int i = 0; i < size; i++) {
            float value = image[(alongX ? 3 * size + i : i * size + 3) * 4];
            if (last >= 0 && value != last) {
                count++;
            }
            last = value;
        }
        return count;
    }

    @Test
    void cliffWallHasSameTexelDensityAsPlateau() {
        String fragment = "#version 330 core\n" + TriplanarMapping.FUNCTION_GLSL + """
                uniform sampler2D uTex;
                uniform float uWall;
                out vec4 color;
                void main() {
                    vec2 m = gl_FragCoord.xy / 64.0 * 4.0;
                    vec3 p = uWall > 0.5 ? vec3(0.1, m.y, m.x) : vec3(m.x, 0.1, m.y);
                    vec3 n = uWall > 0.5 ? vec3(1.0, 0.0, 0.0) : vec3(0.0, 1.0, 0.0);
                    color = triplanar(uTex, p, n, 1.0, 4.0);
                }
                """;
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int checker = rgba(2, 2, fill(2, 2, (x, y) -> new float[] {(x + y) % 2, 0, 0, 1}));
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
            int program = GlPassSupport.program(GlPassSupport.FULLSCREEN_VERTEX, fragment);
            target(64, 64);
            GL20.glUseProgram(program);
            bind(program, "uTex", 0, GL11.GL_TEXTURE_2D, checker);
            uniform(program, "uWall", 0);
            float[] plateau = draw(program, 64, 64);
            uniform(program, "uWall", 1);
            float[] wall = draw(program, 64, 64);
            assertEquals(7, transitions(plateau, 64, true));
            assertEquals(7, transitions(wall, 64, true));
            assertEquals(transitions(plateau, 64, false), transitions(wall, 64, false));
            gl.assertNoGlError();
        }
    }

    @Test
    void roofedSurfaceStaysFreeOfSnow() {
        String fragment = "#version 330 core\n" + WeatherSurfaceOverlay.FUNCTION_GLSL + """
                out vec4 color;
                void main() {
                    vec2 m = gl_FragCoord.xy / 64.0 * 4.0;
                    vec3 albedo = vec3(0.5);
                    float rough = 0.7;
                    vec3 n = vec3(0.0, 1.0, 0.0);
                    float snow = applyWeather(vec3(m.x, 0.0, m.y), albedo, rough, n);
                    color = vec4(snow, rough, n.x, albedo.r);
                }
                """;
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            WeatherSurfaceOverlay weather = new WeatherSurfaceOverlay(0, 0, 0.5f, 8, 8);
            weather.addOccluder(0, 0, 2, 4, 3);
            int map = GlPassSupport.texture(GL30.GL_R32F, 8, 8, GL11.GL_RED, weather.occlusionHeights());
            int program = GlPassSupport.program(GlPassSupport.FULLSCREEN_VERTEX, fragment);
            target(64, 64);
            GL20.glUseProgram(program);
            bind(program, "uOcclusion", 0, GL11.GL_TEXTURE_2D, map);
            uniform(program, "uOrigin", 0, 0);
            uniform(program, "uSize", 4, 4);
            uniform(program, "uSnow", 1);
            float[] snowy = draw(program, 64, 64);
            assertEquals(0.0f, snowy[(32 * 64 + 10) * 4]);
            assertEquals(1.0f, snowy[(32 * 64 + 50) * 4], 1e-6f);
            uniform(program, "uSnow", 0);
            uniform(program, "uWetness", 1);
            uniform(program, "uTime", 0.4f);
            float[] wet = draw(program, 64, 64);
            assertEquals(0.7f, wet[(32 * 64 + 10) * 4 + 1], 1e-5f);
            assertEquals(0.05f, wet[(32 * 64 + 50) * 4 + 1], 1e-5f);
            assertEquals(0.3f, wet[(32 * 64 + 50) * 4 + 3], 1e-5f);
            boolean ripple = false;
            for (int i = 0; i < 64 * 64; i++) {
                ripple |= i % 64 > 32 && Math.abs(wet[i * 4 + 2]) > 0.01f;
            }
            assertTrue(ripple, "Regen-Rippel");
            gl.assertNoGlError();
        }
    }

    @Test
    void morphTargetsAreEvaluatedOnGpuWithoutCpuVertexWork() {
        String vertex = "#version 330 core\n" + MorphTargetGpu.FUNCTION_GLSL + """
                layout(location = 0) in vec3 aPos;
                out vec3 vPos;
                void main() { vPos = morphedPosition(aPos); gl_Position = vec4(vPos, 1.0); }
                """;
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int vertices = 100;
            float[] base = new float[vertices * 3];
            float[][] deltas = new float[16][vertices * 3];
            for (int i = 0; i < base.length; i++) {
                base[i] = i * 0.01f;
                for (int t = 0; t < 16; t++) {
                    deltas[t][i] = (t + 1) * 0.001f * (i % 7);
                }
            }
            float[] weights = new float[16];
            for (int t = 0; t < 12; t++) {
                weights[t] = 0.1f + t * 0.05f;
            }
            int program = GlPassSupport.program(vertex, SCENE_FRAGMENT, "vPos");
            GL30.glBindVertexArray(GL30.glGenVertexArrays());
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, GL15.glGenBuffers());
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER, base, GL15.GL_STATIC_DRAW);
            GL20.glEnableVertexAttribArray(0);
            GL20.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, 0, 0);
            int feedback = GL15.glGenBuffers();
            GL30.glBindBufferBase(GL30.GL_TRANSFORM_FEEDBACK_BUFFER, 0, feedback);
            GL15.glBufferData(GL30.GL_TRANSFORM_FEEDBACK_BUFFER, (long) base.length * 4, GL15.GL_STREAM_READ);
            try (MorphTargetGpu morph = new MorphTargetGpu(deltas, vertices)) {
                morph.setWeights(weights);
                GL20.glUseProgram(program);
                morph.bind(program, 1);
                GL11.glEnable(GL30.GL_RASTERIZER_DISCARD);
                GL30.glBeginTransformFeedback(GL11.GL_POINTS);
                GL11.glDrawArrays(GL11.GL_POINTS, 0, vertices);
                GL30.glEndTransformFeedback();
                GL11.glDisable(GL30.GL_RASTERIZER_DISCARD);
                float[] result = new float[base.length];
                GL15.glGetBufferSubData(GL30.GL_TRANSFORM_FEEDBACK_BUFFER, 0, result);
                for (int i = 0; i < base.length; i++) {
                    float expected = base[i];
                    for (int t = 0; t < 16; t++) {
                        expected += weights[t] * deltas[t][i];
                    }
                    assertEquals(expected, result[i], 1e-4f);
                }
                // je Frame nur 16 Gewichte, keine Vertexdaten
                assertEquals(64, morph.uploadedBytes());
            }
            gl.assertNoGlError();
        }
    }

    @Test
    void toonShaderMatchesReferenceWithWarmSkinShadowAndMatCap() {
        String fragment = "#version 330 core\n" + ToonRampShading.FUNCTION_GLSL + """
                uniform float uNdl;
                out vec4 color;
                void main() {
                    color = vec4(toonShade(vec3(0.92, 0.72, 0.62), uNdl, vec3(0.0, 0.0, 1.0),
                            vec3(0.78, 0.45, 0.62), 0.5), 1.0);
                }
                """;
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            float[] stops = {0, 0, 1, 1};
            int ramp = rgba(4, 1, fill(4, 1, (x, y) -> new float[] {stops[x], 0, 0, 1}));
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            int matcap = rgba(1, 1, new float[] {0.2f, 0.1f, 0.05f, 1});
            int program = GlPassSupport.program(GlPassSupport.FULLSCREEN_VERTEX, fragment);
            target(1, 1);
            GL20.glUseProgram(program);
            bind(program, "uRamp", 0, GL11.GL_TEXTURE_2D, ramp);
            bind(program, "uMatCap", 1, GL11.GL_TEXTURE_2D, matcap);
            ToonRampShading toon = new ToonRampShading(stops, new float[] {0.78f, 0.45f, 0.62f});
            for (float ndl : new float[] {-1, 0.1f, 1}) {
                uniform(program, "uNdl", ndl);
                float[] out = draw(program, 1, 1);
                float[] expected = toon.shade(new float[] {0.92f, 0.72f, 0.62f}, ndl,
                        new float[] {0.2f, 0.1f, 0.05f}, 0.5f);
                assertArrayEquals(expected, java.util.Arrays.copyOf(out, 3), 0.01f);
            }
            gl.assertNoGlError();
        }
    }
}
