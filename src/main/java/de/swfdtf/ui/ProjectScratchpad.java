package de.swfdtf.ui;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Projektbezogenes Notizbuch unter {@code .kagayaki/scratch.md} mit anklickbaren Verweisen ({@code #1389}).
 *
 * <p>{@code @name} verweist auf ein Label, {@code #name} auf ein Asset. Die Auflösung nutzt den
 * {@link ProjectSymbolIndex}, der Klick selbst liefert nur Zeile und Spalte.</p>
 */
public final class ProjectScratchpad {

    /** Relativer Pfad der Notizdatei im Projektwurzelverzeichnis. */
    public static final String RELATIVE_PATH = ".kagayaki/scratch.md";

    private static final Pattern LINK = Pattern.compile("[@#]([A-Za-z_][A-Za-z0-9_]*)");

    private ProjectScratchpad() {
    }

    /**
     * Liefert die Notizdatei eines Projekts.
     *
     * @param projectRoot Projektwurzel
     * @return {@code projectRoot/.kagayaki/scratch.md}
     */
    public static Path fileFor(Path projectRoot) {
        return projectRoot.resolve(RELATIVE_PATH);
    }

    /**
     * Lädt den Notizinhalt, fehlt die Datei, ist er leer.
     *
     * @param projectRoot Projektwurzel
     * @return Inhalt
     * @throws IOException bei Lesefehlern
     */
    public static String load(Path projectRoot) throws IOException {
        Path file = fileFor(projectRoot);
        return Files.exists(file) ? Files.readString(file, StandardCharsets.UTF_8) : "";
    }

    /**
     * Speichert den Notizinhalt und legt bei Bedarf {@code .kagayaki} an.
     *
     * @param projectRoot Projektwurzel
     * @param text        Inhalt
     * @throws IOException bei Schreibfehlern
     */
    public static void save(Path projectRoot, String text) throws IOException {
        Objects.requireNonNull(text, "text");
        Path file = fileFor(projectRoot);
        Files.createDirectories(file.getParent());
        Files.writeString(file, text, StandardCharsets.UTF_8);
    }

    /**
     * Ermittelt die Definition hinter dem Verweis an einer Klickposition.
     *
     * @param index  Symbolindex des Projekts
     * @param text   Notizinhalt
     * @param line   1-basierte Zeile
     * @param column 0-basierte Spalte des Klicks
     * @return Definition des Verweises, leer wenn kein bekannter Verweis getroffen wurde
     */
    public static Optional<ProjectSymbolIndex.Occurrence> resolveAt(
            ProjectSymbolIndex index, String text, int line, int column) {
        Objects.requireNonNull(index, "index");
        String[] lines = text.split("\n", -1);
        if (line < 1 || line > lines.length) {
            return Optional.empty();
        }
        Matcher m = LINK.matcher(lines[line - 1]);
        while (m.find()) {
            if (column >= m.start() && column < m.end()) {
                boolean label = lines[line - 1].charAt(m.start()) == '@';
                ProjectSymbolIndex.Kind kind = label ? ProjectSymbolIndex.Kind.LABEL : ProjectSymbolIndex.Kind.ASSET;
                return index.definition(kind, m.group(1));
            }
        }
        return Optional.empty();
    }
}
