package de.swfdtf.ai;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Bewegt NPCs gemäß {@link DailySchedule} zwischen Ortsankern ({@code #4441}). Aktive Interrupts überschreiben den
 * Plan nach Priorität: {@link Interrupt#ALARM} vor {@link Interrupt#STORM}. Ein Zeitschritt bewegt jeden NPC
 * höchstens um {@code speed · dt}; innerhalb des Ankerradius gilt der NPC als angekommen.
 */
public final class DailyScheduler {

    /** Interrupt mit fester Priorität; eine kleinere Ordinalzahl gewinnt. */
    public enum Interrupt {
        /** Alarm: alle Bewohner suchen Schutz im Wohnhaus. */
        ALARM,
        /** Sturm: Schutz im Wirtshaus. */
        STORM
    }

    /** Minimaler Fortschritt je Schritt in Metern, der nicht als Stillstand zählt. */
    private static final double MIN_PROGRESS_M = 1e-3;

    /** Ein NPC mit Zustand und Fortschrittszähler. */
    public static final class Npc {

        private final int id;
        private double x;
        private double y;
        private Anchor target;
        private int stalledTicks;
        private int peakStalledTicks;

        private Npc(int id, double x, double y, Anchor target) {
            this.id = id;
            this.x = x;
            this.y = y;
            this.target = target;
        }

        /**
         * Gibt die NPC-ID zurück.
         *
         * @return ID
         */
        public int id() {
            return id;
        }

        /**
         * Gibt die aktuelle x-Position zurück.
         *
         * @return x
         */
        public double x() {
            return x;
        }

        /**
         * Gibt die aktuelle y-Position zurück.
         *
         * @return y
         */
        public double y() {
            return y;
        }

        /**
         * Gibt den aktuellen Zielanker zurück.
         *
         * @return Anker
         */
        public Anchor target() {
            return target;
        }

        /**
         * Gibt die Anzahl aufeinanderfolgender Schritte ohne Fortschritt zurück.
         *
         * @return Schritte
         */
        public int stalledTicks() {
            return stalledTicks;
        }

        /**
         * Gibt die längste bisher beobachtete Stillstandsphase zurück.
         *
         * @return Schritte
         */
        public int peakStalledTicks() {
            return peakStalledTicks;
        }
    }

    private final DailySchedule schedule;
    private final double[][] anchorPositions;
    private final double speedPerMinute;
    private final double arrivalRadius;
    private final Set<Interrupt> active = EnumSet.noneOf(Interrupt.class);
    private final List<Npc> npcs = new ArrayList<>();

    /**
     * Legt Plan, Ankerpositionen und Bewegung fest.
     *
     * @param schedule Tagesplan
     * @param anchorPositions Position je Anker, indiziert nach {@link Anchor#ordinal()}, je {@code {x, y}}
     * @param speedPerMinute Bewegungsgeschwindigkeit in Metern je In-Game-Minute
     * @param arrivalRadius Ankunftsradius in Metern
     */
    public DailyScheduler(DailySchedule schedule, double[][] anchorPositions,
                          double speedPerMinute, double arrivalRadius) {
        this.schedule = schedule;
        this.anchorPositions = anchorPositions;
        this.speedPerMinute = speedPerMinute;
        this.arrivalRadius = arrivalRadius;
    }

    /**
     * Fügt einen NPC an einer Startposition hinzu; sein Ziel ist der Plananker zur Startminute {@code 0}.
     *
     * @param x Startposition x
     * @param y Startposition y
     * @return der neue NPC
     */
    public Npc addNpc(double x, double y) {
        Npc npc = new Npc(npcs.size(), x, y, schedule.anchorAt(0));
        npcs.add(npc);
        return npc;
    }

    /**
     * Aktiviert oder beendet einen Interrupt.
     *
     * @param interrupt Interrupt
     * @param on {@code true} zum Aktivieren
     */
    public void setInterrupt(Interrupt interrupt, boolean on) {
        if (on) {
            active.add(interrupt);
        } else {
            active.remove(interrupt);
        }
    }

    /**
     * Gibt die NPCs in Hinzufüge-Reihenfolge zurück.
     *
     * @return unveränderliche Liste
     */
    public List<Npc> npcs() {
        return Collections.unmodifiableList(npcs);
    }

    /**
     * Führt einen Zeitschritt aus: Ziel nach Interrupt oder Plan bestimmen, dann bewegen.
     *
     * @param minuteOfDay aktuelle Minute des Tages in {@code [0, 1440)}
     * @param dtMinutes Schrittweite in In-Game-Minuten
     */
    public void step(int minuteOfDay, double dtMinutes) {
        Anchor desired = desiredAnchor(minuteOfDay);
        for (Npc npc : npcs) {
            if (desired != npc.target) {
                npc.target = desired;
                npc.stalledTicks = 0;
            }
            moveTowardTarget(npc, dtMinutes);
        }
    }

    private Anchor desiredAnchor(int minuteOfDay) {
        if (active.contains(Interrupt.ALARM)) {
            return Anchor.HOME;
        }
        if (active.contains(Interrupt.STORM)) {
            return Anchor.TAVERN;
        }
        return schedule.anchorAt(minuteOfDay);
    }

    private void moveTowardTarget(Npc npc, double dtMinutes) {
        double[] goal = anchorPositions[npc.target.ordinal()];
        double dx = goal[0] - npc.x;
        double dy = goal[1] - npc.y;
        double before = Math.hypot(dx, dy);
        if (before <= arrivalRadius) {
            npc.stalledTicks = 0;
            return;
        }
        double move = Math.min(speedPerMinute * dtMinutes, before);
        npc.x += dx / before * move;
        npc.y += dy / before * move;
        double after = Math.hypot(goal[0] - npc.x, goal[1] - npc.y);
        if (before - after >= MIN_PROGRESS_M) {
            npc.stalledTicks = 0;
        } else {
            npc.stalledTicks++;
            npc.peakStalledTicks = Math.max(npc.peakStalledTicks, npc.stalledTicks);
        }
    }
}
