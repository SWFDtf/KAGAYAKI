package de.swfdtf.audio;

import de.swfdtf.core.EngineLogger;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DspSafetyBreakerTest {

    // Rückkopplung, die bei feedback > 1 unbegrenzt wächst.
    private static final class Feedback implements DspNode {
        private float state = 0.5f;
        private float feedback;

        @Override
        public void process(float[] input, float[] output, int frames) {
            for (int i = 0; i < frames; i++) {
                state = input[i] + feedback * state;
                output[i] = state;
            }
        }

        @Override
        public void setParameter(int paramId, float value) {
            feedback = value;
        }

        @Override
        public float getParameter(int paramId) {
            return feedback;
        }
    }

    @Test
    void runawayFeedbackIsClampedAndReportedOnce() {
        CompiledAudioGraph graph = new CompiledAudioGraph(new DspNode[] {new Feedback()}, new String[] {"echo"},
                new int[] {0}, new int[][] {{}}, 0, 256);
        EngineLogger logger = new EngineLogger();
        logger.setConsoleOutputEnabled(false);
        graph.setLogger(logger);
        graph.applyParameter(0, 0, 1.2f);
        float[] block = new float[256];
        for (int n = 0; n < 20; n++) {
            graph.renderBlock(block);
            for (float x : block) {
                assertTrue(Math.abs(x) <= CompiledAudioGraph.SAFETY_CEILING);
            }
        }
        assertEquals(1, logger.getRecentEntries(10).size());
        assertEquals("AudioLogger", logger.getRecentEntries(10).getFirst().category());
    }
}
