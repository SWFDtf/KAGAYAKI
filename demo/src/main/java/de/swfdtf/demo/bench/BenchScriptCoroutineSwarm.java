package de.swfdtf.demo.bench;

import de.swfdtf.parser.CoroutineScheduler;
import de.swfdtf.parser.VJavaCoreInterpreter;
import de.swfdtf.tools.ShowcaseBenchmarkSuite;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Benchmark-Showcase-Szene „1.000-Agenten-Coroutinen“ ({@code #3049}, {@code BenchScriptCoroutineSwarm}): spawnt
 * 1.000 parallel laufende {@code .vjava}-NPC-Skripte ({@code npc_swarm.vjava}) mit Wegfindung, Timer-Waits und
 * Event-Bus-Kommunikation zur CPU-Lastmessung.
 *
 * <p>Jeder NPC ist eine {@code async def}-Coroutine im {@link CoroutineScheduler}: Er läuft Etappe für Etappe zu
 * Zielzellen, wählt jeden Schritt per Greedy-Navigation mit Hindernisumgehung auf einem Pfeilerfeld (8 Richtungen,
 * Eckenschneiden verboten), wartet per {@code await sleep(...)} zwischen den Schritten und meldet Schritte und
 * Ankünfte über die Kanäle {@code bus} und {@code doneBus} an einen {@code hub}; eine {@code bell}-Coroutine schickt
 * Alarme über den Kanal {@code alarm} an ein {@code relay}, dessen Alarm-Epoche NPCs mit einer Schrecksekunde
 * beantworten. Pro Tick wird {@link #TICK_SECONDS} simuliert; die Schrittzeit ist die Dauer eines
 * {@link CoroutineScheduler#update(double)}.</p>
 *
 * <p>Die Java-Methoden {@link #isBlocked}, {@link #startCell} und {@link #goalCell} spiegeln die Skriptformeln und
 * dienen den Tests als unabhängige Referenz.</p>
 */
public final class BenchScriptCoroutineSwarm implements ShowcaseBenchmarkSuite.ShowcaseScene {

    /** Szenen-ID im Benchmark-Report. */
    public static final String ID = "bench_script_coroutine_swarm";
    /** Anzahl der NPC-Skripte. */
    public static final int AGENTS = 1_000;
    /** Seitenlänge des Gitters. */
    public static final int GRID = 64;
    /** Simulationsschritt je Tick in Sekunden. */
    public static final double TICK_SECONDS = 1.0 / 60.0;
    /** Obergrenze der Skript-Schrittzeit im 99. Perzentil laut Akzeptanzkriterium in Millisekunden. */
    public static final double P99_LIMIT_MS = 4.0;
    /** Klassenpfad-Ressource des NPC-Skripts. */
    public static final String SCRIPT_RESOURCE = "/de/swfdtf/demo/bench/npc_swarm.vjava";
    /** Modulname des NPC-Skripts. */
    public static final String MODULE = "npc_swarm";

    private static final long BUS_CAPACITY = 8192L;
    private static final long DONE_CAPACITY = 2048L;
    private static final long ALARM_CAPACITY = 64L;
    private static final long BELL_ROUNDS = 100_000L;

    private final boolean recordMoves;
    private VJavaCoreInterpreter interpreter;
    private CoroutineScheduler scheduler;
    private final List<CoroutineScheduler.Coroutine> npcs = new ArrayList<>();
    private CoroutineScheduler.Coroutine hub;
    private CoroutineScheduler.Coroutine bell;
    private CoroutineScheduler.Coroutine relay;

    /** Erzeugt die Szene ohne Bewegungsaufzeichnung (reine Lastmessung). */
    public BenchScriptCoroutineSwarm() {
        this(false);
    }

    /**
     * Erzeugt die Szene.
     *
     * @param recordMoves {@code true}, damit jeder Schritt per {@code trace} aufgezeichnet wird
     *                    ({@link #recordedMoves()}); kostet Speicher und verfälscht Lastmessungen
     */
    public BenchScriptCoroutineSwarm(boolean recordMoves) {
        this.recordMoves = recordMoves;
    }

    /**
     * Spiegel der Skriptfunktion {@code blocked}: Pfeilerfeld und Gitterrand.
     *
     * @param x Spalte
     * @param y Zeile
     * @return {@code true}, wenn die Zelle nicht begehbar ist
     */
    public static boolean isBlocked(int x, int y) {
        return x < 0 || y < 0 || x > GRID - 1 || y > GRID - 1 || (x % 4 == 2 && y % 4 == 2);
    }

    /**
     * Spiegel von {@code startX/startY}.
     *
     * @param id NPC-Nummer
     * @return {@code {x, y}} der Startzelle
     */
    public static int[] startCell(int id) {
        int x = (id * 7 + 3) % 62 + 1;
        int y = (id * 13 + 5) % 62 + 1;
        return new int[]{isBlocked(x, y) ? x + 1 : x, y};
    }

    /**
     * Spiegel von {@code goalX/goalY}.
     *
     * @param id  NPC-Nummer
     * @param leg Etappe ab {@code 0}
     * @return {@code {x, y}} der Zielzelle
     */
    public static int[] goalCell(int id, int leg) {
        int x = (id * 31 + leg * 17 + 9) % 62 + 1;
        int y = (id * 11 + leg * 29 + 21) % 62 + 1;
        return new int[]{isBlocked(x, y) ? x + 1 : x, y};
    }

    private static String loadScript() throws IOException {
        try (InputStream in = BenchScriptCoroutineSwarm.class.getResourceAsStream(SCRIPT_RESOURCE)) {
            if (in == null) {
                throw new IOException("Skript nicht gefunden: " + SCRIPT_RESOURCE);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public void setUp(ShowcaseBenchmarkSuite.GpuProbe gpu) throws IOException {
        interpreter = VJavaCoreInterpreter.fromSource("npc_swarm.vjava", loadScript());
        scheduler = new CoroutineScheduler();
        Object bus = interpreter.call(MODULE, "makeChannel", BUS_CAPACITY);
        Object doneBus = interpreter.call(MODULE, "makeChannel", DONE_CAPACITY);
        Object alarm = interpreter.call(MODULE, "makeChannel", ALARM_CAPACITY);
        npcs.clear();
        hub = scheduler.spawn(interpreter, MODULE, "hub", bus, doneBus);
        relay = scheduler.spawn(interpreter, MODULE, "relay", alarm);
        bell = scheduler.spawn(interpreter, MODULE, "bell", alarm, BELL_ROUNDS);
        for (int id = 0; id < AGENTS; id++) {
            npcs.add(scheduler.spawn(interpreter, MODULE, "npc", (long) id, bus, doneBus, recordMoves ? 1L : 0L));
        }
    }

    @Override
    public void frame(int frame, ShowcaseBenchmarkSuite.GpuProbe gpu) {
        scheduler.update(TICK_SECONDS);
    }

    @Override
    public void tearDown(ShowcaseBenchmarkSuite.GpuProbe gpu) {
        for (CoroutineScheduler.Coroutine npc : npcs) {
            npc.cancel();
        }
        hub.cancel();
        relay.cancel();
        bell.cancel();
        npcs.clear();
        scheduler.update(0.0);
    }

    /**
     * Liefert die Zahl der lebenden Coroutinen (NPCs, Hub und Glocke).
     *
     * @return Anzahl
     */
    public int activeCoroutines() {
        return scheduler.activeCount();
    }

    /**
     * Liefert die Zahl der NPC-Coroutinen, die noch laufen.
     *
     * @return Anzahl
     */
    public int runningNpcs() {
        int running = 0;
        for (CoroutineScheduler.Coroutine npc : npcs) {
            if (!npc.isTerminated()) {
                running++;
            }
        }
        return running;
    }

    /**
     * Liefert die vom Hub gezählten Event-Bus-Meldungen.
     *
     * @return Anzahl
     */
    public long busEvents() {
        return (Long) interpreter.global(MODULE, "events");
    }

    /**
     * Liefert die vom Hub gezählten Ankunftsmeldungen.
     *
     * @return Anzahl
     */
    public long arrivals() {
        return (Long) interpreter.global(MODULE, "arrivals");
    }

    /**
     * Liefert die vom Relais verarbeiteten Alarme.
     *
     * @return Anzahl
     */
    public long alarmsSent() {
        return (Long) interpreter.global(MODULE, "alarmsHandled");
    }

    /**
     * Liefert die aufgezeichneten Bewegungen {@code id * 10000 + y * 100 + x} (nur mit {@code recordMoves}).
     *
     * @return Aufzeichnung in Ausführungsreihenfolge
     */
    public long[] recordedMoves() {
        return interpreter.traceSnapshot();
    }
}
