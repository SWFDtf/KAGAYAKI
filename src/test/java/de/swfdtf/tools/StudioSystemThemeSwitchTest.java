package de.swfdtf.tools;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.platform.SystemThemeProbe;
import de.swfdtf.ui.ThemePalette;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Prüft, dass {@link StudioWindowController} auf OS-Theme-Wechsel ohne Neustart reagiert ({@code #5506}).
 */
class StudioSystemThemeSwitchTest {

    @TempDir
    Path tempDir;

    @Test
    void studioSwitchesThemeLiveOnOsChangeAndPreservesHighContrast() throws Exception {
        Path projectDir = ProjectTemplateGenerator.generate(
                tempDir.resolve("theme_project"),
                "Theme Demo",
                "2D",
                ProjectTemplateGenerator.TemplateType.MINIMAL);
        EngineConfig config = EngineConfig.builder()
                .engineMode(EngineMode.STUDIO_DUAL_WINDOW)
                .projectDir(projectDir)
                .headless(true)
                .build();
        EngineAPI api = new EngineAPI(config);
        StudioWindowController studio = new StudioWindowController();
        AtomicReference<SystemThemeProbe.Appearance> current =
                new AtomicReference<>(SystemThemeProbe.Appearance.DARK);
        SystemThemeProbe probe = new SystemThemeProbe(() -> Optional.of(current.get()));

        try {
            studio.init(api, 0L, 0L);
            studio.setSystemThemeProbe(probe);
            probe.refresh();
            studio.update(0.016);
            assertEquals(ThemePalette.ThemeVariant.DARK_SLATE, studio.getThemeVariant());

            current.set(SystemThemeProbe.Appearance.LIGHT);
            probe.refresh();
            studio.update(0.016);
            assertEquals(ThemePalette.ThemeVariant.DAYLIGHT, studio.getThemeVariant());

            current.set(SystemThemeProbe.Appearance.DARK);
            probe.refresh();
            studio.update(0.016);
            assertEquals(ThemePalette.ThemeVariant.DARK_SLATE, studio.getThemeVariant());

            studio.applyThemeVariant(ThemePalette.ThemeVariant.MIDNIGHT_HIGH_CONTRAST);
            current.set(SystemThemeProbe.Appearance.LIGHT);
            probe.refresh();
            studio.update(0.016);
            assertEquals(ThemePalette.ThemeVariant.MIDNIGHT_HIGH_CONTRAST, studio.getThemeVariant());
        } finally {
            studio.setSystemThemeProbe(null);
            studio.dispose();
        }
    }
}
