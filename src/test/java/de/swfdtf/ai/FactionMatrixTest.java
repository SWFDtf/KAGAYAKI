package de.swfdtf.ai;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Belegt die symmetrischen und asymmetrischen Dispositionen aus {@code #4442}. */
final class FactionMatrixTest {

    @Test
    void symmetricRelationSetsBothDirectionsAndDirectedRelationSetsOnlyOne() {
        FactionMatrix matrix = new FactionMatrix(3);
        matrix.setSymmetric(0, 1, Disposition.HOSTILE);
        matrix.setDirected(2, 0, Disposition.ALLY);

        assertEquals(Disposition.HOSTILE, matrix.disposition(0, 1));
        assertEquals(Disposition.HOSTILE, matrix.disposition(1, 0));
        assertEquals(Disposition.ALLY, matrix.disposition(2, 0));
        assertEquals(Disposition.NEUTRAL, matrix.disposition(0, 2), "asymmetrisch: Gegenrichtung bleibt neutral");
        assertEquals(Disposition.ALLY, matrix.disposition(1, 1), "eigene Fraktion ist verbündet");
    }
}
