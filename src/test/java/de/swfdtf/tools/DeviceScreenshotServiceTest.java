package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt den prüfbaren Teil von {@code #5586}: ein Screenshot landet binnen des Zeitbudgets als PNG im
 * Projektordner. Der Studio-Klick und ein echtes Gerät fehlen auf dieser Maschine.
 */
class DeviceScreenshotServiceTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3};

    @TempDir
    Path project;

    @Test
    void captureStoresPngInProjectScreenshotFolderWithinBudget() throws IOException {
        List<List<String>> calls = new ArrayList<>();
        DeviceScreenshotService.CommandRunner runner = command -> {
            calls.add(command);
            return PNG;
        };

        DeviceScreenshotService.Capture capture =
                DeviceScreenshotService.capture(project, "adb", "emulator-5554", runner);

        assertEquals(List.of("adb", "-s", "emulator-5554", "exec-out", "screencap", "-p"), calls.get(0));
        assertTrue(capture.file().startsWith(project.resolve("screenshots")), capture.file().toString());
        assertArrayEquals(PNG, Files.readAllBytes(capture.file()));
        assertTrue(capture.withinBudget(), "Aufnahme dauerte " + capture.elapsedMillis() + " ms");
        assertTrue(capture.elapsedMillis() < DeviceScreenshotService.BUDGET.toMillis());
    }

    @Test
    void captureRejectsNonPngOutput() {
        DeviceScreenshotService.CommandRunner runner = command -> new byte[] {'n', 'o', 'p', 'e'};

        assertThrows(IOException.class,
                () -> DeviceScreenshotService.capture(project, "adb", "R58M", runner));
    }

    @Test
    void captureRejectsSerialWithShellCharacters() {
        DeviceScreenshotService.CommandRunner runner = command -> PNG;

        assertThrows(IllegalArgumentException.class,
                () -> DeviceScreenshotService.capture(project, "adb", "abc; rm -rf /", runner));
    }
}
