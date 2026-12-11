package de.swfdtf.ui;

import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/** Theme-Token-System {@code #1842}. */
@Timeout(value = 30, unit = TimeUnit.SECONDS)
class UiThemeTokenSheetTest {

    private static final String SCRIPT = """
            theme dark:
                --color-accent = "#112233"
                --color-surface = "#000000"
                --color-title = "var(--color-accent)"
                --radius-md = 4
                --space-2 = 8
                --panel-width = 200
                --fade = 1.0

            theme light extends dark:
                --color-accent "#ddeeff"
                --radius-md = 12
                --space-2 = 24
                --panel-width = 320
                --fade = 0.5

            screen hud():
                vbox:
                    id "box"
                    spacing var(--space-2)
                    background "var(--color-surface)"
                    corner_radius "var(--radius-md)"
                    text "Titel":
                        id "title"
                        color "var(--color-title)"
                    text "Zwei":
                        id "second"
                        color "var(--missing, #abcdef)"
                    frame:
                        id "scoped"
                        xsize "var(--panel-width)"
                        alpha "var(--fade)"
                        --color-accent "#ff0000"
                        text "Lokal":
                            id "local"
                            color "var(--color-title)"
            """;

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

    private static String color(Screen screen, String id) {
        return ((TextWidget) find(screen.getRoot(), id)).getColorHex();
    }

    @Test
    void themeSwitchUpdatesEveryBoundStyleWithinOneFrameWithoutRebuild() {
        VJavaAst.ScriptFileAst ast = VJavaParser.parse(Path.of("theme.vjava"), SCRIPT);
        UiThemeTokenSheet sheet = new UiThemeTokenSheet();
        sheet.load(ast.configValues());
        assertEquals("dark", sheet.getActiveTheme());
        Screen screen = ScreenAstBuilder.build(ast.screens().get(0), null, action -> { }, sheet);
        ScreenManager manager = new ScreenManager();
        manager.showScreen(screen);
        manager.update(1.0 / 60.0, null);

        UiNode box = find(screen.getRoot(), "box");
        UiNode title = find(screen.getRoot(), "title");
        UiNode second = find(screen.getRoot(), "second");
        assertEquals("#000000", box.getBackgroundColorHex());
        assertEquals(4.0f, box.getCornerRadius());
        assertEquals("#112233", color(screen, "title"));
        assertEquals("#ff0000", color(screen, "local"), "lokale Überschreibung kaskadiert");
        assertEquals("#abcdef", color(screen, "second"));
        float gapDark = second.getBounds().y() - title.getBounds().bottom();
        assertEquals(8.0f, gapDark, 0.01f);
        UiNode scoped = find(screen.getRoot(), "scoped");
        assertEquals(200.0f, scoped.getPreferredWidth());

        sheet.activate("light");
        manager.update(1.0 / 60.0, null);

        assertSame(title, find(screen.getRoot(), "title"), "kein Neubau");
        assertEquals("#ddeeff", color(screen, "title"));
        assertEquals("#ff0000", color(screen, "local"));
        assertEquals("#000000", box.getBackgroundColorHex(), "geerbt von dark");
        assertEquals(12.0f, box.getCornerRadius());
        assertEquals(24.0f, second.getBounds().y() - title.getBounds().bottom(), 0.01f);
        assertEquals(320.0f, scoped.getPreferredWidth());
        assertEquals(320.0f, scoped.getBounds().width(), 0.01f);
        assertEquals(0.5f, scoped.getAlpha());
    }

    @Test
    void cyclesAndUnknownThemesAreHarmless() {
        UiThemeTokenSheet sheet = new UiThemeTokenSheet();
        sheet.defineTheme("a", "b", Map.of("--x", "var(--y)", "--y", "var(--x)"));
        sheet.defineTheme("b", "a", Map.of("--z", "1"));
        assertNull(sheet.resolve("var(--x)"));
        assertNull(sheet.resolve("var(--unknown)"));
        assertEquals("1", sheet.resolve("var(--z)"));
        assertEquals(false, sheet.activate("nope"));
        assertEquals("a", sheet.getActiveTheme());
    }

    @Test
    void setThemeScreenActionSwitchesCoordinatorSheet() {
        GameRuntimeCoordinator coordinator = new GameRuntimeCoordinator(false);
        coordinator.getThemeSheet().defineTheme("dark", null, Map.of());
        coordinator.getThemeSheet().defineTheme("light", null, Map.of());
        coordinator.dispatchScreenAction("SetTheme(\"light\")");
        assertEquals("light", coordinator.getThemeSheet().getActiveTheme());
    }

    @Test
    void configSelectsStartTheme() {
        UiThemeTokenSheet sheet = new UiThemeTokenSheet();
        sheet.load(VJavaParser.parse(Path.of("c.vjava"), SCRIPT + "\nconfig:\n    theme = \"light\"\n")
                .configValues());
        assertEquals("light", sheet.getActiveTheme());
    }
}
