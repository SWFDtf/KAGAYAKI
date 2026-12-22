package de.swfdtf.vjava.plugin;

import com.intellij.psi.search.GlobalSearchScope;
import com.intellij.psi.stubs.StubIndex;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import de.swfdtf.vjava.plugin.psi.VJavaNamedDeclaration;
import de.swfdtf.vjava.plugin.stubs.VJavaDeclarationIndex;

import java.util.Collection;
import java.util.Set;
import java.util.TreeSet;

/**
 * Stub index of #5242: declarations are found by name through {@link VJavaDeclarationIndex} (file-based stubs,
 * without parsing the file again).
 */
public class VJavaStubIndexTest extends BasePlatformTestCase {

    private static final String SCRIPT = """
            define e = Character("Eileen")
            default gold = 10
            image eileen happy = "eileen.png"
            screen hud(player):
                text "Gold"
            label start:
                e "Hallo"
                jump ende
            label ende:
                return
            """;

    public void testDeclarationsAreIndexedByName() {
        myFixture.configureByText("a.vjava", SCRIPT);
        Collection<VJavaNamedDeclaration> start = find("start");
        assertEquals(1, start.size());
        VJavaNamedDeclaration decl = start.iterator().next();
        assertEquals("label", decl.getKind());
        assertEquals("start", decl.getName());
        assertEquals(SCRIPT.indexOf("start"), decl.getTextOffset());
        assertEquals("screen", find("hud").iterator().next().getKind());
        assertEquals("define", find("e").iterator().next().getKind());
        assertEquals("default", find("gold").iterator().next().getKind());
        assertEquals("image", find("eileen happy").iterator().next().getKind());
        assertTrue(find("nirgendwo").isEmpty());
    }

    public void testAllKeysAndSecondFile() {
        myFixture.configureByText("a.vjava", SCRIPT);
        myFixture.addFileToProject("b.vjava", "label zweite:\n    return\n");
        Set<String> keys = new TreeSet<>(StubIndex.getInstance().getAllKeys(VJavaDeclarationIndex.KEY, getProject()));
        keys.removeIf(key -> find(key).isEmpty()); // the shared light project keeps keys of deleted files
        assertEquals(Set.of("e", "eileen happy", "ende", "gold", "hud", "start", "zweite"), keys);
        assertEquals(1, find("zweite").size());
    }

    private Collection<VJavaNamedDeclaration> find(String name) {
        return StubIndex.getElements(VJavaDeclarationIndex.KEY, name, getProject(),
                GlobalSearchScope.allScope(getProject()), VJavaNamedDeclaration.class);
    }
}
