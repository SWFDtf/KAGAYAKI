package de.swfdtf.tools;

import de.swfdtf.narrative.ChoiceEdge;
import de.swfdtf.narrative.SceneNode;
import de.swfdtf.narrative.StoryGraph;
import de.swfdtf.narrative.StoryGraphCodec;
import de.swfdtf.narrative.StoryNode;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Strukturvergleich zweier Story-Graph-Snapshots ({@code #4249}) mit CLI.
 *
 * <p>Knoten werden über ihren stabilen Schlüssel ({@link StoryNode#key()}) verglichen, nie über die
 * Topologie-ID, die sich beim Hinzufügen von Knoten verschiebt. Kanten werden über die Identität
 * {@code (Quellschlüssel, Art, Text)} verglichen; gleiche Identität mit anderem Ziel ist eine Umleitung.</p>
 *
 * <p>Ein Wechsel ist <em>brechend</em>, wenn er einen Szenenknoten betrifft, den ein Spielstand weiterhin
 * referenziert: Gespeichert wird das aktive Label ({@code currentLabel}, siehe {@code docs/SAVE_SCHEMA.md}),
 * also der Schlüssel eines {@link SceneNode}. Ein entfernter oder in der Art gewechselter Szenenknoten ist
 * daher brechend. Hinzugefügte oder umgeleitete Kanten und entfernte Verschmelzungsknoten sind es nicht.</p>
 *
 * <p>Exitcodes der CLI: {@code 0} ohne brechende Änderung, {@code 1} mit mindestens einer brechenden
 * Änderung, {@code 2} bei Aufrufs- oder Lesefehlern.</p>
 */
public final class StoryGraphStructuralDiff {

    /** Größenlimit je Snapshot-Datei in Byte (Schutz vor übergroßen Eingaben). */
    public static final long MAX_SNAPSHOT_BYTES = 16L * 1024 * 1024;

    /** Exitcode ohne brechende Änderung. */
    public static final int EXIT_COMPATIBLE = 0;
    /** Exitcode mit brechender Änderung. */
    public static final int EXIT_BREAKING = 1;
    /** Exitcode bei Aufrufs- oder Lesefehlern. */
    public static final int EXIT_USAGE = 2;

    /** Art einer Änderung. */
    public enum ChangeKind {
        /** Knoten neu hinzugefügt. */
        NODE_ADDED,
        /** Knoten entfernt. */
        NODE_REMOVED,
        /** Knoten mit gleichem Schlüssel, aber anderer Art (Szene oder Verschmelzung). */
        NODE_KIND_CHANGED,
        /** Kante neu hinzugefügt. */
        EDGE_ADDED,
        /** Kante entfernt. */
        EDGE_REMOVED,
        /** Kante mit gleicher Identität, aber anderem Ziel. */
        EDGE_REROUTED
    }

    /**
     * Eine einzelne Änderung.
     *
     * @param kind     Art der Änderung
     * @param breaking {@code true}, wenn gespeicherte Stände betroffen sein können
     * @param subject  betroffener Schlüssel (Knoten) oder Kantenbeschreibung
     * @param detail   zusätzliche Angabe, z. B. das neue Ziel bei einer Umleitung
     */
    public record Change(ChangeKind kind, boolean breaking, String subject, String detail) {
        /** Prüft die Komponenten. */
        public Change {
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(subject, "subject");
            detail = detail != null ? detail : "";
        }
    }

    /**
     * Ergebnis eines Vergleichs.
     *
     * @param changes alle Änderungen, deterministisch sortiert
     */
    public record Result(List<Change> changes) {
        /** Kopiert die Änderungsliste defensiv. */
        public Result {
            changes = List.copyOf(changes);
        }

        /**
         * Gibt an, ob eine brechende Änderung vorliegt.
         *
         * @return {@code true} bei mindestens einer brechenden Änderung
         */
        public boolean breaking() {
            return changes.stream().anyMatch(Change::breaking);
        }
    }

    /** Identität einer Kante. */
    private record EdgeKey(String from, ChoiceEdge.Kind kind, String text) {
    }

    /** Nicht instanziierbar. */
    private StoryGraphStructuralDiff() {
    }

    /**
     * Vergleicht zwei Snapshots.
     *
     * @param before Snapshot vor der Änderung
     * @param after  Snapshot nach der Änderung
     * @return Ergebnis mit allen Änderungen
     */
    public static Result compare(StoryGraph before, StoryGraph after) {
        Objects.requireNonNull(before, "before");
        Objects.requireNonNull(after, "after");
        Map<String, StoryNode> oldNodes = nodesByKey(before);
        Map<String, StoryNode> newNodes = nodesByKey(after);
        List<Change> changes = new ArrayList<>();
        for (Map.Entry<String, StoryNode> entry : oldNodes.entrySet()) {
            StoryNode old = entry.getValue();
            StoryNode now = newNodes.get(entry.getKey());
            if (now == null) {
                changes.add(new Change(ChangeKind.NODE_REMOVED, old instanceof SceneNode,
                        entry.getKey(), kindName(old)));
            } else if (old.getClass() != now.getClass()) {
                changes.add(new Change(ChangeKind.NODE_KIND_CHANGED, old instanceof SceneNode,
                        entry.getKey(), kindName(old) + " -> " + kindName(now)));
            }
        }
        for (String key : newNodes.keySet()) {
            if (!oldNodes.containsKey(key)) {
                changes.add(new Change(ChangeKind.NODE_ADDED, false, key, kindName(newNodes.get(key))));
            }
        }
        compareEdges(edgeTargets(before), edgeTargets(after), changes);
        changes.sort(Comparator.comparing(Change::subject).thenComparing(c -> c.kind().name())
                .thenComparing(Change::detail));
        return new Result(changes);
    }

    /**
     * CLI: vergleicht zwei {@code .kstg}-Dateien ({@code <vorher> <nachher>}) und schreibt die Änderungen.
     *
     * @param args Argumente: alte und neue Snapshot-Datei
     * @param out  Ausgabe für Änderungen und Zusammenfassung
     * @param err  Ausgabe für Aufrufs- und Lesefehler
     * @return Exitcode, siehe Klassenbeschreibung
     */
    public static int run(String[] args, PrintStream out, PrintStream err) {
        if (args == null || args.length != 2) {
            err.println("Aufruf: StoryGraphStructuralDiff <vorher.kstg> <nachher.kstg>");
            return EXIT_USAGE;
        }
        StoryGraph before;
        StoryGraph after;
        try {
            before = readSnapshot(Path.of(args[0]));
            after = readSnapshot(Path.of(args[1]));
        } catch (IOException | RuntimeException ex) {
            err.println("Snapshot konnte nicht gelesen werden: " + ex.getMessage());
            return EXIT_USAGE;
        }
        Result result = compare(before, after);
        for (Change change : result.changes()) {
            out.println((change.breaking() ? "[BREAKING] " : "[INFO] ") + change.kind() + " " + change.subject()
                    + (change.detail().isEmpty() ? "" : " (" + change.detail() + ")"));
        }
        long breaking = result.changes().stream().filter(Change::breaking).count();
        out.println("Story graph diff: changes=" + result.changes().size() + ", breaking=" + breaking);
        return result.breaking() ? EXIT_BREAKING : EXIT_COMPATIBLE;
    }

    /**
     * Startpunkt für {@code java -cp … de.swfdtf.tools.StoryGraphStructuralDiff <vorher> <nachher>}.
     *
     * @param args alte und neue Snapshot-Datei
     */
    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }

    private static StoryGraph readSnapshot(Path file) throws IOException {
        long size = Files.size(file);
        if (size > MAX_SNAPSHOT_BYTES) {
            throw new IOException("Datei größer als " + MAX_SNAPSHOT_BYTES + " Byte: " + file);
        }
        return StoryGraphCodec.decode(Files.readAllBytes(file));
    }

    private static Map<String, StoryNode> nodesByKey(StoryGraph graph) {
        Map<String, StoryNode> map = new TreeMap<>();
        for (StoryNode node : graph.nodes()) {
            map.put(node.key(), node);
        }
        return map;
    }

    /** Ziele je Kantenidentität; eine Identität kann mehrere Ziele haben. */
    private static Map<EdgeKey, Set<String>> edgeTargets(StoryGraph graph) {
        Map<EdgeKey, Set<String>> map = new TreeMap<>(Comparator.comparing(EdgeKey::from)
                .thenComparing(k -> k.kind().name()).thenComparing(k -> Objects.toString(k.text(), "")));
        for (ChoiceEdge edge : graph.edges()) {
            EdgeKey key = new EdgeKey(graph.node(edge.from()).key(), edge.kind(), edge.text());
            map.computeIfAbsent(key, k -> new TreeSet<>()).add(graph.node(edge.to()).key());
        }
        return map;
    }

    private static void compareEdges(Map<EdgeKey, Set<String>> before, Map<EdgeKey, Set<String>> after,
                                     List<Change> changes) {
        for (Map.Entry<EdgeKey, Set<String>> entry : before.entrySet()) {
            String subject = edgeSubject(entry.getKey());
            Set<String> now = after.get(entry.getKey());
            if (now == null) {
                changes.add(new Change(ChangeKind.EDGE_REMOVED, false, subject, String.join(",", entry.getValue())));
            } else if (!now.equals(entry.getValue())) {
                changes.add(new Change(ChangeKind.EDGE_REROUTED, false, subject,
                        String.join(",", entry.getValue()) + " -> " + String.join(",", now)));
            }
        }
        for (Map.Entry<EdgeKey, Set<String>> entry : after.entrySet()) {
            if (!before.containsKey(entry.getKey())) {
                changes.add(new Change(ChangeKind.EDGE_ADDED, false, edgeSubject(entry.getKey()),
                        String.join(",", entry.getValue())));
            }
        }
    }

    private static String edgeSubject(EdgeKey key) {
        return key.from() + " --" + key.kind() + "[" + Objects.toString(key.text(), "") + "]";
    }

    private static String kindName(StoryNode node) {
        return node instanceof SceneNode ? "scene" : "merge";
    }
}
