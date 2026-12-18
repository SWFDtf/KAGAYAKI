package de.swfdtf.tools;

import de.swfdtf.assets.AssetImporter;
import de.swfdtf.assets.ImportContext;
import de.swfdtf.assets.ImportSettings;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Importer {@code kagayaki.texture.png} ({@code #5646}): dekodiert PNG-Dateien über {@link PngImageCodec} (ohne
 * {@code java.awt}/{@code javax.imageio}) und legt RGBA-Pixel als {@value #ARTIFACT} sowie die Größe als
 * {@value #SIZE_ARTIFACT} ab. Defekte Dateien werden als {@link IllegalArgumentException} gemeldet.
 */
public final class PngAssetImporter implements AssetImporter {

    /** Stabile Importer-ID. */
    public static final String ID = "kagayaki.texture.png";

    /** Artefaktname der RGBA-Pixel. */
    public static final String ARTIFACT = "texture.rgba";

    /** Artefaktname der Bildgröße im Format {@code BREITExHÖHE}. */
    public static final String SIZE_ARTIFACT = "texture.size";

    /** Aktuelle Importer-Version. */
    public static final int VERSION = 1;

    /** Erzeugt den Importer. */
    public PngAssetImporter() {
        // Zustandslos; alle Ausgaben laufen über den ImportContext.
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public int version() {
        return VERSION;
    }

    @Override
    public void importAsset(byte[] source, ImportSettings settings, ImportContext context) {
        PngImageCodec.Image image;
        try {
            image = PngImageCodec.decode(source);
        } catch (IOException | RuntimeException ex) {
            throw new IllegalArgumentException("Defektes PNG: " + ex.getMessage(), ex);
        }
        context.writeArtifact(ARTIFACT, image.rgba());
        context.writeArtifact(SIZE_ARTIFACT,
                (image.width() + "x" + image.height()).getBytes(StandardCharsets.UTF_8));
    }
}
