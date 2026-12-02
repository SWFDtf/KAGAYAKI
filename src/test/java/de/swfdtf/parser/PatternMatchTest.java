package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #1030}: verschachtelte Enum-Destrukturierung sowie Auswertung der {@code when}-Klausel in
 * Deklarationsreihenfolge (dazu Tupel, Listen und Records).
 */
class PatternMatchTest {

    private static final String TYPES = """
            record Point(x: Int, y: Int)
            sealed enum Shape:
                Circle(center: Point, radius: Int)
                Rect(min: Point, max: Point)
            sealed enum Result:
                Ok(value: Shape)
                Err(code: Int)
            enum Option[T]:
                Some(value: T)
                None
            """;

    private static VJavaCoreInterpreter vm(String body) {
        return VJavaCoreInterpreter.fromSource("pm.vjava", TYPES + body);
    }

    @Test
    void nestedEnumDestructuringBindsAcrossThreeLevels() {
        VJavaCoreInterpreter vm = vm("""
                def describe(r: Result) -> Int = match r:
                    Ok(Circle(Point(x, y), radius)) => x * 1000 + y * 100 + radius
                    Ok(Rect(Point(x1, _), Point(x2, _))) => x2 - x1
                    Err(code) => 0 - code
                def circle() -> Result = Ok(Circle(Point(3, 4), 5))
                def rect() -> Result = Ok(Rect(Point(2, 0), Point(9, 9)))
                def err() -> Result = Err(7)
                def nested(o: Option[Option[Int]]) -> Int = match o:
                    Some(Some(v)) => v
                    Some(None) => -1
                    None => -2
                """);
        assertEquals(3000L + 400L + 5L, vm.call("pm", "describe", vm.call("pm", "circle")));
        assertEquals(7L, vm.call("pm", "describe", vm.call("pm", "rect")));
        assertEquals(-7L, vm.call("pm", "describe", vm.call("pm", "err")));
    }

    @Test
    void nestedMatchOverSealedEnumIsCheckedWithoutFalseErrors() {
        VJavaTypeChecker.Result r = VJavaTypeChecker.checkSource("pm.vjava", TYPES + """
                def f(r: Result) -> Int = match r:
                    Ok(Circle(_, radius)) => radius
                    Ok(Rect(_, _)) => 0
                    Err(code) => code
                def g(r: Result) -> Int = match r:
                    Ok(_) => 1
                """);
        assertTrue(r.hasErrors(), "g deckt Err nicht ab");
        assertEquals(1, r.diagnostics().stream().filter(d -> d.severity() == VJavaDiagnostic.Severity.ERROR).count(),
                r.diagnostics().toString());
        assertTrue(r.diagnostics().stream().anyMatch(d -> d.code() == VJavaDiagnostic.Code.NON_EXHAUSTIVE_MATCH
                && d.message().contains("Err")));
    }

    @Test
    void whenGuardsAreEvaluatedInDeclarationOrderAndStopAtTheFirstMatch() {
        VJavaCoreInterpreter vm = vm("""
                def probe(n: Int, result: Bool) -> Bool:
                    trace(n)
                    return result
                def pick(p: Point) -> Int = match p:
                    Point(x, _) when probe(1, x > 100) => 1
                    Point(x, y) when probe(2, x == y) => 2
                    Point(_, _) when probe(3, true) => 3
                    _ => 4
                def run() -> Int = pick(Point(5, 5))
                def runLast() -> Int = pick(Point(5, 6))
                """);
        assertEquals(2L, vm.call("pm", "run"));
        assertArrayEquals(new long[] {1, 2}, vm.traceSnapshot(), "Guard 3 darf nicht ausgewertet werden");
        assertEquals(3L, vm.call("pm", "runLast"));
        assertArrayEquals(new long[] {1, 2, 1, 2, 3}, vm.traceSnapshot());
    }

    @Test
    void guardsSeeBindingsAndFallThroughToLaterArms() {
        VJavaCoreInterpreter vm = vm("""
                def classify(o: Option[Int]) -> String = match o:
                    Some(v) when v < 0 => "negativ"
                    Some(0) => "null"
                    Some(v) when v % 2 == 0 => "gerade"
                    Some(_) => "ungerade"
                    None => "leer"
                def a() -> String = classify(Some(-4))
                def b() -> String = classify(Some(0))
                def c() -> String = classify(Some(8))
                def d() -> String = classify(Some(7))
                def e() -> String = classify(None)
                """);
        assertEquals(List.of("negativ", "null", "gerade", "ungerade", "leer"),
                List.of(vm.call("pm", "a"), vm.call("pm", "b"), vm.call("pm", "c"), vm.call("pm", "d"),
                        vm.call("pm", "e")));
    }

    @Test
    void guardedArmsDoNotCountTowardsExhaustiveness() {
        VJavaTypeChecker.Result guardedOnly = VJavaTypeChecker.checkSource("pm.vjava", TYPES + """
                def f(r: Result) -> Int = match r:
                    Ok(_) when true => 1
                    Err(_) => 2
                """);
        assertTrue(guardedOnly.has(VJavaDiagnostic.Code.NON_EXHAUSTIVE_MATCH), guardedOnly.diagnostics().toString());
        assertTrue(guardedOnly.hasErrors());
        VJavaTypeChecker.Result withFallback = VJavaTypeChecker.checkSource("pm.vjava", TYPES + """
                def f(r: Result) -> Int = match r:
                    Ok(_) when true => 1
                    Ok(_) => 3
                    Err(_) => 2
                """);
        assertFalse(withFallback.hasErrors(), withFallback.diagnostics().toString());
    }

    @Test
    void guardMustBeBoolAndCanUseLambdaFreeSyntaxWithParentheses() {
        VJavaTypeChecker.Result bad = VJavaTypeChecker.checkSource("pm.vjava", TYPES + """
                def f(p: Point) -> Int = match p:
                    Point(x, _) when x => 1
                    _ => 0
                """);
        assertTrue(bad.has(VJavaDiagnostic.Code.TYPE_MISMATCH), bad.diagnostics().toString());
        VJavaTypeChecker.Result ok = VJavaTypeChecker.checkSource("pm.vjava", TYPES + """
                def f(p: Point, flag: Bool) -> Int = match p:
                    Point(_, _) when flag => 1
                    Point(x, _) when (x > 0) => 2
                    _ => 0
                """);
        assertFalse(ok.hasErrors(), ok.diagnostics().toString());
    }

    @Test
    void tuplesAndListsAreDestructured() {
        VJavaCoreInterpreter vm = vm("""
                def swap(t: (Int, String)) -> (String, Int) = match t:
                    (n, s) => (s, n)
                def quad(t: (Point, (Int, Int))) -> Int = match t:
                    (Point(x, _), (a, b)) when a > b => x + a
                    (Point(_, y), (_, b)) => y + b
                def head(xs: List[Int]) -> Int = match xs:
                    [] => -1
                    [x] => x
                    [x, y] => x + y
                    [x, ..rest] => x * 100 + 1
                def tail(xs: List[Int]) -> List[Int] = match xs:
                    [_, ..rest] => rest
                    [] => []
                def s() -> (String, Int) = swap((7, "sieben"))
                def q1() -> Int = quad((Point(1, 2), (9, 3)))
                def q2() -> Int = quad((Point(1, 2), (3, 9)))
                def h0() -> Int = head([])
                def h1() -> Int = head([4])
                def h2() -> Int = head([4, 5])
                def h3() -> Int = head([4, 5, 6])
                def t3() -> List[Int] = tail([1, 2, 3])
                """);
        assertEquals("(sieben, 7)", String.valueOf(vm.call("pm", "s")));
        assertEquals(10L, vm.call("pm", "q1"));
        assertEquals(11L, vm.call("pm", "q2"));
        assertEquals(-1L, vm.call("pm", "h0"));
        assertEquals(4L, vm.call("pm", "h1"));
        assertEquals(9L, vm.call("pm", "h2"));
        assertEquals(401L, vm.call("pm", "h3"));
        assertEquals(List.of(2L, 3L), vm.call("pm", "t3"));
    }

    @Test
    void tupleAndListMatchesTypeCheckAndRequireCompleteListCoverage() {
        VJavaTypeChecker.Result ok = VJavaTypeChecker.checkSource("pm.vjava", """
                def f(xs: List[Int]) -> Int = match xs:
                    [] => 0
                    [x, ..rest] => x
                def g(t: (Int, Bool)) -> Int = match t:
                    (n, true) => n
                    (_, false) => 0
                """);
        assertFalse(ok.hasErrors(), ok.diagnostics().toString());
        assertEquals("(List[Int]) -> Int", ok.typeOf("pm", "f"));
        VJavaTypeChecker.Result bad = VJavaTypeChecker.checkSource("pm.vjava", """
                def f(xs: List[Int]) -> Int = match xs:
                    [x] => x
                def g(t: (Int, Bool)) -> Int = match t:
                    (n, b, c) => n
                """);
        assertTrue(bad.has(VJavaDiagnostic.Code.NON_EXHAUSTIVE_MATCH), bad.diagnostics().toString());
        assertTrue(bad.hasErrors(), "Tupel-Stelligkeit passt nicht");
    }
}
