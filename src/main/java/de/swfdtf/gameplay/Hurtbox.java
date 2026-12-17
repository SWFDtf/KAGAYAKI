package de.swfdtf.gameplay;

import java.util.Objects;

/**
 * Verwundbare Form eines Ziels ({@code #4038}).
 *
 * @param targetId Ziel-Kennung
 * @param shape    Form der Hurtbox
 */
public record Hurtbox(String targetId, CollisionShape shape) {

    /**
     * Validiert die Felder.
     *
     * @throws NullPointerException bei fehlenden Feldern
     */
    public Hurtbox {
        Objects.requireNonNull(targetId, "targetId");
        Objects.requireNonNull(shape, "shape");
    }
}
