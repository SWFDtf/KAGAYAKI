package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #1022}: bidirektionales Typsystem mit lokaler Hindley-Milner-Inferenz.
 */
class VJavaTypeCheckerTest {

    private static VJavaTypeChecker.Result check(String source) {
        return VJavaTypeChecker.checkSource("types.vjava", source);
    }

    private static String errors(VJavaTypeChecker.Result r) {
        return r.diagnostics().stream().map(VJavaDiagnostic::toString).collect(Collectors.joining("\n"));
    }

    @Test
    void infersComplexLambdaReturnsWithoutAnnotations() {
        VJavaTypeChecker.Result r = check("""
                record Pair[A, B](first: A, second: B)
                def compose(f, g) = (x) => f(g(x))
                def adder(n) = (x) => x + n
                def pairWith(a) = (b) => Pair(a, b)
                def twice(f) = (x) => f(f(x))
                def identity(x) = x
                def pipeline():
                    let inc = adder(1)
                    let toPair = pairWith("hp")
                    let both = compose(toPair, twice(inc))
                    return both(40)
                def useIdentity() = Pair(identity(3), identity("drei"))
                def makeScaler(k: Float) = (v) => (w) => v * k + w
                """);
        assertFalse(r.hasErrors(), errors(r));
        assertEquals("((a) -> b, (c) -> a) -> (c) -> b", r.typeOf("types", "compose"));
        assertEquals("(a) -> (a) -> a", r.typeOf("types", "adder"));
        assertEquals("(a) -> (b) -> Pair[a, b]", r.typeOf("types", "pairWith"));
        assertEquals("((a) -> a) -> (a) -> a", r.typeOf("types", "twice"));
        assertEquals("() -> Pair[String, Int]", r.typeOf("types", "pipeline"));
        assertEquals("() -> Pair[Int, String]", r.typeOf("types", "useIdentity"));
        assertEquals("(Float) -> (Float) -> (Float) -> Float", r.typeOf("types", "makeScaler"));
    }

    @Test
    void localLetPolymorphismAndContextualLambdaParameters() {
        VJavaTypeChecker.Result r = check("""
                enum Option[T]:
                    Some(value: T)
                    None
                def mapOpt(o, f) = match o:
                    Some(v) => Some(f(v))
                    None => None
                def demo():
                    let id = (x) => x
                    let a = id(1)
                    let b = id(true)
                    let lengthish = mapOpt(Some(2.5), (v) => v * 2.0)
                    return if b then lengthish else Some(toFloat(a))
                """);
        assertFalse(r.hasErrors(), errors(r));
        assertEquals("(Option[a], (a) -> b) -> Option[b]", r.typeOf("types", "mapOpt"));
        assertEquals("() -> Option[Float]", r.typeOf("types", "demo"));
    }

    @Test
    void rejectsTypeErrorsWithTypeMismatch() {
        List<String> broken = List.of(
                "def f() -> Int:\n    let x: Int = \"text\"\n    return x\n",
                "def f(a: Int) -> Int = a + 1.5\n",
                "def f(a: Int):\n    if a:\n        pass\n",
                "def g(x: Int) = x\ndef f() = g(true)\n",
                "def f() = (x) => x + 1\ndef h() = f()(\"s\")\n",
                "record Point(x: Int, y: Int)\ndef f() = Point(1, 2.0)\n",
                "def apply(f: (Int) -> Int) = f(1)\ndef h() = apply((s) => s + \"!\")\n");
        for (String src : broken) {
            VJavaTypeChecker.Result r = check(src);
            assertTrue(r.has(VJavaDiagnostic.Code.TYPE_MISMATCH), "TYPE_MISMATCH erwartet für:\n" + src
                    + "\n" + errors(r));
        }
    }

    @Test
    void reportsFurtherDiagnosticCodes() {
        assertTrue(check("def f() = (x) => x(x)\n").has(VJavaDiagnostic.Code.INFINITE_TYPE));
        assertTrue(check("def f() = unknownThing\n").has(VJavaDiagnostic.Code.UNKNOWN_SYMBOL));
        assertTrue(check("def f(a: Int, b: Int) = a\ndef g() = f(1)\n").has(VJavaDiagnostic.Code.ARITY_MISMATCH));
        assertTrue(check("def f():\n    let x = 1\n    x = 2\n").has(VJavaDiagnostic.Code.IMMUTABLE_ASSIGNMENT));
        assertTrue(check("record P(x: Int)\ndef f(p: P):\n    p.x = 2\n")
                .has(VJavaDiagnostic.Code.IMMUTABLE_ASSIGNMENT));
        assertFalse(check("struct P(x: Int)\ndef f(p: P):\n    p.x = 2\n").hasErrors());
        assertTrue(check("def f():\n    let d = await frame()\n").has(VJavaDiagnostic.Code.AWAIT_OUTSIDE_ASYNC));
        assertTrue(check("async def f():\n    let d = 1.0 + await frame()\n")
                .has(VJavaDiagnostic.Code.AWAIT_POSITION));
        assertTrue(check("sealed enum C:\n    Red, Green\ndef f(c: C) = match c:\n    Red => 1\n")
                .has(VJavaDiagnostic.Code.NON_EXHAUSTIVE_MATCH));
    }

    @Test
    void typeChecksGenericRecursiveAdtsAndAnnotatedTypeParameters() {
        VJavaTypeChecker.Result r = check("""
                enum List[T]:
                    Cons(head: T, tail: List[T])
                    Nil
                def length(xs) -> Int = match xs:
                    Cons(_, rest) => 1 + length(rest)
                    Nil => 0
                def map[A, B](xs: List[A], f: (A) -> B) -> List[B] = match xs:
                    Cons(h, t) => Cons(f(h), map(t, f))
                    Nil => Nil
                def demo() = length(map(Cons(1, Cons(2, Nil)), (x) => str(x)))
                """);
        assertFalse(r.hasErrors(), errors(r));
        assertEquals("(List[a]) -> Int", r.typeOf("types", "length"));
        assertEquals("(List[a], (a) -> b) -> List[b]", r.typeOf("types", "map"));
        assertEquals("() -> Int", r.typeOf("types", "demo"));
    }
}
