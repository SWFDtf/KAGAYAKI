package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

@Timeout(180)
class MacNotarizationPipelineTest {

    private static Path app(Path dir) throws IOException {
        Path contents = Files.createDirectories(dir.resolve("Test.app/Contents"));
        Files.createDirectories(contents.resolve("MacOS"));
        Files.createDirectories(contents.resolve("app"));
        Files.writeString(contents.resolve("Info.plist"), """
                <?xml version="1.0" encoding="UTF-8"?>
                <plist version="1.0"><dict>
                <key>CFBundleExecutable</key><string>Test</string>
                <key>CFBundleIdentifier</key><string>test.kagayaki.signing</string>
                <key>CFBundlePackageType</key><string>APPL</string>
                </dict></plist>
                """);
        return dir.resolve("Test.app");
    }

    @Test
    void adHocSigningCoversEmbeddedLwjglDylibsWithHardenedRuntime(@TempDir Path dir) throws IOException {
        assumeTrue(System.getProperty("os.name").startsWith("Mac"), "codesign nur auf macOS");
        Path natives = null;
        for (String entry : System.getProperty("java.class.path").split(File.pathSeparator)) {
            if (entry.matches(".*/lwjgl-[0-9.]+-natives-macos[^/]*\\.jar")) {
                natives = Path.of(entry);
            }
        }
        assumeTrue(natives != null, "LWJGL-Natives-JAR nicht im Classpath");
        Path app = app(dir);
        Files.copy(Path.of("/bin/echo"), app.resolve("Contents/MacOS/Test"), StandardCopyOption.COPY_ATTRIBUTES);
        Path jar = Files.copy(natives, app.resolve("Contents/app/lwjgl-natives.jar"));
        MacNotarizationPipeline.CommandRunner runner = MacNotarizationPipeline.processRunner();

        new MacNotarizationPipeline(runner, "-").sign(app);

        MacNotarizationPipeline.Result display = runner.run(List.of("codesign", "-d", "--verbose=2",
                app.toString()));
        assertTrue(display.output().contains("runtime"), display.output());
        int libraries = 0;
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            for (ZipEntry entry : zip.stream().filter(e -> e.getName().endsWith(".dylib")).toList()) {
                Path lib = dir.resolve("check" + libraries++ + ".dylib");
                try (InputStream in = zip.getInputStream(entry)) {
                    Files.copy(in, lib);
                }
                MacNotarizationPipeline.Result info = runner.run(List.of("codesign", "-d", "--verbose=2",
                        lib.toString()));
                assertTrue(info.output().contains("runtime"), entry.getName() + ": " + info.output());
            }
        }
        assertTrue(libraries > 0);
        // Ad hoc lehnt Gatekeeper ab: Exit 0 braucht Developer ID + Notarisierung durch Apple.
        MacNotarizationPipeline.Result gatekeeper = runner.run(List.of("spctl", "--assess", "--type", "execute",
                "--verbose", app.toString()));
        System.out.println("#2831 spctl (ad hoc): Exit " + gatekeeper.exitCode() + " " + gatekeeper.output().strip());
    }

    @Test
    void notarizationSubmitsStaplesAssessesAndRejectsInvalidStatus(@TempDir Path dir) throws IOException {
        Path app = app(dir);
        List<String> calls = new ArrayList<>();
        String[] status = {"status: Accepted"};
        MacNotarizationPipeline pipeline = new MacNotarizationPipeline(command -> {
            calls.add(command.get(0).equals("xcrun") ? command.get(1) + " " + command.get(2) : command.get(0));
            return new MacNotarizationPipeline.Result(0, status[0]);
        }, "Developer ID Application: Test");

        pipeline.notarize(app, "profil");
        assertEquals(List.of("ditto", "notarytool submit", "stapler staple", "spctl"), calls);

        status[0] = "status: Invalid";
        calls.clear();
        assertThrows(IOException.class, () -> pipeline.notarize(app, "profil"));
        assertEquals(List.of("ditto", "notarytool submit"), calls);
        assertThrows(IOException.class, () -> pipeline.notarize(app, ""));
    }
}
