package de.swfdtf.gameplay;

import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztests für {@link PlatformerAbilities} ({@code #3061}): Wall-Slide, Wall-Jump und 8-Wege-Air-Dash
 * mit Cooldown-Anzeige; die Dash-Geschwindigkeitskurve ignoriert während 150 ms die Schwerkraft und stellt
 * danach den Impuls sauber wieder her.
 */
class PlatformerAbilitiesTest {

    @Test
    void airDashIgnoresGravityFor150MillisecondsAndCleanlyRestoresMomentum() {
        List<Rect2f> floor = List.of(new Rect2f(-500, 600, 2000, 40));
        // Start in der Luft weit über dem Boden
        PlatformerAbilities body = new PlatformerAbilities(floor, 100, 200, 24, 32);
        assertFalse(body.isGrounded());
        assertTrue(body.canDash());
        assertEquals(0, body.dashCooldownRemainingMillis());

        double startY = body.y();
        PlatformerAbilities.StepEvent startEvent = body.step(
                new PlatformerAbilities.Input(1.0, 0.0, false, false, true, false));
        assertTrue(startEvent.dashed());
        assertTrue(body.isDashing());
        assertEquals(PlatformerAbilities.DASH_SPEED, body.vx(), 1.0e-6);
        assertEquals(0.0, body.vy(), 1.0e-6, "Schwerkraft muss während Dash ignoriert werden");
        assertEquals(startY, body.y(), 1.0e-6);
        assertTrue(body.dashCooldownRemainingMillis() > 0, "Cooldown-Anzeige muss aktiv sein");
        assertTrue(body.dashCooldownRatio() > 0.0);

        // 9 Frames bei 60 Hz = exakt 150 ms ohne Schwerkraft
        for (int frame = 1; frame < 9; frame++) {
            assertTrue(body.isDashing(), "Frame " + frame + " liegt innerhalb der 150 ms");
            body.step(new PlatformerAbilities.Input(0.0, 0.0, false, false, false, false));
            assertEquals(startY, body.y(), 1.0e-6, "Y darf während 150 ms Horizontal-Dash nicht absinken");
        }
        // Exakt nach 150 ms endet der Dash und stellt den Impuls sauber im Laufgeschwindigkeitsbereich wieder her
        assertFalse(body.isDashing(), "Nach 9 Frames (150 ms) muss der Dash beendet sein");
        assertTrue(Math.abs(body.vx()) <= PlatformerBody2D.RUN_SPEED + 1.0e-6,
                "Impuls nach Dash muss sauber begrenzt sein, war: " + body.vx());
        assertEquals(0.0, body.vy(), 1.0e-6);

        // Im nächsten Frame setzt die Schwerkraft wieder sauber ein
        body.step(new PlatformerAbilities.Input(0.0, 0.0, false, false, false, false));
        assertTrue(body.vy() > 0.0, "Nach dem 150-ms-Dash muss die Schwerkraft wieder wirken");
        assertTrue(body.y() > startY);

        // Zweiter Luft-Dash ist gesperrt bis Cooldown abgelaufen und Bodenkontakt wiederhergestellt
        assertFalse(body.canDash());
    }

    @Test
    void diagonalEightWayDashUsesNormalizedSpeed() {
        List<Rect2f> floor = List.of(new Rect2f(-500, 600, 2000, 40));
        PlatformerAbilities body = new PlatformerAbilities(floor, 100, 300, 24, 32);

        PlatformerAbilities.StepEvent ev = body.step(
                new PlatformerAbilities.Input(1.0, -1.0, false, false, true, false));
        assertTrue(ev.dashed());
        double speed = Math.hypot(body.vx(), body.vy());
        assertEquals(PlatformerAbilities.DASH_SPEED, speed, 1.0e-4, "8-Wege-Diagonal-Dash muss normiert sein");
        assertTrue(body.vx() > 0.0 && body.vy() < 0.0);
    }

    @Test
    void wallSlideCapsFallSpeedAndWallJumpLaunchesAwayFromWall() {
        List<Rect2f> solids = List.of(
                new Rect2f(0, 500, 400, 40),
                new Rect2f(200, 100, 24, 400)
        );
        // Direkt links an der rechten Wand (x = 200 - 24 = 176), in der Luft
        PlatformerAbilities body = new PlatformerAbilities(solids, 176, 150, 24, 32);

        // Gegen die rechte Wand drücken und fallen -> Wall-Slide kappt Fallgeschwindigkeit
        for (int i = 0; i < 30; i++) {
            body.step(PlatformerAbilities.Input.of(1.0, false, false));
        }
        assertTrue(body.isWallSliding(), "Körper muss an der Wand gleiten");
        assertEquals(1, body.wallSide());
        assertEquals(PlatformerAbilities.WALL_SLIDE_MAX_FALL, body.vy(), 1.0e-6);

        // Wall-Jump stößt von der rechten Wand nach links oben ab
        PlatformerAbilities.StepEvent jump = body.step(PlatformerAbilities.Input.of(1.0, true, true));
        assertTrue(jump.wallJumped());
        assertTrue(body.vx() < 0.0, "Wall-Jump muss von der rechten Wand nach links abstoßen");
        assertTrue(body.vy() < 0.0, "Wall-Jump muss nach oben tragen");
        assertEquals(-1, body.facing());
    }
}
