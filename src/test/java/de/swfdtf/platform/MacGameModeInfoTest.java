package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft den Spielkategorie-Eintrag der Info.plist ({@code #5536}). Die sichtbare Aktivierung von Game Mode auf
 * macOS 14+ ist damit nicht belegt.
 */
class MacGameModeInfoTest {

    @Test
    void entryUsesGamesCategoryKey() {
        assertEquals("<key>LSApplicationCategoryType</key><string>public.app-category.games</string>",
                MacGameModeInfo.plistEntry());
    }

    @Test
    void detectsGameEntryInPlistText() {
        String plist = "<dict>" + MacGameModeInfo.plistEntry() + "</dict>";
        assertTrue(MacGameModeInfo.isGameApp(plist));
        assertFalse(MacGameModeInfo.isGameApp("<dict><key>CFBundleName</key></dict>"));
        assertFalse(MacGameModeInfo.isGameApp(null));
    }
}
