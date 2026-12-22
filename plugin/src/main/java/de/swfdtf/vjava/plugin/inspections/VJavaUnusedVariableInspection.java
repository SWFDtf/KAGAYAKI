package de.swfdtf.vjava.plugin.inspections;

import com.intellij.codeInspection.InspectionManager;
import com.intellij.codeInspection.LocalInspectionTool;
import com.intellij.codeInspection.ProblemDescriptor;
import com.intellij.codeInspection.ProblemHighlightType;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.util.PsiTreeUtil;
import de.swfdtf.lsp.VJavaPluginSymbols;
import de.swfdtf.vjava.plugin.lang.VJavaPsiFile;
import de.swfdtf.vjava.plugin.psi.VJavaFiles;
import de.swfdtf.vjava.plugin.psi.VJavaNamedDeclaration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * {@code define}, {@code default}, {@code let} and {@code var} names that are never read ({@code #5283}). Dotted names
 * such as {@code gui.color} are engine settings and are not reported.
 */
public final class VJavaUnusedVariableInspection extends LocalInspectionTool {

    @Override
    public ProblemDescriptor @Nullable [] checkFile(@NotNull PsiFile file, @NotNull InspectionManager manager,
                                                    boolean isOnTheFly) {
        if (!(file instanceof VJavaPsiFile)) {
            return null;
        }
        VJavaUsages usages = VJavaUsages.of(file);
        List<PsiElement> unused = new ArrayList<>();
        for (VJavaNamedDeclaration declaration : PsiTreeUtil.findChildrenOfType(file, VJavaNamedDeclaration.class)) {
            PsiElement name = declaration.getNameIdentifier();
            if (name != null && (declaration.getKind().equals("define") || declaration.getKind().equals("default"))
                    && !dotted(name) && !usages.read.contains(name.getText())) {
                unused.add(name);
            }
        }
        for (VJavaPluginSymbols.Symbol local : VJavaFiles.symbols(file).declarations()) {
            if (local.type().equals("variable") || local.type().equals("mutable")) {
                long occurrences = Pattern.compile("\\b" + Pattern.quote(local.name()) + "\\b")
                        .matcher(file.getText()).results().count();
                PsiElement name = file.findElementAt(local.start());
                if (occurrences == 1 && name != null) {
                    unused.add(name);
                }
            }
        }
        return unused.stream()
                .map(name -> manager.createProblemDescriptor(name, "Unused variable '" + name.getText() + "'",
                        new VJavaRemoveDeclarationFix("Remove unused declaration"),
                        ProblemHighlightType.LIKE_UNUSED_SYMBOL, isOnTheFly))
                .toArray(ProblemDescriptor[]::new);
    }

    private static boolean dotted(PsiElement name) {
        PsiElement next = name.getNextSibling();
        return next != null && next.getText().equals(".");
    }
}
