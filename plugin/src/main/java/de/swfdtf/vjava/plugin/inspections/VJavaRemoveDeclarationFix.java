package de.swfdtf.vjava.plugin.inspections;

import com.intellij.codeInspection.LocalQuickFix;
import com.intellij.codeInspection.ProblemDescriptor;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiDocumentManager;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import de.swfdtf.vjava.plugin.psi.VJavaNamedDeclaration;
import org.jetbrains.annotations.NotNull;

/**
 * Removes the lines of the reported declaration. The family name makes it applicable to all findings at once.
 */
final class VJavaRemoveDeclarationFix implements LocalQuickFix {

    private final String family;

    VJavaRemoveDeclarationFix(String family) {
        this.family = family;
    }

    @Override
    public @NotNull String getFamilyName() {
        return family;
    }

    @Override
    public void applyFix(@NotNull Project project, @NotNull ProblemDescriptor descriptor) {
        PsiElement element = descriptor.getPsiElement();
        while (element != null && !(element instanceof VJavaNamedDeclaration)
                && !element.getText().startsWith("let ") && !element.getText().startsWith("var ")) {
            element = element.getParent();
        }
        if (element == null || element instanceof PsiFile) {
            return;
        }
        PsiFile file = element.getContainingFile();
        PsiDocumentManager manager = PsiDocumentManager.getInstance(project);
        Document document = file.getViewProvider().getDocument();
        if (document == null) {
            return;
        }
        manager.doPostponedOperationsAndUnblockDocument(document);
        TextRange range = element.getTextRange();
        int start = document.getLineStartOffset(document.getLineNumber(range.getStartOffset()));
        String body = document.getText(range).stripTrailing();
        int lastLine = document.getLineNumber(range.getStartOffset() + body.length());
        int end = Math.min(document.getTextLength(), document.getLineEndOffset(lastLine) + 1);
        document.deleteString(start, end);
        manager.commitDocument(document);
    }
}
