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
    /** {@code object3d name:}. */
    VJavaNamedStubType OBJECT3D_DECL = new VJavaNamedStubType("object3d");
    /** {@code room3d name:}. */
    VJavaNamedStubType ROOM3D_DECL = new VJavaNamedStubType("room3d");
    /** {@code macro name(params):}. */
    VJavaNamedStubType MACRO_DECL = new VJavaNamedStubType("macro");
    /** {@code theme name:}. */
    VJavaNamedStubType THEME_DECL = new VJavaNamedStubType("theme");
    /** {@code music_graph name:}. */
    VJavaNamedStubType MUSIC_GRAPH_DECL = new VJavaNamedStubType("music_graph");
    /** {@code dsp_bus name:}. */
    VJavaNamedStubType DSP_BUS_DECL = new VJavaNamedStubType("dsp_bus");
    /** {@code audio_zone name:}. */
    VJavaNamedStubType AUDIO_ZONE_DECL = new VJavaNamedStubType("audio_zone");
    /** {@code input_set name:}. */
    VJavaNamedStubType INPUT_SET_DECL = new VJavaNamedStubType("input_set");
    /** {@code combo name:}. */
    VJavaNamedStubType COMBO_DECL = new VJavaNamedStubType("combo");
    /** {@code trigger_profile name:}. */
    VJavaNamedStubType TRIGGER_PROFILE_DECL = new VJavaNamedStubType("trigger_profile");
    /** {@code behavior Name(...) { ... }}. */
    VJavaNamedStubType BEHAVIOR_DECL = new VJavaNamedStubType("behavior");

    /** {@code def name(...)}. */
    VJavaNamedStubType DEF_DECL = new VJavaNamedStubType("def");
    /** {@code record Name(...)} / {@code struct Name}. */
    VJavaNamedStubType RECORD_DECL = new VJavaNamedStubType("record");
    /** {@code enum Name:}. */
    VJavaNamedStubType ENUM_DECL = new VJavaNamedStubType("enum");
    /** {@code trait Name:}. */
    VJavaNamedStubType TRAIT_DECL = new VJavaNamedStubType("trait");
    /** {@code typealias Name = ...} / {@code newtype Name}. */
    VJavaNamedStubType TYPE_DECL = new VJavaNamedStubType("type");

    /** All declaration element types. */
    TokenSet DECLARATIONS = TokenSet.create(
            LABEL_DECL, SCREEN_DECL, DEFINE_DECL, DEFAULT_DECL, IMAGE_DECL,
            LAYEREDIMAGE_DECL, TRANSFORM_DECL, TRANSLATE_DECL,
            OBJECT3D_DECL, ROOM3D_DECL, MACRO_DECL, THEME_DECL,
            MUSIC_GRAPH_DECL, DSP_BUS_DECL, AUDIO_ZONE_DECL,
            INPUT_SET_DECL, COMBO_DECL, TRIGGER_PROFILE_DECL, BEHAVIOR_DECL,
            DEF_DECL, RECORD_DECL, ENUM_DECL, TRAIT_DECL, TYPE_DECL);

    /**
     * Maps the keyword of a function or type declaration to its element type.
     *
     * @param keyword the declaring word
     * @return the declaration type ({@code label} included) or {@code null}
     */
    static IElementType forCodeKeyword(String keyword) {
        return switch (keyword) {
            case "label" -> LABEL_DECL;
            case "def", "fn", "defmacro" -> DEF_DECL;
            case "record", "struct" -> RECORD_DECL;
            case "enum" -> ENUM_DECL;
            case "trait" -> TRAIT_DECL;
            case "type", "typealias", "newtype" -> TYPE_DECL;
            default -> null;
        };
    }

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
            case "object3d" -> OBJECT3D_DECL;
            case "room3d" -> ROOM3D_DECL;
            case "macro" -> MACRO_DECL;
            case "theme" -> THEME_DECL;
            case "music_graph" -> MUSIC_GRAPH_DECL;
            case "dsp_bus" -> DSP_BUS_DECL;
            case "audio_zone" -> AUDIO_ZONE_DECL;
            case "input_set" -> INPUT_SET_DECL;
            case "combo" -> COMBO_DECL;
            case "trigger_profile" -> TRIGGER_PROFILE_DECL;
            case "behavior" -> BEHAVIOR_DECL;
            default -> null;
        };
    }
}
