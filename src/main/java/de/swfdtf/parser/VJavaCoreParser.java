package de.swfdtf.parser;

import de.swfdtf.parser.VJavaCoreAst.AssignStmt;
import de.swfdtf.parser.VJavaCoreAst.Await;
import de.swfdtf.parser.VJavaCoreAst.Binary;
import de.swfdtf.parser.VJavaCoreAst.BindPattern;
import de.swfdtf.parser.VJavaCoreAst.BoolLit;
import de.swfdtf.parser.VJavaCoreAst.Call;
import de.swfdtf.parser.VJavaCoreAst.CondBranch;
import de.swfdtf.parser.VJavaCoreAst.CtorPattern;
import de.swfdtf.parser.VJavaCoreAst.Decl;
import de.swfdtf.parser.VJavaCoreAst.Elvis;
import de.swfdtf.parser.VJavaCoreAst.EnumDecl;
import de.swfdtf.parser.VJavaCoreAst.ExportDecl;
import de.swfdtf.parser.VJavaCoreAst.Expr;
import de.swfdtf.parser.VJavaCoreAst.ExprStmt;
import de.swfdtf.parser.VJavaCoreAst.FieldAccess;
import de.swfdtf.parser.VJavaCoreAst.FieldAssignStmt;
import de.swfdtf.parser.VJavaCoreAst.FieldDecl;
import de.swfdtf.parser.VJavaCoreAst.FloatLit;
import de.swfdtf.parser.VJavaCoreAst.FunctionDecl;
import de.swfdtf.parser.VJavaCoreAst.FunctionTypeRef;
import de.swfdtf.parser.VJavaCoreAst.IfExpr;
import de.swfdtf.parser.VJavaCoreAst.IfStmt;
import de.swfdtf.parser.VJavaCoreAst.ImplDecl;
import de.swfdtf.parser.VJavaCoreAst.ImportDecl;
import de.swfdtf.parser.VJavaCoreAst.ImportItem;
import de.swfdtf.parser.VJavaCoreAst.IntLit;
import de.swfdtf.parser.VJavaCoreAst.Lambda;
import de.swfdtf.parser.VJavaCoreAst.LetDecl;
import de.swfdtf.parser.VJavaCoreAst.LetStmt;
import de.swfdtf.parser.VJavaCoreAst.ListLit;
import de.swfdtf.parser.VJavaCoreAst.ListPattern;
import de.swfdtf.parser.VJavaCoreAst.LiteralPattern;
import de.swfdtf.parser.VJavaCoreAst.LocalFunStmt;
import de.swfdtf.parser.VJavaCoreAst.Match;
import de.swfdtf.parser.VJavaCoreAst.MatchArm;
import de.swfdtf.parser.VJavaCoreAst.MethodSig;
import de.swfdtf.parser.VJavaCoreAst.ModuleUnit;
import de.swfdtf.parser.VJavaCoreAst.Name;
import de.swfdtf.parser.VJavaCoreAst.NamedTypeRef;
import de.swfdtf.parser.VJavaCoreAst.NewtypeDecl;
import de.swfdtf.parser.VJavaCoreAst.NullLit;
import de.swfdtf.parser.VJavaCoreAst.NullableTypeRef;
import de.swfdtf.parser.VJavaCoreAst.Param;
import de.swfdtf.parser.VJavaCoreAst.Pattern;
import de.swfdtf.parser.VJavaCoreAst.Pos;
import de.swfdtf.parser.VJavaCoreAst.RecordDecl;
import de.swfdtf.parser.VJavaCoreAst.RecordKind;
import de.swfdtf.parser.VJavaCoreAst.ReturnStmt;
import de.swfdtf.parser.VJavaCoreAst.SafeFieldAccess;
import de.swfdtf.parser.VJavaCoreAst.SelectArm;
import de.swfdtf.parser.VJavaCoreAst.SelectKind;
import de.swfdtf.parser.VJavaCoreAst.SelectStmt;
import de.swfdtf.parser.VJavaCoreAst.Stmt;
import de.swfdtf.parser.VJavaCoreAst.StringLit;
import de.swfdtf.parser.VJavaCoreAst.TaskScopeStmt;
import de.swfdtf.parser.VJavaCoreAst.TraitDecl;
import de.swfdtf.parser.VJavaCoreAst.TupleLit;
import de.swfdtf.parser.VJavaCoreAst.TuplePattern;
import de.swfdtf.parser.VJavaCoreAst.TupleTypeRef;
import de.swfdtf.parser.VJavaCoreAst.TypeAliasDecl;
import de.swfdtf.parser.VJavaCoreAst.TypeParam;
import de.swfdtf.parser.VJavaCoreAst.TypePattern;
import de.swfdtf.parser.VJavaCoreAst.TypeRef;
import de.swfdtf.parser.VJavaCoreAst.Unary;
import de.swfdtf.parser.VJavaCoreAst.UnionTypeRef;
import de.swfdtf.parser.VJavaCoreAst.UnitLit;
import de.swfdtf.parser.VJavaCoreAst.Variance;
import de.swfdtf.parser.VJavaCoreAst.VariantDecl;
import de.swfdtf.parser.VJavaCoreAst.WhileStmt;
import de.swfdtf.parser.VJavaCoreAst.WildcardPattern;
import de.swfdtf.parser.VJavaLexer.Token;
import de.swfdtf.parser.VJavaLexer.TokenType;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Parser der getypten vJava-Kernsprache ({@code #1022}–{@code #1026}).
 *
 * <p>Baut auf {@link VJavaLexer} auf: Zeilen, Einrückung ({@code INDENT}/{@code DEDENT}) und Kommentare kommen
 * unverändert aus der bestehenden Pipeline; jede logische Zeile wird anschließend mit einem kleinen
 * Ausdrucks-Tokenizer zerlegt. Blöcke entstehen wie in VN-Skripten durch Einrückung nach einem {@code :}.</p>
 */
public final class VJavaCoreParser {

    /** Schlüsselwörter, mit denen eine Kerndeklaration auf Top-Level-Ebene einer {@code .vjava}-Datei beginnt. */
    public static final Set<String> TOP_LEVEL_KEYWORDS = Set.of(
            "module", "import", "from", "export", "pub", "def", "async", "record", "struct", "enum", "sealed",
            "let", "var", "trait", "impl", "typealias", "newtype", "fn");

    /** Erlaubte Annotationen vor einer {@code def} (ohne {@code @}). */
    public static final Set<String> ANNOTATIONS = Set.of("tailrec", "inline", "pure", "serializable",
            "deprecated");

    /**
     * Prüft, ob ein Schlüsselwort eine bekannte Annotation ({@code @tailrec}, {@code @inline},
     * {@code @pure}) einleitet.
     *
     * @param keyword erstes Wort einer Zeile
     * @return {@code true} bei {@code @name} mit bekanntem Namen
     */
    public static boolean isAnnotationKeyword(String keyword) {
        int paren = keyword.indexOf('(');
        String word = paren < 0 ? keyword : keyword.substring(0, paren);
        return word.startsWith("@") && ANNOTATIONS.contains(word.substring(1));
    }

    /** Zeile, die nur aus einer Annotation (ggf. mit Text) besteht. */
    static boolean isAnnotationOnly(String line) {
        return line.matches("@[A-Za-z_]+(\\s*\\(\\s*\"(?:[^\"\\\\]|\\\\.)*\"\\s*\\))?");
    }

    private static final Set<String> DECL_KEYWORDS = Set.of(
            "def", "fn", "async", "record", "struct", "enum", "sealed", "let", "var", "trait", "typealias", "newtype");

    private final String file;
    private final List<Token> tokens;
    private int cursor;
    private String moduleName;
    private final List<ImportDecl> imports = new ArrayList<>();
    private final List<Decl> decls = new ArrayList<>();
    /** Annotationen einer alleinstehenden {@code @name}-Zeile, die auf die nächste {@code def} wirken. */
    private List<String> pendingAnnotations = List.of();

    private VJavaCoreParser(String file, List<Token> tokens) {
        this.file = file;
        this.tokens = tokens;
    }

    /**
     * Parst eine eigenständige Kernsprach-Quelle.
     *
     * @param sourceFile Quelldatei (bestimmt den Standard-Modulnamen)
     * @param source     Quelltext
     * @return Übersetzungseinheit
     * @throws VJavaParseException bei Syntaxfehlern
     */
    public static ModuleUnit parse(String sourceFile, String source) {
        return parse(sourceFile, source, 1);
    }

    /**
     * Parst eine Kernsprach-Quelle, deren erste Zeile in der Originaldatei bei {@code firstLine} liegt.
     *
     * @param sourceFile Quelldatei
     * @param source     Quelltext
     * @param firstLine  1-basierte Zeilennummer der ersten Quellzeile
     * @return Übersetzungseinheit
     * @throws VJavaParseException bei Syntaxfehlern
     */
    public static ModuleUnit parse(String sourceFile, String source, int firstLine) {
        VJavaCoreParser parser = parseRaw(sourceFile, source, firstLine);
        String name = parser.moduleName != null ? parser.moduleName : defaultModuleName(sourceFile);
        return VJavaLowering.lower(new ModuleUnit(name, sourceFile, parser.imports, parser.decls));
    }

    /**
     * Fasst alle Kerndeklarationen einer geparsten {@code .vjava}-Datei zu einer Moduleinheit zusammen.
     *
     * @param scriptFile geparste Skriptdatei
     * @return Moduleinheit (ggf. ohne Deklarationen)
     * @throws VJavaParseException bei Syntaxfehlern
     */
    public static ModuleUnit parseScriptFile(VJavaAst.ScriptFileAst scriptFile) {
        String sf = scriptFile.filePath().toString().replace('\\', '/');
        String name = null;
        List<ImportDecl> allImports = new ArrayList<>();
        List<Decl> allDecls = new ArrayList<>();
        for (VJavaAst.CoreDeclaration cd : scriptFile.coreDeclarations()) {
            if (VJavaPhysicsDslParser.BODY_KEYWORD.equals(cd.keyword())) {
                continue; // Physik-Deklaration (#3644), gehört nicht zur Kernsprache
            }
            if (VJavaTilemapDslParser.TILEMAP_KEYWORD.equals(cd.keyword())) {
                continue; // Tilemap-Deklaration (#3833), gehört nicht zur Kernsprache
            }
            if ("behavior".equals(cd.keyword())) {
                continue; // Behavior-Tree (#4428), übersetzt in de.swfdtf.ai
            }
            VJavaCoreParser parser = parseRaw(cd.sourceFile(), cd.source(), cd.lineNumber());
            if (parser.moduleName != null) {
                if (name != null && !name.equals(parser.moduleName)) {
                    throw new VJavaParseException(cd.sourceFile(), cd.lineNumber(),
                            "Mehrere 'module'-Deklarationen in einer Datei: " + name + ", " + parser.moduleName);
                }
                name = parser.moduleName;
            }
            allImports.addAll(parser.imports);
            allDecls.addAll(parser.decls);
        }
        return VJavaLowering.lower(
                new ModuleUnit(name != null ? name : defaultModuleName(sf), sf, allImports, allDecls));
    }

    /**
     * Leitet den Standard-Modulnamen aus dem Dateinamen ab ({@code scripts/combat.vjava → combat}).
     *
     * @param sourceFile Quelldatei
     * @return Modulname
     */
    public static String defaultModuleName(String sourceFile) {
        String s = sourceFile.replace('\\', '/');
        int slash = s.lastIndexOf('/');
        if (slash >= 0) {
            s = s.substring(slash + 1);
        }
        int dot = s.indexOf('.');
        if (dot > 0) {
            s = s.substring(0, dot);
        }
        return s.isEmpty() ? "main" : s;
    }

    private static VJavaCoreParser parseRaw(String sourceFile, String source, int firstLine) {
        String padded = "\n".repeat(Math.max(0, firstLine - 1)) + VJavaHeredoc.expand(source, sourceFile, firstLine);
        VJavaCoreParser parser = new VJavaCoreParser(sourceFile, VJavaLexer.tokenize(padded, sourceFile));
        parser.parseTopLevel();
        return parser;
    }

    // ---- Top-Level ----

    private void parseTopLevel() {
        while (!atEnd()) {
            Token t = next();
            if (t.type() != TokenType.LINE) {
                throw err(t, "Unerwartetes Token auf Top-Level: " + t.type());
            }
            Lx lx = lex(t);
            parseTopLine(t, lx);
        }
    }

    private void parseTopLine(Token t, Lx lx) {
        boolean exported = false;
        List<String> annotations = new ArrayList<>(pendingAnnotations);
        pendingAnnotations = List.of();
        while (lx.peekText().startsWith("@")) {
            Tk at = lx.next();
            String name = at.text.substring(1);
            if (!ANNOTATIONS.contains(name)) {
                throw lx.err("Unbekannte Annotation '@" + name + "' (erlaubt: " + new java.util.TreeSet<>(ANNOTATIONS)
                        + ")");
            }
            if (name.equals("deprecated") && lx.accept("(")) {
                Tk hint = lx.next();
                if (hint.kind != Kind.STR) {
                    throw lx.err("'@deprecated' erwartet einen String");
                }
                lx.expect(")");
                annotations.add("deprecated:" + hint.text);
            } else {
                annotations.add(name);
            }
        }
        if (lx.atEnd()) {
            pendingAnnotations = annotations;
            return;
        }
        String kw = lx.peekText();
        if (!annotations.isEmpty() && !kw.equals("def") && !kw.equals("fn") && !kw.equals("async") && !kw.equals("pub")
                && !kw.equals("export")) {
            throw lx.err("Annotationen sind nur vor 'def' erlaubt");
        }
        if (kw.equals("pub")) {
            lx.next();
            exported = true;
            kw = lx.peekText();
            if (kw.equals("use")) {
                parseReExport(lx);
                return;
            }
            if (!DECL_KEYWORDS.contains(kw)) {
                throw lx.err("'pub' erwartet eine Deklaration");
            }
        } else if (kw.equals("export")) {
            lx.next();
            if (DECL_KEYWORDS.contains(lx.peekText())) {
                exported = true;
                kw = lx.peekText();
            } else {
                Pos p = lx.pos();
                List<String> names = new ArrayList<>();
                do {
                    names.add(lx.ident());
                } while (lx.accept(","));
                lx.expectEnd();
                decls.add(new ExportDecl(names, p));
                return;
            }
        }
        Pos pos = lx.pos();
        switch (kw) {
            case "module" -> {
                lx.next();
                if (moduleName != null) {
                    throw lx.err("Doppelte 'module'-Deklaration");
                }
                moduleName = qualifiedName(lx);
                lx.expectEnd();
            }
            case "import" -> {
                lx.next();
                String module = qualifiedName(lx);
                String alias = module.substring(module.lastIndexOf('.') + 1);
                if (lx.acceptWord("as")) {
                    alias = lx.ident();
                }
                lx.expectEnd();
                imports.add(new ImportDecl(module, alias, List.of(), pos));
            }
            case "from" -> {
                lx.next();
                String module = qualifiedName(lx);
                lx.expectWord("import");
                List<ImportItem> items = new ArrayList<>();
                do {
                    String n = lx.ident();
                    String alias = lx.acceptWord("as") ? lx.ident() : n;
                    items.add(new ImportItem(n, alias));
                } while (lx.accept(","));
                lx.expectEnd();
                imports.add(new ImportDecl(module, null, items, pos));
            }
            case "trait" -> decls.add(parseTrait(lx, exported, pos));
            case "impl" -> decls.add(parseImpl(lx, pos));
            case "def", "fn", "async" -> decls.add(parseFunction(lx, exported, pos, annotations));
            case "typealias" -> decls.add(parseTypeAlias(lx, exported, pos));
            case "newtype" -> {
                lx.next();
                String name = lx.ident();
                lx.expect("=");
                TypeRef underlying = parseType(lx);
                lx.expectEnd();
                decls.add(new NewtypeDecl(name, underlying, exported, pos));
            }
            case "record", "struct" -> parseRecord(lx, exported, pos);
            case "enum", "sealed" -> decls.add(parseEnum(lx, exported, pos));
            case "let", "var" -> {
                boolean mutable = lx.next().text.equals("var");
                String name = lx.ident();
                TypeRef type = lx.accept(":") ? parseType(lx) : null;
                lx.expect("=");
                Expr value = parseExpr(lx);
                lx.expectEnd();
                decls.add(new LetDecl(name, type, value, mutable, exported, pos));
            }
            default -> throw lx.err("Unbekannte Kerndeklaration: '" + t.text() + "'");
        }
    }

    private TypeAliasDecl parseTypeAlias(Lx lx, boolean exported, Pos pos) {
        lx.next();
        String name = lx.ident();
        List<String> params = new ArrayList<>();
        if (lx.accept("[")) {
            do {
                params.add(lx.ident());
            } while (lx.accept(","));
            lx.expect("]");
        }
        lx.expect("=");
        TypeRef target = parseType(lx);
        lx.expectEnd();
        return new TypeAliasDecl(name, params, target, exported, pos);
    }

    private FunctionDecl parseFunction(Lx lx, boolean exported, Pos pos, List<String> annotations) {
        boolean async = false;
        if (lx.acceptWord("async")) {
            async = true;
        }
        if (!lx.acceptWord("fn")) {
            lx.expectWord("def");
        }
        String name = lx.ident();
        if (lx.accept(".")) {
            name = name + "." + lx.ident();
        }
        List<TypeParam> typeParamDecls = parseTypeParams(lx);
        List<String> typeParams = typeParamNames(typeParamDecls);
        lx.expect("(");
        List<Param> params = new ArrayList<>();
        if (!lx.accept(")")) {
            do {
                params.add(parseParam(lx));
            } while (lx.accept(","));
            lx.expect(")");
        }
        TypeRef ret = lx.accept("->") ? parseType(lx) : null;
        List<String> allAnnotations = new ArrayList<>(annotations);
        while (lx.accept("!")) {
            allAnnotations.add("effect:" + lx.ident());
        }
        List<Stmt> body;
        if (lx.accept("=")) {
            Pos ep = lx.pos();
            Expr e = parseExpr(lx);
            lx.expectEnd();
            body = List.of(new ReturnStmt(e, ep));
        } else {
            lx.expect(":");
            lx.expectEnd();
            body = parseBlock(lx.line);
        }
        return new FunctionDecl(name, typeParams, params, ret, async, exported, body, pos, typeParamDecls,
                allAnnotations);
    }

    /** {@code pub use a.b::Symbol as Alias}: Import plus Re-Export ({@code #1069}). */
    private void parseReExport(Lx lx) {
        Pos pos = lx.pos();
        lx.expectWord("use");
        String module = qualifiedName(lx);
        lx.expect(":");
        lx.expect(":");
        String name = lx.ident();
        String alias = lx.acceptWord("as") ? lx.ident() : name;
        lx.expectEnd();
        imports.add(new ImportDecl(module, null, List.of(new ImportItem(name, alias)), pos));
        decls.add(new ExportDecl(List.of(alias), pos));
    }

    private void parseRecord(Lx lx, boolean exported, Pos pos) {
        RecordKind kind = lx.next().text.equals("struct") ? RecordKind.STRUCT : RecordKind.RECORD;
        String name = lx.ident();
        List<TypeParam> typeParamDecls = parseTypeParams(lx);
        lx.expect("(");
        List<FieldDecl> fields = parseFields(lx);
        Pos invariantPos = lx.pos();
        Expr invariant = lx.acceptWord("invariant") ? parseExpr(lx) : null;
        lx.expectEnd();
        decls.add(new RecordDecl(name, typeParamNames(typeParamDecls), fields, kind, exported, pos, typeParamDecls));
        if (invariant != null) {
            // synthetischer Konstruktor Name.checked (#1071); die Absenkung leitet Aufrufe dorthin um
            List<Param> params = fields.stream().map(f -> new Param(f.name(), f.type(), f.pos())).toList();
            List<Expr> args = fields.stream().<Expr>map(f -> new Name(f.name(), f.pos())).toList();
            List<Stmt> body = List.of(contract(invariant, "invariant", invariantPos),
                    new ReturnStmt(new Call(new Name(name, pos), args, pos), pos));
            decls.add(new FunctionDecl(name + VJavaLowering.CHECKED, typeParamNames(typeParamDecls), params, null,
                    false, exported, body, pos, typeParamDecls));
        }
    }

    private static Stmt contract(Expr condition, String kind, Pos pos) {
        return new ExprStmt(new Call(new Name(VJavaContracts.CONTRACT, pos), List.of(condition,
                new StringLit(kind, pos), new StringLit(pos.sourceFile(), pos), new IntLit(pos.line(), pos)), pos),
                pos);
    }

    private EnumDecl parseEnum(Lx lx, boolean exported, Pos pos) {
        boolean sealed = lx.acceptWord("sealed");
        lx.expectWord("enum");
        String name = lx.ident();
        List<TypeParam> typeParamDecls = parseTypeParams(lx);
        lx.expect(":");
        lx.expectEnd();
        List<VariantDecl> variants = new ArrayList<>();
        expectIndent(lx.line);
        while (!atEnd() && peekType() != TokenType.DEDENT) {
            Token vt = next();
            if (vt.type() != TokenType.LINE) {
                throw err(vt, "Enum-Variante erwartet");
            }
            Lx vl = lex(vt);
            do {
                Pos vp = vl.pos();
                String vn = vl.ident();
                List<FieldDecl> fields = vl.accept("(") ? parseFields(vl) : List.of();
                variants.add(new VariantDecl(vn, fields, vp));
            } while (vl.accept(","));
            vl.expectEnd();
        }
        expectDedent(lx.line);
        if (variants.isEmpty()) {
            throw err(lx.line, "Enum '" + name + "' benötigt mindestens eine Variante");
        }
        return new EnumDecl(name, typeParamNames(typeParamDecls), variants, sealed, exported, pos, typeParamDecls);
    }

    private List<FieldDecl> parseFields(Lx lx) {
        List<FieldDecl> fields = new ArrayList<>();
        if (lx.accept(")")) {
            return fields;
        }
        do {
            Pos p = lx.pos();
            String n = lx.ident();
            lx.expect(":");
            fields.add(new FieldDecl(n, parseType(lx), p));
        } while (lx.accept(","));
        lx.expect(")");
        return fields;
    }

    /** Typparameter in {@code [T: A + B]} oder {@code <T: A + B>}, optional mit Varianz {@code +T}/{@code -T}. */
    private List<TypeParam> parseTypeParams(Lx lx) {
        List<TypeParam> params = new ArrayList<>();
        String close = lx.accept("[") ? "]" : lx.accept("<") ? ">" : null;
        if (close != null) {
            do {
                Pos tp = lx.pos();
                Variance variance = Variance.INVARIANT;
                if (lx.accept("+")) {
                    variance = Variance.COVARIANT;
                } else if (lx.accept("-")) {
                    variance = Variance.CONTRAVARIANT;
                }
                String name = lx.ident();
                List<String> bounds = new ArrayList<>();
                if (lx.accept(":")) {
                    do {
                        bounds.add(lx.ident());
                    } while (lx.accept("+"));
                }
                params.add(new TypeParam(name, bounds, variance, tp));
            } while (lx.accept(","));
            lx.expect(close);
        }
        return params;
    }

    private static List<String> typeParamNames(List<TypeParam> decls) {
        List<String> names = new ArrayList<>();
        for (TypeParam d : decls) {
            names.add(d.name());
        }
        return names;
    }

    /**
     * {@code trait Name:} mit eingerückten Zeilen {@code def name(params) -> R} (Pflichtmethode) oder mit Rumpf
     * (Default-Methode).
     */
    private TraitDecl parseTrait(Lx lx, boolean exported, Pos pos) {
        lx.expectWord("trait");
        String name = lx.ident();
        lx.expect(":");
        lx.expectEnd();
        return new TraitDecl(name, parseMethodSigs(lx.line), exported, pos);
    }

    /** {@code impl Trait for Typ:} mit eingerückten Signaturzeilen. */
    private ImplDecl parseImpl(Lx lx, Pos pos) {
        lx.expectWord("impl");
        String trait = lx.ident();
        lx.expectWord("for");
        TypeRef target = parseType(lx);
        lx.expect(":");
        lx.expectEnd();
        return new ImplDecl(trait, target, parseMethodSigs(lx.line), pos);
    }

    private List<MethodSig> parseMethodSigs(Token header) {
        expectIndent(header);
        List<MethodSig> sigs = new ArrayList<>();
        while (!atEnd() && peekType() != TokenType.DEDENT) {
            Token t = next();
            if (t.type() != TokenType.LINE) {
                throw err(t, "Methodensignatur erwartet");
            }
            Lx ml = lex(t);
            Pos mp = ml.pos();
            ml.expectWord("def");
            String mn = ml.ident();
            ml.expect("(");
            List<Param> params = new ArrayList<>();
            if (!ml.accept(")")) {
                do {
                    params.add(parseParam(ml));
                } while (ml.accept(","));
                ml.expect(")");
            }
            TypeRef ret = ml.accept("->") ? parseType(ml) : null;
            List<Stmt> body = null;
            if (ml.accept("=")) {
                Pos ep = ml.pos();
                Expr e = parseExpr(ml);
                ml.expectEnd();
                body = List.of(new ReturnStmt(e, ep));
            } else if (ml.accept(":")) {
                ml.expectEnd();
                body = parseBlock(t);
            } else {
                ml.expectEnd();
            }
            sigs.add(new MethodSig(mn, params, ret, mp, body));
        }
        expectDedent(header);
        return sigs;
    }

    private Param parseParam(Lx lx) {
        Pos p = lx.pos();
        String n = lx.ident();
        TypeRef type = lx.accept(":") ? parseType(lx) : null;
        return new Param(n, type, p);
    }

    private String qualifiedName(Lx lx) {
        StringBuilder sb = new StringBuilder(lx.ident());
        while (lx.accept(".")) {
            sb.append('.').append(lx.ident());
        }
        return sb.toString();
    }

    /** Typ inklusive flacher Union {@code A | B}. */
    private TypeRef parseType(Lx lx) {
        Pos p = lx.pos();
        TypeRef first = parseTypeAtom(lx);
        if (!lx.peekIs("|")) {
            return first;
        }
        List<TypeRef> members = new ArrayList<>(List.of(first));
        while (lx.accept("|")) {
            members.add(parseTypeAtom(lx));
        }
        return new UnionTypeRef(members, p);
    }

    private TypeRef parseTypeAtom(Lx lx) {
        Pos p = lx.pos();
        if (lx.accept("(")) {
            List<TypeRef> params = new ArrayList<>();
            if (!lx.accept(")")) {
                do {
                    params.add(parseType(lx));
                } while (lx.accept(","));
                lx.expect(")");
            }
            if (lx.accept("->")) {
                return new FunctionTypeRef(params, parseType(lx), p);
            }
            if (params.size() == 1) {
                return nullableSuffix(lx, params.get(0));
            }
            if (params.isEmpty()) {
                throw lx.err("'->' nach leerer Parameterliste erwartet");
            }
            return nullableSuffix(lx, new TupleTypeRef(params, p));
        }
        String first = lx.ident();
        String qualifier = null;
        String name = first;
        if (lx.accept(".")) {
            qualifier = first;
            name = lx.ident();
        }
        List<TypeRef> args = new ArrayList<>();
        if (qualifier == null && name.equals("Int") && lx.peekIs("<")) {
            // Refinement Int<lo..hi> / Int<lo..=hi> (#1114); die Absenkung wertet den Namen aus
            lx.next();
            String lo = bound(lx);
            lx.expect(".");
            lx.expect(".");
            String inclusive = lx.accept("=") ? "=" : "";
            String hi = bound(lx);
            lx.expect(">");
            return nullableSuffix(lx, new NamedTypeRef(null, "Int<" + lo + ".." + inclusive + hi + ">", List.of(), p));
        }
        if (lx.accept("[")) {
            do {
                args.add(parseType(lx));
            } while (lx.accept(","));
            lx.expect("]");
        } else if (lx.accept("<")) {
            do {
                args.add(parseType(lx));
            } while (lx.accept(","));
            lx.expect(">");
        }
        return nullableSuffix(lx, new NamedTypeRef(qualifier, name, args, p));
    }

    private String bound(Lx lx) {
        String sign = lx.accept("-") ? "-" : "";
        Tk t = lx.next();
        if (t.kind != Kind.INT) {
            throw lx.err("Ganzzahlige Bereichsgrenze erwartet");
        }
        return sign + t.text;
    }

    /** Hängt {@code ?}-Suffixe an; {@code def f() -> Int?:} wird als {@code ?} plus {@code :} gelesen. */
    private TypeRef nullableSuffix(Lx lx, TypeRef base) {
        TypeRef t = base;
        while (true) {
            Pos qp = lx.pos();
            if (lx.accept("?")) {
                t = new NullableTypeRef(t, qp);
            } else if (lx.peekIs("?:")) {
                lx.splitElvis();
                t = new NullableTypeRef(t, qp);
            } else {
                return t;
            }
        }
    }

    // ---- Statements ----

    private List<Stmt> parseBlock(Token header) {
        expectIndent(header);
        List<Stmt> body = new ArrayList<>();
        while (!atEnd() && peekType() != TokenType.DEDENT) {
            Token t = next();
            if (t.type() != TokenType.LINE) {
                throw err(t, "Anweisung erwartet, gefunden: " + t.type());
            }
            parseStmt(t, body);
        }
        expectDedent(header);
        return body;
    }

    private void parseStmt(Token t, List<Stmt> out) {
        Lx lx = lex(t);
        Pos pos = lx.pos();
        String kw = lx.peekText();
        switch (kw) {
            case "pass" -> {
                lx.next();
                lx.expectEnd();
            }
            case "let", "var" -> {
                boolean mutable = lx.next().text.equals("var");
                String name = lx.ident();
                TypeRef type = lx.accept(":") ? parseType(lx) : null;
                lx.expect("=");
                Expr value = parseExpr(lx);
                lx.expectEnd();
                out.add(new LetStmt(name, type, value, mutable, pos));
            }
            case "return" -> {
                lx.next();
                Expr value = lx.atEnd() ? null : parseExpr(lx);
                lx.expectEnd();
                out.add(new ReturnStmt(value, pos));
            }
            case "if" -> out.add(parseIf(lx, t, pos));
            case "requires", "ensures" -> {
                Tk after = lx.peekAt(1);
                if (after.kind == Kind.EOL || after.text.equals("=") || after.text.equals(".")) {
                    parseExprOrAssign(lx, pos, out);
                } else {
                    lx.next();
                    Expr condition = parseExpr(lx);
                    lx.expectEnd();
                    out.add(contract(condition, kw, pos));
                }
            }
            case "def" -> {
                FunctionDecl fd = parseFunction(lx, false, pos, List.of());
                if (fd.async()) {
                    throw lx.err("Lokale Funktionen dürfen nicht 'async' sein");
                }
                out.add(new LocalFunStmt(fd, pos));
            }
            case "select" -> {
                if (lx.peekAt(1).text.equals(":") && lx.peekAt(2).kind == Kind.EOL) {
                    lx.next();
                    lx.next();
                    out.add(parseSelect(t, pos));
                } else {
                    parseExprOrAssign(lx, pos, out);
                }
            }
            case "task_scope" -> {
                if (lx.peekAt(1).kind == Kind.ID && lx.peekAt(2).text.equals(":")) {
                    lx.next();
                    String name = lx.ident();
                    lx.expect(":");
                    lx.expectEnd();
                    out.add(new TaskScopeStmt(name, parseBlock(t), pos));
                } else {
                    parseExprOrAssign(lx, pos, out);
                }
            }
            case "while" -> {
                lx.next();
                Expr cond = parseExpr(lx);
                lx.expect(":");
                lx.expectEnd();
                out.add(new WhileStmt(cond, parseBlock(t), pos));
            }
            case "elif", "else" -> throw lx.err("'" + kw + "' ohne vorangehendes 'if'");
            default -> parseExprOrAssign(lx, pos, out);
        }
    }

    private void parseExprOrAssign(Lx lx, Pos pos, List<Stmt> out) {
        Expr e = parseExpr(lx);
        if (lx.accept("=")) {
            Expr value = parseExpr(lx);
            lx.expectEnd();
            if (e instanceof Name n) {
                out.add(new AssignStmt(n.name(), value, pos));
            } else if (e instanceof FieldAccess fa) {
                out.add(new FieldAssignStmt(fa.target(), fa.field(), value, pos));
            } else {
                throw lx.err("Ungültiges Zuweisungsziel");
            }
        } else {
            lx.expectEnd();
            out.add(new ExprStmt(e, pos));
        }
    }

    /** Zweige eines {@code select:}: {@code recv(ch) [as v]:}, {@code send(ch, wert):} und optional {@code else:}. */
    private SelectStmt parseSelect(Token header, Pos pos) {
        expectIndent(header);
        List<SelectArm> arms = new ArrayList<>();
        List<Stmt> elseBody = null;
        while (!atEnd() && peekType() != TokenType.DEDENT) {
            Token t = next();
            if (t.type() != TokenType.LINE) {
                throw err(t, "select-Zweig erwartet");
            }
            Lx al = lex(t);
            Pos ap = al.pos();
            String head = al.ident();
            if (head.equals("else") && al.peekIs(":")) {
                if (elseBody != null) {
                    throw al.err("Doppelter 'else'-Zweig im select");
                }
                al.expect(":");
                al.expectEnd();
                elseBody = parseBlock(t);
            } else if (head.equals("recv") || head.equals("send")) {
                al.expect("(");
                Expr channel = parseExpr(al);
                Expr value = null;
                String bind = null;
                if (head.equals("send")) {
                    al.expect(",");
                    value = parseExpr(al);
                }
                al.expect(")");
                if (head.equals("recv") && al.acceptWord("as")) {
                    bind = al.ident();
                }
                al.expect(":");
                al.expectEnd();
                arms.add(new SelectArm(head.equals("recv") ? SelectKind.RECV : SelectKind.SEND, channel, value, bind,
                        parseBlock(t), ap));
            } else {
                throw al.err("select-Zweig 'recv(ch) as v:', 'send(ch, wert):' oder 'else:' erwartet");
            }
        }
        expectDedent(header);
        if (arms.isEmpty() && elseBody == null) {
            throw err(header, "select benötigt mindestens einen Zweig");
        }
        return new SelectStmt(arms, elseBody, pos);
    }

    private IfStmt parseIf(Lx lx, Token header, Pos pos) {
        lx.next();
        List<CondBranch> branches = new ArrayList<>();
        Expr cond = parseExpr(lx);
        lx.expect(":");
        lx.expectEnd();
        branches.add(new CondBranch(cond, parseBlock(header)));
        List<Stmt> elseBody = List.of();
        while (!atEnd() && peekType() == TokenType.LINE) {
            Token nt = tokens.get(cursor);
            String w = firstWord(nt.text());
            if (w.equals("elif")) {
                next();
                Lx el = lex(nt);
                el.next();
                Expr c = parseExpr(el);
                el.expect(":");
                el.expectEnd();
                branches.add(new CondBranch(c, parseBlock(nt)));
            } else if (w.equals("else")) {
                next();
                Lx el = lex(nt);
                el.next();
                el.expect(":");
                el.expectEnd();
                elseBody = parseBlock(nt);
                break;
            } else {
                break;
            }
        }
        return new IfStmt(branches, elseBody, pos);
    }

    // ---- Ausdrücke ----

    private Expr parseExpr(Lx lx) {
        return parseOr(lx);
    }

    private Expr parseOr(Lx lx) {
        Expr left = parseAnd(lx);
        while (lx.peekIs("||")) {
            Pos p = lx.pos();
            lx.next();
            left = new Binary("||", left, parseAnd(lx), p);
        }
        return left;
    }

    private Expr parseAnd(Lx lx) {
        Expr left = parseEquality(lx);
        while (lx.peekIs("&&")) {
            Pos p = lx.pos();
            lx.next();
            left = new Binary("&&", left, parseEquality(lx), p);
        }
        return left;
    }

    private Expr parseEquality(Lx lx) {
        Expr left = parseRelational(lx);
        while (lx.peekIs("==") || lx.peekIs("!=")) {
            Pos p = lx.pos();
            String op = lx.next().text;
            left = new Binary(op, left, parseRelational(lx), p);
        }
        return left;
    }

    private Expr parseRelational(Lx lx) {
        Expr left = parseElvis(lx);
        while (lx.peekIs("<") || lx.peekIs("<=") || lx.peekIs(">") || lx.peekIs(">=")) {
            Pos p = lx.pos();
            String op = lx.next().text;
            left = new Binary(op, left, parseElvis(lx), p);
        }
        return left;
    }

    /** Elvis {@code a ?: b} (rechtsassoziativ, zwischen Addition und Vergleich). */
    private Expr parseElvis(Lx lx) {
        Expr left = parseAdditive(lx);
        if (lx.peekIs("?:")) {
            Pos p = lx.pos();
            lx.next();
            return new Elvis(left, parseElvis(lx), p);
        }
        return left;
    }

    private Expr parseAdditive(Lx lx) {
        Expr left = parseMultiplicative(lx);
        while (lx.peekIs("+") || lx.peekIs("-")) {
            Pos p = lx.pos();
            String op = lx.next().text;
            left = new Binary(op, left, parseMultiplicative(lx), p);
        }
        return left;
    }

    private Expr parseMultiplicative(Lx lx) {
        Expr left = parseUnary(lx);
        while (lx.peekIs("*") || lx.peekIs("/") || lx.peekIs("%")) {
            Pos p = lx.pos();
            String op = lx.next().text;
            left = new Binary(op, left, parseUnary(lx), p);
        }
        return left;
    }

    private Expr parseUnary(Lx lx) {
        Pos p = lx.pos();
        if (lx.peekIs("-") || lx.peekIs("!")) {
            String op = lx.next().text;
            return new Unary(op, parseUnary(lx), p);
        }
        if (lx.peekWord("await")) {
            lx.next();
            return new Await(parseUnary(lx), p);
        }
        return parsePostfix(lx);
    }

    private Expr parsePostfix(Lx lx) {
        Expr e = parsePrimary(lx);
        while (true) {
            Pos p = lx.pos();
            if (lx.accept("(")) {
                List<Expr> args = new ArrayList<>();
                boolean saved = lx.noLambda;
                lx.noLambda = false;
                if (!lx.accept(")")) {
                    do {
                        args.add(parseExpr(lx));
                    } while (lx.accept(","));
                    lx.expect(")");
                }
                lx.noLambda = saved;
                e = new Call(e, args, p);
            } else if (lx.peekIs(".")) {
                lx.next();
                e = new FieldAccess(e, lx.ident(), p);
            } else if (lx.peekIs("?.")) {
                lx.next();
                e = new SafeFieldAccess(e, lx.ident(), p);
            } else {
                return e;
            }
        }
    }

    private Expr parsePrimary(Lx lx) {
        Pos p = lx.pos();
        Tk tk = lx.peek();
        switch (tk.kind) {
            case INT -> {
                lx.next();
                try {
                    return new IntLit(Long.parseLong(tk.text), p);
                } catch (NumberFormatException ex) {
                    throw lx.err("Ganzzahl außerhalb des Int-Bereichs: " + tk.text);
                }
            }
            case FLOAT -> {
                lx.next();
                return new FloatLit(Double.parseDouble(tk.text), p);
            }
            case STR -> {
                lx.next();
                return new StringLit(tk.text, p);
            }
            case ID -> {
                if (tk.text.startsWith("@")) {
                    throw lx.err("Annotation '" + tk.text + "' ist hier nicht erlaubt");
                }
                return parseIdentifierPrimary(lx, tk, p);
            }
            case SYM -> {
                if (tk.text.equals("(")) {
                    if (!lx.noLambda && lx.lambdaAhead()) {
                        return parseLambda(lx, p);
                    }
                    lx.next();
                    if (lx.accept(")")) {
                        return new UnitLit(p);
                    }
                    boolean saved = lx.noLambda;
                    lx.noLambda = false;
                    Expr inner = parseExpr(lx);
                    if (lx.peekIs(",")) {
                        List<Expr> items = new ArrayList<>(List.of(inner));
                        while (lx.accept(",")) {
                            items.add(parseExpr(lx));
                        }
                        lx.expect(")");
                        lx.noLambda = saved;
                        return new TupleLit(items, p);
                    }
                    lx.expect(")");
                    lx.noLambda = saved;
                    return inner;
                }
                if (tk.text.equals("[")) {
                    lx.next();
                    List<Expr> items = new ArrayList<>();
                    boolean saved = lx.noLambda;
                    lx.noLambda = false;
                    if (!lx.accept("]")) {
                        do {
                            items.add(parseExpr(lx));
                        } while (lx.accept(","));
                        lx.expect("]");
                    }
                    lx.noLambda = saved;
                    return new ListLit(items, p);
                }
                throw lx.err("Ausdruck erwartet, gefunden '" + tk.text + "'");
            }
            default -> throw lx.err("Ausdruck erwartet, Zeilenende erreicht");
        }
    }

    private Expr parseIdentifierPrimary(Lx lx, Tk tk, Pos p) {
        switch (tk.text) {
            case "true", "false" -> {
                lx.next();
                return new BoolLit(tk.text.equals("true"), p);
            }
            case "null" -> {
                lx.next();
                return new NullLit(p);
            }
            case "if" -> {
                lx.next();
                Expr c = parseExpr(lx);
                lx.expectWord("then");
                Expr a = parseExpr(lx);
                lx.expectWord("else");
                Expr b = parseExpr(lx);
                return new IfExpr(c, a, b, p);
            }
            case "match" -> {
                lx.next();
                Expr scrutinee = parseExpr(lx);
                lx.expect(":");
                lx.expectEnd();
                return new Match(scrutinee, parseMatchArms(lx.line), p);
            }
            default -> {
                if (!lx.noLambda && lx.peekAt(1).text.equals("=>") && lx.peekAt(1).kind == Kind.SYM) {
                    lx.next();
                    lx.expect("=>");
                    return new Lambda(List.of(new Param(tk.text, null, p)), parseExpr(lx), p);
                }
                lx.next();
                return new Name(tk.text, p);
            }
        }
    }

    private Lambda parseLambda(Lx lx, Pos p) {
        lx.expect("(");
        List<Param> params = new ArrayList<>();
        if (!lx.accept(")")) {
            do {
                params.add(parseParam(lx));
            } while (lx.accept(","));
            lx.expect(")");
        }
        lx.expect("=>");
        return new Lambda(params, parseExpr(lx), p);
    }

    private List<MatchArm> parseMatchArms(Token header) {
        expectIndent(header);
        List<MatchArm> arms = new ArrayList<>();
        while (!atEnd() && peekType() != TokenType.DEDENT) {
            Token t = next();
            if (t.type() != TokenType.LINE) {
                throw err(t, "match-Zweig erwartet");
            }
            Lx lx = lex(t);
            Pos p = lx.pos();
            Pattern pat = parsePattern(lx);
            Expr guard = null;
            if (lx.acceptWord("when")) {
                lx.noLambda = true;
                guard = parseExpr(lx);
                lx.noLambda = false;
            }
            lx.expect("=>");
            Expr body = parseExpr(lx);
            lx.expectEnd();
            arms.add(new MatchArm(pat, guard, body, p));
        }
        expectDedent(header);
        if (arms.isEmpty()) {
            throw err(header, "match benötigt mindestens einen Zweig");
        }
        return arms;
    }

    private Pattern parsePattern(Lx lx) {
        Pos p = lx.pos();
        Tk tk = lx.peek();
        if (tk.kind == Kind.INT || tk.kind == Kind.FLOAT || tk.kind == Kind.STR
                || tk.text.equals("true") || tk.text.equals("false") || tk.text.equals("-")) {
            return new LiteralPattern(parseUnary(lx), p);
        }
        if (lx.accept("(")) {
            List<Pattern> items = new ArrayList<>();
            do {
                items.add(parsePattern(lx));
            } while (lx.accept(","));
            lx.expect(")");
            return items.size() == 1 ? items.get(0) : new TuplePattern(items, p);
        }
        if (lx.accept("[")) {
            return parseListPattern(lx, p);
        }
        String name = lx.ident();
        if (lx.peekIs(":")) {
            lx.next();
            return new TypePattern(parseTypeAtom(lx), name.equals("_") ? null : name, p);
        }
        if (name.equals("_")) {
            return new WildcardPattern(p);
        }
        if (Character.isUpperCase(name.charAt(0))) {
            List<Pattern> args = new ArrayList<>();
            if (lx.accept("(")) {
                if (!lx.accept(")")) {
                    do {
                        args.add(parsePattern(lx));
                    } while (lx.accept(","));
                    lx.expect(")");
                }
            }
            return new CtorPattern(name, args, p);
        }
        return new BindPattern(name, p);
    }

    /** Listenmuster nach dem öffnenden {@code [}: {@code a, b}, optional gefolgt von {@code ..rest}. */
    private Pattern parseListPattern(Lx lx, Pos p) {
        List<Pattern> items = new ArrayList<>();
        boolean hasRest = false;
        String rest = null;
        if (!lx.accept("]")) {
            do {
                if (lx.peekIs(".") && lx.peekAt(1).text.equals(".")) {
                    lx.next();
                    lx.next();
                    hasRest = true;
                    if (lx.peek().kind == Kind.ID) {
                        String n = lx.ident();
                        rest = n.equals("_") ? null : n;
                    }
                    break;
                }
                items.add(parsePattern(lx));
            } while (lx.accept(","));
            lx.expect("]");
        }
        return new ListPattern(items, hasRest, rest, p);
    }

    // ---- Token-Cursor ----

    private boolean atEnd() {
        return cursor >= tokens.size() || tokens.get(cursor).type() == TokenType.EOF;
    }

    private TokenType peekType() {
        return atEnd() ? TokenType.EOF : tokens.get(cursor).type();
    }

    private Token next() {
        return tokens.get(cursor++);
    }

    private void expectIndent(Token header) {
        if (peekType() != TokenType.INDENT) {
            throw err(header, "Eingerückter Block nach '" + header.text() + "' erwartet");
        }
        cursor++;
    }

    private void expectDedent(Token header) {
        if (peekType() == TokenType.DEDENT) {
            cursor++;
        } else if (!atEnd()) {
            throw err(tokens.get(cursor), "Ende des Blocks von Zeile " + header.lineNumber() + " erwartet");
        }
    }

    private VJavaParseException err(Token t, String message) {
        return new VJavaParseException(t.sourceFile(), t.lineNumber(), message);
    }

    private static String firstWord(String text) {
        int i = 0;
        while (i < text.length() && (Character.isLetterOrDigit(text.charAt(i)) || text.charAt(i) == '_')) {
            i++;
        }
        return text.substring(0, i);
    }

    // ---- Zeilen-Tokenizer ----

    private enum Kind { ID, INT, FLOAT, STR, SYM, EOL }

    private record Tk(Kind kind, String text, int column) {
    }

    private static final String[] TWO_CHAR_SYMBOLS = {"=>", "->", "==", "!=", "<=", ">=", "&&", "||", "?.", "?:"};
    private static final String ONE_CHAR_SYMBOLS = "+-*/%<>=()[],:.!?|";

    private Lx lex(Token line) {
        String text = line.text();
        List<Tk> out = new ArrayList<>();
        int base = line.indentColumns() + 1;
        int i = 0;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (Character.isWhitespace(c)) {
                i++;
                continue;
            }
            int start = i;
            if (c == 'r' && i + 1 < text.length() && text.charAt(i + 1) == '"') {
                i = regexLiteral(line, i, base, out);
            } else if (Character.isLetter(c) || c == '_' || (c == '$' && i + 1 < text.length()
                    && Character.isLetter(text.charAt(i + 1))) || (c == '@' && i + 1 < text.length()
                    && Character.isLetter(text.charAt(i + 1)))) {
                i++;
                while (i < text.length() && (Character.isLetterOrDigit(text.charAt(i)) || text.charAt(i) == '_')) {
                    i++;
                }
                out.add(new Tk(Kind.ID, text.substring(start, i), base + start));
            } else if (Character.isDigit(c)) {
                boolean isFloat = false;
                while (i < text.length() && Character.isDigit(text.charAt(i))) {
                    i++;
                }
                if (i + 1 < text.length() && text.charAt(i) == '.' && Character.isDigit(text.charAt(i + 1))) {
                    isFloat = true;
                    i++;
                    while (i < text.length() && Character.isDigit(text.charAt(i))) {
                        i++;
                    }
                }
                if (i < text.length() && (text.charAt(i) == 'e' || text.charAt(i) == 'E')) {
                    int j = i + 1;
                    if (j < text.length() && (text.charAt(j) == '+' || text.charAt(j) == '-')) {
                        j++;
                    }
                    if (j < text.length() && Character.isDigit(text.charAt(j))) {
                        isFloat = true;
                        i = j;
                        while (i < text.length() && Character.isDigit(text.charAt(i))) {
                            i++;
                        }
                    }
                }
                out.add(new Tk(isFloat ? Kind.FLOAT : Kind.INT, text.substring(start, i), base + start));
            } else if (c == '"') {
                StringBuilder sb = new StringBuilder();
                i++;
                boolean closed = false;
                while (i < text.length()) {
                    char d = text.charAt(i++);
                    if (d == '"') {
                        closed = true;
                        break;
                    }
                    if (d == '\\' && i < text.length()) {
                        char e = text.charAt(i++);
                        sb.append(switch (e) {
                            case 'n' -> '\n';
                            case 't' -> '\t';
                            default -> e;
                        });
                    } else {
                        sb.append(d);
                    }
                }
                if (!closed) {
                    throw new VJavaParseException(line.sourceFile(), line.lineNumber(),
                            "Nicht geschlossenes String-Literal (Spalte " + (base + start) + ")");
                }
                out.add(new Tk(Kind.STR, sb.toString(), base + start));
            } else {
                String sym = null;
                for (String two : TWO_CHAR_SYMBOLS) {
                    if (text.startsWith(two, i)) {
                        sym = two;
                        break;
                    }
                }
                if (sym == null && ONE_CHAR_SYMBOLS.indexOf(c) >= 0) {
                    sym = String.valueOf(c);
                }
                if (sym == null) {
                    throw new VJavaParseException(line.sourceFile(), line.lineNumber(),
                            "Unerwartetes Zeichen '" + c + "' (Spalte " + (base + start) + ")");
                }
                i += sym.length();
                out.add(new Tk(Kind.SYM, sym, base + start));
            }
        }
        out.add(new Tk(Kind.EOL, "", base + text.length()));
        return new Lx(line, out);
    }

    /** {@code r"..."}: Rohstring, dessen Muster sofort geprüft wird ({@code #1073}). */
    private static int regexLiteral(Token line, int start, int base, List<Tk> out) {
        String text = line.text();
        int i = start + 2;
        while (i < text.length() && text.charAt(i) != '"') {
            i += text.charAt(i) == '\\' ? 2 : 1;
        }
        if (i >= text.length()) {
            throw new VJavaParseException(line.sourceFile(), line.lineNumber(),
                    "Nicht geschlossenes Regex-Literal (Spalte " + (base + start) + ")");
        }
        String pattern = text.substring(start + 2, i);
        try {
            java.util.regex.Pattern.compile(pattern);
        } catch (java.util.regex.PatternSyntaxException e) {
            int column = base + start + 2 + Math.max(0, Math.min(e.getIndex(), pattern.length()));
            throw new VJavaParseException(line.sourceFile(), line.lineNumber(),
                    "Ungültiger regulärer Ausdruck: " + e.getDescription() + " (Spalte " + column + ")", e);
        }
        out.add(new Tk(Kind.STR, pattern, base + start));
        return i + 1;
    }

    /** Token-Cursor über einer einzelnen logischen Zeile. */
    private final class Lx {
        private final Token line;
        private final List<Tk> toks;
        private int pos;
        /** Während eines {@code when}-Guards: {@code x => ...} und {@code (a) => ...} sind keine Lambdas. */
        boolean noLambda;

        Lx(Token line, List<Tk> toks) {
            this.line = line;
            this.toks = toks;
        }

        Tk peek() {
            return toks.get(pos);
        }

        Tk peekAt(int offset) {
            return toks.get(Math.min(pos + offset, toks.size() - 1));
        }

        String peekText() {
            return peek().text;
        }

        /** Ersetzt ein {@code ?:}-Token durch {@code :} (das {@code ?} wurde als Typ-Suffix verbraucht). */
        void splitElvis() {
            Tk t = toks.get(pos);
            toks.set(pos, new Tk(Kind.SYM, ":", t.column + 1));
        }

        boolean peekIs(String sym) {
            Tk t = peek();
            return t.kind == Kind.SYM && t.text.equals(sym);
        }

        boolean peekWord(String word) {
            Tk t = peek();
            return t.kind == Kind.ID && t.text.equals(word);
        }

        Tk next() {
            Tk t = toks.get(pos);
            if (t.kind != Kind.EOL) {
                pos++;
            }
            return t;
        }

        boolean atEnd() {
            return peek().kind == Kind.EOL;
        }

        boolean accept(String sym) {
            if (peekIs(sym)) {
                pos++;
                return true;
            }
            return false;
        }

        boolean acceptWord(String word) {
            if (peekWord(word)) {
                pos++;
                return true;
            }
            return false;
        }

        void expect(String sym) {
            if (!accept(sym)) {
                throw err("'" + sym + "' erwartet, gefunden '" + describe(peek()) + "'");
            }
        }

        void expectWord(String word) {
            if (!acceptWord(word)) {
                throw err("'" + word + "' erwartet, gefunden '" + describe(peek()) + "'");
            }
        }

        String ident() {
            Tk t = peek();
            if (t.kind != Kind.ID || t.text.startsWith("@")) {
                throw err("Bezeichner erwartet, gefunden '" + describe(t) + "'");
            }
            pos++;
            return t.text;
        }

        void expectEnd() {
            if (!atEnd()) {
                throw err("Unerwartetes '" + describe(peek()) + "' am Zeilenende");
            }
        }

        boolean lambdaAhead() {
            int depth = 0;
            for (int i = pos; i < toks.size(); i++) {
                Tk t = toks.get(i);
                if (t.kind == Kind.SYM && (t.text.equals("(") || t.text.equals("["))) {
                    depth++;
                } else if (t.kind == Kind.SYM && (t.text.equals(")") || t.text.equals("]"))) {
                    depth--;
                    if (depth == 0) {
                        Tk after = toks.get(Math.min(i + 1, toks.size() - 1));
                        return after.kind == Kind.SYM && after.text.equals("=>");
                    }
                }
            }
            return false;
        }

        Pos pos() {
            return new Pos(line.sourceFile(), line.lineNumber(), peek().column);
        }

        VJavaParseException err(String message) {
            return new VJavaParseException(line.sourceFile(), line.lineNumber(),
                    message + " (Spalte " + peek().column + ")");
        }

        private String describe(Tk t) {
            return t.kind == Kind.EOL ? "<Zeilenende>" : t.text;
        }
    }
}
