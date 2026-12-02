package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.lang.invoke.MethodHandle;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #1035}: Eine {@code @tailrec}-Funktion mit Tiefe 1.000.000 läuft ohne
 * {@code StackOverflowError}; ein nicht-endrekursiver Aufruf meldet {@code INVALID_TAILREC}. Kleine
 * {@code @inline}-Helfer werden am Aufrufort expandiert.
 */
class TailRecInlineTest {

    private static final int DEPTH = 1_000_000;
    private static final long TRIANGLE = (long) DEPTH * (DEPTH + 1) / 2;

    private static final String SOURCE = """
            module rec
            @tailrec
            def sumTo(n: Int, acc: Int) -> Int:
                if n == 0:
                    return acc
                return sumTo(n - 1, acc + n)

            @tailrec
            def gcd(a: Int, b: Int) -> Int = if b == 0 then a else gcd(b, a % b)

            @tailrec
            def swapCount(a: Int, b: Int, n: Int) -> Int:
                if n == 0:
                    return a * 10 + b
                return swapCount(b, a, n - 1)

            @tailrec
            def collatz(n: Int, steps: Int) -> Int:
                return match n:
                    1 => steps
                    _ => if n % 2 == 0 then collatz(n / 2, steps + 1) else collatz(3 * n + 1, steps + 1)

            def plainSum(n: Int, acc: Int) -> Int:
                if n == 0:
                    return acc
                return plainSum(n - 1, acc + n)

            @inline
            def sq(x: Int) -> Int = x * x

            @inline
            def clamp(x: Int, lo: Int, hi: Int) -> Int = if x < lo then lo else if x > hi then hi else x

            def hypot2(a: Int, b: Int) -> Int = sq(a) + sq(b)
            def limited(x: Int) -> Int = clamp(sq(x), 0, 100)
            """;

    private static VJavaTypeChecker.Result checked() {
        VJavaTypeChecker.Result r = VJavaTypeChecker.checkSource("rec.vjava", SOURCE);
        assertFalse(r.hasErrors(), r.diagnostics().toString());
        return r;
    }

    @Test
    void tailrecInterpreterRunsMillionDeepWithoutStackOverflow() {
        VJavaCoreInterpreter in = VJavaCoreInterpreter.fromChecked(checked());
        assertEquals(TRIANGLE, in.call("rec", "sumTo", (long) DEPTH, 0L));
    }

    @Test
    void withoutTailrecTheSameDepthOverflowsTheStack() {
        VJavaCoreInterpreter in = VJavaCoreInterpreter.fromChecked(checked());
        assertThrows(StackOverflowError.class, () -> in.call("rec", "plainSum", 5_000_000L, 0L));
    }

    @Test
    void tailCallsThroughIfExpressionsAndMatchArmsAreLoops() {
        VJavaCoreInterpreter in = VJavaCoreInterpreter.fromChecked(checked());
        assertEquals(21L, in.call("rec", "gcd", 1_071L, 462L));
        assertEquals(111L, in.call("rec", "collatz", 27L, 0L));
        // Parameter werden gleichzeitig neu gebunden (Tausch ohne Zwischenvariable)
        assertEquals(21L, in.call("rec", "swapCount", 1L, 2L, 1L));
        assertEquals(12L, in.call("rec", "swapCount", 1L, 2L, 2L));
    }

    @Test
    void tailrecBytecodeIsAGotoLoopThatRunsMillionDeep() throws Throwable {
        VJavaTypeChecker.Result r = checked();
        VJavaBytecodeEmitter.Emitted emitted = VJavaBytecodeEmitter.emit(r, "rec");
        assertEquals(Optional.empty(), VJavaBytecodeEmitter.verify(emitted.className(), emitted.bytes()));
        VJavaSsaIr.Function sumTo = emitted.functions().get("sumTo");
        assertFalse(sumTo.callees().contains("sumTo"), "kein rekursiver Aufruf mehr in der IR");
        Class<?> type = emitted.define();
        MethodHandle h = emitted.handle(type, "sumTo");
        assertEquals(TRIANGLE, (long) h.invokeExact((long) DEPTH, 0L));
        MethodHandle gcd = emitted.handle(type, "gcd");
        assertEquals(21L, (long) gcd.invokeExact(1_071L, 462L));
        // der Bytecode enthält keine Methodenreferenz auf sich selbst (nur invokestatic hätte eine)
        assertFalse(constantPoolHasMethodRef(emitted.bytes(), "sumTo"), "keine invokestatic-Rekursion");
        // match im Endaufruf ist (noch) nur dem Interpreter vorbehalten
        assertTrue(emitted.diagnostics().stream().anyMatch(d -> d.message().contains("collatz")));
    }

    /** Sucht einen Methodref-Eintrag auf {@code name} im Konstantenpool (vereinfachter Class-File-Parser). */
    private static boolean constantPoolHasMethodRef(byte[] bytes, String name) throws java.io.IOException {
        java.io.DataInputStream in = new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes));
        in.readInt();
        in.readUnsignedShort();
        in.readUnsignedShort();
        int count = in.readUnsignedShort();
        String[] utf = new String[count];
        int[][] refs = new int[count][];
        for (int i = 1; i < count; i++) {
            int tag = in.readUnsignedByte();
            switch (tag) {
                case 1 -> utf[i] = in.readUTF();
                case 3, 4 -> in.readInt();
                case 5, 6 -> {
                    in.readLong();
                    i++;
                }
                case 7, 8, 16, 19, 20 -> refs[i] = new int[]{tag, in.readUnsignedShort()};
                case 9, 10, 11, 12, 17, 18 -> refs[i] = new int[]{tag, in.readUnsignedShort(), in.readUnsignedShort()};
                case 15 -> {
                    in.readUnsignedByte();
                    in.readUnsignedShort();
                }
                default -> throw new IllegalStateException("Konstantenpool-Tag " + tag);
            }
        }
        for (int i = 1; i < count; i++) {
            if (refs[i] != null && refs[i][0] == 10) { // Methodref
                int nameAndType = refs[i][2];
                String refName = utf[refs[nameAndType][1]];
                if (name.equals(refName)) {
                    return true;
                }
            }
        }
        return false;
    }

    @Test
    void nonTailRecursiveCallIsReportedAsInvalidTailrec() {
        VJavaTypeChecker.Result r = VJavaTypeChecker.checkSource("bad.vjava", """
                @tailrec
                def fact(n: Int) -> Int = if n <= 1 then 1 else n * fact(n - 1)
                """);
        List<VJavaDiagnostic> d = r.diagnostics().stream()
                .filter(x -> x.code() == VJavaDiagnostic.Code.INVALID_TAILREC).toList();
        assertEquals(1, d.size(), r.diagnostics().toString());
        assertEquals(VJavaDiagnostic.Severity.ERROR, d.get(0).severity());
        assertEquals(2, d.get(0).line());
        assertTrue(d.get(0).message().contains("fact"), d.get(0).message());
    }

    @Test
    void onlyTheOffendingCallIsReportedAndOtherUsesStayValid() {
        VJavaTypeChecker.Result r = VJavaTypeChecker.checkSource("mixed.vjava", """
                @tailrec
                def f(n: Int, acc: Int) -> Int:
                    if n == 0:
                        return acc
                    if n == 1:
                        return f(n - 1, acc) + 1
                    return f(n - 1, acc + n)
                def g(n: Int) -> Int = f(n, 0)
                """);
        List<VJavaDiagnostic> d = r.diagnostics().stream()
                .filter(x -> x.code() == VJavaDiagnostic.Code.INVALID_TAILREC).toList();
        assertEquals(1, d.size(), r.diagnostics().toString());
        assertEquals(6, d.get(0).line(), "nur 'f(n - 1, acc) + 1' steht nicht in Endposition");
    }

    @Test
    void tailrecIsRejectedForAsyncAndLambdaCalls() {
        VJavaTypeChecker.Result async = VJavaTypeChecker.checkSource("a.vjava", """
                @tailrec
                async def loop(n: Int) -> Int:
                    return n
                """);
        assertTrue(async.has(VJavaDiagnostic.Code.INVALID_TAILREC), async.diagnostics().toString());
        VJavaTypeChecker.Result lambda = VJavaTypeChecker.checkSource("l.vjava", """
                @tailrec
                def f(n: Int) -> Int:
                    let g = (x) => f(x)
                    return g(n)
                """);
        assertTrue(lambda.has(VJavaDiagnostic.Code.INVALID_TAILREC), lambda.diagnostics().toString());
    }

    @Test
    void inlineHelpersAreExpandedAtTheCallSite() throws Throwable {
        VJavaTypeChecker.Result r = checked();
        VJavaBytecodeEmitter.Emitted emitted = VJavaBytecodeEmitter.emit(r, "rec");
        assertEquals(Optional.empty(), VJavaBytecodeEmitter.verify(emitted.className(), emitted.bytes()));
        assertTrue(emitted.functions().get("hypot2").callees().isEmpty(), "sq ist inline expandiert");
        assertTrue(emitted.functions().get("limited").callees().isEmpty(), "clamp und sq sind inline expandiert");
        // der Helfer selbst bleibt aufrufbar
        assertTrue(emitted.functions().containsKey("sq"));
        Class<?> type = emitted.define();
        assertEquals(25L, (long) emitted.handle(type, "hypot2").invokeExact(3L, 4L));
        assertEquals(49L, (long) emitted.handle(type, "limited").invokeExact(7L));
        assertEquals(100L, (long) emitted.handle(type, "limited").invokeExact(11L));
    }

    @Test
    void annotationsWorkInVnScriptFilesOnTheSameAndOnThePreviousLine() {
        String script = """
                @tailrec def up(n: Int, acc: Int) -> Int = if n == 0 then acc else up(n - 1, acc + 1)

                @inline
                def twice(x: Int) -> Int = x + x
                def main() -> Int = twice(up(4, 0))
                """;
        VJavaAst.ScriptFileAst ast = VJavaParser.parse(Path.of("tail.vjava"), script);
        VJavaCoreAst.ModuleUnit unit = VJavaCoreParser.parseScriptFile(ast);
        VJavaCoreAst.FunctionDecl up = (VJavaCoreAst.FunctionDecl) unit.decls().get(0);
        VJavaCoreAst.FunctionDecl twice = (VJavaCoreAst.FunctionDecl) unit.decls().get(1);
        assertTrue(up.hasAnnotation("tailrec"));
        assertTrue(twice.hasAnnotation("inline"));
        assertEquals(8L, VJavaCoreInterpreter.fromUnits(List.of(unit)).call("tail", "main"));
    }
}
