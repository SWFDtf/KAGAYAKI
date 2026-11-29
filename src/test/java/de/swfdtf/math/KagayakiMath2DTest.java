package de.swfdtf.math;

import de.swfdtf.math.KagayakiMath2D.Kinematic2D;
import de.swfdtf.math.KagayakiMath2D.Mat3x2;
import de.swfdtf.math.KagayakiMath2D.Rotor2D;
import de.swfdtf.math.KagayakiMath2D.Vec2;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Akzeptanztest für {@code #1027}: deterministische, allokationsfreie 2D-Mathematikschicht.
 *
 * <p>Der Golden-Hash wurde auf macOS ARM64 (Apple Silicon) ermittelt; auf Linux x64 muss derselbe Test dasselbe
 * Bitmuster liefern (fester Wert, schlägt sonst fehl). Zusätzlich wird die Unabhängigkeit von der JIT-Stufe in
 * getrennten JVM-Prozessen ({@code -Xint}, C1-only, {@code -Xcomp}) geprüft.</p>
 */
class KagayakiMath2DTest {

    private static final int STEPS = 10_000;
    /** Referenz-Hash über 10.000 Schritte (ermittelt auf macOS ARM64; Linux x64 muss identisch sein). */
    private static final long GOLDEN_HASH = 0x43e38b40c733188cL;

    /** Wiederverwendeter Simulationszustand (keine Allokation in der Schleife). */
    static final class Scenario {
        private final Kinematic2D body = new Kinematic2D();
        private final Vec2 accel = new Vec2();
        private final Vec2 scale = new Vec2(1.5, 0.75);
        private final Vec2 p0 = new Vec2(0.0, 0.0);
        private final Vec2 p1 = new Vec2(0.3, 1.7);
        private final Vec2 p2 = new Vec2(2.2, -0.4);
        private final Vec2 p3 = new Vec2(3.0, 1.0);
        private final Vec2 curve = new Vec2();
        private final Vec2 spline = new Vec2();
        private final Vec2 world = new Vec2();
        private final Vec2 back = new Vec2();
        private final Mat3x2 model = new Mat3x2();
        private final Mat3x2 inverse = new Mat3x2();
        private final Mat3x2 product = new Mat3x2();
        private final Rotor2D target = new Rotor2D().setAngle(2.5);
        private final Rotor2D blend = new Rotor2D();

        Scenario() {
            body.linearDamping = 0.05;
            body.velocity.set(1.0, 4.0);
            body.angularVelocity = 0.7;
        }

        long run(int steps) {
            long h = KagayakiMath2D.hashSeed();
            double dt = 1.0 / 120.0;
            for (int i = 0; i < steps; i++) {
                double t = (i % 1000) / 1000.0;
                accel.set(3.0 * KagayakiMath2D.sin(i * 0.01),
                        -9.81 + KagayakiMath2D.catmullRom(0.0, 1.0, -1.0, 0.5, t));
                body.step(accel, 0.25 * KagayakiMath2D.cos(i * 0.003), dt);
                KagayakiMath2D.cubicBezier(p0, p1, p2, p3, t, curve);
                KagayakiMath2D.catmullRom(p0, p1, p2, p3, t, spline);
                model.setTrs(body.position, body.rotation, scale);
                inverse.invert(model);
                product.mul(model, inverse);
                model.transformPoint(curve, world);
                inverse.transformPoint(world, back);
                blend.nlerp(body.rotation, target, t);
                h = KagayakiMath2D.hash(h, body.position);
                h = KagayakiMath2D.hash(h, body.velocity);
                h = KagayakiMath2D.hash(h, body.rotation.angle());
                h = KagayakiMath2D.hash(h, world);
                h = KagayakiMath2D.hash(h, back);
                h = KagayakiMath2D.hash(h, spline);
                h = KagayakiMath2D.hash(h, product.m01 + product.tx);
                h = KagayakiMath2D.hash(h, blend.angle());
                h = KagayakiMath2D.hash(h, KagayakiMath2D.hermite(0.0, 1.0, 1.0, 0.0, t)
                        + KagayakiMath2D.cubicBezierDerivative(0.0, 0.2, 0.8, 1.0, t));
            }
            return h;
        }
    }

    /**
     * Einstiegspunkt für den Prozess-Vergleich.
     *
     * @param args ignoriert
     */
    public static void main(String[] args) {
        System.out.println(Long.toHexString(new Scenario().run(STEPS)));
    }

    @Test
    void crossPlatformHashOverTenThousandStepsIsBitIdentical() {
        long h = new Scenario().run(STEPS);
        assertEquals(Long.toHexString(GOLDEN_HASH), Long.toHexString(h));
        assertEquals(h, new Scenario().run(STEPS), "wiederholbar im selben Prozess");
    }

    @Test
    void hashIsIndependentOfJitTierInSeparateJvmProcesses() throws IOException, InterruptedException {
        String expected = Long.toHexString(new Scenario().run(STEPS));
        for (List<String> flags : List.of(List.of("-Xint"), List.of("-XX:TieredStopAtLevel=1"),
                List.of("-XX:-TieredCompilation", "-Xcomp"))) {
            assertEquals(expected, runInChildJvm(flags), "JVM-Flags " + flags);
        }
    }

    private static String runInChildJvm(List<String> flags) throws IOException, InterruptedException {
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        List<String> command = new java.util.ArrayList<>();
        command.add(java);
        command.addAll(flags);
        command.add("-cp");
        command.add(System.getProperty("java.class.path"));
        command.add(KagayakiMath2DTest.class.getName());
        Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
        String out = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
        assertTrue(process.waitFor(120, TimeUnit.SECONDS), "Kindprozess beendet");
        assertEquals(0, process.exitValue(), out);
        String[] lines = out.split("\\R");
        return lines[lines.length - 1].trim();
    }

    @Test
    void kernelsDoNotAllocateInSteadyState() {
        java.lang.management.ThreadMXBean bean = ManagementFactory.getThreadMXBean();
        assumeTrue(bean instanceof com.sun.management.ThreadMXBean, "HotSpot-Allokationszähler nötig");
        com.sun.management.ThreadMXBean hotspot = (com.sun.management.ThreadMXBean) bean;
        assumeTrue(hotspot.isThreadAllocatedMemorySupported());
        hotspot.setThreadAllocatedMemoryEnabled(true);
        Scenario scenario = new Scenario();
        scenario.run(STEPS);
        long id = Thread.currentThread().threadId();
        long before = hotspot.getThreadAllocatedBytes(id);
        long h = scenario.run(STEPS);
        long allocated = hotspot.getThreadAllocatedBytes(id) - before;
        assertTrue(allocated < 1024, "Allokiert in 10.000 Schritten: " + allocated + " Bytes (Hash " + h + ")");
    }

    @Test
    void geometricIdentitiesHold() {
        Vec2 v = new Rotor2D().setAngle(Math.PI / 2.0).rotate(new Vec2(1.0, 0.0), new Vec2());
        assertEquals(0.0, v.x, 1e-15);
        assertEquals(1.0, v.y, 1e-15);

        Rotor2D a = new Rotor2D().setAngle(0.4);
        Rotor2D b = new Rotor2D().setAngle(0.9);
        assertEquals(1.3, new Rotor2D().mul(a, b).angle(), 1e-12);
        assertEquals(0.65, new Rotor2D().nlerp(a, b, 0.5).angle(), 1e-12);

        Mat3x2 m = new Mat3x2().setTrs(new Vec2(3.0, -2.0), new Rotor2D().setAngle(0.7), new Vec2(2.0, 0.5));
        Mat3x2 inv = new Mat3x2();
        assertTrue(inv.invert(m));
        Mat3x2 id = new Mat3x2().mul(m, inv);
        assertEquals(1.0, id.m00, 1e-12);
        assertEquals(0.0, id.m01, 1e-12);
        assertEquals(0.0, id.tx, 1e-12);
        assertEquals(1.0, id.m11, 1e-12);
        assertTrue(!new Mat3x2().set(1, 2, 2, 4, 0, 0).invert(new Mat3x2().set(1, 2, 2, 4, 0, 0)));

        Vec2 p0 = new Vec2(0, 0);
        Vec2 p1 = new Vec2(1, 2);
        Vec2 p2 = new Vec2(3, 2);
        Vec2 p3 = new Vec2(4, 0);
        Vec2 out = new Vec2();
        assertEquals(0.0, KagayakiMath2D.cubicBezier(p0, p1, p2, p3, 0.0, out).x);
        assertEquals(4.0, KagayakiMath2D.cubicBezier(p0, p1, p2, p3, 1.0, out).x);
        assertEquals(1.0, KagayakiMath2D.catmullRom(p0, p1, p2, p3, 0.0, out).x);
        assertEquals(3.0, KagayakiMath2D.catmullRom(p0, p1, p2, p3, 1.0, out).x);
        assertEquals(1.5, KagayakiMath2D.quadraticBezier(p0, p1, new Vec2(4, 0), 0.5, out).x);
        assertEquals(0.5, KagayakiMath2D.hermite(0.0, 0.0, 1.0, 0.0, 0.5));
        assertEquals(5.0, new Vec2(3, 4).length());
        for (int i = -2000; i <= 2000; i++) {
            double x = i * 0.0137;
            assertEquals(StrictMath.sin(x), KagayakiMath2D.sin(x), 4e-16, "sin " + x);
            assertEquals(StrictMath.cos(x), KagayakiMath2D.cos(x), 4e-16, "cos " + x);
            assertEquals(StrictMath.atan2(x, 0.7), KagayakiMath2D.atan2(x, 0.7), 4e-16, "atan2 " + x);
            assertEquals(StrictMath.atan2(-0.3, x), KagayakiMath2D.atan2(-0.3, x), 4e-16, "atan2 x " + x);
        }
        assertEquals(-2.0, new Vec2(1, 0).cross(new Vec2(0, -2)));
    }
}
