package de.swfdtf.graphics;

import java.util.Arrays;
import java.util.Objects;

/**
 * Motion-Matching-Laufzeit mit KD-Baum für schnelle Pose-Suche ({@code #4852}).
 *
 * <p>Speichert normalisierte Feature-Vektoren (z. B. Trajektorie, Fußpositionen und Fußgeschwindigkeiten) in
 * Blattreihenfolge des KD-Baums, sodass die Suche cache-freundlich und allokationsfrei über primitive Arrays
 * läuft. Der KD-Baum teilt jeweils entlang der Achse mit der größten Spannweite am Median (iterative
 * Quickselect-Partitionierung). Die Abfrage traversiert zuerst den näheren Teilbaum und schneidet den ferneren
 * ab, sobald die quadratische Achsdistanz den bisherigen Bestwert erreicht.</p>
 *
 * <p>Nach dem Bau unveränderlich und thread-sicher lesbar; pro Aufrufer/Worker wird ein eigenes
 * {@link SearchScratch} verwendet.</p>
 */
public final class MotionMatcher {

    /** Maximale Anzahl Einträge je KD-Blatt. */
    static final int LEAF_SIZE = 16;
    private static final int MAX_STACK = 128;

    /**
     * Ergebnis einer Feature-Suche.
     *
     * @param entryIndex Index des Eintrags in den Eingangsdaten ({@code -1}, falls kein Eintrag passte)
     * @param clipId Clip-Kennung ({@code -1}, falls kein Eintrag passte)
     * @param frameIndex Frame-Index im Clip ({@code -1}, falls kein Eintrag passte)
     * @param distanceSq quadratische euklidische Distanz im normalisierten Feature-Raum
     */
    public record Match(int entryIndex, int clipId, int frameIndex, float distanceSq) {
    }

    /**
     * Wiederverwendbarer Arbeitspuffer für allokationsfreie Suchen. Nicht zwischen Threads teilen.
     */
    public static final class SearchScratch {
        private final int[] stackNode = new int[MAX_STACK];
        private final float[] stackDist = new float[MAX_STACK];
        private final float[] query;
        private int bestEntry = -1;
        private int bestClipId = -1;
        private int bestFrameIndex = -1;
        private float bestDistSq = Float.POSITIVE_INFINITY;
        private int visitedNodes;

        /**
         * Erzeugt einen Arbeitspuffer für die angegebene Feature-Dimension.
         *
         * @param featureDim Anzahl Feature-Komponenten (&ge; 1)
         * @throws IllegalArgumentException bei {@code featureDim < 1}
         */
        public SearchScratch(int featureDim) {
            if (featureDim < 1) {
                throw new IllegalArgumentException("featureDim muss >= 1 sein");
            }
            this.query = new float[featureDim];
        }

        /**
         * Liefert den zuletzt gefundenen Eintragsindex.
         *
         * @return Index oder {@code -1}
         */
        public int bestEntry() {
            return bestEntry;
        }

        /**
         * Liefert die Clip-ID des letzten Treffers.
         *
         * @return Clip-ID oder {@code -1}
         */
        public int bestClipId() {
            return bestClipId;
        }

        /**
         * Liefert den Frame-Index des letzten Treffers.
         *
         * @return Frame-Index oder {@code -1}
         */
        public int bestFrameIndex() {
            return bestFrameIndex;
        }

        /**
         * Liefert die quadratische Distanz des letzten Treffers.
         *
         * @return Distanz² oder {@link Float#POSITIVE_INFINITY}
         */
        public float bestDistanceSq() {
            return bestDistSq;
        }

        /**
         * Liefert die Anzahl der besuchten KD-Knoten bei der letzten Suche.
         *
         * @return Knotenzahl
         */
        public int visitedNodes() {
            return visitedNodes;
        }

        /**
         * Liefert das Ergebnis als unveränderlichen Record.
         *
         * @return Treffer
         */
        public Match toMatch() {
            return new Match(bestEntry, bestClipId, bestFrameIndex, bestDistSq);
        }
    }

    private final int dim;
    private final int entryCount;
    private final float[] means;
    private final float[] invStdDevs;
    private final float[] treeFeatures;
    private final int[] treeEntryIndex;
    private final int[] treeClipId;
    private final int[] treeFrameIndex;
    private final long[] treeTagMask;
    private final boolean[] treeExcluded;

    private final int[] nodeSplitDim;
    private final float[] nodeSplitVal;
    private final int[] nodeLeft;
    private final int[] nodeRight;
    private final int[] nodeStart;
    private final int[] nodeEnd;
    private final int nodeCount;
    private final int rootNode;

    /**
     * Erzeugt einen Matcher ohne Tags und Ausschlüsse.
     *
     * @param dim Feature-Dimension (&ge; 1)
     * @param entryCount Anzahl Einträge (&ge; 1)
     * @param normalizedFeatures normalisierte Feature-Matrix ({@code entryCount * dim})
     * @param means Mittelwerte je Feature-Dimension ({@code dim})
     * @param stdDevs Standardabweichungen je Feature-Dimension ({@code dim})
     * @param clipIds Clip-ID je Eintrag ({@code entryCount})
     * @param frameIndices Frame-Index je Eintrag ({@code entryCount})
     */
    public MotionMatcher(int dim, int entryCount, float[] normalizedFeatures, float[] means, float[] stdDevs,
                         int[] clipIds, int[] frameIndices) {
        this(dim, entryCount, normalizedFeatures, means, stdDevs, clipIds, frameIndices, null, null);
    }

    /**
     * Erzeugt einen Matcher mit optionalen Tag-Bitmasken und Ausschlussmarkierungen.
     *
     * @param dim Feature-Dimension (&ge; 1)
     * @param entryCount Anzahl Einträge (&ge; 1)
     * @param normalizedFeatures normalisierte Feature-Matrix ({@code entryCount * dim})
     * @param means Mittelwerte je Feature-Dimension ({@code dim})
     * @param stdDevs Standardabweichungen je Feature-Dimension ({@code dim})
     * @param clipIds Clip-ID je Eintrag ({@code entryCount})
     * @param frameIndices Frame-Index je Eintrag ({@code entryCount})
     * @param tagMasks optionale 64-Bit-Tagmaske je Eintrag oder {@code null}
     * @param excluded optionale Ausschlussmarkierung je Eintrag oder {@code null}
     * @throws IllegalArgumentException bei inkonsistenten Array-Längen
     */
    public MotionMatcher(int dim, int entryCount, float[] normalizedFeatures, float[] means, float[] stdDevs,
                         int[] clipIds, int[] frameIndices, long[] tagMasks, boolean[] excluded) {
        if (dim < 1 || entryCount < 1) {
            throw new IllegalArgumentException("dim und entryCount müssen >= 1 sein");
        }
        Objects.requireNonNull(normalizedFeatures, "normalizedFeatures");
        Objects.requireNonNull(means, "means");
        Objects.requireNonNull(stdDevs, "stdDevs");
        Objects.requireNonNull(clipIds, "clipIds");
        Objects.requireNonNull(frameIndices, "frameIndices");
        if (normalizedFeatures.length != Math.multiplyExact(entryCount, dim)
                || means.length != dim
                || stdDevs.length != dim
                || clipIds.length != entryCount
                || frameIndices.length != entryCount
                || (tagMasks != null && tagMasks.length != entryCount)
                || (excluded != null && excluded.length != entryCount)) {
            throw new IllegalArgumentException("Inkonsistente Array-Längen für MotionMatcher");
        }
        this.dim = dim;
        this.entryCount = entryCount;
        this.means = means.clone();
        this.invStdDevs = new float[dim];
        for (int d = 0; d < dim; d++) {
            float s = stdDevs[d];
            this.invStdDevs[d] = s > 1e-8f ? 1f / s : 0f;
        }

        int[] order = new int[entryCount];
        for (int i = 0; i < entryCount; i++) {
            order[i] = i;
        }

        int maxNodes = Math.max(1, (entryCount / LEAF_SIZE + 1) * 4);
        int[] splitDim = new int[maxNodes];
        float[] splitVal = new float[maxNodes];
        int[] left = new int[maxNodes];
        int[] right = new int[maxNodes];
        int[] start = new int[maxNodes];
        int[] end = new int[maxNodes];
        Arrays.fill(splitDim, -1);

        int[] cursor = {0};
        Builder builder = new Builder(dim, normalizedFeatures, order, splitDim, splitVal, left, right, start, end,
                cursor);
        this.rootNode = builder.build(0, entryCount);
        this.nodeCount = cursor[0];
        this.nodeSplitDim = Arrays.copyOf(builder.splitDim, nodeCount);
        this.nodeSplitVal = Arrays.copyOf(builder.splitVal, nodeCount);
        this.nodeLeft = Arrays.copyOf(builder.left, nodeCount);
        this.nodeRight = Arrays.copyOf(builder.right, nodeCount);
        this.nodeStart = Arrays.copyOf(builder.start, nodeCount);
        this.nodeEnd = Arrays.copyOf(builder.end, nodeCount);

        this.treeFeatures = new float[entryCount * dim];
        this.treeEntryIndex = new int[entryCount];
        this.treeClipId = new int[entryCount];
        this.treeFrameIndex = new int[entryCount];
        this.treeTagMask = tagMasks != null ? new long[entryCount] : null;
        this.treeExcluded = excluded != null ? new boolean[entryCount] : null;
        for (int pos = 0; pos < entryCount; pos++) {
            int src = order[pos];
            System.arraycopy(normalizedFeatures, src * dim, treeFeatures, pos * dim, dim);
            treeEntryIndex[pos] = src;
            treeClipId[pos] = clipIds[src];
            treeFrameIndex[pos] = frameIndices[src];
            if (treeTagMask != null) {
                treeTagMask[pos] = tagMasks[src];
            }
            if (treeExcluded != null) {
                treeExcluded[pos] = excluded[src];
            }
        }
    }

    /**
     * Liefert die Feature-Dimension.
     *
     * @return Dimension
     */
    public int featureDim() {
        return dim;
    }

    /**
     * Liefert die Anzahl der indizierten Einträge.
     *
     * @return Einträge
     */
    public int entryCount() {
        return entryCount;
    }

    /**
     * Liefert die Anzahl der erzeugten KD-Baum-Knoten.
     *
     * @return Knoten
     */
    public int nodeCount() {
        return nodeCount;
    }

    /**
     * Erzeugt einen passenden Arbeitspuffer für diesen Matcher.
     *
     * @return neuer Arbeitspuffer
     */
    public SearchScratch newScratch() {
        return new SearchScratch(dim);
    }

    /**
     * Normalisiert einen Roh-Feature-Vektor mit Mittelwert und Standardabweichung dieser Datenbank.
     *
     * @param raw Eingangsvektor ({@code featureDim})
     * @param out Zielvektor ({@code featureDim})
     */
    public void normalize(float[] raw, float[] out) {
        for (int d = 0; d < dim; d++) {
            out[d] = (raw[d] - means[d]) * invStdDevs[d];
        }
    }

    /**
     * Sucht den nächsten Eintrag zu einem Roh-Feature-Vektor (bequem, erzeugt einen Record).
     *
     * @param rawQuery Roh-Feature-Vektor
     * @return nächster Treffer
     */
    public Match search(float[] rawQuery) {
        SearchScratch scratch = newScratch();
        normalize(rawQuery, scratch.query);
        searchNormalized(scratch.query, 0L, -1, -1, 0, scratch);
        return scratch.toMatch();
    }

    /**
     * Sucht allokationsfrei den nächsten Eintrag im normalisierten Feature-Raum.
     *
     * @param normalizedQuery normalisierter Abfragevektor (Länge {@link #featureDim()})
     * @param requiredTags Bitmaske erforderlicher Tags ({@code 0L} = beliebig)
     * @param currentClipId aktuelle Clip-ID für Selbst-Ausschluss ({@code -1} deaktiviert)
     * @param currentFrame aktueller Frame-Index für Selbst-Ausschluss
     * @param excludeRadius Radius um {@code currentFrame} im selben Clip, der übersprungen wird
     * @param scratch wiederverwendbarer Arbeitspuffer (enthält anschließend das Ergebnis)
     */
    public void searchNormalized(float[] normalizedQuery, long requiredTags, int currentClipId, int currentFrame,
                                 int excludeRadius, SearchScratch scratch) {
        scratch.bestEntry = -1;
        scratch.bestClipId = -1;
        scratch.bestFrameIndex = -1;
        scratch.bestDistSq = Float.POSITIVE_INFINITY;
        scratch.visitedNodes = 0;

        float best = Float.POSITIVE_INFINITY;
        int bestPos = -1;
        int visited = 0;
        boolean hasTags = treeTagMask != null && requiredTags != 0L;
        boolean hasExcl = treeExcluded != null;
        boolean selfExclude = currentClipId >= 0 && excludeRadius > 0;
        int dCount = dim;
        float[] features = treeFeatures;

        int[] stackNode = scratch.stackNode;
        float[] stackDist = scratch.stackDist;
        int sp = 0;
        stackNode[sp] = rootNode;
        stackDist[sp] = 0f;
        sp++;

        while (sp > 0) {
            sp--;
            int node = stackNode[sp];
            if (stackDist[sp] >= best) {
                continue;
            }
            visited++;
            int sDim = nodeSplitDim[node];
            if (sDim < 0) {
                int s = nodeStart[node];
                int e = nodeEnd[node];
                for (int pos = s; pos < e; pos++) {
                    if (hasExcl && treeExcluded[pos]) {
                        continue;
                    }
                    if (hasTags && (treeTagMask[pos] & requiredTags) != requiredTags) {
                        continue;
                    }
                    if (selfExclude && treeClipId[pos] == currentClipId
                            && Math.abs(treeFrameIndex[pos] - currentFrame) <= excludeRadius) {
                        continue;
                    }
                    int base = pos * dCount;
                    float distSq = 0f;
                    for (int d = 0; d < dCount; d++) {
                        float diff = normalizedQuery[d] - features[base + d];
                        distSq += diff * diff;
                        if (distSq >= best) {
                            break;
                        }
                    }
                    if (distSq < best) {
                        best = distSq;
                        bestPos = pos;
                    }
                }
            } else {
                float diff = normalizedQuery[sDim] - nodeSplitVal[node];
                float diffSq = diff * diff;
                int near = diff <= 0f ? nodeLeft[node] : nodeRight[node];
                int far = diff <= 0f ? nodeRight[node] : nodeLeft[node];
                if (diffSq < best && sp < MAX_STACK) {
                    stackNode[sp] = far;
                    stackDist[sp] = diffSq;
                    sp++;
                }
                if (sp < MAX_STACK) {
                    stackNode[sp] = near;
                    stackDist[sp] = 0f;
                    sp++;
                }
            }
        }

        scratch.visitedNodes = visited;
        if (bestPos >= 0) {
            scratch.bestEntry = treeEntryIndex[bestPos];
            scratch.bestClipId = treeClipId[bestPos];
            scratch.bestFrameIndex = treeFrameIndex[bestPos];
            scratch.bestDistSq = best;
        }
    }

    /** Lineare Referenzsuche im normalisierten Raum (für Tests und Validierung). */
    Match searchBruteForceNormalized(float[] normalizedQuery, long requiredTags, int currentClipId, int currentFrame,
                                     int excludeRadius) {
        float best = Float.POSITIVE_INFINITY;
        int bestPos = -1;
        boolean hasTags = treeTagMask != null && requiredTags != 0L;
        boolean hasExcl = treeExcluded != null;
        boolean selfExclude = currentClipId >= 0 && excludeRadius > 0;
        for (int pos = 0; pos < entryCount; pos++) {
            if (hasExcl && treeExcluded[pos]) {
                continue;
            }
            if (hasTags && (treeTagMask[pos] & requiredTags) != requiredTags) {
                continue;
            }
            if (selfExclude && treeClipId[pos] == currentClipId
                    && Math.abs(treeFrameIndex[pos] - currentFrame) <= excludeRadius) {
                continue;
            }
            int base = pos * dim;
            float distSq = 0f;
            for (int d = 0; d < dim; d++) {
                float diff = normalizedQuery[d] - treeFeatures[base + d];
                distSq += diff * diff;
            }
            if (distSq < best) {
                best = distSq;
                bestPos = pos;
            }
        }
        if (bestPos < 0) {
            return new Match(-1, -1, -1, Float.POSITIVE_INFINITY);
        }
        return new Match(treeEntryIndex[bestPos], treeClipId[bestPos], treeFrameIndex[bestPos], best);
    }

    /** Rekursiver Builder für den balancierten KD-Baum mit wachsenden Knoten-Arrays. */
    private static final class Builder {
        private final int dim;
        private final float[] features;
        private final int[] order;
        private final int[] cursor;
        private int[] splitDim;
        private float[] splitVal;
        private int[] left;
        private int[] right;
        private int[] start;
        private int[] end;

        Builder(int dim, float[] features, int[] order, int[] splitDim, float[] splitVal, int[] left, int[] right,
                int[] start, int[] end, int[] cursor) {
            this.dim = dim;
            this.features = features;
            this.order = order;
            this.splitDim = splitDim;
            this.splitVal = splitVal;
            this.left = left;
            this.right = right;
            this.start = start;
            this.end = end;
            this.cursor = cursor;
        }

        private int alloc() {
            int id = cursor[0]++;
            if (id >= splitDim.length) {
                int next = splitDim.length * 2;
                splitDim = Arrays.copyOf(splitDim, next);
                splitVal = Arrays.copyOf(splitVal, next);
                left = Arrays.copyOf(left, next);
                right = Arrays.copyOf(right, next);
                start = Arrays.copyOf(start, next);
                end = Arrays.copyOf(end, next);
                Arrays.fill(splitDim, id, next, -1);
            }
            return id;
        }

        int build(int lo, int hi) {
            int node = alloc();
            start[node] = lo;
            end[node] = hi;
            if (hi - lo <= LEAF_SIZE) {
                splitDim[node] = -1;
                return node;
            }
            int bestAxis = -1;
            float bestSpread = 0f;
            for (int d = 0; d < dim; d++) {
                float min = Float.POSITIVE_INFINITY;
                float max = Float.NEGATIVE_INFINITY;
                for (int i = lo; i < hi; i++) {
                    float v = features[order[i] * dim + d];
                    if (v < min) {
                        min = v;
                    }
                    if (v > max) {
                        max = v;
                    }
                }
                float spread = max - min;
                if (spread > bestSpread) {
                    bestSpread = spread;
                    bestAxis = d;
                }
            }
            if (bestAxis < 0) {
                splitDim[node] = -1;
                return node;
            }
            int mid = (lo + hi) >>> 1;
            nthElement(lo, hi, bestAxis, mid);
            float val = features[order[mid] * dim + bestAxis];
            splitDim[node] = bestAxis;
            splitVal[node] = val;
            left[node] = build(lo, mid);
            right[node] = build(mid, hi);
            return node;
        }

        private void nthElement(int from, int to, int axis, int target) {
            int lo = from;
            int hi = to - 1;
            while (lo < hi) {
                int mid = (lo + hi) >>> 1;
                float a = features[order[lo] * dim + axis];
                float b = features[order[mid] * dim + axis];
                float c = features[order[hi] * dim + axis];
                float pivot = medianOfThree(a, b, c);
                int i = lo;
                int j = hi;
                while (i <= j) {
                    while (features[order[i] * dim + axis] < pivot) {
                        i++;
                    }
                    while (features[order[j] * dim + axis] > pivot) {
                        j--;
                    }
                    if (i <= j) {
                        int tmp = order[i];
                        order[i] = order[j];
                        order[j] = tmp;
                        i++;
                        j--;
                    }
                }
                if (j < target && target < i) {
                    return;
                }
                if (target <= j) {
                    hi = j;
                } else {
                    lo = i;
                }
            }
        }

        private static float medianOfThree(float a, float b, float c) {
            if (a < b) {
                if (b < c) {
                    return b;
                }
                return Math.max(a, c);
            }
            if (a < c) {
                return a;
            }
            return Math.max(b, c);
        }
    }
}
