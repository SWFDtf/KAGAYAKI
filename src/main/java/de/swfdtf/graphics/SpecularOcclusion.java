package de.swfdtf.graphics;

import org.joml.Vector3f;

/**
 * Bent-Normal-Bake und Specular-Occlusion ({@code #1719}).
 *
 * <p>Der Bake schießt kosinusgewichtete Strahlen über der Normale gegen die Verdecker; die Bent Normal ist die
 * mittlere unverdeckte Richtung, die Sichtbarkeit der unverdeckte Anteil. Die Specular-Occlusion schneidet den
 * Sichtkegel um die Bent Normal mit dem Glanzkegel um die Reflexionsrichtung; disjunkte Kegel ergeben
 * {@code 0}.</p>
 */
public final class SpecularOcclusion {

    /** GLSL-Funktion {@code specularOcclusion(bent, visibility, reflection, roughness)}. */
    public static final String GLSL = """
            float specularOcclusion(vec3 bent, float visibility, vec3 refl, float roughness) {
                if (visibility <= 0.0) return 0.0;
                float cv = sqrt(max(1.0 - visibility, 0.0));
                float cs = exp2(-3.32193 * roughness * roughness);
                float tv = acos(cv);
                float ts = acos(cs);
                float angle = acos(clamp(dot(normalize(bent), normalize(refl)), -1.0, 1.0));
                float inside = clamp((1.0 - cv) / max(1.0 - cs, 1e-4), 0.0, 1.0);
                return inside * (1.0 - smoothstep(abs(tv - ts), tv + ts, angle));
            }
            """;

    /**
     * Ergebnis des Bakes.
     *
     * @param bentNormal normierte mittlere freie Richtung (Normale, wenn nichts frei ist)
     * @param visibility freier Anteil {@code 0..1}
     */
    public record Sample(Vector3f bentNormal, float visibility) {
    }

    private SpecularOcclusion() {
    }

    /**
     * Backt einen Punkt.
     *
     * @param triangles Verdecker, je Dreieck neun Werte
     * @param point     Oberflächenpunkt
     * @param normal    Oberflächennormale
     * @param rays      Strahlanzahl
     * @return Bake-Ergebnis
     */
    public static Sample bake(float[] triangles, Vector3f point, Vector3f normal, int rays) {
        Vector3f n = new Vector3f(normal).normalize();
        Vector3f t = new Vector3f(Math.abs(n.x) < 0.9f ? 1 : 0, Math.abs(n.x) < 0.9f ? 0 : 1, 0).cross(n)
                .normalize();
        Vector3f b = new Vector3f(n).cross(t);
        Vector3f origin = new Vector3f(n).mul(1e-4f).add(point);
        Vector3f sum = new Vector3f();
        int free = 0;
        for (int i = 0; i < rays; i++) {
            double u = (i + 0.5) / rays;
            double phi = 2 * Math.PI * (Integer.reverse(i) >>> 1) / (double) Integer.MAX_VALUE;
            float r = (float) Math.sqrt(u);
            Vector3f dir = new Vector3f(t).mul(r * (float) Math.cos(phi))
                    .add(new Vector3f(b).mul(r * (float) Math.sin(phi)))
                    .add(new Vector3f(n).mul((float) Math.sqrt(1 - u)));
            if (!hit(triangles, origin, dir)) {
                sum.add(dir);
                free++;
            }
        }
        Vector3f bent = free == 0 || sum.lengthSquared() < 1e-8f ? new Vector3f(n) : sum.normalize();
        return new Sample(bent, free / (float) rays);
    }

    /**
     * CPU-Referenz der Specular-Occlusion.
     *
     * @param sample     Bake-Ergebnis
     * @param reflection Reflexionsrichtung
     * @param roughness  Rauheit
     * @return Faktor {@code 0..1}
     */
    public static float occlusion(Sample sample, Vector3f reflection, float roughness) {
        if (sample.visibility() <= 0) {
            return 0;
        }
        double cv = Math.sqrt(Math.max(1 - sample.visibility(), 0));
        double cs = Math.pow(2, -3.32193 * roughness * roughness);
        double tv = Math.acos(cv);
        double ts = Math.acos(cs);
        double dot = new Vector3f(sample.bentNormal()).normalize().dot(new Vector3f(reflection).normalize());
        double angle = Math.acos(Math.max(-1, Math.min(1, dot)));
        double inside = Math.max(0, Math.min(1, (1 - cv) / Math.max(1 - cs, 1e-4)));
        double x = Math.max(0, Math.min(1, (angle - Math.abs(tv - ts)) / Math.max(tv + ts - Math.abs(tv - ts), 1e-6)));
        return (float) (inside * (1 - x * x * (3 - 2 * x)));
    }

    private static boolean hit(float[] tri, Vector3f o, Vector3f d) {
        for (int i = 0; i + 8 < tri.length; i += 9) {
            Vector3f a = new Vector3f(tri[i], tri[i + 1], tri[i + 2]);
            Vector3f e1 = new Vector3f(tri[i + 3], tri[i + 4], tri[i + 5]).sub(a);
            Vector3f e2 = new Vector3f(tri[i + 6], tri[i + 7], tri[i + 8]).sub(a);
            Vector3f p = new Vector3f(d).cross(e2);
            float det = e1.dot(p);
            if (Math.abs(det) < 1e-9f) {
                continue;
            }
            Vector3f s = new Vector3f(o).sub(a);
            float u = s.dot(p) / det;
            if (u < 0 || u > 1) {
                continue;
            }
            Vector3f q = s.cross(e1);
            float v = d.dot(q) / det;
            if (v >= 0 && u + v <= 1 && e2.dot(q) / det > 0) {
                return true;
            }
        }
        return false;
    }
}
