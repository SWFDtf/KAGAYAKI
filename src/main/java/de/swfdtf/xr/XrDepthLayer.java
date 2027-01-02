package de.swfdtf.xr;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Objects;

/**
 * 2D-Figuren- oder Hintergrundebene für tiefengestaffelte Darstellung mit Parallaxe in XR ({@code #6052}).
 *
 * @param id           eindeutige Kennung der Ebene
 * @param widthMeters  Breite der Ebene in Metern (&gt; 0)
 * @param heightMeters Höhe der Ebene in Metern (&gt; 0)
 * @param depthMeters  Tiefenabstand entlang der lokalen −Z-Achse in Metern (&gt; 0)
 * @param offsetX      horizontaler Versatz auf der Ebene in Metern
 * @param offsetY      vertikaler Versatz auf der Ebene in Metern
 */
public record XrDepthLayer(String id, float widthMeters, float heightMeters, float depthMeters,
                           float offsetX, float offsetY) {

    /**
     * Prüft die Ebenenparameter.
     *
     * @param id           Kennung, nicht leer
     * @param widthMeters  Breite (&gt; 0)
     * @param heightMeters Höhe (&gt; 0)
     * @param depthMeters  Tiefe (&gt; 0)
     * @param offsetX      X-Versatz (endlich)
     * @param offsetY      Y-Versatz (endlich)
     * @throws IllegalArgumentException bei ungültigen Maßen oder leerer Kennung
     */
    public XrDepthLayer {
        Objects.requireNonNull(id, "id");
        if (id.isBlank()) {
            throw new IllegalArgumentException("Ebenenkennung darf nicht leer sein");
        }
        if (!(widthMeters > 0.0f) || !(heightMeters > 0.0f) || !(depthMeters > 0.0f)) {
            throw new IllegalArgumentException("Breite, Höhe und Tiefe müssen positiv sein");
        }
        if (!Float.isFinite(offsetX) || !Float.isFinite(offsetY)) {
            throw new IllegalArgumentException("Versätze müssen endlich sein");
        }
    }

    /**
     * Berechnet die Weltpose der Ebene relativ zum Bühnenursprung.
     *
     * @param stageOrigin Bühnenursprung (Blickrichtung −Z)
     * @return Weltpose der Ebenenmitte
     */
    public XrPose worldPose(XrPose stageOrigin) {
        Objects.requireNonNull(stageOrigin, "stageOrigin");
        Quaternionf q = new Quaternionf(
                stageOrigin.qx(), stageOrigin.qy(), stageOrigin.qz(), stageOrigin.qw());
        Vector3f worldOffset = q.transform(new Vector3f(offsetX, offsetY, -depthMeters));
        return new XrPose(
                stageOrigin.px() + worldOffset.x,
                stageOrigin.py() + worldOffset.y,
                stageOrigin.pz() + worldOffset.z,
                stageOrigin.qx(),
                stageOrigin.qy(),
                stageOrigin.qz(),
                stageOrigin.qw());
    }
}
