package de.swfdtf.physics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztests für {@link DistanceJoint} ({@code #3656}): Harmonischer Oszillator bestätigt Eigenfrequenz {@code f}
 * und Abklingrate innerhalb von 1 % Toleranz; reiner Seil-Modus ({@code minDistance = 0}) und starrer Stab.
 */
class DistanceJointTest {

    private static final double DT = 1.0 / 60.0;

    @Test
    void undampedSpringMatchesTheoreticalFrequencyAndPreservesAmplitude() {
        double freq = 1.0;
        double restLength = 2.0;
        double initialStretch = 0.5;
        PhysicsWorld world = new PhysicsWorld();
        world.setGravity(Vec3.ZERO);
        RigidBody anchor = world.createBody(new BoxShape(new Vec3(0.1, 0.1, 0.1)), 0.0, Vec3.ZERO, Quat.IDENTITY);
        RigidBody bob = world.createBody(new SphereShape(0.1), 1.0,
                new Vec3(restLength + initialStretch, 0.0, 0.0), Quat.IDENTITY);
        DistanceJoint spring = new DistanceJoint(anchor, bob, Vec3.ZERO, Vec3.ZERO, restLength);
        spring.setSpring(freq, 0.0);
        world.addJoint(spring);

        int steps = 360; // 6 s = 6 volle Perioden
        double[] x = new double[steps + 1];
        x[0] = initialStretch;
        double maxPeak = 0.0;
        double minPeak = Double.MAX_VALUE;
        for (int i = 1; i <= steps; i++) {
            world.step(DT);
            x[i] = bob.position().x() - restLength;
        }
        List<Double> crossings = positiveZeroCrossings(x, DT);
        List<Double> peaks = positivePeaks(x);
        assertTrue(crossings.size() >= 5, "expected >= 5 periods, got " + crossings.size());
        double measuredPeriod = (crossings.get(crossings.size() - 1) - crossings.get(0)) / (crossings.size() - 1);
        double measuredFreq = 1.0 / measuredPeriod;
        for (double p : peaks) {
            maxPeak = Math.max(maxPeak, p);
            minPeak = Math.min(minPeak, p);
        }
        System.out.printf("[#3656] ungedämpft f=%.2f Hz: gemessen=%.5f Hz, Peak-Bereich=[%.5f, %.5f]%n",
                freq, measuredFreq, minPeak, maxPeak);
        assertEquals(freq, measuredFreq, freq * 0.01);
        assertEquals(initialStretch, maxPeak, initialStretch * 0.01);
        assertEquals(initialStretch, minPeak, initialStretch * 0.01);
    }

    @Test
    void dampedSpringMatchesTheoreticalDampedFrequencyAndDecayRateWithinOnePercent() {
        verifyDampedOscillator(1.0, 0.1);
        verifyDampedOscillator(2.0, 0.15);
    }

    private static void verifyDampedOscillator(double freq, double zeta) {
        double restLength = 2.0;
        double initialStretch = 0.5;
        PhysicsWorld world = new PhysicsWorld();
        world.setGravity(Vec3.ZERO);
        RigidBody anchor = world.createBody(new BoxShape(new Vec3(0.1, 0.1, 0.1)), 0.0, Vec3.ZERO, Quat.IDENTITY);
        RigidBody bob = world.createBody(new SphereShape(0.1), 1.0,
                new Vec3(restLength + initialStretch, 0.0, 0.0), Quat.IDENTITY);
        DistanceJoint spring = new DistanceJoint(anchor, bob, Vec3.ZERO, Vec3.ZERO, restLength);
        spring.setSpring(freq, zeta);
        world.addJoint(spring);

        int steps = (int) Math.round(4.5 / freq / DT); // ~4 volle Perioden sauber eingeschlossen
        double[] x = new double[steps + 1];
        x[0] = initialStretch;
        for (int i = 1; i <= steps; i++) {
            world.step(DT);
            x[i] = bob.position().x() - restLength;
        }
        double omega = 2.0 * Math.PI * freq;
        double expectedFreqD = freq * Math.sqrt(1.0 - zeta * zeta);
        double expectedSigma = zeta * omega;

        List<Double> crossings = positiveZeroCrossings(x, DT);
        assertTrue(crossings.size() >= 3, "need >= 3 cycles, got " + crossings.size());
        double measuredPeriod = (crossings.get(crossings.size() - 1) - crossings.get(0)) / (crossings.size() - 1);
        double measuredFreqD = 1.0 / measuredPeriod;

        List<Double> peaks = positivePeaks(x);
        assertTrue(peaks.size() >= 3, "need >= 3 peaks, got " + peaks.size());
        double measuredSigma = Math.log(peaks.get(0) / peaks.get(peaks.size() - 1))
                / ((peaks.size() - 1) * measuredPeriod);

        System.out.printf("[#3656] gedämpft f=%.2f Hz, ζ=%.2f: fd=%.5f (soll %.5f), σ=%.5f (soll %.5f)%n",
                freq, zeta, measuredFreqD, expectedFreqD, measuredSigma, expectedSigma);
        assertEquals(expectedFreqD, measuredFreqD, expectedFreqD * 0.01);
        assertEquals(expectedSigma, measuredSigma, expectedSigma * 0.01);
    }

    @Test
    void stiffAndOverdampedSpringRemainsStableAndConverges() {
        PhysicsWorld world = new PhysicsWorld();
        world.setGravity(Vec3.ZERO);
        RigidBody anchor = world.createBody(new BoxShape(new Vec3(0.1, 0.1, 0.1)), 0.0, Vec3.ZERO, Quat.IDENTITY);
        RigidBody bob = world.createBody(new SphereShape(0.1), 1.0, new Vec3(2.8, 0.0, 0.0), Quat.IDENTITY);
        DistanceJoint spring = new DistanceJoint(anchor, bob, Vec3.ZERO, Vec3.ZERO, 2.0);
        spring.setSpring(20.0, 2.0);
        world.addJoint(spring);
        for (int i = 0; i < 240; i++) {
            world.step(DT);
            assertTrue(bob.position().isFinite());
        }
        assertEquals(2.0, spring.currentDistance(), 1e-2);
    }

    @Test
    void ropeModeAllowsSlackAndEnforcesMaximumLength() {
        PhysicsWorld world = new PhysicsWorld();
        RigidBody anchor = world.createBody(new BoxShape(new Vec3(0.1, 0.1, 0.1)), 0.0, Vec3.ZERO, Quat.IDENTITY);
        RigidBody weight = world.createBody(new SphereShape(0.1), 2.0, new Vec3(0.0, -0.5, 0.0), Quat.IDENTITY);
        DistanceJoint rope = new DistanceJoint(anchor, weight, Vec3.ZERO, Vec3.ZERO, 2.0);
        rope.setRopeMode(2.0);
        world.addJoint(rope);
        assertEquals(0.0, rope.minDistance(), 0.0);
        assertEquals(2.0, rope.maxDistance(), 0.0);

        // Zunächst frei fallend (Seil schlaff), dann gestrafft bei 2,0 m.
        for (int i = 0; i < 20; i++) {
            world.step(DT);
        }
        assertTrue(weight.position().y() < -0.9, "slack rope must not hold weight up early");
        double maxDist = 0.0;
        for (int i = 0; i < 180; i++) {
            world.step(DT);
            maxDist = Math.max(maxDist, rope.currentDistance());
        }
        assertTrue(maxDist <= 2.002, "rope stretched beyond maxLength: " + maxDist);
        assertEquals(2.0, rope.currentDistance(), 2e-3);
    }

    @Test
    void snapshotAndRestorePreserveDistanceJointState() {
        PhysicsWorld world = new PhysicsWorld();
        world.setGravity(Vec3.ZERO);
        RigidBody anchor = world.createBody(new BoxShape(new Vec3(0.1, 0.1, 0.1)), 0.0, Vec3.ZERO, Quat.IDENTITY);
        RigidBody bob = world.createBody(new SphereShape(0.1), 1.0, new Vec3(2.5, 0.0, 0.0), Quat.IDENTITY);
        DistanceJoint spring = new DistanceJoint(anchor, bob, Vec3.ZERO, Vec3.ZERO, 2.0);
        spring.setSpring(1.0, 0.1);
        world.addJoint(spring);
        for (int i = 0; i < 25; i++) {
            world.step(DT);
        }
        ByteBuffer snap = world.snapshot();
        for (int i = 0; i < 40; i++) {
            world.step(DT);
        }
        Vec3 expected = bob.position();
        world.restore(snap);
        for (int i = 0; i < 40; i++) {
            world.step(DT);
        }
        assertEquals(Double.doubleToRawLongBits(expected.x()), Double.doubleToRawLongBits(bob.position().x()));
        assertEquals(Double.doubleToRawLongBits(expected.y()), Double.doubleToRawLongBits(bob.position().y()));
    }

    private static List<Double> positiveZeroCrossings(double[] x, double dt) {
        List<Double> out = new ArrayList<>();
        for (int i = 1; i < x.length; i++) {
            if (x[i - 1] < 0.0 && x[i] >= 0.0) {
                double frac = -x[i - 1] / (x[i] - x[i - 1]);
                out.add((i - 1 + frac) * dt);
            }
        }
        return out;
    }

    private static List<Double> positivePeaks(double[] x) {
        List<Double> out = new ArrayList<>();
        for (int i = 1; i < x.length - 1; i++) {
            if (x[i] > 0.0 && x[i] >= x[i - 1] && x[i] > x[i + 1]) {
                // Parabolische Interpolation um das Maximum.
                double denom = x[i - 1] - 2.0 * x[i] + x[i + 1];
                double peak = denom < 0.0
                        ? x[i] - 0.125 * (x[i - 1] - x[i + 1]) * (x[i - 1] - x[i + 1]) / denom
                        : x[i];
                out.add(peak);
            }
        }
        return out;
    }
}
