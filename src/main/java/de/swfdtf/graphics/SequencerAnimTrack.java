package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Deterministische Cutscene-Animations-Spur für Clips, Blend-Kurven und Root-Motion-Offsets ({@code #4910}).
 *
 * <p>Die Auswertung ist eine reine Funktion der Abspielzeit {@code time} (bzw. {@code frame / frameRate}),
 * sodass Editor-Vorschau, Scrubbing und finaler Build stets bitidentische Posen und Root-Offsets liefern.</p>
 */
public final class SequencerAnimTrack {

    /**
     * Ein einzelnes Animationssegment auf der Zeitleiste.
     *
     * @param clip Animations-Quelle
     * @param startTime Startzeit auf der Sequencer-Zeitleiste in Sekunden (&ge; 0)
     * @param endTime Endzeit auf der Sequencer-Zeitleiste in Sekunden (&gt; {@code startTime})
     * @param clipStartOffset Startoffset innerhalb des Clips in Sekunden (&ge; 0)
     * @param blendIn Einblenddauer in Sekunden (&ge; 0)
     * @param blendOut Ausblenddauer in Sekunden (&ge; 0)
     * @param rootOffsetX konstanter Root-Offset X
     * @param rootOffsetY konstanter Root-Offset Y
     * @param rootOffsetZ konstanter Root-Offset Z
     */
    public record Segment(PoseSource clip, float startTime, float endTime, float clipStartOffset,
                          float blendIn, float blendOut,
                          float rootOffsetX, float rootOffsetY, float rootOffsetZ) {
        /**
         * Validiert Clip und Zeitgrenzen.
         *
         * @param clip Clip
         * @param startTime Startzeit
         * @param endTime Endzeit
         * @param clipStartOffset Clip-Offset
         * @param blendIn Einblenddauer
         * @param blendOut Ausblenddauer
         * @param rootOffsetX Root-Offset X
         * @param rootOffsetY Root-Offset Y
         * @param rootOffsetZ Root-Offset Z
         */
        public Segment {
            Objects.requireNonNull(clip, "clip");
            if (!(startTime >= 0f) || !(endTime > startTime) || !(clipStartOffset >= 0f)
                    || !(blendIn >= 0f) || !(blendOut >= 0f)) {
                throw new IllegalArgumentException("Ungültiges Sequencer-Segment");
            }
        }

        /**
         * Berechnet das Blend-Gewicht dieses Segments zum Zeitpunkt {@code time}.
         *
         * @param time Sequencer-Zeit in Sekunden
         * @return Gewicht in {@code [0, 1]}
         */
        public float weightAt(float time) {
            if (time < startTime || time > endTime) {
                return 0f;
            }
            float w = 1f;
            if (blendIn > 0f && time - startTime < blendIn) {
                w = Math.min(w, (time - startTime) / blendIn);
            }
            if (blendOut > 0f && endTime - time < blendOut) {
                w = Math.min(w, (endTime - time) / blendOut);
            }
            return Math.max(0f, Math.min(1f, w));
        }
    }

    private final SkeletonAsset skeleton;
    private final int rootBone;
    private final List<Segment> segments;
    private final PoseBuffer segScratch;

    /**
     * Erzeugt eine deterministische Cutscene-Spur.
     *
     * @param skeleton Skelett
     * @param rootBone Index des Root-Bones für Root-Motion-Offsets
     * @param segments Liste der Segmente (wird nach Startzeit sortiert)
     */
    public SequencerAnimTrack(SkeletonAsset skeleton, int rootBone, List<Segment> segments) {
        this.skeleton = Objects.requireNonNull(skeleton, "skeleton");
        Objects.requireNonNull(segments, "segments");
        if (rootBone < 0 || rootBone >= skeleton.boneCount() || segments.isEmpty()) {
            throw new IllegalArgumentException("Ungültiger rootBone oder leere Segmentliste");
        }
        List<Segment> sorted = new ArrayList<>(segments);
        for (Segment s : sorted) {
            if (s.clip().boneCount() != skeleton.boneCount()) {
                throw new IllegalArgumentException("Segment-Clip passt nicht zum Skelett");
            }
        }
        sorted.sort(Comparator.comparingDouble(Segment::startTime));
        this.rootBone = rootBone;
        this.segments = Collections.unmodifiableList(sorted);
        this.segScratch = new PoseBuffer(skeleton, 1);
    }

    /**
     * Wertet die Spur deterministisch für einen exakten Frame aus.
     *
     * @param frame Frame-Nummer (&ge; 0)
     * @param frameRate Bildrate in Hz (&gt; 0)
     * @param out Zielpuffer
     * @param poseIndex Zielindex
     */
    public void evaluateFrame(int frame, float frameRate, PoseBuffer out, int poseIndex) {
        if (frame < 0 || !(frameRate > 0f)) {
            throw new IllegalArgumentException("frame >= 0 und frameRate > 0 erforderlich");
        }
        evaluate(frame / frameRate, out, poseIndex);
    }

    /**
     * Wertet die Spur deterministisch zum Zeitpunkt {@code time} aus.
     *
     * @param time Sequencer-Zeit in Sekunden
     * @param out Zielpuffer
     * @param poseIndex Zielindex
     */
    public void evaluate(float time, PoseBuffer out, int poseIndex) {
        Objects.requireNonNull(out, "out");
        out.setBindPose(poseIndex);
        boolean hasBase = false;

        for (Segment seg : segments) {
            float w = seg.weightAt(time);
            if (w <= 0f) {
                continue;
            }
            float clipTime = seg.clipStartOffset() + (time - seg.startTime());
            seg.clip().sample(clipTime, segScratch, 0);
            if (seg.rootOffsetX() != 0f || seg.rootOffsetY() != 0f || seg.rootOffsetZ() != 0f) {
                segScratch.set(PoseBuffer.TX, 0, rootBone,
                        segScratch.get(PoseBuffer.TX, 0, rootBone) + seg.rootOffsetX());
                segScratch.set(PoseBuffer.TY, 0, rootBone,
                        segScratch.get(PoseBuffer.TY, 0, rootBone) + seg.rootOffsetY());
                segScratch.set(PoseBuffer.TZ, 0, rootBone,
                        segScratch.get(PoseBuffer.TZ, 0, rootBone) + seg.rootOffsetZ());
            }
            if (!hasBase && w >= 1f) {
                out.copyPose(segScratch, 0, poseIndex);
                hasBase = true;
            } else {
                out.blend(out, poseIndex, segScratch, 0, w, poseIndex);
                hasBase = true;
            }
        }
    }

    /**
     * Liefert die sortierten Segmente.
     *
     * @return unveränderliche Segmentliste
     */
    public List<Segment> segments() {
        return segments;
    }

    /**
     * Liefert das Skelett.
     *
     * @return Skelett
     */
    public SkeletonAsset skeleton() {
        return skeleton;
    }
}
