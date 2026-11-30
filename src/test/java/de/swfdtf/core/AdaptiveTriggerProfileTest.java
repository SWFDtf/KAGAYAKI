package de.swfdtf.core;

import de.swfdtf.core.AdaptiveTriggerProfile.Controller;
import de.swfdtf.core.AdaptiveTriggerProfile.Mode;
import de.swfdtf.core.AdaptiveTriggerProfile.Trigger;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztests für die DualSense-Adaptive-Trigger-Zustandsmaschine ({@code #2429}). */
class AdaptiveTriggerProfileTest {

    /** Weapon: Modus 0x25, Zonenmaske (1&lt;&lt;3)|(1&lt;&lt;6) = 0x0048 LE, Kraft 7 → 6, Rest 0. */
    private static final byte[] WEAPON_3_6_7 = {0x25, 0x48, 0x00, 0x06, 0, 0, 0, 0, 0, 0, 0};

    @Test
    void weaponProfileSerializesAndAppliesToExactElevenBytesForL2AndR2() {
        AdaptiveTriggerProfile weapon = AdaptiveTriggerProfile.weapon(3, 6, 7);
        assertEquals(Mode.WEAPON, weapon.mode());
        assertArrayEquals(WEAPON_3_6_7, weapon.toBytes());
        assertEquals(AdaptiveTriggerProfile.PARAMETER_BYTES, weapon.toBytes().length);

        Controller controller = new Controller();
        controller.markSent(Trigger.L2);
        controller.markSent(Trigger.R2);
        assertTrue(controller.apply(Trigger.L2, weapon));
        assertTrue(controller.apply(Trigger.R2, AdaptiveTriggerProfile.weapon(3, 6, 7)));
        assertArrayEquals(WEAPON_3_6_7, controller.parameterBytes(Trigger.L2));
        assertArrayEquals(WEAPON_3_6_7, controller.parameterBytes(Trigger.R2));
        assertTrue(controller.needsSend(Trigger.L2));
        assertTrue(controller.needsSend(Trigger.R2));

        controller.markSent(Trigger.L2);
        assertFalse(controller.apply(Trigger.L2, AdaptiveTriggerProfile.weapon(3, 6, 7)), "gleiches Profil");
        assertFalse(controller.needsSend(Trigger.L2));
        assertTrue(controller.apply(Trigger.L2, AdaptiveTriggerProfile.off()));
        assertArrayEquals(new byte[] {0x05, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0}, controller.parameterBytes(Trigger.L2));
    }

    @Test
    void otherModesUseZoneMasksAndThreeBitStrengths() {
        // Feedback ab Zone 5, Kraft 8 → aktive Zonen 5..9 (0x03E0), Stärke 7 je Zone ab Bit 15.
        byte[] feedback = AdaptiveTriggerProfile.feedback(5, 8).toBytes();
        long forces = 0;
        for (int zone = 5; zone < 10; zone++) {
            forces |= 7L << (3 * zone);
        }
        assertArrayEquals(new byte[] {0x21, (byte) 0xE0, 0x03, (byte) forces, (byte) (forces >>> 8),
            (byte) (forces >>> 16), (byte) (forces >>> 24), 0, 0, 0, 0}, feedback);

        byte[] vibration = AdaptiveTriggerProfile.vibration(0, 1, 40).toBytes();
        assertArrayEquals(new byte[] {0x26, (byte) 0xFF, 0x03, 0, 0, 0, 0, 0, 0, 40, 0}, vibration);

        AdaptiveTriggerProfile slope = AdaptiveTriggerProfile.slopeFeedback(0, 9, 1, 8);
        assertEquals(Mode.SLOPE_FEEDBACK, slope.mode());
        assertEquals(0x21, slope.toBytes()[0]);

        AdaptiveTriggerProfile multi = AdaptiveTriggerProfile.multiPosVibration(100, 0, 0, 1, 0, 0, 0, 0, 0, 0, 8);
        byte[] multiBytes = multi.toBytes();
        assertEquals(Mode.MULTI_POS_VIBRATION, multi.mode());
        assertEquals(0x26, multiBytes[0]);
        assertEquals((byte) ((1 << 2) & 0xFF), multiBytes[1]);
        assertEquals(0x02, multiBytes[2]);
        assertEquals(100, multiBytes[9]);

        assertEquals(Mode.OFF, AdaptiveTriggerProfile.weapon(3, 6, 0).mode());
        assertThrows(IllegalArgumentException.class, () -> AdaptiveTriggerProfile.weapon(1, 6, 7));
        assertThrows(IllegalArgumentException.class, () -> AdaptiveTriggerProfile.weapon(3, 3, 7));
        assertThrows(IllegalArgumentException.class, () -> AdaptiveTriggerProfile.feedback(10, 1));
        assertThrows(IllegalArgumentException.class, () -> AdaptiveTriggerProfile.feedback(0, 9));
    }
}
