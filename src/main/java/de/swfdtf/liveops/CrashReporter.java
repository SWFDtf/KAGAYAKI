package de.swfdtf.liveops;

import de.swfdtf.core.EngineLogger;
import de.swfdtf.core.EngineVersion;
import de.swfdtf.parser.ScriptRuntime;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.Reader;
import java.io.StringWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

/**
 * Absturzerfassung mit In-Prozess-Handler und Wächterprozess ({@code #5824}).
 *
 * <p>{@link #install()} registriert den Handler für unbehandelte Ausnahmen und legt eine Sitzungsdatei
 * {@code session-<pid>.properties} (Engine-/Java-Version, OS, Startzeit) an. {@link #startWatchdog()} startet
 * {@link CrashWatchdog} als schlanke, eigenständige JVM, die das Prozessende abwartet: Fehlt danach die
 * Sauber-beendet-Marke ({@link #markCleanShutdown()}) und liegt kein In-Prozess-Bericht vor, sichert der Wächter
 * einen Bericht aus dem hs_err-Protokoll der JVM (Signal, Fehlerzeile, Thread, vollständiges Protokoll). Beim
 * nächsten Start liefert {@link #collectPendingReports(Path)} alle gesicherten Berichte;
 * {@link #uploadPending(Path, ConsentGatedTransport)} sendet sie nur mit Zustimmung zu
 * {@link ConsentCategory#CRASH_REPORTS}.
 *
 * <p>Damit das hs_err-Protokoll im Absturzverzeichnis landet, sollte die Spiel-JVM mit
 * {@code -XX:ErrorFile=<crashDir>/hs_err_pid%p.log} gestartet werden ({@link #errorFileJvmOption(Path)}); sonst sucht
 * der Wächter im Arbeitsverzeichnis und im temporären Verzeichnis.
 */
public final class CrashReporter implements Thread.UncaughtExceptionHandler, AutoCloseable {

    /** Dateiendung gesicherter Berichte. */
    public static final String REPORT_SUFFIX = ".report";

    /** Anzahl der Logzeilen, die ein Bericht mitführt ({@code #5830}). */
    public static final int LOG_TAIL_LINES = 200;

    /** Maximale Länge einer bereinigten Logzeile. */
    private static final int MAX_LOG_LINE_CHARS = 500;

    private static final AtomicLong SEQUENCE = new AtomicLong();

    private final Path crashDir;
    private final long pid;
    private Thread.UncaughtExceptionHandler previous;
    private boolean installed;
    private EngineLogger logger;
    private Supplier<List<String>> scriptStackProvider = List::of;

    /**
     * Erzeugt den Reporter für den aktuellen Prozess.
     *
     * @param crashDir Verzeichnis für Sitzungsdaten und Berichte
     */
    public CrashReporter(Path crashDir) {
        this.crashDir = crashDir.toAbsolutePath();
        this.pid = ProcessHandle.current().pid();
    }

    /**
     * JVM-Option, die das hs_err-Protokoll in das Absturzverzeichnis lenkt.
     *
     * @param crashDir Absturzverzeichnis
     * @return {@code -XX:ErrorFile=…}
     */
    public static String errorFileJvmOption(Path crashDir) {
        return "-XX:ErrorFile=" + crashDir.toAbsolutePath().resolve("hs_err_pid%p.log");
    }

    /**
     * Registriert den Handler für unbehandelte Ausnahmen und schreibt die Sitzungsdatei.
     *
     * @throws IOException wenn das Verzeichnis oder die Sitzungsdatei nicht geschrieben werden kann
     */
    public synchronized void install() throws IOException {
        Files.createDirectories(crashDir);
        Properties p = new Properties();
        p.setProperty("pid", Long.toString(pid));
        p.setProperty("engineVersion", EngineVersion.VERSION);
        p.setProperty("javaVersion", System.getProperty("java.version", ""));
        p.setProperty("osName", System.getProperty("os.name", ""));
        p.setProperty("osArch", System.getProperty("os.arch", ""));
        p.setProperty("startMillis", Long.toString(System.currentTimeMillis()));
        p.setProperty("workingDir", Path.of("").toAbsolutePath().toString());
        try (Writer w = Files.newBufferedWriter(sessionFile(crashDir, pid), StandardCharsets.UTF_8)) {
            p.store(w, "KAGAYAKI crash session");
        }
        Files.deleteIfExists(cleanMarker(crashDir, pid));
        if (!installed) {
            previous = Thread.getDefaultUncaughtExceptionHandler();
            Thread.setDefaultUncaughtExceptionHandler(this);
            installed = true;
        }
    }

    /**
     * Startet den Wächterprozess ({@link CrashWatchdog}) mit dem Klassenpfad der aktuellen JVM.
     *
     * @return gestarteter Prozess
     * @throws IOException wenn der Prozess nicht gestartet werden kann
     */
    public Process startWatchdog() throws IOException {
        Files.createDirectories(crashDir);
        Path java = Path.of(System.getProperty("java.home"), "bin", "java");
        ProcessBuilder pb = new ProcessBuilder(java.toString(), "-Xmx32m", "-XX:+UseSerialGC",
                "-XX:TieredStopAtLevel=1", "-cp", System.getProperty("java.class.path", ""),
                CrashWatchdog.class.getName(), Long.toString(pid), crashDir.toString(),
                Path.of("").toAbsolutePath().toString());
        pb.redirectErrorStream(true);
        pb.redirectOutput(ProcessBuilder.Redirect.appendTo(crashDir.resolve("watchdog.log").toFile()));
        pb.redirectInput(ProcessBuilder.Redirect.PIPE);
        return pb.start();
    }

    /**
     * Sichert einen Bericht für eine unbehandelte Ausnahme und reicht sie an den vorherigen Handler weiter.
     *
     * @param thread betroffener Thread
     * @param error Ausnahme
     */
    @Override
    public void uncaughtException(Thread thread, Throwable error) {
        try {
            writeReport(reportFor(thread, error));
        } catch (IOException | RuntimeException ignored) {
            // Absturzbehandlung darf selbst nie werfen.
        }
        Thread.UncaughtExceptionHandler prev = previous;
        if (prev != null) {
            prev.uncaughtException(thread, error);
        } else {
            System.err.print("Exception in thread \"" + thread.getName() + "\" ");
            error.printStackTrace(System.err);
        }
    }

    /**
     * Baut einen Bericht für eine Ausnahme.
     *
     * @param thread betroffener Thread
     * @param error Ausnahme
     * @return vollständiger Bericht
     */
    public CrashReport reportFor(Thread thread, Throwable error) {
        StringWriter sw = new StringWriter();
        error.printStackTrace(new PrintWriter(sw));
        return new CrashReport(pid, CrashReport.Kind.UNCAUGHT_EXCEPTION, "", System.currentTimeMillis(),
                EngineVersion.VERSION, System.getProperty("java.version"), System.getProperty("os.name"),
                System.getProperty("os.arch"), thread.getName(), String.valueOf(error), sw.toString(),
                scriptStack(), logTail());
    }

    /**
     * Hinterlegt das Engine-Log, dessen letzte Zeilen in jeden Bericht wandern ({@code #5830}).
     *
     * @param engineLogger Logger, {@code null} entfernt ihn
     */
    public synchronized void attachLogger(EngineLogger engineLogger) {
        this.logger = engineLogger;
    }

    /**
     * Hinterlegt die Quelle des vJava-Aufrufstapels (oberste Zeile zuerst, z. B. {@code ch02.vjava:118 label}).
     *
     * @param provider Quelle, {@code null} setzt den Standard (leerer Stapel) zurück
     */
    public synchronized void attachScriptStack(Supplier<List<String>> provider) {
        this.scriptStackProvider = provider == null ? List::of : provider;
    }

    /**
     * Bindet eine {@link ScriptRuntime} direkt als Quelle für den vJava-Aufrufstapel ({@code #5830}).
     *
     * @param runtime aktive Skript-Laufzeit, {@code null} entfernt die Bindung
     */
    public synchronized void attachScriptRuntime(ScriptRuntime runtime) {
        attachScriptStack(runtime == null ? null : runtime::getScriptCallStack);
    }

    private synchronized List<String> scriptStack() {
        try {
            return scriptStackProvider.get().stream().map(CrashReporter::cleanLogLine).toList();
        } catch (RuntimeException ignored) {
            // Der Bericht darf an einem defekten Skriptzustand nicht scheitern.
            return List.of();
        }
    }

    private synchronized List<String> logTail() {
        if (logger == null) {
            return List.of();
        }
        return logger.getRecentEntries(LOG_TAIL_LINES).stream()
                .map(entry -> cleanLogLine(entry.format()))
                .toList();
    }

    /**
     * Bereinigt eine Logzeile für den Bericht: Steuerzeichen und ANSI-Sequenzen fallen weg, das Benutzerverzeichnis
     * wird zu {@code ~} verkürzt und die Zeile auf {@value #MAX_LOG_LINE_CHARS} Zeichen begrenzt.
     *
     * @param line Rohzeile
     * @return bereinigte Zeile
     */
    static String cleanLogLine(String line) {
        String text = line.replaceAll("\u001B\\[[0-9;]*[A-Za-z]", "").replaceAll("\\p{Cntrl}", " ");
        String home = System.getProperty("user.home", "");
        if (!home.isEmpty()) {
            text = text.replace(home, "~");
        }
        return text.length() > MAX_LOG_LINE_CHARS ? text.substring(0, MAX_LOG_LINE_CHARS) : text;
    }

    /**
     * Schreibt einen Bericht in das Absturzverzeichnis.
     *
     * @param report Bericht
     * @return geschriebene Datei
     * @throws IOException bei Schreibfehlern
     */
    public Path writeReport(CrashReport report) throws IOException {
        return writeReport(crashDir, report);
    }

    static Path writeReport(Path dir, CrashReport report) throws IOException {
        Files.createDirectories(dir);
        Path file = dir.resolve("crash-" + report.pid() + "-" + report.timestampMillis() + "-"
                + SEQUENCE.incrementAndGet() + REPORT_SUFFIX);
        report.writeTo(file);
        return file;
    }

    /**
     * Markiert ein sauberes Herunterfahren (der Wächter sichert dann keinen Bericht) und meldet den Handler ab.
     *
     * @throws IOException wenn die Marke nicht geschrieben werden kann
     */
    public synchronized void markCleanShutdown() throws IOException {
        Files.createDirectories(crashDir);
        Files.writeString(cleanMarker(crashDir, pid), Long.toString(System.currentTimeMillis()));
        Files.deleteIfExists(sessionFile(crashDir, pid));
        if (installed) {
            Thread.setDefaultUncaughtExceptionHandler(previous);
            installed = false;
        }
    }

    /**
     * Entspricht {@link #markCleanShutdown()}.
     *
     * @throws IOException wenn die Marke nicht geschrieben werden kann
     */
    @Override
    public void close() throws IOException {
        markCleanShutdown();
    }

    /**
     * Liefert alle gesicherten, noch nicht hochgeladenen Berichte (Aufruf beim nächsten Start).
     *
     * @param crashDir Absturzverzeichnis
     * @return Berichte, nach Dateiname sortiert; unlesbare Dateien werden übersprungen
     * @throws IOException wenn das Verzeichnis nicht gelesen werden kann
     */
    public static List<CrashReport> collectPendingReports(Path crashDir) throws IOException {
        List<CrashReport> reports = new ArrayList<>();
        for (Path file : reportFiles(crashDir)) {
            try {
                reports.add(CrashReport.readFrom(file));
            } catch (IOException ignored) {
                // Defekter Bericht: überspringen, nicht abstürzen.
            }
        }
        return reports;
    }

    /**
     * Lädt gesicherte Berichte hoch – nur mit Zustimmung zu {@link ConsentCategory#CRASH_REPORTS}; erfolgreich
     * gesendete Berichte werden lokal gelöscht.
     *
     * @param crashDir Absturzverzeichnis
     * @param gate Einwilligungs-Schranke
     * @return Anzahl hochgeladener Berichte
     * @throws IOException bei Transport- oder Dateifehlern
     */
    public static int uploadPending(Path crashDir, ConsentGatedTransport gate) throws IOException {
        int uploaded = 0;
        for (Path file : reportFiles(crashDir)) {
            Optional<byte[]> response = gate.exchange(new LiveOpsRequest(ConsentCategory.CRASH_REPORTS, "crash",
                    Files.readAllBytes(file)));
            if (response.isEmpty()) {
                break;
            }
            Files.deleteIfExists(file);
            uploaded++;
        }
        return uploaded;
    }

    static List<Path> reportFiles(Path crashDir) throws IOException {
        List<Path> files = new ArrayList<>();
        if (!Files.isDirectory(crashDir)) {
            return files;
        }
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(crashDir, "crash-*" + REPORT_SUFFIX)) {
            ds.forEach(files::add);
        }
        files.sort(null);
        return files;
    }

    static Path sessionFile(Path dir, long pid) {
        return dir.resolve("session-" + pid + ".properties");
    }

    static Path cleanMarker(Path dir, long pid) {
        return dir.resolve("clean-" + pid + ".marker");
    }

    static Properties readSession(Path dir, long pid) {
        Properties p = new Properties();
        Path file = sessionFile(dir, pid);
        if (Files.isRegularFile(file)) {
            try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                p.load(r);
            } catch (IOException | IllegalArgumentException ignored) {
                // Fehlende Sitzungsdaten werden durch Wächter-Werte ersetzt.
            }
        }
        return p;
    }

    /**
     * Prozess-ID, für die dieser Reporter zuständig ist.
     *
     * @return PID
     */
    public long pid() {
        return pid;
    }

    /**
     * Absturzverzeichnis.
     *
     * @return absoluter Pfad
     */
    public Path crashDir() {
        return crashDir;
    }
}
