package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #5379}: Jede angebotene Vorlage wird angelegt und besteht danach das Vorlagen-Gate mit
 * Headless-Playthrough. Dating-Sim fehlt, weil der Generator dafür keine Vorlage hat.
 */
class ProjectTemplateWizardTest {

    @TempDir
    Path workDir;

    @Test
    void everyOfferedPresetStartsWithoutErrors() throws IOException {
        for (int i = 0; i < ProjectTemplateWizard.PRESETS.size(); i++) {
            ProjectTemplateWizard.Preset preset = ProjectTemplateWizard.PRESETS.get(i);
            Path root = ProjectTemplateWizard.create(preset, workDir.resolve("p" + i));

            var result = new TemplateValidationGate().validate(root);
            assertTrue(result.passed(), () -> preset.label() + " scheitert an Stufe " + result.failedStage());
        }
    }

    @Test
    void datingSimIsListedAsUnavailable() {
        assertEquals(List.of("Dating-Sim"), ProjectTemplateWizard.UNAVAILABLE);
    }
}
