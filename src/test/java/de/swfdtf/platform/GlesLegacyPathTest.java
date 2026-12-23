package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #5564} rein rechnerisch: OpenGL ES 2.x wählt den Notfallpfad ohne Instancing, UBOs und Effekte.
 * Das Rendern der Referenzszene auf einem GLES-2-Gerät ist damit nicht belegt.
 */
class GlesLegacyPathTest {

    @Test
    void gles2VersionSelectsLegacyPathWithoutInstancingUniformBuffersOrEffects() {
        var path = GlesLegacyPath.select("OpenGL ES 2.0 Mesa 24.2.8");
        assertEquals("legacy-gles2", path.name());
        assertFalse(path.instancing());
        assertFalse(path.uniformBuffers());
        assertFalse(path.effects());
    }

    @Test
    void gles3AndDesktopVersionsKeepFullPath() {
        assertEquals(GlesLegacyPath.FULL, GlesLegacyPath.select("OpenGL ES 3.1 Mesa 24.2.8"));
        assertEquals(GlesLegacyPath.FULL, GlesLegacyPath.select("4.1 Metal - 90.1"));
        assertTrue(GlesLegacyPath.select("4.1 Metal").effects());
    }

    @Test
    void missingVersionFallsBackToFullPath() {
        assertEquals(GlesLegacyPath.FULL, GlesLegacyPath.select(null));
    }
}
