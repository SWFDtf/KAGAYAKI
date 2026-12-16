package de.swfdtf.ui;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.ProjectDescriptor;
import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaParser;
import de.swfdtf.tools.VJavaLinter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #1846}: Der Wechsel von {@code 16:9} auf Hochformat {@code 9:16} ordnet QuickMenu und Choice-Liste
 * automatisch einspaltig an; dazu die {@code @media}/{@code @container}-Syntax in {@code .vjava}.
 */
@Timeout(value = 60, unit = TimeUnit.SECONDS)
class UiResponsiveTest {

    private static final float LW = 1920.0f;
    private static final float LH = 1080.0f;

    private static UiNode find(UiNode node, String id) {
        if (id.equals(node.getId())) {
            return node;
        }
        for (UiNode child : node.getChildren()) {
            UiNode found = find(child, id);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private static int distinct(List<? extends UiNode> nodes, Function<Rect2f, Float> axis) {
        return new TreeSet<>(nodes.stream().map(n -> Math.round(axis.apply(n.getBounds()))).toList()).size();
    }

    // ---- Abfragen --------------------------------------------------------------------------------------------

    @Test
    void conditionsEvaluateAgainstTheViewport() {
        UiResponsive.Size wide = new UiResponsive.Size(1920.0f, 1080.0f);
        UiResponsive.Size tall = new UiResponsive.Size(1080.0f, 1920.0f);
        Map<String, String> none = Map.of();
        assertTrue(UiResponsive.Rule.media("(orientation: landscape)", none).matches(wide));
        assertFalse(UiResponsive.Rule.media("(orientation: landscape)", none).matches(tall));
        assertTrue(UiResponsive.Rule.media("(orientation: portrait)", none).matches(tall));
        assertTrue(UiResponsive.Rule.media("(aspect: 16:9)", none).matches(wide));
        assertTrue(UiResponsive.Rule.media("(aspect: 9/16)", none).matches(tall));
        assertFalse(UiResponsive.Rule.media("(aspect: 9:16)", none).matches(wide));
        assertTrue(UiResponsive.Rule.media("(max-aspect: 1)", none).matches(tall));
        assertTrue(UiResponsive.Rule.media("(min-aspect: 16/10)", none).matches(wide));
        assertTrue(UiResponsive.Rule.media("(min-width: 1000) and (max-height: 1100)", none).matches(wide));
        assertFalse(UiResponsive.Rule.media("(min-width: 1000) AND (max-height: 1100)", none).matches(tall));
        assertTrue(UiResponsive.Rule.container("(max-width: 700px)", none).matches(new UiResponsive.Size(640, 10)));
    }

    @Test
    void invalidConditionsAndPropertiesAreRejected() {
        Map<String, String> none = Map.of();
        for (String bad : new String[]{"orientation: portrait", "(orientation: diagonal)", "(speed: 3)",
            "(aspect: 0)", "(min-width: viel)", "(aspect: 9:16) und (x)", ""}) {
            assertThrows(IllegalArgumentException.class, () -> UiResponsive.Rule.media(bad, none), bad);
        }
        assertThrows(IllegalArgumentException.class,
                () -> UiResponsive.Rule.media("(orientation: portrait)", Map.of("color", "red")));
    }

    // ---- Widget-Verhalten --------------------------------------------------------------------------------------

    private static Screen flexScreen(UiResponsive.Rule... rules) {
        Fixed root = new Fixed();
        FlexBox flex = new FlexBox();
        flex.setId("bar");
        for (int i = 0; i < 3; i++) {
            TextButton b = new TextButton("B" + i, () -> { });
            b.setPreferredSize(100.0f, 40.0f);
            flex.addChild(b);
        }
        flex.setResponsiveRules(List.of(rules));
        root.addChildAt(flex, 0.0f, 0.0f, 600.0f, 600.0f);
        Screen screen = new Screen("flex", 0, false);
        screen.setRoot(root);
        return screen;
    }

    @Test
    void flexDirectionFollowsTheViewportAndRestoresTheOriginalValue() {
        Screen screen = flexScreen(UiResponsive.Rule.media("(orientation: portrait)", Map.of("direction", "column")));
        List<UiNode> buttons = find(screen.getRoot(), "bar").getChildren();

        screen.layout(LW, LH);
        assertEquals(1, distinct(buttons, Rect2f::y), "Querformat: eine Reihe");
        assertEquals(3, distinct(buttons, Rect2f::x));

        screen.layout(LH, LW);
        assertEquals(3, distinct(buttons, Rect2f::y), "Hochformat: eine Spalte");
        assertEquals(1, distinct(buttons, Rect2f::x));

        screen.layout(LW, LH);
        assertEquals(1, distinct(buttons, Rect2f::y), "zurück im Querformat wieder eine Reihe");
    }

    @Test
    void containerQueryUsesTheParentWidthNotTheViewport() {
        Fixed root = new Fixed();
        VBox narrow = new VBox();
        VBox wide = new VBox();
        TextWidget small = new TextWidget("klein");
        TextWidget large = new TextWidget("groß");
        for (TextWidget t : new TextWidget[]{small, large}) {
            t.setFontSize(30.0f);
            t.setResponsiveRules(List.of(UiResponsive.Rule.container("(max-width: 700)", Map.of("font_size", "18"))));
        }
        narrow.addChild(small);
        wide.addChild(large);
        root.addChildAt(narrow, 0.0f, 0.0f, 500.0f, 200.0f);
        root.addChildAt(wide, 600.0f, 0.0f, 900.0f, 200.0f);
        Screen screen = new Screen("c", 0, false);
        screen.setRoot(root);
        screen.layout(LW, LH);
        assertEquals(18.0f, small.getFontSize(), 0.0f, "Container 500 px breit");
        assertEquals(30.0f, large.getFontSize(), 0.0f, "Container 900 px breit");
    }

    @Test
    void visibilityAndPercentWidthRulesApplyAndRevert() {
        Fixed root = new Fixed();
        VBox column = new VBox();
        TextWidget hint = new TextWidget("nur breit");
        TextWidget filler = new TextWidget("füllt");
        hint.setResponsiveRules(List.of(
                UiResponsive.Rule.media("(orientation: portrait)", Map.of("visible", "false"))));
        filler.setPreferredWidth(100.0f);
        filler.setResponsiveRules(List.of(UiResponsive.Rule.media("(max-width: 1200)", Map.of("width", "50%"))));
        column.addChild(hint);
        column.addChild(filler);
        root.addChildAt(column, 0.0f, 0.0f, 800.0f, 600.0f);
        Screen screen = new Screen("v", 0, false);
        screen.setRoot(root);

        screen.layout(LW, LH);
        assertTrue(hint.isVisible());
        assertEquals(100.0f, filler.getPreferredWidth(), 0.0f);
        screen.layout(LH, LW);
        assertFalse(hint.isVisible());
        assertEquals(400.0f, filler.getPreferredWidth(), 0.5f, "50 % von 800");
        screen.layout(LW, LH);
        assertTrue(hint.isVisible());
        assertEquals(100.0f, filler.getPreferredWidth(), 0.0f);
    }

    // ---- .vjava ------------------------------------------------------------------------------------------------

    private static final String SCREEN = """
            screen menu():
                gridbox:
                    id "choices"
                    cols 2
                    spacing 10
                    @media (orientation: portrait):
                        cols 1
                    text "Eins":
                        xsize 300
                        ysize 40
                    text "Zwei":
                        xsize 300
                        ysize 40
                    text "Drei":
                        xsize 300
                        ysize 40
                    text "Vier":
                        xsize 300
                        ysize 40
                flexbox:
                    id "quick"
                    direction row
                    @media (aspect: 9:16):
                        direction column
                    @container (max-width: 5000):
                        font_size 20
                    text "A":
                        xsize 100
                        ysize 30
                    text "B":
                        xsize 100
                        ysize 30
            """;

    @Test
    void vjavaMediaBlocksSwitchGridColumnsAndFlexDirectionWhenAspectChanges() {
        VJavaAst.ScriptFileAst ast = VJavaParser.parse(Path.of("menu.vjava"), SCREEN);
        Screen screen = ScreenAstBuilder.build(ast.screens().get(0), null, action -> { });
        List<UiNode> cells = find(screen.getRoot(), "choices").getChildren();
        List<UiNode> quick = find(screen.getRoot(), "quick").getChildren();

        screen.layout(LW, LH);
        assertEquals(2, distinct(cells, Rect2f::x), "16:9: zwei Spalten");
        assertEquals(1, distinct(quick, Rect2f::y), "16:9: eine Reihe");

        screen.layout(LH, LW);
        assertEquals(1, distinct(cells, Rect2f::x), "9:16: eine Spalte");
        assertEquals(4, distinct(cells, Rect2f::y));
        assertEquals(1, distinct(quick, Rect2f::x), "9:16: eine Spalte");
        assertEquals(2, distinct(quick, Rect2f::y));

        screen.layout(LW, LH);
        assertEquals(2, distinct(cells, Rect2f::x), "zurück auf 16:9");
    }

    @Test
    void linterReportsBrokenQueriesAndParserRejectsTopLevelBlocks(@TempDir Path dir) throws Exception {
        String broken = """
                label start:
                    return

                screen s():
                    vbox:
                        @media (orientation: sideways):
                            spacing 4
                        @media (aspect: 16:9):
                            color red
                """;
        Files.writeString(dir.resolve("main.vjava"), broken);
        List<VJavaLinter.LintIssue> issues = VJavaLinter.lint(dir).issues().stream()
                .filter(i -> "VJ-UI-102".equals(i.code())).toList();
        assertFalse(issues.isEmpty(), "ungültige Abfrage erwartet VJ-UI-102");
        assertEquals(VJavaLinter.Severity.ERROR, issues.get(0).severity());

        assertThrows(RuntimeException.class, () -> VJavaParser.parse(Path.of("t.vjava"),
                "screen s():\n    @media (orientation: portrait):\n        spacing 4\n"));
    }

    // ---- Eingebaute Screens ------------------------------------------------------------------------------------

    private static ScriptSession session(Path dir) throws Exception {
        Files.writeString(dir.resolve("main.vjava"), """
                label start:
                    menu "Wähle":
                        "Erstens" -> jump end
                        "Zweitens" -> jump end
                        "Drittens" -> jump end
                        "Viertens" -> jump end
                        "Fünftens" -> jump end

                label end:
                    return
                """);
        ProjectDescriptor desc = new ProjectDescriptor(
                "Responsive", "1.0", "Test", "2D", 1920, 1080, "start", "deutsch", "ADV", "Responsive", "");
        ProjectDescriptor.save(dir, desc);
        VJavaAst.ProjectAst project = ProjectScanner.scan(dir);
        EngineAPI api = new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build());
        api.setProjectDescriptor(desc);
        return new ScriptSession(project, api);
    }

    @Test
    void quickMenuAndChoiceListBecomeSingleColumnWhenSwitchingFrom16To9Portrait(@TempDir Path dir) throws Exception {
        ScriptSession session = session(dir);
        ScreenManager manager = new ScreenManager();
        QuickMenuScreen quick = new QuickMenuScreen(session, manager);
        ChoiceMenuScreen choices = new ChoiceMenuScreen(session);
        session.start("start");
        assertEquals(ScriptRuntime.Status.WAITING_MENU, session.getRuntime().getStatus());
        choices.setVisible(true);
        choices.onShow();
        List<TextButton> options = choices.getOptionButtons();
        assertEquals(5, options.size());
        List<UiNode> bar = quick.getBarBox().getChildren();

        // 16:9 -> QuickMenu als Reihe, lange Choice-Liste zweispaltig.
        quick.layout(LW, LH);
        choices.layout(LW, LH);
        assertEquals(1, distinct(bar, Rect2f::y), "QuickMenu 16:9: eine Reihe");
        assertEquals(9, distinct(bar, Rect2f::x));
        assertEquals(2, distinct(options, Rect2f::x), "Choice 16:9: zwei Spalten");
        assertInside(quick.getBarBox().getBounds(), LW, LH);

        // 9:16 -> beide einspaltig und vollständig im Bild.
        quick.layout(LH, LW);
        choices.layout(LH, LW);
        assertEquals(1, distinct(bar, Rect2f::x), "QuickMenu 9:16: eine Spalte");
        assertEquals(9, distinct(bar, Rect2f::y));
        assertEquals(1, distinct(options, Rect2f::x), "Choice 9:16: eine Spalte");
        assertEquals(5, distinct(options, Rect2f::y));
        assertInside(quick.getBarBox().getBounds(), LH, LW);
        for (TextButton option : options) {
            assertInside(option.getBounds(), LH, LW);
        }

        // zurück auf 16:9
        quick.layout(LW, LH);
        choices.layout(LW, LH);
        assertEquals(1, distinct(bar, Rect2f::y));
        assertEquals(2, distinct(options, Rect2f::x));
    }

    private static void assertInside(Rect2f r, float w, float h) {
        assertTrue(r.x() >= -0.5f && r.y() >= -0.5f && r.right() <= w + 0.5f && r.bottom() <= h + 0.5f,
                r + " ragt aus " + w + "x" + h);
    }
}
