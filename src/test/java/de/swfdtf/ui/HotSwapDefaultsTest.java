package de.swfdtf.ui;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** New {@code default} variables on hot reload ({@code #2349}). */
class HotSwapDefaultsTest {

    private static ScriptSession session(Path dir, String script) throws Exception {
        Files.writeString(dir.resolve("main.vjava"), script);
        EngineAPI api = new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build());
        ScriptSession session = new ScriptSession(ProjectScanner.scan(dir), api);
        session.start();
        return session;
    }

    @Test
    void newDefaultVariableAppearsWithoutLosingState(@TempDir Path dir) throws Exception {
        ScriptSession session = session(dir, "default gold = 1\nlabel start:\n    $ gold = 5\n    \"hallo\"\n");
        Files.writeString(dir.resolve("main.vjava"),
                "default gold = 1\ndefault punkte = 3\nlabel start:\n    $ gold = 5\n    \"hallo\"\n");
        session.hotSwapProject(ProjectScanner.scan(dir));
        assertEquals(5, ((Number) session.getStateStore().get("gold")).intValue());
        assertEquals(3, ((Number) session.getStateStore().get("punkte")).intValue());
    }
}
