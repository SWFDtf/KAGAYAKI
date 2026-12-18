package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #5646}: {@code import --all --fail-on-warning} scheitert bei einem defekten PNG mit Exitcode
 * ungleich 0 und gibt die Fehlerliste aus.
 */
class AssetImportCliTest {

    @TempDir
    Path project;

    @Test
    void defectivePngFailsWithNonZeroExitAndListsTheError() throws IOException {
        byte[] good = PngImageCodec.encode(new PngImageCodec.Image(2, 2, new byte[16]));
        Files.createDirectories(project.resolve("textures"));
        Files.write(project.resolve("textures/good.png"), good);
        Files.write(project.resolve("textures/broken.png"), Arrays.copyOf(good, 20));

        Captured captured = new Captured();
        int exit = AssetImportCli.run(new String[] {"--all", "--project", project.toString()},
                captured.out, captured.err);

        assertEquals(1, exit);
        assertTrue(captured.errText().contains("[ERROR] textures/broken.png:"), captured.errText());
        assertTrue(captured.outText().contains("OK textures/good.png"), captured.outText());
        assertTrue(captured.outText().contains("errors=1"), captured.outText());
    }

    @Test
    void cleanProjectExitsZero() throws IOException {
        Files.createDirectories(project.resolve("textures"));
        Files.write(project.resolve("textures/good.png"),
                PngImageCodec.encode(new PngImageCodec.Image(2, 2, new byte[16])));

        Captured captured = new Captured();
        int exit = AssetImportCli.run(new String[] {"--all", "--project", project.toString()},
                captured.out, captured.err);

        assertEquals(0, exit, captured.errText());
        assertTrue(captured.outText().contains("errors=0"), captured.outText());
    }

    @Test
    void warningFailsOnlyWithFailOnWarningFlag() throws IOException {
        Files.createDirectories(project.resolve("models"));
        Files.writeString(project.resolve("models/ref.gltf"),
                "{\"asset\":{\"version\":\"2.0\"},\"buffers\":[{\"uri\":\"missing.bin\",\"byteLength\":4}]}",
                StandardCharsets.UTF_8);

        Captured lenient = new Captured();
        assertEquals(0, AssetImportCli.run(new String[] {"--all", "--project", project.toString()},
                lenient.out, lenient.err));
        assertTrue(lenient.errText().contains("[WARN] models/ref.gltf:"), lenient.errText());

        Captured strict = new Captured();
        assertEquals(1, AssetImportCli.run(
                new String[] {"--all", "--fail-on-warning", "--project", project.toString()},
                strict.out, strict.err));
    }

    @Test
    void missingAllFlagIsUsageError() {
        Captured captured = new Captured();
        assertEquals(2, AssetImportCli.run(new String[] {"--project", project.toString()},
                captured.out, captured.err));
        assertTrue(captured.errText().contains("Usage: import --all"), captured.errText());
    }

    @Test
    void protocolHasOneEntryPerSourceFile() throws IOException {
        Files.createDirectories(project.resolve("textures"));
        Files.write(project.resolve("textures/good.png"),
                PngImageCodec.encode(new PngImageCodec.Image(2, 2, new byte[16])));
        Files.write(project.resolve("textures/broken.png"), new byte[] {1, 2, 3});

        Captured captured = new Captured();
        AssetImportCli.Outcome outcome = AssetImportCli.importAll(project, false, captured.out, captured.err);

        assertEquals(1, outcome.exitCode());
        assertEquals(2, outcome.assets());
        assertEquals(2, outcome.protocol().size());
    }

    /** Sammelt Ausgaben eines CLI-Laufs. */
    private static final class Captured {
        private final ByteArrayOutputStream outBytes = new ByteArrayOutputStream();
        private final ByteArrayOutputStream errBytes = new ByteArrayOutputStream();
        private final PrintStream out = new PrintStream(outBytes, true, StandardCharsets.UTF_8);
        private final PrintStream err = new PrintStream(errBytes, true, StandardCharsets.UTF_8);

        String outText() {
            return outBytes.toString(StandardCharsets.UTF_8);
        }

        String errText() {
            return errBytes.toString(StandardCharsets.UTF_8);
        }
    }
}
