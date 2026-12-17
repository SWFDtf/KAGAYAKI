package de.swfdtf.liveops;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Speicher für validierte Ingest-Zeilen ({@code #5835}). Konfigurierbar: Arbeitsspeicher oder anhängende Datei.
 */
public interface EventStore extends AutoCloseable {

    /**
     * Hängt eine bereits validierte Zeile an.
     *
     * @param line validierte Zeile ohne Zeilenumbruch
     * @throws IOException bei Schreibfehlern
     */
    void append(String line) throws IOException;

    /**
     * Schreibt ausstehende Zeilen auf den Datenträger.
     *
     * @throws IOException bei Schreibfehlern
     */
    void flush() throws IOException;

    /**
     * Anzahl gespeicherter Zeilen.
     *
     * @return Anzahl
     */
    long count();

    /**
     * Gibt alle gespeicherten Zeilen zurück (nur für Speicher im Arbeitsspeicher und Tests).
     *
     * @return Kopie der Zeilen
     */
    List<String> lines();

    /**
     * Schließt den Speicher.
     *
     * @throws IOException bei Schreibfehlern
     */
    @Override
    void close() throws IOException;

    /** Speicher im Arbeitsspeicher. */
    final class MemoryStore implements EventStore {

        private final List<String> lines = new ArrayList<>();

        /** Erstellt einen leeren Speicher. */
        public MemoryStore() {
            // leer
        }

        @Override
        public synchronized void append(String line) {
            lines.add(line);
        }

        @Override
        public void flush() {
            // nichts zu schreiben
        }

        @Override
        public synchronized long count() {
            return lines.size();
        }

        @Override
        public synchronized List<String> lines() {
            return List.copyOf(lines);
        }

        @Override
        public void close() {
            // nichts zu schließen
        }
    }

    /** Anhängende Datei, eine Zeile je Ereignis (Append-only). */
    final class FileStore implements EventStore {

        private final BufferedWriter writer;
        private long count;

        /**
         * Öffnet die Datei zum Anhängen; sie wird bei Bedarf angelegt.
         *
         * @param file Zieldatei
         * @throws IOException wenn die Datei nicht geöffnet werden kann
         */
        public FileStore(Path file) throws IOException {
            this.writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        }

        @Override
        public synchronized void append(String line) throws IOException {
            writer.write(line);
            writer.write('\n');
            count++;
        }

        @Override
        public synchronized void flush() throws IOException {
            writer.flush();
        }

        @Override
        public synchronized long count() {
            return count;
        }

        @Override
        public List<String> lines() {
            throw new UnsupportedOperationException("Dateispeicher liefert keine Zeilen zurück");
        }

        @Override
        public synchronized void close() throws IOException {
            writer.close();
        }
    }
}
