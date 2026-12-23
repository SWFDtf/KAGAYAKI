package de.swfdtf.ui;

import de.swfdtf.core.CommandStack;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Transform2D;
import de.swfdtf.parser.ScriptDebugger;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.net.InetAddress;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztests der Studio-Werkzeuge aus Kapitel 2 ({@code #1270}–{@code #1317}). */
class Chapter2StudioUiTest {

    private static final int LEFT = GLFW.GLFW_MOUSE_BUTTON_LEFT;

    @Test
    void onionSkinShowsTwoKeysEachSide() {
        SceneTimeline timeline = new SceneTimeline();
        SceneTimeline.Track track = timeline.addTrack(SceneTimeline.TrackKind.values()[0], "eva", "xpos");
        for (int i = 0; i < 7; i++) {
            track.add(i, i * 100.0f);
        }
        OnionSkin skin = new OnionSkin();
        assertTrue(skin.ghosts(timeline, "eva", 3.0).isEmpty());
        skin.setEnabled(true);
        List<OnionSkin.Ghost> ghosts = skin.ghosts(timeline, "eva", 3.0);
        assertEquals(List.of(1.0, 2.0, 4.0, 5.0), ghosts.stream().map(OnionSkin.Ghost::time).toList());
        assertEquals(100.0f, ghosts.get(0).pose().getXpos(), 0.01f);
        skin.setRange(2, 2, 2);
        assertEquals(List.of(0.0, 2.0, 4.0, 6.0),
                skin.ghosts(timeline, "eva", 3.0).stream().map(OnionSkin.Ghost::time).toList());
    }

    @Test
    void themeSavePersistsValidatesContrastAndRefreshes(@TempDir Path home) throws IOException {
        UiThemeTokenSheet sheet = new UiThemeTokenSheet();
        ThemeTokenEditor editor = new ThemeTokenEditor("nacht", sheet);
        VBox root = new VBox();
        root.setThemeStyle(Map.of("background", "var(--canvas-bg)"));
        sheet.attach(root);
        assertTrue(editor.set("--canvas-bg", "#101010"));
        assertEquals("#101010", root.getBackgroundColorHex());
        assertFalse(editor.set("--canvas-bg", "rot"));
        editor.set("--text-primary", "#202020");
        Path themes = home.resolve(".kagayaki/themes");
        List<ThemeTokenEditor.Contrast> failed = editor.save(themes);
        assertTrue(failed.stream().anyMatch(c -> c.foreground().equals("--text-primary")));
        ThemeTokenEditor reloaded = new ThemeTokenEditor("nacht", new UiThemeTokenSheet());
        reloaded.load(themes);
        assertEquals(editor.tokens(), reloaded.tokens());
        assertTrue(ThemeTokenEditor.defaultDirectory().endsWith(Path.of(".kagayaki", "themes")));
        assertThrows(IllegalArgumentException.class, () -> new ThemeTokenEditor("../x", sheet));
    }

    @Test
    void exportedKeybindingsSurviveRestartAndFireChords(@TempDir Path dir) throws IOException {
        StudioKeymap map = StudioKeymap.studioDefaults();
        assertTrue(map.conflicts().isEmpty());
        assertFalse(map.bind("edit.redo", "Ctrl+K").isEmpty());
        map.bind("edit.redo", "Ctrl+Shift+Z");
        map.bind("file.save", "Ctrl+M Ctrl+S");
        map.bind("edit.comment", "Alt+C Alt+C");
        Path file = dir.resolve("keybindings.json");
        map.export(file);
        StudioKeymap restarted = StudioKeymap.studioDefaults();
        restarted.load(file);
        int ctrl = GLFW.GLFW_MOD_CONTROL;
        assertTrue(restarted.press(GLFW.GLFW_KEY_M, ctrl).isEmpty());
        assertTrue(restarted.press(GLFW.GLFW_KEY_LEFT_CONTROL, ctrl).isEmpty());
        assertEquals("file.save", restarted.press(GLFW.GLFW_KEY_S, ctrl).orElseThrow());
        restarted.press(GLFW.GLFW_KEY_C, GLFW.GLFW_MOD_ALT);
        assertEquals("edit.comment", restarted.press(GLFW.GLFW_KEY_C, GLFW.GLFW_MOD_ALT).orElseThrow());
        assertEquals("edit.redo",
                restarted.press(GLFW.GLFW_KEY_Z, ctrl | GLFW.GLFW_MOD_SHIFT).orElseThrow());
        assertTrue(restarted.press(GLFW.GLFW_KEY_S, ctrl).isEmpty());
    }

    @Test
    void workspaceSwitchRestoresFilesAndBreakpoints(@TempDir Path dir) throws IOException {
        ScriptDebugger debugger = new ScriptDebugger();
        WorkspaceSessionManager manager = new WorkspaceSessionManager(debugger,
                path -> new SplitEditorDocument(path, "zeile eins\nzeile zwei\n"));
        SplitEditorDocument kapitel = new SplitEditorDocument("kapitel3.vjava", "abc\ndef\n");
        manager.editors().open(kapitel, false).pane().setCursor(5);
        SplitEditorManager.Tab second = manager.editors().open(new SplitEditorDocument("b.vjava", "x"), false);
        manager.editors().split(second.id(), SplitNode.Orientation.HORIZONTAL);
        debugger.addBreakpoint("wald", 2);
        debugger.addBreakpoint("wald", 4, "gold > 3", null);
        manager.watches().add("gold");
        manager.setTimelineZoom(2.5);
        WorkspaceSessionManager.Session debug = manager.save("Kapitel-3-Debug");

        debugger.clearBreakpoints();
        manager.watches().clear();
        manager.setTimelineZoom(1.0);
        manager.save("UI-Polish");
        assertTrue(manager.switchTo("UI-Polish"));
        assertTrue(debugger.getBreakpoints().isEmpty());
        Path file = dir.resolve("sessions.json");
        manager.write(file);
        manager.read(file);
        assertTrue(manager.switchTo("Kapitel-3-Debug"));
        WorkspaceSessionManager.Session restored = manager.save("check");
        assertEquals(debug.groups(), restored.groups());
        assertEquals(java.util.Set.copyOf(debug.breakpoints()), java.util.Set.copyOf(restored.breakpoints()));
        assertEquals(List.of("gold"), manager.watches());
        assertEquals(2.5, manager.timelineZoom());
    }

    @Test
    void rotatingWithGizmoWritesExactAngleToAstNode() {
        String source = "transform drehen:\n    xpos 100 rotate 10.0\n    linear 1.0 rotate 90\n";
        SplitEditorDocument document = new SplitEditorDocument("t.vjava", source);
        TransformGizmo gizmo = new TransformGizmo();
        gizmo.layout(new Rect2f(0, 0, 800, 600));
        gizmo.attach(new Transform2D().setXpos(400).setYpos(300).setRotate(10.0f), 100, 100, document, 1);
        Rect2f grip = gizmo.handleAt(TransformGizmo.Handle.ROTATE);
        assertTrue(gizmo.dispatchMouseDown(grip.x(), grip.y(), LEFT));
        gizmo.dispatchMouseMove(470, 330);
        gizmo.dispatchMouseUp(470, 330, LEFT);
        float angle = gizmo.pose().getRotate();
        VJavaAst.TransformDef def = VJavaParser.parse(Path.of("t.vjava"), document.table().text())
                .transforms().get(0);
        String written = def.steps().stream().map(s -> s.properties().get("rotate"))
                .filter(java.util.Objects::nonNull).findFirst().orElseThrow();
        assertEquals(angle, Float.parseFloat(written));
        assertTrue(angle > 90.0f, "Winkel " + angle);
        assertTrue(document.table().text().contains("linear 1.0 rotate 90"));
    }

    @Test
    void extractLabelMovesTenLinesAndCallsIt() {
        String body = IntStream.range(0, 10).mapToObj(i -> "    \"Satz " + i + "\"\n").reduce("", String::concat);
        SplitEditorDocument document = new SplitEditorDocument("s.vjava",
                "label start:\n" + body + "    return\n");
        FloatingActionToolbar toolbar = new FloatingActionToolbar();
        toolbar.setLabelName("auszug");
        toolbar.showForCode(document, 1, 10, new Rect2f(100, 200, 300, 180));
        assertTrue(toolbar.isVisible());
        UiNode extract = toolbar.getChildren().get(1);
        Rect2f b = extract.getBounds();
        toolbar.dispatchMouseDown(b.x() + 2, b.y() + 2, LEFT);
        toolbar.dispatchMouseUp(b.x() + 2, b.y() + 2, LEFT);
        String text = document.table().text();
        assertTrue(text.startsWith("label start:\n    call auszug\n    return\n"), text);
        assertTrue(text.contains("label auszug:\n    \"Satz 0\""), text);
        assertTrue(text.contains("    \"Satz 9\"\n    return\n"), text);
        assertEquals(2, VJavaParser.parse(Path.of("s.vjava"), text).labels().size());
        assertFalse(FloatingActionToolbar.extractLabel(document, 1, 1, "start"));
        FloatingActionToolbar.wrapInIf(document, 1, 1, "True");
        assertTrue(document.table().text().contains("    if True:\n        call auszug\n"));
    }

    @Test
    void outlineMarksEnclosingSymbolAfterOneFrame() {
        String text = "define e = Character(\"Eva\")\nlabel start:\n    menu:\n        \"ja\":\n"
                + "            \"ok\"\nscreen hud:\n    text \"x\"\ntransform t:\n    xpos 1\n@->{\n  int a;\n}<<\n";
        SplitEditorPane pane = new SplitEditorPane(new SplitEditorDocument("o.vjava", text));
        ScriptOutlinePanel outline = new ScriptOutlinePanel(pane);
        pane.setCursor(text.indexOf("\"ok\""));
        outline.update(1.0 / 60);
        assertEquals("menu", outline.current().kind());
        pane.setCursor(text.indexOf("int a"));
        outline.update(1.0 / 60);
        assertEquals("java", outline.current().kind());
        outline.setFilter("menu");
        assertEquals(List.of("label", "menu"),
                outline.visibleSymbols().stream().map(ScriptOutlinePanel.Symbol::kind).toList());
        outline.setFilter("");
        assertEquals(6, outline.visibleSymbols().size());
    }

    @Test
    void releasingCtrlActivatesSelectionWithFocus() {
        QuickSwitchOverlay overlay = new QuickSwitchOverlay();
        VBox a = new VBox();
        VBox b = new VBox();
        List<String> activated = new ArrayList<>();
        overlay.register("a", "A", a, () -> activated.add("a"));
        overlay.register("b", "B", b, () -> activated.add("b"));
        a.setFocusable(true).setFocused(true);
        overlay.dispatchKeyPressed(GLFW.GLFW_KEY_TAB, GLFW.GLFW_MOD_CONTROL);
        assertEquals("b", overlay.selection());
        assertTrue(activated.isEmpty());
        overlay.keyReleased(GLFW.GLFW_KEY_LEFT_CONTROL);
        assertEquals(List.of("b"), activated);
        assertTrue(b.isFocused());
        assertFalse(a.isFocused());
        assertFalse(overlay.isVisible());
        overlay.dispatchKeyPressed(GLFW.GLFW_KEY_TAB, GLFW.GLFW_MOD_CONTROL);
        overlay.setKeyState(key -> false);
        overlay.update(0.016);
        assertEquals(List.of("b", "a"), activated);
    }

    @Test
    void editingPaddingRelayoutsScreenImmediately() {
        VBox root = new VBox();
        VBox child = new VBox();
        child.setPreferredSize(100, 50);
        root.addChild(child);
        Screen screen = new Screen("s");
        screen.setRoot(root);
        WidgetInspector inspector = new WidgetInspector();
        inspector.attach(screen, 800, 600);
        inspector.dispatchMouseDown(700, 500, LEFT);
        assertTrue(inspector.selected() == root);
        float before = child.getBounds().x();
        inspector.setSelectedPadding(30, 20, 0, 0);
        assertEquals(before + 30, child.getBounds().x(), 0.01f);
        inspector.dispatchMouseDown(child.getBounds().x() + 1, child.getBounds().y() + 1, LEFT);
        assertTrue(inspector.selected() == child);
        assertEquals(0.0f, inspector.boxes().margin()[0], 0.01f);
        TextInput field = inspector.paddingField();
        field.setFocused(true);
        field.setText("7");
        field.dispatchKeyPressed(GLFW.GLFW_KEY_ENTER, 0);
        assertEquals(7.0f, child.getPaddingLeft());
    }

    @Test
    void linterBadgeOpensProblemPanelOnTopError() {
        StatusTelemetryBar.ProblemPanel panel = new StatusTelemetryBar.ProblemPanel();
        StatusTelemetryBar bar = new StatusTelemetryBar(panel);
        bar.setProblems(List.of(new StatusTelemetryBar.Problem(false, "a.vjava", 1, "w"),
                new StatusTelemetryBar.Problem(true, "b.vjava", 9, "e2"),
                new StatusTelemetryBar.Problem(true, "b.vjava", 3, "e1")));
        bar.setGit("main", List.of("a.vjava"));
        bar.setPerformance(60, 64 << 20);
        bar.setHotSwap("ok");
        bar.setIndexing(1, 2);
        bar.layout(new Rect2f(0, 700, 1200, 26));
        Rect2f b = bar.getChildren().get(StatusTelemetryBar.Badge.LINTER.ordinal()).getBounds();
        bar.dispatchMouseDown(b.x() + 2, b.y() + 2, LEFT);
        bar.dispatchMouseUp(b.x() + 2, b.y() + 2, LEFT);
        assertTrue(panel.isVisible() && panel.isFocused());
        assertEquals("e1", panel.selected().message());
        assertEquals(3, bar.popupLines().size());
    }

    @Test
    void zenModeRestoresDockingExactly() {
        DockLayoutEngine dock = new DockLayoutEngine(new TabWellNode("main",
                new ArrayList<>(List.of("editor", "outline")), 1));
        dock.dock("assets", "main", DockLayoutEngine.DockSide.LEFT, 0.23);
        DockWorkspace workspace = new DockWorkspace(dock);
        for (String id : List.of("editor", "outline", "assets")) {
            workspace.register(id, id, new VBox());
        }
        workspace.layout(new Rect2f(0, 0, 1200, 800));
        String before = workspace.dock().toJson();
        ZenMode zen = new ZenMode(workspace, "editor");
        assertTrue(zen.handleKey(GLFW.GLFW_KEY_F11));
        assertTrue(workspace.dock().wellOf("assets").isEmpty());
        zen.handleKey(GLFW.GLFW_KEY_F11);
        assertEquals(before, workspace.dock().toJson());

        SplitEditorPane pane = new SplitEditorPane(new SplitEditorDocument("z", "a\nb\n\nc\n"));
        ZenMode.TypewriterView view = new ZenMode.TypewriterView(pane);
        view.layout(new Rect2f(0, 0, 800, 618));
        pane.setCursor(2);
        assertEquals(300.0f, view.lineTop(1), 0.01f);
        assertEquals(1.0f, view.lineAlpha(0));
        assertTrue(view.lineAlpha(3) < 1.0f);
    }

    @Test
    void bulkTagOnThirtyFiveAssetsIsOneUndoStep() {
        CommandStack stack = new CommandStack();
        AssetBulkInspector inspector = new AssetBulkInspector(stack);
        List<String> assets = IntStream.range(0, 35).mapToObj(i -> "tex" + i + ".png").toList();
        inspector.select(assets);
        inspector.addTag("chapter:2");
        assertEquals(1, stack.undoSize());
        assertTrue(assets.stream().allMatch(a -> inspector.settingsOf(a).tags().contains("chapter:2")));
        inspector.setCompression("astc");
        inspector.setBudget(1024);
        assertEquals(3, stack.undoSize());
        stack.undo();
        stack.undo();
        stack.undo();
        assertTrue(assets.stream().allMatch(a -> inspector.settingsOf(a).tags().isEmpty()));
    }

    @Test
    @Timeout(value = 30, unit = TimeUnit.SECONDS)
    void followerViewportTracksPartner() throws IOException {
        InetAddress local = InetAddress.getLoopbackAddress();
        String text = "zeile\n".repeat(200);
        SplitEditorManager mine = new SplitEditorManager();
        try (CollaborationPresence.Relay relay = new CollaborationPresence.Relay(local, 0, "geheim");
             CollaborationPresence me = new CollaborationPresence(local, relay.port(), "geheim", mine,
                     path -> new SplitEditorDocument(path, text));
             CollaborationPresence partner = new CollaborationPresence(local, relay.port(), "geheim",
                     new SplitEditorManager(), path -> new SplitEditorDocument(path, text))) {
            me.follow("Mia");
            for (String file : List.of("a.vjava", "b.vjava")) {
                long start = System.nanoTime();
                partner.publish(new CollaborationPresence.Presence("Mia", "#ff8800", file, 600, 606, "wald"));
                while (mine.activeTab(mine.activeGroup()).map(t -> !t.pane().document().path().equals(file))
                        .orElse(true) && System.nanoTime() - start < 5_000_000_000L) {
                    me.pump();
                    Thread.onSpinWait();
                }
                long nanos = System.nanoTime() - start;
                SplitEditorPane pane = mine.activeTab(mine.activeGroup()).orElseThrow().pane();
                assertEquals(file, pane.document().path());
                assertEquals(600, pane.cursor());
                assertTrue(pane.scrollY() > 0);
                int cores = Runtime.getRuntime().availableProcessors();
                double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
                if (cores >= 8 && load >= 0 && load < cores * 0.75) {
                    assertTrue(nanos < 100_000_000L, nanos + " ns");
                }
            }
            assertThrows(IOException.class, () -> new CollaborationPresence(local, relay.port(), "falsch",
                    new SplitEditorManager(), path -> null));
        }
    }
}
