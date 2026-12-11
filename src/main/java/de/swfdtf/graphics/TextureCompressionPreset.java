package de.swfdtf.graphics;

import java.util.Objects;

/**
 * Texturkompressions-Voreinstellungen je Asset-Klasse mit plattformbezogener Zielauswahl ({@code #5639}).
 */
public enum TextureCompressionPreset {

    /** UI: verlustfrei (RGBA8, nicht vormultipliziert, ohne Mipmaps) auf allen Plattformen. */
    UI(Format.RGBA8, Format.RGBA8),
    /** Hintergründe: BC7 auf dem Desktop, ASTC 6×6 auf Mobilgeräten. */
    BACKGROUND(Format.BC7, Format.ASTC_6X6),
    /** Sprites: BC7 auf dem Desktop, ASTC 4×4 auf Mobilgeräten. */
    SPRITE(Format.BC7, Format.ASTC_4X4);

    /** Zielplattform des Imports. */
    public enum TargetPlatform {
        /** Windows, Linux, macOS: BC7. */
        DESKTOP,
        /** Android, iOS: ASTC. */
        MOBILE
    }

    /** Zielformat eines Artefakts. */
    public enum Format {
        /** Unkomprimiertes RGBA8 ({@code VK_FORMAT_R8G8B8A8_UNORM}). */
        RGBA8(1, 4, 37),
        /** BC7 4×4. */
        BC7(4, 16, CompressedTextureLoader.VK_FORMAT_BC7_UNORM_BLOCK),
        /** ASTC LDR 4×4. */
        ASTC_4X4(4, 16, 157),
        /** ASTC LDR 6×6. */
        ASTC_6X6(6, 16, 165);

        private final int blockSize;
        private final int blockBytes;
        private final int vkFormat;

        Format(int blockSize, int blockBytes, int vkFormat) {
            this.blockSize = blockSize;
            this.blockBytes = blockBytes;
            this.vkFormat = vkFormat;
        }

        /**
         * Liefert das Vulkan-Format für den KTX2-Header.
         *
         * @return {@code VkFormat}-Wert
         */
        public int vkFormat() {
            return vkFormat;
        }

        /**
         * Komprimiert ein RGBA8-Bild in dieses Format.
         *
         * @param width Breite in Pixeln
         * @param height Höhe in Pixeln
         * @param rgba {@code width * height * 4} Bytes
         * @return Nutzdaten eines Mip-Levels
         */
        public byte[] encode(int width, int height, byte[] rgba) {
            return switch (this) {
                case RGBA8 -> rgba.clone();
                case BC7 -> CompressedTextureLoader.encodeBc7(width, height, rgba);
                case ASTC_4X4, ASTC_6X6 -> AstcEncoder.encode(width, height, rgba, blockSize);
            };
        }

        /**
         * Größe eines Mip-Levels in diesem Format.
         *
         * @param width Breite in Pixeln
         * @param height Höhe in Pixeln
         * @return Bytes
         */
        public long levelBytes(int width, int height) {
            return (long) ((width + blockSize - 1) / blockSize) * ((height + blockSize - 1) / blockSize) * blockBytes;
        }
    }

    private final Format desktop;
    private final Format mobile;

    TextureCompressionPreset(Format desktop, Format mobile) {
        this.desktop = desktop;
        this.mobile = mobile;
    }

    /**
     * Wählt das Zielformat dieses Presets für eine Plattform.
     *
     * @param platform Zielplattform
     * @return Zielformat
     */
    public Format formatFor(TargetPlatform platform) {
        return Objects.requireNonNull(platform, "platform") == TargetPlatform.DESKTOP ? desktop : mobile;
    }
}
