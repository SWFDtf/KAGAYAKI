package de.swfdtf.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Abhängigkeitsgraph für GLSL-{@code #include}-Direktiven ({@code #1790}).
 *
 * <p>Ermittelt, welche Shader-Quelldateien neu kompiliert werden müssen, wenn eine Include-Datei sich ändert:
 * alle Dateien, die sie direkt oder über Ketten von Includes erreichen. Zyklen werden toleriert und
 * terminieren. Die Auflösung der Pfade übernimmt der Aufrufer; hier zählen die Namen wie sie in der Quellkarte stehen.
 */
public final class GlslIncludeGraph {

    private static final Pattern INCLUDE_DIRECTIVE =
            Pattern.compile("^\\s*#\\s*include\\s+\"([^\"]+)\"\\s*$");

    private GlslIncludeGraph() {
    }

    /**
     * Eine {@code #include}-Direktive mit Zeilennummer für Fehlermeldungen.
     *
     * @param target Name der eingebundenen Datei
     * @param line   1-basierte Zeilennummer der Direktive
     */
    public record IncludeDirective(String target, int line) {

        /**
         * Validiert den Zieldateinamen.
         *
         * @throws IllegalArgumentException bei leerem Ziel oder Zeilennummer kleiner 1
         */
        public IncludeDirective {
            Objects.requireNonNull(target, "target");
            if (target.isBlank()) {
                throw new IllegalArgumentException("include-Ziel darf nicht leer sein");
            }
            if (line < 1) {
                throw new IllegalArgumentException("Zeilennummer muss >= 1 sein");
            }
        }
    }

    /**
     * Liest alle {@code #include "..."}-Direktiven einer Shader-Quelle in Reihenfolge aus.
     *
     * @param source GLSL-Quelltext
     * @return Direktiven mit Zeilennummern, leer falls keine vorhanden
     */
    public static List<IncludeDirective> parseIncludes(String source) {
        Objects.requireNonNull(source, "source");
        List<IncludeDirective> directives = new ArrayList<>();
        String[] lines = source.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            Matcher matcher = INCLUDE_DIRECTIVE.matcher(lines[i]);
            if (matcher.matches()) {
                directives.add(new IncludeDirective(matcher.group(1), i + 1));
            }
        }
        return directives;
    }

    /**
     * Ermittelt alle Quelldateien, die durch die Änderung einer Datei neu kompiliert werden müssen.
     *
     * @param sources     Quelltexte je Dateiname
     * @param changedFile geänderte Datei (Name wie in {@code sources})
     * @return die geänderte Datei plus alle direkt oder transitiv abhängigen Dateien, sortiert;
     *         leer, wenn die geänderte Datei unbekannt ist
     */
    public static Set<String> affectedBy(Map<String, String> sources, String changedFile) {
        Objects.requireNonNull(sources, "sources");
        Objects.requireNonNull(changedFile, "changedFile");
        if (!sources.containsKey(changedFile)) {
            return Collections.emptySet();
        }
        Map<String, Set<String>> includedBy = reverseEdges(sources);
        Set<String> affected = new TreeSet<>();
        Deque<String> queue = new ArrayDeque<>();
        affected.add(changedFile);
        queue.add(changedFile);
        while (!queue.isEmpty()) {
            String current = queue.poll();
            for (String dependent : includedBy.getOrDefault(current, Collections.emptySet())) {
                if (affected.add(dependent)) {
                    queue.add(dependent);
                }
            }
        }
        return Collections.unmodifiableSet(affected);
    }

    private static Map<String, Set<String>> reverseEdges(Map<String, String> sources) {
        Map<String, Set<String>> includedBy = new HashMap<>();
        for (Map.Entry<String, String> entry : sources.entrySet()) {
            for (IncludeDirective directive : parseIncludes(entry.getValue())) {
                includedBy.computeIfAbsent(directive.target(), key -> new HashSet<>()).add(entry.getKey());
            }
        }
        return includedBy;
    }
}
