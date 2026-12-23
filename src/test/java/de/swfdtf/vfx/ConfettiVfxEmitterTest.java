package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1575}. */
class ConfettiVfxEmitterTest {

    @Test
    void backFaceUsesDarkenedSecondaryColorWithoutCulling() {
        ConfettiVfxEmitter emitter = new ConfettiVfxEmitter(16, 3L);
        assertEquals(16, emitter.emit(16, 0f, 0f));
        float[] front = new float[3];
        float[] back = new float[3];
        emitter.setTilt(0, 0f);
        assertFalse(emitter.shade(0, front), "Tilt 0 zeigt die Vorderseite");
        emitter.setTilt(0, (float) Math.PI);
        assertTrue(emitter.shade(0, back), "Tilt pi zeigt die Rückseite");
        for (int c = 0; c < 3; c++) {
            assertEquals(ConfettiVfxEmitter.SECONDARY_DARKEN * front[c], back[c], 1e-5f,
                    "Rückseite muss mit dem Sekundärfaktor abgedunkelt sein, Kanal " + c);
        }
        for (int i = 0; i < 16; i++) {
            emitter.setTilt(i, i % 2 == 0 ? 0f : (float) Math.PI);
        }
        assertEquals(8, emitter.backFaceCount(), "Rückseiten zählen mit, nichts wird ausgesondert");
        assertEquals(16, emitter.drawnCount(), "jedes Stück wird gezeichnet, auch die Rückseiten");
    }

    @Test
    void emitterRespectsCapacityAndKeepsColorsInRange() {
        ConfettiVfxEmitter emitter = new ConfettiVfxEmitter(10, 9L);
        assertEquals(10, emitter.emit(50, 0f, 0f), "Emission ist auf die Kapazität begrenzt");
        assertEquals(0, emitter.emit(1, 0f, 0f));
        emitter.update(0.5f);
        float[] rgb = new float[3];
        for (int i = 0; i < 10; i++) {
            emitter.shade(i, rgb);
            for (float v : rgb) {
                assertTrue(v >= 0f && v <= 1f, "Farbe bleibt im Bereich");
            }
        }
        assertThrows(IllegalArgumentException.class, () -> emitter.update(0f));
        assertThrows(IndexOutOfBoundsException.class, () -> emitter.setTilt(10, 0f));
    }
}
