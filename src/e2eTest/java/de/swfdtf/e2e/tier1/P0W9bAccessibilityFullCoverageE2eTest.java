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
import de.swfdtf.tools.ProjectTemplateGenerator;
import de.swfdtf.ui.AboutScreen;
import de.swfdtf.ui.AchievementsScreen;
import de.swfdtf.ui.ChapterSelectScreen;
import de.swfdtf.ui.ChoiceMenuScreen;
import de.swfdtf.ui.CodexScreen;
import de.swfdtf.ui.ConfirmationDialogScreen;
import de.swfdtf.ui.ControlsScreen;
import de.swfdtf.ui.EndingsTreeScreen;
import de.swfdtf.ui.GalleryScreen;
import de.swfdtf.ui.HistoryLogScreen;
import de.swfdtf.ui.InputOverlayScreen;
import de.swfdtf.ui.MainMenuScreen;
import de.swfdtf.ui.MusicRoomScreen;
import de.swfdtf.ui.PreferencesScreen;
import de.swfdtf.ui.QuickMenuScreen;
import de.swfdtf.ui.QuoteBookScreen;
import de.swfdtf.ui.RelationshipOverviewScreen;
import de.swfdtf.ui.SaveLoadScreen;
import de.swfdtf.ui.Screen;
import de.swfdtf.ui.ScreenManager;
import de.swfdtf.ui.TextButton;
import de.swfdtf.ui.UiNode;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Vollständige Barrierefreiheits-Abdeckung für {@code #2427} (P0-Welle 9b): <b>alle</b> Standard-Menüs und
 * Meta-/System-Screens der Laufzeit (inkl. „Beenden“) sowie <b>alle</b> Arena-Szenen der E2E-Testprojekte werden
 * headless ausschließlich über eingespeiste {@link AccessibilityInputBus}-Ereignisse bedient. Der Test ruft weder
 * {@code InputManager}- noch {@code ScreenManager}-Dispatch direkt auf; er liest nur Zustände.
 */
@Tag(E2ePendingFeatureAssumptions.TAG_TIER1)
public final class P0W9bAccessibilityFullCoverageE2eTest {

    private static final double FIXED_DT = 1.0 / 60.0;
    private static final Pattern IMAGE_DECL =
            Pattern.compile("^image\\s+\\w+\\s*=\\s*\"([^\"]+)\"", Pattern.MULTILINE);

    /** Creates a new {@code P0W9bAccessibilityFullCoverageE2eTest} instance. */
    public P0W9bAccessibilityFullCoverageE2eTest() {
    }

    /**
     * Eingebautes Hauptmenü (alle Einträge inkl. „Weiter“ und „Beenden“), Schnellmenü (alle Einträge), Verlauf,
     * Speichern mit Überschreib-Bestätigung, Laden, Einstellungen, Auswahlmenü und Hauptmenü im laufenden Spiel —
     * nur über den Bus.
     *
     * @param tempDir temporärer Arbeitsbereich
     * @throws Exception wenn das Fixture nicht angelegt werden kann
     */
    @Test
    void allBuiltInMenusIncludingQuitArePlayableExclusivelyThroughAccessibilityBus(@TempDir Path tempDir)
            throws Exception {
        Path projectDir = prepareFixture("e2e/p0w9b/a11y_menus", tempDir.resolve("menus"));
        try (EngineApplication app = E2eCliRunner.startHeadlessEngine(projectDir, EngineMode.STANDALONE_GAME,
                false)) {
            app.initialize();
            Bus bus = Bus.attach(app);
            ScreenManager screens = app.getApi().requireService(ScreenManager.class);
            ScriptSession session = app.getApi().requireService(ScriptSession.class);
            step(app, 2);
            MainMenuScreen menu = (MainMenuScreen) screens.getScreen(MainMenuScreen.SCREEN_NAME);
            assertTrue(menu.isVisible());

            // 1) Hauptmenü: alle Untermenüs öffnen und schließen.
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
                bus.press(screens, e.getKey());
                assertTrue(screens.getScreen(e.getValue()).isVisible(), e.getValue() + " nicht geöffnet");
                bus.say("zurück");
                assertFalse(screens.getScreen(e.getValue()).isVisible(), e.getValue() + " nicht geschlossen");
                assertTrue(menu.isVisible());
            }
            assertFalse(menu.getContinueButton().isEnabled(), "ohne Spielstand ist „Weiter“ deaktiviert");

            // 2) Start, dann das Schnellmenü im Dialog vollständig bedienen.
            bus.press(screens, menu.getStartButton());
            assertFalse(menu.isVisible(), "Start muss das Hauptmenü schließen");
            ScriptRuntime runtime = session.getRuntime();
            assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus());
            bus.advanceUntil(() -> runtime.getActiveDialogue() != null
                    && runtime.getActiveDialogue().interpolatedText().startsWith("Zweite"));
            QuickMenuScreen quick = (QuickMenuScreen) screens.getScreen(QuickMenuScreen.SCREEN_NAME);
            assertTrue(quick.isVisible(), "Schnellmenü muss im Dialog sichtbar sein");

            // Verlauf
            bus.press(screens, quick.getHistoryButton());
            assertTrue(screens.getScreen(HistoryLogScreen.SCREEN_NAME).isVisible(), "Verlauf nicht geöffnet");
            bus.say("menü");
            assertFalse(screens.getScreen(HistoryLogScreen.SCREEN_NAME).isVisible(), "Verlauf nicht geschlossen");
            // Einstellungen
            bus.press(screens, quick.getPrefsButton());
            assertTrue(screens.getScreen(PreferencesScreen.SCREEN_NAME).isVisible(), "Einstellungen nicht geöffnet");
            bus.say("zurück");
            assertFalse(screens.getScreen(PreferencesScreen.SCREEN_NAME).isVisible());
            // Auto an/aus, Skip an/aus
            bus.press(screens, quick.getAutoButton());
            bus.press(screens, quick.getAutoButton());
            bus.press(screens, quick.getSkipButton());
            bus.press(screens, quick.getSkipButton());
            // Schnellspeichern / Schnellladen
            bus.press(screens, quick.getQuickSaveButton());
            assertTrue(session.getSaveManager().slotExists("quick"), "Q.Save muss den Quick-Slot schreiben");
            bus.advanceUntil(() -> runtime.getActiveDialogue() != null
                    && runtime.getActiveDialogue().interpolatedText().startsWith("Dritte"));
            bus.press(screens, quick.getQuickLoadButton());
            assertTrue(runtime.getActiveDialogue().interpolatedText().startsWith("Zweite"),
                    "Q.Load muss den Quick-Slot laden");
            // Zurück (Rollback)
            bus.advanceUntil(() -> runtime.getActiveDialogue().interpolatedText().startsWith("Dritte"));
            bus.press(screens, quick.getBackButton());
            assertTrue(runtime.getActiveDialogue().interpolatedText().startsWith("Zweite"), "Back muss zurückrollen");
            // Speichern in Slot 1, danach Überschreiben mit Bestätigungsdialog
            SaveLoadScreen saveLoad = (SaveLoadScreen) screens.getScreen(SaveLoadScreen.SCREEN_NAME);
            bus.press(screens, quick.getSaveButton());
            assertTrue(saveLoad.isVisible());
            assertEquals(SaveLoadScreen.Mode.SAVE, saveLoad.getMode());
            SaveLoadScreen.SlotCardView first = saveLoad.getVisibleCards().get(0);
            bus.press(screens, first.getActionButton());
            assertTrue(session.getSaveManager().slotExists(first.getSlotId()), "Slot nicht gespeichert");
            bus.press(screens, saveLoad.getVisibleCards().get(0).getActionButton());
            ConfirmationDialogScreen confirm =
                    (ConfirmationDialogScreen) screens.getScreen(ConfirmationDialogScreen.SCREEN_NAME);
            assertTrue(confirm.isVisible(), "Überschreiben muss bestätigt werden");
            bus.press(screens, confirm.getConfirmButton());
            assertFalse(confirm.isVisible());
            bus.say("zurück");
            assertFalse(saveLoad.isVisible(), "Speichern-Screen nicht geschlossen");
            // Auswahl überspringen
            bus.press(screens, quick.getSkipChoiceButton());
            bus.advanceUntil(() -> runtime.getStatus() == ScriptRuntime.Status.WAITING_MENU);

            // 3) Auswahlmenü per Switch-Scanning.
            assertTrue(screens.getScreen(ChoiceMenuScreen.SCREEN_NAME).isVisible());
            bus.selectBySwitch(VirtualAction.NAV_DOWN);
            bus.selectBySwitch(VirtualAction.CONFIRM);
            assertEquals("finale", runtime.getCurrentLabel());

            // 4) Hauptmenü im laufenden Spiel, „Weiter“ lädt den neuesten Spielstand. Das ist der Auto-Save, den der
            //    Koordinator beim Betreten des Auswahlmenüs schreibt (neuer als Quick-Slot und Slot 1).
            bus.say("menü");
            assertTrue(menu.isVisible(), "Menü-Befehl muss das Hauptmenü öffnen");
            assertTrue(menu.getContinueButton().isEnabled(), "mit Spielstand ist „Weiter“ aktiv");
            bus.press(screens, menu.getContinueButton());
            assertFalse(menu.isVisible(), "„Weiter“ muss das Spiel fortsetzen");
            assertEquals(ScriptRuntime.Status.WAITING_MENU, runtime.getStatus(),
                    "„Weiter“ muss den neuesten Spielstand (Auto-Save am Auswahlmenü) laden");
            assertEquals("start", runtime.getCurrentLabel());
            assertTrue(screens.getScreen(ChoiceMenuScreen.SCREEN_NAME).isVisible());

            // 5) Hauptmenü → Laden eines Slots.
            bus.say("menü");
            bus.press(screens, menu.getLoadButton());
            assertEquals(SaveLoadScreen.Mode.LOAD, saveLoad.getMode());
            bus.press(screens, saveLoad.getVisibleCards().get(0).getActionButton());
            assertFalse(saveLoad.isVisible(), "Laden schließt den Screen");
            assertFalse(menu.isVisible(), "Laden schließt das Hauptmenü");

            // 6) Bis zum Skriptende, dann Hauptmenü → „Beenden“.
            for (int i = 0; i < 12 && runtime.getStatus() != ScriptRuntime.Status.ENDED; i++) {
                if (runtime.getStatus() == ScriptRuntime.Status.WAITING_MENU) {
                    bus.selectBySwitch(VirtualAction.NAV_DOWN);
                    bus.selectBySwitch(VirtualAction.CONFIRM);
                } else {
                    bus.say("weiter");
                }
            }
            assertEquals(ScriptRuntime.Status.ENDED, runtime.getStatus());
            bus.say("menü");
            assertTrue(menu.isVisible());
            assertFalse(app.getApi().isQuitRequested());
            bus.press(screens, menu.getQuitButton());
            assertTrue(app.getApi().isQuitRequested(), "„Beenden“ muss das Beenden anfordern");
            bus.assertOnlyBusInput();
        }
    }

    /**
     * Die übrigen Meta-Screens (Kapitelauswahl, Codex, Beziehungen, Zitatebuch) und „Beenden“ über ein eigenes
     * {@code .vjava}-Hauptmenü ({@code template_main_menu} mit {@code ShowMenu(...)}/{@code Quit()}) — nur über den
     * Bus.
     *
     * @param tempDir temporärer Arbeitsbereich
     * @throws Exception wenn das Fixture nicht angelegt werden kann
     */
    @Test
    void remainingMetaScreensAreReachableThroughCustomMainMenuOnlyViaBus(@TempDir Path tempDir) throws Exception {
        Path projectDir = prepareFixture("e2e/p0w9b/a11y_meta", tempDir.resolve("meta"));
        try (EngineApplication app = E2eCliRunner.startHeadlessEngine(projectDir, EngineMode.STANDALONE_GAME,
                false)) {
            app.initialize();
            Bus bus = Bus.attach(app);
            ScreenManager screens = app.getApi().requireService(ScreenManager.class);
            step(app, 2);
            Screen custom = screens.getScreen("template_main_menu");
            assertNotNull(custom);
            assertTrue(custom.isVisible(), "eigenes Hauptmenü muss führen");
            List<TextButton> buttons = new ArrayList<>();
            collectButtons(custom.getRoot(), buttons);
            Map<String, String> targets = new LinkedHashMap<>();
            targets.put("Kapitel", ChapterSelectScreen.SCREEN_NAME);
            targets.put("Codex", CodexScreen.SCREEN_NAME);
            targets.put("Beziehungen", RelationshipOverviewScreen.SCREEN_NAME);
            targets.put("Zitate", QuoteBookScreen.SCREEN_NAME);
            for (Map.Entry<String, String> e : targets.entrySet()) {
                bus.press(screens, button(buttons, e.getKey()));
                assertTrue(screens.getScreen(e.getValue()).isVisible(), e.getValue() + " nicht geöffnet");
                bus.say("menü");
                assertFalse(screens.getScreen(e.getValue()).isVisible(), e.getValue() + " nicht geschlossen");
                assertTrue(custom.isVisible());
            }
            assertFalse(app.getApi().isQuitRequested());
            bus.press(screens, button(buttons, "Beenden"));
            assertTrue(app.getApi().isQuitRequested(), "„Beenden“ muss das Beenden anfordern");
            bus.assertOnlyBusInput();
        }
    }

    /**
     * Alle Arena-Szenen der E2E-Testprojekte (Fixtures mit {@code wasd_init}) werden nur über den Bus gespielt:
     * Dialoge per Copilot/Sprache, Bewegung per Blicksteuerung bzw. Sprach-Halten, Auswahl per Switch, Interaktion
     * ({@code on_interact}) per Sprachbefehl „untersuchen“ → Taste {@code E}.
     *
     * @param tempDir temporärer Arbeitsbereich
     * @throws Exception wenn ein Fixture nicht angelegt werden kann
     */
    @Test
    void allArenaScenesOfTheTestProjectsArePlayableExclusivelyThroughAccessibilityBus(@TempDir Path tempDir)
            throws Exception {
        assertEquals(List.of("e2e/f02/arena_baseline", "e2e/f02/snapshot_debug", "e2e/f06/prompt_trigger",
                        "e2e/f06/remap_and_a11y", "e2e/p0w8/a11y_bus", "e2e/p0w9b/arena_interact"),
                arenaFixtures(), "neue Arena-Fixtures müssen in diesen Test aufgenommen werden");

        playArena(tempDir, "e2e/f02/arena_baseline", (app, bus, session) -> {
            bus.advanceUntil(() -> session.getSceneController().getMotionController().hasActiveWasd());
            walkRightUntil(app, bus, () -> "goal_hit".equals(session.getRuntime().getCurrentLabel()));
        });
        playArena(tempDir, "e2e/f02/snapshot_debug", (app, bus, session) -> {
            walkRightUntil(app, bus, () -> "goal_reached".equals(session.getRuntime().getCurrentLabel()));
        });
        playArena(tempDir, "e2e/f06/prompt_trigger", (app, bus, session) -> {
            walkRightUntil(app, bus, () -> Boolean.TRUE.equals(session.getStateStore().get("inspected")));
        });
        playArena(tempDir, "e2e/f06/remap_and_a11y", (app, bus, session) -> {
            bus.advanceUntil(() -> session.getRuntime().getStatus() == ScriptRuntime.Status.WAITING_MENU);
            bus.selectBySwitch(VirtualAction.NAV_DOWN);
            bus.selectBySwitch(VirtualAction.CONFIRM);
            assertEquals("wasd_scene", session.getRuntime().getCurrentLabel());
            step(app, 2);
            SpriteNode player = session.getSceneController().getActiveSprite("player");
            float startX = player.getTransform().getXpos();
            bus.say("geh rechts");
            step(app, 60);
            bus.say("stopp");
            assertTrue(player.getTransform().getXpos() > startX + 150.0f, "Sprach-Halten muss den Spieler bewegen");
        });
        playArena(tempDir, "e2e/p0w8/a11y_bus", (app, bus, session) -> {
            bus.advanceUntil(() -> session.getRuntime().getStatus() == ScriptRuntime.Status.WAITING_MENU);
            bus.selectBySwitch(VirtualAction.NAV_DOWN);
            bus.selectBySwitch(VirtualAction.CONFIRM);
            assertEquals("arena", session.getRuntime().getCurrentLabel());
            step(app, 2);
            walkRightUntil(app, bus, () -> Boolean.TRUE.equals(session.getStateStore().get("inspected")));
        });
        playArena(tempDir, "e2e/p0w9b/arena_interact", (app, bus, session) -> {
            SpriteNode player = session.getSceneController().getActiveSprite("player");
            assertNotNull(player);
            bus.say("untersuchen");
            assertFalse(Boolean.TRUE.equals(session.getStateStore().get("opened")), "Truhe ist noch zu weit weg");
            SpriteNode chest = session.getSceneController().getActiveSprite("chest");
            walkRightUntil(app, bus, () -> chest.getTransform().getXpos() - player.getTransform().getXpos() < 80.0f);
            bus.say("untersuchen");
            assertEquals(Boolean.TRUE, session.getStateStore().get("opened"), "on_interact muss an E gebunden sein");
            assertEquals("open_chest", session.getRuntime().getCurrentLabel());
        });
    }

    /**
     * Alle Arena-Szenen der Projektvorlagen ({@link ProjectTemplateGenerator.TemplateType}-Skripte mit
     * {@code wasd_init}) werden nur über den Bus gespielt: Einstieg über das eingebaute Hauptmenü,
     * Bewegung per Blicksteuerung, Springen per Copilot-ADVANCE, Auswahl per Switch.
     *
     * @param tempDir temporärer Arbeitsbereich
     * @throws Exception wenn eine Vorlage nicht erzeugt werden kann
     */
    @Test
    void allArenaScenesOfTheProjectTemplatesArePlayableExclusivelyThroughAccessibilityBus(@TempDir Path tempDir)
            throws Exception {
        assertEquals(List.of(ProjectTemplateGenerator.TemplateType.FULL_DEMO,
                        ProjectTemplateGenerator.TemplateType.ACTION_ADVENTURE_2D,
                        ProjectTemplateGenerator.TemplateType.TUTORIAL_5_MIN,
                        ProjectTemplateGenerator.TemplateType.SANDBOX_2D_LAB,
                        ProjectTemplateGenerator.TemplateType.TOP_DOWN_RPG,
                        ProjectTemplateGenerator.TemplateType.ACTION_PLATFORMER_2D),
                arenaTemplates(tempDir.resolve("scan")),
                "neue Arena-Vorlagen müssen in diesen Test aufgenommen werden");

        playTemplate(tempDir, ProjectTemplateGenerator.TemplateType.FULL_DEMO, (app, bus, session) -> {
            ScreenManager screens = app.getApi().requireService(ScreenManager.class);
            pressBuiltInStart(app, bus);
            bus.advanceUntil(() -> session.getRuntime().getStatus() == ScriptRuntime.Status.WAITING_MENU);
            Screen choices = screens.getScreen(ChoiceMenuScreen.SCREEN_NAME);
            List<TextButton> buttons = new ArrayList<>();
            collectButtons(choices.getRoot(), buttons);
            bus.press(screens, button(buttons, "Interaktive WASD- & Physik-Arena testen."));
            // Headless haben Sprites die Platzhaltergröße 600×960 (keine GL-Textur); Spieler (x=200) und Stern
            // überlappen dadurch schon beim Betreten, die Arena endet sofort im Sieg-Label.
            walkRightUntil(app, bus, () -> "arena_victory".equals(session.getRuntime().getCurrentLabel()));
        });
        playTemplate(tempDir, ProjectTemplateGenerator.TemplateType.ACTION_ADVENTURE_2D, (app, bus, session) -> {
            // Headless überlappen alle Platzhalter-Hitboxen (600×960) beim Betreten: Schlüssel, Wächter und Tor
            // lösen sofort aus, das Rätsel ist mit Schlüssel gelöst.
            pressBuiltInStart(app, bus);
            bus.advanceUntil(() -> "quest_complete".equals(session.getRuntime().getCurrentLabel()));
            assertEquals(Boolean.TRUE, session.getStateStore().get("has_vault_key"));
            assertEquals(Boolean.TRUE, session.getStateStore().get("quest_done"));
        });
        playTemplate(tempDir, ProjectTemplateGenerator.TemplateType.TUTORIAL_5_MIN, (app, bus, session) -> {
            pressBuiltInStart(app, bus);
            bus.advanceUntil(() -> session.getRuntime().getStatus() == ScriptRuntime.Status.WAITING_MENU);
            bus.selectBySwitch(VirtualAction.NAV_DOWN);
            bus.selectBySwitch(VirtualAction.CONFIRM);
            assertTrue(session.getSceneController().getMotionController().hasActiveWasd(), "Tutorial-Arena aktiv");
            walkRightUntil(app, bus, () -> "tutorial_done".equals(session.getRuntime().getCurrentLabel()));
        });
        playTemplate(tempDir, ProjectTemplateGenerator.TemplateType.SANDBOX_2D_LAB, (app, bus, session) -> {
            pressBuiltInStart(app, bus);
            assertTrue(session.getSceneController().getMotionController().hasActiveWasd(), "Labor-Arena aktiv");
            walkRightUntil(app, bus, () -> "lab_goal".equals(session.getRuntime().getCurrentLabel()));
        });
        playTemplate(tempDir, ProjectTemplateGenerator.TemplateType.TOP_DOWN_RPG, (app, bus, session) -> {
            pressBuiltInStart(app, bus);
            bus.advanceUntil(() -> "village_idle".equals(session.getRuntime().getCurrentLabel()));
            assertTrue(session.getSceneController().getMotionController().hasActiveWasd(), "Dorf-Arena aktiv");
            walkRightUntil(app, bus, () -> "Gewölbe".equals(session.getStateStore().get("area_name")));
        });
        playTemplate(tempDir, ProjectTemplateGenerator.TemplateType.ACTION_PLATFORMER_2D, (app, bus, session) -> {
            pressBuiltInStart(app, bus);
            bus.advanceUntil(() -> "stage_idle".equals(session.getRuntime().getCurrentLabel()));
            runAndJumpUntil(app, bus, () -> "boss_idle".equals(session.getRuntime().getCurrentLabel()));
            runAndJumpUntil(app, bus, () -> "boss_victory".equals(session.getRuntime().getCurrentLabel()));
        });
    }

    /**
     * Beide Arena-Szenen des Demo-Projekts „Schneewittchen“ ({@code demo/project}, Kapitel 3/4: Waldflucht und
     * Sammelsequenz) werden vom Hauptmenü bis zum Skriptende nur über den Bus gespielt.
     *
     * @param tempDir temporärer Arbeitsbereich
     * @throws Exception wenn das Demo-Projekt nicht kopiert werden kann
     */
    @Test
    void allArenaScenesOfTheDemoProjectArePlayableExclusivelyThroughAccessibilityBus(@TempDir Path tempDir)
            throws Exception {
        Path projectDir = copyDemoProject(tempDir.resolve("demo"));
        try (EngineApplication app = E2eCliRunner.startHeadlessEngine(projectDir, EngineMode.STANDALONE_GAME,
                false)) {
            app.initialize();
            Bus bus = Bus.attach(app);
            ScriptSession session = app.getApi().requireService(ScriptSession.class);
            ScriptRuntime runtime = session.getRuntime();
            step(app, 2);
            pressBuiltInStart(app, bus);
            Set<String> arenaEntries = Set.of("kapitel_3_flucht_in_den_wald", "kapitel_4_haus_der_zwerge");
            Set<String> walked = new LinkedHashSet<>();
            Set<String> visited = new LinkedHashSet<>();
            for (int i = 0; i < 600 && runtime.getStatus() != ScriptRuntime.Status.ENDED; i++) {
                String label = runtime.getCurrentLabel();
                visited.add(label);
                if (session.getSceneController().getMotionController().hasActiveWasd()
                        && arenaEntries.contains(label) && walked.add(label)) {
                    walkRightUntil(app, bus, () -> !label.equals(runtime.getCurrentLabel()));
                } else if (runtime.getStatus() == ScriptRuntime.Status.WAITING_MENU) {
                    bus.selectBySwitch(VirtualAction.NAV_DOWN);
                    bus.selectBySwitch(VirtualAction.CONFIRM);
                } else if (runtime.getStatus() == ScriptRuntime.Status.WAITING_INPUT) {
                    // `input`-Abfrage (Namenseingabe): „Bestätigen“-Knopf per Sprache fokussieren und bestätigen
                    ScreenManager screens = app.getApi().requireService(ScreenManager.class);
                    InputOverlayScreen overlay = (InputOverlayScreen) screens.getScreen(InputOverlayScreen.SCREEN_NAME);
                    bus.press(screens, overlay.getConfirmButton());
                } else {
                    bus.say("weiter");
                }
            }
            assertEquals(ScriptRuntime.Status.ENDED, runtime.getStatus(), "Demo-Skriptende nicht erreicht");
            assertTrue(walked.contains("kapitel_3_flucht_in_den_wald") && visited.contains("wald_ast_ausweichen"),
                    "Waldflucht-Arena muss per Blicksteuerung gelöst werden: " + walked);
            // Headless überlappen die Platzhalter-Hitboxen (600×960) der Sammelobjekte bereits beim Betreten.
            assertTrue(visited.stream().anyMatch(l -> l.startsWith("sammle_")) && visited.contains("zwergenhaus_abend"),
                    "Sammel-Arena muss durchlaufen werden: " + visited);
            bus.assertOnlyBusInput();
        }
    }

    @FunctionalInterface
    private interface ArenaPlay {
        void play(EngineApplication app, Bus bus, ScriptSession session);
    }

    private static void playArena(Path tempDir, String fixture, ArenaPlay play) throws IOException {
        Path projectDir = prepareFixture(fixture, tempDir.resolve(fixture.replace('/', '_')));
        try (EngineApplication app = E2eCliRunner.startHeadlessEngine(projectDir, EngineMode.STANDALONE_GAME,
                false)) {
            app.initialize();
            Bus bus = Bus.attach(app);
            ScreenManager screens = app.getApi().requireService(ScreenManager.class);
            ScriptSession session = app.getApi().requireService(ScriptSession.class);
            step(app, 2);
            MainMenuScreen menu = (MainMenuScreen) screens.getScreen(MainMenuScreen.SCREEN_NAME);
            bus.press(screens, menu.getStartButton());
            assertFalse(menu.isVisible(), fixture + ": Start muss das Hauptmenü schließen");
            play.play(app, bus, session);
            ScriptRuntime runtime = session.getRuntime();
            for (int i = 0; i < 20 && runtime.getStatus() != ScriptRuntime.Status.ENDED; i++) {
                bus.say("weiter");
            }
            assertEquals(ScriptRuntime.Status.ENDED, runtime.getStatus(), fixture + ": Skriptende nicht erreicht");
            bus.assertOnlyBusInput();
        }
    }

    private static void playTemplate(Path tempDir, ProjectTemplateGenerator.TemplateType type, ArenaPlay play)
            throws IOException {
        Path projectDir = ProjectTemplateGenerator.generate(tempDir.resolve(type.name().toLowerCase(Locale.ROOT)),
                "A11y " + type.name(), "2D", type);
        try (EngineApplication app = E2eCliRunner.startHeadlessEngine(projectDir, EngineMode.STANDALONE_GAME,
                false)) {
            app.initialize();
            Bus bus = Bus.attach(app);
            ScriptSession session = app.getApi().requireService(ScriptSession.class);
            step(app, 2);
            play.play(app, bus, session);
            ScriptRuntime runtime = session.getRuntime();
            for (int i = 0; i < 20 && runtime.getStatus() != ScriptRuntime.Status.ENDED; i++) {
                bus.say("weiter");
            }
            // Erkundungs-Vorlagen halten das Skript offen (nach `return` ignoriert die Laufzeit Kollisionssprünge).
            boolean roaming = runtime.getStatus() == ScriptRuntime.Status.PAUSING
                    && runtime.getCurrentLabel().endsWith("_idle");
            if (!roaming) {
                assertEquals(ScriptRuntime.Status.ENDED, runtime.getStatus(), type + ": Skriptende nicht erreicht");
            }
            bus.assertOnlyBusInput();
        }
    }

    private static Path copyDemoProject(Path target) throws IOException {
        Path source = E2eWorkspaceSupport.repoRoot().resolve("demo/project");
        List<String> skipped = List.of("build", "dist", "saves");
        try (var files = Files.walk(source)) {
            for (Path p : (Iterable<Path>) files::iterator) {
                Path rel = source.relativize(p);
                if (rel.getNameCount() > 0 && skipped.contains(rel.getName(0).toString())) {
                    continue;
                }
                Path dest = target.resolve(rel.toString());
                if (Files.isDirectory(p)) {
                    Files.createDirectories(dest);
                } else {
                    Files.copy(p, dest);
                }
            }
        }
        return target;
    }

    private static void pressBuiltInStart(EngineApplication app, Bus bus) {
        ScreenManager screens = app.getApi().requireService(ScreenManager.class);
        MainMenuScreen menu = (MainMenuScreen) screens.getScreen(MainMenuScreen.SCREEN_NAME);
        bus.press(screens, menu.getStartButton());
        assertFalse(menu.isVisible(), "Start muss das Hauptmenü schließen");
    }

    private static List<ProjectTemplateGenerator.TemplateType> arenaTemplates(Path scanDir) throws IOException {
        List<ProjectTemplateGenerator.TemplateType> result = new ArrayList<>();
        for (ProjectTemplateGenerator.TemplateType type : ProjectTemplateGenerator.TemplateType.values()) {
            Path dir = ProjectTemplateGenerator.generate(scanDir.resolve(type.name()), "Scan", "2D", type);
            try (var files = Files.walk(dir)) {
                boolean arena = files.filter(p -> p.getFileName().toString().endsWith(".vjava"))
                        .anyMatch(p -> readUnchecked(p).contains("wasd_init"));
                if (arena) {
                    result.add(type);
                }
            }
        }
        return result;
    }

    private static String readUnchecked(Path file) {
        try {
            return Files.readString(file);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private static void walkRightUntil(EngineApplication app, Bus bus, BooleanSupplier done) {
        bus.gaze.gaze(1600, 540);
        for (int i = 0; i < 900 && !done.getAsBoolean(); i++) {
            step(app, 1);
        }
        bus.gaze.gazeLost();
        step(app, 2);
        assertTrue(done.getAsBoolean(), "Blicksteuerung erreicht das Ziel nicht");
        assertFalse(bus.bus.isHeld(VirtualAction.MOVE_RIGHT), "Blickverlust muss die Bewegung loslassen");
    }

    /** Läuft per Blicksteuerung nach rechts und springt alle 40 Frames per Copilot-ADVANCE. */
    private static void runAndJumpUntil(EngineApplication app, Bus bus, BooleanSupplier done) {
        bus.gaze.gaze(1600, 540);
        for (int i = 0; i < 2400 && !done.getAsBoolean(); i++) {
            if (i % 40 == 0) {
                bus.copilot.enqueue(VirtualAction.ADVANCE, AccessibilityInputBus.Phase.TAP);
            }
            step(app, 1);
        }
        bus.gaze.gazeLost();
        step(app, 2);
        assertTrue(done.getAsBoolean(), "Blicksteuerung und Sprung erreichen das Ziel nicht");
    }

    private static List<String> arenaFixtures() throws IOException {
        Path root = E2eWorkspaceSupport.repoRoot().resolve("src/e2eTest/resources/e2e");
        List<String> result = new ArrayList<>();
        try (var files = Files.walk(root)) {
            for (Path p : (Iterable<Path>) files::iterator) {
                if (p.getFileName().toString().endsWith(".vjava") && Files.readString(p).contains("wasd_init")) {
                    result.add("e2e/" + root.relativize(p.getParent()).toString().replace('\\', '/'));
                }
            }
        }
        result.sort(String::compareTo);
        return result;
    }

    private static Path prepareFixture(String resource, Path projectDir) throws IOException {
        E2eWorkspaceSupport.copyResourceTree(resource, projectDir);
        String script = Files.readString(projectDir.resolve("main.vjava"));
        Matcher m = IMAGE_DECL.matcher(script);
        int shade = 40;
        while (m.find()) {
            Path image = projectDir.resolve(m.group(1));
            if (!Files.exists(image)) {
                E2eFixtureFactory.writeSolidPng(image, 48, 48, shade, 200 - shade, 120, 255);
                shade = (shade + 50) % 200;
            }
        }
        return projectDir;
    }

    private static void collectButtons(UiNode node, List<TextButton> out) {
        if (node == null) {
            return;
        }
        if (node instanceof TextButton b) {
            out.add(b);
        }
        for (UiNode child : node.getChildren()) {
            collectButtons(child, out);
        }
    }

    private static TextButton button(List<TextButton> buttons, String text) {
        for (TextButton b : buttons) {
            if (text.equals(b.getText())) {
                return b;
            }
        }
        throw new AssertionError("Button nicht gefunden: " + text);
    }

    private static void step(EngineApplication app, int frames) {
        for (int i = 0; i < frames; i++) {
            app.stepOnce(FIXED_DT);
        }
    }

    /** Bus mit allen vier Referenzquellen und Hilfsabläufen; liest nur Zustände. */
    private static final class Bus {
        private final EngineApplication app;
        private final AccessibilityInputBus bus = new AccessibilityInputBus();
        private final VirtualActionSources.VoiceCommands voice =
                VirtualActionSources.VoiceCommands.withDefaults("voice");
        private final VirtualActionSources.SwitchScanning switches = new VirtualActionSources.SwitchScanning(
                "switch", List.of(VirtualAction.NAV_DOWN, VirtualAction.CONFIRM, VirtualAction.CANCEL), 4);
        private final VirtualActionSources.EyeGazeDwell gaze = new VirtualActionSources.EyeGazeDwell("gaze", 12)
                .addRegion("rechts", 1280, 0, 640, 1080, VirtualAction.MOVE_RIGHT, true)
                .addRegion("links", 0, 0, 640, 1080, VirtualAction.MOVE_LEFT, true);
        private final VirtualActionSources.Queued copilot =
                new VirtualActionSources.Queued("copilot", VirtualActionSource.Kind.COPILOT);

        private Bus(EngineApplication app) {
            this.app = app;
            bus.register(voice).register(switches).register(gaze).register(copilot);
        }

        static Bus attach(EngineApplication app) {
            Bus b = new Bus(app);
            app.getApi().registerService(AccessibilityInputBus.class, b.bus);
            return b;
        }

        void say(String phrase) {
            assertTrue(voice.hear(phrase), "Befehl nicht erkannt: " + phrase);
            step(app, 3);
        }

        /** Fokussiert {@code target} per Sprachbefehl „runter“ und bestätigt per Sprache. */
        void press(ScreenManager screens, UiNode target) {
            for (int i = 0; i < 60 && screens.getFocusedNode() != target; i++) {
                say("runter");
            }
            assertEquals(target, screens.getFocusedNode(), "Fokus nicht per Sprache erreichbar: " + describe(target));
            say("bestätigen");
        }

        void advanceUntil(BooleanSupplier done) {
            for (int i = 0; i < 20 && !done.getAsBoolean(); i++) {
                copilot.enqueue(VirtualAction.ADVANCE, AccessibilityInputBus.Phase.TAP);
                step(app, 3);
            }
            assertTrue(done.getAsBoolean(), "Copilot-ADVANCE erreicht das Ziel nicht");
        }

        void selectBySwitch(VirtualAction wanted) {
            for (int i = 0; i < 60 && switches.highlighted() != wanted; i++) {
                step(app, 1);
            }
            assertEquals(wanted, switches.highlighted());
            switches.pressSelect();
            step(app, 3);
        }

        void assertOnlyBusInput() {
            assertEquals(0, voice.unrecognized());
            assertTrue(bus.totalEvents() > 0);
        }

        private static String describe(UiNode node) {
            return node instanceof TextButton b ? "Button '" + b.getText() + "'" : String.valueOf(node);
        }
    }
}
