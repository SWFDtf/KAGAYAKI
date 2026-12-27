package de.swfdtf.tools;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.graphics.OpenTypeFontBuilder;
import de.swfdtf.graphics.OpenTypeFontFile;
import de.swfdtf.ui.DialogueBranchGraphOverlay;
import de.swfdtf.ui.GameRuntimeCoordinator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Studio-Zeilensprung ({@code #1998}) und Schrift-Kürzung beim Export ({@code #1997}). */
class Ch05A12ToolsTest {

    @Test
    void studioOpensTheLabelLineFromTheBranchGraph(@TempDir Path dir) throws IOException {
        Path script = dir.resolve("main.vjava");
        Files.writeString(script, "label start:\n    return\n\nlabel ziel:\n    return\n");
        try (EngineApplication app = new EngineApplication(EngineConfig.builder().projectDir(dir)
                .engineMode(EngineMode.STUDIO_DUAL_WINDOW).headless(true).build(), null,
                new GameRuntimeCoordinator(true))) {
            app.initialize();
            app.getApi().requireService(DialogueBranchGraphOverlay.SourceOpener.class)
                    .open(script.toString(), 4);
            StudioWindowController studio = app.getApi().requireService(StudioWindowController.class);
            String text = studio.codeEditorForTest().getText();
            int cursor = studio.codeEditorForTest().getCursorIndex();
            assertEquals(3, text.substring(0, cursor).chars().filter(c -> c == '\n').count(), "Zeile 4");
        }
    }

    @Test
    void exportPacksLargeTrueTypeFontsWithOnlyTheUsedGlyphs(@TempDir Path temp) throws IOException {
        Path project = temp.resolve("project");
        Files.createDirectories(project.resolve("assets/fonts"));
        Files.writeString(project.resolve("main.vjava"), "label start:\n    \"世丙\"\n    return\n",
                StandardCharsets.UTF_8);
        OpenTypeFontBuilder b = new OpenTypeFontBuilder("Gross", 1000, 880, -120);
        for (int cp = 0x4E00; cp < 0x4E00 + 3000; cp++) {
            List<OpenTypeFontFile.Contour> strokes = new ArrayList<>();
            for (int s = 0; s < 12; s++) {
                strokes.add(OpenTypeFontBuilder.ellipse(500, 300, 100 + s * 20 + cp % 7, 200));
            }
            b.mapCodepoint(cp, b.addGlyph("u" + cp, 1000, strokes));
        }
        byte[] font = b.build();
        assertTrue(font.length > 2 * 1024 * 1024, "Testschrift zu klein: " + font.length);
        Files.write(project.resolve("assets/fonts/Gross.ttf"), font);

        StandaloneBuilder.BuildResult result = StandaloneBuilder.build(project, temp.resolve("out"), null);
        try (VpakArchiver.VpakArchive archive = VpakArchiver.open(result.vpakFile())) {
            byte[] packed = archive.readEntry("assets/fonts/Gross.ttf");
            assertTrue(packed.length < 200_000, "Größe " + packed.length);
            OpenTypeFontFile subset = OpenTypeFontFile.parse(packed);
            assertNotEquals(0, subset.glyphForCodepoint(0x4E16));
            assertNotEquals(0, subset.glyphForCodepoint(0x4E19));
            assertEquals(0, subset.glyphForCodepoint(0x4E00 + 2999));
        }
        assertEquals(font.length, Files.size(project.resolve("assets/fonts/Gross.ttf")), "Quelle unverändert");
    }
}
