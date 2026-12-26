package de.swfdtf.parser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Typisierte AST-Fassaden über dem verlustfreien vJava-CST ({@code #5223}, {@code #5226}).
 *
 * <p>Jede Fassade kapselt einen {@link SyntaxNode} und bietet Zugriffsmethoden für die in der
 * Grammatik benannten Kinder. Fehlende (z. B. in halbfertigem Code) Kinder liefern {@code null}
 * bzw. leere Listen. Knotenkategorien sind {@code sealed interface}s mit {@code cast}.</p>
 *
 * <p>GENERIERT aus vjava.ungram durch VJavaGrammarCodegen — nicht von Hand bearbeiten
 * (./gradlew generateVJavaGrammar).</p>
 */
public final class VJavaCstNodes {

    private static final Set<VJavaSyntaxKind> KINDS_ITEM =
            Collections.unmodifiableSet(EnumSet.of(VJavaSyntaxKind.MODULE_DECL, VJavaSyntaxKind.IMPORT_DECL,
                    VJavaSyntaxKind.JAVA_IMPORT_DECL, VJavaSyntaxKind.FROM_IMPORT_DECL, VJavaSyntaxKind.EXPORT_DECL,
                    VJavaSyntaxKind.FN_DECL, VJavaSyntaxKind.RECORD_DECL, VJavaSyntaxKind.ENUM_DECL,
                    VJavaSyntaxKind.LET_STMT, VJavaSyntaxKind.ASSIGN_STMT, VJavaSyntaxKind.DEFINE_DECL,
                    VJavaSyntaxKind.LABEL_DECL, VJavaSyntaxKind.MENU_STMT, VJavaSyntaxKind.IF_STMT,
                    VJavaSyntaxKind.WHILE_STMT, VJavaSyntaxKind.JUMP_STMT, VJavaSyntaxKind.CALL_STMT,
                    VJavaSyntaxKind.RETURN_STMT, VJavaSyntaxKind.SAY_STMT, VJavaSyntaxKind.JAVA_BLOCK_STMT,
                    VJavaSyntaxKind.MATCH_ARM, VJavaSyntaxKind.ENUM_VARIANT, VJavaSyntaxKind.COMMAND_STMT));
    private static final Set<VJavaSyntaxKind> KINDS_KEYWORD =
            Collections.unmodifiableSet(EnumSet.of(VJavaSyntaxKind.KEYWORD));
    private static final Set<VJavaSyntaxKind> KINDS_NAME =
            Collections.unmodifiableSet(EnumSet.of(VJavaSyntaxKind.NAME));
    private static final Set<VJavaSyntaxKind> KINDS_PATH =
            Collections.unmodifiableSet(EnumSet.of(VJavaSyntaxKind.PATH));
    private static final Set<VJavaSyntaxKind> KINDS_IMPORT_ITEM =
            Collections.unmodifiableSet(EnumSet.of(VJavaSyntaxKind.IMPORT_ITEM));
    private static final Set<VJavaSyntaxKind> KINDS_TYPE_PARAM_LIST =
            Collections.unmodifiableSet(EnumSet.of(VJavaSyntaxKind.TYPE_PARAM_LIST));
    private static final Set<VJavaSyntaxKind> KINDS_PARAM_LIST =
            Collections.unmodifiableSet(EnumSet.of(VJavaSyntaxKind.PARAM_LIST));
    private static final Set<VJavaSyntaxKind> KINDS_RET_TYPE =
            Collections.unmodifiableSet(EnumSet.of(VJavaSyntaxKind.RET_TYPE));
    private static final Set<VJavaSyntaxKind> KINDS_EXPR =
            Collections.unmodifiableSet(EnumSet.of(VJavaSyntaxKind.LITERAL, VJavaSyntaxKind.NAME_REF,
                    VJavaSyntaxKind.PAREN_EXPR, VJavaSyntaxKind.LIST_EXPR, VJavaSyntaxKind.CALL_EXPR,
                    VJavaSyntaxKind.FIELD_EXPR, VJavaSyntaxKind.INDEX_EXPR, VJavaSyntaxKind.BIN_EXPR,
                    VJavaSyntaxKind.PREFIX_EXPR, VJavaSyntaxKind.IF_EXPR, VJavaSyntaxKind.MATCH_EXPR,
                    VJavaSyntaxKind.LAMBDA_EXPR));
    private static final Set<VJavaSyntaxKind> KINDS_BLOCK =
            Collections.unmodifiableSet(EnumSet.of(VJavaSyntaxKind.BLOCK));
    private static final Set<VJavaSyntaxKind> KINDS_PARAM =
            Collections.unmodifiableSet(EnumSet.of(VJavaSyntaxKind.PARAM));
    private static final Set<VJavaSyntaxKind> KINDS_TYPE_ANNOTATION =
            Collections.unmodifiableSet(EnumSet.of(VJavaSyntaxKind.TYPE_ANNOTATION));
    private static final Set<VJavaSyntaxKind> KINDS_TYPE_REF =
            Collections.unmodifiableSet(EnumSet.of(VJavaSyntaxKind.PATH_TYPE, VJavaSyntaxKind.FN_TYPE));
    private static final Set<VJavaSyntaxKind> KINDS_TYPE_ARG_LIST =
            Collections.unmodifiableSet(EnumSet.of(VJavaSyntaxKind.TYPE_ARG_LIST));
    private static final Set<VJavaSyntaxKind> KINDS_ELIF_CLAUSE =
            Collections.unmodifiableSet(EnumSet.of(VJavaSyntaxKind.ELIF_CLAUSE));
    private static final Set<VJavaSyntaxKind> KINDS_ELSE_CLAUSE =
            Collections.unmodifiableSet(EnumSet.of(VJavaSyntaxKind.ELSE_CLAUSE));
    private static final Set<VJavaSyntaxKind> KINDS_ARG_LIST =
            Collections.unmodifiableSet(EnumSet.of(VJavaSyntaxKind.ARG_LIST));
    private static final Set<VJavaSyntaxKind> KINDS_MENU_CONDITION =
            Collections.unmodifiableSet(EnumSet.of(VJavaSyntaxKind.MENU_CONDITION));
    private static final Set<VJavaSyntaxKind> KINDS_CHOICE_ACTION =
            Collections.unmodifiableSet(EnumSet.of(VJavaSyntaxKind.CHOICE_ACTION));
    private static final Set<VJavaSyntaxKind> KINDS_JAVA_DESCRIPTION =
            Collections.unmodifiableSet(EnumSet.of(VJavaSyntaxKind.JAVA_DESCRIPTION));
    private static final Set<VJavaSyntaxKind> KINDS_ARG =
            Collections.unmodifiableSet(EnumSet.of(VJavaSyntaxKind.ARG));

    private VJavaCstNodes() {
    }

    /** Gemeinsamer Vertrag aller Fassaden. */
    public interface AstNode {
        /**
         * Liefert den gekapselten CST-Knoten.
         *
         * @return Knoten
         */
        SyntaxNode syntax();

        /**
         * Liefert den exakten Quelltext des Knotens inklusive Trivia.
         *
         * @return Quelltext
         */
        default String text() {
            return syntax().text();
        }
    }

    /**
     * Wandelt einen beliebigen Knoten in seine konkrete Fassade um.
     *
     * @param node Knoten oder {@code null}
     * @return Fassade oder {@code null}
     */
    public static AstNode cast(SyntaxNode node) {
        if (node == null) {
            return null;
        }
        return switch (node.kind()) {
            case SOURCE_FILE -> SourceFile.cast(node);
            case BLOCK -> Block.cast(node);
            case NAME -> Name.cast(node);
            case PATH -> Path.cast(node);
            case MODULE_DECL -> ModuleDecl.cast(node);
            case IMPORT_DECL -> ImportDecl.cast(node);
            case FROM_IMPORT_DECL -> FromImportDecl.cast(node);
            case IMPORT_ITEM -> ImportItem.cast(node);
            case EXPORT_DECL -> ExportDecl.cast(node);
            case JAVA_IMPORT_DECL -> JavaImportDecl.cast(node);
            case FN_DECL -> FnDecl.cast(node);
            case RECORD_DECL -> RecordDecl.cast(node);
            case ENUM_DECL -> EnumDecl.cast(node);
            case ENUM_VARIANT -> EnumVariant.cast(node);
            case TYPE_PARAM_LIST -> TypeParamList.cast(node);
            case PARAM_LIST -> ParamList.cast(node);
            case PARAM -> Param.cast(node);
            case TYPE_ANNOTATION -> TypeAnnotation.cast(node);
            case RET_TYPE -> RetType.cast(node);
            case PATH_TYPE -> PathType.cast(node);
            case TYPE_ARG_LIST -> TypeArgList.cast(node);
            case FN_TYPE -> FnType.cast(node);
            case LET_STMT -> LetStmt.cast(node);
            case ASSIGN_STMT -> AssignStmt.cast(node);
            case DEFINE_DECL -> DefineDecl.cast(node);
            case LABEL_DECL -> LabelDecl.cast(node);
            case MENU_STMT -> MenuStmt.cast(node);
            case IF_STMT -> IfStmt.cast(node);
            case ELIF_CLAUSE -> ElifClause.cast(node);
            case ELSE_CLAUSE -> ElseClause.cast(node);
            case WHILE_STMT -> WhileStmt.cast(node);
            case JUMP_STMT -> JumpStmt.cast(node);
            case CALL_STMT -> CallStmt.cast(node);
            case RETURN_STMT -> ReturnStmt.cast(node);
            case SAY_STMT -> SayStmt.cast(node);
            case CHOICE_ACTION -> ChoiceAction.cast(node);
            case MENU_CONDITION -> MenuCondition.cast(node);
            case JAVA_BLOCK_STMT -> JavaBlockStmt.cast(node);
            case JAVA_DESCRIPTION -> JavaDescription.cast(node);
            case MATCH_ARM -> MatchArm.cast(node);
            case COMMAND_STMT -> CommandStmt.cast(node);
            case KEYWORD -> Keyword.cast(node);
            case LITERAL -> Literal.cast(node);
            case NAME_REF -> NameRef.cast(node);
            case PAREN_EXPR -> ParenExpr.cast(node);
            case LIST_EXPR -> ListExpr.cast(node);
            case CALL_EXPR -> CallExpr.cast(node);
            case ARG_LIST -> ArgList.cast(node);
            case ARG -> Arg.cast(node);
            case FIELD_EXPR -> FieldExpr.cast(node);
            case INDEX_EXPR -> IndexExpr.cast(node);
            case BIN_EXPR -> BinExpr.cast(node);
            case PREFIX_EXPR -> PrefixExpr.cast(node);
            case IF_EXPR -> IfExpr.cast(node);
            case MATCH_EXPR -> MatchExpr.cast(node);
            case LAMBDA_EXPR -> LambdaExpr.cast(node);
            case ERROR -> ErrorNode.cast(node);
            default -> null;
        };
    }

    /**
     * Knotenkategorie {@code Item}: <code>ModuleDecl | ImportDecl | JavaImportDecl | FromImportDecl | ExportDecl |
     * FnDecl | RecordDecl | EnumDecl | LetStmt | AssignStmt | DefineDecl | LabelDecl | MenuStmt | IfStmt | WhileStmt |
     * JumpStmt | CallStmt | ReturnStmt | SayStmt | JavaBlockStmt | MatchArm | EnumVariant | CommandStmt</code>.
     */
    public sealed interface Item extends AstNode permits ModuleDecl, ImportDecl, JavaImportDecl, FromImportDecl,
            ExportDecl, FnDecl, RecordDecl, EnumDecl, LetStmt, AssignStmt, DefineDecl, LabelDecl, MenuStmt, IfStmt,
            WhileStmt, JumpStmt, CallStmt, ReturnStmt, SayStmt, JavaBlockStmt, MatchArm, EnumVariant, CommandStmt {
        /**
         * Wandelt einen Knoten in ein Kategorie-Mitglied um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht zur Kategorie gehört
         */
        static Item cast(SyntaxNode node) {
            if (node == null) {
                return null;
            }
            return switch (node.kind()) {
                case MODULE_DECL -> ModuleDecl.cast(node);
                case IMPORT_DECL -> ImportDecl.cast(node);
                case JAVA_IMPORT_DECL -> JavaImportDecl.cast(node);
                case FROM_IMPORT_DECL -> FromImportDecl.cast(node);
                case EXPORT_DECL -> ExportDecl.cast(node);
                case FN_DECL -> FnDecl.cast(node);
                case RECORD_DECL -> RecordDecl.cast(node);
                case ENUM_DECL -> EnumDecl.cast(node);
                case LET_STMT -> LetStmt.cast(node);
                case ASSIGN_STMT -> AssignStmt.cast(node);
                case DEFINE_DECL -> DefineDecl.cast(node);
                case LABEL_DECL -> LabelDecl.cast(node);
                case MENU_STMT -> MenuStmt.cast(node);
                case IF_STMT -> IfStmt.cast(node);
                case WHILE_STMT -> WhileStmt.cast(node);
                case JUMP_STMT -> JumpStmt.cast(node);
                case CALL_STMT -> CallStmt.cast(node);
                case RETURN_STMT -> ReturnStmt.cast(node);
                case SAY_STMT -> SayStmt.cast(node);
                case JAVA_BLOCK_STMT -> JavaBlockStmt.cast(node);
                case MATCH_ARM -> MatchArm.cast(node);
                case ENUM_VARIANT -> EnumVariant.cast(node);
                case COMMAND_STMT -> CommandStmt.cast(node);
                default -> null;
            };
        }
    }

    /** Knotenkategorie {@code TypeRef}: <code>PathType | FnType</code>. */
    public sealed interface TypeRef extends AstNode permits PathType, FnType {
        /**
         * Wandelt einen Knoten in ein Kategorie-Mitglied um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht zur Kategorie gehört
         */
        static TypeRef cast(SyntaxNode node) {
            if (node == null) {
                return null;
            }
            return switch (node.kind()) {
                case PATH_TYPE -> PathType.cast(node);
                case FN_TYPE -> FnType.cast(node);
                default -> null;
            };
        }
    }

    /**
     * Knotenkategorie {@code Expr}: <code>Literal | NameRef | ParenExpr | ListExpr | CallExpr | FieldExpr | IndexExpr |
     * BinExpr | PrefixExpr | IfExpr | MatchExpr | LambdaExpr</code>.
     */
    public sealed interface Expr extends AstNode permits Literal, NameRef, ParenExpr, ListExpr, CallExpr, FieldExpr,
            IndexExpr, BinExpr, PrefixExpr, IfExpr, MatchExpr, LambdaExpr {
        /**
         * Wandelt einen Knoten in ein Kategorie-Mitglied um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht zur Kategorie gehört
         */
        static Expr cast(SyntaxNode node) {
            if (node == null) {
                return null;
            }
            return switch (node.kind()) {
                case LITERAL -> Literal.cast(node);
                case NAME_REF -> NameRef.cast(node);
                case PAREN_EXPR -> ParenExpr.cast(node);
                case LIST_EXPR -> ListExpr.cast(node);
                case CALL_EXPR -> CallExpr.cast(node);
                case FIELD_EXPR -> FieldExpr.cast(node);
                case INDEX_EXPR -> IndexExpr.cast(node);
                case BIN_EXPR -> BinExpr.cast(node);
                case PREFIX_EXPR -> PrefixExpr.cast(node);
                case IF_EXPR -> IfExpr.cast(node);
                case MATCH_EXPR -> MatchExpr.cast(node);
                case LAMBDA_EXPR -> LambdaExpr.cast(node);
                default -> null;
            };
        }
    }

    /** Fassade für {@code SourceFile}: <code>Item*</code>. */
    public static final class SourceFile implements AstNode {
        private final SyntaxNode syntax;

        private SourceFile(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#SOURCE_FILE} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static SourceFile cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.SOURCE_FILE ? new SourceFile(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert alle direkten Kinder der Art {@code Item}.
         *
         * @return Fassaden in Quellreihenfolge
         */
        public List<Item> items() {
            List<Item> out = new ArrayList<>();
            for (SyntaxNode n : all(syntax, KINDS_ITEM)) {
                out.add(Item.cast(n));
            }
            return out;
        }
    }

    /** Fassade für {@code Block}: <code>Item*</code>. */
    public static final class Block implements AstNode {
        private final SyntaxNode syntax;

        private Block(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#BLOCK} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static Block cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.BLOCK ? new Block(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert alle direkten Kinder der Art {@code Item}.
         *
         * @return Fassaden in Quellreihenfolge
         */
        public List<Item> items() {
            List<Item> out = new ArrayList<>();
            for (SyntaxNode n : all(syntax, KINDS_ITEM)) {
                out.add(Item.cast(n));
            }
            return out;
        }
    }

    /** Fassade für {@code Name}: <code>'ident' | Keyword</code>. */
    public static final class Name implements AstNode {
        private final SyntaxNode syntax;

        private Name(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#NAME} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static Name cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.NAME ? new Name(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Keyword}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Keyword keyword() {
            return Keyword.cast(nth(syntax, KINDS_KEYWORD, 0));
        }

        /**
         * Liefert das erste direkte Token <code>'ident'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken ident() {
            return token(syntax, VJavaSyntaxKind.IDENT);
        }
    }

    /** Fassade für {@code Path}: <code>Name ('.' Name)*</code>. */
    public static final class Path implements AstNode {
        private final SyntaxNode syntax;

        private Path(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#PATH} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static Path cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.PATH ? new Path(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Name}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Name name() {
            return Name.cast(nth(syntax, KINDS_NAME, 0));
        }

        /**
         * Liefert alle direkten Kinder der Art {@code Name}.
         *
         * @return Fassaden in Quellreihenfolge
         */
        public List<Name> names() {
            List<Name> out = new ArrayList<>();
            for (SyntaxNode n : all(syntax, KINDS_NAME)) {
                out.add(Name.cast(n));
            }
            return out;
        }

        /**
         * Liefert das erste direkte Token <code>'.'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken dot() {
            return token(syntax, VJavaSyntaxKind.DOT);
        }
    }

    /** Fassade für {@code ModuleDecl}: <code>'module' Path</code>. */
    public static final class ModuleDecl implements Item {
        private final SyntaxNode syntax;

        private ModuleDecl(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#MODULE_DECL} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static ModuleDecl cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.MODULE_DECL ? new ModuleDecl(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Path}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Path path() {
            return Path.cast(nth(syntax, KINDS_PATH, 0));
        }

        /**
         * Liefert das erste direkte Token <code>'module'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken moduleKw() {
            return token(syntax, VJavaSyntaxKind.MODULE_KW);
        }
    }

    /** Fassade für {@code ImportDecl}: <code>'import' Path ('as' alias:Name)?</code>. */
    public static final class ImportDecl implements Item {
        private final SyntaxNode syntax;

        private ImportDecl(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#IMPORT_DECL} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static ImportDecl cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.IMPORT_DECL ? new ImportDecl(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Path}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Path path() {
            return Path.cast(nth(syntax, KINDS_PATH, 0));
        }

        /**
         * Liefert das 1. Kind der Art {@code Name} (Label {@code alias}).
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Name alias() {
            return Name.cast(nth(syntax, KINDS_NAME, 0));
        }

        /**
         * Liefert das erste direkte Token <code>'import'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken importKw() {
            return token(syntax, VJavaSyntaxKind.IMPORT_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'as'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken asKw() {
            return token(syntax, VJavaSyntaxKind.AS_KW);
        }
    }

    /** Fassade für {@code FromImportDecl}: <code>'from' Path 'import' ImportItem (',' ImportItem)*</code>. */
    public static final class FromImportDecl implements Item {
        private final SyntaxNode syntax;

        private FromImportDecl(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#FROM_IMPORT_DECL} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static FromImportDecl cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.FROM_IMPORT_DECL ? new FromImportDecl(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Path}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Path path() {
            return Path.cast(nth(syntax, KINDS_PATH, 0));
        }

        /**
         * Liefert das 1. Kind der Art {@code ImportItem}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public ImportItem importItem() {
            return ImportItem.cast(nth(syntax, KINDS_IMPORT_ITEM, 0));
        }

        /**
         * Liefert alle direkten Kinder der Art {@code ImportItem}.
         *
         * @return Fassaden in Quellreihenfolge
         */
        public List<ImportItem> importItems() {
            List<ImportItem> out = new ArrayList<>();
            for (SyntaxNode n : all(syntax, KINDS_IMPORT_ITEM)) {
                out.add(ImportItem.cast(n));
            }
            return out;
        }

        /**
         * Liefert das erste direkte Token <code>'from'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken fromKw() {
            return token(syntax, VJavaSyntaxKind.FROM_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'import'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken importKw() {
            return token(syntax, VJavaSyntaxKind.IMPORT_KW);
        }

        /**
         * Liefert das erste direkte Token <code>','</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken comma() {
            return token(syntax, VJavaSyntaxKind.COMMA);
        }
    }

    /** Fassade für {@code ImportItem}: <code>Name ('as' alias:Name)?</code>. */
    public static final class ImportItem implements AstNode {
        private final SyntaxNode syntax;

        private ImportItem(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#IMPORT_ITEM} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static ImportItem cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.IMPORT_ITEM ? new ImportItem(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Name}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Name name() {
            return Name.cast(nth(syntax, KINDS_NAME, 0));
        }

        /**
         * Liefert das 2. Kind der Art {@code Name} (Label {@code alias}).
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Name alias() {
            return Name.cast(nth(syntax, KINDS_NAME, 1));
        }

        /**
         * Liefert das erste direkte Token <code>'as'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken asKw() {
            return token(syntax, VJavaSyntaxKind.AS_KW);
        }
    }

    /** Fassade für {@code ExportDecl}: <code>'export' Name (',' Name)*</code>. */
    public static final class ExportDecl implements Item {
        private final SyntaxNode syntax;

        private ExportDecl(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#EXPORT_DECL} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static ExportDecl cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.EXPORT_DECL ? new ExportDecl(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Name}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Name name() {
            return Name.cast(nth(syntax, KINDS_NAME, 0));
        }

        /**
         * Liefert alle direkten Kinder der Art {@code Name}.
         *
         * @return Fassaden in Quellreihenfolge
         */
        public List<Name> names() {
            List<Name> out = new ArrayList<>();
            for (SyntaxNode n : all(syntax, KINDS_NAME)) {
                out.add(Name.cast(n));
            }
            return out;
        }

        /**
         * Liefert das erste direkte Token <code>'export'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken exportKw() {
            return token(syntax, VJavaSyntaxKind.EXPORT_KW);
        }

        /**
         * Liefert das erste direkte Token <code>','</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken comma() {
            return token(syntax, VJavaSyntaxKind.COMMA);
        }
    }

    /**
     * Fassade für {@code JavaImportDecl}: <code>'&#64;' 'ident' 'import' '&#123;' (Path (',' Path)*)? '&#125;'</code>.
     */
    public static final class JavaImportDecl implements Item {
        private final SyntaxNode syntax;

        private JavaImportDecl(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#JAVA_IMPORT_DECL} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static JavaImportDecl cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.JAVA_IMPORT_DECL ? new JavaImportDecl(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Path}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Path path() {
            return Path.cast(nth(syntax, KINDS_PATH, 0));
        }

        /**
         * Liefert alle direkten Kinder der Art {@code Path}.
         *
         * @return Fassaden in Quellreihenfolge
         */
        public List<Path> paths() {
            List<Path> out = new ArrayList<>();
            for (SyntaxNode n : all(syntax, KINDS_PATH)) {
                out.add(Path.cast(n));
            }
            return out;
        }

        /**
         * Liefert das erste direkte Token <code>'&#64;'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken at() {
            return token(syntax, VJavaSyntaxKind.AT);
        }

        /**
         * Liefert das erste direkte Token <code>'ident'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken ident() {
            return token(syntax, VJavaSyntaxKind.IDENT);
        }

        /**
         * Liefert das erste direkte Token <code>'import'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken importKw() {
            return token(syntax, VJavaSyntaxKind.IMPORT_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'&#123;'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken lCurly() {
            return token(syntax, VJavaSyntaxKind.L_CURLY);
        }

        /**
         * Liefert das erste direkte Token <code>','</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken comma() {
            return token(syntax, VJavaSyntaxKind.COMMA);
        }

        /**
         * Liefert das erste direkte Token <code>'&#125;'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken rCurly() {
            return token(syntax, VJavaSyntaxKind.R_CURLY);
        }
    }

    /**
     * Fassade für {@code FnDecl}: <code>('pub' | 'export')? 'async'? 'def' Name TypeParamList? ParamList RetType? ('='
     * Expr)? (':' Block?)?</code>.
     */
    public static final class FnDecl implements Item {
        private final SyntaxNode syntax;

        private FnDecl(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#FN_DECL} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static FnDecl cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.FN_DECL ? new FnDecl(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Name}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Name name() {
            return Name.cast(nth(syntax, KINDS_NAME, 0));
        }

        /**
         * Liefert das 1. Kind der Art {@code TypeParamList}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public TypeParamList typeParamList() {
            return TypeParamList.cast(nth(syntax, KINDS_TYPE_PARAM_LIST, 0));
        }

        /**
         * Liefert das 1. Kind der Art {@code ParamList}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public ParamList paramList() {
            return ParamList.cast(nth(syntax, KINDS_PARAM_LIST, 0));
        }

        /**
         * Liefert das 1. Kind der Art {@code RetType}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public RetType retType() {
            return RetType.cast(nth(syntax, KINDS_RET_TYPE, 0));
        }

        /**
         * Liefert das 1. Kind der Art {@code Expr}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Expr expr() {
            return Expr.cast(nth(syntax, KINDS_EXPR, 0));
        }

        /**
         * Liefert das 1. Kind der Art {@code Block}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Block block() {
            return Block.cast(nth(syntax, KINDS_BLOCK, 0));
        }

        /**
         * Liefert das erste direkte Token <code>'pub'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken pubKw() {
            return token(syntax, VJavaSyntaxKind.PUB_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'export'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken exportKw() {
            return token(syntax, VJavaSyntaxKind.EXPORT_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'async'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken asyncKw() {
            return token(syntax, VJavaSyntaxKind.ASYNC_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'def'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken defKw() {
            return token(syntax, VJavaSyntaxKind.DEF_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'='</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken eq() {
            return token(syntax, VJavaSyntaxKind.EQ);
        }

        /**
         * Liefert das erste direkte Token <code>':'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken colon() {
            return token(syntax, VJavaSyntaxKind.COLON);
        }
    }

    /**
     * Fassade für {@code RecordDecl}: <code>('pub' | 'export')? ('record' | 'struct') Name TypeParamList?
     * ParamList</code>.
     */
    public static final class RecordDecl implements Item {
        private final SyntaxNode syntax;

        private RecordDecl(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#RECORD_DECL} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static RecordDecl cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.RECORD_DECL ? new RecordDecl(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Name}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Name name() {
            return Name.cast(nth(syntax, KINDS_NAME, 0));
        }

        /**
         * Liefert das 1. Kind der Art {@code TypeParamList}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public TypeParamList typeParamList() {
            return TypeParamList.cast(nth(syntax, KINDS_TYPE_PARAM_LIST, 0));
        }

        /**
         * Liefert das 1. Kind der Art {@code ParamList}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public ParamList paramList() {
            return ParamList.cast(nth(syntax, KINDS_PARAM_LIST, 0));
        }

        /**
         * Liefert das erste direkte Token <code>'pub'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken pubKw() {
            return token(syntax, VJavaSyntaxKind.PUB_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'export'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken exportKw() {
            return token(syntax, VJavaSyntaxKind.EXPORT_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'record'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken recordKw() {
            return token(syntax, VJavaSyntaxKind.RECORD_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'struct'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken structKw() {
            return token(syntax, VJavaSyntaxKind.STRUCT_KW);
        }
    }

    /**
     * Fassade für {@code EnumDecl}: <code>('pub' | 'export')? 'sealed'? 'enum' Name TypeParamList? ':' Block?</code>.
     */
    public static final class EnumDecl implements Item {
        private final SyntaxNode syntax;

        private EnumDecl(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#ENUM_DECL} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static EnumDecl cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.ENUM_DECL ? new EnumDecl(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Name}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Name name() {
            return Name.cast(nth(syntax, KINDS_NAME, 0));
        }

        /**
         * Liefert das 1. Kind der Art {@code TypeParamList}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public TypeParamList typeParamList() {
            return TypeParamList.cast(nth(syntax, KINDS_TYPE_PARAM_LIST, 0));
        }

        /**
         * Liefert das 1. Kind der Art {@code Block}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Block block() {
            return Block.cast(nth(syntax, KINDS_BLOCK, 0));
        }

        /**
         * Liefert das erste direkte Token <code>'pub'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken pubKw() {
            return token(syntax, VJavaSyntaxKind.PUB_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'export'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken exportKw() {
            return token(syntax, VJavaSyntaxKind.EXPORT_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'sealed'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken sealedKw() {
            return token(syntax, VJavaSyntaxKind.SEALED_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'enum'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken enumKw() {
            return token(syntax, VJavaSyntaxKind.ENUM_KW);
        }

        /**
         * Liefert das erste direkte Token <code>':'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken colon() {
            return token(syntax, VJavaSyntaxKind.COLON);
        }
    }

    /** Fassade für {@code EnumVariant}: <code>Name ParamList?</code>. */
    public static final class EnumVariant implements Item {
        private final SyntaxNode syntax;

        private EnumVariant(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#ENUM_VARIANT} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static EnumVariant cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.ENUM_VARIANT ? new EnumVariant(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Name}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Name name() {
            return Name.cast(nth(syntax, KINDS_NAME, 0));
        }

        /**
         * Liefert das 1. Kind der Art {@code ParamList}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public ParamList paramList() {
            return ParamList.cast(nth(syntax, KINDS_PARAM_LIST, 0));
        }
    }

    /** Fassade für {@code TypeParamList}: <code>'[' Name (',' Name)* ']'</code>. */
    public static final class TypeParamList implements AstNode {
        private final SyntaxNode syntax;

        private TypeParamList(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#TYPE_PARAM_LIST} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static TypeParamList cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.TYPE_PARAM_LIST ? new TypeParamList(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Name}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Name name() {
            return Name.cast(nth(syntax, KINDS_NAME, 0));
        }

        /**
         * Liefert alle direkten Kinder der Art {@code Name}.
         *
         * @return Fassaden in Quellreihenfolge
         */
        public List<Name> names() {
            List<Name> out = new ArrayList<>();
            for (SyntaxNode n : all(syntax, KINDS_NAME)) {
                out.add(Name.cast(n));
            }
            return out;
        }

        /**
         * Liefert das erste direkte Token <code>'['</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken lBrack() {
            return token(syntax, VJavaSyntaxKind.L_BRACK);
        }

        /**
         * Liefert das erste direkte Token <code>','</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken comma() {
            return token(syntax, VJavaSyntaxKind.COMMA);
        }

        /**
         * Liefert das erste direkte Token <code>']'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken rBrack() {
            return token(syntax, VJavaSyntaxKind.R_BRACK);
        }
    }

    /** Fassade für {@code ParamList}: <code>'(' (Param (',' Param)*)? ')'</code>. */
    public static final class ParamList implements AstNode {
        private final SyntaxNode syntax;

        private ParamList(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#PARAM_LIST} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static ParamList cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.PARAM_LIST ? new ParamList(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Param}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Param param() {
            return Param.cast(nth(syntax, KINDS_PARAM, 0));
        }

        /**
         * Liefert alle direkten Kinder der Art {@code Param}.
         *
         * @return Fassaden in Quellreihenfolge
         */
        public List<Param> params() {
            List<Param> out = new ArrayList<>();
            for (SyntaxNode n : all(syntax, KINDS_PARAM)) {
                out.add(Param.cast(n));
            }
            return out;
        }

        /**
         * Liefert das erste direkte Token <code>'('</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken lParen() {
            return token(syntax, VJavaSyntaxKind.L_PAREN);
        }

        /**
         * Liefert das erste direkte Token <code>','</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken comma() {
            return token(syntax, VJavaSyntaxKind.COMMA);
        }

        /**
         * Liefert das erste direkte Token <code>')'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken rParen() {
            return token(syntax, VJavaSyntaxKind.R_PAREN);
        }
    }

    /** Fassade für {@code Param}: <code>Name TypeAnnotation? ('=' defaultValue:Expr)?</code>. */
    public static final class Param implements AstNode {
        private final SyntaxNode syntax;

        private Param(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#PARAM} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static Param cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.PARAM ? new Param(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Name}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Name name() {
            return Name.cast(nth(syntax, KINDS_NAME, 0));
        }

        /**
         * Liefert das 1. Kind der Art {@code TypeAnnotation}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public TypeAnnotation typeAnnotation() {
            return TypeAnnotation.cast(nth(syntax, KINDS_TYPE_ANNOTATION, 0));
        }

        /**
         * Liefert das 1. Kind der Art {@code Expr} (Label {@code defaultValue}).
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Expr defaultValue() {
            return Expr.cast(nth(syntax, KINDS_EXPR, 0));
        }

        /**
         * Liefert das erste direkte Token <code>'='</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken eq() {
            return token(syntax, VJavaSyntaxKind.EQ);
        }
    }

    /** Fassade für {@code TypeAnnotation}: <code>':' TypeRef</code>. */
    public static final class TypeAnnotation implements AstNode {
        private final SyntaxNode syntax;

        private TypeAnnotation(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#TYPE_ANNOTATION} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static TypeAnnotation cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.TYPE_ANNOTATION ? new TypeAnnotation(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code TypeRef}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public TypeRef typeRef() {
            return TypeRef.cast(nth(syntax, KINDS_TYPE_REF, 0));
        }

        /**
         * Liefert das erste direkte Token <code>':'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken colon() {
            return token(syntax, VJavaSyntaxKind.COLON);
        }
    }

    /** Fassade für {@code RetType}: <code>'-&gt;' TypeRef</code>. */
    public static final class RetType implements AstNode {
        private final SyntaxNode syntax;

        private RetType(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#RET_TYPE} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static RetType cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.RET_TYPE ? new RetType(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code TypeRef}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public TypeRef typeRef() {
            return TypeRef.cast(nth(syntax, KINDS_TYPE_REF, 0));
        }

        /**
         * Liefert das erste direkte Token <code>'-&gt;'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken thinArrow() {
            return token(syntax, VJavaSyntaxKind.THIN_ARROW);
        }
    }

    /** Fassade für {@code PathType}: <code>Path TypeArgList?</code>. */
    public static final class PathType implements TypeRef {
        private final SyntaxNode syntax;

        private PathType(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#PATH_TYPE} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static PathType cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.PATH_TYPE ? new PathType(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Path}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Path path() {
            return Path.cast(nth(syntax, KINDS_PATH, 0));
        }

        /**
         * Liefert das 1. Kind der Art {@code TypeArgList}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public TypeArgList typeArgList() {
            return TypeArgList.cast(nth(syntax, KINDS_TYPE_ARG_LIST, 0));
        }
    }

    /** Fassade für {@code TypeArgList}: <code>'[' TypeRef (',' TypeRef)* ']'</code>. */
    public static final class TypeArgList implements AstNode {
        private final SyntaxNode syntax;

        private TypeArgList(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#TYPE_ARG_LIST} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static TypeArgList cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.TYPE_ARG_LIST ? new TypeArgList(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code TypeRef}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public TypeRef typeRef() {
            return TypeRef.cast(nth(syntax, KINDS_TYPE_REF, 0));
        }

        /**
         * Liefert alle direkten Kinder der Art {@code TypeRef}.
         *
         * @return Fassaden in Quellreihenfolge
         */
        public List<TypeRef> typeRefs() {
            List<TypeRef> out = new ArrayList<>();
            for (SyntaxNode n : all(syntax, KINDS_TYPE_REF)) {
                out.add(TypeRef.cast(n));
            }
            return out;
        }

        /**
         * Liefert das erste direkte Token <code>'['</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken lBrack() {
            return token(syntax, VJavaSyntaxKind.L_BRACK);
        }

        /**
         * Liefert das erste direkte Token <code>','</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken comma() {
            return token(syntax, VJavaSyntaxKind.COMMA);
        }

        /**
         * Liefert das erste direkte Token <code>']'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken rBrack() {
            return token(syntax, VJavaSyntaxKind.R_BRACK);
        }
    }

    /** Fassade für {@code FnType}: <code>'(' (TypeRef (',' TypeRef)*)? ')' '-&gt;' TypeRef</code>. */
    public static final class FnType implements TypeRef {
        private final SyntaxNode syntax;

        private FnType(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#FN_TYPE} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static FnType cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.FN_TYPE ? new FnType(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code TypeRef}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public TypeRef typeRef() {
            return TypeRef.cast(nth(syntax, KINDS_TYPE_REF, 0));
        }

        /**
         * Liefert das 2. Kind der Art {@code TypeRef}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public TypeRef typeRef2() {
            return TypeRef.cast(nth(syntax, KINDS_TYPE_REF, 1));
        }

        /**
         * Liefert alle direkten Kinder der Art {@code TypeRef}.
         *
         * @return Fassaden in Quellreihenfolge
         */
        public List<TypeRef> typeRefs() {
            List<TypeRef> out = new ArrayList<>();
            for (SyntaxNode n : all(syntax, KINDS_TYPE_REF)) {
                out.add(TypeRef.cast(n));
            }
            return out;
        }

        /**
         * Liefert das erste direkte Token <code>'('</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken lParen() {
            return token(syntax, VJavaSyntaxKind.L_PAREN);
        }

        /**
         * Liefert das erste direkte Token <code>','</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken comma() {
            return token(syntax, VJavaSyntaxKind.COMMA);
        }

        /**
         * Liefert das erste direkte Token <code>')'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken rParen() {
            return token(syntax, VJavaSyntaxKind.R_PAREN);
        }

        /**
         * Liefert das erste direkte Token <code>'-&gt;'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken thinArrow() {
            return token(syntax, VJavaSyntaxKind.THIN_ARROW);
        }
    }

    /**
     * Fassade für {@code LetStmt}: <code>('pub' | 'export')? ('let' | 'var') Name TypeAnnotation? '=' Expr (':'
     * Block?)?</code>.
     */
    public static final class LetStmt implements Item {
        private final SyntaxNode syntax;

        private LetStmt(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#LET_STMT} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static LetStmt cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.LET_STMT ? new LetStmt(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Name}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Name name() {
            return Name.cast(nth(syntax, KINDS_NAME, 0));
        }

        /**
         * Liefert das 1. Kind der Art {@code TypeAnnotation}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public TypeAnnotation typeAnnotation() {
            return TypeAnnotation.cast(nth(syntax, KINDS_TYPE_ANNOTATION, 0));
        }

        /**
         * Liefert das 1. Kind der Art {@code Expr}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Expr expr() {
            return Expr.cast(nth(syntax, KINDS_EXPR, 0));
        }

        /**
         * Liefert das 1. Kind der Art {@code Block}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Block block() {
            return Block.cast(nth(syntax, KINDS_BLOCK, 0));
        }

        /**
         * Liefert das erste direkte Token <code>'pub'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken pubKw() {
            return token(syntax, VJavaSyntaxKind.PUB_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'export'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken exportKw() {
            return token(syntax, VJavaSyntaxKind.EXPORT_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'let'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken letKw() {
            return token(syntax, VJavaSyntaxKind.LET_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'var'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken varKw() {
            return token(syntax, VJavaSyntaxKind.VAR_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'='</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken eq() {
            return token(syntax, VJavaSyntaxKind.EQ);
        }

        /**
         * Liefert das erste direkte Token <code>':'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken colon() {
            return token(syntax, VJavaSyntaxKind.COLON);
        }
    }

    /** Fassade für {@code AssignStmt}: <code>'$'? target:Expr '=' value:Expr (':' Block?)?</code>. */
    public static final class AssignStmt implements Item {
        private final SyntaxNode syntax;

        private AssignStmt(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#ASSIGN_STMT} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static AssignStmt cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.ASSIGN_STMT ? new AssignStmt(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Expr} (Label {@code target}).
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Expr target() {
            return Expr.cast(nth(syntax, KINDS_EXPR, 0));
        }

        /**
         * Liefert das 2. Kind der Art {@code Expr} (Label {@code value}).
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Expr value() {
            return Expr.cast(nth(syntax, KINDS_EXPR, 1));
        }

        /**
         * Liefert das 1. Kind der Art {@code Block}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Block block() {
            return Block.cast(nth(syntax, KINDS_BLOCK, 0));
        }

        /**
         * Liefert das erste direkte Token <code>'$'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken dollar() {
            return token(syntax, VJavaSyntaxKind.DOLLAR);
        }

        /**
         * Liefert das erste direkte Token <code>'='</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken eq() {
            return token(syntax, VJavaSyntaxKind.EQ);
        }

        /**
         * Liefert das erste direkte Token <code>':'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken colon() {
            return token(syntax, VJavaSyntaxKind.COLON);
        }
    }

    /** Fassade für {@code DefineDecl}: <code>('define' | 'default') Path '=' Expr</code>. */
    public static final class DefineDecl implements Item {
        private final SyntaxNode syntax;

        private DefineDecl(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#DEFINE_DECL} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static DefineDecl cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.DEFINE_DECL ? new DefineDecl(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Path}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Path path() {
            return Path.cast(nth(syntax, KINDS_PATH, 0));
        }

        /**
         * Liefert das 1. Kind der Art {@code Expr}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Expr expr() {
            return Expr.cast(nth(syntax, KINDS_EXPR, 0));
        }

        /**
         * Liefert das erste direkte Token <code>'define'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken defineKw() {
            return token(syntax, VJavaSyntaxKind.DEFINE_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'default'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken defaultKw() {
            return token(syntax, VJavaSyntaxKind.DEFAULT_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'='</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken eq() {
            return token(syntax, VJavaSyntaxKind.EQ);
        }
    }

    /** Fassade für {@code LabelDecl}: <code>'label' Name ParamList? ':' Block?</code>. */
    public static final class LabelDecl implements Item {
        private final SyntaxNode syntax;

        private LabelDecl(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#LABEL_DECL} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static LabelDecl cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.LABEL_DECL ? new LabelDecl(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Name}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Name name() {
            return Name.cast(nth(syntax, KINDS_NAME, 0));
        }

        /**
         * Liefert das 1. Kind der Art {@code ParamList}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public ParamList paramList() {
            return ParamList.cast(nth(syntax, KINDS_PARAM_LIST, 0));
        }

        /**
         * Liefert das 1. Kind der Art {@code Block}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Block block() {
            return Block.cast(nth(syntax, KINDS_BLOCK, 0));
        }

        /**
         * Liefert das erste direkte Token <code>'label'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken labelKw() {
            return token(syntax, VJavaSyntaxKind.LABEL_KW);
        }

        /**
         * Liefert das erste direkte Token <code>':'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken colon() {
            return token(syntax, VJavaSyntaxKind.COLON);
        }
    }

    /** Fassade für {@code MenuStmt}: <code>'menu' (Name | 'string')? ':' Block?</code>. */
    public static final class MenuStmt implements Item {
        private final SyntaxNode syntax;

        private MenuStmt(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#MENU_STMT} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static MenuStmt cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.MENU_STMT ? new MenuStmt(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Name}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Name name() {
            return Name.cast(nth(syntax, KINDS_NAME, 0));
        }

        /**
         * Liefert das 1. Kind der Art {@code Block}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Block block() {
            return Block.cast(nth(syntax, KINDS_BLOCK, 0));
        }

        /**
         * Liefert das erste direkte Token <code>'menu'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken menuKw() {
            return token(syntax, VJavaSyntaxKind.MENU_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'string'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken string() {
            return token(syntax, VJavaSyntaxKind.STRING);
        }

        /**
         * Liefert das erste direkte Token <code>':'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken colon() {
            return token(syntax, VJavaSyntaxKind.COLON);
        }
    }

    /** Fassade für {@code IfStmt}: <code>'if' Expr ':' Block? ElifClause* ElseClause?</code>. */
    public static final class IfStmt implements Item {
        private final SyntaxNode syntax;

        private IfStmt(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#IF_STMT} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static IfStmt cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.IF_STMT ? new IfStmt(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Expr}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Expr expr() {
            return Expr.cast(nth(syntax, KINDS_EXPR, 0));
        }

        /**
         * Liefert das 1. Kind der Art {@code Block}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Block block() {
            return Block.cast(nth(syntax, KINDS_BLOCK, 0));
        }

        /**
         * Liefert alle direkten Kinder der Art {@code ElifClause}.
         *
         * @return Fassaden in Quellreihenfolge
         */
        public List<ElifClause> elifClauses() {
            List<ElifClause> out = new ArrayList<>();
            for (SyntaxNode n : all(syntax, KINDS_ELIF_CLAUSE)) {
                out.add(ElifClause.cast(n));
            }
            return out;
        }

        /**
         * Liefert das 1. Kind der Art {@code ElseClause}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public ElseClause elseClause() {
            return ElseClause.cast(nth(syntax, KINDS_ELSE_CLAUSE, 0));
        }

        /**
         * Liefert das erste direkte Token <code>'if'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken ifKw() {
            return token(syntax, VJavaSyntaxKind.IF_KW);
        }

        /**
         * Liefert das erste direkte Token <code>':'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken colon() {
            return token(syntax, VJavaSyntaxKind.COLON);
        }
    }

    /** Fassade für {@code ElifClause}: <code>'elif' Expr ':' Block?</code>. */
    public static final class ElifClause implements AstNode {
        private final SyntaxNode syntax;

        private ElifClause(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#ELIF_CLAUSE} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static ElifClause cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.ELIF_CLAUSE ? new ElifClause(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Expr}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Expr expr() {
            return Expr.cast(nth(syntax, KINDS_EXPR, 0));
        }

        /**
         * Liefert das 1. Kind der Art {@code Block}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Block block() {
            return Block.cast(nth(syntax, KINDS_BLOCK, 0));
        }

        /**
         * Liefert das erste direkte Token <code>'elif'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken elifKw() {
            return token(syntax, VJavaSyntaxKind.ELIF_KW);
        }

        /**
         * Liefert das erste direkte Token <code>':'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken colon() {
            return token(syntax, VJavaSyntaxKind.COLON);
        }
    }

    /** Fassade für {@code ElseClause}: <code>'else' ':' Block?</code>. */
    public static final class ElseClause implements AstNode {
        private final SyntaxNode syntax;

        private ElseClause(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#ELSE_CLAUSE} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static ElseClause cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.ELSE_CLAUSE ? new ElseClause(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Block}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Block block() {
            return Block.cast(nth(syntax, KINDS_BLOCK, 0));
        }

        /**
         * Liefert das erste direkte Token <code>'else'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken elseKw() {
            return token(syntax, VJavaSyntaxKind.ELSE_KW);
        }

        /**
         * Liefert das erste direkte Token <code>':'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken colon() {
            return token(syntax, VJavaSyntaxKind.COLON);
        }
    }

    /** Fassade für {@code WhileStmt}: <code>'while' Expr ':' Block?</code>. */
    public static final class WhileStmt implements Item {
        private final SyntaxNode syntax;

        private WhileStmt(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#WHILE_STMT} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static WhileStmt cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.WHILE_STMT ? new WhileStmt(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Expr}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Expr expr() {
            return Expr.cast(nth(syntax, KINDS_EXPR, 0));
        }

        /**
         * Liefert das 1. Kind der Art {@code Block}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Block block() {
            return Block.cast(nth(syntax, KINDS_BLOCK, 0));
        }

        /**
         * Liefert das erste direkte Token <code>'while'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken whileKw() {
            return token(syntax, VJavaSyntaxKind.WHILE_KW);
        }

        /**
         * Liefert das erste direkte Token <code>':'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken colon() {
            return token(syntax, VJavaSyntaxKind.COLON);
        }
    }

    /** Fassade für {@code JumpStmt}: <code>'jump' Name</code>. */
    public static final class JumpStmt implements Item {
        private final SyntaxNode syntax;

        private JumpStmt(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#JUMP_STMT} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static JumpStmt cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.JUMP_STMT ? new JumpStmt(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Name}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Name name() {
            return Name.cast(nth(syntax, KINDS_NAME, 0));
        }

        /**
         * Liefert das erste direkte Token <code>'jump'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken jumpKw() {
            return token(syntax, VJavaSyntaxKind.JUMP_KW);
        }
    }

    /** Fassade für {@code CallStmt}: <code>'call' Name ArgList?</code>. */
    public static final class CallStmt implements Item {
        private final SyntaxNode syntax;

        private CallStmt(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#CALL_STMT} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static CallStmt cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.CALL_STMT ? new CallStmt(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Name}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Name name() {
            return Name.cast(nth(syntax, KINDS_NAME, 0));
        }

        /**
         * Liefert das 1. Kind der Art {@code ArgList}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public ArgList argList() {
            return ArgList.cast(nth(syntax, KINDS_ARG_LIST, 0));
        }

        /**
         * Liefert das erste direkte Token <code>'call'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken callKw() {
            return token(syntax, VJavaSyntaxKind.CALL_KW);
        }
    }

    /** Fassade für {@code ReturnStmt}: <code>'return' Expr? (':' Block?)?</code>. */
    public static final class ReturnStmt implements Item {
        private final SyntaxNode syntax;

        private ReturnStmt(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#RETURN_STMT} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static ReturnStmt cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.RETURN_STMT ? new ReturnStmt(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Expr}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Expr expr() {
            return Expr.cast(nth(syntax, KINDS_EXPR, 0));
        }

        /**
         * Liefert das 1. Kind der Art {@code Block}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Block block() {
            return Block.cast(nth(syntax, KINDS_BLOCK, 0));
        }

        /**
         * Liefert das erste direkte Token <code>'return'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken returnKw() {
            return token(syntax, VJavaSyntaxKind.RETURN_KW);
        }

        /**
         * Liefert das erste direkte Token <code>':'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken colon() {
            return token(syntax, VJavaSyntaxKind.COLON);
        }
    }

    /**
     * Fassade für {@code SayStmt}: <code>speaker:Name? 'string' Expr* MenuCondition? ChoiceAction? (':'
     * Block?)?</code>.
     */
    public static final class SayStmt implements Item {
        private final SyntaxNode syntax;

        private SayStmt(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#SAY_STMT} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static SayStmt cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.SAY_STMT ? new SayStmt(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Name} (Label {@code speaker}).
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Name speaker() {
            return Name.cast(nth(syntax, KINDS_NAME, 0));
        }

        /**
         * Liefert alle direkten Kinder der Art {@code Expr}.
         *
         * @return Fassaden in Quellreihenfolge
         */
        public List<Expr> exprs() {
            List<Expr> out = new ArrayList<>();
            for (SyntaxNode n : all(syntax, KINDS_EXPR)) {
                out.add(Expr.cast(n));
            }
            return out;
        }

        /**
         * Liefert das 1. Kind der Art {@code MenuCondition}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public MenuCondition menuCondition() {
            return MenuCondition.cast(nth(syntax, KINDS_MENU_CONDITION, 0));
        }

        /**
         * Liefert das 1. Kind der Art {@code ChoiceAction}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public ChoiceAction choiceAction() {
            return ChoiceAction.cast(nth(syntax, KINDS_CHOICE_ACTION, 0));
        }

        /**
         * Liefert das 1. Kind der Art {@code Block}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Block block() {
            return Block.cast(nth(syntax, KINDS_BLOCK, 0));
        }

        /**
         * Liefert das erste direkte Token <code>'string'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken string() {
            return token(syntax, VJavaSyntaxKind.STRING);
        }

        /**
         * Liefert das erste direkte Token <code>':'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken colon() {
            return token(syntax, VJavaSyntaxKind.COLON);
        }
    }

    /** Fassade für {@code ChoiceAction}: <code>'-&gt;' Item</code>. */
    public static final class ChoiceAction implements AstNode {
        private final SyntaxNode syntax;

        private ChoiceAction(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#CHOICE_ACTION} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static ChoiceAction cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.CHOICE_ACTION ? new ChoiceAction(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Item}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Item item() {
            return Item.cast(nth(syntax, KINDS_ITEM, 0));
        }

        /**
         * Liefert das erste direkte Token <code>'-&gt;'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken thinArrow() {
            return token(syntax, VJavaSyntaxKind.THIN_ARROW);
        }
    }

    /** Fassade für {@code MenuCondition}: <code>'if' Expr</code>. */
    public static final class MenuCondition implements AstNode {
        private final SyntaxNode syntax;

        private MenuCondition(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#MENU_CONDITION} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static MenuCondition cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.MENU_CONDITION ? new MenuCondition(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Expr}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Expr expr() {
            return Expr.cast(nth(syntax, KINDS_EXPR, 0));
        }

        /**
         * Liefert das erste direkte Token <code>'if'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken ifKw() {
            return token(syntax, VJavaSyntaxKind.IF_KW);
        }
    }

    /** Fassade für {@code JavaBlockStmt}: <code>JavaDescription? 'java_block'?</code>. */
    public static final class JavaBlockStmt implements Item {
        private final SyntaxNode syntax;

        private JavaBlockStmt(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#JAVA_BLOCK_STMT} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static JavaBlockStmt cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.JAVA_BLOCK_STMT ? new JavaBlockStmt(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code JavaDescription}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public JavaDescription javaDescription() {
            return JavaDescription.cast(nth(syntax, KINDS_JAVA_DESCRIPTION, 0));
        }

        /**
         * Liefert das erste direkte Token <code>'java_block'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken javaBlock() {
            return token(syntax, VJavaSyntaxKind.JAVA_BLOCK);
        }
    }

    /** Fassade für {@code JavaDescription}: <code>'::' 'ident'*</code>. */
    public static final class JavaDescription implements AstNode {
        private final SyntaxNode syntax;

        private JavaDescription(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#JAVA_DESCRIPTION} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static JavaDescription cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.JAVA_DESCRIPTION ? new JavaDescription(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das erste direkte Token <code>'::'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken colon2() {
            return token(syntax, VJavaSyntaxKind.COLON2);
        }

        /**
         * Liefert das erste direkte Token <code>'ident'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken ident() {
            return token(syntax, VJavaSyntaxKind.IDENT);
        }
    }

    /** Fassade für {@code MatchArm}: <code>pattern:Expr '=&gt;' body:Expr</code>. */
    public static final class MatchArm implements Item {
        private final SyntaxNode syntax;

        private MatchArm(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#MATCH_ARM} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static MatchArm cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.MATCH_ARM ? new MatchArm(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Expr} (Label {@code pattern}).
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Expr pattern() {
            return Expr.cast(nth(syntax, KINDS_EXPR, 0));
        }

        /**
         * Liefert das 2. Kind der Art {@code Expr} (Label {@code body}).
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Expr body() {
            return Expr.cast(nth(syntax, KINDS_EXPR, 1));
        }

        /**
         * Liefert das erste direkte Token <code>'=&gt;'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken fatArrow() {
            return token(syntax, VJavaSyntaxKind.FAT_ARROW);
        }
    }

    /** Fassade für {@code CommandStmt}: <code>'$'? (Expr | Keyword) (Expr | Keyword | '=')* (':' Block?)?</code>. */
    public static final class CommandStmt implements Item {
        private final SyntaxNode syntax;

        private CommandStmt(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#COMMAND_STMT} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static CommandStmt cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.COMMAND_STMT ? new CommandStmt(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Expr}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Expr expr() {
            return Expr.cast(nth(syntax, KINDS_EXPR, 0));
        }

        /**
         * Liefert alle direkten Kinder der Art {@code Expr}.
         *
         * @return Fassaden in Quellreihenfolge
         */
        public List<Expr> exprs() {
            List<Expr> out = new ArrayList<>();
            for (SyntaxNode n : all(syntax, KINDS_EXPR)) {
                out.add(Expr.cast(n));
            }
            return out;
        }

        /**
         * Liefert das 1. Kind der Art {@code Keyword}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Keyword keyword() {
            return Keyword.cast(nth(syntax, KINDS_KEYWORD, 0));
        }

        /**
         * Liefert alle direkten Kinder der Art {@code Keyword}.
         *
         * @return Fassaden in Quellreihenfolge
         */
        public List<Keyword> keywords() {
            List<Keyword> out = new ArrayList<>();
            for (SyntaxNode n : all(syntax, KINDS_KEYWORD)) {
                out.add(Keyword.cast(n));
            }
            return out;
        }

        /**
         * Liefert das 1. Kind der Art {@code Block}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Block block() {
            return Block.cast(nth(syntax, KINDS_BLOCK, 0));
        }

        /**
         * Liefert das erste direkte Token <code>'$'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken dollar() {
            return token(syntax, VJavaSyntaxKind.DOLLAR);
        }

        /**
         * Liefert das erste direkte Token <code>'='</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken eq() {
            return token(syntax, VJavaSyntaxKind.EQ);
        }

        /**
         * Liefert das erste direkte Token <code>':'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken colon() {
            return token(syntax, VJavaSyntaxKind.COLON);
        }
    }

    /**
     * Fassade für {@code Keyword}: <code>'module' | 'import' | 'from' | 'export' | 'pub' | 'async' | 'def' | 'record' |
     * 'struct' | 'enum' | 'sealed' | 'let' | 'var' | 'define' | 'default' | 'label' | 'menu' | 'elif' | 'else' |
     * 'while' | 'jump' | 'call' | 'return' | 'then' | 'as'</code>.
     */
    public static final class Keyword implements AstNode {
        private final SyntaxNode syntax;

        private Keyword(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#KEYWORD} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static Keyword cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.KEYWORD ? new Keyword(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das erste direkte Token <code>'module'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken moduleKw() {
            return token(syntax, VJavaSyntaxKind.MODULE_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'import'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken importKw() {
            return token(syntax, VJavaSyntaxKind.IMPORT_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'from'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken fromKw() {
            return token(syntax, VJavaSyntaxKind.FROM_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'export'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken exportKw() {
            return token(syntax, VJavaSyntaxKind.EXPORT_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'pub'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken pubKw() {
            return token(syntax, VJavaSyntaxKind.PUB_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'async'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken asyncKw() {
            return token(syntax, VJavaSyntaxKind.ASYNC_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'def'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken defKw() {
            return token(syntax, VJavaSyntaxKind.DEF_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'record'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken recordKw() {
            return token(syntax, VJavaSyntaxKind.RECORD_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'struct'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken structKw() {
            return token(syntax, VJavaSyntaxKind.STRUCT_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'enum'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken enumKw() {
            return token(syntax, VJavaSyntaxKind.ENUM_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'sealed'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken sealedKw() {
            return token(syntax, VJavaSyntaxKind.SEALED_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'let'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken letKw() {
            return token(syntax, VJavaSyntaxKind.LET_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'var'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken varKw() {
            return token(syntax, VJavaSyntaxKind.VAR_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'define'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken defineKw() {
            return token(syntax, VJavaSyntaxKind.DEFINE_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'default'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken defaultKw() {
            return token(syntax, VJavaSyntaxKind.DEFAULT_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'label'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken labelKw() {
            return token(syntax, VJavaSyntaxKind.LABEL_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'menu'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken menuKw() {
            return token(syntax, VJavaSyntaxKind.MENU_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'elif'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken elifKw() {
            return token(syntax, VJavaSyntaxKind.ELIF_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'else'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken elseKw() {
            return token(syntax, VJavaSyntaxKind.ELSE_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'while'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken whileKw() {
            return token(syntax, VJavaSyntaxKind.WHILE_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'jump'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken jumpKw() {
            return token(syntax, VJavaSyntaxKind.JUMP_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'call'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken callKw() {
            return token(syntax, VJavaSyntaxKind.CALL_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'return'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken returnKw() {
            return token(syntax, VJavaSyntaxKind.RETURN_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'then'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken thenKw() {
            return token(syntax, VJavaSyntaxKind.THEN_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'as'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken asKw() {
            return token(syntax, VJavaSyntaxKind.AS_KW);
        }
    }

    /** Fassade für {@code Literal}: <code>'int_number' | 'float_number' | 'string' | 'true' | 'false'</code>. */
    public static final class Literal implements Expr {
        private final SyntaxNode syntax;

        private Literal(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#LITERAL} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static Literal cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.LITERAL ? new Literal(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das erste direkte Token <code>'int_number'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken intNumber() {
            return token(syntax, VJavaSyntaxKind.INT_NUMBER);
        }

        /**
         * Liefert das erste direkte Token <code>'float_number'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken floatNumber() {
            return token(syntax, VJavaSyntaxKind.FLOAT_NUMBER);
        }

        /**
         * Liefert das erste direkte Token <code>'string'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken string() {
            return token(syntax, VJavaSyntaxKind.STRING);
        }

        /**
         * Liefert das erste direkte Token <code>'true'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken trueKw() {
            return token(syntax, VJavaSyntaxKind.TRUE_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'false'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken falseKw() {
            return token(syntax, VJavaSyntaxKind.FALSE_KW);
        }
    }

    /** Fassade für {@code NameRef}: <code>'ident'</code>. */
    public static final class NameRef implements Expr {
        private final SyntaxNode syntax;

        private NameRef(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#NAME_REF} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static NameRef cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.NAME_REF ? new NameRef(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das erste direkte Token <code>'ident'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken ident() {
            return token(syntax, VJavaSyntaxKind.IDENT);
        }
    }

    /** Fassade für {@code ParenExpr}: <code>'(' (Expr TypeAnnotation? (',' Expr TypeAnnotation?)*)? ')'</code>. */
    public static final class ParenExpr implements Expr {
        private final SyntaxNode syntax;

        private ParenExpr(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#PAREN_EXPR} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static ParenExpr cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.PAREN_EXPR ? new ParenExpr(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Expr}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Expr expr() {
            return Expr.cast(nth(syntax, KINDS_EXPR, 0));
        }

        /**
         * Liefert alle direkten Kinder der Art {@code Expr}.
         *
         * @return Fassaden in Quellreihenfolge
         */
        public List<Expr> exprs() {
            List<Expr> out = new ArrayList<>();
            for (SyntaxNode n : all(syntax, KINDS_EXPR)) {
                out.add(Expr.cast(n));
            }
            return out;
        }

        /**
         * Liefert das 1. Kind der Art {@code TypeAnnotation}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public TypeAnnotation typeAnnotation() {
            return TypeAnnotation.cast(nth(syntax, KINDS_TYPE_ANNOTATION, 0));
        }

        /**
         * Liefert alle direkten Kinder der Art {@code TypeAnnotation}.
         *
         * @return Fassaden in Quellreihenfolge
         */
        public List<TypeAnnotation> typeAnnotations() {
            List<TypeAnnotation> out = new ArrayList<>();
            for (SyntaxNode n : all(syntax, KINDS_TYPE_ANNOTATION)) {
                out.add(TypeAnnotation.cast(n));
            }
            return out;
        }

        /**
         * Liefert das erste direkte Token <code>'('</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken lParen() {
            return token(syntax, VJavaSyntaxKind.L_PAREN);
        }

        /**
         * Liefert das erste direkte Token <code>','</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken comma() {
            return token(syntax, VJavaSyntaxKind.COMMA);
        }

        /**
         * Liefert das erste direkte Token <code>')'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken rParen() {
            return token(syntax, VJavaSyntaxKind.R_PAREN);
        }
    }

    /** Fassade für {@code ListExpr}: <code>'[' (Expr (',' Expr)*)? ']'</code>. */
    public static final class ListExpr implements Expr {
        private final SyntaxNode syntax;

        private ListExpr(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#LIST_EXPR} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static ListExpr cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.LIST_EXPR ? new ListExpr(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Expr}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Expr expr() {
            return Expr.cast(nth(syntax, KINDS_EXPR, 0));
        }

        /**
         * Liefert alle direkten Kinder der Art {@code Expr}.
         *
         * @return Fassaden in Quellreihenfolge
         */
        public List<Expr> exprs() {
            List<Expr> out = new ArrayList<>();
            for (SyntaxNode n : all(syntax, KINDS_EXPR)) {
                out.add(Expr.cast(n));
            }
            return out;
        }

        /**
         * Liefert das erste direkte Token <code>'['</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken lBrack() {
            return token(syntax, VJavaSyntaxKind.L_BRACK);
        }

        /**
         * Liefert das erste direkte Token <code>','</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken comma() {
            return token(syntax, VJavaSyntaxKind.COMMA);
        }

        /**
         * Liefert das erste direkte Token <code>']'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken rBrack() {
            return token(syntax, VJavaSyntaxKind.R_BRACK);
        }
    }

    /** Fassade für {@code CallExpr}: <code>Expr ArgList</code>. */
    public static final class CallExpr implements Expr {
        private final SyntaxNode syntax;

        private CallExpr(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#CALL_EXPR} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static CallExpr cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.CALL_EXPR ? new CallExpr(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Expr}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Expr expr() {
            return Expr.cast(nth(syntax, KINDS_EXPR, 0));
        }

        /**
         * Liefert das 1. Kind der Art {@code ArgList}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public ArgList argList() {
            return ArgList.cast(nth(syntax, KINDS_ARG_LIST, 0));
        }
    }

    /** Fassade für {@code ArgList}: <code>'(' (Arg (',' Arg)*)? ')'</code>. */
    public static final class ArgList implements AstNode {
        private final SyntaxNode syntax;

        private ArgList(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#ARG_LIST} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static ArgList cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.ARG_LIST ? new ArgList(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Arg}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Arg arg() {
            return Arg.cast(nth(syntax, KINDS_ARG, 0));
        }

        /**
         * Liefert alle direkten Kinder der Art {@code Arg}.
         *
         * @return Fassaden in Quellreihenfolge
         */
        public List<Arg> args() {
            List<Arg> out = new ArrayList<>();
            for (SyntaxNode n : all(syntax, KINDS_ARG)) {
                out.add(Arg.cast(n));
            }
            return out;
        }

        /**
         * Liefert das erste direkte Token <code>'('</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken lParen() {
            return token(syntax, VJavaSyntaxKind.L_PAREN);
        }

        /**
         * Liefert das erste direkte Token <code>','</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken comma() {
            return token(syntax, VJavaSyntaxKind.COMMA);
        }

        /**
         * Liefert das erste direkte Token <code>')'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken rParen() {
            return token(syntax, VJavaSyntaxKind.R_PAREN);
        }
    }

    /** Fassade für {@code Arg}: <code>(Name '=')? Expr</code>. */
    public static final class Arg implements AstNode {
        private final SyntaxNode syntax;

        private Arg(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#ARG} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static Arg cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.ARG ? new Arg(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Name}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Name name() {
            return Name.cast(nth(syntax, KINDS_NAME, 0));
        }

        /**
         * Liefert das 1. Kind der Art {@code Expr}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Expr expr() {
            return Expr.cast(nth(syntax, KINDS_EXPR, 0));
        }

        /**
         * Liefert das erste direkte Token <code>'='</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken eq() {
            return token(syntax, VJavaSyntaxKind.EQ);
        }
    }

    /** Fassade für {@code FieldExpr}: <code>Expr '.' Name</code>. */
    public static final class FieldExpr implements Expr {
        private final SyntaxNode syntax;

        private FieldExpr(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#FIELD_EXPR} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static FieldExpr cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.FIELD_EXPR ? new FieldExpr(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Expr}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Expr expr() {
            return Expr.cast(nth(syntax, KINDS_EXPR, 0));
        }

        /**
         * Liefert das 1. Kind der Art {@code Name}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Name name() {
            return Name.cast(nth(syntax, KINDS_NAME, 0));
        }

        /**
         * Liefert das erste direkte Token <code>'.'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken dot() {
            return token(syntax, VJavaSyntaxKind.DOT);
        }
    }

    /** Fassade für {@code IndexExpr}: <code>base:Expr '[' index:Expr ']'</code>. */
    public static final class IndexExpr implements Expr {
        private final SyntaxNode syntax;

        private IndexExpr(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#INDEX_EXPR} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static IndexExpr cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.INDEX_EXPR ? new IndexExpr(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Expr} (Label {@code base}).
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Expr base() {
            return Expr.cast(nth(syntax, KINDS_EXPR, 0));
        }

        /**
         * Liefert das 2. Kind der Art {@code Expr} (Label {@code index}).
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Expr index() {
            return Expr.cast(nth(syntax, KINDS_EXPR, 1));
        }

        /**
         * Liefert das erste direkte Token <code>'['</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken lBrack() {
            return token(syntax, VJavaSyntaxKind.L_BRACK);
        }

        /**
         * Liefert das erste direkte Token <code>']'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken rBrack() {
            return token(syntax, VJavaSyntaxKind.R_BRACK);
        }
    }

    /**
     * Fassade für {@code BinExpr}: <code>lhs:Expr op:('||' | '&amp;&amp;' | '==' | '!=' | '&lt;' | '&lt;=' | '&gt;' |
     * '&gt;=' | '+' | '-' | '*' | '/' | '%') rhs:Expr</code>.
     */
    public static final class BinExpr implements Expr {
        private final SyntaxNode syntax;

        private BinExpr(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#BIN_EXPR} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static BinExpr cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.BIN_EXPR ? new BinExpr(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Expr} (Label {@code lhs}).
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Expr lhs() {
            return Expr.cast(nth(syntax, KINDS_EXPR, 0));
        }

        /**
         * Liefert das 2. Kind der Art {@code Expr} (Label {@code rhs}).
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Expr rhs() {
            return Expr.cast(nth(syntax, KINDS_EXPR, 1));
        }

        /**
         * Liefert das erste direkte Token <code>'||'</code>, <code>'&amp;&amp;'</code>, <code>'=='</code>,
         * <code>'!='</code>, <code>'&lt;'</code>, <code>'&lt;='</code>, <code>'&gt;'</code>, <code>'&gt;='</code>,
         * <code>'+'</code>, <code>'-'</code>, <code>'*'</code>, <code>'/'</code>, <code>'%'</code> (Label {@code op}).
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken op() {
            return token(syntax, EnumSet.of(VJavaSyntaxKind.PIPE2, VJavaSyntaxKind.AMP2, VJavaSyntaxKind.EQ2,
                    VJavaSyntaxKind.NEQ, VJavaSyntaxKind.LT, VJavaSyntaxKind.LTEQ, VJavaSyntaxKind.GT,
                    VJavaSyntaxKind.GTEQ, VJavaSyntaxKind.PLUS, VJavaSyntaxKind.MINUS, VJavaSyntaxKind.STAR,
                    VJavaSyntaxKind.SLASH, VJavaSyntaxKind.PERCENT));
        }
    }

    /** Fassade für {@code PrefixExpr}: <code>op:('-' | '!' | 'not' | 'await') Expr</code>. */
    public static final class PrefixExpr implements Expr {
        private final SyntaxNode syntax;

        private PrefixExpr(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#PREFIX_EXPR} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static PrefixExpr cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.PREFIX_EXPR ? new PrefixExpr(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Expr}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Expr expr() {
            return Expr.cast(nth(syntax, KINDS_EXPR, 0));
        }

        /**
         * Liefert das erste direkte Token <code>'-'</code>, <code>'!'</code>, <code>'not'</code>, <code>'await'</code>
         * (Label {@code op}).
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken op() {
            return token(syntax, EnumSet.of(VJavaSyntaxKind.MINUS, VJavaSyntaxKind.BANG, VJavaSyntaxKind.NOT_KW,
                    VJavaSyntaxKind.AWAIT_KW));
        }
    }

    /** Fassade für {@code IfExpr}: <code>'if' cond:Expr 'then' then:Expr 'else' otherwise:Expr</code>. */
    public static final class IfExpr implements Expr {
        private final SyntaxNode syntax;

        private IfExpr(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#IF_EXPR} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static IfExpr cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.IF_EXPR ? new IfExpr(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Expr} (Label {@code cond}).
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Expr cond() {
            return Expr.cast(nth(syntax, KINDS_EXPR, 0));
        }

        /**
         * Liefert das 2. Kind der Art {@code Expr} (Label {@code then}).
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Expr then() {
            return Expr.cast(nth(syntax, KINDS_EXPR, 1));
        }

        /**
         * Liefert das 3. Kind der Art {@code Expr} (Label {@code otherwise}).
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Expr otherwise() {
            return Expr.cast(nth(syntax, KINDS_EXPR, 2));
        }

        /**
         * Liefert das erste direkte Token <code>'if'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken ifKw() {
            return token(syntax, VJavaSyntaxKind.IF_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'then'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken thenKw() {
            return token(syntax, VJavaSyntaxKind.THEN_KW);
        }

        /**
         * Liefert das erste direkte Token <code>'else'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken elseKw() {
            return token(syntax, VJavaSyntaxKind.ELSE_KW);
        }
    }

    /** Fassade für {@code MatchExpr}: <code>'match' Expr</code>. */
    public static final class MatchExpr implements Expr {
        private final SyntaxNode syntax;

        private MatchExpr(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#MATCH_EXPR} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static MatchExpr cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.MATCH_EXPR ? new MatchExpr(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Expr}.
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Expr expr() {
            return Expr.cast(nth(syntax, KINDS_EXPR, 0));
        }

        /**
         * Liefert das erste direkte Token <code>'match'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken matchKw() {
            return token(syntax, VJavaSyntaxKind.MATCH_KW);
        }
    }

    /** Fassade für {@code LambdaExpr}: <code>params:Expr '=&gt;' body:Expr</code>. */
    public static final class LambdaExpr implements Expr {
        private final SyntaxNode syntax;

        private LambdaExpr(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#LAMBDA_EXPR} in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static LambdaExpr cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.LAMBDA_EXPR ? new LambdaExpr(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Liefert das 1. Kind der Art {@code Expr} (Label {@code params}).
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Expr params() {
            return Expr.cast(nth(syntax, KINDS_EXPR, 0));
        }

        /**
         * Liefert das 2. Kind der Art {@code Expr} (Label {@code body}).
         *
         * @return Fassade oder {@code null}, wenn das Kind fehlt
         */
        public Expr body() {
            return Expr.cast(nth(syntax, KINDS_EXPR, 1));
        }

        /**
         * Liefert das erste direkte Token <code>'=&gt;'</code>.
         *
         * @return Token oder {@code null}
         */
        public SyntaxToken fatArrow() {
            return token(syntax, VJavaSyntaxKind.FAT_ARROW);
        }
    }

    /** Fassade für Fehlerknoten ({@link VJavaSyntaxKind#ERROR}). */
    public static final class ErrorNode implements AstNode {
        private final SyntaxNode syntax;

        private ErrorNode(SyntaxNode syntax) {
            this.syntax = syntax;
        }

        /**
         * Wandelt einen Fehlerknoten in die Fassade um.
         *
         * @param node Knoten oder {@code null}
         * @return Fassade oder {@code null}, wenn die Art nicht passt
         */
        public static ErrorNode cast(SyntaxNode node) {
            return node != null && node.kind() == VJavaSyntaxKind.ERROR ? new ErrorNode(node) : null;
        }

        @Override
        public SyntaxNode syntax() {
            return syntax;
        }

        /**
         * Prüft, ob der Fehlerknoten ein fehlendes Element markiert (keine Kinder).
         *
         * @return {@code true} bei fehlendem Element
         */
        public boolean isMissing() {
            return syntax.children().isEmpty();
        }
    }

    private static SyntaxNode nth(SyntaxNode parent, Set<VJavaSyntaxKind> kinds, int n) {
        int seen = 0;
        for (SyntaxNode child : parent.childNodes()) {
            if (kinds.contains(child.kind())) {
                if (seen == n) {
                    return child;
                }
                seen++;
            }
        }
        return null;
    }

    private static List<SyntaxNode> all(SyntaxNode parent, Set<VJavaSyntaxKind> kinds) {
        List<SyntaxNode> out = new ArrayList<>();
        for (SyntaxNode child : parent.childNodes()) {
            if (kinds.contains(child.kind())) {
                out.add(child);
            }
        }
        return out;
    }

    private static SyntaxToken token(SyntaxNode parent, VJavaSyntaxKind kind) {
        for (SyntaxElement child : parent.children()) {
            if (child instanceof SyntaxToken t && t.kind() == kind) {
                return t;
            }
        }
        return null;
    }

    private static SyntaxToken token(SyntaxNode parent, Set<VJavaSyntaxKind> kinds) {
        for (SyntaxElement child : parent.children()) {
            if (child instanceof SyntaxToken t && kinds.contains(t.kind())) {
                return t;
            }
        }
        return null;
    }
}
