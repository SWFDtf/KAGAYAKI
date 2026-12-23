package de.swfdtf.graphics;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Verschmilzt statische Meshes gleichen Materials beim Szenen-Load zu einem Vertex-/Index-Puffer und behält je
 * Quell-Mesh einen Subchunk mit AABB für das Culling ({@code #1673}).
 */
public final class StaticBatchCompiler {

    /** Floats je Vertex: Position (3), Normale (3), UV (2). */
    public static final int VERTEX_FLOATS = 8;

    /**
     * Statisches Quell-Mesh.
     *
     * @param material  Materialschlüssel
     * @param vertices  Vertices im Objektraum ({@value #VERTEX_FLOATS} Floats je Vertex)
     * @param indices   Dreiecksindizes
     * @param transform Weltmatrix
     */
    public record Source(String material, float[] vertices, int[] indices, Matrix4f transform) {
    }

    /**
     * Cullbarer Abschnitt eines Batches.
     *
     * @param firstIndex erster Index
     * @param indexCount Indexzahl
     * @param min        AABB-Minimum (Welt)
     * @param max        AABB-Maximum (Welt)
     */
    public record Subchunk(int firstIndex, int indexCount, Vector3f min, Vector3f max) {
    }

    /**
     * Zusammengeführtes Mesh eines Materials.
     *
     * @param material  Materialschlüssel
     * @param vertices  Welt-Vertices
     * @param indices   Indizes
     * @param subchunks Abschnitte in Index-Reihenfolge
     */
    public record Batch(String material, float[] vertices, int[] indices, List<Subchunk> subchunks) {

        /**
         * Wählt die sichtbaren Abschnitte als Bereiche für {@code glMultiDrawElements}.
         *
         * @param visible Sichtbarkeitstest
         * @return sichtbare Abschnitte
         */
        public List<Subchunk> visible(Predicate<Subchunk> visible) {
            return subchunks.stream().filter(visible).toList();
        }
    }

    private StaticBatchCompiler() {
    }

    /**
     * Führt die Meshes je Material zusammen; gespiegelte Transformationen behalten die Windungsrichtung.
     *
     * @param sources Quell-Meshes
     * @return ein Batch je Material in Reihenfolge des ersten Auftretens
     */
    public static List<Batch> compile(List<Source> sources) {
        Map<String, List<Source>> byMaterial = new LinkedHashMap<>();
        for (Source s : sources) {
            byMaterial.computeIfAbsent(s.material(), k -> new ArrayList<>()).add(s);
        }
        List<Batch> batches = new ArrayList<>();
        byMaterial.forEach((material, list) -> batches.add(merge(material, list)));
        return batches;
    }

    private static Batch merge(String material, List<Source> list) {
        float[] vertices = new float[list.stream().mapToInt(s -> s.vertices().length).sum()];
        int[] indices = new int[list.stream().mapToInt(s -> s.indices().length).sum()];
        List<Subchunk> chunks = new ArrayList<>();
        int vertexFloat = 0;
        int index = 0;
        for (Source s : list) {
            Matrix3f normalMatrix = s.transform().normal(new Matrix3f());
            boolean mirrored = s.transform().determinant3x3() < 0;
            Vector3f min = new Vector3f(Float.POSITIVE_INFINITY);
            Vector3f max = new Vector3f(Float.NEGATIVE_INFINITY);
            int base = vertexFloat / VERTEX_FLOATS;
            float[] v = s.vertices();
            for (int i = 0; i < v.length; i += VERTEX_FLOATS) {
                Vector3f p = s.transform().transformPosition(new Vector3f(v[i], v[i + 1], v[i + 2]));
                Vector3f n = normalMatrix.transform(new Vector3f(v[i + 3], v[i + 4], v[i + 5])).normalize();
                min.min(p);
                max.max(p);
                float[] out = {p.x, p.y, p.z, n.x, n.y, n.z, v[i + 6], v[i + 7]};
                System.arraycopy(out, 0, vertices, vertexFloat, VERTEX_FLOATS);
                vertexFloat += VERTEX_FLOATS;
            }
            int first = index;
            int[] src = s.indices();
            for (int i = 0; i < src.length; i += 3) {
                indices[index++] = base + src[i];
                indices[index++] = base + src[mirrored ? i + 2 : i + 1];
                indices[index++] = base + src[mirrored ? i + 1 : i + 2];
            }
            chunks.add(new Subchunk(first, src.length, min, max));
        }
        return new Batch(material, vertices, indices, List.copyOf(chunks));
    }
}
