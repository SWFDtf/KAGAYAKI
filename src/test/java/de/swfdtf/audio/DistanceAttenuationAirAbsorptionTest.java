package de.swfdtf.audio;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für Distanz-Dämpfungskurve und Luftabsorption ({@code #2034}).
 */
class DistanceAttenuationAirAbsorptionTest {

    private static final float FS = 48000f;

    private static float[] noise(int frames) {
        Random rnd = new Random(2034);
        float[] x = new float[frames];
        for (int i = 0; i < frames; i++) {
            x[i] = (float) (rnd.nextGaussian() * 0.2);
        }
        return x;
    }

    private static double bandAmplitudeSum(float[] x, double fromHz, double toHz) {
        double sum = 0;
        int from = x.length / 4;
        for (double f = fromHz; f <= toHz; f += 500.0) {
            sum += Math.pow(DspTestSupport.amplitude(x, from, x.length, f, FS), 2);
        }
        return Math.sqrt(sum);
    }

    private static float[] atDistance(float[] in, double meters, double humidity) {
        AirAbsorptionFilter filter = new AirAbsorptionFilter(FS, 20.0, humidity);
        filter.jumpToDistance(meters);
        float[] out = new float[in.length];
        filter.process(in, out, in.length);
        return out;
    }

    /** Akzeptanz #2034: 80 m verliert bei feuchter Luft deutlich mehr Höhen (&gt; 8 kHz) als 5 m. */
    @Test
    void sourceAt80MetresLosesFarMoreHighFrequenciesThanAt5Metres() {
        float[] in = noise(48000);
        float[] near = atDistance(in, 5.0, 80.0);
        float[] far = atDistance(in, 80.0, 80.0);
        double inHigh = bandAmplitudeSum(in, 8500, 20000);
        double nearLossDb = -DspTestSupport.db(bandAmplitudeSum(near, 8500, 20000) / inHigh);
        double farLossDb = -DspTestSupport.db(bandAmplitudeSum(far, 8500, 20000) / inHigh);
        double lowNearDb = DspTestSupport.db(bandAmplitudeSum(near, 500, 2000) / bandAmplitudeSum(in, 500, 2000));
        double lowFarDb = DspTestSupport.db(bandAmplitudeSum(far, 500, 2000) / bandAmplitudeSum(in, 500, 2000));
        System.out.printf("#2034 hoehenverlust 5 m: %.2f dB, 80 m: %.2f dB; tiefen %.2f / %.2f dB%n",
                nearLossDb, farLossDb, lowNearDb, lowFarDb);
        assertTrue(farLossDb - nearLossDb > 10.0, "80 m muss >10 dB mehr Höhen verlieren, war "
                + (farLossDb - nearLossDb));
        assertTrue(Math.abs(lowFarDb) < 1.0, "Tiefen bleiben erhalten, waren " + lowFarDb);
    }

    @Test
    void absorptionFollowsIso9613MagnitudesAndGrowsWithFrequency() {
        double a1k = AirAbsorptionFilter.absorptionDbPerMeter(1000, 20, 70, 101.325);
        double a8k = AirAbsorptionFilter.absorptionDbPerMeter(8000, 20, 70, 101.325);
        assertEquals(0.0041, a1k, 0.0015, "1 kHz ca. 4 dB/km");
        assertTrue(a8k > 0.06 && a8k < 0.13, "8 kHz ca. 76-100 dB/km, war " + a8k * 1000);
        assertTrue(a8k > 10 * a1k);
        AirAbsorptionFilter f = new AirAbsorptionFilter(FS, 20, 70);
        assertTrue(f.cutoffForDistance(80) < f.cutoffForDistance(5));
        assertEquals(0.45 * FS, f.cutoffForDistance(0), 1e-6);
    }

    @Test
    void splineCurveIsMonotoneWithoutOvershootAndHitsControlPoints() {
        double[] d = {0, 1, 10, 50, 100};
        double[] g = {1.0, 1.0, 0.3, 0.05, 0.0};
        DistanceAttenuationCurve c = DistanceAttenuationCurve.ofSpline(d, g);
        assertEquals(1.0, c.gainAt(0), 1e-6);
        assertEquals(0.3, c.gainAt(10), 2e-3);
        assertEquals(0.05, c.gainAt(50), 2e-3);
        assertEquals(0.0, c.gainAt(500), 1e-6);
        float prev = Float.MAX_VALUE;
        for (float v : c.table()) {
            assertTrue(v <= prev + 1e-6f && v >= 0f && v <= 1f);
            prev = v;
        }
        assertThrows(IllegalArgumentException.class,
                () -> DistanceAttenuationCurve.ofSpline(new double[] {0, 1, 1}, new double[] {1, 0.5, 0}));
    }

    @Test
    void bezierCurveInterpolatesEndpointsAndMidpoint() {
        DistanceAttenuationCurve c = DistanceAttenuationCurve.ofBezier(
                new double[] {0, 25, 75, 100}, new double[] {1, 1, 0, 0});
        assertEquals(1.0, c.gainAt(0), 1e-6);
        assertEquals(0.0, c.gainAt(100), 1e-6);
        assertEquals(0.5, c.gainAt(50), 1e-2);
        assertEquals(100.0, c.maxDistance(), 0.0);
    }
}
