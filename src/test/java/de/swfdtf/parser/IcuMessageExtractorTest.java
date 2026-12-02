package de.swfdtf.parser;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #2648}: Der Export einer {@code tl/pl/}-Vorlage enthält für ICU-Plural-Konstrukte
 * automatisch die vier polnischen Pluralzweige {@code one}, {@code few}, {@code many}, {@code other}; verschachtelte
 * {@code select}/{@code plural}-Fälle werden sauber zerlegt.
 */
class IcuMessageExtractorTest {

    private static final String NESTED = "{gender, select, female {Sie hat {n, plural, one {# Apfel} "
            + "other {# Äpfel}}} male {Er hat {n, plural, one {# Apfel} other {# Äpfel}}} other {Es hat Äpfel}}";

    private static IcuMessageCompiler.PluralArg firstPlural(List<IcuMessageCompiler.Node> nodes) {
        for (IcuMessageCompiler.Node n : nodes) {
            if (n instanceof IcuMessageCompiler.PluralArg p) {
                return p;
            }
        }
        throw new AssertionError("kein Plural in " + nodes);
    }

    @Test
    void polishTemplateContainsAllFourPluralBranches(@TempDir Path root) throws IOException {
        Files.writeString(root.resolve("script.vjava"), """
                define lena = Character("Lena")
                default apples = 3

                label start:
                    lena "Du hast {apples, plural, one {# Apfel} other {# Äpfel}} gesammelt."
                    "Ohne Plural."
                    return
                """, StandardCharsets.UTF_8);

        VJavaAst.ProjectAst project = ProjectScanner.scan(root);
        String template = VJavaLocalizationBridge.extractTranslationTemplate(project, "pl");

        VJavaAst.ScriptFileAst parsed = VJavaParser.parse(Path.of("tl/pl/generated.vjava"), template);
        assertEquals(2, parsed.translations().size(), template);
        VJavaAst.TranslateEntry plural = parsed.translations().get(0).entries().get(0);
        assertEquals("Du hast {apples, plural, one {# Apfel} other {# Äpfel}} gesammelt.", plural.originalText());
        String translated = plural.translatedText();
        for (String branch : List.of("one {", "few {", "many {", "other {")) {
            assertTrue(translated.contains(branch), branch + " fehlt in: " + translated);
        }
        assertEquals("{apples, plural, one {} few {} many {} other {}}", translated);
        IcuMessageCompiler.PluralArg compiled = firstPlural(
                IcuMessageCompiler.compile(translated, Locale.forLanguageTag("pl")).nodes());
        assertEquals(Set.of("one", "few", "many", "other"), compiled.cases().keySet());
        assertEquals("", parsed.translations().get(1).entries().get(0).translatedText(),
                "Texte ohne ICU bleiben leer");
    }

    @Test
    void nestedSelectAndPluralAreDecomposedIntoPerCategorySlots() {
        List<IcuMessageExtractor.Slot> slots = IcuMessageExtractor.decompose(NESTED, "pl");
        List<String> paths = slots.stream().map(IcuMessageExtractor.Slot::path).toList();
        assertEquals(List.of(
                "gender=female/n:one", "gender=female/n:few", "gender=female/n:many", "gender=female/n:other",
                "gender=male/n:one", "gender=male/n:few", "gender=male/n:many", "gender=male/n:other",
                "gender=other"), paths.stream().filter(p -> !p.equals("gender=female") && !p.equals("gender=male"))
                .toList());
        IcuMessageExtractor.Slot few = slots.stream().filter(s -> s.path().equals("gender=male/n:few")).findFirst()
                .orElseThrow();
        assertTrue(few.addedForTarget());
        assertEquals("", few.sourceText());
        IcuMessageExtractor.Slot one = slots.stream().filter(s -> s.path().equals("gender=female/n:one")).findFirst()
                .orElseThrow();
        assertEquals("# Apfel", one.sourceText());
        assertTrue(!one.addedForTarget());

        String skeleton = IcuMessageExtractor.skeleton(NESTED, "pl");
        IcuMessageCompiler.CompiledMessage compiled = IcuMessageCompiler.compile(skeleton, Locale.forLanguageTag("pl"));
        IcuMessageCompiler.SelectArg select = (IcuMessageCompiler.SelectArg) compiled.nodes().get(0);
        assertEquals(Set.of("female", "male", "other"), select.cases().keySet());
        assertEquals(Set.of("one", "few", "many", "other"), firstPlural(select.cases().get("female")).cases().keySet());
        assertEquals(Set.of("one", "few", "many", "other"), firstPlural(select.cases().get("male")).cases().keySet());
    }

    @Test
    void skeletonFollowsTargetLanguageAndKeepsExactSelectorsAndOffset() {
        String source = "{n, plural, offset:1 =0 {keine} one {# Gast} other {# Gäste}}";
        assertEquals("{n, plural, offset:1 =0 {} one {} few {} many {} other {}}",
                IcuMessageExtractor.skeleton(source, "ru"));
        assertEquals("{n, plural, offset:1 =0 {} other {}}", IcuMessageExtractor.skeleton(source, "ja"));
        assertEquals("{n, plural, offset:1 =0 {} zero {} one {} two {} few {} many {} other {}}",
                IcuMessageExtractor.skeleton(source, "ar"));
        assertEquals("{n, selectordinal, one {} two {} few {} other {}}",
                IcuMessageExtractor.skeleton("{n, selectordinal, one {#st} other {#th}}", "en"));
        assertEquals("", IcuMessageExtractor.skeleton("Kein {b}Plural{/b} hier", "pl"));
        assertEquals(List.of(), IcuMessageExtractor.findExpressions("{{ Escape }} und {b}Tag{/b}"));
    }
}
