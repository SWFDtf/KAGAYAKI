package de.swfdtf.vjava.plugin;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiPolyVariantReference;
import com.intellij.psi.PsiReference;
import com.intellij.psi.ResolveResult;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import com.intellij.usageView.UsageInfo;
import de.swfdtf.lsp.VJavaPluginSymbols;
import de.swfdtf.vjava.plugin.psi.VJavaFiles;
import de.swfdtf.vjava.plugin.psi.VJavaNamedDeclaration;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

/**
 * Acceptance test of #5281: Find Usages in IntelliJ yields exactly the hits of the language server's reference search,
 * compared for every label, character and image declaration of the demo projects and an edge-case script.
 */
public class VJavaReferencesTest extends BasePlatformTestCase {

    private static final String EDGE = """
            define e = Character("Eileen")
            define ev = Character("Eve")
            image ev = "eileen.png"
            image eileen happy = "eileen.png"
            image eileen sad = "eileen.png"
            label start:
                show eileen happy at center
                show ev
                e "Hallo"
                menu:
                    "weiter" -> ende
                    "nochmal" -> jump start
                    "rufen":
                        call ende
                hide eileen
                jump ende
            screen s():
                textbutton "x" action Jump("ende")
            label aussen:
                label innen:
                    jump innen
            label ende:
                return
            """;

    private static final String SECOND = """
            label zwei:
                show eileen sad
                call start
                hide ev
                jump ende
            """;

    public void testEdgeCasesMatchLanguageServer() throws IOException {
        List<PsiFile> files = List.of(myFixture.addFileToProject("a.vjava", EDGE),
                myFixture.addFileToProject("b.vjava", SECOND));
        int[] totals = compare(files);
        // start: 2, ende: 3 (call, jump, jump), innen: 1, eileen happy/sad: 3 each, ev: 2 x (define + image)
        assertEquals("declarations compared", 10, totals[0]);
        assertEquals("usages compared", 16, totals[1]);
    }

    public void testDemoProjectMatchesLanguageServer() throws IOException {
        checkDemo("demo/project");
    }

    public void testDemoSecondActMatchesLanguageServer() throws IOException {
        checkDemo("demo/akt2");
    }

    public void testCtrlClickNavigates() {
        myFixture.addFileToProject("assets/eileen.png", "png");
        myFixture.configureByText("a.vjava", EDGE);
        assertTarget("jump en<caret>de\n", "label", "ende");
        assertTarget("call en<caret>de\n", "label", "ende");
        assertTarget("-> en<caret>de", "label", "ende");
        assertTarget("Jump(\"en<caret>de", null, null);
        assertTarget("show eil<caret>een happy", "image", "eileen happy");
        assertTarget("<caret>e \"Hallo", "define", "e");
        PsiElement asset = target(EDGE.indexOf("eileen.png") + 2);
        assertNotNull(asset);
        assertEquals("eileen.png", ((PsiFile) asset).getName());
    }

    private void assertTarget(String marked, String kind, String name) {
        int offset = EDGE.indexOf(marked.replace("<caret>", "")) + marked.indexOf("<caret>");
        if (kind == null) {
            return; // inside a string argument there is no reference
        }
        PsiElement target = target(offset);
        assertTrue(marked + " -> " + target, target instanceof VJavaNamedDeclaration);
        assertEquals(kind, ((VJavaNamedDeclaration) target).getKind());
        assertEquals(name, ((VJavaNamedDeclaration) target).getName());
    }

    /** The reference Ctrl-click follows; with several declarations the IDE offers all of them. */
    private PsiElement target(int offset) {
        PsiReference reference = myFixture.getFile().findReferenceAt(offset);
        if (reference instanceof PsiPolyVariantReference poly) {
            ResolveResult[] results = poly.multiResolve(false);
            return results.length == 0 ? null : results[0].getElement();
        }
        return reference == null ? null : reference.resolve();
    }

    private void checkDemo(String directory) throws IOException {
        Path root = Path.of(System.getProperty("kagayaki.root"), directory);
        List<PsiFile> files = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(root)) {
            walk.filter(p -> p.toString().endsWith(".vjava") && !root.relativize(p).startsWith("build"))
                    .sorted()
                    .forEach(p -> files.add(myFixture.addFileToProject(root.relativize(p).toString(), read(p))));
        }
        int[] totals = compare(files);
        System.out.println("#5281 " + directory + ": " + totals[0] + " declarations, " + totals[1] + " usages");
        assertTrue(totals[0] > 0);
        assertTrue(totals[1] > 0);
    }

    private static String read(Path path) {
        try {
            return Files.readString(path);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** @return number of declarations and of usages that were compared */
    private int[] compare(List<PsiFile> files) throws IOException {
        int declarations = 0;
        int usages = 0;
        try (LspReferenceClient lsp = new LspReferenceClient()) {
            for (PsiFile file : files) {
                lsp.open(uri(file), file.getText());
            }
            for (PsiFile file : files) {
                for (VJavaPluginSymbols.Symbol symbol : VJavaFiles.symbols(file).declarations()) {
                    if (!Set.of("label", "character", "image").contains(symbol.type())) {
                        continue;
                    }
                    PsiElement element = VJavaFiles.declarationAt(file, symbol.start());
                    assertTrue("no declaration element for " + symbol, element instanceof VJavaNamedDeclaration);
                    Set<String> ide = new TreeSet<>();
                    for (UsageInfo usage : myFixture.findUsages(element)) {
                        ide.add(uri(usage.getFile()) + "@" + usage.getNavigationRange().getStartOffset());
                    }
                    Set<String> server = serverReferences(lsp, files, file, symbol.start());
                    assertEquals(symbol + " in " + file.getName(), server, ide);
                    declarations++;
                    usages += server.size();
                }
            }
        }
        return new int[] {declarations, usages};
    }

    private static Set<String> serverReferences(LspReferenceClient lsp, List<PsiFile> files, PsiFile file,
                                                int offset) throws IOException {
        String text = file.getText();
        int lineStart = text.lastIndexOf('\n', offset - 1) + 1;
        int line = (int) text.substring(0, offset).chars().filter(c -> c == '\n').count();
        Set<String> result = new TreeSet<>();
        for (JsonElement element : lsp.references(uri(file), line, offset - lineStart).getAsJsonArray()) {
            JsonObject location = element.getAsJsonObject();
            String target = location.get("uri").getAsString();
            JsonObject start = location.getAsJsonObject("range").getAsJsonObject("start");
            PsiFile hit = files.stream().filter(f -> uri(f).equals(target)).findFirst().orElseThrow();
            int position = 0;
            for (int i = 0; i < start.get("line").getAsInt(); i++) {
                position = hit.getText().indexOf('\n', position) + 1;
            }
            result.add(target + "@" + (position + start.get("character").getAsInt()));
        }
        return result;
    }

    private static String uri(PsiFile file) {
        return "file://" + file.getVirtualFile().getPath();
    }
}
