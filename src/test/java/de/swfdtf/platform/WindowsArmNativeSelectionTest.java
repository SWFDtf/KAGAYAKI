package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Prüft die Natives-Auswahl für Windows-on-ARM ({@code #5535}): der Klassifikator muss {@code windows-arm64} wählen,
 * nicht die x64-Bibliotheken. Die gemessene Startzeitersparnis gegenüber Emulation ist damit nicht belegt.
 */
class WindowsArmNativeSelectionTest {

    @Test
    void arm64WindowsSelectsNativeArmLibraries() {
        assertEquals("windows-arm64", NativeLoader.platformId("Windows 11", "aarch64"));
    }

    @Test
    void x64WindowsKeepsX64Libraries() {
        assertEquals("windows-x64", NativeLoader.platformId("Windows 11", "amd64"));
    }
}
