package de.swfdtf.lsp;

import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Teil von {@code #5381}: Sprachauswahl aus der Client-Locale und Übersetzung der Asset-Diagnose mit Rückfall auf
 * Deutsch.
 */
class LspMessageBundleTest {

    @Test
    void negotiateSelectsTheSupportedLanguageOrFallsBackToGerman() {
        assertEquals(Locale.JAPANESE, LspMessageBundle.negotiate("ja"));
        assertEquals(Locale.JAPANESE, LspMessageBundle.negotiate("ja-JP"));
        assertEquals(Locale.ENGLISH, LspMessageBundle.negotiate("en_US"));
        assertEquals(Locale.GERMAN, LspMessageBundle.negotiate("de-DE"));
        assertEquals(Locale.GERMAN, LspMessageBundle.negotiate("fr"));
        assertEquals(Locale.GERMAN, LspMessageBundle.negotiate(null));
    }

    @Test
    void assetDiagnosticIsFormattedInTheRequestedLanguage() {
        assertEquals("Asset nicht gefunden: a.png",
                LspMessageBundle.message("ASSET_MISSING", Locale.GERMAN, "a.png"));
        assertEquals("Asset not found: a.png",
                LspMessageBundle.message("ASSET_MISSING", Locale.ENGLISH, "a.png"));
        assertEquals("\u30a2\u30bb\u30c3\u30c8\u304c\u898b\u3064\u304b\u308a\u307e\u305b\u3093: a.png",
                LspMessageBundle.message("ASSET_MISSING", Locale.JAPANESE, "a.png"));
        assertEquals("Asset nicht gefunden: a.png",
                LspMessageBundle.message("ASSET_MISSING", Locale.FRENCH, "a.png"));
    }

    @Test
    void unknownKeyIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> LspMessageBundle.message("UNBEKANNT", Locale.GERMAN));
    }
}
