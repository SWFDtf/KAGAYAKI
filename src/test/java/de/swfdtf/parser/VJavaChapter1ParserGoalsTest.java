package de.swfdtf.parser;

import com.google.gson.JsonParser;
import de.swfdtf.parser.VJavaCapabilityChecker.Capability;
import de.swfdtf.state.SimpleStateStore;
import de.swfdtf.state.StateStore;
import de.swfdtf.tools.VpakArchiver;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.invoke.MethodHandle;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.util.spi.ToolProvider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztests für {@code #1116} bis {@code #1126} und {@code #1129}. */
class VJavaChapter1ParserGoalsTest {

    private static final String FILE = "m.vjava";

    private static VJavaCoreAst.ModuleUnit parse(String source) {
        return VJavaCoreParser.parse(FILE, source);
    }

    private static VJavaBytecodeEmitter.Emitted emit(VJavaCoreAst.ModuleUnit unit, boolean optimize) {
        VJavaTypeChecker.Result checked = VJavaTypeChecker.checkUnits(List.of(unit));
        assertFalse(checked.hasErrors(), () -> checked.diagnostics().toString());
        return VJavaBytecodeEmitter.emit(checked, unit.name(), optimize);
    }

    private static String javap(VJavaBytecodeEmitter.Emitted emitted, Path dir) throws IOException {
        Path file = Files.write(dir.resolve("Out.class"), emitted.bytes());
        StringWriter out = new StringWriter();
        PrintWriter writer = new PrintWriter(out);
        assertEquals(0, ToolProvider.findFirst("javap").orElseThrow().run(writer, writer, "-c", "-v",
                file.toString()));
        return out.toString();
    }

    private static Object invoke(VJavaBytecodeEmitter.Emitted emitted, String function, Object... args) {
        MethodHandle handle = emitted.handle(emitted.define(), function);
        try {
            return handle.invokeWithArguments(args);
        } catch (Throwable ex) {
            throw new AssertionError(ex);
        }
    }

    @Test
    void derivedJsonRoundTripsAllFields() {
        String source = """
                @derive(Json)
                sealed enum Kind:
                    Sword(damage: Int)
                    Empty
                @derive(Eq, Hash, Json, Debug)
                record Item(id: Int, weight: Float, on: Bool, name: String, tags: List[String],
                    pair: (Int, Bool), note: String?, kind: Kind, other: Kind)
                def make() -> Item = Item(9007199254740993, 0.1, true, "a\\"b", ["x", "y"], (3, false), null,
                    Sword(7), Empty)
                """.replace(",\n    pair", ", pair").replace(",\n    Sword", ", Sword");
        VJavaDerive.Trait item = VJavaDerive.elaborate(parse(source)).get("Item");
        Object value = VJavaCoreInterpreter.fromSource(FILE, source).call("m", "make");
        String json = item.toJson(value);
        Object back = item.fromJson(json);
        assertTrue(item.eq(value, back), json);
        assertEquals(item.hash(value), item.hash(back));
        assertEquals(item.debug(value), item.debug(back));
        assertEquals(json, item.toJson(back));
    }

    @Test
    void quasiQuotesReportExactPositionAndBecomeConstants() {
        VJavaParseException error = assertThrows(VJavaParseException.class,
                () -> parse("let p = path\"M 0\"\n"));
        assertTrue(error.getMessage().contains("Zeichen 3 im String, Spalte 17"), error.getMessage());
        assertThrows(VJavaParseException.class, () -> parse("let r = regex\"a(\"\n"));
        VJavaCoreInterpreter run = VJavaCoreInterpreter.fromSource(FILE, """
                let c = color"#ff8800"
                let p = path"M 0 0 C 1 1 2 2 3 3 Z"
                """);
        assertEquals(new VJavaQuasiQuotes.Color(255, 136, 0, 255), run.global("m", "c"));
        assertEquals(3, ((VJavaQuasiQuotes.SvgPath) run.global("m", "p")).segments().size());
    }

    @Test
    void signalsRejectCyclesAndPropagateInOnePass() {
        StateStore state = new SimpleStateStore();
        CyclicCheck.cycle(state);
        state.set("hp", 50.0);
        state.set("maxHp", 100.0);
        ReactiveSignals signals = new ReactiveSignals(List.of("signal $bar = $hpRatio * 200.0 + $hp",
                "signal $hpRatio = $hp / $maxHp"), state, null);
        assertEquals(List.of("hpRatio", "bar"), signals.evaluations());
        signals.set("hp", 25.0);
        assertEquals(List.of("hpRatio", "bar", "hpRatio", "bar"), signals.evaluations());
        assertEquals(0.25, state.getDouble("hpRatio", 0), 1e-12);
        assertEquals(75.0, state.getDouble("bar", 0), 1e-12);
    }

    private static final class CyclicCheck {
        static void cycle(StateStore state) {
            ReactiveSignals.SignalException error = assertThrows(ReactiveSignals.SignalException.class,
                    () -> new ReactiveSignals(List.of("signal $a = $b + 1", "signal $b = $a + 1"), state, null));
            assertEquals("CYCLIC_SIGNAL_GRAPH", error.code());
        }
    }

    @Test
    void slowConsumerThrottlesAsyncIterator() {
        VJavaCoreInterpreter run = VJavaCoreInterpreter.fromSource(FILE, """
                @async_iter
                async def produce(out: Channel[Int]):
                    var i = 0
                    while i < 5:
                        yield i
                        trace(i)
                        i = i + 1
                async def consume(it: Channel[Int]):
                    var n = 0
                    while n < 5:
                        await frame()
                        await frame()
                        let v = await recv(it)
                        print(str(v))
                        n = n + 1
                """);
        VJavaConcurrency.Channel channel = new VJavaConcurrency.Channel(1);
        CoroutineScheduler scheduler = new CoroutineScheduler();
        scheduler.spawn(run, "m", "produce", channel);
        scheduler.spawn(run, "m", "consume", channel);
        int frames = 0;
        while (scheduler.activeCount() > 0 && frames++ < 100) {
            scheduler.update(0.016);
            assertTrue(channel.buffered() <= 1);
            assertTrue(run.traceSnapshot().length <= run.output().size() + 2, "Produzent läuft voraus");
        }
        assertEquals(5, run.output().size());
        assertTrue(channel.isClosed());
    }

    @Test
    void longCoroutineStaysWithinHalfMillisecondAndTerminates() {
        VJavaCoreInterpreter run = VJavaCoreInterpreter.fromSource(FILE, """
                async def search(limit: Int):
                    var i = 0
                    var sum = 0
                    while i < limit:
                        sum = sum + i
                        i = i + 1
                    print(str(sum))
                """);
        AtomicLong time = new AtomicLong();
        VJavaBudgetScheduler scheduler = new VJavaBudgetScheduler(500_000, () -> time.getAndAdd(20_000));
        scheduler.spawn(run, "m", "search", 1000L);
        int frames = 0;
        while (scheduler.activeCount() > 0 && frames++ < 1000) {
            assertTrue(scheduler.tick(0.016) <= 500_000);
        }
        assertTrue(frames > 1);
        assertEquals(List.of("499500"), run.output());
    }

    @Test
    void eightyTemporariesFitIntoTwelveSlots(@TempDir Path dir) throws IOException {
        StringBuilder source = new StringBuilder("def chain(a: Int) -> Int:\n    let t0 = a + 1\n");
        for (int i = 1; i < 80; i++) {
            source.append("    let t").append(i).append(" = t").append(i - 1).append(" + a\n");
        }
        source.append("    return t79\n");
        VJavaBytecodeEmitter.Emitted emitted = emit(parse(source.toString()), false);
        String code = javap(emitted, dir);
        var locals = java.util.regex.Pattern.compile("locals=(\\d+)").matcher(code);
        assertTrue(locals.find());
        assertTrue(Integer.parseInt(locals.group(1)) <= 12, locals.group());
        assertEquals(241L, invoke(emitted, "chain", 3L));
    }

    @Test
    void genericScalarFunctionIsMonomorphizedWithoutBoxing(@TempDir Path dir) throws IOException {
        VJavaCoreAst.ModuleUnit unit = VJavaSpecializer.monomorphize(parse("""
                def twice[T](a: T) -> T:
                    return a + a
                """), "twice", List.of("Float"));
        VJavaBytecodeEmitter.Emitted emitted = emit(unit, true);
        String code = javap(emitted, dir);
        assertTrue(code.contains("dadd"), code);
        assertFalse(code.contains("valueOf"), code);
        assertEquals(3.0, invoke(emitted, "twice__Float", 1.5));
    }

    @Test
    void traitCallOnConcreteTypeBecomesStaticCall(@TempDir Path dir) throws IOException {
        VJavaCoreAst.ModuleUnit unit = VJavaSpecializer.devirtualize(parse("""
                trait Scale:
                    def scaled(by: Float) -> Float
                impl Scale for Float:
                    def scaled(by: Float) -> Float = self * by
                def run(x: Float) -> Float = x.scaled(3.0)
                """));
        VJavaBytecodeEmitter.Emitted emitted = emit(unit, false);
        String code = javap(emitted, dir);
        assertTrue(code.matches("(?s).*invokestatic\\s+#\\d+\\s+// Method Scale__Float__scaled:\\(DD\\)D.*"), code);
        assertFalse(code.contains("invokeinterface"));
        assertEquals(6.0, invoke(emitted, "run", 2.0));
    }

    @Test
    void hotMatrixVectorRoutineHasNoLoopOverhead(@TempDir Path dir) throws IOException {
        String source = """
                @hot
                def mul(x: Float, y: Float, z: Float, w: Float) -> Float:
                    var acc = 0.0
                    var row = 0
                    while row < 4:
                        var col = 0
                        col = 0
                        while col < 4:
                            if row * 4 + col == 0:
                                acc = acc + x
                            elif row * 4 + col == 5:
                                acc = acc + y * 2.0
                            elif row * 4 + col == 10:
                                acc = acc + z * 3.0
                            elif row * 4 + col == 15:
                                acc = acc + w * 4.0
                            col = col + 1
                        row = row + 1
                    return acc
                """.replace("        var col = 0\n            col = 0\n", "        col = 0\n")
                .replace("    var row = 0\n", "    var row = 0\n    var col = 0\n")
                .replace("        var col = 0\n", "");
        VJavaBytecodeEmitter.Emitted emitted = emit(VJavaLoopUnroller.unroll(parse(source)), true);
        String code = javap(emitted, dir);
        assertFalse(code.matches("(?s).*\\b(goto|ifeq|ifne|iflt|ifge|lcmp|lmul|ladd)\\b.*"), code);
        assertEquals(30.0, invoke(emitted, "mul", 1.0, 2.0, 3.0, 4.0));
    }

    @Test
    void reflectConfigListsBridgesAndEmittedReferences() {
        VJavaBytecodeEmitter.Emitted emitted = emit(parse("def r(x: Float) -> Float = sqrt(x)\n"), false);
        String json = VJavaAotConfig.reflectConfig(List.of(emitted.bytes()));
        List<String> names = JsonParser.parseString(json).getAsJsonArray().asList().stream()
                .map(e -> e.getAsJsonObject().get("name").getAsString()).toList();
        assertTrue(names.containsAll(List.of(emitted.className(), "java.lang.Math",
                "de.swfdtf.state.StateStore")), json);
    }

    @Test
    @org.junit.jupiter.api.Timeout(30)
    void unusedHelpersAreMissingInVpakBytecode(@TempDir Path dir) throws IOException {
        VJavaCoreAst.ModuleUnit std = VJavaCoreParser.parse("std.vjava", """
                pub def used(a: Int) -> Int = a + 1
                pub def unusedHelper(a: Int) -> Int = a + 2
                """);
        VJavaCoreAst.ModuleUnit main = parse("""
                from std import used, unusedHelper
                def start(a: Int) -> Int = used(a)
                """);
        Path release = Files.createDirectory(dir.resolve("release"));
        Files.writeString(release.resolve("project.vjava.json"), "{\"name\":\"t\"}");
        var emitted = VJavaTreeShaker.writeReleaseBytecode(List.of(std, main), Set.of("start"), release);
        Path vpak = dir.resolve("game.vpak");
        VpakArchiver.pack(release, vpak);
        try (var archive = VpakArchiver.open(vpak)) {
            String entry = "bytecode/" + emitted.get("std").className().replace('.', '/') + ".class";
            String bytes = new String(archive.readEntry(entry), java.nio.charset.StandardCharsets.ISO_8859_1);
            assertTrue(bytes.contains("used"));
            assertFalse(bytes.contains("unusedHelper"));
        }
    }

    @Test
    void unapprovedSceneApiIsBlockedBeforeBytecode() {
        VJavaAst.ScriptFileAst script = VJavaParser.parse(Path.of("mod.vjava"), """
                label start:
                    @->{
                        var s = scene;
                        engine.toString();
                    }<<
                    play music "a.ogg"
                    return
                """);
        Set<Capability> granted = EnumSet.of(Capability.EngineAccess, Capability.AudioAccess);
        SecurityException error = assertThrows(SecurityException.class,
                () -> VJavaCapabilityChecker.compile(script, granted, new JavaBlockCompiler()));
        assertTrue(error.getMessage().contains("SceneAccess"), error.getMessage());
        assertFalse(VJavaCapabilityChecker.check(script, Set.of(Capability.SceneAccess, Capability.EngineAccess))
                .isEmpty(), "play braucht AudioAccess");
        assertTrue(VJavaCapabilityChecker.check(script, EnumSet.allOf(Capability.class)).isEmpty());
        VJavaAst.ScriptFileAst escape = VJavaParser.parse(Path.of("mod.vjava"), """
                label start:
                    @->{
                        engine.getClass();
                        java.lang.System.exit(0);
                    }<<
                    return
                """);
        assertFalse(VJavaCapabilityChecker.check(escape, EnumSet.allOf(Capability.class)).isEmpty());
    }
}
