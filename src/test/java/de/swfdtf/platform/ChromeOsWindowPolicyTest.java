package de.swfdtf.platform;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt den pure-Java-Anteil von {@code #5532}: Mit simulierter ChromeOS-Release-Datei startet das Fenster im
 * freien Fenstermodus. Der Start im ChromeOS-Emulator ist nicht Teil dieses Tests.
 */
class ChromeOsWindowPolicyTest {

    @TempDir
    Path tempDir;

    @Test
    void chromeOsReleaseFileSelectsFreeWindowedMode() throws IOException {
        Path release = tempDir.resolve("lsb-release");
        Files.writeString(release, "DISTRIB_ID=Chromium\nCHROMEOS_RELEASE_NAME=Chrome OS\n",
                StandardCharsets.UTF_8);

        boolean chromeOs = ChromeOsWindowPolicy.isChromeOs(release);
        ChromeOsWindowPolicy.WindowPolicy policy = ChromeOsWindowPolicy.policyFor(chromeOs);

        assertTrue(chromeOs);
        assertTrue(policy.freeWindowed());
        assertTrue(policy.hoverEnabled());
        assertTrue(policy.chromeKeyboardLayout());
    }

    @Test
    void missingOrForeignReleaseFileKeepsDefaultWindowing() throws IOException {
        Path foreign = tempDir.resolve("foreign");
        Files.writeString(foreign, "DISTRIB_ID=Ubuntu\nDISTRIB_RELEASE=24.04\n", StandardCharsets.UTF_8);

        assertFalse(ChromeOsWindowPolicy.isChromeOs(foreign));
        assertFalse(ChromeOsWindowPolicy.isChromeOs(tempDir.resolve("absent")));
        assertFalse(ChromeOsWindowPolicy.isChromeOs(null));

        ChromeOsWindowPolicy.WindowPolicy policy = ChromeOsWindowPolicy.policyFor(false);
        assertEquals(new ChromeOsWindowPolicy.WindowPolicy(false, false, false), policy);
    }

    @Test
    void emptyKeyValueDoesNotCountAsChromeOs() {
        assertFalse(ChromeOsWindowPolicy.hasReleaseKey(List.of("CHROMEOS_RELEASE_NAME=")));
        assertTrue(ChromeOsWindowPolicy.hasReleaseKey(List.of("  CHROMEOS_RELEASE_NAME=Chrome OS  ")));
    }
}
