# `de.swfdtf.tools`: TokenDiff bis VoiceScriptExporter.VoiceLine

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `TokenDiff`

```text
final class TokenDiff
```

Unterschied zweier Texte auf Wort- und Zeichenebene, farbig ausgezeichnet (`#2755`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<TokenDiff.Part> diff(String before, String after)` | Vergleicht über die längste gemeinsame Teilfolge. | `before`: alter Text<br>`after`: neuer Text | Stücke in Lesereihenfolge | – |
| `static String markup(List<TokenDiff.Part> parts)` | Auszeichnung für die Anzeige: Hinzugefügtes grün, Gelöschtes rot und durchgestrichen. | `parts`: Stücke | Text mit `{color}`-Tags; Klammern des Originals sind maskiert | – |

## `TokenDiff.Kind`

```text
static final enum TokenDiff.Kind
```

Art eines Stücks.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SAME` | In beiden Texten. |
| `ADDED` | Nur im neuen. |
| `REMOVED` | Nur im alten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TokenDiff.Kind[] values()` | – | – | – | – |
| `static TokenDiff.Kind valueOf(String name)` | – | `name` | – | – |

## `TokenDiff.Part`

```text
static final record TokenDiff.Part
```

Ein Stück.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `TokenDiff.Kind` | Art |
| `text` | `String` | Wort, Leerraum oder einzelnes Satzzeichen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Part(TokenDiff.Kind kind, String text)` | – | `kind`<br>`text` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `TokenDiff.Kind kind()` | – | – | – | – |
| `String text()` | – | – | – | – |

## `TopDownRpgStarter`

```text
final class TopDownRpgStarter
```

Erzeugt die Vorlage `TOP_DOWN_RPG` (`#3028`, `#3052`, `#3053`): begehbares Dorf mit Mehr-Ebenen-Tilemap (`assets/maps/*.tmj` plus `@tilemap`-Deklaration), drei NPCs, Quest-Log, Inventar (Anzeige im HUD und Menü per Taste), Portalübergang in ein Dungeon-Gebiet sowie integriertem Rundenkampf (`RpgTurnBattleSystem`) und persistenter Welt-Interaktion (`WorldInteractableMap`). Hintergrundbilder und Kollisionsrechtecke werden aus denselben Kacheldaten erzeugt wie die Kartendateien, da die Laufzeit `@tilemap`-Deklarationen nicht selbst zeichnet.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAP_VILLAGE` | `String` | `"village"` | Kartenkennung des Dorfes. |
| `MAP_DUNGEON` | `String` | `"dungeon"` | Kartenkennung des Gewölbes. |
| `DUNGEON_CHEST_X` | `int` | `16` | Kachel-Spalte der Gewölbe-Schatztruhe. |
| `DUNGEON_CHEST_Y` | `int` | `4` | Kachel-Zeile der Gewölbe-Schatztruhe. |
| `DUNGEON_LEVER_X` | `int` | `6` | Kachel-Spalte des Gewölbe-Hebels. |
| `DUNGEON_LEVER_Y` | `int` | `13` | Kachel-Zeile des Gewölbe-Hebels. |
| `DUNGEON_MINIBOSS_X` | `int` | `16` | Kachel-Spalte des Gewölbe-Minibosses. |
| `DUNGEON_MINIBOSS_Y` | `int` | `13` | Kachel-Zeile des Gewölbe-Minibosses. |
| `DUNGEON_BOSS_ID` | `String` | `"frost_warden"` | Kennung des Gewölbe-Minibosses. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static WorldInteractableMap createWorldMap(StateStore state)` | Erzeugt die persistente `WorldInteractableMap` der Vorlage mit Truhe, Hebel und Miniboss im Gewölbe. | `state`: Spielzustand | konfigurierte Interaktionskarte | – |
| `static RpgTurnBattleSystem createDungeonBattle(StateStore state, long seed, boolean restore)` | Erzeugt oder rekonstruiert den Rundenkampf gegen den Gewölbe-Miniboss aus dem `StateStore`. | `state`: Spielzustand<br>`seed`: deterministischer Kampf-Seed<br>`restore`: `true`, um gespeicherte Kampf-HP/-MP zu übernehmen | konfiguriertes `RpgTurnBattleSystem` | – |
| `static RpgBalancePreview.HeroBaseline defaultHeroBaseline(boolean hasSword)` | Liefert die Helden-Referenzwerte der `TOP_DOWN_RPG`-Vorlage für den Studio-Balancer (`RpgBalancePreview`, `#3054`). | `hasSword`: `true`, wenn das Kurzschwert aus dem Dorf ausgerüstet ist | Helden-Baseline | – |
| `static List<RpgBalancePreview.DungeonFloorSpec> defaultBalanceFloors()` | Liefert die Standard-Dungeon-Ebenen mit `LootTable`s und Gegnerwerten der `TOP_DOWN_RPG`-Vorlage für den Studio-Balancer (`RpgBalancePreview`, `#3054`). | – | Dungeon-Ebenen-Definitionen | – |
| `static List<RpgTurnBattleSystem.TurnResult> stepDungeonBattle(StateStore state, RpgTurnBattleSystem.ActionKind action, String actionParam)` | Führt einen Zug im Gewölbe-Rundenkampf aus und speichert alle Ergebnisse zurück in den `StateStore`. | `state`: Spielzustand<br>`action`: Aktionsart<br>`actionParam`: Zauber- oder Item-ID | ausgeführte Rundenergebnisse | – |

## `TranslationCoverageAuditor`

```text
final class TranslationCoverageAuditor
```

Audits localization coverage by comparing dialogue `VJavaAst.SayStatement` texts across all labels against `VJavaAst.TranslateBlock` entries per target language.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TranslationCoverageAuditor()` | Creates a new `TranslationCoverageAuditor`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TranslationCoverageAuditor.CoverageReport audit(VJavaAst.ProjectAst project)` | Audits translation coverage for every language declared in `project.translations()`. | `project`: unified project AST (must not be `null`) | immutable `CoverageReport` | – |

## `TranslationCoverageAuditor.CoverageReport`

```text
static final record TranslationCoverageAuditor.CoverageReport
```

Aggregated localization coverage report across all languages discovered in `VJavaAst.TranslateBlock`s.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `totalDialogueLines` | `int` | total number of `VJavaAst.SayStatement` dialogue lines in the project |
| `languages` | `Map<String, TranslationCoverageAuditor.LanguageCoverage>` | unmodifiable map of language identifier to `LanguageCoverage` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CoverageReport(int totalDialogueLines, Map<String, TranslationCoverageAuditor.LanguageCoverage> languages)` | Validates totals and wraps `languages` in an unmodifiable sorted map. | `totalDialogueLines`<br>`languages` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<TranslationCoverageAuditor.LanguageCoverage> findLanguage(String language)` | Looks up coverage details for `language` using exact or case-insensitive matching. | `language`: target language identifier (must not be `null`) | matching `LanguageCoverage`, if present | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int totalDialogueLines()` | – | – | – | – |
| `Map<String, TranslationCoverageAuditor.LanguageCoverage> languages()` | – | – | – | – |

## `TranslationCoverageAuditor.LanguageCoverage`

```text
static final record TranslationCoverageAuditor.LanguageCoverage
```

Per-language translation coverage summary.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `language` | `String` | target language name |
| `expectedEntries` | `int` | total number of expected dialogue lines |
| `translatedEntries` | `int` | number of dialogue lines with a non-blank translation |
| `untranslatedTexts` | `List<String>` | immutable list of source dialogue texts lacking a translation |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LanguageCoverage(String language, int expectedEntries, int translatedEntries, List<String> untranslatedTexts)` | Validates fields and wraps `untranslatedTexts` in an unmodifiable list. | `language`<br>`expectedEntries`<br>`translatedEntries`<br>`untranslatedTexts` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double coveragePercent()` | Computes the percentage of expected dialogue entries that have translations. | – | coverage percentage in `[0.0, 100.0]` (returns `100.0` when `expectedEntries == 0`) | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String language()` | – | – | – | – |
| `int expectedEntries()` | – | – | – | – |
| `int translatedEntries()` | – | – | – | – |
| `List<String> untranslatedTexts()` | – | – | – | – |

## `TranslationExportService`

```text
final class TranslationExportService
```

Exports KAGAYAKI dialogue lines from a `VJavaAst.ProjectAst` to PO, CSV, and XLIFF localization interchange formats and imports translated CSV sheets back into `.vjava` `translate` block files.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TranslationExportService()` | Creates a new `TranslationExportService`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void export(Path projectDir, TranslationExportService.ExportFormat format, Path outputFile)` | Scans `projectDir` and exports all dialogue entries in the requested `format`. | `projectDir`: root directory of a KAGAYAKI project<br>`format`: target interchange format<br>`outputFile`: target output file path | – | `IOException`: if scanning or writing fails |
| `void export(VJavaAst.ProjectAst project, TranslationExportService.ExportFormat format, Path outputFile)` | Exports all dialogue entries from `project` in the requested `format`. | `project`: parsed project AST<br>`format`: target interchange format<br>`outputFile`: target output file path | – | `IOException`: if writing fails |
| `void exportPo(VJavaAst.ProjectAst project, Path outputFile)` | Exports project dialogues to GNU Gettext PO format (`outputFile`). | `project`: parsed project AST<br>`outputFile`: destination `.po` path | – | `IOException`: if writing fails |
| `void exportCsv(VJavaAst.ProjectAst project, Path outputFile)` | Exports project dialogues to RFC-4180 CSV format (`outputFile`). | `project`: parsed project AST<br>`outputFile`: destination `.csv` path | – | `IOException`: if writing fails |
| `void exportXliff(VJavaAst.ProjectAst project, Path outputFile)` | Exports project dialogues to OASIS XLIFF 1.2 XML format (`outputFile`). | `project`: parsed project AST<br>`outputFile`: destination `.xliff` path | – | `IOException`: if writing fails |
| `void importCsv(Path csvFile, String language, Path targetVjavaFile)` | Strictly parses a translated CSV file and writes a lint-valid `.vjava` translation file for `language` at `targetVjavaFile`. Malformed CSV input throws `IOException` before creating or modifying `targetVjavaFile`. | `csvFile`: source CSV path<br>`language`: target language identifier<br>`targetVjavaFile`: destination `translations.vjava` path | – | `IOException`: if reading, strict CSV parsing, or writing fails |

## `TranslationExportService.ExportFormat`

```text
static final enum TranslationExportService.ExportFormat
```

Supported localization interchange file formats.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PO` | GNU Gettext Portable Object format (`.po`). |
| `CSV` | RFC-4180 comma-separated spreadsheet format (`.csv`). |
| `XLIFF` | OASIS XLIFF 1.2 XML localization interchange format (`.xliff`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TranslationExportService.ExportFormat[] values()` | – | – | – | – |
| `static TranslationExportService.ExportFormat valueOf(String name)` | – | `name` | – | – |

## `TranslationFuzzyIndex`

```text
final class TranslationFuzzyIndex
```

Trigramm-indizierter Levenshtein-Fuzzy-Matcher über bestehende Übersetzungen mit Match-Stufen und Inline-Diff (`#2639`). Stufen: `101` (Quelltext und Kontext identisch), `100` (Quelltext identisch), `75..99` (Fuzzy, `floor(100 * (L - d) / L)` mit Editierdistanz `d` und größerer Länge `L`), darunter No-Match. Die Suche ist verlustfrei gegenüber einem Brute-Force-Vergleich: Der Trigramm-Filter nutzt nur die untere Schranke „jeder Editierschritt zerstört höchstens drei Trigramme“; Einträge und Anfragen, für die diese Schranke nichts aussagt (sehr kurz oder stark repetitiv), werden direkt geprüft. Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FUZZY_MINIMUM` | `int` | `75` | Kleinste Prozentzahl, die noch als Fuzzy-Treffer gilt. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TranslationFuzzyIndex()` | Erzeugt einen leeren Index. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void add(String source, String translation, String context)` | Nimmt eine Übersetzung auf. | `source`: Quelltext<br>`translation`: Übersetzung<br>`context`: Kontext (z. B. Label und Sprecher) oder `null` | – | – |
| `int size()` | Liefert die Zahl der Einträge. | – | Größe | – |
| `List<TranslationFuzzyIndex.Suggestion> suggest(String query, String context, int limit)` | Sucht die besten Vorschläge ab 75 %; eine leere Liste bedeutet No-Match. | `query`: Quelltext der neuen Zeile<br>`context`: Kontext der neuen Zeile oder `null`<br>`limit`: maximale Zahl der Vorschläge (z. B. 3) | Vorschläge, bester zuerst | – |

## `TranslationFuzzyIndex.Suggestion`

```text
static final record TranslationFuzzyIndex.Suggestion
```

Ein Vorschlag.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `source` | `String` | gespeicherter Quelltext |
| `translation` | `String` | gespeicherte Übersetzung |
| `context` | `String` | gespeicherter Kontext oder `null` |
| `score` | `int` | 101, 100 oder 75..99 |
| `tier` | `TranslationFuzzyIndex.Tier` | Stufe |
| `diff` | `String` | Unterschied gespeicherter Quelltext → Anfrage: `[-weg-]{+neu+}` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Suggestion(String source, String translation, String context, int score, TranslationFuzzyIndex.Tier tier, String diff)` | – | `source`<br>`translation`<br>`context`<br>`score`<br>`tier`<br>`diff` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String source()` | – | – | – | – |
| `String translation()` | – | – | – | – |
| `String context()` | – | – | – | – |
| `int score()` | – | – | – | – |
| `TranslationFuzzyIndex.Tier tier()` | – | – | – | – |
| `String diff()` | – | – | – | – |

## `TranslationFuzzyIndex.Tier`

```text
static final enum TranslationFuzzyIndex.Tier
```

Match-Stufe eines Vorschlags.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `IN_CONTEXT` | Quelltext und Kontext identisch (101 %). |
| `EXACT` | Quelltext identisch (100 %). |
| `FUZZY` | 75 bis 99 %. |
| `NO_MATCH` | Unter 75 %. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TranslationFuzzyIndex.Tier[] values()` | – | – | – | – |
| `static TranslationFuzzyIndex.Tier valueOf(String name)` | – | `name` | – | – |
| `static TranslationFuzzyIndex.Tier of(int score)` | Ordnet einen Score seiner Stufe zu. | `score`: Prozentwert | Stufe | – |

## `TranslationStatusStore`

```text
final class TranslationStatusStore
```

Status je Übersetzungszeile (`#2687`), als Textdatei `<id><TAB><Status>` neben den Übersetzungen. Gesperrte Zeilen überschreibt `TranslationExportService#importCsv` nicht.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FILE_NAME` | `String` | `"status.tsv"` | Dateiname neben der Übersetzungsdatei. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TranslationStatusStore()` | Leerer Bestand. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TranslationStatusStore load(Path file)` | Lädt den Bearbeitungsstand. | `file`: Statusdatei, darf fehlen | geladener Stand | `IOException`: bei Lesefehlern |
| `void set(String id, TranslationStatusStore.Status status)` | Setzt den Stand einer Zeile. | `id`: Zeilen-ID<br>`status`: neuer Stand | – | – |
| `TranslationStatusStore.Status get(String id)` | Liefert den Stand einer Zeile. | `id`: Zeilen-ID | Stand, ohne Eintrag `Status#DRAFT` | – |
| `void save(Path file)` | Speichert den Stand. | `file`: Zieldatei | – | `IOException`: bei Schreibfehlern |

## `TranslationStatusStore.Status`

```text
static final enum TranslationStatusStore.Status
```

Bearbeitungsstand.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DRAFT` | Entwurf. |
| `TRANSLATED` | Übersetzt. |
| `LQA_CHECKED` | Geprüft. |
| `LOCKED` | Gesperrt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TranslationStatusStore.Status[] values()` | – | – | – | – |
| `static TranslationStatusStore.Status valueOf(String name)` | – | `name` | – | – |

## `TranslationWordCounter`

```text
final class TranslationWordCounter
```

Wortzählung nach Abrechnungskategorien (`#2696`). Markup zählt nicht; in Japanisch und Chinesisch zählt jedes Schriftzeichen als ein Wort.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Map<TranslationWordCounter.Category, Integer> count(List<String> sources, TranslationFuzzyIndex memory, Locale sourceLanguage)` | Zählt Wörter je Trefferklasse. | `sources`: neue Quelltexte<br>`memory`: Translation-Memory<br>`sourceLanguage`: Quellsprache | Netto-Wörter je Kategorie | – |
| `static int words(String text, Locale language)` | Zählt die Wörter eines Textes. | `text`: Text<br>`language`: Sprache des Textes | Wortzahl ohne Markup | – |

## `TranslationWordCounter.Category`

```text
static final enum TranslationWordCounter.Category
```

Kategorie nach bester TM-Übereinstimmung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `EXACT` | 100 % und besser. |
| `HIGH` | 95 bis 99 %. |
| `FUZZY` | 75 bis 94 %. |
| `NEW` | Unter 75 %. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TranslationWordCounter.Category[] values()` | – | – | – | – |
| `static TranslationWordCounter.Category valueOf(String name)` | – | `name` | – | – |

## `TriviaPreservingEmitter`

```text
final class TriviaPreservingEmitter
```

Kommentar-erhaltende Code-Generierung für `.vjava`-Werkzeuge (`#5391`). Werkzeuge ersetzen Textbereiche durch generierten Code (`Edit`). Alles außerhalb der Bereiche bleibt byte-genau erhalten. Kommentare innerhalb eines ersetzten Bereichs, die der generierte Code nicht selbst enthält, werden mit der Einrückung der ersten ersetzten Zeile direkt darüber eingefügt; Leerzeilen zwischen ihnen bleiben als eine Leerzeile erhalten. Erfasst werden `#`- und `//`-Kommentare sowie die Java-Kommentare in `@->{ … }<<`-Blöcken. Wandert ein Java-Blockkommentar aus seinem Block heraus, wird er zeilenweise als `//`-Kommentar geschrieben.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<TriviaPreservingEmitter.Comment> comments(String source)` | Liefert alle Kommentare in Quellreihenfolge, auch die in Java-Blöcken. | `source`: Quelltext | Kommentare | – |
| `static List<String> missingComments(String original, String output)` | Liefert die Kommentare des Originals, die in der Ausgabe fehlen. Verglichen wird der Inhalt jeder Kommentarzeile ohne Markierung, mit Vielfachheit. | `original`: Ausgangstext<br>`output`: erzeugter Text | fehlende Kommentarzeilen; leer, wenn alle erhalten sind | – |
| `static String emit(String source, List<TriviaPreservingEmitter.Edit> edits)` | Wendet die Ersetzungen an und bettet verdrängte Kommentare ein. | `source`: Quelltext<br>`edits`: überschneidungsfreie Ersetzungen | erzeugter Text | `IllegalArgumentException`: wenn sich Bereiche überschneiden, außerhalb liegen oder einen Kommentar bzw. eine Java-Block-Grenze durchschneiden |
| `static String transform(String source, Function<SyntaxNode, Optional<String>> generator)` | Erzeugt Code für Syntaxknoten neu. Der äußerste Knoten, für den der Generator etwas liefert, wird ersetzt (vom ersten bis zum letzten Nicht-Trivia-Token); seine Kinder werden dann nicht mehr besucht. | `source`: Quelltext<br>`generator`: liefert den neuen Code eines Knotens oder leer | erzeugter Text mit allen Kommentaren des Originals | – |

## `TriviaPreservingEmitter.Comment`

```text
static final record TriviaPreservingEmitter.Comment
```

Ein Kommentar im Quelltext.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `start` | `int` | Offset des Kommentaranfangs |
| `end` | `int` | Offset hinter dem Kommentar |
| `text` | `String` | Kommentar inklusive Markierung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Comment(int start, int end, String text)` | – | `start`<br>`end`<br>`text` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int start()` | – | – | – | – |
| `int end()` | – | – | – | – |
| `String text()` | – | – | – | – |

## `TriviaPreservingEmitter.Edit`

```text
static final record TriviaPreservingEmitter.Edit
```

Ersetzung eines Bereichs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `start` | `int` | erster ersetzter Offset |
| `end` | `int` | Offset hinter dem Bereich |
| `replacement` | `String` | generierter Code |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Edit(int start, int end, String replacement)` | Prüft den Bereich. | `start`<br>`end`<br>`replacement` | `IllegalArgumentException`: bei ungültigem Bereich |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int start()` | – | – | – | – |
| `int end()` | – | – | – | – |
| `String replacement()` | – | – | – | – |

## `TurnTacticsStarter`

```text
final class TurnTacticsStarter
```

Spielkern und Vorlagen-Generator für das Starter-Template `TURN_TACTICS` (`#3030`): rundenbasiertes Taktikgefecht auf einem 12×12-Schlachtfeld mit drei Heldenklassen, Höhenstufen (Aufstieg höchstens eine Stufe), Aktionspunkten und gegnerischer KI-Runde. Helden handeln in fester Reihenfolge, danach die Gegner; eine Runde ohne verbrauchte Aktionspunkte gilt als Verklemmung.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SIZE` | `int` | `12` | Kantenlänge des Schlachtfeldes. |
| `AP_PER_TURN` | `int` | `3` | Aktionspunkte je Einheit und Runde. |
| `MOVE_COST` | `int` | `1` | Kosten eines Schritts. |
| `ATTACK_COST` | `int` | `2` | Kosten eines Angriffs. |
| `MAX_ROUNDS` | `int` | `11` | Obergrenze der Runden; ein Sieg muss davor liegen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TurnTacticsStarter()` | Erzeugt den Spielkern. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int height(int x)` | Liefert die Höhenstufe eines Feldes. Drei Bänder aus je vier Spalten, Stufen 0 bis 2. | `x`: Spalte (`0..SIZE-1`) | Höhenstufe | – |
| `static TacticalGridSolver createGridSolver()` | Erzeugt einen `TacticalGridSolver` für das 12×12-Schlachtfeld mit Geländekosten nach Höhenstufe. | – | konfigurierter Solver | – |
| `static TacticalLineOfSight createLineOfSight()` | Erzeugt die Deckungs- und Sichtlinienkarte (`TacticalLineOfSight`) des 12×12-Schlachtfelds mit symmetrischen Deckungsfeldern in der Spielfeldmitte (`#3056`). | – | konfigurierte Deckungskarte | – |
| `TurnTacticsStarter.Battle playTutorial()` | Spielt das Tutorial-Gefecht mit dem Bot-Taktikmodell bis zum Sieg, zur Verklemmung oder zur Rundenobergrenze. | – | Ergebnis des Gefechts | – |

## `TurnTacticsStarter.Battle`

```text
static final record TurnTacticsStarter.Battle
```

Ergebnis eines Gefechts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `rounds` | `int` | gespielte Runden |
| `winner` | `TurnTacticsStarter.Side` | Siegerseite oder `null`, wenn kein Sieg erreicht wurde |
| `heroesAlive` | `int` | überlebende Helden |
| `enemiesAlive` | `int` | überlebende Gegner |
| `deadlock` | `boolean` | `true`, wenn eine Runde ohne verbrauchte Aktionspunkte verstrich |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Battle(int rounds, TurnTacticsStarter.Side winner, int heroesAlive, int enemiesAlive, boolean deadlock)` | – | `rounds`<br>`winner`<br>`heroesAlive`<br>`enemiesAlive`<br>`deadlock` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int rounds()` | – | – | – | – |
| `TurnTacticsStarter.Side winner()` | – | – | – | – |
| `int heroesAlive()` | – | – | – | – |
| `int enemiesAlive()` | – | – | – | – |
| `boolean deadlock()` | – | – | – | – |

## `TurnTacticsStarter.HeroClass`

```text
static final enum TurnTacticsStarter.HeroClass
```

Heldenklasse mit Basiswerten.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `KNIGHT` | Nahkämpfer mit hoher Lebensenergie. |
| `ARCHER` | Fernkämpfer mit großer Reichweite. |
| `MAGE` | Magier mit hohem Schaden auf kurze Distanz. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TurnTacticsStarter.HeroClass[] values()` | – | – | – | – |
| `static TurnTacticsStarter.HeroClass valueOf(String name)` | – | `name` | – | – |
| `int hp()` | Liefert die Lebenspunkte. | – | Lebenspunkte | – |
| `int attack()` | Liefert den Angriffswert. | – | Schaden je Angriff | – |
| `int range()` | Liefert die Angriffsreichweite in Feldern. | – | Reichweite | – |
| `int move()` | Liefert die Schritte je Runde (Bewegung). | – | Bewegungsweite | – |

## `TurnTacticsStarter.Session`

```text
static final class TurnTacticsStarter.Session
```

Schrittweise spielbare Sitzung des 12×12-Taktikgefechts für `@->{ ... }<<`-Skriptblöcke und interaktive Züge (`#3030`, `#3055`, `#3056`, `#3057`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Session()` | Erzeugt eine neue Tutorial-Schlacht auf dem 12×12-Feld. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TurnTacticsStarter.Session fromState(StateStore state)` | Stellt eine Sitzung aus dem im `StateStore` gespeicherten Zustand wieder her oder startet eine neue Tutorial-Schlacht, falls noch kein Zustand vorhanden ist. | `state`: Spielzustand | wiederhergestellte oder neue Sitzung | – |
| `TurnTacticsStarter.Battle playRound(String focus)` | Führt eine vollständige Runde (Heldenzug nach Zugreihenfolge, anschließend Gegner-KI per `TacticalUtilityAi` und `TacticalLineOfSight`) aus. | `focus`: Reihenfolge-Fokus (`"BALANCED"`, `"KNIGHT_FOCUS"` oder `"RANGED_FOCUS"`) | aktueller Gefechtsstand | – |
| `boolean moveHero(String heroId, int targetX, int targetY)` | Bewegt einen Helden um einen reinen Bewegungsschritt und zeichnet ihn im `TacticalMoveHistory` zum möglichen Zurücknehmen vor einer Angriffsaktion auf (`#3055`). | `heroId`: Helden-ID (z. B. `"KNIGHT"`)<br>`targetX`: Zielspalte (`0..SIZE-1`)<br>`targetY`: Zielzeile (`0..SIZE-1`) | `true`, wenn die Bewegung ausgeführt wurde | – |
| `boolean undoLastHeroMove()` | Nimmt den letzten reinen Bewegungszug über `TacticalMoveHistory` zurück und stellt Position, AP und Kontrollzonen im `TacticalGridSolver` bitgenau wieder her (`#3055`). | – | `true`, wenn ein Zug zurückgenommen wurde | – |
| `int attackWithHero(String heroId, String targetId)` | Führt einen Heldenangriff mit Deckungs- und Flankenbewertung (`TacticalLineOfSight`) aus und sperrt anschließend das Bewegungs-Undo für den laufenden Zug (`#3055`, `#3056`). | `heroId`: angreifender Held<br>`targetId`: angegriffener Gegner | verursachter Schaden oder `0`, wenn der Angriff nicht möglich war | – |
| `int activeHeroAp()` | Liefert die verbleibenden Aktionspunkte des laufenden Heldenzugs. | – | Aktionspunkte | – |
| `TacticalMoveHistory moveHistory()` | Liefert die Bewegungshistorie der Sitzung. | – | Undo-Historie | – |
| `TacticalLineOfSight lineOfSight()` | Liefert die Deckungs- und Sichtlinienkarte des 12×12-Schlachtfelds. | – | Sichtlinienkarte | – |
| `TacticalUtilityAi utilityAi()` | Liefert den Utility-AI-Zugplaner der Sitzung. | – | Utility-AI | – |
| `void syncToStage(StateStore state, SceneController scene)` | Überträgt den aktuellen Gefechtsstand in den `StateStore` und positioniert die Bühnen-Sprites. | `state`: Spielzustand<br>`scene`: Bühnencontroller (optional `null`) | – | – |
| `boolean isFinished()` | Prüft, ob das Gefecht entschieden, verklemmt oder an der Rundenobergrenze angekommen ist. | – | `true`, wenn kein weiterer Zug möglich ist | – |
| `TurnTacticsStarter.Battle battle()` | Liefert den aktuellen Gefechtsstand. | – | Gefechtsstand | – |
| `int lastRoundApSpent()` | Liefert die zuletzt verbrauchten Aktionspunkte der abgeschlossenen Runde. | – | verbrauchte Aktionspunkte | – |
| `int unitX(String id)` | Liefert die Spalte einer Einheit auf dem 12×12-Raster oder `-1`, falls sie besiegt ist. | `id`: Einheiten-ID (z. B. `"KNIGHT"` oder `"ENEMY_1"`) | Spalte `0..11` oder `-1` | – |
| `int unitY(String id)` | Liefert die Zeile einer Einheit auf dem 12×12-Raster oder `-1`, falls sie besiegt ist. | `id`: Einheiten-ID | Zeile `0..11` oder `-1` | – |
| `TacticalGridSolver solver()` | Liefert den zugrunde liegenden `TacticalGridSolver` des 12×12-Schlachtfelds. | – | Pfadfindungs- und Reichweitensolver | – |

## `TurnTacticsStarter.Side`

```text
static final enum TurnTacticsStarter.Side
```

Seite einer Einheit.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HERO` | Spielerseite. |
| `ENEMY` | Gegnerseite. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TurnTacticsStarter.Side[] values()` | – | – | – | – |
| `static TurnTacticsStarter.Side valueOf(String name)` | – | `name` | – | – |

## `TutorialExerciseChecker`

```text
final class TutorialExerciseChecker
```

Live-AST-Verifikator für Onboarding-Übungen (`#3046`). Der vom Einsteiger geschriebene `.vjava`-Code wird mit dem echten `VJavaParser` geparst und anschließend gegen strukturierte AST-Prädikate geprüft (z. B. „ein `menu` mit mindestens 2 Optionen und ein `jump` auf ein vorhandenes Label“). Weil ausschließlich der Syntaxbaum ausgewertet wird, spielen Formatierung (Einrückung, Leerzeilen, Kommentare, Direktsprung `->` oder Block mit `jump`) und frei gewählte Bezeichner (Labels, Sprecher, Optionstexte) keine Rolle; Text in Strings oder Kommentaren wird nie als Anweisung gezählt. Syntaxfehler führen nicht zu einer Ausnahme, sondern zu einem fehlgeschlagenen Ergebnis mit Hinweis. Der Walker besucht verschachtelte Anweisungen in `if`/`elif`/`else`, `while`, `repeat` und in Menüoptionen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TutorialExerciseChecker()` | Erzeugt einen Verifikator. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TutorialExerciseChecker.Exercise menuAndJumpExercise()` | Die Referenzübung: ein `menu` mit mindestens zwei Optionen und ein `jump` auf ein vorhandenes Label. | – | Übung `menu_and_jump` | – |
| `static TutorialExerciseChecker.AstPredicate menuWithAtLeast(int minOptions)` | Prädikat: es gibt irgendwo ein `menu` mit mindestens `minOptions` Optionen. | `minOptions`: Mindestanzahl Optionen | Prädikat | – |
| `static TutorialExerciseChecker.AstPredicate jumpToExistingLabel()` | Prädikat: es gibt mindestens einen `jump` (als Anweisung oder als Direktsprung einer Menüoption bzw. Timeout-Ziel), dessen Ziel ein im Skript definiertes Label ist. | – | Prädikat | – |
| `static TutorialExerciseChecker.AstPredicate everyMenuOptionJumps()` | Prädikat: jede Option mindestens eines `menu` führt in einen `jump` (Direktsprung oder `jump` im Optionsblock). | – | Prädikat | – |
| `TutorialExerciseChecker.Report check(TutorialExerciseChecker.Exercise exercise, String source)` | Prüft Quelltext gegen eine Übung. | `exercise`: Übung<br>`source`: `.vjava`-Quelltext des Einsteigers | Ergebnis mit Hinweisen je fehlgeschlagener Teilprüfung | – |

## `TutorialExerciseChecker.AstPredicate`

```text
static interface TutorialExerciseChecker.AstPredicate
```

Ein einzelnes Prädikat über den Syntaxbaum.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean test(VJavaAst.ScriptFileAst script)` | Wertet das Prädikat aus. | `script`: geparstes Skript | `true`, wenn die Struktur vorhanden ist | – |

## `TutorialExerciseChecker.Check`

```text
static final record TutorialExerciseChecker.Check
```

Eine Teilprüfung einer Übung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | stabile Kennung |
| `description` | `String` | Beschreibung für den Lernenden |
| `hint` | `String` | Hinweis bei Nichterfüllung |
| `predicate` | `TutorialExerciseChecker.AstPredicate` | AST-Prädikat |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Check(String id, String description, String hint, TutorialExerciseChecker.AstPredicate predicate)` | Prüft Pflichtfelder. | `id`<br>`description`<br>`hint`<br>`predicate` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String description()` | – | – | – | – |
| `String hint()` | – | – | – | – |
| `TutorialExerciseChecker.AstPredicate predicate()` | – | – | – | – |

## `TutorialExerciseChecker.CheckResult`

```text
static final record TutorialExerciseChecker.CheckResult
```

Ergebnis einer Teilprüfung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Prüf-ID |
| `description` | `String` | Beschreibung |
| `passed` | `boolean` | ob erfüllt |
| `hint` | `String` | Hinweis (leer, wenn erfüllt) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CheckResult(String id, String description, boolean passed, String hint)` | – | `id`<br>`description`<br>`passed`<br>`hint` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String description()` | – | – | – | – |
| `boolean passed()` | – | – | – | – |
| `String hint()` | – | – | – | – |

## `TutorialExerciseChecker.Exercise`

```text
static final record TutorialExerciseChecker.Exercise
```

Eine Übung aus mehreren Teilprüfungen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Übungs-ID |
| `title` | `String` | Titel |
| `checks` | `List<TutorialExerciseChecker.Check>` | Teilprüfungen (alle müssen bestehen) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Exercise(String id, String title, List<TutorialExerciseChecker.Check> checks)` | Kopiert die Prüfungen unveränderlich. | `id`<br>`title`<br>`checks` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String title()` | – | – | – | – |
| `List<TutorialExerciseChecker.Check> checks()` | – | – | – | – |

## `TutorialExerciseChecker.Report`

```text
static final record TutorialExerciseChecker.Report
```

Gesamtergebnis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `exerciseId` | `String` | Übungs-ID |
| `parsed` | `boolean` | ob der Code syntaktisch gültig war |
| `parseError` | `String` | Parserfehlertext oder leer |
| `results` | `List<TutorialExerciseChecker.CheckResult>` | Ergebnisse je Teilprüfung (leer bei Syntaxfehler) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(String exerciseId, boolean parsed, String parseError, List<TutorialExerciseChecker.CheckResult> results)` | Kopiert die Ergebnisse unveränderlich. | `exerciseId`<br>`parsed`<br>`parseError`<br>`results` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean solved()` | Gibt an, ob die Übung gelöst ist. | – | `true`, wenn der Code geparst wurde und alle Teilprüfungen bestehen | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String exerciseId()` | – | – | – | – |
| `boolean parsed()` | – | – | – | – |
| `String parseError()` | – | – | – | – |
| `List<TutorialExerciseChecker.CheckResult> results()` | – | – | – | – |

## `TwineImporter`

```text
final class TwineImporter
```

Twine-Import (`#5374`): Twee-3-Quelltext oder veröffentlichtes Twine-2-HTML, Passagen als Labels. Die Links einer Passage (`[[Ziel]]`, `[[Text|Ziel]]`, `[[Text->Ziel]]`, `[[Ziel<-Text]]`) werden zu einem `menu` am Passagenende, je Auswahl ein `jump`. Links auf fehlende Passagen erhalten ein Platzhalter-Label. Makros der Story-Formate werden nicht ausgeführt, sondern als Kommentar bewahrt und gemeldet.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TwineImporter.Result importStory(String source)` | Importiert Twee oder Twine-HTML (Erkennung an `<tw-passagedata`). | `source`: Dateiinhalt | Ergebnis | `IllegalArgumentException`: wenn keine Passage gefunden wird |

## `TwineImporter.Result`

```text
static final record TwineImporter.Result
```

Importergebnis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `vjava` | `String` | erzeugtes Skript |
| `labels` | `Map<String, String>` | Passagenname auf Labelname |
| `warnings` | `List<String>` | nicht übernommene Konstrukte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(String vjava, Map<String, String> labels, List<String> warnings)` | Kopiert die Sammlungen. | `vjava`<br>`labels`<br>`warnings` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void writeTo(Path target, String title)` | Schreibt ein lauffähiges Projekt. | `target`: Projektverzeichnis<br>`title`: Titel | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String vjava()` | – | – | – | – |
| `Map<String, String> labels()` | – | – | – | – |
| `List<String> warnings()` | – | – | – | – |

## `UiGoldenImageDiffRunner`

```text
final class UiGoldenImageDiffRunner
```

Bildregression für UI-Screens (`#1924`): zeichnet jeden Screen in jeder Auflösung in ein Offscreen-Ziel und vergleicht per SSIM mit `<name>-<breite>x<höhe>.png` (`ImageRegressionHarness`, Schwelle 0,995). Bei Abweichung entstehen Ist-Bild und Diff-Heatmap. Gezeichnet wird mit der Uhr bei 0 und der eingebauten Ersatzschrift, damit das Bild nicht vom Rechner abhängt. Verlangt einen aktuellen GL-Kontext (ohne Grafikkarte genügt Mesa unter Xvfb).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UiGoldenImageDiffRunner(Path goldenDir, Path outputDir, boolean updateGoldens)` | Erzeugt den Runner. | `goldenDir`: Verzeichnis der Referenz-PNGs<br>`outputDir`: Verzeichnis für Ist-Bilder und Heatmaps<br>`updateGoldens`: `true`: Referenzen neu schreiben | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<ImageRegressionHarness.Comparison> run(List<Screen> screens, List<UiGoldenImageDiffRunner.Resolution> resolutions)` | Zeichnet und vergleicht alle Kombinationen. | `screens`: Screens; ihr Name ist der Dateiname<br>`resolutions`: Auflösungen | ein Ergebnis je Screen und Auflösung | `IOException`: wenn eine Referenz fehlt oder Dateien nicht lesbar oder schreibbar sind |

## `UiGoldenImageDiffRunner.Resolution`

```text
static final record UiGoldenImageDiffRunner.Resolution
```

Auflösung eines Durchlaufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Breite in Pixeln |
| `height` | `int` | Höhe in Pixeln |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Resolution(int width, int height)` | – | `width`<br>`height` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |

## `UiLayoutAuditGate`

```text
final class UiLayoutAuditGate
```

UI-Layout-Overlap- und Text-Truncation-Detektor über Auflösungen und Sprachen (`#3261`). Durchläuft registrierte oder eingebaute UI-Screens in 720p (`1280×720`), 1080p (`1920×1080`), 4K (`3840×2160`) sowie Ultrawide (`2560×1080`) und allen fünf eingebauten Sprachen (`deutsch`, `english`, `french`, `spanish`, `japanese`). Prüft Bounding-Boxes auf Geschwister-Überlappungen (`FindingKind#WIDGET_OVERLAP`) und abgeschnittene Button-/Label-Texte (`FindingKind#LABEL_TRUNCATION`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `STANDARD_RESOLUTIONS` | `List<UiLayoutAuditGate.Resolution>` | – | Standardauflösungen: 720p, 1080p, 4K und 21:9-Ultrawide. |
| `STANDARD_LANGUAGES` | `List<String>` | – | Alle fünf eingebauten Sprachen aus `UiTranslations`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<Screen> buildStandardScreens(ScriptSession session, ScreenManager manager)` | Erzeugt die 15 eingebauten Standard-Screens für eine `ScriptSession`. | `session`: aktive Skript-Sitzung<br>`manager`: UI-Screen-Manager | unveränderliche Liste der Screens | – |
| `static UiLayoutAuditGate.Report auditProject(Path projectDir)` | Prüft alle eingebauten UI-Screens eines Projektverzeichnisses über alle `STANDARD_RESOLUTIONS` und `STANDARD_LANGUAGES`. | `projectDir`: Projektverzeichnis | `Report` | `IOException`: wenn Projektdateien nicht gelesen werden können |
| `static UiLayoutAuditGate.Report audit(List<Screen> screens, List<UiLayoutAuditGate.Resolution> resolutions, List<String> languages, ScriptSession session)` | Prüft eine gegebene Liste von Screens über Auflösungen und Sprachen. | `screens`: zu prüfende Screens<br>`resolutions`: Zielauflösungen<br>`languages`: Sprachkennungen<br>`session`: optionale `ScriptSession` zum Live-Sprachwechsel (darf `null` sein) | `Report` | – |
| `static int runCli(String[] args, PrintStream out, PrintStream err)` | CLI-Einstieg ohne `System#exit(int)`. | `args`: `[<projectDir>]` (Standard: `demo/project`, sonst temporäre `FULL_DEMO`)<br>`out`: Standardausgabe<br>`err`: Fehlerausgabe | `0` bei 0 Überlappungen, `1` bei Überlappungen, `2` bei Fehlern | – |
| `static void main(String[] args)` | Startpunkt für den Gradle-Task `uiLayoutAudit`. | `args`: CLI-Argumente | – | – |

## `UiLayoutAuditGate.Finding`

```text
static final record UiLayoutAuditGate.Finding
```

Einzelner Layout-Befund.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `UiLayoutAuditGate.FindingKind` | Befundart |
| `screenName` | `String` | betroffener Screen-Name |
| `resolution` | `String` | geprüfte Auflösung |
| `language` | `String` | geprüfte Sprache |
| `widgetPath` | `String` | Widget-Pfad im Baum |
| `message` | `String` | Beschreibung mit Koordinaten/Maßen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Finding(UiLayoutAuditGate.FindingKind kind, String screenName, String resolution, String language, String widgetPath, String message)` | Validiert Pflichtfelder. | `kind`<br>`screenName`<br>`resolution`<br>`language`<br>`widgetPath`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `UiLayoutAuditGate.FindingKind kind()` | – | – | – | – |
| `String screenName()` | – | – | – | – |
| `String resolution()` | – | – | – | – |
| `String language()` | – | – | – | – |
| `String widgetPath()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `UiLayoutAuditGate.FindingKind`

```text
static final enum UiLayoutAuditGate.FindingKind
```

Art eines Layout-Befunds.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WIDGET_OVERLAP` | Zwei sichtbare Geschwister-Widgets überlappen sich. |
| `LABEL_TRUNCATION` | Ein Label-Text überschreitet die Innenfläche seines Widgets. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiLayoutAuditGate.FindingKind[] values()` | – | – | – | – |
| `static UiLayoutAuditGate.FindingKind valueOf(String name)` | – | `name` | – | – |

## `UiLayoutAuditGate.Report`

```text
static final record UiLayoutAuditGate.Report
```

Aggregierter Prüfbericht.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `screensChecked` | `int` | Anzahl geprüfter Screens |
| `resolutionsChecked` | `int` | Anzahl geprüfter Auflösungen |
| `languagesChecked` | `int` | Anzahl geprüfter Sprachen |
| `findings` | `List<UiLayoutAuditGate.Finding>` | alle Befunde |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(int screensChecked, int resolutionsChecked, int languagesChecked, List<UiLayoutAuditGate.Finding> findings)` | Defensiv kopierter Listenkonstruktor. | `screensChecked`<br>`resolutionsChecked`<br>`languagesChecked`<br>`findings` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int overlapCount()` | Anzahl festgestellter Widget-Überlappungen. | – | Überlappungsanzahl | – |
| `int truncationCount()` | Anzahl abgeschnittener Labels. | – | Trunkierungsanzahl | – |
| `boolean hasZeroOverlaps()` | Liefert `true`, wenn null unbeabsichtigte Widget-Überlappungen gefunden wurden. | – | `true` bei 0 Überlappungen | – |
| `String formatSummary()` | Formatiert eine kompakte Ergebniszeile. | – | lesbare Kennzahlenzeile | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int screensChecked()` | – | – | – | – |
| `int resolutionsChecked()` | – | – | – | – |
| `int languagesChecked()` | – | – | – | – |
| `List<UiLayoutAuditGate.Finding> findings()` | – | – | – | – |

## `UiLayoutAuditGate.Resolution`

```text
static final record UiLayoutAuditGate.Resolution
```

Zu prüfende Zielauflösung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Bezeichnung |
| `width` | `int` | Breite in Pixeln |
| `height` | `int` | Höhe in Pixeln |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Resolution(String name, int width, int height)` | – | `name`<br>`width`<br>`height` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |

## `UniversalMacBundler`

```text
final class UniversalMacBundler
```

Baut ein Universal-macOS-`.app` (`#2845`): je eine `jlink`-Runtime für Apple Silicon und Intel nebeneinander (`Contents/runtime/<arch>`), mit `lipo` zusammengeführte Natives (`Contents/natives`) und ein kleiner Launcher, der für beide Architekturen mit `clang` übersetzt und mit `lipo -create` zu einem Binary verbunden wird. Die Runtimes werden bewusst nicht dateiweise verschmolzen: `lib/modules` unterscheidet sich je Architektur. Benötigt macOS mit `lipo` und `clang` (Xcode Command Line Tools). Das Ergebnis ist unsigniert; signiert wird mit `MacNotarizationPipeline`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Path build(UniversalMacBundler.Spec spec, Path outputDir)` | Erzeugt `<outputDir>/<appName>.app`. | `spec`: Eingaben<br>`outputDir`: Zielverzeichnis | Pfad des Bundles | `IOException`: wenn eine Eingabe nicht zur Architektur passt oder ein Werkzeug fehlschlägt |
| `static String lipoInfo(Path binary)` | Liefert die Ausgabe von `lipo -info` für ein Mach-O-Binary. | `binary`: Datei | Ausgabezeile | `IOException`: wenn `lipo` fehlschlägt |

## `UniversalMacBundler.Spec`

```text
static final record UniversalMacBundler.Spec
```

Eingaben eines Bundles.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `appName` | `String` | Anzeige- und Binary-Name |
| `bundleId` | `String` | `CFBundleIdentifier` |
| `version` | `String` | Versionsnummer |
| `appJar` | `Path` | ausführbares Anwendungs-JAR |
| `arm64Runtime` | `Path` | `jlink`-Runtime für Apple Silicon |
| `x64Runtime` | `Path` | `jlink`-Runtime für Intel |
| `arm64Natives` | `Path` | Verzeichnis mit arm64-`.dylib`s oder `null` |
| `x64Natives` | `Path` | Verzeichnis mit x86\_64-`.dylib`s gleichen Namens oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Spec(String appName, String bundleId, String version, Path appJar, Path arm64Runtime, Path x64Runtime, Path arm64Natives, Path x64Natives)` | Prüft Namen und Pflichtfelder. | `appName`<br>`bundleId`<br>`version`<br>`appJar`<br>`arm64Runtime`<br>`x64Runtime`<br>`arm64Natives`<br>`x64Natives` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String appName()` | – | – | – | – |
| `String bundleId()` | – | – | – | – |
| `String version()` | – | – | – | – |
| `Path appJar()` | – | – | – | – |
| `Path arm64Runtime()` | – | – | – | – |
| `Path x64Runtime()` | – | – | – | – |
| `Path arm64Natives()` | – | – | – | – |
| `Path x64Natives()` | – | – | – | – |

## `UnusedAssetDetector`

```text
final class UnusedAssetDetector
```

Detects unused and missing project assets by comparing normalized `assets/...` references extracted from a `VJavaAst.ProjectAst` against `VJavaAst.ProjectAst#discoveredAssets()`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UnusedAssetDetector()` | Creates a new `UnusedAssetDetector`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `UnusedAssetDetector.AssetUsageReport analyze(VJavaAst.ProjectAst project)` | Analyzes asset declarations and usages across `project`. Collects asset paths from `VJavaAst.ImageDef`, `VJavaAst.LayeredImageDef` (`always`, `group`, and `if` layers), `VJavaAst.SceneStatement`, `VJavaAst.ShowStatement`, `VJavaAst.PlayStatement`, `VJavaAst.QueueStatement`, `VJavaAst.VoiceStatement`, and `VJavaAst.ScreenDef` `VJavaAst.ScreenItem` image/background properties. | `project`: unified project AST (must not be `null`) | immutable `AssetUsageReport` | – |

## `UnusedAssetDetector.AssetUsageReport`

```text
static final record UnusedAssetDetector.AssetUsageReport
```

Immutable asset usage report with deterministically sorted sets.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `discoveredAssets` | `Set<String>` | unmodifiable sorted set of assets discovered under `assets/` |
| `referencedAssets` | `Set<String>` | unmodifiable sorted set of assets referenced across scripts and screens |
| `unusedAssets` | `Set<String>` | unmodifiable sorted set of discovered assets never referenced by scripts/screens |
| `missingAssets` | `Set<String>` | unmodifiable sorted set of referenced assets absent from `discoveredAssets` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AssetUsageReport(Set<String> discoveredAssets, Set<String> referencedAssets, Set<String> unusedAssets, Set<String> missingAssets)` | Enforces non-null elements and wraps every set as an unmodifiable sorted set. | `discoveredAssets`<br>`referencedAssets`<br>`unusedAssets`<br>`missingAssets` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isClean()` | Returns `true` when all referenced assets exist in `discoveredAssets`. | – | `true` if `missingAssets` is empty | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Set<String> discoveredAssets()` | – | – | – | – |
| `Set<String> referencedAssets()` | – | – | – | – |
| `Set<String> unusedAssets()` | – | – | – | – |
| `Set<String> missingAssets()` | – | – | – | – |

## `UserTemplateRepository`

```text
final class UserTemplateRepository
```

Manages reusable user-authored project templates and generates structured template preview cards with feature badges for the Studio "Neues Projekt" hub (`#0117`, `#0147`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UserTemplateRepository(Path templatesRoot)` | Creates a user template repository stored under `templatesRoot`. | `templatesRoot`: directory storing custom user templates | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Path saveAsTemplate(Path sourceProjectDir, String templateName)` | Saves an existing project directory as a named custom user template (`#0117`). | `sourceProjectDir`: existing source project directory<br>`templateName`: display/directory name for the template | path to the stored custom template directory | `IOException`: if copying fails |
| `int createProjectFromTemplate(Path templateDir, Path destinationDir)` | Instantiates a saved custom user template into `destinationDir` (`#0117`). | `templateDir`: custom template directory<br>`destinationDir`: target directory for the newly created project | number of files copied | `IOException`: if copying fails |
| `List<UserTemplateRepository.TemplatePreviewCard> listAllPreviewCards()` | Returns preview cards for all built-in templates plus every custom user template stored inside this repository (`#0117`, `#0147`). | – | immutable list of `TemplatePreviewCard` descriptors | `IOException`: if directory inspection fails |
| `static UserTemplateRepository.TemplatePreviewCard builtInPreview(ProjectTemplateGenerator.TemplateType type)` | Returns the visual preview card for a built-in `ProjectTemplateGenerator.TemplateType` (`#0147`). | `type`: built-in template preset | `TemplatePreviewCard` metadata | – |

## `UserTemplateRepository.TemplatePreviewCard`

```text
static final record UserTemplateRepository.TemplatePreviewCard
```

Visual preview card metadata shown in the New Project Hub (`#0147`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `templateId` | `String` | unique template identifier or directory path |
| `displayName` | `String` | card display title |
| `summary` | `String` | short description of included starter systems |
| `badges` | `List<String>` | feature badge labels (e.g., `Main Menu`, `Save/Load`, `WASD`) |
| `accentColorHex` | `String` | procedural preview swatch hex color |
| `userDefined` | `boolean` | `true` for custom user templates saved via `saveAsTemplate` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TemplatePreviewCard(String templateId, String displayName, String summary, List<String> badges, String accentColorHex, boolean userDefined)` | – | `templateId`<br>`displayName`<br>`summary`<br>`badges`<br>`accentColorHex`<br>`userDefined` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String templateId()` | – | – | – | – |
| `String displayName()` | – | – | – | – |
| `String summary()` | – | – | – | – |
| `List<String> badges()` | – | – | – | – |
| `String accentColorHex()` | – | – | – | – |
| `boolean userDefined()` | – | – | – | – |

## `VdocTestCli`

```text
final class VdocTestCli
```

CLI `vdoc-test` (`#1164`): prüft alle `///`-Beispiele der `.vjava`-Dateien unter einem Verzeichnis und meldet jedes fehlgeschlagene Beispiel als `<Datei>:<Zeile>: vdoc-test: <Grund>`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int run(Path root, PrintStream out)` | Führt alle Beispiele unter `root` aus. | `root`: Wurzelverzeichnis<br>`out`: Ausgabe für Fehlermeldungen und Zusammenfassung | `0`, wenn alle Beispiele bestehen, sonst `1` | `IOException`: wenn Dateien nicht gelesen werden können |
| `static void main(String[] args)` | Einstiegspunkt: `vdoc-test [Verzeichnis]`, Standard ist das aktuelle Verzeichnis. | `args`: optionales Wurzelverzeichnis | – | `IOException`: wenn Dateien nicht gelesen werden können |

## `VerifiedConstantFolder`

```text
final class VerifiedConstantFolder
```

Translation Validation für KIR-Optimierungen (`#5406`). Ein Pass wird auf eine Funktion angewendet, danach werden Original und Ergebnis im echten `IrInterpreter` auf einem Gitter ganzzahliger Eingaben verglichen. Eine Abweichung lehnt die Optimierung mit Gegenbeispiel ab. Das ist eine bounded Prüfung, kein SMT-Beweis: es gibt keinen SMT-Solver im Projekt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VerifiedConstantFolder(IrPass pass)` | Erzeugt einen Validator für einen Optimierungs-Pass. | `pass`: zu prüfender Pass | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VerifiedConstantFolder standard()` | Liefert den Validator für den Standard-Pass `constfold`. | – | Validator für `constfold` | – |
| `VerifiedConstantFolder.Verdict check(KagayakiIr.Function original)` | Wendet den Pass an und prüft das Ergebnis gegen das Original. | `original`: Eingabefunktion | Prüfergebnis | – |
| `static VerifiedConstantFolder.Verdict validate(KagayakiIr.Function original, KagayakiIr.Function optimized)` | Vergleicht zwei Funktionen auf dem Eingabegitter. | `original`: Eingabefunktion<br>`optimized`: Ergebnis der Optimierung | Prüfergebnis | `IllegalArgumentException`: bei Parametern, die nicht `int` sind, oder zu vielen Parametern |

## `VerifiedConstantFolder.Verdict`

```text
static final record VerifiedConstantFolder.Verdict
```

Ergebnis einer Prüfung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `accepted` | `boolean` | `true`, wenn alle geprüften Eingaben übereinstimmen |
| `counterexample` | `String` | Gegenbeispiel bei Ablehnung, sonst leer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Verdict(boolean accepted, String counterexample)` | – | `accepted`<br>`counterexample` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean accepted()` | – | – | – | – |
| `String counterexample()` | – | – | – | – |

## `VfxAssetDiff`

```text
final class VfxAssetDiff
```

Struktureller Versionsvergleich (Diff) zweier `EmitterAsset`-Versionen (`.kagvfx`) (`#4956`). Erkennt Änderungen an Kopfdaten, hinzugefügte oder entfernte Module sowie geänderte Modulparameter mit explizitem altem und neuem Wert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VfxAssetDiff()` | Erzeugt einen neuen VFX-Asset-Diff. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VfxAssetDiff.DiffReport diff(EmitterAsset before, EmitterAsset after)` | Vergleicht zwei Versionen eines `EmitterAsset`. | `before`: ältere Version<br>`after`: neuere Version | strukturierter Diff-Bericht | – |

## `VfxAssetDiff.Change`

```text
static final record VfxAssetDiff.Change
```

Einzelner Diff-Eintrag.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `VfxAssetDiff.ChangeKind` | Änderungsart |
| `location` | `String` | betroffenes Feld oder `MODUL.parameter` |
| `oldValue` | `String` | alter Wert (oder `null` bei Ergänzung) |
| `newValue` | `String` | neuer Wert (oder `null` bei Entfernung) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Change(VfxAssetDiff.ChangeKind kind, String location, String oldValue, String newValue)` | – | `kind`<br>`location`<br>`oldValue`<br>`newValue` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VfxAssetDiff.ChangeKind kind()` | – | – | – | – |
| `String location()` | – | – | – | – |
| `String oldValue()` | – | – | – | – |
| `String newValue()` | – | – | – | – |

## `VfxAssetDiff.ChangeKind`

```text
static final enum VfxAssetDiff.ChangeKind
```

Art einer festgestellten Änderung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HEADER_CHANGED` | Kopfdatenfeld geändert. |
| `MODULE_ADDED` | Modul hinzugefügt. |
| `MODULE_REMOVED` | Modul entfernt. |
| `PARAM_CHANGED` | Parameterwert innerhalb eines Moduls geändert. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VfxAssetDiff.ChangeKind[] values()` | – | – | – | – |
| `static VfxAssetDiff.ChangeKind valueOf(String name)` | – | `name` | – | – |

## `VfxAssetDiff.DiffReport`

```text
static final record VfxAssetDiff.DiffReport
```

Ergebnis eines `EmitterAsset`-Vergleichs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `changes` | `List<VfxAssetDiff.Change>` | geordnete Liste aller Unterschiede |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DiffReport(List<VfxAssetDiff.Change> changes)` | Kopiert die Änderungsliste unveränderlich. | `changes`: Änderungsliste | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isIdentical()` | Prüft, ob beide Versionen identisch sind. | – | `true` ohne Änderungen | – |
| `String formatSummary()` | Erzeugt eine menschenlesbare Zusammenfassung aller Diff-Zeilen. | – | mehrzeilige Ausgabe | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<VfxAssetDiff.Change> changes()` | – | – | – | – |

## `VfxPreviewTransport`

```text
final class VfxPreviewTransport
```

Deterministische Zeitsteuerung für die VFX-Vorschau im Editor (`#4905`). Steuert Abspielen, Pausieren, Einzelschritt, Zeitlupe (`setTimeScale`), Schleife und Partikelzähler über eine dedizierte `VfxWorld` mit deaktiviertem Wanduhr-Governor (`Float#POSITIVE_INFINITY`), sodass Wiederholungen mit demselben Seed bitidentische Frames liefern.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VfxPreviewTransport(EmitterAsset asset, long seed)` | Erzeugt einen Transport-Controller mit fester Basisschrittweite `1/60 s`. | `asset`: vorzuschauender Emitter<br>`seed`: deterministischer Zufalls-Seed | – |
| `VfxPreviewTransport(EmitterAsset asset, long seed, float baseStepDt, int particleBudget, int cpuBudget)` | Erzeugt einen Transport-Controller mit konfigurierbarer Schrittweite und Budgets. | `asset`: vorzuschauender Emitter<br>`seed`: deterministischer Zufalls-Seed<br>`baseStepDt`: fester Simulationsschritt in Sekunden (&gt; 0)<br>`particleBudget`: globales Budget der Vorschau-Welt<br>`cpuBudget`: CPU-Budget der Vorschau-Welt | `IllegalArgumentException`: bei ungültiger Schrittweite |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void restart()` | Setzt die Vorschau auf Frame 0 mit demselben Seed deterministisch zurück. | – | – | – |
| `void play()` | Startet bzw. setzt die laufende Wiedergabe fort. | – | – | – |
| `void pause()` | Pausiert die laufende Wiedergabe. | – | – | – |
| `boolean isPlaying()` | Prüft, ob die Wiedergabe gerade läuft. | – | `true` bei aktiver Wiedergabe | – |
| `void setTimeScale(float timeScale)` | Setzt die Zeitlupe bzw. Wiedergabegeschwindigkeit. | `timeScale`: Faktor (&gt; 0, z. B. `0.25f` für Vierteltempo) | – | `IllegalArgumentException`: bei ungültigem Faktor |
| `float timeScale()` | Liefert die aktuelle Zeitskalierung. | – | Zeitfaktor | – |
| `void setLooping(boolean looping)` | Aktiviert oder deaktiviert den automatischen Neustart nach Ablauf des Effekts. | `looping`: Schleifenmodus | – | – |
| `boolean isLooping()` | Prüft, ob der Schleifenmodus aktiv ist. | – | `true` bei Schleife | – |
| `int tick(float deltaSeconds)` | Schreitet bei aktiver Wiedergabe um `deltaSeconds * timeScale` fort. | `deltaSeconds`: verstrichene Editor-Zeit in Sekunden (&ge; 0) | Anzahl simulierter Teilschritte | – |
| `VfxPreviewTransport.FrameSnapshot step()` | Führt genau einen deterministischen Einzelschritt aus (pausiert die Wiedergabe). | – | Momentaufnahme des erzeugten Frames | – |
| `int particleCount()` | Liefert die aktuelle Partikelzahl der Vorschau-Instanz. | – | lebende Partikel | – |
| `long frameIndex()` | Liefert den aktuellen Frame-Index. | – | Frame-Zähler | – |
| `float elapsedSeconds()` | Liefert die simulierte Gesamtzeit in Sekunden. | – | Sekunden | – |
| `long seed()` | Liefert den konfigurierten deterministischen Seed. | – | Seed | – |
| `VfxPreviewTransport.FrameSnapshot captureFrame()` | Erstellt eine Momentaufnahme der aktuellen Partikel-Render-Daten. | – | Snapshot des aktuellen Frames | – |

## `VfxPreviewTransport.FrameSnapshot`

```text
static final record VfxPreviewTransport.FrameSnapshot
```

Momentaufnahme eines Vorschau-Frames für Vergleiche und Inspektion.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `frameIndex` | `long` | laufende Frame-Nummer |
| `elapsedSeconds` | `float` | simulierte Gesamtzeit in Sekunden |
| `particleCount` | `int` | Anzahl lebender Partikel |
| `renderData` | `float[]` | gepackte Render-Daten (`x y z size r g b a` je Partikel) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FrameSnapshot(long frameIndex, float elapsedSeconds, int particleCount, float[] renderData)` | – | `frameIndex`<br>`elapsedSeconds`<br>`particleCount`<br>`renderData` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isIdenticalTo(VfxPreviewTransport.FrameSnapshot other)` | Prüft die exakte Gleichheit der Render-Daten und Zähler zweier Frames. | `other`: Vergleichs-Snapshot | `true`, wenn Frame-Index, Zeit, Partikelzahl und alle Render-Floats identisch sind | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long frameIndex()` | – | – | – | – |
| `float elapsedSeconds()` | – | – | – | – |
| `int particleCount()` | – | – | – | – |
| `float[] renderData()` | – | – | – | – |

## `VisemeMapper`

```text
final class VisemeMapper
```

Mundstellungen je Sprachaufnahme aus Text und Wort-Zeitstempeln (`#2790`). Die Wortanfänge werden unverändert übernommen; über die Länge der Aufnahme summiert sich deshalb keine Abweichung.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<VisemeMapper.Keyframe> map(String plain, List<ForcedAlignment.Word> words, String language)` | Berechnet die Kurve einer Aufnahme. | `plain`: Dialogtext ohne Auszeichnungen<br>`words`: Wort-Zeitstempel<br>`language`: Sprachcode, z. B. `de`, `en`, `ja` (Kana) | Schlüsselbilder nur bei Wechseln; leer, wenn Text und Wörter nicht zusammenpassen | – |
| `static String toJson(List<VisemeMapper.Keyframe> frames)` | Kurve als JSON. | `frames`: Schlüsselbilder | JSON | – |

## `VisemeMapper.Keyframe`

```text
static final record VisemeMapper.Keyframe
```

Ein Schlüsselbild.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `seconds` | `double` | Zeit ab Aufnahmebeginn |
| `viseme` | `VisemeMapper.Viseme` | Mundstellung ab dieser Zeit |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Keyframe(double seconds, VisemeMapper.Viseme viseme)` | – | `seconds`<br>`viseme` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double seconds()` | – | – | – | – |
| `VisemeMapper.Viseme viseme()` | – | – | – | – |

## `VisemeMapper.Viseme`

```text
static final enum VisemeMapper.Viseme
```

Mundstellungen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `A` | wie in „Vater“. |
| `E` | wie in „See“, auch ä. |
| `I` | wie in „nie“, auch y. |
| `O` | wie in „Ofen“, auch ö. |
| `U` | wie in „Uhr“, auch ü und w im Englischen. |
| `M` | geschlossene Lippen: m, b, p. |
| `REST` | Ruhe und übrige Konsonanten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VisemeMapper.Viseme[] values()` | – | – | – | – |
| `static VisemeMapper.Viseme valueOf(String name)` | – | `name` | – | – |

## `VisemeTrackEditor`

```text
final class VisemeTrackEditor
```

Editierbare Visem-Spur der Visual Timeline, synchron zur Voice-Spur (`#1305`). Alle Zeiten sind ganze Frames. Jede Änderung wird sofort an der aktuellen Scrub-Position erneut an das Lip-Sync-Rendering gemeldet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VisemeTrackEditor(int fps, Consumer<VisemeTrackEditor.Mouth> renderer)` | Erzeugt eine leere Spur. | `fps`: Frames je Sekunde<br>`renderer`: Lip-Sync-Rendering | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void load(LipSyncAnalyzer.BakedLipSync baked)` | Ersetzt die Spur durch automatisch erkannte Mundformen. | `baked`: Analyseergebnis mit gleicher Bildrate | – | – |
| `void put(VisemeTrackEditor.Block block)` | Fügt einen manuellen Block ein; überlappte Teile anderer Blöcke werden abgeschnitten. | `block`: neuer Block | – | – |
| `VisemeTrackEditor.Block move(VisemeTrackEditor.Block block, int start)` | Verschiebt einen Block. | `block`: vorhandener Block<br>`start`: neuer erster Frame | verschobener Block | – |
| `List<VisemeTrackEditor.Block> blocks()` | Blöcke in Zeitreihenfolge. | – | unveränderliche Kopie | – |
| `VisemeTrackEditor.Mouth sampleAt(double seconds)` | Mundform zu einer Voice-Position. | `seconds`: Position | Mundform, in Lücken `Mouth#CLOSED` | – |
| `void scrub(double seconds)` | Setzt die Scrub-Position und rendert. | `seconds`: Position | – | – |

## `VisemeTrackEditor.Block`

```text
static final record VisemeTrackEditor.Block
```

Ein Block auf der Spur.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `start` | `int` | erster Frame |
| `length` | `int` | Länge in Frames |
| `mouth` | `VisemeTrackEditor.Mouth` | Mundform |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Block(int start, int length, VisemeTrackEditor.Mouth mouth)` | Prüft die Grenzen. | `start`<br>`length`<br>`mouth` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int start()` | – | – | – | – |
| `int length()` | – | – | – | – |
| `VisemeTrackEditor.Mouth mouth()` | – | – | – | – |

## `VisemeTrackEditor.Mouth`

```text
static final enum VisemeTrackEditor.Mouth
```

Mundform.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CLOSED` | Geschlossen. |
| `HALF` | Halb offen. |
| `OPEN` | Offen. |
| `SMILE` | Lächeln. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VisemeTrackEditor.Mouth[] values()` | – | – | – | – |
| `static VisemeTrackEditor.Mouth valueOf(String name)` | – | `name` | – | – |

## `VisualLocDiff`

```text
final class VisualLocDiff
```

Vergleicht zwei Screenshots gleicher Größe und markiert abweichende Bereiche rot (`#2697`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<VisualLocDiff.Region> diff(Path source, Path target, Path marked)` | Markiert Unterschiede zweier Screenshots. | `source`: Screenshot der Quellsprache<br>`target`: Screenshot der Zielsprache<br>`marked`: Ziel für das markierte PNG, nur bei Abweichungen geschrieben | abweichende Bereiche | `IOException`: bei Lese- oder Schreibfehlern<br>`IllegalArgumentException`: wenn die Größen abweichen |

## `VisualLocDiff.Region`

```text
static final record VisualLocDiff.Region
```

Abweichender Bereich in Pixeln.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `int` | linke Kante |
| `y` | `int` | obere Kante |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Region(int x, int y, int width, int height)` | – | `x`<br>`y`<br>`width`<br>`height` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |

## `VisualNodeGraphEditor`

```text
final class VisualNodeGraphEditor
```

Visual No-Code Node-Graph Editor model supporting drag-and-drop label positioning, choice/jump linking, and lossless `.vjava` round-trip export that preserves manual `@->{ ... }<<` Java blocks character-for-character (`#1019`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VisualNodeGraphEditor()` | Creates a `VisualNodeGraphEditor`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VisualNodeGraphEditor.StoryGraph importFromSource(Path sourceFile, String vjavaSource)` | Imports a `.vjava` script source into a `StoryGraph`, preserving top-level declarations and every manual `@->{ ... }<<` Java block verbatim (`#1019`). | `sourceFile`: script file identifier for diagnostics<br>`vjavaSource`: raw `.vjava` script content (must not be `null`) | editable `StoryGraph` | – |
| `String exportToVJava(VisualNodeGraphEditor.StoryGraph graph)` | Generates clean, valid `.vjava` source from `graph` while keeping every preserved manual `@->{ ... }<<` Java block completely untouched (`#1019`). | `graph`: story graph to serialize (must not be `null`) | formatted `.vjava` script source text | – |

## `VisualNodeGraphEditor.ChoicePort`

```text
static final record VisualNodeGraphEditor.ChoicePort
```

Outgoing menu choice port on a story node.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `choiceText` | `String` | choice button text displayed to player |
| `targetLabel` | `String` | target label name linked from this port |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ChoicePort(String choiceText, String targetLabel)` | Validates choice text and target label. | `choiceText`<br>`targetLabel` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String choiceText()` | – | – | – | – |
| `String targetLabel()` | – | – | – | – |

## `VisualNodeGraphEditor.DialogueEntry`

```text
static final record VisualNodeGraphEditor.DialogueEntry
```

Editable visual dialogue entry inside a story node.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `speakerId` | `String` | optional speaker ID (nullable/blank for narrator) |
| `text` | `String` | dialogue line text |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DialogueEntry(String speakerId, String text)` | Normalizes optional strings. | `speakerId`<br>`text` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String speakerId()` | – | – | – | – |
| `String text()` | – | – | – | – |

## `VisualNodeGraphEditor.PreservedJavaBlock`

```text
static final record VisualNodeGraphEditor.PreservedJavaBlock
```

Verbatim manual source slice (especially `@->{ ... }<<` Java blocks) preserved untouched across visual graph import and re-export round-trips (`#1019`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `orderIndex` | `int` | zero-based statement order index inside the label |
| `rawCode` | `String` | exact verbatim block text |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PreservedJavaBlock(int orderIndex, String rawCode)` | Enforces non-null verbatim block text. | `orderIndex`<br>`rawCode` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int orderIndex()` | – | – | – | – |
| `String rawCode()` | – | – | – | – |

## `VisualNodeGraphEditor.StoryEdge`

```text
static final record VisualNodeGraphEditor.StoryEdge
```

Visual directed edge connecting two nodes on the StoryGraph canvas.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `fromLabel` | `String` | source node label |
| `toLabel` | `String` | target node label |
| `portLabel` | `String` | port description (`"jump"` or choice text) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StoryEdge(String fromLabel, String toLabel, String portLabel)` | – | `fromLabel`<br>`toLabel`<br>`portLabel` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String fromLabel()` | – | – | – | – |
| `String toLabel()` | – | – | – | – |
| `String portLabel()` | – | – | – | – |

## `VisualNodeGraphEditor.StoryGraph`

```text
static final class VisualNodeGraphEditor.StoryGraph
```

Mutable No-Code StoryGraph canvas holding prelude declarations (including top-level Java blocks) and placed `StoryNode`s.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StoryGraph(String preludeText)` | Creates an empty `StoryGraph`. | `preludeText`: top-level declarations/blocks prior to labels (preserved verbatim) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String getPreludeText()` | Returns the preserved top-level script prelude before the first `label`. | – | verbatim prelude string | – |
| `VisualNodeGraphEditor.StoryGraph putNode(VisualNodeGraphEditor.StoryNode node)` | Registers or replaces a node in the graph. | `node`: story node | `this` for fluent chaining | – |
| `VisualNodeGraphEditor.StoryNode addNode(String labelName, float canvasX, float canvasY)` | Creates and places a new No-Code story node on the canvas. | `labelName`: new unique label identifier<br>`canvasX`: X coordinate on editor canvas<br>`canvasY`: Y coordinate on editor canvas | created `StoryNode` | – |
| `VisualNodeGraphEditor.StoryNode moveNode(String labelName, float newX, float newY)` | Updates the 2D canvas coordinates of an existing node (Drag &amp; Drop move). | `labelName`: target node label<br>`newX`: new canvas X coordinate<br>`newY`: new canvas Y coordinate | updated `StoryNode` | – |
| `VisualNodeGraphEditor.StoryNode addDialogueLine(String labelName, String speakerId, String text)` | Appends a dialogue line to an existing node. | `labelName`: target node label<br>`speakerId`: optional speaker ID<br>`text`: dialogue text | updated `StoryNode` | – |
| `VisualNodeGraphEditor.StoryNode connectJump(String fromLabel, String toLabel)` | Connects a direct `jump` edge from `fromLabel` to `toLabel`. | `fromLabel`: source node label<br>`toLabel`: destination node label | updated source `StoryNode` | – |
| `VisualNodeGraphEditor.StoryNode addChoiceEdge(String fromLabel, String choiceText, String toLabel)` | Adds a branching menu choice edge from `fromLabel` to `toLabel`. | `fromLabel`: source node label<br>`choiceText`: menu button label shown to players<br>`toLabel`: destination node label | updated source `StoryNode` | – |
| `Map<String, VisualNodeGraphEditor.StoryNode> getNodes()` | Returns an immutable view of all nodes keyed by label name. | – | unmodifiable node map | – |
| `List<VisualNodeGraphEditor.StoryEdge> getEdges()` | Computes all outgoing directed visual edges across choices and jumps. | – | immutable list of `StoryEdge` | – |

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
