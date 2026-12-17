package de.swfdtf.liveops;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Properties;

/**
 * Ein gesicherter Absturzbericht ({@code #5824}).
 *
 * @param pid Prozess-ID des abgestürzten Prozesses
 * @param kind Art des Absturzes
 * @param signal POSIX-Signal (z. B. {@code SIGSEGV}) oder leer
 * @param timestampMillis Zeitpunkt der Sicherung
 * @param engineVersion Engine-Version des abgestürzten Prozesses
 * @param javaVersion Java-Version des abgestürzten Prozesses
 * @param osName Betriebssystem
 * @param osArch Architektur
 * @param threadName betroffener Thread
 * @param detail einzeilige Zusammenfassung (Ausnahme bzw. Fehlerzeile des hs_err-Protokolls)
 * @param stackTrace Java-Stacktrace bzw. Inhalt des hs_err-Protokolls
 * @param scriptStack vJava-Aufrufstapel, oberste Zeile zuerst (z. B. {@code ch02.vjava:118 label}); leer ohne Skript
 * @param logTail bereinigte letzte Logzeilen (höchstens {@link CrashReporter#LOG_TAIL_LINES})
 */
public record CrashReport(long pid, Kind kind, String signal, long timestampMillis, String engineVersion,
                          String javaVersion, String osName, String osArch, String threadName, String detail,
                          String stackTrace, List<String> scriptStack, List<String> logTail) {

    /** Art des Absturzes. */
    public enum Kind {
        /** Unbehandelte Java-Ausnahme, im Prozess gefangen. */
        UNCAUGHT_EXCEPTION,
        /** Fataler JVM-Fehler (z. B. {@code CrashOnOutOfMemoryError}, interner Fehler), vom Wächter gesichert. */
        JVM_FATAL_ERROR,
        /** Nativer Absturz durch Signal (z. B. {@code SIGSEGV}), vom Wächter gesichert. */
        NATIVE_SIGNAL,
        /** Prozessende ohne sauberes Herunterfahren und ohne hs_err-Protokoll (z. B. {@code kill -9}). */
        UNKNOWN_TERMINATION
    }

    /**
     * Erzeugt einen Bericht ohne Skript-Aufrufstapel und ohne Logauszug.
     *
     * @param pid Prozess-ID des abgestürzten Prozesses
     * @param kind Art des Absturzes
     * @param signal POSIX-Signal oder leer
     * @param timestampMillis Zeitpunkt der Sicherung
     * @param engineVersion Engine-Version
     * @param javaVersion Java-Version
     * @param osName Betriebssystem
     * @param osArch Architektur
     * @param threadName betroffener Thread
     * @param detail einzeilige Zusammenfassung
     * @param stackTrace Java-Stacktrace bzw. hs_err-Protokoll
     */
    public CrashReport(long pid, Kind kind, String signal, long timestampMillis, String engineVersion,
                       String javaVersion, String osName, String osArch, String threadName, String detail,
                       String stackTrace) {
        this(pid, kind, signal, timestampMillis, engineVersion, javaVersion, osName, osArch, threadName, detail,
                stackTrace, List.of(), List.of());
    }

    /**
     * Normalisiert {@code null}-Texte und -Listen zu leeren Werten.
     *
     * @throws NullPointerException wenn {@code kind} fehlt
     */
    public CrashReport {
        Objects.requireNonNull(kind, "kind");
        signal = signal == null ? "" : signal;
        engineVersion = engineVersion == null ? "" : engineVersion;
        javaVersion = javaVersion == null ? "" : javaVersion;
        osName = osName == null ? "" : osName;
        osArch = osArch == null ? "" : osArch;
        threadName = threadName == null ? "" : threadName;
        detail = detail == null ? "" : detail;
        stackTrace = stackTrace == null ? "" : stackTrace;
        scriptStack = scriptStack == null ? List.of() : List.copyOf(scriptStack);
        logTail = logTail == null ? List.of() : List.copyOf(logTail);
    }

    /**
     * Kodiert den Bericht mit einem optionalen Kommentar des Nutzers als Properties-Text (UTF-8). Genau diese Bytes
     * gehen beim Versand hinaus ({@code #5833}).
     *
     * @param userComment Kommentar des Nutzers, leer für keinen
     * @return Properties-Bytes
     * @throws IOException bei Schreibfehlern
     */
    public byte[] encode(String userComment) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (Writer w = new OutputStreamWriter(out, StandardCharsets.UTF_8)) {
            properties(userComment).store(w, "KAGAYAKI crash report");
        }
        return out.toByteArray();
    }

    private Properties properties(String userComment) {
        Properties p = new Properties();
        p.setProperty("pid", Long.toString(pid));
        p.setProperty("kind", kind.name());
        p.setProperty("signal", signal);
        p.setProperty("timestampMillis", Long.toString(timestampMillis));
        p.setProperty("engineVersion", engineVersion);
        p.setProperty("javaVersion", javaVersion);
        p.setProperty("osName", osName);
        p.setProperty("osArch", osArch);
        p.setProperty("threadName", threadName);
        p.setProperty("detail", detail);
        p.setProperty("stackTrace", stackTrace);
        for (int i = 0; i < scriptStack.size(); i++) {
            p.setProperty("scriptStack." + i, scriptStack.get(i));
        }
        for (int i = 0; i < logTail.size(); i++) {
            p.setProperty("logTail." + i, logTail.get(i));
        }
        if (userComment != null && !userComment.isEmpty()) {
            p.setProperty("userComment", userComment);
        }
        return p;
    }

    private static List<String> indexed(Properties p, String prefix) {
        List<String> values = new ArrayList<>();
        for (int i = 0; p.containsKey(prefix + i); i++) {
            values.add(p.getProperty(prefix + i));
        }
        return values;
    }

    /**
     * Prüft, ob alle Pflichtfelder gefüllt sind (bei {@link Kind#NATIVE_SIGNAL} inklusive Signal).
     *
     * @return {@code true} bei vollständigem Bericht
     */
    public boolean isComplete() {
        boolean base = pid > 0 && timestampMillis > 0 && !engineVersion.isBlank() && !javaVersion.isBlank()
                && !osName.isBlank() && !osArch.isBlank() && !threadName.isBlank() && !detail.isBlank()
                && !stackTrace.isBlank();
        return base && (kind != Kind.NATIVE_SIGNAL || signal.startsWith("SIG"));
    }

    /**
     * Schreibt den Bericht atomar als Properties-Datei.
     *
     * @param file Zieldatei
     * @throws IOException bei Schreibfehlern
     */
    public void writeTo(Path file) throws IOException {
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        try (Writer w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
            properties(null).store(w, "KAGAYAKI crash report");
        }
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    /**
     * Liest einen Bericht.
     *
     * @param file Quelldatei
     * @return Bericht
     * @throws IOException bei Lese- oder Formatfehlern
     */
    public static CrashReport readFrom(Path file) throws IOException {
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            p.load(r);
        }
        try {
            return new CrashReport(Long.parseLong(p.getProperty("pid", "0")),
                    Kind.valueOf(p.getProperty("kind", "UNKNOWN_TERMINATION")), p.getProperty("signal"),
                    Long.parseLong(p.getProperty("timestampMillis", "0")), p.getProperty("engineVersion"),
                    p.getProperty("javaVersion"), p.getProperty("osName"), p.getProperty("osArch"),
                    p.getProperty("threadName"), p.getProperty("detail"), p.getProperty("stackTrace"),
                    indexed(p, "scriptStack."), indexed(p, "logTail."));
        } catch (IllegalArgumentException e) {
            throw new IOException("ungültiger Absturzbericht: " + file, e);
        }
    }
}
