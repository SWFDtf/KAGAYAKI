package de.swfdtf.demo.features;

import de.swfdtf.demo.act2.ActTwoPlayerAccess;
import de.swfdtf.demo.features.SnowWhiteEpilogueRouter.Epilogue;
import de.swfdtf.demo.features.SnowWhiteEpilogueRouter.Flags;
import de.swfdtf.demo.features.SnowWhiteEpilogueRouter.Tactic;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.VJavaAst;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #3044}: Die JUnit-Matrix weist die Erreichbarkeit aller 4 Epiloge aus definierten
 * Flag-Kombinationen (Mine-Geheimnisse, Bosskampf-Taktik, Zwergen-Affinität) nach, im Java-Router und im
 * vJava-Zwilling {@code akt2_epilog_matrix} mit je eigenem Kapitel-Label.
 */
class SnowWhiteEpilogueRouterTest {

    private static Path project() {
        return SnowWhiteActTwoBootstrap.locateActTwoProject(Path.of(""));
    }

    @Test
    void definedFlagCombinationsReachEachOfTheFourEpilogues() {
        Map<Flags, Epilogue> defined = new LinkedHashMap<>();
        defined.put(new Flags(0, Tactic.MERCY, 3), Epilogue.HERZ_DER_BERGE);
        defined.put(new Flags(2, Tactic.MERCY, 2), Epilogue.HERZ_DER_BERGE);
        defined.put(new Flags(0, Tactic.SMASH, 4), Epilogue.KRISTALLKRONE);
        defined.put(new Flags(3, Tactic.SMASH, 2), Epilogue.KRISTALLKRONE);
        defined.put(new Flags(1, Tactic.MERCY, 2), Epilogue.STILLE_WAHRHEIT);
        defined.put(new Flags(0, Tactic.MERCY, 0), Epilogue.STILLE_WAHRHEIT);
        defined.put(new Flags(1, Tactic.SMASH, 2), Epilogue.GLANZ_DER_MINE);
        defined.put(new Flags(3, Tactic.SMASH, 1), Epilogue.GLANZ_DER_MINE);
        for (Map.Entry<Flags, Epilogue> e : defined.entrySet()) {
            assertEquals(e.getValue(), SnowWhiteEpilogueRouter.route(e.getKey()), e.getKey().toString());
        }
        assertEquals(EnumSet.allOf(Epilogue.class), EnumSet.copyOf(defined.values()));
    }

    @Test
    void exhaustiveMatrixReachesExactlyFourDistinctEpiloguesAndEachFlagMatters() {
        Map<Epilogue, Integer> reach = new EnumMap<>(Epilogue.class);
        for (int secrets = 0; secrets <= 3; secrets++) {
            for (Tactic tactic : Tactic.values()) {
                for (int affinity = 0; affinity <= 6; affinity++) {
                    reach.merge(SnowWhiteEpilogueRouter.route(new Flags(secrets, tactic, affinity)), 1, Integer::sum);
                }
            }
        }
        assertEquals(EnumSet.allOf(Epilogue.class), reach.keySet());
        for (Epilogue epilogue : Epilogue.values()) {
            assertTrue(reach.get(epilogue) >= 4, epilogue + " nur " + reach.get(epilogue) + " Kombinationen");
        }
        // Jedes der drei Eingabe-Flags ändert in mindestens einer Kombination den Epilog.
        assertTrue(SnowWhiteEpilogueRouter.route(new Flags(1, Tactic.MERCY, 2))
                != SnowWhiteEpilogueRouter.route(new Flags(2, Tactic.MERCY, 2)), "Geheimnisse");
        assertTrue(SnowWhiteEpilogueRouter.route(new Flags(0, Tactic.MERCY, 3))
                != SnowWhiteEpilogueRouter.route(new Flags(0, Tactic.SMASH, 3)), "Taktik");
        assertTrue(SnowWhiteEpilogueRouter.route(new Flags(0, Tactic.MERCY, 2))
                != SnowWhiteEpilogueRouter.route(new Flags(0, Tactic.MERCY, 3)), "Affinität");
    }

    @Test
    void variablesMapToFlags() {
        Flags flags = SnowWhiteEpilogueRouter.flagsOf(Map.of("minen_geheimnisse", 2L, "boss_taktik",
                "zerschlagung", "zwergen_affinitaet", 4));
        assertEquals(new Flags(2, Tactic.SMASH, 4), flags);
        assertEquals(new Flags(0, Tactic.MERCY, 0), SnowWhiteEpilogueRouter.flagsOf(Map.of()));
        assertEquals(Tactic.MERCY, Tactic.fromId("keine"));
    }

    @Test
    void scriptTwinRoutesEveryFlagCombinationToTheSameOwnChapter() {
        VJavaAst.ProjectAst ast = ProjectScanner.scan(project());
        for (Epilogue epilogue : Epilogue.values()) {
            assertTrue(ast.labels().containsKey(epilogue.label()), "Kapitel-Label fehlt: " + epilogue.label());
        }
        Set<String> chapterLabels = new HashSet<>();
        for (Epilogue epilogue : Epilogue.values()) {
            chapterLabels.add(epilogue.label());
        }
        Map<Epilogue, Set<String>> chapterText = new EnumMap<>(Epilogue.class);
        for (int secrets = 0; secrets <= 3; secrets++) {
            for (Tactic tactic : Tactic.values()) {
                for (int affinity = 0; affinity <= 5; affinity++) {
                    Flags flags = new Flags(secrets, tactic, affinity);
                    Epilogue expected = SnowWhiteEpilogueRouter.route(flags);
                    Map<String, Object> vars = new LinkedHashMap<>();
                    vars.put("minen_geheimnisse", (long) secrets);
                    vars.put("boss_taktik", tactic.id());
                    vars.put("zwergen_affinitaet", (long) affinity);
                    ActTwoPlayerAccess.Result run = ActTwoPlayerAccess.play(project(), "akt2_epilog_matrix", vars);
                    assertTrue(run.ended(), flags.toString());
                    assertEquals(expected.id(), run.variables().get("epilog_ende"), flags.toString());
                    List<String> visitedChapters = new ArrayList<>(run.labels());
                    visitedChapters.retainAll(chapterLabels);
                    assertEquals(List.of(expected.label()), visitedChapters, flags.toString());
                    chapterText.computeIfAbsent(expected, k -> new HashSet<>()).addAll(run.dialogues());
                }
            }
        }
        // Eigenständige Kapitel: jedes besitzt eigene Dialogzeilen, die in keinem anderen Kapitel vorkommen.
        for (Epilogue a : Epilogue.values()) {
            Set<String> own = new HashSet<>(chapterText.get(a));
            for (Epilogue b : Epilogue.values()) {
                if (a != b) {
                    own.removeAll(chapterText.get(b));
                }
            }
            assertTrue(own.size() >= 3, a + " hat nur " + own.size() + " eigene Zeilen");
        }
    }
}
