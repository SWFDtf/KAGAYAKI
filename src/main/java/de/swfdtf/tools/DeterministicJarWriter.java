package de.swfdtf.tools;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Schreibt JAR-/ZIP-Dateien deterministisch: sortierte Einträge, einheitlicher Zeitstempel aus
 * {@code SOURCE_DATE_EPOCH}, keine Zusatzattribute ({@code #2834}).
 *
 * <p>Der DOS-Zeitstempel wird so gewählt, dass die lokalen Felder der Zeitzone des Hosts den UTC-Feldern des
 * Epochenwerts entsprechen. Dadurch hängt die Ausgabe nicht von der Host-Zeitzone ab. Nicht abgedeckt: die
 * Kompressionsbibliothek (zlib-Version des Hosts) und die {@code jlink}-/{@code jpackage}-Flags; siehe Bericht
 * zu {@code #2834}. Die Datei wird atomar über eine Temp-Datei ersetzt.</p>
 */
public final class DeterministicJarWriter {

    private static final long DOS_EPOCH_MIN = 315_532_800L;

    private DeterministicJarWriter() {
    }

    /**
     * Liest {@code SOURCE_DATE_EPOCH} aus der Umgebung, sonst den übergebenen Rückfallwert.
     *
     * @param environmentValue Wert der Umgebungsvariable oder {@code null}
     * @param fallback         Rückfallwert in Sekunden seit der Epoche
     * @return Sekunden seit der Epoche
     * @throws IllegalArgumentException wenn der Wert keine nicht-negative Zahl ist
     */
    public static long sourceDateEpoch(String environmentValue, long fallback) {
        if (environmentValue == null || environmentValue.isBlank()) {
            return fallback;
        }
        long value = Long.parseLong(environmentValue.trim());
        if (value < DOS_EPOCH_MIN) {
            throw new IllegalArgumentException("SOURCE_DATE_EPOCH vor 1980: " + value);
        }
        return value;
    }

    /**
     * Schreibt die Einträge deterministisch in {@code target}.
     *
     * @param target       Zieldatei (wird atomar ersetzt)
     * @param entries      Eintragsname zu Inhalt; Namen mit führendem {@code /} oder {@code ..} werden abgelehnt
     * @param epochSeconds Zeitstempel aller Einträge
     * @throws IOException bei Schreibfehlern
     */
    public static void write(Path target, Map<String, byte[]> entries, long epochSeconds) throws IOException {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(entries, "entries");
        Path temp = target.resolveSibling(target.getFileName() + ".tmp");
        long millis = localMillisForUtcFields(epochSeconds);
        try (OutputStream file = new BufferedOutputStream(Files.newOutputStream(temp));
             ZipOutputStream zip = new ZipOutputStream(file)) {
            for (Map.Entry<String, byte[]> entry : new TreeMap<>(entries).entrySet()) {
                String name = entry.getKey();
                if (name.startsWith("/") || name.contains("..")) {
                    throw new IOException("Unzulässiger Eintragsname: " + name);
                }
                ZipEntry zipEntry = new ZipEntry(name);
                zipEntry.setTime(millis);
                zip.putNextEntry(zipEntry);
                zip.write(entry.getValue());
                zip.closeEntry();
            }
        }
        Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    private static long localMillisForUtcFields(long epochSeconds) {
        LocalDateTime utcFields = LocalDateTime.ofInstant(Instant.ofEpochSecond(epochSeconds), ZoneOffset.UTC);
        return utcFields.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }
}
