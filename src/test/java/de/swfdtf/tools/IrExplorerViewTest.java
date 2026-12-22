package de.swfdtf.tools;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.graphics.TextTagParser;
import de.swfdtf.math.Rect2f;
import de.swfdtf.ui.Screen;
import de.swfdtf.ui.ScreenManager;
import de.swfdtf.ui.TextButton;
import de.swfdtf.ui.TextWidget;
import de.swfdtf.ui.ThemePalette;
import de.swfdtf.ui.UiNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5305}: Die Auswahl eines Passes zeigt exakt dessen Änderungen.
 */
class IrExplorerViewTest {

    private static List<String> side(IrExplorerView view, IrExplorerView.Kind excluded) {
        return view.lines().stream().filter(l -> l.kind() != excluded).map(IrExplorerView.DiffLine::text).toList();
    }

    private static void click(IrExplorerView view, TextButton button) {
        view.layout(new Rect2f(0, 0, 1400, 4000));
        Rect2f b = button.getBounds();
        float x = b.x() + b.width() / 2;
        float y = b.y() + b.height() / 2;
        view.dispatchMouseDown(x, y, 0);
        view.dispatchMouseUp(x, y, 0);
    }

    @Test
    void clickingAPassShowsExactlyItsChanges() {
        KagayakiIr.Module module = IrLowering.lowerSource("opt.vjava", IrPassManagerTest.SOURCE);
        IrPassManager manager = IrPassManager.standard();
        IrPassManager.Result expected = IrPassManager.standard().run(module);
        IrExplorerView view = new IrExplorerView(manager, module);

        List<String> previousAfter = IrExplorerView.printLines("opt.vjava", module.function("f"));
        for (int i = 0; i < manager.pipeline().size(); i++) {
            click(view, view.passButtons().get(i));
            IrPassManager.Step step = expected.steps().get(i * module.functions().size());
            List<String> before = IrExplorerView.printLines("opt.vjava", step.before());
            List<String> after = IrExplorerView.printLines("opt.vjava", step.after());
            assertEquals(before, side(view, IrExplorerView.Kind.ADDED));
            assertEquals(after, side(view, IrExplorerView.Kind.REMOVED));
            assertEquals(previousAfter, before);
            assertTrue(view.lines().stream().anyMatch(l -> l.kind() != IrExplorerView.Kind.SAME));
            assertDisplayed(view);
            previousAfter = after;
        }
        // dce entfernt nur Zeilen: genau die tote Multiplikation (und nichts Neues).
        assertTrue(view.lines().stream().noneMatch(l -> l.kind() == IrExplorerView.Kind.ADDED));
        List<String> removed = view.lines().stream().filter(l -> l.kind() == IrExplorerView.Kind.REMOVED)
                .map(IrExplorerView.DiffLine::text).toList();
        assertEquals(1, removed.size(), removed.toString());
        assertTrue(removed.get(0).contains("= mul"), removed.get(0));
    }

    @Test
    void passWithoutEffectShowsNoChangesAndDiffIsMinimal() {
        IrPassManager manager = IrPassManager.standard();
        manager.configure(List.of("simplifycfg"));
        IrExplorerView view = new IrExplorerView(manager,
                IrLowering.lowerSource("opt.vjava", IrPassManagerTest.SOURCE));
        view.selectFunction(1);
        assertTrue(view.lines().stream().allMatch(l -> l.kind() == IrExplorerView.Kind.SAME));

        assertEquals(List.of(new IrExplorerView.DiffLine(IrExplorerView.Kind.SAME, "a"),
                        new IrExplorerView.DiffLine(IrExplorerView.Kind.REMOVED, "b"),
                        new IrExplorerView.DiffLine(IrExplorerView.Kind.ADDED, "x"),
                        new IrExplorerView.DiffLine(IrExplorerView.Kind.SAME, "c")),
                IrExplorerView.diff(List.of("a", "b", "c"), List.of("a", "x", "c")));
    }

    private static void assertDisplayed(IrExplorerView view) {
        assertEquals(view.lines().size(), view.lineWidgets().size());
        for (int i = 0; i < view.lines().size(); i++) {
            IrExplorerView.DiffLine line = view.lines().get(i);
            TextWidget widget = (TextWidget) view.lineWidgets().get(i);
            String prefix = switch (line.kind()) {
                case SAME -> "  ";
                case REMOVED -> "- ";
                case ADDED -> "+ ";
            };
            String color = switch (line.kind()) {
                case SAME -> ThemePalette.TEXT_MUTED;
                case REMOVED -> ThemePalette.ERROR;
                case ADDED -> ThemePalette.SUCCESS;
            };
            assertEquals(prefix + line.text(), TextTagParser.parse(widget.getText()).plainText());
            assertEquals(color, widget.getColorHex());
        }
    }

    private static StudioWindowController studio(Path project) {
        EngineAPI api = new EngineAPI(EngineConfig.builder().projectDir(project).headless(true).build());
        StudioWindowController studio = new StudioWindowController();
        studio.init(api, 0L, 0L);
        return studio;
    }

    private static Path project(Path dir) throws Exception {
        return ProjectTemplateGenerator.generate(
                dir.resolve("p"), "Ir", null, "2D", ProjectTemplateGenerator.TemplateType.MINIMAL);
    }

    private static IrExplorerView find(UiNode node) {
        if (node instanceof IrExplorerView view) {
            return view;
        }
        for (UiNode child : node.getChildren()) {
            IrExplorerView found = find(child);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    @Test
    void paletteCommandOpensTheExplorerAndClicksWorkOnTheScreen(@TempDir Path dir) throws Exception {
        Path project = project(dir);
        Path script = project.resolve("opt.vjava");
        Files.writeString(script, IrPassManagerTest.SOURCE, StandardCharsets.UTF_8);
        Files.writeString(project.resolve("kagayaki.toml"), "[ir]\npasses = [\"constfold\", \"dce\"]\n",
                StandardCharsets.UTF_8);
        StudioWindowController studio = studio(project);
        studio.openFileInEditor(script, 1);
        ScreenManager screens = studio.getStudioScreenManager();

        screens.dispatchKeyPressed(GLFW.GLFW_KEY_P, GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_SHIFT);
        "KIR-Explorer".chars().forEach(c -> screens.dispatchCharTyped((char) c));
        screens.dispatchKeyPressed(GLFW.GLFW_KEY_ENTER, 0);

        Screen top = screens.getTopModalScreen();
        assertEquals(StudioWindowController.IR_EXPLORER_SCREEN_NAME, top.getName());
        IrExplorerView view = find(top.getRoot());
        assertEquals(2, view.passButtons().size(), "Pipeline aus kagayaki.toml");
        List<IrExplorerView.DiffLine> first = view.lines();
        top.layout(screens.getLogicalWidth(), screens.getLogicalHeight());
        Rect2f button = view.passButtons().get(1).getBounds();
        screens.dispatchMouseDown(button.x() + button.width() / 2, button.y() + button.height() / 2, 0);
        screens.dispatchMouseUp(button.x() + button.width() / 2, button.y() + button.height() / 2, 0);
        assertNotEquals(first, view.lines(), "Klick wählt den zweiten Pass");
        assertDisplayed(view);

        screens.dispatchKeyPressed(GLFW.GLFW_KEY_ESCAPE, 0);
        assertNotEquals(top, screens.getTopModalScreen());
    }

    @Test
    void coreModuleWithErrorIsReportedInsteadOfShowingAnotherScript(@TempDir Path dir) throws Exception {
        Path project = project(dir);
        Path script = project.resolve("bad.vjava");
        Files.writeString(script, "module bad\ndef f() -> Int:\n    return true\n", StandardCharsets.UTF_8);
        StudioWindowController studio = studio(project);
        studio.openFileInEditor(script, 1);

        assertTrue(studio.openIrExplorer().isEmpty());
    }

    @Test
    void novelScriptUsesALabelOfTheActiveFileAndRequiresSaving(@TempDir Path dir) throws Exception {
        Path project = project(dir);
        Path script = project.resolve("kapitel.vjava");
        String source = "label zweites_kapitel:\n    $ x = 1\n    return\n";
        Files.writeString(script, source, StandardCharsets.UTF_8);

        KagayakiIr.Module module = IrExplorerView.load(script, source, project, 2);

        assertTrue(KagayakiIr.print(module).contains("kapitel.vjava"), KagayakiIr.print(module));
        assertThrows(IllegalStateException.class,
                () -> IrExplorerView.load(script, source + "# neu\n", project, 2));
    }
}
