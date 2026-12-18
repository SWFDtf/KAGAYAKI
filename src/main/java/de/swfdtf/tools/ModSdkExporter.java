package de.swfdtf.tools;

import com.google.gson.GsonBuilder;
import de.swfdtf.core.ProjectDescriptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Mod-SDK-Export ({@code #5846}, Befehl {@code mod-sdk <projectDir> <outDir>}): erzeugt für ein konkretes Spiel ein
 * Paket mit API-Stubs ({@code api/}), JSON-Schema für Mod-Manifeste ({@code schema/}), einem Beispielmod
 * ({@code examples/hello-mod/}) und Dokumentation ({@code README.md}). Die Ausgabe enthält keine Kopien des
 * Spielquellcodes; ein Mod baut nur gegen die Stubs.
 *
 * <p>Der Projekttitel stammt aus einer Projektdatei und wird vor dem Einsetzen in Quelltext und Doku auf
 * unkritische Zeichen reduziert.</p>
 */
public final class ModSdkExporter {

    /** Version der Mod-Schnittstelle, die das Paket beschreibt. */
    public static final String API_VERSION = "1.0";

    /** Java-Paket der API-Stubs. */
    public static final String API_PACKAGE = "de.swfdtf.modsdk";

    /** Java-Paket des Beispielmods. */
    public static final String EXAMPLE_PACKAGE = "de.swfdtf.modsdk.example";

    /** Ergebnis eines Exports.
     *
     * @param root Wurzel des Pakets
     * @param files relative Pfade der geschriebenen Dateien in sortierter Reihenfolge
     */
    public record Result(Path root, List<String> files) {

        /** Kopiert die Dateiliste. */
        public Result {
            files = List.copyOf(Objects.requireNonNull(files, "files"));
        }
    }

    private static final String ENTRY_CLASS = EXAMPLE_PACKAGE + ".HelloMod";

    private ModSdkExporter() {
    }

    /**
     * Schreibt das SDK-Paket für das Spiel im Projektverzeichnis nach {@code outDir}.
     *
     * @param projectDir Projektverzeichnis mit {@code project.vjava.json}
     * @param outDir Zielverzeichnis (wird angelegt)
     * @return Ergebnis mit Dateiliste
     * @throws IOException wenn der Deskriptor fehlt oder nicht geschrieben werden kann
     */
    public static Result export(Path projectDir, Path outDir) throws IOException {
        Objects.requireNonNull(projectDir, "projectDir");
        Objects.requireNonNull(outDir, "outDir");
        ProjectDescriptor descriptor = ProjectDescriptor.load(projectDir);
        String title = sanitize(descriptor.getTitle());
        String gameVersion = sanitize(descriptor.getVersion());
        Map<String, String> files = new LinkedHashMap<>();
        files.put("sdk.json", sdkJson(title, gameVersion));
        files.put("README.md", readme(title, gameVersion));
        files.put("schema/mod.schema.json", MOD_SCHEMA);
        files.put("api/de/swfdtf/modsdk/ModEntry.java", MOD_ENTRY);
        files.put("api/de/swfdtf/modsdk/ModContext.java", MOD_CONTEXT);
        files.put("examples/hello-mod/mod.json", exampleManifest(gameVersion));
        files.put("examples/hello-mod/src/de/swfdtf/modsdk/example/HelloMod.java", HELLO_MOD);

        Files.createDirectories(outDir);
        List<String> written = new ArrayList<>();
        for (Map.Entry<String, String> file : files.entrySet()) {
            Path target = outDir.resolve(file.getKey());
            Files.createDirectories(target.getParent());
            Files.writeString(target, file.getValue(), StandardCharsets.UTF_8);
            written.add(file.getKey());
        }
        return new Result(outDir, written);
    }

    /**
     * Reduziert einen Text auf Buchstaben, Ziffern, Leerzeichen und {@code ._-}; {@code null} wird zu
     * {@code unknown}.
     *
     * @param raw Rohtext
     * @return bereinigter Text
     */
    static String sanitize(String raw) {
        if (raw == null || raw.isBlank()) {
            return "unknown";
        }
        String cleaned = raw.replaceAll("[^\\p{L}\\p{N} ._-]", "").trim();
        return cleaned.isEmpty() ? "unknown" : cleaned;
    }

    private static String sdkJson(String title, String gameVersion) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("game", title);
        json.put("gameVersion", gameVersion);
        json.put("apiVersion", API_VERSION);
        json.put("apiPackage", API_PACKAGE);
        return new GsonBuilder().setPrettyPrinting().create().toJson(json) + "\n";
    }

    private static String exampleManifest(String gameVersion) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("id", "hello-mod");
        json.put("version", "1.0.0");
        json.put("entryClass", ENTRY_CLASS);
        json.put("apiVersion", API_VERSION);
        json.put("gameVersion", gameVersion);
        return new GsonBuilder().setPrettyPrinting().create().toJson(json) + "\n";
    }

    private static String readme(String title, String gameVersion) {
        return """
                # Mod-SDK für %s (Spielversion %s)

                Schnittstellenversion: %s. Das Paket enthält nur API-Stubs, ein JSON-Schema für `mod.json`,
                einen Beispielmod und diese Dokumentation. Es enthält keinen Spielquellcode.

                ## Inhalt

                - `api/` – Java-Stubs der Mod-Schnittstelle (`%s`)
                - `schema/mod.schema.json` – Schema für Mod-Manifeste
                - `examples/hello-mod/` – Beispielmod mit `mod.json` und Quelltext

                ## Beispielmod bauen

                Der Mod wird nur gegen die Stubs in `api/` übersetzt:

                ```
                javac -d build/hello-mod -cp <leeres-verzeichnis> \\
                  api/de/swfdtf/modsdk/ModEntry.java api/de/swfdtf/modsdk/ModContext.java \\
                  examples/hello-mod/src/de/swfdtf/modsdk/example/HelloMod.java
                ```

                ## Manifest

                Pflichtfelder laut `schema/mod.schema.json`: `id`, `version`, `entryClass`, `apiVersion`.
                """.formatted(title, gameVersion, API_VERSION, API_PACKAGE);
    }

    private static final String MOD_SCHEMA = """
            {
              "$schema": "https://json-schema.org/draft/2020-12/schema",
              "title": "KAGAYAKI Mod-Manifest",
              "type": "object",
              "required": ["id", "version", "entryClass", "apiVersion"],
              "properties": {
                "id": {"type": "string", "pattern": "^[a-z0-9][a-z0-9-]{1,63}$"},
                "version": {"type": "string"},
                "entryClass": {"type": "string", "pattern": "^[a-z][a-z0-9_]*(\\\\.[A-Za-z_][A-Za-z0-9_]*)+$"},
                "apiVersion": {"type": "string"},
                "gameVersion": {"type": "string"}
              },
              "additionalProperties": false
            }
            """;

    private static final String MOD_ENTRY = """
            package de.swfdtf.modsdk;

            /**
             * Einstiegspunkt eines Mods. Das Spiel ruft {@link #onLoad(ModContext)} genau einmal beim Laden auf.
             */
            public interface ModEntry {

                /**
                 * Wird beim Laden des Mods aufgerufen.
                 *
                 * @param context Schnittstelle zum Spiel
                 */
                void onLoad(ModContext context);
            }
            """;

    private static final String MOD_CONTEXT = """
            package de.swfdtf.modsdk;

            /**
             * Schnittstelle, die das Spiel dem Mod beim Laden übergibt.
             */
            public interface ModContext {

                /**
                 * Liefert den Titel des Spiels.
                 *
                 * @return Spieltitel
                 */
                String gameTitle();

                /**
                 * Liefert die Version des Spiels.
                 *
                 * @return Spielversion
                 */
                String gameVersion();

                /**
                 * Liefert die Version der Mod-Schnittstelle.
                 *
                 * @return API-Version
                 */
                String apiVersion();

                /**
                 * Schreibt eine Zeile in das Spielprotokoll.
                 *
                 * @param message Text
                 */
                void log(String message);
            }
            """;

    private static final String HELLO_MOD = """
            package de.swfdtf.modsdk.example;

            import de.swfdtf.modsdk.ModContext;
            import de.swfdtf.modsdk.ModEntry;

            /**
             * Beispielmod: meldet beim Laden Spielname und Version. Baut nur gegen die SDK-Stubs.
             */
            public final class HelloMod implements ModEntry {

                /** Erzeugt den Beispielmod. */
                public HelloMod() {
                    // Keine Zustände nötig.
                }

                @Override
                public void onLoad(ModContext context) {
                    context.log("hello-mod geladen fuer " + context.gameTitle() + " " + context.gameVersion());
                }
            }
            """;
}
