package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5259}: Eine Änderung per Farbwähler schreibt das Literal im ursprünglichen Format zurück
 * (Hex-Länge und Schreibweise, {@code rgb()}-Trennzeichen und Einheit).
 */
class ColorPresentationProviderTest {

    private static final String URI = "file:///proj/main.vjava";
    private static final String TEXT = """
            define a = Character("A", color="#ff8800")
            define b = Character("B", color="#FF8800")
            define c = Character("C", color="#f80")
            define d = Character("D", color="#ff880080")
            define e = Character("E", color="rgb(255, 136, 0)")
            define f = Character("F", color="rgb(255,136,0)")
            define g = Character("G", color="rgba(255, 136, 0, 0.5)")
            define h = Character("H", color="rgb(100%, 50%, 0%)")
            label start:
                "Text {color=#ff8800}orange{/color}"
                # kein Treffer: #123456 und rgb(1, 2, 3)
                show a at (1, 2) # und #00ff00 im Kommentar
            """;

    private AnalysisDatabase db;
    private ColorPresentationProvider provider;

    @BeforeEach
    void setUp() {
        db = new AnalysisDatabase();
        provider = new ColorPresentationProvider(db);
        db.setFileText(URI, TEXT);
    }

    private static JsonObject color(double r, double g, double b, double a) {
        JsonObject c = new JsonObject();
        c.addProperty("red", r);
        c.addProperty("green", g);
        c.addProperty("blue", b);
        c.addProperty("alpha", a);
        return c;
    }

    private String literalAt(JsonObject info) {
        String text = db.fileText(URI);
        LspTextLines lines = new LspTextLines(text);
        JsonObject range = info.getAsJsonObject("range");
        int s = lines.lineStart(range.getAsJsonObject("start").get("line").getAsInt())
                + range.getAsJsonObject("start").get("character").getAsInt();
        int e = lines.lineStart(range.getAsJsonObject("end").get("line").getAsInt())
                + range.getAsJsonObject("end").get("character").getAsInt();
        return text.substring(s, e);
    }

    private JsonObject infoFor(String literal) {
        JsonArray infos = provider.documentColors(URI);
        for (int i = 0; i < infos.size(); i++) {
            if (literalAt(infos.get(i).getAsJsonObject()).equals(literal)) {
                return infos.get(i).getAsJsonObject();
            }
        }
        throw new AssertionError("Literal nicht erkannt: " + literal);
    }

    private String firstPresentation(String literal, JsonObject chosen) {
        JsonObject info = infoFor(literal);
        JsonArray presentations = provider.colorPresentations(URI, chosen, info.getAsJsonObject("range"));
        JsonObject first = presentations.get(0).getAsJsonObject();
        assertEquals(first.get("label").getAsString(), first.getAsJsonObject("textEdit").get("newText").getAsString());
        assertEquals(info.getAsJsonObject("range"), first.getAsJsonObject("textEdit").getAsJsonObject("range"));
        return first.get("label").getAsString();
    }

    @Test
    void allLiteralFormatsAreDetectedAndCommentsAreSkipped() {
        JsonArray infos = provider.documentColors(URI);
        List<String> found = new ArrayList<>();
        for (int i = 0; i < infos.size(); i++) {
            found.add(literalAt(infos.get(i).getAsJsonObject()));
        }
        assertEquals(List.of("#ff8800", "#FF8800", "#f80", "#ff880080", "rgb(255, 136, 0)",
                "rgb(255,136,0)", "rgba(255, 136, 0, 0.5)", "rgb(100%, 50%, 0%)", "#ff8800"), found);
    }

    @Test
    void detectedColorsHaveNormalizedChannels() {
        JsonObject c = infoFor("#ff8800").getAsJsonObject("color");
        assertEquals(1.0, c.get("red").getAsDouble(), 1e-9);
        assertEquals(136 / 255.0, c.get("green").getAsDouble(), 1e-9);
        assertEquals(0.0, c.get("blue").getAsDouble(), 1e-9);
        assertEquals(1.0, c.get("alpha").getAsDouble(), 1e-9);
        assertEquals(128 / 255.0, infoFor("#ff880080").getAsJsonObject("color").get("alpha").getAsDouble(), 1e-9);
        assertEquals(0.5, infoFor("rgba(255, 136, 0, 0.5)").getAsJsonObject("color").get("alpha").getAsDouble(), 1e-9);
        assertEquals(0.5, infoFor("rgb(100%, 50%, 0%)").getAsJsonObject("color").get("green").getAsDouble(), 1e-9);
    }

    @Test
    void pickingTheSameColorWritesTheLiteralBackUnchanged() {
        List<String> literals = List.of("#ff8800", "#FF8800", "#f80", "#ff880080", "rgb(255, 136, 0)",
                "rgb(255,136,0)", "rgba(255, 136, 0, 0.5)", "rgb(100%, 50%, 0%)");
        for (String literal : literals) {
            JsonObject same = infoFor(literal).getAsJsonObject("color");
            assertEquals(literal, firstPresentation(literal, same), "Format bleibt erhalten: " + literal);
        }
    }

    @Test
    void pickingANewColorKeepsTheOriginalFormat() {
        JsonObject blue = color(0.0, 0.0, 1.0, 1.0);
        assertEquals("#0000ff", firstPresentation("#ff8800", blue));
        assertEquals("#0000FF", firstPresentation("#FF8800", blue), "Großschreibung bleibt");
        assertEquals("#00f", firstPresentation("#f80", blue), "Kurzform bleibt");
        assertEquals("#0000ffff", firstPresentation("#ff880080", blue), "Alpha-Form bleibt");
        assertEquals("rgb(0, 0, 255)", firstPresentation("rgb(255, 136, 0)", blue));
        assertEquals("rgb(0,0,255)", firstPresentation("rgb(255,136,0)", blue), "Trennzeichen bleiben");
        assertEquals("rgba(0, 0, 255, 1)", firstPresentation("rgba(255, 136, 0, 0.5)", blue));
        assertEquals("rgb(0%, 0%, 100%)", firstPresentation("rgb(100%, 50%, 0%)", blue), "Prozent bleibt");
    }

    @Test
    void transparencyWidensFormatsWithoutAlphaInsteadOfLosingIt() {
        JsonObject halfBlue = color(0.0, 0.0, 1.0, 0.5);
        assertEquals("#0000ff80", firstPresentation("#ff8800", halfBlue));
        assertEquals("rgba(0, 0, 255, 0.5)", firstPresentation("rgb(255, 136, 0)", halfBlue));
    }

    @Test
    void furtherPresentationsOfferOtherFormats() {
        JsonObject info = infoFor("#ff8800");
        JsonArray presentations = provider.colorPresentations(URI, color(1, 0.5, 0, 1), info.getAsJsonObject("range"));
        assertTrue(presentations.size() >= 2);
        boolean rgb = false;
        for (int i = 0; i < presentations.size(); i++) {
            rgb |= presentations.get(i).getAsJsonObject().get("label").getAsString().startsWith("rgb(");
        }
        assertTrue(rgb, presentations.toString());
    }

    @Test
    void anEditedLiteralIsDetectedAgainWithThePickedColor() {
        JsonObject info = infoFor("#f80");
        JsonObject edit = provider.colorPresentations(URI, color(0.0, 1.0, 0.0, 1.0), info.getAsJsonObject("range"))
                .get(0).getAsJsonObject().getAsJsonObject("textEdit");
        LspTextLines lines = new LspTextLines(TEXT);
        JsonObject range = edit.getAsJsonObject("range");
        int s = lines.lineStart(range.getAsJsonObject("start").get("line").getAsInt())
                + range.getAsJsonObject("start").get("character").getAsInt();
        int e = lines.lineStart(range.getAsJsonObject("end").get("line").getAsInt())
                + range.getAsJsonObject("end").get("character").getAsInt();
        db.setFileText(URI, TEXT.substring(0, s) + edit.get("newText").getAsString() + TEXT.substring(e));
        JsonObject again = infoFor("#0f0").getAsJsonObject("color");
        assertEquals(0.0, again.get("red").getAsDouble(), 1e-9);
        assertEquals(1.0, again.get("green").getAsDouble(), 1e-9);
        assertEquals(0.0, again.get("blue").getAsDouble(), 1e-9);
    }

    @Test
    void nonColorRangeIsRejected() {
        JsonObject range = new JsonObject();
        range.add("start", NavigationService.position(0, 0));
        range.add("end", NavigationService.position(0, 6));
        assertThrows(IllegalArgumentException.class,
                () -> provider.colorPresentations(URI, color(0, 0, 0, 1), range));
    }
}
