package de.swfdtf.assets;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Inhalt einer {@code .vmeta}-Sidecar-Datei: GUID, Importer-ID und Importeinstellungen ({@code #5623}).
 *
 * <p>Textformat (UTF-8, eine Zuweisung pro Zeile, {@code #} leitet Kommentare ein, unbekannte Schlüssel werden
 * aus Vorwärtskompatibilität ignoriert):</p>
 * <pre>
 * # KAGAYAKI asset meta v1
 * guid=0190f3a2-7c1d-7abc-8def-0123456789ab
 * importer=kagayaki.texture.ppm
 * setting.mipmaps=true
 * </pre>
 *
 * @param guid stabile Asset-GUID
 * @param importerId ID des zuständigen {@link AssetImporter}
 * @param settings Importeinstellungen
 */
public record AssetMeta(AssetGuid guid, String importerId, ImportSettings settings) {

    /** Dateiendung der Sidecar-Dateien. */
    public static final String SIDECAR_EXTENSION = ".vmeta";

    /** Kopfzeile des Formats. */
    public static final String FORMAT_HEADER = "# KAGAYAKI asset meta v1";

    private static final String SETTING_PREFIX = "setting.";

    /**
     * Prüft die Komponenten.
     *
     * @param guid stabile Asset-GUID
     * @param importerId ID des zuständigen Importers (nicht leer, ohne Zeilenumbruch)
     * @param settings Importeinstellungen
     */
    public AssetMeta {
        Objects.requireNonNull(guid, "guid");
        Objects.requireNonNull(importerId, "importerId");
        Objects.requireNonNull(settings, "settings");
        if (importerId.isBlank() || importerId.indexOf('\n') >= 0 || importerId.indexOf('\r') >= 0) {
            throw new IllegalArgumentException("Ungültige Importer-ID: '" + importerId + "'");
        }
    }

    /**
     * Liefert den Pfad der Sidecar-Datei zu einer Quelldatei ({@code park.png → park.png.vmeta}).
     *
     * @param source Quelldatei
     * @return Sidecar-Pfad
     */
    public static Path sidecarOf(Path source) {
        return source.resolveSibling(source.getFileName().toString() + SIDECAR_EXTENSION);
    }

    /**
     * Prüft, ob ein Pfad eine Sidecar-Datei bezeichnet.
     *
     * @param path Pfad
     * @return {@code true} bei Endung {@code .vmeta}
     */
    public static boolean isSidecar(Path path) {
        return path.getFileName() != null && path.getFileName().toString().endsWith(SIDECAR_EXTENSION);
    }

    /**
     * Serialisiert die Metadaten deterministisch.
     *
     * @return Textform
     */
    public String toText() {
        StringBuilder sb = new StringBuilder();
        sb.append(FORMAT_HEADER).append('\n');
        sb.append("guid=").append(guid).append('\n');
        sb.append("importer=").append(importerId).append('\n');
        for (Map.Entry<String, String> entry : settings.asMap().entrySet()) {
            sb.append(SETTING_PREFIX).append(entry.getKey()).append('=').append(entry.getValue()).append('\n');
        }
        return sb.toString();
    }

    /**
     * Parst die Textform.
     *
     * @param text Inhalt einer {@code .vmeta}-Datei
     * @return Metadaten
     * @throws IllegalArgumentException wenn {@code guid} oder {@code importer} fehlen oder ungültig sind
     */
    public static AssetMeta parse(String text) {
        AssetGuid guid = null;
        String importer = null;
        Map<String, String> settings = new TreeMap<>();
        for (String rawLine : text.split("\r?\n")) {
            String line = rawLine.strip();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            int eq = line.indexOf('=');
            if (eq <= 0) {
                throw new IllegalArgumentException("Ungültige .vmeta-Zeile: " + rawLine);
            }
            String key = line.substring(0, eq).strip();
            String value = line.substring(eq + 1).strip();
            if ("guid".equals(key)) {
                guid = AssetGuid.parse(value);
            } else if ("importer".equals(key)) {
                importer = value;
            } else if (key.startsWith(SETTING_PREFIX)) {
                settings.put(key.substring(SETTING_PREFIX.length()), value);
            }
        }
        if (guid == null || importer == null) {
            throw new IllegalArgumentException(".vmeta ohne guid/importer");
        }
        return new AssetMeta(guid, importer, ImportSettings.of(settings));
    }

    /**
     * Liest eine Sidecar-Datei.
     *
     * @param sidecar Pfad der {@code .vmeta}-Datei
     * @return Metadaten
     * @throws IOException bei Lesefehlern
     */
    public static AssetMeta read(Path sidecar) throws IOException {
        return parse(Files.readString(sidecar, StandardCharsets.UTF_8));
    }

    /**
     * Schreibt die Sidecar-Datei atomar (temporäre Datei + {@code ATOMIC_MOVE}).
     *
     * @param sidecar Zielpfad der {@code .vmeta}-Datei
     * @throws IOException bei Schreibfehlern
     */
    public void write(Path sidecar) throws IOException {
        Path tmp = sidecar.resolveSibling(sidecar.getFileName().toString() + ".tmp");
        Files.writeString(tmp, toText(), StandardCharsets.UTF_8);
        Files.move(tmp, sidecar, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }
}
