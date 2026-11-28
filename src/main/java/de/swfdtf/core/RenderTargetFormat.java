package de.swfdtf.core;

/**
 * Pixelformat eines {@link RenderTarget} ({@code #5423}, {@code #5425}).
 */
public enum RenderTargetFormat {
    /** 8 Bit je Kanal, normalisiert auf {@code [0, 1]}. */
    RGBA8,
    /** 16-Bit-Gleitkomma je Kanal (HDR), nicht auf {@code [0, 1]} begrenzt. */
    RGBA16F
}
