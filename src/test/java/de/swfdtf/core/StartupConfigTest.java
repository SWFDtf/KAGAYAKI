package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft die {@code startup.*}-Konfigurationswerte ({@code #5621d}). */
class StartupConfigTest {

    @Test
    void valuesOverlayDefaults() {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("startup.title", "Mein Spiel");
        values.put("startup.subtitle", "Kapitel 1");
        values.put("startup.logo", "assets/logo.png");
        values.put("startup.background", "#102030");
        values.put("startup.min_duration", "2.5");
        values.put("startup.progress_bar", "off");
        values.put("startup.skip_key", "Enter");
        values.put("startup.reduced_motion", "on");
        values.put("title", "unrelated");

        StartupConfig cfg = StartupConfig.fromConfigValues(StartupConfig.defaults("X", ""), values);

        assertEquals("Mein Spiel", cfg.title());
        assertEquals("Kapitel 1", cfg.subtitle());
        assertEquals("assets/logo.png", cfg.logo());
        assertEquals("#102030", cfg.background());
        assertTrue(cfg.backgroundIsColor());
        assertEquals(2.5, cfg.minDurationSeconds());
        assertFalse(cfg.progressBar());
        assertEquals(org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER, cfg.skipKeyCode());
        assertEquals(StartupConfig.ReducedMotion.ON, cfg.reducedMotion());
    }

    @Test
    void withoutStartupKeysBaseIsReturnedUnchanged() {
        StartupConfig base = StartupConfig.defaults("X", "Y");
        assertSame(base, StartupConfig.fromConfigValues(base, Map.of("title", "a", "theme.x.--y", "b")));
    }

    @Test
    void imageBackgroundIsNotAColor() {
        StartupConfig cfg = StartupConfig.fromConfigValues(StartupConfig.defaults("X", ""),
                Map.of("startup.background", "assets/bg.png"));
        assertFalse(cfg.backgroundIsColor());
    }

    @Test
    void invalidValuesAreRejected() {
        StartupConfig base = StartupConfig.defaults("X", "");
        assertThrows(IllegalArgumentException.class,
                () -> StartupConfig.fromConfigValues(base, Map.of("startup.min_duration", "-1")));
        assertThrows(IllegalArgumentException.class,
                () -> StartupConfig.fromConfigValues(base, Map.of("startup.min_duration", "abc")));
        assertThrows(IllegalArgumentException.class,
                () -> StartupConfig.fromConfigValues(base, Map.of("startup.skip_key", "f13")));
        assertThrows(IllegalArgumentException.class,
                () -> StartupConfig.fromConfigValues(base, Map.of("startup.progress_bar", "vielleicht")));
        assertThrows(IllegalArgumentException.class,
                () -> StartupConfig.fromConfigValues(base, Map.of("startup.unbekannt", "1")));
    }
}
