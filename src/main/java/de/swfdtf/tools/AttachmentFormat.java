package de.swfdtf.tools;

/**
 * Pixelformate von Render-Attachments im {@link FrameCapture} ({@code #4645}) samt Dekodierung der rohen
 * Rücklesebytes (little endian) in {@code float}-Werte und in eine 8-Bit-Anzeige.
 *
 * <p>{@link #decode(byte[], int, float[])} liefert immer RGBA: fehlende Farbkanäle sind {@code 0}, Alpha
 * {@code 1}; Tiefenformate liefern {@code (d, d, d, 1)}. sRGB-Formate werden nach linear umgerechnet.</p>
 */
public enum AttachmentFormat {

    /** 4 × 8 Bit normalisiert, Reihenfolge R G B A. */
    RGBA8_UNORM(4, 4, false),
    /** 4 × 8 Bit, RGB sRGB-kodiert, Alpha linear. */
    RGBA8_SRGB(4, 4, false),
    /** 4 × 8 Bit normalisiert, Reihenfolge B G R A. */
    BGRA8_UNORM(4, 4, false),
    /** Ein 8-Bit-Kanal. */
    R8_UNORM(1, 1, false),
    /** Zwei 8-Bit-Kanäle. */
    RG8_UNORM(2, 2, false),
    /** 4 × 16-Bit-Gleitkomma (IEEE binary16). */
    RGBA16F(8, 4, false),
    /** Ein 16-Bit-Gleitkommakanal. */
    R16F(2, 1, false),
    /** 4 × 32-Bit-Gleitkomma. */
    RGBA32F(16, 4, false),
    /** Ein 32-Bit-Gleitkommakanal. */
    R32F(4, 1, false),
    /** 32-Bit-Gleitkomma-Tiefe. */
    DEPTH32F(4, 1, true);

    private final int bytesPerPixel;
    private final int channels;
    private final boolean depth;

    AttachmentFormat(int bytesPerPixel, int channels, boolean depth) {
        this.bytesPerPixel = bytesPerPixel;
        this.channels = channels;
        this.depth = depth;
    }

    /**
     * Liefert die Bytes je Pixel.
     *
     * @return Bytes
     */
    public int bytesPerPixel() {
        return bytesPerPixel;
    }

    /**
     * Liefert die Kanalzahl im Speicher.
     *
     * @return Kanäle
     */
    public int channels() {
        return channels;
    }

    /**
     * Gibt an, ob es ein Tiefenformat ist.
     *
     * @return {@code true} bei Tiefe
     */
    public boolean isDepth() {
        return depth;
    }

    /**
     * Gibt an, ob die Werte Gleitkommazahlen sind (kein Normalisierungsbereich 0..1).
     *
     * @return {@code true} bei Gleitkomma
     */
    public boolean isFloat() {
        return this == RGBA16F || this == R16F || this == RGBA32F || this == R32F || this == DEPTH32F;
    }

    /**
     * Dekodiert ein Pixel nach linearem RGBA.
     *
     * @param data rohe Bytes (little endian)
     * @param pixel Pixelindex
     * @param out vier Werte (R, G, B, A)
     */
    public void decode(byte[] data, int pixel, float[] out) {
        int o = pixel * bytesPerPixel;
        out[0] = 0f;
        out[1] = 0f;
        out[2] = 0f;
        out[3] = 1f;
        switch (this) {
            case RGBA8_UNORM -> {
                for (int c = 0; c < 4; c++) {
                    out[c] = (data[o + c] & 0xFF) / 255.0f;
                }
            }
            case RGBA8_SRGB -> {
                for (int c = 0; c < 3; c++) {
                    out[c] = srgbToLinear((data[o + c] & 0xFF) / 255.0f);
                }
                out[3] = (data[o + 3] & 0xFF) / 255.0f;
            }
            case BGRA8_UNORM -> {
                out[0] = (data[o + 2] & 0xFF) / 255.0f;
                out[1] = (data[o + 1] & 0xFF) / 255.0f;
                out[2] = (data[o] & 0xFF) / 255.0f;
                out[3] = (data[o + 3] & 0xFF) / 255.0f;
            }
            case R8_UNORM -> out[0] = (data[o] & 0xFF) / 255.0f;
            case RG8_UNORM -> {
                out[0] = (data[o] & 0xFF) / 255.0f;
                out[1] = (data[o + 1] & 0xFF) / 255.0f;
            }
            case RGBA16F -> {
                for (int c = 0; c < 4; c++) {
                    out[c] = Float.float16ToFloat(half(data, o + c * 2));
                }
            }
            case R16F -> out[0] = Float.float16ToFloat(half(data, o));
            case RGBA32F -> {
                for (int c = 0; c < 4; c++) {
                    out[c] = Float.intBitsToFloat(word(data, o + c * 4));
                }
            }
            case R32F -> out[0] = Float.intBitsToFloat(word(data, o));
            case DEPTH32F -> {
                float d = Float.intBitsToFloat(word(data, o));
                out[0] = d;
                out[1] = d;
                out[2] = d;
            }
            default -> throw new IllegalStateException();
        }
    }

    private static short half(byte[] data, int offset) {
        return (short) ((data[offset] & 0xFF) | (data[offset + 1] & 0xFF) << 8);
    }

    private static int word(byte[] data, int offset) {
        return (data[offset] & 0xFF) | (data[offset + 1] & 0xFF) << 8 | (data[offset + 2] & 0xFF) << 16
                | (data[offset + 3] & 0xFF) << 24;
    }

    /**
     * Wandelt einen sRGB-kodierten Wert in linear um.
     *
     * @param v kodierter Wert {@code 0..1}
     * @return linearer Wert
     */
    public static float srgbToLinear(float v) {
        return v <= 0.04045f ? v / 12.92f : (float) Math.pow((v + 0.055f) / 1.055f, 2.4);
    }

    /**
     * Wandelt einen linearen Wert in sRGB-kodiert um (mit Begrenzung auf {@code 0..1}).
     *
     * @param v linearer Wert
     * @return kodierter Wert
     */
    public static float linearToSrgb(float v) {
        float c = Math.max(0f, Math.min(1f, v));
        return c <= 0.0031308f ? c * 12.92f : (float) (1.055 * Math.pow(c, 1.0 / 2.4) - 0.055);
    }
}
