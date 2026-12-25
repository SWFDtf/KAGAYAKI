package de.swfdtf.vjava.plugin.structure;

import com.intellij.ide.structureView.StructureView;
import com.intellij.ide.structureView.StructureViewBuilder;
import com.intellij.ide.structureView.StructureViewModel;
import com.intellij.ide.structureView.StructureViewModelBase;
import com.intellij.ide.structureView.StructureViewTreeElement;
import com.intellij.ide.structureView.TreeBasedStructureViewBuilder;
import com.intellij.ide.structureView.newStructureView.StructureViewComponent;
import com.intellij.ide.util.treeView.smartTree.Sorter;
import com.intellij.lang.PsiStructureViewFactory;
import com.intellij.navigation.ItemPresentation;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.fileEditor.FileEditor;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.Disposer;
import com.intellij.pom.Navigatable;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.util.PsiModificationTracker;
import com.intellij.psi.util.PsiTreeUtil;
import de.swfdtf.vjava.plugin.psi.VJavaNamedDeclaration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Structure view of labels, screens, functions and characters ({@code #5285}).
 */
public final class VJavaStructureViewFactory implements PsiStructureViewFactory {

    @Override
    public @Nullable StructureViewBuilder getStructureViewBuilder(@NotNull PsiFile file) {
        return new TreeBasedStructureViewBuilder() {
            @Override
            public @NotNull StructureViewModel createStructureViewModel(@Nullable Editor editor) {
                return new StructureViewModelBase(file, editor, new Node(file))
                        .withSorters(Sorter.ALPHA_SORTER)
                        .withSuitableClasses(VJavaNamedDeclaration.class);
            }

            @Override
            public @NotNull StructureView createStructureView(@Nullable FileEditor editor, @NotNull Project project) {
                StructureView view = super.createStructureView(editor, project);
                if (view instanceof StructureViewComponent component) {
                    rebuildOnChange(component, file, project);
                }
                return view;
            }
        };
    }

    /**
     * The platform component waits 200 ms before it follows a change; this rebuilds right after the PSI of the file
     * changed.
     */
    private static void rebuildOnChange(StructureViewComponent component, PsiFile file, Project project) {
        long[] seen = {file.getModificationStamp()};
        project.getMessageBus().connect(component).subscribe(PsiModificationTracker.TOPIC,
                (PsiModificationTracker.Listener) () -> {
                    if (file.isValid() && file.getModificationStamp() != seen[0]) {
                        seen[0] = file.getModificationStamp();
                        ApplicationManager.getApplication().invokeLater(component::rebuild,
                                ignored -> Disposer.isDisposed(component));
                    }
                });
    }

    /** @return the kind shown in the structure view, or {@code null} if the declaration is not listed */
    public static @Nullable String listedKind(@NotNull VJavaNamedDeclaration declaration) {
        return switch (declaration.getKind()) {
            case "label", "screen", "transform", "layeredimage", "object3d", "room3d",
                    "macro", "theme", "record", "enum", "trait", "type",
                    "music_graph", "input_set", "behavior" -> declaration.getKind();
            case "def" -> "function";
            case "define" -> declaration.getText().matches("(?s)define\\s+[\\w.]+\\s*=\\s*Character\\b.*")
                    ? "character" : null;
            default -> null;
        };
    }

    /** One node of the tree. */
    private record Node(PsiElement element) implements StructureViewTreeElement,
            com.intellij.ide.util.treeView.smartTree.SortableTreeElement {

        @Override
        public Object getValue() {
            return element;
        }

        @Override
        public @NotNull String getAlphaSortKey() {
            String text = getPresentation().getPresentableText();
            return text == null ? "" : text;
        }

        @Override
        public @NotNull ItemPresentation getPresentation() {
            if (element instanceof VJavaNamedDeclaration declaration) {
                return new com.intellij.ide.projectView.PresentationData(declaration.getName(),
                        listedKind(declaration), null, null);
            }
            PsiFile file = element.getContainingFile();
            return new com.intellij.ide.projectView.PresentationData(file.getName(), null, null, null);
        }

        @Override
        public StructureViewTreeElement @NotNull [] getChildren() {
            List<StructureViewTreeElement> children = new ArrayList<>();
            for (VJavaNamedDeclaration declaration
                    : PsiTreeUtil.findChildrenOfType(element, VJavaNamedDeclaration.class)) {
                if (listedKind(declaration) != null && listedParent(declaration) == element) {
                    children.add(new Node(declaration));
                }
            }
            return children.toArray(StructureViewTreeElement.EMPTY_ARRAY);
        }

        private static PsiElement listedParent(VJavaNamedDeclaration declaration) {
            PsiElement parent = declaration.getParent();
            while (!(parent instanceof PsiFile)
                    && !(parent instanceof VJavaNamedDeclaration named && listedKind(named) != null)) {
                parent = parent.getParent();
            }
            return parent;
        }

        @Override
        public void navigate(boolean requestFocus) {
            if (element instanceof Navigatable navigatable) {
                navigatable.navigate(requestFocus);
            }
        }

        @Override
        public boolean canNavigate() {
            return element instanceof Navigatable navigatable && navigatable.canNavigate();
        }

        @Override
        public boolean canNavigateToSource() {
            return canNavigate();
        }
    }
}
