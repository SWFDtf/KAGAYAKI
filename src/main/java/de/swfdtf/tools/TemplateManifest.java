package de.swfdtf.tools;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Template-Manifest v2 ({@code template.vjava.json}, {@code #3022}): beschreibt eine Genre-Vorlage mit
 * Mindest-Engine-Version, benötigten DSL-Modulen, Input-Maps, Asset-Budgets und Bot-Profil. Instanzen entstehen
 * über {@link TemplateManifestValidator} (geprüft) oder direkt (z. B. für offizielle Vorlagen).
 *
 * @param schema           Schema-Kennung, immer {@link #SCHEMA_ID}
 * @param id               stabile Vorlagen-ID ({@code [a-z0-9_]+})
 * @param name             Anzeigename
 * @param engineMinVersion minimale Engine-Version (SemVer)
 * @param genre            Genre-Kennung (z. B. {@code "visual_novel"})
 * @param modules          benötigte DSL-Module (sortiert, z. B. {@code dialogue}, {@code grid})
 * @param inputMaps        Aktion → Tastenliste (sortiert)
 * @param assetBudgets     Asset-Budgets
 * @param bot              Bot-Profil für den Headless-Playthrough
 */
public record TemplateManifest(
        String schema,
        String id,
        String name,
        String engineMinVersion,
        String genre,
        List<String> modules,
        SortedMap<String, List<String>> inputMaps,
        AssetBudget assetBudgets,
        BotProfile bot
) {

    /** Dateiname des Manifests im Vorlagen-Wurzelverzeichnis. */
    public static final String FILE_NAME = "template.vjava.json";
    /** Schema-Kennung von Manifest v2. */
    public static final String SCHEMA_ID = "kagayaki.template/v2";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    /**
     * Asset-Budgets einer Vorlage (Bytes bzw. Dateianzahl).
     *
     * @param totalBytes   Obergrenze aller Assets
     * @param textureBytes Obergrenze für Bilddateien ({@code .png}, {@code .jpg})
     * @param audioBytes   Obergrenze für Audiodateien ({@code .wav}, {@code .ogg})
     * @param maxFiles     maximale Anzahl Asset-Dateien
     */
    public record AssetBudget(long totalBytes, long textureBytes, long audioBytes, int maxFiles) {
    }

    /**
     * Bot-Profil für {@link TemplateBotRunner}.
     *
     * @param seed  PRNG-Seed
     * @param ticks Anzahl simulierter Ticks
     */
    public record BotProfile(long seed, int ticks) {
    }

    /** Normalisiert Listen und Maps (sortiert, unveränderlich). */
    public TemplateManifest {
        Objects.requireNonNull(id, "id");
        modules = List.copyOf(new TreeSet<>(modules));
        SortedMap<String, List<String>> copy = new TreeMap<>();
        inputMaps.forEach((k, v) -> copy.put(k, List.copyOf(v)));
        inputMaps = Collections.unmodifiableSortedMap(copy);
        bot = bot != null ? bot : new BotProfile(3023L, 3000);
    }

    /**
     * Serialisiert das Manifest deterministisch als JSON.
     *
     * @return JSON-Text
     */
    public String toJson() {
        JsonObject root = new JsonObject();
        root.addProperty("schema", schema);
        root.addProperty("id", id);
        root.addProperty("name", name);
        root.addProperty("engineMinVersion", engineMinVersion);
        root.addProperty("genre", genre);
        JsonArray mods = new JsonArray();
        modules.forEach(mods::add);
        root.add("modules", mods);
        JsonObject inputs = new JsonObject();
        for (Map.Entry<String, List<String>> e : inputMaps.entrySet()) {
            JsonArray keys = new JsonArray();
            e.getValue().forEach(keys::add);
            inputs.add(e.getKey(), keys);
        }
        root.add("inputMaps", inputs);
        JsonObject budgets = new JsonObject();
        budgets.addProperty("totalBytes", assetBudgets.totalBytes());
        budgets.addProperty("textureBytes", assetBudgets.textureBytes());
        budgets.addProperty("audioBytes", assetBudgets.audioBytes());
        budgets.addProperty("maxFiles", assetBudgets.maxFiles());
        root.add("assetBudgets", budgets);
        JsonObject botJson = new JsonObject();
        botJson.addProperty("seed", bot.seed());
        botJson.addProperty("ticks", bot.ticks());
        root.add("bot", botJson);
        return GSON.toJson(root) + "\n";
    }

    /**
     * Schreibt das Manifest als {@link #FILE_NAME} in ein Vorlagenverzeichnis.
     *
     * @param templateDir Vorlagen-Wurzel
     * @return geschriebene Datei
     * @throws IOException bei Schreibfehlern
     */
    public Path writeTo(Path templateDir) throws IOException {
        Path file = templateDir.resolve(FILE_NAME);
        Files.writeString(file, toJson(), StandardCharsets.UTF_8);
        return file;
    }

    /**
     * Liefert die Aktionen, deren Name mit {@code prefix} beginnt (z. B. {@code "move_"}).
     *
     * @param prefix Präfix
     * @return passende Aktionen (sortiert)
     */
    public List<String> actionsWithPrefix(String prefix) {
        List<String> out = new ArrayList<>();
        for (String action : inputMaps.keySet()) {
            if (action.startsWith(prefix)) {
                out.add(action);
            }
        }
        return out;
    }
}
