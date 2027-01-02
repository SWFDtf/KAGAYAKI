# `de.swfdtf.parser`: AnsiHighlighter bis ProjectionalEditorModel.Dialogue

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `AnsiHighlighter`

```text
final class AnsiHighlighter
```

Farbige Ausgabe von vJava-Quelltext mit ANSI-Escapes für Diagnosen und CLI-Werkzeuge (`#5386`). Die Einfärbung beruht auf dem verlustfreien CST (`VJavaCstParser#tokenize(String)`), damit Kommentare und Leerraum unverändert erhalten bleiben. Farben werden nur ausgegeben, wenn `colorAllowed(Map, boolean)` sie erlaubt: `NO_COLOR` (nicht leer), `TERM=dumb` und Ausgaben, die kein Terminal sind, schalten sie ab.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean colorAllowed(Map<String, String> env, boolean outputIsTerminal)` | Entscheidet, ob ANSI-Farben ausgegeben werden dürfen. | `env`: Umgebungsvariablen (z. B. `System.getenv()`)<br>`outputIsTerminal`: `true`, wenn die Ausgabe an ein Terminal geht | `true` nur, wenn `NO_COLOR` fehlt oder leer ist, das Terminal nicht `dumb` ist und die Ausgabe ein Terminal ist | – |
| `static String highlight(String source, boolean color)` | Färbt vJava-Quelltext ein. Ist `color` `false`, wird der Quelltext unverändert zurückgegeben. | `source`: Quelltext (nicht `null`)<br>`color`: `true`, um ANSI-Escapes einzufügen | eingefärbter oder unveränderter Quelltext | – |

## `AotSupport`

```text
final class AotSupport
```

Kleine Helfer, die der aus `.vjava` erzeugte Java-Code aufruft (`tools.VJavaToJava`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List list(Object... items)` | Baut eine Liste. | `items`: Elemente | veränderbare Liste der Elemente | – |
| `static List concat(List<?>... parts)` | Fügt Teillisten zusammen. | `parts`: Teillisten (große Listen werden auf mehrere Methoden verteilt) | die Teile hintereinander | – |
| `static Map map(List<?> keysAndValues)` | Baut eine Map. | `keysAndValues`: abwechselnd Schlüssel und Wert | Map in Einfügereihenfolge | – |
| `static String join(String... parts)` | Fügt Textteile zusammen. | `parts`: Teile eines Textes, der nicht in eine Klassendatei-Konstante passt | zusammengesetzter Text | – |
| `static String text(String encrypted, long seed)` | Entschlüsselt einen Text. | `encrypted`: Base64 aus `encrypt(String, long)`<br>`seed`: Schlüssel | Klartext | – |
| `static String encrypt(String plain, long seed)` | Verschleierung, keine Sicherheit: der Schlüssel steht im Spiel. | `plain`: Klartext ohne einzelne Surrogate<br>`seed`: Schlüssel | Base64 | – |
| `static byte[] xor(byte[] data, long seed)` | Verknüpft Daten mit dem Schlüsselstrom. | `data`: Daten<br>`seed`: Schlüssel | mit einem xorshift-Strom verknüpfte Kopie (zweimal angewandt ergibt sich das Original) | – |

## `AstJsonSerializer`

```text
final class AstJsonSerializer
```

Exports a compiled `VJavaAst.ProjectAst` to a deterministic structured JSON document for external story editors, translation pipelines, and CI dashboards.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String toJson(VJavaAst.ProjectAst project)` | Serializes `project` including project metadata, config entries, characters, images, transforms, labels, statements, choices, screens, and translations to JSON. | `project`: unified project AST (must not be `null`) | formatted JSON representation | – |
| `static String cstToJson(String source)` | Serializes the lossless concrete syntax tree of `source` (`#5387`). Every node carries its kind, offsets and children; every token carries its kind, offsets and exact source text. | `source`: vJava source text (must not be `null`) | formatted JSON representation of the CST | – |

## `CldrPluralRules`

```text
final class CldrPluralRules
```

CLDR-Pluralregeln (Kardinal- und Ordinalzahlen) als kompilierter AST (`#2623`). Die Regeln liegen im CLDR-Regelsyntax-Format (`plurals.xml`/`ordinals.xml`, Stand CLDR 44) vor und werden beim Laden in einen unveränderlichen Ausdrucksbaum (`Condition`) übersetzt. Unterstützt werden die Operanden `n i v w f t e c`, Modulo, Bereiche, Wertlisten sowie `and`/`or`. Enthaltene Sprachen: `en de pl ru ar ja zh fr ga cy he vi` (zusätzlich `es it pt nl ko`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CldrPluralRules forLanguage(String language, boolean ordinal)` | Liefert die Regeln einer Sprache. | `language`: BCP-47-Sprachcode, `Locale`-Tag oder Engine-Sprachname (z. B. `deutsch`)<br>`ordinal`: `true` für Ordinalregeln (`selectordinal`) | kompilierte Regeln | `IllegalArgumentException`: wenn die Sprache nicht unterstützt wird |
| `static String normalizeLanguage(String language)` | Normalisiert einen Sprachbezeichner auf den CLDR-Sprachcode. | `language`: Bezeichner | Sprachcode | – |
| `static Set<String> supportedLanguages()` | Liefert alle unterstützten Sprachcodes. | – | sortierte Sprachcodes | – |
| `static CldrPluralRules.Condition compile(String rule)` | Kompiliert eine CLDR-Regelbedingung. | `rule`: Regeltext (z. B. `"v = 0 and i % 10 = 2..4"`) | AST | `IllegalArgumentException`: bei Syntaxfehlern |
| `CldrPluralRules.Category select(CldrPluralRules.Operands operands)` | Wählt die Kategorie für Operanden (erste erfüllte Regel, sonst `Category#OTHER`). | `operands`: Operanden | Kategorie | – |
| `CldrPluralRules.Category select(Number number)` | Wählt die Kategorie für eine Zahl. | `number`: Zahl | Kategorie | – |
| `Set<CldrPluralRules.Category> categories()` | Liefert die von dieser Sprache verwendeten Kategorien (inklusive `Category#OTHER`). | – | Kategorien | – |
| `String language()` | Liefert den normalisierten Sprachcode. | – | Sprachcode | – |
| `boolean isOrdinal()` | Gibt an, ob es sich um Ordinalregeln handelt. | – | `true` für Ordinalregeln | – |
| `Map<CldrPluralRules.Category, CldrPluralRules.Condition> rules()` | Liefert den kompilierten AST je Kategorie. | – | Regeln in Prüfreihenfolge | – |

## `CldrPluralRules.And`

```text
static final record CldrPluralRules.And implements CldrPluralRules.Condition
```

Konjunktion.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `terms` | `List<CldrPluralRules.Condition>` | Teilbedingungen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `And(List<CldrPluralRules.Condition> terms)` | Kopiert die Teilbedingungen. | `terms`: Teilbedingungen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean test(CldrPluralRules.Operands operands)` | – | `operands` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<CldrPluralRules.Condition> terms()` | – | – | – | – |

## `CldrPluralRules.Category`

```text
static final enum CldrPluralRules.Category
```

CLDR-Pluralkategorien.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ZERO` | `zero`. |
| `ONE` | `one`. |
| `TWO` | `two`. |
| `FEW` | `few`. |
| `MANY` | `many`. |
| `OTHER` | `other`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CldrPluralRules.Category[] values()` | – | – | – | – |
| `static CldrPluralRules.Category valueOf(String name)` | – | `name` | – | – |
| `String keyword()` | Liefert das CLDR-Schlüsselwort. | – | Schlüsselwort in Kleinbuchstaben | – |
| `static CldrPluralRules.Category fromKeyword(String keyword)` | Parst ein CLDR-Schlüsselwort. | `keyword`: Schlüsselwort | Kategorie | `IllegalArgumentException`: bei unbekanntem Schlüsselwort |

## `CldrPluralRules.Condition`

```text
static sealed interface CldrPluralRules.Condition
```

Knoten des kompilierten Regel-AST.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean test(CldrPluralRules.Operands operands)` | Wertet die Bedingung aus. | `operands`: Operanden | `true`, wenn erfüllt | – |

## `CldrPluralRules.Operands`

```text
static final record CldrPluralRules.Operands
```

CLDR-Operanden einer Zahl.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `n` | `double` | absoluter Wert |
| `i` | `long` | ganzzahliger Anteil |
| `v` | `int` | Anzahl sichtbarer Nachkommastellen (mit Nullen) |
| `w` | `int` | Anzahl sichtbarer Nachkommastellen (ohne Nullen) |
| `f` | `long` | sichtbare Nachkommastellen als Ganzzahl (mit Nullen) |
| `t` | `long` | sichtbare Nachkommastellen als Ganzzahl (ohne Nullen) |
| `e` | `int` | Exponent der Kompaktdarstellung (hier immer 0) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Operands(double n, long i, int v, int w, long f, long t, int e)` | – | `n`<br>`i`<br>`v`<br>`w`<br>`f`<br>`t`<br>`e` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CldrPluralRules.Operands of(BigDecimal value)` | Bestimmt die Operanden aus einer Dezimalzahl unter Erhalt sichtbarer Nachkommastellen (`1.0` hat `v = 1`). | `value`: Dezimalzahl | Operanden | – |
| `static CldrPluralRules.Operands of(Number number)` | Bestimmt die Operanden aus einer `Number`; Ganzzahltypen haben `v = 0`, Gleitkommazahlen werden über ihre kürzeste Dezimaldarstellung ohne überflüssige Nullen interpretiert. | `number`: Zahl | Operanden | – |
| `static CldrPluralRules.Operands of(String decimal)` | Parst Operanden aus einer Dezimalzeichenkette (z. B. `"1.50"`). | `decimal`: Dezimalzeichenkette | Operanden | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double n()` | – | – | – | – |
| `long i()` | – | – | – | – |
| `int v()` | – | – | – | – |
| `int w()` | – | – | – | – |
| `long f()` | – | – | – | – |
| `long t()` | – | – | – | – |
| `int e()` | – | – | – | – |

## `CldrPluralRules.Or`

```text
static final record CldrPluralRules.Or implements CldrPluralRules.Condition
```

Disjunktion.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `terms` | `List<CldrPluralRules.Condition>` | Teilbedingungen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Or(List<CldrPluralRules.Condition> terms)` | Kopiert die Teilbedingungen. | `terms`: Teilbedingungen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean test(CldrPluralRules.Operands operands)` | – | `operands` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<CldrPluralRules.Condition> terms()` | – | – | – | – |

## `CldrPluralRules.Relation`

```text
static final record CldrPluralRules.Relation implements CldrPluralRules.Condition
```

Relation `operand [% modulus] (=|!=) bereiche`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `operand` | `char` | Operand (`n i v w f t e c`) |
| `modulus` | `long` | Modulus oder 0 |
| `negated` | `boolean` | `true` für `!=` |
| `ranges` | `List<long[]>` | Bereiche als `[von, bis]` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Relation(char operand, long modulus, boolean negated, List<long[]> ranges)` | Kopiert die Bereichsliste. | `operand`: Operand<br>`modulus`: Modulus<br>`negated`: Negation<br>`ranges`: Bereiche | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean test(CldrPluralRules.Operands operands)` | – | `operands` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `char operand()` | – | – | – | – |
| `long modulus()` | – | – | – | – |
| `boolean negated()` | – | – | – | – |
| `List<long[]> ranges()` | – | – | – | – |

## `CodexLinkTokenizer`

```text
final class CodexLinkTokenizer
```

Inline-Tokenizer für Codex- und Beweis-Hyperlinks in `.vjava`-Dialogzeilen (`#4232`). Erkennt `[[codex:id|Anzeigetext]]` und `[[ev:id]]` (der Anzeigetext ist bei beiden Arten optional) und zerlegt eine Zeile verlustfrei in `Text`-, `Tag`- und `Link`-Token mit zeichengenauen Offsets. Kollisionen mit den vorhandenen Markups sind aufgelöst: • `[[` sonst bleibt das Escape für ein literales `[`; nur die exakten Präfixe `[[codex:` und `[[ev:` öffnen einen Link. Ein literales `[[codex:` schreibt man `\[[codex:`. • `[variable]`-Interpolation innerhalb des Anzeigetexts ist erlaubt (`[[codex:id|[name]]]`); das Link-Ende ist das erste `]]` außerhalb einer Interpolation. • Formatierungs-Tags (`{b}`, `{/i}`, `{color=#f00}`) dürfen Links umschließen und im Anzeigetext stehen; ICU-Klammern (`{n, plural, ...}`) sind kein Tag und bleiben Text. Links lassen sich nicht verschachteln. Fehlerhafte oder unvollständige Links bleiben Text.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<CodexLinkTokenizer.Token> tokenize(String text)` | Zerlegt eine Dialogzeile verlustfrei in Token; `render` liefert den Originaltext zurück. | `text`: Dialogzeile | Token in Reihenfolge | – |
| `static String render(List<? extends CodexLinkTokenizer.Token> tokens)` | Setzt Token wieder zum Originaltext zusammen (Round-Trip). | `tokens`: Token | Originaltext | – |
| `static List<CodexLinkTokenizer.Link> links(String text)` | Liefert alle Links einer Zeile. | `text`: Dialogzeile | Links in Reihenfolge | – |
| `static String plainText(String text)` | Liefert den sichtbaren Text: Tags entfallen, Links werden durch ihren Anzeigetext ersetzt. | `text`: Dialogzeile | sichtbarer Text | – |

## `CodexLinkTokenizer.Link`

```text
static final record CodexLinkTokenizer.Link implements CodexLinkTokenizer.Token
```

Hyperlink.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `start` | `int` | Beginn von `[[` |
| `end` | `int` | Ende hinter `]]` |
| `raw` | `String` | Rohtext des gesamten Links |
| `kind` | `CodexLinkTokenizer.LinkKind` | Art |
| `id` | `String` | Ziel-ID |
| `idStart` | `int` | Beginn der ID |
| `idEnd` | `int` | Ende der ID |
| `labelStart` | `int` | Beginn des Anzeigetexts (`-1` ohne Anzeigetext) |
| `labelEnd` | `int` | Ende des Anzeigetexts (`-1` ohne Anzeigetext) |
| `label` | `List<CodexLinkTokenizer.Token>` | Token des Anzeigetexts (Offsets im Originaltext) |
| `displayStart` | `int` | Beginn im sichtbaren Text (`plainText`) |
| `displayEnd` | `int` | Ende im sichtbaren Text |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Link(int start, int end, String raw, CodexLinkTokenizer.LinkKind kind, String id, int idStart, int idEnd, int labelStart, int labelEnd, List<CodexLinkTokenizer.Token> label, int displayStart, int displayEnd)` | Kopiert die Label-Token. | `start`<br>`end`<br>`raw`<br>`kind`<br>`id`<br>`idStart`<br>`idEnd`<br>`labelStart`<br>`labelEnd`<br>`label`<br>`displayStart`<br>`displayEnd` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String labelRaw()` | Liefert den Rohtext des Anzeigetexts. | – | Anzeigetext mit Tags oder leer | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int start()` | – | – | – | – |
| `int end()` | – | – | – | – |
| `String raw()` | – | – | – | – |
| `CodexLinkTokenizer.LinkKind kind()` | – | – | – | – |
| `String id()` | – | – | – | – |
| `int idStart()` | – | – | – | – |
| `int idEnd()` | – | – | – | – |
| `int labelStart()` | – | – | – | – |
| `int labelEnd()` | – | – | – | – |
| `List<CodexLinkTokenizer.Token> label()` | – | – | – | – |
| `int displayStart()` | – | – | – | – |
| `int displayEnd()` | – | – | – | – |

## `CodexLinkTokenizer.LinkKind`

```text
static final enum CodexLinkTokenizer.LinkKind
```

Art eines Links.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CODEX` | Codex-Eintrag (`[[codex:...]]`). |
| `EVENT` | Beweisstück/Ereignis (`[[ev:...]]`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CodexLinkTokenizer.LinkKind[] values()` | – | – | – | – |
| `static CodexLinkTokenizer.LinkKind valueOf(String name)` | – | `name` | – | – |
| `String prefix()` | Liefert das Präfix im Markup. | – | `codex` oder `ev` | – |

## `CodexLinkTokenizer.Tag`

```text
static final record CodexLinkTokenizer.Tag implements CodexLinkTokenizer.Token
```

Formatierungs-Tag.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `start` | `int` | Beginn |
| `end` | `int` | Ende |
| `raw` | `String` | Rohtext, z. B. `{b}` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Tag(int start, int end, String raw)` | – | `start`<br>`end`<br>`raw` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int start()` | – | – | – | – |
| `int end()` | – | – | – | – |
| `String raw()` | – | – | – | – |

## `CodexLinkTokenizer.Text`

```text
static final record CodexLinkTokenizer.Text implements CodexLinkTokenizer.Token
```

Literaler Text.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `start` | `int` | Beginn |
| `end` | `int` | Ende |
| `raw` | `String` | Rohtext |
| `value` | `String` | Text nach Auflösen von `\[[` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Text(int start, int end, String raw, String value)` | – | `start`<br>`end`<br>`raw`<br>`value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int start()` | – | – | – | – |
| `int end()` | – | – | – | – |
| `String raw()` | – | – | – | – |
| `String value()` | – | – | – | – |

## `CodexLinkTokenizer.Token`

```text
static sealed interface CodexLinkTokenizer.Token
```

Token einer Dialogzeile; die Offsets beziehen sich auf den Originaltext.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int start()` | Liefert den Beginn. | – | Index des ersten Zeichens | – |
| `int end()` | Liefert das Ende. | – | Index hinter dem letzten Zeichen | – |
| `String raw()` | Liefert den Originaltext des Tokens. | – | Rohtext | – |

## `CompiledGameJar`

```text
final class CompiledGameJar implements ResourceProvider
```

Liest ein mit `-Pexport=jar` erzeugtes `game.jar`: Projektdateien wie ein `.vpak`, Skripte und `@->{ ... }<<`-Blöcke als fertige Klassen (kein JDK beim Spieler nötig).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `INDEX_ENTRY` | `String` | `"META-INF/kagayaki/game.idx"` | Verzeichnis der Klassen. |
| `ENCRYPTED_SUFFIX` | `String` | `".kenc"` | Endung verschlüsselter Textdateien im JAR. |
| `FILE_SEED` | `long` | `1801545569` | Schlüssel für verschlüsselte Textdateien. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CompiledGameJar open(Path jar)` | Öffnet ein Spielarchiv. | `jar`: `game.jar` | geöffnetes Archiv | `IOException`: wenn es nicht lesbar ist |
| `static byte[] index(String entryClass, boolean userTypes, List<String> blockClasses, Map<String, String> snippets, Set<String> emptyBlocks)` | Erzeugt den Inhalt von `INDEX_ENTRY`. | `entryClass`: Klasse, die `CompiledScripts` implementiert<br>`userTypes`: ob Blöcke eigene Typen deklarieren<br>`blockClasses`: Klassen der Blöcke<br>`snippets`: Block-ID zu Klasse<br>`emptyBlocks`: Blöcke ohne Anweisungen | Bytes des Verzeichnisses | – |
| `VJavaAst.ProjectAst project(Path projectRoot)` | Baut das Projekt-AST. | `projectRoot`: Installationsverzeichnis | dasselbe AST, das `ProjectScanner` aus den Skripten baut | – |
| `List<VJavaAst.ScriptFileAst> scripts(Path projectRoot)` | Baut die Skript-ASTs. | `projectRoot`: Installationsverzeichnis | ASTs der einzelnen Skriptdateien | – |
| `JavaBlockCompiler.CompiledProjectBlocks blocks()` | Lädt die Blöcke ohne Compiler. | – | vorkompilierte Java-Blöcke | – |
| `boolean contains(String relativePath)` | – | `relativePath` | – | – |
| `byte[] readBytes(String relativePath)` | – | `relativePath` | – | `IOException` |
| `List<String> listPaths()` | – | – | – | – |
| `String getSourceDescription()` | – | – | – | – |
| `void verifyIntegrity()` | – | – | – | `IOException` |
| `void close()` | – | – | – | `IOException` |

## `CompiledScriptBundle`

```text
final class CompiledScriptBundle
```

Compact binary container for precompiled `.vjava` label indices and JVM class bytecode embedded inside `.vpak` release bundles for instant startup without runtime `javac` (`#0080`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAGIC` | `int` | `1447707441` | Four-byte magic identifying a serialized `.vjc` compiled script bundle. |
| `FORMAT_VERSION` | `int` | `1` | Current binary bundle schema version. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] serialize(VJavaAst.ProjectAst project, JavaBlockCompiler.CompiledBytecodePackage bytecode)` | Serializes pre-resolved `project` metadata and precompiled Java block `bytecode` into a CRC32-protected binary payload suitable for storage inside `.vpak` archives. | `project`: parsed project AST (must not be `null`)<br>`bytecode`: precompiled Java block bytecode package (must not be `null`) | serialized `.vjc` binary bytes | – |
| `static CompiledScriptBundle.DeserializedBundle deserialize(byte[] bytes)` | Deserializes a CRC32-verified `CompiledScriptBundle` byte array. | `bytes`: serialized `.vjc` binary payload (must not be `null`) | verified `DeserializedBundle` | – |

## `CompiledScriptBundle.DeserializedBundle`

```text
static final record CompiledScriptBundle.DeserializedBundle
```

Deserialized script metadata and precompiled Java block bytecode ready for instant runtime boot.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `entryLabel` | `String` | configured project entry label |
| `resolvedLabels` | `List<String>` | ordered list of pre-resolved script labels in the project |
| `astSummaryJson` | `String` | structured JSON export of the compiled AST metadata |
| `bytecode` | `JavaBlockCompiler.CompiledBytecodePackage` | precompiled JVM class bytes and block ID mapping |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DeserializedBundle(String entryLabel, List<String> resolvedLabels, String astSummaryJson, JavaBlockCompiler.CompiledBytecodePackage bytecode)` | Enforces non-null fields and immutable collections. | `entryLabel`<br>`resolvedLabels`<br>`astSummaryJson`<br>`bytecode` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `JavaBlockCompiler.CompiledProjectBlocks loadCompiledBlocks()` | Instantiates runnable `JavaBlockCompiler.CompiledProjectBlocks` directly from the deserialized JVM bytecode without invoking `javac`. | – | instantiated `JavaBlockCompiler.CompiledProjectBlocks` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String entryLabel()` | – | – | – | – |
| `List<String> resolvedLabels()` | – | – | – | – |
| `String astSummaryJson()` | – | – | – | – |
| `JavaBlockCompiler.CompiledBytecodePackage bytecode()` | – | – | – | – |

## `CompiledScripts`

```text
interface CompiledScripts
```

Wird von der erzeugten Einstiegsklasse eines JAR-Exports implementiert.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<VJavaAst.ScriptFileAst> scripts(Path projectRoot)` | Baut die Skript-ASTs. | `projectRoot`: Projektwurzel zur Laufzeit | ASTs aller Skriptdateien in Mischreihenfolge | – |

## `ConditionEvaluator`

```text
final class ConditionEvaluator
```

Recursive-descent tokenizer, parser, and evaluator for KAGAYAKI Visual Novel expressions and branch conditions. Supports arithmetic (`+ - * / %`), comparisons (`== != < <= > >=`), boolean logic (`&& || !` as well as `and or not`), string concatenation, parentheses, ternary conditionals (`cond ? a : b`), object field/record/getter access (e.g., `aktives_item.name`), index access (`list[0]`), and method invocations (e.g., `"Kaito".equals(spieler_name)`, `state.get(...)`, `persistent.get(...)`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ConditionEvaluator()` | Public constructor allowing instance-based or static invocation. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Object evaluate(String expr, StateStore state, PersistentAccess persistent)` | Evaluates an expression string against `state` and `persistent` and returns the raw result. | `expr`: expression text (must not be null or blank)<br>`state`: mutable variable store (may be `null`)<br>`persistent`: persistent storage (may be `null`) | evaluated result object (may be `null`) | – |
| `static Object evaluate(String expr, StateStore state, PersistentAccess persistent, Function<String, Object> fallback)` | Wie `evaluate(String, StateStore, PersistentAccess)`; Namen, die weder Variable noch persistent sind, loest `fallback` auf. | `expr`: expression text (must not be null or blank)<br>`state`: mutable variable store (may be `null`)<br>`persistent`: persistent storage (may be `null`)<br>`fallback`: resolver for unknown names, returning `null` if unknown | evaluated result object (may be `null`) | – |
| `static boolean evaluateBoolean(String expr, StateStore state, PersistentAccess persistent)` | Evaluates an expression string and coerces its result to a boolean according to KAGAYAKI truthiness rules: `Boolean` uses its value, `Number` is truthy when non-zero (and not `NaN`), `String` is truthy when non-empty, and any other non-null `Object` is `true`. | `expr`: expression text (must not be null or blank)<br>`state`: mutable variable store (may be `null`)<br>`persistent`: persistent storage (may be `null`) | boolean truthiness result | – |
| `static boolean isTruthy(Object value)` | Applies KAGAYAKI truthiness rules to an arbitrary evaluated value. | `value`: evaluated object (nullable) | `true` if truthy, `false` if `null`/falsy | – |

## `ConditionEvaluator.ScriptObjects`

```text
static interface ConditionEvaluator.ScriptObjects
```

Eigene Java-Klassen aus Sicht der Ausdruecke. Fuer deren Objekte gilt nur dieser Weg, nie die Reflexion unten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Object resolve(String name)` | Importierte Klasse. | `name`: einfacher Name | Klassenwert oder `null` | – |
| `boolean owns(Object target)` | Ob `target` eine Projektklasse oder ein Objekt davon ist. | `target`: Wert | ob dieser Weg zustaendig ist | – |
| `Object call(Object target, String method, List<Object> args)` | Ruft eine `@VJava`-Methode. | `target`: Klassenwert oder Objekt<br>`method`: Methodenname<br>`args`: Argumente | Ergebnis | – |
| `Object member(Object target, String member)` | Liest ein oeffentliches Feld oder eine parameterlose `@VJava`-Methode. | `target`: Klassenwert oder Objekt<br>`member`: Name | Wert | – |
| `Object construct(String name, List<Object> args)` | `Name(...)` oder `new Name(...)`. | `name`: einfacher Klassenname<br>`args`: Argumente | neues Objekt | – |

## `ContractViolationException`

```text
class ContractViolationException extends RuntimeException
```

Verletzter Vertrag (`requires`, `ensures`, `invariant`) oder Refinement-Guard zur Laufzeit (`#1071`, `#1114`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ContractViolationException(String kind, String sourceFile, int lineNumber)` | Erzeugt die Ausnahme. | `kind`: Art der Klausel (`requires`, `ensures`, `invariant`, `refinement`)<br>`sourceFile`: Quelldatei<br>`lineNumber`: 1-basierte Zeile | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String getSourceFile()` | Liefert die Quelldatei der verletzten Klausel. | – | Quelldatei | – |
| `int getLineNumber()` | Liefert die Quellzeile der verletzten Klausel. | – | 1-basierte Zeile | – |

## `CoroutineScheduler`

```text
final class CoroutineScheduler
```

Deterministischer, einthreadiger Scheduler für stackless vJava-Coroutines (`async def`, `#1025`). `update(double)` setzt alle lebenden Coroutines in Spawn-Reihenfolge genau einmal fort. Wartet eine Coroutine auf eine andere (`await child()`), startet das Kind sofort an Ort und Stelle; ist es fertig, läuft der Wartende im selben Schritt weiter. Unterstützte Suspensionen: `await frame()` (nächstes `update`, liefert `dt`), `await sleep(s)` (simulierte Zeit) und `await task`. Der Scheduler hält Coroutines in einem wachsenden Array und allokiert pro `update` nur einen geboxten `dt`-Wert; Iteratoren, Lambdas oder Threads werden nicht verwendet. Save/Load &amp; Rollback (`#1038`): `capture()` schreibt alle laufenden Coroutines samt Warte-Kette, Programmzähler, nächster Quellzeile und lokalen Slots in eine `ScriptContinuation`; `restore(VJavaCoreInterpreter, ScriptContinuation)` baut daraus einen Scheduler, der exakt dort fortsetzt. Kanäle, `select` und strukturierte Nebenläufigkeit (`#1032`, `#1033`): Eine auf einen Kanal oder eine Task-Gruppe wartende Coroutine wird von der Gegenseite geweckt (`READY`) und im selben oder nächsten `update(double)` in Spawn-Reihenfolge fortgesetzt. `Coroutine#cancel()` wirkt sofort und kaskadierend: der Task und alle Kinder seiner offenen `task_scope`-Blöcke sind danach im selben Tick abgebrochen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CoroutineScheduler()` | Erzeugt einen leeren Scheduler. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `CoroutineScheduler.Coroutine spawn(VJavaCoreInterpreter interpreter, String module, String function, Object... args)` | Startet eine `async def` als neue Coroutine; sie läuft ab dem nächsten `update(double)`. | `interpreter`: Interpreter<br>`module`: Modulname<br>`function`: Funktionsname<br>`args`: Argumente | Coroutine-Handle | `ScriptExecutionException`: wenn die Funktion keine `async def` ist |
| `void spawn(CoroutineScheduler.Coroutine co)` | Registriert eine bereits erzeugte, noch nicht gestartete Coroutine (z. B. Ergebnis von `VJavaCoreInterpreter#call(String, String, Object...)`). | `co`: Coroutine | – | `IllegalStateException`: wenn sie schon registriert ist |
| `void update(double dt)` | Setzt alle lebenden Coroutines einmal fort. | `dt`: vergangene Zeit in Sekunden | – | – |
| `ScriptContinuation capture()` | Schreibt alle laufenden Coroutines (inklusive erwarteter und in Slots gehaltener) in einen serialisierbaren Schnappschuss (`#1038`). Darf nur zwischen zwei `update(double)`-Aufrufen erfolgen. | – | Schnappschuss | `IllegalStateException`: wenn ein Slot einen nicht serialisierbaren Wert (z. B. Lambda) enthält |
| `static CoroutineScheduler restore(VJavaCoreInterpreter interpreter, ScriptContinuation snapshot)` | Baut aus einem Schnappschuss einen Scheduler, dessen Coroutines exakt am gespeicherten Programmzähler mit identischen Slots fortsetzen (`#1038`). | `interpreter`: Interpreter desselben Programms<br>`snapshot`: Schnappschuss aus `capture()` | wiederhergestellter Scheduler | `ScriptExecutionException`: wenn Funktionen oder Frame-Layouts nicht zum Programm passen |
| `List<CoroutineScheduler.Coroutine> activeCoroutines()` | Liefert die registrierten, lebenden Coroutines in Scheduler-Reihenfolge. | – | unveränderliche Kopie | – |
| `int activeCount()` | Liefert die Anzahl lebender Coroutines. | – | Anzahl | – |
| `long tick()` | Liefert die Anzahl bisheriger `update(double)`-Aufrufe. | – | Tick-Zähler | – |

## `CoroutineScheduler.Coroutine`

```text
static final class CoroutineScheduler.Coroutine
```

Zustandsbehaftete, stackless Coroutine (Programmzähler + Slot-Frame).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Liefert den Funktionsnamen (`modul::name`). | – | Name | – |
| `boolean isDone()` | Prüft, ob die Coroutine beendet ist. | – | `true` nach `return` | – |
| `boolean isCancelled()` | Prüft, ob die Coroutine abgebrochen wurde (`cancel()`, Abbruch ihres `task_scope` oder Verlieren eines `await_race`). | – | `true` nach dem Abbruch | – |
| `boolean isFailed()` | Prüft, ob die Coroutine mit einem Laufzeitfehler beendet wurde. | – | `true` nach einem Fehler | – |
| `boolean isTerminated()` | Prüft, ob die Coroutine nicht mehr läuft (fertig, abgebrochen oder fehlgeschlagen). | – | `true`, wenn terminiert | – |
| `void cancel()` | Bricht die Coroutine ab. Wirkt sofort und kaskadierend: auch alle offenen Kinder ihrer `task_scope`-Blöcke werden abgebrochen, wartende Kanaleinträge entfernt. Bereits terminierte Coroutines bleiben unverändert. | – | – | – |
| `Object result()` | Liefert das Ergebnis. | – | Rückgabewert | `IllegalStateException`: wenn die Coroutine noch läuft |
| `int programCounter()` | Liefert den aktuellen Programmzähler der State-Machine (Index des nächsten Ops). | – | Programmzähler | – |
| `int line()` | Liefert die Quellzeile, an der die Coroutine fortgesetzt wird (`#1038`). | – | Zeile des nächsten Ops (`0` = implizites Funktionsende) | – |
| `List<Object> locals()` | Liefert eine Kopie der lokalen Slots (Parameter, Variablen, Temporäre) (`#1038`). | – | Slot-Werte in Slot-Reihenfolge | – |
| `String toString()` | – | – | – | – |

## `DialogueBeatTokenizer`

```text
final class DialogueBeatTokenizer
```

Inline-Parser für Timing- und Performance-Marker der Dialogregie (`#4247`). Erkannte Marker (klein geschrieben, Leerraum zwischen Wort und Wert beliebig): • `[beat 400ms]` — Pause von 400 ms (`Kind#BEAT`, Wert &ge; 0), • `[overlap +150ms]` / `[overlap -150ms]` — relative Verschiebung des Folgetextes (`Kind#OVERLAP`, Wert mit Vorzeichen; ohne Vorzeichen positiv), • `[breath]` — Atempause (`Kind#BREATH`), • `[cut]` — harter Schnitt/Abbruch der Zeile (`Kind#CUT`). Der bereinigte Anzeigetext enthält keinen Marker; der Beat-Track behält jeden Marker mit seinem Millisekundenwert und der UTF-16-Position im Anzeigetext, an der er greift. Abgrenzung zu vorhandenem Markup: `[variable]`-Interpolation und alle anderen Klammerausdrücke (auch fehlerhafte Marker wie `[beat abc]`) bleiben unverändert Text. `[[` ist wie in vJava das Escape für ein literales `[` und öffnet keinen Marker; `\[beat 5ms]` schreibt einen literalen Marker (der Backslash entfällt im Anzeigetext).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DialogueBeatTokenizer.Result tokenize(String text)` | Zerlegt einen Fließtext in Anzeigetext und Beat-Track. | `text`: Dialogtext mit optionalen Markern | bereinigter Text und Beat-Track | – |
| `static String displayText(String text)` | Liefert nur den bereinigten Anzeigetext. | `text`: Dialogtext mit optionalen Markern | Text ohne Marker | – |

## `DialogueBeatTokenizer.Beat`

```text
static final record DialogueBeatTokenizer.Beat
```

Ein Marker im Beat-Track.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `DialogueBeatTokenizer.Kind` | Art des Markers |
| `valueMs` | `int` | Millisekundenwert mit Vorzeichen (`0` bei `breath`/`cut`) |
| `textIndex` | `int` | UTF-16-Position im Anzeigetext, an der der Marker greift |
| `sourceStart` | `int` | Beginn des Markers im Originaltext |
| `sourceEnd` | `int` | Ende (exklusiv) des Markers im Originaltext |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Beat(DialogueBeatTokenizer.Kind kind, int valueMs, int textIndex, int sourceStart, int sourceEnd)` | – | `kind`<br>`valueMs`<br>`textIndex`<br>`sourceStart`<br>`sourceEnd` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `DialogueBeatTokenizer.Kind kind()` | – | – | – | – |
| `int valueMs()` | – | – | – | – |
| `int textIndex()` | – | – | – | – |
| `int sourceStart()` | – | – | – | – |
| `int sourceEnd()` | – | – | – | – |

## `DialogueBeatTokenizer.Kind`

```text
static final enum DialogueBeatTokenizer.Kind
```

Art eines Regie-Markers.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BEAT` | Pause (`[beat Nms]`). |
| `OVERLAP` | Relative Überlappung/Verschiebung (`[overlap +Nms]`). |
| `BREATH` | Atempause (`[breath]`). |
| `CUT` | Harter Schnitt (`[cut]`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DialogueBeatTokenizer.Kind[] values()` | – | – | – | – |
| `static DialogueBeatTokenizer.Kind valueOf(String name)` | – | `name` | – | – |

## `DialogueBeatTokenizer.Result`

```text
static final record DialogueBeatTokenizer.Result
```

Ergebnis der Zerlegung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `displayText` | `String` | Anzeigetext ohne Steuer-Tags |
| `beats` | `List<DialogueBeatTokenizer.Beat>` | Beat-Track in Textreihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(String displayText, List<DialogueBeatTokenizer.Beat> beats)` | Kopiert den Beat-Track unveränderlich. | `displayText`<br>`beats` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long totalBeatMs()` | Summiert alle `beat`-Pausen. | – | Gesamtpause in Millisekunden | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String displayText()` | – | – | – | – |
| `List<DialogueBeatTokenizer.Beat> beats()` | – | – | – | – |

## `DialogueMarkupParser`

```text
final class DialogueMarkupParser
```

Parser für Inline-Tags in Dialogtexten (`#5300`) wie \{b\} , \{color=#f00\} , \{w=0.5\} und \{nod\} . Der Parser erzeugt einen eigenen Teilbaum (`Node`): `Text`, `Interpolation` ( \[ausdruck\] , verschachtelte Klammern und Strings erlaubt), `Cue` für Tags ohne Inhalt ( \{w\} , \{p\} , \{nw\} , \{fast\} , \{nod\} , \{image=…\} , \{plain\} , unbekannte Namen) und `Tag` für Paare ( \{b\}…\{/b\} , \{color=…\}…\{/color\} usw., beliebig verschachtelt). Die Paar-Tags entsprechen den Tags des Renderers `TextTagParser`. Fehler werden nicht geworfen, sondern als `Diagnostic` mit exakter Position gemeldet: ein nicht geschlossenes Tag an seiner öffnenden Klammer (`Problem#UNCLOSED_TAG`), ein schließendes Tag ohne Gegenstück an der schließenden Klammer (`Problem#UNEXPECTED_CLOSE`), dazu fehlende \} , leere oder ungültige Tags und nicht geschlossene Interpolationen. \{\{ und \[\[ sind Escape-Sequenzen. ICU-Platzhalter wie \{n, plural, …\} gehören der Lokalisierung und bleiben Text.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PAIRED_TAGS` | `Set<String>` | – | Paar-Tags, die einen Inhalt umschließen und mit \{/name\} enden. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DialogueMarkupParser.Result parse(String text)` | Parst einen Dialogtext; Positionen beginnen bei Zeile 1, Spalte 1. | `text`: Dialogtext (Inhalt des Strings ohne Anführungszeichen) | Teilbaum und Diagnosen | – |
| `static DialogueMarkupParser.Result parse(String text, int baseLine, int baseColumn)` | Parst einen Dialogtext, dessen erstes Zeichen an `baseLine`/`baseColumn` der Quelldatei steht. | `text`: Dialogtext (Inhalt des Strings ohne Anführungszeichen)<br>`baseLine`: Zeile des ersten Zeichens (1-basiert)<br>`baseColumn`: Spalte des ersten Zeichens (1-basiert) | Teilbaum und Diagnosen | – |

## `DialogueMarkupParser.Cue`

```text
static final record DialogueMarkupParser.Cue implements DialogueMarkupParser.Node
```

Tag ohne Inhalt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `start` | `int` | Beginn |
| `end` | `int` | Ende |
| `name` | `String` | Name, z. B. w |
| `argument` | `String` | Argument hinter = oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Cue(int start, int end, String name, String argument)` | – | `start`<br>`end`<br>`name`<br>`argument` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int start()` | – | – | – | – |
| `int end()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `String argument()` | – | – | – | – |

## `DialogueMarkupParser.Diagnostic`

```text
static final record DialogueMarkupParser.Diagnostic
```

Problem mit exakter Position.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `problem` | `DialogueMarkupParser.Problem` | Art |
| `offset` | `int` | Versatz im Eingabetext (0-basiert) |
| `length` | `int` | Länge des betroffenen Textes |
| `line` | `int` | Zeile (1-basiert, relativ zu `baseLine`) |
| `column` | `int` | Spalte (1-basiert, in der ersten Zeile relativ zu `baseColumn`) |
| `message` | `String` | Meldung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Diagnostic(DialogueMarkupParser.Problem problem, int offset, int length, int line, int column, String message)` | – | `problem`<br>`offset`<br>`length`<br>`line`<br>`column`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `DialogueMarkupParser.Problem problem()` | – | – | – | – |
| `int offset()` | – | – | – | – |
| `int length()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `int column()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `DialogueMarkupParser.Interpolation`

```text
static final record DialogueMarkupParser.Interpolation implements DialogueMarkupParser.Node
```

Interpolation \[ausdruck\] .

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `start` | `int` | Beginn (an der öffnenden Klammer) |
| `end` | `int` | Ende (hinter der schließenden Klammer) |
| `expression` | `String` | Ausdruck zwischen den Klammern |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Interpolation(int start, int end, String expression)` | – | `start`<br>`end`<br>`expression` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int start()` | – | – | – | – |
| `int end()` | – | – | – | – |
| `String expression()` | – | – | – | – |

## `DialogueMarkupParser.Node`

```text
static sealed interface DialogueMarkupParser.Node
```

Knoten des Teilbaums.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int start()` | Beginn im Eingabetext. | – | Offset (inklusive) | – |
| `int end()` | Ende im Eingabetext. | – | Offset (exklusive) | – |

## `DialogueMarkupParser.Problem`

```text
static final enum DialogueMarkupParser.Problem
```

Art eines Problems.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNCLOSED_TAG` | Öffnendes Paar-Tag ohne schließendes Gegenstück. |
| `UNEXPECTED_CLOSE` | Schließendes Tag ohne passendes öffnendes Tag. |
| `UNTERMINATED_TAG` | Öffnende Klammer \{ ohne schließende \} . |
| `EMPTY_TAG` | Leeres Tag \{\} . |
| `INVALID_TAG` | Inhalt der Klammern ist kein gültiges Tag. |
| `UNTERMINATED_INTERPOLATION` | Öffnende Klammer \[ ohne schließende \] . |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DialogueMarkupParser.Problem[] values()` | – | – | – | – |
| `static DialogueMarkupParser.Problem valueOf(String name)` | – | `name` | – | – |

## `DialogueMarkupParser.Result`

```text
static final record DialogueMarkupParser.Result
```

Ergebnis eines Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `nodes` | `List<DialogueMarkupParser.Node>` | Wurzelknoten in Textreihenfolge |
| `diagnostics` | `List<DialogueMarkupParser.Diagnostic>` | Probleme nach Position sortiert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(List<DialogueMarkupParser.Node> nodes, List<DialogueMarkupParser.Diagnostic> diagnostics)` | Kopiert die Listen unveränderlich. | `nodes`<br>`diagnostics` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean balanced()` | Gibt an, ob alle Tags ausgewogen sind. | – | `true`, wenn keine Probleme gemeldet wurden | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<DialogueMarkupParser.Node> nodes()` | – | – | – | – |
| `List<DialogueMarkupParser.Diagnostic> diagnostics()` | – | – | – | – |

## `DialogueMarkupParser.Tag`

```text
static final record DialogueMarkupParser.Tag implements DialogueMarkupParser.Node
```

Tag-Paar mit Inhalt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `start` | `int` | Beginn des öffnenden Tags |
| `end` | `int` | Ende des schließenden Tags (bzw. des Inhalts, wenn nicht geschlossen) |
| `name` | `String` | Name, z. B. color |
| `argument` | `String` | Argument des öffnenden Tags oder `null` |
| `openEnd` | `int` | Ende des öffnenden Tags |
| `closeStart` | `int` | Beginn des schließenden Tags oder `-1`, wenn das Tag nicht geschlossen wurde |
| `children` | `List<DialogueMarkupParser.Node>` | Inhalt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Tag(int start, int end, String name, String argument, int openEnd, int closeStart, List<DialogueMarkupParser.Node> children)` | Kopiert die Kinder unveränderlich. | `start`<br>`end`<br>`name`<br>`argument`<br>`openEnd`<br>`closeStart`<br>`children` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean closed()` | Gibt an, ob das schließende Tag vorhanden ist. | – | `true`, wenn geschlossen | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int start()` | – | – | – | – |
| `int end()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `String argument()` | – | – | – | – |
| `int openEnd()` | – | – | – | – |
| `int closeStart()` | – | – | – | – |
| `List<DialogueMarkupParser.Node> children()` | – | – | – | – |

## `DialogueMarkupParser.Text`

```text
static final record DialogueMarkupParser.Text implements DialogueMarkupParser.Node
```

Anzeigetext.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `start` | `int` | Beginn |
| `end` | `int` | Ende |
| `text` | `String` | Text ohne Escape-Zeichen ( \{\{ wird \{ ) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Text(int start, int end, String text)` | – | `start`<br>`end`<br>`text` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int start()` | – | – | – | – |
| `int end()` | – | – | – | – |
| `String text()` | – | – | – | – |

## `DocCommentParser`

```text
final class DocCommentParser
```

Parser für `///`-Dokumentationskommentare (`#5301`): Markdown-Text, `@param`-Einträge, `@returns` und Querverweise `[[label]]`. Die Eingabe sind die Zeilen eines Kommentarblocks ohne das führende `///`. Querverweise bleiben im Text als `[[name]]` erhalten und werden erst beim Rendern über eine Auflösungsfunktion in Links umgesetzt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DocCommentParser.DocComment parse(List<String> lines)` | Zerlegt die Zeilen eines Dokumentationskommentars. | `lines`: Zeilen ohne `///`-Präfix in Dokumentreihenfolge | geparster Kommentar | – |

## `DocCommentParser.DocComment`

```text
static final record DocCommentParser.DocComment
```

Geparster Dokumentationskommentar.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `body` | `List<String>` | Fließtext-Zeilen (Markdown, Querverweise als `[[name]]`) |
| `params` | `Map<String, String>` | `@param`-Einträge: Name zu Beschreibung, in Reihenfolge |
| `returns` | `String` | Text zu `@returns` oder `null` |
| `references` | `List<String>` | eindeutige Querverweise in Auftrittsreihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DocComment(List<String> body, Map<String, String> params, String returns, List<String> references)` | – | `body`<br>`params`<br>`returns`<br>`references` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toMarkdown(Function<String, String> linkFor)` | Rendert den Kommentar als Markdown. Querverweise werden zu Links, wenn `linkFor` eine Adresse liefert; sonst bleibt der Name als Text stehen. | `linkFor`: liefert die Link-Adresse eines Querverweisnamens oder `null` | Markdown | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<String> body()` | – | – | – | – |
| `Map<String, String> params()` | – | – | – | – |
| `String returns()` | – | – | – | – |
| `List<String> references()` | – | – | – | – |

## `ExpectedTokenReporter`

```text
final class ExpectedTokenReporter
```

Fehlermeldungen mit Erwartungsmengen (`#5334`): benennt erwartete Token natürlichsprachlich und schlägt die wahrscheinlichste Korrektur vor (fehlendes Token einfügen oder vertipptes Schlüsselwort ersetzen).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ExpectedTokenReporter.Report missingAtEndOfLine(String line, String expected)` | Meldet ein fehlendes Token am Zeilenende. | `line`: Zeile ohne Einrückung<br>`expected`: fehlendes Token, z. B. `:` | Meldung mit Einfügevorschlag | – |
| `static ExpectedTokenReporter.Report unknownStatement(String line, List<String> expected)` | Meldet ein unbekanntes Anfangswort und schlägt das ähnlichste erwartete vor (Editierdistanz höchstens 2). | `line`: Zeile ohne Einrückung<br>`expected`: erlaubte Anfangswörter | Meldung, mit korrigierter Zeile falls ein Wort nahe genug liegt | – |

## `ExpectedTokenReporter.Report`

```text
static final record ExpectedTokenReporter.Report
```

Meldung mit optionaler Korrektur.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `message` | `String` | Text für den Nutzer |
| `replacedLine` | `String` | korrigierte Zeile oder `null`, wenn kein Vorschlag vorliegt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(String message, String replacedLine)` | – | `message`<br>`replacedLine` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String message()` | – | – | – | – |
| `String replacedLine()` | – | – | – | – |

## `GameBytecode`

```text
final record GameBytecode
```

Uebersetzte `.java`-Dateien eines Projekts; so koennen Exporte sie ohne Quelltext mitliefern.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `classes` | `Map<String, byte[]>` | Binaername und Klassendatei |
| `sources` | `Map<String, String>` | Binaername der Klasse auf oberster Ebene und Projektpfad ihrer Datei |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GameBytecode(Map<String, byte[]> classes, Map<String, String> sources)` | Kopiert die Maps. | `classes`<br>`sources` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, byte[]> classes()` | – | – | – | – |
| `Map<String, String> sources()` | – | – | – | – |

## `GameClass`

```text
interface GameClass
```

Eine Klasse aus den `.java`-Dateien des Projekts, so wie die Laufzeit sie braucht. Die Desktop-Fassung ist `ReflectiveGameClass`; Plattformen ohne Reflexion erzeugen eigene Implementierungen und uebergeben sie mit `GameCode#of`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Name in Skripten. | – | einfacher Name | – |
| `String binaryName()` | Name im Spielstand. | – | Binaername | – |
| `Class<?> type()` | Java-Klasse der Objekte. | – | Klasse | – |
| `boolean hasEmptyConstructor()` | Ob sich das eine Objekt der Klasse ohne Argumente erzeugen laesst; nur dann haben seine `@Save`-Felder einen Platz im Spielstand. | – | ob ohne Argumente erzeugbar | – |
| `Object create(List<Object> args, Game game)` | Neues Objekt. | `args`: Argumente<br>`game`: Engine, wird vor dem ersten Methodenaufruf gesetzt | Objekt | – |
| `boolean isStatic(String method)` | Ob es eine aufrufbare statische Methode gibt. | `method`: Name | ob statisch | – |
| `Object call(Object target, String method, List<Object> args, Game game)` | Ruft eine `@VJava`-Methode. | `target`: Objekt; `null` bei statischen Methoden<br>`method`: Name<br>`args`: Argumente<br>`game`: Engine | Ergebnis | `GameFault`: wenn die Methode selbst eine Ausnahme wirft |
| `Object member(Object target, String member, Game game)` | Oeffentliches Feld, Enum-Konstante oder parameterlose `@VJava`-Methode. | `target`: Objekt; `null` fuer den Zugriff ueber den Klassennamen<br>`member`: Name<br>`game`: Engine | Wert | – |
| `List<GameClass.Hook> hooks()` | Angemeldete Ereignisse. | – | Ereignisse | – |
| `void fire(Object target, GameClass.Hook hook, Object argument, Game game)` | Fuehrt ein Ereignis aus. | `target`: Objekt<br>`hook`: Ereignis aus `hooks()`<br>`argument`: Labelname, Sekunden oder Zeichenflaeche; `null`, wenn keines passt<br>`game`: Engine | – | – |
| `boolean hasSaveFields()` | Ob es `@Save`-Felder gibt. | – | ob etwas zu speichern ist | – |
| `Map<String, Object> state(Object target, boolean allFields)` | Zustand eines Objekts. | `target`: Objekt<br>`allFields`: alle Felder (Objekt in einer Skriptvariablen) statt nur `@Save` | Feldname und Wert | – |
| `void apply(Object target, Map<String, Object> state)` | Setzt Felder. | `target`: Objekt<br>`state`: Feldname und Wert; unbekannte Namen werden uebergangen | – | – |
| `Object restore(Map<String, Object> state)` | Baut ein gespeichertes Objekt wieder auf. | `state`: Feldname und Wert | neues Objekt | – |

## `GameClass.Hook`

```text
static final record GameClass.Hook
```

Ereignis, fuer das eine Methode angemeldet ist.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `GameClass.Kind` | Art |
| `value` | `String` | Label, Id oder Zeichner-Name; leer, wenn die Annotation keinen hat |
| `method` | `String` | Schluessel fuer `GameClass#fire` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Hook(GameClass.Kind kind, String value, String method)` | – | `kind`<br>`value`<br>`method` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `GameClass.Kind kind()` | – | – | – | – |
| `String value()` | – | – | – | – |
| `String method()` | – | – | – | – |

## `GameClass.Kind`

```text
static final enum GameClass.Kind
```

Art eines Ereignisses.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FRAME` | `@EveryFrame`. |
| `LABEL` | `@OnLabel`. |
| `CLICK` | `@OnClick`. |
| `ZONE` | `@OnZone`. |
| `SAVE` | `@OnSave`. |
| `LOAD` | `@OnLoad`. |
| `DRAW` | `@Draw`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GameClass.Kind[] values()` | – | – | – | – |
| `static GameClass.Kind valueOf(String name)` | – | `name` | – | – |

## `GameCode`

```text
final class GameCode implements SaveValueCodec.ProjectTypes
```

Die eigenen Klassen eines Projekts, fertig zum Aufrufen. Entsteht aus Quelltext (`GameCodeCompiler`), aus `GameBytecode` oder aus bereits geladenen Klassen und wird mit `ScriptRuntime#setGameCode` gesetzt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GameCode of(Collection<GameClass> classes, Map<String, String> sources, List<String> imports, boolean fullAccess)` | Aus eigenen `GameClass`-Implementierungen (Plattformen ohne Reflexion). | `classes`: Klassen<br>`sources`: Binaername und Quelldatei fuer Fehlermeldungen; darf leer sein<br>`imports`: Namen aus `@Java import`<br>`fullAccess`: ob das Projekt freigeschaltet ist | Projektklassen | – |
| `static GameCode fromClasses(Collection<Class<?>> types, Map<String, String> sources, List<String> imports, boolean fullAccess)` | Aus bereits geladenen (vorkompilierten) Klassen. | `types`: alle Klassen des Projekts<br>`sources`: Binaername und Quelldatei; darf leer sein<br>`imports`: Namen aus `@Java import`<br>`fullAccess`: ob das Projekt freigeschaltet ist | Projektklassen | – |
| `static GameCode load(GameBytecode bytecode, List<String> imports, boolean fullAccess, ClassLoader parent)` | Aus vorkompilierten Klassendateien (`GameCodeCompiler#compileToBytecode`), ohne `javac`. Ohne Freischaltung wird jede vorher gegen die Sperrliste geprueft. | `bytecode`: Klassendateien<br>`imports`: Namen aus `@Java import`<br>`fullAccess`: ob das Projekt freigeschaltet ist<br>`parent`: Klassenlader der Engine | Projektklassen | `VJavaCompileException`: bei verbotenen oder unladbaren Klassen |
| `String typeName(Class<?> type)` | – | `type` | – | – |
| `Map<String, Object> saveState(Object value)` | – | `value` | – | – |
| `Object restore(String typeName, Map<String, Object> state)` | – | `typeName`<br>`state` | – | – |
| `Object restoreEnum(String typeName, String constant)` | – | `typeName`<br>`constant` | – | – |
| `Object copy(Object value)` | – | `value` | – | – |
| `boolean sameState(Object a, Object b)` | – | `a`<br>`b` | – | – |

## `GameCodeCompiler`

```text
final class GameCodeCompiler
```

Uebersetzt die `.java`-Dateien eines Projekts im Speicher. Nur Desktop mit JDK; der Web-Build ersetzt die Klasse.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GameCode compile(Path root, List<String> imports, boolean fullAccess, GameCode previous)` | Uebersetzt und laedt die Klassen. | `root`: Projektordner<br>`imports`: Namen aus `@Java import`<br>`fullAccess`: ob `project.vjava.json` die Sperre aufhebt<br>`previous`: bisherige Klassen oder `null`; bei unveraendertem Quelltext kommen sie zurueck | Projektklassen | `VJavaCompileException`: bei Fehlern, mit Datei und Zeile |
| `static GameBytecode compileToBytecode(Path root, boolean fullAccess)` | Nur uebersetzen, etwa fuer den Export. | `root`: Projektordner<br>`fullAccess`: ob die Sperre aufgehoben ist (`lib/*.jar` im Klassenpfad) | Klassendateien | `VJavaCompileException`: bei Fehlern |

## `GameDrawList`

```text
final class GameDrawList implements GameCanvas
```

Zeichenflaeche, die ein Bild als Befehlsliste festhaelt und mitschreibt, welche Eingaben die Zeichner genommen haben. Die Zeichner laufen im Spiel-Takt (vor dem Weiterschalten des Dialogs), gezeichnet wird danach aus der Liste; Desktop und Web teilen sich diese Klasse.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TEXT_SIZE` | `double` | `28.0` | Schriftgroesse von `GameCanvas#text` in logischen Pixeln. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GameDrawList(double width, double height, GameDrawList.Input input)` | Leere Flaeche. | `width`: Breite<br>`height`: Hoehe<br>`input`: Eingaben des Bildes | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<GameDrawList.Command> commands()` | Befehle in Zeichenreihenfolge. | – | Befehle | – |
| `Set<String> usedActions()` | Aktionen, die `pressed` mit `true` beantwortet hat; sie schalten nicht auch den Dialog weiter. | – | Aktionen | – |
| `boolean consumesClick(double x, double y)` | Ob der Klick an dieser Stelle dem Zeichner gehoert: er hat `clicked` mit `true` gelesen und dort etwas gezeichnet. | `x`: Stelle<br>`y`: Stelle | ob der Klick nicht weitergereicht werden darf | – |
| `double width()` | – | – | – | – |
| `double height()` | – | – | – | – |
| `void rect(double x, double y, double w, double h, String color)` | – | `x`<br>`y`<br>`w`<br>`h`<br>`color` | – | – |
| `void line(double x1, double y1, double x2, double y2, double lineWidth, String color)` | – | `x1`<br>`y1`<br>`x2`<br>`y2`<br>`lineWidth`<br>`color` | – | – |
| `void image(String image, double x, double y, double w, double h)` | – | `image`<br>`x`<br>`y`<br>`w`<br>`h` | – | – |
| `void text(String text, double x, double y, String color)` | – | `text`<br>`x`<br>`y`<br>`color` | – | – |
| `double mouseX()` | – | – | – | – |
| `double mouseY()` | – | – | – | – |
| `boolean clicked()` | – | – | – | – |
| `boolean pressed(String action)` | – | `action` | – | – |

## `GameDrawList.Command`

```text
static sealed interface GameDrawList.Command
```

Ein Zeichenbefehl.

## `GameDrawList.Image`

```text
static final record GameDrawList.Image implements GameDrawList.Command
```

Bild.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `image` | `String` | Datei oder Bildname |
| `x` | `double` | links |
| `y` | `double` | oben |
| `w` | `double` | Breite |
| `h` | `double` | Hoehe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Image(String image, double x, double y, double w, double h)` | – | `image`<br>`x`<br>`y`<br>`w`<br>`h` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String image()` | – | – | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double w()` | – | – | – | – |
| `double h()` | – | – | – | – |

## `GameDrawList.Input`

```text
static final record GameDrawList.Input
```

Eingaben eines Bildes in den Koordinaten der Flaeche.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `mouseX` | `double` | Zeiger x |
| `mouseY` | `double` | Zeiger y |
| `clicked` | `boolean` | neu geklickt oder getippt |
| `pressed` | `Set<String>` | neu gedrueckte Aktionen wie bei `GameCanvas#pressed` |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NONE` | `GameDrawList.Input` | – | Nichts gedrueckt, Zeiger ausserhalb. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Input(double mouseX, double mouseY, boolean clicked, Set<String> pressed)` | – | `mouseX`<br>`mouseY`<br>`clicked`<br>`pressed` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double mouseX()` | – | – | – | – |
| `double mouseY()` | – | – | – | – |
| `boolean clicked()` | – | – | – | – |
| `Set<String> pressed()` | – | – | – | – |

## `GameDrawList.Line`

```text
static final record GameDrawList.Line implements GameDrawList.Command
```

Linie.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x1` | `double` | Anfang |
| `y1` | `double` | Anfang |
| `x2` | `double` | Ende |
| `y2` | `double` | Ende |
| `width` | `double` | Strichbreite |
| `color` | `String` | Farbe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Line(double x1, double y1, double x2, double y2, double width, String color)` | – | `x1`<br>`y1`<br>`x2`<br>`y2`<br>`width`<br>`color` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x1()` | – | – | – | – |
| `double y1()` | – | – | – | – |
| `double x2()` | – | – | – | – |
| `double y2()` | – | – | – | – |
| `double width()` | – | – | – | – |
| `String color()` | – | – | – | – |

## `GameDrawList.Rect`

```text
static final record GameDrawList.Rect implements GameDrawList.Command
```

Rechteck.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | links |
| `y` | `double` | oben |
| `w` | `double` | Breite |
| `h` | `double` | Hoehe |
| `color` | `String` | Farbe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Rect(double x, double y, double w, double h, String color)` | – | `x`<br>`y`<br>`w`<br>`h`<br>`color` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double w()` | – | – | – | – |
| `double h()` | – | – | – | – |
| `String color()` | – | – | – | – |

## `GameDrawList.Text`

```text
static final record GameDrawList.Text implements GameDrawList.Command
```

Text.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `text` | `String` | Text ohne Auswertung von Tags |
| `x` | `double` | links |
| `y` | `double` | Grundlinie |
| `color` | `String` | Farbe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Text(String text, double x, double y, String color)` | – | `text`<br>`x`<br>`y`<br>`color` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String text()` | – | – | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `String color()` | – | – | – | – |

## `GameFault`

```text
final class GameFault extends RuntimeException
```

Eine Ausnahme aus einer eigenen Java-Klasse; `getCause()` ist die urspruengliche.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GameFault(String message, Throwable cause)` | Verpackt eine Ausnahme. | `message`: Meldung<br>`cause`: urspruengliche Ausnahme | – |

## `GrammarFuzzer`

```text
final class GrammarFuzzer
```

Erzeugt vJava-Programme direkt aus einer EBNF-Grammatik (`#5303`): ausgehend von einer Startregel werden Alternativen, Optionen und Wiederholungen zufällig abgeleitet. Ein Seed legt jedes Programm eindeutig fest, ein Fehlerfall lässt sich so mit seinem Seed reproduzieren. Gültige Ableitungen und gezielt beschädigte Varianten (Löschen, Einfügen, Abschneiden, Zeilen duplizieren) sind beide Bestandteil der Ausgabe. Terminierung: ab einer Tiefe- oder Längengrenze wird nur noch die Alternative mit der kürzesten möglichen Ableitung gewählt. Die Kürzestlängen werden vorab als Fixpunkt berechnet.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GrammarFuzzer fromEbnf(String ebnf)` | Liest die Regeln aus EBNF-Text (`Name = Ausdruck ;`, Kommentare `(* … *)`). | `ebnf`: EBNF-Quelltext, z. B. aus `docs/VJAVA_EBNF.md` | Fuzzer für die Grammatik | `IllegalArgumentException`: wenn die Startregel `Script` fehlt |
| `String program(long seed)` | Erzeugt ein Programm aus einer Startregel. Der Seed bestimmt Ableitung und Mutation vollständig. | `seed`: Seed des Programms | Quelltext (gültig oder beschädigt) | – |
| `Set<String> ruleNames()` | Liefert die Regelnamen der Grammatik. | – | Regelnamen | – |

## `GreenElement`

```text
sealed interface GreenElement
```

Unveränderliches, positionsfreies Element des Green-Trees (`#5224`). Green-Elemente kennen nur ihre Art, ihre Breite in UTF-16-Zeichen und (bei Knoten) ihre Kinder, aber weder Eltern noch absolute Positionen. Dadurch können unveränderte Teilbäume zwischen zwei Versionen eines Dokuments strukturell geteilt werden; Positionen und Elternzeiger liefern erst die Red-Fassaden (`SyntaxNode`, `SyntaxToken`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VJavaSyntaxKind kind()` | Liefert die Art. | – | Token- oder Knotenart | – |
| `int width()` | Liefert die Textbreite in UTF-16-Zeichen. | – | Breite | – |
| `void appendText(StringBuilder out)` | Hängt den verlustfreien Quelltext des Elements an. | `out`: Ziel | – | – |

## `GreenNode`

```text
final class GreenNode implements GreenElement
```

Unveränderlicher innerer Knoten des Green-Trees (`#5224`). Ein Knoten speichert Art, Kinder und die summierte Breite. Gleichheit ist Identität: zwei Versionen eines Dokuments teilen einen Teilbaum genau dann, wenn sie dasselbe Objekt referenzieren.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GreenNode(VJavaSyntaxKind kind, List<? extends GreenElement> children)` | Erzeugt einen Knoten. | `kind`: Knotenart<br>`children`: Kinder in Quellreihenfolge | `IllegalArgumentException`: wenn `kind` eine Token-Art ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VJavaSyntaxKind kind()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int childCount()` | Liefert die Anzahl der Kinder. | – | Anzahl | – |
| `GreenElement child(int index)` | Liefert ein Kind. | `index`: Index | Kind | – |
| `List<GreenElement> children()` | Liefert die Kinder als unveränderliche Sicht. | – | Kinder | – |
| `GreenToken firstToken()` | Liefert das erste Token des Teilbaums. | – | erstes Token oder `null` bei leerem Teilbaum | – |
| `String text()` | Liefert den verlustfreien Quelltext des Teilbaums. | – | Text | – |
| `void appendText(StringBuilder out)` | – | `out` | – | – |
| `String toString()` | – | – | – | – |

## `GreenNodeCache`

```text
final class GreenNodeCache
```

Internierungs-Cache für Green-Elemente (`#5224`). Token werden nach (Art, Text), kleine Knoten (höchstens `MAX_INTERNED_CHILDREN` Kinder) nach (Art, Kind-Identitäten) dedupliziert. Da Kinder bereits interniert sind, ist Identitätsgleichheit der Kinder gleich struktureller Gleichheit. Dadurch teilen sich auch neu geparste Bereiche häufige Teilbäume (Namen, Literale, Zeilenumbrüche) mit dem Vorgänger. Ein Cache gehört zu einem Dokument und ist nicht threadsicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_INTERNED_CHILDREN` | `int` | `3` | Maximale Kinderzahl, bis zu der Knoten interniert werden. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GreenNodeCache()` | Erzeugt einen leeren Cache. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `GreenToken token(VJavaSyntaxKind kind, String text)` | Liefert das internierte Token zu Art und Text. | `kind`: Token-Art<br>`text`: exakter Text | interniertes Token | – |
| `GreenNode node(VJavaSyntaxKind kind, List<GreenElement> children)` | Liefert einen (bei wenigen Kindern internierten) Knoten. | `kind`: Knotenart<br>`children`: Kinder | Knoten | – |
| `int size()` | Liefert die Anzahl internierter Elemente. | – | Token plus Knoten | – |
| `long hits()` | Liefert die Anzahl der Cache-Treffer. | – | Treffer | – |
| `long misses()` | Liefert die Anzahl der Neuanlagen. | – | Fehlzugriffe | – |

## `GreenToken`

```text
final class GreenToken implements GreenElement
```

Unveränderliches Blatt des Green-Trees: Token-Art plus exakter Quelltext (`#5224`). Instanzen werden über `GreenNodeCache#token(VJavaSyntaxKind, String)` interniert; gleiche Token sind daher in der Regel identisch (`==`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GreenToken(VJavaSyntaxKind kind, String text)` | Erzeugt ein Token. | `kind`: Token-Art<br>`text`: exakter Quelltext | `IllegalArgumentException`: wenn `kind` eine Knotenart ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VJavaSyntaxKind kind()` | – | – | – | – |
| `String text()` | Liefert den exakten Quelltext. | – | Text | – |
| `int width()` | – | – | – | – |
| `void appendText(StringBuilder out)` | – | `out` | – | – |
| `String toString()` | – | – | – | – |

## `HotReloadWatcher`

```text
final class HotReloadWatcher
```

Non-blocking polling watcher detecting additions, modifications, and deletions of `**&#47;*.vjava` scripts, `**&#47;*.java` game classes and `project.vjava.json` under a KAGAYAKI project root. Excludes the same build and runtime directories as `ProjectScanner` (`.git`, `build`, `.gradle`, `saves`, `out`, `dist`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HotReloadWatcher(Path projectRoot)` | Creates a polling watcher rooted at `projectRoot`. | `projectRoot`: existing KAGAYAKI project directory | `IllegalArgumentException`: if `projectRoot` does not exist or is not a directory |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void initializeSnapshot()` | Captures the initial baseline of all watched files without emitting a delta. | – | – | `UncheckedIOException`: if filesystem traversal fails |
| `HotReloadWatcher.ReloadDelta pollChanges()` | Polls the filesystem for changes since the previous snapshot and updates the internal baseline. | – | immutable `ReloadDelta` describing added, modified, and deleted files | `UncheckedIOException`: if filesystem traversal fails |
| `Path getProjectRoot()` | Returns the normalized project root directory watched by this instance. | – | normalized project root path | – |

## `HotReloadWatcher.ReloadDelta`

```text
static final record HotReloadWatcher.ReloadDelta
```

Immutable change delta produced by `pollChanges()`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `added` | `List<Path>` | newly discovered watched files |
| `modified` | `List<Path>` | watched files whose `lastModifiedTime` or byte size changed |
| `deleted` | `List<Path>` | previously tracked files that no longer exist |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReloadDelta(List<Path> added, List<Path> modified, List<Path> deleted)` | Ensures all delta lists are unmodifiable and non-null. | `added`<br>`modified`<br>`deleted` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean hasChanges()` | Returns `true` if any file was added, modified, or deleted. | – | `true` when changes are present | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<Path> added()` | – | – | – | – |
| `List<Path> modified()` | – | – | – | – |
| `List<Path> deleted()` | – | – | – | – |

## `IcuMessageCompiler`

```text
final class IcuMessageCompiler
```

Parser und Compiler für ICU-MessageFormat-Muster mit CLDR-Pluralregeln (`#2623`). Unterstützt die ICU-Syntax (wie in ICU4J `MessageFormat` mit `ApostropheMode.DOUBLE_OPTIONAL`): einfache Argumente `{name}`, `{n, number[, integer|percent|currency|::skeleton|muster]}`, `{d, date|time[, short|medium|long|full|::skeleton]}`, verschachtelte `plural`/`selectordinal` (inklusive `offset:`, exakten Treffern `=n` und `#`) und `select`. Das Muster wird einmalig (z. B. beim `.vjava`-Build) in einen unveränderlichen, typgeprüften Knotenbaum (`Node`) übersetzt; `CompiledMessage#argumentTypes()` liefert die abgeleitete Typsignatur, `CompiledMessage#format(Map)` prüft die Argumenttypen. Hinweis: Es wird kein JVM-Bytecode erzeugt, sondern ein vorab validierter Baum. Number-Skeletons: `percent`, `currency/XXX`, `precision-integer`, `.00`/`.0#`, `group-off`, `sign-always`, `scale/N`. Date-Skeletons werden über `DateTimeFormatter#ofLocalizedPattern(String)` (JDK-CLDR-Daten) aufgelöst.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static IcuMessageCompiler.CompiledMessage compile(String pattern, Locale locale)` | Parst und kompiliert ein Muster. | `pattern`: ICU-MessageFormat-Muster<br>`locale`: Locale für Zahlen, Daten und Pluralregeln | kompilierte Nachricht | `IllegalArgumentException`: bei Syntax- oder Typfehlern (mit Position) |
| `static Map<String, IcuMessageCompiler.CompiledMessage> compileAll(Map<String, String> patterns, Locale locale)` | Kompiliert alle Muster einer Tabelle (z. B. aller `.vjava`-Übersetzungen beim Build) und sammelt Fehler. | `patterns`: Schlüssel → Muster<br>`locale`: Locale | Schlüssel → kompilierte Nachricht | `IllegalArgumentException`: mit allen Fehlermeldungen, falls mindestens ein Muster ungültig ist |

## `IcuMessageCompiler.ArgType`

```text
static final enum IcuMessageCompiler.ArgType
```

Abgeleiteter Argumenttyp.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ANY` | Beliebiger Wert (über `String#valueOf(Object)`). |
| `NUMBER` | Zahl (`plural`, `selectordinal`, `number`). |
| `DATE` | Datum/Zeit (`date`, `time`). |
| `SELECT` | Auswahlschlüssel (`select`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static IcuMessageCompiler.ArgType[] values()` | – | – | – | – |
| `static IcuMessageCompiler.ArgType valueOf(String name)` | – | `name` | – | – |

## `IcuMessageCompiler.CompiledMessage`

```text
static final class IcuMessageCompiler.CompiledMessage
```

Kompilierte, unveränderliche Nachricht.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String pattern()` | Liefert das Quellmuster. | – | Muster | – |
| `Locale locale()` | Liefert die Locale. | – | Locale | – |
| `List<IcuMessageCompiler.Node> nodes()` | Liefert den Wurzel-Knotenbaum. | – | Knoten | – |
| `Map<String, IcuMessageCompiler.ArgType> argumentTypes()` | Liefert die abgeleiteten Argumenttypen. | – | Name → Typ | – |
| `String format(Map<String, ?> args)` | Formatiert die Nachricht. | `args`: Argumente nach Name | formatierter Text | `IllegalArgumentException`: wenn ein Argument fehlt oder den falschen Typ hat |
| `String toString()` | – | – | – | – |

## `IcuMessageCompiler.DateArg`

```text
static final record IcuMessageCompiler.DateArg implements IcuMessageCompiler.Node
```

Datums-/Zeitargument.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Argumentname |
| `time` | `boolean` | `true` für `time` |
| `style` | `String` | Stil (`null`, `short`, `medium`, `long`, `full` oder `::skeleton`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DateArg(String name, boolean time, String style)` | – | `name`<br>`time`<br>`style` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `boolean time()` | – | – | – | – |
| `String style()` | – | – | – | – |

## `IcuMessageCompiler.Node`

```text
static sealed interface IcuMessageCompiler.Node
```

Knoten des kompilierten Nachrichtenbaums.

## `IcuMessageCompiler.NumberArg`

```text
static final record IcuMessageCompiler.NumberArg implements IcuMessageCompiler.Node
```

Zahlenargument.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Argumentname |
| `style` | `String` | Stil (`null`, `integer`, `percent`, `currency`, `::skeleton` oder Muster) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NumberArg(String name, String style)` | – | `name`<br>`style` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String style()` | – | – | – | – |

## `IcuMessageCompiler.PluralArg`

```text
static final record IcuMessageCompiler.PluralArg implements IcuMessageCompiler.Node
```

Plural- bzw. Ordinal-Auswahl.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Argumentname |
| `ordinal` | `boolean` | `true` für `selectordinal` |
| `offset` | `BigDecimal` | Offset |
| `exact` | `Map<BigDecimal, List<IcuMessageCompiler.Node>>` | exakte Fälle (`=n`) |
| `cases` | `Map<String, List<IcuMessageCompiler.Node>>` | Kategorie-Fälle (Schlüsselwort → Nachricht) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PluralArg(String name, boolean ordinal, BigDecimal offset, Map<BigDecimal, List<IcuMessageCompiler.Node>> exact, Map<String, List<IcuMessageCompiler.Node>> cases)` | Kopiert die Fälle. | `name`: Argumentname<br>`ordinal`: Ordinal<br>`offset`: Offset<br>`exact`: exakte Fälle<br>`cases`: Kategorie-Fälle | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `boolean ordinal()` | – | – | – | – |
| `BigDecimal offset()` | – | – | – | – |
| `Map<BigDecimal, List<IcuMessageCompiler.Node>> exact()` | – | – | – | – |
| `Map<String, List<IcuMessageCompiler.Node>> cases()` | – | – | – | – |

## `IcuMessageCompiler.Pound`

```text
static final record IcuMessageCompiler.Pound implements IcuMessageCompiler.Node
```

`#`-Platzhalter innerhalb eines Pluralfalls.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `argName` | `String` | Name des umschließenden Pluralarguments |
| `offset` | `BigDecimal` | Offset des umschließenden Pluralarguments |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Pound(String argName, BigDecimal offset)` | – | `argName`<br>`offset` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String argName()` | – | – | – | – |
| `BigDecimal offset()` | – | – | – | – |

## `IcuMessageCompiler.SelectArg`

```text
static final record IcuMessageCompiler.SelectArg implements IcuMessageCompiler.Node
```

Auswahl nach Schlüssel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Argumentname |
| `cases` | `Map<String, List<IcuMessageCompiler.Node>>` | Fälle (Schlüssel → Nachricht, muss `other` enthalten) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SelectArg(String name, Map<String, List<IcuMessageCompiler.Node>> cases)` | Kopiert die Fälle. | `name`: Argumentname<br>`cases`: Fälle | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `Map<String, List<IcuMessageCompiler.Node>> cases()` | – | – | – | – |

## `IcuMessageCompiler.SimpleArg`

```text
static final record IcuMessageCompiler.SimpleArg implements IcuMessageCompiler.Node
```

Einfaches Argument `{name}`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Argumentname |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SimpleArg(String name)` | – | `name` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |

## `IcuMessageCompiler.Text`

```text
static final record IcuMessageCompiler.Text implements IcuMessageCompiler.Node
```

Literaler Text.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `text` | `String` | Text |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Text(String text)` | – | `text` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String text()` | – | – | – | – |

## `IcuMessageExtractor`

```text
final class IcuMessageExtractor
```

Extraktor für ICU-MessageFormat-Konstrukte in Spiel- und Übersetzungstexten (`#2648`, `#2628`). Findet verschachtelte `{n, plural, ...}`-, `selectordinal`- und `{g, select, ...}`-Ausdrücke in einer Textzeile, zerlegt sie in einzelne Übersetzungs-`Slot`s und erzeugt für eine Zielsprache ein leeres Gerüst, das automatisch alle CLDR-Pluralkategorien der Zielsprache enthält (z. B. `one few many other` für Polnisch). Exakte Selektoren (`=0`), `offset:` und alle `select`-Schlüssel bleiben erhalten, weil sie sprachunabhängig sind.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean containsIcu(String text)` | Prüft, ob ein Text mindestens einen ICU-Auswahlausdruck enthält. | `text`: Text | `true`, wenn vorhanden | – |
| `static List<IcuMessageExtractor.Expression> findExpressions(String text)` | Findet alle Ausdrücke auf oberster Ebene; gewöhnliche Formatierungs-Tags (etwa `b` in geschweiften Klammern) und doppelte öffnende Klammern als Escape werden übersprungen. | `text`: Text | Ausdrücke in Textreihenfolge | – |
| `static List<IcuMessageExtractor.Argument> arguments(String expression)` | Liefert alle (auch verschachtelten) Auswahlargumente eines Ausdrucks. | `expression`: einzelner Ausdruck | eindeutige Argumente in Auftrittsreihenfolge | `IllegalArgumentException`: bei ungültigem ICU-Muster (z. B. fehlendem `other`-Fall) |
| `static List<IcuMessageExtractor.Slot> decompose(String text, String targetLanguage)` | Zerlegt alle Ausdrücke eines Textes in Übersetzungs-Slots für die Zielsprache. | `text`: Quelltext<br>`targetLanguage`: Zielsprache (BCP-47-Code oder Engine-Sprachname) | Slots in Reihenfolge | `IllegalArgumentException`: bei ungültigem ICU-Muster |
| `static String skeleton(String text, String targetLanguage)` | Erzeugt das leere Übersetzungsgerüst eines Textes: jeder Ausdruck wird durch eine Kopie mit leeren Zweigen ersetzt, die alle CLDR-Pluralkategorien der Zielsprache enthält; Text außerhalb der Ausdrücke entfällt. | `text`: Quelltext<br>`targetLanguage`: Zielsprache (BCP-47-Code oder Engine-Sprachname) | Gerüst (leer, wenn der Text keinen ICU-Ausdruck enthält) | `IllegalArgumentException`: bei ungültigem ICU-Muster |

## `IcuMessageExtractor.Argument`

```text
static final record IcuMessageExtractor.Argument
```

Von einem Ausdruck referenziertes Auswahlargument.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Argumentname |
| `kind` | `IcuMessageExtractor.Kind` | Art |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Argument(String name, IcuMessageExtractor.Kind kind)` | – | `name`<br>`kind` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `IcuMessageExtractor.Kind kind()` | – | – | – | – |

## `IcuMessageExtractor.Expression`

```text
static final record IcuMessageExtractor.Expression
```

Ein Ausdruck auf oberster Ebene eines Textes.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `start` | `int` | Index der öffnenden Klammer |
| `end` | `int` | Index hinter der schließenden Klammer |
| `text` | `String` | Ausdruckstext inklusive äußerer Klammern |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Expression(int start, int end, String text)` | – | `start`<br>`end`<br>`text` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int start()` | – | – | – | – |
| `int end()` | – | – | – | – |
| `String text()` | – | – | – | – |

## `IcuMessageExtractor.Kind`

```text
static final enum IcuMessageExtractor.Kind
```

Art eines ICU-Auswahlarguments.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PLURAL` | Kardinalplural. |
| `SELECTORDINAL` | Ordinalplural. |
| `SELECT` | Schlüsselauswahl. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static IcuMessageExtractor.Kind[] values()` | – | – | – | – |
| `static IcuMessageExtractor.Kind valueOf(String name)` | – | `name` | – | – |

## `IcuMessageExtractor.Slot`

```text
static final record IcuMessageExtractor.Slot
```

Einzelne zu übersetzende Stelle eines zerlegten Ausdrucks.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `path` | `String` | Pfad der Fallkette, z. B. `gender=female/count:few` |
| `sourceText` | `String` | Quelltext des Falls ohne verschachtelte Ausdrücke |
| `addedForTarget` | `boolean` | `true`, wenn die Kategorie in der Quelle fehlt und für das Ziel ergänzt wurde |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Slot(String path, String sourceText, boolean addedForTarget)` | – | `path`<br>`sourceText`<br>`addedForTarget` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String path()` | – | – | – | – |
| `String sourceText()` | – | – | – | – |
| `boolean addedForTarget()` | – | – | – | – |

## `IncrementalScriptDocument`

```text
final class IncrementalScriptDocument
```

Inkrementeller Lexer und AST-Reconciler für das Echtzeit-Editieren (`#1232`). `apply` re-lext und re-parst über `VJavaCstParser#reparse` nur den Bereich zwischen den Top-Level-Ankern (Labels/Blöcke) um die Änderung. Syntax-Runs und Fehler werden je Top-Level-Knoten mit relativen Offsets zwischengespeichert; unveränderte Knoten (gleiche Green-Instanz) werden nicht erneut durchlaufen. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IncrementalScriptDocument(String text)` | Öffnet ein Dokument. | `text`: Skripttext | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void apply(VJavaSyntaxTree.Edit edit)` | Wendet eine Änderung an und gleicht Runs und Fehler ab. | `edit`: Textänderung | – | – |
| `VJavaSyntaxTree tree()` | Aktueller Syntaxbaum. | – | Baum | – |
| `int recomputedBlocks()` | Anzahl der beim letzten Abgleich neu berechneten Top-Level-Knoten. | – | Zahl | – |
| `List<VJavaSyntaxTree.SyntaxError> errors()` | Alle Syntaxfehler in Quellreihenfolge. | – | Fehler | – |
| `List<IncrementalScriptDocument.SyntaxRun> runs(int from, int to)` | Syntax-Runs, die den Bereich `[from, to)` schneiden (z. B. der sichtbare Editorausschnitt). | `from`: Startoffset<br>`to`: Endoffset | Runs in Quellreihenfolge | – |

## `IncrementalScriptDocument.SyntaxRun`

```text
static final record IncrementalScriptDocument.SyntaxRun
```

Zusammenhängendes Token für die Einfärbung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `offset` | `int` | Zeichenoffset im Dokument |
| `length` | `int` | Länge |
| `kind` | `VJavaSyntaxKind` | Token-Art |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SyntaxRun(int offset, int length, VJavaSyntaxKind kind)` | – | `offset`<br>`length`<br>`kind` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int offset()` | – | – | – | – |
| `int length()` | – | – | – | – |
| `VJavaSyntaxKind kind()` | – | – | – | – |

## `InkJsonTranspiler`

```text
final class InkJsonTranspiler
```

Transpiler von kompilierten Inkle-Ink-Stories (`.ink.json`, Runtime-Format ab Version 20) in kanonische `.vjava`-Story-Flowchart-Knoten (`#4234`). Abbildung: • Knot → `label knot`, Stitch → `label knot.stitch`, Wurzelinhalt → `label start`. Jeder per Divert, Choice oder Fall-through erreichbare innere Container (Gathers `g-N`, Choice-Zweige `c-N`, positionsbezogene Diverts) wird ein eigenes Label mit statisch bestimmter Fortsetzung; relative Pfade (`.^.^.c-0`) werden wie in der Ink-Runtime aufgelöst. • Text → Erzähler-Dialogzeile (Glue `<>` verbindet Zeilen, Tags werden als Kommentar bewahrt), Divert → `jump`, bedingter Divert → `if ...: jump`, Tunnel → `call`/ `return`. • Choices (`*`/`+`, Start- und Nur-Choice-Inhalt, Bedingung, Once-only) → `menu`; Once-only über die Zustandsvariable `ink_seen_<label>`. • Globale Variablen (`global decl`) → `default`, `VAR=`/`temp=` → `$`, Ausdrücke der Ink-Stackmaschine werden zu vJava-Ausdrücken zurückgeführt. Nicht abbildbare Konstrukte (z. B. `seq`, `visit`, Listen, Fallback-Choices) bricht der Transpiler nicht ab, sondern meldet sie in `Result#unsupported()`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static InkJsonTranspiler.Result transpile(String inkJson)` | Übersetzt eine kompilierte Ink-Story. | `inkJson`: Inhalt der `.ink.json`-Datei | Ergebnis mit dem `.vjava`-Quelltext | `IllegalArgumentException`: bei ungültigem JSON oder fehlender `root`/`inkVersion` |

## `InkJsonTranspiler.Result`

```text
static final record InkJsonTranspiler.Result
```

Ergebnis einer Transpilation.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `vjava` | `String` | erzeugter `.vjava`-Quelltext |
| `labels` | `List<String>` | alle erzeugten Labelnamen in Ausgabereihenfolge |
| `knots` | `int` | Anzahl der Knots |
| `stitches` | `int` | Anzahl der Stitches |
| `textLines` | `int` | Anzahl erzeugter Textzeilen |
| `choices` | `int` | Anzahl der Choice-Optionen |
| `diverts` | `int` | Anzahl der Diverts (inklusive Tunnel- und Funktionsaufrufe) |
| `variables` | `int` | Anzahl globaler Variablen |
| `unsupported` | `List<String>` | Beschreibung aller nicht abgebildeten Konstrukte (leer bei verlustfreier Übersetzung) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(String vjava, List<String> labels, int knots, int stitches, int textLines, int choices, int diverts, int variables, List<String> unsupported)` | Kopiert die Listen. | `vjava`<br>`labels`<br>`knots`<br>`stitches`<br>`textLines`<br>`choices`<br>`diverts`<br>`variables`<br>`unsupported` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String vjava()` | – | – | – | – |
| `List<String> labels()` | – | – | – | – |
| `int knots()` | – | – | – | – |
| `int stitches()` | – | – | – | – |
| `int textLines()` | – | – | – | – |
| `int choices()` | – | – | – | – |
| `int diverts()` | – | – | – | – |
| `int variables()` | – | – | – | – |
| `List<String> unsupported()` | – | – | – | – |

## `JavaBlockCompiler`

```text
final class JavaBlockCompiler
```

In-memory Java 21 compiler for embedded `@->{ ... }<<` script blocks inside `VJavaAst.ProjectAst`. Uses `ToolProvider#getSystemJavaCompiler()` with an in-memory `ForwardingJavaFileManager` and dedicated `ClassLoader`. Each block is cleanly partitioned (while respecting string literals, text blocks, character literals, and comments) into explicit `import` statements, user-defined class/interface/record/enum declarations, top-level static helper members, and executable snippet body statements. All user-defined types and static helpers are aggregated into `de.swfdtf.vjava.gen.VJavaUserTypes` (normalizing top-level types to `public static ...`) and compiled prior to individual executable snippets `de.swfdtf.vjava.gen.VJavaSnippet_<i>` implementing `VJavaExecutable`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `GENERATED_PACKAGE` | `String` | `"de.swfdtf.vjava.gen"` | Generated package for in-memory compiled script classes and user types. |
| `USER_TYPES_SIMPLE_NAME` | `String` | `"VJavaUserTypes"` | Simple class name of the aggregated user type container. |
| `USER_TYPES_BINARY_NAME` | `String` | `"de.swfdtf.vjava.gen.VJavaUserTypes"` | Binary class name of the aggregated user type container. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `JavaBlockCompiler()` | Creates a new `JavaBlockCompiler` instance. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `JavaBlockCompiler setSandboxEnabled(boolean sandboxEnabled)` | Enables or disables the security allowlist sandbox checking `@->{ ... }<<` Java blocks. | `sandboxEnabled`: `true` to reject filesystem, process, network, and reflection APIs | `this` for fluent chaining | – |
| `boolean isSandboxEnabled()` | Returns whether the embedded Java block security sandbox is active. | – | `true` if sandbox checks are active | – |
| `JavaBlockCompiler.CompiledBytecodePackage compileToBytecode(VJavaAst.ProjectAst project)` | Compiles all `VJavaAst.JavaBlockNode` instances in `project` and returns the raw JVM class bytecode package suitable for `CompiledScriptBundle` serialization (`#0080`). | `project`: unified project AST (must not be `null`) | immutable `CompiledBytecodePackage` | `VJavaCompileException`: if any block fails Java compilation |
| `static JavaBlockCompiler.CompiledProjectBlocks loadFromBytecode(JavaBlockCompiler.CompiledBytecodePackage pkg)` | Instantiates `CompiledProjectBlocks` directly from precompiled JVM bytecode without invoking `ToolProvider.getSystemJavaCompiler()` (`#0080`). | `pkg`: precompiled bytecode package (must not be `null`) | ready-to-run `CompiledProjectBlocks` | – |
| `JavaBlockCompiler.CompiledProjectBlocks compile(VJavaAst.ProjectAst project)` | Compiles all `VJavaAst.JavaBlockNode` instances in `project` (top-level blocks as well as blocks nested inside labels, conditionals, and menu choices). | `project`: unified project AST | compiled block registry and classloader | `VJavaCompileException`: if any block fails Java compilation |
| `JavaBlockCompiler.CompiledProjectBlocks compile(List<VJavaAst.JavaBlockNode> blocks)` | Compiles an ordered list of `VJavaAst.JavaBlockNode` instances into in-memory bytecode. | `blocks`: ordered list of Java blocks to compile | compiled block registry and classloader | `VJavaCompileException`: if any block fails Java compilation |
| `JavaBlockCompiler.CompiledProjectBlocks compile(List<VJavaAst.JavaBlockNode> blocks, Path projectRoot)` | Compiles an ordered list of `VJavaAst.JavaBlockNode` instances with optional on-disk bytecode caching under `<projectRoot>/build/.vjava-cache`. | `blocks`: ordered list of Java blocks to compile<br>`projectRoot`: optional project root enabling `build/.vjava-cache` persistence (nullable) | compiled block registry and classloader | `VJavaCompileException`: if any block fails Java compilation |
| `static List<VJavaAst.JavaBlockNode> collectJavaBlocks(VJavaAst.ProjectAst project)` | Collects all `VJavaAst.JavaBlockNode` instances across top-level declarations and nested label, conditional, and menu choice statements in deterministic execution order. | `project`: unified project AST | ordered list of all Java blocks | – |

## `JavaBlockCompiler.CompiledBytecodePackage`

```text
static final record JavaBlockCompiler.CompiledBytecodePackage
```

Serializable snapshot of compiled JVM bytecode and block-to-class mappings for runtime-compiler-free release startup (`#0080`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `hasUserTypes` | `boolean` | whether shared user types exist in `VJavaUserTypes` |
| `classBytecode` | `Map<String, byte[]>` | ordered map of binary class name to JVM class bytes |
| `snippetClassByBlockId` | `Map<String, String>` | mapping from `@->{ ... }<<` block ID to snippet class name |
| `emptyBlockIds` | `Set<String>` | block IDs whose body contained only declarations/imports |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CompiledBytecodePackage(boolean hasUserTypes, Map<String, byte[]> classBytecode, Map<String, String> snippetClassByBlockId, Set<String> emptyBlockIds)` | Enforces non-null fields and deep immutable copies of byte arrays and collections. | `hasUserTypes`<br>`classBytecode`<br>`snippetClassByBlockId`<br>`emptyBlockIds` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean hasUserTypes()` | – | – | – | – |
| `Map<String, byte[]> classBytecode()` | – | – | – | – |
| `Map<String, String> snippetClassByBlockId()` | – | – | – | – |
| `Set<String> emptyBlockIds()` | – | – | – | – |

## `JavaBlockCompiler.CompiledProjectBlocks`

```text
static final class JavaBlockCompiler.CompiledProjectBlocks
```

Registry of compiled `VJavaExecutable` snippets and user-defined types for a project.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VJavaExecutable getExecutable(String blockId)` | Returns the compiled executable for `blockId`, or `null` if not registered. | `blockId`: block identifier from `VJavaAst.JavaBlockNode#id()` | compiled `VJavaExecutable` or `null` | – |
| `VJavaExecutable requireExecutable(String blockId)` | Returns the compiled executable for `blockId`, throwing if absent. | `blockId`: block identifier | compiled `VJavaExecutable` | – |
| `boolean hasExecutable(String blockId)` | Returns whether a compiled executable exists for `blockId`. | `blockId`: block identifier | `true` if compiled | – |
| `Map<String, VJavaExecutable> getExecutables()` | Returns an unmodifiable map of all compiled block executables keyed by block ID. | – | immutable block-to-executable map | – |
| `ClassLoader getClassLoader()` | Returns the in-memory `ClassLoader` holding all compiled user types and snippets. | – | compiled class loader | – |
| `Class<?> loadUserType(String simpleName)` | Loads a user-defined class/interface/record/enum declared inside `@->{ ... }<<` blocks. | `simpleName`: simple name (e.g., `"SpezialGegenstand"`) or qualified binary name | loaded `Class` object | `IllegalArgumentException`: if no matching compiled type exists |
| `Optional<Class<?>> findUserType(String simpleName)` | Attempts to load a user-defined compiled type by simple or binary name. | `simpleName`: simple or qualified type name | optional loaded `Class` | – |
| `boolean hasUserTypes()` | Returns whether any shared user types or static helpers were compiled into `VJavaUserTypes`. | – | `true` if `VJavaUserTypes` was generated | – |
| `int size()` | Returns the total number of registered block executables. | – | compiled executable count | – |

## `LanguageEdition`

```text
final enum LanguageEdition
```

Sprachversions-Editionen einer `.vjava`-Datei (`#5335`). Eine Datei erklärt ihre Edition in einer Kommentarzeile im Dateikopf (vor dem ersten Befehl), etwa `// vJava-Edition: 1.1`. Fehlt die Angabe, gilt `CURRENT`. Edition `1.1` ist der heutige Sprachstand: ihre Schlüsselwörter sind die bestehenden, daher wird eine so gekennzeichnete Datei unverändert geparst. Weitere Editionen und Migrationshilfen sind in der Spezifikation noch nicht festgelegt; unbekannte Editionen werden mit einem Parsefehler abgelehnt.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `V1_1` | vJava 1.1: heutiger Sprachstand mit den bestehenden Schlüsselwörtern. |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CURRENT` | `LanguageEdition` | – | Edition für Dateien ohne Editionsangabe. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LanguageEdition[] values()` | – | – | – | – |
| `static LanguageEdition valueOf(String name)` | – | `name` | – | – |
| `String version()` | Liefert die Versionskennung dieser Edition. | – | Versionskennung, z. B. `1.1` | – |
| `static Optional<LanguageEdition> ofVersion(String version)` | Sucht die Edition zu einer Versionskennung. | `version`: Versionskennung, z. B. `1.1` | die Edition oder leer, wenn die Version unbekannt ist | – |
| `static Optional<String> declaredVersion(String source)` | Liest die im Dateikopf angegebene Versionskennung aus. Nur Leerzeilen und Kommentarzeilen vor der ersten Anweisung werden betrachtet. | `source`: Quelltext einer Datei | die angegebene Kennung oder leer, wenn der Kopf keine Angabe enthält | – |
| `static LanguageEdition of(String source)` | Ermittelt die Edition einer Datei aus ihrem Kopf. | `source`: Quelltext einer Datei | die Edition der Datei; `CURRENT`, wenn keine Angabe vorliegt | `IllegalArgumentException`: wenn die angegebene Version unbekannt ist |
| `static VJavaAst.ScriptFileAst parse(Path filePath, String source)` | Parst eine Datei unter Beachtung ihrer Edition. Ohne Angabe gilt `CURRENT`. | `filePath`: logischer Pfad der Datei<br>`source`: Quelltext | geparster Dateibaum | `VJavaParseException`: wenn die Edition unbekannt ist oder das Parsen fehlschlägt |

## `LayoutResolver`

```text
final class LayoutResolver
```

Offside-Regel für block-basierte Dialogabschnitte (`#5332`): erzeugt aus der Einrückung virtuelle `INDENT`- und `DEDENT`-Token. Innerhalb offener Klammern und in `@->{ ... }<<`-Blöcken gilt die Regel nicht. Tabs und Leerzeichen werden nie ineinander umgerechnet: Die Einrückung einer Zeile muss zeichengenau auf der des offenen Blocks aufbauen und darf in der ganzen Datei nur eine der beiden Zeichenarten verwenden. Pro Datei entsteht für diesen Fehler genau eine Diagnose an der ersten betroffenen Zeile.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LayoutResolver.Result resolve(String source, String sourceFile)` | Löst das Layout eines Skripts auf. | `source`: Quelltext<br>`sourceFile`: Dateiname für Diagnosen | Token und Diagnosen | – |

## `LayoutResolver.Kind`

```text
static final enum LayoutResolver.Kind
```

Art eines Layout-Tokens.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LINE` | Inhaltszeile. |
| `INDENT` | Virtueller Blockbeginn. |
| `DEDENT` | Virtuelles Blockende. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LayoutResolver.Kind[] values()` | – | – | – | – |
| `static LayoutResolver.Kind valueOf(String name)` | – | `name` | – | – |

## `LayoutResolver.LayoutToken`

```text
static final record LayoutResolver.LayoutToken
```

Layout-Token.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `LayoutResolver.Kind` | Art |
| `text` | `String` | getrimmter Zeileninhalt bei `Kind#LINE`, sonst leer |
| `line` | `int` | 1-basierte Zeile |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LayoutToken(LayoutResolver.Kind kind, String text, int line)` | – | `kind`<br>`text`<br>`line` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `LayoutResolver.Kind kind()` | – | – | – | – |
| `String text()` | – | – | – | – |
| `int line()` | – | – | – | – |

## `LayoutResolver.Result`

```text
static final record LayoutResolver.Result
```

Ergebnis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tokens` | `List<LayoutResolver.LayoutToken>` | Token mit ausgeglichenen INDENT/DEDENT |
| `diagnostics` | `List<VJavaDiagnostic>` | höchstens eine Diagnose je Fehlerart |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(List<LayoutResolver.LayoutToken> tokens, List<VJavaDiagnostic> diagnostics)` | – | `tokens`<br>`diagnostics` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<LayoutResolver.LayoutToken> tokens()` | – | – | – | – |
| `List<VJavaDiagnostic> diagnostics()` | – | – | – | – |

## `LineIndex`

```text
final class LineIndex
```

Präzise Quellpositions-Tabelle (`#5248`): rechnet zwischen UTF-8-Byte-Offset, UTF-16-Offset und `(Zeile, UTF-16-Spalte)` um. Konventionen: • Zeilen und Spalten sind 0-basiert; die Spalte zählt UTF-16-Code-Units (wie LSP und `String#charAt`). • Zeilenumbrüche sind `\n`, `\r\n` (ein Umbruch) und einzelnes `\r`. Der Umbruch gehört zur Zeile, die er beendet; Text mit abschließendem Umbruch endet in einer leeren letzten Zeile. • Zwischen `\r` und `\n` liegt eine gültige Position (Spalte = Inhaltslänge + 1), damit die Zuordnung über alle gültigen Byte-Offsets bijektiv bleibt. • Byte-Offsets zählen UTF-8 wie `String#getBytes(java.nio.charset.Charset)`: Surrogatpaare belegen 4 Byte, einzelne (unpaarige) Surrogate 1 Byte (`?`-Ersatz). Gültig sind nur Offsets auf Zeichengrenzen; ein Offset oder eine Spalte mitten in einem Surrogatpaar wirft `IllegalArgumentException`. Aufwand: Aufbau `O(n)`; Zeilensuche `O(log Zeilen)`; reine ASCII-Zeilen werden in `O(1)` umgerechnet, Zeilen mit Mehrbyte-Zeichen durch einen Scan nur dieser einen Zeile.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LineIndex(String text)` | Baut den Index für einen Text. | `text`: Quelltext (nicht `null`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int lineCount()` | Liefert die Zeilenanzahl (mindestens 1). | – | Anzahl der Zeilen | – |
| `int length()` | Liefert die Länge des Textes in UTF-16-Code-Units. | – | Länge | – |
| `int byteLength()` | Liefert die Länge des Textes in UTF-8-Byte. | – | Bytezahl | – |
| `int lineStart(int line)` | Liefert den UTF-16-Offset des Zeilenanfangs. | `line`: 0-basierte Zeile | Offset des ersten Zeichens der Zeile | `IllegalArgumentException`: wenn die Zeile nicht existiert |
| `int lineStartByte(int line)` | Liefert den UTF-8-Byte-Offset des Zeilenanfangs. | `line`: 0-basierte Zeile | Byte-Offset des ersten Zeichens der Zeile | `IllegalArgumentException`: wenn die Zeile nicht existiert |
| `LineIndex.Position positionAtByte(int byteOffset)` | Rechnet einen UTF-8-Byte-Offset in eine Position um. | `byteOffset`: Offset `0..byteLength()` auf einer Zeichengrenze | Zeile und UTF-16-Spalte | `IllegalArgumentException`: bei Offset außerhalb des Textes oder mitten in einem Zeichen |
| `int byteOffset(LineIndex.Position position)` | Rechnet eine Position in einen UTF-8-Byte-Offset um. | `position`: Zeile und UTF-16-Spalte | Byte-Offset | `IllegalArgumentException`: bei ungültiger Zeile/Spalte oder Spalte mitten in einem Surrogatpaar |
| `LineIndex.Position positionAtChar(int charOffset)` | Rechnet einen UTF-16-Offset in eine Position um. | `charOffset`: Offset `0..length()` auf einer Zeichengrenze | Zeile und UTF-16-Spalte | `IllegalArgumentException`: bei Offset außerhalb des Textes oder mitten in einem Surrogatpaar |
| `int charOffset(LineIndex.Position position)` | Rechnet eine Position in einen UTF-16-Offset um. | `position`: Zeile und UTF-16-Spalte | UTF-16-Offset | `IllegalArgumentException`: bei ungültiger Zeile/Spalte oder Spalte mitten in einem Surrogatpaar |
| `int byteToChar(int byteOffset)` | Rechnet einen UTF-8-Byte-Offset in einen UTF-16-Offset um. | `byteOffset`: Byte-Offset auf einer Zeichengrenze | UTF-16-Offset | `IllegalArgumentException`: bei ungültigem Offset |
| `int charToByte(int charOffset)` | Rechnet einen UTF-16-Offset in einen UTF-8-Byte-Offset um. | `charOffset`: UTF-16-Offset auf einer Zeichengrenze | Byte-Offset | `IllegalArgumentException`: bei ungültigem Offset |

## `LineIndex.Position`

```text
static final record LineIndex.Position
```

Zeile und UTF-16-Spalte einer Position (beide 0-basiert).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `line` | `int` | Zeile |
| `column` | `int` | UTF-16-Spalte innerhalb der Zeile |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Position(int line, int column)` | – | `line`<br>`column` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int line()` | – | – | – | – |
| `int column()` | – | – | – | – |

## `MacroRegistry`

```text
final class MacroRegistry
```

Registry and recursive expander for reusable `.vjava` text/snippet macros using `{{macro_name}}` placeholders and parameterized `macro name(a, b):` blocks. Supports nested macro expansion with active-stack cycle detection and configurable maximum recursion depth, throwing `IllegalStateException` when cyclic references or excessive nesting depths are encountered.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_MAX_EXPANSION_DEPTH` | `int` | `16` | Default maximum nested macro expansion depth. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MacroRegistry()` | Creates a macro registry with `{@value #DEFAULT_MAX_EXPANSION_DEPTH}` maximum expansion depth. | – | – |
| `MacroRegistry(int maxExpansionDepth)` | Creates a macro registry with a custom maximum nested expansion depth. | `maxExpansionDepth`: maximum allowed recursive macro depth (must be `>= 1`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(String name, String expansion)` | Registers or overwrites a named macro expansion snippet. | `name`: macro identifier (must not be `null` or blank)<br>`expansion`: replacement text (must not be `null`) | – | – |
| `boolean unregister(String name)` | Removes a registered macro by name. | `name`: macro identifier | `true` if the macro existed and was removed | – |
| `Optional<String> find(String name)` | Looks up a registered macro expansion by name. | `name`: macro identifier | optional expansion string | – |
| `Map<String, String> snapshot()` | Returns an unmodifiable insertion-ordered snapshot of all registered macros. | – | unmodifiable macro map | – |
| `String expand(String input)` | Expands all registered `{{macro_name}}` placeholders in `input`, resolving nested macros up to `getMaxExpansionDepth()`. Unknown placeholders are preserved verbatim. | `input`: source text or `.vjava` snippet | expanded text | `IllegalStateException`: if a cyclic macro reference or depth overflow occurs |
| `void clear()` | Removes all registered macros. | – | – | – |
| `void registerParameterized(String name, List<String> params, String body)` | Registers a parameterized block macro expandable via `name(arg1, arg2)`. | `name`: macro identifier<br>`params`: parameter names<br>`body`: macro expansion body template | – | – |
| `String expandParameterized(String name, List<String> args)` | Expands a parameterized macro call with positional arguments. | `name`: macro name<br>`args`: argument list matching parameter count | expanded body string | – |
| `static String preprocessSource(String source)` | Extracts `macro name(a, b):` declarations from raw `.vjava` source and expands all inline call sites at parse/preprocess time while preserving non-macro lines untouched. | `source`: raw `.vjava` script source | preprocessed script source ready for `VJavaLexer` | – |
| `static MacroRegistry fromSource(String source)` | Liest alle `macro name(a, b):`-Deklarationen eines Skripts. | `source`: `.vjava`-Quelltext | Registry mit den Makros der Datei | – |
| `Optional<String> calledMacro(String line)` | Liefert den Namen des Makros, das eine Zeile aufruft. | `line`: Zeile | Name eines bekannten parametrisierten Makros oder leer | – |
| `List<String> expansionStages(String callLine)` | Expandiert einen Aufruf schrittweise: Jede Stufe ersetzt alle Makroaufrufe der vorigen. | `callLine`: Aufrufzeile | Stufe 0 ist der Aufruf, die letzte das vollständige Ergebnis | `VJavaParseException`: bei zyklischen oder zu tief verschachtelten Makros |
| `int getMaxExpansionDepth()` | Returns the configured maximum nested macro expansion depth. | – | maximum recursion depth | – |

## `MmlParser`

```text
final class MmlParser
```

Parser für Music Macro Language (`#2075`): `t` Tempo, `o` Oktave, `l` Standardlänge, `v` Lautstärke (0–15), `a`–`g` mit `+`/`#`/`-`, `r` Pause, `>`/`<` Oktave wechseln, `.` Punktierung.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<MmlParser.Note> parse(String mml)` | Übersetzt eine Notenfolge. | `mml`: Text, etwa `t120 o4 l8 cdefg>c` | Töne in Spielreihenfolge | `MmlException`: bei ungültigen Zeichen oder Werten |

## `MmlParser.MmlException`

```text
static final class MmlParser.MmlException extends IllegalArgumentException
```

Fehler mit Spaltenangabe.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int column()` | Fehlerstelle. | – | Spalte ab 1 | – |

## `MmlParser.Note`

```text
static final record MmlParser.Note
```

Ein Ton.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `startSeconds` | `double` | Beginn |
| `seconds` | `double` | Dauer |
| `note` | `int` | MIDI-Note |
| `velocity` | `float` | Anschlag 0–1 |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Note(double startSeconds, double seconds, int note, float velocity)` | – | `startSeconds`<br>`seconds`<br>`note`<br>`velocity` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double startSeconds()` | – | – | – | – |
| `double seconds()` | – | – | – | – |
| `int note()` | – | – | – | – |
| `float velocity()` | – | – | – | – |

## `ModalLexer`

```text
final class ModalLexer
```

Lexer mit kontextabhängigen Modi für eingebettete Sprachen (`#5299`). Der Lexer wechselt je nach Position zwischen sechs Modi: • `Mode#CODE`: vJava-Code (Wörter, Zahlen, Operatoren, Kommentare); • `Mode#STRING`: Text in "…" bzw. '…' ; • `Mode#INTERPOLATION`: Ausdruck in `[ … ]` innerhalb eines Strings; darin sind weitere Strings und damit weitere Interpolationen beliebig tief verschachtelt; • `Mode#MARKUP`: Inline-Tag \{b\} , \{color=#f00\} innerhalb eines Strings, dessen Wert selbst Interpolationen enthalten darf; • `Mode#JAVA`: Block @-&gt;\{ … \}&lt;&lt; ; Java-Strings, -Zeichen und -Kommentare werden übersprungen, damit ein \}&lt;&lt; darin den Block nicht beendet; • `Mode#GLSL`: in Java eingebetteter Shader-Text, nämlich ein String bzw. Textblock direkt nach /\*glsl\*&#47; oder mit Inhalt, der mit `#version` beginnt. Die Tokens sind verlustfrei: ihre Texte ergeben aneinandergereiht die Eingabe. Fehler (offener String, offene Interpolation, offener Java-Block) werden als `LexError` mit Position gemeldet; der Lexer kehrt danach am Zeilenende in den Modus `Mode#CODE` zurück.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ModalLexer.Result lex(String source)` | Zerlegt Quelltext in Tokens. | `source`: vJava-Quelltext | Tokens und Fehler | – |

## `ModalLexer.Kind`

```text
static final enum ModalLexer.Kind
```

Tokenart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WHITESPACE` | Leerzeichen und Tabulatoren. |
| `NEWLINE` | Zeilenumbruch (CODE). |
| `COMMENT` | Zeilenkommentar `#` oder `//`. |
| `WORD` | Bezeichner oder Schlüsselwort. |
| `NUMBER` | Zahl. |
| `OPERATOR` | Operator oder Interpunktion. |
| `STRING_OPEN` | Öffnendes Anführungszeichen. |
| `STRING_TEXT` | Text im String. |
| `STRING_ESCAPE` | Escape-Sequenz ( \n , \[\[ , \{\{ ). |
| `STRING_CLOSE` | Schließendes Anführungszeichen. |
| `INTERPOLATION_OPEN` | `[` der Interpolation. |
| `INTERPOLATION_CLOSE` | `]` der Interpolation. |
| `MARKUP_OPEN` | \{ des Tags. |
| `MARKUP_NAME` | Tag-Name ohne führenden Schrägstrich. |
| `MARKUP_VALUE` | Argumenttext eines Tags. |
| `MARKUP_CLOSE` | \} des Tags. |
| `JAVA_OPEN` | @-&gt;\{ . |
| `JAVA_TEXT` | Java-Quelltext. |
| `JAVA_CLOSE` | \}&lt;&lt; . |
| `GLSL_OPEN` | Öffnendes Anführungszeichen (bzw. Textblock) eines GLSL-Strings. |
| `GLSL_TEXT` | GLSL-Quelltext. |
| `GLSL_CLOSE` | Schließendes Anführungszeichen (bzw. Textblock) eines GLSL-Strings. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ModalLexer.Kind[] values()` | – | – | – | – |
| `static ModalLexer.Kind valueOf(String name)` | – | `name` | – | – |

## `ModalLexer.LexError`

```text
static final record ModalLexer.LexError
```

Lexer-Fehler mit Position.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `offset` | `int` | Versatz im Quelltext |
| `line` | `int` | Zeile (1-basiert) |
| `column` | `int` | Spalte (1-basiert) |
| `message` | `String` | Meldung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LexError(int offset, int line, int column, String message)` | – | `offset`<br>`line`<br>`column`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int offset()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `int column()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `ModalLexer.Mode`

```text
static final enum ModalLexer.Mode
```

Lexer-Modus, in dem ein Token entstanden ist.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CODE` | vJava-Code. |
| `STRING` | Text eines Strings. |
| `INTERPOLATION` | Ausdruck in `[ … ]` innerhalb eines Strings. |
| `MARKUP` | Inline-Tag `{ … }` innerhalb eines Strings. |
| `JAVA` | Eingebetteter Java-Block. |
| `GLSL` | In Java eingebetteter GLSL-Text. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ModalLexer.Mode[] values()` | – | – | – | – |
| `static ModalLexer.Mode valueOf(String name)` | – | `name` | – | – |

## `ModalLexer.Result`

```text
static final record ModalLexer.Result
```

Ergebnis eines Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tokens` | `List<ModalLexer.Token>` | verlustfreie Tokenfolge |
| `errors` | `List<ModalLexer.LexError>` | Fehler in Quelltextreihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(List<ModalLexer.Token> tokens, List<ModalLexer.LexError> errors)` | Kopiert die Listen unveränderlich. | `tokens`<br>`errors` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int maxDepth()` | Größte Modus-Tiefe aller Tokens. | – | Tiefe (mindestens 1 bei nicht leerer Eingabe) | – |
| `String join()` | Setzt die Tokentexte wieder zusammen. | – | Quelltext | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<ModalLexer.Token> tokens()` | – | – | – | – |
| `List<ModalLexer.LexError> errors()` | – | – | – | – |

## `ModalLexer.Token`

```text
static final record ModalLexer.Token
```

Token.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `ModalLexer.Kind` | Tokenart |
| `mode` | `ModalLexer.Mode` | Modus, in dem das Token entstand |
| `start` | `int` | Beginn (inklusive, UTF-16-Offset) |
| `end` | `int` | Ende (exklusive) |
| `depth` | `int` | Anzahl aktiver Modi (CODE allein = 1) |
| `text` | `String` | Quelltext des Tokens |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Token(ModalLexer.Kind kind, ModalLexer.Mode mode, int start, int end, int depth, String text)` | – | `kind`<br>`mode`<br>`start`<br>`end`<br>`depth`<br>`text` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `ModalLexer.Kind kind()` | – | – | – | – |
| `ModalLexer.Mode mode()` | – | – | – | – |
| `int start()` | – | – | – | – |
| `int end()` | – | – | – | – |
| `int depth()` | – | – | – | – |
| `String text()` | – | – | – | – |

## `NarrativeSymbolResolver`

```text
final class NarrativeSymbolResolver
```

Compiler-Pass zur Auflösung narrativer Referenzen über modulare `.vjava`-Story-Pakete hinweg (`#4227`). Gesammelte Referenzen: • `RefKind#JUMP`/`RefKind#CALL`: `jump`, `call`, Menü-Sprungziele, Menü-Timeouts und Ereignis-Auslöser (`after`, `on_interact`, `on_collide`, `trigger_zone` …) gegen alle `label`s aller Pakete; dynamische Sprünge (`jump expression`) werden übersprungen. • `RefKind#FLAG`: freie Bezeichner in Bedingungen (`if`/`elif`, `while`, `match`, Menüoptions-Bedingungen) gegen `default`/`$`-Zuweisungen, lokale Variablen, `input`-Ziele, Charakter-IDs, Java-Block-Schlüssel (`.set*("name", …)`) und extern deklarierte Flags. Aufrufe, Feldzugriffe und eingebaute Namen (`persistent`, `True` …) zählen nicht. • `RefKind#CODEX`/`RefKind#EVIDENCE`: URIs `codex://<id>` und `evidence://<id>` in Dialog- und Menütexten gegen extern deklarierte Einträge (`declare(RefKind, String)`). Jede nicht auflösbare Referenz erzeugt genau eine `Diagnostic` mit dem Code `NAR_ERR_UNRESOLVED_REF`, Datei und 1-basierter Zeile. Doppelte Label-Definitionen über Paketgrenzen hinweg melden `NAR_ERR_DUPLICATE_DEF`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NAR_ERR_UNRESOLVED_REF` | `String` | `"NAR_ERR_UNRESOLVED_REF"` | Fehlercode für unaufgelöste Ziel-IDs. |
| `NAR_ERR_DUPLICATE_DEF` | `String` | `"NAR_ERR_DUPLICATE_DEF"` | Fehlercode für mehrfach definierte Labels. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NarrativeSymbolResolver()` | Erzeugt einen leeren Resolver. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `NarrativeSymbolResolver addScript(VJavaAst.ScriptFileAst script)` | Fügt eine geparste Skriptdatei hinzu. | `script`: Skript-AST | dieser Resolver | – |
| `NarrativeSymbolResolver addPackage(Path packageRoot)` | Parst alle `.vjava`-Dateien eines Story-Pakets (Verzeichnis, ohne `ProjectScanner`-Ausnahmen). | `packageRoot`: Paketverzeichnis | dieser Resolver | `UncheckedIOException`: bei Lesefehlern |
| `NarrativeSymbolResolver declare(NarrativeSymbolResolver.RefKind kind, String id)` | Deklariert eine extern definierte ID (z. B. Codex-Einträge aus `CodexGlossaryManager`). | `kind`: Art (`JUMP`/`CALL` deklarieren externe Labels)<br>`id`: ID | dieser Resolver | – |
| `NarrativeSymbolResolver.Result resolve()` | Führt den Auflösungs-Pass aus. | – | Ergebnis mit Referenzen, Definitionen und Diagnosen | – |

## `NarrativeSymbolResolver.Diagnostic`

```text
static final record NarrativeSymbolResolver.Diagnostic
```

Diagnose des Resolvers.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `code` | `String` | Fehlercode (`NAR_ERR_UNRESOLVED_REF` oder `NAR_ERR_DUPLICATE_DEF`) |
| `kind` | `NarrativeSymbolResolver.RefKind` | Referenzart |
| `target` | `String` | betroffene ID |
| `sourceFile` | `String` | Quelldatei |
| `line` | `int` | 1-basierte Zeile |
| `message` | `String` | Meldung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Diagnostic(String code, NarrativeSymbolResolver.RefKind kind, String target, String sourceFile, int line, String message)` | – | `code`<br>`kind`<br>`target`<br>`sourceFile`<br>`line`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String code()` | – | – | – | – |
| `NarrativeSymbolResolver.RefKind kind()` | – | – | – | – |
| `String target()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `NarrativeSymbolResolver.Reference`

```text
static final record NarrativeSymbolResolver.Reference
```

Gesammelte Referenz.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `NarrativeSymbolResolver.RefKind` | Art |
| `target` | `String` | Ziel-ID |
| `sourceFile` | `String` | Quelldatei |
| `line` | `int` | 1-basierte Zeile |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Reference(NarrativeSymbolResolver.RefKind kind, String target, String sourceFile, int line)` | – | `kind`<br>`target`<br>`sourceFile`<br>`line` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `NarrativeSymbolResolver.RefKind kind()` | – | – | – | – |
| `String target()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int line()` | – | – | – | – |

## `NarrativeSymbolResolver.RefKind`

```text
static final enum NarrativeSymbolResolver.RefKind
```

Art einer narrativen Referenz.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `JUMP` | Sprung auf ein Label. |
| `CALL` | Unterprogrammaufruf eines Labels. |
| `FLAG` | Story-Flag bzw. -Variable. |
| `CODEX` | Codex-Eintrag (`codex://`). |
| `EVIDENCE` | Beweisstück (`evidence://`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NarrativeSymbolResolver.RefKind[] values()` | – | – | – | – |
| `static NarrativeSymbolResolver.RefKind valueOf(String name)` | – | `name` | – | – |

## `NarrativeSymbolResolver.Result`

```text
static final record NarrativeSymbolResolver.Result
```

Ergebnis eines Resolver-Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `references` | `List<NarrativeSymbolResolver.Reference>` | alle Referenzen (Datei-/Zeilenordnung) |
| `definitions` | `Map<NarrativeSymbolResolver.RefKind, Set<String>>` | definierte IDs je Art (`CALL` teilt die Label-Menge mit `JUMP`) |
| `diagnostics` | `List<NarrativeSymbolResolver.Diagnostic>` | Diagnosen (Datei-/Zeilenordnung) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(List<NarrativeSymbolResolver.Reference> references, Map<NarrativeSymbolResolver.RefKind, Set<String>> definitions, List<NarrativeSymbolResolver.Diagnostic> diagnostics)` | Kopiert die Komponenten. | `references`<br>`definitions`<br>`diagnostics` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isClean()` | Prüft, ob keine Diagnosen vorliegen. | – | `true` ohne Diagnosen | – |
| `List<NarrativeSymbolResolver.Diagnostic> unresolved()` | Liefert nur die unaufgelösten Referenzen. | – | Diagnosen mit `NAR_ERR_UNRESOLVED_REF` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<NarrativeSymbolResolver.Reference> references()` | – | – | – | – |
| `Map<NarrativeSymbolResolver.RefKind, Set<String>> definitions()` | – | – | – | – |
| `List<NarrativeSymbolResolver.Diagnostic> diagnostics()` | – | – | – | – |

## `NeuralSyntaxRepair`

```text
final class NeuralSyntaxRepair
```

Lernende Fehlerkorrektur für vJava (`#5410`): erzeugt Ein-Schritt-Reparaturen rund um die vom Parser gemeldete Zeile, behält nur parsebare Kandidaten und ordnet sie mit einem kleinen, aus gültigen Skripten trainierten Sequenzmodell (Trigramme über Tokenklassen mit Einrückungswechsel). Es ist ein statistisches Modell, kein neuronales Netz.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NeuralSyntaxRepair train(List<String> corpus)` | Trainiert das Modell. | `corpus`: gültige `.vjava`-Quelltexte | trainiertes Modell | – |
| `List<NeuralSyntaxRepair.Suggestion> suggest(String source)` | Schlägt Reparaturen vor, beste zuerst. | `source`: Quelltext | höchstens fünf Vorschläge; leer bei gültiger Quelle oder ohne passende Ein-Schritt-Reparatur | – |

## `NeuralSyntaxRepair.Suggestion`

```text
static final record NeuralSyntaxRepair.Suggestion
```

Ein Reparaturvorschlag.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `source` | `String` | vollständige reparierte Quelle |
| `line` | `int` | 1-basierte geänderte Zeile |
| `description` | `String` | Art der Änderung |
| `score` | `double` | Bewertung, größer ist plausibler |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Suggestion(String source, int line, String description, double score)` | – | `source`<br>`line`<br>`description`<br>`score` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String source()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `String description()` | – | – | – | – |
| `double score()` | – | – | – | – |

## `PrattExpressionParser`

```text
final class PrattExpressionParser
```

Pratt-Parser für vJava-Ausdrücke mit datengetriebener Präzedenztabelle (`#5331`). Die Standardtabelle entspricht `ConditionEvaluator`: Ternär (`?:`, rechtsassoziativ), `|| or`, `&& and`, `== !=`, `< <= > >= in between`, `+ -`, `* / %`, Präfix `! not -`. Postfix (`.name`, `(...)`, `[...]`) bindet am stärksten. Projekte registrieren eigene Infix- und Präfix-Operatoren über `infix` bzw. `prefix`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PrattExpressionParser()` | Erzeugt den Parser mit der Standardtabelle. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PrattExpressionParser infix(String symbol, int precedence, PrattExpressionParser.Assoc assoc)` | Registriert oder ersetzt einen Infix-Operator. | `symbol`: Zeichenfolge oder Wort<br>`precedence`: Bindungsstärke (`> 10`; der Ternär liegt bei 10)<br>`assoc`: Assoziativität | dieser Parser | – |
| `PrattExpressionParser declare(String declaration)` | Registriert einen Infix-Operator aus einer Deklarationszeile `infixl <Präzedenz> <Symbol>` oder `infixr <Präzedenz> <Symbol>` (`#1169`). | `declaration`: Deklarationszeile, z. B. `infixl 60 dot` | dieser Parser | `IllegalArgumentException`: wenn die Zeile keine gültige Deklaration ist |
| `PrattExpressionParser prefix(String symbol, int precedence)` | Registriert oder ersetzt einen Präfix-Operator. | `symbol`: Zeichenfolge oder Wort<br>`precedence`: Bindungsstärke des Operanden | dieser Parser | – |
| `Map<String, PrattExpressionParser.Operator> table()` | Infix-Präzedenztabelle. | – | Kopie in Registrierungsreihenfolge | – |
| `PrattExpressionParser.Expr parse(String source)` | Parst einen vollständigen Ausdruck. | `source`: Ausdruck | Baum | `IllegalArgumentException`: bei Syntaxfehlern |

## `PrattExpressionParser.Assoc`

```text
static final enum PrattExpressionParser.Assoc
```

Assoziativität eines Infix-Operators.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT` | `(a op b) op c`. |
| `RIGHT` | `a op (b op c)`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PrattExpressionParser.Assoc[] values()` | – | – | – | – |
| `static PrattExpressionParser.Assoc valueOf(String name)` | – | `name` | – | – |

## `PrattExpressionParser.Expr`

```text
static final record PrattExpressionParser.Expr
```

Ausdrucksbaum.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `op` | `String` | Operator, `"?:"`, `"."`, `"call"`, `"[]"` oder bei Blättern das Lexem |
| `operands` | `List<PrattExpressionParser.Expr>` | Teilausdrücke; bei Blättern leer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Expr(String op, List<PrattExpressionParser.Expr> operands)` | – | `op`<br>`operands` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toSource()` | Vollständig geklammerte Darstellung. | – | Quelltext, in dem jede Operation geklammert ist | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String op()` | – | – | – | – |
| `List<PrattExpressionParser.Expr> operands()` | – | – | – | – |

## `PrattExpressionParser.Operator`

```text
static final record PrattExpressionParser.Operator
```

Tabelleneintrag.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `precedence` | `int` | Bindungsstärke (`> 0`; höher bindet stärker) |
| `assoc` | `PrattExpressionParser.Assoc` | Assoziativität |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Operator(int precedence, PrattExpressionParser.Assoc assoc)` | – | `precedence`<br>`assoc` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int precedence()` | – | – | – | – |
| `PrattExpressionParser.Assoc assoc()` | – | – | – | – |

## `PrecompiledGame`

```text
final record PrecompiledGame
```

Die beim Export uebersetzten eigenen Klassen samt `@->{ ... }<<`-Bloecken eines Projekts, so wie sie in `game.vpak` und `game.jar` liegen. Damit laeuft ein exportiertes Spiel ohne JDK und ohne Quelltext.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `code` | `GameBytecode` | eigene Klassen |
| `libraries` | `List<String>` | Dateinamen aus `lib/`, die neben dem Spiel liegen (nur mit `fullAccess`) |
| `blocks` | `JavaBlockCompiler.CompiledBytecodePackage` | Java-Bloecke oder `null`, wenn das Archiv sie selbst mitbringt |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ENTRY` | `String` | `"bytecode/kagayaki-java.bin"` | Eintrag im Archiv. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PrecompiledGame(GameBytecode code, List<String> libraries, JavaBlockCompiler.CompiledBytecodePackage blocks)` | Kopiert die Liste. | `code`<br>`libraries`<br>`blocks` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Optional<PrecompiledGame> compile(Path project)` | Uebersetzt ein Projekt fuer den Export. | `project`: Projektordner | leer, wenn kein Skript `@Java import` benutzt | `VJavaCompileException`: bei Fehlern in den Dateien oder verbotenen Aufrufen |
| `static boolean developmentOnly(String path)` | Ob eine Datei des Projektordners nur dem Entwickeln dient und in kein exportiertes Spiel gehoert: Quelltext (auch die Tests in `test/`) und die Gradle-Dateien, die `setupIde` im Projektordner anlegt. | `path`: Pfad relativ zum Projektordner, mit `/` | ob ausschliessen | – |
| `void copyLibraries(Path project, Path output)` | Legt die Bibliotheken neben das exportierte Spiel. | `project`: Projektordner<br>`output`: Exportordner | – | `IOException`: bei Kopierfehlern |
| `static void install(ScriptRuntime runtime, ResourceProvider archive)` | Setzt Klassen und Bloecke aus dem Archiv, falls es welche enthaelt. Ohne Archiv (vom Streaming-Installer ausgepackter Ordner) zaehlt die Datei `ENTRY` im Spielordner. | `runtime`: Laufzeit<br>`archive`: Archiv des exportierten Spiels oder `null` | – | `VJavaCompileException`: bei verbotenen oder unladbaren Klassen |
| `GameCode load(VJavaAst.ProjectAst project, Path root)` | Laedt die eigenen Klassen. | `project`: Projekt (`@Java import` und Freischaltung)<br>`root`: Ordner, unter dem `lib/` liegt | Klassen fuer `ScriptRuntime#setGameCode` | `VJavaCompileException`: bei verbotenen oder unladbaren Klassen |
| `byte[] write()` | Zum Speichern im Archiv. | – | Bytes | – |
| `static PrecompiledGame read(byte[] data)` | Gegenstueck zu `write`. | `data`: Bytes | gelesener Stand | `IOException`: bei beschaedigten Daten |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `GameBytecode code()` | – | – | – | – |
| `List<String> libraries()` | – | – | – | – |
| `JavaBlockCompiler.CompiledBytecodePackage blocks()` | – | – | – | – |

## `ProjectionalEditorModel`

```text
final class ProjectionalEditorModel
```

Projektionale Ansicht eines `.vjava`-Skripts (`#5411`): Dialogzeilen als Formulare (`Dialogue`), Anweisungen mit eingerücktem Rumpf als Blöcke (`Logic`) und alles Übrige als unveränderter Text (`Text`). Jedes Zeichen der Quelle steckt in genau einem Block; ohne Bearbeitung liefert `toText()` die Quelle zeichengenau zurück. Dialoge werden am CST (`VJavaCstParser`) erkannt, gespeichert wird nur, wenn `VJavaParser` das Ergebnis annimmt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ProjectionalEditorModel of(String source)` | Baut die projektionale Ansicht einer Quelle. | `source`: Skripttext, auch fehlerhaft | Ansicht | – |
| `List<ProjectionalEditorModel.Block> blocks()` | Liefert die obersten Blöcke. | – | veränderbare Liste | – |
| `List<ProjectionalEditorModel.Dialogue> dialogues()` | Liefert alle Dialogformulare in Dokumentreihenfolge. | – | Dialoge | – |
| `String toText()` | Schreibt die Ansicht als Text. | – | `.vjava`-Quelle | – |
| `void save(Path file)` | Speichert die Ansicht als UTF-8-Datei, sofern der Parser das Ergebnis annimmt. | `file`: Zieldatei | – | `IOException`: bei Schreibfehlern<br>`VJavaParseException`: wenn die Bearbeitung ungültigen Code erzeugt hat |

## `ProjectionalEditorModel.Block`

```text
abstract static sealed class ProjectionalEditorModel.Block
```

Ein Block der Ansicht.

## `ProjectionalEditorModel.Dialogue`

```text
static final class ProjectionalEditorModel.Dialogue extends ProjectionalEditorModel.Block
```

Dialogzeile als Formular mit den Feldern Sprecher und Text.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String speaker()` | Liefert den Sprecher. | – | Sprecherkürzel, leer für Erzählzeilen | – |
| `String text()` | Liefert den Dialogtext ohne Anführungszeichen und Escapes. | – | Text | – |
| `void setSpeaker(String newSpeaker)` | Setzt den Sprecher. | `newSpeaker`: Kürzel oder leer | – | `IllegalArgumentException`: wenn das Kürzel kein Bezeichner ist |
| `void setText(String newText)` | Setzt den Dialogtext; Anführungszeichen und Backslashes werden maskiert. | `newText`: Text ohne Zeilenumbruch | – | `IllegalArgumentException`: bei Zeilenumbrüchen |
