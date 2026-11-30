package de.swfdtf.liveops;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Schlanker Wächterprozess der Absturzerfassung ({@code #5824}).
 *
 * <p>Läuft als eigene JVM ({@link CrashReporter#startWatchdog()}), wartet per {@link ProcessHandle#onExit()} auf das
 * Ende des überwachten Prozesses und sichert – falls weder eine Sauber-beendet-Marke noch ein In-Prozess-Bericht
 * existiert – einen Bericht aus dem hs_err-Protokoll der JVM. Erkannt werden native Signale
 * ({@code SIGSEGV}, {@code SIGBUS}, {@code SIGILL}, {@code SIGFPE}, {@code SIGABRT} …) und fatale JVM-Fehler
 * ({@code Internal Error}, {@code OutOfMemory}); ohne Protokoll wird {@link CrashReport.Kind#UNKNOWN_TERMINATION}
 * gemeldet.
 */
public final class CrashWatchdog {

    /** Höchstgröße des übernommenen hs_err-Protokolls. */
    static final int MAX_LOG_CHARS = 512 * 1024;

    private static final Pattern SIGNAL_LINE = Pattern.compile("^#\\s+(SIG[A-Z0-9]+)\\s+\\(0x[0-9a-fA-F]+\\).*$",
            Pattern.MULTILINE);
    private static final Pattern FATAL_LINE = Pattern.compile(
            "^#\\s+((?:Internal Error|fatal error:|Out of Memory Error|.*OutOfMemory).*)$", Pattern.MULTILINE);
    private static final Pattern THREAD_LINE = Pattern.compile("^Current thread \\([^)]*\\):\\s+\\w+\\s+\"([^\"]+)\"",
            Pattern.MULTILINE);

    private CrashWatchdog() {
    }

    /**
     * Einstiegspunkt des Wächterprozesses.
     *
     * @param args {@code <pid> <crashDir> <workingDir>}
     * @throws Exception bei unerwarteten Fehlern (nur im Wächterprozess sichtbar)
     */
    public static void main(String[] args) throws Exception {
        if (args.length < 3) {
            System.err.println("Aufruf: CrashWatchdog <pid> <crashDir> <workingDir>");
            System.exit(2);
            return;
        }
        long pid = Long.parseLong(args[0]);
        Path crashDir = Path.of(args[1]);
        Path workingDir = Path.of(args[2]);
        Optional<ProcessHandle> handle = ProcessHandle.of(pid);
        if (handle.isPresent()) {
            handle.get().onExit().get();
        }
        Optional<Path> written = afterExit(pid, crashDir, workingDir);
        written.ifPresent(p -> System.out.println("Absturzbericht gesichert: " + p));
    }

    /**
     * Wertet das Ende eines überwachten Prozesses aus und sichert bei Bedarf einen Bericht.
     *
     * @param pid überwachte Prozess-ID
     * @param crashDir Absturzverzeichnis
     * @param workingDir Arbeitsverzeichnis des überwachten Prozesses
     * @return geschriebene Berichtsdatei oder leer (sauber beendet bzw. bereits im Prozess gemeldet)
     * @throws IOException bei Dateifehlern
     */
    public static Optional<Path> afterExit(long pid, Path crashDir, Path workingDir) throws IOException {
        Path marker = CrashReporter.cleanMarker(crashDir, pid);
        if (Files.exists(marker)) {
            Files.deleteIfExists(marker);
            Files.deleteIfExists(CrashReporter.sessionFile(crashDir, pid));
            return Optional.empty();
        }
        Properties session = CrashReporter.readSession(crashDir, pid);
        String prefix = "crash-" + pid + "-";
        for (Path existing : CrashReporter.reportFiles(crashDir)) {
            if (existing.getFileName().toString().startsWith(prefix)) {
                Files.deleteIfExists(CrashReporter.sessionFile(crashDir, pid));
                return Optional.empty();
            }
        }
        Path sessionCwd = session.getProperty("workingDir") == null ? workingDir
                : Path.of(session.getProperty("workingDir"));
        Optional<Path> log = findErrorLog(pid, crashDir, sessionCwd);
        String content = log.isPresent() ? readLimited(log.get()) : "";
        CrashReport report = buildReport(pid, session, content);
        Path file = CrashReporter.writeReport(crashDir, report);
        Files.deleteIfExists(CrashReporter.sessionFile(crashDir, pid));
        return Optional.of(file);
    }

    /**
     * Baut einen Bericht aus Sitzungsdaten und hs_err-Inhalt.
     *
     * @param pid Prozess-ID
     * @param session Sitzungsdaten (darf leer sein)
     * @param errorLog Inhalt des hs_err-Protokolls (leer = nicht gefunden)
     * @return Bericht
     */
    public static CrashReport buildReport(long pid, Properties session, String errorLog) {
        CrashReport.Kind kind;
        String signal = "";
        String detail;
        Matcher sig = SIGNAL_LINE.matcher(errorLog);
        Matcher fatal = FATAL_LINE.matcher(errorLog);
        if (sig.find()) {
            kind = CrashReport.Kind.NATIVE_SIGNAL;
            signal = sig.group(1);
            detail = sig.group(0).substring(1).trim();
        } else if (fatal.find()) {
            kind = CrashReport.Kind.JVM_FATAL_ERROR;
            StringBuilder lines = new StringBuilder(fatal.group(1).trim());
            while (fatal.find()) {
                lines.append(" | ").append(fatal.group(1).trim());
            }
            detail = lines.toString();
        } else {
            kind = CrashReport.Kind.UNKNOWN_TERMINATION;
            detail = "Prozess " + pid + " ohne sauberes Herunterfahren beendet";
        }
        Matcher thread = THREAD_LINE.matcher(errorLog);
        String threadName = thread.find() ? thread.group(1) : "unbekannt";
        String trace = errorLog.isBlank() ? "kein hs_err-Protokoll gefunden" : errorLog;
        return new CrashReport(pid, kind, signal, System.currentTimeMillis(),
                session.getProperty("engineVersion", "unbekannt"),
                session.getProperty("javaVersion", System.getProperty("java.version")),
                session.getProperty("osName", System.getProperty("os.name")),
                session.getProperty("osArch", System.getProperty("os.arch")), threadName, detail, trace);
    }

    private static Optional<Path> findErrorLog(long pid, Path crashDir, Path workingDir) {
        String name = "hs_err_pid" + pid + ".log";
        for (Path candidate : List.of(crashDir.resolve(name), workingDir.resolve(name),
                Path.of(System.getProperty("java.io.tmpdir")).resolve(name))) {
            if (Files.isRegularFile(candidate)) {
                return Optional.of(candidate);
            }
        }
        return Optional.empty();
    }

    private static String readLimited(Path file) throws IOException {
        String s = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        return s.length() > MAX_LOG_CHARS ? s.substring(0, MAX_LOG_CHARS) : s;
    }
}
