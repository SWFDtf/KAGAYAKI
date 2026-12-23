package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt den prüfbaren Teil von {@code #5587}: Extension-Zeichenkette vollständig und eindeutig in eine sortierte
 * Liste überführen, Limits und Kopfzeilen darstellen. Die Abfrage am Emulator fehlt auf dieser Maschine.
 */
class GpuInfoInspectorTest {

    @Test
    void parseSplitsWhitespaceSortsAndDeduplicatesExtensions() {
        GpuInfoInspector.GpuInfo info = GpuInfoInspector.parse("Mali-G78", "ARM", "OpenGL ES 3.2",
                "GL_OES_b  GL_EXT_a\tGL_OES_b\nGL_KHR_c ", Map.of("GL_MAX_TEXTURE_SIZE", 8192L));

        assertEquals(List.of("GL_EXT_a", "GL_KHR_c", "GL_OES_b"), info.extensions());
    }

    @Test
    void nullOrBlankExtensionStringYieldsEmptyList() {
        assertEquals(List.of(), GpuInfoInspector.parse("r", "v", "ver", null, Map.of()).extensions());
        assertEquals(List.of(), GpuInfoInspector.parse("r", "v", "ver", "   ", Map.of()).extensions());
    }

    @Test
    void renderShowsHeaderEveryExtensionAndSortedLimits() {
        GpuInfoInspector.GpuInfo info = GpuInfoInspector.parse("Adreno", "Qualcomm", "OpenGL ES 3.2",
                "GL_EXT_b GL_EXT_a", Map.of("GL_MAX_TEXTURE_SIZE", 8192L, "GL_MAX_RENDERBUFFER_SIZE", 4096L));

        String text = GpuInfoInspector.render(info);

        assertTrue(text.contains("Renderer: Adreno"), text);
        assertTrue(text.contains("Treiber: OpenGL ES 3.2"), text);
        assertTrue(text.contains("Extensions (2):"), text);
        assertTrue(text.contains("  GL_EXT_a\n") && text.contains("  GL_EXT_b\n"), text);
        assertTrue(text.indexOf("GL_MAX_RENDERBUFFER_SIZE") < text.indexOf("GL_MAX_TEXTURE_SIZE"), text);
    }

    @Test
    void nullRendererIsRejected() {
        assertThrows(NullPointerException.class, () -> GpuInfoInspector.parse(null, "v", "ver", "", Map.of()));
    }
}
