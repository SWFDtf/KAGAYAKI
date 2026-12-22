package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@code #5252}: Inlay-Hinweise für Typen, Assets und Parameter; der Tooltip entsteht erst beim Auflösen.
 */
class InlayHintProviderTest {

    private static final String URI = "file:///proj/main.vjava";

    private static final String SOURCE = "define hp = 10\n"                                  // 0
            + "image sofie happy = \"assets/images/sofie_happy.png\"\n"                      // 1
            + "def addiere(a: Int, b: Int) -> Int = a + b\n"                                 // 2
            + "label start:\n"                                                               // 3
            + "    call addiere(1, 2)\n";                                                    // 4

    @Test
    void firstResponseHasTypeAssetAndParameterHintsWithoutTooltip() {
        InlayHintProvider hints = providerWith(SOURCE);
        JsonArray all = hints.hints(URI, range(0, 0, 5, 0));

        JsonObject typeHint = find(all, 0, 9);
        assertEquals(": Int", typeHint.get("label").getAsString());
        assertEquals(1, typeHint.get("kind").getAsInt());
        assertFalse(typeHint.has("tooltip"), "Erstantwort ohne Tooltip");

        JsonObject assetHint = find(all, 1, 11);
        assertEquals("→ sofie_happy.png", assetHint.get("label").getAsString());

        assertEquals("a:", find(all, 4, 17).get("label").getAsString());
        assertEquals("b:", find(all, 4, 20).get("label").getAsString());
        assertEquals(4, all.size());
    }

    @Test
    void resolveAddsTooltipAndRepeatedRequestsAreIdentical() {
        InlayHintProvider hints = providerWith(SOURCE);
        String first = hints.hints(URI, range(0, 0, 5, 0)).toString();
        assertEquals(first, hints.hints(URI, range(0, 0, 5, 0)).toString(), "deterministisch");

        JsonObject resolved = hints.resolve(find(hints.hints(URI, range(0, 0, 5, 0)), 0, 9));
        JsonObject tooltip = resolved.getAsJsonObject("tooltip");
        assertNotNull(tooltip);
        assertEquals("markdown", tooltip.get("kind").getAsString());
        assertTrue(tooltip.get("value").getAsString().contains("**Typ** `Int` aus dem Literal `10`"),
                tooltip.get("value").getAsString());
    }

    @Test
    void rangeLimitsReturnedHints() {
        InlayHintProvider hints = providerWith(SOURCE);
        JsonArray onlyCall = hints.hints(URI, range(4, 0, 4, 40));
        assertEquals(2, onlyCall.size());
        assertEquals(0, hints.hints(URI, range(3, 0, 3, 40)).size());
    }

    private static InlayHintProvider providerWith(String source) {
        AnalysisDatabase db = new AnalysisDatabase();
        db.setFileText(URI, source);
        return new InlayHintProvider(new ProjectIndex(db));
    }

    private static JsonObject find(JsonArray hints, int line, int character) {
        for (int i = 0; i < hints.size(); i++) {
            JsonObject h = hints.get(i).getAsJsonObject();
            JsonObject p = h.getAsJsonObject("position");
            if (p.get("line").getAsInt() == line && p.get("character").getAsInt() == character) {
                return h;
            }
        }
        throw new AssertionError("kein Hinweis bei " + line + ":" + character + " in " + hints);
    }

    private static JsonObject range(int l1, int c1, int l2, int c2) {
        JsonObject r = new JsonObject();
        r.add("start", NavigationService.position(l1, c1));
        r.add("end", NavigationService.position(l2, c2));
        return r;
    }
}
