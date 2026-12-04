package de.swfdtf.world;

import de.swfdtf.math.Vec3;

/**
 * Spezialverbindung eines NavMeshs außerhalb der Polygonnachbarschaft ({@code #4436}): Sprung, Leiter, Seilrutsche
 * oder Tür. Ein Link kann bidirektional oder gerichtet ({@code start} → {@code end}) sein, verlangt eine
 * Fähigkeits-Bitmaske des Agenten und verursacht zusätzliche Traversalkosten.
 *
 * @param kind          Art der Verbindung
 * @param start         Startpunkt (Weltkoordinaten)
 * @param end           Endpunkt (Weltkoordinaten)
 * @param bidirectional {@code true}: auch von {@code end} nach {@code start} nutzbar
 * @param requiredFlags Fähigkeits-Bits (z. B. {@link #CAN_JUMP}), die ein Agent <em>alle</em> besitzen muss
 * @param extraCost     zusätzliche Kosten für die Traversierung (zur Streckenlänge addiert, nicht negativ)
 */
public record OffMeshLink(Kind kind, Vec3 start, Vec3 end, boolean bidirectional, int requiredFlags,
                          double extraCost) {

    /** Normales Laufen (jeder Agent). */
    public static final int WALK = 1;
    /** Agent darf springen. */
    public static final int CAN_JUMP = 1 << 1;
    /** Agent darf Leitern klettern. */
    public static final int CAN_CLIMB = 1 << 2;
    /** Agent darf Seilrutschen nutzen. */
    public static final int CAN_ZIPLINE = 1 << 3;
    /** Agent darf Türen öffnen. */
    public static final int CAN_OPEN_DOORS = 1 << 4;

    /** Art der Spezialverbindung. */
    public enum Kind {
        /** Sprung über Gräben oder von Kanten. */
        JUMP,
        /** Leiter. */
        LADDER,
        /** Seilrutsche. */
        ZIPLINE,
        /** Tür. */
        DOOR
    }

    /**
     * Prüft die Parameter.
     *
     * @param kind          Art
     * @param start         Startpunkt
     * @param end           Endpunkt
     * @param bidirectional beidseitig nutzbar
     * @param requiredFlags erforderliche Fähigkeits-Bits
     * @param extraCost     Zusatzkosten (nicht negativ)
     */
    public OffMeshLink {
        if (kind == null || start == null || end == null || !(extraCost >= 0.0)) {
            throw new IllegalArgumentException("invalid off-mesh link");
        }
    }

    /**
     * Prüft, ob ein Agent mit den angegebenen Fähigkeiten den Link nutzen darf.
     *
     * @param agentFlags Fähigkeits-Bitmaske des Agenten
     * @return {@code true}, wenn alle {@link #requiredFlags()} gesetzt sind
     */
    public boolean usableBy(int agentFlags) {
        return (agentFlags & requiredFlags) == requiredFlags;
    }
}
