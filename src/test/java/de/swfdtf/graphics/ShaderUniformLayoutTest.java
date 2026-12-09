package de.swfdtf.graphics;

import de.swfdtf.graphics.ShaderUniformLayout.Block;
import de.swfdtf.graphics.ShaderUniformLayout.GlslType;
import de.swfdtf.graphics.ShaderUniformLayout.Member;
import de.swfdtf.graphics.ShaderUniformLayout.Scalar;
import de.swfdtf.graphics.ShaderUniformLayout.ShaderLayoutException;
import de.swfdtf.graphics.ShaderUniformLayout.Std;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Ziel {@code #1447}: {@code std140}-/{@code std430}-Layouts aus echten {@code glslc}-SPIR-V-Modulen; eine
 * Typabweichung zwischen {@code .vjava}-Material und GLSL-Block wirft {@code KGY-SHD-104} beim Laden.
 */
class ShaderUniformLayoutTest {

    private static final String[] MODULES = {"/shaders/uniform_layout_test_vk10.spv",
        "/shaders/uniform_layout_test_vk12.spv"};

    private static final String MATCHING = """
            define material Stone block Material @->{
                vec4 tint = vec4(1.0, 0.5, 0.25, 1.0);
                float roughness = 0.5;
                vec3 emissive;
                mat4 model = mat4(1.0);
                float weights[3] = {0.1, 0.2, 0.3};
                int mode = 7;
                mat3 uvTransform = mat3(2.0);
                uint flags = 5;
                vec2 uvScale = vec2(3.0, 4.0);
            }<<
            """;

    private static byte[] module(String resource) throws IOException {
        try (InputStream in = ShaderUniformLayoutTest.class.getResourceAsStream(resource)) {
            assertTrue(in != null, resource);
            return in.readAllBytes();
        }
    }

    private static Block block(List<Block> blocks, String name) {
        return blocks.stream().filter(b -> b.name().equals(name)).findFirst().orElseThrow();
    }

    @Test
    void extractsStd140AndStd430LayoutsFromRealGlslcModules() throws IOException {
        for (String resource : MODULES) {
            List<Block> blocks = ShaderUniformLayout.fromSpirv(module(resource));
            assertEquals(2, blocks.size(), resource);

            Block material = block(blocks, "Material");
            assertEquals(Std.STD140, material.std());
            assertEquals(false, material.storage());
            assertEquals("material", material.instanceName());
            assertEquals(0, material.set());
            assertEquals(0, material.binding());
            assertOffsets(material, "tint", 0, "roughness", 16, "emissive", 32, "model", 48, "weights", 112,
                    "mode", 160, "uvTransform", 176, "flags", 224, "uvScale", 232);
            assertEquals(240, material.size());
            Member weights = material.member("weights").orElseThrow();
            assertEquals(3, weights.arrayLength());
            assertEquals(16, weights.arrayStride(), "std140: Array-Stride auf vec4 aufgerundet");
            assertEquals(48, weights.size());
            Member uvTransform = material.member("uvTransform").orElseThrow();
            assertEquals(new GlslType(Scalar.FLOAT, 3, 3), uvTransform.type());
            assertEquals(16, uvTransform.matrixStride());
            assertEquals("mat3", uvTransform.type().glslName());

            Block particles = block(blocks, "Particles");
            assertEquals(Std.STD430, particles.std());
            assertTrue(particles.storage());
            assertEquals(1, particles.binding());
            assertOffsets(particles, "origin", 0, "size", 12, "uv", 16, "rot", 32, "count", 48, "tail", 52);
            Member uv = particles.member("uv").orElseThrow();
            assertEquals(8, uv.arrayStride(), "std430: kompakter Array-Stride");
            assertEquals(8, particles.member("rot").orElseThrow().matrixStride());
            assertEquals(-1, particles.member("tail").orElseThrow().arrayLength(), "Laufzeit-Array");
            assertEquals(4, particles.member("tail").orElseThrow().arrayStride());
            assertEquals(64, particles.size());
        }
    }

    private static void assertOffsets(Block block, Object... nameOffsetPairs) {
        for (int i = 0; i < nameOffsetPairs.length; i += 2) {
            String name = (String) nameOffsetPairs[i];
            assertEquals((int) (Integer) nameOffsetPairs[i + 1], block.member(name).orElseThrow().offset(),
                    block.name() + "." + name);
        }
    }

    @Test
    void matchingMaterialBindsAndPacksIntoTheStd140Layout() throws IOException {
        List<ShaderUniformLayout.MaterialBinding> bindings = ShaderUniformLayout.load(module(MODULES[0]), MATCHING);
        assertEquals(1, bindings.size());
        ByteBuffer packed = bindings.get(0).pack(Map.of("roughness", 0.75f, "emissive", new float[]{1, 2, 3}));
        assertEquals(240, packed.remaining());
        assertEquals(ByteOrder.LITTLE_ENDIAN, packed.order());
        assertEquals(1.0f, packed.getFloat(0));
        assertEquals(0.25f, packed.getFloat(8));
        assertEquals(0.75f, packed.getFloat(16), "überschriebener Wert");
        assertEquals(1.0f, packed.getFloat(32));
        assertEquals(3.0f, packed.getFloat(40));
        assertEquals(1.0f, packed.getFloat(48), "mat4(1.0): Diagonale [0][0]");
        assertEquals(1.0f, packed.getFloat(48 + 16 + 4), "mat4: [1][1]");
        assertEquals(0.0f, packed.getFloat(48 + 4));
        assertEquals(0.1f, packed.getFloat(112));
        assertEquals(0.2f, packed.getFloat(128), "Array-Stride 16");
        assertEquals(0.3f, packed.getFloat(144));
        assertEquals(7, packed.getInt(160));
        assertEquals(2.0f, packed.getFloat(176), "mat3(2.0): [0][0]");
        assertEquals(2.0f, packed.getFloat(176 + 16 + 4), "mat3 Spaltenstride 16: [1][1]");
        assertEquals(2.0f, packed.getFloat(176 + 32 + 8), "[2][2]");
        assertEquals(5, packed.getInt(224));
        assertEquals(3.0f, packed.getFloat(232));
        assertEquals(4.0f, packed.getFloat(236));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "vec3 tint;|tint|vec3 gegen vec4",
        "float tint;|tint|float gegen vec4",
        "float roughness[2];|roughness|Array statt Skalar",
        "vec2 roughness;|roughness|vec2 gegen float",
        "int roughness;|roughness|int gegen float",
        "uint mode;|mode|uint gegen int",
        "int flags;|flags|int gegen uint",
        "mat4 uvTransform;|uvTransform|mat4 gegen mat3",
        "mat3x4 uvTransform;|uvTransform|mat3x4 gegen mat3",
        "mat4 weights;|weights|mat4 gegen float[3]",
        "float weights[4];|weights|Array-Länge 4 gegen 3",
        "float weights;|weights|Skalar statt Array",
        "ivec2 uvScale;|uvScale|ivec2 gegen vec2",
        "bvec2 uvScale;|uvScale|bvec2 gegen vec2"})
    void typeMismatchBetweenVjavaMaterialAndGlslBlockThrowsKgyShd104OnLoad(String decl, String member, String why)
            throws IOException {
        String vjava = "define material Broken block Material @->{ " + decl + " }<<";
        for (String resource : MODULES) {
            byte[] spirv = module(resource);
            ShaderLayoutException ex = assertThrows(ShaderLayoutException.class,
                    () -> ShaderUniformLayout.load(spirv, vjava), why);
            assertEquals("KGY-SHD-104", ex.code(), why);
            assertEquals(ShaderUniformLayout.CODE_TYPE_MISMATCH, ex.code());
            assertTrue(ex.getMessage().startsWith("KGY-SHD-104: "), ex.getMessage());
            assertTrue(ex.getMessage().contains("'" + member + "'"), ex.getMessage());
            assertTrue(ex.getMessage().contains("Material"), "nennt den GLSL-Block: " + ex.getMessage());
        }
    }

    @Test
    void unknownMemberOrBlockAndInvalidSpirvUseTheirOwnCodes() throws IOException {
        byte[] spirv = module(MODULES[0]);
        assertEquals("KGY-SHD-105", assertThrows(ShaderLayoutException.class, () -> ShaderUniformLayout.load(spirv,
                "define material M block Material @->{ float nope; }<<")).code());
        assertEquals("KGY-SHD-105", assertThrows(ShaderLayoutException.class, () -> ShaderUniformLayout.load(spirv,
                "define material M block Missing @->{ float roughness; }<<")).code());
        assertEquals("KGY-SHD-101", assertThrows(ShaderLayoutException.class,
                () -> ShaderUniformLayout.fromSpirv(new byte[]{1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16,
                    17, 18, 19, 20})).code());
        assertEquals("KGY-SHD-101", assertThrows(ShaderLayoutException.class,
                () -> ShaderUniformLayout.fromSpirv(new byte[3])).code());
        // Typ-Syntaxfehler im Material zählt ebenfalls als Typabweichung.
        assertEquals("KGY-SHD-104", assertThrows(ShaderLayoutException.class, () -> ShaderUniformLayout.load(spirv,
                "define material M block Material @->{ float4 tint; }<<")).code());
        assertEquals("KGY-SHD-104", assertThrows(ShaderLayoutException.class, () -> ShaderUniformLayout.load(spirv,
                "define material M block Material @->{ vec4 tint = vec4(1, 2); }<<")).code());
    }

    @Test
    void tamperedOffsetsAreRejectedBecauseNeitherStd140NorStd430Matches() throws IOException {
        byte[] bytes = module(MODULES[0]);
        int[] words = new int[bytes.length / 4];
        ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asIntBuffer().get(words);
        int patched = 0;
        for (int pos = 5; pos < words.length; ) {
            int count = words[pos] >>> 16;
            int op = words[pos] & 0xFFFF;
            // OpMemberDecorate <struct> <member 1> Offset 16 -> 20 (Material.roughness)
            if (op == 72 && words[pos + 2] == 1 && words[pos + 3] == 35 && words[pos + 4] == 16) {
                words[pos + 4] = 20;
                patched++;
            }
            pos += count;
        }
        assertTrue(patched >= 1, "mindestens ein Offset ausgetauscht");
        ShaderLayoutException ex = assertThrows(ShaderLayoutException.class,
                () -> ShaderUniformLayout.fromSpirv(words));
        assertEquals("KGY-SHD-101", ex.code());
        assertTrue(ex.getMessage().contains("std140"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"roughness", "mode", "tint", "weights"})
    void packRejectsWrongValueTypesAndCounts(String param) throws IOException {
        var binding = ShaderUniformLayout.load(module(MODULES[0]), MATCHING).get(0);
        Object wrong = switch (param) {
            case "roughness" -> 1;
            case "mode" -> 1.5f;
            case "tint" -> new float[]{1, 2, 3};
            default -> new float[]{1, 2};
        };
        ShaderLayoutException ex = assertThrows(ShaderLayoutException.class, () -> binding.pack(Map.of(param, wrong)));
        assertEquals("KGY-SHD-104", ex.code());
        assertEquals("KGY-SHD-105", assertThrows(ShaderLayoutException.class,
                () -> binding.pack(Map.of("unbekannt", 1.0f))).code());
    }

    @Test
    void glslTypeNamesRoundTrip() {
        for (String name : List.of("float", "int", "uint", "bool", "vec2", "vec3", "vec4", "ivec3", "uvec4", "bvec2",
                "mat2", "mat3", "mat4", "mat2x3", "mat4x2")) {
            assertEquals(name, GlslType.parse(name).orElseThrow().glslName());
        }
        assertTrue(GlslType.parse("vec5").isEmpty());
        assertTrue(GlslType.parse("sampler2D").isEmpty());
        assertArrayEquals(new int[]{3, 2}, new int[]{GlslType.parse("mat3x2").orElseThrow().columns(),
            GlslType.parse("mat3x2").orElseThrow().rows()});
    }

    @Test
    void layoutAgreesWithFreshlyCompiledGlslWhenGlslcIsInstalled() throws Exception {
        String glslc = null;
        for (String candidate : List.of("/opt/homebrew/bin/glslc", "/usr/local/bin/glslc", "/usr/bin/glslc")) {
            if (Files.isExecutable(Path.of(candidate))) {
                glslc = candidate;
                break;
            }
        }
        assumeTrue(glslc != null, "glslc nicht installiert");
        Path dir = Files.createTempDirectory("kgy-spv");
        Path src = dir.resolve("t.frag");
        try (InputStream in = ShaderUniformLayoutTest.class.getResourceAsStream("/shaders/uniform_layout_test.frag")) {
            Files.write(src, in.readAllBytes());
        }
        Path out = dir.resolve("t.spv");
        Process p = new ProcessBuilder(glslc, "--target-env=vulkan1.3", "-fshader-stage=frag", "-o", out.toString(),
                src.toString()).redirectErrorStream(true).start();
        assertTrue(p.waitFor(30, TimeUnit.SECONDS), "glslc-Zeitüberschreitung");
        assertEquals(0, p.exitValue(), new String(p.getInputStream().readAllBytes()));
        List<Block> fresh = ShaderUniformLayout.fromSpirv(Files.readAllBytes(out));
        List<Block> checkedIn = ShaderUniformLayout.fromSpirv(module(MODULES[1]));
        assertEquals(checkedIn, fresh);
        Files.deleteIfExists(out);
        Files.deleteIfExists(src);
        Files.deleteIfExists(dir);
    }
}
