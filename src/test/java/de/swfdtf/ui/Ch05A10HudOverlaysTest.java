package de.swfdtf.ui;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.InputDeviceAndAccessibilityServices.RumbleEffect;
import de.swfdtf.core.InputManager;
import de.swfdtf.core.KeybindingRemapper;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.WeatherOverlayController.WeatherPreset;
import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.state.AccessibilityProfileShare;
import de.swfdtf.state.PreferencesState;
import de.swfdtf.state.WorldClock;
import de.swfdtf.tools.ProjectTemplateGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Kapitel 5, Teil A10: HUD und Overlays. */
class Ch05A10HudOverlaysTest {

    private static final double FRAME = 1.0 / 60;

    @TempDir
    Path tempDir;

    private EngineApplication app;
    private ScreenManager screens;

    private static Path script(Path dir, String config) throws IOException {
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("main.vjava"), config + """

                define l = Character("Lena")

                label start:
                    $ flag = 7
                    l "Eins."
                    l "Zwei."
                    return
                """);
        return dir;
    }

    private EngineApplication game(Path dir) {
        EngineApplication running = new EngineApplication(
                EngineConfig.builder().projectDir(dir).headless(true).build(), null, new GameRuntimeCoordinator(true));
        app = running;
        app.initialize();
        screens = app.getApi().requireService(ScreenManager.class);
        frame();
        frame();
        return running;
    }

    private void frame() {
        app.stepOnce(FRAME);
    }

    private InputManager input() {
        return app.getApi().getInput();
    }

    private void press(int key) {
        input().onKey(key, 0, GLFW.GLFW_PRESS, 0);
        frame();
        input().onKey(key, 0, GLFW.GLFW_RELEASE, 0);
        frame();
    }

    private boolean visible(String screen) {
        return screens.getScreen(screen).isVisible();
    }

    private ScriptSession session(String name) throws IOException {
        Path root = ProjectTemplateGenerator.generate(tempDir.resolve(name), "A10", "2D",
                ProjectTemplateGenerator.TemplateType.STARTER);
        return new ScriptSession(ProjectScanner.scan(root),
                new EngineAPI(EngineConfig.builder().projectDir(root).headless(true).build()));
    }

    // ---------------------------------------------------------------- #1962

    @Test
    void attractModeReturnsToMainMenuOnMouseOrKeyWithinOneFrame() throws IOException {
        Path dir = script(tempDir.resolve("attract"),
                "config:\n    attract_seconds = 0.5\n    attract_text = \"Demo eins|Demo zwei\"\n");
        try (EngineApplication running = game(dir)) {
            Runnable waitIdle = () -> {
                for (int i = 0; i < 60; i++) {
                    frame();
                }
                assertTrue(visible(IdleAttractDemoOverlay.SCREEN_NAME), "nach Ruhezeit eingeblendet");
            };
            waitIdle.run();
            assertEquals("Demo eins",
                    ((IdleAttractDemoOverlay) screens.getScreen(IdleAttractDemoOverlay.SCREEN_NAME)).currentText());

            input().onCursorPos(300, 200);
            frame();
            input().onCursorPos(305, 200);
            frame();
            assertFalse(visible(IdleAttractDemoOverlay.SCREEN_NAME), "Mausbewegung: im selben Frame");
            assertTrue(visible(MainMenuScreen.SCREEN_NAME));

            waitIdle.run();
            input().onKey(GLFW.GLFW_KEY_ENTER, 0, GLFW.GLFW_PRESS, 0);
            frame();
            assertFalse(visible(IdleAttractDemoOverlay.SCREEN_NAME), "Taste: im selben Frame");
            input().onKey(GLFW.GLFW_KEY_ENTER, 0, GLFW.GLFW_RELEASE, 0);
            frame();
            assertTrue(visible(MainMenuScreen.SCREEN_NAME), "die weckende Taste startet nichts");

            waitIdle.run();
            input().onMouseButton(GLFW.GLFW_MOUSE_BUTTON_LEFT, GLFW.GLFW_PRESS, 0);
            frame();
            input().onMouseButton(GLFW.GLFW_MOUSE_BUTTON_LEFT, GLFW.GLFW_RELEASE, 0);
            frame();
            assertFalse(visible(IdleAttractDemoOverlay.SCREEN_NAME));
            assertTrue(visible(MainMenuScreen.SCREEN_NAME));
        }
    }

    // ---------------------------------------------------------------- #1964

    @Test
    void consoleAnswersUiDumpAndStateGetInTheSameFrame() throws IOException {
        Path dir = script(tempDir.resolve("console"), "config:\n    dev_console = true\n");
        try (EngineApplication running = game(dir)) {
            ScriptSession session = app.getApi().requireService(ScriptSession.class);
            screens.hideScreenImmediate(MainMenuScreen.SCREEN_NAME);
            session.start("start");
            frame();
            press(GLFW.GLFW_KEY_F1);
            QuakeStyleDevConsole console =
                    (QuakeStyleDevConsole) screens.getScreen(QuakeStyleDevConsole.SCREEN_NAME);
            assertTrue(console.isVisible());

            for (String command : new String[] {"state.get $flag", "ui.dump"}) {
                for (char ch : command.toCharArray()) {
                    input().onChar(ch);
                }
                frame();
                assertEquals(command, console.input().getText());
                int before = console.lines().size();
                input().onKey(GLFW.GLFW_KEY_ENTER, 0, GLFW.GLFW_PRESS, 0);
                frame();
                assertTrue(console.lines().size() > before + 1, "Antwort innerhalb eines Frames: " + command);
                input().onKey(GLFW.GLFW_KEY_ENTER, 0, GLFW.GLFW_RELEASE, 0);
                frame();
            }
            List<String> text = console.lines().stream().map(QuakeStyleDevConsole.Line::text).toList();
            assertTrue(text.contains("$flag = 7"), text.toString());
            assertTrue(text.stream().anyMatch(t -> t.startsWith(AdvDialogueScreen.SCREEN_NAME)), text.toString());

            // Verlauf und Vervollständigung.
            press(GLFW.GLFW_KEY_UP);
            assertEquals("ui.dump", console.input().getText());
            console.input().setText("state.g");
            press(GLFW.GLFW_KEY_TAB);
            assertEquals("state.get ", console.input().getText());
            console.input().setText("state.get $fl");
            press(GLFW.GLFW_KEY_TAB);
            assertEquals("state.get $flag", console.input().getText());

            app.getApi().logWarn("Achtung");
            console.setFilter(QuakeStyleDevConsole.Level.ERROR);
            assertTrue(console.lines().stream().noneMatch(l -> l.text().endsWith("Achtung")));
            console.setFilter(QuakeStyleDevConsole.Level.WARN);
            assertTrue(console.lines().stream()
                    .anyMatch(l -> l.text().endsWith("Achtung") && l.level() == QuakeStyleDevConsole.Level.WARN));

            press(GLFW.GLFW_KEY_F1);
            assertFalse(console.isVisible());
        }
    }

    // ---------------------------------------------------------------- #1966

    @Test
    void streamerModeReplacesAllPathsInTheSaveLoadScreenAtOnce() throws IOException {
        ScriptSession session = session("streamer");
        session.start("start");
        String user = System.getProperty("user.name");
        List<String> paths = List.of("/home/anna/Mods/dlc", "C:\\Users\\Anna\\Saves", "D:/Spiele/Mein Mod",
                "\\\\server\\freigabe\\anna", "~/mods/x", "/opt/kagayaki/mods",
                "/Users/anna/Library/Application Support/x", "file:///tmp/anna.png");
        ScreenManager manager = new ScreenManager();
        SaveLoadScreen screen = new SaveLoadScreen(session, manager);
        for (int i = 0; i < paths.size(); i++) {
            session.saveToSlot("slot_" + (i + 1), "Stand " + paths.get(i), 0, 0, null);
        }
        screen.setMode(SaveLoadScreen.Mode.SAVE);
        screen.getCustomNameInput().setText("Neu " + paths.get(0));
        manager.showScreen(screen);
        manager.update(FRAME, null);

        for (int page = 0; page < 2; page++) {
            screen.setPage(page);
            assertTrue(screen.getVisibleCards().get(0).getTitleLabel().getSourceText().contains(paths.get(page * 6)));
            session.getPreferencesState().setStreamerMode(true);
            manager.update(FRAME, null);
            for (SaveLoadScreen.SlotCardView card : screen.getVisibleCards()) {
                for (String text : List.of(card.getTitleLabel().getSourceText(),
                        card.getPreviewTextLabel().getSourceText())) {
                    assertFalse(text.matches("(?s).*(anna|Anna|/home|/opt|C:|D:|\\\\).*"), text);
                }
                if (card.isOccupied()) {
                    assertEquals("Stand " + StreamerPrivacyMaskMode.PATH, card.getTitleLabel().getSourceText());
                }
            }
            assertEquals("Neu " + StreamerPrivacyMaskMode.PATH, screen.getCustomNameInput().getText());
            session.getPreferencesState().setStreamerMode(false);
            screen.getCustomNameInput().setText("Neu " + paths.get(0));
            manager.update(FRAME, null);
        }
        assertEquals("Profil " + StreamerPrivacyMaskMode.USER, StreamerPrivacyMaskMode.mask("Profil " + user, user));
        assertEquals("Kapitel 1/2 und/oder später",
                StreamerPrivacyMaskMode.mask("Kapitel 1/2 und/oder später", user));
    }

    // ---------------------------------------------------------------- #1967

    @Test
    void hudAnchorsSurviveResolutionChangeAndReload() throws IOException {
        PreferencesState prefs = new PreferencesState();
        PlayerHudCustomizerScreen editor = new PlayerHudCustomizerScreen(prefs, 1920, 1080);
        MinimapWidget minimap = new MinimapWidget(64, 64);
        QuestTrackerHud quests = new QuestTrackerHud();
        CompassBarWidget compass = new CompassBarWidget();
        Hotbar hotbar = new Hotbar(new Rect2f(0, 0, 480, 24), () -> 1.0f, 1.0f);
        editor.register("minimap", minimap, 240, 240, new PlayerHudCustomizerScreen.Placement(0, 0, 1, true));
        editor.register("quests", quests, 360, 200, new PlayerHudCustomizerScreen.Placement(0, 0.5f, 1, true));
        editor.register("compass", compass, 480, 48, new PlayerHudCustomizerScreen.Placement(0.5f, 0, 1, true));
        editor.register("hotbar", hotbar, 480, 72, new PlayerHudCustomizerScreen.Placement(0.5f, 1, 1, true));
        ScreenManager manager = new ScreenManager();
        manager.showScreen(editor);
        manager.update(FRAME, null);

        // Ziehen aufs Raster, bis an den rechten unteren Rand; vergrößern; Kompass ausblenden.
        manager.dispatchMouseDown(10, 10, 0);
        manager.dispatchMouseMove(1910, 1075);
        manager.dispatchMouseUp(1910, 1075, 0);
        manager.dispatchKeyPressed(GLFW.GLFW_KEY_EQUAL, 0);
        manager.dispatchMouseDown(960, 10, 0);
        manager.dispatchMouseUp(960, 10, 0);
        manager.dispatchKeyPressed(GLFW.GLFW_KEY_H, 0);
        manager.dispatchMouseDown(10, 500, 0);
        manager.dispatchMouseMove(203, 500);
        manager.dispatchMouseUp(203, 500, 0);

        assertEquals(new PlayerHudCustomizerScreen.Placement(1, 1, 1.25f, true), editor.placement("minimap"));
        assertEquals(0, editor.boundsOf("quests", new Rect2f(0, 0, 1920, 1080)).x()
                % PlayerHudCustomizerScreen.GRID, 0.01f);
        assertFalse(editor.placement("compass").visible());

        prefs.save(tempDir);
        PreferencesState loaded = PreferencesState.load(tempDir);
        PlayerHudCustomizerScreen again = new PlayerHudCustomizerScreen(loaded, 1280, 720);
        again.register("minimap", new MinimapWidget(64, 64), 240, 240,
                new PlayerHudCustomizerScreen.Placement(0, 0, 1, true));
        assertEquals(editor.placement("minimap"), again.placement("minimap"));

        UiNode hud = editor.createHudLayer();
        for (float[] size : new float[][] {{1920, 1080}, {1280, 720}, {3440, 1440}, {1080, 1920}}) {
            hud.layout(new Rect2f(0, 0, size[0], size[1]));
            assertEquals(size[0], minimap.getBounds().right(), 0.01f);
            assertEquals(size[1], minimap.getBounds().bottom(), 0.01f);
            assertEquals(size[0] / 2, hotbar.getBounds().x() + hotbar.getBounds().width() / 2, 0.01f);
            assertEquals(size[1], hotbar.getBounds().bottom(), 0.01f);
            assertFalse(compass.isVisible());
        }
        assertEquals(1.25f * 240, minimap.getBounds().width(), 0.01f);
    }

    // ---------------------------------------------------------------- #1968

    @Test
    void dialFollowsTheClockFromDayToNightWithoutJumps() {
        WorldClock clock = new WorldClock(WorldClock.Config.standard(), 12 * 60);
        ChronoWeatherDialWidget dial = new ChronoWeatherDialWidget(clock, () -> WeatherPreset.RAIN);
        float last = dial.angle();
        float limit = ChronoWeatherDialWidget.MAX_DEGREES_PER_SECOND / 60 + 0.001f;
        for (int frame = 0; frame < 60 * 10 * 60; frame++) {
            clock.advanceReal(FRAME);
            dial.update(FRAME);
            assertTrue(Math.abs(CompassBarWidget.shortestDelta(last, dial.angle())) <= limit);
            assertEquals(dial.targetAngle(), dial.angle(), 0.001f, "im Gleichschritt mit der Uhr");
            last = dial.angle();
        }
        assertEquals(WorldClock.DayPart.NIGHT, clock.dayPart());
        assertTrue(dial.caption().startsWith("22:00 · Winter · RAIN"), dial.caption());

        clock.advanceHours(8);
        for (int frame = 0; frame < 120; frame++) {
            dial.update(FRAME);
            assertTrue(Math.abs(CompassBarWidget.shortestDelta(last, dial.angle())) <= limit, "Zeitsprung");
            last = dial.angle();
        }
        assertEquals(dial.targetAngle(), dial.angle(), 0.001f);
        clock.advanceHours(24 * 15);
        assertTrue(dial.moonPhase() > 0.45 && dial.moonPhase() < 0.6, "Vollmond: " + dial.moonPhase());
    }

    // ---------------------------------------------------------------- #1969

    @Test
    void keyPressSkipsTheRollStraightToTheDeterministicResult() {
        List<DiceRollCheckOverlay.Modifier> modifiers = List.of(new DiceRollCheckOverlay.Modifier("Geschick", 2),
                new DiceRollCheckOverlay.Modifier("Müde", -1));
        ScreenManager manager = new ScreenManager();
        DiceRollCheckOverlay watched = new DiceRollCheckOverlay(manager, 2, 20, modifiers, 18, 42L);
        for (int i = 0; i < 200; i++) {
            watched.update(FRAME);
        }
        DiceRollCheckOverlay skipped = new DiceRollCheckOverlay(manager, 2, 20, modifiers, 18, 42L);
        manager.showScreen(skipped);
        manager.update(FRAME, null);
        assertTrue(skipped.rolling());
        assertTrue(manager.dispatchKeyPressed(GLFW.GLFW_KEY_X, 0));
        assertFalse(skipped.rolling());
        assertArrayEquals(watched.faces(), skipped.faces());
        assertEquals(watched.shownFace(0), skipped.shownFace(0));
        assertEquals(skipped.faces()[1], skipped.shownFace(1));
        assertEquals(skipped.faces()[0] + skipped.faces()[1] + 1, skipped.total());
        assertEquals(skipped.total() >= 18, skipped.success());
        assertTrue(skipped.isVisible(), "der erste Druck schließt nicht");
        manager.dispatchKeyPressed(GLFW.GLFW_KEY_X, 0);
        manager.update(1.0, null);
        assertFalse(skipped.isVisible());
    }

    // ---------------------------------------------------------------- #1970

    @Test
    void plainTextModeUsesLanguageAndTextSizeOfTheSettings() throws IOException {
        Path dir = script(tempDir.resolve("letter"), "");
        try (EngineApplication running = game(dir)) {
            ScriptSession session = app.getApi().requireService(ScriptSession.class);
            FontManager fonts = app.getApi().requireService(FontManager.class);
            PreferencesState prefs = session.getPreferencesState();
            prefs.setLanguage("english");
            prefs.setUiTextScale(1.5f);
            PreferencesScreen settings = (PreferencesScreen) screens.getScreen(PreferencesScreen.SCREEN_NAME);
            settings.refreshFromPreferences();
            fonts.setGlobalTextScale(prefs.getUiTextScale());

            ReadableDocumentOverlay letter = new ReadableDocumentOverlay(screens, prefs);
            screens.registerScreen(letter);
            letter.open(Map.of("deutsch", "Liebe Lena", "english", "Dear Lena"), "");
            press(GLFW.GLFW_KEY_T);
            assertTrue(letter.plainText().isVisible());
            assertEquals("Dear Lena", letter.plainText().getSourceText());
            session.start("start");
            AdvDialogueScreen adv = (AdvDialogueScreen) screens.getScreen(AdvDialogueScreen.SCREEN_NAME);
            assertEquals(fonts.scaleFontSize(adv.getDialogueTextWidget().getFontSize()),
                    fonts.scaleFontSize(letter.plainText().getFontSize()), 0.001f);
            assertEquals(1.5f * ReadableDocumentOverlay.TEXT_SIZE,
                    fonts.scaleFontSize(letter.plainText().getFontSize()), 0.001f);

            letter.zoomBy(2.0f);
            letter.movePage(10, 20);
            assertEquals(2.0f, letter.zoom(), 0.001f);
        }
    }

    // ---------------------------------------------------------------- #1971

    @Test
    void everyToneSegmentIsReachableByNumberKeyAndStickAngle() {
        DialogueToneWheelWidget.Tone[] all = DialogueToneWheelWidget.Tone.values();
        List<DialogueToneWheelWidget.Tone> chosen = new ArrayList<>();
        for (int i = 0; i < all.length; i++) {
            for (int key : new int[] {GLFW.GLFW_KEY_1 + i, GLFW.GLFW_KEY_KP_1 + i}) {
                DialogueToneWheelWidget wheel = new DialogueToneWheelWidget(List.of(all), chosen::add);
                assertTrue(wheel.dispatchKeyPressed(key, 0));
                assertEquals(all[i], chosen.get(chosen.size() - 1));
                assertFalse(wheel.isOpen());
            }
        }
        DialogueToneWheelWidget wheel = new DialogueToneWheelWidget(List.of(all), chosen::add);
        // Von jedem Segment aus zu jedem: die Hysterese hält keines fest.
        for (int from = 0; from < all.length; from++) {
            for (int to = 0; to < all.length; to++) {
                for (int i : new int[] {from, to}) {
                    double angle = i * 2 * Math.PI / all.length;
                    wheel.applyStick((float) Math.sin(angle), (float) -Math.cos(angle));
                    assertEquals(all[i], wheel.highlighted());
                }
            }
        }
        wheel.confirm();
        assertEquals(all[all.length - 1], chosen.get(chosen.size() - 1));
        assertNull(wheel.highlighted());
    }

    // ---------------------------------------------------------------- #1972

    @Test
    void notesAndSketchTravelWithEachSaveSlot() throws IOException {
        Path dir = script(tempDir.resolve("journal"), "");
        try (EngineApplication running = game(dir)) {
            ScriptSession session = app.getApi().requireService(ScriptSession.class);
            screens.hideScreenImmediate(MainMenuScreen.SCREEN_NAME);
            session.start("start");
            frame();
            press(GLFW.GLFW_KEY_J);
            PlayerJournalScratchpad journal =
                    (PlayerJournalScratchpad) screens.getScreen(PlayerJournalScratchpad.SCREEN_NAME);
            assertTrue(journal.isVisible());
            for (char ch : "Code 4711".toCharArray()) {
                input().onChar(ch);
            }
            frame();
            assertEquals("Code 4711", journal.notes().getText(), "getippt");
            screens.dispatchMouseDown(1100, 200, 0);
            screens.dispatchMouseMove(1300, 400);
            screens.dispatchMouseUp(1300, 400, 0);
            session.saveToSlot("slot_1", "eins", 0, 0, null);
            var sketch = journal.strokes();
            assertEquals(2, sketch.get(0).size());

            journal.notes().setText("");
            for (char ch : "Keller".toCharArray()) {
                input().onChar(ch);
            }
            frame();
            session.saveToSlot("slot_2", "zwei", 0, 0, null);

            session.loadFromSlot("slot_1");
            frame();
            assertEquals("Code 4711", journal.notes().getText());
            assertEquals(sketch, journal.strokes());
            session.loadFromSlot("slot_2");
            frame();
            assertEquals("Keller", journal.notes().getText());

            press(GLFW.GLFW_KEY_ESCAPE);
            assertFalse(journal.isVisible());
            session.start("start");
            assertEquals("", session.getJournal(), "neues Spiel, leerer Block");
        }
    }

    // ---------------------------------------------------------------- #1974

    @Test
    void profileMovesAllSharedSettingsToAnotherGame() throws IOException {
        ScriptSession source = session("quelle");
        ScriptSession target = session("ziel");
        PreferencesState from = source.getPreferencesState();
        from.setUiTextScale(1.4f);
        from.setColorVision("deuteranopia");
        from.setReduceMotion(true);
        from.setTextSpeedCps(75);
        from.setUiRumble(false);
        from.setSwitchScanSeconds(1.5);
        from.setTextBackdropMode("DARK_STRIP");
        from.setHudLayout(Map.of("minimap", "1.0,0.0,1.5,true"));
        KeybindingRemapper keys = new KeybindingRemapper();
        keys.registerDefault("Advance", GLFW.GLFW_KEY_SPACE);
        keys.rebind("Advance", GLFW.GLFW_KEY_N);
        KeybindingRemapper otherKeys = new KeybindingRemapper();
        otherKeys.registerDefault("Advance", GLFW.GLFW_KEY_SPACE);
        target.getPreferencesState().setLanguage("english");

        String code = AccessibilityProfileShare.exportCode(from, keys.snapshotBindings());
        assertTrue(code.startsWith(AccessibilityProfileShare.PREFIX));
        for (String profile : List.of(code, AccessibilityProfileShare.exportJson(from, keys.snapshotBindings()))) {
            PreferencesState to = target.getPreferencesState();
            AccessibilityProfileShare.importProfile(profile, to, otherKeys.snapshotBindings(), otherKeys::bind);
            assertEquals(AccessibilityProfileShare.exportJson(from, keys.snapshotBindings()),
                    AccessibilityProfileShare.exportJson(to,
                    otherKeys.snapshotBindings()), "jedes Profilfeld übernommen");
            assertEquals("english", to.getLanguage(), "Spielsprache bleibt");
            assertEquals(GLFW.GLFW_KEY_N, otherKeys.getKeyCode("Advance").orElseThrow());
        }
        assertThrows(IllegalArgumentException.class, () -> AccessibilityProfileShare.importProfile("KGA1:%%",
                target.getPreferencesState(), otherKeys.snapshotBindings(), otherKeys::bind));
        AccessibilityProfileShare.importProfile("{\"preferences\":{\"uiTextScale\":-3,\"neu\":1}}",
                target.getPreferencesState(), null, null);
        assertEquals(1.0f, target.getPreferencesState().getUiTextScale(), 0.001f);
        assertTrue(target.getPreferencesState().isReduceMotion(), "fehlende Felder bleiben");
    }

    // ---------------------------------------------------------------- #1975

    @Test
    void disablingUiRumbleSuppressesEveryCall() throws IOException {
        Path dir = script(tempDir.resolve("rumble"), "");
        try (EngineApplication running = game(dir)) {
            PreferencesState prefs = app.getApi().requireService(ScriptSession.class).getPreferencesState();
            HapticUiBoundaryFeedback haptics = app.getApi().requireService(HapticUiBoundaryFeedback.class);
            List<RumbleEffect> sent = new ArrayList<>();
            haptics.setSink(sent::add);

            Slider slider = new Slider(0, 0, 10, v -> { });
            slider.setStep(1);
            slider.setPreferredSize(200, 40);
            TextButton locked = new TextButton("Gesperrt", () -> { });
            locked.setEnabled(false);
            Viewport list = new Viewport();
            VBox content = new VBox();
            content.setPreferredSize(200, 900);
            list.addChild(content);
            Fixed root = new Fixed();
            root.addChildAt(slider, 100, 100, 200, 40);
            root.addChildAt(locked, 100, 200, 200, 40);
            root.addChildAt(list, 100, 300, 200, 200);
            Screen screen = new Screen("grenzen", 450, true);
            screen.setRoot(root);
            screens.showScreen(screen);
            frame();

            Runnable touchEverything = () -> {
                slider.setValue(0);
                screens.requestFocus(slider);
                slider.setFocused(true);
                screens.dispatchKeyPressed(GLFW.GLFW_KEY_RIGHT, 0);
                screens.dispatchMouseDown(250, 120, 0);
                screens.dispatchMouseUp(250, 120, 0);
                screens.dispatchMouseDown(150, 220, 0);
                list.setScrollY(list.getMaxScrollY());
                screens.dispatchMouseScroll(150, 400, -1.0);
            };
            touchEverything.run();
            assertTrue(list.getMaxScrollY() > 0);
            assertEquals(4, sent.size(), "Raste per Taste, Raste per Klick, gesperrt, Listenende: " + sent);

            sent.clear();
            prefs.setUiRumble(false);
            touchEverything.run();
            haptics.detent();
            haptics.denied();
            haptics.scrollEnd();
            assertTrue(sent.isEmpty(), sent.toString());

            PreferencesScreen settings = (PreferencesScreen) screens.getScreen(PreferencesScreen.SCREEN_NAME);
            settings.refreshFromPreferences();
            assertTrue(find(settings.getRoot(), "UI Rumble"), "Schalter in den Einstellungen");
        }
    }

    private static boolean find(UiNode node, String label) {
        return node instanceof TextWidget text && label.equals(text.getSourceText())
                || node.getChildren().stream().anyMatch(child -> find(child, label));
    }
}
