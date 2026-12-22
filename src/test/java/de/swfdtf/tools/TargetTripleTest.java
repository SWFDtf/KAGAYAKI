package de.swfdtf.tools;

import de.swfdtf.core.Gl33RenderDevice;
import de.swfdtf.core.Gles3RenderDevice;
import de.swfdtf.core.ShaderDialect;
import de.swfdtf.core.WebGl2RenderDevice;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5426}: Parser deckt alle fünf Tripel ab; {@code buildTarget -Ptarget=web-wasm32}
 * (über {@link TargetBuildPlanner}) wählt ausschließlich Web-kompatible Module.
 */
class TargetTripleTest {

    @TempDir
    Path tmp;

    @ParameterizedTest
    @CsvSource({
        "macos-aarch64, MACOS, AARCH64, natives-macos-arm64, GLSL_330_CORE",
        "linux-x86_64, LINUX, X86_64, natives-linux, GLSL_330_CORE",
        "windows-x86_64, WINDOWS, X86_64, natives-windows, GLSL_330_CORE",
        "web-wasm32, WEB, WASM32, '', GLSL_300_ES_WEBGL2",
        "android-arm64, ANDROID, ARM64, jniLibs/arm64-v8a, GLSL_300_ES"
    })
    void parsesAllFiveTriples(String text, TargetTriple.Os os, TargetTriple.Arch arch, String natives,
                              ShaderDialect dialect) {
        TargetTriple triple = TargetTriple.parse(text);
        assertEquals(os, triple.os());
        assertEquals(arch, triple.arch());
        assertEquals(text, triple.id());
        assertEquals(triple, TargetTriple.parse(" " + text.toUpperCase(java.util.Locale.ROOT) + " "));
        assertEquals(natives.isEmpty() ? Optional.empty() : Optional.of(natives), triple.nativesClassifier());
        assertEquals(dialect, triple.shaderDialect());
        assertTrue(triple.modules().contains(BuildModule.ENGINE_CORE));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "web", "macos-", "-x86_64", "beos-x86_64", "macos-mips", "web-x86_64",
        "android-aarch64", "linux-wasm32"})
    void rejectsInvalidTriples(String text) {
        assertThrows(IllegalArgumentException.class, () -> TargetTriple.parse(text));
    }

    @Test
    void backendsFollowTheTarget() {
        assertEquals(Gl33RenderDevice.class, TargetTriple.parse("macos-aarch64").renderBackend());
        assertEquals(Gles3RenderDevice.class, TargetTriple.parse("android-arm64").renderBackend());
        assertEquals(WebGl2RenderDevice.class, TargetTriple.parse("web-wasm32").renderBackend());
    }

    @Test
    void webPlanSelectsOnlyWebCompatibleModules() throws IOException {
        TargetTriple web = TargetTriple.parse("web-wasm32");
        TargetBuildPlanner.Plan plan = TargetBuildPlanner.plan(web);
        assertFalse(plan.modules().isEmpty());
        for (BuildModule module : plan.modules()) {
            assertTrue(module.supportedOs().contains(TargetTriple.Os.WEB), module + " ist nicht web-kompatibel");
        }
        for (BuildModule module : BuildModule.values()) {
            assertEquals(module.supports(web), plan.modules().contains(module), module.id());
        }
        assertFalse(plan.modules().contains(BuildModule.LWJGL_GLFW));
        assertFalse(plan.modules().contains(BuildModule.JAVA_BLOCK_COMPILER));
        assertFalse(plan.modules().contains(BuildModule.RENDER_GL33));

        TargetBuildPlanner.main(new String[] {"web-wasm32", tmp.toString()});
        Properties props = new Properties();
        props.load(new StringReader(Files.readString(
                tmp.resolve("web-wasm32").resolve(TargetBuildPlanner.PLAN_FILE), StandardCharsets.UTF_8)));
        assertEquals("web-wasm32", props.getProperty("target"));
        assertEquals("", props.getProperty("natives"));
        assertEquals("WebGl2RenderDevice", props.getProperty("renderBackend"));
        List<String> ids = Arrays.asList(props.getProperty("modules").split(","));
        assertEquals(plan.modules().stream().map(BuildModule::id).toList(), ids);
        assertTrue(ids.contains("render-webgl2"));
        assertTrue(ids.stream().noneMatch(id -> id.startsWith("lwjgl-")));
    }

    @Test
    void desktopPlanKeepsNativeModulesAndGradleTaskIsWired() throws IOException {
        TargetBuildPlanner.Plan plan = TargetBuildPlanner.plan(TargetTriple.parse("linux-x86_64"));
        assertTrue(plan.modules().contains(BuildModule.LWJGL_GLFW));
        assertFalse(plan.modules().contains(BuildModule.RENDER_WEBGL2));
        assertThrows(IllegalArgumentException.class, () -> TargetBuildPlanner.main(new String[] {"web-wasm32"}));

        Path root = Path.of("").toAbsolutePath();
        while (!Files.isRegularFile(root.resolve("build.gradle"))) {
            root = root.getParent();
        }
        Path buildGradle = root.resolve("build.gradle");
        String gradle = Files.readString(buildGradle, StandardCharsets.UTF_8);
        assertTrue(gradle.contains("tasks.register('buildTarget', JavaExec)"));
        assertTrue(gradle.contains("de.swfdtf.tools.TargetBuildPlanner"));
    }
}
