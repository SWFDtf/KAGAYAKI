package de.swfdtf.core;

import com.google.gson.Gson;
import de.swfdtf.core.api.IsolatedPlugin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #2822}: Zwei Plugins mit inkompatiblen Gson-Versionen laufen in je einem eigenen
 * {@link ModuleLayer} kollisionsfrei parallel.
 *
 * <p>Plugin „alpha“ bringt das echte Gson 2.11.0 (Modul {@code com.google.gson}, aus dem Test-Klassenpfad) mit und
 * nutzt {@code JsonParser.parseString} (erst seit 2.8.6). Plugin „legacy“ bringt ein eigenes Modul gleichen Namens
 * {@code com.google.gson} in Version 1.7.2 mit, dessen API damit inkompatibel ist (kein {@code JsonParser}, dafür
 * {@code Gson.legacyVersion()}). Gegen die jeweils andere Version würden beide Plugins mit
 * {@code NoClassDefFoundError}/{@code NoSuchMethodError} scheitern.</p>
 */
class PluginModuleLayerIsolationTest {

    private static final String LEGACY_GSON_SOURCE = """
            package com.google.gson;
            public final class Gson {
                public static String legacyVersion() { return "1.7.2"; }
                public String toJson(Object value) { return "legacy<" + value + ">"; }
            }
            """;

    @TempDir
    Path work;

    @Test
    void twoPluginsWithIncompatibleGsonVersionsRunInParallelWithoutCollision() throws Exception {
        Path realGson = Path.of(Gson.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        Path legacyGson = PluginTestModules.compileModuleJar(work, "com.google.gson", Map.of(
                "module-info.java", "module com.google.gson { exports com.google.gson; }",
                "com/google/gson/Gson.java", LEGACY_GSON_SOURCE), List.of(), false);

        Path alphaJar = PluginTestModules.compileModuleJar(work, "plugin.alpha", Map.of(
                "module-info.java", "module plugin.alpha { requires com.google.gson; }",
                "plugin/alpha/AlphaPlugin.java", PluginTestModules.pluginSource("plugin.alpha", "AlphaPlugin",
                        "int n = com.google.gson.JsonParser.parseString(\"{\\\"n\\\":\" + command + \"}\")"
                                + ".getAsJsonObject().get(\"n\").getAsInt();\n"
                                + "return new com.google.gson.Gson().toJson(java.util.Map.of(\"twice\", n * 2));")
        ), List.of(realGson), true);
        Path legacyJar = PluginTestModules.compileModuleJar(work, "plugin.legacy", Map.of(
                "module-info.java", "module plugin.legacy { requires com.google.gson; }",
                "plugin/legacy/LegacyPlugin.java", PluginTestModules.pluginSource("plugin.legacy", "LegacyPlugin",
                        "return com.google.gson.Gson.legacyVersion() + \":\" "
                                + "+ new com.google.gson.Gson().toJson(command);")
        ), List.of(legacyGson), true);

        Path plugins = work.resolve("plugins");
        PluginTestModules.pluginDir(plugins, "alpha", "plugin.alpha", "plugin.alpha.AlphaPlugin", "",
                alphaJar, realGson);
        PluginTestModules.pluginDir(plugins, "legacy", "plugin.legacy", "plugin.legacy.LegacyPlugin", "",
                legacyJar, legacyGson);

        EngineLogger logger = new EngineLogger();
        try (PluginModuleLayerLoader loader = new PluginModuleLayerLoader(logger)) {
            List<PluginModuleLayerLoader.LoadedPlugin> loaded = loader.loadAll(plugins);
            assertEquals(2, loaded.size());
            PluginModuleLayerLoader.LoadedPlugin alpha = loader.get("alpha");
            PluginModuleLayerLoader.LoadedPlugin legacy = loader.get("legacy");

            // Eigene Schichten mit eigenem Lader; gleichnamige Module in verschiedenen Versionen.
            assertNotSame(alpha.layer(), legacy.layer());
            assertNotSame(alpha.classLoader(), legacy.classLoader());
            Module alphaGson = alpha.layer().findModule("com.google.gson").orElseThrow();
            Module legacyGsonModule = legacy.layer().findModule("com.google.gson").orElseThrow();
            assertEquals("2.11.0", alphaGson.getDescriptor().rawVersion().orElse("?"));
            assertTrue(legacyGsonModule.getDescriptor().rawVersion().isEmpty());
            Class<?> alphaGsonClass = alpha.loadVisibleClass("com.google.gson.Gson");
            Class<?> legacyGsonClass = legacy.loadVisibleClass("com.google.gson.Gson");
            assertNotSame(alphaGsonClass, legacyGsonClass);
            assertNotSame(Gson.class, alphaGsonClass, "Host-Gson darf nicht in das Plugin durchsickern");
            assertNotSame(Gson.class, legacyGsonClass);
            assertSame(alphaGson, alphaGsonClass.getModule());
            assertThrows(ClassNotFoundException.class, () -> legacy.loadVisibleClass("com.google.gson.JsonParser"));

            // Explizite Kanten: nur de.swfdtf.core.api ist sichtbar, Engine-Interna nicht.
            assertSame(IsolatedPlugin.class, alpha.loadVisibleClass(IsolatedPlugin.class.getName()));
            assertThrows(ClassNotFoundException.class, () -> alpha.loadVisibleClass(EngineLogger.class.getName()));
            assertTrue(alpha.module().canRead(IsolatedPlugin.class.getModule()));
            assertTrue(alpha.module().isExported("plugin.alpha", PluginModuleLayerLoader.class.getModule()));
            assertTrue(!alpha.module().isExported("plugin.alpha"), "Einstiegspaket nur dem Host exportiert");

            // Parallelbetrieb: beide Plugins gleichzeitig unter Last.
            int iterations = 2_000;
            CountDownLatch startSignal = new CountDownLatch(1);
            ExecutorService pool = Executors.newFixedThreadPool(4);
            try {
                Future<Integer> alphaRun = pool.submit(() -> {
                    startSignal.await();
                    int ok = 0;
                    for (int i = 0; i < iterations; i++) {
                        if (("{\"twice\":" + (2 * i) + "}").equals(alpha.plugin().invoke(Integer.toString(i)))) {
                            ok++;
                        }
                    }
                    return ok;
                });
                Future<Integer> legacyRun = pool.submit(() -> {
                    startSignal.await();
                    int ok = 0;
                    for (int i = 0; i < iterations; i++) {
                        if (("1.7.2:legacy<" + i + ">").equals(legacy.plugin().invoke(Integer.toString(i)))) {
                            ok++;
                        }
                    }
                    return ok;
                });
                startSignal.countDown();
                assertEquals(iterations, alphaRun.get(60, TimeUnit.SECONDS));
                assertEquals(iterations, legacyRun.get(60, TimeUnit.SECONDS));
            } finally {
                pool.shutdownNow();
            }
            // Der Host nutzt weiterhin seine eigene Gson-Version.
            assertEquals("{\"k\":1}", new Gson().toJson(Map.of("k", 1)));
        }
    }

    @Test
    void duplicatePluginIdsAndMissingEntryClassesAreRejected() throws Exception {
        Path jar = PluginTestModules.compileModuleJar(work, "plugin.solo", Map.of(
                "module-info.java", "module plugin.solo { }",
                "plugin/solo/SoloPlugin.java", PluginTestModules.pluginSource("plugin.solo", "SoloPlugin",
                        "return \"solo:\" + command;")), List.of(), true);
        Path plugins = work.resolve("plugins");
        Path dir = PluginTestModules.pluginDir(plugins, "solo", "plugin.solo", "plugin.solo.SoloPlugin", "", jar);
        Path broken = PluginTestModules.pluginDir(work.resolve("other"), "broken", "plugin.solo",
                "plugin.solo.Missing", "", jar);
        try (PluginModuleLayerLoader loader = new PluginModuleLayerLoader(new EngineLogger())) {
            assertEquals("solo:x", loader.load(dir).plugin().invoke("x"));
            assertThrows(IllegalStateException.class, () -> loader.load(dir));
            assertThrows(IllegalStateException.class, () -> loader.load(broken));
            assertEquals(1, loader.plugins().size());
        }
    }
}
