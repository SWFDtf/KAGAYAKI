package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #1036}: Die Verwechslung von {@code EntityId} und rohem {@code Int} erzeugt einen
 * Compile-Fehler trotz identischer JVM-Repräsentation.
 */
class TypeAliasUnionNewtypeTest {

    private static final String HEAD = """
            module ids
            newtype EntityId = Int
            newtype Meters = Float
            typealias Score = Int
            typealias Pair[T] = (T, T)
            record User(id: EntityId, name: String)
            def userName(id: EntityId) -> String = "user-" + str(id.value)
            def nextId(id: EntityId) -> EntityId = EntityId(id.value + 1)
            def rawInt() -> Int = 7
            """;

    private static VJavaTypeChecker.Result check(String body) {
        return VJavaTypeChecker.checkSource("ids.vjava", HEAD + body);
    }

    private static List<VJavaDiagnostic> errors(VJavaTypeChecker.Result r, VJavaDiagnostic.Code code) {
        return r.diagnostics().stream().filter(d -> d.code() == code).toList();
    }

    @Test
    void confusingEntityIdAndRawIntIsACompileError() {
        VJavaTypeChecker.Result asArgument = check("def bad() -> String = userName(7)\n");
        assertEquals(1, errors(asArgument, VJavaDiagnostic.Code.TYPE_MISMATCH).size(),
                asArgument.diagnostics().toString());
        assertTrue(errors(asArgument, VJavaDiagnostic.Code.TYPE_MISMATCH).get(0).message()
                .contains("erwartet EntityId, gefunden Int"));

        VJavaTypeChecker.Result asResult = check("def bad(id: EntityId) -> Int = id\n");
        assertTrue(asResult.has(VJavaDiagnostic.Code.TYPE_MISMATCH), asResult.diagnostics().toString());
        assertTrue(errors(asResult, VJavaDiagnostic.Code.TYPE_MISMATCH).get(0).message()
                .contains("erwartet Int, gefunden EntityId"));

        VJavaTypeChecker.Result inRecord = check("def bad() -> User = User(rawInt(), \"x\")\n");
        assertTrue(inRecord.has(VJavaDiagnostic.Code.TYPE_MISMATCH), inRecord.diagnostics().toString());

        VJavaTypeChecker.Result arithmetic = check("def bad(a: EntityId, b: EntityId) -> Int = a + b\n");
        assertTrue(arithmetic.hasErrors(), "Newtypes erben keine Operatoren des Grundtyps");

        VJavaTypeChecker.Result twoNewtypes = check("def bad(m: Meters) -> Float = m\n");
        assertTrue(twoNewtypes.has(VJavaDiagnostic.Code.TYPE_MISMATCH));
    }

    @Test
    void explicitConstructorAndValueMakeTheConversionVisible() {
        VJavaTypeChecker.Result ok = check("""
                def good() -> String = userName(EntityId(7))
                def roundTrip(id: EntityId) -> Int = nextId(id).value
                def user() -> User = User(EntityId(1), "ada")
                def same(a: EntityId, b: EntityId) -> Bool = a == b
                """);
        assertFalse(ok.hasErrors(), ok.diagnostics().toString());
        assertEquals("(EntityId) -> EntityId", ok.typeOf("ids", "nextId"));
        assertTrue(VJavaTypeChecker.checkSource("x.vjava", HEAD + "def f(a: Int) -> EntityId = EntityId(a)\n")
                .diagnostics().isEmpty());
    }

    @Test
    void newtypeHasTheRuntimeRepresentationOfItsUnderlyingType() {
        VJavaCoreInterpreter in = VJavaCoreInterpreter.fromSource("ids.vjava", HEAD + """
                def wrap() -> EntityId = EntityId(41)
                def bump() -> Int = nextId(wrap()).value
                def user() -> String = User(EntityId(3), "ada").name + str(User(EntityId(3), "ada").id.value)
                """);
        // gleiche Darstellung: ein Newtype-Wert ist zur Laufzeit direkt ein Long, ohne Wrapper-Objekt
        assertEquals(41L, in.call("ids", "wrap"));
        assertEquals(42L, in.call("ids", "bump"));
        assertEquals("ada3", in.call("ids", "user"));
    }

    @Test
    void newtypeAndRawIntShareTheJvmSignatureInTheBytecode() throws Throwable {
        VJavaTypeChecker.Result r = VJavaTypeChecker.checkSource("ids.vjava", HEAD + """
                def plus(n: Int) -> Int = n + 1
                """);
        assertFalse(r.hasErrors(), r.diagnostics().toString());
        VJavaBytecodeEmitter.Emitted emitted = VJavaBytecodeEmitter.emit(r, "ids");
        assertEquals(Optional.empty(), VJavaBytecodeEmitter.verify(emitted.className(), emitted.bytes()));
        assertEquals("(J)J", emitted.functions().get("nextId").descriptor());
        assertEquals(emitted.functions().get("plus").descriptor(), emitted.functions().get("nextId").descriptor());
        Class<?> type = emitted.define();
        assertEquals(10L, (long) emitted.handle(type, "nextId").invokeExact(9L));
    }

    @Test
    void typeAliasesAreTransparentAndMayTakeParameters() {
        VJavaTypeChecker.Result r = check("""
                def score(s: Score) -> Int = s + 1
                def useScore() -> Score = score(rawInt())
                def swap(p: Pair[Int]) -> Pair[Int]:
                    return match p:
                        (a, b) => (b, a)
                """);
        assertFalse(r.hasErrors(), r.diagnostics().toString());
        assertEquals("(Int) -> Int", r.typeOf("ids", "score"));
        VJavaTypeChecker.Result cyclic = check("typealias Loop = Loop\ndef f(x: Loop) -> Int = 0\n");
        assertTrue(cyclic.has(VJavaDiagnostic.Code.INVALID_TYPE_DECLARATION), cyclic.diagnostics().toString());
        VJavaTypeChecker.Result arity = check("def f(p: Pair[Int, Int]) -> Int = 0\n");
        assertTrue(arity.has(VJavaDiagnostic.Code.ARITY_MISMATCH), arity.diagnostics().toString());
    }

    @Test
    void flatUnionAcceptsMembersAndRejectsOthers() {
        VJavaTypeChecker.Result r = check("""
                typealias Json = Int | String | Bool
                def describe(v: Int | String) -> String:
                    return match v:
                        n: Int => "int " + str(n)
                        s: String => "str " + s
                def a() -> String = describe(5)
                def b() -> String = describe("x")
                def c(x: Json) -> Json = x
                def d() -> Json = true
                def widen(v: Int | String) -> Json = v
                def bad() -> String = describe(true)
                def narrow(j: Json) -> Int | String = j
                """);
        List<VJavaDiagnostic> mismatches = errors(r, VJavaDiagnostic.Code.TYPE_MISMATCH);
        assertEquals(2, mismatches.size(), r.diagnostics().toString());
        assertTrue(mismatches.get(0).message().contains("Int | String"), mismatches.get(0).message());
        assertEquals("(Int | String) -> String", r.typeOf("ids", "describe"));
    }

    @Test
    void unionMatchIsExhaustiveAndRunsOnTheDynamicType() {
        VJavaTypeChecker.Result partial = check("""
                def f(v: Int | String) -> Int:
                    return match v:
                        n: Int => n
                """);
        assertTrue(partial.has(VJavaDiagnostic.Code.NON_EXHAUSTIVE_MATCH), partial.diagnostics().toString());

        VJavaCoreInterpreter in = VJavaCoreInterpreter.fromSource("ids.vjava", HEAD + """
                def describe(v: Int | String | Bool) -> String:
                    return match v:
                        n: Int => "int " + str(n)
                        s: String => "str " + s
                        _: Bool => "bool"
                def ints() -> String = describe(5)
                def strings() -> String = describe("x")
                def bools() -> String = describe(false)
                """);
        assertEquals("int 5", in.call("ids", "ints"));
        assertEquals("str x", in.call("ids", "strings"));
        assertEquals("bool", in.call("ids", "bools"));
    }

    @Test
    void unionsOfNewtypesAreRejectedBecauseTheyCannotBeToldApartAtRuntime() {
        VJavaTypeChecker.Result r = check("def f(v: EntityId | Int) -> Int = 0\n");
        assertTrue(r.has(VJavaDiagnostic.Code.INVALID_TYPE_DECLARATION), r.diagnostics().toString());
    }

    @Test
    void taggedUnionsStayAvailableAsSealedEnums() {
        VJavaTypeChecker.Result r = check("""
                sealed enum Shape:
                    Circle(r: Float)
                    Square(s: Float)
                def area(s: Shape) -> Float:
                    return match s:
                        Circle(r) => 3.0 * r * r
                """);
        assertTrue(r.has(VJavaDiagnostic.Code.NON_EXHAUSTIVE_MATCH), r.diagnostics().toString());
    }
}
