package de.swfdtf.core;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Erkennt ganze Kreisbewegungen (360 und 720 Grad) mit Toleranz: sechs von acht Oktanten je Umdrehung
 * ({@code #2517}). Nicht thread-sicher.
 */
public final class CircularMotionSolver {

    private static final int[] ORDER = {6, 9, 8, 7, 4, 1, 2, 3};
    private static final int PER_TURN = 6;

    private record Step(int octant, long timeMs) {
    }

    private final int required;
    private final long windowMs;
    private final Deque<Step> steps = new ArrayDeque<>();

    /**
     * Erstellt den Erkenner.
     *
     * @param turns    1 für 360 Grad, 2 für 720 Grad
     * @param windowMs Zeitfenster für die ganze Bewegung
     */
    public CircularMotionSolver(int turns, long windowMs) {
        this.required = turns > 1 ? PER_TURN + ORDER.length : PER_TURN;
        this.windowMs = windowMs;
    }

    /**
     * Verarbeitet eine Richtung.
     *
     * @param direction Numpad-Richtung 1 bis 9
     * @param timeMs    monotone Zeit
     * @return {@code true} genau dann, wenn der Kreis vollständig wird
     */
    public boolean update(int direction, long timeMs) {
        int octant = octant(direction);
        if (octant < 0 || (!steps.isEmpty() && steps.getLast().octant() == octant)) {
            return false;
        }
        steps.add(new Step(octant, timeMs));
        while (timeMs - steps.getFirst().timeMs() > windowMs) {
            steps.removeFirst();
        }
        if (covered() >= required) {
            steps.clear();
            return true;
        }
        return false;
    }

    /** Zurückgelegte Oktanten in gleicher Drehrichtung, vom neuesten Schritt aus. */
    private int covered() {
        var newest = steps.descendingIterator();
        int previous = newest.next().octant();
        int sense = 0;
        int count = 1;
        while (newest.hasNext()) {
            int octant = newest.next().octant();
            int delta = Math.floorMod(previous - octant, ORDER.length);
            if (delta > ORDER.length / 2) {
                delta -= ORDER.length;
            }
            if (Math.abs(delta) > 2 || (sense != 0 && Integer.signum(delta) != sense)) {
                break;
            }
            sense = Integer.signum(delta);
            count += Math.abs(delta);
            previous = octant;
        }
        return count;
    }

    private static int octant(int direction) {
        for (int i = 0; i < ORDER.length; i++) {
            if (ORDER[i] == direction) {
                return i;
            }
        }
        return -1;
    }
}
