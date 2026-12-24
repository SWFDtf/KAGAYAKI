package de.swfdtf.state;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Account-weite Profil-Datei für Achievements ({@code #4051}): Unlock-Zeitstempel und inkrementelle
 * Fortschrittszähler in einer eigenen JSON-Datei, getrennt von Spielständen ({@code .ksav}) und vom
 * {@link PersistentState}. Das Löschen eines Save-Slots (oder des ganzen Save-Ordners) berührt die Datei nie.
 *
 * <p>Jede Änderung wird atomar ({@code .tmp} + Rename) geschrieben. Thread-sicher.</p>
 */
public final class AchievementProfileStore {

    /** Aktuelle Dateiformat-Version. */
    public static final int FORMAT_VERSION = 1;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** Serialisierte Form der Datei. */
    private static final class Data {
        int version = FORMAT_VERSION;
        Map<String, Long> unlocked = new LinkedHashMap<>();
        Map<String, Long> progress = new LinkedHashMap<>();
    }

    private final Path file;
    private final Data data;

    private AchievementProfileStore(Path file, Data data) {
        this.file = file;
        this.data = data;
    }

    /**
     * Lädt die Profil-Datei oder legt ein leeres Profil an, wenn sie noch nicht existiert.
     *
     * @param file Pfad der Profil-Datei (Elternordner wird beim Speichern angelegt)
     * @return geladenes Profil
     * @throws IOException wenn die vorhandene Datei nicht gelesen oder geparst werden kann
     */
    public static AchievementProfileStore open(Path file) throws IOException {
        Objects.requireNonNull(file, "file");
        Data data = new Data();
        if (Files.isRegularFile(file)) {
            try {
                String json = StandardCharsets.UTF_8.newDecoder()
                        .decode(ByteBuffer.wrap(Files.readAllBytes(file))).toString();
                Data parsed = GSON.fromJson(json, Data.class);
                if (parsed != null) {
                    data = parsed;
                    if (data.unlocked == null) {
                        data.unlocked = new LinkedHashMap<>();
                    }
                    if (data.progress == null) {
                        data.progress = new LinkedHashMap<>();
                    }
                }
            } catch (com.google.gson.JsonParseException e) {
                throw new IOException("corrupt achievement profile: " + file, e);
            }
        }
        return new AchievementProfileStore(file, data);
    }

    /**
     * Pfad der Profil-Datei.
     *
     * @return Dateipfad
     */
    public Path file() {
        return file;
    }

    /**
     * Prüft, ob ein Achievement im Profil freigeschaltet ist.
     *
     * @param id Achievement-ID
     * @return {@code true} wenn freigeschaltet
     */
    public synchronized boolean isUnlocked(String id) {
        return data.unlocked.containsKey(id);
    }

    /**
     * Unlock-Zeitpunkt eines Achievements.
     *
     * @param id Achievement-ID
     * @return Zeitstempel oder leer, wenn nicht freigeschaltet
     */
    public synchronized Optional<Instant> unlockTime(String id) {
        Long millis = data.unlocked.get(id);
        return millis == null ? Optional.empty() : Optional.of(Instant.ofEpochMilli(millis));
    }

    /**
     * Schaltet ein Achievement frei und speichert sofort; ein bereits freigeschaltetes bleibt unverändert.
     *
     * @param id Achievement-ID
     * @param at Zeitpunkt der Freischaltung
     * @return {@code true} wenn neu freigeschaltet
     */
    public synchronized boolean unlock(String id, Instant at) {
        if (data.unlocked.containsKey(id)) {
            return false;
        }
        data.unlocked.put(id, at.toEpochMilli());
        save();
        return true;
    }

    /**
     * Aktueller Fortschrittszähler.
     *
     * @param id Achievement-ID
     * @return Zähler (0, wenn unbekannt)
     */
    public synchronized long progress(String id) {
        return data.progress.getOrDefault(id, 0L);
    }

    /**
     * Setzt den Fortschrittszähler und speichert.
     *
     * @param id    Achievement-ID
     * @param value neuer Zähler
     */
    public synchronized void setProgress(String id, long value) {
        data.progress.put(id, value);
        save();
    }

    /**
     * Unveränderliche Kopie aller Unlock-Zeitstempel (Epoch-Millis).
     *
     * @return Map ID auf Zeitstempel
     */
    public synchronized Map<String, Long> unlockedSnapshot() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(data.unlocked));
    }

    private void save() {
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            try (Writer out = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
                out.write(GSON.toJson(data));
            }
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("cannot write achievement profile " + file, e);
        }
    }
}
