package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LinguistDefinitionTest {

    @TempDir
    Path dir;

    @Test
    void definitionMatchesGrammarAndCommittedFiles() throws IOException {
        String grammar = Files.readString(
                Path.of("src/main/resources/de/swfdtf/parser/generated/vjava.tmLanguage.json"));
        assertTrue(grammar.contains("\"scopeName\": \"" + LinguistDefinition.TM_SCOPE + "\""));
        LinguistDefinition.write(dir);
        for (String file : new String[] {"languages.yml", "gitattributes"}) {
            assertEquals(Files.readString(Path.of("editors/linguist", file)), Files.readString(dir.resolve(file)));
        }
    }

    /** Nur Ersatzbeleg: Git ordnet das Attribut zu; die Erkennung durch Linguist selbst ist damit nicht belegt. */
    @Test
    void gitAppliesLanguageAttributeInATestRepository() throws Exception {
        git("init", "-q");
        Files.writeString(dir.resolve(".gitattributes"), LinguistDefinition.gitattributesLine());
        assertEquals("a.vjava: linguist-language: vJava", git("check-attr", "linguist-language", "a.vjava"));
    }

    private String git(String... args) throws IOException, InterruptedException {
        var command = new java.util.ArrayList<String>();
        command.add("git");
        command.addAll(java.util.List.of(args));
        Process p = new ProcessBuilder(command).directory(dir.toFile()).redirectErrorStream(true).start();
        String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8).strip();
        assertEquals(0, p.waitFor(), out);
        return out;
    }
}
