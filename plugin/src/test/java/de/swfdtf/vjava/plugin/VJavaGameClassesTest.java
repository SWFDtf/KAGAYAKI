package de.swfdtf.vjava.plugin;

import com.intellij.codeInsight.navigation.actions.GotoDeclarationAction;
import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiErrorElement;
import com.intellij.psi.codeStyle.CodeStyleManager;
import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import de.swfdtf.vjava.plugin.highlighting.VJavaSyntaxHighlighter;
import de.swfdtf.vjava.plugin.lang.VJavaLexer;
import de.swfdtf.vjava.plugin.lang.VJavaTokenTypes;

import java.util.List;

/** Own game classes: completion of {@code @VJava} methods, jump to the Java file, {@code @Java import} colors. */
public class VJavaGameClassesTest extends BasePlatformTestCase {

    private static final String JAVA = """
            public class Kampf {
                // @VJava public int auskommentiert() { return 0; }
                @VJava public int angriff(int schaden, String ziel) { return schaden; }
                @VJava
                public static String gruss() { return "@VJava int nicht()"; }
                public int geheim() { return 1; }
            }
            """;

    @Override
    protected void setUp() throws Exception {
        super.setUp();
        myFixture.addFileToProject("kampf/Kampf.java", JAVA);
    }

    private void project(String script) {
        myFixture.configureByText("main.vjava", "@Java import {kampf.Kampf}\nlabel start:\n" + script);
    }

    public void testCompletesOnlyVJavaMethods() {
        project("    $ x = Kampf.<caret>\n");
        myFixture.completeBasic();
        List<String> names = myFixture.getLookupElementStrings();
        assertSameElements(names, "angriff", "gruss");
    }

    public void testResolvesObjectsCreatedWithNew() {
        project("    $ wolf = new Kampf()\n    $ x = wolf.angr<caret>iff(1, \"a\")\n");
        assertEquals("Kampf.java", target().getContainingFile().getName());
    }

    public void testImportLineParsesAndSurvivesReformat() {
        project("    \"a\"\n");
        assertNull(PsiTreeUtil.findChildOfType(myFixture.getFile(), PsiErrorElement.class));
        WriteCommandAction.runWriteCommandAction(getProject(), () -> {
            CodeStyleManager.getInstance(getProject()).reformat(myFixture.getFile());
        });
        assertTrue(myFixture.getFile().getText().startsWith("@Java import {kampf.Kampf}\n"));
    }

    public void testCompletesOnObjectsAndInTexts() {
        project("    $ wolf = Kampf()\n    $ wolf.an<caret>\n");
        myFixture.completeBasic();
        assertTrue(myFixture.getEditor().getDocument().getText().contains("wolf.angriff()"));
        project("    \"Hallo [Kampf.gru<caret>]\"\n");
        myFixture.completeBasic();
        assertTrue(myFixture.getEditor().getDocument().getText().contains("[Kampf.gruss()]"));
    }

    public void testJumpsToMethodAndClass() {
        project("    $ x = Kampf.angr<caret>iff(1, \"a\")\n");
        PsiElement method = target();
        assertEquals("Kampf.java", method.getContainingFile().getName());
        assertEquals(JAVA.indexOf("angriff"), method.getTextOffset());
        project("    $ x = Kam<caret>pf.gruss()\n");
        assertEquals("Kampf.java", target().getContainingFile().getName());
    }

    private PsiElement target() {
        PsiElement element = GotoDeclarationAction.findTargetElement(getProject(), myFixture.getEditor(),
                myFixture.getCaretOffset());
        assertNotNull(element);
        return element;
    }

    public void testHighlightsJavaImport() {
        VJavaLexer lexer = new VJavaLexer();
        lexer.start("@Java import {Kampf}\n");
        assertEquals(VJavaTokenTypes.ANNOTATION, lexer.getTokenType());
        VJavaSyntaxHighlighter highlighter = new VJavaSyntaxHighlighter();
        lexer.advance();
        lexer.advance();
        assertEquals("import", lexer.getTokenText());
        assertEquals("VJAVA_KEYWORD", highlighter.getTokenHighlights(lexer.getTokenType())[0].getExternalName());
    }
}
