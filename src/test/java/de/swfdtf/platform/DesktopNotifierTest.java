package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link DesktopNotifier} ({@code #5458}) headless mit einem aufzeichnenden Befehlslauf. */
class DesktopNotifierTest {

    @Test
    void macOsPassesTitleAndBodyAsArgumentsNotInScript() {
        String hostile = "\"; do shell script \"rm -rf ~\" --";
        List<String> argv = DesktopNotifier.commandFor(HostOs.MACOS, "KAGAYAKI", hostile).orElseThrow();

        assertEquals("osascript", argv.get(0));
        assertEquals("KAGAYAKI", argv.get(argv.size() - 2));
        assertEquals(hostile, argv.get(argv.size() - 1));
        String script = String.join("\n", argv.subList(1, argv.size() - 2));
        assertFalse(script.contains("rm -rf"));
    }

    @Test
    void linuxUsesNotifySendWithAppName() {
        List<String> argv = DesktopNotifier.commandFor(HostOs.LINUX, "KAGAYAKI", "Build erfolgreich: Demo")
                .orElseThrow();
        assertEquals(List.of("notify-send", "--app-name=KAGAYAKI", "KAGAYAKI", "Build erfolgreich: Demo"), argv);
    }

    @Test
    void windowsAndOtherSystemsHaveNoCommand() {
        assertEquals(Optional.empty(), DesktopNotifier.commandFor(HostOs.WINDOWS, "t", "b"));
        assertEquals(Optional.empty(), DesktopNotifier.commandFor(HostOs.OTHER, "t", "b"));
    }

    @Test
    void successfulBuildSendsNotificationWithProjectName() {
        List<List<String>> sent = new ArrayList<>();
        DesktopNotifier notifier = new DesktopNotifier(HostOs.LINUX, argv -> {
            sent.add(argv);
            return 0;
        });

        assertTrue(notifier.notifyBuildFinished("Schneewittchen", true));

        assertEquals(1, sent.size());
        assertEquals("Build erfolgreich: Schneewittchen", sent.get(0).get(sent.get(0).size() - 1));
    }

    @Test
    void failedBuildSendsNothing() {
        List<List<String>> sent = new ArrayList<>();
        DesktopNotifier notifier = new DesktopNotifier(HostOs.MACOS, argv -> {
            sent.add(argv);
            return 0;
        });

        assertFalse(notifier.notifyBuildFinished("Schneewittchen", false));
        assertTrue(sent.isEmpty());
    }

    @Test
    void nonZeroExitCodeIsReportedAsFailure() {
        DesktopNotifier notifier = new DesktopNotifier(HostOs.LINUX, argv -> 1);
        assertFalse(notifier.send("KAGAYAKI", "Test"));
    }

    @Test
    void ioErrorIsReportedAsFailure() {
        DesktopNotifier notifier = new DesktopNotifier(HostOs.LINUX, argv -> {
            throw new java.io.IOException("notify-send fehlt");
        });
        assertFalse(notifier.send("KAGAYAKI", "Test"));
    }
}
