package de.swfdtf.parser;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code #2727}: Adjektive folgen {@code hero.gender} im ganzen Kapitel. */
class Chapter9GenderAgreementTest {

    @TempDir
    Path dir;

    private List<String> chapter(String gender) throws IOException {
        String adjective = "{hero.gender, select, f {lista} x {liste} other {listo}}";
        Files.writeString(dir.resolve("main.vjava"), "default hero_gender = \"" + gender + "\"\n"
                + "label start:\n    \"" + adjective + "\"\n    \"¿Estás " + adjective + "?\"\n");
        EngineAPI api = new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build());
        ScriptSession session = new ScriptSession(ProjectScanner.scan(dir), api);
        session.start("start");
        String first = session.getRuntime().getActiveDialogue().interpolatedText();
        session.getRuntime().advance();
        return List.of(first, session.getRuntime().getActiveDialogue().interpolatedText());
    }

    @Test
    void adjectivesFollowTheCharactersGender() throws IOException {
        assertEquals(List.of("listo", "¿Estás listo?"), chapter("m"));
        assertEquals(List.of("lista", "¿Estás lista?"), chapter("f"));
        assertEquals(List.of("liste", "¿Estás liste?"), chapter("x"));
    }
}
