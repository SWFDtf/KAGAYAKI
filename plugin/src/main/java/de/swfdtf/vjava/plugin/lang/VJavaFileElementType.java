package de.swfdtf.vjava.plugin.lang;

import com.intellij.psi.tree.IStubFileElementType;
import org.jetbrains.annotations.NotNull;

/**
 * Stub file element type: declarations of a file are indexed without parsing the file again.
 */
public final class VJavaFileElementType extends IStubFileElementType<com.intellij.psi.stubs.PsiFileStub<?>> {

    /** Bump when the parser structure or the stub layout changes. */
    public static final int VERSION = 3;

    public VJavaFileElementType() {
        super("vjava.FILE", VJavaLanguage.INSTANCE);
    }

    @Override
    public int getStubVersion() {
        return super.getStubVersion() + VERSION;
    }

    @Override
    public @NotNull String getExternalId() {
        return "vjava.FILE";
    }
}
