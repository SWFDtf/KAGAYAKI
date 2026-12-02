package de.swfdtf.audio;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für Stinger-Overlay und Phrase-Tail-Overlap ({@code #2030}).
 */
class StingerTailMixerTest {

    private static final int RATE = 48_000;
    private static final int BODY = 2 * 96_000;
    private static final int TAIL = 48_000;

    /** Sinus-Körper mit anschließendem exponentiell abklingendem "Hall"-Tail. */
    private static float[] outgoingWithTail() {
        float[] s = new float[BODY + TAIL];
        for (int i = 0; i < s.length; i++) {
            double env = i < BODY ? 0.5 : 0.5 * Math.exp(-4.0 * (i - BODY) / (double) TAIL);
            s[i] = (float) (env * Math.sin(2.0 * Math.PI * 220.0 * i / RATE));
        }
        return s;
    }

    private static float[] tone(double hz, int frames, double amp) {
        float[] s = new float[frames];
        for (int i = 0; i < frames; i++) {
            s[i] = (float) (amp * Math.sin(2.0 * Math.PI * hz * i / RATE));
        }
        return s;
    }

    /**
     * Akzeptanz {@code #2030}: Beim Auslösen eines {@code transition}-Stingers klingt der Tail des Vorgängers
     * über die volle Tail-Länge unverändert (ohne Abschneiden, ohne Fade) neben Nachfolger und Stinger weiter.
     */
    @Test
    void transitionStingerKeepsPredecessorTailForItsFullLength() {
        TempoMap grid = TempoMap.constant(new TempoMap.TimeSignature(4, 4), 120.0);
        MusicTransitionScheduler scheduler = new MusicTransitionScheduler(RATE);
        scheduler.start(MusicTransitionScheduler.MusicSegment.simple("A", grid), 0);
        MusicTransitionScheduler.MusicSegment next = MusicTransitionScheduler.MusicSegment.simple("B", grid);
        MusicTransitionScheduler.ScheduledTransition t =
                scheduler.schedule(next, MusicTransitionScheduler.Quantize.NEXT_BAR, 100_000, 0);
        assertEquals(BODY, t.switchFrame(), "A endet auf dem Takt-Raster, der Tail folgt direkt");

        float[] outgoing = outgoingWithTail();
        float[] incoming = tone(440.0, 100_000, 0.3);
        float[] stinger = tone(880.0, 20_000, 0.4);

        StingerTailMixer mixer = new StingerTailMixer(RATE);
        int a = mixer.addLayer("A", outgoing, 0, 1.0f);
        mixer.applyTransition(a, TAIL, t, incoming, stinger);
        assertEquals(t.switchFrame() + TAIL, mixer.layerEndFrame(a), "Vorgänger endet erst nach dem Tail");

        int total = BODY + TAIL + 60_000;
        float[] mixed = new float[total];
        mixer.render(0, mixed, total);

        // Referenz: nur Nachfolger und Stinger
        StingerTailMixer ref = new StingerTailMixer(RATE);
        ref.addLayer("B", incoming, t.incomingStartFrame(), 1.0f);
        ref.addStinger("S", stinger, t.switchFrame(), 1.0f);
        float[] refOnly = new float[total];
        ref.render(0, refOnly, total);

        double tailEnergy = 0.0;
        for (int i = 0; i < total; i++) {
            float residual = mixed[i] - refOnly[i];
            float expected = i < outgoing.length ? outgoing[i] : 0.0f;
            assertEquals(expected, residual, 1e-6f, "frame " + i);
            if (i >= BODY && i < BODY + TAIL) {
                tailEnergy += (double) residual * residual;
            }
        }
        assertTrue(tailEnergy > 1.0, "tail must be audible over the new attack, energy=" + tailEnergy);
        // letztes Tail-Sample ist noch nicht abgeschnitten (Wert ungleich 0), danach Stille des Vorgängers
        assertTrue(Math.abs(mixed[BODY + TAIL - 1] - refOnly[BODY + TAIL - 1]) > 0.0f);
    }

    @Test
    void immediateCrossfadeFadesOutgoingWithEqualPower() {
        TempoMap grid = TempoMap.constant(new TempoMap.TimeSignature(4, 4), 120.0);
        MusicTransitionScheduler scheduler = new MusicTransitionScheduler(RATE);
        scheduler.start(MusicTransitionScheduler.MusicSegment.simple("A", grid), 0);
        MusicTransitionScheduler.ScheduledTransition t = scheduler.schedule(
                MusicTransitionScheduler.MusicSegment.simple("B", grid),
                MusicTransitionScheduler.Quantize.IMMEDIATE_CROSSFADE, 1_000, 2_000);
        float[] one = new float[10_000];
        java.util.Arrays.fill(one, 1.0f);
        StingerTailMixer mixer = new StingerTailMixer(RATE);
        int a = mixer.addLayer("A", one, 0, 1.0f);
        mixer.applyTransition(a, TAIL, t, one, null);
        float[] out = new float[10_000];
        mixer.render(0, out, out.length);
        assertEquals(1.0f, out[500], 1e-6f);
        double mid = Math.sin(Math.PI / 2 * 0.5) + Math.cos(Math.PI / 2 * 0.5);
        assertEquals(mid, out[2_000], 1e-3);
        assertEquals(1.0f, out[5_000], 1e-6f);
    }
}
