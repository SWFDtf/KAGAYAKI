package de.swfdtf.lsp;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5267}: Ein Verweis auf eine Audiodatei an einer Bildstelle wird als Typfehler gemeldet,
 * auch wenn die Datei im Arbeitsbereich fehlt.
 */
class AssetReferenceCheckerTest {

    private static final String URI = "file:///ws/assets.vjava";

    private static List<AnalysisDatabase.Diagnostic> check(String text) {
        AnalysisDatabase db = new AnalysisDatabase();
        db.setFileText(URI, text);
        return AssetReferenceChecker.check(db, URI);
    }

    @Test
    void audioFileAtImageSpotIsTypeError() {
        List<AnalysisDatabase.Diagnostic> found = check("image bg_park = \"audio/theme.ogg\"\n");
        assertEquals(1, found.size(), found.toString());
        AnalysisDatabase.Diagnostic d = found.get(0);
        assertEquals(AssetReferenceChecker.TYPE_MISMATCH, d.code());
        assertEquals(AnalysisDatabase.Severity.ERROR, d.severity());
        assertEquals(1, d.line());
        assertEquals(18, d.column(), "Spalte des Pfads");
        assertTrue(d.message().contains("erwartet Bild"), d.message());
    }

    @Test
    void matchingTypesAreAccepted() {
        assertTrue(check("image bg = \"bg/park.png\"\nplay music \"audio/theme.ogg\"\n").isEmpty());
    }

    @Test
    void imageInPlayAndFontTagAreTypeErrors() {
        List<AnalysisDatabase.Diagnostic> found = check(
                "play sound \"bg/park.png\"\nlabel a:\n    \"{font=bg/park.png}Hallo\"\n");
        assertEquals(2, found.size(), found.toString());
        assertTrue(found.stream().allMatch(d -> d.code().equals(AssetReferenceChecker.TYPE_MISMATCH)));
    }

    @Test
    void unknownExtensionsAreNotJudged() {
        assertTrue(check("image x = \"bg/park.xyz\"\n").isEmpty());
    }
}
