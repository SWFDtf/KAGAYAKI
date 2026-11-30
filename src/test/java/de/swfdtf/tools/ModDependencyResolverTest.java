package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #2825}: Der PubGrub-Resolver löst einen 50-Mod-Konfliktgraphen in &lt; 50 ms und liefert
 * bei Unlösbarkeit eine menschenlesbare Konflikterklärungskette.
 */
class ModDependencyResolverTest {

    private static final String[] VERSIONS = {"1.0.0", "1.1.0", "1.2.0", "2.0.0", "2.1.0"};

    private static String mod(int i) {
        return String.format("mod%02d", i);
    }

    /** 50 Mods à 5 Versionen; Abhängigkeiten mit Hauptversions-Bereichen, Konflikte, ein Zyklus, ein provides. */
    private static List<ModDependencyResolver.ModRelease> conflictGraph() {
        Random random = new Random(2825);
        List<ModDependencyResolver.ModRelease> out = new ArrayList<>();
        for (int i = 0; i < 50; i++) {
            for (String v : VERSIONS) {
                SemVer.Version version = SemVer.Version.parse(v);
                Map<String, String> depends = new TreeMap<>();
                Map<String, String> conflicts = new TreeMap<>();
                Map<String, String> provides = new TreeMap<>();
                int deps = 1 + random.nextInt(3);
                for (int d = 0; d < deps; d++) {
                    int target = i + 1 + random.nextInt(6);
                    if (target < 50) {
                        depends.put(mod(target), random.nextInt(4) == 0 ? ">=1.1.0" : "^" + version.major() + ".0.0");
                    }
                }
                if (version.major() == 2 && random.nextInt(3) == 0) {
                    int other = random.nextInt(50);
                    if (other != i) {
                        conflicts.put(mod(other), ">=2.1.0");
                    }
                }
                if (i == 49) {
                    depends.put(mod(0), ">=1.0.0");
                }
                if (i == 7) {
                    provides.put("save-api", version.major() + ".5.0");
                }
                if (i == 12) {
                    depends.put("save-api", "^1.0.0");
                }
                out.add(new ModDependencyResolver.ModRelease(mod(i), version, depends, conflicts, provides));
            }
        }
        return out;
    }

    private static Map<String, String> requireAll() {
        Map<String, String> req = new LinkedHashMap<>();
        for (int i = 0; i < 50; i += 3) {
            req.put(mod(i), "*");
        }
        return req;
    }

    /** Unabhängige Prüfung einer Lösung gegen alle Regeln. */
    private static void assertValid(List<ModDependencyResolver.ModRelease> all, Map<String, String> requirements,
                                    Map<String, SemVer.Version> selection) {
        Map<String, ModDependencyResolver.ModRelease> chosen = new TreeMap<>();
        for (ModDependencyResolver.ModRelease r : all) {
            if (r.version().equals(selection.get(r.id()))) {
                chosen.put(r.id(), r);
            }
        }
        assertEquals(selection.keySet(), chosen.keySet());
        requirements.forEach((id, range) -> assertTrue(selection.containsKey(id)
                && SemVer.Range.parse(range).contains(selection.get(id)), "Anforderung " + id));
        for (ModDependencyResolver.ModRelease r : chosen.values()) {
            r.depends().forEach((dep, range) -> {
                boolean real = selection.containsKey(dep) && SemVer.Range.parse(range).contains(selection.get(dep));
                boolean provided = chosen.values().stream().anyMatch(p -> p.provides().containsKey(dep)
                        && SemVer.Range.parse(range).contains(SemVer.Version.parse(p.provides().get(dep))));
                assertTrue(real || provided, r.id() + " " + r.version() + " -> " + dep + " " + range);
            });
            r.conflicts().forEach((other, range) -> assertFalse(selection.containsKey(other)
                    && SemVer.Range.parse(range).contains(selection.get(other)), r.id() + " kollidiert mit " + other));
        }
    }

    @Test
    void solvesFiftyModConflictGraphInUnderFiftyMillisecondsDeterministically() {
        List<ModDependencyResolver.ModRelease> graph = conflictGraph();
        Map<String, String> requirements = requireAll();
        ModDependencyResolver resolver = new ModDependencyResolver(graph);

        ModDependencyResolver.Result first = resolver.resolve(requirements);
        ModDependencyResolver.Solved solved = assertInstanceOf(ModDependencyResolver.Solved.class, first,
                () -> ((ModDependencyResolver.Unsolvable) first).message());
        assertValid(graph, requirements, solved.selection());
        assertTrue(solved.selection().size() >= 40, "Mods gewählt: " + solved.selection().size());
        assertTrue(solved.conflicts() > 0, "Graph erzwingt Konfliktlernen: " + solved.conflicts());

        long[] nanos = new long[15];
        for (int i = 0; i < 20; i++) {
            resolver.resolve(requirements);
        }
        for (int i = 0; i < nanos.length; i++) {
            long t0 = System.nanoTime();
            ModDependencyResolver.Result again = new ModDependencyResolver(graph).resolve(requirements);
            nanos[i] = System.nanoTime() - t0;
            assertEquals(solved, again, "deterministisch");
        }
        Arrays.sort(nanos);
        double medianMs = nanos[nanos.length / 2] / 1e6;
        System.out.printf("#2825 50-Mod-Konfliktgraph: Median %.3f ms, schlechtester %.3f ms, %d Entscheidungen, "
                + "%d gelernte Inkompatibilitäten%n", medianMs, nanos[nanos.length - 1] / 1e6, solved.decisions(),
                solved.conflicts());
        assertTrue(medianMs < 50.0, "Median " + medianMs + " ms");
    }

    @Test
    void unsolvableGraphYieldsHumanReadableExplanationChain() {
        List<ModDependencyResolver.ModRelease> mods = List.of(
                ModDependencyResolver.ModRelease.of("quest-pack", "1.0.0", Map.of("core-lib", "^1.0.0")),
                ModDependencyResolver.ModRelease.of("quest-pack", "1.1.0", Map.of("core-lib", "^1.2.0")),
                ModDependencyResolver.ModRelease.of("ui-overhaul", "2.0.0", Map.of("core-lib", "^2.0.0")),
                ModDependencyResolver.ModRelease.of("core-lib", "1.0.0", Map.of()),
                ModDependencyResolver.ModRelease.of("core-lib", "1.3.0", Map.of()),
                ModDependencyResolver.ModRelease.of("core-lib", "2.0.0", Map.of()));
        ModDependencyResolver.Result result = new ModDependencyResolver(mods)
                .resolve(Map.of("quest-pack", "^1.0.0", "ui-overhaul", "^2.0.0"));
        ModDependencyResolver.Unsolvable unsolvable = assertInstanceOf(ModDependencyResolver.Unsolvable.class, result);
        String message = unsolvable.message();
        System.out.println("#2825 Erklärung:\n" + message);
        assertTrue(unsolvable.explanation().size() >= 2, message);
        assertTrue(message.contains("quest-pack"), message);
        assertTrue(message.contains("ui-overhaul 2.0.0 depends on core-lib ^2.0.0"), message);
        assertTrue(message.contains("core-lib"), message);
        assertTrue(unsolvable.explanation().get(unsolvable.explanation().size() - 1)
                .endsWith("version solving failed."), message);
        assertTrue(message.startsWith("1. Because "), message);

        // Großer Graph unlösbar machen: zusätzlich ein Mod, der alle Versionen eines Pflicht-Mods ausschließt.
        List<ModDependencyResolver.ModRelease> graph = new ArrayList<>(conflictGraph());
        graph.add(new ModDependencyResolver.ModRelease("blocker", SemVer.Version.parse("1.0.0"), Map.of(),
                Map.of(mod(3), "*"), Map.of()));
        Map<String, String> req = new LinkedHashMap<>(requireAll());
        req.put("blocker", "^1.0.0");
        ModDependencyResolver.Unsolvable big = assertInstanceOf(ModDependencyResolver.Unsolvable.class,
                new ModDependencyResolver(graph).resolve(req));
        assertTrue(big.message().contains("blocker 1.0.0 conflicts with mod03 *"), big.message());

        ModDependencyResolver.Unsolvable missing = assertInstanceOf(ModDependencyResolver.Unsolvable.class,
                new ModDependencyResolver(mods).resolve(Map.of("does-not-exist", "^1.0.0")));
        assertEquals(List.of("Because the requested mod set requires does-not-exist ^1.0.0, which is not "
                + "available, version solving failed."), missing.explanation());
    }

    @Test
    void cyclesProvidesConflictsAndBacktrackingResolve() {
        List<ModDependencyResolver.ModRelease> mods = List.of(
                ModDependencyResolver.ModRelease.of("a", "1.0.0", Map.of("b", "^1.0.0")),
                ModDependencyResolver.ModRelease.of("b", "1.0.0", Map.of("a", "^1.0.0")),
                new ModDependencyResolver.ModRelease("gl-renderer", SemVer.Version.parse("1.0.0"), Map.of(),
                        Map.of(), Map.of("renderer-api", "1.2.0")),
                new ModDependencyResolver.ModRelease("vk-renderer", SemVer.Version.parse("1.0.0"), Map.of(),
                        Map.of(), Map.of("renderer-api", "2.0.0")),
                ModDependencyResolver.ModRelease.of("game", "1.0.0", Map.of("renderer-api", "^1.0.0", "a", "*")),
                // Neueste shader-pack-Version kollidiert mit a → Resolver muss auf 1.4.0 zurückgehen.
                new ModDependencyResolver.ModRelease("shader-pack", SemVer.Version.parse("1.5.0"), Map.of(),
                        Map.of("a", "<2.0.0"), Map.of()),
                ModDependencyResolver.ModRelease.of("shader-pack", "1.4.0", Map.of()));
        ModDependencyResolver.Solved solved = assertInstanceOf(ModDependencyResolver.Solved.class,
                new ModDependencyResolver(mods).resolve(Map.of("game", "*", "shader-pack", "^1.0.0")));
        assertEquals(Map.of("a", SemVer.Version.parse("1.0.0"), "b", SemVer.Version.parse("1.0.0"),
                "game", SemVer.Version.parse("1.0.0"), "gl-renderer", SemVer.Version.parse("1.0.0"),
                "shader-pack", SemVer.Version.parse("1.4.0")), solved.selection());
    }

    @Test
    void semverPrecedenceAndRangesFollowSpecification() {
        List<String> ordered = List.of("1.0.0-alpha", "1.0.0-alpha.1", "1.0.0-alpha.beta", "1.0.0-beta",
                "1.0.0-beta.2", "1.0.0-beta.11", "1.0.0-rc.1", "1.0.0", "1.0.1", "1.1.0", "2.0.0");
        for (int i = 1; i < ordered.size(); i++) {
            assertTrue(SemVer.Version.parse(ordered.get(i - 1)).compareTo(SemVer.Version.parse(ordered.get(i))) < 0,
                    ordered.get(i - 1) + " < " + ordered.get(i));
        }
        assertEquals(0, SemVer.Version.parse("1.0.0+a").comparePrecedence(SemVer.Version.parse("1.0.0+b")));
        assertThrows(IllegalArgumentException.class, () -> SemVer.Version.parse("01.0.0"));
        assertThrows(IllegalArgumentException.class, () -> SemVer.Version.parse("1.0"));

        assertTrue(range("^1.2.3", "1.9.9"));
        assertFalse(range("^1.2.3", "2.0.0"));
        assertFalse(range("^1.2.3", "2.0.0-alpha"));
        assertTrue(range("^0.2.3", "0.2.9"));
        assertFalse(range("^0.2.3", "0.3.0"));
        assertFalse(range("^0.0.3", "0.0.4"));
        assertTrue(range("~1.2.3", "1.2.9"));
        assertFalse(range("~1.2.3", "1.3.0"));
        assertTrue(range("1.x", "1.7.0"));
        assertTrue(range("1.2", "1.2.5"));
        assertFalse(range("1.2", "1.3.0"));
        assertTrue(range(">=1.0.0 <2.0.0 || >=3.0.0", "3.1.0"));
        assertFalse(range(">=1.0.0 <2.0.0 || >=3.0.0", "2.5.0"));
        assertTrue(range("1.0.0 - 2.0.0", "2.0.0"));
        assertTrue(range("*", "7.0.0"));
        assertFalse(range("*", "7.0.0-beta"));
        assertTrue(range(">=1.0.0-beta", "1.0.0-rc.1"));
        assertFalse(range(">=1.0.0-beta", "1.1.0-rc.1"));
        assertTrue(range("<=1.2", "1.2.9"));
        assertFalse(range(">1.2", "1.2.9"));
        assertThrows(IllegalArgumentException.class, () -> SemVer.Range.parse(">=a.b"));
    }

    private static boolean range(String range, String version) {
        return SemVer.Range.parse(range).contains(SemVer.Version.parse(version));
    }
}
