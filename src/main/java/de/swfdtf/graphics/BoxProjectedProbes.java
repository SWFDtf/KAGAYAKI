package de.swfdtf.graphics;

import de.swfdtf.math.Vec3;

import java.util.List;

/**
 * Parallax-korrigierte Box-Projected-IBL-Reflection-Probes ({@code #1635}).
 *
 * <p>Eine Probe ist eine lokale Raum-Cubemap, aufgenommen an einer Position innerhalb eines Proxy-Volumens (AABB,
 * z. B. Thronsaal oder Flur). Beim Nachschlagen wird der Reflexionsstrahl nicht unendlich weit angenommen, sondern
 * ab dem Oberflächenpunkt gegen die AABB geschnitten; der Cubemap-Lookup nutzt die Richtung vom Probenzentrum zum
 * Schnittpunkt ({@link #parallaxCorrect}, Methode nach Lagarde). Damit bleibt das Spiegelbild eines Raumdetails
 * (z. B. einer Säule an der Wand) an seiner Weltposition verankert, während die Kamera wandert.</p>
 *
 * <p>Überlappende Probes werden über ihr Proxy-Gewicht gemischt: das Gewicht einer Probe steigt von {@code 0} am
 * Rand der AABB über die Überblendstrecke glatt auf {@code 1} ({@link #weight}); {@link #weights} normiert die
 * Gewichte so, dass die Summe {@code 1} ergibt, wobei ein fehlender Anteil an die Fallback-Cubemap (Himmel/global)
 * geht. Dadurch gibt es beim Übergang zwischen Probes keine Sprünge.</p>
 */
public final class BoxProjectedProbes {

    /** GLSL-330-Auszug: Parallax-Korrektur und glatte Randgewichtung einer Probe. */
    public static final String FRAGMENT_SHADER_GLSL = """
            #version 330 core
            vec3 boxProject(vec3 worldPos, vec3 R, vec3 boxMin, vec3 boxMax, vec3 probePos) {
                vec3 first = (boxMax - worldPos) / R;
                vec3 second = (boxMin - worldPos) / R;
                vec3 furthest = max(first, second);
                float t = min(min(furthest.x, furthest.y), furthest.z);
                return worldPos + R * t - probePos;
            }
            float probeWeight(vec3 worldPos, vec3 boxMin, vec3 boxMax, float blendDistance) {
                vec3 d = min(worldPos - boxMin, boxMax - worldPos);
                float m = min(min(d.x, d.y), d.z);
                float t = clamp(m / blendDistance, 0.0, 1.0);
                return t * t * (3.0 - 2.0 * t);
            }
            """;

    private BoxProjectedProbes() {
    }

    /**
     * Eine Reflection-Probe.
     *
     * @param position      Aufnahmeposition der Cubemap (innerhalb der AABB)
     * @param boxMin        Minimum der Proxy-AABB
     * @param boxMax        Maximum der Proxy-AABB
     * @param blendDistance Überblendstrecke vom Rand nach innen ({@code > 0})
     */
    public record Probe(Vec3 position, Vec3 boxMin, Vec3 boxMax, double blendDistance) {

        /**
         * Prüft die Parameter.
         *
         * @throws IllegalArgumentException bei umgekehrter AABB oder nicht positiver Überblendstrecke
         */
        public Probe {
            if (boxMin.x() >= boxMax.x() || boxMin.y() >= boxMax.y() || boxMin.z() >= boxMax.z()
                    || blendDistance <= 0.0) {
                throw new IllegalArgumentException("Ungültige Probe");
            }
        }
    }

    /** Strahlverfolgung der Szene für die Aufnahme einer Probe. */
    @FunctionalInterface
    public interface Tracer {

        /**
         * Verfolgt einen Strahl.
         *
         * @param origin    Startpunkt
         * @param direction normierte Richtung
         * @return {@code {r, g, b, t}} mit Farbe und Strecke bis zum Treffer
         */
        double[] trace(Vec3 origin, Vec3 direction);
    }

    /**
     * Aufgenommene Cubemap einer Probe mit Farbe und Trefferstrecke je Texel.
     *
     * @param size     Kantenlänge einer Seite
     * @param color    RGB-Floats je Seite ({@code size·size·3})
     * @param distance Trefferstrecke je Seite ({@code size·size})
     */
    public record Capture(int size, float[][] color, float[][] distance) {

        /**
         * Tastet die Farbe in Richtung {@code d} ab (Nächster-Nachbar).
         *
         * @param d Richtung (nicht notwendig normiert)
         * @return RGB
         */
        public double[] sample(Vec3 d) {
            int[] t = SplitSumIbl.cubeTexel(d.x(), d.y(), d.z(), size);
            int i = (t[2] * size + t[1]) * 3;
            float[] c = color[t[0]];
            return new double[]{c[i], c[i + 1], c[i + 2]};
        }

        /**
         * Liefert die gespeicherte Trefferstrecke des Texels in Richtung {@code d}.
         *
         * @param d Richtung (nicht notwendig normiert)
         * @return Strecke vom Probenzentrum
         */
        public double sampleDistance(Vec3 d) {
            int[] t = SplitSumIbl.cubeTexel(d.x(), d.y(), d.z(), size);
            return distance[t[0]][t[2] * size + t[1]];
        }
    }

    /**
     * Nimmt die Cubemap einer Probe auf.
     *
     * @param probe  Probe
     * @param tracer Szene
     * @param size   Kantenlänge einer Seite
     * @return Aufnahme
     */
    public static Capture capture(Probe probe, Tracer tracer, int size) {
        float[][] color = new float[SplitSumIbl.FACES][size * size * 3];
        float[][] distance = new float[SplitSumIbl.FACES][size * size];
        for (int face = 0; face < SplitSumIbl.FACES; face++) {
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    double[] d = SplitSumIbl.cubeDirection(face, 2.0 * (x + 0.5) / size - 1.0,
                            2.0 * (y + 0.5) / size - 1.0);
                    double[] hit = tracer.trace(probe.position(), new Vec3(d[0], d[1], d[2]));
                    int i = y * size + x;
                    color[face][i * 3] = (float) hit[0];
                    color[face][i * 3 + 1] = (float) hit[1];
                    color[face][i * 3 + 2] = (float) hit[2];
                    distance[face][i] = (float) hit[3];
                }
            }
        }
        return new Capture(size, color, distance);
    }

    /**
     * Korrigiert die Lookup-Richtung per Box-Projektion (Strahl ab Oberflächenpunkt gegen die Proxy-AABB).
     * Liegt der Punkt außerhalb der AABB, bleibt die Richtung unverändert.
     *
     * @param worldPos Oberflächenpunkt (Welt)
     * @param reflect  Reflexionsrichtung (Welt, nicht notwendig normiert)
     * @param probe    Probe
     * @return normierte Lookup-Richtung für die Cubemap der Probe
     */
    public static Vec3 parallaxCorrect(Vec3 worldPos, Vec3 reflect, Probe probe) {
        if (!inside(worldPos, probe)) {
            return reflect.normalize();
        }
        double t = Double.POSITIVE_INFINITY;
        for (int axis = 0; axis < 3; axis++) {
            double dir = reflect.component(axis);
            if (dir != 0.0) {
                double plane = dir > 0.0 ? probe.boxMax().component(axis) : probe.boxMin().component(axis);
                t = Math.min(t, (plane - worldPos.component(axis)) / dir);
            }
        }
        Vec3 hit = worldPos.addScaled(reflect, t);
        return hit.sub(probe.position()).normalize();
    }

    private static boolean inside(Vec3 p, Probe probe) {
        for (int axis = 0; axis < 3; axis++) {
            if (p.component(axis) < probe.boxMin().component(axis)
                    || p.component(axis) > probe.boxMax().component(axis)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Berechnet das Proxy-Gewicht einer Probe an einem Punkt: {@code 0} außerhalb und am Rand der AABB,
     * {@code 1} ab {@code blendDistance} Abstand zum Rand, dazwischen glatt ({@code smoothstep}).
     *
     * @param worldPos Punkt (Welt)
     * @param probe    Probe
     * @return Gewicht {@code 0..1}
     */
    public static double weight(Vec3 worldPos, Probe probe) {
        double m = Double.POSITIVE_INFINITY;
        for (int axis = 0; axis < 3; axis++) {
            m = Math.min(m, Math.min(worldPos.component(axis) - probe.boxMin().component(axis),
                    probe.boxMax().component(axis) - worldPos.component(axis)));
        }
        double t = Math.min(Math.max(m / probe.blendDistance(), 0.0), 1.0);
        return t * t * (3.0 - 2.0 * t);
    }

    /**
     * Normierte Mischgewichte aller Probes plus Fallback. Überschreitet die Summe der Probe-Gewichte {@code 1},
     * werden sie normiert; sonst erhält die Fallback-Cubemap den Rest.
     *
     * @param probes   Probes
     * @param worldPos Punkt (Welt)
     * @return Gewichte je Probe, als letztes Element der Fallback-Anteil; Summe stets {@code 1}
     */
    public static double[] weights(List<Probe> probes, Vec3 worldPos) {
        double[] w = new double[probes.size() + 1];
        double sum = 0.0;
        for (int i = 0; i < probes.size(); i++) {
            w[i] = weight(worldPos, probes.get(i));
            sum += w[i];
        }
        if (sum > 1.0) {
            for (int i = 0; i < probes.size(); i++) {
                w[i] /= sum;
            }
            w[probes.size()] = 0.0;
        } else {
            w[probes.size()] = 1.0 - sum;
        }
        return w;
    }

    /**
     * Wertet die Reflexion aus allen Probes aus: je Probe parallax-korrigierter Lookup, gemischt nach
     * {@link #weights}; der Fallback wird unkorrigiert (unendlich weit) abgetastet.
     *
     * @param probes   Probes
     * @param captures Aufnahmen, parallel zu {@code probes}
     * @param fallback Fallback-Aufnahme (z. B. Himmel)
     * @param worldPos Oberflächenpunkt
     * @param reflect  Reflexionsrichtung
     * @return gemischtes RGB
     */
    public static double[] reflection(List<Probe> probes, List<Capture> captures, Capture fallback, Vec3 worldPos,
                                      Vec3 reflect) {
        double[] w = weights(probes, worldPos);
        double[] rgb = new double[3];
        for (int i = 0; i < probes.size(); i++) {
            if (w[i] > 0.0) {
                double[] c = captures.get(i).sample(parallaxCorrect(worldPos, reflect, probes.get(i)));
                for (int k = 0; k < 3; k++) {
                    rgb[k] += w[i] * c[k];
                }
            }
        }
        double wf = w[probes.size()];
        if (wf > 0.0) {
            double[] c = fallback.sample(reflect);
            for (int k = 0; k < 3; k++) {
                rgb[k] += wf * c[k];
            }
        }
        return rgb;
    }
}
