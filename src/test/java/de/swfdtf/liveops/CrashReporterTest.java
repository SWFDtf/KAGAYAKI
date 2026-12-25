package de.swfdtf.liveops;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Properties;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

/**
 * Akzeptanz {@code #5824}: erzwungener JVM-Absturz und {@code SIGSEGV} erzeugen jeweils einen vollständigen Bericht,
 * der beim nächsten Start vorliegt.
 */
class CrashReporterTest {

    @TempDir
    Path tmp;

    @Test
    void sigsegvProducesCompleteReportOnNextStart() throws Exception {
        assumeFalse(isWindows(), "POSIX-Signal");
        Path dir = tmp.resolve("crash-segv");
        int exit = runFixture(dir, "segv", List.of());
        assertTrue(exit != 0, "Kindprozess muss abstürzen");
        List<CrashReport> reports = CrashReporter.collectPendingReports(dir);
        assertEquals(1, reports.size(), "genau ein Bericht erwartet: " + reports);
        CrashReport r = reports.get(0);
        assertEquals(CrashReport.Kind.NATIVE_SIGNAL, r.kind());
        assertTrue(r.signal().equals("SIGSEGV") || r.signal().equals("SIGBUS"), "Signal: " + r.signal());
        assertTrue(r.isComplete(), "unvollständig: " + r);
        assertEquals(de.swfdtf.core.EngineVersion.VERSION, r.engineVersion());
        assertTrue(r.stackTrace().contains("A fatal error has been detected"), "hs_err-Inhalt fehlt");
    }

    @Test
    void forcedJvmCrashProducesCompleteReportOnNextStart() throws Exception {
        Path dir = tmp.resolve("crash-jvm");
        int exit = runFixture(dir, "jvm-crash", List.of("-Xmx48m", "-XX:+CrashOnOutOfMemoryError"));
        assertTrue(exit != 0, "Kindprozess muss abstürzen");
        List<CrashReport> reports = CrashReporter.collectPendingReports(dir);
        assertEquals(1, reports.size(), "genau ein Bericht erwartet: " + reports);
        CrashReport r = reports.get(0);
        assertEquals(CrashReport.Kind.JVM_FATAL_ERROR, r.kind(), r.detail());
        assertTrue(r.isComplete(), "unvollständig: " + r);
        assertTrue(r.detail().contains("OutOfMemory"), r.detail());
    }

    @Test
    void uncaughtExceptionIsReportedInProcessWithoutDuplicateFromWatchdog() throws Exception {
        Path dir = tmp.resolve("crash-uncaught");
        int exit = runFixture(dir, "uncaught", List.of());
        assertEquals(1, exit);
        List<CrashReport> reports = CrashReporter.collectPendingReports(dir);
        assertEquals(1, reports.size(), "genau ein Bericht erwartet: " + reports);
        CrashReport r = reports.get(0);
        assertEquals(CrashReport.Kind.UNCAUGHT_EXCEPTION, r.kind());
        assertEquals("main", r.threadName());
        assertTrue(r.detail().contains("absichtlicher Testabsturz"));
        assertTrue(r.isComplete());
    }

    @Test
    void cleanShutdownProducesNoReport() throws Exception {
        Path dir = tmp.resolve("crash-clean");
        assertEquals(0, runFixture(dir, "clean", List.of()));
        assertTrue(CrashReporter.collectPendingReports(dir).isEmpty());
        try (var files = Files.list(dir)) {
            assertTrue(files.noneMatch(f -> f.getFileName().toString().startsWith("session-")),
                    "Sitzungsdatei muss nach sauberem Ende entfernt sein");
        }
    }

    @Test
    void watchdogParsesHsErrAndFallsBackToUnknownTermination() throws Exception {
        Properties session = new Properties();
        session.setProperty("engineVersion", "1.0.0");
        session.setProperty("javaVersion", "21");
        session.setProperty("osName", "Linux");
        session.setProperty("osArch", "amd64");
        String log = "#\n# A fatal error has been detected by the Java Runtime Environment:\n#\n"
                + "#  SIGILL (0x4) at pc=0x0000, pid=42, tid=7\n#\n"
                + "Current thread (0x00007f):  JavaThread \"render\" [_thread_in_native]\n";
        CrashReport sig = CrashWatchdog.buildReport(42, session, log);
        assertEquals("SIGILL", sig.signal());
        assertEquals("render", sig.threadName());
        assertTrue(sig.isComplete());
        CrashReport unknown = CrashWatchdog.buildReport(42, session, "");
        assertEquals(CrashReport.Kind.UNKNOWN_TERMINATION, unknown.kind());
        assertTrue(unknown.isComplete());

        Path dir = tmp.resolve("afterexit");
        Files.createDirectories(dir);
        Optional<Path> written = CrashWatchdog.afterExit(424242, dir, tmp);
        assertTrue(written.isPresent());
        assertEquals(1, CrashReporter.collectPendingReports(dir).size());
    }

    @Test
    void pendingReportsAreUploadedOnlyWithConsent() throws Exception {
        Path dir = tmp.resolve("upload");
        CrashReporter reporter = new CrashReporter(dir);
        reporter.writeReport(reporter.reportFor(Thread.currentThread(), new IllegalStateException("x")));
        List<byte[]> sent = new ArrayList<>();
        ConsentManager consent = new ConsentManager(1);
        ConsentGatedTransport gate = new ConsentGatedTransport(consent, req -> {
            sent.add(req.body());
            return new byte[0];
        });
        assertEquals(0, CrashReporter.uploadPending(dir, gate));
        assertTrue(sent.isEmpty());
        assertEquals(1, CrashReporter.collectPendingReports(dir).size());
        consent.grant(ConsentCategory.CRASH_REPORTS, 1L);
        assertEquals(1, CrashReporter.uploadPending(dir, gate));
        assertEquals(1, sent.size());
        assertTrue(CrashReporter.collectPendingReports(dir).isEmpty());
    }

    private static int runFixture(Path dir, String mode, List<String> jvmOptions) throws Exception {
        Files.createDirectories(dir);
        List<String> cmd = new ArrayList<>();
        cmd.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
        cmd.addAll(jvmOptions);
        cmd.add("-XX:-CreateCoredumpOnCrash");
        cmd.add(CrashReporter.errorFileJvmOption(dir));
        cmd.add("-cp");
        cmd.add(System.getProperty("java.class.path"));
        cmd.add(CrashFixtureMain.class.getName());
        cmd.add(dir.toString());
        cmd.add(mode);
        ProcessBuilder pb = new ProcessBuilder(cmd).redirectErrorStream(true);
        pb.directory(dir.toFile());
        Process child = pb.start();
        long watchdogPid = -1;
        StringBuilder output = new StringBuilder();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(child.getInputStream(),
                StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                output.append(line).append('\n');
                if (line.startsWith("WATCHDOG_PID=")) {
                    watchdogPid = Long.parseLong(line.substring("WATCHDOG_PID=".length()).trim());
                }
            }
        }
        assertTrue(child.waitFor(120, TimeUnit.SECONDS), "Kindprozess hängt");
        assertTrue(watchdogPid > 0, "Wächter nicht gestartet:\n" + output);
        Optional<ProcessHandle> wd = ProcessHandle.of(watchdogPid);
        if (wd.isPresent()) {
            wd.get().onExit().get(120, TimeUnit.SECONDS);
        }
        return child.exitValue();
    }

    private static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
    }
}
