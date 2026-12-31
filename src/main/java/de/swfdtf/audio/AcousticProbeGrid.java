package de.swfdtf.audio;

import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.function.Function;

/**
 * Vorberechnete Raumakustik auf einem adaptiven Octree ({@code #2057}): Zellen werden geteilt, wo die
 * Gewichte nicht linear verlaufen. Die Abfrage interpoliert trilinear und alloziert nichts.
 */
public final class AcousticProbeGrid {

    private static final class Node {
        private final float[][] corners = new float[8][];
        private Node[] children;
    }

    private final Vector3f min;
    private final Vector3f size;
    private final int weights;
    private final Node root;
    private int probes;

    private AcousticProbeGrid(Vector3fc min, Vector3fc max, int weights,
                              Function<Vector3fc, float[]> sampler, int maxDepth, float tolerance) {
        this.min = new Vector3f(min);
        this.size = new Vector3f(max).sub(min);
        this.weights = weights;
        this.root = bake(this.min, this.size, sampler, 0, maxDepth, tolerance);
    }

    /**
     * Berechnet das Raster.
     *
     * @param min       kleinste Ecke der Szene
     * @param max       größte Ecke
     * @param weights   Anzahl Gewichte je Messpunkt (z. B. Okklusion, Portal, Hallzonen)
     * @param sampler   teure Messung an einem Punkt, etwa per Raycast
     * @param maxDepth  größte Teilungstiefe
     * @param tolerance erlaubte Abweichung von der Interpolation, bevor geteilt wird
     * @return Raster
     */
    public static AcousticProbeGrid bake(Vector3fc min, Vector3fc max, int weights,
                                         Function<Vector3fc, float[]> sampler, int maxDepth, float tolerance) {
        return new AcousticProbeGrid(min, max, weights, sampler, maxDepth, tolerance);
    }

    private Node bake(Vector3f origin, Vector3f extent, Function<Vector3fc, float[]> sampler, int depth,
                      int maxDepth, float tolerance) {
        Node node = new Node();
        for (int c = 0; c < 8; c++) {
            node.corners[c] = sampler.apply(new Vector3f(origin).add((c & 1) * extent.x,
                    (c >> 1 & 1) * extent.y, (c >> 2 & 1) * extent.z)).clone();
            probes++;
        }
        if (depth >= maxDepth) {
            return node;
        }
        float[] centre = sampler.apply(new Vector3f(extent).mul(0.5f).add(origin));
        boolean split = depth == 0;
        for (int w = 0; w < weights && !split; w++) {
            float mean = 0;
            for (float[] corner : node.corners) {
                mean += corner[w] / 8;
            }
            split = Math.abs(mean - centre[w]) > tolerance;
            for (int c = 0; c < 8 && !split; c++) {
                split = Math.abs(node.corners[c][w] - mean) > 0.5f;
            }
        }
        if (split) {
            node.children = new Node[8];
            Vector3f half = new Vector3f(extent).mul(0.5f);
            for (int c = 0; c < 8; c++) {
                Vector3f start = new Vector3f(origin).add((c & 1) * half.x, (c >> 1 & 1) * half.y,
                        (c >> 2 & 1) * half.z);
                node.children[c] = bake(start, half, sampler, depth + 1, maxDepth, tolerance);
            }
        }
        return node;
    }

    /**
     * Fragt die Gewichte ab; Punkte außerhalb werden auf den Rand gelegt.
     *
     * @param position Quellposition
     * @param out      Ziel mit mindestens so vielen Plätzen wie Gewichte
     */
    public void query(Vector3fc position, float[] out) {
        float x = Math.clamp((position.x() - min.x) / size.x, 0f, 1f);
        float y = Math.clamp((position.y() - min.y) / size.y, 0f, 1f);
        float z = Math.clamp((position.z() - min.z) / size.z, 0f, 1f);
        Node node = root;
        while (node.children != null) {
            int cx = x < 0.5f ? 0 : 1;
            int cy = y < 0.5f ? 0 : 1;
            int cz = z < 0.5f ? 0 : 1;
            node = node.children[cx | cy << 1 | cz << 2];
            x = x * 2 - cx;
            y = y * 2 - cy;
            z = z * 2 - cz;
        }
        for (int w = 0; w < weights; w++) {
            float sum = 0;
            for (int c = 0; c < 8; c++) {
                sum += node.corners[c][w] * ((c & 1) == 0 ? 1 - x : x) * ((c & 2) == 0 ? 1 - y : y)
                        * ((c & 4) == 0 ? 1 - z : z);
            }
            out[w] = sum;
        }
    }

    /**
     * Zahl der gespeicherten Messpunkte.
     *
     * @return Anzahl
     */
    public int probeCount() {
        return probes;
    }
}
