package de.swfdtf.lsp;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Persistenter Cache für Diagnose-Abfragen zwischen Sitzungen ({@code #5330}). Je Datei werden die berechneten
 * Diagnosen zusammen mit einem Revisions-Fingerabdruck des gesamten Arbeitsbereichs gespeichert. Der Fingerabdruck
 * (siehe {@link #fingerprint(AnalysisDatabase)}) umfasst Dateinamen und Inhalts-Hashes aller Dateien, daher wird ein
 * Eintrag bei jeder Änderung irgendeiner Datei ungültig; so bleiben auch Abhängigkeiten zwischen Dateien (fehlende
 * Assets, Lokalisierung) korrekt. Der Cache trägt Dateiformat und Analyse-Revision im Dateikopf; passt einer dieser
 * Werte nicht oder ist die Datei beschädigt, startet der Cache leer.
 *
 * <p>Die Datei wird atomar ersetzt. Das Speichern ist eine Optimierung: Fehler werden als {@code false} gemeldet und
 * nicht als Ausnahme geworfen.</p>
 */
final class QueryCacheSnapshot {

    /** Kennung am Dateianfang ({@code KQCS}). */
    private static final int MAGIC = 0x4B514353;

    /** Version des Dateiformats; abweichende Versionen werden verworfen. */
    static final int FORMAT_VERSION = 1;

    /**
     * Revision der Diagnose-Logik. Bei jeder Änderung, die Diagnosen anders berechnet, hochzählen; sonst würden
     * gespeicherte Ergebnisse älterer Versionen übernommen. Das Paket {@code lsp} hängt nicht von {@code core} ab,
     * daher steht die Engine-Version hier nicht.
     */
    static final String ANALYSIS_REVISION = "lsp-diagnostics-1";

    /** Dateiname im Index-Verzeichnis des Servers. */
    static final String FILE_NAME = "query-cache.kqc";

    private static final int MAX_STRING_BYTES = 1 << 20;
    private static final int MAX_COUNT = 1 << 24;
    private static final int HASH_BYTES = 32;

    /**
     * Eintrag einer Datei.
     *
     * @param fingerprint Revisions-Fingerabdruck, unter dem die Diagnosen berechnet wurden
     * @param diagnostics Diagnosen
     */
    private record Entry(byte[] fingerprint, List<AnalysisDatabase.Diagnostic> diagnostics) {
    }

    private final Path file;
    private final Map<String, Entry> entries = new TreeMap<>();
    private boolean dirty;

    private QueryCacheSnapshot(Path file) {
        this.file = file;
    }

    /**
     * Öffnet den Cache aus seiner Datei. Fehlt die Datei oder passt sie nicht zu Format und Engine-Version, beginnt der
     * Cache leer.
     *
     * @param file Pfad der Cache-Datei
     * @return geöffneter Cache
     */
    static QueryCacheSnapshot open(Path file) {
        QueryCacheSnapshot snapshot = new QueryCacheSnapshot(file);
        if (!Files.isRegularFile(file)) {
            return snapshot;
        }
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(file)))) {
            if (in.readInt() != MAGIC || in.readInt() != FORMAT_VERSION
                    || !ANALYSIS_REVISION.equals(readString(in))) {
                return snapshot;
            }
            int count = readCount(in);
            for (int i = 0; i < count; i++) {
                String uri = readString(in);
                byte[] fingerprint = in.readNBytes(HASH_BYTES);
                if (fingerprint.length != HASH_BYTES) {
                    throw new IOException("Abgeschnittener Eintrag");
                }
                int n = readCount(in);
                List<AnalysisDatabase.Diagnostic> diagnostics = new ArrayList<>(n);
                for (int j = 0; j < n; j++) {
                    diagnostics.add(readDiagnostic(in));
                }
                snapshot.entries.put(uri, new Entry(fingerprint, diagnostics));
            }
        } catch (IOException | RuntimeException e) {
            snapshot.entries.clear();
        }
        return snapshot;
    }

    /**
     * Liefert die gespeicherten Diagnosen, wenn sie unter dem aktuellen Fingerabdruck berechnet wurden.
     *
     * @param uri         Dokument-URI
     * @param fingerprint aktueller Revisions-Fingerabdruck
     * @return Diagnosen oder leer bei Fehlzugriff
     */
    synchronized Optional<List<AnalysisDatabase.Diagnostic>> lookup(String uri, byte[] fingerprint) {
        Entry entry = entries.get(uri);
        if (entry == null || !Arrays.equals(entry.fingerprint(), fingerprint)) {
            return Optional.empty();
        }
        return Optional.of(List.copyOf(entry.diagnostics()));
    }

    /**
     * Speichert die Diagnosen einer Datei unter dem Fingerabdruck.
     *
     * @param uri         Dokument-URI
     * @param fingerprint Revisions-Fingerabdruck der Berechnung
     * @param diagnostics Diagnosen
     */
    synchronized void store(String uri, byte[] fingerprint, List<AnalysisDatabase.Diagnostic> diagnostics) {
        entries.put(uri, new Entry(fingerprint.clone(), List.copyOf(diagnostics)));
        dirty = true;
    }

    /**
     * Schreibt den Cache atomar auf Platte, wenn sich seit dem Öffnen etwas geändert hat.
     *
     * @return {@code true} bei Erfolg oder ohne Änderung, {@code false} bei einem Schreibfehler
     */
    synchronized boolean save() {
        if (!dirty) {
            return true;
        }
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (DataOutputStream out = new DataOutputStream(
                    new BufferedOutputStream(Files.newOutputStream(tmp)))) {
                out.writeInt(MAGIC);
                out.writeInt(FORMAT_VERSION);
                writeString(out, ANALYSIS_REVISION);
                out.writeInt(entries.size());
                for (Map.Entry<String, Entry> e : entries.entrySet()) {
                    writeString(out, e.getKey());
                    out.write(e.getValue().fingerprint());
                    out.writeInt(e.getValue().diagnostics().size());
                    for (AnalysisDatabase.Diagnostic d : e.getValue().diagnostics()) {
                        writeDiagnostic(out, d);
                    }
                }
            }
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            dirty = false;
            return true;
        } catch (IOException e) {
            try {
                Files.deleteIfExists(tmp);
            } catch (IOException ignored) {
                // Aufräumen ist nur Hygiene; der alte Cache bleibt in jedem Fall gültig.
            }
            return false;
        }
    }

    /**
     * Berechnet den Revisions-Fingerabdruck des Arbeitsbereichs: SHA-256 über alle Dateinamen und die Hashes ihrer
     * Inhalte in sortierter Reihenfolge.
     *
     * @param db Analysedatenbank
     * @return 32 Byte Fingerabdruck
     */
    static byte[] fingerprint(AnalysisDatabase db) {
        MessageDigest md = digest();
        for (Map.Entry<String, String> e : textsOf(db).entrySet()) {
            md.update(e.getKey().getBytes(StandardCharsets.UTF_8));
            md.update((byte) 0);
            md.update(sha256(e.getValue()));
        }
        return md.digest();
    }

    private static Map<String, String> textsOf(AnalysisDatabase db) {
        Map<String, String> out = new TreeMap<>();
        for (String uri : db.files()) {
            String text = db.fileText(uri);
            if (text != null) {
                out.put(uri, text);
            }
        }
        return out;
    }

    private static byte[] sha256(String text) {
        return digest().digest(text.getBytes(StandardCharsets.UTF_8));
    }

    private static MessageDigest digest() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 nicht verfügbar", e);
        }
    }

    private static void writeDiagnostic(DataOutputStream out, AnalysisDatabase.Diagnostic d) throws IOException {
        writeString(out, d.severity().name());
        writeString(out, d.code());
        writeString(out, d.message());
        out.writeInt(d.line());
        out.writeInt(d.column());
    }

    private static AnalysisDatabase.Diagnostic readDiagnostic(DataInputStream in) throws IOException {
        AnalysisDatabase.Severity severity = AnalysisDatabase.Severity.valueOf(readString(in));
        String code = readString(in);
        String message = readString(in);
        return new AnalysisDatabase.Diagnostic(severity, code, message, in.readInt(), in.readInt());
    }

    private static void writeString(DataOutputStream out, String value) throws IOException {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        out.writeInt(bytes.length);
        out.write(bytes);
    }

    private static String readString(DataInputStream in) throws IOException {
        int n = in.readInt();
        if (n < 0 || n > MAX_STRING_BYTES) {
            throw new IOException("Ungültige Zeichenkettenlänge: " + n);
        }
        return new String(in.readNBytes(n), StandardCharsets.UTF_8);
    }

    private static int readCount(DataInputStream in) throws IOException {
        int n = in.readInt();
        if (n < 0 || n > MAX_COUNT) {
            throw new IOException("Ungültige Anzahl: " + n);
        }
        return n;
    }
}
