package de.swfdtf.vjava.plugin;

import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiErrorElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.impl.DebugUtil;
import com.intellij.psi.tree.IElementType;
import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.testFramework.ParsingTestCase;
import de.swfdtf.vjava.plugin.lang.VJavaElementTypes;
import de.swfdtf.vjava.plugin.lang.VJavaParserDefinition;
import de.swfdtf.vjava.plugin.lang.VJavaStubTypes;
import de.swfdtf.vjava.plugin.psi.VJavaNamedDeclaration;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Acceptance test of #5242: the PSI viewer shows correctly nested nodes for all language constructs of the test
 * corpus. The corpus is {@code testData/Constructs.vjava} (every construct once, golden PSI dump in
 * {@code Constructs.txt}) plus all real scripts of the {@code demo} projects. For every corpus file the tree is
 * lossless, free of error elements, structurally well-nested and its node counts equal counts obtained from the raw
 * text without using the parser.
 */
public class VJavaPsiParserTest extends ParsingTestCase {

    public VJavaPsiParserTest() {
        super("", "vjava", new VJavaParserDefinition());
    }

    @Override
    protected String getTestDataPath() {
        return "src/test/testData";
    }

    @Override
    protected boolean skipSpaces() {
        return true;
    }

    @Override
    protected boolean includeRanges() {
        return true;
    }

    /** Golden PSI dump (what the PSI viewer shows) for the all-constructs file. */
    public void testConstructs() throws IOException {
        doTest(true);
    }

    public void testAllConstructsAreNestedCorrectly() throws IOException {
        Path file = Path.of(getTestDataPath(), "Constructs.vjava");
        PsiFile psi = parse(file);
        checkInvariants(file, psi);
        // the shape of the key constructs, spelled out
        PsiElement start = declaration(psi, "label", "start");
        assertNotNull(start);
        assertEquals(psi, start.getParent());
        Collection<PsiElement> menus = nodes(start, VJavaElementTypes.MENU);
        assertEquals(1, menus.size());
        PsiElement menu = menus.iterator().next();
        List<PsiElement> choices = new ArrayList<>(nodes(menu, VJavaElementTypes.MENU_CHOICE));
        assertEquals(4, choices.size());
        assertEquals(VJavaElementTypes.BLOCK, choices.get(0).getParent().getNode().getElementType());
        assertSame(menu, choices.get(0).getParent().getParent());
        assertEquals(1, nodes(menu, VJavaElementTypes.MENU_TIMEOUT).size());
        // the first choice owns its own block with an assignment and a dialogue line
        assertEquals(1, nodes(choices.get(0), VJavaElementTypes.BLOCK).size());
        assertEquals(1, nodes(choices.get(0), VJavaElementTypes.ASSIGNMENT_STATEMENT).size());
        assertEquals(1, nodes(choices.get(0), VJavaElementTypes.DIALOGUE_STATEMENT).size());
        // if/elif/else form one chain
        PsiElement chain = nodes(start, VJavaElementTypes.IF_STATEMENT).iterator().next();
        assertEquals(1, nodes(chain, VJavaElementTypes.IF_BRANCH).size());
        assertEquals(1, nodes(chain, VJavaElementTypes.ELIF_BRANCH).size());
        assertEquals(1, nodes(chain, VJavaElementTypes.ELSE_BRANCH).size());
        // the screen contains widgets, the nested if contains a widget again
        PsiElement hud = declaration(psi, "screen", "hud");
        assertNotNull(hud);
        assertTrue(nodes(hud, VJavaElementTypes.WIDGET_STATEMENT).size() >= 5);
        PsiElement ifInScreen = nodes(hud, VJavaElementTypes.IF_STATEMENT).iterator().next();
        assertTrue(nodes(ifInScreen, VJavaElementTypes.WIDGET_STATEMENT).size() >= 2);
        // java blocks (with and without doc prefix) are single nodes
        assertEquals(2, nodes(psi, VJavaElementTypes.JAVA_BLOCK).size());
    }

    public void testDemoProjectsParseWithoutErrorsAndWithCorrectNesting() throws IOException {
        List<Path> files = new ArrayList<>();
        try (Stream<Path> s = Files.walk(Path.of("..", "demo"))) {
            s.filter(p -> p.toString().endsWith(".vjava") && !p.toString().contains("/build/")).forEach(files::add);
        }
        assertTrue("demo corpus found: " + files, files.size() >= 10);
        int labels = 0;
        int menus = 0;
        for (Path f : files) {
            PsiFile psi = parse(f);
            checkInvariants(f, psi);
            labels += nodes(psi, VJavaStubTypes.LABEL_DECL).size();
            menus += nodes(psi, VJavaElementTypes.MENU).size();
        }
        assertTrue("labels: " + labels, labels >= 20);
        assertTrue("menus: " + menus, menus >= 3);
    }

    // -----------------------------------------------------------------------------------------------------------------

    private PsiFile parse(Path file) throws IOException {
        String text = Files.readString(file, StandardCharsets.UTF_8);
        return createPsiFile(file.getFileName().toString(), text);
    }

    private static Collection<PsiElement> nodes(PsiElement root, IElementType type) {
        List<PsiElement> out = new ArrayList<>();
        collect(root, type, out);
        return out;
    }

    private static void collect(PsiElement e, IElementType type, List<PsiElement> out) {
        for (PsiElement c = e.getFirstChild(); c != null; c = c.getNextSibling()) {
            if (c.getNode().getElementType() == type) {
                out.add(c);
            }
            collect(c, type, out);
        }
    }

    private static PsiElement declaration(PsiFile file, String kind, String name) {
        for (VJavaNamedDeclaration d : PsiTreeUtil.findChildrenOfType(file, VJavaNamedDeclaration.class)) {
            if (kind.equals(d.getKind()) && name.equals(d.getName())) {
                return d;
            }
        }
        return null;
    }

    private void checkInvariants(Path file, PsiFile psi) throws IOException {
        String original = Files.readString(file, StandardCharsets.UTF_8);
        String where = file.toString();
        assertEquals(where + ": tree is lossless", original, psi.getText());
        assertEmpty(where + ": error elements", new ArrayList<>(PsiTreeUtil.findChildrenOfType(psi,
                PsiErrorElement.class)));
        checkNesting(psi, where);
        checkCounts(psi, original, where);
    }

    private void checkNesting(PsiFile psi, String where) {
        for (PsiElement e : PsiTreeUtil.findChildrenOfType(psi, PsiElement.class)) {
            IElementType t = e.getNode().getElementType();
            PsiElement parent = e.getParent();
            IElementType pt = parent.getNode().getElementType();
            if (t == VJavaElementTypes.MENU_CHOICE || t == VJavaElementTypes.MENU_TIMEOUT) {
                assertEquals(where + ": " + t + " sits in a block", VJavaElementTypes.BLOCK, pt);
                assertEquals(where + ": " + t + " belongs to a menu", VJavaElementTypes.MENU,
                        parent.getParent().getNode().getElementType());
            } else if (t == VJavaElementTypes.ELIF_BRANCH || t == VJavaElementTypes.ELSE_BRANCH
                    || t == VJavaElementTypes.IF_BRANCH) {
                assertEquals(where + ": " + t + " belongs to an if chain", VJavaElementTypes.IF_STATEMENT, pt);
            } else if (t == VJavaElementTypes.BLOCK) {
                assertFalse(where + ": a block is never a direct child of a block or the file",
                        pt == VJavaElementTypes.BLOCK || parent instanceof PsiFile);
            } else if (VJavaElementTypes.STATEMENTS.contains(t) || VJavaStubTypes.DECLARATIONS.contains(t)) {
                assertTrue(where + ": " + t + " sits in the file or a block, but is in " + pt,
                        parent instanceof PsiFile || pt == VJavaElementTypes.BLOCK);
            }
        }
        for (PsiElement chain : nodes(psi, VJavaElementTypes.IF_STATEMENT)) {
            assertEquals(where + ": an if chain starts with its if branch", VJavaElementTypes.IF_BRANCH,
                    chain.getFirstChild().getNode().getElementType());
        }
    }

    private void checkCounts(PsiFile psi, String text, String where) {
        // independent raw-text counts (no parser involved)
        assertEquals(where + ": labels", countLines(text, "^label\\s+\\S+.*:\\s*(//.*)?$"),
                nodes(psi, VJavaStubTypes.LABEL_DECL).size());
        assertEquals(where + ": menus", countLines(text, "^\\s*menu\\b.*:\\s*(//.*)?$"),
                nodes(psi, VJavaElementTypes.MENU).size());
        assertEquals(where + ": if", countLines(text, "^\\s*if\\s.*:\\s*(//.*)?$"),
                nodes(psi, VJavaElementTypes.IF_BRANCH).size());
        assertEquals(where + ": elif", countLines(text, "^\\s*elif\\s.*:\\s*(//.*)?$"),
                nodes(psi, VJavaElementTypes.ELIF_BRANCH).size());
        assertEquals(where + ": else", countLines(text, "^\\s*else\\s*:\\s*(//.*)?$"),
                nodes(psi, VJavaElementTypes.ELSE_BRANCH).size());
        assertEquals(where + ": while", countLines(text, "^\\s*while\\s.*:\\s*(//.*)?$"),
                nodes(psi, VJavaElementTypes.WHILE_STATEMENT).size());
        assertEquals(where + ": jump", countLines(text, "^\\s*jump\\s.*$"),
                nodes(psi, VJavaElementTypes.JUMP_STATEMENT).size());
        assertEquals(where + ": assignments", countLines(text, "^\\s*\\$\\s.*$"),
                nodes(psi, VJavaElementTypes.ASSIGNMENT_STATEMENT).size());
        assertEquals(where + ": java blocks", countLines(text, "^\\s*(::.*@->\\{|@->\\{).*$"),
                nodes(psi, VJavaElementTypes.JAVA_BLOCK).size());
        // menu choices: the lines of a menu body at the body's own indentation that start with a quote
        for (PsiElement menu : nodes(psi, VJavaElementTypes.MENU)) {
            PsiElement block = menu.getLastChild();
            if (block.getNode().getElementType() != VJavaElementTypes.BLOCK) {
                continue;
            }
            String body = text.substring(block.getTextRange().getStartOffset(), block.getTextRange().getEndOffset());
            int lineStart = block.getTextRange().getStartOffset();
            while (lineStart > 0 && text.charAt(lineStart - 1) != '\n') {
                lineStart--;
            }
            int indent = block.getTextRange().getStartOffset() - lineStart;
            String prefix = " ".repeat(indent) + "\"";
            int expected = 0;
            for (String line : (text.substring(lineStart, block.getTextRange().getEndOffset())).split("\n")) {
                if (line.startsWith(prefix)) {
                    expected++;
                }
            }
            assertEquals(where + ": choices of menu at offset " + menu.getTextOffset() + "\n" + body, expected,
                    nodes(menu, VJavaElementTypes.MENU_CHOICE).size());
        }
        // declarations: define/default/image/screen/transform/layeredimage/translate
        for (String kw : List.of("define", "default", "image", "screen", "transform", "layeredimage", "translate")) {
            int expected = countLines(text, "^" + kw + "\\s.*$");
            long actual = PsiTreeUtil.findChildrenOfType(psi, VJavaNamedDeclaration.class).stream()
                    .filter(d -> kw.equals(d.getKind())).count();
            assertEquals(where + ": " + kw + " declarations", expected, (int) actual);
        }
    }

    private static int countLines(String text, String regex) {
        Pattern p = Pattern.compile(regex);
        int n = 0;
        for (String line : text.split("\n")) {
            if (line.startsWith("//") || line.stripLeading().startsWith("//")) {
                continue;
            }
            if (p.matcher(line).matches()) {
                n++;
            }
        }
        return n;
    }

    /** Debug helper: prints the PSI tree. */
    @SuppressWarnings("unused")
    private static String dump(PsiFile f) {
        return DebugUtil.psiToString(f, true, false);
    }
}
