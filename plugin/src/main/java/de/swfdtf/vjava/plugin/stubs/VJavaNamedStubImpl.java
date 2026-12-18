package de.swfdtf.vjava.plugin.stubs;

import com.intellij.psi.stubs.IStubElementType;
import com.intellij.psi.stubs.StubBase;
import com.intellij.psi.stubs.StubElement;
import de.swfdtf.vjava.plugin.psi.VJavaNamedDeclaration;

/**
 * Default {@link VJavaNamedStub}.
 */
public final class VJavaNamedStubImpl extends StubBase<VJavaNamedDeclaration> implements VJavaNamedStub {

    private final String name;
    private final String kind;

    public VJavaNamedStubImpl(StubElement<?> parent, IStubElementType<?, ?> type, String name, String kind) {
        super(parent, type);
        this.name = name;
        this.kind = kind;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public String getKind() {
        return kind;
    }

    @Override
    public String toString() {
        return "VJavaNamedStub:" + kind + "(" + name + ")";
    }
}
