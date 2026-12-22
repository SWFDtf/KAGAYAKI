package de.swfdtf.platform;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;

/**
 * Datei- und Ordnerauswahl über das Betriebssystem ({@code #5454}, {@code #5453}).
 *
 * <p>Alle Methoden blockieren, bis der Nutzer auswählt oder abbricht, und gehören deshalb nicht auf den Render-
 * oder Hauptthread. Ein Abbruch ist keine Ausnahme, sondern ein leeres Ergebnis.</p>
 */
public interface FileDialog {

    /**
     * Zeigt einen Öffnen-Dialog.
     *
     * @param title    Titel
     * @param startDir Startordner oder {@code null}
     * @param filter   Dateifilter oder {@code null} für alle Dateien
     * @return gewählte Datei oder leer bei Abbruch
     * @throws IOException wenn der Dialog nicht angezeigt werden konnte
     */
    Optional<Path> openFile(String title, Path startDir, FileDialogFilter filter) throws IOException;

    /**
     * Zeigt einen Speichern-Dialog.
     *
     * @param title    Titel
     * @param startDir Startordner oder {@code null}
     * @param filter   Dateifilter oder {@code null}
     * @return Zieldatei oder leer bei Abbruch
     * @throws IOException wenn der Dialog nicht angezeigt werden konnte
     */
    Optional<Path> saveFile(String title, Path startDir, FileDialogFilter filter) throws IOException;

    /**
     * Zeigt einen Ordner-Dialog.
     *
     * @param title    Titel
     * @param startDir Startordner oder {@code null}
     * @return gewählter Ordner oder leer bei Abbruch
     * @throws IOException wenn der Dialog nicht angezeigt werden konnte
     */
    Optional<Path> chooseDirectory(String title, Path startDir) throws IOException;
}
