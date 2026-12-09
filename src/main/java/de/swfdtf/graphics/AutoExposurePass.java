package de.swfdtf.graphics;

/**
 * HDR-Luminanz-Histogramm und adaptive Belichtung ({@code #1434}).
 *
 * <p>Die Luminanz (Rec.&nbsp;709) jedes Pixels wird in ein 256-Bin-Histogramm über {@code log2(L)} im Bereich
 * {@code [minEv, maxEv]} einsortiert; Bin 0 nimmt Pixel unterhalb der Mindestluminanz auf und zählt nicht zum
 * Mittelwert. Aus dem (optional an den Rändern beschnittenen) Histogramm ergibt sich die mittlere
 * Log-Luminanz und daraus der Ziel-EV {@code log2(Lavg / keyValue) + Kompensation}. Die Eye-Adaptation
 * nähert den aktuellen EV exponentiell dem Ziel an (framerate-unabhängig, getrennte Raten für hell
 * und dunkel); der Belichtungsfaktor ist {@code 2^(−EV)}.</p>
 *
 * <p>{@link #HISTOGRAM_COMPUTE_GLSL} enthält den Compute-Shader (GLSL 4.30) der GPU-Variante, {@link
 * #HISTOGRAM_POINT_VERTEX_GLSL} die für OpenGL 4.1 ohne Compute-Shader taugliche Scatter-Variante (ein Punkt
 * je Pixel, additives Blending in ein {@code 256×1}-{@code R32F}-Ziel). Beide teilen {@link #binOf}.</p>
 */
public final class AutoExposurePass {

    /** Anzahl der Histogramm-Bins. */
    public static final int BINS = 256;

    /** Compute-Shader (GLSL 4.30): Histogramm mit Workgroup-lokalem Zwischenhistogramm. */
    public static final String HISTOGRAM_COMPUTE_GLSL = """
            #version 430
            layout(local_size_x = 16, local_size_y = 16) in;
            layout(binding = 0, rgba16f) uniform readonly image2D uHdr;
            layout(std430, binding = 1) buffer Histogram { uint bins[256]; };
            uniform float uMinEv;
            uniform float uInvRangeEv;
            shared uint localBins[256];
            void main() {
                localBins[gl_LocalInvocationIndex] = 0u;
                barrier();
                ivec2 size = imageSize(uHdr);
                if (gl_GlobalInvocationID.x < uint(size.x) && gl_GlobalInvocationID.y < uint(size.y)) {
                    vec3 c = imageLoad(uHdr, ivec2(gl_GlobalInvocationID.xy)).rgb;
                    float lum = dot(c, vec3(0.2126, 0.7152, 0.0722));
                    uint bin = 0u;
                    if (lum > 1e-9) {
                        float t = clamp((log2(lum) - uMinEv) * uInvRangeEv, 0.0, 1.0);
                        bin = uint(t * 254.0 + 1.0);
                    }
                    atomicAdd(localBins[bin], 1u);
                }
                barrier();
                atomicAdd(bins[gl_LocalInvocationIndex], localBins[gl_LocalInvocationIndex]);
            }
            """;

    /** Vertex-Shader (GLSL 3.30) der Scatter-Variante: ein Punkt je Texel, Position = Bin im 256×1-Ziel. */
    public static final String HISTOGRAM_POINT_VERTEX_GLSL = """
            #version 330 core
            uniform sampler2D uHdr;
            uniform float uMinEv;
            uniform float uInvRangeEv;
            void main() {
                ivec2 size = textureSize(uHdr, 0);
                ivec2 p = ivec2(gl_VertexID % size.x, gl_VertexID / size.x);
                vec3 c = texelFetch(uHdr, p, 0).rgb;
                float lum = dot(c, vec3(0.2126, 0.7152, 0.0722));
                float bin = 0.0;
                if (lum > 1e-9) {
                    float t = clamp((log2(lum) - uMinEv) * uInvRangeEv, 0.0, 1.0);
                    bin = floor(t * 254.0 + 1.0);
                }
                gl_Position = vec4((bin + 0.5) / 256.0 * 2.0 - 1.0, 0.0, 0.0, 1.0);
                gl_PointSize = 1.0;
            }
            """;

    private static final double MIDDLE_GRAY = 0.18;

    private final double minEv;
    private final double maxEv;
    private final double speedUp;
    private final double speedDown;
    private final double lowPercent;
    private final double highPercent;
    private final double compensationEv;
    private double currentEv;
    private double targetEv;
    private boolean initialized;

    /**
     * Erzeugt den Pass mit Standardwerten: Bereich {@code −9..+9} EV, Adaptionsraten 8 /s (heller) und 4 /s
     * (dunkler), keine Histogramm-Beschneidung, keine Kompensation.
     */
    public AutoExposurePass() {
        this(-9.0, 9.0, 8.0, 4.0, 0.0, 1.0, 0.0);
    }

    /**
     * Erzeugt den Pass mit eigener Konfiguration.
     *
     * @param minEv          untere Grenze der Log2-Luminanz
     * @param maxEv          obere Grenze der Log2-Luminanz
     * @param speedUp        Adaptionsrate in {@code 1/s}, wenn die Szene heller wird
     * @param speedDown      Adaptionsrate in {@code 1/s}, wenn die Szene dunkler wird
     * @param lowPercent     untere Beschneidung (Anteil {@code 0..1} der dunkelsten Pixel, die ignoriert werden)
     * @param highPercent    obere Grenze (Anteil {@code 0..1}; {@code 0,95} ignoriert die hellsten 5 %)
     * @param compensationEv Belichtungskorrektur in EV
     * @throws IllegalArgumentException bei ungültigem Bereich oder Raten
     */
    public AutoExposurePass(double minEv, double maxEv, double speedUp, double speedDown, double lowPercent,
                            double highPercent, double compensationEv) {
        if (!(maxEv > minEv) || speedUp <= 0 || speedDown <= 0 || lowPercent < 0 || highPercent > 1
                || lowPercent >= highPercent) {
            throw new IllegalArgumentException("Ungültige Auto-Exposure-Konfiguration");
        }
        this.minEv = minEv;
        this.maxEv = maxEv;
        this.speedUp = speedUp;
        this.speedDown = speedDown;
        this.lowPercent = lowPercent;
        this.highPercent = highPercent;
        this.compensationEv = compensationEv;
    }

    /**
     * Liefert die Rec.-709-Luminanz.
     *
     * @param r Rot (linear)
     * @param g Grün (linear)
     * @param b Blau (linear)
     * @return Luminanz
     */
    public static double luminance(double r, double g, double b) {
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    /**
     * Ordnet eine Luminanz einem Bin zu (identisch zur GLSL-Variante).
     *
     * @param lum Luminanz (linear)
     * @return Bin {@code 0..255} (0 = praktisch schwarz)
     */
    public int binOf(double lum) {
        if (!(lum > 1e-9)) {
            return 0;
        }
        double t = Math.clamp((Math.log(lum) / Math.log(2.0) - minEv) / (maxEv - minEv), 0.0, 1.0);
        return (int) (t * 254.0 + 1.0);
    }

    /**
     * Liefert den Log2-Luminanzwert der Mitte eines Bins.
     *
     * @param bin Bin {@code 1..255}
     * @return {@code log2(L)} der Bin-Mitte
     */
    public double binCenterEv(int bin) {
        return minEv + (bin - 1 + 0.5) / 254.0 * (maxEv - minEv);
    }

    /**
     * Baut das Histogramm aus RGB-Pixeln.
     *
     * @param rgb        linearer HDR-Puffer {@code r,g,b} je Pixel (oder {@code r,g,b,a} mit {@code stride 4})
     * @param stride     Kanäle je Pixel ({@code 3} oder {@code 4})
     * @param pixelCount Anzahl der Pixel
     * @return Histogramm mit {@value #BINS} Zählern
     */
    public int[] buildHistogram(float[] rgb, int stride, int pixelCount) {
        int[] hist = new int[BINS];
        for (int i = 0; i < pixelCount; i++) {
            int o = i * stride;
            hist[binOf(luminance(rgb[o], rgb[o + 1], rgb[o + 2]))]++;
        }
        return hist;
    }

    /**
     * Berechnet die mittlere Log2-Luminanz (EV) aus dem Histogramm ohne Bin 0 und mit Beschneidung.
     *
     * @param hist Histogramm mit {@value #BINS} Zählern
     * @return mittlere {@code log2(L)}; {@code minEv}, wenn alle Pixel schwarz sind
     */
    public double averageLogLuminanceEv(int[] hist) {
        long total = 0;
        for (int b = 1; b < BINS; b++) {
            total += hist[b];
        }
        if (total == 0) {
            return minEv;
        }
        double lo = lowPercent * total;
        double hi = highPercent * total;
        double seen = 0;
        double sum = 0;
        double weight = 0;
        for (int b = 1; b < BINS; b++) {
            double from = Math.max(seen, lo);
            double to = Math.min(seen + hist[b], hi);
            if (to > from) {
                sum += (to - from) * binCenterEv(b);
                weight += to - from;
            }
            seen += hist[b];
        }
        return weight > 0 ? sum / weight : minEv;
    }

    /**
     * Berechnet den Ziel-EV einer Szene: {@code log2(Lavg / 0,18) + Kompensation}.
     *
     * @param hist Histogramm
     * @return Ziel-EV
     */
    public double targetEvOf(int[] hist) {
        return averageLogLuminanceEv(hist) - Math.log(MIDDLE_GRAY) / Math.log(2.0) + compensationEv;
    }

    /**
     * Führt einen Adaptionsschritt aus. Der erste Aufruf springt direkt auf das Ziel.
     *
     * @param hist Histogramm der aktuellen Szene
     * @param dt   Frame-Zeit in Sekunden
     * @return aktueller (adaptierter) EV
     */
    public double update(int[] hist, double dt) {
        targetEv = targetEvOf(hist);
        if (!initialized) {
            currentEv = targetEv;
            initialized = true;
            return currentEv;
        }
        double speed = targetEv > currentEv ? speedUp : speedDown;
        currentEv += (targetEv - currentEv) * (1.0 - Math.exp(-speed * dt));
        return currentEv;
    }

    /**
     * Liefert den aktuellen Ziel-EV der letzten Messung.
     *
     * @return Ziel-EV
     */
    public double targetEv() {
        return targetEv;
    }

    /**
     * Liefert den adaptierten EV.
     *
     * @return aktueller EV
     */
    public double currentEv() {
        return currentEv;
    }

    /**
     * Liefert den Belichtungsfaktor, mit dem die HDR-Farbe multipliziert wird.
     *
     * @return {@code 2^(−EV)}
     */
    public double exposureMultiplier() {
        return Math.pow(2.0, -currentEv);
    }

    /**
     * Liefert die untere Grenze der Log2-Luminanz.
     *
     * @return {@code minEv}
     */
    public double minEv() {
        return minEv;
    }

    /**
     * Liefert die obere Grenze der Log2-Luminanz.
     *
     * @return {@code maxEv}
     */
    public double maxEv() {
        return maxEv;
    }
}
