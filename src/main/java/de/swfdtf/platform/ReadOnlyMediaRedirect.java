package de.swfdtf.platform;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

/**
 * Wählt das Verzeichnis für Spielstände und Caches, wenn das Spiel von schreibgeschützten Medien läuft
 * ({@code #5597}).
 *
 * <p>Ist das App-Verzeichnis beschreibbar, bleibt es unverändert. Andernfalls (z. B. ein schreibgeschütztes
 * Disk-Image oder eine CD) wird das Benutzerverzeichnis verwendet, das {@link UserDirs} liefert.</p>
 */
public final class ReadOnlyMediaRedirect {

    private ReadOnlyMediaRedirect() {
    }

    /**
     * Ermittelt das beschreibbare Dateiverzeichnis.
     *
     * @param appFilesDir    Dateiverzeichnis neben dem Spiel; bevorzugt, wenn beschreibbar
     * @param userFilesDir   Ausweichverzeichnis im Benutzerprofil
     * @return {@code appFilesDir}, wenn dort geschrieben werden kann, sonst {@code userFilesDir} (angelegt)
     * @throws IOException wenn das Ausweichverzeichnis nicht angelegt werden kann
     */
    public static Path resolve(Path appFilesDir, Path userFilesDir) throws IOException {
        Objects.requireNonNull(appFilesDir, "appFilesDir");
        Objects.requireNonNull(userFilesDir, "userFilesDir");
        if (Files.isDirectory(appFilesDir) && Files.isWritable(appFilesDir)) {
            return appFilesDir;
        }
        return Files.createDirectories(userFilesDir);
    }
}
