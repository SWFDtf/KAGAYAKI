# `de.swfdtf.tools`: EffectAnalyzer bis IrSuperoptimizer.Result

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `EffectAnalyzer`

```text
final class EffectAnalyzer
```

Escape- und Effektanalyse (`#5339`): klassifiziert Funktionen nach Seiteneffekten und meldet `@pure`-Funktionen, die nicht rein sind. State sind die veränderlichen Modulvariablen (`var`) und jede Modulvariable, deren Felder irgendwo beschrieben werden. KIR selbst kennt keine Modulvariablen; die State-Analyse läuft deshalb auf dem Kernsprachen-AST (`analyzeSource`), `analyze(KagayakiIr.Module)` erkennt in KIR nur I/O über Host-Builtins. Effekte pflanzen sich über Aufrufe und als Wert weitergereichte Funktionen fort. Ein Feldschreiben ist nur dann effektfrei, wenn das Ziel nachweislich nicht entkommen ist, also eine in der Funktion per Konstruktor erzeugte lokale Variable. Nicht auflösbare Aufrufe (Importe, Funktionsparameter) sind `Effect#UNKNOWN`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Map<String, Set<EffectAnalyzer.Effect>> analyze(KagayakiIr.Module module)` | Klassifiziert KIR-Funktionen; Host-Builtins außer den rein rechnenden gelten als I/O. | `module`: KIR-Modul | Effekte je Funktion | – |
| `static EffectAnalyzer.Report analyzeSource(String sourceFile, String source)` | Prüft Typen und analysiert eine Kernsprachen-Quelle. | `sourceFile`: Dateiname für Positionen<br>`source`: vJava-Quelltext | Effekte und Meldungen | `IllegalArgumentException`: bei Typfehlern |
| `static EffectAnalyzer.Report analyze(VJavaCoreAst.ModuleUnit unit)` | Analysiert ein geparstes Modul. | `unit`: Modul | Effekte und Meldungen | – |

## `EffectAnalyzer.Effect`

```text
static final enum EffectAnalyzer.Effect
```

Seiteneffekt; eine Funktion ohne Effekte ist rein.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `READS_STATE` | Liest State. |
| `WRITES_STATE` | Schreibt State oder verändert ein von außen sichtbares Objekt. |
| `IO` | Ein-/Ausgabe, Kanäle, Tasks, Zeit. |
| `UNKNOWN` | Aufruf, dessen Ziel nicht bekannt ist. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static EffectAnalyzer.Effect[] values()` | – | – | – | – |
| `static EffectAnalyzer.Effect valueOf(String name)` | – | `name` | – | – |

## `EffectAnalyzer.Report`

```text
static final record EffectAnalyzer.Report
```

Ergebnis der Analyse.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `effects` | `Map<String, Set<EffectAnalyzer.Effect>>` | Effekte je Funktion (leer = rein) |
| `violations` | `List<EffectAnalyzer.Violation>` | Meldungen zu `@pure`-Funktionen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(Map<String, Set<EffectAnalyzer.Effect>> effects, List<EffectAnalyzer.Violation> violations)` | – | `effects`<br>`violations` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, Set<EffectAnalyzer.Effect>> effects()` | – | – | – | – |
| `List<EffectAnalyzer.Violation> violations()` | – | – | – | – |

## `EffectAnalyzer.Violation`

```text
static final record EffectAnalyzer.Violation
```

Meldung zu einer als `@pure` annotierten, nicht reinen Funktion.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `function` | `String` | Funktionsname |
| `line` | `int` | 1-basierte Zeile der Deklaration |
| `column` | `int` | 1-basierte Spalte |
| `effects` | `Set<EffectAnalyzer.Effect>` | festgestellte Effekte |
| `message` | `String` | Meldungstext |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Violation(String function, int line, int column, Set<EffectAnalyzer.Effect> effects, String message)` | – | `function`<br>`line`<br>`column`<br>`effects`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String function()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `int column()` | – | – | – | – |
| `Set<EffectAnalyzer.Effect> effects()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `EnergyProbe`

```text
final class EnergyProbe
```

Energie-Sonde (`#5585`), der prüfbare Rechenteil. Berechnet den Energieverbrauch einer Szene in mWh auf zwei Wegen: aus der Akkuentladung zwischen zwei `dumpsys battery`-Ständen und aus einer Leistungsreihe in mW per Trapezintegration. Das Auslesen am Gerät und die Anzeige im Studio sind nicht enthalten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static EnergyProbe.BatterySnapshot parseBatteryDump(String dump)` | Liest Ladestand, Spannung und Ladungszähler aus der Ausgabe von `dumpsys battery`. | `dump`: Ausgabe des Befehls | gelesener Akkustand | `IllegalArgumentException`: wenn ein Feld fehlt oder keine Zahl ist |
| `static double dischargeMilliWattHours(EnergyProbe.BatterySnapshot start, EnergyProbe.BatterySnapshot end)` | Energie aus der Akkuentladung: Ladungsverlust mal mittlere Spannung. | `start`: Akkustand am Anfang<br>`end`: Akkustand am Ende | verbrauchte Energie in mWh | `IllegalArgumentException`: wenn der Akku während der Messung geladen wurde |
| `static double integrateMilliWattHours(List<EnergyProbe.PowerSample> samples)` | Energie aus einer Leistungsreihe per Trapezregel. | `samples`: mindestens zwei Messwerte mit streng aufsteigenden Zeitpunkten | verbrauchte Energie in mWh | `IllegalArgumentException`: wenn weniger als zwei Werte vorliegen oder die Zeit nicht aufsteigt |
| `static EnergyProbe.SceneEnergy measureScene(String scene, List<EnergyProbe.PowerSample> samples)` | Energieverbrauch einer benannten Szene aus einer Leistungsreihe. | `scene`: Szenenname<br>`samples`: Leistungsreihe der Szene | Ergebnis der Szene | – |

## `EnergyProbe.BatterySnapshot`

```text
static final record EnergyProbe.BatterySnapshot
```

Akkustand aus `dumpsys battery`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `levelPercent` | `int` | Ladestand in Prozent |
| `voltageMilliVolt` | `int` | Spannung in mV |
| `chargeCounterMicroAmpHour` | `long` | Ladungszähler in µAh |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BatterySnapshot(int levelPercent, int voltageMilliVolt, long chargeCounterMicroAmpHour)` | – | `levelPercent`<br>`voltageMilliVolt`<br>`chargeCounterMicroAmpHour` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int levelPercent()` | – | – | – | – |
| `int voltageMilliVolt()` | – | – | – | – |
| `long chargeCounterMicroAmpHour()` | – | – | – | – |

## `EnergyProbe.PowerSample`

```text
static final record EnergyProbe.PowerSample
```

Ein Leistungsmesswert.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `millis` | `long` | Zeitpunkt in Millisekunden, streng aufsteigend in einer Reihe |
| `milliwatts` | `double` | Leistungsaufnahme in mW |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PowerSample(long millis, double milliwatts)` | – | `millis`<br>`milliwatts` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long millis()` | – | – | – | – |
| `double milliwatts()` | – | – | – | – |

## `EnergyProbe.SceneEnergy`

```text
static final record EnergyProbe.SceneEnergy
```

Energieverbrauch einer Szene.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `scene` | `String` | Szenenname |
| `milliWattHours` | `double` | verbrauchte Energie in mWh |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SceneEnergy(String scene, double milliWattHours)` | – | `scene`<br>`milliWattHours` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String scene()` | – | – | – | – |
| `double milliWattHours()` | – | – | – | – |

## `ExperimentalSyntaxGate`

```text
final class ExperimentalSyntaxGate
```

Feature-Gate für experimentelle vJava-Syntax (`#5419`). Experimentelle Syntaxerweiterungen werden per Dateikopf aktiviert, etwa `#![feature(pipe)]`. Der Kopf ist der Bereich vor der ersten Anweisung; nur dort wird die Angabe gelesen. Verwendet eine Datei ein Experiment-Konstrukt, ohne das Feature zu aktivieren, meldet `check(String)` eine Diagnose mit Aktivierungshinweis. Strings und Zeilenkommentare werden beim Suchen übersprungen. Die Nutzung aktivierter Features zählt `usageCounts()` im Speicher mit. Die Klasse ist bewusst vom Parser entkoppelt: Aufrufer entscheiden, ob sie den Gate vor dem Parsen ausführen. Die Zählung lebt nur im Arbeitsspeicher, eine Persistenz ist nicht vorgesehen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CODE_NOT_ENABLED` | `String` | `"EXPERIMENTAL_NOT_ENABLED"` | Diagnosecode: Konstrukt eines nicht aktivierten Features. |
| `CODE_UNKNOWN_FEATURE` | `String` | `"EXPERIMENTAL_UNKNOWN_FEATURE"` | Diagnosecode: unbekannter Feature-Name im Dateikopf. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ExperimentalSyntaxGate()` | Erstellt einen Gate ohne gesammelte Nutzungsdaten. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ExperimentalSyntaxGate.Result check(String source)` | Prüft einen Quelltext auf nicht aktivierte experimentelle Konstrukte. | `source`: Quelltext einer `.vjava`-Datei | Ergebnis mit Diagnosen und Nutzungszählung | – |
| `Map<String, Long> usageCounts()` | Liefert die über alle Prüfungen summierte Nutzung aktivierter Features. | – | Kopie der Zählung je Feature-Name | – |

## `ExperimentalSyntaxGate.Diagnostic`

```text
static final record ExperimentalSyntaxGate.Diagnostic
```

Eine Gate-Diagnose.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `code` | `String` | maschinenlesbarer Diagnosecode |
| `feature` | `String` | betroffenes Feature bzw. der unbekannte Name |
| `line` | `int` | 1-basierte Zeile |
| `message` | `String` | menschenlesbare Meldung mit Aktivierungshinweis |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Diagnostic(String code, String feature, int line, String message)` | – | `code`<br>`feature`<br>`line`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String code()` | – | – | – | – |
| `String feature()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `ExperimentalSyntaxGate.Feature`

```text
static final enum ExperimentalSyntaxGate.Feature
```

Bekannte experimentelle Features.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PIPE` | Pipe-Operator `\|>`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ExperimentalSyntaxGate.Feature[] values()` | – | – | – | – |
| `static ExperimentalSyntaxGate.Feature valueOf(String name)` | – | `name` | – | – |
| `String id()` | Liefert den Namen, unter dem das Feature im Dateikopf aktiviert wird. | – | Feature-Name, z. B. `pipe` | – |
| `Pattern marker()` | Liefert das Muster, das das Konstrukt im Quelltext erkennt. | – | Konstrukt-Muster | – |
| `String description()` | Liefert eine kurze Beschreibung für Diagnosen. | – | Beschreibung des Konstrukts | – |
| `static Optional<ExperimentalSyntaxGate.Feature> ofId(String id)` | Sucht ein Feature über seinen Namen. | `id`: Feature-Name | das Feature oder leer, wenn der Name unbekannt ist | – |

## `ExperimentalSyntaxGate.Result`

```text
static final record ExperimentalSyntaxGate.Result
```

Ergebnis einer Prüfung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `enabled` | `Set<String>` | im Dateikopf aktivierte, bekannte Features |
| `diagnostics` | `List<ExperimentalSyntaxGate.Diagnostic>` | gefundene Diagnosen in Zeilenreihenfolge |
| `usage` | `Map<String, Integer>` | Anzahl der Konstrukte je aktiviertem Feature |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(Set<String> enabled, List<ExperimentalSyntaxGate.Diagnostic> diagnostics, Map<String, Integer> usage)` | Erstellt ein Ergebnis mit unveränderlichen Kopien der Listen und Mengen. | `enabled`: aktivierte Features<br>`diagnostics`: Diagnosen<br>`usage`: Nutzungszählung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isClean()` | Prüft, ob keine Diagnose anfiel. | – | `true`, wenn die Datei den Gate besteht | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Set<String> enabled()` | – | – | – | – |
| `List<ExperimentalSyntaxGate.Diagnostic> diagnostics()` | – | – | – | – |
| `Map<String, Integer> usage()` | – | – | – | – |

## `ExportPreFlightChecker`

```text
final class ExportPreFlightChecker
```

Self-contained release readiness validator for KAGAYAKI projects prior to standalone export. Verifies project directory existence, `project.vjava.json` loading and metadata completeness (`title`, `version`, `entryLabel`), `VJavaLinter#lint(Path)`, non-empty `assets/`, and `tl/` translation presence (reported as `CheckStatus#WARN` when absent), producing a structured `PreFlightReport` with a Markdown checklist.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ExportPreFlightChecker()` | Creates a new `ExportPreFlightChecker`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ExportPreFlightChecker.PreFlightReport check(Path projectRoot)` | Runs all release pre-flight checks against `projectRoot`. | `projectRoot`: root directory of the KAGAYAKI project (must not be `null`) | immutable `PreFlightReport` | – |

## `ExportPreFlightChecker.CheckItem`

```text
static final record ExportPreFlightChecker.CheckItem
```

Individual check item in a `PreFlightReport`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | concise check name |
| `status` | `ExportPreFlightChecker.CheckStatus` | resulting `CheckStatus` |
| `details` | `String` | human-readable explanation of the check result |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CheckItem(String name, ExportPreFlightChecker.CheckStatus status, String details)` | Validates check name and status, normalizing null details to empty string. | `name`<br>`status`<br>`details` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `ExportPreFlightChecker.CheckStatus status()` | – | – | – | – |
| `String details()` | – | – | – | – |

## `ExportPreFlightChecker.CheckStatus`

```text
static final enum ExportPreFlightChecker.CheckStatus
```

Outcome status of a single pre-flight validation check.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PASS` | Check succeeded without issues. |
| `WARN` | Non-fatal warning that does not block release readiness. |
| `FAIL` | Critical failure that blocks release export. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ExportPreFlightChecker.CheckStatus[] values()` | – | – | – | – |
| `static ExportPreFlightChecker.CheckStatus valueOf(String name)` | – | `name` | – | – |

## `ExportPreFlightChecker.PreFlightReport`

```text
static final record ExportPreFlightChecker.PreFlightReport
```

Aggregated pre-flight validation report with release readiness flag and Markdown summary.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `readyForRelease` | `boolean` | `true` when no `CheckItem` has `CheckStatus#FAIL` |
| `checks` | `List<ExportPreFlightChecker.CheckItem>` | unmodifiable ordered list of evaluated `CheckItem` entries |
| `summaryMarkdown` | `String` | Markdown-formatted checklist summarizing all checks |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PreFlightReport(boolean readyForRelease, List<ExportPreFlightChecker.CheckItem> checks, String summaryMarkdown)` | Normalizes null check list and summary Markdown values. | `readyForRelease`<br>`checks`<br>`summaryMarkdown` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean readyForRelease()` | – | – | – | – |
| `List<ExportPreFlightChecker.CheckItem> checks()` | – | – | – | – |
| `String summaryMarkdown()` | – | – | – | – |

## `ExtensionWalkthrough`

```text
final class ExtensionWalkthrough
```

Onboarding-Rundgang für Editor-Erweiterungen (`#5378`): Projektanlage, Ausführen und Debuggen als Schrittfolge. Jeder Schritt nennt einen Befehl, der im Repository existieren muss. Der Rundgang ist als Daten modelliert. Ein VSCode-Walkthrough-Manifest oder ein IntelliJ-Tipp ist daraus noch nicht erzeugt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<ExtensionWalkthrough.Step> steps()` | Liefert die Schritte in Reihenfolge. | – | unveränderliche Liste | – |
| `static List<String> unresolvedCommands(Set<String> gradleTasks, Set<String> cliFlags)` | Prüft, ob jeder Befehl im Repository auffindbar ist. | `gradleTasks`: Namen der Gradle-Tasks aus `build.gradle`<br>`cliFlags`: CLI-Flags aus `Main.java`, z. B. `--create-template` | Problemtexte je Schritt; leer, wenn der Rundgang vollständig durchlaufbar ist | – |

## `ExtensionWalkthrough.Step`

```text
static final record ExtensionWalkthrough.Step
```

Ein Schritt des Rundgangs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutige Kennung |
| `title` | `String` | Überschrift |
| `instruction` | `String` | Anleitung in einem Satz |
| `command` | `String` | Befehl: `./gradlew <task>` oder ein CLI-Flag wie `--create-template` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Step(String id, String title, String instruction, String command)` | Prüft, dass alle Felder gesetzt sind. | `id`: Kennung<br>`title`: Überschrift<br>`instruction`: Anleitung<br>`command`: Befehl | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String title()` | – | – | – | – |
| `String instruction()` | – | – | – | – |
| `String command()` | – | – | – | – |

## `ExternalEditorHotReload`

```text
final class ExternalEditorHotReload implements AutoCloseable
```

Hot-Reload aus externen Editoren (`#5360`): pollt in einem Daemon-Thread den `HotReloadWatcher` eines Projekts und ruft bei jeder Änderung an `.vjava`-Skripten oder der Projektdatei den Callback auf, etwa `StudioBridge#onReload()`. Die Erkennung läuft unabhängig vom Editor: Speichern in VS Code oder IntelliJ ändert nur die Datei auf dem Datenträger. Ein Fehler im Callback oder beim Scan beendet den Poll-Thread nicht; der letzte Fehler bleibt über `lastError()` abfragbar.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ExternalEditorHotReload(Path projectRoot, long pollIntervalMillis, Consumer<HotReloadWatcher.ReloadDelta> onChange)` | Erstellt einen Hot-Reload-Watcher für ein Projekt. Noch nicht gestartet, siehe `start()`. | `projectRoot`: vorhandenes KAGAYAKI-Projektverzeichnis<br>`pollIntervalMillis`: Abfrageintervall in Millisekunden, muss größer als 0 sein<br>`onChange`: Callback mit dem Änderungsdelta, nie `null` | `NullPointerException`: wenn ein Argument `null` ist<br>`IllegalArgumentException`: wenn das Intervall nicht positiv ist oder das Verzeichnis fehlt |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void start()` | Startet den Hintergrund-Poll. Der aktuelle Dateistand dient als Ausgangsbasis, ohne Callback. Mehrfacher Aufruf ist wirkungslos. | – | – | `UncheckedIOException`: wenn das Projekt beim ersten Scan nicht gelesen werden kann |
| `RuntimeException lastError()` | Liefert den letzten Fehler aus Scan oder Callback, oder `null`, wenn seit dem Start keiner auftrat. | – | letzter Laufzeitfehler oder `null` | – |
| `void close()` | Stoppt den Hintergrund-Poll. Ein späterer Aufruf von `start()` ist nicht vorgesehen. | – | – | – |

## `FarmLifeSimStarter`

```text
final class FarmLifeSimStarter
```

Spielkern und Vorlagen-Generator des Starter-Templates `FARMING_LIFE_SIM` (`#3040`): ein Dorf-Grundstück mit 24 bewirtschaftbaren Bodenfeldern, drei Saatgutsorten, einer Gießkanne (Ausdauerkosten je Feld über `FarmSimClock`), einer Versandkiste (Verkaufserlöse über `Wallet`) und zwei NPC-Tagesplänen. Die Pflanzen-Zeiten stammen aus `FarmingTickSubsystem#CROPS`, die Wachstums- und Gießlogik aus `FarmSimClock`; Verkaufserlöse laufen über `Wallet`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PLOT_COUNT` | `int` | `24` | Anzahl bewirtschaftbarer Bodenfelder. |
| `CURRENCY` | `String` | `"gold"` | Währung der Verkaufserlöse. |
| `SELL_PRICES` | `Map<String, Long>` | – | Verkaufspreis je Ernte-Einheit der drei Saatgutsorten. |
| `MAX_WATERINGS_PER_DAY` | `int` | `20` | Höchstzahl an Gießvorgängen je Tag (Ausdauer geteilt durch Gießkosten). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FarmLifeSimStarter()` | Erzeugt ein Grundstück am ersten Tag ohne Regen. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> npcIds()` | Liefert die IDs der beiden Dorf-NPCs mit Tagesplan. | – | NPC-IDs (`mira`, `tomas`) | – |
| `static List<FarmLifeSimStarter.NpcScheduleEntry> npcSchedule(String npcId)` | Liefert den vollständigen Tagesplan eines Dorf-NPCs über alle vier Tageszeiten. | `npcId`: NPC-ID (`"mira"` oder `"tomas"`) | Tagesplaneinträge von Morgen bis Nacht | `IllegalArgumentException`: bei unbekannter NPC-ID |
| `FarmLifeSimStarter.NpcScheduleEntry currentNpcSchedule(String npcId)` | Liefert den aktuellen Tagesplaneintrag eines NPCs für das laufende `dayPart()`-Segment. | `npcId`: NPC-ID | aktueller Tagesplaneintrag | – |
| `String npcLocation(String npcId)` | Liefert den aktuellen Aufenthaltsort eines NPCs. | `npcId`: NPC-ID | Ortsname | – |
| `boolean plant(int plot, String seed)` | Pflanzt eine Saatgutsorte auf einem leeren Feld. | `plot`: Feldindex (`0..23`)<br>`seed`: Saatgutsorte aus `FarmingTickSubsystem#CROPS` | `true`, wenn gepflanzt | `IllegalArgumentException`: bei unbekannter Saatgutsorte oder ungültigem Feld |
| `boolean water(int plot)` | Gießt ein bepflanztes Feld mit der Gießkanne für den laufenden Tag. | `plot`: Feldindex | `true`, wenn bewässert | – |
| `FarmSimClock.DayPart advanceDayPart()` | Schaltet das Tageszeit-Segment eine Stufe weiter (`MORNING -> DAY -> EVENING -> NIGHT`). | – | neues Segment | – |
| `FarmSimClock.DayPart dayPart()` | Liefert das aktuelle Tageszeit-Segment. | – | Tageszeit-Segment | – |
| `int stamina()` | Liefert die verbleibende Tagesausdauer der Gießkanne. | – | Ausdauer | – |
| `void endDay()` | Beendet den Tag: Wachstum und Verdunstung laufen, der nächste Tag beginnt mit voller Ausdauer. | – | – | – |
| `int harvestRipe()` | Erntet alle reifen, noch nicht geernteten Felder in die Versandkiste. | – | Anzahl der neu geernteten Felder | – |
| `int shippingBoxCount()` | Liefert die Anzahl der aktuell in der Versandkiste liegenden Ernten. | – | Inhalt der Versandkiste | – |
| `long shipBox()` | Verkauft den Inhalt der Versandkiste zu `SELL_PRICES` und leert sie. | – | erzielter Erlös in `CURRENCY` | – |
| `int day()` | Liefert den aktuellen Spieltag (ab 1). | – | Spieltag | – |
| `int completedDays()` | Liefert die Anzahl abgeschlossener Tage. | – | beendete Tage | – |
| `boolean isRipe(int plot)` | Liefert, ob ein Feld reif ist. | `plot`: Feldindex | `true`, wenn reif | – |
| `int growth(int plot)` | Liefert den Wachstumsstand eines Feldes. | `plot`: Feldindex | Wachstumsstufe | – |
| `long balance()` | Liefert das Goldguthaben. | – | Guthaben in `CURRENCY` | – |

## `FarmLifeSimStarter.NpcScheduleEntry`

```text
static final record FarmLifeSimStarter.NpcScheduleEntry
```

Tagesplaneintrag eines Dorf-NPCs für ein `FarmSimClock.DayPart`-Segment.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `npcId` | `String` | technische NPC-ID |
| `displayName` | `String` | Anzeigename |
| `dayPart` | `FarmSimClock.DayPart` | Tageszeit-Segment |
| `location` | `String` | Aufenthaltsort im Dorf |
| `activity` | `String` | Tätigkeit in diesem Zeitfenster |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NpcScheduleEntry(String npcId, String displayName, FarmSimClock.DayPart dayPart, String location, String activity)` | – | `npcId`<br>`displayName`<br>`dayPart`<br>`location`<br>`activity` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String npcId()` | – | – | – | – |
| `String displayName()` | – | – | – | – |
| `FarmSimClock.DayPart dayPart()` | – | – | – | – |
| `String location()` | – | – | – | – |
| `String activity()` | – | – | – | – |

## `FarmLifeSimStarter.Session`

```text
static final class FarmLifeSimStarter.Session
```

Schrittweise spielbare Sitzung des Farming-Templates für `@->{ ... }<<`-Skriptblöcke mit Save/Load-sicherem Aktionsprotokoll im `StateStore` (`#3040`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `WATERED_PLOTS` | `int` | `20` | Anzahl Felder, die täglich gegossen werden (`{@value #MAX_WATERINGS_PER_DAY}`). |
| `TURNIP_PLOTS` | `int` | `10` | Anzahl Rüben-Felder in der Standard-Bepflanzung (Reifezeit 3 Tage). |
| `POTATO_WATERED_PLOTS` | `int` | `8` | Anzahl gegossener Kartoffel-Felder (Reifezeit 4 Tage). |
| `PUMPKIN_PLOTS` | `int` | `2` | Anzahl gegossener Kürbis-Felder (Reifezeit 6 Tage). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Session()` | Erzeugt eine neue Hof-Sitzung an Tag 1. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FarmLifeSimStarter.Session fromState(StateStore state)` | Stellt eine Sitzung aus dem `StateStore` wieder her oder beginnt eine leere Sitzung. | `state`: Spielzustand | wiederhergestellte oder neue Sitzung | – |
| `void plantStarterPlotLayout()` | Bepflanzt alle 24 Felder mit den drei Saatgutsorten (`turnip`, `potato`, `pumpkin`); die Felder 20 bis 23 dienen als ungegossene Kontrollgruppe. | – | – | – |
| `void waterManagedPlots()` | Gießt die 20 bewirtschafteten Felder mit der Gießkanne (verbraucht die Tagesausdauer). | – | – | – |
| `void advanceDayPart()` | Schaltet das Tageszeit-Segment eine Stufe weiter und aktualisiert damit die NPC-Tagespläne. | – | – | – |
| `void endDay()` | Beendet den Spieltag über `FarmLifeSimStarter#endDay()`. | – | – | – |
| `void harvestAndShip()` | Erntet alle reifen Felder in die Versandkiste und verkauft deren Inhalt für Gold. | – | – | – |
| `int ripeWateredCount()` | Liefert die Anzahl der reifen Felder innerhalb der gegossenen Felder `0..19`. | – | reife gegossene Felder | – |
| `int ripeUnwateredCount()` | Liefert die Anzahl der reifen Felder innerhalb der ungegossenen Kontrollfelder `20..23`. | – | reife ungegossene Felder | – |
| `void syncToStage(StateStore state, SceneController scene)` | Überträgt den gesamten Hofzustand samt NPC-Standorten in den `StateStore` und positioniert Sprites. | `state`: Spielzustand<br>`scene`: Bühnencontroller (optional `null`) | – | – |
| `FarmLifeSimStarter farm()` | Liefert den zugrunde liegenden Hof-Spielkern. | – | Hof-Spielkern | – |
| `int lastHarvested()` | Liefert die zuletzt geerntete Feldzahl. | – | geerntete Felder | – |
| `long lastShippedRevenue()` | Liefert den zuletzt erzielten Versandkisten-Erlös. | – | Erlös in Gold | – |

## `FastCdcChunker`

```text
final class FastCdcChunker
```

Content-Defined-Chunking nach FastCDC (Xia et al., USENIX ATC 2016) mit rollendem Gear-Hash (`#2827`). Je Byte gilt `fp = (fp << 1) + GEAR[b]`; ein Schnitt erfolgt, wenn die oberen Bits von `fp` unter der aktuellen Maske null sind. „Normalized Chunking“ (Stufe 2) nutzt bis zur Durchschnittsgröße eine strengere Maske (`log2(avg) + 2` Bits) und danach eine lockerere (`log2(avg) - 2` Bits); die ersten `min` Bytes eines Chunks werden übersprungen (Cut-Point-Skipping), bei `max` wird hart geschnitten. Weil die Grenzen nur vom Inhalt der letzten 64 Bytes abhängen, verschieben Einfügungen/Löschungen nur die Chunks in ihrer Nähe. Die Gear-Tabelle wird deterministisch aus SplitMix64 erzeugt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FastCdcChunker(int minSize, int avgSize, int maxSize)` | Erzeugt einen Chunker. | `minSize`: Mindestgröße (≥ 64)<br>`avgSize`: Zielgröße, Zweierpotenz zwischen `minSize` und `maxSize`<br>`maxSize`: Höchstgröße | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FastCdcChunker forArchives()` | Standardparameter für `.vpak`-Deltas: 16 KiB / 64 KiB / 256 KiB. | – | Chunker | – |
| `int maxSize()` | Liefert die maximale Chunk-Größe. | – | Höchstgröße in Bytes | – |
| `int cut(byte[] data, int off, int len)` | Bestimmt die Länge des nächsten Chunks ab `off`. | `data`: Puffer<br>`off`: Startindex<br>`len`: verfügbare Bytes (am Stromende ggf. weniger als `maxSize`) | Chunk-Länge (`1 .. min(len, maxSize)`) | – |
| `long chunk(ReadableByteChannel source, FastCdcChunker.ChunkSink sink)` | Zerlegt einen Strom vollständig in Chunks. | `source`: Quelle (wird bis zum Ende gelesen, nicht geschlossen)<br>`sink`: Empfänger | Anzahl Bytes | `IOException`: bei Lesefehlern oder Fehlern des Empfängers |

## `FastCdcChunker.ChunkSink`

```text
static interface FastCdcChunker.ChunkSink
```

Empfänger für gefundene Chunks.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void accept(long streamOffset, byte[] data, int off, int len)` | Meldet einen Chunk. | `streamOffset`: Position des Chunks im Strom<br>`data`: Puffer mit dem Chunk<br>`off`: Startindex im Puffer<br>`len`: Chunk-Länge | – | `IOException`: wenn der Empfänger scheitert |

## `FileIconTheme`

```text
final class FileIconTheme
```

Datei-Icon-Theme für die Engine-Formate (`#5380`): `.vjava`, `.kagshader`, `.kagvfx`, `.kagrec`, `.vpak` und `.ksav`. Jede Endung erhält ein eigenes SVG-Icon mit eindeutiger ID. Erzeugt wird ein VSCode-Icon-Theme (JSON plus SVG-Dateien). Die Registrierung im IntelliJ-Plugin fehlt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ENGINE_ICONS` | `List<FileIconTheme.Icon>` | – | Alle Engine-Dateiendungen mit Icon. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String svg(FileIconTheme.Icon icon)` | Erzeugt das SVG eines Icons: farbiges Rechteck mit weißer Beschriftung. | `icon`: Icon | SVG-Text | – |
| `static String toVsCodeIconTheme()` | Erzeugt das VSCode-Icon-Theme (`iconDefinitions` und `fileExtensions`). | – | JSON-Text; die Icon-Pfade zeigen auf `icons/<id>.svg` | – |
| `static Map<String, Path> write(Path dir)` | Schreibt das Icon-Theme: `icon-theme.json` und je Icon eine SVG-Datei unter `icons/`. | `dir`: Zielverzeichnis | Pfade je relativem Namen | `IOException`: wenn Dateien nicht geschrieben werden können |

## `FileIconTheme.Icon`

```text
static final record FileIconTheme.Icon
```

Icon einer Dateiendung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `extension` | `String` | Endung ohne Punkt |
| `label` | `String` | Zwei Buchstaben im Icon |
| `color` | `String` | Hintergrundfarbe als `#rrggbb`, mit weißer Schrift AA-lesbar |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Icon(String extension, String label, String color)` | Prüft, dass alle Felder gesetzt sind. | `extension`: Endung<br>`label`: Beschriftung<br>`color`: Farbe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String id()` | Eindeutige Icon-ID, abgeleitet von der Endung. | – | ID der Form `kag-<endung>` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String extension()` | – | – | – | – |
| `String label()` | – | – | – | – |
| `String color()` | – | – | – | – |

## `FlowCoverageGraph`

```text
final class FlowCoverageGraph
```

Färbt den Story-Flow-Graphen nach Besuchsabdeckung aggregierter Playtests (`#1331`). Ein Playtest-Log ist die Folge der betretenen Labels. Eine Kante gilt nur dann als besucht, wenn beide Labels in einem Log unmittelbar aufeinander folgen; die Prozentzahl ist der Anteil der Logs. Grün = alle Logs, Bernstein = ein Teil, Rot = keiner (0 %). Mehrere Kanten zwischen denselben Labels teilen die Zahl.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void record(ScriptRuntime runtime, List<String> log)` | Schreibt jedes betretene Label der Laufzeit in `log`. Vor `ScriptRuntime#start()` aufrufen. | `runtime`: Laufzeit<br>`log`: Ziel | – | – |
| `static FlowCoverageGraph.Result analyze(ScriptFlowGraphExporter.FlowGraph graph, List<List<String>> logs)` | Berechnet die Abdeckung. | `graph`: Flow-Graph<br>`logs`: Playtest-Logs | gefärbter Graph | – |

## `FlowCoverageGraph.Coverage`

```text
static final record FlowCoverageGraph.Coverage
```

Abdeckung eines Elements.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `percent` | `double` | Anteil der Logs in Prozent |
| `shade` | `FlowCoverageGraph.Shade` | Farbstufe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Coverage(double percent, FlowCoverageGraph.Shade shade)` | – | `percent`<br>`shade` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double percent()` | – | – | – | – |
| `FlowCoverageGraph.Shade shade()` | – | – | – | – |

## `FlowCoverageGraph.Result`

```text
static final record FlowCoverageGraph.Result
```

Gefärbter Graph.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `labels` | `Map<String, FlowCoverageGraph.Coverage>` | Abdeckung je Label |
| `edges` | `Map<ScriptFlowGraphExporter.FlowEdge, FlowCoverageGraph.Coverage>` | Abdeckung je Kante (ohne die synthetische Einstiegskante und Screen-Kanten) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(Map<String, FlowCoverageGraph.Coverage> labels, Map<ScriptFlowGraphExporter.FlowEdge, FlowCoverageGraph.Coverage> edges)` | – | `labels`<br>`edges` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toMermaid()` | Rendert den Graphen als Mermaid-Flowchart mit Farben. | – | Mermaid-Text | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, FlowCoverageGraph.Coverage> labels()` | – | – | – | – |
| `Map<ScriptFlowGraphExporter.FlowEdge, FlowCoverageGraph.Coverage> edges()` | – | – | – | – |

## `FlowCoverageGraph.Shade`

```text
static final enum FlowCoverageGraph.Shade
```

Farbstufe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GREEN` | In allen Logs. |
| `AMBER` | In einem Teil der Logs. |
| `RED` | Nie besucht. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FlowCoverageGraph.Shade[] values()` | – | – | – | – |
| `static FlowCoverageGraph.Shade valueOf(String name)` | – | `name` | – | – |
| `String hex()` | Liefert die Farbe. | – | Hex-Farbe | – |

## `FontCoverage`

```text
final class FontCoverage
```

Glyphen-Abdeckung einer TTF/OTF-Schrift gegen die aktiven `tl/`-Sprachen (`#1281`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Map<String, SortedSet<Integer>> requiredByLanguage(Path projectRoot)` | Sammelt je Sprache alle in `tl/<sprache>/` verwendeten Zeichen; Deutsch verlangt zusätzlich die Umlaute. | `projectRoot`: Projekt | Sprache zu Codepoints | – |
| `static List<Integer> missing(OpenTypeFontFile font, SortedSet<Integer> required)` | Fehlende Glyphen. | `font`: Schrift<br>`required`: benötigte Codepoints | Codepoints ohne Glyphe | – |

## `FontPreviewView`

```text
final class FontPreviewView extends UiNode
```

Abdeckungstabelle je Sprache; fehlende Glyphen erscheinen als rote Lücken (`#1281`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CELL` | `float` | `24.0` | Zellgröße. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FontPreviewView(OpenTypeFontFile font, Map<String, SortedSet<Integer>> required)` | Baut die Tabelle. | `font`: Schrift<br>`required`: Sprache zu Codepoints aus `FontCoverage#requiredByLanguage` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |

## `FontSubsetterService`

```text
final class FontSubsetterService
```

Deterministisches Font-Subsetting für `.vpak`-Release-Builds (`#2626`) in reinem Java (Ersatz für `hb_subset`). Ermittelt alle in `.vjava`-Skripten, `tl/`-Übersetzungen und Projekt-JSON verwendeten Codepoints zuzüglich eines dynamischen UI-Zeichensatzes (`DEFAULT_UI_CHARSET`) und entfernt alle übrigen Glyphen aus TrueType-Schriften (`glyf`-Umrisse): Glyph-IDs werden kompakt neu nummeriert (Komponenten zusammengesetzter Glyphen werden mitgenommen und umgeschrieben), `cmap`, `hmtx`, `loca`, `glyf`, `maxp`, `hhea`, `head` und `post` (Version 3) werden neu geschrieben, `OS/2`, `name` und Hinting-Tabellen bleiben erhalten. Bei TrueType glyph-ID-abhängige Layout- und Zusatztabellen (`GSUB`, `GPOS`, `GDEF`, `kern`, `vmtx` …) werden verworfen — das Subsetting ist daher für Dialog-/UI-Schriften (z. B. CJK) gedacht, nicht für Schriften, die komplexes Shaping benötigen. Bei CFF-basierten `.otf`-Dateien (auch CID-keyed) bleiben die Glyph-IDs und damit Metriken und Kerning erhalten; nur unbenutzte Umrisse und Unterprogramme werden geleert (`#1997`). Aus `.ttc`-Sammlungen wird die erste Schrift übernommen, denn nur diese lädt die Engine. CFF2 bleibt unverändert. Gleiche Eingaben ergeben bitidentische Ausgaben.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_UI_CHARSET` | `String` | – | Dynamischer UI-Zeichensatz (druckbares ASCII, deutsche Sonderzeichen, typografische Zeichen). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FontSubsetterService()` | Erzeugt den Dienst. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SortedSet<Integer> collectProjectCodepoints(Path projectRoot)` | Sammelt alle Codepoints aus `.vjava`-, `.json`- und `.java`-Dateien eines Projekts (inklusive `tl/`), ohne `saves/`, `build/` und `dist/`. | `projectRoot`: Projektwurzel | sortierte Codepoints (ohne Steuerzeichen) | `IOException`: bei Lesefehlern |
| `List<FontSubsetterService.SubsetResult> subsetProjectFonts(Path projectRoot, Path outputRoot, String extraCharacters)` | Subsettet alle TrueType-Schriften (`.ttf`/`.otf`) unter `projectRoot/assets` auf die Projekt-Codepoints plus `DEFAULT_UI_CHARSET` und `extraCharacters`; die Ausgaben landen unter gleichem relativen Pfad in `outputRoot`. | `projectRoot`: Projektwurzel<br>`outputRoot`: Zielverzeichnis (z. B. Staging-Verzeichnis des `.vpak`-Builds)<br>`extraCharacters`: zusätzliche dynamische Zeichen (z. B. Namenseingabe), darf leer sein | Ergebnisse je Schrift in sortierter Pfadreihenfolge | `IOException`: bei Lese-/Schreibfehlern |
| `FontSubsetterService.SubsetFont subset(byte[] fontBytes, Set<Integer> codepoints)` | Subsettet eine Schrift auf die angegebenen Codepoints. | `fontBytes`: Quellschrift<br>`codepoints`: benötigte Codepoints | Ausgabeschrift und Kennzahlen | `IllegalArgumentException`: bei ungültigen Schriftdaten |

## `FontSubsetterService.SubsetFont`

```text
static final record FontSubsetterService.SubsetFont
```

Subset-Ergebnis im Speicher.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `fontBytes` | `byte[]` | Ausgabeschrift |
| `result` | `FontSubsetterService.SubsetResult` | Kennzahlen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SubsetFont(byte[] fontBytes, FontSubsetterService.SubsetResult result)` | Kopiert die Schriftbytes. | `fontBytes`: Ausgabeschrift<br>`result`: Kennzahlen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] fontBytes()` | Liefert eine Kopie der Schriftbytes. | – | Schriftbytes | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `FontSubsetterService.SubsetResult result()` | – | – | – | – |

## `FontSubsetterService.SubsetResult`

```text
static final record FontSubsetterService.SubsetResult
```

Ergebnis des Subsettings einer Schrift.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `source` | `Path` | Quelldatei (oder `null` bei In-Memory-Subsetting) |
| `target` | `Path` | Zieldatei (oder `null`) |
| `originalBytes` | `long` | Größe der Quelldatei |
| `subsetBytes` | `long` | Größe der Ausgabe |
| `originalGlyphs` | `int` | Glyphen der Quelle |
| `subsetGlyphs` | `int` | Glyphen der Ausgabe |
| `covered` | `SortedSet<Integer>` | abgedeckte angeforderte Codepoints |
| `missing` | `SortedSet<Integer>` | angeforderte, in der Quelle nicht vorhandene Codepoints (ohne Steuerzeichen) |
| `subsetApplied` | `boolean` | `false`, wenn die Schrift unverändert übernommen wurde (z. B. CFF2) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SubsetResult(Path source, Path target, long originalBytes, long subsetBytes, int originalGlyphs, int subsetGlyphs, SortedSet<Integer> covered, SortedSet<Integer> missing, boolean subsetApplied)` | Kopiert die Mengen unveränderlich. | `source`: Quelle<br>`target`: Ziel<br>`originalBytes`: Quellgröße<br>`subsetBytes`: Zielgröße<br>`originalGlyphs`: Quellglyphen<br>`subsetGlyphs`: Zielglyphen<br>`covered`: abgedeckte Codepoints<br>`missing`: fehlende Codepoints<br>`subsetApplied`: Subsetting angewendet | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double reduction()` | Liefert die relative Größenreduktion. | – | `1 - subset/original` (0 bei leerer Quelle) | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path source()` | – | – | – | – |
| `Path target()` | – | – | – | – |
| `long originalBytes()` | – | – | – | – |
| `long subsetBytes()` | – | – | – | – |
| `int originalGlyphs()` | – | – | – | – |
| `int subsetGlyphs()` | – | – | – | – |
| `SortedSet<Integer> covered()` | – | – | – | – |
| `SortedSet<Integer> missing()` | – | – | – | – |
| `boolean subsetApplied()` | – | – | – | – |

## `FormatterCli`

```text
final class FormatterCli
```

Kommandozeilen-Formatter `vjfmt` für `.vjava`-Dateien (`#5241`). Aufruf: `vjfmt [--check] [--diff] [--stdin] [--root <dir>] <pfad>...`. Verzeichnisse werden rekursiv nach `.vjava`-Dateien durchsucht. Dateien werden parallel auf einem begrenzten Pool formatiert; die Ausgabe erfolgt in sortierter Pfadreihenfolge. Exit-Codes: `0` ok, `1` unformatierte Dateien bei `--check`/`--diff`, `2` Nutzungs- oder Verarbeitungsfehler.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `EXIT_OK` | `int` | `0` | Exit-Code: alles formatiert bzw. erfolgreich. |
| `EXIT_UNFORMATTED` | `int` | `1` | Exit-Code: unformatierte Dateien in `--check`- oder `--diff`-Modus. |
| `EXIT_ERROR` | `int` | `2` | Exit-Code: Nutzungs- oder Verarbeitungsfehler. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void main(String[] args)` | Einstiegspunkt der JVM; beendet den Prozess mit dem Exit-Code aus `run`. | `args`: Kommandozeilenargumente | – | – |
| `static int run(String[] args, InputStream in, PrintStream out, PrintStream err)` | Führt den Formatter mit den übergebenen Argumenten aus. | `args`: Argumente (Flags und Pfade)<br>`in`: Standardeingabe für `--stdin`<br>`out`: Standardausgabe<br>`err`: Fehlerausgabe | Exit-Code (`EXIT_OK`, `EXIT_UNFORMATTED` oder `EXIT_ERROR`) | – |

## `FormatterConfig`

```text
final record FormatterConfig
```

Formatter-Einstellungen für `.vjava`-Dateien aus `.vjavafmt.toml` (`#5240`). Unterstützt wird eine kleine TOML-Teilmenge: Zeilen `schluessel = wert` mit ganzzahligen Werten, Booleans (`true`/`false`) und Zeichenketten in doppelten Anführungszeichen, dazu Kommentare ab `#` und Leerzeilen. Unbekannte Schlüssel, Tabellen und Syntaxfehler werden abgelehnt. Vererbung: `resolve(Path, Path)` liest alle `.vjavafmt.toml` vom Dateiverzeichnis bis zur Wurzel. Die nähere Datei gewinnt je Schlüssel; nicht gesetzte Schlüssel bleiben aus der übergeordneten Datei bzw. aus den Standardwerten erhalten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | maximale Zeilenbreite in Zeichen (`40..240`) |
| `indent` | `int` | Leerzeichen je Einrückungsebene (`1..8`) |
| `braceStyle` | `String` | `same_line` oder `next_line` für die öffnende Klammer am Zeilenende |
| `dialogueWrap` | `boolean` | wenn `true`, werden Zeilen mit Dialogtext auch an Leerzeichen umgebrochen |
| `maxBlankLines` | `int` | maximale Anzahl aufeinanderfolgender Leerzeilen (`0..5`) |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FILE_NAME` | `String` | `".vjavafmt.toml"` | Dateiname der Konfiguration. |
| `MAX_FILE_BYTES` | `int` | `16384` | Maximale Größe einer Konfigurationsdatei in Byte. |
| `BRACE_SAME_LINE` | `String` | `"same_line"` | Erlaubte Klammerstile. |
| `BRACE_NEXT_LINE` | `String` | `"next_line"` | Erlaubte Klammerstile. |
| `DEFAULTS` | `FormatterConfig` | – | Standardkonfiguration. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FormatterConfig(int width, int indent, String braceStyle, boolean dialogueWrap, int maxBlankLines)` | Validiert alle Werte. | `width`: Zeilenbreite<br>`indent`: Einrückung<br>`braceStyle`: Klammerstil<br>`dialogueWrap`: Dialogumbruch<br>`maxBlankLines`: Leerzeilen | `FormatterConfigException`: bei ungültigen Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FormatterConfig parse(String text, FormatterConfig base)` | Parst den Inhalt einer Konfigurationsdatei auf Basis der Standardwerte. | `text`: TOML-Teilmenge<br>`base`: Werte, die nicht gesetzt sind | neue Konfiguration | `FormatterConfigException`: bei Syntax- oder Wertefehlern |
| `static FormatterConfig resolve(Path file, Path root)` | Liefert die wirksame Konfiguration für eine Datei: alle `.vjavafmt.toml` vom Verzeichnis der Datei bis einschließlich `root` werden von der Wurzel zur Datei hin angewendet. | `file`: Quelldatei<br>`root`: Wurzelverzeichnis der Suche (Obergrenze) | wirksame Konfiguration | `IOException`: bei Lesefehlern |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int indent()` | – | – | – | – |
| `String braceStyle()` | – | – | – | – |
| `boolean dialogueWrap()` | – | – | – | – |
| `int maxBlankLines()` | – | – | – | – |

## `FormatterConfig.FormatterConfigException`

```text
static final class FormatterConfig.FormatterConfigException extends RuntimeException
```

Fehler bei ungültiger Formatter-Konfiguration.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FormatterConfigException(String message)` | Erzeugt die Ausnahme. | `message`: Beschreibung | – |

## `FormatterPlayground`

```text
final class FormatterPlayground implements AutoCloseable
```

Lokale Webseite zum Ausprobieren der Formatter-Optionen mit Live-Ergebnis und Export als `{@value FormatterConfig#FILE_NAME}` (`#5389`); unter `/tour` läuft die Sprach-Tour `VJavaTour` (`#5393`). Die Seite formatiert nicht selbst, sondern ruft den Server, der denselben `VJavaFormatter` wie `FormatterCli` nutzt. Der Server lauscht nur auf `127.0.0.1` und lehnt fremde `Host`-Kopfzeilen ab; er schreibt keine Dateien.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FormatterPlayground start(int port)` | Startet den Server auf `127.0.0.1`. | `port`: Port; `0` wählt einen freien | laufender Playground | `IOException`: wenn der Port nicht geöffnet werden kann |
| `int port()` | Liefert den Port. | – | gebundener Port | – |
| `void close()` | – | – | – | – |
| `static String exportToml(FormatterConfig config)` | Schreibt die Optionen als Inhalt einer `{@value FormatterConfig#FILE_NAME}`; alle Schlüssel sind gesetzt, damit übergeordnete Dateien nichts überschreiben. | `config`: Optionen | Dateiinhalt | – |
| `static void main(String[] args)` | Startet den Playground und läuft bis zum Abbruch. | `args`: optional der Port (Standard 8765) | – | `IOException`: wenn der Port nicht geöffnet werden kann |

## `FountainExporter`

```text
final class FountainExporter
```

Fountain-Export des Drehbuchs (`#1364`): Szenen als Überschrift, Handlung als Aktionszeilen und Sprecher als Charakterzeile mit Dialog. Die Szenen werden in topologischer Reihenfolge der Sprungkanten geschrieben; Zyklen werden in Einfügereihenfolge angehängt. Die Ausgabe ist mit `FountainImporter` wieder einlesbar.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> topologicalOrder(List<FountainExporter.ScriptScene> scenes)` | Ordnet die Szenen topologisch nach ihren Sprungkanten. Kanten zu unbekannten Labels werden ignoriert; Szenen auf einem Zyklus behalten ihre Einfügereihenfolge am Ende. | `scenes`: Szenen in Einfügereihenfolge | Labels in topologischer Reihenfolge | – |
| `static String export(List<FountainExporter.ScriptScene> scenes)` | Schreibt das Drehbuch als Fountain-Text. | `scenes`: Szenen in Einfügereihenfolge | Fountain-Dokument mit Zeilenumbrüchen `\n` | – |

## `FountainExporter.Line`

```text
static final record FountainExporter.Line
```

Eine Zeile einer Szene.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `speaker` | `String` | Sprecher, `null` oder leer für Handlung |
| `text` | `String` | Text der Zeile |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Line(String speaker, String text)` | Prüft den Text. | `speaker`<br>`text` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String speaker()` | – | – | – | – |
| `String text()` | – | – | – | – |

## `FountainExporter.ScriptScene`

```text
static final record FountainExporter.ScriptScene
```

Eine Szene des Drehbuchs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `label` | `String` | Labelname |
| `heading` | `String` | Szenenüberschrift, z. B. `INT. KÜCHE - TAG` |
| `lines` | `List<FountainExporter.Line>` | Zeilen der Szene in Reihenfolge |
| `successors` | `List<String>` | Labels, zu denen die Szene springt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScriptScene(String label, String heading, List<FountainExporter.Line> lines, List<String> successors)` | Kopiert die Listen und prüft die Pflichtfelder. | `label`<br>`heading`<br>`lines`<br>`successors` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String label()` | – | – | – | – |
| `String heading()` | – | – | – | – |
| `List<FountainExporter.Line> lines()` | – | – | – | – |
| `List<String> successors()` | – | – | – | – |

## `FountainImporter`

```text
final class FountainImporter
```

Fountain-Drehbuch-Import (`#5375`): Szenenüberschriften werden Labels, Dialoge Sprecherzeilen mit `define … = Character(…)`, Handlungstext wird Erzählzeile; die Szenen sind in Reihenfolge verkettet. Titelseite, Notizen, Kommentare, Abschnitte, Synopsen und Übergänge werden nicht gesprochen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FountainImporter.Result importScript(String source)` | Importiert ein Fountain-Drehbuch. | `source`: Dateiinhalt | Ergebnis | – |

## `FountainImporter.Result`

```text
static final record FountainImporter.Result
```

Importergebnis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `vjava` | `String` | erzeugtes Skript |
| `scenes` | `Map<String, String>` | Szenenüberschrift (Original) je Labelname, in Reihenfolge |
| `characters` | `Map<String, String>` | Bezeichner auf Charaktername |
| `dialogues` | `int` | Zahl der Sprecherzeilen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(String vjava, Map<String, String> scenes, Map<String, String> characters, int dialogues)` | Kopiert die Sammlungen. | `vjava`<br>`scenes`<br>`characters`<br>`dialogues` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void writeTo(Path target, String title)` | Schreibt ein lauffähiges Projekt. | `target`: Projektverzeichnis<br>`title`: Titel | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String vjava()` | – | – | – | – |
| `Map<String, String> scenes()` | – | – | – | – |
| `Map<String, String> characters()` | – | – | – | – |
| `int dialogues()` | – | – | – | – |

## `FrameCapture`

```text
final class FrameCapture
```

Aufgezeichneter GPU-Frame (`#4645`): geordnete Liste aller Pässe mit ihren Draws und Dispatches sowie Ressourcen-Snapshots (Attachments am Pass-Ende, optional nach einzelnen Draws). Ein Capture ist unveränderlich und enthält die rohen Rücklesebytes der Attachments im jeweiligen `AttachmentFormat`; die Dekodierung zur Anzeige übernimmt `decode(Snapshot)`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FrameCapture(String label, List<FrameCapture.Pass> passes, long captureNanos)` | Erzeugt ein Capture. | `label`: Name des Frames<br>`passes`: Pässe in Reihenfolge<br>`captureNanos`: Dauer der Aufzeichnung inklusive Rücklesen in Nanosekunden | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String label()` | Liefert den Namen. | – | Name | – |
| `List<FrameCapture.Pass> passes()` | Liefert die Pässe. | – | Pässe | – |
| `long captureNanos()` | Liefert die Dauer der Aufzeichnung. | – | Nanosekunden | – |
| `int drawCount()` | Zählt alle Draws. | – | Draws | – |
| `int dispatchCount()` | Zählt alle Dispatches. | – | Dispatches | – |
| `List<FrameCapture.Command> commands()` | Liefert alle Befehle in Frame-Reihenfolge. | – | Befehle | – |
| `static FrameCapture.DecodedImage decode(FrameCapture.Snapshot snapshot)` | Dekodiert einen Snapshot für die Anzeige. | `snapshot`: Snapshot | dekodiertes Bild | – |

## `FrameCapture.AttachmentDesc`

```text
static final record FrameCapture.AttachmentDesc
```

Beschreibung eines Attachments.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name im Pass (z. B. `albedo`) |
| `format` | `AttachmentFormat` | Pixelformat |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AttachmentDesc(String name, AttachmentFormat format, int width, int height)` | Prüft die Angaben. | `name`<br>`format`<br>`width`<br>`height` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int byteSize()` | Liefert die erwartete Bytezahl eines Snapshots. | – | Bytes | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `AttachmentFormat format()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |

## `FrameCapture.Command`

```text
static final record FrameCapture.Command
```

Ein Draw oder Dispatch.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `index` | `int` | laufende Nummer im Frame (über alle Pässe) |
| `kind` | `FrameCapture.CommandKind` | Art |
| `label` | `String` | Beschriftung |
| `count` | `long` | Vertexzahl (Draw) bzw. Gesamtzahl der Work-Groups (Dispatch) |
| `instances` | `int` | Instanzzahl (Draw) bzw. `1` |
| `boundResources` | `List<String>` | Namen der gebundenen Ressourcen |
| `snapshots` | `List<FrameCapture.Snapshot>` | Attachment-Snapshots direkt nach diesem Befehl (leer, wenn nicht aufgezeichnet) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Command(int index, FrameCapture.CommandKind kind, String label, long count, int instances, List<String> boundResources, List<FrameCapture.Snapshot> snapshots)` | Kopiert die Listen. | `index`<br>`kind`<br>`label`<br>`count`<br>`instances`<br>`boundResources`<br>`snapshots` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int index()` | – | – | – | – |
| `FrameCapture.CommandKind kind()` | – | – | – | – |
| `String label()` | – | – | – | – |
| `long count()` | – | – | – | – |
| `int instances()` | – | – | – | – |
| `List<String> boundResources()` | – | – | – | – |
| `List<FrameCapture.Snapshot> snapshots()` | – | – | – | – |

## `FrameCapture.CommandKind`

```text
static final enum FrameCapture.CommandKind
```

Art eines Befehls im Pass.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DRAW` | Zeichenaufruf. |
| `DISPATCH` | Compute-Dispatch. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FrameCapture.CommandKind[] values()` | – | – | – | – |
| `static FrameCapture.CommandKind valueOf(String name)` | – | `name` | – | – |

## `FrameCapture.DecodedImage`

```text
static final record FrameCapture.DecodedImage
```

Dekodiertes Attachment für die Anzeige.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Attachmentname |
| `format` | `AttachmentFormat` | Quellformat |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |
| `rgba8` | `byte[]` | Anzeigebild RGBA8 (Gamma-kodiert, Tiefe als Grauwert min..max) |
| `min` | `float[]` | kleinster dekodierter Wert je Kanal (R, G, B, A) |
| `max` | `float[]` | größter dekodierter Wert je Kanal |
| `values` | `float[]` | dekodierte lineare Werte `width·height·4` (R, G, B, A) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DecodedImage(String name, AttachmentFormat format, int width, int height, byte[] rgba8, float[] min, float[] max, float[] values)` | – | `name`<br>`format`<br>`width`<br>`height`<br>`rgba8`<br>`min`<br>`max`<br>`values` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float[] pixel(int x, int y)` | Liest einen dekodierten Pixelwert. | `x`: Spalte<br>`y`: Zeile (0 = erste zurückgelesene Zeile) | vier Werte (R, G, B, A) | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `AttachmentFormat format()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `byte[] rgba8()` | – | – | – | – |
| `float[] min()` | – | – | – | – |
| `float[] max()` | – | – | – | – |
| `float[] values()` | – | – | – | – |

## `FrameCapture.Pass`

```text
static final record FrameCapture.Pass
```

Ein Render- oder Compute-Pass.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `index` | `int` | Nummer im Frame |
| `name` | `String` | Name |
| `attachments` | `List<FrameCapture.AttachmentDesc>` | Attachments (leer bei reinen Compute-Pässen) |
| `commands` | `List<FrameCapture.Command>` | Befehle in Aufzeichnungsreihenfolge |
| `endSnapshots` | `List<FrameCapture.Snapshot>` | Snapshots aller Attachments am Pass-Ende |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Pass(int index, String name, List<FrameCapture.AttachmentDesc> attachments, List<FrameCapture.Command> commands, List<FrameCapture.Snapshot> endSnapshots)` | Kopiert die Listen. | `index`<br>`name`<br>`attachments`<br>`commands`<br>`endSnapshots` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int index()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `List<FrameCapture.AttachmentDesc> attachments()` | – | – | – | – |
| `List<FrameCapture.Command> commands()` | – | – | – | – |
| `List<FrameCapture.Snapshot> endSnapshots()` | – | – | – | – |

## `FrameCapture.Snapshot`

```text
static final record FrameCapture.Snapshot
```

Rohdaten eines Attachments zu einem Zeitpunkt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `desc` | `FrameCapture.AttachmentDesc` | Beschreibung |
| `data` | `byte[]` | rohe Pixelbytes (Zeile 0 zuerst, wie zurückgelesen) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Snapshot(FrameCapture.AttachmentDesc desc, byte[] data)` | Prüft die Datenlänge und kopiert die Bytes. | `desc`<br>`data` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] data()` | Liefert eine Kopie der Pixelbytes. | – | Kopie | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `FrameCapture.AttachmentDesc desc()` | – | – | – | – |

## `FrameCaptureInspector`

```text
final class FrameCaptureInspector extends UiNode
```

Viewer für einen `FrameCapture` (`#4645`): links die Liste aller Pässe, Draws und Dispatches (virtualisiert, das Mausrad scrollt), rechts die Attachments des gewählten Eintrags. Ein Klick auf einen Eintrag wählt ihn, ein Klick auf ein Attachment dekodiert dessen Snapshot (`FrameCapture#decode`) und zeigt Format, Größe sowie Wertebereich; `probe(int, int)` liest einzelne Pixel. Bei einem Befehl mit eigenem Snapshot (Aufzeichnung mit `drawSnapshotInterval`) zeigt der Viewer dessen Zustand, sonst den Zustand am Pass-Ende. Das dekodierte Bild liegt als `selectedImage()` vor; eine Texturdarstellung im Studio-Fenster ist noch nicht verdrahtet, ebenso fehlt die Einbindung in das `StudioWindowController`-Layout.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ROW_HEIGHT` | `float` | `26.0` | Höhe einer Listenzeile. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FrameCaptureInspector(FrameCapture capture)` | Erzeugt den Viewer. | `capture`: aufgezeichneter Frame | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `FrameCapture capture()` | Liefert den Frame. | – | Capture | – |
| `int entryCount()` | Liefert die Zahl der Listeneinträge (Pässe plus Befehle). | – | Einträge | – |
| `List<String> visibleRows()` | Liefert die Texte der aktuell sichtbaren Zeilen. | – | Texte | – |
| `int firstVisibleEntry()` | Liefert den ersten sichtbaren Eintrag. | – | Index | – |
| `List<TextButton> attachmentButtons()` | Liefert die Knöpfe der Attachments des gewählten Eintrags. | – | Knöpfe | – |
| `String infoText()` | Liefert den Text der Infozeile. | – | Text | – |
| `FrameCapture.DecodedImage selectedImage()` | Liefert das zuletzt per Klick dekodierte Attachment. | – | Bild oder `null` | – |
| `float[] probe(int x, int y)` | Liest einen Pixel des gewählten Attachments. | `x`: Spalte<br>`y`: Zeile | RGBA linear | `IllegalStateException`: wenn kein Attachment gewählt ist |
| `void selectEntry(int entryIndex)` | Wählt einen Eintrag (wie ein Klick auf die Zeile). | `entryIndex`: Index der Zeile in der Gesamtliste | – | – |
| `FrameCapture.DecodedImage selectAttachment(int attachmentIndex)` | Wählt ein Attachment des gewählten Eintrags (wie ein Klick auf den Knopf) und dekodiert es. | `attachmentIndex`: Index | dekodiertes Bild | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |

## `FrameCaptureRecorder`

```text
final class FrameCaptureRecorder
```

Zeichnet einen Frame als `FrameCapture` auf (`#4645`): Pässe, Draws, Dispatches und Attachment-Snapshots über einen `AttachmentReader`. Aufrufreihenfolge: `beginFrame(String)`, je Pass `beginPass`, dazwischen `recordDraw`/`recordDispatch`, `endPass()`, am Ende `endFrame()`. Am Pass-Ende wird jedes Attachment zurückgelesen; mit `drawSnapshotInterval > 0` zusätzlich nach jedem n-ten Befehl. Der Recorder ist nicht thread-sicher und gehört zum Render-Thread (Rücklesen braucht dort den GL-Kontext).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FrameCaptureRecorder(int drawSnapshotInterval)` | Erzeugt einen Recorder. | `drawSnapshotInterval`: `0`: Snapshots nur am Pass-Ende; `n > 0`: zusätzlich nach jedem n-ten Befehl | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void beginFrame(String label)` | Beginnt einen Frame. | `label`: Name | – | – |
| `void beginPass(String name, List<FrameCapture.AttachmentDesc> passAttachments, FrameCaptureRecorder.AttachmentReader attachmentReader)` | Beginnt einen Pass. | `name`: Name<br>`passAttachments`: Attachments (leer bei Compute-Pässen)<br>`attachmentReader`: Leser für die Attachments | – | – |
| `void recordDraw(String label, long vertexCount, int instanceCount, List<String> boundResources)` | Zeichnet einen Draw auf. | `label`: Beschriftung<br>`vertexCount`: Vertexzahl<br>`instanceCount`: Instanzzahl<br>`boundResources`: Namen der gebundenen Ressourcen | – | – |
| `void recordDispatch(String label, int groupsX, int groupsY, int groupsZ, List<String> boundResources)` | Zeichnet einen Dispatch auf. | `label`: Beschriftung<br>`groupsX`: Work-Groups in X<br>`groupsY`: Work-Groups in Y<br>`groupsZ`: Work-Groups in Z<br>`boundResources`: Namen der gebundenen Ressourcen | – | – |
| `void endPass()` | Beendet den Pass und liest alle Attachments zurück. | – | – | – |
| `FrameCapture endFrame()` | Beendet den Frame. | – | das fertige Capture | – |

## `FrameCaptureRecorder.AttachmentReader`

```text
static interface FrameCaptureRecorder.AttachmentReader
```

Liest den aktuellen Inhalt eines Attachments zurück.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] read(FrameCapture.AttachmentDesc desc)` | Liest ein Attachment. | `desc`: Beschreibung (Name, Format, Größe) | rohe Pixelbytes in `desc.format()`, Länge `desc.byteSize()` | – |

## `GameVfsAndModServices`

```text
final class GameVfsAndModServices
```

Chapter 10 unified Virtual File System (`GameVfs`), prioritized Mod/DLC layering with conflict &amp; cycle detection, bad-mod crash quarantine, starter mod generation, isolated plugin hot-reload classloading, path-traversal guards, and multi-module \`.vjava\` resolution (`#0771`–`#0773`, `#0781`, `#0798`, `#0817`, `#0823`, `#0827`, `#0838`, `#0847`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String normalizeSafeRelativePath(String relativePath)` | Normalized path sanitization guard shared by `GameVfs` (`#0798`, `#0817`). | `relativePath`: candidate virtual path | clean forward-slash relative path | `SecurityException`: if path escapes root or contains illegal segments |

## `GameVfsAndModServices.GameVfs`

```text
static final class GameVfsAndModServices.GameVfs
```

Unified read-only Virtual File System unifying prioritized Mods, mounted DLC `.vpak`s, base archive/directory, and classpath defaults (`#0771`, `#0773`, `#0781`, `#0798`, `#0817`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GameVfs()` | Creates an empty `GameVfs`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void mountModDirectory(Path modDir)` | Registers an active mod directory at the end of the mod chain (later adds override earlier). | `modDir`: normalized root directory of mod | – | – |
| `void mountAdditionalVpak(VpakArchiver.VpakArchive archive)` | Mounts an additional DLC/episode `.vpak` archive transparently into the VFS tree (`#0773`). | `archive`: opened `VpakArchiver.VpakArchive` | – | – |
| `void mountBaseDirectory(Path baseDir)` | Registers a base project filesystem directory (normalized via `toAbsolutePath().normalize()`) (`#0817`). | `baseDir`: base project directory | – | – |
| `void registerClasspathDefault(String relativePath, byte[] bytes)` | Registers fallback classpath/in-memory bytes. | `relativePath`: virtual resource path<br>`bytes`: resource payload bytes | – | – |
| `Optional<byte[]> readBytes(String relativePath)` | Resolves and reads resource bytes respecting priority order: Mods (newest override) -&gt; DLC \`.vpak\`s -&gt; Base dirs -&gt; Classpath defaults (`#0781`). | `relativePath`: virtual asset path | resource bytes if found | `IOException`: if I/O read fails<br>`SecurityException`: if `relativePath` attempts traversal |

## `GameVfsAndModServices.ModManager`

```text
static final class GameVfsAndModServices.ModManager
```

Manages `mods.json` ordering, conflict reporting, dependency cycle rejection, crash quarantine disabling bad mods cleanly on next boot, and starter mod generation (`#0771`, `#0772`, `#0823`, `#0827`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ModManager()` | Creates a `ModManager`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void markModCrashQuarantined(String modId)` | Marks a crashing mod as quarantined/disabled for the next boot (`#0827`). | `modId`: failing mod identifier | – | – |
| `boolean isQuarantined(String modId)` | Returns whether `modId` is currently quarantined due to a previous crash (`#0827`). | `modId`: mod identifier | `true` if quarantined | – |
| `List<GameVfsAndModServices.ModManager.ModDescriptor> resolveLoadOrder(List<GameVfsAndModServices.ModManager.ModDescriptor> mods)` | Validates dependencies and returns topological load order, rejecting cyclic dependencies with `IllegalStateException` (`#0772`). | `mods`: candidate mods | ordered list of enabled, non-quarantined mods ready to mount | – |
| `static List<GameVfsAndModServices.ModManager.ModConflictReport> detectFileConflicts(List<GameVfsAndModServices.ModManager.ModDescriptor> mods)` | Detects file-level override collisions across active mods (`#0772`). | `mods`: active ordered mods | list of `ModConflictReport` entries | – |
| `static Path createStarterModTemplate(Path projectRoot, String modId)` | Scaffolds a starter mod under `mods/<modId>/` with `plugin.json` and sample override script (`#0823`). | `projectRoot`: root project directory<br>`modId`: mod folder ID | created mod root directory | `IOException`: if writing scaffold files fails |

## `GameVfsAndModServices.ModManager.ModConflictReport`

```text
static final record GameVfsAndModServices.ModManager.ModConflictReport
```

Overlap conflict warning when two enabled mods modify the same file (`#0772`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `filePath` | `String` | relative path modified by multiple mods |
| `modIds` | `List<String>` | conflicting mod IDs in load order (last wins) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ModConflictReport(String filePath, List<String> modIds)` | – | `filePath`<br>`modIds` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String filePath()` | – | – | – | – |
| `List<String> modIds()` | – | – | – | – |

## `GameVfsAndModServices.ModManager.ModDescriptor`

```text
static final record GameVfsAndModServices.ModManager.ModDescriptor
```

Declared mod metadata entry in `mods.json`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | mod identifier |
| `enabled` | `boolean` | whether enabled by player |
| `dependencies` | `List<String>` | required mod IDs loaded beforehand |
| `touchedFiles` | `List<String>` | relative asset/script paths modified by this mod |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ModDescriptor(String id, boolean enabled, List<String> dependencies, List<String> touchedFiles)` | Defensively copies lists. | `id`<br>`enabled`<br>`dependencies`<br>`touchedFiles` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `boolean enabled()` | – | – | – | – |
| `List<String> dependencies()` | – | – | – | – |
| `List<String> touchedFiles()` | – | – | – | – |

## `GameVfsAndModServices.PluginHotReloader`

```text
static final class GameVfsAndModServices.PluginHotReloader implements AutoCloseable
```

Manages hot-reloadable plugin JARs over isolated `URLClassLoader` closing old loaders cleanly (`#0838`) plus multi-module \`.vjava\` dependency lookup (`#0847`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PluginHotReloader()` | Creates a `PluginHotReloader`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `URLClassLoader reload(List<Path> jarOrDirPaths)` | Replaces any existing isolated `URLClassLoader`, closing the previous loader cleanly, and opens a fresh loader for `jarOrDirPaths` (`#0838`). | `jarOrDirPaths`: plugin JAR/directory paths | newly opened `URLClassLoader` | `IOException`: if closing prior loader or building URLs fails |
| `boolean hasActiveLoader()` | Returns whether an active plugin classloader is loaded. | – | `true` if active | – |
| `int getReloadCount()` | Returns reload invocation count. | – | reload count | – |
| `void close()` | – | – | – | `IOException` |
| `static Optional<Path> resolveModuleScript(List<Path> moduleRoots, String moduleName)` | Resolves reusable `.vjava` module dependency paths by namespace (`#0847`). | `moduleRoots`: configured shared library directories<br>`moduleName`: requested library package name (e.g. `"inventory_pack"`) | resolved module script path if present | – |
| `static boolean isValidModsJson(String modsJson)` | Parses valid JSON syntax check cleanly on mod manifests (\`mods.json\`) (`#0772`). | `modsJson`: raw `mods.json` text | true if syntactically valid JSON | – |

## `GiBakeJob`

```text
final class GiBakeJob
```

Hintergrund-Job für GI-Lightmap-Bakes (`#4642`): backt eine Liste von Lightmap-Atlanten nacheinander mit dem `PathTracedLightmapBaker`, kann pausiert, abgebrochen und später fortgesetzt werden und schreibt jedes Ergebnis als KTX2 (`VK_FORMAT_R16G16B16A16_SFLOAT`) in ein Projektverzeichnis. Abbruch-Sicherheit: Jeder Atlas wird zuerst in `<name>.ktx2.part` geschrieben und erst nach vollständigem Schreiben atomar nach `<name>.ktx2` verschoben. Beim Abbruch (und beim Start nach einem Absturz) werden `.part`-Dateien gelöscht, sodass nie halbfertige Dateien liegen bleiben. Ein Manifest (`{@value #MANIFEST}`) hält je fertigem Atlas Fingerabdruck der Eingabe und SHA-256 der Datei; ein neuer Job mit derselben Eingabe überspringt geprüfte Atlanten und setzt am ersten unfertigen Atlas fort (der laufende Atlas wird komplett neu gebacken, die Samples sind deterministisch). Der Job läuft auf einem eigenen Daemon-Thread; Pause und Abbruch greifen zwischen zwei Sample-Blöcken.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MANIFEST` | `String` | `"gi-bake.manifest.json"` | Dateiname des Manifests im Ausgabeverzeichnis. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GiBakeJob(Path outputDir, List<GiBakeJob.AtlasSpec> atlases, int batchSamples, long seed)` | Erzeugt einen Job. | `outputDir`: Ausgabeverzeichnis (wird angelegt)<br>`atlases`: Atlanten in Backreihenfolge<br>`batchSamples`: Samples je Block zwischen zwei Pause-/Abbruch-Prüfungen<br>`seed`: Zufallsstartwert (Atlas `i` verwendet `seed + i`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addListener(Consumer<GiBakeJob> listener)` | Registriert einen Beobachter, der nach jedem Sample-Block und jedem Zustandswechsel auf dem Job-Thread aufgerufen wird. | `listener`: Beobachter | – | – |
| `void start()` | Startet den Job im Hintergrund. | – | – | `IllegalStateException`: wenn der Job bereits gestartet wurde |
| `void pause()` | Hält den Job vor dem nächsten Sample-Block an. | – | – | – |
| `void resume()` | Setzt einen pausierten Job fort. | – | – | – |
| `void cancel()` | Bricht den Job ab; halbfertige Dateien werden gelöscht, fertige Atlanten bleiben. | – | – | – |
| `GiBakeJob.State await(long timeoutMillis)` | Wartet auf das Ende des Jobs. | `timeoutMillis`: längste Wartezeit | Endzustand (oder aktueller Zustand bei Zeitüberschreitung) | `InterruptedException`: bei Unterbrechung |
| `GiBakeJob.State state()` | Liefert den Zustand. | – | Zustand | – |
| `Throwable failure()` | Liefert den Fehler eines gescheiterten Jobs. | – | Fehler oder `null` | – |
| `List<GiBakeJob.AtlasSpec> atlases()` | Liefert die Atlanten. | – | Beschreibungen | – |
| `GiBakeJob.AtlasState atlasState(int index)` | Liefert den Zustand eines Atlas. | `index`: Atlas | Zustand | – |
| `double atlasProgress(int index)` | Liefert den Fortschritt eines Atlas. | `index`: Atlas | Anteil `0..1` | – |
| `double overallProgress()` | Liefert den Gesamtfortschritt. | – | Mittel der Atlas-Fortschritte | – |
| `int bakedAtlasCount()` | Zählt die in diesem Lauf tatsächlich gebackenen Atlanten (ohne übernommene). | – | gebackene Atlanten | – |
| `Path outputFile(int index)` | Liefert den Pfad der fertigen KTX2-Datei eines Atlas. | `index`: Atlas | Pfad | – |

## `GiBakeJob.AtlasSpec`

```text
static final record GiBakeJob.AtlasSpec
```

Beschreibung eines Atlas.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Dateiname ohne Endung (`[A-Za-z0-9_-]+`) |
| `surfaces` | `List<PathTracedLightmapBaker.Surface>` | Szene des Atlas |
| `texelsPerSide` | `int` | Texel je Seite und gebackener Fläche |
| `samples` | `int` | Ziel-Samples je Texel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AtlasSpec(String name, List<PathTracedLightmapBaker.Surface> surfaces, int texelsPerSide, int samples)` | Prüft Name und Größen. | `name`<br>`surfaces`<br>`texelsPerSide`<br>`samples` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `List<PathTracedLightmapBaker.Surface> surfaces()` | – | – | – | – |
| `int texelsPerSide()` | – | – | – | – |
| `int samples()` | – | – | – | – |

## `GiBakeJob.AtlasState`

```text
static final enum GiBakeJob.AtlasState
```

Zustand eines einzelnen Atlas.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PENDING` | Wartet. |
| `BAKING` | Wird gebacken. |
| `DONE` | In diesem Lauf fertig gebacken. |
| `RESUMED` | Aus einem früheren Lauf übernommen (Manifest und SHA-256 geprüft). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GiBakeJob.AtlasState[] values()` | – | – | – | – |
| `static GiBakeJob.AtlasState valueOf(String name)` | – | `name` | – | – |

## `GiBakeJob.State`

```text
static final enum GiBakeJob.State
```

Zustand des Gesamtjobs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `IDLE` | Noch nicht gestartet. |
| `RUNNING` | Läuft. |
| `PAUSED` | Pausiert zwischen zwei Sample-Blöcken. |
| `CANCELLED` | Abgebrochen; keine halbfertigen Dateien. |
| `COMPLETED` | Alle Atlanten fertig. |
| `FAILED` | Mit Fehler beendet. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GiBakeJob.State[] values()` | – | – | – | – |
| `static GiBakeJob.State valueOf(String name)` | – | `name` | – | – |

## `GiBakeJobPanel`

```text
final class GiBakeJobPanel extends UiNode
```

Studio-Panel „GI-Bake“ (`#4642`): Knöpfe Starten, Pausieren/Weiter und Abbrechen steuern einen `GiBakeJob` im Hintergrund, je Lightmap-Atlas zeigt ein Fortschrittsbalken (`Bar`) mit Statuszeile den Stand. „Starten“ erzeugt über die Fabrik einen neuen Job; nach einem Abbruch setzt er dank Manifest am ersten unfertigen Atlas fort. Das Panel liest den Job in `update(double)`; es ist noch nicht in das `StudioWindowController`- Layout eingehängt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GiBakeJobPanel(Supplier<GiBakeJob> jobFactory)` | Erzeugt das Panel. | `jobFactory`: erzeugt bei „Starten“ einen frischen Job (jeweils mit Ausgabeverzeichnis des Projekts) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `GiBakeJob job()` | Liefert den laufenden oder zuletzt gestarteten Job. | – | Job oder `null` | – |
| `TextButton startButton()` | Knopf „Starten“. | – | Knopf | – |
| `TextButton pauseButton()` | Knopf „Pausieren“ bzw. „Weiter“. | – | Knopf | – |
| `TextButton cancelButton()` | Knopf „Abbrechen“. | – | Knopf | – |
| `List<Bar> atlasBars()` | Liefert die Fortschrittsbalken (einer je Atlas). | – | Balken | – |
| `List<String> atlasLabels()` | Liefert die Statuszeilen (eine je Atlas). | – | Texte | – |
| `String summaryText()` | Liefert die Zusammenfassung. | – | Text | – |
| `void update(double dt)` | – | `dt` | – | – |
| `void refresh()` | Liest Zustand und Fortschritt aus dem Job und aktualisiert Balken, Zeilen und Knöpfe. | – | – | – |

## `GlFramebufferReader`

```text
final class GlFramebufferReader implements FrameCaptureRecorder.AttachmentReader
```

Liest Attachments eines OpenGL-Framebuffer-Objekts für den `FrameCaptureRecorder` zurück (`#4645`) per `glReadPixels` in ihrem eigenen Format (kein Umweg über RGBA8). Das Ergebnis hat Zeile 0 oben (OpenGL liefert unten zuerst; die Zeilen werden umgedreht). Der aufrufende Thread braucht den GL-Kontext.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlFramebufferReader(int framebuffer, Map<String, Integer> colorIndex, String depthName)` | Erzeugt einen Leser. | `framebuffer`: FBO-Name<br>`colorIndex`: Attachmentname → Index des Farb-Attachments (`GL_COLOR_ATTACHMENT0 + index`)<br>`depthName`: Name des Tiefen-Attachments oder `null` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] read(FrameCapture.AttachmentDesc desc)` | – | `desc` | – | – |

## `GlossaryStemmer`

```text
final enum GlossaryStemmer
```

Sprachspezifische, lemmagestützte Stammformerkennung für den `GlossaryVerifier` (`#2640`). Statt Wörter blind auf einen Stamm zu kürzen (was „Messe“ und „Messer“ zusammenwirft), werden zu jeder bekannten Benennung die erlaubten Flexionsformen und die plausiblen, aber falschen Formen gebildet. Deutsch kennt Genus-Paradigmen (Genitiv, Dativ Plural, n-Deklination, Umlautplural), Englisch Plural und Genitiv.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GERMAN` | Deutsch. |
| `ENGLISH` | Englisch. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GlossaryStemmer[] values()` | – | – | – | – |
| `static GlossaryStemmer valueOf(String name)` | – | `name` | – | – |
| `static GlossaryStemmer forLanguage(String language)` | Wählt den Stemmer zu einem Sprachcode. | `language`: Sprachcode wie `de-DE` oder `en` | Stemmer | `IllegalArgumentException`: für andere Sprachen |
| `Set<String> validForms(String lemma, String plural, String gender)` | Liefert die korrekt gebeugten Formen eines Substantivs (kleingeschrieben). | `lemma`: Grundform<br>`plural`: Pluralform oder `null` (dann werden alle regelmäßigen Plurale akzeptiert)<br>`gender`: Genus oder `null` | erlaubte Formen | – |
| `boolean isInflectionOf(String token, String lemma, String plural)` | Prüft, ob ein Wort wie eine Flexionsform des Lemmas aussieht – ob korrekt oder nicht. | `token`: Wort (kleingeschrieben)<br>`lemma`: Grundform<br>`plural`: Pluralform oder `null` | `true`, wenn Stamm plus Flexionsendung vorliegt | – |
| `Boolean attributeForm(String token, String lemma)` | Prüft ein Attribut (Adjektiv) einer Mehrwortbenennung. | `token`: Wort (kleingeschrieben)<br>`lemma`: Adjektiv der Benennung | `TRUE` korrekt gebeugt, `FALSE` gleicher Stamm mit unzulässiger Endung, `null` anderes Wort | – |

## `GlossaryVerifier`

```text
final class GlossaryVerifier
```

LQA-Prüfung übersetzter Zeilen gegen ein `TbxGlossary` (`#2640`). Verbotenes Synonym: Eine als veraltet/verboten markierte Benennung kommt in irgendeiner Flexionsform vor. Falsch gebeugt: Ein Wort besteht aus dem Stamm einer erlaubten Benennung und einer Flexionsendung, gehört aber nicht zu deren Paradigma (z. B. „des Schwertens“, „die Baume“ bei Plural „Bäume“). Zusammensetzungen und fremde Wörter mit gleichem Anfang werden nicht gemeldet; im Deutschen zählen Substantive nur großgeschrieben. Nicht erkannt werden Fehler, die selbst eine gültige Form desselben Wortes sind (z. B. falscher Kasus bei korrekter Form).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlossaryVerifier(TbxGlossary glossary, String language)` | Bereitet die Prüfung für eine Zielsprache vor. | `glossary`: Glossar<br>`language`: Zielsprache, `de*` oder `en*` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<GlossaryVerifier.Finding> verify(String text)` | Prüft eine Zeile. | `text`: übersetzter Text | Befunde in Textreihenfolge | – |

## `GlossaryVerifier.Finding`

```text
static final record GlossaryVerifier.Finding
```

Ein Befund.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `GlossaryVerifier.Kind` | Art |
| `found` | `String` | gefundene Textstelle |
| `start` | `int` | Position im Text |
| `entryId` | `String` | Kennung des Begriffseintrags |
| `suggestion` | `String` | zu verwendende Benennung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Finding(GlossaryVerifier.Kind kind, String found, int start, String entryId, String suggestion)` | – | `kind`<br>`found`<br>`start`<br>`entryId`<br>`suggestion` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `GlossaryVerifier.Kind kind()` | – | – | – | – |
| `String found()` | – | – | – | – |
| `int start()` | – | – | – | – |
| `String entryId()` | – | – | – | – |
| `String suggestion()` | – | – | – | – |

## `GlossaryVerifier.Kind`

```text
static final enum GlossaryVerifier.Kind
```

Art eines Befunds.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FORBIDDEN_SYNONYM` | Verbotene Benennung. |
| `WRONG_INFLECTION` | Falsch gebeugte Fachbenennung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GlossaryVerifier.Kind[] values()` | – | – | – | – |
| `static GlossaryVerifier.Kind valueOf(String name)` | – | `name` | – | – |

## `GlShaderPipelineFactory`

```text
final class GlShaderPipelineFactory implements ShaderHotReloader.PipelineFactory<ShaderProgram>
```

Pipeline-Fabrik des `ShaderHotReloader` für OpenGL (`#4650`): kompiliert und linkt `ShaderProgram`s auf dem Hintergrund-Thread in einem eigenen, mit dem Render-Kontext geteilten GLFW-Kontext, damit der Render-Thread nicht blockiert. Das fertige Programm wird mit `glFinish()` sichtbar gemacht und vom Render-Thread bei `destroy` gelöscht. Das versteckte Fenster des geteilten Kontexts muss auf dem Haupt-Thread erzeugt werden (macOS); siehe `createSharedContext(long)`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlShaderPipelineFactory(long sharedWindow)` | Erzeugt die Fabrik. | `sharedWindow`: GLFW-Fenster, das mit dem Render-Kontext Objekte teilt (aus `createSharedContext`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static long createSharedContext(long share)` | Erzeugt ein verstecktes Fenster, dessen Kontext die Objekte des Kontexts von `share` teilt. Muss auf dem Haupt-Thread aufgerufen werden. | `share`: Render-Fenster | Fensterhandle für `GlShaderPipelineFactory(long)` | – |
| `ShaderProgram create(ShaderHotReloader.Program program)` | – | `program` | – | `ShaderHotReloader.ShaderCompileException` |
| `void destroy(ShaderProgram pipeline)` | – | `pipeline` | – | – |

## `GltfAssetImporter`

```text
final class GltfAssetImporter implements AssetImporter
```

Importer `kagayaki.model.gltf` (`#5631`) für glTF-2.0-JSON-Dateien. Der Importer validiert Version und Struktur und legt die Zusammenfassung `{@value #ARTIFACT}` ab. Er liest ausschließlich die übergebenen Bytes (keine Dateizugriffe). GLB-Container werden abgelehnt. Jede Änderung am Ausgabeformat erhöht `VERSION`; dadurch werden nur glTF-Assets beim nächsten Import neu erzeugt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ID` | `String` | `"kagayaki.model.gltf"` | Stabile Importer-ID. |
| `ARTIFACT` | `String` | `"model.summary"` | Artefaktname der Zusammenfassung. |
| `VERSION` | `int` | `1` | Aktuelle Importer-Version. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GltfAssetImporter()` | Erzeugt den Importer. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String id()` | – | – | – | – |
| `int version()` | – | – | – | – |
| `void importAsset(byte[] source, ImportSettings settings, ImportContext context)` | – | `source`<br>`settings`<br>`context` | – | – |

## `GpuInfoInspector`

```text
final class GpuInfoInspector
```

Geräte-Inspektor für GPU-Informationen (`#5587`), der prüfbare Teil: Renderer, Treiberversion, Extensions und Limits aus den Rohwerten einer GL-Abfrage. Die Abfrage selbst und die Studio-Anzeige sind nicht enthalten; die Extension-Zeichenkette ist das Ergebnis von `glGetString(GL_EXTENSIONS)` bzw. der Einzelabfragen mit `glGetStringi`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GpuInfoInspector.GpuInfo parse(String renderer, String vendor, String version, String extensionsRaw, Map<String, Long> limits)` | Baut die Inspektor-Sicht aus den Rohwerten. Leerraum trennt Extensions; doppelte Namen werden entfernt. | `renderer`: Renderer-Name<br>`vendor`: Hersteller<br>`version`: Treiberversion<br>`extensionsRaw`: Extension-Zeichenkette, durch Leerraum getrennt; `null` gilt als leer<br>`limits`: benannte Limits | Inspektor-Sicht | – |
| `static String render(GpuInfoInspector.GpuInfo info)` | Textdarstellung für den Inspektor: Kopfzeilen, Limits und jede Extension in einer Zeile. | `info`: Inspektor-Sicht | mehrzeiliger Text | – |

## `GpuInfoInspector.GpuInfo`

```text
static final record GpuInfoInspector.GpuInfo
```

Gesammelte GPU-Informationen eines Geräts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `renderer` | `String` | Renderer-Name |
| `vendor` | `String` | Hersteller |
| `version` | `String` | Treiberversion als Zeichenkette |
| `extensions` | `List<String>` | sortierte, eindeutige Extension-Namen |
| `limits` | `Map<String, Long>` | benannte Limits mit ihrem Wert, sortiert nach Name |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GpuInfo(String renderer, String vendor, String version, List<String> extensions, Map<String, Long> limits)` | Kompakter Konstruktor: kopiert Listen und Map unveränderlich. | `renderer`<br>`vendor`<br>`version`<br>`extensions`<br>`limits` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String renderer()` | – | – | – | – |
| `String vendor()` | – | – | – | – |
| `String version()` | – | – | – | – |
| `List<String> extensions()` | – | – | – | – |
| `Map<String, Long> limits()` | – | – | – | – |

## `GrammarRailroadDocs`

```text
final class GrammarRailroadDocs
```

Erzeugt Railroad-Diagramme (SVG) aller Grammatikregeln für die Sprachreferenz (`#5367`): die Kernsprache aus `vjava.ungram` und die Story-DSL aus den `ebnf`-Blöcken von `docs/VJAVA_EBNF.md`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `OUTPUT` | `String` | `"docs/grammatik-diagramme.html"` | Zieldatei relativ zur Repository-Wurzel. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String generate(String ungram, String ebnfDoc)` | Baut die Referenzseite. | `ungram`: Inhalt von `vjava.ungram`<br>`ebnfDoc`: Inhalt von `docs/VJAVA_EBNF.md` | vollständiges HTML-Dokument | – |
| `static String generate(Path repoRoot)` | Erzeugt die Seite aus dem Repository-Stand. | `repoRoot`: Repository-Wurzel | HTML | `IOException`: bei Lesefehlern |
| `static void main(String[] args)` | Schreibt `{@value #OUTPUT}`. | `args`: optional die Repository-Wurzel | – | `IOException`: bei Ein-/Ausgabefehlern |

## `HotReloadChangeSet`

```text
final class HotReloadChangeSet
```

Änderungserkennung für das drahtlose Hot-Reload auf Mobilgeräten (`#5489`). Erzeugt aus einem Verzeichnis einen Snapshot (`relativer Pfad -> SHA-256`) und ermittelt daraus, welche Dateien hinzugekommen, geändert oder entfernt wurden. Nur die geänderten Dateien sollen anschließend an das Gerät gesendet werden. Der WebSocket-Transport und das Einspielen auf einem laufenden Mobil-Build sind hier nicht enthalten. Das Akzeptanzkriterium (Änderung auf dem Gerät in unter 2 s) braucht ein echtes Gerät im selben Netz.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Map<String, String> snapshot(Path root)` | Erstellt einen Snapshot aller regulären Dateien unterhalb der Wurzel. Versteckte Verzeichnisse werden übersprungen. | `root`: Projekt- oder Asset-Wurzel | sortierte Zuordnung relativer Pfad zu SHA-256 in Hex | `IOException`: wenn eine Datei nicht gelesen werden kann |
| `static List<HotReloadChangeSet.Change> diff(Map<String, String> before, Map<String, String> after)` | Vergleicht zwei Snapshots. | `before`: Snapshot vor der Änderung<br>`after`: Snapshot nach der Änderung | Änderungen, sortiert nach Pfad; leer, wenn nichts geändert wurde | – |

## `HotReloadChangeSet.Change`

```text
static final record HotReloadChangeSet.Change
```

Eine Dateiänderung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `path` | `String` | relativer Pfad mit `/` als Trenner |
| `kind` | `HotReloadChangeSet.Kind` | Art der Änderung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Change(String path, HotReloadChangeSet.Kind kind)` | – | `path`<br>`kind` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String path()` | – | – | – | – |
| `HotReloadChangeSet.Kind kind()` | – | – | – | – |

## `HotReloadChangeSet.Kind`

```text
static final enum HotReloadChangeSet.Kind
```

Art einer Änderung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ADDED` | Datei neu hinzugekommen. |
| `CHANGED` | Datei geändert. |
| `REMOVED` | Datei entfernt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static HotReloadChangeSet.Kind[] values()` | – | – | – | – |
| `static HotReloadChangeSet.Kind valueOf(String name)` | – | `name` | – | – |

## `HotSwapCompatibilityCheck`

```text
final class HotSwapCompatibilityCheck
```

Prüft vor dem Anwenden eines Patches, ob nahtloser Hot-Swap möglich ist oder ein Soft-Reset nötig wird (`#1297`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HotSwapCompatibilityCheck()` | Erzeugt die Prüfung. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `HotSwapCompatibilityCheck.Report check(VJavaAst.ProjectAst oldProject, VJavaAst.ProjectAst newProject, Set<String> activeLabels)` | Vergleicht zwei Stände. | `oldProject`: laufender AST<br>`newProject`: neuer AST<br>`activeLabels`: Labels im Callstack einschließlich des aktuellen | Bericht | – |
| `HotSwapCompatibilityCheck.Report applyIfSafe(ScriptSession session, VJavaAst.ProjectAst running, VJavaAst.ProjectAst newProject)` | Wendet den Patch nur an, wenn er nahtlos möglich ist; sonst bleibt die Sitzung unverändert. | `session`: laufende Sitzung<br>`running`: AST, den die Sitzung ausführt<br>`newProject`: neuer AST | Bericht mit Hinweisen | – |

## `HotSwapCompatibilityCheck.Report`

```text
static final record HotSwapCompatibilityCheck.Report
```

Ergebnis der Prüfung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `warnings` | `List<String>` | Gründe für einen Soft-Reset; leer = nahtlos |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(List<String> warnings)` | – | `warnings` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean seamless()` | Ob der Patch nahtlos angewendet werden kann. | – | `true` ohne Warnungen | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<String> warnings()` | – | – | – | – |

## `IdeSetup`

```text
final class IdeSetup
```

Legt in einem bestehenden vJava-Projekt `build.gradle` und `settings.gradle` an, damit die IDE die eigenen `.java`-Dateien versteht (`setupIde`). Vorhandene Dateien bleiben unberuehrt, auch ihre `.kts`-Fassungen. `createProject` ruft das nie auf.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void main(String[] args)` | Programmstart; Exit-Code ungleich 0 bei Fehlern. | `args`: `[0]` Projektordner | – | – |

## `ImageRegressionHarness`

```text
final class ImageRegressionHarness
```

Headless Frame-Capture und SSIM-Bildregression gegen Golden-PNGs (`#3226`). Rendert definierte Referenzszenen offscreen über ein `RenderDevice` in ein Render-Target (Framebuffer), liest es wie `glReadPixels` als RGBA8 aus und vergleicht es per SSIM (Wang et al. 2004: Gauß-Fenster 11×11, σ = 1,5, `C1 = (0,01·255)²`, `C2 = (0,03·255)²`, Mittel über R, G, B und Alpha) mit einem Golden-PNG. Bei Unterschreitung der Schwelle (Standard `0.995`) schreibt der Harness das Ist-Bild und eine Diff-Heatmap (1 − SSIM je Pixel, schwarz → rot → gelb → weiß) in das Ausgabeverzeichnis und meldet einen Fehlschlag. Die mitgelieferten `RenderDevice`s rasterisieren headless und deterministisch; ein natives GPU-Backend wird über dieselbe Schnittstelle angebunden.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_SSIM_THRESHOLD` | `double` | `0.995` | Standard-Schwelle: darunter gilt ein Frame als Regression. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ImageRegressionHarness(RenderDevice device, Path goldenDir, Path outputDir, boolean updateGoldens, double threshold)` | Erzeugt einen Harness. | `device`: Render-Gerät für die Offscreen-Captures<br>`goldenDir`: Verzeichnis der Golden-PNGs<br>`outputDir`: Verzeichnis für Ist-Bilder und Heatmaps bei Fehlschlägen<br>`updateGoldens`: `true`: fehlende oder abweichende Goldens werden (neu) geschrieben<br>`threshold`: SSIM-Schwelle | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PngImageCodec.Image capture(ImageRegressionHarness.ReferenceScene scene)` | Rendert eine Szene offscreen und liest den Framebuffer aus. | `scene`: Szene | Bild (Zeile 0 = oben) | – |
| `ImageRegressionHarness.Comparison check(ImageRegressionHarness.ReferenceScene scene)` | Rendert eine Szene und vergleicht sie mit ihrem Golden-PNG. | `scene`: Szene | Vergleichsergebnis | `IOException`: wenn Golden fehlt (ohne Update-Modus) oder Dateien nicht lesbar/schreibbar sind |
| `ImageRegressionHarness.Comparison compare(String name, PngImageCodec.Image actual)` | Vergleicht ein Ist-Bild mit dem Golden-PNG eines Namens. | `name`: Szenenname<br>`actual`: Ist-Bild | Vergleichsergebnis | `IOException`: wenn Golden fehlt (ohne Update-Modus) oder Dateien nicht lesbar/schreibbar sind |
| `ImageRegressionHarness.Comparison verify(ImageRegressionHarness.ReferenceScene scene)` | Prüft eine Szene und wirft bei Regression. | `scene`: Szene | Vergleichsergebnis (bestanden) | `IOException`: bei Dateifehlern<br>`AssertionError`: wenn `SSIM < threshold` |
| `static double ssim(PngImageCodec.Image a, PngImageCodec.Image b)` | Mittlerer SSIM-Index zweier gleich großer Bilder. | `a`: Bild A<br>`b`: Bild B | SSIM in `[-1, 1]` | – |
| `static float[] ssimMap(PngImageCodec.Image a, PngImageCodec.Image b)` | SSIM-Karte (Mittel über die vier Kanäle) je Pixel. | `a`: Bild A<br>`b`: Bild B | `width · height` Werte, Zeile 0 = oben | – |
| `static PngImageCodec.Image heatmap(float[] ssimMap, int width, int height)` | Diff-Heatmap aus einer SSIM-Karte: `1 − SSIM` auf einer Schwarz-Rot-Gelb-Weiß-Rampe (volle Sättigung ab `1 − SSIM = 0,2`). | `ssimMap`: SSIM-Karte<br>`width`: Breite<br>`height`: Höhe | Heatmap-Bild | – |
| `static List<ImageRegressionHarness.ReferenceScene> referenceScenes()` | Die definierten Referenzszenen (deckende Dreiecke mit Farbverlauf, vormultiplizierte Alpha-Mischung, additive Mischung mit Viewport und Scissor). | – | Szenen | – |
| `static ImageRegressionHarness.ReferenceScene sceneOpaque(float shiftNdc)` | Deckende Referenzszene; `shiftNdc` verschiebt die Geometrie (für Regressionsproben). | `shiftNdc`: horizontale Verschiebung in NDC | Szene | – |

## `ImageRegressionHarness.Comparison`

```text
static final record ImageRegressionHarness.Comparison
```

Ergebnis eines Vergleichs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `scene` | `String` | Szenenname |
| `ssim` | `double` | mittlerer SSIM-Index (1 = identisch) |
| `threshold` | `double` | Schwelle |
| `passed` | `boolean` | ob `ssim >= threshold` |
| `heatmap` | `PngImageCodec.Image` | Diff-Heatmap |
| `actualFile` | `Path` | geschriebenes Ist-Bild bei Fehlschlag, sonst `null` |
| `heatmapFile` | `Path` | geschriebene Heatmap bei Fehlschlag, sonst `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Comparison(String scene, double ssim, double threshold, boolean passed, PngImageCodec.Image heatmap, Path actualFile, Path heatmapFile)` | – | `scene`<br>`ssim`<br>`threshold`<br>`passed`<br>`heatmap`<br>`actualFile`<br>`heatmapFile` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String scene()` | – | – | – | – |
| `double ssim()` | – | – | – | – |
| `double threshold()` | – | – | – | – |
| `boolean passed()` | – | – | – | – |
| `PngImageCodec.Image heatmap()` | – | – | – | – |
| `Path actualFile()` | – | – | – | – |
| `Path heatmapFile()` | – | – | – | – |

## `ImageRegressionHarness.ReferenceScene`

```text
static final record ImageRegressionHarness.ReferenceScene
```

Eine Referenzszene.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name (Dateiname des Golden-PNGs ohne Endung) |
| `width` | `int` | Breite in Pixeln |
| `height` | `int` | Höhe in Pixeln |
| `commands` | `RenderCommandBuffer` | Befehlspuffer der Szene |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReferenceScene(String name, int width, int height, RenderCommandBuffer commands)` | Validiert die Szene. | `name`: Name<br>`width`: Breite<br>`height`: Höhe<br>`commands`: Befehle | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `RenderCommandBuffer commands()` | – | – | – | – |

## `ImportProtocolModel`

```text
final class ImportProtocolModel
```

Datenmodell des Import-Protokolls (`#5641`): je Asset Importdauer, Artefaktgröße, Warnungen und Fehler. Die Ansicht ist zeilenweise: Jedes Asset ergibt eine Zeile `Severity#OK` ohne Befunde, sonst je Warnung bzw. Fehler eine eigene Zeile. `visibleRows()` wendet Schweregrad-Filter und Pfadfilter an; `activate(int)` liefert für eine Warnungs- oder Fehlerzeile die Anfrage, die betroffene Datei im Asset-Inspector zu öffnen. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ImportProtocolModel()` | Erzeugt ein leeres Protokoll. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void record(ImportProtocolModel.Entry entry)` | Hängt einen Eintrag an. | `entry`: Eintrag | – | – |
| `int size()` | Anzahl der Einträge (Assets). | – | Anzahl | – |
| `void setFilter(ImportProtocolModel.Filter filter)` | Setzt den Schweregrad-Filter. | `filter`: Filter | – | – |
| `void setPathFilter(String text)` | Setzt den Pfadfilter (Teilstring ohne Groß-/Kleinschreibung); `null` oder leer hebt ihn auf. | `text`: Teilstring | – | – |
| `List<ImportProtocolModel.Row> visibleRows()` | Liefert die sichtbaren Zeilen in Eingabereihenfolge unter Anwendung der Filter. | – | unveränderliche Zeilenliste | – |
| `Optional<ImportProtocolModel.InspectorRequest> activate(int visibleRow)` | Aktiviert eine sichtbare Zeile (z. B. per Doppelklick). Nur Warnungs- und Fehlerzeilen liefern eine Anfrage. | `visibleRow`: Index in `visibleRows()` | Anfrage an den Asset-Inspector oder leer | `IndexOutOfBoundsException`: bei ungültigem Index |

## `ImportProtocolModel.Entry`

```text
static final record ImportProtocolModel.Entry
```

Protokolleintrag eines Assets.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `path` | `String` | relativer Quellpfad |
| `importerId` | `String` | Importer-ID (leer, wenn keiner gefunden wurde) |
| `durationNanos` | `long` | Importdauer in Nanosekunden |
| `artifactBytes` | `long` | Summe der Artefaktgrößen in Bytes |
| `warnings` | `List<String>` | Warnungen |
| `errors` | `List<String>` | Fehler |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(String path, String importerId, long durationNanos, long artifactBytes, List<String> warnings, List<String> errors)` | Prüft Pflichtfelder und kopiert Listen. | `path`<br>`importerId`<br>`durationNanos`<br>`artifactBytes`<br>`warnings`<br>`errors` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String path()` | – | – | – | – |
| `String importerId()` | – | – | – | – |
| `long durationNanos()` | – | – | – | – |
| `long artifactBytes()` | – | – | – | – |
| `List<String> warnings()` | – | – | – | – |
| `List<String> errors()` | – | – | – | – |

## `ImportProtocolModel.Filter`

```text
static final enum ImportProtocolModel.Filter
```

Schweregrad-Filter der Ansicht.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ALL` | Alle Zeilen. |
| `WARNINGS` | Nur Warnungen. |
| `ERRORS` | Nur Fehler. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ImportProtocolModel.Filter[] values()` | – | – | – | – |
| `static ImportProtocolModel.Filter valueOf(String name)` | – | `name` | – | – |

## `ImportProtocolModel.InspectorRequest`

```text
static final record ImportProtocolModel.InspectorRequest
```

Anfrage an den Asset-Inspector, die betroffene Datei zu öffnen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `path` | `String` | relativer Quellpfad |
| `severity` | `ImportProtocolModel.Severity` | Schweregrad des Befunds |
| `message` | `String` | Befundtext |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InspectorRequest(String path, ImportProtocolModel.Severity severity, String message)` | – | `path`<br>`severity`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String path()` | – | – | – | – |
| `ImportProtocolModel.Severity severity()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `ImportProtocolModel.Row`

```text
static final record ImportProtocolModel.Row
```

Zeile der Ansicht.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `path` | `String` | relativer Quellpfad |
| `severity` | `ImportProtocolModel.Severity` | Schweregrad |
| `message` | `String` | Befundtext (leer bei `Severity#OK`) |
| `durationNanos` | `long` | Importdauer des Assets in Nanosekunden |
| `artifactBytes` | `long` | Artefaktgröße des Assets in Bytes |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Row(String path, ImportProtocolModel.Severity severity, String message, long durationNanos, long artifactBytes)` | – | `path`<br>`severity`<br>`message`<br>`durationNanos`<br>`artifactBytes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String path()` | – | – | – | – |
| `ImportProtocolModel.Severity severity()` | – | – | – | – |
| `String message()` | – | – | – | – |
| `long durationNanos()` | – | – | – | – |
| `long artifactBytes()` | – | – | – | – |

## `ImportProtocolModel.Severity`

```text
static final enum ImportProtocolModel.Severity
```

Schweregrad einer Protokollzeile.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OK` | Asset ohne Befunde. |
| `WARNING` | Warnung. |
| `ERROR` | Fehler. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ImportProtocolModel.Severity[] values()` | – | – | – | – |
| `static ImportProtocolModel.Severity valueOf(String name)` | – | `name` | – | – |

## `ImportProtocolPanel`

```text
final class ImportProtocolPanel extends UiNode
```

Studio-Panel „Import-Protokoll“ (`#5641`): zeigt je sichtbarer Zeile des `ImportProtocolModel` ein `TextWidget` mit Schweregrad, Pfad, Importdauer, Artefaktgröße und Befund. Ein Doppelklick (zwei linke Klicks auf dieselbe Zeile innerhalb von `DOUBLE_CLICK_MILLIS`) auf eine Warnungs- oder Fehlerzeile sendet eine `ImportProtocolModel.InspectorRequest` an den Asset-Inspector. Das Panel ist noch nicht in das `StudioWindowController`-Layout eingehängt; der Aufrufer muss die Inspector-Anbindung übergeben und `refresh()` nach neuen Importen aufrufen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DOUBLE_CLICK_MILLIS` | `long` | `400` | Maximaler Abstand zweier Klicks eines Doppelklicks in Millisekunden. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ImportProtocolPanel(ImportProtocolModel model, Consumer<ImportProtocolModel.InspectorRequest> inspector)` | Erzeugt das Panel und baut die Zeilen aus dem aktuellen Modellzustand auf. | `model`: Protokollmodell<br>`inspector`: Empfänger der Inspector-Anfragen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void refresh()` | Baut die Zeilen-Widgets nach dem aktuellen Stand des Modells neu auf. | – | – | – |
| `int rowCount()` | Liefert die Anzahl der aktuell angezeigten Zeilen. | – | Zeilenanzahl | – |
| `String rowText(int index)` | Liefert den Quelltext einer angezeigten Zeile. | `index`: Zeilenindex | Text der Zeile | `IndexOutOfBoundsException`: bei ungültigem Index |
| `Optional<ImportProtocolModel.InspectorRequest> activateRow(int index)` | Aktiviert eine Zeile: Warnungs- und Fehlerzeilen öffnen die betroffene Datei im Asset-Inspector. | `index`: Zeilenindex | die gesendete Anfrage oder leer | `IndexOutOfBoundsException`: bei ungültigem Index |

## `InfiniteScriptLoopDetector`

```text
final class InfiniteScriptLoopDetector
```

Statische Endlosschleifen-Prüfung des Label-Kontrollflusses (`#1360`). Ein Zyklus aus `jump`-Kanten ist verdächtig, wenn kein Label darauf einen Wartepunkt (`Say`, `menu`, `pause`) oder eine Abbruchbedingungs-Mutation trägt und keine Kante den Zyklus verlässt. Solche Zyklen werden als `INFINITE_SCRIPT_LOOP` gemeldet. Die Anbindung an den VJavaLinter liegt außerhalb dieser Klasse.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CODE` | `String` | `"INFINITE_SCRIPT_LOOP"` | Fehlerkennung für Endlosschleifen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<InfiniteScriptLoopDetector.Finding> analyze(List<InfiniteScriptLoopDetector.LabelBlock> blocks)` | Sucht ungebremste Zyklen über die stark zusammenhängenden Komponenten des Sprunggraphen. | `blocks`: Labels mit Sprungzielen | Befunde je Zyklus, leer wenn jeder Zyklus gebremst oder verlassbar ist | – |

## `InfiniteScriptLoopDetector.Finding`

```text
static final record InfiniteScriptLoopDetector.Finding
```

Ein gefundener Zyklus.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `labels` | `Set<String>` | Labels des Zyklus, sortiert |
| `code` | `String` | Fehlerkennung, immer `CODE` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Finding(Set<String> labels, String code)` | – | `labels`<br>`code` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Set<String> labels()` | – | – | – | – |
| `String code()` | – | – | – | – |

## `InfiniteScriptLoopDetector.LabelBlock`

```text
static final record InfiniteScriptLoopDetector.LabelBlock
```

Ein Label mit seinen Sprungzielen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `label` | `String` | Labelname |
| `jumpTargets` | `List<String>` | Ziele der `jump`-Anweisungen |
| `hasYield` | `boolean` | `true`, wenn das Label `Say`, `menu` oder `pause` enthält oder eine Abbruchbedingung verändert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LabelBlock(String label, List<String> jumpTargets, boolean hasYield)` | Kopiert die Sprungziele. | `label`<br>`jumpTargets`<br>`hasYield` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String label()` | – | – | – | – |
| `List<String> jumpTargets()` | – | – | – | – |
| `boolean hasYield()` | – | – | – | – |

## `IosProjectGenerator`

```text
final class IosProjectGenerator
```

Erzeugt aus dem Web-Build ein Xcode-Projekt, das das Spiel in einer `WKWebView` zeigt (Task `buildIos`). Name und Version stammen aus `project.vjava.json`; `kagayaki.toml` kann `orientation` (`landscape`, Standard, oder `portrait`), `audio_session` (`playback`, Standard, oder `ambient`; `#5475`) und `[ios] application_id` setzen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void main(String[] args)` | Befehlszeile: `<web-build> <vjava-projekt> <ausgabeordner>` oder `--plist <vorlage> <vjava-projekt> <Info.plist>` (nativer Bau, Task `buildIosNative`). | `args`: die Argumente | – | `IOException`: bei Dateifehlern oder ungültiger Konfiguration |
| `static void generate(Path web, Path project, Path out)` | Schreibt `KagayakiGame.xcodeproj`, Swift-Quelle, `Info.plist` und den Ordner `web`. | `web`: Ergebnisordner des Web-Builds (mit `index.html`)<br>`project`: vJava-Projektordner<br>`out`: Zielordner; der Unterordner `web` wird ersetzt | – | `IOException`: bei Dateifehlern oder ungültiger Konfiguration |

## `IrAnalysis`

```text
final record IrAnalysis<R>
```

Benannte, cachebare Analyse einer KIR-Funktion (`#5304`). Gleichheit ist die Objektidentität der Berechnung plus Name; Analysen werden deshalb als Konstanten angelegt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | eindeutiger Name |
| `compute` | `Function<KagayakiIr.Function, R>` | Berechnung aus der Funktion; das Ergebnis darf nicht verändert werden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IrAnalysis(String name, Function<KagayakiIr.Function, R> compute)` | Prüft die Komponenten. | `name`: Name<br>`compute`: Berechnung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `Function<KagayakiIr.Function, R> compute()` | – | – | – | – |

## `IrBinaryFormat`

```text
final class IrBinaryFormat
```

Binärformat für KIR-Module (`#5342`): Kopf `"KIRB"` plus Versionsbyte, danach Deflate-komprimierte Nutzdaten mit Stringtabelle, Varint-Zahlen, relativen Wertreferenzen und Zeilendeltas. Struktur, Operanden und Positionen liegen in getrennten Teilströmen, das komprimiert deutlich besser. Der Round-Trip ist verlustfrei: `decode(encode(m)).equals(m)`. Für inkrementelle Builds und Remote-Caches: eine fremde Version oder beschädigte Daten werfen `IrFormatException`, der Aufrufer baut dann neu.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `VERSION` | `int` | `1` | Formatversion im Kopf. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] encode(KagayakiIr.Module module)` | Kodiert ein Modul. | `module`: Modul | Binärdaten | `IllegalArgumentException`: wenn eine Instruktion ohne `call`/`builtin` einen Namen trägt |
| `static KagayakiIr.Module decode(byte[] data)` | Dekodiert ein Modul. | `data`: Binärdaten aus `encode` | Modul | `IrFormatException`: bei falschem Kopf, fremder Version oder beschädigten Daten |

## `IrBinaryFormat.IrFormatException`

```text
static final class IrBinaryFormat.IrFormatException extends RuntimeException
```

Ungültige oder inkompatible Binärdaten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IrFormatException(String message)` | Erzeugt die Ausnahme. | `message`: Beschreibung | – |

## `IrExplorerView`

```text
final class IrExplorerView extends VBox
```

Studio-Ansicht „KIR-Explorer“ (`#5305`): zeigt die KIR einer Funktion vor und nach dem gewählten Pass als zeilenweisen Diff. Entfernte Zeilen beginnen mit `-` und sind rot, neue beginnen mit `+` und sind grün; unveränderte Zeilen beginnen mit zwei Leerzeichen. Die Pipeline läuft einmal im Konstruktor; die Auswahl eines Passes zeigt nur dessen Zwischenstände.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IrExplorerView(IrPassManager manager, KagayakiIr.Module module)` | Führt die konfigurierte Pipeline aus und zeigt den ersten Pass der ersten Funktion. | `manager`: konfigurierter Passmanager<br>`module`: KIR-Modul | `IllegalArgumentException`: bei leerer Pipeline oder leerem Modul |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void selectPass(int index)` | Wählt einen Pass. | `index`: Position in der Pipeline | – | `IndexOutOfBoundsException`: bei ungültigem Index |
| `void selectFunction(int index)` | Wählt eine Funktion. | `index`: Position im Modul | – | `IndexOutOfBoundsException`: bei ungültigem Index |
| `List<IrExplorerView.DiffLine> lines()` | Liefert die angezeigten Diff-Zeilen. | – | Zeilen des gewählten Passes | – |
| `List<TextButton> passButtons()` | Liefert die Pass-Knöpfe in Pipeline-Reihenfolge. | – | Knöpfe | – |
| `List<UiNode> lineWidgets()` | Liefert die Zeilen-Widgets. | – | Widgets in Anzeigereihenfolge | – |
| `static List<IrExplorerView.DiffLine> diff(List<String> before, List<String> after)` | Zeilenweiser Diff über die längste gemeinsame Teilfolge; bei Gleichstand stehen Entfernungen zuerst. | `before`: alte Zeilen<br>`after`: neue Zeilen | Diff, dessen `SAME`+`REMOVED` die alten und `SAME`+`ADDED` die neuen Zeilen sind | – |
| `static List<String> printLines(String sourceFile, KagayakiIr.Function function)` | Liefert die KIR-Textzeilen einer einzelnen Funktion (ohne Modulkopf). | `sourceFile`: Quelldatei des Moduls<br>`function`: Funktion | Zeilen ab `fn` | – |
| `static KagayakiIr.Module load(Path file, String source, Path projectRoot, int cursorLine)` | Senkt das Skript im Editor nach KIR. Beginnt es mit `module`, ist es vJava-Kernsprache und der Editorinhalt wird gesenkt. Sonst ist es ein Visual-Novel-Skript: Einstieg ist das Label dieser Datei unter dem Cursor (davor: das erste); weil Label aus dem Projekt gelesen werden, muss die Datei gespeichert sein. | `file`: aktive Datei<br>`source`: aktueller Editorinhalt<br>`projectRoot`: Projektwurzel<br>`cursorLine`: 1-basierte Cursorzeile | KIR-Modul | `IOException`: bei Lesefehlern<br>`RuntimeException`: wenn das Skript nicht gesenkt werden kann |
| `static Screen overlay(String name, IrExplorerView view, Runnable close)` | Baut das modale Studio-Overlay um eine Ansicht. | `name`: Screen-Name<br>`view`: Explorer<br>`close`: Aktion für „Schließen“ | unsichtbarer Screen | – |

## `IrExplorerView.DiffLine`

```text
static final record IrExplorerView.DiffLine
```

Eine Zeile des Diffs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `IrExplorerView.Kind` | Art |
| `text` | `String` | KIR-Zeile ohne Präfix |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DiffLine(IrExplorerView.Kind kind, String text)` | – | `kind`<br>`text` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `IrExplorerView.Kind kind()` | – | – | – | – |
| `String text()` | – | – | – | – |

## `IrExplorerView.Kind`

```text
static final enum IrExplorerView.Kind
```

Art einer Diff-Zeile.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SAME` | Unverändert. |
| `REMOVED` | Nur vor dem Pass vorhanden. |
| `ADDED` | Nur nach dem Pass vorhanden. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static IrExplorerView.Kind[] values()` | – | – | – | – |
| `static IrExplorerView.Kind valueOf(String name)` | – | `name` | – | – |

## `IrInterpreter`

```text
final class IrInterpreter
```

Referenzinterpreter für KIR (`#5251`) zum Testen von Optimierungen und für die Konstanten-Auswertung in Werkzeugen. Semantik: `int` ist eine 64-Bit-Ganzzahl mit Überlauf (wie JVM-`long`), `float` ein IEEE-754-double (Vergleiche wie `dcmp`, `toInt` wie `d2l`), Division und Rest durch null werfen `IrExecutionException`. Der Aufrufstapel ist explizit (kein Java-Rekursionstiefenproblem); dadurch können Coroutinen an `builtin frame()` (Ergebnis dt) und `builtin sleep(s)` anhalten und später fortgesetzt werden. `update(double)` hat dieselbe Tick-Semantik wie der `CoroutineScheduler`: die erste Runde startet, `frame` setzt in der nächsten Runde mit dt fort, `sleep` zieht je Runde dt ab und setzt bei `<= 0` fort; ein Aufruf einer Funktion, die (transitiv) anhalten kann, startet eine Kind-Coroutine, die hinten in die Liste eingereiht und sofort bis zu ihrem ersten Anhalten ausgeführt wird, danach setzt der Aufrufer sofort fort (gleiche Reihenfolge wie `await` im AST-Interpreter). Eingebaute Builtins: `toFloat`, `toInt`, `sqrt`, `trace`, `frame`, `sleep`; alle anderen Builtins gehen an den `Host`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IrInterpreter(KagayakiIr.Module module)` | Erzeugt einen Interpreter ohne Host (unbekannte Builtins sind ein Fehler). | `module`: KIR-Modul | – |
| `IrInterpreter(KagayakiIr.Module module, IrInterpreter.Host host)` | Erzeugt einen Interpreter. | `module`: KIR-Modul<br>`host`: Behandlung unbekannter Builtins oder `null` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Object evaluate(KagayakiIr.Module module, String function, Object... args)` | Wertet eine Funktion einmalig aus (Konstanten-Auswertung in Werkzeugen). | `module`: KIR-Modul<br>`function`: Funktionsname<br>`args`: Argumente | Ergebnis (`Long`, `Double`, `Boolean` oder `null` bei `void`) | – |
| `IrInterpreter setStepLimit(long limit)` | Setzt das Instruktionslimit (Schutz vor Endlosschleifen). | `limit`: maximale Zahl ausgeführter Instruktionen und Terminatoren | dieser Interpreter | – |
| `IrInterpreter setMaxDepth(int depth)` | Setzt die maximale Aufruftiefe. | `depth`: Frames | dieser Interpreter | – |
| `List<Long> trace()` | Liefert die bisher aufgezeichneten `trace`-Werte. | – | unveränderliche Kopie | – |
| `long steps()` | Liefert die Zahl bisher ausgeführter Instruktionen und Terminatoren. | – | Schrittzähler | – |
| `Object call(String function, Object... args)` | Ruft eine Funktion synchron auf. | `function`: Funktionsname<br>`args`: Argumente | Ergebnis (`null` bei `void`) | `IrExecutionException`: bei Laufzeitfehlern<br>`IllegalStateException`: wenn die Funktion an `frame`/`sleep` anhält (dann `spawn`) |
| `IrInterpreter.Task spawn(String function, Object... args)` | Erzeugt und reiht eine Coroutine ein; sie läuft beim nächsten `update(double)` an. | `function`: Funktionsname<br>`args`: Argumente | Handle | – |
| `void update(double dt)` | Setzt alle lebenden Coroutinen einmal fort (Semantik wie `CoroutineScheduler.update`). | `dt`: vergangene Zeit in Sekunden | – | – |
| `int activeCount()` | Liefert die Zahl lebender Coroutinen. | – | Anzahl nicht beendeter Coroutinen | – |

## `IrInterpreter.Host`

```text
static interface IrInterpreter.Host
```

Behandelt Builtins, die der Interpreter nicht selbst kennt (z. B. `say`, `menu`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Object call(String name, Object[] args)` | Führt ein Host-Builtin aus. | `name`: Builtin-Name<br>`args`: Argumente (`Long`, `Double` oder `Boolean`) | Ergebnis passend zum Ergebnistyp der Instruktion (`null` bei `void`) | – |

## `IrInterpreter.IrExecutionException`

```text
static final class IrInterpreter.IrExecutionException extends RuntimeException
```

Laufzeitfehler bei der KIR-Ausführung.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IrExecutionException(String message)` | Erzeugt die Ausnahme. | `message`: Fehlerbeschreibung | – |

## `IrInterpreter.Task`

```text
final class IrInterpreter.Task
```

Coroutine mit explizitem Aufrufstapel.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isDone()` | Prüft, ob die Coroutine beendet ist. | – | `true` nach dem Rücksprung der Wurzelfunktion | – |
| `Object result()` | Liefert das Ergebnis. | – | Rückgabewert (`null` bei `void` oder solange nicht beendet) | – |

## `IrLowering`

```text
final class IrLowering
```

AST-zu-KIR-Lowering (`#5249`): senkt Kontrollfluss, `menu`-Konstrukte, Pattern-Matching und Coroutinen in KIR-Basisblöcke (`KagayakiIr`) ab. Die SSA-Form entsteht direkt aus dem AST nach Braun et al. (lokale Wertnummerierung, unvollständige Phis in noch nicht versiegelten Blöcken, anschließende Entfernung trivialer Phis); dadurch genügt dieselbe Maschinerie für strukturierten Kontrollfluss (`if`/`while`/`match`) und für den beliebigen Sprunggraphen von VN-Labels. Blöcke stehen im Ergebnis in Reverse-Postorder, Werte und Blöcke sind dicht neu nummeriert. Kernsprache (`lower(VJavaTypeChecker.Result, String)`) • Kontrollfluss: `if`/`elif`/`else`, `while`, `return`, Kurzschluss `&&`/`||`, `if`-Ausdruck, Schattierung von Variablen. • Pattern-Matching: `match` über skalare Muster (Literal, Bindung, Wildcard) mit `when`-Guards, Zweige in Deklarationsreihenfolge. ADT-Konstruktor-, Tupel- und Listenmuster sind nicht senkbar, weil KIR nur Skalare kennt (`UnsupportedConstructException`). • Coroutinen: `async def`; `await frame()` wird `builtin frame()` (Ergebnis `float` = dt), `await sleep(s)` wird `builtin sleep(s)`, `await f(..)` wird `call f(..)`. Der `IrInterpreter` hält den Aufrufstapel explizit und kann an diesen Suspensionspunkten anhalten. • Builtins: `toFloat`, `toInt`, `sqrt`, `trace`. VN-Skripte (`lowerScript(VJavaAst.ProjectAst, String)`) Ein Skript wird zu einer KIR-Funktion `main`; jedes erreichbare Label ist ein Basisblock, `jump` eine Kante, VN-Variablen sind SSA-Werte. Beobachtbare Ereignisse sind Host-Builtins: `builtin say(speakerId, textId, werte..)` und `builtin menu(captionId, {textId, aktiv, ausgeblendetWennInaktiv}..)` (liefert den gewählten Index, danach folgt eine Vergleichskette zu den Auswahlkörpern). Texte stehen in `LoweredScript#texts()`. Unterstützt: `say`, `$`/`default`, `if`/`elif`/`else`, `while`, `menu`, `jump`, `return`. Ausdrücke sind skalar (Int/Float/Bool).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static KagayakiIr.Module lowerSource(String sourceFile, String source)` | Prüft und senkt eine Kernsprachen-Quelle. | `sourceFile`: Dateiname für Positionen<br>`source`: vJava-Quelltext (Modulkopf `module name`) | KIR-Modul aller Funktionen mit skalarer Signatur | `IllegalArgumentException`: bei Typfehlern<br>`UnsupportedConstructException`: bei nicht senkbaren Konstrukten |
| `static KagayakiIr.Module lower(VJavaTypeChecker.Result checked, String module)` | Senkt alle Funktionen mit skalarer Signatur (`Int`/`Float`/`Bool`/`Unit`) eines typgeprüften Moduls. Funktionen mit anderen Signaturen (Records, Strings, Generics) werden übersprungen. | `checked`: typgeprüftes Programm ohne Fehler<br>`module`: Modulname | KIR-Modul | `UnsupportedConstructException`: bei nicht senkbaren Konstrukten in einer skalaren Funktion |
| `static IrLowering.LoweredScript lowerScript(VJavaAst.ProjectAst project, String entryLabel)` | Senkt ein VN-Skript ab dem Einstiegslabel (nur von dort erreichbare Labels). | `project`: gescanntes Projekt<br>`entryLabel`: Einstiegslabel | KIR-Modul `script` mit Funktion `main` und Texttabelle | `UnsupportedConstructException`: bei nicht senkbaren Anweisungen |

## `IrLowering.LoweredScript`

```text
static final record IrLowering.LoweredScript
```

Ergebnis der Skript-Senkung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `module` | `KagayakiIr.Module` | KIR-Modul mit der Funktion `main` |
| `texts` | `List<String>` | Texttabelle; die `textId`/`speakerId`/`captionId`-Operanden der Host-Builtins indizieren diese Liste |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LoweredScript(KagayakiIr.Module module, List<String> texts)` | Kopiert die Texttabelle. | `module`: KIR-Modul<br>`texts`: Texttabelle | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `KagayakiIr.Module module()` | – | – | – | – |
| `List<String> texts()` | – | – | – | – |

## `IrLowering.UnsupportedConstructException`

```text
static final class IrLowering.UnsupportedConstructException extends RuntimeException
```

Nicht senkbares Konstrukt (mit Quellposition, soweit bekannt).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UnsupportedConstructException(String message, VJavaCoreAst.Pos pos)` | Erzeugt die Ausnahme. | `message`: Beschreibung des Konstrukts<br>`pos`: Quellposition oder `null` | – |

## `IrPass`

```text
interface IrPass
```

Ein KIR-Optimierungs-Pass (`#5304`). Passes nummerieren Werte und Blöcke nicht neu, damit Diffs nur die tatsächlichen Änderungen zeigen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Liefert den Namen, unter dem der Pass konfiguriert wird. | – | Pass-Name | – |
| `KagayakiIr.Function run(KagayakiIr.Function function, IrPassManager.Analyses analyses)` | Transformiert eine Funktion. Ohne Änderung wird eine zur Eingabe gleiche Funktion zurückgegeben. | `function`: Eingabe<br>`analyses`: Analyse-Zugriff mit Cache | Ergebnis | – |
| `Set<IrAnalysis<?>> preservedAnalyses()` | Liefert die Analysen, die auch nach einer Änderung durch diesen Pass gültig bleiben. | – | erhaltene Analysen (Standard: keine) | – |

## `IrPassManager`

```text
final class IrPassManager
```

Registriert, ordnet und führt KIR-Passes aus und hält Analyse-Ergebnisse je Funktion vor (`#5304`). Die Pipeline ist eine Liste registrierter Pass-Namen; sie lässt sich per `configure(List)` oder aus dem Abschnitt `[ir]` einer `kagayaki.toml` (`passes = ["constfold", "dce"]`) setzen. Ein Analyse-Ergebnis bleibt gültig, solange sich die Funktion nicht ändert oder der ändernde Pass die Analyse in `IrPass#preservedAnalyses()` nennt. Nach jedem Pass prüft `IrVerifier` das Modul. Nicht threadsicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IrPassManager()` | Erzeugt einen Manager ohne Passes und mit leerer Pipeline. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static IrPassManager standard()` | Liefert einen Manager mit den Standard-Passes aus `IrStandardPasses` in deren Reihenfolge. | – | Manager mit konfigurierter Standard-Pipeline | – |
| `void register(IrPass pass)` | Registriert einen Pass; er läuft erst, wenn die Pipeline ihn nennt. | `pass`: Pass | – | `IllegalArgumentException`: bei doppeltem Namen |
| `void configure(List<String> names)` | Legt Reihenfolge und Auswahl der Passes fest; ein Name darf mehrfach vorkommen. | `names`: Pass-Namen | – | `IllegalArgumentException`: bei unbekanntem Namen (die alte Pipeline bleibt) |
| `void configureFromToml(String toml)` | Setzt die Pipeline aus einem `kagayaki.toml`-Text. Fehlt `[ir] passes`, bleibt sie unverändert. | `toml`: Dateiinhalt | – | `IllegalArgumentException`: bei unbekanntem Pass-Namen oder wenn `passes` keine Liste ist |
| `List<String> pipeline()` | Liefert die aktive Pipeline. | – | Pass-Namen in Ausführungsreihenfolge | – |
| `IrPassManager.Result run(KagayakiIr.Module module)` | Führt die Pipeline aus: jeder Pass läuft über alle Funktionen, bevor der nächste beginnt. | `module`: Eingabemodul | optimiertes Modul und Zwischenstände | `IrVerifier.IrVerificationException`: wenn ein Pass ungültiges KIR erzeugt |
| `IrPassManager.Analyses analyses()` | Liefert den gecachten Analyse-Zugriff (auch außerhalb eines Laufs nutzbar). | – | Zugriff | – |
| `int computationCount(IrAnalysis<?> analysis, String function)` | Liefert, wie oft eine Analyse für eine Funktion tatsächlich berechnet wurde. | `analysis`: Analyse<br>`function`: Funktionsname | Anzahl der Berechnungen | – |

## `IrPassManager.Analyses`

```text
static interface IrPassManager.Analyses
```

Zugriff der Passes auf gecachte Analysen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `<R> R get(KagayakiIr.Function function, IrAnalysis<R> analysis)` | Liefert das Analyse-Ergebnis, bei Bedarf neu berechnet. | `function`: Funktion<br>`analysis`: Analyse | Ergebnis | – |

## `IrPassManager.Result`

```text
static final record IrPassManager.Result
```

Ergebnis eines Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `module` | `KagayakiIr.Module` | optimiertes Modul |
| `steps` | `List<IrPassManager.Step>` | alle Pass-Anwendungen in Ausführungsreihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(KagayakiIr.Module module, List<IrPassManager.Step> steps)` | Kopiert die Liste. | `module`: Modul<br>`steps`: Schritte | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `KagayakiIr.Module module()` | – | – | – | – |
| `List<IrPassManager.Step> steps()` | – | – | – | – |

## `IrPassManager.Step`

```text
static final record IrPassManager.Step
```

Anwendung eines Passes auf eine Funktion.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `index` | `int` | Position in der Pipeline (ab 0) |
| `pass` | `String` | Pass-Name |
| `before` | `KagayakiIr.Function` | Funktion vor dem Pass |
| `after` | `KagayakiIr.Function` | Funktion nach dem Pass |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Step(int index, String pass, KagayakiIr.Function before, KagayakiIr.Function after)` | – | `index`<br>`pass`<br>`before`<br>`after` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int index()` | – | – | – | – |
| `String pass()` | – | – | – | – |
| `KagayakiIr.Function before()` | – | – | – | – |
| `KagayakiIr.Function after()` | – | – | – | – |

## `IrStandardPasses`

```text
final class IrStandardPasses
```

Standard-Passes und -Analysen für den `IrPassManager` (`#5304`): Konstantenfaltung (`constfold`), Entfernen toter Kanten und Blöcke (`simplifycfg`) und Entfernen toter Instruktionen (`dce`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `REACHABLE_BLOCKS` | `IrAnalysis<Set<Integer>>` | – | Vom Eintrittsblock erreichbare Block-IDs. |
| `USE_COUNTS` | `IrAnalysis<Map<Integer, Integer>>` | – | Anzahl der Verwendungen je SSA-Wert. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<IrPass> all()` | Liefert die Standard-Passes in sinnvoller Reihenfolge. | – | `constfold`, `simplifycfg`, `dce` | – |

## `IrSuperoptimizer`

```text
final class IrSuperoptimizer
```

Superoptimierer für kleine KIR-Funktionen (`#5407`): sucht für geradlinige Ganzzahlfunktionen (`add`, `sub`, `mul`, `neg`) die kürzeste äquivalente Instruktionsfolge. Die Suche zählt Programme mit wachsender Länge auf (iterative Vertiefung), filtert Kandidaten über feste Testvektoren und beweist jeden Treffer durch Vergleich der Polynom-Normalform im Ring `Z/2^64`. Gleiche Normalform bedeutet für alle Eingaben gleiche Ergebnisse (auch bei Überlauf). Es wird kein SMT-Solver eingesetzt; Funktionen mit Verzweigungen, Aufrufen, Division oder anderen Typen bleiben unverändert.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_LENGTH` | `int` | `4` | Größte gesuchte Programmlänge. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IrSuperoptimizer()` | Erzeugt den Superoptimierer mit einem Budget von zwei Millionen Suchknoten je Funktion. | – | – |
| `IrSuperoptimizer(long nodeBudget)` | Erzeugt den Superoptimierer. | `nodeBudget`: maximale Zahl untersuchter Suchknoten je Funktion | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `KagayakiIr.Module optimize(KagayakiIr.Module module)` | Optimiert alle Funktionen eines Moduls. | `module`: KIR-Modul | neues Modul | – |
| `IrSuperoptimizer.Result optimize(KagayakiIr.Function fn)` | Optimiert eine Funktion. | `fn`: Funktion | Ergebnis; bei nicht unterstützten Funktionen die Eingabe selbst | – |

## `IrSuperoptimizer.Result`

```text
static final record IrSuperoptimizer.Result
```

Ergebnis für eine Funktion.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `function` | `KagayakiIr.Function` | optimierte (oder unveränderte) Funktion |
| `before` | `int` | Instruktionen vorher |
| `after` | `int` | Instruktionen nachher |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(KagayakiIr.Function function, int before, int after)` | – | `function`<br>`before`<br>`after` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double reduction()` | Liefert die relative Verkürzung. | – | Anteil eingesparter Instruktionen (0 bis 1) | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `KagayakiIr.Function function()` | – | – | – | – |
| `int before()` | – | – | – | – |
| `int after()` | – | – | – | – |
