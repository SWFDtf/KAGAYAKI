package de.swfdtf.ui;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.ProjectDescriptor;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.StyledTextLayout;
import de.swfdtf.graphics.TextTagParser;
import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.parser.VJavaAst;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ziel {@code #1835}: Aktivierung bricht alle Layouts neu um, ohne abgeschnittene Buttons oder Textüberlauf. */
class DyslexiaTypographyProfileTest {

    private final FontManager fonts = new FontManager();

    @AfterEach
    void reset() {
        DyslexiaTypographyProfile.deactivate(fonts, null);
        fonts.close();
    }

    private StyledTextLayout layout(String text) {
        return StyledTextLayout.layout(TextTagParser.parse(text), fonts, 220.0f, 20.0f, 1.1f, "#ffffff", false);
    }

    @Test
    void metricsApplyLineHeightLetterAndWordSpacing() {
        StyledTextLayout plain = StyledTextLayout.layout(
                TextTagParser.parse("ab cd"), fonts, 10_000, 20.0f, 1.1f, "#ffffff", false);
        new DyslexiaTypographyProfile(1.5f, 6.0f, 1.6f, false, null).activate(fonts, null);
        StyledTextLayout reading = StyledTextLayout.layout(
                TextTagParser.parse("ab cd"), fonts, 10_000, 20.0f, 1.1f, "#ffffff", false);
        assertEquals(plain.getTotalWidth() + 4 * 1.5f + 6.0f, reading.getTotalWidth(), 0.6f);
        StyledTextLayout wrapped = layout("Eine lange Zeile, die mehrfach umbrechen muss, damit Zeilen entstehen.");
        assertTrue(wrapped.getLineCount() > 1);
        for (int i = 1; i < wrapped.getLineCount(); i++) {
            float step = wrapped.getLines().get(i).y() - wrapped.getLines().get(i - 1).y();
            assertTrue(step >= 1.5f * 20.0f, "Zeilenschritt " + step);
        }
    }

    @Test
    void activationReflowsAnAlreadyLaidOutScreen() {
        VBox box = new VBox();
        box.setSpacing(6);
        TextButton fixed = new TextButton("Ein sehr langer Buttontext der nie passt", () -> { });
        fixed.setPreferredSize(180.0f, 40.0f);
        TextButton free = new TextButton("Speichern und schließen", () -> { });
        TextWidget text = new TextWidget("Ein Absatz, der in dreihundert Pixeln mehrfach umbrochen werden muss.");
        text.setPreferredSize(300.0f, 30.0f);
        Checkbox check = new Checkbox("Eine ausgesprochen ausführlich beschriftete Auswahlmöglichkeit");
        box.addChild(fixed);
        box.addChild(free);
        box.addChild(text);
        box.addChild(check);
        Screen screen = new Screen("reflow");
        screen.setRoot(box);
        screen.layout(600, 900);
        float freeWidth = free.getBounds().width();
        float fixedHeight = fixed.getBounds().height();

        DyslexiaTypographyProfile.DEFAULT.activate(fonts, null);
        screen.layout(600, 900);
        assertTrue(free.getBounds().width() > freeWidth || free.getBounds().height() > 40.0f, "Reflow");
        assertTrue(fixed.getBounds().height() > fixedHeight, "feste Maße wachsen");
        assertEquals(List.of(), audit(box, fonts, false));
        assertTrue(check.getBounds().width() <= 600.0f);

        DyslexiaTypographyProfile.deactivate(fonts, null);
        screen.layout(600, 900);
        assertEquals(freeWidth, free.getBounds().width(), 0.01f);
        assertEquals(fixedHeight, fixed.getBounds().height(), 0.01f);
    }

    @Test
    void builtInScreensHaveNoTruncatedButtonsOrOverflow(@TempDir Path dir) throws Exception {
        Files.writeString(dir.resolve("main.vjava"), "label start:\n    \"Hallo\"\n    return\n");
        ProjectDescriptor desc = new ProjectDescriptor(
                "Lesbarkeit", "1.0", "Test", "2D", 1920, 1080, "start", "deutsch", "ADV", "Lesbarkeit", "");
        ProjectDescriptor.save(dir, desc);
        VJavaAst.ProjectAst project = ProjectScanner.scan(dir);
        EngineAPI api = new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build());
        api.setProjectDescriptor(desc);
        api.registerService(FontManager.class, fonts);
        ScriptSession session = new ScriptSession(project, api);
        ScreenManager manager = new ScreenManager();
        List<Screen> screens = List.of(
                new PreferencesScreen(session, manager), new MainMenuScreen(session, manager),
                new SaveLoadScreen(session, manager), new ControlsScreen(manager),
                new AboutScreen(session, manager), new QuickMenuScreen(session, manager));
        DyslexiaTypographyProfile.DEFAULT.activate(fonts, manager);
        List<String> problems = new ArrayList<>();
        for (Screen screen : screens) {
            screen.layout(1920, 1080);
            for (String problem : audit(screen.getRoot(), fonts, false)) {
                problems.add(screen.getName() + ": " + problem);
            }
        }
        assertEquals(List.of(), problems);
    }

    @Test
    void readingRulerFollowsThePointerAndCanBeSwitchedOff() {
        ScreenManager manager = new ScreenManager();
        new DyslexiaTypographyProfile(1.5f, 4, 1.5f, true, null).activate(fonts, manager);
        ReadingRulerScreen ruler = (ReadingRulerScreen) manager.getScreen(ReadingRulerScreen.SCREEN_NAME);
        ruler.layout(1920, 1080);
        ruler.getRoot().dispatchMouseMove(300, 400);
        assertEquals(400.0f, ruler.band().centerY(), 0.01f);
        assertTrue(!ruler.getRoot().dispatchMouseDown(300, 400, 0), "schluckt keine Klicks");
        DyslexiaTypographyProfile.deactivate(fonts, manager);
        assertTrue(!ruler.isVisible());
    }

    /**
     * Meldet jedes Textwidget, dessen Text nicht in seine Fläche passt oder (außerhalb scrollbarer Viewports) aus
     * dem Canvas ragt.
     */
    private static List<String> audit(UiNode node, FontManager fonts, boolean scrolled) {
        List<String> problems = new ArrayList<>();
        if (!node.isVisible()) {
            return problems;
        }
        Rect2f b = node.getBounds();
        String text = node instanceof TextButton button ? button.getText()
                : node instanceof TextWidget widget ? widget.getText() : null;
        if (text != null && !text.isEmpty()) {
            Rect2f inner = node.getContentBounds();
            float size = node instanceof TextWidget widget ? widget.getFontSize() : TextButton.DEFAULT_FONT_SIZE;
            StyledTextLayout layout = StyledTextLayout.layout(TextTagParser.parse(text), fonts,
                    Math.max(1.0f, inner.width()), size, node instanceof TextWidget w ? w.getLineSpacing() : 1.1f,
                    "#ffffff", false);
            if (layout.getTotalWidth() > inner.width() + 0.5f || layout.getTotalHeight() > inner.height() + 0.5f) {
                problems.add("'" + text + "' " + layout.getTotalWidth() + "x" + layout.getTotalHeight()
                        + " in " + inner.width() + "x" + inner.height());
            }
            if (!scrolled && (b.x() < -0.5f || b.y() < -0.5f || b.right() > 1920.5f || b.bottom() > 1080.5f)) {
                problems.add("'" + text + "' außerhalb: " + b);
            }
        }
        for (UiNode child : node.getChildren()) {
            Rect2f c = child.getBounds();
            boolean checked = !scrolled && !(node instanceof Viewport) && !(node instanceof Fixed)
                    && !(node instanceof Frame) && child.isVisible() && c.width() > 0 && node.getParent() != null;
            boolean outside = c.x() < b.x() - 0.5f || c.y() < b.y() - 0.5f
                    || c.right() > b.right() + 0.5f || c.bottom() > b.bottom() + 0.5f;
            if (checked && outside) {
                problems.add("Kind außerhalb: " + child.getClass().getSimpleName() + " " + c + " in " + b);
            }
            problems.addAll(audit(child, fonts, scrolled || node instanceof Viewport));
        }
        return problems;
    }
}
