package de.swfdtf.tools;

import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.VJavaAst;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Delta-Paket für Übersetzungsagenturen ({@code #2731}): nur die seit einem Stand neuen oder geänderten Zeilen,
 * mit Fuzzy-Vorschlägen aus dem alten Stand und den zugehörigen Aufnahmen.
 */
public final class LocDeltaPackager {

    /**
     * Eine zu übersetzende Zeile.
     *
     * @param id          stabile Zeilen-ID wie im Sprecher-Drehbuch
     * @param speaker     Sprecher
     * @param source      Quelltext
     * @param suggestions ähnliche alte Quellzeilen samt Übersetzung, beste zuerst
     * @param audio       Aufnahmen der Zeile
     */
    public record Entry(String id, String speaker, String source,
                        List<TranslationFuzzyIndex.Suggestion> suggestions, List<String> audio) {
    }

    private LocDeltaPackager() {
    }

    /**
     * Zeilen, die es im alten Stand nicht gab (neu oder geändert).
     *
     * @param before alter Stand
     * @param after neuer Stand
     * @param language Name des {@code translate}-Blocks für die Vorschläge
     * @return Zeilen in Skriptreihenfolge
     */
    public static List<Entry> delta(VJavaAst.ProjectAst before, VJavaAst.ProjectAst after, String language) {
        Map<String, String> translated = translations(before, language);
        TranslationFuzzyIndex memory = new TranslationFuzzyIndex();
        Set<String> known = VoiceScriptExporter.collect(before).stream().map(VoiceScriptExporter.VoiceLine::id)
                .collect(Collectors.toSet());
        before.labels().values().forEach(label -> SayStatements.walk(label.statements(), statement -> {
            if (statement instanceof VJavaAst.SayStatement say) {
                memory.add(say.text(), translated.getOrDefault(say.text(), ""), label.name());
            }
        }));
        Map<String, List<String>> audio = audio(after);
        List<Entry> entries = new ArrayList<>();
        for (VoiceScriptExporter.VoiceLine line : VoiceScriptExporter.collect(after)) {
            if (!known.contains(line.id())) {
                entries.add(new Entry(line.id(), line.speaker(), line.text(),
                        memory.suggest(line.text(), line.label(), 3),
                        audio.getOrDefault(line.location(), List.of())));
            }
        }
        return entries;
    }

    /** Übersetzungen einer Sprache, Quelltext auf Übersetzung. */
    static Map<String, String> translations(VJavaAst.ProjectAst project, String language) {
        Map<String, String> result = new HashMap<>();
        project.translations().stream().filter(b -> b.language().equals(language))
                .forEach(block -> block.entries().forEach(e -> {
                    if (e.translatedText() != null && !e.translatedText().isBlank()) {
                        result.put(e.originalText(), e.translatedText());
                    }
                }));
        return result;
    }

    /** Aufnahmen je {@code datei:zeile} der Dialogzeile: die {@code voice}-Anweisungen davor. */
    static Map<String, List<String>> audio(VJavaAst.ProjectAst project) {
        Map<String, List<String>> result = new HashMap<>();
        project.labels().values().forEach(label -> {
            List<String> pending = new ArrayList<>();
            SayStatements.walk(label.statements(), statement -> {
                if (statement instanceof VJavaAst.VoiceStatement voice) {
                    pending.add(voice.assetPath());
                } else if (statement instanceof VJavaAst.SayStatement say) {
                    result.put(say.sourceFile() + ":" + say.lineNumber(), List.copyOf(pending));
                    pending.clear();
                }
            });
        });
        return result;
    }

    /**
     * Paket als JSON.
     *
     * @param entries Zeilen
     * @return JSON
     */
    public static String toJson(List<Entry> entries) {
        return entries.stream().map(e -> "  {\"id\": " + quote(e.id()) + ", \"speaker\": " + quote(e.speaker())
                + ", \"source\": " + quote(e.source()) + ", \"suggestions\": ["
                + e.suggestions().stream().map(s -> "{\"source\": " + quote(s.source()) + ", \"translation\": "
                        + quote(s.translation()) + ", \"score\": " + s.score() + "}")
                        .collect(Collectors.joining(", "))
                + "], \"audio\": [" + e.audio().stream().map(LocDeltaPackager::quote).collect(Collectors.joining(", "))
                + "]}").collect(Collectors.joining(",\n", "[\n", "\n]\n"));
    }

    static String quote(String value) {
        StringBuilder out = new StringBuilder("\"");
        value.chars().forEach(c -> {
            if (c == '"' || c == '\\') {
                out.append('\\').append((char) c);
            } else if (c < 0x20) {
                out.append("\\u00").append(c < 16 ? "0" : "1").append(Integer.toHexString(c % 16));
            } else {
                out.append((char) c);
            }
        });
        return out.append('"').toString();
    }

    /**
     * Liest den Projektstand eines Git-Tags oder Commits.
     *
     * @param projectDir Projektordner in einem Git-Arbeitsbaum
     * @param revision Tag oder Commit
     * @param target leerer Ordner, in den die Skripte geschrieben werden
     * @return Projekt-AST des Stands
     * @throws IOException wenn git scheitert
     */
    public static VJavaAst.ProjectAst scanRevision(Path projectDir, String revision, Path target)
            throws IOException {
        if (revision.startsWith("-")) {
            throw new IOException("Ungültige Revision: " + revision);
        }
        String files = new String(git(projectDir, "ls-tree", "-r", "-z", "--name-only", revision, "."),
                StandardCharsets.UTF_8);
        Path root = target.toAbsolutePath().normalize();
        for (String name : files.split("\0")) {
            if (name.endsWith(".vjava") || name.endsWith(".json")) {
                Path file = root.resolve(name).normalize();
                if (!file.startsWith(root)) {
                    throw new IOException("Pfad außerhalb des Projekts: " + name);
                }
                Files.createDirectories(file.getParent());
                Files.write(file, git(projectDir, "show", revision + ":./" + name));
            }
        }
        return ProjectScanner.scan(root);
    }

    private static byte[] git(Path directory, String... args) throws IOException {
        List<String> command = new ArrayList<>(List.of("git"));
        command.addAll(List.of(args));
        Process process = new ProcessBuilder(command).directory(directory.toFile())
                .redirectError(ProcessBuilder.Redirect.DISCARD).start();
        byte[] out = process.getInputStream().readAllBytes();
        try {
            if (process.waitFor() != 0) {
                throw new IOException("git " + String.join(" ", args) + " ist gescheitert");
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IOException("git unterbrochen", ex);
        }
        return out;
    }

    /**
     * {@code <projekt> <tag> <sprache> <ausgabe.json>}.
     *
     * @param args Argumente
     * @throws IOException bei Lese-, Schreib- oder git-Fehlern
     */
    public static void main(String[] args) throws IOException {
        if (args.length != 4) {
            throw new IllegalArgumentException("Aufruf: <projekt> <tag> <sprache> <ausgabe.json>");
        }
        Path project = Path.of(args[0]);
        Path work = Files.createTempDirectory("locdelta");
        try {
            List<Entry> entries = delta(scanRevision(project, args[1], work), ProjectScanner.scan(project), args[2]);
            Files.writeString(Path.of(args[3]), toJson(entries), StandardCharsets.UTF_8);
        } finally {
            try (Stream<Path> walk = Files.walk(work)) {
                walk.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
            }
        }
    }
}
