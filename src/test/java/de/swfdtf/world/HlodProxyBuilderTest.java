package de.swfdtf.world;

import de.swfdtf.world.HlodProxyBuilder.Instance;
import de.swfdtf.world.HlodProxyBuilder.Proxy;
import de.swfdtf.world.HlodProxyBuilder.SourceMesh;
import de.swfdtf.world.HlodProxyBuilder.Texture;
import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * HLOD-Proxy-Mesh-Generator ({@code #3840}): 120 Einzel-Drawcalls werden für Entfernungen über 300 m auf genau einen
 * Drawcall mit höchstens 5 % der Dreiecke reduziert.
 */
class HlodProxyBuilderTest {

    /** Würfel der Kantenlänge 1 (um den Ursprung), jede Seite in {@code n × n} Quads geteilt. */
    private static SourceMesh subdividedBox(int n) {
        List<Float> pos = new ArrayList<>();
        List<Float> uv = new ArrayList<>();
        List<Integer> idx = new ArrayList<>();
        for (int face = 0; face < 6; face++) {
            int base = pos.size() / 3;
            for (int j = 0; j <= n; j++) {
                for (int i = 0; i <= n; i++) {
                    float a = (float) i / n - 0.5f;
                    float b = (float) j / n - 0.5f;
                    float[] p = switch (face) {
                        case 0 -> new float[] {0.5f, a, b};
                        case 1 -> new float[] {-0.5f, a, b};
                        case 2 -> new float[] {a, 0.5f, b};
                        case 3 -> new float[] {a, -0.5f, b};
                        case 4 -> new float[] {a, b, 0.5f};
                        default -> new float[] {a, b, -0.5f};
                    };
                    pos.add(p[0]);
                    pos.add(p[1]);
                    pos.add(p[2]);
                    uv.add((float) i / n);
                    uv.add((float) j / n);
                }
            }
            for (int j = 0; j < n; j++) {
                for (int i = 0; i < n; i++) {
                    int v00 = base + j * (n + 1) + i;
                    int v10 = v00 + 1;
                    int v01 = v00 + n + 1;
                    int v11 = v01 + 1;
                    idx.add(v00);
                    idx.add(v10);
                    idx.add(v11);
                    idx.add(v00);
                    idx.add(v11);
                    idx.add(v01);
                }
            }
        }
        float[] p = new float[pos.size()];
        for (int i = 0; i < p.length; i++) {
            p[i] = pos.get(i);
        }
        float[] u = new float[uv.size()];
        for (int i = 0; i < u.length; i++) {
            u[i] = uv.get(i);
        }
        return new SourceMesh(p, u, idx.stream().mapToInt(Integer::intValue).toArray());
    }

    private static List<Instance> cell(int count, SourceMesh box) {
        List<Instance> list = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            int[] px = new int[8 * 8];
            java.util.Arrays.fill(px, 0xFF000000 | (i * 2100 + 1000));
            Matrix4f m = new Matrix4f().translation((i % 12) * 20.0f, 0.0f, (i / 12) * 20.0f)
                    .scale(8.0f, 12.0f, 8.0f);
            list.add(new Instance(box, m, new Texture(8, 8, px)));
        }
        return list;
    }

    @Test
    void cellWith120DrawcallsBecomesOneDrawcallWithAtMostFivePercentOfTheTriangles() {
        SourceMesh box = subdividedBox(10);
        List<Instance> instances = cell(120, box);
        long t0 = System.nanoTime();
        Proxy proxy = HlodProxyBuilder.build(instances, 0.05);
        double ms = (System.nanoTime() - t0) / 1e6;

        int original = 120 * box.triangleCount();
        assertEquals(120, proxy.sourceDrawCalls());
        assertEquals(original, proxy.sourceTriangles());
        assertEquals(120, HlodProxyBuilder.drawCalls(120, 300.0, HlodProxyBuilder.DEFAULT_SWITCH_DISTANCE));
        assertEquals(120, HlodProxyBuilder.drawCalls(120, 299.0, HlodProxyBuilder.DEFAULT_SWITCH_DISTANCE));
        assertEquals(1, HlodProxyBuilder.drawCalls(120, 300.5, HlodProxyBuilder.DEFAULT_SWITCH_DISTANCE));
        assertEquals(1, HlodProxyBuilder.drawCalls(120, 1000.0, HlodProxyBuilder.DEFAULT_SWITCH_DISTANCE));
        assertEquals(1, proxy.drawCalls());
        assertTrue(proxy.triangleCount() <= original * 0.05,
                "Dreiecke " + proxy.triangleCount() + " von " + original);
        assertTrue(proxy.triangleCount() > 0);
        System.out.printf("[#3840] %d -> %d Dreiecke (%.2f %%), Bake-Zeit %.0f ms, Atlas %dx%d%n", original,
                proxy.triangleCount(), proxy.triangleRatio() * 100.0, ms, proxy.atlas().width(),
                proxy.atlas().height());
    }

    @Test
    void proxyIsValidKeepsTheExtentsAndMergesAllTexturesIntoOneAtlas() {
        SourceMesh box = subdividedBox(10);
        List<Instance> instances = cell(120, box);
        Proxy proxy = HlodProxyBuilder.build(instances, 0.05);
        int vertices = proxy.positions().length / 3;
        for (int i : proxy.indices()) {
            assertTrue(i >= 0 && i < vertices);
        }
        for (int t = 0; t < proxy.indices().length; t += 3) {
            assertTrue(proxy.indices()[t] != proxy.indices()[t + 1] && proxy.indices()[t + 1] != proxy.indices()[t + 2]
                    && proxy.indices()[t] != proxy.indices()[t + 2]);
        }
        for (float uv : proxy.uvs()) {
            assertTrue(uv >= -1e-4f && uv <= 1.0001f);
        }
        double minX = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double maxY = -Double.MAX_VALUE;
        for (int v = 0; v < vertices; v++) {
            minX = Math.min(minX, proxy.positions()[v * 3]);
            maxX = Math.max(maxX, proxy.positions()[v * 3]);
            maxY = Math.max(maxY, proxy.positions()[v * 3 + 1]);
        }
        assertEquals(-4.0, minX, 0.5);
        assertEquals(11 * 20.0 + 4.0, maxX, 0.5);
        assertEquals(6.0, maxY, 0.5);
        // alle 120 Instanztexturen liegen im Atlas
        Set<Integer> colors = new HashSet<>();
        for (int px : proxy.atlas().argb()) {
            if (px != 0) {
                colors.add(px);
            }
        }
        assertEquals(120, colors.size());
        int side = proxy.atlas().width();
        assertTrue(side == proxy.atlas().height() && (side & (side - 1)) == 0);
    }
}
