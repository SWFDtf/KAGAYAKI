package de.swfdtf.core;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Fitness-Function-Suite für Modul- und Schichtengrenzen auf dem kompilierten Bytecode ({@code #3222}).
 */
class ArchitectureFitnessTest {

    /** Eingefrorener Altbestand: Kernpakete der v1-Engine, die sich gegenseitig referenzieren. */
    static final List<Set<String>> FROZEN_LEGACY_CYCLES = List.of(Set.of(
            "de.swfdtf.core", "de.swfdtf.graphics", "de.swfdtf.audio", "de.swfdtf.parser", "de.swfdtf.state"));

    /** Interne ECS-Speicherklassen, die außerhalb von {@code de.swfdtf.ecs} nicht verwendet werden dürfen. */
    static final Set<String> ECS_INTERNALS = Set.of("Archetype", "ArchetypeChunk", "EntityRegistry", "CommandBuffer");

    /** Logik-Schicht: darf keine Render-Thread-APIs (OpenGL/GLFW) referenzieren. */
    static final Set<String> LOGIC_LAYER = Set.of(
            "de.swfdtf.math", "de.swfdtf.state", "de.swfdtf.parser", "de.swfdtf.ecs", "de.swfdtf.physics",
            "de.swfdtf.world", "de.swfdtf.gameplay", "de.swfdtf.narrative", "de.swfdtf.ai", "de.swfdtf.net",
            "de.swfdtf.assets", "de.swfdtf.vfx", "de.swfdtf.lsp", "de.swfdtf.liveops", "de.swfdtf.core.api");

    /** v2-Logikpakete: zusätzlich ohne Abhängigkeit auf Grafik-, UI- oder Studio-Schicht. */
    static final Set<String> V2_LOGIC_PACKAGES = Set.of(
            "de.swfdtf.ecs", "de.swfdtf.physics", "de.swfdtf.world", "de.swfdtf.gameplay", "de.swfdtf.narrative",
            "de.swfdtf.ai", "de.swfdtf.net", "de.swfdtf.assets", "de.swfdtf.vfx", "de.swfdtf.liveops",
            "de.swfdtf.math");

    private static ArchitectureFitness.ClassGraph graph;

    @BeforeAll
    static void scanProductionBytecode() throws IOException, URISyntaxException {
        Path root = Path.of(ArchitectureFitness.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        assertTrue(Files.isDirectory(root.resolve("de/swfdtf/core")), "Klassenverzeichnis erwartet: " + root);
        graph = ArchitectureFitness.scan(root);
    }

    static List<ArchitectureFitness.Rule> productionRules() {
        return List.of(
                ArchitectureFitness.acyclicPackages("de.swfdtf", FROZEN_LEGACY_CYCLES),
                ArchitectureFitness.packagePrivacy("de.swfdtf.ecs", ECS_INTERNALS, Set.of()),
                ArchitectureFitness.layerMustNotDependOn("logic-without-render-thread", LOGIC_LAYER,
                        Set.of("org.lwjgl.opengl.", "org.lwjgl.glfw.")),
                ArchitectureFitness.layerMustNotDependOn("v2-logic-without-presentation", V2_LOGIC_PACKAGES,
                        Set.of("de.swfdtf.graphics.", "de.swfdtf.ui.", "de.swfdtf.tools.", "org.lwjgl.")));
    }

    @Test
    void productionCodeSatisfiesAllFitnessRulesWithZeroViolations() {
        assertTrue(graph.classes().size() > 500, "zu wenige Klassen analysiert: " + graph.classes().size());
        List<ArchitectureFitness.Violation> violations = ArchitectureFitness.evaluate(graph, productionRules());
        assertTrue(violations.isEmpty(), "Architektur-Verstöße:\n" + String.join("\n",
                violations.stream().map(Object::toString).toList()));
    }

    @Test
    void frozenLegacyCycleIsTheOnlyCycleAndNewPackagesAreAcyclic() {
        List<Set<String>> cycles = graph.packageCycles();
        for (Set<String> cycle : cycles) {
            assertTrue(FROZEN_LEGACY_CYCLES.get(0).containsAll(cycle), "neuer Zyklus: " + cycle);
        }
        List<ArchitectureFitness.Violation> strict = ArchitectureFitness.evaluate(graph,
                List.of(ArchitectureFitness.acyclicPackages("de.swfdtf", List.of())));
        assertEquals(cycles.size(), strict.size(), "ohne Einfrieren muss jeder Zyklus gemeldet werden");
    }

    @Test
    void bytecodeParserSeesDescriptorAndGenericSignatureDependencies() throws IOException {
        ArchitectureFitness.ClassNode node = ArchitectureFitness.readClass(classBytes(ArchitectureFitness.class));
        assertEquals("de.swfdtf.core", node.packageName());
        assertTrue(node.publicClass());
        assertTrue(node.dependencies().contains("java.nio.file.Path"));
        assertTrue(node.dependencies().contains("de.swfdtf.core.ArchitectureFitness$ClassGraph"));
        ArchitectureFitness.ClassNode world = graph.classes().get("de.swfdtf.ecs.EcsWorld");
        assertTrue(world.dependencies().contains("de.swfdtf.ecs.ArchetypeChunk"), "Lambda-Signatur fehlt");
        assertTrue(world.dependencies().contains("de.swfdtf.core.OffHeapBlockPool"));
    }

    @Test
    void rulesDetectSyntheticCycleLeakedInternalAndRenderThreadAccess() {
        ArchitectureFitness.ClassGraph bad = ArchitectureFitness.ClassGraph.of(List.of(
                new ArchitectureFitness.ClassNode("de.swfdtf.ecs.EcsWorld", "de.swfdtf.ecs", true,
                        Set.of("de.swfdtf.physics.Body")),
                new ArchitectureFitness.ClassNode("de.swfdtf.ecs.Archetype", "de.swfdtf.ecs", true, Set.of()),
                new ArchitectureFitness.ClassNode("de.swfdtf.ecs.Hidden", "de.swfdtf.ecs", false, Set.of()),
                new ArchitectureFitness.ClassNode("de.swfdtf.physics.Body", "de.swfdtf.physics", true,
                        Set.of("de.swfdtf.ecs.Archetype", "de.swfdtf.ecs.Hidden", "org.lwjgl.opengl.GL33"))));
        List<ArchitectureFitness.Violation> violations = ArchitectureFitness.evaluate(bad, productionRules());
        assertTrue(violations.stream().anyMatch(v -> v.rule().equals("acyclic-packages")), violations.toString());
        assertTrue(violations.stream().anyMatch(v -> v.detail().contains("Archetype (intern)")), violations.toString());
        assertTrue(violations.stream().anyMatch(v -> v.detail().contains("Hidden (nicht öffentlich)")));
        assertTrue(violations.stream().anyMatch(v -> v.rule().equals("logic-without-render-thread")));
        assertTrue(violations.stream().anyMatch(v -> v.rule().equals("v2-logic-without-presentation")));
    }

    @Test
    void tarjanFindsNestedCyclesAndIgnoresDags() {
        assertFalse(ArchitectureFitness.stronglyConnected(Map.of(
                "a", Set.of("b"), "b", Set.of("c"), "c", Set.of())).iterator().hasNext());
        List<Set<String>> cycles = ArchitectureFitness.stronglyConnected(new TreeMap<>(Map.of(
                "a", Set.of("b"), "b", Set.of("a", "c"), "c", Set.of("d"), "d", Set.of("c", "e"), "e", Set.of())));
        assertEquals(List.of(Set.of("a", "b"), Set.of("c", "d")), cycles);
    }

    private static byte[] classBytes(Class<?> type) throws IOException {
        try (InputStream in = type.getResourceAsStream(type.getSimpleName() + ".class")) {
            return in.readAllBytes();
        }
    }
}
