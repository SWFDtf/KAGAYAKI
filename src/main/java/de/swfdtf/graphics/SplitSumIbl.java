package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.nio.FloatBuffer;
import java.nio.ShortBuffer;

/**
 * Split-Sum-PBR-IBL ({@code #1636}): GGX-importance-gesampelte Specular-Mipmaps und eine {@code RG16F}-DFG-Tabelle.
 *
 * <p>Die Specular-Beleuchtung wird nach Karis in zwei Faktoren zerlegt: die vorgefilterte Umgebung
 * ({@link PrefilteredCube}, Mip {@code m} entspricht Rauheit {@code m/(Mips-1)}) und die Integrationstabelle
 * ({@link #buildDfgLut}) mit Skalierung {@code A} und Bias {@code B} des Fresnel-Terms je {@code (N·V, Rauheit)}.
 * Beides entsteht beim Start in reinem Java (Hammersley + GGX-Importance-Sampling).</p>
 *
 * <p>Reines Single-Scattering-GGX verliert bei hoher Rauheit Energie (Mikrofacetten-Mehrfachstreuung fehlt). Für
 * energieerhaltendes IBL ergänzt {@link #specular} deshalb die Mehrfachstreuung nach Fdez-Agüera: aus dem
 * Richtungs-Albedo {@code Ess = A + B} und dem mittleren Fresnel {@code Favg} folgt der Zusatzterm
 * {@code Fms·Ems}; im White-Furnace-Test ({@code F0 = 1}) ergibt die Summe exakt {@code 1}.</p>
 */
public final class SplitSumIbl {

    /** Standardkantenlänge der DFG-Tabelle. */
    public static final int DEFAULT_LUT_SIZE = 64;

    /** Anzahl der Würfelseiten. */
    public static final int FACES = 6;

    /**
     * GLSL-330-Auszug: Split-Sum-Auswertung mit Mehrfachstreuungs-Kompensation. Erwartet die vorgefilterte
     * Cubemap ({@code uEnv}, Mips = Rauheit) und die {@code RG16F}-Tabelle ({@code uDfg}, x = N·V, y = Rauheit).
     */
    public static final String FRAGMENT_SHADER_GLSL = """
            #version 330 core
            uniform samplerCube uEnv;
            uniform sampler2D uDfg;
            uniform float uMipCount;
            vec3 splitSumSpecular(vec3 R, float NoV, float rough, vec3 f0) {
                vec3 prefiltered = textureLod(uEnv, R, rough * (uMipCount - 1.0)).rgb;
                vec2 ab = texture(uDfg, vec2(NoV, rough)).rg;
                float ess = ab.x + ab.y;
                vec3 fssEss = f0 * ab.x + ab.y;
                float ems = 1.0 - ess;
                vec3 favg = f0 + (1.0 - f0) / 21.0;
                vec3 fms = fssEss * favg / (1.0 - ems * favg);
                return prefiltered * (fssEss + fms * ems);
            }
            """;

    private SplitSumIbl() {
    }

    /** Strahlungsfunktion einer Umgebung. */
    @FunctionalInterface
    public interface EnvSampler {

        /**
         * Liefert die einfallende Strahldichte aus einer Richtung.
         *
         * @param x Richtung x (normiert)
         * @param y Richtung y
         * @param z Richtung z
         * @return RGB-Strahldichte
         */
        double[] radiance(double x, double y, double z);
    }

    /**
     * Vorgefilterte Specular-Cubemap.
     *
     * @param baseSize Kantenlänge von Mip 0
     * @param mipCount Anzahl der Mips
     * @param data     RGB-Floats je {@code [mip][face]} ({@code size·size·3}, Zeilen von {@code t}=0 aufwärts)
     */
    public record PrefilteredCube(int baseSize, int mipCount, float[][][] data) {

        /**
         * Liefert die Kantenlänge eines Mips.
         *
         * @param mip Mip-Stufe
         * @return Kantenlänge (mindestens 1)
         */
        public int sizeOf(int mip) {
            return Math.max(1, baseSize >> mip);
        }

        /**
         * Tastet die Cubemap mit Nächster-Nachbar-Filter ab (CPU-Gegenstück zu {@code textureLod}).
         *
         * @param x   Richtung x
         * @param y   Richtung y
         * @param z   Richtung z
         * @param mip Mip-Stufe
         * @return RGB
         */
        public double[] sample(double x, double y, double z, int mip) {
            int size = sizeOf(mip);
            int[] texel = cubeTexel(x, y, z, size);
            int face = texel[0];
            int px = texel[1];
            int py = texel[2];
            float[] texels = data[mip][face];
            int i = (py * size + px) * 3;
            return new double[]{texels[i], texels[i + 1], texels[i + 2]};
        }
    }

    /**
     * Berechnet die Richtung eines Würfeltexels (OpenGL-Seitenreihenfolge +X, -X, +Y, -Y, +Z, -Z).
     *
     * @param face Seite {@code 0..5}
     * @param sc   Seitenkoordinate {@code -1..1} (s-Achse)
     * @param tc   Seitenkoordinate {@code -1..1} (t-Achse)
     * @return normierte Richtung als {@code {x, y, z}}
     */
    public static double[] cubeDirection(int face, double sc, double tc) {
        double x;
        double y;
        double z;
        switch (face) {
            case 0 -> {
                x = 1;
                y = -tc;
                z = -sc;
            }
            case 1 -> {
                x = -1;
                y = -tc;
                z = sc;
            }
            case 2 -> {
                x = sc;
                y = 1;
                z = tc;
            }
            case 3 -> {
                x = sc;
                y = -1;
                z = -tc;
            }
            case 4 -> {
                x = sc;
                y = -tc;
                z = 1;
            }
            case 5 -> {
                x = -sc;
                y = -tc;
                z = -1;
            }
            default -> throw new IllegalArgumentException("Ungültige Würfelseite: " + face);
        }
        double len = Math.sqrt(x * x + y * y + z * z);
        return new double[]{x / len, y / len, z / len};
    }

    /**
     * Bestimmt das Würfeltexel einer Richtung (Gegenstück zu {@link #cubeDirection}).
     *
     * @param x    Richtung x
     * @param y    Richtung y
     * @param z    Richtung z
     * @param size Kantenlänge der Seite
     * @return {@code {Seite, Texel-x, Texel-y}}
     */
    public static int[] cubeTexel(double x, double y, double z, int size) {
        double ax = Math.abs(x);
        double ay = Math.abs(y);
        double az = Math.abs(z);
        int face;
        double sc;
        double tc;
        double ma;
        if (ax >= ay && ax >= az) {
            face = x > 0 ? 0 : 1;
            sc = x > 0 ? -z : z;
            tc = -y;
            ma = ax;
        } else if (ay >= az) {
            face = y > 0 ? 2 : 3;
            sc = x;
            tc = y > 0 ? z : -z;
            ma = ay;
        } else {
            face = z > 0 ? 4 : 5;
            sc = z > 0 ? x : -x;
            tc = -y;
            ma = az;
        }
        int px = Math.min(size - 1, (int) ((sc / ma + 1.0) * 0.5 * size));
        int py = Math.min(size - 1, (int) ((tc / ma + 1.0) * 0.5 * size));
        return new int[]{face, px, py};
    }

    /**
     * Liefert den {@code i}-ten Punkt der Hammersley-Folge.
     *
     * @param i Index
     * @param n Gesamtanzahl
     * @return {@code {u, v}} in {@code [0, 1)}
     */
    public static double[] hammersley(int i, int n) {
        return new double[]{(i + 0.5) / n, Integer.reverse(i) * 2.3283064365386963e-10 + 0.5};
    }

    /**
     * GGX-Importance-Sampling der Halbvektoren im Tangentialraum (Normale = {@code +z}).
     *
     * @param u     erste Zufallszahl
     * @param v     zweite Zufallszahl
     * @param alpha GGX-Rauheit {@code α = Rauheit²}
     * @return Halbvektor {@code {x, y, z}}
     */
    public static double[] importanceSampleGgx(double u, double v, double alpha) {
        double phi = 2.0 * Math.PI * u;
        double cosTheta = Math.sqrt((1.0 - v) / (1.0 + (alpha * alpha - 1.0) * v));
        double sinTheta = Math.sqrt(Math.max(0.0, 1.0 - cosTheta * cosTheta));
        return new double[]{sinTheta * Math.cos(phi), sinTheta * Math.sin(phi), cosTheta};
    }

    /**
     * Integriert das Specular-BRDF für {@code F0 = 1} in Skalierung und Bias (Karis).
     *
     * @param nDotV     Kosinus zwischen Normale und Blickrichtung ({@code > 0})
     * @param roughness wahrgenommene Rauheit {@code 0..1}
     * @param samples   Anzahl der Importance-Samples
     * @return {@code {A, B}} mit {@code Ess = A + B}
     */
    public static double[] integrateBrdf(double nDotV, double roughness, int samples) {
        double nv = Math.max(nDotV, 1e-4);
        double vx = Math.sqrt(1.0 - nv * nv);
        double alpha = roughness * roughness;
        double k = alpha / 2.0;
        double a = 0.0;
        double b = 0.0;
        for (int i = 0; i < samples; i++) {
            double[] uv = hammersley(i, samples);
            double[] h = importanceSampleGgx(uv[0], uv[1], alpha);
            double vDotH = vx * h[0] + nv * h[2];
            double lz = 2.0 * vDotH * h[2] - nv;
            if (lz > 0.0 && h[2] > 0.0 && vDotH > 0.0) {
                double gv = nv / (nv * (1.0 - k) + k);
                double gl = lz / (lz * (1.0 - k) + k);
                double gVis = gv * gl * vDotH / (h[2] * nv);
                double fc = Math.pow(1.0 - vDotH, 5.0);
                a += (1.0 - fc) * gVis;
                b += fc * gVis;
            }
        }
        return new double[]{a / samples, b / samples};
    }

    /**
     * Erzeugt die DFG-Integrationstabelle (x = {@code N·V}, y = Rauheit; Texelzentren).
     *
     * @param size    Kantenlänge
     * @param samples Importance-Samples je Texel
     * @return {@code size·size·2} Floats ({@code A}, {@code B}) je Texel, auf Halbpräzision gerundet
     */
    public static float[] buildDfgLut(int size, int samples) {
        float[] lut = new float[size * size * 2];
        for (int y = 0; y < size; y++) {
            double roughness = (y + 0.5) / size;
            for (int x = 0; x < size; x++) {
                double[] ab = integrateBrdf((x + 0.5) / size, roughness, samples);
                int i = (y * size + x) * 2;
                lut[i] = Float.float16ToFloat(Float.floatToFloat16((float) ab[0]));
                lut[i + 1] = Float.float16ToFloat(Float.floatToFloat16((float) ab[1]));
            }
        }
        return lut;
    }

    /**
     * Wandelt die Tabelle in rohe {@code RG16F}-Halbfloat-Bits.
     *
     * @param lut Tabelle aus {@link #buildDfgLut}
     * @return Halbfloat-Bits (IEEE 754 binary16)
     */
    public static short[] toHalfFloat(float[] lut) {
        short[] half = new short[lut.length];
        for (int i = 0; i < lut.length; i++) {
            half[i] = Float.floatToFloat16(lut[i]);
        }
        return half;
    }

    /**
     * Schlägt die Tabelle bilinear nach (CPU-Gegenstück zu {@code GL_LINEAR}, Klemmung am Rand).
     *
     * @param lut       Tabelle aus {@link #buildDfgLut}
     * @param size      Kantenlänge
     * @param nDotV     {@code N·V}
     * @param roughness Rauheit
     * @return {@code {A, B}}
     */
    public static double[] lookup(float[] lut, int size, double nDotV, double roughness) {
        double fx = Math.min(Math.max(nDotV * size - 0.5, 0.0), size - 1.0);
        double fy = Math.min(Math.max(roughness * size - 0.5, 0.0), size - 1.0);
        int x0 = (int) fx;
        int y0 = (int) fy;
        int x1 = Math.min(x0 + 1, size - 1);
        int y1 = Math.min(y0 + 1, size - 1);
        double tx = fx - x0;
        double ty = fy - y0;
        double[] out = new double[2];
        for (int c = 0; c < 2; c++) {
            double top = lut[(y0 * size + x0) * 2 + c] * (1 - tx) + lut[(y0 * size + x1) * 2 + c] * tx;
            double bottom = lut[(y1 * size + x0) * 2 + c] * (1 - tx) + lut[(y1 * size + x1) * 2 + c] * tx;
            out[c] = top * (1 - ty) + bottom * ty;
        }
        return out;
    }

    /**
     * Specular-Reflektanz-Faktor mit optionaler Mehrfachstreuungs-Kompensation (gleiche Formel wie der Shader).
     *
     * @param a              DFG-Skalierung
     * @param b              DFG-Bias
     * @param f0             Reflektanz bei senkrechtem Einfall
     * @param multiScatter   {@code true} für Energiekompensation, {@code false} für reines Single-Scattering
     * @return Faktor, mit dem die vorgefilterte Umgebung multipliziert wird
     */
    public static double specular(double a, double b, double f0, boolean multiScatter) {
        double fssEss = f0 * a + b;
        if (!multiScatter) {
            return fssEss;
        }
        double ess = a + b;
        double ems = 1.0 - ess;
        double favg = f0 + (1.0 - f0) / 21.0;
        double fms = fssEss * favg / (1.0 - ems * favg);
        return fssEss + fms * ems;
    }

    /**
     * Filtert eine Umgebung GGX-importance-gesampelt in eine Mip-Kette (Mip {@code m} ↔ Rauheit
     * {@code m/(mipCount-1)}; Mip 0 ist die ungefilterte Umgebung).
     *
     * @param env      Umgebung
     * @param baseSize Kantenlänge von Mip 0 (Zweierpotenz)
     * @param mipCount Anzahl der Mips ({@code >= 2})
     * @param samples  Importance-Samples je Texel
     * @return vorgefilterte Cubemap
     */
    public static PrefilteredCube prefilter(EnvSampler env, int baseSize, int mipCount, int samples) {
        if (baseSize < 1 || mipCount < 2 || samples < 1) {
            throw new IllegalArgumentException("Ungültige Prefilter-Parameter");
        }
        float[][][] data = new float[mipCount][FACES][];
        for (int mip = 0; mip < mipCount; mip++) {
            int size = Math.max(1, baseSize >> mip);
            double roughness = mip / (mipCount - 1.0);
            double alpha = roughness * roughness;
            for (int face = 0; face < FACES; face++) {
                float[] texels = new float[size * size * 3];
                for (int y = 0; y < size; y++) {
                    for (int x = 0; x < size; x++) {
                        double[] n = cubeDirection(face, 2.0 * (x + 0.5) / size - 1.0, 2.0 * (y + 0.5) / size - 1.0);
                        double[] rgb = mip == 0 ? env.radiance(n[0], n[1], n[2])
                                : filterTexel(env, n, alpha, samples);
                        int i = (y * size + x) * 3;
                        texels[i] = (float) rgb[0];
                        texels[i + 1] = (float) rgb[1];
                        texels[i + 2] = (float) rgb[2];
                    }
                }
                data[mip][face] = texels;
            }
        }
        return new PrefilteredCube(baseSize, mipCount, data);
    }

    private static double[] filterTexel(EnvSampler env, double[] n, double alpha, int samples) {
        double[] up = Math.abs(n[2]) < 0.999 ? new double[]{0, 0, 1} : new double[]{1, 0, 0};
        double tx = up[1] * n[2] - up[2] * n[1];
        double ty = up[2] * n[0] - up[0] * n[2];
        double tz = up[0] * n[1] - up[1] * n[0];
        double tl = Math.sqrt(tx * tx + ty * ty + tz * tz);
        tx /= tl;
        ty /= tl;
        tz /= tl;
        double bx = n[1] * tz - n[2] * ty;
        double by = n[2] * tx - n[0] * tz;
        double bz = n[0] * ty - n[1] * tx;
        double[] sum = new double[3];
        double weight = 0.0;
        for (int i = 0; i < samples; i++) {
            double[] uv = hammersley(i, samples);
            double[] h = importanceSampleGgx(uv[0], uv[1], alpha);
            double hx = tx * h[0] + bx * h[1] + n[0] * h[2];
            double hy = ty * h[0] + by * h[1] + n[1] * h[2];
            double hz = tz * h[0] + bz * h[1] + n[2] * h[2];
            double nDotH = n[0] * hx + n[1] * hy + n[2] * hz;
            double lx = 2.0 * nDotH * hx - n[0];
            double ly = 2.0 * nDotH * hy - n[1];
            double lz = 2.0 * nDotH * hz - n[2];
            double nDotL = n[0] * lx + n[1] * ly + n[2] * lz;
            if (nDotL > 0.0) {
                double[] rgb = env.radiance(lx, ly, lz);
                sum[0] += rgb[0] * nDotL;
                sum[1] += rgb[1] * nDotL;
                sum[2] += rgb[2] * nDotL;
                weight += nDotL;
            }
        }
        return new double[]{sum[0] / weight, sum[1] / weight, sum[2] / weight};
    }

    /** GPU-Upload der Ressourcen (verlangt einen aktuellen GL-Kontext). */
    public static final class GlUpload {

        private GlUpload() {
        }

        /**
         * Lädt die DFG-Tabelle als {@code GL_RG16F}-Textur ({@code GL_LINEAR}, Klemmung).
         *
         * @param lut  Tabelle aus {@link #buildDfgLut}
         * @param size Kantenlänge
         * @return Textur-ID
         */
        public static int uploadDfgLut(float[] lut, int size) {
            short[] half = toHalfFloat(lut);
            ShortBuffer buffer = MemoryUtil.memAllocShort(half.length);
            buffer.put(half).flip();
            int tex = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
            GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 1);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_RG16F, size, size, 0, GL30.GL_RG,
                    GL30.GL_HALF_FLOAT, buffer);
            MemoryUtil.memFree(buffer);
            return tex;
        }

        /**
         * Lädt die vorgefilterte Cubemap mit allen Mips als {@code GL_RGB16F}-Textur.
         *
         * @param cube vorgefilterte Cubemap
         * @return Textur-ID ({@code GL_TEXTURE_CUBE_MAP}, trilinear)
         */
        public static int uploadCube(PrefilteredCube cube) {
            int tex = GL11.glGenTextures();
            GL11.glBindTexture(GL13.GL_TEXTURE_CUBE_MAP, tex);
            GL11.glTexParameteri(GL13.GL_TEXTURE_CUBE_MAP, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR_MIPMAP_LINEAR);
            GL11.glTexParameteri(GL13.GL_TEXTURE_CUBE_MAP, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL13.GL_TEXTURE_CUBE_MAP, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL13.GL_TEXTURE_CUBE_MAP, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL13.GL_TEXTURE_CUBE_MAP, GL12.GL_TEXTURE_WRAP_R, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL13.GL_TEXTURE_CUBE_MAP, GL12.GL_TEXTURE_BASE_LEVEL, 0);
            GL11.glTexParameteri(GL13.GL_TEXTURE_CUBE_MAP, GL12.GL_TEXTURE_MAX_LEVEL, cube.mipCount() - 1);
            for (int mip = 0; mip < cube.mipCount(); mip++) {
                int size = cube.sizeOf(mip);
                for (int face = 0; face < FACES; face++) {
                    float[] texels = cube.data()[mip][face];
                    FloatBuffer buffer = MemoryUtil.memAllocFloat(texels.length);
                    buffer.put(texels).flip();
                    GL11.glTexImage2D(GL13.GL_TEXTURE_CUBE_MAP_POSITIVE_X + face, mip, GL30.GL_RGB16F, size, size, 0,
                            GL11.GL_RGB, GL11.GL_FLOAT, buffer);
                    MemoryUtil.memFree(buffer);
                }
            }
            return tex;
        }
    }
}
