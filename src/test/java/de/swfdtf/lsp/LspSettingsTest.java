package de.swfdtf.lsp;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft die dynamisch übernommenen Einstellungen des {@link LspSettings} ({@code #5263}). */
class LspSettingsTest {

    @Test
    void defaultsApplyUntilConfigured() {
        LspSettings settings = new LspSettings();

        assertEquals("warning", settings.severityOf("NAR010_NEVER_SET_FLAG", "warning"));
        assertEquals(LspSettings.DEFAULT_INDENT, settings.indentSize());
        assertTrue(settings.feature("inlayHints", true));
        assertEquals(0L, settings.version());
    }

    @Test
    void updateAppliesSeveritiesIndentAndFeatureFlagsAndBumpsVersion() {
        LspSettings settings = new LspSettings();

        settings.update(JsonParser.parseString("""
                {"diagnostics": {"NAR010_NEVER_SET_FLAG": "off", "NAR011_CHARACTER_WITHOUT_DIALOG": "error"},
                 "formatter": {"indentSize": 2},
                 "features": {"inlayHints": false}}
                """).getAsJsonObject());

        assertEquals("off", settings.severityOf("NAR010_NEVER_SET_FLAG", "warning"));
        assertEquals("error", settings.severityOf("NAR011_CHARACTER_WITHOUT_DIALOG", "warning"));
        assertEquals(2, settings.indentSize());
        assertFalse(settings.feature("inlayHints", true));
        assertEquals(1L, settings.version());
    }

    @Test
    void laterUpdateChangesValuesWithoutRestart() {
        LspSettings settings = new LspSettings();
        settings.update(JsonParser.parseString("{\"formatter\": {\"indentSize\": 2}}").getAsJsonObject());

        settings.update(JsonParser.parseString("{\"formatter\": {\"indentSize\": 6}}").getAsJsonObject());

        assertEquals(6, settings.indentSize());
        assertEquals(2L, settings.version());
    }

    @Test
    void invalidValuesAreIgnoredAndKeepPreviousSettings() {
        LspSettings settings = new LspSettings();
        settings.update(JsonParser.parseString("{\"formatter\": {\"indentSize\": 3}}").getAsJsonObject());

        settings.update(JsonParser.parseString("""
                {"diagnostics": {"X": "fatal"},
                 "formatter": {"indentSize": 0},
                 "features": {"inlayHints": "yes"}}
                """).getAsJsonObject());

        assertEquals("warning", settings.severityOf("X", "warning"));
        assertEquals(3, settings.indentSize());
        assertTrue(settings.feature("inlayHints", true));
    }

    @Test
    void nullSectionIsIgnored() {
        LspSettings settings = new LspSettings();

        settings.update(null);

        assertEquals(0L, settings.version());
    }
}
