package de.swfdtf.assets;

import java.util.Objects;

/**
 * Momentaufnahme eines Quell-Assets als Eingabe der {@link AssetImportPipeline} ({@code #5625}).
 *
 * @param guid Asset-GUID (aus der {@code .vmeta})
 * @param path relativer Quellpfad
 * @param importerId Importer-ID (aus der {@code .vmeta})
 * @param settings Importeinstellungen (aus der {@code .vmeta})
 * @param bytes Quellbytes (defensiv kopiert)
 */
public record SourceAsset(AssetGuid guid, String path, String importerId, ImportSettings settings, byte[] bytes) {

    /**
     * Prüft die Komponenten und kopiert die Bytes.
     *
     * @param guid Asset-GUID
     * @param path relativer Quellpfad
     * @param importerId Importer-ID
     * @param settings Importeinstellungen
     * @param bytes Quellbytes
     */
    public SourceAsset {
        Objects.requireNonNull(guid, "guid");
        Objects.requireNonNull(path, "path");
        Objects.requireNonNull(importerId, "importerId");
        Objects.requireNonNull(settings, "settings");
        bytes = Objects.requireNonNull(bytes, "bytes").clone();
    }

    /**
     * Liefert eine Kopie der Quellbytes.
     *
     * @return Quellbytes
     */
    @Override
    public byte[] bytes() {
        return bytes.clone();
    }
}
