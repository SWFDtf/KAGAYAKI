package de.swfdtf.vjava.plugin.stubs;

import com.intellij.lang.ASTNode;
import com.intellij.psi.stubs.IndexSink;
import com.intellij.psi.stubs.IStubElementType;
import com.intellij.psi.stubs.StubElement;
import com.intellij.psi.stubs.StubInputStream;
import com.intellij.psi.stubs.StubOutputStream;
import de.swfdtf.vjava.plugin.lang.VJavaLanguage;
import de.swfdtf.vjava.plugin.psi.VJavaNamedDeclaration;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;

/**
 * Stub element type of one declaration keyword.
 */
public final class VJavaNamedStubType extends IStubElementType<VJavaNamedStub, VJavaNamedDeclaration> {

    private final String kind;

    public VJavaNamedStubType(@NotNull String kind) {
        super(kind.toUpperCase() + "_DECL", VJavaLanguage.INSTANCE);
        this.kind = kind;
    }

    /** @return the declaring keyword */
    public String kind() {
        return kind;
    }

    @Override
    public @NotNull String getExternalId() {
        return "vjava." + kind;
    }

    @Override
    public VJavaNamedDeclaration createPsi(@NotNull VJavaNamedStub stub) {
        return new VJavaNamedDeclaration(stub, this);
    }

    public @NotNull VJavaNamedDeclaration createPsi(@NotNull ASTNode node) {
        return new VJavaNamedDeclaration(node);
    }

    @Override
    public @NotNull VJavaNamedStub createStub(@NotNull VJavaNamedDeclaration psi, StubElement<?> parent) {
        return new VJavaNamedStubImpl(parent, this, psi.getName(), kind);
    }

    @Override
    public boolean shouldCreateStub(ASTNode node) {
        return node.getPsi(VJavaNamedDeclaration.class).getName() != null;
    }

    @Override
    public void serialize(@NotNull VJavaNamedStub stub, @NotNull StubOutputStream dataStream) throws IOException {
        dataStream.writeName(stub.getName());
    }

    @Override
    public @NotNull VJavaNamedStub deserialize(@NotNull StubInputStream dataStream, StubElement parentStub)
            throws IOException {
        return new VJavaNamedStubImpl(parentStub, this, dataStream.readNameString(), kind);
    }

    @Override
    public void indexStub(@NotNull VJavaNamedStub stub, @NotNull IndexSink sink) {
        if (stub.getName() != null) {
            sink.occurrence(VJavaDeclarationIndex.KEY, stub.getName());
        }
    }
}
