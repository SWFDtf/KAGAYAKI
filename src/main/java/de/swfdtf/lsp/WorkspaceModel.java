package de.swfdtf.lsp;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Projektmodell und Modulauflösung ({@code #5245}). Liest {@code kagayaki.project} (JSON):
 *
 * <pre>{"name": "spiel", "sourceRoots": ["src"], "dependencies": ["../lib"], "assetDirs": ["assets"]}</pre>
 *
 * <p>Abhängigkeiten sind Verzeichnisse mit eigener {@code kagayaki.project}. Fehlende Schlüssel bedeuten
 * {@code sourceRoots = ["."]} und leere Listen. {@link #reload()} liest alles neu, lädt Quellen in die
 * {@link AnalysisDatabase} und entfernt nicht mehr enthaltene — ohne Neustart. Geöffnete Dokumente bleiben
 * unangetastet.</p>
 */
public final class WorkspaceModel {

    /** Name der Projektdatei. */
    public static final String FILE_NAME = "kagayaki.project";

    private final Path root;
    private final AnalysisDatabase db;
    private final Predicate<String> isOpen;
    private Set<String> sources = new LinkedHashSet<>();
    private final List<Path> sourceRoots = new ArrayList<>();
    private final List<Path> dependencies = new ArrayList<>();
    private final List<Path> assets = new ArrayList<>();
    private final List<String> problems = new ArrayList<>();
    private String fingerprint = "";

    /**
     * Erzeugt das Modell und lädt es sofort.
     *
     * @param root   Projektverzeichnis mit {@code kagayaki.project}
     * @param db     Analyse-Datenbank
     * @param isOpen liefert {@code true} für im Editor geöffnete Datei-URIs
     */
    public WorkspaceModel(Path root, AnalysisDatabase db, Predicate<String> isOpen) {
        this.root = root.toAbsolutePath().normalize();
        this.db = db;
        this.isOpen = isOpen;
        reload();
    }

    /**
     * Liest Projektdateien, Quellen und Assets neu.
     *
     * @return {@code true}, wenn sich Projektkonfiguration oder Dateimenge geändert haben
     */
    public synchronized boolean reload() {
        List<Path> roots = new ArrayList<>();
        List<Path> deps = new ArrayList<>();
        List<Path> assetDirs = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        StringBuilder config = new StringBuilder();
        if (!readProject(root, new LinkedHashSet<>(), roots, deps, assetDirs, errors, config)) {
            problems.clear();
            problems.addAll(errors);
            return false;
        }
        Set<String> next = new LinkedHashSet<>();
        for (Path dir : roots) {
            for (Path file : walk(dir, ".vjava", errors)) {
                String uri = file.toUri().toString();
                next.add(uri);
                if (!isOpen.test(uri)) {
                    try {
                        db.setFileText(uri, Files.readString(file, StandardCharsets.UTF_8));
                    } catch (IOException e) {
                        errors.add("Nicht lesbar: " + file);
                    }
                }
            }
        }
        for (String old : sources) {
            if (!next.contains(old) && !isOpen.test(old)) {
                db.removeFile(old);
            }
        }
        List<Path> found = new ArrayList<>();
        assetDirs.forEach(dir -> found.addAll(walk(dir, "", errors)));
        String print = config + "|" + next + "|" + found;
        boolean changed = !print.equals(fingerprint);
        fingerprint = print;
        sources = next;
        replace(sourceRoots, roots);
        replace(dependencies, deps);
        replace(assets, found);
        replace(problems, errors);
        return changed;
    }

    /**
     * Liefert das Projektverzeichnis.
     *
     * @return Projektverzeichnis
     */
    public Path root() {
        return root;
    }

    /**
     * Liefert die Quellwurzeln.
     *
     * @return Quellwurzeln inklusive Abhängigkeiten
     */
    public synchronized List<Path> sourceRoots() {
        return List.copyOf(sourceRoots);
    }

    /**
     * Liefert die Abhängigkeiten.
     *
     * @return aufgelöste Abhängigkeitsverzeichnisse
     */
    public synchronized List<Path> dependencies() {
        return List.copyOf(dependencies);
    }

    /**
     * Liefert die Assets.
     *
     * @return Asset-Dateien
     */
    public synchronized List<Path> assets() {
        return List.copyOf(assets);
    }

    /**
     * Liefert die Probleme.
     *
     * @return Lade- und Formatfehler
     */
    public synchronized List<String> problems() {
        return List.copyOf(problems);
    }

    /**
     * Analysegraph: Modulname → definierende Datei.
     *
     * @return Module der Projektquellen
     */
    public synchronized Map<String, String> modules() {
        Map<String, String> out = new TreeMap<>();
        for (String uri : sources) {
            AnalysisDatabase.ParsedFile p = db.parse(uri);
            if (p.unit() != null) {
                out.putIfAbsent(p.unit().name(), uri);
            }
        }
        return out;
    }

    /**
     * Analysegraph: Modul → importierte Module.
     *
     * @return Importkanten
     */
    public synchronized Map<String, Set<String>> importGraph() {
        Map<String, Set<String>> out = new LinkedHashMap<>();
        modules().forEach((module, uri) ->
                out.put(module, new TreeSet<>(db.moduleInterface(uri).imports())));
        return out;
    }

    /**
     * Liefert Importe ohne passendes Modul.
     *
     * @return Modulnamen
     */
    public synchronized Set<String> unresolvedImports() {
        Set<String> out = new TreeSet<>();
        importGraph().values().forEach(out::addAll);
        out.removeAll(modules().keySet());
        return out;
    }

    private static <T> void replace(List<T> target, List<T> values) {
        target.clear();
        target.addAll(values);
    }

    private boolean readProject(Path dir, Set<Path> visited, List<Path> roots, List<Path> deps, List<Path> assetDirs,
                                List<String> errors, StringBuilder config) {
        if (!visited.add(dir)) {
            return true;
        }
        Path file = dir.resolve(FILE_NAME);
        JsonObject json;
        try {
            String text = Files.readString(file, StandardCharsets.UTF_8);
            config.append(file).append(text);
            json = JsonParser.parseString(text).getAsJsonObject();
            for (String p : strings(json, "sourceRoots", List.of("."))) {
                roots.add(dir.resolve(p).normalize());
            }
            for (String p : strings(json, "assetDirs", List.of())) {
                assetDirs.add(dir.resolve(p).normalize());
            }
            for (String p : strings(json, "dependencies", List.of())) {
                Path dep = dir.resolve(p).normalize();
                deps.add(dep);
                readProject(dep, visited, roots, deps, assetDirs, errors, config);
            }
            return true;
        } catch (IOException | RuntimeException e) {
            errors.add("Ungültige oder fehlende Projektdatei " + file + ": " + e.getMessage());
            return false;
        }
    }

    private static List<String> strings(JsonObject json, String key, List<String> fallback) {
        if (!json.has(key)) {
            return fallback;
        }
        List<String> out = new ArrayList<>();
        for (JsonElement e : json.getAsJsonArray(key)) {
            out.add(e.getAsString());
        }
        return out;
    }

    private static List<Path> walk(Path dir, String suffix, List<String> errors) {
        if (!Files.isDirectory(dir)) {
            errors.add("Verzeichnis fehlt: " + dir);
            return List.of();
        }
        try (Stream<Path> files = Files.walk(dir)) {
            return files.filter(p -> Files.isRegularFile(p) && p.toString().endsWith(suffix)).sorted().toList();
        } catch (IOException e) {
            errors.add("Nicht lesbar: " + dir);
            return List.of();
        }
    }
}
