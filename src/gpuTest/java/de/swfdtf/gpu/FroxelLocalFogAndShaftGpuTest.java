package de.swfdtf.gpu;

import de.swfdtf.graphics.FroxelVolumetricFog;
import de.swfdtf.graphics.LocalFogVolume;
import de.swfdtf.math.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #1674}, {@code #1675}: lokale OBB-Dichte und Schattentunnel im Froxel-Volumen. */
class FroxelLocalFogAndShaftGpuTest {

    private static final FroxelVolumetricFog.Camera CAMERA = FroxelVolumetricFog.Camera.lookAt(Vec3.ZERO,
            new Vec3(0, 0, -1), 60, 16.0 / 9.0, 0.5, 20);
    private static final double[] NO_JITTER = {0, 0, 0};

    private static Vec3 froxel(int i) {
        int x = i % FroxelVolumetricFog.GRID_X;
        int y = i / FroxelVolumetricFog.GRID_X % FroxelVolumetricFog.GRID_Y;
        int z = i / (FroxelVolumetricFog.GRID_X * FroxelVolumetricFog.GRID_Y);
        return FroxelVolumetricFog.froxelWorld(CAMERA, x + 0.5, y + 0.5, z + 0.5);
    }

    @Test
    void localDensityIsExactlyZeroOutsideTheOrientedBox() {
        LocalFogVolume swamp = new LocalFogVolume(new Vec3(0, -1, -6), new Vec3(3, 1, 2), 0.6, 0.5, 0.4);
        assertEquals(0.0, swamp.densityAt(new Vec3(0, 0.001, -6)), 0.0);
        assertEquals(0.4, swamp.densityAt(swamp.center()), 1e-12);
        try (GlTestContext gl = GlTestContext.create(16, 16);
                FroxelVolumetricFog.GlPass pass = new FroxelVolumetricFog.GlPass()) {
            pass.setLocalVolumes(List.of(swamp));
            pass.inject(CAMERA, new FroxelVolumetricFog.Medium(0.0, 0.9, 0.2),
                    new FroxelVolumetricFog.Lights(null, List.of(), List.of()), NO_JITTER, false, 0);
            float[] volume = pass.readInject();
            int inside = 0;
            for (int i = 0; i < volume.length / 4; i++) {
                double expected = swamp.densityAt(froxel(i));
                if (expected == 0.0) {
                    if (swamp.densityAt(froxel(i).add(new Vec3(0, -0.01, 0))) == 0.0) {
                        assertEquals(0.0f, volume[i * 4 + 3], 0.0f);
                    }
                } else {
                    assertEquals(expected, volume[i * 4 + 3], 2e-3);
                    inside++;
                }
            }
            assertTrue(inside > 1000, "Froxel im Volumen: " + inside);
            gl.assertNoGlError();
        }
    }

    @Test
    void figureCutsATunnelIntoTheBeamThatFollowsIt() {
        Vec3 lamp = new Vec3(-6, 0, -6);
        var spot = new FroxelVolumetricFog.SpotLight(lamp, Vec3.UNIT_X, new Vec3(30, 30, 30), 20,
                Math.cos(0.3), Math.cos(0.35));
        var lights = new FroxelVolumetricFog.Lights(null, List.of(), List.of(spot));
        var medium = new FroxelVolumetricFog.Medium(0.1, 0.9, 0.0);
        Matrix4f view = new Matrix4f().perspective(0.8f, 1f, 0.5f, 20f)
                .lookAt(-6, 0, -6, 0, 0, -6, 0, 1, 0);
        try (GlTestContext gl = GlTestContext.create(16, 16);
                FroxelVolumetricFog.GlPass pass = new FroxelVolumetricFog.GlPass()) {
            pass.inject(CAMERA, medium, lights, NO_JITTER, false, 0);
            float[] open = pass.readInject();
            for (double offset : new double[] {-0.6, 0.6}) {
                Vector4f figure = view.transform(new Vector4f(0, 0, (float) (-6 + offset), 1));
                float u = figure.x / figure.w * 0.5f + 0.5f;
                float[] depth = new float[256 * 256];
                Arrays.fill(depth, 1f);
                for (int y = 0; y < 256; y++) {
                    for (int x = 0; x < 256; x++) {
                        if (Math.abs((x + 0.5) / 256 - u) < 0.06) {
                            depth[y * 256 + x] = figure.z / figure.w * 0.5f + 0.5f;
                        }
                    }
                }
                int map = GlPassSupport.texture(GL30.GL_DEPTH_COMPONENT32F, 256, 256, GL11.GL_DEPTH_COMPONENT,
                        depth);
                pass.setSpotShadow(0, map, view.get(new float[16]));
                pass.inject(CAMERA, medium, lights, NO_JITTER, false, 0);
                float[] cut = pass.readInject();
                int dark = 0;
                int untouched = 0;
                for (int i = 0; i < cut.length / 4; i++) {
                    Vec3 p = froxel(i);
                    if (open[i * 4] < 1e-4f) {
                        continue;
                    }
                    Vector4f s = view.transform(new Vector4f((float) p.x(), (float) p.y(), (float) p.z(), 1));
                    double pu = s.x / s.w * 0.5 + 0.5;
                    if (p.x() > 0.3 && Math.abs(pu - u) < 0.05) {
                        assertEquals(0f, cut[i * 4], 1e-6f, "hinter der Figur dunkel");
                        dark++;
                    } else if (p.x() < -0.3 || Math.abs(pu - u) > 0.075) {
                        assertEquals(open[i * 4], cut[i * 4], 1e-6f, "sonst unverändert");
                        untouched++;
                    }
                }
                assertTrue(dark > 100 && untouched > 1000, dark + " / " + untouched);
                GL11.glDeleteTextures(map);
            }
            gl.assertNoGlError();
        }
    }
}
