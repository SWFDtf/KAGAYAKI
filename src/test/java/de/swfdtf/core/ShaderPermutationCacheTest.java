package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1644} headless: 64-Bit-Variantenschlüssel, {@code #define}-Spezialisierung und Pre-Warming
 * (echter GPU-Beleg: {@code ShaderPermutationCacheGpuTest}).
 */
class ShaderPermutationCacheTest {

    @Test
    void bitmaskKeysSpecializeTemplatesAndPrewarmAvoidsRuntimeCompiles() {
        long key = ShaderPermutationCache.key(ShaderPermutationCache.Feature.SKINNING,
                ShaderPermutationCache.Feature.FOG);
        assertEquals(0b1001L, key);
        assertEquals("#version 330 core\n#define SKINNING 1\n#define FOG 1\nvoid main() {}\n",
                ShaderPermutationCache.specialize("#version 330 core\nvoid main() {}\n", key));
        assertThrows(IllegalArgumentException.class, () -> ShaderPermutationCache.defines(1L << 40));

        List<String> compiled = new ArrayList<>();
        List<Integer> warmed = new ArrayList<>();
        ShaderPermutationCache.VariantCompiler fake = new ShaderPermutationCache.VariantCompiler() {
            @Override
            public int compile(long k, String vs, String fs) {
                compiled.add(vs);
                return 100 + (int) k;
            }

            @Override
            public void warm(int program) {
                warmed.add(program);
            }

            @Override
            public void destroy(int program) {
            }
        };
        try (ShaderPermutationCache cache = new ShaderPermutationCache("#version 330 core\n", "#version 330 core\n",
                fake)) {
            assertEquals(32, cache.prewarm(LongStream.range(0, 32).boxed().toList()));
            assertEquals(0, cache.prewarm(List.of(3L, 5L)));
            assertEquals(32, warmed.size());
            for (long k = 0; k < 32; k++) {
                assertEquals(100 + k, cache.acquire(k));
            }
            assertEquals(0, cache.runtimeCompiles());
            assertTrue(compiled.get(31).contains("#define ALPHA_TEST 1"));
        }
    }

    @Test
    void cacheMissInRenderLoopIsCountedAsRuntimeCompile() {
        ShaderPermutationCache.VariantCompiler fake = new ShaderPermutationCache.VariantCompiler() {
            @Override
            public int compile(long k, String vs, String fs) {
                return 7;
            }

            @Override
            public void destroy(int program) {
            }
        };
        ShaderPermutationCache cache = new ShaderPermutationCache("v", "f", fake);
        cache.acquire(ShaderPermutationCache.key(ShaderPermutationCache.Feature.TOON));
        cache.acquire(ShaderPermutationCache.key(ShaderPermutationCache.Feature.TOON));
        assertEquals(1, cache.runtimeCompiles());
        assertTrue(cache.contains(ShaderPermutationCache.Feature.TOON.bit()));
    }
}
