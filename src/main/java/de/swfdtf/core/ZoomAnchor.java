package de.swfdtf.core;

import org.joml.Vector2f;

/**
 * Zoom um den Mauszeiger ({@code #2553}): Die Weltkoordinate unter dem Zeiger bleibt stehen. Es gilt
 * {@code welt = kamera + bildschirm / zoom}.
 */
public final class ZoomAnchor {

    private ZoomAnchor() {
    }

    /**
     * Berechnet die Kameraposition nach dem Zoom.
     *
     * @param camera  Welt-Position der linken oberen Ecke
     * @param zoom    alter Zoom, größer als {@code 0}
     * @param newZoom neuer Zoom, größer als {@code 0}
     * @param screenX Zeiger X
     * @param screenY Zeiger Y
     * @return neue Kameraposition
     */
    public static Vector2f cameraAfterZoom(Vector2f camera, float zoom, float newZoom, float screenX, float screenY) {
        if (!(zoom > 0.0f) || !(newZoom > 0.0f)) {
            throw new IllegalArgumentException("Zoom muss positiv sein");
        }
        float shift = 1.0f / zoom - 1.0f / newZoom;
        return new Vector2f(camera.x + screenX * shift, camera.y + screenY * shift);
    }
}
