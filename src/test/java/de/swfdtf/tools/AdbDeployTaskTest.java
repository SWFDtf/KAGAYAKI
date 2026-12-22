package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** ADB-Bereitstellung ({@code #5487}) gegen ein Ersatzskript statt eines echten Geräts. */
@DisabledOnOs(OS.WINDOWS)
class AdbDeployTaskTest {

    private static String fakeAdb(Path dir, String devices) throws IOException {
        Path script = dir.resolve("adb");
        Files.writeString(script, "#!/bin/sh\necho \"$@\" >> '" + dir.resolve("calls") + "'\n"
                + "case \"$*\" in\n  devices) printf 'List of devices attached\\n" + devices + "' ;;\n"
                + "  *install*) echo Success ;;\n  *) echo 'Starting: Intent' ;;\nesac\n", StandardCharsets.UTF_8);
        assertTrue(script.toFile().setExecutable(true));
        return script.toString();
    }

    private static Path project(Path dir) throws IOException {
        Files.writeString(dir.resolve("kagayaki.toml"), "[android]\napplication_id = \"de.example.game\"\n",
                StandardCharsets.UTF_8);
        Files.createDirectories(dir.resolve("dist/android"));
        Files.writeString(dir.resolve("dist/android/app-debug.apk"), "apk", StandardCharsets.UTF_8);
        return dir;
    }

    @Test
    void installsAndStartsOnPreferredEmulator(@TempDir Path dir) throws IOException {
        String adb = fakeAdb(dir, "R58M\\tdevice\\nemulator-5554\\tdevice\\n");
        AdbDeployTask.Result result = AdbDeployTask.fromProject(project(dir), adb).run();
        assertTrue(result.success(), result.message());
        assertEquals("emulator-5554", result.serial());
        String calls = Files.readString(dir.resolve("calls"));
        assertTrue(calls.contains("-s emulator-5554 install -r -t "), calls);
        assertTrue(calls.contains("-s emulator-5554 shell am start -n de.example.game/.MainActivity"), calls);
    }

    @Test
    void reportsMissingDeviceAndRejectsShellCharacters(@TempDir Path dir) throws IOException {
        AdbDeployTask.Result result = AdbDeployTask.fromProject(project(dir), fakeAdb(dir, "")).run();
        assertFalse(result.success());
        assertTrue(result.message().contains("Kein Gerät"));
        assertThrows(IllegalArgumentException.class,
                () -> new AdbDeployTask("adb", dir.resolve("a.apk"), "a;rm", ".Main"));
    }
}
