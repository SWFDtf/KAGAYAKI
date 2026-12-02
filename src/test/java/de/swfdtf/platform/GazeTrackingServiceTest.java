package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests der Blickverfolgungs-Brücke ({@code #2439}). */
class GazeTrackingServiceTest {

    private static final double SIGMA = 25.0;
    private static final long DT_120_HZ = 8_333_333L;

    /** Akzeptanz Teil 1: Rauschen mit σ = 25 px wird bei Fixation auf unter 4 px Jitter geglättet. */
    @Test
    void fixationNoiseOfSigma25IsSmoothedBelow4PixelsJitter() {
        double worstRaw = 0;
        double worstFiltered = 0;
        for (int seed = 0; seed < 50; seed++) {
            Random random = new Random(seed);
            GazeTrackingService service = new GazeTrackingService();
            int samples = 1200;
            double[] x = new double[samples];
            double[] y = new double[samples];
            double[] rawX = new double[samples];
            double[] rawY = new double[samples];
            for (int i = 0; i < samples; i++) {
                rawX[i] = 960 + random.nextGaussian() * SIGMA;
                rawY[i] = 540 + random.nextGaussian() * SIGMA;
                GazeSample out = service.process(GazeSample.of(i * DT_120_HZ, rawX[i], rawY[i]));
                x[i] = out.x();
                y[i] = out.y();
            }
            int settled = 400;
            worstRaw = Math.max(worstRaw, jitter(rawX, rawY, settled));
            worstFiltered = Math.max(worstFiltered, jitter(x, y, settled));
            assertEquals(0, service.saccadeCount(), "kein Fehlalarm bei reiner Fixation (Seed " + seed + ")");
        }
        assertTrue(worstRaw > 30, "Rohdaten müssen ~σ·√2 ≈ 35 px streuen: " + worstRaw);
        assertTrue(worstFiltered < 4.0, "Jitter nach Glättung: " + worstFiltered + " px");
    }

    /** Akzeptanz Teil 2: Sakkaden über 120 px werden mit weniger als 18 ms Latenz gefolgt. */
    @Test
    void saccadesAbove120PixelsAreFollowedWithin18Milliseconds() {
        double worstLatencyMs = 0;
        for (long dt : new long[] {DT_120_HZ, 4_000_000L}) {
            for (int seed = 0; seed < 100; seed++) {
                for (double amplitude : new double[] {130, 150, 200, 400, 800}) {
                    Random random = new Random(seed * 31L + (long) amplitude);
                    GazeTrackingService service = new GazeTrackingService();
                    int fixationSamples = (int) (4_000_000_000L / dt);
                    int i = 0;
                    for (; i < fixationSamples; i++) {
                        service.process(GazeSample.of(i * dt, 500 + random.nextGaussian() * SIGMA,
                                500 + random.nextGaussian() * SIGMA));
                    }
                    long onset = i * dt;
                    double targetX = 500 + amplitude;
                    double latencyMs = Double.NaN;
                    for (int k = 0; k < 20 && Double.isNaN(latencyMs); k++, i++) {
                        GazeSample out = service.process(GazeSample.of(i * dt, targetX + random.nextGaussian() * SIGMA,
                                500 + random.nextGaussian() * SIGMA));
                        if (Math.hypot(out.x() - targetX, out.y() - 500) <= amplitude * 0.5) {
                            latencyMs = (out.timestampNanos() - onset) / 1.0e6;
                        }
                    }
                    assertTrue(latencyMs < 18.0, "Latenz " + latencyMs + " ms bei " + amplitude + " px, Seed " + seed
                            + ", dt " + dt);
                    worstLatencyMs = Math.max(worstLatencyMs, latencyMs);
                }
            }
        }
        System.out.printf("Gaze: schlechteste Sakkaden-Latenz %.2f ms (120 Hz und 250 Hz)%n", worstLatencyMs);
    }

    /** Der Dienst wählt den verfügbaren Provider mit höchster Priorität und wechselt bei Ausfall. */
    @Test
    void servicePicksBestAvailableProviderAndFailsOver() {
        SimulatedGazeProvider tobii = new SimulatedGazeProvider(GazeProvider.Kind.TOBII_STREAM_ENGINE, false);
        SimulatedGazeProvider webcam = new SimulatedGazeProvider(GazeProvider.Kind.WEBCAM);
        SimulatedGazeProvider openXr = new SimulatedGazeProvider(GazeProvider.Kind.OPENXR_EYE_GAZE);
        GazeTrackingService service = new GazeTrackingService();
        assertTrue(service.update().isEmpty(), "ohne Provider kein Ergebnis");
        service.register(webcam);
        service.register(tobii);
        assertSame(webcam, service.activeProvider().orElseThrow());
        service.register(openXr);
        assertSame(openXr, service.activeProvider().orElseThrow());

        openXr.offer(GazeSample.of(0, 100, 200));
        openXr.offer(GazeSample.of(DT_120_HZ, 102, 198));
        GazeSample first = service.update().orElseThrow();
        assertEquals(DT_120_HZ, first.timestampNanos());
        assertTrue(service.update().isEmpty(), "nichts Neues");

        openXr.close();
        assertSame(webcam, service.activeProvider().orElseThrow());
        webcam.offer(GazeSample.of(0, 900, 900));
        GazeSample afterFailover = service.update().orElseThrow();
        assertEquals(900, afterFailover.x(), 1e-9, "Filter beim Providerwechsel zurückgesetzt");
    }

    /** Ein ungültiger Messpunkt (Lidschlag) hält die letzte Position und markiert sich als ungültig. */
    @Test
    void invalidSamplesHoldLastPosition() {
        GazeTrackingService service = new GazeTrackingService();
        service.process(GazeSample.of(0, 300, 300));
        GazeSample blink = service.process(new GazeSample(DT_120_HZ, 0, 0, false));
        assertEquals(false, blink.valid());
        assertEquals(300, blink.x(), 1e-9);
    }

    private static double jitter(double[] x, double[] y, int from) {
        int n = x.length - from;
        double meanX = 0;
        double meanY = 0;
        for (int i = from; i < x.length; i++) {
            meanX += x[i];
            meanY += y[i];
        }
        meanX /= n;
        meanY /= n;
        double sum = 0;
        for (int i = from; i < x.length; i++) {
            sum += Math.pow(x[i] - meanX, 2) + Math.pow(y[i] - meanY, 2);
        }
        return Math.sqrt(sum / n);
    }
}
