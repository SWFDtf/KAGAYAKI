package de.swfdtf.platform;

import de.swfdtf.core.ProjectDescriptor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Belegt {@code #5429} mit echten Prozessen auf macOS: {@code java -jar kagayaki-standalone.jar} entspricht dem
 * Doppelklick auf das JAR (Finder startet {@code java -jar} ohne {@code -XstartOnFirstThread}). Das Programm startet
 * sich neu, öffnet ein echtes GLFW-Fenster, rendert die Smoke-Test-Frames und endet ohne den GLFW-Thread-Fehler.
 * Dasselbe gilt für das Studio ({@code de.swfdtf.Main --studio}). Als Gegenprobe zeigt der Lauf mit abgeschaltetem
 * Selbstneustart den Thread-Fehler — der Test erkennt ihn also.
 */
@Timeout(value = 5, unit = TimeUnit.MINUTES)
class MacOsDoubleClickLaunchGpuTest {

    private static final String THREAD_ERROR = "GLFW may only be used on the main thread";

    private record Run(int exit, String output) {
    }

    private static Run run(Path workDir, List<String> command) throws IOException, InterruptedException {
        Process process = new ProcessBuilder(command).directory(workDir.toFile()).redirectErrorStream(true).start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertTrue(process.waitFor(180, TimeUnit.SECONDS), "Prozess hängt: " + output);
        return new Run(process.exitValue(), output);
    }

    private static Path project(Path temp) throws IOException {
        Path dir = Files.createDirectories(temp.resolve("projekt"));
        ProjectDescriptor.save(dir, ProjectDescriptor.createDefault("Doppelklick"));
        return dir;
    }

    private static String java() {
        return Path.of(System.getProperty("java.home"), "bin", "java").toString();
    }

    private static Path jar() {
        String property = System.getProperty("kagayaki.standaloneJar");
        assumeTrue(property != null && Files.isRegularFile(Path.of(property)), "Standalone-JAR fehlt");
        return Path.of(property);
    }

    private static void assumeMac() {
        assumeTrue(System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac"), "nur macOS");
    }

    @Test
    void doubleClickOnJarOpensWindowWithoutGlfwThreadError(@TempDir Path temp) throws Exception {
        assumeMac();
        Run result = run(temp, List.of(java(), "-jar", jar().toString(), "--smoke-test", "--project",
                project(temp).toString()));
        assertFalse(result.output().contains(THREAD_ERROR), result.output());
        assertEquals(0, result.exit(), result.output());
        assertTrue(result.output().contains("Starting KAGAYAKI"), "Engine muss im Kind gestartet sein: "
                + result.output());
        assertEquals(1, result.output().lines().filter(l -> l.contains("Starting KAGAYAKI")).count(),
                "genau ein Engine-Start (Neustart statt Doppelstart): " + result.output());
    }

    @Test
    void doubleClickStartOpensStudioWithoutGlfwThreadError(@TempDir Path temp) throws Exception {
        assumeMac();
        List<String> command = new ArrayList<>(List.of(java(), "-cp", System.getProperty("java.class.path"),
                "de.swfdtf.Main", "--studio", "--smoke-test", "--project", project(temp).toString()));
        Run result = run(temp, command);
        assertFalse(result.output().contains(THREAD_ERROR), result.output());
        assertEquals(0, result.exit(), result.output());
        assertTrue(result.output().contains("mode=STUDIO_DUAL_WINDOW"), "Studio-Modus erwartet: " + result.output());
    }

    @Test
    void controlRunWithoutRelaunchFailsWithGlfwThreadError(@TempDir Path temp) throws Exception {
        assumeMac();
        Run result = run(temp, List.of(java(), "-D" + MacOsMainThreadRelauncher.SKIP_PROPERTY + "=true", "-jar",
                jar().toString(), "--smoke-test", "--project", project(temp).toString()));
        assertTrue(result.output().contains(THREAD_ERROR), "Gegenprobe muss den Fehler zeigen: " + result.output());
        assertTrue(result.exit() != 0 || result.output().contains("Exception"), result.output());
    }
}
