package de.swfdtf.graphics;

/**
 * Parallax-Interior-Mapping ({@code #1771}, CPU-Modell des Fragment-Shaders): Ein Strahl aus der Blickrichtung
 * trifft auf einem Fensterquad den Innenraum, eine Box der Tiefe {@code roomDepth}. Die Funktion liefert die
 * Wand, Decke oder Boden, die der Strahl zuerst trifft, und die Trefferposition darauf.
 */
public final class InteriorMapping {

    private InteriorMapping() {
    }

    /** Fläche des Innenraums, auf die der Strahl zuerst trifft. */
    public enum Face {
        /** Rückwand bei maximaler Tiefe. */
        BACK_WALL,
        /** Decke bei {@code v = 1}. */
        CEILING,
        /** Boden bei {@code v = 0}. */
        FLOOR,
        /** Linke Seitenwand bei {@code u = 0}. */
        LEFT_WALL,
        /** Rechte Seitenwand bei {@code u = 1}. */
        RIGHT_WALL
    }

    /**
     * Trefferinformation eines Interior-Strahls.
     *
     * @param face  getroffene Fläche
     * @param u     Trefferposition auf der Fläche, horizontal in {@code [0, 1]}
     * @param v     Trefferposition auf der Fläche, vertikal in {@code [0, 1]}
     * @param depth Tiefe des Treffers im Raum (gleiche Einheit wie {@code roomDepth})
     */
    public record Hit(Face face, double u, double v, double depth) {
    }

    /**
     * Verfolgt einen Strahl vom Fenster in die Box {@code [0, 1] x [0, 1] x [0, roomDepth]}.
     *
     * @param u         Fensterposition horizontal in {@code [0, 1]}
     * @param v         Fensterposition vertikal in {@code [0, 1]}
     * @param dirX      Strahlrichtung horizontal (tangentiale Einheiten je Tiefe)
     * @param dirY      Strahlrichtung vertikal
     * @param dirZ      Strahlrichtung in den Raum hinein ({@code > 0})
     * @param roomDepth Tiefe des Raums ({@code > 0})
     * @return Trefferinformation auf der zuerst getroffenen Fläche
     * @throws IllegalArgumentException wenn {@code dirZ} oder {@code roomDepth} nicht positiv sind
     */
    public static Hit trace(double u, double v, double dirX, double dirY, double dirZ, double roomDepth) {
        if (!(dirZ > 0.0) || !(roomDepth > 0.0)) {
            throw new IllegalArgumentException("dirZ und roomDepth müssen > 0 sein");
        }
        double tBack = roomDepth / dirZ;
        double tX = dirX > 0.0 ? (1.0 - u) / dirX : dirX < 0.0 ? -u / dirX : Double.POSITIVE_INFINITY;
        double tY = dirY > 0.0 ? (1.0 - v) / dirY : dirY < 0.0 ? -v / dirY : Double.POSITIVE_INFINITY;

        double t;
        Face face;
        if (tX < tBack && tX <= tY) {
            t = tX;
            face = dirX > 0.0 ? Face.RIGHT_WALL : Face.LEFT_WALL;
        } else if (tY < tBack) {
            t = tY;
            face = dirY > 0.0 ? Face.CEILING : Face.FLOOR;
        } else {
            t = tBack;
            face = Face.BACK_WALL;
        }
        double hitU = u + dirX * t;
        double hitV = v + dirY * t;
        return new Hit(face, hitU, hitV, t * dirZ);
    }
}
