package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1519}. */
class LitSmokeFluid2DTest {

    private static final int N = 64;
    private static final float CX = 32f;
    private static final float CY = 32f;

    private static float[] disc(float radius, float value) {
        float[] d = new float[N * N];
        for (int y = 0; y < N; y++) {
            for (int x = 0; x < N; x++) {
                float dx = x + 0.5f - CX;
                float dy = y + 0.5f - CY;
                d[y * N + x] = Math.sqrt(dx * dx + dy * dy) <= radius ? value : 0f;
            }
        }
        return d;
    }

    @Test
    void litSideIsBrighterThanShadowedSideAndCoreIsDark() {
        float[] density = disc(14f, 1f);
        float[] rgb = new float[N * N * 3];
        LitSmokeFluid2D lit = new LitSmokeFluid2D(0.3f, 64, 0.5f);
        lit.shade(density, N, N, 0f, CY, rgb);
        float litEdge = rgb[(int) (CY * N + (CX - 13)) * 3];
        float shadowEdge = rgb[(int) (CY * N + (CX + 13)) * 3];
        float core = rgb[(int) (CY * N + CX) * 3];
        assertTrue(litEdge > shadowEdge + 0.2f, "lichtzugewandte Kante ist heller: " + litEdge + " / " + shadowEdge);
        assertTrue(core < litEdge, "Kern bleibt im Eigenschatten dunkler als die Kante: " + core + " / " + litEdge);
    }

    @Test
    void emptySpaceStaysFullyLit() {
        float[] density = new float[N * N];
        float[] rgb = new float[N * N * 3];
        new LitSmokeFluid2D(0.3f, 16, 0.5f).shade(density, N, N, 0f, 0f, rgb);
        assertTrue(rgb[(N * N - 1) * 3] > 0.999f, "ohne Rauch keine Abschattung");
    }
}
