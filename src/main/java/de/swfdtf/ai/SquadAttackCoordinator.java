package de.swfdtf.ai;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Token-Budget für gleichzeitige Angriffe einer Gruppe ({@code #4442}). Je Angriffsart gibt es eine feste Zahl
 * Tokens. Ein Gegner, der ein Token erhält, greift an; alle anderen weichen auf eine Flank- oder Wartposition
 * aus. Freie Tokens werden beim nächsten {@link #assign} vergeben, sobald ein Angreifer mit {@link #release}
 * fertig ist.
 */
public final class SquadAttackCoordinator {

    /** Angriffsart, für die ein Token benötigt wird. */
    public enum AttackKind {
        /** Nahkampf. */
        MELEE,
        /** Fernkampf. */
        RANGED
    }

    /** Rolle eines Gegners im aktuellen Moment. */
    public enum Role {
        /** Hält ein Token und greift an. */
        ATTACK,
        /** Weicht seitlich auf eine Flankenposition aus. */
        FLANK,
        /** Wartet auf einer äußeren Position. */
        WAIT
    }

    private static final double ATTACK_RING = 1.5;
    private static final double FLANK_RING = 3.0;
    private static final double WAIT_RING = 6.0;

    private final Map<AttackKind, Integer> capacity = new HashMap<>();
    private final Map<Integer, AttackKind> holders = new HashMap<>();
    private final Map<Integer, Integer> slots = new HashMap<>();
    private final Map<Integer, Role> roles = new HashMap<>();
    private final List<Integer> members = new ArrayList<>();

    /**
     * Legt die Token-Anzahl je Angriffsart fest.
     *
     * @param meleeTokens gleichzeitige Nahkampfangriffe
     * @param rangedTokens gleichzeitige Fernkampfangriffe
     */
    public SquadAttackCoordinator(int meleeTokens, int rangedTokens) {
        capacity.put(AttackKind.MELEE, meleeTokens);
        capacity.put(AttackKind.RANGED, rangedTokens);
    }

    /**
     * Nimmt einen Gegner in die Gruppe auf; seine Platzierung richtet sich nach der Aufnahmereihenfolge.
     *
     * @param enemyId Gegner-ID
     */
    public void register(int enemyId) {
        if (!slots.containsKey(enemyId)) {
            slots.put(enemyId, members.size());
            members.add(enemyId);
        }
    }

    /**
     * Bestimmt die Rolle eines Gegners für diesen Schritt. Hält er bereits ein Token, bleibt er im Angriff. Sonst
     * erhält er ein freies Token oder weicht auf eine Flank- oder Wartposition aus.
     *
     * @param enemyId Gegner-ID; muss vorher mit {@link #register} aufgenommen sein
     * @param kind gewünschte Angriffsart
     * @return die neue Rolle
     * @throws IllegalArgumentException bei unbekanntem Gegner
     */
    public Role assign(int enemyId, AttackKind kind) {
        Integer slot = slots.get(enemyId);
        if (slot == null) {
            throw new IllegalArgumentException("Gegner nicht registriert: " + enemyId);
        }
        Role role;
        if (holders.containsKey(enemyId)) {
            role = Role.ATTACK;
        } else if (count(kind) < capacity.get(kind)) {
            holders.put(enemyId, kind);
            role = Role.ATTACK;
        } else {
            role = slot % 2 == 0 ? Role.FLANK : Role.WAIT;
        }
        roles.put(enemyId, role);
        return role;
    }

    /**
     * Gibt das Token eines Gegners frei, etwa nach Ende oder Tod seines Angriffs.
     *
     * @param enemyId Gegner-ID
     */
    public void release(int enemyId) {
        holders.remove(enemyId);
        roles.remove(enemyId);
    }

    /**
     * Zählt die aktuellen Angreifer einer Art.
     *
     * @param kind Angriffsart
     * @return Anzahl belegter Tokens
     */
    public int count(AttackKind kind) {
        int n = 0;
        for (AttackKind held : holders.values()) {
            if (held == kind) {
                n++;
            }
        }
        return n;
    }

    /**
     * Gibt die zugewiesene Position eines Gegners zurück: Angreifer nahe am Ziel, Flanker im mittleren Ring,
     * Wartende im äußeren Ring. Der Ring liegt im Winkel seines Platzes um den Ursprung.
     *
     * @param enemyId Gegner-ID
     * @return {@code {x, y}} um den Ursprung der Gruppe
     * @throws IllegalArgumentException bei unbekanntem Gegner
     */
    public double[] position(int enemyId) {
        Integer slot = slots.get(enemyId);
        if (slot == null) {
            throw new IllegalArgumentException("Gegner nicht registriert: " + enemyId);
        }
        Role role = roles.getOrDefault(enemyId, Role.WAIT);
        double ring = switch (role) {
            case ATTACK -> ATTACK_RING;
            case FLANK -> FLANK_RING;
            case WAIT -> WAIT_RING;
        };
        double angle = 2.0 * Math.PI * slot / Math.max(1, members.size());
        return new double[] {ring * Math.cos(angle), ring * Math.sin(angle)};
    }
}
