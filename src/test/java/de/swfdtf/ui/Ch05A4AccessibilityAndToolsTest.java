package de.swfdtf.ui;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.ProjectDescriptor;
import de.swfdtf.graphics.NineSliceDrawable;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.parser.VJavaParser;
import de.swfdtf.tools.VJavaLinter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Kapitel 5, A4: Farbwähler, NineSlice, Stat-Badge, Braille, Skip-Link, Live-Region, Kontrast, Einhand. */
class Ch05A4AccessibilityAndToolsTest {

    private static final String MENU = """
            label start:
                menu "Wohin?":
                    "Links":
                        return
                    "Rechts":
                        return
                    "Bleiben":
                        return
                    "Gehen":
                        return
            """;

    private static ScriptSession menuSession(Path dir) throws IOException {
        Files.writeString(dir.resolve("main.vjava"), MENU);
        ProjectDescriptor desc = new ProjectDescriptor("T", "1.0.0", "S", "2D", 1920, 1080, "start", "deutsch", "ADV",
                "K", "");
        ProjectDescriptor.save(dir, desc);
        EngineAPI api = new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build());
        api.setProjectDescriptor(desc);
        ScriptSession session = new ScriptSession(ProjectScanner.scan(dir), api);
        session.start();
        return session;
    }

    private static String lastFocus(NativeAccessibilityBackends.RecordingSink sink,
            NativeAccessibilityBackends.MappedBackend backend) {
        List<NativeAccessibilityBackends.PlatformEvent> events = sink.events(backend.focusEvent());
        return events.get(events.size() - 1).attributes().get(backend.nameAttribute());
    }

    @Test
    void mockAtSpiAndUiaReceiveStatusTokensForCheckboxesAndChoices(@TempDir Path dir) throws IOException {
        List<java.util.function.Function<NativeAccessibilityBackends.NativeSink,
                NativeAccessibilityBackends.MappedBackend>> platforms = List.of(
                NativeAccessibilityBackends.LinuxAtSpiBackend::new, NativeAccessibilityBackends.WindowsUiaBackend::new);
        for (var platform : platforms) {
            NativeAccessibilityBackends.RecordingSink sink = new NativeAccessibilityBackends.RecordingSink();
            NativeAccessibilityBackends.MappedBackend backend = platform.apply(sink);
            ScreenManager screens = new ScreenManager();
            ChoiceMenuScreen menu = new ChoiceMenuScreen(menuSession(dir));
            screens.showScreen(menu);
            screens.update(0.016, null);
            PlatformAccessibilityBridge bridge = new PlatformAccessibilityBridge(screens,
                    new BrailleOutputAdapter(backend, 40));
            screens.cycleFocus(menu, false);
            screens.cycleFocus(menu, false);
            bridge.sync();
            assertEquals("(2/4) Rechts", lastFocus(sink, backend));
            screens.hideScreenImmediate(ChoiceMenuScreen.SCREEN_NAME);

            Screen options = new Screen("options", 10, false);
            Fixed root = new Fixed();
            Checkbox box = new Checkbox("Untertitel");
            root.addChildAt(box, 0, 0, 200, 30);
            options.setRoot(root);
            screens.showScreen(options);
            screens.cycleFocus(options, false);
            bridge.sync();
            assertEquals("[ ] Untertitel", lastFocus(sink, backend));
            box.setChecked(true);
            bridge.sync();
            assertEquals("[x] Untertitel", lastFocus(sink, backend));
            bridge.announce("Eine sehr lange Dialogzeile, die niemals auf eine Braillezeile passt",
                    PlatformAccessibilityBridge.Politeness.POLITE);
            List<NativeAccessibilityBackends.PlatformEvent> said = sink.events(backend.announcementEvent());
            String line = said.get(said.size() - 1).attributes().get("text");
            assertEquals(40, line.length());
            assertTrue(line.endsWith("…"));
        }
    }

    @Test
    void disablingStatHintsHidesBadgesImmediatelyWithoutLayoutGap(@TempDir Path dir) throws IOException {
        ScriptSession session = menuSession(dir);
        ChoiceMenuScreen plain = new ChoiceMenuScreen(session);
        plain.setVisible(true);
        plain.onShow();
        plain.layout(1920, 1080);
        ChoiceMenuScreen menu = new ChoiceMenuScreen(session);
        menu.bindStatHintPreference(session.getPreferencesState());
        menu.setVisible(true);
        menu.onShow();
        menu.setStatPreview(0, List.of(new ChoiceStatPreviewBadge.Effect("♥", "Vertrauen", 2)));
        menu.layout(1920, 1080);
        ChoiceStatPreviewBadge badge = (ChoiceStatPreviewBadge) menu.getOptionButtons().get(0).getChildren().get(0);
        assertEquals("♥ Vertrauen +2", badge.text());
        assertTrue(badge.isVisible());
        List<Rect2f> expected = plain.getOptionButtons().stream().map(UiNode::getBounds).toList();
        assertEquals(expected, menu.getOptionButtons().stream().map(UiNode::getBounds).toList());
        PreferencesScreen preferences = new PreferencesScreen(session, new ScreenManager());
        statHintsToggle(preferences.getRoot()).click();
        assertFalse(session.getPreferencesState().isChoiceStatHints());
        assertFalse(badge.isVisible());
        menu.layout(1920, 1080);
        assertEquals(expected, menu.getOptionButtons().stream().map(UiNode::getBounds).toList());
        session.getPreferencesState().resetToDefaults();
        assertTrue(badge.isVisible());
    }

    private static TextButton statHintsToggle(UiNode node) {
        List<UiNode> children = node.getChildren();
        if (children.size() == 2 && children.get(0) instanceof TextWidget label
                && "Choice Stat Hints".equals(label.getText())) {
            return (TextButton) children.get(1);
        }
        return children.stream().map(Ch05A4AccessibilityAndToolsTest::statHintsToggle)
                .filter(java.util.Objects::nonNull).findFirst().orElse(null);
    }

    @Test
    void rulerFollowsTheLineOfTheRealDialogueScreen(@TempDir Path dir) throws IOException {
        ScriptSession session = menuSession(dir);
        Files.writeString(dir.resolve("main.vjava"), "label start:\n    \"" + "Ein langer Satz. ".repeat(14)
                + "\"\n    return\n");
        session = new ScriptSession(ProjectScanner.scan(dir), session.getEngineApi());
        session.start();
        ScreenManager screens = new ScreenManager();
        AdvDialogueScreen adv = new AdvDialogueScreen(session, screens);
        screens.showScreen(adv);
        screens.update(0.016, null);
        ReadingRulerOverlay ruler = new ReadingRulerOverlay(34.0f);
        screens.showScreen(ruler);
        TextWidget text = adv.getDialogueTextWidget();
        var input = session.getEngineApi().getInput();
        screens.update(0.016, input);
        ruler.follow(text);
        var lines = text.getLayout().getLines();
        assertTrue(lines.size() > 1);
        assertEquals(text.getContentBounds().y() + lines.get(0).baselineY(), ruler.band().y() + 17.0f, 0.01f);
        for (int i = 0; i < 5; i++) {
            screens.update(0.001, input);
            assertEquals(text.getContentBounds().y() + lines.get(0).baselineY(), ruler.band().y() + 17.0f, 0.01f);
        }
        for (int i = 0; i < 200; i++) {
            screens.update(0.1, input);
        }
        assertEquals(text.getContentBounds().y() + lines.get(lines.size() - 1).baselineY(),
                ruler.band().y() + 17.0f, 0.01f);
    }

    @Test
    void firstTabInNestedMenuOffersTheSkipLink() {
        ScreenManager screens = new ScreenManager();
        Screen screen = new Screen("menu", 10, true);
        VBox outer = new VBox();
        VBox nested = new VBox();
        TextButton a = new TextButton("A", () -> { });
        TextButton b = new TextButton("B", () -> { });
        nested.addChild(a);
        nested.addChild(b);
        VBox dialogue = new VBox();
        TextButton next = new TextButton("Weiter", () -> { });
        dialogue.addChild(next);
        SkipNavigationLink link = new SkipNavigationLink("Direkt zum Dialog", dialogue, screens);
        outer.addChild(nested);
        nested.addChild(link);
        outer.addChild(dialogue);
        screen.setRoot(outer);
        screens.showScreen(screen);
        screens.update(0.016, null);
        screens.dispatchKeyPressed(GLFW.GLFW_KEY_TAB, 0);
        assertEquals(link, screens.getFocusedNode());
        assertTrue(link.getBounds().width() > 0.0f && link.getBounds().height() > 0.0f);
        screens.dispatchKeyPressed(GLFW.GLFW_KEY_ENTER, 0);
        assertEquals(next, screens.getFocusedNode());

        b.setTabIndex(1);
        a.setTabIndex(-1);
        List<UiNode> order = new ArrayList<>();
        screens.cycleFocus(screen, false);
        for (int i = 0; i < 3; i++) {
            order.add(screens.getFocusedNode());
            screens.cycleFocus(screen, false);
        }
        assertEquals(List.of(link, b, next), order);
    }

    @Test
    void politeToastsNeverInterruptAnAssertiveError(@TempDir Path dir) throws IOException {
        List<String> spoken = new ArrayList<>();
        AriaLiveRegionManager live = new AriaLiveRegionManager((text, politeness) -> spoken.add(text));
        NotificationToastOverlay toasts = new NotificationToastOverlay(menuSession(dir), new ScreenManager());
        toasts.setLiveRegions(live);
        live.announce("Quest aktualisiert", PlatformAccessibilityBridge.Politeness.POLITE);
        live.announce("Fehler im Dialog", PlatformAccessibilityBridge.Politeness.ASSERTIVE);
        assertEquals("Fehler im Dialog", live.speaking());
        toasts.pushToast("Erfolg", "Erster Schritt");
        live.announce("Zeit läuft ab", PlatformAccessibilityBridge.Politeness.ASSERTIVE);
        assertEquals("Fehler im Dialog", live.speaking());
        live.speechFinished();
        assertEquals("Zeit läuft ab", live.speaking());
        live.speechFinished();
        live.speechFinished();
        live.speechFinished();
        assertEquals(List.of("Quest aktualisiert", "Fehler im Dialog", "Zeit läuft ab", "Quest aktualisiert",
                "Erfolg. Erster Schritt"), spoken);
        live.announce("Kurz", PlatformAccessibilityBridge.Politeness.POLITE);
        live.update(10.0);
        assertEquals("", live.speaking());
    }

    @Test
    void achievementToastsAlsoGoThroughTheLiveRegionQueue(@TempDir Path dir) throws IOException {
        ScriptSession session = menuSession(dir);
        var achievements = session.getAchievementManager();
        achievements.register(new de.swfdtf.state.AchievementManager.AchievementDef("a", "Held", "Start", "", false));
        achievements.unlock("a");
        List<String> spoken = new ArrayList<>();
        AriaLiveRegionManager live = new AriaLiveRegionManager((text, politeness) -> spoken.add(text));
        live.announce("Fehler", PlatformAccessibilityBridge.Politeness.ASSERTIVE);
        NotificationToastOverlay toasts = new NotificationToastOverlay(session, new ScreenManager());
        toasts.setLiveRegions(live);
        toasts.setVisible(true);
        toasts.update(0.01);
        assertEquals("Fehler", live.speaking());
        live.speechFinished();
        assertEquals(List.of("Fehler", "Held. Start"), spoken);
    }

    @Test
    void lowContrastThemePairsProduceLinterWarningWithExactRatio() {
        String script = """
                theme dark:
                    --color-text = "#777777"
                    --color-surface = "#000000"
                    --color-bg = "#ffffff"

                theme ok extends dark:
                    --color-text = "var(--color-ink)"
                    --color-ink = "#767676"
                    --color-surface = "#ffffff"

                label start:
                    return
                """;
        var ast = VJavaParser.parse(Path.of("t.vjava"), script);
        List<ThemeContrastChecker.Violation> violations = ThemeContrastChecker.check(ast.configValues());
        assertEquals(1, violations.size(), violations.toString());
        assertEquals("--color-bg", violations.get(0).background());
        assertEquals("Theme 'dark': --color-text on --color-bg has contrast 4.478:1, below 4.5:1 (WCAG 2.2)",
                violations.get(0).message());
        assertEquals(21.0, ThemeContrastChecker.ratio("#000000", "#ffffff"), 1.0e-9);
    }

    @Test
    void linterReportsThemeContrastForProject(@TempDir Path dir) throws IOException {
        menuSession(dir);
        Files.writeString(dir.resolve("theme.vjava"), """
                theme default:
                    --color-text = "#333333"
                    --color-bg = "#000000"
                """);
        List<VJavaLinter.LintIssue> issues = VJavaLinter.lint(dir).issues().stream()
                .filter(i -> i.code().equals("THEME_CONTRAST")).toList();
        assertEquals(1, issues.size());
        assertEquals(VJavaLinter.Severity.WARNING, issues.get(0).severity());
        assertTrue(issues.get(0).message().contains("contrast 1.66"), issues.get(0).message());
    }

    @Test
    void singleShiftPressThenSTriggersShiftSWithoutHolding() {
        ScreenManager screens = new ScreenManager();
        OneHandedAccessibilityMode mode = new OneHandedAccessibilityMode();
        screens.setOneHandedMode(mode);
        Screen screen = new Screen("game", 10, false);
        AtomicInteger hits = new AtomicInteger();
        screen.addKeyBinding(GLFW.GLFW_KEY_S, GLFW.GLFW_MOD_SHIFT, hits::incrementAndGet);
        screens.showScreen(screen);
        screens.dispatchKeyPressed(GLFW.GLFW_KEY_LEFT_SHIFT, GLFW.GLFW_MOD_SHIFT);
        screens.dispatchKeyPressed(GLFW.GLFW_KEY_S, 0);
        assertEquals(1, hits.get());
        screens.dispatchKeyPressed(GLFW.GLFW_KEY_S, 0);
        assertEquals(1, hits.get());
        screens.dispatchKeyPressed(GLFW.GLFW_KEY_LEFT_SHIFT, 0);
        screens.dispatchKeyPressed(GLFW.GLFW_KEY_LEFT_SHIFT, 0);
        assertEquals(0, mode.latchedMods());
        mode.setSide(OneHandedAccessibilityMode.Side.LEFT);
        Screen bar = mode.createBar(Map.of("Speichern", hits::incrementAndGet), 1920);
        bar.layout(1920, 1080);
        for (UiNode button : bar.getRoot().getChildren()) {
            assertTrue(button.getBounds().right() <= mode.barArea(1920, 1080).right());
        }
    }

    @Test
    void oklchChangesUpdateHexAndRgbaStablyWithoutFeedback() {
        ColorPickerPopover picker = new ColorPickerPopover(() -> "#336699");
        picker.layout(new Rect2f(0, 0, 220, 420));
        for (int l = 0; l <= 10; l++) {
            for (int c = 0; c <= 8; c++) {
                for (int h = 0; h < 360; h += 30) {
                    OklchColor value = new OklchColor(l / 10.0, c / 20.0, h);
                    picker.setColor(value);
                    String hex = picker.hex();
                    int[] rgba = picker.rgba();
                    assertEquals(hex, picker.hexInput().getText());
                    assertTrue(picker.setHex(hex));
                    picker.setRgba(rgba[0], rgba[1], rgba[2], rgba[3]);
                    assertEquals(value, picker.color());
                    assertEquals(hex, picker.hex());
                    assertArrayEquals(rgba, picker.rgba());
                }
            }
        }
        for (String typed : List.of("0.6280 0.2577 29.23", "0.5000 0.1000 250.00")) {
            picker.oklchInput().setText(typed);
            enter(picker.oklchInput());
            int[] rgba = picker.rgba();
            assertEquals(picker.hex(), picker.hexInput().getText());
            assertEquals(rgba[0] + ", " + rgba[1] + ", " + rgba[2] + ", " + rgba[3], picker.rgbaInput().getText());
            OklchColor before = picker.color();
            enter(picker.oklchInput());
            enter(picker.hexInput());
            enter(picker.rgbaInput());
            assertEquals(before, picker.color());
        }
        assertEquals(0.5, picker.color().lightness());
        picker.setColor(new OklchColor(0.123456789, 0.05, 12.3456));
        OklchColor exact = picker.color();
        enter(picker.oklchInput());
        assertEquals(exact, picker.color());
        picker.setRgba(10, 20, 30, 128);
        assertEquals("#0a141e80", picker.hex());
        assertArrayEquals(new int[] {10, 20, 30, 128}, picker.rgba());
        assertFalse(picker.setHex("rot"));
        picker.setColor(new OklchColor(0.6, 0.1, 200.0));
        picker.setHex("#808080");
        assertEquals(200.0, picker.color().hue());
        picker.setAlpha255(255);
        picker.setContrastBackground("#000000");
        picker.setHex("#ffffff");
        assertEquals("21.00:1 AAA", picker.contrastBadge());
        Rect2f field = picker.fieldBounds();
        picker.dispatchMouseDown(field.right() - 0.1f, field.y() + 0.1f, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        assertNotEquals("#ffffff", picker.hex());
    }

    @Test
    void draggedInsetsProduceValidSkinScriptWithoutDistortion() {
        List<String> written = new ArrayList<>();
        NineSliceEdgeEditorWidget editor = new NineSliceEdgeEditorWidget("dialog", 7, 64, 32, written::add);
        editor.layout(new Rect2f(0, 0, 900, 500));
        float scale = 256.0f / 64.0f;
        drag(editor, NineSliceEdgeEditorWidget.Edge.LEFT, 8 * scale, 60);
        drag(editor, NineSliceEdgeEditorWidget.Edge.RIGHT, (64 - 10) * scale, 60);
        drag(editor, NineSliceEdgeEditorWidget.Edge.TOP, 100, 6 * scale);
        drag(editor, NineSliceEdgeEditorWidget.Edge.BOTTOM, 100, (32 - 4) * scale);
        String script = written.get(written.size() - 1);
        Map<String, String> config = VJavaParser.parse(Path.of("skin.vjava"), script).configValues();
        assertEquals("8 6 10 4", config.get("nineslice.dialog"));
        NineSliceDrawable skin = NineSliceEdgeEditorWidget.fromConfig(config, "dialog", 7, 64, 32).orElseThrow();
        assertEquals(10.0f, skin.getRight());
        editor.setPreviewSizes(new Vec2f(120, 40), new Vec2f(5, 5));
        for (int i = 0; i < 2; i++) {
            List<NineSliceDrawable.SliceQuad> quads = editor.preview(i);
            for (int corner : new int[] {0, 2, 6, 8}) {
                NineSliceDrawable.SliceQuad q = quads.get(corner);
                assertEquals(q.uvRect().width() * 64, q.destRect().width(), 0.001f);
                assertEquals(q.uvRect().height() * 32, q.destRect().height(), 0.001f);
            }
        }
        editor.setInset(NineSliceEdgeEditorWidget.Edge.LEFT, 999);
        assertEquals(54, editor.inset(NineSliceEdgeEditorWidget.Edge.LEFT));
    }

    private static void enter(TextInput field) {
        field.setFocused(true);
        assertTrue(field.dispatchKeyPressed(GLFW.GLFW_KEY_ENTER, 0));
        field.setFocused(false);
    }

    private static void drag(NineSliceEdgeEditorWidget editor, NineSliceEdgeEditorWidget.Edge edge, float x, float y) {
        boolean horizontal = edge == NineSliceEdgeEditorWidget.Edge.LEFT
                || edge == NineSliceEdgeEditorWidget.Edge.RIGHT;
        float line = editor.linePosition(edge);
        assertTrue(editor.dispatchMouseDown(horizontal ? line : x, horizontal ? y : line,
                GLFW.GLFW_MOUSE_BUTTON_LEFT));
        editor.dispatchMouseMove(x, y);
        editor.dispatchMouseUp(x, y, GLFW.GLFW_MOUSE_BUTTON_LEFT);
    }
}
