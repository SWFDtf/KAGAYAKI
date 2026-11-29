package de.swfdtf.audio;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für den Lock-Free-Audio-Graph-Compiler und den SPSC-Render-Thread ({@code #2022}).
 */
class AudioGraphCompilerTest {

    private static final int SAMPLE_RATE = 48_000;
    private static final int BLOCK = 256;

    /** Baut 16 Stimmen (Osz → Tiefpass → Gain), einen 15-Knoten-Mischbaum und einen Clipper = 64 Knoten. */
    private static int[] build64(AudioGraphCompiler c) {
        int[] gains = new int[16];
        for (int v = 0; v < 16; v++) {
            int osc = c.addNode("osc" + v, new DspNodes.SineOscillator(SAMPLE_RATE, 110f + 37f * v, 0.05f));
            int lp = c.addNode("lp" + v, new DspNodes.Lowpass(SAMPLE_RATE, 2000f + 100f * v, 0.707f));
            int g = c.addNode("gain" + v, new DspNodes.Gain(0.8f));
            c.connect(osc, lp);
            c.connect(lp, g);
            gains[v] = g;
        }
        int[] level = gains;
        int mixId = 0;
        while (level.length > 1) {
            int[] next = new int[level.length / 2];
            for (int i = 0; i < next.length; i++) {
                int m = c.addNode("mix" + mixId++, new DspNodes.Gain(0.9f));
                c.connect(level[2 * i], m);
                c.connect(level[2 * i + 1], m);
                next[i] = m;
            }
            level = next;
        }
        int clip = c.addNode("master_clip", new DspNodes.SoftClip(1.0f));
        c.connect(level[0], clip);
        c.setOutput(clip);
        return gains;
    }

    @Test
    void kahnOrderRespectsAllEdgesAndDetectsCycles() {
        AudioGraphCompiler c = new AudioGraphCompiler();
        build64(c);
        CompiledAudioGraph g = c.compile(BLOCK);
        assertEquals(64, g.nodeCount());
        List<String> order = g.executionOrder();
        for (int v = 0; v < 16; v++) {
            assertTrue(order.indexOf("osc" + v) < order.indexOf("lp" + v));
            assertTrue(order.indexOf("lp" + v) < order.indexOf("gain" + v));
        }
        assertEquals("master_clip", order.get(order.size() - 1));

        AudioGraphCompiler cyc = new AudioGraphCompiler();
        int a = cyc.addNode("a", new DspNodes.Gain(1f));
        int b = cyc.addNode("b", new DspNodes.Gain(1f));
        cyc.connect(a, b);
        cyc.connect(b, a);
        cyc.setOutput(b);
        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> cyc.compile(BLOCK));
        assertTrue(ex.getMessage().contains("cycle"));
    }

    @Test
    void spscRingDeliversUpdatesInOrderAndReportsFull() {
        AudioGraphCompiler c = new AudioGraphCompiler();
        int g = c.addNode("g", new DspNodes.Gain(1f));
        c.setOutput(g);
        CompiledAudioGraph graph = c.compile(16);
        SpscParameterRing ring = new SpscParameterRing(3);
        assertEquals(4, ring.capacity());
        for (int i = 0; i < 4; i++) {
            assertTrue(ring.offer(g, DspNodes.PARAM_GAIN, i));
        }
        assertFalse(ring.offer(g, DspNodes.PARAM_GAIN, 99f));
        assertEquals(4, ring.drainTo(graph));
        assertEquals(3f, graph.node(g).getParameter(DspNodes.PARAM_GAIN));
        assertEquals(0, ring.size());
    }

    /**
     * Akzeptanz {@code #2022}: 60 Sekunden Audio (11.250 Blöcke à 256 Frames bei 48 kHz) mit 64 aktiven
     * DSP-Knoten auf dem dedizierten Render-Thread – 0 Bytes GC-Allokation und 0 Buffer-Underruns, während
     * ein Steuer-Thread parallel Parameter-Updates über den SPSC-Ring schickt.
     */
    @Test
    void sixtySecondLoadTestHasZeroAllocationsAndZeroUnderruns() throws Exception {
        AudioGraphCompiler c = new AudioGraphCompiler();
        int[] gains = build64(c);
        CompiledAudioGraph graph = c.compile(BLOCK);
        SpscParameterRing ring = new SpscParameterRing(1024);
        VirtualAudioSink sink = new VirtualAudioSink(BLOCK);
        long blocks = 60L * SAMPLE_RATE / BLOCK;
        AtomicBoolean producing = new AtomicBoolean(true);
        Thread producer = new Thread(() -> {
            int k = 0;
            while (producing.get()) {
                ring.offer(gains[k % 16], DspNodes.PARAM_GAIN, 0.5f + (k % 7) * 0.05f);
                k++;
                Thread.onSpinWait();
                if ((k & 63) == 0) {
                    Thread.yield();
                }
            }
            ring.offer(gains[0], DspNodes.PARAM_GAIN, 0.25f);
        });
        producer.setDaemon(true);
        producer.start();
        AudioRenderThread render = new AudioRenderThread(graph, ring, sink, SAMPLE_RATE, 8);
        render.start(blocks, false);
        AudioRenderThread.RenderStats stats = render.awaitCompletion(120_000);
        producing.set(false);
        producer.join(5000);

        assertEquals(blocks, stats.blocksRendered());
        assertEquals(0L, stats.allocatedBytes(), "render thread must not allocate");
        assertEquals(0L, stats.underruns(), "no buffer underruns, max block ns = " + stats.maxBlockNanos());
        assertTrue(stats.parameterUpdates() > 0, "parameter updates must reach the render thread");
        assertEquals(blocks + 8, sink.blocks());
        assertFalse(sink.sawNonFinite());
        assertTrue(sink.rms() > 0.01, "graph output must be audible");
        assertTrue(sink.peak() <= 1.0f);
    }

    @Test
    void pacedModeRunsInRealTimeWithoutUnderruns() throws Exception {
        AudioGraphCompiler c = new AudioGraphCompiler();
        build64(c);
        CompiledAudioGraph graph = c.compile(BLOCK);
        VirtualAudioSink sink = new VirtualAudioSink(BLOCK);
        AudioRenderThread render = new AudioRenderThread(graph, new SpscParameterRing(16), sink, SAMPLE_RATE, 16);
        long start = System.nanoTime();
        render.start(94, true);
        AudioRenderThread.RenderStats stats = render.awaitCompletion(30_000);
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;
        assertEquals(94, stats.blocksRendered());
        assertEquals(0L, stats.underruns());
        assertTrue(elapsedMs >= 400, "paced mode must follow the block clock, took " + elapsedMs + " ms");
    }
}
