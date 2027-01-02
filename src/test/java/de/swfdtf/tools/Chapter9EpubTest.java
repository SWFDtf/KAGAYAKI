package de.swfdtf.tools;

import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.VJavaAst;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2771}: das Skriptbuch besteht die Prüfung von epubcheck. */
class Chapter9EpubTest {

    @TempDir
    Path dir;

    private static final String SCRIPT = """
            define e = Character("Eileen & Co")
            label start:
                "Es <regnet> draußen."
                e "{rb}漢字{/rb}{rt}かんじ{/rt} lesen."
                jump morgen
            label morgen:
                e "Guten Morgen."
                return
            translate japanese strings:
                old "Guten Morgen."
                new "おはよう。"
            """;

    private static String read(Path book, String entry) throws IOException {
        try (ZipFile zip = new ZipFile(book.toFile())) {
            return new String(zip.getInputStream(zip.getEntry(entry)).readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /** {@code epubcheck} läuft als eigenes Programm mit eigenem Klassenpfad. */
    private static void assertValid(Path book) throws IOException, InterruptedException {
        Process process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", System.getProperty("kagayaki.epubcheck.classpath"), "com.adobe.epubcheck.tool.Checker",
                book.toString()).redirectErrorStream(true).start();
        String out = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertEquals(0, process.waitFor(), out);
    }

    private VJavaAst.ProjectAst project() throws IOException {
        Files.writeString(dir.resolve("script.vjava"), SCRIPT);
        return ProjectScanner.scan(dir);
    }

    @Test
    void bookPassesEpubcheck() throws Exception {
        Path book = dir.resolve("de.epub");
        EpubScriptExporter.export(project(), null, "de", "Regen", book);
        assertValid(book);
        String first = read(book, "OEBPS/chapter1.xhtml");
        assertTrue(first.contains("Eileen &amp; Co"), first);
        assertTrue(first.contains("<ruby>漢字<rt>かんじ</rt></ruby>"), first);
        assertTrue(first.contains("Es &lt;regnet&gt; draußen."), first);
    }

    @Test
    void japaneseBookIsVerticalTranslatedAndValid() throws Exception {
        Path book = dir.resolve("ja.epub");
        EpubScriptExporter.export(project(), "japanese", "ja", "雨", book);
        assertValid(book);
        assertTrue(read(book, "OEBPS/chapter2.xhtml").contains("おはよう。"));
        assertTrue(read(book, "OEBPS/style.css").contains("vertical-rl"));
        assertTrue(read(book, "OEBPS/content.opf").contains("page-progression-direction=\"rtl\""));
    }
}
