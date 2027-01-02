package de.swfdtf.graphics;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4876}: {@link XpbdBoneChain} bleibt bei schnellen Drehungen stabil und durchdringt
 * keine Körperkapsel.
 */
class XpbdBoneChainTest {

    @Test
    void remainsStableUnderFastRotationAndNeverPenetratesCapsule() {
        XpbdBoneChain chain = new XpbdBoneChain(
                7, 0.12f, 0f, 1.5f, 0.25f, 0.02f, 1e-7f, 0.04f, 8);
        XpbdBoneChain.CapsuleCollider body = new XpbdBoneChain.CapsuleCollider(
                0f, 0.7f, 0f, 0f, 1.5f, 0f, 0.20f);
        chain.setCapsules(List.of(body));

        float dt = 1f / 60f;
        float spinSpeed = (float) Math.toRadians(720.0);
        for (int frame = 0; frame < 180; frame++) {
            float angle = frame * dt * spinSpeed;
            float ax = (float) Math.sin(angle) * 0.25f;
            float az = (float) Math.cos(angle) * 0.25f;
            chain.step(ax, 1.5f, az, 0f, -9.81f, 0f, dt);

            for (int i = 0; i < chain.nodeCount(); i++) {
                Vector3f p = chain.position(i);
                assertTrue(Float.isFinite(p.x) && Float.isFinite(p.y) && Float.isFinite(p.z),
                        "Instabile Position bei Frame " + frame);
                if (i > 0) {
                    float dist = chain.distanceToCapsule(i, body);
                    assertTrue(dist >= -1e-3f,
                            "Kapsel-Penetration bei Frame " + frame + " Knoten " + i + ": " + dist);
                    Vector3f prev = chain.position(i - 1);
                    float segLen = prev.distance(p);
                    assertTrue(Math.abs(segLen - chain.restLength(i - 1)) < 0.02f,
                            "Segmentlängen-Fehler zu groß: " + segLen);
                }
            }
        }
    }
}
