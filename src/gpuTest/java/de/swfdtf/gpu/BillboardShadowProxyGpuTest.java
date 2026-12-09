package de.swfdtf.gpu;

import de.swfdtf.graphics.BillboardShadowProxy;
import de.swfdtf.graphics.BillboardShadowProxy.AlphaMask;
import de.swfdtf.graphics.BillboardShadowProxy.Proxy;
import de.swfdtf.graphics.BillboardShadowProxy.Sprite;
import de.swfdtf.math.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1633} auf echter GPU: Der Alpha-Test-Proxy-Pass schreibt die Tiefe der lichtausgerichteten Ebene nur
 * an undurchsichtigen Texeln in einen echten {@code DEPTH_COMPONENT32F}-Cascade-Tiefenpuffer; Silhouette und Tiefe
 * stimmen für rotierendes Sonnenlicht mit der CPU-Referenz ({@code hitProxy}) überein.
 */
class BillboardShadowProxyGpuTest {

    private static final int N = 256;
    private static final int TEX_W = 32;
    private static final int TEX_H = 64;
    private static final float NEAR = 0.1f;
    private static final float FAR = 40f;
    private static final double HALF = 1.6;

    private static boolean opaque(int tx, int ty) {
        double u = (tx + 0.5) / TEX_W;
        double v = (ty + 0.5) / TEX_H;
        double dx = (u - 0.5) * 0.8;
        double dy = (v - 0.12) * 1.7;
        boolean head = dx * dx + dy * dy < 0.12 * 0.12;
        boolean torso = u > 0.28 && u < 0.72 && v > 0.25 && v < 0.6;
        boolean legs = v >= 0.6 && u > 0.3 && u < 0.7;
        return head || torso || legs;
    }

    @Test
    void alphaTestedProxyDepthMatchesTheCpuSilhouetteForRotatingSunlight() {
        float[] rgba = new float[TEX_W * TEX_H * 4];
        boolean[] flags = new boolean[TEX_W * TEX_H];
        for (int y = 0; y < TEX_H; y++) {
            for (int x = 0; x < TEX_W; x++) {
                boolean o = opaque(x, y);
                flags[y * TEX_W + x] = o;
                rgba[(y * TEX_W + x) * 4] = 1f;
                rgba[(y * TEX_W + x) * 4 + 3] = o ? 1f : 0f;
            }
        }
        Sprite sprite = new Sprite(new Vec3(0.0, 0.0, 0.0), 0.8, 1.7, Vec3.UNIT_X, new AlphaMask(TEX_W, TEX_H, flags));
        try (GlTestContext gl = GlTestContext.create(64, 64); BillboardShadowProxy.GlPass pass =
                new BillboardShadowProxy.GlPass()) {
            int colorTex = GlPassSupport.texture(GL11.GL_RGBA8, TEX_W, TEX_H, GL11.GL_RGBA, rgba);
            int fboColor = GlPassSupport.texture(GL11.GL_RGBA8, N, N, GL11.GL_RGBA, null);
            int depthTex = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, depthTex);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_DEPTH_COMPONENT32F, N, N, 0, GL11.GL_DEPTH_COMPONENT,
                    GL11.GL_FLOAT, (ByteBuffer) null);
            int fbo = GlPassSupport.framebuffer(fboColor, N, N);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL11.GL_TEXTURE_2D, depthTex, 0);
            int worstMismatch = 0;
            int minOpaque = Integer.MAX_VALUE;
            double worstDepth = 0.0;
            for (int az = 0; az < 360; az += 45) {
                double a = Math.toRadians(az);
                double e = Math.toRadians(45.0);
                Vec3 light = new Vec3(-Math.cos(e) * Math.sin(a), -Math.sin(e), -Math.cos(e) * Math.cos(a));
                Proxy proxy = BillboardShadowProxy.orientProxy(sprite, light);
                // Orthografische Licht-Kamera auf den Sprite-Mittelpunkt
                Vector3f dir = new Vector3f((float) light.x(), (float) light.y(), (float) light.z());
                Vector3f center = new Vector3f(0f, 0.85f, 0f);
                Vector3f eye = new Vector3f(center).sub(new Vector3f(dir).mul(10f));
                Vector3f up = Math.abs(light.y()) > 0.99 ? new Vector3f(0, 0, 1) : new Vector3f(0, 1, 0);
                Matrix4f view = new Matrix4f().lookAt(eye, center, up);
                Matrix4f proj = new Matrix4f().ortho((float) -HALF, (float) HALF, (float) -HALF, (float) HALF, NEAR,
                        FAR);
                float[] viewProj = new Matrix4f(proj).mul(view).get(new float[16]);
                GL11.glClearDepth(1.0);
                GL11.glDepthMask(true);
                GL11.glClearColor(0f, 0f, 0f, 0f);
                GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
                pass.draw(proxy, colorTex, viewProj, 0.5f);
                gl.assertNoGlError();
                FloatBuffer depth = ByteBuffer.allocateDirect(N * N * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
                GL11.glReadPixels(0, 0, N, N, GL11.GL_DEPTH_COMPONENT, GL11.GL_FLOAT, depth);
                Matrix4f inv = new Matrix4f(view).invert();
                int mismatch = 0;
                int opaquePixels = 0;
                for (int y = 0; y < N; y++) {
                    for (int x = 0; x < N; x++) {
                        double nx = (x + 0.5) / N * 2.0 - 1.0;
                        double ny = (y + 0.5) / N * 2.0 - 1.0;
                        Vector3f origin = inv.transformPosition(new Vector3f((float) (nx * HALF), (float) (ny * HALF),
                                -NEAR));
                        Vec3 o = new Vec3(origin.x, origin.y, origin.z);
                        double t = BillboardShadowProxy.hitProxy(proxy, o, light, FAR);
                        boolean cpuOpaque = Double.isFinite(t);
                        float d = depth.get(y * N + x);
                        boolean gpuOpaque = d < 1.0f;
                        if (cpuOpaque != gpuOpaque) {
                            mismatch++;
                        } else if (cpuOpaque) {
                            double expected = (t + NEAR - NEAR) / (FAR - NEAR);
                            worstDepth = Math.max(worstDepth, Math.abs(expected - d) * (FAR - NEAR));
                        }
                        opaquePixels += cpuOpaque ? 1 : 0;
                    }
                }
                worstMismatch = Math.max(worstMismatch, mismatch);
                minOpaque = Math.min(minOpaque, opaquePixels);
            }
            System.out.printf("[#1633 GPU] %s: Proxy-Tiefenpass in echten D32F-Puffer (256x256), 8 Sonnenazimute: "
                    + "max. %d Pixel Silhouetten-Abweichung zur CPU (Randpixel), min. %d Silhouettenpixel, max. "
                    + "Tiefenfehler %.2e m%n", gl.renderer(), worstMismatch, minOpaque, worstDepth);
            assertTrue(minOpaque > 1500, "Silhouette hat Fläche bei jedem Azimut: " + minOpaque);
            assertTrue(worstMismatch < 0.004 * minOpaque, "Alpha-Test-Silhouette = CPU: " + worstMismatch);
            assertTrue(worstDepth < 1e-3, "Proxy-Tiefe stimmt: " + worstDepth);
            GL11.glDeleteTextures(new int[]{colorTex, fboColor, depthTex});
            GL30.glDeleteFramebuffers(fbo);
        }
    }
}
