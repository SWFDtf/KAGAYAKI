package de.swfdtf.tools;

import de.swfdtf.tools.DeviceLogBridge.Entry;
import de.swfdtf.tools.DeviceLogBridge.Level;
import de.swfdtf.tools.DeviceLogBridge.Source;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.PipedReader;
import java.io.PipedWriter;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link DeviceLogBridge} für {@code #5488}; die Latenzprüfung läuft über eine simulierte Pipe. */
class DeviceLogBridgeTest {

    private static final String LOGCAT_WARN =
            "12-22 10:00:00.123  1234  1234 W MyTag  : low battery";
    private static final String IOS_ERROR =
            "Dec 22 10:00:00 iPhone KAGAYAKI[1234] <Error>: boom";

    @Test
    void parsesLogcatIosAndConsoleLines() {
        assertEquals(new Entry(Source.LOGCAT, Level.WARN, "MyTag", "low battery"),
                DeviceLogBridge.parse(Source.LOGCAT, LOGCAT_WARN));
        assertEquals(new Entry(Source.IOS_SYSLOG, Level.ERROR, "KAGAYAKI", "boom"),
                DeviceLogBridge.parse(Source.IOS_SYSLOG, IOS_ERROR));
        assertEquals(new Entry(Source.BROWSER_CONSOLE, Level.WARN, "console", "careful"),
                DeviceLogBridge.parse(Source.BROWSER_CONSOLE, "[warn] careful"));
    }

    @Test
    void unrecognisedLineIsForwardedAsRawInfo() {
        Entry entry = DeviceLogBridge.parse(Source.LOGCAT, "garbage without format");

        assertEquals(new Entry(Source.LOGCAT, Level.INFO, "raw", "garbage without format"), entry);
    }

    @Test
    void levelFilterDropsLinesBelowMinimumAndRendersSourceTag() {
        List<String> delivered = new ArrayList<>();
        DeviceLogBridge bridge = new DeviceLogBridge(delivered::add, Level.WARN);

        assertFalse(bridge.accept(Source.LOGCAT, "12-22 10:00:00.123  1 1 I Tag: info line"));
        assertTrue(bridge.accept(Source.LOGCAT, LOGCAT_WARN));
        assertFalse(bridge.accept(Source.LOGCAT, "   "));

        assertEquals(List.of("[logcat] WARN MyTag: low battery"), delivered);
    }

    @Test
    void pumpForwardsAllMatchingLinesOfAStream() throws IOException {
        List<String> delivered = new ArrayList<>();
        DeviceLogBridge bridge = new DeviceLogBridge(delivered::add, Level.INFO);
        String stream = LOGCAT_WARN + "\nunformatted line\n\n[debug] console line\n";

        long count = bridge.pump(Source.LOGCAT, new StringReader(stream));

        assertEquals(3, count);
        assertEquals(3, delivered.size());
    }

    /**
     * Simulierte Latenzprüfung für #5488: eine über eine Pipe gelieferte Zeile erscheint binnen einer Sekunde
     * in der Senke. Die echte Geräte-Strecke (adb, iOS-Syslog, Browser-Konsole) ist hier nicht enthalten.
     */
    @Test
    void streamedLineReachesSinkWithinOneSecond() throws Exception {
        BlockingQueue<String> delivered = new LinkedBlockingQueue<>();
        DeviceLogBridge bridge = new DeviceLogBridge(delivered::add, Level.DEBUG);
        PipedWriter writer = new PipedWriter();
        PipedReader reader = new PipedReader(writer);
        ExecutorService pump = Executors.newSingleThreadExecutor();
        try {
            Future<Long> forwarded = pump.submit(() -> bridge.pump(Source.LOGCAT, reader));

            writer.write(LOGCAT_WARN + "\n");
            writer.flush();
            String line = delivered.poll(1, TimeUnit.SECONDS);

            assertNotNull(line, "Zeile kam nicht binnen 1 s in der Senke an");
            assertEquals("[logcat] WARN MyTag: low battery", line);

            writer.close();
            assertEquals(1L, forwarded.get(5, TimeUnit.SECONDS));
        } finally {
            pump.shutdownNow();
        }
    }
}
