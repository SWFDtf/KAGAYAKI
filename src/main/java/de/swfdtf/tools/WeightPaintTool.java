package de.swfdtf.tools;

import java.util.Arrays;
import java.util.Objects;

/**
 * Pinselbasiertes Skin-Gewichte-Malwerkzeug mit Normalisierung, Glätten, Spiegeln und Einflusslimit
 * ({@code #4879}).
 *
 * <p>Nach jedem Pinselstrich ({@link #paintBrush}, {@link #smooth}, {@link #mirrorX}) werden die Gewichte jedes
 * betroffenen Vertex auf höchstens {@code maxInfluences} (z. B. {@code 4} oder {@code 8}) Einflüsse begrenzt und
 * exakt auf Summe {@code 1.0} normalisiert.</p>
 */
public final class WeightPaintTool {

    private final int vertexCount;
    private final int boneCount;
    private final int maxInfluences;
    private final float[] positions;
    private final float[] weights;

    /**
     * Erzeugt ein Werkzeug für ein Mesh mit initialen Vertex-Gewichten.
     *
     * @param vertexCount Anzahl der Vertices (&ge; 1)
     * @param boneCount Anzahl der Bones (&ge; 1)
     * @param maxInfluences maximale aktive Bone-Einflüsse je Vertex (z. B. {@code 4} oder {@code 8})
     * @param positions Vertex-Positionen ({@code vertexCount * 3})
     * @param initialWeights initiale dichte Gewichtsmatrix ({@code vertexCount * boneCount})
     * @throws IllegalArgumentException bei inkonsistenten Größen
     */
    public WeightPaintTool(int vertexCount, int boneCount, int maxInfluences,
                           float[] positions, float[] initialWeights) {
        Objects.requireNonNull(positions, "positions");
        Objects.requireNonNull(initialWeights, "initialWeights");
        if (vertexCount < 1 || boneCount < 1 || maxInfluences < 1
                || positions.length != vertexCount * 3
                || initialWeights.length != vertexCount * boneCount) {
            throw new IllegalArgumentException("Inkonsistente Daten für WeightPaintTool");
        }
        this.vertexCount = vertexCount;
        this.boneCount = boneCount;
        this.maxInfluences = Math.min(maxInfluences, boneCount);
        this.positions = positions.clone();
        this.weights = initialWeights.clone();
        for (int v = 0; v < vertexCount; v++) {
            normalizeVertex(v);
        }
    }

    /**
     * Malt Gewicht auf einen Ziel-Bone innerhalb eines Kugelpinsels und normalisiert jeden betroffenen Vertex.
     *
     * @param centerX Pinselzentrum X
     * @param centerY Pinselzentrum Y
     * @param centerZ Pinselzentrum Z
     * @param radius Pinselradius (&gt; 0)
     * @param boneIndex Ziel-Bone
     * @param strength Pinselstärke (positiv = hinzufügen, negativ = abziehen)
     */
    public void paintBrush(float centerX, float centerY, float centerZ, float radius, int boneIndex, float strength) {
        if (!(radius > 0f) || boneIndex < 0 || boneIndex >= boneCount) {
            throw new IllegalArgumentException("Ungültige Pinselparameter");
        }
        float rSq = radius * radius;
        for (int v = 0; v < vertexCount; v++) {
            float dx = positions[v * 3] - centerX;
            float dy = positions[v * 3 + 1] - centerY;
            float dz = positions[v * 3 + 2] - centerZ;
            float dSq = dx * dx + dy * dy + dz * dz;
            if (dSq > rSq) {
                continue;
            }
            float falloff = 1f - (float) Math.sqrt(dSq) / radius;
            int idx = v * boneCount + boneIndex;
            weights[idx] = Math.max(0f, weights[idx] + strength * falloff);
            normalizeVertex(v);
        }
    }

    /**
     * Glättet die Gewichte eines Vertex mit dem Durchschnitt der angegebenen Nachbar-Vertices.
     *
     * @param vertexIndex Ziel-Vertex
     * @param neighbors Indizes der Nachbar-Vertices
     * @param blend Glättungsstärke in {@code [0, 1]}
     */
    public void smooth(int vertexIndex, int[] neighbors, float blend) {
        Objects.requireNonNull(neighbors, "neighbors");
        if (neighbors.length == 0) {
            return;
        }
        float alpha = Math.max(0f, Math.min(1f, blend));
        float[] avg = new float[boneCount];
        for (int nb : neighbors) {
            int off = nb * boneCount;
            for (int b = 0; b < boneCount; b++) {
                avg[b] += weights[off + b];
            }
        }
        float inv = 1f / neighbors.length;
        int dst = vertexIndex * boneCount;
        for (int b = 0; b < boneCount; b++) {
            weights[dst + b] = weights[dst + b] * (1f - alpha) + avg[b] * inv * alpha;
        }
        normalizeVertex(vertexIndex);
    }

    /**
     * Spiegelt die Gewichte der linken Seite ({@code x < 0}) auf den nächstgelegenen rechten Vertex ({@code x > 0})
     * unter Verwendung der angegebenen Bone-Spiegelzuordnung.
     *
     * @param boneMirrorTable Ziel-Bone-Index für jeden Bone ({@code length == boneCount})
     * @param maxMatchDistance maximaler Abstand zum Spiegelpartner
     */
    public void mirrorX(int[] boneMirrorTable, float maxMatchDistance) {
        Objects.requireNonNull(boneMirrorTable, "boneMirrorTable");
        if (boneMirrorTable.length != boneCount) {
            throw new IllegalArgumentException("boneMirrorTable hat falsche Länge");
        }
        float maxSq = maxMatchDistance * maxMatchDistance;
        for (int v = 0; v < vertexCount; v++) {
            float vx = positions[v * 3];
            if (vx >= 0f) {
                continue;
            }
            float mx = -vx;
            float my = positions[v * 3 + 1];
            float mz = positions[v * 3 + 2];
            int best = -1;
            float bestDistSq = maxSq;
            for (int u = 0; u < vertexCount; u++) {
                if (positions[u * 3] <= 0f) {
                    continue;
                }
                float dx = positions[u * 3] - mx;
                float dy = positions[u * 3 + 1] - my;
                float dz = positions[u * 3 + 2] - mz;
                float dSq = dx * dx + dy * dy + dz * dz;
                if (dSq <= bestDistSq) {
                    bestDistSq = dSq;
                    best = u;
                }
            }
            if (best >= 0) {
                int dst = best * boneCount;
                Arrays.fill(weights, dst, dst + boneCount, 0f);
                int src = v * boneCount;
                for (int b = 0; b < boneCount; b++) {
                    weights[dst + boneMirrorTable[b]] += weights[src + b];
                }
                normalizeVertex(best);
            }
        }
    }

    /**
     * Liefert die Gewichtssumme eines Vertex.
     *
     * @param vertexIndex Vertex-Index
     * @return Summe aller Bone-Gewichte dieses Vertex
     */
    public float weightSum(int vertexIndex) {
        int off = vertexIndex * boneCount;
        float sum = 0f;
        for (int b = 0; b < boneCount; b++) {
            sum += weights[off + b];
        }
        return sum;
    }

    /**
     * Liefert die Anzahl der aktiven Bone-Einflüsse (&gt; 0) eines Vertex.
     *
     * @param vertexIndex Vertex-Index
     * @return Anzahl aktiver Einflüsse
     */
    public int activeInfluenceCount(int vertexIndex) {
        int off = vertexIndex * boneCount;
        int active = 0;
        for (int b = 0; b < boneCount; b++) {
            if (weights[off + b] > 0f) {
                active++;
            }
        }
        return active;
    }

    /**
     * Liefert ein einzelnes Gewicht.
     *
     * @param vertexIndex Vertex-Index
     * @param boneIndex Bone-Index
     * @return Gewicht in {@code [0, 1]}
     */
    public float weight(int vertexIndex, int boneIndex) {
        return weights[vertexIndex * boneCount + boneIndex];
    }

    /**
     * Liefert die Vertex-Anzahl.
     *
     * @return Vertices
     */
    public int vertexCount() {
        return vertexCount;
    }

    private void normalizeVertex(int v) {
        int off = v * boneCount;
        // Auf maxInfluences stärkste Bones begrenzen
        int[] order = new int[boneCount];
        for (int b = 0; b < boneCount; b++) {
            order[b] = b;
            if (weights[off + b] < 0f) {
                weights[off + b] = 0f;
            }
        }
        for (int i = 0; i < maxInfluences; i++) {
            int best = i;
            for (int j = i + 1; j < boneCount; j++) {
                if (weights[off + order[j]] > weights[off + order[best]]) {
                    best = j;
                }
            }
            int tmp = order[i];
            order[i] = order[best];
            order[best] = tmp;
        }
        for (int i = maxInfluences; i < boneCount; i++) {
            weights[off + order[i]] = 0f;
        }
        float sum = 0f;
        for (int i = 0; i < maxInfluences; i++) {
            sum += weights[off + order[i]];
        }
        if (sum <= 1e-8f) {
            weights[off + order[0]] = 1f;
            return;
        }
        float inv = 1f / sum;
        for (int i = 0; i < maxInfluences; i++) {
            weights[off + order[i]] *= inv;
        }
    }
}
