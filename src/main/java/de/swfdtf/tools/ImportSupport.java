package de.swfdtf.tools;

import de.swfdtf.core.ProjectDescriptor;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Gemeinsame Hilfen der Skript-Importer ({@code #5372}–{@code #5375}). */
final class ImportSupport {

    private static final Set<String> RESERVED = Set.of("label", "menu", "if", "elif", "else", "jump", "call",
            "return", "define", "default", "scene", "show", "hide", "play", "stop", "pause", "input", "match",
            "while", "repeat", "random", "set", "local", "pass", "include", "config", "image", "screen", "transform",
            "translate", "nvl", "window", "queue", "voice", "move", "with", "not", "and", "or", "true", "false");

    private ImportSupport() {
    }

    /** Macht aus einem Namen einen Bezeichner, der weder Schlüsselwort noch bereits in {@code used} ist. */
    static String identifier(String raw, Set<String> used) {
        String base = raw.strip().replaceAll("[^\\p{L}\\p{N}_]+", "_").replaceAll("^_+|_+$", "");
        if (base.isEmpty()) {
            base = "label";
        }
        if (!Character.isLetter(base.charAt(0)) || RESERVED.contains(base.toLowerCase(Locale.ROOT))) {
            base = "n_" + base;
        }
        String candidate = base;
        for (int i = 2; !used.add(candidate); i++) {
            candidate = base + "_" + i;
        }
        return candidate;
    }

    /** vJava-Stringliteral. */
    static String quote(String text) {
        return '"' + text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + '"';
    }

    /** Reiner Fließtext: {@code [} und <code>{</code> dürfen nicht als Interpolation oder Tag wirken. */
    static String literal(String text) {
        return text.replace("[", "[[").replace("{", "{{").replace("}", "}}");
    }

    /**
     * Legt {@code project.vjava.json} und die Skripte an.
     *
     * @param target  Projektverzeichnis
     * @param title   Projekttitel
     * @param scripts Dateiname auf Quelltext
     */
    static void writeProject(Path target, String title, Map<String, String> scripts) {
        try {
            Files.createDirectories(target);
            ProjectDescriptor.save(target, ProjectDescriptor.createDefault(title));
            for (Map.Entry<String, String> script : scripts.entrySet()) {
                Files.writeString(target.resolve(script.getKey()), script.getValue(), StandardCharsets.UTF_8);
            }
        } catch (IOException ex) {
            throw new UncheckedIOException("Import konnte nicht geschrieben werden: " + target, ex);
        }
    }
}
