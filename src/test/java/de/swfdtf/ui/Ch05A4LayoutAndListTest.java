package de.swfdtf.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;
import de.swfdtf.state.CodexGlossaryManager;
import de.swfdtf.state.PersistentState;
import de.swfdtf.state.PreferencesState;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Kapitel 5, A4: Breadcrumb, Baseline, Leselineal, Gruppenliste, Fadenkreuz, Musik-Badge, Bewegungsmatrix. */
class Ch05A4LayoutAndListTest {

    @Test
    void firstAndLastBreadcrumbSegmentStayReadableDownToMinimumWidth() {
        List<Integer> selected = new ArrayList<>();
        BreadcrumbBarWidget bar = new BreadcrumbBarWidget(selected::add);
        bar.setSegments(List.of("Projekt", "assets", "codex", "kapitel-eins", "orte", "Spiegelsaal"));
        bar.layout(new Rect2f(0, 0, 2000, 24));
        assertEquals(6, bar.items().size());
        float full = bar.items().get(5).bounds().right();
        for (float w = full; w >= bar.minimumWidth(); w -= 1.0f) {
            bar.layout(new Rect2f(0, 0, w, 24));
            List<BreadcrumbBarWidget.Item> items = bar.items();
            assertEquals("Projekt", items.get(0).text(), "Breite " + w);
            assertEquals("Spiegelsaal", items.get(items.size() - 1).text(), "Breite " + w);
            assertTrue(items.get(items.size() - 1).bounds().right() <= w + 0.01f, "Breite " + w);
        }
        bar.layout(new Rect2f(0, 0, bar.minimumWidth(), 24));
        assertEquals(List.of(1, 2, 3, 4), bar.hiddenSegments());
        Rect2f dots = bar.items().get(1).bounds();
        assertEquals("...", bar.items().get(1).text());
        assertTrue(bar.dispatchMouseDown(dots.x() + 1, dots.y() + 1, GLFW.GLFW_MOUSE_BUTTON_LEFT));
        assertTrue(bar.isOpen());
        Rect2f entry = bar.menuBounds(1);
        bar.dispatchMouseDown(entry.x() + 1, entry.y() + 1, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        assertEquals(List.of(2), selected);
    }

    @Test
    void smallBadgeAndLargeHeadingShareOneBaseline() {
        TextWidget heading = new TextWidget("Kapitel");
        heading.setFontSize(22.0f);
        TextWidget badge = new TextWidget("NEU");
        badge.setFontSize(14.0f);
        Frame framed = new Frame();
        TextWidget inner = new TextWidget("F5");
        inner.setFontSize(14.0f);
        framed.setPadding(4.0f);
        framed.addChild(inner);
        framed.setPreferredSize(30.0f, 22.0f);
        TextButton key = new TextButton("Tab", () -> { });
        key.setPreferredSize(60.0f, 30.0f);
        Frame icon = new Frame();
        icon.setPreferredSize(12.0f, 12.0f);
        BaselineRowAligner row = new BaselineRowAligner();
        for (UiNode node : List.of(heading, badge, framed, key, icon)) {
            row.addChild(node);
        }
        row.layout(new Rect2f(0, 0, 800, 60));
        float line = heading.getBounds().y() + heading.getLayout().getLines().get(0).baselineY();
        assertEquals(line, badge.getBounds().y() + badge.getLayout().getLines().get(0).baselineY(), 0.01f);
        for (UiNode node : row.getChildren()) {
            assertEquals(line, node.getBounds().y() + BaselineRowAligner.baselineOf(node), 0.01f);
        }
        assertEquals(line, icon.getBounds().bottom(), 0.01f);
        Vec2f size = row.measure(800, 600);
        assertTrue(size.y() >= icon.getBounds().bottom() && size.y() >= key.getBounds().bottom());
    }

    @Test
    void rulerCentersOnActiveDialogueLineBaseline() {
        TextWidget text = new TextWidget("Erste Zeile\nZweite Zeile\nDritte Zeile");
        text.setFontSize(28.0f).setTypewriterCps(10.0f);
        text.layout(new Rect2f(100, 500, 900, 200));
        ReadingRulerOverlay ruler = new ReadingRulerOverlay(36.0f);
        ruler.setVisible(true);
        ruler.layout(1920, 1080);
        ruler.follow(text);
        List<Float> centres = new ArrayList<>();
        for (int frame = 0; frame < 60; frame++) {
            text.update(0.1);
            ruler.update(0.1);
            float centre = ruler.band().y() + ruler.band().height() * 0.5f;
            if (centres.isEmpty() || Math.abs(centres.get(centres.size() - 1) - centre) > 0.01f) {
                centres.add(centre);
            }
        }
        List<Float> baselines = text.getLayout().getLines().stream()
                .map(l -> text.getContentBounds().y() + l.baselineY()).toList();
        assertEquals(3, baselines.size());
        assertEquals(baselines.size(), centres.size());
        for (int i = 0; i < 3; i++) {
            assertEquals(baselines.get(i), centres.get(i), 0.01f);
        }
    }

    @Test
    void rulerFollowsCodexLineSelection(@TempDir Path dir) {
        PersistentState persistent = new PersistentState();
        persistent.bindSavesDir(dir);
        CodexGlossaryManager codex = new CodexGlossaryManager(persistent);
        codex.register(new CodexGlossaryManager.CodexEntry("e", "Spiegel", "Lore", "Kurz", "Eins\nZwei\nDrei"));
        codex.unlock("e");
        ScreenManager screens = new ScreenManager();
        CodexScreen screen = new CodexScreen(codex, screens);
        screen.onShow();
        screen.openEntry("e");
        TextWidget body = screen.getDetailBodyWidget();
        ReadingRulerOverlay ruler = new ReadingRulerOverlay(30.0f);
        ruler.setVisible(true);
        ruler.layout(1920, 1080);
        ruler.follow(body);
        for (int line = 0; line < 3; line++) {
            ruler.setActiveLine(line);
            assertEquals(body.getContentBounds().y() + body.getLayout().getLines().get(line).baselineY(),
                    ruler.band().y() + 15.0f, 0.01f);
        }
        assertTrue(ruler.triggerKeyBindings(GLFW.GLFW_KEY_UP, GLFW.GLFW_MOD_ALT));
        assertEquals(body.getContentBounds().y() + body.getLayout().getLines().get(1).baselineY(),
                ruler.band().y() + 15.0f, 0.01f);
    }

    @Test
    void collapsingFiveHundredEntriesIsOneFenwickUpdate() {
        List<String> many = java.util.stream.IntStream.range(0, 500).mapToObj(i -> "Eintrag " + i).toList();
        GroupedVirtualListView list = new GroupedVirtualListView(List.of(
                new GroupedVirtualListView.Group("Tränke", many),
                new GroupedVirtualListView.Group("Waffen", List.of("Schwert", "Bogen")),
                new GroupedVirtualListView.Group("Karten", many)), 30.0f, 20.0f);
        list.layout(new Rect2f(0, 0, 300, 200));
        assertEquals(90.0 + 1002 * 20.0, list.contentHeight());
        list.setScrollY(5000);
        assertEquals(new GroupedVirtualListView.Row(0, -1, 0.0f, 30.0f), list.stickyHeader());
        assertTrue(list.visibleRows().size() <= 12);
        list.setCollapsed(0, true);
        assertEquals(1, list.outerUpdates());
        assertEquals(90.0 + 502 * 20.0, list.contentHeight());
        assertTrue(list.getScrollY() <= list.contentHeight() - 200);
        list.setScrollY(20);
        assertEquals(new GroupedVirtualListView.Row(0, -1, -20.0f, 30.0f), list.stickyHeader());
        list.setScrollY(40);
        assertEquals(new GroupedVirtualListView.Row(1, -1, 0.0f, 30.0f), list.stickyHeader());
        list.setScrollY(0);
        assertTrue(list.dispatchMouseDown(10, 5, GLFW.GLFW_MOUSE_BUTTON_LEFT));
        assertFalse(list.isCollapsed(0));
        assertEquals(90.0 + 1002 * 20.0, list.contentHeight());
    }

    @Test
    void reticleSpreadInterpolatesSmoothlyAndFrameRateIndependently() {
        DynamicReticleWidget coarse = new DynamicReticleWidget();
        DynamicReticleWidget fine = new DynamicReticleWidget();
        coarse.layout(new Rect2f(0, 0, 100, 100));
        for (DynamicReticleWidget w : List.of(coarse, fine)) {
            w.setMovementSpeed(1.0f);
        }
        float before = fine.spread();
        for (int i = 0; i < 60; i++) {
            fine.update(1.0 / 600.0);
            assertTrue(fine.spread() >= before && fine.spread() - before < 0.6f);
            before = fine.spread();
        }
        coarse.update(0.1);
        assertEquals(coarse.spread(), fine.spread(), 0.01f);
        coarse.setInteractionFocus(true);
        float walking = coarse.spread();
        coarse.update(1.0 / 60.0);
        assertTrue(coarse.spread() < walking && coarse.spread() > coarse.targetSpread());
        assertEquals(4, coarse.lines().size());
    }

    @Test
    void duplicateTrackReportsWithinThreeSecondsAreDebounced() {
        MusicMoodCaptionBadge badge = new MusicMoodCaptionBadge();
        badge.layout(new Rect2f(0, 0, 1920, 1080));
        assertTrue(badge.report("strings", "Bedrohliche Streicher setzen ein"));
        badge.update(2.99);
        assertFalse(badge.report("strings", "Bedrohliche Streicher setzen ein"));
        badge.update(0.02);
        assertTrue(badge.report("strings", "Bedrohliche Streicher setzen ein"));
        assertEquals(2, badge.acceptedCount());
        assertTrue(badge.badgeBounds().y() < 100);
        badge.setEdge(MusicMoodCaptionBadge.Edge.BOTTOM);
        assertTrue(badge.badgeBounds().bottom() > 1000);
        assertTrue(badge.report("piano", "Leises Klavier"));
        assertTrue(badge.report("strings", "Streicher"));
        assertEquals("Streicher", badge.caption());
    }

    @Test
    void disablingSpringOvershootClampsRunningAndLaterSpringsToCriticalDamping() {
        PreferencesState prefs = new PreferencesState();
        MotionSensitivityMatrix matrix = new MotionSensitivityMatrix(prefs);
        SpringTransitionEngine.SpringParams bouncy = new SpringTransitionEngine.SpringParams(170.0, 5.0, 1.0);
        SpringTransitionEngine.Spring probe = new SpringTransitionEngine.Spring(bouncy, 0.0);
        assertTrue(probe.dampingRatio() < 1.0);
        probe.setOvershootAllowed(false);
        assertTrue(probe.dampingRatio() >= 1.0 - 1.0e-12);
        probe.setTarget(1.0);
        for (int i = 0; i < 4000; i++) {
            probe.step(SpringTransitionEngine.SUBSTEP_SECONDS);
            assertTrue(probe.value() <= 1.0 + 1.0e-9);
        }

        ScreenManager screens = new ScreenManager();
        screens.setMotionMatrix(matrix);
        double running = peak(screens, bouncy, () -> matrix.setAllowed(
                MotionSensitivityMatrix.Effect.SPRING_OVERSHOOT, false), "running");
        assertTrue(running <= 1.0, "Peak " + running);
        double later = peak(screens, bouncy, () -> { }, "later");
        assertTrue(later <= 1.0, "Peak " + later);
        matrix.setAllowed(MotionSensitivityMatrix.Effect.SPRING_OVERSHOOT, true);
        assertTrue(peak(screens, bouncy, () -> { }, "allowed") > 0.99);
        assertTrue(matrix.isAllowed(MotionSensitivityMatrix.Effect.UI_PARALLAX));
        prefs.setReduceMotion(true);
        assertFalse(matrix.isAllowed(MotionSensitivityMatrix.Effect.UI_PARALLAX));
        prefs.setReduceMotion(false);
        matrix.setAllowed(MotionSensitivityMatrix.Effect.STAGE_SHAKE, false);
        prefs.resetToDefaults();
        assertTrue(matrix.isAllowed(MotionSensitivityMatrix.Effect.STAGE_SHAKE));
    }

    /** Höchste Deckkraft einer Feder von 0.2 nach 0.6 (normiert auf das Ziel). */
    private static double peak(ScreenManager screens, SpringTransitionEngine.SpringParams params, Runnable midway,
            String name) {
        Screen screen = new Screen(name, 10, false);
        Frame node = new Frame();
        screen.setRoot(node);
        screens.showScreen(screen);
        SpringTransitionEngine engine = screen.getSpringTransitions();
        SpringTransitionEngine.TransitionSpec spec = new SpringTransitionEngine.TransitionSpec(params)
                .set(SpringTransitionEngine.VisualState.NORMAL, "alpha", 0.2)
                .set(SpringTransitionEngine.VisualState.FOCUSED, "alpha", 0.6);
        engine.bind(node, spec);
        screens.update(0.016, null);
        node.setFocused(true);
        screens.update(0.016, null);
        midway.run();
        double max = 0.0;
        for (int i = 0; i < 240; i++) {
            screens.update(0.016, null);
            max = Math.max(max, engine.value(node, "alpha"));
        }
        screens.hideScreenImmediate(name);
        return max / 0.6;
    }
}
