package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link ChannelPackerCli} (#1597). */
class ChannelPackerCliTest {

    @TempDir
    Path dir;

    /** Akzeptanz #1597: fehlender Eingabekanal füllt den Default-Wert und endet mit Exit-Code 0. */
    @Test
    void missingChannelIsFilledWithDefaultAndExitsZeroAndOtherChannelsAreLossless() throws IOException {
        int w = 4;
        int h = 4;
        Path rough = writeGray(dir.resolve("roughness.png"), w, h, 10);
        Path metal = writeGray(dir.resolve("metallic.png"), w, h, 200);
        Path ao = writeGray(dir.resolve("ao.png"), w, h, 77);
        Path out = dir.resolve("packed.png");
        ByteArrayOutputStream sink = new ByteArrayOutputStream();
        PrintStream printed = new PrintStream(sink, true);
        int code = ChannelPackerCli.run(new String[] {
            "--out", out.toString(),
            "--roughness", rough.toString(),
            "--metallic", metal.toString(),
            "--ao", ao.toString(),
            "--default-height", "33"
        }, printed, printed);
        assertEquals(ChannelPackerCli.EXIT_OK, code);
        RasterImageFile.Raster packed = RasterImageFile.read(out);
        assertEquals(w, packed.width());
        for (int p : packed.argb()) {
            assertEquals(10, (p >> 16) & 0xFF, "Rot = Roughness");
            assertEquals(200, (p >> 8) & 0xFF, "Grün = Metallic");
            assertEquals(77, p & 0xFF, "Blau = AO");
            assertEquals(33, p >>> 24, "Alpha = Height aus Default");
        }
        assertTrue(sink.toString().contains("height"), "Hinweis auf fehlenden Kanal erwartet");
    }

    /** Ohne Eingabe oder mit ungültigem Default endet das Werkzeug mit dem Aufruf-Exit-Code. */
    @Test
    void badInvocationReturnsUsageExitCode() {
        PrintStream quiet = new PrintStream(new ByteArrayOutputStream(), true);
        assertEquals(ChannelPackerCli.EXIT_USAGE, ChannelPackerCli.run(new String[0], quiet, quiet));
        assertEquals(ChannelPackerCli.EXIT_USAGE, ChannelPackerCli.run(
                new String[] {"--out", dir.resolve("x.png").toString(), "--ao", "a.png", "--default-ao", "300"},
                quiet, quiet));
    }

    private static Path writeGray(Path file, int w, int h, int value) throws IOException {
        int[] argb = new int[w * h];
        for (int i = 0; i < argb.length; i++) {
            argb[i] = 0xFF000000 | (value << 16) | (value << 8) | value;
        }
        RasterImageFile.writePng(file, w, h, argb);
        return file;
    }
}
