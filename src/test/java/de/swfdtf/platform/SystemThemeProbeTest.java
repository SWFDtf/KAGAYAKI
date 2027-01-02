package de.swfdtf.platform;

import de.swfdtf.platform.SystemThemeProbe.Appearance;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft {@link SystemThemeProbe} ({@code #5506}): Auswertung der OS-Ausgaben und Erkennung echter Wechsel.
 */
class SystemThemeProbeTest {

    @Test
    void parsesOutputsForMacOsWindowsAndLinux() {
        assertEquals(Optional.of(Appearance.DARK), SystemThemeProbe.parse(HostOs.MACOS, 0, "Dark\n"));
        assertEquals(Optional.of(Appearance.LIGHT),
                SystemThemeProbe.parse(HostOs.MACOS, 1, "The domain/default pair does not exist\n"));
        assertEquals(Optional.empty(), SystemThemeProbe.parse(HostOs.MACOS, 1, "permission denied"));

        assertEquals(Optional.of(Appearance.DARK),
                SystemThemeProbe.parse(HostOs.WINDOWS, 0, "AppsUseLightTheme    REG_DWORD    0x0"));
        assertEquals(Optional.of(Appearance.LIGHT),
                SystemThemeProbe.parse(HostOs.WINDOWS, 0, "AppsUseLightTheme    REG_DWORD    0x1"));
        assertEquals(Optional.empty(), SystemThemeProbe.parse(HostOs.WINDOWS, 1, "ERROR"));

        assertEquals(Optional.of(Appearance.DARK), SystemThemeProbe.parse(HostOs.LINUX, 0, "'prefer-dark'\n"));
        assertEquals(Optional.of(Appearance.LIGHT), SystemThemeProbe.parse(HostOs.LINUX, 0, "'default'\n"));
        assertEquals(Optional.empty(), SystemThemeProbe.parse(HostOs.LINUX, 1, ""));
        assertEquals(Optional.empty(), SystemThemeProbe.read(HostOs.OTHER));
    }

    @Test
    void firstReadIsBaselineAndOnlySubsequentChangesArePolled() {
        Deque<Optional<Appearance>> sequence = new ArrayDeque<>(List.of(
                Optional.of(Appearance.DARK),
                Optional.of(Appearance.DARK),
                Optional.of(Appearance.LIGHT),
                Optional.of(Appearance.DARK)));

        try (SystemThemeProbe probe = new SystemThemeProbe(() -> sequence.isEmpty()
                ? Optional.empty() : sequence.removeFirst())) {
            probe.refresh();
            assertTrue(probe.pollChange().isEmpty());

            probe.refresh();
            assertTrue(probe.pollChange().isEmpty());

            probe.refresh();
            assertEquals(Optional.of(Appearance.LIGHT), probe.pollChange());
            assertTrue(probe.pollChange().isEmpty());

            probe.refresh();
            assertEquals(Optional.of(Appearance.DARK), probe.pollChange());
        }
    }
}
