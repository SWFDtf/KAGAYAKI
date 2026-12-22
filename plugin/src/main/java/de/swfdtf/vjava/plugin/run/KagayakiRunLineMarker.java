package de.swfdtf.vjava.plugin.run;

import com.intellij.execution.lineMarker.ExecutorAction;
import com.intellij.execution.lineMarker.RunLineMarkerContributor;
import com.intellij.icons.AllIcons;
import com.intellij.psi.PsiElement;
import de.swfdtf.vjava.plugin.psi.VJavaNamedDeclaration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Gutter icon at every label: run or debug the game from there.
 */
public final class KagayakiRunLineMarker extends RunLineMarkerContributor {

    @Override
    public @Nullable Info getInfo(@NotNull PsiElement element) {
        if (element.getFirstChild() != null
                || !(element.getParent() instanceof VJavaNamedDeclaration declaration)
                || !declaration.getKind().equals("label") || declaration.getNameIdentifier() != element) {
            return null;
        }
        return new Info(AllIcons.RunConfigurations.TestState.Run, ExecutorAction.getActions(1),
                e -> "Start game at label '" + declaration.getName() + "'");
    }
}
