package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Reihenfolge und Fehlerisolation von {@link GpuRecipeRegistry} ({@code #5560}). */
class GpuRecipeRegistryTest {

    @Test
    void forgetsAllThenRecreatesInRegistrationOrderAndIsolatesFailures() {
        List<String> log = new ArrayList<>();
        GpuRecipeRegistry registry = new GpuRecipeRegistry();
        registry.register("a", () -> log.add("forget a"), () -> log.add("create a"));
        registry.register("b", () -> log.add("forget b"), () -> {
            throw new IllegalStateException("kaputt");
        });
        registry.register("c", () -> log.add("forget c"), () -> log.add("create c"));
        assertThrows(IllegalArgumentException.class, () -> registry.register("a", () -> { }, () -> { }));

        GpuRecipeRegistry.Report report = registry.restoreAfterContextLoss();

        assertEquals(List.of("forget a", "forget b", "forget c", "create a", "create c"), log);
        assertEquals(List.of("a", "c"), report.restored());
        assertEquals("kaputt", report.failures().get("b"));
        registry.unregister("b");
        assertEquals(List.of("a", "c"), registry.names());
    }
}
