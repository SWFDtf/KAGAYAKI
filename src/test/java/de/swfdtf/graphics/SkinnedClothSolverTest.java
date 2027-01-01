package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4877}: in der Rock-Testszene durchdringt kein Stoffpartikel die Beinkapseln
 * während der Laufanimation.
 */
class SkinnedClothSolverTest {

    @Test
    void skirtNeverPenetratesMovingLegsDuringWalkCycle() {
        SkinnedClothSolver skirt = SkinnedClothSolver.createSkirt(5, 12, 0.16f, 0.28f, 0.45f, 0.95f, 0.01f);
        float dt = 1f / 60f;

        for (int frame = 0; frame < 150; frame++) {
            float phase = (float) (2.0 * Math.PI * 1.4 * frame * dt);
            float swing = 0.22f * (float) Math.sin(phase);
            XpbdBoneChain.CapsuleCollider legL = new XpbdBoneChain.CapsuleCollider(
                    -0.09f, 0.90f, 0f, -0.09f, 0.42f, swing, 0.075f);
            XpbdBoneChain.CapsuleCollider legR = new XpbdBoneChain.CapsuleCollider(
                    0.09f, 0.90f, 0f, 0.09f, 0.42f, -swing, 0.075f);
            skirt.setCapsules(List.of(legL, legR));

            skirt.step(0.6f, 0f, 1.2f, dt);

            for (int i = 12; i < skirt.particleCount(); i++) {
                float dL = skirt.distanceToCapsule(i, legL);
                float dR = skirt.distanceToCapsule(i, legR);
                assertTrue(dL >= -1e-3f,
                        "Linkes Bein durchdrungen bei Frame " + frame + " Partikel " + i + ": " + dL);
                assertTrue(dR >= -1e-3f,
                        "Rechtes Bein durchdrungen bei Frame " + frame + " Partikel " + i + ": " + dR);
            }
        }
    }
}
