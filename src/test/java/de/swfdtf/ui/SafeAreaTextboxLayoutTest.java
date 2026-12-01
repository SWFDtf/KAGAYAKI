package de.swfdtf.ui;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.SafeAreaProvider;
import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Layout-Test: Die ADV-Textbox überlappt auf iPhone- und Pixel-Profilen keinen unsicheren Bereich ({@code #5444}).
 */
class SafeAreaTextboxLayoutTest {

    private static ScriptSession session(Path dir) throws Exception {
        Files.writeString(dir.resolve("main.vjava"), "label start:\n    \"Hallo.\"\n    return\n");
        EngineAPI api = new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build());
        return new ScriptSession(ProjectScanner.scan(dir), api);
    }

    @Test
    void textboxAvoidsUnsafeAreaOnNotchedPhoneProfiles(@TempDir Path dir) throws Exception {
        for (SafeAreaProvider.DeviceProfile profile
                : new SafeAreaProvider.DeviceProfile[] {SafeAreaProvider.IPHONE_15_PRO, SafeAreaProvider.PIXEL_8}) {
            ScriptSession session = session(dir);
            SafeAreaProvider provider = new SafeAreaProvider(profile);
            session.getEngineApi().registerService(SafeAreaProvider.class, provider);
            ScreenManager sm = new ScreenManager();
            AdvDialogueScreen adv = new AdvDialogueScreen(session, sm);
            assertTrue(provider.overlapsUnsafe(adv.getDialogueBoxBounds()), "Ausgangslage überlappt");

            sm.showScreen(adv);
            adv.layout(1920.0f, 1080.0f);

            Rect2f box = adv.getDialogueBoxBounds();
            // Tatsächlich gelayoutete Knoten: Panel (Kind 0) und Sprecher-Badge (Kind 2).
            assertEquals(box, adv.getRoot().getChildren().get(0).getBounds());
            assertFalse(provider.overlapsUnsafe(adv.getRoot().getChildren().get(2).getBounds()), profile.id());
            assertFalse(provider.overlapsUnsafe(box), profile.id() + ": " + box);
            assertFalse(provider.overlapsUnsafe(adv.getSpeakerBadgeBounds()), profile.id() + " Badge");
            assertEquals(AdvDialogueScreen.PANEL_W, box.width(), 1e-3f);
            assertTrue(box.y() < AdvDialogueScreen.PANEL_Y, "Textbox rückt über Home-Indikator/Gestenleiste");
        }
    }

    @Test
    void desktopKeepsCanonicalTextboxAndNullRestoresIt(@TempDir Path dir) throws Exception {
        ScriptSession session = session(dir);
        AdvDialogueScreen adv = new AdvDialogueScreen(session, new ScreenManager());
        Rect2f canonical = new Rect2f(AdvDialogueScreen.PANEL_X, AdvDialogueScreen.PANEL_Y,
                AdvDialogueScreen.PANEL_W, AdvDialogueScreen.PANEL_H);

        adv.applySafeArea(new SafeAreaProvider(SafeAreaProvider.DESKTOP_1080P));
        assertEquals(canonical, adv.getDialogueBoxBounds());
        adv.applySafeArea(new SafeAreaProvider(SafeAreaProvider.PIXEL_8));
        adv.applySafeArea(null);
        assertEquals(canonical, adv.getDialogueBoxBounds());
    }
}
