package de.swfdtf.vjava.plugin.inspections;

import com.intellij.codeInspection.InspectionManager;
import com.intellij.codeInspection.LocalInspectionTool;
import com.intellij.codeInspection.LocalQuickFix;
import com.intellij.codeInspection.ProblemDescriptor;
import com.intellij.codeInspection.ProblemHighlightType;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiDocumentManager;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.util.PsiTreeUtil;
import de.swfdtf.vjava.plugin.lang.VJavaPsiFile;
import de.swfdtf.vjava.plugin.lang.VJavaTokenTypes;
import de.swfdtf.vjava.plugin.psi.VJavaFiles;
import de.swfdtf.vjava.plugin.psi.VJavaNamedDeclaration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Usages of declarations whose line carries {@code @deprecated} (the marker the language server highlights)
 * ({@code #5283}). {@code @deprecated use other} offers to replace the usage by {@code other}.
 */
public final class VJavaDeprecatedUsageInspection extends LocalInspectionTool {

    private static final Pattern MARKER = Pattern.compile("@deprecated(?:\\s+use\\s+([A-Za-z_]\\w*))?");

    @Override
    public ProblemDescriptor @Nullable [] checkFile(@NotNull PsiFile file, @NotNull InspectionManager manager,
                                                    boolean isOnTheFly) {
        if (!(file instanceof VJavaPsiFile)) {
            return null;
        }
        Map<String, String> deprecated = deprecations(file.getProject());
        List<ProblemDescriptor> problems = new ArrayList<>();
        for (PsiElement leaf = PsiTreeUtil.getDeepestFirst(file); leaf != null; leaf = PsiTreeUtil.nextLeaf(leaf)) {
            if (leaf.getNode() == null || leaf.getNode().getElementType() != VJavaTokenTypes.IDENTIFIER
                    || !deprecated.containsKey(leaf.getText()) || VJavaUsages.isDeclarationName(leaf)) {
                continue;
            }
            String replacement = deprecated.get(leaf.getText());
            problems.add(manager.createProblemDescriptor(leaf, "'" + leaf.getText() + "' is deprecated",
                    replacement.isEmpty() ? null : new Replace(replacement),
                    ProblemHighlightType.LIKE_DEPRECATED, isOnTheFly));
        }
        return problems.toArray(ProblemDescriptor.EMPTY_ARRAY);
    }

    /** @return deprecated name to its replacement (empty if none is given) */
    private static Map<String, String> deprecations(Project project) {
        Map<String, String> result = new HashMap<>();
        for (PsiFile file : VJavaFiles.all(project)) {
            String text = file.getText();
            if (!text.contains("@deprecated")) {
                continue;
            }
            for (VJavaNamedDeclaration declaration
                    : PsiTreeUtil.findChildrenOfType(file, VJavaNamedDeclaration.class)) {
                PsiElement name = declaration.getNameIdentifier();
                if (name == null) {
                    continue;
                }
                int end = text.indexOf('\n', name.getTextOffset());
                Matcher marker = MARKER.matcher(text.substring(name.getTextOffset(), end < 0 ? text.length() : end));
                if (marker.find()) {
                    result.put(name.getText(), marker.group(1) == null ? "" : marker.group(1));
                }
            }
        }
        return result;
    }

    /** Replaces a usage of a deprecated name. */
    private record Replace(String replacement) implements LocalQuickFix {

        @Override
        public @NotNull String getFamilyName() {
            return "Replace deprecated usage";
        }

        @Override
        public @NotNull String getName() {
            return "Replace with '" + replacement + "'";
        }

        @Override
        public void applyFix(@NotNull Project project, @NotNull ProblemDescriptor descriptor) {
            PsiElement element = descriptor.getPsiElement();
            Document document = element == null ? null : element.getContainingFile().getViewProvider().getDocument();
            if (document == null) {
                return;
            }
            PsiDocumentManager manager = PsiDocumentManager.getInstance(project);
            manager.doPostponedOperationsAndUnblockDocument(document);
            document.replaceString(element.getTextRange().getStartOffset(), element.getTextRange().getEndOffset(),
                    replacement);
            manager.commitDocument(document);
        }
    }
}
