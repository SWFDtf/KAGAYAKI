package de.swfdtf.ai;

/**
 * Zweistufiger Sichtcheck ({@code #4438}). Stufe 1 prüft Distanz und Winkel im Sichtkegel mit fovealer und
 * peripherer Zone; nur darin wird Stufe 2 ausgeführt: je ein Raycast vom Auge zu Kopf, Becken und Füßen. Das
 * Ziel gilt als erkannt, sobald mindestens ein Knochen eine freie Sichtlinie hat; der Knochen wird zurückgegeben.
 */
public final class PerceptionSightSensor {

    /** Zone im Sichtkegel, in der das Ziel liegt. */
    public enum Zone {
        /** Außerhalb des Kegels: keine Stufe 2. */
        NONE,
        /** Im fovealen Kegel. */
        FOVEAL,
        /** Im peripheren Kegel. */
        PERIPHERAL
    }

    /** Knochenpunkte des Ziels in der Raycast-Reihenfolge. */
    public enum Bone {
        /** Kopf, zuerst geprüft. */
        HEAD,
        /** Becken. */
        PELVIS,
        /** Füße. */
        FEET
    }

    /**
     * Ergebnis einer Sichtprüfung.
     *
     * @param zone Zone, in der das Ziel liegt ({@link Zone#NONE} außerhalb des Kegels)
     * @param visibleBone Knochen mit freier Sichtlinie, {@code null} wenn verdeckt
     * @param raycasts Anzahl ausgeführter Okklusions-Raycasts
     */
    public record Result(Zone zone, Bone visibleBone, int raycasts) {

        /**
         * Gibt an, ob das Ziel erkannt wurde.
         *
         * @return {@code true}, wenn mindestens ein Knochen sichtbar ist
         */
        public boolean detected() {
            return visibleBone != null;
        }
    }

    private static final double DEG_TO_RAD = Math.PI / 180.0;

    private final double cosFoveal;
    private final double cosPeripheral;
    private final double maxRangeSquared;

    /**
     * Legt Kegelgrößen und Reichweite fest.
     *
     * @param fovealHalfAngleDeg halber Öffnungswinkel der fovealen Zone in Grad
     * @param peripheralHalfAngleDeg halber Öffnungswinkel des gesamten Kegels in Grad
     * @param maxRange maximale Sichtweite in Metern
     */
    public PerceptionSightSensor(double fovealHalfAngleDeg, double peripheralHalfAngleDeg, double maxRange) {
        cosFoveal = Math.cos(fovealHalfAngleDeg * DEG_TO_RAD);
        cosPeripheral = Math.cos(peripheralHalfAngleDeg * DEG_TO_RAD);
        maxRangeSquared = maxRange * maxRange;
    }

    /**
     * Prüft die Sicht vom Auge auf ein Ziel.
     *
     * @param ex Auge x
     * @param ey Auge y
     * @param ez Auge z
     * @param fwdX Blickrichtung x (wird normiert)
     * @param fwdY Blickrichtung y
     * @param fwdZ Blickrichtung z
     * @param bones Knochenpunkte des Ziels, je drei Werte in der Reihenfolge von {@link Bone}
     * @param occluders Welt-Okkluder für die Raycasts
     * @return Ergebnis mit Zone, sichtbarem Knochen und Raycast-Anzahl
     */
    public Result evaluate(double ex, double ey, double ez, double fwdX, double fwdY, double fwdZ,
                           double[] bones, SightOccluder occluders) {
        double headX = bones[0];
        double headY = bones[1];
        double headZ = bones[2];
        double dx = headX - ex;
        double dy = headY - ey;
        double dz = headZ - ez;
        double distSq = dx * dx + dy * dy + dz * dz;
        double fwdLen = Math.sqrt(fwdX * fwdX + fwdY * fwdY + fwdZ * fwdZ);
        if (distSq > maxRangeSquared || distSq == 0.0 || fwdLen == 0.0) {
            return new Result(Zone.NONE, null, 0);
        }
        double cos = (dx * fwdX + dy * fwdY + dz * fwdZ) / (Math.sqrt(distSq) * fwdLen);
        Zone zone;
        if (cos >= cosFoveal) {
            zone = Zone.FOVEAL;
        } else if (cos >= cosPeripheral) {
            zone = Zone.PERIPHERAL;
        } else {
            return new Result(Zone.NONE, null, 0);
        }
        int raycasts = 0;
        for (Bone bone : Bone.values()) {
            int base = bone.ordinal() * 3;
            raycasts++;
            if (!occluders.blocks(ex, ey, ez, bones[base], bones[base + 1], bones[base + 2])) {
                return new Result(zone, bone, raycasts);
            }
        }
        return new Result(zone, null, raycasts);
    }
}
