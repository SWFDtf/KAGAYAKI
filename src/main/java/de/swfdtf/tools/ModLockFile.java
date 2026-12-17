package de.swfdtf.tools;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * Lock-Datei {@code mods.lock.json} für reproduzierbare Modpacks und Server ({@code #2842}).
 *
 * <p>Die Datei friert Mod-IDs, SemVer-Versionen, SHA-256-Prüfsummen und die topologische Ladereihenfolge ein.
 * Vor jeder Initialisierung prüft {@link #loadVerified(Collection, Map, Consumer)} alle Mod-JARs gegen die
 * Lock-Datei; fehlt eine Datei, ist eine Prüfsumme falsch oder liegt eine unbekannte JAR vor, wird mit
 * {@link HashMismatchException} abgebrochen, bevor auch nur eine Mod initialisiert wurde. Die Lock-Datei enthält
 * keine Dateipfade, daher gibt es keine Pfad-Traversal-Oberfläche. Zustandslos und thread-sicher.</p>
 */
public final class ModLockFile {

    /** Format-Version der Lock-Datei. */
    public static final int FORMAT = 1;

    private static final Pattern MOD_ID = Pattern.compile("[a-z][a-z0-9_.-]{0,63}");
    private static final Pattern SHA256_HEX = Pattern.compile("[0-9a-f]{64}");

    /**
     * Eingefrorene Mod in der Lock-Datei.
     *
     * @param id        Mod-ID (Kleinbuchstaben, Ziffern, {@code _.-})
     * @param version   SemVer-Version
     * @param sha256    SHA-256 der Mod-JAR in Kleinbuchstaben-Hex
     * @param loadOrder Position in der topologischen Ladereihenfolge (0 zuerst)
     */
    public record Entry(String id, String version, String sha256, int loadOrder) {

        /**
         * Validiert die Felder.
         */
        public Entry {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(version, "version");
            Objects.requireNonNull(sha256, "sha256");
            if (!MOD_ID.matcher(id).matches()) {
                throw new IllegalArgumentException("Ungültige Mod-ID: " + id);
            }
            SemVer.Version.parse(version);
            if (!SHA256_HEX.matcher(sha256).matches()) {
                throw new IllegalArgumentException("Ungültige SHA-256 für " + id);
            }
            if (loadOrder < 0) {
                throw new IllegalArgumentException("loadOrder negativ für " + id);
            }
        }
    }

    /** Wird geworfen, wenn eine Mod-JAR nicht exakt der Lock-Datei entspricht. */
    public static final class HashMismatchException extends IOException {

        private static final long serialVersionUID = 1L;

        /**
         * Erzeugt die Ausnahme.
         *
         * @param message Beschreibung der Abweichung
         */
        public HashMismatchException(String message) {
            super(message);
        }
    }

    private ModLockFile() {
    }

    /**
     * Erzeugt die Lock-Einträge aus den Mod-JARs und ihrer Abhängigkeitsliste.
     *
     * @param versions     Mod-ID zu SemVer-Version
     * @param dependencies Mod-ID zu Abhängigkeits-IDs (muss alle Mods in {@code versions} abdecken, darf leer sein)
     * @param jars         Mod-ID zu JAR-Pfad
     * @return Einträge in topologischer Ladereihenfolge (bei Gleichstand alphabetisch)
     * @throws IOException              wenn eine JAR nicht gelesen werden kann
     * @throws IllegalArgumentException bei fehlender JAR, fehlender Abhängigkeit oder Zyklus
     */
    public static List<Entry> lock(Map<String, String> versions, Map<String, List<String>> dependencies,
                                   Map<String, Path> jars) throws IOException {
        Map<String, Integer> indegree = new TreeMap<>();
        Map<String, List<String>> dependents = new HashMap<>();
        for (String id : versions.keySet()) {
            indegree.put(id, 0);
        }
        for (Map.Entry<String, String> mod : versions.entrySet()) {
            String id = mod.getKey();
            if (!jars.containsKey(id)) {
                throw new IllegalArgumentException("JAR fehlt für " + id);
            }
            for (String dep : dependencies.getOrDefault(id, List.of())) {
                if (!versions.containsKey(dep)) {
                    throw new IllegalArgumentException(id + " benötigt fehlende Mod " + dep);
                }
                indegree.merge(id, 1, Integer::sum);
                dependents.computeIfAbsent(dep, k -> new ArrayList<>()).add(id);
            }
        }
        PriorityQueue<String> ready = new PriorityQueue<>();
        indegree.forEach((id, degree) -> {
            if (degree == 0) {
                ready.add(id);
            }
        });
        List<Entry> result = new ArrayList<>();
        while (!ready.isEmpty()) {
            String id = ready.poll();
            result.add(new Entry(id, versions.get(id), sha256(jars.get(id)), result.size()));
            for (String next : dependents.getOrDefault(id, List.of())) {
                if (indegree.merge(next, -1, Integer::sum) == 0) {
                    ready.add(next);
                }
            }
        }
        if (result.size() != versions.size()) {
            throw new IllegalArgumentException("Zyklische Mod-Abhängigkeiten");
        }
        return result;
    }

    /**
     * Serialisiert die Lock-Datei als JSON.
     *
     * @param entries Einträge
     * @return JSON-Text mit Zeilenumbrüchen
     */
    public static String toJson(List<Entry> entries) {
        JsonObject root = new JsonObject();
        root.addProperty("format", FORMAT);
        JsonArray mods = new JsonArray();
        for (Entry entry : entries) {
            JsonObject mod = new JsonObject();
            mod.addProperty("id", entry.id());
            mod.addProperty("version", entry.version());
            mod.addProperty("sha256", entry.sha256());
            mod.addProperty("loadOrder", entry.loadOrder());
            mods.add(mod);
        }
        root.add("mods", mods);
        return new GsonBuilder().setPrettyPrinting().create().toJson(root) + "\n";
    }

    /**
     * Liest eine Lock-Datei und validiert jeden Eintrag.
     *
     * @param json JSON-Text
     * @return Einträge in Dateireihenfolge
     * @throws IllegalArgumentException bei falschem Format oder ungültigen Feldern
     */
    public static List<Entry> fromJson(String json) {
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        if (root.get("format").getAsInt() != FORMAT) {
            throw new IllegalArgumentException("Unbekanntes Lock-Format");
        }
        List<Entry> entries = new ArrayList<>();
        for (JsonElement element : root.getAsJsonArray("mods")) {
            JsonObject mod = element.getAsJsonObject();
            entries.add(new Entry(mod.get("id").getAsString(), mod.get("version").getAsString(),
                    mod.get("sha256").getAsString(), mod.get("loadOrder").getAsInt()));
        }
        return entries;
    }

    /**
     * Prüft alle Mods gegen die Lock-Datei, ohne etwas zu laden.
     *
     * @param lock Lock-Einträge
     * @param jars Mod-ID zu JAR-Pfad des aktuellen Modpacks
     * @throws HashMismatchException bei fehlender, unbekannter oder manipulierter Mod-JAR
     * @throws IOException           wenn eine JAR nicht gelesen werden kann
     */
    public static void verify(Collection<Entry> lock, Map<String, Path> jars) throws IOException {
        Map<String, Entry> expected = new LinkedHashMap<>();
        for (Entry entry : lock) {
            expected.put(entry.id(), entry);
        }
        for (String id : new TreeSet<>(jars.keySet())) {
            if (!expected.containsKey(id)) {
                throw new HashMismatchException("Mod nicht in Lock-Datei: " + id);
            }
        }
        for (Entry entry : lock) {
            Path jar = jars.get(entry.id());
            if (jar == null) {
                throw new HashMismatchException("Mod fehlt: " + entry.id());
            }
            String actual = sha256(jar);
            if (!actual.equals(entry.sha256())) {
                throw new HashMismatchException("Hash-Mismatch für " + entry.id() + " " + entry.version()
                        + ": erwartet " + entry.sha256() + ", erhalten " + actual);
            }
        }
    }

    /**
     * Prüft das komplette Modpack und initialisiert erst danach alle Mods in Ladereihenfolge.
     *
     * @param lock        Lock-Einträge
     * @param jars        Mod-ID zu JAR-Pfad
     * @param initializer Initialisierer je Mod, in {@code loadOrder}-Reihenfolge
     * @throws HashMismatchException bei Abweichung; in diesem Fall wurde nichts initialisiert
     * @throws IOException           bei Lesefehlern
     */
    public static void loadVerified(Collection<Entry> lock, Map<String, Path> jars, Consumer<Entry> initializer)
            throws IOException {
        verify(lock, jars);
        List<Entry> ordered = new ArrayList<>(lock);
        ordered.sort(Comparator.comparingInt(Entry::loadOrder));
        for (Entry entry : ordered) {
            initializer.accept(entry);
        }
    }

    private static String sha256(Path jar) throws IOException {
        if (!Files.isRegularFile(jar)) {
            throw new IOException("Mod-JAR fehlt: " + jar.getFileName());
        }
        return CycloneDxSbomGenerator.sha256(jar);
    }
}
