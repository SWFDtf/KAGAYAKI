package de.swfdtf.tools;

import de.swfdtf.parser.VJavaAst;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/** Sucht {@code .ogg}-Sprachaufnahmen, zu deren Zeile keine Übersetzung existiert ({@code #2734}). */
public final class VoiceSubtitleCoverage {

    private VoiceSubtitleCoverage() {
    }

    /**
     * Sucht Aufnahmen ohne Übersetzung.
     *
     * @param project  Projekt
     * @param voiceDir Ordner der Aufnahmen relativ zum Projekt, z. B. {@code assets/audio/vo}
     * @param language Name des {@code translate}-Blocks
     * @return verwaiste Dateien, relativ zum Projekt und sortiert
     * @throws IOException bei Lesefehlern
     */
    public static List<String> orphans(VJavaAst.ProjectAst project, String voiceDir, String language)
            throws IOException {
        Set<String> translated = new HashSet<>();
        project.translations().stream().filter(b -> b.language().equals(language)).forEach(block -> block.entries()
                .stream().filter(e -> e.translatedText() != null && !e.translatedText().isBlank())
                .forEach(e -> translated.add(e.originalText())));
        Set<String> covered = new HashSet<>();
        project.labels().values().forEach(label -> walk(label.statements(), translated, covered));
        Path root = project.projectRoot();
        Path voices = root.resolve(voiceDir);
        if (!Files.isDirectory(voices)) {
            return List.of();
        }
        try (Stream<Path> walk = Files.walk(voices)) {
            return walk.filter(p -> p.toString().endsWith(".ogg") && Files.isRegularFile(p))
                    .map(p -> root.relativize(p).toString().replace('\\', '/'))
                    .filter(p -> covered.stream().noneMatch(c -> p.equals(c) || p.endsWith("/" + c)))
                    .sorted().toList();
        }
    }

    private static void walk(List<VJavaAst.Statement> statements, Set<String> translated, Set<String> covered) {
        List<String> pending = new ArrayList<>();
        for (VJavaAst.Statement stmt : statements) {
            if (stmt instanceof VJavaAst.VoiceStatement voice) {
                pending.add(voice.assetPath());
            } else if (stmt instanceof VJavaAst.SayStatement say) {
                if (translated.contains(say.text())) {
                    covered.addAll(pending);
                }
                pending.clear();
            }
            VJavaLinter.childStatementLists(stmt).forEach(child -> walk(child, translated, covered));
        }
    }
}
