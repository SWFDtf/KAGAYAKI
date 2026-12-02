package de.swfdtf.assets;

import java.util.function.Function;

/**
 * Importer für Tiled-Karten (TMX und TMJ) ({@code #5635}).
 *
 * <p>Liest die Karte mit {@link TiledMapReader} und schreibt das Artefakt {@value #ARTIFACT}: die deterministische,
 * TMJ-kompatible Normalform ({@link TiledMap#toCanonicalJson()}). Quellen in TMX/TMJ, CSV/Base64/zlib/gzip liefern
 * für dieselbe Karte bitidentische Artefakte. Externe Tilesets ({@code .tsx}/{@code .tsj}) werden über den
 * Resolver des Konstruktors eingelesen und eingebettet; die Bilddateien der Tilesets bleiben eigene Assets (Importer
 * {@link PpmTextureImporter} o. ä.) und werden von {@link TiledMapRenderer} über den Bildpfad angefordert.</p>
 */
public final class TiledMapImporter implements AssetImporter {

    /** Importer-ID. */
    public static final String ID = "kagayaki.map.tiled";

    /** Name des Karten-Artefakts. */
    public static final String ARTIFACT = "map.tmj";

    private final Function<String, byte[]> resolver;

    /** Erzeugt einen Importer ohne Unterstützung externer Tilesets. */
    public TiledMapImporter() {
        this(null);
    }

    /**
     * Erzeugt einen Importer mit Auflösung externer Tilesets.
     *
     * @param resolver liefert die Bytes einer Tileset-Datei zu ihrem {@code source}-Pfad ({@code null} wenn
     *         unbekannt); darf {@code null} sein
     */
    public TiledMapImporter(Function<String, byte[]> resolver) {
        this.resolver = resolver;
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public int version() {
        return 1;
    }

    @Override
    public void importAsset(byte[] source, ImportSettings settings, ImportContext context) {
        context.writeArtifact(ARTIFACT, TiledMapReader.read(source, resolver).toCanonicalJson());
    }
}
