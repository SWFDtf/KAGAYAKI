package de.swfdtf.graphics;

import de.swfdtf.graphics.SteeringBehaviors.Agent;
import de.swfdtf.graphics.SteeringBehaviors.Arrive;
import de.swfdtf.graphics.SteeringBehaviors.Avoid;
import de.swfdtf.graphics.SteeringBehaviors.Blender;
import de.swfdtf.graphics.SteeringBehaviors.Evade;
import de.swfdtf.graphics.SteeringBehaviors.Flee;
import de.swfdtf.graphics.SteeringBehaviors.Obstacle;
import de.swfdtf.graphics.SteeringBehaviors.Pursuit;
import de.swfdtf.graphics.SteeringBehaviors.Seek;
import de.swfdtf.math.Vec2f;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link SteeringBehaviors} gegen das Akzeptanzkriterium von {@code #1050}. */
class SteeringBehaviorsTest {

    private static final float DT = 1.0f / 60.0f;

    @Test
    void arriveAgentBrakesSmoothlyInsideSlowingRadiusWithoutOscillation() {
        Vec2f target = new Vec2f(500.0f, 0.0f);
        float slowing = 150.0f;
        Agent agent = new Agent(Vec2f.ZERO, 200.0f, 2000.0f, 1.0f, 5.0f);
        Blender blender = new Blender().add(new Arrive(() -> target, slowing, 0.5f), 1.0f);
        float prevDist = Float.MAX_VALUE;
        float prevSpeed = Float.MAX_VALUE;
        boolean inside = false;
        float lastX = 0.0f;
        for (int i = 0; i < 60 * 30; i++) {
            blender.update(agent, DT);
            float dist = agent.position().distance(target);
            assertTrue(agent.position().x() <= target.x() + 1.0e-3f, "kein Überschwingen über das Ziel");
            assertTrue(agent.velocity().x() >= -1.0e-4f, "keine Richtungsumkehr (Oszillation)");
            if (dist <= slowing) {
                if (!inside) {
                    inside = true;
                    prevSpeed = agent.velocity().length();
                }
                assertTrue(dist <= prevDist + 1.0e-4f, "Abstand wächst innerhalb des Radius nie");
                assertTrue(agent.velocity().length() <= prevSpeed + 1.0e-3f,
                        "Geschwindigkeit sinkt innerhalb des Radius monoton (glatt)");
                prevSpeed = agent.velocity().length();
            }
            prevDist = dist;
            lastX = agent.position().x();
        }
        assertTrue(inside);
        assertEquals(500.0f, lastX, 0.5f, "kommt am Ziel an");
        assertTrue(agent.velocity().length() < 0.5f, "steht am Ziel");
    }

    @Test
    void seekReachesTargetAtFullSpeed() {
        Vec2f target = new Vec2f(0.0f, 300.0f);
        Agent agent = new Agent(Vec2f.ZERO, 100.0f, 500.0f, 1.0f, 5.0f);
        Blender blender = new Blender().add(new Seek(() -> target, 0.1f), 1.0f);
        float maxSpeed = 0.0f;
        for (int i = 0; i < 60 * 10 && agent.position().distance(target) > 5.0f; i++) {
            blender.update(agent, DT);
            maxSpeed = Math.max(maxSpeed, agent.velocity().length());
        }
        assertTrue(agent.position().distance(target) <= 5.0f);
        assertEquals(100.0f, maxSpeed, 1.0f);
    }

    @Test
    void fleeIncreasesDistanceAndRespectsPanicRadius() {
        Vec2f threat = new Vec2f(10.0f, 0.0f);
        Agent agent = new Agent(Vec2f.ZERO, 100.0f, 500.0f, 1.0f, 5.0f);
        Blender blender = new Blender().add(new Flee(() -> threat, 200.0f, 0.1f), 1.0f);
        float start = agent.position().distance(threat);
        for (int i = 0; i < 120; i++) {
            blender.update(agent, DT);
        }
        assertTrue(agent.position().distance(threat) > start + 100.0f);
        Agent far = new Agent(new Vec2f(1000.0f, 0.0f), 100.0f, 500.0f, 1.0f, 5.0f);
        assertEquals(0.0f, new Flee(() -> threat, 200.0f, 0.1f).steer(far, DT).length(), 0.0f);
    }

    @Test
    void pursuitInterceptsMovingTargetFasterThanSeekAndEvadeKeepsDistance() {
        Agent quarry = new Agent(new Vec2f(300.0f, 0.0f), 60.0f, 500.0f, 1.0f, 5.0f);
        quarry.setVelocity(new Vec2f(0.0f, 60.0f));
        Agent hunter = new Agent(Vec2f.ZERO, 100.0f, 500.0f, 1.0f, 5.0f);
        Agent seeker = new Agent(Vec2f.ZERO, 100.0f, 500.0f, 1.0f, 5.0f);
        Blender pursue = new Blender().add(new Pursuit(quarry, 0.1f), 1.0f);
        Blender seek = new Blender().add(new Seek(quarry::position, 0.1f), 1.0f);
        int pursuitFrames = -1;
        int seekFrames = -1;
        for (int i = 0; i < 60 * 30 && (pursuitFrames < 0 || seekFrames < 0); i++) {
            quarry.integrate(Vec2f.ZERO, DT);
            pursue.update(hunter, DT);
            seek.update(seeker, DT);
            if (pursuitFrames < 0 && hunter.position().distance(quarry.position()) < 8.0f) {
                pursuitFrames = i;
            }
            if (seekFrames < 0 && seeker.position().distance(quarry.position()) < 8.0f) {
                seekFrames = i;
            }
        }
        assertTrue(pursuitFrames >= 0, "Pursuit fängt das Ziel ab");
        assertTrue(seekFrames < 0 || pursuitFrames < seekFrames, "Pursuit ist schneller als Seek");

        Agent prey = new Agent(new Vec2f(40.0f, 0.0f), 100.0f, 500.0f, 1.0f, 5.0f);
        Agent chaser = new Agent(Vec2f.ZERO, 80.0f, 500.0f, 1.0f, 5.0f);
        chaser.setVelocity(new Vec2f(80.0f, 0.0f));
        Blender evade = new Blender().add(new Evade(chaser, 0.1f), 1.0f);
        for (int i = 0; i < 120; i++) {
            evade.update(prey, DT);
        }
        assertTrue(prey.position().x() > 100.0f, "Evade bewegt sich vom Verfolger weg");
    }

    @Test
    void avoidSteersAroundObstacleWhileSeekingTarget() {
        Obstacle rock = new Obstacle(new Vec2f(200.0f, 0.0f), 40.0f);
        Vec2f target = new Vec2f(500.0f, 0.0f);
        Agent agent = new Agent(Vec2f.ZERO, 100.0f, 400.0f, 1.0f, 8.0f);
        Blender blender = new Blender()
                .add(new Seek(() -> target, 0.2f), 1.0f)
                .add(new Avoid(List.of(rock), 120.0f), 3.0f);
        float minClearance = Float.MAX_VALUE;
        for (int i = 0; i < 60 * 15 && agent.position().distance(target) > 10.0f; i++) {
            blender.update(agent, DT);
            minClearance = Math.min(minClearance, agent.position().distance(rock.center()) - rock.radius());
        }
        assertTrue(agent.position().distance(target) <= 10.0f, "Ziel erreicht");
        assertTrue(minClearance > 0.0f, "nie im Hindernis, Abstand " + minClearance);
    }

    @Test
    void blenderWeightsAddAndForceIsTruncatedToMaxForce() {
        Agent agent = new Agent(Vec2f.ZERO, 100.0f, 10.0f, 1.0f, 1.0f);
        Vec2f up = new Vec2f(0.0f, 1000.0f);
        Vec2f right = new Vec2f(1000.0f, 0.0f);
        Vec2f both = new Blender().add(new Seek(() -> up, 0.1f), 1.0f).add(new Seek(() -> right, 0.1f), 1.0f)
                .steer(agent, DT);
        assertEquals(10.0f, both.length(), 1.0e-3f);
        assertEquals(both.x(), both.y(), 1.0e-3f, "gleiche Gewichte ergeben die Diagonale");
        Vec2f weighted = new Blender().add(new Seek(() -> up, 0.1f), 1.0f).add(new Seek(() -> right, 0.1f), 3.0f)
                .steer(agent, DT);
        assertTrue(weighted.x() > weighted.y() * 2.0f);
    }
}
