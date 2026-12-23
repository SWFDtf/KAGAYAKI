package de.swfdtf.parser;

import com.sun.management.ThreadMXBean;
import de.swfdtf.state.SimplePersistentAccess;
import de.swfdtf.state.SimpleStateStore;
import de.swfdtf.tools.VJavaLinter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanzkriterien der Ziele #1066–#1075 und #1112–#1115. */
class Chapter1CompilerGoalsTest {

    private static VJavaTypeChecker.Result check(String source) {
        return VJavaTypeChecker.checkSource("main.vjava", source);
    }

    private static VJavaCoreInterpreter interpreter(VJavaCoreAst.ModuleUnit unit) {
        VJavaTypeChecker.Result result = VJavaTypeChecker.checkUnits(List.of(unit));
        assertFalse(result.hasErrors(), () -> result.diagnostics().toString());
        return VJavaCoreInterpreter.fromChecked(result);
    }

    private static VJavaCoreInterpreter interpreter(String source) {
        return interpreter(VJavaCoreParser.parse("main.vjava", source));
    }

    /** #1066: 10.000 Vektor-Additionen ohne Heap-Allokation. */
    @Test
    void vectorAdditionLoopAllocatesNothing() throws Throwable {
        VJavaCoreAst.ModuleUnit unit = VJavaScalarReplacement.apply(VJavaCoreParser.parse("vec.vjava", """
                struct Vec2(x: Float, y: Float)

                def run(n: Int) -> Float:
                    let step = Vec2(1.0, 2.0)
                    var acc = Vec2(0.0, 0.0)
                    var i = 0
                    while i < n:
                        acc = Vec2(acc.x + step.x, acc.y + step.y)
                        i = i + 1
                    return acc.x + acc.y
                """));
        VJavaTypeChecker.Result checked = VJavaTypeChecker.checkUnits(List.of(unit));
        assertFalse(checked.hasErrors(), () -> checked.diagnostics().toString());
        VJavaBytecodeEmitter.Emitted emitted = VJavaBytecodeEmitter.emit(checked, "vec");
        assertTrue(emitted.functions().containsKey("run"), () -> emitted.diagnostics().toString());
        MethodHandle run = emitted.handle(emitted.define(), "run");
        ThreadMXBean threads = (ThreadMXBean) ManagementFactory.getThreadMXBean();
        double sum = 0;
        for (int i = 0; i < 2000; i++) {
            sum += (double) run.invokeExact(10_000L);
        }
        long best = Long.MAX_VALUE;
        for (int i = 0; i < 20; i++) {
            long before = threads.getCurrentThreadAllocatedBytes();
            sum += (double) run.invokeExact(10_000L);
            best = Math.min(best, threads.getCurrentThreadAllocatedBytes() - before);
        }
        assertEquals(2020 * 30_000.0, sum);
        assertEquals(0L, best);
    }

    /** Ziel der Aufrufstellen-Tests. */
    public static final class Greeter {
        /** Liefert die Länge. */
        public int twice(int x) {
            return 2 * x;
        }
    }

    /** #1067: monomorphe Aufrufstelle löst genau einmal auf; Lambdas über LambdaMetafactory. */
    @Test
    void monomorphicCallSiteLinksOnce() throws Throwable {
        VJavaCallSites.InlineCacheSite site = (VJavaCallSites.InlineCacheSite) VJavaCallSites.virtualCall(
                MethodHandles.lookup(), "twice", MethodType.methodType(int.class, Object.class, int.class));
        MethodHandle call = site.dynamicInvoker();
        for (int i = 0; i < 1000; i++) {
            assertEquals(2 * i, (int) call.invokeExact((Object) new Greeter(), i));
        }
        assertEquals(1, site.linkCount());
        MethodHandle seven = MethodHandles.lookup().findStatic(Chapter1CompilerGoalsTest.class, "seven",
                MethodType.methodType(int.class));
        assertEquals(7, VJavaCallSites.lambda(MethodHandles.lookup(), IntSupplier.class, "getAsInt",
                MethodType.methodType(int.class), seven).getAsInt());
    }

    private static int seven() {
        return 7;
    }

    /** #1068: Konfliktkette und Exit-Code, sonst reproduzierbares Lockfile. */
    @Test
    void resolverReportsConflictChainAndWritesLock(@TempDir Path dir) throws IOException {
        Path manifest = dir.resolve("manifest.json");
        Files.writeString(manifest, """
                {"dependencies": {"a": "^1.0.0", "b": "^1.0.0"},
                 "packages": {"a": {"1.0.0": {"lib": "^1.0.0"}}, "b": {"1.0.0": {"lib": "~2.1"}},
                              "lib": {"1.2.0": {}, "2.1.3": {}}}}
                """);
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        PrintStream sink = new PrintStream(err, true, StandardCharsets.UTF_8);
        int code = VJavaPackageResolver.run(new String[]{manifest.toString()}, sink, sink);
        assertEquals(1, code);
        String message = err.toString(StandardCharsets.UTF_8);
        assertTrue(message.contains("root -> a@1.0.0 verlangt lib ^1.0.0"), message);
        assertTrue(message.contains("root -> b@1.0.0 verlangt lib ~2.1"), message);
        assertFalse(Files.exists(dir.resolve("vjava.lock")));

        Files.writeString(manifest, """
                {"dependencies": {"a": "*"},
                 "packages": {"a": {"2.0.0": {"lib": "^9"}, "1.0.0": {"lib": "^1.0.0"}}, "lib": {"1.2.0": {}}}}
                """);
        assertEquals(0, VJavaPackageResolver.run(new String[]{manifest.toString()}, sink, sink));
        String lock = Files.readString(dir.resolve("vjava.lock"));
        assertTrue(lock.contains("\"version\": \"1.0.0\""), lock);
        VJavaPackageResolver.run(new String[]{manifest.toString()}, sink, sink);
        assertEquals(lock, Files.readString(dir.resolve("vjava.lock")));
    }

    /** #1069: Re-Export über Fassade und Linter-Warnung mit exakter Empfehlung. */
    @Test
    void reExportAndDeprecationWarning(@TempDir Path dir) throws IOException {
        VJavaTypeChecker.Result facade = VJavaTypeChecker.checkUnits(List.of(
                VJavaCoreParser.parse("other.vjava", "pub def twice(x: Int) -> Int = x * 2\n"),
                VJavaCoreParser.parse("facade.vjava", "pub use other::twice as double\n"),
                VJavaCoreParser.parse("app.vjava", "from facade import double\ndef run() -> Int = double(4)\n")));
        assertFalse(facade.hasErrors(), () -> facade.diagnostics().toString());
        assertEquals(8L, VJavaCoreInterpreter.fromChecked(facade).call("app", "run"));

        Files.createDirectories(dir.resolve("scripts"));
        Files.writeString(dir.resolve("scripts/main.vjava"), """
                label start:
                    return

                @deprecated("nutze move_spline")
                def move_to(x: Int) -> Int = x

                def run() -> Int = move_to(1)
                """);
        List<VJavaLinter.LintIssue> issues = VJavaLinter.lint(dir).issues().stream()
                .filter(i -> i.code().equals("DEPRECATED_SYMBOL")).toList();
        assertEquals(1, issues.size(), () -> VJavaLinter.lint(dir).issues().toString());
        assertEquals(VJavaLinter.Severity.WARNING, issues.get(0).severity());
        assertTrue(issues.get(0).message().contains("nutze move_spline"));
    }

    /** #1070: Schreiben auf globale $-Variable in @pure fn. */
    @Test
    void pureFunctionMustNotWriteGlobals() {
        VJavaTypeChecker.Result bad = check("""
                var $gold = 0

                @pure fn earn(x: Int) -> Int:
                    $gold = x
                    return x
                """);
        assertTrue(bad.has(VJavaDiagnostic.Code.IMPURE_IN_PURE_FN), () -> bad.diagnostics().toString());
        assertFalse(check("@pure fn id(x: Int) -> Int:\n    var y = x\n    y = y + 1\n    return y\n").hasErrors());
    }

    /** #1071: Debug wirft mit Quellzeile, Release entfernt die Prüfungen. */
    @Test
    void contractsThrowInDebugAndVanishInRelease() {
        VJavaCoreAst.ModuleUnit unit = VJavaCoreParser.parse("main.vjava", """
                struct Health(value: Int) invariant value >= 0

                def half(x: Int) -> Int:
                    requires x > 0
                    ensures result < x
                    return x / 2

                def broken() -> Int:
                    let h = Health(0 - 1)
                    return h.value
                """);
        ContractViolationException e = assertThrows(ContractViolationException.class,
                () -> interpreter(unit).call("main", "half", 0L));
        assertEquals(4, e.getLineNumber());
        assertEquals(4L, interpreter(unit).call("main", "half", 8L));
        assertThrows(ContractViolationException.class, () -> interpreter(unit).call("main", "broken"));
        VJavaCoreAst.ModuleUnit release = VJavaContracts.release(unit);
        assertFalse(release.toString().contains("__contract"));
        assertEquals(0L, interpreter(release).call("main", "half", 0L));
    }

    /** #1072: Slicing, Bereiche und get?. */
    @Test
    void rangesSlicesAndSafeGet() {
        SimpleStateStore state = new SimpleStateStore();
        SimplePersistentAccess persistent = new SimplePersistentAccess();
        assertEquals(List.of(20, 30), eval("[10, 20, 30, 40][1:-1]", state, persistent));
        assertEquals("Option.None", String.valueOf(eval("[10, 20, 30, 40][1:-1].get?(5)", state, persistent)));
        assertEquals("Option.Some(30)", String.valueOf(eval("[10, 20, 30].get?(2)", state, persistent)));
        assertEquals(List.of(0, 1, 2), eval("0..3", state, persistent));
        assertEquals(List.of(0, 1, 2, 3), eval("0..=3", state, persistent));
    }

    private static Object eval(String expr, SimpleStateStore state, SimplePersistentAccess persistent) {
        return ConditionEvaluator.evaluate(expr, state, persistent);
    }

    /** #1073: ungültiges Regex schlägt beim Parsen mit Spalte fehl; Heredocs werden eingerückt getrimmt. */
    @Test
    void regexLiteralsAreCheckedAndHeredocsDedented() {
        VJavaParseException e = assertThrows(VJavaParseException.class,
                () -> VJavaCoreParser.parse("main.vjava", "let p = r\"[abc\"\n"));
        assertTrue(e.getMessage().contains("Spalte 1"), e.getMessage());
        VJavaCoreInterpreter vm = interpreter("""
                def text() -> String:
                    let t = \"""
                        Hallo
                          "Welt"
                        \"""
                    return t
                """);
        assertEquals("Hallo\n  \"Welt\"", vm.call("main", "text"));
    }

    /** #1074: Rumpfänderung in A übersetzt keines der 20 abhängigen Module neu. */
    @Test
    void privateBodyEditRecompilesNoDependents() {
        Map<String, String> sources = new LinkedHashMap<>();
        String a = "def helper(x: Int) -> Int = x + 1\npub def api(x: Int) -> Int = helper(x)\n";
        sources.put("a.vjava", a);
        for (int i = 0; i < 20; i++) {
            sources.put("m" + i + ".vjava", "from a import api\ndef run() -> Int = api(" + i + ")\n");
        }
        VJavaIncrementalCompiler compiler = new VJavaIncrementalCompiler();
        assertEquals(21, compiler.compile(sources).recompiled().size());
        sources.put("a.vjava", a.replace("x + 1", "x + 2"));
        assertEquals(java.util.Set.of("a"), compiler.compile(sources).recompiled());
        sources.put("a.vjava", "pub def api(x: Int, y: Int = 0) -> Int = x\n".replace(" = 0", ""));
        assertEquals(21, compiler.compile(sources).recompiled().size());
    }

    /** #1075: Stacktrace nennt .vjava-Datei und Zeile; LocalVariableTable trägt Symbolnamen. */
    @Test
    void stackTracePointsIntoScript() throws Throwable {
        String source = "\n".repeat(40) + "def crash(divisor: Int) -> Int:\n    let quotient = 10 / divisor\n"
                + "    return quotient\n";
        VJavaTypeChecker.Result checked = VJavaTypeChecker.checkSource("story/dialog.vjava", source);
        VJavaBytecodeEmitter.Emitted emitted = VJavaBytecodeEmitter.emit(checked, "dialog");
        MethodHandle crash = emitted.handle(emitted.define(), "crash");
        ArithmeticException e = assertThrows(ArithmeticException.class, () -> crash.invoke(0L));
        assertTrue(e.getStackTrace()[0].toString().contains("(dialog.vjava:42)"), e.getStackTrace()[0].toString());
        String bytes = new String(emitted.bytes(), StandardCharsets.ISO_8859_1);
        assertTrue(bytes.contains("LocalVariableTable") && bytes.contains("quotient") && bytes.contains("divisor"));
    }

    /** #1112: fremder Trait für fremden Typ. */
    @Test
    void orphanImplIsForbidden() {
        VJavaTypeChecker.Result result = VJavaTypeChecker.checkUnits(List.of(
                VJavaCoreParser.parse("lib.vjava",
                        "pub trait Show:\n    def show(x: Self) -> String\npub record P(v: Int)\n"),
                VJavaCoreParser.parse("app.vjava",
                        "from lib import Show, P\nimpl Show for P:\n    def show(x: Self) -> String\n")));
        assertTrue(result.has(VJavaDiagnostic.Code.ORPHAN_IMPL_FORBIDDEN), () -> result.diagnostics().toString());
    }

    /** #1113: !io aus effektfreier Funktion. */
    @Test
    void undeclaredEffectIsReported() {
        VJavaTypeChecker.Result bad = check("def log(x: Int) !io:\n    print(x)\ndef calc() -> Int:\n    log(1)\n"
                + "    return 1\n");
        assertTrue(bad.has(VJavaDiagnostic.Code.UNDECLARED_EFFECT), () -> bad.diagnostics().toString());
        assertFalse(check("def log(x: Int) !io:\n    print(x)\ndef run() !io:\n    log(1)\n").hasErrors());
    }

    /** #1114: 150 an Int<0..100> scheitert statisch; Guard an der Modulgrenze. */
    @Test
    void refinementTypes() {
        VJavaTypeChecker.Result bad = check("let hp: Int<0..100> = 150\n");
        assertTrue(bad.has(VJavaDiagnostic.Code.REFINEMENT_OUT_OF_RANGE), () -> bad.diagnostics().toString());
        assertTrue(check("def f() -> Int:\n    var hp: Int<0..100> = 1\n    hp = 150\n    return hp\n")
                .has(VJavaDiagnostic.Code.REFINEMENT_OUT_OF_RANGE));
        assertTrue(check("let xs: NonEmptyList[Int] = []\n").has(VJavaDiagnostic.Code.REFINEMENT_OUT_OF_RANGE));
        VJavaCoreInterpreter vm = interpreter("pub def set(v: Int<0..100>) -> Int = v\n");
        assertEquals(99L, vm.call("main", "set", 99L));
        assertThrows(ContractViolationException.class, () -> vm.call("main", "set", 100L));
    }

    /** #1115: Extraktor zerlegt Vec2 in Polarkoordinaten. */
    @Test
    void activePatternConvertsToPolar() {
        VJavaCoreInterpreter vm = interpreter("""
                record Vec2(x: Float, y: Float)

                def Polar.unapply(v: Vec2) -> (Float, Float) = (sqrt(v.x * v.x + v.y * v.y), atan2(v.y, v.x))

                def radius(vec: Vec2) -> Float:
                    return match vec:
                        Polar(r, theta) => r

                def angle() -> Float:
                    return match Vec2(0.0, 2.0):
                        Polar(r, theta) => theta

                def run() -> Float = radius(Vec2(3.0, 4.0))
                """);
        assertEquals(5.0, vm.call("main", "run"));
        assertEquals(Math.PI / 2, (double) vm.call("main", "angle"), 1e-12);
    }
}
