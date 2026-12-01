package de.swfdtf.ecs;

import java.util.Objects;

/**
 * Typ einer First-Class-Relation ({@code #3450}), z. B. {@code ChildOf}, {@code EquippedIn} oder {@code Targets}.
 *
 * <p>Ein Paar {@code (RelationType, TargetEntity)} wird kompakt in 64 Bit kodiert ({@link #pair(long)}): die
 * Relation-ID belegt das Flag-Byte (Bits 56..63) des Ziel-Handles, Index und Generation des Ziels bleiben erhalten.
 * Paare sind Bestandteil des Archetype-Schlüssels; eine Entity mit {@code (ChildOf, a)} liegt daher in einem
 * anderen Archetype als eine mit {@code (ChildOf, b)}.</p>
 *
 * @param id   Relation-ID ({@code 1..}{@link #MAX_RELATION_TYPES})
 * @param name Name
 */
public record RelationType(int id, String name) {

    /** Höchste Relation-ID (Flag-Byte des Ziel-Handles; {@code 0} ist reserviert). */
    public static final int MAX_RELATION_TYPES = EntityHandle.MAX_FLAGS;

    private static final long TARGET_MASK = 0x00FF_FFFF_FFFF_FFFFL;
    private static final int ID_SHIFT = 56;

    /**
     * Validiert ID und Namen.
     *
     * @param id   Relation-ID
     * @param name Name
     * @throws IllegalArgumentException bei ID außerhalb {@code 1..MAX_RELATION_TYPES}
     */
    public RelationType {
        Objects.requireNonNull(name, "name");
        if (id < 1 || id > MAX_RELATION_TYPES) {
            throw new IllegalArgumentException("relation id out of range: " + id);
        }
    }

    /**
     * Kodiert das Paar {@code (this, target)}.
     *
     * @param target Ziel-Entity
     * @return 64-Bit-Paar-ID
     */
    public long pair(long target) {
        return ((long) id << ID_SHIFT) | (target & TARGET_MASK);
    }

    /**
     * Liefert die Relation-ID eines Paares.
     *
     * @param pair Paar-ID
     * @return Relation-ID
     */
    public static int relationId(long pair) {
        return (int) (pair >>> ID_SHIFT);
    }

    /**
     * Liefert Index und Generation des Ziels eines Paares (Flag-Byte genullt).
     *
     * @param pair Paar-ID
     * @return Ziel ohne Flags
     */
    public static long target(long pair) {
        return pair & TARGET_MASK;
    }
}
