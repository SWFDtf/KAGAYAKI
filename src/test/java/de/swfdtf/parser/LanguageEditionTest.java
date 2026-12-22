package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft die Sprachversions-Editionen ({@code #5335}): Kopfangabe, unbekannte Editionen und das Parsen einer
 * Edition-1.1-Datei mit den bestehenden Schlüsselwörtern.
 */
class LanguageEditionTest {

    private static final String PRAGMA = "// vJava-Edition: 1.1\n";

    @Test
    void headerDeclaresEditionOnlyBeforeFirstStatement() {
        assertEquals(Optional.of("1.1"), LanguageEdition.declaredVersion(PRAGMA + "label start:\n"));
        assertEquals(Optional.of("1.1"), LanguageEdition.declaredVersion("\n// Kopf\n" + PRAGMA + "label a:\n"));
        assertEquals(Optional.empty(), LanguageEdition.declaredVersion("label start:\n" + PRAGMA));
        assertEquals(Optional.empty(), LanguageEdition.declaredVersion("label start:\n"));
    }

    @Test
    void fileWithoutHeaderUsesCurrentEdition() {
        assertEquals(LanguageEdition.CURRENT, LanguageEdition.of("label start:\n"));
        assertEquals(LanguageEdition.V1_1, LanguageEdition.of(PRAGMA + "label start:\n"));
    }

    @Test
    void unknownEditionIsRejectedWithParseError() {
        String source = "// vJava-Edition: 9.9\nlabel start:\n";
        assertTrue(LanguageEdition.ofVersion("9.9").isEmpty());
        assertThrows(IllegalArgumentException.class, () -> LanguageEdition.of(source));
        assertThrows(VJavaParseException.class,
                () -> LanguageEdition.parse(Path.of("bad.vjava"), source));
    }

    @Test
    void edition11FileParsesWithExistingKeywordsLikeUnmarkedFile() throws IOException {
        Path demo = Path.of("demo/akt2/kapitel/05_zwergenmine.vjava");
        String body = Files.readString(demo, StandardCharsets.UTF_8);
        VJavaAst.ScriptFileAst marked = LanguageEdition.parse(demo, PRAGMA + body);
        VJavaAst.ScriptFileAst plain = LanguageEdition.parse(demo, body);

        List<String> markedLabels = marked.labels().stream().map(VJavaAst.LabelNode::name).toList();
        List<String> plainLabels = plain.labels().stream().map(VJavaAst.LabelNode::name).toList();
        assertFalse(plainLabels.isEmpty(), "Demo-Kapitel muss Labels enthalten");
        assertEquals(plainLabels, markedLabels);
        assertEquals(plain.labels().get(0).statements().size(), marked.labels().get(0).statements().size());
    }
}
