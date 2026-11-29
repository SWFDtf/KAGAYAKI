package de.swfdtf.world;

/**
 * Teilnehmer am Floating-Origin-Rebasing ({@code #3823}): Entities, Partikelpuffer, Physik-Bodies, Render-Matrizen.
 */
@FunctionalInterface
public interface OriginRebasable {

    /**
     * Der Weltursprung wurde um {@code (dx, dy, dz)} verschoben; alle lokalen Positionen sind um genau diesen Betrag
     * zu verringern. Die Verschiebung ist ganzzahlig quantisiert (siehe {@link OriginShiftManager}).
     *
     * @param dx Verschiebung X
     * @param dy Verschiebung Y
     * @param dz Verschiebung Z
     */
    void rebase(double dx, double dy, double dz);
}
