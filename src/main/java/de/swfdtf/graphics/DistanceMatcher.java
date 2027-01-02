package de.swfdtf.graphics;

import java.util.Objects;

/**
 * Distance-Matching für Start- und Stopp-Clips ({@code #4856}).
 *
 * <p>Extrahiert aus dem Root-Bone eines {@link ClipAsset}s die kumulative horizontale zurückgelegte Strecke je Frame
 * und ordnet einer Restdistanz (Stopp-Clip) bzw. einer bereits zurückgelegten Distanz (Start-Clip) per binärer
 * Suche und linearer Interpolation exakt die passende Clip-Zeit zu.</p>
 */
public final class DistanceMatcher {

    private final ClipAsset clip;
    private final int rootBone;
    private final float[] cumulativeDistance;
    private final float totalDistance;
    private final float duration;

    /**
     * Erzeugt einen Distance-Matcher für den angegebenen Clip und Root-Bone.
     *
     * @param skeleton zugehöriges Skelett
     * @param clip Start- oder Stopp-Clip
     * @param rootBone Name des Root-Bones
     * @throws IllegalArgumentException bei unbekanntem Bone oder nicht passender Bone-Anzahl
     */
    public DistanceMatcher(SkeletonAsset skeleton, ClipAsset clip, String rootBone) {
        Objects.requireNonNull(skeleton, "skeleton");
        this.clip = Objects.requireNonNull(clip, "clip");
        this.rootBone = RigPose.require(skeleton, rootBone);
        if (clip.boneCount() != skeleton.boneCount()) {
            throw new IllegalArgumentException("Clip-Bone-Anzahl passt nicht zum Skelett");
        }
        int frames = clip.frameCount();
        this.cumulativeDistance = new float[frames];
        this.duration = clip.duration();

        float acc = 0f;
        float prevX = clip.value(0, this.rootBone, PoseBuffer.TX);
        float prevZ = clip.value(0, this.rootBone, PoseBuffer.TZ);
        for (int f = 1; f < frames; f++) {
            float x = clip.value(f, this.rootBone, PoseBuffer.TX);
            float z = clip.value(f, this.rootBone, PoseBuffer.TZ);
            float step = (float) Math.hypot(x - prevX, z - prevZ);
            acc += step;
            cumulativeDistance[f] = acc;
            prevX = x;
            prevZ = z;
        }
        this.totalDistance = acc;
    }

    /**
     * Liefert die gesamte horizontale Distanz des Clips in Metern.
     *
     * @return Gesamtdistanz
     */
    public float totalDistance() {
        return totalDistance;
    }

    /**
     * Liefert die Clip-Dauer in Sekunden.
     *
     * @return Dauer
     */
    public float duration() {
        return duration;
    }

    /**
     * Liefert den zugehörigen Clip.
     *
     * @return Clip
     */
    public ClipAsset clip() {
        return clip;
    }

    /**
     * Liefert die bis zur gegebenen Clip-Zeit zurückgelegte horizontale Distanz.
     *
     * @param time Clip-Zeit in Sekunden
     * @return zurückgelegte Distanz in {@code [0, totalDistance]}
     */
    public float travelledDistanceAt(float time) {
        float t = Math.max(0f, Math.min(time, duration));
        int frames = clip.frameCount();
        if (frames <= 1 || duration <= 0f) {
            return 0f;
        }
        float fPos = t * clip.frameRate();
        int f0 = Math.min((int) fPos, frames - 2);
        float frac = fPos - f0;
        return cumulativeDistance[f0] * (1f - frac) + cumulativeDistance[f0 + 1] * frac;
    }

    /**
     * Liefert die Restdistanz bis zum Clip-Ende zur gegebenen Clip-Zeit.
     *
     * @param time Clip-Zeit in Sekunden
     * @return Restdistanz in {@code [0, totalDistance]}
     */
    public float remainingDistanceAt(float time) {
        return Math.max(0f, totalDistance - travelledDistanceAt(time));
    }

    /**
     * Bestimmt die Clip-Zeit eines Stopp-Clips anhand der verbleibenden Distanz zum Haltepunkt.
     *
     * @param remainingDistance Restdistanz zum Zielpunkt in Metern
     * @return passende Clip-Zeit in {@code [0, duration]}
     */
    public float sampleTimeForRemainingDistance(float remainingDistance) {
        if (remainingDistance >= totalDistance) {
            return 0f;
        }
        if (remainingDistance <= 0f) {
            return duration;
        }
        return sampleTimeForTravelledDistance(totalDistance - remainingDistance);
    }

    /**
     * Bestimmt die Clip-Zeit eines Start-Clips anhand der bereits zurückgelegten Distanz.
     *
     * @param travelledDistance zurückgelegte Distanz in Metern
     * @return passende Clip-Zeit in {@code [0, duration]}
     */
    public float sampleTimeForTravelledDistance(float travelledDistance) {
        if (travelledDistance <= 0f) {
            return 0f;
        }
        if (travelledDistance >= totalDistance) {
            return duration;
        }
        int lo = 0;
        int hi = cumulativeDistance.length - 1;
        while (lo + 1 < hi) {
            int mid = (lo + hi) >>> 1;
            if (cumulativeDistance[mid] <= travelledDistance) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        float d0 = cumulativeDistance[lo];
        float d1 = cumulativeDistance[hi];
        float span = d1 - d0;
        float frac = span > 1e-8f ? (travelledDistance - d0) / span : 0f;
        return (lo + frac) / clip.frameRate();
    }

    /**
     * Prüft, ob der Zielpunkt innerhalb der angegebenen Toleranz erreicht ist.
     *
     * @param remainingDistance Restdistanz in Metern
     * @param tolerance Toleranz in Metern
     * @return {@code true}, falls {@code remainingDistance <= tolerance}
     */
    public boolean hasReachedStop(float remainingDistance, float tolerance) {
        return remainingDistance <= tolerance;
    }
}
