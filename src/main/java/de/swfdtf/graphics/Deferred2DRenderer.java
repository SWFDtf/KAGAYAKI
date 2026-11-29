package de.swfdtf.graphics;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * 2D-Deferred-Renderer mit Multi-Render-Target-G-Buffer ({@code #1423}).
 *
 * <p>Ein einziger Geometrie-Pass schreibt pro Fragment alle vier Color-Attachments (MRT):</p>
 * <ul>
 *   <li>Attachment 0, {@code RGBA8}: Albedo RGB, Alpha/Abdeckung</li>
 *   <li>Attachment 1, {@code RGBA16}: Normale {@code n·0,5+0,5} (16 Bit UNORM), Höhe</li>
 *   <li>Attachment 2, {@code RGBA8}: Roughness, Metallic, Specular, reserviert</li>
 *   <li>Attachment 3, {@code RGBA16F}: Emission RGB (HDR), Tiefe/Ebene</li>
 * </ul>
 *
 * <p>Die GPU-Variante besteht aus {@link #GEOMETRY_VERTEX_SHADER_GLSL}, {@link #GEOMETRY_FRAGMENT_SHADER_GLSL}
 * (vier {@code layout(location = n) out}) und {@link #LIGHTING_FRAGMENT_SHADER_GLSL}. Diese Klasse ist die
 * headless CPU-Referenz, die dieselben Kanäle in denselben Quantisierungen ablegt (UNORM8, UNORM16,
 * IEEE-Halbfloat) und den Lichtpass identisch zum Shader auswertet.</p>
 */
public final class Deferred2DRenderer {

    /** Anzahl der Color-Attachments des G-Buffers. */
    public static final int ATTACHMENT_COUNT = 4;

    /** Formate der Attachments 0..3. */
    public static final List<GpuTextureFormat> ATTACHMENT_FORMATS = List.of(
            GpuTextureFormat.RGBA8, GpuTextureFormat.RGBA16, GpuTextureFormat.RGBA8, GpuTextureFormat.RGBA16F);

    /** Index Albedo Rot im Oberflächen-Sample. */
    public static final int S_ALBEDO_R = 0;
    /** Index Albedo Grün. */
    public static final int S_ALBEDO_G = 1;
    /** Index Albedo Blau. */
    public static final int S_ALBEDO_B = 2;
    /** Index Alpha (unter {@code 0,5/255} wird das Fragment verworfen). */
    public static final int S_ALPHA = 3;
    /** Index Normale X (Tangentenraum, {@code -1..1}). */
    public static final int S_NORMAL_X = 4;
    /** Index Normale Y. */
    public static final int S_NORMAL_Y = 5;
    /** Index Normale Z. */
    public static final int S_NORMAL_Z = 6;
    /** Index Höhe {@code 0..1}. */
    public static final int S_HEIGHT = 7;
    /** Index Roughness {@code 0..1}. */
    public static final int S_ROUGHNESS = 8;
    /** Index Metallic {@code 0..1}. */
    public static final int S_METALLIC = 9;
    /** Index Specular {@code 0..1}. */
    public static final int S_SPECULAR = 10;
    /** Index Emission Rot (HDR). */
    public static final int S_EMISSION_R = 11;
    /** Index Emission Grün (HDR). */
    public static final int S_EMISSION_G = 12;
    /** Index Emission Blau (HDR). */
    public static final int S_EMISSION_B = 13;
    /** Länge eines Oberflächen-Samples. */
    public static final int SAMPLE_FLOATS = 14;

    /** Skalierung der G-Buffer-Höhe in Pixel für die Lichtberechnung. */
    public static final float HEIGHT_SCALE_PX = 32.0f;

    /** Vertex-Shader des Geometrie-Passes (ein Quad pro Sprite). */
    public static final String GEOMETRY_VERTEX_SHADER_GLSL = """
            #version 330 core
            layout(location = 0) in vec2 aCorner;
            uniform mat4 uProjection;
            uniform vec4 uRect;
            uniform float uDepth;
            out vec2 vUv;
            out float vDepth;

            void main() {
                vUv = aCorner;
                vDepth = uDepth;
                gl_Position = uProjection * vec4(uRect.xy + aCorner * uRect.zw, 0.0, 1.0);
            }
            """;

    /** Fragment-Shader des Geometrie-Passes: schreibt alle vier MRT-Attachments. */
    public static final String GEOMETRY_FRAGMENT_SHADER_GLSL = """
            #version 330 core
            in vec2 vUv;
            in float vDepth;
            uniform sampler2D uAlbedoMap;
            uniform sampler2D uNormalHeightMap;
            uniform sampler2D uMaterialMap;
            uniform sampler2D uEmissionMap;
            layout(location = 0) out vec4 outAlbedo;
            layout(location = 1) out vec4 outNormalHeight;
            layout(location = 2) out vec4 outMaterial;
            layout(location = 3) out vec4 outEmissionDepth;

            void main() {
                vec4 albedo = texture(uAlbedoMap, vUv);
                if (albedo.a < 0.5 / 255.0) {
                    discard;
                }
                vec4 nh = texture(uNormalHeightMap, vUv);
                vec3 n = normalize(nh.xyz * 2.0 - 1.0);
                outAlbedo = albedo;
                outNormalHeight = vec4(n * 0.5 + 0.5, nh.a);
                outMaterial = vec4(texture(uMaterialMap, vUv).rgb, 0.0);
                outEmissionDepth = vec4(texture(uEmissionMap, vUv).rgb, vDepth);
            }
            """;

    /** Fragment-Shader des Lichtpasses (Vollbild-Quad über dem G-Buffer, bis zu 16 Punktlichter). */
    public static final String LIGHTING_FRAGMENT_SHADER_GLSL = """
            #version 330 core
            in vec2 vTexCoord;
            uniform sampler2D uGAlbedo;
            uniform sampler2D uGNormalHeight;
            uniform sampler2D uGMaterial;
            uniform sampler2D uGEmissionDepth;
            uniform vec2 uViewportPx;
            uniform vec3 uAmbient;
            uniform float uHeightScale;
            uniform int uLightCount;
            uniform vec4 uLightPosRadius[16];
            uniform vec4 uLightColorIntensity[16];
            out vec4 fragColor;

            void main() {
                vec4 albedo = texture(uGAlbedo, vTexCoord);
                if (albedo.a <= 0.0) {
                    fragColor = vec4(0.0);
                    return;
                }
                vec4 nh = texture(uGNormalHeight, vTexCoord);
                vec3 n = normalize(nh.xyz * 2.0 - 1.0);
                vec3 mat = texture(uGMaterial, vTexCoord).rgb;
                vec3 emission = texture(uGEmissionDepth, vTexCoord).rgb;
                vec3 p = vec3(vTexCoord * uViewportPx, nh.a * uHeightScale);
                float rough = max(mat.r, 0.02);
                float shininess = clamp(2.0 / (rough * rough * rough * rough) - 2.0, 1.0, 4096.0);
                vec3 diffuseColor = albedo.rgb * (1.0 - mat.g);
                vec3 specColor = mix(vec3(0.08 * mat.b), albedo.rgb, mat.g);
                vec3 color = emission + uAmbient * albedo.rgb;
                for (int i = 0; i < min(uLightCount, 16); i++) {
                    vec3 toLight = vec3(uLightPosRadius[i].xy, uLightPosRadius[i].z) - p;
                    float dist = length(toLight);
                    float att = max(1.0 - dist / uLightPosRadius[i].w, 0.0);
                    att *= att;
                    vec3 l = toLight / max(dist, 1e-4);
                    float ndl = max(dot(n, l), 0.0);
                    vec3 h = normalize(l + vec3(0.0, 0.0, 1.0));
                    float spec = pow(max(dot(n, h), 0.0), shininess);
                    vec3 radiance = uLightColorIntensity[i].rgb * uLightColorIntensity[i].w * att;
                    color += (diffuseColor * ndl + specColor * spec * ndl) * radiance;
                }
                fragColor = vec4(color, albedo.a);
            }
            """;

    /** Liefert ein Oberflächen-Sample für Sprite-UVs. */
    @FunctionalInterface
    public interface SurfaceSampler {

        /**
         * Schreibt das Sample an {@code (u, v)} in {@code out} (Layout siehe {@code S_*}-Konstanten).
         *
         * @param u   horizontale Texturkoordinate {@code 0..1}
         * @param v   vertikale Texturkoordinate {@code 0..1}
         * @param out Zielpuffer der Länge {@link #SAMPLE_FLOATS}
         */
        void sample(float u, float v, float[] out);
    }

    /**
     * Achsenparalleles Material-Sprite.
     *
     * @param x       linke Kante in Pixeln
     * @param y       obere Kante in Pixeln
     * @param width   Breite in Pixeln
     * @param height  Höhe in Pixeln
     * @param depth   Ebene/Tiefe (größer = weiter vorn)
     * @param surface Oberflächen-Sampler
     */
    public record MaterialSprite(float x, float y, float width, float height, float depth, SurfaceSampler surface) {

        /**
         * Validiert das Sprite.
         *
         * @param x       linke Kante in Pixeln
         * @param y       obere Kante in Pixeln
         * @param width   Breite in Pixeln
         * @param height  Höhe in Pixeln
         * @param depth   Ebene/Tiefe
         * @param surface Oberflächen-Sampler
         */
        public MaterialSprite {
            Objects.requireNonNull(surface, "surface");
        }
    }

    /**
     * Punktlicht für den Lichtpass.
     *
     * @param x         Position X in Pixeln
     * @param y         Position Y in Pixeln
     * @param z         Höhe über der Ebene in Pixeln
     * @param radius    Reichweite in Pixeln
     * @param r         Farbe Rot
     * @param g         Farbe Grün
     * @param b         Farbe Blau
     * @param intensity Intensität
     */
    public record Light2D(float x, float y, float z, float radius, float r, float g, float b, float intensity) {
    }

    /**
     * Statistik eines Geometrie-Passes.
     *
     * @param passes           Anzahl der Geometrie-Pässe (immer {@code 1})
     * @param sprites          gezeichnete Sprites
     * @param fragments        geschriebene Fragmente (Tiefentest bestanden)
     * @param attachmentWrites Schreibzugriffe je Attachment
     */
    public record GeometryPassStats(int passes, int sprites, long fragments, long[] attachmentWrites) {

        /**
         * Kopiert das Array defensiv.
         *
         * @param passes           Anzahl der Geometrie-Pässe
         * @param sprites          gezeichnete Sprites
         * @param fragments        geschriebene Fragmente
         * @param attachmentWrites Schreibzugriffe je Attachment
         */
        public GeometryPassStats {
            attachmentWrites = attachmentWrites.clone();
        }

        /**
         * Liefert eine Kopie der Schreibzugriffe je Attachment.
         *
         * @return Array der Länge {@link #ATTACHMENT_COUNT}
         */
        @Override
        public long[] attachmentWrites() {
            return attachmentWrites.clone();
        }
    }

    /** CPU-Abbild der vier G-Buffer-Attachments in GPU-identischer Quantisierung. */
    public static final class GBuffer {
        private final int width;
        private final int height;
        private final byte[] albedo;
        private final char[] normalHeight;
        private final byte[] material;
        private final short[] emissionDepth;

        private GBuffer(int width, int height) {
            this.width = width;
            this.height = height;
            int n = width * height * 4;
            this.albedo = new byte[n];
            this.normalHeight = new char[n];
            this.material = new byte[n];
            this.emissionDepth = new short[n];
        }

        /**
         * Liefert die Breite.
         *
         * @return Pixel
         */
        public int width() {
            return width;
        }

        /**
         * Liefert die Höhe.
         *
         * @return Pixel
         */
        public int height() {
            return height;
        }

        /**
         * Liest einen Kanal eines Attachments als Gleitkommawert (dekodiert).
         *
         * @param attachment Attachment {@code 0..3}
         * @param x          Pixel X
         * @param y          Pixel Y
         * @param channel    Kanal {@code 0..3}
         * @return dekodierter Wert
         * @throws IllegalArgumentException bei ungültigem Attachment
         */
        public float value(int attachment, int x, int y, int channel) {
            int i = (y * width + x) * 4 + channel;
            return switch (attachment) {
                case 0 -> (albedo[i] & 0xFF) / 255.0f;
                case 1 -> decodeUnorm16(normalHeight[i]);
                case 2 -> (material[i] & 0xFF) / 255.0f;
                case 3 -> Float.float16ToFloat(emissionDepth[i]);
                default -> throw new IllegalArgumentException("Attachment " + attachment);
            };
        }

        /**
         * Liefert den rohen 16-Bit-Wert eines Normalen-/Höhenkanals (Attachment 1).
         *
         * @param x       Pixel X
         * @param y       Pixel Y
         * @param channel Kanal {@code 0..3}
         * @return UNORM16-Rohwert {@code 0..65535}
         */
        public int rawNormal16(int x, int y, int channel) {
            return normalHeight[(y * width + x) * 4 + channel];
        }

        /**
         * Liefert die dekodierte, normierte Normale eines Pixels.
         *
         * @param x   Pixel X
         * @param y   Pixel Y
         * @param out Zielpuffer der Länge 3
         * @return {@code out}
         */
        public float[] normal(int x, int y, float[] out) {
            float nx = value(1, x, y, 0) * 2.0f - 1.0f;
            float ny = value(1, x, y, 1) * 2.0f - 1.0f;
            float nz = value(1, x, y, 2) * 2.0f - 1.0f;
            float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            float inv = len > 0.0f ? 1.0f / len : 0.0f;
            out[0] = nx * inv;
            out[1] = ny * inv;
            out[2] = nz * inv;
            return out;
        }

        private void clear() {
            Arrays.fill(albedo, (byte) 0);
            Arrays.fill(normalHeight, (char) 0);
            Arrays.fill(material, (byte) 0);
            Arrays.fill(emissionDepth, (short) 0);
        }
    }

    private final GBuffer gBuffer;
    private final float[] depthTest;
    private final float[] sample = new float[SAMPLE_FLOATS];

    /**
     * Erzeugt einen Renderer mit G-Buffer fester Größe.
     *
     * @param width  Breite in Pixeln
     * @param height Höhe in Pixeln
     * @throws IllegalArgumentException bei nicht positiven Abmessungen
     */
    public Deferred2DRenderer(int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Ungültige G-Buffer-Größe " + width + "x" + height);
        }
        this.gBuffer = new GBuffer(width, height);
        this.depthTest = new float[width * height];
    }

    /**
     * Liefert den G-Buffer.
     *
     * @return G-Buffer
     */
    public GBuffer gBuffer() {
        return gBuffer;
    }

    /**
     * Kodiert {@code 0..1} als UNORM16 (gerundet, geklemmt).
     *
     * @param v Wert
     * @return {@code 0..65535}
     */
    public static char encodeUnorm16(float v) {
        return (char) Math.round(Math.max(0.0f, Math.min(1.0f, v)) * 65535.0f);
    }

    /**
     * Dekodiert UNORM16.
     *
     * @param raw Rohwert
     * @return {@code 0..1}
     */
    public static float decodeUnorm16(int raw) {
        return (raw & 0xFFFF) / 65535.0f;
    }

    /**
     * Kodiert {@code 0..1} als UNORM8 (gerundet, geklemmt).
     *
     * @param v Wert
     * @return {@code 0..255}
     */
    public static int encodeUnorm8(float v) {
        return Math.round(Math.max(0.0f, Math.min(1.0f, v)) * 255.0f);
    }

    /**
     * Geometrie-Pass: leert den G-Buffer und rastert alle Sprites (Pixelmittelpunkt-Regel, Tiefentest
     * {@code depth >= gespeichert}, Alpha-Discard) — jedes Fragment schreibt alle vier Attachments.
     *
     * @param sprites Sprites in Zeichenreihenfolge
     * @return Statistik
     */
    public GeometryPassStats geometryPass(List<MaterialSprite> sprites) {
        gBuffer.clear();
        Arrays.fill(depthTest, Float.NEGATIVE_INFINITY);
        int w = gBuffer.width;
        int h = gBuffer.height;
        long fragments = 0;
        long[] writes = new long[ATTACHMENT_COUNT];
        for (MaterialSprite s : sprites) {
            int x0 = Math.max(0, (int) Math.ceil(s.x() - 0.5f));
            int x1 = Math.min(w, (int) Math.ceil(s.x() + s.width() - 0.5f));
            int y0 = Math.max(0, (int) Math.ceil(s.y() - 0.5f));
            int y1 = Math.min(h, (int) Math.ceil(s.y() + s.height() - 0.5f));
            for (int y = y0; y < y1; y++) {
                float v = (y + 0.5f - s.y()) / s.height();
                for (int x = x0; x < x1; x++) {
                    int p = y * w + x;
                    if (s.depth() < depthTest[p]) {
                        continue;
                    }
                    float u = (x + 0.5f - s.x()) / s.width();
                    Arrays.fill(sample, 0.0f);
                    s.surface().sample(u, v, sample);
                    if (sample[S_ALPHA] < 0.5f / 255.0f) {
                        continue;
                    }
                    depthTest[p] = s.depth();
                    writeFragment(p * 4, s.depth());
                    fragments++;
                    for (int a = 0; a < ATTACHMENT_COUNT; a++) {
                        writes[a]++;
                    }
                }
            }
        }
        return new GeometryPassStats(1, sprites.size(), fragments, writes);
    }

    private void writeFragment(int i, float depth) {
        GBuffer g = gBuffer;
        g.albedo[i] = (byte) encodeUnorm8(sample[S_ALBEDO_R]);
        g.albedo[i + 1] = (byte) encodeUnorm8(sample[S_ALBEDO_G]);
        g.albedo[i + 2] = (byte) encodeUnorm8(sample[S_ALBEDO_B]);
        g.albedo[i + 3] = (byte) encodeUnorm8(sample[S_ALPHA]);
        float nx = sample[S_NORMAL_X];
        float ny = sample[S_NORMAL_Y];
        float nz = sample[S_NORMAL_Z];
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len <= 0.0f) {
            nx = 0.0f;
            ny = 0.0f;
            nz = 1.0f;
            len = 1.0f;
        }
        g.normalHeight[i] = encodeUnorm16(nx / len * 0.5f + 0.5f);
        g.normalHeight[i + 1] = encodeUnorm16(ny / len * 0.5f + 0.5f);
        g.normalHeight[i + 2] = encodeUnorm16(nz / len * 0.5f + 0.5f);
        g.normalHeight[i + 3] = encodeUnorm16(sample[S_HEIGHT]);
        g.material[i] = (byte) encodeUnorm8(sample[S_ROUGHNESS]);
        g.material[i + 1] = (byte) encodeUnorm8(sample[S_METALLIC]);
        g.material[i + 2] = (byte) encodeUnorm8(sample[S_SPECULAR]);
        g.material[i + 3] = 0;
        g.emissionDepth[i] = Float.floatToFloat16(sample[S_EMISSION_R]);
        g.emissionDepth[i + 1] = Float.floatToFloat16(sample[S_EMISSION_G]);
        g.emissionDepth[i + 2] = Float.floatToFloat16(sample[S_EMISSION_B]);
        g.emissionDepth[i + 3] = Float.floatToFloat16(depth);
    }

    /**
     * Lichtpass über dem G-Buffer, identisch zu {@link #LIGHTING_FRAGMENT_SHADER_GLSL}.
     *
     * @param lights   Punktlichter
     * @param ambientR Umgebungslicht Rot
     * @param ambientG Umgebungslicht Grün
     * @param ambientB Umgebungslicht Blau
     * @return lineares HDR-RGB je Pixel ({@code width * height * 3}), unbedeckte Pixel {@code 0}
     */
    public float[] lightingPass(List<Light2D> lights, float ambientR, float ambientG, float ambientB) {
        int w = gBuffer.width;
        int h = gBuffer.height;
        float[] out = new float[w * h * 3];
        float[] n = new float[3];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                float alpha = gBuffer.value(0, x, y, 3);
                if (alpha <= 0.0f) {
                    continue;
                }
                float ar = gBuffer.value(0, x, y, 0);
                float ag = gBuffer.value(0, x, y, 1);
                float ab = gBuffer.value(0, x, y, 2);
                gBuffer.normal(x, y, n);
                float rough = Math.max(gBuffer.value(2, x, y, 0), 0.02f);
                float metallic = gBuffer.value(2, x, y, 1);
                float specular = gBuffer.value(2, x, y, 2);
                double shininess = Math.max(1.0, Math.min(4096.0, 2.0 / Math.pow(rough, 4.0) - 2.0));
                float px = x + 0.5f;
                float py = y + 0.5f;
                float pz = gBuffer.value(1, x, y, 3) * HEIGHT_SCALE_PX;
                float dr = ar * (1.0f - metallic);
                float dg = ag * (1.0f - metallic);
                float db = ab * (1.0f - metallic);
                float base = 0.08f * specular;
                float sr = base + (ar - base) * metallic;
                float sg = base + (ag - base) * metallic;
                float sb = base + (ab - base) * metallic;
                float cr = gBuffer.value(3, x, y, 0) + ambientR * ar;
                float cg = gBuffer.value(3, x, y, 1) + ambientG * ag;
                float cb = gBuffer.value(3, x, y, 2) + ambientB * ab;
                for (Light2D light : lights) {
                    float lx = light.x() - px;
                    float ly = light.y() - py;
                    float lz = light.z() - pz;
                    float dist = (float) Math.sqrt(lx * lx + ly * ly + lz * lz);
                    float att = Math.max(1.0f - dist / light.radius(), 0.0f);
                    att *= att;
                    float inv = 1.0f / Math.max(dist, 1e-4f);
                    lx *= inv;
                    ly *= inv;
                    lz *= inv;
                    float ndl = Math.max(n[0] * lx + n[1] * ly + n[2] * lz, 0.0f);
                    float hx = lx;
                    float hy = ly;
                    float hz = lz + 1.0f;
                    float hl = (float) Math.sqrt(hx * hx + hy * hy + hz * hz);
                    float ndh = hl > 0.0f ? Math.max((n[0] * hx + n[1] * hy + n[2] * hz) / hl, 0.0f) : 0.0f;
                    float spec = (float) Math.pow(ndh, shininess);
                    float scale = light.intensity() * att;
                    cr += (dr * ndl + sr * spec * ndl) * light.r() * scale;
                    cg += (dg * ndl + sg * spec * ndl) * light.g() * scale;
                    cb += (db * ndl + sb * spec * ndl) * light.b() * scale;
                }
                int o = (y * w + x) * 3;
                out[o] = cr;
                out[o + 1] = cg;
                out[o + 2] = cb;
            }
        }
        return out;
    }
}
