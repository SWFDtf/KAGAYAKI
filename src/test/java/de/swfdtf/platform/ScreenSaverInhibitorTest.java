package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft {@link ScreenSaverInhibitor} ({@code #5459}) mit echten, harmlosen Hintergrundprozessen ({@code sleep}).
 * Der tatsächliche Schutz vor dem Bildschirmschoner (zehn Minuten Auto-Modus) ist nicht automatisiert.
 */
class ScreenSaverInhibitorTest {

    @Test
    void macOsCommandHoldsAssertionAndEndsWithJvm() {
        assertEquals(List.of("caffeinate", "-d", "-i", "-w", "4242"),
                ScreenSaverInhibitor.command(HostOs.MACOS, 4242L));
        assertTrue(ScreenSaverInhibitor.command(HostOs.LINUX, 4242L).isEmpty());
    }

    @Test
    void nestedHoldsShareOneProcessAndLastReleaseEndsIt() throws Exception {
        List<List<String>> starts = new ArrayList<>();
        ScreenSaverInhibitor inhibitor = new ScreenSaverInhibitor(HostOs.MACOS, argv -> {
            starts.add(argv);
            return new ProcessBuilder("sleep", "30").start();
        });

        ScreenSaverInhibitor.Hold video = inhibitor.acquire();
        ScreenSaverInhibitor.Hold auto = inhibitor.acquire();

        assertEquals(1, starts.size());
        assertEquals(2, inhibitor.activeHolds());
        assertTrue(inhibitor.isInhibiting());

        video.close();
        video.close();
        assertEquals(1, inhibitor.activeHolds());
        assertTrue(inhibitor.isInhibiting());

        auto.close();
        assertEquals(0, inhibitor.activeHolds());
        assertFalse(inhibitor.isInhibiting());
        assertEquals(List.of("caffeinate", "-d", "-i", "-w", Long.toString(ProcessHandle.current().pid())),
                starts.get(0));
    }

    @Test
    void afterLastReleaseNextAcquireStartsAFreshProcess() throws Exception {
        List<Process> started = new ArrayList<>();
        ScreenSaverInhibitor inhibitor = new ScreenSaverInhibitor(HostOs.MACOS, argv -> {
            Process p = new ProcessBuilder("sleep", "30").start();
            started.add(p);
            return p;
        });

        inhibitor.acquire().close();
        assertTrue(started.get(0).waitFor(5, TimeUnit.SECONDS));

        inhibitor.acquire().close();
        assertEquals(2, started.size());
    }

    @Test
    void unsupportedHostNeverStartsAProcess() throws IOException {
        List<List<String>> starts = new ArrayList<>();
        ScreenSaverInhibitor inhibitor = new ScreenSaverInhibitor(HostOs.WINDOWS, argv -> {
            starts.add(argv);
            throw new AssertionError("kein Prozess auf Windows");
        });

        assertFalse(inhibitor.isSupported());
        try (ScreenSaverInhibitor.Hold ignored = inhibitor.acquire()) {
            assertFalse(inhibitor.isInhibiting());
        }
        assertTrue(starts.isEmpty());
    }
}
