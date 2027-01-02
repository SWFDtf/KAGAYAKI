package de.swfdtf.parser;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code #2674}: Fallformen je Geschlecht aus der Übersetzung. */
class Chapter9CaseFormTest {

    @TempDir
    Path dir;

    private String line(String gender) throws IOException {
        Files.writeString(dir.resolve("main.vjava"), "default gender = \"" + gender + "\"\n"
                + "label start:\n    \"Das gehört [hero.dat].\"\n");
        Files.createDirectories(dir.resolve("tl/deutsch"));
        Files.writeString(dir.resolve("tl/deutsch/faelle.vjava"), """
                translate deutsch strings:
                    old "hero.dat.male"
                    new "dem Helden"
                    old "hero.dat.female"
                    new "der Heldin"
                """);
        EngineAPI api = new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build());
        ScriptSession session = new ScriptSession(ProjectScanner.scan(dir), api);
        session.start("start");
        return session.getRuntime().getActiveDialogue().interpolatedText();
    }

    @Test
    void dativeFollowsTheChosenGender() throws IOException {
        assertEquals("Das gehört dem Helden.", line("male"));
        assertEquals("Das gehört der Heldin.", line("female"));
    }
}
