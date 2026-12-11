package de.swfdtf.graphics;

import de.swfdtf.math.Vec3;
import de.swfdtf.physics.CharacterController;
import de.swfdtf.physics.PhysicsWorld;
import de.swfdtf.physics.SceneQuery;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Tests für {@link RootMotionExtractor} ({@code #4831}). */
@Timeout(60)
class RootMotionExtractorTest {

    private static final int F = PoseBuffer.FLOATS_PER_BONE;
    private static final int FRAMES = 61;
    private static final double RADIUS = 3.0;

    private final SkeletonAsset skeleton = new SkeletonAsset("rm", new String[] {"root"}, new int[] {-1},
            new float[] {0, 0, 0, 0, 0, 0, 1, 1, 1, 1}, null);

    /** Ein Sekunde Gehen: 1,7 m entlang Z mit ungleichmäßigem Tempo, seitliches Pendeln und Wippen. */
    private ClipAsset straight() {
        float[] s = new float[FRAMES * F];
        for (int f = 0; f < FRAMES; f++) {
            double u = f / (double) (FRAMES - 1);
            s[f * F] = (float) (0.05 * Math.sin(2 * Math.PI * u));
            s[f * F + 1] = (float) (1.0 + 0.04 * Math.sin(4 * Math.PI * u));
            s[f * F + 2] = (float) (0.3 + 1.7 * u + 0.1 * Math.sin(4 * Math.PI * u));
            s[f * F + 6] = 1f;
            s[f * F + 7] = 1f;
            s[f * F + 8] = 1f;
            s[f * F + 9] = 1f;
        }
        return new ClipAsset("walk", 1, FRAMES, 60f, s);
    }

    /** Eine Sekunde Viertelkreis (Radius 3 m) mit passendem Yaw. */
    private ClipAsset turning() {
        float[] s = new float[FRAMES * F];
        for (int f = 0; f < FRAMES; f++) {
            double a = Math.PI / 2 * f / (FRAMES - 1);
            s[f * F] = (float) (RADIUS * (1 - Math.cos(a)));
            s[f * F + 2] = (float) (RADIUS * Math.sin(a));
            s[f * F + 4] = (float) Math.sin(a / 2);
            s[f * F + 6] = (float) Math.cos(a / 2);
            s[f * F + 7] = 1f;
            s[f * F + 8] = 1f;
            s[f * F + 9] = 1f;
        }
        return new ClipAsset("turn", 1, FRAMES, 60f, s);
    }

    /** Spielt den Clip mit unregelmäßigen Zeitschritten ab; liefert {@code x, z, yaw}. */
    private static double[] play(RootMotionExtractor extractor, double seconds, double startYaw,
                                 RootMotionExtractor.Target extra) {
        double[] state = {0, 0, startYaw};
        SplittableRandom r = new SplittableRandom(5);
        double t = 0;
        for (int i = 0; i < 100_000 && t < seconds; i++) {
            double next = Math.min(seconds, t + 0.001 + 0.04 * r.nextDouble());
            RootMotionExtractor.apply(extractor.extract(t, next), state[2], (dx, dy, dz, dyaw) -> {
                state[0] += dx;
                state[1] += dz;
                state[2] += dyaw;
                extra.applyRootMotion(dx, dy, dz, dyaw);
            });
            t = next;
        }
        return state;
    }

    @Test
    void characterWalksExactlyTheDistanceContainedInTheClip() {
        RootMotionExtractor extractor = new RootMotionExtractor(skeleton, straight(), 0, false);
        double[] end = play(extractor, 25.0, 0.0, (dx, dy, dz, dyaw) -> {
        });
        assertEquals(25 * 1.7, end[1], 1e-3);
        assertEquals(0.0, end[0], 1e-3);
        // gedrehter Start: dieselbe Distanz in Blickrichtung
        double[] turned = play(extractor, 25.0, Math.PI / 2, (dx, dy, dz, dyaw) -> {
        });
        assertEquals(25 * 1.7, turned[0], 1e-3);
        assertEquals(0.0, turned[1], 1e-3);
    }

    @Test
    void yawingClipFollowsTheAnalyticCircle() {
        RootMotionExtractor extractor = new RootMotionExtractor(skeleton, turning(), 0, false);
        double[] threeQuarters = play(extractor, 3.0, 0.0, (dx, dy, dz, dyaw) -> {
        });
        assertEquals(RADIUS, threeQuarters[0], 1e-3);
        assertEquals(-RADIUS, threeQuarters[1], 1e-3);
        assertEquals(1.5 * Math.PI, threeQuarters[2], 1e-4);
        double[] tenLaps = play(extractor, 40.0, 0.0, (dx, dy, dz, dyaw) -> {
        });
        assertEquals(0.0, tenLaps[0], 1e-3);
        assertEquals(0.0, tenLaps[1], 1e-3);
        RootMotionExtractor.Delta oneStep = extractor.extract(0.0, 2.0);
        assertEquals(2 * RADIUS, oneStep.dx(), 1e-3);
        assertEquals(Math.PI, oneStep.dyaw(), 1e-5);
    }

    @Test
    void motionDrivesThePhysicsCharacterController() {
        CharacterController controller = new CharacterController(new SceneQuery(new PhysicsWorld()), 0.3, 1.8,
                new Vec3(0, 5, 0));
        RootMotionExtractor extractor = new RootMotionExtractor(skeleton, straight(), 0, false);
        play(extractor, 10.0, 0.0, (dx, dy, dz, dyaw) -> controller.move(new Vec3(dx, dy, dz)));
        assertEquals(17.0, controller.position().z(), 1e-3);
        assertEquals(5.0, controller.position().y(), 1e-9);
    }

    @Test
    void stripRemovesExtractedMotionFromThePose() {
        ClipAsset clip = turning();
        RootMotionExtractor extractor = new RootMotionExtractor(skeleton, clip, 0, false);
        PoseBuffer pose = new PoseBuffer(skeleton, 1);
        clip.sample(0.8f, pose, 0);
        extractor.strip(pose, 0);
        assertEquals(0f, pose.get(PoseBuffer.TX, 0, 0), 0f);
        assertEquals(0f, pose.get(PoseBuffer.TZ, 0, 0), 0f);
        assertEquals(0f, pose.get(PoseBuffer.QY, 0, 0), 1e-6f);
        assertEquals(1f, pose.get(PoseBuffer.QW, 0, 0), 1e-6f);
    }
}
