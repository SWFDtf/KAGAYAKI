package de.swfdtf.graphics;

import de.swfdtf.core.JobSystem;
import de.swfdtf.math.Vec3;

import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class Ch04A5ClothRibbonTest {

    private static final ClothCape3D.WindField WIND =
            (x, y, z, t) -> new Vec3(Math.sin(3 * t + y * 4), 0, -6 - 4 * Math.sin(5 * t + x * 7));

    private static ClothCape3D cape() {
        return new ClothCape3D(20, 25, 1.0, 1.4, new Vec3(0, 1.5, -0.3));
    }

    private static ClothCape3D.Capsule back(int frame) {
        double z = frame < 100 ? 0 : -0.5 * Math.sin((frame - 100) * 0.08);
        double x = frame == 250 ? 0.6 : 0;
        return new ClothCape3D.Capsule(new Vec3(x, 0.3, z), new Vec3(x, 1.3, z), 0.22);
    }

    private static double axisDistance(Vec3 p, ClothCape3D.Capsule c) {
        Vec3 ab = c.b().sub(c.a());
        double t = Math.max(0, Math.min(1, p.sub(c.a()).dot(ab) / ab.lengthSquared()));
        return p.sub(c.a().addScaled(ab, t)).length();
    }

    @Test
    void capeNeverPenetratesCapsuleIncludingTriangleInteriors() {
        ClothCape3D cloth = cape();
        assertTrue(cloth.vertexCount() == 500);
        double worst = Double.MAX_VALUE;
        try (JobSystem jobs = new JobSystem(2)) {
            for (int frame = 0; frame < 400; frame++) {
                ClothCape3D.Capsule capsule = back(frame);
                cloth.stepAsync(1.0 / 60, capsule, WIND, jobs).join();
                for (int r = 0; r < 24; r++) {
                    for (int c = 0; c < 19; c++) {
                        worst = Math.min(worst, triangle(cloth.vertex(c, r), cloth.vertex(c + 1, r),
                                cloth.vertex(c + 1, r + 1), capsule));
                        worst = Math.min(worst, triangle(cloth.vertex(c, r), cloth.vertex(c + 1, r + 1),
                                cloth.vertex(c, r + 1), capsule));
                    }
                }
            }
        }
        assertTrue(worst >= 0.22, "kleinster Abstand zur Achse: " + worst);
    }

    private static double triangle(Vec3 a, Vec3 b, Vec3 c, ClothCape3D.Capsule capsule) {
        double min = Double.MAX_VALUE;
        for (int i = 0; i <= 4; i++) {
            for (int j = 0; i + j <= 4; j++) {
                Vec3 p = a.scale(i / 4.0).add(b.scale(j / 4.0)).add(c.scale((4 - i - j) / 4.0));
                min = Math.min(min, axisDistance(p, capsule));
            }
        }
        return min;
    }

    @Test
    void capeStepTakesUnderPointFourMilliseconds() {
        int cores = Runtime.getRuntime().availableProcessors();
        assumeTrue(cores >= 8 && ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage() < cores * 0.75);
        ClothCape3D cloth = cape();
        ClothCape3D.Capsule capsule = back(0);
        for (int i = 0; i < 3000; i++) {
            cloth.step(1.0 / 60, capsule, WIND);
        }
        long[] nanos = new long[301];
        for (int i = 0; i < nanos.length; i++) {
            long start = System.nanoTime();
            cloth.step(1.0 / 60, capsule, WIND);
            nanos[i] = System.nanoTime() - start;
        }
        Arrays.sort(nanos);
        assertTrue(nanos[150] < 400_000, "Median ns: " + nanos[150]);
    }

    private static double maxBend(List<Vec3> line) {
        double max = 0;
        for (int i = 2; i < line.size(); i++) {
            Vec3 a = line.get(i - 1).sub(line.get(i - 2)).normalize();
            Vec3 b = line.get(i).sub(line.get(i - 1)).normalize();
            max = Math.max(max, Math.toDegrees(Math.acos(Math.min(1, a.dot(b)))));
        }
        return max;
    }

    @Test
    void sparseHalfTurnSwingBecomesRoundBandOnBothEdges() {
        RibbonTrail3D trail = new RibbonTrail3D(16, 8);
        for (int i = 0; i <= 4; i++) {
            double a = Math.PI * i / 4;
            trail.add(new Vec3(Math.cos(a), Math.sin(a), 0));
        }
        for (List<RibbonTrail3D.Section> band : List.of(
                trail.buildFixedNormal(Vec3.UNIT_Z, 0.6, p -> p, 1, 0),
                trail.buildCameraFacing(new Vec3(0, 0, 5), 0.6, p -> 1, 1, 0.25))) {
            double bendLeft = maxBend(band.stream().map(RibbonTrail3D.Section::left).toList());
            double bendRight = maxBend(band.stream().map(RibbonTrail3D.Section::right).toList());
            assertTrue(bendLeft < 12 && bendRight < 12, "Knick " + bendLeft + " / " + bendRight);
        }
        List<RibbonTrail3D.Section> tapered = trail.buildFixedNormal(Vec3.UNIT_Z, 0.6, p -> p, 1, 0.5);
        assertTrue(tapered.get(0).left().sub(tapered.get(0).right()).length() < 1e-9);
        assertTrue(Math.abs(tapered.get(0).u() + 0.5) < 1e-9);
    }
}
