package de.swfdtf.tools;

import de.swfdtf.graphics.OpenTypeFontFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;

/** Glyphen-Abdeckung einer TTF/OTF-Schrift gegen die aktiven {@code tl/}-Sprachen ({@code #1281}). */
public final class FontCoverage {

    private FontCoverage() {
    }

    /**
     * Sammelt je Sprache alle in {@code tl/<sprache>/} verwendeten Zeichen; Deutsch verlangt zusätzlich die Umlaute.
     *
     * @param projectRoot Projekt
     * @return Sprache zu Codepoints
     */
    public static Map<String, SortedSet<Integer>> requiredByLanguage(Path projectRoot) {
        Map<String, SortedSet<Integer>> out = new TreeMap<>();
        Path tl = projectRoot.resolve("tl");
        if (!Files.isDirectory(tl)) {
            return out;
        }
        try (Stream<Path> languages = Files.list(tl)) {
            for (Path language : languages.filter(Files::isDirectory).toList()) {
                String name = language.getFileName().toString();
                SortedSet<Integer> set = new TreeSet<>();
                if (name.startsWith("de") || name.equals("german")) {
                    "äöüÄÖÜß".codePoints().forEach(set::add);
                }
                try (Stream<Path> files = Files.walk(language)) {
                    for (Path file : files.filter(Files::isRegularFile).toList()) {
                        Files.readString(file).codePoints().filter(c -> c > 0x20 && !Character.isISOControl(c))
                                .forEach(set::add);
                    }
                }
                out.put(name, set);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return out;
    }

    /**
     * Fehlende Glyphen.
     *
     * @param font     Schrift
     * @param required benötigte Codepoints
     * @return Codepoints ohne Glyphe
     */
    public static List<Integer> missing(OpenTypeFontFile font, SortedSet<Integer> required) {
        return required.stream().filter(c -> font.glyphForCodepoint(c) == 0).toList();
    }
}
