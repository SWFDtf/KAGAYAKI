package de.swfdtf.tools;

import de.swfdtf.parser.VJavaBytecodeEmitter;
import de.swfdtf.parser.VJavaTypeChecker;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5227}: KIR mit Basisblöcken, expliziten Kanten und Quellankern; das Textformat hat
 * Parser und Printer mit verlustfreiem Round-Trip für alle Testprogramme.
 */
class KagayakiIrTest {

    /** Testprogramme: Modulname → Quelltext (u. a. das Bytecode-Benchmark-Programm aus {@code #1026}). */
    static final Map<String, String> PROGRAMS = Map.of(
            "bench", """
                    module bench
                    def fib(n: Int) -> Int:
                        if n < 2:
                            return n
                        return fib(n - 1) + fib(n - 2)
                    def series(n: Int) -> Float:
                        var acc = 0.0
                        var i = 0
                        while i < n:
                            let x = toFloat(i)
                            acc = acc + sqrt(x) * 0.5 - x / (x + 1.0)
                            i = i + 1
                        return acc
                    def collatz(start: Int) -> Int:
                        var n = start
                        var steps = 0
                        while n != 1 && steps < 10000:
                            n = if n % 2 == 0 then n / 2 else 3 * n + 1
                            steps = steps + 1
                        return steps
                    def swap(n: Int) -> Int:
                        var a = 1
                        var b = 2
                        var i = 0
                        while i < n:
                            let t = a
                            a = b
                            b = t
                            i = i + 1
                        return a * 10 + b
                    def classify(x: Float, strict: Bool) -> Int:
                        if x < 0.0 || (strict && x == 0.0):
                            return -1
                        elif !(x > 100.0):
                            return toInt(x)
                        else:
                            return 100
                    def describe(n: Int) -> String = "n=" + str(n)
                    """,
            "loops", """
                    module loops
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
                    def unused(a: Int, b: Float, c: Bool) -> Float = 1.0e300 * -0.0
                    def neg(x: Float) -> Float = -x
                    def logic(a: Bool, b: Bool) -> Bool = !(a && b) || (a != b)
                    def gcd(a: Int, b: Int) -> Int:
                        var x = a
                        var y = b
                        while y != 0:
                            let t = y
                            y = x % y
                            x = t
                        return x
                    def lcm(a: Int, b: Int) -> Int = a / gcd(a, b) * b
                    """,
            "physics", """
                    module physics
                    def step(pos: Float, vel: Float, dt: Float) -> Float:
                        var p = pos
                        var v = vel
                        var t = 0.0
                        while t < 1.0:
                            v = v - 9.81 * dt
                            p = p + v * dt
                            if p < 0.0:
                                p = -p
                                v = -v * 0.8
                            t = t + dt
                        return p
                    def clamp(x: Float, lo: Float, hi: Float) -> Float = if x < lo then lo else if x > hi then hi else x
                    def isqrt(n: Int) -> Int = toInt(sqrt(toFloat(n)))
                    """);

    private static KagayakiIr.Module lower(String module) {
        VJavaTypeChecker.Result r = VJavaTypeChecker.checkSource(module + ".vjava", PROGRAMS.get(module));
        assertFalse(r.hasErrors(), r.diagnostics().toString());
        return KagayakiIr.lower(r, module);
    }

    @Test
    void textFormatRoundTripsLosslesslyForAllTestPrograms() {
        int functions = 0;
        for (String module : List.of("bench", "loops", "physics")) {
            KagayakiIr.Module m = lower(module);
            assertEquals(List.of(), KagayakiIr.verify(m), module);
            String text = KagayakiIr.print(m);
            KagayakiIr.Module parsed = KagayakiIr.parse(text);
            assertEquals(m, parsed, "parse(print(m)) != m für " + module);
            assertEquals(text, KagayakiIr.print(parsed), "print(parse(t)) != t für " + module);
            functions += m.functions().size();
        }
        assertEquals(5 + 6 + 3, functions);
    }

    @Test
    void kirHasTypedValuesBasicBlocksExplicitEdgesAndSourceAnchors() {
        KagayakiIr.Module m = lower("bench");
        assertEquals("bench.vjava", m.sourceFile());
        assertEquals(List.of("fib", "series", "collatz", "swap", "classify"),
                m.functions().stream().map(KagayakiIr.Function::name).toList());

        KagayakiIr.Function swap = m.function("swap");
        assertEquals(KagayakiIr.Type.INT, swap.returnType());
        assertEquals(new KagayakiIr.Anchor("bench.vjava", 21, 1), swap.anchor());
        long phis = swap.blocks().stream().flatMap(b -> b.instructions().stream())
                .filter(i -> i.opcode() == KagayakiIr.Opcode.PHI).count();
        assertEquals(3, phis, "a, b und i sind schleifengetragen");
        KagayakiIr.Block header = swap.blocks().stream()
                .filter(b -> b.predecessors().size() == 2).findFirst().orElseThrow();
        assertTrue(header.terminator() instanceof KagayakiIr.Branch, "Schleifenkopf verzweigt explizit");

        KagayakiIr.Function fib = m.function("fib");
        KagayakiIr.Instruction cmp = fib.blocks().get(0).instructions().get(0);
        assertEquals(KagayakiIr.Opcode.CMP_LT, cmp.opcode());
        assertEquals(KagayakiIr.Type.BOOL, cmp.type());
        assertEquals(List.of(new KagayakiIr.ValueRef(0), new KagayakiIr.IntConst(2)), cmp.operands());
        assertEquals(new KagayakiIr.Anchor("bench.vjava", 3, 10), cmp.anchor(), "Anker = Operator `<` in `if n < 2`");
        assertNotNull(fib.blocks().get(0).terminator().anchor());
        List<KagayakiIr.Instruction> calls = new ArrayList<>();
        for (KagayakiIr.Block b : fib.blocks()) {
            for (KagayakiIr.Instruction i : b.instructions()) {
                if (i.opcode() == KagayakiIr.Opcode.CALL) {
                    calls.add(i);
                }
            }
        }
        assertEquals(2, calls.size());
        assertEquals("fib", calls.get(0).callee());

        // Jede Instruktion und jeder Terminator trägt einen Quellanker (Phis ausgenommen).
        for (KagayakiIr.Function f : m.functions()) {
            for (KagayakiIr.Block b : f.blocks()) {
                assertNotNull(b.terminator().anchor(), f.name() + " b" + b.id());
                for (KagayakiIr.Instruction i : b.instructions()) {
                    if (i.opcode() != KagayakiIr.Opcode.PHI) {
                        assertNotNull(i.anchor(), f.name() + " %" + i.result());
                    }
                }
            }
        }
        // KIR beschreibt dieselben Funktionen, die der Bytecode-Compiler übersetzt.
        VJavaTypeChecker.Result r = VJavaTypeChecker.checkSource("bench.vjava", PROGRAMS.get("bench"));
        assertEquals(VJavaBytecodeEmitter.emit(r, "bench").functions().keySet(),
                new java.util.LinkedHashSet<>(m.functions().stream().map(KagayakiIr.Function::name).toList()));
    }

    @Test
    void handWrittenKirWithForeignAnchorsAndSpecialFloatsRoundTrips() {
        String text = """
                kir 1
                module hand.made "dir/hand \\"made\\".vjava"

                fn f(%0: float, %1: bool) -> float @1:1 {
                b0:
                  br %1, b1, b2 @"other.vjava":2:3
                b1: preds(b0)
                  %2: float = add %0, float NaN @3:4
                  jump b3
                b2: preds(b0)
                  %3: float = builtin sqrt(float -Infinity)
                  jump b3 @4:1
                b3: preds(b1, b2)
                  %4: float = phi [b1: %2], [b2: float -0.0]
                  ret %4 @5:5
                }

                fn g() -> void {
                b0:
                  ret
                }
                """;
        KagayakiIr.Module m = KagayakiIr.parse(text);
        assertEquals(text, KagayakiIr.print(m));
        assertEquals(m, KagayakiIr.parse(KagayakiIr.print(m)));
        assertEquals(List.of(), KagayakiIr.verify(m));
        assertEquals("dir/hand \"made\".vjava", m.sourceFile());
        KagayakiIr.Branch br = (KagayakiIr.Branch) m.function("f").blocks().get(0).terminator();
        assertEquals(new KagayakiIr.Anchor("other.vjava", 2, 3), br.anchor());
        assertEquals(new KagayakiIr.Anchor("dir/hand \"made\".vjava", 3, 4),
                m.function("f").blocks().get(1).instructions().get(0).anchor());
    }

    @Test
    void parserReportsLineNumbersAndVerifierFindsBrokenEdges() {
        KagayakiIr.KirParseException ex = assertThrows(KagayakiIr.KirParseException.class,
                () -> KagayakiIr.parse("kir 1\nmodule m \"m.vjava\"\n\nfn f() -> int {\nb0:\n  %1: int = frob %0\n"));
        assertEquals(6, ex.line());
        assertThrows(KagayakiIr.KirParseException.class, () -> KagayakiIr.parse("kir 2\nmodule m \"m\"\n"));

        KagayakiIr.Module broken = KagayakiIr.parse("""
                kir 1
                module m "m.vjava"

                fn f(%0: int) -> int {
                b0:
                  jump b1
                b1: preds(b0, b7)
                  %1: int = phi [b0: %0]
                  br %1, b0, b1
                }
                """);
        List<String> errors = KagayakiIr.verify(broken);
        assertTrue(errors.stream().anyMatch(e -> e.contains("Vorgänger")), errors.toString());
        assertTrue(errors.stream().anyMatch(e -> e.contains("Phi-Eingänge")), errors.toString());
        assertTrue(errors.stream().anyMatch(e -> e.contains("Nicht-bool")), errors.toString());
        assertTrue(errors.stream().anyMatch(e -> e.contains("Eintrittsblock")), errors.toString());
    }
}
