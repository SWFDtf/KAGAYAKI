package de.swfdtf.tools;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

/**
 * Änderungserkennung für das drahtlose Hot-Reload auf Mobilgeräten ({@code #5489}).
 *
 * <p>Erzeugt aus einem Verzeichnis einen Snapshot ({@code relativer Pfad -> SHA-256}) und ermittelt daraus,
 * welche Dateien hinzugekommen, geändert oder entfernt wurden. Nur die geänderten Dateien sollen anschließend
 * an das Gerät gesendet werden.</p>
 *
 * <p>Der WebSocket-Transport und das Einspielen auf einem laufenden Mobil-Build sind hier nicht enthalten.
 * Das Akzeptanzkriterium (Änderung auf dem Gerät in unter 2 s) braucht ein echtes Gerät im selben Netz.</p>
 */
public final class HotReloadChangeSet {

    /** Art einer Änderung. */
    public enum Kind {
        /** Datei neu hinzugekommen. */
        ADDED,
        /** Datei geändert. */
        CHANGED,
        /** Datei entfernt. */
        REMOVED
    }

    /**
     * Eine Dateiänderung.
     *
     * @param path relativer Pfad mit {@code /} als Trenner
     * @param kind Art der Änderung
     */
    public record Change(String path, Kind kind) {
    }

    private HotReloadChangeSet() {
    }

    /**
     * Erstellt einen Snapshot aller regulären Dateien unterhalb der Wurzel.
     *
     * <p>Versteckte Verzeichnisse werden übersprungen.</p>
     *
     * @param root Projekt- oder Asset-Wurzel
     * @return sortierte Zuordnung relativer Pfad zu SHA-256 in Hex
     * @throws IOException wenn eine Datei nicht gelesen werden kann
     */
    public static Map<String, String> snapshot(Path root) throws IOException {
        Path base = root.toAbsolutePath().normalize();
        Map<String, String> hashes = new TreeMap<>();
        try (Stream<Path> walk = Files.walk(base)) {
            List<Path> files = walk.filter(Files::isRegularFile)
                    .filter(p -> !isHidden(base.relativize(p)))
                    .toList();
            for (Path file : files) {
                String relative = base.relativize(file).toString().replace('\\', '/');
                hashes.put(relative, sha256Hex(Files.readAllBytes(file)));
            }
        }
        return hashes;
    }

    /**
     * Vergleicht zwei Snapshots.
     *
     * @param before Snapshot vor der Änderung
     * @param after  Snapshot nach der Änderung
     * @return Änderungen, sortiert nach Pfad; leer, wenn nichts geändert wurde
     */
    public static List<Change> diff(Map<String, String> before, Map<String, String> after) {
        List<Change> changes = new ArrayList<>();
        for (Map.Entry<String, String> entry : after.entrySet()) {
            String previous = before.get(entry.getKey());
            if (previous == null) {
                changes.add(new Change(entry.getKey(), Kind.ADDED));
            } else if (!previous.equals(entry.getValue())) {
                changes.add(new Change(entry.getKey(), Kind.CHANGED));
            }
        }
        for (String path : before.keySet()) {
            if (!after.containsKey(path)) {
                changes.add(new Change(path, Kind.REMOVED));
            }
        }
        changes.sort(Comparator.comparing(Change::path));
        return changes;
    }

    private static boolean isHidden(Path relative) {
        for (int i = 0; i < relative.getNameCount(); i++) {
            if (relative.getName(i).toString().startsWith(".")) {
                return true;
            }
        }
        return false;
    }

    private static String sha256Hex(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 ist auf jeder Java-21-Laufzeit verfügbar", e);
        }
    }
}
