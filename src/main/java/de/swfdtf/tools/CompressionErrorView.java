package de.swfdtf.tools;

import de.swfdtf.graphics.ClipAsset;
import de.swfdtf.graphics.CompressedClip;
import de.swfdtf.graphics.CompressedClipCodec;
import de.swfdtf.graphics.PoseBuffer;
import de.swfdtf.graphics.SkeletonAsset;

import java.util.Objects;

/**
 * Fehlerkarten- und Größenvergleichs-Modell für die Animations-Kompressions-Vorschau ({@code #4887}).
 *
 * <p>Komprimiert einen {@link ClipAsset} mit {@link CompressedClipCodec} gegen eine wählbare Fehlerschwelle,
 * misst den maximalen Positionsfehler je Bone im Modellraum, kodiert jeden Bone als ARGB-Heatmapfarbe und liefert
 * den Größenvergleich gegenüber den Rohdaten.</p>
 */
public final class CompressionErrorView {

    /**
     * Snapshot einer Kompressions-Auswertung.
     *
     * @param threshold angewendete Fehlerschwelle
     * @param rawBytes Größe der unkomprimierten Rohdaten in Bytes
     * @param compressedBytes Größe des komprimierten Clips in Bytes
     * @param compressionRatio Verhältnis {@code rawBytes / compressedBytes}
     * @param maxBoneError größter gemessener Positionsfehler über alle Bones
     * @param perBoneError maximaler Positionsfehler je Bone
     * @param perBoneColorArgb farbcodierte Heatmap (ARGB) je Bone
     */
    public record Report(float threshold, long rawBytes, long compressedBytes, double compressionRatio,
                         float maxBoneError, float[] perBoneError, int[] perBoneColorArgb) {
    }

    private final SkeletonAsset skeleton;
    private final ClipAsset clip;
    private final int segmentFrames;
    private final float minLeverArm;
    private Report currentReport;

    /**
     * Erzeugt eine Vorschau und wertet initial mit den Standard-Codec-Einstellungen aus.
     *
     * @param skeleton zugehöriges Skelett
     * @param clip zu analysierender Roh-Clip
     * @throws IllegalArgumentException bei abweichender Bone-Anzahl
     */
    public CompressionErrorView(SkeletonAsset skeleton, ClipAsset clip) {
        this(skeleton, clip, CompressedClipCodec.Settings.defaults().maxEndEffectorError(), 32, 0.1f);
    }

    /**
     * Erzeugt eine Vorschau mit konfigurierbaren Codec-Parametern.
     *
     * @param skeleton Skelett
     * @param clip Roh-Clip
     * @param initialThreshold initiale Endeffektor-Fehlerschwelle (&gt; 0)
     * @param segmentFrames Frames je Segment
     * @param minLeverArm minimaler Hebelarm
     */
    public CompressionErrorView(SkeletonAsset skeleton, ClipAsset clip, float initialThreshold,
                                int segmentFrames, float minLeverArm) {
        this.skeleton = Objects.requireNonNull(skeleton, "skeleton");
        this.clip = Objects.requireNonNull(clip, "clip");
        if (clip.boneCount() != skeleton.boneCount()) {
            throw new IllegalArgumentException("Clip und Skelett haben unterschiedliche Bone-Anzahl");
        }
        this.segmentFrames = segmentFrames;
        this.minLeverArm = minLeverArm;
        this.currentReport = evaluate(initialThreshold);
    }

    /**
     * Aktualisiert die Fehlerschwelle und berechnet Fehlerkarte sowie Größenvergleich neu.
     *
     * @param threshold neue Fehlerschwelle (&gt; 0)
     * @return neuer Bericht
     */
    public Report setThreshold(float threshold) {
        this.currentReport = evaluate(threshold);
        return currentReport;
    }

    /**
     * Liefert den zuletzt berechneten Bericht.
     *
     * @return aktueller Bericht
     */
    public Report currentReport() {
        return currentReport;
    }

    private Report evaluate(float threshold) {
        CompressedClipCodec.Settings settings = new CompressedClipCodec.Settings(threshold, segmentFrames, minLeverArm);
        CompressedClip compressed = CompressedClipCodec.compress(clip, skeleton, settings);

        int bones = skeleton.boneCount();
        int frames = clip.frameCount();
        float rate = clip.frameRate();
        PoseBuffer refPose = new PoseBuffer(skeleton, 1);
        PoseBuffer cmpPose = new PoseBuffer(skeleton, 1);
        float[] refModel = new float[bones * 16];
        float[] cmpModel = new float[bones * 16];
        float[] perBone = new float[bones];

        for (int f = 0; f < frames; f++) {
            float t = f / rate;
            clip.sample(t, refPose, 0);
            compressed.sample(t, cmpPose, 0);
            skeleton.computeModelMatrices(refPose, 0, refModel);
            skeleton.computeModelMatrices(cmpPose, 0, cmpModel);
            for (int b = 0; b < bones; b++) {
                int o = b * 16 + 12;
                float dx = refModel[o] - cmpModel[o];
                float dy = refModel[o + 1] - cmpModel[o + 1];
                float dz = refModel[o + 2] - cmpModel[o + 2];
                float err = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (err > perBone[b]) {
                    perBone[b] = err;
                }
            }
        }

        int[] colors = new int[bones];
        float maxErr = 0f;
        for (int b = 0; b < bones; b++) {
            if (perBone[b] > maxErr) {
                maxErr = perBone[b];
            }
            colors[b] = errorColorArgb(perBone[b], threshold);
        }

        long rawBytes = clip.rawByteSize();
        long cmpBytes = compressed.byteSize();
        double ratio = cmpBytes > 0L ? (double) rawBytes / cmpBytes : 0.0;
        return new Report(threshold, rawBytes, cmpBytes, ratio, maxErr, perBone, colors);
    }

    /**
     * Kodiert einen Bone-Fehler relativ zur Schwelle als ARGB-Farbe (Grün → Gelb → Rot).
     *
     * @param error gemessener Fehler
     * @param threshold Fehlerschwelle (&gt; 0)
     * @return ARGB-Farbe
     */
    public static int errorColorArgb(float error, float threshold) {
        float ratio = Math.max(0f, Math.min(1f, error / threshold));
        int r = Math.min(255, Math.round(ratio <= 0.5f ? ratio * 2f * 255f : 255f));
        int g = Math.min(255, Math.round(ratio <= 0.5f ? 255f : (1f - (ratio - 0.5f) * 2f) * 255f));
        return (0xFF << 24) | (r << 16) | (g << 8);
    }
}
