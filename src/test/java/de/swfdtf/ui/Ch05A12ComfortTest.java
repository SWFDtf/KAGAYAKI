package de.swfdtf.ui;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.core.InputManager;
import de.swfdtf.core.InputTiming;
import de.swfdtf.core.TouchGestureRecognizer;
import de.swfdtf.graphics.DynamicTextureAtlas;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.state.CodexGlossaryManager;
import de.swfdtf.state.PreferencesState;
import de.swfdtf.state.QuestEventBus;
import de.swfdtf.state.QuestJournal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Kapitel 5, Teil A12: restliche P4-Ziele ({@code #1989}–{@code #2001}). */
class Ch05A12ComfortTest {

    private static final double FRAME = 1.0 / 60;
    private static final String STORY = """

            define l = Character("Lena")
            default nachricht = ""

            screen chat():
                vbox:
                    textbutton "Sticker":
                        action StickerPicker("nachricht")

            label start:
                menu:
                    "Links":
                        jump links
                    "Rechts":
                        jump rechts

            label links:
                l "Eins."
                l "Zwei."
                return

            label rechts:
                l "Drei."
                return
            """;

    @TempDir
    Path tempDir;

    private EngineApplication app;
    private ScreenManager screens;

    @AfterEach
    void close() {
        InputTiming.apply(0, 0, 0, 0);
        if (app != null) {
            app.close();
        }
    }

    private void game(String config, EngineMode mode) throws IOException {
        Path dir = Files.createDirectories(tempDir.resolve("game"));
        Files.writeString(dir.resolve("main.vjava"), config + STORY);
        app = new EngineApplication(EngineConfig.builder().projectDir(dir).engineMode(mode).headless(true).build(),
                null, new GameRuntimeCoordinator(true));
        app.initialize();
        screens = app.getApi().requireService(ScreenManager.class);
        frames(2);
    }

    private void game() throws IOException {
        game("", EngineMode.STANDALONE_GAME);
    }

    private void play() {
        screens.hideScreenImmediate(MainMenuScreen.SCREEN_NAME);
        session().start("start");
        frames(10);
    }

    private ScriptSession session() {
        return app.getApi().requireService(ScriptSession.class);
    }

    private PreferencesState prefs() {
        return session().getPreferencesState();
    }

    private InputManager input() {
        return app.getApi().getInput();
    }

    private void frames(int count) {
        for (int i = 0; i < count; i++) {
            app.stepOnce(FRAME);
        }
    }

    private void press(int key) {
        input().onKey(key, 0, GLFW.GLFW_PRESS, 0);
        frames(1);
        input().onKey(key, 0, GLFW.GLFW_RELEASE, 0);
        frames(1);
    }

    private boolean visible(String screen) {
        Screen found = screens.getScreen(screen);
        return found != null && found.isVisible();
    }

    private void click(UiNode target) {
        float x = target.getBounds().x() + target.getBounds().width() / 2;
        float y = target.getBounds().y() + target.getBounds().height() / 2;
        screens.dispatchMouseDown(x, y, 0);
        screens.dispatchMouseUp(x, y, 0);
    }

    private static <T> List<T> all(UiNode node, Class<T> type) {
        List<T> found = new ArrayList<>();
        if (type.isInstance(node)) {
            found.add(type.cast(node));
        }
        node.getChildren().forEach(c -> found.addAll(all(c, type)));
        return found;
    }

    private static TextButton button(Screen screen, String text) {
        return all(screen.getRoot(), TextButton.class).stream().filter(b -> b.getText().equals(text))
                .findFirst().orElseThrow();
    }

    private static String spoken(ScreenManager stack) {
        PlatformAccessibilityBridge bridge = new PlatformAccessibilityBridge(stack,
                new NativeAccessibilityBackends.LinuxAtSpiBackend(new NativeAccessibilityBackends.RecordingSink()));
        bridge.sync();
        StringBuilder out = new StringBuilder();
        bridge.tree().values().forEach(n -> out.append(n.name()).append(' ').append(n.value()).append('\n'));
        return out.toString();
    }

    // ---------------------------------------------------------------- #1989

    @Test
    void screenReaderGetsHiddenPassagesOnlyAfterTheConfirmedReveal() throws IOException {
        game();
        play();
        CodexGlossaryManager codex = app.getApi().requireService(CodexGlossaryManager.class);
        codex.register(new CodexGlossaryManager.CodexEntry("a", "Der König", "Figuren", "Kurz",
                "Er regiert. {spoiler}Er ist der Mörder.{/spoiler} Ende. {spoiler_image=assets/grab.png}"));
        codex.unlock("a");
        session().getAchievementManager().register(new de.swfdtf.state.AchievementManager.AchievementDef(
                "x", "Finale", "Du hast {spoiler}Mira gerettet{/spoiler}.", null, false));
        session().getAchievementManager().unlock("x");
        CodexScreen screen = (CodexScreen) screens.getScreen(CodexScreen.SCREEN_NAME);
        screens.showScreen(screen);
        screen.openEntry("a");
        frames(2);

        assertTrue(spoken(screens).contains("Er regiert."));
        assertFalse(spoken(screens).contains("Mörder"), spoken(screens));
        List<SpoilerMaskSpanNode> masks = all(screen.getRoot(), SpoilerMaskSpanNode.class);
        assertEquals(2, masks.size(), "Text und Bild");
        assertFalse(masks.get(0).getChildren().isEmpty());
        screens.requestFocus(masks.get(0));
        assertFalse(FocusSpeechNarrator.describe(masks.get(0)).contains("Mörder"));
        click(masks.get(0));
        frames(1);
        assertFalse(masks.get(0).isRevealed(), "erst bestätigen");
        assertFalse(spoken(screens).contains("Mörder"));
        press(GLFW.GLFW_KEY_ENTER);
        assertTrue(masks.get(0).isRevealed());
        assertTrue(spoken(screens).contains("Er ist der Mörder."));
        assertFalse(masks.get(1).isRevealed(), "jede Passage einzeln");
        screen.openEntry("a");
        assertTrue(all(screen.getRoot(), SpoilerMaskSpanNode.class).get(0).isRevealed(), "bleibt offen");

        screens.hideScreenImmediate(CodexScreen.SCREEN_NAME);
        screens.showScreen(AchievementsScreen.SCREEN_NAME);
        frames(2);
        assertFalse(spoken(screens).contains("Mira"), spoken(screens));
        SpoilerMaskSpanNode achievement = all(screens.getScreen(AchievementsScreen.SCREEN_NAME).getRoot(),
                SpoilerMaskSpanNode.class).get(0);
        achievement.activate();
        achievement.activate();
        assertTrue(spoken(screens).contains("Mira gerettet"));
        assertEquals("Du hast [Spoiler].", SpoilerMaskSpanNode.masked("Du hast {spoiler}Mira gerettet{/spoiler}."));
    }

    // ---------------------------------------------------------------- #1990

    private void pad(float trigger, int... down) {
        boolean[] buttons = new boolean[InputManager.GAMEPAD_BUTTON_COUNT];
        for (int b : down) {
            buttons[b] = true;
        }
        float[] axes = new float[InputManager.GAMEPAD_AXIS_COUNT];
        axes[GLFW.GLFW_GAMEPAD_AXIS_LEFT_TRIGGER] = trigger;
        axes[GLFW.GLFW_GAMEPAD_AXIS_RIGHT_TRIGGER] = -1.0f;
        input().setVirtualGamepadSlot(0, true);
        input().updateGamepadState(0, true, buttons, axes);
        frames(1);
    }

    @Test
    void chordBarShowsWhileTheModifierIsHeldAndVanishesOnRelease() throws IOException {
        game();
        play();
        session().choose(0);
        frames(10);
        GamepadChordHintBar bar = (GamepadChordHintBar) screens.getScreen(GamepadChordHintBar.SCREEN_NAME);
        pad(-1.0f);
        assertFalse(bar.isVisible());
        pad(-1.0f, GLFW.GLFW_GAMEPAD_BUTTON_LEFT_BUMPER);
        assertTrue(bar.isVisible());
        assertEquals(3, bar.shownLabels().size());
        assertTrue(bar.shownLabels().get(0).startsWith("LB+A"), bar.shownLabels().toString());
        pad(-1.0f);
        assertFalse(bar.isVisible(), "im selben Frame, also weit unter 0,1 s");

        pad(1.0f);
        assertTrue(bar.isVisible());
        assertTrue(bar.shownLabels().get(0).startsWith("LT+A"));
        pad(1.0f, GLFW.GLFW_GAMEPAD_BUTTON_A);
        assertTrue(session().getSaveManager().slotExists("quick"), "Chord speichert");
        assertEquals("Eins.", session().getRuntime().getActiveDialogue().interpolatedText(), "A blättert nicht");
        pad(-1.0f);
        assertFalse(bar.isVisible());

        // Über einem per Chord geöffneten Modal verschwindet sie beim Loslassen ebenfalls.
        pad(-1.0f, GLFW.GLFW_GAMEPAD_BUTTON_LEFT_BUMPER);
        pad(-1.0f, GLFW.GLFW_GAMEPAD_BUTTON_LEFT_BUMPER, GLFW.GLFW_GAMEPAD_BUTTON_X);
        assertTrue(visible(AudioBusQuickMixerHud.SCREEN_NAME));
        pad(-1.0f);
        assertFalse(bar.isVisible());
    }

    // ---------------------------------------------------------------- #1991

    @Test
    void roundedPercentagesAndSegmentsAlwaysAddUpToHundred() {
        Random random = new Random(1991);
        for (int run = 0; run < 2000; run++) {
            List<Integer> counts = new ArrayList<>();
            for (int i = 2 + random.nextInt(8); i > 0; i--) {
                counts.add(random.nextInt(run % 2 == 0 ? 4 : 1000));
            }
            counts.set(0, counts.get(0) + 1);
            ChoiceStatsDonutWidget donut = new ChoiceStatsDonutWidget("m",
                    counts.stream().map(String::valueOf).toList(), counts, 0);
            assertEquals(100, donut.segments().stream().mapToInt(ChoiceStatsDonutWidget.Segment::percent).sum());
            assertEquals(360.0, donut.segments().stream().mapToDouble(s -> s.sweepDegrees()).sum(), 0.01);
            int legend = 0;
            for (String line : donut.legend()) {
                legend += Integer.parseInt(line.substring(0, line.indexOf(' ')));
            }
            assertEquals(100, legend);
        }
        assertArrayEquals(new int[]{34, 33, 33}, ChoiceStatsDonutWidget.percentages(List.of(1, 1, 1)));
    }

    @Test
    void choicesMadeInTheMenuAreShownAtTheEndAgainstTheProfile() throws IOException {
        game();
        for (int run = 0; run < 3; run++) {
            screens.hideScreenImmediate(ChoiceStatsScreen.SCREEN_NAME);
            session().getStateStore().set("__nothing", 0);
            play();
            click(button(screens.getScreen(ChoiceMenuScreen.SCREEN_NAME), run == 0 ? "Links" : "Rechts"));
            frames(3);
            for (int i = 0; i < 6 && session().getRuntime().getStatus() != ScriptRuntime.Status.ENDED; i++) {
                ((AdvDialogueScreen) screens.getScreen(AdvDialogueScreen.SCREEN_NAME)).handlePrimaryAdvance();
                ((AdvDialogueScreen) screens.getScreen(AdvDialogueScreen.SCREEN_NAME)).handlePrimaryAdvance();
                frames(3);
            }
            frames(3);
        }
        ChoiceStatsScreen stats = (ChoiceStatsScreen) screens.getScreen(ChoiceStatsScreen.SCREEN_NAME);
        assertTrue(stats.isVisible(), "am Ende von selbst");
        ChoiceStatsDonutWidget donut = stats.donuts().get(0);
        assertEquals(100, donut.segments().stream().mapToInt(ChoiceStatsDonutWidget.Segment::percent).sum());
        assertEquals(33, donut.segments().get(0).percent());
        assertEquals(67, donut.segments().get(1).percent());
        assertTrue(donut.segments().get(1).own());
    }

    // ---------------------------------------------------------------- #1992

    @Test
    void progressAndPagingStayLiveWhileAnotherThreadLoads() throws Exception {
        ScreenManager stack = new ScreenManager();
        LoadingLoreScreen screen = new LoadingLoreScreen(List.of(new LoadingLoreCarouselWidget.Tip("", "eins"),
                new LoadingLoreCarouselWidget.Tip("", "zwei"), new LoadingLoreCarouselWidget.Tip("", "drei")),
                stack);
        stack.registerScreen(screen);
        CountDownLatch first = new CountDownLatch(1);
        CountDownLatch second = new CountDownLatch(1);
        CountDownLatch blocked = new CountDownLatch(1);
        Thread[] worker = new Thread[1];
        boolean[] done = {false};
        screen.load(List.of(() -> {
            worker[0] = Thread.currentThread();
            await(first);
        }, () -> {
            blocked.countDown();
            await(second);
        }), () -> done[0] = true);
        LoadingLoreCarouselWidget carousel = screen.carousel();
        for (int i = 0; i < 600; i++) {
            stack.update(FRAME, null);
        }
        assertEquals(0, carousel.currentPage(), "kein automatischer Wechsel");
        assertEquals(0.0f, carousel.progress());
        stack.dispatchKeyPressed(GLFW.GLFW_KEY_RIGHT, 0);
        stack.update(FRAME, null);
        assertEquals(1, carousel.currentPage(), "blättern, während der Lade-Thread hängt");
        first.countDown();
        assertTrue(blocked.await(5, TimeUnit.SECONDS));
        stack.update(FRAME, null);
        assertEquals(0.5f, carousel.progress(), 1.0e-6f);
        assertFalse(worker[0] == Thread.currentThread());
        stack.dispatchKeyPressed(GLFW.GLFW_KEY_RIGHT, 0);
        assertEquals(2, carousel.currentPage());
        second.countDown();
        carousel.loader().join(5000);
        stack.update(FRAME, null);
        assertEquals(1.0f, carousel.progress());
        assertFalse(done[0], "wer blättert, bestätigt");
        screen.proceedButton().click();
        assertTrue(done[0]);
    }

    private static void await(CountDownLatch latch) {
        try {
            latch.await(10, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            throw new IllegalStateException(ex);
        }
    }

    @Test
    void newGameWithLoadingTipsLoadsFirstAndThenStarts() throws Exception {
        Path assets = Files.createDirectories(tempDir.resolve("game/assets"));
        TextureManager.writePng(assets.resolve("karte.png"), 4, 4, new byte[64]);
        game("config:\n    loading_tips = \"assets/karte.png=Die Karte.|Zweiter Tipp.\"\n", EngineMode.STANDALONE_GAME);
        ((MainMenuScreen) screens.getScreen(MainMenuScreen.SCREEN_NAME)).getStartButton().click();
        LoadingLoreScreen loading = (LoadingLoreScreen) screens.getScreen(LoadingLoreScreen.SCREEN_NAME);
        assertTrue(loading.isVisible());
        loading.carousel().loader().join(5000);
        assertTrue(app.getApi().requireService(TextureManager.class).isPreloaded("assets/karte.png"));
        frames(3);
        assertFalse(loading.isVisible());
        assertEquals(ScriptRuntime.Status.WAITING_MENU, session().getRuntime().getStatus());
    }

    // ---------------------------------------------------------------- #1993

    @Test
    void fragmentedPagesAboveEightyFivePercentAreReportedWithEvictionNumbers() throws IOException {
        game("", EngineMode.STUDIO_DUAL_WINDOW);
        play();
        TextureManager textures = app.getApi().requireService(TextureManager.class);
        textures.putCachedTexture("ui/frame.png", new de.swfdtf.graphics.Texture(0, 8, 8, "frame", true));
        textures.setMaxMemoryBudgetBytes(1);
        long evicted = textures.getEvictionCount();
        assertTrue(evicted >= 1, "echte Verdrängung");
        UiAtlasProfilerOverlay profiler = app.getApi().requireService(UiAtlasProfilerOverlay.class);
        DynamicTextureAtlas full = new DynamicTextureAtlas(64, 64, 0);
        for (int i = 0; i < 15; i++) {
            full.pack("r" + i, 15, 16, new byte[15 * 16 * 4]);
        }
        DynamicTextureAtlas half = new DynamicTextureAtlas(64, 64, 0);
        half.pack("a", 32, 64, new byte[32 * 64 * 4]);
        profiler.register("voll", full);
        profiler.register("halb", half);

        input().onKey(GLFW.GLFW_KEY_LEFT_SHIFT, 0, GLFW.GLFW_PRESS, 0);
        press(GLFW.GLFW_KEY_F11);
        input().onKey(GLFW.GLFW_KEY_LEFT_SHIFT, 0, GLFW.GLFW_RELEASE, 0);
        assertTrue(profiler.isVisible());
        String report = profiler.refresh();
        assertTrue(report.contains("voll 64x64: 88 % belegt"), report);
        String warning = report.substring(report.indexOf("voll 64x64"));
        assertTrue(warning.split("\n")[1].contains("WARNUNG"), report);
        assertTrue(warning.split("\n")[1].contains("verdrängt: " + evicted + " Texturen"), report);
        String calm = report.substring(report.indexOf("halb 64x64"));
        assertTrue(calm.split("\n").length == 1 || !calm.split("\n")[1].contains("WARNUNG"), report);
        UiAtlasProfilerOverlay.Page page = UiAtlasProfilerOverlay.analyze("p", 64, 64,
                List.of(new Rect2f(0, 0, 64, 32)));
        assertEquals(0.5, page.occupancy(), 1.0e-9);
        assertEquals(2048, page.largestFree());
        assertEquals(0.0, page.fragmentation(), 1.0e-9);
    }

    // ---------------------------------------------------------------- #1994

    @Test
    void modalsSitHigherThanCards() throws IOException {
        game();
        session().getAchievementManager().register(new de.swfdtf.state.AchievementManager.AchievementDef(
                "x", "Finale", "Ende", null, false));
        screens.showScreen(AchievementsScreen.SCREEN_NAME);
        frames(1);
        List<Integer> levels = all(screens.getScreen(AchievementsScreen.SCREEN_NAME).getRoot(), Frame.class).stream()
                .map(Frame::getElevation).filter(e -> e > 0).toList();
        assertEquals(List.of(4, 2), levels, "Modal über Karte");
        for (int level = 2; level <= ModalElevationShadowPass.MAX_ELEVATION; level++) {
            ModalElevationShadowPass.Shadow low = ModalElevationShadowPass.shadow(level - 1);
            ModalElevationShadowPass.Shadow high = ModalElevationShadowPass.shadow(level);
            assertTrue(high.blur() > low.blur() && high.opacity() / high.blur() < low.opacity() / low.blur(),
                    "breiter und flacher");
        }
    }

    // ---------------------------------------------------------------- #1995

    @Test
    void reduceMotionFixesThePulseAtZeroHertz() throws IOException {
        game();
        play();
        StatusVignetteOverlay vignette = (StatusVignetteOverlay) screens.getScreen(StatusVignetteOverlay.SCREEN_NAME);
        assertFalse(vignette.isVisible());
        session().getStateStore().set("status_health", 10);
        frames(2);
        assertTrue(vignette.isVisible());
        assertEquals(StatusVignetteOverlay.Status.CRITICAL_HEALTH, vignette.status());
        assertTrue(vignette.pulseHertz() > 0);
        float before = vignette.edgeAlpha();
        frames(10);
        assertTrue(before != vignette.edgeAlpha(), "pulsiert");
        prefs().setReduceMotion(true);
        assertEquals(0.0, vignette.pulseHertz());
        float still = vignette.edgeAlpha();
        for (int i = 0; i < 90; i++) {
            frames(1);
            assertEquals(still, vignette.edgeAlpha());
        }
        session().getStateStore().set("status_health", 100);
        session().getStateStore().set("status_frost", true);
        frames(2);
        assertEquals(StatusVignetteOverlay.Status.FROST, vignette.status());
        assertEquals(0.0, vignette.pulseHertz());
        prefs().setReduceMotion(false);
        prefs().setStaticStatusVignette(true);
        assertEquals(0.0, vignette.pulseHertz());
    }

    // ---------------------------------------------------------------- #1996

    @Test
    void chosenTimingsReplaceTheStandardsInEveryGestureAtOnce() throws IOException {
        game();
        InputTimingAccessibilityPanel panel = (InputTimingAccessibilityPanel) screens.getScreen(
                InputTimingAccessibilityPanel.SCREEN_NAME);
        screens.showScreen(PreferencesScreen.SCREEN_NAME);
        frames(1);
        button(screens.getScreen(PreferencesScreen.SCREEN_NAME), "Öffnen").click();
        assertTrue(panel.isVisible());

        // Doppelklick: 600 ms Abstand zählt erst nach dem Umstellen.
        assertFalse(doubleClick(600));
        change(panel.doubleClickSlider(), 800);
        assertTrue(doubleClick(600));
        change(panel.doubleClickSlider(), 150);
        assertFalse(doubleClick(300));
        assertTrue(doubleClick(100));

        // Long-Press: Halte-Schaltfläche und Touch-Arena.
        change(panel.longPressSlider(), 1500);
        assertEquals(1.5, InputTiming.longPressSeconds(0.8), 1.0e-9);
        boolean[] confirmed = {false};
        HoldConfirmButton hold = new HoldConfirmButton("x", () -> confirmed[0] = true);
        hold.layout(new Rect2f(0, 0, 100, 40));
        hold.dispatchMouseDown(5, 5, 0);
        for (int i = 0; i < 80; i++) {
            hold.update(FRAME);
        }
        assertFalse(confirmed[0], "nach 1,33 s noch nicht");
        for (int i = 0; i < 12; i++) {
            hold.update(FRAME);
        }
        assertTrue(confirmed[0]);
        List<TouchGestureRecognizer.GestureEvent> gestures = new ArrayList<>();
        UiGestureRecognizer arena = new UiGestureRecognizer(new Rect2f(0, 0, 500, 500),
                new UiGestureRecognizer.Listener() {
                    @Override
                    public void onGesture(TouchGestureRecognizer.GestureEvent event) {
                        gestures.add(event);
                    }
                });
        arena.process(new TouchGestureRecognizer.TouchPoint(1, TouchGestureRecognizer.PointerPhase.DOWN, 100, 100,
                0L));
        arena.poll(1_000_000_000L);
        assertTrue(gestures.isEmpty(), "noch keine 1,5 s");
        arena.poll(1_600_000_000L);
        assertFalse(gestures.isEmpty());

        // Tastenwiederholung: eigene Verzögerung und Rate, die System-Wiederholung zählt dann nicht.
        screens.hideScreenImmediate(InputTimingAccessibilityPanel.SCREEN_NAME);
        screens.hideScreenImmediate(PreferencesScreen.SCREEN_NAME);
        screens.hideScreenImmediate(MainMenuScreen.SCREEN_NAME);
        TextInput field = new TextInput("", null);
        Fixed root = new Fixed();
        root.addChildAt(field, 0, 0, 200, 40);
        Screen typing = new Screen("typing", 900, true);
        typing.setRoot(root);
        screens.showScreen(typing);
        screens.requestFocus(field);
        change(panel.repeatDelaySlider(), 300);
        change(panel.repeatRateSlider(), 10);
        input().onKey(GLFW.GLFW_KEY_A, 0, GLFW.GLFW_PRESS, 0);
        input().onChar('a');
        frames(1);
        input().onKey(GLFW.GLFW_KEY_A, 0, GLFW.GLFW_REPEAT, 0);
        input().onChar('a');
        frames(15);
        assertEquals("a", field.getText(), "vor 300 ms keine Wiederholung");
        frames(32);
        assertEquals("aaaaaa", field.getText(), "ab 300 ms zehn je Sekunde bis 0,78 s");
        input().onKey(GLFW.GLFW_KEY_A, 0, GLFW.GLFW_RELEASE, 0);
        frames(30);
        assertEquals("aaaaaa", field.getText());
        input().onKey(GLFW.GLFW_KEY_BACKSPACE, 0, GLFW.GLFW_PRESS, 0);
        frames(40);
        input().onKey(GLFW.GLFW_KEY_BACKSPACE, 0, GLFW.GLFW_RELEASE, 0);
        assertTrue(field.getText().length() <= 2, field.getText());
    }

    private void change(Slider slider, int value) {
        float x = slider.getBounds().x() + slider.getBounds().width() * (value - slider.getMin())
                / (slider.getMax() - slider.getMin());
        float y = slider.getBounds().y() + slider.getBounds().height() / 2;
        frames(1);
        slider.dispatchMouseDown(Math.clamp(x, slider.getBounds().x(), slider.getBounds().right() - 0.001f), y, 0);
        slider.dispatchMouseUp(x, y, 0);
        if (Math.abs(slider.getValue() - value) > 0.5f) {
            slider.setValue(value);
        }
    }

    private long clock = 10_000_000_000L;

    private boolean doubleClick(int gapMs) {
        clock += 10_000_000_000L;
        boolean result = false;
        for (long t : new long[]{clock, clock + gapMs * 1_000_000L}) {
            input().onMouseButtonWithTimestampNanos(0, GLFW.GLFW_PRESS, 0, t);
            result = input().isMouseDoubleClicked(0);
            input().onMouseButtonWithTimestampNanos(0, GLFW.GLFW_RELEASE, 0, t + 1);
        }
        frames(1);
        return result;
    }

    // ---------------------------------------------------------------- #1998

    @Test
    void graphMarksVisitedBranchesAndAClickJumpsToTheLabelLine() throws IOException {
        game("", EngineMode.STUDIO_DUAL_WINDOW);
        List<String> opened = new ArrayList<>();
        app.getApi().registerService(DialogueBranchGraphOverlay.SourceOpener.class,
                (file, line) -> opened.add(Path.of(file).getFileName() + ":" + line));
        play();
        session().choose(0);
        frames(5);
        input().onKey(GLFW.GLFW_KEY_LEFT_SHIFT, 0, GLFW.GLFW_PRESS, 0);
        press(GLFW.GLFW_KEY_G);
        input().onKey(GLFW.GLFW_KEY_LEFT_SHIFT, 0, GLFW.GLFW_RELEASE, 0);
        frames(2);
        DialogueBranchGraphOverlay graph = app.getApi().requireService(DialogueBranchGraphOverlay.class);
        assertTrue(graph.isVisible());
        assertEquals("● start", graph.nodeButton("start").getText());
        assertEquals("● links", graph.nodeButton("links").getText());
        assertEquals("○ rechts", graph.nodeButton("rechts").getText());
        click(graph.nodeButton("rechts"));
        frames(3);
        assertFalse(graph.isVisible());
        assertEquals("rechts", session().getRuntime().getCurrentLabel());
        assertEquals("Drei.", session().getRuntime().getActiveDialogue().interpolatedText());
        List<String> lines = (STORY).lines().toList();
        assertEquals(List.of("main.vjava:" + (lines.indexOf("label rechts:") + 1)), opened);
    }

    // ---------------------------------------------------------------- #1999

    @Test
    void arrowKeysAndEnterPickAStickerIntoTheMessage() throws IOException {
        game();
        play();
        ((GameRuntimeCoordinator) app.getGameHost()).dispatchScreenAction("StickerPicker(\"nachricht\")");
        frames(2);
        InlineStickerPickerPopup picker = (InlineStickerPickerPopup) screens.getScreen(
                InlineStickerPickerPopup.SCREEN_NAME);
        assertTrue(picker.isVisible());
        press(GLFW.GLFW_KEY_RIGHT);
        press(GLFW.GLFW_KEY_DOWN);
        assertEquals(1 + InlineStickerPickerPopup.COLUMNS, picker.selectedIndex());
        press(GLFW.GLFW_KEY_UP);
        press(GLFW.GLFW_KEY_LEFT);
        press(GLFW.GLFW_KEY_DOWN);
        String wanted = picker.stickers().get(InlineStickerPickerPopup.COLUMNS);
        press(GLFW.GLFW_KEY_ENTER);
        assertFalse(picker.isVisible());
        assertEquals(wanted, session().getStateStore().get("nachricht"));
        assertTrue(wanted.startsWith("{wave}") || wanted.startsWith("{shake}"), "animiert");

        ((GameRuntimeCoordinator) app.getGameHost()).dispatchScreenAction("StickerPicker(\"nachricht\")");
        frames(2);
        assertEquals(InlineStickerPickerPopup.RECENT, picker.category());
        press(GLFW.GLFW_KEY_ENTER);
        assertEquals(wanted + wanted, session().getStateStore().get("nachricht"));
    }

    // ---------------------------------------------------------------- #2000

    @Test
    void focusLossHoldsAutoReadTimersAndMinigamesUntilTheReturn() throws IOException {
        game();
        play();
        session().choose(0);
        frames(5);
        double[] played = {0};
        app.getApi().requireService(MinigameOverlayContainer.class).start(new MinigameOverlayContainer.Minigame() {
            @Override
            public void start(MinigameOverlayContainer host) {
            }

            @Override
            public void update(double dt) {
                played[0] += dt;
            }
        });
        int[] ticks = {0};
        Screen timers = new Screen("kampf", 100, false);
        timers.setRoot(new Fixed());
        timers.addTimer(0.1, true, () -> ticks[0]++);
        screens.showScreen(timers);
        frames(20);
        assertTrue(ticks[0] > 0 && played[0] > 0);

        FocusLossPauseOverlay pause = (FocusLossPauseOverlay) screens.getScreen(FocusLossPauseOverlay.SCREEN_NAME);
        input().onWindowFocus(false);
        frames(5);
        assertFalse(pause.isVisible(), "Standard: aus");
        input().onWindowFocus(true);
        prefs().setPauseOnFocusLoss(true);
        input().onWindowFocus(false);
        frames(1);
        int held = ticks[0];
        double heldGame = played[0];
        frames(60);
        assertTrue(pause.isVisible());
        assertEquals(held, ticks[0]);
        assertEquals(heldGame, played[0]);
        input().onWindowFocus(true);
        frames(30);
        assertEquals(held, ticks[0], "wartet auf den Klick");
        assertTrue(pause.bannerText().contains("klicken"));
        screens.dispatchMouseDown(900, 500, 0);
        frames(30);
        assertFalse(pause.isVisible());
        assertTrue(ticks[0] > held && played[0] > heldGame);

        app.getApi().requireService(MinigameOverlayContainer.class).abort();
        AdvDialogueScreen adv = (AdvDialogueScreen) screens.getScreen(AdvDialogueScreen.SCREEN_NAME);
        prefs().setResumeOnClick(false);
        prefs().setAutoForwardDelaySeconds(0.5f);
        adv.toggleAuto();
        String line = session().getRuntime().getActiveDialogue().interpolatedText();
        input().onWindowFocus(false);
        frames(600);
        assertEquals(line, session().getRuntime().getActiveDialogue().interpolatedText(), "Auto-Read steht");
        input().onWindowFocus(true);
        frames(600);
        assertFalse(pause.isVisible(), "setzt nahtlos fort");
        assertTrue(session().getRuntime().getActiveDialogue() == null
                || !line.equals(session().getRuntime().getActiveDialogue().interpolatedText()));
    }

    // ---------------------------------------------------------------- #2001

    @Test
    void exportParsesAsCommonMarkWithAGaplessHeadingHierarchy() throws Exception {
        game();
        play();
        session().choose(0);
        frames(5);
        CodexGlossaryManager codex = app.getApi().requireService(CodexGlossaryManager.class);
        codex.register(new CodexGlossaryManager.CodexEntry("a", "# König_*Karl*", "Figuren", "- kein Punkt",
                "1. keine Liste\n\n    kein Code <b>kein HTML</b> [kein](Link)\n{b}Fett{/b} "
                + "{spoiler}geheim{/spoiler}"));
        codex.register(new CodexGlossaryManager.CodexEntry("b", "Turm", "Orte", "", "Hoch."));
        codex.unlock("a");
        codex.unlock("b");
        app.getApi().requireService(de.swfdtf.state.QuoteBook.class).addQuote("Lena", "`Zitat`", "start");
        QuestJournal quests = new QuestJournal(new QuestEventBus());
        quests.register(de.swfdtf.state.QuestDefinition.builder("krone")
                .objective(de.swfdtf.state.QuestDefinition.Objective.required("Krone finden",
                        new de.swfdtf.state.ObjectiveTrigger.ItemObjective("krone"), 1))
                .phase(new de.swfdtf.state.QuestDefinition.Phase("a", List.of("Krone finden"), List.of()))
                .build(), false);
        quests.start("krone");
        app.getApi().registerService(QuestJournal.class, quests);

        CodexScreen screen = (CodexScreen) screens.getScreen(CodexScreen.SCREEN_NAME);
        screens.showScreen(screen);
        frames(2);
        button(screen, "Exportieren").click();
        Path file = session().getSaveManager().getSavesDir().resolve("export/codex.md");
        String markdown = Files.readString(file, StandardCharsets.UTF_8);
        assertFalse(markdown.contains("geheim"), markdown);
        assertFalse(markdown.contains("{b}"), markdown);

        assumeTrue(Files.isExecutable(Path.of("/usr/bin/pandoc")), "pandoc als CommonMark-Parser nötig");
        Process pandoc = new ProcessBuilder("/usr/bin/pandoc", "-f", "commonmark", "-t", "html", file.toString())
                .redirectErrorStream(true).start();
        String html = new String(pandoc.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertEquals(0, pandoc.waitFor(), html);
        Matcher headings = Pattern.compile("<h([1-6])[ >]").matcher(html);
        int last = 0;
        int count = 0;
        int top = 0;
        while (headings.find()) {
            int level = Integer.parseInt(headings.group(1));
            assertTrue(level <= last + 1, "Lücke vor Ebene " + level + "\n" + html);
            last = level;
            count++;
            top += level == 1 ? 1 : 0;
        }
        assertEquals(1, top);
        assertTrue(count >= 9, html);
        assertFalse(html.contains("<pre") || html.contains("<a ") || html.contains("<b>") || html.contains("<ol"),
                html);
        assertTrue(html.contains("# König_*Karl*"), html);
        assertTrue(html.contains("1. keine Liste"), html);
        assertTrue(html.contains("- kein Punkt"), html);
        assertFalse(html.contains("<code>"), html);
        assertTrue(html.contains("Krone finden: 0 von 1"), html);
        assertTrue(html.contains("Dialogprotokoll") && html.contains("Eins."), html);
    }
}
