package de.swfdtf.core;

import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztests für die 6-DoF-IMU-Sensorfusion ({@code #2426}). */
class ImuFusionEstimatorTest {

    private static final float RATE_HZ = 200.0f;
    private static final float DT = 1.0f / RATE_HZ;
    private static final Vector3f GYRO_BIAS = new Vector3f(0.02f, -0.015f, 0.012f);
    private static final float GYRO_NOISE = 0.002f;
    private static final float ACCEL_NOISE = 0.003f;
    private static final Vector3f UP = new Vector3f(0, 0, 1);
    /** Einschwingphase der Initialisierung aus einem einzelnen verrauschten Beschleunigungs-Sample (0,5 s). */
    private static final int SETTLE_SAMPLES = (int) (0.5f * RATE_HZ);

    /** Simulierte IMU mit Bias und weißem Rauschen. */
    private static final class SimImu {
        final Quaternionf truth = new Quaternionf();
        final Random rnd = new Random(2426);

        void sample(ImuFusionEstimator est, float wx, float wy, float wz) {
            Vector3f a = truth.transformInverse(UP, new Vector3f());
            est.update(wx + GYRO_BIAS.x + noise(GYRO_NOISE), wy + GYRO_BIAS.y + noise(GYRO_NOISE),
                    wz + GYRO_BIAS.z + noise(GYRO_NOISE), a.x + noise(ACCEL_NOISE), a.y + noise(ACCEL_NOISE),
                    a.z + noise(ACCEL_NOISE), DT);
        }

        /** Dreht die Wahrheit im Sensorrahmen und liefert die passende Gyro-Messung. */
        void rotate(ImuFusionEstimator est, float wx, float wy, float wz) {
            truth.mul(new Quaternionf().rotateXYZ(wx * DT, wy * DT, wz * DT)).normalize();
            sample(est, wx, wy, wz);
        }

        float noise(float sigma) {
            return (float) (rnd.nextGaussian() * sigma);
        }
    }

    private static float error(ImuFusionEstimator est, Quaternionf truth) {
        return ImuFusionEstimator.angleBetweenDeg(est.worldOrientation(new Quaternionf()), truth);
    }

    @Test
    void stationaryDriftStaysBelowPointThreeDegreesOverSixtySeconds() {
        SimImu imu = new SimImu();
        imu.truth.rotationTo(new Vector3f(0.3f, -0.2f, 0.93f).normalize(), UP);
        ImuFusionEstimator est = new ImuFusionEstimator();
        float maxError = 0.0f;
        int samples = (int) (60 * RATE_HZ);
        for (int i = 0; i < samples; i++) {
            imu.sample(est, 0, 0, 0);
            if (i >= SETTLE_SAMPLES) {
                maxError = Math.max(maxError, error(est, imu.truth));
            }
        }
        assertTrue(maxError < 0.3f, "stationäre Drift über 60 s: " + maxError + "°");
        assertTrue(est.isStationary());
        Vector3f bias = est.gyroBias(new Vector3f());
        assertEquals(GYRO_BIAS.x, bias.x, 0.002f);
        assertEquals(GYRO_BIAS.y, bias.y, 0.002f);
        assertEquals(GYRO_BIAS.z, bias.z, 0.002f);
    }

    @Test
    void ninetyDegreeTiltIsTrackedWithinOneDegreeAfterHundredFiftyMilliseconds() {
        SimImu imu = new SimImu();
        ImuFusionEstimator est = new ImuFusionEstimator();
        for (int i = 0; i < 2 * RATE_HZ; i++) {
            imu.sample(est, 0, 0, 0);
        }
        int tiltSamples = (int) (0.25f * RATE_HZ);
        float rate = (float) Math.toRadians(90.0) / (tiltSamples * DT);
        for (int i = 0; i < tiltSamples; i++) {
            imu.rotate(est, rate, 0, 0);
        }
        assertEquals(90.0f, ImuFusionEstimator.angleBetweenDeg(imu.truth, new Quaternionf()), 0.01f);
        float settleMax = 0.0f;
        for (int i = 0; i < RATE_HZ; i++) {
            imu.sample(est, 0, 0, 0);
            if (i >= 0.15f * RATE_HZ) {
                settleMax = Math.max(settleMax, error(est, imu.truth));
            }
        }
        assertTrue(settleMax < 1.0f, "Fehler nach 150 ms: " + settleMax + "°");
    }

    @Test
    void ninetyDegreeMisalignmentConvergesBelowOneDegreeWithinHundredFiftyMilliseconds() {
        SimImu imu = new SimImu();
        imu.truth.rotationX((float) Math.toRadians(90.0));
        ImuFusionEstimator est = new ImuFusionEstimator();
        for (int i = 0; i < RATE_HZ; i++) {
            imu.sample(est, 0, 0, 0);
        }
        est.reset(new Quaternionf());
        assertEquals(90.0f, error(est, imu.truth), 0.5f);
        int convergedAt = -1;
        for (int i = 0; i < RATE_HZ; i++) {
            imu.sample(est, 0, 0, 0);
            float e = error(est, imu.truth);
            if (e < 1.0f && convergedAt < 0) {
                convergedAt = i + 1;
            } else if (e >= 1.0f) {
                convergedAt = -1;
            }
        }
        assertTrue(convergedAt > 0, "keine Konvergenz");
        float ms = convergedAt * DT * 1000.0f;
        assertTrue(ms <= 150.0f, "Konvergenz nach " + ms + " ms");
    }

    @Test
    void playerSpaceIsRelativeToRecenteredHeading() {
        SimImu imu = new SimImu();
        ImuFusionEstimator est = new ImuFusionEstimator();
        assertFalse(est.isInitialized());
        for (int i = 0; i < RATE_HZ; i++) {
            imu.sample(est, 0, 0, 0);
        }
        float yawRate = (float) Math.toRadians(40.0);
        for (int i = 0; i < RATE_HZ; i++) {
            imu.rotate(est, 0, 0, yawRate);
        }
        assertEquals(40.0f, (float) Math.toDegrees(est.yawRadians()), 1.0f);
        est.recenter();
        Quaternionf player = est.playerOrientation(new Quaternionf());
        assertTrue(ImuFusionEstimator.angleBetweenDeg(player, new Quaternionf()) < 0.5f);
        for (int i = 0; i < RATE_HZ / 4; i++) {
            imu.rotate(est, 0, 0, yawRate);
        }
        player = est.playerOrientation(new Quaternionf());
        assertEquals(10.0f, ImuFusionEstimator.angleBetweenDeg(player, new Quaternionf()), 0.5f);
        assertEquals(50.0f, (float) Math.toDegrees(est.yawRadians()), 1.0f);
    }
}
