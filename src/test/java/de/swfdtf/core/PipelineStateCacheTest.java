package de.swfdtf.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** #5516: {@link PipelineStateCache}. */
class PipelineStateCacheTest {

    @Test
    void persistsPerDeviceAndPrewarms(@TempDir Path temp) throws IOException {
        PipelineStateCache first = PipelineStateCache.open(temp, "gpu-a|1.0");
        first.record(new PipelineStateCache.Description("blur", Map.of("vertex", "v", "fragment", "f")));
        first.record(new PipelineStateCache.Description("broken", Map.of("vertex", "x")));
        first.save();

        PipelineStateCache second = PipelineStateCache.open(temp, "gpu-a|1.0");
        assertEquals(first.descriptions(), second.descriptions());
        List<String> warmed = new ArrayList<>();
        assertEquals(1, second.prewarm(description -> {
            if (description.id().equals("broken")) {
                throw new IllegalStateException("Kompilierfehler");
            }
            warmed.add(description.id());
        }));
        assertEquals(List.of("blur"), warmed);
        assertEquals(1, second.descriptions().size());
        assertTrue(PipelineStateCache.open(temp, "gpu-b|1.0").descriptions().isEmpty());
    }

    @Test
    void discardsCorruptedFiles(@TempDir Path temp) throws IOException {
        PipelineStateCache cache = PipelineStateCache.open(temp, "gpu");
        cache.record(new PipelineStateCache.Description("a", Map.of("fragment", "f")));
        cache.save();
        Path file;
        try (var files = Files.list(temp)) {
            file = files.findFirst().orElseThrow();
        }
        byte[] bytes = Files.readAllBytes(file);
        bytes[bytes.length - 1] ^= 1;
        Files.write(file, bytes);
        assertTrue(PipelineStateCache.open(temp, "gpu").descriptions().isEmpty());
    }
}
