package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Befehl {@code port} ({@code #5571}) gegen ein Ersatz-ADB statt eines echten Emulators. */
@DisabledOnOs(OS.WINDOWS)
class PortCliTest {

    private record Outcome(int code, String out, String err) {
    }

    private static String fakeAdb(Path dir, String devices) throws IOException {
        Path script = dir.resolve("adb");
        Files.writeString(script, "#!/bin/sh\necho \"$@\" >> '" + dir.resolve("calls") + "'\n"
                + "case \"$*\" in\n  devices) printf 'List of devices attached\\n" + devices + "' ;;\n"
                + "  *install*) echo Success ;;\n  *) echo 'Starting: Intent' ;;\nesac\n", StandardCharsets.UTF_8);
        assertTrue(script.toFile().setExecutable(true));
        return script.toString();
    }

    private static Path project(Path dir) throws IOException {
        String script = "label start:\n    \"Hallo\"\n    return\n";
        Files.writeString(dir.resolve("main.vjava"), script, StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("kagayaki.toml"), "[android]\napplication_id = \"de.example.game\"\n",
                StandardCharsets.UTF_8);
        Files.createDirectories(dir.resolve("dist/android"));
        Files.writeString(dir.resolve("dist/android/app-debug.apk"), "apk", StandardCharsets.UTF_8);
        return dir;
    }

    private static Outcome invoke(Path dir, String... args) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        int code = PortCli.run(dir, args, new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8));
        return new Outcome(code, out.toString(StandardCharsets.UTF_8), err.toString(StandardCharsets.UTF_8));
    }

    @Test
    void rejectsMissingAndUnsupportedTargets(@TempDir Path dir) throws IOException {
        assertEquals(2, invoke(project(dir)).code());
        assertEquals(2, invoke(project(dir), "--target", "switch").code());
        assertEquals(2, invoke(project(dir), "--target", "android", "--bogus").code());
    }

    @Test
    void installsAndStartsOnEmulatorWithRun(@TempDir Path dir) throws IOException {
        String adb = fakeAdb(dir, "R58M\\tdevice\\nemulator-5554\\tdevice\\n");

        Outcome outcome = invoke(project(dir), "--target", "android", "--run", "--adb", adb);

        assertEquals(0, outcome.code(), outcome.err());
        assertTrue(outcome.out().contains("Gestartet auf emulator-5554"), outcome.out());
        String calls = Files.readString(dir.resolve("calls"));
        assertTrue(calls.contains("-s emulator-5554 shell am start -n de.example.game/.MainActivity"), calls);
    }

    @Test
    void reportsMissingDeviceAsFailureWithRun(@TempDir Path dir) throws IOException {
        Outcome outcome = invoke(project(dir), "--target", "android", "--run", "--adb", fakeAdb(dir, ""));

        assertEquals(1, outcome.code());
        assertTrue(outcome.out().contains("Kein Gerät"), outcome.out());
    }

    @Test
    void withoutRunOnlyChecksLint(@TempDir Path dir) throws IOException {
        Outcome outcome = invoke(project(dir), "--target", "android");

        assertEquals(0, outcome.code(), outcome.err());
        assertTrue(outcome.out().contains("kein Gerätestart"), outcome.out());
    }
}
