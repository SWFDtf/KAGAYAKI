package de.swfdtf.platform;

import java.util.Map;

/**
 * Startkonfiguration für das experimentelle Linux-RISC-V-Ziel ({@code #5534}).
 *
 * <p>Auf {@code linux-riscv64} erzwingt die Klasse Mesa-Software-Rendering (Umgebungsvariable
 * {@code LIBGL_ALWAYS_SOFTWARE=1}), weil für diese Architektur keine Hardware-Treiber eingebunden sind. Die
 * Plattformkennung selbst kommt aus {@link NativeLoader#platformId(String, String)}.</p>
 *
 * <p><b>Nicht belegt:</b> Die Abnahme verlangt einen erfolgreichen Headless-Smoke-Test unter QEMU-RISC-V. Diese
 * Klasse prüft nur Kennung und Umgebungsvariablen. LWJGL 3.3.6 liefert keine {@code linux-riscv64}-Natives.</p>
 */
public final class RiscvLaunchProfile {

    /** Plattformkennung des RISC-V-Ziels. */
    public static final String PLATFORM_ID = "linux-riscv64";

    private RiscvLaunchProfile() {
    }

    /**
     * Liefert die zusätzlichen Umgebungsvariablen für den Prozessstart.
     *
     * @param platformId Plattformkennung aus {@link NativeLoader#platformId(String, String)}
     * @return Umgebungsvariablen; leer für alle anderen Plattformen
     */
    public static Map<String, String> launchEnvironment(String platformId) {
        if (PLATFORM_ID.equals(platformId)) {
            return Map.of("LIBGL_ALWAYS_SOFTWARE", "1");
        }
        return Map.of();
    }
}
