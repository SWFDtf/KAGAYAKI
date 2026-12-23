package de.swfdtf.platform;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #5588}: Start unter llvmpipe zeigt den Software-Renderer-Hinweis genau einmal (Simulation mit
 * gemeldeten Renderer-Namen und Neustart über die Markerdatei).
 */
class SoftwareRendererNoticeTest {

    @TempDir
    Path tempDir;

    @Test
    void llvmpipeStartShowsNoticeOnceAcrossRestarts() {
        Path marker = tempDir.resolve("notice.flag");
        String renderer = "llvmpipe (LLVM 17.0.6, 256 bits)";

        SoftwareRendererNotice firstStart = new SoftwareRendererNotice(marker);
        Optional<String> shown = firstStart.pendingMessage(renderer);
        assertTrue(shown.isPresent(), "Hinweis beim ersten Start fehlt");
        assertTrue(shown.get().contains(SoftwareRendererNotice.LLVMPIPE));
        firstStart.acknowledge();

        SoftwareRendererNotice secondStart = new SoftwareRendererNotice(marker);
        assertFalse(secondStart.pendingMessage(renderer).isPresent(), "Hinweis darf nur einmal erscheinen");
    }

    @Test
    void swiftShaderAndWarpAreClassifiedCaseInsensitively() {
        assertEquals(Optional.of(SoftwareRendererNotice.SWIFTSHADER),
                SoftwareRendererNotice.classify("Google SwiftShader Device (Subzero)"));
        assertEquals(Optional.of(SoftwareRendererNotice.WARP),
                SoftwareRendererNotice.classify("Microsoft Basic Render Driver (warp)"));
    }

    @Test
    void hardwareRendererShowsNothing() {
        SoftwareRendererNotice notice = new SoftwareRendererNotice(tempDir.resolve("unused.flag"));

        assertFalse(notice.pendingMessage("Apple M3").isPresent());
        assertEquals(Optional.empty(), SoftwareRendererNotice.classify("Apple M3"));
    }
}
