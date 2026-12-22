package de.swfdtf.vjava.plugin.format;

import com.intellij.formatting.Block;
import com.intellij.formatting.FormattingContext;
import com.intellij.formatting.FormattingModel;
import com.intellij.formatting.FormattingModelBuilder;
import com.intellij.formatting.FormattingModelProvider;
import com.intellij.formatting.Spacing;
import com.intellij.psi.formatter.common.AbstractBlock;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Formatting model of vJava ({@code #5284}): the file is one opaque block, so the platform changes no whitespace of its
 * own; {@link VJavaFormatPostProcessor} then applies the engine formatter.
 */
public final class VJavaFormattingModelBuilder implements FormattingModelBuilder {

    @Override
    public @NotNull FormattingModel createModel(@NotNull FormattingContext context) {
        Block block = new AbstractBlock(context.getPsiElement().getContainingFile().getNode(), null, null) {
            @Override
            protected List<Block> buildChildren() {
                return List.of();
            }

            @Override
            public @Nullable Spacing getSpacing(@Nullable Block first, @NotNull Block second) {
                return null;
            }

            @Override
            public boolean isLeaf() {
                return true;
            }
        };
        return FormattingModelProvider.createFormattingModelForPsiFile(
                context.getContainingFile(), block, context.getCodeStyleSettings());
    }
}
