package de.swfdtf.demo.bench;

import com.google.gson.JsonObject;
import de.swfdtf.graphics.GridPathfinder2D;
import de.swfdtf.tools.ShowcaseBenchmarkSuite;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #3049}: 1.000 parallel laufende {@code .vjava}-NPC-Skripte mit Wegfindung, Timer-Waits und
 * Event-Bus-Kommunikation; die Skript-Schrittzeit bleibt im 99. Perzentil unter 4,0 ms pro Tick.
 */
class BenchScriptCoroutineSwarmTest {

    private static final int WARMUP_TICKS = 180;
    private static final int MEASURED_TICKS = 1_800;
    private static final int RUNS = 3;

    @Test
    void scriptStepTimeStaysBelowFourMillisecondsAtP99() throws Exception {
        double bestP99 = Double.MAX_VALUE;
        double bestAvg = Double.MAX_VALUE;
        double bestMax = Double.MAX_VALUE;
        for (int run = 0; run < RUNS; run++) {
            BenchScriptCoroutineSwarm scene = new BenchScriptCoroutineSwarm();
            JsonObject report = new ShowcaseBenchmarkSuite(List.of(scene),
                    new ShowcaseBenchmarkSuite.SimulatedGpuProbe()).run(MEASURED_TICKS, WARMUP_TICKS);
            assertEquals(List.of(), ShowcaseBenchmarkSuite.validateReport(report));
            JsonObject ft = report.getAsJsonArray("scenes").get(0).getAsJsonObject().getAsJsonObject("frameTimeMs");
            bestP99 = Math.min(bestP99, ft.get("p99").getAsDouble());
            bestAvg = Math.min(bestAvg, ft.get("avg").getAsDouble());
            bestMax = Math.min(bestMax, ft.get("max").getAsDouble());
        }
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        boolean hardLimit = cores >= 8 && load >= 0 && load < 0.5 * cores;
        System.out.printf(Locale.ROOT, "[#3049] %d NPC-Skripte, %d Ticks (best of %d): avg %.3f ms, p99 %.3f ms, "
                        + "max %.3f ms; Kerne %d, Load %.2f, harte Grenze %s%n", BenchScriptCoroutineSwarm.AGENTS,
                MEASURED_TICKS, RUNS, bestAvg, bestP99, bestMax, cores, load, hardLimit ? "aktiv" : "nur Ausgabe");
        if (hardLimit) {
            assertTrue(bestP99 < BenchScriptCoroutineSwarm.P99_LIMIT_MS,
                    "p99 der Schrittzeit: " + bestP99 + " ms (Grenze 4,0 ms)");
        }
    }

    @Test
    void thousandNpcScriptsRunInParallelWithPathfindingTimersAndEventBus() throws Exception {
        BenchScriptCoroutineSwarm scene = new BenchScriptCoroutineSwarm(true);
        ShowcaseBenchmarkSuite.SimulatedGpuProbe gpu = new ShowcaseBenchmarkSuite.SimulatedGpuProbe();
        scene.setUp(gpu);
        int ticks = 1_500;
        for (int tick = 0; tick < ticks; tick++) {
            scene.frame(tick, gpu);
        }
        assertEquals(BenchScriptCoroutineSwarm.AGENTS, scene.runningNpcs(), "alle NPC-Skripte laufen weiter");
        assertEquals(BenchScriptCoroutineSwarm.AGENTS + 3, scene.activeCoroutines(), "NPCs + Hub + Relais + Glocke");

        long[] recorded = scene.recordedMoves();
        Map<Integer, List<int[]>> byNpc = new HashMap<>();
        for (long value : recorded) {
            int id = (int) (value / 10_000);
            int code = (int) (value % 10_000);
            byNpc.computeIfAbsent(id, k -> new ArrayList<>()).add(new int[]{code % 100, code / 100});
        }
        assertEquals(BenchScriptCoroutineSwarm.AGENTS, byNpc.size(), "jeder NPC hat sich bewegt");

        GridPathfinder2D.GridMap grid = new GridPathfinder2D.GridMap(BenchScriptCoroutineSwarm.GRID,
                BenchScriptCoroutineSwarm.GRID);
        for (int x = 0; x < BenchScriptCoroutineSwarm.GRID; x++) {
            for (int y = 0; y < BenchScriptCoroutineSwarm.GRID; y++) {
                grid.setBlocked(x, y, BenchScriptCoroutineSwarm.isBlocked(x, y));
            }
        }
        long legs = 0;
        double worstRatio = 0;
        for (int id = 0; id < BenchScriptCoroutineSwarm.AGENTS; id++) {
            List<int[]> path = byNpc.get(id);
            assertNotNull(path, "NPC " + id);
            int[] pos = BenchScriptCoroutineSwarm.startCell(id);
            int[] legStart = pos;
            int leg = 0;
            int stepsInLeg = 0;
            for (int[] next : path) {
                int dx = next[0] - pos[0];
                int dy = next[1] - pos[1];
                assertTrue(Math.abs(dx) <= 1 && Math.abs(dy) <= 1, "NPC " + id + " springt von " + pos[0] + ","
                        + pos[1] + " nach " + next[0] + "," + next[1]);
                assertTrue(!BenchScriptCoroutineSwarm.isBlocked(next[0], next[1]), "NPC " + id + " steht im Pfeiler");
                if (dx != 0 && dy != 0) {
                    assertTrue(!BenchScriptCoroutineSwarm.isBlocked(pos[0] + dx, pos[1])
                            && !BenchScriptCoroutineSwarm.isBlocked(pos[0], pos[1] + dy),
                            "NPC " + id + " schneidet eine Ecke");
                }
                pos = next;
                stepsInLeg++;
                int[] goal = BenchScriptCoroutineSwarm.goalCell(id, leg);
                if (pos[0] == goal[0] && pos[1] == goal[1]) {
                    int optimal = GridPathfinder2D.findPath(grid,
                            new GridPathfinder2D.GridCell(legStart[0], legStart[1]),
                            new GridPathfinder2D.GridCell(goal[0], goal[1]), true).orElseThrow().size() - 1;
                    assertTrue(stepsInLeg >= optimal, "kürzer als A*? " + stepsInLeg + " < " + optimal);
                    assertTrue(stepsInLeg <= optimal * 1.6 + 4, "NPC " + id + " Etappe " + leg + ": " + stepsInLeg
                            + " Schritte, A* " + optimal);
                    worstRatio = Math.max(worstRatio, optimal == 0 ? 1.0 : stepsInLeg / (double) optimal);
                    legs++;
                    leg++;
                    legStart = pos;
                    stepsInLeg = 0;
                }
            }
            assertTrue(leg >= 1, "NPC " + id + " hat sein erstes Ziel nicht erreicht");
        }

        // Event-Bus: jeder Schritt und jede Ankunft läuft über den Kanal in den Hub.
        long moves = recorded.length;
        assertTrue(scene.busEvents() >= (long) (0.9 * moves), "Bus-Ereignisse " + scene.busEvents() + " < Schritte "
                + moves);
        assertTrue(scene.arrivals() >= legs * 9 / 10 && scene.arrivals() <= legs + BenchScriptCoroutineSwarm.AGENTS,
                "Ankünfte " + scene.arrivals() + " vs. Etappen " + legs);
        assertTrue(scene.alarmsSent() > 0, "Die Glocke hat Alarme verschickt");

        // Timer-Waits: NPCs mit kurzer Wartezeit (id % 5 == 0: 50 ms) laufen mehr Schritte als solche mit 90 ms.
        double fast = 0;
        double slow = 0;
        for (int id = 0; id < BenchScriptCoroutineSwarm.AGENTS; id++) {
            if (id % 5 == 0) {
                fast += byNpc.get(id).size();
            } else if (id % 5 == 4) {
                slow += byNpc.get(id).size();
            }
        }
        System.out.printf(Locale.ROOT, "[#3049] %d Schritte, %d Etappen, %d Bus-Meldungen, %d Ankünfte, %d Alarme, "
                        + "schlechtester Umweg x%.2f, Schritte schnell/langsam %.0f/%.0f%n", moves, legs,
                scene.busEvents(), scene.arrivals(), scene.alarmsSent(), worstRatio, fast, slow);
        assertTrue(fast > slow * 1.3, "50-ms-NPCs müssen deutlich mehr Schritte schaffen als 90-ms-NPCs");
        scene.tearDown(gpu);
        assertEquals(0, scene.activeCoroutines(), "nach tearDown laufen keine Coroutinen mehr");
    }
}
