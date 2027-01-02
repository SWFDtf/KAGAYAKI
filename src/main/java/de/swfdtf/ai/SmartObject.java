package de.swfdtf.ai;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;

/**
 * Welt-Objekt mit Plätzen, die NPCs reservieren ({@code #4475}): Stuhl, Schmiede, Konsole. Der Teilbaum wird beim
 * Benutzen in einen dynamischen Platz des NPC-Baums eingesetzt ({@code BehaviorTreeRuntime.inject}). Thread-sicher.
 */
public final class SmartObject {

    /**
     * Annäherungs-Anker eines Platzes.
     *
     * @param x      Ort
     * @param z      Ort
     * @param facing Blickrichtung in Radiant
     */
    public record Anchor(double x, double z, double facing) {
    }

    private final String name;
    private final List<Anchor> anchors;
    private final BehaviorTreeProgram interaction;
    private final int[] holders;

    /**
     * Neues Objekt mit freien Plätzen.
     *
     * @param name        Name
     * @param anchors     ein Anker je Platz
     * @param interaction Teilbaum der Benutzung
     */
    public SmartObject(String name, List<Anchor> anchors, BehaviorTreeProgram interaction) {
        this.name = Objects.requireNonNull(name, "name");
        this.anchors = List.copyOf(anchors);
        this.interaction = Objects.requireNonNull(interaction, "interaction");
        this.holders = new int[this.anchors.size()];
        Arrays.fill(holders, -1);
    }

    /**
     * Name.
     *
     * @return Name
     */
    public String name() {
        return name;
    }

    /**
     * Anker eines Platzes.
     *
     * @param slot Platz
     * @return Anker
     */
    public Anchor anchor(int slot) {
        return anchors.get(slot);
    }

    /**
     * Teilbaum der Benutzung.
     *
     * @return Programm
     */
    public BehaviorTreeProgram interaction() {
        return interaction;
    }

    /**
     * Reserviert einen freien Platz. Wer schon einen hat, behält ihn.
     *
     * @param npc Kennung {@code >= 0}
     * @return Platz, leer wenn alles belegt ist
     */
    public synchronized OptionalInt reserve(int npc) {
        if (npc < 0) {
            throw new IllegalArgumentException("npc must be >= 0");
        }
        int free = -1;
        for (int i = 0; i < holders.length; i++) {
            if (holders[i] == npc) {
                return OptionalInt.of(i);
            }
            if (holders[i] < 0 && free < 0) {
                free = i;
            }
        }
        if (free < 0) {
            return OptionalInt.empty();
        }
        holders[free] = npc;
        return OptionalInt.of(free);
    }

    /**
     * Gibt die Reservierung frei, auch nach einem Abbruch.
     *
     * @param npc Kennung
     */
    public synchronized void release(int npc) {
        for (int i = 0; i < holders.length; i++) {
            if (holders[i] == npc) {
                holders[i] = -1;
            }
        }
    }
}
