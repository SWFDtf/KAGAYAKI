package de.swfdtf.assets;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * Schema-Migration für {@code .vmeta}-Sidecar-Dateien von Legacy-Schema v1 auf v2 ({@code #5698}).
 *
 * <p>Ältere v1-Dateien ({@value AssetMeta#FORMAT_HEADER}) werden unter Erhalt von GUID, Importer-ID und
 * Einstellungen auf das v2-Format ({@value #HEADER_V2} mit {@code schema_version=2}) angehoben; optionale
 * Schlüssel-Umbenennungen werden dabei angewandt und jede Änderung wird protokolliert. Ein bereits migriertes
 * Projekt öffnet anschließend ohne Migrationswarnungen.</p>
 */
public final class AssetMetaMigrator {

    /** Kopfzeile des aktuellen v2-Schemas. */
    public static final String HEADER_V2 = "# KAGAYAKI asset meta v2";

    /** Aktuelle Ziel-Schemaversion. */
    public static final int CURRENT_VERSION = 2;

    /**
     * Ergebnis der Migration einer einzelnen {@code .vmeta}-Datei.
     *
     * @param fromVersion erkannte Ausgangsversion
     * @param toVersion Zielversion nach der Migration
     * @param migrated {@code true}, wenn Änderungen vorgenommen wurden
     * @param meta resultierende Metadaten
     * @param text serialisierter v2-Text
     * @param changes protokollierte Änderungen
     * @param warnings Warnungen (leer nach sauberer Migration)
     */
    public record MigrationResult(
            int fromVersion,
            int toVersion,
            boolean migrated,
            AssetMeta meta,
            String text,
            List<String> changes,
            List<String> warnings
    ) {

        /**
         * Prüft Pflichtfelder und kopiert Listen unveränderlich.
         *
         * @param fromVersion Ausgangsversion
         * @param toVersion Zielversion
         * @param migrated Migrationsflag
         * @param meta Metadaten
         * @param text serialisierter Text
         * @param changes Änderungsprotokoll
         * @param warnings Warnungen
         */
        public MigrationResult {
            Objects.requireNonNull(meta, "meta");
            Objects.requireNonNull(text, "text");
            changes = List.copyOf(Objects.requireNonNull(changes, "changes"));
            warnings = List.copyOf(Objects.requireNonNull(warnings, "warnings"));
        }
    }

    /**
     * Zusammenfassung der Migration eines ganzen Projektordners.
     *
     * @param migratedFiles migrierte Sidecar-Dateien
     * @param currentFiles bereits aktuelle Sidecar-Dateien
     * @param changes alle protokollierten Änderungen
     * @param warnings verbleibende Warnungen (leer bei sauberem Projekt)
     */
    public record ProjectReport(
            List<Path> migratedFiles,
            List<Path> currentFiles,
            List<String> changes,
            List<String> warnings
    ) {

        /**
         * Kopiert alle Listen unveränderlich.
         *
         * @param migratedFiles migrierte Dateien
         * @param currentFiles aktuelle Dateien
         * @param changes Änderungen
         * @param warnings Warnungen
         */
        public ProjectReport {
            migratedFiles = List.copyOf(Objects.requireNonNull(migratedFiles, "migratedFiles"));
            currentFiles = List.copyOf(Objects.requireNonNull(currentFiles, "currentFiles"));
            changes = List.copyOf(Objects.requireNonNull(changes, "changes"));
            warnings = List.copyOf(Objects.requireNonNull(warnings, "warnings"));
        }
    }

    private final Map<String, String> v1ToV2KeyRenames;

    /** Erzeugt einen Migrator ohne zusätzliche Schlüssel-Umbenennungen. */
    public AssetMetaMigrator() {
        this(Map.of());
    }

    /**
     * Erzeugt einen Migrator mit optionalen Schlüssel-Umbenennungen für Importeinstellungen (v1 → v2).
     *
     * @param v1ToV2KeyRenames alter Einstellungsschlüssel → neuer Einstellungsschlüssel
     */
    public AssetMetaMigrator(Map<String, String> v1ToV2KeyRenames) {
        this.v1ToV2KeyRenames = Map.copyOf(Objects.requireNonNull(v1ToV2KeyRenames, "v1ToV2KeyRenames"));
    }

    /**
     * Erkennt die Schemaversion eines {@code .vmeta}-Textes.
     *
     * @param text Inhalt der Sidecar-Datei
     * @return {@code 1} für v1, {@code 2} für v2
     */
    public static int detectVersion(String text) {
        Objects.requireNonNull(text, "text");
        for (String raw : text.split("\r?\n")) {
            String line = raw.strip();
            if (line.equals(HEADER_V2) || line.equals("schema_version=2")) {
                return 2;
            }
            if (line.equals(AssetMeta.FORMAT_HEADER)) {
                return 1;
            }
        }
        return 1;
    }

    /**
     * Migriert den Text einer einzelnen {@code .vmeta}-Datei auf v2.
     *
     * @param text Ausgangstext
     * @return Migrationsergebnis
     */
    public MigrationResult migrateText(String text) {
        Objects.requireNonNull(text, "text");
        int fromVersion = detectVersion(text);
        AssetMeta original = AssetMeta.parse(text);
        if (fromVersion >= CURRENT_VERSION) {
            return new MigrationResult(fromVersion, CURRENT_VERSION, false, original,
                    formatV2(original), List.of(), List.of());
        }

        List<String> changes = new ArrayList<>();
        Map<String, String> newSettings = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : original.settings().asMap().entrySet()) {
            String renamed = v1ToV2KeyRenames.get(entry.getKey());
            if (renamed != null && !renamed.equals(entry.getKey())) {
                newSettings.put(renamed, entry.getValue());
                changes.add("setting." + entry.getKey() + " -> setting." + renamed);
            } else {
                newSettings.put(entry.getKey(), entry.getValue());
            }
        }
        changes.add("schema 1 -> 2");
        AssetMeta migratedMeta = new AssetMeta(original.guid(), original.importerId(),
                ImportSettings.of(newSettings));
        return new MigrationResult(fromVersion, CURRENT_VERSION, true, migratedMeta,
                formatV2(migratedMeta), changes, List.of());
    }

    /**
     * Durchsucht ein Projektverzeichnis nach {@code .vmeta}-Dateien und migriert alle v1-Dateien atomar auf v2.
     *
     * @param projectRoot Projektordner
     * @return Gesamtbericht
     * @throws IOException bei Lese-/Schreibfehlern
     */
    public ProjectReport migrateProject(Path projectRoot) throws IOException {
        Objects.requireNonNull(projectRoot, "projectRoot");
        List<Path> migrated = new ArrayList<>();
        List<Path> current = new ArrayList<>();
        List<String> allChanges = new ArrayList<>();
        List<String> allWarnings = new ArrayList<>();
        AtomicArtifactWriter writer = new AtomicArtifactWriter(projectRoot.resolve(".kagayaki/meta-migrate-tmp"));

        List<Path> sidecars;
        try (Stream<Path> walk = Files.walk(projectRoot)) {
            sidecars = walk.filter(Files::isRegularFile).filter(AssetMeta::isSidecar).sorted().toList();
        }
        for (Path sidecar : sidecars) {
            String content = Files.readString(sidecar, StandardCharsets.UTF_8);
            MigrationResult result = migrateText(content);
            if (result.migrated()) {
                writer.write(sidecar, result.text().getBytes(StandardCharsets.UTF_8));
                migrated.add(sidecar);
                for (String change : result.changes()) {
                    allChanges.add(sidecar.getFileName() + ": " + change);
                }
            } else {
                current.add(sidecar);
            }
            allWarnings.addAll(result.warnings());
        }
        return new ProjectReport(migrated, current, allChanges, allWarnings);
    }

    /**
     * Serialisiert Metadaten deterministisch im v2-Format.
     *
     * @param meta Metadaten
     * @return v2-Text
     */
    public static String formatV2(AssetMeta meta) {
        Objects.requireNonNull(meta, "meta");
        StringBuilder sb = new StringBuilder();
        sb.append(HEADER_V2).append('\n');
        sb.append("schema_version=").append(CURRENT_VERSION).append('\n');
        sb.append("guid=").append(meta.guid()).append('\n');
        sb.append("importer=").append(meta.importerId()).append('\n');
        for (Map.Entry<String, String> entry : meta.settings().asMap().entrySet()) {
            sb.append("setting.").append(entry.getKey()).append('=').append(entry.getValue()).append('\n');
        }
        return sb.toString();
    }
}
