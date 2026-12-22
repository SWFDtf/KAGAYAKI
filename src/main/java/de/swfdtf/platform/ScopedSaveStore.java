package de.swfdtf.platform;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Android-Spielstandspeicher im App-spezifischen Speicher (Scoped Storage) mit Export über das Storage Access
 * Framework ({@code #5471}).
 *
 * <p>Spielstände liegen unter {@code <filesDir>/}{@value #SAVES_DIR}{@code /<slot>.sav}; dort greift das
 * Auto-Backup gemäß {@link AndroidBackupRules}. Geschrieben wird atomar (temporäre Datei, dann Verschieben), damit
 * ein Backup nie einen halben Stand erfasst. Slot-Namen sind auf {@code [A-Za-z0-9_-]} beschränkt (kein
 * Pfadausbruch). Der Export schreibt alle Stände als ZIP in einen vom SAF gelieferten {@link OutputStream}
 * (Ergebnis von {@code ACTION_CREATE_DOCUMENT}). Nicht thread-sicher je Instanz.</p>
 */
public final class ScopedSaveStore {

    /** Unterverzeichnis der Spielstände im App-Dateiverzeichnis. */
    public static final String SAVES_DIR = "saves";

    private final Path savesDir;

    /**
     * Erzeugt den Speicher.
     *
     * @param filesDir App-spezifisches Dateiverzeichnis ({@code Context.getFilesDir()})
     * @throws IOException wenn das Verzeichnis nicht angelegt werden kann
     */
    public ScopedSaveStore(Path filesDir) throws IOException {
        this.savesDir = Files.createDirectories(Objects.requireNonNull(filesDir, "filesDir").resolve(SAVES_DIR));
    }

    private Path file(String slot) {
        if (slot == null || !slot.matches("[A-Za-z0-9_-]{1,64}")) {
            throw new IllegalArgumentException("Ungueltiger Slot: " + slot);
        }
        return savesDir.resolve(slot + ".sav");
    }

    /**
     * Speichert einen Spielstand atomar.
     *
     * @param slot Slot-Kennung
     * @param data Daten
     * @throws IOException bei Schreibfehlern
     */
    public void save(String slot, byte[] data) throws IOException {
        Path target = file(slot);
        Path tmp = savesDir.resolve(slot + ".tmp");
        Files.write(tmp, data);
        Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    /**
     * Lädt einen Spielstand.
     *
     * @param slot Slot-Kennung
     * @return Daten oder {@code null}, wenn nicht vorhanden
     * @throws IOException bei Lesefehlern
     */
    public byte[] load(String slot) throws IOException {
        Path file = file(slot);
        return Files.exists(file) ? Files.readAllBytes(file) : null;
    }

    /**
     * Alle Slots, sortiert.
     *
     * @return Slot-Kennungen
     * @throws IOException bei Lesefehlern
     */
    public List<String> slots() throws IOException {
        try (Stream<Path> files = Files.list(savesDir)) {
            return files.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".sav"))
                    .map(n -> n.substring(0, n.length() - 4)).sorted().toList();
        }
    }

    /**
     * Exportiert alle Spielstände als ZIP in einen SAF-Stream.
     *
     * @param out Ziel aus {@code ACTION_CREATE_DOCUMENT}; wird nicht geschlossen
     * @throws IOException bei Schreibfehlern
     */
    public void exportTo(OutputStream out) throws IOException {
        ZipOutputStream zip = new ZipOutputStream(out);
        for (String slot : slots()) {
            zip.putNextEntry(new ZipEntry(slot + ".sav"));
            zip.write(Files.readAllBytes(file(slot)));
            zip.closeEntry();
        }
        zip.finish();
    }
}
