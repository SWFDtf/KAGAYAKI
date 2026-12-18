package de.swfdtf.vjava.plugin.lang;

import com.intellij.psi.tree.IElementType;
import com.intellij.psi.tree.TokenSet;
import de.swfdtf.vjava.plugin.stubs.VJavaNamedStubType;

/**
 * Stub-based named declarations. Each of them is indexed by name in
 * {@link de.swfdtf.vjava.plugin.stubs.VJavaDeclarationIndex}.
 */
public interface VJavaStubTypes {

    /** {@code label name:}. */
    VJavaNamedStubType LABEL_DECL = new VJavaNamedStubType("label");
    /** {@code screen name:}. */
    VJavaNamedStubType SCREEN_DECL = new VJavaNamedStubType("screen");
    /** {@code define name = expr}. */
    VJavaNamedStubType DEFINE_DECL = new VJavaNamedStubType("define");
    /** {@code default name = expr}. */
    VJavaNamedStubType DEFAULT_DECL = new VJavaNamedStubType("default");
    /** {@code image name = expr}. */
    VJavaNamedStubType IMAGE_DECL = new VJavaNamedStubType("image");
    /** {@code layeredimage name:}. */
    VJavaNamedStubType LAYEREDIMAGE_DECL = new VJavaNamedStubType("layeredimage");
    /** {@code transform name:}. */
    VJavaNamedStubType TRANSFORM_DECL = new VJavaNamedStubType("transform");
    /** {@code translate language label:}. */
    VJavaNamedStubType TRANSLATE_DECL = new VJavaNamedStubType("translate");

    /** All declaration element types. */
    TokenSet DECLARATIONS = TokenSet.create(LABEL_DECL, SCREEN_DECL, DEFINE_DECL, DEFAULT_DECL, IMAGE_DECL,
            LAYEREDIMAGE_DECL, TRANSFORM_DECL, TRANSLATE_DECL);

    /**
     * Maps a statement keyword to its declaration element type.
     *
     * @param keyword the first token of the statement
     * @return the declaration type or {@code null}
     */
    static IElementType forKeyword(String keyword) {
        return switch (keyword) {
            case "label" -> LABEL_DECL;
            case "screen" -> SCREEN_DECL;
            case "define" -> DEFINE_DECL;
            case "default" -> DEFAULT_DECL;
            case "image" -> IMAGE_DECL;
            case "layeredimage" -> LAYEREDIMAGE_DECL;
            case "transform" -> TRANSFORM_DECL;
            case "translate" -> TRANSLATE_DECL;
            default -> null;
        };
    }
}
