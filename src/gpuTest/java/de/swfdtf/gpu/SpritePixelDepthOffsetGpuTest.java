package de.swfdtf.gpu;

import de.swfdtf.graphics.SpritePixelDepthOffset;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1632} auf echter GPU: Die Füße eines 2D-Sprites werden bei Pixel-Depth-Offset unterhalb der echten,
 * gerasterten 3D-Wasseroberfläche (Depth-Maske im {@code DEPTH_COMPONENT32F}-Puffer) pixelgenau abgeschnitten; das
 * Ergebnis stimmt Pixel für Pixel mit der analytischen CPU-Referenz überein.
 */
class SpritePixelDepthOffsetGpuTest {

    private static final int N = 256;
    private static final int TEX = 64;
    private static final float NEAR = 0.1f;
    private static final float FAR = 100f;
    private static final float Z0 = 3.0f;
    private static final float MAX_OFFSET = 2.0f;
    private static final double TAN_HALF_FOV = Math.tan(Math.toRadians(30.0));
    private static final double AMBIGUOUS = 5e-6;

    private static final String WATER_VERTEX = """
            #version 330 core
            uniform mat4 uViewProj;
            void main() {
                vec2 c = vec2(float(gl_VertexID & 1) * 2.0 - 1.0, float((gl_VertexID >> 1) & 1) * 2.0 - 1.0);
                gl_Position = uViewProj * vec4(c.x * 50.0, 0.0, c.y * 50.0, 1.0);
            }
            """;

    private static final String WATER_FRAGMENT = """
            #version 330 core
            out vec4 fragColor;
            void main() {
                fragColor = vec4(0.0, 0.0, 1.0, 1.0);
            }
            """;

    private static float alpha(int tx, int ty) {
        double dx = (tx + 0.5) / TEX - 0.5;
        double dy = (ty + 0.5) / TEX - 0.5;
        return dx * dx / 0.2 + dy * dy / 0.24 <= 1.0 ? 1.0f : 0.0f;
    }

    private static float offset(int tx, int ty) {
        double u = (tx + 0.5) / TEX;
        double v = (ty + 0.5) / TEX;
        return (float) Math.min(1.0, Math.max(0.0, v + 0.12 * Math.sin(u * 17.0)));
    }

    private static float[] colorData() {
        float[] data = new float[TEX * TEX * 4];
        for (int ty = 0; ty < TEX; ty++) {
            for (int tx = 0; tx < TEX; tx++) {
                int i = (ty * TEX + tx) * 4;
                data[i] = 1f;
                data[i + 3] = alpha(tx, ty);
            }
        }
        return data;
    }

    private static float[] offsetData(boolean zero) {
        float[] data = new float[TEX * TEX];
        for (int ty = 0; ty < TEX; ty++) {
            for (int tx = 0; tx < TEX; tx++) {
                data[ty * TEX + tx] = zero ? 0f : offset(tx, ty);
            }
        }
        return data;
    }

    /** Rendert Wasser (Depth-Maske) und Sprite; liefert 0 = leer, 1 = Wasser, 2 = Sprite je Pixel. */
    private static int[] render(GlTestContext gl, Matrix4f view, float[] viewProj, int colorTex, int offsetTex,
                                int waterProgram, SpritePixelDepthOffset.GlPass pass, int vao) {
        int fboColor = GlPassSupport.texture(GL11.GL_RGBA8, N, N, GL11.GL_RGBA, null);
        int depthTex = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, depthTex);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_DEPTH_COMPONENT32F, N, N, 0, GL11.GL_DEPTH_COMPONENT,
                GL11.GL_FLOAT, (ByteBuffer) null);
        int fbo = GlPassSupport.framebuffer(fboColor, N, N);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL11.GL_TEXTURE_2D, depthTex, 0);
        GL11.glClearColor(0f, 0f, 0f, 0f);
        GL11.glClearDepth(1.0);
        GL11.glDepthMask(true);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        // 1. 3D-Wasseroberfläche als echte Geometrie in die Depth-Maske
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthFunc(GL11.GL_LESS);
        GL20.glUseProgram(waterProgram);
        GL20.glUniformMatrix4fv(GL20.glGetUniformLocation(waterProgram, "uViewProj"), false, viewProj);
        GL30.glBindVertexArray(vao);
        GL11.glDrawArrays(GL11.GL_TRIANGLE_STRIP, 0, 4);
        GL20.glUseProgram(0);
        // 2. Sprite-Billboard mit PDO, pixelaligniert auf NDC x in [-0.5, 0.5], y in [-0.25, 0.75]
        Matrix4f inv = new Matrix4f(view).invert();
        float h = (float) (0.5 * TAN_HALF_FOV * Z0);
        Vector3f center = inv.transformPosition(new Vector3f(0f, (float) (0.25 * TAN_HALF_FOV * Z0), -Z0));
        Vector3f right = inv.transformDirection(new Vector3f(h, 0f, 0f));
        Vector3f up = inv.transformDirection(new Vector3f(0f, h, 0f));
        pass.draw(colorTex, offsetTex, viewProj, new float[]{center.x, center.y, center.z},
                new float[]{right.x, right.y, right.z}, new float[]{up.x, up.y, up.z}, MAX_OFFSET, NEAR, FAR, 0.5f);
        GL30.glBindVertexArray(0);
        gl.assertNoGlError();
        ByteBuffer px = MemoryUtil.memAlloc(N * N * 4);
        GL11.glReadPixels(0, 0, N, N, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, px);
        int[] out = new int[N * N];
        for (int i = 0; i < N * N; i++) {
            int r = px.get(i * 4) & 0xFF;
            int b = px.get(i * 4 + 2) & 0xFF;
            out[i] = r > 128 ? 2 : (b > 128 ? 1 : 0);
        }
        MemoryUtil.memFree(px);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
        GL30.glDeleteFramebuffers(fbo);
        GL11.glDeleteTextures(new int[]{fboColor, depthTex});
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        return out;
    }

    @Test
    void spriteFeetBelowTheWaterSurfaceAreCutPixelExactByTheDepthMask() {
        try (GlTestContext gl = GlTestContext.create(64, 64);
             SpritePixelDepthOffset.GlPass pass = new SpritePixelDepthOffset.GlPass()) {
            Vector3f eye = new Vector3f(0f, 1.5f, 0f);
            double pitch = Math.toRadians(20.0);
            Vector3f forward = new Vector3f(0f, (float) -Math.sin(pitch), (float) -Math.cos(pitch));
            Matrix4f view = new Matrix4f().lookAt(eye, new Vector3f(eye).add(forward), new Vector3f(0f, 1f, 0f));
            Matrix4f proj = new Matrix4f().perspective((float) Math.toRadians(60.0), 1f, NEAR, FAR);
            float[] viewProj = new Matrix4f(proj).mul(view).get(new float[16]);

            int colorTex = GlPassSupport.texture(GL11.GL_RGBA8, TEX, TEX, GL11.GL_RGBA, colorData());
            int offsetTex = GlPassSupport.texture(GL30.GL_R32F, TEX, TEX, GL11.GL_RED, offsetData(false));
            int zeroTex = GlPassSupport.texture(GL30.GL_R32F, TEX, TEX, GL11.GL_RED, offsetData(true));
            int waterProgram = GlPassSupport.program(WATER_VERTEX, WATER_FRAGMENT);
            int vao = GL30.glGenVertexArrays();

            long nanos = gl.gpuTimeNanos(() ->
                    render(gl, view, viewProj, colorTex, offsetTex, waterProgram, pass, vao));
            int[] gpu = render(gl, view, viewProj, colorTex, offsetTex, waterProgram, pass, vao);
            int[] gpuFlat = render(gl, view, viewProj, colorTex, zeroTex, waterProgram, pass, vao);

            Matrix4f inv = new Matrix4f(view).invert();
            int mismatches = 0;
            int ambiguous = 0;
            int spritePixels = 0;
            int cutPixels = 0;
            int flatMismatches = 0;
            for (int y = 0; y < N; y++) {
                for (int x = 0; x < N; x++) {
                    double nx = (x + 0.5) / N * 2.0 - 1.0;
                    double ny = (y + 0.5) / N * 2.0 - 1.0;
                    Vector3f dir = inv.transformDirection(new Vector3f((float) (nx * TAN_HALF_FOV),
                            (float) (ny * TAN_HALF_FOV), -1f));
                    double water = 1.0;
                    boolean hasWater = false;
                    if (dir.y < 0f) {
                        double t = -eye.y / dir.y;
                        double wx = eye.x + t * dir.x;
                        double wz = eye.z + t * dir.z;
                        if (Math.abs(wx) <= 50.0 && Math.abs(wz) <= 50.0 && t < FAR) {
                            water = SpritePixelDepthOffset.windowDepth(t, NEAR, FAR);
                            hasWater = true;
                        }
                    }
                    boolean inRect = x >= 64 && x < 192 && y >= 96 && y < 224;
                    int tx = (x - 64) / 2;
                    int ty = (223 - y) / 2;
                    boolean opaque = inRect && alpha(tx, ty) >= 0.5f;
                    int expected = hasWater ? 1 : 0;
                    int expectedFlat = expected;
                    boolean skip = false;
                    if (opaque) {
                        double spriteDepth = SpritePixelDepthOffset.fragmentDepth(Z0, offset(tx, ty), MAX_OFFSET,
                                NEAR, FAR);
                        double flatDepth = SpritePixelDepthOffset.fragmentDepth(Z0, 0.0, MAX_OFFSET, NEAR, FAR);
                        spritePixels++;
                        if (Math.abs(spriteDepth - water) < AMBIGUOUS || Math.abs(flatDepth - water) < AMBIGUOUS) {
                            skip = true;
                            ambiguous++;
                        }
                        if (SpritePixelDepthOffset.visible(spriteDepth, water)) {
                            expected = 2;
                        } else {
                            cutPixels++;
                        }
                        if (SpritePixelDepthOffset.visible(flatDepth, water)) {
                            expectedFlat = 2;
                        }
                    }
                    if (!skip) {
                        mismatches += gpu[y * N + x] != expected ? 1 : 0;
                        flatMismatches += gpuFlat[y * N + x] != expectedFlat ? 1 : 0;
                    }
                }
            }
            int visiblePixels = 0;
            int visibleFlat = 0;
            for (int i = 0; i < N * N; i++) {
                visiblePixels += gpu[i] == 2 ? 1 : 0;
                visibleFlat += gpuFlat[i] == 2 ? 1 : 0;
            }
            System.out.printf("[#1632 GPU] %s: %d Sprite-Pixel, davon %d durch die Wasser-Depth-Maske abgeschnitten "
                            + "(sichtbar %d, ohne PDO %d); Abweichungen GPU/CPU %d (ohne PDO %d), mehrdeutig %d; "
                            + "Gesamtzeit Wasser+Sprite %.3f ms%n", gl.renderer(), spritePixels, cutPixels,
                    visiblePixels, visibleFlat, mismatches, flatMismatches, ambiguous, nanos / 1e6);
            gl.assertNoGlError();
            assertTrue(spritePixels > 4000, "Sprite hat Fläche");
            assertTrue(cutPixels > 500 && visiblePixels > 500, "sowohl sichtbare als auch abgeschnittene Pixel");
            assertEquals(0, mismatches, "Schnittkante pixelgenau wie die CPU-Referenz");
            assertEquals(0, flatMismatches, "auch der Kontrollfall ohne Offset stimmt");
            assertTrue(visiblePixels < visibleFlat, "PDO schneidet mehr Fußpixel ab als ein flaches Billboard");
            assertTrue(ambiguous < spritePixels / 500, "kaum mehrdeutige Tiefengleichheit");
            GL20.glDeleteProgram(waterProgram);
            GL30.glDeleteVertexArrays(vao);
            GL11.glDeleteTextures(new int[]{colorTex, offsetTex, zeroTex});
        }
    }
}
