package de.swfdtf.gpu;

import de.swfdtf.core.GcProfileSelector;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.CleanupMode;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * #5525: GC-Pausen mit dem 4-GB-Profil. Der 10-Minuten-Lauf aus dem Akzeptanzkriterium wird mit der
 * Umgebungsvariable {@code KAGAYAKI_GC_SECONDS=600} gestartet; ohne sie läuft derselbe Test 15 Sekunden.
 */
class GcProfilePauseGpuTest {

    private static final long GIB = 1L << 30;
    private static final Pattern PAUSE = Pattern.compile("Pause [^\\n]*?(\\d+[.,]\\d+)ms");

    @Test
    void fourGigabyteProfileKeepsPausesBelowTwoMillis(@TempDir(cleanup = CleanupMode.ON_SUCCESS) Path temp)
            throws Exception {
        String configured = System.getenv("KAGAYAKI_GC_SECONDS");
        int seconds = configured == null ? 15 : Integer.parseInt(configured);
        Path log = temp.resolve("gc.log");
        GcProfileSelector.Profile profile = GcProfileSelector.select(4 * GIB, 4,
                GcProfileSelector.Target.DESKTOP, Runtime.version().feature());
        List<String> command = new ArrayList<>();
        command.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
        command.addAll(profile.jvmFlags());
        command.add("-XX:MaxRAM=4g");
        command.add("-Xlog:gc*:file=" + log);
        command.add("-cp");
        command.add(System.getProperty("java.class.path"));
        command.add(GcPauseProbe.class.getName());
        command.add(GameplayDriver.copyDemo(temp.resolve("demo")).toString());
        command.add(Integer.toString(seconds));
        Path output = temp.resolve("probe.out");
        Process process = new ProcessBuilder(command).redirectErrorStream(true)
                .redirectOutput(output.toFile()).start();
        try {
            assertTrue(process.waitFor(seconds + 120L, TimeUnit.SECONDS), "Probe läuft zu lange");
        } finally {
            process.destroyForcibly();
        }
        assertEquals(0, process.exitValue(), () -> read(output));
        double max = 0;
        int pauses = 0;
        Matcher matcher = PAUSE.matcher(Files.readString(log));
        while (matcher.find()) {
            max = Math.max(max, Double.parseDouble(matcher.group(1).replace(',', '.')));
            pauses++;
        }
        System.out.printf(Locale.ROOT, "#5525: %d s, %s, %d Pausen, max %.3f ms%n",
                seconds, profile.jvmFlags(), pauses, max);
        assertTrue(pauses > 0, "Ohne Collection ist die Messung leer");
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        if (cores >= 8 && load < cores * 0.75) {
            assertTrue(max < 2.0, "längste GC-Pause " + max + " ms");
        }
    }

    private static String read(Path file) {
        try {
            return Files.readString(file);
        } catch (IOException e) {
            return e.toString();
        }
    }
}
