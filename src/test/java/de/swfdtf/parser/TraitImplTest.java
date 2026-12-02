package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #1037}: Fehlende Pflichtmethode im {@code impl}-Block erzeugt {@code MISSING_TRAIT_METHOD};
 * eine Default-Methode ist direkt aufrufbar.
 */
class TraitImplTest {

    private static final String SHAPES = """
            module shapes
            record Circle(r: Float)
            record Rect(w: Float, h: Float)

            trait Shape:
                def area() -> Float
                def name() -> String = "shape"
                def describe() -> String = self.name() + ":" + str(self.area())

            impl Shape for Circle:
                def area() -> Float = 3.0 * self.r * self.r
                def name() -> String = "circle"

            impl Shape for Rect:
                def area() -> Float = self.w * self.h
            """;

    private static List<VJavaDiagnostic> of(VJavaTypeChecker.Result r, VJavaDiagnostic.Code code) {
        return r.diagnostics().stream().filter(d -> d.code() == code).toList();
    }

    @Test
    void missingRequiredMethodReportsMissingTraitMethodWithItsSignature() {
        VJavaTypeChecker.Result r = VJavaTypeChecker.checkSource("shapes.vjava", SHAPES + """
                record Square(s: Float)
                impl Shape for Square:
                    def name() -> String = "square"
                """);
        List<VJavaDiagnostic> d = of(r, VJavaDiagnostic.Code.MISSING_TRAIT_METHOD);
        assertEquals(1, d.size(), r.diagnostics().toString());
        assertEquals(VJavaDiagnostic.Severity.ERROR, d.get(0).severity());
        assertTrue(d.get(0).message().contains("Shape"), d.get(0).message());
        assertTrue(d.get(0).message().contains("def area() -> Float"), d.get(0).message());
        assertFalse(d.get(0).message().contains("def name"), "Default-Methoden sind nie Pflicht");
        assertEquals(17, d.get(0).line(), "Zeile des impl-Kopfs");
    }

    @Test
    void defaultMethodIsDirectlyCallableOnAnImplementerThatDoesNotOverrideIt() {
        VJavaCoreInterpreter in = VJavaCoreInterpreter.fromSource("shapes.vjava", SHAPES + """
                def rectDescription() -> String = Rect(2.0, 3.0).describe()
                def rectName() -> String = Rect(2.0, 3.0).name()
                """);
        assertEquals("shape:6.0", in.call("shapes", "rectDescription"));
        assertEquals("shape", in.call("shapes", "rectName"));
    }

    @Test
    void overridingTheDefaultChangesWhatTheOtherDefaultsSee() {
        VJavaCoreInterpreter in = VJavaCoreInterpreter.fromSource("shapes.vjava", SHAPES + """
                def circleDescription() -> String = Circle(1.0).describe()
                """);
        // describe() ist die Default-Methode, ruft aber das überschriebene name() des Circle auf
        assertEquals("circle:3.0", in.call("shapes", "circleDescription"));
    }

    @Test
    void methodsDispatchOnTheRuntimeTypeThroughTraitBounds() {
        VJavaCoreInterpreter in = VJavaCoreInterpreter.fromSource("shapes.vjava", SHAPES + """
                def totalArea[T: Shape](xs: List[T]) -> Float = fold(xs, 0.0, (acc, x) => acc + x.area())
                def names[T: Shape](xs: List[T]) -> List[String] = map(xs, (x) => x.describe())
                def circles() -> Float = totalArea([Circle(1.0), Circle(2.0)])
                def rects() -> List[String] = names([Rect(1.0, 2.0), Rect(3.0, 4.0)])
                """);
        assertEquals(15.0, in.call("shapes", "circles"));
        assertEquals(List.of("shape:2.0", "shape:12.0"), in.call("shapes", "rects"));
    }

    @Test
    void selfTypeBindsToTheImplementerInSignaturesAndDefaults() {
        VJavaCoreInterpreter in = VJavaCoreInterpreter.fromSource("selftype.vjava", """
                record Circle(r: Float)
                trait Scalable:
                    def scaled(by: Float) -> Self
                    def twice(by: Float) -> Self = self.scaled(by).scaled(by)
                impl Scalable for Circle:
                    def scaled(by: Float) -> Self = Circle(self.r * by)
                def radius() -> Float = Circle(2.0).twice(3.0).r
                """);
        assertEquals(18.0, in.call("selftype", "radius"));
    }

    @Test
    void signatureOnlyImplsKeepWorkingAndBuiltinImplsRunAtRuntime() {
        VJavaCoreInterpreter in = VJavaCoreInterpreter.fromSource("cmp.vjava", """
                def order(a: Int, b: Int) -> Int = a.compare(b)
                def textOrder(a: String, b: String) -> Int = a.compare(b)
                def copy(a: Float) -> Float = a.clone()
                """);
        assertEquals(-1L, in.call("cmp", "order", 3L, 9L));
        assertEquals(1L, in.call("cmp", "order", 9L, 3L));
        assertEquals(0L, in.call("cmp", "order", 4L, 4L));
        assertEquals(-1L, in.call("cmp", "textOrder", "a", "b"));
        assertEquals(2.5, in.call("cmp", "copy", 2.5));
    }

    @Test
    void wrongSignatureInImplStillMeansTheBoundIsUnsatisfied() {
        VJavaTypeChecker.Result r = VJavaTypeChecker.checkSource("w.vjava", """
                record Box(v: Int)
                trait Sized:
                    def size() -> Int
                impl Sized for Box:
                    def size() -> String = "x"
                """);
        assertTrue(r.has(VJavaDiagnostic.Code.UNSATISFIED_TYPE_BOUND), r.diagnostics().toString());
        assertFalse(r.has(VJavaDiagnostic.Code.MISSING_TRAIT_METHOD));
    }

    @Test
    void methodBodiesAreTypeChecked() {
        VJavaTypeChecker.Result r = VJavaTypeChecker.checkSource("b.vjava", """
                record Box(v: Int)
                trait Sized:
                    def size() -> Int
                    def label() -> String = self.size()
                impl Sized for Box:
                    def size() -> Int = self.v + "x"
                """);
        assertEquals(2, of(r, VJavaDiagnostic.Code.TYPE_MISMATCH).size(), r.diagnostics().toString());
    }

    @Test
    void callingAMethodOfATypeWithoutImplIsACompileError() {
        VJavaTypeChecker.Result r = VJavaTypeChecker.checkSource("n.vjava", SHAPES + """
                record Blob(x: Int)
                def f() -> Float = Blob(1).area()
                """);
        assertTrue(r.has(VJavaDiagnostic.Code.UNKNOWN_FIELD), r.diagnostics().toString());
    }
}
