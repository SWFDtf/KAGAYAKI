package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@link FormatterCli} ({@code #5241}): {@code --check} liefert Exit-Code 1 bei unformatierten
 * Dateien und listet genau diese auf.
 */
class FormatterCliTest {

    @TempDir
    Path tmp;

    @Test
    void checkMeldetUnformatierteDateienMitExitCodeEins() throws IOException {
        Path dir = Files.createDirectories(tmp.resolve("scripts"));
        Path formatted = dir.resolve("ok.vjava");
        Path messyA = dir.resolve("messy_a.vjava");
        Path messyB = dir.resolve("sub/messy_b.vjava");
        Files.createDirectories(messyB.getParent());
        Files.writeString(formatted, VJavaFormatter.format("label ok:\n    say \"x\"\n", FormatterConfig.DEFAULTS));
        Files.writeString(messyA, "label a:   \n");
        Files.writeString(messyB, "label b:\t\n");

        Result r = run("--check", "--root", tmp.toString(), dir.toString());

        assertEquals(FormatterCli.EXIT_UNFORMATTED, r.exit(), r.err());
        String[] lines = r.out().split("\n");
        assertEquals(3, lines.length, r.out());
        assertEquals(messyA.toAbsolutePath().normalize().toString(), lines[0]);
        assertEquals(messyB.toAbsolutePath().normalize().toString(), lines[1]);
        assertEquals("2 Datei(en) nicht formatiert", lines[2]);
        assertFalse(r.out().contains(formatted.getFileName().toString()));
        assertEquals("label a:   \n", Files.readString(messyA), "--check schreibt nicht");
    }

    @Test
    void checkOhneUnformatierteDateienLiefertExitCodeNull() throws IOException {
        Path dir = Files.createDirectories(tmp.resolve("clean"));
        Files.writeString(dir.resolve("a.vjava"), VJavaFormatter.format("label a:\n", FormatterConfig.DEFAULTS));
        Result r = run("--check", "--root", tmp.toString(), dir.toString());
        assertEquals(FormatterCli.EXIT_OK, r.exit(), r.err());
        assertEquals("", r.out());
    }

    @Test
    void diffZeigtAenderungenOhneDateiZuVeraendern() throws IOException {
        Path file = Files.createDirectories(tmp.resolve("d")).resolve("x.vjava");
        Files.writeString(file, "label x:   \n");
        Result r = run("--diff", "--root", tmp.toString(), file.toString());
        assertEquals(FormatterCli.EXIT_UNFORMATTED, r.exit());
        assertTrue(r.out().contains("-label x:   "), r.out());
        assertTrue(r.out().contains("+label x:"), r.out());
        assertEquals("label x:   \n", Files.readString(file));
    }

    @Test
    void stdinModusGibtFormatiertesErgebnisAus() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        int exit = FormatterCli.run(new String[] {"--stdin", "--root", tmp.toString()},
                new ByteArrayInputStream("label s:   \n".getBytes(StandardCharsets.UTF_8)),
                new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8));
        assertEquals(FormatterCli.EXIT_OK, exit);
        assertEquals("label s:\n", out.toString(StandardCharsets.UTF_8));
    }

    @Test
    void unbekannteOptionLiefertFehler() {
        Result r = run("--unbekannt");
        assertEquals(FormatterCli.EXIT_ERROR, r.exit());
        assertTrue(r.err().contains("unbekannte Option"));
    }

    private Result run(String... args) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        int exit = FormatterCli.run(args, new ByteArrayInputStream(new byte[0]),
                new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8));
        return new Result(exit, out.toString(StandardCharsets.UTF_8), err.toString(StandardCharsets.UTF_8));
    }

    private record Result(int exit, String out, String err) {
    }
}
