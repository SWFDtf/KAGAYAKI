package de.swfdtf.graphics;

import de.swfdtf.graphics.ShaderTranspiler.CompiledStage;
import de.swfdtf.graphics.ShaderTranspiler.ProgramSource;
import de.swfdtf.graphics.SpirvReflector.Binding;
import de.swfdtf.graphics.SpirvReflector.DescriptorType;
import de.swfdtf.graphics.SpirvReflector.PushConstantRange;
import de.swfdtf.graphics.SpirvReflector.Reflection;
import de.swfdtf.graphics.SpirvReflector.SpecConstant;
import de.swfdtf.graphics.SpirvReflector.SpecKind;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Ziel {@code #4640}: SPIR-V-Reflection ohne externe Bibliothek. Belege: ein echtes {@code glslc}-Modul mit allen
 * Descriptor-Arten, Push-Constants und Specialization-Constants (eingecheckt), die {@code glslc}-Module der
 * Layout-Tests und alle Engine-Shader-Stufen aus {@link ShaderTranspiler#engineCoreShaders()}, deren Reflection
 * gegen eine unabhängig aus dem GLSL-Quelltext (Regex auf die {@code layout(...)}-Deklarationen) abgeleitete
 * Referenz verglichen wird.
 */
class SpirvReflectorTest {

    private static byte[] module(String resource) throws IOException {
        try (InputStream in = SpirvReflectorTest.class.getResourceAsStream(resource)) {
            assertTrue(in != null, resource);
            return in.readAllBytes();
        }
    }

    @Test
    void reflectsAllDescriptorTypesPushConstantsAndSpecConstantsOfARealModule() throws IOException {
        Reflection r = SpirvReflector.reflect(module("/shaders/reflector_test.spv"));
        assertEquals(List.of("main"), r.entryPoints());
        assertEquals(SpirvReflector.STAGE_FRAGMENT, r.stages());
        int f = SpirvReflector.STAGE_FRAGMENT;
        assertEquals(List.of(
                new Binding(0, 0, DescriptorType.COMBINED_IMAGE_SAMPLER, 1, "uAlbedo", f),
                new Binding(0, 2, DescriptorType.UNIFORM_BUFFER, 1, "globals", f),
                new Binding(1, 0, DescriptorType.SAMPLED_IMAGE, 1, "uTex", f),
                new Binding(1, 1, DescriptorType.SAMPLER, 1, "uSamp", f),
                new Binding(1, 3, DescriptorType.STORAGE_IMAGE, 1, "uStore", f),
                new Binding(2, 0, DescriptorType.STORAGE_BUFFER, 1, "mats", f),
                new Binding(2, 1, DescriptorType.COMBINED_IMAGE_SAMPLER, 4, "uArr", f)), r.bindings());
        // Push { vec4 a; mat4 m; float f; }: 16 + 64 + 4 = 84 Bytes ab Offset 0.
        assertEquals(List.of(new PushConstantRange(0, 84, f, "pc")), r.pushConstants());
        assertEquals(List.of(
                new SpecConstant(0, SpecKind.INT, 32, 4, "kTaps"),
                new SpecConstant(3, SpecKind.FLOAT, 32, Float.floatToIntBits(1.5f), "kScale"),
                new SpecConstant(5, SpecKind.BOOL, 32, 1, "kFlag")), r.specConstants());
        assertEquals(4, r.specConstants().get(0).defaultValue());
        assertEquals(1.5f, r.specConstants().get(1).defaultValue());
        assertEquals(true, r.specConstants().get(2).defaultValue());
    }

    @Test
    void reflectsBlocksOfTheLayoutTestModulesInBothVulkanVersions() throws IOException {
        for (String resource : new String[]{"/shaders/uniform_layout_test_vk10.spv",
            "/shaders/uniform_layout_test_vk12.spv"}) {
            Reflection r = SpirvReflector.reflect(module(resource));
            assertEquals(List.of(
                    new Binding(0, 0, DescriptorType.UNIFORM_BUFFER, 1, "material", SpirvReflector.STAGE_FRAGMENT),
                    new Binding(0, 1, DescriptorType.STORAGE_BUFFER, 1, "particles",
                            SpirvReflector.STAGE_FRAGMENT)), r.bindings(), resource);
            assertTrue(r.pushConstants().isEmpty());
            assertTrue(r.specConstants().isEmpty());
        }
    }

    @Test
    void jsonIsDeterministicAndParsesBackWithTheSameContent() throws IOException {
        Reflection r = SpirvReflector.reflect(module("/shaders/reflector_test.spv"));
        String json = r.toJson();
        assertEquals(json, SpirvReflector.reflect(module("/shaders/reflector_test.spv")).toJson());
        com.google.gson.JsonObject root = com.google.gson.JsonParser.parseString(json).getAsJsonObject();
        assertEquals(7, root.getAsJsonArray("bindings").size());
        assertEquals(84, root.getAsJsonArray("pushConstants").get(0).getAsJsonObject().get("size").getAsInt());
        assertEquals(3, root.getAsJsonArray("specConstants").size());
    }

    @Test
    void rejectsInvalidModules() {
        assertThrows(SpirvReflector.SpirvFormatException.class, () -> SpirvReflector.reflect(new byte[8]));
        assertThrows(SpirvReflector.SpirvFormatException.class,
                () -> SpirvReflector.reflect(new int[]{0xDEADBEEF, 0, 0, 0, 0}));
        // gültiger Header, aber Instruktion mit Wortzahl 0
        assertThrows(SpirvReflector.SpirvFormatException.class,
                () -> SpirvReflector.reflect(new int[]{0x07230203, 0x10000, 0, 1, 0, 0}));
    }

    private static final Pattern DECL = Pattern.compile(
            "layout\\s*\\(([^)]*)\\)\\s*(?:readonly\\s+|writeonly\\s+|restrict\\s+|coherent\\s+)*"
                    + "(uniform|buffer)\\s+(?:readonly\\s+|writeonly\\s+|restrict\\s+|coherent\\s+)*(\\w+)\\s*"
                    + "(\\w*)\\s*(\\[\\s*(\\d+)\\s*\\])?\\s*[;{]");
    private static final Pattern SET = Pattern.compile("set\\s*=\\s*(\\d+)");
    private static final Pattern BINDING = Pattern.compile("binding\\s*=\\s*(\\d+)");

    /** Erwartung aus dem GLSL-Text: {@code set:binding -> TYP}. */
    private static Map<String, DescriptorType> expectedFromSource(String glsl) {
        Map<String, DescriptorType> out = new TreeMap<>();
        Matcher m = DECL.matcher(glsl);
        while (m.find()) {
            Matcher set = SET.matcher(m.group(1));
            Matcher binding = BINDING.matcher(m.group(1));
            if (!binding.find()) {
                continue;
            }
            int s = set.find() ? Integer.parseInt(set.group(1)) : 0;
            String kind = m.group(2);
            String type = m.group(3);
            DescriptorType t;
            if (type.matches("[iu]?sampler.*")) {
                t = DescriptorType.COMBINED_IMAGE_SAMPLER;
            } else if (type.matches("[iu]?image.*")) {
                t = DescriptorType.STORAGE_IMAGE;
            } else {
                t = kind.equals("buffer") ? DescriptorType.STORAGE_BUFFER : DescriptorType.UNIFORM_BUFFER;
            }
            out.put(s + ":" + binding.group(1), t);
        }
        return out;
    }

    @Test
    void engineShadersMatchTheSourceDerivedReference() throws IOException, InterruptedException {
        Path glslc = ShaderGraphCompiler.findGlslc().orElse(null);
        assumeTrue(glslc != null, "glslc nicht im PATH");
        Path dir = Files.createTempDirectory("kagayaki-reflect");
        List<String> problems = new ArrayList<>();
        int stages = 0;
        int bindingsTotal = 0;
        try {
            for (ProgramSource program : ShaderTranspiler.engineCoreShaders()) {
                for (CompiledStage stage : ShaderTranspiler.compile(program, ShaderTranspiler.Target.VULKAN)) {
                    Path src = dir.resolve(stage.name() + "." + stage.stage().extension());
                    Path spv = dir.resolve(stage.name() + "." + stage.stage().extension() + ".spv");
                    Files.writeString(src, stage.glsl(), StandardCharsets.UTF_8);
                    Process p = new ProcessBuilder(glslc.toString(), "--target-env=vulkan1.2", src.toString(), "-o",
                            spv.toString()).redirectErrorStream(true).start();
                    String log = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
                    assertTrue(p.waitFor(60, TimeUnit.SECONDS) && p.exitValue() == 0,
                            stage.name() + " (" + stage.stage() + "): " + log);
                    Reflection r = SpirvReflector.reflect(Files.readAllBytes(spv));
                    Map<String, DescriptorType> expected = expectedFromSource(stage.glsl());
                    Map<String, DescriptorType> actual = new TreeMap<>();
                    r.bindings().forEach(b -> actual.put(b.set() + ":" + b.binding(), b.type()));
                    if (!expected.equals(actual)) {
                        problems.add(stage.name() + "." + stage.stage() + ": erwartet " + expected + ", reflektiert "
                                + actual);
                    }
                    stages++;
                    bindingsTotal += actual.size();
                }
            }
        } finally {
            try (var files = Files.list(dir)) {
                for (Path f : files.toList()) {
                    Files.deleteIfExists(f);
                }
            }
            Files.deleteIfExists(dir);
        }
        System.out.println("[#4640] " + stages + " Engine-Shader-Stufen reflektiert, " + bindingsTotal + " Bindings");
        assertTrue(problems.isEmpty(), String.join("\n", problems));
        assertFalse(stages == 0);
    }
}
