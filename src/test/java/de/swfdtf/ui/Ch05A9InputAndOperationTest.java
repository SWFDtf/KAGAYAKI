package de.swfdtf.ui;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.core.InputManager;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.state.CodexGlossaryManager;
import de.swfdtf.state.UiViewStateSerializer;
import de.swfdtf.tools.ProjectTemplateGenerator;
import de.swfdtf.tools.StudioUiStylePanel;
import de.swfdtf.tools.StudioWindowController;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Kapitel 5, Teil A9: Eingabe und Bedienung. */
class Ch05A9InputAndOperationTest {

    @TempDir
    Path tempDir;

    @AfterEach
    void resetSkin() {
        WireframeAccessibilitySkin.setActive(false);
    }

    private ScriptSession session(String name) throws IOException {
        Path root = ProjectTemplateGenerator.generate(tempDir.resolve(name), "A9", "2D",
                ProjectTemplateGenerator.TemplateType.STARTER);
        return new ScriptSession(ProjectScanner.scan(root),
                new EngineAPI(EngineConfig.builder().projectDir(root).headless(true).build()));
    }

    // ---------------------------------------------------------------- #1921

    private static final class Pad {
        private final InputManager input = new InputManager();
        private final ScreenManager screens;
        private final boolean[] buttons = new boolean[InputManager.GAMEPAD_BUTTON_COUNT];
        private final float[] axes = new float[InputManager.GAMEPAD_AXIS_COUNT];
        private int presses;

        Pad(ScreenManager screens) {
            this.screens = screens;
            input.setVirtualGamepadSlot(0, true);
            frame();
        }

        void frame() {
            input.beginFrame();
            input.updateGamepadState(0, true, buttons, axes);
            screens.update(1.0 / 60, input);
            input.endFrame();
        }

        void press(int button) {
            presses++;
            buttons[button] = true;
            frame();
            buttons[button] = false;
            frame();
        }

        void flick(int petal) {
            presses++;
            double angle = petal * Math.PI / 4;
            axes[GLFW.GLFW_GAMEPAD_AXIS_RIGHT_X] = (float) Math.sin(angle);
            axes[GLFW.GLFW_GAMEPAD_AXIS_RIGHT_Y] = (float) -Math.cos(angle);
            frame();
            axes[GLFW.GLFW_GAMEPAD_AXIS_RIGHT_X] = 0;
            axes[GLFW.GLFW_GAMEPAD_AXIS_RIGHT_Y] = 0;
            frame();
        }

        void type(OnScreenVirtualKeyboard keys, char ch) {
            if (ch == ' ') {
                press(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_RIGHT);
                return;
            }
            if (Character.isUpperCase(ch)) {
                press(GLFW.GLFW_GAMEPAD_BUTTON_LEFT_BUMPER);
            }
            char base = Character.toLowerCase(ch);
            for (int i = 0; keys.wheelCharacters().indexOf(base) < 0; i++) {
                assertTrue(i < keys.pageCount(), "Zeichen fehlt: " + ch);
                press(GLFW.GLFW_GAMEPAD_BUTTON_RIGHT_BUMPER);
            }
            int at = keys.wheelCharacters().indexOf(base);
            flick(at / 4);
            press(at % 4);
        }
    }

    @Test
    void saveSlotIsNamedWithGamepadOnly() throws IOException {
        ScriptSession session = session("pad");
        session.start("start");
        ScreenManager screens = new ScreenManager();
        SaveLoadScreen screen = new SaveLoadScreen(session, screens);
        screen.setMode(SaveLoadScreen.Mode.SAVE);
        screens.showScreen(screen);
        screen.getCustomNameInput().setText("");
        Pad pad = new Pad(screens);
        screens.requestFocus(find(screen.getRoot(), "Tastatur"));
        pad.press(GLFW.GLFW_GAMEPAD_BUTTON_A);
        OnScreenVirtualKeyboard keys = screen.getVirtualKeyboard();
        assertEquals("", screen.getCustomNameInput().getText(), "das öffnende A tippt nichts");

        String name = "Über den Fluß 27";
        int worst = 0;
        for (char ch : name.toCharArray()) {
            pad.presses = 0;
            pad.type(keys, ch);
            worst = Math.max(worst, pad.presses);
        }
        assertEquals(name, screen.getCustomNameInput().getText());
        assertTrue(worst < 5, "Tastendrücke je Zeichen: " + worst);
        assertTrue(screens.getVisibleScreensSorted().contains(screen), "B schreibt, statt abzubrechen");

        pad.press(GLFW.GLFW_GAMEPAD_BUTTON_START);
        assertEquals(null, screen.getVirtualKeyboard());
        screen.handleSlotAction("slot_1");
        assertEquals(name, session.getSaveManager().readSlotMetadata("slot_1").orElseThrow().customName());
    }

    private static TextButton find(UiNode node, String text) {
        if (node instanceof TextButton b && b.getText().equals(text)) {
            return b;
        }
        for (UiNode child : node.getChildren()) {
            TextButton hit = find(child, text);
            if (hit != null) {
                return hit;
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- #1925

    private CodexScreen codex(Path saves, ScreenManager screens, ScriptSession session) {
        CodexGlossaryManager manager = new CodexGlossaryManager(session.getPersistentState());
        for (int i = 0; i < 60; i++) {
            String category = i % 3 == 0 ? "Orte" : "Personen";
            manager.register(new CodexGlossaryManager.CodexEntry("e" + i, "Eintrag " + i, category, "s", "t"));
            manager.unlock("e" + i);
        }
        CodexScreen codex = new CodexScreen(manager, screens);
        codex.bindViewState(new UiViewStateSerializer(saves, null));
        screens.showScreen(codex);
        return codex;
    }

    @Test
    void codexScrollAndFilterSurviveARestart() throws IOException {
        ScriptSession session = session("codex");
        Path saves = tempDir.resolve("profil");
        ScreenManager screens = new ScreenManager();
        CodexScreen first = codex(saves, screens, session);
        click(screens, find(first.getRoot(), "Personen"));
        screens.update(0.016, null);
        first.getListViewport().setScrollY(317.0f);
        screens.hideScreenImmediate(CodexScreen.SCREEN_NAME);
        assertTrue(Files.isRegularFile(saves.resolve("ui-viewstate.json")));

        ScreenManager restarted = new ScreenManager();
        CodexScreen second = codex(saves, restarted, session);
        restarted.update(0.016, null);
        assertEquals("Personen", second.getCategoryFilter());
        assertEquals(317.0f, second.getListViewport().getScrollY());
        assertEquals(40, rows(second));
        assertEquals("", new UiViewStateSerializer(saves, "zweites").get("codex.filter", ""));
    }

    private static int rows(CodexScreen codex) {
        return codex.getListViewport().getChildren().get(0).getChildren().size();
    }

    private static void click(ScreenManager screens, UiNode node) {
        Rect2f b = node.getBounds();
        screens.dispatchMouseDown(b.centerX(), b.centerY(), 0);
        screens.dispatchMouseUp(b.centerX(), b.centerY(), 0);
    }

    // ---------------------------------------------------------------- #1937

    @Test
    void studioSliderChangesRunningGameWithoutReload() throws Exception {
        Path root = tempDir.resolve("live");
        Files.createDirectories(root);
        Files.writeString(root.resolve("script.vjava"), """
                screen hud():
                    vbox:
                        id "box"
                        text "Punkte"

                label start:
                    show screen hud
                    "eins"
                """);
        EngineConfig config = EngineConfig.builder().engineMode(EngineMode.STUDIO_DUAL_WINDOW).projectDir(root)
                .headless(true).build();
        try (EngineApplication app = new EngineApplication(config, null, new GameRuntimeCoordinator(false))) {
            app.initialize();
            GameRuntimeCoordinator game = (GameRuntimeCoordinator) app.getGameHost();
            game.getSession().start("start");
            ScreenManager screens = game.getScreenManager();
            screens.showScreen("hud");
            game.update(1.0 / 60, app.getApi().getInput());
            UiNode box = byId(screens.getScreen("hud").getRoot(), "box");
            Screen hud = screens.getScreen("hud");

            StudioUiStylePanel panel = app.getApi().getService(StudioWindowController.class).uiStylePanel();
            panel.targetInput().setText("box");
            Slider slider = panel.slider();
            slider.layout(new Rect2f(0, 0, 400, 28));
            long worst = 0;
            for (int i = 1; i <= 30; i++) {
                float before = box.getPaddingLeft();
                long start = System.nanoTime();
                slider.dispatchMouseDown(i * 10.0f, 14, 0);
                slider.dispatchMouseUp(i * 10.0f, 14, 0);
                while (box.getPaddingLeft() == before && System.nanoTime() - start < 2_000_000_000L) {
                    game.update(0.0, app.getApi().getInput());
                    Thread.onSpinWait();
                }
                assertNotEquals(before, box.getPaddingLeft());
                if (i > 5) {
                    worst = Math.max(worst, System.nanoTime() - start);
                }
            }
            assertSame(hud, screens.getScreen("hud"));
            assertSame(box, byId(hud.getRoot(), "box"), "kein Neuaufbau der Szene");
            System.out.println("#1937 Regler bis Spielbaum, schlechteste Zeit: " + worst + " ns");
            if (Ch05A5Timing.enforce("#1937")) {
                assertTrue(worst < 16_000_000, "ns " + worst);
            }
        }
    }

    private static UiNode byId(UiNode node, String id) {
        if (id.equals(node.getId())) {
            return node;
        }
        for (UiNode child : node.getChildren()) {
            UiNode hit = byId(child, id);
            if (hit != null) {
                return hit;
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- #1954

    @Test
    void dwellClickTriggersSmallButtonDespiteJitter() {
        Random random = new Random(7);
        for (double dwell : new double[] {0.3, 0.8, 2.0}) {
            ScreenManager screens = new ScreenManager();
            AtomicInteger clicks = new AtomicInteger();
            TextButton button = new TextButton("x", clicks::incrementAndGet);
            Fixed root = new Fixed();
            root.addChildAt(button, 500, 400, 44, 44);
            Screen screen = new Screen("s");
            screen.setRoot(root);
            screens.showScreen(screen);
            GazeDwellInputAdapter gaze = new GazeDwellInputAdapter(screens, dwell);
            double first = -1;
            for (int frame = 0; frame < 600; frame++) {
                double angle = random.nextDouble() * 2 * Math.PI;
                double radius = random.nextDouble() * GazeDwellInputAdapter.JITTER_RADIUS;
                if (gaze.sample(522 + (float) (Math.cos(angle) * radius), 422 + (float) (Math.sin(angle) * radius),
                        1.0 / 60) && first < 0) {
                    first = (frame + 1) / 60.0;
                }
            }
            assertEquals(1, clicks.get(), "genau ein Klick, bis der Blick das Ziel verlässt");
            assertTrue(first >= dwell - 1e-6 && first <= dwell + 0.5, dwell + " s -> " + first);
            gaze.sample(100, 100, 0.5);
            for (int frame = 0; frame < 200; frame++) {
                gaze.sample(522, 422, 1.0 / 60);
            }
            assertEquals(2, clicks.get());
        }
    }

    @Test
    void gameDwellPreferenceClicksWithHeadMouse() throws Exception {
        Path root = ProjectTemplateGenerator.generate(tempDir.resolve("dwell"), "D", "2D",
                ProjectTemplateGenerator.TemplateType.STARTER);
        EngineConfig config = EngineConfig.builder().projectDir(root).headless(true).build();
        try (EngineApplication app = new EngineApplication(config, null, new GameRuntimeCoordinator(false))) {
            app.initialize();
            GameRuntimeCoordinator game = (GameRuntimeCoordinator) app.getGameHost();
            ScreenManager screens = game.getScreenManager();
            AtomicInteger clicks = new AtomicInteger();
            Screen probe = new Screen("probe", 900, true);
            Fixed fixed = new Fixed();
            fixed.addChildAt(new TextButton("Ziel", clicks::incrementAndGet), 500, 400, 44, 44);
            probe.setRoot(fixed);
            screens.showScreen(probe);
            game.getSession().getPreferencesState().setDwellClickSeconds(0.6);
            InputManager input = new InputManager();
            input.onCursorPos(522, 422);
            for (int frame = 0; frame < 90; frame++) {
                game.update(1.0 / 60, input);
            }
            assertEquals(1, clicks.get());
        }
    }

    // ---------------------------------------------------------------- #1955

    @Test
    void spotlightFollowsTargetInTheSameFrameAndPassesClicksOnlyIntoIt() {
        ScreenManager screens = new ScreenManager();
        AtomicInteger target = new AtomicInteger();
        AtomicInteger other = new AtomicInteger();
        TextButton goal = new TextButton("Ziel", target::incrementAndGet);
        Fixed root = new Fixed();
        root.addChildAt(goal, 200, 200, 120, 44);
        root.addChildAt(new TextButton("Anderes", other::incrementAndGet), 800, 600, 120, 44);
        Screen screen = new Screen("menu");
        screen.setRoot(root);
        screens.showScreen(screen);
        TutorialSpotlightOverlay overlay = new TutorialSpotlightOverlay(goal, "Hier klicken");
        screens.showScreen(overlay.asScreen());
        screens.update(0.016, null);
        assertEquals(new Rect2f(192, 192, 136, 60), overlay.cutout());

        screens.dispatchMouseDown(860, 622, 0);
        screens.dispatchMouseUp(860, 622, 0);
        assertEquals(0, other.get());
        click(screens, goal);
        assertEquals(1, target.get());

        root.addChildAt(goal, 1700, 1000, 120, 44);
        screen.layout(1920, 1080);
        assertEquals(new Rect2f(1692, 992, 136, 60), overlay.cutout(), "ohne weiteres Update");
        assertTrue(overlay.callout().bottom() < overlay.cutout().y(), "Erklärung weicht nach oben aus");
        assertTrue(overlay.callout().right() <= 1920);
        click(screens, goal);
        assertEquals(2, target.get());
    }

    // ---------------------------------------------------------------- #1957

    private UiEventReplayHarness harness(ScriptSession session, ScreenManager screens) {
        MainMenuScreen menu = new MainMenuScreen(session, screens);
        screens.registerScreen(menu);
        PreferencesScreen preferences = new PreferencesScreen(session, screens);
        preferences.setVisible(false);
        screens.registerScreen(preferences);
        screens.showScreen(menu);
        screens.showScreen(preferences);
        screens.update(0.0, null);
        return new UiEventReplayHarness(screens);
    }

    @Test
    void replayOfFiveHundredMenuStepsGivesTheSameState() throws IOException {
        ScreenManager screens = new ScreenManager();
        UiEventReplayHarness recorder = harness(session("rec"), screens);
        Random random = new Random(1957);
        UiEventReplayHarness.Type[] types = UiEventReplayHarness.Type.values();
        int[] keys = {GLFW.GLFW_KEY_TAB, GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_LEFT,
            GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_ENTER};
        float x = 0;
        float y = 0;
        for (int step = 0; step < 500; step++) {
            UiEventReplayHarness.Type type = types[random.nextInt(types.length)];
            long time = step * 16L;
            switch (type) {
                case MOVE -> {
                    x = random.nextInt(1280);
                    y = random.nextInt(720);
                    recorder.record(time, type, x, y, 0, 0);
                }
                case DOWN, UP -> recorder.record(time, type, x, y, 0, 0);
                case SCROLL -> recorder.record(time, type, x, y, random.nextBoolean() ? 1 : -1, 0);
                case KEY -> recorder.record(time, type, 0, 0, keys[random.nextInt(keys.length)], 0);
                case CHAR -> recorder.record(time, type, 0, 0, 'a' + random.nextInt(26), 0);
                case FOCUS -> recorder.record(time, type, 0, 0, random.nextInt(2), 0);
                case RESIZE -> recorder.record(time, type, random.nextBoolean() ? 1920 : 1600,
                        random.nextBoolean() ? 1080 : 900, 0, 0);
                default -> throw new IllegalStateException();
            }
        }
        String end = recorder.stateHash();
        String log = recorder.toJson();

        UiEventReplayHarness player = harness(session("play"), new ScreenManager());
        String start = player.stateHash();
        assertEquals(500, player.replay(log));
        assertEquals(end, player.stateHash());
        assertNotEquals(start, end, "die Sequenz ändert den Zustand");
    }

    // ---------------------------------------------------------------- #1958 / #1960

    private static List<Screen> builtIns(ScriptSession session, ScreenManager sm) {
        CodexGlossaryManager codex = new CodexGlossaryManager(session.getPersistentState());
        de.swfdtf.state.ChapterRegistry chapters = new de.swfdtf.state.ChapterRegistry(session.getPersistentState());
        List<Screen> screens = List.of(new MainMenuScreen(session, sm), new PreferencesScreen(session, sm),
                new ControlsScreen(sm), new AboutScreen(session, sm), new HistoryLogScreen(session, sm),
                new GalleryScreen(session, sm), new MusicRoomScreen(session, sm), new EndingsTreeScreen(session, sm),
                new AchievementsScreen(session, sm), new ChoiceMenuScreen(session), new SaveLoadScreen(session, sm),
                new QuickMenuScreen(session, sm), new ConfirmationDialogScreen(sm), new AdvDialogueScreen(session, sm),
                new NvlDialogueScreen(session), new InputOverlayScreen(session), new CodexScreen(codex, sm),
                new ChapterSelectScreen(chapters, session, sm),
                new RelationshipOverviewScreen(new de.swfdtf.state.RelationshipAffinityTracker(
                        session.getStateStore()), sm),
                new QuoteBookScreen(new de.swfdtf.state.QuoteBook(session.getPersistentState()), sm),
                new NotificationToastOverlay(session, sm), new GamepadHintScreen(), new CreditsScreen(),
                new ClosedCaptionOverlayScreen(new de.swfdtf.audio.ClosedCaptionQueue()), new SplashScreen(),
                new ChapterBannerOverlay(), new ProgressSpinnerModal(), new ActionableSnackbarQueue(),
                new AccessibilityInspectorScreen(sm), new SafeAreaMaskScreen(),
                new MiniInspectorScreen(() -> false, paused -> { }, java.util.Map::of, () -> { }));
        screens.forEach(sm::registerScreen);
        return screens;
    }

    // Geschwister, die etwas anzeigen oder bedienen; reine Behälter und Ebenen dürfen übereinander liegen.
    private static boolean content(UiNode node) {
        return node.isFocusable() || node instanceof TextButton || node instanceof Slider
                || node instanceof TextWidget text && !text.getText().isBlank();
    }

    private static void overlaps(String screen, UiNode parent, List<String> out) {
        List<UiNode> children = parent.getChildren();
        for (int i = 0; i < children.size(); i++) {
            UiNode a = children.get(i);
            if (!a.isVisible()) {
                continue;
            }
            for (int j = i + 1; j < children.size(); j++) {
                UiNode b = children.get(j);
                if (b.isVisible() && content(a) && content(b)
                        && Math.min(a.getBounds().right(), b.getBounds().right())
                        - Math.max(a.getBounds().x(), b.getBounds().x()) > 1
                        && Math.min(a.getBounds().bottom(), b.getBounds().bottom())
                        - Math.max(a.getBounds().y(), b.getBounds().y()) > 1) {
                    out.add(screen + ": " + a.getClass().getSimpleName() + a.getBounds() + " / "
                            + b.getClass().getSimpleName() + b.getBounds());
                }
            }
            overlaps(screen, a, out);
        }
    }

    private static void focusables(UiNode node, List<UiNode> out) {
        if (!node.isVisible()) {
            return;
        }
        if (node.isFocusable()) {
            out.add(node);
        }
        if (!(node instanceof Viewport)) {
            node.getChildren().forEach(child -> focusables(child, out));
        }
    }

    @Test
    void builtInScreensHaveNoSiblingOverlapAt150PercentAndStayReachable() throws IOException {
        ScreenManager sm = new ScreenManager();
        List<Screen> screens = builtIns(session("scale"), sm);
        for (float scale : new float[] {0.75f, 1.5f, 1.75f}) {
            sm.setUiScale(scale);
            List<String> found = new ArrayList<>();
            for (Screen screen : screens) {
                screen.layout(1920, 1080);
                overlaps(screen.getName(), screen.getRoot(), found);
            }
            assertEquals(List.of(), found, "Skalierung " + scale);
        }
        sm.setUiScale(1.5f);
        for (Screen screen : screens) {
            screen.setVisible(true);
            screen.layout(1920, 1080);
            List<UiNode> nodes = new ArrayList<>();
            focusables(screen.getRoot(), nodes);
            for (UiNode node : nodes) {
                nodes.forEach(n -> n.setFocused(false));
                node.setFocused(true);
                screen.layout(1920, 1080);
                Rect2f b = node.getBounds();
                assertTrue(b.x() >= -1 && b.y() >= -1 && b.right() <= 1281 && b.bottom() <= 721,
                        screen.getName() + " nicht erreichbar: " + node.getClass().getSimpleName() + b);
            }
        }
    }

    @Test
    void uiScaleMapsPointerAndAppliesFromPreferences() throws IOException {
        ScreenManager screens = new ScreenManager();
        AtomicInteger clicks = new AtomicInteger();
        Fixed root = new Fixed();
        TextButton button = new TextButton("x", clicks::incrementAndGet);
        root.addChildAt(button, 100, 100, 100, 40);
        Screen screen = new Screen("s");
        screen.setRoot(root);
        screens.setUiScale(1.5f);
        screens.showScreen(screen);
        screens.dispatchMouseDown(290, 200, 0);
        screens.dispatchMouseUp(290, 200, 0);
        assertEquals(1, clicks.get(), "Canvas 150..300 x 150..210");
        screens.setUiScale(9.0f);
        assertEquals(1.75f, screens.getUiScale());
    }

    @Test
    void steamDeckKeepsEveryFontAtLeastEighteenPixels() throws IOException {
        ScreenManager sm = new ScreenManager();
        List<Screen> screens = builtIns(session("deck"), sm);
        FontManager fonts = new FontManager();
        DeviceSafeAreaProfiles.Profile profile = DeviceSafeAreaProfiles.resolve("auto", 1280, 800);
        assertEquals(DeviceSafeAreaProfiles.STEAM_DECK, profile);
        DeviceSafeAreaProfiles.apply(profile, 1.0f, sm, fonts, 1920, 1080, 1280, 800);
        float pixelsPerUnit = 1280f / 1920f * sm.getUiScale();
        List<Float> sizes = new ArrayList<>();
        for (Screen screen : screens) {
            screen.layout(1920, 1080);
            fontSizes(screen.getRoot(), sizes);
        }
        assertTrue(sizes.stream().anyMatch(s -> s < 18), "es gibt kleine Schriften zu heben: " + sizes.size());
        for (float size : sizes) {
            assertTrue(fonts.scaleFontSize(size) * pixelsPerUnit >= 18.0f, "Schrift " + size);
        }
        assertEquals(DeviceSafeAreaProfiles.ULTRAWIDE, DeviceSafeAreaProfiles.resolve("auto", 5120, 1440));
        assertEquals(DeviceSafeAreaProfiles.DESKTOP, DeviceSafeAreaProfiles.resolve("auto", 1920, 1080));
        DeviceSafeAreaProfiles.apply(DeviceSafeAreaProfiles.TV, 1.0f, sm, fonts, 1920, 1080, 1920, 1080);
        Screen menu = screens.get(2);
        menu.layout(1920, 1080);
        assertEquals(96.0f / 1.25f, menu.localX(96.0f * 2), 0.01f);
    }

    private static void fontSizes(UiNode node, List<Float> out) {
        if (node instanceof TextWidget text) {
            out.add(text.getFontSize());
        }
        if (node instanceof TextButton button) {
            out.add(button.getFontSize());
        }
        node.getChildren().forEach(child -> fontSizes(child, out));
    }

    // ---------------------------------------------------------------- #1959

    @Test
    void spinBoxEvaluatesExpressionOnConfirm() {
        float[] bound = {0};
        MathExpressionSpinBox box = new MathExpressionSpinBox(10, -1000, 5000, v -> bound[0] = v);
        box.setFocused(true);
        String[] in = {"(100+50)/2", "1920/2", "64*3+12", "10-30"};
        float[] out = {75.0f, 960.0f, 204.0f, -20.0f};
        for (int i = 0; i < in.length; i++) {
            box.setText(in[i]);
            box.dispatchKeyPressed(GLFW.GLFW_KEY_ENTER, 0);
            assertEquals(out[i], bound[0]);
            assertEquals(out[i], box.getValue());
        }
        for (String bad : new String[] {"1/0", "abc", "", "(2"}) {
            box.setText(bad);
            assertFalse(box.commit(), bad);
            assertEquals("-20", box.getText());
        }
    }

    // ---------------------------------------------------------------- #1961

    @Test
    void neighbourTooltipOpensWithoutWaitingAgain() {
        ScreenManager screens = new ScreenManager();
        HBox bar = new HBox();
        bar.setSpacing(12);
        TextButton save = new TextButton("S", () -> { });
        TextButton load = new TextButton("L", () -> { });
        for (TextButton b : List.of(save, load)) {
            b.setPreferredSize(40, 40);
            b.setTooltipText("Tipp " + b.getText());
            bar.addChild(b);
        }
        Screen screen = new Screen("tools");
        screen.setRoot(bar);
        screens.showScreen(screen);
        InputManager input = new InputManager();
        Screen tooltip = screens.getScreen(ScreenManager.TOOLTIP_OVERLAY_NAME);

        hover(screens, input, save, 0.016);
        hover(screens, input, save, 0.2);
        assertFalse(tooltip.isVisible(), "erste Verzögerung gilt");
        hover(screens, input, save, 0.25);
        assertTrue(tooltip.isVisible());
        input.onCursorPos(save.getBounds().right() + 6, 20);
        screens.update(0.016, input);
        assertFalse(tooltip.isVisible());
        hover(screens, input, load, 0.016);
        assertTrue(tooltip.isVisible(), "Nachbar öffnet im nächsten Frame (16 ms)");

        input.onCursorPos(900, 900);
        screens.update(0.5, input);
        screens.update(0.5, input);
        hover(screens, input, save, 0.016);
        assertFalse(tooltip.isVisible(), "nach der Schonfrist wieder mit Verzögerung");

        screens.tooltips().setDelaySeconds(9);
        assertEquals(1.5, screens.tooltips().getDelaySeconds());
        screens.tooltips().setDelaySeconds(0);
        input.onCursorPos(900, 900);
        screens.update(1.0, input);
        screens.dispatchKeyPressed(GLFW.GLFW_KEY_TAB, 0);
        screens.update(0.016, input);
        assertTrue(tooltip.isVisible(), "Tastaturfokus zeigt den Tooltip");
    }

    private static void hover(ScreenManager screens, InputManager input, UiNode node, double dt) {
        input.onCursorPos(node.getBounds().centerX(), node.getBounds().centerY());
        screens.update(dt, input);
    }

    // ---------------------------------------------------------------- #1920 (Studio, simuliertes Backend)

    @Test
    void studioInspectorLeavesAndReturnsToItsExactPlace() throws Exception {
        Path root = ProjectTemplateGenerator.generate(tempDir.resolve("studio"), "S", "2D",
                ProjectTemplateGenerator.TemplateType.STARTER);
        StudioWindowController studio = new StudioWindowController();
        studio.init(new EngineAPI(EngineConfig.builder().projectDir(root).headless(true).build()), 0L, 0L);
        try {
            SimulatedGlWindowBackend backend = new SimulatedGlWindowBackend(List.of(
                    new NativeWindowBackend.MonitorDescriptor(0, "a", 0, 0, 1920, 1080, 1, 1),
                    new NativeWindowBackend.MonitorDescriptor(1, "b", 1920, 0, 1920, 1080, 1, 1)));
            long studioWindow = backend.createWindow("Studio", 0, 0, 1280, 720, 0L);
            studio.setWindowBackend(backend, studioWindow);
            studio.showWorkspace();
            studio.update(0.016);
            ScreenManager screens = studio.getStudioScreenManager();
            UiNode tree = screens.getScreen(StudioWindowController.WORKSPACE_SCREEN_NAME).getRoot();
            WindowBox box = window(tree, "Live State Variables & Debugger");
            UiNode home = box.getParent();
            int index = home.getChildren().indexOf(box);
            List<UiNode> before = List.copyOf(home.getChildren());
            int[] main = {0, 0, 1280, 720};
            DetachedWindowManager detached = studio.detachedPanels();
            Rect2f b = box.getBounds();
            assertEquals(null, detached.trackDrag(b.x() + 10, b.y() + 5, true, 900, 100, main));
            assertEquals("inspector", detached.trackDrag(2500, 300, false, 2500, 300, main));
            assertEquals(null, box.getParent());
            assertEquals(2, backend.openWindows().size());

            studio.update(0.016);
            assertEquals(2, backend.openWindows().size());
            long panelWindow = backend.openWindows().stream().filter(w -> w != studioWindow).findFirst().orElseThrow();
            backend.requestClose(panelWindow);
            studio.update(0.016);
            assertEquals(1, backend.openWindows().size());
            assertSame(home, box.getParent());
            assertEquals(index, home.getChildren().indexOf(box));
            assertEquals(before, home.getChildren(), "rückstandsfrei");
        } finally {
            studio.dispose();
        }
    }

    private static WindowBox window(UiNode node, String title) {
        if (node instanceof WindowBox box && title.equals(box.getTitle())) {
            return box;
        }
        for (UiNode child : node.getChildren()) {
            WindowBox hit = window(child, title);
            if (hit != null) {
                return hit;
            }
        }
        return null;
    }
}
