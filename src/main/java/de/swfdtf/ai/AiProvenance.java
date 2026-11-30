package de.swfdtf.ai;

import de.swfdtf.assets.AssetGuid;
import de.swfdtf.assets.AssetMeta;
import de.swfdtf.assets.ImportSettings;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Herkunftsdaten eines KI-erzeugten oder -veränderten Assets ({@code #6025}).
 *
 * <p>Gespeichert werden Anbieter, Modell, Version, Zeitpunkt und Bearbeitungsart als Einstellungen
 * {@code ai.provenance.*} in der {@code .vmeta}-Sidecar ({@link AssetMeta}); vorhandene GUID, Importer-ID und
 * übrige Einstellungen bleiben erhalten. Der C2PA-Export erfolgt über {@link C2paManifest}.</p>
 *
 * @param providerId Anbieter-ID
 * @param model Modellname
 * @param modelVersion Modellversion
 * @param timestamp Zeitpunkt der Erzeugung/Bearbeitung
 * @param editKind Bearbeitungsart
 */
public record AiProvenance(String providerId, String model, String modelVersion, Instant timestamp,
                           AiEditKind editKind) {

    /** Präfix der Einstellungsschlüssel in der {@code .vmeta}. */
    public static final String SETTING_PREFIX = "ai.provenance.";

    private static final String PROVIDER = SETTING_PREFIX + "provider";
    private static final String MODEL = SETTING_PREFIX + "model";
    private static final String VERSION = SETTING_PREFIX + "modelVersion";
    private static final String TIMESTAMP = SETTING_PREFIX + "timestamp";
    private static final String EDIT = SETTING_PREFIX + "edit";

    /**
     * Prüft die Komponenten.
     *
     * @param providerId Anbieter-ID
     * @param model Modellname
     * @param modelVersion Modellversion
     * @param timestamp Zeitpunkt
     * @param editKind Bearbeitungsart
     */
    public AiProvenance {
        requireLine(providerId, "providerId");
        requireLine(model, "model");
        requireLine(modelVersion, "modelVersion");
        Objects.requireNonNull(timestamp, "timestamp");
        Objects.requireNonNull(editKind, "editKind");
    }

    /**
     * Leitet die Herkunft aus einer Anbieterantwort ab.
     *
     * @param response Antwort
     * @param timestamp Zeitpunkt
     * @param editKind Bearbeitungsart
     * @return Herkunftsdaten
     */
    public static AiProvenance of(AiResponse response, Instant timestamp, AiEditKind editKind) {
        return new AiProvenance(response.providerId(), response.model(), response.modelVersion(), timestamp,
                editKind);
    }

    /**
     * Überträgt die Herkunftsdaten in Asset-Metadaten.
     *
     * @param meta bestehende Metadaten
     * @return neue Metadaten mit {@code ai.provenance.*}-Einstellungen
     */
    public AssetMeta applyTo(AssetMeta meta) {
        Map<String, String> settings = new TreeMap<>(meta.settings().asMap());
        settings.put(PROVIDER, providerId);
        settings.put(MODEL, model);
        settings.put(VERSION, modelVersion);
        settings.put(TIMESTAMP, timestamp.toString());
        settings.put(EDIT, editKind.name());
        return new AssetMeta(meta.guid(), meta.importerId(), ImportSettings.of(settings));
    }

    /**
     * Liest Herkunftsdaten aus Asset-Metadaten.
     *
     * @param meta Metadaten
     * @return Herkunft, falls vollständig vorhanden
     */
    public static Optional<AiProvenance> from(AssetMeta meta) {
        ImportSettings s = meta.settings();
        String provider = s.get(PROVIDER, null);
        String model = s.get(MODEL, null);
        String version = s.get(VERSION, null);
        String time = s.get(TIMESTAMP, null);
        String edit = s.get(EDIT, null);
        if (provider == null || model == null || version == null || time == null || edit == null) {
            return Optional.empty();
        }
        return Optional.of(new AiProvenance(provider, model, version, Instant.parse(time), AiEditKind.valueOf(edit)));
    }

    /**
     * Vermerkt die Herkunft in der Sidecar eines Assets; fehlt sie, wird sie mit neuer GUID angelegt.
     *
     * @param asset Asset-Datei
     * @param importerId Importer-ID für eine neu angelegte Sidecar
     * @return geschriebene Metadaten
     * @throws IOException bei E/A-Fehlern
     */
    public AssetMeta recordFor(Path asset, String importerId) throws IOException {
        Path sidecar = AssetMeta.sidecarOf(asset);
        AssetMeta meta = Files.exists(sidecar)
                ? AssetMeta.read(sidecar)
                : new AssetMeta(AssetGuid.newGuid(), importerId, ImportSettings.EMPTY);
        AssetMeta updated = applyTo(meta);
        updated.write(sidecar);
        return updated;
    }

    /**
     * Schreibt ein KI-Ergebnis als Asset-Datei (atomar) samt Herkunfts-Sidecar. Bestehende Assets gelten als
     * verändert ({@link AiEditKind#MODIFIED}), neue als erzeugt ({@link AiEditKind#GENERATED}).
     *
     * @param target Zieldatei
     * @param response KI-Antwort
     * @param timestamp Zeitpunkt
     * @param importerId Importer-ID für eine neu angelegte Sidecar
     * @return Herkunftsdaten
     * @throws IOException bei E/A-Fehlern
     */
    public static AiProvenance writeAsset(Path target, AiResponse response, Instant timestamp, String importerId)
            throws IOException {
        AiEditKind kind = Files.exists(target) ? AiEditKind.MODIFIED : AiEditKind.GENERATED;
        Path tmp = target.resolveSibling(target.getFileName() + ".ai.tmp");
        Files.write(tmp, response.data());
        Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        AiProvenance provenance = of(response, timestamp, kind);
        provenance.recordFor(target, importerId);
        return provenance;
    }

    private static void requireLine(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank() || value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0) {
            throw new IllegalArgumentException("Ungültiger Wert für " + name + ": '" + value + "'");
        }
    }
}
