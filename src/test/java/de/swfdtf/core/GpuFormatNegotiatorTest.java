package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.nio.file.NoSuchFileException;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests für {@link GpuFormatNegotiator} ({@code #5446}).
 */
class GpuFormatNegotiatorTest {

    private static InMemoryVfsSource archiveWithAllVariants() {
        InMemoryVfsSource archive = new InMemoryVfsSource("vpak");
        for (GpuFormatNegotiator.TextureFormat f : GpuFormatNegotiator.TextureFormat.values()) {
            archive.write("textures/bg" + f.suffix(), f.id().getBytes(java.nio.charset.StandardCharsets.UTF_8));
        }
        return archive;
    }

    private static List<String> loggedChain(EngineLogger logger) {
        return logger.getRecentEntries(100).stream()
                .filter(e -> e.category().equals(GpuFormatNegotiator.LOG_CATEGORY))
                .map(EngineLogger.LogEntry::message)
                .toList();
    }

    @Test
    void glesWithoutS3tcLoadsAstcAndLogsSelectionChain() throws Exception {
        EngineLogger logger = new EngineLogger();
        logger.setConsoleOutputEnabled(false);
        GpuFormatNegotiator.Capabilities gles = new GpuFormatNegotiator.Capabilities(
                GpuFormatNegotiator.Api.OPENGL_ES, 3, 0, Set.of("GL_KHR_texture_compression_astc_ldr"));

        GpuFormatNegotiator.Selection sel = new GpuFormatNegotiator(logger)
                .load(archiveWithAllVariants(), "textures/bg", gles);

        assertEquals(GpuFormatNegotiator.TextureFormat.ASTC, sel.format());
        assertEquals("textures/bg.astc.ktx", sel.path());
        assertArrayEquals("astc".getBytes(java.nio.charset.StandardCharsets.UTF_8), sel.data());
        assertEquals(List.of(
                "Verhandlung für 'textures/bg' auf OPENGL_ES 3.0",
                "BC7: übersprungen (GL_ARB/EXT_texture_compression_bptc fehlt)",
                "S3TC: übersprungen (GL_EXT_texture_compression_s3tc fehlt)",
                "ASTC: gewählt (textures/bg.astc.ktx, 4 Bytes)"), loggedChain(logger));
        assertEquals(loggedChain(logger), sel.chain());
    }

    @Test
    void glesWithoutS3tcAndAstcLoadsEtc2() throws Exception {
        EngineLogger logger = new EngineLogger();
        logger.setConsoleOutputEnabled(false);
        GpuFormatNegotiator.Capabilities gles = new GpuFormatNegotiator.Capabilities(
                GpuFormatNegotiator.Api.OPENGL_ES, 3, 0, Set.of());

        GpuFormatNegotiator.Selection sel = new GpuFormatNegotiator(logger)
                .load(archiveWithAllVariants(), "textures/bg", gles);

        assertEquals(GpuFormatNegotiator.TextureFormat.ETC2, sel.format());
        assertEquals(List.of(
                "Verhandlung für 'textures/bg' auf OPENGL_ES 3.0",
                "BC7: übersprungen (GL_ARB/EXT_texture_compression_bptc fehlt)",
                "S3TC: übersprungen (GL_EXT_texture_compression_s3tc fehlt)",
                "ASTC: übersprungen (GL_KHR_texture_compression_astc_ldr fehlt)",
                "ETC2: gewählt (textures/bg.etc2.ktx, 4 Bytes)"), loggedChain(logger));
    }

    @Test
    void missingArchiveVariantFallsThroughToNextSupportedFormat() throws Exception {
        InMemoryVfsSource archive = archiveWithAllVariants();
        archive.delete("textures/bg.astc.ktx");
        GpuFormatNegotiator.Capabilities gles32 = new GpuFormatNegotiator.Capabilities(
                GpuFormatNegotiator.Api.OPENGL_ES, 3, 2, Set.of());

        GpuFormatNegotiator.Selection sel = new GpuFormatNegotiator(null).load(archive, "textures/bg", gles32);

        assertEquals(GpuFormatNegotiator.TextureFormat.ETC2, sel.format());
        assertEquals("ASTC: unterstützt, Variante fehlt im Archiv (textures/bg.astc.ktx)", sel.chain().get(3));
    }

    @Test
    void desktopPrefersBc7ThenS3tcAndFallsBackToPng() throws Exception {
        GpuFormatNegotiator negotiator = new GpuFormatNegotiator(null);
        GpuFormatNegotiator.Capabilities gl46 = new GpuFormatNegotiator.Capabilities(
                GpuFormatNegotiator.Api.OPENGL, 4, 6, Set.of("GL_EXT_texture_compression_s3tc"));
        GpuFormatNegotiator.Capabilities gl41 = new GpuFormatNegotiator.Capabilities(
                GpuFormatNegotiator.Api.OPENGL, 4, 1, Set.of("GL_EXT_texture_compression_s3tc"));
        GpuFormatNegotiator.Capabilities bare = new GpuFormatNegotiator.Capabilities(
                GpuFormatNegotiator.Api.OPENGL, 3, 3, Set.of());

        assertEquals(GpuFormatNegotiator.TextureFormat.BC7,
                negotiator.load(archiveWithAllVariants(), "textures/bg", gl46).format());
        assertEquals(GpuFormatNegotiator.TextureFormat.S3TC,
                negotiator.load(archiveWithAllVariants(), "textures/bg", gl41).format());
        assertEquals(GpuFormatNegotiator.TextureFormat.RGBA8,
                negotiator.load(archiveWithAllVariants(), "textures/bg", bare).format());
        assertEquals(List.of(GpuFormatNegotiator.TextureFormat.RGBA8), GpuFormatNegotiator.supportedChain(bare));
        assertThrows(NoSuchFileException.class,
                () -> negotiator.load(new InMemoryVfsSource("leer"), "textures/bg", bare));
    }
}
