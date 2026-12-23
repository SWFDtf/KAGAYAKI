package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztests für {@code #1081}, {@code #1082} und {@code #1083}. */
class SecondaryMotionTest {

    private static final double DT = 1.0 / 60.0;

    @Test
    void springBoneSwingsAfterDirectionChangeAndRestsWithinOneAndAHalfSeconds() {
        Skeleton2D skeleton = new Skeleton2D();
        BoneNode2D hair = skeleton.addBone("hair", null, 40.0).setLocal(0, 0, Math.PI / 2, 1, 1);
        SpringBoneSystem2D springs = new SpringBoneSystem2D(skeleton);
        springs.attach(hair, SpringBoneSystem2D.Params.defaults());
        for (int i = 0; i < 120; i++) {
            springs.update(DT, 300, 0, 0, 0);
        }
        assertTrue(springs.isAtRest());
        double max = 0.0;
        double min = 0.0;
        for (int i = 0; i < 90; i++) {
            springs.update(DT, -300, 0, 0, 0);
            max = Math.max(max, hair.rotation() - Math.PI / 2);
            min = Math.min(min, hair.rotation() - Math.PI / 2);
        }
        assertTrue(min < -0.1 && max > 0.01, "Ausschlag und Gegenschwingen: " + min + " .. " + max);
        assertTrue(springs.isAtRest(), "nach 1,5 s vollständig in Ruhe");
        assertEquals(Math.PI / 2, hair.rotation(), 0.0);
        springs.update(DT, -300, 0, 500, 0);
        assertTrue(!springs.isAtRest(), "Wind lenkt aus");
    }

    @Test
    void twentyNodeRopeStretchesLessThanOnePercentUnderGravity() {
        VerletRope2D hanging = new VerletRope2D(0, 0, 190, 0, 20);
        hanging.pin(0, 0, 0);
        VerletRope2D bridge = new VerletRope2D(0, 0, 190, 0, 20);
        bridge.pin(0, 0, 0);
        VerletRope2D taut = new VerletRope2D(0, 0, 190, 0, 20);
        taut.pin(0, 0, 0);
        taut.pin(19, 190, 0);
        for (int i = 0; i < 600; i++) {
            bridge.pin(19, Math.max(150, 190 - i), 0);
            for (VerletRope2D rope : new VerletRope2D[] {hanging, bridge, taut}) {
                rope.step(DT);
                double stretch = rope.totalLength() / rope.restLength() - 1.0;
                assertTrue(stretch < 0.01, "Frame " + i + ": Dehnung " + stretch);
            }
        }
        assertTrue(bridge.y(10) > 30.0, "Seil hängt unter Schwerkraft durch: " + bridge.y(10));
        assertEquals(150.0, bridge.x(19), 0.0);
    }

    @Test
    void fiftyBoidsKeepTheSeparationRadiusAfterSettling() {
        Flocking2D flock = new Flocking2D(new Flocking2D.Config(10.0, 80.0, 270.0, 1.5, 1.0, 1.0, 60.0, 200.0));
        Random random = new Random(1083);
        for (int i = 0; i < 50; i++) {
            flock.add(random.nextDouble() * 60, random.nextDouble() * 60,
                    random.nextDouble() * 40 - 20, random.nextDouble() * 40 - 20);
        }
        for (int i = 0; i < 1200; i++) {
            flock.step(DT);
            if (i >= 120) {
                assertTrue(flock.minDistance() >= 10.0, "Frame " + i + ": " + flock.minDistance());
            }
        }
    }
}
