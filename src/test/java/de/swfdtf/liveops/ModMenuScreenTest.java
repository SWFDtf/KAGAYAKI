package de.swfdtf.liveops;

import de.swfdtf.core.VirtualFileSystem;
import de.swfdtf.ui.ModMenuScreen;
import de.swfdtf.ui.TextButton;
import de.swfdtf.ui.TextWidget;
import de.swfdtf.ui.UiNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModMenuScreenTest {

    @TempDir
    Path tmp;

    private ModMenuScreen menu() throws IOException {
        VirtualFileSystem vfs = new VirtualFileSystem();
        ModMenuScreen menu = new ModMenuScreen(new ModLibrary(tmp), new ModOverlay(vfs, VirtualFileSystem.RES));
        menu.layout(1920, 1080);
        return menu;
    }

    private static List<String> warnings(ModMenuScreen menu) {
        return menu.getRoot().getChildren().stream().filter(n -> "mod-conflict".equals(n.getId()))
                .peek(n -> assertTrue(n.getBounds().width() > 0 && n.getBounds().height() > 0, "nicht sichtbar"))
                .map(n -> ((TextWidget) n).getSourceText()).toList();
    }

    @Test
    void twoModsWithTheSameFileShowAConflictWarningNamingTheWinner() throws IOException {
        ModTestSupport.mod(tmp, "alpha", "hooks = \"on_start\"\n", Map.of("assets/bg.png", "a"));
        ModTestSupport.mod(tmp, "beta", "hooks = \"on_start\"\n", Map.of("assets/bg.png", "b"));
        ModMenuScreen menu = menu();
        List<String> warnings = warnings(menu);
        assertEquals(2, warnings.size(), warnings.toString());
        assertTrue(warnings.get(0).contains("assets/bg.png") && warnings.get(0).contains("es gewinnt beta"),
                warnings.get(0));
        assertTrue(warnings.get(1).contains("Hook on_start"), warnings.get(1));

        UiNode button = menu.getRoot().getChildren().stream().filter(n -> "mod-beta".equals(n.getId()))
                .findFirst().orElseThrow();
        ((TextButton) button).click();
        menu.layout(1920, 1080);
        assertEquals(List.of(), warnings(menu));
    }

    @Test
    void disjointModsShowNoWarning() throws IOException {
        ModTestSupport.mod(tmp, "alpha", "", Map.of("assets/a.png", "a"));
        ModTestSupport.mod(tmp, "beta", "", Map.of("assets/b.png", "b"));
        assertEquals(List.of(), warnings(menu()));
    }
}
