package de.swfdtf.assets;

import java.util.Objects;

/**
 * Deterministischer Importer-Vertrag ({@code #5624}).
 *
 * <p>Ein Importer ist eine reine Funktion {@code (Quellbytes, Einstellungen, Importer-Version) → Artefakte}.
 * Verbindlich für Implementierungen:</p>
 * <ul>
 *   <li>Ausgaben ausschließlich über {@link ImportContext#writeArtifact(String, byte[])}; keine Dateisystem-,
 *       Netzwerk- oder Umgebungszugriffe.</li>
 *   <li>Keine Abhängigkeit von Uhrzeit, Zufall, Locale, Zeitzone, Thread-Anzahl, Hash-Iterationsreihenfolge oder
 *       Gleitkomma-Akkumulation mit plattformabhängiger Reihenfolge (bevorzugt Ganzzahl-Arithmetik).</li>
 *   <li>Jede Änderung am Ausgabeformat erhöht {@link #version()}.</li>
 * </ul>
 * <p>{@link #execute(AssetImporter, AssetGuid, byte[], ImportSettings)} übergibt eine Kopie der Quellbytes,
 * versiegelt den Kontext nach dem Lauf und liefert ein kanonisch sortiertes {@link ImportResult}.</p>
 */
public interface AssetImporter {

    /**
     * Liefert die stabile Importer-ID (wie in {@code .vmeta} eingetragen).
     *
     * @return Importer-ID
     */
    String id();

    /**
     * Liefert die Importer-Version; Änderungen erzwingen Reimporte.
     *
     * @return Version ≥ 1
     */
    int version();

    /**
     * Importiert ein Asset.
     *
     * @param source Quellbytes (Kopie, darf nicht aufbewahrt werden)
     * @param settings Importeinstellungen
     * @param context einziger Ausgabekanal
     * @throws IllegalArgumentException bei ungültigen Quelldaten
     */
    void importAsset(byte[] source, ImportSettings settings, ImportContext context);

    /**
     * Führt einen Importer vertragsgemäß aus.
     *
     * @param importer Importer
     * @param guid GUID des Assets
     * @param source Quellbytes
     * @param settings Importeinstellungen
     * @return kanonisches Importergebnis
     */
    static ImportResult execute(AssetImporter importer, AssetGuid guid, byte[] source, ImportSettings settings) {
        Objects.requireNonNull(importer, "importer");
        ImportContext context = new ImportContext(guid);
        importer.importAsset(source.clone(), settings, context);
        return context.seal(importer.id(), importer.version(), source, settings);
    }
}
