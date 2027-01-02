package de.swfdtf.tools;

import de.swfdtf.gameplay.CombatJuiceController;
import de.swfdtf.gameplay.PlatformerAbilities;
import de.swfdtf.graphics.ObjectMotionController;
import de.swfdtf.graphics.SceneController;
import de.swfdtf.graphics.SpriteNode;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.state.SimpleStateStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code ACTION_PLATFORMER_2D} ({@code #3034}): Side-Scrolling-Vorlage mit 3 Gegnertypen,
 * Checkpoints, Sammelobjekten, beweglichen Plattformen und Endgegner-Raum; alle Plattform-Passagen sind im
 * Headless-Physik-Replay mit reproduzierbarer Input-Sequenz abschließbar.
 */
@Timeout(120)
class ActionPlatformerStarterTest {

    @Test
    void allePlattformPassagenWerdenImBotLaufUeberquert() {
        ActionPlatformerStarter level = new ActionPlatformerStarter();
        assertEquals(3, level.passageCount());
        assertEquals(4, level.solids().size());
        assertEquals(3, ActionPlatformerStarter.EnemyType.values().length);

        ActionPlatformerStarter.Run run = level.recordBotRun();

        assertFalse(run.fell(), "der Körper darf nicht stürzen");
        assertEquals(level.passageCount(), run.passagesCleared());
        assertTrue(run.x() >= ActionPlatformerStarter.LEVEL_END - ActionPlatformerStarter.BODY_WIDTH,
                "Level-Ende nicht erreicht: x=" + run.x());
        assertTrue(run.frames() < ActionPlatformerStarter.MAX_FRAMES, "Zeitlimit überschritten");
    }

    @Test
    void replayMitGleicherInputSequenzIstReproduzierbar() {
        ActionPlatformerStarter level = new ActionPlatformerStarter();
        ActionPlatformerStarter.Run recorded = level.recordBotRun();

        ActionPlatformerStarter.Run first = level.replay(recorded.jumps());
        ActionPlatformerStarter.Run second = level.replay(recorded.jumps());

        assertEquals(recorded, first, "Replay weicht vom aufgezeichneten Lauf ab");
        assertEquals(first, second, "zwei Replays mit gleicher Sequenz müssen bitgleich sein");
        assertEquals(level.passageCount(), first.passagesCleared());
        assertFalse(first.fell());
    }

    @Test
    void ohneSprungstuerzeDerKoerperInDieErsteLuecke() {
        ActionPlatformerStarter level = new ActionPlatformerStarter();
        List<Boolean> noJumps = new ArrayList<>(Collections.nCopies(ActionPlatformerStarter.MAX_FRAMES, false));

        ActionPlatformerStarter.Run run = level.replay(noJumps);

        assertTrue(run.fell(), "ohne Sprünge muss der Körper in die erste Lücke fallen");
        assertEquals(0, run.passagesCleared());
    }

    @Test
    void levelSimulationIntegriertAbilitiesOneWayColliderUndCombatJuice() {
        ActionPlatformerStarter starter = new ActionPlatformerStarter();
        ActionPlatformerStarter.LevelSimulation sim = starter.createLevelSimulation();

        assertEquals(2, sim.oneWayCollider().oneWayPlatforms().size());
        assertEquals(1, sim.oneWayCollider().breakableBlocks().size());
        assertTrue(sim.abilities().canDash());

        // Air-Dash über 150 ms und Combat-Juice-I-Frames im selben Level
        CombatJuiceController.HitResult hit = sim.onHazardContact(1, 100.0);
        assertTrue(hit.accepted());
        assertEquals(50, hit.hitstopMillis());
        assertFalse(sim.onHazardContact(1, 100.0).accepted(), "I-Frames ignorieren Folgeschaden");
        assertTrue(sim.step(PlatformerAbilities.Input.of(1.0, false, false)).hitstopFrozen());

        // Skript-Helfer wendet I-Frames auch über StateStore an
        SimpleStateStore state = new SimpleStateStore();
        state.set("lives", 3);
        assertTrue(ActionPlatformerStarter.applyHazardContact(state, 400.0, 260.0));
        assertEquals(2, state.getInt("lives", 0));
        assertFalse(ActionPlatformerStarter.applyHazardContact(state, 400.0, 260.0));
        assertEquals(2, state.getInt("lives", 0), "Wiederholter Kontakt während I-Frames zieht kein Leben ab");
    }

    @Test
    void generierteVorlageBestehtValidationGateUndEnthaeltAlleLevelElemente(@TempDir Path dir) throws IOException {
        Path root = ProjectTemplateGenerator.generate(
                dir.resolve("platformer"), "Platformer", "2D",
                ProjectTemplateGenerator.TemplateType.ACTION_PLATFORMER_2D);

        TemplateValidationGate.GateResult result = new TemplateValidationGate().validate(root);
        assertTrue(result.passed(), () -> result.outcomes().toString());
        assertEquals(TemplateValidationGate.Stage.values().length, result.outcomes().size());

        VJavaLinter.LintReport lint = VJavaLinter.lint(root);
        assertEquals(0, lint.errorCount(), () -> lint.issues().toString());
        assertEquals(0, lint.warningCount(), () -> lint.issues().toString());

        VJavaAst.ProjectAst ast = ProjectScanner.scan(root);
        assertNotNull(ast.screens().get("platformer_hud"));
        for (String image : List.of("enemy_slime", "enemy_bat", "enemy_knight", "boss_guardian",
                "moving_plat_1", "moving_plat_2", "moving_plat_boss", "checkpoint_1", "checkpoint_2",
                "coin_1", "coin_2", "coin_3", "boss_portal", "boss_crystal")) {
            assertNotNull(ast.images().get(image), image);
        }
        for (String label : List.of("start", "stage_run", "stage_idle", "collect_coin_1", "collect_coin_2",
                "collect_coin_3", "reach_checkpoint_1", "reach_checkpoint_2", "hit_hazard",
                "boss_room", "boss_idle", "boss_hit", "boss_victory")) {
            assertNotNull(ast.labels().get(label), label);
        }
    }

    @Test
    void generiertesLevelWirdImHeadlessPhysikReplayReproduzierbarBisZumBossSiegAbgeschlossen(@TempDir Path dir)
            throws IOException {
        Path root = ProjectTemplateGenerator.generate(
                dir.resolve("platformer"), "Platformer", "2D",
                ProjectTemplateGenerator.TemplateType.ACTION_PLATFORMER_2D);
        VJavaAst.ProjectAst ast = ProjectScanner.scan(root);

        List<ObjectMotionController.MotionInput> tape = new ArrayList<>();
        StageOutcome recorded = simulateStage(ast, tape, true);
        assertTrue(recorded.movingPlatformMoved, "Bewegliche Plattform muss sich im Level bewegen");
        assertEquals(2, recorded.checkpointId, "Beide Checkpoints müssen erreicht werden");
        assertTrue(recorded.bossDefeated, "Endgegner-Raum muss bis zum Sieg abgeschlossen werden");
        assertEquals("boss_victory", recorded.finalLabel);

        StageOutcome replayed = simulateStage(ast, tape, false);
        assertEquals(recorded, replayed, "Headless-Physik-Replay muss exakt reproduzierbar sein");
    }

    private record StageOutcome(
            String finalLabel,
            int checkpointId,
            boolean bossDefeated,
            boolean movingPlatformMoved,
            float finalX,
            float finalY,
            int frames
    ) {
    }

    private static StageOutcome simulateStage(
            VJavaAst.ProjectAst ast,
            List<ObjectMotionController.MotionInput> tape,
            boolean record
    ) {
        ScriptRuntime runtime = new ScriptRuntime(ast);
        runtime.start();
        SceneController sc = runtime.getSceneController();
        boolean movingPlatformMoved = false;
        int maxFrames = record ? 900 : tape.size();
        int frame = 0;

        while (frame < maxFrames && runtime.getStatus() != ScriptRuntime.Status.ENDED) {
            if (runtime.getStatus() == ScriptRuntime.Status.WAITING_DIALOGUE) {
                runtime.advance();
                continue;
            }
            ObjectMotionController.MotionInput input;
            if (record) {
                input = choosePlatformerInput(sc, runtime.getCurrentLabel());
                tape.add(input);
            } else {
                input = tape.get(frame);
            }
            sc.updateMotion(1.0 / 60.0, input);
            SpriteNode movingPlat = sc.getActiveSprite("moving_plat_1");
            if (movingPlat != null && Math.abs(movingPlat.getTransform().getXpos() - 640.0f) > 5.0f) {
                movingPlatformMoved = true;
            }
            frame++;
        }
        while (runtime.getStatus() == ScriptRuntime.Status.WAITING_DIALOGUE) {
            runtime.advance();
        }

        SpriteNode player = sc.getActiveSprite("player");
        float fx = player != null ? player.getTransform().getXpos() : 0.0f;
        float fy = player != null ? player.getTransform().getYpos() : 0.0f;
        int cp = ((Number) Objects.requireNonNull(runtime.getStateStore().get("checkpoint_id"))).intValue();
        boolean defeated = runtime.getStateStore().getBoolean("boss_defeated", false);
        return new StageOutcome(runtime.getCurrentLabel(), cp, defeated, movingPlatformMoved, fx, fy, frame);
    }

    private static ObjectMotionController.MotionInput choosePlatformerInput(SceneController sc, String label) {
        SpriteNode player = sc.getActiveSprite("player");
        if (player == null) {
            return ObjectMotionController.MotionInput.NONE;
        }
        float px = player.getTransform().getXpos();
        boolean jump = false;
        for (String hazardTag : List.of("enemy_slime", "enemy_knight", "boss_guardian")) {
            SpriteNode hazard = sc.getActiveSprite(hazardTag);
            if (hazard != null) {
                float dx = hazard.getTransform().getXpos() - px;
                if (dx > 10.0f && dx < 140.0f) {
                    jump = true;
                }
            }
        }
        SpriteNode crystal = sc.getActiveSprite("boss_crystal");
        if ("boss_idle".equals(label) && crystal != null) {
            float dx = crystal.getTransform().getXpos() - px;
            if (dx > -20.0f && dx < 120.0f) {
                jump = true;
            }
        }
        return new ObjectMotionController.MotionInput(false, false, false, true, jump);
    }
}
