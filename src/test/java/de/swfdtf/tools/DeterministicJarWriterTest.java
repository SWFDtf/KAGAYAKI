package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Prüft {@link DeterministicJarWriter} (#2834): identische Bytes unabhängig von Eingabereihenfolge und Lauf.
 */
class DeterministicJarWriterTest {

    private static final long EPOCH = 1_764_504_000L;

    @TempDir
    Path dir;

    @Test
    void sameEntriesInDifferentOrderYieldBitIdenticalJars() throws Exception {
        Map<String, byte[]> forward = new LinkedHashMap<>();
        forward.put("a/Alpha.class", "alpha".getBytes(StandardCharsets.UTF_8));
        forward.put("b/Beta.class", "beta-beta".getBytes(StandardCharsets.UTF_8));
        forward.put("META-INF/MANIFEST.MF", "Manifest-Version: 1.0\n".getBytes(StandardCharsets.UTF_8));
        Map<String, byte[]> reversed = new LinkedHashMap<>();
        reversed.put("META-INF/MANIFEST.MF", "Manifest-Version: 1.0\n".getBytes(StandardCharsets.UTF_8));
        reversed.put("b/Beta.class", "beta-beta".getBytes(StandardCharsets.UTF_8));
        reversed.put("a/Alpha.class", "alpha".getBytes(StandardCharsets.UTF_8));

        Path first = dir.resolve("first.jar");
        Path second = dir.resolve("second.jar");
        DeterministicJarWriter.write(first, forward, EPOCH);
        DeterministicJarWriter.write(second, reversed, EPOCH);

        assertArrayEquals(Files.readAllBytes(first), Files.readAllBytes(second));
        assertEquals(CycloneDxSbomGenerator.sha256(first), CycloneDxSbomGenerator.sha256(second));
        assertEquals(List.of("META-INF/MANIFEST.MF", "a/Alpha.class", "b/Beta.class"), entryNames(first));
    }

    @Test
    void differentContentChangesHash() throws Exception {
        Path one = dir.resolve("one.jar");
        Path two = dir.resolve("two.jar");
        DeterministicJarWriter.write(one, Map.of("x.txt", new byte[] {1}), EPOCH);
        DeterministicJarWriter.write(two, Map.of("x.txt", new byte[] {2}), EPOCH);
        assertNotEquals(CycloneDxSbomGenerator.sha256(one), CycloneDxSbomGenerator.sha256(two));
    }

    @Test
    void traversalNamesAreRefused() {
        assertThrows(IOException.class, () -> DeterministicJarWriter.write(dir.resolve("bad.jar"),
                Map.of("../escape.txt", new byte[] {1}), EPOCH));
    }

    @Test
    void sourceDateEpochParsesOrFallsBack() {
        assertEquals(EPOCH, DeterministicJarWriter.sourceDateEpoch(String.valueOf(EPOCH), 0L));
        assertEquals(42L, DeterministicJarWriter.sourceDateEpoch(null, 42L));
        assertThrows(IllegalArgumentException.class, () -> DeterministicJarWriter.sourceDateEpoch("12", 0L));
    }

    private static List<String> entryNames(Path jar) throws IOException {
        List<String> names = new ArrayList<>();
        try (ZipInputStream in = new ZipInputStream(Files.newInputStream(jar))) {
            ZipEntry entry;
            while ((entry = in.getNextEntry()) != null) {
                names.add(entry.getName());
            }
        }
        return names;
    }
}
