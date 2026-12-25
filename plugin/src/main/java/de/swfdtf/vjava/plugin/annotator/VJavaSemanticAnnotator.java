package de.swfdtf.vjava.plugin.annotator;

import com.intellij.lang.ASTNode;
import com.intellij.lang.annotation.AnnotationHolder;
import com.intellij.lang.annotation.Annotator;
import com.intellij.lang.annotation.HighlightSeverity;
import com.intellij.openapi.editor.colors.TextAttributesKey;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.TokenType;
import com.intellij.psi.tree.IElementType;
import com.intellij.psi.util.CachedValueProvider;
import com.intellij.psi.util.CachedValuesManager;
import com.intellij.psi.util.PsiModificationTracker;
import com.intellij.psi.util.PsiTreeUtil;
import de.swfdtf.vjava.plugin.highlighting.VJavaSyntaxHighlighter;
import de.swfdtf.vjava.plugin.lang.VJavaElementTypes;
import de.swfdtf.vjava.plugin.lang.VJavaPsiFile;
import de.swfdtf.vjava.plugin.lang.VJavaTokenTypes;
import de.swfdtf.vjava.plugin.psi.VJavaFiles;
import de.swfdtf.vjava.plugin.psi.VJavaNamedDeclaration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Context-aware semantic highlighter for {@code .vjava} files.
 *
 * <p>Distinguishes labels (declarations vs references), character speakers, sprite attributes,
 * image/3D tags, screens, transforms, functions, parameters, constants vs mutable variables,
 * property keys, types, doc comment tags/links, contextual DSL commands, and {@code @deprecated} symbols.</p>
 */
public final class VJavaSemanticAnnotator implements Annotator {

    private static final Pattern DOC_TAG = Pattern.compile("@(param|returns?)\\b(?:\\s+([A-Za-z_][A-Za-z0-9_]*))?");
    private static final Pattern DOC_LINK = Pattern.compile("\\[\\[([A-Za-z_][A-Za-z0-9_]*)]]");

    private static final Set<String> CONTEXTUAL_COMMANDS = Set.of(
            "rotate", "scale", "camera", "shake", "patrol", "follow", "spawn", "despawn", "attach", "ysort",
            "time_scale", "anim_state", "collision_mask", "hitbox", "trigger_zone", "solid_platform",
            "moving_platform", "collider", "climb_zone", "surface_friction", "knockback", "impulse", "attract",
            "random", "weight", "set", "local", "after", "signal", "body", "tab", "transition",
            "floor", "box", "sphere", "cylinder", "plane", "billboard", "mesh", "on_click",
            "state", "stinger", "stem", "sequence", "action", "tempo", "meter", "initial", "quantize",
            "priority", "consumes", "window_ms", "triggers", "trigger", "start_zone", "end_zone", "force");

    private static final Set<String> PROPERTY_KEYS = Set.of(
            "xpos", "ypos", "xanchor", "yanchor", "xalign", "yalign", "align", "pos", "anchor",
            "zoom", "xzoom", "yzoom", "alpha", "blur", "crop", "matrixcolor", "parallax_x", "parallax_y",
            "spacing", "xspacing", "yspacing", "size", "color", "outline_color", "who_color", "who_outline_color",
            "background", "border_color", "border_thickness", "corner_radius", "padding", "xpadding", "ypadding",
            "xsize", "ysize", "width", "height", "sensitive", "enabled", "selected", "action", "value",
            "placeholder", "drop_shadow", "cps", "scrollbars", "yinitial", "cols", "cell_width", "cell_height",
            "direction", "wrap", "justify", "align_items", "align_content", "gap", "row_gap", "column_gap",
            "stiffness", "damping", "mass", "roughness", "metallic", "density", "falloff", "strength", "range",
            "shadows", "ambient", "texture", "repeat", "solid", "dynamic", "fov", "tint",
            "position", "rotation", "visible", "animation", "voice_tag", "textbox", "voice_bleep",
            "options", "hover", "idle", "insensitive", "ground", "drag_name", "payload", "draggable",
            "droppable", "drop_target", "snappable", "min", "step");

    private static final Set<String> BUILTIN_FUNCTIONS = Set.of(
            "Jump", "Call", "ShowMenu", "Hide", "Start", "Return", "QuickSave", "QuickLoad", "Quit",
            "bind", "twoWay", "print", "str", "toInt", "toFloat", "sqrt", "atan2", "map", "filter", "fold",
            "take", "frame", "sleep", "trace", "channel", "send", "recv", "close",
            "cancel", "cancel_task", "is_cancelled", "await_all", "await_race", "quote", "unquote");

    private static final Set<String> TYPE_DECL_KEYWORDS = Set.of("record", "struct", "enum", "trait", "type", "typealias", "newtype");
    private static final Set<String> FUNCTION_DECL_KEYWORDS = Set.of(
            "def", "fn", "defmacro", "macro", "music_graph", "dsp_bus", "audio_zone",
            "input_set", "combo", "trigger_profile", "behavior");
    private static final Set<String> IMAGE_DECL_KEYWORDS = Set.of("image", "layeredimage", "object3d", "room3d");
    private static final Set<String> STAGE_TARGET_COMMANDS = Set.of(
            "show", "scene", "hide", "scene3d", "spawn3d", "despawn3d", "set3d", "material3d", "light3d", "zone3d");
    private static final Set<String> BLOCK_PROP_CONTAINERS = Set.of("config", "startup", "theme", "set");

    @Override
    public void annotate(@NotNull PsiElement element, @NotNull AnnotationHolder holder) {
        ASTNode node = element.getNode();
        if (node == null || !(element.getContainingFile() instanceof VJavaPsiFile file)) {
            return;
        }

        if (node.getElementType() == VJavaTokenTypes.DOC_COMMENT) {
            annotateDocComment(element, holder);
            return;
        }

        if (element instanceof VJavaNamedDeclaration decl) {
            annotateDeclaration(decl, holder);
            return;
        }

        if (node.getElementType() != VJavaTokenTypes.IDENTIFIER) {
            return;
        }

        // Declaration names & header parameters are highlighted by annotateDeclaration
        if (isDeclarationName(element)) {
            return;
        }

        PsiElement parent = element.getParent();
        if (parent instanceof VJavaNamedDeclaration) {
            // Parameter names or multi-word declaration parts handled in annotateDeclaration
            return;
        }

        ProjectSymbols symbols = ProjectSymbols.of(file);
        String name = element.getText();
        TextAttributesKey key = classifyIdentifier(element, file, symbols, name);
        if (key != null) {
            applyKey(element.getTextRange(), key, holder);
        }

        if (symbols.deprecated.contains(name) && !isAssignmentLhs(element)) {
            applyKey(element.getTextRange(), VJavaSyntaxHighlighter.DEPRECATED_SYMBOL, holder);
        }
    }

    private static void annotateDocComment(@NotNull PsiElement element, @NotNull AnnotationHolder holder) {
        String text = element.getText();
        int base = element.getTextRange().getStartOffset();

        Matcher tagMatcher = DOC_TAG.matcher(text);
        while (tagMatcher.find()) {
            int tagStart = base + tagMatcher.start();
            int tagEnd = base + tagMatcher.start(1) + tagMatcher.group(1).length();
            applyKey(TextRange.create(tagStart, tagEnd), VJavaSyntaxHighlighter.DOC_COMMENT_TAG, holder);
            if (tagMatcher.group(2) != null) {
                applyKey(TextRange.create(base + tagMatcher.start(2), base + tagMatcher.end(2)),
                        VJavaSyntaxHighlighter.PARAMETER, holder);
            }
        }

        Matcher linkMatcher = DOC_LINK.matcher(text);
        while (linkMatcher.find()) {
            applyKey(TextRange.create(base + linkMatcher.start(), base + linkMatcher.end()),
                    VJavaSyntaxHighlighter.DOC_COMMENT_LINK, holder);
        }
    }

    private static void annotateDeclaration(@NotNull VJavaNamedDeclaration decl, @NotNull AnnotationHolder holder) {
        String kind = decl.getKind();
        PsiElement nameId = decl.getNameIdentifier();
        if (nameId != null) {
            TextAttributesKey key = declarationKey(decl, kind);
            if (key != null) {
                applyKey(nameId.getTextRange(), key, holder);
            }
            if ("image".equals(kind)) {
                for (PsiElement e = nextVisible(nameId); e != null && isOnHeaderLine(decl, e); e = nextVisible(e)) {
                    ASTNode en = e.getNode();
                    if (en != null && en.getElementType() == VJavaTokenTypes.OPERATION_SIGN && "=".equals(e.getText())) {
                        break;
                    }
                    if (en != null && en.getElementType() == VJavaTokenTypes.IDENTIFIER) {
                        applyKey(e.getTextRange(), VJavaSyntaxHighlighter.SPRITE_ATTRIBUTE, holder);
                    }
                }
            }
        }

        // Highlight parameter names inside (...) in declaration headers (label, screen, def, record, macro, ...)
        boolean inParams = false;
        boolean expectType = false;
        for (PsiElement child = decl.getFirstChild(); child != null; child = child.getNextSibling()) {
            ASTNode cn = child.getNode();
            if (cn == null) {
                continue;
            }
            IElementType ct = cn.getElementType();
            if (ct == VJavaElementTypes.BLOCK || ct == VJavaElementTypes.EXPRESSION) {
                break;
            }
            if (ct == VJavaTokenTypes.LPAREN) {
                inParams = true;
                expectType = false;
            } else if (ct == VJavaTokenTypes.RPAREN) {
                inParams = false;
                expectType = false;
            } else if (ct == VJavaTokenTypes.ARROW) {
                expectType = true;
            } else if (inParams && ct == VJavaTokenTypes.COLON) {
                expectType = true;
            } else if (inParams && ct == VJavaTokenTypes.COMMA) {
                expectType = false;
            } else if (ct == VJavaTokenTypes.IDENTIFIER) {
                if (expectType) {
                    applyKey(child.getTextRange(), VJavaSyntaxHighlighter.TYPE_NAME, holder);
                } else if (inParams) {
                    applyKey(child.getTextRange(), VJavaSyntaxHighlighter.PARAMETER, holder);
                }
            }
        }
    }

    private static @Nullable TextAttributesKey declarationKey(@NotNull VJavaNamedDeclaration decl, @NotNull String kind) {
        if ("label".equals(kind)) {
            return VJavaSyntaxHighlighter.LABEL_DECLARATION;
        }
        if ("screen".equals(kind)) {
            return VJavaSyntaxHighlighter.SCREEN_NAME;
        }
        if ("transform".equals(kind)) {
            return VJavaSyntaxHighlighter.TRANSFORM_NAME;
        }
        if ("default".equals(kind)) {
            return VJavaSyntaxHighlighter.MUTABLE_VARIABLE;
        }
        if ("define".equals(kind)) {
            return decl.getText().matches("(?s).*\\bCharacter\\s*\\(.*")
                    ? VJavaSyntaxHighlighter.CHARACTER_SPEAKER
                    : VJavaSyntaxHighlighter.CONSTANT;
        }
        if (IMAGE_DECL_KEYWORDS.contains(kind)) {
            return VJavaSyntaxHighlighter.IMAGE_TAG;
        }
        if (FUNCTION_DECL_KEYWORDS.contains(kind)) {
            return VJavaSyntaxHighlighter.FUNCTION_DECLARATION;
        }
        if (TYPE_DECL_KEYWORDS.contains(kind)) {
            return VJavaSyntaxHighlighter.TYPE_NAME;
        }
        return null;
    }

    private static @Nullable TextAttributesKey classifyIdentifier(@NotNull PsiElement element,
                                                                  @NotNull PsiFile file,
                                                                  @NotNull ProjectSymbols symbols,
                                                                  @NotNull String name) {
        PsiElement parent = element.getParent();
        ASTNode parentNode = parent == null ? null : parent.getNode();
        IElementType parentType = parentNode == null ? null : parentNode.getElementType();

        PsiElement prev = prevVisible(element);
        PsiElement next = nextVisible(element);

        // 1. Contextual command keywords at statement head
        if (prev == null && (parentType == VJavaElementTypes.COMMAND_STATEMENT
                || parentType == VJavaElementTypes.WIDGET_STATEMENT)
                && CONTEXTUAL_COMMANDS.contains(name)) {
            return VJavaSyntaxHighlighter.KEYWORD;
        }

        // 2. Dialogue statement: speaker + optional sprite attributes
        if (parentType == VJavaElementTypes.DIALOGUE_STATEMENT) {
            if (prev == null) {
                return VJavaSyntaxHighlighter.CHARACTER_SPEAKER;
            }
            if (isBeforeStringLiteral(element)) {
                return VJavaSyntaxHighlighter.SPRITE_ATTRIBUTE;
            }
        }

        // 3. Jump / call / menu arrow / spawn_cutscene targets
        if (prev != null) {
            String prevText = prev.getText();
            IElementType prevType = prev.getNode() != null ? prev.getNode().getElementType() : null;
            if (prevType == VJavaTokenTypes.ARROW && "->".equals(prevText)) {
                return VJavaSyntaxHighlighter.LABEL_REFERENCE;
            }
            if ("jump".equals(prevText) || "call".equals(prevText) || "spawn_cutscene".equals(prevText)) {
                if (next != null && next.getNode() != null && next.getNode().getElementType() == VJavaTokenTypes.LPAREN) {
                    return symbols.labels.contains(name)
                            ? VJavaSyntaxHighlighter.LABEL_REFERENCE
                            : VJavaSyntaxHighlighter.FUNCTION_CALL;
                }
                return VJavaSyntaxHighlighter.LABEL_REFERENCE;
            }
        }

        // 4. Stage & 3D commands (show, scene, hide, scene3d, spawn3d, ...)
        if (parentType == VJavaElementTypes.COMMAND_STATEMENT) {
            PsiElement head = firstVisibleChild(parent);
            if (head != null && STAGE_TARGET_COMMANDS.contains(head.getText()) && head != element) {
                if (prev == head) {
                    if (symbols.characters.contains(name)) {
                        return VJavaSyntaxHighlighter.CHARACTER_SPEAKER;
                    }
                    return VJavaSyntaxHighlighter.IMAGE_TAG;
                }
                if (prev != null && "at".equals(prev.getText()) && symbols.transforms.contains(name)) {
                    return VJavaSyntaxHighlighter.TRANSFORM_NAME;
                }
                if (isBeforeAtOrWithOrColon(element)) {
                    return VJavaSyntaxHighlighter.SPRITE_ATTRIBUTE;
                }
            }
        }

        // 5. Assignment target: $ x = ... or local $x = ...
        if (prev != null && prev.getNode() != null && prev.getNode().getElementType() == VJavaTokenTypes.DOLLAR) {
            return VJavaSyntaxHighlighter.MUTABLE_VARIABLE;
        }

        // 6. Named arguments (x = ...) and property keys in config/startup/theme/set/ATL/UI/3D
        if (next != null && next.getNode() != null && next.getNode().getElementType() == VJavaTokenTypes.OPERATION_SIGN
                && "=".equals(next.getText())) {
            if (!isLetOrVarDecl(prev)) {
                if (isInBlockHeader(parent, BLOCK_PROP_CONTAINERS) || isInsideParens(element)) {
                    return VJavaSyntaxHighlighter.PROPERTY_KEY;
                }
            }
        }
        if ((parentType == VJavaElementTypes.COMMAND_STATEMENT || parentType == VJavaElementTypes.WIDGET_STATEMENT)
                && PROPERTY_KEYS.contains(name)) {
            return VJavaSyntaxHighlighter.PROPERTY_KEY;
        }

        // 7. Type annotations after ':' or '->' in typed core expressions/headers
        if (prev != null && (prev.getNode().getElementType() == VJavaTokenTypes.COLON
                || prev.getNode().getElementType() == VJavaTokenTypes.ARROW)
                && (Character.isUpperCase(name.charAt(0)) || symbols.types.contains(name))) {
            return VJavaSyntaxHighlighter.TYPE_NAME;
        }

        // 8. Function / action / constructor calls: ident(
        if (next != null && next.getNode() != null && next.getNode().getElementType() == VJavaTokenTypes.LPAREN) {
            if (BUILTIN_FUNCTIONS.contains(name)) {
                return VJavaSyntaxHighlighter.PREDEFINED;
            }
            if (symbols.types.contains(name)) {
                return VJavaSyntaxHighlighter.TYPE_NAME;
            }
            return VJavaSyntaxHighlighter.FUNCTION_CALL;
        }

        // 9. Enclosing declaration parameters & file locals
        Set<String> params = enclosingParameters(element);
        if (params.contains(name)) {
            return VJavaSyntaxHighlighter.PARAMETER;
        }
        FileLocals locals = FileLocals.of(file);
        if (locals.mutableVars.contains(name) || symbols.mutableVars.contains(name)) {
            return VJavaSyntaxHighlighter.MUTABLE_VARIABLE;
        }
        if (locals.constants.contains(name) || symbols.constants.contains(name)) {
            return VJavaSyntaxHighlighter.CONSTANT;
        }
        if (symbols.characters.contains(name)) {
            return VJavaSyntaxHighlighter.CHARACTER_SPEAKER;
        }
        if (symbols.types.contains(name)) {
            return VJavaSyntaxHighlighter.TYPE_NAME;
        }
        if (symbols.functions.contains(name)) {
            return VJavaSyntaxHighlighter.FUNCTION_CALL;
        }
        if (symbols.screens.contains(name)) {
            return VJavaSyntaxHighlighter.SCREEN_NAME;
        }
        if (symbols.transforms.contains(name)) {
            return VJavaSyntaxHighlighter.TRANSFORM_NAME;
        }
        if (symbols.images.contains(name)) {
            return VJavaSyntaxHighlighter.IMAGE_TAG;
        }
        return null;
    }

    private static boolean isDeclarationName(PsiElement leaf) {
        return leaf.getParent() instanceof VJavaNamedDeclaration decl && decl.getNameIdentifier() == leaf;
    }

    private static boolean isAssignmentLhs(PsiElement leaf) {
        PsiElement prev = prevVisible(leaf);
        return prev != null && prev.getNode() != null && prev.getNode().getElementType() == VJavaTokenTypes.DOLLAR;
    }

    private static boolean isLetOrVarDecl(@Nullable PsiElement prev) {
        if (prev == null) {
            return false;
        }
        String t = prev.getText();
        return "let".equals(t) || "var".equals(t) || "define".equals(t) || "default".equals(t);
    }

    private static boolean isInBlockHeader(@Nullable PsiElement stmt, @NotNull Set<String> headers) {
        if (stmt == null) {
            return false;
        }
        PsiElement block = stmt.getParent();
        if (block == null || block.getNode() == null || block.getNode().getElementType() != VJavaElementTypes.BLOCK) {
            return false;
        }
        PsiElement owner = block.getParent();
        PsiElement head = firstVisibleChild(owner);
        return head != null && headers.contains(head.getText());
    }

    private static boolean isInsideParens(@NotNull PsiElement element) {
        int depth = 0;
        for (PsiElement p = prevVisible(element); p != null; p = prevVisible(p)) {
            IElementType t = p.getNode() != null ? p.getNode().getElementType() : null;
            if (t == VJavaTokenTypes.RPAREN) {
                depth++;
            } else if (t == VJavaTokenTypes.LPAREN) {
                if (depth == 0) {
                    return true;
                }
                depth--;
            }
        }
        return false;
    }

    private static boolean isBeforeStringLiteral(@NotNull PsiElement element) {
        for (PsiElement n = element.getNextSibling(); n != null; n = n.getNextSibling()) {
            ASTNode nn = n.getNode();
            if (nn != null && nn.getElementType() == VJavaElementTypes.STRING_LITERAL) {
                return true;
            }
        }
        return false;
    }

    private static boolean isBeforeAtOrWithOrColon(@NotNull PsiElement element) {
        for (PsiElement p = prevVisible(element); p != null; p = prevVisible(p)) {
            String t = p.getText();
            if ("at".equals(t) || "with".equals(t) || ":".equals(t)) {
                return false;
            }
        }
        return true;
    }

    private static boolean isOnHeaderLine(@NotNull VJavaNamedDeclaration decl, @NotNull PsiElement child) {
        for (PsiElement p = decl.getFirstChild(); p != null; p = p.getNextSibling()) {
            ASTNode pn = p.getNode();
            if (pn != null && (pn.getElementType() == VJavaElementTypes.BLOCK
                    || pn.getElementType() == VJavaElementTypes.EXPRESSION)) {
                return child.getTextOffset() < p.getTextOffset();
            }
        }
        return true;
    }

    private static @NotNull Set<String> enclosingParameters(@NotNull PsiElement element) {
        VJavaNamedDeclaration decl = PsiTreeUtil.getParentOfType(element, VJavaNamedDeclaration.class);
        if (decl == null) {
            return Set.of();
        }
        Set<String> params = new HashSet<>();
        boolean inParens = false;
        boolean expectType = false;
        for (PsiElement c = decl.getFirstChild(); c != null; c = c.getNextSibling()) {
            ASTNode cn = c.getNode();
            if (cn == null) {
                continue;
            }
            IElementType ct = cn.getElementType();
            if (ct == VJavaElementTypes.BLOCK || ct == VJavaElementTypes.EXPRESSION || ct == VJavaTokenTypes.RPAREN) {
                break;
            }
            if (ct == VJavaTokenTypes.LPAREN) {
                inParens = true;
            } else if (inParens && ct == VJavaTokenTypes.COLON) {
                expectType = true;
            } else if (inParens && ct == VJavaTokenTypes.COMMA) {
                expectType = false;
            } else if (inParens && !expectType && ct == VJavaTokenTypes.IDENTIFIER) {
                params.add(c.getText());
            }
        }
        return params;
    }

    private static @Nullable PsiElement prevVisible(@NotNull PsiElement e) {
        PsiElement p = e.getPrevSibling();
        while (p != null && p.getNode() != null && p.getNode().getElementType() == TokenType.WHITE_SPACE) {
            p = p.getPrevSibling();
        }
        return p;
    }

    private static @Nullable PsiElement nextVisible(@NotNull PsiElement e) {
        PsiElement n = e.getNextSibling();
        while (n != null && n.getNode() != null && n.getNode().getElementType() == TokenType.WHITE_SPACE) {
            n = n.getNextSibling();
        }
        return n;
    }

    private static @Nullable PsiElement firstVisibleChild(@Nullable PsiElement parent) {
        if (parent == null) {
            return null;
        }
        PsiElement c = parent.getFirstChild();
        while (c != null && c.getNode() != null && c.getNode().getElementType() == TokenType.WHITE_SPACE) {
            c = c.getNextSibling();
        }
        return c;
    }

    private static void applyKey(@NotNull TextRange range,
                                 @NotNull TextAttributesKey key,
                                 @NotNull AnnotationHolder holder) {
        holder.newSilentAnnotation(HighlightSeverity.INFORMATION)
                .range(range)
                .textAttributes(key)
                .create();
    }

    /** Cached project-wide symbol sets for fast O(1) semantic lookup. */
    private static final class ProjectSymbols {
        final Set<String> labels = new HashSet<>();
        final Set<String> characters = new HashSet<>();
        final Set<String> constants = new HashSet<>();
        final Set<String> mutableVars = new HashSet<>();
        final Set<String> images = new HashSet<>();
        final Set<String> screens = new HashSet<>();
        final Set<String> transforms = new HashSet<>();
        final Set<String> functions = new HashSet<>();
        final Set<String> types = new HashSet<>();
        final Set<String> deprecated = new HashSet<>();

        static ProjectSymbols of(@NotNull PsiFile origin) {
            Project project = origin.getProject();
            return CachedValuesManager.getManager(project).getCachedValue(project, () -> {
                ProjectSymbols s = new ProjectSymbols();
                for (PsiFile file : VJavaFiles.all(project)) {
                    String text = file.getText();
                    boolean hasDep = text.contains("@deprecated");
                    for (VJavaNamedDeclaration decl
                            : PsiTreeUtil.findChildrenOfType(file, VJavaNamedDeclaration.class)) {
                        String name = decl.getName();
                        if (name == null) {
                            continue;
                        }
                        String kind = decl.getKind();
                        switch (kind) {
                            case "label" -> s.labels.add(name);
                            case "define" -> {
                                if (decl.getText().matches("(?s).*\\bCharacter\\s*\\(.*")) {
                                    s.characters.add(name);
                                } else {
                                    s.constants.add(name);
                                }
                            }
                            case "default" -> s.mutableVars.add(name);
                            case "screen" -> s.screens.add(name);
                            case "transform" -> s.transforms.add(name);
                            case "image", "layeredimage", "object3d", "room3d" -> s.images.add(name);
                            default -> {
                                if (FUNCTION_DECL_KEYWORDS.contains(kind)) {
                                    s.functions.add(name);
                                } else if (TYPE_DECL_KEYWORDS.contains(kind)) {
                                    s.types.add(name);
                                }
                            }
                        }
                        if (hasDep && decl.getNameIdentifier() != null) {
                            int offset = decl.getNameIdentifier().getTextOffset();
                            int lineEnd = text.indexOf('\n', offset);
                            String line = text.substring(offset, lineEnd < 0 ? text.length() : lineEnd);
                            if (line.contains("@deprecated")) {
                                s.deprecated.add(decl.getNameIdentifier().getText());
                            }
                        }
                    }
                }
                return CachedValueProvider.Result.create(s, PsiModificationTracker.MODIFICATION_COUNT);
            });
        }
    }

    /** Cached per-file local variables ({@code let}, {@code var}, {@code $}, {@code local}). */
    private static final class FileLocals {
        final Set<String> constants = new HashSet<>();
        final Set<String> mutableVars = new HashSet<>();

        static FileLocals of(@NotNull PsiFile file) {
            return CachedValuesManager.getCachedValue(file, () -> {
                FileLocals locals = new FileLocals();
                for (var sym : VJavaFiles.symbols(file).declarations()) {
                    if ("variable".equals(sym.type())) {
                        locals.constants.add(sym.name());
                    } else if ("mutable".equals(sym.type())) {
                        locals.mutableVars.add(sym.name());
                    }
                }
                // Also capture $ x = ... and local $x = ... mutable assignments
                for (PsiElement e = PsiTreeUtil.getDeepestFirst(file); e != null; e = PsiTreeUtil.nextLeaf(e)) {
                    if (e.getNode() != null && e.getNode().getElementType() == VJavaTokenTypes.DOLLAR) {
                        PsiElement target = PsiTreeUtil.nextVisibleLeaf(e);
                        if (target != null && target.getNode() != null
                                && target.getNode().getElementType() == VJavaTokenTypes.IDENTIFIER) {
                            locals.mutableVars.add(target.getText());
                        }
                    }
                }
                return CachedValueProvider.Result.create(locals, file);
            });
        }
    }
}
