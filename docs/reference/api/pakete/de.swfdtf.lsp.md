# `de.swfdtf.lsp`

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `AnalysisDatabase`

```text
final class AnalysisDatabase
```

Abfragebasierte, Salsa-artige Analyse-Datenbank für vJava-Dateien (`#5225`). Modell: Eingaben sind die Dateitexte (plus die Dateimenge); jede Eingabe trägt die Revision ihrer letzten Änderung. Abgeleitete Abfragen (`QueryKind`) werden memoisiert und zeichnen beim Ausführen automatisch auf, welche Abfragen/Eingaben sie gelesen haben. Eine Änderung erhöht nur die globale Revision — Invalidierung geschieht lazy: Beim nächsten Zugriff prüft die Datenbank rekursiv, ob sich eine Abhängigkeit nach der letzten Verifikation geändert hat (`EventKind#VALIDATED` = wiederverwendet ohne Neuberechnung). Wird neu berechnet und ist das Ergebnis gleich dem alten, bleibt dessen Änderungsrevision erhalten (`EventKind#BACKDATED`, „Early Cutoff“) — abhängige Abfragen gelten dann als unverändert. Abfragen: `PARSE` (verlustfreier CST plus Kern-AST), `MODULE_INDEX` (Modulname → Datei), `MODULE_INTERFACE` (Schnittstelle einer Datei: Importe, Typen, Signaturen; Rümpfe vollständig annotierter Funktionen werden durch einen typgleichen Selbstaufruf ersetzt, Positionen ausgeblendet), `SYMBOLS`, `TYPES` (Typprüfung einer Datei gegen die Schnittstellen ihrer transitiven Importe) und `DIAGNOSTICS`. Deshalb invalidiert eine Rumpfänderung in einer Datei keine Typabfragen anderer Dateien: deren Schnittstellenabfrage wird zwar neu berechnet, aber zurückdatiert. Jeder Zugriff landet im Query-Trace. Die Datenbank ist über `synchronized` threadsicher (eine Revision zur Zeit).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AnalysisDatabase()` | Erzeugt eine leere Datenbank. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean setFileText(String file, String text)` | Setzt den Text einer Datei (neue Revision, falls sich etwas ändert). | `file`: Datei (Pfad oder URI)<br>`text`: Inhalt | `true`, wenn sich der Text geändert hat | – |
| `void applyEdit(String file, VJavaSyntaxTree.Edit edit)` | Wendet eine Textänderung an; der CST der Datei wird dabei inkrementell fortgeschrieben (`#5224`). | `file`: Datei<br>`edit`: Änderung | – | `IllegalArgumentException`: wenn die Datei unbekannt ist oder die Änderung außerhalb liegt |
| `void removeFile(String file)` | Entfernt eine Datei. | `file`: Datei | – | – |
| `String fileText(String file)` | Liefert den aktuellen Text einer Datei. | `file`: Datei | Text oder `null` | – |
| `Set<String> files()` | Liefert alle bekannten Dateien. | – | sortierte Dateien | – |
| `int memoCount()` | Anzahl der gespeicherten abgeleiteten Ergebnisse (Memos). | – | Anzahl der Memo-Einträge | – |
| `int evictColdMemos()` | Verwirft abgeleitete Ergebnisse, die in der aktuellen Revision nicht geprüft wurden (`#5264`). Eingaben (Dateitexte, Dateiliste) bleiben erhalten; ein verworfenes Ergebnis wird bei der nächsten Anfrage neu berechnet, abhängige Abfragen erkennen die Änderung über die Revision. | – | Anzahl der verworfenen Einträge | – |
| `long revision()` | Liefert die aktuelle Revision der Datenbank. | – | Revisionszähler, der mit jeder Änderung steigt | – |
| `AnalysisDatabase.ParsedFile parse(String file)` | Parse-Abfrage. | `file`: Datei | CST, Kern-AST und Syntaxdiagnosen | – |
| `Map<String, String> moduleIndex()` | Modulindex-Abfrage. | – | Modulname → Datei | – |
| `AnalysisDatabase.ModuleInterface moduleInterface(String file)` | Schnittstellen-Abfrage. | `file`: Datei | Schnittstelle | – |
| `List<AnalysisDatabase.Symbol> symbols(String file)` | Symbol-Abfrage. | `file`: Datei | Symbole in Quellreihenfolge | – |
| `AnalysisDatabase.TypeInfo types(String file)` | Typ-Abfrage. | `file`: Datei | Typen und Typdiagnosen | – |
| `List<AnalysisDatabase.Diagnostic> diagnostics(String file)` | Diagnose-Abfrage. | `file`: Datei | Syntax- und Typdiagnosen | – |
| `List<AnalysisDatabase.QueryEvent> trace()` | Liefert eine Kopie des Query-Traces. | – | Ereignisse in Zugriffsreihenfolge | – |
| `List<AnalysisDatabase.QueryEvent> traceSince(int mark)` | Liefert die Trace-Ereignisse ab einer Marke. | `mark`: frühere `trace().size()` | Ereignisse ab der Marke | – |
| `void clearTrace()` | Leert den Query-Trace. | – | – | – |

## `AnalysisDatabase.Diagnostic`

```text
static final record AnalysisDatabase.Diagnostic
```

Diagnose mit 1-basierter Position (`0` = unbekannt).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `severity` | `AnalysisDatabase.Severity` | Schweregrad |
| `code` | `String` | Code (z. B. `SYNTAX`, `TYPE_MISMATCH`) |
| `message` | `String` | Meldung |
| `line` | `int` | Zeile |
| `column` | `int` | Spalte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Diagnostic(AnalysisDatabase.Severity severity, String code, String message, int line, int column)` | – | `severity`<br>`code`<br>`message`<br>`line`<br>`column` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `AnalysisDatabase.Severity severity()` | – | – | – | – |
| `String code()` | – | – | – | – |
| `String message()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `int column()` | – | – | – | – |

## `AnalysisDatabase.EventKind`

```text
static final enum AnalysisDatabase.EventKind
```

Ereignisart im Query-Trace.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CACHED` | Bereits in der aktuellen Revision verifiziert (Memo-Treffer). |
| `VALIDATED` | Abhängigkeiten geprüft und unverändert: wiederverwendet ohne Neuberechnung. |
| `BACKDATED` | Neu berechnet, Ergebnis gleich dem alten: Änderungsrevision bleibt erhalten. |
| `EXECUTED` | Neu berechnet mit neuem Ergebnis. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AnalysisDatabase.EventKind[] values()` | – | – | – | – |
| `static AnalysisDatabase.EventKind valueOf(String name)` | – | `name` | – | – |

## `AnalysisDatabase.ModuleInterface`

```text
static final record AnalysisDatabase.ModuleInterface
```

Schnittstelle einer Datei. Gleichheit nur über Modulname, Importe und positionsfreien Fingerabdruck.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `module` | `String` | Modulname oder `null` |
| `imports` | `List<String>` | importierte Module |
| `fingerprint` | `String` | positionsfreier Fingerabdruck der Schnittstelle |
| `stub` | `VJavaCoreAst.ModuleUnit` | Stellvertreter-Einheit für die Typprüfung abhängiger Dateien |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ModuleInterface(String module, List<String> imports, String fingerprint, VJavaCoreAst.ModuleUnit stub)` | Kopiert die Liste. | `module`: Modulname<br>`imports`: Importe<br>`fingerprint`: Fingerabdruck<br>`stub`: Stellvertreter-Einheit | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean equals(Object o)` | – | `o` | – | – |
| `int hashCode()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `String module()` | – | – | – | – |
| `List<String> imports()` | – | – | – | – |
| `String fingerprint()` | – | – | – | – |
| `VJavaCoreAst.ModuleUnit stub()` | – | – | – | – |

## `AnalysisDatabase.ParsedFile`

```text
static final record AnalysisDatabase.ParsedFile
```

Ergebnis der Parse-Abfrage.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `String` | Datei |
| `syntax` | `VJavaSyntaxTree` | verlustfreier CST |
| `unit` | `VJavaCoreAst.ModuleUnit` | Kern-AST oder `null` bei Syntaxfehler |
| `diagnostics` | `List<AnalysisDatabase.Diagnostic>` | Syntaxdiagnosen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ParsedFile(String file, VJavaSyntaxTree syntax, VJavaCoreAst.ModuleUnit unit, List<AnalysisDatabase.Diagnostic> diagnostics)` | Kopiert die Liste. | `file`: Datei<br>`syntax`: CST<br>`unit`: Kern-AST<br>`diagnostics`: Diagnosen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String file()` | – | – | – | – |
| `VJavaSyntaxTree syntax()` | – | – | – | – |
| `VJavaCoreAst.ModuleUnit unit()` | – | – | – | – |
| `List<AnalysisDatabase.Diagnostic> diagnostics()` | – | – | – | – |

## `AnalysisDatabase.QueryEvent`

```text
static final record AnalysisDatabase.QueryEvent
```

Eintrag im Query-Trace.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `revision` | `long` | Revision des Zugriffs |
| `key` | `AnalysisDatabase.QueryKey` | Abfrage |
| `kind` | `AnalysisDatabase.EventKind` | Ereignisart |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QueryEvent(long revision, AnalysisDatabase.QueryKey key, AnalysisDatabase.EventKind kind)` | – | `revision`<br>`key`<br>`kind` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long revision()` | – | – | – | – |
| `AnalysisDatabase.QueryKey key()` | – | – | – | – |
| `AnalysisDatabase.EventKind kind()` | – | – | – | – |

## `AnalysisDatabase.QueryKey`

```text
static final record AnalysisDatabase.QueryKey
```

Schlüssel einer Abfrage.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `AnalysisDatabase.QueryKind` | Abfrageart |
| `file` | `String` | Datei oder `null` bei globalen Abfragen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QueryKey(AnalysisDatabase.QueryKind kind, String file)` | – | `kind`<br>`file` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `AnalysisDatabase.QueryKind kind()` | – | – | – | – |
| `String file()` | – | – | – | – |

## `AnalysisDatabase.QueryKind`

```text
static final enum AnalysisDatabase.QueryKind
```

Art einer Abfrage.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TEXT` | Eingabe: Dateitext. |
| `FILE_SET` | Eingabe: Dateimenge. |
| `PARSE` | CST und Kern-AST einer Datei. |
| `MODULE_INDEX` | Modulname → Datei über alle Dateien. |
| `MODULE_INTERFACE` | Schnittstelle (Signaturen) einer Datei. |
| `SYMBOLS` | Dokumentsymbole einer Datei. |
| `TYPES` | Typen und Typdiagnosen einer Datei. |
| `DIAGNOSTICS` | Alle Diagnosen einer Datei. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AnalysisDatabase.QueryKind[] values()` | – | – | – | – |
| `static AnalysisDatabase.QueryKind valueOf(String name)` | – | `name` | – | – |

## `AnalysisDatabase.Severity`

```text
static final enum AnalysisDatabase.Severity
```

Schweregrad einer Diagnose.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ERROR` | Fehler. |
| `WARNING` | Warnung. |
| `HINT` | Unaufdringlicher Hinweis (Stil, Stimme). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AnalysisDatabase.Severity[] values()` | – | – | – | – |
| `static AnalysisDatabase.Severity valueOf(String name)` | – | `name` | – | – |

## `AnalysisDatabase.Symbol`

```text
static final record AnalysisDatabase.Symbol
```

Dokumentsymbol.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `kind` | `String` | Art (`label`, `function`, `record`, `enum`, `variable`, `define`, `module`) |
| `line` | `int` | 1-basierte Zeile |
| `column` | `int` | 1-basierte Spalte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Symbol(String name, String kind, int line, int column)` | – | `name`<br>`kind`<br>`line`<br>`column` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String kind()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `int column()` | – | – | – | – |

## `AnalysisDatabase.TypeInfo`

```text
static final record AnalysisDatabase.TypeInfo
```

Ergebnis der Typabfrage.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `module` | `String` | Modulname oder `null` |
| `types` | `Map<String, String>` | Top-Level-Name → angezeigter Typ |
| `diagnostics` | `List<AnalysisDatabase.Diagnostic>` | Typdiagnosen dieser Datei |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TypeInfo(String module, Map<String, String> types, List<AnalysisDatabase.Diagnostic> diagnostics)` | Kopiert die Sammlungen. | `module`: Modulname<br>`types`: Typen<br>`diagnostics`: Diagnosen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String module()` | – | – | – | – |
| `Map<String, String> types()` | – | – | – | – |
| `List<AnalysisDatabase.Diagnostic> diagnostics()` | – | – | – | – |

## `ChangeSignatureRefactor`

```text
final class ChangeSignatureRefactor
```

Change-Signature-Refactoring (`#5277`) für `def`-Funktionen und Labels mit Parametern: ändert Reihenfolge, Namen und Defaults der Parameter, fügt Parameter hinzu oder entfernt sie und passt alle Aufrufstellen im Arbeitsbereich an. Aufrufstellen sind `f(…)` in der Definitionsdatei und in Dateien, die `f` per `from m import f [as g]` importieren, `q.f(…)` bei `import m [as q]` sowie `call l(…)` bei Labels. Jede Aufrufstelle wird vollständig positional neu geschrieben: nicht angegebene Argumente werden mit dem alten Default ausgefüllt, neue Parameter mit ihrem Default belegt, benannte Argumente aufgelöst. Dadurch bleibt die Semantik auch dort erhalten, wo die Sprache keine Defaults kennt; in der Signatur selbst stehen Defaults nur bei Labels und bei `def`s, die bereits Defaults verwenden. Parameterumbenennungen ziehen alle Verwendungen im Rumpf nach. Verweigert wird bei unpassenden Aufrufstellen, entfallenden Argumenten mit Seiteneffekt, Namenskonflikten und wenn das Ergebnis mehr Fehler (Syntax, Typen) hätte als das Original.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ChangeSignatureRefactor(AnalysisDatabase db)` | Erzeugt das Refactoring. | `db`: Analyse-Datenbank | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `RefactoringResult change(String file, int offset, List<ChangeSignatureRefactor.ParamSpec> specs)` | Ändert die Signatur der Funktion oder des Labels am Offset. | `file`: Datei<br>`offset`: Offset im Namen der Deklaration oder einer Aufrufstelle<br>`specs`: neue Parameterliste | Ergebnis mit Änderung (mehrere Dateien möglich) oder Verweigerungsgrund | – |

## `ChangeSignatureRefactor.ParamSpec`

```text
static final record ChangeSignatureRefactor.ParamSpec
```

Wunsch für einen Parameter der neuen Signatur.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `oldName` | `String` | Name des bisherigen Parameters oder `null` bei einem neuen Parameter |
| `name` | `String` | neuer Name |
| `type` | `String` | neue Typannotation (ohne Doppelpunkt) oder `null` für „unverändert“ |
| `defaultValue` | `String` | Default-Ausdruck; `null` = unverändert (neu: keiner), leer = Default entfernen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ParamSpec(String oldName, String name, String type, String defaultValue)` | – | `oldName`<br>`name`<br>`type`<br>`defaultValue` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ChangeSignatureRefactor.ParamSpec keep(String name)` | Behält einen Parameter unverändert. | `name`: Name | Wunsch | – |
| `static ChangeSignatureRefactor.ParamSpec rename(String oldName, String newName)` | Benennt einen Parameter um. | `oldName`: bisheriger Name<br>`newName`: neuer Name | Wunsch | – |
| `static ChangeSignatureRefactor.ParamSpec added(String name, String defaultValue)` | Fügt einen neuen Parameter mit Default hinzu. | `name`: Name<br>`defaultValue`: Default-Ausdruck, der an bestehenden Aufrufstellen eingesetzt wird | Wunsch | – |
| `static ChangeSignatureRefactor.ParamSpec withDefault(String name, String defaultValue)` | Ändert den Default eines bestehenden Parameters. | `name`: Name<br>`defaultValue`: neuer Default-Ausdruck | Wunsch | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String oldName()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `String type()` | – | – | – | – |
| `String defaultValue()` | – | – | – | – |

## `CodeActionProvider`

```text
final class CodeActionProvider
```

Code-Actions und Quickfixes (`#5237`): undefinierte Labels anlegen, Tippfehler korrigieren und fehlende `from … import …`-Zeilen ergänzen — jeweils als `LspWorkspaceEdit`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `UNDEFINED_LABEL` | `String` | `"UNDEFINED_LABEL"` | Diagnosecode für Sprünge auf unbekannte Labels. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CodeActionProvider(AnalysisDatabase db)` | Erzeugt den Provider. | `db`: Analyse-Datenbank | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<CodeActionProvider.Problem> undefinedLabels(String file)` | Liefert Sprünge auf Labels, die keine Workspace-Datei definiert. | `file`: Datei | Probleme in Quellreihenfolge | – |
| `List<CodeActionProvider.Action> codeActions(String file, int start, int end)` | `textDocument/codeAction` für einen Bereich. | `file`: Datei<br>`start`: Bereichsbeginn<br>`end`: Bereichsende | Quickfixes | – |

## `CodeActionProvider.Action`

```text
static final record CodeActionProvider.Action
```

Ein Quickfix.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `title` | `String` | Titel |
| `edit` | `LspWorkspaceEdit` | Änderung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Action(String title, LspWorkspaceEdit edit)` | – | `title`<br>`edit` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String title()` | – | – | – | – |
| `LspWorkspaceEdit edit()` | – | – | – | – |

## `CodeActionProvider.Problem`

```text
static final record CodeActionProvider.Problem
```

Ein ungelöster Name.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `code` | `String` | Diagnosecode |
| `name` | `String` | Name |
| `offset` | `int` | Offset |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Problem(String code, String name, int offset)` | – | `code`<br>`name`<br>`offset` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String code()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `int offset()` | – | – | – | – |

## `DebugTarget`

```text
interface DebugTarget extends AutoCloseable
```

Laufende Skriptumgebung, an die der `VJavaDebugAdapter` angeschlossen ist (`#5279`). Implementierungen bestimmen, auf welchem Thread die Laufzeit arbeitet: In der Engine ist das der Engine-Thread (die Studio-Bridge reicht Aufgaben dorthin weiter), im `HeadlessDebugTarget` ein eigener Thread.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ScriptRuntime runtime()` | Liefert die Laufzeit, die debuggt wird. | – | Laufzeit | – |
| `ScriptDebugger debugger()` | Liefert den mit der Laufzeit verbundenen Debugger. | – | Debugger, bereits an `runtime()` angehängt | – |
| `void execute(Runnable task)` | Führt Code auf dem Thread der Laufzeit aus und kehrt zurück, wenn er fertig ist. | `task`: Aufgabe | – | – |
| `boolean autoAdvance()` | Gibt an, ob der Adapter die Laufzeit selbst durch Dialoge, Menüs und Pausen treiben muss. Eine laufende Engine treibt sie selbst (`false`); das `HeadlessDebugTarget` nicht. | – | `true`, wenn der Adapter nach jedem Fortsetzen Dialoge automatisch weiterschalten soll | – |
| `void startScript(String entryLabel)` | Startet die Skriptausführung bei Bedarf (nur für Ziele, die nicht schon laufen). | `entryLabel`: Startlabel oder `null` für das Projektstandardlabel | – | – |
| `void close()` | – | – | – | – |

## `DocumentStore`

```text
final class DocumentStore
```

Hält den Text und die Version jedes geöffneten Dokuments und übersetzt `didChange`-Änderungen mit Range-Angaben (UTF-16-Positionen) in Offset-Edits, die der `AnalysisDatabase` inkrementell übergeben werden. Veraltete Versionen werden abgelehnt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DocumentStore()` | Erzeugt einen leeren Dokumentspeicher. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void open(String uri, int version, String text)` | Öffnet ein Dokument. | `uri`: Dokument-URI<br>`version`: Version beim Öffnen<br>`text`: Text | – | – |
| `void close(String uri)` | Schließt ein Dokument. | `uri`: Dokument-URI | – | – |
| `String text(String uri)` | Liefert den aktuellen Text. | `uri`: Dokument-URI | Text oder `null`, wenn das Dokument nicht geöffnet ist | – |
| `int version(String uri)` | Liefert die aktuelle Version. | `uri`: Dokument-URI | Version oder `-1`, wenn das Dokument nicht geöffnet ist | – |
| `List<VJavaSyntaxTree.Edit> change(String uri, int version, List<DocumentStore.Change> changes)` | Wendet Änderungen in der Reihenfolge an und liefert die dazugehörigen Offset-Edits. | `uri`: Dokument-URI<br>`version`: neue Version, muss größer als die aktuelle sein<br>`changes`: Änderungen | Edits, die dieselbe Änderung auf einem Analyse-Text ausdrücken | `IllegalStateException`: wenn das Dokument nicht geöffnet ist<br>`IllegalArgumentException`: bei veralteter Version oder ungültiger Position |

## `DocumentStore.Change`

```text
static final record DocumentStore.Change
```

Eine Änderung aus `didChange`. Ohne Range (`full(String)`) ersetzt sie den gesamten Text.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `startLine` | `int` | 0-basierte Startzeile, `-1` für eine Vollersetzung |
| `startCharacter` | `int` | UTF-16-Startspalte |
| `endLine` | `int` | 0-basierte Endzeile |
| `endCharacter` | `int` | UTF-16-Endspalte |
| `text` | `String` | eingefügter Text |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Change(int startLine, int startCharacter, int endLine, int endCharacter, String text)` | – | `startLine`<br>`startCharacter`<br>`endLine`<br>`endCharacter`<br>`text` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DocumentStore.Change full(String text)` | Erzeugt eine Vollersetzung. | `text`: neuer Gesamttext | Änderung ohne Range | – |
| `static DocumentStore.Change range(int startLine, int startCharacter, int endLine, int endCharacter, String text)` | Erzeugt eine Range-Änderung. | `startLine`: Startzeile (0-basiert)<br>`startCharacter`: Startspalte (UTF-16)<br>`endLine`: Endzeile (0-basiert)<br>`endCharacter`: Endspalte (UTF-16)<br>`text`: eingefügter Text | Änderung mit Range | – |
| `boolean isFull()` | Prüft, ob die Änderung den gesamten Text ersetzt. | – | `true` bei Vollersetzung | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int startLine()` | – | – | – | – |
| `int startCharacter()` | – | – | – | – |
| `int endLine()` | – | – | – | – |
| `int endCharacter()` | – | – | – | – |
| `String text()` | – | – | – | – |

## `EmbeddingCodeSearch`

```text
final class EmbeddingCodeSearch
```

Semantische Suche über Skripte und Dialoge (`#5403`) mit lokalem Vektorindex. Jede Szene (Label oder `scene`-Abschnitt) wird als dünn besetzter Vektor aus Wortstämmen, Begriffsfeldern und Figurennamen eingebettet (TF-IDF, Kosinus). Die Begriffsfelder sind ein festes deutsches Lexikon; es handelt sich nicht um gelernte Embeddings, Umschreibungen außerhalb des Lexikons werden daher nicht erkannt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `METHOD` | `String` | `"vjava/semanticSearch"` | JSON-RPC-Methode der Suche. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static EmbeddingCodeSearch index(Map<String, String> sources)` | Baut den Index. | `sources`: Skripte je Bezeichner | Index | – |
| `List<EmbeddingCodeSearch.Hit> search(String query, int limit)` | Sucht die ähnlichsten Szenen. | `query`: Anfrage in natürlicher Sprache<br>`limit`: höchste Anzahl | Treffer, beste zuerst | – |

## `EmbeddingCodeSearch.Hit`

```text
static final record EmbeddingCodeSearch.Hit
```

Ein Treffer.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `String` | Dateibezeichner |
| `line` | `int` | 0-basierte erste Zeile der Szene |
| `score` | `double` | Kosinus-Ähnlichkeit |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Hit(String file, int line, double score)` | – | `file`<br>`line`<br>`score` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String file()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `double score()` | – | – | – | – |

## `ExtractFunctionRefactor`

```text
final class ExtractFunctionRefactor
```

Extract-Function-Refactoring (`#5274`): zieht vollständige Anweisungen aus einem `def`-Rumpf in eine neue Top-Level-Funktion. Parameter sind alle Variablen des umschließenden Gültigkeitsbereichs, die die Auswahl liest oder zuweist. Rückgabewerte sind die in der Auswahl zugewiesenen äußeren `var`s und die in der Auswahl deklarierten Namen, die danach noch gebraucht werden: ein Wert wird direkt zurückgegeben, mehrere als Tupel und an der Aufrufstelle per `match` wieder aufgeteilt. Endet die Auswahl mit `return` (alle Pfade kehren zurück), wird der Aufruf selbst zurückgegeben. Abgelehnt werden: unvollständige Anweisungen, vorzeitiges `return` in der Mitte, Aufrufe lokaler Funktionen des Rumpfes, schreibende Closures auf äußere Variablen, Namenskonflikte sowie Ergebnisse, die mehr Fehler als das Original hätten (Typprüfung). Parameter erhalten die Typannotation des Originals; ohne Annotation bleibt der Typ der Inferenz überlassen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ExtractFunctionRefactor(AnalysisDatabase db)` | Erzeugt das Refactoring. | `db`: Analyse-Datenbank | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `RefactoringResult extract(String file, int start, int end, String name)` | Extrahiert die Anweisungen im Bereich in eine neue Funktion. | `file`: Datei<br>`start`: Beginn der Auswahl (Leerraum am Rand ist erlaubt)<br>`end`: Ende der Auswahl (exklusiv)<br>`name`: Name der neuen Funktion | Ergebnis mit Änderung oder Verweigerungsgrund | – |

## `FormattingProvider`

```text
final class FormattingProvider
```

`formatting`, `rangeFormatting` und `onTypeFormatting` (`#5238`) auf Basis des Engine-Formatters `VJavaScriptFormatter`. Der Formatter ändert nur Leerraum; seine Ausgabe wird zeilenweise dem Original zugeordnet und in minimale Änderungen zerlegt. Bei Bereichsanfragen werden nur Änderungen geliefert, die vollständig im Bereich liegen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FormattingProvider()` | Erzeugt den Provider. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<LspWorkspaceEdit.TextEdit> formatting(String text)` | Formatiert das ganze Dokument. | `text`: Dokument | minimale Änderungen | – |
| `List<LspWorkspaceEdit.TextEdit> rangeFormatting(String text, int start, int end)` | Formatiert einen Bereich. | `text`: Dokument<br>`start`: Bereichsbeginn (inklusiv)<br>`end`: Bereichsende (exklusiv) | Änderungen, die ausschließlich Zeichen in `[start, end)` betreffen | – |
| `List<LspWorkspaceEdit.TextEdit> onTypeFormatting(String text, int offset)` | `onTypeFormatting` nach einem Zeilenumbruch: formatiert die abgeschlossene Zeile. | `text`: Dokument<br>`offset`: Cursor direkt hinter dem Umbruch | Änderungen innerhalb der vorherigen Zeile | – |

## `HeadlessDebugTarget`

```text
final class HeadlessDebugTarget implements DebugTarget
```

`DebugTarget` mit eigener Laufzeit auf einem Einzel-Thread, ohne Fenster und GPU (`#5279`). Das Ziel liest ein vJava-Projekt, legt eine `ScriptRuntime` an und treibt sie so, wie es ein Spieler täte: Dialoge werden weitergeschaltet, Menüs wählen die erste mögliche Option, Eingaben liefern „Player“.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HeadlessDebugTarget(Path projectRoot)` | Öffnet das Projekt im Verzeichnis. | `projectRoot`: Projektverzeichnis mit den `.vjava`-Dateien | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ScriptRuntime runtime()` | – | – | – | – |
| `ScriptDebugger debugger()` | – | – | – | – |
| `void execute(Runnable task)` | – | `task` | – | – |
| `boolean autoAdvance()` | – | – | – | – |
| `void startScript(String entryLabel)` | – | `entryLabel` | – | – |
| `void close()` | – | – | – | – |

## `JsonRpcConnection`

```text
final class JsonRpcConnection implements AutoCloseable
```

JSON-RPC-2.0-Verbindung mit LSP-Basisprotokoll-Framing (`Content-Length`-Header, `\r\n\r\n`, UTF-8-JSON-Rumpf) über beliebige Byte-Streams (`#5222`). Reines Java plus Gson; Schreiben ist synchronisiert, Lesen erfolgt von genau einem Thread.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PARSE_ERROR` | `int` | `-32700` | JSON-RPC: ungültiges JSON. |
| `INVALID_REQUEST` | `int` | `-32600` | JSON-RPC: ungültige Anfrage. |
| `METHOD_NOT_FOUND` | `int` | `-32601` | JSON-RPC: unbekannte Methode. |
| `INVALID_PARAMS` | `int` | `-32602` | JSON-RPC: ungültige Parameter. |
| `INTERNAL_ERROR` | `int` | `-32603` | JSON-RPC: interner Fehler. |
| `SERVER_NOT_INITIALIZED` | `int` | `-32002` | LSP: Server noch nicht initialisiert. |
| `REQUEST_CANCELLED` | `int` | `-32800` | LSP: Anfrage per `$/cancelRequest` abgebrochen (`#5261`). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `JsonRpcConnection(InputStream in, OutputStream out)` | Erzeugt eine Verbindung. | `in`: Eingabestrom<br>`out`: Ausgabestrom | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `JsonRpcConnection.Message read()` | Liest die nächste Nachricht. | – | Nachricht oder `null` am Stromende | `IOException`: bei Lesefehlern oder fehlerhaftem Header |
| `void write(JsonObject message)` | Schreibt eine Nachricht mit `Content-Length`-Header. | `message`: Nachrichtenobjekt (ohne `jsonrpc` wird `"2.0"` ergänzt) | – | `IOException`: bei Schreibfehlern |
| `void request(int id, String method, JsonElement params)` | Sendet eine Anfrage. | `id`: Anfrage-ID<br>`method`: Methode<br>`params`: Parameter oder `null` | – | `IOException`: bei Schreibfehlern |
| `void notify(String method, JsonElement params)` | Sendet eine Benachrichtigung. | `method`: Methode<br>`params`: Parameter oder `null` | – | `IOException`: bei Schreibfehlern |
| `void respond(JsonElement id, JsonElement result)` | Sendet eine Erfolgsantwort. | `id`: Anfrage-ID<br>`result`: Ergebnis (`null` wird als JSON-`null` gesendet) | – | `IOException`: bei Schreibfehlern |
| `void error(JsonElement id, int code, String message)` | Sendet eine Fehlerantwort. | `id`: Anfrage-ID (`null` → JSON-`null`)<br>`code`: Fehlercode<br>`message`: Meldung | – | `IOException`: bei Schreibfehlern |
| `void close()` | – | – | – | `IOException` |

## `JsonRpcConnection.Message`

```text
static final record JsonRpcConnection.Message
```

Gelesene Nachricht.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `json` | `JsonObject` | Nachrichtenobjekt oder `null` bei Parse-Fehler |
| `parseError` | `String` | Fehlermeldung bei ungültigem JSON, sonst `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Message(JsonObject json, String parseError)` | – | `json`<br>`parseError` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `JsonObject json()` | – | – | – | – |
| `String parseError()` | – | – | – | – |

## `LabelRefactorings`

```text
final class LabelRefactorings
```

Extract-Label- und Inline-Label-Refactoring (`#5275`). Extract Label: verschiebt vollständige Anweisungen eines Labels in ein neues Label und ersetzt sie durch `call neu`. Der Story-Ablauf bleibt gleich, solange die Auswahl den Kontrollfluss nicht verlässt; deshalb werden Auswahlen mit `jump`, `return`, Menü-Sprüngen (`->`), `local`-Variablen (an die Aufruftiefe gebunden) und Verwendungen von Label-Parametern abgelehnt. Ein Label endet ohne `return` implizit mit der Rückkehr zum Aufrufer, daher braucht das neue Label keinen Abschluss. Inline Label: ersetzt jeden `call name` durch den Rumpf des kleinen Labels (höchstens `{@value #MAX_INLINE_STATEMENTS}` Anweisungen, ein abschließendes bloßes `return` entfällt) und löscht das Label. Verweigert wird, wenn das Label noch anders als per `call` ohne Argumente referenziert wird (`jump`, Menü-Sprung, Screen-Aktion, String), Parameter hat, sich selbst aufruft oder Kontrollfluss (`jump`, `->`, mittleres `return`) bzw. `local` enthält.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_INLINE_STATEMENTS` | `int` | `8` | Obergrenze der Anweisungen eines Labels, das noch als „klein“ gilt. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LabelRefactorings(AnalysisDatabase db)` | Erzeugt die Refactorings. | `db`: Analyse-Datenbank | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `RefactoringResult extractLabel(String file, int start, int end, String newLabel)` | Verschiebt Anweisungen eines Labels in ein neues Label. | `file`: Datei<br>`start`: Beginn der Auswahl<br>`end`: Ende der Auswahl (exklusiv)<br>`newLabel`: Name des neuen Labels | Ergebnis mit Änderung oder Verweigerungsgrund | – |
| `RefactoringResult inlineLabel(String labelName)` | Ersetzt alle `call`-Stellen eines kleinen Labels durch dessen Rumpf und löscht das Label. | `labelName`: Name des Labels | Ergebnis mit Änderung oder Verweigerungsgrund | – |

## `LiveValueOverlay`

```text
final class LiveValueOverlay
```

Live-Werte aus dem laufenden Spiel (`#5418`): merkt sich je Skriptzeile die bei jedem Durchlauf sichtbaren Variablenwerte als Zeitachse und liefert sie als LSP-Inlay-Hints. Anschluss über `attach(ScriptRuntime)` und `VJavaLanguageServer#liveValues(LiveValueOverlay)` im selben Prozess.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LiveValueOverlay()` | Erzeugt ein leeres Overlay. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void attach(ScriptRuntime runtime)` | Beobachtet die Ausführung einer Laufzeit. | `runtime`: Laufzeit des Spiels | – | – |
| `void onUpdate(Runnable listener)` | Registriert einen Rückruf nach jedem aufgezeichneten Durchlauf. | `listener`: Rückruf | – | – |
| `List<LiveValueOverlay.Sample> timeline(Path file, int line)` | Liefert die Zeitachse einer Zeile. | `file`: Skriptdatei<br>`line`: Zeile (1-basiert) | Durchläufe, älteste zuerst | – |

## `LiveValueOverlay.Sample`

```text
static final record LiveValueOverlay.Sample
```

Ein Durchlauf einer Zeile.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sequence` | `long` | laufende Nummer über alle Zeilen (Zeitachse) |
| `values` | `Map<String, String>` | Variablenname zu Wert nach Ausführung der Zeile |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Sample(long sequence, Map<String, String> values)` | – | `sequence`<br>`values` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long sequence()` | – | – | – | – |
| `Map<String, String> values()` | – | – | – | – |

## `LspSettings`

```text
final class LspSettings
```

Benutzereinstellungen des Sprachservers aus dem Abschnitt `vjava` der Client-Konfiguration (`#5263`). Unterstützt werden Diagnose-Schweregrade je Code (`diagnostics`), die Einrückungsbreite des Formatters (`formatter.indentSize`) und Feature-Schalter (`features`). Ungültige Werte werden ignoriert, damit eine fehlerhafte Einstellung den Server nicht stoppt. Jede Aktualisierung erhöht `version()`, damit abhängige Ergebnisse (z. B. Result-IDs der Pull-Diagnosen) erkennen, dass sie veraltet sind.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SEVERITIES` | `Set<String>` | – | Gültige Schweregrade für Diagnose-Überschreibungen. |
| `DEFAULT_INDENT` | `int` | `4` | Vorgabe für die Einrückungsbreite des Formatters. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LspSettings()` | Erzeugt Einstellungen mit den Vorgabewerten. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void update(JsonObject section)` | Übernimmt den Abschnitt `vjava` einer Konfiguration. Nicht angegebene Werte bleiben unverändert; ungültige Werte werden übersprungen. | `section`: Konfigurationsobjekt des Abschnitts `vjava`; `null` wird ignoriert | – | – |
| `String severityOf(String code, String fallback)` | Liefert den konfigurierten Schweregrad eines Diagnosecodes. | `code`: Diagnosecode<br>`fallback`: Schweregrad ohne Überschreibung | Schweregrad, z. B. `"warning"` oder `"off"` | – |
| `int indentSize()` | Liefert die Einrückungsbreite des Formatters. | – | Anzahl Leerzeichen je Einrückungsebene | – |
| `boolean feature(String name, boolean fallback)` | Liefert einen Feature-Schalter. | `name`: Name des Features<br>`fallback`: Vorgabe, wenn der Schalter nicht gesetzt ist | Schalterstellung | – |
| `long version()` | Liefert die Anzahl der übernommenen Aktualisierungen. | – | Versionsnummer, beginnend bei 0 | – |

## `LspTraceRecorder`

```text
final class LspTraceRecorder
```

Opt-in-Telemetrie der Server-Performance (`#5328`): zeichnet Anfrage-Latenzen und verschachtelte Query-Spans auf und exportiert sie im Chrome-Trace-Event-Format (`traceEvents`, Phase `X`). Standardmäßig ist der Recorder aus; dann kostet `begin(String)` praktisch nichts. Verschachtelung entsteht über die Zeitintervalle pro Thread: ein inneres Span liegt innerhalb des äußeren, und `depth` gibt die Tiefe an. Die Datei lässt sich in `chrome://tracing` oder Perfetto öffnen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LspTraceRecorder()` | Erzeugt einen ausgeschalteten Recorder. | – | – |
| `LspTraceRecorder(boolean enabled)` | Erzeugt einen Recorder. | `enabled`: `true`, um sofort aufzuzeichnen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setEnabled(boolean enabled)` | Schaltet die Aufzeichnung ein oder aus. | `enabled`: `true`, um aufzuzeichnen | – | – |
| `boolean enabled()` | Liefert, ob die Aufzeichnung aktiv ist. | – | `true` bei aktiver Aufzeichnung | – |
| `LspTraceRecorder.Span begin(String name)` | Startet ein Span; mit `try`-Ressource verwenden. | `name`: Name des Spans | Span (bei ausgeschaltetem Recorder ein wirkungsloses Span) | – |
| `List<LspTraceRecorder.Event> events()` | Liefert eine Momentaufnahme aller abgeschlossenen Spans in Abschlussreihenfolge. | – | Kopie der Ereignisliste | – |
| `void clear()` | Verwirft alle aufgezeichneten Spans. | – | – | – |
| `JsonObject toChromeTrace()` | Exportiert die Spans im Chrome-Trace-Event-Format. | – | JSON-Objekt mit `traceEvents` und `displayTimeUnit` | – |
| `String toChromeTraceJson()` | Liefert die Trace-Datei als Text, wie sie in `chrome://tracing` geladen wird. | – | JSON-Text | – |
| `String summary()` | Formatiert eine Zusammenfassung der Latenzen je Span-Name (Anzahl, Summe und Maximum in Mikrosekunden). | – | eine Zeile je Name | – |

## `LspTraceRecorder.Event`

```text
static final record LspTraceRecorder.Event
```

Ein abgeschlossenes Span.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name des Spans (z. B. eine LSP-Methode) |
| `startMicros` | `long` | Startzeit in Mikrosekunden relativ zum Recorder |
| `durationMicros` | `long` | Dauer in Mikrosekunden |
| `threadId` | `long` | Thread-Kennung |
| `depth` | `int` | Verschachtelungstiefe im Thread (0 = äußerstes Span) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Event(String name, long startMicros, long durationMicros, long threadId, int depth)` | – | `name`<br>`startMicros`<br>`durationMicros`<br>`threadId`<br>`depth` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `long startMicros()` | – | – | – | – |
| `long durationMicros()` | – | – | – | – |
| `long threadId()` | – | – | – | – |
| `int depth()` | – | – | – | – |

## `LspTraceRecorder.Span`

```text
final class LspTraceRecorder.Span implements AutoCloseable
```

Laufendes Span; `close()` schließt es und zeichnet es auf.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void close()` | – | – | – | – |

## `LspTransport`

```text
interface LspTransport extends AutoCloseable
```

Transport-SPI des Language-Servers (`#5222`): ein Paar aus Ein- und Ausgabestrom. Referenz-Implementierungen in reinem Java: `stdio()` (Standard-Ein-/Ausgabe des Prozesses), `socket(Socket)` / `connect(String, int)` / `accept(ServerSocket)` (TCP) und `of(InputStream, OutputStream)` (beliebige Streams, z. B. Pipes in Tests). Weitere Transporte (Named Pipes, WebSocket) implementieren dieselbe Schnittstelle.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `InputStream input()` | Liefert den Eingabestrom (Client → Server). | – | Eingabestrom | – |
| `OutputStream output()` | Liefert den Ausgabestrom (Server → Client). | – | Ausgabestrom | – |
| `void close()` | Schließt den Transport. | – | – | `IOException`: bei Fehlern |
| `static LspTransport of(InputStream in, OutputStream out)` | Transport über beliebige Streams. | `in`: Eingabestrom<br>`out`: Ausgabestrom | Transport | – |
| `static LspTransport stdio()` | Transport über `System#in`/`System#out`; `close()` schließt die Prozess-Streams nicht. | – | stdio-Transport | – |
| `static LspTransport socket(Socket socket)` | Transport über einen verbundenen Socket. | `socket`: Socket | Socket-Transport (schließt den Socket) | `IOException`: bei Socket-Fehlern |
| `static LspTransport connect(String host, int port)` | Verbindet sich als Server mit einem lauschenden Client (LSP `--socket`-Modus von Editoren). | `host`: Host<br>`port`: Port | Socket-Transport | `IOException`: bei Verbindungsfehlern |
| `static LspTransport accept(ServerSocket server)` | Wartet auf genau einen Client. | `server`: lauschender Server-Socket | Socket-Transport | `IOException`: bei Fehlern |

## `LspTransport.StreamTransport`

```text
static final class LspTransport.StreamTransport implements LspTransport
```

Stream-basierte Referenz-Implementierung.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `InputStream input()` | – | – | – | – |
| `OutputStream output()` | – | – | – | – |
| `void close()` | – | – | – | `IOException` |

## `LspWorkspaceEdit`

```text
final record LspWorkspaceEdit
```

Protokollneutrales `WorkspaceEdit`: Textänderungen je Datei (String-Offsets) plus Dateiumbenennungen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `changes` | `Map<String, List<LspWorkspaceEdit.TextEdit>>` | Datei → Textänderungen (überlappungsfrei, bezogen auf den Originaltext) |
| `renames` | `Map<String, String>` | alte Datei → neue Datei (nach den Textänderungen anzuwenden) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LspWorkspaceEdit(Map<String, List<LspWorkspaceEdit.TextEdit>> changes, Map<String, String> renames)` | Kopiert die Sammlungen. | `changes`: Textänderungen<br>`renames`: Umbenennungen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String apply(String text, List<LspWorkspaceEdit.TextEdit> edits)` | Wendet Textänderungen auf einen Originaltext an. | `text`: Originaltext<br>`edits`: überlappungsfreie Änderungen | neuer Text | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, List<LspWorkspaceEdit.TextEdit>> changes()` | – | – | – | – |
| `Map<String, String> renames()` | – | – | – | – |

## `LspWorkspaceEdit.TextEdit`

```text
static final record LspWorkspaceEdit.TextEdit
```

Ersetzung eines Textbereichs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `offset` | `int` | Beginn (UTF-16-Offset) |
| `length` | `int` | Länge des ersetzten Bereichs |
| `newText` | `String` | neuer Text |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TextEdit(int offset, int length, String newText)` | – | `offset`<br>`length`<br>`newText` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int offset()` | – | – | – | – |
| `int length()` | – | – | – | – |
| `String newText()` | – | – | – | – |

## `NarrativeCopilot`

```text
final class NarrativeCopilot
```

Dialog-Vervollständigung im Stil einer Figur (`#5402`). Die Sprechregeln stehen im Skript an der Figur: `define e = Character("Eve", speech_max_words="12", speech_forbidden="du,dein", speech_required_any="Ihr,Euch", speech_endings=".!", speech_model="ngram")`. Ein konfigurierbares `DialogueModel` liefert Kandidaten; ausgegeben werden nur solche, die alle Regeln erfüllen. Mitgeliefert ist allein das lokale Bigramm-Modell `ngram`, das aus den vorhandenen Zeilen der Figur lernt; ein großes Sprachmodell ist nicht Teil des Prototyps.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `METHOD` | `String` | `"textDocument/inlineCompletion"` | JSON-RPC-Methode der Inline-Vervollständigung. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NarrativeCopilot()` | Erzeugt den Copiloten mit dem lokalen Modell `ngram`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(String name, NarrativeCopilot.DialogueModel model)` | Registriert ein weiteres Modell, wählbar über `speech_model`. | `name`: Modellname<br>`model`: Modell | – | – |
| `List<NarrativeCopilot.Completion> complete(Map<String, String> sources, String linePrefix, int limit)` | Vervollständigt die Dialogzeile, deren Anfang vor dem Cursor steht. | `sources`: Skripte des Projekts je Bezeichner<br>`linePrefix`: Zeile bis zum Cursor, etwa `e "Ich`<br>`limit`: höchste Anzahl | regelkonforme Vorschläge; leer, wenn die Zeile kein Dialoganfang ist | – |

## `NarrativeCopilot.Completion`

```text
static final record NarrativeCopilot.Completion
```

Ein Vorschlag.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `speaker` | `String` | Figur |
| `line` | `String` | vollständige Dialogzeile |
| `insertText` | `String` | nach dem Cursor einzufügender Text samt schließendem Anführungszeichen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Completion(String speaker, String line, String insertText)` | – | `speaker`<br>`line`<br>`insertText` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String speaker()` | – | – | – | – |
| `String line()` | – | – | – | – |
| `String insertText()` | – | – | – | – |

## `NarrativeCopilot.DialogueModel`

```text
static interface NarrativeCopilot.DialogueModel
```

Textmodell, das Fortsetzungen vorschlägt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<String> propose(String prefix, List<String> lines, int count)` | Schlägt vollständige Dialogzeilen vor. | `prefix`: bereits getippter Zeilenanfang, möglicherweise leer<br>`lines`: bisherige Zeilen der Figur<br>`count`: gewünschte Anzahl | Vorschläge, die mit `prefix` beginnen | – |

## `NarrativeCopilot.SpeechRules`

```text
static final record NarrativeCopilot.SpeechRules
```

Sprechregeln einer Figur.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `maxWords` | `int` | höchste Wortzahl, `0` unbegrenzt |
| `forbidden` | `Set<String>` | verbotene Wörter in Kleinschreibung |
| `requiredAny` | `Set<String>` | mindestens eines dieser Wörter muss vorkommen; leer ohne Pflicht |
| `endings` | `String` | erlaubte Schlusszeichen, leer beliebig |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpeechRules(int maxWords, Set<String> forbidden, Set<String> requiredAny, String endings)` | – | `maxWords`<br>`forbidden`<br>`requiredAny`<br>`endings` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NarrativeCopilot.SpeechRules of(Map<String, String> properties)` | Liest die Regeln aus den Eigenschaften einer Figur. | `properties`: Argumente von `Character(...)` | Regeln | – |
| `boolean accepts(String line)` | Prüft eine Zeile. | `line`: Dialogtext | `true`, wenn alle Regeln erfüllt sind | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int maxWords()` | – | – | – | – |
| `Set<String> forbidden()` | – | – | – | – |
| `Set<String> requiredAny()` | – | – | – | – |
| `String endings()` | – | – | – | – |

## `NarrativeLinter`

```text
final class NarrativeLinter
```

Story-spezifische Diagnosen für den Sprachserver (`#5266`). Der Linter arbeitet auf den Texten offener und gespeicherter `.vjava`-Dateien, damit ungespeicherte Änderungen sofort gemeldet werden. Unerreichbare Labels (`CODE_UNREACHABLE`) stammen aus `StoryReachabilityAnalyzer`. Darüber hinaus prüft er: • `CODE_DEAD_END_WITHOUT_RETURN`: erreichbares Label, dessen Körper nicht mit `return`, `jump`, `menu`, `if`, `match` oder `random` endet, • `CODE_NEVER_SET_FLAG`: Flag, das in einer Bedingung gelesen, aber nie gesetzt wird, • `CODE_CHARACTER_WITHOUT_DIALOG`: Charakter ohne Dialogzeile. Flags und Dialoge werden zeilenweise erkannt: Bedingungen von `if`, `elif` und `while` liefern Lesestellen, `$ name = …`, `set`, `local` und `default` liefern Schreibstellen. Funktionsaufrufe (Name vor `(`) und Schlüsselwörter zählen nicht als Flag.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CODE_UNREACHABLE` | `String` | `"NAR001"` | Unerreichbares Label (aus `StoryReachabilityAnalyzer`). |
| `CODE_DEAD_END_WITHOUT_RETURN` | `String` | `"NAR012_DEAD_END_WITHOUT_RETURN"` | Erreichbares Label ohne abschließenden Kontrollfluss, also ohne `return`. |
| `CODE_NEVER_SET_FLAG` | `String` | `"NAR010_NEVER_SET_FLAG"` | Flag wird gelesen, ist aber nirgends gesetzt oder mit `default` deklariert. |
| `CODE_CHARACTER_WITHOUT_DIALOG` | `String` | `"NAR011_CHARACTER_WITHOUT_DIALOG"` | Charakter ist definiert, spricht aber in keiner Dialogzeile. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<NarrativeLinter.Finding> lint(Map<Path, String> sources)` | Lintet die übergebenen Quelltexte. | `sources`: Quelltexte je Datei; Dateien, die nicht geparst werden können, werden übersprungen | Diagnosen nach Datei und Zeile sortiert | – |

## `NarrativeLinter.Finding`

```text
static final record NarrativeLinter.Finding
```

Eine story-spezifische Diagnose mit Fundort.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `code` | `String` | Diagnosecode |
| `file` | `Path` | Quelldatei |
| `line` | `int` | 1-basierte Zeile |
| `message` | `String` | Meldung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Finding(String code, Path file, int line, String message)` | – | `code`<br>`file`<br>`line`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String code()` | – | – | – | – |
| `Path file()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `NotebookDocumentSync`

```text
final class NotebookDocumentSync
```

Notebook-Synchronisation für interaktive vJava-Notebooks (`#5324`, LSP `notebookDocument/*`). Verwaltet die Zellen eines Notebooks in Reihenfolge und liefert für jede Zelle ein virtuelles Dokument : der Text aller vorangehenden Zellen plus der eigene Zelltext. Dadurch sehen Zellen die Variablen früherer Zellen, und die bestehende Completion-Engine (`VJavaLanguageServer`) arbeitet unverändert auf dem virtuellen Text. Positionen werden über `VirtualDocument#lineOffset()` auf die Zeile der Zelle zurückgerechnet. Positionen sind UTF-16-Zeichen (Positionskodierung `utf-16`, wie der Server sie ankündigt).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NotebookDocumentSync()` | Erzeugt eine leere Synchronisation ohne offene Notebooks. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void open(JsonObject params)` | Verarbeitet `notebookDocument/didOpen`; Zelltexte kommen aus `cellTextDocuments`. | `params`: LSP-Parameter mit `notebookDocument` und `cellTextDocuments` | – | – |
| `boolean change(JsonObject params)` | Verarbeitet `notebookDocument/didChange`: Zellstruktur (`structure`) und Zelltext (`textContent`). | `params`: LSP-Parameter mit `notebookDocument` und `change` | `true`, wenn das Notebook bekannt war | – |
| `void close(JsonObject params)` | Verarbeitet `notebookDocument/didClose`. | `params`: LSP-Parameter mit `notebookDocument` | – | – |
| `boolean isNotebookCell(String uri)` | Liefert, ob eine URI zu einer offenen Notebook-Zelle gehört. | `uri`: Dokument-URI | `true` für Zellen offener Notebooks | – |
| `Optional<String> cellText(String cellUri)` | Liefert den Zellentext einer Zelle. | `cellUri`: Zell-URI | Zelltext oder `Optional#empty()` | – |
| `Optional<NotebookDocumentSync.VirtualDocument> virtualDocument(String cellUri)` | Liefert das virtuelle Dokument einer Zelle: alle vorangehenden Zellen plus die eigene. | `cellUri`: Zell-URI | virtuelles Dokument oder `Optional#empty()`, wenn die Zelle unbekannt ist | – |
| `List<String> cellUris(String notebookUri)` | Liefert die Zell-URIs eines Notebooks in Reihenfolge. | `notebookUri`: Notebook-URI | URIs der Zellen (leer, wenn unbekannt) | – |

## `NotebookDocumentSync.Cell`

```text
static final record NotebookDocumentSync.Cell
```

Eine Notebook-Zelle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `uri` | `String` | Dokument-URI der Zelle |
| `languageId` | `String` | Sprachkennung (z. B. `vjava`) |
| `text` | `String` | aktueller Zelltext |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Cell(String uri, String languageId, String text)` | – | `uri`<br>`languageId`<br>`text` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String uri()` | – | – | – | – |
| `String languageId()` | – | – | – | – |
| `String text()` | – | – | – | – |

## `NotebookDocumentSync.VirtualDocument`

```text
static final record NotebookDocumentSync.VirtualDocument
```

Virtuelles Dokument einer Zelle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `text` | `String` | Text der vorangehenden Zellen gefolgt vom Zelltext |
| `lineOffset` | `int` | Anzahl Zeilen, um die der Zelltext im virtuellen Dokument verschoben ist |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VirtualDocument(String text, int lineOffset)` | – | `text`<br>`lineOffset` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String text()` | – | – | – | – |
| `int lineOffset()` | – | – | – | – |

## `OrganizeImportsAction`

```text
final class OrganizeImportsAction
```

Organisieren von Imports (`#5273`) als `source.organizeImports`-Action: entfernt ungenutzte Imports, fasst gleiche Module zusammen, sortiert und gruppiert (zuerst `import …`, dann `from … import …`, dazwischen eine Leerzeile). Ein Import gilt als genutzt, wenn sein Name (Alias, sonst letztes Pfadsegment bzw. importierter Name) irgendwo außerhalb der Import-Zeilen als Bezeichner, in einer Textinterpolation `[name]` oder in einer `export`-Liste vorkommt. Re-Exports (`from m import x` samt `export x`) bleiben dadurch erhalten, auch wenn die Datei `x` selbst nie verwendet. Kommentarzeilen direkt über einem Import und ein Zeilenkommentar dahinter wandern mit dem Import.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `KIND` | `String` | `"source.organizeImports"` | LSP-Code-Action-Art. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OrganizeImportsAction(AnalysisDatabase db)` | Erzeugt die Action. | `db`: Analyse-Datenbank | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `RefactoringResult organize(String file)` | Erzeugt die Änderung für eine Datei. | `file`: Datei | Ergebnis; bei nichts zu tun eine leere Änderung, bei Syntaxfehlern in den Imports eine Verweigerung | – |

## `ParallelQueryExecutor`

```text
final class ParallelQueryExecutor
```

Parallele Analyse mit Work-Stealing (`#5329`): führt Queries mit Abhängigkeiten aus und erkennt Zyklen. Jede Query läuft auf einem eigenen virtuellen Thread. Die virtuellen Threads der JDK werden von einem Fork-Join-Pool mit Work-Stealing eingeplant; unabhängige Queries laufen daher gleichzeitig auf allen Kernen. Abhängigkeiten werden über `CompletableFuture` abgewartet, ohne Plattform-Threads zu blockieren. Vor jedem Lauf prüft `findCycle()` den Abhängigkeitsgraphen. Ein Zyklus führt zu `CyclicQueryException`, bevor eine Query startet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ParallelQueryExecutor()` | Erzeugt einen leeren Executor ohne Queries. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ParallelQueryExecutor add(String name, Collection<String> deps, Function<Map<String, Object>, Object> body)` | Registriert eine Query. | `name`: Eindeutiger Name<br>`deps`: Namen der Abhängigkeiten<br>`body`: Auswertung mit den Ergebnissen der Abhängigkeiten | diese Instanz (für Verkettung) | `IllegalArgumentException`: bei doppeltem Namen |
| `Optional<List<String>> findCycle()` | Sucht einen Zyklus im Abhängigkeitsgraphen. | – | Zyklus als Namenskette (Anfang gleich Ende), oder leer | `IllegalArgumentException`: wenn eine Abhängigkeit nicht registriert ist |
| `Map<String, Object> run()` | Führt alle Queries aus; unabhängige Queries laufen parallel. | – | Ergebnisse je Query-Name (in Registrierungsreihenfolge) | `CyclicQueryException`: bei zyklischen Abhängigkeiten<br>`CompletionException`: wenn eine Query fehlschlägt |

## `ParallelQueryExecutor.CyclicQueryException`

```text
static final class ParallelQueryExecutor.CyclicQueryException extends RuntimeException
```

Wird geworfen, wenn der Abhängigkeitsgraph einen Zyklus enthält.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<String> cycle()` | Liefert den Zyklus. | – | Namen entlang des Zyklus | – |

## `ParallelQueryExecutor.Query`

```text
static final record ParallelQueryExecutor.Query
```

Eine benannte Query.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | eindeutiger Name |
| `dependencies` | `List<String>` | Namen der Queries, deren Ergebnisse benötigt werden |
| `body` | `Function<Map<String, Object>, Object>` | Auswertung; erhält die Ergebnisse der Abhängigkeiten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Query(String name, List<String> dependencies, Function<Map<String, Object>, Object> body)` | Kopiert die Abhängigkeitsliste unveränderlich. | `name`: Name<br>`dependencies`: Abhängigkeiten<br>`body`: Auswertung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `List<String> dependencies()` | – | – | – | – |
| `Function<Map<String, Object>, Object> body()` | – | – | – | – |

## `PlotHoleDetector`

```text
final class PlotHoleDetector
```

Story-Konsistenz-Review (`#5414`): führt je Figur einen Wissensstand (tot, abgereist) entlang aller Story-Pfade (Sprünge, Aufrufe, Menüs, Verzweigungen) und meldet, wenn eine tote oder abgereiste Figur spricht oder auftritt. Die Fakten stammen aus Erzählsätzen (feste Muster, Deutsch und Englisch) und aus Variablen der Form `tot_x`, `x_dead`, `x_alive`. Regelbasiert, ohne Sprachmodell: umschriebene Ereignisse werden nicht erkannt. Labels mit `flashback` oder `rueckblick` im Namen werden nicht beanstandet.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEAD_SPEAKS` | `String` | `"PLOT_DEAD_SPEAKS"` | Code: tote Figur spricht. |
| `DEAD_APPEARS` | `String` | `"PLOT_DEAD_APPEARS"` | Code: tote Figur wird gezeigt. |
| `GONE_SPEAKS` | `String` | `"PLOT_GONE_SPEAKS"` | Code: abgereiste Figur spricht. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<PlotHoleDetector.Finding> analyze(Path projectRoot)` | Analysiert ein Projektverzeichnis. | `projectRoot`: Projektwurzel | Widersprüche, nach Datei und Zeile sortiert | – |
| `static List<PlotHoleDetector.Finding> analyze(VJavaAst.ProjectAst project)` | Analysiert ein geparstes Projekt ab dem Label `start`, danach alle unerreichten Labels für sich. | `project`: Projekt | Widersprüche, nach Datei und Zeile sortiert | – |

## `PlotHoleDetector.Finding`

```text
static final record PlotHoleDetector.Finding
```

Ein gefundener Widerspruch.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `code` | `String` | Art |
| `characterId` | `String` | betroffene Figur |
| `file` | `String` | Skriptdatei |
| `line` | `int` | Zeile (1-basiert) |
| `message` | `String` | Erklärung mit der Ursache |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Finding(String code, String characterId, String file, int line, String message)` | – | `code`<br>`characterId`<br>`file`<br>`line`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String code()` | – | – | – | – |
| `String characterId()` | – | – | – | – |
| `String file()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `ProgressReporter`

```text
final class ProgressReporter
```

Fortschrittsmeldungen über Work-Done-Tokens (`$/progress`, `#5262`). Ein Vorgang besteht aus `begin(int)`, beliebig vielen `advance(int)`-Schritten und `end()`. Der Prozentwert wird aus erledigten und gesamten Schritten berechnet und steigt nie: Eine Meldung wird nur gesendet, wenn sich der ganzzahlige Prozentwert erhöht. Die Schrittzahl wird auf die Gesamtzahl begrenzt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `METHOD` | `String` | `"$/progress"` | Benachrichtigungsmethode für Fortschritt. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProgressReporter(JsonRpcConnection connection, String token, String title)` | Erzeugt einen Fortschrittsmelder für ein Work-Done-Token. | `connection`: Verbindung zum Client<br>`token`: Work-Done-Token, das der Client akzeptiert hat<br>`title`: Titel des Vorgangs, z. B. „Indexierung“ | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int percentOf(int done, int total)` | Berechnet den ganzzahligen Prozentwert, auf 0 bis 100 begrenzt. Ein leerer Vorgang gilt als vollständig. | `done`: erledigte Schritte<br>`total`: gesamte Schritte | Prozentwert | – |
| `void begin(int totalSteps)` | Startet den Vorgang mit 0 Prozent. | `totalSteps`: Anzahl der Schritte | – | `IOException`: bei Schreibfehlern |
| `void advance(int done)` | Meldet erledigte Schritte; sendet nur bei steigendem Prozentwert. | `done`: erledigte Schritte insgesamt | – | `IOException`: bei Schreibfehlern |
| `void end()` | Beendet den Vorgang mit 100 Prozent. | – | – | `IOException`: bei Schreibfehlern |

## `RefactoringResult`

```text
final record RefactoringResult
```

Ergebnis eines Refactorings (Welle K-6): entweder eine anwendbare `LspWorkspaceEdit`-Änderung oder eine Verweigerung mit Warnungen. Ein verweigertes Refactoring ändert nie Text.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `edit` | `LspWorkspaceEdit` | Änderung oder `null`, wenn das Refactoring verweigert wurde |
| `warnings` | `List<String>` | Warnungen und Verweigerungsgründe (bei Erfolg ggf. Hinweise) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RefactoringResult(LspWorkspaceEdit edit, List<String> warnings)` | Kopiert die Warnungen. | `edit`: Änderung oder `null`<br>`warnings`: Warnungen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RefactoringResult applied(LspWorkspaceEdit edit)` | Erzeugt ein erfolgreiches Ergebnis ohne Warnungen. | `edit`: Änderung | Ergebnis | – |
| `static RefactoringResult refused(String reason)` | Erzeugt ein verweigertes Ergebnis. | `reason`: Begründung (wird als Warnung gemeldet) | Ergebnis ohne Änderung | – |
| `boolean isApplied()` | Prüft, ob das Refactoring ausgeführt wurde. | – | `true`, wenn eine Änderung vorliegt | – |
| `String applyTo(String file, String text)` | Wendet die Änderung auf den Text einer Datei an. | `file`: Datei<br>`text`: Originaltext der Datei | neuer Text; bei verweigertem Refactoring oder ohne Änderung für die Datei der Originaltext | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `LspWorkspaceEdit edit()` | – | – | – | – |
| `List<String> warnings()` | – | – | – | – |

## `RemoteLspBridge`

```text
final class RemoteLspBridge implements AutoCloseable
```

Remote-Language-Server über WebSocket (`#5326`) für Browser-Editoren und Remote-Entwicklung. Der Server nimmt WebSocket-Verbindungen (RFC 6455) auf dem Loopback-Interface an. Jede Verbindung führt eine eigene Instanz von `VJavaLanguageServer` aus. Ein Textframe trägt genau eine JSON-RPC-Nachricht; intern wird diese in das LSP-Basisprotokoll (`Content-Length`-Header) übersetzt, damit der bestehende Nachrichtenpfad unverändert bleibt. Diagnosen und andere Benachrichtigungen gehen als Textframes zurück. Nur reines Java: Handshake über `MessageDigest` (SHA-1) und `Base64`, Framing über Streams.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RemoteLspBridge(int port)` | Startet den Bridge-Server auf dem Loopback-Interface. | `port`: Port; `0` wählt einen freien Port | `IOException`: wenn der Port nicht gebunden werden kann |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int port()` | Liefert den tatsächlich gebundenen Port. | – | Port | – |
| `static String acceptKey(String clientKey)` | Berechnet den `Sec-WebSocket-Accept`-Wert zu einem Client-Schlüssel (RFC 6455, Abschnitt 4.2.2). | `clientKey`: Wert des Headers `Sec-WebSocket-Key` | Accept-Wert | – |
| `static byte[] encodeFrame(int opcode, byte[] payload)` | Kodiert einen Serverframe (unmaskiert, FIN gesetzt). | `opcode`: Opcode, z. B. `0x1` für Text<br>`payload`: Nutzlast | vollständiger Frame | – |
| `void close()` | – | – | – | `IOException` |

## `RenameProvider`

```text
final class RenameProvider
```

Workspace-weites Umbenennen (`#5234`): `prepareRename` und `rename` für Variablen, Funktionen, Labels und Charaktere mit Konfliktprüfung. Heißt eine Datei wie das umbenannte Symbol, wird sie mit umbenannt und `include`-Zeilen werden angepasst. Namen in `@->{ … }<<`-Java-Blöcken bleiben unberührt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RenameProvider(AnalysisDatabase db)` | Erzeugt den Provider. | `db`: Analyse-Datenbank mit allen Workspace-Dateien | – |
| `RenameProvider(AnalysisDatabase db, boolean fileRenames)` | Erzeugt den Provider. | `db`: Analyse-Datenbank<br>`fileRenames`: `false`, wenn der Client keine Dateiumbenennungen ausführen kann | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<RenameProvider.Target> prepareRename(String file, int offset)` | `textDocument/prepareRename`. | `file`: Datei<br>`offset`: Cursor-Offset | Bereich oder leer, wenn dort kein umbenennbares Symbol steht | – |
| `LspWorkspaceEdit rename(String file, int offset, String newName)` | `textDocument/rename` ohne zusätzliche Dokumente. | `file`: Datei<br>`offset`: Cursor-Offset<br>`newName`: neuer Name | Änderungen | – |
| `LspWorkspaceEdit rename(String file, int offset, String newName, Map<String, String> projectFiles)` | `textDocument/rename`. | `file`: Datei<br>`offset`: Cursor-Offset<br>`newName`: neuer Name<br>`projectFiles`: `project.vjava.json`-Dateien (URI → Text), deren `entryLabel` mitzieht | Änderungen | `RenameRejectedException`: bei Konflikt, ungültigem Namen oder fehlendem Symbol |

## `RenameProvider.RenameRejectedException`

```text
static final class RenameProvider.RenameRejectedException extends IllegalArgumentException
```

Abgelehnte Umbenennung (Konflikt, ungültiger Name, kein Symbol).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RenameRejectedException(String message)` | Erzeugt die Ablehnung. | `message`: Begründung | – |

## `RenameProvider.Target`

```text
static final record RenameProvider.Target
```

Umbenennbarer Bereich.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | aktueller Name |
| `offset` | `int` | Offset |
| `length` | `int` | Länge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Target(String name, int offset, int length)` | – | `name`<br>`offset`<br>`length` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int offset()` | – | – | – | – |
| `int length()` | – | – | – | – |

## `RequestScheduler`

```text
final class RequestScheduler implements AutoCloseable
```

Prioritätsgesteuerte Ausführung von Sprachserver-Anfragen mit Abbruch (`#5261`). Ein Arbeitsthread führt Anfragen aus. Interaktive Anfragen (`Priority#INTERACTIVE`) haben Vorrang vor Hintergrundarbeit (`Priority#BACKGROUND`, z. B. Indexierung). Lange Hintergrundarbeit ruft zwischen ihren Schritten `Context#checkpoint()` auf: dort werden wartende interaktive Anfragen sofort abgearbeitet und abgebrochene Anfragen beendet. Eine Anfrage mit einer bereits benutzten Kennung kann mit `cancel(Object)` abgebrochen werden; das entspricht `$/cancelRequest`. Die Latenz einer interaktiven Anfrage während Hintergrundarbeit ist daher durch die Dauer eines Schritts begrenzt, nicht durch die Gesamtdauer der Hintergrundarbeit.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RequestScheduler()` | Startet den Arbeitsthread. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `<T> CompletableFuture<T> submit(Object id, RequestScheduler.Priority priority, Function<RequestScheduler.Context, T> work)` | Reiht eine Anfrage ein. | `id`: eindeutige Kennung für `cancel(Object)`; `null` ist nicht zulässig<br>`priority`: Priorität<br>`work`: Arbeit mit Abbruchprüfung | Zukunft mit dem Ergebnis; abgebrochene Anfragen enden mit `CancellationException` | `IllegalStateException`: wenn der Scheduler geschlossen ist |
| `boolean cancel(Object id)` | Bricht eine wartende oder laufende Anfrage ab. | `id`: Kennung der Anfrage | `true`, wenn eine noch nicht beendete Anfrage mit dieser Kennung existierte | – |
| `void close()` | Schließt den Scheduler; bereits eingereihte Anfragen werden noch ausgeführt, danach endet der Thread. | – | – | `InterruptedException`: wenn das Warten auf den Thread unterbrochen wird |

## `RequestScheduler.Context`

```text
static interface RequestScheduler.Context
```

Arbeitskontext einer Anfrage: Abbruchprüfung und Übergabepunkt zu interaktiven Anfragen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void checkpoint()` | Prüft den Abbruch und führt wartende interaktive Anfragen aus. | – | – | `CancellationException`: wenn die Anfrage abgebrochen wurde |
| `boolean isCancelled()` | Liefert, ob die Anfrage abgebrochen wurde. | – | `true` nach `RequestScheduler#cancel(Object)` | – |

## `RequestScheduler.Priority`

```text
static final enum RequestScheduler.Priority
```

Ausführungspriorität einer Anfrage.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INTERACTIVE` | Vom Benutzer ausgelöst (Vervollständigung, Hover, Diagnosen). |
| `BACKGROUND` | Hintergrundarbeit (Indexierung, Analyse). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RequestScheduler.Priority[] values()` | – | – | – | – |
| `static RequestScheduler.Priority valueOf(String name)` | – | `name` | – | – |

## `SafeDeleteAction`

```text
final class SafeDeleteAction
```

Safe-Delete mit Referenzprüfung (`#5278`): löscht ein Top-Level-Symbol (Label, Funktion, `record`, `enum`, `let`, `define`/`default`) nur, wenn es keine Verwendung gibt. Andernfalls bricht die Aktion ab und liefert alle Verwendungen mit Datei, Zeile, Spalte und Quelltextzeile als Vorschau. Als Verwendung zählen Sprünge und Aufrufe von Labels (auch als String-Aktion), Namensverweise, Importe und `export`-Einträge sowie Typverweise; Verwendungen innerhalb der zu löschenden Deklaration selbst (Rekursion) zählen nicht. Lokale Namen mit gleichem Namen in anderen Funktionen sind andere Symbole. Als letzte Sicherung wird das Ergebnis erneut analysiert: führt das Löschen zu zusätzlichen Fehlern, wird abgebrochen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SafeDeleteAction(AnalysisDatabase db)` | Erzeugt die Aktion. | `db`: Analyse-Datenbank | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SafeDeleteAction.Result safeDelete(String file, int offset)` | Löscht das Symbol am Offset, sofern es unbenutzt ist. | `file`: Datei<br>`offset`: Offset im Namen des Symbols (Deklaration oder Verwendung) | Ergebnis: gelöscht oder abgebrochen mit Verwendungen | – |

## `SafeDeleteAction.Result`

```text
static final record SafeDeleteAction.Result
```

Ergebnis der Aktion.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `deleted` | `boolean` | `true`, wenn die Änderung das Symbol löscht |
| `edit` | `LspWorkspaceEdit` | Änderung oder `null` bei Abbruch |
| `usages` | `List<SafeDeleteAction.Usage>` | Verwendungen, die das Löschen verhindern |
| `message` | `String` | Meldung für den Nutzer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(boolean deleted, LspWorkspaceEdit edit, List<SafeDeleteAction.Usage> usages, String message)` | Kopiert die Verwendungen. | `deleted`: `true` bei Löschung<br>`edit`: Änderung oder `null`<br>`usages`: Verwendungen<br>`message`: Meldung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean deleted()` | – | – | – | – |
| `LspWorkspaceEdit edit()` | – | – | – | – |
| `List<SafeDeleteAction.Usage> usages()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `SafeDeleteAction.Usage`

```text
static final record SafeDeleteAction.Usage
```

Eine Verwendung des Symbols.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `String` | Datei |
| `line` | `int` | 1-basierte Zeile |
| `column` | `int` | 1-basierte Spalte |
| `preview` | `String` | Quelltextzeile (getrimmt) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Usage(String file, int line, int column, String preview)` | – | `file`<br>`line`<br>`column`<br>`preview` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String file()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `int column()` | – | – | – | – |
| `String preview()` | – | – | – | – |

## `SaveCompatChecker`

```text
final class SaveCompatChecker
```

Speicherstand-Kompatibilitätsprüfung (`#5317`): warnt, wenn Änderungen an Labels oder Variablen bestehende Spielstände (`.ksav`) ungültig machen würden, und liefert konkrete Migrationsvorschläge. Liest echte GZIP-komprimierte JSON-`.ksav`-Spielstände direkt (ohne Paketzyklus zu `state`) und sammelt aktive Labels, gespeicherte Rücksprungpunkte im `callStack` sowie gespeicherte Spielvariablen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CODE_LABEL_REMOVED` | `String` | `"SAVE_LABEL_REMOVED"` | Befundcode für ein entferntes, gespeichert referenziertes Label. |
| `CODE_VARIABLE_REMOVED` | `String` | `"SAVE_VARIABLE_REMOVED"` | Befundcode für eine entfernte, in Spielständen gespeicherte Variable. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<SaveCompatChecker.Warning> check(Map<String, String> oldFiles, Map<String, String> newFiles, Set<String> savedLabels)` | Vergleicht zwei Stände eines Projekts hinsichtlich gespeicherter Label-Rücksprungpunkte. | `oldFiles`: Dateien des bisherigen Stands (Pfad zu Quelltext)<br>`newFiles`: Dateien des neuen Stands<br>`savedLabels`: Labels, die gespeicherte Rücksprungpunkte referenzieren | Warnungen in Label-Reihenfolge | – |
| `static List<SaveCompatChecker.Warning> checkWithSaves(Map<String, String> oldFiles, Map<String, String> newFiles, SaveCompatChecker.SaveReferences saves)` | Vergleicht zwei Projektstände gegen aus `.ksav`-Spielständen gelesene Label- und Variablenreferenzen. | `oldFiles`: Dateien des bisherigen Stands<br>`newFiles`: Dateien des neuen Stands<br>`saves`: gespeicherte Referenzen aus `readSaveDirectory(Path)` oder `readSaveFile(Path)` | Warnungen für entfernte Labels und Variablen | – |
| `static List<SaveCompatChecker.Warning> checkWorkspaceAgainstSaves(Map<String, String> currentFiles, Path savesDir)` | Prüft den aktuellen Projektstand direkt gegen alle `.ksav`-Dateien in einem Speicherordner. | `currentFiles`: aktuelle Quelldateien (Pfad/URI zu Quelltext)<br>`savesDir`: Verzeichnis mit `.ksav`-Dateien | Warnungen für alle in Spielständen referenzierten, aber im Projekt fehlenden Labels und Variablen | `IOException`: bei Lesefehlern |
| `static SaveCompatChecker.SaveReferences readSaveDirectory(Path savesDir)` | Liest alle `.ksav`-Dateien eines Speicherordners aus. | `savesDir`: Speicherordner (darf fehlen) | vereinigte Label- und Variablenreferenzen | `IOException`: bei Lesefehlern |
| `static SaveCompatChecker.SaveReferences readSaveFile(Path ksavFile)` | Liest eine einzelne `.ksav`-Datei (GZIP-komprimiertes JSON oder unkomprimiertes JSON). | `ksavFile`: Pfad zur Spielstanddatei | extrahierte Label- und Variablenreferenzen | `IOException`: bei Lese- oder Dekompressionsfehlern |
| `static Set<String> labelsOf(Map<String, String> files)` | Alle Label-Namen der Quellen, sortiert und ohne Dubletten. | `files`: Dateien (Pfad/URI zu Quelltext) | sortierte Label-Menge | – |
| `static Set<String> variablesOf(Map<String, String> files)` | Alle deklarierten oder zugewiesenen Spielvariablen (`default`/`$`) der Quellen. | `files`: Dateien (Pfad/URI zu Quelltext) | sortierte Variablenmenge | – |

## `SaveCompatChecker.SaveReferences`

```text
static final record SaveCompatChecker.SaveReferences
```

Aus `.ksav`-Dateien gelesene Referenzen auf Labels und Variablen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `labels` | `Set<String>` | referenzierte Labels (aktuelles Label und Rücksprungpunkte im `callStack`) |
| `variables` | `Set<String>` | gespeicherte Variablennamen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SaveReferences(Set<String> labels, Set<String> variables)` | Kopiert die Mengen unveränderlich und sortiert. | `labels`: Label-Referenzen<br>`variables`: Variablen-Referenzen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Set<String> labels()` | – | – | – | – |
| `Set<String> variables()` | – | – | – | – |

## `SaveCompatChecker.Warning`

```text
static final record SaveCompatChecker.Warning
```

Eine Kompatibilitätswarnung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `code` | `String` | Befundcode (`{@value #CODE_LABEL_REMOVED}` oder `{@value #CODE_VARIABLE_REMOVED}`) |
| `label` | `String` | das entfernte Label bzw. der entfernte Variablenname |
| `message` | `String` | Begründung |
| `suggestion` | `String` | Migrationsvorschlag als vJava-Ausschnitt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Warning(String code, String label, String message, String suggestion)` | – | `code`<br>`label`<br>`message`<br>`suggestion` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String code()` | – | – | – | – |
| `String label()` | – | – | – | – |
| `String message()` | – | – | – | – |
| `String suggestion()` | – | – | – | – |

## `ServerHealthMonitor`

```text
final class ServerHealthMonitor
```

Überwacht Heap, Query-Cache und Anfragezeiten des Sprachservers (`#5264`). Überschreitet der belegte Heap das Budget, verwirft `enforceBudget()` kalte abgeleitete Ergebnisse der `AnalysisDatabase`. Eingaben (Dateitexte) werden nie verworfen. Die Anfragezeit ist die längste bisher gemessene Dauer; sie dient der Diagnose, nicht der Steuerung.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ServerHealthMonitor(AnalysisDatabase db, long heapBudgetBytes)` | Erzeugt den Monitor. | `db`: Analysedatenbank, deren kalte Ergebnisse verdrängt werden<br>`heapBudgetBytes`: Heap-Budget in Byte, mindestens 1 | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void recordRequest(long nanos)` | Merkt eine Anfragezeit. | `nanos`: Dauer in Nanosekunden | – | – |
| `ServerHealthMonitor.Sample sample()` | Liefert eine Momentaufnahme. | – | Zustand jetzt | – |
| `int enforceBudget()` | Prüft das Heap-Budget und verdrängt bei Überschreitung kalte Cache-Einträge. | – | Anzahl der verdrängten Einträge; 0, wenn das Budget eingehalten wird | – |

## `ServerHealthMonitor.Sample`

```text
static final record ServerHealthMonitor.Sample
```

Momentaufnahme des Zustands.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `heapUsedBytes` | `long` | belegter Heap in Byte |
| `heapBudgetBytes` | `long` | konfiguriertes Heap-Budget in Byte |
| `cacheEntries` | `int` | Anzahl der abgeleiteten Ergebnisse im Cache |
| `slowestRequestNanos` | `long` | längste gemessene Anfragezeit in Nanosekunden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Sample(long heapUsedBytes, long heapBudgetBytes, int cacheEntries, long slowestRequestNanos)` | – | `heapUsedBytes`<br>`heapBudgetBytes`<br>`cacheEntries`<br>`slowestRequestNanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long heapUsedBytes()` | – | – | – | – |
| `long heapBudgetBytes()` | – | – | – | – |
| `int cacheEntries()` | – | – | – | – |
| `long slowestRequestNanos()` | – | – | – | – |

## `SharedEditingSession`

```text
final class SharedEditingSession
```

Kollaborative Sitzung über ein CRDT (`#5327`): ein RGA-Textpuffer (Replicated Growable Array) mit Lamport-Zeitstempeln, Tombstones und Cursor-Synchronisation. Jeder Editor besitzt eine Replik mit eigener Site-Kennung. Lokale Änderungen (`insert(int, String)`, `delete(int, int)`, `moveCursor(int)`) erzeugen Operationen, die über `drain()` abgeholt und bei den anderen Repliken mit `apply(Op)` eingespielt werden. Operationen, deren Bezugselement noch fehlt, werden gepuffert. Gleichzeitige Änderungen konvergieren ohne Konflikt: alle Repliken zeigen nach dem Austausch denselben Text. Die Klasse ist ein Transport-unabhängiges Modell. Die Anbindung an die Editoren erfolgt über den LSP-Kanal des Servers.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SharedEditingSession(String site)` | Erzeugt eine Replik. | `site`: eindeutige Kennung des Editors | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String text()` | Liefert den aktuellen Text. | – | sichtbarer Text ohne Tombstones | – |
| `void insert(int index, String text)` | Fügt Text an einer sichtbaren Position ein (lokale Änderung). | `index`: Position im sichtbaren Text (0 bis Länge)<br>`text`: einzufügender Text | – | `IndexOutOfBoundsException`: bei ungültiger Position |
| `void delete(int index, int length)` | Löscht sichtbare Zeichen ab einer Position (lokale Änderung). | `index`: Startposition<br>`length`: Anzahl Zeichen | – | `IndexOutOfBoundsException`: bei ungültigem Bereich |
| `void moveCursor(int index)` | Setzt den eigenen Cursor (lokale Änderung) und sendet ihn an die anderen Repliken. | `index`: Cursorposition im sichtbaren Text | – | – |
| `int cursorOf(String remoteSite)` | Liefert die Cursorposition einer Replik im sichtbaren Text. | `remoteSite`: Site des Editors | Position, oder `-1`, wenn kein Cursor bekannt ist | – |
| `List<SharedEditingSession.Op> drain()` | Holt die seit dem letzten Aufruf erzeugten lokalen Operationen ab. | – | Operationen in Erzeugungsreihenfolge | – |
| `void apply(SharedEditingSession.Op op)` | Spielt eine entfernte Operation ein. Nicht anwendbare Operationen werden gepuffert und später wiederholt. | `op`: entfernte Operation | – | – |
| `int pendingCount()` | Anzahl gepufferter Operationen, deren Bezugselement noch fehlt. | – | Anzahl | – |

## `SharedEditingSession.Cursor`

```text
static final record SharedEditingSession.Cursor implements SharedEditingSession.Op
```

Cursor-Position einer Replik als Anker auf das Zeichen davor.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `site` | `String` | Site des Editors |
| `anchor` | `SharedEditingSession.Id` | Kennung des Zeichens vor dem Cursor; `null` für den Textanfang |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Cursor(String site, SharedEditingSession.Id anchor)` | – | `site`<br>`anchor` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String site()` | – | – | – | – |
| `SharedEditingSession.Id anchor()` | – | – | – | – |

## `SharedEditingSession.Delete`

```text
static final record SharedEditingSession.Delete implements SharedEditingSession.Op
```

Löschen eines Zeichens (Tombstone).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `SharedEditingSession.Id` | Kennung des Zeichens |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Delete(SharedEditingSession.Id id)` | – | `id` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `SharedEditingSession.Id id()` | – | – | – | – |

## `SharedEditingSession.Id`

```text
static final record SharedEditingSession.Id implements Comparable<SharedEditingSession.Id>
```

Eindeutige Kennung eines Zeichens: Lamport-Zähler, danach Site (Tie-Break).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `counter` | `long` | Lamport-Zähler |
| `site` | `String` | Site der erzeugenden Replik |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Id(long counter, String site)` | – | `counter`<br>`site` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int compareTo(SharedEditingSession.Id other)` | – | `other` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long counter()` | – | – | – | – |
| `String site()` | – | – | – | – |

## `SharedEditingSession.Insert`

```text
static final record SharedEditingSession.Insert implements SharedEditingSession.Op
```

Einfügen eines Zeichens hinter einem Bezugselement.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `SharedEditingSession.Id` | Kennung des neuen Zeichens |
| `after` | `SharedEditingSession.Id` | Kennung des Vorgängers; `null` für den Textanfang |
| `value` | `char` | Zeichen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Insert(SharedEditingSession.Id id, SharedEditingSession.Id after, char value)` | – | `id`<br>`after`<br>`value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `SharedEditingSession.Id id()` | – | – | – | – |
| `SharedEditingSession.Id after()` | – | – | – | – |
| `char value()` | – | – | – | – |

## `SharedEditingSession.Op`

```text
static sealed interface SharedEditingSession.Op
```

Operation einer Replik.

## `SharedLspRoom`

```text
final class SharedLspRoom
```

Kollaborativer Sitzungsraum über dem RGA-CRDT (`SharedEditingSession`) für mehrere an den `VJavaLanguageServer` angeschlossene Editoren (`#5327`). Jeder Editor meldet sich mit einer eindeutigen Site-Kennung für eine Dokument-URI an (`{@value #METHOD_JOIN}`) und erhält eine eigene `SharedEditingSession`-Replik. Änderungen (`{@value #METHOD_EDIT}`) und Cursorbewegungen (`{@value #METHOD_CURSOR}`) werden als CRDT-Operationen ausgetauscht — wahlweise sofort oder verzögert (`deferSync: true` mit anschließendem `{@value #METHOD_SYNC}`), um gleichzeitige Edits ohne Konflikte zusammenzuführen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `METHOD_JOIN` | `String` | `"vjava/collab/join"` | LSP-Methode zum Beitreten einer kollaborativen Sitzung für eine URI. |
| `METHOD_EDIT` | `String` | `"vjava/collab/edit"` | LSP-Methode für eine CRDT-Einfüge- oder Löschoperation. |
| `METHOD_CURSOR` | `String` | `"vjava/collab/cursor"` | LSP-Methode zum Verschieben des eigenen Cursors. |
| `METHOD_SYNC` | `String` | `"vjava/collab/sync"` | LSP-Methode zum Austauschen ausstehender Operationen zwischen allen Repliken. |
| `METHOD_STATE` | `String` | `"vjava/collab/state"` | LSP-Methode zum Abfragen von Text und Cursorpositionen einer Replik. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SharedLspRoom()` | Erzeugt einen leeren kollaborativen Raum. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `JsonObject join(String uri, String site, String initialText, Consumer<String> onDocumentChanged)` | Tritt dem Raum einer Dokument-URI bei und liefert den aktuellen Text samt Cursorpositionen. | `uri`: Dokument-URI<br>`site`: eindeutige Kennung des Editors<br>`initialText`: Anfangstext (nur verwendet, wenn der Raum neu ist)<br>`onDocumentChanged`: Rückruf bei Textänderungen in dieser Replik (kann `null` sein) | JSON-Zustand (`text`, `cursors`) | – |
| `JsonObject edit(String uri, String site, String kind, int index, String text, int length, boolean deferSync)` | Führt eine lokale Einfüge- oder Löschoperation aus. | `uri`: Dokument-URI<br>`site`: Editor-Kennung<br>`kind`: `"insert"` oder `"delete"`<br>`index`: sichtbare Zeichenposition<br>`text`: einzufügender Text (bei `"insert"`)<br>`length`: Anzahl zu löschender Zeichen (bei `"delete"`)<br>`deferSync`: `true`, um die Zustellung an andere Repliken bis `sync(String)` aufzuschieben | aktualisierter Zustand dieser Replik | – |
| `JsonObject moveCursor(String uri, String site, int index, boolean deferSync)` | Aktualisiert die Cursorposition eines Editors. | `uri`: Dokument-URI<br>`site`: Editor-Kennung<br>`index`: sichtbare Cursorposition<br>`deferSync`: `true`, um die Zustellung bis `sync(String)` aufzuschieben | aktualisierter Zustand dieser Replik | – |
| `JsonObject sync(String uri)` | Tauscht alle ausstehenden Operationen zwischen sämtlichen Repliken einer URI aus und aktualisiert alle registrierten Server-Dokumente. | `uri`: Dokument-URI | konvergierter Text samt Cursorpositionen | – |
| `JsonObject state(String uri, String site)` | Liefert den aktuellen Zustand (Text und Cursorpositionen) einer Replik. | `uri`: Dokument-URI<br>`site`: Editor-Kennung | JSON-Zustand | – |

## `SignatureHelpProvider`

```text
final class SignatureHelpProvider
```

Signaturhilfe (`#5236`): findet rückwärts über die CST-Token den innersten offenen Aufruf (auch beim unfertigen Tippen) und zeigt Parameterliste, aktiven Parameter, Default-Werte und Named Arguments.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SignatureHelpProvider(AnalysisDatabase db)` | Erzeugt den Provider. | `db`: Analyse-Datenbank | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<SignatureHelpProvider.Signature> signatureHelp(String file, int offset)` | `textDocument/signatureHelp`. | `file`: Datei<br>`offset`: Cursor-Offset | Signatur oder leer | – |

## `SignatureHelpProvider.Signature`

```text
static final record SignatureHelpProvider.Signature
```

Signatur des innersten Aufrufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `label` | `String` | z. B. `inner(a, b: int = 2)` |
| `parameters` | `List<String>` | Parametertexte inklusive Typ und Default |
| `activeParameter` | `int` | Index des aktiven Parameters, `-1` wenn keiner passt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Signature(String label, List<String> parameters, int activeParameter)` | – | `label`<br>`parameters`<br>`activeParameter` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String label()` | – | – | – | – |
| `List<String> parameters()` | – | – | – | – |
| `int activeParameter()` | – | – | – | – |

## `StructuralSearchService`

```text
final class StructuralSearchService
```

Semantische Workspace-Suche (`#5313`): LSP-Erweiterung `{@value #METHOD}` für AST-/Anweisungsmuster mit Platzhaltern über das gesamte Projekt. Platzhalter der Form `$name` stehen für genau ein Wort; tritt derselbe Platzhalter mehrfach im Muster auf, müssen alle Vorkommen dasselbe Wort binden. Kommentarzeilen (`#`, `//`) und eingebettete Java-Blöcke (`@->{ ... }<<`) werden ignoriert. Bereits in der `AnalysisDatabase` gehaltene Dokumente werden direkt im Speicher durchsucht, übrige Dateien unterhalb der Workspace-Wurzeln parallel gelesen und über Literal-Vorfilter schnell abgeglichen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `METHOD` | `String` | `"vjava/structuralSearch"` | LSP-Erweiterungsmethode für die strukturelle Suche. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<StructuralSearchService.Match> search(List<Path> roots, String pattern)` | Durchsucht alle `.vjava`-Dateien unterhalb der Wurzelordner nach einem Muster mit Platzhaltern. | `roots`: Wurzelordner des Arbeitsbereichs<br>`pattern`: Suchmuster (z. B. `show $c at left`) | Treffer sortiert nach URI und Zeile | `IOException`: bei Lesefehlern<br>`IllegalArgumentException`: bei leerem Muster |
| `static List<StructuralSearchService.Match> search(AnalysisDatabase db, List<Path> roots, String pattern)` | Durchsucht alle bekannten Dokumente der `AnalysisDatabase` sowie noch nicht geladene `.vjava`-Dateien unterhalb der Wurzelordner. | `db`: optionale Analyse-Datenbank (kann `null` sein)<br>`roots`: Wurzelordner des Arbeitsbereichs<br>`pattern`: Suchmuster (z. B. `show $c at left`) | Treffer sortiert nach URI und Zeile | `IOException`: bei Lesefehlern<br>`IllegalArgumentException`: bei leerem Muster |
| `static JsonArray request(JsonObject params, AnalysisDatabase db, List<Path> roots)` | Beantwortet eine `{@value #METHOD}`-LSP-Anfrage. | `params`: Parameterobjekt mit `pattern`<br>`db`: Analyse-Datenbank des Servers<br>`roots`: Wurzelordner des Arbeitsbereichs | JSON-Array mit Treffern (`uri`, `line`, `text`) | `UncheckedIOException`: bei Lesefehlern |
| `static List<String> tokens(String text)` | Zerlegt Muster oder Anweisungszeile in Wörter und Satzzeichen. | `text`: Text | Token-Liste | – |

## `StructuralSearchService.Match`

```text
static final record StructuralSearchService.Match
```

Ein Treffer im Arbeitsbereich.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `uri` | `String` | Dokument-URI |
| `line` | `int` | 1-basierte Zeilennummer |
| `text` | `String` | bereinigte Anweisungszeile |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Match(String uri, int line, String text)` | Prüft die Pflichtfelder. | `uri`: Dokument-URI<br>`line`: 1-basierte Zeilennummer<br>`text`: Anweisungstext | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String uri()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `String text()` | – | – | – | – |

## `SymbolIndex`

```text
final class SymbolIndex
```

Dokument- und Workspace-Symbole (`#5235`): hierarchische Dokumentsymbole aus dem CST und ein persistierbarer Trigram-Index mit unscharfer Suche (Teilzeichenkette, Trigram-Überlappung, Teilfolge).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SymbolIndex()` | Erzeugt einen leeren Index. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<SymbolIndex.DocSymbol> documentSymbols(VJavaSyntaxTree tree)` | Hierarchische Symbole eines Dokuments. | `tree`: CST | Wurzelsymbole in Quellreihenfolge | – |
| `boolean update(String file, VJavaSyntaxTree tree)` | Indiziert eine Datei neu, falls sich ihr Inhalt geändert hat. | `file`: Datei<br>`tree`: CST der Datei | `true`, wenn neu indiziert wurde | – |
| `void remove(String file)` | Entfernt eine Datei. | `file`: Datei | – | – |
| `void sync(AnalysisDatabase db)` | Gleicht den Index mit allen Dateien der Datenbank ab. | `db`: Datenbank | – | – |
| `int size()` | Liefert die Anzahl indizierter Symbole. | – | Anzahl | – |
| `List<SymbolIndex.WorkspaceSymbol> search(String query, int limit)` | `workspace/symbol`: unscharfe Suche, beste Treffer zuerst. | `query`: Suchtext<br>`limit`: maximale Trefferzahl | Treffer | – |
| `void save(Path target)` | Schreibt den Index auf die Platte. | `target`: Zieldatei | – | `IOException`: bei Schreibfehlern |
| `static SymbolIndex load(Path source)` | Lädt einen gespeicherten Index; unveränderte Dateien werden danach nicht neu indiziert. | `source`: Indexdatei | Index | `IOException`: bei Lesefehlern oder fremdem Format |

## `SymbolIndex.DocSymbol`

```text
static final record SymbolIndex.DocSymbol
```

Hierarchisches Dokumentsymbol (Offsets).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `kind` | `String` | Art (`label`, `function`, `record`, `enum`, `variant`, `field`, `variable`, `define`, `module`, `menu`) |
| `start` | `int` | Beginn der Deklaration |
| `end` | `int` | Ende der Deklaration |
| `nameStart` | `int` | Beginn des Namens |
| `nameEnd` | `int` | Ende des Namens |
| `children` | `List<SymbolIndex.DocSymbol>` | untergeordnete Symbole |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DocSymbol(String name, String kind, int start, int end, int nameStart, int nameEnd, List<SymbolIndex.DocSymbol> children)` | – | `name`<br>`kind`<br>`start`<br>`end`<br>`nameStart`<br>`nameEnd`<br>`children` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String kind()` | – | – | – | – |
| `int start()` | – | – | – | – |
| `int end()` | – | – | – | – |
| `int nameStart()` | – | – | – | – |
| `int nameEnd()` | – | – | – | – |
| `List<SymbolIndex.DocSymbol> children()` | – | – | – | – |

## `SymbolIndex.WorkspaceSymbol`

```text
static final record SymbolIndex.WorkspaceSymbol
```

Eintrag des Workspace-Index.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `kind` | `String` | Art |
| `container` | `String` | übergeordnetes Symbol oder leer |
| `file` | `String` | Datei |
| `offset` | `int` | Offset des Namens |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WorkspaceSymbol(String name, String kind, String container, String file, int offset)` | – | `name`<br>`kind`<br>`container`<br>`file`<br>`offset` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String kind()` | – | – | – | – |
| `String container()` | – | – | – | – |
| `String file()` | – | – | – | – |
| `int offset()` | – | – | – | – |

## `VariableRefactorings`

```text
final class VariableRefactorings
```

Inline-Variable und Introduce-Variable (`#5276`) für lokale `let`/`var` in `def`-Rümpfen, jeweils mit Seiteneffekt-Prüfung. Inline: ersetzt jede Verwendung einer lokalen Variablen durch ihren Initialisierer und entfernt die Deklaration. Das Inlining wird mit Warnung verweigert , wenn der Initialisierer einen Seiteneffekt haben kann (Aufruf einer Funktion, die schreibt oder unbekannt ist, `print`, `await`, Lesen veränderlichen globalen Zustands): Verschieben oder Vervielfachen würde das Verhalten ändern. Ebenfalls verweigert wird, wenn die Variable neu zugewiesen wird, ein Operand des Initialisierers zwischen Deklaration und Verwendung verändert wird, der Name verdeckt wird oder die Deklaration eine Typannotation trägt. Introduce: zieht einen exakt markierten Ausdruck in ein neues `let` vor die umschließende Anweisung. Verweigert wird bei Zuweisungszielen, Schleifenbedingungen, Lambda-Rümpfen, Mustervariablen und Ausdrücken in lokalen Funktionen; bedingt ausgewertete Ausdrücke (`&&`/`||`-Operand rechts, `if`-Zweige, `elif`) werden nur hochgezogen, wenn sie frei von Seiteneffekten sind, und ein Ausdruck mit Seiteneffekt nur, wenn davor in derselben Anweisung kein Seiteneffekt ausgewertet wird.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VariableRefactorings(AnalysisDatabase db)` | Erzeugt die Refactorings. | `db`: Analyse-Datenbank | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `RefactoringResult inlineVariable(String file, int offset)` | Inlinet eine lokale Variable. | `file`: Datei<br>`offset`: Offset im Namen der Deklaration oder einer Verwendung | Ergebnis mit Änderung oder Verweigerung samt Warnung | – |
| `RefactoringResult introduceVariable(String file, int start, int end, String name)` | Zieht einen Ausdruck in eine neue lokale Variable. | `file`: Datei<br>`start`: Beginn des Ausdrucks<br>`end`: Ende des Ausdrucks (exklusiv)<br>`name`: Name der neuen Variablen | Ergebnis mit Änderung oder Verweigerung samt Warnung | – |

## `VJavaDebugAdapter`

```text
final class VJavaDebugAdapter
```

Debug-Adapter für vJava nach dem Debug Adapter Protocol (`#5279`), nutzbar von VSCode und IntelliJ (LSP4IJ/DAP-Clients). Das Protokoll läuft über dieselbe `Content-Length`-Rahmung wie LSP, aber mit eigenem Nachrichtenformat (`seq`, `type`, `command`); es ist in reinem Java mit Gson umgesetzt. Der Adapter verbindet Breakpoints, Schritte, Variablen und Watch-Ausdrücke mit dem `ScriptDebugger` einer laufenden `ScriptRuntime`. Quellzeilen werden auf die Anweisungen eines Labels abgebildet; eine Zeile ohne Anweisung rückt auf die nächste Zeile mit Anweisung vor (wie bei anderen Debuggern). Breakpoints gelten für Anweisungen auf oberster Ebene eines Labels; Anweisungen in verschachtelten Blöcken (`if`, `menu`) rücken auf die nächste Anweisung der obersten Ebene vor. Start: `java -cp … de.swfdtf.lsp.VJavaDebugAdapter [--stdio | --socket <port>]`. Mit `launch` (Argument `program` = Projektordner oder `.vjava`-Datei) startet der Adapter eine eigene Laufzeit; mit `attach` nutzt er das vom Host übergebene `DebugTarget` der laufenden Engine.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VJavaDebugAdapter()` | Erzeugt einen Adapter, der bei `launch` ein `HeadlessDebugTarget` anlegt. | – | – |
| `VJavaDebugAdapter(VJavaDebugAdapter.TargetFactory factory, DebugTarget attachTarget)` | Erzeugt einen Adapter mit eigener Zielfabrik und optionalem Ziel der laufenden Engine. | `factory`: Fabrik für `launch`<br>`attachTarget`: Ziel für `attach` (z. B. die laufende Engine) oder `null` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void run(InputStream in, OutputStream output)` | Bedient eine Verbindung bis zum `disconnect` oder Stromende. | `in`: Eingabestrom des Clients<br>`output`: Ausgabestrom zum Client | – | `IOException`: bei Lese- oder Schreibfehlern |
| `static void main(String[] args)` | Startet den Adapter über Standard-Ein-/Ausgabe oder einen lokalen Socket. | `args`: `--stdio` (Standard) oder `--socket <port>` | – | `IOException`: bei Verbindungsfehlern |

## `VJavaDebugAdapter.TargetFactory`

```text
static interface VJavaDebugAdapter.TargetFactory
```

Erzeugt das Ziel eines `launch`-Befehls aus dem Projektordner.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `DebugTarget launch(Path projectRoot)` | Legt das Ziel an. | `projectRoot`: Projektverzeichnis | Ziel mit eigener Laufzeit | – |

## `VJavaLanguageServer`

```text
final class VJavaLanguageServer
```

Eigenständiger vJava-Language-Server nach LSP 3.17 über JSON-RPC (`#5222`). Reines Java plus Gson (kein LSP4J — keine neuen Abhängigkeiten); Transport über `LspTransport` (stdio oder Socket). Lebenszyklus nach Spezifikation: vor `initialize` werden Anfragen mit `-32002 ServerNotInitialized` beantwortet und Benachrichtigungen verworfen; nach `shutdown` werden Anfragen mit `-32600 InvalidRequest` abgelehnt; `exit` beendet die Schleife mit Exit-Code 0 (nach `shutdown`) bzw. 1. Capabilities werden gegen die Client-Fähigkeiten ausgehandelt (Positionskodierung, Workspace-Folder, hierarchische Dokumentsymbole, versionierte Diagnosen). Dokumente werden inkrementell synchronisiert (`TextDocumentSyncKind.Incremental`) und in der `AnalysisDatabase` analysiert; Diagnosen gehen per `textDocument/publishDiagnostics` an den Client.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NAME` | `String` | `"kagayaki-vjava-language-server"` | Servername in `serverInfo`. |
| `VERSION` | `String` | `"1.0.0"` | Serverversion in `serverInfo`. |
| `DEFAULT_HEAP_BUDGET_BYTES` | `long` | `1073741824` | Standard-Heap-Budget des Servers in Byte (1 GiB, `#5264`). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VJavaLanguageServer()` | Erzeugt einen Server mit eigener Analyse-Datenbank. | – | – |
| `VJavaLanguageServer(AnalysisDatabase db)` | Erzeugt einen Server über einer gegebenen Analyse-Datenbank. | `db`: Analyse-Datenbank | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VJavaLanguageServer enableSpeculativeAnalysis()` | Schaltet die vorausschauende Vorab-Analyse ein (`#5421`). | – | dieser Server | – |
| `VJavaLanguageServer liveValues(LiveValueOverlay overlay)` | Zeigt die Werte eines laufenden Spiels als Inlay-Hints an (`#5418`). Nach jedem Durchlauf fordert der Server den Editor per `workspace/inlayHint/refresh` zum Neuladen auf. | `overlay`: an die Laufzeit angeschlossenes Overlay | dieser Server | – |
| `VJavaLanguageServer attachLabelPlayer(Predicate<String> player)` | Verbindet den Code-Lens-Befehl „Ab hier abspielen“ (`kagayaki.playFromLabel`) mit der Spielvorschau, z.&nbsp;B. `studioBridge::playFromLabel` (`#5253`). | `player`: springt zum Label und meldet den Erfolg, oder `null` zum Trennen | dieser Server | – |
| `VJavaLanguageServer withHeapBudget(long heapBudgetBytes)` | Setzt das Heap-Budget des Servers für den `ServerHealthMonitor` (`#5264`). | `heapBudgetBytes`: Budget in Byte (mindestens 1) | dieser Server | – |
| `ServerHealthMonitor healthMonitor()` | Liefert den Gesundheits- und Speicher-Monitor des Servers (`#5264`). | – | Monitor für Heap, Cache und Anfragezeiten | – |
| `VJavaLanguageServer attachSharedRoom(SharedLspRoom room)` | Verbindet den Server mit einem gemeinsamen CRDT-Raum für kollaborative Sitzungen (`#5327`). | `room`: kollaborativer Raum oder `null` zum Trennen | dieser Server | – |
| `CompletableFuture<Integer> scheduleBackgroundIndexing(Path directory)` | Startet eine priorisierte Hintergrundindexierung eines Verzeichnisses über den `RequestScheduler` (`#5261`). Interaktive Anfragen wie `textDocument/completion` unterbrechen die Indexierung am nächsten Datei-Checkpoint. | `directory`: zu indexierendes Verzeichnis | Zukunft mit der Anzahl indexierter Dateien | `IllegalStateException`: wenn der Server nicht läuft |
| `VJavaLanguageServer withIndexDirectory(Path directory)` | Aktiviert die persistente Indexablage (`#5246`): Symbol- und Referenzindex der Arbeitsbereiche werden in diesem Verzeichnis gehalten und beim nächsten Start per Hash-Vergleich nur für geänderte Dateien neu berechnet. Ohne Aufruf arbeitet der Server rein im Speicher. | `directory`: Verzeichnis für die Indexdateien | dieser Server | – |
| `static void main(String[] args)` | Startpunkt: `--stdio` (Standard), `--socket <port>` (lauscht auf Loopback und bedient einen Client) oder `--connect <host>:<port>`. | `args`: Argumente | – | `IOException`: bei Transportfehlern |
| `AnalysisDatabase database()` | Liefert die Analyse-Datenbank. | – | Datenbank | – |
| `LspSettings settings()` | Liefert die aktuellen Benutzereinstellungen (`workspace/didChangeConfiguration`). | – | Einstellungen des Servers | – |
| `LspTraceRecorder trace()` | Liefert den Telemetrie-Recorder des Servers (`#5328`); er ist standardmäßig ausgeschaltet. | – | Recorder für Anfrage-Latenzen | – |
| `VJavaLanguageServer.State state()` | Liefert den Lebenszyklus-Zustand. | – | Zustand | – |
| `List<VJavaLanguageServer.WorkspaceFolder> workspaceFolders()` | Liefert die aktuellen Workspace-Folder. | – | Folder | – |
| `boolean initializedNotified()` | Prüft, ob der Client `initialized` gemeldet hat. | – | `true` nach `initialized` | – |
| `JsonObject serverCapabilities()` | Liefert die ausgehandelten Server-Capabilities. | – | Kopie der Capabilities oder `null` vor `initialize` | – |
| `int run(LspTransport transport)` | Bedient einen Client bis `exit` oder Stromende. | `transport`: Transport | Exit-Code: 0 bei `exit` nach `shutdown`, sonst 1 | `IOException`: bei Transportfehlern |

## `VJavaLanguageServer.State`

```text
static final enum VJavaLanguageServer.State
```

Lebenszyklus-Zustand.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNINITIALIZED` | Vor `initialize`. |
| `RUNNING` | Nach `initialize`, Anfragen werden bearbeitet. |
| `SHUTDOWN` | Nach `shutdown`. |
| `EXITED` | Nach `exit`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaLanguageServer.State[] values()` | – | – | – | – |
| `static VJavaLanguageServer.State valueOf(String name)` | – | `name` | – | – |

## `VJavaLanguageServer.WorkspaceFolder`

```text
static final record VJavaLanguageServer.WorkspaceFolder
```

Workspace-Folder.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `uri` | `String` | URI |
| `name` | `String` | Anzeigename |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WorkspaceFolder(String uri, String name)` | – | `uri`<br>`name` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String uri()` | – | – | – | – |
| `String name()` | – | – | – | – |

## `VJavaMcpServer`

```text
final class VJavaMcpServer
```

Model-Context-Protocol-Server für ein vJava-Projekt (`#5404`), Transport stdio (eine JSON-RPC-2.0-Nachricht je Zeile). Werkzeuge: `project_overview`, `search_symbols`, `story_graph`, `story_paths`, `label_source`. Jeder Aufruf liest das Projekt neu; es wird nur gelesen. Start: `java -cp … de.swfdtf.lsp.VJavaMcpServer <projektordner>`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VJavaMcpServer(Path root)` | Erzeugt den Server. | `root`: Projektwurzel | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void main(String[] args)` | Startet den Server über stdin/stdout. | `args`: Projektordner | – | `IOException`: bei Ein-/Ausgabefehlern |
| `void serve(InputStream in, OutputStream out)` | Bedient einen Client bis zum Stromende. | `in`: Anfragen<br>`out`: Antworten | – | `IOException`: bei Ein-/Ausgabefehlern |

## `VJavaReplServer`

```text
final class VJavaReplServer
```

Interaktiver REPL-Server für vJava (`#5325`): zeilenbasiertes Protokoll über Textströme oder TCP. Befehle: `:type <ausdruck>` liefert den Typ eines Ausdrucks, `<ausdruck>` liefert den Wert, `:help` zeigt die Befehle, `:quit` beendet die Sitzung. Die Auswertung erfolgt über einen injizierten `Evaluator`; so bleibt das Paket `lsp` frei von Abhängigkeiten auf `state`, und der Spielzustand wird vom Aufrufer eingebunden. Terminal und TCP-Clients (z. B. eine VSCode-Erweiterung) sprechen dasselbe Zeilenprotokoll. Antworten sind einzeilig; Fehler beginnen mit `Fehler:`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PROMPT` | `String` | `"vjava> "` | Prompt, der im interaktiven Modus vor jeder Eingabe ausgegeben wird. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VJavaReplServer(VJavaReplServer.Evaluator evaluator)` | Erzeugt einen REPL-Server. | `evaluator`: Auswertung der Ausdrücke | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String execute(String line)` | Verarbeitet genau eine Eingabezeile und liefert die Antwort. | `line`: Eingabezeile | einzeilige Antwort; leer für leere Eingaben | – |
| `void run(Reader in, Writer out)` | Führt die REPL-Schleife über Reader und Writer aus, bis `:quit` oder das Eingabe-Ende erreicht ist. | `in`: Eingabe (Zeilen)<br>`out`: Ausgabe | – | `IOException`: bei Ein-/Ausgabefehlern |
| `void serve(ServerSocket server)` | Nimmt genau einen TCP-Client entgegen und bedient ihn mit dem Zeilenprotokoll. | `server`: lauschender Server-Socket | – | `IOException`: bei Socket-Fehlern |

## `VJavaReplServer.Evaluator`

```text
static interface VJavaReplServer.Evaluator
```

Auswertung eines vJava-Ausdrucks gegen den aktuellen Zustand.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Object evaluate(String expression)` | Wertet einen Ausdruck aus. | `expression`: Ausdruck als Text | Ergebnis (darf `null` sein) | `Exception`: bei ungültigem Ausdruck oder Laufzeitfehler |

## `WorkspaceModel`

```text
final class WorkspaceModel
```

Projektmodell und Modulauflösung (`#5245`). Liest `kagayaki.project` (JSON): \{"name": "spiel", "sourceRoots": \["src"\], "dependencies": \["../lib"\], "assetDirs": \["assets"\]\} Abhängigkeiten sind Verzeichnisse mit eigener `kagayaki.project`. Fehlende Schlüssel bedeuten `sourceRoots = ["."]` und leere Listen. `reload()` liest alles neu, lädt Quellen in die `AnalysisDatabase` und entfernt nicht mehr enthaltene — ohne Neustart. Geöffnete Dokumente bleiben unangetastet.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FILE_NAME` | `String` | `"kagayaki.project"` | Name der Projektdatei. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WorkspaceModel(Path root, AnalysisDatabase db, Predicate<String> isOpen)` | Erzeugt das Modell und lädt es sofort. | `root`: Projektverzeichnis mit `kagayaki.project`<br>`db`: Analyse-Datenbank<br>`isOpen`: liefert `true` für im Editor geöffnete Datei-URIs | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean reload()` | Liest Projektdateien, Quellen und Assets neu. | – | `true`, wenn sich Projektkonfiguration oder Dateimenge geändert haben | – |
| `Path root()` | Liefert das Projektverzeichnis. | – | Projektverzeichnis | – |
| `List<Path> sourceRoots()` | Liefert die Quellwurzeln. | – | Quellwurzeln inklusive Abhängigkeiten | – |
| `List<Path> dependencies()` | Liefert die Abhängigkeiten. | – | aufgelöste Abhängigkeitsverzeichnisse | – |
| `List<Path> assets()` | Liefert die Assets. | – | Asset-Dateien | – |
| `List<String> problems()` | Liefert die Probleme. | – | Lade- und Formatfehler | – |
| `Map<String, String> modules()` | Analysegraph: Modulname → definierende Datei. | – | Module der Projektquellen | – |
| `Map<String, Set<String>> importGraph()` | Analysegraph: Modul → importierte Module. | – | Importkanten | – |
| `Set<String> unresolvedImports()` | Liefert Importe ohne passendes Modul. | – | Modulnamen | – |
