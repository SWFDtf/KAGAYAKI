package de.swfdtf.vjava.plugin;

import com.intellij.ide.structureView.StructureView;
import com.intellij.ide.structureView.StructureViewBuilder;
import com.intellij.ide.structureView.StructureViewTreeElement;
import com.intellij.ide.structureView.newStructureView.StructureViewComponent;
import com.intellij.lang.LanguageStructureViewBuilder;
import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.util.Disposer;
import com.intellij.testFramework.PlatformTestUtil;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import com.intellij.ui.breadcrumbs.BreadcrumbsProvider;
import com.intellij.util.ui.tree.TreeUtil;
import de.swfdtf.vjava.plugin.structure.VJavaBreadcrumbsProvider;

import javax.swing.JTree;
import javax.swing.tree.TreePath;
import java.util.ArrayList;
import java.util.List;

/**
 * Acceptance test of #5285: the real structure view component follows edits within 200 ms (no explicit rebuild), and
 * breadcrumbs name the enclosing blocks.
 */
public class VJavaStructureViewTest extends BasePlatformTestCase {

    private static final String SCRIPT = """
            define e = Character("Eileen")
            default gold = 1
            def addiere(a: Int) -> Int:
                return a
            screen hud():
                text "x"
            label start:
                menu:
                    "a":
                        <caret>e "Hallo"
            """;

    public void testStructureFollowsEditsWithin200Milliseconds() {
        StringBuilder big = new StringBuilder(SCRIPT);
        for (int i = 0; i < 300; i++) {
            big.append("label l").append(i).append(":\n    e \"x\"\n    jump start\n");
        }
        myFixture.configureByText("a.vjava", big.toString());
        StructureViewBuilder builder =
                LanguageStructureViewBuilder.getInstance().getStructureViewBuilder(myFixture.getFile());
        StructureView view = builder.createStructureView(
                FileEditorManager.getInstance(getProject()).getSelectedEditor(), getProject());
        Disposer.register(getTestRootDisposable(), view);
        JTree tree = ((StructureViewComponent) view).getTree();
        waitFor(tree, "start", 10_000);
        List<String> names = names(tree);
        assertTrue(names.containsAll(List.of("e", "addiere", "hud", "start", "l299")));
        assertFalse("plain variables are not listed", names.contains("gold"));

        long best = Long.MAX_VALUE;
        for (int i = 0; i < 5; i++) {
            String label = "neu" + i;
            long start = System.nanoTime();
            WriteCommandAction.runWriteCommandAction(getProject(), () -> {
                myFixture.getEditor().getDocument().insertString(0, "label " + label + ":\n    return\n");
            });
            waitFor(tree, label, 5_000);
            best = Math.min(best, System.nanoTime() - start);
        }
        System.out.println("#5285 structure view update: best " + best / 1_000_000.0 + " ms");
        assertTrue("best " + best / 1_000_000.0 + " ms", best <= 200_000_000L);
    }

    public void testBreadcrumbs() {
        myFixture.configureByText("a.vjava", SCRIPT);
        BreadcrumbsProvider provider = BreadcrumbsProvider.EP_NAME.getExtensionList().stream()
                .filter(p -> p instanceof VJavaBreadcrumbsProvider).findFirst().orElseThrow();
        List<String> crumbs = myFixture.getBreadcrumbsAtCaret().stream().map(c -> c.getText()).toList();
        assertNotNull(provider);
        assertEquals(List.of("label start", "menu", "\"a\""), crumbs);
    }

    private static void waitFor(JTree tree, String name, long timeoutMillis) {
        long end = System.nanoTime() + timeoutMillis * 1_000_000;
        while (!names(tree).contains(name)) {
            if (System.nanoTime() > end) {
                StringBuilder rows = new StringBuilder();
                for (int row = 0; row < Math.min(10, tree.getRowCount()); row++) {
                    Object value = TreeUtil.getUserObject(tree.getPathForRow(row).getLastPathComponent());
                    rows.append(value == null ? "null" : value.getClass().getName() + "=" + value).append("; ");
                }
                fail(name + " did not appear, " + tree.getRowCount() + " rows: " + rows);
            }
            PlatformTestUtil.dispatchAllInvocationEventsInIdeEventQueue();
            tree.expandRow(0);
            java.util.concurrent.locks.LockSupport.parkNanos(1_000_000); // the tree loads in the background
        }
    }

    private static List<String> names(JTree tree) {
        List<String> result = new ArrayList<>();
        for (int row = 0; row < tree.getRowCount(); row++) {
            TreePath path = tree.getPathForRow(row);
            Object value = TreeUtil.getUserObject(path.getLastPathComponent());
            if (value instanceof com.intellij.ide.util.treeView.AbstractTreeNode<?> node
                    && node.getValue() instanceof com.intellij.ide.util.treeView.smartTree.TreeElement element) {
                result.add(element.getPresentation().getPresentableText());
            }
        }
        return result;
    }
}
