package de.swfdtf.audio;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static de.swfdtf.audio.DspTestSupport.amplitude;
import static de.swfdtf.audio.DspTestSupport.db;
import static de.swfdtf.audio.DspTestSupport.sine;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DspEffectNodesTest {

    private static final int FS = 48_000;

    private static float[] run(DspNode node, float[] in) {
        float[] out = new float[in.length];
        node.process(in, out, in.length);
        return out;
    }

    private static float[] noise(int frames, double amp, long seed) {
        Random r = new Random(seed);
        float[] x = new float[frames];
        for (int i = 0; i < frames; i++) {
            x[i] = (float) (amp * (r.nextDouble() * 2 - 1));
        }
        return x;
    }

    private static double rms(float[] x, int from, int to) {
        double sum = 0;
        for (int i = from; i < to; i++) {
            sum += (double) x[i] * x[i];
        }
        return Math.sqrt(sum / (to - from));
    }

    @Test
    void dottedEighthEchoesAlternateSidesExactlyAndKeepNoDc() {
        TapeDelay delay = new TapeDelay(FS, 120, TapeDelay.Division.DOTTED_EIGHTH, 0.6f);
        delay.setMix(1f);
        float[] left = new float[FS * 2];
        float[] right = new float[FS * 2];
        left[0] = 1f;
        right[0] = 1f;
        delay.processStereo(left, right, left.length);
        int d = 18_000;
        for (int k = 1; k <= 4; k++) {
            float[] side = k % 2 == 1 ? left : right;
            float[] other = k % 2 == 1 ? right : left;
            assertEquals(Math.pow(0.6, k - 1), side[k * d], 0.02, "echo " + k);
            assertEquals(0.0, other[k * d], 0.02, "other side " + k);
        }

        TapeDelay tapped = new TapeDelay(FS, 120, TapeDelay.Division.QUARTER, 0f);
        tapped.addTap(TapeDelay.Division.SIXTEENTH_TRIPLET, 0.5f, -1f);
        tapped.setMix(1f);
        float[] tl = new float[8000];
        float[] tr = new float[8000];
        tl[0] = 1f;
        tr[0] = 1f;
        tapped.processStereo(tl, tr, 8000);
        assertEquals(0.5, tl[4000], 0.02);
        assertEquals(0.0, tr[4000], 0.02);

        TapeDelay offset = new TapeDelay(FS, 120, TapeDelay.Division.DOTTED_EIGHTH, 0.6f);
        float[] l = new float[FS * 10];
        java.util.Arrays.fill(l, 0.2f);
        float[] r = l.clone();
        offset.setMix(1f);
        offset.processStereo(l, r, l.length);
        double mean = 0;
        for (int i = FS * 8; i < l.length; i++) {
            mean += l[i] + r[i];
        }
        assertEquals(0.0, mean / (2 * FS), 1e-3);
    }

    @Test
    void flangerAndPhaserNotchAndSwitchWithoutClicks() {
        ModulationEffect flanger = new ModulationEffect(FS, ModulationEffect.Mode.FLANGER);
        flanger.setParameter(ModulationEffect.PARAM_DEPTH, 0f);
        float[] notch = run(flanger, sine(500, 0.5, FS, FS));
        assertTrue(amplitude(notch, FS / 2, FS, 500, FS) < 0.03, "comb notch at 500 Hz");

        for (ModulationEffect.Mode mode : ModulationEffect.Mode.values()) {
            ModulationEffect fx = new ModulationEffect(FS, mode);
            float[] in = sine(200, 0.5, FS, FS);
            float[] out = new float[FS];
            float[] blockIn = new float[480];
            float[] blockOut = new float[480];
            for (int start = 0; start < FS; start += 480) {
                if (start == FS / 2) {
                    fx.setParameter(ModulationEffect.PARAM_DEPTH, 0.1f);
                    fx.setParameter(ModulationEffect.PARAM_RATE, 3f);
                    fx.setParameter(ModulationEffect.PARAM_MIX, 1f);
                }
                System.arraycopy(in, start, blockIn, 0, 480);
                fx.process(blockIn, blockOut, 480);
                System.arraycopy(blockOut, 0, out, start, 480);
            }
            for (int i = 4800; i < FS; i++) {
                assertTrue(Math.abs(out[i] - out[i - 1]) < 0.05, mode + " click at " + i);
            }
        }
    }

    @Test
    void pitchShiftByAFifthIsClean() {
        for (double[] c : new double[][] {{220, 7}, {440, 7}, {1000, 7}, {440, -12}, {440, 12}}) {
            float[] out = run(new PitchShifter((float) c[1]), sine(c[0], 0.5, FS * 3, FS));
            double f = c[0] * Math.pow(2, c[1] / 12);
            // Bestpassender Sinus je Kurzfenster; der Rest ist Verzerrung und Rauschen.
            double residual = 0;
            double total = 0;
            int window = 4096;
            for (int start = FS / 2; start + window <= out.length; start += window) {
                double[] fit = fitSine(out, start, window, f);
                residual += fit[0];
                total += fit[1];
            }
            double thdn = 10 * Math.log10(residual / total);
            assertTrue(thdn < -40, c[0] + " Hz " + c[1] + " st: THD+N " + thdn);
        }
    }

    /** Rest- und Gesamtenergie nach Abzug des besten Sinus nahe {@code f}. */
    private static double[] fitSine(float[] x, int start, int n, double f) {
        double ss = 0;
        double cc = 0;
        double sc = 0;
        double xs = 0;
        double xc = 0;
        double total = 0;
        for (int i = 0; i < n; i++) {
            double s = Math.sin(2 * Math.PI * f * i / FS);
            double c = Math.cos(2 * Math.PI * f * i / FS);
            double v = x[start + i];
            ss += s * s;
            cc += c * c;
            sc += s * c;
            xs += v * s;
            xc += v * c;
            total += v * v;
        }
        double det = ss * cc - sc * sc;
        double a = (xs * cc - xc * sc) / det;
        double b = (xc * ss - xs * sc) / det;
        return new double[] {total - a * xs - b * xc, total};
    }

    @Test
    void oversampledSaturationKeepsAliasesBelowMinus65Db() {
        for (Waveshaper.Curve curve : Waveshaper.Curve.values()) {
            float[] out = run(new Waveshaper(curve, 4, 4f), sine(7000, 0.5, FS, FS));
            double fundamental = amplitude(out, FS / 2, FS, 7000, FS);
            // Gefaltet wären die Obertöne bei 1, 5, 6, 8, 12, 13, 15, 19 und 20 kHz zu hören.
            for (int alias : new int[] {1000, 5000, 6000, 8000, 12000, 13000, 15000, 19000, 20000}) {
                double level = db(amplitude(out, FS / 2, FS, alias, FS) / fundamental);
                assertTrue(level < -65, curve + " alias " + alias + " Hz: " + level);
            }
        }
    }

    @Test
    void bitcrusherProducesDeterministicSteps() {
        float[] in = sine(440, 0.8, 4_410, 44_100);
        float[] a = run(new Bitcrusher(44_100, 8, 11_025, false, 1), in);
        float[] b = run(new Bitcrusher(44_100, 8, 11_025, false, 1), in);
        assertArrayEquals(a, b);
        for (int i = 0; i < a.length; i++) {
            assertEquals(a[i - i % 4], a[i], "held for four frames");
            assertEquals(0.0, a[i] * 128 - Math.rint(a[i] * 128), 1e-6, "on the 8 bit grid");
        }
        assertArrayEquals(run(new Bitcrusher(44_100, 8, 11_025, true, 7), in),
                run(new Bitcrusher(44_100, 8, 11_025, true, 7), in));
    }

    @Test
    void autoWahFollowsTheAttack() {
        StateVariableFilter filter = new StateVariableFilter(FS, StateVariableFilter.Mode.BANDPASS,
                StateVariableFilter.Slope.DB_12, 300, 4, 0);
        ModulationLink wah = new ModulationLink(new EnvelopeFollower(FS, 0.005, 0.1), filter,
                StateVariableFilter.PARAM_FREQUENCY, 300, 2500, 2f);
        run(wah, new float[4800]);
        assertEquals(300, filter.getParameter(StateVariableFilter.PARAM_FREQUENCY), 1);
        run(wah, sine(196, 0.8, 4800, FS));
        assertTrue(filter.getParameter(StateVariableFilter.PARAM_FREQUENCY) > 1800);
        run(wah, new float[FS]);
        assertEquals(300, filter.getParameter(StateVariableFilter.PARAM_FREQUENCY), 5);

        float[] held = run(new Lfo(FS, Lfo.Shape.SAMPLE_AND_HOLD, 10, 3), new float[FS / 10]);
        assertEquals(held[0], held[held.length - 2]);
    }

    @Test
    void wideningKeepsTheMonoSumAndCentresTheBass() {
        float[] left = sine(1000, 0.5, FS, FS);
        float[] right = noise(FS, 0.3, 5);
        float[] sum = new float[FS];
        for (int i = 0; i < FS; i++) {
            sum[i] = left[i] + right[i];
        }
        new StereoWidthProcessor(FS, 1.5f).processStereo(left, right, FS);
        for (int i = 0; i < FS; i++) {
            assertEquals(sum[i], left[i] + right[i], 1e-5);
        }
        float[] l = sine(40, 0.5, FS, FS);
        float[] r = new float[FS];
        new StereoWidthProcessor(FS, 1.5f).processStereo(l, r, FS);
        assertEquals(amplitude(l, FS / 2, FS, 40, FS), amplitude(r, FS / 2, FS, 40, FS), 0.02);
    }

    @Test
    void transientShaperBoostsTheHitButNotTheTail() {
        float[] in = noise(FS, 0.02, 11);
        float[] tail = noise(FS, 1.0, 12);
        for (int i = FS / 2; i < FS; i++) {
            double t = (i - FS / 2) / (double) FS;
            in[i] += (float) (tail[i] * 0.6 * Math.exp(-t / 0.08));
        }
        float[] out = run(new TransientShaper(FS, 6, 0), in);
        double hit = db(rms(out, FS / 2, FS / 2 + 240) / rms(in, FS / 2, FS / 2 + 240));
        double decay = db(rms(out, FS / 2 + 4800, FS / 2 + 14_400) / rms(in, FS / 2 + 4800, FS / 2 + 14_400));
        double floor = db(rms(out, FS / 4, FS / 2) / rms(in, FS / 4, FS / 2));
        assertTrue(hit > 3.5, "hit " + hit);
        assertEquals(0.0, decay, 0.5);
        assertEquals(0.0, floor, 0.5);
    }

    @Test
    void generatedLoopHasNoDipOrJump() {
        for (float[] source : new float[][] {noise(FS * 2, 0.3, 21), sine(317, 0.3, FS * 2, FS)}) {
            float[] loop = LoopSynthesizer.makeSeamless(source, FS / 4, 2000);
            float[] twice = new float[loop.length * 2];
            System.arraycopy(loop, 0, twice, 0, loop.length);
            System.arraycopy(loop, 0, twice, loop.length, loop.length);
            double reference = rms(source, 0, source.length);
            for (int start = loop.length - FS / 8; start < loop.length + FS / 4; start += 2400) {
                assertEquals(0.0, db(rms(twice, start, start + 4800) / reference), 0.6, "level at " + start);
            }
            assertTrue(Math.abs(loop[0] - loop[loop.length - 1]) <= maxStep(source) + 1e-6);
        }
    }

    private static double maxStep(float[] x) {
        double max = 0;
        for (int i = 1; i < x.length; i++) {
            max = Math.max(max, Math.abs(x[i] - x[i - 1]));
        }
        return max;
    }

    @Test
    void fiftyHertzReachesTheSubwooferWithinOneDb() {
        float[][] ch = new float[6][FS];
        ch[0] = sine(50, 0.5, FS, FS);
        new SubBassRouter(FS, 80).routeToLfe(ch, FS);
        assertEquals(0.0, db(amplitude(ch[SubBassRouter.LFE], FS / 2, FS, 50, FS) / 0.5), 1.0);
        assertTrue(amplitude(ch[0], FS / 2, FS, 50, FS) < 0.5 * 0.05);

        float[] l = sine(50, 0.5, FS, FS);
        float[] r = new float[FS];
        new SubBassRouter(FS, 80).sumBassMono(l, r, FS);
        assertEquals(amplitude(l, FS / 2, FS, 50, FS), amplitude(r, FS / 2, FS, 50, FS), 0.02);
    }

    @Test
    void autoMakeupKeepsLoudnessAtSixDbReduction() {
        float[] source = sine(997, 0.25, FS * 12, FS);
        float[][] data = {source.clone(), source.clone()};
        // Pegel -12 dBFS Spitze, Schwelle -20 dBFS, 4:1 ergibt 6 dB Absenkung.
        BusCompressor comp = new BusCompressor(FS, 2, -20, 4);
        comp.process(data, data[0].length);
        assertEquals(6.0, comp.gainReductionDb(), 0.7);
        LoudnessMeter in = new LoudnessMeter(FS, 2);
        LoudnessMeter out = new LoudnessMeter(FS, 2);
        in.processPlanar(new float[][] {source, source}, FS * 6, FS * 6);
        out.processPlanar(data, FS * 6, FS * 6);
        assertEquals(in.integratedLufs(), out.integratedLufs(), 0.5);
    }

    @Test
    void dcOffsetIsGoneAfter100Milliseconds() {
        float[] in = new float[FS / 2];
        java.util.Arrays.fill(in, 0.2f);
        float[] out = run(new DcBlocker(FS), in);
        for (int i = FS / 10; i < out.length; i++) {
            assertTrue(Math.abs(out[i]) < 0.001, "sample " + i + ": " + out[i]);
        }
    }
}
