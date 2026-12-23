package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1547}. */
class LayeredFogVolumeTest {

    private static final int W = 48;
    private static final int H = 32;

    private static LayeredFogVolume volume() {
        LayeredFogVolume fog = new LayeredFogVolume(W, H, 4);
        fog.addLight(new LayeredFogVolume.Light(10f, 16f, 1f, 0.8f, 0.4f, 6f, 1f));
        return fog;
    }

    @Test
    void lanternTintsNearFogWarmYellowWhileDistantFogStaysCoolBlue() {
        float[] rgb = new float[3 * W * H];
        volume().render(rgb);
        int near = 3 * (16 * W + 12);
        int far = 3 * (4 * W + 42);
        assertTrue(rgb[near] > rgb[near + 2] + 0.05f, "nahe Laterne muss warm (R über B) sein");
        assertTrue(rgb[far + 2] > rgb[far] + 0.05f, "ferner Nebel muss kühl blau (B über R) bleiben");
    }

    @Test
    void renderIsDeterministicForSameTimeAndChangesWithScroll() {
        float[] first = new float[3 * W * H];
        float[] again = new float[3 * W * H];
        LayeredFogVolume fog = volume();
        fog.render(first);
        fog.render(again);
        for (int i = 0; i < first.length; i++) {
            assertEquals(first[i], again[i], 0f);
        }
        fog.setTime(5f);
        float[] scrolled = new float[3 * W * H];
        fog.render(scrolled);
        boolean changed = false;
        for (int i = 0; i < first.length && !changed; i++) {
            changed = Math.abs(first[i] - scrolled[i]) > 1e-4f;
        }
        assertTrue(changed, "Scroll muss den Nebel verschieben");
    }

    @Test
    void rejectsInvalidSizesLightsAndTimes() {
        assertThrows(IllegalArgumentException.class, () -> new LayeredFogVolume(0, 1, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new LayeredFogVolume.Light(0f, 0f, 1f, 1f, 1f, 0f, 1f));
        assertThrows(IllegalArgumentException.class, () -> volume().setTime(-1f));
        assertThrows(IllegalArgumentException.class, () -> volume().render(new float[3]));
    }
}
