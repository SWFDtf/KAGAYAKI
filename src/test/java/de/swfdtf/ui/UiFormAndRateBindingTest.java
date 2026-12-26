package de.swfdtf.ui;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.ProjectDescriptor;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.state.BindingRateLimiter;
import de.swfdtf.state.StateStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ziele {@code #1858} und {@code #1859}: Formular-Validierung und debounce/throttle im Screen-Builder. */
class UiFormAndRateBindingTest {

    private static final String SCRIPT = """
            default name = ""
            default nameError = ""
            default query = ""

            label start:
                "Hallo"
                return

            screen form():
                vbox:
                    input:
                        id "name"
                        value twoWay($name)
                        required true
                        pattern "[A-Za-z]+"
                        error nameError
                        action "Enter()"
                    textbutton "OK":
                        submit true
                        action "Send()"

            screen search():
                vbox:
                    input:
                        value twoWay($query)
                        debounce 250ms
            """;

    private final List<String> actions = new ArrayList<>();
    private StateStore state;

    private Screen build(Path dir, String screenName) throws Exception {
        Files.writeString(dir.resolve("main.vjava"), SCRIPT);
        ProjectDescriptor desc = new ProjectDescriptor(
                "Form", "1.0", "Test", "2D", 1920, 1080, "start", "deutsch", "ADV", "Form", "");
        ProjectDescriptor.save(dir, desc);
        VJavaAst.ProjectAst project = ProjectScanner.scan(dir);
        EngineAPI api = new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build());
        api.setProjectDescriptor(desc);
        ScriptSession session = new ScriptSession(project, api);
        state = session.getRuntime().getStateStore();
        state.set("name", "");
        state.set("nameError", "");
        state.set("query", "");
        Screen screen = ScreenAstBuilder.build(project.screens().get(screenName), session.getRuntime(), actions::add);
        screen.layout(1920, 1080);
        return screen;
    }

    private static void type(TextInput input, String text) {
        input.setFocused(true);
        text.chars().forEach(c -> input.dispatchCharTyped((char) c));
    }

    private static void submit(TextInput input, TextButton button) {
        input.dispatchKeyPressed(GLFW.GLFW_KEY_ENTER, 0);
        button.getOnClick().run();
    }

    @Test
    void invalidInputSetsPseudoStateAndBlocksSubmit(@TempDir Path dir) throws Exception {
        Screen screen = build(dir, "form");
        List<UiNode> widgets = screen.getRoot().getChildren().get(0).getChildren();
        TextInput input = (TextInput) widgets.get(0);
        TextButton button = (TextButton) widgets.get(1);

        assertTrue(input.isInvalid());
        assertEquals("Pflichtfeld", state.getString("nameError", null));
        submit(input, button);
        assertEquals(List.of(), actions);

        type(input, "K4");
        screen.update(0.016);
        assertTrue(UiStateStyles.Pseudo.INVALID.matches(input));
        assertEquals("Ungültiges Format", state.getString("nameError", null));
        submit(input, button);
        assertEquals(List.of(), actions);

        input.dispatchKeyPressed(GLFW.GLFW_KEY_BACKSPACE, 0);
        screen.update(0.016);
        assertFalse(input.isInvalid());
        assertEquals("", state.getString("nameError", null));
        submit(input, button);
        assertEquals(List.of("Enter()", "Send()"), actions);
    }

    @Test
    void asyncUniquenessBlocksWhilePendingAndOnConflict(@TempDir Path dir) throws Exception {
        Screen screen = build(dir, "form");
        List<UiNode> widgets = screen.getRoot().getChildren().get(0).getChildren();
        TextInput input = (TextInput) widgets.get(0);
        TextButton button = (TextButton) widgets.get(1);
        List<CompletableFuture<String>> checks = new ArrayList<>();
        screen.getValidator("name").asyncRule(v -> {
            checks.add(new CompletableFuture<>());
            return checks.get(checks.size() - 1);
        });
        type(input, "Kai");
        screen.update(0.016);
        submit(input, button);
        assertEquals(List.of(), actions);
        assertFalse(input.isInvalid());

        checks.get(0).complete("Name vergeben");
        screen.update(0.016);
        assertTrue(input.isInvalid());
        submit(input, button);
        assertEquals(List.of(), actions);

        type(input, "n");
        screen.update(0.016);
        checks.get(1).complete(null);
        screen.update(0.016);
        submit(input, button);
        assertEquals(List.of("Enter()", "Send()"), actions);
    }

    @Test
    void twentyKeystrokesIn200MsCauseOneQueryAfterQuietPeriod(@TempDir Path dir) throws Exception {
        Screen screen = build(dir, "search");
        TextInput input = (TextInput) screen.getRoot().getChildren().get(0).getChildren().get(0);
        List<String> queries = new ArrayList<>();
        String[] last = {""};
        Runnable observe = () -> {
            String now = state.getString("query", "");
            if (!now.equals(last[0])) {
                last[0] = now;
                queries.add(now);
            }
        };
        for (int i = 0; i < 20; i++) {
            type(input, "a");
            screen.update(0.010);
            observe.run();
        }
        for (int ms = 0; ms < 230; ms += 10) {
            screen.update(0.010);
            observe.run();
        }
        assertEquals(List.of(), queries);
        for (int ms = 0; ms < 500; ms += 10) {
            screen.update(0.010);
            observe.run();
        }
        assertEquals(List.of("a".repeat(20)), queries);
    }

    @Test
    void throttleEmitsLeadingAndTrailingValuePerWindow() {
        List<Integer> out = new ArrayList<>();
        BindingRateLimiter<Integer> throttle = BindingRateLimiter.throttle(16, out::add);
        for (int i = 1; i <= 4; i++) {
            throttle.push(i);
            throttle.update(0.004);
        }
        assertEquals(List.of(1, 4), out);
    }
}
