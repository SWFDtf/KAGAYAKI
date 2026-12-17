package de.swfdtf.gameplay;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Frame-Auswertung eines Angriffs ({@code #4038}). Treffer sind nur während {@link AttackFrameTimeline.Phase#ACTIVE}
 * möglich, und jedes Ziel wird pro {@code hitId} höchstens einmal getroffen, auch über mehrere aktive Frames.
 * Nicht thread-sicher.
 */
public final class AttackFrameEvaluator {

    private final String hitId;
    private final AttackFrameTimeline timeline;
    private final Set<String> alreadyHit = new HashSet<>();

    /**
     * Erzeugt einen Auswerter für einen Angriff.
     *
     * @param hitId    Kennung des Angriffs
     * @param timeline Frame-Gliederung
     */
    public AttackFrameEvaluator(String hitId, AttackFrameTimeline timeline) {
        this.hitId = Objects.requireNonNull(hitId, "hitId");
        this.timeline = Objects.requireNonNull(timeline, "timeline");
    }

    /**
     * Wertet einen Frame aus und liefert neu entstandene Treffer.
     *
     * @param frame    Frame-Index
     * @param hitbox   Hitbox des Angriffs in diesem Frame
     * @param targets  gegnerische Hurtboxen
     * @return neue Treffer in diesem Frame (leer außerhalb der Active-Phase)
     */
    public List<AttackHit> evaluate(int frame, CollisionShape hitbox, List<Hurtbox> targets) {
        Objects.requireNonNull(hitbox, "hitbox");
        Objects.requireNonNull(targets, "targets");
        List<AttackHit> hits = new ArrayList<>();
        if (timeline.phaseAt(frame) != AttackFrameTimeline.Phase.ACTIVE) {
            return hits;
        }
        for (Hurtbox target : targets) {
            if (CollisionShape.overlaps(hitbox, target.shape()) && alreadyHit.add(target.targetId())) {
                hits.add(new AttackHit(hitId, target.targetId(), frame));
            }
        }
        return hits;
    }
}
