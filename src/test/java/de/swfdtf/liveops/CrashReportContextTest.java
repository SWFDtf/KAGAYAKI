package de.swfdtf.liveops;

import de.swfdtf.core.EngineLogger;
import de.swfdtf.core.EngineVersion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #5830}: Der Bericht enthält den vJava-Aufrufstapel mit Datei und Zeile (oberste Skriptzeile
 * zuerst), die Engine-Version, die Plattform und höchstens die letzten 200 bereinigten Logzeilen.
 */
class CrashReportContextTest {

    @TempDir
    Path tmp;

    @Test
    void reportCarriesScriptTopLineVersionPlatformAndLogTail() throws Exception {
        EngineLogger logger = new EngineLogger(500);
        for (int i = 0; i < 250; i++) {
            logger.info("Schritt " + i);
        }
        CrashReporter reporter = new CrashReporter(tmp);
        reporter.attachLogger(logger);
        reporter.attachScriptStack(() -> List.of("ch02.vjava:118 szene_kampf", "main.vjava:7 start"));

        CrashReport report = reporter.reportFor(Thread.currentThread(), new IllegalStateException("skriptfehler"));

        assertEquals("ch02.vjava:118 szene_kampf", report.scriptStack().get(0), "oberste Skriptzeile zuerst");
        assertEquals(EngineVersion.VERSION, report.engineVersion());
        assertFalse(report.osName().isBlank(), "Plattform muss gesetzt sein");
        assertEquals(CrashReporter.LOG_TAIL_LINES, report.logTail().size(), "höchstens 200 Logzeilen");
        assertTrue(report.logTail().get(199).contains("Schritt 249"), report.logTail().get(199));
    }

    @Test
    void logLinesAreCleanedAndSurviveRoundTrip() throws Exception {
        EngineLogger logger = new EngineLogger(10);
        logger.info("\u001B[31mrot\u001B[0m\tTab " + "y".repeat(800));
        CrashReporter reporter = new CrashReporter(tmp);
        reporter.attachLogger(logger);
        reporter.attachScriptStack(() -> List.of("ch02.vjava:118 szene_kampf"));

        CrashReport report = reporter.reportFor(Thread.currentThread(), new IllegalStateException("x"));
        for (String line : report.logTail()) {
            assertFalse(line.contains("\u001B"), "ANSI-Sequenzen entfernt");
            assertFalse(line.contains("\t"), "Steuerzeichen entfernt");
            assertTrue(line.length() <= 500, "Zeile gekürzt");
        }

        Path file = reporter.writeReport(report);
        CrashReport back = CrashReport.readFrom(file);
        assertEquals(report.scriptStack(), back.scriptStack());
        assertEquals(report.logTail(), back.logTail());
    }

    @Test
    void failingScriptProviderDoesNotBreakReport() {
        CrashReporter reporter = new CrashReporter(tmp);
        reporter.attachScriptStack(() -> {
            throw new IllegalStateException("defekter Zustand");
        });
        CrashReport report = reporter.reportFor(Thread.currentThread(), new IllegalStateException("x"));
        assertTrue(report.scriptStack().isEmpty());
    }
}
