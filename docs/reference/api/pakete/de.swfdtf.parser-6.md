# `de.swfdtf.parser`: YarnLexer.Kind bis YarnLexer.Token

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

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
