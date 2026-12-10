package de.swfdtf.physics;

import de.swfdtf.graphics.TerrainHoleMask;
import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #3839}, Physik-Teil: Markierte Hole-Zellen lassen Licht (Schattenstrahlen), Kamera (Strahl und
 * Kugel-Sweep) und Charakter-Collider ungehindert passieren, ohne dass die benachbarten Terrain-Quads Risse bekommen
 * (kein Treffer-Verlust bis exakt an die Lochkante, Charakter läuft auf Nachbarzellen weiter).
 */
class TerrainHoleCollisionTest {

    private static final int SAMPLES = 41;
    private static final double CELL = 1.0;
    /** Loch: Zellen {@code 16..19 × 16..19}, also Weltbereich {@code [16, 20) × [16, 20)}. */
    private static final int HOLE_FROM = 16;
    private static final int HOLE_SIZE = 4;

    private static final class Scene {
        final PhysicsWorld world = new PhysicsWorld();
        final SceneQuery query = new SceneQuery(world);
        final HeightfieldShape field;
        final TerrainHoleMask mask = new TerrainHoleMask(SAMPLES - 1, SAMPLES - 1);

        Scene(boolean withHole) {
            float[] heights = new float[SAMPLES * SAMPLES];
            for (int z = 0; z < SAMPLES; z++) {
                for (int x = 0; x < SAMPLES; x++) {
                    heights[z * SAMPLES + x] = (float) (0.05 * x);
                }
            }
            field = new HeightfieldShape(SAMPLES, SAMPLES, CELL, heights, false);
            world.createBody(field, 0.0, Vec3.ZERO, Quat.IDENTITY);
            if (withHole) {
                mask.fillRect(HOLE_FROM, HOLE_FROM, HOLE_SIZE, HOLE_SIZE, true);
                field.setHoleCells(mask::isHole);
            }
            // Höhlenboden 10 m unter dem Gelände, damit der Fall endet und die Sicht nach unten definiert ist.
            world.createBody(new BoxShape(new Vec3(40, 0.5, 40)), 0.0, new Vec3(20, -10.5, 20), Quat.IDENTITY);
        }

        double terrainTopHit(double x, double z) {
            QueryHit hit = new QueryHit();
            if (!query.raycastFirst(x, 50, z, 0, -1, 0, 100, -1, hit)) {
                return Double.NaN;
            }
            return hit.body().shape() == field ? 50 - hit.distance() : Double.NEGATIVE_INFINITY;
        }
    }

    @Test
    void cameraRayAndLightRayPassThroughHoleCellsButNeverMissNeighbourCells() {
        Scene s = new Scene(true);
        QueryHit hit = new QueryHit();
        // Kamera/Licht: ein Strahl von oben mitten durch das Loch trifft erst den Höhlenboden, nie das Gelände.
        assertTrue(s.query.raycastFirst(18.0, 30, 18.0, 0, -1, 0, 100, -1, hit));
        assertFalse(hit.body().shape() == s.field, "Strahl darf das Gelände im Loch nicht treffen");
        assertEquals(-10.0, 30 - hit.distance(), 1e-9);
        // Schattenstrahl vom Licht (oben) zu einem Punkt in der Höhle ist frei, durch Vollgelände dagegen blockiert.
        assertFalse(s.query.raycastAny(18.5, 30, 17.5, 0, -1, 0, 39.9, -1));
        assertTrue(s.query.raycastAny(10.5, 30, 10.5, 0, -1, 0, 39.9, -1));
        // Lückenlos bis zur Lochkante: 2000 Strahlen auf beiden Seiten, jeder Nachbarzellen-Strahl trifft das Gelände.
        int checked = 0;
        for (int i = 0; i < 2000; i++) {
            double offset = 1e-6 + i * (3.0 - 2e-6) / 1999.0;
            double[] xs = {HOLE_FROM - offset, HOLE_FROM + HOLE_SIZE + offset};
            for (double x : xs) {
                for (double z : new double[] {16.5, 17.0, 19.999}) {
                    double top = s.terrainTopHit(x, z);
                    assertEquals(0.05 * x, top, 1e-5, "Riss in Nachbarzelle bei x=" + x + ", z=" + z);
                    checked++;
                }
            }
            double zz = HOLE_FROM - offset;
            assertEquals(0.05 * 17.3, s.terrainTopHit(17.3, zz), 1e-5, "Riss südlich/nördlich des Lochs");
            assertEquals(0.05 * 17.3, s.terrainTopHit(17.3, HOLE_FROM + HOLE_SIZE + offset), 1e-5);
        }
        assertEquals(12000, checked);
        // Innerhalb des Lochs: kein Geländetreffer an 400 Rasterpunkten (auch auf den Zelldiagonalen).
        for (int ix = 0; ix < 20; ix++) {
            for (int iz = 0; iz < 20; iz++) {
                double x = HOLE_FROM + 0.1 + ix * 0.19;
                double z = HOLE_FROM + 0.1 + iz * 0.19;
                assertEquals(Double.NEGATIVE_INFINITY, s.terrainTopHit(x, z),
                        "Geländetreffer im Loch bei " + x + "," + z);
            }
        }
        assertTrue(Double.isNaN(s.field.heightAt(18.0, 18.0)));
        assertFalse(Double.isNaN(s.field.heightAt(15.5, 18.0)));
        // Referenz ohne Loch: der gleiche Strahl trifft das Gelände.
        Scene solid = new Scene(false);
        assertEquals(0.05 * 18.0, solid.terrainTopHit(18.0, 18.0), 1e-5);
    }

    @Test
    void cameraSphereSweepPassesThroughHoleButCollidesNextToIt() {
        Scene s = new Scene(true);
        QueryHit hit = new QueryHit();
        boolean throughHole = s.query.sphereCast(18.0, 5, 18.0, 0.5, 0, -1, 0, 30, -1, hit);
        assertTrue(throughHole);
        assertNotNull(hit.body());
        assertFalse(hit.body().shape() == s.field, "Kamera-Sweep trifft das Gelände im Loch");
        assertTrue(s.query.sphereCast(10.0, 5, 10.0, 0.5, 0, -1, 0, 30, -1, hit));
        assertTrue(hit.body().shape() == s.field, "Kamera-Sweep muss das volle Gelände treffen");
    }

    @Test
    void characterFallsThroughHoleButWalksOnAdjacentCellsWithoutCracks() {
        double dt = 1.0 / 60.0;
        // Fällt durch das Loch bis auf den Höhlenboden (y ≈ -10).
        Scene s = new Scene(true);
        CharacterController c = new CharacterController(s.query, 0.4, 1.8, new Vec3(18.0, 3.0, 18.0));
        for (int i = 0; i < 600; i++) {
            c.update(Vec3.ZERO, dt);
        }
        assertTrue(c.position().y() < -8.0, "Charakter fällt durch: y=" + c.position().y());
        assertTrue(c.isGrounded());
        // Auf Vollgelände bleibt er oben.
        Scene solid = new Scene(false);
        CharacterController on = new CharacterController(solid.query, 0.4, 1.8, new Vec3(18.0, 3.0, 18.0));
        for (int i = 0; i < 300; i++) {
            on.update(Vec3.ZERO, dt);
        }
        assertTrue(on.position().y() > 0.0 && on.isGrounded(), "Referenz ohne Loch steht: " + on.position());
        // Läuft die Lochkante (x = 15.5, Nachbarzelle 15) in Z-Richtung ab und bleibt dabei geerdet.
        Scene rim = new Scene(true);
        CharacterController walker = new CharacterController(rim.query, 0.4, 1.8, new Vec3(15.5, 3.0, 10.0));
        for (int i = 0; i < 60; i++) {
            walker.update(Vec3.ZERO, dt);
        }
        double groundY = walker.position().y();
        assertTrue(walker.isGrounded());
        int groundedFrames = 0;
        int frames = 0;
        for (int i = 0; i < 600 && walker.position().z() < 26.0; i++) {
            walker.update(new Vec3(0, 0, 3.0), dt);
            frames++;
            if (walker.isGrounded()) {
                groundedFrames++;
            }
            assertTrue(walker.position().y() > groundY - 0.5, "Charakter stürzt an der Lochkante ab: y="
                    + walker.position().y() + " z=" + walker.position().z());
        }
        assertTrue(walker.position().z() >= 26.0, "z=" + walker.position().z());
        assertTrue(groundedFrames >= frames - 3, "geerdet " + groundedFrames + "/" + frames);
    }
}
