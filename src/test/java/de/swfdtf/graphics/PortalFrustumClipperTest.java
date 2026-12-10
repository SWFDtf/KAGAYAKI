package de.swfdtf.graphics;

import de.swfdtf.graphics.PortalFrustumClipper.Pass;
import de.swfdtf.graphics.PortalFrustumClipper.Plan;
import de.swfdtf.graphics.PortalSectorCuller.Aabb;
import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #3844}: Bei 3 verschachtelten offenen Portalen werden hinter Wänden liegende Sublevel-Meshes zu
 * 100 % durch den Frustum-Clipper verworfen. Die GL-Stencil-/Tiefenmaskierung belegt {@code PortalStencilGpuTest}.
 */
class PortalFrustumClipperTest {

    /** Halbe Kantenlänge des Meshes. */
    private static final double HALF = 0.3;
    private static final int PER_SECTOR = 300;

    private final List<String> hidden = new ArrayList<>();
    private final List<String> expectedVisible = new ArrayList<>();

    private static Aabb box(double cx, double cy, double cz) {
        return new Aabb(cx - HALF, cy - HALF, cz - HALF, cx + HALF, cy + HALF, cz + HALF);
    }

    /** Portal in der Ebene {@code z = zPlane} mit Halbweite {@code half} um die Achse. */
    private static double[][] portal(double zPlane, double half) {
        return new double[][]{{-half, -half, zPlane}, {half, -half, zPlane}, {half, half, zPlane},
            {-half, half, zPlane}};
    }

    /**
     * Gang entlang {@code -z}: S0 (Kamera) → P1 → S1 → P2 → S2 → P3 → S3 → P4 (geschlossen) → S4. Alle Portale
     * haben 2 m Kantenlänge. Der Sichtkegel durch Portal {@code k} hat die Steigung {@code 1 / (4 k)}.
     */
    private PortalSectorCuller corridor() {
        PortalSectorCuller culler = new PortalSectorCuller();
        int[] sectors = new int[5];
        for (int k = 0; k < 5; k++) {
            double zNear = k == 0 ? 4 : -4.0 * k;
            double zFar = -4.0 * (k + 1);
            sectors[k] = culler.addSector("S" + k, new Aabb(-10, -10, zFar, 10, 10, zNear));
        }
        for (int k = 1; k < 5; k++) {
            int portal = culler.addPortal(sectors[k - 1], sectors[k], portal(-4.0 * k, 1.0));
            if (k == 4) {
                culler.setPortalOpen(portal, false);
            }
        }
        Random rnd = new Random(3844);
        for (int k = 0; k < 5; k++) {
            double zNear = k == 0 ? 4 : -4.0 * k;
            double zFar = -4.0 * (k + 1);
            // sichtbare Meshes auf der Achse (in S0 nur die vor der Kamera)
            String visibleId = "visible-S" + k;
            culler.addMesh(sectors[k], visibleId, box(0, 0, k == 0 ? -2 : (zNear + zFar) / 2));
            // S4 liegt hinter dem geschlossenen Portal P4: auch das Mesh auf der Achse bleibt unsichtbar
            (k == 4 ? hidden : expectedVisible).add(visibleId);
            for (int i = 0; i < PER_SECTOR; i++) {
                double z = zFar + HALF + rnd.nextDouble() * (zNear - zFar - 2 * HALF);
                double slope = k == 0 ? 1.0 : 1.0 / (4.0 * Math.min(k, 3));
                // hinter der Wand: seitlich oder oberhalb/unterhalb des verengten Kegels
                double lateral = slope * Math.abs(z) + HALF * 2 + rnd.nextDouble() * 3;
                if (k == 0) {
                    z = 0.5 + rnd.nextDouble() * 3; // hinter der Kamera
                    lateral = rnd.nextDouble() * 3;
                }
                double sx = rnd.nextBoolean() ? 1 : -1;
                double sy = rnd.nextBoolean() ? 1 : -1;
                double x = rnd.nextBoolean() ? sx * lateral : 0;
                double y = x == 0 ? sy * lateral : sy * rnd.nextDouble() * 2;
                String id = "wall-S" + k + "-" + i;
                culler.addMesh(sectors[k], id, box(x, y, z));
                hidden.add(id);
            }
        }
        // Sublevel hinter dem geschlossenen Portal P4: alles auf der Sichtachse, trotzdem verworfen
        for (int i = 0; i < 20; i++) {
            String id = "closed-S4-" + i;
            culler.addMesh(sectors[4], id, box(0, 0, -17 - i * 0.1));
            hidden.add(id);
        }
        return culler;
    }

    private static Matrix4f camera() {
        return new Matrix4f().perspective((float) Math.toRadians(90), 1f, 0.1f, 100f)
                .lookAt(0f, 0f, 0f, 0f, 0f, -1f, 0f, 1f, 0f);
    }

    @Test
    void threeNestedOpenPortalsDiscardAllMeshesBehindWallsAndKeepEveryVisibleOne() {
        PortalFrustumClipper clipper = new PortalFrustumClipper(corridor());
        Plan plan = clipper.clip(camera(), 0, 0, 0);

        assertEquals(3, plan.maxDepth(), "Rekursion durch 3 offene Portale");
        assertTrue(hidden.size() >= 1000, "genug Meshes hinter Wänden: " + hidden.size());
        long leaked = hidden.stream().filter(plan.visible()::contains).count();
        assertEquals(0, leaked, "kein Mesh hinter Wänden darf gezeichnet werden");
        assertTrue(plan.discarded().containsAll(hidden), "100 % der Wand-Meshes verworfen");
        assertEquals(hidden.size(), plan.discarded().size(), "nur Wand-Meshes werden verworfen");
        assertEquals(Set.copyOf(expectedVisible), plan.visible(), "alle Meshes in Sichtlinie bleiben erhalten");
        System.out.printf("[#3844] verworfen %d/%d (100 %%), sichtbar %d, Passes %d%n", plan.discarded().size(),
                hidden.size(), plan.visible().size(), plan.passes().size());
    }

    @Test
    void passesCarryTheRecursionDepthAsStencilReference() {
        Plan plan = new PortalFrustumClipper(corridor()).clip(camera(), 0, 0, 0);
        assertEquals(4, plan.passes().size());
        for (int d = 0; d < 4; d++) {
            Pass pass = plan.passes().get(d);
            assertEquals(d, pass.depth());
            assertEquals(d, pass.stencilRef());
            assertEquals(d - 1, pass.viaPortal(), "Portal-Index entlang der Kette (Kamera-Sektor: -1)");
        }
    }

    @Test
    void closingTheMiddlePortalCutsOffEverythingBehindIt() {
        PortalSectorCuller culler = corridor();
        culler.setPortalOpen(1, false);
        Plan plan = new PortalFrustumClipper(culler).clip(camera(), 0, 0, 0);
        assertEquals(1, plan.maxDepth());
        assertTrue(plan.discarded().contains("visible-S2"));
        assertTrue(plan.discarded().contains("visible-S3"));
        assertTrue(plan.visible().contains("visible-S1"));
    }

    @Test
    void cameraOutsideEverySectorYieldsEmptyPlan() {
        Plan plan = new PortalFrustumClipper(corridor()).clip(camera(), 500, 500, 500);
        assertTrue(plan.passes().isEmpty());
        assertTrue(plan.visible().isEmpty());
        assertEquals(-1, plan.maxDepth());
    }

    @Test
    void stencilStepsIncrementInsideThePortalAndRestoreAfterwards() {
        List<PortalStencilPass.Step> steps = PortalStencilPass.steps(2);
        assertEquals(PortalStencilPass.Phase.MARK_PORTAL, steps.get(0).phase());
        assertEquals(2, steps.get(0).stencilRef());
        assertEquals(GL11.GL_INCR, steps.get(0).stencilOpPass());
        assertEquals(3, steps.get(2).stencilRef());
        assertTrue(steps.get(2).colorWrite());
        assertEquals(GL11.GL_DECR, steps.get(3).stencilOpPass());
        assertThrows(IllegalArgumentException.class, () -> PortalStencilPass.steps(-1));
        assertThrows(IllegalArgumentException.class, () -> PortalStencilPass.steps(255));
    }
}
