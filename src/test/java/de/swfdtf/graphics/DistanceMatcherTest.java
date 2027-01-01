package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4856}: {@link DistanceMatcher} wählt die Clip-Zeit aus der Restdistanz zum Haltepunkt,
 * sodass der Charakter mit weniger als 3 cm Abweichung stoppt.
 */
class DistanceMatcherTest {

    private static ClipAsset decelerationStopClip(SkeletonAsset skeleton, int frames, float rate, float totalDist) {
        int bones = skeleton.boneCount();
        int f10 = PoseBuffer.FLOATS_PER_BONE;
        float[] bind = skeleton.bindLocalPose();
        float[] samples = new float[frames * bones * f10];
        for (int f = 0; f < frames; f++) {
            float u = f / (float) (frames - 1);
            // Quadratisches Abbremsen: z(u) = totalDist * (1 - (1 - u)^2)
            float z = totalDist * (1f - (1f - u) * (1f - u));
            for (int b = 0; b < bones; b++) {
                int o = (f * bones + b) * f10;
                System.arraycopy(bind, b * f10, samples, o, f10);
                if (b == 0) {
                    samples[o + PoseBuffer.TZ] = z;
                }
            }
        }
        return new ClipAsset("stop", bones, frames, rate, samples);
    }

    @Test
    void characterStopsWithinThreeCentimetersOfTargetPoint() {
        SkeletonAsset skeleton = AnimationTestData.humanoid(false);
        ClipAsset stop = decelerationStopClip(skeleton, 61, 60f, 2.4f);
        DistanceMatcher matcher = new DistanceMatcher(skeleton, stop, "hips");

        assertEquals(2.4f, matcher.totalDistance(), 1e-4f);
        assertEquals(1.0f, matcher.duration(), 1e-4f);

        float[] startOffsets = {2.4f, 1.85f, 1.2f, 0.55f};
        for (float initialRemaining : startOffsets) {
            float targetZ = 10.0f;
            float charZ = targetZ - initialRemaining;
            float dt = 1f / 60f;
            PoseBuffer pose = new PoseBuffer(skeleton, 1);

            for (int step = 0; step < 120; step++) {
                float remaining = targetZ - charZ;
                if (matcher.hasReachedStop(remaining, 0.005f)) {
                    break;
                }
                float tNow = matcher.sampleTimeForRemainingDistance(remaining);
                float tNext = Math.min(matcher.duration(), tNow + dt);
                stop.sample(tNow, pose, 0);
                float zNow = pose.get(PoseBuffer.TZ, 0, 0);
                stop.sample(tNext, pose, 0);
                float zNext = pose.get(PoseBuffer.TZ, 0, 0);
                charZ += (zNext - zNow);
            }

            float error = Math.abs(targetZ - charZ);
            assertTrue(error < 0.03f, "Haltefehler war " + error + " m bei Startdistanz " + initialRemaining);
        }
    }

    @Test
    void travelledAndRemainingDistanceQueriesAreConsistent() {
        SkeletonAsset skeleton = AnimationTestData.humanoid(false);
        ClipAsset stop = decelerationStopClip(skeleton, 61, 60f, 3.0f);
        DistanceMatcher matcher = new DistanceMatcher(skeleton, stop, "hips");

        for (int i = 0; i <= 10; i++) {
            float t = matcher.duration() * i / 10f;
            float travelled = matcher.travelledDistanceAt(t);
            float remaining = matcher.remainingDistanceAt(t);
            assertEquals(matcher.totalDistance(), travelled + remaining, 1e-4f);
            assertEquals(t, matcher.sampleTimeForRemainingDistance(remaining), 2e-3f);
            assertEquals(t, matcher.sampleTimeForTravelledDistance(travelled), 2e-3f);
        }
        assertEquals(0f, matcher.sampleTimeForRemainingDistance(99f));
        assertEquals(matcher.duration(), matcher.sampleTimeForRemainingDistance(-1f));
    }
}
