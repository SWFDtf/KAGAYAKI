package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Prüft {@link PlatformConfigMerger} gegen das Akzeptanzkriterium von {@code #5484}.
 */
class PlatformConfigMergerTest {

    private static final Map<String, String> BASE = Map.of("texture.max", "8192", "audio.rate", "48000");
    private static final Map<String, Map<String, String>> SECTIONS = Map.of(
            "web", Map.of("texture.max", "2048", "audio.rate", "22050"),
            "android", Map.of("texture.max", "4096"));

    @Test
    void webAndDesktopEffectiveValuesMatchExpectation() {
        Map<String, String> web = PlatformConfigMerger.effective(BASE, SECTIONS, "web");
        Map<String, String> desktop = PlatformConfigMerger.effective(BASE, SECTIONS, "desktop");

        assertEquals("2048", web.get("texture.max"));
        assertEquals("22050", web.get("audio.rate"));
        assertEquals("8192", desktop.get("texture.max"));
        assertEquals("48000", desktop.get("audio.rate"));
    }

    @Test
    void partialOverrideKeepsUnlistedBaseValues() {
        Map<String, String> android = PlatformConfigMerger.effective(BASE, SECTIONS, "android");

        assertEquals("4096", android.get("texture.max"));
        assertEquals("48000", android.get("audio.rate"));
    }
}
