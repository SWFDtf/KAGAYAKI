package de.swfdtf.tools;

import de.swfdtf.parser.CoroutineScheduler;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaCoreInterpreter;
import de.swfdtf.parser.VJavaTypeChecker;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5249}: Der Interpreter über KIR liefert für alle Testprogramme dasselbe Ergebnis wie der
 * AST-Interpreter. Die Testprogramme decken Kontrollfluss, {@code match}, Coroutinen, generierte Programme und VN-
 * Skripte mit {@code menu} ab; jedes gesenkte Modul wird zusätzlich verifiziert und als KIR-Text round-getrippt.
 */
class IrLoweringTest {

    /** Kernprogramme: Kontrollfluss und Pattern-Matching (Modulname → Quelltext). */
    static final Map<String, String> PROGRAMS = Map.of(
            "ctl", """
                    module ctl
                    def fact(n: Int) -> Int:
                        var acc = 1
                        var i = 2
                        while i <= n:
                            acc = acc * i
                            i = i + 1
                        return acc
                    def fib(n: Int) -> Int:
                        if n < 2:
                            return n
                        return fib(n - 1) + fib(n - 2)
                    def sign(x: Int) -> Int:
                        if x < 0:
                            return -1
                        elif x == 0:
                            return 0
                        else:
                            return 1
                    def nested(n: Int) -> Int:
                        var total = 0
                        var i = 0
                        while i < n:
                            var j = 0
                            while j <= i:
                                if (i + j) % 3 == 0 || j == 2:
                                    total = total + i * j
                                else:
                                    total = total - 1
                                j = j + 1
                            i = i + 1
                        return total
                    def shadow(n: Int) -> Int:
                        let x = n
                        var r = 0
                        if n > 2:
                            let x = n * 10
                            r = x
                        return r + x
                    def logic(a: Bool, b: Bool, c: Bool) -> Int:
                        trace(1)
                        if a && (b || c):
                            return 1
                        return if !a && b then 2 else 3
                    def mix(x: Float, n: Int) -> Float:
                        var acc = 0.0
                        var i = 0
                        while i < n:
                            acc = acc + sqrt(toFloat(i)) * x - x / (toFloat(i) + 1.0)
                            i = i + 1
                        return acc
                    def early(n: Int) -> Int:
                        var i = 0
                        while true:
                            if i * i > n:
                                return i
                            i = i + 1
                    """,
            "pm", """
                    module pm
                    def pick(n: Int) -> Int = match n:
                        0 => 100
                        1 => 200
                        k when k < 0 => 0 - k
                        k when k % 2 == 0 => k * 2
                        _ => 7
                    def flag(x: Bool) -> Int = match x:
                        true => 1
                        false => 0
                    def probe(n: Int, r: Bool) -> Bool:
                        trace(n)
                        return r
                    def guards(x: Int, y: Int) -> Int = match x:
                        v when probe(1, v > 100) => 1
                        v when probe(2, v == y) => 2
                        _ when probe(3, true) => 3
                        _ => 4
                    def inLoop(n: Int) -> Int:
                        var s = 0
                        var i = 0 - 2
                        while i < n:
                            s = s + match i:
                                -1 => 1000
                                0 => 100
                                j when j > 3 => j * j
                                _ => 1
                            i = i + 1
                        return s
                    def floats(x: Float) -> Int = match x:
                        0.5 => 1
                        1.5 => 2
                        _ => 3
                    def side(n: Int) -> Unit:
                        match n:
                            1 => trace(10)
                            _ => trace(20)
                        trace(n)
                    """);

    private static final long[] INTS = {-7, -1, 0, 1, 2, 3, 4, 9, 10};
    private static final double[] FLOATS = {-1.5, 0.0, 0.5, 1.5, 4.0, 10.25};

    private static List<Object[]> argumentSets(KagayakiIr.Function f) {
        List<Object[]> sets = new ArrayList<>();
        Random rnd = KirProgramGenerator.random(f.name().hashCode());
        int rounds = f.params().isEmpty() ? 1 : 24;
        for (int r = 0; r < rounds; r++) {
            Object[] args = new Object[f.params().size()];
            for (int i = 0; i < args.length; i++) {
                args[i] = switch (f.params().get(i).type()) {
                    case INT -> INTS[rnd.nextInt(INTS.length)];
                    case FLOAT -> FLOATS[rnd.nextInt(FLOATS.length)];
                    default -> rnd.nextBoolean();
                };
            }
            sets.add(args);
        }
        return sets;
    }

    private static Object normalize(Object o) {
        return o == VJavaCoreInterpreter.UNIT ? null : o;
    }

    private static void assertValid(KagayakiIr.Module m) {
        assertEquals(List.of(), IrVerifier.verify(m), KagayakiIr.print(m));
        assertEquals(List.of(), KagayakiIr.verify(m));
        assertEquals(m, KagayakiIr.parse(KagayakiIr.print(m)), "Round-Trip");
    }

    @Test
    void controlFlowAndPatternMatchingGiveTheSameResultsAsTheAstInterpreter() {
        int compared = 0;
        for (Map.Entry<String, String> e : PROGRAMS.entrySet()) {
            String module = e.getKey();
            KagayakiIr.Module kir = IrLowering.lowerSource(module + ".vjava", e.getValue());
            assertValid(kir);
            for (KagayakiIr.Function f : kir.functions()) {
                for (Object[] args : argumentSets(f)) {
                    VJavaCoreInterpreter ast = VJavaCoreInterpreter.fromSource(module + ".vjava", e.getValue());
                    IrInterpreter ir = new IrInterpreter(kir).setStepLimit(5_000_000L);
                    Object expected = normalize(ast.call(module, f.name(), args));
                    Object actual = ir.call(f.name(), args);
                    String what = module + "." + f.name() + Arrays.toString(args);
                    assertEquals(expected, actual, what);
                    List<Long> astTrace = new ArrayList<>();
                    for (long t : ast.traceSnapshot()) {
                        astTrace.add(t);
                    }
                    assertEquals(astTrace, ir.trace(), "trace " + what);
                    compared++;
                }
            }
        }
        assertTrue(compared > 200, "zu wenige Vergleiche: " + compared);
    }

    @Test
    void generatedProgramsGiveTheSameResultsAsTheAstInterpreter() {
        int compared = 0;
        for (int i = 0; i < 400; i++) {
            KirProgramGenerator.Program p = new KirProgramGenerator(0x5249L * 17 + i).generate(i);
            String file = p.module() + ".vjava";
            KagayakiIr.Module kir = IrLowering.lowerSource(file, p.source());
            assertEquals(List.of(), IrVerifier.verify(kir), p.source());
            assertEquals(kir, KagayakiIr.parse(KagayakiIr.print(kir)), "Round-Trip\n" + p.source());
            VJavaCoreInterpreter ast = VJavaCoreInterpreter.fromSource(file, p.source());
            Random rnd = KirProgramGenerator.random(i);
            for (KirProgramGenerator.Fn fn : p.functions()) {
                for (int round = 0; round < 3; round++) {
                    Object[] args = IrInterpreterDifferentialTest.arguments(fn.params(), rnd);
                    Object expected = ast.call(p.module(), fn.name(), args);
                    Object actual = new IrInterpreter(kir).setStepLimit(5_000_000L).call(fn.name(), args);
                    assertTrue(IrInterpreterDifferentialTest.same(expected, actual), p.module() + "." + fn.name()
                            + Arrays.toString(args) + ": AST " + expected + " ≠ KIR " + actual + "\n" + p.source());
                    compared++;
                }
            }
        }
        assertTrue(compared >= 1200, "Vergleiche: " + compared);
    }

    @Test
    void loweringProducesRealBasicBlocksPhisAndSourceAnchors() {
        KagayakiIr.Module kir = IrLowering.lowerSource("ctl.vjava", PROGRAMS.get("ctl"));
        KagayakiIr.Function nested = kir.function("nested");
        assertTrue(nested.blocks().size() >= 8, "verschachtelte Schleifen und if erzeugen viele Blöcke");
        long phis = nested.blocks().stream().flatMap(b -> b.instructions().stream())
                .filter(i -> i.opcode() == KagayakiIr.Opcode.PHI).count();
        assertTrue(phis >= 4, "Schleifenköpfe und Joins brauchen Phis: " + phis);
        assertEquals(0, nested.blocks().get(0).predecessors().size());
        for (KagayakiIr.Block b : nested.blocks()) {
            assertTrue(b.terminator().anchor() != null && b.terminator().anchor().line() >= 1);
        }
        KagayakiIr.Module pm = IrLowering.lowerSource("pm.vjava", PROGRAMS.get("pm"));
        String text = KagayakiIr.print(pm);
        assertTrue(text.contains("cmp.eq"), "Literalmuster werden zu Vergleichen");
        assertTrue(pm.function("guards").blocks().size() >= 8, "Guards erzeugen eigene Blöcke");
    }

    @Test
    void nonScalarPatternsAreRejectedExplicitly() {
        String source = """
                module adt
                enum Opt:
                    Some(v: Int)
                    None
                def f(o: Opt) -> Int = match o:
                    Some(v) => v
                    None => 0
                def g(x: Int) -> Int = match Some(x):
                    Some(v) => v
                    None => 0
                """;
        // f hat keine skalare Signatur und wird übersprungen; g enthält ein Konstruktormuster im Rumpf.
        IrLowering.UnsupportedConstructException ex = assertThrows(IrLowering.UnsupportedConstructException.class,
                () -> IrLowering.lowerSource("adt.vjava", source));
        assertTrue(ex.getMessage().contains("nicht in KIR senkbar"), ex.getMessage());
    }

    // =================================================================================================================
    // Coroutinen
    // =================================================================================================================

    private static final String COROUTINES = """
            module co
            async def worker(id: Int, steps: Int) -> Int:
                var i = 0
                while i < steps:
                    trace(id * 1000 + i)
                    let dt = await frame()
                    i = i + 1
                return i
            async def child(n: Int) -> Int:
                await sleep(0.05)
                trace(n)
                return n * 2
            async def parent(n: Int):
                trace(0 - n)
                let r = await child(n)
                trace(r)
            async def accumulate(speed: Float, ticks: Int) -> Float:
                var x = 0.0
                var t = 0
                while t < ticks:
                    let dt = await frame()
                    x = x + speed * dt
                    t = t + 1
                return x
            async def pingPong(n: Int) -> Int:
                var total = 0
                var i = 0
                while i < n:
                    if i % 2 == 0:
                        await sleep(0.03)
                    else:
                        let dt = await frame()
                    total = total + i
                    trace(total)
                    i = i + 1
                return total
            """;

    @Test
    void coroutinesSuspendAndResumeLikeTheAstScheduler() {
        KagayakiIr.Module kir = IrLowering.lowerSource("co.vjava", COROUTINES);
        assertValid(kir);
        VJavaCoreInterpreter ast = VJavaCoreInterpreter.fromSource("co.vjava", COROUTINES);
        CoroutineScheduler scheduler = new CoroutineScheduler();
        IrInterpreter ir = new IrInterpreter(kir);
        List<CoroutineScheduler.Coroutine> astTasks = new ArrayList<>();
        List<IrInterpreter.Task> irTasks = new ArrayList<>();
        Object[][] spawns = {
            {"worker", 1L, 3L}, {"worker", 2L, 5L}, {"parent", 4L}, {"parent", 5L},
            {"accumulate", 2.5, 4L}, {"pingPong", 6L}
        };
        for (Object[] s : spawns) {
            Object[] args = Arrays.copyOfRange(s, 1, s.length);
            astTasks.add(scheduler.spawn(ast, "co", (String) s[0], args));
            irTasks.add(ir.spawn((String) s[0], args));
        }
        double[] dts = {0.02, 0.016, 0.05, 0.01, 0.03, 0.04, 0.02, 0.02, 0.1, 0.016, 0.016, 0.016};
        int traceSeen = 0;
        for (int tick = 0; tick < dts.length; tick++) {
            scheduler.update(dts[tick]);
            ir.update(dts[tick]);
            assertEquals(scheduler.activeCount(), ir.activeCount(), "lebende Coroutinen nach Tick " + tick);
            long[] astTrace = ast.traceSnapshot();
            List<Long> astList = new ArrayList<>();
            for (long v : astTrace) {
                astList.add(v);
            }
            assertEquals(astList, ir.trace(), "Trace nach Tick " + tick);
            for (int i = 0; i < spawns.length; i++) {
                assertEquals(astTasks.get(i).isDone(), irTasks.get(i).isDone(), spawns[i][0] + " Tick " + tick);
                if (astTasks.get(i).isDone()) {
                    assertEquals(normalize(astTasks.get(i).result()), irTasks.get(i).result(),
                            spawns[i][0] + " Ergebnis");
                }
            }
            traceSeen = astTrace.length;
        }
        assertTrue(traceSeen > 15, "Coroutinen haben beobachtbar gearbeitet: " + traceSeen);
        assertTrue(irTasks.stream().allMatch(IrInterpreter.Task::isDone));
    }

    // =================================================================================================================
    // VN-Skripte mit menu
    // =================================================================================================================

    private static final String SCRIPT = """
            default gold = 10
            default visits = 0

            label start:
                narrator "Willkommen. Gold: [gold]"
                menu "Wohin?":
                    "Markt":
                        $ gold = gold - 3
                        narrator "Markt: [gold]"
                    "Burg" if visits < 2:
                        $ visits = visits + 1
                        jump burg
                    "Tresor" disabled if gold < 12 -> tresor
                    "Ende" -> ende
                if gold < 0:
                    narrator "Pleite"
                    return
                jump start

            label burg:
                $ i = 0
                while i < 3:
                    $ i = i + 1
                    $ gold = gold + i
                    "Runde [i], Gold [gold]"
                if gold > 20 and visits > 1:
                    "reich"
                elif gold > 12 or not (visits == 1):
                    "mittel"
                else:
                    "arm"
                jump start

            label tresor:
                narrator "Tresor: [gold]"
                $ gold = gold * 2

            label ende:
                "Ende mit [gold] Gold nach [visits] Besuchen"
                return
            """;

    private static VJavaAst.ProjectAst project(Path dir, String script) throws IOException {
        Files.writeString(dir.resolve("main.vjava"), script, StandardCharsets.UTF_8);
        return ProjectScanner.scan(dir);
    }

    /** Läuft den AST-Interpreter und liefert Ereignisse; {@code choices} wird mit den gewählten Indizes gefüllt. */
    private static List<String> runAst(VJavaAst.ProjectAst project, long seed, List<Integer> choices) {
        ScriptRuntime rt = new ScriptRuntime(project);
        rt.start("start");
        List<String> events = new ArrayList<>();
        Random rnd = KirProgramGenerator.random(seed);
        for (int steps = 0; steps < 400 && rt.getStatus() != ScriptRuntime.Status.ENDED; steps++) {
            switch (rt.getStatus()) {
                case WAITING_DIALOGUE -> {
                    ScriptRuntime.DialoguePrompt d = rt.getActiveDialogue();
                    events.add("say:" + (d.speakerId() == null ? "-" : d.speakerId()) + "|" + d.interpolatedText());
                    rt.advance();
                }
                case WAITING_MENU -> {
                    ScriptRuntime.MenuPrompt m = rt.getActiveMenu();
                    StringBuilder sb = new StringBuilder("menu:" + (m.caption() == null ? "-" : m.caption()));
                    List<Integer> legal = new ArrayList<>();
                    for (ScriptRuntime.ChoiceOption o : m.options()) {
                        sb.append('|').append(o.text()).append(':').append(o.enabled()).append(':')
                                .append(o.visible());
                        if (o.enabled() && o.visible()) {
                            legal.add(o.index());
                        }
                    }
                    events.add(sb.toString());
                    int pick = legal.get(rnd.nextInt(legal.size()));
                    choices.add(pick);
                    rt.choose(pick);
                }
                default -> throw new IllegalStateException("unerwarteter Status " + rt.getStatus());
            }
        }
        events.add("end:" + rt.getStatus());
        return events;
    }

    private static final Pattern PLACEHOLDER = Pattern.compile("\\[([A-Za-z_][A-Za-z0-9_]*)]");

    private static String interpolate(String text, Object[] values, int from) {
        Matcher m = PLACEHOLDER.matcher(text);
        StringBuilder out = new StringBuilder();
        int idx = from;
        while (m.find()) {
            m.appendReplacement(out, Matcher.quoteReplacement(String.valueOf(values[idx++])));
        }
        m.appendTail(out);
        return out.toString();
    }

    /** Führt das gesenkte Skript im KIR-Interpreter aus, wählt {@code choices} und liefert Ereignisse. */
    private static List<String> runIr(IrLowering.LoweredScript script, List<Integer> choices) {
        List<String> events = new ArrayList<>();
        int[] next = {0};
        IrInterpreter ir = new IrInterpreter(script.module(), (name, args) -> {
            List<String> t = script.texts();
            if (name.equals("say")) {
                long speaker = (Long) args[0];
                events.add("say:" + (speaker < 0 ? "-" : t.get((int) speaker)) + "|"
                        + interpolate(t.get((int) (long) (Long) args[1]), args, 2));
                return null;
            }
            long caption = (Long) args[0];
            StringBuilder sb = new StringBuilder("menu:" + (caption < 0 ? "-" : t.get((int) caption)));
            for (int i = 1; i < args.length; i += 3) {
                boolean enabled = (Boolean) args[i + 1];
                boolean visible = enabled || !(Boolean) args[i + 2];
                sb.append('|').append(t.get((int) (long) (Long) args[i])).append(':').append(enabled).append(':')
                        .append(visible);
            }
            events.add(sb.toString());
            return (long) choices.get(next[0]++);
        });
        ir.call("main");
        events.add("end:ENDED");
        return events;
    }

    @Test
    void menuScriptsGiveTheSameEventsAsTheScriptRuntime(@TempDir Path dir) throws IOException {
        VJavaAst.ProjectAst project = project(dir, SCRIPT);
        IrLowering.LoweredScript lowered = IrLowering.lowerScript(project, "start");
        assertValid(lowered.module());
        KagayakiIr.Function main = lowered.module().function("main");
        long menus = main.blocks().stream().flatMap(b -> b.instructions().stream())
                .filter(i -> "menu".equals(i.callee())).count();
        assertEquals(1, menus);
        assertTrue(main.blocks().size() >= 15, "Labels, Schleife, if und Menüzweige sind Basisblöcke");
        int distinct = 0;
        java.util.Set<List<String>> seen = new java.util.HashSet<>();
        for (long seed = 0; seed < 60; seed++) {
            List<Integer> choices = new ArrayList<>();
            List<String> expected = runAst(project, seed, choices);
            List<String> actual = runIr(lowered, choices);
            assertEquals(expected, actual, "Seed " + seed + " Wahlen " + choices);
            if (seen.add(expected)) {
                distinct++;
            }
        }
        assertTrue(distinct >= 8, "unterschiedliche Pfade: " + distinct + " Beispiel: "
                + runAst(project, 0, new ArrayList<>()));
    }

    @Test
    void unsupportedScriptConstructsAreRejected(@TempDir Path dir) throws IOException {
        VJavaAst.ProjectAst withCall = project(dir, """
                label start:
                    call sub
                    return
                label sub:
                    return
                """);
        assertThrows(IrLowering.UnsupportedConstructException.class, () -> IrLowering.lowerScript(withCall, "start"));
        assertFalse(IrLowering.lowerScript(project(dir, "label start:\n    \"x\"\n    return\n"), "start")
                .texts().isEmpty());
    }

    @Test
    void typecheckedSourceWithErrorsIsRejected() {
        VJavaTypeChecker.Result r = VJavaTypeChecker.checkSource("bad.vjava", "module bad\ndef f() -> Int = true\n");
        assertTrue(r.hasErrors());
        assertThrows(IllegalArgumentException.class,
                () -> IrLowering.lowerSource("bad.vjava", "module bad\ndef f() -> Int = true\n"));
    }
}
