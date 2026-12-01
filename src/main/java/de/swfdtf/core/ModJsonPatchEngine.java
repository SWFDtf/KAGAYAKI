package de.swfdtf.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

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
 * Strukturelle JSON-Patch-Hooks für Mods ({@code #2840}): Mods erweitern Daten-JSONs (Dialogknoten, Item-Tabellen,
 * UI-Styles) über {@code *.vpatch.json}-Dateien, statt ganze Dateien zu überschreiben.
 *
 * <p>Format einer Patch-Datei:</p>
 * <pre>
 * { "target": "data/items.json",
 *   "patch": [ { "op": "add", "path": "/potion/heal", "value": 50 } ] }      RFC 6902 (JSON Patch)
 * { "target": "data/items.json", "merge": { "sword": { "damage": 12 } } }   RFC 7386 (JSON Merge Patch)
 * </pre>
 *
 * <p>Unterstützt alle RFC-6902-Operationen ({@code add}, {@code remove}, {@code replace}, {@code move},
 * {@code copy}, {@code test}) mit JSON-Pointern nach RFC 6901 (inkl. {@code ~0}/{@code ~1} und {@code -} für
 * Array-Anhang). Jeder Patch ist atomar: Schlägt eine Operation fehl, bleibt das Dokument für diesen Mod
 * unverändert. Konflikte entstehen nur, wenn zwei verschiedene Mods denselben Pfad oder einen Vorfahren/Nachfahren
 * davon berühren; sie werden gemeldet (Reihenfolge der Mods entscheidet, letzter gewinnt).</p>
 */
public final class ModJsonPatchEngine {

    /** Dateiendung von Mod-Patches. */
    public static final String PATCH_SUFFIX = ".vpatch.json";

    private ModJsonPatchEngine() {
    }

    /**
     * Ein Patch eines Mods für eine Zieldatei.
     *
     * @param modId      Mod-Kennung
     * @param target     Ziel-Datei (relativer Pfad, z. B. {@code items.json})
     * @param operations RFC-6902-Operationen oder {@code null}
     * @param merge      RFC-7386-Merge-Dokument oder {@code null}
     */
    public record ModPatch(String modId, String target, JsonArray operations, JsonElement merge) {

        /**
         * Validiert den Patch.
         *
         * @param modId      Mod-Kennung
         * @param target     Ziel-Datei
         * @param operations RFC-6902-Operationen
         * @param merge      Merge-Dokument
         */
        public ModPatch {
            Objects.requireNonNull(modId, "modId");
            Objects.requireNonNull(target, "target");
            if ((operations == null) == (merge == null)) {
                throw new IllegalArgumentException("Patch von '" + modId + "' braucht genau eines von "
                        + "'patch' (RFC 6902) oder 'merge' (RFC 7386)");
            }
        }

        /**
         * Liest einen Patch aus seiner JSON-Darstellung.
         *
         * @param modId Mod-Kennung
         * @param json  Inhalt einer {@code *.vpatch.json}
         * @return Patch
         * @throws IllegalArgumentException bei ungültigem Format
         */
        public static ModPatch parse(String modId, String json) {
            try {
                JsonObject root = JsonParser.parseString(json).getAsJsonObject();
                if (!root.has("target")) {
                    throw new IllegalArgumentException("Patch von '" + modId + "' ohne 'target'");
                }
                JsonArray ops = root.has("patch") ? root.getAsJsonArray("patch") : null;
                JsonElement merge = root.has("merge") ? root.get("merge") : null;
                return new ModPatch(modId, root.get("target").getAsString(), ops, merge);
            } catch (IllegalStateException | JsonParseException | ClassCastException ex) {
                throw new IllegalArgumentException("Ungültiger Patch von '" + modId + "': " + ex.getMessage(), ex);
            }
        }

        /**
         * Liefert alle vom Patch berührten JSON-Pointer.
         *
         * @return Pfade
         */
        public List<String> touchedPaths() {
            List<String> paths = new ArrayList<>();
            if (operations != null) {
                for (JsonElement op : operations) {
                    JsonObject o = op.getAsJsonObject();
                    if (!"test".equals(o.get("op").getAsString())) {
                        paths.add(o.get("path").getAsString());
                        if ("move".equals(o.get("op").getAsString())) {
                            paths.add(o.get("from").getAsString());
                        }
                    }
                }
            } else {
                collectMergePaths(merge, "", paths);
            }
            return paths;
        }
    }

    /**
     * Konflikt zweier Mods auf überlappenden Pfaden.
     *
     * @param target    Ziel-Datei
     * @param path      Pfad des späteren Mods
     * @param firstMod  früherer Mod
     * @param secondMod späterer Mod (gewinnt)
     */
    public record Conflict(String target, String path, String firstMod, String secondMod) {
    }

    /**
     * Ergebnis der Anwendung aller Patches einer Zieldatei.
     *
     * @param document    gepatchtes Dokument
     * @param appliedMods erfolgreich angewandte Mods in Reihenfolge
     * @param conflicts   erkannte Konflikte
     * @param failures    fehlgeschlagene Patches (Mod: Grund), deren Änderungen verworfen wurden
     */
    public record Result(JsonElement document, List<String> appliedMods, List<Conflict> conflicts,
                         List<String> failures) {

        /**
         * Kopiert die Listen.
         *
         * @param document    Dokument
         * @param appliedMods angewandte Mods
         * @param conflicts   Konflikte
         * @param failures    Fehlschläge
         */
        public Result {
            appliedMods = List.copyOf(appliedMods);
            conflicts = List.copyOf(conflicts);
            failures = List.copyOf(failures);
        }
    }

    /**
     * Lädt alle Patches unterhalb von {@code modsRoot/<modId>/**}{@value #PATCH_SUFFIX}; Mods in alphabetischer
     * Reihenfolge, innerhalb eines Mods nach Dateipfad.
     *
     * @param modsRoot Wurzel der Mod-Verzeichnisse
     * @return Patches
     * @throws IOException wenn Dateien nicht lesbar sind
     */
    public static List<ModPatch> loadModPatches(Path modsRoot) throws IOException {
        List<ModPatch> result = new ArrayList<>();
        List<Path> mods;
        try (Stream<Path> stream = Files.list(modsRoot)) {
            mods = stream.filter(Files::isDirectory).sorted().toList();
        }
        for (Path mod : mods) {
            List<Path> files;
            try (Stream<Path> walk = Files.walk(mod)) {
                files = walk.filter(p -> p.getFileName().toString().endsWith(PATCH_SUFFIX)).sorted().toList();
            }
            for (Path file : files) {
                result.add(ModPatch.parse(mod.getFileName().toString(),
                        Files.readString(file, StandardCharsets.UTF_8)));
            }
        }
        return result;
    }

    /**
     * Wendet alle Patches für {@code target} der Reihe nach auf eine Kopie von {@code base} an.
     *
     * @param base    Ausgangsdokument (bleibt unverändert)
     * @param target  Ziel-Datei; Patches anderer Ziele werden ignoriert
     * @param patches Patches aller Mods
     * @return Ergebnis mit Dokument, Konflikten und Fehlschlägen
     */
    public static Result apply(JsonElement base, String target, List<ModPatch> patches) {
        JsonElement document = base.deepCopy();
        List<String> applied = new ArrayList<>();
        List<Conflict> conflicts = new ArrayList<>();
        List<String> failures = new ArrayList<>();
        Map<String, String> owners = new LinkedHashMap<>();
        for (ModPatch patch : patches) {
            if (!patch.target().equals(target)) {
                continue;
            }
            JsonElement next;
            try {
                next = patch.operations() != null
                        ? applyJsonPatch(document, patch.operations())
                        : applyMergePatch(document, patch.merge());
            } catch (IllegalArgumentException | IllegalStateException | ClassCastException ex) {
                failures.add(patch.modId() + ": " + ex.getMessage());
                continue;
            }
            for (String path : patch.touchedPaths()) {
                for (Map.Entry<String, String> owner : owners.entrySet()) {
                    if (!owner.getValue().equals(patch.modId()) && overlaps(owner.getKey(), path)) {
                        conflicts.add(new Conflict(target, path, owner.getValue(), patch.modId()));
                    }
                }
            }
            for (String path : patch.touchedPaths()) {
                owners.put(path, patch.modId());
            }
            document = next;
            applied.add(patch.modId());
        }
        return new Result(document, applied, conflicts, failures);
    }

    /**
     * Wendet einen RFC-6902-JSON-Patch atomar an.
     *
     * @param document   Ausgangsdokument (bleibt unverändert)
     * @param operations Operationen
     * @return neues Dokument
     * @throws IllegalArgumentException wenn eine Operation ungültig ist, ein Pfad fehlt oder {@code test}
     *                                  fehlschlägt
     */
    public static JsonElement applyJsonPatch(JsonElement document, JsonArray operations) {
        JsonElement doc = document.deepCopy();
        for (JsonElement element : operations) {
            JsonObject op = element.getAsJsonObject();
            String kind = op.get("op").getAsString();
            String path = op.get("path").getAsString();
            switch (kind) {
                case "add" -> doc = add(doc, path, requireValue(op));
                case "remove" -> doc = remove(doc, path);
                case "replace" -> {
                    get(doc, path);
                    doc = add(remove(doc, path), path, requireValue(op));
                }
                case "move" -> {
                    String from = op.get("from").getAsString();
                    if (path.startsWith(from + "/")) {
                        throw new IllegalArgumentException("move in eigenen Nachfahren: " + from + " → " + path);
                    }
                    JsonElement value = get(doc, from).deepCopy();
                    doc = add(remove(doc, from), path, value);
                }
                case "copy" -> doc = add(doc, path, get(doc, op.get("from").getAsString()).deepCopy());
                case "test" -> {
                    if (!get(doc, path).equals(requireValue(op))) {
                        throw new IllegalArgumentException("test fehlgeschlagen an " + path);
                    }
                }
                default -> throw new IllegalArgumentException("Unbekannte Operation: " + kind);
            }
        }
        return doc;
    }

    /**
     * Wendet einen RFC-7386-JSON-Merge-Patch an ({@code null} löscht Schlüssel, Objekte werden rekursiv
     * gemischt, alles andere ersetzt).
     *
     * @param target Ausgangsdokument (bleibt unverändert)
     * @param patch  Merge-Dokument
     * @return neues Dokument
     */
    public static JsonElement applyMergePatch(JsonElement target, JsonElement patch) {
        if (!patch.isJsonObject()) {
            return patch.deepCopy();
        }
        JsonObject result = target != null && target.isJsonObject()
                ? target.getAsJsonObject().deepCopy() : new JsonObject();
        for (Map.Entry<String, JsonElement> entry : patch.getAsJsonObject().entrySet()) {
            if (entry.getValue().isJsonNull()) {
                result.remove(entry.getKey());
            } else {
                result.add(entry.getKey(), applyMergePatch(result.get(entry.getKey()), entry.getValue()));
            }
        }
        return result;
    }

    /**
     * Liest den Wert an einem JSON-Pointer (RFC 6901).
     *
     * @param document Dokument
     * @param pointer  Pointer, z. B. {@code /potion/heal}
     * @return Wert
     * @throws IllegalArgumentException wenn der Pfad nicht existiert
     */
    public static JsonElement get(JsonElement document, String pointer) {
        JsonElement current = document;
        for (String token : tokens(pointer)) {
            if (current.isJsonObject() && current.getAsJsonObject().has(token)) {
                current = current.getAsJsonObject().get(token);
            } else if (current.isJsonArray()) {
                current = current.getAsJsonArray().get(arrayIndex(token, current.getAsJsonArray().size() - 1));
            } else {
                throw new IllegalArgumentException("Pfad existiert nicht: " + pointer);
            }
        }
        return current;
    }

    private static JsonElement add(JsonElement doc, String pointer, JsonElement value) {
        List<String> tokens = tokens(pointer);
        if (tokens.isEmpty()) {
            return value.deepCopy();
        }
        JsonElement parent = get(doc, parentPointer(pointer));
        String last = tokens.get(tokens.size() - 1);
        if (parent.isJsonObject()) {
            parent.getAsJsonObject().add(last, value.deepCopy());
        } else if (parent.isJsonArray()) {
            JsonArray array = parent.getAsJsonArray();
            int index = "-".equals(last) ? array.size() : arrayIndex(last, array.size());
            array.asList().add(index, value.deepCopy());
        } else {
            throw new IllegalArgumentException("Elternelement ist kein Container: " + pointer);
        }
        return doc;
    }

    private static JsonElement remove(JsonElement doc, String pointer) {
        List<String> tokens = tokens(pointer);
        if (tokens.isEmpty()) {
            return JsonNull.INSTANCE;
        }
        JsonElement parent = get(doc, parentPointer(pointer));
        String last = tokens.get(tokens.size() - 1);
        if (parent.isJsonObject() && parent.getAsJsonObject().has(last)) {
            parent.getAsJsonObject().remove(last);
        } else if (parent.isJsonArray()) {
            parent.getAsJsonArray().remove(arrayIndex(last, parent.getAsJsonArray().size() - 1));
        } else {
            throw new IllegalArgumentException("Pfad existiert nicht: " + pointer);
        }
        return doc;
    }

    private static JsonElement requireValue(JsonObject op) {
        if (!op.has("value")) {
            throw new IllegalArgumentException("Operation ohne 'value': " + op);
        }
        return op.get("value");
    }

    private static int arrayIndex(String token, int max) {
        if (!token.matches("0|[1-9][0-9]*")) {
            throw new IllegalArgumentException("Ungültiger Array-Index: " + token);
        }
        int index = Integer.parseInt(token);
        if (index > max) {
            throw new IllegalArgumentException("Array-Index außerhalb: " + token);
        }
        return index;
    }

    private static String parentPointer(String pointer) {
        return pointer.substring(0, pointer.lastIndexOf('/'));
    }

    private static List<String> tokens(String pointer) {
        if (pointer.isEmpty()) {
            return List.of();
        }
        if (pointer.charAt(0) != '/') {
            throw new IllegalArgumentException("JSON-Pointer muss mit '/' beginnen: " + pointer);
        }
        List<String> tokens = new ArrayList<>();
        for (String raw : pointer.substring(1).split("/", -1)) {
            tokens.add(raw.replace("~1", "/").replace("~0", "~"));
        }
        return tokens;
    }

    private static boolean overlaps(String a, String b) {
        return a.equals(b) || a.startsWith(b + "/") || b.startsWith(a + "/") || a.isEmpty() || b.isEmpty();
    }

    private static void collectMergePaths(JsonElement merge, String prefix, List<String> out) {
        if (!merge.isJsonObject()) {
            out.add(prefix);
            return;
        }
        for (Map.Entry<String, JsonElement> entry : merge.getAsJsonObject().entrySet()) {
            String escaped = entry.getKey().replace("~", "~0").replace("/", "~1");
            JsonElement value = entry.getValue();
            if (value.isJsonObject() && !value.getAsJsonObject().isEmpty()) {
                collectMergePaths(value, prefix + "/" + escaped, out);
            } else {
                out.add(prefix + "/" + escaped);
            }
        }
    }
}
