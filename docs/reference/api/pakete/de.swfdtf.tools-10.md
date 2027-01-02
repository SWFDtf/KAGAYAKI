# `de.swfdtf.tools`: VisualNodeGraphEditor.StoryNode bis ZstdFrameCodec

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `VisualNodeGraphEditor.StoryNode`

```text
static final record VisualNodeGraphEditor.StoryNode
```

Single story label node placed on the 2D Studio node-graph canvas.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `labelName` | `String` | unique `label` name |
| `canvasX` | `float` | 2D editor X coordinate |
| `canvasY` | `float` | 2D editor Y coordinate |
| `sceneTag` | `String` | optional `scene <bgTag>` statement at label start |
| `dialogueLines` | `List<VisualNodeGraphEditor.DialogueEntry>` | dialogue entries in execution order |
| `choicePorts` | `List<VisualNodeGraphEditor.ChoicePort>` | outgoing menu choice ports |
| `jumpTarget` | `String` | optional trailing direct `jump <label>` target |
| `preservedJavaBlocks` | `List<VisualNodeGraphEditor.PreservedJavaBlock>` | manual `@->{ ... }<<` blocks kept verbatim on export |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StoryNode(String labelName, float canvasX, float canvasY, String sceneTag, List<VisualNodeGraphEditor.DialogueEntry> dialogueLines, List<VisualNodeGraphEditor.ChoicePort> choicePorts, String jumpTarget, List<VisualNodeGraphEditor.PreservedJavaBlock> preservedJavaBlocks)` | Enforces non-null fields and immutable collections. | `labelName`<br>`canvasX`<br>`canvasY`<br>`sceneTag`<br>`dialogueLines`<br>`choicePorts`<br>`jumpTarget`<br>`preservedJavaBlocks` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String labelName()` | – | – | – | – |
| `float canvasX()` | – | – | – | – |
| `float canvasY()` | – | – | – | – |
| `String sceneTag()` | – | – | – | – |
| `List<VisualNodeGraphEditor.DialogueEntry> dialogueLines()` | – | – | – | – |
| `List<VisualNodeGraphEditor.ChoicePort> choicePorts()` | – | – | – | – |
| `String jumpTarget()` | – | – | – | – |
| `List<VisualNodeGraphEditor.PreservedJavaBlock> preservedJavaBlocks()` | – | – | – | – |

## `VJavaAutocompleteEngine`

```text
final class VJavaAutocompleteEngine
```

Context-aware code completion engine for `.vjava` scripts proposing DSL keywords, declared character/image tags, labels, transforms, and real project asset paths (`#0112`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VJavaAutocompleteEngine()` | Creates a new `VJavaAutocompleteEngine`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<VJavaAutocompleteEngine.Suggestion> suggest(VJavaAst.ProjectAst project, String linePrefix)` | Computes ranked completion suggestions for the current line prefix before cursor. | `project`: parsed project AST (nullable for keyword-only suggestions)<br>`linePrefix`: raw text on the current line up to cursor | immutable ranked list of matching `Suggestion` entries | – |

## `VJavaAutocompleteEngine.Suggestion`

```text
static final record VJavaAutocompleteEngine.Suggestion
```

Single completion suggestion returned by `suggest`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `text` | `String` | insertion candidate text |
| `category` | `String` | semantic category (`keyword`, `tag`, `asset`, `label`, etc.) |
| `detail` | `String` | short contextual detail string |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Suggestion(String text, String category, String detail)` | – | `text`<br>`category`<br>`detail` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String text()` | – | – | – | – |
| `String category()` | – | – | – | – |
| `String detail()` | – | – | – | – |

## `VJavaCodemod`

```text
final class VJavaCodemod
```

Deklarative Umbau-Regeln (Codemods) für `.vjava`-Quelltext (`#5337`). Eine `CallRule` benennt Aufrufstellen `alt(…)` in `neu(…)` um. Der Scanner läuft zeichenweise über den Quelltext und erkennt Zeilenkommentare (`//` und `#`), Blockkommentare, Zeichenketten in `"` oder `'` mit Escapes sowie vollständige Bezeichner. Alles außerhalb der Treffer wird byte-genau übernommen, daher bleiben Kommentare, Leerzeilen, Einrückung und Zeilenenden erhalten. Ein Bezeichner trifft nur, wenn danach (nach Leerraum in derselben Zeile) eine öffnende Klammer folgt. Auch Deklarationen wie `void alt(` und Methodenaufrufe wie `obj.alt(` werden umbenannt. Alle Regeln werden in einem Durchlauf gegen den Originaltext angewendet, sie verketten sich also nicht.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCodemod.Result apply(String source, List<VJavaCodemod.CallRule> rules)` | Wendet die Regeln auf `source` an. | `source`: Quelltext (nicht `null`)<br>`rules`: Regeln (nicht `null`); doppelte `from`-Bezeichner sind unzulässig | Ergebnis mit umgeschriebenem Text und Trefferanzahl | `IllegalArgumentException`: bei doppelten `from`-Bezeichnern |

## `VJavaCodemod.CallRule`

```text
static final record VJavaCodemod.CallRule
```

Regel: benennt Aufrufstellen von `from` in `to` um.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `from` | `String` | bisheriger Bezeichner |
| `to` | `String` | neuer Bezeichner |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CallRule(String from, String to)` | Prüft beide Bezeichner. | `from`<br>`to` | `IllegalArgumentException`: bei einem ungültigen Bezeichner |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String from()` | – | – | – | – |
| `String to()` | – | – | – | – |

## `VJavaCodemod.Result`

```text
static final record VJavaCodemod.Result
```

Ergebnis eines Durchlaufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `text` | `String` | umgeschriebener Quelltext |
| `replacements` | `int` | Anzahl ersetzter Aufrufstellen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(String text, int replacements)` | – | `text`<br>`replacements` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String text()` | – | – | – | – |
| `int replacements()` | – | – | – | – |

## `VJavaColorThemes`

```text
final class VJavaColorThemes
```

Abgestimmte Farbschemata für die Token-Typen des `VJavaSyntaxHighlighter` (`#5377`) mit WCAG-2.2-AA-Prüfung: jeder Token-Typ erreicht gegen den Hintergrund mindestens 4,5:1. Die VSCode-Ausgabe nutzt TextMate-Scopes der vJava-Grammatik (`source.vjava`). Die Anbindung an IntelliJ fehlt noch.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `WCAG_AA_NORMAL_TEXT` | `double` | `4.5` | Mindestkontrast für normalen Text nach WCAG 2.2 Stufe AA. |
| `DARK_SLATE` | `VJavaColorThemes.Theme` | – | Dunkles Schema auf dem Dark-Slate-Hintergrund der Studio-Oberfläche. |
| `LIGHT` | `VJavaColorThemes.Theme` | – | Helles Schema für helle Editoren. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double contrastRatio(String foregroundHex, String backgroundHex)` | Berechnet das WCAG-Kontrastverhältnis zweier Farben. | `foregroundHex`: Vordergrund als `#rrggbb`<br>`backgroundHex`: Hintergrund als `#rrggbb` | Verhältnis zwischen 1 und 21 | – |
| `static List<VJavaSyntaxHighlighter.TokenType> wcagFailures(VJavaColorThemes.Theme theme)` | Liefert alle Token-Typen, die den AA-Mindestkontrast verfehlen. | `theme`: Schema | leere Liste, wenn das Schema konform ist | – |
| `static String toVsCodeTokenColors(VJavaColorThemes.Theme theme)` | Erzeugt das Array `tokenColors` eines VSCode-Farbschemas mit TextMate-Scopes. | `theme`: Schema | JSON-Text mit einem Eintrag je Token-Typ | – |

## `VJavaColorThemes.Theme`

```text
static final record VJavaColorThemes.Theme
```

Ein Farbschema.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Anzeigename |
| `background` | `String` | Hintergrund als `#rrggbb` |
| `tokenColors` | `Map<VJavaSyntaxHighlighter.TokenType, String>` | Vordergrundfarbe je Token-Typ, alle Typen müssen belegt sein |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Theme(String name, String background, Map<VJavaSyntaxHighlighter.TokenType, String> tokenColors)` | Kopiert die Farbtabelle unveränderlich und prüft Vollständigkeit. | `name`: Anzeigename<br>`background`: Hintergrund<br>`tokenColors`: Farben je Token-Typ | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String background()` | – | – | – | – |
| `Map<VJavaSyntaxHighlighter.TokenType, String> tokenColors()` | – | – | – | – |

## `VJavaCompilerApi`

```text
final class VJavaCompilerApi
```

Stabile Java-Oberfläche für Drittwerkzeuge: Formatieren, Parsen und Syntaxprüfung von `.vjava`-Quelltext (`#5345`). Die Klasse bündelt die bestehenden Bausteine `VJavaFormatter` und `VJavaParser` unter einem kleinen, fest benannten Vertrag. Die Version folgt Semantic Versioning (`API_VERSION`): Methoden dürfen in Minor-Versionen nur hinzukommen; das Entfernen oder Ändern einer Signatur ist ein Breaking-Change und erfordert eine Major-Version. Die Einhaltung prüft `VJavaCompilerApiTest` gegen eine eingecheckte Signatur-Basislinie.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `API_VERSION` | `SemVer.Version` | – | Version der öffentlichen API nach Semantic Versioning. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String format(String source)` | Formatiert `.vjava`-Quelltext mit der Standardkonfiguration `FormatterConfig#DEFAULTS`. | `source`: Quelltext | formatierter Quelltext (idempotent) | `NullPointerException`: wenn `source` `null` ist |
| `static String format(String source, FormatterConfig config)` | Formatiert `.vjava`-Quelltext mit einer expliziten Konfiguration. | `source`: Quelltext<br>`config`: Formatierungsoptionen | formatierter Quelltext (idempotent) | `NullPointerException`: wenn ein Argument `null` ist |
| `static VJavaAst.ScriptFileAst parse(Path file, String source)` | Parst `.vjava`-Quelltext zu einem Syntaxbaum. | `file`: Pfad der Datei (nur für Diagnosen)<br>`source`: Quelltext | geparster Skript-Baum | `VJavaParseException`: bei Lex- oder Syntaxfehlern<br>`NullPointerException`: wenn ein Argument `null` ist |
| `static List<String> syntaxErrors(Path file, String source)` | Liefert die Syntaxfehler eines Quelltexts, ohne eine Ausnahme zu werfen. | `file`: Pfad der Datei (nur für Diagnosen)<br>`source`: Quelltext | Liste der Fehlermeldungen; leer, wenn der Quelltext syntaktisch gültig ist | `NullPointerException`: wenn ein Argument `null` ist |

## `VJavaDiagnostic`

```text
final record VJavaDiagnostic
```

Positionsgenaue Diagnose des VJava-Werkzeugs (Lint, Compiler, Export). Gemeinsamer Datentyp für `DiagnosticRenderer`, `SarifExporter` und `VJavaLintEngine`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `code` | `String` | Diagnosecode, etwa `VJ0001` aus dem `DiagnosticCatalog` |
| `ruleId` | `String` | Regelkennung für Konfiguration und Unterdrückung, etwa `unused` |
| `severity` | `VJavaLinter.Severity` | Schweregrad |
| `message` | `String` | menschenlesbare Meldung |
| `file` | `String` | Dateipfad, projektrelativ mit `/` als Trenner |
| `span` | `VJavaDiagnostic.Span` | betroffener Bereich in der Datei |
| `notes` | `List<String>` | zusätzliche Hinweise (als `note:`-Zeilen ausgegeben) |
| `helps` | `List<String>` | Lösungsvorschläge (als `help:`-Zeilen ausgegeben) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VJavaDiagnostic(String code, String ruleId, VJavaLinter.Severity severity, String message, String file, VJavaDiagnostic.Span span, List<String> notes, List<String> helps)` | Prüft Pflichtfelder und kopiert die Hinweislisten. | `code`: Diagnosecode<br>`ruleId`: Regelkennung<br>`severity`: Schweregrad<br>`message`: Meldung<br>`file`: Dateipfad<br>`span`: Bereich<br>`notes`: Hinweise<br>`helps`: Lösungsvorschläge | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String code()` | – | – | – | – |
| `String ruleId()` | – | – | – | – |
| `VJavaLinter.Severity severity()` | – | – | – | – |
| `String message()` | – | – | – | – |
| `String file()` | – | – | – | – |
| `VJavaDiagnostic.Span span()` | – | – | – | – |
| `List<String> notes()` | – | – | – | – |
| `List<String> helps()` | – | – | – | – |

## `VJavaDiagnostic.Span`

```text
static final record VJavaDiagnostic.Span
```

Position im Quelltext. Zeilen und Spalten sind 1-basiert, das Ende ist inklusiv.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `startLine` | `int` | erste betroffene Zeile |
| `startColumn` | `int` | erste betroffene Spalte |
| `endLine` | `int` | letzte betroffene Zeile |
| `endColumn` | `int` | letzte betroffene Spalte (inklusiv) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Span(int startLine, int startColumn, int endLine, int endColumn)` | Prüft, dass die Spanne innerhalb der Datei beginnt und nicht rückwärts verläuft. | `startLine`<br>`startColumn`<br>`endLine`<br>`endColumn` | `IllegalArgumentException`: bei ungültigen Positionen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaDiagnostic.Span line(int line)` | Liefert eine Ein-Zeichen-Spanne am Zeilenanfang. | `line`: 1-basierte Zeile | Spanne auf Spalte 1 | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int startLine()` | – | – | – | – |
| `int startColumn()` | – | – | – | – |
| `int endLine()` | – | – | – | – |
| `int endColumn()` | – | – | – | – |

## `VJavaDocGenerator`

```text
final class VJavaDocGenerator
```

Erzeugt durchsuchbare HTML-Dokumentation aus `///`-Kommentaren in `.vjava`-Dateien (`#5363`). Ein Dokumentationsblock steht unmittelbar über seiner Deklaration. Jede Deklaration erhält einen Anker `d<Zeile>` auf ihrer Seite. Querverweise `[[name]]` werden zu Links auf die Deklaration, deren Name im Projekt eindeutig ist; unbekannte Namen bleiben als Text stehen, damit keine toten Links entstehen. Eine Startseite `index.html` listet alle benannten Deklarationen alphabetisch auf. Code in Zäunen (`` ``` ``) wird als Beispiel ausgegeben.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `INDEX_FILE` | `String` | `"index.html"` | Name der Startseite im Ausgabeverzeichnis. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int generate(Path sourceRoot, Path outDir)` | Erzeugt die Dokumentation aller `.vjava`-Dateien unterhalb von `sourceRoot`. | `sourceRoot`: Quellverzeichnis mit `.vjava`-Dateien<br>`outDir`: Ausgabeverzeichnis (wird angelegt; vorhandene Seiten werden überschrieben) | Anzahl der dokumentierten Deklarationen | `IOException`: bei Lese- oder Schreibfehlern |

## `VJavaEditorScreen`

```text
final class VJavaEditorScreen extends Screen
```

Skript-Editor im Studio (Umschalt+F6): `.vjava`-Dateien bearbeiten, mit Vorschlägen für Text-Tags und ICU-Gerüste in offenen Klammern (`#2786`, auch Strg+Leertaste) und der Zeichenpalette (`#2775`, Strg+Umschalt+G). Strg+S speichert.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"vjava_editor"` | Screen-Name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VJavaEditorScreen(ScriptSession session, ScreenManager screens)` | Erzeugt den Editor; das Projekt wird beim Öffnen gelesen. | `session`: laufende Sitzung<br>`screens`: Screen-Stapel | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void open()` | Liest Projekt und Dateiliste und öffnet die erste Datei. | – | – | – |
| `void onShow()` | – | – | – | – |

## `VJavaFormatter`

```text
final class VJavaFormatter
```

Deterministischer Formatter für `.vjava`-Quelltext (`#5239`). Ablauf je Zeile: Zeilenenden auf `\n` normalisieren, Leerraum am Zeilenende entfernen, führende Tabs in Leerzeichen der konfigurierten Einrückung umwandeln, Leerzeilenfolgen begrenzen, Klammerstil anwenden und zu lange Zeilen an Kommata (bzw. Leerzeichen bei Dialogzeilen) umbrechen. Kommentarzeilen sowie Inhalte in `@->{ … }<<`-Java-Blöcken bleiben unverändert erhalten; Umbrüche liegen nie innerhalb von Zeichenketten und nie vor einer öffnenden geschweiften Klammer. Die Ausgabe ist idempotent: `format(format(x)) == format(x)`. Der Umbruch arbeitet auf Zeilenebene (Greedy, begrenzt auf die Zeilenbreite) und nutzt keinen vollständigen Wadler-Printer auf dem CST.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String format(String source, FormatterConfig cfg)` | Formatiert Quelltext nach der Konfiguration. | `source`: Quelltext<br>`cfg`: Formatter-Einstellungen | formatierter Quelltext mit genau einem abschließenden Zeilenumbruch (leer bei leerem Eingabetext) | – |

## `VJavaGithubAnnotations`

```text
final class VJavaGithubAnnotations
```

Wandelt `VJavaDiagnostic`-Einträge in GitHub-Actions-Workflow-Befehle um (`#5349`). Jede Diagnose wird als Zeile `::error|warning|notice file=…,line=…,col=…,title=…::Nachricht` ausgegeben. GitHub zeigt sie als Inline-Annotation an der angegebenen Zeile eines Pull-Requests an. Die Escape-Regeln folgen der Dokumentation der Workflow-Befehle (Nachricht: `%`, CR, LF; Eigenschaften zusätzlich `:` und `,`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String annotation(VJavaDiagnostic diagnostic)` | Formatiert eine Diagnose als Workflow-Befehl. | `diagnostic`: Diagnose mit Datei und Startposition | eine Zeile ohne Zeilenumbruch | `NullPointerException`: wenn `diagnostic` `null` ist |
| `static String annotations(List<VJavaDiagnostic> diagnostics)` | Formatiert mehrere Diagnosen zeilenweise. | `diagnostics`: Diagnosen in Ausgabereihenfolge | Befehle, durch `\n` getrennt, ohne abschließenden Zeilenumbruch | `NullPointerException`: wenn die Liste oder ein Eintrag `null` ist |

## `VJavaLintEngine`

```text
final class VJavaLintEngine
```

Lint-Lauf mit Regelkonfiguration, Schweregraden und Unterdrückung per Kommentar. Regeln liefern `VJavaDiagnostic`s; die Standardregel `defaultRules()` wandelt die Befunde des `VJavaLinter` um. Eigene Regeln lassen sich als `LintRule` übergeben. Konfiguration in `{@value #CONFIG_FILE}` im Projektwurzelverzeichnis: \[rules\] unused = "off" missing-jump-target = "error" Erlaubte Werte sind `error`, `warning`, `info` und `off`. Schlüssel sind Regelkennungen oder Lint-Codes aus dem `DiagnosticCatalog`. Unterdrückung: Ein Kommentar `vjlint:allow(regel)` auf derselben Zeile oder in einer reinen Kommentarzeile direkt darüber unterdrückt genau die Diagnosen dieser Zeile, die zur Regel oder zum Code passen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CONFIG_FILE` | `String` | `".vjavalint.toml"` | Name der Konfigurationsdatei im Projektwurzelverzeichnis. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<VJavaLintEngine.LintRule> defaultRules()` | Liefert die Standardregel: alle Befunde des `VJavaLinter`. | – | unveränderliche Regelliste | – |
| `static List<VJavaDiagnostic> run(Path projectRoot)` | Lintet ein Projekt mit der Konfiguration aus `{@value #CONFIG_FILE}` und den Standardregeln. | `projectRoot`: Projektwurzel | sortierte, gefilterte Diagnosen | `IOException`: bei Lesefehlern der Konfiguration |
| `static List<VJavaDiagnostic> run(Path projectRoot, VJavaLintEngine.Config config, List<VJavaLintEngine.LintRule> rules)` | Lintet ein Projekt mit expliziter Konfiguration und Regeln. | `projectRoot`: Projektwurzel<br>`config`: Regelkonfiguration<br>`rules`: auszuführende Regeln | sortierte, gefilterte Diagnosen | – |

## `VJavaLintEngine.Config`

```text
static final record VJavaLintEngine.Config
```

Regelkonfiguration.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `severities` | `Map<String, VJavaLinter.Severity>` | überschriebene Schweregrade je Regelkennung |
| `disabledRules` | `Set<String>` | deaktivierte Regelkennungen |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT` | `VJavaLintEngine.Config` | – | Konfiguration ohne Überschreibungen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(Map<String, VJavaLinter.Severity> severities, Set<String> disabledRules)` | Kopiert die Sammlungen unveränderlich. | `severities`: Schweregrade je Regel<br>`disabledRules`: deaktivierte Regeln | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaLintEngine.Config parse(String toml)` | Liest den Abschnitt `[rules]` aus dem Text einer `{@value #CONFIG_FILE}`-Datei. | `toml`: Dateiinhalt | Konfiguration | `IllegalArgumentException`: bei unbekannten Abschnitten, Schlüsseln oder Werten; die Meldung nennt die Zeile |
| `static VJavaLintEngine.Config load(Path projectRoot)` | Liest die Konfiguration aus dem Projektwurzelverzeichnis; fehlt die Datei, gilt `DEFAULT`. | `projectRoot`: Projektwurzel | Konfiguration | `IOException`: bei Lesefehlern |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, VJavaLinter.Severity> severities()` | – | – | – | – |
| `Set<String> disabledRules()` | – | – | – | – |

## `VJavaLintEngine.LintRule`

```text
static interface VJavaLintEngine.LintRule
```

Erweiterungspunkt: eine Lint-Regel liefert Diagnosen für ein Projekt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<VJavaDiagnostic> check(Path projectRoot)` | Prüft das Projekt. | `projectRoot`: absolutes, normalisiertes Projektwurzelverzeichnis | gefundene Diagnosen; Dateipfade relativ zur Wurzel | – |

## `VJavaLinter`

```text
final class VJavaLinter
```

Static analyzer and compiler validator for KAGAYAKI `.vjava` projects. Validates entry label presence, static `jump`/`call`/`menu` targets, label reachability, asset existence under `assets/`, speaker definitions, and in-memory Java 21 compilation of all `@->{ ... }<<` blocks via `JavaBlockCompiler`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LINT_CONFIG_FILE` | `String` | `".vjavalint.json"` | File name of optional per-project lint rule configuration (`#0153`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaLinter.LintReport lint(Path projectDir)` | Scans and lints the KAGAYAKI project directory at `projectDir`. | `projectDir`: root directory of the project | aggregated `LintReport` | – |
| `static VJavaLinter.LintReport lint(Path projectDir, boolean strictI18n)` | Scans and lints the KAGAYAKI project directory at `projectDir`, optionally enforcing 100% translation coverage across every declared target language. | `projectDir`: root directory of the project<br>`strictI18n`: `true` to emit an `Severity#ERROR` whenever any language has incomplete translation coverage | aggregated `LintReport` | – |
| `static VJavaLinter.LintReport lint(VJavaAst.ProjectAst project)` | Lints an already scanned `VJavaAst.ProjectAst`. | `project`: unified project AST | aggregated `LintReport` | – |
| `static VJavaLinter.LintReport lint(VJavaAst.ProjectAst project, boolean strictI18n)` | Lints an already scanned `VJavaAst.ProjectAst`, optionally enforcing 100% translation coverage across every declared target language. | `project`: unified project AST<br>`strictI18n`: `true` to emit an `Severity#ERROR` for incomplete translations | aggregated `LintReport` | – |
| `static List<VJavaLinter.LintIssue> caseCollisionIssues(Collection<String> projectRelativePaths)` | Wandelt Groß-/Kleinschreibungskollisionen (`#5433`, `PathCanon`) in `Severity#WARNING`-Diagnosen mit Code `{@value PathCanon#CASE_COLLISION}` um. | `projectRelativePaths`: projektrelative Dateipfade (Datei-Listing oder Archivinhalt) | eine Warnung je Kollisionsgruppe | – |
| `static VJavaLinter.LintReport withCaseCollisionChecks(VJavaLinter.LintReport base, Path projectRoot)` | Ergänzt einen Bericht um `{@value PathCanon#CASE_COLLISION}`-Warnungen für alle Dateien unter `projectRoot` (`#5433`). | `base`: bisheriger Bericht<br>`projectRoot`: Projektwurzel | erweiterter Bericht (unverändert, wenn keine Kollision oder die Wurzel nicht lesbar ist) | – |

## `VJavaLinter.LintIssue`

```text
static final record VJavaLinter.LintIssue
```

Single lint diagnostic associated with a source file and 1-based line number.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `severity` | `VJavaLinter.Severity` | diagnostic severity |
| `code` | `String` | stable machine-readable diagnostic code |
| `message` | `String` | human-readable diagnostic explanation |
| `sourceFile` | `String` | project-relative source file path (empty if project-wide) |
| `lineNumber` | `int` | 1-based line number (`<= 0` if unknown) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LintIssue(VJavaLinter.Severity severity, String code, String message, String sourceFile, int lineNumber)` | Validates severity and normalizes null strings. | `severity`<br>`code`<br>`message`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VJavaLinter.Severity severity()` | – | – | – | – |
| `String code()` | – | – | – | – |
| `String message()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaLinter.LintReport`

```text
static final record VJavaLinter.LintReport
```

Aggregated result of linting a KAGAYAKI project.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `issues` | `List<VJavaLinter.LintIssue>` | immutable list of all emitted lint issues |
| `errorCount` | `int` | number of `Severity#ERROR` issues |
| `warningCount` | `int` | number of `Severity#WARNING` issues |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LintReport(List<VJavaLinter.LintIssue> issues, int errorCount, int warningCount)` | Normalizes null issue lists to an empty immutable list. | `issues`<br>`errorCount`<br>`warningCount` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isClean()` | Returns `true` when neither errors nor warnings were reported. | – | `true` if completely clean | – |
| `boolean hasErrors()` | Returns `true` if at least one `Severity#ERROR` issue was reported. | – | `true` when errors exist | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<VJavaLinter.LintIssue> issues()` | – | – | – | – |
| `int errorCount()` | – | – | – | – |
| `int warningCount()` | – | – | – | – |

## `VJavaLinter.Severity`

```text
static final enum VJavaLinter.Severity
```

Diagnostic severity level emitted by `VJavaLinter`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ERROR` | Fatal issue blocking standalone builds or safe execution. |
| `WARNING` | Non-fatal diagnostic such as unreachable labels or undefined speaker IDs. |
| `INFO` | Informational hint such as unused symbols that does not fail `LintReport#isClean()`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaLinter.Severity[] values()` | – | – | – | – |
| `static VJavaLinter.Severity valueOf(String name)` | – | `name` | – | – |

## `VJavaLinterAutoFixer`

```text
final class VJavaLinterAutoFixer
```

Automated safe fixer for selected `VJavaLinter` diagnostics. Resolves `UNDEFINED_SPEAKER` warnings by appending `Character(...)` definitions and `MISSING_JUMP_TARGET`/`MISSING_CALL_TARGET` errors by appending deterministic stub labels to the project's entry/main `.vjava` script (or first discovered script file). All fixes are deduplicated and idempotent across repeated invocations.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VJavaLinterAutoFixer()` | Creates a new `VJavaLinterAutoFixer`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VJavaLinterAutoFixer.AutoFixResult applySafeFixes(Path projectRoot)` | Runs `VJavaLinter#lint(Path)` on `projectRoot` and appends deduplicated, deterministic safe fixes for `UNDEFINED_SPEAKER`, `MISSING_JUMP_TARGET`, and `MISSING_CALL_TARGET` issues. | `projectRoot`: root directory of the KAGAYAKI project (must not be `null`) | `AutoFixResult` detailing the number and descriptions of applied fixes | `IOException`: if `projectRoot` is not a directory or reading/writing script files fails |
| `Path createPlaceholderPngForMissingAsset(Path projectRoot, String assetRelativePath)` | Generates a readable 64x64 checkerboard RGBA placeholder PNG inside `projectRoot` for a missing `assets/...` image reference (`#0125`), eliminating `MISSING_ASSET`. | `projectRoot`: project root directory<br>`assetRelativePath`: relative target asset path (must resolve inside `projectRoot`) | normalized path of the written placeholder PNG file | `IOException`: if writing fails<br>`IllegalArgumentException`: if `assetRelativePath` escapes `projectRoot` or is blank |

## `VJavaLinterAutoFixer.AutoFixResult`

```text
static final record VJavaLinterAutoFixer.AutoFixResult
```

Immutable summary of automated fixes applied by `applySafeFixes(Path)`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `appliedCount` | `int` | total number of distinct fixes applied (`>= 0`) |
| `descriptions` | `List<String>` | unmodifiable list of human-readable descriptions for each applied fix |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AutoFixResult(int appliedCount, List<String> descriptions)` | Validates fix count and wraps `descriptions` in an unmodifiable list. | `appliedCount`<br>`descriptions` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int appliedCount()` | – | – | – | – |
| `List<String> descriptions()` | – | – | – | – |

## `VJavaLocMergeDriver`

```text
final class VJavaLocMergeDriver
```

Git-Merge-Treiber für `tl/*.vjava` (`#2682`): führt je Übersetzungseintrag zusammen statt je Zeile. Einrichtung: `merge.vjavaloc.driver = java -cp kagayaki.jar de.swfdtf.tools.VJavaLocMergeDriver %O %A %B` und in `.gitattributes` `tl/**``/*.vjava merge=vjavaloc`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void main(String[] args)` | Einstieg für den Git-Merge-Treiber. | `args`: Basis, eigene Datei (wird überschrieben), fremde Datei | – | `IOException`: bei Lese- oder Schreibfehlern |

## `VJavaPackageClient`

```text
final class VJavaPackageClient
```

Client der vJava-Paket-Registry (`#5365`): Suchen, Installieren und Veröffentlichen von Bibliotheken mit Ed25519-Signaturen und Lockfile `vjava.lock`. Die Registry ist ein schlichter Dateibaum (`index.json` und `packages/<name>/<version>.zip`), der aus einem Verzeichnis oder per HTTP (`GET`/`PUT`) bedient wird. Der erste installierte Herausgeber- Schlüssel eines Pakets wird im Lockfile festgeschrieben; spätere Versionen mit anderem Schlüssel werden abgelehnt. Archive sind bytegleich reproduzierbar.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LOCK_FILE` | `String` | `"vjava.lock"` | Name des Lockfiles im Projektverzeichnis. |
| `MANIFEST_FILE` | `String` | `"vjava.package.json"` | Name des Paketmanifests im Paketverzeichnis. |
| `PACKAGES_DIR` | `String` | `"vjava_packages"` | Installationsverzeichnis im Projekt. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VJavaPackageClient(VJavaPackageClient.Registry registry)` | Erzeugt einen Client. | `registry`: Registry | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VJavaPackageClient.Release publish(Path packageDir, KeyPair keys)` | Veröffentlicht ein Paketverzeichnis. | `packageDir`: Verzeichnis mit `{@value #MANIFEST_FILE}`<br>`keys`: Ed25519-Schlüsselpaar des Herausgebers | Registry-Eintrag | `IOException`: bei Fehlern, vorhandener Version oder fremdem Herausgeber |
| `List<VJavaPackageClient.Manifest> search(String query)` | Sucht Pakete nach Name oder Beschreibung. | `query`: Suchbegriff (ohne Beachtung der Groß-/Kleinschreibung) | neueste passende Version je Paket | `IOException`: bei Transportfehlern |
| `String latestVersion(String name)` | Liefert die höchste veröffentlichte Version eines Pakets. | `name`: Paketname | Version oder `null` | `IOException`: bei Transportfehlern |
| `Map<String, VJavaPackageClient.Locked> install(Path project, String name, String range)` | Installiert ein Paket samt Abhängigkeiten und aktualisiert das Lockfile. Bereits gesperrte Versionen bleiben, solange sie alle Bereiche erfüllen. | `project`: Projektverzeichnis<br>`name`: Paketname<br>`range`: SemVer-Bereich | gesperrte Pakete (Name auf Eintrag) | `IOException`: bei unauflösbaren Bereichen, falscher Prüfsumme oder Signatur |
| `void installLocked(Path project)` | Stellt den im Lockfile festgehaltenen Stand her, ohne Versionen neu aufzulösen. | `project`: Projektverzeichnis | – | `IOException`: wenn eine Datei nicht zum Lockfile passt |
| `static Map<String, VJavaPackageClient.Locked> readLock(Path project)` | Liest die gesperrten Pakete eines Projekts. | `project`: Projektverzeichnis | Name auf Eintrag (leer ohne Lockfile) | `IOException`: bei Lesefehlern |

## `VJavaPackageClient.Locked`

```text
static final record VJavaPackageClient.Locked
```

Gesperrte Version im Lockfile.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `version` | `String` | Version |
| `sha256` | `String` | Prüfsumme des Archivs |
| `publicKey` | `String` | festgeschriebener Herausgeber-Schlüssel |
| `license` | `String` | Lizenz |
| `dependencies` | `Map<String, String>` | Abhängigkeiten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Locked(String version, String sha256, String publicKey, String license, Map<String, String> dependencies)` | – | `version`<br>`sha256`<br>`publicKey`<br>`license`<br>`dependencies` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String version()` | – | – | – | – |
| `String sha256()` | – | – | – | – |
| `String publicKey()` | – | – | – | – |
| `String license()` | – | – | – | – |
| `Map<String, String> dependencies()` | – | – | – | – |

## `VJavaPackageClient.Manifest`

```text
static final record VJavaPackageClient.Manifest
```

Paketmanifest.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Paketname |
| `version` | `String` | SemVer-Version |
| `description` | `String` | Kurzbeschreibung |
| `license` | `String` | SPDX-Lizenzkennung |
| `dependencies` | `Map<String, String>` | Abhängigkeiten: Name auf SemVer-Bereich |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Manifest(String name, String version, String description, String license, Map<String, String> dependencies)` | Normalisiert optionale Felder und prüft Name und Version. | `name`<br>`version`<br>`description`<br>`license`<br>`dependencies` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String version()` | – | – | – | – |
| `String description()` | – | – | – | – |
| `String license()` | – | – | – | – |
| `Map<String, String> dependencies()` | – | – | – | – |

## `VJavaPackageClient.Registry`

```text
static interface VJavaPackageClient.Registry
```

Transport zur Registry.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] read(String path)` | Liest eine Datei. | `path`: relativer Pfad | Inhalt oder `null`, wenn die Datei fehlt | `IOException`: bei Transportfehlern |
| `void write(String path, byte[] data)` | Schreibt eine Datei. | `path`: relativer Pfad<br>`data`: Inhalt | – | `IOException`: bei Transportfehlern |
| `static VJavaPackageClient.Registry directory(Path root)` | Registry in einem Verzeichnis. | `root`: Wurzel | Registry | – |
| `static VJavaPackageClient.Registry http(URI base)` | Registry hinter einer HTTP-Basisadresse. | `base`: Basisadresse (mit abschließendem Schrägstrich) | Registry | – |

## `VJavaPackageClient.Release`

```text
static final record VJavaPackageClient.Release
```

Registry-Eintrag einer Version.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `manifest` | `VJavaPackageClient.Manifest` | Manifest |
| `sha256` | `String` | Prüfsumme des Archivs (hex) |
| `publicKey` | `String` | Ed25519-Schlüssel des Herausgebers (Base64, roh) |
| `signature` | `String` | Signatur über Manifest und Prüfsumme (Base64) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Release(VJavaPackageClient.Manifest manifest, String sha256, String publicKey, String signature)` | – | `manifest`<br>`sha256`<br>`publicKey`<br>`signature` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VJavaPackageClient.Manifest manifest()` | – | – | – | – |
| `String sha256()` | – | – | – | – |
| `String publicKey()` | – | – | – | – |
| `String signature()` | – | – | – | – |

## `VJavaPreCommitHooks`

```text
final class VJavaPreCommitHooks
```

Git-`pre-commit`-Hook für `.vjava`-Dateien (`#5348`). Der Hook prüft nur die gestagten Dateien (Status Added, Copied, Modified, Renamed). Eine Datei, die syntaktisch ungültig ist, blockiert den Commit und wird nicht verändert. Eine unformatierte Datei wird im Arbeitsbaum durch `VJavaCompilerApi#format` korrigiert; der Commit wird trotzdem blockiert, damit die korrigierte Fassung bewusst erneut gestaged wird. Exit-Codes: `0` alles in Ordnung, `1` Commit blockiert, `2` Ausführungsfehler.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `EXIT_OK` | `int` | `0` | Exit-Code: keine Beanstandung, der Commit darf fortgesetzt werden. |
| `EXIT_BLOCKED` | `int` | `1` | Exit-Code: Commit blockiert (Syntaxfehler oder automatisch korrigierte Dateien). |
| `EXIT_ERROR` | `int` | `2` | Exit-Code: Ausführungsfehler, etwa kein Git-Repository. |
| `HOOK_MARKER` | `String` | `"# vjava-pre-commit"` | Kennzeichnung im Hook-Skript; nur Hooks mit dieser Zeile dürfen überschrieben werden. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void main(String[] args)` | Einstiegspunkt des Hooks. Erhält das Wurzelverzeichnis des Repositorys als erstes Argument. | `args`: `args[0]` ist das Repository-Wurzelverzeichnis | – | – |
| `static int run(Path repoRoot, PrintStream out, PrintStream err)` | Prüft alle gestagten `.vjava`-Dateien des Repositorys. | `repoRoot`: Wurzelverzeichnis des Repositorys<br>`out`: Standardausgabe für Hinweise<br>`err`: Fehlerausgabe für Blockaden | Exit-Code (`EXIT_OK`, `EXIT_BLOCKED` oder `EXIT_ERROR`) | – |
| `static int check(Path repoRoot, List<String> relPaths, PrintStream out, PrintStream err)` | Prüft eine explizite Dateiliste (relativ zum Wurzelverzeichnis). Unabhängig von Git testbar. | `repoRoot`: Wurzelverzeichnis<br>`relPaths`: relative Pfade der zu prüfenden Dateien<br>`out`: Standardausgabe für Hinweise<br>`err`: Fehlerausgabe für Blockaden | Exit-Code | `IOException`: bei Lese- oder Schreibfehlern |
| `static Path install(Path repoRoot, String javaExe, String classpath)` | Installiert den Hook in `.git/hooks/pre-commit`. Ein fremder, nicht gekennzeichneter Hook wird nicht überschrieben. | `repoRoot`: Wurzelverzeichnis mit `.git`-Verzeichnis<br>`javaExe`: absoluter Pfad zur `java`-Executable<br>`classpath`: Klassenpfad, der `de.swfdtf.tools.VJavaPreCommitHooks` enthält | Pfad des geschriebenen Hooks | `IOException`: wenn das Hook-Verzeichnis fehlt oder ein fremder Hook existiert |
| `static String hookScript(String javaExe, String classpath)` | Erzeugt den Inhalt des Hook-Skripts. | `javaExe`: absoluter Pfad zur `java`-Executable<br>`classpath`: Klassenpfad mit dieser Klasse | POSIX-Shell-Skript | – |
| `static List<String> stagedVjavaFiles(Path repoRoot)` | Liefert die gestagten `.vjava`-Dateien (Status A, C, M, R) relativ zum Wurzelverzeichnis. | `repoRoot`: Wurzelverzeichnis | sortierte Liste relativer Pfade | `IOException`: wenn `git` nicht startet oder fehlschlägt<br>`InterruptedException`: wenn das Warten auf `git` unterbrochen wird |

## `VJavaScriptFormatter`

```text
final class VJavaScriptFormatter
```

Deterministic source formatter for KAGAYAKI `.vjava` hybrid scripts. Normalizes line endings to `\n`, converts leading tabs on Visual Novel lines to 4 spaces, canonicalizes horizontal whitespace inside motion/physics DSL commands, collapses more than two consecutive blank lines to at most two, ensures a single trailing `\n` for non-empty scripts, and preserves embedded `@->{ ... }<<` Java block interiors verbatim.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VJavaScriptFormatter()` | Creates a new `VJavaScriptFormatter`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String format(String source)` | Formats raw `.vjava` script source text according to KAGAYAKI style rules while preserving `@->{ ... }<<` Java block interiors verbatim. | `source`: raw `.vjava` source text (must not be `null`) | formatted `.vjava` source text | – |
| `boolean formatFile(Path vjavaFile)` | Reads `vjavaFile`, formats its contents, and atomically rewrites the file via a temporary file and `StandardCopyOption#ATOMIC_MOVE` only if the formatted output differs from the existing file content. | `vjavaFile`: path to the `.vjava` script file (must not be `null`) | `true` if the file was modified on disk, `false` if already formatted | `IOException`: if the file does not exist, is not a regular file, or I/O fails |

## `VJavaSyntaxHighlighter`

```text
final class VJavaSyntaxHighlighter
```

Fast single-pass lexical syntax highlighter for `.vjava` source scripts mapped to the Dark-Slate `ThemePalette`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VJavaSyntaxHighlighter()` | Creates a new `VJavaSyntaxHighlighter`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<VJavaSyntaxHighlighter.TokenRun> tokenize(String source)` | Tokenizes `source` into Dark-Slate colored `TokenRun` spans in a single O(n) pass. | `source`: raw `.vjava` script text (nullable) | immutable list of contiguous `TokenRun` spans | – |

## `VJavaSyntaxHighlighter.TokenRun`

```text
static final record VJavaSyntaxHighlighter.TokenRun
```

Immutable highlighted span in source character offsets `[startOffset, endOffset)`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `startOffset` | `int` | inclusive zero-based start offset |
| `endOffset` | `int` | exclusive end offset |
| `type` | `VJavaSyntaxHighlighter.TokenType` | classified `TokenType` |
| `colorHex` | `String` | Dark-Slate hex color code |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TokenRun(int startOffset, int endOffset, VJavaSyntaxHighlighter.TokenType type, String colorHex)` | – | `startOffset`<br>`endOffset`<br>`type`<br>`colorHex` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int startOffset()` | – | – | – | – |
| `int endOffset()` | – | – | – | – |
| `VJavaSyntaxHighlighter.TokenType type()` | – | – | – | – |
| `String colorHex()` | – | – | – | – |

## `VJavaSyntaxHighlighter.TokenType`

```text
static final enum VJavaSyntaxHighlighter.TokenType
```

Highlight token categories for `.vjava` syntax elements.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `KEYWORD` | Structural DSL keywords (`label`, `show`, `jump`, etc.). |
| `STRING` | Double- or single-quoted string literals. |
| `COMMENT` | Line comments (`//` or `#`). |
| `VARIABLE` | `$`-prefixed variable declarations or inline references. |
| `JAVA_BLOCK` | Embedded `@->{ ... }<<` native Java blocks. |
| `NUMBER` | Numeric literals. |
| `DEFAULT` | Unhighlighted source spans (identifiers, whitespace, punctuation). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaSyntaxHighlighter.TokenType[] values()` | – | – | – | – |
| `static VJavaSyntaxHighlighter.TokenType valueOf(String name)` | – | `name` | – | – |

## `VJavaToJava`

```text
final class VJavaToJava
```

Übersetzt jede `.vjava`-Datei in eine Java-Klasse, die ihr AST aufbaut. Die Records werden per Reflexion ausgeschrieben, große Werte auf Methoden und Klassen verteilt (64-KB-Grenze je Methode, begrenzter Konstantenpool je Klasse).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PACKAGE` | `String` | `"de.swfdtf.vjava.aot"` | Paket der erzeugten Klassen. |
| `ENTRY_CLASS` | `String` | `"de.swfdtf.vjava.aot.Game"` | Einstiegsklasse, implementiert `de.swfdtf.parser.CompiledScripts`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void main(String[] args)` | Kommandozeile der Aufgabe `transformJava`. | `args`: Projektordner und Ausgabeordner | – | `IOException`: bei Lese- oder Schreibfehlern |
| `static Map<String, String> generate(Path projectDir, boolean encryptStrings, boolean stripJava)` | Erzeugt die Quelltexte eines Projekts. | `projectDir`: Projektordner<br>`encryptStrings`: Texte verschlüsselt ablegen<br>`stripJava`: Quelltext der Java-Blöcke weglassen (Export: die Blöcke liegen kompiliert bei) | Klassenname zu Quelltext | – |
| `static int write(Map<String, String> sources, Path output)` | Schreibt nur geänderte Dateien und entfernt Klassen gelöschter Skripte aus dem erzeugten Paket. | `sources`: Klassenname zu Quelltext<br>`output`: Wurzel der Quelltexte | Anzahl geschriebener Dateien | `IOException`: bei Schreibfehlern |

## `VJavaTour`

```text
final class VJavaTour
```

Interaktive Spracheinführung mit 20 aufeinander aufbauenden Lektionen (`#5393`). Jede Lektion erklärt genau die neuen Sprachmittel an einem Beispiel, stellt eine Aufgabe und prüft die Lösung mit `TutorialExerciseChecker` am Syntaxbaum des echten Parsers. Vorausgesetzt wird nur, was eine frühere Lektion gezeigt hat. Die Weboberfläche liefert `FormatterPlayground` unter `/tour`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<VJavaTour.Lesson> lessons()` | Liefert alle Lektionen. | – | Lektionen in Reihenfolge | – |
| `static TutorialExerciseChecker.Report check(int id, String source)` | Prüft eine Lösung. | `id`: Lektionsnummer ab 1<br>`source`: Quelltext | Prüfbericht | `IllegalArgumentException`: bei unbekannter Nummer |

## `VJavaTour.Lesson`

```text
static final record VJavaTour.Lesson
```

Eine Lektion.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | Nummer ab 1 |
| `title` | `String` | Titel |
| `explanation` | `String` | Erklärung in einfachen Worten |
| `example` | `String` | lauffähiges Beispiel |
| `task` | `String` | Aufgabe |
| `starter` | `String` | Ausgangstext im Editor |
| `solution` | `String` | Musterlösung |
| `exercise` | `TutorialExerciseChecker.Exercise` | automatische Prüfung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Lesson(int id, String title, String explanation, String example, String task, String starter, String solution, TutorialExerciseChecker.Exercise exercise)` | – | `id`<br>`title`<br>`explanation`<br>`example`<br>`task`<br>`starter`<br>`solution`<br>`exercise` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |
| `String title()` | – | – | – | – |
| `String explanation()` | – | – | – | – |
| `String example()` | – | – | – | – |
| `String task()` | – | – | – | – |
| `String starter()` | – | – | – | – |
| `String solution()` | – | – | – | – |
| `TutorialExerciseChecker.Exercise exercise()` | – | – | – | – |

## `VjbcScriptImage`

```text
final class VjbcScriptImage
```

Plattformneutrales Skript-Bytecodeformat `.vjbc` (`#5549`). Ein `.vjbc` ist ein `PortableBinaryWriter`-Datensatz mit Schema-Tag `{@value #SCHEMA_TAG}` und Schemaversion `{@value #SCHEMA_VERSION}`. Die Nutzlast enthält den Modulnamen, die Version der KIR-Textform und das KIR-Modul in dieser Textform. Ganzzahlen sind Little-Endian mit fester Breite, der Datensatz trägt eine CRC-32- Prüfsumme. Zum Laden genügen Parser und Interpreter; es wird kein Compiler und keine Klassendefinition benötigt. Die Klasse liegt im Paket `tools`, weil KIR und der Interpreter dort liegen. Nicht geprüft ist der Lauf auf Android und im Web-Build; dafür fehlen Ziel-SDK, Emulator und Browser auf dieser Maschine.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCHEMA_TAG` | `String` | `"vjbc"` | Schema-Tag des Datensatzes. |
| `SCHEMA_VERSION` | `int` | `1` | Version des Nutzlast-Schemas. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] compile(String sourceFile, String source)` | Übersetzt einen vJava-Quelltext in ein `.vjbc`-Abbild. | `sourceFile`: Dateiname für Diagnosen, z. B. `"main.vjava"`<br>`source`: vJava-Quelltext mit einem Modul | Bytes des Abbilds | `IrVerifier.IrVerificationException`: wenn die erzeugte KIR die Verifikation nicht besteht |
| `static KagayakiIr.Module load(byte[] image)` | Lädt ein `.vjbc`-Abbild und liefert das geprüfte KIR-Modul. | `image`: Bytes eines Abbilds | KIR-Modul | `IllegalArgumentException`: wenn Schema, Schemaversion oder KIR-Version nicht passen<br>`SaveCorruptionException`: bei Prüfsummenfehler oder beschädigtem Datensatz<br>`IrVerifier.IrVerificationException`: wenn das geladene Modul die Verifikation nicht besteht |

## `VoiceCodingCommands`

```text
final class VoiceCodingCommands
```

Sprachbefehle zum Navigieren im vJava-Quelltext (`#5420`). Die Klasse wertet bereits erkannten Text eines Sprachbefehls aus; die Spracherkennung selbst ist nicht enthalten. Unterstützt wird der Befehl `gehe zu Label <Name>`, der die Zeile der Label-Definition liefert. Die Definition wird über den echten vJava-Parser ermittelt, nicht über Textsuche. Das Schreiben von Code per Sprache ist noch nicht umgesetzt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Optional<String> parseGoToLabel(String utterance)` | Liest den Label-Namen aus einem erkannten Befehl `gehe zu Label <Name>`. | `utterance`: erkannter Text des Sprachbefehls | Label-Name in der geschriebenen Schreibweise oder leer, wenn der Befehl nicht passt | – |
| `static VoiceCodingCommands.Result execute(String utterance, Path filePath, String source)` | Führt einen erkannten Sprachbefehl gegen einen Quelltext aus. | `utterance`: erkannter Text des Sprachbefehls<br>`filePath`: logischer Pfad der Datei, für Parsefehler und Zeilenangaben<br>`source`: Quelltext der Datei | Ergebnis mit Status, Zeile und Rückmeldung | – |

## `VoiceCodingCommands.Result`

```text
static final record VoiceCodingCommands.Result
```

Ergebnis der Befehlsauswertung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `status` | `VoiceCodingCommands.Status` | Ausgang des Befehls |
| `label` | `String` | Name des Labels, leer wenn kein Label erkannt wurde |
| `line` | `int` | 1-basierte Zeile der Label-Definition, 0 wenn nicht gesprungen wurde |
| `message` | `String` | menschenlesbare Rückmeldung für den Nutzer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(VoiceCodingCommands.Status status, String label, int line, String message)` | – | `status`<br>`label`<br>`line`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VoiceCodingCommands.Status status()` | – | – | – | – |
| `String label()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `VoiceCodingCommands.Status`

```text
static final enum VoiceCodingCommands.Status
```

Ergebnis-Status eines Sprachbefehls.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `JUMPED` | Der Befehl ist erkannt und das Label wurde gefunden. |
| `LABEL_NOT_FOUND` | Der Befehl ist erkannt, aber das Label existiert nicht in der Datei. |
| `PARSE_FAILED` | Die Datei konnte nicht geparst werden, daher gibt es keine Sprungziele. |
| `NOT_RECOGNIZED` | Der Text entspricht keinem unterstützten Befehl. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VoiceCodingCommands.Status[] values()` | – | – | – | – |
| `static VoiceCodingCommands.Status valueOf(String name)` | – | `name` | – | – |

## `VoiceCueSheet`

```text
final class VoiceCueSheet
```

Aufnahmebogen für Synchronstudios (`#1325`) als CSV und JSON, chronologisch oder nach Sprecher. Die Voice-Datei einer `say`-Zeile ist die der unmittelbar vorausgehenden `voice`-Anweisung desselben Blocks. Fehlt die Anweisung oder die Datei, trägt die Zeile den Status `MISSING`. Das Zielzeitfenster wird aus der Textlänge geschätzt (`{@value #CHARS_PER_SECOND}` Zeichen je Sekunde). Emotionstags sind die Rich-Text-Tags der Zeile. PDF wird nicht erzeugt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CHARS_PER_SECOND` | `int` | `14` | Geschätzte Sprechgeschwindigkeit. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<VoiceCueSheet.Cue> cues(VJavaAst.ProjectAst project, VoiceCueSheet.Order order)` | Erzeugt die Zeilen des Bogens. | `project`: Projekt-AST<br>`order`: Sortierung | Zeilen | – |
| `static String toCsv(List<VoiceCueSheet.Cue> cues)` | Rendert CSV (RFC 4180; Formelanfänge werden entschärft). | `cues`: Zeilen | CSV-Text | – |
| `static String toJson(List<VoiceCueSheet.Cue> cues)` | Rendert JSON. | `cues`: Zeilen | JSON-Array | – |
| `static void export(VJavaAst.ProjectAst project, VoiceCueSheet.Order order, Path target)` | Schreibt `voice-cues.csv` und `voice-cues.json`. | `project`: Projekt-AST<br>`order`: Sortierung<br>`target`: Zielordner | – | `IOException`: bei Schreibfehlern |

## `VoiceCueSheet.Cue`

```text
static final record VoiceCueSheet.Cue
```

Eine Zeile des Bogens.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | stabile Zeilen-ID wie in `VoiceScriptExporter` |
| `speaker` | `String` | Sprecher |
| `text` | `String` | Text ohne Tags |
| `emotions` | `String` | Tags der Zeile, mit Leerzeichen getrennt |
| `context` | `String` | vorhergehende Zeile oder leer |
| `targetSeconds` | `double` | geschätztes Zeitfenster |
| `voiceFile` | `String` | Pfad der Voice-Datei oder leer |
| `status` | `String` | `OK` oder `MISSING` |
| `location` | `String` | Quelldatei:Zeile |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Cue(String id, String speaker, String text, String emotions, String context, double targetSeconds, String voiceFile, String status, String location)` | – | `id`<br>`speaker`<br>`text`<br>`emotions`<br>`context`<br>`targetSeconds`<br>`voiceFile`<br>`status`<br>`location` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String speaker()` | – | – | – | – |
| `String text()` | – | – | – | – |
| `String emotions()` | – | – | – | – |
| `String context()` | – | – | – | – |
| `double targetSeconds()` | – | – | – | – |
| `String voiceFile()` | – | – | – | – |
| `String status()` | – | – | – | – |
| `String location()` | – | – | – | – |

## `VoiceCueSheet.Order`

```text
static final enum VoiceCueSheet.Order
```

Sortierung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CHRONOLOGICAL` | Reihenfolge im Skript. |
| `BY_SPEAKER` | Nach Sprecher gruppiert, innerhalb chronologisch. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VoiceCueSheet.Order[] values()` | – | – | – | – |
| `static VoiceCueSheet.Order valueOf(String name)` | – | `name` | – | – |

## `VoiceImportCheck`

```text
final class VoiceImportCheck
```

Prüft angelieferte Sprachaufnahmen auf Stille am Anfang und Ende und auf die Lautheit nach ITU-R BS.1770 (`#2735`), damit das Untertitel-Timing nicht davonläuft. Aufruf: `VoiceImportCheck <ordner>`; Exit-Code 1 bei Befunden.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<QaFinding> check(Path file)` | Prüft eine Aufnahme. | `file`: `.ogg` oder `.wav` | Befunde `VO_LEADING_SILENCE_EXCESS`, `VO_TRAILING_SILENCE_EXCESS`, `VO_LOUDNESS_OFF` | `IOException`: wenn die Datei nicht lesbar ist |
| `static void main(String[] args)` | Kommandozeile. | `args`: Ordner mit Aufnahmen | – | `IOException`: wenn eine Datei nicht lesbar ist |

## `VoiceScriptExporter`

```text
final class VoiceScriptExporter
```

Drehbuch-Export für Sprecher (`#5371`): jede Dialogzeile genau einmal, je Charakter, mit Kontext. Die Zeilen-ID hängt nur von Label, Sprecher, Text und der Nummer gleicher Zeilen im Label ab. Das Einfügen oder Verschieben anderer Zeilen ändert sie nicht; eine Textänderung ergibt bewusst eine neue ID (die Aufnahme ist dann veraltet).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<VoiceScriptExporter.VoiceLine> collect(VJavaAst.ProjectAst project)` | Sammelt alle Dialogzeilen des Projekts in Label- und Quellreihenfolge. | `project`: Projekt-AST | Zeilen | – |
| `static String toHtml(VJavaAst.ProjectAst project)` | Rendert das druckbare Drehbuch (HTML, je Charakter eine Seite). | `project`: Projekt-AST | HTML | – |
| `static String toRecordingHtml(VJavaAst.ProjectAst project, int linesPerSession)` | Druckfertiges Aufnahmeskript für das Tonstudio (`#2744`): je Charakter und Aufnahmesitzung eine Seite mit Dateiname, Regieanweisung, Satz davor und danach und Ziel-Dauer. | `project`: Projekt-AST<br>`linesPerSession`: Zeilen je Sitzung | HTML | – |

## `VoiceScriptExporter.VoiceLine`

```text
static final record VoiceScriptExporter.VoiceLine
```

Eine zu sprechende Zeile.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | stabile Zeilen-ID |
| `speaker` | `String` | Anzeigename des Charakters |
| `text` | `String` | Dialogtext ohne Tags |
| `context` | `String` | vorhergehende Zeile im Label oder leer |
| `label` | `String` | Labelname |
| `location` | `String` | Quelldatei:Zeile |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VoiceLine(String id, String speaker, String text, String context, String label, String location)` | – | `id`<br>`speaker`<br>`text`<br>`context`<br>`label`<br>`location` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String speaker()` | – | – | – | – |
| `String text()` | – | – | – | – |
| `String context()` | – | – | – | – |
| `String label()` | – | – | – | – |
| `String location()` | – | – | – | – |

## `VoiceSubtitleCoverage`

```text
final class VoiceSubtitleCoverage
```

Sucht `.ogg`-Sprachaufnahmen, zu deren Zeile keine Übersetzung existiert (`#2734`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> orphans(VJavaAst.ProjectAst project, String voiceDir, String language)` | Sucht Aufnahmen ohne Übersetzung. | `project`: Projekt<br>`voiceDir`: Ordner der Aufnahmen relativ zum Projekt, z. B. `assets/audio/vo`<br>`language`: Name des `translate`-Blocks | verwaiste Dateien, relativ zum Projekt und sortiert | `IOException`: bei Lesefehlern |

## `VoiceSubtitleSyncService`

```text
final class VoiceSubtitleSyncService
```

Voice-over-zu-Untertitel-Zeitcode-Synchronisation (`#2641`). Liest SRT- oder WebVTT-Untertitel je Szene, quantisiert jede Cue-Zeit auf ganze Frames (Frame-Dauer `1000 / fps` ms, daher muss `fps` die Zahl 1000 teilen), erzeugt je vertonter Szene eine WebVTT-Spur und meldet `SUBTITLE_DURATION_OVERRUN`, wenn die Sprachaudio einer Cue ihre Anzeigedauer um mehr als 15 % überschreitet (`audioMs > anzeigeMs * 1,15`). Die Sprachlängen liefert der Aufrufer, zum Beispiel über `AudioDecoder.probeDuration`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `OVERRUN_TOLERANCE_PERCENT` | `int` | `15` | Erlaubter Überhang der Sprachaudio gegenüber der Anzeigedauer in Prozent. |
| `CODE_DURATION_OVERRUN` | `String` | `"SUBTITLE_DURATION_OVERRUN"` | Diagnosecode für einen Überhang über `OVERRUN_TOLERANCE_PERCENT`. |
| `CODE_CUE_MISMATCH` | `String` | `"VOICE_CUE_MISMATCH"` | Diagnosecode, wenn Anzahl Cues und Sprachclips einer Szene nicht übereinstimmen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VoiceSubtitleSyncService()` | Erstellt einen `VoiceSubtitleSyncService`; die Klasse besitzt nur statische Methoden. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<VoiceSubtitleSyncService.SubtitleCue> parseCues(String subtitleText)` | Parst SRT- oder WebVTT-Text in Cues. Zeilen ohne Zeitcode werden als Index- bzw. Kopfzeilen ignoriert. | `subtitleText`: Untertiteltext | Cues in Dateireihenfolge | `NullPointerException`: wenn `subtitleText` `null` ist |
| `static long quantizeToFrame(long ms, int fps)` | Quantisiert eine Zeit in Millisekunden auf die nächste Frame-Grenze. | `ms`: Zeit in Millisekunden<br>`fps`: Bilder pro Sekunde (muss 1000 teilen) | Zeit in Millisekunden, die ein ganzzahliges Vielfaches von `1000 / fps` ist | `IllegalArgumentException`: wenn `fps` nicht 1000 teilt |
| `static VoiceSubtitleSyncService.SyncResult sync(Map<String, String> subtitleTextBySceneId, Map<String, List<Double>> audioSecondsByScene, int fps)` | Erzeugt aus Untertiteln und Sprachlängen je Szene WebVTT-Spuren und Befunde. | `subtitleTextBySceneId`: SRT-/WebVTT-Text je Szene; nur vertonte Szenen erzeugen eine Spur<br>`audioSecondsByScene`: Sprachlängen in Sekunden je Szene, in Cue-Reihenfolge<br>`fps`: Bilder pro Sekunde (muss 1000 teilen, z. B. 25) | Spuren je vertonter Szene und Befunde | `NullPointerException`: wenn ein Argument `null` ist<br>`IllegalArgumentException`: wenn `fps` nicht 1000 teilt oder eine Sprachlänge negativ ist |

## `VoiceSubtitleSyncService.Finding`

```text
static final record VoiceSubtitleSyncService.Finding
```

Ein Befund der Synchronisation.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sceneId` | `String` | betroffene Szene |
| `code` | `String` | Diagnosecode (`CODE_DURATION_OVERRUN` oder `CODE_CUE_MISMATCH`) |
| `message` | `String` | menschenlesbare Beschreibung mit Cue-Index und Werten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Finding(String sceneId, String code, String message)` | Prüft, dass alle Felder gesetzt sind. | `sceneId`: betroffene Szene<br>`code`: Diagnosecode<br>`message`: Beschreibung | `NullPointerException`: wenn ein Feld `null` ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String sceneId()` | – | – | – | – |
| `String code()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `VoiceSubtitleSyncService.SubtitleCue`

```text
static final record VoiceSubtitleSyncService.SubtitleCue
```

Eine geparste Untertitel-Cue mit Zeiten in Millisekunden.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `startMs` | `long` | Beginn in Millisekunden |
| `endMs` | `long` | Ende in Millisekunden |
| `text` | `String` | Anzeigetext (Zeilen mit Zeilenumbruch) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SubtitleCue(long startMs, long endMs, String text)` | Prüft die Zeitwerte der Cue. | `startMs`: Beginn in Millisekunden<br>`endMs`: Ende in Millisekunden<br>`text`: Anzeigetext | `IllegalArgumentException`: wenn das Ende nicht nach dem Beginn liegt oder ein Wert negativ ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long startMs()` | – | – | – | – |
| `long endMs()` | – | – | – | – |
| `String text()` | – | – | – | – |

## `VoiceSubtitleSyncService.SyncResult`

```text
static final record VoiceSubtitleSyncService.SyncResult
```

Ergebnis einer Synchronisation.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `vttBySceneId` | `Map<String, String>` | WebVTT-Spur je vertonter Szene (Schlüssel = Szenen-ID) |
| `findings` | `List<VoiceSubtitleSyncService.Finding>` | alle Befunde in Szenenreihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SyncResult(Map<String, String> vttBySceneId, List<VoiceSubtitleSyncService.Finding> findings)` | Erzeugt ein unveränderliches Ergebnis. | `vttBySceneId`: WebVTT-Spuren je Szene<br>`findings`: Befunde | `NullPointerException`: wenn ein Argument `null` ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean hasDurationOverrun()` | Gibt an, ob mindestens ein Überhang gemeldet wurde. | – | `true`, wenn ein `CODE_DURATION_OVERRUN`-Befund existiert | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, String> vttBySceneId()` | – | – | – | – |
| `List<VoiceSubtitleSyncService.Finding> findings()` | – | – | – | – |

## `VpakArchiver`

```text
final class VpakArchiver
```

Binary `.vpak` asset and script archive packer/reader for KAGAYAKI standalone builds. Uses a compact binary container (`MAGIC = "VPAK"`, `FORMAT_VERSION = 1`) with per-entry Deflate compression and CRC32 integrity verification.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAGIC` | `String` | `"VPAK"` | 4-byte ASCII magic header identifying a KAGAYAKI `.vpak` archive. |
| `FORMAT_VERSION` | `int` | `1` | Current unencrypted binary container format version. |
| `FORMAT_VERSION_ENCRYPTED` | `int` | `2` | AES-CTR encrypted binary container format version. |
| `PRECOMPILED_SCRIPTS_ENTRY` | `String` | `"META-INF/compiled-scripts.vjc"` | Virtual archive path holding precompiled `.vjava` label indices and bytecode (`#0080`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<VpakArchiver.VpakEntryInfo> pack(Path projectDir, Path outputVpak)` | Packs a KAGAYAKI project directory into a compressed `.vpak` archive at `outputVpak`. Includes `project.vjava.json`, all `**``/*.vjava` scripts, `assets/**`, and `tl/**`, excluding `saves/`, `.git/`, `build/`, and `dist/`. | `projectDir`: project root directory<br>`outputVpak`: destination `.vpak` file path | immutable list of packed entry descriptors in deterministic archive order | `IOException`: if scanning, compressing, or writing the archive fails |
| `static List<VpakArchiver.VpakEntryInfo> pack(Path projectDir, Path outputVpak, String encryptionKey)` | Packs a KAGAYAKI project directory into a compressed `.vpak` archive at `outputVpak`, optionally encrypting compressed payloads and the table of contents with AES-256 CTR when `encryptionKey` is non-blank. | `projectDir`: project root directory<br>`outputVpak`: destination `.vpak` file path<br>`encryptionKey`: optional passphrase to enable `FORMAT_VERSION_ENCRYPTED` (nullable/blank = v1) | immutable list of packed entry descriptors in deterministic archive order | `IOException`: if scanning, compressing, encrypting, or writing the archive fails |
| `static List<VpakArchiver.VpakEntryInfo> packExcluding(Path projectDir, Path outputVpak, String encryptionKey, Set<String> excludedPaths)` | Packs a project like `pack(Path, Path, String)` but leaves out the given project-relative files, e.g. unreferenced assets determined by reachability analysis (`#5651`). | `projectDir`: project root directory<br>`outputVpak`: destination `.vpak` file path<br>`encryptionKey`: optional passphrase to enable `FORMAT_VERSION_ENCRYPTED` (nullable/blank = v1)<br>`excludedPaths`: normalized Unix-style relative paths that must not be packed | immutable list of packed entry descriptors in deterministic archive order | `IOException`: if scanning, compressing, or writing the archive fails |
| `static List<VpakArchiver.VpakEntryInfo> packWithPrecompiledScripts(Path projectDir, Path outputVpak, String encryptionKey)` | Scans and precompiles all `.vjava` scripts in `projectDir` into JVM bytecode and packs the serialized `CompiledScriptBundle` at `PRECOMPILED_SCRIPTS_ENTRY` inside the resulting `.vpak` archive for instant release boot without runtime `javac` (`#0080`). | `projectDir`: project root directory<br>`outputVpak`: destination `.vpak` file path<br>`encryptionKey`: optional passphrase to enable `FORMAT_VERSION_ENCRYPTED` (nullable/blank = v1) | immutable list of packed entry descriptors including `PRECOMPILED_SCRIPTS_ENTRY` | `IOException`: if scanning, compiling, or writing the archive fails |
| `static List<VpakArchiver.VpakEntryInfo> packReplacing(Path projectDir, Path outputVpak, String encryptionKey, Map<String, byte[]> replacements)` | Wie `pack(Path, Path, String)`, aber mit ersetzten Inhalten einzelner Projektdateien, z. B. gekürzten Schriften (`#1997`). | `projectDir`: Projektwurzel<br>`outputVpak`: Zielarchiv<br>`encryptionKey`: Schlüssel oder `null`<br>`replacements`: relativer Pfad (mit `/`) zu neuem Inhalt | Einträge | `IOException`: bei Lese- oder Schreibfehlern |
| `static VpakArchiver.VpakArchive open(Path vpakFile)` | Opens an existing `.vpak` archive for indexed reading and CRC32-verified extraction. | `vpakFile`: path to the `.vpak` archive | opened `VpakArchive` handle | `IOException`: if the file cannot be opened or has an invalid header/TOC |
| `static VpakArchiver.VpakArchive open(Path vpakFile, String decryptionKey)` | Opens an existing `.vpak` archive (v1 plain or v2 AES-CTR encrypted) for indexed reading and CRC32-verified extraction. | `vpakFile`: path to the `.vpak` archive<br>`decryptionKey`: optional passphrase required when the archive uses `FORMAT_VERSION_ENCRYPTED` | opened `VpakArchive` handle | `IOException`: if the file cannot be opened, has an invalid key, or has a corrupt header/TOC |

## `VpakArchiver.VpakArchive`

```text
static final class VpakArchiver.VpakArchive implements AutoCloseable
```

Open handle for reading and verifying entries from a `.vpak` archive.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<VpakArchiver.VpakEntryInfo> listEntries()` | Returns an immutable list of all entry descriptors in archive order. | – | list of `VpakEntryInfo` | – |
| `boolean contains(String path)` | Returns whether an entry exists at `path` in this archive. | `path`: relative archive path | `true` if present | – |
| `byte[] readEntry(String path)` | Reads, decompresses, and CRC32-verifies the payload for `path`. | `path`: relative archive path | uncompressed entry bytes | `IOException`: if the entry is missing, decompression fails, or CRC32 verification fails |
| `void extractAll(Path targetDir)` | Extracts and CRC32-verifies all archive entries into `targetDir`. | `targetDir`: destination root directory | – | `IOException`: if extraction fails, path traversal is attempted, or integrity checks fail |
| `void close()` | – | – | – | `IOException` |

## `VpakArchiver.VpakEntryInfo`

```text
static final record VpakArchiver.VpakEntryInfo
```

Metadata describing a single packed entry inside a `.vpak` archive.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `path` | `String` | normalized Unix-style relative archive path |
| `uncompressedSize` | `long` | original uncompressed byte size |
| `compressedSize` | `long` | Deflate-compressed payload byte size |
| `crc32` | `long` | unsigned CRC32 checksum of the uncompressed payload |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VpakEntryInfo(String path, long uncompressedSize, long compressedSize, long crc32)` | – | `path`<br>`uncompressedSize`<br>`compressedSize`<br>`crc32` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String path()` | – | – | – | – |
| `long uncompressedSize()` | – | – | – | – |
| `long compressedSize()` | – | – | – | – |
| `long crc32()` | – | – | – | – |

## `VpakDeltaPatcher`

```text
final class VpakDeltaPatcher
```

Delta-Patches (`.vpatch`) zwischen zwei `.vpak`-Versionen per FastCDC und bsdiff mit atomarem Ziel-Rebuild (`#2827`). Erzeugung: Beide Archive werden parallel mit `FastCdcChunker` in inhaltsdefinierte Chunks zerlegt (XXH3-64 + Länge als Chunk-Schlüssel, SHA-256 über die ganze Datei). Neue Chunks, die im alten Archiv vorkommen, werden zu `COPY`-Bereichen zusammengefasst; zusammenhängende unbekannte Bereiche werden per `BsDiff` gegen den alten Bereich zwischen den benachbarten Treffern kodiert (oder als Deflate-`INSERT`, falls kleiner). Anwendung: Der Zielinhalt wird in eine temporäre Datei im Zielverzeichnis geschrieben, dabei per SHA-256 gegen den im Patch hinterlegten Hash geprüft und erst dann per `ATOMIC_MOVE` an die Zielstelle verschoben — bei jedem Fehler bleibt das Ziel unverändert. "VPATCH01" · u64 oldSize · sha256(old) · u64 newSize · sha256(new) · u32 opCount · ops COPY = u8 1 · u64 oldOffset · u64 length INSERT = u8 2 · u64 length · u32 storedLength · deflate(bytes) BSDIFF = u8 3 · u64 oldOffset · u32 oldLength · u32 newLength · u32 patchLength · KBSDIFF1-Delta

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAGIC` | `String` | `"VPATCH01"` | Magic des Patch-Formats. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VpakDeltaPatcher.PatchStats createPatch(Path oldFile, Path newFile, Path patchFile, FastCdcChunker chunker)` | Erzeugt einen Patch von `oldFile` nach `newFile`. | `oldFile`: alte Archivversion<br>`newFile`: neue Archivversion<br>`patchFile`: Zieldatei des Patches (wird atomar geschrieben)<br>`chunker`: Chunker (z. B. `FastCdcChunker#forArchives()`) | Statistik | `IOException`: bei Lese- oder Schreibfehlern |
| `static byte[] applyPatch(Path oldFile, Path patchFile, Path target)` | Wendet einen Patch an und ersetzt `target` atomar durch das bit-identische neue Archiv. `target` darf gleich `oldFile` sein (In-place-Update). | `oldFile`: alte Archivversion (wird per Größe und SHA-256 geprüft)<br>`patchFile`: Patch<br>`target`: Zielpfad | SHA-256 des geschriebenen Ziels (gleich dem im Patch hinterlegten Hash) | `IOException`: wenn Quelle oder Patch nicht passen oder das Ergebnis nicht verifiziert werden kann; das Ziel bleibt dann unverändert |
| `static byte[] sha256(Path file)` | Berechnet SHA-256 einer Datei. | `file`: Datei | 32-Byte-Hash | `IOException`: bei Lesefehlern |

## `VpakDeltaPatcher.PatchStats`

```text
static final record VpakDeltaPatcher.PatchStats
```

Statistik einer Patch-Erzeugung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `patchSize` | `long` | Größe der `.vpatch`-Datei |
| `oldChunks` | `int` | Chunks im alten Archiv |
| `newChunks` | `int` | Chunks im neuen Archiv |
| `copiedBytes` | `long` | aus dem alten Archiv übernommene Bytes |
| `literalBytes` | `long` | per bsdiff/INSERT kodierte neue Bytes |
| `copyOps` | `int` | Anzahl `COPY`-Operationen |
| `bsdiffOps` | `int` | Anzahl `BSDIFF`-Operationen |
| `insertOps` | `int` | Anzahl `INSERT`-Operationen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PatchStats(long patchSize, int oldChunks, int newChunks, long copiedBytes, long literalBytes, int copyOps, int bsdiffOps, int insertOps)` | – | `patchSize`<br>`oldChunks`<br>`newChunks`<br>`copiedBytes`<br>`literalBytes`<br>`copyOps`<br>`bsdiffOps`<br>`insertOps` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long patchSize()` | – | – | – | – |
| `int oldChunks()` | – | – | – | – |
| `int newChunks()` | – | – | – | – |
| `long copiedBytes()` | – | – | – | – |
| `long literalBytes()` | – | – | – | – |
| `int copyOps()` | – | – | – | – |
| `int bsdiffOps()` | – | – | – | – |
| `int insertOps()` | – | – | – | – |

## `VpakFrameCodec`

```text
interface VpakFrameCodec
```

SPI für den Frame-Codec eines `.vpak`-v3-Eintrags (`#2824`). Jeder Frame wird unabhängig kodiert, damit `VpakSeekableChannel` einzelne Frames ohne Vorgänger dekomprimieren kann. Referenz-Implementierungen sind `ZstdFrameCodec` (Zstd-Frames, Raw/RLE-Blöcke) und `DeflateFrameCodec`; ein nativer Zstd-Codec kann sich unter derselben `id()` registrieren.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int id()` | Liefert die im Inhaltsverzeichnis gespeicherte Codec-Kennung. | – | Kennung (1..255) | – |
| `String name()` | Liefert einen lesbaren Namen. | – | Codec-Name | – |
| `byte[] encodeFrame(byte[] src, int off, int len)` | Kodiert einen Frame. | `src`: Quelldaten<br>`off`: Startindex<br>`len`: Länge | kodierter, eigenständiger Frame | – |
| `int decodeFrame(byte[] frame, int off, int len, byte[] dst, int dstOff, int expected)` | Dekodiert einen Frame. | `frame`: kodierter Frame<br>`off`: Startindex im Frame-Puffer<br>`len`: Länge des kodierten Frames<br>`dst`: Zielpuffer<br>`dstOff`: Startindex im Ziel<br>`expected`: erwartete dekodierte Länge laut Seek-Table | Anzahl dekodierter Bytes | `IOException`: wenn der Frame beschädigt oder nicht unterstützt ist |

## `VpakIntegrityException`

```text
final class VpakIntegrityException extends IOException
```

Ein gelesener Block oder der Merkle-Baum eines versiegelten `.vpak` passt nicht (`#2829`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VpakIntegrityException(String message)` | Erzeugt die Ausnahme. | `message`: Beschreibung des Verstoßes | – |

## `VpakManifestInspector`

```text
final class VpakManifestInspector
```

Inspects KAGAYAKI `.vpak` archives via `VpakArchiver#open(Path)`, verifying every entry's decompression and CRC32 integrity while aggregating byte statistics by file extension.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VpakManifestInspector()` | Creates a new `VpakManifestInspector`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VpakManifestInspector.VpakInspectionReport inspect(Path vpakFile)` | Opens `vpakFile`, reads and verifies every entry using `VpakArchiver.VpakArchive#readEntry(String)`, and returns an immutable `VpakInspectionReport`. | `vpakFile`: path to the `.vpak` archive file (must not be `null`) | immutable `VpakInspectionReport` with size totals, extension breakdown, and corruption list | `IOException`: if the archive file cannot be opened or has an invalid header/table of contents |
| `VpakManifestInspector.VpakInspectionReport inspect(Path vpakFile, String decryptionKey)` | Opens `vpakFile` (plain v1 or AES-CTR encrypted v2 using `decryptionKey`), reads and verifies every entry, and returns an immutable `VpakInspectionReport`. | `vpakFile`: path to the `.vpak` archive file (must not be `null`)<br>`decryptionKey`: optional passphrase when inspecting encrypted archives (nullable) | immutable `VpakInspectionReport` with size totals, extension breakdown, and corruption list | `IOException`: if the archive file cannot be opened or has an invalid key/header/table of contents |

## `VpakManifestInspector.VpakInspectionReport`

```text
static final record VpakManifestInspector.VpakInspectionReport
```

Aggregated inspection and integrity verification report for a `.vpak` archive.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `vpakPath` | `Path` | normalized path to the inspected archive |
| `entryCount` | `int` | total number of entries listed in the archive table of contents |
| `totalUncompressedBytes` | `long` | sum of uncompressed byte sizes across all entries |
| `totalCompressedBytes` | `long` | sum of compressed payload byte sizes across all entries |
| `compressionRatio` | `double` | ratio of compressed to uncompressed bytes (`0.0` when empty) |
| `bytesByExtension` | `Map<String, Long>` | unmodifiable map of lowercase file extension to total uncompressed bytes |
| `corruptedEntries` | `List<String>` | unmodifiable list of entry paths whose decompression or CRC32 check failed |
| `integrityVerified` | `boolean` | `true` when all entries passed decompression and CRC32 verification |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VpakInspectionReport(Path vpakPath, int entryCount, long totalUncompressedBytes, long totalCompressedBytes, double compressionRatio, Map<String, Long> bytesByExtension, List<String> corruptedEntries, boolean integrityVerified)` | Validates archive path, byte counters, and compression ratio. | `vpakPath`<br>`entryCount`<br>`totalUncompressedBytes`<br>`totalCompressedBytes`<br>`compressionRatio`<br>`bytesByExtension`<br>`corruptedEntries`<br>`integrityVerified` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path vpakPath()` | – | – | – | – |
| `int entryCount()` | – | – | – | – |
| `long totalUncompressedBytes()` | – | – | – | – |
| `long totalCompressedBytes()` | – | – | – | – |
| `double compressionRatio()` | – | – | – | – |
| `Map<String, Long> bytesByExtension()` | – | – | – | – |
| `List<String> corruptedEntries()` | – | – | – | – |
| `boolean integrityVerified()` | – | – | – | – |

## `VpakMerkle`

```text
final class VpakMerkle
```

SHA-256-Merkle-Tree über 64-KiB-Blöcke im Kopf eines `.vpak` mit Prüfung beim Lesen (`#2829`). "VPAK" · u32 version = 4 · u32 blockSize · u64 payloadLength · root\[32\] · u32 leafCount · leaf\[32\]\*leafCount payload = unverändertes .vpak v3 Blatt = SHA-256(0x00 ‖ Block), Knoten = SHA-256(0x01 ‖ links ‖ rechts); ein einzelner Knoten ohne Partner wird unverändert hochgereicht. Beim Öffnen wird nur der Kopf geprüft (Blätter gegen die Wurzel). Nutzdaten-Blöcke werden erst beim Lesen gehasht; geliefert wird ausschließlich aus dem geprüften Puffer. Die Wurzel selbst schützt nur gegen Beschädigung; gegen Angreifer muss sie signiert oder extern bekannt sein (Überladung mit `expectedRoot`). `VpakV3Archive#open(Path)` erkennt das Format selbst.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FORMAT_VERSION` | `int` | `4` | Formatversion versiegelter Container. |
| `BLOCK_SIZE` | `int` | `65536` | Blockgröße des Merkle-Baums. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] seal(Path input, Path output)` | Versiegelt ein `.vpak` v3 mit einem Merkle-Baum. | `input`: Archiv im Format v3<br>`output`: Zieldatei (wird atomar ersetzt, darf gleich `input` sein) | Wurzel-Hash | `IOException`: wenn die Quelle kein v3-Archiv ist oder beim Schreiben |

## `VpakResourceProvider`

```text
final class VpakResourceProvider implements ResourceProvider
```

`ResourceProvider` backed by an indexed `VpakArchiver.VpakArchive` so standalone builds can boot scripts, textures, audio, and translations directly from `game.vpak` without extracting loose asset directories to disk.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VpakResourceProvider open(Path vpakFile, String decryptionKey)` | Opens `vpakFile` with an optional `decryptionKey` and wraps it as a `VpakResourceProvider`. | `vpakFile`: path to the `.vpak` archive (must not be `null`)<br>`decryptionKey`: optional passphrase for AES-CTR encrypted archives (nullable/blank for v1) | opened `VpakResourceProvider` handle | `IOException`: if the archive cannot be opened or header/TOC decryption fails |
| `boolean contains(String relativePath)` | – | `relativePath` | – | – |
| `byte[] readBytes(String relativePath)` | – | `relativePath` | – | `IOException` |
| `List<String> listPaths()` | – | – | – | – |
| `String getSourceDescription()` | – | – | – | – |
| `void verifyIntegrity()` | – | – | – | `IOException` |
| `void close()` | – | – | – | `IOException` |

## `VpakSeekableChannel`

```text
final class VpakSeekableChannel implements SeekableByteChannel
```

Wahlfreier Lesezugriff auf einen frameweise komprimierten `.vpak`-v3-Eintrag (`#2824`). Beim Öffnen wird nur die Seek-Table (Zstd-Seekable-Format am Eintragsende) gelesen und in Präfixsummen überführt. Die Frame-Suche ist bei gleich großen Frames O(1) (`offset / frameSize`), sonst O(log n). `read(long, int)` liest und dekodiert ausschließlich die Frames, die den angefragten Bereich überdecken; der zuletzt dekodierte Frame wird zwischengespeichert. Positionsgebundene Lesezugriffe nutzen `FileChannel#read(ByteBuffer, long)` und verändern die Position des gemeinsamen Dateikanals nicht.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] read(long offset, int length)` | Liest `length` Bytes ab `offset` des Klartexts. | `offset`: Klartext-Position<br>`length`: Anzahl Bytes (wird am Eintragsende gekürzt) | gelesene Bytes | `IOException`: bei Lese- oder Dekodierfehlern |
| `int read(long offset, byte[] dst, int dstOff, int length)` | Liest in ein vorhandenes Array. | `offset`: Klartext-Position<br>`dst`: Ziel<br>`dstOff`: Startindex im Ziel<br>`length`: gewünschte Länge | tatsächlich gelesene Bytes (`-1` am Ende) | `IOException`: bei Lese- oder Dekodierfehlern |
| `int frameIndex(long plainPosition)` | Liefert den Index des Frames, der die Klartext-Position enthält. | `plainPosition`: Klartext-Position (0 .. size-1) | Frame-Index | – |
| `int frameCount()` | Liefert die Anzahl Frames. | – | Frame-Anzahl | – |
| `long framesDecoded()` | Liefert, wie viele Frames bisher dekodiert wurden. | – | Anzahl Dekodierungen | – |
| `long compressedBytesRead()` | Liefert, wie viele komprimierte Bytes bisher von der Platte gelesen wurden. | – | gelesene Bytes | – |
| `int read(ByteBuffer dst)` | – | `dst` | – | `IOException` |
| `int write(ByteBuffer src)` | – | `src` | – | – |
| `long position()` | – | – | – | `IOException` |
| `SeekableByteChannel position(long newPosition)` | – | `newPosition` | – | `IOException` |
| `long size()` | – | – | – | – |
| `SeekableByteChannel truncate(long newSize)` | – | `newSize` | – | – |
| `boolean isOpen()` | – | – | – | – |
| `void close()` | Schließt nur diesen Kanal; der Dateikanal des Archivs bleibt offen. | – | – | – |

## `VpakStreamInstaller`

```text
final class VpakStreamInstaller implements AutoCloseable
```

Lädt Chunk-Gruppen eines `VpakStreamManifest` on demand in ein Installationsverzeichnis (`#2851`). Erlaubt sind `https` sowie `http` nur auf Loopback; Größe und SHA-256 werden vor dem Entpacken geprüft, Archivpfade dürfen das Zielverzeichnis nicht verlassen. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VpakStreamInstaller(VpakStreamManifest manifest, Path installDir)` | Erzeugt einen Installer. | `manifest`: geprüftes Manifest<br>`installDir`: Zielverzeichnis des Spiels | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void installBootstrap()` | Installiert die Bootstrap-Gruppe. | – | – | `IOException`: bei Download-, Prüf- oder Schreibfehlern |
| `boolean ensureLabel(String label)` | Stellt sicher, dass die Gruppe installiert ist, die das Label definiert. | `label`: Label-Name | `true`, wenn dafür jetzt heruntergeladen wurde | `IOException`: bei Download-, Prüf- oder Schreibfehlern<br>`IllegalArgumentException`: wenn keine Gruppe das Label kennt |
| `Set<String> installedGroups()` | Installierte Gruppen dieser Instanz. | – | Gruppen-IDs in Installationsreihenfolge | – |
| `static VpakStreamManifest readManifest(Path file)` | Liest ein Manifest aus einer Datei. | `file`: Manifest-Datei | geprüftes Manifest | `IOException`: bei Lesefehlern oder Überschreiten der Größengrenze |
| `void close()` | – | – | – | – |

## `VpakStreamManifest`

```text
final record VpakStreamManifest
```

Streaming-Manifest `.vpak.stream.json` (`#2851`): Chunk-Gruppen (`bootstrap`, `episodic_N`) mit CDN-URL, Größe, SHA-256, Asset-Bytes und enthaltenen Labels.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `groups` | `List<VpakStreamManifest.Group>` | Gruppen in Ladereihenfolge; die erste ist `BOOTSTRAP` |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCHEMA` | `String` | `"kagayaki.vpak.stream/v1"` | Schema-Kennung des Manifests. |
| `FILE_SUFFIX` | `String` | `".vpak.stream.json"` | Dateiendung des Manifests. |
| `BOOTSTRAP` | `String` | `"bootstrap"` | Name der Gruppe für die Erstinstallation. |
| `MAX_JSON_BYTES` | `int` | `1048576` | Obergrenze für eingelesene Manifeste in Bytes. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VpakStreamManifest(List<VpakStreamManifest.Group> groups)` | Kopiert die Gruppen und verlangt eine führende Bootstrap-Gruppe. | `groups` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double bootstrapAssetShare()` | Anteil der Bootstrap-Assets an allen Assets. | – | Wert zwischen 0 und 1 (0 ohne Assets) | – |
| `String toJson()` | Serialisiert das Manifest als JSON. | – | JSON-Text | – |
| `static VpakStreamManifest parse(String json)` | Liest ein Manifest; der Inhalt gilt als nicht vertrauenswürdig. | `json`: JSON-Text | geprüftes Manifest | `IllegalArgumentException`: bei unbekanntem Schema oder ungültigen Feldern |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<VpakStreamManifest.Group> groups()` | – | – | – | – |

## `VpakStreamManifest.Group`

```text
static final record VpakStreamManifest.Group
```

Eine nachladbare Chunk-Gruppe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | `bootstrap` oder `episodic_N` |
| `url` | `String` | Download-Adresse auf dem CDN |
| `size` | `long` | Größe der `.vpak`-Datei in Bytes |
| `sha256` | `String` | Prüfsumme der `.vpak`-Datei (hexadezimal) |
| `assetBytes` | `long` | unkomprimierte Bytes der enthaltenen Dateien unter `assets/` |
| `labels` | `List<String>` | in den Skripten der Gruppe definierte Labels |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Group(String id, String url, long size, String sha256, long assetBytes, List<String> labels)` | Prüft die Felder und kopiert die Labels. | `id`<br>`url`<br>`size`<br>`sha256`<br>`assetBytes`<br>`labels` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String url()` | – | – | – | – |
| `long size()` | – | – | – | – |
| `String sha256()` | – | – | – | – |
| `long assetBytes()` | – | – | – | – |
| `List<String> labels()` | – | – | – | – |

## `VpakStreamPackager`

```text
final class VpakStreamPackager
```

Teilt ein Projekt in `bootstrap.vpak` und `episodic_N.vpak` samt `VpakStreamManifest` (`#2851`). Skripte und übrige Nicht-Asset-Dateien liegen vollständig im Bootstrap (das Projekt wird beim Start komplett geparst). Assets folgen dem ersten Skript, das sie braucht: als Pfad-Literal oder über ein per `scene`/`show` benutztes Bild. Alles, was kein Episoden-Skript allein braucht, bleibt im Bootstrap; nirgends referenzierte Assets landen in der letzten Episode. Dynamisch zusammengesetzte Pfade werden nicht erkannt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VpakStreamManifest build(Path projectDir, Path outputDir, String cdnBaseUrl, List<List<String>> episodeScripts)` | Baut die Chunk-Dateien und das Manifest `game.vpak.stream.json`. | `projectDir`: Projektwurzel<br>`outputDir`: Zielverzeichnis<br>`cdnBaseUrl`: Basis-URL, unter der die `.vpak`-Dateien liegen werden<br>`episodeScripts`: je Episode die projektrelativen Skripte; alle übrigen Skripte gehören zum Bootstrap | geschriebenes Manifest | `IOException`: bei Lese- oder Schreibfehlern |

## `VpakV3Archive`

```text
final class VpakV3Archive implements VfsSource, AutoCloseable
```

Lesezugriff auf `.vpak`-Container im Format v3 (`#2824`); Format siehe `VpakV3Writer`. Einträge werden nie komplett dekomprimiert, um einen Ausschnitt zu lesen: `openSeekable(String)` liefert einen `VpakSeekableChannel`, der über die Seek-Table nur die betroffenen Frames liest. Archive im Format v1/v2 liest weiterhin `VpakArchiver`; `isV3(Path)` unterscheidet die Formate.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VpakV3Archive open(Path file)` | Öffnet ein v3-Archiv mit den Referenz-Codecs (`ZstdFrameCodec`, `DeflateFrameCodec`). | `file`: Archivdatei | geöffnetes Archiv | `IOException`: wenn Kopf oder Inhaltsverzeichnis ungültig sind |
| `static VpakV3Archive open(Path file, List<VpakFrameCodec> extraCodecs)` | Öffnet ein v3-Archiv; zusätzliche Codecs ersetzen Referenz-Codecs gleicher Kennung (z. B. nativer Zstd). | `file`: Archivdatei<br>`extraCodecs`: zusätzliche oder ersetzende Codecs | geöffnetes Archiv | `IOException`: wenn Kopf oder Inhaltsverzeichnis ungültig sind |
| `static VpakV3Archive openVerified(Path file, PackageSignatureVerifier verifier)` | Prüft die abgetrennte Ed25519-Signatur (`<archiv>.sig`) und öffnet das Archiv erst danach (`#3225`). | `file`: Archivdatei<br>`verifier`: Signaturprüfer | geöffnetes Archiv | `IOException`: wenn Kopf oder Inhaltsverzeichnis ungültig sind<br>`SecurityException`: wenn die Signatur fehlt oder das Archiv manipuliert ist |
| `static boolean isV3(Path file)` | Prüft, ob eine Datei ein `.vpak` im Format v3 ist. | `file`: Datei | `true` bei Magic `VPAK` und Version 3 | `IOException`: wenn die Datei nicht gelesen werden kann |
| `List<VpakV3Writer.EntryInfo> entries()` | Liefert alle Einträge in Archivreihenfolge. | – | unveränderliche Liste | – |
| `VpakSeekableChannel openSeekable(String path)` | Öffnet einen Eintrag für wahlfreien Zugriff. | `path`: Archivpfad | Kanal über den Klartext des Eintrags (lädt nur die Seek-Table) | `IOException`: wenn der Eintrag fehlt, der Codec unbekannt oder die Seek-Table beschädigt ist |
| `String describe()` | – | – | – | – |
| `boolean exists(String path)` | – | `path` | – | – |
| `byte[] read(String path)` | – | `path` | – | `IOException` |
| `List<String> list(String directory)` | – | `directory` | – | – |
| `void close()` | – | – | – | `IOException` |

## `VpakV3Writer`

```text
final class VpakV3Writer implements AutoCloseable
```

Schreibt `.vpak`-Container im Format v3 mit Seekable-Frame-Einträgen (`#2824`). Layout (Big Endian außer den Zstd-Strukturen): Kopf (20 B) "VPAK" · u32 version = 3 · u32 entryCount · u64 tocOffset Einträge je Eintrag: unabhängige Frames (je `frameSize` Bytes Klartext) + Seek-Table als Zstd-Skippable-Frame (Magic 0x184D2A5E) im Zstd-Seekable-Format: \[u32 LE compressedSize · u32 LE decompressedSize · u32 LE XXH64-Low32\]\* · u32 LE frameCount · u8 descriptor (Bit 7 = Checksummen) · u32 LE 0x8F92EAB1 TOC je Eintrag: u16 Pfadlänge · UTF-8-Pfad · u8 codecId · u32 frameSize · u64 uncompressedSize · u64 dataOffset · u64 storedSize (inkl. Seek-Table) Mit `ZstdFrameCodec` ist jeder Eintrag ein gültiger Zstd-Seekable-Stream. Einträge werden gestreamt geschrieben, sind also nicht durch den Heap begrenzt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FORMAT_VERSION` | `int` | `3` | Formatversion des Containers. |
| `DEFAULT_FRAME_SIZE` | `int` | `131072` | Standard-Framegröße (= maximale Zstd-Blockgröße). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VpakV3Writer(Path output, VpakFrameCodec codec, int frameSize)` | Öffnet eine neue Archivdatei (wird überschrieben). | `output`: Zieldatei<br>`codec`: Frame-Codec<br>`frameSize`: Klartext-Bytes je Frame (4 KiB .. 16 MiB) | `IOException`: wenn die Datei nicht angelegt werden kann |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VpakV3Writer.EntryInfo addEntry(String path, byte[] data)` | Fügt einen Eintrag aus einem Byte-Array hinzu. | `path`: Archivpfad<br>`data`: Inhalt | Metadaten | `IOException`: bei Schreibfehlern |
| `VpakV3Writer.EntryInfo addEntry(String path, InputStream source)` | Fügt einen Eintrag gestreamt hinzu. | `path`: Archivpfad<br>`source`: Quelle (wird bis zum Ende gelesen, nicht geschlossen) | Metadaten | `IOException`: bei Lese- oder Schreibfehlern |
| `List<VpakV3Writer.EntryInfo> entries()` | Liefert die bisher geschriebenen Einträge. | – | unveränderliche Liste | – |
| `void close()` | Schreibt Inhaltsverzeichnis und Kopf und schließt die Datei. | – | – | `IOException`: bei Schreibfehlern |

## `VpakV3Writer.EntryInfo`

```text
static final record VpakV3Writer.EntryInfo
```

Metadaten eines geschriebenen Eintrags.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `path` | `String` | Archivpfad |
| `codecId` | `int` | Codec-Kennung |
| `frameSize` | `int` | Klartext-Bytes je Frame (letzter Frame ggf. kürzer) |
| `uncompressedSize` | `long` | Klartextgröße |
| `dataOffset` | `long` | Dateiposition des ersten Frames |
| `storedSize` | `long` | gespeicherte Größe inklusive Seek-Table |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EntryInfo(String path, int codecId, int frameSize, long uncompressedSize, long dataOffset, long storedSize)` | – | `path`<br>`codecId`<br>`frameSize`<br>`uncompressedSize`<br>`dataOffset`<br>`storedSize` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String path()` | – | – | – | – |
| `int codecId()` | – | – | – | – |
| `int frameSize()` | – | – | – | – |
| `long uncompressedSize()` | – | – | – | – |
| `long dataOffset()` | – | – | – | – |
| `long storedSize()` | – | – | – | – |

## `VpakVfsSource`

```text
final class VpakVfsSource implements VfsSource, AutoCloseable
```

Schreibgeschützte `VfsSource` auf einem `.vpak`-Archiv (`#5424`). Liest Einträge CRC32-verifiziert über `VpakArchiver.VpakArchive`, ohne das Archiv zu entpacken.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VpakVfsSource(Path archivePath)` | Öffnet ein unverschlüsseltes Archiv. | `archivePath`: Pfad der `.vpak`-Datei | `IOException`: wenn das Archiv nicht gelesen werden kann |
| `VpakVfsSource(Path archivePath, String decryptionKey)` | Öffnet ein (optional verschlüsseltes) Archiv. | `archivePath`: Pfad der `.vpak`-Datei<br>`decryptionKey`: Passphrase für Format v2 oder `null` | `IOException`: wenn das Archiv nicht gelesen werden kann |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VpakVfsSource openVerified(Path archivePath, String decryptionKey, PackageSignatureVerifier verifier)` | Prüft die abgetrennte Ed25519-Signatur (`<archiv>.sig`) und mountet das Archiv erst danach (`#3225`). Bei manipuliertem Kopf oder Inhalt wird nichts gelesen oder extrahiert. | `archivePath`: Pfad der `.vpak`-Datei<br>`decryptionKey`: Passphrase für Format v2 oder `null`<br>`verifier`: Signaturprüfer | gemountete Quelle | `IOException`: wenn das Archiv nicht gelesen werden kann<br>`SecurityException`: wenn die Signatur fehlt oder das Archiv manipuliert ist |
| `String describe()` | – | – | – | – |
| `boolean exists(String path)` | – | `path` | – | – |
| `byte[] read(String path)` | – | `path` | – | `IOException` |
| `List<String> list(String directory)` | – | `directory` | – | – |
| `void close()` | – | – | – | `IOException` |

## `VpatchTransaction`

```text
final class VpatchTransaction
```

Atomares In-Place-Anwenden mehrerer `.vpatch`-Dateien mit Write-Ahead-Journal (`#2830`). Ablauf: Journal `{@value #JOURNAL}` mit allen Zielnamen schreiben (fsync), je Ziel das Original als `<name>``{@value #BACKUP_SUFFIX}` sichern (Hardlink, sonst Kopie mit atomarem Rename), dann jedes Ziel über `VpakDeltaPatcher` neu bauen und atomar ersetzen. Erst die Zeile `COMMIT` macht die Transaktion gültig. `recover(Path)` stellt ohne `COMMIT` alle Originale wieder her; der Spielstart (`StandaloneMain`) ruft es auf. Zielnamen sind reine Dateinamen im Verzeichnis (kein Pfad-Traversal). Nicht für gleichzeitige Aufrufe auf demselben Verzeichnis gedacht.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `JOURNAL` | `String` | `".vpatch.journal"` | Dateiname des Journals. |
| `BACKUP_SUFFIX` | `String` | `".vpatch-bak"` | Endung der Sicherungskopien. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void apply(Path directory, Map<String, Path> patches)` | Wendet alle Patches als eine Transaktion an. | `directory`: Installationsverzeichnis<br>`patches`: Zieldateiname → Patch-Datei (Reihenfolge = Anwendungsreihenfolge) | – | `IOException`: bei jedem Fehler; die Originale sind dann wiederhergestellt |
| `static boolean recover(Path directory)` | Schließt eine unterbrochene Transaktion ab: ohne `COMMIT` Rollback, sonst Aufräumen. | `directory`: Installationsverzeichnis | `true`, wenn ein Rollback durchgeführt wurde | `IOException`: wenn das Journal ungültig ist oder die Wiederherstellung scheitert |

## `VramTreemap`

```text
final class VramTreemap extends UiNode
```

Flächenproportionale Darstellung des Texturspeichers; ein Klick selektiert das Asset im Browser und bietet das Verkleinern an (`#1285`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VramTreemap(AssetBrowserView browser, Consumer<String> downscale)` | Erzeugt die Treemap. | `browser`: Asset-Browser für die Selektion<br>`downscale`: Aktion, z. B. `AssetBatchProcessor.Operation#HALVE` auf dem Pfad | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void show(List<VramTreemap.Entry> textures)` | Zeigt die Texturen. | `textures`: Einträge | – | – |
| `List<VramTreemap.Block> blocks()` | Platzierte Blöcke. | – | Blöcke | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |

## `VramTreemap.Block`

```text
static final record VramTreemap.Block
```

Ein platzierter Block.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `entry` | `VramTreemap.Entry` | Textur |
| `area` | `Rect2f` | Rechteck |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Block(VramTreemap.Entry entry, Rect2f area)` | – | `entry`<br>`area` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VramTreemap.Entry entry()` | – | – | – | – |
| `Rect2f area()` | – | – | – | – |

## `VramTreemap.Entry`

```text
static final record VramTreemap.Entry
```

Eine Textur.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `asset` | `String` | Asset-Pfad |
| `bytes` | `long` | belegter GPU-Speicher |
| `format` | `String` | Pixelformat |
| `mipmapped` | `boolean` | mit Mipmaps |
| `lastUsedNanos` | `long` | letzte Verwendung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(String asset, long bytes, String format, boolean mipmapped, long lastUsedNanos)` | – | `asset`<br>`bytes`<br>`format`<br>`mipmapped`<br>`lastUsedNanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VramTreemap.Entry of(Texture texture)` | Aus einer geladenen Textur. | `texture`: Textur; ihr Name ist der Asset-Pfad | Eintrag | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String asset()` | – | – | – | – |
| `long bytes()` | – | – | – | – |
| `String format()` | – | – | – | – |
| `boolean mipmapped()` | – | – | – | – |
| `long lastUsedNanos()` | – | – | – | – |

## `VSCodeLaunchConfigGenerator`

```text
final class VSCodeLaunchConfigGenerator
```

Erzeugt die VS-Code-Debug-Konfiguration `.vscode/launch.json` für ein KAGAYAKI-Projekt (#5292). Die erste Konfiguration ist „Spiel starten“ mit Debugger; VS Code startet sie bei „F5“ ohne weitere Auswahl. Zusätzlich gibt es „Start ab Label“ (über das Eingabefeld `startLabel`, Engine-Argument `--start-label`) und „An laufendes Studio anhängen“ (JDWP-Port `{@value #DEBUG_PORT}`). Der Attach-Eintrag setzt voraus, dass das Studio mit `-agentlib:jdwp` auf diesem Port gestartet wurde; die Engine tut das nicht selbst.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LAUNCH_FILE` | `String` | `".vscode/launch.json"` | Relativer Pfad der erzeugten Datei im Projektverzeichnis. |
| `MAIN_CLASS` | `String` | `"de.swfdtf.Main"` | Einstiegsklasse der Engine (Studio und Standalone). |
| `DEBUG_PORT` | `int` | `5005` | JDWP-Port für „An laufendes Studio anhängen“. |
| `START_LABEL_INPUT` | `String` | `"startLabel"` | Name des Eingabefelds für das Startlabel. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static JsonObject create()` | Baut das Launch-Dokument mit allen Konfigurationen. | – | JSON-Objekt mit `version`, `configurations` und `inputs` | – |
| `static String toJson()` | Liefert das Launch-Dokument als eingerückten JSON-Text. | – | JSON-Text für `LAUNCH_FILE` | – |
| `static Path write(Path projectDir)` | Schreibt `LAUNCH_FILE` in das Projektverzeichnis und legt das Verzeichnis `.vscode` an. | `projectDir`: Wurzel des KAGAYAKI-Projekts | Pfad der geschriebenen Datei | `IOException`: wenn das Schreiben fehlschlägt |

## `VulkanBackendPipelineFactory`

```text
final class VulkanBackendPipelineFactory implements ShaderHotReloader.PipelineFactory<Long>
```

Pipeline-Fabrik des `ShaderHotReloader` für den `PipelineBackend`-SPI (`#4650`): übersetzt die GLSL-Stufen mit dem `ShaderTranspiler` nach Vulkan-GLSL, validiert sie und lässt das Backend je Quelltext-Hash eine Pipeline erzeugen. Ohne echtes Vulkan im Build (kein `lwjgl-vulkan`) läuft sie nur gegen headless Backends wie `SimulatedPipelineCompiler`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VulkanBackendPipelineFactory(PipelineBackend backend)` | Erzeugt die Fabrik. | `backend`: Backend, das `createPipeline`/`destroyPipeline` ausführt | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Long create(ShaderHotReloader.Program program)` | – | `program` | – | `ShaderHotReloader.ShaderCompileException` |
| `void destroy(Long pipeline)` | – | `pipeline` | – | – |

## `WasmSizeProfiler`

```text
final class WasmSizeProfiler
```

WASM-Größenprofiler (`#5546`): ordnet die Funktionsgrößen der Code-Sektion über die Name-Sektion (`paket.Klasse::methode`) Klassen und Paketen zu und zeigt die größten Beiträge als Treemap. Zugeordnet wird nur Code; Daten, Typen und Namen stehen als Sektionen im Bericht.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `RUNTIME` | `String` | `"(Laufzeit)"` | Sammelname für Funktionen ohne Java-Klasse (TeaVM-Hilfsfunktionen). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static WasmSizeProfiler.Report analyze(byte[] wasm)` | Zerlegt ein Modul. | `wasm`: Modul | Bericht | `IllegalArgumentException`: wenn es kein WASM-Modul ist oder die Funktionsnamen fehlen |
| `static void main(String[] args)` | Kommandozeile: `<modul.wasm> <bericht.html>`. | `args`: Modul und Zieldatei | – | `IOException`: bei Dateifehlern |

## `WasmSizeProfiler.Entry`

```text
static final record WasmSizeProfiler.Entry
```

Beitrag einer Klasse oder eines Pakets.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `bytes` | `long` | Codebytes |
| `share` | `double` | Anteil an allen Codebytes in Prozent |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(String name, long bytes, double share)` | – | `name`<br>`bytes`<br>`share` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `long bytes()` | – | – | – | – |
| `double share()` | – | – | – | – |

## `WasmSizeProfiler.Report`

```text
static final record WasmSizeProfiler.Report
```

Ergebnis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `totalBytes` | `long` | Größe des Moduls |
| `codeBytes` | `long` | Summe aller Funktionsrümpfe |
| `classes` | `List<WasmSizeProfiler.Entry>` | Klassen, größte zuerst |
| `packages` | `List<WasmSizeProfiler.Entry>` | Pakete, größte zuerst |
| `sections` | `Map<String, Long>` | Bytes je Sektion |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(long totalBytes, long codeBytes, List<WasmSizeProfiler.Entry> classes, List<WasmSizeProfiler.Entry> packages, Map<String, Long> sections)` | – | `totalBytes`<br>`codeBytes`<br>`classes`<br>`packages`<br>`sections` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<WasmSizeProfiler.Entry> largestClasses(int count)` | Die größten Klassen. | `count`: Anzahl | höchstens `count` Einträge ohne `WasmSizeProfiler#RUNTIME` | – |
| `String toHtml()` | Selbstständige HTML-Seite mit Treemap der Pakete samt Klassen und den zehn größten Klassen. | – | HTML | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long totalBytes()` | – | – | – | – |
| `long codeBytes()` | – | – | – | – |
| `List<WasmSizeProfiler.Entry> classes()` | – | – | – | – |
| `List<WasmSizeProfiler.Entry> packages()` | – | – | – | – |
| `Map<String, Long> sections()` | – | – | – | – |

## `WavLoopPointFinder`

```text
final class WavLoopPointFinder
```

Schlägt knackfreie Schleifenpunkte für unkomprimierte 16-Bit-PCM-WAV-Dateien vor (`#1382`). Die Suche verwendet nur steigende Nulldurchgänge als Kandidaten, damit Anfang und Ende der Schleife in dieselbe Schwingungsrichtung zeigen. Gewählt wird das Paar mit der kleinsten Sprungdifferenz `|x[loopEnd - 1] - x[loopStart]|`, normiert auf den Bereich -1..1.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_JUMP` | `double` | `0.01` | Größte zulässige Sprungdifferenz am Schleifenübergang (normierte Amplitude). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] readMonoSamples(byte[] wav)` | Liest eine unkomprimierte 16-Bit-PCM-WAV-Datei und mischt alle Kanäle zu Mono. | `wav`: Dateiinhalt | Samples normiert auf -1..1 | `IOException`: wenn der Container kein gültiges 16-Bit-PCM-WAV ist |
| `static WavLoopPointFinder.LoopSuggestion suggest(double[] samples, int minLength)` | Sucht den Schleifenpunkt-Vorschlag mit der kleinsten Sprungdifferenz. | `samples`: Mono-Samples normiert auf -1..1<br>`minLength`: kleinste zulässige Schleifenlänge in Samples | Vorschlag mit Sprungdifferenz | `IllegalArgumentException`: wenn keine Kandidatenpaare existieren |

## `WavLoopPointFinder.LoopSuggestion`

```text
static final record WavLoopPointFinder.LoopSuggestion
```

Vorschlag für Schleifen-Offsets in Samples.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `loopStart` | `int` | erster Sample-Index der Schleife |
| `loopEnd` | `int` | Sample-Index hinter dem letzten gespielten Sample (exklusiv) |
| `jump` | `double` | Sprungdifferenz am Übergang, normiert auf -1..1 |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LoopSuggestion(int loopStart, int loopEnd, double jump)` | – | `loopStart`<br>`loopEnd`<br>`jump` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int loopStart()` | – | – | – | – |
| `int loopEnd()` | – | – | – | – |
| `double jump()` | – | – | – | – |

## `WebManifestGenerator`

```text
final class WebManifestGenerator
```

Erzeugt `manifest.webmanifest` samt Icons aus den Projekteinstellungen (`#5467`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FILE_NAME` | `String` | `"manifest.webmanifest"` | Dateiname des Manifests. |
| `APPLE_ICON` | `String` | `"apple-touch-icon.png"` | Dateiname des Apple-Touch-Icons (iOS nutzt kein Manifest-Icon). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String themeColor(ProjectDescriptor descriptor)` | Theme-Farbe aus der Akzentfarbe oder `DEFAULT_COLOR`. | `descriptor`: Projekteinstellungen | `#rrggbb` | – |
| `static Path generate(ProjectDescriptor descriptor, Path projectRoot, Path outputDir)` | Schreibt Manifest und Icons (192 und 512 px, Maskable) sowie `{@value #APPLE_ICON}`. Ohne `iconPath` entsteht ein einfarbiges Icon in der Akzentfarbe. | `descriptor`: Projekteinstellungen<br>`projectRoot`: Projektwurzel für den Icon-Pfad<br>`outputDir`: Zielverzeichnis des Web-Builds | Manifestdatei | `IOException`: wenn das Icon fehlt, kein unterstütztes PNG ist oder nicht geschrieben werden kann |

## `WebPreviewServer`

```text
final class WebPreviewServer implements AutoCloseable
```

Lokaler Web-Vorschauserver (`#5490`) mit Cross-Origin-Isolation-Headern. Liefert ein Verzeichnis nur auf `127.0.0.1` aus und setzt bei jeder Antwort `Cross-Origin-Opener-Policy: same-origin` und `Cross-Origin-Embedder-Policy: require-corp`. Damit kann der Browser `crossOriginIsolated` setzen und `SharedArrayBuffer` sowie Threads freigeben. Pfade außerhalb des Wurzelverzeichnisses werden mit 403 abgewiesen. Ein einzelner `Range: bytes=a-b`-Bereich wird mit `206` und `Content-Range` beantwortet und streamend gelesen, damit der Browser Teile großer `.vpak`-Archive gezielt lädt (`#5439`). Ob ein echter Web-Build im Browser `crossOriginIsolated === true` meldet, prüft dieser Server nicht; das verlangt einen Browserlauf.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `HEADER_OPENER_POLICY` | `String` | `"Cross-Origin-Opener-Policy"` | Header für Cross-Origin-Opener-Policy. |
| `HEADER_EMBEDDER_POLICY` | `String` | `"Cross-Origin-Embedder-Policy"` | Header für Cross-Origin-Embedder-Policy. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static WebPreviewServer start(Path root, int port)` | Startet den Server auf `127.0.0.1`. | `root`: Verzeichnis mit dem Web-Build<br>`port`: Port; `0` wählt einen freien Port | laufender Server; mit `close()` beenden | `IOException`: wenn der Port nicht gebunden werden kann |
| `int port()` | Liefert den tatsächlich gebundenen Port. | – | Port | – |
| `void close()` | Beendet den Server sofort. | – | – | – |

## `WidgetBudgetPolicy`

```text
final class WidgetBudgetPolicy
```

Erlaubte Textausdehnung je Widget-Art gegenüber dem Quelltext (`#2736`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<QaFinding> check(String widget, String source, String target)` | Prüft die Ausdehnung gegen das Widget-Budget. | `widget`: Widget-Art, z. B. `TabButton`; unbekannte bekommen 35 %<br>`source`: Quelltext<br>`target`: Übersetzung | höchstens ein Befund `WIDGET_BUDGET_EXCEEDED` | – |

## `WorldEditCommandStack`

```text
final class WorldEditCommandStack
```

Transaktionaler Undo/Redo-Stack des World-Editors (`#3827`). Eine Transaktion (z. B. ein Pinselstrich) bündelt beliebig viele `WorldEditDelta`s, die der Aufrufer bereits auf die Szene angewandt hat. Undo macht die Deltas in umgekehrter Reihenfolge rückgängig, Redo wendet sie in Originalreihenfolge erneut an. Die History ist über ihren Byte-Bedarf begrenzt (Standard 64 MB); bei Überschreitung fallen die ältesten Transaktionen weg.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_MAX_HISTORY_BYTES` | `long` | `67108864` | Standardobergrenze der History: 64 MB. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WorldEditCommandStack(WorldEditorScene scene)` | Erzeugt einen Stack mit `DEFAULT_MAX_HISTORY_BYTES`. | `scene`: Szene | – |
| `WorldEditCommandStack(WorldEditorScene scene, long maxHistoryBytes)` | Erzeugt einen Stack. | `scene`: Szene<br>`maxHistoryBytes`: Obergrenze der History (`> 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `WorldEditorScene scene()` | Szene des Stacks. | – | Szene | – |
| `void begin(String label)` | Öffnet eine Transaktion. | `label`: Beschreibung (z. B. „Tile-Pinsel“) | – | `IllegalStateException`: wenn bereits eine offen ist |
| `boolean isOpen()` | Ob eine Transaktion offen ist. | – | `true`, wenn offen | – |
| `void record(WorldEditDelta delta)` | Nimmt ein bereits angewandtes Delta in die offene Transaktion auf. | `delta`: Delta | – | `IllegalStateException`: ohne offene Transaktion |
| `boolean commit()` | Schließt die offene Transaktion ab; leere Transaktionen werden verworfen. Leert die Redo-History. | – | `true`, wenn eine nicht leere Transaktion gespeichert wurde | – |
| `void rollback()` | Verwirft die offene Transaktion und macht ihre Deltas in umgekehrter Reihenfolge rückgängig. | – | – | – |
| `boolean undo()` | Macht die letzte Transaktion rückgängig. | – | `false`, wenn nichts rückgängig zu machen ist | – |
| `boolean redo()` | Wiederholt die zuletzt rückgängig gemachte Transaktion. | – | `false`, wenn nichts zu wiederholen ist | – |
| `int undoSize()` | Anzahl rückgängig machbarer Transaktionen. | – | Anzahl | – |
| `int redoSize()` | Anzahl wiederholbarer Transaktionen. | – | Anzahl | – |
| `Optional<String> nextUndoLabel()` | Beschreibung der nächsten Undo-Transaktion. | – | Beschreibung, falls vorhanden | – |
| `long historyBytes()` | Geschätzter Heap-Bedarf der gesamten History (Undo und Redo). | – | Bytes | – |
| `long maxHistoryBytes()` | Obergrenze der History. | – | Bytes | – |

## `WorldEditDelta`

```text
sealed interface WorldEditDelta
```

Minimale, umkehrbare Änderung an einer `WorldEditorScene` (`#3827`). Gespeichert wird nur der betroffene Ausschnitt: eine Tile-Region, ein Heightmap-Rechteck oder der Vorher-/Nachher-Zustand einer Entity.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void apply(WorldEditorScene scene)` | Wendet den Nachher-Zustand an. | `scene`: Szene | – | – |
| `void revert(WorldEditorScene scene)` | Stellt den Vorher-Zustand wieder her. | `scene`: Szene | – | – |
| `long historyBytes()` | Geschätzter Heap-Bedarf dieses Deltas in der History. | – | Bytes | – |

## `WorldEditDelta.EntityChange`

```text
static final record WorldEditDelta.EntityChange implements WorldEditDelta
```

Vorher-/Nachher-Zustand einer Entity (`null` = existiert nicht; Anlegen bzw. Löschen).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `long` | Entity-ID |
| `before` | `WorldEditorScene.EditorEntity` | Zustand vorher oder `null` |
| `after` | `WorldEditorScene.EditorEntity` | Zustand nachher oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EntityChange(long id, WorldEditorScene.EditorEntity before, WorldEditorScene.EditorEntity after)` | Prüft die Konsistenz. | `id`: ID<br>`before`: vorher<br>`after`: nachher | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void apply(WorldEditorScene scene)` | – | `scene` | – | – |
| `void revert(WorldEditorScene scene)` | – | `scene` | – | – |
| `long historyBytes()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long id()` | – | – | – | – |
| `WorldEditorScene.EditorEntity before()` | – | – | – | – |
| `WorldEditorScene.EditorEntity after()` | – | – | – | – |

## `WorldEditDelta.HeightRect`

```text
static final record WorldEditDelta.HeightRect implements WorldEditDelta
```

Rechteck der Höhenkarte (zeilenweise Vorher-/Nachher-Höhen).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `int` | Start-Sample X |
| `z` | `int` | Start-Sample Z |
| `w` | `int` | Breite in Samples |
| `h` | `int` | Höhe in Samples |
| `before` | `float[]` | Höhen vorher |
| `after` | `float[]` | Höhen nachher |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HeightRect(int x, int z, int w, int h, float[] before, float[] after)` | Prüft die Puffergrößen. | `x`: Start X<br>`z`: Start Z<br>`w`: Breite<br>`h`: Höhe<br>`before`: vorher<br>`after`: nachher | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void apply(WorldEditorScene scene)` | – | `scene` | – | – |
| `void revert(WorldEditorScene scene)` | – | `scene` | – | – |
| `long historyBytes()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int x()` | – | – | – | – |
| `int z()` | – | – | – | – |
| `int w()` | – | – | – | – |
| `int h()` | – | – | – | – |
| `float[] before()` | – | – | – | – |
| `float[] after()` | – | – | – | – |

## `WorldEditDelta.TileRegion`

```text
static final record WorldEditDelta.TileRegion implements WorldEditDelta
```

Rechteckiger Tile-Ausschnitt einer Ebene (zeilenweise Vorher-/Nachher-IDs und -Flags).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `layer` | `int` | Ebenenindex |
| `x` | `int` | Start X |
| `y` | `int` | Start Y |
| `w` | `int` | Breite |
| `h` | `int` | Höhe |
| `beforeIds` | `short[]` | IDs vorher |
| `beforeFlags` | `byte[]` | Flags vorher |
| `afterIds` | `short[]` | IDs nachher |
| `afterFlags` | `byte[]` | Flags nachher |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TileRegion(int layer, int x, int y, int w, int h, short[] beforeIds, byte[] beforeFlags, short[] afterIds, byte[] afterFlags)` | Prüft die Puffergrößen. | `layer`: Ebenenindex<br>`x`: Start X<br>`y`: Start Y<br>`w`: Breite<br>`h`: Höhe<br>`beforeIds`: IDs vorher<br>`beforeFlags`: Flags vorher<br>`afterIds`: IDs nachher<br>`afterFlags`: Flags nachher | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void apply(WorldEditorScene scene)` | – | `scene` | – | – |
| `void revert(WorldEditorScene scene)` | – | `scene` | – | – |
| `long historyBytes()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int layer()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int w()` | – | – | – | – |
| `int h()` | – | – | – | – |
| `short[] beforeIds()` | – | – | – | – |
| `byte[] beforeFlags()` | – | – | – | – |
| `short[] afterIds()` | – | – | – | – |
| `byte[] afterFlags()` | – | – | – | – |

## `WorldEditorScene`

```text
final class WorldEditorScene
```

Bearbeitungsdokument des World-Editors (`#3827`): 2D-Tilemap (`TileLayerStack`), Terrain-Höhenkarte (`TerrainHeightmap`) und platzierte Entities. Änderungen sollen über `WorldEditDelta`s in einem `WorldEditCommandStack` laufen, damit sie rückgängig gemacht werden können.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WorldEditorScene(TileLayerStack tiles, TerrainHeightmap heightmap)` | Erzeugt eine Szene. | `tiles`: Tilemap<br>`heightmap`: Höhenkarte | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TileLayerStack tiles()` | Tilemap. | – | Ebenenstapel | – |
| `TerrainHeightmap heightmap()` | Höhenkarte. | – | Höhenkarte | – |
| `WorldEditorScene.EditorEntity entity(long id)` | Entity über ihre ID. | `id`: ID | Entity oder `null` | – |
| `Collection<WorldEditorScene.EditorEntity> entities()` | Alle Entities in ID-Reihenfolge. | – | unveränderliche Sicht | – |
| `long allocateEntityId()` | Reserviert die nächste freie Entity-ID. | – | neue ID | – |
| `void putEntity(WorldEditorScene.EditorEntity entity)` | Setzt oder ersetzt eine Entity direkt (ohne History). | `entity`: Entity | – | – |
| `WorldEditorScene.EditorEntity removeEntity(long id)` | Entfernt eine Entity direkt (ohne History). | `id`: ID | entfernte Entity oder `null` | – |
| `long contentHash()` | Inhalts-Hash über Tilemap, Höhenkarte und Entities (Bitmuster aller Werte). | – | Hash | – |

## `WorldEditorScene.EditorEntity`

```text
static final record WorldEditorScene.EditorEntity
```

Platzierte Entity (unveränderlich; Änderungen ersetzen den Eintrag).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `long` | stabile ID |
| `name` | `String` | Name/Prefab |
| `x` | `double` | Welt X |
| `y` | `double` | Welt Y |
| `z` | `double` | Welt Z |
| `yaw` | `float` | Drehung um Y in Grad |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EditorEntity(long id, String name, double x, double y, double z, float yaw)` | Prüft den Namen. | `id`: ID<br>`name`: Name<br>`x`: X<br>`y`: Y<br>`z`: Z<br>`yaw`: Drehung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long id()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double z()` | – | – | – | – |
| `float yaw()` | – | – | – | – |

## `WorldEditorViewport`

```text
final class WorldEditorViewport
```

Headless Logik des Studio-World-Editor-Viewports (`#3827`): Draufsicht-Kamera (Verschieben, Zoom um den Mauszeiger, Bildschirm↔Welt), Tile-Pinsel und Radierer für 2D-Tilemaps, Terrain-Sculpt-Pinsel für die Höhenkarte sowie Platzieren, Verschieben und Löschen von Entities. Jede Operation erzeugt nur Deltas des tatsächlich betroffenen Ausschnitts im `WorldEditCommandStack`; mehrere Tupfer zwischen `beginStroke(String)` und `endStroke()` bilden eine Transaktion. Ein Tile ist eine Welteinheit groß; Bildschirm-Y wächst nach unten und entspricht Welt-Z.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WorldEditorViewport(WorldEditCommandStack history, int widthPx, int heightPx)` | Erzeugt einen Viewport. | `history`: Command-Stack (bestimmt die Szene)<br>`widthPx`: Breite in Pixeln<br>`heightPx`: Höhe in Pixeln | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setCamera(double worldCenterX, double worldCenterZ, double pixelsPerUnit)` | Setzt die Kamera. | `worldCenterX`: Welt-X in der Bildmitte<br>`worldCenterZ`: Welt-Z in der Bildmitte<br>`pixelsPerUnit`: Zoom (`> 0`) | – | – |
| `void pan(double dxPx, double dyPx)` | Verschiebt die Ansicht um Pixel (Ziehen mit der mittleren Maustaste). | `dxPx`: Pixel X<br>`dyPx`: Pixel Y | – | – |
| `void zoomAt(double sx, double sy, double factor)` | Zoomt so, dass der Weltpunkt unter dem Mauszeiger fest bleibt. | `sx`: Bildschirm X<br>`sy`: Bildschirm Y<br>`factor`: Zoomfaktor (`> 0`) | – | – |
| `double worldX(double sx)` | Welt-X unter einer Bildschirmposition. | `sx`: Bildschirm X | Welt X | – |
| `double worldZ(double sy)` | Welt-Z unter einer Bildschirmposition. | `sy`: Bildschirm Y | Welt Z | – |
| `double screenX(double wx)` | Bildschirm-X einer Weltposition. | `wx`: Welt X | Bildschirm X | – |
| `double screenY(double wz)` | Bildschirm-Y einer Weltposition. | `wz`: Welt Z | Bildschirm Y | – |
| `double pixelsPerUnit()` | Aktueller Zoom. | – | Pixel pro Welteinheit | – |
| `void beginStroke(String label)` | Beginnt einen Pinselstrich (alle folgenden Operationen bis `endStroke()` sind eine Transaktion). | `label`: Beschreibung | – | – |
| `boolean endStroke()` | Beendet den Pinselstrich. | – | `true`, wenn etwas geändert wurde | – |
| `void cancelStroke()` | Bricht den Pinselstrich ab und macht alle seine Änderungen rückgängig. | – | – | – |
| `int paintTiles(int layerIndex, double sx, double sy, int radiusTiles, int tileId, int tileFlags)` | Malt einen kreisförmigen Tile-Tupfer (ID `0` radiert). | `layerIndex`: Ebene<br>`sx`: Bildschirm X<br>`sy`: Bildschirm Y<br>`radiusTiles`: Radius in Tiles (`>= 0`)<br>`tileId`: Tile-ID<br>`tileFlags`: Transformationsflags | Anzahl geänderter Tiles | – |
| `int sculpt(double sx, double sy, double radiusUnits, float amount)` | Hebt oder senkt das Terrain kreisförmig mit linearem Abfall zum Rand. | `sx`: Bildschirm X<br>`sy`: Bildschirm Y<br>`radiusUnits`: Radius in Welteinheiten (`> 0`)<br>`amount`: Höhenänderung in der Mitte | Anzahl geänderter Samples | – |
| `long placeEntity(double sx, double sy, String name)` | Platziert eine Entity unter dem Mauszeiger (Höhe = Terrainhöhe). | `sx`: Bildschirm X<br>`sy`: Bildschirm Y<br>`name`: Name/Prefab | neue Entity-ID | – |
| `boolean moveEntity(long id, double sx, double sy)` | Verschiebt eine Entity unter den Mauszeiger (Höhe = Terrainhöhe). | `id`: Entity-ID<br>`sx`: Bildschirm X<br>`sy`: Bildschirm Y | `false`, wenn die Entity nicht existiert | – |
| `boolean rotateEntity(long id, float yawDegrees)` | Dreht eine Entity um die Y-Achse. | `id`: Entity-ID<br>`yawDegrees`: neue Drehung | `false`, wenn die Entity nicht existiert | – |
| `boolean deleteEntity(long id)` | Löscht eine Entity. | `id`: Entity-ID | `false`, wenn die Entity nicht existiert | – |

## `Xliff21Bridge`

```text
final class Xliff21Bridge
```

Bidirektionale XLIFF-2.1-Brücke für `.vjava`-Dialoge mit Inline-Tag-Schutz (`#2627`). Export: Jede Dialogzeile (`say`) und jede Menüoption wird eine `<unit>` mit Kontext-`<notes>` (Sprecher, Label, Quelldatei:Zeile), `<originalData>` und einem `<segment state="…">`. VN-Tags werden geschützt: gepaarte Tags (`{color=#f00}…{/color}`, `{b}…{/b}`, verschachtelt) werden zu `<pc dataRefStart dataRefEnd>`, eigenständige Tags (`{w}`, `{w=0.5}`, `{p}`, `{nw}`, `[var]`, ungepaarte Öffner/Schließer) zu `<ph dataRef>`; der Originaltext jedes Tags steht bitgenau in `<data>`. Escapes `[[` und &#123;&#123; bleiben Text. Import: Liest `<source>`/`<target>` inklusive `<ph>`, `<pc>`, `<sc>`/`<ec>` zurück und setzt die Originaldaten wieder ein; unbekannte `dataRef`s werden abgelehnt. `validateTags(Unit)` meldet verlorene, hinzugefügte oder veränderte Tags im Ziel.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NAMESPACE` | `String` | `"urn:oasis:names:tc:xliff:document:2.0"` | XLIFF-2.x-Kern-Namespace. |
| `VERSION` | `String` | `"2.1"` | XLIFF-Version. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Xliff21Bridge()` | Erzeugt die Brücke. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<Xliff21Bridge.Unit> collectUnits(VJavaAst.ProjectAst project)` | Sammelt alle Dialogzeilen und Menüoptionen eines Projekts in Quellreihenfolge (Datei, Zeile). | `project`: Projekt-AST | Einheiten mit Status `SegmentState#INITIAL` | – |
| `static List<String> extractTags(String text)` | Liefert alle geschützten Tags eines `.vjava`-Textes in Reihenfolge (bitgenauer Originaltext). | `text`: Text | Tags wie `{color=#ff0000}`, `{/color}`, `[var]`, `{w}` | – |
| `static List<String> validateTags(Xliff21Bridge.Unit unit)` | Prüft den Tag-Schutz einer Einheit: Das Ziel muss dieselbe Tag-Multimenge wie die Quelle enthalten. | `unit`: Einheit | Verstöße (leer, wenn das Ziel leer ist oder alle Tags erhalten sind) | – |
| `String export(List<Xliff21Bridge.Unit> units, String sourceLanguage, String targetLanguage)` | Serialisiert Einheiten als XLIFF-2.1-Dokument. | `units`: Einheiten<br>`sourceLanguage`: Quellsprache (Engine-Name oder BCP-47, z. B. `deutsch` → `de`)<br>`targetLanguage`: Zielsprache | XML-Dokument | – |
| `String export(List<Xliff21Bridge.Unit> units, String sourceLanguage, String targetLanguage, Map<String, String> images)` | Wie `export(List, String, String)`, mit Kontextbild je Label als `mda:metadata` (`#2732`). | `units`: Einheiten<br>`sourceLanguage`: Ausgangssprache<br>`targetLanguage`: Zielsprache<br>`images`: Label und Bild-URL | XLIFF-Dokument | – |
| `List<Xliff21Bridge.Unit> importXliff(String xml)` | Liest ein XLIFF-2.x-Dokument zurück in Einheiten (Tags werden aus `<originalData>` rekonstruiert). | `xml`: XLIFF-Dokument | Einheiten in Dokumentreihenfolge | `IOException`: bei XML-Fehlern oder unbekannten Inline-Code-Referenzen |
| `String toTranslateStringsBlock(List<Xliff21Bridge.Unit> units, String language)` | Erzeugt einen `translate <sprache> strings:`-Block aus übersetzten Einheiten (leere Ziele werden übersprungen; Duplikate derselben Quelle nur einmal). | `units`: Einheiten<br>`language`: Zielsprache (Engine-Name, z. B. `english`) | `.vjava`-Quelltext | – |

## `Xliff21Bridge.Note`

```text
static final record Xliff21Bridge.Note
```

Kontextnotiz einer Einheit.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `category` | `String` | Kategorie (`speaker`, `label`, `location`, `comment` …) |
| `text` | `String` | Inhalt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Note(String category, String text)` | – | `category`<br>`text` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String category()` | – | – | – | – |
| `String text()` | – | – | – | – |

## `Xliff21Bridge.SegmentState`

```text
static final enum Xliff21Bridge.SegmentState
```

XLIFF-Segmentstatus.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INITIAL` | Unübersetzt. |
| `TRANSLATED` | Übersetzt. |
| `REVIEWED` | Geprüft. |
| `FINAL` | Final. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Xliff21Bridge.SegmentState[] values()` | – | – | – | – |
| `static Xliff21Bridge.SegmentState valueOf(String name)` | – | `name` | – | – |
| `String xmlName()` | Liefert den XLIFF-Attributwert. | – | Attributwert | – |
| `static Xliff21Bridge.SegmentState fromXml(String value)` | Parst einen XLIFF-Attributwert (`null` → `INITIAL`). | `value`: Attributwert | Status | – |

## `Xliff21Bridge.Unit`

```text
static final record Xliff21Bridge.Unit
```

Übersetzungseinheit.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | stabile Einheits-ID |
| `file` | `String` | Quelldatei relativ zum Projekt (Gruppierung in `<file>`) |
| `notes` | `List<Xliff21Bridge.Note>` | Kontextnotizen |
| `source` | `String` | Quelltext im `.vjava`-Format (mit Tags) |
| `target` | `String` | Zieltext im `.vjava`-Format (leer, wenn unübersetzt) |
| `state` | `Xliff21Bridge.SegmentState` | Segmentstatus |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Unit(String id, String file, List<Xliff21Bridge.Note> notes, String source, String target, Xliff21Bridge.SegmentState state)` | Validiert und kopiert die Notizen. | `id`: ID<br>`file`: Datei<br>`notes`: Notizen<br>`source`: Quelltext<br>`target`: Zieltext<br>`state`: Status | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Xliff21Bridge.Unit withTarget(String newTarget, Xliff21Bridge.SegmentState newState)` | Liefert eine Kopie mit neuem Ziel und Status. | `newTarget`: Zieltext<br>`newState`: Status | neue Einheit | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String file()` | – | – | – | – |
| `List<Xliff21Bridge.Note> notes()` | – | – | – | – |
| `String source()` | – | – | – | – |
| `String target()` | – | – | – | – |
| `Xliff21Bridge.SegmentState state()` | – | – | – | – |

## `ZstdAssetDictionaries`

```text
final class ZstdAssetDictionaries
```

Trainierte Zstd-Wörterbücher je Asset-Klasse (`vjava.zdict`, `json.zdict`) für `.vpak` v3 (`#2828`). `pack(Map, Path)` trainiert vor dem Packen je Klasse ein Raw-Content-Wörterbuch in reinem Java (kein `zstd-jni`): für `.vjava` aus den häufigsten Zeilen, für JSON mit `ZstdDictionaryTrainer`. Das Wörterbuch wird Eintrag im Archiv; die Dateien der Klasse werden mit `ZstdBlockCodec` dagegen komprimiert und ihre Literale Huffman-kodiert (`ZstdHuffmanLiterals`), die Frames bleiben `zstd -d -D`-kompatibel. `VpakV3Archive#open(Path)` lädt die Wörterbücher selbst. JSON-Dialoge und UI-Layouts teilen sich `json.zdict`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DICTIONARY_SIZE` | `int` | `32768` | Größe je Wörterbuch in Byte. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Map<ZstdAssetDictionaries.AssetClass, byte[]> train(Map<String, byte[]> files)` | Trainiert je vorkommender Asset-Klasse ein Wörterbuch. | `files`: Archivpfad → Inhalt | Wörterbuch je Klasse | – |
| `static void pack(Map<String, byte[]> files, Path output)` | Trainiert die Wörterbücher und packt alle Dateien in ein `.vpak` v3. | `files`: Archivpfad → Inhalt<br>`output`: Zieldatei | – | `IOException`: bei Schreibfehlern |

## `ZstdAssetDictionaries.AssetClass`

```text
static final enum ZstdAssetDictionaries.AssetClass
```

Asset-Klasse mit eigenem Wörterbuch.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VJAVA` | vJava-Skripte. |
| `JSON` | Dialog-JSONs und UI-Layouts. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ZstdAssetDictionaries.AssetClass[] values()` | – | – | – | – |
| `static ZstdAssetDictionaries.AssetClass valueOf(String name)` | – | `name` | – | – |
| `String dictionaryName()` | Liefert den Eintragsnamen. | – | Name des Wörterbuch-Eintrags im Archiv | – |
| `int codecId()` | Liefert die Codec-Kennung. | – | Codec-Kennung im Inhaltsverzeichnis | – |

## `ZstdFrameCodec`

```text
final class ZstdFrameCodec implements VpakFrameCodec
```

Zstandard-Frame-Codec (RFC 8878) in reinem Java für `.vpak`-v3-Einträge (`#2824`). Abgegrenzte Teilmenge: Der Encoder schreibt spezifikationskonforme Zstd-Frames (Magic `0xFD2FB528`, Single-Segment, Frame-Content-Size, Content-Checksum = XXH64) aus `Raw`- und `RLE`-Blöcken; diese Frames dekodiert jedes Zstd-Werkzeug. Der Decoder liest Frames aus `Raw`-/`RLE`-Blöcken beliebiger Herkunft; entropiekodierte `Compressed`-Blöcke (FSE/Huffman) sind nicht implementiert und erfordern einen nativen Codec, der sich über `VpakFrameCodec` unter `ID` registriert. Für echte Kompression in reinem Java steht `DeflateFrameCodec` bereit.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ID` | `int` | `1` | Codec-Kennung im Inhaltsverzeichnis. |
| `FRAME_MAGIC` | `int` | `-47205080` | Zstd-Frame-Magic (Little Endian). |
| `MAX_BLOCK_SIZE` | `int` | `131072` | Maximale Blockgröße laut Spezifikation. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ZstdFrameCodec()` | Erzeugt den Codec (zustandslos, threadsicher). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int id()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `byte[] encodeFrame(byte[] src, int off, int len)` | – | `src`<br>`off`<br>`len` | – | – |
| `int decodeFrame(byte[] frame, int off, int len, byte[] dst, int dstOff, int expected)` | – | `frame`<br>`off`<br>`len`<br>`dst`<br>`dstOff`<br>`expected` | – | `IOException` |
| `static long xxh64(byte[] data, int off, int len, long seed)` | Berechnet XXH64 (wie von Zstd für Content-Checksum und Seek-Table verwendet). | `data`: Daten<br>`off`: Startindex<br>`len`: Länge<br>`seed`: Seed | 64-Bit-Hash | – |
