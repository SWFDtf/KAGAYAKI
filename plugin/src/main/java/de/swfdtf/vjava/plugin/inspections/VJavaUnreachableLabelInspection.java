package de.swfdtf.vjava.plugin.inspections;

import com.intellij.codeInspection.InspectionManager;
import com.intellij.codeInspection.LocalInspectionTool;
import com.intellij.codeInspection.ProblemDescriptor;
import com.intellij.codeInspection.ProblemHighlightType;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.util.PsiTreeUtil;
import de.swfdtf.vjava.plugin.lang.VJavaPsiFile;
import de.swfdtf.vjava.plugin.psi.VJavaNamedDeclaration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Labels that the entry label of the project (and screen actions) cannot reach ({@code #5283}).
 */
public final class VJavaUnreachableLabelInspection extends LocalInspectionTool {

    @Override
    public ProblemDescriptor @Nullable [] checkFile(@NotNull PsiFile file, @NotNull InspectionManager manager,
                                                    boolean isOnTheFly) {
        if (!(file instanceof VJavaPsiFile)) {
            return null;
        }
        VJavaUsages usages = VJavaUsages.of(file);
        if (!usages.hasEntry) {
            return null;
        }
        List<ProblemDescriptor> problems = new ArrayList<>();
        for (VJavaNamedDeclaration declaration : PsiTreeUtil.findChildrenOfType(file, VJavaNamedDeclaration.class)) {
            PsiElement name = declaration.getNameIdentifier();
            if (name != null && declaration.getKind().equals("label")
                    && !usages.reachable.contains(declaration.getName())) {
                problems.add(manager.createProblemDescriptor(name,
                        "Label '" + declaration.getName() + "' is unreachable",
                        new VJavaRemoveDeclarationFix("Remove unreachable label"),
                        ProblemHighlightType.GENERIC_ERROR_OR_WARNING, isOnTheFly));
            }
        }
        return problems.toArray(ProblemDescriptor.EMPTY_ARRAY);
    }
}
