package de.swfdtf.audio;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link SofaHrirProfile}, {@link NetcdfClassicReader} und {@link BinauralRenderer} ({@code #2050}).
 *
 * <p>Die SOFA-Daten stammen aus einem analytischen Kopfmodell ({@link SofaTestFile}); echte MIT-KEMAR-/SADIE-II-Dateien
 * (NetCDF-4/HDF5) liegen nicht vor und sind vom integrierten Classic-Leser nicht lesbar.</p>
 */
class SofaBinauralTest {

    private static final byte[] FILE = SofaTestFile.modelFile(2, 10.0, -40.0, 80.0, 10.0, false, 0.0);

    private static float[][] impulseResponse(SofaHrirProfile p, double az, double el) {
        BinauralRenderer r = new BinauralRenderer(p);
        int n = p.length() + 64;
        float[] in = new float[n];
        in[0] = 1f;
        float[] l = new float[n];
        float[] rr = new float[n];
        r.render(in, n, az, el, l, rr);
        return new float[][] {l, rr};
    }

    /** ITD (rechts minus links) in Samples über die Kreuzkorrelation mit parabolischer Spitzenverfeinerung. */
    private static double measuredItd(float[] l, float[] r) {
        int range = 60;
        double[] c = new double[2 * range + 1];
        int best = 0;
        for (int t = -range; t <= range; t++) {
            double s = 0;
            for (int n = 0; n < l.length; n++) {
                int m = n + t;
                if (m >= 0 && m < r.length) {
                    s += l[n] * (double) r[m];
                }
            }
            c[t + range] = s;
            if (s > c[best]) {
                best = t + range;
            }
        }
        double y0 = c[best - 1];
        double y1 = c[best];
        double y2 = c[best + 1];
        double d = (y0 - 2 * y1 + y2);
        double off = d == 0 ? 0 : 0.5 * (y0 - y2) / d;
        return best - range + off;
    }

    private static double notchHz(float[] h) {
        double bestHz = 0;
        double min = Double.MAX_VALUE;
        for (double hz = 3500.0; hz <= 11_500.0; hz += 25.0) {
            double re = 0;
            double im = 0;
            for (int n = 0; n < h.length; n++) {
                double ph = 2.0 * Math.PI * hz * n / SofaTestFile.FS;
                re += h[n] * Math.cos(ph);
                im -= h[n] * Math.sin(ph);
            }
            double mag = Math.hypot(re, im);
            if (mag < min) {
                min = mag;
                bestHz = hz;
            }
        }
        return bestHz;
    }

    @Test
    void loadsSofaArchiveAndReturnsStoredDataAtMeasurementPoints() throws IOException {
        SofaHrirProfile p = SofaHrirProfile.parse(FILE);
        assertEquals(SofaTestFile.FS, p.sampleRate());
        assertEquals(SofaTestFile.N, p.length());
        assertEquals(36 * 13, p.measurementCount());
        float[][] h = p.hrir(30.0, 20.0);
        double[] left = SofaTestFile.modelHrir(30.0, 20.0, 0);
        double[] right = SofaTestFile.modelHrir(30.0, 20.0, 1);
        for (int n = 0; n < SofaTestFile.N; n++) {
            assertEquals(left[n], h[0][n], 1e-6);
            assertEquals(right[n], h[1][n], 1e-6);
        }
    }

    @Test
    void cdf1AndCartesianPositionsYieldTheSameProfile() throws IOException {
        SofaHrirProfile a = SofaHrirProfile.parse(FILE);
        SofaHrirProfile b = SofaHrirProfile.parse(SofaTestFile.modelFile(1, 10.0, -40.0, 80.0, 10.0, true, 0.0));
        float[][] ha = a.hrir(110.0, 40.0);
        float[][] hb = b.hrir(110.0, 40.0);
        for (int n = 0; n < SofaTestFile.N; n++) {
            assertEquals(ha[0][n], hb[0][n], 1e-5);
            assertEquals(ha[1][n], hb[1][n], 1e-5);
        }
    }

    @Test
    void circlingSourceProducesCorrectItdTrajectory() throws IOException {
        SofaHrirProfile p = SofaHrirProfile.parse(FILE);
        double worst = 0;
        for (double el : new double[] {0.0, 20.0, 15.0}) {
            for (double az = 0.0; az < 360.0; az += 5.0) {
                float[][] ir = impulseResponse(p, az, el);
                double measured = measuredItd(ir[0], ir[1]);
                double expected = SofaTestFile.modelItdSamples(az, el);
                worst = Math.max(worst, Math.abs(measured - expected));
                double reported = p.itdSeconds(az, el) * SofaTestFile.FS;
                assertEquals(expected, reported, 0.6, "itdSeconds az=" + az + " el=" + el);
                if (az > 0 && az < 180 && el == 0.0) {
                    assertTrue(measured > 0, "links muss positiv sein, az=" + az);
                } else if (az > 180 && el == 0.0) {
                    assertTrue(measured < 0, "rechts muss negativ sein, az=" + az);
                }
            }
        }
        assertTrue(worst <= 0.6, "größte ITD-Abweichung " + worst + " Samples");
    }

    @Test
    void pinnaNotchTracksElevation() throws IOException {
        SofaHrirProfile p = SofaHrirProfile.parse(FILE);
        for (double el : new double[] {-40.0, -20.0, 0.0, 20.0, 40.0, 60.0, 80.0}) {
            float[][] ir = impulseResponse(p, 0.0, el);
            double hz = notchHz(ir[0]);
            assertEquals(SofaTestFile.modelNotchHz(el), hz, 100.0, "Kerbe bei el=" + el);
        }
        double previous = 0;
        for (double el = -30.0; el <= 70.0; el += 10.0) {
            float[][] ir = impulseResponse(p, 5.0, el);
            double hz = notchHz(ir[0]);
            assertEquals(SofaTestFile.modelNotchHz(el), hz, 450.0, "Zwischen-Elevation " + el);
            assertTrue(hz >= previous, "Kerbe muss mit der Elevation steigen");
            previous = hz;
        }
    }

    @Test
    void blockwiseRenderingEqualsSingleShotConvolutionAndSweepStaysContinuous() throws IOException {
        SofaHrirProfile p = SofaHrirProfile.parse(FILE);
        Random rnd = new Random(5);
        int n = 4096;
        float[] in = new float[n];
        for (int i = 0; i < n; i++) {
            in[i] = (float) (0.3 * rnd.nextGaussian());
        }
        float[][] h = p.hrir(57.5, 12.0);
        BinauralRenderer r = new BinauralRenderer(p);
        float[] l = new float[n];
        float[] rr = new float[n];
        float[] bl = new float[100];
        float[] br = new float[100];
        float[] blk = new float[100];
        for (int off = 0; off < n; off += 100) {
            int len = Math.min(100, n - off);
            System.arraycopy(in, off, blk, 0, len);
            r.render(blk, len, 57.5, 12.0, bl, br);
            System.arraycopy(bl, 0, l, off, len);
            System.arraycopy(br, 0, rr, off, len);
        }
        for (int i = 0; i < n; i++) {
            double acc = 0;
            for (int k = 0; k < h[0].length && k <= i; k++) {
                acc += h[0][k] * (double) in[i - k];
            }
            assertEquals(acc, l[i], 1e-4);
        }

        BinauralRenderer sweep = new BinauralRenderer(p);
        float[] prevL = new float[1];
        double maxJump = 0;
        double maxStatic = 0;
        for (int b = 0; b < 360; b++) {
            float[] chunk = new float[64];
            System.arraycopy(in, (b * 64) % (n - 64), chunk, 0, 64);
            float[] ol = new float[64];
            float[] or = new float[64];
            sweep.render(chunk, 64, b * 1.0, 0.0, ol, or);
            for (int i = 0; i < 64; i++) {
                assertTrue(Float.isFinite(ol[i]) && Float.isFinite(or[i]));
                if (b > 8) {
                    maxJump = Math.max(maxJump, Math.abs(ol[i] - prevL[0]));
                }
                prevL[0] = ol[i];
            }
        }
        for (int i = 1; i < n; i++) {
            maxStatic = Math.max(maxStatic, Math.abs(l[i] - l[i - 1]));
        }
        assertTrue(maxJump < 4.0 * maxStatic, "Sprung " + maxJump + " vs. statisch " + maxStatic);
    }

    @Test
    void dataDelayIsFoldedIntoTheImpulseResponses() throws IOException {
        SofaHrirProfile base = SofaHrirProfile.parse(FILE);
        SofaHrirProfile delayed = SofaHrirProfile.parse(
                SofaTestFile.modelFile(2, 10.0, -40.0, 80.0, 10.0, false, 12.0));
        assertEquals(base.length() + 12, delayed.length());
        double a = SofaHrirProfile.onsetOf(base.hrir(0.0, 0.0)[0], SofaTestFile.FS);
        double b = SofaHrirProfile.onsetOf(delayed.hrir(0.0, 0.0)[0], SofaTestFile.FS);
        assertEquals(12.0, b - a, 0.05);
    }

    @Test
    void rejectsHdf5NonSofaAndTruncatedFiles() {
        byte[] hdf = {(byte) 0x89, 'H', 'D', 'F', 13, 10, 26, 10, 0, 0, 0, 0};
        IOException e = assertThrows(IOException.class, () -> SofaHrirProfile.parse(hdf));
        assertTrue(e.getMessage().contains("HDF5"));
        assertThrows(IOException.class, () -> SofaHrirProfile.parse(new byte[] {1, 2, 3}));
        assertThrows(IOException.class, () -> SofaHrirProfile.parse(java.util.Arrays.copyOf(FILE, 200)));
        byte[] wrong = SofaTestFile.write(2, 1, new double[3], new double[2 * SofaTestFile.N], 0.0, "spherical",
                "GeneralFIR");
        assertThrows(IOException.class, () -> SofaHrirProfile.parse(wrong));
    }

    @Test
    void listenerSpaceVectorsMapToSofaAngles() {
        double[] front = BinauralRenderer.sphericalFromListenerSpace(0, 0, -1);
        assertEquals(0.0, front[0], 1e-9);
        assertEquals(0.0, front[1], 1e-9);
        double[] left = BinauralRenderer.sphericalFromListenerSpace(-1, 0, 0);
        assertEquals(90.0, left[0], 1e-9);
        double[] up = BinauralRenderer.sphericalFromListenerSpace(0, 1, -1);
        assertEquals(45.0, up[1], 1e-9);
    }
}
