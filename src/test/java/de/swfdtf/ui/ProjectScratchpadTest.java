package de.swfdtf.ui;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Projekt-Scratchpad mit anklickbaren Verweisen {@code #1389}. */
class ProjectScratchpadTest {

    @TempDir
    Path root;

    @Test
    void clickOnEndingBOpensItsDefinitionInTheScriptFile() throws IOException {
        Files.writeString(root.resolve("a.vjava"), "label ending_a:\n    narrator \"A\"\n", StandardCharsets.UTF_8);
        Files.createDirectories(root.resolve("scripts"));
        Files.writeString(root.resolve("scripts/b.vjava"),
                "// Kopf\n\nlabel ending_b:\n    narrator \"B\"\n", StandardCharsets.UTF_8);
        ProjectSymbolIndex index = ProjectSymbolIndex.scan(root);

        String notes = "Siehe @ending_b heute\n";
        Optional<ProjectSymbolIndex.Occurrence> hit = ProjectScratchpad.resolveAt(index, notes, 1, 7);
        assertTrue(hit.isPresent());
        assertEquals(3, hit.get().line());
        assertTrue(hit.get().file().endsWith("scripts/b.vjava"), hit.get().file().toString());

        assertFalse(ProjectScratchpad.resolveAt(index, notes, 1, 0).isPresent(), "Klick ausserhalb des Verweises");
        assertFalse(ProjectScratchpad.resolveAt(index, "@unbekannt", 1, 2).isPresent());
    }

    @Test
    void scratchpadPersistsUnderKagayakiFolder() throws IOException {
        assertEquals("", ProjectScratchpad.load(root));
        ProjectScratchpad.save(root, "Skizze @ending_b\n");
        assertTrue(Files.exists(root.resolve(".kagayaki/scratch.md")));
        assertEquals("Skizze @ending_b\n", ProjectScratchpad.load(root));
        assertEquals(root.resolve(".kagayaki/scratch.md"), ProjectScratchpad.fileFor(root));
    }
}
