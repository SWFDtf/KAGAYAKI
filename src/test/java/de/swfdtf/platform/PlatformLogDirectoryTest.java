package de.swfdtf.platform;

import de.swfdtf.core.EngineLogger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztest für {@code #5507}: 20 echte Starts, höchstens 5 Logdateien im Konventionsordner. */
class PlatformLogDirectoryTest {

    @Test
    void resolvesConventionPathsPerOs() {
        assertEquals(Path.of("/h/Library/Logs/A"), PlatformLogDirectory.resolve(HostOs.MACOS, "/h", Map.of(), "A"));
        assertEquals(Path.of("/l/A/Logs"),
                PlatformLogDirectory.resolve(HostOs.WINDOWS, "/h", Map.of("LOCALAPPDATA", "/l"), "A"));
        assertEquals(Path.of("/s/A/logs"),
                PlatformLogDirectory.resolve(HostOs.LINUX, "/h", Map.of("XDG_STATE_HOME", "/s"), "A"));
        assertEquals(Path.of("/h/.local/state/A/logs"),
                PlatformLogDirectory.resolve(HostOs.LINUX, "/h", Map.of("XDG_STATE_HOME", "relativ"), "A"));
    }

    @Test
    void sizeRotationStaysWithinFileLimit(@TempDir Path dir) throws IOException {
        EngineLogger logger = new EngineLogger();
        try (RotatingLogFile file = RotatingLogFile.open(dir, 5, 200)) {
            logger.addListener(file);
            for (int i = 0; i < 100; i++) {
                logger.info("Test", "Eintrag " + i + " ................................");
            }
            assertTrue(Files.readString(file.currentFile(), StandardCharsets.UTF_8).contains("Eintrag 99"));
        }
        List<Path> logs = list(dir);
        assertEquals(5, logs.size());
        for (Path log : logs) {
            assertTrue(Files.size(log) <= 200, "Größengrenze: " + Files.size(log));
        }
    }

    @Test
    void twentyRealEngineStartsKeepAtMostFiveLogFiles(@TempDir Path home) throws Exception {
        Path work = Files.createDirectories(home.resolve("work"));
        List<String> command = new ArrayList<>(List.of(
                Path.of(System.getProperty("java.home"), "bin", "java").toString()));
        if (HostOs.current() == HostOs.MACOS) {
            command.add("-XstartOnFirstThread");
        }
        command.addAll(List.of("-Duser.home=" + home, "-cp", System.getProperty("java.class.path"),
                "de.swfdtf.Main", "--headless", "--smoke-test"));
        ProcessBuilder builder = new ProcessBuilder(command).directory(work.toFile()).redirectErrorStream(true)
                .redirectOutput(home.resolve("out.txt").toFile());
        builder.environment().remove("LOCALAPPDATA");
        builder.environment().remove("XDG_STATE_HOME");

        for (int start = 0; start < 20; start++) {
            Process process = builder.start();
            assertTrue(process.waitFor(60, TimeUnit.SECONDS), "Start hängt");
            assertEquals(0, process.exitValue(), () -> read(home.resolve("out.txt")));
        }

        Path logs = PlatformLogDirectory.resolve(HostOs.current(), home.toString(), Map.of(),
                DesktopIntegrations.APP_ID);
        List<Path> files = list(logs);
        assertEquals(5, files.size(), "Dateien in " + logs + ": " + files);
        assertTrue(read(files.get(4)).contains("Starting"), "Log enthält die Startmeldung der Engine");
    }

    private static List<Path> list(Path dir) throws IOException {
        try (Stream<Path> files = Files.list(dir)) {
            return files.sorted().toList();
        }
    }

    private static String read(Path file) {
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            return ex.toString();
        }
    }
}
