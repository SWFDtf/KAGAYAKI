package de.swfdtf.graphics;

import java.util.Objects;

/**
 * Specular-Occlusion aus Bent-Normal-Maps und Ambient Occlusion per analytischem Kegel-Kegel-Schnitt
 * ({@code #4706}).
 *
 * <p>Kombiniert die aus einem Bent-Normal-Bake stammende mittlere freie Richtung ({@code bentNormal}) und die
 * hemisphärische Sichtbarkeit ({@code ao}) mit dem GGX-Reflexionskegel um den Reflexionsvektor {@code R}.
 * Der exakte Raumwinkelschnitt zweier sphärischer Kappen nach Oat und Sander verhindert helles
 * Umgebungsreflexions-Leaking in verdeckten Innenecken, während offene Flächen ungedämpft bleiben.</p>
 */
public final class SpecularOcclusionTerm {

    private static final double MIN_HALF_ANGLE = 1e-4;
    private static final double TWO_PI = 2.0 * Math.PI;

    /**
     * Eingangs-Maps für die pixelweise Auswertung der Specular-Occlusion.
     *
     * @param width       Bildbreite in Pixeln
     * @param height      Bildhöhe in Pixeln
     * @param bentNormals normierte Bent-Normals ({@code width * height * 3})
     * @param ao          Ambient-Occlusion in {@code [0, 1]} ({@code width * height})
     * @param roughness   perzeptuelle Rauheit in {@code [0, 1]} ({@code width * height})
     */
    public record MapInputs(int width, int height, float[] bentNormals, float[] ao, float[] roughness) {
        /** Prüft Abmessungen und Array-Längen und kopiert defensiv. */
        public MapInputs {
            Objects.requireNonNull(bentNormals, "bentNormals");
            Objects.requireNonNull(ao, "ao");
            Objects.requireNonNull(roughness, "roughness");
            if (width <= 0 || height <= 0) {
                throw new IllegalArgumentException("Breite und Höhe müssen > 0 sein");
            }
            int pixels = width * height;
            if (bentNormals.length != pixels * 3 || ao.length != pixels || roughness.length != pixels) {
                throw new IllegalArgumentException("Map-Array-Längen passen nicht zu width * height");
            }
            bentNormals = bentNormals.clone();
            ao = ao.clone();
            roughness = roughness.clone();
        }

        /**
         * Liefert eine defensive Kopie der Bent-Normals.
         *
         * @return Bent-Normal-Tripel
         */
        @Override
        public float[] bentNormals() {
            return bentNormals.clone();
        }

        /**
         * Liefert eine defensive Kopie der AO-Werte.
         *
         * @return AO-Werte
         */
        @Override
        public float[] ao() {
            return ao.clone();
        }

        /**
         * Liefert eine defensive Kopie der Rauheitswerte.
         *
         * @return Rauheitswerte
         */
        @Override
        public float[] roughness() {
            return roughness.clone();
        }
    }

    private SpecularOcclusionTerm() {
    }

    /**
     * Berechnet den Specular-Occlusion-Faktor in {@code [0, 1]} über den analytischen Raumwinkelschnitt
     * zwischen Sichtbarkeitskegel (um {@code bentNormal}, abgeleitet aus {@code ao}) und Reflexionskegel
     * (um {@code refl}, abgeleitet aus {@code roughness}).
     *
     * @param bentX     Bent-Normal X
     * @param bentY     Bent-Normal Y
     * @param bentZ     Bent-Normal Z
     * @param ao        Ambient-Occlusion in {@code [0, 1]} ({@code 0} = vollständig verdeckt, {@code 1} = offen)
     * @param reflX     Reflexionsvektor X
     * @param reflY     Reflexionsvektor Y
     * @param reflZ     Reflexionsvektor Z
     * @param roughness perzeptuelle Rauheit in {@code [0, 1]}
     * @return Specular-Occlusion in {@code [0, 1]}
     */
    public static float evaluate(
            double bentX, double bentY, double bentZ,
            double ao,
            double reflX, double reflY, double reflZ,
            double roughness
    ) {
        double clampedAo = clamp(ao, 0.0, 1.0);
        if (clampedAo <= 1e-6) {
            return 0.0f;
        }
        double bLen = Math.sqrt(bentX * bentX + bentY * bentY + bentZ * bentZ);
        double rLen = Math.sqrt(reflX * reflX + reflY * reflY + reflZ * reflZ);
        if (bLen < 1e-8 || rLen < 1e-8) {
            return (float) clampedAo;
        }

        double cosDist = clamp((bentX * reflX + bentY * reflY + bentZ * reflZ) / (bLen * rLen), -1.0, 1.0);
        double distAngle = Math.acos(cosDist);

        // Sichtbarkeitskegel-Halbwinkel aus AO: Raumwinkel 2*pi*(1 - cos(thetaV)) = 2*pi*(1 - sqrt(1 - ao)).
        double thetaVis = Math.acos(Math.sqrt(Math.max(0.0, 1.0 - clampedAo)));
        // GGX-Reflexionskegel-Halbwinkel (90-%-Energie-Kegel nach Lagarde/Jimenez).
        double r = clamp(roughness, 0.0, 1.0);
        double alpha = Math.max(r * r, 1e-3);
        double thetaSpec = Math.max(MIN_HALF_ANGLE, Math.min(0.5 * Math.PI, Math.atan(alpha * 2.0)));

        double overlap = sphericalCapIntersectionArea(thetaVis, thetaSpec, distAngle);
        double specArea = TWO_PI * (1.0 - Math.cos(thetaSpec));
        if (specArea <= 1e-12) {
            return distAngle <= thetaVis ? 1.0f : 0.0f;
        }
        return (float) clamp(overlap / specArea, 0.0, 1.0);
    }

    /**
     * Berechnet den exakten Raumwinkel (Steradiant) des Schnitts zweier sphärischer Kappen mit den
     * halben Öffnungswinkeln {@code r1}, {@code r2} und dem Winkelabstand {@code d} ihrer Achsen
     * (Oat &amp; Sander, 2007).
     *
     * @param r1 halber Öffnungswinkel von Kegel 1 im Bogenmaß in {@code [0, pi/2]}
     * @param r2 halber Öffnungswinkel von Kegel 2 im Bogenmaß in {@code [0, pi/2]}
     * @param d  Winkelabstand der Kegelachsen im Bogenmaß in {@code [0, pi]}
     * @return Schnitt-Raumwinkel in Steradiant ({@code >= 0})
     */
    public static double sphericalCapIntersectionArea(double r1, double r2, double d) {
        double a = clamp(r1, 0.0, Math.PI);
        double b = clamp(r2, 0.0, Math.PI);
        double dist = clamp(d, 0.0, Math.PI);

        if (dist >= a + b) {
            return 0.0;
        }
        double minR = Math.min(a, b);
        double maxR = Math.max(a, b);
        if (dist <= maxR - minR) {
            return TWO_PI * (1.0 - Math.cos(minR));
        }

        double cosA = Math.cos(a);
        double sinA = Math.sin(a);
        double cosB = Math.cos(b);
        double sinB = Math.sin(b);
        double cosD = Math.cos(dist);
        double sinD = Math.sin(dist);

        double denomA = Math.max(1e-12, sinA * sinD);
        double denomB = Math.max(1e-12, sinB * sinD);
        double denomC = Math.max(1e-12, sinA * sinB);

        double phiA = Math.acos(clamp((cosB - cosA * cosD) / denomA, -1.0, 1.0));
        double phiB = Math.acos(clamp((cosA - cosB * cosD) / denomB, -1.0, 1.0));
        double phiC = Math.acos(clamp((cosD - cosA * cosB) / denomC, -1.0, 1.0));

        double area = TWO_PI
                - 2.0 * phiC
                - 2.0 * phiA * cosA
                - 2.0 * phiB * cosB;
        return Math.max(0.0, area);
    }

    /**
     * Berechnet die vollständige Specular-Occlusion-Map für einen Satz gebackener Bent-Normals, AO und Rauheit
     * bei gegebener Reflexionsrichtung je Pixel.
     *
     * @param inputs      Eingangs-Maps
     * @param reflections Reflexionsvektoren ({@code width * height * 3})
     * @return Specular-Occlusion-Werte in {@code [0, 1]} ({@code width * height})
     */
    public static float[] evaluateMap(MapInputs inputs, float[] reflections) {
        Objects.requireNonNull(inputs, "inputs");
        Objects.requireNonNull(reflections, "reflections");
        int pixels = inputs.width() * inputs.height();
        if (reflections.length != pixels * 3) {
            throw new IllegalArgumentException("reflections muss Länge width * height * 3 haben");
        }
        float[] bent = inputs.bentNormals();
        float[] ao = inputs.ao();
        float[] rough = inputs.roughness();
        float[] out = new float[pixels];
        for (int i = 0; i < pixels; i++) {
            int b3 = i * 3;
            out[i] = evaluate(
                    bent[b3], bent[b3 + 1], bent[b3 + 2],
                    ao[i],
                    reflections[b3], reflections[b3 + 1], reflections[b3 + 2],
                    rough[i]);
        }
        return out;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
