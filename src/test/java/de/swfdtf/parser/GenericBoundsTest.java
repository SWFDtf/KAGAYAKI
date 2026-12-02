package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #1028}: Verletzung einer Typ-Schranke meldet {@code UNSATISFIED_TYPE_BOUND} inklusive der
 * fehlenden Trait-Signatur.
 */
class GenericBoundsTest {

    private static final String HEAD = """
            record Version(major: Int)
            def maxOf[T: Comparable + Clone](a: T, b: T) -> T = a
            """;

    private static VJavaTypeChecker.Result check(String source) {
        return VJavaTypeChecker.checkSource("bounds.vjava", source);
    }

    private static List<VJavaDiagnostic> bound(VJavaTypeChecker.Result r) {
        return r.diagnostics().stream().filter(d -> d.code() == VJavaDiagnostic.Code.UNSATISFIED_TYPE_BOUND).toList();
    }

    @Test
    void violatedBoundReportsCodeTraitAndMissingSignature() {
        VJavaTypeChecker.Result r = check(HEAD + "def main() -> Version = maxOf(Version(1), Version(2))\n");
        List<VJavaDiagnostic> d = bound(r);
        assertEquals(1, d.size(), r.diagnostics().toString());
        assertTrue(r.has(VJavaDiagnostic.Code.UNSATISFIED_TYPE_BOUND));
        assertTrue(d.get(0).message().contains("Comparable"), d.get(0).message());
        assertTrue(d.get(0).message().contains("def compare(other: Version) -> Int"), d.get(0).message());
        assertEquals(VJavaDiagnostic.Severity.ERROR, d.get(0).severity());
    }

    @Test
    void secondBoundNamesItsOwnMissingSignature() {
        VJavaTypeChecker.Result r = check(HEAD + """
                impl Comparable for Version:
                    def compare(other: Version) -> Int
                def main() -> Version = maxOf(Version(1), Version(2))
                """);
        List<VJavaDiagnostic> d = bound(r);
        assertEquals(1, d.size(), r.diagnostics().toString());
        assertTrue(d.get(0).message().contains("Clone"), d.get(0).message());
        assertTrue(d.get(0).message().contains("def clone() -> Version"), d.get(0).message());
        assertFalse(d.get(0).message().contains("def compare"), "nur die fehlende Signatur");
    }

    @Test
    void satisfiedBoundsProduceNoDiagnostics() {
        VJavaTypeChecker.Result r = check(HEAD + """
                impl Comparable for Version:
                    def compare(other: Version) -> Int
                impl Clone for Version:
                    def clone() -> Version
                def main() -> Version = maxOf(Version(1), Version(2))
                def ints() -> Int = maxOf(3, 4)
                def strings() -> String = maxOf("a", "b")
                """);
        assertFalse(r.hasErrors(), r.diagnostics().toString());
    }

    @Test
    void primitivesWithoutBuiltinImplViolateTheBound() {
        VJavaTypeChecker.Result r = check("""
                def small[T: Comparable](a: T) -> T = a
                def main() -> Bool = small(true)
                """);
        List<VJavaDiagnostic> d = bound(r);
        assertEquals(1, d.size(), r.diagnostics().toString());
        assertTrue(d.get(0).message().contains("def compare(other: Bool) -> Int"), d.get(0).message());
    }

    @Test
    void angleBracketSyntaxAndEnumsAndRecordsAreBounded() {
        VJavaTypeChecker.Result r = check("""
                record Opaque(v: Int)
                def keep<T: Comparable>(a: T) -> T = a
                record Sorted<T: Comparable>(items: List[T])
                enum Slot<T: Clone>:
                    Full(value: T)
                    Empty
                def ok() -> Int = keep(1)
                def bad() -> Opaque = keep(Opaque(1))
                def badType(s: Sorted[Opaque]) -> Int = 0
                def goodType(s: Sorted[Int]) -> Int = 0
                def badSlot(s: Slot[Opaque]) -> Int = 0
                """);
        List<VJavaDiagnostic> d = bound(r);
        assertEquals(3, d.size(), r.diagnostics().toString());
        assertTrue(d.stream().anyMatch(x -> x.message().contains("def compare(other: Opaque) -> Int")));
        assertTrue(d.stream().anyMatch(x -> x.message().contains("def clone() -> Opaque")));
    }

    @Test
    void incompleteImplReportsMissingSignatureAndDoesNotSatisfyTheBound() {
        VJavaTypeChecker.Result r = check("""
                record Box(v: Int)
                impl Comparable for Box:
                    def compare(other: Int) -> Int
                def small[T: Comparable](a: T) -> T = a
                def main() -> Box = small(Box(1))
                """);
        List<VJavaDiagnostic> d = bound(r);
        assertEquals(2, d.size(), r.diagnostics().toString());
        assertTrue(d.get(0).message().contains("def compare(other: Box) -> Int"), d.get(0).message());
    }

    @Test
    void unknownBoundIsReportedAndVarianceIsRecorded() {
        VJavaTypeChecker.Result r = check("def f[T: Unbekannt](a: T) -> T = a\n");
        assertTrue(r.has(VJavaDiagnostic.Code.UNKNOWN_TYPE));
        VJavaCoreAst.ModuleUnit unit = VJavaCoreParser.parse("v.vjava", """
                record Box[+T, -U, V: Comparable + Clone](v: T)
                """);
        VJavaCoreAst.RecordDecl box = (VJavaCoreAst.RecordDecl) unit.decls().get(0);
        assertEquals(List.of("T", "U", "V"), box.typeParams());
        assertEquals(VJavaCoreAst.Variance.COVARIANT, box.typeParamDecls().get(0).variance());
        assertEquals(VJavaCoreAst.Variance.CONTRAVARIANT, box.typeParamDecls().get(1).variance());
        assertEquals(List.of("Comparable", "Clone"), box.typeParamDecls().get(2).bounds());
    }
}
