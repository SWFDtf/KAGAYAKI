package de.swfdtf.tools;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.platform.HostOs;
import de.swfdtf.platform.SystemThemeProbe;
import de.swfdtf.ui.ThemePalette;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * {@code #5506}: Ein gemeldeter Themenwechsel ändert das laufende Studio. Der OS-Wechsel selbst ist hier
 * eingespeist; das System-Erscheinungsbild des Rechners wird nicht verändert.
 */
class StudioSystemThemeTest {

    @Test
    void studioFollowsAppearanceChangeWithoutRestart(@TempDir Path dir) throws Exception {
        Path project = ProjectTemplateGenerator.generate(dir.resolve("p"), "Theme", null, "2D",
                ProjectTemplateGenerator.TemplateType.FULL_DEMO);
        EngineAPI api = new EngineAPI(new EngineConfig(
                EngineMode.STUDIO_DUAL_WINDOW, "2D", project, 1920, 1080, true, 120, false, true));
        AtomicReference<SystemThemeProbe.Appearance> os =
                new AtomicReference<>(SystemThemeProbe.Appearance.DARK);
        SystemThemeProbe probe = new SystemThemeProbe(() -> Optional.of(os.get()));
        StudioWindowController studio = new StudioWindowController();
        studio.init(api, 0L, 0L);
        try {
            studio.setSystemThemeProbe(probe);
            studio.applyThemeVariant(ThemePalette.ThemeVariant.DARK_SLATE);
            probe.refresh();
            studio.update(0.016);
            assertEquals(ThemePalette.ThemeVariant.DARK_SLATE, studio.getThemeVariant(), "Ausgangsstand");

            os.set(SystemThemeProbe.Appearance.LIGHT);
            probe.refresh();
            studio.update(0.016);
            assertEquals(ThemePalette.ThemeVariant.DAYLIGHT, studio.getThemeVariant());

            os.set(SystemThemeProbe.Appearance.DARK);
            probe.refresh();
            studio.update(0.016);
            assertEquals(ThemePalette.ThemeVariant.DARK_SLATE, studio.getThemeVariant());

            studio.applyThemeVariant(ThemePalette.ThemeVariant.MIDNIGHT_HIGH_CONTRAST);
            os.set(SystemThemeProbe.Appearance.LIGHT);
            probe.refresh();
            studio.update(0.016);
            assertEquals(ThemePalette.ThemeVariant.MIDNIGHT_HIGH_CONTRAST, studio.getThemeVariant());
        } finally {
            studio.dispose();
        }
    }

    @Test
    void realReaderAnswersOnMacOs() {
        assumeTrue(HostOs.current() == HostOs.MACOS, "nur macOS");
        assertTrue(SystemThemeProbe.read(HostOs.MACOS).isPresent());
    }
}
