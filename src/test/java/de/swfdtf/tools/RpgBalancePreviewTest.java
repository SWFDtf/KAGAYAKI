package de.swfdtf.tools;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.gameplay.DamageType;
import de.swfdtf.gameplay.DamageTypeMatrix;
import de.swfdtf.gameplay.LootTable;
import de.swfdtf.gameplay.RpgTurnBattleSystem;
import de.swfdtf.ui.TextWidget;
import de.swfdtf.ui.ThemePalette;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztests für {@link RpgBalancePreview} ({@code #3054}, {@code TOP_DOWN_RPG}):
 * erwarteter Gold-/XP-Gewinn pro Dungeon-Ebene, Warnung vor unbesiegbaren HP/Schaden-Kurven,
 * rechnerische Erkennung von 0-Schaden-Treffern samt Markierung im Studio-Inspector.
 */
class RpgBalancePreviewTest {

    @Test
    void calculatesExpectedGoldXpAndItemDropsPerDungeonFloor() {
        LootTable slimeLoot = new LootTable(
                "slime_loot",
                2,
                List.of(
                        new LootTable.Entry("potion", 3, 1, 1),
                        new LootTable.Entry("gel", 1, 2, 4)),
                "gold",
                10,
                20);
        LootTable batLoot = new LootTable(
                "bat_loot",
                1,
                List.of(new LootTable.Entry("wing", 1, 1, 3)),
                "gold",
                30,
                50);

        RpgBalancePreview.HeroBaseline hero = new RpgBalancePreview.HeroBaseline("Mira", 40, 12, 5, 8, 16);
        RpgBalancePreview.EnemySpec slime = new RpgBalancePreview.EnemySpec(
                "slime", "Schleim", 18, 8, 4, 0.75, 20, slimeLoot);
        RpgBalancePreview.EnemySpec bat = new RpgBalancePreview.EnemySpec(
                "bat", "Fledermaus", 20, 9, 5, 0.25, 40, batLoot);

        RpgBalancePreview.DungeonFloorSpec floor1 = new RpgBalancePreview.DungeonFloorSpec(
                1, "Eingangsstollen", 4, List.of(slime, bat));

        RpgBalancePreview.BalanceReport report = RpgBalancePreview.analyze(hero, List.of(floor1));
        assertFalse(report.hasImbalances());
        assertEquals(1, report.floors().size());

        // Pro Kampf: Gold = 0.75 * 15 + 0.25 * 40 = 21.25 -> 4 Kämpfe = 85.0
        // Pro Kampf: XP   = 0.75 * 20 + 0.25 * 40 = 25.0  -> 4 Kämpfe = 100.0
        RpgBalancePreview.FloorSummary summary = report.floors().get(0);
        assertEquals(85.0, summary.expectedGold(), 1e-6);
        assertEquals(100.0, summary.expectedXp(), 1e-6);
        assertEquals(85.0, report.totalExpectedGold(), 1e-6);
        assertEquals(100.0, report.totalExpectedXp(), 1e-6);
        // Erwartete Item-Drops: potion = 4 * 0.75 * 2 * (3/4) * 1.0 = 4.5; wing = 4 * 0.25 * 1 * 1.0 * 2.0 = 2.0
        assertEquals(4.5, summary.expectedItemDrops().get("potion"), 1e-6);
        assertEquals(2.0, summary.expectedItemDrops().get("wing"), 1e-6);
    }

    @Test
    void detectsZeroDamageHitsAndUnwinnableCurvesAndMarksEnemyInInspector() {
        LootTable loot = new LootTable("loot", 1, List.of(new LootTable.Entry("potion", 1, 1, 1)), "gold", 10, 10);
        RpgBalancePreview.HeroBaseline hero = new RpgBalancePreview.HeroBaseline("Mira", 30, 10, 5, 8, 16);

        // 1. 0-Schaden-Treffer des Helden (Verteidigung >= Heldenangriff -> 0 Schaden, unbesiegbar)
        RpgBalancePreview.EnemySpec ironGolem = new RpgBalancePreview.EnemySpec(
                "iron_golem", "Eisengolem", 25, 9, 12, 1.0, 50, loot);
        // 2. 0-Schaden-Treffer durch physische Immunität via DamageTypeMatrix
        DamageTypeMatrix matrix = new DamageTypeMatrix();
        matrix.setAffinity("ghost", DamageType.PHYSICAL, DamageTypeMatrix.Affinity.IMMUNITY);
        RpgTurnBattleSystem.Fighter ghostFighter = new RpgTurnBattleSystem.Fighter(
                "ghost", "Spektralwächter", 20, 0, 8, 2, 0, 6);
        RpgBalancePreview.EnemySpec ghost = RpgBalancePreview.EnemySpec.fromFighter(
                ghostFighter, matrix, 1.0, 35, loot);
        // 3. Unbesiegbare HP-/Schadenskurve (Held macht 2 Schaden -> 20 Züge, Gegner macht 15 -> 2 Züge)
        RpgBalancePreview.EnemySpec dreadKnight = new RpgBalancePreview.EnemySpec(
                "dread_knight", "Schreckensritter", 40, 20, 8, 1.0, 80, loot);
        // 4. 0-Schaden-Treffer des Gegners (Gegnerangriff <= Heldenverteidigung)
        RpgBalancePreview.EnemySpec weakBug = new RpgBalancePreview.EnemySpec(
                "weak_bug", "Käfer", 10, 4, 2, 1.0, 5, loot);
        // 5. Ausgeglichener Gegner
        RpgBalancePreview.EnemySpec balancedWolf = new RpgBalancePreview.EnemySpec(
                "wolf", "Höhlenwolf", 18, 9, 4, 1.0, 20, loot);

        RpgBalancePreview.DungeonFloorSpec floor = new RpgBalancePreview.DungeonFloorSpec(
                1, "Prüfebene", 5, List.of(ironGolem, ghost, dreadKnight, weakBug, balancedWolf));

        RpgBalancePreview inspector = new RpgBalancePreview();
        RpgBalancePreview.BalanceReport report = inspector.update(hero, List.of(floor));

        assertTrue(report.hasImbalances());
        assertEquals(4, report.markedEnemies().size());

        // Eisengolem: 0-Schaden-Treffer erkannt & im Inspector markiert
        assertTrue(report.isEnemyMarked("iron_golem"));
        assertTrue(inspector.isEnemyMarkedInInspector("iron_golem"));
        RpgBalancePreview.EnemyBalanceRow golemRow = report.floors().get(0).enemies().get(0);
        assertEquals(0, golemRow.heroDamagePerHit());
        assertEquals(Integer.MAX_VALUE, golemRow.turnsToKillEnemy());
        assertTrue(golemRow.hasZeroDamageImbalance());
        assertTrue(golemRow.isUnwinnable());
        assertTrue(golemRow.imbalances().contains(RpgBalancePreview.ImbalanceKind.ZERO_DAMAGE_HERO_HIT));
        TextWidget golemWidget = inspector.enemyRowWidget("iron_golem");
        assertNotNull(golemWidget);
        assertTrue(golemWidget.getText().contains("[UNWUCHT]"));
        assertEquals(ThemePalette.ERROR, golemWidget.getColorHex());

        // Spektralwächter: 0-Schaden durch Immunität markiert
        assertTrue(inspector.isEnemyMarkedInInspector("ghost"));
        assertEquals(0, report.floors().get(0).enemies().get(1).heroDamagePerHit());

        // Schreckensritter: unbesiegbare Kurve markiert
        assertTrue(inspector.isEnemyMarkedInInspector("dread_knight"));
        assertTrue(report.floors().get(0).enemies().get(2).imbalances()
                .contains(RpgBalancePreview.ImbalanceKind.UNWINNABLE_DAMAGE_CURVE));

        // Käfer: 0-Schaden-Treffer des Gegners markiert
        assertTrue(inspector.isEnemyMarkedInInspector("weak_bug"));
        assertTrue(report.floors().get(0).enemies().get(3).imbalances()
                .contains(RpgBalancePreview.ImbalanceKind.ZERO_DAMAGE_ENEMY_HIT));

        // Wolf: ausgeglichen und nicht markiert
        assertFalse(report.isEnemyMarked("wolf"));
        assertFalse(inspector.isEnemyMarkedInInspector("wolf"));
        TextWidget wolfWidget = inspector.enemyRowWidget("wolf");
        assertNotNull(wolfWidget);
        assertTrue(wolfWidget.getText().contains("[OK]"));
        assertEquals(ThemePalette.TEXT_MUTED, wolfWidget.getColorHex());
    }

    @Test
    void integratesWithTopDownRpgTemplateAndStudioWindowController(@TempDir Path tempDir) throws Exception {
        Path projectDir = ProjectTemplateGenerator.generate(
                tempDir.resolve("rpg"), "RPG Studio", "2D", ProjectTemplateGenerator.TemplateType.TOP_DOWN_RPG);

        EngineConfig config = EngineConfig.builder()
                .engineMode(EngineMode.STUDIO_DUAL_WINDOW)
                .projectDir(projectDir)
                .headless(true)
                .smokeTest(true)
                .build();

        try (EngineApplication app = new EngineApplication(config)) {
            app.initialize();
            StudioWindowController studio = app.getApi().getService(StudioWindowController.class);
            assertNotNull(studio);

            RpgBalancePreview preview = studio.rpgBalancePreview();
            assertNotNull(preview);
            assertNotNull(preview.lastReport(), "Studio muss den RPG-Balancer beim Start vorbefüllen");
            assertFalse(preview.lastReport().hasImbalances(),
                    "Standard-Dungeon der TOP_DOWN_RPG-Vorlage muss ausgewogen sein");
            assertTrue(preview.lastReport().totalExpectedGold() > 0.0);
            assertTrue(preview.lastReport().totalExpectedXp() > 0.0);

            // Nachträgliche Unwucht im Studio-Inspector prüfen
            LootTable loot = new LootTable("boss_loot", 1, List.of(new LootTable.Entry("relic", 1, 1, 1)),
                    "gold", 50, 50);
            RpgBalancePreview.EnemySpec invincible = new RpgBalancePreview.EnemySpec(
                    "obsidian_shell", "Obsidianpanzer", 30, 6, 99, 1.0, 100, loot);
            preview.update(TopDownRpgStarter.defaultHeroBaseline(false),
                    List.of(new RpgBalancePreview.DungeonFloorSpec(2, "Tiefengewölbe", 2, List.of(invincible))));

            assertTrue(preview.isEnemyMarkedInInspector("obsidian_shell"));
            assertTrue(preview.summaryText().contains("Unwuchten: 1"));
        }
    }
}
