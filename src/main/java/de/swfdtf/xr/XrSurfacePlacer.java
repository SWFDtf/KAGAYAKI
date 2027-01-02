package de.swfdtf.xr;

import org.joml.Quaternionf;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Platziert Figuren und Requisiten auf erkannten waagerechten Raumflächen wie Böden oder Tischen ({@code #6064}).
 */
public final class XrSurfacePlacer {

    private XrSurfacePlacer() {
    }

    /**
     * Sucht die höchste waagerechte Standfläche (Boden oder Tisch) unterhalb von {@code maxSearchY}, die
     * {@code (targetX, targetZ)} umschließt, und liefert eine aufrecht stehende Pose auf genau dieser Höhe.
     *
     * @param planes     erkannte Raumflächen
     * @param targetX    gewünschte X-Koordinate in Metern
     * @param targetZ    gewünschte Z-Koordinate in Metern
     * @param maxSearchY maximale Suchhöhe in Metern
     * @param viewer     optionale Betrachterpose zur Ausrichtung der Figur (nullable)
     * @return platzierte Pose oder leer, falls keine passende Standfläche gefunden wurde
     */
    public static Optional<XrPose> placeOnSurface(List<XrRoomPlane> planes, float targetX, float targetZ,
                                                  float maxSearchY, XrPose viewer) {
        return place(planes, targetX, targetZ, maxSearchY, viewer, false);
    }

    /**
     * Platziert eine Figur ausschließlich auf einer erkannten Bodenfläche ({@link XrRoomPlane.Kind#FLOOR}).
     *
     * @param planes  erkannte Raumflächen
     * @param targetX gewünschte X-Koordinate in Metern
     * @param targetZ gewünschte Z-Koordinate in Metern
     * @param viewer  optionale Betrachterpose zur Ausrichtung (nullable)
     * @return platzierte Bodenpose oder leer
     */
    public static Optional<XrPose> placeOnFloor(List<XrRoomPlane> planes, float targetX, float targetZ,
                                                XrPose viewer) {
        return place(planes, targetX, targetZ, Float.POSITIVE_INFINITY, viewer, true);
    }

    private static Optional<XrPose> place(List<XrRoomPlane> planes, float targetX, float targetZ,
                                          float maxSearchY, XrPose viewer, boolean floorOnly) {
        Objects.requireNonNull(planes, "planes");
        XrRoomPlane best = null;
        for (XrRoomPlane plane : planes) {
            if (!plane.isHorizontalSupport()) {
                continue;
            }
            if (floorOnly && plane.kind() != XrRoomPlane.Kind.FLOOR) {
                continue;
            }
            if (plane.centerY() > maxSearchY || !plane.containsXZ(targetX, targetZ)) {
                continue;
            }
            if (best == null || plane.centerY() > best.centerY()) {
                best = plane;
            }
        }
        if (best == null) {
            return Optional.empty();
        }
        Quaternionf rot = new Quaternionf();
        if (viewer != null) {
            float dx = viewer.px() - targetX;
            float dz = viewer.pz() - targetZ;
            if (dx * dx + dz * dz > 1e-6f) {
                float yaw = (float) Math.atan2(dx, dz);
                rot.rotationY(yaw);
            }
        }
        return Optional.of(new XrPose(targetX, best.centerY(), targetZ, rot.x, rot.y, rot.z, rot.w));
    }
}
