package de.swfdtf.lsp;

import de.swfdtf.parser.VJavaParser;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link SignatureHelpProvider} ({@code #5236}). */
class SignatureHelpProviderTest {

    private static final String DEFS = "def outer(a, b, c = 3):\n    return a\n"
            + "def inner(x: int, y: int = 2, z = \"q\"):\n    return x\nlabel start:\n";

    private static SignatureHelpProvider.Signature at(String call) {
        AnalysisDatabase db = new AnalysisDatabase();
        int cursor = call.indexOf('|');
        String text = DEFS + "    " + call.substring(0, cursor) + call.substring(cursor + 1);
        db.setFileText("/p/a.vjava", text);
        return new SignatureHelpProvider(db).signatureHelp("/p/a.vjava", DEFS.length() + 4 + cursor).orElse(null);
    }

    @Test
    void nestedCallsShowTheInnermostSignature() {
        for (String call : List.of("$ r = outer(1, inner(3, |), 4)", "$ r = outer(1, inner(3, |",
                "$ r = outer(1, inner(3, |\n    jump start\n")) {
            SignatureHelpProvider.Signature s = at(call);
            assertEquals("inner(x: int, y: int = 2, z = \"q\")", s.label(), call);
            assertEquals(1, s.activeParameter(), call);
            assertEquals(List.of("x: int", "y: int = 2", "z = \"q\""), s.parameters(), call);
        }
    }

    @Test
    void outerSignatureReturnsAfterTheInnerCallIsClosed() {
        SignatureHelpProvider.Signature s = at("$ r = outer(1, inner(3, 4), |)");
        assertEquals("outer(a, b, c = 3)", s.label());
        assertEquals(2, s.activeParameter());
        assertEquals(0, at("$ r = outer((1, |2))").activeParameter(), "Klammerausdruck ist kein Aufruf");
        assertEquals(1, at("$ r = outer([1, 2], [3, |").activeParameter());
    }

    @Test
    void namedArgumentsSelectTheirParameter() {
        assertEquals(2, at("$ r = inner(1, z=|)").activeParameter());
        assertEquals(1, at("$ r = outer(1, inner(y=5|").activeParameter() + 0);
        assertEquals(-1, at("$ r = inner(nope=|").activeParameter());
        assertTrue(at("$ r = 1|") == null);
    }

    @Test
    void nestedCallsInParseableVJavaShowTheInnermostSignature() {
        String text = "def aussen(a, b):\n    return a\ndef innen(x, y):\n    return x\n"
                + "label kampf(gegner, hp = 10):\n    return\n"
                + "label start:\n    $ r = aussen(1, innen(2, 3))\n    call kampf(innen(1, 2), 5)\n";
        VJavaParser.parse(Path.of("/p/a.vjava"), text);
        AnalysisDatabase db = new AnalysisDatabase();
        db.setFileText("/p/a.vjava", text);
        SignatureHelpProvider provider = new SignatureHelpProvider(db);
        SignatureHelpProvider.Signature inner = provider
                .signatureHelp("/p/a.vjava", text.indexOf("3))")).orElseThrow();
        assertEquals("innen(x, y)", inner.label());
        assertEquals(1, inner.activeParameter());
        SignatureHelpProvider.Signature label = provider
                .signatureHelp("/p/a.vjava", text.indexOf(", 5)") + 2).orElseThrow();
        assertEquals("kampf(gegner, hp = 10)", label.label());
        assertEquals(1, label.activeParameter());
    }

    @Test
    void labelCallsAreSupported() {
        AnalysisDatabase db = new AnalysisDatabase();
        String text = "label kampf(gegner, hp = 10):\n    return\nlabel start:\n    call kampf(1, ";
        db.setFileText("/p/a.vjava", text);
        SignatureHelpProvider.Signature s = new SignatureHelpProvider(db)
                .signatureHelp("/p/a.vjava", text.length()).orElseThrow();
        assertEquals("kampf(gegner, hp = 10)", s.label());
        assertEquals(1, s.activeParameter());
    }
}
