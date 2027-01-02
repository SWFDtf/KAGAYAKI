package de.swfdtf.graphics;

/**
 * Energieerhaltender Multi-Scattering-GGX-BRDF nach Kulla und Conty ({@code #4703}).
 *
 * <p>Kompensiert den starken Energieverlust des klassischen Single-Scattering-GGX bei hoher Rauheit über eine
 * vorberechnete Richtungsalbedo-Tabelle {@code E(mu, roughness)} (erzeugt per Heitz-VNDF-Importance-Sampling)
 * sowie das hemisphärische Mittel {@code E_avg(roughness)}. Der zusätzliche Multi-Scattering-Term lautet für
 * einen weißen Leiter ({@code F0 = 1}):</p>
 * <pre>
 *   f_ms(mu_o, mu_i) = (1 - E(mu_o)) * (1 - E(mu_i)) / (pi * (1 - E_avg))
 * </pre>
 * <p>Im weißen Furnace-Test ({@code F0 = 1}, konstante Umgebungsleuchtdichte {@code 1}) ergibt die Summe
 * {@code f_ss + f_ms} auch bei maximaler Rauheit ({@code roughness = 1.0}) zwischen 98 % und 100 %
 * reflektierte Energie.</p>
 */
public final class MultiScatterGgx {

    /** Standardauflösung der 2D-Richtungsalbedo-LUT je Achse ({@code mu} und {@code roughness}). */
    public static final int DEFAULT_LUT_SIZE = 65;
    /** Standardanzahl der VNDF-Quasi-Monte-Carlo-Samples pro LUT-Texel. */
    public static final int DEFAULT_LUT_SAMPLES = 512;

    private static final double MIN_ALPHA = 1e-4;
    private static final double MIN_COS = 1e-4;
    private static final double DIRECT_QUAD_ALPHA_THRESHOLD = 0.2;
    private static final int DIRECT_MU_STEPS = 48;
    private static final int DIRECT_PHI_STEPS = 24;

    private final int lutSize;
    private final float[] directionalAlbedoLut;
    private final float[] averageAlbedoLut;

    /**
     * Erzeugt das Multi-Scattering-GGX-Modell und berechnet die Energie-LUTs mit Standardauflösung.
     */
    public MultiScatterGgx() {
        this(DEFAULT_LUT_SIZE, DEFAULT_LUT_SAMPLES);
    }

    /**
     * Erzeugt das Multi-Scattering-GGX-Modell mit konfigurierbarer LUT-Auflösung und Sample-Anzahl.
     *
     * @param lutSize    Auflösung je Achse ({@code >= 4})
     * @param sampleCount VNDF-Samples je Texel ({@code >= 16})
     */
    public MultiScatterGgx(int lutSize, int sampleCount) {
        if (lutSize < 4 || sampleCount < 16) {
            throw new IllegalArgumentException("lutSize >= 4 und sampleCount >= 16 erforderlich");
        }
        this.lutSize = lutSize;
        this.directionalAlbedoLut = new float[lutSize * lutSize];
        this.averageAlbedoLut = new float[lutSize];
        precomputeLuts(sampleCount);
    }

    /**
     * Liefert die Achsenauflösung der vorberechneten LUT.
     *
     * @return Texel pro Achse
     */
    public int lutSize() {
        return lutSize;
    }

    /**
     * Liefert eine Kopie der 2D-Richtungsalbedo-LUT {@code E(mu, roughness)} für GPU-Uploads
     * (Zeilen = {@code roughness}, Spalten = {@code mu}).
     *
     * @return Kopie der {@code lutSize * lutSize} Floats
     */
    public float[] directionalAlbedoLutCopy() {
        return directionalAlbedoLut.clone();
    }

    /**
     * Liefert eine Kopie der 1D-LUT {@code E_avg(roughness)}.
     *
     * @return Kopie der {@code lutSize} Floats
     */
    public float[] averageAlbedoLutCopy() {
        return averageAlbedoLut.clone();
    }

    /**
     * Liest die bilineare Richtungsalbedo {@code E(cosTheta, roughness)} aus der LUT.
     *
     * @param cosTheta  Kosinus des Einfalls- oder Blickwinkels in {@code [0, 1]}
     * @param roughness perzeptuelle Rauheit in {@code [0, 1]}
     * @return Richtungsalbedo in {@code [0, 1]}
     */
    public double sampleDirectionalAlbedo(double cosTheta, double roughness) {
        double mu = clamp(cosTheta, 0.0, 1.0);
        double r = clamp(roughness, 0.0, 1.0);
        double fx = mu * (lutSize - 1);
        double fy = r * (lutSize - 1);
        int x0 = (int) Math.floor(fx);
        int y0 = (int) Math.floor(fy);
        int x1 = Math.min(x0 + 1, lutSize - 1);
        int y1 = Math.min(y0 + 1, lutSize - 1);
        double tx = fx - x0;
        double ty = fy - y0;

        double c00 = directionalAlbedoLut[y0 * lutSize + x0];
        double c10 = directionalAlbedoLut[y0 * lutSize + x1];
        double c01 = directionalAlbedoLut[y1 * lutSize + x0];
        double c11 = directionalAlbedoLut[y1 * lutSize + x1];
        double c0 = c00 + (c10 - c00) * tx;
        double c1 = c01 + (c11 - c01) * tx;
        return clamp(c0 + (c1 - c0) * ty, 0.0, 1.0);
    }

    /**
     * Liest die mittlere hemisphärische Albedo {@code E_avg(roughness)} aus der 1D-LUT.
     *
     * @param roughness perzeptuelle Rauheit in {@code [0, 1]}
     * @return mittlere Albedo in {@code [0, 1]}
     */
    public double sampleAverageAlbedo(double roughness) {
        double r = clamp(roughness, 0.0, 1.0);
        double fy = r * (lutSize - 1);
        int y0 = (int) Math.floor(fy);
        int y1 = Math.min(y0 + 1, lutSize - 1);
        double ty = fy - y0;
        double val = averageAlbedoLut[y0] + (averageAlbedoLut[y1] - averageAlbedoLut[y0]) * ty;
        return clamp(val, 0.0, 1.0);
    }

    /**
     * Wertet den klassischen Single-Scattering-GGX-BRDF für einen einzelnen Farbkanal aus.
     *
     * @param nDotV     {@code N·V} in {@code (0, 1]}
     * @param nDotL     {@code N·L} in {@code (0, 1]}
     * @param nDotH     {@code N·H} in {@code [0, 1]}
     * @param vDotH     {@code V·H} in {@code [0, 1]}
     * @param roughness perzeptuelle Rauheit in {@code [0, 1]}
     * @param f0        Basis-Fresnel-Reflexion bei senkrechtem Einfall in {@code [0, 1]}
     * @return BRDF-Wert {@code f_ss}
     */
    public static double evaluateSingleScatter(
            double nDotV,
            double nDotL,
            double nDotH,
            double vDotH,
            double roughness,
            double f0
    ) {
        if (nDotV <= 0.0 || nDotL <= 0.0 || nDotH <= 0.0) {
            return 0.0;
        }
        double alpha = Math.max(roughness * roughness, MIN_ALPHA);
        double d = ggxDistribution(nDotH, alpha);
        double vis = smithVisibilityCorrelated(nDotV, nDotL, alpha);
        double fresnel = fresnelSchlick(vDotH, f0);
        return fresnel * d * vis;
    }

    /**
     * Wertet ausschließlich den Kulla-Conty-Multi-Scattering-Korrekturterm aus.
     *
     * @param nDotV     {@code N·V} in {@code (0, 1]}
     * @param nDotL     {@code N·L} in {@code (0, 1]}
     * @param roughness perzeptuelle Rauheit in {@code [0, 1]}
     * @param f0        Basis-Fresnel-Reflexion in {@code [0, 1]}
     * @return zusätzlicher BRDF-Term {@code f_ms}
     */
    public double evaluateMultiScatterTerm(double nDotV, double nDotL, double roughness, double f0) {
        if (nDotV <= 0.0 || nDotL <= 0.0) {
            return 0.0;
        }
        double eAvg = sampleAverageAlbedo(roughness);
        double denom = 1.0 - eAvg;
        if (denom < 1e-6) {
            return 0.0;
        }
        double eV = sampleDirectionalAlbedo(nDotV, roughness);
        double eL = sampleDirectionalAlbedo(nDotL, roughness);
        double fMsBase = ((1.0 - eV) * (1.0 - eL)) / (Math.PI * denom);
        double fAvg = (20.0 / 21.0) * f0 + (1.0 / 21.0);
        double colorFactor = (fAvg * fAvg * eAvg) / Math.max(1e-7, 1.0 - fAvg * (1.0 - eAvg));
        return colorFactor * fMsBase;
    }

    /**
     * Wertet den vollständigen energieerhaltenden Multi-Scattering-GGX-BRDF ({@code f_ss + f_ms}) aus.
     *
     * @param nDotV     {@code N·V} in {@code (0, 1]}
     * @param nDotL     {@code N·L} in {@code (0, 1]}
     * @param nDotH     {@code N·H} in {@code [0, 1]}
     * @param vDotH     {@code V·H} in {@code [0, 1]}
     * @param roughness perzeptuelle Rauheit in {@code [0, 1]}
     * @param f0        Basis-Fresnel-Reflexion in {@code [0, 1]}
     * @return vollständiger BRDF-Wert
     */
    public double evaluate(
            double nDotV,
            double nDotL,
            double nDotH,
            double vDotH,
            double roughness,
            double f0
    ) {
        return evaluateSingleScatter(nDotV, nDotL, nDotH, vDotH, roughness, f0)
                + evaluateMultiScatterTerm(nDotV, nDotL, roughness, f0);
    }

    /**
     * Führt einen numerischen weißen Furnace-Test ({@code F0 = 1}, konstante Umgebungsleuchtdichte {@code 1})
     * über die obere Halbkugel aus.
     *
     * @param cosThetaV           Kosinus des Blickwinkels in {@code (0, 1]}
     * @param roughness           perzeptuelle Rauheit in {@code [0, 1]}
     * @param thetaSteps          Stützstellen entlang des Polarwinkels ({@code >= 8})
     * @param phiSteps            Stützstellen entlang des Azimutwinkels ({@code >= 8})
     * @param includeMultiScatter {@code true} für Multi-Scattering-GGX,
     *                            {@code false} für Single-Scattering-Referenz
     * @return Anteil der reflektierten Energie (Zielwert nahe {@code 1.0})
     */
    public double whiteFurnaceTest(
            double cosThetaV,
            double roughness,
            int thetaSteps,
            int phiSteps,
            boolean includeMultiScatter
    ) {
        if (cosThetaV <= 0.0 || cosThetaV > 1.0) {
            throw new IllegalArgumentException("cosThetaV muss in (0, 1] liegen: " + cosThetaV);
        }
        if (thetaSteps < 8 || phiSteps < 8) {
            throw new IllegalArgumentException("thetaSteps und phiSteps müssen >= 8 sein");
        }
        double sinThetaV = Math.sqrt(Math.max(0.0, 1.0 - cosThetaV * cosThetaV));
        double vx = sinThetaV;
        double vz = cosThetaV;

        // Integration direkt in mu = cos(theta_i) in [0, 1]: cos(theta)*sin(theta)*dTheta = mu*dMu.
        // Damit summiert sich 2 * sum(mu_k * dMu) exakt auf 1,0 ohne Quadratur-Überschwinger.
        double dMu = 1.0 / thetaSteps;
        double dPhi = (2.0 * Math.PI) / phiSteps;
        double integral = 0.0;

        for (int it = 0; it < thetaSteps; it++) {
            double cosL = (it + 0.5) * dMu;
            double sinL = Math.sqrt(Math.max(0.0, 1.0 - cosL * cosL));
            double solidFactor = cosL * dMu * dPhi;
            for (int ip = 0; ip < phiSteps; ip++) {
                double phiL = (ip + 0.5) * dPhi;
                double lx = sinL * Math.cos(phiL);
                double ly = sinL * Math.sin(phiL);
                double lz = cosL;

                double hx = vx + lx;
                double hy = ly;
                double hz = vz + lz;
                double hLen = Math.sqrt(hx * hx + hy * hy + hz * hz);
                if (hLen < 1e-10) {
                    continue;
                }
                hx /= hLen;
                hy /= hLen;
                hz /= hLen;

                double vDotH = Math.max(0.0, vx * hx + vz * hz);
                double brdf = includeMultiScatter
                        ? evaluate(cosThetaV, cosL, hz, vDotH, roughness, 1.0)
                        : evaluateSingleScatter(cosThetaV, cosL, hz, vDotH, roughness, 1.0);
                integral += brdf * solidFactor;
            }
        }
        return integral;
    }

    private void precomputeLuts(int sampleCount) {
        for (int iy = 0; iy < lutSize; iy++) {
            double roughness = (double) iy / (lutSize - 1);
            double alpha = Math.max(roughness * roughness, MIN_ALPHA);
            for (int ix = 0; ix < lutSize; ix++) {
                double mu = Math.max(MIN_COS, (double) ix / (lutSize - 1));
                double e = alpha >= DIRECT_QUAD_ALPHA_THRESHOLD
                        ? integrateDirectionalAlbedoDirect(mu, alpha)
                        : integrateDirectionalAlbedo(mu, alpha, sampleCount);
                directionalAlbedoLut[iy * lutSize + ix] = (float) clamp(e, 0.0, 1.0);
            }
        }
        // Exaktes analytisches Integral E_avg(r) = 2 * integral_0^1 E_LUT(mu, r) * mu dmu
        // über die stückweise lineare LUT (vermeidet Quadraturfehler im Nenner 1 - E_avg).
        double h = 1.0 / (lutSize - 1);
        for (int iy = 0; iy < lutSize; iy++) {
            int row = iy * lutSize;
            double integral = 0.0;
            double maxConcavity = 0.0;
            for (int ix = 0; ix < lutSize - 1; ix++) {
                double mu0 = ix * h;
                double e0 = directionalAlbedoLut[row + ix];
                double e1 = directionalAlbedoLut[row + ix + 1];
                integral += h * (e0 * (0.5 * mu0 + h / 6.0) + e1 * (0.5 * mu0 + h / 3.0));
                if (ix > 0) {
                    double secondDiff = e1 - 2.0 * e0 + directionalAlbedoLut[row + ix - 1];
                    if (secondDiff < 0.0) {
                        maxConcavity = Math.max(maxConcavity, -secondDiff * 0.125);
                    }
                }
            }
            // Bei konkaven Kurvenabschnitten verhindert der Sehnenfehler-Zuschlag Energie > 1.
            double eAvg = clamp(2.0 * integral - maxConcavity, 0.0, 1.0);
            averageAlbedoLut[iy] = (float) eAvg;
        }
    }

    private static double integrateDirectionalAlbedoDirect(double mu, double alpha) {
        double sinThetaV = Math.sqrt(Math.max(0.0, 1.0 - mu * mu));
        double vx = sinThetaV;
        double vz = mu;
        double dMu = 1.0 / DIRECT_MU_STEPS;
        double dPhi = Math.PI / DIRECT_PHI_STEPS;
        double integral = 0.0;

        for (int it = 0; it < DIRECT_MU_STEPS; it++) {
            double cosL = (it + 0.5) * dMu;
            double sinL = Math.sqrt(Math.max(0.0, 1.0 - cosL * cosL));
            // Symmetrie in phi: [0, pi] mit Faktor 2 entspricht [0, 2*pi].
            double weight = 2.0 * cosL * dMu * dPhi;
            for (int ip = 0; ip < DIRECT_PHI_STEPS; ip++) {
                double phiL = (ip + 0.5) * dPhi;
                double lx = sinL * Math.cos(phiL);
                double ly = sinL * Math.sin(phiL);
                double lz = cosL;

                double hx = vx + lx;
                double hy = ly;
                double hz = vz + lz;
                double hLen = Math.sqrt(hx * hx + hy * hy + hz * hz);
                if (hLen < 1e-10) {
                    continue;
                }
                hz /= hLen;

                double d = ggxDistribution(hz, alpha);
                double vis = smithVisibilityCorrelated(mu, cosL, alpha);
                integral += d * vis * weight;
            }
        }
        return integral;
    }

    private static double integrateDirectionalAlbedo(double mu, double alpha, int sampleCount) {
        double sinTheta = Math.sqrt(Math.max(0.0, 1.0 - mu * mu));
        double vx = sinTheta;
        double vz = mu;
        double lambdaV = smithLambda(mu, alpha);

        double sum = 0.0;
        for (int s = 0; s < sampleCount; s++) {
            double u1 = (s + 0.5) / sampleCount;
            double u2 = radicalInverseVdC(s);
            double[] h = sampleGgxVndf(vx, vz, alpha, u1, u2);
            double vDotH = vx * h[0] + vz * h[2];
            double lz = 2.0 * vDotH * h[2] - vz;
            if (lz > 0.0) {
                double lambdaL = smithLambda(lz, alpha);
                sum += (1.0 + lambdaV) / (1.0 + lambdaV + lambdaL);
            }
        }
        return sum / sampleCount;
    }

    private static double[] sampleGgxVndf(double vx, double vz, double alpha, double u1, double u2) {
        double vhx = alpha * vx;
        double vhz = vz;
        double vhLen = Math.sqrt(vhx * vhx + vhz * vhz);
        vhx /= vhLen;
        vhz /= vhLen;

        double t1x = 0.0;
        double t1y = 1.0;
        double t2x = -vhz;
        double t2z = vhx;

        double r = Math.sqrt(u1);
        double phi = 2.0 * Math.PI * u2;
        double p1 = r * Math.cos(phi);
        double p2 = r * Math.sin(phi);
        double s = 0.5 * (1.0 + vhz);
        p2 = (1.0 - s) * Math.sqrt(Math.max(0.0, 1.0 - p1 * p1)) + s * p2;
        double p3 = Math.sqrt(Math.max(0.0, 1.0 - p1 * p1 - p2 * p2));

        double nhx = p1 * t1x + p2 * t2x + p3 * vhx;
        double nhy = p1 * t1y;
        double nhz = p2 * t2z + p3 * vhz;

        double hx = alpha * nhx;
        double hy = alpha * nhy;
        double hz = Math.max(0.0, nhz);
        double hLen = Math.sqrt(hx * hx + hy * hy + hz * hz);
        if (hLen < 1e-12) {
            return new double[]{0.0, 0.0, 1.0};
        }
        return new double[]{hx / hLen, hy / hLen, hz / hLen};
    }

    private static double ggxDistribution(double nDotH, double alpha) {
        double a2 = alpha * alpha;
        double denom = nDotH * nDotH * (a2 - 1.0) + 1.0;
        return a2 / (Math.PI * denom * denom);
    }

    private static double smithVisibilityCorrelated(double nDotV, double nDotL, double alpha) {
        double a2 = alpha * alpha;
        double ggxV = nDotL * Math.sqrt(nDotV * nDotV * (1.0 - a2) + a2);
        double ggxL = nDotV * Math.sqrt(nDotL * nDotL * (1.0 - a2) + a2);
        return 0.5 / Math.max(ggxV + ggxL, 1e-7);
    }

    private static double smithLambda(double cosTheta, double alpha) {
        double c = Math.max(cosTheta, MIN_COS);
        double a2 = alpha * alpha;
        double tan2 = Math.max(0.0, (1.0 - c * c) / (c * c));
        return (-1.0 + Math.sqrt(1.0 + a2 * tan2)) * 0.5;
    }

    private static double fresnelSchlick(double vDotH, double f0) {
        double x = clamp(1.0 - vDotH, 0.0, 1.0);
        double x2 = x * x;
        return f0 + (1.0 - f0) * (x2 * x2 * x);
    }

    private static double radicalInverseVdC(int bits) {
        int b = (bits << 16) | (bits >>> 16);
        b = ((b & 0x55555555) << 1) | ((b & 0xAAAAAAAA) >>> 1);
        b = ((b & 0x33333333) << 2) | ((b & 0xCCCCCCCC) >>> 2);
        b = ((b & 0x0F0F0F0F) << 4) | ((b & 0xF0F0F0F0) >>> 4);
        b = ((b & 0x00FF00FF) << 8) | ((b & 0xFF00FF00) >>> 8);
        return Integer.toUnsignedLong(b) * 2.3283064365386963e-10;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
