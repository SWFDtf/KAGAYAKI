# `de.swfdtf.parser`: VJavaCstNodes.ReturnStmt bis YarnLexer

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `VJavaCstNodes.ReturnStmt`

```text
static final class VJavaCstNodes.ReturnStmt implements VJavaCstNodes.Item
```

Fassade für `ReturnStmt`: 'return' Expr? (':' Block?)? .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.ReturnStmt cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#RETURN_STMT` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.Expr expr()` | Liefert das 1. Kind der Art `Expr`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `VJavaCstNodes.Block block()` | Liefert das 1. Kind der Art `Block`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `SyntaxToken returnKw()` | Liefert das erste direkte Token 'return' . | – | Token oder `null` | – |
| `SyntaxToken colon()` | Liefert das erste direkte Token ':' . | – | Token oder `null` | – |

## `VJavaCstNodes.SayStmt`

```text
static final class VJavaCstNodes.SayStmt implements VJavaCstNodes.Item
```

Fassade für `SayStmt`: speaker:Name? 'string' Expr\* MenuCondition? ChoiceAction? (':' Block?)? .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.SayStmt cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#SAY_STMT` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.Name speaker()` | Liefert das 1. Kind der Art `Name` (Label `speaker`). | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `List<VJavaCstNodes.Expr> exprs()` | Liefert alle direkten Kinder der Art `Expr`. | – | Fassaden in Quellreihenfolge | – |
| `VJavaCstNodes.MenuCondition menuCondition()` | Liefert das 1. Kind der Art `MenuCondition`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `VJavaCstNodes.ChoiceAction choiceAction()` | Liefert das 1. Kind der Art `ChoiceAction`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `VJavaCstNodes.Block block()` | Liefert das 1. Kind der Art `Block`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `SyntaxToken string()` | Liefert das erste direkte Token 'string' . | – | Token oder `null` | – |
| `SyntaxToken colon()` | Liefert das erste direkte Token ':' . | – | Token oder `null` | – |

## `VJavaCstNodes.SourceFile`

```text
static final class VJavaCstNodes.SourceFile implements VJavaCstNodes.AstNode
```

Fassade für `SourceFile`: Item\* .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.SourceFile cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#SOURCE_FILE` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `List<VJavaCstNodes.Item> items()` | Liefert alle direkten Kinder der Art `Item`. | – | Fassaden in Quellreihenfolge | – |

## `VJavaCstNodes.TypeAnnotation`

```text
static final class VJavaCstNodes.TypeAnnotation implements VJavaCstNodes.AstNode
```

Fassade für `TypeAnnotation`: ':' TypeRef .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.TypeAnnotation cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#TYPE_ANNOTATION` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.TypeRef typeRef()` | Liefert das 1. Kind der Art `TypeRef`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `SyntaxToken colon()` | Liefert das erste direkte Token ':' . | – | Token oder `null` | – |

## `VJavaCstNodes.TypeArgList`

```text
static final class VJavaCstNodes.TypeArgList implements VJavaCstNodes.AstNode
```

Fassade für `TypeArgList`: '\[' TypeRef (',' TypeRef)\* '\]' .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.TypeArgList cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#TYPE_ARG_LIST` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.TypeRef typeRef()` | Liefert das 1. Kind der Art `TypeRef`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `List<VJavaCstNodes.TypeRef> typeRefs()` | Liefert alle direkten Kinder der Art `TypeRef`. | – | Fassaden in Quellreihenfolge | – |
| `SyntaxToken lBrack()` | Liefert das erste direkte Token '\[' . | – | Token oder `null` | – |
| `SyntaxToken comma()` | Liefert das erste direkte Token ',' . | – | Token oder `null` | – |
| `SyntaxToken rBrack()` | Liefert das erste direkte Token '\]' . | – | Token oder `null` | – |

## `VJavaCstNodes.TypeParamList`

```text
static final class VJavaCstNodes.TypeParamList implements VJavaCstNodes.AstNode
```

Fassade für `TypeParamList`: '\[' Name (',' Name)\* '\]' .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.TypeParamList cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#TYPE_PARAM_LIST` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.Name name()` | Liefert das 1. Kind der Art `Name`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `List<VJavaCstNodes.Name> names()` | Liefert alle direkten Kinder der Art `Name`. | – | Fassaden in Quellreihenfolge | – |
| `SyntaxToken lBrack()` | Liefert das erste direkte Token '\[' . | – | Token oder `null` | – |
| `SyntaxToken comma()` | Liefert das erste direkte Token ',' . | – | Token oder `null` | – |
| `SyntaxToken rBrack()` | Liefert das erste direkte Token '\]' . | – | Token oder `null` | – |

## `VJavaCstNodes.TypeRef`

```text
static sealed interface VJavaCstNodes.TypeRef extends VJavaCstNodes.AstNode
```

Knotenkategorie `TypeRef`: PathType | FnType .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.TypeRef cast(SyntaxNode node)` | Wandelt einen Knoten in ein Kategorie-Mitglied um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht zur Kategorie gehört | – |

## `VJavaCstNodes.WhileStmt`

```text
static final class VJavaCstNodes.WhileStmt implements VJavaCstNodes.Item
```

Fassade für `WhileStmt`: 'while' Expr ':' Block? .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.WhileStmt cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#WHILE_STMT` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.Expr expr()` | Liefert das 1. Kind der Art `Expr`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `VJavaCstNodes.Block block()` | Liefert das 1. Kind der Art `Block`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `SyntaxToken whileKw()` | Liefert das erste direkte Token 'while' . | – | Token oder `null` | – |
| `SyntaxToken colon()` | Liefert das erste direkte Token ':' . | – | Token oder `null` | – |

## `VJavaCstParser`

```text
final class VJavaCstParser
```

Fehlertoleranter, verlustfreier vJava-Parser mit Concrete-Syntax-Tree (`#5223`) und inkrementellem Reparsing über den Red-Green-Tree (`#5224`). Lexer: Jedes Zeichen landet in genau einem Token; Whitespace, Zeilenumbrüche und Kommentare (`#`, `//`) bleiben als Trivia erhalten. Nicht geschlossene Strings und Java-Blöcke sowie unbekannte Zeichen werden zu `VJavaSyntaxKind#ERROR_TOKEN`. Java-Blöcke `@->{ … }<<` sind ein einziges Token (Strings, Zeichen- und Textblöcke sowie Kommentare der eingebetteten Java-Quelle werden übersprungen). Parser: zeilen- und einrückungsbasiert wie die bestehende vJava-Pipeline; eine Anweisung umfasst ihre Kopfzeile und alle stärker eingerückten Folgezeilen (`VJavaSyntaxKind#BLOCK`). Ausdrücke parst ein Pratt-Parser. Unerwartete Token werden in `VJavaSyntaxKind#ERROR`-Knoten eingepackt, fehlende Elemente als leere `ERROR`-Knoten markiert — der Parser bricht nie ab, und `print(parse(src)) == src` gilt für jede Eingabe. Knotenarten und Fassaden stammen aus `vjava.ungram` (`VJavaGrammarCodegen`). Inkrementell: `reparse(VJavaSyntaxTree, VJavaSyntaxTree.Edit)` lext und parst nur den Bereich zwischen dem letzten Top-Level-Anker vor und dem ersten Anker hinter der Änderung neu (Anker = Top-Level-Knoten in Spalte 0, der nicht mit `elif`/`else` beginnt) und übernimmt alle übrigen Wurzelkinder unverändert (strukturelles Sharing). Kann der Bereich die Umgebung beeinflussen (z. B. neu geöffneter Java-Block), wird vollständig neu geparst.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaSyntaxTree parse(String text)` | Parst einen Quelltext mit frischem Cache. | `text`: Quelltext | verlustfreier Baum | – |
| `static VJavaSyntaxTree parse(String text, GreenNodeCache cache)` | Parst einen Quelltext. | `text`: Quelltext<br>`cache`: Internierungs-Cache des Dokuments | verlustfreier Baum | – |
| `static String print(GreenElement element)` | Rekonstruiert den Quelltext eines Green-Elements. | `element`: Element | Quelltext | – |
| `static List<GreenToken> tokenize(String text)` | Zerlegt einen Quelltext verlustfrei in Token. | `text`: Quelltext | Token (Konkatenation ergibt `text`) | – |
| `static VJavaSyntaxTree reparse(VJavaSyntaxTree old, VJavaSyntaxTree.Edit edit)` | Wendet eine Änderung an und parst nur den betroffenen Top-Level-Bereich neu. | `old`: Vorgängerbaum<br>`edit`: Änderung | neuer Baum, der unveränderte Teilbäume mit `old` teilt | `IllegalArgumentException`: wenn die Änderung außerhalb des Texts liegt |

## `VJavaDerive`

```text
final class VJavaDerive
```

Elaboriert `@derive(Eq, Hash, Json, Debug)` an Records und Enums aus dem AST (`#1116`), ohne Java-Reflexion: Aus den Felddeklarationen entsteht je Typ eine `Trait`-Implementierung. Unterstützte Feldtypen für JSON: `Int`, `Float`, `Bool`, `String`, `Unit`, `List`, Tupel, `T?`, Typparameter und weitere `Json`-abgeleitete Typen desselben Moduls.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TRAITS` | `Set<String>` | – | Erlaubte Trait-Namen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Map<String, VJavaDerive.Trait> elaborate(VJavaCoreAst.ModuleUnit unit)` | Erzeugt die Implementierungen aller annotierten Typen eines Moduls. | `unit`: Moduleinheit | Typname → Implementierung | `IllegalArgumentException`: bei nicht serialisierbaren Feldtypen in einem `Json`-Typ |

## `VJavaDerive.Trait`

```text
static final class VJavaDerive.Trait
```

Abgeleitete Implementierung eines Typs.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean eq(Object a, Object b)` | Strukturelle Gleichheit (`Eq`). | `a`: erster Wert<br>`b`: zweiter Wert | `true` bei Gleichheit | – |
| `int hash(Object value)` | Zu `eq` passender Hashwert (`Hash`). | `value`: Wert | Hash | – |
| `String debug(Object value)` | Lesbare Darstellung (`Debug`). | `value`: Wert | Text | – |
| `String toJson(Object value)` | Serialisiert einen Wert (`Json`). | `value`: Wert | JSON-Text | – |
| `Object fromJson(String json)` | Deserialisiert einen Wert (`Json`). | `json`: JSON-Text | Wert | – |

## `VJavaDiagnostic`

```text
final record VJavaDiagnostic
```

Strukturierte Diagnose der vJava-Kernsprache (Typprüfung, Modulsystem, Bytecode-Emitter).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `code` | `VJavaDiagnostic.Code` | maschinenlesbarer Diagnosecode |
| `severity` | `VJavaDiagnostic.Severity` | Schweregrad |
| `message` | `String` | menschenlesbare Meldung |
| `sourceFile` | `String` | Quelldatei |
| `line` | `int` | 1-basierte Zeile (0 = unbekannt) |
| `column` | `int` | 1-basierte Spalte (0 = unbekannt) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VJavaDiagnostic(VJavaDiagnostic.Code code, VJavaDiagnostic.Severity severity, String message, String sourceFile, int line, int column)` | Normalisiert Pflichtfelder. | `code`: Diagnosecode<br>`severity`: Schweregrad<br>`message`: Meldung<br>`sourceFile`: Quelldatei<br>`line`: Zeile<br>`column`: Spalte | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaDiagnostic error(VJavaDiagnostic.Code code, String message, VJavaCoreAst.Pos pos)` | Erzeugt eine Fehlerdiagnose an einer Quellposition. | `code`: Diagnosecode<br>`message`: Meldung<br>`pos`: Quellposition (darf `null` sein) | Diagnose | – |
| `static VJavaDiagnostic warning(VJavaDiagnostic.Code code, String message, VJavaCoreAst.Pos pos)` | Erzeugt eine Warnung an einer Quellposition. | `code`: Diagnosecode<br>`message`: Meldung<br>`pos`: Quellposition (darf `null` sein) | Diagnose | – |
| `static boolean hasErrors(List<VJavaDiagnostic> diagnostics)` | Prüft, ob die Liste mindestens einen Fehler enthält. | `diagnostics`: Diagnosen | `true`, wenn ein `Severity#ERROR` enthalten ist | – |
| `String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VJavaDiagnostic.Code code()` | – | – | – | – |
| `VJavaDiagnostic.Severity severity()` | – | – | – | – |
| `String message()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `int column()` | – | – | – | – |

## `VJavaDiagnostic.Code`

```text
static final enum VJavaDiagnostic.Code
```

Diagnosecodes der vJava-Kernsprache.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TYPE_MISMATCH` | Zwei Typen lassen sich nicht vereinheitlichen. |
| `UNKNOWN_SYMBOL` | Unbekannter Bezeichner. |
| `UNKNOWN_TYPE` | Unbekannter Typname. |
| `UNKNOWN_FIELD` | Unbekanntes Feld eines Records/Structs. |
| `AMBIGUOUS_FIELD` | Feldzugriff auf einen nicht eindeutig bestimmbaren Typ. |
| `ARITY_MISMATCH` | Falsche Anzahl an Argumenten oder Typargumenten. |
| `INFINITE_TYPE` | Rekursiver (unendlicher) Typ, Occurs-Check verletzt. |
| `IMMUTABLE_ASSIGNMENT` | Zuweisung an unveränderliche Variable oder Record-Feld. |
| `NON_EXHAUSTIVE_MATCH` | `match` über einen `sealed`-Typ deckt nicht alle Varianten ab. |
| `AWAIT_OUTSIDE_ASYNC` | `await` außerhalb einer `async def`. |
| `AWAIT_POSITION` | `await` an einer nicht unterstützten Position (nur auf Statement-Ebene erlaubt). |
| `DUPLICATE_SYMBOL` | Doppelt deklariertes Symbol. |
| `CYCLIC_MODULE_IMPORT` | Zirkuläre Modulabhängigkeit. |
| `UNKNOWN_MODULE` | Importiertes Modul existiert nicht. |
| `DUPLICATE_MODULE` | Zwei Einheiten deklarieren denselben Modulnamen. |
| `SYMBOL_NOT_EXPORTED` | Zugriff auf ein nicht exportiertes Symbol eines anderen Moduls. |
| `UNSUPPORTED_BYTECODE` | Funktion kann nicht in Bytecode übersetzt werden. |
| `UNSATISFIED_TYPE_BOUND` | Typargument erfüllt eine Trait-Schranke nicht (Meldung nennt die fehlende Trait-Signatur). |
| `NULLABLE_DEREF` | Zugriff auf einen optionalen Typ `T?` ohne Null-Prüfung. |
| `INVALID_TAILREC` | `@tailrec`-Funktion enthält einen rekursiven Aufruf, der nicht in Endposition steht. |
| `MISSING_TRAIT_METHOD` | `impl`-Block lässt eine Pflichtmethode des Traits ohne Default-Implementierung aus. |
| `INVALID_TYPE_DECLARATION` | Unzulässige Verwendung von Typ-Aliasen, Union-Typen oder Newtypes. |
| `INVALID_TRY_OPERATOR` | `?` in einer Funktion ohne `Result`/`Option`-Rückgabe (`#1057`). |
| `UNREACHABLE_MATCH_ARM` | `match`-Zweig, den frühere Zweige vollständig abdecken (`#1063`). |
| `AMBIGUOUS_METHOD` | Methodenname für einen Typ mehrfach durch `extend`/`impl` definiert (`#1055`). |
| `MIXED_INDENTATION` | Tabs und Leerzeichen in der Einrückung gemischt (`#5332`). |
| `INCONSISTENT_DEDENT` | Ausrückung passt zu keinem offenen Block (`#5332`). |
| `IMPURE_IN_PURE_FN` | `@pure`-Funktion schreibt globalen Zustand (`#1070`). |
| `ORPHAN_IMPL_FORBIDDEN` | `impl` eines fremden Traits für einen fremden Typ (`#1112`). |
| `UNDECLARED_EFFECT` | Aufruf mit einem Effekt, den der Aufrufer nicht deklariert (`#1113`). |
| `REFINEMENT_OUT_OF_RANGE` | Konstante verletzt einen Refinement-Typ (`#1114`). |
| `DEPRECATED_SYMBOL` | Aufruf einer mit `@deprecated` markierten Funktion (`#1069`). |
| `HIGH_COGNITIVE_COMPLEXITY` | Kognitive Komplexität einer Funktion überschreitet den Schwellwert (`#1167`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaDiagnostic.Code[] values()` | – | – | – | – |
| `static VJavaDiagnostic.Code valueOf(String name)` | – | `name` | – | – |

## `VJavaDiagnostic.CompilationFailure`

```text
static final class VJavaDiagnostic.CompilationFailure extends RuntimeException
```

Ausnahme, die eine fehlgeschlagene Übersetzung mit allen Diagnosen transportiert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CompilationFailure(List<VJavaDiagnostic> diagnostics)` | Erzeugt die Ausnahme. | `diagnostics`: Diagnosen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<VJavaDiagnostic> diagnostics()` | Liefert die Diagnosen. | – | unveränderliche Diagnoseliste | – |

## `VJavaDiagnostic.Severity`

```text
static final enum VJavaDiagnostic.Severity
```

Schweregrad einer Diagnose.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ERROR` | Fehler: Übersetzung schlägt fehl. |
| `WARNING` | Warnung: Übersetzung läuft weiter. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaDiagnostic.Severity[] values()` | – | – | – | – |
| `static VJavaDiagnostic.Severity valueOf(String name)` | – | `name` | – | – |

## `VJavaDocExamples`

```text
final class VJavaDocExamples
```

Extrahiert und prüft Beispiele aus `///`-Dokumentationskommentaren (`#1164`). Format: Ein Block `` ```vjava ... ``` `` innerhalb einer Folge von `///`-Zeilen ist ein vollständiges Modul mit `module <name>`-Kopfzeile und einer Funktion `example() -> …`. Die optionale Zeile `/// expect: <text>` nach dem schließenden Fence legt die erwartete Ausgabe fest, verglichen mit `String.valueOf(result)`. Fehler werden mit der Zeile des öffnenden Fence gemeldet.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<VJavaDocExamples.Example> extract(String file, String source)` | Liest alle `///`-Beispiele einer Quelldatei. | `file`: Dateiname für Meldungen<br>`source`: Quelltext | Beispiele in Dateireihenfolge | – |
| `static Optional<String> check(VJavaDocExamples.Example example)` | Übersetzt das Beispiel, führt `example()` aus und vergleicht das Ergebnis. | `example`: Beispiel | Fehlermeldung oder leer, wenn das Beispiel besteht | – |

## `VJavaDocExamples.Example`

```text
static final record VJavaDocExamples.Example
```

Beispiel aus einem Dokumentationskommentar.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `String` | Quelldatei |
| `line` | `int` | Zeile des öffnenden Fence (1-basiert) |
| `moduleName` | `String` | Modulname aus der `module`-Kopfzeile, `null` wenn fehlend |
| `code` | `String` | Modulquelltext des Beispiels |
| `expected` | `String` | erwartete Ausgabe, `null` wenn nur Übersetzung und Lauf geprüft werden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Example(String file, int line, String moduleName, String code, String expected)` | – | `file`<br>`line`<br>`moduleName`<br>`code`<br>`expected` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String file()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `String moduleName()` | – | – | – | – |
| `String code()` | – | – | – | – |
| `String expected()` | – | – | – | – |

## `VJavaDslReferenceGenerator`

```text
final class VJavaDslReferenceGenerator
```

Generates an authoritative Markdown reference for every permitted `VJavaAst.Statement` in the KAGAYAKI `.vjava` DSL and verifies that every documented code example parses cleanly.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Map<Class<? extends VJavaAst.Statement>, VJavaDslReferenceGenerator.DslEntry> getEntries()` | Returns an unmodifiable map covering all permitted `VJavaAst.Statement` classes. | – | immutable map of statement class to reference entry | – |
| `static String generateMarkdown()` | Renders the complete Markdown reference document covering all permitted DSL statements. | – | Markdown documentation string | – |
| `static int verifyAllExamplesParse()` | Verifies at runtime that every permitted subclass of `VJavaAst.Statement` has a documented entry whose example script parses without errors via `VJavaParser`. | – | number of verified statement types | – |

## `VJavaDslReferenceGenerator.DslEntry`

```text
static final record VJavaDslReferenceGenerator.DslEntry
```

Documentation entry for a single `VJavaAst.Statement` subtype.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `statementName` | `String` | AST record simple name |
| `syntax` | `String` | canonical DSL syntax signature |
| `description` | `String` | concise behavioral summary |
| `exampleScript` | `String` | valid multi-line `.vjava` snippet using the command |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DslEntry(String statementName, String syntax, String description, String exampleScript)` | – | `statementName`<br>`syntax`<br>`description`<br>`exampleScript` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String statementName()` | – | – | – | – |
| `String syntax()` | – | – | – | – |
| `String description()` | – | – | – | – |
| `String exampleScript()` | – | – | – | – |

## `VJavaExecutable`

```text
interface VJavaExecutable
```

Executable runtime contract implemented by every in-memory compiled `@->{ ... }<<` Java block in KAGAYAKI.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void execute(StateStore state, PersistentAccess persistent, EngineAPI engine, SceneController scene)` | Executes the compiled embedded Java block against active VN runtime facades. | `state`: mutable variable state store exposed as `state`<br>`persistent`: cross-save persistent storage exposed as `persistent`<br>`engine`: public engine facade exposed as `engine`<br>`scene`: stage and sprite controller exposed as `scene` | – | `Exception`: if the script snippet throws any checked or unchecked exception |

## `VJavaGrammarCodegen`

```text
final class VJavaGrammarCodegen
```

Codegenerator der formalen vJava-Grammatik `vjava.ungram` (`#5226`). Die Grammatikdatei ist die einzige Quelle der Wahrheit. Ein Lauf erzeugt deterministisch vier Artefakte: die Token-/Knotenarten `VJavaSyntaxKind`, die typisierten AST-Fassaden `VJavaCstNodes`, eine TextMate-Grammatik und eine Tree-sitter-Grammatik. `verify(Path)` vergleicht die Artefakte im Repository mit einem frischen Generatorlauf; der Test `VJavaGrammarCodegenTest` bricht damit den Build, sobald generierter Code und Grammatik auseinanderlaufen. Neu erzeugt wird mit `./gradlew generateVJavaGrammar` bzw. `main(String[])`. Unterstütztes Format: ungrammar-Regeln `Name = ...` mit Sequenzen, Alternativen (`|`), Postfix `*`/`?`, Gruppen, Labels (`label:Regel`) und Token in einfachen Anführungszeichen sowie die KAGAYAKI-Direktiven `@literal`, `@trivia`, `@error` und `@punct`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `GRAMMAR_PATH` | `String` | `"src/main/resources/de/swfdtf/parser/vjava.ungram"` | Repository-relativer Pfad der Grammatikdatei. |
| `SYNTAX_KIND_PATH` | `String` | `"src/main/java/de/swfdtf/parser/VJavaSyntaxKind.java"` | Repository-relativer Pfad der generierten Knotenarten. |
| `CST_NODES_PATH` | `String` | `"src/main/java/de/swfdtf/parser/VJavaCstNodes.java"` | Repository-relativer Pfad der generierten AST-Fassaden. |
| `TEXTMATE_PATH` | `String` | `"src/main/resources/de/swfdtf/parser/generated/vjava.tmLanguage.json"` | Repository-relativer Pfad der generierten TextMate-Grammatik. |
| `TREE_SITTER_PATH` | `String` | `"src/main/resources/de/swfdtf/parser/generated/tree-sitter-vjava/grammar.js"` | Repository-relativer Pfad der generierten Tree-sitter-Grammatik. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaGrammarCodegen.Grammar parseGrammar(String grammarText)` | Parst den Grammatiktext und liefert eine Zusammenfassung. | `grammarText`: Inhalt von `vjava.ungram` | Grammatik-Zusammenfassung | `IllegalArgumentException`: bei Syntaxfehlern oder unbekannten Referenzen in der Grammatik |
| `static Map<String, String> generate(String grammarText)` | Erzeugt alle Artefakte aus dem Grammatiktext. | `grammarText`: Inhalt von `vjava.ungram` | repository-relativer Pfad → Dateiinhalt (geordnet) | `IllegalArgumentException`: bei Fehlern in der Grammatik |
| `static List<String> verify(Path repoRoot)` | Vergleicht die Artefakte im Repository mit einem frischen Generatorlauf. | `repoRoot`: Repository-Wurzel | Liste abweichender oder fehlender Artefakte (leer, wenn alles aktuell ist) | `IOException`: bei Lesefehlern |
| `static List<String> write(Path repoRoot)` | Schreibt alle Artefakte, deren Inhalt sich geändert hat. | `repoRoot`: Repository-Wurzel | geschriebene repository-relative Pfade | `IOException`: bei Schreibfehlern |
| `static void main(String[] args)` | Kommandozeile: `VJavaGrammarCodegen <repoRoot> [--check]`. Ohne `--check` werden die Artefakte geschrieben, mit `--check` nur verglichen (Exit-Code 1 bei Abweichung). | `args`: Argumente | – | `IOException`: bei Ein-/Ausgabefehlern |

## `VJavaGrammarCodegen.Grammar`

```text
static final record VJavaGrammarCodegen.Grammar
```

Zusammenfassung einer geparsten Grammatik.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tokenKinds` | `List<String>` | Namen aller Token-Arten in Generierungsreihenfolge |
| `nodeKinds` | `List<String>` | Namen aller CST-Knotenarten in Generierungsreihenfolge (inklusive `ERROR`) |
| `categories` | `Map<String, List<String>>` | Knotenkategorien (Regelname → Mitgliedsregeln) |
| `keywords` | `List<String>` | Schlüsselwörter der Sprache |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Grammar(List<String> tokenKinds, List<String> nodeKinds, Map<String, List<String>> categories, List<String> keywords)` | Kopiert die Listen. | `tokenKinds`: Token-Arten<br>`nodeKinds`: Knotenarten<br>`categories`: Kategorien<br>`keywords`: Schlüsselwörter | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<String> tokenKinds()` | – | – | – | – |
| `List<String> nodeKinds()` | – | – | – | – |
| `Map<String, List<String>> categories()` | – | – | – | – |
| `List<String> keywords()` | – | – | – | – |

## `VJavaIncrementalCompiler`

```text
final class VJavaIncrementalCompiler
```

Inkrementelle Modulübersetzung mit AST-Signatur-Hash-Cache (`#1074`): ein Modul wird neu übersetzt, wenn sich sein Quelltext oder die exportierte Signatur einer direkten Abhängigkeit geändert hat. Signaturen enthalten weder Funktionsrümpfe noch Quellpositionen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VJavaIncrementalCompiler()` | Erzeugt einen Compiler mit leerem Cache. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VJavaIncrementalCompiler.Build compile(Map<String, String> sources)` | Übersetzt, was sich seit dem letzten Lauf geändert hat. | `sources`: Quelldatei → Quelltext aller Module | Ergebnis | `VJavaParseException`: bei Syntaxfehlern |
| `VJavaBytecodeEmitter.Emitted emitted(String module)` | Liefert den Bytecode eines fehlerfrei übersetzten Moduls. | `module`: Modulname | Ergebnis oder `null` | – |

## `VJavaIncrementalCompiler.Build`

```text
static final record VJavaIncrementalCompiler.Build
```

Ergebnis eines Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `recompiled` | `Set<String>` | neu übersetzte Module in Reihenfolge |
| `diagnostics` | `List<VJavaDiagnostic>` | Diagnosen der übersetzten Module (ohne Bytecode-Hinweise) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Build(Set<String> recompiled, List<VJavaDiagnostic> diagnostics)` | – | `recompiled`<br>`diagnostics` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Set<String> recompiled()` | – | – | – | – |
| `List<VJavaDiagnostic> diagnostics()` | – | – | – | – |

## `VJavaInputAst`

```text
final class VJavaInputAst
```

Unveränderliches AST-Modell für die deklarative Input-Action-, Combo- und Trigger-Profil-DSL in `.vjava`-Skripten (`#2445`).

## `VJavaInputAst.ActionBindingDecl`

```text
static final record VJavaInputAst.ActionBindingDecl
```

Einzelne Aktionsbindung innerhalb eines `input_set`-Blocks.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `actionName` | `String` | eindeutiger Aktionsname innerhalb des Sets |
| `controls` | `List<String>` | gebundene Steuer-IDs (z. B. `key:32`, `pad:0`, `axis:0`) |
| `valueType` | `VJavaInputAst.ActionValueType` | statischer Werttyp (`ActionValueType#DIGITAL` oder `ActionValueType#ANALOG`) |
| `lineNumber` | `int` | 1-basierte Zeilennummer der Aktion |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ActionBindingDecl(String actionName, List<String> controls, VJavaInputAst.ActionValueType valueType, int lineNumber)` | Validiert und kopiert die Steuer-IDs defensiv. | `actionName`<br>`controls`<br>`valueType`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String actionName()` | – | – | – | – |
| `List<String> controls()` | – | – | – | – |
| `VJavaInputAst.ActionValueType valueType()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaInputAst.ActionValueType`

```text
static final enum VJavaInputAst.ActionValueType
```

Statischer Werttyp einer deklarierten Input-Aktion.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DIGITAL` | Binärer Tastendruck oder gerichtete Halbachse (`key:`, `pad:`, `mouse:`, `axis+:`). |
| `ANALOG` | Kontinuierliche Achse (`axis:`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaInputAst.ActionValueType[] values()` | – | – | – | – |
| `static VJavaInputAst.ActionValueType valueOf(String name)` | – | `name` | – | – |

## `VJavaInputAst.ComboDecl`

```text
static final record VJavaInputAst.ComboDecl implements VJavaInputAst.InputDeclaration
```

Deklarativer `combo`-Block über aufeinanderfolgende Aktionsnamen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name der Combo-Definition |
| `sequence` | `List<String>` | geordnete Folge referenzierter Aktionsnamen |
| `windowMs` | `int` | Zeitfenster in Millisekunden (`> 0`) |
| `resultAction` | `String` | resultierender Aktionsname bei Abschluss der Combo |
| `sourceFile` | `String` | logische Quelldatei |
| `lineNumber` | `int` | 1-basierte Zeilennummer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ComboDecl(String name, List<String> sequence, int windowMs, String resultAction, String sourceFile, int lineNumber)` | Validiert Felder und kopiert die Aktionssequenz defensiv. | `name`<br>`sequence`<br>`windowMs`<br>`resultAction`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `List<String> sequence()` | – | – | – | – |
| `int windowMs()` | – | – | – | – |
| `String resultAction()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaInputAst.InputDeclaration`

```text
static sealed interface VJavaInputAst.InputDeclaration
```

Gemeinsamer Vertrag aller Top-Level-Input-Deklarationen (`input_set`, `combo`, `trigger_profile`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Deklarationsname. | – | Name | – |
| `String sourceFile()` | Logische Quelldatei. | – | Dateipfad | – |
| `int lineNumber()` | 1-basierte Startzeilennummer. | – | Zeilennummer | – |

## `VJavaInputAst.InputSetDecl`

```text
static final record VJavaInputAst.InputSetDecl implements VJavaInputAst.InputDeclaration
```

Deklarativer `input_set`-Block (Basis-Set oder abgeleiteter Layer über `parentSetName`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | eindeutiger Name des Action-Sets bzw. -Layers |
| `parentSetName` | `String` | optionaler Eltern-Set-Name (`null`, wenn Wurzel-Set) |
| `priority` | `int` | Auflösungspriorität |
| `consumesInput` | `boolean` | ob ausgelöste Aktionen ihre Steuerelemente konsumieren |
| `blocking` | `boolean` | ob tiefere Sets blockiert werden |
| `actions` | `List<VJavaInputAst.ActionBindingDecl>` | deklarierte Aktionsbindungen |
| `sourceFile` | `String` | logische Quelldatei |
| `lineNumber` | `int` | 1-basierte Zeilennummer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InputSetDecl(String name, String parentSetName, int priority, boolean consumesInput, boolean blocking, List<VJavaInputAst.ActionBindingDecl> actions, String sourceFile, int lineNumber)` | Validiert Felder und kopiert die Aktionsliste defensiv. | `name`<br>`parentSetName`<br>`priority`<br>`consumesInput`<br>`blocking`<br>`actions`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String parentSetName()` | – | – | – | – |
| `int priority()` | – | – | – | – |
| `boolean consumesInput()` | – | – | – | – |
| `boolean blocking()` | – | – | – | – |
| `List<VJavaInputAst.ActionBindingDecl> actions()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaInputAst.TriggerProfileDecl`

```text
static final record VJavaInputAst.TriggerProfileDecl implements VJavaInputAst.InputDeclaration
```

Deklarativer `trigger_profile`-Block für DualSense Adaptive Trigger.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Profilname |
| `trigger` | `String` | Ziel-Trigger (`L2` oder `R2`) |
| `mode` | `String` | Effektmodus (`off`, `feedback`, `weapon`, `vibration`, `slope_feedback`) |
| `startZone` | `int` | Startzone |
| `endZone` | `int` | Endzone |
| `force` | `int` | Kraft / Startkraft |
| `endForce` | `int` | Endkraft für `slope_feedback` |
| `amplitude` | `int` | Vibrationsamplitude |
| `frequency` | `int` | Vibrationsfrequenz in Hz |
| `boundAction` | `String` | optional verknüpfter Aktionsname (`null`, falls nicht gebunden) |
| `sourceFile` | `String` | logische Quelldatei |
| `lineNumber` | `int` | 1-basierte Zeilennummer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TriggerProfileDecl(String name, String trigger, String mode, int startZone, int endZone, int force, int endForce, int amplitude, int frequency, String boundAction, String sourceFile, int lineNumber)` | Validiert Basisdaten des Trigger-Profils. | `name`<br>`trigger`<br>`mode`<br>`startZone`<br>`endZone`<br>`force`<br>`endForce`<br>`amplitude`<br>`frequency`<br>`boundAction`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String trigger()` | – | – | – | – |
| `String mode()` | – | – | – | – |
| `int startZone()` | – | – | – | – |
| `int endZone()` | – | – | – | – |
| `int force()` | – | – | – | – |
| `int endForce()` | – | – | – | – |
| `int amplitude()` | – | – | – | – |
| `int frequency()` | – | – | – | – |
| `String boundAction()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaInputDslParser`

```text
final class VJavaInputDslParser
```

Parser und statischer Typ-/Konfliktprüfer für die `.vjava`-Input-DSL (`input_set`, `combo`, `trigger_profile`, `#2445`). Erkennt insbesondere undefinierte Aktionsnamen, fehlende Eltern-Sets sowie zirkuläre Action-Layer-Vererbung mit dem Diagnosecode `{@value #CODE_UNDEFINED_OR_CYCLE}`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TOP_LEVEL_KEYWORDS` | `Set<String>` | – | Top-Level-Schlüsselwörter der Input-DSL. |
| `CODE_TYPE_OR_RANGE` | `String` | `"KGY-INP-101"` | Fehlercode für Typ- oder Wertebereichsfehler. |
| `CODE_DUPLICATE_DECL` | `String` | `"KGY-INP-102"` | Code für doppelte Deklarationsnamen. |
| `CODE_CONTROL_CONFLICT` | `String` | `"KGY-INP-103"` | Warnungscode bei Doppelbelegung desselben Steuerelements in einem Set. |
| `CODE_UNDEFINED_OR_CYCLE` | `String` | `"KGY-INP-104"` | Fehlercode für undefinierte Aktionen, fehlende Eltern-Sets oder zirkuläre Action-Layer. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isTopLevelKeyword(String keyword)` | Prüft, ob ein Top-Level-Schlüsselwort eine Input-DSL-Deklaration einleitet. | `keyword`: erstes Wort einer Zeile | `true` für `input_set`, `combo`, `trigger_profile` | – |
| `static List<VJavaInputAst.InputDeclaration> parse(String sourceFile, String source)` | Parst ausschließlich Input-DSL-Deklarationen aus einem Quelltext. | `sourceFile`: logischer Dateiname<br>`source`: Quelltext | Liste geparster Deklarationen | `VJavaParseException`: bei Syntaxfehlern |
| `static int blockEnd(List<VJavaLexer.Token> tokens, int start)` | Ermittelt das Blockende hinter einem bei `start` beginnenden Top-Level-Block. | `tokens`: Tokenliste<br>`start`: Startindex (Kopfzeile) | exklusiver Endindex hinter dem Block | – |
| `static VJavaInputAst.InputDeclaration parseDeclaration(List<VJavaLexer.Token> tokens)` | Parst eine einzelne Input-DSL-Deklaration samt Block-Tokens. | `tokens`: Kopfzeile und optionaler `INDENT`..`DEDENT`-Block | geparste Deklaration | – |
| `static List<VJavaInputDslParser.Diagnostic> validate(List<VJavaInputAst.InputDeclaration> declarations)` | Validiert statische Typen, Wertebereiche, Konflikte, undefinierte Aktionsnamen und zirkuläre Action-Layer-Referenzen über eine Liste von Deklarationen. | `declarations`: alle Deklarationen (z. B. eines Projekts) | Liste aller Diagnosen | – |
| `static VJavaInputDslParser.CompiledInputConfig compile(String sourceFile, String source)` | Validiert und kompiliert einen Quelltext direkt in `InputActionSet`, `InputActionLayer` und `AdaptiveTriggerProfile`. | `sourceFile`: logischer Dateiname<br>`source`: Quelltext | kompiliertes Konfigurationsobjekt inklusive Diagnosen | – |
| `static VJavaInputDslParser.CompiledInputConfig compile(List<VJavaInputAst.InputDeclaration> declarations)` | Validiert und kompiliert bereits geparste Input-Deklarationen in Laufzeit-Objekte. | `declarations`: Deklarationsliste | kompiliertes Konfigurationsobjekt inklusive Diagnosen | – |

## `VJavaInputDslParser.CompiledInputConfig`

```text
static final record VJavaInputDslParser.CompiledInputConfig
```

Kompiliertes Ergebnis aus geparsten und validierten Input-DSL-Deklarationen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sets` | `Map<String, InputActionSet>` | kompilierte Wurzel-`InputActionSet`s nach Namen |
| `layers` | `Map<String, InputActionLayer>` | kompilierte abgeleitete `InputActionLayer` nach Namen |
| `triggerProfiles` | `Map<String, AdaptiveTriggerProfile>` | kompilierte `AdaptiveTriggerProfile`s nach Namen |
| `combos` | `List<VJavaInputAst.ComboDecl>` | kompilierte Combo-Definitionen |
| `diagnostics` | `List<VJavaInputDslParser.Diagnostic>` | alle statischen Diagnosen (Fehler und Warnungen) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CompiledInputConfig(Map<String, InputActionSet> sets, Map<String, InputActionLayer> layers, Map<String, AdaptiveTriggerProfile> triggerProfiles, List<VJavaInputAst.ComboDecl> combos, List<VJavaInputDslParser.Diagnostic> diagnostics)` | Kopiert Sammlungen unveränderlich. | `sets`<br>`layers`<br>`triggerProfiles`<br>`combos`<br>`diagnostics` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean hasErrors()` | Prüft, ob mindestens ein `DiagnosticSeverity#ERROR` vorliegt. | – | `true` bei Fehlern | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, InputActionSet> sets()` | – | – | – | – |
| `Map<String, InputActionLayer> layers()` | – | – | – | – |
| `Map<String, AdaptiveTriggerProfile> triggerProfiles()` | – | – | – | – |
| `List<VJavaInputAst.ComboDecl> combos()` | – | – | – | – |
| `List<VJavaInputDslParser.Diagnostic> diagnostics()` | – | – | – | – |

## `VJavaInputDslParser.Diagnostic`

```text
static final record VJavaInputDslParser.Diagnostic
```

Strukturierte Diagnose der Input-DSL-Prüfung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `severity` | `VJavaInputDslParser.DiagnosticSeverity` | Schweregrad |
| `code` | `String` | stabiler Diagnosecode (z. B. `{@value #CODE_UNDEFINED_OR_CYCLE}`) |
| `message` | `String` | verständliche Fehlermeldung |
| `sourceFile` | `String` | Quelldatei |
| `lineNumber` | `int` | 1-basierte Zeilennummer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Diagnostic(VJavaInputDslParser.DiagnosticSeverity severity, String code, String message, String sourceFile, int lineNumber)` | Normalisiert optionale Zeichenketten. | `severity`<br>`code`<br>`message`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VJavaInputDslParser.DiagnosticSeverity severity()` | – | – | – | – |
| `String code()` | – | – | – | – |
| `String message()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaInputDslParser.DiagnosticSeverity`

```text
static final enum VJavaInputDslParser.DiagnosticSeverity
```

Schweregrad einer Input-DSL-Diagnose.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ERROR` | Kompilierung oder Validierung blockierender Fehler. |
| `WARNING` | Nicht-fataler Hinweis (z. B. Doppelbelegung einer Taste). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaInputDslParser.DiagnosticSeverity[] values()` | – | – | – | – |
| `static VJavaInputDslParser.DiagnosticSeverity valueOf(String name)` | – | `name` | – | – |

## `VJavaLexer`

```text
final class VJavaLexer
```

Line- and indentation-aware lexer for KAGAYAKI `.vjava` hybrid scripts. Separates indentation-based Visual Novel script lines from embedded native Java blocks delimited by `@->{ ... }<<` (optionally preceded by `:: Kode für VN: ...`). Inside `@->{ ... }<<`, Java braces `{}` inside classes, methods, strings, text blocks, character literals, and comments are preserved verbatim without prematurely terminating the block.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `AUDIO_DSL_TOP_LEVEL_KEYWORDS` | `Set<String>` | – | Top-Level-Schlüsselwörter der Adaptive-Music-/DSP-Graph-DSL (`#2025`). |
| `AUDIO_DSL_KEYWORDS` | `Set<String>` | – | Alle Schlüsselwörter der Audio-DSL inklusive der verschachtelten Deklarationen `state`, `transition` und `stinger` (`#2025`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<VJavaLexer.DslWord> splitDslWords(String lineText)` | Zerlegt eine (kommentarbereinigte) Audio-DSL-Zeile in Wörter: Bezeichner/Zahlen, Strings in doppelten Anführungszeichen (mit `\`-Escapes), den Pfeil `->` und einen abschließenden Doppelpunkt `:` als eigene Tokens (`#2025`). | `lineText`: Zeilentext ohne Einrückung | Wortliste in Quellreihenfolge | `IllegalArgumentException`: bei nicht geschlossenem String |
| `static List<VJavaLexer.Token> tokenize(Path file)` | Reads and tokenizes a `.vjava` file from disk; the encoding is detected by `SourceDecoder`. | `file`: path to the `.vjava` script file | immutable list of tokens ending with `TokenType#EOF` | `IOException`: if reading the file fails or its encoding is not recognized<br>`VJavaParseException`: if lexical or indentation rules are violated |
| `static List<VJavaLexer.Token> tokenize(String source, String sourceFile)` | Tokenizes raw `.vjava` source text into indentation-aware tokens. | `source`: raw script source text<br>`sourceFile`: logical source file path or name for diagnostics | immutable list of tokens ending with `TokenType#EOF` | `VJavaParseException`: if indentation alignment or Java block delimiters are invalid |

## `VJavaLexer.DslWord`

```text
static final record VJavaLexer.DslWord
```

Wort-Token einer Audio-DSL-Zeile mit exakter Position innerhalb des Zeilentexts (`#2025`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `text` | `String` | Lexem (Strings inklusive Anführungszeichen) |
| `startOffset` | `int` | 0-basierter Startindex im Zeilentext (inklusive) |
| `endOffset` | `int` | 0-basierter Endindex im Zeilentext (exklusive) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DslWord(String text, int startOffset, int endOffset)` | – | `text`<br>`startOffset`<br>`endOffset` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String text()` | – | – | – | – |
| `int startOffset()` | – | – | – | – |
| `int endOffset()` | – | – | – | – |

## `VJavaLexer.Token`

```text
static final class VJavaLexer.Token
```

Immutable lexical token produced by `VJavaLexer`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Token(VJavaLexer.TokenType type, String sourceFile, int lineNumber, int indentColumns, String text, String description, String code)` | Creates a new `Token`. | `type`: token category<br>`sourceFile`: source file path or identifier<br>`lineNumber`: 1-based starting line number<br>`indentColumns`: leading space column count<br>`text`: normalized VN line text (or header text for Java blocks)<br>`description`: optional description extracted from `:: Kode für VN: ...`<br>`code`: verbatim inner Java code for `TokenType#JAVA_BLOCK`, else `""` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VJavaLexer.TokenType type()` | Returns the token category. | – | token category | – |
| `String sourceFile()` | Returns the source file identifier. | – | source file identifier | – |
| `int lineNumber()` | Returns the 1-based line number where this token starts. | – | 1-based line number | – |
| `int indentColumns()` | Returns the leading indentation column count. | – | leading indentation column count | – |
| `String text()` | Returns the trimmed line text (excluding indentation and trailing comments). | – | trimmed line text | – |
| `String description()` | Returns the optional Java block description from :: ... @-&gt;&#123; . | – | optional Java block description | – |
| `String code()` | Returns the verbatim inner Java source for `TokenType#JAVA_BLOCK` tokens. | – | verbatim inner Java source | – |
| `boolean equals(Object obj)` | – | `obj` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |

## `VJavaLexer.TokenType`

```text
static final enum VJavaLexer.TokenType
```

Token categories emitted by `VJavaLexer`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INDENT` | Increases indentation block depth. |
| `DEDENT` | Decreases indentation block depth back to a prior stack level. |
| `LINE` | Single logical Visual Novel script line (with trailing comments stripped). |
| `JAVA_BLOCK` | Native Java block delimited by `@->{ ... }<<`. |
| `EOF` | Synthetic end-of-file marker. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaLexer.TokenType[] values()` | – | – | – | – |
| `static VJavaLexer.TokenType valueOf(String name)` | – | `name` | – | – |

## `VJavaLiterate`

```text
final class VJavaLiterate
```

Literate Programmierung (`#1165`): sammelt die `` ```vjava ``-Codeblöcke eines Markdown-Designdokuments zu einem Modul und übersetzt es mit dem typisierten vJava-Kern.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String extractModule(String markdown)` | Liefert den zusammengeführten Modulquelltext aller `` ```vjava ``-Blöcke in Dokumentreihenfolge. | `markdown`: Markdown-Quelltext | Modulquelltext, leer wenn kein Block vorhanden ist | – |
| `static VJavaTypeChecker.Result compile(String fileName, String markdown)` | Übersetzt den Modulquelltext aus einem Markdown-Dokument. | `fileName`: Dateiname für Diagnosen<br>`markdown`: Markdown-Quelltext | geprüftes Modul | – |

## `VJavaLocalizationBridge`

```text
final class VJavaLocalizationBridge
```

Bridges parsed `VJavaAst.ProjectAst` translation blocks and dialogue/screen AST nodes into the AST-free `LocalizationManager` in `de.swfdtf.state`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void indexProject(LocalizationManager manager, VJavaAst.ProjectAst project)` | Indexes all `VJavaAst.TranslateBlock` entries from `project` into `manager`. | `manager`: target localization manager (must not be `null`)<br>`project`: parsed project AST (must not be `null`) | – | `NullPointerException`: if `manager` or `project` is `null` |
| `static List<LocalizationManager.TranslationBlock> toTranslationBlocks(VJavaAst.ProjectAst project)` | Converts all `VJavaAst.TranslateBlock` entries from `project` into immutable AST-free `LocalizationManager.TranslationBlock` instances. | `project`: parsed project AST (must not be `null`) | immutable list of converted translation blocks | `NullPointerException`: if `project` is `null` |
| `static String extractTranslationTemplate(VJavaAst.ProjectAst project, String targetLanguage)` | Scans all `VJavaAst.LabelNode` dialogue lines, `VJavaAst.MenuStatement` choices (and captions), `VJavaAst.InputStatement` prompts, and `VJavaAst.ScreenDef` UI texts in `project` and generates valid `.vjava` `translate <targetLanguage> <id>:` blocks ready for translation and clean re-parsing by `VJavaParser`. | `project`: parsed project AST to scan<br>`targetLanguage`: target language identifier for generated `translate` headers | formatted `.vjava` translation template script | `NullPointerException`: if `project` or `targetLanguage` is `null`<br>`IllegalArgumentException`: if `targetLanguage` is blank |

## `VJavaLoopUnroller`

```text
final class VJavaLoopUnroller
```

Entrollt in `@hot`-Funktionen Zählschleifen fester Länge (`#1124`): `var i = 0`, `while i < N:`, letzte Anweisung `i = i + 1`. Der Zähler wird je Kopie durch seine Konstante ersetzt, sodass Indexrechnungen und Fallunterscheidungen anschließend vom `VJavaSsaOptimizer` gefaltet werden (Multiplikationen in Indizes entfallen). Schleifen mit mehr als `{@value #MAX_TRIPS}` Durchläufen oder mit Deklarationen im Rumpf bleiben erhalten.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_TRIPS` | `int` | `16` | Höchste entrollte Durchlaufzahl. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCoreAst.ModuleUnit unroll(VJavaCoreAst.ModuleUnit unit)` | Entrollt alle geeigneten Schleifen. | `unit`: Modul | umgeschriebenes Modul | – |

## `VJavaMemberCompletion`

```text
final class VJavaMemberCompletion
```

Typabhängige Member-Vervollständigung am Cursor (`#1172`): nach `player.pos.` liefert sie die Felder des Typs von `player.pos` und die Funktionen, deren erster Parameter diesen Typ hat. Verfahren: Der Empfängerausdruck wird als `let __probe = <Ausdruck>` an das Modul angehängt, der Typchecker bestimmt seinen Typ. Die Cursorzeile selbst wird vorher entfernt, weil sie meist unvollständig ist. Befindet sich der Empfänger in einer lokalen Variablen, schlägt die Probe fehl und es gibt keine Vorschläge.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> complete(String source, int offset)` | Liefert die Vorschläge nach dem Punkt an `offset`, z. B. `x: Float`. | `source`: Modulquelltext mit dem Cursor<br>`offset`: Cursorposition (Zeichenindex direkt nach dem Punkt) | Vorschläge in Deklarationsreihenfolge, Felder zuerst; leer wenn nichts ermittelbar | – |

## `VJavaMermaidExport`

```text
final class VJavaMermaidExport
```

Mermaid-Export des SSA-IR (`#1168`): erzeugt `flowchart TD` und `stateDiagram-v2` aus den Basisblöcken einer Funktion. Zustände sind die Blöcke, Übergänge die Sprungkanten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String flowchart(VJavaSsaIr.Function fn)` | Liefert den Flussdiagramm-Export einer Funktion. | `fn`: Funktion im SSA-IR | Mermaid-Dokument mit `flowchart TD` | – |
| `static String stateDiagram(VJavaSsaIr.Function fn)` | Liefert den Zustandsdiagramm-Export einer Funktion. | `fn`: Funktion im SSA-IR | Mermaid-Dokument mit `stateDiagram-v2` | – |

## `VJavaModuleSystem`

```text
final class VJavaModuleSystem
```

Modulares Import- und Sichtbarkeitssystem der vJava-Kernsprache (`#1024`). Jede `ModuleUnit` ist ein Modul (`module a.b`). Symbole sind standardmäßig modulprivat und werden über `pub`/`export def …` oder `export a, b` veröffentlicht. Importe sind entweder Namensraum-Importe (`import a.b [as x]` → Zugriff `x.f`) oder selektiv (`from a.b import f, g as h`). Der Linker erkennt Zyklen (`Code#CYCLIC_MODULE_IMPORT`), unbekannte Module, Doppeldeklarationen und Zugriffe auf nicht exportierte Symbole (`Code#SYMBOL_NOT_EXPORTED`) und liefert die Module in topologischer Reihenfolge (Abhängigkeiten zuerst).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaModuleSystem.LinkResult linkScriptFiles(List<VJavaAst.ScriptFileAst> files)` | Linkt die Kerndeklarationen mehrerer geparster `.vjava`-Dateien (Dateien ohne Kerndeklarationen werden übersprungen). | `files`: geparste Skriptdateien | Link-Ergebnis | – |
| `static VJavaModuleSystem.LinkResult link(List<VJavaCoreAst.ModuleUnit> units)` | Linkt Moduleinheiten: Symboltabellen, Exporte, Importe, Zyklenerkennung und topologische Sortierung. | `units`: Moduleinheiten | Link-Ergebnis | – |
| `static List<String> dependenciesOf(VJavaCoreAst.ModuleUnit unit)` | Liefert die direkten Modulabhängigkeiten einer Einheit (Importreihenfolge, ohne Duplikate). | `unit`: Moduleinheit | Modulnamen | – |

## `VJavaModuleSystem.LinkedModule`

```text
static final class VJavaModuleSystem.LinkedModule
```

Gelinktes Modul mit aufgelösten Importen und Sichtbarkeiten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Liefert den Modulnamen. | – | Name | – |
| `VJavaCoreAst.ModuleUnit unit()` | Liefert die Übersetzungseinheit. | – | Einheit | – |
| `boolean exports(String name)` | Prüft, ob ein eigenes Symbol exportiert ist. | `name`: Symbolname | `true`, wenn exportiert | – |
| `Set<String> exportedNames()` | Liefert die Namen aller exportierten Symbole (sortiert). | – | Exportnamen | – |
| `Map<String, VJavaModuleSystem.SymbolRef> ownValues()` | Liefert die eigenen Wertsymbole des Moduls. | – | Name → Symbol | – |
| `Map<String, VJavaModuleSystem.SymbolRef> ownTypes()` | Liefert die eigenen Typsymbole des Moduls. | – | Name → Symbol | – |
| `boolean isNamespace(String alias)` | Prüft, ob `alias` ein Namensraum-Import ist. | `alias`: Alias | `true`, wenn Namensraum | – |
| `VJavaModuleSystem.Lookup lookupValue(String name)` | Löst einen unqualifizierten Wertnamen im Modulgültigkeitsbereich auf (eigene Symbole vor Importen). | `name`: Name | Ergebnis | – |
| `VJavaModuleSystem.Lookup lookupType(String name)` | Löst einen unqualifizierten Typnamen auf. | `name`: Typname | Ergebnis | – |
| `VJavaModuleSystem.Lookup lookupQualifiedValue(String alias, String name)` | Löst `alias.name` über einen Namensraum-Import auf und prüft die Sichtbarkeit. | `alias`: Namensraum-Alias<br>`name`: Symbolname | Ergebnis (`Code#SYMBOL_NOT_EXPORTED` bei privaten Symbolen) | – |
| `VJavaModuleSystem.Lookup lookupQualifiedType(String alias, String name)` | Löst einen qualifizierten Typnamen `alias.Type` auf. | `alias`: Namensraum-Alias<br>`name`: Typname | Ergebnis | – |

## `VJavaModuleSystem.LinkResult`

```text
static final record VJavaModuleSystem.LinkResult
```

Ergebnis des Linkens.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `modules` | `List<VJavaModuleSystem.LinkedModule>` | Module in topologischer Reihenfolge (Abhängigkeiten zuerst) |
| `diagnostics` | `List<VJavaDiagnostic>` | Diagnosen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LinkResult(List<VJavaModuleSystem.LinkedModule> modules, List<VJavaDiagnostic> diagnostics)` | Kopiert die Listen. | `modules`: Module<br>`diagnostics`: Diagnosen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean hasErrors()` | Prüft auf Fehler. | – | `true`, wenn mindestens ein Fehler vorliegt | – |
| `VJavaModuleSystem.LinkedModule module(String name)` | Sucht ein Modul per Name. | `name`: Modulname | Modul oder `null` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<VJavaModuleSystem.LinkedModule> modules()` | – | – | – | – |
| `List<VJavaDiagnostic> diagnostics()` | – | – | – | – |

## `VJavaModuleSystem.Lookup`

```text
static final record VJavaModuleSystem.Lookup
```

Ergebnis einer Namensauflösung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `symbol` | `VJavaModuleSystem.SymbolRef` | gefundenes Symbol oder `null` |
| `error` | `VJavaDiagnostic.Code` | Fehlercode oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Lookup(VJavaModuleSystem.SymbolRef symbol, VJavaDiagnostic.Code error)` | – | `symbol`<br>`error` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean found()` | Prüft, ob ein Symbol gefunden wurde. | – | `true` bei Erfolg | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VJavaModuleSystem.SymbolRef symbol()` | – | – | – | – |
| `VJavaDiagnostic.Code error()` | – | – | – | – |

## `VJavaModuleSystem.SymbolKind`

```text
static final enum VJavaModuleSystem.SymbolKind
```

Art eines Modulsymbols.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FUNCTION` | Funktion (`def`/`async def`). |
| `VALUE` | Modulkonstante oder -variable (`let`/`var`). |
| `CONSTRUCTOR` | Record-/Struct-Konstruktor. |
| `VARIANT` | Enum-Variante. |
| `TYPE` | Typname (Record, Struct, Enum). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaModuleSystem.SymbolKind[] values()` | – | – | – | – |
| `static VJavaModuleSystem.SymbolKind valueOf(String name)` | – | `name` | – | – |

## `VJavaModuleSystem.SymbolRef`

```text
static final record VJavaModuleSystem.SymbolRef
```

Aufgelöstes Symbol.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `module` | `String` | definierendes Modul |
| `name` | `String` | Symbolname im definierenden Modul |
| `kind` | `VJavaModuleSystem.SymbolKind` | Art |
| `declaration` | `Object` | Deklaration (`Decl` oder `VariantDecl`) |
| `ownerType` | `String` | besitzender Enum-Typ bei Varianten, sonst `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SymbolRef(String module, String name, VJavaModuleSystem.SymbolKind kind, Object declaration, String ownerType)` | – | `module`<br>`name`<br>`kind`<br>`declaration`<br>`ownerType` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String key()` | Liefert den global eindeutigen Schlüssel `modul::name`. | – | Schlüssel | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String module()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `VJavaModuleSystem.SymbolKind kind()` | – | – | – | – |
| `Object declaration()` | – | – | – | – |
| `String ownerType()` | – | – | – | – |

## `VJavaOption`

```text
final record VJavaOption
```

Ergebnis von `.get?(index)` im Ausdrucks-Evaluator (`#1072`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `present` | `boolean` | ob ein Wert vorhanden ist |
| `value` | `Object` | Wert (bei `Option.None` `null`) |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NONE` | `VJavaOption` | – | Der leere Wert `Option.None`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VJavaOption(boolean present, Object value)` | – | `present`<br>`value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean present()` | – | – | – | – |
| `Object value()` | – | – | – | – |

## `VJavaPackageResolver`

```text
final class VJavaPackageResolver
```

SemVer-Paket-Resolver mit Backtracking und reproduzierbarem `vjava.lock` (`#1068`). Kommandozeile: `VJavaPackageResolver <manifest.json>`; das Manifest hat die Form `{"dependencies": {"a": "^1.0"}, "packages": {"a": {"1.2.0": {"b": "~1.4"}}}}`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LOCK_FILE` | `String` | `"vjava.lock"` | Name der Lock-Datei. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean satisfies(VJavaPackageResolver.Version version, String constraint)` | Prüft, ob eine Version eine Einschränkung erfüllt (`*`, `^`, `~`, `>=`, exakt). | `version`: Version<br>`constraint`: Einschränkung | `true`, wenn erfüllt | `IllegalArgumentException`: bei ungültiger Einschränkung |
| `static VJavaPackageResolver.Resolution resolve(Map<String, String> dependencies, Map<String, Map<String, Map<String, String>>> packages)` | Löst die Abhängigkeiten auf; neuere Versionen werden zuerst probiert. | `dependencies`: direkte Abhängigkeiten<br>`packages`: Paket → Version → Abhängigkeiten | Auflösung | – |
| `static String lockFile(Map<String, VJavaPackageResolver.Version> versions, Map<String, Map<String, Map<String, String>>> packages)` | Erzeugt den deterministischen Inhalt der Lock-Datei. | `versions`: gewählte Versionen<br>`packages`: Paketindex | JSON mit Abhängigkeitsgraph | – |
| `static int run(String[] args, PrintStream out, PrintStream err)` | Führt die Auflösung aus und schreibt `{@value #LOCK_FILE}` neben das Manifest. | `args`: Pfad des Manifests<br>`out`: Standardausgabe<br>`err`: Fehlerausgabe | 0 bei Erfolg, 1 bei Konflikt, 2 bei Aufruf- oder Lesefehler | – |
| `static void main(String[] args)` | Einstiegspunkt; beendet die JVM mit dem Code von `run`. | `args`: Pfad des Manifests | – | – |

## `VJavaPackageResolver.Resolution`

```text
static final record VJavaPackageResolver.Resolution
```

Ergebnis der Auflösung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `versions` | `Map<String, VJavaPackageResolver.Version>` | gewählte Versionen (leer bei Konflikt) |
| `conflict` | `String` | Konfliktkette oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Resolution(Map<String, VJavaPackageResolver.Version> versions, String conflict)` | – | `versions`<br>`conflict` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean successful()` | Meldet Erfolg. | – | `true` ohne Konflikt | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, VJavaPackageResolver.Version> versions()` | – | – | – | – |
| `String conflict()` | – | – | – | – |

## `VJavaPackageResolver.Version`

```text
static final record VJavaPackageResolver.Version implements Comparable<VJavaPackageResolver.Version>
```

Semantische Version.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `major` | `int` | Hauptversion |
| `minor` | `int` | Nebenversion |
| `patch` | `int` | Patchstand |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Version(int major, int minor, int patch)` | – | `major`<br>`minor`<br>`patch` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaPackageResolver.Version parse(String text)` | Liest `x[.y[.z]]`. | `text`: Text | Version | `IllegalArgumentException`: bei ungültigem Format |
| `int compareTo(VJavaPackageResolver.Version o)` | – | `o` | – | – |
| `String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int major()` | – | – | – | – |
| `int minor()` | – | – | – | – |
| `int patch()` | – | – | – | – |

## `VJavaParseException`

```text
class VJavaParseException extends KagayakiException
```

Unchecked exception thrown when lexical analysis, indentation validation, or syntax parsing of a `.vjava` script fails.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VJavaParseException(String sourceFile, int lineNumber, String message)` | Creates a parse exception with source location context. | `sourceFile`: path or identifier of the `.vjava` source file<br>`lineNumber`: 1-based line number where the error occurred<br>`message`: human-readable diagnostic description | – |
| `VJavaParseException(String sourceFile, int lineNumber, String message, Throwable cause)` | Creates a parse exception with source location context and an underlying cause. | `sourceFile`: path or identifier of the `.vjava` source file<br>`lineNumber`: 1-based line number where the error occurred<br>`message`: human-readable diagnostic description<br>`cause`: underlying cause | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String formatDiagnosticWithCaret(String sourceLine, int column)` | Formats the parse error together with the source snippet line and a `^` column pointer (`#0988`). | `sourceLine`: source text of the failing line (nullable)<br>`column`: 1-based column position on the line (`>= 1`) | multi-line diagnostic with file, line, source snippet, and `^` pointer | – |
| `String getSourceFile()` | Returns the source file name or relative path associated with this error. | – | source file identifier (never `null`) | – |
| `int getLineNumber()` | Returns the 1-based line number where the error was detected. | – | 1-based line number (or `<= 0` if unknown) | – |

## `VJavaParser`

```text
final class VJavaParser
```

Recursive-descent parser converting `VJavaLexer.Token` streams into `VJavaAst.ScriptFileAst`. Supports all KAGAYAKI `.vjava` top-level declarations (`define`, `default`, `$`, `image`, `layeredimage`, `transform`, `screen`, `translate`, `label`, and native `@->{ ... }<<` blocks) as well as full label statement trees.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaAst.ScriptFileAst parse(Path filePath)` | Reads, lexes, and parses a `.vjava` file from disk. | `filePath`: path to the `.vjava` file | parsed `ScriptFileAst` | `IOException`: if reading the file fails<br>`VJavaParseException`: if lexing or parsing fails |
| `static VJavaAst.ScriptFileAst parse(Path filePath, String source)` | Lexes and parses raw `.vjava` source text for the given logical path. | `filePath`: path representing the script file<br>`source`: raw `.vjava` script text | parsed `ScriptFileAst` | `VJavaParseException`: if lexing or parsing fails |
| `static VJavaAst.ScriptFileAst parse(Path filePath, String source, String targetId)` | Wie `parse(Path, String)`, wertet vorher alle `@platform(...) { ... }`-Blöcke für das Ziel aus (`#5461`); Blöcke fremder Ziele erreichen weder Parser noch Bytecode-Compiler. | `filePath`: path representing the script file<br>`source`: raw `.vjava` script text<br>`targetId`: target id such as `web-wasm32` | parsed `ScriptFileAst` | `VJavaParseException`: if lexing or parsing fails<br>`IllegalArgumentException`: if a `@platform` block is malformed |
| `static VJavaAst.ScriptFileAst parse(List<VJavaLexer.Token> tokens)` | Parses a token list produced by `VJavaLexer`, inferring the file path from the tokens. | `tokens`: list of lexer tokens | parsed `ScriptFileAst` | `VJavaParseException`: if syntax rules are violated |
| `static VJavaAst.ScriptFileAst parse(Path filePath, List<VJavaLexer.Token> tokens)` | Parses a token list produced by `VJavaLexer` into a `ScriptFileAst`. | `filePath`: file path recorded on the resulting `ScriptFileAst`<br>`tokens`: token stream emitted by `VJavaLexer` | parsed `ScriptFileAst` | `VJavaParseException`: if syntax rules are violated |

## `VJavaPhysicsAst`

```text
final class VJavaPhysicsAst
```

Unveränderliches AST-Modell der Physik-Annotationen in `.vjava`-Skripten (`#3644`). Hybride Syntax: Annotationszeilen (ein `@Name` bzw. `@Name(arg=wert, ...)` je Zeile) stehen direkt vor einer `body <Name>`-Zeile auf oberster Ebene: &#64;Rigidbody(mass=5.0) &#64;BoxCollider(size=\[1,2,1\]) &#64;Trigger body Crate

## `VJavaPhysicsAst.Annotation`

```text
static final record VJavaPhysicsAst.Annotation
```

Eine Annotation mit benannten Argumenten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Annotationsname ohne `@` |
| `arguments` | `Map<String, Object>` | Argumente in Schreibreihenfolge; Werte sind `Double`, `Boolean`, `String` oder `List<Double>` |
| `lineNumber` | `int` | 1-basierte Zeilennummer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Annotation(String name, Map<String, Object> arguments, int lineNumber)` | Validiert und kopiert die Argumente defensiv. | `name`<br>`arguments`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double number(String key, double fallback)` | Zahlenargument. | `key`: Argumentname<br>`fallback`: Wert, falls nicht angegeben | Zahl | – |
| `boolean flag(String key, boolean fallback)` | Wahrheitswert-Argument. | `key`: Argumentname<br>`fallback`: Wert, falls nicht angegeben | Wahrheitswert | – |
| `Optional<List<Double>> numbers(String key)` | Zahlenlisten-Argument. | `key`: Argumentname | Liste oder leer | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `Map<String, Object> arguments()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaPhysicsAst.BodyDecl`

```text
static final record VJavaPhysicsAst.BodyDecl
```

Deklarierter Physik-Körper.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Körpername |
| `annotations` | `List<VJavaPhysicsAst.Annotation>` | Annotationen in Schreibreihenfolge |
| `sourceFile` | `String` | logische Quelldatei |
| `lineNumber` | `int` | 1-basierte Zeilennummer der ersten Annotation |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BodyDecl(String name, List<VJavaPhysicsAst.Annotation> annotations, String sourceFile, int lineNumber)` | Validiert und kopiert die Annotationen defensiv. | `name`<br>`annotations`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<VJavaPhysicsAst.Annotation> find(String annotationName)` | Sucht eine Annotation. | `annotationName`: Name ohne `@` | Annotation, falls vorhanden | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `List<VJavaPhysicsAst.Annotation> annotations()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaPhysicsDslParser`

```text
final class VJavaPhysicsDslParser
```

Parser und semantische Prüfung der Physik-Annotationen (`@Rigidbody`, `@BoxCollider`, `@SphereCollider`, `@CapsuleCollider`, `@Trigger`) vor `body <Name>` (`#3644`). Der Parser arbeitet zeilenweise auf dem Quelltext einer Deklaration (Annotationszeilen, dann die `body`-Zeile). `VJavaParser` ruft ihn für Deklarationen auf oberster Ebene auf und legt sie als `VJavaAst.CoreDeclaration` mit Schlüsselwort `body` ab; das Lowering auf den `PhysicsWorld`-Builder übernimmt `de.swfdtf.physics.PhysicsBodyCompiler`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BODY_KEYWORD` | `String` | `"body"` | Schlüsselwort der Deklarationszeile. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isTopLevelStart(String lineText)` | Prüft, ob eine Zeile eine Physik-Deklaration einleitet. | `lineText`: Zeilentext (ohne Einrückung) | `true` bei bekannter Annotation oder `body`-Schlüsselwort | – |
| `static boolean isAnnotationLine(String lineText)` | Prüft, ob eine Zeile eine Annotationszeile ist. | `lineText`: Zeilentext | `true` bei `@Name...` | – |
| `static List<VJavaPhysicsAst.BodyDecl> parse(String sourceFile, String source)` | Parst alle Physik-Deklarationen eines Quelltexts (nur diese Zeilen; andere Zeilen werden ignoriert). | `sourceFile`: logische Quelldatei<br>`source`: Quelltext | Deklarationen in Dateireihenfolge | – |
| `static VJavaPhysicsAst.BodyDecl parseDeclaration(String sourceFile, String source, int firstLine)` | Parst und prüft eine einzelne Deklaration. | `sourceFile`: logische Quelldatei<br>`source`: Annotationszeilen gefolgt von der `body`-Zeile<br>`firstLine`: 1-basierte Zeilennummer der ersten Zeile | Deklaration | `VJavaParseException`: bei Syntax- oder Semantikfehlern |

## `VJavaQuasiQuotes`

```text
final class VJavaQuasiQuotes
```

Parserplugins der Quasi-Quotes `path"..."`, `regex"..."` und `color"..."` (`#1117`): Sie prüfen das Literal zur Übersetzungszeit und liefern ein konstantes Objekt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isPrefix(String word)` | Prüft, ob ein Bezeichner ein Quasi-Quote-Präfix ist. | `word`: Bezeichner | `true` bei `path`, `regex` oder `color` | – |
| `static Object compile(String prefix, String text)` | Übersetzt ein Literal in sein konstantes Objekt. | `prefix`: Präfix<br>`text`: Inhalt zwischen den Anführungszeichen (unverändert) | `SvgPath`, `Pattern` oder `Color` | `QuoteError`: bei fehlerhaftem Inhalt |

## `VJavaQuasiQuotes.Color`

```text
static final record VJavaQuasiQuotes.Color
```

Konstante Farbe mit 8 Bit je Kanal.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `red` | `int` | Rot |
| `green` | `int` | Grün |
| `blue` | `int` | Blau |
| `alpha` | `int` | Deckkraft |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Color(int red, int green, int blue, int alpha)` | – | `red`<br>`green`<br>`blue`<br>`alpha` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int red()` | – | – | – | – |
| `int green()` | – | – | – | – |
| `int blue()` | – | – | – | – |
| `int alpha()` | – | – | – | – |

## `VJavaQuasiQuotes.PathSegment`

```text
static final record VJavaQuasiQuotes.PathSegment
```

Ein Zeichenbefehl eines SVG-Pfads.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `command` | `char` | Befehlsbuchstabe |
| `args` | `List<Double>` | Zahlenargumente eines Segments |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PathSegment(char command, List<Double> args)` | Kopiert die Argumente. | `command`: Befehl<br>`args`: Argumente | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `char command()` | – | – | – | – |
| `List<Double> args()` | – | – | – | – |

## `VJavaQuasiQuotes.QuoteError`

```text
static final class VJavaQuasiQuotes.QuoteError extends IllegalArgumentException
```

Fehler in einem Literal mit 0-basierter Zeichenposition.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int index()` | Liefert die fehlerhafte Position. | – | 0-basierter Index im Literal | – |

## `VJavaQuasiQuotes.SvgPath`

```text
static final record VJavaQuasiQuotes.SvgPath
```

Konstanter SVG-Pfad.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `segments` | `List<VJavaQuasiQuotes.PathSegment>` | Segmente in Reihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SvgPath(List<VJavaQuasiQuotes.PathSegment> segments)` | Kopiert die Segmente. | `segments`: Segmente | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<VJavaQuasiQuotes.PathSegment> segments()` | – | – | – | – |

## `VJavaReloadLoader`

```text
final class VJavaReloadLoader
```

Lädt neu übersetzte vJava-Kern-Module (`#1131`) in jeweils einen eigenen, abwerfbaren `ClassLoader`. Ein alter Lader wird nicht mehr referenziert, sobald der Aufrufer den Verweis auf das zurückgegebene `Reloaded` fallen lässt, und kann dann vom GC eingesammelt werden.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaReloadLoader.Reloaded reload(VJavaTypeChecker.Result checked, String module)` | Übersetzt das geprüfte Modul zu Bytecode und lädt es in einen frischen, isolierten Lader. | `checked`: geprüftes Modul<br>`module`: Modulname | geladene Klasse samt eigenem Lader | `IllegalStateException`: wenn die Klasse nach dem Übersetzen nicht geladen werden kann |
| `static VJavaReloadLoader.Reloaded reload(VJavaTypeChecker.Result checked, String module, boolean traceEnabled)` | Wie `reload(VJavaTypeChecker.Result, String)`, mit Tracing für `@trace`-Funktionen (`#1170`). | `checked`: geprüftes Modul<br>`module`: Modulname<br>`traceEnabled`: Tracing beim Übersetzen einschalten | geladene Klasse samt eigenem Lader | – |

## `VJavaReloadLoader.Reloaded`

```text
static final record VJavaReloadLoader.Reloaded
```

Ergebnis eines Reloads: der isolierte Lader und die geladene Modulklasse.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `loader` | `ClassLoader` | eigener Klassenlader dieses Reloads |
| `type` | `Class<?>` | geladene Modulklasse |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Reloaded(ClassLoader loader, Class<?> type)` | – | `loader`<br>`type` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `ClassLoader loader()` | – | – | – | – |
| `Class<?> type()` | – | – | – | – |

## `VJavaReplEvaluator`

```text
final class VJavaReplEvaluator
```

Interactive single-line REPL evaluator for KAGAYAKI `.vjava` commands during debug or paused preview sessions (e.g. `move lena to 500 500` or `$gold += 10`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaReplEvaluator.ReplResult evaluateLine(String line, ScriptRuntime runtime)` | Parses and executes a single `.vjava` statement line (or `? <expr>` evaluation) immediately against the active `runtime` without disrupting the current script label. | `line`: single `.vjava` command or `? <expr>` query<br>`runtime`: active runtime target | structured `ReplResult` | – |

## `VJavaReplEvaluator.ReplResult`

```text
static final record VJavaReplEvaluator.ReplResult
```

Outcome of evaluating a single REPL line against a `ScriptRuntime`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `success` | `boolean` | whether parsing and execution succeeded |
| `message` | `String` | diagnostic or summary message |
| `value` | `Object` | evaluated expression result if applicable (may be `null`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReplResult(boolean success, String message, Object value)` | – | `success`<br>`message`<br>`value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean success()` | – | – | – | – |
| `String message()` | – | – | – | – |
| `Object value()` | – | – | – | – |

## `VJavaScalarReplacement`

```text
final class VJavaScalarReplacement
```

Escape-Analyse mit Scalar-Replacement (`#1066`): lokale, nicht entkommende `struct`/`record`- Instanzen werden vor der Typprüfung in einzelne skalare Variablen `name$feld` zerlegt, sodass `VJavaBytecodeEmitter` sie ohne Heap-Allokation in JVM-Slots übersetzt. Ein Wert entkommt, sobald sein Name anders als in `v.feld`, `v.feld = …` oder `v = Typ(…)` verwendet wird.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCoreAst.ModuleUnit apply(VJavaCoreAst.ModuleUnit unit)` | Zerlegt alle nicht entkommenden lokalen Records der Funktionen eines Moduls. | `unit`: geparste Moduleinheit | umgeschriebene Einheit | – |

## `VJavaSpecializer`

```text
final class VJavaSpecializer
```

AST-Spezialisierungen vor der Bytecode-Erzeugung: Monomorphisierung skalarer generischer Funktionen (`#1122`) und Devirtualisierung von Trait-Aufrufen auf konkreten skalaren Typen (`#1123`). Listen und generische Structs werden vom Bytecode-Emitter nicht unterstützt und bleiben unverändert.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCoreAst.ModuleUnit monomorphize(VJavaCoreAst.ModuleUnit unit, String function, List<String> typeArgs)` | Ersetzt eine generische Funktion durch die Fassung für konkrete Typargumente. | `unit`: Modul<br>`function`: generische Funktion<br>`typeArgs`: konkrete skalare Typnamen in Parameterreihenfolge | Modul mit der Funktion `name__Typ...` anstelle der generischen | `IllegalArgumentException`: bei unbekannter Funktion oder unpassenden Typargumenten |
| `static String mangle(String function, List<String> typeArgs)` | Name der spezialisierten Funktion. | `function`: generischer Name<br>`typeArgs`: Typargumente | Name | – |
| `static VJavaCoreAst.ModuleUnit devirtualize(VJavaCoreAst.ModuleUnit unit)` | Macht aus Methoden in `impl Trait for Int\|Float\|Bool` Modulfunktionen und ersetzt Aufrufe, deren Empfänger statisch diesen Typ hat, durch direkte Aufrufe. | `unit`: Modul (muss fehlerfrei typprüfbar sein) | umgeschriebenes Modul | `IllegalArgumentException`: bei Typfehlern |

## `VJavaSsaIr`

```text
final class VJavaSsaIr
```

SSA-Zwischenrepräsentation für den vJava-Bytecode-Compiler (`#1026`). Aufbau direkt aus dem getypten AST nach Braun et al., „Simple and Efficient Construction of Static Single Assignment Form“ (2013): lokale Wertnummerierung pro Block, Phi-Knoten beim Lesen über Blockgrenzen, unvollständige Phis in noch nicht versiegelten Schleifenköpfen und anschließendes Entfernen trivialer Phis. Unterstützt wird die skalare Teilsprache: `Int`/`Float`/`Bool`-Parameter und -Locals, Arithmetik, Vergleiche, Kurzschlusslogik, `if`-Ausdrücke und -Anweisungen, `while`, `return`, Aufrufe anderer übersetzbarer Funktionen desselben Moduls sowie `toFloat`/`toInt`/`sqrt`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaSsaIr.Function build(VJavaCoreAst.FunctionDecl fd, VJavaTypeChecker.Result checked, VJavaSsaIr.Signatures signatures)` | Baut die SSA-Form einer Funktion aus ihrem typgeprüften AST. | `fd`: Funktionsdeklaration<br>`checked`: Typprüfergebnis (Ausdruckstypen)<br>`signatures`: Signaturen übersetzbarer Modulfunktionen | SSA-Funktion | `UnsupportedConstructException`: bei nicht übersetzbaren Konstrukten |
| `static VJavaSsaIr.Function build(VJavaCoreAst.FunctionDecl fd, VJavaTypeChecker.Result checked, VJavaSsaIr.Signatures signatures, Map<String, VJavaCoreAst.FunctionDecl> inlineable)` | Baut die SSA-Form einer Funktion und expandiert dabei kleine `@inline`-Helfer am Aufrufort (`#1035`); endrekursive `@tailrec`-Funktionen werden zu einer Schleife (Rücksprung auf den Funktionsanfang, Parameter als Phis). | `fd`: Funktionsdeklaration<br>`checked`: Typprüfergebnis (Ausdruckstypen)<br>`signatures`: Signaturen übersetzbarer Modulfunktionen<br>`inlineable`: `@inline`-Helfer nach Name | SSA-Funktion | `UnsupportedConstructException`: bei nicht übersetzbaren Konstrukten |
| `static VJavaSsaIr.ValueType valueType(VJavaType type, VJavaTypeChecker.Result checked)` | Bildet einen vJava-Typ auf einen IR-Typ ab; Newtypes werden auf ihren Grundtyp abgebildet. | `type`: aufgelöster Typ<br>`checked`: Typprüfergebnis (Newtype-Informationen) | IR-Typ oder `null`, wenn nicht skalar | – |
| `static VJavaSsaIr.ValueType valueType(VJavaType type)` | Bildet einen vJava-Typ auf einen IR-Typ ab. | `type`: aufgelöster Typ | IR-Typ oder `null`, wenn nicht skalar | – |

## `VJavaSsaIr.Block`

```text
static final class VJavaSsaIr.Block
```

Basisblock.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int id()` | Liefert die Blocknummer. | – | Nummer | – |
| `List<VJavaSsaIr.Value> phis()` | Liefert die Phi-Knoten. | – | Phis | – |
| `List<VJavaSsaIr.Value> instructions()` | Liefert die Instruktionen (ohne Phis). | – | Instruktionen | – |
| `List<VJavaSsaIr.Block> predecessors()` | Liefert die Vorgängerblöcke. | – | Vorgänger | – |
| `VJavaSsaIr.TerminatorKind terminator()` | Liefert die Art des Abschlusses. | – | Abschluss oder `null` | – |
| `VJavaSsaIr.Value terminatorValue()` | Liefert Bedingung bzw. Rückgabewert des Abschlusses. | – | Wert oder `null` | – |
| `VJavaSsaIr.Block trueTarget()` | Liefert das Sprungziel bzw. den Dann-Nachfolger. | – | Block oder `null` | – |
| `VJavaSsaIr.Block falseTarget()` | Liefert den Sonst-Nachfolger einer Verzweigung. | – | Block oder `null` | – |
| `VJavaCoreAst.Pos terminatorPos()` | Liefert den Quellpositionsanker des Terminators (Anweisung bzw. Ausdruck, der die Kante erzeugt). | – | Position oder `null` | – |
| `List<VJavaSsaIr.Block> successors()` | Liefert die Nachfolger. | – | Nachfolger | – |

## `VJavaSsaIr.Function`

```text
static final class VJavaSsaIr.Function
```

Übersetzte Funktion in SSA-Form.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Liefert den Funktionsnamen. | – | Name | – |
| `List<VJavaSsaIr.ValueType> paramTypes()` | Liefert die Parametertypen. | – | Typen | – |
| `VJavaSsaIr.ValueType returnType()` | Liefert den Rückgabetyp. | – | Typ | – |
| `String descriptor()` | Liefert den JVM-Methodendeskriptor. | – | Deskriptor, z. B. `(JD)D` | – |
| `VJavaSsaIr.Block entry()` | Liefert den Eintrittsblock. | – | Block | – |
| `Set<String> callees()` | Liefert die Namen aufgerufener Modulfunktionen. | – | Aufrufziele | – |
| `VJavaSsaIr.Value resolve(VJavaSsaIr.Value v)` | Löst einen Wert über entfernte triviale Phis auf. | `v`: Wert | Repräsentant | – |
| `boolean isReplaced(VJavaSsaIr.Value v)` | Prüft, ob ein Phi als trivial entfernt wurde. | `v`: Wert | `true`, wenn ersetzt | – |
| `List<VJavaSsaIr.Block> reversePostOrder()` | Liefert die vom Eintritt erreichbaren Blöcke in Reverse-Postorder. | – | Blöcke | – |
| `int livePhiCount()` | Zählt die verbleibenden (nicht trivialen) Phi-Knoten in erreichbaren Blöcken. | – | Anzahl | – |
| `boolean verifySingleAssignment()` | Prüft die SSA-Eigenschaft: jeder Wert ist genau einmal definiert und jeder Operand ist ein definierter Wert der Funktion. | – | `true`, wenn erfüllt | – |
| `String dump()` | Erzeugt eine Textdarstellung der IR. | – | IR-Text | – |

## `VJavaSsaIr.Signatures`

```text
static interface VJavaSsaIr.Signatures
```

Signaturen der übersetzbaren Modulfunktionen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<VJavaSsaIr.ValueType> signature(String name)` | Liefert die Signatur einer Modulfunktion. | `name`: Funktionsname | Parameter- und Rückgabetypen (letzter Eintrag) oder `null`, wenn nicht übersetzbar | – |

## `VJavaSsaIr.TerminatorKind`

```text
static final enum VJavaSsaIr.TerminatorKind
```

Art des Blockabschlusses.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `JUMP` | Unbedingter Sprung. |
| `BRANCH` | Bedingte Verzweigung. |
| `RETURN` | Rückkehr. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaSsaIr.TerminatorKind[] values()` | – | – | – | – |
| `static VJavaSsaIr.TerminatorKind valueOf(String name)` | – | `name` | – | – |

## `VJavaSsaIr.UnsupportedConstructException`

```text
static final class VJavaSsaIr.UnsupportedConstructException extends RuntimeException
```

Ausnahme für Konstrukte außerhalb der übersetzbaren Teilsprache.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UnsupportedConstructException(String message, VJavaCoreAst.Pos pos)` | Erzeugt die Ausnahme. | `message`: Meldung<br>`pos`: Position | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VJavaCoreAst.Pos pos()` | Liefert die Position. | – | Position | – |

## `VJavaSsaIr.Value`

```text
static final class VJavaSsaIr.Value
```

SSA-Wert (genau eine Definition).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VJavaCoreAst.Pos pos()` | Liefert den Quellpositionsanker (Ausdruck bzw. Parameter, aus dem der Wert entstand). | – | Position oder `null` (z. B. bei Phi-Knoten) | – |
| `int id()` | Liefert die Wertnummer. | – | Nummer | – |
| `VJavaSsaIr.ValueKind kind()` | Liefert die Art. | – | Art | – |
| `VJavaSsaIr.ValueType type()` | Liefert den Typ. | – | Typ | – |
| `String op()` | Liefert Operator, Builtin- oder Funktionsname. | – | Operator oder `null` | – |
| `Object constant()` | Liefert den Konstantenwert (`Long`, `Double` oder `Integer` für Bool). | – | Konstante oder `null` | – |
| `int paramIndex()` | Liefert den Parameterindex. | – | Index oder `-1` | – |
| `List<VJavaSsaIr.Value> operands()` | Liefert die Operanden (bei Phis in Reihenfolge der Vorgängerblöcke). | – | Operanden | – |
| `VJavaSsaIr.Block block()` | Liefert den definierenden Block. | – | Block | – |
| `String toString()` | – | – | – | – |

## `VJavaSsaIr.ValueKind`

```text
static final enum VJavaSsaIr.ValueKind
```

Art eines SSA-Werts.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CONST` | Konstante. |
| `PARAM` | Funktionsparameter. |
| `BINARY` | Arithmetik (`+ - * / %`). |
| `COMPARE` | Vergleich (Ergebnis `BOOL`). |
| `NEGATE` | Arithmetische Negation. |
| `NOT` | Logische Negation. |
| `BUILTIN` | Eingebaute Konvertierung/Funktion (`toFloat`, `toInt`, `sqrt`). |
| `CALL` | Aufruf einer anderen Funktion des Moduls. |
| `PHI` | Phi-Knoten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaSsaIr.ValueKind[] values()` | – | – | – | – |
| `static VJavaSsaIr.ValueKind valueOf(String name)` | – | `name` | – | – |

## `VJavaSsaIr.ValueType`

```text
static final enum VJavaSsaIr.ValueType
```

JVM-nahe Werttypen der IR.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INT` | vJava `Int` → JVM `long`. |
| `FLOAT` | vJava `Float` → JVM `double`. |
| `BOOL` | vJava `Bool` → JVM `boolean` (int 0/1). |
| `VOID` | vJava `Unit` → JVM `void`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaSsaIr.ValueType[] values()` | – | – | – | – |
| `static VJavaSsaIr.ValueType valueOf(String name)` | – | `name` | – | – |
| `String descriptor()` | Liefert den JVM-Typdeskriptor. | – | Deskriptor (`J`, `D`, `Z`, `V`) | – |
| `int width()` | Liefert die Anzahl lokaler Variablen-Slots. | – | Slot-Breite | – |

## `VJavaSsaOptimizer`

```text
final class VJavaSsaOptimizer
```

Optimierungspipeline auf der SSA-IR (`#1034`): Constant Folding, Copy Propagation, Branch Folding, Entfernen unerreichbarer Blöcke, Verschmelzen von Geradeausblöcken und Dead-Code-Elimination. Alle Transformationen laufen in-place auf einer `Function` bis zum Fixpunkt und erhalten die SSA-Eigenschaft (`Function#verifySingleAssignment()`) sowie die Semantik: Operationen mit möglichem Laufzeitfehler (Ganzzahl- division durch einen nicht konstanten oder verschwindenden Divisor) und Funktionsaufrufe gelten als Nebenwirkung und werden weder gefaltet noch entfernt. Phi-Knoten, die nur noch einen Wert zusammenführen, sind Kopien und werden durch ihren Ursprung ersetzt (Copy Propagation).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaSsaOptimizer.Report optimize(VJavaSsaIr.Function fn)` | Optimiert eine Funktion in-place bis zum Fixpunkt. | `fn`: Funktion in SSA-Form | Statistik | – |

## `VJavaSsaOptimizer.Report`

```text
static final record VJavaSsaOptimizer.Report
```

Ergebnisstatistik eines Optimierungslaufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `foldedValues` | `int` | zu Konstanten gefaltete oder durch einen Operanden ersetzte Instruktionen |
| `propagatedPhis` | `int` | als Kopie ersetzte (triviale) Phi-Knoten |
| `foldedBranches` | `int` | in unbedingte Sprünge umgewandelte konstante Verzweigungen |
| `removedBlocks` | `int` | entfernte (unerreichbare oder verschmolzene) Blöcke |
| `removedValues` | `int` | von der Dead-Code-Elimination entfernte Werte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(int foldedValues, int propagatedPhis, int foldedBranches, int removedBlocks, int removedValues)` | – | `foldedValues`<br>`propagatedPhis`<br>`foldedBranches`<br>`removedBlocks`<br>`removedValues` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean changed()` | Prüft, ob der Lauf etwas verändert hat. | – | `true`, wenn mindestens eine Transformation griff | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int foldedValues()` | – | – | – | – |
| `int propagatedPhis()` | – | – | – | – |
| `int foldedBranches()` | – | – | – | – |
| `int removedBlocks()` | – | – | – | – |
| `int removedValues()` | – | – | – | – |

## `VJavaSyntaxKind`

```text
final enum VJavaSyntaxKind
```

Token- und CST-Knotenarten der vJava-Grammatik (`#5226`). GENERIERT aus vjava.ungram durch VJavaGrammarCodegen — nicht von Hand bearbeiten (./gradlew generateVJavaGrammar).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WHITESPACE` | Trivia-Token `whitespace`. |
| `NEWLINE` | Trivia-Token `newline`. |
| `COMMENT` | Trivia-Token `comment`. |
| `IDENT` | Literal-Token `ident`. |
| `INT_NUMBER` | Literal-Token `int_number`. |
| `FLOAT_NUMBER` | Literal-Token `float_number`. |
| `STRING` | Literal-Token `string`. |
| `JAVA_BLOCK` | Literal-Token `java_block`. |
| `ERROR_TOKEN` | Fehler-Token `error_token` (unbekanntes Zeichen, offener String/Java-Block). |
| `MODULE_KW` | Schlüsselwort `module`. |
| `IMPORT_KW` | Schlüsselwort `import`. |
| `AS_KW` | Schlüsselwort `as`. |
| `FROM_KW` | Schlüsselwort `from`. |
| `EXPORT_KW` | Schlüsselwort `export`. |
| `PUB_KW` | Schlüsselwort `pub`. |
| `ASYNC_KW` | Schlüsselwort `async`. |
| `DEF_KW` | Schlüsselwort `def`. |
| `RECORD_KW` | Schlüsselwort `record`. |
| `STRUCT_KW` | Schlüsselwort `struct`. |
| `SEALED_KW` | Schlüsselwort `sealed`. |
| `ENUM_KW` | Schlüsselwort `enum`. |
| `LET_KW` | Schlüsselwort `let`. |
| `VAR_KW` | Schlüsselwort `var`. |
| `DEFINE_KW` | Schlüsselwort `define`. |
| `DEFAULT_KW` | Schlüsselwort `default`. |
| `LABEL_KW` | Schlüsselwort `label`. |
| `MENU_KW` | Schlüsselwort `menu`. |
| `IF_KW` | Schlüsselwort `if`. |
| `ELIF_KW` | Schlüsselwort `elif`. |
| `ELSE_KW` | Schlüsselwort `else`. |
| `WHILE_KW` | Schlüsselwort `while`. |
| `JUMP_KW` | Schlüsselwort `jump`. |
| `CALL_KW` | Schlüsselwort `call`. |
| `RETURN_KW` | Schlüsselwort `return`. |
| `THEN_KW` | Schlüsselwort `then`. |
| `TRUE_KW` | Schlüsselwort `true`. |
| `FALSE_KW` | Schlüsselwort `false`. |
| `NOT_KW` | Schlüsselwort `not`. |
| `AWAIT_KW` | Schlüsselwort `await`. |
| `MATCH_KW` | Schlüsselwort `match`. |
| `DOT` | Interpunktion . . |
| `COMMA` | Interpunktion , . |
| `AT` | Interpunktion &#64; . |
| `L_CURLY` | Interpunktion &#123; . |
| `R_CURLY` | Interpunktion &#125; . |
| `EQ` | Interpunktion = . |
| `COLON` | Interpunktion : . |
| `L_BRACK` | Interpunktion \[ . |
| `R_BRACK` | Interpunktion \] . |
| `L_PAREN` | Interpunktion ( . |
| `R_PAREN` | Interpunktion ) . |
| `THIN_ARROW` | Interpunktion -&gt; . |
| `DOLLAR` | Interpunktion $ . |
| `COLON2` | Interpunktion :: . |
| `FAT_ARROW` | Interpunktion =&gt; . |
| `PIPE2` | Interpunktion \|\| . |
| `AMP2` | Interpunktion &amp;&amp; . |
| `EQ2` | Interpunktion == . |
| `NEQ` | Interpunktion != . |
| `LT` | Interpunktion &lt; . |
| `LTEQ` | Interpunktion &lt;= . |
| `GT` | Interpunktion &gt; . |
| `GTEQ` | Interpunktion &gt;= . |
| `PLUS` | Interpunktion + . |
| `MINUS` | Interpunktion - . |
| `STAR` | Interpunktion \* . |
| `SLASH` | Interpunktion / . |
| `PERCENT` | Interpunktion % . |
| `BANG` | Interpunktion ! . |
| `SEMICOLON` | Interpunktion ; . |
| `QUESTION` | Interpunktion ? . |
| `PIPE` | Interpunktion \| . |
| `AMP` | Interpunktion &amp; . |
| `CARET` | Interpunktion ^ . |
| `TILDE` | Interpunktion ~ . |
| `SOURCE_FILE` | CST-Knoten `SourceFile`: Item\* . |
| `BLOCK` | CST-Knoten `Block`: Item\* . |
| `NAME` | CST-Knoten `Name`: 'ident' \| Keyword . |
| `PATH` | CST-Knoten `Path`: Name ('.' Name)\* . |
| `MODULE_DECL` | CST-Knoten `ModuleDecl`: 'module' Path . |
| `IMPORT_DECL` | CST-Knoten `ImportDecl`: 'import' Path ('as' alias:Name)? . |
| `FROM_IMPORT_DECL` | CST-Knoten `FromImportDecl`: 'from' Path 'import' ImportItem (',' ImportItem)\* . |
| `IMPORT_ITEM` | CST-Knoten `ImportItem`: Name ('as' alias:Name)? . |
| `EXPORT_DECL` | CST-Knoten `ExportDecl`: 'export' Name (',' Name)\* . |
| `JAVA_IMPORT_DECL` | CST-Knoten `JavaImportDecl`: '&#64;' 'ident' 'import' '&#123;' (Path (',' Path)\*)? '&#125;' . |
| `FN_DECL` | CST-Knoten `FnDecl`: ('pub' \| 'export')? 'async'? 'def' Name TypeParamList? ParamList RetType? ('=' Expr)? (':' Block?)? . |
| `RECORD_DECL` | CST-Knoten `RecordDecl`: ('pub' \| 'export')? ('record' \| 'struct') Name TypeParamList? ParamList . |
| `ENUM_DECL` | CST-Knoten `EnumDecl`: ('pub' \| 'export')? 'sealed'? 'enum' Name TypeParamList? ':' Block? . |
| `ENUM_VARIANT` | CST-Knoten `EnumVariant`: Name ParamList? . |
| `TYPE_PARAM_LIST` | CST-Knoten `TypeParamList`: '\[' Name (',' Name)\* '\]' . |
| `PARAM_LIST` | CST-Knoten `ParamList`: '(' (Param (',' Param)\*)? ')' . |
| `PARAM` | CST-Knoten `Param`: Name TypeAnnotation? ('=' defaultValue:Expr)? . |
| `TYPE_ANNOTATION` | CST-Knoten `TypeAnnotation`: ':' TypeRef . |
| `RET_TYPE` | CST-Knoten `RetType`: '-&gt;' TypeRef . |
| `PATH_TYPE` | CST-Knoten `PathType`: Path TypeArgList? . |
| `TYPE_ARG_LIST` | CST-Knoten `TypeArgList`: '\[' TypeRef (',' TypeRef)\* '\]' . |
| `FN_TYPE` | CST-Knoten `FnType`: '(' (TypeRef (',' TypeRef)\*)? ')' '-&gt;' TypeRef . |
| `LET_STMT` | CST-Knoten `LetStmt`: ('pub' \| 'export')? ('let' \| 'var') Name TypeAnnotation? '=' Expr (':' Block?)? . |
| `ASSIGN_STMT` | CST-Knoten `AssignStmt`: '$'? target:Expr '=' value:Expr (':' Block?)? . |
| `DEFINE_DECL` | CST-Knoten `DefineDecl`: ('define' \| 'default') Path '=' Expr . |
| `LABEL_DECL` | CST-Knoten `LabelDecl`: 'label' Name ParamList? ':' Block? . |
| `MENU_STMT` | CST-Knoten `MenuStmt`: 'menu' (Name \| 'string')? ':' Block? . |
| `IF_STMT` | CST-Knoten `IfStmt`: 'if' Expr ':' Block? ElifClause\* ElseClause? . |
| `ELIF_CLAUSE` | CST-Knoten `ElifClause`: 'elif' Expr ':' Block? . |
| `ELSE_CLAUSE` | CST-Knoten `ElseClause`: 'else' ':' Block? . |
| `WHILE_STMT` | CST-Knoten `WhileStmt`: 'while' Expr ':' Block? . |
| `JUMP_STMT` | CST-Knoten `JumpStmt`: 'jump' Name . |
| `CALL_STMT` | CST-Knoten `CallStmt`: 'call' Name ArgList? . |
| `RETURN_STMT` | CST-Knoten `ReturnStmt`: 'return' Expr? (':' Block?)? . |
| `SAY_STMT` | CST-Knoten `SayStmt`: speaker:Name? 'string' Expr\* MenuCondition? ChoiceAction? (':' Block?)? . |
| `CHOICE_ACTION` | CST-Knoten `ChoiceAction`: '-&gt;' Item . |
| `MENU_CONDITION` | CST-Knoten `MenuCondition`: 'if' Expr . |
| `JAVA_BLOCK_STMT` | CST-Knoten `JavaBlockStmt`: JavaDescription? 'java\_block'? . |
| `JAVA_DESCRIPTION` | CST-Knoten `JavaDescription`: '::' 'ident'\* . |
| `MATCH_ARM` | CST-Knoten `MatchArm`: pattern:Expr '=&gt;' body:Expr . |
| `COMMAND_STMT` | CST-Knoten `CommandStmt`: '$'? (Expr \| Keyword) (Expr \| Keyword \| '=')\* (':' Block?)? . |
| `KEYWORD` | CST-Knoten `Keyword`: 'module' \| 'import' \| 'from' \| 'export' \| 'pub' \| 'async' \| 'def' \| 'record' \| 'struct' \| 'enum' \| 'sealed' \| 'let' \| 'var' \| 'define' \| 'default' \| 'label' \| 'menu' \| 'elif' \| 'else' \| 'while' \| 'jump' \| 'call' \| 'return' \| 'then' \| 'as' . |
| `LITERAL` | CST-Knoten `Literal`: 'int\_number' \| 'float\_number' \| 'string' \| 'true' \| 'false' . |
| `NAME_REF` | CST-Knoten `NameRef`: 'ident' . |
| `PAREN_EXPR` | CST-Knoten `ParenExpr`: '(' (Expr TypeAnnotation? (',' Expr TypeAnnotation?)\*)? ')' . |
| `LIST_EXPR` | CST-Knoten `ListExpr`: '\[' (Expr (',' Expr)\*)? '\]' . |
| `CALL_EXPR` | CST-Knoten `CallExpr`: Expr ArgList . |
| `ARG_LIST` | CST-Knoten `ArgList`: '(' (Arg (',' Arg)\*)? ')' . |
| `ARG` | CST-Knoten `Arg`: (Name '=')? Expr . |
| `FIELD_EXPR` | CST-Knoten `FieldExpr`: Expr '.' Name . |
| `INDEX_EXPR` | CST-Knoten `IndexExpr`: base:Expr '\[' index:Expr '\]' . |
| `BIN_EXPR` | CST-Knoten `BinExpr`: lhs:Expr op:('\|\|' \| '&amp;&amp;' \| '==' \| '!=' \| '&lt;' \| '&lt;=' \| '&gt;' \| '&gt;=' \| '+' \| '-' \| '\*' \| '/' \| '%') rhs:Expr . |
| `PREFIX_EXPR` | CST-Knoten `PrefixExpr`: op:('-' \| '!' \| 'not' \| 'await') Expr . |
| `IF_EXPR` | CST-Knoten `IfExpr`: 'if' cond:Expr 'then' then:Expr 'else' otherwise:Expr . |
| `MATCH_EXPR` | CST-Knoten `MatchExpr`: 'match' Expr . |
| `LAMBDA_EXPR` | CST-Knoten `LambdaExpr`: params:Expr '=&gt;' body:Expr . |
| `ERROR` | Fehlerknoten: unerwartete Token bzw. (ohne Kinder) ein fehlendes Element. |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PUNCTUATION` | `List<VJavaSyntaxKind>` | – | Interpunktion, nach absteigender Länge sortiert (längster Treffer zuerst). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaSyntaxKind[] values()` | – | – | – | – |
| `static VJavaSyntaxKind valueOf(String name)` | – | `name` | – | – |
| `VJavaSyntaxKind.Category category()` | Liefert die Klasse der Art. | – | Klasse | – |
| `String text()` | Liefert den festen Text von Schlüsselwörtern und Interpunktion. | – | fester Text oder `null` | – |
| `boolean isToken()` | Prüft, ob die Art ein Token ist. | – | `true` für Token-Arten | – |
| `boolean isTrivia()` | Prüft, ob die Art Trivia ist. | – | `true` für Leerraum, Zeilenumbruch und Kommentar | – |
| `boolean isKeyword()` | Prüft, ob die Art ein Schlüsselwort ist. | – | `true` für Schlüsselwörter | – |
| `static VJavaSyntaxKind keyword(String text)` | Liefert die Schlüsselwort-Art zu einem Bezeichnertext. | `text`: Bezeichnertext | Schlüsselwort-Art oder `null` | – |

## `VJavaSyntaxKind.Category`

```text
static final enum VJavaSyntaxKind.Category
```

Grobe Klasse einer Art.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TRIVIA` | Leerraum, Zeilenumbruch, Kommentar. |
| `LITERAL` | Token mit variablem Text (Bezeichner, Zahl, String, Java-Block). |
| `ERROR` | Fehler-Token des Lexers. |
| `KEYWORD` | Schlüsselwort. |
| `PUNCT` | Interpunktion/Operator. |
| `NODE` | CST-Knoten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaSyntaxKind.Category[] values()` | – | – | – | – |
| `static VJavaSyntaxKind.Category valueOf(String name)` | – | `name` | – | – |

## `VJavaSyntaxTree`

```text
final class VJavaSyntaxTree
```

Verlustfreier Concrete-Syntax-Tree einer `.vjava`-Datei (`#5223`, `#5224`). Hält den Quelltext, die Green-Wurzel und den `GreenNodeCache` des Dokuments. `print()` liefert exakt den Quelltext (inklusive Whitespace, Kommentaren und fehlerhafter Passagen); Syntaxfehler stehen als `VJavaSyntaxKind#ERROR`-Knoten bzw. `VJavaSyntaxKind#ERROR_TOKEN`-Token im Baum und werden über `errors()` gemeldet. Neue Versionen entstehen über `VJavaCstParser#reparse(VJavaSyntaxTree, Edit)`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VJavaSyntaxTree(String text, GreenNode green, GreenNodeCache cache, VJavaSyntaxTree.Reparse reparse)` | Erzeugt einen Baum. | `text`: Quelltext<br>`green`: Green-Wurzel (`VJavaSyntaxKind#SOURCE_FILE`)<br>`cache`: Internierungs-Cache des Dokuments<br>`reparse`: Informationen zum letzten (Re-)Parse | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String text()` | Liefert den Quelltext. | – | Quelltext | – |
| `GreenNode green()` | Liefert die Green-Wurzel. | – | Green-Wurzel | – |
| `GreenNodeCache cache()` | Liefert den Internierungs-Cache des Dokuments. | – | Cache | – |
| `VJavaSyntaxTree.Reparse reparse()` | Liefert Informationen zum letzten (Re-)Parse. | – | Reparse-Information | – |
| `SyntaxNode root()` | Liefert die Red-Wurzel. | – | Wurzelknoten | – |
| `VJavaCstNodes.SourceFile sourceFile()` | Liefert die typisierte Fassade der Wurzel. | – | `SourceFile`-Fassade | – |
| `String print()` | Rekonstruiert den Quelltext aus dem Baum. | – | Quelltext (identisch zu `text()`) | – |
| `List<VJavaSyntaxTree.SyntaxError> errors()` | Sammelt alle Syntaxfehler. | – | Fehler in Quellreihenfolge | – |

## `VJavaSyntaxTree.Edit`

```text
static final record VJavaSyntaxTree.Edit
```

Textänderung: ersetzt `deletedLength` Zeichen ab `offset` durch `insertedText`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `offset` | `int` | Startoffset (UTF-16) |
| `deletedLength` | `int` | Anzahl gelöschter Zeichen |
| `insertedText` | `String` | eingefügter Text |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Edit(int offset, int deletedLength, String insertedText)` | Validiert die Parameter. | `offset`: Startoffset<br>`deletedLength`: gelöschte Zeichen<br>`insertedText`: eingefügter Text | `IllegalArgumentException`: bei negativen Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String apply(String source)` | Wendet die Änderung auf einen Text an. | `source`: alter Text | neuer Text | `IllegalArgumentException`: wenn die Änderung außerhalb des Texts liegt |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int offset()` | – | – | – | – |
| `int deletedLength()` | – | – | – | – |
| `String insertedText()` | – | – | – | – |

## `VJavaSyntaxTree.Reparse`

```text
static final record VJavaSyntaxTree.Reparse
```

Beschreibt, wie der Baum entstanden ist.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `incremental` | `boolean` | `true` bei inkrementellem Reparse |
| `reparsedOffset` | `int` | Start des neu gelexten/geparsten Bereichs |
| `reparsedLength` | `int` | Länge des neu gelexten/geparsten Bereichs |
| `reusedRootChildren` | `int` | unverändert übernommene Kinder der Wurzel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Reparse(boolean incremental, int reparsedOffset, int reparsedLength, int reusedRootChildren)` | – | `incremental`<br>`reparsedOffset`<br>`reparsedLength`<br>`reusedRootChildren` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean incremental()` | – | – | – | – |
| `int reparsedOffset()` | – | – | – | – |
| `int reparsedLength()` | – | – | – | – |
| `int reusedRootChildren()` | – | – | – | – |

## `VJavaSyntaxTree.SyntaxError`

```text
static final record VJavaSyntaxTree.SyntaxError
```

Syntaxfehler im Baum.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `offset` | `int` | Startoffset |
| `length` | `int` | Länge (0 bei fehlendem Element) |
| `message` | `String` | Meldung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SyntaxError(int offset, int length, String message)` | – | `offset`<br>`length`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int offset()` | – | – | – | – |
| `int length()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `VJavaTilemapAst`

```text
final class VJavaTilemapAst
```

Unveränderliches AST-Modell der `@tilemap`-/`@layer`-Deklaration (`#3833`). Syntax: Annotationszeilen stehen direkt vor einer `tilemap <Name>`-Zeile auf oberster Ebene: &#64;tilemap(width=64, height=48, tileSize=16, atlas="tiles/world.png") &#64;layer(name="ground", parallax=1.0) &#64;layer(name="clouds", parallax=0.5, after="ground") &#64;autotile(layer="ground", rule="blob47") tilemap Overworld

## `VJavaTilemapAst.AutoTile`

```text
static final record VJavaTilemapAst.AutoTile
```

Auto-Tile-Regelsatz einer Ebene.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `layer` | `String` | Ebenenname |
| `rule` | `String` | `blob47`, `wang-edge` oder `wang-corner` |
| `atlas` | `String` | optionaler eigener Atlas (`null` = Ebenen-Atlas) |
| `lineNumber` | `int` | 1-basierte Zeilennummer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AutoTile(String layer, String rule, String atlas, int lineNumber)` | – | `layer`<br>`rule`<br>`atlas`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String layer()` | – | – | – | – |
| `String rule()` | – | – | – | – |
| `String atlas()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaTilemapAst.Diagnostic`

```text
static final record VJavaTilemapAst.Diagnostic
```

Semantische Diagnose der Tilemap-Prüfung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `code` | `String` | Fehlercode (`WLD-104`, `WLD-105`) |
| `message` | `String` | Beschreibung |
| `sourceFile` | `String` | Quelldatei |
| `lineNumber` | `int` | 1-basierte Zeilennummer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Diagnostic(String code, String message, String sourceFile, int lineNumber)` | – | `code`<br>`message`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String code()` | – | – | – | – |
| `String message()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaTilemapAst.Layer`

```text
static final record VJavaTilemapAst.Layer
```

Ebene einer Tilemap.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Ebenenname |
| `atlas` | `String` | Atlas-Pfad der Ebene; `null` = Atlas der Tilemap erben |
| `parallax` | `double` | Parallax-Faktor (1 = kamerafest mit der Welt) |
| `after` | `List<String>` | Namen der Ebenen, hinter denen diese gezeichnet wird (Abhängigkeiten) |
| `lineNumber` | `int` | 1-basierte Zeilennummer der Annotation |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Layer(String name, String atlas, double parallax, List<String> after, int lineNumber)` | Kopiert die Abhängigkeiten defensiv. | `name`<br>`atlas`<br>`parallax`<br>`after`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String atlas()` | – | – | – | – |
| `double parallax()` | – | – | – | – |
| `List<String> after()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaTilemapAst.TilemapDecl`

```text
static final record VJavaTilemapAst.TilemapDecl
```

Deklarierte Tilemap.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Tilemap-Name |
| `width` | `int` | Breite in Kacheln |
| `height` | `int` | Höhe in Kacheln |
| `tileSize` | `int` | Kachelgröße in Pixeln |
| `atlas` | `String` | Standard-Atlas (`null` = nicht angegeben) |
| `layers` | `List<VJavaTilemapAst.Layer>` | Ebenen in Deklarationsreihenfolge (= Zeichenreihenfolge) |
| `autoTiles` | `List<VJavaTilemapAst.AutoTile>` | Auto-Tile-Regelsätze |
| `sourceFile` | `String` | logische Quelldatei |
| `lineNumber` | `int` | 1-basierte Zeilennummer der ersten Annotation |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TilemapDecl(String name, int width, int height, int tileSize, String atlas, List<VJavaTilemapAst.Layer> layers, List<VJavaTilemapAst.AutoTile> autoTiles, String sourceFile, int lineNumber)` | Kopiert die Listen defensiv. | `name`<br>`width`<br>`height`<br>`tileSize`<br>`atlas`<br>`layers`<br>`autoTiles`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `int tileSize()` | – | – | – | – |
| `String atlas()` | – | – | – | – |
| `List<VJavaTilemapAst.Layer> layers()` | – | – | – | – |
| `List<VJavaTilemapAst.AutoTile> autoTiles()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaTilemapDslParser`

```text
final class VJavaTilemapDslParser
```

Parser und Compile-Time-Validierung der Tilemap-Deklaration (`@tilemap`, `@layer`, `@autotile` vor `tilemap <Name>`, `#3833`). Zweistufig: `parseDeclaration` prüft Syntax und lokale Wertebereiche und wirft eine `VJavaParseException`; `validate` liefert semantische `VJavaTilemapAst.Diagnostic`s mit dem Linter-Code `{@value #CODE_ATLAS_OR_CYCLE}` für fehlende Atlas-Referenzen und zyklische Ebenenabhängigkeiten sowie `{@value #CODE_UNKNOWN_LAYER}` für Verweise auf unbekannte Ebenen. `VJavaParser` legt gültige Deklarationen als `VJavaAst.CoreDeclaration` mit Schlüsselwort `tilemap` ab.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TILEMAP_KEYWORD` | `String` | `"tilemap"` | Schlüsselwort der Deklarationszeile. |
| `CODE_ATLAS_OR_CYCLE` | `String` | `"WLD-104"` | Linter-Code für fehlende Atlas-Referenzen und zyklische Ebenenabhängigkeiten. |
| `CODE_UNKNOWN_LAYER` | `String` | `"WLD-105"` | Linter-Code für Verweise auf unbekannte Ebenen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isTopLevelStart(String lineText)` | Prüft, ob eine Zeile eine Tilemap-Deklaration einleitet. | `lineText`: Zeilentext | `true` bei `@tilemap/@layer/@autotile` oder `tilemap`-Schlüsselwort | – |
| `static boolean isAnnotationLine(String lineText)` | Prüft, ob eine Zeile eine Annotationszeile ist. | `lineText`: Zeilentext | `true` bei `@...` | – |
| `static List<VJavaTilemapAst.TilemapDecl> parse(String sourceFile, String source)` | Parst alle Tilemap-Deklarationen eines Quelltexts (andere Zeilen werden ignoriert). | `sourceFile`: logische Quelldatei<br>`source`: Quelltext | Deklarationen in Dateireihenfolge | `VJavaParseException`: bei Syntaxfehlern |
| `static VJavaTilemapAst.TilemapDecl parseDeclaration(String sourceFile, String source, int firstLine)` | Parst und prüft eine einzelne Deklaration syntaktisch. | `sourceFile`: logische Quelldatei<br>`source`: Annotationszeilen gefolgt von der `tilemap`-Zeile<br>`firstLine`: 1-basierte Zeilennummer der ersten Zeile | Deklaration | `VJavaParseException`: bei Syntaxfehlern |
| `static List<VJavaTilemapAst.Diagnostic> validate(List<VJavaTilemapAst.TilemapDecl> decls, Predicate<String> atlasExists)` | Semantische Compile-Time-Prüfung: Atlas-Referenzen und Ebenenabhängigkeiten. | `decls`: Deklarationen<br>`atlasExists`: prüft, ob ein Atlas-Pfad im Projekt existiert | Diagnosen (leer = fehlerfrei) | – |
| `static List<String> drawOrder(VJavaTilemapAst.TilemapDecl decl)` | Topologische Zeichenreihenfolge der Ebenen (Abhängigkeiten zuerst, sonst Deklarationsreihenfolge). | `decl`: gültige Deklaration ohne Zyklen | Ebenennamen in Zeichenreihenfolge | `IllegalArgumentException`: bei Zyklus oder unbekannter Ebene |

## `VJavaTraceHooks`

```text
final class VJavaTraceHooks
```

Laufzeit-Hooks für `@trace`-Funktionen (`#1170`). Der Bytecode-Emitter ruft `enter(String)` nur auf, wenn Tracing beim Übersetzen eingeschaltet war; im Release-Profil ohne Trace-Flag existiert der Aufruf nicht im erzeugten Bytecode.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void enter(String function)` | Protokolliert den Eintritt in eine `@trace`-Funktion als JSON-Ereignis. | `function`: Funktionsname (Bezeichner, daher ohne Escaping) | – | – |
| `static List<String> drain()` | Liefert und leert die protokollierten JSON-Ereignisse in Aufrufreihenfolge. | – | Ereignisse | – |

## `VJavaTreeShaker`

```text
final class VJavaTreeShaker
```

Modulübergreifendes Tree-Shaking (`#1126`): behält nur Deklarationen, die von den Einstiegsnamen aus erreichbar sind. Die Erreichbarkeit ist konservativ nach einfachem Namen (gleichnamige Symbole bleiben beide); `impl`-Blöcke bleiben erhalten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<VJavaCoreAst.ModuleUnit> shake(List<VJavaCoreAst.ModuleUnit> units, Set<String> roots)` | Entfernt unerreichbare Deklarationen und deren Imports. | `units`: Module<br>`roots`: Namen der Einstiegsfunktionen | bereinigte Module in gleicher Reihenfolge | – |
| `static Map<String, VJavaBytecodeEmitter.Emitted> writeReleaseBytecode(List<VJavaCoreAst.ModuleUnit> units, Set<String> roots, Path releaseDir)` | Schreibt den Bytecode der erreichbaren Funktionen unter `bytecode/` in ein Release-Verzeichnis, das anschließend als `.vpak` gepackt wird. | `units`: Module<br>`roots`: Einstiegsfunktionen<br>`releaseDir`: Zielverzeichnis | erzeugte Klassen je Modul | `IOException`: bei Schreibfehlern |

## `VJavaType`

```text
sealed interface VJavaType
```

Semantischer Typ der vJava-Kernsprache für die Hindley-Milner-Inferenz (`#1022`). Primitive: `Int` (64-Bit-Ganzzahl), `Float` (64-Bit-IEEE-754), `Bool`, `String`, `Unit`; Konstruktoren wie `Async[T]` und benutzerdefinierte ADTs; Funktionstypen; Typvariablen mit optionaler Operator-Einschränkung (`Constraint`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `INT` | `VJavaType.Con` | – | Primitiver Typ `Int`. |
| `FLOAT` | `VJavaType.Con` | – | Primitiver Typ `Float`. |
| `BOOL` | `VJavaType.Con` | – | Primitiver Typ `Bool`. |
| `STRING` | `VJavaType.Con` | – | Primitiver Typ `String`. |
| `UNIT` | `VJavaType.Con` | – | Einheitstyp `Unit`. |
| `ASYNC` | `String` | `"Async"` | Name des Coroutine-Typkonstruktors `Async[T]`. |
| `NULLABLE` | `String` | `"Nullable"` | Konstruktor-Kennung des optionalen Typs `T?`. |
| `LIST` | `String` | `"List"` | Konstruktor-Kennung des Listentyps `List[T]`. |
| `TUPLE` | `String` | `"Tuple"` | Konstruktor-Kennung von Tupeltypen (`Tuple` plus Stelligkeit). |
| `UNION` | `String` | `"Union"` | Konstruktor-Kennung flacher Union-Typen `A \| B` (`#1036`). |
| `CHANNEL` | `String` | `"Channel"` | Name des Kanaltyps `Channel[T]` (`#1032`). |
| `TASK_SCOPE` | `VJavaType.Con` | – | Typ des Handles eines `task_scope` (`#1033`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaType.Con channel(VJavaType element)` | Kanaltyp `Channel[T]`. | `element`: Nachrichtentyp | Kanaltyp | – |
| `static VJavaType.Con union(List<VJavaType> members)` | Flacher Union-Typ `A \| B \| ...`. | `members`: Mitglieder (mindestens zwei) | Union-Typ | – |
| `static boolean isUnion(VJavaType type)` | Prüft, ob ein Typ ein Union-Typ ist. | `type`: Typ | `true` bei `A \| B` | – |
| `static VJavaType.Con nullable(VJavaType inner)` | Optionaler Typ `T?`; ein bereits optionaler Typ wird nicht doppelt verpackt. | `inner`: nicht-nullbarer Typ | `inner?` | – |
| `static boolean isNullable(VJavaType type)` | Prüft, ob ein Typ ein optionaler Typ `T?` ist. | `type`: Typ | `true` bei `T?` | – |
| `static VJavaType.Con list(VJavaType element)` | Listentyp `List[T]`. | `element`: Elementtyp | Listentyp | – |
| `static VJavaType.Con tuple(List<VJavaType> items)` | Tupeltyp `(A, B, ...)`. | `items`: Komponententypen (mindestens zwei) | Tupeltyp | – |
| `static VJavaType.Con async(VJavaType result)` | Erzeugt `Async[T]`. | `result`: Ergebnistyp | Typ | – |
| `static VJavaType prune(VJavaType type)` | Folgt gebundenen Typvariablen bis zum Repräsentanten. | `type`: Typ | Repräsentant | – |
| `static VJavaType resolve(VJavaType type)` | Wendet alle Bindungen tief an. | `type`: Typ | vollständig aufgelöster Typ | – |
| `static String show(VJavaType type)` | Formatiert einen Typ lesbar; freie Variablen werden in Auftrittsreihenfolge `a, b, c …` benannt. | `type`: Typ | Darstellung, z. B. `((a) -> b, (c) -> a) -> (c) -> b` | – |
| `static void appendType(StringBuilder sb, VJavaType type, Map<VJavaType.Var, String> names)` | – | `sb`<br>`type`<br>`names` | – | – |

## `VJavaType.Con`

```text
static final record VJavaType.Con implements VJavaType
```

Typkonstruktor-Anwendung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutiger Name (bei ADTs `modul.Name`) |
| `displayName` | `String` | Anzeigename |
| `args` | `List<VJavaType>` | Typargumente |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Con(String id, String displayName, List<VJavaType> args)` | Kopiert die Argumente. | `id`: eindeutiger Name<br>`displayName`: Anzeigename<br>`args`: Typargumente | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean equals(Object o)` | – | `o` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |
| `String id()` | – | – | – | – |
| `String displayName()` | – | – | – | – |
| `List<VJavaType> args()` | – | – | – | – |

## `VJavaType.Constraint`

```text
static final enum VJavaType.Constraint
```

Operator-Einschränkung einer Typvariablen (leichtgewichtige Typklassen).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Keine Einschränkung. |
| `ORDERED` | Vergleichbar mit `< <= > >=`: Int, Float, String. |
| `ADDABLE` | Addierbar mit `+`: Int, Float, String. |
| `NUMERIC` | Numerisch (`- * / %`): Int, Float. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaType.Constraint[] values()` | – | – | – | – |
| `static VJavaType.Constraint valueOf(String name)` | – | `name` | – | – |
| `boolean admits(VJavaType.Con con)` | Prüft, ob ein konkreter Typ die Einschränkung erfüllt. | `con`: konkreter Typ | `true`, wenn erlaubt | – |
| `VJavaType.Constraint merge(VJavaType.Constraint other)` | Kombiniert zwei Einschränkungen zur stärkeren. | `other`: andere Einschränkung | stärkere Einschränkung | – |

## `VJavaType.Fun`

```text
static final record VJavaType.Fun implements VJavaType
```

Funktionstyp.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `params` | `List<VJavaType>` | Parametertypen |
| `result` | `VJavaType` | Ergebnistyp |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Fun(List<VJavaType> params, VJavaType result)` | Kopiert die Parameter. | `params`: Parametertypen<br>`result`: Ergebnistyp | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<VJavaType> params()` | – | – | – | – |
| `VJavaType result()` | – | – | – | – |

## `VJavaType.Scheme`

```text
static final record VJavaType.Scheme
```

Polymorphes Typschema `∀ vars. body`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `quantified` | `List<VJavaType.Var>` | quantifizierte Variablen |
| `body` | `VJavaType` | Typrumpf |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Scheme(List<VJavaType.Var> quantified, VJavaType body)` | Kopiert die Variablen. | `quantified`: Variablen<br>`body`: Rumpf | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaType.Scheme mono(VJavaType type)` | Erzeugt ein monomorphes Schema. | `type`: Typ | Schema ohne Quantoren | – |
| `String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<VJavaType.Var> quantified()` | – | – | – | – |
| `VJavaType body()` | – | – | – | – |

## `VJavaType.Var`

```text
static final class VJavaType.Var implements VJavaType
```

Veränderliche Typvariable (Union-Find über `instance()`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Var(int id, int level, VJavaType.Constraint constraint)` | Erzeugt eine Typvariable. | `id`: eindeutige Nummer<br>`level`: Let-Ebene für die Generalisierung<br>`constraint`: Operator-Einschränkung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int id()` | Liefert die Nummer. | – | Nummer | – |
| `int level()` | Liefert die Let-Ebene. | – | Ebene | – |
| `void setLevel(int level)` | Setzt die Let-Ebene. | `level`: Ebene | – | – |
| `VJavaType instance()` | Liefert den gebundenen Typ oder `null`. | – | Instanz | – |
| `void bind(VJavaType instance)` | Bindet die Variable. | `instance`: Typ | – | – |
| `VJavaType.Constraint constraint()` | Liefert die Einschränkung. | – | Einschränkung | – |
| `List<String> bounds()` | Liefert die Trait-Schranken (Trait-Kennungen), die jede Instanziierung erfüllen muss. | – | unveränderliche Sicht auf die Schranken | – |
| `void addBound(String traitId)` | Fügt eine Trait-Schranke hinzu (Duplikate werden ignoriert). | `traitId`: Trait-Kennung | – | – |
| `void setConstraint(VJavaType.Constraint constraint)` | Setzt die Einschränkung. | `constraint`: Einschränkung | – | – |
| `String toString()` | – | – | – | – |

## `VJavaTypeChecker`

```text
final class VJavaTypeChecker
```

Bidirektionaler Typprüfer mit lokaler Hindley-Milner-Typinferenz für die vJava-Kernsprache (`#1022`). Verfahren: Algorithmus W mit Let-Ebenen (effiziente Generalisierung), Let-Polymorphie für Top-Level-Funktionen (in SCC-Reihenfolge der Aufrufabhängigkeiten) und für lokale `let`-gebundene Lambdas (Value Restriction), Prüfmodus (`check`) für Lambdas, `if` und `match` gegen erwartete Typen, sodass Lambda-Parameter ihre Typen aus dem Kontext erhalten. Operatoren sind über eingeschränkte Typvariablen (`Constraint`) überladen; implizite Konvertierungen zwischen `Int` und `Float` gibt es nicht. Generische Records und Enums werden bei jeder Verwendung frisch instanziiert.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BUILTINS` | `Set<String>` | – | Namen der eingebauten Funktionen (für Interpreter und Bytecode-Emitter maßgeblich). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaTypeChecker.Result check(VJavaModuleSystem.LinkResult linked)` | Prüft ein gelinktes Programm. | `linked`: Link-Ergebnis | Prüfergebnis (enthält auch die Link-Diagnosen) | – |
| `static VJavaTypeChecker.Result checkUnits(List<VJavaCoreAst.ModuleUnit> units)` | Linkt und prüft Moduleinheiten. | `units`: Moduleinheiten | Prüfergebnis | – |
| `static VJavaTypeChecker.Result checkSource(String sourceFile, String source)` | Parst, linkt und prüft eine einzelne Quelle. | `sourceFile`: Quelldatei<br>`source`: Quelltext | Prüfergebnis | `VJavaParseException`: bei Syntaxfehlern |

## `VJavaTypeChecker.Result`

```text
static final class VJavaTypeChecker.Result
```

Ergebnis der Typprüfung.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isMethodRef(VJavaCoreAst.FieldAccess access)` | Prüft, ob ein Feldzugriff eine über `impl`/Trait aufgelöste Methode bezeichnet (`#1037`). | `access`: Feldzugriff (Identität) | `true` bei Methodenreferenz | – |
| `String implTarget(VJavaCoreAst.ImplDecl impl)` | Liefert die Typkennung des Zieltyps eines `impl`-Blocks (`#1037`). | `impl`: `impl`-Deklaration (Identität) | Typkennung (`Int`, `modul.Name`, …) oder `null`, wenn der Block verworfen wurde | – |
| `boolean isNewtype(String typeId)` | Prüft, ob eine Typkennung ein `newtype` bezeichnet (`#1036`). | `typeId`: Typkennung (`modul.Name`) | `true` bei Newtype | – |
| `VJavaType newtypeUnderlying(String typeId)` | Liefert den zugrunde liegenden Typ eines `newtype` (`#1036`). | `typeId`: Typkennung (`modul.Name`) | Grundtyp oder `null` | – |
| `VJavaType typePatternType(VJavaCoreAst.TypePattern pattern)` | Liefert den aufgelösten Typ eines Typmusters `x: T` (`#1036`). | `pattern`: Typmuster (Identität) | Typ oder `null` | – |
| `List<VJavaDiagnostic> diagnostics()` | Liefert alle Diagnosen (Link- und Typdiagnosen). | – | Diagnosen | – |
| `boolean hasErrors()` | Prüft auf Fehler. | – | `true`, wenn mindestens ein Fehler vorliegt | – |
| `boolean has(VJavaDiagnostic.Code code)` | Prüft, ob ein Diagnosecode gemeldet wurde. | `code`: Code | `true`, wenn vorhanden | – |
| `VJavaModuleSystem.LinkResult link()` | Liefert das Link-Ergebnis. | – | Link-Ergebnis | – |
| `VJavaType.Scheme scheme(String module, String name)` | Liefert das Typschema eines Top-Level-Symbols. | `module`: Modulname<br>`name`: Symbolname | Schema oder `null` | – |
| `String typeOf(String module, String name)` | Liefert die lesbare Typdarstellung eines Top-Level-Symbols. | `module`: Modulname<br>`name`: Symbolname | Typ, z. B. `(Int) -> Int`, oder `null` | – |
| `VJavaType exprType(VJavaCoreAst.Expr expr)` | Liefert den aufgelösten Typ eines Ausdrucks. | `expr`: Ausdruck (Identität) | Typ oder `null` | – |

## `WatchExpressionEvaluator`

```text
final class WatchExpressionEvaluator
```

Persistente Watch-Ausdrücke mit Typ- und Objektbaum-Inspektion (`#1241`). Die Liste bleibt über alle Pause- und Step-Ereignisse erhalten; ein fehlerhafter Ausdruck liefert eine Inline-Diagnose statt einer Exception. An den Debugger gehängt wird er mit `debugger.addPauseListener(r -> watches.evaluate(r.getStateStore(), r.getPersistentAccess()))`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WatchExpressionEvaluator()` | Erzeugt eine leere Watch-Liste. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void add(String expression)` | Fügt einen Ausdruck hinzu. | `expression`: vJava-Ausdruck | – | – |
| `boolean remove(String expression)` | Entfernt einen Ausdruck. | `expression`: Ausdruck | `true`, wenn vorhanden | – |
| `List<WatchExpressionEvaluator.WatchResult> results()` | Liefert die Ergebnisse der letzten Auswertung. | – | Ergebnisse in Eintragsreihenfolge | – |
| `List<WatchExpressionEvaluator.WatchResult> evaluate(StateStore state, PersistentAccess persistent)` | Wertet alle Ausdrücke aus. | `state`: Variablen<br>`persistent`: persistente Werte oder `null` | Ergebnisse in Eintragsreihenfolge | – |

## `WatchExpressionEvaluator.WatchNode`

```text
static final record WatchExpressionEvaluator.WatchNode
```

Knoten des Objektbaums.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name, Schlüssel oder Index |
| `type` | `String` | einfacher Typname |
| `value` | `String` | Kurzdarstellung |
| `children` | `List<WatchExpressionEvaluator.WatchNode>` | Elemente, Einträge oder Felder |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WatchNode(String name, String type, String value, List<WatchExpressionEvaluator.WatchNode> children)` | – | `name`<br>`type`<br>`value`<br>`children` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String type()` | – | – | – | – |
| `String value()` | – | – | – | – |
| `List<WatchExpressionEvaluator.WatchNode> children()` | – | – | – | – |

## `WatchExpressionEvaluator.WatchResult`

```text
static final record WatchExpressionEvaluator.WatchResult
```

Ergebnis eines Watch-Ausdrucks.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `expression` | `String` | Ausdruck |
| `value` | `Object` | Wert (`null` bei Fehler) |
| `tree` | `WatchExpressionEvaluator.WatchNode` | Objektbaum (`null` bei Fehler) |
| `diagnostic` | `String` | Fehlermeldung oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WatchResult(String expression, Object value, WatchExpressionEvaluator.WatchNode tree, String diagnostic)` | – | `expression`<br>`value`<br>`tree`<br>`diagnostic` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean ok()` | Ob die Auswertung gelang. | – | `true` ohne Diagnose | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String expression()` | – | – | – | – |
| `Object value()` | – | – | – | – |
| `WatchExpressionEvaluator.WatchNode tree()` | – | – | – | – |
| `String diagnostic()` | – | – | – | – |

## `WatchpointEvent`

```text
final record WatchpointEvent
```

Immutable notification payload emitted by `VariableWatchpointManager` when a watched `de.swfdtf.state.StateStore` variable changes value.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `key` | `String` | watched variable key (never `null`) |
| `previousValue` | `Object` | previously observed value (may be `null`) |
| `newValue` | `Object` | newly observed value (may be `null`) |
| `sourceContext` | `String` | diagnostic label/location context supplied at check time (never `null`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WatchpointEvent(String key, Object previousValue, Object newValue, String sourceContext)` | Validates mandatory non-null metadata fields. | `key`<br>`previousValue`<br>`newValue`<br>`sourceContext` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<Object> previousOptional()` | Returns `previousValue()` wrapped in an `Optional`. | – | optional previous variable value | – |
| `Optional<Object> newOptional()` | Returns `newValue()` wrapped in an `Optional`. | – | optional new variable value | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String key()` | – | – | – | – |
| `Object previousValue()` | – | – | – | – |
| `Object newValue()` | – | – | – | – |
| `String sourceContext()` | – | – | – | – |

## `YarnImporter`

```text
final class YarnImporter
```

Yarn-Spinner-Importer (`#4235`): übersetzt `.yarn`-Skripte in `.vjava`. Abbildung (Lexer: `YarnLexer`): • Node → `label <title>:`; Rumpfende ohne `<<jump>>`/`<<stop>>` → `return`. Heißt kein Node `start`, erzeugt der Importer `label start:` mit `jump <erster Node>`, damit der Einstieg der Engine greift. • `Sprecher: Text` → `define sprecher = Character("Sprecher")` und Dialogzeile; Text ohne Sprecher → Erzählerzeile. `{$var}` im Text → `[var]`-Interpolation. • `<<if>>/<<elseif>>/<<else>>/<<endif>>` → `if/elif/else`; `<<set $x to e>>` (auch `=`, `+=`, `-=`, `*=`, `/=`, `%=`) → `$ x = e`; `<<declare>>` und jede sonst genutzte Variable → `default`. • `->`-Shortcut-Options (mit eingerücktem Rumpf und optionalem `<<if …>>`) → `menu:` mit Blockauswahlen; Anweisungen hinter der Options-Gruppe laufen nach der gewählten Option weiter. • `<<jump Node>>` → `jump`, `<<stop>>` → `return`; Zeilen-Tags (`#line:abc`) bleiben als `// #tag`-Kommentar und in `Result#lines()` erhalten. • Ausdrücke: `$x`→`x`, `eq/is/neq/gt/lt/gte/lte`→Operatoren, `&&`/`||`/`!` → `and`/`or`/`not`. Nicht abbildbare Befehle (`<<wait>>`, eigene Befehle) und Funktionsaufrufe in Ausdrücken bleiben als Kommentar bzw. Text erhalten und stehen in `Result#warnings()`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static YarnImporter.Result importYarn(String source)` | Importiert ein Yarn-Skript. | `source`: Inhalt einer `.yarn`-Datei | erzeugtes `.vjava` samt Statistik | `IllegalArgumentException`: bei Strukturfehlern (Node ohne `title`, doppelter Titel, nicht geschlossenes `<<if>>`, ungültiges `<<set>>`) |

## `YarnImporter.LineInfo`

```text
static final record YarnImporter.LineInfo
```

Eine importierte Dialog- oder Optionszeile (für Lokalisierung über `#line:`-Tags).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `label` | `String` | Label des Nodes |
| `speaker` | `String` | Sprecher oder `null` |
| `text` | `String` | Rohtext der Yarn-Zeile |
| `tags` | `List<String>` | Zeilen-Tags ohne `#` |
| `option` | `boolean` | `true` bei einer Shortcut-Option |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LineInfo(String label, String speaker, String text, List<String> tags, boolean option)` | Kopiert die Tags unveränderlich. | `label`<br>`speaker`<br>`text`<br>`tags`<br>`option` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String label()` | – | – | – | – |
| `String speaker()` | – | – | – | – |
| `String text()` | – | – | – | – |
| `List<String> tags()` | – | – | – | – |
| `boolean option()` | – | – | – | – |

## `YarnImporter.Result`

```text
static final record YarnImporter.Result
```

Ergebnis eines Imports.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `vjava` | `String` | erzeugter `.vjava`-Quelltext |
| `labels` | `List<String>` | Labelnamen der Nodes in Dateireihenfolge (ohne Einstiegs-Alias) |
| `nodes` | `int` | Anzahl der Nodes |
| `options` | `int` | Anzahl der Shortcut-Options |
| `conditions` | `int` | Anzahl der `if`-/`elseif`-Bedingungen |
| `assignments` | `int` | Anzahl der `<<set>>`-Zuweisungen |
| `dialogLines` | `int` | Anzahl der Dialog-/Textzeilen |
| `lines` | `List<YarnImporter.LineInfo>` | Dialog- und Optionszeilen mit Tags |
| `warnings` | `List<String>` | nicht abbildbare Konstrukte (leer bei verlustfreiem Import) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(String vjava, List<String> labels, int nodes, int options, int conditions, int assignments, int dialogLines, List<YarnImporter.LineInfo> lines, List<String> warnings)` | Kopiert die Listen unveränderlich. | `vjava`<br>`labels`<br>`nodes`<br>`options`<br>`conditions`<br>`assignments`<br>`dialogLines`<br>`lines`<br>`warnings` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String vjava()` | – | – | – | – |
| `List<String> labels()` | – | – | – | – |
| `int nodes()` | – | – | – | – |
| `int options()` | – | – | – | – |
| `int conditions()` | – | – | – | – |
| `int assignments()` | – | – | – | – |
| `int dialogLines()` | – | – | – | – |
| `List<YarnImporter.LineInfo> lines()` | – | – | – | – |
| `List<String> warnings()` | – | – | – | – |

## `YarnLexer`

```text
final class YarnLexer
```

Lexer für Yarn-Spinner-Dateien (`.yarn`, `#4235`). Zerlegt eine Datei zeilenweise in `Token`: Node-Kopfzeilen (`key: value`), die Trenner `---` (Kopf → Rumpf) und `===` (Node-Ende), Textzeilen, Shortcut-Options (`-> Text`) und Befehle (`<<if …>>`, `<<set …>>`, …). Leerzeilen und reine `//`-Kommentarzeilen entfallen. Zeilen-Tags am Zeilenende (`#line:abc123`) werden abgetrennt und in `Token#tags()` geführt. Fehlt das abschließende `===` am Dateiende, schließt der Lexer den Node implizit.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<YarnLexer.Token> tokenize(String source)` | Zerlegt eine Yarn-Datei in Token. | `source`: Dateiinhalt | Token in Dateireihenfolge | `IllegalArgumentException`: bei einer Zeile, die weder Kopfzeile noch Trenner ist, oder bei einem Befehl ohne schließendes `>>` |
