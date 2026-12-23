package de.swfdtf.tools;

import de.swfdtf.parser.VJavaAst;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.RecordComponent;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Bidirektionale Abhängigkeiten zwischen Assets und Labels, Screens, Transforms, LayeredImages ({@code #1279}). */
public final class AssetUsageIndex {

    /**
     * Eine Verwendung.
     *
     * @param kind  {@code label}, {@code screen}, {@code transform} oder {@code layeredimage}
     * @param owner Name des Verwenders
     * @param asset Asset-Pfad
     * @param file  Skriptdatei
     * @param line  Zeile
     */
    public record Usage(String kind, String owner, String asset, String file, int line) {
        /**
         * Sprungziel für {@code StudioWindowController.openSearchMatch}.
         *
         * @param projectRoot Projektverzeichnis für relative Pfade
         * @return Fundstelle
         */
        public ProjectSearchService.SearchMatch match(Path projectRoot) {
            return new ProjectSearchService.SearchMatch(projectRoot.resolve(file), Math.max(1, line), 1, "");
        }
    }

    private final Map<String, Set<Usage>> usedBy = new LinkedHashMap<>();
    private final Map<String, Set<String>> dependsOn = new LinkedHashMap<>();
    private final Map<String, String> imageKeys = new LinkedHashMap<>();
    private final Set<String> assets = new LinkedHashSet<>();

    /**
     * Baut den Index aus dem Projekt-AST.
     *
     * @param project Projekt
     */
    public AssetUsageIndex(VJavaAst.ProjectAst project) {
        project.images().values().forEach(i -> imageKeys.put(i.fullKey(), i.assetPath()));
        assets.addAll(imageKeys.values());
        assets.addAll(project.discoveredAssets());
        project.labels().forEach((name, node) -> visit("label", name, node, node.sourceFile(), node.lineNumber()));
        project.screens().forEach((name, node) -> visit("screen", name, node, node.sourceFile(), node.lineNumber()));
        project.transforms().forEach(
                (name, node) -> visit("transform", name, node, node.sourceFile(), node.lineNumber()));
        project.layeredImages().forEach(
                (name, node) -> visit("layeredimage", name, node, node.sourceFile(), node.lineNumber()));
    }

    private void visit(String kind, String owner, Object node, String file, int line) {
        if (node instanceof String text) {
            for (String asset : assets) {
                if (!asset.isEmpty() && text.contains(asset)) {
                    add(kind, owner, asset, file, line);
                }
            }
            if (imageKeys.containsKey(text)) {
                add(kind, owner, imageKeys.get(text), file, line);
            }
        } else if (node instanceof Iterable<?> list) {
            list.forEach(child -> visit(kind, owner, child, file, line));
        } else if (node instanceof Map<?, ?> map) {
            map.values().forEach(child -> visit(kind, owner, child, file, line));
        } else if (node instanceof Record record) {
            String ownFile = file;
            int ownLine = line;
            if (node instanceof VJavaAst.Statement statement) {
                ownFile = statement.sourceFile();
                ownLine = statement.lineNumber();
            }
            if (node instanceof VJavaAst.ShowStatement show) {
                String key = (show.tag() + " " + String.join(" ", show.attributes())).strip();
                visit(kind, owner, key, ownFile, ownLine);
            }
            for (RecordComponent component : record.getClass().getRecordComponents()) {
                if (!component.getName().equals("sourceFile")) {
                    visit(kind, owner, read(component, record), ownFile, ownLine);
                }
            }
        }
    }

    private static Object read(RecordComponent component, Record record) {
        try {
            return component.getAccessor().invoke(record);
        } catch (IllegalAccessException | InvocationTargetException e) {
            throw new IllegalStateException("AST nicht lesbar: " + component.getName(), e);
        }
    }

    private void add(String kind, String owner, String asset, String file, int line) {
        usedBy.computeIfAbsent(asset, k -> new LinkedHashSet<>()).add(new Usage(kind, owner, asset, file, line));
        dependsOn.computeIfAbsent(owner, k -> new LinkedHashSet<>()).add(asset);
    }

    /**
     * {@code Used By}: alle Verwender eines Assets.
     *
     * @param asset Asset-Pfad
     * @return Verwendungen
     */
    public List<Usage> usedBy(String asset) {
        return List.copyOf(usedBy.getOrDefault(asset, Set.of()));
    }

    /**
     * {@code Depends On}: alle Assets einer Szene (Label, Screen, Transform, LayeredImage).
     *
     * @param owner Name
     * @return Asset-Pfade
     */
    public List<String> dependsOn(String owner) {
        return List.copyOf(dependsOn.getOrDefault(owner, Set.of()));
    }
}
