package de.swfdtf.liveops;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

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
     * Liefert alle gespeicherten Zeilen, die einer Installations-ID zugeordnet sind (Art. 15 DSGVO, {@code #5829}).
     *
     * @param installationId pseudonyme Installations-ID
     * @return zugeordnete Zeilen
     * @throws IOException bei Lesefehlern
     */
    default List<String> findByInstallationId(String installationId) throws IOException {
        Objects.requireNonNull(installationId, "installationId");
        List<String> matched = new ArrayList<>();
        for (String line : lines()) {
            if (matchesInstallationId(line, installationId)) {
                matched.add(line);
            }
        }
        return List.copyOf(matched);
    }

    /**
     * Entfernt alle gespeicherten Zeilen einer Installations-ID dauerhaft (Art. 17 DSGVO, {@code #5829}).
     *
     * @param installationId pseudonyme Installations-ID
     * @return Anzahl entfernter Zeilen
     * @throws IOException bei Schreibfehlern
     */
    default long deleteByInstallationId(String installationId) throws IOException {
        throw new UnsupportedOperationException("Löschen nach Installations-ID nicht unterstützt");
    }

    /**
     * Prüft, ob eine gespeicherte JSON-Zeile die angegebene {@code installationId} trägt.
     *
     * @param line           JSON-Zeile
     * @param installationId gesuchte Installations-ID
     * @return {@code true} bei exakter Übereinstimmung
     */
    static boolean matchesInstallationId(String line, String installationId) {
        try {
            JsonElement parsed = JsonParser.parseString(line);
            if (!parsed.isJsonObject()) {
                return false;
            }
            JsonObject obj = parsed.getAsJsonObject();
            JsonElement id = obj.get("installationId");
            return id != null && id.isJsonPrimitive() && id.getAsJsonPrimitive().isString()
                    && installationId.equals(id.getAsString());
        } catch (RuntimeException ignored) {
            return false;
        }
    }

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
        public synchronized List<String> findByInstallationId(String installationId) {
            Objects.requireNonNull(installationId, "installationId");
            return lines.stream().filter(line -> matchesInstallationId(line, installationId)).toList();
        }

        @Override
        public synchronized long deleteByInstallationId(String installationId) {
            Objects.requireNonNull(installationId, "installationId");
            int before = lines.size();
            lines.removeIf(line -> matchesInstallationId(line, installationId));
            return before - lines.size();
        }

        @Override
        public void close() {
            // nichts zu schließen
        }
    }

    /** Anhängende Datei, eine Zeile je Ereignis (Append-only). */
    final class FileStore implements EventStore {

        private final Path file;
        private BufferedWriter writer;
        private long count;

        /**
         * Öffnet die Datei zum Anhängen; sie wird bei Bedarf angelegt.
         *
         * @param file Zieldatei
         * @throws IOException wenn die Datei nicht geöffnet werden kann
         */
        public FileStore(Path file) throws IOException {
            this.file = Objects.requireNonNull(file, "file");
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
        public synchronized List<String> findByInstallationId(String installationId) throws IOException {
            Objects.requireNonNull(installationId, "installationId");
            writer.flush();
            if (!Files.isRegularFile(file)) {
                return List.of();
            }
            List<String> matched = new ArrayList<>();
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                if (matchesInstallationId(line, installationId)) {
                    matched.add(line);
                }
            }
            return List.copyOf(matched);
        }

        @Override
        public synchronized long deleteByInstallationId(String installationId) throws IOException {
            Objects.requireNonNull(installationId, "installationId");
            writer.flush();
            writer.close();
            List<String> all = Files.isRegularFile(file)
                    ? Files.readAllLines(file, StandardCharsets.UTF_8)
                    : List.of();
            List<String> kept = new ArrayList<>(all.size());
            long deleted = 0L;
            for (String line : all) {
                if (matchesInstallationId(line, installationId)) {
                    deleted++;
                } else {
                    kept.add(line);
                }
            }
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.write(tmp, kept, StandardCharsets.UTF_8);
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            count = kept.size();
            writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            return deleted;
        }

        @Override
        public synchronized void close() throws IOException {
            writer.close();
        }
    }
}
