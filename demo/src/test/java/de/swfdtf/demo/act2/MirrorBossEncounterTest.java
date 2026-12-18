package de.swfdtf.demo.act2;

import de.swfdtf.demo.act2.MirrorBossEncounter.Interruption;
import de.swfdtf.demo.act2.MirrorBossEncounter.Outcome;
import de.swfdtf.demo.features.SnowWhiteActTwoBootstrap;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #3043}: Sieg und Niederlage des Spiegel-Bosskampfs {@code mirror_boss_encounter} triggern
 * jeweils eigene verzweigte Story-Labels ohne State-Lecks. Zusätzlich: 3 Phasen, Ausweichfelder,
 * Lichtstrahl-Reflektion und Dialog-Unterbrechungen; das Java-Modell stimmt mit dem vJava-Zwilling überein.
 */
class MirrorBossEncounterTest {

    private static final Set<String> VICTORY_LABELS = Set.of("mirror_boss_victory", "mirror_boss_victory_mercy",
            "mirror_boss_victory_smash");
    private static final Set<String> DEFEAT_LABELS = Set.of("mirror_boss_defeat", "mirror_boss_defeat_dwarves",
            "mirror_boss_defeat_alone", "mirror_boss_defeat_retry");
    /** Variablen, die ein Kampfausgang absichtlich unterschiedlich setzen darf (Ergebnis, nicht temporär). */
    private static final Set<String> RESULT_VARIABLES = Set.of("boss_ausgang", "boss_taktik", "boss_versuche",
            "spiegel_besiegt_mit", "zwergen_affinitaet", "kristalle", "epilog_ende", "epilog_vertrauen");

    private static Path project() {
        return SnowWhiteActTwoBootstrap.locateActTwoProject(Path.of(""));
    }

    // ------------------------------------------------------------------ Modell

    @Test
    void lightBeamReflectionPointsAtTheQueenInEveryPhase() {
        for (int phase = 1; phase <= MirrorBossEncounter.PHASES; phase++) {
            int degrees = MirrorBossEncounter.correctAngleDegrees(phase);
            double[] reflected = MirrorBossEncounter.reflect(degrees);
            double[] boss = MirrorBossEncounter.bossDirection(phase);
            assertEquals(boss[0], reflected[0], 1e-9, "x in Phase " + phase);
            assertEquals(boss[1], reflected[1], 1e-9, "y in Phase " + phase);
            assertEquals(MirrorBossEncounter.ANGLES_DEGREES[phase - 1], degrees);
            // Jeder andere Winkel verfehlt die Königin.
            for (int other : MirrorBossEncounter.ANGLES_DEGREES) {
                if (other != degrees) {
                    double[] miss = MirrorBossEncounter.reflect(other);
                    assertTrue(Math.abs(miss[0] - boss[0]) > 1e-6 || Math.abs(miss[1] - boss[1]) > 1e-6);
                }
            }
        }
    }

    @Test
    void threeMercyRoundsPerPhasePairAreVictoryWithInterruptions() {
        MirrorBossEncounter fight = new MirrorBossEncounter();
        for (int i = 0; i < 6; i++) {
            assertEquals(null, fight.outcome());
            fight.mercy();
        }
        assertEquals(Outcome.VICTORY, fight.outcome());
        assertEquals(List.of(Interruption.SHIELD_CRACKS, Interruption.PHASE_TRANSITION, Interruption.SHIELD_CRACKS,
                Interruption.PHASE_TRANSITION, Interruption.SHIELD_CRACKS), fight.interruptions());
        assertEquals(MirrorBossEncounter.Tactic.MERCY, fight.tactic());
        assertThrows(IllegalStateException.class, fight::mercy);
    }

    @Test
    void dodgeFieldsDecideDamage() {
        MirrorBossEncounter fight = new MirrorBossEncounter();
        int hazard = MirrorBossEncounter.hazardField(1, 1);
        int safe = (hazard + 1) % MirrorBossEncounter.FIELDS;
        fight.smash(safe, MirrorBossEncounter.correctAngleIndex(1));
        assertEquals((long) MirrorBossEncounter.PLAYER_HP, fight.variables().get("mb_hp"));
        MirrorBossEncounter hit = new MirrorBossEncounter();
        hit.smash(hazard, MirrorBossEncounter.correctAngleIndex(1));
        assertEquals((long) MirrorBossEncounter.PLAYER_HP - 1, hit.variables().get("mb_hp"));
    }

    @Test
    void hesitatingLosesAndResetLeavesNoResidue() {
        MirrorBossEncounter fight = new MirrorBossEncounter();
        fight.hesitate();
        fight.hesitate();
        assertEquals(List.of(Interruption.LOW_HEALTH), fight.interruptions());
        fight.hesitate();
        assertEquals(Outcome.DEFEAT, fight.outcome());
        fight.reset();
        assertEquals(new MirrorBossEncounter().variables(), fight.variables());
        assertEquals(null, fight.outcome());
        assertTrue(fight.interruptions().isEmpty());
    }

    // ------------------------------------------------------------------ Skript: eigene Branches

    @Test
    void victoryAndDefeatTriggerOwnBranchedStoryLabels() {
        ActTwoPlayer.Result mercy = fight(movesToVictory(false), List.of());
        ActTwoPlayer.Result smash = fight(movesToVictory(true), List.of());
        ActTwoPlayer.Result dwarves = fight(hesitate3(), List.of(0));
        ActTwoPlayer.Result alone = fight(hesitate3(), List.of(1));

        assertTrue(mercy.ended() && smash.ended() && dwarves.ended() && alone.ended());
        assertTrue(mercy.labels().contains("mirror_boss_victory_mercy"), mercy.labels().toString());
        assertTrue(smash.labels().contains("mirror_boss_victory_smash"), smash.labels().toString());
        assertTrue(dwarves.labels().contains("mirror_boss_defeat_dwarves"), dwarves.labels().toString());
        assertTrue(alone.labels().contains("mirror_boss_defeat_alone"), alone.labels().toString());
        for (ActTwoPlayer.Result victory : List.of(mercy, smash)) {
            assertTrue(victory.labels().contains("mirror_boss_victory"));
            assertTrue(disjoint(victory.labels(), DEFEAT_LABELS), "Sieg betritt Niederlagen-Label");
            assertEquals("sieg", victory.variables().get("boss_ausgang"));
        }
        for (ActTwoPlayer.Result defeat : List.of(dwarves, alone)) {
            assertTrue(defeat.labels().contains("mirror_boss_defeat"));
            assertTrue(disjoint(defeat.labels(), VICTORY_LABELS), "Niederlage betritt Siegs-Label");
            assertEquals("niederlage", defeat.variables().get("boss_ausgang"));
        }
        // Die vier Zweige sind paarweise verschieden und führen in verschiedene Epiloge bzw. Zustände.
        assertNotEquals(mercy.variables().get("boss_taktik"), smash.variables().get("boss_taktik"));
        assertNotEquals(dwarves.variables().get("spiegel_besiegt_mit"), alone.variables().get("spiegel_besiegt_mit"));
        // Der zweite Versuch nach der Niederlage ist ein eigener Zweig und endet im Sieg.
        List<Integer> retryPicks = new ArrayList<>(hesitate3());
        retryPicks.add(2);
        retryPicks.addAll(movesToVictory(false));
        ActTwoPlayer.Result retry = ActTwoPlayer.playPicks(project(), "mirror_boss_encounter", Map.of(), null,
                retryPicks);
        assertTrue(retry.ended());
        assertTrue(retry.labels().contains("mirror_boss_defeat_retry"), retry.labels().toString());
        assertTrue(retry.labels().contains("mirror_boss_victory_mercy"), retry.labels().toString());
        assertEquals("sieg", retry.variables().get("boss_ausgang"));
    }

    // ------------------------------------------------------------------ Skript: keine State-Lecks

    @Test
    void noStateLeaksAfterVictoryDefeatOrRetry() {
        Map<String, Object> fresh = new MirrorBossEncounter().variables();
        ActTwoPlayer.Result victory = fight(movesToVictory(false), List.of());
        ActTwoPlayer.Result defeat = fight(hesitate3(), List.of(0));
        List<Integer> retryPicks = new ArrayList<>(hesitate3());
        retryPicks.add(2);
        retryPicks.addAll(movesToVictory(false));
        ActTwoPlayer.Result retry = ActTwoPlayer.playPicks(project(), "mirror_boss_encounter", Map.of(), null,
                retryPicks);
        ActTwoPlayer.Result smash = fight(movesToVictory(true), List.of());

        for (ActTwoPlayer.Result run : List.of(victory, defeat, retry, smash)) {
            assertTrue(run.ended());
            for (Map.Entry<String, Object> e : fresh.entrySet()) {
                assertEquals(e.getValue(), ((Number) run.variables().get(e.getKey())).longValue(),
                        "Temporäre Kampfvariable nicht zurückgesetzt: " + e.getKey());
            }
        }
        // Gleiche Variablennamen in jedem Ausgang: kein Zweig legt eigene Reste an.
        Set<String> keys = new TreeSet<>(victory.variables().keySet());
        for (ActTwoPlayer.Result run : List.of(defeat, retry, smash)) {
            assertEquals(keys, new TreeSet<>(run.variables().keySet()));
        }
        // Unterschiede zwischen den Ausgängen betreffen nur die Ergebnis-Variablen.
        for (ActTwoPlayer.Result run : List.of(defeat, retry, smash)) {
            for (String key : keys) {
                if (!Objects.equals(victory.variables().get(key), run.variables().get(key))) {
                    assertTrue(RESULT_VARIABLES.contains(key), "Unerwarteter Unterschied in " + key);
                }
            }
        }
        // Sieg nach Niederlage und Retry gleicht dem direkten Sieg (bis auf den Versuchszähler).
        Map<String, Object> retryVars = new LinkedHashMap<>(retry.variables());
        assertEquals(1L, ((Number) retryVars.remove("boss_versuche")).longValue());
        Map<String, Object> victoryVars = new LinkedHashMap<>(victory.variables());
        victoryVars.remove("boss_versuche");
        assertEquals(victoryVars, retryVars);
    }

    // ------------------------------------------------------------------ Zwillings-Konsistenz Java <-> Skript

    @Test
    void javaModelAndScriptTwinAgreeOnRandomFights() {
        Random random = new Random(3043);
        int victories = 0;
        int defeats = 0;
        Set<Interruption> seen = new LinkedHashSet<>();
        for (int game = 0; game < 120; game++) {
            MirrorBossEncounter model = new MirrorBossEncounter();
            List<Integer> picks = new ArrayList<>();
            while (model.outcome() == null) {
                int move = random.nextInt(3);
                if (move == 0) {
                    picks.add(0);
                    model.mercy();
                } else if (move == 1) {
                    int field = random.nextInt(3);
                    int angle = random.nextInt(3);
                    picks.addAll(List.of(1, field, angle));
                    model.smash(field, angle);
                } else {
                    picks.add(2);
                    model.hesitate();
                }
            }
            String stop = model.outcome() == Outcome.VICTORY ? "mirror_boss_victory" : "mirror_boss_defeat";
            ActTwoPlayer.Result run = ActTwoPlayer.playPicks(project(), "mirror_boss_encounter", Map.of(), stop, picks);
            assertEquals(stop, run.labels().get(run.labels().size() - 1), "Spiel " + game);
            for (Map.Entry<String, Object> e : model.variables().entrySet()) {
                assertEquals(e.getValue(), ((Number) run.variables().get(e.getKey())).longValue(),
                        "Spiel " + game + " Variable " + e.getKey());
            }
            assertEquals(count(model.interruptions(), Interruption.PHASE_TRANSITION), lines(run, "Genug!"),
                    "Spiel " + game);
            assertEquals(count(model.interruptions(), Interruption.SHIELD_CRACKS), lines(run, "Halt ein!"),
                    "Spiel " + game);
            assertEquals(count(model.interruptions(), Interruption.LOW_HEALTH), lines(run, "nur noch ein Herz"),
                    "Spiel " + game);
            seen.addAll(model.interruptions());
            if (model.outcome() == Outcome.VICTORY) {
                victories++;
            } else {
                defeats++;
            }
        }
        assertTrue(victories > 0 && defeats > 0, "Beide Ausgänge müssen vorkommen: " + victories + "/" + defeats);
        assertEquals(Set.of(Interruption.values()), seen);
    }

    @Test
    void everyFightIsDecidedWellWithinTheRoundLimit() {
        Random random = new Random(30430);
        int longest = 0;
        for (int game = 0; game < 500; game++) {
            MirrorBossEncounter fight = new MirrorBossEncounter();
            while (fight.outcome() == null) {
                switch (random.nextInt(3)) {
                    case 0 -> fight.mercy();
                    case 1 -> fight.smash(random.nextInt(3), random.nextInt(3));
                    default -> fight.hesitate();
                }
            }
            longest = Math.max(longest, (int) (long) (Long) fight.variables().get("mb_round"));
        }
        assertTrue(longest <= MirrorBossEncounter.MAX_ROUNDS, "Längster Kampf: " + longest + " Runden");
    }

    // ------------------------------------------------------------------ Hilfen

    private static ActTwoPlayer.Result fight(List<Integer> moves, List<Integer> afterwards) {
        List<Integer> picks = new ArrayList<>(moves);
        picks.addAll(afterwards);
        return ActTwoPlayer.playPicks(project(), "mirror_boss_encounter", Map.of(), null, picks);
    }

    private static List<Integer> hesitate3() {
        return List.of(2, 2, 2);
    }

    private static List<Integer> movesToVictory(boolean smash) {
        List<Integer> picks = new ArrayList<>();
        MirrorBossEncounter model = new MirrorBossEncounter();
        while (model.outcome() == null) {
            if (!smash) {
                picks.add(0);
                model.mercy();
            } else {
                int phase = (int) (long) (Long) model.variables().get("mb_phase");
                int round = (int) (long) (Long) model.variables().get("mb_round") + 1;
                int field = (MirrorBossEncounter.hazardField(phase, round) + 1) % MirrorBossEncounter.FIELDS;
                int angle = MirrorBossEncounter.correctAngleIndex(phase);
                picks.addAll(List.of(1, field, angle));
                model.smash(field, angle);
            }
        }
        assertEquals(Outcome.VICTORY, model.outcome());
        return picks;
    }

    private static boolean disjoint(List<String> labels, Set<String> forbidden) {
        for (String label : labels) {
            if (forbidden.contains(label)) {
                return false;
            }
        }
        return true;
    }

    private static long count(List<Interruption> list, Interruption type) {
        return list.stream().filter(i -> i == type).count();
    }

    private static long lines(ActTwoPlayer.Result run, String fragment) {
        return run.dialogues().stream().filter(d -> d.contains(fragment)).count();
    }
}
