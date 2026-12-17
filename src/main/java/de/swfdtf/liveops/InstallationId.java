package de.swfdtf.liveops;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Rotierbare pseudonyme Installations-ID ({@code #5828}).
 *
 * <p>Die ID ist eine zufällige UUID (Version 4, aus {@link java.security.SecureRandom}) ohne Bezug zu Hardware, Konto
 * oder Netzwerk. Sie wird in einer Textdatei gehalten und kann jederzeit über {@link #reset()} ersetzt werden; die
 * alte ID wird danach nicht mehr verwendet.
 */
public final class InstallationId {

    private static final Pattern UUID_V4 =
            Pattern.compile("[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}");

    private final Path file;
    private volatile String value;

    private InstallationId(Path file, String value) {
        this.file = file;
        this.value = value;
    }

    /**
     * Lädt die gespeicherte ID oder erzeugt und speichert eine neue, wenn keine gültige vorhanden ist.
     *
     * @param file Speicherdatei der ID
     * @return ID-Verwaltung
     * @throws IOException bei Lese- oder Schreibfehlern
     */
    public static InstallationId loadOrCreate(Path file) throws IOException {
        Objects.requireNonNull(file, "file");
        if (Files.isRegularFile(file)) {
            String stored = Files.readString(file, StandardCharsets.UTF_8).strip();
            if (UUID_V4.matcher(stored).matches()) {
                return new InstallationId(file, stored);
            }
        }
        String fresh = newValue();
        persist(file, fresh);
        return new InstallationId(file, fresh);
    }

    /**
     * Liefert die aktuelle ID.
     *
     * @return ID im UUID-Format
     */
    public String value() {
        return value;
    }

    /**
     * Ersetzt die ID durch eine neue, zufällige. Die neue ID wird sofort gespeichert und ist ab dann die einzige
     * gültige.
     *
     * @return neue ID
     * @throws IOException bei Schreibfehlern; die alte ID bleibt dann gültig
     */
    public synchronized String reset() throws IOException {
        String fresh = newValue();
        persist(file, fresh);
        value = fresh;
        return fresh;
    }

    private static String newValue() {
        return UUID.randomUUID().toString();
    }

    private static void persist(Path file, String id) throws IOException {
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(tmp, id + System.lineSeparator(), StandardCharsets.UTF_8);
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }
}
