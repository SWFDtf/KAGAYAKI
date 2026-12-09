package de.swfdtf.graphics;

import de.swfdtf.graphics.PbrLighting.Surface;

/**
 * G-Buffer-Layout des Deferred-Hybrid-Pfads ({@code #1631}): Albedo, Oktaeder-Normale, Roughness/Metallic/AO und
 * Emissive in drei Renderzielen.
 *
 * <table>
 *   <caption>Renderziele</caption>
 *   <tr><th>Ziel</th><th>Format</th><th>Inhalt</th></tr>
 *   <tr><td>{@code RT0}</td><td>{@code RGB10_A2}</td><td>{@code albedo.rgb} (10 Bit), Alpha = Shading-Modell</td></tr>
 *   <tr><td>{@code RT1}</td><td>{@code RGBA16F}</td><td>Oktaeder-Normale {@code xy}, Roughness, Metallic</td></tr>
 *   <tr><td>{@code RT2}</td><td>{@code RGBA16F}</td><td>{@code emissive.rgb} (HDR), AO</td></tr>
 * </table>
 *
 * <p>Die Position wird nicht gespeichert, sondern aus der Tiefe rekonstruiert. {@link #pack}/{@link #unpack} bilden
 * die Quantisierung der Ziele nach (10-Bit-UNORM bzw. Halbfloat) und sind die CPU-Referenz des Shader-Layouts
 * ({@link #GLSL}).</p>
 */
public final class GBufferPacking {

    /** Formate der drei Renderziele. */
    public static final GpuTextureFormat[] TARGET_FORMATS = {
        GpuTextureFormat.RGB10_A2, GpuTextureFormat.RGBA16F, GpuTextureFormat.RGBA16F};
    /** Shading-Modell im 2-Bit-Alpha von {@code RT0}: Standard-PBR. */
    public static final int SHADING_MODEL_LIT = 3;
    /** Anzahl der Floats von {@link #pack}: 3 Ziele × 4 Kanäle. */
    public static final int PACKED_FLOATS = 12;

    /** GLSL-Baustein: {@code vec2 octEncode(vec3)} und {@code vec3 octDecode(vec2)} (Oktaeder-Abbildung). */
    public static final String GLSL = """
            vec2 octSignNotZero(vec2 v) {
                return vec2(v.x >= 0.0 ? 1.0 : -1.0, v.y >= 0.0 ? 1.0 : -1.0);
            }
            vec2 octEncode(vec3 n) {
                vec2 p = n.xy / (abs(n.x) + abs(n.y) + abs(n.z));
                return n.z <= 0.0 ? (1.0 - abs(p.yx)) * octSignNotZero(p) : p;
            }
            vec3 octDecode(vec2 e) {
                vec3 n = vec3(e.xy, 1.0 - abs(e.x) - abs(e.y));
                if (n.z < 0.0) {
                    n.xy = (1.0 - abs(n.yx)) * octSignNotZero(n.xy);
                }
                return normalize(n);
            }
            """;

    private GBufferPacking() {
    }

    /**
     * Liefert die Bytes je Pixel der drei Ziele (ohne Tiefe).
     *
     * @return Bytes je Pixel
     */
    public static int bytesPerPixel() {
        int sum = 0;
        for (GpuTextureFormat f : TARGET_FORMATS) {
            sum += f.bytesPerPixel();
        }
        return sum;
    }

    /**
     * Kodiert eine Einheitsnormale als Oktaeder-Koordinate in {@code [-1, 1]²}.
     *
     * @param n Einheitsnormale {@code (x, y, z)}
     * @return Oktaeder-Koordinate {@code (u, v)}
     */
    public static float[] encodeOctahedral(float[] n) {
        float sum = Math.abs(n[0]) + Math.abs(n[1]) + Math.abs(n[2]);
        float px = n[0] / sum;
        float py = n[1] / sum;
        if (n[2] <= 0.0f) {
            float ox = (1.0f - Math.abs(py)) * signNotZero(px);
            float oy = (1.0f - Math.abs(px)) * signNotZero(py);
            px = ox;
            py = oy;
        }
        return new float[]{px, py};
    }

    /**
     * Dekodiert eine Oktaeder-Koordinate zur Einheitsnormale.
     *
     * @param e Oktaeder-Koordinate {@code (u, v)}
     * @return Einheitsnormale {@code (x, y, z)}
     */
    public static float[] decodeOctahedral(float[] e) {
        float x = e[0];
        float y = e[1];
        float z = 1.0f - Math.abs(x) - Math.abs(y);
        if (z < 0.0f) {
            float ox = (1.0f - Math.abs(y)) * signNotZero(x);
            float oy = (1.0f - Math.abs(x)) * signNotZero(y);
            x = ox;
            y = oy;
        }
        float len = (float) Math.sqrt(x * x + y * y + z * z);
        return new float[]{x / len, y / len, z / len};
    }

    private static float signNotZero(float v) {
        return v >= 0.0f ? 1.0f : -1.0f;
    }

    /**
     * Packt eine Oberfläche in die drei Ziele und liefert die <em>quantisierten</em> Kanalwerte
     * ({@code RT0}: 10-Bit/2-Bit-UNORM, {@code RT1}/{@code RT2}: Halbfloat) in der Reihenfolge
     * {@code RT0.rgba, RT1.rgba, RT2.rgba}.
     *
     * @param surface Oberfläche
     * @return {@value #PACKED_FLOATS} Werte
     */
    public static float[] pack(Surface surface) {
        float[] out = new float[PACKED_FLOATS];
        for (int c = 0; c < 3; c++) {
            out[c] = unorm(surface.albedo()[c], 1023);
        }
        out[3] = SHADING_MODEL_LIT / 3.0f;
        float[] oct = encodeOctahedral(surface.normal());
        out[4] = half(oct[0]);
        out[5] = half(oct[1]);
        out[6] = half(surface.roughness());
        out[7] = half(surface.metallic());
        for (int c = 0; c < 3; c++) {
            out[8 + c] = half(surface.emissive()[c]);
        }
        out[11] = half(surface.ao());
        return out;
    }

    /**
     * Entpackt die Kanalwerte der drei Ziele zur Oberfläche.
     *
     * @param packed {@value #PACKED_FLOATS} Werte wie von {@link #pack}
     * @return Oberfläche
     */
    public static Surface unpack(float[] packed) {
        return new Surface(new float[]{packed[0], packed[1], packed[2]},
                decodeOctahedral(new float[]{packed[4], packed[5]}), packed[6], packed[7],
                packed[11], new float[]{packed[8], packed[9], packed[10]});
    }

    private static float unorm(float v, int levels) {
        float clamped = Math.min(1.0f, Math.max(0.0f, v));
        return Math.round(clamped * levels) / (float) levels;
    }

    private static float half(float v) {
        return Float.float16ToFloat(Float.floatToFloat16(v));
    }
}
