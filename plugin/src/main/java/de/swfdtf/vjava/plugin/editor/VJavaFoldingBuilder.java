package de.swfdtf.vjava.plugin.editor;

import com.intellij.lang.ASTNode;
import com.intellij.lang.folding.FoldingBuilderEx;
import com.intellij.lang.folding.FoldingDescriptor;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.project.DumbAware;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiElement;
import com.intellij.psi.tree.IElementType;
import com.intellij.psi.util.PsiTreeUtil;
import de.swfdtf.vjava.plugin.lang.VJavaElementTypes;
import de.swfdtf.vjava.plugin.lang.VJavaTokenTypes;
import de.swfdtf.vjava.plugin.psi.VJavaNamedDeclaration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Code folding for indentation blocks ({@code label}, {@code screen}, {@code menu}, {@code if}, {@code while},
 * {@code room3d}, {@code object3d}, ...), {@code @->{ … }<<} Java blocks, and consecutive {@code ///} doc comments.
 */
public final class VJavaFoldingBuilder extends FoldingBuilderEx implements DumbAware {

    @Override
    public FoldingDescriptor @NotNull [] buildFoldRegions(@NotNull PsiElement root,
                                                          @NotNull Document document,
                                                          boolean quick) {
        List<FoldingDescriptor> descriptors = new ArrayList<>();

        for (PsiElement el : PsiTreeUtil.findChildrenOfType(root, PsiElement.class)) {
            ASTNode node = el.getNode();
            if (node == null) {
                continue;
            }
            IElementType type = node.getElementType();
            if (type == VJavaElementTypes.JAVA_BLOCK) {
                TextRange range = el.getTextRange();
                if (document.getLineNumber(range.getStartOffset())
                        < document.getLineNumber(range.getEndOffset())) {
                    descriptors.add(new FoldingDescriptor(node, range));
                }
            } else if (type == VJavaElementTypes.BLOCK) {
                PsiElement owner = el.getParent();
                if (owner != null && owner.getNode() != null) {
                    int foldStart = blockHeaderFoldStart(owner, el);
                    int foldEnd = el.getTextRange().getEndOffset();
                    if (foldEnd > foldStart && document.getLineNumber(foldStart) < document.getLineNumber(foldEnd)) {
                        descriptors.add(new FoldingDescriptor(owner.getNode(), TextRange.create(foldStart, foldEnd)));
                    }
                }
            }
        }

        // Fold consecutive /// doc comments (2+ lines)
        List<PsiElement> docRun = new ArrayList<>();
        for (PsiElement leaf = PsiTreeUtil.getDeepestFirst(root); leaf != null; leaf = PsiTreeUtil.nextLeaf(leaf)) {
            ASTNode ln = leaf.getNode();
            if (ln == null) {
                continue;
            }
            if (ln.getElementType() == VJavaTokenTypes.DOC_COMMENT) {
                docRun.add(leaf);
            } else if (ln.getElementType() != com.intellij.psi.TokenType.WHITE_SPACE || countNewlines(leaf.getText()) > 1) {
                flushDocRun(docRun, descriptors);
            }
        }
        flushDocRun(docRun, descriptors);

        return descriptors.toArray(FoldingDescriptor.EMPTY_ARRAY);
    }

    private static int blockHeaderFoldStart(@NotNull PsiElement owner, @NotNull PsiElement block) {
        ASTNode colon = owner.getNode().findChildByType(VJavaTokenTypes.COLON);
        if (colon != null && colon.getTextRange().getEndOffset() <= block.getTextRange().getStartOffset()) {
            return colon.getTextRange().getEndOffset();
        }
        return block.getTextRange().getStartOffset();
    }

    private static void flushDocRun(@NotNull List<PsiElement> run, @NotNull List<FoldingDescriptor> out) {
        if (run.size() >= 2) {
            PsiElement first = run.get(0);
            PsiElement last = run.get(run.size() - 1);
            TextRange range = TextRange.create(
                    first.getTextRange().getStartOffset(), last.getTextRange().getEndOffset());
            out.add(new FoldingDescriptor(first.getNode(), range));
        }
        run.clear();
    }

    private static int countNewlines(@NotNull String s) {
        int n = 0;
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) == '\n') {
                n++;
            }
        }
        return n;
    }

    @Override
    public @Nullable String getPlaceholderText(@NotNull ASTNode node) {
        IElementType type = node.getElementType();
        if (type == VJavaElementTypes.JAVA_BLOCK) {
            return "@->{ … }<<";
        }
        if (type == VJavaTokenTypes.DOC_COMMENT) {
            return "/// …";
        }
        if (node.getPsi() instanceof VJavaNamedDeclaration) {
            return " …";
        }
        return " …";
    }

    @Override
    public boolean isCollapsedByDefault(@NotNull ASTNode node) {
        return false;
    }
}
