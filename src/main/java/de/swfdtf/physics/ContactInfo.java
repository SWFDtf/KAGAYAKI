package de.swfdtf.physics;

import de.swfdtf.math.Vec3;

/**
 * Ergebnis der GJK/EPA-Narrowphase für ein Formpaar {@code (A, B)} ({@code #3624}).
 *
 * <p>Die Normale zeigt von {@code A} nach {@code B}. Bei Durchdringung gilt {@code pointA - pointB ≈ normal * depth}
 * ({@code pointA} ist der tiefste Punkt von A in B, {@code pointB} der tiefste Punkt von B in A); verschiebt man B um
 * {@code normal * depth}, berühren sich die Formen nur noch. Bei Trennung sind {@code pointA}/{@code pointB} die
 * nächstgelegenen Punkte.</p>
 *
 * @param intersecting {@code true}, wenn sich die Formen durchdringen oder berühren
 * @param separation   Abstand ({@code > 0} getrennt) bzw. negative Eindringtiefe
 * @param normal       Einheits-Kontaktnormale von A nach B
 * @param pointA       Welt-Kontaktpunkt auf A
 * @param pointB       Welt-Kontaktpunkt auf B
 */
public record ContactInfo(boolean intersecting, double separation, Vec3 normal, Vec3 pointA, Vec3 pointB) {

    /**
     * Eindringtiefe (0 bei Trennung).
     *
     * @return nicht negative Tiefe
     */
    public double depth() {
        return Math.max(0.0, -separation);
    }
}
