package de.swfdtf.assets;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;

/**
 * Glob-basierte Chunk-Zuordnungsregeln für Download- und Archiv-Chunks ({@code #5690}).
 *
 * <p>Regeln wie {@code assets/voice/ja/** -> voice-ja} werden in Definitionsreihenfolge geprüft; die letzte
 * passende Regel gewinnt. Passt keine Regel, greift der konfigurierbare Standard-Chunk (Standard:
 * {@value #DEFAULT_CHUNK}). Nutzt dieselbe Glob-Syntax wie {@link ImportPresetRules}.</p>
 */
public final class ChunkAssignmentRules {

    /** Name des Standard-Chunks, wenn keine Regel passt. */
    public static final String DEFAULT_CHUNK = "default";

    private record Rule(String glob, Pattern pattern, String chunkId) {
    }

    private final String defaultChunk;
    private final List<Rule> rules = new ArrayList<>();

    /** Erzeugt einen Regelsatz mit dem Standard-Chunk {@value #DEFAULT_CHUNK}. */
    public ChunkAssignmentRules() {
        this(DEFAULT_CHUNK);
    }

    /**
     * Erzeugt einen Regelsatz mit explizitem Standard-Chunk.
     *
     * @param defaultChunk Chunk-ID für nicht zugeordnete Assets (nicht leer)
     */
    public ChunkAssignmentRules(String defaultChunk) {
        Objects.requireNonNull(defaultChunk, "defaultChunk");
        if (defaultChunk.isBlank()) {
            throw new IllegalArgumentException("defaultChunk darf nicht leer sein");
        }
        this.defaultChunk = defaultChunk.trim();
    }

    /**
     * Parst einen Text-Regelsatz mit Zeilen der Form {@code <glob> -> <chunkId>} (auch mit {@code →}) und
     * optionaler {@code default = <chunkId>}-Zeile sowie {@code #}-Kommentaren.
     *
     * @param text Textdefinition
     * @return geparster Regelsatz
     * @throws IllegalArgumentException bei ungültiger Syntax
     */
    public static ChunkAssignmentRules parse(String text) {
        Objects.requireNonNull(text, "text");
        String def = DEFAULT_CHUNK;
        List<String[]> parsed = new ArrayList<>();
        int lineNo = 0;
        for (String raw : text.split("\\R", -1)) {
            lineNo++;
            String line = raw.strip();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            if (line.startsWith("default")) {
                int eq = line.indexOf('=');
                if (eq <= 0 || line.substring(eq + 1).isBlank()) {
                    throw new IllegalArgumentException("Zeile " + lineNo + ": default = <chunkId>");
                }
                def = line.substring(eq + 1).strip();
                continue;
            }
            String[] parts = line.split("\\s*(->|→)\\s*", 2);
            if (parts.length != 2 || parts[0].isBlank() || parts[1].isBlank()) {
                throw new IllegalArgumentException("Zeile " + lineNo + ": <glob> -> <chunkId>");
            }
            parsed.add(new String[] {parts[0].strip(), parts[1].strip()});
        }
        ChunkAssignmentRules result = new ChunkAssignmentRules(def);
        for (String[] rule : parsed) {
            result.addRule(rule[0], rule[1]);
        }
        return result;
    }

    /**
     * Fügt eine Zuordnungsregel hinzu.
     *
     * @param glob Glob-Muster auf relativen Pfaden mit {@code /}
     * @param chunkId Ziel-Chunk-ID (nicht leer)
     * @return dieser Regelsatz
     */
    public ChunkAssignmentRules addRule(String glob, String chunkId) {
        Objects.requireNonNull(glob, "glob");
        Objects.requireNonNull(chunkId, "chunkId");
        if (glob.isBlank() || chunkId.isBlank()) {
            throw new IllegalArgumentException("glob und chunkId dürfen nicht leer sein");
        }
        rules.add(new Rule(glob, Pattern.compile(ImportPresetRules.globToRegex(glob)), chunkId.trim()));
        return this;
    }

    /**
     * Ordnet einen relativen Asset-Pfad genau einem Chunk zu.
     *
     * @param relativePath relativer Asset-Pfad (Trenner {@code /} oder {@code \})
     * @return Chunk-ID
     */
    public String assign(String relativePath) {
        Objects.requireNonNull(relativePath, "relativePath");
        String normalized = relativePath.replace('\\', '/');
        String match = defaultChunk;
        for (Rule rule : rules) {
            if (rule.pattern().matcher(normalized).matches()) {
                match = rule.chunkId();
            }
        }
        return match;
    }

    /**
     * Partitioniert eine Menge von Asset-Pfaden deterministisch nach Chunk-ID.
     *
     * @param relativePaths Asset-Pfade
     * @return unveränderliche, sortierte Map (Chunk-ID → sortierte Pfadliste)
     */
    public Map<String, List<String>> partition(Collection<String> relativePaths) {
        Objects.requireNonNull(relativePaths, "relativePaths");
        Map<String, TreeSet<String>> buckets = new TreeMap<>();
        for (String path : relativePaths) {
            String normalized = path.replace('\\', '/');
            String chunk = assign(normalized);
            buckets.computeIfAbsent(chunk, ignored -> new TreeSet<>()).add(normalized);
        }
        Map<String, List<String>> result = new LinkedHashMap<>();
        for (Map.Entry<String, TreeSet<String>> entry : buckets.entrySet()) {
            result.put(entry.getKey(), List.copyOf(entry.getValue()));
        }
        return Collections.unmodifiableMap(result);
    }

    /**
     * Liefert die Anzahl der Regeln.
     *
     * @return Regelanzahl
     */
    public int ruleCount() {
        return rules.size();
    }
}
