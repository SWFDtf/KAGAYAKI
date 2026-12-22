package de.swfdtf.core;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/**
 * Startabbild über AppCDS ({@code #5552}): erzeugt die JVM-Optionen, um ein dynamisches Class-Data-Sharing-Archiv
 * beim ersten Lauf zu schreiben und bei späteren Starts zu nutzen. Die Klasse startet selbst keine JVM und misst
 * nichts; das Archiv wirkt nur für Klassen aus JAR-Dateien (Standalone-Build), nicht für Klassenverzeichnisse.
 *
 * <p>CRaC-Checkpoints sind nicht enthalten: das auf dieser Maschine verfügbare JDK 21 bietet kein CRaC.</p>
 *
 * @param file absolute, normalisierte Archivdatei
 */
public record StartupArchive(Path file) {

    /** Dateiname des Archivs im Zielverzeichnis. */
    public static final String FILE_NAME = "kagayaki.jsa";

    /**
     * Normalisiert den Pfad auf eine absolute Form.
     *
     * @throws NullPointerException wenn {@code file} {@code null} ist
     */
    public StartupArchive {
        Objects.requireNonNull(file, "file must not be null");
        file = file.toAbsolutePath().normalize();
    }

    /**
     * Liefert das Archiv im angegebenen Verzeichnis unter {@link #FILE_NAME}.
     *
     * @param directory Verzeichnis, in dem das Archiv liegt
     * @return Archivbeschreibung
     */
    public static StartupArchive in(Path directory) {
        return new StartupArchive(Objects.requireNonNull(directory, "directory must not be null").resolve(FILE_NAME));
    }

    /**
     * Liefert die Optionen, mit denen ein Lauf das Archiv beim Beenden schreibt.
     *
     * @return JVM-Optionen für den Dump-Lauf
     */
    public List<String> dumpOptions() {
        return List.of("-XX:ArchiveClassesAtExit=" + file);
    }

    /**
     * Liefert die Optionen, mit denen ein Lauf das vorhandene Archiv nutzt.
     *
     * @return JVM-Optionen für den Nutzungslauf
     */
    public List<String> useOptions() {
        return List.of("-XX:SharedArchiveFile=" + file, "-Xshare:auto");
    }

    /**
     * Prüft, ob die Archivdatei vorhanden ist.
     *
     * @return {@code true}, wenn eine reguläre Datei am Pfad liegt
     */
    public boolean isPresent() {
        return Files.isRegularFile(file);
    }

    /**
     * Liefert die Nutzungsoptionen nur, wenn das Archiv existiert; sonst startet die JVM ohne Abbild.
     *
     * @return {@link #useOptions()} oder eine leere Liste
     */
    public List<String> launchOptions() {
        return isPresent() ? useOptions() : List.of();
    }
}
