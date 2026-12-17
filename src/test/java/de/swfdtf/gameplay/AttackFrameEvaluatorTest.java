package de.swfdtf.gameplay;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #4038}: kein Treffer in Startup und Recovery, genau ein Treffer pro HitId in Active. */
class AttackFrameEvaluatorTest {

    private static final CollisionShape HITBOX = new CollisionShape.Box(0, 0, 10, 10);
    private static final List<Hurtbox> TARGET = List.of(
            new Hurtbox("orc", new CollisionShape.Box(5, 5, 10, 10)));

    @Test
    void collisionFailsDuringStartupAndRecoveryAndHitsOnceDuringActive() {
        AttackFrameTimeline timeline = new AttackFrameTimeline(3, 2, 4);
        AttackFrameEvaluator evaluator = new AttackFrameEvaluator("slash-1", timeline);

        int hitCount = 0;
        for (int frame = 0; frame < timeline.totalFrames() + 3; frame++) {
            List<AttackHit> hits = evaluator.evaluate(frame, HITBOX, TARGET);
            AttackFrameTimeline.Phase phase = timeline.phaseAt(frame);
            if (phase != AttackFrameTimeline.Phase.ACTIVE) {
                assertTrue(hits.isEmpty(), "kein Treffer in Phase " + phase + " (Frame " + frame + ")");
            }
            hitCount += hits.size();
        }

        assertEquals(1, hitCount, "genau ein Treffer pro HitId über alle Active-Frames");
    }

    @Test
    void hitRecordsTheActiveFrameAndHitIdAndTarget() {
        AttackFrameTimeline timeline = new AttackFrameTimeline(3, 2, 4);
        AttackFrameEvaluator evaluator = new AttackFrameEvaluator("slash-1", timeline);

        assertTrue(evaluator.evaluate(2, HITBOX, TARGET).isEmpty(), "letzter Startup-Frame trifft nicht");
        List<AttackHit> hits = evaluator.evaluate(3, HITBOX, TARGET);

        assertEquals(List.of(new AttackHit("slash-1", "orc", 3)), hits);
    }

    @Test
    void nonOverlappingHurtboxIsNotHit() {
        AttackFrameEvaluator evaluator = new AttackFrameEvaluator("slash-2", new AttackFrameTimeline(0, 5, 0));
        List<Hurtbox> far = List.of(new Hurtbox("elf", new CollisionShape.Box(100, 100, 5, 5)));

        assertTrue(evaluator.evaluate(0, HITBOX, far).isEmpty());
    }

    @Test
    void circleAndBoxOverlapUsesClosestPoint() {
        CollisionShape box = new CollisionShape.Box(0, 0, 10, 10);

        assertTrue(CollisionShape.overlaps(new CollisionShape.Circle(12, 5, 3), box), "Kreis ragt in die Box");
        assertFalse(CollisionShape.overlaps(new CollisionShape.Circle(14, 5, 3), box), "Kreis weit genug entfernt");
        assertFalse(CollisionShape.overlaps(new CollisionShape.Circle(13, 5, 3), box), "Berührung ohne Fläche");
        assertTrue(CollisionShape.overlaps(box, new CollisionShape.Circle(12, 5, 3)), "symmetrisch");
    }

    @Test
    void secondAttackWithOtherHitIdCanHitSameTargetAgain() {
        AttackFrameTimeline timeline = new AttackFrameTimeline(0, 1, 0);
        AttackFrameEvaluator first = new AttackFrameEvaluator("a", timeline);
        AttackFrameEvaluator second = new AttackFrameEvaluator("b", timeline);

        assertEquals(1, first.evaluate(0, HITBOX, TARGET).size());
        assertEquals(1, second.evaluate(0, HITBOX, TARGET).size(), "neue HitId trifft erneut");
        assertTrue(first.evaluate(0, HITBOX, TARGET).isEmpty(), "gleiche HitId trifft nicht erneut");
    }
}
