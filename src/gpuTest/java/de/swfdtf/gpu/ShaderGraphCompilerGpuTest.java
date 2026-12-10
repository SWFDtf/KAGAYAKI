package de.swfdtf.gpu;

import de.swfdtf.graphics.ShaderGraphCompiler;
import de.swfdtf.graphics.ShaderTranspiler;
import de.swfdtf.graphics.ShaderTranspiler.CompiledStage;
import de.swfdtf.graphics.ShaderTranspiler.ProgramSource;
import de.swfdtf.graphics.ShaderTranspiler.Stage;
import de.swfdtf.graphics.ShaderTranspiler.StageSource;
import de.swfdtf.graphics.ShaderTranspiler.Target;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #4637} auf echter GPU: Der aus dem PBR-Standardgraphen generierte Fragment-Shader rendert
 * pixelidentisch zum handgeschriebenen Shader. Beide GLSL-450-Quellen laufen durch dieselbe
 * {@link ShaderTranspiler}-Strecke nach OpenGL 4.1 (Apple M3); verglichen wird das {@code RGBA32F}-Ergebnis
 * bitweise sowie nach Quantisierung auf 8 Bit. (SPIR-V selbst kann OpenGL 4.1 nicht laden; die SPIR-V-Kompilierung
 * über {@code glslc} prüft {@code ShaderGraphCompilerTest}.)
 */
class ShaderGraphCompilerGpuTest {

    private static final int SIZE = 64;

    private static final String VERTEX = """
            #version 450
            layout(location = 0) out vec2 v_uv;
            layout(location = 1) out vec3 v_normal;
            layout(location = 2) out vec3 v_worldPos;
            void main() {
                vec2 p = vec2(float((gl_VertexID << 1) & 2), float(gl_VertexID & 2));
                v_uv = p;
                v_normal = vec3(p.x * 1.4 - 0.7, p.y * 1.2 - 0.6, 1.0);
                v_worldPos = vec3(p * 4.0 - 2.0, 0.5 * p.x);
                gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
            }
            """;

    /** Handgeschriebener PBR-Shader (gleiche Schnittstelle und gleiche Operationsreihenfolge wie der Graph). */
    private static final String HAND_WRITTEN = """
            #version 450
            layout(location = 0) in vec2 v_uv;
            layout(location = 1) in vec3 v_normal;
            layout(location = 2) in vec3 v_worldPos;
            layout(std140, binding = 0) uniform Params {
                float u_metallic;
                float u_roughness;
                vec3 u_lightDir;
                vec3 u_lightColor;
                vec3 u_camPos;
            };
            layout(binding = 1) uniform sampler2D u_baseColor;
            layout(location = 0) out vec4 outColor;

            const float PI = 3.1415927;

            void main() {
                vec3 albedo = texture(u_baseColor, v_uv).xyz;
                vec3 N = normalize(v_normal);
                vec3 V = normalize(u_camPos - v_worldPos);
                vec3 L = normalize(-u_lightDir);
                vec3 H = normalize(L + V);
                float NdotL = max(dot(N, L), 0.0);
                float NdotV = max(dot(N, V), 0.0001);
                float NdotH = max(dot(N, H), 0.0);
                float HdotV = max(dot(H, V), 0.0);
                float a = u_roughness * u_roughness;
                float a2 = a * a;
                float d = NdotH * NdotH * (a2 - 1.0) + 1.0;
                float D = a2 / (PI * d * d);
                float k = (u_roughness + 1.0) * (u_roughness + 1.0) / 8.0;
                float Gl = NdotL / (NdotL * (1.0 - k) + k);
                float Gv = NdotV / (NdotV * (1.0 - k) + k);
                float G = Gl * Gv;
                vec3 F0 = mix(vec3(0.04, 0.04, 0.04), albedo, u_metallic);
                vec3 F = F0 + (vec3(1.0, 1.0, 1.0) - F0) * pow(1.0 - HdotV, 5.0);
                vec3 specular = D * G * F / (4.0 * NdotV * NdotL + 0.0001);
                vec3 kd = (vec3(1.0, 1.0, 1.0) - F) * (1.0 - u_metallic);
                vec3 diffuse = kd * albedo / PI;
                vec3 lit = (diffuse + specular) * u_lightColor * max(dot(N, L), 0.0);
                vec3 color = lit + albedo * 0.03;
                outColor = vec4(color, 1.0);
            }
            """;

    private static String openGl(String fragment) {
        ProgramSource program = new ProgramSource("pbr", List.of(new StageSource("pbr", Stage.VERTEX, VERTEX),
                new StageSource("pbr", Stage.FRAGMENT, fragment)));
        List<CompiledStage> stages = ShaderTranspiler.compile(program, Target.OPENGL_CORE);
        return stages.stream().filter(s -> s.stage() == Stage.FRAGMENT).findFirst().orElseThrow().glsl();
    }

    private static String openGlVertex() {
        ProgramSource program = new ProgramSource("pbr", List.of(new StageSource("pbr", Stage.VERTEX, VERTEX),
                new StageSource("pbr", Stage.FRAGMENT, HAND_WRITTEN)));
        return ShaderTranspiler.compile(program, Target.OPENGL_CORE).stream()
                .filter(s -> s.stage() == Stage.VERTEX).findFirst().orElseThrow().glsl();
    }

    /** Rendert den Shader in ein {@code RGBA32F}-Ziel und liefert die Pixel. */
    private static float[] render(String vertex, String fragment, int baseTexture) {
        int program = GlPassSupport.program(vertex, fragment);
        GL20.glUseProgram(program);
        ByteBuffer params = params(program);
        int blockIndex = GL31.glGetUniformBlockIndex(program, "Params");
        assertTrue(blockIndex != GL31.GL_INVALID_INDEX, "Uniform-Block Params fehlt");
        GL31.glUniformBlockBinding(program, blockIndex, 0);
        int ubo = GL15.glGenBuffers();
        GL15.glBindBuffer(GL31.GL_UNIFORM_BUFFER, ubo);
        GL15.glBufferData(GL31.GL_UNIFORM_BUFFER, params, GL15.GL_STATIC_DRAW);
        GL30.glBindBufferBase(GL31.GL_UNIFORM_BUFFER, 0, ubo);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "u_baseColor"), 0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, baseTexture);
        int target = GlPassSupport.texture(GL30.GL_RGBA32F, SIZE, SIZE, GL11.GL_RGBA, null);
        int fbo = GlPassSupport.framebuffer(target, SIZE, SIZE);
        int vao = GL30.glGenVertexArrays();
        GL30.glBindVertexArray(vao);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glClearColor(0, 0, 0, 0);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
        float[] pixels = GlPassSupport.read(SIZE, SIZE, GL11.GL_RGBA, 4);
        GL30.glBindVertexArray(0);
        GL30.glDeleteVertexArrays(vao);
        GL30.glDeleteFramebuffers(fbo);
        GL11.glDeleteTextures(target);
        GL15.glDeleteBuffers(ubo);
        GL20.glDeleteProgram(program);
        return pixels;
    }

    /** std140-Daten des Blocks {@code Params} über die vom Treiber für <em>dieses</em> Programm gemeldeten Offsets. */
    private static ByteBuffer params(int program) {
        String[] names = {"u_metallic", "u_roughness", "u_lightDir", "u_lightColor", "u_camPos"};
        float[][] values = {{0.3f}, {0.45f}, {-0.3f, -0.8f, -0.5f}, {3.0f, 2.8f, 2.5f}, {0.2f, 0.3f, 3.0f}};
        int[] offsets = new int[names.length];
        for (int i = 0; i < names.length; i++) {
            int index = GL31.glGetUniformIndices(program, names[i]);
            offsets[i] = GL31.glGetActiveUniformsi(program, index, GL31.GL_UNIFORM_OFFSET);
        }
        ByteBuffer data = ByteBuffer.allocateDirect(256).order(ByteOrder.nativeOrder());
        for (int i = 0; i < names.length; i++) {
            for (int c = 0; c < values[i].length; c++) {
                data.putFloat(offsets[i] + c * 4, values[i][c]);
            }
        }
        data.limit(256);
        return data;
    }

    @Test
    void generatedPbrShaderRendersPixelIdenticalToTheHandWrittenShader() {
        try (GlTestContext gl = GlTestContext.create(SIZE, SIZE)) {
            String generated = openGl(ShaderGraphCompiler.compile(ShaderGraphCompiler.pbrStandardGraph()).glsl());
            String hand = openGl(HAND_WRITTEN);
            String vertex = openGlVertex();

            float[] tex = new float[8 * 8 * 4];
            for (int y = 0; y < 8; y++) {
                for (int x = 0; x < 8; x++) {
                    int i = (y * 8 + x) * 4;
                    tex[i] = (x + 1) / 8f;
                    tex[i + 1] = 0.2f + 0.1f * y;
                    tex[i + 2] = ((x ^ y) & 1) == 0 ? 0.9f : 0.15f;
                    tex[i + 3] = 1f;
                }
            }
            int base = GlPassSupport.texture(GL30.GL_RGBA32F, 8, 8, GL11.GL_RGBA, tex);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);

            float[] a = render(vertex, generated, base);
            float[] b = render(vertex, hand, base);
            gl.assertNoGlError();

            int bitMismatches = 0;
            int byteMismatches = 0;
            double maxDiff = 0;
            double min = Double.MAX_VALUE;
            double max = -Double.MAX_VALUE;
            for (int i = 0; i < a.length; i++) {
                if (Float.floatToRawIntBits(a[i]) != Float.floatToRawIntBits(b[i])) {
                    bitMismatches++;
                }
                if (Math.round(Math.min(1f, Math.max(0f, a[i])) * 255) != Math.round(Math.min(1f, Math.max(0f, b[i]))
                        * 255)) {
                    byteMismatches++;
                }
                maxDiff = Math.max(maxDiff, Math.abs(a[i] - b[i]));
                min = Math.min(min, a[i]);
                max = Math.max(max, a[i]);
            }
            System.out.printf("[#4637 GPU] %s: %d Pixel, bitweise Abweichungen %d, 8-Bit-Abweichungen %d, "
                    + "max. |Δ| = %.3e, Wertebereich [%.3f, %.3f]%n", gl.renderer(), SIZE * SIZE, bitMismatches,
                    byteMismatches, maxDiff, min, max);
            assertTrue(max - min > 0.2, "Bild ist (nahezu) konstant — Test ohne Aussagekraft");
            assertEquals(0, byteMismatches, "nicht pixelidentisch (8 Bit)");
            assertEquals(0, bitMismatches, "nicht bitidentisch (Float)");
            GL11.glDeleteTextures(base);
        }
    }
}
