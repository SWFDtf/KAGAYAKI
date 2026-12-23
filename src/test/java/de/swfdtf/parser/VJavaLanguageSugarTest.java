package de.swfdtf.parser;

import de.swfdtf.parser.VJavaDiagnostic.Code;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztests für die Spracherweiterungen {@code #1052}, {@code #1054}, {@code #1055}, {@code #1057},
 * {@code #1059}–{@code #1063}.
 */
class VJavaLanguageSugarTest {

    private static VJavaTypeChecker.Result check(String source) {
        return VJavaTypeChecker.checkSource("sugar.vjava", "module sugar\n" + source);
    }

    private static VJavaCoreInterpreter run(String source) {
        VJavaTypeChecker.Result r = check(source);
        assertFalse(r.hasErrors(), () -> r.diagnostics().toString());
        return VJavaCoreInterpreter.fromChecked(r);
    }

    private static Object main(String source) {
        return run(source).call("sugar", "main");
    }

    private static String messages(VJavaTypeChecker.Result r, Code code) {
        return r.diagnostics().stream().filter(d -> d.code() == code).map(VJavaDiagnostic::message)
                .reduce("", (a, b) -> a + b + "\n");
    }

    @Test
    void macroTemporariesNeverCaptureCallerVariables() {
        String source = """
                defmacro add_times(target, n, step):
                    quote:
                        var i = 0
                        var tmp = 0
                        while i < unquote(n):
                            tmp = tmp + unquote(step)
                            i = i + 1
                        unquote(target) = unquote(target) + tmp
                def main() -> Int:
                    var acc = 0
                    let i = 100
                    let tmp = 7
                    add_times(acc, 3, i + tmp)
                    add_times(acc, 2, i)
                    return acc * 1000 + i + tmp
                """;
        assertEquals((3L * 107 + 2 * 100) * 1000 + 107, main(source));
    }

    @Test
    void destructuringInParametersLetBindingsAndLambdas() {
        assertEquals(7L, main("""
                fn sumPair((x, y): (Int, Int)) -> Int:
                    return x + y
                def main() -> Int:
                    return sumPair((3, 4))
                """));
        assertEquals(2L + 1 + 30 + 9, main("""
                record Point(x: Int, y: Int)
                def size(xs: List[Int]) -> Int = fold(xs, 0, (n, x) => n + 1)
                def main() -> Int:
                    let (a, ..rest) = [1, 2, 3]
                    let Point(px, py) = Point(10, 20)
                    let add = ((u, v)) => u + v
                    return size(rest) + a + px + py + add((4, 5))
                """));
        assertTrue(check("""
                fn sumPair((x, y): (Int, Int)) -> Int:
                    return x + y
                def main() -> Int = sumPair((3, "4"))
                """).has(Code.TYPE_MISMATCH));
    }

    @Test
    void extensionFunctionsResolveAndReportAmbiguity() {
        String extension = """
                extend String:
                    def repeatN(n: Int) -> String:
                        if n <= 0:
                            return ""
                        return self + self.repeatN(n - 1)
                """;
        assertEquals("abcabcabc", main(extension + "def main() -> String = \"abc\".repeatN(3)\n"));
        VJavaTypeChecker.Result twice = check(extension + """
                extend String:
                    def repeatN(n: Int) -> String:
                        return self
                def main() -> String = "abc".repeatN(3)
                """);
        assertTrue(twice.has(Code.AMBIGUOUS_METHOD), () -> twice.diagnostics().toString());
    }

    @Test
    void tryOperatorPropagatesErrorsAndIsRejectedElsewhere() {
        String decls = """
                sealed enum Result[T, E]:
                    Ok(value: T)
                    Err(error: E)
                sealed enum Option[T]:
                    Some(value: T)
                    None
                def parse(n: Int) -> Result[Int, String]:
                    if n < 0:
                        return Err("negativ")
                    return Ok(n)
                def twice(n: Int) -> Result[String, String]:
                    let v = parse(n)?
                    return Ok(str(v * 2))
                def half(n: Int) -> Option[Int]:
                    if n % 2 != 0:
                        return None
                    return Some(n / 2)
                def quarter(n: Int) -> Option[Int]:
                    return Some(half(half(n)?)?)
                def text(r: Result[String, String]) -> String:
                    return match r:
                        Ok(v) => v
                        Err(e) => e
                def number(o: Option[Int]) -> Int:
                    return match o:
                        Some(v) => v
                        None => -1
                def main() -> String:
                    let ok = text(twice(4)) + "," + text(twice(-1))
                    return ok + "," + str(number(quarter(8))) + "," + str(number(quarter(6)))
                """;
        assertEquals("8,negativ,2,-1", main(decls));
        VJavaTypeChecker.Result wrong = check(decls + """
                def bad(n: Int) -> Int:
                    let v = parse(n)?
                    return v
                """);
        assertTrue(wrong.has(Code.INVALID_TRY_OPERATOR), () -> wrong.diagnostics().toString());
    }

    @Test
    void pipelineEmitsTheSameBytecodeAsNestedCalls() {
        String decls = """
                module pipe
                def inc(x: Int) -> Int = x + 1
                def mul(x: Int, k: Int) -> Int = x * k
                """;
        byte[] piped = emit(decls + "def f(x: Int) -> Int = x |> inc |> mul(3) |> inc >> mul(2)\n");
        byte[] nested = emit(decls + "def f(x: Int) -> Int = mul(inc(mul(inc(x), 3)), 2)\n");
        assertArrayEquals(nested, piped);
        assertEquals(List.of(6L, 8L), main("""
                def inc(x: Int) -> Int = x + 1
                def main() -> List[Int]:
                    let both = inc >> inc
                    let items = [1, 2, 3, 4, 5, 6] |> filter(x => x > 2) |> map(both)
                    return items |> filter(x => x > 5 && x % 2 == 0)
                """));
    }

    private static byte[] emit(String source) {
        VJavaTypeChecker.Result r = VJavaTypeChecker.checkSource("pipe.vjava", source);
        assertFalse(r.hasErrors(), () -> r.diagnostics().toString());
        return VJavaBytecodeEmitter.emit(r, "pipe").bytes();
    }

    @Test
    void comprehensionInfersElementTypeAndRespectsPredicate() {
        VJavaTypeChecker.Result r = check("""
                def labels(xs: List[Int]) = [str(x) for x in xs if x > 0]
                def main() -> List[String] = labels([-1, 2, 0, 3])
                """);
        assertFalse(r.hasErrors(), () -> r.diagnostics().toString());
        assertTrue(r.typeOf("sugar", "labels").contains("List[String]")
                || r.typeOf("sugar", "labels").contains("List<String>"), r.typeOf("sugar", "labels"));
        assertEquals(List.of("2", "3"), VJavaCoreInterpreter.fromChecked(r).call("sugar", "main"));
    }

    @Test
    void takeEvaluatesExactlyFiveGeneratorSteps() {
        VJavaCoreInterpreter vm = run("""
                gen fn fib() -> Int:
                    var a = 0
                    var b = 1
                    while true:
                        trace(a)
                        yield a
                        let next = a + b
                        a = b
                        b = next
                def main() -> List[Int] = fib() |> take(5)
                """);
        assertEquals(List.of(0L, 1L, 1L, 2L, 3L), vm.call("sugar", "main"));
        assertEquals(5, vm.traceSnapshot().length);
    }

    @Test
    void namedDefaultAndVariadicArguments() {
        String decls = """
                def spawn(x: Int, y: Int = 5, tag: String = "enemy", hp: Int = 100) -> String:
                    return str(x) + "/" + str(y) + "/" + tag + "/" + str(hp)
                def sum(start: Int, ..xs: Int) -> Int = fold(xs, start, (a, b) => a + b)
                """;
        assertEquals("10/5/npc/100", main(decls + "def main() -> String = spawn(x: 10, tag: \"npc\")\n"));
        assertEquals("1/2/enemy/3", main(decls + "def main() -> String = spawn(1, 2, hp: 3)\n"));
        assertEquals(6L + 9 + 1, main(decls + "def main() -> Int = sum(0, 1, 2, 3) + sum(0, ..[4, 5]) + sum(1)\n"));
        VJavaParseException twice = assertThrows(VJavaParseException.class,
                () -> check(decls + "def main() -> String = spawn(10, x: 11)\n"));
        assertTrue(twice.getMessage().contains("doppelt"), twice.getMessage());
        assertThrows(VJavaParseException.class,
                () -> check(decls + "def main() -> String = spawn(x: 1, tag: \"a\", tag: \"b\")\n"));
        assertThrows(VJavaParseException.class, () -> check(decls + "def main() -> String = spawn(tag: \"a\")\n"));
    }

    @Test
    void nestedExhaustivenessNamesACounterExampleAndUnreachableArms() {
        String decls = """
                sealed enum State:
                    Idle
                    Walking(speed: Int)
                    Talking(partner: String, mood: Mood)
                sealed enum Mood:
                    Happy
                    Angry
                """;
        VJavaTypeChecker.Result missing = check(decls + """
                def f(state: State) -> Int:
                    return match state:
                        Idle => 0
                        Walking(s) => s
                """);
        assertTrue(missing.hasErrors());
        assertTrue(messages(missing, Code.NON_EXHAUSTIVE_MATCH).contains("Talking(_, _)"),
                () -> missing.diagnostics().toString());
        VJavaTypeChecker.Result nested = check(decls + """
                def f(state: State, flag: Bool) -> Int:
                    return match (state, flag):
                        (Idle, _) => 0
                        (Walking(_), _) => 1
                        (Talking(_, Happy), _) => 2
                        (Talking(_, Angry), true) => 3
                """);
        assertTrue(messages(nested, Code.NON_EXHAUSTIVE_MATCH).contains("(Talking(_, Angry), false)"),
                () -> nested.diagnostics().toString());
        VJavaTypeChecker.Result complete = check(decls + """
                def f(state: State, xs: List[Int]) -> Int:
                    let a = match state:
                        Idle => 0
                        Walking(_) => 1
                        Talking(_, Happy) => 2
                        Talking(_, Angry) => 3
                    let b = match xs:
                        [] => 0
                        [x] => x
                        [x, y, ..] => x + y
                        [_, _] => 9
                    return a + b
                """);
        assertFalse(complete.has(Code.NON_EXHAUSTIVE_MATCH), () -> complete.diagnostics().toString());
        assertTrue(complete.has(Code.UNREACHABLE_MATCH_ARM), () -> complete.diagnostics().toString());
    }
}
