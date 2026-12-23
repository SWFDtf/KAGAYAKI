package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1561}. */
class SdfRayLaserTest {

    @Test
    void movingObstacleInterruptsBeamInSameFrameWithoutPenetration() {
        float[] center = {10f, 0f};
        SdfRayLaser.Sdf circle = (x, y) -> (float) Math.hypot(x - center[0], y - center[1]) - 2f;
        SdfRayLaser laser = new SdfRayLaser(circle, 50f, 0);

        SdfRayLaser.Hit first = laser.fire(0f, 0f, 1f, 0f);
        assertTrue(first.hit());
        assertEquals(8f, first.length(), 0.01f, "Strahl trifft die Vorderkante bei x = 8");

        center[0] = 5f;
        SdfRayLaser.Hit moved = laser.fire(0f, 0f, 1f, 0f);
        assertTrue(moved.hit());
        assertEquals(3f, moved.length(), 0.01f, "bewegtes Hindernis muss den Strahl sofort verkürzen");

        for (float t = 0f; t < moved.length() - 0.05f; t += 0.01f) {
            assertTrue(circle.distance(t, 0f) > 0f, "Strahl darf das Hindernis nicht durchdringen bei t=" + t);
        }
    }

    @Test
    void missReturnsMaxLengthWithoutHit() {
        SdfRayLaser laser = new SdfRayLaser((x, y) -> 1000f, 12f, 0);
        SdfRayLaser.Hit miss = laser.fire(0f, 0f, 0f, 1f);
        assertFalse(miss.hit());
        assertEquals(12f, miss.length(), 1e-4f);
    }

    @Test
    void hitSpawnsSparksAtImpactPointAndGravityRemovesThem() {
        SdfRayLaser laser = new SdfRayLaser((x, y) -> x - 4f, 20f, 6);
        SdfRayLaser.Hit hit = laser.fire(0f, 5f, 1f, 0f);
        assertTrue(hit.hit());
        assertEquals(6, laser.sparks().size(), "je Treffer sparkCount Funken");
        for (SdfRayLaser.Spark s : laser.sparks()) {
            assertEquals(hit.x(), s.x(), 1e-6f, "Funke entsteht am exakten Trefferpunkt");
        }
        for (int i = 0; i < 400; i++) {
            laser.updateSparks(0.02f);
        }
        assertTrue(laser.sparks().isEmpty(), "Funken fallen zu Boden und verschwinden");
    }

    @Test
    void rejectsZeroDirectionAndInvalidConfiguration() {
        SdfRayLaser laser = new SdfRayLaser((x, y) -> 1f, 5f, 0);
        assertThrows(IllegalArgumentException.class, () -> laser.fire(0f, 0f, 0f, 0f));
        assertThrows(IllegalArgumentException.class, () -> new SdfRayLaser((x, y) -> 1f, 0f, 0));
    }
}
