package de.swfdtf.gpu;

import de.swfdtf.graphics.TerrainHeightmap;
import de.swfdtf.math.Vec3;
import de.swfdtf.physics.PhysicsWorld;
import de.swfdtf.physics.QueryHit;
import de.swfdtf.physics.SceneQuery;
import de.swfdtf.world.TerrainColliderGenerator;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.nio.FloatBuffer;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Heightfield-Kollider gegen die echte GPU-Heightmap ({@code #3838}): Die Höhen werden in eine {@code R32F}-Textur
 * geladen, von der GPU mit der vertikalen Terrain-Skalierung multipliziert (Fragment-Shader in ein
 * {@code R32F}-Ziel) und zurückgelesen. Raycasts gegen die Physik-Heightfields müssen an 1.000 Stichproben auf
 * 0,5 mm mit der aus dieser GPU-Heightmap aufgespannten Dreiecksfläche übereinstimmen.
 */
class TerrainColliderGeneratorGpuTest {

    private static final int N = 129;
    private static final double SPACING = 0.5;
    private static final float SCALE = 3.7f;

    private static int compile(int type, String src) {
        int s = GL20.glCreateShader(type);
        GL20.glShaderSource(s, src);
        GL20.glCompileShader(s);
        assertEquals(GL11.GL_TRUE, GL20.glGetShaderi(s, GL20.GL_COMPILE_STATUS), GL20.glGetShaderInfoLog(s));
        return s;
    }

    /** Skaliert die Heightmap auf der GPU und liest das Ergebnis zurück. */
    private static float[] gpuScaledHeights(float[] heights) {
        int src = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, src);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_R32F, N, N, 0, GL11.GL_RED, GL11.GL_FLOAT, heights);
        int dst = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, dst);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_R32F, N, N, 0, GL11.GL_RED, GL11.GL_FLOAT,
                (FloatBuffer) null);
        int fbo = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, dst, 0);
        assertEquals(GL30.GL_FRAMEBUFFER_COMPLETE, GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER));
        int program = GL20.glCreateProgram();
        GL20.glAttachShader(program, compile(GL20.GL_VERTEX_SHADER, "#version 410 core\n"
                + "void main() { vec2 p = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);"
                + " gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0); }"));
        GL20.glAttachShader(program, compile(GL20.GL_FRAGMENT_SHADER, "#version 410 core\n"
                + "uniform sampler2D uTex; uniform float uScale; out float o;\n"
                + "void main() { o = texelFetch(uTex, ivec2(gl_FragCoord.xy), 0).r * uScale; }"));
        GL20.glLinkProgram(program);
        assertEquals(GL11.GL_TRUE, GL20.glGetProgrami(program, GL20.GL_LINK_STATUS), GL20.glGetProgramInfoLog(program));
        GL20.glUseProgram(program);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uTex"), 0);
        GL20.glUniform1f(GL20.glGetUniformLocation(program, "uScale"), SCALE);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, src);
        GL11.glViewport(0, 0, N, N);
        GL30.glBindVertexArray(GL30.glGenVertexArrays());
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
        float[] out = new float[N * N];
        GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1);
        GL11.glReadPixels(0, 0, N, N, GL11.GL_RED, GL11.GL_FLOAT, out);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
        return out;
    }

    /** Dreiecksfläche des Gittermeshes (Diagonale (i,j)-(i+1,j+1)) über den GPU-Höhen. */
    private static double surface(float[] gpu, double lx, double lz) {
        double fx = lx / SPACING;
        double fz = lz / SPACING;
        int ix = (int) Math.min(N - 2, Math.floor(fx));
        int iz = (int) Math.min(N - 2, Math.floor(fz));
        double h00 = gpu[iz * N + ix];
        double h10 = gpu[iz * N + ix + 1];
        double h01 = gpu[(iz + 1) * N + ix];
        double h11 = gpu[(iz + 1) * N + ix + 1];
        double u = fx - ix;
        double v = fz - iz;
        return u >= v ? h00 + u * (h10 - h00) + v * (h11 - h10) : h00 + u * (h11 - h01) + v * (h01 - h00);
    }

    @Test
    void physicsRaycastsMatchTheGpuHeightmapWithin0Point5Millimeters() throws Exception {
        TerrainHeightmap map = new TerrainHeightmap(N, N, SPACING);
        float[] raw = new float[N * N];
        Random rnd = new Random(38380);
        for (int z = 0; z < N; z++) {
            for (int x = 0; x < N; x++) {
                float h = (float) (9.0 * Math.sin(x * 0.11) * Math.cos(z * 0.07) + rnd.nextDouble());
                raw[z * N + x] = h;
                map.setHeight(x, z, h);
            }
        }
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            float[] gpu = gpuScaledHeights(raw);
            gl.assertNoGlError();
            PhysicsWorld world = new PhysicsWorld();
            ExecutorService pool = Executors.newFixedThreadPool(4);
            try {
                TerrainColliderGenerator gen = new TerrainColliderGenerator(world,
                        new TerrainColliderGenerator.HeightSource() {
                    @Override
                    public int samplesX() {
                        return N;
                    }

                    @Override
                    public int samplesZ() {
                        return N;
                    }

                    @Override
                    public double spacing() {
                        return SPACING;
                    }

                    @Override
                    public void readRect(int x0, int z0, int w, int h, float[] out) {
                        map.readRect(x0, z0, w, h, out);
                    }
                }, 32, 0.0, 0.0, 0.0, pool);
                gen.setVerticalScale(SCALE);
                long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(30);
                while (!gen.isComplete()) {
                    assertTrue(System.nanoTime() < end, "Timeout");
                    gen.integrate(4);
                    Thread.onSpinWait();
                }
                assertEquals(16, gen.bodyCount());
                SceneQuery query = new SceneQuery(world);
                QueryHit hit = new QueryHit();
                Random r = new Random(7);
                double extent = (N - 1) * SPACING;
                double max = 0.0;
                for (int i = 0; i < 1000; i++) {
                    double x = 0.01 + r.nextDouble() * (extent - 0.02);
                    double z = 0.01 + r.nextDouble() * (extent - 0.02);
                    assertTrue(query.raycastFirst(new Vec3(x, 500.0, z), new Vec3(0, -1, 0), 1000.0, -1, hit));
                    max = Math.max(max, Math.abs(hit.pointY() - surface(gpu, x, z)));
                }
                System.out.printf("#3838 (%s): max. Abweichung Raycast vs. GPU-Heightmap %.6f mm%n", gl.renderer(),
                        max * 1000.0);
                assertTrue(max <= 0.0005, "Abweichung " + max * 1000.0 + " mm");
            } finally {
                pool.shutdownNow();
            }
        }
    }
}
