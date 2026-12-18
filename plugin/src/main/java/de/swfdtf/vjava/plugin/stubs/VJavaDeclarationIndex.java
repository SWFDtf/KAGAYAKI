package de.swfdtf.vjava.plugin.stubs;

import com.intellij.psi.stubs.StringStubIndexExtension;
import com.intellij.psi.stubs.StubIndexKey;
import de.swfdtf.vjava.plugin.psi.VJavaNamedDeclaration;
import org.jetbrains.annotations.NotNull;

/**
 * Stub index: declaration name to all declarations with that name (labels, screens, defines, ...).
 */
public final class VJavaDeclarationIndex extends StringStubIndexExtension<VJavaNamedDeclaration> {

    public static final StubIndexKey<String, VJavaNamedDeclaration> KEY =
            StubIndexKey.createIndexKey("vjava.declarations");

    @Override
    public @NotNull StubIndexKey<String, VJavaNamedDeclaration> getKey() {
        return KEY;
    }

    @Override
    public int getVersion() {
        return super.getVersion() + 1;
    }
}
