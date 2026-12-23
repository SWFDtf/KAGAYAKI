package de.swfdtf.graphics;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Gerichtete 2D-Sonnen-/Mondschatten über große Scroll-Welten ({@code #1456}) mit Ortho-Kaskaden.
 *
 * <p>Verdecker werden auf die Achse quer zur Lichtrichtung projiziert; jede Kaskade speichert je Texel die
 * kleinste Tiefe entlang der Lichtrichtung. Die Texel liegen auf einem <em>weltfesten</em> Raster
 * ({@code index = floor(u / texel)}), die Kamera verschiebt nur das gespeicherte Fenster um ganze Texel — daher
 * ändert sich die Sichtbarkeit eines Weltpunkts beim Schwenk nicht (kein Kantenzittern). Kaskade {@code c} hat die
 * vierfache Texelgröße der vorigen; in den äußeren 20 % wird stufenlos zur nächsten überblendet. Zitterfreiheit gilt,
 * solange der sichtbare Bereich innerhalb der inneren 80 % der Kaskade 0 liegt.</p>
 */
public final class SunShadow2D {

    private static final double BLEND = 0.2;
    private static final double BIAS = 0.5;

    /**
     * Verdeckende Strecke in Weltkoordinaten.
     *
     * @param x1 Anfang x
     * @param y1 Anfang y
     * @param x2 Ende x
     * @param y2 Ende y
     */
    public record Occluder(double x1, double y1, double x2, double y2) {
    }

    /** GLSL-Sichtbarkeit einer Kaskade: Tiefenkarte als {@code R32F}-Zeile, gleiche Texelindizes wie auf der CPU. */
    public static final String FRAGMENT_GLSL = """
            #version 330 core
            uniform sampler2D uDepth;
            uniform vec2 uDir;
            uniform vec2 uOrigin;
            uniform float uTexel;
            uniform int uFirst;
            out vec4 fragColor;
            float lit(int i, float d) {
                int n = textureSize(uDepth, 0).x;
                if (i < 0 || i >= n) {
                    return 1.0;
                }
                return d > texelFetch(uDepth, ivec2(i, 0), 0).r + 0.5 ? 0.0 : 1.0;
            }
            void main() {
                vec2 p = uOrigin + gl_FragCoord.xy;
                float x = dot(p, vec2(-uDir.y, uDir.x)) / uTexel - 0.5;
                float d = dot(p, uDir);
                float base = floor(x);
                int i = int(base) - uFirst;
                fragColor = vec4(mix(lit(i, d), lit(i + 1, d), x - base), 0.0, 0.0, 1.0);
            }
            """;

    private final double dirX;
    private final double dirY;
    private final double baseTexel;
    private final float[][] depth;
    private final long[] first;
    private double cameraU;

    /**
     * Erzeugt die Kaskaden.
     *
     * @param dirX       Lichtlaufrichtung x (von der Sonne weg)
     * @param dirY       Lichtlaufrichtung y
     * @param cascades   Zahl der Kaskaden ({@code >= 1})
     * @param resolution Texel je Kaskade ({@code >= 8})
     * @param baseTexel  Texelgröße der Kaskade 0 in Weltpixeln ({@code > 0})
     * @throws IllegalArgumentException bei Nullrichtung oder ungültigen Größen
     */
    public SunShadow2D(double dirX, double dirY, int cascades, int resolution, double baseTexel) {
        double len = Math.hypot(dirX, dirY);
        if (!(len > 0.0) || cascades < 1 || resolution < 8 || !(baseTexel > 0.0)) {
            throw new IllegalArgumentException("Ungültige Sonnenschatten-Parameter");
        }
        this.dirX = dirX / len;
        this.dirY = dirY / len;
        this.baseTexel = baseTexel;
        this.depth = new float[cascades][resolution];
        this.first = new long[cascades];
    }

    /**
     * Texelgröße einer Kaskade.
     *
     * @param cascade Index
     * @return Weltpixel je Texel
     */
    public double texelSize(int cascade) {
        return baseTexel * (1L << (2 * cascade));
    }

    /**
     * Absoluter Weltindex des ersten Texels einer Kaskade (seit dem letzten {@link #render}).
     *
     * @param cascade Index
     * @return Texelindex
     */
    public long firstTexel(int cascade) {
        return first[cascade];
    }

    /**
     * Tiefenkarte einer Kaskade (Kopie), {@code +Infinity} = kein Verdecker.
     *
     * @param cascade Index
     * @return Tiefen
     */
    public float[] depthMap(int cascade) {
        return depth[cascade].clone();
    }

    /**
     * Rastert die Verdecker in alle Kaskaden um die Kamera.
     *
     * @param cameraX   Kameramitte x
     * @param cameraY   Kameramitte y
     * @param occluders Verdecker
     */
    public void render(double cameraX, double cameraY, List<Occluder> occluders) {
        Objects.requireNonNull(occluders, "occluders");
        cameraU = u(cameraX, cameraY);
        for (int c = 0; c < depth.length; c++) {
            float[] map = depth[c];
            double texel = texelSize(c);
            first[c] = (long) Math.floor(cameraU / texel) - map.length / 2;
            Arrays.fill(map, Float.POSITIVE_INFINITY);
            for (Occluder o : occluders) {
                double u1 = u(o.x1(), o.y1());
                double u2 = u(o.x2(), o.y2());
                double d1 = d(o.x1(), o.y1());
                double d2 = d(o.x2(), o.y2());
                long from = Math.max(first[c], (long) Math.ceil(Math.min(u1, u2) / texel - 0.5));
                long to = Math.min(first[c] + map.length - 1, (long) Math.floor(Math.max(u1, u2) / texel - 0.5));
                for (long k = from; k <= to; k++) {
                    double t = u1 == u2 ? 0.0 : ((k + 0.5) * texel - u1) / (u2 - u1);
                    int i = (int) (k - first[c]);
                    map[i] = Math.min(map[i], (float) (d1 + (d2 - d1) * t));
                }
            }
        }
    }

    /**
     * Sichtbarkeit eines Weltpunkts zur Sonne.
     *
     * @param x Welt x
     * @param y Welt y
     * @return {@code 0} (Schatten) bis {@code 1} (Licht), an Kanten linear gefiltert
     */
    public double visibility(double x, double y) {
        double u = u(x, y);
        double d = d(x, y);
        for (int c = 0; c < depth.length; c++) {
            double half = depth[c].length * 0.5 * texelSize(c);
            double r = Math.abs(u - cameraU) / half;
            if (r < 1.0) {
                double v = sample(c, u, d);
                double w = Math.clamp((r - (1.0 - BLEND)) / BLEND, 0.0, 1.0);
                if (w > 0.0 && c + 1 < depth.length) {
                    v += (sample(c + 1, u, d) - v) * w * w * (3.0 - 2.0 * w);
                }
                return v;
            }
        }
        return 1.0;
    }

    private double sample(int c, double u, double d) {
        double x = u / texelSize(c) - 0.5;
        long base = (long) Math.floor(x);
        double f = x - base;
        return lit(c, base, d) * (1.0 - f) + lit(c, base + 1, d) * f;
    }

    private double lit(int c, long k, double d) {
        long i = k - first[c];
        return i >= 0 && i < depth[c].length && d > depth[c][(int) i] + BIAS ? 0.0 : 1.0;
    }

    private double u(double x, double y) {
        return -dirY * x + dirX * y;
    }

    private double d(double x, double y) {
        return dirX * x + dirY * y;
    }
}
