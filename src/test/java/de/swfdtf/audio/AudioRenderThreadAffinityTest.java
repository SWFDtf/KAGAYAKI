package de.swfdtf.audio;

import de.swfdtf.core.ThreadAffinity;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifiziert die Einbindung von {@link ThreadAffinity} in {@link AudioRenderThread} ({@code #3444}).
 */
class AudioRenderThreadAffinityTest {

    private static final Set<ThreadAffinity.Status> DOCUMENTED_FALLBACKS = EnumSet.of(
            ThreadAffinity.Status.NATIVE_UNAVAILABLE,
            ThreadAffinity.Status.CALL_FAILED,
            ThreadAffinity.Status.UNSUPPORTED_PLATFORM,
            ThreadAffinity.Status.DISABLED);

    @Test
    void audioRenderThreadAppliesAudioWorkerAffinityWithoutAllocatingInRenderLoop() throws Exception {
        AudioGraphCompiler compiler = new AudioGraphCompiler();
        int osc = compiler.addNode("osc", new DspNodes.SineOscillator(48_000f, 440.0f, 0.5f));
        compiler.setOutput(osc);
        CompiledAudioGraph graph = compiler.compile(256);
        SpscParameterRing ring = new SpscParameterRing(64);
        VirtualAudioSink sink = new VirtualAudioSink(256);

        try (AudioRenderThread renderThread = new AudioRenderThread(graph, ring, sink, 48_000, 2)) {
            renderThread.start(20, false);
            AudioRenderThread.RenderStats stats = renderThread.awaitCompletion(5_000);
            assertEquals(20L, stats.blocksRendered());
            assertTrue(stats.allocatedBytes() <= 0L,
                    "affinity pinning must happen before loop measurement, allocated=" + stats.allocatedBytes());
            ThreadAffinity.Result affinity = renderThread.affinityResult();
            assertNotNull(affinity, "AudioRenderThread must apply ThreadAffinity on startup");
            assertEquals(ThreadAffinity.WorkerRole.AUDIO, affinity.role());
            assertTrue(affinity.applied() || DOCUMENTED_FALLBACKS.contains(affinity.status()), affinity.toString());
        }
    }
}
