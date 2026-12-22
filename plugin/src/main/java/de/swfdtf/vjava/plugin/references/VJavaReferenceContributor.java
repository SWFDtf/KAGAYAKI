package de.swfdtf.vjava.plugin.references;

import com.intellij.lang.ASTNode;
import com.intellij.openapi.util.TextRange;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.patterns.PlatformPatterns;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiManager;
import com.intellij.psi.PsiReference;
import com.intellij.psi.PsiReferenceBase;
import com.intellij.psi.PsiReferenceContributor;
import com.intellij.psi.PsiReferenceProvider;
import com.intellij.psi.PsiReferenceRegistrar;
import com.intellij.psi.TokenType;
import com.intellij.util.ProcessingContext;
import de.swfdtf.lsp.VJavaPluginSymbols;
import de.swfdtf.vjava.plugin.lang.VJavaElementTypes;
import de.swfdtf.vjava.plugin.lang.VJavaTokenTypes;
import de.swfdtf.vjava.plugin.psi.VJavaFiles;
import de.swfdtf.vjava.plugin.psi.VJavaNamedDeclaration;
import de.swfdtf.vjava.plugin.psi.VJavaPsiElement;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * PSI references for labels, characters, images and asset paths ({@code #5281}).
 */
public final class VJavaReferenceContributor extends PsiReferenceContributor {

    private static final Set<String> LABEL = Set.of("label");
    private static final Set<String> ASSET = Set.of("character", "image");
    private static final Pattern ASSET_PATH =
            Pattern.compile("\"([^\"]+\\.(?:png|jpe?g|webp|ogg|wav|mp3|ttf|otf|obj|gltf|glb))\"");

    @Override
    public void registerReferenceProviders(@NotNull PsiReferenceRegistrar registrar) {
        PsiReferenceProvider provider = new PsiReferenceProvider() {
            @Override
            public PsiReference @NotNull [] getReferencesByElement(@NotNull PsiElement element,
                                                                   @NotNull ProcessingContext context) {
                return references(element);
            }
        };
        registrar.registerReferenceProvider(PlatformPatterns.psiElement(VJavaPsiElement.class), provider);
        registrar.registerReferenceProvider(PlatformPatterns.psiElement(VJavaNamedDeclaration.class), provider);
    }

    private static PsiReference[] references(PsiElement element) {
        if (element.getNode().getElementType() == VJavaElementTypes.STRING_LITERAL) {
            return assetReference(element);
        }
        PsiFile file = element.getContainingFile();
        List<PsiReference> result = new ArrayList<>();
        ASTNode previous = null;
        for (ASTNode child = element.getNode().getFirstChildNode(); child != null; child = child.getTreeNext()) {
            if (child.getElementType() == TokenType.WHITE_SPACE) {
                continue;
            }
            if (child.getFirstChildNode() == null) {
                TextRange range = TextRange.from(child.getStartOffsetInParent(), child.getTextLength());
                VJavaPluginSymbols.Symbol ref = referenceAt(file, child.getStartOffset());
                if (ref != null) {
                    Set<String> kinds = ref.type().equals("jump") || ref.type().equals("call") ? LABEL : ASSET;
                    result.add(new VJavaReference(element, range, ref.name(), kinds, true));
                } else if (child.getElementType() == VJavaTokenTypes.IDENTIFIER) {
                    if (previous != null && previous.getElementType() == VJavaTokenTypes.ARROW) {
                        result.add(new VJavaReference(element, range, child.getText(), LABEL, false));
                    } else if (previous == null
                            && element.getNode().getElementType() == VJavaElementTypes.DIALOGUE_STATEMENT) {
                        result.add(new VJavaReference(element, range, child.getText(), ASSET, false));
                    }
                }
            }
            previous = child;
        }
        return result.toArray(PsiReference.EMPTY_ARRAY);
    }

    private static @Nullable VJavaPluginSymbols.Symbol referenceAt(PsiFile file, int offset) {
        for (VJavaPluginSymbols.Symbol ref : VJavaFiles.symbols(file).references()) {
            if (ref.start() == offset) {
                return ref;
            }
        }
        return null;
    }

    /** Ctrl-click on a quoted asset path opens the file (relative to the script, its parents or their assets/). */
    private static PsiReference[] assetReference(PsiElement element) {
        Matcher matcher = ASSET_PATH.matcher(element.getText());
        if (!matcher.matches()) {
            return PsiReference.EMPTY_ARRAY;
        }
        String path = matcher.group(1);
        TextRange range = TextRange.from(1, path.length());
        return new PsiReference[] {new PsiReferenceBase<>(element, range, true) {
            @Override
            public @Nullable PsiElement resolve() {
                VirtualFile script = getElement().getContainingFile().getOriginalFile().getVirtualFile();
                for (VirtualFile dir = script == null ? null : script.getParent(); dir != null; dir = dir.getParent()) {
                    VirtualFile asset = dir.findFileByRelativePath(path);
                    if (asset == null) {
                        asset = dir.findFileByRelativePath("assets/" + path);
                    }
                    if (asset != null && !asset.isDirectory()) {
                        return PsiManager.getInstance(getElement().getProject()).findFile(asset);
                    }
                }
                return null;
            }
        }};
    }
}
