package de.swfdtf.tools;

import de.swfdtf.gameplay.FarmSimClock;
import de.swfdtf.gameplay.FarmingTickSubsystem;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.VJavaAst;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für das Starter-Template {@code FARMING_LIFE_SIM} ({@code #3040}): Dorf-Grundstück mit 24 Feldern,
 * 3 Saatgutsorten, Gießkanne, Versandkiste und zwei NPC-Tagesplänen; Simulation über 5 In-Game-Tage lässt korrekt
 * gegossene Pflanzen reifen und schreibt Verkaufserlöse gut.
 */
@Timeout(120)
class FarmLifeSimStarterTest {

    private static final int WATERED_TURNIP_END = 10;
    private static final int WATERED_END = 20;

    @Test
    void grundstueckHat24FelderUndDreiSaatgutsorten() {
        assertEquals(24, FarmLifeSimStarter.PLOT_COUNT);
        assertEquals(3, FarmingTickSubsystem.CROPS.size());
        assertEquals(20, FarmLifeSimStarter.MAX_WATERINGS_PER_DAY);
    }

    @Test
    void simulationueber5TageLaesstGegossenePflanzenReifenUndSchreibtErloeseGut() {
        FarmLifeSimStarter farm = new FarmLifeSimStarter();
        for (int plot = 0; plot < WATERED_TURNIP_END; plot++) {
            assertTrue(farm.plant(plot, "turnip"));
        }
        for (int plot = WATERED_TURNIP_END; plot < WATERED_END; plot++) {
            assertTrue(farm.plant(plot, "potato"));
        }
        for (int plot = WATERED_END; plot < FarmLifeSimStarter.PLOT_COUNT; plot++) {
            assertTrue(farm.plant(plot, "potato"));
        }

        for (int day = 1; day <= 5; day++) {
            for (int plot = 0; plot < WATERED_END; plot++) {
                assertTrue(farm.water(plot), "Gießen an Tag " + day + " Feld " + plot);
            }
            farm.endDay();
        }

        assertEquals(5, farm.completedDays());
        assertEquals(6, farm.day());
        for (int plot = 0; plot < WATERED_END; plot++) {
            assertTrue(farm.isRipe(plot), "gegossenes Feld " + plot + " muss reif sein");
        }
        for (int plot = WATERED_END; plot < FarmLifeSimStarter.PLOT_COUNT; plot++) {
            assertFalse(farm.isRipe(plot), "ungegossenes Kontrollfeld " + plot + " darf nicht reifen");
            assertEquals(0, farm.growth(plot));
        }

        assertEquals(WATERED_END, farm.harvestRipe());
        long expected = (long) WATERED_TURNIP_END * FarmLifeSimStarter.SELL_PRICES.get("turnip")
                + (long) (WATERED_END - WATERED_TURNIP_END) * FarmLifeSimStarter.SELL_PRICES.get("potato");
        assertEquals(expected, farm.shipBox());
        assertEquals(expected, farm.balance());
        assertEquals(0, farm.harvestRipe(), "bereits geerntete Felder dürfen nicht doppelt zählen");
    }

    @Test
    void unbekannteSaatgutsorteWirdAbgelehnt() {
        FarmLifeSimStarter farm = new FarmLifeSimStarter();
        assertThrows(IllegalArgumentException.class, () -> farm.plant(0, "rose"));
    }

    @Test
    void zweiNpcTagesplaeneWechselnUeberAlleTageszeiten() {
        assertEquals(List.of("mira", "tomas"), FarmLifeSimStarter.npcIds());
        assertEquals(4, FarmLifeSimStarter.npcSchedule("mira").size());
        assertEquals(4, FarmLifeSimStarter.npcSchedule("tomas").size());
        assertThrows(IllegalArgumentException.class, () -> FarmLifeSimStarter.npcSchedule("unbekannt"));

        FarmLifeSimStarter farm = new FarmLifeSimStarter();
        assertEquals(FarmSimClock.DayPart.MORNING, farm.dayPart());
        assertEquals("Marktplatz", farm.npcLocation("mira"));
        assertEquals("Schmiede", farm.npcLocation("tomas"));

        assertEquals(FarmSimClock.DayPart.DAY, farm.advanceDayPart());
        assertEquals("Dorfplatz", farm.npcLocation("mira"));
        assertEquals("Feldweg", farm.npcLocation("tomas"));

        assertEquals(FarmSimClock.DayPart.EVENING, farm.advanceDayPart());
        assertEquals("Versandsteg", farm.npcLocation("mira"));
        assertEquals("Taverne", farm.npcLocation("tomas"));

        assertEquals(FarmSimClock.DayPart.NIGHT, farm.advanceDayPart());
        assertEquals("Haus Ost", farm.npcLocation("mira"));
        assertEquals("Haus West", farm.npcLocation("tomas"));

        farm.endDay();
        assertEquals(FarmSimClock.DayPart.MORNING, farm.dayPart());
        assertEquals("Marktplatz", farm.npcLocation("mira"));
        assertEquals("Schmiede", farm.npcLocation("tomas"));
    }

    @Test
    void generierteVorlageBestehtValidationGateUndEnthaeltHofUndNpcTagesplaene(@TempDir Path dir) throws IOException {
        Path root = ProjectTemplateGenerator.generate(
                dir.resolve("farming"), "Farming", "2D",
                ProjectTemplateGenerator.TemplateType.FARMING_LIFE_SIM);

        TemplateValidationGate.GateResult result = new TemplateValidationGate().validate(root);
        assertTrue(result.passed(), () -> result.outcomes().toString());
        assertEquals(TemplateValidationGate.Stage.values().length, result.outcomes().size());

        VJavaLinter.LintReport lint = VJavaLinter.lint(root);
        assertEquals(0, lint.errorCount(), () -> lint.issues().toString());
        assertEquals(0, lint.warningCount(), () -> lint.issues().toString());

        VJavaAst.ProjectAst ast = ProjectScanner.scan(root);
        assertNotNull(ast.screens().get("farm_hud"));
        assertNotNull(ast.screens().get("npc_schedule_screen"));
        for (String image : List.of("bg_farm", "farmer", "npc_mira", "npc_tomas",
                "shipping_box", "watering_can")) {
            assertNotNull(ast.images().get(image), image);
        }
        for (String label : List.of("start", "farm_day_loop", "work_and_sleep",
                "work_visit_and_sleep", "harvest_and_ship")) {
            assertNotNull(ast.labels().get(label), label);
        }
    }

    @Test
    void generierteVorlageSimuliert5TageLaesstGegossenePflanzenReifenUndSchreibtErloeseGut(@TempDir Path dir)
            throws IOException {
        Path root = ProjectTemplateGenerator.generate(
                dir.resolve("farming"), "Farming", "2D",
                ProjectTemplateGenerator.TemplateType.FARMING_LIFE_SIM);

        // 1. Direkte 5-Tage-Simulation auf dem generierten .vjava-Skript
        ScriptRuntime runtime = new ScriptRuntime(ProjectScanner.scan(root));
        runtime.start();
        int steps = 0;
        int choices = 0;
        while (runtime.getStatus() != ScriptRuntime.Status.ENDED && steps < 200) {
            steps++;
            if (runtime.getStatus() == ScriptRuntime.Status.WAITING_DIALOGUE) {
                runtime.advance();
            } else if (runtime.getStatus() == ScriptRuntime.Status.WAITING_MENU) {
                runtime.choose(choices++ % 2);
            } else {
                runtime.update(1.0 / 60.0);
            }
        }
        assertEquals(ScriptRuntime.Status.ENDED, runtime.getStatus());
        assertEquals(24, number(runtime.getStateStore().get("plot_count")));
        assertEquals(3, number(runtime.getStateStore().get("crop_varieties")));
        assertEquals(5, number(runtime.getStateStore().get("completed_days")));
        assertEquals(6, number(runtime.getStateStore().get("farm_day")));
        // 10 Rueben (3 Tage, 5 Gold) + 8 gegossene Kartoffeln (4 Tage, 8 Gold) = 18 Ernten, 114 Gold
        assertEquals(18, number(runtime.getStateStore().get("harvested_count")));
        assertEquals(0, number(runtime.getStateStore().get("unwatered_ripe_count")));
        assertEquals(114L, longNumber(runtime.getStateStore().get("gold_balance")));
        assertTrue(number(runtime.getStateStore().get("npc_visits")) >= 1);

        // 2. TemplateBotRunner deterministisch über die Vorlage
        TemplateManifest manifest = OfficialTemplateCatalog.manifestFor(
                ProjectTemplateGenerator.TemplateType.FARMING_LIFE_SIM);
        TemplateBotRunner runner = new TemplateBotRunner();
        TemplateBotRunner.BotRun run = runner.run(root, manifest, 3023L, 1200);
        TemplateBotRunner.BotRun replay = runner.run(root, manifest, 3023L, 1200);

        assertTrue(run.errors().isEmpty(), () -> run.errors().toString());
        assertEquals(run.finalChecksum(), replay.finalChecksum(), "Bot-Lauf muss deterministisch sein");
        assertTrue(number(run.variables().get("seasons_completed")) >= 1,
                "Bot muss mindestens einen 5-Tage-Zyklus abschließen");
        assertEquals(5, number(run.variables().get("last_completed_days")));
        assertEquals(18, number(run.variables().get("last_harvested_count")));
        assertEquals(0, number(run.variables().get("last_unwatered_ripe")));
        assertEquals(114L, longNumber(run.variables().get("last_gold_earned")));
    }

    private static int number(Object value) {
        return ((Number) Objects.requireNonNull(value)).intValue();
    }

    private static long longNumber(Object value) {
        return ((Number) Objects.requireNonNull(value)).longValue();
    }
}
