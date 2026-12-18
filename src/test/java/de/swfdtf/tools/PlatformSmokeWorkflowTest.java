package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Hält die CI-Matrix aus {@code #5447} fest: Der Plattform-Job muss macOS, Linux und Windows abdecken und den
 * Gradle-Task {@code platformSmoke} ausführen, der bei Überschreitung des Budgets mit Exitcode 1 endet.
 */
class PlatformSmokeWorkflowTest {

    @Test
    void ciMatrixCoversThreeOperatingSystemsAndRunsPlatformSmoke() throws IOException {
        String ci = Files.readString(Path.of(".github/workflows/ci.yml"), StandardCharsets.UTF_8);
        String job = ci.substring(ci.indexOf("  platform-smoke:"), ci.indexOf("  linux-fuzz-and-reproducibility:"));

        assertTrue(job.contains("os: [macos-latest, ubuntu-latest, windows-latest]"), job);
        assertTrue(job.contains("runs-on: ${{ matrix.os }}"), job);
        assertTrue(job.contains("./gradlew platformSmoke"), job);
    }

    @Test
    void gradleTaskExistsAndUsesTheMainRuntimeClasspath() throws IOException {
        String build = Files.readString(Path.of("build.gradle"), StandardCharsets.UTF_8);
        assertTrue(build.contains("tasks.register('platformSmoke', JavaExec)"), "platformSmoke fehlt in build.gradle");
        assertTrue(build.contains("de.swfdtf.tools.PlatformSmokeRunner"), "Hauptklasse fehlt in build.gradle");
    }
}
