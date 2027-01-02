package de.swfdtf.tools;

import de.swfdtf.parser.GrammarMacros;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.state.LocalizationManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2724 #2726 #2736 #2737 #2738 #2746 #2760 #2764 #2787}. */
class Chapter9MacrosAndImportTest {

    @TempDir
    Path dir;

    @Test
    void elisionAndContraction() {
        Map<String, Object> values = Map.of("item", "épée", "other", "bouclier");
        assertEquals("de l'épée", GrammarMacros.elide("{elision, fr, \"de\", [item]}", values::get));
        assertEquals("du bouclier", GrammarMacros.elide("{elision, fr, \"de\", [other]}", values::get));
        assertEquals("nell'acqua",
                GrammarMacros.elide("{elision, it, \"in\", [x]}", x -> "x".equals(x) ? "acqua" : null));
    }

    @Test
    void nestedQuotesDifferPerLanguage() {
        List<String> results = Stream.of("de", "en", "fr", "ja", "pl")
                .map(language -> GrammarMacros.quotes("{q}a{q}b{/q}c{/q}", language)).toList();
        assertEquals("„a‚b‘c“", results.get(0));
        assertEquals(5, results.stream().distinct().count(), results.toString());
    }

    @Test
    void shortTabIsReportedWhileTheDialogueBoxAccepts() {
        assertEquals(1, WidgetBudgetPolicy.check("TabButton", "Optionen..", "Einstellungen!").size());
        assertTrue(WidgetBudgetPolicy.check("DialogBox", "Optionen..", "Einstellungen!").isEmpty());
    }

    @Test
    void arbRoundTripKeepsPlaceholdersAndDescriptions() {
        String vjava = "translate english strings:\n    # Knopf im Menü\n    old \"{n, plural, one {# Tag} "
                + "other {# Tage}} [name]\"\n    new \"{n, plural, one {# day} other {# days}} [name] \\\"x\\\"\"\n";
        String arb = ArbBridge.toArb(vjava, "en");
        assertTrue(arb.contains("\"description\": \"Knopf im Menü\""), arb);
        assertEquals(vjava, ArbBridge.toVJava(arb, "english"));
    }

    @Test
    void hiddenCharactersAreLocatedAndFixed() throws IOException {
        Files.writeString(dir.resolve("main.vjava"), "label start:\r\n    \"a\u200Bb u\u0308\"\r\n");
        List<String> findings = HiddenCharSanitizer.run(dir, false);
        assertTrue(findings.contains("main.vjava: U+200B in Zeile 2, Spalte 7"), findings.toString());
        HiddenCharSanitizer.run(dir, true);
        assertTrue(HiddenCharSanitizer.run(dir, false).isEmpty());
        assertEquals("label start:\n    \"ab \u00FC\"\n", Files.readString(dir.resolve("main.vjava")));
    }

    @Test
    void linterReportsCurrencyAndRedundantBranches() throws IOException {
        Files.writeString(dir.resolve(".vjavalint.json"), "{\"convertCurrencySymbol\": true}");
        Files.writeString(dir.resolve("main.vjava"), "label start:\n    \"Hallo\"\n    return\n");
        Files.createDirectories(dir.resolve("tl/deutsch"));
        Files.writeString(dir.resolve("tl/deutsch/a.vjava"), "translate deutsch strings:\n"
                + "    old \"It costs $50\"\n    new \"Das kostet $50\"\n"
                + "    old \"cat\"\n    new \"{n, plural, one {Katze} other {Katze}}\"\n");
        List<String> codes = VJavaLinter.lint(ProjectScanner.scan(dir)).issues().stream()
                .map(VJavaLinter.LintIssue::code).toList();
        assertTrue(codes.contains("LOC_UNCONVERTED_FORMAT") && codes.contains("REDUNDANT_ICU_BRANCHES"),
                codes.toString());
    }

    @Test
    void regionalOverlayFallsBackToTheParentLanguage() {
        LocalizationManager manager = new LocalizationManager("english");
        manager.registerTranslation("de", "street", "Straße");
        manager.registerTranslation("de", "house", "Haus");
        manager.registerTranslation("de_CH", "street", "Strasse");
        manager.setLanguage("de_CH");
        assertEquals("Strasse", manager.translateUi("street", "street"));
        assertEquals("Haus", manager.translateUi("house", "house"));
    }
}
