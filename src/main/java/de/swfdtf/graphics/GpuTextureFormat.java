package de.swfdtf.graphics;

/**
 * Texturformate für Render-Graph-Ressourcen und G-Buffer-Attachments ({@code #1422}, {@code #1423}) mit
 * zugehörigem OpenGL-Internal-Format und Speicherbedarf pro Pixel.
 */
public enum GpuTextureFormat {
    /** 8 Bit UNORM je Kanal, vier Kanäle ({@code GL_RGBA8}). */
    RGBA8(4, 0x8058),
    /** 16 Bit UNORM je Kanal, vier Kanäle ({@code GL_RGBA16}) — bandingfreie Normalen. */
    RGBA16(8, 0x805B),
    /** 16-Bit-Halbfloat je Kanal, vier Kanäle ({@code GL_RGBA16F}) — HDR-Farbe. */
    RGBA16F(8, 0x881A),
    /** 16-Bit-Halbfloat, zwei Kanäle ({@code GL_RG16F}). */
    RG16F(4, 0x822F),
    /** 16-Bit-Halbfloat, ein Kanal ({@code GL_R16F}) — z. B. Distanzfelder. */
    R16F(2, 0x822D),
    /** 32-Bit-Float, ein Kanal ({@code GL_R32F}). */
    R32F(4, 0x822E);

    private final int bytesPerPixel;
    private final int glInternalFormat;

    GpuTextureFormat(int bytesPerPixel, int glInternalFormat) {
        this.bytesPerPixel = bytesPerPixel;
        this.glInternalFormat = glInternalFormat;
    }

    /**
     * Liefert den Speicherbedarf eines Pixels.
     *
     * @return Bytes pro Pixel
     */
    public int bytesPerPixel() {
        return bytesPerPixel;
    }

    /**
     * Liefert die OpenGL-Konstante des Internal-Formats (für {@code glTexImage2D}/{@code glTexStorage2D}).
     *
     * @return GL-Internal-Format
     */
    public int glInternalFormat() {
        return glInternalFormat;
    }
}
