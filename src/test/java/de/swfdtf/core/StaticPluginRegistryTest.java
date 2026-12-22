package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests zu {@code #5550}: feste Plugin-Liste ohne {@link java.util.ServiceLoader} und ohne Reflexion.
 */
class StaticPluginRegistryTest {

    /** Minimales Plugin mit fester Kennung. */
    private record SamplePlugin(String id) implements EnginePlugin {
        @Override
        public String displayName() {
            return id;
        }

        @Override
        public String version() {
            return "1.0.0";
        }
    }

    @Test
    void instantiatesPluginsInDeclaredOrder() {
        StaticPluginRegistry registry = StaticPluginRegistry.of(List.of(
                () -> new SamplePlugin("alpha"),
                () -> new SamplePlugin("beta")));
        List<EnginePlugin> plugins = registry.instantiate();
        assertEquals(List.of("alpha", "beta"), plugins.stream().map(EnginePlugin::id).toList());
    }

    @Test
    void registerAllPutsEveryPluginIntoThePluginRegistry() {
        EngineAPI api = new EngineAPI(EngineConfig.defaults());
        api.getLogger().setConsoleOutputEnabled(false);
        PluginRegistry plugins = new PluginRegistry(api);
        StaticPluginRegistry registry = StaticPluginRegistry.of(List.of(
                () -> new SamplePlugin("alpha"),
                () -> new SamplePlugin("beta")));
        assertEquals(2, registry.registerAll(plugins));
        assertTrue(plugins.findPlugin("alpha").isPresent());
        assertTrue(plugins.findPlugin("beta").isPresent());
    }

    @Test
    void duplicateAndBlankIdentifiersAreRejectedBeforeRegistration() {
        StaticPluginRegistry duplicate = StaticPluginRegistry.of(List.of(
                () -> new SamplePlugin("same"),
                () -> new SamplePlugin("same")));
        assertThrows(IllegalStateException.class, duplicate::instantiate);
        StaticPluginRegistry blank = StaticPluginRegistry.of(List.of(() -> new SamplePlugin(" ")));
        assertThrows(IllegalStateException.class, blank::instantiate);
    }

    @Test
    void nullFactoriesAreRejected() {
        assertThrows(NullPointerException.class, () -> StaticPluginRegistry.of(null));
        List<Supplier<? extends EnginePlugin>> withNull = new ArrayList<>();
        withNull.add(null);
        assertThrows(NullPointerException.class, () -> StaticPluginRegistry.of(withNull));
    }

    @Test
    void registrySourceUsesNoReflectionOrServiceLookup() throws IOException {
        List<String> codeLines = Files.readAllLines(Path.of("src/main/java/de/swfdtf/core/StaticPluginRegistry.java"))
                .stream()
                .map(String::trim)
                .filter(line -> !line.startsWith("*") && !line.startsWith("/*") && !line.startsWith("//"))
                .toList();
        String code = String.join("\n", codeLines);
        assertFalse(code.contains("ServiceLoader"), "ServiceLoader im AOT-Pfad");
        assertFalse(code.contains("forName"), "Class.forName im AOT-Pfad");
        assertFalse(code.contains("java.lang.reflect"), "Reflexion im AOT-Pfad");
    }
}
