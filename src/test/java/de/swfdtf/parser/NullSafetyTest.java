package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #1029}: Ungeschützter Zugriff auf {@code T?} scheitert mit {@code NULLABLE_DEREF}; nach einem
 * Null-Check akzeptiert der Checker Methoden auf {@code T}.
 */
class NullSafetyTest {

    private static final String HEAD = """
            record Version(major: Int)
            record User(name: String, version: Version)
            impl Comparable for Version:
                def compare(other: Version) -> Int
            """;

    private static VJavaTypeChecker.Result check(String source) {
        return VJavaTypeChecker.checkSource("nulls.vjava", HEAD + source);
    }

    private static long count(VJavaTypeChecker.Result r, VJavaDiagnostic.Code code) {
        return r.diagnostics().stream().filter(d -> d.code() == code).count();
    }

    @Test
    void unguardedAccessFailsWithNullableDeref() {
        VJavaTypeChecker.Result r = check("""
                def field(u: User?) -> String = u.name
                def method(a: Version?, b: Version) -> Int = a.compare(b)
                def arithmetic(x: Int?) -> Int = x + 1
                def assign(x: Int?) -> Int:
                    let y: Int = x
                    return y
                """);
        assertEquals(4, count(r, VJavaDiagnostic.Code.NULLABLE_DEREF), r.diagnostics().toString());
        assertEquals(4, r.diagnostics().stream().filter(d -> d.severity() == VJavaDiagnostic.Severity.ERROR).count(),
                "keine Folgefehler: " + r.diagnostics());
    }

    @Test
    void afterNullCheckMethodsOnTAreAccepted() {
        VJavaTypeChecker.Result r = check("""
                def viaIf(a: Version?, b: Version) -> Int:
                    if a != null:
                        return a.compare(b)
                    return 0
                def viaEarlyReturn(a: Version?, b: Version) -> Int:
                    if a == null:
                        return -1
                    return a.compare(b)
                def viaElse(a: Version?, b: Version) -> Int:
                    if a == null:
                        return 0
                    else:
                        return a.compare(b)
                def viaAnd(a: Version?, b: Version) -> Bool = a != null && a.compare(b) > 0
                def viaOr(a: Version?, b: Version) -> Bool = a == null || a.compare(b) > 0
                def viaExpr(u: User?) -> String = if u != null then u.name else "anonym"
                def viaNegated(a: Version?, b: Version) -> Int:
                    if !(a == null):
                        return a.compare(b)
                    return 0
                def viaElif(a: Version?, c: Version?, b: Version) -> Int:
                    if a == null:
                        return 0
                    elif c != null:
                        return a.compare(c) + c.compare(b)
                    return a.compare(b)
                """);
        assertFalse(r.hasErrors(), r.diagnostics().toString());
    }

    @Test
    void narrowingEndsWithTheCheckedBranch() {
        VJavaTypeChecker.Result r = check("""
                def leak(a: Version?, b: Version) -> Int:
                    if a != null:
                        let ok: Int = a.compare(b)
                    return a.compare(b)
                def wrongBranch(a: Version?, b: Version) -> Int:
                    if a == null:
                        return a.compare(b)
                    return 0
                """);
        assertEquals(2, count(r, VJavaDiagnostic.Code.NULLABLE_DEREF), r.diagnostics().toString());
    }

    @Test
    void safeCallElvisNullLiteralAndWideningTypeCheck() {
        VJavaTypeChecker.Result r = check("""
                def name(u: User?) -> String? = u?.name
                def nameOr(u: User?) -> String = u?.name ?: "anonym"
                def orZero(x: Int?) -> Int = x ?: 0
                def nothing() -> Int? = null
                def widen() -> Int?:
                    let x: Int? = 5
                    return x
                def chain(u: User?) -> Int? = u?.version?.major
                """);
        assertFalse(r.hasErrors(), r.diagnostics().toString());
        assertEquals("(User?) -> String?", r.typeOf("nulls", "name"));
        assertEquals("(Int?) -> Int", r.typeOf("nulls", "orZero"));
    }

    @Test
    void nullableCannotFlowIntoNonNullable() {
        VJavaTypeChecker.Result r = check("""
                def bad() -> Int:
                    let x: Int = null
                    return x
                """);
        assertTrue(r.hasErrors(), r.diagnostics().toString());
    }

    @Test
    void safeCallElvisAndNullChecksEvaluateAtRuntime() {
        VJavaCoreInterpreter vm = VJavaCoreInterpreter.fromSource("rt.vjava", """
                record User(name: String, age: Int)
                def nameOf(u: User?) -> String = u?.name ?: "anonym"
                def ageOr(u: User?) -> Int:
                    if u == null:
                        return -1
                    return u.age
                def nothing() -> User? = null
                def person() -> User? = User("Ada", 36)
                """);
        assertEquals("anonym", vm.call("rt", "nameOf", (Object) null));
        assertEquals("Ada", vm.call("rt", "nameOf", vm.call("rt", "person")));
        assertEquals(-1L, vm.call("rt", "ageOr", (Object) null));
        assertEquals(36L, vm.call("rt", "ageOr", vm.call("rt", "person")));
        assertNull(vm.call("rt", "nothing"));
    }

    @Test
    void nullableSuffixBeforeBlockColonIsSplitCorrectly() {
        VJavaCoreAst.ModuleUnit unit = VJavaCoreParser.parse("p.vjava", """
                def f() -> Int?:
                    return null
                def g(x: Int?, h: (Int) -> Int?) -> List[Int?]:
                    return [x]
                """);
        VJavaCoreAst.FunctionDecl f = (VJavaCoreAst.FunctionDecl) unit.decls().get(0);
        assertTrue(f.returnType() instanceof VJavaCoreAst.NullableTypeRef);
        assertEquals(1, f.body().size());
        assertEquals(List.of("x", "h"),
                ((VJavaCoreAst.FunctionDecl) unit.decls().get(1)).params().stream()
                        .map(VJavaCoreAst.Param::name).toList());
    }
}
