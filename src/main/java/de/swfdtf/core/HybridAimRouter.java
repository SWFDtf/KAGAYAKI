package de.swfdtf.core;

import org.joml.Vector2f;

/**
 * Bewegen mit dem Finger, Zielen mit dem Stift ({@code #2590}): Beide Zeiger laufen unabhängig.
 */
public final class HybridAimRouter {

    private static final float STICK_RADIUS = 110.0f;

    /** Art des Zeigers. */
    public enum Tool {
        /** Finger. */
        TOUCH,
        /** Stift. */
        STYLUS
    }

    private final Vector2f moveOrigin = new Vector2f();
    private final Vector2f movement = new Vector2f();
    private final Vector2f aimLast = new Vector2f();
    private final Vector2f aimDelta = new Vector2f();
    private int movePointer = -1;
    private int aimPointer = -1;

    /** Erzeugt den Zustand ohne Kontakte. */
    public HybridAimRouter() {
    }

    /**
     * Zeiger aufgesetzt.
     *
     * @param id   Zeiger
     * @param tool Art
     * @param x    X
     * @param y    Y
     */
    public void down(int id, Tool tool, float x, float y) {
        if (tool == Tool.TOUCH && movePointer < 0) {
            movePointer = id;
            moveOrigin.set(x, y);
        } else if (tool == Tool.STYLUS && aimPointer < 0) {
            aimPointer = id;
            aimLast.set(x, y);
        }
    }

    /**
     * Zeiger bewegt.
     *
     * @param id Zeiger
     * @param x  X
     * @param y  Y
     */
    public void move(int id, float x, float y) {
        if (id == movePointer) {
            movement.set(x, y).sub(moveOrigin).div(STICK_RADIUS);
            if (movement.lengthSquared() > 1.0f) {
                movement.normalize();
            }
        } else if (id == aimPointer) {
            aimDelta.add(x - aimLast.x, y - aimLast.y);
            aimLast.set(x, y);
        }
    }

    /**
     * Zeiger abgehoben.
     *
     * @param id Zeiger
     */
    public void up(int id) {
        if (id == movePointer) {
            movePointer = -1;
            movement.zero();
        } else if (id == aimPointer) {
            aimPointer = -1;
        }
    }

    /**
     * Liefert die Bewegung.
     *
     * @return Vektor im Einheitskreis
     */
    public Vector2f movement() {
        return new Vector2f(movement);
    }

    /**
     * Liefert und leert die seit dem letzten Aufruf gesammelte Zielbewegung.
     *
     * @return Pixel
     */
    public Vector2f consumeAimDelta() {
        Vector2f result = new Vector2f(aimDelta);
        aimDelta.zero();
        return result;
    }
}
