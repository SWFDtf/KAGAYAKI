package de.swfdtf.ui;

import de.swfdtf.graphics.BiDiRtlTextEngine;
import de.swfdtf.graphics.StyledTextLayout;
import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanzbelege der Kapitel-5-Widgets ({@code #1883}–{@code #1896}). */
class Ch05A3WidgetsTest {

    private static final float W = 1920.0f;
    private static final float H = 1080.0f;

    private static void click(ScreenManager sm, float x, float y, int button) {
        sm.dispatchMouseDown(x, y, button);
        sm.dispatchMouseUp(x, y, button);
    }

    private static void click(ScreenManager sm, UiNode node) {
        Rect2f b = node.getBounds();
        click(sm, b.x() + b.width() / 2.0f, b.y() + b.height() / 2.0f, 0);
    }

    private static void frames(ScreenManager sm, int count) {
        for (int i = 0; i < count; i++) {
            sm.update(1.0 / 60.0, null);
        }
    }

    private static Screen screen(ScreenManager sm, UiNode root) {
        Screen screen = new Screen("test");
        screen.setRoot(root);
        sm.showScreen(screen);
        frames(sm, 1);
        return screen;
    }

    @Test
    void movingTabThreeBeforeZeroKeepsFocusOrderAndContent() {
        ScreenManager sm = new ScreenManager();
        ClosableTabBarWidget bar = new ClosableTabBarWidget();
        List<UiNode> contents = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            contents.add(new TextButton("Inhalt " + i, () -> { }));
            bar.addTab("t" + i, "Tab " + i, contents.get(i));
        }
        Screen screen = screen(sm, bar);
        bar.activate("t3");
        Rect2f from = bar.headerOf("t3").getBounds();
        sm.dispatchMouseDown(from.x() + 10.0f, from.y() + 10.0f, 0);
        bar.dispatchMouseMove(5.0f, from.y() + 10.0f);
        sm.dispatchMouseUp(5.0f, from.y() + 10.0f, 0);
        assertEquals(List.of("t3", "t0", "t1", "t2"), bar.tabIds());
        assertEquals("t3", bar.activeId());
        for (int i = 0; i < 4; i++) {
            assertTrue(bar.contentOf("t" + i) == contents.get(i), "Inhalt folgt der ID");
            assertEquals(i == 3, contents.get(i).isVisible());
        }
        for (String id : bar.tabIds()) {
            sm.cycleFocus(screen, false);
            assertTrue(sm.getFocusedNode() == bar.headerOf(id), "Fokusreihenfolge bei " + id);
        }
        bar.setDirty("t0", true);
        assertEquals("Tab 0 *", bar.labelOf("t0"));
        Rect2f middle = bar.headerOf("t0").getBounds();
        click(sm, middle.x() + 10.0f, middle.y() + 10.0f, GLFW.GLFW_MOUSE_BUTTON_MIDDLE);
        assertEquals(List.of("t3", "t1", "t2"), bar.tabIds());
        for (int i = 4; i < 20; i++) {
            bar.addTab("t" + i, "Tab " + i, new VBox());
        }
        frames(sm, 1);
        assertTrue(bar.hasOverflow());
    }

    @Test
    void savedDockGeometryIsRebuiltIdentically(@TempDir Path dir) {
        DockLayoutManager dock = new DockLayoutManager("editor");
        dock.dock("outline", "editor", DockLayoutManager.Zone.WEST, 0.2);
        dock.dock("inspector", "editor", DockLayoutManager.Zone.EAST, 0.27);
        dock.dock("console", "editor", DockLayoutManager.Zone.SOUTH, 0.31);
        dock.dock("toolbar", "editor", DockLayoutManager.Zone.NORTH, 0.1);
        dock.dockAsTab("assets", "outline");
        Path file = dir.resolve("dock.json");
        dock.save(file);
        DockLayoutManager restored = DockLayoutManager.load(file);
        assertEquals(dock.engine().toJson(), restored.engine().toJson());
        assertEquals(dock.engine().layout(1600, 900), restored.engine().layout(1600, 900));
    }

    @Test
    void backspaceOnEmptyInputRemovesExactlyTheLastChip() {
        ScreenManager sm = new ScreenManager();
        MultiSelectChipField field = new MultiSelectChipField(List.of("Anime", "Drama", "Humor"));
        screen(sm, field);
        field.select("Anime");
        field.select("Drama");
        field.setFocused(true);
        sm.dispatchCharTyped('h');
        sm.dispatchCharTyped('u');
        sm.dispatchKeyPressed(GLFW.GLFW_KEY_ENTER, 0);
        assertEquals(List.of("Anime", "Drama", "Humor"), field.getSelected());
        sm.dispatchCharTyped('x');
        sm.dispatchKeyPressed(GLFW.GLFW_KEY_BACKSPACE, 0);
        assertEquals(3, field.getSelected().size(), "erst wird der Text gelöscht");
        sm.dispatchKeyPressed(GLFW.GLFW_KEY_BACKSPACE, 0);
        assertEquals(List.of("Anime", "Drama"), field.getSelected());
        List<Rect2f> rects = new MultiSelectChipField(List.of("a")).chipAndInputBounds();
        assertEquals(1, rects.size());
        field.setBounds(new Rect2f(0.0f, 0.0f, 130.0f, 200.0f));
        assertTrue(field.chipAndInputBounds().get(1).y() > field.chipAndInputBounds().get(0).y(), "Umbruch");
    }

    @Test
    void pastingHexWithOrWithoutHashNormalizes() {
        for (String input : List.of("#ff8800", "ff8800")) {
            MaskedTextField field = new MaskedTextField(MaskedTextField.HEX_COLOR_MASK).setClipboard(() -> input);
            ScreenManager sm = new ScreenManager();
            screen(sm, field);
            field.setFocused(true);
            sm.dispatchKeyPressed(GLFW.GLFW_KEY_V, GLFW.GLFW_MOD_CONTROL);
            assertEquals("#FF8800", field.getText());
            sm.dispatchKeyPressed(GLFW.GLFW_KEY_V, GLFW.GLFW_MOD_SUPER);
            assertEquals("#FF8800", field.getText());
        }
        MaskedTextField date = new MaskedTextField(MaskedTextField.DATE_MASK);
        "24.12.2026".chars().forEach(c -> date.insert(String.valueOf((char) c)));
        assertEquals("24.12.2026", date.getText());
        date.clear();
        date.insert("2412");
        assertEquals("24.12.", date.getText(), "Trennzeichen folgt automatisch");
    }

    @Test
    void popoverStaysFullyVisibleInAllFourCorners() {
        for (float x : new float[]{0.0f, W - 40.0f}) {
            for (float y : new float[]{0.0f, H - 30.0f}) {
                VBox target = new VBox();
                target.setBounds(new Rect2f(x, y, 40.0f, 30.0f));
                VBox content = new VBox();
                content.setPreferredSize(300.0f, 220.0f);
                AnchoredPopoverOverlay popover = new AnchoredPopoverOverlay("pop", content);
                popover.open(target);
                popover.layout(W, H);
                Rect2f b = content.getBounds();
                assertTrue(b.x() >= 0 && b.y() >= 0 && b.x() + b.width() <= W && b.y() + b.height() <= H, b.toString());
                assertEquals(300.0f, b.width());
                assertEquals(y > 0 ? AnchoredPopoverOverlay.Side.TOP : AnchoredPopoverOverlay.Side.BOTTOM,
                        popover.placement().side());
            }
        }
    }

    @Test
    void fourStackedTooltipsCloseInReverseByEscapeOrLeaving() {
        ScreenManager sm = new ScreenManager();
        NestedInspectTooltip tooltip = new NestedInspectTooltip(Map.of(
                "a", "{a=b}weiter{/a}", "b", "{a=c}weiter{/a}", "c", "{a=d}weiter{/a}", "d", "{a=a}weiter{/a}"));
        sm.registerScreen(tooltip);
        Rect2f source = new Rect2f(200.0f, 100.0f, 80.0f, 20.0f);
        openFour(sm, tooltip, source);
        assertEquals(List.of("a", "b", "c", "d"), tooltip.terms());
        for (int left = 3; left >= 0; left--) {
            sm.dispatchKeyPressed(GLFW.GLFW_KEY_ESCAPE, 0);
            assertEquals(left, tooltip.terms().size());
        }
        openFour(sm, tooltip, source);
        boolean[] alt = {true};
        tooltip.setAltSupplier(() -> alt[0]);
        tooltip.getRoot().dispatchMouseMove(1800.0f, 1000.0f);
        frames(sm, 120);
        assertEquals(4, tooltip.terms().size(), "Alt hält offen");
        alt[0] = false;
        List<Integer> sizes = new ArrayList<>();
        for (int i = 0; i < 120; i++) {
            frames(sm, 1);
            if (sizes.isEmpty() || sizes.get(sizes.size() - 1) != tooltip.terms().size()) {
                sizes.add(tooltip.terms().size());
            }
        }
        assertEquals(List.of(4, 3, 2, 1, 0), sizes);
    }

    private static void openFour(ScreenManager sm, NestedInspectTooltip tooltip, Rect2f source) {
        sm.showScreen(tooltip);
        tooltip.open("a", source);
        for (int level = 0; level < 4; level++) {
            frames(sm, 1);
            var quad = tooltip.textOf(level).getLayout().getGlyphQuads().get(0);
            Rect2f origin = tooltip.textOf(level).getBounds();
            float x = origin.x() + quad.x() + quad.width() / 2.0f;
            float y = origin.y() + quad.y() + quad.height() / 2.0f;
            tooltip.getRoot().dispatchMouseMove(x, y);
            click(sm, x, y, 0);
        }
        // Der vierte Klick öffnet keine fünfte Karte.
        assertEquals(NestedInspectTooltip.MAX_DEPTH, tooltip.terms().size());
    }

    @Test
    void undoRunsExactlyOnceWithinTheWindow() {
        ScreenManager sm = new ScreenManager();
        ActionableSnackbarQueue snackbars = new ActionableSnackbarQueue();
        sm.showScreen(snackbars);
        AtomicInteger undone = new AtomicInteger();
        snackbars.push(new ActionableSnackbarQueue.Snackbar("Gelöscht", "Rückgängig", undone::incrementAndGet, 2.0));
        frames(sm, 1);
        float x = snackbars.actionButton().getBounds().x() + 5.0f;
        float y = snackbars.actionButton().getBounds().y() + 5.0f;
        click(sm, x, y, 0);
        click(sm, x, y, 0);
        snackbars.actionButton().click();
        assertEquals(1, undone.get());
        assertEquals(null, snackbars.active());

        snackbars.push(new ActionableSnackbarQueue.Snackbar("B", "Rückgängig", undone::incrementAndGet, 1.0));
        frames(sm, 1);
        snackbars.getRoot().dispatchMouseMove(snackbars.card().getBounds().x() + 5.0f, y);
        frames(sm, 180);
        assertTrue(snackbars.active() != null, "Hover pausiert");
        snackbars.getRoot().dispatchMouseMove(0.0f, 0.0f);
        frames(sm, 90);
        snackbars.actionButton().click();
        assertEquals(1, undone.get(), "nach Ablauf wirkungslos");

        snackbars.push(new ActionableSnackbarQueue.Snackbar("C", "Rückgängig", undone::incrementAndGet, 9.0));
        frames(sm, 1);
        float cardX = snackbars.card().getBounds().x() + 20.0f;
        sm.dispatchMouseDown(cardX, y, 0);
        snackbars.getRoot().dispatchMouseMove(cardX + 300.0f, y);
        frames(sm, 1);
        sm.dispatchMouseUp(cardX + 300.0f, y, 0);
        frames(sm, 120);
        assertEquals(null, snackbars.active(), "weggewischt");
        assertEquals(1, undone.get());
    }

    @Test
    void loadedContentCausesNoLayoutShift() {
        ScreenManager sm = new ScreenManager();
        VBox page = new VBox();
        SkeletonShimmerNode skeleton = new SkeletonShimmerNode(3, 40.0f);
        TextButton below = new TextButton("darunter", () -> { });
        below.setPreferredHeight(30.0f);
        page.addChild(skeleton);
        page.addChild(below);
        screen(sm, page);
        frames(sm, 10);
        Rect2f before = below.getBounds();
        float height = skeleton.getBounds().height();
        assertTrue(skeleton.shimmerPhase() > 0.0f);
        skeleton.setReduceMotion(true);
        assertEquals(0.0f, skeleton.shimmerPhase());
        for (int rows : new int[]{3, 2}) {
            List<UiNode> content = new ArrayList<>();
            for (int i = 0; i < rows; i++) {
                content.add(new TextWidget("Zeile " + i));
            }
            skeleton.load(content);
            frames(sm, 1);
            assertEquals(120.0f, height);
            assertEquals(height, skeleton.getBounds().height());
            assertEquals(before, below.getBounds());
            assertEquals(40.0f, content.get(1).getBounds().height());
        }
    }

    @Test
    void enterExpandsSectionAndFocusPathsStayReachable() {
        ScreenManager sm = new ScreenManager();
        AccordionGroupWidget accordion = new AccordionGroupWidget(true);
        TextButton first = new TextButton("eins", () -> { });
        TextButton second = new TextButton("zwei", () -> { });
        first.setPreferredHeight(50.0f);
        second.setPreferredHeight(50.0f);
        accordion.addSection("A", first);
        accordion.addSection("B", second);
        VBox page = new VBox();
        TextButton after = new TextButton("danach", () -> { });
        after.setPreferredHeight(30.0f);
        page.addChild(accordion);
        page.addChild(after);
        Screen screen = screen(sm, page);
        assertFocusOrder(sm, screen, accordion.header(0), accordion.header(1), after);
        sm.cycleFocus(screen, false);
        assertTrue(sm.getFocusedNode() == accordion.header(0));
        sm.dispatchKeyPressed(GLFW.GLFW_KEY_ENTER, 0);
        assertTrue(accordion.isExpanded(0));
        assertFocusOrder(sm, screen, first, accordion.header(1), after, accordion.header(0));
        frames(sm, 6);
        float midway = accordion.progress(0);
        assertTrue(midway > 0.0f && midway < 1.0f);
        assertTrue(accordion.chevronDegrees(0) > 0.0f);
        accordion.setExpanded(1, true);
        assertFalse(accordion.isExpanded(0), "Einzel-Modus");
        assertEquals(midway, accordion.progress(0), "Umkehr startet beim angezeigten Wert");
        frames(sm, 120);
        assertEquals(50.0f, second.getBounds().height());
        assertEquals(36.0f * 2 + 50.0f, accordion.getBounds().height(), 0.1f);
        accordion.setReduceMotion(true);
        accordion.setExpanded(1, false);
        assertEquals(0.0f, accordion.progress(1));
    }

    private static void assertFocusOrder(ScreenManager sm, Screen screen, UiNode... expected) {
        for (UiNode node : expected) {
            sm.cycleFocus(screen, false);
            assertTrue(sm.getFocusedNode() == node, "erwartet " + node);
        }
    }

    @Test
    void inspectorShowsExactMeasuresLive() {
        ScreenManager sm = new ScreenManager();
        FlexBox row = new FlexBox();
        row.setPadding(10.0f);
        row.getStyle().gap(0.0f, 8.0f);
        VBox a = new VBox();
        VBox b = new VBox();
        a.setPadding(1.0f, 2.0f, 3.0f, 4.0f);
        row.addChild(a);
        row.addChild(b);
        a.setPreferredSize(100.0f, 50.0f);
        b.setPreferredSize(100.0f, 50.0f);
        row.itemStyle(a).margin(5.0f, 6.0f, 7.0f, 8.0f);
        screen(sm, row);
        LiveLayoutBoxInspector inspector = new LiveLayoutBoxInspector(sm);
        sm.showScreen(inspector);
        frames(sm, 1);
        inspector.getRoot().dispatchMouseMove(a.getBounds().x() + 2.0f, a.getBounds().y() + 2.0f);
        assertEquals("100.0 x 50.0 | margin 5.0 6.0 7.0 8.0 | padding 1.0 2.0 3.0 4.0", inspector.hovered().label());
        a.setPreferredSize(140.0f, 50.0f);
        frames(sm, 1);
        assertEquals(140.0f, inspector.hovered().bounds().width());
        assertEquals(8.0f + 7.0f, LiveLayoutBoxInspector.gaps(row).get(0).width(), 0.01f);
        assertEquals(2, LiveLayoutBoxInspector.flexAxes(row).size());
    }

    @Test
    void rubyLineDoesNotOverlapTheLineAbove() {
        RubyAnnotationRenderer text = new RubyAnnotationRenderer("一二三四\n{ruby:漢|かん}{ruby:字|じ}");
        text.setPreferredWidth(800.0f);
        StyledTextLayout layout = text.getLayout();
        assertEquals(List.of("かん", "じ"), text.annotations().stream().map(r -> r.rubyText()).toList());
        assertEquals("一二三四\n漢字", layout.getRichText().plainText());
        float previousBottom = (float) layout.getGlyphQuads().stream().filter(q -> q.lineIndex() == 0)
                .mapToDouble(q -> q.y() + q.height()).max().orElseThrow();
        for (StyledTextLayout.RubyLayout ruby : text.annotations()) {
            assertEquals(1, ruby.lineIndex());
            float top = (float) ruby.rubyQuads().stream().mapToDouble(q -> q.y()).min().orElseThrow();
            float bottom = (float) ruby.rubyQuads().stream().mapToDouble(q -> q.y() + q.height()).max().orElseThrow();
            assertTrue(top >= previousBottom, top + " < " + previousBottom);
            var base = layout.getGlyphQuads().stream().filter(q -> q.charIndex() == ruby.startCharIndex())
                    .findFirst().orElseThrow();
            assertTrue(bottom <= base.y() + base.height() / 2.0f, "oberhalb der Basis");
            assertEquals(base.x() + base.advance() / 2.0f, ruby.x() + ruby.width() / 2.0f, 2.0f, "zentriert");
        }
    }

    @Test
    void mixedArabicEnglishAndDigitsWrapLogicallyAndVisually() {
        // "مرحبا Hello 123 سلام"
        String text = "\u0645\u0631\u062D\u0628\u0627 Hello 123 \u0633\u0644\u0627\u0645";
        List<BiDiRtlTextEngine.Line> lines = BiDiRtlTextEngine.layout(text, 12.0, s -> s.length());
        assertEquals(2, lines.size());
        String hello = "\uFEE3\uFEAE\uFEA3\uFE92\uFE8E";
        assertEquals(hello + " Hello", lines.get(0).logical());
        assertTrue(lines.get(0).rightToLeft() && lines.get(1).rightToLeft());
        assertEquals("Hello " + new StringBuilder(hello).reverse(), lines.get(0).visual());
        // Lam-Alef wird zu einer Ligatur; die Zahl bleibt links-nach-rechts.
        String peace = "\uFEB3\uFEFC\uFEE1";
        assertEquals("123 " + peace, lines.get(1).logical());
        assertEquals(new StringBuilder(peace).reverse() + " 123", lines.get(1).visual());

        FlexBox row = new FlexBox();
        row.setPadding(30.0f, 0.0f, 0.0f, 0.0f);
        VBox first = new VBox();
        VBox second = new VBox();
        row.addChild(first);
        row.addChild(second);
        first.setPreferredSize(100.0f, 40.0f);
        second.setPreferredSize(100.0f, 40.0f);
        Screen screen = new Screen("rtl");
        screen.setRoot(row);
        screen.setLayoutDirection(UiLayoutDirection.RTL);
        screen.layout(1000.0f, 100.0f);
        assertEquals(870.0f, first.getBounds().x(), "padding-inline-start rechts, erstes Element rechts");
        assertEquals(770.0f, second.getBounds().x());
        assertTrue(first.isMirrored());
    }
}
