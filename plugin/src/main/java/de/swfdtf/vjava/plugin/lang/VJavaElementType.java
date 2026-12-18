package de.swfdtf.vjava.plugin.lang;

import com.intellij.psi.tree.IElementType;
import org.jetbrains.annotations.NonNls;
import org.jetbrains.annotations.NotNull;

/**
 * Composite (non-leaf) PSI element type of the vJava PSI tree.
 */
public final class VJavaElementType extends IElementType {

    public VJavaElementType(@NotNull @NonNls String debugName) {
        super(debugName, VJavaLanguage.INSTANCE);
    }

    @Override
    public String toString() {
        return "VJavaElementType." + super.toString();
    }
}
