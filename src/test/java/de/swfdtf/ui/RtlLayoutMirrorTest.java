package de.swfdtf.ui;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.InputManager;
import de.swfdtf.core.ProjectDescriptor;
import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.parser.VJavaAst;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #2634}: Umschalten auf {@code ar_SA} spiegelt alle Widgets von {@code MainMenuScreen} und
 * {@code ChoiceMenuScreen} pixelgenau am Elternmittelpunkt.
 */
class RtlLayoutMirrorTest {

    private static final float EPS = 0.0005f;
    private static final String SCRIPT = """
            label start:
                menu "Pick a path":
                    "Alpha" -> jump done
                    "Beta" -> jump done
                    "Gamma" -> jump done
            label done:
                return
            """;

    private static ScriptSession session(Path dir) throws Exception {
        Files.writeString(dir.resolve("main.vjava"), SCRIPT);
        ProjectDescriptor desc = new ProjectDescriptor("RTL", "1.0.0", "t", "2D", 1920, 1080, "start", "deutsch",
                "ADV", "Kagayaki", "");
        ProjectDescriptor.save(dir, desc);
        VJavaAst.ProjectAst project = ProjectScanner.scan(dir);
        EngineAPI api = new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build());
        api.setProjectDescriptor(desc);
        return new ScriptSession(project, api);
    }

    private static List<UiNode> flatten(UiNode root) {
        List<UiNode> out = new ArrayList<>();
        collect(root, out);
        return out;
    }

    private static void collect(UiNode node, List<UiNode> out) {
        out.add(node);
        for (UiNode child : node.getChildren()) {
            if (child.isVisible()) {
                collect(child, out);
            }
        }
    }

    private static Map<UiNode, Rect2f> snapshot(Screen screen) {
        Map<UiNode, Rect2f> map = new IdentityHashMap<>();
        for (UiNode n : flatten(screen.getRoot())) {
            map.put(n, n.getBounds());
        }
        return map;
    }

    /** Prüft jede Eltern-Kind-Beziehung gegen die unabhängig berechnete Spiegelformel. */
    private static int assertMirroredAtParentCenter(Screen screen, Map<UiNode, Rect2f> ltr) {
        int checked = 0;
        for (UiNode parent : flatten(screen.getRoot())) {
            Rect2f pl = ltr.get(parent);
            Rect2f pr = parent.getBounds();
            for (UiNode child : parent.getChildren()) {
                if (!child.isVisible()) {
                    continue;
                }
                Rect2f cl = ltr.get(child);
                Rect2f cr = child.getBounds();
                float offsetLtr = cl.x() - pl.x();
                float expectedX = pr.x() + (pl.width() - offsetLtr - cl.width());
                assertEquals(expectedX, cr.x(), EPS, "X von " + child.getClass().getSimpleName());
                assertEquals(cl.width(), cr.width(), EPS);
                assertEquals(cl.y(), cr.y(), EPS);
                assertEquals(cl.height(), cr.height(), EPS);
                assertTrue(child.isMirrored());
                checked++;
            }
        }
        return checked;
    }

    @Test
    void arSaMirrorsEveryWidgetOfMainMenuAndChoiceMenuAtParentCenter(@TempDir Path dir) throws Exception {
        ScriptSession session = session(dir);
        ScreenManager sm = new ScreenManager();
        MainMenuScreen mainMenu = new MainMenuScreen(session, sm);
        ChoiceMenuScreen choice = new ChoiceMenuScreen(session);
        session.start("start");
        assertEquals(ScriptRuntime.Status.WAITING_MENU, session.getRuntime().getStatus());
        sm.showScreen(mainMenu);
        sm.showScreen(choice);
        sm.update(0.016, new InputManager());
        Map<UiNode, Rect2f> mainLtr = snapshot(mainMenu);
        Map<UiNode, Rect2f> choiceLtr = snapshot(choice);
        assertEquals(3, choice.getOptionButtons().size());
        assertFalse(mainMenu.getRoot().isMirrored());

        sm.setLayoutLanguage("ar_SA");
        sm.update(0.016, new InputManager());

        assertEquals(UiLayoutDirection.RTL, mainMenu.getLayoutDirection());
        int mainChecked = assertMirroredAtParentCenter(mainMenu, mainLtr);
        int choiceChecked = assertMirroredAtParentCenter(choice, choiceLtr);
        assertTrue(mainChecked >= 14, "MainMenu-Widgets geprüft: " + mainChecked);
        assertTrue(choiceChecked >= 6, "ChoiceMenu-Widgets geprüft: " + choiceChecked);

        // Konkret: Menüspalte lag links (x = 120), liegt jetzt am rechten Bildschirmrand.
        UiNode menuPanel = mainMenu.getStartButton().getParent().getParent();
        assertEquals(1920.0f - 120.0f - 380.0f, menuPanel.getBounds().x(), EPS);

        // Zweiter Lauf ändert nichts (Layout rechnet LTR neu, Spiegeln wird je Lauf einmal angewendet).
        Map<UiNode, Rect2f> once = snapshot(mainMenu);
        sm.update(0.016, new InputManager());
        for (Map.Entry<UiNode, Rect2f> e : snapshot(mainMenu).entrySet()) {
            assertEquals(once.get(e.getKey()), e.getValue());
        }

        // Zurück auf LTR stellt alle Rechtecke wieder her.
        sm.setLayoutLanguage("de_DE");
        sm.update(0.016, new InputManager());
        for (Map.Entry<UiNode, Rect2f> e : snapshot(mainMenu).entrySet()) {
            assertEquals(mainLtr.get(e.getKey()), e.getValue());
            assertFalse(e.getKey().isMirrored());
        }
    }

    @Test
    void hboxReversesOrderGridReversesColumnsAndAnchorsSwapSides() {
        HBox row = new HBox();
        row.setSpacing(10.0f);
        TextButton a = new TextButton("A", null);
        TextButton b = new TextButton("B", null);
        TextButton c = new TextButton("C", null);
        for (TextButton t : List.of(a, b, c)) {
            t.setPreferredSize(100.0f, 40.0f);
            row.addChild(t);
        }
        Fixed wrap = new Fixed();
        wrap.addChildAt(row, 0.0f, 0.0f, 400.0f, 40.0f);
        Screen s = new Screen("rtl_hbox");
        s.setRoot(wrap);
        s.layout(400.0f, 200.0f);
        assertTrue(a.getBounds().x() < b.getBounds().x() && b.getBounds().x() < c.getBounds().x());
        s.setLayoutDirection(UiLayoutDirection.RTL);
        s.layout(400.0f, 200.0f);
        assertTrue(a.getBounds().x() > b.getBounds().x() && b.getBounds().x() > c.getBounds().x());
        assertEquals(400.0f - 100.0f, a.getBounds().x(), EPS);
        assertEquals(400.0f - 320.0f, c.getBounds().x(), EPS);

        Grid grid = new Grid(3, 1);
        TextButton g0 = new TextButton("0", null);
        TextButton g1 = new TextButton("1", null);
        TextButton g2 = new TextButton("2", null);
        grid.addChild(g0);
        grid.addChild(g1);
        grid.addChild(g2);
        Screen gs = new Screen("rtl_grid");
        gs.setRoot(grid);
        gs.layout(900.0f, 100.0f);
        assertTrue(g0.getBounds().x() < g2.getBounds().x());
        gs.setLayoutDirection(UiLayoutDirection.RTL);
        gs.layout(900.0f, 100.0f);
        assertTrue(g0.getBounds().x() > g2.getBounds().x());

        AnchorLayout anchors = new AnchorLayout();
        UiNode left = new TextButton("L", null);
        left.setPreferredSize(120.0f, 40.0f);
        anchors.add(left, new AnchorConstraints()
                .toParent(AnchorConstraints.Edge.LEFT, AnchorConstraints.Edge.LEFT,
                        AnchorConstraints.Offset.dp(10.0f))
                .toParent(AnchorConstraints.Edge.TOP, AnchorConstraints.Edge.TOP,
                        AnchorConstraints.Offset.dp(10.0f)));
        anchors.setSafeZone(AnchorConstraints.Offset.dp(50.0f), AnchorConstraints.Offset.ZERO,
                AnchorConstraints.Offset.dp(20.0f), AnchorConstraints.Offset.ZERO);
        Screen as = new Screen("rtl_anchor");
        as.setRoot(anchors);
        as.layout(1000.0f, 500.0f);
        assertEquals(60.0f, left.getBounds().x(), EPS);
        as.setLayoutDirection(UiLayoutDirection.RTL);
        as.layout(1000.0f, 500.0f);
        // LEFT -> RIGHT: rechter Rand = rechter Rand der Safe-Zone (980) - 10 Offset.
        assertEquals(970.0f, left.getBounds().right(), EPS);
    }

    @Test
    void progressBarRunsFromRightAndScrollbarMovesLeftAndArrowsFlip() {
        Bar bar = new Bar(25.0f, 100.0f);
        Fixed wrap = new Fixed();
        wrap.addChildAt(bar, 100.0f, 10.0f, 400.0f, 24.0f);
        Screen s = new Screen("rtl_bar");
        s.setRoot(wrap);
        s.layout(600.0f, 100.0f);
        assertEquals(100.0f, bar.getFillBounds().x(), EPS);
        assertEquals(100.0f, bar.getFillBounds().width(), EPS);
        s.setLayoutDirection(UiLayoutDirection.RTL);
        s.layout(600.0f, 100.0f);
        // Balken liegt gespiegelt bei x=100 (symmetrisch in 600 px), Füllung endet am rechten Balkenrand.
        assertEquals(bar.getBounds().right(), bar.getFillBounds().right(), EPS);
        assertEquals(100.0f, bar.getFillBounds().width(), EPS);

        Viewport viewport = new Viewport();
        Fixed vw = new Fixed();
        vw.addChildAt(viewport, 0.0f, 0.0f, 300.0f, 200.0f);
        Screen vs = new Screen("rtl_viewport");
        vs.setRoot(vw);
        vs.layout(300.0f, 200.0f);
        Rect2f ltrTrack = viewport.scrollbarTrackBounds();
        assertTrue(ltrTrack.x() > 200.0f);
        vs.setLayoutDirection(UiLayoutDirection.RTL);
        vs.layout(300.0f, 200.0f);
        Rect2f rtlTrack = viewport.scrollbarTrackBounds();
        assertTrue(rtlTrack.x() < 20.0f, "Scrollbar links: " + rtlTrack);

        assertEquals(">", RtlLayoutMirror.mirrorNavigationGlyphs("<"));
        assertEquals("◀", RtlLayoutMirror.mirrorNavigationGlyphs("▶"));
        assertEquals("> >", RtlLayoutMirror.mirrorNavigationGlyphs("< <"));
        assertEquals("Next", RtlLayoutMirror.mirrorNavigationGlyphs("Next"));
        assertEquals(UiLayoutDirection.RTL, UiLayoutDirection.forLanguage("ar_SA"));
        assertEquals(UiLayoutDirection.RTL, UiLayoutDirection.forLanguage("he-IL"));
        assertEquals(UiLayoutDirection.LTR, UiLayoutDirection.forLanguage("deutsch"));
        assertEquals(UiLayoutDirection.LTR, UiLayoutDirection.forLanguage(null));
    }
}
