package de.swfdtf.graphics;

import de.swfdtf.graphics.SamplerCache.AddressMode;
import de.swfdtf.graphics.SamplerCache.CompareOp;
import de.swfdtf.graphics.SamplerCache.Description;
import de.swfdtf.graphics.SamplerCache.Filter;
import de.swfdtf.graphics.SamplerCache.MipmapMode;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #4647}: Das Laden von 5000 Materialien erzeugt weniger als 64 eindeutige Sampler; das Limit von 4000
 * (bzw. {@code maxSamplerAllocationCount}) wird nie überschritten.
 */
class SamplerCacheTest {

    private static final class CountingBackend implements SamplerCache.Backend {
        final AtomicInteger created = new AtomicInteger();
        final AtomicInteger live = new AtomicInteger();

        @Override
        public long create(Description description) {
            live.incrementAndGet();
            return created.incrementAndGet();
        }

        @Override
        public void destroy(long handle) {
            live.decrementAndGet();
        }
    }

    private static Description material(Random rnd) {
        // Realistische Materialvielfalt: wenige Stil-Presets, aber krumme Anisotropiewerte aus Import-Einstellungen.
        Filter[] filters = {Filter.NEAREST, Filter.LINEAR};
        AddressMode[] modes = {AddressMode.REPEAT, AddressMode.CLAMP_TO_EDGE, AddressMode.MIRRORED_REPEAT};
        int preset = rnd.nextInt(6);
        Filter f = filters[preset % 2 == 0 ? 1 : rnd.nextInt(2)];
        AddressMode m = modes[preset % 3];
        float aniso = 1f + rnd.nextFloat() * 15.99f;
        CompareOp cmp = preset == 5 ? CompareOp.LESS_OR_EQUAL : CompareOp.NONE;
        return new Description(f, f, f == Filter.LINEAR ? MipmapMode.LINEAR : MipmapMode.NEAREST, m, m, m, aniso, cmp);
    }

    @Test
    void fiveThousandMaterialsShareFewerThan64Samplers() {
        CountingBackend backend = new CountingBackend();
        Random rnd = new Random(4647);
        try (SamplerCache cache = new SamplerCache(backend, 4000)) {
            Set<Integer> used = new HashSet<>();
            for (int i = 0; i < 5000; i++) {
                used.add(cache.acquire(material(rnd)));
            }
            assertEquals(5000, cache.requestCount());
            assertTrue(cache.uniqueCount() < 64, "eindeutige Sampler: " + cache.uniqueCount());
            assertEquals(cache.uniqueCount(), backend.created.get(), "Backend erzeugt genau die eindeutigen Objekte");
            assertEquals(used.size(), cache.uniqueCount());
            assertEquals(0, cache.fallbackCount());
            System.out.println("5000 Materialien -> " + cache.uniqueCount() + " Sampler");
        }
        assertEquals(0, backend.live.get(), "close() zerstört alle Sampler");
    }

    @Test
    void normalizationMergesEquivalentDescriptions() {
        Description a = new Description(Filter.LINEAR, Filter.LINEAR, MipmapMode.LINEAR, AddressMode.REPEAT,
                AddressMode.REPEAT, AddressMode.REPEAT, 7.9f, CompareOp.NONE);
        Description b = new Description(Filter.LINEAR, Filter.LINEAR, MipmapMode.LINEAR, AddressMode.REPEAT,
                AddressMode.REPEAT, AddressMode.REPEAT, 4.0f, CompareOp.NONE);
        Description nearestAniso = new Description(Filter.NEAREST, Filter.NEAREST, MipmapMode.NEAREST,
                AddressMode.REPEAT, AddressMode.REPEAT, AddressMode.REPEAT, 16f, CompareOp.NONE);
        assertEquals(4f, a.normalized().maxAnisotropy());
        assertEquals(1f, nearestAniso.normalized().maxAnisotropy());
        try (SamplerCache cache = new SamplerCache(new CountingBackend(), 4000)) {
            assertEquals(cache.acquire(a), cache.acquire(b));
            assertEquals(1, cache.uniqueCount());
            assertEquals(cache.handle(0), cache.handle(cache.acquire(b)));
        }
    }

    @Test
    void neverExceedsTheDeviceLimitAndFallsBackToNearestSampler() {
        CountingBackend backend = new CountingBackend();
        try (SamplerCache cache = new SamplerCache(backend, 5000)) {
            assertEquals(4000, cache.limit(), "höchstens 4000 Sampler");
        }
        try (SamplerCache small = new SamplerCache(backend, 5)) {
            assertEquals(5, small.limit(), "Gerätelimit unter 4000 greift");
            AddressMode[] modes = AddressMode.values();
            int[] sampler = new int[20];
            for (int i = 0; i < 20; i++) {
                AddressMode m = modes[i % modes.length];
                Filter f = (i / 4) % 2 == 0 ? Filter.LINEAR : Filter.NEAREST;
                sampler[i] = small.acquire(new Description(f, f, MipmapMode.LINEAR, m, m, m, 1f, CompareOp.NONE));
                assertTrue(small.uniqueCount() <= 5);
            }
            assertEquals(5, small.uniqueCount());
            assertTrue(small.fallbackCount() > 0);
            assertEquals(5, backend.live.get());
            for (int idx : sampler) {
                assertTrue(idx >= 0 && idx < 5);
            }
        }
    }

    @Test
    void manyDistinctDescriptionsStayWithinLimit() {
        CountingBackend backend = new CountingBackend();
        try (SamplerCache cache = new SamplerCache(backend, 4000)) {
            // 9 Compare-Ops x 4 x 4 x 4 Adressmodi x 5 Anisotropien x 2 x 2 x 2 = deutlich mehr als 4000 Kombinationen
            for (CompareOp c : CompareOp.values()) {
                for (AddressMode u : AddressMode.values()) {
                    for (AddressMode v : AddressMode.values()) {
                        for (AddressMode w : AddressMode.values()) {
                            for (float a : new float[] {1, 2, 4, 8, 16}) {
                                for (Filter f : Filter.values()) {
                                    for (MipmapMode m : MipmapMode.values()) {
                                        cache.acquire(new Description(f, f, m, u, v, w, a, c));
                                    }
                                }
                            }
                        }
                    }
                }
            }
            assertEquals(4000, cache.uniqueCount());
            assertEquals(4000, backend.live.get());
            assertTrue(cache.fallbackCount() > 0);
        }
    }

    @Test
    void rejectsInvalidDeviceLimit() {
        assertThrows(IllegalArgumentException.class, () -> new SamplerCache(new CountingBackend(), 0));
    }
}
