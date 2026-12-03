package de.swfdtf.physics;

import java.util.Arrays;

/**
 * Wiederverwendbare Körperliste für die {@code overlap*}-Abfragen von {@link SceneQuery} ({@code #3637}).
 *
 * <p>Das interne Array wächst nur bei Bedarf; nach dem Einschwingen entstehen keine Allokationen.</p>
 */
public final class BodyList {

    private RigidBody[] bodies;
    private int size;

    /**
     * Erzeugt eine leere Liste.
     *
     * @param initialCapacity Anfangskapazität (mindestens 1)
     */
    public BodyList(int initialCapacity) {
        bodies = new RigidBody[Math.max(1, initialCapacity)];
    }

    /**
     * Anzahl der Körper.
     *
     * @return Größe
     */
    public int size() {
        return size;
    }

    /**
     * Körper {@code index} (aufsteigende Körper-ID).
     *
     * @param index Index {@code 0..size-1}
     * @return Körper
     */
    public RigidBody get(int index) {
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException(index);
        }
        return bodies[index];
    }

    /** Leert die Liste. */
    public void clear() {
        Arrays.fill(bodies, 0, size, null);
        size = 0;
    }

    /** Fügt einen Körper an. */
    void add(RigidBody body) {
        if (size == bodies.length) {
            bodies = Arrays.copyOf(bodies, size * 2);
        }
        bodies[size++] = body;
    }

    /** Sortiert nach Körper-ID (Insertion-Sort, allokationsfrei). */
    void sortById() {
        for (int i = 1; i < size; i++) {
            RigidBody key = bodies[i];
            int j = i - 1;
            while (j >= 0 && bodies[j].id() > key.id()) {
                bodies[j + 1] = bodies[j];
                j--;
            }
            bodies[j + 1] = key;
        }
    }
}
