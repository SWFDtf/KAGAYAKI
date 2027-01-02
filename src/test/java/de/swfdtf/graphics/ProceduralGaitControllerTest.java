package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4861}: ein achtbeiniges Rig läuft über unebenes Terrain ohne Bein-Penetration.
 */
class ProceduralGaitControllerTest {

    @Test
    void eightLeggedRigWalksOverUnevenTerrainWithoutPenetration() {
        ProceduralGaitController.TerrainSampler terrain = (x, z) ->
                (float) (0.25 * Math.sin(x * 1.4) * Math.cos(z * 1.1) + 0.12 * Math.sin(x * 3.2 + z * 2.1));

        List<ProceduralGaitController.LegConfig> spiderLegs = List.of(
                new ProceduralGaitController.LegConfig("L0", -0.6f, 0.6f, 0),
                new ProceduralGaitController.LegConfig("R0", 0.6f, 0.6f, 1),
                new ProceduralGaitController.LegConfig("L1", -0.75f, 0.2f, 1),
                new ProceduralGaitController.LegConfig("R1", 0.75f, 0.2f, 0),
                new ProceduralGaitController.LegConfig("L2", -0.75f, -0.2f, 0),
                new ProceduralGaitController.LegConfig("R2", 0.75f, -0.2f, 1),
                new ProceduralGaitController.LegConfig("L3", -0.6f, -0.6f, 1),
                new ProceduralGaitController.LegConfig("R3", 0.6f, -0.6f, 0));

        ProceduralGaitController gait = new ProceduralGaitController(
                spiderLegs, terrain, 0.45f, 0.28f, 0.18f, 0.20f, 0.10f);
        gait.reset(0f, 0f, 0f);

        float bodyX = 0f;
        float bodyZ = 0f;
        float velX = 0.25f;
        float velZ = 0.85f;
        float dt = 1f / 60f;
        boolean sawStep = false;
        boolean sawSlopeTilt = false;

        for (int frame = 0; frame < 300; frame++) {
            bodyX += velX * dt;
            bodyZ += velZ * dt;
            gait.update(bodyX, bodyZ, 0f, velX, velZ, dt);

            for (int i = 0; i < gait.legCount(); i++) {
                ProceduralGaitController.LegState leg = gait.legState(i);
                float ground = terrain.sampleHeight(leg.x(), leg.z());
                assertTrue(leg.y() >= ground - 1e-4f,
                        "Bein " + i + " penetriert Gelände bei Frame " + frame
                                + ": y=" + leg.y() + " < ground=" + ground);
                if (leg.stepping()) {
                    sawStep = true;
                }
            }
            ProceduralGaitController.BodyPose body = gait.bodyPose();
            assertTrue(body.heightY() > terrain.sampleHeight(bodyX, bodyZ));
            if (Math.abs(body.pitchRad()) > 0.01f || Math.abs(body.rollRad()) > 0.01f) {
                sawSlopeTilt = true;
            }
        }
        assertTrue(sawStep, "Mindestens ein Bein muss Schritte ausgeführt haben");
        assertTrue(sawSlopeTilt, "Körperneigung muss dem unebenen Terrain folgen");
    }
}
