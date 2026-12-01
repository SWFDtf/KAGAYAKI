package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link FieldMergePolicyRegistry} ({@code #2236}).
 */
class FieldMergePolicyRegistryTest {

    private static final String SCRIPT = """
            # Konfliktregeln für Cross-Save
            @MergePolicy(SET_UNION)
            default $entdeckte_cgs = []

            @MergePolicy(MAX) default affinitaet_max = 0
            @MergePolicy(COUNTER_SUM)
            default spielzeit_minuten = 0
            @MergePolicy(LWW) define $lieblingsfarbe = "blau"
            @MergePolicy(PROMPT_USER)
            default route = "neutral"
            default unbeachtet = 1
            """;

    private static final VectorClock HANDY = VectorClock.empty().increment("handy");
    private static final VectorClock PC = VectorClock.empty().increment("pc");

    /** Holder für die Java-Annotationsvariante. */
    static final class Variables {
        @MergePolicy(FieldMergePolicy.SET_UNION)
        Set<String> entdeckteCgs;

        @MergePolicy(value = FieldMergePolicy.MAX, variable = "$affinitaet_max")
        int affinitaet;

        int ohneRegel;
    }

    /**
     * Akzeptanz {@code #2236}: Konflikt auf {@code $entdeckte_cgs} wird automatisch per {@code SET_UNION}
     * gelöst, während {@code $affinitaet_max} den höheren Wert behält (Regeln aus vJava-Quelltext).
     */
    @Test
    void setUnionResolvesDiscoveredCgsAndMaxKeepsHigherAffinity() {
        FieldMergePolicyRegistry registry = new FieldMergePolicyRegistry();
        assertEquals(5, registry.registerFromVJava(SCRIPT));
        assertEquals(FieldMergePolicy.SET_UNION, registry.policy("$entdeckte_cgs").orElseThrow());
        assertEquals(FieldMergePolicy.MAX, registry.policy("affinitaet_max").orElseThrow());
        assertTrue(registry.policy("unbeachtet").isEmpty());

        Map<String, Object> base = Map.of("$entdeckte_cgs", Set.of("cg_prolog"), "$affinitaet_max", 10);
        Map<String, Object> handy = Map.of("$entdeckte_cgs", Set.of("cg_prolog", "cg_wald"),
                "$affinitaet_max", 70);
        Map<String, Object> pc = Map.of("$entdeckte_cgs", Set.of("cg_prolog", "cg_schloss"),
                "$affinitaet_max", 40);

        FieldMergePolicyRegistry.PolicyMerge ab = registry.merge(base,
                new FieldMergePolicyRegistry.Side(handy, HANDY, 1_000),
                new FieldMergePolicyRegistry.Side(pc, PC, 2_000));
        FieldMergePolicyRegistry.PolicyMerge ba = registry.merge(base,
                new FieldMergePolicyRegistry.Side(pc, PC, 2_000),
                new FieldMergePolicyRegistry.Side(handy, HANDY, 1_000));

        assertEquals(Set.of("cg_prolog", "cg_wald", "cg_schloss"), ab.state().get("$entdeckte_cgs"));
        assertEquals(70, ab.state().get("$affinitaet_max"));
        assertEquals(ab.state(), ba.state(), "Ergebnis unabhängig vom ausführenden Gerät");
        assertFalse(ab.needsUser());
        assertEquals(2, ab.decisions().size());
        assertTrue(ab.decisions().stream().allMatch(FieldMergePolicyRegistry.PolicyDecision::resolved));
        assertEquals(FieldMergePolicy.MAX, ab.decisions().get(0).policy());
        assertEquals(FieldMergePolicy.SET_UNION, ab.decisions().get(1).policy());
    }

    /** {@code @MergePolicy}-Annotation an Java-Feldern registriert dieselben Regeln. */
    @Test
    void annotatedFieldsRegisterPolicies() {
        FieldMergePolicyRegistry registry = new FieldMergePolicyRegistry().registerAnnotated(Variables.class);
        assertEquals(FieldMergePolicy.SET_UNION, registry.policy("entdeckteCgs").orElseThrow());
        assertEquals(FieldMergePolicy.MAX, registry.policy("affinitaet_max").orElseThrow());
        assertTrue(registry.policy("ohneRegel").isEmpty());
    }

    /** LWW, COUNTER_SUM, PROMPT_USER, Listen-Union und Standardregel ohne Policy. */
    @Test
    void remainingPoliciesAndDefaults() {
        FieldMergePolicyRegistry registry = new FieldMergePolicyRegistry();
        registry.registerFromVJava(SCRIPT);
        registry.register("liste", FieldMergePolicy.SET_UNION);
        Map<String, Object> base = Map.of("spielzeit_minuten", 100, "lieblingsfarbe", "blau", "route", "neutral",
                "unbeachtet", 1, "liste", List.of("a"), "nur_lokal", 1);
        Map<String, Object> local = Map.of("spielzeit_minuten", 130, "lieblingsfarbe", "rot", "route", "schnee",
                "unbeachtet", 5, "liste", List.of("a", "c"), "nur_lokal", 2);
        Map<String, Object> remote = Map.of("spielzeit_minuten", 145, "lieblingsfarbe", "gruen", "route", "jaeger",
                "unbeachtet", 3, "liste", List.of("b"), "nur_lokal", 1);
        FieldMergePolicyRegistry.PolicyMerge merge = registry.merge(base,
                new FieldMergePolicyRegistry.Side(local, HANDY, 5_000),
                new FieldMergePolicyRegistry.Side(remote, PC, 9_000));
        assertEquals(175, merge.state().get("spielzeit_minuten"));
        assertEquals("gruen", merge.state().get("lieblingsfarbe"), "nebenläufig: späterer Zeitstempel");
        assertEquals(List.of("a", "b", "c"), merge.state().get("liste"));
        assertEquals(5, merge.state().get("unbeachtet"), "Standardregel: numerisches Maximum");
        assertEquals(2, merge.state().get("nur_lokal"));
        assertEquals(List.of("route"), merge.promptConflicts());
        assertTrue(merge.needsUser());
        FieldMergePolicyRegistry.PolicyDecision route = merge.decisions().stream()
                .filter(d -> d.key().equals("route")).findFirst().orElseThrow();
        assertFalse(route.resolved());
        assertNull(route.value());

        FieldMergePolicyRegistry.PolicyMerge causal = registry.merge(base,
                new FieldMergePolicyRegistry.Side(local, HANDY.merge(PC).increment("handy"), 1),
                new FieldMergePolicyRegistry.Side(remote, PC, 9_000));
        assertEquals("rot", causal.state().get("lieblingsfarbe"), "kausal neuere Uhr schlägt Zeitstempel");
    }

    /** Ungültige vJava-Deklarationen werden mit Zeilennummer abgelehnt. */
    @Test
    void rejectsInvalidVJavaDeclarations() {
        FieldMergePolicyRegistry registry = new FieldMergePolicyRegistry();
        assertThrows(IllegalArgumentException.class, () -> registry.registerFromVJava("@MergePolicy(FOO)\nx = 1"));
        assertThrows(IllegalArgumentException.class, () -> registry.registerFromVJava("@MergePolicy(MAX)\n"));
        assertThrows(IllegalArgumentException.class,
                () -> registry.registerFromVJava("@MergePolicy(MAX)\nlena \"Hallo\""));
    }
}
