package de.swfdtf.vjava.plugin;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.intellij.codeInsight.daemon.impl.HighlightInfo;
import com.intellij.lang.annotation.HighlightSeverity;
import com.intellij.lang.injection.InjectedLanguageManager;
import com.intellij.openapi.editor.colors.TextAttributesKey;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiErrorElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import de.swfdtf.tools.VJavaColorThemes;
import de.swfdtf.vjava.plugin.highlighting.VJavaSyntaxHighlighter;
import de.swfdtf.vjava.plugin.lang.VJavaLexer;
import de.swfdtf.vjava.plugin.lang.VJavaTokenTypes;
import de.swfdtf.vjava.plugin.psi.VJavaJavaBlockElement;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Comprehensive verification of:
 * <ul>
 *   <li>All vJava 1.1, 3D stage ({@code object3d}/{@code room3d}/{@code explore3d}/{@code @figure}),
 *       Typed Core, and DSL constructs lexing &amp; parsing without errors</li>
 *   <li>Semantic highlighting differentiation (labels, speakers, attributes, variables, parameters, types,
 *       properties, {@code @deprecated}, {@code ///} doc comments)</li>
 *   <li>AST-based rich-text sub-highlighting and error isolation (unclosed strings/tags)</li>
 *   <li>Java 21 {@code MultiHostInjector} inside {@code @->{ … }<<} blocks</li>
 *   <li>Large-file performance (5,000 lines)</li>
 *   <li>WCAG 2.2 AA contrast (&ge; 4.5:1) &amp; Multi-IDE bundle validity (TextMate, VS Code, Tree-sitter)</li>
 * </ul>
 */
public class VJavaHighlightingAndMultiIdeTest extends BasePlatformTestCase {

    private static final String FULL_SHOWCASE = """
            // vJava 1.1 + 3D + Core Showcase
            config:
                title = "Showcase"
            startup:
                min_duration = 1.5
            theme dark:
                --surface "#161b22"

            define lena = Character("Lena", color="#58a6ff")
            define MAX_HP = 100
            default punkte = 3

            image bg_hof = path"assets/bg/hof.png"
            object3d tor:
                box 2 3 1
                texture "tex/stein.png"
                on_click jump ende
            room3d welt:
                sky3d "#9cc8ee"
                sun3d direction 0.4 -0.7 -0.5 color "#ffe2b8" strength 1.1 shadows on ambient "#78809a"
                floor 20 20 color "#7d8570"
                spawn3d tor_1 tor at 0 0 -5
            transform schweben:
                ypos 500
                easeinout 1.0 ypos 480
                repeat
            screen hud(titel):
                flexbox direction "column" gap 8:
                    text "[titel]" size 24
                    @media (orientation: portrait):
                        gap 4

            record Item(name: String, wert: Int)

            @pure
            def bonus(basis: Int) -> Int = basis + 25

            :: Zwei-Zeilen-Java-Header
            @->{
                import java.util.List;
                public static int doubleVal(int x) { return x * 2; }
            }<<

            /// Haupteinstieg. @param ziel Ziel-Label [[ende]]
            label start(ziel):
                scene bg_hof with dissolve(0.5)
                show lena happy at schweben
                spawn3d @figure at 0 0 -3
                lena happy "Hi [ziel]! [beat 300ms]{color=#58a6ff}Mut{/color} [[codex:tor|Tor]] {punkte, plural, one {1} other {#}}"
                let pattern = regex"\\d{1,3}[a-z]+"
                let rawText = r"keine {b} tags [hier]"
                let multi = \"\"\"
                    Mehrzeiliger Text
                    mit {b}Tag{/b}
                    \"\"\"
                $ punkte += bonus(MAX_HP)
                jump old_end
                explore3d third

            label old_end:  # @deprecated use ende
                jump ende

            label ende:
                return
            """;

    public void testAllNewLanguageConstructsLexAndParseCleanly() throws IOException {
        VJavaLexer lexer = new VJavaLexer();
        lexer.start(FULL_SHOWCASE);
        while (lexer.getTokenType() != null) {
            assertNotSame("Unexpected BAD_CHARACTER at '" + lexer.getTokenText() + "'",
                    VJavaTokenTypes.BAD_CHARACTER, lexer.getTokenType());
            lexer.advance();
        }
        PsiFile psi = myFixture.configureByText("showcase.vjava", FULL_SHOWCASE);
        assertEquals(FULL_SHOWCASE, psi.getText());
        assertEmpty("Parser errors in showcase",
                new ArrayList<>(PsiTreeUtil.findChildrenOfType(psi, PsiErrorElement.class)));

        // Verify real 2d-dem and 3d-dem scripts also parse cleanly without BAD_CHARACTER or PsiErrorElement
        Path root = Path.of(System.getProperty("kagayaki.root"));
        int checked = 0;
        for (String dir : List.of("2d-dem", "3d-dem")) {
            Path p = root.resolve(dir);
            if (!Files.isDirectory(p)) {
                continue;
            }
            try (Stream<Path> walk = Files.walk(p)) {
                for (Path file : walk.filter(f -> f.toString().endsWith(".vjava")
                        && !f.toString().contains("/build/")).sorted().toList()) {
                    String src = Files.readString(file, StandardCharsets.UTF_8);
                    lexer.start(src);
                    while (lexer.getTokenType() != null) {
                        assertNotSame(file + ": BAD_CHARACTER '" + lexer.getTokenText() + "'",
                                VJavaTokenTypes.BAD_CHARACTER, lexer.getTokenType());
                        lexer.advance();
                    }
                    PsiFile parsed = myFixture.configureByText(file.getFileName().toString(), src);
                    assertEmpty(file + ": PsiErrorElements",
                            new ArrayList<>(PsiTreeUtil.findChildrenOfType(parsed, PsiErrorElement.class)));
                    checked++;
                }
            }
        }
        assertTrue("2d-dem/3d-dem scripts checked: " + checked, checked >= 6);
    }

    public void testSemanticHighlightingDistinguishesSymbols() {
        myFixture.configureByText("semantic.vjava", FULL_SHOWCASE);
        List<HighlightInfo> infos = myFixture.doHighlighting(HighlightSeverity.INFORMATION);

        assertHasKey(infos, "start", VJavaSyntaxHighlighter.LABEL_DECLARATION);
        assertHasKey(infos, "old_end", VJavaSyntaxHighlighter.LABEL_REFERENCE);
        assertHasKey(infos, "lena", VJavaSyntaxHighlighter.CHARACTER_SPEAKER);
        assertHasKey(infos, "happy", VJavaSyntaxHighlighter.SPRITE_ATTRIBUTE);
        assertHasKey(infos, "hud", VJavaSyntaxHighlighter.SCREEN_NAME);
        assertHasKey(infos, "schweben", VJavaSyntaxHighlighter.TRANSFORM_NAME);
        assertHasKey(infos, "Item", VJavaSyntaxHighlighter.TYPE_NAME);
        assertHasKey(infos, "basis", VJavaSyntaxHighlighter.PARAMETER);
        assertHasKey(infos, "MAX_HP", VJavaSyntaxHighlighter.CONSTANT);
        assertHasKey(infos, "punkte", VJavaSyntaxHighlighter.MUTABLE_VARIABLE);
        assertHasKey(infos, "bonus", VJavaSyntaxHighlighter.FUNCTION_DECLARATION);
        assertHasKey(infos, "bonus", VJavaSyntaxHighlighter.FUNCTION_CALL);
        assertHasKey(infos, "title", VJavaSyntaxHighlighter.PROPERTY_KEY);
        assertHasKey(infos, "old_end", VJavaSyntaxHighlighter.DEPRECATED_SYMBOL);
        assertHasKey(infos, "@param", VJavaSyntaxHighlighter.DOC_COMMENT_TAG);
        assertHasKey(infos, "[[ende]]", VJavaSyntaxHighlighter.DOC_COMMENT_LINK);
    }

    public void testInlineStringAstHighlightingAndErrorIsolation() {
        String script = """
                define e = Character("Eileen")
                default items = 2
                label start:
                    e "Wert [items[0]] {color=#58a6ff}Mut{/color} [beat 400ms] [[codex:lore|Lore]] {items, plural, one {1} other {#}}"
                    let rx = r"raw {unclosed [regex"
                    e "Kaputt {b}ohne Ende"
                    e "Offener String beim Tippen
                    $ items += 1
                    return
                """;
        myFixture.configureByText("strings.vjava", script);
        List<HighlightInfo> all = myFixture.doHighlighting();

        assertHasKey(all, "{color=", VJavaSyntaxHighlighter.MARKUP_TAG);
        assertHasKey(all, "#58a6ff", VJavaSyntaxHighlighter.HEX_COLOR);
        assertHasKey(all, "{/color}", VJavaSyntaxHighlighter.MARKUP_TAG);
        assertHasKey(all, "[beat 400ms]", VJavaSyntaxHighlighter.DIALOGUE_BEAT);
        assertHasKey(all, "[[codex:lore|Lore]]", VJavaSyntaxHighlighter.CODEX_LINK);
        assertHasKey(all, "plural", VJavaSyntaxHighlighter.ICU_KEYWORD);

        // Unclosed {b} emits a localized warning on {b} only, while raw r"..." emits NO warning
        List<HighlightInfo> warnings = all.stream()
                .filter(h -> h.getSeverity() == HighlightSeverity.WARNING)
                .toList();
        assertTrue("Expected localized warning for unclosed {b}",
                warnings.stream().anyMatch(w -> "{b}".equals(w.getText())
                        && w.getDescription().contains("{b}")));
        assertFalse("Raw string r\"...\" must not emit markup warnings",
                warnings.stream().anyMatch(w -> w.getDescription().contains("{unclosed")));

        // Error isolation: unclosed string on previous line must NOT swallow '$ items += 1' on next line
        assertHasKey(all, "items", VJavaSyntaxHighlighter.MUTABLE_VARIABLE);
    }

    public void testJava21LanguageInjection() {
        String script = """
                :: Hilfsmethoden @->{
                    import java.util.List;
                    public static int add(int a, int b) {
                        return a + b;
                    }
                }<<
                label start:
                    @->{
                        state.set("sum", add(1, 2));
                    }<<
                    return
                """;
        PsiFile file = myFixture.configureByText("injected.vjava", script);
        List<VJavaJavaBlockElement> blocks = new ArrayList<>(
                PsiTreeUtil.findChildrenOfType(file, VJavaJavaBlockElement.class));
        assertEquals(2, blocks.size());

        InjectedLanguageManager ilm = InjectedLanguageManager.getInstance(getProject());
        for (VJavaJavaBlockElement block : blocks) {
            var injected = ilm.getInjectedPsiFiles(block);
            assertNotNull("Expected Java 21 injection in " + block.getText(), injected);
            assertFalse("Expected non-empty Java 21 injection", injected.isEmpty());
            assertEquals("JAVA", injected.get(0).first.getLanguage().getID());
        }
    }

    public void testLargeFileHighlightingPerformance() {
        StringBuilder sb = new StringBuilder();
        sb.append("define hero = Character(\"Hero\", color=\"#58a6ff\")\n");
        sb.append("default score = 0\n");
        for (int i = 0; i < 1250; i++) {
            sb.append("label scene_").append(i).append(":\n");
            sb.append("    hero \"Line ").append(i).append(" with [score] and {b}bold{/b}.\"\n");
            sb.append("    $ score += 1\n");
            sb.append("    jump scene_").append(i + 1).append('\n');
        }
        sb.append("label scene_1250:\n    return\n");

        myFixture.configureByText("large_5000_lines.vjava", sb.toString());
        long start = System.nanoTime();
        List<HighlightInfo> infos = myFixture.doHighlighting();
        long elapsedMs = (System.nanoTime() - start) / 1_000_000L;
        System.out.println("Large 5,000-line highlighting took " + elapsedMs + " ms (" + infos.size() + " infos)");
        assertFalse(infos.isEmpty());
        assertTrue("Highlighting 5,000 lines took too long: " + elapsedMs + " ms", elapsedMs < 5_000);
    }

    public void testWcagContrastAndMultiIdeBundles() throws Exception {
        // 1. Check IntelliJ colorSchemes (VJavaDefault.xml against #FFFFFF/#F4F3EF, VJavaDarcula.xml against #1E1F22)
        checkXmlContrast(Path.of("src/main/resources/colorSchemes/VJavaDefault.xml"), "#FFFFFF", "#F4F3EF");
        checkXmlContrast(Path.of("src/main/resources/colorSchemes/VJavaDarcula.xml"), "#1E1F22", "#0D0E15");

        // 2. Check VS Code themes WCAG contrast & JSON validity
        checkVsCodeTheme(Path.of("multi-ide/vscode/themes/kagayaki-dark.json"));
        checkVsCodeTheme(Path.of("multi-ide/vscode/themes/kagayaki-light.json"));

        // 3. Validate shared TextMate grammar JSON & repository keys
        JsonObject tm = JsonParser.parseString(
                Files.readString(Path.of("multi-ide/shared/vjava.tmLanguage.json"), StandardCharsets.UTF_8))
                .getAsJsonObject();
        assertEquals("source.vjava", tm.get("scopeName").getAsString());
        JsonObject repo = tm.getAsJsonObject("repository");
        for (String required : List.of("java_block", "doc_comment", "quasi_string", "multiline_string",
                "string", "icu_block", "interpolation", "markup_tag", "declaration", "keyword", "builtin_type")) {
            assertTrue("Missing TextMate repository rule: " + required, repo.has(required));
        }

        // 4. Validate VS Code package.json & Tree-sitter files exist
        JsonObject pkg = JsonParser.parseString(
                Files.readString(Path.of("multi-ide/vscode/package.json"), StandardCharsets.UTF_8))
                .getAsJsonObject();
        assertEquals("vjava-language", pkg.get("name").getAsString());
        assertTrue(Files.exists(Path.of("multi-ide/vscode/extension.js")));
        assertTrue(Files.exists(Path.of("multi-ide/tree-sitter/grammar.js")));
        assertTrue(Files.exists(Path.of("multi-ide/tree-sitter/queries/highlights.scm")));
        assertTrue(Files.exists(Path.of("multi-ide/tree-sitter/queries/injections.scm")));
        assertTrue(Files.exists(Path.of("multi-ide/neovim/lua/kagayaki_vjava/init.lua")));
        assertTrue(Files.exists(Path.of("multi-ide/textmate/info.plist")));
    }

    // -----------------------------------------------------------------------------------------------------------------

    private static void assertHasKey(List<HighlightInfo> infos, String text, TextAttributesKey key) {
        String targetAttr = key.getExternalName();
        boolean matched = infos.stream().anyMatch(h ->
                text.equals(h.getText())
                        && h.forcedTextAttributesKey != null
                        && targetAttr.equals(h.forcedTextAttributesKey.getExternalName()));
        assertTrue("Expected '" + text + "' highlighted with " + targetAttr, matched);
    }

    private static void checkXmlContrast(Path xmlPath, String... backgrounds) throws Exception {
        var doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(xmlPath.toFile());
        NodeList opts = doc.getElementsByTagName("option");
        int checked = 0;
        for (int i = 0; i < opts.getLength(); i++) {
            Element el = (Element) opts.item(i);
            if ("FOREGROUND".equals(el.getAttribute("name"))) {
                String fg = "#" + el.getAttribute("value");
                for (String bg : backgrounds) {
                    double ratio = VJavaColorThemes.contrastRatio(fg, bg);
                    assertTrue(xmlPath + " color " + fg + " on " + bg + " contrast " + ratio + " < 4.5",
                            ratio >= VJavaColorThemes.WCAG_AA_NORMAL_TEXT);
                }
                checked++;
            }
        }
        assertTrue(xmlPath + " foreground count: " + checked, checked >= 20);
    }

    private static void checkVsCodeTheme(Path themePath) throws IOException {
        JsonObject theme = JsonParser.parseString(Files.readString(themePath, StandardCharsets.UTF_8))
                .getAsJsonObject();
        String bg = theme.getAsJsonObject("colors").get("editor.background").getAsString();
        for (Map.Entry<String, JsonElement> e : theme.getAsJsonObject("semanticTokenColors").entrySet()) {
            if (e.getValue().isJsonObject() && e.getValue().getAsJsonObject().has("foreground")) {
                String fg = e.getValue().getAsJsonObject().get("foreground").getAsString();
                double ratio = VJavaColorThemes.contrastRatio(fg, bg);
                assertTrue(themePath + " semantic " + e.getKey() + " (" + fg + " on " + bg + ") = " + ratio,
                        ratio >= VJavaColorThemes.WCAG_AA_NORMAL_TEXT);
            }
        }
        for (JsonElement el : theme.getAsJsonArray("tokenColors")) {
            JsonObject settings = el.getAsJsonObject().getAsJsonObject("settings");
            if (settings != null && settings.has("foreground")) {
                String fg = settings.get("foreground").getAsString();
                double ratio = VJavaColorThemes.contrastRatio(fg, bg);
                assertTrue(themePath + " token " + fg + " on " + bg + " = " + ratio,
                        ratio >= VJavaColorThemes.WCAG_AA_NORMAL_TEXT);
            }
        }
    }
}
