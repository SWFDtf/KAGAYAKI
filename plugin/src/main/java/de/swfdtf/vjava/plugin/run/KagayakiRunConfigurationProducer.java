package de.swfdtf.vjava.plugin.run;

import com.intellij.execution.actions.ConfigurationContext;
import com.intellij.execution.actions.LazyRunConfigurationProducer;
import com.intellij.execution.configurations.ConfigurationFactory;
import com.intellij.openapi.util.Ref;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiElement;
import de.swfdtf.vjava.plugin.psi.VJavaNamedDeclaration;
import de.swfdtf.vjava.plugin.psi.VJavaProjectRoot;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Creates "start at this label" configurations from a label (gutter icon or context menu).
 */
public final class KagayakiRunConfigurationProducer extends LazyRunConfigurationProducer<KagayakiRunConfiguration> {

    @Override
    public @NotNull ConfigurationFactory getConfigurationFactory() {
        return KagayakiRunConfigurationType.factory();
    }

    @Override
    protected boolean setupConfigurationFromContext(@NotNull KagayakiRunConfiguration configuration,
                                                    @NotNull ConfigurationContext context,
                                                    @NotNull Ref<PsiElement> sourceElement) {
        VJavaNamedDeclaration label = label(context.getPsiLocation());
        String directory = label == null ? null : gameDirectory(label);
        if (directory == null) {
            return false;
        }
        configuration.setStartLabel(label.getName());
        configuration.setGameDirectory(directory);
        configuration.setName("Start at " + label.getName());
        sourceElement.set(label);
        return true;
    }

    @Override
    public boolean isConfigurationFromContext(@NotNull KagayakiRunConfiguration configuration,
                                              @NotNull ConfigurationContext context) {
        VJavaNamedDeclaration label = label(context.getPsiLocation());
        return label != null && configuration.getStartLabel().equals(label.getName())
                && configuration.getGameDirectory().equals(gameDirectory(label));
    }

    private static @Nullable String gameDirectory(VJavaNamedDeclaration label) {
        VirtualFile root = VJavaProjectRoot.of(label.getContainingFile());
        return root == null ? label.getProject().getBasePath() : root.getPath();
    }

    private static @Nullable VJavaNamedDeclaration label(@Nullable PsiElement element) {
        for (PsiElement e = element; e != null; e = e.getParent()) {
            if (e instanceof VJavaNamedDeclaration declaration && declaration.getKind().equals("label")
                    && declaration.getName() != null) {
                return declaration;
            }
        }
        return null;
    }
}
