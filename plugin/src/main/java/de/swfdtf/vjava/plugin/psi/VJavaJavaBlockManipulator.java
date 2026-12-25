package de.swfdtf.vjava.plugin.psi;

import com.intellij.openapi.util.TextRange;
import com.intellij.psi.AbstractElementManipulator;
import com.intellij.util.IncorrectOperationException;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Element manipulator for {@link VJavaJavaBlockElement}, enabling refactorings and quick-fixes inside
 * injected Java 21 code blocks.
 */
public final class VJavaJavaBlockManipulator extends AbstractElementManipulator<VJavaJavaBlockElement> {

    @Override
    public @Nullable VJavaJavaBlockElement handleContentChange(@NotNull VJavaJavaBlockElement element,
                                                               @NotNull TextRange range,
                                                               String newContent) throws IncorrectOperationException {
        TextRange inner = element.getInnerRange();
        if (inner == null) {
            return element;
        }
        String full = element.getText();
        String updatedInner = full.substring(inner.getStartOffset(), range.getStartOffset())
                + newContent
                + full.substring(range.getEndOffset(), inner.getEndOffset());
        return (VJavaJavaBlockElement) element.updateText(updatedInner);
    }

    @Override
    public @NotNull TextRange getRangeInElement(@NotNull VJavaJavaBlockElement element) {
        TextRange inner = element.getInnerRange();
        return inner != null ? inner : TextRange.from(0, element.getTextLength());
    }
}
