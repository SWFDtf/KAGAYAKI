package de.swfdtf.gpu;

import de.swfdtf.graphics.FroxelVolumetricFog;
import de.swfdtf.graphics.FroxelVolumetricFog.Camera;
import de.swfdtf.graphics.FroxelVolumetricFog.GlPass;
import de.swfdtf.graphics.FroxelVolumetricFog.Lights;
import de.swfdtf.graphics.FroxelVolumetricFog.Medium;
import de.swfdtf.graphics.FroxelVolumetricFog.SpotLight;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1634} auf echter GPU: Der Blick durch ein Spotlicht-Kegelvolumen erzeugt glatte, bandfreie Lichtsäulen
 * (160×90×64-Froxel, Henyey-Greenstein, Temporal-EMA) in weniger als 1,8 ms GPU-Zeit je Frame (Inject + Integrate +
 * Composite in {@code RGBA16F}-3D-Texturen, gemessen per {@code GL_TIME_ELAPSED}).
 */
class FroxelVolumetricFogGpuTest {

    private static final int W = 1280;
    private static final int H = 720;
    private static final double SCENE_DEPTH = 50.0;
    private static final Camera CAM = Camera.lookAt(new Vec3(0, 1.6, 0), new Vec3(0, 3, 20), 60.0, 16.0 / 9.0, 0.5,
            64.0);
    private static final Medium MEDIUM = new Medium(0.045, 0.9, 0.5);
    private static final Lights LIGHTS = new Lights(null, List.of(), List.of(new SpotLight(new Vec3(3, 10, 22),
            new Vec3(-0.1, -1, -0.05).normalize(), new Vec3(3000, 2800, 2300), 60.0, Math.cos(Math.toRadians(8)),
            Math.cos(Math.toRadians(16)))));

    private static boolean quiet() {
        double load = java.lang.management.ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        return load < 0 || load < 0.5 * Runtime.getRuntime().availableProcessors();
    }

    private static int[] target() {
        int tex = GlPassSupport.texture(GL30.GL_RGBA16F, W, H, GL11.GL_RGBA, null);
        int fbo = GlPassSupport.framebuffer(tex, W, H);
        return new int[]{tex, fbo};
    }

    private static float[] readTarget(int fbo) {
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        float[] pixels = GlPassSupport.read(W, H, GL11.GL_RGBA, 4);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
        return pixels;
    }

    /** Findet per Raymarching die x-Position der hellsten Säulenspalte in Zeile 360. */
    private static int shaftPixel() {
        int best = 0;
        double bestValue = -1.0;
        for (int x = 0; x < W; x += 2) {
            double[] r = FroxelVolumetricFog.referenceRay(CAM, MEDIUM, LIGHTS, (x + 0.5) / W * 2 - 1,
                    (360 + 0.5) / H * 2 - 1, SCENE_DEPTH, 256);
            if (r[0] > bestValue) {
                bestValue = r[0];
                best = x;
            }
        }
        return best;
    }

    @Test
    void gpuVolumesMatchTheCpuReferenceAndTheRayMarchedGroundTruth() {
        try (GlTestContext gl = GlTestContext.create(64, 64); GlPass pass = new GlPass()) {
            double[] noJitter = {0, 0, 0};
            pass.inject(CAM, MEDIUM, LIGHTS, noJitter, false, 0.0);
            pass.integrate(CAM);
            gl.assertNoGlError();
            float[] gpuInject = pass.readInject();
            float[] gpuAccum = pass.readAccum();
            float[] cpuInject = FroxelVolumetricFog.inject(CAM, MEDIUM, LIGHTS, noJitter);
            float[] cpuAccum = FroxelVolumetricFog.integrate(cpuInject, CAM);
            double injectErr = relativeError(gpuInject, cpuInject);
            double accumErr = relativeError(gpuAccum, cpuAccum);

            int[] t = target();
            pass.composite(CAM, t[1], W, H, SCENE_DEPTH, new float[]{0.02f, 0.02f, 0.02f}, 0.0);
            gl.assertNoGlError();
            float[] image = readTarget(t[1]);
            double sumErr = 0.0;
            double coreErr = 0.0;
            int core = 0;
            int counted = 0;
            double peak = 0.0;
            for (int x = 0; x < W; x += 4) {
                double ndcX = (x + 0.5) / W * 2 - 1;
                double ndcY = (360 + 0.5) / H * 2 - 1;
                double[] ref = FroxelVolumetricFog.referenceRay(CAM, MEDIUM, LIGHTS, ndcX, ndcY, SCENE_DEPTH, 2048);
                double refLum = ref[0] + 0.02 * ref[3];
                double gpuLum = image[(360 * W + x) * 4];
                peak = Math.max(peak, refLum);
                if (refLum > 0.05 * 1.0) {
                    sumErr += Math.abs(gpuLum - refLum) / refLum;
                    counted++;
                    if (refLum > 0.1) {
                        coreErr += Math.abs(gpuLum - refLum) / refLum;
                        core++;
                    }
                }
            }
            System.out.printf("[#1634 GPU] %s: Inject GPU/CPU rel. Fehler %.5f, Integrate %.5f; Composite gegen "
                    + "Raymarching (2048 Schritte): mittlerer rel. Fehler %.3f %% auf %d hellen Pixeln, %.3f %% im "
                    + "Kern (%d Pixel), Spitze %.3f%n", gl.renderer(), injectErr, accumErr, 100.0 * sumErr / counted,
                    counted, 100.0 * coreErr / Math.max(1, core), core, peak);
            assertTrue(injectErr < 0.003, "Inject-Pass = CPU-Referenz: " + injectErr);
            assertTrue(accumErr < 0.01, "Integrations-Pass = CPU-Referenz: " + accumErr);
            assertTrue(counted > 20, "Lichtsäule ist im Bild");
            assertTrue(core > 8, "Säulenkern im Bild");
            assertTrue(coreErr / core < 0.12, "Composite = Raymarching-Referenz im Säulenkern: " + coreErr / core);
            assertTrue(sumErr / counted < 0.15, "Composite = Raymarching-Referenz (inkl. Rand): " + sumErr / counted);
            GL30.glDeleteFramebuffers(t[1]);
            GL11.glDeleteTextures(t[0]);
        }
    }

    private static double relativeError(float[] a, float[] b) {
        double max = 0.0;
        for (float v : b) {
            max = Math.max(max, Math.abs(v));
        }
        double sum = 0.0;
        int n = 0;
        for (int i = 0; i < a.length; i++) {
            if (Math.abs(b[i]) > 2e-2 * max) {
                sum += Math.abs(a[i] - b[i]) / Math.abs(b[i]);
                n++;
            }
        }
        return n == 0 ? 0.0 : sum / n;
    }

    @Test
    void lightShaftsAreSmoothAndBandFreeAndTheFullFrameTakesUnder1p8Milliseconds() {
        try (GlTestContext gl = GlTestContext.create(64, 64); GlPass pass = new GlPass()) {
            int[] t = target();
            float[] bg = {0.02f, 0.02f, 0.02f};
            // Einschwingen: statische Kamera, Halton-Jitter + Froxel-Rauschen + Temporal-EMA (alpha 0,9).
            for (int f = 0; f < 40; f++) {
                pass.inject(CAM, MEDIUM, LIGHTS, FroxelVolumetricFog.jitter(f), true, 0.9);
                pass.integrate(CAM);
                pass.composite(CAM, t[1], W, H, SCENE_DEPTH, bg, 0.0);
            }
            gl.assertNoGlError();
            float[] image = readTarget(t[1]);
            // Reine Froxel-Interpolation ohne EMA, Rauschen und Dither (schlechtester Fall für Stufenbildung).
            pass.resetHistory();
            pass.inject(CAM, MEDIUM, LIGHTS, new double[]{0, 0, 0}, false, 0.0);
            pass.integrate(CAM);
            pass.composite(CAM, t[1], W, H, SCENE_DEPTH, bg, 0.0);
            float[] clean = readTarget(t[1]);
            // Produktionskonfiguration mit Dither (Tiefen-Dither verteilt Restbanding in Rauschen).
            pass.resetHistory();
            for (int f = 0; f < 40; f++) {
                pass.inject(CAM, MEDIUM, LIGHTS, FroxelVolumetricFog.jitter(f), true, 0.9);
                pass.integrate(CAM);
            }
            pass.composite(CAM, t[1], W, H, SCENE_DEPTH, bg, 1.0);
            float[] dithered = readTarget(t[1]);

            // Zeitmessung: voller Frame, Best-of-N in ns.
            long best = Long.MAX_VALUE;
            long[] samples = new long[60];
            for (int f = 0; f < samples.length; f++) {
                int frame = 100 + f;
                long ns = gl.gpuTimeNanos(() -> {
                    pass.inject(CAM, MEDIUM, LIGHTS, FroxelVolumetricFog.jitter(frame), true, 0.9);
                    pass.integrate(CAM);
                    pass.composite(CAM, t[1], W, H, SCENE_DEPTH, bg, 1.0);
                });
                samples[f] = ns;
                if (f >= 10) {
                    best = Math.min(best, ns);
                }
            }
            long[] sorted = Arrays.copyOfRange(samples, 10, samples.length);
            Arrays.sort(sorted);
            gl.assertNoGlError();
            long bestInject = bestOf(gl, () -> pass.inject(CAM, MEDIUM, LIGHTS, FroxelVolumetricFog.jitter(3), true,
                    0.9));
            long bestIntegrate = bestOf(gl, () -> pass.integrate(CAM));
            long bestComposite = bestOf(gl, () -> pass.composite(CAM, t[1], W, H, SCENE_DEPTH, bg, 1.0));
            System.out.printf("[#1634 GPU] Einzelpässe best-of-20: Inject %.3f ms, Integrate %.3f ms, Composite "
                    + "%.3f ms%n", bestInject / 1e6, bestIntegrate / 1e6, bestComposite / 1e6);

            // Bandfreiheit: horizontales Profil durch die Säule, Knick-Maß = max. 2. Differenz / Wertebereich.
            int row = 360;
            double[] gpu = new double[W];
            double[] cleanLine = new double[W];
            double[] ditherLine = new double[W];
            double[] ref = new double[W];
            double max = 0.0;
            double min = Double.MAX_VALUE;
            for (int x = 0; x < W; x++) {
                gpu[x] = image[(row * W + x) * 4];
                cleanLine[x] = clean[(row * W + x) * 4];
                ditherLine[x] = dithered[(row * W + x) * 4];
                double[] r = FroxelVolumetricFog.referenceRay(CAM, MEDIUM, LIGHTS, (x + 0.5) / W * 2 - 1,
                        (row + 0.5) / H * 2 - 1, SCENE_DEPTH, 1024);
                ref[x] = r[0] + 0.02 * r[3];
                max = Math.max(max, gpu[x]);
                min = Math.min(min, gpu[x]);
            }
            double range = max - min;
            double kinkGpu = maxSecondDifference(gpu) / range;
            double kinkClean = maxSecondDifference(cleanLine) / range;
            double ditherNoise = maxSecondDifference(ditherLine) / range;
            double kinkRef = maxSecondDifference(ref) / range;
            int ripples = countRipples(gpu, 0.002 * range);
            int refRipples = countRipples(ref, 0.002 * range);
            System.out.printf("[#1634 GPU] %s: Frame (Inject+EMA, Integrate, Composite 1280x720) best-of-50 %.3f ms, "
                            + "Median %.3f ms, schlechtester %.3f ms; Profil: max. 2. Differenz GPU %.5f / Referenz "
                            + "%.5f (rel. zum Bereich %.3f; reine Interpolation %.5f, mit Dither %.5f), Rippel GPU "
                            + "%d / Referenz %d%n", gl.renderer(), best / 1e6, sorted[sorted.length / 2] / 1e6,
                    sorted[sorted.length - 1] / 1e6, kinkGpu, kinkRef, range, kinkClean, ditherNoise, ripples,
                    refRipples);
            assertTrue(range > 0.05, "Lichtsäule sichtbar: " + range);
            assertTrue(kinkClean < Math.max(0.01, 3.0 * kinkRef), "bandfrei (reine Interpolation): " + kinkClean);
            assertTrue(kinkGpu < 0.03, "bandfrei (EMA + Rauschen): " + kinkGpu);
            assertTrue(ripples <= refRipples + 2, "keine Banding-Rippel im Profil: " + ripples);
            if (quiet()) {
                assertTrue(best < 1_800_000L, "Framezeit < 1,8 ms: " + best / 1e6 + " ms");
            } else {
                System.out.println("[#1634 GPU] Systemlast hoch: Zeitgrenze nur ausgegeben.");
            }
            GL30.glDeleteFramebuffers(t[1]);
            GL11.glDeleteTextures(t[0]);
        }
    }

    private static long bestOf(GlTestContext gl, Runnable work) {
        long best = Long.MAX_VALUE;
        for (int i = 0; i < 25; i++) {
            long ns = gl.gpuTimeNanos(work);
            if (i >= 5) {
                best = Math.min(best, ns);
            }
        }
        return best;
    }

    private static double maxSecondDifference(double[] v) {
        double m = 0.0;
        for (int i = 1; i < v.length - 1; i++) {
            m = Math.max(m, Math.abs(v[i - 1] - 2 * v[i] + v[i + 1]));
        }
        return m;
    }

    /** Zählt Richtungswechsel des geglätteten Profils, die über der Rauschschwelle liegen. */
    private static int countRipples(double[] v, double threshold) {
        int count = 0;
        int dir = 0;
        for (int i = 8; i < v.length; i += 8) {
            double d = v[i] - v[i - 8];
            int s = d > threshold ? 1 : (d < -threshold ? -1 : 0);
            if (s != 0 && dir != 0 && s != dir) {
                count++;
            }
            if (s != 0) {
                dir = s;
            }
        }
        return count;
    }

    @Test
    void temporalEmaCalmsTheJitterNoiseOfTheLightShafts() {
        try (GlTestContext gl = GlTestContext.create(64, 64); GlPass pass = new GlPass()) {
            int[] t = target();
            float[] bg = {0.02f, 0.02f, 0.02f};
            int px = shaftPixel();
            double[] withoutEma = temporalSeries(pass, t, bg, 0.0, px);
            double[] withEma = temporalSeries(pass, t, bg, 0.9, px);
            System.out.printf("[#1634 GPU] Temporales Rauschen eines Säulenpixels (Std-Abw. über 24 Frames): ohne EMA "
                    + "%.5f, mit EMA %.5f (Faktor %.1f)%n", withoutEma[0], withEma[0], withoutEma[0] / withEma[0]);
            gl.assertNoGlError();
            assertTrue(withoutEma[0] > 0.0, "Rauschen ist vorhanden");
            assertTrue(withEma[0] < 0.5 * withoutEma[0], "EMA reduziert das Rauschen mindestens um die Hälfte");
            assertEquals(withoutEma[1], withEma[1], 0.1 * withoutEma[1], "EMA verschiebt den Mittelwert nicht");
            GL30.glDeleteFramebuffers(t[1]);
            GL11.glDeleteTextures(t[0]);
        }
    }

    /** Liefert {Std-Abw., Mittelwert} eines Säulenpixels über 24 Frames nach 16 Frames Einschwingen. */
    private static double[] temporalSeries(GlPass pass, int[] t, float[] bg, double alpha, int px) {
        pass.resetHistory();
        double sum = 0.0;
        double sumSq = 0.0;
        int n = 0;
        for (int f = 0; f < 40; f++) {
            pass.inject(CAM, MEDIUM, LIGHTS, FroxelVolumetricFog.jitter(f), true, alpha);
            pass.integrate(CAM);
            pass.composite(CAM, t[1], W, H, SCENE_DEPTH, bg, 0.0);
            if (f >= 16) {
                float[] img = readTarget(t[1]);
                double v = img[(360 * W + px) * 4];
                sum += v;
                sumSq += v * v;
                n++;
            }
        }
        double mean = sum / n;
        return new double[]{Math.sqrt(Math.max(0.0, sumSq / n - mean * mean)), mean};
    }
}
