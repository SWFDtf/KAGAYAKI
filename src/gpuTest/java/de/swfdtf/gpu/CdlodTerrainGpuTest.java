package de.swfdtf.gpu;

import de.swfdtf.graphics.CdlodTerrain;
import de.swfdtf.graphics.CdlodTerrainRenderer;
import de.swfdtf.graphics.TerrainHeightmap;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Shader-Unit-Test des CDLOD-Vertex-Shaders auf echter GPU ({@code #3825}): Transform-Feedback-Capture der
 * gemorphten Vertices (lückenlose LOD-Übergänge ohne T-Junctions) und gerasterte Draufsicht während einer
 * Kamerafahrt (kein Aufspringen, keine Risse).
 */
class CdlodTerrainGpuTest {

    private static final int GRID = 16;
    private static final int LODS = 6;
    /** Ausschnitt der Draufsicht (Welt-XZ) und Auflösung: 1 Pixel je Meter. */
    private static final int REGION_X = 64;
    private static final int REGION_Z = 64;
    private static final int REGION = 256;

    private static TerrainHeightmap rugged() {
        int n = GRID * (1 << (LODS - 1)) + 1;
        TerrainHeightmap hm = new TerrainHeightmap(n, n, 1.0);
        long s = 0x3825L;
        for (int z = 0; z < n; z++) {
            for (int x = 0; x < n; x++) {
                s = s * 6364136223846793005L + 1442695040888963407L;
                double noise = ((s >>> 40) / (double) (1L << 24) - 0.5) * 4.0;
                hm.setHeight(x, z, (float) (12.0 * Math.sin(x * 0.03) * Math.cos(z * 0.025) + noise));
            }
        }
        return hm;
    }

    @Test
    void gpuMorphedEdgesOfNeighbouringLodLevelsMatchWithoutGapsOrTJunctions() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            CdlodTerrain terrain = new CdlodTerrain(rugged(), GRID, LODS, 64.0, 0.66);
            CdlodTerrainRenderer renderer = new CdlodTerrainRenderer(terrain);
            int checkedPairs = 0;
            int mixedLodPairs = 0;
            int edgeVertices = 0;
            double maxCpuDeviationXz = 0.0;
            double maxCpuDeviationY = 0.0;
            double[] cpu = new double[3];
            for (int i = 0; i <= 40; i++) {
                double t = i / 40.0;
                double cx = 15.0 + t * 470.0;
                double cz = 30.0 + 420.0 * t * t;
                double cy = 25.0 + 10.0 * Math.sin(t * 7.0);
                List<CdlodTerrain.SelectedNode> sel = terrain.select(cx, cy, cz);
                float[][] gpu = renderer.captureVertices(sel, cx, cy, cz);
                gl.assertNoGlError();
                for (int n = 0; n < sel.size(); n++) {
                    CdlodTerrain.SelectedNode node = sel.get(n);
                    assertNotNull(gpu[n]);
                    int q = node.quads();
                    for (int gz = 0; gz <= q; gz += 3) {
                        for (int gx = 0; gx <= q; gx += 3) {
                            terrain.morphVertex(node, gx, gz, cx, cy, cz, cpu);
                            int o = (gz * (q + 1) + gx) * 3;
                            maxCpuDeviationXz = Math.max(maxCpuDeviationXz, Math.max(Math.abs(gpu[n][o] - cpu[0]),
                                    Math.abs(gpu[n][o + 2] - cpu[2])));
                            maxCpuDeviationY = Math.max(maxCpuDeviationY, Math.abs(gpu[n][o + 1] - cpu[1]));
                        }
                    }
                }
                for (int a = 0; a < sel.size(); a++) {
                    for (int b = 0; b < sel.size(); b++) {
                        double[] edge = sharedEdge(sel.get(a), sel.get(b));
                        if (edge == null) {
                            continue;
                        }
                        checkedPairs++;
                        assertTrue(Math.abs(sel.get(a).lod() - sel.get(b).lod()) <= 1);
                        if (sel.get(a).lod() != sel.get(b).lod()) {
                            mixedLodPairs++;
                        }
                        float[][] va = edgeVertices(sel.get(a), gpu[a], edge);
                        float[][] vb = edgeVertices(sel.get(b), gpu[b], edge);
                        edgeVertices += va.length;
                        for (float[] p : va) {
                            assertTrue(containsExactly(vb, p), "Lücke/T-Junction auf der GPU: Vertex " + p[0] + "/"
                                    + p[1] + "/" + p[2] + " von LOD " + sel.get(a).lod() + " fehlt bei LOD "
                                    + sel.get(b).lod());
                        }
                    }
                }
            }
            System.out.printf("CDLOD GPU (%s): %d Kantenpaare, davon %d LOD-Übergänge, %d Kantenvertices bitgleich; "
                    + "GPU vs. CPU-Referenz max |Δxz| %.2e, |Δy| %.2e%n", gl.renderer(), checkedPairs, mixedLodPairs,
                    edgeVertices, maxCpuDeviationXz, maxCpuDeviationY);
            assertTrue(mixedLodPairs > 100, "genügend LOD-Übergänge: " + mixedLodPairs);
            assertTrue(maxCpuDeviationXz < 1e-3, "Shader weicht von CPU-Referenz ab (xz): " + maxCpuDeviationXz);
            assertTrue(maxCpuDeviationY < 0.05, "Shader weicht von CPU-Referenz ab (y): " + maxCpuDeviationY);
            renderer.dispose();
            gl.assertNoGlError();
        }
    }

    @Test
    void rasterizedCameraFlightHasNoCracksAndNoVisiblePopping() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            TerrainHeightmap hm = rugged();
            double[] smooth = flight(gl, new CdlodTerrain(hm, GRID, LODS, 64.0, 0.66));
            double[] popping = flight(gl, new CdlodTerrain(hm, GRID, LODS, 64.0, 1.0));
            System.out.printf("CDLOD GPU Kamerafahrt (2000 × 0,1 m, %d² Pixel): max. Höhensprung mit Morphing %.4f m,"
                    + " ohne Morph-Bereich %.4f m; unbedeckte Pixel %d / %d%n", REGION, smooth[0], popping[0],
                    (long) smooth[1], (long) popping[1]);
            assertEquals(0.0, smooth[1], "Risse in der Draufsicht");
            assertTrue(smooth[0] < 0.25, "Aufspringen trotz Morphing: " + smooth[0]);
            assertTrue(popping[0] > 0.5, "Kontrollfall ohne Morph-Bereich muss springen: " + popping[0]);
            assertTrue(smooth[0] * 4.0 < popping[0]);
        }
    }

    /** Rendert die Draufsicht für jede Kameraposition; liefert {max. Höhensprung, unbedeckte Pixel}. */
    private static double[] flight(GlTestContext gl, CdlodTerrain terrain) {
        CdlodTerrainRenderer renderer = new CdlodTerrainRenderer(terrain);
        int texture = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_RGBA32F, REGION, REGION, 0, GL11.GL_RGBA, GL11.GL_FLOAT,
                (ByteBuffer) null);
        int fbo = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, texture, 0);
        assertEquals(GL30.GL_FRAMEBUFFER_COMPLETE, GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER));
        GL11.glViewport(0, 0, REGION, REGION);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_BLEND);
        // Orthografische Draufsicht: Welt-X/Z des Ausschnitts auf Clip-X/Y, Höhe auf Clip-Z (innerhalb [-1, 1]).
        float s = 2f / REGION;
        float[] topDown = {
            s, 0, 0, 0,
            0, 0, 0.001f, 0,
            0, s, 0, 0,
            -1f - REGION_X * s, -1f - REGION_Z * s, 0, 1,
        };
        float lo = renderer.heightMin();
        float span = renderer.heightMax() - lo;
        float[] last = new float[REGION * REGION];
        float[] now = new float[REGION * REGION];
        double maxJump = 0.0;
        long uncovered = 0;
        for (int step = 0; step <= 2000; step++) {
            double cx = 100.0 + step * 0.1;
            double cy = 30.0;
            double cz = 120.0 + step * 0.05;
            GL11.glClearColor(-1f, -1f, -1f, -1f);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            renderer.draw(terrain.select(cx, cy, cz), cx, cy, cz, topDown);
            GL11.glReadPixels(0, 0, REGION, REGION, GL11.GL_RED, GL11.GL_FLOAT, now);
            for (int i = 0; i < now.length; i++) {
                if (now[i] < 0f) {
                    uncovered++;
                    continue;
                }
                // Fragment-Shader: R = 0,20 + 0,65·t mit t = (h − min) / (max − min).
                float h = lo + (now[i] - 0.20f) / 0.65f * span;
                if (step > 0) {
                    maxJump = Math.max(maxJump, Math.abs(h - last[i]));
                }
                last[i] = h;
            }
        }
        gl.assertNoGlError();
        renderer.dispose();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
        GL30.glDeleteFramebuffers(fbo);
        GL11.glDeleteTextures(texture);
        return new double[] {maxJump, uncovered};
    }

    /** Gemeinsame Kante: {@code {axis, coordinate, from, to}} mit axis 0 = vertikale Kante (x konstant). */
    private static double[] sharedEdge(CdlodTerrain.SelectedNode a, CdlodTerrain.SelectedNode b) {
        if (a == b) {
            return null;
        }
        if (a.x() + a.size() == b.x()) {
            double from = Math.max(a.z(), b.z());
            double to = Math.min(a.z() + a.size(), b.z() + b.size());
            return to > from ? new double[] {0, b.x(), from, to} : null;
        }
        if (a.z() + a.size() == b.z()) {
            double from = Math.max(a.x(), b.x());
            double to = Math.min(a.x() + a.size(), b.x() + b.size());
            return to > from ? new double[] {1, b.z(), from, to} : null;
        }
        return null;
    }

    private static float[][] edgeVertices(CdlodTerrain.SelectedNode n, float[] gpu, double[] edge) {
        int q = n.quads();
        float[][] tmp = new float[q + 1][];
        int count = 0;
        for (int k = 0; k <= q; k++) {
            int gx;
            int gz;
            double along;
            if (edge[0] == 0) {
                gx = edge[1] == n.x() ? 0 : q;
                gz = k;
                along = n.z() + k * n.spacing();
            } else {
                gz = edge[1] == n.z() ? 0 : q;
                gx = k;
                along = n.x() + k * n.spacing();
            }
            if (along >= edge[2] && along <= edge[3]) {
                int o = (gz * (q + 1) + gx) * 3;
                tmp[count++] = new float[] {gpu[o], gpu[o + 1], gpu[o + 2]};
            }
        }
        float[][] out = new float[count][];
        System.arraycopy(tmp, 0, out, 0, count);
        return out;
    }

    private static boolean containsExactly(float[][] points, float[] p) {
        for (float[] o : points) {
            if (o[0] == p[0] && o[1] == p[1] && o[2] == p[2]) {
                return true;
            }
        }
        return false;
    }
}
