package de.swfdtf.graphics;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Portables Post-FX-Paket im Format {@code .kfx} (#1566): ZIP-Container mit GLSL-Shadern, LUTs, Noise-Texturen und
 * RenderGraph-Metadaten.
 *
 * <p>Jedes Paket enthält eine Manifest-Datei {@value #MANIFEST} mit SHA-256-Prüfsummen aller übrigen Einträge.
 * Beim Laden wird jeder Eintrag gegen das Manifest geprüft. Fehlt ein Eintrag, ist er verändert oder kommt
 * ein unbekannter Eintrag hinzu, wird das Paket mit dem Diagnosecode {@value #DIAGNOSTIC_CODE} abgelehnt. Die
 * Prüfsummen erkennen Manipulation, sind aber keine kryptografische Signatur mit Schlüssel.</p>
 */
public final class FxBundleArchive {

    /** Diagnosecode für ein manipuliertes oder unvollständiges Paket. */
    public static final String DIAGNOSTIC_CODE = "KGY-FX-403";

    /** Name der Manifest-Datei innerhalb des Pakets. */
    public static final String MANIFEST = "MANIFEST.SHA256";

    /** Maximale Anzahl Einträge, die beim Laden akzeptiert werden. */
    private static final int MAX_ENTRIES = 1024;

    /** Maximale Gesamtgröße der entpackten Daten in Bytes. */
    private static final long MAX_TOTAL_BYTES = 64L * 1024L * 1024L;

    private FxBundleArchive() {
    }

    /**
     * Schreibt ein Paket mit den übergebenen Einträgen und einem Manifest mit deren SHA-256-Prüfsummen.
     *
     * @param target  Zieldatei, wird überschrieben
     * @param entries Einträge als Pfad im Paket und Inhalt; Pfade ohne {@code ..} und ohne führenden Schrägstrich
     * @throws IOException              bei Schreibfehlern
     * @throws IllegalArgumentException bei ungültigen Eintragsnamen oder zu vielen Einträgen
     */
    public static void write(Path target, Map<String, byte[]> entries) throws IOException {
        if (entries.size() > MAX_ENTRIES) {
            throw new IllegalArgumentException("Zu viele Einträge: " + entries.size());
        }
        TreeMap<String, byte[]> sorted = new TreeMap<>();
        for (Map.Entry<String, byte[]> e : entries.entrySet()) {
            checkName(e.getKey());
            sorted.put(e.getKey(), e.getValue());
        }
        StringBuilder manifest = new StringBuilder("kfx 1\n");
        for (Map.Entry<String, byte[]> e : sorted.entrySet()) {
            manifest.append(sha256Hex(e.getValue())).append("  ").append(e.getKey()).append('\n');
        }
        try (OutputStream file = Files.newOutputStream(target);
                ZipOutputStream zip = new ZipOutputStream(file)) {
            zip.putNextEntry(new ZipEntry(MANIFEST));
            zip.write(manifest.toString().getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
            for (Map.Entry<String, byte[]> e : sorted.entrySet()) {
                zip.putNextEntry(new ZipEntry(e.getKey()));
                zip.write(e.getValue());
                zip.closeEntry();
            }
        }
    }

    /**
     * Liest ein Paket und prüft jeden Eintrag gegen das Manifest.
     *
     * @param source Paketdatei
     * @return Einträge ohne Manifest
     * @throws IOException           bei Lesefehlern
     * @throws IllegalStateException mit Diagnosecode {@value #DIAGNOSTIC_CODE}, wenn die Prüfung fehlschlägt
     */
    public static Map<String, byte[]> read(Path source) throws IOException {
        Map<String, byte[]> entries = new LinkedHashMap<>();
        long total = 0;
        try (InputStream file = Files.newInputStream(source);
                ZipInputStream zip = new ZipInputStream(file)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (entries.size() >= MAX_ENTRIES) {
                    throw new IllegalStateException(DIAGNOSTIC_CODE + ": zu viele Einträge");
                }
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                byte[] chunk = new byte[8192];
                int n;
                while ((n = zip.read(chunk)) > 0) {
                    total += n;
                    if (total > MAX_TOTAL_BYTES) {
                        throw new IllegalStateException(DIAGNOSTIC_CODE + ": Paket zu groß");
                    }
                    bytes.write(chunk, 0, n);
                }
                entries.put(entry.getName(), bytes.toByteArray());
            }
        }
        byte[] manifestBytes = entries.remove(MANIFEST);
        if (manifestBytes == null) {
            throw new IllegalStateException(DIAGNOSTIC_CODE + ": Manifest fehlt");
        }
        Map<String, String> expected = parseManifest(new String(manifestBytes, StandardCharsets.UTF_8));
        for (String name : entries.keySet()) {
            if (!expected.containsKey(name)) {
                throw new IllegalStateException(DIAGNOSTIC_CODE + ": nicht im Manifest: " + name);
            }
        }
        for (Map.Entry<String, String> e : expected.entrySet()) {
            byte[] data = entries.get(e.getKey());
            if (data == null) {
                throw new IllegalStateException(DIAGNOSTIC_CODE + ": Eintrag fehlt: " + e.getKey());
            }
            if (!sha256Hex(data).equals(e.getValue())) {
                throw new IllegalStateException(DIAGNOSTIC_CODE + ": Prüfsumme stimmt nicht: " + e.getKey());
            }
        }
        return entries;
    }

    /**
     * Liest das Manifest in Zuordnung von Pfad zu Prüfsumme.
     *
     * @param text Manifest-Text
     * @return Pfad zu Prüfsumme in Kleinbuchstaben
     */
    private static Map<String, String> parseManifest(String text) {
        Map<String, String> out = new LinkedHashMap<>();
        String[] lines = text.split("\n");
        if (lines.length == 0 || !"kfx 1".equals(lines[0].strip())) {
            throw new IllegalStateException(DIAGNOSTIC_CODE + ": Manifest-Version unbekannt");
        }
        for (int i = 1; i < lines.length; i++) {
            String line = lines[i];
            if (line.isBlank()) {
                continue;
            }
            int sep = line.indexOf("  ");
            if (sep != 64) {
                throw new IllegalStateException(DIAGNOSTIC_CODE + ": Manifest-Zeile ungültig");
            }
            out.put(line.substring(sep + 2), line.substring(0, sep));
        }
        return out;
    }

    /**
     * Prüft einen Eintragsnamen auf Pfadausbruch und Konflikte mit dem Manifest.
     *
     * @param name Eintragsname
     */
    private static void checkName(String name) {
        if (name == null || name.isEmpty() || name.startsWith("/") || name.contains("..") || name.contains("\\")
                || MANIFEST.equals(name)) {
            throw new IllegalArgumentException("Ungültiger Eintragsname: " + name);
        }
    }

    /**
     * Berechnet die SHA-256-Prüfsumme als Kleinbuchstaben-Hex.
     *
     * @param data Bytes
     * @return 64 Hexzeichen
     */
    static String sha256Hex(byte[] data) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(data);
            StringBuilder hex = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                hex.append(Character.forDigit((b >> 4) & 0xF, 16)).append(Character.forDigit(b & 0xF, 16));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 nicht verfügbar", e);
        }
    }
}
