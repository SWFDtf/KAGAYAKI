# `de.swfdtf.parser`: WatchExpressionEvaluator.WatchNode bis YarnLexer.Token

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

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

## `YarnLexer.Kind`

```text
static final enum YarnLexer.Kind
```

Art eines Tokens.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HEADER` | Node-Kopfzeile; `text` = Schlüssel, `arg` = Wert. |
| `BODY_START` | Trenner `---` zwischen Kopf und Rumpf. |
| `NODE_END` | Trenner `===` am Node-Ende. |
| `TEXT` | Dialog- oder Textzeile. |
| `OPTION` | Shortcut-Option `-> Text`; `arg` = optionale Inline-Bedingung. |
| `COMMAND` | Befehl `<<…>>`; `text` = Inhalt ohne Klammern. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static YarnLexer.Kind[] values()` | – | – | – | – |
| `static YarnLexer.Kind valueOf(String name)` | – | `name` | – | – |

## `YarnLexer.Token`

```text
static final record YarnLexer.Token
```

Ein Token einer Yarn-Zeile.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `YarnLexer.Kind` | Art |
| `line` | `int` | 1-basierte Zeilennummer |
| `indent` | `int` | Einrückung (Tab = 4 Spalten) |
| `text` | `String` | Haupttext (siehe `Kind`) |
| `arg` | `String` | Zusatzwert oder `null` |
| `tags` | `List<String>` | Zeilen-Tags ohne führendes `#` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Token(YarnLexer.Kind kind, int line, int indent, String text, String arg, List<String> tags)` | Kopiert die Tags unveränderlich. | `kind`<br>`line`<br>`indent`<br>`text`<br>`arg`<br>`tags` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `YarnLexer.Kind kind()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `int indent()` | – | – | – | – |
| `String text()` | – | – | – | – |
| `String arg()` | – | – | – | – |
| `List<String> tags()` | – | – | – | – |
