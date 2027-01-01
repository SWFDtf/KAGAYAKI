package de.swfdtf.tools;

import de.swfdtf.graphics.ClipAsset;
import de.swfdtf.graphics.MotionMatcher;
import de.swfdtf.graphics.PoseBuffer;
import de.swfdtf.graphics.SkeletonAsset;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Builder für normalisierte Motion-Matching-Datenbanken im Binärformat {@code .kagmotion} ({@code #4853}).
 *
 * <p>Extrahiert aus Mocap-Takes je Frame einen 24-dimensionalen Feature-Vektor im lokalen Wurzelraum
 * (3 Zukunftspunkte {@code +0.2 / +0.4 / +0.6 s} mit Position {@code (x, z)} und Blickrichtung
 * {@code (dx, dz)}, sowie Position und Geschwindigkeit beider Füße), normalisiert über Mittelwert und
 * Standardabweichung der gesamten Datenbank, wendet Tag-Bitmasken sowie Ausschlussbereiche an und serialisiert
 * das Ergebnis kompakt im Format {@code .kagmotion} (Magic {@code KAGM}).</p>
 */
public final class MotionDatabaseBuilder {

    /** Dateiendung serialisierter Datenbanken. */
    public static final String EXTENSION = ".kagmotion";
    /** Anzahl Komponenten je Feature-Vektor. */
    public static final int FEATURE_DIM = 24;
    /** Maximale Anzahl unterschiedlicher Tag-Namen (64-Bit-Bitmaske). */
    public static final int MAX_TAGS = 64;

    private static final int MAGIC = 0x4B41474D;
    private static final int FORMAT_VERSION = 1;
    private static final int F = PoseBuffer.FLOATS_PER_BONE;
    private static final float[] FUTURE_OFFSETS = {0.2f, 0.4f, 0.6f};

    /**
     * Markiert einen halboffenen Frame-Bereich {@code [startFrame, endFrame)} mit einem Tag.
     *
     * @param tag Tag-Name
     * @param startFrame Startframe (inklusiv)
     * @param endFrame Endframe (exklusiv)
     */
    public record TagRange(String tag, int startFrame, int endFrame) {
        /**
         * Validiert Namen und Grenzen.
         *
         * @param tag Tag-Name
         * @param startFrame Startframe
         * @param endFrame Endframe
         */
        public TagRange {
            Objects.requireNonNull(tag, "tag");
            if (tag.isEmpty() || startFrame < 0 || endFrame < startFrame) {
                throw new IllegalArgumentException("Ungültiger TagRange");
            }
        }
    }

    /**
     * Markiert einen halboffenen Frame-Bereich {@code [startFrame, endFrame)} als ausgeschlossen.
     *
     * @param startFrame Startframe (inklusiv)
     * @param endFrame Endframe (exklusiv)
     */
    public record ExclusionRange(int startFrame, int endFrame) {
        /**
         * Validiert die Grenzen.
         *
         * @param startFrame Startframe
         * @param endFrame Endframe
         */
        public ExclusionRange {
            if (startFrame < 0 || endFrame < startFrame) {
                throw new IllegalArgumentException("Ungültiger ExclusionRange");
            }
        }
    }

    /**
     * Ein Mocap-Take samt Metadaten.
     *
     * @param clip Animations-Clip
     * @param tags Tag-Bereiche
     * @param exclusions Ausschlussbereiche
     */
    private record Take(ClipAsset clip, List<TagRange> tags, List<ExclusionRange> exclusions) {
    }

    /**
     * Fertige, unveränderliche Motion-Matching-Datenbank mit {@code .kagmotion}-Serialisierung.
     */
    public static final class MotionDatabase {

        private final int featureDim;
        private final int entryCount;
        private final int takeCount;
        private final List<String> tagNames;
        private final float[] means;
        private final float[] stdDevs;
        private final float[] normalizedFeatures;
        private final int[] clipIds;
        private final int[] frameIndices;
        private final long[] tagMasks;
        private final boolean[] excluded;

        MotionDatabase(int featureDim, int entryCount, int takeCount, List<String> tagNames, float[] means,
                       float[] stdDevs, float[] normalizedFeatures, int[] clipIds, int[] frameIndices,
                       long[] tagMasks, boolean[] excluded) {
            this.featureDim = featureDim;
            this.entryCount = entryCount;
            this.takeCount = takeCount;
            this.tagNames = List.copyOf(tagNames);
            this.means = means;
            this.stdDevs = stdDevs;
            this.normalizedFeatures = normalizedFeatures;
            this.clipIds = clipIds;
            this.frameIndices = frameIndices;
            this.tagMasks = tagMasks;
            this.excluded = excluded;
        }

        /**
         * Liefert die Feature-Dimension.
         *
         * @return Dimension
         */
        public int featureDim() {
            return featureDim;
        }

        /**
         * Liefert die Anzahl der Einträge.
         *
         * @return Einträge
         */
        public int entryCount() {
            return entryCount;
        }

        /**
         * Liefert die Anzahl der enthaltenen Takes.
         *
         * @return Takes
         */
        public int takeCount() {
            return takeCount;
        }

        /**
         * Liefert alle Tag-Namen in Bit-Reihenfolge.
         *
         * @return Tag-Namen
         */
        public List<String> tagNames() {
            return tagNames;
        }

        /**
         * Liefert das Bit für einen Tag-Namen.
         *
         * @param tag Tag-Name
         * @return Bitmaske oder {@code 0L}, falls unbekannt
         */
        public long tagBit(String tag) {
            int idx = tagNames.indexOf(tag);
            return idx >= 0 ? (1L << idx) : 0L;
        }

        /**
         * Liefert eine Kopie der Mittelwerte.
         *
         * @return Mittelwerte je Dimension
         */
        public float[] means() {
            return means.clone();
        }

        /**
         * Liefert eine Kopie der Standardabweichungen.
         *
         * @return Standardabweichungen je Dimension
         */
        public float[] stdDevs() {
            return stdDevs.clone();
        }

        /**
         * Liefert eine Kopie der normalisierten Feature-Vektoren.
         *
         * @return Feature-Matrix ({@code entryCount * featureDim})
         */
        public float[] normalizedFeatures() {
            return normalizedFeatures.clone();
        }

        /**
         * Liefert die Clip-IDs.
         *
         * @return Clip-ID je Eintrag
         */
        public int[] clipIds() {
            return clipIds.clone();
        }

        /**
         * Liefert die Frame-Indizes.
         *
         * @return Frame-Index je Eintrag
         */
        public int[] frameIndices() {
            return frameIndices.clone();
        }

        /**
         * Liefert die Tag-Bitmasken.
         *
         * @return Tag-Maske je Eintrag
         */
        public long[] tagMasks() {
            return tagMasks.clone();
        }

        /**
         * Liefert die Ausschlussmarkierungen.
         *
         * @return {@code true}, wenn ausgeschlossen
         */
        public boolean[] excluded() {
            return excluded.clone();
        }

        /**
         * Baut einen {@link MotionMatcher} über diese Datenbank.
         *
         * @return Such-Instanz
         */
        public MotionMatcher toMatcher() {
            return new MotionMatcher(featureDim, entryCount, normalizedFeatures, means, stdDevs, clipIds,
                    frameIndices, tagMasks, excluded);
        }

        /**
         * Serialisiert die Datenbank im Binärformat {@code .kagmotion} (Big Endian, Magic {@code KAGM}).
         *
         * @return Bytes
         */
        public byte[] toBytes() {
            byte[][] tagBytes = new byte[tagNames.size()][];
            int tagBlock = 0;
            for (int i = 0; i < tagNames.size(); i++) {
                tagBytes[i] = tagNames.get(i).getBytes(StandardCharsets.UTF_8);
                tagBlock += 4 + tagBytes[i].length;
            }
            int size = 20 + 4 + tagBlock
                    + featureDim * 2 * Float.BYTES
                    + entryCount * featureDim * Float.BYTES
                    + entryCount * 2 * Integer.BYTES
                    + entryCount * Long.BYTES
                    + entryCount;
            ByteBuffer buf = ByteBuffer.allocate(size);
            buf.putInt(MAGIC);
            buf.putInt(FORMAT_VERSION);
            buf.putInt(featureDim);
            buf.putInt(entryCount);
            buf.putInt(takeCount);
            buf.putInt(tagBytes.length);
            for (byte[] tb : tagBytes) {
                buf.putInt(tb.length);
                buf.put(tb);
            }
            buf.asFloatBuffer().put(means);
            buf.position(buf.position() + featureDim * Float.BYTES);
            buf.asFloatBuffer().put(stdDevs);
            buf.position(buf.position() + featureDim * Float.BYTES);
            buf.asFloatBuffer().put(normalizedFeatures);
            buf.position(buf.position() + entryCount * featureDim * Float.BYTES);
            buf.asIntBuffer().put(clipIds);
            buf.position(buf.position() + entryCount * Integer.BYTES);
            buf.asIntBuffer().put(frameIndices);
            buf.position(buf.position() + entryCount * Integer.BYTES);
            buf.asLongBuffer().put(tagMasks);
            buf.position(buf.position() + entryCount * Long.BYTES);
            for (boolean ex : excluded) {
                buf.put((byte) (ex ? 1 : 0));
            }
            return buf.array();
        }

        /**
         * Schreibt die Datenbank als {@code .kagmotion}-Datei.
         *
         * @param path Zielpfad
         * @throws IOException bei Schreibfehlern
         */
        public void write(Path path) throws IOException {
            Path parent = path.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.write(path, toBytes());
        }

        /**
         * Liest eine {@code .kagmotion}-Datenbank aus Bytes.
         *
         * @param data Rohdaten
         * @return geladene Datenbank
         * @throws IllegalArgumentException bei ungültigen oder beschädigten Daten
         */
        public static MotionDatabase fromBytes(byte[] data) {
            Objects.requireNonNull(data, "data");
            if (data.length < 24) {
                throw new IllegalArgumentException("Ungültige .kagmotion-Daten (zu kurz)");
            }
            ByteBuffer buf = ByteBuffer.wrap(data);
            if (buf.getInt() != MAGIC || buf.getInt() != FORMAT_VERSION) {
                throw new IllegalArgumentException("Kein gültiges .kagmotion-Format");
            }
            int dim = buf.getInt();
            int count = buf.getInt();
            int takes = buf.getInt();
            int tagCount = buf.getInt();
            if (dim < 1 || count < 1 || takes < 0 || tagCount < 0 || tagCount > MAX_TAGS) {
                throw new IllegalArgumentException("Ungültige .kagmotion-Kopfdaten");
            }
            List<String> tags = new ArrayList<>(tagCount);
            for (int i = 0; i < tagCount; i++) {
                if (buf.remaining() < 4) {
                    throw new IllegalArgumentException("Defekte .kagmotion-Tag-Tabelle");
                }
                int len = buf.getInt();
                if (len < 0 || buf.remaining() < len) {
                    throw new IllegalArgumentException("Defekter .kagmotion-Tag-Eintrag");
                }
                byte[] tb = new byte[len];
                buf.get(tb);
                tags.add(new String(tb, StandardCharsets.UTF_8));
            }
            int expected = dim * 2 * Float.BYTES
                    + Math.multiplyExact(count, dim) * Float.BYTES
                    + Math.multiplyExact(count, 2) * Integer.BYTES
                    + Math.multiplyExact(count, Long.BYTES)
                    + count;
            if (buf.remaining() != expected) {
                throw new IllegalArgumentException("Unerwartete .kagmotion-Dateigröße");
            }
            float[] means = new float[dim];
            buf.asFloatBuffer().get(means);
            buf.position(buf.position() + dim * Float.BYTES);
            float[] stdDevs = new float[dim];
            buf.asFloatBuffer().get(stdDevs);
            buf.position(buf.position() + dim * Float.BYTES);
            float[] features = new float[count * dim];
            buf.asFloatBuffer().get(features);
            buf.position(buf.position() + count * dim * Float.BYTES);
            int[] clipIds = new int[count];
            buf.asIntBuffer().get(clipIds);
            buf.position(buf.position() + count * Integer.BYTES);
            int[] frameIndices = new int[count];
            buf.asIntBuffer().get(frameIndices);
            buf.position(buf.position() + count * Integer.BYTES);
            long[] masks = new long[count];
            buf.asLongBuffer().get(masks);
            buf.position(buf.position() + count * Long.BYTES);
            boolean[] excluded = new boolean[count];
            for (int i = 0; i < count; i++) {
                excluded[i] = buf.get() != 0;
            }
            return new MotionDatabase(dim, count, takes, tags, means, stdDevs, features, clipIds, frameIndices,
                    masks, excluded);
        }

        /**
         * Liest eine {@code .kagmotion}-Datei.
         *
         * @param path Dateipfad
         * @return geladene Datenbank
         * @throws IOException bei Lesefehlern
         */
        public static MotionDatabase read(Path path) throws IOException {
            return fromBytes(Files.readAllBytes(path));
        }
    }

    private final SkeletonAsset skeleton;
    private final int rootBone;
    private final int leftFootBone;
    private final int rightFootBone;
    private final List<Take> takes = new ArrayList<>();

    /**
     * Erzeugt einen Builder für ein Skelett.
     *
     * @param skeleton Skelett aller hinzuzufügenden Takes
     * @param rootBone Name des Root-Bones
     * @param leftFootBone Name des linken Fuß-Bones
     * @param rightFootBone Name des rechten Fuß-Bones
     * @throws IllegalArgumentException bei unbekannten Bone-Namen
     */
    public MotionDatabaseBuilder(SkeletonAsset skeleton, String rootBone, String leftFootBone, String rightFootBone) {
        this.skeleton = Objects.requireNonNull(skeleton, "skeleton");
        this.rootBone = requireBone(skeleton, rootBone);
        this.leftFootBone = requireBone(skeleton, leftFootBone);
        this.rightFootBone = requireBone(skeleton, rightFootBone);
    }

    private static int requireBone(SkeletonAsset skeleton, String name) {
        int idx = skeleton.indexOf(name);
        if (idx < 0) {
            throw new IllegalArgumentException("Unbekannter Bone: " + name);
        }
        return idx;
    }

    /**
     * Fügt einen Take ohne Tags oder Ausschlussbereiche hinzu.
     *
     * @param clip Clip
     * @return {@code this}
     */
    public MotionDatabaseBuilder addTake(ClipAsset clip) {
        return addTake(clip, List.of(), List.of());
    }

    /**
     * Fügt einen Take mit Tag- und Ausschlussbereichen hinzu.
     *
     * @param clip Clip
     * @param tags Tag-Bereiche
     * @param exclusions Ausschlussbereiche
     * @return {@code this}
     * @throws IllegalArgumentException bei abweichender Bone-Anzahl
     */
    public MotionDatabaseBuilder addTake(ClipAsset clip, List<TagRange> tags, List<ExclusionRange> exclusions) {
        Objects.requireNonNull(clip, "clip");
        if (clip.boneCount() != skeleton.boneCount()) {
            throw new IllegalArgumentException("Clip-Bone-Anzahl passt nicht zum Skelett");
        }
        takes.add(new Take(clip, List.copyOf(tags), List.copyOf(exclusions)));
        return this;
    }

    /**
     * Berechnet normalisierte Feature-Vektoren, Tags und Ausschlussmarkierungen für alle Takes.
     *
     * @return fertige Datenbank
     * @throws IllegalStateException wenn keine Takes hinzugefügt wurden oder mehr als {@value #MAX_TAGS} Tags genutzt
     *                               werden
     */
    public MotionDatabase build() {
        if (takes.isEmpty()) {
            throw new IllegalStateException("Keine Takes vorhanden");
        }
        int totalFrames = 0;
        Map<String, Integer> tagIndex = new LinkedHashMap<>();
        for (Take take : takes) {
            totalFrames = Math.addExact(totalFrames, take.clip.frameCount());
            for (TagRange tr : take.tags) {
                if (!tagIndex.containsKey(tr.tag)) {
                    if (tagIndex.size() >= MAX_TAGS) {
                        throw new IllegalStateException("Maximal " + MAX_TAGS + " Tags unterstützt");
                    }
                    tagIndex.put(tr.tag, tagIndex.size());
                }
            }
        }

        float[] features = new float[Math.multiplyExact(totalFrames, FEATURE_DIM)];
        int[] clipIds = new int[totalFrames];
        int[] frameIndices = new int[totalFrames];
        long[] tagMasks = new long[totalFrames];
        boolean[] excluded = new boolean[totalFrames];

        int boneCount = skeleton.boneCount();
        int[] leftChain = chainToRoot(leftFootBone, rootBone);
        int[] rightChain = chainToRoot(rightFootBone, rootBone);
        float[] frameBuf = new float[boneCount * F];
        float[] footOut = new float[3];

        int writeOffset = 0;
        for (int clipId = 0; clipId < takes.size(); clipId++) {
            Take take = takes.get(clipId);
            ClipAsset clip = take.clip;
            int n = clip.frameCount();
            float rate = clip.frameRate();
            float[] rx = new float[n];
            float[] rz = new float[n];
            float[] ryaw = new float[n];
            float[] rcos = new float[n];
            float[] rsin = new float[n];
            float[] lx = new float[n];
            float[] ly = new float[n];
            float[] lz = new float[n];
            float[] rfx = new float[n];
            float[] rfy = new float[n];
            float[] rfz = new float[n];

            for (int f = 0; f < n; f++) {
                clip.readFrame(f, frameBuf, 0);
                int ro = rootBone * F;
                rx[f] = frameBuf[ro];
                rz[f] = frameBuf[ro + 2];
                float yaw = 2f * (float) Math.atan2(frameBuf[ro + PoseBuffer.QY], frameBuf[ro + PoseBuffer.QW]);
                ryaw[f] = yaw;
                rcos[f] = (float) Math.cos(yaw);
                rsin[f] = (float) Math.sin(yaw);

                computeLocalPos(frameBuf, leftChain, footOut);
                lx[f] = footOut[0];
                ly[f] = footOut[1];
                lz[f] = footOut[2];

                computeLocalPos(frameBuf, rightChain, footOut);
                rfx[f] = footOut[0];
                rfy[f] = footOut[1];
                rfz[f] = footOut[2];
            }

            for (int f = 0; f < n; f++) {
                int dst = writeOffset + f;
                clipIds[dst] = clipId;
                frameIndices[dst] = f;
                int base = dst * FEATURE_DIM;
                float cx = rx[f];
                float cz = rz[f];
                float c = rcos[f];
                float s = rsin[f];

                for (int k = 0; k < FUTURE_OFFSETS.length; k++) {
                    int fFut = Math.min(n - 1, f + Math.round(FUTURE_OFFSETS[k] * rate));
                    float dx = rx[fFut] - cx;
                    float dz = rz[fFut] - cz;
                    int o = base + k * 4;
                    features[o] = c * dx - s * dz;
                    features[o + 1] = s * dx + c * dz;
                    float relYaw = ryaw[fFut] - ryaw[f];
                    features[o + 2] = (float) Math.sin(relYaw);
                    features[o + 3] = (float) Math.cos(relYaw);
                }

                features[base + 12] = lx[f];
                features[base + 13] = ly[f];
                features[base + 14] = lz[f];
                features[base + 15] = rfx[f];
                features[base + 16] = rfy[f];
                features[base + 17] = rfz[f];

                int fPrev = Math.max(0, f - 1);
                int fNext = Math.min(n - 1, f + 1);
                float dt = fNext > fPrev ? (fNext - fPrev) / rate : 1f / rate;
                float invDt = 1f / dt;
                features[base + 18] = (lx[fNext] - lx[fPrev]) * invDt;
                features[base + 19] = (ly[fNext] - ly[fPrev]) * invDt;
                features[base + 20] = (lz[fNext] - lz[fPrev]) * invDt;
                features[base + 21] = (rfx[fNext] - rfx[fPrev]) * invDt;
                features[base + 22] = (rfy[fNext] - rfy[fPrev]) * invDt;
                features[base + 23] = (rfz[fNext] - rfz[fPrev]) * invDt;
            }

            for (TagRange tr : take.tags) {
                long bit = 1L << tagIndex.get(tr.tag);
                int hi = Math.min(n, tr.endFrame);
                for (int f = Math.min(n, tr.startFrame); f < hi; f++) {
                    tagMasks[writeOffset + f] |= bit;
                }
            }
            for (ExclusionRange er : take.exclusions) {
                int hi = Math.min(n, er.endFrame);
                for (int f = Math.min(n, er.startFrame); f < hi; f++) {
                    excluded[writeOffset + f] = true;
                }
            }
            writeOffset += n;
        }

        // Mittelwert und Standardabweichung (Welford/Zweipass) in double für Genauigkeit bei vielen Frames
        double[] sum = new double[FEATURE_DIM];
        for (int i = 0; i < totalFrames; i++) {
            int base = i * FEATURE_DIM;
            for (int d = 0; d < FEATURE_DIM; d++) {
                sum[d] += features[base + d];
            }
        }
        float[] means = new float[FEATURE_DIM];
        for (int d = 0; d < FEATURE_DIM; d++) {
            means[d] = (float) (sum[d] / totalFrames);
        }
        double[] var = new double[FEATURE_DIM];
        for (int i = 0; i < totalFrames; i++) {
            int base = i * FEATURE_DIM;
            for (int d = 0; d < FEATURE_DIM; d++) {
                double diff = features[base + d] - means[d];
                var[d] += diff * diff;
            }
        }
        float[] stdDevs = new float[FEATURE_DIM];
        float[] invStd = new float[FEATURE_DIM];
        for (int d = 0; d < FEATURE_DIM; d++) {
            float sd = (float) Math.sqrt(var[d] / totalFrames);
            stdDevs[d] = sd;
            invStd[d] = sd > 1e-8f ? 1f / sd : 0f;
        }
        for (int i = 0; i < totalFrames; i++) {
            int base = i * FEATURE_DIM;
            for (int d = 0; d < FEATURE_DIM; d++) {
                features[base + d] = (features[base + d] - means[d]) * invStd[d];
            }
        }

        return new MotionDatabase(FEATURE_DIM, totalFrames, takes.size(), new ArrayList<>(tagIndex.keySet()),
                means, stdDevs, features, clipIds, frameIndices, tagMasks, excluded);
    }

    /** Liefert die Bone-Kette vom Fuß aufwärts bis unterhalb des Root-Bones (Reihenfolge: Kind → Elter). */
    private int[] chainToRoot(int bone, int root) {
        int[] tmp = new int[skeleton.boneCount()];
        int count = 0;
        int cur = bone;
        while (cur >= 0 && cur != root) {
            tmp[count++] = cur;
            cur = skeleton.parent(cur);
        }
        int[] chain = new int[count];
        System.arraycopy(tmp, 0, chain, 0, count);
        return chain;
    }

    /** Berechnet die Position relativ zum Root-Bone durch Aufwärts-Transformation entlang der kurzen Beinkette. */
    private static void computeLocalPos(float[] frame, int[] chain, float[] out) {
        float px = 0f;
        float py = 0f;
        float pz = 0f;
        for (int i = 0; i < chain.length; i++) {
            int o = chain[i] * F;
            float sx = frame[o + PoseBuffer.SX];
            float sy = frame[o + PoseBuffer.SY];
            float sz = frame[o + PoseBuffer.SZ];
            float vx = px * sx;
            float vy = py * sy;
            float vz = pz * sz;
            float qx = frame[o + PoseBuffer.QX];
            float qy = frame[o + PoseBuffer.QY];
            float qz = frame[o + PoseBuffer.QZ];
            float qw = frame[o + PoseBuffer.QW];
            float tx = 2f * (qy * vz - qz * vy);
            float ty = 2f * (qz * vx - qx * vz);
            float tz = 2f * (qx * vy - qy * vx);
            px = frame[o] + vx + qw * tx + (qy * tz - qz * ty);
            py = frame[o + 1] + vy + qw * ty + (qz * tx - qx * tz);
            pz = frame[o + 2] + vz + qw * tz + (qx * ty - qy * tx);
        }
        out[0] = px;
        out[1] = py;
        out[2] = pz;
    }
}
