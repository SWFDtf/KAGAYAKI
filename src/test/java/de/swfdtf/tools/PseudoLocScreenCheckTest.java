package de.swfdtf.tools;

import de.swfdtf.ui.Screen;
import de.swfdtf.ui.TextButton;
import de.swfdtf.ui.VBox;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2644}: alle Screens des Demo-Projekts mit Pseudotext, neue Überläufe machen den Test rot. */
class PseudoLocScreenCheckTest {

    private static final Path BASELINE = Path.of("src/test/resources/de/pseudoloc-demo-baseline.txt");

    @Test
    void demoScreensHaveNoNewOverflows() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        int code = PseudoLocScreenCheck.run(Path.of("demo/project"), Set.copyOf(Files.readAllLines(BASELINE)),
                new PrintStream(out, true, StandardCharsets.UTF_8));
        assertEquals(0, code, out.toString(StandardCharsets.UTF_8));
    }

    @Test
    void injectedButtonOverflowFailsWithItsPath() {
        VBox root = new VBox();
        root.setId("root");
        TextButton button = new TextButton("Spielstand jetzt wirklich unwiderruflich speichern", () -> { });
        button.setId("save");
        button.setPreferredSize(90.0f, 30.0f);
        root.addChild(button);
        Screen screen = new Screen("kaputt");
        screen.setRoot(root);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        assertEquals(1, PseudoLocScreenCheck.check(List.of(screen), Set.of(),
                new PrintStream(out, true, StandardCharsets.UTF_8)));
        assertTrue(out.toString(StandardCharsets.UTF_8).contains("TEXT_OVERFLOW\tkaputt/root/save"),
                out.toString(StandardCharsets.UTF_8));
    }
}
