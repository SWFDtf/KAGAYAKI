package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Auflösung in Multi-Root-Arbeitsbereichen ({@code #5321}): Ein Projekt ({@code kagayaki.project}) sieht die eigenen
 * Symbole und die seiner Bibliotheken ({@code dependencies}, transitiv), aber nicht die fremder Projekte. Dateien
 * außerhalb jedes Projekts bleiben für alle sichtbar. Die Dateien lädt {@link WorkspaceModel}.
 */
final class MultiRootResolver {

    private MultiRootResolver() {
    }

    /**
     * Liefert das Projektverzeichnis einer Datei.
     *
     * @param uri Datei-URI
     * @return nächstes Elternverzeichnis mit {@code kagayaki.project}
     */
    static Optional<Path> projectOf(String uri) {
        Path file;
        try {
            file = Path.of(URI.create(uri)).normalize();
        } catch (RuntimeException e) {
            return Optional.empty();
        }
        for (Path dir = file.getParent(); dir != null; dir = dir.getParent()) {
            if (Files.isRegularFile(dir.resolve(WorkspaceModel.FILE_NAME))) {
                return Optional.of(dir);
            }
        }
        return Optional.empty();
    }

    /**
     * Liefert ein Projekt samt transitiver Bibliotheken.
     *
     * @param project Projektverzeichnis
     * @return sichtbare Projektverzeichnisse, das eigene zuerst
     */
    static Set<Path> visibleProjects(Path project) {
        Set<Path> out = new LinkedHashSet<>();
        List<Path> open = new ArrayList<>(List.of(project));
        while (!open.isEmpty()) {
            Path dir = open.remove(0);
            if (!out.add(dir)) {
                continue;
            }
            try {
                JsonElement json = JsonParser.parseString(
                        Files.readString(dir.resolve(WorkspaceModel.FILE_NAME), StandardCharsets.UTF_8));
                JsonElement deps = json.getAsJsonObject().get("dependencies");
                if (deps != null) {
                    deps.getAsJsonArray().forEach(d -> open.add(dir.resolve(d.getAsString()).normalize()));
                }
            } catch (IOException | RuntimeException e) {
                // Fehlerhafte Projektdatei: WorkspaceModel meldet das Problem, hier entfallen nur ihre Bibliotheken.
            }
        }
        return out;
    }

    /**
     * Beschränkt Fundorte auf das eigene Projekt und seine Bibliotheken, eigene Fundorte zuerst.
     *
     * @param fromUri   anfragendes Dokument
     * @param locations LSP-Locations
     * @return sichtbare Locations
     */
    static JsonArray scope(String fromUri, JsonArray locations) {
        Optional<Path> own = projectOf(fromUri);
        if (own.isEmpty() || locations.isEmpty()) {
            return locations;
        }
        Set<Path> visible = visibleProjects(own.get());
        JsonArray first = new JsonArray();
        JsonArray others = new JsonArray();
        for (JsonElement location : locations) {
            Optional<Path> target = projectOf(location.getAsJsonObject().get("uri").getAsString());
            if (target.equals(own)) {
                first.add(location);
            } else if (target.isEmpty() || visible.contains(target.get())) {
                others.add(location);
            }
        }
        first.addAll(others);
        return first;
    }
}
