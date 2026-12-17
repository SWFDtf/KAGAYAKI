package de.swfdtf.tools;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import de.swfdtf.assets.AssetImportPipeline;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.regex.Pattern;

/**
 * Key-Value-Tags für Assets mit manueller Zuweisung, Batch-Zuweisung und Auto-Tag-Regeln, persistiert in
 * {@code .kagayaki/asset-tags.json} ({@code #1251}).
 *
 * <p>Regeln haben die Form {@code Glob -> key:value}; {@code *} und {@code ?} überschreiten kein {@code /},
 * {@code **} beliebig viele Verzeichnisse, Groß-/Kleinschreibung zählt. Regeln wirken in Reihenfolge ihrer
 * Anlage (spätere gewinnen), manuelle Tags schlagen Regel-Tags. Die Datei ist sortiert und ohne Zeitstempel,
 * gleiche Eingaben ergeben also gleiche Bytes. Nicht thread-sicher.</p>
 */
public final class AssetTagStore {

    /** Projektrelativer Ablageort. */
    public static final String RELATIVE_PATH = ".kagayaki/asset-tags.json";
    private static final long MAX_BYTES = 16L * 1024 * 1024;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    /**
     * Eine Auto-Tag-Regel.
     *
     * @param glob  projektrelatives Muster
     * @param key   Tag-Schlüssel
     * @param value Tag-Wert
     */
    public record Rule(String glob, String key, String value) {

        /**
         * Prüft die Bestandteile.
         *
         * @param glob  Muster
         * @param key   Schlüssel
         * @param value Wert
         */
        public Rule {
            requirePath(glob);
            requireTag(key, value);
        }

        /**
         * Liest die Textform {@code assets/bg/night_*.png -> time:night}.
         *
         * @param text Regeltext
         * @return Regel
         * @throws IllegalArgumentException bei falscher Form
         */
        public static Rule parse(String text) {
            int arrow = text.indexOf("->");
            int colon = arrow < 0 ? -1 : text.indexOf(':', arrow + 2);
            if (colon < 0) {
                throw new IllegalArgumentException("Erwartet 'Muster -> key:value': " + text);
            }
            return new Rule(text.substring(0, arrow).strip(), text.substring(arrow + 2, colon).strip(),
                    text.substring(colon + 1).strip());
        }
    }

    private final Path file;
    private final List<Rule> rules = new ArrayList<>();
    private final List<Pattern> patterns = new ArrayList<>();
    private final SortedMap<String, SortedMap<String, String>> automatic = new TreeMap<>();
    private final SortedMap<String, SortedMap<String, String>> manual = new TreeMap<>();

    private AssetTagStore(Path file) {
        this.file = file;
    }

    /**
     * Öffnet den Tag-Speicher eines Projekts.
     *
     * @param projectRoot Projektverzeichnis
     * @return Speicher (leer, wenn die Datei fehlt)
     * @throws IOException bei zu großer oder ungültiger Datei
     */
    public static AssetTagStore open(Path projectRoot) throws IOException {
        AssetTagStore store = new AssetTagStore(projectRoot.resolve(RELATIVE_PATH));
        if (!Files.exists(store.file)) {
            return store;
        }
        if (Files.size(store.file) > MAX_BYTES) {
            throw new IOException("Tag-Datei größer als " + MAX_BYTES + " Bytes");
        }
        try {
            JsonObject root = JsonParser.parseString(Files.readString(store.file, StandardCharsets.UTF_8))
                    .getAsJsonObject();
            for (JsonElement element : root.getAsJsonArray("rules")) {
                JsonObject rule = element.getAsJsonObject();
                store.addRule(new Rule(rule.get("glob").getAsString(), rule.get("key").getAsString(),
                        rule.get("value").getAsString()));
            }
            read(root.getAsJsonObject("automatic"), store.automatic);
            read(root.getAsJsonObject("manual"), store.manual);
        } catch (JsonParseException | IllegalStateException | ClassCastException | NullPointerException
                | IllegalArgumentException | UnsupportedOperationException e) {
            throw new IOException("Ungültige Tag-Datei " + store.file + ": " + e.getMessage(), e);
        }
        return store;
    }

    private static void read(JsonObject object, Map<String, SortedMap<String, String>> into) {
        for (Map.Entry<String, JsonElement> asset : object.entrySet()) {
            for (Map.Entry<String, JsonElement> tag : asset.getValue().getAsJsonObject().entrySet()) {
                requireTag(tag.getKey(), tag.getValue().getAsString());
                into.computeIfAbsent(requirePath(asset.getKey()), k -> new TreeMap<>())
                        .put(tag.getKey(), tag.getValue().getAsString());
            }
        }
    }

    /**
     * Ergänzt eine Regel; sie wirkt ab dem nächsten Import.
     *
     * @param rule Regel
     */
    public void addRule(Rule rule) {
        patterns.add(compile(rule.glob()));
        rules.add(rule);
    }

    /**
     * Liefert die Regeln.
     *
     * @return unveränderliche Sicht
     */
    public List<Rule> rules() {
        return Collections.unmodifiableList(rules);
    }

    /**
     * Wendet die Regeln auf importierte Assets an und speichert.
     *
     * @param paths projektrelative Pfade
     * @return Zahl der Assets, die mindestens ein Regel-Tag erhielten
     * @throws IOException bei Schreibfehlern
     */
    public int onImport(Collection<String> paths) throws IOException {
        int tagged = 0;
        for (String raw : paths) {
            String path = requirePath(raw);
            SortedMap<String, String> tags = new TreeMap<>();
            for (int i = 0; i < rules.size(); i++) {
                if (patterns.get(i).matcher(path).matches()) {
                    tags.put(rules.get(i).key(), rules.get(i).value());
                }
            }
            if (tags.isEmpty()) {
                automatic.remove(path);
            } else {
                automatic.put(path, tags);
                tagged++;
            }
        }
        save();
        return tagged;
    }

    /**
     * Lässt die Regeln bei jedem Import der Pipeline automatisch laufen.
     *
     * @param pipeline Importpipeline
     */
    public void attach(AssetImportPipeline pipeline) {
        pipeline.addImportListener(paths -> {
            try {
                onImport(paths);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
    }

    /**
     * Weist mehreren Assets manuell ein Tag zu (Batch).
     *
     * @param paths projektrelative Pfade
     * @param key   Schlüssel
     * @param value Wert
     * @throws IOException bei Schreibfehlern
     */
    public void assign(Collection<String> paths, String key, String value) throws IOException {
        requireTag(key, value);
        List<String> checked = paths.stream().map(AssetTagStore::requirePath).toList();
        checked.forEach(path -> manual.computeIfAbsent(path, k -> new TreeMap<>()).put(key, value));
        save();
    }

    /**
     * Entfernt ein Tag (manuell und aus Regeln) von mehreren Assets; ein erneuter Import setzt Regel-Tags wieder.
     *
     * @param paths projektrelative Pfade
     * @param key   Schlüssel
     * @throws IOException bei Schreibfehlern
     */
    public void remove(Collection<String> paths, String key) throws IOException {
        Objects.requireNonNull(key, "key");
        for (String path : paths) {
            for (Map<String, SortedMap<String, String>> map : List.of(manual, automatic)) {
                SortedMap<String, String> tags = map.get(path);
                if (tags != null && tags.remove(key) != null && tags.isEmpty()) {
                    map.remove(path);
                }
            }
        }
        save();
    }

    /**
     * Liefert die wirksamen Tags eines Assets.
     *
     * @param path projektrelativer Pfad
     * @return Schlüssel → Wert
     */
    public SortedMap<String, String> tags(String path) {
        SortedMap<String, String> out = new TreeMap<>(automatic.getOrDefault(path, new TreeMap<>()));
        out.putAll(manual.getOrDefault(path, new TreeMap<>()));
        return out;
    }

    /**
     * Sucht Assets mit einem Tag.
     *
     * @param key   Schlüssel
     * @param value Wert
     * @return sortierte Pfade
     */
    public List<String> find(String key, String value) {
        SortedMap<String, String> all = new TreeMap<>();
        automatic.keySet().forEach(path -> all.put(path, ""));
        manual.keySet().forEach(path -> all.put(path, ""));
        return all.keySet().stream().filter(path -> value.equals(tags(path).get(key))).toList();
    }

    private void save() throws IOException {
        JsonObject root = new JsonObject();
        root.addProperty("version", 1);
        JsonArray array = new JsonArray();
        rules.forEach(rule -> array.add(GSON.toJsonTree(rule)));
        root.add("rules", array);
        root.add("automatic", GSON.toJsonTree(automatic));
        root.add("manual", GSON.toJsonTree(manual));
        Files.createDirectories(file.getParent());
        Path temp = Files.createTempFile(file.getParent(), "asset-tags", ".tmp");
        Files.writeString(temp, GSON.toJson(root) + "\n", StandardCharsets.UTF_8);
        try {
            Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static String requirePath(String path) {
        if (path == null || path.isEmpty() || path.startsWith("/") || path.contains("\\") || path.contains(":")
                || List.of(path.split("/")).contains("..")) {
            throw new IllegalArgumentException("Kein projektrelativer Pfad: " + path);
        }
        return path;
    }

    private static void requireTag(String key, String value) {
        if (key == null || value == null || key.isBlank() || value.isBlank() || key.contains(":")) {
            throw new IllegalArgumentException("Ungültiges Tag: " + key + ":" + value);
        }
    }

    private static Pattern compile(String glob) {
        StringBuilder regex = new StringBuilder();
        for (int i = 0; i < glob.length(); i++) {
            if (glob.startsWith("**/", i)) {
                regex.append("(?:[^/]*/)*");
                i += 2;
            } else if (glob.startsWith("**", i)) {
                regex.append(".*");
                i++;
            } else if (glob.charAt(i) == '*') {
                regex.append("[^/]*");
            } else if (glob.charAt(i) == '?') {
                regex.append("[^/]");
            } else {
                regex.append(Pattern.quote(String.valueOf(glob.charAt(i))));
            }
        }
        return Pattern.compile(regex.toString());
    }
}
