package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link DarkTitleBar} ({@code #5456}) und {@link HostOs} headless mit einem Fake-Setter. */
class DarkTitleBarTest {

    @Test
    void windowsWritesImmersiveDarkModeAttributeWithDarkAndLightValues() {
        List<int[]> writes = new ArrayList<>();
        DarkTitleBar bar = new DarkTitleBar(HostOs.WINDOWS, (handle, attribute, value) -> {
            writes.add(new int[] {(int) handle, attribute, value});
            return true;
        });

        assertTrue(bar.apply(0x1234L, true));
        assertTrue(bar.apply(0x1234L, false));

        assertEquals(2, writes.size());
        assertEquals(DarkTitleBar.ATTRIBUTE_USE_IMMERSIVE_DARK_MODE, writes.get(0)[1]);
        assertEquals(1, writes.get(0)[2]);
        assertEquals(0, writes.get(1)[2]);
    }

    @Test
    void nonWindowsHostsDoNothing() {
        List<Integer> calls = new ArrayList<>();
        for (HostOs os : List.of(HostOs.MACOS, HostOs.LINUX, HostOs.OTHER)) {
            DarkTitleBar bar = new DarkTitleBar(os, (handle, attribute, value) -> {
                calls.add(value);
                return true;
            });
            assertFalse(bar.apply(0x1234L, true));
        }
        assertTrue(calls.isEmpty());
    }

    @Test
    void invalidHandleIsNotWritten() {
        DarkTitleBar bar = new DarkTitleBar(HostOs.WINDOWS, (handle, attribute, value) -> {
            throw new AssertionError("kein Schreibzugriff ohne Handle");
        });
        assertFalse(bar.apply(0L, true));
    }

    @Test
    void failingSetterIsReportedAsNotApplied() {
        DarkTitleBar bar = new DarkTitleBar(HostOs.WINDOWS, (handle, attribute, value) -> false);
        assertFalse(bar.apply(0x1234L, true));
    }

    @Test
    void hostOsRecognisesOperatingSystemNames() {
        assertEquals(HostOs.MACOS, HostOs.of("Mac OS X"));
        assertEquals(HostOs.MACOS, HostOs.of("Darwin"));
        assertEquals(HostOs.WINDOWS, HostOs.of("Windows 11"));
        assertEquals(HostOs.LINUX, HostOs.of("Linux"));
        assertEquals(HostOs.OTHER, HostOs.of("FreeBSD"));
        assertEquals(HostOs.OTHER, HostOs.of(null));
    }
}
