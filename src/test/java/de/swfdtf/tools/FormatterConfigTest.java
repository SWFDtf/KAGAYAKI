package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Akzeptanztest für {@link FormatterConfig} ({@code #5240}): Unterverzeichnis-Konfiguration überschreibt nur die
 * angegebenen Schlüssel.
 */
class FormatterConfigTest {

    @TempDir
    Path tmp;

    @Test
    void unterverzeichnisUeberschreibtNurDieAngegebenenSchluessel() throws IOException {
        Path root = Files.createDirectories(tmp.resolve("project"));
        Files.writeString(root.resolve(FormatterConfig.FILE_NAME),
                "# Wurzel\nwidth = 60\nindent = 2\nbrace_style = \"next_line\"\n");
        Path sub = Files.createDirectories(root.resolve("sub"));
        Files.writeString(sub.resolve(FormatterConfig.FILE_NAME), "indent = 3\n");
        Path deep = Files.createDirectories(sub.resolve("deep"));
        Files.writeString(deep.resolve(FormatterConfig.FILE_NAME), "dialogue_wrap = true\n");

        FormatterConfig atRoot = FormatterConfig.resolve(root.resolve("a.vjava"), root);
        assertEquals(60, atRoot.width());
        assertEquals(2, atRoot.indent());
        assertEquals(FormatterConfig.BRACE_NEXT_LINE, atRoot.braceStyle());

        FormatterConfig child = FormatterConfig.resolve(sub.resolve("b.vjava"), root);
        assertEquals(60, child.width(), "Breite stammt aus der Wurzel");
        assertEquals(3, child.indent(), "Einrückung wird überschrieben");
        assertEquals(FormatterConfig.BRACE_NEXT_LINE, child.braceStyle(), "Klammerstil stammt aus der Wurzel");
        assertEquals(false, child.dialogueWrap());
        assertEquals(FormatterConfig.DEFAULTS.maxBlankLines(), child.maxBlankLines());

        FormatterConfig grandchild = FormatterConfig.resolve(deep.resolve("c.vjava"), root);
        assertEquals(60, grandchild.width());
        assertEquals(3, grandchild.indent(), "Enkel erbt die Einrückung des Kindes");
        assertEquals(true, grandchild.dialogueWrap());
        assertEquals(FormatterConfig.BRACE_NEXT_LINE, grandchild.braceStyle());
    }

    @Test
    void obergrenzeVerhindertDasLesenUeberDemRoot() throws IOException {
        Path outer = Files.createDirectories(tmp.resolve("outer"));
        Files.writeString(outer.resolve(FormatterConfig.FILE_NAME), "width = 200\n");
        Path root = Files.createDirectories(outer.resolve("inner"));
        FormatterConfig cfg = FormatterConfig.resolve(root.resolve("x.vjava"), root);
        assertEquals(FormatterConfig.DEFAULTS.width(), cfg.width());
    }

    @Test
    void ungueltigeKonfigurationWirdAbgelehnt() {
        FormatterConfig base = FormatterConfig.DEFAULTS;
        assertThrows(FormatterConfig.FormatterConfigException.class,
                () -> FormatterConfig.parse("width = abc\n", base));
        assertThrows(FormatterConfig.FormatterConfigException.class,
                () -> FormatterConfig.parse("unbekannt = 1\n", base));
        assertThrows(FormatterConfig.FormatterConfigException.class,
                () -> FormatterConfig.parse("width = 10\n", base));
        assertThrows(FormatterConfig.FormatterConfigException.class,
                () -> FormatterConfig.parse("brace_style = \"kaputt\"\n", base));
        assertThrows(FormatterConfig.FormatterConfigException.class,
                () -> FormatterConfig.parse("zeile ohne gleichheitszeichen\n", base));
    }
}
