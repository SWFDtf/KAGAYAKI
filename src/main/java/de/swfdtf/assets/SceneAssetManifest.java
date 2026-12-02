package de.swfdtf.assets;

import de.swfdtf.parser.VJavaAst;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Statisches Szenen-Asset-Manifest ({@code #5642}): ermittelt je Szene (= {@code label}) aus den Skript-ASTs, welche
 * Assets sie benötigt.
 *
 * <p>Erfasst werden {@code scene}- und {@code show}-Bilder (über die {@code image}-Definitionen zu Dateipfaden
 * aufgelöst; ein Pfad-Literal wird direkt übernommen) als {@link Kind#TEXTURE} sowie {@code play}, {@code queue} und
 * {@code voice} als {@link Kind#AUDIO}. Verschachtelte Anweisungen (if, menu, match, repeat, parallel …) werden
 * vollständig durchlaufen. Bilder, die sich keiner Definition zuordnen lassen, stehen in {@link #unresolved()}.
 * Nicht erfasst werden {@code layeredimage}-Ebenen und dynamische Ausdrücke (Pfade aus Variablen).</p>
 */
public final class SceneAssetManifest {

    /** Art eines Assets. */
    public enum Kind {
        /** Bild/Textur. */
        TEXTURE,
        /** Audiodatei. */
        AUDIO
    }

    /**
     * Ein benötigtes Asset.
     *
     * @param path Dateipfad bzw. Schlüssel wie im Skript
     * @param kind Art
     */
    public record AssetRef(String path, Kind kind) implements Comparable<AssetRef> {

        /** Prüft die Pflichtfelder. */
        public AssetRef {
            Objects.requireNonNull(path, "path");
            Objects.requireNonNull(kind, "kind");
        }

        @Override
        public int compareTo(AssetRef other) {
            int byPath = path.compareTo(other.path);
            return byPath != 0 ? byPath : kind.compareTo(other.kind);
        }
    }

    private final Map<String, Set<AssetRef>> scenes;
    private final List<String> unresolved;

    private SceneAssetManifest(Map<String, Set<AssetRef>> scenes, List<String> unresolved) {
        this.scenes = scenes;
        this.unresolved = unresolved;
    }

    /**
     * Erzeugt das Manifest aus Skript-ASTs.
     *
     * @param scripts alle Skriptdateien des Projekts
     * @return Manifest
     */
    public static SceneAssetManifest build(List<VJavaAst.ScriptFileAst> scripts) {
        List<VJavaAst.ImageDef> images = new ArrayList<>();
        for (VJavaAst.ScriptFileAst script : scripts) {
            images.addAll(script.images());
        }
        Map<String, Set<AssetRef>> byScene = new TreeMap<>();
        List<String> unresolved = new ArrayList<>();
        for (VJavaAst.ScriptFileAst script : scripts) {
            for (VJavaAst.LabelNode label : script.labels()) {
                Set<AssetRef> refs = byScene.computeIfAbsent(label.name(), k -> new TreeSet<>());
                for (VJavaAst.Statement statement : label.statements()) {
                    visit(statement, images, refs, unresolved, label.name());
                }
            }
        }
        Map<String, Set<AssetRef>> frozen = new TreeMap<>();
        byScene.forEach((name, refs) -> frozen.put(name, Collections.unmodifiableSet(refs)));
        return new SceneAssetManifest(Collections.unmodifiableMap(frozen), List.copyOf(unresolved));
    }

    /**
     * Namen aller Szenen.
     *
     * @return sortierte Szenennamen
     */
    public Set<String> scenes() {
        return scenes.keySet();
    }

    /**
     * Prüft, ob eine Szene bekannt ist.
     *
     * @param scene Szenenname
     * @return {@code true}, wenn ein Label dieses Namens existiert
     */
    public boolean contains(String scene) {
        return scenes.containsKey(scene);
    }

    /**
     * Assets einer Szene.
     *
     * @param scene Szenenname
     * @return unveränderliche, sortierte Menge
     * @throws IllegalArgumentException bei unbekannter Szene
     */
    public Set<AssetRef> assetsOf(String scene) {
        Set<AssetRef> refs = scenes.get(scene);
        if (refs == null) {
            throw new IllegalArgumentException("Unbekannte Szene: " + scene);
        }
        return refs;
    }

    /**
     * Bild-Referenzen ({@code Szene: Tag}), die keiner {@code image}-Definition zugeordnet werden konnten.
     *
     * @return Liste
     */
    public List<String> unresolved() {
        return unresolved;
    }

    private static void visit(Object node, List<VJavaAst.ImageDef> images, Set<AssetRef> refs,
                              List<String> unresolved, String scene) {
        if (node instanceof VJavaAst.SceneStatement s) {
            image(s.bgTag(), images, refs, unresolved, scene);
        } else if (node instanceof VJavaAst.ShowStatement s) {
            String key = s.attributes().isEmpty() ? s.tag() : s.tag() + " " + String.join(" ", s.attributes());
            image(key, images, refs, unresolved, scene);
        } else if (node instanceof VJavaAst.PlayStatement s) {
            refs.add(new AssetRef(s.assetPath(), Kind.AUDIO));
        } else if (node instanceof VJavaAst.QueueStatement s) {
            s.assetPaths().forEach(p -> refs.add(new AssetRef(p, Kind.AUDIO)));
        } else if (node instanceof VJavaAst.VoiceStatement s) {
            refs.add(new AssetRef(s.assetPath(), Kind.AUDIO));
        }
        if (node instanceof Collection<?> collection) {
            for (Object element : collection) {
                visit(element, images, refs, unresolved, scene);
            }
        } else if (node instanceof Map<?, ?> map) {
            for (Object element : map.values()) {
                visit(element, images, refs, unresolved, scene);
            }
        } else if (node != null && node.getClass().isRecord()
                && node.getClass().getName().startsWith("de.swfdtf.parser.")) {
            for (RecordComponent component : node.getClass().getRecordComponents()) {
                try {
                    visit(component.getAccessor().invoke(node), images, refs, unresolved, scene);
                } catch (IllegalAccessException | InvocationTargetException e) {
                    throw new IllegalStateException("AST nicht lesbar: " + component.getName(), e);
                }
            }
        }
    }

    private static void image(String key, List<VJavaAst.ImageDef> images, Set<AssetRef> refs,
                              List<String> unresolved, String scene) {
        if (key == null || key.isBlank()) {
            return;
        }
        String wanted = key.trim();
        for (VJavaAst.ImageDef def : images) {
            if (def.fullKey().equals(wanted)) {
                refs.add(new AssetRef(def.assetPath(), Kind.TEXTURE));
                return;
            }
        }
        String[] words = wanted.split("\\s+");
        VJavaAst.ImageDef best = null;
        for (VJavaAst.ImageDef def : images) {
            if (def.tag().equals(words[0]) && List.of(words).subList(1, words.length).containsAll(def.attributes())
                    && (best == null || def.attributes().size() > best.attributes().size())) {
                best = def;
            }
        }
        if (best != null) {
            refs.add(new AssetRef(best.assetPath(), Kind.TEXTURE));
        } else if (wanted.startsWith("\"") || wanted.contains("/") || wanted.contains(".")) {
            refs.add(new AssetRef(wanted.replace("\"", ""), Kind.TEXTURE));
        } else {
            unresolved.add(scene + ": " + wanted);
        }
    }
}
