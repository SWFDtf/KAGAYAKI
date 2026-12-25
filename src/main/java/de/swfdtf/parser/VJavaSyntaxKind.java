package de.swfdtf.parser;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Token- und CST-Knotenarten der vJava-Grammatik ({@code #5226}).
 *
 * <p>GENERIERT aus vjava.ungram durch VJavaGrammarCodegen — nicht von Hand bearbeiten
 * (./gradlew generateVJavaGrammar).</p>
 */
public enum VJavaSyntaxKind {
    /** Trivia-Token {@code whitespace}. */
    WHITESPACE(Category.TRIVIA, null),
    /** Trivia-Token {@code newline}. */
    NEWLINE(Category.TRIVIA, null),
    /** Trivia-Token {@code comment}. */
    COMMENT(Category.TRIVIA, null),
    /** Literal-Token {@code ident}. */
    IDENT(Category.LITERAL, null),
    /** Literal-Token {@code int_number}. */
    INT_NUMBER(Category.LITERAL, null),
    /** Literal-Token {@code float_number}. */
    FLOAT_NUMBER(Category.LITERAL, null),
    /** Literal-Token {@code string}. */
    STRING(Category.LITERAL, null),
    /** Literal-Token {@code java_block}. */
    JAVA_BLOCK(Category.LITERAL, null),
    /** Fehler-Token {@code error_token} (unbekanntes Zeichen, offener String/Java-Block). */
    ERROR_TOKEN(Category.ERROR, null),
    /** Schlüsselwort {@code module}. */
    MODULE_KW(Category.KEYWORD, "module"),
    /** Schlüsselwort {@code import}. */
    IMPORT_KW(Category.KEYWORD, "import"),
    /** Schlüsselwort {@code as}. */
    AS_KW(Category.KEYWORD, "as"),
    /** Schlüsselwort {@code from}. */
    FROM_KW(Category.KEYWORD, "from"),
    /** Schlüsselwort {@code export}. */
    EXPORT_KW(Category.KEYWORD, "export"),
    /** Schlüsselwort {@code pub}. */
    PUB_KW(Category.KEYWORD, "pub"),
    /** Schlüsselwort {@code async}. */
    ASYNC_KW(Category.KEYWORD, "async"),
    /** Schlüsselwort {@code def}. */
    DEF_KW(Category.KEYWORD, "def"),
    /** Schlüsselwort {@code record}. */
    RECORD_KW(Category.KEYWORD, "record"),
    /** Schlüsselwort {@code struct}. */
    STRUCT_KW(Category.KEYWORD, "struct"),
    /** Schlüsselwort {@code sealed}. */
    SEALED_KW(Category.KEYWORD, "sealed"),
    /** Schlüsselwort {@code enum}. */
    ENUM_KW(Category.KEYWORD, "enum"),
    /** Schlüsselwort {@code let}. */
    LET_KW(Category.KEYWORD, "let"),
    /** Schlüsselwort {@code var}. */
    VAR_KW(Category.KEYWORD, "var"),
    /** Schlüsselwort {@code define}. */
    DEFINE_KW(Category.KEYWORD, "define"),
    /** Schlüsselwort {@code default}. */
    DEFAULT_KW(Category.KEYWORD, "default"),
    /** Schlüsselwort {@code label}. */
    LABEL_KW(Category.KEYWORD, "label"),
    /** Schlüsselwort {@code menu}. */
    MENU_KW(Category.KEYWORD, "menu"),
    /** Schlüsselwort {@code if}. */
    IF_KW(Category.KEYWORD, "if"),
    /** Schlüsselwort {@code elif}. */
    ELIF_KW(Category.KEYWORD, "elif"),
    /** Schlüsselwort {@code else}. */
    ELSE_KW(Category.KEYWORD, "else"),
    /** Schlüsselwort {@code while}. */
    WHILE_KW(Category.KEYWORD, "while"),
    /** Schlüsselwort {@code jump}. */
    JUMP_KW(Category.KEYWORD, "jump"),
    /** Schlüsselwort {@code call}. */
    CALL_KW(Category.KEYWORD, "call"),
    /** Schlüsselwort {@code return}. */
    RETURN_KW(Category.KEYWORD, "return"),
    /** Schlüsselwort {@code then}. */
    THEN_KW(Category.KEYWORD, "then"),
    /** Schlüsselwort {@code true}. */
    TRUE_KW(Category.KEYWORD, "true"),
    /** Schlüsselwort {@code false}. */
    FALSE_KW(Category.KEYWORD, "false"),
    /** Schlüsselwort {@code not}. */
    NOT_KW(Category.KEYWORD, "not"),
    /** Schlüsselwort {@code await}. */
    AWAIT_KW(Category.KEYWORD, "await"),
    /** Schlüsselwort {@code match}. */
    MATCH_KW(Category.KEYWORD, "match"),
    /** Interpunktion <code>.</code>. */
    DOT(Category.PUNCT, "."),
    /** Interpunktion <code>,</code>. */
    COMMA(Category.PUNCT, ","),
    /** Interpunktion <code>&#64;</code>. */
    AT(Category.PUNCT, "@"),
    /** Interpunktion <code>&#123;</code>. */
    L_CURLY(Category.PUNCT, "{"),
    /** Interpunktion <code>&#125;</code>. */
    R_CURLY(Category.PUNCT, "}"),
    /** Interpunktion <code>=</code>. */
    EQ(Category.PUNCT, "="),
    /** Interpunktion <code>:</code>. */
    COLON(Category.PUNCT, ":"),
    /** Interpunktion <code>[</code>. */
    L_BRACK(Category.PUNCT, "["),
    /** Interpunktion <code>]</code>. */
    R_BRACK(Category.PUNCT, "]"),
    /** Interpunktion <code>(</code>. */
    L_PAREN(Category.PUNCT, "("),
    /** Interpunktion <code>)</code>. */
    R_PAREN(Category.PUNCT, ")"),
    /** Interpunktion <code>-&gt;</code>. */
    THIN_ARROW(Category.PUNCT, "->"),
    /** Interpunktion <code>$</code>. */
    DOLLAR(Category.PUNCT, "$"),
    /** Interpunktion <code>::</code>. */
    COLON2(Category.PUNCT, "::"),
    /** Interpunktion <code>=&gt;</code>. */
    FAT_ARROW(Category.PUNCT, "=>"),
    /** Interpunktion <code>||</code>. */
    PIPE2(Category.PUNCT, "||"),
    /** Interpunktion <code>&amp;&amp;</code>. */
    AMP2(Category.PUNCT, "&&"),
    /** Interpunktion <code>==</code>. */
    EQ2(Category.PUNCT, "=="),
    /** Interpunktion <code>!=</code>. */
    NEQ(Category.PUNCT, "!="),
    /** Interpunktion <code>&lt;</code>. */
    LT(Category.PUNCT, "<"),
    /** Interpunktion <code>&lt;=</code>. */
    LTEQ(Category.PUNCT, "<="),
    /** Interpunktion <code>&gt;</code>. */
    GT(Category.PUNCT, ">"),
    /** Interpunktion <code>&gt;=</code>. */
    GTEQ(Category.PUNCT, ">="),
    /** Interpunktion <code>+</code>. */
    PLUS(Category.PUNCT, "+"),
    /** Interpunktion <code>-</code>. */
    MINUS(Category.PUNCT, "-"),
    /** Interpunktion <code>*</code>. */
    STAR(Category.PUNCT, "*"),
    /** Interpunktion <code>/</code>. */
    SLASH(Category.PUNCT, "/"),
    /** Interpunktion <code>%</code>. */
    PERCENT(Category.PUNCT, "%"),
    /** Interpunktion <code>!</code>. */
    BANG(Category.PUNCT, "!"),
    /** Interpunktion <code>;</code>. */
    SEMICOLON(Category.PUNCT, ";"),
    /** Interpunktion <code>?</code>. */
    QUESTION(Category.PUNCT, "?"),
    /** Interpunktion <code>|</code>. */
    PIPE(Category.PUNCT, "|"),
    /** Interpunktion <code>&amp;</code>. */
    AMP(Category.PUNCT, "&"),
    /** Interpunktion <code>^</code>. */
    CARET(Category.PUNCT, "^"),
    /** Interpunktion <code>~</code>. */
    TILDE(Category.PUNCT, "~"),
    /** CST-Knoten {@code SourceFile}: <code>Item*</code>. */
    SOURCE_FILE(Category.NODE, null),
    /** CST-Knoten {@code Block}: <code>Item*</code>. */
    BLOCK(Category.NODE, null),
    /** CST-Knoten {@code Name}: <code>'ident' | Keyword</code>. */
    NAME(Category.NODE, null),
    /** CST-Knoten {@code Path}: <code>Name ('.' Name)*</code>. */
    PATH(Category.NODE, null),
    /** CST-Knoten {@code ModuleDecl}: <code>'module' Path</code>. */
    MODULE_DECL(Category.NODE, null),
    /** CST-Knoten {@code ImportDecl}: <code>'import' Path ('as' alias:Name)?</code>. */
    IMPORT_DECL(Category.NODE, null),
    /** CST-Knoten {@code FromImportDecl}: <code>'from' Path 'import' ImportItem (',' ImportItem)*</code>. */
    FROM_IMPORT_DECL(Category.NODE, null),
    /** CST-Knoten {@code ImportItem}: <code>Name ('as' alias:Name)?</code>. */
    IMPORT_ITEM(Category.NODE, null),
    /** CST-Knoten {@code ExportDecl}: <code>'export' Name (',' Name)*</code>. */
    EXPORT_DECL(Category.NODE, null),
    /**
     * CST-Knoten {@code JavaImportDecl}: <code>'&#64;' 'ident' 'import' '&#123;' (Path (',' Path)*)? '&#125;'</code>.
     */
    JAVA_IMPORT_DECL(Category.NODE, null),
    /**
     * CST-Knoten {@code FnDecl}: <code>('pub' | 'export')? 'async'? 'def' Name TypeParamList? ParamList RetType? ('='
     * Expr)? (':' Block?)?</code>.
     */
    FN_DECL(Category.NODE, null),
    /**
     * CST-Knoten {@code RecordDecl}: <code>('pub' | 'export')? ('record' | 'struct') Name TypeParamList?
     * ParamList</code>.
     */
    RECORD_DECL(Category.NODE, null),
    /**
     * CST-Knoten {@code EnumDecl}: <code>('pub' | 'export')? 'sealed'? 'enum' Name TypeParamList? ':' Block?</code>.
     */
    ENUM_DECL(Category.NODE, null),
    /** CST-Knoten {@code EnumVariant}: <code>Name ParamList?</code>. */
    ENUM_VARIANT(Category.NODE, null),
    /** CST-Knoten {@code TypeParamList}: <code>'[' Name (',' Name)* ']'</code>. */
    TYPE_PARAM_LIST(Category.NODE, null),
    /** CST-Knoten {@code ParamList}: <code>'(' (Param (',' Param)*)? ')'</code>. */
    PARAM_LIST(Category.NODE, null),
    /** CST-Knoten {@code Param}: <code>Name TypeAnnotation? ('=' defaultValue:Expr)?</code>. */
    PARAM(Category.NODE, null),
    /** CST-Knoten {@code TypeAnnotation}: <code>':' TypeRef</code>. */
    TYPE_ANNOTATION(Category.NODE, null),
    /** CST-Knoten {@code RetType}: <code>'-&gt;' TypeRef</code>. */
    RET_TYPE(Category.NODE, null),
    /** CST-Knoten {@code PathType}: <code>Path TypeArgList?</code>. */
    PATH_TYPE(Category.NODE, null),
    /** CST-Knoten {@code TypeArgList}: <code>'[' TypeRef (',' TypeRef)* ']'</code>. */
    TYPE_ARG_LIST(Category.NODE, null),
    /** CST-Knoten {@code FnType}: <code>'(' (TypeRef (',' TypeRef)*)? ')' '-&gt;' TypeRef</code>. */
    FN_TYPE(Category.NODE, null),
    /**
     * CST-Knoten {@code LetStmt}: <code>('pub' | 'export')? ('let' | 'var') Name TypeAnnotation? '=' Expr (':'
     * Block?)?</code>.
     */
    LET_STMT(Category.NODE, null),
    /** CST-Knoten {@code AssignStmt}: <code>'$'? target:Expr '=' value:Expr (':' Block?)?</code>. */
    ASSIGN_STMT(Category.NODE, null),
    /** CST-Knoten {@code DefineDecl}: <code>('define' | 'default') Path '=' Expr</code>. */
    DEFINE_DECL(Category.NODE, null),
    /** CST-Knoten {@code LabelDecl}: <code>'label' Name ParamList? ':' Block?</code>. */
    LABEL_DECL(Category.NODE, null),
    /** CST-Knoten {@code MenuStmt}: <code>'menu' (Name | 'string')? ':' Block?</code>. */
    MENU_STMT(Category.NODE, null),
    /** CST-Knoten {@code IfStmt}: <code>'if' Expr ':' Block? ElifClause* ElseClause?</code>. */
    IF_STMT(Category.NODE, null),
    /** CST-Knoten {@code ElifClause}: <code>'elif' Expr ':' Block?</code>. */
    ELIF_CLAUSE(Category.NODE, null),
    /** CST-Knoten {@code ElseClause}: <code>'else' ':' Block?</code>. */
    ELSE_CLAUSE(Category.NODE, null),
    /** CST-Knoten {@code WhileStmt}: <code>'while' Expr ':' Block?</code>. */
    WHILE_STMT(Category.NODE, null),
    /** CST-Knoten {@code JumpStmt}: <code>'jump' Name</code>. */
    JUMP_STMT(Category.NODE, null),
    /** CST-Knoten {@code CallStmt}: <code>'call' Name ArgList?</code>. */
    CALL_STMT(Category.NODE, null),
    /** CST-Knoten {@code ReturnStmt}: <code>'return' Expr? (':' Block?)?</code>. */
    RETURN_STMT(Category.NODE, null),
    /**
     * CST-Knoten {@code SayStmt}: <code>speaker:Name? 'string' Expr* MenuCondition? ChoiceAction? (':' Block?)?</code>.
     */
    SAY_STMT(Category.NODE, null),
    /** CST-Knoten {@code ChoiceAction}: <code>'-&gt;' Item</code>. */
    CHOICE_ACTION(Category.NODE, null),
    /** CST-Knoten {@code MenuCondition}: <code>'if' Expr</code>. */
    MENU_CONDITION(Category.NODE, null),
    /** CST-Knoten {@code JavaBlockStmt}: <code>JavaDescription? 'java_block'?</code>. */
    JAVA_BLOCK_STMT(Category.NODE, null),
    /** CST-Knoten {@code JavaDescription}: <code>'::' 'ident'*</code>. */
    JAVA_DESCRIPTION(Category.NODE, null),
    /** CST-Knoten {@code MatchArm}: <code>pattern:Expr '=&gt;' body:Expr</code>. */
    MATCH_ARM(Category.NODE, null),
    /** CST-Knoten {@code CommandStmt}: <code>'$'? (Expr | Keyword) (Expr | Keyword | '=')* (':' Block?)?</code>. */
    COMMAND_STMT(Category.NODE, null),
    /**
     * CST-Knoten {@code Keyword}: <code>'module' | 'import' | 'from' | 'export' | 'pub' | 'async' | 'def' | 'record' |
     * 'struct' | 'enum' | 'sealed' | 'let' | 'var' | 'define' | 'default' | 'label' | 'menu' | 'elif' | 'else' |
     * 'while' | 'jump' | 'call' | 'return' | 'then' | 'as'</code>.
     */
    KEYWORD(Category.NODE, null),
    /** CST-Knoten {@code Literal}: <code>'int_number' | 'float_number' | 'string' | 'true' | 'false'</code>. */
    LITERAL(Category.NODE, null),
    /** CST-Knoten {@code NameRef}: <code>'ident'</code>. */
    NAME_REF(Category.NODE, null),
    /** CST-Knoten {@code ParenExpr}: <code>'(' (Expr TypeAnnotation? (',' Expr TypeAnnotation?)*)? ')'</code>. */
    PAREN_EXPR(Category.NODE, null),
    /** CST-Knoten {@code ListExpr}: <code>'[' (Expr (',' Expr)*)? ']'</code>. */
    LIST_EXPR(Category.NODE, null),
    /** CST-Knoten {@code CallExpr}: <code>Expr ArgList</code>. */
    CALL_EXPR(Category.NODE, null),
    /** CST-Knoten {@code ArgList}: <code>'(' (Arg (',' Arg)*)? ')'</code>. */
    ARG_LIST(Category.NODE, null),
    /** CST-Knoten {@code Arg}: <code>(Name '=')? Expr</code>. */
    ARG(Category.NODE, null),
    /** CST-Knoten {@code FieldExpr}: <code>Expr '.' Name</code>. */
    FIELD_EXPR(Category.NODE, null),
    /** CST-Knoten {@code IndexExpr}: <code>base:Expr '[' index:Expr ']'</code>. */
    INDEX_EXPR(Category.NODE, null),
    /**
     * CST-Knoten {@code BinExpr}: <code>lhs:Expr op:('||' | '&amp;&amp;' | '==' | '!=' | '&lt;' | '&lt;=' | '&gt;' |
     * '&gt;=' | '+' | '-' | '*' | '/' | '%') rhs:Expr</code>.
     */
    BIN_EXPR(Category.NODE, null),
    /** CST-Knoten {@code PrefixExpr}: <code>op:('-' | '!' | 'not' | 'await') Expr</code>. */
    PREFIX_EXPR(Category.NODE, null),
    /** CST-Knoten {@code IfExpr}: <code>'if' cond:Expr 'then' then:Expr 'else' otherwise:Expr</code>. */
    IF_EXPR(Category.NODE, null),
    /** CST-Knoten {@code MatchExpr}: <code>'match' Expr</code>. */
    MATCH_EXPR(Category.NODE, null),
    /** CST-Knoten {@code LambdaExpr}: <code>params:Expr '=&gt;' body:Expr</code>. */
    LAMBDA_EXPR(Category.NODE, null),
    /** Fehlerknoten: unerwartete Token bzw. (ohne Kinder) ein fehlendes Element. */
    ERROR(Category.NODE, null);

    /** Grobe Klasse einer Art. */
    public enum Category {
        /** Leerraum, Zeilenumbruch, Kommentar. */
        TRIVIA,
        /** Token mit variablem Text (Bezeichner, Zahl, String, Java-Block). */
        LITERAL,
        /** Fehler-Token des Lexers. */
        ERROR,
        /** Schlüsselwort. */
        KEYWORD,
        /** Interpunktion/Operator. */
        PUNCT,
        /** CST-Knoten. */
        NODE
    }

    /** Interpunktion, nach absteigender Länge sortiert (längster Treffer zuerst). */
    public static final List<VJavaSyntaxKind> PUNCTUATION;

    private static final Map<String, VJavaSyntaxKind> KEYWORDS = new HashMap<>();

    static {
        List<VJavaSyntaxKind> punct = new ArrayList<>();
        for (VJavaSyntaxKind k : values()) {
            if (k.category == Category.KEYWORD) {
                KEYWORDS.put(k.text, k);
            } else if (k.category == Category.PUNCT) {
                punct.add(k);
            }
        }
        punct.sort(Comparator.comparingInt((VJavaSyntaxKind k) -> -k.text.length())
                .thenComparing(k -> k.text));
        PUNCTUATION = List.copyOf(punct);
    }

    private final Category category;
    private final String text;

    VJavaSyntaxKind(Category category, String text) {
        this.category = category;
        this.text = text;
    }

    /**
     * Liefert die Klasse der Art.
     *
     * @return Klasse
     */
    public Category category() {
        return category;
    }

    /**
     * Liefert den festen Text von Schlüsselwörtern und Interpunktion.
     *
     * @return fester Text oder {@code null}
     */
    public String text() {
        return text;
    }

    /**
     * Prüft, ob die Art ein Token ist.
     *
     * @return {@code true} für Token-Arten
     */
    public boolean isToken() {
        return category != Category.NODE;
    }

    /**
     * Prüft, ob die Art Trivia ist.
     *
     * @return {@code true} für Leerraum, Zeilenumbruch und Kommentar
     */
    public boolean isTrivia() {
        return category == Category.TRIVIA;
    }

    /**
     * Prüft, ob die Art ein Schlüsselwort ist.
     *
     * @return {@code true} für Schlüsselwörter
     */
    public boolean isKeyword() {
        return category == Category.KEYWORD;
    }

    /**
     * Liefert die Schlüsselwort-Art zu einem Bezeichnertext.
     *
     * @param text Bezeichnertext
     * @return Schlüsselwort-Art oder {@code null}
     */
    public static VJavaSyntaxKind keyword(String text) {
        return KEYWORDS.get(text);
    }
}
