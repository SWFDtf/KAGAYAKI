package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link ReversedZDepth} ({@code #1625}).
 */
class ReversedZDepthTest {

    private static final int W = 1280;
    private static final int H = 720;
    private static final double FOV = 60.0;
    private static final double NEAR = 0.1;
    private static final double FAR = 10_000.0;
    private static final int BACK = 1;
    private static final int FRONT = 2;

    /** Zwei parallele Quads (je 2 Dreiecke) im Abstand {@code gap}, um 25° gedreht, Zentrum 500 m entfernt. */
    private static float[][][] coplanarQuads(double distance, double gap) {
        double angle = Math.toRadians(25.0);
        double nx = Math.sin(angle);
        double nz = Math.cos(angle);
        double tx = Math.cos(angle);
        double tz = -Math.sin(angle);
        double halfW = 300.0;
        double halfH = 200.0;
        float[][][] quads = new float[2][4][];
        for (int q = 0; q < 2; q++) {
            double offset = q == 0 ? 0.0 : gap;
            double cx = nx * offset;
            double cz = -distance + nz * offset;
            int k = 0;
            for (int sy = -1; sy <= 1; sy += 2) {
                for (int sx = -1; sx <= 1; sx += 2) {
                    quads[q][k++] = new float[]{
                        (float) (cx + tx * halfW * sx), (float) (halfH * sy), (float) (cz + tz * halfW * sx)};
                }
            }
        }
        return quads;
    }

    private static void drawQuad(ReversedZDepth.DepthBuffer db, float[] vp, float[][] q, int id) {
        db.drawTriangle(vp, q[0], q[1], q[3], id);
        db.drawTriangle(vp, q[0], q[3], q[2], id);
    }

    /** Zählt Pixel, in denen die vordere Fläche nicht in beiden Zeichenreihenfolgen gewinnt. */
    private static int[] zFightingPixels(ReversedZDepth.DepthMode mode, float[] projection) {
        float[][][] quads = coplanarQuads(500.0, 0.0005);
        ReversedZDepth.DepthBuffer backFirst = new ReversedZDepth.DepthBuffer(W, H, mode);
        drawQuad(backFirst, projection, quads[0], BACK);
        drawQuad(backFirst, projection, quads[1], FRONT);
        ReversedZDepth.DepthBuffer frontFirst = new ReversedZDepth.DepthBuffer(W, H, mode);
        drawQuad(frontFirst, projection, quads[1], FRONT);
        drawQuad(frontFirst, projection, quads[0], BACK);
        int covered = 0;
        int fighting = 0;
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                int a = backFirst.id(x, y);
                int b = frontFirst.id(x, y);
                if (a == 0 && b == 0) {
                    continue;
                }
                covered++;
                if (a != FRONT || b != FRONT) {
                    fighting++;
                }
            }
        }
        return new int[]{covered, fighting};
    }

    @Test
    void halfMillimeterCoplanarSurfacesAt500MetersShowNoZFighting() {
        float[] projection = ReversedZDepth.infiniteProjection(FOV, (double) W / H, NEAR);
        int[] result = zFightingPixels(ReversedZDepth.DepthMode.REVERSED_FLOAT32, projection);
        System.out.printf("Reversed-Z: %d abgedeckte Pixel, %d Z-Fighting-Pixel%n", result[0], result[1]);
        assertTrue(result[0] > 100_000, "Flächen müssen einen großen Bildteil abdecken: " + result[0]);
        assertEquals(0, result[1]);

        float[] finite = ReversedZDepth.finiteProjection(FOV, (double) W / H, NEAR, FAR);
        int[] finiteResult = zFightingPixels(ReversedZDepth.DepthMode.REVERSED_FLOAT32, finite);
        assertEquals(0, finiteResult[1], "auch mit endlicher Far-Plane");
    }

    @Test
    void conventionalDepthBuffersZFightInTheSameScene() {
        float[] projection = ReversedZDepth.conventionalProjection(FOV, (double) W / H, NEAR, FAR);
        int[] unorm24 = zFightingPixels(ReversedZDepth.DepthMode.CONVENTIONAL_UNORM24, projection);
        int[] float32 = zFightingPixels(ReversedZDepth.DepthMode.CONVENTIONAL_FLOAT32, projection);
        System.out.printf("Klassisch: 24-Bit %d / %d, Float32 %d / %d Z-Fighting-Pixel%n",
                unorm24[1], unorm24[0], float32[1], float32[0]);
        assertTrue(unorm24[1] > unorm24[0] / 4, "Kontrollfall 24 Bit muss Z-Fighting zeigen");
        assertTrue(float32[1] > float32[0] / 4, "Kontrollfall Float32 ohne Reversed-Z muss Z-Fighting zeigen");
    }

    @Test
    void projectionMapsNearToOneAndFarToZero() {
        float[] inf = ReversedZDepth.infiniteProjection(FOV, 1.0, NEAR);
        assertEquals(1.0, depthAt(inf, NEAR), 1e-6);
        assertEquals(NEAR / 1000.0, depthAt(inf, 1000.0), 1e-9);
        float[] fin = ReversedZDepth.finiteProjection(FOV, 1.0, NEAR, FAR);
        assertEquals(1.0, depthAt(fin, NEAR), 1e-6);
        assertEquals(0.0, depthAt(fin, FAR), 1e-6);
        assertTrue(depthAt(fin, 10.0) > depthAt(fin, 20.0));
    }

    private static double depthAt(float[] m, double distance) {
        double z = -distance;
        return (m[10] * z + m[14]) / (m[11] * z + m[15]);
    }

    @Test
    void glStateUsesClipControlZeroToOneGreaterAndClearZero() {
        ReversedZDepth.RecordingBackend backend = new ReversedZDepth.RecordingBackend();
        ReversedZDepth.apply(backend);
        assertEquals(List.of("glClipControl(0x8ca1, 0x935f)", "glDepthFunc(0x204)", "glClearDepth(0.0)"),
                backend.calls());
        assertEquals(GpuTextureFormat.DEPTH32F, ReversedZDepth.depthFormat());
        assertEquals(0x8CAC, ReversedZDepth.depthFormat().glInternalFormat());
        assertTrue(ReversedZDepth.depthFormat().isDepth());
    }
}
