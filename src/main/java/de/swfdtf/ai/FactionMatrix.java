package de.swfdtf.ai;

import java.util.Arrays;

/**
 * Fraktions-Dispositionsmatrix ({@code #4442}). Jede Richtung {@code von → zu} ist unabhängig festlegbar; eine
 * symmetrische Beziehung setzt beide Richtungen. Standard ist {@link Disposition#NEUTRAL}, die eigene Fraktion
 * ist {@link Disposition#ALLY}.
 */
public final class FactionMatrix {

    private final int size;
    private final Disposition[] table;

    /**
     * Legt eine Matrix für die angegebene Anzahl Fraktionen an.
     *
     * @param factionCount Anzahl Fraktionen, mindestens 1
     */
    public FactionMatrix(int factionCount) {
        if (factionCount < 1) {
            throw new IllegalArgumentException("factionCount < 1");
        }
        size = factionCount;
        table = new Disposition[factionCount * factionCount];
        Arrays.fill(table, Disposition.NEUTRAL);
        for (int i = 0; i < factionCount; i++) {
            table[i * factionCount + i] = Disposition.ALLY;
        }
    }

    /**
     * Setzt die Haltung einer einzelnen Richtung (asymmetrisch).
     *
     * @param from Fraktion, die die Haltung hat
     * @param to Zielfraktion
     * @param disposition Haltung
     */
    public void setDirected(int from, int to, Disposition disposition) {
        table[index(from, to)] = disposition;
    }

    /**
     * Setzt die Haltung in beide Richtungen (symmetrisch).
     *
     * @param a erste Fraktion
     * @param b zweite Fraktion
     * @param disposition Haltung
     */
    public void setSymmetric(int a, int b, Disposition disposition) {
        setDirected(a, b, disposition);
        setDirected(b, a, disposition);
    }

    /**
     * Gibt die Haltung der Richtung {@code from → to} zurück.
     *
     * @param from Fraktion, die die Haltung hat
     * @param to Zielfraktion
     * @return Haltung
     */
    public Disposition disposition(int from, int to) {
        return table[index(from, to)];
    }

    private int index(int from, int to) {
        if (from < 0 || from >= size || to < 0 || to >= size) {
            throw new IndexOutOfBoundsException("Fraktion außerhalb 0.." + (size - 1));
        }
        return from * size + to;
    }
}
