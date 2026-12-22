package de.swfdtf.lsp;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Benutzereinstellungen des Sprachservers aus dem Abschnitt {@code vjava} der Client-Konfiguration ({@code #5263}).
 *
 * <p>Unterstützt werden Diagnose-Schweregrade je Code ({@code diagnostics}), die Einrückungsbreite des Formatters
 * ({@code formatter.indentSize}) und Feature-Schalter ({@code features}). Ungültige Werte werden ignoriert, damit
 * eine fehlerhafte Einstellung den Server nicht stoppt. Jede Aktualisierung erhöht {@link #version()}, damit
 * abhängige Ergebnisse (z. B. Result-IDs der Pull-Diagnosen) erkennen, dass sie veraltet sind.</p>
 */
public final class LspSettings {

    /** Gültige Schweregrade für Diagnose-Überschreibungen. */
    public static final Set<String> SEVERITIES = Set.of("error", "warning", "information", "hint", "off");

    /** Vorgabe für die Einrückungsbreite des Formatters. */
    public static final int DEFAULT_INDENT = 4;

    private static final int MIN_INDENT = 1;
    private static final int MAX_INDENT = 8;

    private final Map<String, String> severities = new TreeMap<>();
    private final Map<String, Boolean> features = new TreeMap<>();
    private int indentSize = DEFAULT_INDENT;
    private long version;

    /** Erzeugt Einstellungen mit den Vorgabewerten. */
    public LspSettings() {
    }

    /**
     * Übernimmt den Abschnitt {@code vjava} einer Konfiguration. Nicht angegebene Werte bleiben unverändert;
     * ungültige Werte werden übersprungen.
     *
     * @param section Konfigurationsobjekt des Abschnitts {@code vjava}; {@code null} wird ignoriert
     */
    public synchronized void update(JsonObject section) {
        if (section == null) {
            return;
        }
        if (section.has("diagnostics") && section.get("diagnostics").isJsonObject()) {
            for (Map.Entry<String, JsonElement> e : section.getAsJsonObject("diagnostics").entrySet()) {
                String severity = e.getValue().isJsonPrimitive() ? e.getValue().getAsString() : "";
                if (SEVERITIES.contains(severity)) {
                    severities.put(e.getKey(), severity);
                }
            }
        }
        if (section.has("formatter") && section.get("formatter").isJsonObject()) {
            JsonObject formatter = section.getAsJsonObject("formatter");
            if (formatter.has("indentSize") && formatter.get("indentSize").isJsonPrimitive()
                    && formatter.get("indentSize").getAsJsonPrimitive().isNumber()) {
                int size = formatter.get("indentSize").getAsInt();
                if (size >= MIN_INDENT && size <= MAX_INDENT) {
                    indentSize = size;
                }
            }
        }
        if (section.has("features") && section.get("features").isJsonObject()) {
            for (Map.Entry<String, JsonElement> e : section.getAsJsonObject("features").entrySet()) {
                if (e.getValue().isJsonPrimitive() && e.getValue().getAsJsonPrimitive().isBoolean()) {
                    features.put(e.getKey(), e.getValue().getAsBoolean());
                }
            }
        }
        version++;
    }

    /**
     * Liefert den konfigurierten Schweregrad eines Diagnosecodes.
     *
     * @param code     Diagnosecode
     * @param fallback Schweregrad ohne Überschreibung
     * @return Schweregrad, z. B. {@code "warning"} oder {@code "off"}
     */
    public synchronized String severityOf(String code, String fallback) {
        return severities.getOrDefault(code, fallback);
    }

    /**
     * Liefert die Einrückungsbreite des Formatters.
     *
     * @return Anzahl Leerzeichen je Einrückungsebene
     */
    public synchronized int indentSize() {
        return indentSize;
    }

    /**
     * Liefert einen Feature-Schalter.
     *
     * @param name     Name des Features
     * @param fallback Vorgabe, wenn der Schalter nicht gesetzt ist
     * @return Schalterstellung
     */
    public synchronized boolean feature(String name, boolean fallback) {
        return features.getOrDefault(name, fallback);
    }

    /**
     * Liefert die Anzahl der übernommenen Aktualisierungen.
     *
     * @return Versionsnummer, beginnend bei 0
     */
    public synchronized long version() {
        return version;
    }
}
