package de.swfdtf.gameplay;

import java.util.Collections;
import java.util.Objects;
import java.util.SortedSet;
import java.util.TreeSet;

/**
 * Kampfteilnehmer ({@code #4025}) mit {@link StatContainer} (Stats {@link #HP}, {@link #ATTACK}, {@link #DEFENSE},
 * {@link #SPEED}), aktuellen Lebenspunkten als Ganzzahl und Statuseffekten.
 */
public final class Combatant {

    /** Stat-Name der maximalen Lebenspunkte. */
    public static final String HP = "hp";
    /** Stat-Name des Angriffs. */
    public static final String ATTACK = "attack";
    /** Stat-Name der Verteidigung. */
    public static final String DEFENSE = "defense";
    /** Stat-Name der Geschwindigkeit. */
    public static final String SPEED = "speed";

    private final String id;
    private final int team;
    private final StatContainer stats;
    private final SortedSet<String> statuses = new TreeSet<>();
    private long hp;
    private int actionCount;

    /**
     * Erzeugt einen Teilnehmer mit Basis-Stats.
     *
     * @param id      eindeutige ID
     * @param team    Team-Nummer
     * @param maxHp   maximale Lebenspunkte
     * @param attack  Angriff
     * @param defense Verteidigung
     * @param speed   Geschwindigkeit ({@code > 0})
     */
    public Combatant(String id, int team, long maxHp, double attack, double defense, double speed) {
        this.id = Objects.requireNonNull(id, "id");
        this.team = team;
        if (speed <= 0 || maxHp <= 0) {
            throw new IllegalArgumentException("speed und maxHp müssen > 0 sein");
        }
        this.stats = new StatContainer();
        stats.defineBase(HP, maxHp);
        stats.defineBase(ATTACK, attack);
        stats.defineBase(DEFENSE, defense);
        stats.defineBase(SPEED, speed);
        this.hp = maxHp;
    }

    /**
     * Liefert die ID.
     *
     * @return ID
     */
    public String id() {
        return id;
    }

    /**
     * Liefert das Team.
     *
     * @return Team-Nummer
     */
    public int team() {
        return team;
    }

    /**
     * Liefert die Stats.
     *
     * @return Stat-Container
     */
    public StatContainer stats() {
        return stats;
    }

    /**
     * Liefert einen Stat-Endwert ganzzahlig abgerundet.
     *
     * @param name Stat-Name
     * @return Wert
     */
    public long stat(String name) {
        return (long) Math.floor(stats.get(name));
    }

    /**
     * Liefert die aktuellen Lebenspunkte.
     *
     * @return Lebenspunkte
     */
    public long hp() {
        return hp;
    }

    /**
     * Setzt die Lebenspunkte (begrenzt auf {@code 0..maxHp}).
     *
     * @param value neue Lebenspunkte
     */
    public void setHp(long value) {
        hp = Math.max(0, Math.min(stat(HP), value));
    }

    /**
     * Liefert, ob der Teilnehmer kampffähig ist.
     *
     * @return {@code true}, wenn {@code hp > 0}
     */
    public boolean alive() {
        return hp > 0;
    }

    /**
     * Liefert die aktiven Statuseffekte (sortiert, unveränderlich).
     *
     * @return Statuseffekte
     */
    public SortedSet<String> statuses() {
        return Collections.unmodifiableSortedSet(statuses);
    }

    /**
     * Fügt einen Statuseffekt hinzu.
     *
     * @param status Name
     * @return {@code true}, wenn neu
     */
    public boolean addStatus(String status) {
        return statuses.add(status);
    }

    /**
     * Entfernt einen Statuseffekt.
     *
     * @param status Name
     * @return {@code true}, wenn vorhanden
     */
    public boolean removeStatus(String status) {
        return statuses.remove(status);
    }

    /**
     * Liefert die Anzahl bisher ausgeführter Aktionen.
     *
     * @return Aktionen
     */
    public int actionCount() {
        return actionCount;
    }

    void incrementActionCount() {
        actionCount++;
    }
}
