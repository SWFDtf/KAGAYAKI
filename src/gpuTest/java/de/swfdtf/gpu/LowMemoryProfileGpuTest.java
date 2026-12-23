package de.swfdtf.gpu;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * #5581: Demo-VN im 512-MB-Profil in einer begrenzten Kind-JVM. Standard 30 s; der Stundenlauf des
 * Akzeptanzkriteriums wird mit {@code KAGAYAKI_SOAK_SECONDS=3600} gestartet.
 */
class LowMemoryProfileGpuTest {

    private static final long LIMIT_BYTES = 512L << 20;

    @Test
    void demoRunsInside512MegabytesWithoutOutOfMemory(@TempDir Path temp) throws IOException, InterruptedException {
        long seconds = Long.parseLong(System.getenv().getOrDefault("KAGAYAKI_SOAK_SECONDS", "30"));
        Path log = temp.resolve("soak.log");
        List<String> command = List.of("/usr/bin/time", "-l",
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-XstartOnFirstThread", "-Xms32m", "-Xmx128m", "-XX:MaxMetaspaceSize=96m",
                "-XX:ReservedCodeCacheSize=48m", "-XX:MaxDirectMemorySize=64m", "-XX:+UseSerialGC",
                "-XX:+ExitOnOutOfMemoryError", "-cp", System.getProperty("java.class.path"),
                LowMemorySoakProbe.class.getName(),
                GameplayDriver.copyDemo(temp.resolve("demo")).toString(), Long.toString(seconds));
        Process process = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(log.toFile()).start();
        boolean finished = process.waitFor(seconds + 120, TimeUnit.SECONDS);
        if (!finished) {
            process.descendants().forEach(ProcessHandle::destroyForcibly);
            process.destroyForcibly();
        }
        String output = Files.readString(log, StandardCharsets.UTF_8);
        assertTrue(finished, output);
        assertEquals(0, process.exitValue(), output);
        assertTrue(output.contains("FERTIG") && !output.contains("OutOfMemoryError"), output);
        Matcher rss = Pattern.compile("(\\d+)\\s+maximum resident set size").matcher(output);
        assertTrue(rss.find(), output);
        long bytes = Long.parseLong(rss.group(1));
        System.out.println("#5581: " + seconds + " s, max RSS " + (bytes >> 20) + " MiB");
        assertTrue(bytes <= LIMIT_BYTES, "max RSS " + (bytes >> 20) + " MiB > 512 MiB");
    }
}
