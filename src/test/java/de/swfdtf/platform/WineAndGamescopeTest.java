package de.swfdtf.platform;

import de.swfdtf.core.EngineConfig;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Wine/Proton ({@code #5554}) und Gamescope ({@code #5555}), mit simulierter Umgebung. */
class WineAndGamescopeTest {

    @Test
    void detectsWineOnlyForWindowsBuilds() {
        assertTrue(WineRuntime.detect(HostOs.WINDOWS, Map.of(), () -> true));
        assertTrue(WineRuntime.detect(HostOs.WINDOWS, Map.of("STEAM_COMPAT_DATA_PATH", "/c"), () -> false));
        assertFalse(WineRuntime.detect(HostOs.WINDOWS, Map.of(), () -> false));
        assertFalse(WineRuntime.detect(HostOs.LINUX, Map.of("WINEPREFIX", "/w"), () -> true));
    }

    @Test
    void wineSkipsDwmAndTaskbarCalls() {
        List<String> calls = new ArrayList<>();
        DarkTitleBar titleBar = new DarkTitleBar(HostOs.WINDOWS, true, (hwnd, attribute, value) -> {
            throw new UnsupportedOperationException("DwmSetWindowAttribute nicht implementiert");
        });
        TaskbarProgress progress = new TaskbarProgress(new TaskbarProgress.ProgressSink() {
            @Override
            public void show(double fraction) {
                calls.add("show");
            }

            @Override
            public void clear() {
                calls.add("clear");
            }
        }, true);

        assertFalse(titleBar.apply(1L, true));
        progress.begin();
        progress.update(0.5);
        progress.finish();

        assertTrue(calls.isEmpty());
    }

    @Test
    void gamescopeDisablesTheEngineLimiter() {
        EngineConfig config = EngineConfig.builder().vsync(false).build();

        GamescopeSession session = GamescopeSession.detect(
                Map.of("GAMESCOPE_WAYLAND_DISPLAY", "gamescope-0", "DXVK_HDR", "1"));

        assertTrue(session.apply(config).vsync());
        assertTrue(session.hdrRequested());
    }

    @Test
    void configStaysUntouchedOutsideGamescope() {
        EngineConfig config = EngineConfig.builder().vsync(false).build();

        GamescopeSession session = GamescopeSession.detect(Map.of("DXVK_HDR", "1"));

        assertSame(config, session.apply(config));
        assertEquals(new GamescopeSession(false, false), session);
    }
}
