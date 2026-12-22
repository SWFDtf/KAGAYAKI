package de.swfdtf.vjava.plugin;

import com.intellij.ide.util.gotoByName.ChooseByNameViewModel;
import com.intellij.ide.util.gotoByName.ChooseByNameModel;
import com.intellij.ide.util.gotoByName.DefaultChooseByNameItemProvider;
import com.intellij.ide.util.gotoByName.GotoSymbolModel2;
import com.intellij.openapi.progress.EmptyProgressIndicator;
import com.intellij.openapi.progress.ProgressManager;
import com.intellij.openapi.project.Project;
import com.intellij.psi.impl.source.PsiFileImpl;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import de.swfdtf.vjava.plugin.psi.VJavaNamedDeclaration;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Acceptance test of #5282: Go to Symbol over 50 000 stub-indexed symbols answers in under 100 ms (measured through
 * IntelliJ's Go to Symbol model and item provider), without building a syntax tree of any file.
 */
public class VJavaGotoSymbolTest extends BasePlatformTestCase {

    private static final int FILES = 50;
    private static final int PER_FILE = 1000;

    public void testFunctionsAndTypesAreFound() {
        myFixture.addFileToProject("code.vjava", """
                export def addiere(a: Int) -> Int:
                    return a
                record Punkt(x: Int)
                sealed enum Farbe:
                    Rot
                trait Zeichenbar:
                    def zeichne()
                label aussen:
                    label innen:
                        return
                """);
        for (String[] expected : new String[][] {{"addiere", "def"}, {"Punkt", "record"}, {"Farbe", "enum"},
                {"Zeichenbar", "trait"}, {"zeichne", "def"}, {"innen", "label"}}) {
            List<Object> found = search(expected[0]);
            assertFalse(expected[0], found.isEmpty());
            assertEquals(expected[0], expected[1], ((VJavaNamedDeclaration) found.get(0)).getKind());
        }
    }

    public void testFiftyThousandSymbolsAnswerWithin100Milliseconds() throws Exception {
        for (int f = 0; f < FILES; f++) {
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < PER_FILE; i++) {
                text.append("label sym_").append(f).append('_').append(i).append(":\n    return\n");
            }
            myFixture.getTempDirFixture().createFile("s" + f + ".vjava", text.toString());
        }
        search("sym_0_0"); // index is built on first access
        long best = Long.MAX_VALUE;
        for (int run = 0; run < 5; run++) {
            String name = "sym_" + (FILES - 1 - run) + "_" + (PER_FILE - 1 - run);
            long start = System.nanoTime();
            List<Object> found = search(name);
            best = Math.min(best, System.nanoTime() - start);
            VJavaNamedDeclaration declaration = (VJavaNamedDeclaration) found.get(0);
            assertEquals(name, declaration.getName());
            assertFalse("must not parse the file", ((PsiFileImpl) declaration.getContainingFile()).isContentsLoaded());
        }
        List<String> names = new ArrayList<>(List.of(new GotoSymbolModel2(getProject(), getTestRootDisposable())
                .getNames(false)));
        assertEquals(FILES * PER_FILE, names.stream().filter(n -> n.startsWith("sym_")).count());
        System.out.println("#5282 go-to-symbol over 50000 symbols: best " + best / 1_000_000.0 + " ms");
        assertTrue("best " + best / 1_000_000.0 + " ms", best < 100_000_000L);
    }

    private List<Object> search(String pattern) {
        GotoSymbolModel2 model = new GotoSymbolModel2(getProject(), getTestRootDisposable());
        ChooseByNameViewModel view = new ChooseByNameViewModel() {
            @Override
            public Project getProject() {
                return VJavaGotoSymbolTest.this.getProject();
            }

            @Override
            public @NotNull ChooseByNameModel getModel() {
                return model;
            }

            @Override
            public boolean isSearchInAnyPlace() {
                return false;
            }

            @Override
            public @NotNull String transformPattern(@NotNull String p) {
                return p;
            }

            @Override
            public boolean canShowListForEmptyPattern() {
                return false;
            }

            @Override
            public int getMaximumListSizeLimit() {
                return 30;
            }
        };
        List<Object> result = new ArrayList<>();
        ProgressManager.getInstance().runProcess(() -> new DefaultChooseByNameItemProvider(null)
                .filterElements(view, pattern, false, new EmptyProgressIndicator(), result::add),
                new EmptyProgressIndicator());
        return result;
    }
}
