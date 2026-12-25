package de.swfdtf.vjava.plugin.highlighting;

import com.intellij.openapi.editor.colors.TextAttributesKey;
import com.intellij.openapi.fileTypes.SyntaxHighlighter;
import com.intellij.openapi.options.colors.AttributesDescriptor;
import com.intellij.openapi.options.colors.ColorDescriptor;
import com.intellij.openapi.options.colors.ColorSettingsPage;
import de.swfdtf.vjava.plugin.lang.VJavaIcons;
import org.jetbrains.annotations.NonNls;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.Icon;
import java.util.Map;

/**
 * Provides the "Settings &gt; Editor &gt; Color Scheme &gt; vjava" page with fine-grained
 * semantic scopes, rich-text markup scopes, and a comprehensive vJava 1.1 showcase.
 */
public class VJavaColorSettingsPage implements ColorSettingsPage {

    private static final AttributesDescriptor[] DESCRIPTORS = {
        new AttributesDescriptor("Comments//Line comment",                    VJavaSyntaxHighlighter.COMMENT),
        new AttributesDescriptor("Comments//Doc comment (///)",              VJavaSyntaxHighlighter.DOC_COMMENT),
        new AttributesDescriptor("Comments//Doc tag (@param, @returns)",     VJavaSyntaxHighlighter.DOC_COMMENT_TAG),
        new AttributesDescriptor("Comments//Doc cross-reference [[label]]",  VJavaSyntaxHighlighter.DOC_COMMENT_LINK),

        new AttributesDescriptor("Declarations & Symbols//Label declaration",       VJavaSyntaxHighlighter.LABEL_DECLARATION),
        new AttributesDescriptor("Declarations & Symbols//Label reference",         VJavaSyntaxHighlighter.LABEL_REFERENCE),
        new AttributesDescriptor("Declarations & Symbols//Character speaker",       VJavaSyntaxHighlighter.CHARACTER_SPEAKER),
        new AttributesDescriptor("Declarations & Symbols//Image / 3D tag",          VJavaSyntaxHighlighter.IMAGE_TAG),
        new AttributesDescriptor("Declarations & Symbols//Sprite attribute",        VJavaSyntaxHighlighter.SPRITE_ATTRIBUTE),
        new AttributesDescriptor("Declarations & Symbols//Screen name",             VJavaSyntaxHighlighter.SCREEN_NAME),
        new AttributesDescriptor("Declarations & Symbols//Transform name",          VJavaSyntaxHighlighter.TRANSFORM_NAME),
        new AttributesDescriptor("Declarations & Symbols//Function declaration",    VJavaSyntaxHighlighter.FUNCTION_DECLARATION),
        new AttributesDescriptor("Declarations & Symbols//Function call",           VJavaSyntaxHighlighter.FUNCTION_CALL),
        new AttributesDescriptor("Declarations & Symbols//Built-in type",           VJavaSyntaxHighlighter.BUILTIN_TYPE),
        new AttributesDescriptor("Declarations & Symbols//Type name",               VJavaSyntaxHighlighter.TYPE_NAME),
        new AttributesDescriptor("Declarations & Symbols//Parameter",               VJavaSyntaxHighlighter.PARAMETER),
        new AttributesDescriptor("Declarations & Symbols//Constant (define / let)", VJavaSyntaxHighlighter.CONSTANT),
        new AttributesDescriptor("Declarations & Symbols//Mutable variable",        VJavaSyntaxHighlighter.MUTABLE_VARIABLE),
        new AttributesDescriptor("Declarations & Symbols//Property / named arg",    VJavaSyntaxHighlighter.PROPERTY_KEY),
        new AttributesDescriptor("Declarations & Symbols//Annotation (@...)",       VJavaSyntaxHighlighter.ANNOTATION),
        new AttributesDescriptor("Declarations & Symbols//Deprecated symbol",       VJavaSyntaxHighlighter.DEPRECATED_SYMBOL),

        new AttributesDescriptor("Strings & Rich Text//String literal",             VJavaSyntaxHighlighter.STRING),
        new AttributesDescriptor("Strings & Rich Text//String prefix (r, path, regex, color)", VJavaSyntaxHighlighter.STRING_PREFIX),
        new AttributesDescriptor("Strings & Rich Text//Valid escape",               VJavaSyntaxHighlighter.STRING_ESCAPE),
        new AttributesDescriptor("Strings & Rich Text//Invalid escape",             VJavaSyntaxHighlighter.INVALID_STRING_ESCAPE),
        new AttributesDescriptor("Strings & Rich Text//Interpolation [var]",        VJavaSyntaxHighlighter.INTERPOLATION),
        new AttributesDescriptor("Strings & Rich Text//Markup tag {b}…{/b}",        VJavaSyntaxHighlighter.MARKUP_TAG),
        new AttributesDescriptor("Strings & Rich Text//Markup attribute",           VJavaSyntaxHighlighter.MARKUP_ATTRIBUTE),
        new AttributesDescriptor("Strings & Rich Text//Dialogue beat [beat 400ms]",  VJavaSyntaxHighlighter.DIALOGUE_BEAT),
        new AttributesDescriptor("Strings & Rich Text//Codex / evidence link",      VJavaSyntaxHighlighter.CODEX_LINK),
        new AttributesDescriptor("Strings & Rich Text//ICU message keyword",        VJavaSyntaxHighlighter.ICU_KEYWORD),
        new AttributesDescriptor("Strings & Rich Text//Hex color literal",          VJavaSyntaxHighlighter.HEX_COLOR),

        new AttributesDescriptor("Literals & Operators//Keyword",                   VJavaSyntaxHighlighter.KEYWORD),
        new AttributesDescriptor("Literals & Operators//Predefined symbol",         VJavaSyntaxHighlighter.PREDEFINED),
        new AttributesDescriptor("Literals & Operators//Number",                    VJavaSyntaxHighlighter.NUMBER),
        new AttributesDescriptor("Literals & Operators//Operation sign",            VJavaSyntaxHighlighter.OPERATION_SIGN),
        new AttributesDescriptor("Literals & Operators//Dollar ($) prefix",         VJavaSyntaxHighlighter.DOLLAR),
        new AttributesDescriptor("Literals & Operators//Arrow (->, =>, |>)",        VJavaSyntaxHighlighter.ARROW),
        new AttributesDescriptor("Literals & Operators//Colon (:)",                 VJavaSyntaxHighlighter.COLON),
        new AttributesDescriptor("Literals & Operators//Parentheses",               VJavaSyntaxHighlighter.PARENTHESES),
        new AttributesDescriptor("Literals & Operators//Brackets",                  VJavaSyntaxHighlighter.BRACKETS),
        new AttributesDescriptor("Literals & Operators//Braces",                    VJavaSyntaxHighlighter.BRACES),
        new AttributesDescriptor("Literals & Operators//Comma",                     VJavaSyntaxHighlighter.COMMA),
        new AttributesDescriptor("Literals & Operators//Dot",                       VJavaSyntaxHighlighter.DOT),
        new AttributesDescriptor("Literals & Operators//Semicolon",                 VJavaSyntaxHighlighter.SEMICOLON),
        new AttributesDescriptor("Literals & Operators//Identifier",                VJavaSyntaxHighlighter.IDENTIFIER),

        new AttributesDescriptor("Java 21 Injection//Delimiter (@->{ }<<)",         VJavaSyntaxHighlighter.JAVA_BLOCK_DELIMITER),
        new AttributesDescriptor("Java 21 Injection//Content",                      VJavaSyntaxHighlighter.JAVA_BLOCK_CONTENT),
        new AttributesDescriptor("Java 21 Injection//Doc prefix (:: …)",            VJavaSyntaxHighlighter.DOC_PREFIX),
        new AttributesDescriptor("Bad character",                                   VJavaSyntaxHighlighter.BAD_CHARACTER),
    };

    @NonNls
    private static final String DEMO =
        """
        # vJava 1.1 – KAGAYAKI Script & Typed Core Showcase
        <kw>config</kw><col>:</col>
            <prop>title</prop> <op>=</op> <str>"Das Geheimnis des Steintors"</str>

        <kw>define</kw> <chr>lena</chr> <op>=</op> <pre>Character</pre>(<str>"Lena"</str>, <prop>color</prop><op>=</op><str>"<hex>#58a6ff</hex>"</str>)
        <kw>define</kw> <cnst>MAX_HP</cnst> <op>=</op> <num>100</num>
        <kw>default</kw> <mvar>punkte</mvar> <op>=</op> <num>3</num>
        <kw>image</kw> <imgt>lena</imgt> <attr>happy</attr> <op>=</op> <spfx>path</spfx><str>"assets/char/lena_happy.png"</str>
        <kw>image</kw> <imgt>bg_ruine</imgt> <op>=</op> <str>"assets/bg/ruine.png"</str>

        <kw>transform</kw> <trn>schweben</trn><col>:</col>
            <prop>ypos</prop> <num>500</num>
            <pre>easeinout</pre> <num>1.0</num> <prop>ypos</prop> <num>480</num>
            <kw>repeat</kw>

        <kw>record</kw> <typ>Item</typ>(<prm>name</prm><col>:</col> <btyp>String</btyp>, <prm>wert</prm><col>:</col> <btyp>Int</btyp>)

        <ann>@pure</ann>
        <kw>def</kw> <fnd>bonus</fnd>(<prm>basis</prm><col>:</col> <btyp>Int</btyp>) <arrow>-></arrow> <btyp>Int</btyp> <op>=</op> <prm>basis</prm> <op>+</op> <num>25</num>

        <doc>/// Szene im Hof. @param ziel Ziel-Label [[ende]]</doc>
        <kw>label</kw> <lbld>start</lbld>(<prm>ziel</prm>)<col>:</col>
            <kw>scene</kw> <imgt>bg_ruine</imgt> <kw>with</kw> <pre>dissolve</pre>(<num>0.8</num>)
            <kw>show</kw> <chr>lena</chr> <attr>happy</attr> <kw>at</kw> <trn>schweben</trn>
            <kw>spawn3d</kw> <ann>@figure</ann> <kw>at</kw> <num>0</num> <num>0</num> <op>-</op><num>3</num>
            <chr>lena</chr> <str>"Hallo <itp>[ziel]</itp>! <beat>[beat 300ms]</beat><mt>{color=</mt><hex>#58a6ff</hex><mt>}</mt>Kraft<mt>{/color}</mt> <cdx>[[codex:tor|Steintor]]</cdx> (<esc>\\n</esc> <icu>{punkte, plural, =0 {leer} one {ein Punkt} other {# Punkte}}</icu>)."</str>
            <dollar>$</dollar> <mvar>punkte</mvar> <op>+=</op> <fnc>bonus</fnc>(<cnst>MAX_HP</cnst>)
            <kw>if</kw> <mvar>punkte</mvar> <op>>=</op> <num>10</num> <op>and</op> <kw>not</kw> <kw>false</kw><col>:</col>
                <kw>jump</kw> <lblr>old_scene</lblr>
            <docp>:: Native Java 21 Logic </docp><jdel>@->{</jdel><jc>
                state.set("bonus", bonus(10));
                engine.logInfo("Szene gestartet");
            </jc><jdel>}<<</jdel>
            <kw>explore3d</kw> <id>first</id>

        <kw>label</kw> <lbld>old_scene</lbld><col>:</col>  # @deprecated use ende
            <kw>jump</kw> <lblr>ende</lblr>

        <kw>label</kw> <lbld>ende</lbld><col>:</col>
            <kw>return</kw>
        """;

    @Override
    public @Nullable Icon getIcon() {
        return VJavaIcons.FILE;
    }

    @Override
    public @NotNull SyntaxHighlighter getHighlighter() {
        return new VJavaSyntaxHighlighter();
    }

    @Override
    public @NonNls @NotNull String getDemoText() {
        return DEMO;
    }

    @Override
    public @Nullable Map<String, TextAttributesKey> getAdditionalHighlightingTagToDescriptorMap() {
        return Map.ofEntries(
            Map.entry("kw",     VJavaSyntaxHighlighter.KEYWORD),
            Map.entry("btyp",   VJavaSyntaxHighlighter.BUILTIN_TYPE),
            Map.entry("typ",    VJavaSyntaxHighlighter.TYPE_NAME),
            Map.entry("pre",    VJavaSyntaxHighlighter.PREDEFINED),
            Map.entry("ann",    VJavaSyntaxHighlighter.ANNOTATION),
            Map.entry("lbld",   VJavaSyntaxHighlighter.LABEL_DECLARATION),
            Map.entry("lblr",   VJavaSyntaxHighlighter.LABEL_REFERENCE),
            Map.entry("chr",    VJavaSyntaxHighlighter.CHARACTER_SPEAKER),
            Map.entry("imgt",   VJavaSyntaxHighlighter.IMAGE_TAG),
            Map.entry("attr",   VJavaSyntaxHighlighter.SPRITE_ATTRIBUTE),
            Map.entry("scr",    VJavaSyntaxHighlighter.SCREEN_NAME),
            Map.entry("trn",    VJavaSyntaxHighlighter.TRANSFORM_NAME),
            Map.entry("fnd",    VJavaSyntaxHighlighter.FUNCTION_DECLARATION),
            Map.entry("fnc",    VJavaSyntaxHighlighter.FUNCTION_CALL),
            Map.entry("prm",    VJavaSyntaxHighlighter.PARAMETER),
            Map.entry("cnst",   VJavaSyntaxHighlighter.CONSTANT),
            Map.entry("mvar",   VJavaSyntaxHighlighter.MUTABLE_VARIABLE),
            Map.entry("prop",   VJavaSyntaxHighlighter.PROPERTY_KEY),
            Map.entry("dep",    VJavaSyntaxHighlighter.DEPRECATED_SYMBOL),
            Map.entry("str",    VJavaSyntaxHighlighter.STRING),
            Map.entry("spfx",   VJavaSyntaxHighlighter.STRING_PREFIX),
            Map.entry("esc",    VJavaSyntaxHighlighter.STRING_ESCAPE),
            Map.entry("itp",    VJavaSyntaxHighlighter.INTERPOLATION),
            Map.entry("mt",     VJavaSyntaxHighlighter.MARKUP_TAG),
            Map.entry("mta",    VJavaSyntaxHighlighter.MARKUP_ATTRIBUTE),
            Map.entry("beat",   VJavaSyntaxHighlighter.DIALOGUE_BEAT),
            Map.entry("cdx",    VJavaSyntaxHighlighter.CODEX_LINK),
            Map.entry("icu",    VJavaSyntaxHighlighter.ICU_KEYWORD),
            Map.entry("hex",    VJavaSyntaxHighlighter.HEX_COLOR),
            Map.entry("num",    VJavaSyntaxHighlighter.NUMBER),
            Map.entry("op",     VJavaSyntaxHighlighter.OPERATION_SIGN),
            Map.entry("dollar", VJavaSyntaxHighlighter.DOLLAR),
            Map.entry("arrow",  VJavaSyntaxHighlighter.ARROW),
            Map.entry("col",    VJavaSyntaxHighlighter.COLON),
            Map.entry("id",     VJavaSyntaxHighlighter.IDENTIFIER),
            Map.entry("doc",    VJavaSyntaxHighlighter.DOC_COMMENT),
            Map.entry("docp",   VJavaSyntaxHighlighter.DOC_PREFIX),
            Map.entry("jdel",   VJavaSyntaxHighlighter.JAVA_BLOCK_DELIMITER),
            Map.entry("jc",     VJavaSyntaxHighlighter.JAVA_BLOCK_CONTENT)
        );
    }

    @Override
    public AttributesDescriptor @NotNull [] getAttributeDescriptors() {
        return DESCRIPTORS;
    }

    @Override
    public ColorDescriptor @NotNull [] getColorDescriptors() {
        return ColorDescriptor.EMPTY_ARRAY;
    }

    @Override
    public @NotNull String getDisplayName() {
        return "vjava";
    }
}
