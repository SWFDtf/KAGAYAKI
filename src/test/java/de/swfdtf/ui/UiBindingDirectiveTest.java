package de.swfdtf.ui;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.ProjectDescriptor;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.state.StateStore;
import de.swfdtf.tools.VJavaLinter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ziel {@code #1829}: Bindungs-Direktiven im Screen-Builder und Diagnose {@code VJ-UI-101} im Linter. */
class UiBindingDirectiveTest {

    private static final String HEADER = """
            default player.hp = 80
            default player.maxHp = 100
            default player.name = "Kai"
            default volume = 0.5
            default muted = false

            label start:
                $ gold = 3
                "Hallo"
                return

            """;

    private static final String VALID = HEADER + """
            screen hud():
                vbox:
                    text: bind($player.hp + " / " + $player.maxHp)
                    label:
                        text: bind($player.name)
                    text bind($player.name + " hat " + $gold)
                    textbutton "x":
                        text: expr($player.maxHp * 2)
                        sensitive bind($player.hp > 0)
                    bar value bind($player.hp / $player.maxHp)
                    slider value twoWay($volume) xsize 200
                    checkbox "Stumm":
                        value: twoWay($muted)
                    text "weg" visible bind(!$muted)
            """;

    private static List<VJavaLinter.LintIssue> bindingIssues(Path dir, String script) throws Exception {
        Files.writeString(dir.resolve("main.vjava"), script);
        return VJavaLinter.lint(dir).issues().stream().filter(i -> "VJ-UI-101".equals(i.code())).toList();
    }

    @Test
    void linterAcceptsValidBindings(@TempDir Path dir) throws Exception {
        assertEquals(List.of(), bindingIssues(dir, VALID));
    }

    @Test
    void linterReportsUnknownPathsAndTypeErrors(@TempDir Path dir) throws Exception {
        String[] broken = {
            "    text: bind($player.mana)",
            "    text bind($player.hp + $unknown)",
            "    text bind($player.name - 1)",
            "    bar value bind($player.name)",
            "    slider value twoWay($player.name)",
            "    checkbox \"c\" value twoWay($player.hp)",
            "    input value twoWay($volume)",
            "    slider value twoWay($volume + 1)",
            "    text \"a\" visible expr($player.hp)",
            "    text bind($player.hp + )",
            "    bar value twoWay($volume)",
            "    text bind($player.hp == $player.name)"
        };
        for (String line : broken) {
            List<VJavaLinter.LintIssue> issues = bindingIssues(dir, HEADER + "screen s():\n" + line + "\n");
            assertTrue(!issues.isEmpty(), "VJ-UI-101 erwartet für: " + line);
            assertEquals(VJavaLinter.Severity.ERROR, issues.get(0).severity(), line);
            assertEquals(13, issues.get(0).lineNumber(), line);
        }
    }

    @Test
    void builderBindsReactivelyInBothDirections(@TempDir Path dir) throws Exception {
        Files.writeString(dir.resolve("main.vjava"), VALID);
        ProjectDescriptor desc = new ProjectDescriptor(
                "Bindings", "1.0", "Test", "2D", 1920, 1080, "start", "deutsch", "ADV", "Bindings", "");
        ProjectDescriptor.save(dir, desc);
        VJavaAst.ProjectAst project = ProjectScanner.scan(dir);
        EngineAPI api = new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build());
        api.setProjectDescriptor(desc);
        ScriptSession session = new ScriptSession(project, api);
        StateStore state = session.getRuntime().getStateStore();
        state.set("player.hp", 80);
        state.set("player.maxHp", 100);
        state.set("player.name", "Kai");
        state.set("gold", 3);
        state.set("volume", 0.5);
        state.set("muted", false);

        Screen screen = ScreenAstBuilder.build(project.screens().get("hud"), session.getRuntime(), a -> { });
        screen.layout(1920, 1080);
        List<UiNode> widgets = new ArrayList<>(screen.getRoot().getChildren().get(0).getChildren());
        TextWidget hp = (TextWidget) widgets.get(0);
        TextWidget name = (TextWidget) widgets.get(1);
        TextWidget gold = (TextWidget) widgets.get(2);
        TextButton button = (TextButton) widgets.get(3);
        Bar bar = (Bar) widgets.get(4);
        Slider slider = (Slider) widgets.get(5);
        Checkbox checkbox = (Checkbox) widgets.get(6);
        TextWidget hidden = (TextWidget) widgets.get(7);
        assertEquals("80 / 100", hp.getText());
        assertEquals("Kai", name.getText());
        assertEquals("Kai hat 3", gold.getText());
        assertEquals("200", button.getText());
        assertTrue(button.isEnabled());
        assertEquals(0.8f, bar.getValue(), 1e-4f);
        assertEquals(0.5f, slider.getValue(), 1e-4f);
        assertTrue(hidden.isVisible());

        state.set("player.hp", 0);
        state.set("player.maxHp", 50);
        state.set("volume", 0.25);
        state.set("muted", true);
        screen.update(0.016);
        assertEquals("0 / 50", hp.getText());
        assertTrue(!button.isEnabled());
        assertEquals("200", button.getText(), "expr wird nur beim Aufbau ausgewertet");
        assertEquals(0.25f, slider.getValue(), 1e-4f);
        assertTrue(checkbox.isChecked());
        assertTrue(!hidden.isVisible());

        slider.setValue(0.75f);
        slider.dispatchMouseDown(slider.getBounds().x() + slider.getBounds().width() - 1,
                slider.getBounds().centerY(), 0);
        assertTrue(state.getDouble("volume", 0) > 0.9, "twoWay schreibt zurück: " + state.get("volume"));
    }

    @Test
    void malformedExpressionsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> UiBindingExpression.compile("bind($a"));
        assertThrows(IllegalArgumentException.class, () -> UiBindingExpression.compile("bind(System.exit(1))"));
        assertThrows(IllegalArgumentException.class,
                () -> UiBindingExpression.compile("bind(" + "(".repeat(200) + "1" + ")".repeat(200) + ")"));
    }
}
