# `de.swfdtf.tools`: InfiniteScriptLoopDetector.Finding bis MaterialPreviewModel

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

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

## `IrToJsEmitter`

```text
final class IrToJsEmitter
```

KIR-Backend für JavaScript (`#5340`). Erzeugt eine Fabrik `function createModule(host)`, die ein Objekt mit allen Modulfunktionen und dem Array `trace` liefert. Semantik wie `IrInterpreter`: `int` ist ein `BigInt` mit 64-Bit-Überlauf, `float` eine `number`, `bool` ein `boolean`; Ganzzahldivision durch null wirft. Unbekannte Builtins rufen `host.name(..)` auf. Die Coroutinen-Builtins `frame` und `sleep` werden nicht unterstützt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String emit(KagayakiIr.Module module)` | Übersetzt ein Modul. | `module`: verifiziertes KIR-Modul | JavaScript-Quelltext mit der Fabrik `createModule` | `UnsupportedOperationException`: bei `frame`/`sleep` |

## `IrToWasmEmitter`

```text
final class IrToWasmEmitter
```

KIR-Backend für WebAssembly (`#5341`); schreibt das Binärformat direkt, ohne externe Werkzeuge. Abbildung: `int` → `i64`, `float` → `f64`, `bool` → `i32`. Der beliebige KIR-Sprunggraph wird zu einer Schleife mit `br_table`. Das Protokoll von `trace` liegt in einem wachsenden WasmGC-Array; KIR selbst kennt nur Skalare, weitere GC-Typen entstehen deshalb nicht. Semantik wie `IrInterpreter`; Ganzzahldivision durch null ist ein Trap. Exporte: jede Modulfunktion unter ihrem Namen sowie `__traceLength()` und `__traceGet(i)`. Importe: `env.frem` (Gleitkommarest, in JavaScript `(a, b) => a % b`), falls benötigt, und je Host-Builtin `host.<name>$<Signatur>` (Signatur aus `I`, `F`, `B`, `V`). `frame` und `sleep` werden nicht unterstützt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] emit(KagayakiIr.Module module)` | Übersetzt ein Modul. | `module`: verifiziertes KIR-Modul | WebAssembly-Binärmodul | `UnsupportedOperationException`: bei `frame`/`sleep` |

## `IrVerifier`

```text
final class IrVerifier
```

KIR-Verifier (`#5250`): prüft Typkonsistenz, Dominanzbeziehungen, Terminatoren und Positionsanker in KIR-Funktionen und meldet jeden Verstoß als `Diagnostic` mit Funktion, Block-ID und (falls zutreffend) Wertnummer. Geprüfte Regeln: • `Code#STRUCTURE`: Eintrittsblock ohne Vorgänger, eindeutige Block-IDs, Vorgängerlisten passen zu den Kanten, keine unerreichbaren Blöcke, Phis stehen am Blockanfang und haben genau einen Eingang je Vorgänger; • `Code#DEFINITION`: jeder Wert wird genau einmal definiert, jeder Operand ist definiert; • `Code#TYPE`: Operanden-, Ergebnis-, Aufruf-, Phi-, Bedingungs- und Rückgabetypen stimmen; • `Code#DOMINANCE`: jede Definition dominiert alle ihre Verwendungen (bei Phis: das Ende des jeweiligen Vorgängerblocks; im selben Block muss die Definition vor der Verwendung stehen); • `Code#TERMINATOR`: jeder Block endet in genau einem Terminator mit gültigen Zielen; • `Code#ANCHOR`: jede Instruktion (außer Phi), jeder Terminator und jede Funktion trägt einen Anker mit Zeile und Spalte `>= 1` (abschaltbar über `Options#requireAnchors()`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<IrVerifier.Diagnostic> verify(KagayakiIr.Module module)` | Prüft ein Modul mit den Standardoptionen. | `module`: KIR-Modul | gefundene Verstöße (leer = gültig) | – |
| `static List<IrVerifier.Diagnostic> verify(KagayakiIr.Module module, IrVerifier.Options options)` | Prüft ein Modul. | `module`: KIR-Modul<br>`options`: Optionen | gefundene Verstöße (leer = gültig) | – |
| `static void verifyOrThrow(KagayakiIr.Module module)` | Prüft ein Modul und wirft bei Verstößen. | `module`: KIR-Modul | – | `IrVerificationException`: bei mindestens einem Verstoß |

## `IrVerifier.Code`

```text
static final enum IrVerifier.Code
```

Regelgruppe eines Verstoßes.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STRUCTURE` | Graphstruktur (Blöcke, Kanten, Vorgänger, Erreichbarkeit, Phi-Platzierung). |
| `DEFINITION` | Fehlende oder mehrfache Definition. |
| `TYPE` | Typverstoß. |
| `DOMINANCE` | Verstoß gegen die Dominanzbeziehung. |
| `TERMINATOR` | Fehlender oder ungültiger Terminator. |
| `ANCHOR` | Fehlender oder ungültiger Positionsanker. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static IrVerifier.Code[] values()` | – | – | – | – |
| `static IrVerifier.Code valueOf(String name)` | – | `name` | – | – |

## `IrVerifier.Diagnostic`

```text
static final record IrVerifier.Diagnostic
```

Ein Verstoß.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `code` | `IrVerifier.Code` | Regelgruppe |
| `function` | `String` | Funktionsname |
| `block` | `int` | Block-ID oder `-1` bei Verstößen auf Funktionsebene |
| `value` | `int` | Wertnummer oder `-1` |
| `message` | `String` | Beschreibung (enthält bei Blockbezug die Block-ID als `bN`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Diagnostic(IrVerifier.Code code, String function, int block, int value, String message)` | – | `code`<br>`function`<br>`block`<br>`value`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toString()` | Formatiert den Verstoß als `[CODE] fn bN %v: Text`. | – | Meldungstext | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `IrVerifier.Code code()` | – | – | – | – |
| `String function()` | – | – | – | – |
| `int block()` | – | – | – | – |
| `int value()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `IrVerifier.IrVerificationException`

```text
static final class IrVerifier.IrVerificationException extends RuntimeException
```

Wird von `verifyOrThrow(KagayakiIr.Module)` bei Verstößen geworfen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IrVerificationException(List<IrVerifier.Diagnostic> diagnostics)` | Erzeugt die Ausnahme. | `diagnostics`: Verstöße (nicht leer) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<IrVerifier.Diagnostic> diagnostics()` | Liefert alle Verstöße. | – | Verstöße | – |

## `IrVerifier.Options`

```text
static final record IrVerifier.Options
```

Prüfoptionen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `requireAnchors` | `boolean` | verlangt Positionsanker an Funktionen, Instruktionen (außer Phi) und Terminatoren |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT` | `IrVerifier.Options` | – | Standard: Anker sind Pflicht. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Options(boolean requireAnchors)` | – | `requireAnchors` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean requireAnchors()` | – | – | – | – |

## `JavaBlockImportAssistant`

```text
final class JavaBlockImportAssistant
```

Vervollständigung für Engine-APIs und JOML-Typen innerhalb von `@->{ ... }<<` samt automatischem Header-Import (`#1302`). Der Import steht in einem Java-Block am Skriptkopf; der Java-Block-Compiler hebt Importe in alle Blöcke.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `JavaBlockImportAssistant()` | Erzeugt den Assistenten. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isInJavaBlock(String source, int caret)` | Prüft, ob die Position in einem Java-Block liegt. | `source`: Quelltext<br>`caret`: Zeichenposition | `true` innerhalb von `@->{ ... }<<` | – |
| `List<JavaBlockImportAssistant.Completion> suggest(String source, int caret)` | Vorschläge zum Bezeichner links vom Cursor. | `source`: Quelltext<br>`caret`: Cursorposition | passende Typen, außerhalb von Java-Blöcken leer | – |
| `String apply(String source, int caret, JavaBlockImportAssistant.Completion completion)` | Übernimmt einen Vorschlag und ergänzt bei Bedarf den Import im Skriptkopf. | `source`: Quelltext<br>`caret`: Cursorposition<br>`completion`: gewählter Eintrag | neuer Quelltext | – |

## `JavaBlockImportAssistant.Completion`

```text
static final record JavaBlockImportAssistant.Completion
```

Ein Popup-Eintrag.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `simpleName` | `String` | einfacher Typname |
| `qualifiedName` | `String` | vollqualifizierter Typname |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Completion(String simpleName, String qualifiedName)` | – | `simpleName`<br>`qualifiedName` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String simpleName()` | – | – | – | – |
| `String qualifiedName()` | – | – | – | – |

## `JsonSchemaValidator`

```text
final class JsonSchemaValidator
```

Prüft JSON gegen eine Teilmenge von JSON Schema (`#5486`): `type`, `required`, `properties`, `additionalProperties: false`, `items`, `minItems`, `minLength`, `enum`, `pattern`, `minimum` und `maximum`. Andere Schlüsselwörter werden abgelehnt, damit keine Regel unbemerkt wirkungslos bleibt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> validate(JsonElement value, JsonObject schema)` | Prüft ein Dokument. | `value`: Dokument<br>`schema`: Schema | Fehlermeldungen mit JSON-Pfad; leer, wenn das Dokument gültig ist | `IllegalArgumentException`: bei nicht unterstützten Schlüsselwörtern |

## `KagayakiIr`

```text
final class KagayakiIr
```

KIR — die Kompilier-Zwischendarstellung von KAGAYAKI zwischen getyptem AST und JVM-Bytecode (`#5227`). KIR ist die stabile, dokumentierte Werkzeug-Schnittstelle über der internen `VJavaSsaIr`: SSA-Form mit getypten Werten, Basisblöcken, expliziten Kontrollflusskanten (Vorgängerlisten plus Sprungziele im Terminator) und Quellpositionsankern an jeder Instruktion und jedem Terminator. `lower(VJavaTypeChecker.Result, String)` erzeugt KIR aus einem typgeprüften Modul (dieselbe SSA-Konstruktion wie der Bytecode-Compiler), `print(Module)` und `parse(String)` bilden das textuelle Format verlustfrei aufeinander ab: `parse(print(m)).equals(m)` und `print(parse(t)).equals(t)` für jeden gedruckten Text `t`. Textformat (Version `{@value #FORMAT_VERSION}`) module = "kir " VERSION NL "module " MODNAME " " STRING NL \{ NL function \} function = "fn " IDENT "(" \[ param \{ ", " param \} \] ") -&gt; " type \[ anchor \] " \{" NL \{ block \} "\}" NL param = VALUE ": " type block = LABEL ":" \[ " preds(" LABEL \{ ", " LABEL \} ")" \] NL \{ " " instr NL \} " " term NL instr = VALUE ": " type " = " op \[ anchor \] op = binop " " operand ", " operand binop = add|sub|mul|div|rem|cmp.eq|cmp.ne|cmp.lt|cmp.le | unop " " operand |cmp.gt|cmp.ge; unop = neg|not | "call " IDENT "(" \[ operands \] ")" | "builtin " IDENT "(" \[ operands \] ")" | "phi " "\[" LABEL ": " operand "\]" \{ ", \[" LABEL ": " operand "\]" \} term = ( "jump " LABEL | "br " operand ", " LABEL ", " LABEL | "ret" \[ " " operand \] ) \[ anchor \] operand = VALUE | "int " LONG | "float " DOUBLE | "bool " ( "true" | "false" ) anchor = " @" \[ STRING ":" \] LINE ":" COLUMN (ohne Datei = Quelldatei des Moduls) type = "int" | "float" | "bool" | "void" VALUE = "%" ZAHL; LABEL = "b" ZAHL; STRING = Java-artig mit \" und \\ maskiert; DOUBLE = Double.toString Semantik: `int` = 64-Bit-Ganzzahl, `float` = IEEE-754-double, `bool` = Wahrheitswert, `void` nur als Rückgabetyp. Jeder Wert wird genau einmal definiert (Parameter oder Instruktion); Phi-Eingänge stehen in der Reihenfolge der Vorgängerliste. Die Blöcke stehen in Reverse-Postorder, der erste ist der Eintritt. Konstanten sind Inline-Operanden. `verify(Module)` prüft diese Invarianten.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FORMAT_VERSION` | `String` | `"1"` | Version des Textformats. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static KagayakiIr.Module lower(VJavaTypeChecker.Result checked, String module)` | Übersetzt alle bytecodefähigen (skalaren) Funktionen eines typgeprüften Moduls nach KIR. | `checked`: typgeprüftes Programm ohne Fehler<br>`module`: Modulname | KIR-Modul | `IllegalArgumentException`: bei Typfehlern oder unbekanntem Modul |
| `static KagayakiIr.Function lower(VJavaSsaIr.Function fn, String sourceFile, VJavaCoreAst.Pos declPos)` | Übersetzt eine SSA-Funktion nach KIR. | `fn`: SSA-Funktion<br>`sourceFile`: Standarddatei für Anker ohne Dateiangabe<br>`declPos`: Position der Deklaration oder `null` | KIR-Funktion | – |
| `static String print(KagayakiIr.Module module)` | Druckt ein Modul im Textformat. | `module`: Modul | KIR-Text | – |
| `static KagayakiIr.Module parse(String text)` | Parst KIR-Text. | `text`: KIR-Text | Modul | `KirParseException`: bei Syntaxfehlern |
| `static List<String> verify(KagayakiIr.Module module)` | Prüft die strukturellen KIR-Invarianten (eindeutige Definitionen, definierte Operanden, Kanten konsistent zu Vorgängerlisten, Phi-Eingänge = Vorgänger, Typen der Konstanten und Bedingungen). | `module`: Modul | gefundene Verstöße (leer = gültig) | – |

## `KagayakiIr.Anchor`

```text
static final record KagayakiIr.Anchor
```

Quellpositionsanker.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `String` | Quelldatei |
| `line` | `int` | 1-basierte Zeile |
| `column` | `int` | 1-basierte Spalte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Anchor(String file, int line, int column)` | – | `file`<br>`line`<br>`column` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String file()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `int column()` | – | – | – | – |

## `KagayakiIr.Block`

```text
static final record KagayakiIr.Block
```

Basisblock.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | Blocknummer |
| `predecessors` | `List<Integer>` | Vorgänger (Reihenfolge = Reihenfolge der Phi-Eingänge) |
| `instructions` | `List<KagayakiIr.Instruction>` | Instruktionen (Phis zuerst) |
| `terminator` | `KagayakiIr.Terminator` | Terminator |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Block(int id, List<Integer> predecessors, List<KagayakiIr.Instruction> instructions, KagayakiIr.Terminator terminator)` | Kopiert die Listen. | `id`: Blocknummer<br>`predecessors`: Vorgänger<br>`instructions`: Instruktionen<br>`terminator`: Terminator | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |
| `List<Integer> predecessors()` | – | – | – | – |
| `List<KagayakiIr.Instruction> instructions()` | – | – | – | – |
| `KagayakiIr.Terminator terminator()` | – | – | – | – |

## `KagayakiIr.BoolConst`

```text
static final record KagayakiIr.BoolConst implements KagayakiIr.Operand
```

Wahrheitswertkonstante.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `value` | `boolean` | Wert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BoolConst(boolean value)` | – | `value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `KagayakiIr.Type constantType()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean value()` | – | – | – | – |

## `KagayakiIr.Branch`

```text
static final record KagayakiIr.Branch implements KagayakiIr.Terminator
```

Bedingte Verzweigung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `condition` | `KagayakiIr.Operand` | Bedingung (`bool`) |
| `ifTrue` | `int` | Ziel bei `true` |
| `ifFalse` | `int` | Ziel bei `false` |
| `anchor` | `KagayakiIr.Anchor` | Quellanker |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Branch(KagayakiIr.Operand condition, int ifTrue, int ifFalse, KagayakiIr.Anchor anchor)` | – | `condition`<br>`ifTrue`<br>`ifFalse`<br>`anchor` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<Integer> successors()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `KagayakiIr.Operand condition()` | – | – | – | – |
| `int ifTrue()` | – | – | – | – |
| `int ifFalse()` | – | – | – | – |
| `KagayakiIr.Anchor anchor()` | – | – | – | – |

## `KagayakiIr.FloatConst`

```text
static final record KagayakiIr.FloatConst implements KagayakiIr.Operand
```

Gleitkommakonstante (Gleichheit bitgenau wie `Double#compare`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `value` | `double` | Wert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FloatConst(double value)` | – | `value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `KagayakiIr.Type constantType()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double value()` | – | – | – | – |

## `KagayakiIr.Function`

```text
static final record KagayakiIr.Function
```

Funktion.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `params` | `List<KagayakiIr.Param>` | Parameter |
| `returnType` | `KagayakiIr.Type` | Rückgabetyp |
| `anchor` | `KagayakiIr.Anchor` | Quellanker der Deklaration oder `null` |
| `blocks` | `List<KagayakiIr.Block>` | Blöcke in Reverse-Postorder (erster = Eintritt) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Function(String name, List<KagayakiIr.Param> params, KagayakiIr.Type returnType, KagayakiIr.Anchor anchor, List<KagayakiIr.Block> blocks)` | Kopiert die Listen. | `name`: Name<br>`params`: Parameter<br>`returnType`: Rückgabetyp<br>`anchor`: Quellanker<br>`blocks`: Blöcke | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `List<KagayakiIr.Param> params()` | – | – | – | – |
| `KagayakiIr.Type returnType()` | – | – | – | – |
| `KagayakiIr.Anchor anchor()` | – | – | – | – |
| `List<KagayakiIr.Block> blocks()` | – | – | – | – |

## `KagayakiIr.Instruction`

```text
static final record KagayakiIr.Instruction
```

Instruktion `%result: type = opcode ...`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `result` | `int` | Ergebniswertnummer |
| `type` | `KagayakiIr.Type` | Ergebnistyp |
| `opcode` | `KagayakiIr.Opcode` | Opcode |
| `callee` | `String` | Funktions-/Builtin-Name bei `call`/`builtin`, sonst `null` |
| `operands` | `List<KagayakiIr.Operand>` | Operanden (bei Phis leer) |
| `incoming` | `List<KagayakiIr.PhiInput>` | Phi-Eingänge (sonst leer) |
| `anchor` | `KagayakiIr.Anchor` | Quellanker oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Instruction(int result, KagayakiIr.Type type, KagayakiIr.Opcode opcode, String callee, List<KagayakiIr.Operand> operands, List<KagayakiIr.PhiInput> incoming, KagayakiIr.Anchor anchor)` | Kopiert die Listen. | `result`: Ergebniswertnummer<br>`type`: Ergebnistyp<br>`opcode`: Opcode<br>`callee`: Funktionsname<br>`operands`: Operanden<br>`incoming`: Phi-Eingänge<br>`anchor`: Quellanker | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int result()` | – | – | – | – |
| `KagayakiIr.Type type()` | – | – | – | – |
| `KagayakiIr.Opcode opcode()` | – | – | – | – |
| `String callee()` | – | – | – | – |
| `List<KagayakiIr.Operand> operands()` | – | – | – | – |
| `List<KagayakiIr.PhiInput> incoming()` | – | – | – | – |
| `KagayakiIr.Anchor anchor()` | – | – | – | – |

## `KagayakiIr.IntConst`

```text
static final record KagayakiIr.IntConst implements KagayakiIr.Operand
```

Ganzzahlkonstante.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `value` | `long` | Wert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IntConst(long value)` | – | `value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `KagayakiIr.Type constantType()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long value()` | – | – | – | – |

## `KagayakiIr.Jump`

```text
static final record KagayakiIr.Jump implements KagayakiIr.Terminator
```

Unbedingter Sprung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `target` | `int` | Zielblock |
| `anchor` | `KagayakiIr.Anchor` | Quellanker |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Jump(int target, KagayakiIr.Anchor anchor)` | – | `target`<br>`anchor` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<Integer> successors()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int target()` | – | – | – | – |
| `KagayakiIr.Anchor anchor()` | – | – | – | – |

## `KagayakiIr.KirParseException`

```text
static final class KagayakiIr.KirParseException extends RuntimeException
```

Syntaxfehler im KIR-Text.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `KirParseException(int line, String message)` | Erzeugt die Ausnahme. | `line`: 1-basierte Zeile<br>`message`: Meldung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int line()` | Liefert die Zeile. | – | 1-basierte Zeile | – |

## `KagayakiIr.Module`

```text
static final record KagayakiIr.Module
```

KIR-Modul.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Modulname |
| `sourceFile` | `String` | Quelldatei (Standarddatei der Anker) |
| `functions` | `List<KagayakiIr.Function>` | Funktionen in Deklarationsreihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Module(String name, String sourceFile, List<KagayakiIr.Function> functions)` | Kopiert die Liste. | `name`: Modulname<br>`sourceFile`: Quelldatei<br>`functions`: Funktionen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `KagayakiIr.Function function(String functionName)` | Sucht eine Funktion. | `functionName`: Name | Funktion oder `null` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `List<KagayakiIr.Function> functions()` | – | – | – | – |

## `KagayakiIr.Opcode`

```text
static final enum KagayakiIr.Opcode
```

Opcode einer Instruktion.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ADD` | Addition. |
| `SUB` | Subtraktion. |
| `MUL` | Multiplikation. |
| `DIV` | Division. |
| `REM` | Rest. |
| `CMP_EQ` | Gleichheit. |
| `CMP_NE` | Ungleichheit. |
| `CMP_LT` | Kleiner. |
| `CMP_LE` | Kleiner-gleich. |
| `CMP_GT` | Größer. |
| `CMP_GE` | Größer-gleich. |
| `NEG` | Arithmetische Negation. |
| `NOT` | Logische Negation. |
| `CALL` | Aufruf einer Modulfunktion. |
| `BUILTIN` | Eingebaute Funktion (`toFloat`, `toInt`, `sqrt`). |
| `PHI` | Phi-Knoten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static KagayakiIr.Opcode[] values()` | – | – | – | – |
| `static KagayakiIr.Opcode valueOf(String name)` | – | `name` | – | – |
| `String mnemonic()` | Liefert das Mnemonic im Textformat. | – | Mnemonic | – |
| `int arity()` | Liefert die feste Operandenzahl. | – | Operandenzahl oder `-1` bei variabler Zahl | – |

## `KagayakiIr.Operand`

```text
static sealed interface KagayakiIr.Operand
```

Operand: Wertreferenz oder Konstante.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `KagayakiIr.Type constantType()` | Liefert den Typ des Operanden, sofern er ohne Kontext bekannt ist. | – | Typ oder `null` bei Wertreferenzen | – |

## `KagayakiIr.Param`

```text
static final record KagayakiIr.Param
```

Funktionsparameter.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | Wertnummer |
| `type` | `KagayakiIr.Type` | Typ |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Param(int id, KagayakiIr.Type type)` | – | `id`<br>`type` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |
| `KagayakiIr.Type type()` | – | – | – | – |

## `KagayakiIr.PhiInput`

```text
static final record KagayakiIr.PhiInput
```

Phi-Eingang.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `block` | `int` | Vorgängerblock |
| `value` | `KagayakiIr.Operand` | Wert auf dieser Kante |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PhiInput(int block, KagayakiIr.Operand value)` | – | `block`<br>`value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int block()` | – | – | – | – |
| `KagayakiIr.Operand value()` | – | – | – | – |

## `KagayakiIr.Return`

```text
static final record KagayakiIr.Return implements KagayakiIr.Terminator
```

Rücksprung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `value` | `KagayakiIr.Operand` | Rückgabewert oder `null` bei `void` |
| `anchor` | `KagayakiIr.Anchor` | Quellanker |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Return(KagayakiIr.Operand value, KagayakiIr.Anchor anchor)` | – | `value`<br>`anchor` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<Integer> successors()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `KagayakiIr.Operand value()` | – | – | – | – |
| `KagayakiIr.Anchor anchor()` | – | – | – | – |

## `KagayakiIr.Terminator`

```text
static sealed interface KagayakiIr.Terminator
```

Blockterminator mit expliziten Kontrollflusskanten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `KagayakiIr.Anchor anchor()` | Liefert den Quellanker. | – | Anker oder `null` | – |
| `List<Integer> successors()` | Liefert die Nachfolgerblöcke. | – | Blocknummern | – |

## `KagayakiIr.Type`

```text
static final enum KagayakiIr.Type
```

Werttyp.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INT` | 64-Bit-Ganzzahl (vJava `Int`). |
| `FLOAT` | IEEE-754-double (vJava `Float`). |
| `BOOL` | Wahrheitswert (vJava `Bool`). |
| `VOID` | Kein Wert (vJava `Unit`, nur Rückgabe). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static KagayakiIr.Type[] values()` | – | – | – | – |
| `static KagayakiIr.Type valueOf(String name)` | – | `name` | – | – |
| `String keyword()` | Liefert das Schlüsselwort im Textformat. | – | Schlüsselwort | – |

## `KagayakiIr.ValueRef`

```text
static final record KagayakiIr.ValueRef implements KagayakiIr.Operand
```

Referenz auf einen SSA-Wert.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | Wertnummer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ValueRef(int id)` | – | `id` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `KagayakiIr.Type constantType()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |

## `KagdictChecker`

```text
final class KagdictChecker
```

Prüft Dialogtexte gegen eine `.kagdict`-Wortliste (`#1375`). Format je Zeile (Leerzeilen und Zeilen mit `#` werden ignoriert): • `variant <Schreibweise> -> <Kanonisch>`: falsche Schreibweise, Auto-Fix ersetzt sie. • `forbid <Wort>`: verbotener Anachronismus oder Begriff, ohne Auto-Fix, Groß-/Kleinschreibung egal. Treffer nur an Wortgrenzen, damit etwa `KAGAYAKIs` nicht eigenständig gewertet wird.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static KagdictChecker parse(String dictionary)` | Liest eine Wortliste. | `dictionary`: Inhalt der `.kagdict`-Datei | Prüfer | `IllegalArgumentException`: bei einer unbekannten oder fehlerhaften Zeile |
| `List<KagdictChecker.Finding> check(String text)` | Prüft einen Text. | `text`: Dialogtext | Warnungen in Textreihenfolge | – |
| `static String autoFix(String text, List<KagdictChecker.Finding> findings)` | Wendet alle Auto-Fixes an. Die Ersetzungen laufen von hinten nach vorn, damit sich die Positionen davor nicht verschieben. | `text`: Originaltext<br>`findings`: Ergebnis von `check(String)` für denselben Text | korrigierter Text | – |

## `KagdictChecker.Finding`

```text
static final record KagdictChecker.Finding
```

Stilwarnung mit Position (1-basiert) und optionalem Ersatztext.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `line` | `int` | Zeile im Dialogtext (1-basiert) |
| `column` | `int` | Spalte im Dialogtext (1-basiert) |
| `found` | `String` | gefundener Text |
| `message` | `String` | Warntext |
| `replacement` | `String` | Ersatz für den Auto-Fix, `null` wenn es keinen gibt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Finding(int line, int column, String found, String message, String replacement)` | – | `line`<br>`column`<br>`found`<br>`message`<br>`replacement` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int line()` | – | – | – | – |
| `int column()` | – | – | – | – |
| `String found()` | – | – | – | – |
| `String message()` | – | – | – | – |
| `String replacement()` | – | – | – | – |

## `KagProfile`

```text
final class KagProfile
```

Profiler-Aufzeichnung im komprimierten Binärformat `.kagprof` mit A/B-Vergleich (`#1288`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `KagProfile()` | Erzeugt eine leere Aufzeichnung. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void add(KagProfile.Frame frame)` | Hängt einen Frame an. | `frame`: Frame | – | – |
| `List<KagProfile.Frame> frames()` | Alle Frames. | – | unveränderliche Kopie | – |
| `void save(Path file)` | Speichert die Aufzeichnung gzip-komprimiert. | `file`: Zieldatei (`.kagprof`) | – | `IOException`: bei Schreibfehlern |
| `static KagProfile load(Path file)` | Lädt eine Aufzeichnung. | `file`: `.kagprof`-Datei | Aufzeichnung | `IOException`: bei Lesefehlern oder ungültigem Format |
| `static List<KagProfile.Diff> compare(KagProfile baseline, KagProfile current, double thresholdMs)` | Vergleicht Mittelwerte je Pass (CPU, GPU) und den Speicher. | `baseline`: Basisaufzeichnung<br>`current`: aktuelle Sitzung<br>`thresholdMs`: ab dieser Differenz wird eine Zeit markiert (Speicher: ab 1 %) | Zeilen in Pass-Reihenfolge | – |
| `static String render(List<KagProfile.Diff> rows)` | Formatiert die Differenz-Tabelle mit ANSI-Farben. | `rows`: Vergleichszeilen | Text | – |

## `KagProfile.Diff`

```text
static final record KagProfile.Diff
```

Eine Zeile der Differenz-Tabelle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `metric` | `String` | Messgröße, z. B. `shadow GPU ms` |
| `baseline` | `double` | Mittelwert der Basis |
| `current` | `double` | Mittelwert der aktuellen Sitzung |
| `delta` | `double` | absolute Differenz |
| `percent` | `double` | relative Differenz; unendlich bei Basis 0 |
| `highlight` | `KagProfile.Highlight` | Markierung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Diff(String metric, double baseline, double current, double delta, double percent, KagProfile.Highlight highlight)` | – | `metric`<br>`baseline`<br>`current`<br>`delta`<br>`percent`<br>`highlight` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String metric()` | – | – | – | – |
| `double baseline()` | – | – | – | – |
| `double current()` | – | – | – | – |
| `double delta()` | – | – | – | – |
| `double percent()` | – | – | – | – |
| `KagProfile.Highlight highlight()` | – | – | – | – |

## `KagProfile.Frame`

```text
static final record KagProfile.Frame
```

Ein Frame.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `memoryBytes` | `long` | belegter Speicher |
| `passes` | `Map<String, KagProfile.Pass>` | Zeiten je Pass |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Frame(long memoryBytes, Map<String, KagProfile.Pass> passes)` | Kopiert die Map. | `memoryBytes`<br>`passes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long memoryBytes()` | – | – | – | – |
| `Map<String, KagProfile.Pass> passes()` | – | – | – | – |

## `KagProfile.Highlight`

```text
static final enum KagProfile.Highlight
```

Markierung einer Vergleichszeile.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RED` | Regression. |
| `GREEN` | Verbesserung. |
| `NONE` | Unverändert. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static KagProfile.Highlight[] values()` | – | – | – | – |
| `static KagProfile.Highlight valueOf(String name)` | – | `name` | – | – |

## `KagProfile.Pass`

```text
static final record KagProfile.Pass
```

Zeiten eines Render-Passes in einem Frame.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `cpuNanos` | `long` | CPU-Zeit |
| `gpuNanos` | `long` | GPU-Zeit |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Pass(long cpuNanos, long gpuNanos)` | – | `cpuNanos`<br>`gpuNanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long cpuNanos()` | – | – | – | – |
| `long gpuNanos()` | – | – | – | – |

## `KagRecording`

```text
final class KagRecording
```

Aufzeichnung von RNG-Seed, Frame-Deltas, Eingaben und Choices als `.kagrec` mit deterministischem Replay und Scrubbing (`#1266`). Aufzeichnen und Abspielen wenden jedes Ereignis über dieselbe Funktion auf die Laufzeit an.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `KagRecording(long seed, String entryLabel)` | Leere Aufzeichnung. | `seed`: RNG-Seed der Laufzeit<br>`entryLabel`: Startlabel | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void start(ScriptRuntime runtime)` | Startet eine frische Laufzeit mit Seed und Startlabel. | `runtime`: unbenutzte Laufzeit | – | – |
| `void record(ScriptRuntime runtime, KagRecording.Event event)` | Zeichnet ein Ereignis auf und wendet es an. | `runtime`: laufende Laufzeit<br>`event`: Ereignis | – | – |
| `List<KagRecording.Event> events()` | Ereignisse in Aufnahmereihenfolge. | – | Kopie | – |
| `ScriptRuntime replay(Supplier<ScriptRuntime> factory, int upTo)` | Spielt bis vor das Ereignis `upTo` ab (Scrubbing: beliebige Position, jeweils ab Start). | `factory`: liefert eine frische Laufzeit<br>`upTo`: Anzahl anzuwendender Ereignisse | Laufzeit an dieser Position | – |
| `KagRecording.StateSnapshot replayToEnd(Supplier<ScriptRuntime> factory)` | Spielt die ganze Aufzeichnung ab. | `factory`: liefert eine frische Laufzeit | Endstand | – |
| `void save(Path file)` | Schreibt die `.kagrec`-Datei. | `file`: Ziel | – | – |
| `static KagRecording load(Path file)` | Liest eine `.kagrec`-Datei. | `file`: Quelle | Aufzeichnung | `IllegalArgumentException`: bei fremdem oder beschädigtem Inhalt |

## `KagRecording.Event`

```text
static final record KagRecording.Event
```

Ein Ereignis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `KagRecording.Kind` | Art |
| `a` | `long` | erster Wert |
| `b` | `int` | zweiter Wert |
| `c` | `int` | dritter Wert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Event(KagRecording.Kind kind, long a, int b, int c)` | – | `kind`<br>`a`<br>`b`<br>`c` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `KagRecording.Kind kind()` | – | – | – | – |
| `long a()` | – | – | – | – |
| `int b()` | – | – | – | – |
| `int c()` | – | – | – | – |

## `KagRecording.Kind`

```text
static final enum KagRecording.Kind
```

Ereignisart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FRAME` | Frame; `a` = Delta in Nanosekunden. |
| `KEY` | Taste; `a` = GLFW-Keycode, `b` = Aktion. |
| `MOUSE` | Maus; `a` = x, `b` = y, `c` = Aktion (1 = Klick). |
| `CHOICE` | Menüwahl; `a` = Optionsindex. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static KagRecording.Kind[] values()` | – | – | – | – |
| `static KagRecording.Kind valueOf(String name)` | – | `name` | – | – |

## `KagRecording.StateSnapshot`

```text
static final record KagRecording.StateSnapshot
```

Stand der Laufzeit nach einem Replay.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `hash` | `String` | SHA-256 über Variablen, Position und Status |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StateSnapshot(String hash)` | – | `hash` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static KagRecording.StateSnapshot of(ScriptRuntime runtime)` | Erfasst den aktuellen Stand. | `runtime`: Laufzeit | Snapshot | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String hash()` | – | – | – | – |

## `KgyTraceCoverageAnalyzer`

```text
final class KgyTraceCoverageAnalyzer
```

Aggregiert `.kgytrace`-Playthrough-Logs zu Knoten-, Kanten- und Choice-Abdeckung (`#4237`). Trace-Format (Text, UTF-8): je Zeile ein Eintrag. `N <id>` markiert einen besuchten Knoten, `E <id>` eine durchlaufene Kante. Leere Zeilen und Zeilen, die mit `#` beginnen, werden ignoriert. Jede andere Zeile, unbekannte IDs und Verstöße gegen die Grenzen werden abgelehnt. Die Choice-Abdeckung betrachtet nur Kanten der Art `ChoiceEdge.Kind#CHOICE`. Prozentwerte sind `covered * 100.0 / total`; bei `total == 0` ist der Wert `100.0`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_TRACE_BYTES` | `int` | `4194304` | Obergrenze der Dateigröße in Bytes. |
| `MAX_TRACE_LINES` | `int` | `1000000` | Obergrenze der Zeilen je Trace. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static KgyTraceCoverageAnalyzer.Report analyze(StoryGraph graph, Collection<String> traces)` | Aggregiert mehrere Traces eines Builds. | `graph`: Graph, zu dem die Traces gehören<br>`traces`: Trace-Texte (je ein Playthrough) | Abdeckungsbericht | `IllegalArgumentException`: bei Format-, Grenz- oder ID-Verstößen |

## `KgyTraceCoverageAnalyzer.Report`

```text
static final record KgyTraceCoverageAnalyzer.Report
```

Abdeckungsbericht über alle übergebenen Traces.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `nodeCount` | `int` | Anzahl der Knoten im Graphen |
| `coveredNodes` | `int` | Anzahl besuchter Knoten |
| `nodePercent` | `double` | Knotenabdeckung in Prozent |
| `edgeCount` | `int` | Anzahl der Kanten |
| `coveredEdges` | `int` | Anzahl durchlaufener Kanten |
| `edgePercent` | `double` | Kantenabdeckung in Prozent |
| `choiceCount` | `int` | Anzahl der Choice-Kanten |
| `coveredChoices` | `int` | Anzahl durchlaufener Choice-Kanten |
| `choicePercent` | `double` | Choice-Abdeckung in Prozent |
| `uncoveredChoiceIds` | `List<Integer>` | IDs ungetesteter Choice-Kanten, aufsteigend sortiert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(int nodeCount, int coveredNodes, double nodePercent, int edgeCount, int coveredEdges, double edgePercent, int choiceCount, int coveredChoices, double choicePercent, List<Integer> uncoveredChoiceIds)` | Prüft die Komponenten und macht die Liste unveränderlich. | `nodeCount`<br>`coveredNodes`<br>`nodePercent`<br>`edgeCount`<br>`coveredEdges`<br>`edgePercent`<br>`choiceCount`<br>`coveredChoices`<br>`choicePercent`<br>`uncoveredChoiceIds` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int nodeCount()` | – | – | – | – |
| `int coveredNodes()` | – | – | – | – |
| `double nodePercent()` | – | – | – | – |
| `int edgeCount()` | – | – | – | – |
| `int coveredEdges()` | – | – | – | – |
| `double edgePercent()` | – | – | – | – |
| `int choiceCount()` | – | – | – | – |
| `int coveredChoices()` | – | – | – | – |
| `double choicePercent()` | – | – | – | – |
| `List<Integer> uncoveredChoiceIds()` | – | – | – | – |

## `KirReferenceSemantics`

```text
final class KirReferenceSemantics
```

Referenzsemantik für eine Teilmenge von KIR (`#5405`). Die Auswertung ist eine unabhängige Groß-Schritt-Umgebung über ganzzahlige SSA-Werte und dient als Vergleichsinstanz zum `IrInterpreter`. Unterstützt werden einblockige Funktionen mit `int`-Parametern, den Opcodes `add`, `sub`, `mul`, `neg` sowie `return`. Eine formale Beweisumgebung in K oder Lean ist damit nicht enthalten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static long evaluate(KagayakiIr.Function function, long... args)` | Wertet eine unterstützte Funktion mit ganzzahligen Argumenten aus. | `function`: Funktion mit einem Block<br>`args`: Argumente in Parameterreihenfolge | Rückgabewert | `IllegalArgumentException`: bei nicht unterstützten Konstrukten oder falscher Argumentzahl |

## `LabelBookmarkManager`

```text
final class LabelBookmarkManager
```

Thread-safe manager for authoring bookmarks on `.vjava` script labels, supporting categorization, notes, lookup, category filtering, and atomic JSON persistence via Gson.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LabelBookmarkManager()` | Creates an empty `LabelBookmarkManager`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `LabelBookmarkManager.LabelBookmark addOrUpdate(String label, String category, String note)` | Adds a new bookmark or updates an existing bookmark for `label`. | `label`: target `.vjava` label name (must not be `null` or blank)<br>`category`: bookmark category (must not be `null` or blank)<br>`note`: authoring note (must not be `null`; may be empty) | the stored immutable `LabelBookmark` | – |
| `boolean remove(String label)` | Removes the bookmark associated with `label`, if present. | `label`: label name to remove (must not be `null`) | `true` if a bookmark existed and was removed, `false` otherwise | – |
| `Optional<LabelBookmarkManager.LabelBookmark> find(String label)` | Looks up a bookmark by label name. | `label`: label name to look up (must not be `null`) | `Optional` containing the bookmark if present | – |
| `List<LabelBookmarkManager.LabelBookmark> listAll()` | Returns an unmodifiable snapshot list of all stored bookmarks in insertion order. | – | unmodifiable list of all `LabelBookmark` entries | – |
| `List<LabelBookmarkManager.LabelBookmark> filterByCategory(String category)` | Returns an unmodifiable list of bookmarks matching `category` (case-insensitive). | `category`: category filter string (must not be `null` or blank) | unmodifiable list of matching `LabelBookmark` entries | – |
| `void save(Path targetFile)` | Atomically serializes all bookmarks to `targetFile` in JSON format, creating parent directories if needed. | `targetFile`: destination JSON file path (must not be `null`) | – | `IOException`: if directory creation, serialization, or atomic file move fails |
| `static LabelBookmarkManager load(Path sourceFile)` | Loads bookmarks from a JSON file previously written by `save(Path)`. | `sourceFile`: source JSON file path (must not be `null`) | populated `LabelBookmarkManager` | `IOException`: if the file does not exist, cannot be read, or contains invalid JSON |

## `LabelBookmarkManager.LabelBookmark`

```text
static final record LabelBookmarkManager.LabelBookmark
```

Immutable bookmark attached to a `.vjava` script label.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `label` | `String` | target `.vjava` label name (must not be `null` or blank) |
| `category` | `String` | bookmark category tag (must not be `null` or blank) |
| `note` | `String` | authoring note text (must not be `null`; may be empty) |
| `createdAt` | `Instant` | UTC creation/update timestamp (defaults to `Instant#now()` if `null`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LabelBookmark(String label, String category, String note, Instant createdAt)` | Validates and normalizes bookmark fields. | `label`<br>`category`<br>`note`<br>`createdAt` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String label()` | – | – | – | – |
| `String category()` | – | – | – | – |
| `String note()` | – | – | – | – |
| `Instant createdAt()` | – | – | – | – |

## `LabelEditHints`

```text
final class LabelEditHints
```

Weiche Belegungshinweise für Labels (`#1353`): Wer ein Label gerade bearbeitet, wird allen Beobachtern sofort gemeldet, bevor ein zweiter Autor dieselbe Szene umschreibt. Die Hinweise sperren nichts; sie sind nur Badges. Die Übertragung im Team-Netzwerk liegt außerhalb dieser Klasse, der Kern ist synchron und ohne Wartezeit.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LabelEditHints()` | Erzeugt einen Hinweis-Dienst ohne Belegungen und Beobachter. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void subscribe(Consumer<LabelEditHints.Hint> listener)` | Meldet einen Beobachter an. Er erhält jede Belegungsänderung. | `listener`: Empfänger | – | – |
| `Optional<String> claim(String label, String user)` | Belegt ein Label. Eine bestehende Belegung durch einen anderen Autor bleibt bestehen; der Hinweis zeigt, dass beide bearbeiten. | `label`: Labelname<br>`user`: Autor | bisheriger Halter, wenn ein anderer Autor das Label schon hielt | – |
| `void release(String label, String user)` | Gibt ein Label frei, sofern `user` es hält. | `label`: Labelname<br>`user`: Autor | – | – |
| `Optional<String> holder(String label)` | Liefert den aktuellen Halter eines Labels. | `label`: Labelname | Halter oder leer | – |

## `LabelEditHints.Hint`

```text
static final record LabelEditHints.Hint
```

Belegungsänderung eines Labels.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `label` | `String` | Labelname |
| `user` | `String` | Autor |
| `claimed` | `boolean` | `true` bei Übernahme, `false` bei Freigabe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Hint(String label, String user, boolean claimed)` | – | `label`<br>`user`<br>`claimed` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String label()` | – | – | – | – |
| `String user()` | – | – | – | – |
| `boolean claimed()` | – | – | – | – |

## `LanguageChangelog`

```text
final class LanguageChangelog
```

Erzeugt einen Änderungsbericht zwischen zwei Sprachversionen aus Grammatik- und API-Diffs (`#5396`). Ein `Snapshot` hält je Sprachversion die Schlüsselwörter der Grammatik und die API-Symbole. Der Bericht vergleicht beide Mengen und listet Hinzugefügtes und Entferntes sortiert als Markdown. Jedes neue Schlüsselwort oder Symbol im neuen Snapshot erscheint damit automatisch im Changelog.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String markdown(LanguageChangelog.Snapshot from, LanguageChangelog.Snapshot to)` | Erzeugt den Änderungsbericht von `from` nach `to`. | `from`: Ausgangsversion<br>`to`: Zielversion | Markdown-Bericht; ohne Unterschiede ein Hinweis darauf | – |

## `LanguageChangelog.Snapshot`

```text
static final record LanguageChangelog.Snapshot
```

Stand einer Sprachversion.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `version` | `String` | Versionsbezeichnung, z. B. `1.1.0` |
| `keywords` | `Set<String>` | Schlüsselwörter der Grammatik |
| `apiSymbols` | `Set<String>` | API-Symbole (z. B. vollqualifizierte Namen) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Snapshot(String version, Set<String> keywords, Set<String> apiSymbols)` | Validiert und kopiert die Mengen unveränderlich. | `version`: Versionsbezeichnung<br>`keywords`: Schlüsselwörter<br>`apiSymbols`: API-Symbole | `NullPointerException`: bei `null`-Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String version()` | – | – | – | – |
| `Set<String> keywords()` | – | – | – | – |
| `Set<String> apiSymbols()` | – | – | – | – |

## `LegacyEditorPackages`

```text
final class LegacyEditorPackages
```

Erzeugt das Emacs-Paket `vjava-mode.el` (`eglot` und `lsp-mode`) und das LSP-Paket für Sublime Text (`#5352`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Map<String, String> files(List<String> command)` | Erzeugt alle Dateien. | `command`: Startbefehl des Sprachservers, z. B. `EditorConfigsBundle#serverCommand(Path)` | Inhalte je relativem Pfad | – |
| `static void write(Path target, List<String> command)` | Schreibt die Dateien von `files(List)` unter ein Verzeichnis. | `target`: Zielverzeichnis<br>`command`: Startbefehl des Sprachservers | – | `IOException`: bei Schreibfehlern |

## `LicenseHeaderLint`

```text
final class LicenseHeaderLint implements VJavaLintEngine.LintRule
```

Lint-Regel für Lizenzköpfe in `.vjava`-Dateien mit `--fix` (`#5392`). Der Kopf steht als reiner Text (ohne Kommentarzeichen) in `{@value #HEADER_FILE}` im Projektwurzelverzeichnis oder in der mit `--header` angegebenen Datei. Eine Datei hat den Kopf, wenn ihre ersten Zeilen (nach einem BOM) Kommentare (`//` oder `#`) mit genau diesem Text sind. Ergänzt wird der Kopf als `//`-Block mit folgender Leerzeile; BOM, Zeilenenden und der übrige Inhalt bleiben erhalten. Aufruf: `LicenseHeaderLint [--fix] [--header <datei>] <projekt>`; Exit-Codes: `0` ok, `1` Köpfe fehlen, `2` Fehler.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `HEADER_FILE` | `String` | `".vjava-license-header"` | Dateiname des Kopftexts im Projekt. |
| `RULE_ID` | `String` | `"license-header"` | Regelkennung. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LicenseHeaderLint(List<String> header)` | Erzeugt die Regel. | `header`: Kopfzeilen ohne Kommentarzeichen | `IllegalArgumentException`: wenn der Kopf leer ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean hasHeader(String source)` | Prüft, ob der Quelltext mit dem Kopf beginnt. | `source`: Quelltext | `true`, wenn der Kopf vorhanden ist | – |
| `String addHeader(String source)` | Ergänzt den Kopf, falls er fehlt. | `source`: Quelltext | Quelltext mit Kopf; unverändert, wenn er schon vorhanden ist | – |
| `List<VJavaDiagnostic> check(Path projectRoot)` | – | `projectRoot` | – | – |
| `List<Path> affected(Path projectRoot)` | Liefert alle Skripte ohne Kopf. | `projectRoot`: Projektwurzel | sortierte Dateien | `IOException`: bei Lesefehlern (auch bei Dateien, die kein UTF-8 sind) |
| `List<Path> fix(Path projectRoot)` | Ergänzt den Kopf in allen betroffenen Skripten. | `projectRoot`: Projektwurzel | geänderte Dateien | `IOException`: bei Lese- oder Schreibfehlern |
| `static int run(String[] args, PrintStream out, PrintStream err)` | Kommandozeilenlauf ohne `System.exit`. | `args`: Argumente<br>`out`: Standardausgabe<br>`err`: Fehlerausgabe | Exit-Code | – |
| `static void main(String[] args)` | Einstiegspunkt. | `args`: Argumente | – | – |

## `LightmapUvGenerator`

```text
final class LightmapUvGenerator
```

Automatischer Lightmap-UV-Unwrapper (`#4644`): erzeugt ein zweites, überlappungsfreies UV-Set für ein Dreiecksnetz. Ablauf: (1) Dreiecke werden per Region-Growing über Kantenadjazenz zu Charts zusammengefasst, solange die Normale eines Dreiecks höchstens `Config#maxNormalAngleDegrees()` von der Normale des Start-Dreiecks und der mittleren Chart-Normale abweicht. (2) Jedes Chart wird planar entlang seiner mittleren Normale projiziert und flächentreu skaliert (Weltfläche = UV-Fläche), sodass alle Charts dieselbe mittlere Texeldichte erhalten (Texel-Dichte-Ausgleich). Faltet sich ein projiziertes Chart selbst über, wird es mit halbem Winkelkriterium neu zerlegt. (3) Jedes Chart wird auf sein flächenminimales umschließendes Rechteck gedreht. (4) Die Rechtecke werden mit MaxRects (90°-Drehung erlaubt) und einem festen Gutter von `Config#paddingTexels()` Texeln zwischen Charts und zum Atlasrand gepackt; die größte Texeldichte, bei der alles in den Atlas `Config#maxAtlasSize()`² passt, wird per Bisektion gesucht. (5) Der Atlas wird auf ein rechteckiges Minimum zugeschnitten (Breite und Höhe Vielfache von 4 wegen BC7-Blöcken). Der Algorithmus arbeitet rein in Java auf der CPU. Nicht in der Studio-Oberfläche verdrahtet; die Auslastung ist die Summe der tatsächlichen UV-Dreiecksflächen geteilt durch die Atlasfläche (nicht die der Chart-Rechtecke).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LightmapUvGenerator.Result unwrap(LightmapUvGenerator.Mesh mesh, LightmapUvGenerator.Config config)` | Berechnet das Lightmap-UV-Set. Der Unwrap wird für mehrere Normalenwinkel (`max`, `0,75·max`, `0,55·max`, `0,4·max`) parallel berechnet; zurückgegeben wird das Ergebnis mit der größten Auslastung (bei Gleichstand der größere Winkel). Jedes Ergebnis hält den Winkel `max` ein. | `mesh`: Eingabenetz (keine entarteten Dreiecke)<br>`config`: Parameter | Ergebnis mit neuem Vertexpuffer, Indizes, UV-Set und Kennzahlen | `IllegalArgumentException`: bei entarteten Dreiecken, leerem Netz oder zu kleinem Atlas |

## `LightmapUvGenerator.Chart`

```text
static final record LightmapUvGenerator.Chart
```

Ein Chart im Atlas.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | Chart-Nummer |
| `triangles` | `int[]` | Dreiecke des Eingabenetzes |
| `x` | `double` | linke Kante des Chart-Rechtecks in Texeln (ohne Gutter) |
| `y` | `double` | obere Kante in Texeln |
| `width` | `double` | Breite in Texeln |
| `height` | `double` | Höhe in Texeln |
| `rotation` | `int` | Drehung des Charts im Atlas in 90°-Schritten (`0..3`) |
| `worldArea` | `double` | Fläche im Weltraum |
| `uvAreaTexels` | `double` | Fläche im Atlas in Texeln² |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Chart(int id, int[] triangles, double x, double y, double width, double height, int rotation, double worldArea, double uvAreaTexels)` | – | `id`<br>`triangles`<br>`x`<br>`y`<br>`width`<br>`height`<br>`rotation`<br>`worldArea`<br>`uvAreaTexels` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |
| `int[] triangles()` | – | – | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double width()` | – | – | – | – |
| `double height()` | – | – | – | – |
| `int rotation()` | – | – | – | – |
| `double worldArea()` | – | – | – | – |
| `double uvAreaTexels()` | – | – | – | – |

## `LightmapUvGenerator.Config`

```text
static final record LightmapUvGenerator.Config
```

Parameter des Unwrappers.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `maxNormalAngleDegrees` | `double` | größte erlaubte Normalenabweichung innerhalb eines Charts in Grad (`1..89`) |
| `maxAtlasSize` | `int` | größte Atlas-Kantenlänge in Texeln (Vielfaches von 4) |
| `paddingTexels` | `int` | Gutter in Texeln zwischen Charts und zum Atlasrand |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(double maxNormalAngleDegrees, int maxAtlasSize, int paddingTexels)` | Prüft die Parameter. | `maxNormalAngleDegrees`<br>`maxAtlasSize`<br>`paddingTexels` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LightmapUvGenerator.Config defaults()` | Standardwerte: 45° Normalenwinkel, Atlas bis 1024 Texel, 2 Texel Gutter. | – | Standard-Konfiguration | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double maxNormalAngleDegrees()` | – | – | – | – |
| `int maxAtlasSize()` | – | – | – | – |
| `int paddingTexels()` | – | – | – | – |

## `LightmapUvGenerator.Mesh`

```text
static final record LightmapUvGenerator.Mesh
```

Dreiecksnetz als Eingabe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `positions` | `float[]` | Positionen `x,y,z` je Vertex |
| `indices` | `int[]` | Dreiecksindizes (Vielfaches von 3, gegen den Uhrzeigersinn von außen gesehen) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Mesh(float[] positions, int[] indices)` | Prüft Längen und Indexbereich. | `positions`<br>`indices` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int triangleCount()` | Liefert die Dreieckszahl. | – | Dreiecke | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float[] positions()` | – | – | – | – |
| `int[] indices()` | – | – | – | – |

## `LightmapUvGenerator.Result`

```text
static final record LightmapUvGenerator.Result
```

Ergebnis des Unwraps. Die Vertexliste ist je Chart aufgetrennt; `sourceVertex()` verweist auf den Ursprungsvertex, damit weitere Attribute kopiert werden können.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `positions` | `float[]` | Positionen der neuen Vertexliste |
| `indices` | `int[]` | Dreiecksindizes in dieselbe Reihenfolge wie das Eingabenetz |
| `lightmapUv` | `float[]` | UV-Set `u,v` in `[0,1]` je neuem Vertex |
| `sourceVertex` | `int[]` | Ursprungsindex je neuem Vertex |
| `charts` | `List<LightmapUvGenerator.Chart>` | alle Charts |
| `atlasWidth` | `int` | Atlasbreite in Texeln |
| `atlasHeight` | `int` | Atlashöhe in Texeln |
| `paddingTexels` | `int` | verwendeter Gutter |
| `utilization` | `double` | Summe der UV-Dreiecksflächen geteilt durch die Atlasfläche |
| `texelsPerUnit` | `double` | gemeinsame Texeldichte (Texel je Welteinheit, flächengemittelt je Chart) |
| `minTriangleDensity` | `double` | kleinste Dichte eines Dreiecks (Texel je Welteinheit) nach der Projektion |
| `maxTriangleDensity` | `double` | größte Dichte eines Dreiecks |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(float[] positions, int[] indices, float[] lightmapUv, int[] sourceVertex, List<LightmapUvGenerator.Chart> charts, int atlasWidth, int atlasHeight, int paddingTexels, double utilization, double texelsPerUnit, double minTriangleDensity, double maxTriangleDensity)` | – | `positions`<br>`indices`<br>`lightmapUv`<br>`sourceVertex`<br>`charts`<br>`atlasWidth`<br>`atlasHeight`<br>`paddingTexels`<br>`utilization`<br>`texelsPerUnit`<br>`minTriangleDensity`<br>`maxTriangleDensity` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float[] positions()` | – | – | – | – |
| `int[] indices()` | – | – | – | – |
| `float[] lightmapUv()` | – | – | – | – |
| `int[] sourceVertex()` | – | – | – | – |
| `List<LightmapUvGenerator.Chart> charts()` | – | – | – | – |
| `int atlasWidth()` | – | – | – | – |
| `int atlasHeight()` | – | – | – | – |
| `int paddingTexels()` | – | – | – | – |
| `double utilization()` | – | – | – | – |
| `double texelsPerUnit()` | – | – | – | – |
| `double minTriangleDensity()` | – | – | – | – |
| `double maxTriangleDensity()` | – | – | – | – |

## `LineIdAssigner`

```text
final class LineIdAssigner
```

Vergibt stabile, im Quelltext verankerte IDs für Dialogzeilen (`#5398`). Eine Dialogzeile ist eine Codezeile mit einem Zeichenkettenliteral außerhalb von Kommentaren und `@->{ … }<<`-Java-Blöcken. Die ID steht als eigene Kommentarzeile `# @id <ID>` unmittelbar darüber, mit gleicher Einrückung. Da der `VJavaFormatter` Kommentarzeilen unverändert lässt und ein verschobener Block die ID-Zeile mitführt, überleben IDs Formatierung und Verschieben. Die ID ist einmal vergeben und wird nie neu erzeugt; `assign(String)` ist idempotent. Ein Block umfasst die ID-Zeile, die Dialogzeile und deren Umbruchfortsetzungen (Zeilen mit größerer Einrückung). Mehrere Dialogzeilen ohne Leerzeile dazwischen sind getrennte Blöcke, sobald jede eine eigene ID-Zeile erhält.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ID_PREFIX` | `String` | `"# @id "` | Präfix der ID-Kommentarzeile. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String assign(String source)` | Fügt jeder Dialogzeile ohne unmittelbar darüber stehende ID-Zeile eine neue ID-Zeile hinzu. | `source`: Quelltext | Quelltext mit ergänzten ID-Zeilen; Zeilenumbrüche als `\n` | – |
| `static Map<String, String> idToContent(String source)` | Liefert je ID den normalisierten Inhalt ihres Blocks (alle Leerraumzeichen entfernt), damit Umbrüche und Einrückungen den Vergleich nicht verfälschen. | `source`: Quelltext | Abbildung ID → normalisierter Blockinhalt in Quelltextreihenfolge | – |

## `LinguistDefinition`

```text
final class LinguistDefinition
```

GitHub-Linguist-Sprachdefinition für vJava (`#5368`): Eintrag für `languages.yml` und `.gitattributes`-Zeile. GitHub erkennt eine neue Sprache erst, wenn der Eintrag in `github-linguist/linguist` übernommen wurde; die `language_id` vergibt dort das Skript `script/update-ids` und fehlt deshalb hier.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NAME` | `String` | `"vJava"` | Sprachname. |
| `COLOR` | `String` | `"#2558d9"` | Sprachfarbe in der GitHub-Statistik. |
| `EXTENSION` | `String` | `".vjava"` | Dateiendung. |
| `TM_SCOPE` | `String` | `"source.vjava"` | Scope der TextMate-Grammatik. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String languagesYaml()` | Eintrag für `lib/linguist/languages.yml`. | – | YAML | – |
| `static String gitattributesLine()` | Zeile für `.gitattributes` eines Repositorys. | – | Attributzeile | – |
| `static void write(Path dir)` | Schreibt `languages.yml` und `gitattributes` in ein Verzeichnis. | `dir`: Zielverzeichnis | – | `IOException`: bei Schreibfehlern |

## `LiveDirectorOverlay`

```text
class LiveDirectorOverlay extends Screen
```

In-engine Live Director overlay (`Z = 1000`, toggleable via `D`) for inspecting active stage sprites, interactively adjusting transform properties (`xpos`, `ypos`, `zoom`, `alpha`) and attributes, and atomically writing edits back into the originating `.vjava` source script.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"live_director"` | Canonical screen registry name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LiveDirectorOverlay(ScriptSession session)` | Creates a `LiveDirectorOverlay` bound to `session` without a `ScreenManager`. | `session`: active script session | – |
| `LiveDirectorOverlay(ScriptSession session, ScreenManager screenManager)` | Creates a `LiveDirectorOverlay` bound to `session` and optional `ScreenManager`. | `session`: active script session<br>`screenManager`: UI screen manager (nullable) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean toggle()` | Toggles visibility of the Live Director overlay and refreshes stage state when opened. | – | new visibility state (`true` if now visible) | – |
| `Screen setVisible(boolean visible)` | – | `visible` | – | – |
| `void onShow()` | – | – | – | – |
| `boolean triggerKeyBindings(int key, int mods)` | – | `key`<br>`mods` | – | – |
| `void refreshFromStage()` | Synchronizes sprite tabs, transform sliders, and attribute controls from `SceneController`. | – | – | – |
| `void selectSprite(String tag)` | Selects an active stage sprite by semantic tag and loads its transform and attributes into controls. | `tag`: active sprite tag | – | – |
| `boolean commitCurrentSpriteEdit(String tag)` | Writes the live sprite's current attributes and transform back into the active `.vjava` script file at the `VJavaAst.ShowStatement` associated with `tag`. | `tag`: semantic sprite tag on stage | `true` if the source file was located and atomically updated | – |
| `static boolean updateShowLineInScript(Path vjavaFile, int oneBasedLine, String tag, List<String> attributes, String positionExpr)` | Atomically updates a matching `show <tag>...` statement in `vjavaFile`, preserving exact leading indentation, trailing `with <transition>` clauses, and trailing comments while replacing attributes, `at <pos>`, and/or inline ATL properties. | `vjavaFile`: target `.vjava` script file path<br>`oneBasedLine`: 1-based hint line number (nearest matching `show <tag>` line is preferred)<br>`tag`: semantic sprite tag<br>`attributes`: replacement attribute list (may be empty or `null`)<br>`positionExpr`: replacement position expression or inline ATL properties (may be `null`) | `true` if a matching `show <tag>` statement was found and written atomically | – |
| `String getLastGeneratedSnippet()` | Returns the most recently generated `move ... xpos ... ypos ...` transform snippet. | – | last generated transform snippet (empty string if none yet) | – |
| `ScriptSession getSession()` | Returns the bound script session. | – | bound `ScriptSession` | – |
| `void setSession(ScriptSession session)` | Rebinds this overlay to an updated `ScriptSession` (e.g. after Live Reload). | `session`: new script session | – | – |
| `String getSelectedSpriteTag()` | Returns the currently selected stage sprite tag. | – | currently selected stage sprite tag, or `null` | – |
| `WindowBox getPanelBox()` | Returns the root inspector panel window box. | – | root `WindowBox` inspector panel | – |
| `Slider getXposSlider()` | Returns the `xpos` slider control. | – | `xpos` slider control | – |
| `Slider getYposSlider()` | Returns the `ypos` slider control. | – | `ypos` slider control | – |
| `Slider getZoomSlider()` | Returns the `zoom` slider control. | – | `zoom` slider control | – |
| `Slider getAlphaSlider()` | Returns the `alpha` slider control. | – | `alpha` slider control | – |
| `TextInput getAttributesInput()` | Returns the attributes text input field. | – | attributes text input field | – |
| `TextButton getApplyButton()` | Returns the Apply &amp; Write button. | – | `Apply & Write to .vjava` button | – |
| `TextButton getRefreshButton()` | Returns the stage refresh button. | – | stage refresh button | – |
| `TextWidget getStatusLabel()` | Returns the status feedback text widget. | – | status feedback text widget | – |
| `List<TextButton> getSpriteButtons()` | Returns an immutable view of active sprite selection buttons. | – | immutable view of active sprite selection buttons | – |

## `LocaleCollation`

```text
final class LocaleCollation
```

Sortierung alphabetischer Listen nach den Regeln der Sprache statt nach Codepoints (`#2796`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> sort(List<String> values, Locale locale)` | Sortiert mit dem `Collator` der Sprache. | `values`: Werte<br>`locale`: Sprache | neue sortierte Liste | – |

## `LocaleSmokeRunner`

```text
final class LocaleSmokeRunner
```

Sprach-Smoke-Test ohne Fenster (`#2693`): öffnet je Sprache alle eingebauten Screens und meldet fehlende Glyphen und nicht aufgelöste Schlüssel, in den Screens und in den Übersetzungen des Projekts. Die Sprache `pseudo` verlängert alle Texte. Ausnahmen aus Screens brechen den Lauf ab.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<LocaleSmokeRunner.Finding> run(Path projectDir, List<OpenTypeFontFile> fonts, List<String> locales)` | Läuft über alle Sprachen. | `projectDir`: Projekt<br>`fonts`: Schriften des Spiels in Fallback-Reihenfolge<br>`locales`: Namen der `translate`-Blöcke, dazu optional `pseudo` | Befunde ohne Doppelte; leer heißt bestanden | `IOException`: wenn das Projekt nicht lesbar ist |

## `LocaleSmokeRunner.Finding`

```text
static final record LocaleSmokeRunner.Finding
```

Ein Befund.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `locale` | `String` | Sprache |
| `where` | `String` | Screen oder Übersetzung |
| `problem` | `String` | `MissingGlyph U+....` oder `MissingKey ...` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Finding(String locale, String where, String problem)` | – | `locale`<br>`where`<br>`problem` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String locale()` | – | – | – | – |
| `String where()` | – | – | – | – |
| `String problem()` | – | – | – | – |

## `LocalizationAudit`

```text
final class LocalizationAudit
```

Vollständigkeits- und Platzhalter-Audit für Lokalisierungsdateien (`#3262`). Vergleicht alle gefundenen Zielsprachen in `VJavaAst.ProjectAst#translations()` gegen die Basis-Locale (Dialogzeilen, Menütexte, Eingabeaufforderungen und Basis-Übersetzungsblöcke) auf: • fehlende Übersetzungsschlüssel (`IssueKind#MISSING_KEY`), • verwaiste Einträge ohne Gegenstück in der Basis-Locale (`IssueKind#ORPHAN_KEY`), • fehlende/zusätzliche Format-Platzhalter (`IssueKind#PLACEHOLDER_MISSING`, `IssueKind#PLACEHOLDER_EXTRA`), • Typfehler in Format-Platzhaltern (`IssueKind#PLACEHOLDER_TYPE_MISMATCH`) sowie • ungültige ICU-MessageFormat-Ausdrücke (`IssueKind#ICU_ERROR`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LocalizationAudit.AuditReport audit(Path projectDir)` | Scannt und prüft ein Projektverzeichnis. | `projectDir`: Projektwurzel | Audit-Bericht | – |
| `static LocalizationAudit.AuditReport audit(VJavaAst.ProjectAst project)` | Prüft einen bereits gescannten Projekt-AST. | `project`: Projekt-AST | Audit-Bericht | – |
| `static int runCli(String[] args, PrintStream out, PrintStream err)` | CLI-Einstieg ohne `System#exit(int)`. | `args`: `<projectDir> [--json]`<br>`out`: Standardausgabe<br>`err`: Fehlerausgabe | Exit-Code (`0` bestanden, `1` Befunde, `2` falscher Aufruf) | – |
| `static void main(String[] args)` | Einstieg für Gradle-Task `auditLocalization`. | `args`: `<projectDir> [--json]` | – | – |

## `LocalizationAudit.AuditReport`

```text
static final record LocalizationAudit.AuditReport
```

Gesamtergebnis eines Lokalisierungs-Audits.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `baseLanguage` | `String` | Basis-Locale |
| `baseKeyCount` | `int` | Anzahl eindeutiger Schlüssel in der Basis-Locale |
| `languages` | `List<LocalizationAudit.LanguageSummary>` | Zusammenfassungen je Zielsprache |
| `findings` | `List<LocalizationAudit.Finding>` | alle Befunde |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AuditReport(String baseLanguage, int baseKeyCount, List<LocalizationAudit.LanguageSummary> languages, List<LocalizationAudit.Finding> findings)` | Kopiert Listen unveränderlich. | `baseLanguage`<br>`baseKeyCount`<br>`languages`<br>`findings` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int missingKeyCount()` | Anzahl fehlender Übersetzungsschlüssel über alle Zielsprachen. | – | Anzahl `IssueKind#MISSING_KEY` | – |
| `int orphanKeyCount()` | Anzahl verwaister Einträge über alle Zielsprachen. | – | Anzahl `IssueKind#ORPHAN_KEY` | – |
| `int placeholderErrorCount()` | Anzahl inkonsistenter oder fehlerhafter Platzhalter und ICU-Ausdrücke. | – | Anzahl Platzhalter-/ICU-Befunde | – |
| `boolean passed()` | Liefert `true`, wenn keine fehlenden Schlüssel und keine Platzhalter-/ICU-Fehler vorliegen. | – | `true` bei bestandenem Audit | – |
| `String toJson()` | Serialisiert den Bericht als JSON. | – | formatiertes JSON | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String baseLanguage()` | – | – | – | – |
| `int baseKeyCount()` | – | – | – | – |
| `List<LocalizationAudit.LanguageSummary> languages()` | – | – | – | – |
| `List<LocalizationAudit.Finding> findings()` | – | – | – | – |

## `LocalizationAudit.Finding`

```text
static final record LocalizationAudit.Finding
```

Einzelner Audit-Befund.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `LocalizationAudit.IssueKind` | Befundart |
| `language` | `String` | Zielsprache |
| `key` | `String` | betroffener Schlüssel bzw. Quelltext |
| `sourceFile` | `String` | Quelldatei (leer falls projektweit) |
| `lineNumber` | `int` | 1-basierte Zeilennummer (`<= 0` falls unbekannt) |
| `message` | `String` | menschenlesbare Beschreibung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Finding(LocalizationAudit.IssueKind kind, String language, String key, String sourceFile, int lineNumber, String message)` | Prüft Pflichtfelder und normalisiert Texte. | `kind`<br>`language`<br>`key`<br>`sourceFile`<br>`lineNumber`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `LocalizationAudit.IssueKind kind()` | – | – | – | – |
| `String language()` | – | – | – | – |
| `String key()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `LocalizationAudit.IssueKind`

```text
static final enum LocalizationAudit.IssueKind
```

Art eines Audit-Befunds.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MISSING_KEY` | Schlüssel aus der Basis-Locale fehlt oder ist leer. |
| `ORPHAN_KEY` | Eintrag in der Zielsprache existiert nicht in der Basis-Locale. |
| `PLACEHOLDER_MISSING` | Platzhalter aus der Quelle fehlt in der Übersetzung. |
| `PLACEHOLDER_EXTRA` | Übersetzung enthält einen zusätzlichen Platzhalter ohne Quelle. |
| `PLACEHOLDER_TYPE_MISMATCH` | Format- oder ICU-Typ eines Platzhalters weicht von der Quelle ab. |
| `ICU_ERROR` | Ungültige ICU-Syntax in der Übersetzung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LocalizationAudit.IssueKind[] values()` | – | – | – | – |
| `static LocalizationAudit.IssueKind valueOf(String name)` | – | `name` | – | – |

## `LocalizationAudit.LanguageSummary`

```text
static final record LocalizationAudit.LanguageSummary
```

Zusammenfassung für eine einzelne Zielsprache.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `language` | `String` | Sprachkennung |
| `baseKeys` | `int` | Anzahl der Basisschlüssel |
| `targetKeys` | `int` | Anzahl der übersetzten Schlüssel |
| `missingKeys` | `int` | Anzahl fehlender Schlüssel |
| `orphanKeys` | `int` | Anzahl verwaister Einträge |
| `placeholderErrors` | `int` | Anzahl Platzhalter-/ICU-Fehler |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LanguageSummary(String language, int baseKeys, int targetKeys, int missingKeys, int orphanKeys, int placeholderErrors)` | – | `language`<br>`baseKeys`<br>`targetKeys`<br>`missingKeys`<br>`orphanKeys`<br>`placeholderErrors` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String language()` | – | – | – | – |
| `int baseKeys()` | – | – | – | – |
| `int targetKeys()` | – | – | – | – |
| `int missingKeys()` | – | – | – | – |
| `int orphanKeys()` | – | – | – | – |
| `int placeholderErrors()` | – | – | – | – |

## `LocalizationTextChecks`

```text
final class LocalizationTextChecks
```

Textprüfungen des Linters für Lokalisierung: geschützte Token (`#2678`), Zeilenumbrüche und Randleerzeichen (`#2677`), BiDi-Isolate (`#2676`), gemischte Schriftsysteme (`#2711`) und zusammengesetzte Sätze (`#2675`).

## `LocalizationToolingServices`

```text
final class LocalizationToolingServices
```

Chapter 9 localization QA tooling: pseudo-localization stress generator, per-chapter translator worklist splitting, missing source word counts, real-time &gt;130% length warnings, LQA note extraction, unclosed inline tag / escape / hardcoded UI string validators, translated full-text search, localized marketing screenshot path layout, and DE/EN demo audit verification (`#0703`, `#0706`, `#0713`, `#0716`, `#0721`, `#0722`, `#0731`, `#0736`, `#0746`, `#0752`, `#0753`, `#0757`, `#0761`, `#0765`).

## `LocalizationToolingServices.PseudoLocalizationGenerator`

```text
static final class LocalizationToolingServices.PseudoLocalizationGenerator
```

Generates pseudo-localized strings `[!! ... !!]` with accented Latin characters and ~40% length expansion while keeping `[var]` and formatting tags intact (`#0703`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PseudoLocalizationGenerator()` | Creates a `PseudoLocalizationGenerator`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String pseudoLocalize(String sourceText)` | Converts source text into expanded accented pseudo-localization preserving `[var]` and inline rich tags verbatim (`#0703`). | `sourceText`: source English/German string | accented +40% padded pseudo-localized string | – |

## `LocalizationToolingServices.TranslationStaticValidator`

```text
static final class LocalizationToolingServices.TranslationStaticValidator
```

Static translation syntax/tag validation, bilingual translated search, screenshot export paths, and DE/EN demo completeness verification (`#0706`, `#0713`, `#0721`, `#0746`, `#0752`, `#0753`, `#0757`, `#0761`, `#0765`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TranslationStaticValidator()` | Creates a `TranslationStaticValidator`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<LocalizationToolingServices.TranslationStaticValidator.ValidationIssue> validateTranslationLines(List<String> translationLines)` | Checks text entries or `tl/` script lines for unclosed inline tags and broken escape or quote syntax (`#0713`, `#0753`, `#0761`). | `translationLines`: ordered script lines from a `tl/<lang>/*.vjava` file | list of `ValidationIssue`s with 1-based line numbers | – |
| `static List<LocalizationToolingServices.TranslationStaticValidator.ValidationIssue> warnHardcodedUiStrings(List<String> uiSourceLines)` | Flags potential hardcoded UI string literals outside localization tables (`#0706`). | `uiSourceLines`: Java/script UI lines | list of warnings with line numbers | – |
| `static List<LocalizationToolingServices.TranslationStaticValidator.BilingualSearchHit> searchTranslatedEntries(String language, Map<String, String> labelById, List<TranslationEntry> entries, String query)` | Searches translated entries matching `query` and returns bilingual hits showing source label and source text (`#0757`). | `language`: target language<br>`labelById`: map of entryId to enclosing label name<br>`entries`: target language translation entries<br>`query`: search term | matching `BilingualSearchHit`s | – |
| `static Path resolveLocalizedScreenshotPath(Path distRoot, String language, String sceneName)` | Builds per-language marketing screenshot output path `dist/screenshots/<lang>/<scene>.png` (`#0752`). | `distRoot`: distribution root directory<br>`language`: language directory segment<br>`sceneName`: normalized screenshot scene name | resolved screenshot target path | – |
| `static List<String> verifyMultiLanguageCompleteness(LocalizationManager localization, List<String> requiredKeys, List<String> languages)` | Audits bilingual DE/EN completeness across registered keys using `LocalizationManager` (`#0721`, `#0746`, `#0765`). | `localization`: populated `LocalizationManager`<br>`requiredKeys`: UI &amp; dialogue keys that must resolve to non-blank strings in both DE &amp; EN<br>`languages`: languages to verify (e.g. `List.of("deutsch", "english")`) | list of missing `lang:key` errors (empty if 100% localized) | – |

## `LocalizationToolingServices.TranslationStaticValidator.BilingualSearchHit`

```text
static final record LocalizationToolingServices.TranslationStaticValidator.BilingualSearchHit
```

Bilingual search match linking translated text back to source label (`#0757`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `language` | `String` | language identifier |
| `labelName` | `String` | originating label name |
| `entryId` | `String` | entry ID |
| `translatedText` | `String` | matched target text |
| `sourceText` | `String` | corresponding source text |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BilingualSearchHit(String language, String labelName, String entryId, String translatedText, String sourceText)` | – | `language`<br>`labelName`<br>`entryId`<br>`translatedText`<br>`sourceText` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String language()` | – | – | – | – |
| `String labelName()` | – | – | – | – |
| `String entryId()` | – | – | – | – |
| `String translatedText()` | – | – | – | – |
| `String sourceText()` | – | – | – | – |

## `LocalizationToolingServices.TranslationStaticValidator.ValidationIssue`

```text
static final record LocalizationToolingServices.TranslationStaticValidator.ValidationIssue
```

Issue reported by translation linter (`#0706`, `#0713`, `#0753`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `lineNumber` | `int` | 1-based line number |
| `code` | `String` | issue code |
| `message` | `String` | human-readable diagnostic |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ValidationIssue(int lineNumber, String code, String message)` | – | `lineNumber`<br>`code`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int lineNumber()` | – | – | – | – |
| `String code()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `LocalizationToolingServices.TranslatorWorklistAndStatsService`

```text
static final class LocalizationToolingServices.TranslatorWorklistAndStatsService
```

Translator worklist splitting per chapter, missing word count estimation (Dialogue vs UI), live &gt;130% length ratio traffic-light warning, and `## LQA Note:` extraction (`#0716`, `#0722`, `#0731`, `#0736`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TranslatorWorklistAndStatsService()` | Creates a `TranslatorWorklistAndStatsService`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Map<String, List<LocalizationAdvancedServices.TranslationKeyAndMacroServices.ExtractedSourceEntry>> buildUntranslatedWorklistByChapter(List<LocalizationAdvancedServices.TranslationKeyAndMacroServices.ExtractedSourceEntry> entries, Set<String> existingTargets)` | Groups untranslated entries cleanly by chapter without introducing duplicate entry IDs (`#0716`). | `entries`: extracted project entries<br>`existingTargets`: already translated entry IDs | map of chapter/label name to deduplicated untranslated entries | – |
| `static LocalizationToolingServices.TranslatorWorklistAndStatsService.MissingWordStats computeMissingWordStats(List<TranslationEntry> allEntries, Map<String, String> translatedById)` | Sums missing words separated by Dialogue vs UI context (`#0736`). | `allEntries`: ordered entries in project<br>`translatedById`: completed translations keyed by entry ID | `MissingWordStats` | – |
| `static String evaluateLengthTrafficLight(String originalText, String translatedText)` | Evaluates live translation expansion traffic light: warns above 130% original length (`#0731`). | `originalText`: source text<br>`translatedText`: candidate translation | `"WARN_OVER_130_PERCENT"` or `"OK"` | – |
| `static List<String> extractLqaNotes(String scriptText)` | Extracts special `## LQA Note: ...` comments for translators while ignoring standard `//` developer comments (`#0722`). | `scriptText`: raw `.vjava` script content | list of extracted LQA note strings | – |

## `LocalizationToolingServices.TranslatorWorklistAndStatsService.MissingWordStats`

```text
static final record LocalizationToolingServices.TranslatorWorklistAndStatsService.MissingWordStats
```

Missing word summary split cleanly between dialogue and UI strings (`#0736`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `missingDialogueWords` | `int` | missing dialogue source word count |
| `missingUiWords` | `int` | missing UI source word count |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MissingWordStats(int missingDialogueWords, int missingUiWords)` | – | `missingDialogueWords`<br>`missingUiWords` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int totalMissingWords()` | Returns total missing words across dialogue and UI. | – | total missing word count | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int missingDialogueWords()` | – | – | – | – |
| `int missingUiWords()` | – | – | – | – |

## `LocalizationWorkspace`

```text
final class LocalizationWorkspace
```

Arbeitsstand der Übersetzungs-Ansicht im Studio (`#2747`): Zeilen, Vorschläge, Glossar, Lektor-Hinweise und Speichern nach `tl/`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `COMMENTS_FILE` | `String` | `"lqa-comments.json"` | Datei mit den Hinweisen externer Lektoren (`#2763`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LocalizationWorkspace open(Path root, String language)` | Öffnet ein Projekt für eine Zielsprache. | `root`: Projektordner<br>`language`: Name des `translate`-Blocks | Arbeitsstand | `IOException`: bei Lesefehlern |
| `String language()` | Zielsprache. | – | Name des `translate`-Blocks | – |
| `List<LocalizationWorkspace.Row> rows()` | Alle Zeilen. | – | Zeilen in Skriptreihenfolge | – |
| `int nextOpen(int from, int step)` | Nächste oder vorige Zeile ohne Übersetzung (`#2798`), am Ende von vorn. | `from`: Ausgangszeile<br>`step`: `1` oder `-1` | Index; `from`, wenn nichts offen ist | – |
| `void edit(int index, String text)` | Setzt die Übersetzung als Entwurf. | `index`: Zeile<br>`text`: Übersetzung | – | – |
| `List<TranslationFuzzyIndex.Suggestion> suggestions(int index)` | Die drei besten Vorschläge aus den übrigen übersetzten Zeilen (`#2699`). | `index`: Zeile | Vorschläge, bester zuerst | – |
| `Map<String, String> terms(int index, String sourceLanguage, String targetLanguage)` | Glossarbegriffe der Zeile. | `index`: Zeile<br>`sourceLanguage`: Sprachcode der Quelle<br>`targetLanguage`: Sprachcode der Übersetzung | Quellbegriff auf Zielbegriff | – |
| `static Map<String, String> variables(String text)` | Variablen der ICU-Blöcke eines Texts und ihre Art (`#2751`). | `text`: Text | Name auf `plural`, `selectordinal` oder `select` | – |
| `void loadComments()` | Liest `{@value #COMMENTS_FILE}` neu; jeder Hinweis erscheint als Marke an seiner Zeile. | – | – | `IOException`: bei unlesbarer Datei |
| `void importComments(String json)` | Übernimmt eine von einem Lektor heruntergeladene Datei in das Projekt. | `json`: Liste aus `{"id": …, "comment": …}` | – | `IOException`: bei ungültigem Inhalt |
| `int save()` | Schreibt Entwürfe nach `tl/`: vorhandene `new`-Zeilen werden ersetzt, neue Einträge stehen in `tl/<sprache>/studio.vjava`. | – | Zahl der geschriebenen Zeilen | `IOException`: bei Lese- oder Schreibfehlern |

## `LocalizationWorkspace.Row`

```text
static final class LocalizationWorkspace.Row
```

Eine Zeile des Spiels.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String id()` | Zeilen-ID. | – | ID wie im Sprecher-Drehbuch | – |
| `String speaker()` | Sprecher. | – | Anzeigename | – |
| `String source()` | Quelltext. | – | Text mit Tags | – |
| `String target()` | Übersetzung. | – | Text, leer wenn offen | – |
| `LocalizationWorkspace.Status status()` | Stand. | – | Stand | – |
| `List<String> comments()` | Offene Hinweise von Lektoren. | – | Hinweise | – |

## `LocalizationWorkspace.Status`

```text
static final enum LocalizationWorkspace.Status
```

Bearbeitungsstand einer Zeile.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OPEN` | Noch ohne Übersetzung. |
| `DRAFT` | Übernommen oder geändert, noch zu prüfen. |
| `DONE` | Aus den Projektdateien. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LocalizationWorkspace.Status[] values()` | – | – | – | – |
| `static LocalizationWorkspace.Status valueOf(String name)` | – | `name` | – | – |

## `LocCiNotifier`

```text
final class LocCiNotifier
```

Meldet nach einem CI-Lauf neue unübersetzte Wörter je Sprache an einen Discord-kompatiblen Webhook (`#2768`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `WEBHOOK_VARIABLE` | `String` | `"LOC_WEBHOOK_URL"` | Umgebungsvariable mit der Webhook-Adresse; sie steht nie in Projektdateien oder Meldungen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<LocCiNotifier.Delta> deltas(VJavaAst.ProjectAst before, VJavaAst.ProjectAst after, List<String> languages)` | Vergleicht zwei Stände. | `before`: alter Stand<br>`after`: neuer Stand<br>`languages`: Sprachen | je Sprache die neuen unübersetzten Wörter | – |
| `static String toJson(List<LocCiNotifier.Delta> deltas)` | Webhook-Nachricht mit einem Embed und je Sprache einem Feld. | `deltas`: Stände | JSON | – |
| `static boolean send(URI webhook, List<LocCiNotifier.Delta> deltas)` | Sendet die Meldung, wenn es neue unübersetzte Wörter gibt. | `webhook`: Adresse<br>`deltas`: Stände | `true`, wenn gesendet wurde | `IOException`: bei Netzfehlern oder Ablehnung; die Meldung nennt die Adresse nicht |
| `static void main(String[] args)` | `<projekt> <alte-revision> <sprache>...`; die Adresse kommt aus `{@value #WEBHOOK_VARIABLE}`. | `args`: Argumente | – | `IOException`: bei Fehlern |

## `LocCiNotifier.Delta`

```text
static final record LocCiNotifier.Delta
```

Stand einer Sprache.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `language` | `String` | Sprache |
| `newWords` | `int` | Quellwörter neuer oder geänderter Zeilen ohne Übersetzung |
| `coverage` | `double` | übersetzter Anteil aller Quellwörter im neuen Stand, 0 bis 1 |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Delta(String language, int newWords, double coverage)` | – | `language`<br>`newWords`<br>`coverage` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String language()` | – | – | – | – |
| `int newWords()` | – | – | – | – |
| `double coverage()` | – | – | – | – |

## `LocDeltaPackager`

```text
final class LocDeltaPackager
```

Delta-Paket für Übersetzungsagenturen (`#2731`): nur die seit einem Stand neuen oder geänderten Zeilen, mit Fuzzy-Vorschlägen aus dem alten Stand und den zugehörigen Aufnahmen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<LocDeltaPackager.Entry> delta(VJavaAst.ProjectAst before, VJavaAst.ProjectAst after, String language)` | Zeilen, die es im alten Stand nicht gab (neu oder geändert). | `before`: alter Stand<br>`after`: neuer Stand<br>`language`: Name des `translate`-Blocks für die Vorschläge | Zeilen in Skriptreihenfolge | – |
| `static String toJson(List<LocDeltaPackager.Entry> entries)` | Paket als JSON. | `entries`: Zeilen | JSON | – |
| `static VJavaAst.ProjectAst scanRevision(Path projectDir, String revision, Path target)` | Liest den Projektstand eines Git-Tags oder Commits. | `projectDir`: Projektordner in einem Git-Arbeitsbaum<br>`revision`: Tag oder Commit<br>`target`: leerer Ordner, in den die Skripte geschrieben werden | Projekt-AST des Stands | `IOException`: wenn git scheitert |
| `static void main(String[] args)` | `<projekt> <tag> <sprache> <ausgabe.json>`. | `args`: Argumente | – | `IOException`: bei Lese-, Schreib- oder git-Fehlern |

## `LocDeltaPackager.Entry`

```text
static final record LocDeltaPackager.Entry
```

Eine zu übersetzende Zeile.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | stabile Zeilen-ID wie im Sprecher-Drehbuch |
| `speaker` | `String` | Sprecher |
| `source` | `String` | Quelltext |
| `suggestions` | `List<TranslationFuzzyIndex.Suggestion>` | ähnliche alte Quellzeilen samt Übersetzung, beste zuerst |
| `audio` | `List<String>` | Aufnahmen der Zeile |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(String id, String speaker, String source, List<TranslationFuzzyIndex.Suggestion> suggestions, List<String> audio)` | – | `id`<br>`speaker`<br>`source`<br>`suggestions`<br>`audio` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String speaker()` | – | – | – | – |
| `String source()` | – | – | – | – |
| `List<TranslationFuzzyIndex.Suggestion> suggestions()` | – | – | – | – |
| `List<String> audio()` | – | – | – | – |

## `LocReviewWorkspace`

```text
final class LocReviewWorkspace extends Screen
```

Übersetzungs-Ansicht im Studio (`#2747`), im Studio-Modus mit Shift+F4: Zeilenliste, Quelle und Ziel nebeneinander, Vorschau der Dialogbox, Vorschläge und Glossar (`#2699`), Steuerzeichen (`#2749`), ICU-Proben (`#2751`), Lesezeit (`#2776`) und Satzbild (`#2718`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"loc_review"` | Screen-Name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LocReviewWorkspace(ScriptSession session, ScreenManager screens)` | Erzeugt die Ansicht; das Projekt wird beim ersten Öffnen gelesen. | `session`: laufende Sitzung<br>`screens`: Screen-Stapel | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onShow()` | – | – | – | – |
| `void open(String targetLanguage)` | Öffnet eine Zielsprache und springt zur ersten offenen Zeile. | `targetLanguage`: Name des `translate`-Blocks | – | – |
| `void select(int index)` | Wählt eine Zeile; die Liste rückt sie in die Mitte. | `index`: Zeile, wird begrenzt | – | – |
| `void apply(int index)` | Übernimmt einen Vorschlag als Entwurf. | `index`: Nummer des Vorschlags | – | – |

## `LocSnapshotSuite`

```text
final class LocSnapshotSuite
```

Text-Schnappschüsse der Übersetzungen (`#2710`): Umbruch bei fester Breite und ICU-Ausgaben für Beispielwerte. Ändert sich eine Regel, zeigt `diff` die betroffenen Zeilen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> snapshot(VJavaAst.ProjectAst project, int columns)` | Hält Umbruch und ICU-Ausgaben eines Projekts fest. | `project`: Projekt<br>`columns`: Zeilenbreite in Zeichen | eine Zeile je Übersetzung und Beispielwert | – |
| `static List<String> diff(List<String> expected, List<String> actual)` | Vergleicht zwei Schnappschüsse. | `expected`: gespeicherter Schnappschuss<br>`actual`: aktueller Schnappschuss | `-` entfallene und `+` neue Zeilen, leer bei Gleichstand | – |

## `LoreCrossReferenceIndex`

```text
final class LoreCrossReferenceIndex
```

Bidirektionale Querverweise zwischen Lore-Dokumenten (Story-Bible, Charakter-Steckbriefe, `@codex`-Einträge) und Skript-Quellen (`#1340`). Erwähnungen sind ganze Wörter; eine Umbenennung im Skript liefert sofort die Lore-Stellen, die noch den alten Namen tragen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LoreCrossReferenceIndex()` | Erzeugt einen leeren Index. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void putLoreDocument(String docId, String markdown)` | Legt ein Lore-Dokument an oder ersetzt es. | `docId`: Dokument-Kennung<br>`markdown`: Inhalt | – | – |
| `void putScript(String scriptId, String source)` | Legt ein Skript an oder ersetzt es. | `scriptId`: Skript-Kennung<br>`source`: Quelltext | – | – |
| `List<String> referencingDocuments(String name)` | Liefert die Dokument-Kennungen (Lore und Skripte), in denen `name` als ganzes Wort vorkommt. | `name`: Name, z. B. einer Fraktion | Kennungen in Einfügereihenfolge, Lore vor Skripten | – |
| `List<LoreCrossReferenceIndex.StaleReference> renameInScripts(String oldName, String newName)` | Benennt einen Namen in allen Skripten um und liefert die Lore-Verweise, die nun veraltet sind. | `oldName`: bisheriger Name<br>`newName`: neuer Name | veraltete Lore-Stellen, zeilenweise in Dokumentreihenfolge | – |

## `LoreCrossReferenceIndex.StaleReference`

```text
static final record LoreCrossReferenceIndex.StaleReference
```

Ein veralteter Lore-Verweis nach einer Umbenennung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `docId` | `String` | Dokument-Kennung (z. B. `bible/fraktionen.md`) |
| `line` | `int` | 1-basierte Zeilennummer |
| `text` | `String` | Zeileninhalt |
| `oldName` | `String` | nicht mehr gültiger Name |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StaleReference(String docId, int line, String text, String oldName)` | – | `docId`<br>`line`<br>`text`<br>`oldName` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String docId()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `String text()` | – | – | – | – |
| `String oldName()` | – | – | – | – |

## `LqaAuditRunner`

```text
final class LqaAuditRunner
```

LQA-Audit nach MQM/DQF mit gewichtetem Release-Score (`#2650`). Automatische Checks und ihre MQM-Kategorie: Tag-/Platzhalter-Mismatch (Design, major), Längenüberschreitung (Design, minor), Glossar-Verstoß über `GlossaryVerifier` (Terminology, major), ungeprüftes Fuzzy (Accuracy, major), leere Übersetzung (Accuracy, critical), doppelte Leerzeichen/Wörter (Fluency, minor). Score = 100 − 100 · Σ(Schweregrad · Kategoriegewicht) / Quellwörter, mindestens 0. Projekt-Konfiguration `{@value #CONFIG_FILE}` (alle Felder optional): `threshold` (98.0), `maxLengthRatio` (1.3), `glossary` (TBX-Pfad im Projekt), `language` (Glossarsprache), `weights` (Kategorie → Faktor). Fuzzy-Status kommt aus `#, fuzzy`-Einträgen der `.po`-Dateien des Projekts. `backTranslations` nennt eine JSON-Datei `{"Übersetzung": "Rückübersetzung"}`; Abweichungen bei Zahlen, Einheiten und Verneinungen sind kritisch (`#2684`). `StandaloneBuilder` bricht einen Release-Build unter der Schwelle ab, sobald die Datei existiert.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CONFIG_FILE` | `String` | `"lqa.json"` | Konfigurationsdatei im Projektverzeichnis. |
| `DEFAULT_THRESHOLD` | `double` | `98.0` | Standard-Schwelle für Releases. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LqaAuditRunner(double threshold, double maxLengthRatio, GlossaryVerifier glossary, Map<LqaAuditRunner.Category, Double> weights)` | Erzeugt einen Runner. | `threshold`: Mindestpunktzahl<br>`maxLengthRatio`: maximales Längenverhältnis Ziel/Quelle<br>`glossary`: Glossarprüfung oder `null`<br>`weights`: Faktor je Kategorie (fehlende = 1) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `LqaAuditRunner.Report audit(List<LqaAuditRunner.Segment> segments)` | Prüft Segmente. | `segments`: Übersetzungen | Bericht | – |
| `static LqaAuditRunner.Report auditProject(Path projectDir)` | Prüft die Übersetzungsblöcke eines Projekts mit dessen `{@value #CONFIG_FILE}`. | `projectDir`: Projektwurzel | Bericht | `IOException`: bei unlesbarer oder ungültiger Konfiguration |
| `static LqaAuditRunner.Report enforceReleaseGate(Path projectDir, Path reportDir)` | Release-Gate: schreibt `lqa-report.json` und `lqa-report.html` und bricht unter der Schwelle ab. | `projectDir`: Projektwurzel<br>`reportDir`: Zielverzeichnis der Berichte | Bericht | `IOException`: bei Lese- oder Schreibfehlern<br>`IllegalStateException`: wenn der Score unter der Schwelle liegt |

## `LqaAuditRunner.Category`

```text
static final enum LqaAuditRunner.Category
```

MQM-Kategorie.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ACCURACY` | Inhaltliche Treue. |
| `FLUENCY` | Sprachfluss. |
| `TERMINOLOGY` | Fachbegriffe. |
| `DESIGN` | Markup und Layout. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LqaAuditRunner.Category[] values()` | – | – | – | – |
| `static LqaAuditRunner.Category valueOf(String name)` | – | `name` | – | – |

## `LqaAuditRunner.Issue`

```text
static final record LqaAuditRunner.Issue
```

Ein Befund.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `segment` | `String` | Fundstelle |
| `category` | `LqaAuditRunner.Category` | MQM-Kategorie |
| `severity` | `LqaAuditRunner.Severity` | Schweregrad |
| `check` | `String` | Kennung des Checks |
| `message` | `String` | Beschreibung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Issue(String segment, LqaAuditRunner.Category category, LqaAuditRunner.Severity severity, String check, String message)` | – | `segment`<br>`category`<br>`severity`<br>`check`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String segment()` | – | – | – | – |
| `LqaAuditRunner.Category category()` | – | – | – | – |
| `LqaAuditRunner.Severity severity()` | – | – | – | – |
| `String check()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `LqaAuditRunner.Report`

```text
static final record LqaAuditRunner.Report
```

Ergebnis eines Audits.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `score` | `double` | Release-Score 0..100 |
| `threshold` | `double` | geforderte Mindestpunktzahl |
| `words` | `int` | Quellwörter |
| `penalties` | `Map<LqaAuditRunner.Category, Double>` | gewichtete Strafpunkte je Kategorie |
| `issues` | `List<LqaAuditRunner.Issue>` | Befunde |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(double score, double threshold, int words, Map<LqaAuditRunner.Category, Double> penalties, List<LqaAuditRunner.Issue> issues)` | – | `score`<br>`threshold`<br>`words`<br>`penalties`<br>`issues` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean passed()` | Prüft die Schwelle. | – | `true`, wenn der Score die Schwelle erreicht | – |
| `String toJson()` | Serialisiert den Bericht maschinenlesbar. | – | Bericht als JSON | – |
| `String toHtml()` | Erzeugt den lesbaren Bericht; alle Texte sind maskiert. | – | eigenständiger HTML-Bericht | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double score()` | – | – | – | – |
| `double threshold()` | – | – | – | – |
| `int words()` | – | – | – | – |
| `Map<LqaAuditRunner.Category, Double> penalties()` | – | – | – | – |
| `List<LqaAuditRunner.Issue> issues()` | – | – | – | – |

## `LqaAuditRunner.Segment`

```text
static final record LqaAuditRunner.Segment
```

Eine zu prüfende Übersetzung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Fundstelle |
| `source` | `String` | Quelltext |
| `target` | `String` | Übersetzung |
| `fuzzyUnreviewed` | `boolean` | Fuzzy-Treffer ohne Prüfung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Segment(String id, String source, String target, boolean fuzzyUnreviewed)` | – | `id`<br>`source`<br>`target`<br>`fuzzyUnreviewed` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String source()` | – | – | – | – |
| `String target()` | – | – | – | – |
| `boolean fuzzyUnreviewed()` | – | – | – | – |

## `LqaAuditRunner.Severity`

```text
static final enum LqaAuditRunner.Severity
```

MQM-Schweregrad.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MINOR` | Geringfügig. |
| `MAJOR` | Erheblich. |
| `CRITICAL` | Kritisch. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LqaAuditRunner.Severity[] values()` | – | – | – | – |
| `static LqaAuditRunner.Severity valueOf(String name)` | – | `name` | – | – |

## `MacNotarizationPipeline`

```text
final class MacNotarizationPipeline
```

Codesign-, Notarisierungs- und Staple-Pipeline für macOS-`.app`-Bundles (`#2831`). Reihenfolge von innen nach außen: `.dylib`/`.jnilib`-Einträge in JARs (LWJGL-Natives) signieren und zurückschreiben, lose Mach-O-Dateien und eingebettete Bundles signieren, zuletzt das `.app` selbst (Hardened Runtime + JVM-Entitlements), verifizieren, per `notarytool submit --wait` einreichen, Ticket stapeln und mit `spctl --assess` prüfen. Zugangsdaten liegen ausschließlich im Schlüsselbund (`notarytool store-credentials`); übergeben wird nur der Profilname. Aufruf: `./gradlew notarizeMac` mit `{@value #IDENTITY_ENV}` und `{@value #PROFILE_ENV}`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `IDENTITY_ENV` | `String` | `"KAGAYAKI_SIGN_IDENTITY"` | Umgebungsvariable mit der „Developer ID Application“-Identität. |
| `PROFILE_ENV` | `String` | `"KAGAYAKI_NOTARY_PROFILE"` | Umgebungsvariable mit dem `notarytool`-Schlüsselbundprofil. |
| `ENTITLEMENTS` | `String` | `"<?xml version="1.0" encoding="UTF-8"?> <!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd"> <plist version="1.0"> <dict> <key>com.apple.security.cs.allow-jit</key><true/> <key>com.apple.security.cs.allow-unsigned-executable-memory</key><true/> <key>com.apple.security.cs.disable-library-validation</key><true/> </dict> </plist> "` | Entitlements, die eine JVM unter Hardened Runtime benötigt. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MacNotarizationPipeline(MacNotarizationPipeline.CommandRunner runner, String identity)` | Erzeugt die Pipeline. | `runner`: Kommando-Ausführung, z. B. `processRunner()`<br>`identity`: Signier-Identität; `"-"` signiert ad hoc (nur für Tests, nicht notarisierbar) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MacNotarizationPipeline.CommandRunner processRunner()` | Liefert die Standard-Ausführung über `ProcessBuilder` (Zeitlimit 60 Minuten). | – | Runner | – |
| `void sign(Path app)` | Signiert das Bundle rekursiv und verifiziert die Signatur. | `app`: `.app`-Verzeichnis | – | `IOException`: wenn ein Schritt fehlschlägt |
| `String notarize(Path app, String keychainProfile)` | Reicht das signierte Bundle zur Notarisierung ein, stapelt das Ticket und prüft es mit Gatekeeper. | `app`: signiertes `.app`<br>`keychainProfile`: Profilname aus `notarytool store-credentials` | Ausgabe von `spctl` | `IOException`: wenn Apple die Einreichung nicht akzeptiert oder ein Schritt fehlschlägt |
| `static void main(String[] args)` | Kommandozeile: `<App.app>`; Identität und Profil aus der Umgebung. | `args`: Pfad zum Bundle | – | `IOException`: wenn ein Schritt fehlschlägt |

## `MacNotarizationPipeline.CommandRunner`

```text
static interface MacNotarizationPipeline.CommandRunner
```

Führt externe Kommandos aus.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `MacNotarizationPipeline.Result run(List<String> command)` | Führt ein Kommando aus. | `command`: Programm und Argumente | Ergebnis | `IOException`: wenn das Programm nicht startet oder nicht rechtzeitig endet |

## `MacNotarizationPipeline.Result`

```text
static final record MacNotarizationPipeline.Result
```

Ergebnis eines Kommandos.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `exitCode` | `int` | Exit-Code |
| `output` | `String` | Ausgabe (stdout und stderr) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(int exitCode, String output)` | – | `exitCode`<br>`output` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int exitCode()` | – | – | – | – |
| `String output()` | – | – | – | – |

## `MaterialPreviewModel`

```text
final class MaterialPreviewModel
```

Headless-Kern der Material-Vorschau (`#4639`) ohne GL-Kontext. Entscheidet bei jeder Änderung eines `ShaderGraphDocument`, ob nur Konstantenwerte geändert wurden (dann genügt ein Uniform-Update, kein neues Programm) oder die Struktur (Knoten, Typen, Verbindungen) sich geändert hat (dann wird neu übersetzt). Erzeugt den Fragment-Quelltext des Graphen. Unterstützte Knotenarten: `uv` (FLOAT2, Varying), `constant` (FLOAT1 oder FLOAT4, als Uniform), `scale` (FLOAT4 × FLOAT1), `mix` (FLOAT4, FLOAT4, FLOAT1) und `output` (FLOAT4). Texturen und Sampler gehören nicht zur Vorschau; andere Knotenarten werden mit einer Fehlermeldung abgewiesen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MaterialPreviewModel()` | Startzustand: Kugel, Studioumgebung, noch kein Graph übersetzt. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `MaterialPreviewModel.Shape shape()` | Liefert die Vorschauform. | – | Form | – |
| `void setShape(MaterialPreviewModel.Shape shape)` | Wählt die Vorschauform. | `shape`: Form | – | – |
| `MaterialPreviewModel.Environment environment()` | Liefert die gewählte Umgebung. | – | Umgebung | – |
| `void setEnvironment(MaterialPreviewModel.Environment environment)` | Wählt die Umgebung. | `environment`: Umgebung | – | – |
| `MaterialPreviewModel.Update update(ShaderGraphDocument doc)` | Prüft den Graphen gegen den zuletzt übersetzten Stand. | `doc`: aktueller Graph | `Update#RECOMPILED` bei Strukturänderung oder erster Übersetzung, sonst `Update#UNIFORMS_ONLY` | `IllegalArgumentException`: wenn der Graph nicht in der Vorschau darstellbar ist |
| `int recompileCount()` | Anzahl der Übersetzungen seit Erstellung. | – | Zähler | – |
| `int uniformUpdateCount()` | Anzahl der reinen Wertaktualisierungen seit Erstellung. | – | Zähler | – |
| `Map<String, float[]> uniformValues(ShaderGraphDocument doc)` | Liefert die Uniform-Werte des Graphen (je konstantem Knoten `u_<id>`) und die Umgebungstönung `u_env`. | `doc`: Graph | Uniform-Name auf Werte, in Knotenreihenfolge | – |
| `static String fragmentSource(ShaderGraphDocument doc)` | Erzeugt den Fragment-Quelltext des Graphen. | `doc`: Graph mit genau einem Ausgangsknoten `output` | GLSL-330-Fragment-Quelltext | `IllegalArgumentException`: bei nicht unterstützten Knoten, fehlendem oder unverbundenem Ausgang |
