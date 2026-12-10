package de.swfdtf.gpu;

import de.swfdtf.graphics.CdlodTerrain;
import de.swfdtf.graphics.CdlodTerrainRenderer;
import de.swfdtf.graphics.TerrainHeightmap;
import de.swfdtf.graphics.TerrainHoleMask;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GPU-Test der Terrain-Lochmaske ({@code #3839}) in der Draufsicht (4 Pixel je Zelle, Pixelmitten liegen nie auf
 * Zellkanten): In Hole-Zellen ist der Höhlenboden (rot) sichtbar, in allen anderen Zellen ausnahmslos Terrain, also
 * keine Risse an Nachbar-Quads — bei mehreren Kamerapositionen und damit unterschiedlichen LOD-Auswahlen und Morph-
 * Faktoren. Ein Tiefenpass aus Lichtsicht zeigt, dass Hole-Zellen kein Terrain als Schattenwerfer enthalten.
 */
class TerrainHoleMaskGpuTest {

    private static final int GRID = 16;
    private static final int LODS = 3;
    private static final int CELLS = GRID * (1 << (LODS - 1));
    private static final int PX_PER_CELL = 4;
    private static final int VIEW = CELLS * PX_PER_CELL;
    private static final float FLOOR_Y = -10f;

    private static TerrainHeightmap hills() {
        TerrainHeightmap hm = new TerrainHeightmap(CELLS + 1, CELLS + 1, 1.0);
        for (int z = 0; z <= CELLS; z++) {
            for (int x = 0; x <= CELLS; x++) {
                hm.setHeight(x, z, (float) (12.0 + 3.0 * Math.sin(x * 0.21) * Math.cos(z * 0.17)));
            }
        }
        return hm;
    }

    private static TerrainHoleMask holes() {
        TerrainHoleMask mask = new TerrainHoleMask(CELLS, CELLS);
        mask.setHole(10, 10, true);
        mask.fillRect(30, 30, 4, 4, true);
        mask.fillRect(40, 20, 20, 1, true);
        mask.fillRect(5, 45, 8, 6, true);
        mask.setHole(0, 0, true);
        mask.setHole(CELLS - 1, CELLS - 1, true);
        mask.setHole(CELLS - 1, 0, true);
        mask.fillRect(31, 0, 2, 3, true);
        return mask;
    }

    private static float[] topDown() {
        float s = 2f / VIEW;
        float px = 2f / CELLS;
        // Spalten: X → Clip-X, Y → Clip-Z (größere Höhe = näher), Z → Clip-Y.
        return new float[] {
            px, 0, 0, 0,
            0, 0, -0.02f, 0,
            0, px, 0, 0,
            -1f, -1f, 0, 1,
        };
    }

    private static int floorProgram() {
        return GlPassSupport.program("""
                #version 330 core
                layout(location = 0) in vec2 aPos;
                uniform mat4 uViewProjection;
                void main() {
                    gl_Position = uViewProjection * vec4(aPos.x, %s, aPos.y, 1.0);
                }
                """.formatted(Float.toString(FLOOR_Y)), """
                #version 330 core
                out vec4 fragColor;
                void main() {
                    fragColor = vec4(1.0, 0.0, 0.0, 1.0);
                }
                """);
    }

    private static int floorVao() {
        int vao = GL30.glGenVertexArrays();
        int vbo = GL15.glGenBuffers();
        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, new float[] {0, 0, CELLS, 0, 0, CELLS, CELLS, CELLS},
                GL15.GL_STATIC_DRAW);
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(0, 2, GL11.GL_FLOAT, false, 8, 0L);
        return vao;
    }

    /** Lochpixel müssen rot, alle anderen Terrain-grün sein; liefert {Lochfehler, Risse, Lochpixel}. */
    private static long[] classify(float[] rgba, TerrainHoleMask mask) {
        long leaks = 0;
        long cracks = 0;
        long holePixels = 0;
        for (int py = 0; py < VIEW; py++) {
            for (int pxl = 0; pxl < VIEW; pxl++) {
                int cx = pxl / PX_PER_CELL;
                int cz = py / PX_PER_CELL;
                int o = (py * VIEW + pxl) * 4;
                boolean red = rgba[o] > 0.9f && rgba[o + 1] < 0.1f && rgba[o + 2] < 0.1f;
                boolean terrain = rgba[o + 1] > 0.3f;
                if (mask.isHole(cx, cz)) {
                    holePixels++;
                    if (!red) {
                        leaks++;
                    }
                } else if (!terrain) {
                    cracks++;
                }
            }
        }
        return new long[] {leaks, cracks, holePixels};
    }

    @Test
    void holeCellsRevealCaveFloorAndNeighbourQuadsStayCrackFreeAcrossLodSelections() {
        try (GlTestContext gl = GlTestContext.create(VIEW, VIEW)) {
            TerrainHeightmap hm = hills();
            CdlodTerrain terrain = new CdlodTerrain(hm, GRID, LODS, 36.0, 0.66);
            CdlodTerrainRenderer renderer = new CdlodTerrainRenderer(terrain);
            TerrainHoleMask mask = holes();
            renderer.setHoleMask(mask);
            int color = GlPassSupport.texture(GL11.GL_RGBA8, VIEW, VIEW, GL11.GL_RGBA, null);
            int fbo = GlPassSupport.framebuffer(color, VIEW, VIEW);
            int floor = floorProgram();
            int floorVao = floorVao();
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_CULL_FACE);
            float[] vp = topDown();
            double[][] cameras = {{32, 40, 32}, {2, 20, 2}, {62, 18, 60}, {10, 60, 50}, {32, 14, 5}};
            long totalHolePixels = 0;
            long totalLeaks = 0;
            long totalCracks = 0;
            int maxLodSeen = 0;
            for (double[] cam : cameras) {
                var selection = terrain.select(cam[0], cam[1], cam[2]);
                for (var node : selection) {
                    maxLodSeen = Math.max(maxLodSeen, node.lod());
                }
                GL11.glClearColor(0f, 0f, 1f, 1f);
                GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
                GL20.glUseProgram(floor);
                GL20.glUniformMatrix4fv(GL20.glGetUniformLocation(floor, "uViewProjection"), false, vp);
                GL30.glBindVertexArray(floorVao);
                GL11.glDrawArrays(GL11.GL_TRIANGLE_STRIP, 0, 4);
                renderer.draw(selection, cam[0], cam[1], cam[2], vp);
                long[] r = classify(GlPassSupport.read(VIEW, VIEW, GL11.GL_RGBA, 4), mask);
                totalLeaks += r[0];
                totalCracks += r[1];
                totalHolePixels += r[2];
            }
            // Maske ändern: das nächste draw lädt die Textur neu.
            mask.fillRect(20, 40, 3, 3, true);
            var selection = terrain.select(32, 40, 32);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            GL20.glUseProgram(floor);
            GL30.glBindVertexArray(floorVao);
            GL11.glDrawArrays(GL11.GL_TRIANGLE_STRIP, 0, 4);
            renderer.draw(selection, 32, 40, 32, vp);
            long[] updated = classify(GlPassSupport.read(VIEW, VIEW, GL11.GL_RGBA, 4), mask);
            gl.assertNoGlError();
            System.out.println("[#3839] " + cameras.length + " Kamerapositionen, max. LOD " + maxLodSeen
                    + ", Lochpixel " + totalHolePixels + ", Lecks " + totalLeaks + ", Risse " + totalCracks
                    + "; nach Masken-Update Lecks " + updated[0] + ", Risse " + updated[1]);
            assertTrue(maxLodSeen >= 1, "mehrere LOD-Stufen müssen vorkommen");
            assertEquals((long) cameras.length * holes().holeCount() * PX_PER_CELL * PX_PER_CELL, totalHolePixels);
            assertEquals(0L, totalLeaks, "Terrain sichtbar in Hole-Zellen");
            assertEquals(0L, totalCracks, "Risse an Nachbar-Quads");
            assertEquals(0L, updated[0] + updated[1]);
            assertEquals(mask.holeCount() * PX_PER_CELL * PX_PER_CELL, updated[2]);
            GL30.glDeleteFramebuffers(fbo);
            GL11.glDeleteTextures(color);
            GL20.glDeleteProgram(floor);
            GL30.glDeleteVertexArrays(floorVao);
            renderer.dispose();
        }
    }

    @Test
    void lightDepthPassHasNoTerrainOccluderInHoleCells() {
        try (GlTestContext gl = GlTestContext.create(VIEW, VIEW)) {
            TerrainHeightmap hm = hills();
            CdlodTerrain terrain = new CdlodTerrain(hm, GRID, LODS, 36.0, 0.66);
            CdlodTerrainRenderer renderer = new CdlodTerrainRenderer(terrain);
            TerrainHoleMask mask = holes();
            renderer.setHoleMask(mask);
            int color = GlPassSupport.texture(GL11.GL_RGBA8, VIEW, VIEW, GL11.GL_RGBA, null);
            int fbo = GlPassSupport.framebuffer(color, VIEW, VIEW);
            int depth = GL30.glGenRenderbuffers();
            GL30.glBindRenderbuffer(GL30.GL_RENDERBUFFER, depth);
            GL30.glRenderbufferStorage(GL30.GL_RENDERBUFFER, 0x81A6, VIEW, VIEW);
            GL30.glFramebufferRenderbuffer(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL30.GL_RENDERBUFFER, depth);
            assertEquals(GL30.GL_FRAMEBUFFER_COMPLETE, GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER));
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glClearDepth(1.0);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
            // Licht senkrecht von oben: gleiche Projektion, nur Terrain-Pass (Schattenwerfer).
            renderer.draw(terrain.select(32, 40, 32), 32, 40, 32, topDown());
            FloatBuffer depths = ByteBuffer.allocateDirect(VIEW * VIEW * 4).order(ByteOrder.nativeOrder())
                    .asFloatBuffer();
            GL11.glReadPixels(0, 0, VIEW, VIEW, GL11.GL_DEPTH_COMPONENT, GL11.GL_FLOAT, depths);
            long blockedInHole = 0;
            long openOutsideHole = 0;
            long holePixels = 0;
            for (int py = 0; py < VIEW; py++) {
                for (int pxl = 0; pxl < VIEW; pxl++) {
                    float d = depths.get(py * VIEW + pxl);
                    boolean open = d >= 0.9999f;
                    if (mask.isHole(pxl / PX_PER_CELL, py / PX_PER_CELL)) {
                        holePixels++;
                        if (!open) {
                            blockedInHole++;
                        }
                    } else if (open) {
                        openOutsideHole++;
                    }
                }
            }
            gl.assertNoGlError();
            System.out.println("[#3839] Lichtpass: Lochpixel " + holePixels + ", verdeckt im Loch " + blockedInHole
                    + ", Licht-Lücken außerhalb " + openOutsideHole);
            assertTrue(holePixels > 0);
            assertEquals(0L, blockedInHole, "Terrain wirft Schatten in Hole-Zellen");
            assertEquals(0L, openOutsideHole, "Licht-Risse außerhalb der Hole-Zellen");
            GL30.glDeleteRenderbuffers(depth);
            GL30.glDeleteFramebuffers(fbo);
            GL11.glDeleteTextures(color);
            renderer.dispose();
        }
    }
}
