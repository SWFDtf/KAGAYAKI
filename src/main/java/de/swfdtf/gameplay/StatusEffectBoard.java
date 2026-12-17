package de.swfdtf.gameplay;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Verwaltung der Kampfzustände ({@code #4037}) mit Tick-Hooks.
 *
 * <p>{@link #onTurnStart(Combatant)} wendet Schaden über Zeit an, entscheidet über Aktionssperren und zählt die
 * Dauer herunter. {@link #onDamageTaken(Combatant, long)} beendet Schlaf sofort. Die aufrufende Kampf-Schleife
 * muss diese Hooks an der passenden Stelle auslösen. Nicht thread-sicher.</p>
 */
public final class StatusEffectBoard {

    /**
     * Ergebnis des Zugbeginns.
     *
     * @param actionAllowed {@code false}, wenn ein Stun oder Schlaf die Aktion sperrt
     * @param dotDamage     durch Schaden über Zeit zugefügter Schaden
     */
    public record TurnStart(boolean actionAllowed, long dotDamage) {
    }

    private static final class Entry {
        private int remainingTurns;
        private final long dotPerTurn;

        private Entry(int remainingTurns, long dotPerTurn) {
            this.remainingTurns = remainingTurns;
            this.dotPerTurn = dotPerTurn;
        }
    }

    private final Map<String, EnumMap<StatusKind, Entry>> board = new HashMap<>();

    /** Erzeugt ein leeres Board. */
    public StatusEffectBoard() {
    }

    /**
     * Wendet einen Zustand an. Erneute Anwendung verlängert die Dauer auf das Maximum aus alt und neu.
     *
     * @param target     Ziel
     * @param kind       Zustand
     * @param turns      Dauer in Zügen ({@code >= 1})
     * @param dotPerTurn Schaden je Zugbeginn (nur für {@link StatusKind#BURN} und {@link StatusKind#BLEED})
     */
    public void apply(Combatant target, StatusKind kind, int turns, long dotPerTurn) {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(kind, "kind");
        if (turns < 1) {
            throw new IllegalArgumentException("turns muss >= 1 sein");
        }
        if (dotPerTurn < 0) {
            throw new IllegalArgumentException("dotPerTurn darf nicht negativ sein");
        }
        EnumMap<StatusKind, Entry> entries = board.computeIfAbsent(target.id(), id -> new EnumMap<>(StatusKind.class));
        Entry existing = entries.get(kind);
        if (existing == null) {
            entries.put(kind, new Entry(turns, dotPerTurn));
        } else {
            existing.remainingTurns = Math.max(existing.remainingTurns, turns);
        }
    }

    /**
     * Zugbeginn-Hook: wendet Schaden über Zeit an, bestimmt Aktionssperren und zählt die Dauer aller Zustände um
     * einen Zug herunter.
     *
     * @param target Ziel
     * @return Aktionsfreigabe und zugefügter Schaden über Zeit
     */
    public TurnStart onTurnStart(Combatant target) {
        Objects.requireNonNull(target, "target");
        EnumMap<StatusKind, Entry> entries = board.get(target.id());
        if (entries == null) {
            return new TurnStart(true, 0);
        }
        long dot = 0;
        for (StatusKind kind : new StatusKind[] {StatusKind.BURN, StatusKind.BLEED}) {
            Entry entry = entries.get(kind);
            if (entry != null && entry.dotPerTurn > 0) {
                dot += entry.dotPerTurn;
            }
        }
        if (dot > 0) {
            target.setHp(target.hp() - dot);
        }
        boolean allowed = !entries.containsKey(StatusKind.STUN) && !entries.containsKey(StatusKind.SLEEP);
        entries.values().forEach(entry -> entry.remainingTurns--);
        entries.values().removeIf(entry -> entry.remainingTurns <= 0);
        if (entries.isEmpty()) {
            board.remove(target.id());
        }
        return new TurnStart(allowed, dot);
    }

    /**
     * Schadens-Hook: beendet einen Schlaf sofort, sobald Schaden größer als null eintrifft.
     *
     * @param target Ziel
     * @param amount eingehender Schaden
     * @return {@code true}, wenn ein Schlaf dadurch beendet wurde
     */
    public boolean onDamageTaken(Combatant target, long amount) {
        Objects.requireNonNull(target, "target");
        EnumMap<StatusKind, Entry> entries = board.get(target.id());
        if (amount <= 0 || entries == null || entries.remove(StatusKind.SLEEP) == null) {
            return false;
        }
        if (entries.isEmpty()) {
            board.remove(target.id());
        }
        return true;
    }

    /**
     * Liefert, ob ein Zustand aktiv ist.
     *
     * @param target Ziel
     * @param kind   Zustand
     * @return {@code true}, wenn aktiv
     */
    public boolean has(Combatant target, StatusKind kind) {
        EnumMap<StatusKind, Entry> entries = board.get(target.id());
        return entries != null && entries.containsKey(kind);
    }

    /**
     * Liefert, ob das Ziel Skills einsetzen darf (kein Schweigen aktiv).
     *
     * @param target Ziel
     * @return {@code true}, wenn Skills erlaubt sind
     */
    public boolean canUseSkills(Combatant target) {
        return !has(target, StatusKind.SILENCE);
    }
}
