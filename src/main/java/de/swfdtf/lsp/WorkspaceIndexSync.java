package de.swfdtf.lsp;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Verbindet einen Arbeitsbereich mit der Indexpersistenz und der Dateisystem-Beobachtung ({@code #5246}). Beim
 * Start ({@link #warmStart()}) wird der gespeicherte Index per Hash abgeglichen und für alle unveränderten Dateien
 * ohne Tokenisierung in den {@link ProjectIndex} übernommen; {@link #startWatching(Consumer)} beobachtet danach das
 * Dateisystem, {@link #persist()} schreibt geänderte Stände zurück.
 */
final class WorkspaceIndexSync implements AutoCloseable {

    private static final long QUIET_MILLIS = 150;

    private final Path root;
    private final Path indexFile;
    private final AnalysisDatabase db;
    private final ProjectIndex index;
    private IndexPersistence persistence;
    private WorkspaceWatcher watcher;

    /**
     * Erzeugt die Verbindung.
     *
     * @param root      Wurzel des Arbeitsbereichs
     * @param indexFile Indexdatei oder {@code null} ohne Persistenz
     * @param db        Analyse-Datenbank mit den geladenen Texten
     * @param index     Projektindex, der die wiederhergestellten Datei-Indizes erhält
     */
    WorkspaceIndexSync(Path root, Path indexFile, AnalysisDatabase db, ProjectIndex index) {
        this.root = root.toAbsolutePath().normalize();
        this.indexFile = indexFile;
        this.db = db;
        this.index = index;
    }

    /**
     * Gleicht den gespeicherten Index ab und übernimmt alle unveränderten Datei-Indizes.
     *
     * @return Bilanz des Abgleichs oder {@code null}, wenn der Index nicht verfügbar war (dann arbeitet der Server
     *         ohne Persistenz weiter)
     */
    IndexPersistence.Refresh warmStart() {
        if (indexFile == null) {
            return null;
        }
        try {
            persistence = IndexPersistence.open(indexFile);
            IndexPersistence.Refresh result = persistence.refresh(root);
            persistence.restoreInto(root, db::fileText, index::preload);
            return result;
        } catch (IOException | RuntimeException e) {
            persistence = null;
            return null;
        }
    }

    /**
     * Beginnt die Beobachtung des Dateisystems.
     *
     * @param onChange Empfänger der geänderten Pfade (Beobachter-Thread)
     * @return {@code true}, wenn die Beobachtung läuft
     */
    boolean startWatching(Consumer<Set<Path>> onChange) {
        try {
            watcher = new WorkspaceWatcher(root, QUIET_MILLIS, onChange);
            return true;
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    /** Schreibt den aktuellen Dateistand in den persistenten Index. */
    void persist() {
        if (persistence == null) {
            return;
        }
        try {
            persistence.refresh(root);
        } catch (IOException | RuntimeException e) {
            // Der Index ist nur ein Beschleuniger; ein Schreibfehler darf den Server nicht stören.
        }
    }

    /**
     * Liefert die Wurzel.
     *
     * @return Wurzel des Arbeitsbereichs
     */
    Path root() {
        return root;
    }

    @Override
    public void close() {
        if (watcher != null) {
            watcher.close();
            watcher = null;
        }
    }
}
