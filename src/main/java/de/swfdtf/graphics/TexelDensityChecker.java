package de.swfdtf.graphics;

import de.swfdtf.math.Vec3;

import java.util.Objects;

/**
 * Texel-Dichte-Prüfung für Level-Meshes (Kapitel 4, {@code #1780}).
 *
 * <p>Die Dichte eines Dreiecks in Pixeln pro Meter ist {@code sqrt(uvArea * texturePixels / worldArea)}.
 * Dabei ist {@code uvArea} die Fläche in UV-Einheiten (0..1), {@code texturePixels} die Pixelzahl der
 * Textur (Breite mal Höhe) und {@code worldArea} die Fläche in Metern nach Anwendung der Modellskalierung.
 * Flächen über {@link #OVER_DENSITY} (strikt größer) gelten als überaufgelöst, Flächen unter
 * {@link #UNDER_DENSITY} (strikt kleiner) als unteraufgelöst. Genau 128 und 1024 Pixel pro Meter sind in Ordnung.</p>
 */
public final class TexelDensityChecker {

    /** Obergrenze in Pixeln pro Meter; darüber ist die Fläche überaufgelöst. */
    public static final double OVER_DENSITY = 1024.0;

    /** Untergrenze in Pixeln pro Meter; darunter ist die Fläche unteraufgelöst. */
    public static final double UNDER_DENSITY = 128.0;

    /** Einstufung einer Fläche. */
    public enum Verdict {
        /** Dichte im erlaubten Bereich. */
        OK,
        /** Dichte über {@link #OVER_DENSITY}. */
        OVER_RESOLVED,
        /** Dichte unter {@link #UNDER_DENSITY}. */
        UNDER_RESOLVED
    }

    private static final int COLOR_OK = 0xFF2E9E4A;
    private static final int COLOR_OVER = 0xFFE0242B;
    private static final int COLOR_UNDER = 0xFF2F6BE0;

    private TexelDensityChecker() {
    }

    /**
     * Berechnet die Texel-Dichte einer Fläche.
     *
     * @param uvArea        Fläche in UV-Einheiten, nicht negativ
     * @param texturePixels Pixelzahl der Textur, positiv
     * @param worldArea     Weltfläche in Quadratmetern, positiv
     * @return Dichte in Pixeln pro Meter
     * @throws IllegalArgumentException wenn eine Fläche nicht positiv beziehungsweise negativ ist
     */
    public static double density(double uvArea, double texturePixels, double worldArea) {
        if (uvArea < 0.0 || texturePixels <= 0.0 || worldArea <= 0.0) {
            throw new IllegalArgumentException("ungültige Fläche oder Pixelzahl");
        }
        return Math.sqrt(uvArea * texturePixels / worldArea);
    }

    /**
     * Texel-Dichte eines Dreiecks mit skalierten Weltkoordinaten.
     *
     * @param positions Eckpunkte in lokalen Koordinaten, genau drei
     * @param uv        UV-Koordinaten als {@code u0, v0, u1, v1, u2, v2}
     * @param scale     Modellskalierung je Achse
     * @param textureWidth Breite der Textur in Pixeln
     * @param textureHeight Höhe der Textur in Pixeln
     * @return Dichte in Pixeln pro Meter
     * @throws IllegalArgumentException wenn die Dreiecksfläche in Welt- oder UV-Raum entartet ist
     */
    public static double triangleDensity(Vec3[] positions, double[] uv, Vec3 scale,
                                         int textureWidth, int textureHeight) {
        Objects.requireNonNull(positions, "positions");
        Objects.requireNonNull(uv, "uv");
        Objects.requireNonNull(scale, "scale");
        if (positions.length != 3 || uv.length != 6) {
            throw new IllegalArgumentException("Dreieck braucht drei Eckpunkte und sechs UV-Werte");
        }
        Vec3 a = scaled(positions[0], scale);
        Vec3 b = scaled(positions[1], scale);
        Vec3 c = scaled(positions[2], scale);
        double worldArea = 0.5 * b.sub(a).cross(c.sub(a)).length();
        double uvArea = 0.5 * Math.abs((uv[2] - uv[0]) * (uv[5] - uv[1]) - (uv[4] - uv[0]) * (uv[3] - uv[1]));
        if (worldArea <= 0.0) {
            throw new IllegalArgumentException("entartetes Dreieck im Weltraum");
        }
        return density(uvArea, (double) textureWidth * textureHeight, worldArea);
    }

    /**
     * Stuft eine Dichte gegen die Grenzen ein.
     *
     * @param pixelsPerMeter Dichte in Pixeln pro Meter
     * @return Einstufung
     */
    public static Verdict classify(double pixelsPerMeter) {
        if (pixelsPerMeter > OVER_DENSITY) {
            return Verdict.OVER_RESOLVED;
        }
        if (pixelsPerMeter < UNDER_DENSITY) {
            return Verdict.UNDER_RESOLVED;
        }
        return Verdict.OK;
    }

    /**
     * Farbcodierung für das Debug-Material: grün im Bereich, rot überaufgelöst, blau unteraufgelöst.
     *
     * @param pixelsPerMeter Dichte in Pixeln pro Meter
     * @return ARGB-Farbe
     */
    public static int colorFor(double pixelsPerMeter) {
        return switch (classify(pixelsPerMeter)) {
            case OVER_RESOLVED -> COLOR_OVER;
            case UNDER_RESOLVED -> COLOR_UNDER;
            case OK -> COLOR_OK;
        };
    }

    private static Vec3 scaled(Vec3 p, Vec3 scale) {
        return new Vec3(p.x() * scale.x(), p.y() * scale.y(), p.z() * scale.z());
    }
}
