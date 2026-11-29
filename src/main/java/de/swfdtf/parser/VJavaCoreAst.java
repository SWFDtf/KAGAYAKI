package de.swfdtf.parser;

import java.util.List;

/**
 * Unveränderliches AST-Modell der getypten vJava-Kernsprache (Funktionen, Lambdas, algebraische Datentypen,
 * Module, Coroutines), die additiv neben den VN-Deklarationen in {@code .vjava}-Dateien steht
 * ({@code #1022}–{@code #1026}).
 */
public final class VJavaCoreAst {

    private VJavaCoreAst() {
    }

    /**
     * Quellposition.
     *
     * @param sourceFile Quelldatei
     * @param line       1-basierte Zeile
     * @param column     1-basierte Spalte
     */
    public record Pos(String sourceFile, int line, int column) {
    }

    // ---- Typreferenzen ----

    /** Syntaktische Typreferenz aus einer Annotation. */
    public sealed interface TypeRef permits NamedTypeRef, FunctionTypeRef {
        /**
         * Liefert die Quellposition.
         *
         * @return Position
         */
        Pos pos();
    }

    /**
     * Benannter (optional qualifizierter und parametrisierter) Typ, z. B. {@code Int} oder {@code m.Box[Int]}.
     *
     * @param qualifier Namensraum-Alias oder {@code null}
     * @param name      Typname
     * @param args      Typargumente
     * @param pos       Position
     */
    public record NamedTypeRef(String qualifier, String name, List<TypeRef> args, Pos pos) implements TypeRef {
        /**
         * Kopiert die Argumentliste.
         *
         * @param qualifier Namensraum-Alias
         * @param name      Typname
         * @param args      Typargumente
         * @param pos       Position
         */
        public NamedTypeRef {
            args = List.copyOf(args);
        }
    }

    /**
     * Funktionstyp {@code (A, B) -> C}.
     *
     * @param params Parametertypen
     * @param result Ergebnistyp
     * @param pos    Position
     */
    public record FunctionTypeRef(List<TypeRef> params, TypeRef result, Pos pos) implements TypeRef {
        /**
         * Kopiert die Parameterliste.
         *
         * @param params Parametertypen
         * @param result Ergebnistyp
         * @param pos    Position
         */
        public FunctionTypeRef {
            params = List.copyOf(params);
        }
    }

    /**
     * Funktions- oder Lambda-Parameter mit optionaler Annotation.
     *
     * @param name Parametername
     * @param type Annotation oder {@code null}
     * @param pos  Position
     */
    public record Param(String name, TypeRef type, Pos pos) {
    }

    /**
     * Feld eines Records, Structs oder einer Enum-Variante.
     *
     * @param name Feldname
     * @param type Feldtyp
     * @param pos  Position
     */
    public record FieldDecl(String name, TypeRef type, Pos pos) {
    }

    // ---- Module & Deklarationen ----

    /**
     * Einzelnes Import-Element aus {@code from m import a as b}.
     *
     * @param name  importierter Name
     * @param alias lokaler Alias (gleich {@code name}, wenn keiner angegeben)
     */
    public record ImportItem(String name, String alias) {
    }

    /**
     * Import-Deklaration: Namensraum-Import ({@code import a.b [as x]}) oder selektiver Import
     * ({@code from a.b import x, y as z}).
     *
     * @param module Modulname
     * @param alias  Namensraum-Alias (nur bei Namensraum-Import, sonst {@code null})
     * @param items  selektive Import-Elemente (leer bei Namensraum-Import)
     * @param pos    Position
     */
    public record ImportDecl(String module, String alias, List<ImportItem> items, Pos pos) {
        /**
         * Kopiert die Elementliste.
         *
         * @param module Modulname
         * @param alias  Namensraum-Alias
         * @param items  Import-Elemente
         * @param pos    Position
         */
        public ImportDecl {
            items = List.copyOf(items);
        }

        /**
         * Prüft, ob es sich um einen Namensraum-Import handelt.
         *
         * @return {@code true} bei {@code import a.b [as x]}
         */
        public boolean isNamespaceImport() {
            return items.isEmpty();
        }
    }

    /** Top-Level-Deklaration eines Moduls. */
    public sealed interface Decl permits FunctionDecl, RecordDecl, EnumDecl, LetDecl, ExportDecl {
        /**
         * Liefert die Quellposition.
         *
         * @return Position
         */
        Pos pos();
    }

    /**
     * Funktionsdeklaration {@code [pub] [async] def name[T](params) -> R:}.
     *
     * @param name       Funktionsname
     * @param typeParams explizite Typparameter
     * @param params     Parameter
     * @param returnType Rückgabeannotation oder {@code null}
     * @param async      {@code true} für {@code async def}
     * @param exported   {@code true} bei {@code pub}/{@code export}
     * @param body       Rumpf
     * @param pos        Position
     */
    public record FunctionDecl(String name, List<String> typeParams, List<Param> params, TypeRef returnType,
                               boolean async, boolean exported, List<Stmt> body, Pos pos) implements Decl {
        /**
         * Kopiert die Listen.
         *
         * @param name       Funktionsname
         * @param typeParams Typparameter
         * @param params     Parameter
         * @param returnType Rückgabeannotation
         * @param async      async-Flag
         * @param exported   Export-Flag
         * @param body       Rumpf
         * @param pos        Position
         */
        public FunctionDecl {
            typeParams = List.copyOf(typeParams);
            params = List.copyOf(params);
            body = List.copyOf(body);
        }
    }

    /** Art eines Produkttyps. */
    public enum RecordKind {
        /** Unveränderlicher Value-Record ({@code record}). */
        RECORD,
        /** Veränderlicher Struct ({@code struct}). */
        STRUCT
    }

    /**
     * Produkttyp {@code record Name[T](f: T)} bzw. {@code struct Name(f: T)}.
     *
     * @param name       Typname (zugleich Konstruktorname)
     * @param typeParams Typparameter
     * @param fields     Felder
     * @param kind       Record oder Struct
     * @param exported   Export-Flag
     * @param pos        Position
     */
    public record RecordDecl(String name, List<String> typeParams, List<FieldDecl> fields, RecordKind kind,
                             boolean exported, Pos pos) implements Decl {
        /**
         * Kopiert die Listen.
         *
         * @param name       Typname
         * @param typeParams Typparameter
         * @param fields     Felder
         * @param kind       Art
         * @param exported   Export-Flag
         * @param pos        Position
         */
        public RecordDecl {
            typeParams = List.copyOf(typeParams);
            fields = List.copyOf(fields);
        }
    }

    /**
     * Variante eines Summen-Enums, z. B. {@code Some(value: T)} oder {@code None}.
     *
     * @param name   Variantenname
     * @param fields Nutzdatenfelder
     * @param pos    Position
     */
    public record VariantDecl(String name, List<FieldDecl> fields, Pos pos) {
        /**
         * Kopiert die Felder.
         *
         * @param name   Variantenname
         * @param fields Felder
         * @param pos    Position
         */
        public VariantDecl {
            fields = List.copyOf(fields);
        }
    }

    /**
     * Parametrisiertes Summen-Enum {@code [sealed] enum Name[T]:} mit Varianten.
     *
     * @param name       Typname
     * @param typeParams Typparameter
     * @param variants   Varianten
     * @param sealed     {@code true} bei {@code sealed enum} (erzwingt erschöpfende {@code match}-Ausdrücke)
     * @param exported   Export-Flag
     * @param pos        Position
     */
    public record EnumDecl(String name, List<String> typeParams, List<VariantDecl> variants, boolean sealed,
                           boolean exported, Pos pos) implements Decl {
        /**
         * Kopiert die Listen.
         *
         * @param name       Typname
         * @param typeParams Typparameter
         * @param variants   Varianten
         * @param sealed     sealed-Flag
         * @param exported   Export-Flag
         * @param pos        Position
         */
        public EnumDecl {
            typeParams = List.copyOf(typeParams);
            variants = List.copyOf(variants);
        }
    }

    /**
     * Modulweite Konstante ({@code let}) oder Variable ({@code var}).
     *
     * @param name     Name
     * @param type     Annotation oder {@code null}
     * @param value    Initialwert
     * @param mutable  {@code true} bei {@code var}
     * @param exported Export-Flag
     * @param pos      Position
     */
    public record LetDecl(String name, TypeRef type, Expr value, boolean mutable, boolean exported, Pos pos)
            implements Decl {
    }

    /**
     * Export-Liste {@code export a, b}.
     *
     * @param names exportierte Namen
     * @param pos   Position
     */
    public record ExportDecl(List<String> names, Pos pos) implements Decl {
        /**
         * Kopiert die Namen.
         *
         * @param names Namen
         * @param pos   Position
         */
        public ExportDecl {
            names = List.copyOf(names);
        }
    }

    /**
     * Übersetzungseinheit eines Moduls.
     *
     * @param name       Modulname ({@code module a.b} oder aus dem Dateinamen abgeleitet)
     * @param sourceFile Quelldatei
     * @param imports    Importe
     * @param decls      Deklarationen
     */
    public record ModuleUnit(String name, String sourceFile, List<ImportDecl> imports, List<Decl> decls) {
        /**
         * Kopiert die Listen.
         *
         * @param name       Modulname
         * @param sourceFile Quelldatei
         * @param imports    Importe
         * @param decls      Deklarationen
         */
        public ModuleUnit {
            imports = List.copyOf(imports);
            decls = List.copyOf(decls);
        }
    }

    // ---- Statements ----

    /** Anweisung im Rumpf einer Funktion. */
    public sealed interface Stmt permits LetStmt, AssignStmt, FieldAssignStmt, ExprStmt, ReturnStmt, IfStmt,
            WhileStmt {
        /**
         * Liefert die Quellposition.
         *
         * @return Position
         */
        Pos pos();
    }

    /**
     * Lokale Bindung {@code let x[: T] = e} bzw. {@code var x = e}.
     *
     * @param name    Name
     * @param type    Annotation oder {@code null}
     * @param value   Wert
     * @param mutable {@code true} bei {@code var}
     * @param pos     Position
     */
    public record LetStmt(String name, TypeRef type, Expr value, boolean mutable, Pos pos) implements Stmt {
    }

    /**
     * Zuweisung {@code x = e}.
     *
     * @param name  Variablenname
     * @param value Wert
     * @param pos   Position
     */
    public record AssignStmt(String name, Expr value, Pos pos) implements Stmt {
    }

    /**
     * Feldzuweisung {@code s.f = e} (nur Structs).
     *
     * @param target Zielobjekt
     * @param field  Feldname
     * @param value  Wert
     * @param pos    Position
     */
    public record FieldAssignStmt(Expr target, String field, Expr value, Pos pos) implements Stmt {
    }

    /**
     * Ausdrucksanweisung.
     *
     * @param expr Ausdruck
     * @param pos  Position
     */
    public record ExprStmt(Expr expr, Pos pos) implements Stmt {
    }

    /**
     * Rückgabe {@code return [e]}.
     *
     * @param value Wert oder {@code null}
     * @param pos   Position
     */
    public record ReturnStmt(Expr value, Pos pos) implements Stmt {
    }

    /**
     * Bedingter Zweig eines {@code if}/{@code elif}.
     *
     * @param condition Bedingung
     * @param body      Rumpf
     */
    public record CondBranch(Expr condition, List<Stmt> body) {
        /**
         * Kopiert den Rumpf.
         *
         * @param condition Bedingung
         * @param body      Rumpf
         */
        public CondBranch {
            body = List.copyOf(body);
        }
    }

    /**
     * {@code if}/{@code elif}/{@code else}-Kette.
     *
     * @param branches bedingte Zweige
     * @param elseBody {@code else}-Rumpf (leer, wenn keiner)
     * @param pos      Position
     */
    public record IfStmt(List<CondBranch> branches, List<Stmt> elseBody, Pos pos) implements Stmt {
        /**
         * Kopiert die Listen.
         *
         * @param branches Zweige
         * @param elseBody else-Rumpf
         * @param pos      Position
         */
        public IfStmt {
            branches = List.copyOf(branches);
            elseBody = List.copyOf(elseBody);
        }
    }

    /**
     * Schleife {@code while c:}.
     *
     * @param condition Bedingung
     * @param body      Rumpf
     * @param pos       Position
     */
    public record WhileStmt(Expr condition, List<Stmt> body, Pos pos) implements Stmt {
        /**
         * Kopiert den Rumpf.
         *
         * @param condition Bedingung
         * @param body      Rumpf
         * @param pos       Position
         */
        public WhileStmt {
            body = List.copyOf(body);
        }
    }

    // ---- Ausdrücke ----

    /** Ausdruck der Kernsprache. */
    public sealed interface Expr permits IntLit, FloatLit, StringLit, BoolLit, UnitLit, Name, FieldAccess, Call,
            Lambda, Binary, Unary, IfExpr, Match, Await {
        /**
         * Liefert die Quellposition.
         *
         * @return Position
         */
        Pos pos();
    }

    /**
     * Ganzzahl-Literal ({@code Int}, 64 Bit).
     *
     * @param value Wert
     * @param pos   Position
     */
    public record IntLit(long value, Pos pos) implements Expr {
    }

    /**
     * Gleitkomma-Literal ({@code Float}, 64 Bit).
     *
     * @param value Wert
     * @param pos   Position
     */
    public record FloatLit(double value, Pos pos) implements Expr {
    }

    /**
     * String-Literal.
     *
     * @param value Wert
     * @param pos   Position
     */
    public record StringLit(String value, Pos pos) implements Expr {
    }

    /**
     * Boolesches Literal.
     *
     * @param value Wert
     * @param pos   Position
     */
    public record BoolLit(boolean value, Pos pos) implements Expr {
    }

    /**
     * Unit-Literal {@code ()}.
     *
     * @param pos Position
     */
    public record UnitLit(Pos pos) implements Expr {
    }

    /**
     * Bezeichner.
     *
     * @param name Name
     * @param pos  Position
     */
    public record Name(String name, Pos pos) implements Expr {
    }

    /**
     * Feldzugriff {@code e.f} bzw. qualifizierter Modulzugriff {@code alias.f}.
     *
     * @param target Ziel
     * @param field  Feld- bzw. Symbolname
     * @param pos    Position
     */
    public record FieldAccess(Expr target, String field, Pos pos) implements Expr {
    }

    /**
     * Aufruf {@code f(a, b)}.
     *
     * @param callee aufgerufener Ausdruck
     * @param args   Argumente
     * @param pos    Position
     */
    public record Call(Expr callee, List<Expr> args, Pos pos) implements Expr {
        /**
         * Kopiert die Argumente.
         *
         * @param callee Aufgerufener
         * @param args   Argumente
         * @param pos    Position
         */
        public Call {
            args = List.copyOf(args);
        }
    }

    /**
     * Lambda {@code (x, y) => e}.
     *
     * @param params Parameter
     * @param body   Rumpfausdruck
     * @param pos    Position
     */
    public record Lambda(List<Param> params, Expr body, Pos pos) implements Expr {
        /**
         * Kopiert die Parameter.
         *
         * @param params Parameter
         * @param body   Rumpf
         * @param pos    Position
         */
        public Lambda {
            params = List.copyOf(params);
        }
    }

    /**
     * Binärer Operator ({@code + - * / % == != < <= > >= && ||}).
     *
     * @param op    Operator
     * @param left  linker Operand
     * @param right rechter Operand
     * @param pos   Position
     */
    public record Binary(String op, Expr left, Expr right, Pos pos) implements Expr {
    }

    /**
     * Unärer Operator ({@code -} oder {@code !}).
     *
     * @param op      Operator
     * @param operand Operand
     * @param pos     Position
     */
    public record Unary(String op, Expr operand, Pos pos) implements Expr {
    }

    /**
     * Bedingter Ausdruck {@code if c then a else b}.
     *
     * @param condition Bedingung
     * @param then      Dann-Zweig
     * @param otherwise Sonst-Zweig
     * @param pos       Position
     */
    public record IfExpr(Expr condition, Expr then, Expr otherwise, Pos pos) implements Expr {
    }

    /**
     * Mustervergleich {@code match e:} mit eingerückten Zweigen {@code Muster => Ausdruck}.
     *
     * @param scrutinee untersuchter Wert
     * @param arms      Zweige
     * @param pos       Position
     */
    public record Match(Expr scrutinee, List<MatchArm> arms, Pos pos) implements Expr {
        /**
         * Kopiert die Zweige.
         *
         * @param scrutinee Wert
         * @param arms      Zweige
         * @param pos       Position
         */
        public Match {
            arms = List.copyOf(arms);
        }
    }

    /**
     * Suspensionspunkt {@code await e} in einer {@code async def}.
     *
     * @param operand erwarteter {@code Async[T]}-Ausdruck
     * @param pos     Position
     */
    public record Await(Expr operand, Pos pos) implements Expr {
    }

    /**
     * Zweig eines {@code match}.
     *
     * @param pattern Muster
     * @param body    Ergebnisausdruck
     * @param pos     Position
     */
    public record MatchArm(Pattern pattern, Expr body, Pos pos) {
    }

    // ---- Muster ----

    /** Muster eines {@code match}-Zweigs. */
    public sealed interface Pattern permits WildcardPattern, BindPattern, LiteralPattern, CtorPattern {
        /**
         * Liefert die Quellposition.
         *
         * @return Position
         */
        Pos pos();
    }

    /**
     * Platzhalter {@code _}.
     *
     * @param pos Position
     */
    public record WildcardPattern(Pos pos) implements Pattern {
    }

    /**
     * Bindet den Wert an einen (kleingeschriebenen) Namen.
     *
     * @param name Name
     * @param pos  Position
     */
    public record BindPattern(String name, Pos pos) implements Pattern {
    }

    /**
     * Literalmuster.
     *
     * @param literal Literal-Ausdruck
     * @param pos     Position
     */
    public record LiteralPattern(Expr literal, Pos pos) implements Pattern {
    }

    /**
     * Konstruktor-Muster {@code Some(x)}, {@code Point(x, _)} oder {@code None}.
     *
     * @param name Konstruktor- bzw. Variantenname
     * @param args Untermuster
     * @param pos  Position
     */
    public record CtorPattern(String name, List<Pattern> args, Pos pos) implements Pattern {
        /**
         * Kopiert die Untermuster.
         *
         * @param name Name
         * @param args Untermuster
         * @param pos  Position
         */
        public CtorPattern {
            args = List.copyOf(args);
        }
    }
}
