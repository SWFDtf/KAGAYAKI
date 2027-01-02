package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** {@code #2717}: Marken schwingen mit ihrem Grundzeichen. */
class Chapter9AnimatedClusterTest {

    @Test
    void marksKeepTheirOffsetToTheBaseWhileWavingAndShaking() {
        // e + kombinierender Akut, Lam + Fatha + Schadda
        String text = "e\u0301 \u0644\u064E\u0651x";
        for (double t = 0.0; t < 2.0; t += 0.13) {
            assertArrayEquals(offset(text, 0, t), offset(text, 1, t));
            assertArrayEquals(offset(text, 3, t), offset(text, 4, t));
            assertArrayEquals(offset(text, 3, t), offset(text, 5, t));
        }
        assertFalse(java.util.Arrays.equals(offset(text, 0, 0.5), offset(text, 6, 0.5)));
    }

    private static float[] offset(String text, int index, double time) {
        return StyledTextLayout.animationOffset(text, index, true, true, 32.0f, time);
    }
}
