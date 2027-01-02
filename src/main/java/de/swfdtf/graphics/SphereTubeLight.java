package de.swfdtf.graphics;

import java.util.Objects;

/**
 * Kugel- und Röhrenlichter nach der Representative-Point-Methode mit Energienormierung ({@code #4704}).
 *
 * <p>Implementiert die Flächenlicht-Approximation nach Karis (SIGGRAPH 2013): für den Reflexionsstrahl {@code R}
 * wird der nächstgelegene Punkt auf der Kugel- bzw. Kapsel-/Röhrenoberfläche als repräsentativer Lichtpunkt
 * bestimmt und die GGX-Specular-Verteilung mit der analytischen Energienormierung
 * {@code (alpha / alpha')^2} bzw. {@code (alpha / alphaSphere) * (alpha / alphaAxis)} skaliert. Dadurch wächst
 * der Specular-Highlight proportional zum Lichtradius ohne Energiezuwachs.</p>
 */
public final class SphereTubeLight {

    private static final double MIN_ALPHA = 0.002;
    private static final double EPS = 1e-6;

    /**
     * Kugelförmiges Flächenlicht.
     *
     * @param posX      Mittelpunkt X
     * @param posY      Mittelpunkt Y
     * @param posZ      Mittelpunkt Z
     * @param radius    Kugelradius in Metern ({@code >= 0})
     * @param intensity Lichtstärke in Candela ({@code >= 0})
     */
    public record SphereLight(float posX, float posY, float posZ, float radius, float intensity) {
        /** Prüft Radius und Intensität. */
        public SphereLight {
            if (!Float.isFinite(radius) || radius < 0.0f) {
                throw new IllegalArgumentException("radius muss >= 0 sein: " + radius);
            }
            if (!Float.isFinite(intensity) || intensity < 0.0f) {
                throw new IllegalArgumentException("intensity muss >= 0 sein: " + intensity);
            }
        }
    }

    /**
     * Röhren- bzw. Kapsellicht zwischen zwei Endpunkten {@code A} und {@code B} mit Radius {@code radius}.
     *
     * @param aX        Endpunkt A X
     * @param aY        Endpunkt A Y
     * @param aZ        Endpunkt A Z
     * @param bX        Endpunkt B X
     * @param bY        Endpunkt B Y
     * @param bZ        Endpunkt B Z
     * @param radius    Röhrenradius in Metern ({@code >= 0})
     * @param intensity Lichtstärke in Candela ({@code >= 0})
     */
    public record TubeLight(
            float aX, float aY, float aZ,
            float bX, float bY, float bZ,
            float radius,
            float intensity
    ) {
        /** Prüft Radius und Intensität. */
        public TubeLight {
            if (!Float.isFinite(radius) || radius < 0.0f) {
                throw new IllegalArgumentException("radius muss >= 0 sein: " + radius);
            }
            if (!Float.isFinite(intensity) || intensity < 0.0f) {
                throw new IllegalArgumentException("intensity muss >= 0 sein: " + intensity);
            }
        }

        /**
         * Liefert die Länge des Röhrensegments in Metern.
         *
         * @return Segmentlänge ({@code >= 0})
         */
        public double length() {
            double dx = bX - aX;
            double dy = bY - aY;
            double dz = bZ - aZ;
            return Math.sqrt(dx * dx + dy * dy + dz * dz);
        }
    }

    /**
     * Ermittelter repräsentativer Lichtpunkt für den Specular-Anteil.
     *
     * @param dirX                normierte Lichtrichtung X
     * @param dirY                normierte Lichtrichtung Y
     * @param dirZ                normierte Lichtrichtung Z
     * @param distance            Abstand zum repräsentativen Punkt ({@code > 0})
     * @param energyNormalization Energieerhaltungs-Faktor in {@code (0, 1]}
     */
    public record RepresentativePoint(
            double dirX,
            double dirY,
            double dirZ,
            double distance,
            double energyNormalization
    ) {
    }

    private SphereTubeLight() {
    }

    /**
     * Berechnet den repräsentativen Punkt auf einer Kugellampe für einen Reflexionsstrahl {@code R}.
     *
     * @param light     Kugellicht
     * @param px        Oberflächenpunkt X
     * @param py        Oberflächenpunkt Y
     * @param pz        Oberflächenpunkt Z
     * @param rx        normierter Reflexionsvektor X
     * @param ry        normierter Reflexionsvektor Y
     * @param rz        normierter Reflexionsvektor Z
     * @param roughness perzeptuelle Rauheit in {@code [0, 1]}
     * @return repräsentativer Punkt samt Energienormierung
     */
    public static RepresentativePoint representativePoint(
            SphereLight light,
            double px, double py, double pz,
            double rx, double ry, double rz,
            double roughness
    ) {
        Objects.requireNonNull(light, "light");
        double lx = light.posX() - px;
        double ly = light.posY() - py;
        double lz = light.posZ() - pz;
        double dist = Math.sqrt(lx * lx + ly * ly + lz * lz);
        if (dist < EPS) {
            return new RepresentativePoint(rx, ry, rz, EPS, 1.0);
        }

        double lDotR = lx * rx + ly * ry + lz * rz;
        double cx = lDotR * rx - lx;
        double cy = lDotR * ry - ly;
        double cz = lDotR * rz - lz;
        double cLen = Math.sqrt(cx * cx + cy * cy + cz * cz);
        double factor = cLen > EPS ? Math.min(1.0, light.radius() / cLen) : 0.0;

        double repX = lx + cx * factor;
        double repY = ly + cy * factor;
        double repZ = lz + cz * factor;
        double repDist = Math.sqrt(repX * repX + repY * repY + repZ * repZ);
        if (repDist < EPS) {
            repX = lx;
            repY = ly;
            repZ = lz;
            repDist = dist;
        }

        double alpha = clamp(roughness * roughness, MIN_ALPHA, 1.0);
        double effectiveDist = Math.max(dist, light.radius() + EPS);
        double alphaPrime = clamp(alpha + light.radius() / (2.0 * effectiveDist), alpha, 1.0);
        double ratio = alpha / alphaPrime;
        double norm = ratio * ratio;

        return new RepresentativePoint(repX / repDist, repY / repDist, repZ / repDist, effectiveDist, norm);
    }

    /**
     * Berechnet den repräsentativen Punkt auf einer Röhrenlampe für einen Reflexionsstrahl {@code R}.
     *
     * @param light     Röhrenlicht
     * @param px        Oberflächenpunkt X
     * @param py        Oberflächenpunkt Y
     * @param pz        Oberflächenpunkt Z
     * @param rx        normierter Reflexionsvektor X
     * @param ry        normierter Reflexionsvektor Y
     * @param rz        normierter Reflexionsvektor Z
     * @param roughness perzeptuelle Rauheit in {@code [0, 1]}
     * @return repräsentativer Punkt samt Energienormierung
     */
    public static RepresentativePoint representativePoint(
            TubeLight light,
            double px, double py, double pz,
            double rx, double ry, double rz,
            double roughness
    ) {
        Objects.requireNonNull(light, "light");
        double l0x = light.aX() - px;
        double l0y = light.aY() - py;
        double l0z = light.aZ() - pz;
        double l1x = light.bX() - px;
        double l1y = light.bY() - py;
        double l1z = light.bZ() - pz;

        double ldx = l1x - l0x;
        double ldy = l1y - l0y;
        double ldz = l1z - l0z;

        double rDotL0 = rx * l0x + ry * l0y + rz * l0z;
        double rDotLd = rx * ldx + ry * ldy + rz * ldz;
        double l0DotLd = l0x * ldx + l0y * ldy + l0z * ldz;
        double ldLenSq = ldx * ldx + ldy * ldy + ldz * ldz;

        double t = 0.0;
        if (ldLenSq > EPS * EPS) {
            double denom = ldLenSq - rDotLd * rDotLd;
            if (Math.abs(denom) > EPS) {
                t = clamp((rDotL0 * rDotLd - l0DotLd) / denom, 0.0, 1.0);
            } else {
                t = clamp(-l0DotLd / ldLenSq, 0.0, 1.0);
            }
        }

        double segX = l0x + t * ldx;
        double segY = l0y + t * ldy;
        double segZ = l0z + t * ldz;
        double segDist = Math.sqrt(segX * segX + segY * segY + segZ * segZ);
        if (segDist < EPS) {
            return new RepresentativePoint(rx, ry, rz, EPS, 1.0);
        }

        // Radius-Verschiebung senkrecht zur Röhrenachse hin zum Reflexionsstrahl.
        double segDotR = segX * rx + segY * ry + segZ * rz;
        double cx = segDotR * rx - segX;
        double cy = segDotR * ry - segY;
        double cz = segDotR * rz - segZ;
        double cLen = Math.sqrt(cx * cx + cy * cy + cz * cz);
        double factor = cLen > EPS ? Math.min(1.0, light.radius() / cLen) : 0.0;

        double repX = segX + cx * factor;
        double repY = segY + cy * factor;
        double repZ = segZ + cz * factor;
        double repDist = Math.sqrt(repX * repX + repY * repY + repZ * repZ);
        if (repDist < EPS) {
            repX = segX;
            repY = segY;
            repZ = segZ;
            repDist = segDist;
        }

        double alpha = clamp(roughness * roughness, MIN_ALPHA, 1.0);
        double effectiveDist = Math.max(segDist, light.radius() + EPS);
        double halfLength = 0.5 * Math.sqrt(ldLenSq);
        double alphaRadial = clamp(alpha + light.radius() / (2.0 * effectiveDist), alpha, 1.0);
        double alphaAxial = clamp(alpha + (light.radius() + halfLength) / (2.0 * effectiveDist), alpha, 1.0);
        double norm = (alpha / alphaRadial) * (alpha / alphaAxial);

        return new RepresentativePoint(repX / repDist, repY / repDist, repZ / repDist, effectiveDist, norm);
    }

    /**
     * Wertet den energienormierten GGX-Specular-Beitrag einer Kugellampe an einem Oberflächenpunkt aus.
     *
     * @param light     Kugellicht
     * @param px        Oberflächenpunkt X
     * @param py        Oberflächenpunkt Y
     * @param pz        Oberflächenpunkt Z
     * @param nx        normierte Oberflächennormale X
     * @param ny        normierte Oberflächennormale Y
     * @param nz        normierte Oberflächennormale Z
     * @param vx        normierter Blickvektor (vom Punkt zur Kamera) X
     * @param vy        normierter Blickvektor Y
     * @param vz        normierter Blickvektor Z
     * @param roughness perzeptuelle Rauheit in {@code [0, 1]}
     * @param f0        Basis-Fresnel-Reflexion in {@code [0, 1]}
     * @return Specular-Strahldichte
     */
    public static double evaluateSphereSpecular(
            SphereLight light,
            double px, double py, double pz,
            double nx, double ny, double nz,
            double vx, double vy, double vz,
            double roughness,
            double f0
    ) {
        double nDotV = nx * vx + ny * vy + nz * vz;
        if (nDotV <= 0.0) {
            return 0.0;
        }
        double rx = 2.0 * nDotV * nx - vx;
        double ry = 2.0 * nDotV * ny - vy;
        double rz = 2.0 * nDotV * nz - vz;
        RepresentativePoint rep = representativePoint(light, px, py, pz, rx, ry, rz, roughness);
        return evaluateGgxAtRepPoint(rep, light.intensity(), nx, ny, nz, vx, vy, vz, nDotV, roughness, f0);
    }

    /**
     * Wertet den energienormierten GGX-Specular-Beitrag einer Röhrenlampe an einem Oberflächenpunkt aus.
     *
     * @param light     Röhrenlicht
     * @param px        Oberflächenpunkt X
     * @param py        Oberflächenpunkt Y
     * @param pz        Oberflächenpunkt Z
     * @param nx        normierte Oberflächennormale X
     * @param ny        normierte Oberflächennormale Y
     * @param nz        normierte Oberflächennormale Z
     * @param vx        normierter Blickvektor X
     * @param vy        normierter Blickvektor Y
     * @param vz        normierter Blickvektor Z
     * @param roughness perzeptuelle Rauheit in {@code [0, 1]}
     * @param f0        Basis-Fresnel-Reflexion in {@code [0, 1]}
     * @return Specular-Strahldichte
     */
    public static double evaluateTubeSpecular(
            TubeLight light,
            double px, double py, double pz,
            double nx, double ny, double nz,
            double vx, double vy, double vz,
            double roughness,
            double f0
    ) {
        double nDotV = nx * vx + ny * vy + nz * vz;
        if (nDotV <= 0.0) {
            return 0.0;
        }
        double rx = 2.0 * nDotV * nx - vx;
        double ry = 2.0 * nDotV * ny - vy;
        double rz = 2.0 * nDotV * nz - vz;
        RepresentativePoint rep = representativePoint(light, px, py, pz, rx, ry, rz, roughness);
        return evaluateGgxAtRepPoint(rep, light.intensity(), nx, ny, nz, vx, vy, vz, nDotV, roughness, f0);
    }

    private static double evaluateGgxAtRepPoint(
            RepresentativePoint rep,
            float intensity,
            double nx, double ny, double nz,
            double vx, double vy, double vz,
            double nDotV,
            double roughness,
            double f0
    ) {
        double nDotL = nx * rep.dirX() + ny * rep.dirY() + nz * rep.dirZ();
        if (nDotL <= 0.0) {
            return 0.0;
        }
        double hx = vx + rep.dirX();
        double hy = vy + rep.dirY();
        double hz = vz + rep.dirZ();
        double hLen = Math.sqrt(hx * hx + hy * hy + hz * hz);
        if (hLen < EPS) {
            return 0.0;
        }
        hx /= hLen;
        hy /= hLen;
        hz /= hLen;

        double nDotH = Math.max(0.0, nx * hx + ny * hy + nz * hz);
        double vDotH = Math.max(0.0, vx * hx + vy * hy + vz * hz);
        double alpha = clamp(roughness * roughness, MIN_ALPHA, 1.0);
        double a2 = alpha * alpha;
        double denom = nDotH * nDotH * (a2 - 1.0) + 1.0;
        double d = a2 / (Math.PI * denom * denom);

        double ggxV = nDotL * Math.sqrt(nDotV * nDotV * (1.0 - a2) + a2);
        double ggxL = nDotV * Math.sqrt(nDotL * nDotL * (1.0 - a2) + a2);
        double vis = 0.5 / Math.max(ggxV + ggxL, 1e-7);

        double x = clamp(1.0 - vDotH, 0.0, 1.0);
        double x2 = x * x;
        double fresnel = f0 + (1.0 - f0) * (x2 * x2 * x);

        double attenuation = intensity / (rep.distance() * rep.distance());
        return d * vis * fresnel * rep.energyNormalization() * nDotL * attenuation;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
