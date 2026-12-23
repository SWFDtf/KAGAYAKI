package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FxBundleArchiveTest {

    @TempDir
    Path dir;

    private static Map<String, byte[]> sampleEntries() {
        Map<String, byte[]> entries = new LinkedHashMap<>();
        entries.put("shaders/bloom.glsl", "void main() { gl_FragColor = vec4(1.0); }".getBytes(StandardCharsets.UTF_8));
        entries.put("lut/warm.bin", new byte[] {1, 2, 3, 4});
        entries.put("noise/grain.bin", new byte[] {9, 8, 7});
        entries.put("graph.json", "{\"nodes\":[]}".getBytes(StandardCharsets.UTF_8));
        return entries;
    }

    @Test
    void bundleRoundTripsWhenUntouched() throws IOException {
        Path file = dir.resolve("warm.kfx");
        FxBundleArchive.write(file, sampleEntries());
        Map<String, byte[]> loaded = FxBundleArchive.read(file);
        assertEquals(sampleEntries().keySet(), loaded.keySet());
        assertArrayEquals(new byte[] {1, 2, 3, 4}, loaded.get("lut/warm.bin"));
    }

    @Test
    void tamperedShaderIsRejectedWithDiagnosticCode() throws IOException {
        Path original = dir.resolve("orig.kfx");
        FxBundleArchive.write(original, sampleEntries());
        Path tampered = dir.resolve("tampered.kfx");
        rewriteWithChangedEntry(original, tampered, "shaders/bloom.glsl",
                "void main() { gl_FragColor = vec4(0.0); }".getBytes(StandardCharsets.UTF_8));
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> FxBundleArchive.read(tampered));
        assertTrue(ex.getMessage().contains(FxBundleArchive.DIAGNOSTIC_CODE), ex.getMessage());
        assertTrue(ex.getMessage().contains("shaders/bloom.glsl"), ex.getMessage());
    }

    @Test
    void missingManifestAndUnlistedEntryAreRejected() throws IOException {
        Path noManifest = dir.resolve("nomanifest.kfx");
        try (OutputStream out = Files.newOutputStream(noManifest); ZipOutputStream zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry("graph.json"));
            zip.write(new byte[] {1});
            zip.closeEntry();
        }
        IllegalStateException missing = assertThrows(IllegalStateException.class,
                () -> FxBundleArchive.read(noManifest));
        assertTrue(missing.getMessage().contains(FxBundleArchive.DIAGNOSTIC_CODE));

        Path extra = dir.resolve("extra.kfx");
        FxBundleArchive.write(extra, sampleEntries());
        Path injected = dir.resolve("injected.kfx");
        rewriteWithChangedEntry(extra, injected, "injected.glsl", new byte[] {0});
        IllegalStateException unlisted = assertThrows(IllegalStateException.class,
                () -> FxBundleArchive.read(injected));
        assertTrue(unlisted.getMessage().contains(FxBundleArchive.DIAGNOSTIC_CODE));
    }

    @Test
    void pathTraversalNamesAreRejectedOnWrite() {
        Map<String, byte[]> bad = new LinkedHashMap<>();
        bad.put("../evil.glsl", new byte[] {1});
        assertThrows(IllegalArgumentException.class, () -> FxBundleArchive.write(dir.resolve("x.kfx"), bad));
    }

    /**
     * Kopiert ein Paket und ersetzt einen Eintrag, ohne das Manifest anzupassen. Ist der Name neu, wird er
     * zusätzlich angehängt.
     */
    private static void rewriteWithChangedEntry(Path source, Path target, String name, byte[] content)
            throws IOException {
        Map<String, byte[]> all = new LinkedHashMap<>();
        try (ZipInputStream in = new ZipInputStream(Files.newInputStream(source))) {
            ZipEntry entry;
            while ((entry = in.getNextEntry()) != null) {
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                in.transferTo(bytes);
                all.put(entry.getName(), bytes.toByteArray());
            }
        }
        all.put(name, content);
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(target))) {
            for (Map.Entry<String, byte[]> e : all.entrySet()) {
                zip.putNextEntry(new ZipEntry(e.getKey()));
                zip.write(e.getValue());
                zip.closeEntry();
            }
        }
    }
}
