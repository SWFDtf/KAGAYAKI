package de.swfdtf.tools;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Maschinenlesbares JSON-Berichtsformat und Schema-Prüfung für die CLI-Unterkommandos ({@code #3265}).
 *
 * <p>Alle Berichte von {@link StudioCliRunner} mit {@code --json} werden gegen
 * {@value #SCHEMA_RESOURCE} mittels {@link JsonSchemaValidator} validiert.</p>
 */
public final class CliReportSchema {

    /** Klassenpfad-Ressource des JSON-Schemas. */
    public static final String SCHEMA_RESOURCE = "/schemas/cli-report.schema.json";

    /** Aktuelle Schemaversion. */
    public static final String SCHEMA_VERSION = "1.0";

    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    /**
     * Einzelner Diagnoseeintrag im CLI-JSON-Bericht.
     *
     * @param severity Schweregrad ({@code ERROR}, {@code WARNING} oder {@code INFO})
     * @param code     Diagnosecode
     * @param message  Beschreibung
     * @param file     optionaler Dateipfad (nullable)
     * @param line     1-basierte Zeile ({@code >= 0})
     */
    public record Finding(String severity, String code, String message, String file, int line) {
        /** Prüft Pflichtfelder. */
        public Finding {
            Objects.requireNonNull(severity, "severity must not be null");
            Objects.requireNonNull(code, "code must not be null");
            message = message != null ? message : "";
            file = file != null ? file : "";
            line = Math.max(0, line);
        }
    }

    /**
     * Strukturierter JSON-Bericht eines CLI-Unterkommandos.
     *
     * @param schemaVersion Schemaversion ({@value #SCHEMA_VERSION})
     * @param command       Unterkommando ({@code lint}, {@code build}, {@code pack}, {@code test}, {@code bench})
     * @param exitCode      Exit-Code des Kommandos
     * @param status        Status ({@code ok}, {@code failed} oder {@code error})
     * @param summary       kurze Zusammenfassung
     * @param durationMs    Laufzeit in Millisekunden ({@code >= 0})
     * @param outputPath    optionaler Ausgabepfad
     * @param findings      Befunde
     * @param metrics       kommandospezifische Kennzahlen
     */
    public record Report(
            String schemaVersion,
            String command,
            int exitCode,
            String status,
            String summary,
            long durationMs,
            String outputPath,
            List<Finding> findings,
            Map<String, Object> metrics
    ) {
        /** Normalisiert Listen und Maps. */
        public Report {
            Objects.requireNonNull(schemaVersion, "schemaVersion must not be null");
            Objects.requireNonNull(command, "command must not be null");
            Objects.requireNonNull(status, "status must not be null");
            Objects.requireNonNull(summary, "summary must not be null");
            durationMs = Math.max(0L, durationMs);
            outputPath = outputPath != null ? outputPath : "";
            findings = findings != null ? List.copyOf(findings) : List.of();
            metrics = metrics != null ? Map.copyOf(new LinkedHashMap<>(metrics)) : Map.of();
        }

        /**
         * Serialisiert diesen Bericht als JSON.
         *
         * @return JSON-Text
         */
        public String toJson() {
            return GSON.toJson(this);
        }
    }

    private CliReportSchema() {
    }

    /**
     * Lädt das gebündelte JSON-Schema aus dem Klassenpfad.
     *
     * @return Schema-Objekt
     */
    public static JsonObject loadSchema() {
        try (InputStream in = CliReportSchema.class.getResourceAsStream(SCHEMA_RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("CLI-Report-Schema fehlt im Klassenpfad: " + SCHEMA_RESOURCE);
            }
            String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            return JsonParser.parseString(text).getAsJsonObject();
        } catch (IOException ex) {
            throw new IllegalStateException("CLI-Report-Schema nicht lesbar: " + ex.getMessage(), ex);
        }
    }

    /**
     * Prüft einen JSON-Bericht gegen {@value #SCHEMA_RESOURCE}.
     *
     * @param json JSON-Ausgabe eines CLI-Kommandos
     * @return Liste der Verstöße; leer bei Konformität
     */
    public static List<String> validate(String json) {
        if (json == null || json.isBlank()) {
            return List.of("$: leere JSON-Ausgabe");
        }
        JsonElement element;
        try {
            element = JsonParser.parseString(json);
        } catch (JsonParseException ex) {
            return List.of("$: ungültiges JSON: " + ex.getMessage());
        }
        return JsonSchemaValidator.validate(element, loadSchema());
    }
}
