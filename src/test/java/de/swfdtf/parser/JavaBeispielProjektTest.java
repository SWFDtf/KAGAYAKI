package de.swfdtf.parser;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.game.GameCanvas;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Spielt {@code demo/java-beispiel} headless durch: Kampf, Inventar, Minispiel mit {@code @Draw} und await. */
class JavaBeispielProjektTest {

    @TempDir
    Path dir;

    private static String text(ScriptSession session) {
        ScriptRuntime.DialoguePrompt dialogue = session.getRuntime().getActiveDialogue();
        return dialogue != null ? dialogue.interpolatedText() : null;
    }

    /** Bild mit genau {@code klicks} Klicks; danach kein Klick mehr. */
    private static GameCanvas canvas(int klicks) {
        int[] left = {klicks};
        return (GameCanvas) java.lang.reflect.Proxy.newProxyInstance(
                GameCanvas.class.getClassLoader(), new Class<?>[] {GameCanvas.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "width" -> 1920.0;
                    case "height" -> 1080.0;
                    case "clicked" -> left[0]-- > 0;
                    case "mouseX", "mouseY" -> 0.0;
                    case "pressed" -> false;
                    default -> null;
                });
    }

    @Test
    void demoProjectRunsHeadless() throws IOException {
        Path source = Path.of("demo", "java-beispiel");
        try (Stream<Path> files = Files.walk(source)) {
            for (Path from : files.toList()) {
                Path to = dir.resolve(source.relativize(from).toString());
                if (Files.isDirectory(from)) {
                    Files.createDirectories(to);
                } else {
                    Files.copy(from, to);
                }
            }
        }
        EngineAPI api = new EngineAPI(EngineConfig.builder().headless(true).build());
        ScriptSession session = new ScriptSession(ProjectScanner.scan(dir), api);

        session.start();
        assertEquals("Ein Wolf springt aus dem Gebuesch.", text(session));
        session.advance();
        assertEquals("Du triffst den Wolf. Er hat noch 25 Lebenspunkte.", text(session));
        session.advance();
        assertEquals("Im Rucksack liegen 1 Dinge.", text(session));
        session.advance();
        assertEquals("Vor dir ist ein verschlossenes Tor. Ein Minispiel oeffnet es.", text(session));
        session.advance();
        assertEquals(ScriptRuntime.Status.PAUSING, session.getRuntime().getStatus(), "await wartet auf das Minispiel");

        ScriptRuntime.Drawer minispiel = session.getRuntime().gameDrawers().stream()
                .filter(d -> d.name().isEmpty()).findFirst().orElseThrow();
        for (int i = 0; i < 2; i++) {
            minispiel.draw().accept(canvas(1));
            session.update(0.1);
            assertEquals(ScriptRuntime.Status.PAUSING, session.getRuntime().getStatus());
        }
        minispiel.draw().accept(canvas(1));
        session.update(0.1);
        assertEquals("Du hast 3 Treffer. Das Tor springt auf.", text(session));
        session.advance();
        assertEquals("Ende der Demo. Deine Lebenspunkte: 95.", text(session));
        assertEquals(95, ConditionEvaluator.evaluate("Kampf.hp()", session.getStateStore(), null));
        assertTrue(session.getRuntime().hasGameCode());
    }
}
