package de.swfdtf.graphics;

import de.swfdtf.graphics.ScreenSpaceReflections.Camera;
import de.swfdtf.graphics.ScreenSpaceReflections.Hit;
import de.swfdtf.graphics.ScreenSpaceReflections.Ray;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1638}: Nasse Steinböden reflektieren 3D-Laternen und 2.5D-Charakter-Billboards ohne
 * Treppenstufen-Artefakte; bei Verdeckung oder Bildrand wird weich auf die lokale IBL-Probe umgeblendet.
 */
class ScreenSpaceReflectionsTest {

    static final int W = 640;
    static final int H = 360;
    static final double FLOOR_Y = -1.6;
    static final double POLE_Z = -6.0;
    static final double CHAR_Z = -4.0;
    static final Camera CAM = new Camera(W, H, Math.tan(Math.toRadians(30.0)), 0.1);

    /** Laterne: schmale Wand bei z = −6 (x ±0,1, y bis 1,4). */
    static boolean pole(double x, double y) {
        return Math.abs(x) <= 0.1 && y >= FLOOR_Y && y <= 1.4;
    }

    /** 2.5D-Charakter-Billboard bei z = −4. */
    static boolean character(double x, double y) {
        return x >= 0.8 && x <= 1.4 && y >= FLOOR_Y && y <= 0.2;
    }

    /** Lineare Tiefe je Pixel: Boden, Laterne, Charakter; Himmel = 1000. */
    static float[] depthBuffer() {
        float[] depth = new float[W * H];
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                Vec3 d = CAM.unproject(x + 0.5, y + 0.5, 1.0);
                double t = 1000.0;
                if (d.y() < 0.0) {
                    t = Math.min(t, FLOOR_Y / d.y());
                }
                if (pole(d.x() * -POLE_Z, d.y() * -POLE_Z)) {
                    t = Math.min(t, -POLE_Z);
                }
                if (character(d.x() * -CHAR_Z, d.y() * -CHAR_Z)) {
                    t = Math.min(t, -CHAR_Z);
                }
                depth[y * W + x] = (float) t;
            }
        }
        return depth;
    }

    static HiZPyramid nearestPyramid(float[] depth) {
        return HiZPyramid.build(depth, W, H, HiZPyramid.Convention.REVERSED_Z);
    }

    /** Analytische Referenz: Reflexionsstrahl vom Bodenpunkt gegen die beiden Wände; {@code null} = kein Treffer. */
    static double[] analytic(Vec3 origin, Vec3 dir) {
        double best = Double.MAX_VALUE;
        Vec3 hit = null;
        double[] planes = {POLE_Z, CHAR_Z};
        for (int i = 0; i < planes.length; i++) {
            double t = (planes[i] - origin.z()) / dir.z();
            if (t <= 0.0 || t >= best) {
                continue;
            }
            Vec3 q = origin.addScaled(dir, t);
            boolean inside = i == 0 ? pole(q.x(), q.y()) : character(q.x(), q.y());
            if (inside) {
                best = t;
                hit = q;
            }
        }
        if (hit == null) {
            return null;
        }
        double[] p = CAM.project(hit);
        return new double[]{p[0], p[1], best};
    }

    /** Abstand eines Treffers zum Silhouettenrand der getroffenen Fläche in Pixeln (Näherung über 1-px-Nachbarn). */
    static boolean nearSilhouette(Vec3 hit, double px) {
        double unit = Math.abs(hit.z()) * 2.0 * CAM.tanHalfY() / H * px;
        boolean isPole = Math.abs(hit.z() - POLE_Z) < 1e-6;
        boolean base = Math.abs(hit.y() - FLOOR_Y) < unit;
        if (isPole) {
            return base || Math.abs(Math.abs(hit.x()) - 0.1) < unit || Math.abs(hit.y() - 1.4) < unit;
        }
        return base || Math.abs(hit.x() - 0.8) < unit || Math.abs(hit.x() - 1.4) < unit
                || Math.abs(hit.y() - 0.2) < unit;
    }

    /** Naiver Marsch mit fester Schrittweite (Kontrollmessung für die Treppenstufen). */
    static Hit naive(float[] depth, Ray ray, double stride, double thickness) {
        double dx = ray.x1() - ray.x0();
        double dy = ray.y1() - ray.y0();
        double dk = ray.k1() - ray.k0();
        double len = Math.hypot(dx, dy);
        for (double d = ScreenSpaceReflections.START_OFFSET_PX; d < len; d += stride) {
            double s = d / len;
            double x = ray.x0() + dx * s;
            double y = ray.y0() + dy * s;
            int ix = (int) x;
            int iy = (int) y;
            double z = 1.0 / (ray.k0() + dk * s);
            double zs = depth[iy * W + ix];
            if (z >= zs && z - zs <= thickness) {
                return new Hit(true, x, y, z, s, 0);
            }
        }
        return new Hit(false, 0, 0, 0, 0, 0);
    }

    @Test
    void floorReflectsLanternAndCharacterBillboardWithoutStairSteps() {
        float[] depth = depthBuffer();
        HiZPyramid pyr = nearestPyramid(depth);
        int interior = 0;
        int interiorHits = 0;
        int missedInterior = 0;
        int falseHits = 0;
        int edgeCount = 0;
        double sumSq = 0.0;
        double maxInterior = 0.0;
        double maxEdge = 0.0;
        double naiveSumSq = 0.0;
        int naiveCount = 0;
        long hizSteps = 0;
        int traced = 0;
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                Vec3 d0 = CAM.unproject(x + 0.5, y + 0.5, 1.0);
                if (d0.y() >= 0.0 || depth[y * W + x] != (float) (FLOOR_Y / d0.y())) {
                    continue;
                }
                Vec3 o = CAM.unproject(x + 0.5, y + 0.5, depth[y * W + x]);
                Vec3 v = o.normalize();
                Vec3 r = new Vec3(v.x(), -v.y(), v.z());
                Ray ray = ScreenSpaceReflections.setup(CAM, o, r, 60.0);
                Hit hit = ScreenSpaceReflections.trace(pyr, ray, ScreenSpaceReflections.DEFAULT_THICKNESS,
                        ScreenSpaceReflections.DEFAULT_MAX_STEPS);
                traced++;
                hizSteps += hit.steps();
                double[] ref = analytic(o, r);
                if (ref == null) {
                    if (hit.hit()) {
                        falseHits++;
                    }
                    continue;
                }
                Vec3 q = o.addScaled(r, ref[2]);
                boolean edge = nearSilhouette(q, 2.0);
                if (ref[0] < 3 || ref[0] > W - 3 || ref[1] < 3 || ref[1] > H - 3) {
                    continue;
                }
                if (!hit.hit()) {
                    if (!edge) {
                        missedInterior++;
                    }
                    continue;
                }
                double err = Math.hypot(hit.x() - ref[0], hit.y() - ref[1]);
                if (edge) {
                    edgeCount++;
                    maxEdge = Math.max(maxEdge, err);
                    continue;
                }
                interior++;
                interiorHits++;
                maxInterior = Math.max(maxInterior, err);
                sumSq += err * err;
                Hit n = naive(depth, ray, 3.0, ScreenSpaceReflections.DEFAULT_THICKNESS);
                if (n.hit()) {
                    naiveCount++;
                    naiveSumSq += Math.pow(Math.hypot(n.x() - ref[0], n.y() - ref[1]), 2);
                }
            }
        }
        double rms = Math.sqrt(sumSq / Math.max(1, interiorHits));
        double naiveRms = Math.sqrt(naiveSumSq / Math.max(1, naiveCount));
        System.out.printf("[#1638] Boden-Pixel %d, Innen-Treffer %d (RMS %.4f px, max %.4f px), Rand-Treffer %d "
                        + "(max %.2f px), Hi-Z-Schritte/Strahl %.1f, naiver Marsch (Schritt 3 px) RMS %.2f px%n",
                traced, interiorHits, rms, maxInterior, edgeCount, maxEdge, hizSteps / (double) traced, naiveRms);
        assertTrue(interior > 300, "genug Laternen-/Billboard-Spiegelungen: " + interior);
        assertEquals(0, missedInterior, "kein verlorener Innen-Treffer");
        assertEquals(0, falseHits, "keine Phantom-Reflexion");
        assertTrue(maxInterior < 0.05, "Innen-Treffer exakt (keine Stufen): " + maxInterior);
        assertTrue(maxEdge <= 1.0, "Silhouettenrand höchstens 1 px: " + maxEdge);
        assertTrue(naiveRms > rms * 10.0, "fester Marsch zeigt Stufen, Hi-Z nicht");
    }

    @Test
    void reflectionOfCharacterAndLanternStayAnchoredToWorldPositionWhenFloorPointMoves() {
        float[] depth = depthBuffer();
        HiZPyramid pyr = nearestPyramid(depth);
        double previous = Double.NaN;
        int steps = 0;
        // Zeile 300: Boden-Pixel wandern nach rechts; die Spiegelung der Laterne wandert stetig (kein Springen).
        for (int x = 250; x < 400; x++) {
            Vec3 o = CAM.unproject(x + 0.5, 300.5, FLOOR_Y / CAM.unproject(x + 0.5, 300.5, 1.0).y());
            Vec3 v = o.normalize();
            Ray ray = ScreenSpaceReflections.setup(CAM, o, new Vec3(v.x(), -v.y(), v.z()), 60.0);
            Hit hit = ScreenSpaceReflections.trace(pyr, ray, ScreenSpaceReflections.DEFAULT_THICKNESS, 192);
            if (hit.hit() && Math.abs(hit.depth() - 6.0) < 1e-3) {
                if (!Double.isNaN(previous)) {
                    assertTrue(Math.abs(hit.x() - previous) <= 1.0 + 1e-6,
                            "stetig (höchstens 1 px an der Silhouette): " + (hit.x() - previous));
                    steps++;
                }
                previous = hit.x();
            }
        }
        assertTrue(steps >= 3, "Laternen-Spiegelung über mehrere Pixel verfolgt: " + steps);
    }

    @Test
    void rayPassesBehindThinOccluderButHitsWithinThickness() {
        float[] depth = new float[W * H];
        java.util.Arrays.fill(depth, 1000f);
        for (int y = 0; y < H; y++) {
            for (int x = 300; x < 340; x++) {
                depth[y * W + x] = 3.0f;
            }
        }
        HiZPyramid pyr = nearestPyramid(depth);
        // Strahl startet hinter der Säule (z = 4,5 → 20): läuft weiter als die Dicke dahinter vorbei.
        Ray behind = new Ray(100, 180, 1.0 / 4.5, 600, 180, 1.0 / 20.0);
        Hit passed = ScreenSpaceReflections.trace(pyr, behind, 0.3, 192);
        assertFalse(passed.hit(), "Strahl läuft hinter der dünnen Säule vorbei und verlässt das Bild");
        assertEquals(0.0, ScreenSpaceReflections.confidence(CAM, passed), 0.0);
        Ray inside = new Ray(100, 180, 0.5, 600, 180, 0.112);
        Hit stopped = ScreenSpaceReflections.trace(pyr, inside, 0.3, 192);
        assertTrue(stopped.hit(), "Strahl kreuzt die Säulentiefe im Band und trifft");
        assertTrue(stopped.x() >= 300 && stopped.x() < 340);
    }

    @Test
    void confidenceFadesSmoothlyAtScreenEdgeAndBlendsToProbe() {
        float[] wall = new float[W * H];
        java.util.Arrays.fill(wall, 8.0f);
        HiZPyramid pyr = nearestPyramid(wall);
        BoxProjectedProbes.Probe probe = new BoxProjectedProbes.Probe(Vec3.ZERO, new Vec3(-10, -10, -10),
                new Vec3(10, 10, 10), 2.0);
        BoxProjectedProbes.Capture room = BoxProjectedProbes.capture(probe, (o, d) -> new double[]{0.2, 0.3, 0.4, 5.0},
                4);
        double[] probeColor = BoxProjectedProbes.reflection(List.of(probe), List.of(room), room, Vec3.ZERO,
                new Vec3(0, 0, -1));
        double[] ssrColor = {1.0, 0.0, 0.0};
        double previousConf = 1.0;
        double maxJump = 0.0;
        int zeroAtEdge = 0;
        for (int i = 0; i <= 400; i++) {
            double angle = Math.toRadians(50.0 + i * 0.05);
            Vec3 dir = new Vec3(Math.sin(angle), 0.0, -Math.cos(angle));
            Ray ray = ScreenSpaceReflections.setup(CAM, new Vec3(0.0, 0.0, -4.0), dir, 60.0);
            Hit hit = ScreenSpaceReflections.trace(pyr, ray, 0.3, 192);
            double conf = ScreenSpaceReflections.confidence(CAM, hit);
            double[] mixed = ScreenSpaceReflections.blend(ssrColor, conf, probeColor);
            assertEquals(ssrColor[0] * conf + probeColor[0] * (1.0 - conf), mixed[0], 1e-12);
            if (hit.hit() && hit.x() > 300.0) {
                // Nur monoton fallend zum rechten Rand hin, ohne Sprung.
                assertTrue(conf <= previousConf + 1e-9, "Vertrauen fällt monoton");
                maxJump = Math.max(maxJump, previousConf - conf);
                previousConf = conf;
            }
            if (!hit.hit()) {
                assertEquals(0.0, conf, 0.0);
                assertEquals(probeColor[1], mixed[1], 1e-12, "ohne Treffer reine Probe");
                zeroAtEdge++;
            }
        }
        System.out.printf("[#1638] größter Vertrauenssprung beim Bildrand-Übergang: %.4f, Strahlen ohne Treffer: %d%n",
                maxJump, zeroAtEdge);
        assertTrue(maxJump < 0.1, "weiche Umblendung: " + maxJump);
        assertTrue(zeroAtEdge > 0, "Strahlen jenseits des Bildrands fallen auf die Probe zurück");
    }

    @Test
    void temporalFilterReducesNoiseOfStochasticReflections() {
        int w = 32;
        int h = 32;
        Random rnd = new Random(1638);
        float[] history = null;
        float[] velocity = new float[w * h * 2];
        double firstError = 0.0;
        double lastError = 0.0;
        for (int frame = 0; frame < 40; frame++) {
            float[] cur = new float[w * h * 3];
            for (int i = 0; i < cur.length; i++) {
                cur[i] = 0.5f + (rnd.nextFloat() - 0.5f) * 0.4f;
            }
            history = ScreenSpaceReflections.temporal(cur, history, velocity, w, h);
            double err = 0.0;
            for (float v : history) {
                err += (v - 0.5) * (v - 0.5);
            }
            err = Math.sqrt(err / history.length);
            if (frame == 0) {
                firstError = err;
            }
            lastError = err;
        }
        System.out.printf("[#1638] Temporal-Filter: Rausch-RMS %.4f → %.4f%n", firstError, lastError);
        assertTrue(lastError < firstError / 2.0, "Rauschen sinkt über die Zeit");
    }

    @Test
    void sampleBilinearInterpolatesBetweenPixelCenters() {
        float[] img = {0, 0, 0, 1, 1, 1};
        double[] mid = ScreenSpaceReflections.sampleBilinear(img, 2, 1, 1.0, 0.5);
        assertEquals(0.5, mid[0], 1e-9);
    }
}
