package de.swfdtf.tools;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Fountain-Export des Drehbuchs ({@code #1364}): Szenen als Überschrift, Handlung als Aktionszeilen und Sprecher als
 * Charakterzeile mit Dialog. Die Szenen werden in topologischer Reihenfolge der Sprungkanten geschrieben; Zyklen
 * werden in Einfügereihenfolge angehängt. Die Ausgabe ist mit {@link FountainImporter} wieder einlesbar.
 */
public final class FountainExporter {

    /**
     * Eine Zeile einer Szene.
     *
     * @param speaker Sprecher, {@code null} oder leer für Handlung
     * @param text    Text der Zeile
     */
    public record Line(String speaker, String text) {
        /** Prüft den Text. */
        public Line {
            Objects.requireNonNull(text, "text");
        }
    }

    /**
     * Eine Szene des Drehbuchs.
     *
     * @param label      Labelname
     * @param heading    Szenenüberschrift, z. B. {@code INT. KÜCHE - TAG}
     * @param lines      Zeilen der Szene in Reihenfolge
     * @param successors Labels, zu denen die Szene springt
     */
    public record ScriptScene(String label, String heading, List<Line> lines, List<String> successors) {
        /** Kopiert die Listen und prüft die Pflichtfelder. */
        public ScriptScene {
            Objects.requireNonNull(label, "label");
            Objects.requireNonNull(heading, "heading");
            lines = List.copyOf(lines);
            successors = List.copyOf(successors);
        }
    }

    private FountainExporter() {
    }

    /**
     * Ordnet die Szenen topologisch nach ihren Sprungkanten. Kanten zu unbekannten Labels werden ignoriert;
     * Szenen auf einem Zyklus behalten ihre Einfügereihenfolge am Ende.
     *
     * @param scenes Szenen in Einfügereihenfolge
     * @return Labels in topologischer Reihenfolge
     */
    public static List<String> topologicalOrder(List<ScriptScene> scenes) {
        Map<String, Integer> indegree = new HashMap<>();
        Map<String, List<String>> outgoing = new HashMap<>();
        for (ScriptScene scene : scenes) {
            indegree.putIfAbsent(scene.label(), 0);
        }
        for (ScriptScene scene : scenes) {
            for (String target : scene.successors()) {
                if (indegree.containsKey(target) && !target.equals(scene.label())) {
                    outgoing.computeIfAbsent(scene.label(), key -> new ArrayList<>()).add(target);
                    indegree.merge(target, 1, Integer::sum);
                }
            }
        }
        Deque<String> ready = new ArrayDeque<>();
        for (ScriptScene scene : scenes) {
            if (indegree.get(scene.label()) == 0) {
                ready.add(scene.label());
            }
        }
        Set<String> ordered = new LinkedHashSet<>();
        while (!ready.isEmpty()) {
            String label = ready.poll();
            ordered.add(label);
            for (String next : outgoing.getOrDefault(label, List.of())) {
                if (indegree.merge(next, -1, Integer::sum) == 0) {
                    ready.add(next);
                }
            }
        }
        for (ScriptScene scene : scenes) {
            ordered.add(scene.label());
        }
        return List.copyOf(ordered);
    }

    /**
     * Schreibt das Drehbuch als Fountain-Text.
     *
     * @param scenes Szenen in Einfügereihenfolge
     * @return Fountain-Dokument mit Zeilenumbrüchen {@code \n}
     */
    public static String export(List<ScriptScene> scenes) {
        Map<String, ScriptScene> byLabel = new HashMap<>();
        for (ScriptScene scene : scenes) {
            byLabel.putIfAbsent(scene.label(), scene);
        }
        StringBuilder out = new StringBuilder();
        for (String label : topologicalOrder(scenes)) {
            ScriptScene scene = byLabel.get(label);
            out.append(heading(scene.heading())).append("\n\n");
            for (Line line : scene.lines()) {
                if (line.speaker() == null || line.speaker().isBlank()) {
                    out.append(action(line.text())).append("\n\n");
                } else {
                    out.append(line.speaker().strip().toUpperCase(Locale.ROOT)).append('\n')
                            .append(singleLine(line.text())).append("\n\n");
                }
            }
        }
        return out.toString();
    }

    private static String heading(String heading) {
        String text = singleLine(heading).strip();
        boolean standard = text.toUpperCase(Locale.ROOT).matches("(INT|EXT|EST|I/E)[. ].*");
        return standard ? text.toUpperCase(Locale.ROOT) : "." + text;
    }

    private static String action(String text) {
        String line = singleLine(text);
        return line.isEmpty() || "!@#=>~.".indexOf(line.charAt(0)) < 0 ? line : "!" + line;
    }

    private static String singleLine(String text) {
        return text.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' ').strip();
    }
}
