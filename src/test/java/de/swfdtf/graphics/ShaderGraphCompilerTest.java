package de.swfdtf.graphics;

import de.swfdtf.graphics.ShaderGraphCompiler.Graph;
import de.swfdtf.graphics.ShaderGraphCompiler.GraphException;
import de.swfdtf.graphics.ShaderGraphCompiler.Node;
import de.swfdtf.graphics.ShaderGraphCompiler.Result;
import de.swfdtf.graphics.ShaderGraphCompiler.Type;
import de.swfdtf.graphics.SpirvReflector.Binding;
import de.swfdtf.graphics.SpirvReflector.DescriptorType;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Ziel {@code #4637}: Topologische Sortierung, CSE und GLSL-450-Ausgabe; der PBR-Standardgraph kompiliert über
 * {@code glslc} (shaderc) fehlerfrei zu SPIR-V. Die Pixelgleichheit mit dem handgeschriebenen Shader belegt
 * {@code de.swfdtf.gpu.ShaderGraphCompilerGpuTest} auf echter GPU.
 */
class ShaderGraphCompilerTest {

    private static int occurrences(String text, String needle) {
        int n = 0;
        for (int i = text.indexOf(needle); i >= 0; i = text.indexOf(needle, i + 1)) {
            n++;
        }
        return n;
    }

    @Test
    void topologicalOrderPlacesEveryArgumentBeforeItsConsumer() {
        Graph g = ShaderGraphCompiler.pbrStandardGraph();
        Result r = ShaderGraphCompiler.compile(g);
        assertEquals(r.nodesReachable(), r.order().size());
        assertEquals(r.order().size(), r.order().stream().distinct().count());
        for (int i = 0; i < r.order().size(); i++) {
            for (int arg : g.argsOf(r.order().get(i))) {
                int argPos = r.order().indexOf(arg);
                assertTrue(argPos >= 0 && argPos < i, "Argument " + arg + " steht nicht vor Knoten "
                        + r.order().get(i));
            }
        }
        assertEquals(g.nodeCount() - 1, r.order().get(r.order().size() - 1), "Ausgabeknoten steht zuletzt");
    }

    @Test
    void commonSubexpressionEliminationMergesDuplicatesIncludingCommutedOperands() {
        Graph g = new Graph();
        Node a = g.input("a", Type.VEC3);
        Node b = g.input("b", Type.VEC3);
        Node x = g.dot(g.normalize(a), g.normalize(b));
        Node y = g.dot(g.normalize(a), g.normalize(b));          // Duplikat von x
        Node s1 = g.add(x, g.constant(1.0f));
        Node s2 = g.add(g.constant(1.0f), y);                    // kommutierte Form von s1
        g.output("o", g.compose(g.compose(s1, s2), g.constant(0.0f, 1.0f)));
        Result r = ShaderGraphCompiler.compile(g);
        // einmal normalize(a), normalize(b), dot, add, compose(2), compose(4)
        assertEquals(6, r.variables(), r.glsl());
        assertEquals(1, occurrences(r.glsl(), "normalize(a)"));
        assertEquals(1, occurrences(r.glsl(), "dot("));
        assertTrue(r.nodesReachable() > r.nodesEmitted());
    }

    @Test
    void pbrStandardGraphIsReducedByCseAndEmitsOneVariablePerRemainingOperation() {
        Result r = ShaderGraphCompiler.compile(ShaderGraphCompiler.pbrStandardGraph());
        System.out.printf("[#4637] PBR-Standardgraph: %d Knoten erreichbar, %d nach CSE, %d Variablen%n",
                r.nodesReachable(), r.nodesEmitted(), r.variables());
        assertTrue(r.nodesReachable() - r.nodesEmitted() >= 8, "CSE spart zu wenig: " + r.glsl());
        assertEquals(r.variables(), variableDeclarations(r.glsl()));
        // N·L, N·V, N·H, H·V: je genau eine Skalarprodukt-Anweisung trotz mehrfach angelegter Teilgraphen
        assertEquals(4, occurrences(r.glsl(), "dot("), r.glsl());
        assertEquals(1, occurrences(r.glsl(), "texture("));
    }

    private static int variableDeclarations(String glsl) {
        return (int) glsl.lines().filter(l -> l.matches("    (float|vec[234]) n\\d+ = .*;")).count();
    }

    @Test
    void deadNodesAreNotEmittedAndOutputIsDeterministic() {
        Graph g = new Graph();
        Node a = g.input("a", Type.VEC4);
        g.normalize(g.swizzle(a, "xyz"));                        // unerreichbar
        g.output("o", g.mul(a, g.constant(2.0f)));
        Result r1 = ShaderGraphCompiler.compile(g);
        Result r2 = ShaderGraphCompiler.compile(g);
        assertEquals(r1.glsl(), r2.glsl());
        assertFalse(r1.glsl().contains("normalize"));
        assertEquals(1, r1.variables());
        assertTrue(r1.glsl().startsWith("#version 450"));
    }

    @Test
    void typeAndNameErrorsAreRejected() {
        Graph g = new Graph();
        Node v2 = g.input("v2", Type.VEC2);
        Node v3 = g.input("v3", Type.VEC3);
        assertThrows(GraphException.class, () -> g.add(v2, v3));
        assertThrows(GraphException.class, () -> g.dot(v2, v3));
        assertThrows(GraphException.class, () -> g.swizzle(v2, "xyz"));
        assertThrows(GraphException.class, () -> g.output("o", v3));
        assertThrows(GraphException.class, () -> g.input("gl_Position", Type.VEC4));
        assertThrows(GraphException.class, () -> g.input("1bad", Type.FLOAT));
        assertThrows(GraphException.class, () -> g.constant(Float.NaN));
        assertThrows(GraphException.class, () -> ShaderGraphCompiler.compile(new Graph()));
        Graph clash = new Graph();
        clash.input("x", Type.FLOAT);
        Node x2 = clash.uniform("x", Type.FLOAT);
        clash.output("o", clash.compose(x2, clash.input("x", Type.FLOAT), clash.constant(0.0f, 1.0f)));
        assertThrows(GraphException.class, () -> ShaderGraphCompiler.compile(clash));
    }

    @Test
    void generatedPbrShaderCompilesWithShadercToSpirvAndReflectsItsInterface() throws IOException {
        assumeTrue(ShaderGraphCompiler.findGlslc().isPresent(), "glslc nicht im PATH");
        Result r = ShaderGraphCompiler.compile(ShaderGraphCompiler.pbrStandardGraph());
        byte[] spirv = ShaderGraphCompiler.toSpirv(r.glsl());
        assertEquals(0x07230203, ByteBuffer.wrap(spirv).order(ByteOrder.LITTLE_ENDIAN).getInt(0));
        SpirvReflector.Reflection reflection = SpirvReflector.reflect(spirv);
        assertEquals(SpirvReflector.STAGE_FRAGMENT, reflection.stages());
        assertEquals(2, reflection.bindings().size());
        Binding params = reflection.bindings().get(0);
        assertEquals(DescriptorType.UNIFORM_BUFFER, params.type());
        assertEquals(0, params.set());
        assertEquals(0, params.binding());
        Binding base = reflection.bindings().get(1);
        assertEquals(DescriptorType.COMBINED_IMAGE_SAMPLER, base.type());
        assertEquals("u_baseColor", base.name());
        assertEquals(0, base.set());
        assertEquals(1, base.binding());
        System.out.println("[#4637] PBR-Standardgraph -> glslc -> SPIR-V: " + spirv.length + " Bytes");
    }

    @Test
    void invalidGeneratedCodeIsReportedByShaderc() {
        assumeTrue(ShaderGraphCompiler.findGlslc().isPresent(), "glslc nicht im PATH");
        assertThrows(IOException.class, () -> ShaderGraphCompiler.toSpirv("#version 450\nvoid main() { x = ; }\n"));
    }
}
