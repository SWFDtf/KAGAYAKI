package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #1023}: {@code record}, {@code struct}, parametrisierte {@code enum}s und {@code sealed}
 * im DSL-AST, verschachtelte Werte mit struktureller {@code equals}/{@code hashCode}-Semantik.
 */
class VJavaAlgebraicDataTypesTest {

    private static final String SCRIPT = """
            define e = Character("Erzähler")

            record Point(x: Int, y: Int)
            struct Counter(value: Int)
            sealed enum Shape:
                Circle(center: Point, radius: Float)
                Segment(from: Point, to: Point)
            enum Option[T]:
                Some(value: T)
                None

            def make(r: Float) = Some(Circle(Point(1, 2), r))
            def sameShapes() = make(3.0) == make(3.0)
            def differentShapes() = make(3.0) == make(4.0)
            def area(s: Shape) -> Float = match s:
                Circle(_, r) => 3.0 * r * r
                Segment(Point(x1, _), Point(x2, _)) => toFloat(x2 - x1)
            def unwrapArea(o) = match o:
                Some(shape) => area(shape)
                None => 0.0
            def bump(c: Counter, by: Int) -> Int:
                c.value = c.value + by
                return c.value

            label start:
                e "Algebraische Datentypen laufen neben VN-Labels."
            """;

    @Test
    void parserCapturesCoreDeclarationsNextToVnLabelsAndBuildsAdtAst() {
        VJavaAst.ScriptFileAst file = VJavaParser.parse(Path.of("adt.vjava"), SCRIPT);
        assertEquals(1, file.labels().size());
        assertEquals(1, file.characters().size());
        assertEquals(10, file.coreDeclarations().size());

        VJavaCoreAst.ModuleUnit unit = VJavaCoreParser.parseScriptFile(file);
        assertEquals("adt", unit.name());
        VJavaCoreAst.RecordDecl point = (VJavaCoreAst.RecordDecl) unit.decls().get(0);
        assertEquals(VJavaCoreAst.RecordKind.RECORD, point.kind());
        assertEquals(List.of("x", "y"), point.fields().stream().map(VJavaCoreAst.FieldDecl::name).toList());
        VJavaCoreAst.RecordDecl counter = (VJavaCoreAst.RecordDecl) unit.decls().get(1);
        assertEquals(VJavaCoreAst.RecordKind.STRUCT, counter.kind());
        VJavaCoreAst.EnumDecl shape = (VJavaCoreAst.EnumDecl) unit.decls().get(2);
        assertTrue(shape.sealed());
        assertEquals(2, shape.variants().size());
        VJavaCoreAst.NamedTypeRef centerType = (VJavaCoreAst.NamedTypeRef)
                shape.variants().get(0).fields().get(0).type();
        assertEquals("Point", centerType.name());
        VJavaCoreAst.EnumDecl option = (VJavaCoreAst.EnumDecl) unit.decls().get(3);
        assertEquals(List.of("T"), option.typeParams());
        assertFalse(option.sealed());
        assertTrue(option.variants().get(1).fields().isEmpty());
    }

    @Test
    void runtimeInstantiatesNestedRecordAndEnumValuesWithStructuralEquality() {
        VJavaAst.ScriptFileAst file = VJavaParser.parse(Path.of("adt.vjava"), SCRIPT);
        VJavaCoreInterpreter in = VJavaCoreInterpreter.fromUnits(List.of(VJavaCoreParser.parseScriptFile(file)));

        Object a = in.call("adt", "make", 3.0);
        Object b = in.call("adt", "make", 3.0);
        Object c = in.call("adt", "make", 4.0);
        assertInstanceOf(VJavaAdtValue.class, a);
        assertTrue(a != b, "zwei getrennte Instanzen");
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, c);
        assertEquals("Some(value=Circle(center=Point(x=1, y=2), radius=3.0))", a.toString());

        VJavaAdtValue some = (VJavaAdtValue) a;
        assertEquals(VJavaAdtValue.Kind.ENUM_VARIANT, some.descriptor().kind());
        VJavaAdtValue circle = (VJavaAdtValue) some.get("value");
        VJavaAdtValue point = (VJavaAdtValue) circle.get("center");
        assertEquals(VJavaAdtValue.Kind.RECORD, point.descriptor().kind());
        assertEquals(2L, point.get("y"));
        assertThrows(UnsupportedOperationException.class, () -> point.set("x", 5L));

        Map<Object, String> map = new HashMap<>();
        map.put(a, "erster");
        assertEquals("erster", map.get(b));

        assertEquals(true, in.call("adt", "sameShapes"));
        assertEquals(false, in.call("adt", "differentShapes"));
        assertEquals(27.0, in.call("adt", "unwrapArea", a));
        assertEquals(0.0, in.call("adt", "unwrapArea", in.global("adt", "None")));

        Object counter = in.call("adt", "Counter", 10L);
        assertEquals(15L, in.call("adt", "bump", counter, 5L));
        assertEquals(16L, in.call("adt", "bump", counter, 1L));
        assertEquals(VJavaAdtValue.Kind.STRUCT, ((VJavaAdtValue) counter).descriptor().kind());
        assertEquals(in.call("adt", "Counter", 16L), counter);
    }

    @Test
    void existingVnScriptsWithoutCoreDeclarationsAreUnaffected() {
        VJavaAst.ScriptFileAst file = VJavaParser.parse(Path.of("plain.vjava"), """
                define e = Character("E")
                label start:
                    e "Hallo"
                """);
        assertTrue(file.coreDeclarations().isEmpty());
        assertThrows(VJavaParseException.class, () -> VJavaParser.parse(Path.of("bad.vjava"), """
                record Broken(x Int)
                """));
    }
}
