package de.swfdtf.state;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Unterbrechungssichere Umschlüsselung von Bestands-Saves ({@code #2243}).
 *
 * <p>Jeder Slot ist ein {@link KeyedSaveContainer}. Die Rotation arbeitet je Slot per Copy-Verify-Swap: Klartext
 * mit dem alten Schlüssel öffnen, mit dem neuen in {@code <slot>.rot.tmp} versiegeln und {@code fsync}en, die
 * Temp-Datei zurücklesen und gegen den Klartext prüfen, dann per atomarem {@code rename} über den Slot legen.
 * Ein Abbruch an beliebiger Stelle lässt den Slot daher entweder unverändert (alter Schlüssel) oder vollständig
 * umgeschlüsselt (neuer Schlüssel); halbe Temp-Dateien werden beim nächsten Lauf entfernt. Solange alte
 * {@code keyId}s aktiv bleiben, ist jeder Slot lesbar.</p>
 */
public final class KeyRotationMigrator {

    /** Suffix der Temp-Datei während des Umschlüsselns. */
    public static final String TEMP_SUFFIX = ".rot.tmp";

    /** Phase innerhalb eines Slots (für Fortschritt und Fehlerinjektion). */
    public enum Phase {
        /** Slot gelesen und mit dem alten Schlüssel geöffnet. */
        READ,
        /** Neuer Container in die Temp-Datei geschrieben und synchronisiert. */
        TEMP_WRITTEN,
        /** Temp-Datei zurückgelesen und verifiziert. */
        VERIFIED,
        /** Temp-Datei atomar über den Slot gelegt. */
        SWAPPED
    }

    /** Rückruf nach jeder Phase; eine Ausnahme bricht die Rotation ab. */
    @FunctionalInterface
    public interface ProgressHook {

        /**
         * Wird nach Abschluss einer Phase aufgerufen.
         *
         * @param slotIndex Index des Slots in der Rotationsliste
         * @param slot      Slot-Datei
         * @param phase     abgeschlossene Phase
         * @throws IOException bricht die Rotation ab
         */
        void after(int slotIndex, Path slot, Phase phase) throws IOException;
    }

    /**
     * Ergebnis einer Rotation.
     *
     * @param rotated              umgeschlüsselte Slots
     * @param alreadyCurrent       Slots, die schon die Ziel-{@code keyId} trugen
     * @param staleTempFilesRemoved entfernte Reste eines abgebrochenen Laufs
     */
    public record Report(int rotated, int alreadyCurrent, int staleTempFilesRemoved) {
    }

    private final Map<Integer, byte[]> activeKeys;
    private final SecureRandom random;

    /**
     * Erzeugt einen Migrator.
     *
     * @param activeKeys aktive Schlüssel je {@code keyId} (alte und neue Version)
     * @param random     Zufallsquelle für Nonces
     */
    public KeyRotationMigrator(Map<Integer, byte[]> activeKeys, SecureRandom random) {
        this.activeKeys = new TreeMap<>(activeKeys);
        this.random = random;
    }

    /**
     * Liest einen Slot mit dem Schlüssel seiner Header-{@code keyId}.
     *
     * @param slot Slot-Datei
     * @return Klartext
     * @throws IOException              bei Lesefehlern
     * @throws GeneralSecurityException bei unbekannter {@code keyId} oder Manipulation
     */
    public byte[] read(Path slot) throws IOException, GeneralSecurityException {
        return KeyedSaveContainer.open(Files.readAllBytes(slot), activeKeys::get);
    }

    /**
     * Schreibt einen Slot atomar mit der angegebenen Schlüsselversion.
     *
     * @param slot      Slot-Datei
     * @param keyId     Schlüsselversion
     * @param plaintext Klartext
     * @throws IOException              bei Schreibfehlern
     * @throws GeneralSecurityException bei unbekannter {@code keyId}
     */
    public void write(Path slot, int keyId, byte[] plaintext) throws IOException, GeneralSecurityException {
        Path temp = tempFile(slot);
        writeDurably(temp, KeyedSaveContainer.seal(keyId, key(keyId), plaintext, random));
        swap(temp, slot);
    }

    /**
     * Schlüsselt alle Slots auf {@code newKeyId} um.
     *
     * @param slots    Slot-Dateien
     * @param newKeyId Ziel-Schlüsselversion
     * @return Bericht
     * @throws IOException              bei Ein-/Ausgabefehlern
     * @throws GeneralSecurityException bei unbekannten Schlüsseln oder fehlgeschlagener Verifikation
     */
    public Report rotate(List<Path> slots, int newKeyId) throws IOException, GeneralSecurityException {
        return rotate(slots, newKeyId, (i, s, p) -> { });
    }

    /**
     * Schlüsselt alle Slots auf {@code newKeyId} um und meldet jede Phase an {@code hook}.
     *
     * @param slots    Slot-Dateien
     * @param newKeyId Ziel-Schlüsselversion
     * @param hook     Fortschritts-/Fehlerinjektions-Rückruf
     * @return Bericht
     * @throws IOException              bei Ein-/Ausgabefehlern oder Abbruch durch {@code hook}
     * @throws GeneralSecurityException bei unbekannten Schlüsseln oder fehlgeschlagener Verifikation
     */
    public Report rotate(List<Path> slots, int newKeyId, ProgressHook hook)
            throws IOException, GeneralSecurityException {
        byte[] newKey = key(newKeyId);
        int stale = 0;
        for (Path slot : slots) {
            if (Files.deleteIfExists(tempFile(slot))) {
                stale++;
            }
        }
        int rotated = 0;
        int current = 0;
        for (int i = 0; i < slots.size(); i++) {
            Path slot = slots.get(i);
            byte[] container = Files.readAllBytes(slot);
            if (KeyedSaveContainer.keyId(container) == newKeyId) {
                KeyedSaveContainer.open(container, activeKeys::get);
                current++;
                continue;
            }
            byte[] plaintext = KeyedSaveContainer.open(container, activeKeys::get);
            hook.after(i, slot, Phase.READ);
            Path temp = tempFile(slot);
            writeDurably(temp, KeyedSaveContainer.seal(newKeyId, newKey, plaintext, random));
            hook.after(i, slot, Phase.TEMP_WRITTEN);
            byte[] written = Files.readAllBytes(temp);
            byte[] check = KeyedSaveContainer.open(written, activeKeys::get);
            if (KeyedSaveContainer.keyId(written) != newKeyId || !Arrays.equals(check, plaintext)) {
                Files.deleteIfExists(temp);
                throw new GeneralSecurityException("verification of re-keyed slot failed: " + slot);
            }
            hook.after(i, slot, Phase.VERIFIED);
            swap(temp, slot);
            rotated++;
            hook.after(i, slot, Phase.SWAPPED);
        }
        return new Report(rotated, current, stale);
    }

    /**
     * Pfad der Temp-Datei eines Slots.
     *
     * @param slot Slot-Datei
     * @return {@code <slot>.rot.tmp}
     */
    public static Path tempFile(Path slot) {
        return slot.resolveSibling(slot.getFileName() + TEMP_SUFFIX);
    }

    private byte[] key(int keyId) throws GeneralSecurityException {
        byte[] key = activeKeys.get(keyId);
        if (key == null) {
            throw new GeneralSecurityException("no active key for keyId " + keyId);
        }
        return key;
    }

    private static void writeDurably(Path target, byte[] data) throws IOException {
        try (FileChannel channel = FileChannel.open(target, StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
            ByteBuffer buffer = ByteBuffer.wrap(data);
            while (buffer.hasRemaining()) {
                channel.write(buffer);
            }
            channel.force(true);
        }
    }

    private static void swap(Path temp, Path slot) throws IOException {
        try {
            Files.move(temp, slot, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            throw new IOException("atomic rename unsupported for " + slot, e);
        }
    }
}
