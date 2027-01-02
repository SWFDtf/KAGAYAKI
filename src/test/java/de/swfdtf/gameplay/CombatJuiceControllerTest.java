package de.swfdtf.gameplay;

import de.swfdtf.math.Rect2f;
import de.swfdtf.state.SimpleStateStore;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztests für {@link CombatJuiceController} ({@code #3063}): 50-ms-Hitstop, gerichteter Rückstoß und
 * 1,0 s Blink-Unverwundbarkeit; während aktiver I-Frames werden weitere Kontaktschäden zuverlässig ignoriert.
 */
class CombatJuiceControllerTest {

    @Test
    void hitstopKnockbackAndOneSecondInvincibilityIgnoreRepeatedContactDamage() {
        CombatJuiceController juice = new CombatJuiceController();

        // Gefahr rechts vom Spieler (sourceX=300, targetX=200) -> Rückstoß nach links (vx < 0, vy < 0)
        CombatJuiceController.HitResult first = juice.onContactDamage(1, 300.0, 200.0);
        assertTrue(first.accepted());
        assertEquals(1, first.damageApplied());
        assertEquals(50, first.hitstopMillis());
        assertEquals(1000, first.invincibilityMillis());
        assertTrue(first.knockbackVx() < 0.0, "Rückstoß muss von der Gefahrenquelle wegführen");
        assertTrue(first.knockbackVy() < 0.0, "Rückstoß muss leicht aufwärts gehen");
        assertTrue(juice.isHitstopActive());
        assertTrue(juice.isInvincible());

        // 50 ms Hitstop = exakt 3 Frames bei 60 Hz eingefroren
        for (int f = 0; f < 3; f++) {
            assertFalse(juice.stepFrame(), "Hitstop muss Frame " + f + " einfrieren");
            // Weitere Kontaktschäden während Hitstop/I-Frames werden ignoriert
            CombatJuiceController.HitResult ignored = juice.onContactDamage(5, 300.0, 200.0);
            assertFalse(ignored.accepted());
            assertEquals(0, ignored.damageApplied());
        }
        assertFalse(juice.isHitstopActive(), "Nach 50 ms (3 Frames) endet der Hitstop");
        assertTrue(juice.isInvincible(), "1,0 s I-Frames sind weiterhin aktiv");
        assertTrue(juice.consumePendingKnockback(), "Rückstoßimpuls steht genau einmal bereit");
        assertFalse(juice.consumePendingKnockback());

        // Während der gesamten 1,0 s (60 Frames) I-Frames blinkt das Sprite und ignoriert jeden Schaden
        boolean sawVisible = false;
        boolean sawHidden = false;
        for (int f = 0; f < 59; f++) {
            assertTrue(juice.stepFrame());
            assertTrue(juice.isInvincible(), "I-Frames müssen in Frame " + f + " noch aktiv sein");
            sawVisible |= juice.isSpriteVisible();
            sawHidden |= !juice.isSpriteVisible();
            CombatJuiceController.HitResult ignored = juice.onContactDamage(10, 100.0, 200.0);
            assertFalse(ignored.accepted(), "Kontaktschaden in Frame " + f + " muss ignoriert werden");
            assertEquals(0, ignored.damageApplied());
        }
        assertTrue(sawVisible && sawHidden, "Blink-Unverwundbarkeit muss Sichtbarkeit umschalten");
        assertEquals(1, juice.acceptedHits());
        assertEquals(1, juice.totalDamage());
        assertEquals(62, juice.ignoredHits());

        // 60. Frame beendet 1,0 s I-Frames -> nächster Treffer wird wieder akzeptiert
        assertTrue(juice.stepFrame());
        assertFalse(juice.isInvincible());
        assertTrue(juice.isSpriteVisible());
        CombatJuiceController.HitResult second = juice.onContactDamage(2, 100.0, 200.0);
        assertTrue(second.accepted());
        assertEquals(2, second.damageApplied());
        assertTrue(second.knockbackVx() > 0.0, "Gefahr links -> Rückstoß nach rechts");
    }

    @Test
    void integratesWithPlatformerAbilitiesAndStateStore() {
        List<Rect2f> floor = List.of(new Rect2f(0, 400, 800, 40));
        CombatJuiceController juice = new CombatJuiceController();
        PlatformerAbilities body = new PlatformerAbilities(floor, null, juice, 200, 368, 24, 32);

        assertTrue(juice.onContactDamage(1, 250.0, 200.0).accepted());
        double xBefore = body.x();
        // 3 Hitstop-Frames: Position bewegt sich nicht
        for (int i = 0; i < 3; i++) {
            assertTrue(body.step(PlatformerAbilities.Input.of(1.0, false, false)).hitstopFrozen());
            assertEquals(xBefore, body.x(), 1.0e-6);
        }
        // Nach dem Hitstop greift der Rückstoß nach links oben
        assertFalse(body.step(PlatformerAbilities.Input.of(0.0, false, false)).hitstopFrozen());
        assertTrue(body.vy() < 0.0, "Rückstoß hebt den Körper ab");

        SimpleStateStore state = new SimpleStateStore();
        juice.syncToState(state, "juice_");
        CombatJuiceController restored = CombatJuiceController.fromState(state, "juice_");
        assertTrue(restored.isInvincible());
        assertFalse(restored.onContactDamage(1, 250.0, 200.0).accepted());
    }
}
