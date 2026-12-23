package de.swfdtf.parser;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztest für {@code #5411}: verlustfreier Round-Trip zwischen projektionaler Ansicht und Text. */
class ProjectionalEditorModelTest {

    @TempDir
    Path dir;

    @Test
    void everyDemoScriptRoundTripsByteForByte() throws IOException {
        List<Path> scripts;
        try (Stream<Path> walk = Files.walk(Path.of("demo"))) {
            scripts = walk.filter(p -> p.toString().endsWith(".vjava") && !p.toString().contains("build"))
                    .sorted().toList();
        }
        int forms = 0;
        for (Path script : scripts) {
            String source = Files.readString(script, StandardCharsets.UTF_8);
            for (String variant : List.of(source, source.replace("\n", "\r\n"), source.stripTrailing())) {
                ProjectionalEditorModel model = ProjectionalEditorModel.of(variant);
                assertEquals(variant, model.toText(), script.toString());
                forms += model.dialogues().size();
                model.dialogues().forEach(d -> {
                    String text = d.text();
                    d.setText(text);
                    d.setSpeaker(d.speaker());
                });
                assertEquals(variant, model.toText(), "Formularwerte zurückschreiben: " + script);
            }
        }
        assertTrue(forms > 300, "Dialoge als Formulare erkannt: " + forms);
    }

    @Test
    void formEditsSurviveSaveAndReload() throws IOException {
        String source = "label start:\n    e \"Hallo\" with dissolve  // Gruß\n    menu:\n        \"Ja\":\n"
                + "            \"Gut.\"\n";
        ProjectionalEditorModel model = ProjectionalEditorModel.of(source);
        model.dialogues().get(0).setText("Er sagte \"Hallo\" \\ ging");
        ProjectionalEditorModel.Logic label = (ProjectionalEditorModel.Logic) model.blocks().get(0);
        label.insertDialogue(1, "e", "Neu");
        label.setHeader("label anfang:");
        Path file = dir.resolve("a.vjava");
        model.save(file);

        String saved = Files.readString(file, StandardCharsets.UTF_8);
        assertTrue(saved.contains("with dissolve  // Gruß\n    e \"Neu\"\n"), saved);
        assertTrue(saved.startsWith("label anfang:\n"), saved);
        ProjectionalEditorModel reloaded = ProjectionalEditorModel.of(saved);
        List<String> texts = new ArrayList<>();
        reloaded.dialogues().forEach(d -> texts.add(d.speaker() + "|" + d.text()));
        assertEquals(List.of("e|Er sagte \"Hallo\" \\ ging", "e|Neu", "|Gut."), texts);
        assertEquals(saved, reloaded.toText());

        label.setHeader("label kaputt");
        assertThrows(VJavaParseException.class, () -> model.save(file));
        assertEquals(saved, Files.readString(file, StandardCharsets.UTF_8));
    }
}
