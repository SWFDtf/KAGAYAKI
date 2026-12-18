package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@link VJavaFormatter} ({@code #5239}): Idempotenz über den gesamten {@code .vjava}-Korpus.
 */
class VJavaFormatterTest {

    private static final List<FormatterConfig> CONFIGS = List.of(
            new FormatterConfig(40, 4, FormatterConfig.BRACE_SAME_LINE, false, 2),
            new FormatterConfig(60, 2, FormatterConfig.BRACE_NEXT_LINE, true, 1),
            new FormatterConfig(100, 4, FormatterConfig.BRACE_SAME_LINE, false, 2));

    @Test
    void fmtVonFmtEntsprichtFmtFuerDenGesamtenKorpus() throws IOException {
        List<Path> corpus = corpus();
        assertTrue(corpus.size() > 0, "kein .vjava-Korpus gefunden");
        int checked = 0;
        for (FormatterConfig cfg : CONFIGS) {
            for (Path file : corpus) {
                String source = Files.readString(file);
                String once = VJavaFormatter.format(source, cfg);
                String twice = VJavaFormatter.format(once, cfg);
                assertEquals(once, twice, "nicht idempotent: " + file + " (Breite " + cfg.width() + ")");
                checked++;
            }
        }
        System.out.println("VJavaFormatter Korpus: " + corpus.size() + " Dateien x " + CONFIGS.size()
                + " Konfigurationen = " + checked + " Prüfungen");
    }

    @Test
    void messyEingabeWirdNormalisiertUndIdempotent() {
        String messy = "label start:\r\n\tsay \"Hallo\"   \r\n\r\n\r\n\r\n\tend  \r\n";
        FormatterConfig cfg = FormatterConfig.DEFAULTS;
        String out = VJavaFormatter.format(messy, cfg);
        assertFalse(out.contains("\r"));
        assertFalse(out.contains("\t"));
        assertFalse(out.contains("   \n"));
        assertFalse(out.contains("\n\n\n\n"), "mehr als zwei Leerzeilen");
        assertTrue(out.endsWith("\n") && !out.endsWith("\n\n"));
        assertTrue(out.contains("\n    say \"Hallo\"\n"), out);
        assertEquals(out, VJavaFormatter.format(out, cfg));
    }

    @Test
    void langeZeilenBrechenAnKommataUndBleibenIdempotent() {
        String line = "\tcall_with(a, b, c, d, e, f, g, h, i, j, k, l, m, n, o, p, q, r, s, t, u, v, w, x)";
        for (int width : new int[] {40, 60, 100}) {
            FormatterConfig cfg = new FormatterConfig(width, 4, FormatterConfig.BRACE_SAME_LINE, false, 2);
            String out = VJavaFormatter.format(line, cfg);
            for (String piece : out.split("\n")) {
                assertTrue(piece.length() <= width, "Zeile länger als " + width + ": " + piece);
            }
            assertEquals(out, VJavaFormatter.format(out, cfg));
        }
    }

    @Test
    void zeichenketteUndKommentarBleibenUnveraendert() {
        String comment = "# Kommentar, mit vielen Wörtern, die über die Zeilenbreite hinausgehen würden ok";
        String quoted = "say \"alpha, beta, gamma, delta, epsilon, zeta, eta, theta, iota\"";
        String out = VJavaFormatter.format(comment + "\n" + quoted + "\n",
                new FormatterConfig(40, 4, FormatterConfig.BRACE_SAME_LINE, false, 2));
        assertTrue(out.startsWith(comment + "\n"), out);
        assertTrue(out.contains("\"alpha, beta, gamma, delta, epsilon, zeta, eta, theta, iota\""), out);
    }

    @Test
    void javaBlockBleibtWoertlichErhalten() {
        String block = "@->{\n   int x  =  1;\t\n    return x;\n}<<";
        String out = VJavaFormatter.format("label b:\n" + block + "\n", FormatterConfig.DEFAULTS);
        assertTrue(out.contains("\n" + "   int x  =  1;\t\n    return x;\n}<<\n"), out);
    }

    @Test
    void klammerstilWechselnUndBleibtStabil() {
        FormatterConfig next = new FormatterConfig(100, 4, FormatterConfig.BRACE_NEXT_LINE, false, 2);
        FormatterConfig same = new FormatterConfig(100, 4, FormatterConfig.BRACE_SAME_LINE, false, 2);
        String nextOut = VJavaFormatter.format("if x {\n", next);
        assertEquals("if x\n{\n", nextOut);
        assertEquals("if x {\n", VJavaFormatter.format(nextOut, same));
        assertEquals(nextOut, VJavaFormatter.format(nextOut, next));
    }

    private static List<Path> corpus() throws IOException {
        List<Path> files = new java.util.ArrayList<>();
        for (String root : List.of("demo", "src")) {
            Path dir = Path.of(root);
            if (!Files.isDirectory(dir)) {
                continue;
            }
            try (Stream<Path> walk = Files.walk(dir)) {
                walk.filter(Files::isRegularFile)
                        .filter(p -> p.toString().endsWith(".vjava"))
                        .filter(p -> !p.toString().contains("/build/"))
                        .sorted()
                        .forEach(files::add);
            }
        }
        return files;
    }
}
