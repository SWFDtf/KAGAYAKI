package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5258}: Ein Klick auf {@code "bg/park.png"} öffnet die Datei (Link mit Ziel); eine
 * fehlende Datei erzeugt eine Warnung.
 */
class AssetLinkProviderTest {

    private static final String URI = "file:///ws/main.vjava";
    private static final String TEXT = """
            image bg park = "bg/park.png"
            label start:
                scene bg park
                $ theme = "audio/theme.ogg"
                $ gone = "bg/gone.png"
                "Das ist kein Pfad.png wirklich"
                $ url = "https://example.org/a.png"
                $ plain = "notes.txt"
            """;

    private static final Set<String> EXISTING = Set.of("bg/park.png", "audio/theme.ogg");

    private AnalysisDatabase db;
    private AssetLinkProvider provider;

    @BeforeEach
    void setUp() {
        db = new AnalysisDatabase();
        provider = new AssetLinkProvider(db, path -> EXISTING.contains(path)
                ? AssetLinkProvider.Resolution.found("file:///ws/" + path) : AssetLinkProvider.Resolution.missing());
        db.setFileText(URI, TEXT);
    }

    private static String target(JsonObject link) {
        return link.has("target") ? link.get("target").getAsString() : null;
    }

    @Test
    void clickOnAnExistingAssetOpensTheFile() {
        JsonArray links = provider.links(URI);
        JsonObject park = links.get(0).getAsJsonObject();
        assertEquals("file:///ws/bg/park.png", target(park));
        // Der Link liegt exakt auf dem Pfad innerhalb der Anführungszeichen.
        JsonObject range = park.getAsJsonObject("range");
        assertEquals(0, range.getAsJsonObject("start").get("line").getAsInt());
        assertEquals(17, range.getAsJsonObject("start").get("character").getAsInt());
        assertEquals(28, range.getAsJsonObject("end").get("character").getAsInt());
        assertEquals("file:///ws/audio/theme.ogg", target(links.get(1).getAsJsonObject()));
    }

    @Test
    void missingAssetHasNoTargetAndProducesAWarning() {
        JsonArray links = provider.links(URI);
        assertEquals(3, links.size(), "park, theme, gone — Fließtext, URL und .txt sind keine Asset-Links");
        JsonObject gone = links.get(2).getAsJsonObject();
        assertFalse(gone.has("target"));
        assertTrue(gone.get("tooltip").getAsString().contains("bg/gone.png"));

        List<AnalysisDatabase.Diagnostic> warnings = provider.warnings(URI);
        assertEquals(1, warnings.size(), warnings.toString());
        AnalysisDatabase.Diagnostic w = warnings.get(0);
        assertEquals(AnalysisDatabase.Severity.WARNING, w.severity());
        assertEquals(AssetLinkProvider.MISSING_CODE, w.code());
        assertTrue(w.message().contains("bg/gone.png"));
        assertEquals(5, w.line(), "Zeile der fehlenden Datei (1-basiert)");
    }

    @Test
    void imageDeclarationsAreNotReportedTwice() {
        AssetLinkProvider none = new AssetLinkProvider(db, path -> AssetLinkProvider.Resolution.missing());
        List<AnalysisDatabase.Diagnostic> warnings = none.warnings(URI);
        assertEquals(2, warnings.size(), "theme und gone, nicht die image-Zeile: " + warnings);
        assertFalse(warnings.stream().anyMatch(w -> w.line() == 1));
    }

    @Test
    void withoutWorkspaceNothingIsVerifiable() {
        AssetLinkProvider none = new AssetLinkProvider(db, path -> AssetLinkProvider.Resolution.unverifiable());
        assertTrue(none.warnings(URI).isEmpty());
        JsonArray links = none.links(URI);
        assertEquals(3, links.size());
        assertFalse(links.get(0).getAsJsonObject().has("target"));
    }

    @Test
    void diagnosticsProviderPublishesTheWarningNextToImageDiagnostics() {
        ProjectIndex index = new ProjectIndex(db);
        DiagnosticsProvider diagnostics = new DiagnosticsProvider(db, index, path -> EXISTING.contains(path));
        diagnostics.assetLinks(provider);
        List<AnalysisDatabase.Diagnostic> all = diagnostics.compute(URI);
        assertEquals(1, all.stream().filter(d -> AssetLinkProvider.MISSING_CODE.equals(d.code())).count());
        assertEquals(0, all.stream().filter(d -> "ASSET_MISSING".equals(d.code())).count());
    }

    @Test
    void assetPathHeuristicAcceptsPathsAndRejectsProse() {
        assertTrue(AssetLinkProvider.looksLikeAssetPath("bg/park.png"));
        assertTrue(AssetLinkProvider.looksLikeAssetPath("park.PNG"));
        assertTrue(AssetLinkProvider.looksLikeAssetPath("audio/a-b_c.ogg"));
        assertFalse(AssetLinkProvider.looksLikeAssetPath("Hallo Welt.png"));
        assertFalse(AssetLinkProvider.looksLikeAssetPath("https://x/a.png"));
        assertFalse(AssetLinkProvider.looksLikeAssetPath("bg/"));
        assertFalse(AssetLinkProvider.looksLikeAssetPath(".png"));
        assertFalse(AssetLinkProvider.looksLikeAssetPath("readme.txt"));
        assertFalse(AssetLinkProvider.looksLikeAssetPath(""));
    }
}
