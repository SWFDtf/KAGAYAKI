package de.swfdtf.core;

import org.joml.Vector2f;

/**
 * Zeigersteuerung allein durch Kippen des Controllers, mit Zentriertaste ({@code #2476}). Nicht thread-sicher.
 */
public final class GyroPointer {

    private final float width;
    private final float height;
    private final float pixelsPerRadian;
    private final Vector2f position;

    /**
     * Erstellt den Zeiger in der Bildmitte.
     *
     * @param width           logische Breite
     * @param height          logische Höhe
     * @param pixelsPerRadian Weg je Bogenmaß Drehung
     */
    public GyroPointer(float width, float height, float pixelsPerRadian) {
        this.width = width;
        this.height = height;
        this.pixelsPerRadian = pixelsPerRadian;
        this.position = new Vector2f(width * 0.5f, height * 0.5f);
    }

    /**
     * Bewegt den Zeiger.
     *
     * @param yawDelta   Drehung seit dem letzten Aufruf in Bogenmaß, positiv nach rechts
     * @param pitchDelta Neigung in Bogenmaß, positiv nach oben
     * @return neue Position, auf den Bildschirm begrenzt
     */
    public Vector2f move(float yawDelta, float pitchDelta) {
        if (!Float.isFinite(yawDelta) || !Float.isFinite(pitchDelta)) {
            return position();
        }
        position.x = Math.clamp(position.x + yawDelta * pixelsPerRadian, 0.0f, width);
        position.y = Math.clamp(position.y - pitchDelta * pixelsPerRadian, 0.0f, height);
        return position();
    }

    /** Setzt den Zeiger in die Bildmitte. */
    public void recenter() {
        position.set(width * 0.5f, height * 0.5f);
    }

    /**
     * Liefert die Position.
     *
     * @return Kopie der Position
     */
    public Vector2f position() {
        return new Vector2f(position);
    }
}
