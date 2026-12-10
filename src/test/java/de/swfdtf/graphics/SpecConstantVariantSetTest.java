package de.swfdtf.graphics;

import de.swfdtf.graphics.SpecConstantVariantSet.MapEntry;
import de.swfdtf.graphics.SpecConstantVariantSet.Specialization;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #4641}: Die Zahl kompilierter SPIR-V-Module für das Standard-Material sinkt von 64 auf 1. Der Compiler
 * ist die zählende {@link SimulatedSpirvCompiler}-Referenz (kein echtes {@code glslang} im Build).
 */
class SpecConstantVariantSetTest {

    @Test
    void standardMaterialNeedsOneModuleInsteadOf64() {
        SimulatedSpirvCompiler legacy = new SimulatedSpirvCompiler();
        SpecConstantVariantSet legacySet = SpecConstantVariantSet.standardMaterial(legacy);
        List<Long> legacyModules = legacySet.compileAllPreprocessorVariants(legacy);
        assertEquals(64, legacy.moduleCount(), "Präprozessor-Varianten: ein Modul je Kombination");
        assertEquals(64, new HashSet<>(legacyModules).size());

        SimulatedSpirvCompiler spec = new SimulatedSpirvCompiler();
        SpecConstantVariantSet set = SpecConstantVariantSet.standardMaterial(spec);
        assertEquals(64, set.variantCount());
        Set<Long> modules = new HashSet<>();
        for (int combo = 0; combo < 64; combo++) {
            Specialization s = set.specialize(Map.of(
                    "NORMAL_MAP", combo & 1, "ALPHA_TEST", (combo >> 1) & 1, "SHADOW_QUALITY", (combo >> 2) & 3,
                    "EMISSIVE", (combo >> 4) & 1, "VERTEX_COLOR", (combo >> 5) & 1));
            modules.add(s.module());
        }
        assertEquals(1, spec.moduleCount(), "SPIR-V-Module mit Specialization-Constants");
        assertEquals(1, set.compiledModuleCount());
        assertEquals(1, modules.size(), "alle 64 Varianten nutzen dasselbe Modul");
        assertEquals(64, set.specializationCount());
        System.out.println("SPIR-V-Module: " + legacy.moduleCount() + " -> " + spec.moduleCount());
    }

    @Test
    void singleSourceUsesSpecConstantsAndNoPreprocessorBranches() {
        SimulatedSpirvCompiler compiler = new SimulatedSpirvCompiler();
        SpecConstantVariantSet set = SpecConstantVariantSet.standardMaterial(compiler);
        String src = compiler.source(set.module());
        assertFalse(src.contains("#ifdef") || src.contains("#if ") || src.contains("#define"));
        for (SpecConstantVariantSet.Toggle t : set.toggles()) {
            assertTrue(src.contains("layout(constant_id = " + t.constantId() + ") const"), t.name());
        }
        assertTrue(src.contains("const int SHADOW_QUALITY"));
        assertTrue(src.contains("const bool NORMAL_MAP"));
    }

    @Test
    void specializationInfoLayoutMatchesVulkan() {
        SpecConstantVariantSet set = SpecConstantVariantSet.standardMaterial(new SimulatedSpirvCompiler());
        Specialization s = set.specialize(Map.of("NORMAL_MAP", 1, "SHADOW_QUALITY", 3, "VERTEX_COLOR", 1));
        assertEquals(5, s.entries().size());
        ByteBuffer data = ByteBuffer.wrap(s.data()).order(ByteOrder.LITTLE_ENDIAN);
        assertEquals(20, s.data().length);
        for (MapEntry e : s.entries()) {
            assertEquals(4, e.size());
            assertEquals(e.constantId() * 4, e.offset());
        }
        assertEquals(1, data.getInt(0));
        assertEquals(0, data.getInt(4));
        assertEquals(3, data.getInt(8));
        assertEquals(0, data.getInt(12));
        assertEquals(1, data.getInt(16));
        Specialization again = set.specialize(Map.of("NORMAL_MAP", 1, "SHADOW_QUALITY", 3, "VERTEX_COLOR", 1));
        assertSame(s, again, "gleiche Belegung wird gecacht");
        assertNotEquals(s, set.specialize(Map.of("NORMAL_MAP", 0)));
    }

    @Test
    void rejectsUnknownTogglesAndOutOfRangeValues() {
        SpecConstantVariantSet set = SpecConstantVariantSet.standardMaterial(new SimulatedSpirvCompiler());
        assertThrows(IllegalArgumentException.class, () -> set.specialize(Map.of("FOG", 1)));
        assertThrows(IllegalArgumentException.class, () -> set.specialize(Map.of("SHADOW_QUALITY", 4)));
        assertThrows(IllegalArgumentException.class, () -> set.specialize(Map.of("NORMAL_MAP", 2)));
        assertThrows(IllegalArgumentException.class, () -> new SpecConstantVariantSet("x", List.of(
                new SpecConstantVariantSet.Toggle("A", 0, SpecConstantVariantSet.Type.BOOL, 2),
                new SpecConstantVariantSet.Toggle("B", 0, SpecConstantVariantSet.Type.BOOL, 2)), "", (n, s) -> 1L));
    }
}
