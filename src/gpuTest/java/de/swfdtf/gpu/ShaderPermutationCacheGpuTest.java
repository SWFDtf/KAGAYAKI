package de.swfdtf.gpu;

import de.swfdtf.core.ShaderPermutationCache;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1644} auf echter GPU (OpenGL 4.1): Eine komplexe 3D-Szene mit 256 Objekten nutzt alle 32
 * Kombinationen aus Skinning, Instancing, Toon, Fog und AlphaTest. Die Ladephase wärmt alle Varianten vor; das
 * erstmalige Betreten der Szene (die ersten Frames des Haupt-Renderloops) verursacht 0 Laufzeit-Compiles und keinen
 * Frame mit mehr als 4 ms CPU-Zeit (inkl. treiberseitig verzögerter Übersetzung beim ersten Draw).
 */
class ShaderPermutationCacheGpuTest {

    private static final int W = 1280;
    private static final int H = 720;
    private static final int OBJECTS = 256;
    private static final int FRAMES = 10;
    private static final long HITCH_NANOS = 4_000_000L;

    private static final String VS = """
            #version 330 core
            layout(location = 0) in vec3 aPos;
            layout(location = 1) in vec3 aNormal;
            layout(location = 2) in vec4 aBoneWeights;
            layout(location = 3) in vec4 aBoneIndices;
            uniform mat4 uViewProj;
            uniform mat4 uModel;
            #ifdef SKINNING
            uniform mat4 uBones[32];
            #endif
            out vec3 vNormal;
            out float vDepth;
            void main() {
                vec4 p = vec4(aPos, 1.0);
                vec3 n = aNormal;
            #ifdef SKINNING
                mat4 skin = uBones[int(aBoneIndices.x)] * aBoneWeights.x + uBones[int(aBoneIndices.y)] * aBoneWeights.y
                          + uBones[int(aBoneIndices.z)] * aBoneWeights.z + uBones[int(aBoneIndices.w)] * aBoneWeights.w;
                p = skin * p;
                n = mat3(skin) * n;
            #endif
                mat4 model = uModel;
            #ifdef INSTANCING
                model[3].xyz += vec3(float(gl_InstanceID % 4), float(gl_InstanceID / 4), 0.0) * 1.5;
            #endif
                vec4 world = model * p;
                gl_Position = uViewProj * world;
                vNormal = mat3(model) * n;
                vDepth = gl_Position.z;
            }
            """;
    private static final String FS = """
            #version 330 core
            in vec3 vNormal;
            in float vDepth;
            uniform vec4 uColor;
            uniform vec3 uLightDir;
            #ifdef FOG
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            #endif
            out vec4 color;
            void main() {
                float ndl = max(dot(normalize(vNormal), normalize(uLightDir)), 0.0);
            #ifdef TOON
                ndl = floor(ndl * 4.0) / 4.0;
                float rim = 1.0 - max(dot(normalize(vNormal), vec3(0.0, 0.0, 1.0)), 0.0);
                ndl += step(0.7, rim) * 0.25;
            #endif
                vec4 c = vec4(uColor.rgb * (0.2 + 0.8 * ndl), uColor.a);
            #ifdef ALPHA_TEST
                if (c.a < 0.5) {
                    discard;
                }
            #endif
            #ifdef FOG
                float f = clamp(exp(-uFogDensity * vDepth), 0.0, 1.0);
                c.rgb = mix(uFogColor, c.rgb, f);
            #endif
                color = c;
            }
            """;

    /** Uniform-Orte je Programm (vom Renderer beim Vorwärmen ermittelt). */
    private final Map<Integer, int[]> locations = new HashMap<>();

    @Test
    void firstEntryIntoComplex3dSceneCausesNoCompileHitchOver4Ms() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int fbo = GL30.glGenFramebuffers();
            int tex = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, W, H, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE,
                    (ByteBuffer) null);
            int depth = GL30.glGenRenderbuffers();
            GL30.glBindRenderbuffer(GL30.GL_RENDERBUFFER, depth);
            GL30.glRenderbufferStorage(GL30.GL_RENDERBUFFER, GL30.GL_DEPTH_COMPONENT24, W, H);
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, tex, 0);
            GL30.glFramebufferRenderbuffer(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL30.GL_RENDERBUFFER, depth);
            assertEquals(GL30.GL_FRAMEBUFFER_COMPLETE, GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER));
            GL11.glViewport(0, 0, W, H);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            int[] mesh = cubeMesh();

            // Szene: 256 Objekte über alle 32 Varianten
            long[] objectKeys = new long[OBJECTS];
            Set<Long> manifest = new LinkedHashSet<>();
            for (int i = 0; i < OBJECTS; i++) {
                objectKeys[i] = (i * 7L) & 31L;
                manifest.add(objectKeys[i]);
            }
            assertEquals(32, manifest.size());

            ShaderPermutationCache cache = new ShaderPermutationCache(VS, FS, ShaderPermutationCache.openGl(p -> {
                locations.put(p, uniformLocations(p));
                drawObject(p, 0, 1);
            }));
            // Ladephase (Ladebildschirm): aktive Varianten vorab kompilieren und wärmen
            int compiled = cache.prewarm(manifest);
            GL11.glFlush();
            assertEquals(32, compiled);

            // Erstmaliges Betreten der Szene im Haupt-Renderloop
            List<Long> frameNanos = new ArrayList<>();
            for (int f = 0; f < FRAMES; f++) {
                long t0 = System.nanoTime();
                renderScene(cache, objectKeys, f);
                GL11.glFlush();
                frameNanos.add(System.nanoTime() - t0);
            }
            gl.assertNoGlError();
            long worst = frameNanos.stream().mapToLong(Long::longValue).max().orElseThrow();
            System.out.printf("#1644: Pre-Warm 32 Varianten in %.1f ms (Ladephase); Renderloop: 0 Compiles erwartet,"
                            + " %d gemessen; erster Frame %.3f ms, schlechtester Frame %.3f ms%n",
                    cache.prewarmNanos() / 1e6, cache.runtimeCompiles(), frameNanos.get(0) / 1e6, worst / 1e6);
            assertEquals(0, cache.runtimeCompiles(), "Compile im Haupt-Renderloop");
            assertTrue(worst < HITCH_NANOS, "Hitch im ersten Betreten: " + worst / 1e6 + " ms");
            cache.close();

            // Gegenprobe ohne Pre-Warming: jeder neue Schlüssel kompiliert im Loop
            ShaderPermutationCache cold = new ShaderPermutationCache(VS, FS, ShaderPermutationCache.openGl(null));
            long coldStart = System.nanoTime();
            for (long key : manifest) {
                int p = cold.acquire(key);
                locations.put(p, uniformLocations(p));
            }
            long coldNanos = System.nanoTime() - coldStart;
            System.out.printf("#1644: Gegenprobe kalt: %d Laufzeit-Compiles, längster %.2f ms, gesamt %.1f ms%n",
                    cold.runtimeCompiles(), cold.maxRuntimeCompileNanos() / 1e6, coldNanos / 1e6);
            assertEquals(32, cold.runtimeCompiles());
            cold.close();

            GL30.glDeleteVertexArrays(mesh[0]);
            GL15.glDeleteBuffers(mesh[1]);
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
            GL30.glDeleteFramebuffers(fbo);
            GL30.glDeleteRenderbuffers(depth);
            GL11.glDeleteTextures(tex);
            gl.assertNoGlError();
        }
    }

    private void renderScene(ShaderPermutationCache cache, long[] keys, int frame) {
        GL11.glClearColor(0.1f, 0.1f, 0.15f, 1f);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        int bound = -1;
        for (int i = 0; i < keys.length; i++) {
            int program = cache.acquire(keys[i]);
            if (program != bound) {
                GL20.glUseProgram(program);
                bound = program;
            }
            int instances = (keys[i] & ShaderPermutationCache.Feature.INSTANCING.bit()) != 0 ? 8 : 1;
            drawObject(program, i + frame, instances);
        }
    }

    private static int[] uniformLocations(int p) {
        return new int[]{
            GL20.glGetUniformLocation(p, "uViewProj"),
            GL20.glGetUniformLocation(p, "uModel"),
            GL20.glGetUniformLocation(p, "uBones"),
            GL20.glGetUniformLocation(p, "uColor"),
            GL20.glGetUniformLocation(p, "uLightDir"),
            GL20.glGetUniformLocation(p, "uFogColor"),
            GL20.glGetUniformLocation(p, "uFogDensity")
        };
    }

    private static final float[] VIEW_PROJ = {
        0.1f, 0, 0, 0,
        0, 0.17f, 0, 0,
        0, 0, -0.05f, 0,
        0, 0, 0.5f, 1
    };
    private static final float[] BONES = identityBones();

    private static float[] identityBones() {
        float[] b = new float[32 * 16];
        for (int i = 0; i < 32; i++) {
            b[i * 16] = 1;
            b[i * 16 + 5] = 1;
            b[i * 16 + 10] = 1;
            b[i * 16 + 15] = 1;
        }
        return b;
    }

    private void drawObject(int program, int index, int instances) {
        int[] loc = locations.get(program);
        float[] model = {
            1, 0, 0, 0,
            0, 1, 0, 0,
            0, 0, 1, 0,
            (index % 16) - 8f, (index / 16 % 16) - 8f, index % 5, 1
        };
        GL20.glUniformMatrix4fv(loc[0], false, VIEW_PROJ);
        GL20.glUniformMatrix4fv(loc[1], false, model);
        if (loc[2] >= 0) {
            GL20.glUniformMatrix4fv(loc[2], false, BONES);
        }
        GL20.glUniform4f(loc[3], 0.8f, 0.5f, 0.3f, (index & 1) == 0 ? 1f : 0.4f);
        GL20.glUniform3f(loc[4], 0.3f, 0.8f, 0.5f);
        if (loc[5] >= 0) {
            GL20.glUniform3f(loc[5], 0.6f, 0.6f, 0.7f);
            GL20.glUniform1f(loc[6], 0.3f);
        }
        if (instances > 1) {
            GL31.glDrawArraysInstanced(GL11.GL_TRIANGLES, 0, 36, instances);
        } else {
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 36);
        }
    }

    /** Würfel mit Position, Normale, Knochengewichten und -indizes (14 Floats je Vertex). */
    private static int[] cubeMesh() {
        float[][] faces = {
            {0, 0, 1}, {0, 0, -1}, {1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}
        };
        float[] data = new float[36 * 14];
        int o = 0;
        for (float[] n : faces) {
            float[] u = Math.abs(n[1]) > 0.5f ? new float[]{1, 0, 0} : new float[]{0, 1, 0};
            float[] v = {n[1] * u[2] - n[2] * u[1], n[2] * u[0] - n[0] * u[2], n[0] * u[1] - n[1] * u[0]};
            float[][] corners = {{-1, -1}, {1, -1}, {1, 1}, {-1, -1}, {1, 1}, {-1, 1}};
            for (float[] c : corners) {
                for (int k = 0; k < 3; k++) {
                    data[o++] = 0.5f * (n[k] + c[0] * u[k] + c[1] * v[k]);
                }
                data[o++] = n[0];
                data[o++] = n[1];
                data[o++] = n[2];
                data[o++] = 0.7f;
                data[o++] = 0.3f;
                data[o++] = 0f;
                data[o++] = 0f;
                data[o++] = 1f;
                data[o++] = 2f;
                data[o++] = 0f;
                data[o++] = 0f;
            }
        }
        int vao = GL30.glGenVertexArrays();
        int vbo = GL15.glGenBuffers();
        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, data, GL15.GL_STATIC_DRAW);
        int stride = 14 * Float.BYTES;
        int[] sizes = {3, 3, 4, 4};
        long offset = 0;
        for (int a = 0; a < sizes.length; a++) {
            GL20.glEnableVertexAttribArray(a);
            GL20.glVertexAttribPointer(a, sizes[a], GL11.GL_FLOAT, false, stride, offset);
            offset += (long) sizes[a] * Float.BYTES;
        }
        return new int[]{vao, vbo};
    }
}
