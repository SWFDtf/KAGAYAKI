package de.swfdtf.gameplay;

import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztests für {@link OneWayTileCollider} ({@code #3062}): von unten durch Einweg-Plattformen springen,
 * Landung ausschließlich bei {@code vy > 0} und vorheriger Fußposition oberhalb der Plattformkante ohne
 * Durchfallen, gezieltes Absteigen per {@code Down + Jump} sowie zerbrechliche Blöcke.
 */
class OneWayTileColliderTest {

    @Test
    void passesUpwardAndLandsOnlyWhenFallingFromAbovePlatformEdgeWithoutTunneling() {
        OneWayTileCollider collider = new OneWayTileCollider();
        // Einweg-Plattform mit Oberkante y = 300
        collider.addOneWayPlatform("plat_1", new Rect2f(100, 300, 120, 12));

        // 1. Aufwärtsbewegung (vy < 0) von unten durch die Plattform passiert ungehindert
        OneWayTileCollider.VerticalResolution rising = collider.resolveVertical(
                120, 290, 275, 24, 32, -480.0, false);
        assertFalse(rising.landed(), "Aufwärtsbewegung darf nicht an Einweg-Plattform hängen bleiben");
        assertEquals(275.0, rising.y(), 1.0e-6);
        assertEquals(-480.0, rising.vy(), 1.0e-6);

        // 2. Fallbewegung (vy > 0), aber vorherige Fußposition war bereits UNTERHALB der Kante (305 > 300)
        OneWayTileCollider.VerticalResolution alreadyBelow = collider.resolveVertical(
                120, 273, 285, 24, 32, 300.0, false);
        assertFalse(alreadyBelow.landed(), "Bereits unterhalb der Kante darf nicht hochgeschnappt werden");
        assertEquals(285.0, alreadyBelow.y(), 1.0e-6);

        // 3. Hohe Fallgeschwindigkeit (vy = 720) mit vorherigen Füßen oberhalb (298 <= 300),
        //    nextBottom = 328 liegt hinter der gesamten 12-px-Plattform -> kein Tunneling/Durchfallen!
        OneWayTileCollider.VerticalResolution fastFall = collider.resolveVertical(
                120, 266, 296, 24, 32, 720.0, false);
        assertTrue(fastFall.landed(), "Muss ohne Durchfallen auf der Plattformkante landen");
        assertEquals("plat_1", fastFall.landedSurfaceId());
        assertEquals(300.0 - 32.0, fastFall.y(), 1.0e-6);
        assertEquals(0.0, fastFall.vy(), 1.0e-6);
    }

    @Test
    void downPlusJumpDropsCleanlyThroughOneWayPlatformAndBreakableBlockShatters() {
        List<Rect2f> floor = List.of(new Rect2f(0, 400, 600, 40));
        OneWayTileCollider collider = new OneWayTileCollider();
        collider.addOneWayPlatform("plat_1", new Rect2f(100, 300, 120, 12));
        collider.addBreakableBlock("brick_1", new Rect2f(100, 210, 40, 24), 1);

        // Körper steht auf der Einweg-Plattform (Füße bei 300 -> y = 268)
        PlatformerAbilities body = new PlatformerAbilities(floor, collider, null, 110, 268, 24, 32);
        assertTrue(body.isGrounded());

        // Kopfstoß gegen den zerbrechlichen Block darüber zerbricht ihn
        assertFalse(collider.isBroken("brick_1"));
        body.step(PlatformerAbilities.Input.of(0.0, true, true));
        for (int i = 0; i < 15; i++) {
            body.step(PlatformerAbilities.Input.of(0.0, false, true));
        }
        assertTrue(collider.isBroken("brick_1"), "Zerbrechlicher Block muss beim Kopfstoß zerbrechen");

        // Zurück auf die Einweg-Plattform fallen lassen
        for (int i = 0; i < 40; i++) {
            body.step(PlatformerAbilities.Input.of(0.0, false, false));
        }
        assertTrue(body.isGrounded());
        assertEquals(268.0, body.y(), 1.0e-3, "Körper muss wieder auf Einweg-Plattform landen");

        // Down + Jump lässt den Körper gezielt nach unten auf den Boden bei y = 400 absteigen
        PlatformerAbilities.StepEvent drop = body.step(
                new PlatformerAbilities.Input(0.0, 1.0, true, true, false, true));
        assertTrue(drop.droppedThrough(), "Down + Jump muss Abstieg auslösen");
        for (int i = 0; i < 40; i++) {
            body.step(PlatformerAbilities.Input.of(0.0, false, false));
        }
        assertTrue(body.isGrounded());
        assertEquals(400.0 - 32.0, body.y(), 1.0e-3, "Körper muss unterhalb der Plattform am Boden landen");
    }
}
