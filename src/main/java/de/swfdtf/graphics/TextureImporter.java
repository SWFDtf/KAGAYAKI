package de.swfdtf.graphics;

import de.swfdtf.core.EngineLogger;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Textur-Import nach {@link TextureCompressionPreset} ({@code #5639}): erzeugt ein KTX2-Artefakt und schreibt Format
 * und Größe ins Import-Log (Kategorie {@value #LOG_CATEGORY}).
 *
 * <p>Verlustbehaftete Presets laufen durch Kantenausblutung ({@link PremultipliedAlpha}, {@code #5650}),
 * gammakorrekte Mipmaps ({@link MipmapGenerator}, {@code #5649}), Premultiplication und Blockkompression.
 * {@link TextureCompressionPreset#UI} speichert die Quellpixel unverändert.</p>
 */
public final class TextureImporter {

    /** Log-Kategorie der Import-Meldungen. */
    public static final String LOG_CATEGORY = "TextureImport";

    private final EngineLogger logger;

    /**
     * Erzeugt einen Importer.
     *
     * @param logger Ziel des Import-Logs
     */
    public TextureImporter(EngineLogger logger) {
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    /**
     * Ergebnis eines Imports.
     *
     * @param format Zielformat
     * @param levelCount Anzahl der Mip-Stufen
     * @param premultiplied {@code true}, wenn die Pixel vormultipliziert gespeichert sind
     * @param ktx2 KTX2-Artefakt
     */
    public record ImportedTexture(TextureCompressionPreset.Format format, int levelCount, boolean premultiplied,
            byte[] ktx2) {
    }

    /**
     * Importiert eine Textur.
     *
     * @param assetPath Asset-Pfad für das Log
     * @param width Breite in Pixeln
     * @param height Höhe in Pixeln
     * @param rgba nicht vormultipliziertes RGBA8
     * @param preset Voreinstellung der Asset-Klasse
     * @param platform Zielplattform
     * @return Artefakt samt Metadaten
     */
    public ImportedTexture importTexture(String assetPath, int width, int height, byte[] rgba,
            TextureCompressionPreset preset, TextureCompressionPreset.TargetPlatform platform) {
        Objects.requireNonNull(assetPath, "assetPath");
        Objects.requireNonNull(rgba, "rgba");
        if (width <= 0 || height <= 0 || rgba.length != width * height * 4) {
            throw new IllegalArgumentException("rgba muss width*height*4 Bytes haben");
        }
        TextureCompressionPreset.Format format = preset.formatFor(platform);
        boolean premultiplied = preset != TextureCompressionPreset.UI;
        List<byte[]> levels = new ArrayList<>();
        if (premultiplied) {
            byte[] bled = PremultipliedAlpha.bleedEdges(width, height, rgba);
            for (MipmapGenerator.Level level : MipmapGenerator.generate(width, height, bled, true)) {
                levels.add(format.encode(level.width(), level.height(), Texture.premultiplyRgba(level.rgba())));
            }
        } else {
            levels.add(format.encode(width, height, rgba));
        }
        byte[] ktx2 = CompressedTextureLoader.writeKtx2(format.vkFormat(), width, height, levels);
        logger.info(LOG_CATEGORY, "asset=" + assetPath + " preset=" + preset + " platform=" + platform
                + " format=" + format + " levels=" + levels.size() + " bytes=" + ktx2.length);
        return new ImportedTexture(format, levels.size(), premultiplied, ktx2);
    }
}
