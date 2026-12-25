package de.swfdtf.vjava.plugin.psi;

import com.intellij.extapi.psi.StubBasedPsiElementBase;
import com.intellij.ide.projectView.PresentationData;
import com.intellij.lang.ASTNode;
import com.intellij.navigation.ItemPresentation;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiNameIdentifierOwner;
import com.intellij.psi.PsiReference;
import com.intellij.psi.StubBasedPsiElement;
import com.intellij.psi.TokenType;
import com.intellij.psi.impl.source.resolve.reference.ReferenceProvidersRegistry;
import com.intellij.psi.stubs.IStubElementType;
import com.intellij.psi.tree.IElementType;
import com.intellij.util.IncorrectOperationException;
import de.swfdtf.vjava.plugin.lang.VJavaElementTypes;
import de.swfdtf.vjava.plugin.lang.VJavaIcons;
import de.swfdtf.vjava.plugin.lang.VJavaTokenTypes;
import de.swfdtf.vjava.plugin.stubs.VJavaNamedStub;
import de.swfdtf.vjava.plugin.stubs.VJavaNamedStubType;
import org.jetbrains.annotations.NonNls;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * Named top-level declaration ({@code label}, {@code screen}, {@code define}, ...). The name is available from the
 * stub, so references can be resolved without parsing the file.
 */
public class VJavaNamedDeclaration extends StubBasedPsiElementBase<VJavaNamedStub>
        implements PsiNameIdentifierOwner, StubBasedPsiElement<VJavaNamedStub> {

    private static final Set<String> MODIFIERS = Set.of("export", "pub", "sealed", "async", "gen");

    public VJavaNamedDeclaration(@NotNull ASTNode node) {
        super(node);
    }

    public VJavaNamedDeclaration(@NotNull VJavaNamedStub stub, @NotNull IStubElementType<?, ?> type) {
        super(stub, type);
    }

    /** @return the declaring keyword ({@code label}, {@code screen}, {@code def}, ...) */
    public @NotNull String getKind() {
        return ((VJavaNamedStubType) getElementType()).kind();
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
            // only 'image a b' and 'translate lang id' have names of several words
            if (!getKind().equals("image") && !getKind().equals("translate")) {
                break;
            }
        }
        return name.length() == 0 ? null : name.toString();
    }

    private @Nullable PsiElement firstNameToken() {
        PsiElement keyword = getFirstChild();
        while (keyword != null) {
            IElementType t = keyword.getNode() == null ? null : keyword.getNode().getElementType();
            if (t == VJavaTokenTypes.ANNOTATION) {
                keyword = nextToken(keyword);
                if (keyword != null && keyword.getNode().getElementType() == VJavaTokenTypes.LPAREN) {
                    int depth = 1;
                    keyword = nextToken(keyword);
                    while (keyword != null && depth > 0) {
                        IElementType inner = keyword.getNode().getElementType();
                        if (inner == VJavaTokenTypes.LPAREN) {
                            depth++;
                        } else if (inner == VJavaTokenTypes.RPAREN) {
                            depth--;
                        }
                        keyword = nextToken(keyword);
                    }
                }
                continue;
            }
            if (MODIFIERS.contains(keyword.getText())) {
                keyword = nextToken(keyword);
                continue;
            }
            break;
        }
        return keyword == null ? null : nextToken(keyword);
    }

    @Override
    public PsiReference @NotNull [] getReferences() {
        return ReferenceProvidersRegistry.getReferencesFromProviders(this);
    }

    @Override
    public PsiReference getReference() {
        PsiReference[] references = getReferences();
        return references.length == 0 ? null : references[0];
    }

    @Override
    public ItemPresentation getPresentation() {
        return new PresentationData(getName(), getKind() + " in " + getContainingFile().getName(),
                VJavaIcons.FILE, null);
    }

    private static @Nullable PsiElement nextToken(PsiElement e) {
        PsiElement n = e.getNextSibling();
        while (n != null && n.getNode().getElementType() == TokenType.WHITE_SPACE) {
            n = n.getNextSibling();
        }
        return n;
    }

    private static boolean isNameToken(PsiElement e) {
        IElementType t = e.getNode().getElementType();
        return t == VJavaTokenTypes.IDENTIFIER || t == VJavaTokenTypes.KEYWORD
                || t == VJavaTokenTypes.PREDEFINED || t == VJavaTokenTypes.BUILTIN_TYPE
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
