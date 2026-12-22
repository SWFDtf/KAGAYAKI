package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft Plattformkennung und Software-Rendering-Fallback für {@code linux-riscv64} ({@code #5534}). Ein Smoke-Test
 * unter QEMU-RISC-V ist damit nicht belegt.
 */
class RiscvLaunchProfileTest {

    @Test
    void riscvKernelIsClassifiedAsRiscv64AndNotAsX64() {
        assertEquals("linux-riscv64", NativeLoader.platformId("Linux", "riscv64"));
        assertEquals("linux-x64", NativeLoader.platformId("Linux", "amd64"));
    }

    @Test
    void riscvLaunchForcesMesaSoftwareRendering() {
        assertEquals("1", RiscvLaunchProfile.launchEnvironment("linux-riscv64").get("LIBGL_ALWAYS_SOFTWARE"));
    }

    @Test
    void otherPlatformsGetNoOverrides() {
        assertTrue(RiscvLaunchProfile.launchEnvironment("linux-x64").isEmpty());
        assertTrue(RiscvLaunchProfile.launchEnvironment("linux-arm64").isEmpty());
    }
}
