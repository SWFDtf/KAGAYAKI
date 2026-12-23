package de.swfdtf.parser;

import java.util.ArrayList;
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
    public sealed interface TypeRef permits NamedTypeRef, FunctionTypeRef, NullableTypeRef, TupleTypeRef,
            UnionTypeRef {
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
     * Optionaler Typ {@code T?} (Null-Safety, {@code #1029}).
     *
     * @param inner nicht-nullbarer Typ
     * @param pos   Position
     */
    public record NullableTypeRef(TypeRef inner, Pos pos) implements TypeRef {
    }

    /**
     * Tupeltyp {@code (A, B)} mit mindestens zwei Komponenten.
     *
     * @param items Komponententypen
     * @param pos   Position
     */
    public record TupleTypeRef(List<TypeRef> items, Pos pos) implements TypeRef {
        /**
         * Kopiert die Komponenten.
         *
         * @param items Komponententypen
         * @param pos   Position
         */
        public TupleTypeRef {
            items = List.copyOf(items);
        }
    }

    /**
     * Flacher Union-Typ {@code A | B | C} ({@code #1036}).
     *
     * @param members Mitgliedstypen (mindestens zwei)
     * @param pos     Position
     */
    public record UnionTypeRef(List<TypeRef> members, Pos pos) implements TypeRef {
        /**
         * Kopiert die Mitglieder.
         *
         * @param members Mitgliedstypen
         * @param pos     Position
         */
        public UnionTypeRef {
            members = List.copyOf(members);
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

    /** Varianzannotation eines Typparameters ({@code +T}, {@code -T}); wird erfasst, aber nicht erzwungen. */
    public enum Variance {
        /** Keine Annotation. */
        INVARIANT,
        /** {@code +T}. */
        COVARIANT,
        /** {@code -T}. */
        CONTRAVARIANT
    }

    /**
     * Typparameter mit Trait-Schranken, z. B. {@code T: Comparable + Clone}.
     *
     * @param name     Name
     * @param bounds   Namen der Trait-Schranken (konjunktiv)
     * @param variance Varianzannotation
     * @param pos      Position
     */
    public record TypeParam(String name, List<String> bounds, Variance variance, Pos pos) {
        /**
         * Kopiert die Schranken.
         *
         * @param name     Name
         * @param bounds   Schranken
         * @param variance Varianz
         * @param pos      Position
         */
        public TypeParam {
            bounds = List.copyOf(bounds);
        }
    }

    /**
     * Methode in {@code trait}- und {@code impl}-Blöcken: Signatur und optionaler Rumpf. Im {@code trait} ist eine
     * Methode ohne Rumpf <em>Pflichtmethode</em>, mit Rumpf <em>Default-Methode</em>; im {@code impl} stellt ein
     * Rumpf die Implementierung bereit ({@code #1037}). Innerhalb des Rumpfs ist {@code self} der Empfänger.
     *
     * @param name       Methodenname
     * @param params     Parameter (der Empfänger {@code self} ist implizit)
     * @param returnType Rückgabeannotation oder {@code null} (= {@code Unit})
     * @param pos        Position
     * @param body       Rumpf oder {@code null}, wenn nur eine Signatur vorliegt
     */
    public record MethodSig(String name, List<Param> params, TypeRef returnType, Pos pos, List<Stmt> body) {
        /**
         * Kopiert die Listen.
         *
         * @param name       Name
         * @param params     Parameter
         * @param returnType Rückgabetyp
         * @param pos        Position
         * @param body       Rumpf oder {@code null}
         */
        public MethodSig {
            params = List.copyOf(params);
            body = body == null ? null : List.copyOf(body);
        }

        /**
         * Kompatibilitäts-Konstruktor für reine Signaturen.
         *
         * @param name       Name
         * @param params     Parameter
         * @param returnType Rückgabetyp
         * @param pos        Position
         */
        public MethodSig(String name, List<Param> params, TypeRef returnType, Pos pos) {
            this(name, params, returnType, pos, null);
        }

        /**
         * Prüft, ob die Methode einen Rumpf besitzt.
         *
         * @return {@code true} bei Default-Methode bzw. Implementierung
         */
        public boolean hasBody() {
            return body != null;
        }
    }

    /** Top-Level-Deklaration eines Moduls. */
    public sealed interface Decl permits FunctionDecl, RecordDecl, EnumDecl, LetDecl, ExportDecl, TraitDecl,
            ImplDecl, TypeAliasDecl, NewtypeDecl {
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
     * @param typeParamDecls Typparameter mit Schranken und Varianz (parallel zu {@code typeParams})
     * @param annotations Annotationen ohne {@code @} (z. B. {@code tailrec}, {@code inline})
     */
    public record FunctionDecl(String name, List<String> typeParams, List<Param> params, TypeRef returnType,
                               boolean async, boolean exported, List<Stmt> body, Pos pos,
                               List<TypeParam> typeParamDecls, List<String> annotations) implements Decl {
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
         * @param typeParamDecls Typparameter mit Schranken
         * @param annotations Annotationen ohne {@code @} (z. B. {@code tailrec}, {@code inline})
         */
        public FunctionDecl {
            typeParams = List.copyOf(typeParams);
            params = List.copyOf(params);
            body = List.copyOf(body);
            typeParamDecls = typeParamDecls.isEmpty() ? plainParams(typeParams, pos) : List.copyOf(typeParamDecls);
            annotations = List.copyOf(annotations);
        }

        /**
         * Kompatibilitäts-Konstruktor ohne Annotationen.
         *
         * @param name       Funktionsname
         * @param typeParams Typparameter
         * @param params     Parameter
         * @param returnType Rückgabeannotation
         * @param async      async-Flag
         * @param exported   Export-Flag
         * @param body       Rumpf
         * @param pos        Position
         * @param typeParamDecls Typparameter mit Schranken
         */
        public FunctionDecl(String name, List<String> typeParams, List<Param> params, TypeRef returnType,
                            boolean async, boolean exported, List<Stmt> body, Pos pos,
                            List<TypeParam> typeParamDecls) {
            this(name, typeParams, params, returnType, async, exported, body, pos, typeParamDecls, List.of());
        }

        /**
         * Kompatibilitäts-Konstruktor ohne Schranken.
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
        public FunctionDecl(String name, List<String> typeParams, List<Param> params, TypeRef returnType,
                            boolean async, boolean exported, List<Stmt> body, Pos pos) {
            this(name, typeParams, params, returnType, async, exported, body, pos, List.of(), List.of());
        }

        /**
         * Prüft, ob die Funktion eine Annotation trägt.
         *
         * @param annotation Name ohne {@code @}
         * @return {@code true}, wenn vorhanden
         */
        public boolean hasAnnotation(String annotation) {
            return annotations.contains(annotation);
        }
    }

    private static List<TypeParam> plainParams(List<String> names, Pos pos) {
        List<TypeParam> out = new ArrayList<>();
        for (String n : names) {
            out.add(new TypeParam(n, List.of(), Variance.INVARIANT, pos));
        }
        return out;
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
     * @param typeParamDecls Typparameter mit Schranken und Varianz (parallel zu {@code typeParams})
     * @param derives Traits aus {@code @derive(...)}
     */
    public record RecordDecl(String name, List<String> typeParams, List<FieldDecl> fields, RecordKind kind,
                             boolean exported, Pos pos, List<TypeParam> typeParamDecls,
                             List<String> derives) implements Decl {
        /**
         * Kopiert die Listen.
         *
         * @param name       Typname
         * @param typeParams Typparameter
         * @param fields     Felder
         * @param kind       Art
         * @param exported   Export-Flag
         * @param pos        Position
         * @param typeParamDecls Typparameter mit Schranken
         */
        public RecordDecl {
            typeParams = List.copyOf(typeParams);
            fields = List.copyOf(fields);
            typeParamDecls = typeParamDecls.isEmpty() ? plainParams(typeParams, pos) : List.copyOf(typeParamDecls);
            derives = List.copyOf(derives);
        }

        /**
         * Konstruktor ohne Derive-Traits.
         *
         * @param name name
         * @param typeParams typeParams
         * @param fields fields
         * @param kind kind
         * @param exported exported
         * @param pos pos
         * @param typeParamDecls typeParamDecls
         */
        public RecordDecl(String name, List<String> typeParams, List<FieldDecl> fields, RecordKind kind,
                          boolean exported, Pos pos, List<TypeParam> typeParamDecls) {
            this(name, typeParams, fields, kind, exported, pos, typeParamDecls, List.of());
        }

        /**
         * Kopie mit {@code @derive}-Traits ({@code #1116}).
         *
         * @param traits Trait-Namen
         * @return Kopie
         */
        public RecordDecl withDerives(List<String> traits) {
            return new RecordDecl(name, typeParams, fields, kind, exported, pos, typeParamDecls, traits);
        }

        /**
         * Kompatibilitäts-Konstruktor ohne Schranken.
         *
         * @param name       Typname
         * @param typeParams Typparameter
         * @param fields     Felder
         * @param kind       Art
         * @param exported   Export-Flag
         * @param pos        Position
         */
        public RecordDecl(String name, List<String> typeParams, List<FieldDecl> fields, RecordKind kind,
                          boolean exported, Pos pos) {
            this(name, typeParams, fields, kind, exported, pos, List.of());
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
     * @param typeParamDecls Typparameter mit Schranken und Varianz (parallel zu {@code typeParams})
     * @param derives Traits aus {@code @derive(...)}
     */
    public record EnumDecl(String name, List<String> typeParams, List<VariantDecl> variants, boolean sealed,
                           boolean exported, Pos pos, List<TypeParam> typeParamDecls,
                             List<String> derives) implements Decl {
        /**
         * Kopiert die Listen.
         *
         * @param name       Typname
         * @param typeParams Typparameter
         * @param variants   Varianten
         * @param sealed     sealed-Flag
         * @param exported   Export-Flag
         * @param pos        Position
         * @param typeParamDecls Typparameter mit Schranken
         */
        public EnumDecl {
            typeParams = List.copyOf(typeParams);
            variants = List.copyOf(variants);
            typeParamDecls = typeParamDecls.isEmpty() ? plainParams(typeParams, pos) : List.copyOf(typeParamDecls);
            derives = List.copyOf(derives);
        }

        /**
         * Konstruktor ohne Derive-Traits.
         *
         * @param name name
         * @param typeParams typeParams
         * @param variants variants
         * @param sealed sealed
         * @param exported exported
         * @param pos pos
         * @param typeParamDecls typeParamDecls
         */
        public EnumDecl(String name, List<String> typeParams, List<VariantDecl> variants, boolean sealed,
                        boolean exported, Pos pos, List<TypeParam> typeParamDecls) {
            this(name, typeParams, variants, sealed, exported, pos, typeParamDecls, List.of());
        }

        /**
         * Kopie mit {@code @derive}-Traits ({@code #1116}).
         *
         * @param traits Trait-Namen
         * @return Kopie
         */
        public EnumDecl withDerives(List<String> traits) {
            return new EnumDecl(name, typeParams, variants, sealed, exported, pos, typeParamDecls, traits);
        }

        /**
         * Kompatibilitäts-Konstruktor ohne Schranken.
         *
         * @param name       Typname
         * @param typeParams Typparameter
         * @param variants   Varianten
         * @param sealed     sealed-Flag
         * @param exported   Export-Flag
         * @param pos        Position
         */
        public EnumDecl(String name, List<String> typeParams, List<VariantDecl> variants, boolean sealed,
                        boolean exported, Pos pos) {
            this(name, typeParams, variants, sealed, exported, pos, List.of());
        }
    }

    /**
     * Trait-Deklaration {@code trait Name:} mit Methodensignaturen; {@code Self} bezeichnet den Implementierer.
     *
     * @param name     Traitname
     * @param methods  geforderte Methodensignaturen
     * @param exported Export-Flag
     * @param pos      Position
     */
    public record TraitDecl(String name, List<MethodSig> methods, boolean exported, Pos pos) implements Decl {
        /**
         * Kopiert die Methoden.
         *
         * @param name     Name
         * @param methods  Signaturen
         * @param exported Export-Flag
         * @param pos      Position
         */
        public TraitDecl {
            methods = List.copyOf(methods);
        }
    }

    /**
     * Trait-Implementierung {@code impl Trait for Typ:} mit den Signaturen der bereitgestellten Methoden.
     *
     * @param traitName Name des Traits
     * @param target    implementierender Typ
     * @param methods   bereitgestellte Methodensignaturen
     * @param pos       Position
     */
    public record ImplDecl(String traitName, TypeRef target, List<MethodSig> methods, Pos pos) implements Decl {
        /**
         * Kopiert die Methoden.
         *
         * @param traitName Trait
         * @param target    Zieltyp
         * @param methods   Signaturen
         * @param pos       Position
         */
        public ImplDecl {
            methods = List.copyOf(methods);
        }
    }

    /**
     * Transparenter Typ-Alias {@code typealias Name[T] = Typ} ({@code #1036}).
     *
     * @param name       Aliasname
     * @param typeParams Typparameter
     * @param target     aliasierter Typ
     * @param exported   Export-Flag
     * @param pos        Position
     */
    public record TypeAliasDecl(String name, List<String> typeParams, TypeRef target, boolean exported, Pos pos)
            implements Decl {
        /**
         * Kopiert die Typparameter.
         *
         * @param name       Name
         * @param typeParams Typparameter
         * @param target     Ziel
         * @param exported   Export-Flag
         * @param pos        Position
         */
        public TypeAliasDecl {
            typeParams = List.copyOf(typeParams);
        }
    }

    /**
     * Nominaler Newtype {@code newtype Name = Typ}: eigener Typ mit der Laufzeitdarstellung des zugrunde liegenden
     * Typs, Konstruktor {@code Name(wert)} und Auspacken über {@code .value} ({@code #1036}).
     *
     * @param name       Typname (zugleich Konstruktorname)
     * @param underlying zugrunde liegender Typ
     * @param exported   Export-Flag
     * @param pos        Position
     */
    public record NewtypeDecl(String name, TypeRef underlying, boolean exported, Pos pos) implements Decl {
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
            WhileStmt, LocalFunStmt, SelectStmt, TaskScopeStmt {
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

    /**
     * Lokale Funktion {@code def name(params): …} im Rumpf einer Funktion; sie fängt Variablen ihrer Umgebung über
     * gemeinsame Capture-Cells ein ({@code #1031}).
     *
     * @param decl Funktionsdeklaration (nie {@code async}, nie exportiert)
     * @param pos  Position
     */
    public record LocalFunStmt(FunctionDecl decl, Pos pos) implements Stmt {
    }

    /** Art eines {@code select}-Zweigs. */
    public enum SelectKind {
        /** {@code recv(ch) [as v]:}. */
        RECV,
        /** {@code send(ch, wert):}. */
        SEND
    }

    /**
     * Zweig eines {@code select}: Empfangen oder Senden auf einem Kanal samt Rumpf.
     *
     * @param kind    Empfangen oder Senden
     * @param channel Kanalausdruck
     * @param value   zu sendender Wert (nur bei {@link SelectKind#SEND}, sonst {@code null})
     * @param bind    Name für den empfangenen Wert ({@code T?}) oder {@code null}
     * @param body    Rumpf
     * @param pos     Position
     */
    public record SelectArm(SelectKind kind, Expr channel, Expr value, String bind, List<Stmt> body, Pos pos) {
        /**
         * Kopiert den Rumpf.
         *
         * @param kind    Art
         * @param channel Kanal
         * @param value   Wert
         * @param bind    Bindung
         * @param body    Rumpf
         * @param pos     Position
         */
        public SelectArm {
            body = List.copyOf(body);
        }
    }

    /**
     * Kanal-Multiplexing {@code select:}: wartet auf den ersten bereiten Zweig (in Deklarationsreihenfolge);
     * mit {@code else:} wird nie gewartet ({@code #1032}).
     *
     * @param arms     Zweige
     * @param elseBody Rumpf von {@code else:} oder {@code null}
     * @param pos      Position
     */
    public record SelectStmt(List<SelectArm> arms, List<Stmt> elseBody, Pos pos) implements Stmt {
        /**
         * Kopiert die Listen.
         *
         * @param arms     Zweige
         * @param elseBody else-Rumpf oder {@code null}
         * @param pos      Position
         */
        public SelectStmt {
            arms = List.copyOf(arms);
            elseBody = elseBody == null ? null : List.copyOf(elseBody);
        }
    }

    /**
     * Strukturierte Nebenläufigkeit {@code task_scope s:}: Kind-Coroutines, die mit {@code spawn(s, …)} gestartet
     * werden, sind an den lexikalischen Block gebunden ({@code #1033}).
     *
     * @param name Name der Scope-Variablen
     * @param body Rumpf
     * @param pos  Position
     */
    public record TaskScopeStmt(String name, List<Stmt> body, Pos pos) implements Stmt {
        /**
         * Kopiert den Rumpf.
         *
         * @param name Name
         * @param body Rumpf
         * @param pos  Position
         */
        public TaskScopeStmt {
            body = List.copyOf(body);
        }
    }

    // ---- Ausdrücke ----

    /** Ausdruck der Kernsprache. */
    public sealed interface Expr permits IntLit, FloatLit, StringLit, BoolLit, UnitLit, Name, FieldAccess, Call,
            Lambda, Binary, Unary, IfExpr, Match, Await, NullLit, SafeFieldAccess, Elvis, TupleLit, ListLit {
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
     * @param constant vorkompiliertes Objekt eines Quasi-Quotes ({@code #1117}), sonst {@code null}
     */
    public record StringLit(String value, Object constant, Pos pos) implements Expr {
        /**
         * Gewöhnliches String-Literal ohne Quasi-Quote-Konstante.
         *
         * @param value Zeichenkette
         * @param pos Position
         */
        public StringLit(String value, Pos pos) {
            this(value, null, pos);
        }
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
     * Null-Literal {@code null} (Typ {@code T?}).
     *
     * @param pos Position
     */
    public record NullLit(Pos pos) implements Expr {
    }

    /**
     * Sicherer Feldzugriff {@code e?.feld}: ergibt {@code null}, wenn {@code e} {@code null} ist.
     *
     * @param target Ziel (optionaler Typ)
     * @param field  Feldname
     * @param pos    Position
     */
    public record SafeFieldAccess(Expr target, String field, Pos pos) implements Expr {
    }

    /**
     * Elvis-Operator {@code a ?: b}: {@code a}, falls nicht {@code null}, sonst {@code b}.
     *
     * @param left  optionaler linker Ausdruck
     * @param right Ersatzwert
     * @param pos   Position
     */
    public record Elvis(Expr left, Expr right, Pos pos) implements Expr {
    }

    /**
     * Tupel-Literal {@code (a, b, ...)} mit mindestens zwei Komponenten.
     *
     * @param items Komponenten
     * @param pos   Position
     */
    public record TupleLit(List<Expr> items, Pos pos) implements Expr {
        /**
         * Kopiert die Komponenten.
         *
         * @param items Komponenten
         * @param pos   Position
         */
        public TupleLit {
            items = List.copyOf(items);
        }
    }

    /**
     * Listen-Literal {@code [a, b, ...]}.
     *
     * @param items Elemente
     * @param pos   Position
     */
    public record ListLit(List<Expr> items, Pos pos) implements Expr {
        /**
         * Kopiert die Elemente.
         *
         * @param items Elemente
         * @param pos   Position
         */
        public ListLit {
            items = List.copyOf(items);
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
     * @param guard   optionale {@code when}-Bedingung (Bool) oder {@code null}
     * @param body    Ergebnisausdruck
     * @param pos     Position
     */
    public record MatchArm(Pattern pattern, Expr guard, Expr body, Pos pos) {
        /**
         * Zweig ohne Guard.
         *
         * @param pattern Muster
         * @param body    Ergebnisausdruck
         * @param pos     Position
         */
        public MatchArm(Pattern pattern, Expr body, Pos pos) {
            this(pattern, null, body, pos);
        }
    }

    // ---- Muster ----

    /** Muster eines {@code match}-Zweigs. */
    public sealed interface Pattern permits WildcardPattern, BindPattern, LiteralPattern, CtorPattern,
            TuplePattern, ListPattern, TypePattern {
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

    /**
     * Tupel-Muster {@code (p1, p2, ...)}.
     *
     * @param items Untermuster
     * @param pos   Position
     */
    public record TuplePattern(List<Pattern> items, Pos pos) implements Pattern {
        /**
         * Kopiert die Untermuster.
         *
         * @param items Untermuster
         * @param pos   Position
         */
        public TuplePattern {
            items = List.copyOf(items);
        }
    }

    /**
     * Listen-Muster {@code [a, b]} bzw. {@code [a, ..rest]}.
     *
     * @param items   Muster der führenden Elemente
     * @param hasRest {@code true}, wenn ein {@code ..}-Rest folgt
     * @param rest    Name des Rest-Bindings oder {@code null} (anonymer Rest, {@code .._})
     * @param pos     Position
     */
    public record ListPattern(List<Pattern> items, boolean hasRest, String rest, Pos pos) implements Pattern {
        /**
         * Kopiert die Untermuster.
         *
         * @param items   Untermuster
         * @param hasRest Rest-Flag
         * @param rest    Rest-Name
         * @param pos     Position
         */
        public ListPattern {
            items = List.copyOf(items);
        }
    }

    /**
     * Typmuster {@code name: Typ}: trifft, wenn der Laufzeitwert zum Typ gehört (Union-Typen, {@code #1036}).
     *
     * @param type Typ
     * @param name Name der Bindung
     * @param pos  Position
     */
    public record TypePattern(TypeRef type, String name, Pos pos) implements Pattern {
    }
}
