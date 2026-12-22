package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5255}: Alle Implementierungen eines Traits werden im Testprojekt gefunden, über drei
 * Dateien, für {@code struct}, {@code record} und {@code sealed enum}; Obertypen und Enum-Varianten sind erreichbar.
 */
class TypeHierarchyProviderTest {

    private static final String SHAPES = "file:///proj/shapes.vjava";
    private static final String MORE = "file:///proj/more.vjava";
    private static final String UI = "file:///proj/ui.vjava";

    private static final String SHAPES_TEXT = """
            module shapes
            trait Shape:
                def area() -> Float
            trait Named:
                def name() -> String
            record Circle(r: Float)
            struct Rect(w: Float, h: Float)
            sealed enum Poly:
                Tri(a: Float)
                Quad(a: Float)
            impl Shape for Circle:
                def area() -> Float = 3.0 * self.r * self.r
            impl Shape for Rect:
                def area() -> Float = self.w * self.h
            impl Named for Circle:
                def name() -> String = "circle"
            """;

    private static final String MORE_TEXT = """
            module more
            record Square(s: Float)
            enum Tri2:
                A, B
            impl Shape for Square:
                def area() -> Float = self.s * self.s
            impl Shape for Poly:
                def area() -> Float = 1.0
            impl Shape for Tri2:
                def area() -> Float = 2.0
            """;

    private static final String UI_TEXT = """
            module ui
            struct Button(label: String)
            impl Shape for Button:
                def area() -> Float = 4.0
            impl Named for Button:
                def name() -> String = "button"
            """;

    private AnalysisDatabase db;
    private TypeHierarchyProvider types;

    @BeforeEach
    void setUp() {
        db = new AnalysisDatabase();
        types = new TypeHierarchyProvider(db);
        db.setFileText(SHAPES, SHAPES_TEXT);
        db.setFileText(MORE, MORE_TEXT);
        db.setFileText(UI, UI_TEXT);
    }

    private JsonObject prepared(String uri, String text, String needle, int occurrence) {
        int index = -1;
        for (int i = 0; i <= occurrence; i++) {
            index = text.indexOf(needle, index + 1);
        }
        LspTextLines lines = new LspTextLines(text);
        JsonArray items = types.prepare(uri, lines.lineOf(index), lines.columnOf(index));
        assertEquals(1, items.size(), needle);
        return items.get(0).getAsJsonObject();
    }

    private static Set<String> names(JsonArray items) {
        Set<String> out = new TreeSet<>();
        for (int i = 0; i < items.size(); i++) {
            JsonObject o = items.get(i).getAsJsonObject();
            out.add(o.get("name").getAsString() + "@" + o.get("uri").getAsString().substring("file:///proj/".length()));
        }
        return out;
    }

    @Test
    void allImplementationsOfATraitAreFoundAcrossTheProject() {
        JsonObject shape = prepared(SHAPES, SHAPES_TEXT, "Shape", 0);
        assertEquals("trait", shape.get("detail").getAsString());
        JsonArray subs = types.subtypes(shape);
        assertEquals(Set.of("Circle@shapes.vjava", "Rect@shapes.vjava", "Square@more.vjava", "Poly@shapes.vjava",
                "Tri2@more.vjava", "Button@ui.vjava"), names(subs));
        assertEquals(6, subs.size(), "keine Duplikate");
    }

    @Test
    void foundImplementationsEqualTheImplBlocksOfTheSources() {
        Matcher m = Pattern.compile("(?m)^impl Shape for (\\w+):").matcher(SHAPES_TEXT + MORE_TEXT + UI_TEXT);
        Set<String> expected = new TreeSet<>();
        while (m.find()) {
            expected.add(m.group(1));
        }
        Set<String> found = new TreeSet<>();
        JsonArray subs = types.subtypes(prepared(SHAPES, SHAPES_TEXT, "Shape", 0));
        for (int i = 0; i < subs.size(); i++) {
            found.add(subs.get(i).getAsJsonObject().get("name").getAsString());
        }
        assertEquals(expected, found);
        assertEquals(6, found.size());
    }

    @Test
    void traitCanBePreparedFromAnImplHeaderInAnotherFile() {
        JsonObject shape = prepared(UI, UI_TEXT, "Shape", 0);
        assertEquals(SHAPES, shape.get("uri").getAsString());
        assertEquals(6, types.subtypes(shape).size());
    }

    @Test
    void supertypesOfATypeAreItsImplementedTraits() {
        JsonObject circle = prepared(SHAPES, SHAPES_TEXT, "Circle", 0);
        assertEquals(Set.of("Shape@shapes.vjava", "Named@shapes.vjava"), names(types.supertypes(circle)));
        JsonObject button = prepared(UI, UI_TEXT, "Button", 0);
        assertEquals(Set.of("Shape@shapes.vjava", "Named@shapes.vjava"), names(types.supertypes(button)));
        JsonObject square = prepared(MORE, MORE_TEXT, "Square", 0);
        assertEquals(Set.of("Shape@shapes.vjava"), names(types.supertypes(square)));
        assertTrue(types.supertypes(prepared(SHAPES, SHAPES_TEXT, "Shape", 0)).isEmpty(),
                "Traits haben keinen Obertyp");
    }

    @Test
    void sealedEnumHasItsVariantsAsSubtypes() {
        JsonObject poly = prepared(SHAPES, SHAPES_TEXT, "Poly", 0);
        assertEquals("sealed enum", poly.get("detail").getAsString());
        JsonArray variants = types.subtypes(poly);
        assertEquals(Set.of("Tri@shapes.vjava", "Quad@shapes.vjava"), names(variants));
        JsonObject tri = variants.get(0).getAsJsonObject();
        assertEquals(22, tri.get("kind").getAsInt());
        assertEquals(Set.of("Poly@shapes.vjava"), names(types.supertypes(tri)));
    }

    @Test
    void commaSeparatedVariantsAreResolved() {
        JsonObject tri2 = prepared(MORE, MORE_TEXT, "Tri2", 0);
        JsonArray variants = types.subtypes(tri2);
        assertEquals(Set.of("A@more.vjava", "B@more.vjava"), names(variants));
        JsonObject b = null;
        for (int i = 0; i < variants.size(); i++) {
            if ("B".equals(variants.get(i).getAsJsonObject().get("name").getAsString())) {
                b = variants.get(i).getAsJsonObject();
            }
        }
        JsonObject start = b.getAsJsonObject("selectionRange").getAsJsonObject("start");
        assertEquals(3, start.get("line").getAsInt());
        assertEquals(7, start.get("character").getAsInt(), "Spalte von B in '    A, B'");
    }

    @Test
    void itemsPointToTheNameAndCoverTheWholeDeclaration() {
        JsonObject poly = prepared(SHAPES, SHAPES_TEXT, "Poly", 0);
        JsonObject sel = poly.getAsJsonObject("selectionRange");
        assertEquals(7, sel.getAsJsonObject("start").get("line").getAsInt());
        assertEquals(12, sel.getAsJsonObject("start").get("character").getAsInt());
        assertEquals(16, sel.getAsJsonObject("end").get("character").getAsInt());
        JsonObject range = poly.getAsJsonObject("range");
        assertEquals(7, range.getAsJsonObject("start").get("line").getAsInt());
        assertEquals(9, range.getAsJsonObject("end").get("line").getAsInt(), "bis zur letzten Variante");
    }

    @Test
    void unknownWordsAndUnrelatedTypesYieldNothing() {
        assertTrue(types.prepare(SHAPES, 0, 1).isEmpty(), "module ist kein Typ");
        JsonObject named = prepared(SHAPES, SHAPES_TEXT, "Named", 0);
        List<String> subs = new ArrayList<>(names(types.subtypes(named)));
        assertEquals(List.of("Button@ui.vjava", "Circle@shapes.vjava"), subs);
        assertFalse(subs.contains("Rect@shapes.vjava"));
    }

    @Test
    void implTargetWithoutDeclarationIsStillReported() {
        db.setFileText("file:///proj/ext.vjava", """
                module ext
                impl Shape for Int:
                    def area() -> Float = 0.0
                """);
        JsonArray subs = types.subtypes(prepared(SHAPES, SHAPES_TEXT, "Shape", 0));
        assertTrue(names(subs).contains("Int@ext.vjava"), names(subs).toString());
        assertEquals(7, subs.size());
    }
}
