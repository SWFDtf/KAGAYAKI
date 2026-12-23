package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1620} (Feld-Interferenz; die Kopplung an OpenAL-Quellen ist offen). */
class AcousticRippleFieldTest {

    private static final float SPEED = 100f;
    private static final float FREQUENCY = 10f;
    private static final float Y = 20f;

    @Test
    void synchronousSourcesProduceStandingWaveNodeAndAntinode() {
        AcousticRippleField field = new AcousticRippleField(SPEED);
        field.addSource(-5f, 0f, FREQUENCY);
        field.addSource(5f, 0f, FREQUENCY);
        double lo = 0;
        double hi = 100;
        for (int i = 0; i < 200; i++) {
            double mid = 0.5 * (lo + hi);
            double gap = Math.hypot(mid + 5, Y) - Math.hypot(mid - 5, Y);
            if (gap < 5.0) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        float nodeX = (float) (0.5 * (lo + hi));
        for (int step = 0; step < 16; step++) {
            float t = step * 0.0125f;
            assertEquals(0f, field.pressure(nodeX, Y, t), 1e-3f,
                    "Gangunterschied λ/2 ist ein Interferenzknoten (t=" + t + ")");
        }
        float maxAtAntinode = 0f;
        for (int step = 0; step < 400; step++) {
            maxAtAntinode = Math.max(maxAtAntinode, Math.abs(field.pressure(0f, Y, step * 0.1f / 400f)));
        }
        assertTrue(maxAtAntinode > 1.95f, "gleicher Abstand zu beiden Quellen ergibt einen Bauch der Amplitude 2");
    }

    @Test
    void levelScalesSourceAndInvalidInputIsRejected() {
        AcousticRippleField field = new AcousticRippleField(SPEED);
        int index = field.addSource(0f, 0f, FREQUENCY);
        field.setLevel(index, 0.5f);
        assertEquals(0.5f, Math.abs(field.pressure(0f, 0f, 0f)), 1e-6f);
        assertThrows(IllegalArgumentException.class, () -> field.setLevel(index, 1.5f));
        assertThrows(IllegalArgumentException.class, () -> field.addSource(0f, 0f, 0f));
        assertThrows(IllegalArgumentException.class, () -> new AcousticRippleField(0f));
    }
}
