# `de.swfdtf.parser`: VJavaBytecodeEmitter bis VJavaCstNodes.ModuleDecl

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `VJavaBytecodeEmitter`

```text
final class VJavaBytecodeEmitter
```

Direkter JVM-21-Bytecode-Compiler für die skalare Teilsprache der vJava-Kernsprache (`#1026`). Pipeline: typgeprüfter AST → `VJavaSsaIr` (SSA, Braun et al.) → JVM-Bytecode über den eigenen `VJavaClassWriter`, ohne `javac`. SSA-Werte teilen sich per `VJavaSlotCoalescer` lokale Slots (`#1121`); Phis werden an den Kanten über den Operandenstapel als parallele Kopie aufgelöst (alle Quellen laden, dann in umgekehrter Reihenfolge speichern), wodurch das Swap-Problem entfällt. Alle Slots werden im Prolog mit 0 vorbelegt, daher genügt an jeder Sprungmarke ein einheitlicher `full_frame` der `StackMapTable`. Verifikation: Unter Java 21 existiert `ClassFile.of().verify(...)` nicht. `verify(String, byte[])` lädt die Klasse daher in einem eigenen `ClassLoader` und linkt sie, wodurch der typprüfende HotSpot-Verifier (Split-Verifier mit StackMapTable, für Klassen außerhalb des Bootstrap-Loaders Standard) jede Methode prüft; `VerifyError` und `ClassFormatError` werden als Fehler gemeldet.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Optional<String> verify(String className, byte[] bytes)` | Verifiziert Class-File-Bytes mit dem HotSpot-Verifier (Laden + Linken in einem frischen Loader). | `className`: binärer Klassenname<br>`bytes`: Class-File-Bytes | Fehlermeldung oder leer, wenn die Klasse verifiziert wurde | – |
| `static VJavaBytecodeEmitter.Emitted emit(VJavaTypeChecker.Result checked, String module)` | Übersetzt alle Funktionen eines Moduls, deren Signatur monomorph und skalar ist (`Int`, `Float`, `Bool`, Rückgabe auch `Unit`) und deren Rumpf in der skalaren Teilsprache liegt. Alle anderen werden mit `Code#UNSUPPORTED_BYTECODE` übersprungen und bleiben dem Interpreter vorbehalten. | `checked`: fehlerfreies Typprüfergebnis<br>`module`: Modulname | erzeugte Klasse | `IllegalArgumentException`: bei Typfehlern oder unbekanntem Modul |
| `static VJavaBytecodeEmitter.Emitted emit(VJavaTypeChecker.Result checked, String module, boolean optimize)` | Wie `emit(VJavaTypeChecker.Result, String)`, optimiert die SSA-IR jeder Funktion jedoch vor der Code-Erzeugung mit `VJavaSsaOptimizer` (`#1034`). | `checked`: fehlerfreies Typprüfergebnis<br>`module`: Modulname<br>`optimize`: `true`, um Constant Folding, Copy Propagation und Dead-Code-Elimination anzuwenden | erzeugte Klasse | `IllegalArgumentException`: bei Typfehlern oder unbekanntem Modul |
| `static VJavaBytecodeEmitter.Emitted emit(VJavaTypeChecker.Result checked, String module, boolean optimize, boolean traceEnabled)` | Übersetzt ein Modul; `@trace`-Funktionen erhalten nur bei `traceEnabled` einen Eintrittsaufruf von `VJavaTraceHooks#enter(String)` (`#1170`). Ohne Trace-Flag entfällt er vollständig. | `checked`: geprüftes Modul<br>`module`: Modulname<br>`optimize`: SSA-Optimierung an/aus<br>`traceEnabled`: Tracing beim Übersetzen einschalten | erzeugte Klasse | – |

## `VJavaBytecodeEmitter.Emitted`

```text
static final record VJavaBytecodeEmitter.Emitted
```

Ergebnis der Bytecode-Erzeugung für ein Modul.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `className` | `String` | binärer Klassenname (z. B. `vjava.gen.Module_bench`) |
| `bytes` | `byte[]` | Class-File-Bytes |
| `functions` | `Map<String, VJavaSsaIr.Function>` | übersetzte Funktionen mit SSA-IR |
| `diagnostics` | `List<VJavaDiagnostic>` | `Code#UNSUPPORTED_BYTECODE`-Hinweise zu übersprungenen Funktionen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Emitted(String className, byte[] bytes, Map<String, VJavaSsaIr.Function> functions, List<VJavaDiagnostic> diagnostics)` | Kopiert die Sammlungen. | `className`: Klassenname<br>`bytes`: Bytes<br>`functions`: Funktionen<br>`diagnostics`: Diagnosen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] bytes()` | Liefert eine Kopie der Class-File-Bytes. | – | Bytes | – |
| `Class<?> define()` | Definiert die Klasse in einem neuen Class-Loader (dabei wird sie verifiziert und initialisiert). | – | geladene Klasse | `LinkageError`: wenn die Verifikation fehlschlägt |
| `MethodHandle handle(Class<?> type, String function)` | Liefert ein Methoden-Handle auf eine übersetzte Funktion einer zuvor definierten Klasse. | `type`: definierte Klasse<br>`function`: Funktionsname | statisches Methoden-Handle | `IllegalArgumentException`: wenn die Funktion nicht übersetzt wurde |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String className()` | – | – | – | – |
| `Map<String, VJavaSsaIr.Function> functions()` | – | – | – | – |
| `List<VJavaDiagnostic> diagnostics()` | – | – | – | – |

## `VJavaCallSites`

```text
final class VJavaCallSites
```

`invokedynamic`-Bootstraps (`#1067`): Extension- und Methodenaufrufe werden je Empfängerklasse einmal aufgelöst und danach als `guardWithTest`-Kette in der `CallSite` gehalten; Lambdas entstehen über `LambdaMetafactory`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_DEPTH` | `int` | `4` | Höchstzahl inline gecachter Empfängerklassen; darüber hinaus wird nicht mehr neu verlinkt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CallSite virtualCall(MethodHandles.Lookup lookup, String name, MethodType type)` | Bootstrap für virtuelle Aufrufe `(Empfänger, Argumente…)`. | `lookup`: Lookup des Aufrufers<br>`name`: Methodenname<br>`type`: Typ der Aufrufstelle | Aufrufstelle mit Inline-Cache | – |
| `static CallSite extensionCall(MethodHandles.Lookup lookup, String name, MethodType type, Class<?> extensions)` | Bootstrap für Extension-Calls: statische Methoden in `extensions`, erster Parameter = Empfängertyp. | `lookup`: Lookup des Aufrufers<br>`name`: Methodenname<br>`type`: Typ der Aufrufstelle<br>`extensions`: Klasse mit den Extension-Methoden | Aufrufstelle mit Inline-Cache | – |
| `static <T> T lambda(MethodHandles.Lookup lookup, Class<T> type, String method, MethodType methodType, MethodHandle implementation)` | Erzeugt ein Lambda ohne erfasste Werte über `LambdaMetafactory`. | `lookup`: Lookup mit Zugriff auf die Implementierung<br>`type`: Klasse der Schnittstelle<br>`method`: Name ihrer abstrakten Methode<br>`methodType`: Signatur dieser Methode<br>`implementation`: direktes Methoden-Handle | Instanz | `LambdaConversionException`: wenn die Signaturen nicht passen |

## `VJavaCallSites.InlineCacheSite`

```text
static final class VJavaCallSites.InlineCacheSite extends MutableCallSite
```

Aufrufstelle mit Inline-Cache; der erste Parameter ist der Empfänger.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int linkCount()` | Zahl der Auflösungen über `MethodHandles.Lookup` (bei monomorpher Nutzung genau 1). | – | Anzahl | – |

## `VJavaCapabilityChecker`

```text
final class VJavaCapabilityChecker
```

Statische, konservative Capability-Prüfung für Mod-Skripte (`#1129`), die vor jeder Bytecode-Erzeugung läuft. Geprüft werden Skriptanweisungen und eingebettete Java-Blöcke: Jede Nennung einer Fassade verlangt ihre `Capability` (auch bei Zuweisung an einen Alias, weil die Quelle selbst genannt werden muss). Wege an den Fassaden vorbei (Reflexion, qualifizierte Namen, unbekannte Typen, Unicode-Escapes) werden abgelehnt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<VJavaCapabilityChecker.Violation> check(VJavaAst.ScriptFileAst script, Set<VJavaCapabilityChecker.Capability> granted)` | Prüft ein geparstes Skript gegen die deklarierten Berechtigungen. | `script`: Skript<br>`granted`: deklarierte Berechtigungen | alle Verstöße (leer, wenn zulässig) | – |
| `static JavaBlockCompiler.CompiledProjectBlocks compile(VJavaAst.ScriptFileAst script, Set<VJavaCapabilityChecker.Capability> granted, JavaBlockCompiler compiler)` | Kompiliert die Java-Blöcke eines Skripts nur, wenn die Prüfung ohne Verstoß ist. | `script`: Skript<br>`granted`: deklarierte Berechtigungen<br>`compiler`: Compiler | übersetzte Blöcke | `SecurityException`: bei Verstößen; es wird kein Bytecode erzeugt |

## `VJavaCapabilityChecker.Capability`

```text
static final enum VJavaCapabilityChecker.Capability
```

Deklarierbare Berechtigungen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `StateAccess` | Lesen und Schreiben von `state`. |
| `PersistentAccess` | Persistente Daten. |
| `EngineAccess` | Engine-Fassade. |
| `SceneAccess` | Bühne: `scene`-Fassade sowie `scene`/`show`/`hide`. |
| `AudioAccess` | Wiedergabe: `play`/`queue`/`stop`/`voice`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCapabilityChecker.Capability[] values()` | – | – | – | – |
| `static VJavaCapabilityChecker.Capability valueOf(String name)` | – | `name` | – | – |

## `VJavaCapabilityChecker.Violation`

```text
static final record VJavaCapabilityChecker.Violation
```

Verstoß gegen die Sandbox.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sourceFile` | `String` | Datei |
| `line` | `int` | 1-basierte Zeile |
| `required` | `VJavaCapabilityChecker.Capability` | fehlende Berechtigung oder `null` bei grundsätzlich verbotenem Zugriff |
| `symbol` | `String` | beanstandetes Symbol |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Violation(String sourceFile, int line, VJavaCapabilityChecker.Capability required, String symbol)` | – | `sourceFile`<br>`line`<br>`required`<br>`symbol` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String sourceFile()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `VJavaCapabilityChecker.Capability required()` | – | – | – | – |
| `String symbol()` | – | – | – | – |

## `VJavaClassWriter`

```text
final class VJavaClassWriter
```

Minimaler Class-File-Writer (JVM-Spezifikation Kap. 4, Version 65 = Java 21) für den vJava-Bytecode-Emitter (`#1026`). Die Class-File-API `java.lang.classfile` ist erst ab Java 24 final (in 22/23 Preview) und steht unter Java 21 nicht zur Verfügung; externe Bibliotheken (ASM) sind ausgeschlossen. Dieser Writer deckt genau den benötigten Umfang ab: Konstantenpool mit Deduplizierung (`Utf8`, `Class`, `NameAndType`, `Methodref`, `Long`, `Double`), öffentliche statische Methoden, `Code`-Attribut mit Sprungmarken und 16-Bit-Offsets sowie `StackMapTable` aus `full_frame`-Einträgen mit leerem Operandenstapel.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ITEM_INTEGER` | `int` | `1` | Verifikationstyp `Integer` (auch boolean). |
| `ITEM_DOUBLE` | `int` | `3` | Verifikationstyp `Double`. |
| `ITEM_LONG` | `int` | `4` | Verifikationstyp `Long`. |
| `ACC_PUBLIC` | `int` | `1` | Zugriffsflag `ACC_PUBLIC`. |
| `ACC_STATIC` | `int` | `8` | Zugriffsflag `ACC_STATIC`. |
| `ACC_FINAL` | `int` | `16` | Zugriffsflag `ACC_FINAL`. |
| `ACC_SUPER` | `int` | `32` | Zugriffsflag `ACC_SUPER`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VJavaClassWriter(String internalName)` | Erzeugt einen Writer für eine öffentliche finale Klasse mit Oberklasse `java.lang.Object`. | `internalName`: interner Klassenname, z. B. `vjava/gen/Module_main` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String internalName()` | Liefert den internen Klassennamen. | – | Name | – |
| `int utf8(String value)` | Fügt einen `CONSTANT_Utf8`-Eintrag hinzu. | `value`: Text | Pool-Index | – |
| `int stringConstant(String value)` | Fügt einen `CONSTANT_String`-Eintrag hinzu (`#1170`, für `ldc`). | `value`: Text | Pool-Index | – |
| `int classRef(String internal)` | Fügt einen `CONSTANT_Class`-Eintrag hinzu. | `internal`: interner Name | Pool-Index | – |
| `int methodRef(String owner, String name, String descriptor)` | Fügt einen `CONSTANT_Methodref`-Eintrag hinzu. | `owner`: interner Name der Klasse<br>`name`: Methodenname<br>`descriptor`: Methodendeskriptor | Pool-Index | – |
| `int longConstant(long value)` | Fügt einen `CONSTANT_Long`-Eintrag hinzu (belegt zwei Pool-Plätze). | `value`: Wert | Pool-Index | – |
| `int doubleConstant(double value)` | Fügt einen `CONSTANT_Double`-Eintrag hinzu (belegt zwei Pool-Plätze; Schlüssel über Rohbits). | `value`: Wert | Pool-Index | – |
| `VJavaClassWriter.MethodWriter method(int access, String name, String descriptor)` | Beginnt eine neue Methode. | `access`: Zugriffsflags<br>`name`: Name<br>`descriptor`: Deskriptor | Methoden-Writer | – |
| `void sourceFile(String name)` | Setzt das Attribut `SourceFile` der Klasse (`#1075`). | `name`: Dateiname ohne Pfad | – | – |
| `byte[] toByteArray()` | Serialisiert die Klasse. | – | Class-File-Bytes | – |

## `VJavaClassWriter.Label`

```text
static final class VJavaClassWriter.Label
```

Sprungmarke innerhalb einer Methode.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Label()` | Erzeugt eine noch nicht gesetzte Marke. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int position()` | Liefert die Byte-Position (oder `-1`, solange nicht gesetzt). | – | Position | – |

## `VJavaClassWriter.MethodWriter`

```text
static final class VJavaClassWriter.MethodWriter
```

Bytecode-Puffer einer Methode mit Sprungkorrektur, Stapeltiefenverfolgung und StackMap-Frames.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int position()` | Liefert die aktuelle Byte-Position. | – | Position | – |
| `void line(int line)` | Ordnet den ab hier emittierten Befehlen eine Quellzeile zu (`LineNumberTable`). | `line`: 1-basierte Zeile | – | – |
| `void localVariable(String name, String descriptor, int slot)` | Trägt eine über die ganze Methode gültige lokale Variable ein (`LocalVariableTable`). | `name`: Quellname<br>`descriptor`: Felddeskriptor<br>`slot`: Slot | – | – |
| `void op(int opcode, int stackDelta)` | Emittiert einen Opcode ohne Operanden. | `opcode`: Opcode<br>`stackDelta`: Änderung der Stapeltiefe in Slots | – | – |
| `void var(int opcode, int slot, int stackDelta)` | Emittiert einen Lade-/Speicherbefehl mit 1-Byte-Slotindex. | `opcode`: Opcode (`iload`, `lstore`, …)<br>`slot`: Slot (0–255)<br>`stackDelta`: Änderung der Stapeltiefe | – | `IllegalArgumentException`: bei Slot größer 255 |
| `void ldc2(long value)` | Emittiert `ldc2_w` für eine `long`-Konstante. | `value`: Wert | – | – |
| `void ldc2(double value)` | Emittiert `ldc2_w` für eine `double`-Konstante. | `value`: Wert | – | – |
| `void invokeStatic(String ownerClass, String name, String descriptor, int stackDelta)` | Emittiert `invokestatic`. | `ownerClass`: interner Klassenname<br>`name`: Methodenname<br>`descriptor`: Deskriptor<br>`stackDelta`: Änderung der Stapeltiefe (Ergebnis minus Argumente) | – | – |
| `void ldcString(String value)` | Emittiert `ldc_w` für eine String-Konstante (`#1170`). | `value`: Text | – | – |
| `void jump(int opcode, VJavaClassWriter.Label target, int stackDelta)` | Emittiert einen Sprungbefehl mit 16-Bit-Offset auf eine Marke. | `opcode`: Sprung-Opcode (`goto`, `ifeq`, …)<br>`target`: Ziel<br>`stackDelta`: Änderung der Stapeltiefe | – | – |
| `void mark(VJavaClassWriter.Label label)` | Setzt eine Marke an die aktuelle Position; der Operandenstapel ist an Marken stets leer. | `label`: Marke | – | – |
| `void frame(VJavaClassWriter.Label label)` | Registriert an einer Marke einen `full_frame` mit den Methoden-Locals und leerem Stapel. | `label`: Marke | – | – |
| `void frameLocals(int[] locals)` | Setzt die Verifikationstypen aller lokalen Variablen für die StackMap-Frames. | `locals`: Verifikationstypen (`ITEM_INTEGER`, `ITEM_LONG`, `ITEM_DOUBLE`) | – | – |
| `void maxLocals(int locals)` | Setzt die Anzahl lokaler Slots. | `locals`: Slot-Anzahl | – | – |
| `int maxStack()` | Liefert die maximale Stapeltiefe. | – | Tiefe | – |

## `VJavaCognitiveComplexity`

```text
final class VJavaCognitiveComplexity
```

Kognitive Komplexität (`#1167`) für Funktionen des typisierten vJava-Kerns. Bewertung: `if`, `while`, `select`, `match` und bedingter Ausdruck erhalten `+1 + Verschachtelungstiefe`; jedes `else if` und das `else` je `+1` ohne Tiefenzuschlag; jede linksassoziative Kette gleicher logischer Operatoren `&&`/`||` zählt `+1`. Lambdas erhöhen die Tiefe, zählen selbst aber nicht. Funktionen mit einem Score über `THRESHOLD` erzeugen die Warnung `Code#HIGH_COGNITIVE_COMPLEXITY`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `THRESHOLD` | `int` | `15` | Schwellwert: nur Scores über diesem Wert erzeugen eine Warnung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int score(VJavaCoreAst.FunctionDecl fd)` | Berechnet den kognitiven Komplexitäts-Score einer Funktion. | `fd`: Funktionsdeklaration | Score (`>= 0`) | – |
| `static List<VJavaDiagnostic> analyze(VJavaCoreAst.ModuleUnit unit)` | Liefert je Funktion des Moduls mit Score über `THRESHOLD` eine Warnung. | `unit`: geparstes Modul | Warnungen in Deklarationsreihenfolge | – |

## `VJavaCompileException`

```text
class VJavaCompileException extends KagayakiException
```

Exception thrown when compiling embedded `@->{ ... }<<` Java blocks fails. Carries the originating `.vjava` block identifier, source file path, 1-based line number, and structured `javac` diagnostic messages for editor error highlighting and Studio console reporting.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VJavaCompileException(String message)` | Constructs a `VJavaCompileException` with a summary message. | `message`: failure description | – |
| `VJavaCompileException(String message, Throwable cause)` | Constructs a `VJavaCompileException` wrapping an underlying cause. | `message`: failure description<br>`cause`: root cause throwable | – |
| `VJavaCompileException(String blockId, String sourceFile, int lineNumber, List<String> diagnosticMessages)` | Constructs a `VJavaCompileException` for a specific block and list of diagnostic messages. | `blockId`: originating Java block ID<br>`sourceFile`: originating `.vjava` source path<br>`lineNumber`: originating 1-based line number<br>`diagnosticMessages`: compiler error messages | – |
| `VJavaCompileException(String message, String blockId, String sourceFile, int lineNumber, List<VJavaCompileException.CompileDiagnostic> diagnostics, String generatedSource, Throwable cause)` | Constructs a fully detailed `VJavaCompileException`. | `message`: overall failure message<br>`blockId`: primary failing block ID<br>`sourceFile`: primary failing source file path<br>`lineNumber`: primary failing 1-based line number<br>`diagnostics`: structured compiler diagnostics<br>`generatedSource`: generated Java compilation unit text (if available)<br>`cause`: optional underlying cause | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String getBlockId()` | Returns the primary failing `VJavaAst.JavaBlockNode#id()`, or an empty string if unavailable. | – | block identifier | – |
| `String getSourceFile()` | Returns the originating `.vjava` source file path, or an empty string if unavailable. | – | source file path | – |
| `int getLineNumber()` | Returns the mapped 1-based `.vjava` line number, or `-1` if unavailable. | – | 1-based line number or `-1` | – |
| `List<String> getDiagnosticMessages()` | Returns immutable raw `javac` diagnostic message strings. | – | list of diagnostic messages | – |
| `List<VJavaCompileException.CompileDiagnostic> getDiagnostics()` | Returns immutable structured `CompileDiagnostic` records for all reported issues. | – | list of structured diagnostics | – |
| `String getGeneratedSource()` | Returns the generated Java source unit that triggered the failure, or an empty string if omitted. | – | generated Java source code | – |

## `VJavaCompileException.CompileDiagnostic`

```text
static final record VJavaCompileException.CompileDiagnostic
```

Structured diagnostic entry captured from `javax.tools.DiagnosticCollector`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `blockId` | `String` | originating `VJavaAst.JavaBlockNode#id()` (empty if global) |
| `sourceFile` | `String` | originating `.vjava` file path |
| `lineNumber` | `int` | mapped 1-based line number in the `.vjava` script (or generated line if unmapped) |
| `columnNumber` | `long` | 1-based column number reported by `javac` (`-1` if unavailable) |
| `kind` | `String` | diagnostic severity/kind (e.g., `"ERROR"`) |
| `message` | `String` | human-readable compiler diagnostic message |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CompileDiagnostic(String blockId, String sourceFile, int lineNumber, long columnNumber, String kind, String message)` | Normalizes null diagnostic fields to empty strings. | `blockId`<br>`sourceFile`<br>`lineNumber`<br>`columnNumber`<br>`kind`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String format()` | Formats this diagnostic as a concise single-line summary. | – | formatted diagnostic text | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String blockId()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |
| `long columnNumber()` | – | – | – | – |
| `String kind()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `VJavaContracts`

```text
final class VJavaContracts
```

Debug/Release-Schalter der Checked Contracts (`#1071`). Der Parser liefert das Debug-Profil (alle Prüfungen aktiv); `release(ModuleUnit)` entfernt sämtliche Prüfaufrufe samt Bedingungsausdrücken aus dem AST.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCoreAst.ModuleUnit release(VJavaCoreAst.ModuleUnit unit)` | Erzeugt das Release-Profil einer Moduleinheit. | `unit`: geparste Moduleinheit | Einheit ohne Vertragsprüfungen | – |

## `VJavaCoreAst`

```text
final class VJavaCoreAst
```

Unveränderliches AST-Modell der getypten vJava-Kernsprache (Funktionen, Lambdas, algebraische Datentypen, Module, Coroutines), die additiv neben den VN-Deklarationen in `.vjava`-Dateien steht (`#1022`–`#1026`).

## `VJavaCoreAst.AssignStmt`

```text
static final record VJavaCoreAst.AssignStmt implements VJavaCoreAst.Stmt
```

Zuweisung `x = e`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Variablenname |
| `value` | `VJavaCoreAst.Expr` | Wert |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AssignStmt(String name, VJavaCoreAst.Expr value, VJavaCoreAst.Pos pos)` | – | `name`<br>`value`<br>`pos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `VJavaCoreAst.Expr value()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.Await`

```text
static final record VJavaCoreAst.Await implements VJavaCoreAst.Expr
```

Suspensionspunkt `await e` in einer `async def`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `operand` | `VJavaCoreAst.Expr` | erwarteter `Async[T]`-Ausdruck |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Await(VJavaCoreAst.Expr operand, VJavaCoreAst.Pos pos)` | – | `operand`<br>`pos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VJavaCoreAst.Expr operand()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.Binary`

```text
static final record VJavaCoreAst.Binary implements VJavaCoreAst.Expr
```

Binärer Operator (`+ - * / % == != < <= > >= && ||`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `op` | `String` | Operator |
| `left` | `VJavaCoreAst.Expr` | linker Operand |
| `right` | `VJavaCoreAst.Expr` | rechter Operand |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Binary(String op, VJavaCoreAst.Expr left, VJavaCoreAst.Expr right, VJavaCoreAst.Pos pos)` | – | `op`<br>`left`<br>`right`<br>`pos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String op()` | – | – | – | – |
| `VJavaCoreAst.Expr left()` | – | – | – | – |
| `VJavaCoreAst.Expr right()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.BindPattern`

```text
static final record VJavaCoreAst.BindPattern implements VJavaCoreAst.Pattern
```

Bindet den Wert an einen (kleingeschriebenen) Namen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BindPattern(String name, VJavaCoreAst.Pos pos)` | – | `name`<br>`pos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.BoolLit`

```text
static final record VJavaCoreAst.BoolLit implements VJavaCoreAst.Expr
```

Boolesches Literal.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `value` | `boolean` | Wert |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BoolLit(boolean value, VJavaCoreAst.Pos pos)` | – | `value`<br>`pos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean value()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.Call`

```text
static final record VJavaCoreAst.Call implements VJavaCoreAst.Expr
```

Aufruf `f(a, b)`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `callee` | `VJavaCoreAst.Expr` | aufgerufener Ausdruck |
| `args` | `List<VJavaCoreAst.Expr>` | Argumente |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Call(VJavaCoreAst.Expr callee, List<VJavaCoreAst.Expr> args, VJavaCoreAst.Pos pos)` | Kopiert die Argumente. | `callee`: Aufgerufener<br>`args`: Argumente<br>`pos`: Position | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VJavaCoreAst.Expr callee()` | – | – | – | – |
| `List<VJavaCoreAst.Expr> args()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.CondBranch`

```text
static final record VJavaCoreAst.CondBranch
```

Bedingter Zweig eines `if`/`elif`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `condition` | `VJavaCoreAst.Expr` | Bedingung |
| `body` | `List<VJavaCoreAst.Stmt>` | Rumpf |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CondBranch(VJavaCoreAst.Expr condition, List<VJavaCoreAst.Stmt> body)` | Kopiert den Rumpf. | `condition`: Bedingung<br>`body`: Rumpf | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VJavaCoreAst.Expr condition()` | – | – | – | – |
| `List<VJavaCoreAst.Stmt> body()` | – | – | – | – |

## `VJavaCoreAst.CtorPattern`

```text
static final record VJavaCoreAst.CtorPattern implements VJavaCoreAst.Pattern
```

Konstruktor-Muster `Some(x)`, `Point(x, _)` oder `None`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Konstruktor- bzw. Variantenname |
| `args` | `List<VJavaCoreAst.Pattern>` | Untermuster |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CtorPattern(String name, List<VJavaCoreAst.Pattern> args, VJavaCoreAst.Pos pos)` | Kopiert die Untermuster. | `name`: Name<br>`args`: Untermuster<br>`pos`: Position | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `List<VJavaCoreAst.Pattern> args()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.Decl`

```text
static sealed interface VJavaCoreAst.Decl
```

Top-Level-Deklaration eines Moduls.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VJavaCoreAst.Pos pos()` | Liefert die Quellposition. | – | Position | – |

## `VJavaCoreAst.Elvis`

```text
static final record VJavaCoreAst.Elvis implements VJavaCoreAst.Expr
```

Elvis-Operator `a ?: b`: `a`, falls nicht `null`, sonst `b`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `left` | `VJavaCoreAst.Expr` | optionaler linker Ausdruck |
| `right` | `VJavaCoreAst.Expr` | Ersatzwert |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Elvis(VJavaCoreAst.Expr left, VJavaCoreAst.Expr right, VJavaCoreAst.Pos pos)` | – | `left`<br>`right`<br>`pos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VJavaCoreAst.Expr left()` | – | – | – | – |
| `VJavaCoreAst.Expr right()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.EnumDecl`

```text
static final record VJavaCoreAst.EnumDecl implements VJavaCoreAst.Decl
```

Parametrisiertes Summen-Enum `[sealed] enum Name[T]:` mit Varianten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Typname |
| `typeParams` | `List<String>` | Typparameter |
| `variants` | `List<VJavaCoreAst.VariantDecl>` | Varianten |
| `sealed` | `boolean` | `true` bei `sealed enum` (erzwingt erschöpfende `match`-Ausdrücke) |
| `exported` | `boolean` | Export-Flag |
| `pos` | `VJavaCoreAst.Pos` | Position |
| `typeParamDecls` | `List<VJavaCoreAst.TypeParam>` | Typparameter mit Schranken und Varianz (parallel zu `typeParams`) |
| `derives` | `List<String>` | Traits aus `@derive(...)` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EnumDecl(String name, List<String> typeParams, List<VJavaCoreAst.VariantDecl> variants, boolean sealed, boolean exported, VJavaCoreAst.Pos pos, List<VJavaCoreAst.TypeParam> typeParamDecls, List<String> derives)` | Kopiert die Listen. | `name`: Typname<br>`typeParams`: Typparameter<br>`variants`: Varianten<br>`sealed`: sealed-Flag<br>`exported`: Export-Flag<br>`pos`: Position<br>`typeParamDecls`: Typparameter mit Schranken<br>`derives` | – |
| `EnumDecl(String name, List<String> typeParams, List<VJavaCoreAst.VariantDecl> variants, boolean sealed, boolean exported, VJavaCoreAst.Pos pos, List<VJavaCoreAst.TypeParam> typeParamDecls)` | Konstruktor ohne Derive-Traits. | `name`: name<br>`typeParams`: typeParams<br>`variants`: variants<br>`sealed`: sealed<br>`exported`: exported<br>`pos`: pos<br>`typeParamDecls`: typeParamDecls | – |
| `EnumDecl(String name, List<String> typeParams, List<VJavaCoreAst.VariantDecl> variants, boolean sealed, boolean exported, VJavaCoreAst.Pos pos)` | Kompatibilitäts-Konstruktor ohne Schranken. | `name`: Typname<br>`typeParams`: Typparameter<br>`variants`: Varianten<br>`sealed`: sealed-Flag<br>`exported`: Export-Flag<br>`pos`: Position | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VJavaCoreAst.EnumDecl withDerives(List<String> traits)` | Kopie mit `@derive`-Traits (`#1116`). | `traits`: Trait-Namen | Kopie | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `List<String> typeParams()` | – | – | – | – |
| `List<VJavaCoreAst.VariantDecl> variants()` | – | – | – | – |
| `boolean sealed()` | – | – | – | – |
| `boolean exported()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |
| `List<VJavaCoreAst.TypeParam> typeParamDecls()` | – | – | – | – |
| `List<String> derives()` | – | – | – | – |

## `VJavaCoreAst.ExportDecl`

```text
static final record VJavaCoreAst.ExportDecl implements VJavaCoreAst.Decl
```

Export-Liste `export a, b`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `names` | `List<String>` | exportierte Namen |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ExportDecl(List<String> names, VJavaCoreAst.Pos pos)` | Kopiert die Namen. | `names`: Namen<br>`pos`: Position | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<String> names()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.Expr`

```text
static sealed interface VJavaCoreAst.Expr
```

Ausdruck der Kernsprache.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VJavaCoreAst.Pos pos()` | Liefert die Quellposition. | – | Position | – |

## `VJavaCoreAst.ExprStmt`

```text
static final record VJavaCoreAst.ExprStmt implements VJavaCoreAst.Stmt
```

Ausdrucksanweisung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `expr` | `VJavaCoreAst.Expr` | Ausdruck |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ExprStmt(VJavaCoreAst.Expr expr, VJavaCoreAst.Pos pos)` | – | `expr`<br>`pos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VJavaCoreAst.Expr expr()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.FieldAccess`

```text
static final record VJavaCoreAst.FieldAccess implements VJavaCoreAst.Expr
```

Feldzugriff `e.f` bzw. qualifizierter Modulzugriff `alias.f`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `target` | `VJavaCoreAst.Expr` | Ziel |
| `field` | `String` | Feld- bzw. Symbolname |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FieldAccess(VJavaCoreAst.Expr target, String field, VJavaCoreAst.Pos pos)` | – | `target`<br>`field`<br>`pos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VJavaCoreAst.Expr target()` | – | – | – | – |
| `String field()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.FieldAssignStmt`

```text
static final record VJavaCoreAst.FieldAssignStmt implements VJavaCoreAst.Stmt
```

Feldzuweisung `s.f = e` (nur Structs).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `target` | `VJavaCoreAst.Expr` | Zielobjekt |
| `field` | `String` | Feldname |
| `value` | `VJavaCoreAst.Expr` | Wert |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FieldAssignStmt(VJavaCoreAst.Expr target, String field, VJavaCoreAst.Expr value, VJavaCoreAst.Pos pos)` | – | `target`<br>`field`<br>`value`<br>`pos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VJavaCoreAst.Expr target()` | – | – | – | – |
| `String field()` | – | – | – | – |
| `VJavaCoreAst.Expr value()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.FieldDecl`

```text
static final record VJavaCoreAst.FieldDecl
```

Feld eines Records, Structs oder einer Enum-Variante.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Feldname |
| `type` | `VJavaCoreAst.TypeRef` | Feldtyp |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FieldDecl(String name, VJavaCoreAst.TypeRef type, VJavaCoreAst.Pos pos)` | – | `name`<br>`type`<br>`pos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `VJavaCoreAst.TypeRef type()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.FloatLit`

```text
static final record VJavaCoreAst.FloatLit implements VJavaCoreAst.Expr
```

Gleitkomma-Literal (`Float`, 64 Bit).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `value` | `double` | Wert |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FloatLit(double value, VJavaCoreAst.Pos pos)` | – | `value`<br>`pos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double value()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.FunctionDecl`

```text
static final record VJavaCoreAst.FunctionDecl implements VJavaCoreAst.Decl
```

Funktionsdeklaration `[pub] [async] def name[T](params) -> R:`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Funktionsname |
| `typeParams` | `List<String>` | explizite Typparameter |
| `params` | `List<VJavaCoreAst.Param>` | Parameter |
| `returnType` | `VJavaCoreAst.TypeRef` | Rückgabeannotation oder `null` |
| `async` | `boolean` | `true` für `async def` |
| `exported` | `boolean` | `true` bei `pub`/`export` |
| `body` | `List<VJavaCoreAst.Stmt>` | Rumpf |
| `pos` | `VJavaCoreAst.Pos` | Position |
| `typeParamDecls` | `List<VJavaCoreAst.TypeParam>` | Typparameter mit Schranken und Varianz (parallel zu `typeParams`) |
| `annotations` | `List<String>` | Annotationen ohne `@` (z. B. `tailrec`, `inline`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FunctionDecl(String name, List<String> typeParams, List<VJavaCoreAst.Param> params, VJavaCoreAst.TypeRef returnType, boolean async, boolean exported, List<VJavaCoreAst.Stmt> body, VJavaCoreAst.Pos pos, List<VJavaCoreAst.TypeParam> typeParamDecls, List<String> annotations)` | Kopiert die Listen. | `name`: Funktionsname<br>`typeParams`: Typparameter<br>`params`: Parameter<br>`returnType`: Rückgabeannotation<br>`async`: async-Flag<br>`exported`: Export-Flag<br>`body`: Rumpf<br>`pos`: Position<br>`typeParamDecls`: Typparameter mit Schranken<br>`annotations`: Annotationen ohne `@` (z. B. `tailrec`, `inline`) | – |
| `FunctionDecl(String name, List<String> typeParams, List<VJavaCoreAst.Param> params, VJavaCoreAst.TypeRef returnType, boolean async, boolean exported, List<VJavaCoreAst.Stmt> body, VJavaCoreAst.Pos pos, List<VJavaCoreAst.TypeParam> typeParamDecls)` | Kompatibilitäts-Konstruktor ohne Annotationen. | `name`: Funktionsname<br>`typeParams`: Typparameter<br>`params`: Parameter<br>`returnType`: Rückgabeannotation<br>`async`: async-Flag<br>`exported`: Export-Flag<br>`body`: Rumpf<br>`pos`: Position<br>`typeParamDecls`: Typparameter mit Schranken | – |
| `FunctionDecl(String name, List<String> typeParams, List<VJavaCoreAst.Param> params, VJavaCoreAst.TypeRef returnType, boolean async, boolean exported, List<VJavaCoreAst.Stmt> body, VJavaCoreAst.Pos pos)` | Kompatibilitäts-Konstruktor ohne Schranken. | `name`: Funktionsname<br>`typeParams`: Typparameter<br>`params`: Parameter<br>`returnType`: Rückgabeannotation<br>`async`: async-Flag<br>`exported`: Export-Flag<br>`body`: Rumpf<br>`pos`: Position | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean hasAnnotation(String annotation)` | Prüft, ob die Funktion eine Annotation trägt. | `annotation`: Name ohne `@` | `true`, wenn vorhanden | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `List<String> typeParams()` | – | – | – | – |
| `List<VJavaCoreAst.Param> params()` | – | – | – | – |
| `VJavaCoreAst.TypeRef returnType()` | – | – | – | – |
| `boolean async()` | – | – | – | – |
| `boolean exported()` | – | – | – | – |
| `List<VJavaCoreAst.Stmt> body()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |
| `List<VJavaCoreAst.TypeParam> typeParamDecls()` | – | – | – | – |
| `List<String> annotations()` | – | – | – | – |

## `VJavaCoreAst.FunctionTypeRef`

```text
static final record VJavaCoreAst.FunctionTypeRef implements VJavaCoreAst.TypeRef
```

Funktionstyp `(A, B) -> C`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `params` | `List<VJavaCoreAst.TypeRef>` | Parametertypen |
| `result` | `VJavaCoreAst.TypeRef` | Ergebnistyp |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FunctionTypeRef(List<VJavaCoreAst.TypeRef> params, VJavaCoreAst.TypeRef result, VJavaCoreAst.Pos pos)` | Kopiert die Parameterliste. | `params`: Parametertypen<br>`result`: Ergebnistyp<br>`pos`: Position | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<VJavaCoreAst.TypeRef> params()` | – | – | – | – |
| `VJavaCoreAst.TypeRef result()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.IfExpr`

```text
static final record VJavaCoreAst.IfExpr implements VJavaCoreAst.Expr
```

Bedingter Ausdruck `if c then a else b`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `condition` | `VJavaCoreAst.Expr` | Bedingung |
| `then` | `VJavaCoreAst.Expr` | Dann-Zweig |
| `otherwise` | `VJavaCoreAst.Expr` | Sonst-Zweig |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IfExpr(VJavaCoreAst.Expr condition, VJavaCoreAst.Expr then, VJavaCoreAst.Expr otherwise, VJavaCoreAst.Pos pos)` | – | `condition`<br>`then`<br>`otherwise`<br>`pos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VJavaCoreAst.Expr condition()` | – | – | – | – |
| `VJavaCoreAst.Expr then()` | – | – | – | – |
| `VJavaCoreAst.Expr otherwise()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.IfStmt`

```text
static final record VJavaCoreAst.IfStmt implements VJavaCoreAst.Stmt
```

`if`/`elif`/`else`-Kette.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `branches` | `List<VJavaCoreAst.CondBranch>` | bedingte Zweige |
| `elseBody` | `List<VJavaCoreAst.Stmt>` | `else`-Rumpf (leer, wenn keiner) |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IfStmt(List<VJavaCoreAst.CondBranch> branches, List<VJavaCoreAst.Stmt> elseBody, VJavaCoreAst.Pos pos)` | Kopiert die Listen. | `branches`: Zweige<br>`elseBody`: else-Rumpf<br>`pos`: Position | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<VJavaCoreAst.CondBranch> branches()` | – | – | – | – |
| `List<VJavaCoreAst.Stmt> elseBody()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.ImplDecl`

```text
static final record VJavaCoreAst.ImplDecl implements VJavaCoreAst.Decl
```

Trait-Implementierung `impl Trait for Typ:` mit den Signaturen der bereitgestellten Methoden.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `traitName` | `String` | Name des Traits |
| `target` | `VJavaCoreAst.TypeRef` | implementierender Typ |
| `methods` | `List<VJavaCoreAst.MethodSig>` | bereitgestellte Methodensignaturen |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ImplDecl(String traitName, VJavaCoreAst.TypeRef target, List<VJavaCoreAst.MethodSig> methods, VJavaCoreAst.Pos pos)` | Kopiert die Methoden. | `traitName`: Trait<br>`target`: Zieltyp<br>`methods`: Signaturen<br>`pos`: Position | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String traitName()` | – | – | – | – |
| `VJavaCoreAst.TypeRef target()` | – | – | – | – |
| `List<VJavaCoreAst.MethodSig> methods()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.ImportDecl`

```text
static final record VJavaCoreAst.ImportDecl
```

Import-Deklaration: Namensraum-Import (`import a.b [as x]`) oder selektiver Import (`from a.b import x, y as z`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `module` | `String` | Modulname |
| `alias` | `String` | Namensraum-Alias (nur bei Namensraum-Import, sonst `null`) |
| `items` | `List<VJavaCoreAst.ImportItem>` | selektive Import-Elemente (leer bei Namensraum-Import) |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ImportDecl(String module, String alias, List<VJavaCoreAst.ImportItem> items, VJavaCoreAst.Pos pos)` | Kopiert die Elementliste. | `module`: Modulname<br>`alias`: Namensraum-Alias<br>`items`: Import-Elemente<br>`pos`: Position | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isNamespaceImport()` | Prüft, ob es sich um einen Namensraum-Import handelt. | – | `true` bei `import a.b [as x]` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String module()` | – | – | – | – |
| `String alias()` | – | – | – | – |
| `List<VJavaCoreAst.ImportItem> items()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.ImportItem`

```text
static final record VJavaCoreAst.ImportItem
```

Einzelnes Import-Element aus `from m import a as b`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | importierter Name |
| `alias` | `String` | lokaler Alias (gleich `name`, wenn keiner angegeben) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ImportItem(String name, String alias)` | – | `name`<br>`alias` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String alias()` | – | – | – | – |

## `VJavaCoreAst.IntLit`

```text
static final record VJavaCoreAst.IntLit implements VJavaCoreAst.Expr
```

Ganzzahl-Literal (`Int`, 64 Bit).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `value` | `long` | Wert |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IntLit(long value, VJavaCoreAst.Pos pos)` | – | `value`<br>`pos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long value()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.Lambda`

```text
static final record VJavaCoreAst.Lambda implements VJavaCoreAst.Expr
```

Lambda `(x, y) => e`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `params` | `List<VJavaCoreAst.Param>` | Parameter |
| `body` | `VJavaCoreAst.Expr` | Rumpfausdruck |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Lambda(List<VJavaCoreAst.Param> params, VJavaCoreAst.Expr body, VJavaCoreAst.Pos pos)` | Kopiert die Parameter. | `params`: Parameter<br>`body`: Rumpf<br>`pos`: Position | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<VJavaCoreAst.Param> params()` | – | – | – | – |
| `VJavaCoreAst.Expr body()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.LetDecl`

```text
static final record VJavaCoreAst.LetDecl implements VJavaCoreAst.Decl
```

Modulweite Konstante (`let`) oder Variable (`var`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `type` | `VJavaCoreAst.TypeRef` | Annotation oder `null` |
| `value` | `VJavaCoreAst.Expr` | Initialwert |
| `mutable` | `boolean` | `true` bei `var` |
| `exported` | `boolean` | Export-Flag |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LetDecl(String name, VJavaCoreAst.TypeRef type, VJavaCoreAst.Expr value, boolean mutable, boolean exported, VJavaCoreAst.Pos pos)` | – | `name`<br>`type`<br>`value`<br>`mutable`<br>`exported`<br>`pos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `VJavaCoreAst.TypeRef type()` | – | – | – | – |
| `VJavaCoreAst.Expr value()` | – | – | – | – |
| `boolean mutable()` | – | – | – | – |
| `boolean exported()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.LetStmt`

```text
static final record VJavaCoreAst.LetStmt implements VJavaCoreAst.Stmt
```

Lokale Bindung `let x[: T] = e` bzw. `var x = e`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `type` | `VJavaCoreAst.TypeRef` | Annotation oder `null` |
| `value` | `VJavaCoreAst.Expr` | Wert |
| `mutable` | `boolean` | `true` bei `var` |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LetStmt(String name, VJavaCoreAst.TypeRef type, VJavaCoreAst.Expr value, boolean mutable, VJavaCoreAst.Pos pos)` | – | `name`<br>`type`<br>`value`<br>`mutable`<br>`pos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `VJavaCoreAst.TypeRef type()` | – | – | – | – |
| `VJavaCoreAst.Expr value()` | – | – | – | – |
| `boolean mutable()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.ListLit`

```text
static final record VJavaCoreAst.ListLit implements VJavaCoreAst.Expr
```

Listen-Literal `[a, b, ...]`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `items` | `List<VJavaCoreAst.Expr>` | Elemente |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ListLit(List<VJavaCoreAst.Expr> items, VJavaCoreAst.Pos pos)` | Kopiert die Elemente. | `items`: Elemente<br>`pos`: Position | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<VJavaCoreAst.Expr> items()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.ListPattern`

```text
static final record VJavaCoreAst.ListPattern implements VJavaCoreAst.Pattern
```

Listen-Muster `[a, b]` bzw. `[a, ..rest]`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `items` | `List<VJavaCoreAst.Pattern>` | Muster der führenden Elemente |
| `hasRest` | `boolean` | `true`, wenn ein `..`-Rest folgt |
| `rest` | `String` | Name des Rest-Bindings oder `null` (anonymer Rest, `.._`) |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ListPattern(List<VJavaCoreAst.Pattern> items, boolean hasRest, String rest, VJavaCoreAst.Pos pos)` | Kopiert die Untermuster. | `items`: Untermuster<br>`hasRest`: Rest-Flag<br>`rest`: Rest-Name<br>`pos`: Position | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<VJavaCoreAst.Pattern> items()` | – | – | – | – |
| `boolean hasRest()` | – | – | – | – |
| `String rest()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.LiteralPattern`

```text
static final record VJavaCoreAst.LiteralPattern implements VJavaCoreAst.Pattern
```

Literalmuster.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `literal` | `VJavaCoreAst.Expr` | Literal-Ausdruck |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LiteralPattern(VJavaCoreAst.Expr literal, VJavaCoreAst.Pos pos)` | – | `literal`<br>`pos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VJavaCoreAst.Expr literal()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.LocalFunStmt`

```text
static final record VJavaCoreAst.LocalFunStmt implements VJavaCoreAst.Stmt
```

Lokale Funktion `def name(params): …` im Rumpf einer Funktion; sie fängt Variablen ihrer Umgebung über gemeinsame Capture-Cells ein (`#1031`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `decl` | `VJavaCoreAst.FunctionDecl` | Funktionsdeklaration (nie `async`, nie exportiert) |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LocalFunStmt(VJavaCoreAst.FunctionDecl decl, VJavaCoreAst.Pos pos)` | – | `decl`<br>`pos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VJavaCoreAst.FunctionDecl decl()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.Match`

```text
static final record VJavaCoreAst.Match implements VJavaCoreAst.Expr
```

Mustervergleich `match e:` mit eingerückten Zweigen `Muster => Ausdruck`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `scrutinee` | `VJavaCoreAst.Expr` | untersuchter Wert |
| `arms` | `List<VJavaCoreAst.MatchArm>` | Zweige |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Match(VJavaCoreAst.Expr scrutinee, List<VJavaCoreAst.MatchArm> arms, VJavaCoreAst.Pos pos)` | Kopiert die Zweige. | `scrutinee`: Wert<br>`arms`: Zweige<br>`pos`: Position | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VJavaCoreAst.Expr scrutinee()` | – | – | – | – |
| `List<VJavaCoreAst.MatchArm> arms()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.MatchArm`

```text
static final record VJavaCoreAst.MatchArm
```

Zweig eines `match`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `pattern` | `VJavaCoreAst.Pattern` | Muster |
| `guard` | `VJavaCoreAst.Expr` | optionale `when`-Bedingung (Bool) oder `null` |
| `body` | `VJavaCoreAst.Expr` | Ergebnisausdruck |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MatchArm(VJavaCoreAst.Pattern pattern, VJavaCoreAst.Expr body, VJavaCoreAst.Pos pos)` | Zweig ohne Guard. | `pattern`: Muster<br>`body`: Ergebnisausdruck<br>`pos`: Position | – |
| `MatchArm(VJavaCoreAst.Pattern pattern, VJavaCoreAst.Expr guard, VJavaCoreAst.Expr body, VJavaCoreAst.Pos pos)` | – | `pattern`<br>`guard`<br>`body`<br>`pos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VJavaCoreAst.Pattern pattern()` | – | – | – | – |
| `VJavaCoreAst.Expr guard()` | – | – | – | – |
| `VJavaCoreAst.Expr body()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.MethodSig`

```text
static final record VJavaCoreAst.MethodSig
```

Methode in `trait`- und `impl`-Blöcken: Signatur und optionaler Rumpf. Im `trait` ist eine Methode ohne Rumpf Pflichtmethode , mit Rumpf Default-Methode ; im `impl` stellt ein Rumpf die Implementierung bereit (`#1037`). Innerhalb des Rumpfs ist `self` der Empfänger.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Methodenname |
| `params` | `List<VJavaCoreAst.Param>` | Parameter (der Empfänger `self` ist implizit) |
| `returnType` | `VJavaCoreAst.TypeRef` | Rückgabeannotation oder `null` (= `Unit`) |
| `pos` | `VJavaCoreAst.Pos` | Position |
| `body` | `List<VJavaCoreAst.Stmt>` | Rumpf oder `null`, wenn nur eine Signatur vorliegt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MethodSig(String name, List<VJavaCoreAst.Param> params, VJavaCoreAst.TypeRef returnType, VJavaCoreAst.Pos pos, List<VJavaCoreAst.Stmt> body)` | Kopiert die Listen. | `name`: Name<br>`params`: Parameter<br>`returnType`: Rückgabetyp<br>`pos`: Position<br>`body`: Rumpf oder `null` | – |
| `MethodSig(String name, List<VJavaCoreAst.Param> params, VJavaCoreAst.TypeRef returnType, VJavaCoreAst.Pos pos)` | Kompatibilitäts-Konstruktor für reine Signaturen. | `name`: Name<br>`params`: Parameter<br>`returnType`: Rückgabetyp<br>`pos`: Position | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean hasBody()` | Prüft, ob die Methode einen Rumpf besitzt. | – | `true` bei Default-Methode bzw. Implementierung | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `List<VJavaCoreAst.Param> params()` | – | – | – | – |
| `VJavaCoreAst.TypeRef returnType()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |
| `List<VJavaCoreAst.Stmt> body()` | – | – | – | – |

## `VJavaCoreAst.ModuleUnit`

```text
static final record VJavaCoreAst.ModuleUnit
```

Übersetzungseinheit eines Moduls.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Modulname (`module a.b` oder aus dem Dateinamen abgeleitet) |
| `sourceFile` | `String` | Quelldatei |
| `imports` | `List<VJavaCoreAst.ImportDecl>` | Importe |
| `decls` | `List<VJavaCoreAst.Decl>` | Deklarationen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ModuleUnit(String name, String sourceFile, List<VJavaCoreAst.ImportDecl> imports, List<VJavaCoreAst.Decl> decls)` | Kopiert die Listen. | `name`: Modulname<br>`sourceFile`: Quelldatei<br>`imports`: Importe<br>`decls`: Deklarationen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `List<VJavaCoreAst.ImportDecl> imports()` | – | – | – | – |
| `List<VJavaCoreAst.Decl> decls()` | – | – | – | – |

## `VJavaCoreAst.Name`

```text
static final record VJavaCoreAst.Name implements VJavaCoreAst.Expr
```

Bezeichner.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Name(String name, VJavaCoreAst.Pos pos)` | – | `name`<br>`pos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.NamedTypeRef`

```text
static final record VJavaCoreAst.NamedTypeRef implements VJavaCoreAst.TypeRef
```

Benannter (optional qualifizierter und parametrisierter) Typ, z. B. `Int` oder `m.Box[Int]`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `qualifier` | `String` | Namensraum-Alias oder `null` |
| `name` | `String` | Typname |
| `args` | `List<VJavaCoreAst.TypeRef>` | Typargumente |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NamedTypeRef(String qualifier, String name, List<VJavaCoreAst.TypeRef> args, VJavaCoreAst.Pos pos)` | Kopiert die Argumentliste. | `qualifier`: Namensraum-Alias<br>`name`: Typname<br>`args`: Typargumente<br>`pos`: Position | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String qualifier()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `List<VJavaCoreAst.TypeRef> args()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.NewtypeDecl`

```text
static final record VJavaCoreAst.NewtypeDecl implements VJavaCoreAst.Decl
```

Nominaler Newtype `newtype Name = Typ`: eigener Typ mit der Laufzeitdarstellung des zugrunde liegenden Typs, Konstruktor `Name(wert)` und Auspacken über `.value` (`#1036`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Typname (zugleich Konstruktorname) |
| `underlying` | `VJavaCoreAst.TypeRef` | zugrunde liegender Typ |
| `exported` | `boolean` | Export-Flag |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NewtypeDecl(String name, VJavaCoreAst.TypeRef underlying, boolean exported, VJavaCoreAst.Pos pos)` | – | `name`<br>`underlying`<br>`exported`<br>`pos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `VJavaCoreAst.TypeRef underlying()` | – | – | – | – |
| `boolean exported()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.NullableTypeRef`

```text
static final record VJavaCoreAst.NullableTypeRef implements VJavaCoreAst.TypeRef
```

Optionaler Typ `T?` (Null-Safety, `#1029`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `inner` | `VJavaCoreAst.TypeRef` | nicht-nullbarer Typ |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NullableTypeRef(VJavaCoreAst.TypeRef inner, VJavaCoreAst.Pos pos)` | – | `inner`<br>`pos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VJavaCoreAst.TypeRef inner()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.NullLit`

```text
static final record VJavaCoreAst.NullLit implements VJavaCoreAst.Expr
```

Null-Literal `null` (Typ `T?`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NullLit(VJavaCoreAst.Pos pos)` | – | `pos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.Param`

```text
static final record VJavaCoreAst.Param
```

Funktions- oder Lambda-Parameter mit optionaler Annotation.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Parametername |
| `type` | `VJavaCoreAst.TypeRef` | Annotation oder `null` |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Param(String name, VJavaCoreAst.TypeRef type, VJavaCoreAst.Pos pos)` | – | `name`<br>`type`<br>`pos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `VJavaCoreAst.TypeRef type()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.Pattern`

```text
static sealed interface VJavaCoreAst.Pattern
```

Muster eines `match`-Zweigs.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VJavaCoreAst.Pos pos()` | Liefert die Quellposition. | – | Position | – |

## `VJavaCoreAst.Pos`

```text
static final record VJavaCoreAst.Pos
```

Quellposition.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sourceFile` | `String` | Quelldatei |
| `line` | `int` | 1-basierte Zeile |
| `column` | `int` | 1-basierte Spalte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Pos(String sourceFile, int line, int column)` | – | `sourceFile`<br>`line`<br>`column` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String sourceFile()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `int column()` | – | – | – | – |

## `VJavaCoreAst.RecordDecl`

```text
static final record VJavaCoreAst.RecordDecl implements VJavaCoreAst.Decl
```

Produkttyp `record Name[T](f: T)` bzw. `struct Name(f: T)`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Typname (zugleich Konstruktorname) |
| `typeParams` | `List<String>` | Typparameter |
| `fields` | `List<VJavaCoreAst.FieldDecl>` | Felder |
| `kind` | `VJavaCoreAst.RecordKind` | Record oder Struct |
| `exported` | `boolean` | Export-Flag |
| `pos` | `VJavaCoreAst.Pos` | Position |
| `typeParamDecls` | `List<VJavaCoreAst.TypeParam>` | Typparameter mit Schranken und Varianz (parallel zu `typeParams`) |
| `derives` | `List<String>` | Traits aus `@derive(...)` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RecordDecl(String name, List<String> typeParams, List<VJavaCoreAst.FieldDecl> fields, VJavaCoreAst.RecordKind kind, boolean exported, VJavaCoreAst.Pos pos, List<VJavaCoreAst.TypeParam> typeParamDecls, List<String> derives)` | Kopiert die Listen. | `name`: Typname<br>`typeParams`: Typparameter<br>`fields`: Felder<br>`kind`: Art<br>`exported`: Export-Flag<br>`pos`: Position<br>`typeParamDecls`: Typparameter mit Schranken<br>`derives` | – |
| `RecordDecl(String name, List<String> typeParams, List<VJavaCoreAst.FieldDecl> fields, VJavaCoreAst.RecordKind kind, boolean exported, VJavaCoreAst.Pos pos, List<VJavaCoreAst.TypeParam> typeParamDecls)` | Konstruktor ohne Derive-Traits. | `name`: name<br>`typeParams`: typeParams<br>`fields`: fields<br>`kind`: kind<br>`exported`: exported<br>`pos`: pos<br>`typeParamDecls`: typeParamDecls | – |
| `RecordDecl(String name, List<String> typeParams, List<VJavaCoreAst.FieldDecl> fields, VJavaCoreAst.RecordKind kind, boolean exported, VJavaCoreAst.Pos pos)` | Kompatibilitäts-Konstruktor ohne Schranken. | `name`: Typname<br>`typeParams`: Typparameter<br>`fields`: Felder<br>`kind`: Art<br>`exported`: Export-Flag<br>`pos`: Position | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VJavaCoreAst.RecordDecl withDerives(List<String> traits)` | Kopie mit `@derive`-Traits (`#1116`). | `traits`: Trait-Namen | Kopie | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `List<String> typeParams()` | – | – | – | – |
| `List<VJavaCoreAst.FieldDecl> fields()` | – | – | – | – |
| `VJavaCoreAst.RecordKind kind()` | – | – | – | – |
| `boolean exported()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |
| `List<VJavaCoreAst.TypeParam> typeParamDecls()` | – | – | – | – |
| `List<String> derives()` | – | – | – | – |

## `VJavaCoreAst.RecordKind`

```text
static final enum VJavaCoreAst.RecordKind
```

Art eines Produkttyps.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RECORD` | Unveränderlicher Value-Record (`record`). |
| `STRUCT` | Veränderlicher Struct (`struct`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCoreAst.RecordKind[] values()` | – | – | – | – |
| `static VJavaCoreAst.RecordKind valueOf(String name)` | – | `name` | – | – |

## `VJavaCoreAst.ReturnStmt`

```text
static final record VJavaCoreAst.ReturnStmt implements VJavaCoreAst.Stmt
```

Rückgabe `return [e]`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `value` | `VJavaCoreAst.Expr` | Wert oder `null` |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReturnStmt(VJavaCoreAst.Expr value, VJavaCoreAst.Pos pos)` | – | `value`<br>`pos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VJavaCoreAst.Expr value()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.SafeFieldAccess`

```text
static final record VJavaCoreAst.SafeFieldAccess implements VJavaCoreAst.Expr
```

Sicherer Feldzugriff `e?.feld`: ergibt `null`, wenn `e` `null` ist.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `target` | `VJavaCoreAst.Expr` | Ziel (optionaler Typ) |
| `field` | `String` | Feldname |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SafeFieldAccess(VJavaCoreAst.Expr target, String field, VJavaCoreAst.Pos pos)` | – | `target`<br>`field`<br>`pos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VJavaCoreAst.Expr target()` | – | – | – | – |
| `String field()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.SelectArm`

```text
static final record VJavaCoreAst.SelectArm
```

Zweig eines `select`: Empfangen oder Senden auf einem Kanal samt Rumpf.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `VJavaCoreAst.SelectKind` | Empfangen oder Senden |
| `channel` | `VJavaCoreAst.Expr` | Kanalausdruck |
| `value` | `VJavaCoreAst.Expr` | zu sendender Wert (nur bei `SelectKind#SEND`, sonst `null`) |
| `bind` | `String` | Name für den empfangenen Wert (`T?`) oder `null` |
| `body` | `List<VJavaCoreAst.Stmt>` | Rumpf |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SelectArm(VJavaCoreAst.SelectKind kind, VJavaCoreAst.Expr channel, VJavaCoreAst.Expr value, String bind, List<VJavaCoreAst.Stmt> body, VJavaCoreAst.Pos pos)` | Kopiert den Rumpf. | `kind`: Art<br>`channel`: Kanal<br>`value`: Wert<br>`bind`: Bindung<br>`body`: Rumpf<br>`pos`: Position | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VJavaCoreAst.SelectKind kind()` | – | – | – | – |
| `VJavaCoreAst.Expr channel()` | – | – | – | – |
| `VJavaCoreAst.Expr value()` | – | – | – | – |
| `String bind()` | – | – | – | – |
| `List<VJavaCoreAst.Stmt> body()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.SelectKind`

```text
static final enum VJavaCoreAst.SelectKind
```

Art eines `select`-Zweigs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RECV` | `recv(ch) [as v]:`. |
| `SEND` | `send(ch, wert):`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCoreAst.SelectKind[] values()` | – | – | – | – |
| `static VJavaCoreAst.SelectKind valueOf(String name)` | – | `name` | – | – |

## `VJavaCoreAst.SelectStmt`

```text
static final record VJavaCoreAst.SelectStmt implements VJavaCoreAst.Stmt
```

Kanal-Multiplexing `select:`: wartet auf den ersten bereiten Zweig (in Deklarationsreihenfolge); mit `else:` wird nie gewartet (`#1032`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `arms` | `List<VJavaCoreAst.SelectArm>` | Zweige |
| `elseBody` | `List<VJavaCoreAst.Stmt>` | Rumpf von `else:` oder `null` |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SelectStmt(List<VJavaCoreAst.SelectArm> arms, List<VJavaCoreAst.Stmt> elseBody, VJavaCoreAst.Pos pos)` | Kopiert die Listen. | `arms`: Zweige<br>`elseBody`: else-Rumpf oder `null`<br>`pos`: Position | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<VJavaCoreAst.SelectArm> arms()` | – | – | – | – |
| `List<VJavaCoreAst.Stmt> elseBody()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.Stmt`

```text
static sealed interface VJavaCoreAst.Stmt
```

Anweisung im Rumpf einer Funktion.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VJavaCoreAst.Pos pos()` | Liefert die Quellposition. | – | Position | – |

## `VJavaCoreAst.StringLit`

```text
static final record VJavaCoreAst.StringLit implements VJavaCoreAst.Expr
```

String-Literal.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `value` | `String` | Wert |
| `constant` | `Object` | vorkompiliertes Objekt eines Quasi-Quotes (`#1117`), sonst `null` |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StringLit(String value, VJavaCoreAst.Pos pos)` | Gewöhnliches String-Literal ohne Quasi-Quote-Konstante. | `value`: Zeichenkette<br>`pos`: Position | – |
| `StringLit(String value, Object constant, VJavaCoreAst.Pos pos)` | – | `value`<br>`constant`<br>`pos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String value()` | – | – | – | – |
| `Object constant()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.TaskScopeStmt`

```text
static final record VJavaCoreAst.TaskScopeStmt implements VJavaCoreAst.Stmt
```

Strukturierte Nebenläufigkeit `task_scope s:`: Kind-Coroutines, die mit `spawn(s, …)` gestartet werden, sind an den lexikalischen Block gebunden (`#1033`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name der Scope-Variablen |
| `body` | `List<VJavaCoreAst.Stmt>` | Rumpf |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TaskScopeStmt(String name, List<VJavaCoreAst.Stmt> body, VJavaCoreAst.Pos pos)` | Kopiert den Rumpf. | `name`: Name<br>`body`: Rumpf<br>`pos`: Position | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `List<VJavaCoreAst.Stmt> body()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.TraitDecl`

```text
static final record VJavaCoreAst.TraitDecl implements VJavaCoreAst.Decl
```

Trait-Deklaration `trait Name:` mit Methodensignaturen; `Self` bezeichnet den Implementierer.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Traitname |
| `methods` | `List<VJavaCoreAst.MethodSig>` | geforderte Methodensignaturen |
| `exported` | `boolean` | Export-Flag |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TraitDecl(String name, List<VJavaCoreAst.MethodSig> methods, boolean exported, VJavaCoreAst.Pos pos)` | Kopiert die Methoden. | `name`: Name<br>`methods`: Signaturen<br>`exported`: Export-Flag<br>`pos`: Position | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `List<VJavaCoreAst.MethodSig> methods()` | – | – | – | – |
| `boolean exported()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.TupleLit`

```text
static final record VJavaCoreAst.TupleLit implements VJavaCoreAst.Expr
```

Tupel-Literal `(a, b, ...)` mit mindestens zwei Komponenten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `items` | `List<VJavaCoreAst.Expr>` | Komponenten |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TupleLit(List<VJavaCoreAst.Expr> items, VJavaCoreAst.Pos pos)` | Kopiert die Komponenten. | `items`: Komponenten<br>`pos`: Position | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<VJavaCoreAst.Expr> items()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.TuplePattern`

```text
static final record VJavaCoreAst.TuplePattern implements VJavaCoreAst.Pattern
```

Tupel-Muster `(p1, p2, ...)`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `items` | `List<VJavaCoreAst.Pattern>` | Untermuster |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TuplePattern(List<VJavaCoreAst.Pattern> items, VJavaCoreAst.Pos pos)` | Kopiert die Untermuster. | `items`: Untermuster<br>`pos`: Position | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<VJavaCoreAst.Pattern> items()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.TupleTypeRef`

```text
static final record VJavaCoreAst.TupleTypeRef implements VJavaCoreAst.TypeRef
```

Tupeltyp `(A, B)` mit mindestens zwei Komponenten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `items` | `List<VJavaCoreAst.TypeRef>` | Komponententypen |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TupleTypeRef(List<VJavaCoreAst.TypeRef> items, VJavaCoreAst.Pos pos)` | Kopiert die Komponenten. | `items`: Komponententypen<br>`pos`: Position | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<VJavaCoreAst.TypeRef> items()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.TypeAliasDecl`

```text
static final record VJavaCoreAst.TypeAliasDecl implements VJavaCoreAst.Decl
```

Transparenter Typ-Alias `typealias Name[T] = Typ` (`#1036`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Aliasname |
| `typeParams` | `List<String>` | Typparameter |
| `target` | `VJavaCoreAst.TypeRef` | aliasierter Typ |
| `exported` | `boolean` | Export-Flag |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TypeAliasDecl(String name, List<String> typeParams, VJavaCoreAst.TypeRef target, boolean exported, VJavaCoreAst.Pos pos)` | Kopiert die Typparameter. | `name`: Name<br>`typeParams`: Typparameter<br>`target`: Ziel<br>`exported`: Export-Flag<br>`pos`: Position | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `List<String> typeParams()` | – | – | – | – |
| `VJavaCoreAst.TypeRef target()` | – | – | – | – |
| `boolean exported()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.TypeParam`

```text
static final record VJavaCoreAst.TypeParam
```

Typparameter mit Trait-Schranken, z. B. `T: Comparable + Clone`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `bounds` | `List<String>` | Namen der Trait-Schranken (konjunktiv) |
| `variance` | `VJavaCoreAst.Variance` | Varianzannotation |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TypeParam(String name, List<String> bounds, VJavaCoreAst.Variance variance, VJavaCoreAst.Pos pos)` | Kopiert die Schranken. | `name`: Name<br>`bounds`: Schranken<br>`variance`: Varianz<br>`pos`: Position | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `List<String> bounds()` | – | – | – | – |
| `VJavaCoreAst.Variance variance()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.TypePattern`

```text
static final record VJavaCoreAst.TypePattern implements VJavaCoreAst.Pattern
```

Typmuster `name: Typ`: trifft, wenn der Laufzeitwert zum Typ gehört (Union-Typen, `#1036`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `type` | `VJavaCoreAst.TypeRef` | Typ |
| `name` | `String` | Name der Bindung |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TypePattern(VJavaCoreAst.TypeRef type, String name, VJavaCoreAst.Pos pos)` | – | `type`<br>`name`<br>`pos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VJavaCoreAst.TypeRef type()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.TypeRef`

```text
static sealed interface VJavaCoreAst.TypeRef
```

Syntaktische Typreferenz aus einer Annotation.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VJavaCoreAst.Pos pos()` | Liefert die Quellposition. | – | Position | – |

## `VJavaCoreAst.Unary`

```text
static final record VJavaCoreAst.Unary implements VJavaCoreAst.Expr
```

Unärer Operator (`-` oder `!`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `op` | `String` | Operator |
| `operand` | `VJavaCoreAst.Expr` | Operand |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Unary(String op, VJavaCoreAst.Expr operand, VJavaCoreAst.Pos pos)` | – | `op`<br>`operand`<br>`pos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String op()` | – | – | – | – |
| `VJavaCoreAst.Expr operand()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.UnionTypeRef`

```text
static final record VJavaCoreAst.UnionTypeRef implements VJavaCoreAst.TypeRef
```

Flacher Union-Typ `A | B | C` (`#1036`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `members` | `List<VJavaCoreAst.TypeRef>` | Mitgliedstypen (mindestens zwei) |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UnionTypeRef(List<VJavaCoreAst.TypeRef> members, VJavaCoreAst.Pos pos)` | Kopiert die Mitglieder. | `members`: Mitgliedstypen<br>`pos`: Position | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<VJavaCoreAst.TypeRef> members()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.UnitLit`

```text
static final record VJavaCoreAst.UnitLit implements VJavaCoreAst.Expr
```

Unit-Literal `()`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UnitLit(VJavaCoreAst.Pos pos)` | – | `pos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.Variance`

```text
static final enum VJavaCoreAst.Variance
```

Varianzannotation eines Typparameters (`+T`, `-T`); wird erfasst, aber nicht erzwungen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INVARIANT` | Keine Annotation. |
| `COVARIANT` | `+T`. |
| `CONTRAVARIANT` | `-T`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCoreAst.Variance[] values()` | – | – | – | – |
| `static VJavaCoreAst.Variance valueOf(String name)` | – | `name` | – | – |

## `VJavaCoreAst.VariantDecl`

```text
static final record VJavaCoreAst.VariantDecl
```

Variante eines Summen-Enums, z. B. `Some(value: T)` oder `None`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Variantenname |
| `fields` | `List<VJavaCoreAst.FieldDecl>` | Nutzdatenfelder |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VariantDecl(String name, List<VJavaCoreAst.FieldDecl> fields, VJavaCoreAst.Pos pos)` | Kopiert die Felder. | `name`: Variantenname<br>`fields`: Felder<br>`pos`: Position | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `List<VJavaCoreAst.FieldDecl> fields()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.WhileStmt`

```text
static final record VJavaCoreAst.WhileStmt implements VJavaCoreAst.Stmt
```

Schleife `while c:`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `condition` | `VJavaCoreAst.Expr` | Bedingung |
| `body` | `List<VJavaCoreAst.Stmt>` | Rumpf |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WhileStmt(VJavaCoreAst.Expr condition, List<VJavaCoreAst.Stmt> body, VJavaCoreAst.Pos pos)` | Kopiert den Rumpf. | `condition`: Bedingung<br>`body`: Rumpf<br>`pos`: Position | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VJavaCoreAst.Expr condition()` | – | – | – | – |
| `List<VJavaCoreAst.Stmt> body()` | – | – | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreAst.WildcardPattern`

```text
static final record VJavaCoreAst.WildcardPattern implements VJavaCoreAst.Pattern
```

Platzhalter `_`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `pos` | `VJavaCoreAst.Pos` | Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WildcardPattern(VJavaCoreAst.Pos pos)` | – | `pos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VJavaCoreAst.Pos pos()` | – | – | – | – |

## `VJavaCoreInterpreter`

```text
final class VJavaCoreInterpreter
```

Ausführungsschicht der vJava-Kernsprache: übersetzt typgeprüfte Module in slot-adressierte Ausdrucksbäume und flache Op-Arrays und führt sie aus (`#1023`, `#1025`). Stackless-Coroutine-Compiler: Jeder Funktionsrumpf wird in ein flaches Op-Array mit Sprungzielen übersetzt (strukturierte Kontrollflüsse werden zu `JUMP`/`JUMP_FALSE`). Ein `await` ist ein eigener `AWAIT`-Op und damit ein Zustand der State-Machine: Beim Suspendieren werden nur Programmzähler und Slot-Array im `CoroutineScheduler.Coroutine`-Frame gehalten, nicht der Java-Stack. Fortgesetzt wird durch `CoroutineScheduler#update(double)` auf dem aufrufenden Thread, ohne OS-Threads. Closures (`#1031`): Eine Variable, die eine verschachtelte Funktion oder ein Lambda einfängt, liegt in einer `Cell` statt direkt im Slot. Jede Ausführung ihrer Deklaration erzeugt eine neue Cell (so bekommt jede Schleifeniteration eigene Upvalues); beim Erzeugen der Closure werden die Cells (nicht die Werte) in deren Upvalue-Array kopiert. Alle Closures desselben Aufrufs teilen sich daher denselben Capture-Cell-Zustand, und der Zustand überlebt das Verlassen des erzeugenden Scopes oder Aufrufs. Endrekursion (`#1035`): Aufrufe in Endposition einer `@tailrec`-Funktion liefern einen Marker mit den neuen Argumenten; `RETURN` kopiert sie in die Parameter-Slots und springt auf den Anfang.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `UNIT` | `Object` | – | Laufzeitwert des Typs `Unit`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCoreInterpreter fromSource(String sourceFile, String source)` | Parst, linkt, prüft und übersetzt eine einzelne Quelle. | `sourceFile`: Quelldatei<br>`source`: Quelltext | Interpreter | `VJavaDiagnostic.CompilationFailure`: bei Typ- oder Linkfehlern |
| `static VJavaCoreInterpreter fromUnits(List<VJavaCoreAst.ModuleUnit> units)` | Linkt, prüft und übersetzt mehrere Moduleinheiten. | `units`: Moduleinheiten | Interpreter | `VJavaDiagnostic.CompilationFailure`: bei Typ- oder Linkfehlern |
| `static VJavaCoreInterpreter fromChecked(VJavaTypeChecker.Result checked)` | Übersetzt ein fehlerfrei typgeprüftes Programm. | `checked`: Prüfergebnis | Interpreter (Modulkonstanten sind initialisiert) | `VJavaDiagnostic.CompilationFailure`: wenn das Prüfergebnis Fehler enthält |
| `Object call(String module, String function, Object... args)` | Ruft eine Top-Level-Funktion synchron auf. `async def`-Funktionen liefern eine noch nicht gestartete `CoroutineScheduler.Coroutine`. | `module`: Modulname<br>`function`: Funktionsname<br>`args`: Argumente (`Long` für Int, `Double` für Float, …) | Rückgabewert | `ScriptExecutionException`: bei unbekannter Funktion oder Laufzeitfehlern |
| `Object global(String module, String name)` | Liefert den aktuellen Wert eines Top-Level-Symbols. | `module`: Modulname<br>`name`: Symbolname | Wert | `ScriptExecutionException`: bei unbekanntem Symbol |
| `Object invoke(Object callee, Object... args)` | Ruft einen aufrufbaren Laufzeitwert (Funktion, Lambda, Konstruktor, Builtin) auf. | `callee`: aufrufbarer Wert<br>`args`: Argumente | Ergebnis | `ScriptExecutionException`: wenn `callee` nicht aufrufbar ist |
| `List<String> output()` | Liefert die Ausgaben von `print`. | – | unveränderliche Kopie | – |
| `long[] traceSnapshot()` | Liefert die von `trace(Int)` protokollierten Werte in Aufrufreihenfolge. | – | Kopie des Protokolls | – |
| `void clearTrace()` | Leert das `trace`-Protokoll, ohne den Puffer freizugeben. | – | – | – |
| `String toString()` | – | – | – | – |

## `VJavaCoreParser`

```text
final class VJavaCoreParser
```

Parser der getypten vJava-Kernsprache (`#1022`–`#1026`). Baut auf `VJavaLexer` auf: Zeilen, Einrückung (`INDENT`/`DEDENT`) und Kommentare kommen unverändert aus der bestehenden Pipeline; jede logische Zeile wird anschließend mit einem kleinen Ausdrucks-Tokenizer zerlegt. Blöcke entstehen wie in VN-Skripten durch Einrückung nach einem `:`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TOP_LEVEL_KEYWORDS` | `Set<String>` | – | Schlüsselwörter, mit denen eine Kerndeklaration auf Top-Level-Ebene einer `.vjava`-Datei beginnt. |
| `ANNOTATIONS` | `Set<String>` | – | Erlaubte Annotationen vor einer `def` (ohne `@`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isAnnotationKeyword(String keyword)` | Prüft, ob ein Schlüsselwort eine bekannte Annotation (`@tailrec`, `@inline`, `@pure`) einleitet. | `keyword`: erstes Wort einer Zeile | `true` bei `@name` mit bekanntem Namen | – |
| `static VJavaCoreAst.ModuleUnit parse(String sourceFile, String source)` | Parst eine eigenständige Kernsprach-Quelle. | `sourceFile`: Quelldatei (bestimmt den Standard-Modulnamen)<br>`source`: Quelltext | Übersetzungseinheit | `VJavaParseException`: bei Syntaxfehlern |
| `static VJavaCoreAst.ModuleUnit parse(String sourceFile, String source, int firstLine)` | Parst eine Kernsprach-Quelle, deren erste Zeile in der Originaldatei bei `firstLine` liegt. | `sourceFile`: Quelldatei<br>`source`: Quelltext<br>`firstLine`: 1-basierte Zeilennummer der ersten Quellzeile | Übersetzungseinheit | `VJavaParseException`: bei Syntaxfehlern |
| `static VJavaCoreAst.ModuleUnit parseScriptFile(VJavaAst.ScriptFileAst scriptFile)` | Fasst alle Kerndeklarationen einer geparsten `.vjava`-Datei zu einer Moduleinheit zusammen. | `scriptFile`: geparste Skriptdatei | Moduleinheit (ggf. ohne Deklarationen) | `VJavaParseException`: bei Syntaxfehlern |
| `static String defaultModuleName(String sourceFile)` | Leitet den Standard-Modulnamen aus dem Dateinamen ab (`scripts/combat.vjava → combat`). | `sourceFile`: Quelldatei | Modulname | – |

## `VJavaCstNodes`

```text
final class VJavaCstNodes
```

Typisierte AST-Fassaden über dem verlustfreien vJava-CST (`#5223`, `#5226`). Jede Fassade kapselt einen `SyntaxNode` und bietet Zugriffsmethoden für die in der Grammatik benannten Kinder. Fehlende (z. B. in halbfertigem Code) Kinder liefern `null` bzw. leere Listen. Knotenkategorien sind `sealed interface`s mit `cast`. GENERIERT aus vjava.ungram durch VJavaGrammarCodegen — nicht von Hand bearbeiten (./gradlew generateVJavaGrammar).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.AstNode cast(SyntaxNode node)` | Wandelt einen beliebigen Knoten in seine konkrete Fassade um. | `node`: Knoten oder `null` | Fassade oder `null` | – |

## `VJavaCstNodes.Arg`

```text
static final class VJavaCstNodes.Arg implements VJavaCstNodes.AstNode
```

Fassade für `Arg`: (Name '=')? Expr .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.Arg cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#ARG` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.Name name()` | Liefert das 1. Kind der Art `Name`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `VJavaCstNodes.Expr expr()` | Liefert das 1. Kind der Art `Expr`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `SyntaxToken eq()` | Liefert das erste direkte Token '=' . | – | Token oder `null` | – |

## `VJavaCstNodes.ArgList`

```text
static final class VJavaCstNodes.ArgList implements VJavaCstNodes.AstNode
```

Fassade für `ArgList`: '(' (Arg (',' Arg)\*)? ')' .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.ArgList cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#ARG_LIST` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.Arg arg()` | Liefert das 1. Kind der Art `Arg`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `List<VJavaCstNodes.Arg> args()` | Liefert alle direkten Kinder der Art `Arg`. | – | Fassaden in Quellreihenfolge | – |
| `SyntaxToken lParen()` | Liefert das erste direkte Token '(' . | – | Token oder `null` | – |
| `SyntaxToken comma()` | Liefert das erste direkte Token ',' . | – | Token oder `null` | – |
| `SyntaxToken rParen()` | Liefert das erste direkte Token ')' . | – | Token oder `null` | – |

## `VJavaCstNodes.AssignStmt`

```text
static final class VJavaCstNodes.AssignStmt implements VJavaCstNodes.Item
```

Fassade für `AssignStmt`: '$'? target:Expr '=' value:Expr (':' Block?)? .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.AssignStmt cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#ASSIGN_STMT` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.Expr target()` | Liefert das 1. Kind der Art `Expr` (Label `target`). | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `VJavaCstNodes.Expr value()` | Liefert das 2. Kind der Art `Expr` (Label `value`). | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `VJavaCstNodes.Block block()` | Liefert das 1. Kind der Art `Block`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `SyntaxToken dollar()` | Liefert das erste direkte Token '$' . | – | Token oder `null` | – |
| `SyntaxToken eq()` | Liefert das erste direkte Token '=' . | – | Token oder `null` | – |
| `SyntaxToken colon()` | Liefert das erste direkte Token ':' . | – | Token oder `null` | – |

## `VJavaCstNodes.AstNode`

```text
static interface VJavaCstNodes.AstNode
```

Gemeinsamer Vertrag aller Fassaden.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SyntaxNode syntax()` | Liefert den gekapselten CST-Knoten. | – | Knoten | – |
| `String text()` | Liefert den exakten Quelltext des Knotens inklusive Trivia. | – | Quelltext | – |

## `VJavaCstNodes.BinExpr`

```text
static final class VJavaCstNodes.BinExpr implements VJavaCstNodes.Expr
```

Fassade für `BinExpr`: lhs:Expr op:('||' | '&amp;&amp;' | '==' | '!=' | '&lt;' | '&lt;=' | '&gt;' | '&gt;=' | '+' | '-' | '\*' | '/' | '%') rhs:Expr .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.BinExpr cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#BIN_EXPR` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.Expr lhs()` | Liefert das 1. Kind der Art `Expr` (Label `lhs`). | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `VJavaCstNodes.Expr rhs()` | Liefert das 2. Kind der Art `Expr` (Label `rhs`). | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `SyntaxToken op()` | Liefert das erste direkte Token '\|\|' , '&amp;&amp;' , '==' , '!=' , '&lt;' , '&lt;=' , '&gt;' , '&gt;=' , '+' , '-' , '\*' , '/' , '%' (Label `op`). | – | Token oder `null` | – |

## `VJavaCstNodes.Block`

```text
static final class VJavaCstNodes.Block implements VJavaCstNodes.AstNode
```

Fassade für `Block`: Item\* .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.Block cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#BLOCK` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `List<VJavaCstNodes.Item> items()` | Liefert alle direkten Kinder der Art `Item`. | – | Fassaden in Quellreihenfolge | – |

## `VJavaCstNodes.CallExpr`

```text
static final class VJavaCstNodes.CallExpr implements VJavaCstNodes.Expr
```

Fassade für `CallExpr`: Expr ArgList .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.CallExpr cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#CALL_EXPR` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.Expr expr()` | Liefert das 1. Kind der Art `Expr`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `VJavaCstNodes.ArgList argList()` | Liefert das 1. Kind der Art `ArgList`. | – | Fassade oder `null`, wenn das Kind fehlt | – |

## `VJavaCstNodes.CallStmt`

```text
static final class VJavaCstNodes.CallStmt implements VJavaCstNodes.Item
```

Fassade für `CallStmt`: 'call' Name ArgList? .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.CallStmt cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#CALL_STMT` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.Name name()` | Liefert das 1. Kind der Art `Name`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `VJavaCstNodes.ArgList argList()` | Liefert das 1. Kind der Art `ArgList`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `SyntaxToken callKw()` | Liefert das erste direkte Token 'call' . | – | Token oder `null` | – |

## `VJavaCstNodes.ChoiceAction`

```text
static final class VJavaCstNodes.ChoiceAction implements VJavaCstNodes.AstNode
```

Fassade für `ChoiceAction`: '-&gt;' Item .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.ChoiceAction cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#CHOICE_ACTION` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.Item item()` | Liefert das 1. Kind der Art `Item`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `SyntaxToken thinArrow()` | Liefert das erste direkte Token '-&gt;' . | – | Token oder `null` | – |

## `VJavaCstNodes.CommandStmt`

```text
static final class VJavaCstNodes.CommandStmt implements VJavaCstNodes.Item
```

Fassade für `CommandStmt`: '$'? (Expr | Keyword) (Expr | Keyword | '=')\* (':' Block?)? .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.CommandStmt cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#COMMAND_STMT` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.Expr expr()` | Liefert das 1. Kind der Art `Expr`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `List<VJavaCstNodes.Expr> exprs()` | Liefert alle direkten Kinder der Art `Expr`. | – | Fassaden in Quellreihenfolge | – |
| `VJavaCstNodes.Keyword keyword()` | Liefert das 1. Kind der Art `Keyword`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `List<VJavaCstNodes.Keyword> keywords()` | Liefert alle direkten Kinder der Art `Keyword`. | – | Fassaden in Quellreihenfolge | – |
| `VJavaCstNodes.Block block()` | Liefert das 1. Kind der Art `Block`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `SyntaxToken dollar()` | Liefert das erste direkte Token '$' . | – | Token oder `null` | – |
| `SyntaxToken eq()` | Liefert das erste direkte Token '=' . | – | Token oder `null` | – |
| `SyntaxToken colon()` | Liefert das erste direkte Token ':' . | – | Token oder `null` | – |

## `VJavaCstNodes.DefineDecl`

```text
static final class VJavaCstNodes.DefineDecl implements VJavaCstNodes.Item
```

Fassade für `DefineDecl`: ('define' | 'default') Path '=' Expr .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.DefineDecl cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#DEFINE_DECL` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.Path path()` | Liefert das 1. Kind der Art `Path`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `VJavaCstNodes.Expr expr()` | Liefert das 1. Kind der Art `Expr`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `SyntaxToken defineKw()` | Liefert das erste direkte Token 'define' . | – | Token oder `null` | – |
| `SyntaxToken defaultKw()` | Liefert das erste direkte Token 'default' . | – | Token oder `null` | – |
| `SyntaxToken eq()` | Liefert das erste direkte Token '=' . | – | Token oder `null` | – |

## `VJavaCstNodes.ElifClause`

```text
static final class VJavaCstNodes.ElifClause implements VJavaCstNodes.AstNode
```

Fassade für `ElifClause`: 'elif' Expr ':' Block? .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.ElifClause cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#ELIF_CLAUSE` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.Expr expr()` | Liefert das 1. Kind der Art `Expr`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `VJavaCstNodes.Block block()` | Liefert das 1. Kind der Art `Block`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `SyntaxToken elifKw()` | Liefert das erste direkte Token 'elif' . | – | Token oder `null` | – |
| `SyntaxToken colon()` | Liefert das erste direkte Token ':' . | – | Token oder `null` | – |

## `VJavaCstNodes.ElseClause`

```text
static final class VJavaCstNodes.ElseClause implements VJavaCstNodes.AstNode
```

Fassade für `ElseClause`: 'else' ':' Block? .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.ElseClause cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#ELSE_CLAUSE` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.Block block()` | Liefert das 1. Kind der Art `Block`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `SyntaxToken elseKw()` | Liefert das erste direkte Token 'else' . | – | Token oder `null` | – |
| `SyntaxToken colon()` | Liefert das erste direkte Token ':' . | – | Token oder `null` | – |

## `VJavaCstNodes.EnumDecl`

```text
static final class VJavaCstNodes.EnumDecl implements VJavaCstNodes.Item
```

Fassade für `EnumDecl`: ('pub' | 'export')? 'sealed'? 'enum' Name TypeParamList? ':' Block? .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.EnumDecl cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#ENUM_DECL` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.Name name()` | Liefert das 1. Kind der Art `Name`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `VJavaCstNodes.TypeParamList typeParamList()` | Liefert das 1. Kind der Art `TypeParamList`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `VJavaCstNodes.Block block()` | Liefert das 1. Kind der Art `Block`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `SyntaxToken pubKw()` | Liefert das erste direkte Token 'pub' . | – | Token oder `null` | – |
| `SyntaxToken exportKw()` | Liefert das erste direkte Token 'export' . | – | Token oder `null` | – |
| `SyntaxToken sealedKw()` | Liefert das erste direkte Token 'sealed' . | – | Token oder `null` | – |
| `SyntaxToken enumKw()` | Liefert das erste direkte Token 'enum' . | – | Token oder `null` | – |
| `SyntaxToken colon()` | Liefert das erste direkte Token ':' . | – | Token oder `null` | – |

## `VJavaCstNodes.EnumVariant`

```text
static final class VJavaCstNodes.EnumVariant implements VJavaCstNodes.Item
```

Fassade für `EnumVariant`: Name ParamList? .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.EnumVariant cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#ENUM_VARIANT` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.Name name()` | Liefert das 1. Kind der Art `Name`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `VJavaCstNodes.ParamList paramList()` | Liefert das 1. Kind der Art `ParamList`. | – | Fassade oder `null`, wenn das Kind fehlt | – |

## `VJavaCstNodes.ErrorNode`

```text
static final class VJavaCstNodes.ErrorNode implements VJavaCstNodes.AstNode
```

Fassade für Fehlerknoten (`VJavaSyntaxKind#ERROR`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.ErrorNode cast(SyntaxNode node)` | Wandelt einen Fehlerknoten in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `boolean isMissing()` | Prüft, ob der Fehlerknoten ein fehlendes Element markiert (keine Kinder). | – | `true` bei fehlendem Element | – |

## `VJavaCstNodes.ExportDecl`

```text
static final class VJavaCstNodes.ExportDecl implements VJavaCstNodes.Item
```

Fassade für `ExportDecl`: 'export' Name (',' Name)\* .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.ExportDecl cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#EXPORT_DECL` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.Name name()` | Liefert das 1. Kind der Art `Name`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `List<VJavaCstNodes.Name> names()` | Liefert alle direkten Kinder der Art `Name`. | – | Fassaden in Quellreihenfolge | – |
| `SyntaxToken exportKw()` | Liefert das erste direkte Token 'export' . | – | Token oder `null` | – |
| `SyntaxToken comma()` | Liefert das erste direkte Token ',' . | – | Token oder `null` | – |

## `VJavaCstNodes.Expr`

```text
static sealed interface VJavaCstNodes.Expr extends VJavaCstNodes.AstNode
```

Knotenkategorie `Expr`: Literal | NameRef | ParenExpr | ListExpr | CallExpr | FieldExpr | IndexExpr | BinExpr | PrefixExpr | IfExpr | MatchExpr | LambdaExpr .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.Expr cast(SyntaxNode node)` | Wandelt einen Knoten in ein Kategorie-Mitglied um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht zur Kategorie gehört | – |

## `VJavaCstNodes.FieldExpr`

```text
static final class VJavaCstNodes.FieldExpr implements VJavaCstNodes.Expr
```

Fassade für `FieldExpr`: Expr '.' Name .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.FieldExpr cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#FIELD_EXPR` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.Expr expr()` | Liefert das 1. Kind der Art `Expr`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `VJavaCstNodes.Name name()` | Liefert das 1. Kind der Art `Name`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `SyntaxToken dot()` | Liefert das erste direkte Token '.' . | – | Token oder `null` | – |

## `VJavaCstNodes.FnDecl`

```text
static final class VJavaCstNodes.FnDecl implements VJavaCstNodes.Item
```

Fassade für `FnDecl`: ('pub' | 'export')? 'async'? 'def' Name TypeParamList? ParamList RetType? ('=' Expr)? (':' Block?)? .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.FnDecl cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#FN_DECL` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.Name name()` | Liefert das 1. Kind der Art `Name`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `VJavaCstNodes.TypeParamList typeParamList()` | Liefert das 1. Kind der Art `TypeParamList`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `VJavaCstNodes.ParamList paramList()` | Liefert das 1. Kind der Art `ParamList`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `VJavaCstNodes.RetType retType()` | Liefert das 1. Kind der Art `RetType`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `VJavaCstNodes.Expr expr()` | Liefert das 1. Kind der Art `Expr`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `VJavaCstNodes.Block block()` | Liefert das 1. Kind der Art `Block`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `SyntaxToken pubKw()` | Liefert das erste direkte Token 'pub' . | – | Token oder `null` | – |
| `SyntaxToken exportKw()` | Liefert das erste direkte Token 'export' . | – | Token oder `null` | – |
| `SyntaxToken asyncKw()` | Liefert das erste direkte Token 'async' . | – | Token oder `null` | – |
| `SyntaxToken defKw()` | Liefert das erste direkte Token 'def' . | – | Token oder `null` | – |
| `SyntaxToken eq()` | Liefert das erste direkte Token '=' . | – | Token oder `null` | – |
| `SyntaxToken colon()` | Liefert das erste direkte Token ':' . | – | Token oder `null` | – |

## `VJavaCstNodes.FnType`

```text
static final class VJavaCstNodes.FnType implements VJavaCstNodes.TypeRef
```

Fassade für `FnType`: '(' (TypeRef (',' TypeRef)\*)? ')' '-&gt;' TypeRef .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.FnType cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#FN_TYPE` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.TypeRef typeRef()` | Liefert das 1. Kind der Art `TypeRef`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `VJavaCstNodes.TypeRef typeRef2()` | Liefert das 2. Kind der Art `TypeRef`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `List<VJavaCstNodes.TypeRef> typeRefs()` | Liefert alle direkten Kinder der Art `TypeRef`. | – | Fassaden in Quellreihenfolge | – |
| `SyntaxToken lParen()` | Liefert das erste direkte Token '(' . | – | Token oder `null` | – |
| `SyntaxToken comma()` | Liefert das erste direkte Token ',' . | – | Token oder `null` | – |
| `SyntaxToken rParen()` | Liefert das erste direkte Token ')' . | – | Token oder `null` | – |
| `SyntaxToken thinArrow()` | Liefert das erste direkte Token '-&gt;' . | – | Token oder `null` | – |

## `VJavaCstNodes.FromImportDecl`

```text
static final class VJavaCstNodes.FromImportDecl implements VJavaCstNodes.Item
```

Fassade für `FromImportDecl`: 'from' Path 'import' ImportItem (',' ImportItem)\* .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.FromImportDecl cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#FROM_IMPORT_DECL` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.Path path()` | Liefert das 1. Kind der Art `Path`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `VJavaCstNodes.ImportItem importItem()` | Liefert das 1. Kind der Art `ImportItem`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `List<VJavaCstNodes.ImportItem> importItems()` | Liefert alle direkten Kinder der Art `ImportItem`. | – | Fassaden in Quellreihenfolge | – |
| `SyntaxToken fromKw()` | Liefert das erste direkte Token 'from' . | – | Token oder `null` | – |
| `SyntaxToken importKw()` | Liefert das erste direkte Token 'import' . | – | Token oder `null` | – |
| `SyntaxToken comma()` | Liefert das erste direkte Token ',' . | – | Token oder `null` | – |

## `VJavaCstNodes.IfExpr`

```text
static final class VJavaCstNodes.IfExpr implements VJavaCstNodes.Expr
```

Fassade für `IfExpr`: 'if' cond:Expr 'then' then:Expr 'else' otherwise:Expr .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.IfExpr cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#IF_EXPR` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.Expr cond()` | Liefert das 1. Kind der Art `Expr` (Label `cond`). | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `VJavaCstNodes.Expr then()` | Liefert das 2. Kind der Art `Expr` (Label `then`). | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `VJavaCstNodes.Expr otherwise()` | Liefert das 3. Kind der Art `Expr` (Label `otherwise`). | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `SyntaxToken ifKw()` | Liefert das erste direkte Token 'if' . | – | Token oder `null` | – |
| `SyntaxToken thenKw()` | Liefert das erste direkte Token 'then' . | – | Token oder `null` | – |
| `SyntaxToken elseKw()` | Liefert das erste direkte Token 'else' . | – | Token oder `null` | – |

## `VJavaCstNodes.IfStmt`

```text
static final class VJavaCstNodes.IfStmt implements VJavaCstNodes.Item
```

Fassade für `IfStmt`: 'if' Expr ':' Block? ElifClause\* ElseClause? .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.IfStmt cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#IF_STMT` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.Expr expr()` | Liefert das 1. Kind der Art `Expr`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `VJavaCstNodes.Block block()` | Liefert das 1. Kind der Art `Block`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `List<VJavaCstNodes.ElifClause> elifClauses()` | Liefert alle direkten Kinder der Art `ElifClause`. | – | Fassaden in Quellreihenfolge | – |
| `VJavaCstNodes.ElseClause elseClause()` | Liefert das 1. Kind der Art `ElseClause`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `SyntaxToken ifKw()` | Liefert das erste direkte Token 'if' . | – | Token oder `null` | – |
| `SyntaxToken colon()` | Liefert das erste direkte Token ':' . | – | Token oder `null` | – |

## `VJavaCstNodes.ImportDecl`

```text
static final class VJavaCstNodes.ImportDecl implements VJavaCstNodes.Item
```

Fassade für `ImportDecl`: 'import' Path ('as' alias:Name)? .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.ImportDecl cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#IMPORT_DECL` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.Path path()` | Liefert das 1. Kind der Art `Path`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `VJavaCstNodes.Name alias()` | Liefert das 1. Kind der Art `Name` (Label `alias`). | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `SyntaxToken importKw()` | Liefert das erste direkte Token 'import' . | – | Token oder `null` | – |
| `SyntaxToken asKw()` | Liefert das erste direkte Token 'as' . | – | Token oder `null` | – |

## `VJavaCstNodes.ImportItem`

```text
static final class VJavaCstNodes.ImportItem implements VJavaCstNodes.AstNode
```

Fassade für `ImportItem`: Name ('as' alias:Name)? .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.ImportItem cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#IMPORT_ITEM` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.Name name()` | Liefert das 1. Kind der Art `Name`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `VJavaCstNodes.Name alias()` | Liefert das 2. Kind der Art `Name` (Label `alias`). | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `SyntaxToken asKw()` | Liefert das erste direkte Token 'as' . | – | Token oder `null` | – |

## `VJavaCstNodes.IndexExpr`

```text
static final class VJavaCstNodes.IndexExpr implements VJavaCstNodes.Expr
```

Fassade für `IndexExpr`: base:Expr '\[' index:Expr '\]' .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.IndexExpr cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#INDEX_EXPR` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.Expr base()` | Liefert das 1. Kind der Art `Expr` (Label `base`). | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `VJavaCstNodes.Expr index()` | Liefert das 2. Kind der Art `Expr` (Label `index`). | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `SyntaxToken lBrack()` | Liefert das erste direkte Token '\[' . | – | Token oder `null` | – |
| `SyntaxToken rBrack()` | Liefert das erste direkte Token '\]' . | – | Token oder `null` | – |

## `VJavaCstNodes.Item`

```text
static sealed interface VJavaCstNodes.Item extends VJavaCstNodes.AstNode
```

Knotenkategorie `Item`: ModuleDecl | ImportDecl | JavaImportDecl | FromImportDecl | ExportDecl | FnDecl | RecordDecl | EnumDecl | LetStmt | AssignStmt | DefineDecl | LabelDecl | MenuStmt | IfStmt | WhileStmt | JumpStmt | CallStmt | ReturnStmt | SayStmt | JavaBlockStmt | MatchArm | EnumVariant | CommandStmt .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.Item cast(SyntaxNode node)` | Wandelt einen Knoten in ein Kategorie-Mitglied um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht zur Kategorie gehört | – |

## `VJavaCstNodes.JavaBlockStmt`

```text
static final class VJavaCstNodes.JavaBlockStmt implements VJavaCstNodes.Item
```

Fassade für `JavaBlockStmt`: JavaDescription? 'java\_block'? .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.JavaBlockStmt cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#JAVA_BLOCK_STMT` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.JavaDescription javaDescription()` | Liefert das 1. Kind der Art `JavaDescription`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `SyntaxToken javaBlock()` | Liefert das erste direkte Token 'java\_block' . | – | Token oder `null` | – |

## `VJavaCstNodes.JavaDescription`

```text
static final class VJavaCstNodes.JavaDescription implements VJavaCstNodes.AstNode
```

Fassade für `JavaDescription`: '::' 'ident'\* .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.JavaDescription cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#JAVA_DESCRIPTION` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `SyntaxToken colon2()` | Liefert das erste direkte Token '::' . | – | Token oder `null` | – |
| `SyntaxToken ident()` | Liefert das erste direkte Token 'ident' . | – | Token oder `null` | – |

## `VJavaCstNodes.JavaImportDecl`

```text
static final class VJavaCstNodes.JavaImportDecl implements VJavaCstNodes.Item
```

Fassade für `JavaImportDecl`: '&#64;' 'ident' 'import' '&#123;' (Path (',' Path)\*)? '&#125;' .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.JavaImportDecl cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#JAVA_IMPORT_DECL` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.Path path()` | Liefert das 1. Kind der Art `Path`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `List<VJavaCstNodes.Path> paths()` | Liefert alle direkten Kinder der Art `Path`. | – | Fassaden in Quellreihenfolge | – |
| `SyntaxToken at()` | Liefert das erste direkte Token '&#64;' . | – | Token oder `null` | – |
| `SyntaxToken ident()` | Liefert das erste direkte Token 'ident' . | – | Token oder `null` | – |
| `SyntaxToken importKw()` | Liefert das erste direkte Token 'import' . | – | Token oder `null` | – |
| `SyntaxToken lCurly()` | Liefert das erste direkte Token '&#123;' . | – | Token oder `null` | – |
| `SyntaxToken comma()` | Liefert das erste direkte Token ',' . | – | Token oder `null` | – |
| `SyntaxToken rCurly()` | Liefert das erste direkte Token '&#125;' . | – | Token oder `null` | – |

## `VJavaCstNodes.JumpStmt`

```text
static final class VJavaCstNodes.JumpStmt implements VJavaCstNodes.Item
```

Fassade für `JumpStmt`: 'jump' Name .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.JumpStmt cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#JUMP_STMT` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.Name name()` | Liefert das 1. Kind der Art `Name`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `SyntaxToken jumpKw()` | Liefert das erste direkte Token 'jump' . | – | Token oder `null` | – |

## `VJavaCstNodes.Keyword`

```text
static final class VJavaCstNodes.Keyword implements VJavaCstNodes.AstNode
```

Fassade für `Keyword`: 'module' | 'import' | 'from' | 'export' | 'pub' | 'async' | 'def' | 'record' | 'struct' | 'enum' | 'sealed' | 'let' | 'var' | 'define' | 'default' | 'label' | 'menu' | 'elif' | 'else' | 'while' | 'jump' | 'call' | 'return' | 'then' | 'as' .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.Keyword cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#KEYWORD` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `SyntaxToken moduleKw()` | Liefert das erste direkte Token 'module' . | – | Token oder `null` | – |
| `SyntaxToken importKw()` | Liefert das erste direkte Token 'import' . | – | Token oder `null` | – |
| `SyntaxToken fromKw()` | Liefert das erste direkte Token 'from' . | – | Token oder `null` | – |
| `SyntaxToken exportKw()` | Liefert das erste direkte Token 'export' . | – | Token oder `null` | – |
| `SyntaxToken pubKw()` | Liefert das erste direkte Token 'pub' . | – | Token oder `null` | – |
| `SyntaxToken asyncKw()` | Liefert das erste direkte Token 'async' . | – | Token oder `null` | – |
| `SyntaxToken defKw()` | Liefert das erste direkte Token 'def' . | – | Token oder `null` | – |
| `SyntaxToken recordKw()` | Liefert das erste direkte Token 'record' . | – | Token oder `null` | – |
| `SyntaxToken structKw()` | Liefert das erste direkte Token 'struct' . | – | Token oder `null` | – |
| `SyntaxToken enumKw()` | Liefert das erste direkte Token 'enum' . | – | Token oder `null` | – |
| `SyntaxToken sealedKw()` | Liefert das erste direkte Token 'sealed' . | – | Token oder `null` | – |
| `SyntaxToken letKw()` | Liefert das erste direkte Token 'let' . | – | Token oder `null` | – |
| `SyntaxToken varKw()` | Liefert das erste direkte Token 'var' . | – | Token oder `null` | – |
| `SyntaxToken defineKw()` | Liefert das erste direkte Token 'define' . | – | Token oder `null` | – |
| `SyntaxToken defaultKw()` | Liefert das erste direkte Token 'default' . | – | Token oder `null` | – |
| `SyntaxToken labelKw()` | Liefert das erste direkte Token 'label' . | – | Token oder `null` | – |
| `SyntaxToken menuKw()` | Liefert das erste direkte Token 'menu' . | – | Token oder `null` | – |
| `SyntaxToken elifKw()` | Liefert das erste direkte Token 'elif' . | – | Token oder `null` | – |
| `SyntaxToken elseKw()` | Liefert das erste direkte Token 'else' . | – | Token oder `null` | – |
| `SyntaxToken whileKw()` | Liefert das erste direkte Token 'while' . | – | Token oder `null` | – |
| `SyntaxToken jumpKw()` | Liefert das erste direkte Token 'jump' . | – | Token oder `null` | – |
| `SyntaxToken callKw()` | Liefert das erste direkte Token 'call' . | – | Token oder `null` | – |
| `SyntaxToken returnKw()` | Liefert das erste direkte Token 'return' . | – | Token oder `null` | – |
| `SyntaxToken thenKw()` | Liefert das erste direkte Token 'then' . | – | Token oder `null` | – |
| `SyntaxToken asKw()` | Liefert das erste direkte Token 'as' . | – | Token oder `null` | – |

## `VJavaCstNodes.LabelDecl`

```text
static final class VJavaCstNodes.LabelDecl implements VJavaCstNodes.Item
```

Fassade für `LabelDecl`: 'label' Name ParamList? ':' Block? .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.LabelDecl cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#LABEL_DECL` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.Name name()` | Liefert das 1. Kind der Art `Name`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `VJavaCstNodes.ParamList paramList()` | Liefert das 1. Kind der Art `ParamList`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `VJavaCstNodes.Block block()` | Liefert das 1. Kind der Art `Block`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `SyntaxToken labelKw()` | Liefert das erste direkte Token 'label' . | – | Token oder `null` | – |
| `SyntaxToken colon()` | Liefert das erste direkte Token ':' . | – | Token oder `null` | – |

## `VJavaCstNodes.LambdaExpr`

```text
static final class VJavaCstNodes.LambdaExpr implements VJavaCstNodes.Expr
```

Fassade für `LambdaExpr`: params:Expr '=&gt;' body:Expr .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.LambdaExpr cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#LAMBDA_EXPR` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.Expr params()` | Liefert das 1. Kind der Art `Expr` (Label `params`). | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `VJavaCstNodes.Expr body()` | Liefert das 2. Kind der Art `Expr` (Label `body`). | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `SyntaxToken fatArrow()` | Liefert das erste direkte Token '=&gt;' . | – | Token oder `null` | – |

## `VJavaCstNodes.LetStmt`

```text
static final class VJavaCstNodes.LetStmt implements VJavaCstNodes.Item
```

Fassade für `LetStmt`: ('pub' | 'export')? ('let' | 'var') Name TypeAnnotation? '=' Expr (':' Block?)? .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.LetStmt cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#LET_STMT` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.Name name()` | Liefert das 1. Kind der Art `Name`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `VJavaCstNodes.TypeAnnotation typeAnnotation()` | Liefert das 1. Kind der Art `TypeAnnotation`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `VJavaCstNodes.Expr expr()` | Liefert das 1. Kind der Art `Expr`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `VJavaCstNodes.Block block()` | Liefert das 1. Kind der Art `Block`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `SyntaxToken pubKw()` | Liefert das erste direkte Token 'pub' . | – | Token oder `null` | – |
| `SyntaxToken exportKw()` | Liefert das erste direkte Token 'export' . | – | Token oder `null` | – |
| `SyntaxToken letKw()` | Liefert das erste direkte Token 'let' . | – | Token oder `null` | – |
| `SyntaxToken varKw()` | Liefert das erste direkte Token 'var' . | – | Token oder `null` | – |
| `SyntaxToken eq()` | Liefert das erste direkte Token '=' . | – | Token oder `null` | – |
| `SyntaxToken colon()` | Liefert das erste direkte Token ':' . | – | Token oder `null` | – |

## `VJavaCstNodes.ListExpr`

```text
static final class VJavaCstNodes.ListExpr implements VJavaCstNodes.Expr
```

Fassade für `ListExpr`: '\[' (Expr (',' Expr)\*)? '\]' .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.ListExpr cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#LIST_EXPR` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.Expr expr()` | Liefert das 1. Kind der Art `Expr`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `List<VJavaCstNodes.Expr> exprs()` | Liefert alle direkten Kinder der Art `Expr`. | – | Fassaden in Quellreihenfolge | – |
| `SyntaxToken lBrack()` | Liefert das erste direkte Token '\[' . | – | Token oder `null` | – |
| `SyntaxToken comma()` | Liefert das erste direkte Token ',' . | – | Token oder `null` | – |
| `SyntaxToken rBrack()` | Liefert das erste direkte Token '\]' . | – | Token oder `null` | – |

## `VJavaCstNodes.Literal`

```text
static final class VJavaCstNodes.Literal implements VJavaCstNodes.Expr
```

Fassade für `Literal`: 'int\_number' | 'float\_number' | 'string' | 'true' | 'false' .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.Literal cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#LITERAL` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `SyntaxToken intNumber()` | Liefert das erste direkte Token 'int\_number' . | – | Token oder `null` | – |
| `SyntaxToken floatNumber()` | Liefert das erste direkte Token 'float\_number' . | – | Token oder `null` | – |
| `SyntaxToken string()` | Liefert das erste direkte Token 'string' . | – | Token oder `null` | – |
| `SyntaxToken trueKw()` | Liefert das erste direkte Token 'true' . | – | Token oder `null` | – |
| `SyntaxToken falseKw()` | Liefert das erste direkte Token 'false' . | – | Token oder `null` | – |

## `VJavaCstNodes.MatchArm`

```text
static final class VJavaCstNodes.MatchArm implements VJavaCstNodes.Item
```

Fassade für `MatchArm`: pattern:Expr '=&gt;' body:Expr .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.MatchArm cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#MATCH_ARM` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.Expr pattern()` | Liefert das 1. Kind der Art `Expr` (Label `pattern`). | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `VJavaCstNodes.Expr body()` | Liefert das 2. Kind der Art `Expr` (Label `body`). | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `SyntaxToken fatArrow()` | Liefert das erste direkte Token '=&gt;' . | – | Token oder `null` | – |

## `VJavaCstNodes.MatchExpr`

```text
static final class VJavaCstNodes.MatchExpr implements VJavaCstNodes.Expr
```

Fassade für `MatchExpr`: 'match' Expr .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.MatchExpr cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#MATCH_EXPR` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.Expr expr()` | Liefert das 1. Kind der Art `Expr`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `SyntaxToken matchKw()` | Liefert das erste direkte Token 'match' . | – | Token oder `null` | – |

## `VJavaCstNodes.MenuCondition`

```text
static final class VJavaCstNodes.MenuCondition implements VJavaCstNodes.AstNode
```

Fassade für `MenuCondition`: 'if' Expr .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.MenuCondition cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#MENU_CONDITION` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.Expr expr()` | Liefert das 1. Kind der Art `Expr`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `SyntaxToken ifKw()` | Liefert das erste direkte Token 'if' . | – | Token oder `null` | – |

## `VJavaCstNodes.MenuStmt`

```text
static final class VJavaCstNodes.MenuStmt implements VJavaCstNodes.Item
```

Fassade für `MenuStmt`: 'menu' (Name | 'string')? ':' Block? .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.MenuStmt cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#MENU_STMT` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.Name name()` | Liefert das 1. Kind der Art `Name`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `VJavaCstNodes.Block block()` | Liefert das 1. Kind der Art `Block`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `SyntaxToken menuKw()` | Liefert das erste direkte Token 'menu' . | – | Token oder `null` | – |
| `SyntaxToken string()` | Liefert das erste direkte Token 'string' . | – | Token oder `null` | – |
| `SyntaxToken colon()` | Liefert das erste direkte Token ':' . | – | Token oder `null` | – |

## `VJavaCstNodes.ModuleDecl`

```text
static final class VJavaCstNodes.ModuleDecl implements VJavaCstNodes.Item
```

Fassade für `ModuleDecl`: 'module' Path .

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaCstNodes.ModuleDecl cast(SyntaxNode node)` | Wandelt einen Knoten der Art `VJavaSyntaxKind#MODULE_DECL` in die Fassade um. | `node`: Knoten oder `null` | Fassade oder `null`, wenn die Art nicht passt | – |
| `SyntaxNode syntax()` | – | – | – | – |
| `VJavaCstNodes.Path path()` | Liefert das 1. Kind der Art `Path`. | – | Fassade oder `null`, wenn das Kind fehlt | – |
| `SyntaxToken moduleKw()` | Liefert das erste direkte Token 'module' . | – | Token oder `null` | – |
