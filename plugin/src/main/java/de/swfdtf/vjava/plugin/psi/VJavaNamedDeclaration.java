package de.swfdtf.vjava.plugin.psi;

import com.intellij.extapi.psi.StubBasedPsiElementBase;
import com.intellij.lang.ASTNode;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiNameIdentifierOwner;
import com.intellij.psi.StubBasedPsiElement;
import com.intellij.psi.stubs.IStubElementType;
import com.intellij.psi.tree.IElementType;
import com.intellij.util.IncorrectOperationException;
import de.swfdtf.vjava.plugin.lang.VJavaElementTypes;
import de.swfdtf.vjava.plugin.lang.VJavaTokenTypes;
import de.swfdtf.vjava.plugin.stubs.VJavaNamedStub;
import org.jetbrains.annotations.NonNls;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Named top-level declaration ({@code label}, {@code screen}, {@code define}, ...). The name is available from the
 * stub, so references can be resolved without parsing the file.
 */
public class VJavaNamedDeclaration extends StubBasedPsiElementBase<VJavaNamedStub>
        implements PsiNameIdentifierOwner, StubBasedPsiElement<VJavaNamedStub> {

    public VJavaNamedDeclaration(@NotNull ASTNode node) {
        super(node);
    }

    public VJavaNamedDeclaration(@NotNull VJavaNamedStub stub, @NotNull IStubElementType<?, ?> type) {
        super(stub, type);
    }

    /** @return the declaring keyword ({@code label}, {@code screen}, ...) */
    public @NotNull String getKind() {
        VJavaNamedStub stub = getGreenStub();
        return stub != null ? stub.getKind() : getFirstChild().getText();
    }

    @Override
    public @Nullable String getName() {
        VJavaNamedStub stub = getGreenStub();
        if (stub != null) {
            return stub.getName();
        }
        StringBuilder name = new StringBuilder();
        for (PsiElement e = firstNameToken(); e != null && isNameToken(e); e = nextToken(e)) {
            if (name.length() > 0) {
                name.append(' ');
            }
            name.append(e.getText());
        }
        return name.length() == 0 ? null : name.toString();
    }

    private @Nullable PsiElement firstNameToken() {
        PsiElement first = getFirstChild();
        return first == null ? null : nextToken(first);
    }

    private static @Nullable PsiElement nextToken(PsiElement e) {
        PsiElement n = e.getNextSibling();
        while (n != null && n.getNode().getElementType() == com.intellij.psi.TokenType.WHITE_SPACE) {
            n = n.getNextSibling();
        }
        return n;
    }

    private static boolean isNameToken(PsiElement e) {
        IElementType t = e.getNode().getElementType();
        return t == VJavaTokenTypes.IDENTIFIER || t == VJavaTokenTypes.KEYWORD || t == VJavaTokenTypes.PREDEFINED
                || t == VJavaTokenTypes.NUMBER;
    }

    @Override
    public @Nullable PsiElement getNameIdentifier() {
        PsiElement e = firstNameToken();
        return e != null && isNameToken(e) ? e : null;
    }

    @Override
    public int getTextOffset() {
        PsiElement id = getNameIdentifier();
        return id != null ? id.getTextOffset() : super.getTextOffset();
    }

    @Override
    public PsiElement setName(@NonNls @NotNull String name) throws IncorrectOperationException {
        throw new IncorrectOperationException("Rename is not supported yet");
    }

    /** @return the block with the declaration body or {@code null} */
    public @Nullable PsiElement getBody() {
        ASTNode block = getNode().findChildByType(VJavaElementTypes.BLOCK);
        return block == null ? null : block.getPsi();
    }

    @Override
    public String toString() {
        return "VJavaNamedDeclaration(" + getKind() + ":" + getName() + ")";
    }
}
