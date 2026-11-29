package de.swfdtf.e2e.tier1;

import de.swfdtf.core.AccessibilityInputBus;
import de.swfdtf.core.AccessibilityInputBus.VirtualAction;
import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineMode;
import de.swfdtf.core.VirtualActionSource;
import de.swfdtf.core.VirtualActionSources;
import de.swfdtf.e2e.support.E2eCliRunner;
import de.swfdtf.e2e.support.E2eFixtureFactory;
import de.swfdtf.e2e.support.E2ePendingFeatureAssumptions;
import de.swfdtf.e2e.support.E2eWorkspaceSupport;
import de.swfdtf.graphics.SpriteNode;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.ui.AboutScreen;
import de.swfdtf.ui.AchievementsScreen;
import de.swfdtf.ui.ChoiceMenuScreen;
import de.swfdtf.ui.ControlsScreen;
import de.swfdtf.ui.EndingsTreeScreen;
import de.swfdtf.ui.GalleryScreen;
import de.swfdtf.ui.MainMenuScreen;
import de.swfdtf.ui.MusicRoomScreen;
import de.swfdtf.ui.PreferencesScreen;
import de.swfdtf.ui.SaveLoadScreen;
import de.swfdtf.ui.ScreenManager;
import de.swfdtf.ui.TextButton;
import de.swfdtf.ui.UiNode;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #2427}: alle Standard-Menüs und eine Arena-Szene werden headless ausschließlich über
 * eingespeiste {@link AccessibilityInputBus}-Ereignisse (Sprache, Switch-Scanning, Eye-Gaze, Copilot) vollständig
 * durchgespielt. Der Test ruft weder {@code InputManager} noch {@code ScreenManager}-Dispatch direkt auf; er liest
 * nur Zustände.
 */
@Tag(E2ePendingFeatureAssumptions.TAG_TIER1)
public final class P0W8AccessibilityInputBusE2eTest {

    private static final double FIXED_DT = 1.0 / 60.0;

    /** Creates a new {@code P0W8AccessibilityInputBusE2eTest} instance. */
    public P0W8AccessibilityInputBusE2eTest() {
    }

    /**
     * Spielt Hauptmenü, alle Untermenüs, Dialog, Auswahlmenü und Arena nur über den Bus durch.
     *
     * @param tempDir temporärer Arbeitsbereich
     * @throws Exception wenn das Fixture nicht angelegt werden kann
     */
    @Test
    void allStandardMenusAndArenaArePlayableExclusivelyThroughAccessibilityBus(@TempDir Path tempDir)
            throws Exception {
        Path projectDir = tempDir.resolve("p0w8_a11y");
        E2eWorkspaceSupport.copyResourceTree("e2e/p0w8/a11y_bus", projectDir);
        E2eFixtureFactory.writeSolidPng(projectDir.resolve("assets/images/bg/bg_room.png"), 64, 64, 18, 22, 36, 255);
        E2eFixtureFactory.writeSolidPng(projectDir.resolve("assets/images/char/lena.png"), 64, 64, 88, 166, 255, 255);
        E2eFixtureFactory.writeSolidPng(
                projectDir.resolve("assets/images/sprites/player.png"), 48, 48, 60, 200, 120, 255);
        E2eFixtureFactory.writeSolidPng(
                projectDir.resolve("assets/images/sprites/chest.png"), 48, 48, 220, 170, 60, 255);

        try (EngineApplication app = E2eCliRunner.startHeadlessEngine(
                projectDir, EngineMode.STANDALONE_GAME, false)) {
            app.initialize();
            AccessibilityInputBus bus = new AccessibilityInputBus();
            VirtualActionSources.VoiceCommands voice = VirtualActionSources.VoiceCommands.withDefaults("voice");
            VirtualActionSources.SwitchScanning switches = new VirtualActionSources.SwitchScanning(
                    "switch", List.of(VirtualAction.NAV_DOWN, VirtualAction.CONFIRM, VirtualAction.CANCEL), 4);
            VirtualActionSources.EyeGazeDwell gaze = new VirtualActionSources.EyeGazeDwell("gaze", 12)
                    .addRegion("rechts", 1280, 0, 640, 1080, VirtualAction.MOVE_RIGHT, true)
                    .addRegion("links", 0, 0, 640, 1080, VirtualAction.MOVE_LEFT, true);
            VirtualActionSources.Queued copilot =
                    new VirtualActionSources.Queued("copilot", VirtualActionSource.Kind.COPILOT);
            bus.register(voice).register(switches).register(gaze).register(copilot);
            app.getApi().registerService(AccessibilityInputBus.class, bus);

            ScreenManager screens = app.getApi().requireService(ScreenManager.class);
            ScriptSession session = app.getApi().requireService(ScriptSession.class);
            step(app, 2);
            MainMenuScreen menu = (MainMenuScreen) screens.getScreen(MainMenuScreen.SCREEN_NAME);
            assertNotNull(menu);
            assertTrue(menu.isVisible());

            // 1) Alle Untermenüs des Hauptmenüs per Sprachbefehl öffnen und wieder schließen.
            Map<TextButton, String> subMenus = new LinkedHashMap<>();
            subMenus.put(menu.getLoadButton(), SaveLoadScreen.SCREEN_NAME);
            subMenus.put(menu.getGalleryButton(), GalleryScreen.SCREEN_NAME);
            subMenus.put(menu.getMusicRoomButton(), MusicRoomScreen.SCREEN_NAME);
            subMenus.put(menu.getEndingsButton(), EndingsTreeScreen.SCREEN_NAME);
            subMenus.put(menu.getAchievementsButton(), AchievementsScreen.SCREEN_NAME);
            subMenus.put(menu.getPreferencesButton(), PreferencesScreen.SCREEN_NAME);
            subMenus.put(menu.getControlsButton(), ControlsScreen.SCREEN_NAME);
            subMenus.put(menu.getAboutButton(), AboutScreen.SCREEN_NAME);
            for (Map.Entry<TextButton, String> e : subMenus.entrySet()) {
                focusByVoice(app, screens, voice, e.getKey());
                say(app, voice, "Bestätigen!");
                assertTrue(screens.getScreen(e.getValue()).isVisible(), e.getValue() + " nicht geöffnet");
                say(app, voice, "zurück");
                assertFalse(screens.getScreen(e.getValue()).isVisible(), e.getValue() + " nicht geschlossen");
                assertTrue(menu.isVisible());
            }

            // 2) Spiel über „Start“ beginnen, Dialog per Copilot fortsetzen.
            focusByVoice(app, screens, voice, menu.getStartButton());
            say(app, voice, "ok");
            assertFalse(menu.isVisible(), "Start muss das Hauptmenü schließen");
            ScriptRuntime runtime = session.getRuntime();
            assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus());
            advanceUntil(app, copilot, () -> runtime.getStatus() == ScriptRuntime.Status.WAITING_MENU);

            // 3) Auswahlmenü per Ein-Tasten-Switch-Scanning: Fokus setzen, dann bestätigen.
            assertTrue(screens.getScreen(ChoiceMenuScreen.SCREEN_NAME).isVisible());
            selectBySwitch(app, switches, VirtualAction.NAV_DOWN);
            assertNotNull(screens.getFocusedNode(), "Switch-NAV_DOWN muss eine Option fokussieren");
            selectBySwitch(app, switches, VirtualAction.CONFIRM);
            assertEquals("arena", runtime.getCurrentLabel());
            step(app, 2);

            // 4) Arena: per Blicksteuerung (Halte-Region rechts) zur Truhe laufen; die Kollision löst die Szene.
            SpriteNode player = session.getSceneController().getActiveSprite("player");
            assertNotNull(player);
            float startX = player.getTransform().getXpos();
            gaze.gaze(1600, 540);
            for (int i = 0; i < 300 && !Boolean.TRUE.equals(session.getStateStore().get("inspected")); i++) {
                step(app, 1);
            }
            assertEquals(Boolean.TRUE, session.getStateStore().get("inspected"), "Truhe nicht erreicht");
            assertEquals("rechts", gaze.heldRegion());
            assertTrue(player.getTransform().getXpos() > startX + 300.0f, "Blicksteuerung muss den Spieler bewegen");
            gaze.gazeLost();
            step(app, 2);
            assertFalse(bus.isHeld(VirtualAction.MOVE_RIGHT), "Blickverlust muss die Bewegung loslassen");

            // 5) Restliche Dialoge per Sprache bis zum Skriptende, danach Hauptmenü per Sprachbefehl.
            for (int i = 0; i < 10 && runtime.getStatus() != ScriptRuntime.Status.ENDED; i++) {
                say(app, voice, "weiter");
            }
            assertEquals(ScriptRuntime.Status.ENDED, runtime.getStatus());
            say(app, voice, "Menü");
            assertTrue(menu.isVisible(), "Sprachbefehl „Menü“ muss das Hauptmenü öffnen");

            Set<VirtualActionSource.Kind> usedKinds = EnumSet.noneOf(VirtualActionSource.Kind.class);
            for (AccessibilityInputBus.Event ev : bus.history()) {
                for (VirtualActionSource s : bus.sources()) {
                    if (s.id().equals(ev.sourceId())) {
                        usedKinds.add(s.kind());
                    }
                }
            }
            assertEquals(EnumSet.of(VirtualActionSource.Kind.VOICE, VirtualActionSource.Kind.SWITCH,
                    VirtualActionSource.Kind.EYE_GAZE, VirtualActionSource.Kind.COPILOT), usedKinds);
            assertEquals(0, voice.unrecognized());
        }
    }

    private static void step(EngineApplication app, int frames) {
        for (int i = 0; i < frames; i++) {
            app.stepOnce(FIXED_DT);
        }
    }

    private static void say(EngineApplication app, VirtualActionSources.VoiceCommands voice, String phrase) {
        assertTrue(voice.hear(phrase), "Befehl nicht erkannt: " + phrase);
        step(app, 3);
    }

    private static void focusByVoice(EngineApplication app, ScreenManager screens,
                                     VirtualActionSources.VoiceCommands voice, UiNode target) {
        for (int i = 0; i < 40 && screens.getFocusedNode() != target; i++) {
            say(app, voice, "runter");
        }
        assertEquals(target, screens.getFocusedNode(), "Fokus nicht per Sprache erreichbar");
    }

    private static void advanceUntil(EngineApplication app, VirtualActionSources.Queued copilot,
                                     BooleanSupplier done) {
        for (int i = 0; i < 20 && !done.getAsBoolean(); i++) {
            copilot.enqueue(VirtualAction.ADVANCE, AccessibilityInputBus.Phase.TAP);
            step(app, 3);
        }
        assertTrue(done.getAsBoolean(), "Copilot-ADVANCE erreicht das Ziel nicht");
    }

    private static void selectBySwitch(EngineApplication app, VirtualActionSources.SwitchScanning switches,
                                       VirtualAction wanted) {
        for (int i = 0; i < 60 && switches.highlighted() != wanted; i++) {
            step(app, 1);
        }
        assertEquals(wanted, switches.highlighted());
        switches.pressSelect();
        step(app, 3);
    }
}
