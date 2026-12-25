# Kernsprache

Die Kernsprache ist der statisch typisierte Teil von vJava: Funktionen, Datentypen, Muster und Nebenläufigkeit. "Statisch typisiert" heißt: Ein Prüfer kennt den Typ jedes Werts schon vor dem Start. Diese Seite beschreibt jede Deklaration, jede Anweisung, jeden Ausdruck und jedes Muster einzeln.

## Zuerst lesen: Was wird wo ausgeführt?

Kerndeklarationen stehen auf der obersten Ebene einer `.vjava`-Datei, neben `label`, `define` und `screen`. Sie laufen aber nicht mit der Geschichte mit:

- `VJavaParser` erfasst jede Kerndeklaration als `CoreDeclaration` und prüft ihre Syntax.
- `ScriptRuntime` führt sie **nicht** aus. Ein `label` kann keine Kernfunktion aufrufen. Auch `$`, `if` und `[name]` im Text erreichen sie nicht.
- Ausgeführt wird die Kernsprache über die Java-API: `VJavaCoreInterpreter.fromSource(datei, quelltext)`, danach `call(modul, funktion, argumente)`. Asynchrone Funktionen startet `CoroutineScheduler.spawn()`, und `update(dt)` treibt sie voran.
- `VJavaBytecodeEmitter` übersetzt nur eine Teilmenge mit einfachen Zahlen und Wahrheitswerten in Bytecode. Alles andere meldet `UNSUPPORTED_BYTECODE`.
- `VJavaLinter` meldet Syntaxfehler und `DEPRECATED_SYMBOL`. Typfehler meldet er nicht. Diese siehst du im Sprachserver und beim Ausführen über die Java-API.

```mermaid
flowchart LR
    A[.vjava-Datei] --> B[VJavaParser]
    B --> C[CoreDeclaration]
    C --> D[VJavaCoreParser]
    D --> E[VJavaModuleSystem]
    E --> F[VJavaTypeChecker]
    F --> G[VJavaCoreInterpreter]
    F --> H[VJavaBytecodeEmitter]
    B --> I[label und Anweisungen]
    I --> J[ScriptRuntime]
```

So rufst du eine Kernfunktion aus Java auf:

```java
class KernAufruf {
    static void main(String[] args) {
        var interpreter = de.swfdtf.parser.VJavaCoreInterpreter.fromSource("rechnen.vjava", """
                def doppelt(x: Int) -> Int = x * 2
                """);
        Object ergebnis = interpreter.call("rechnen", "doppelt", 21L);
        System.out.println(ergebnis); // 42
    }
}
```

Der Modulname ist der Dateiname ohne Endung, solange die Datei kein `module` enthält. Ganze Zahlen übergibst du als `long`, Kommazahlen als `double`.

Jeder AST-Knoten (ein Baustein des gelesenen Programms) trägt mit `Pos` Datei, Zeile und Spalte.

Alle Beispiele auf dieser Seite enthalten ein leeres `label start:`. Es gehört nicht zur Kernsprache. Jedes Projekt braucht aber ein Startlabel, sonst meldet der Linter `MISSING_ENTRY_LABEL`.

### Wörter, die es nicht gibt

Diese Wörter kennst du vielleicht aus anderen Sprachen. In der Kernsprache gibt es sie nicht: `fun` (nimm `def` oder `fn`), `data` (nimm `record`), `class`, eine `for`-Schleife als Anweisung (nimm `while`, `map`, `fold` oder eine Listenabstraktion), `break`, `continue`, `+=`, der Zugriff `liste[0]` (nimm ein Listenmuster) sowie `and`, `or` und `not` (nimm `&&`, `||` und `!`).

## `module`

**Kategorie:** Deklaration | **Kontext:** Kernsprache, oberste Ebene | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ModuleUnit`

### Kurzbeschreibung

Gibt dem Modul einen festen Namen. Ein Modul ist eine Datei mit eigenen Namen.

### Syntax

```text
module <Name>{.<Name>}
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Name` | Positional | Bezeichner, mit `.` verkettbar | ja | ohne `module`: Dateiname ohne Endung | Voller Modulname, zum Beispiel `spiel.kampf`. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Beim Einlesen. Der Name gilt für die ganze Datei.
- **Nebeneffekte/Events:** Keine.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
module spiel.kampf

pub def schaden(angriff: Int, schutz: Int) -> Int = angriff - schutz

label start:
    return
```

### Typische Fehler und Hinweise

- Pro Datei ist höchstens ein `module` erlaubt.
- Zwei Dateien mit demselben Modulnamen: `DUPLICATE_MODULE`.

### Siehe auch

- [`import`](#import)
- [`export`](#export)

## `import`

**Kategorie:** Deklaration | **Kontext:** Kernsprache, oberste Ebene | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ImportDecl`, `ImportItem`

### Kurzbeschreibung

Macht Namen eines anderen Moduls sichtbar. `import` holt das Modul als Ganzes, `from` holt einzelne Namen.

### Syntax

```text
import <Modul> [as <Alias>]
from <Modul> import <Name> [as <Alias>] {, <Name> [as <Alias>]}
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Modul` | Positional | Modulname mit Punkten | ja | keiner | Modul, das geladen wird. |
| `as` | Named | Bezeichner | nein | ohne `as`: der ursprüngliche Name | Neuer Name in dieser Datei. Nach `import a.b` ohne `as` schreibst du `b.name`, nicht `a.b.name`. |
| `Name` | Positional | exportierter Name | bei `from` ja | keiner | Funktion, Wert, Typ oder Enum. Ein Enum bringt seine Varianten mit. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Beim Verlinken der Module, vor der Typprüfung.
- **Nebeneffekte/Events:** Der Startwert von Modulvariablen des importierten Moduls wird berechnet.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
from spiel.kampf import schaden as treffer
import spiel.werte as werte

def runde() -> Int = treffer(10, werte.schutz)

label start:
    return
```

### Typische Fehler und Hinweise

- Dieses Beispiel braucht zwei weitere Dateien mit den Modulen `spiel.kampf` und `spiel.werte`. Fehlt eines: `UNKNOWN_MODULE`.
- Nicht exportierter Name: `SYMBOL_NOT_EXPORTED`.
- Module, die sich im Kreis importieren: `CYCLIC_MODULE_IMPORT`.
- `import` lädt keine Geschichten-Dateien. Dafür gibt es [`include`](deklarationen.md#include).

### Siehe auch

- [`export`](#export)
- [`pub use`](#pub-use)

## `export`

**Kategorie:** Deklaration | **Kontext:** Kernsprache, oberste Ebene | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ExportDecl`

### Kurzbeschreibung

Gibt Namen für andere Module frei. Ohne Freigabe ist jeder Name privat.

### Syntax

```text
export <Name> {, <Name>}
export <Deklaration>
pub <Deklaration>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Name` | Positional | Name aus diesem Modul | bei der Listenform ja | keiner | Name, den andere importieren dürfen. |
| `pub` | Attr | Schlüsselwort | nein | privat | Steht vor einer Deklaration und gibt sie frei. `export` vor einer Deklaration bedeutet dasselbe. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Beim Verlinken der Module.
- **Nebeneffekte/Events:** Ein freigegebenes Enum gibt auch seine Varianten frei.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
export schutz, Waffe

let schutz = 3
record Waffe(name: String, wert: Int)
pub def ist_stark(w: Waffe) -> Bool = w.wert > schutz

label start:
    return
```

### Typische Fehler und Hinweise

- `pub` und `export` gehen vor `def`, `fn`, `async def`, `gen`, `record`, `struct`, `enum`, `sealed enum`, `trait`, `typealias`, `newtype`, `let` und `var`.
- Vor `impl`, `extend` und `defmacro` gibt es keine Freigabe.

### Siehe auch

- [`import`](#import)
- [`pub use`](#pub-use)

## `pub use`

**Kategorie:** Deklaration | **Kontext:** Kernsprache, oberste Ebene | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ImportDecl`, `ExportDecl`

### Kurzbeschreibung

Importiert einen Namen und gibt ihn sofort wieder frei. So baust du ein Sammelmodul.

### Syntax

```text
pub use <Modul>::<Name> [as <Alias>]
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Modul` | Positional | Modulname mit Punkten | ja | keiner | Quelle des Namens. |
| `Name` | Positional | exportierter Name | ja | keiner | Name, der weitergegeben wird. Zwischen Modul und Name steht `::`. |
| `as` | Named | Bezeichner | nein | ursprünglicher Name | Neuer Name nach außen. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Beim Verlinken der Module.
- **Nebeneffekte/Events:** Keine.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
module spiel.alles

pub use spiel.kampf::schaden as treffer

label start:
    return
```

### Typische Fehler und Hinweise

- Pro Zeile geht nur ein Name.
- Fehlt das Modul: `UNKNOWN_MODULE`.

### Siehe auch

- [`import`](#import)
- [`export`](#export)

## `let`

**Kategorie:** Deklaration, Anweisung | **Kontext:** Kernsprache, oberste Ebene und Funktionsrumpf | **Visual-Graph-Support:** Nein | **AST-Knoten:** `LetDecl`, `LetStmt`

### Kurzbeschreibung

Legt einen Wert mit festem Namen an. Der Name lässt sich danach nicht neu belegen. `let` geht auf der obersten Ebene und in Funktionen.

### Syntax

```text
let <Name> [: <Typ>] = <Ausdruck>
let <Muster> = <Ausdruck>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Name` | Positional | Bezeichner | ja | keiner | Name des Werts. |
| `Typ` | Positional | Typ | nein | wird aus dem Ausdruck ermittelt | Fester Typ, geprüft gegen den Ausdruck. |
| `Muster` | Positional | Tupel-, Listen- oder Konstruktormuster | statt `Name` | keiner | Zerlegt den Wert. Nur in Funktionen. |
| `Ausdruck` | Positional | Ausdruck | ja | keiner | Startwert. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Auf der obersten Ebene beim Laden des Moduls, in Dateireihenfolge. In Funktionen, wenn die Zeile erreicht wird.
- **Nebeneffekte/Events:** Keine.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
let grundwert: Int = 10

def beispiel() -> Int:
    let (a, b) = (1, 2)
    let [erster, ..rest] = [5, 6, 7]
    return grundwert + a + b + erster

label start:
    return
```

### Typische Fehler und Hinweise

- Neue Zuweisung an ein `let`: `IMMUTABLE_ASSIGNMENT`.
- Derselbe Name zweimal auf der obersten Ebene: `DUPLICATE_SYMBOL`. In einer Funktion darfst du einen Namen dagegen neu anlegen, auch im selben Block. Der alte Wert ist dann verdeckt.
- Liest ein Modulwert einen späteren Modulwert, bricht das Laden mit `ist noch nicht initialisiert` ab. Funktionen dürfen spätere Werte lesen.

### Siehe auch

- [`var`](#var)
- [Muster](#muster)

## `var`

**Kategorie:** Deklaration, Anweisung | **Kontext:** Kernsprache, oberste Ebene und Funktionsrumpf | **Visual-Graph-Support:** Nein | **AST-Knoten:** `LetDecl`, `LetStmt`

### Kurzbeschreibung

Legt eine Variable an, die du später ändern darfst.

### Syntax

```text
var <Name> [: <Typ>] = <Ausdruck>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Name` | Positional | Bezeichner | ja | keiner | Name der Variablen. |
| `Typ` | Positional | Typ | nein | wird ermittelt | Fester Typ. Bleibt für alle Zuweisungen gleich. |
| `Ausdruck` | Positional | Ausdruck | ja | keiner | Startwert. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Wie bei `let`.
- **Nebeneffekte/Events:** Eine Modulvariable behält ihren Wert, solange der Interpreter lebt.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
var zaehler = 0

def naechster() -> Int:
    zaehler = zaehler + 1
    return zaehler

label start:
    return
```

### Typische Fehler und Hinweise

- Es gibt kein `+=`. Schreib `x = x + 1`.
- Eine Zuweisung mit anderem Typ: `TYPE_MISMATCH`.
- Eine Funktion mit `@pure` darf keine Modulvariable ändern.

### Siehe auch

- [`let`](#let)
- [Zuweisung](#name--wert)

## `def`

**Kategorie:** Deklaration | **Kontext:** Kernsprache, oberste Ebene | **Visual-Graph-Support:** Nein | **AST-Knoten:** `FunctionDecl`, `Param`, `TypeParam`

### Kurzbeschreibung

Legt eine Funktion an. `fn` ist ein zweiter Name für `def` und bedeutet genau dasselbe.

### Syntax

```text
def <Name>[<Typparameter>]([<Parameter> {, <Parameter>}]) [-> <Typ>] {!<Effekt>} = <Ausdruck>
def <Name>[<Typparameter>]([<Parameter> {, <Parameter>}]) [-> <Typ>] {!<Effekt>}:
    <Anweisungen>

Typparameter:  [T] oder [T: Trait + Trait]   auch <T>
Parameter:     <Name>[: <Typ>] [= <Konstante>]
               ..<Name>: <Typ>
               <Muster>[: <Typ>]
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Name` | Positional | Bezeichner | ja | keiner | Name der Funktion. |
| `Typparameter` | Positional | Namen mit optionalen Trait-Schranken | nein | keine | Platzhalter für Typen. `T: Comparable` verlangt, dass der Typ diesen Trait erfüllt. Ein `+` oder `-` vor dem Namen (Varianz) wird gelesen, aber nicht geprüft. |
| `Parameter` | Positional | Name, Typ, Konstante | nein | keine Parameter | Eingaben. Fehlt der Typ, wird er ermittelt. |
| `..` | Attr | vor dem letzten Parameter | nein | keiner | Sammelt alle übrigen Argumente in einer `List`. |
| `->` | Named | Typ | nein | wird ermittelt | Rückgabetyp. |
| `!` | Named | Effektname, mehrfach möglich | nein | kein Effekt | Kennzeichnet Nebenwirkungen, zum Beispiel `!io`. Siehe [Effekte](#effekt). |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Der Rumpf läuft bei jedem Aufruf. Argumente werden von links nach rechts berechnet.
- **Nebeneffekte/Events:** Nur die des Rumpfs.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
def quadrat(x: Int) -> Int = x * x

fn groesser[T: Comparable](a: T, b: T) -> T:
    if a.compare(b) > 0:
        return a
    return b

def summe(start: Int = 0, ..werte: Int) -> Int = fold(werte, start, (s, w) => s + w)

def beispiel() -> Int = summe(quadrat(3), 1, 2) + groesser(4, 9)

label start:
    return
```

### Typische Fehler und Hinweise

- Der Standardwert muss eine Konstante sein. Ein Aufruf als Standardwert bricht mit `Standardwert von 'x' muss eine Konstante sein` ab.
- Falsche Anzahl an Argumenten: `ARITY_MISMATCH`.
- Benannte Argumente (`f(x: 3)`) und gespreizte Argumente (`f(..liste)`) funktionieren nur, wenn du den Text direkt mit `VJavaCoreParser` einliest. In einer `.vjava`-Datei des Projekts sind sie ein Parserfehler.
- Tiefe Rekursion ohne [`@tailrec`](#tailrec) endet mit `StackOverflowError`.
- Java-Blöcke `@->{ }<<` sind im Rumpf verboten.

### Siehe auch

- [Lokale Funktion](#def-lokal)
- [`async def`](#async-def)
- [`gen fn`](#gen-fn)
- [Lambda](#x--ausdruck)
- [Eingebaute Funktionen](../functions/kernsprache-builtins.md)

## `Name.unapply`

**Kategorie:** Deklaration | **Kontext:** Kernsprache, oberste Ebene | **Visual-Graph-Support:** Nein | **AST-Knoten:** `FunctionDecl`

### Kurzbeschreibung

Legt ein eigenes Muster an, ein "aktives Muster". Es rechnet einen Wert zuerst um und zerlegt dann das Ergebnis. Danach darfst du `Name(a, b)` in `match` benutzen, obwohl `Name` kein Datentyp ist.

### Syntax

```text
def <Name>.unapply(<Parameter>: <Typ>) -> (<Typ>, <Typ>) = <Ausdruck>
def <Name>.unapply(<Parameter>: <Typ>) -> <Typ> = <Ausdruck>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Name` | Positional | Bezeichner mit großem Anfang | ja | keiner | Name des Musters. |
| `Parameter` | Positional | genau ein Wert | ja | keiner | Wert, der zerlegt wird. |
| `->` | Named | Tupel für mehrere Teilmuster, sonst ein einfacher Typ | nein | wird ermittelt | Ergebnis der Umrechnung. Seine Teile landen in den Teilmustern. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Einmal pro `match`, bevor die Zweige geprüft werden. Aus `match n: Zerlegt(z, e) => z` wird intern `match Zerlegt.unapply(n): (z, e) => z`.
- **Nebeneffekte/Events:** Nur die des Rumpfs.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
def Zerlegt.unapply(n: Int) -> (Int, Int) = (n / 10, n % 10)

def quersumme(n: Int) -> Int:
    return match n:
        Zerlegt(z, e) when z > 8 => 99
        Zerlegt(z, e) => z + e

def beispiel() -> Int = quersumme(47)

label start:
    return
```

### Typische Fehler und Hinweise

- Ein `match` mit aktivem Muster darf nur Zweige mit genau diesem einen Muster und `_` enthalten. Mischst du andere Muster dazu, meldet der Prüfer `UNKNOWN_SYMBOL` mit `Unbekannter Konstruktor`.
- `null` als Ergebnis bedeutet **nicht** "passt nicht". Liefert `unapply` `Int?`, dann passt `Gerade(h)` immer, und `h` ist eben `null`. Prüf Bedingungen mit `when` oder mit Literalen im Teilmuster.

### Siehe auch

- [`match`](#match)
- [Konstruktormuster](#namemuster)

## `async def`

**Kategorie:** Deklaration | **Kontext:** Kernsprache, oberste Ebene | **Visual-Graph-Support:** Nein | **AST-Knoten:** `FunctionDecl`

### Kurzbeschreibung

Legt eine Funktion an, die warten kann, ohne das Spiel anzuhalten (eine Koroutine). Ein Aufruf liefert `Async[T]`, also eine Aufgabe, deren Ergebnis später kommt.

### Syntax

```text
async def <Name>([<Parameter>]) [-> <Typ>]:
    <Anweisungen>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Name` | Positional | Bezeichner | ja | keiner | Name der Funktion. |
| `Parameter` | Positional | wie bei `def` | nein | keine | Eingaben. |
| `->` | Named | Typ | nein | wird ermittelt | Typ des späteren Ergebnisses, ohne `Async`. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Der Aufruf allein startet nichts. Die Aufgabe läuft erst mit `await`, mit `spawn` oder über `CoroutineScheduler.spawn`. Sie läuft bis zum nächsten Wartepunkt und beim nächsten `update(dt)` weiter.
- **Nebeneffekte/Events:** Nur die des Rumpfs.
- **Persistenz im Savegame:** Der Spielstand der Geschichte enthält keine Koroutinen. Java-Code kann den Stand mit `CoroutineScheduler.capture()` festhalten und mit `restore()` fortsetzen.

### Minimalbeispiel

```vjava
async def countdown(n: Int) -> String:
    var rest = n
    while rest > 0:
        await sleep(1.0)
        rest = rest - 1
    return "Start"

label start:
    return
```

### Typische Fehler und Hinweise

- `call()` führt eine asynchrone Funktion nicht aus. Nimm `CoroutineScheduler`.
- `await`, `select` und `task_scope` gehen nur in `async def`. Sonst: `AWAIT_OUTSIDE_ASYNC`.
- `async` lässt sich nicht mit `gen` verbinden. Lokale Funktionen dürfen nicht `async` sein.

### Siehe auch

- [`await`](#await)
- [`task_scope`](#task_scope)
- [`select`](#select)

## `gen fn`

**Kategorie:** Deklaration | **Kontext:** Kernsprache, oberste Ebene | **Visual-Graph-Support:** Nein | **AST-Knoten:** `FunctionDecl`

### Kurzbeschreibung

Legt einen Generator an. Er liefert Werte nacheinander mit `yield`, aber nur so viele, wie jemand abholt. `gen def` bedeutet dasselbe.

### Syntax

```text
gen fn <Name>([<Parameter>]) -> <Typ>:
    <Anweisungen mit yield>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Name` | Positional | Bezeichner | ja | keiner | Name des Generators. |
| `Parameter` | Positional | wie bei `def` | nein | keine | Eingaben. |
| `->` | Named | Typ | ja | keiner | Typ der gelieferten Werte. Der Aufruf liefert `Gen[Typ]`. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Der Rumpf läuft erst, wenn [`take`](../functions/kernsprache-builtins.md#take) Werte abholt. Danach pausiert er und macht beim nächsten `take` an derselben Stelle weiter.
- **Nebeneffekte/Events:** Nur die des Rumpfs.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
gen fn zahlen() -> Int:
    var n = 1
    while true:
        yield n
        n = n + 1

def beispiel() -> List[Int]:
    let g = zahlen()
    let anfang = take(g, 3)
    return take(g, 2)

label start:
    return
```

### Typische Fehler und Hinweise

- Das Ergebnis im Beispiel ist `[4, 5]`, weil der Generator seinen Stand behält.
- `->` ist Pflicht.
- Endlose Schleifen sind erlaubt, solange jede Runde ein `yield` erreicht.

### Siehe auch

- [`yield`](#yield)
- [`@async_iter`](#async_iter)

## `record`

**Kategorie:** Deklaration | **Kontext:** Kernsprache, oberste Ebene | **Visual-Graph-Support:** Nein | **AST-Knoten:** `RecordDecl`, `FieldDecl`, `RecordKind`

### Kurzbeschreibung

Legt einen Datentyp mit festen, unveränderlichen Feldern an. Zwei Records mit gleichen Feldern sind gleich.

### Syntax

```text
record <Name>[<Typparameter>]([<Feld>: <Typ> {, <Feld>: <Typ>}]) [invariant <Bedingung>]
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Name` | Positional | Bezeichner, üblich mit großem Anfang | ja | keiner | Typname und zugleich Konstruktor. |
| `Typparameter` | Positional | Namen | nein | keine | Platzhalter für Typen. |
| `Feld` | Positional | Name und Typ | nein | keine Felder | Der Typ ist Pflicht. Standardwerte gibt es hier nicht. |
| `invariant` | Named | Ausdruck vom Typ `Bool` | nein | keine Prüfung | Bedingung über die Felder. Sie wird beim Erzeugen geprüft. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Der Konstruktor läuft bei jedem Aufruf `Name()`.
- **Nebeneffekte/Events:** Verletzte Invariante: `ContractViolationException`.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
record Punkt(x: Int, y: Int)
record Paar[A, B](links: A, rechts: B)
record Leben(wert: Int) invariant wert >= 0

def beispiel() -> Bool = Punkt(1, 2) == Punkt(1, 2)
def text() -> String = str(Paar("a", Punkt(1, 2)))

label start:
    return
```

### Typische Fehler und Hinweise

- Ein Feld ändern geht nicht: `IMMUTABLE_ASSIGNMENT`. Nimm [`struct`](#struct) oder baue einen neuen Record.
- `str` liefert zum Beispiel `Punkt(x=1, y=2)`.
- Falscher Feldname: `UNKNOWN_FIELD`.

### Siehe auch

- [`struct`](#struct)
- [`enum`](#enum)
- [`@derive`](#derive)
- [Feldzugriff](#wertfeld)

## `struct`

**Kategorie:** Deklaration | **Kontext:** Kernsprache, oberste Ebene | **Visual-Graph-Support:** Nein | **AST-Knoten:** `RecordDecl`, `FieldDecl`, `RecordKind`

### Kurzbeschreibung

Wie `record`, aber die Felder sind änderbar. Zwei Variablen können auf denselben `struct` zeigen.

### Syntax

```text
struct <Name>[<Typparameter>]([<Feld>: <Typ> {, <Feld>: <Typ>}]) [invariant <Bedingung>]
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Name` | Positional | Bezeichner | ja | keiner | Typname und Konstruktor. |
| `Typparameter` | Positional | Namen | nein | keine | Platzhalter für Typen. |
| `Feld` | Positional | Name und Typ | nein | keine Felder | Änderbares Feld. |
| `invariant` | Named | Ausdruck vom Typ `Bool` | nein | keine Prüfung | Wird nur beim Erzeugen geprüft. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Der Konstruktor läuft bei jedem Aufruf.
- **Nebeneffekte/Events:** Eine Feldänderung ist für alle Variablen sichtbar, die auf denselben Wert zeigen.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
struct Held(name: String, leben: Int)

def beispiel() -> Int:
    let h = Held("Mia", 10)
    let gleicher = h
    gleicher.leben = 7
    return h.leben

label start:
    return
```

### Typische Fehler und Hinweise

- Das Ergebnis ist `7`, weil beide Namen denselben Wert meinen.
- Achtung: `invariant` wird bei einer Feldzuweisung nicht erneut geprüft. Ein ungültiger Wert fällt dann nicht auf.
- `==` vergleicht auch hier die Felder.

### Siehe auch

- [`record`](#record)
- [Feldzuweisung](#wertfeld--wert)

## `enum`

**Kategorie:** Deklaration | **Kontext:** Kernsprache, oberste Ebene | **Visual-Graph-Support:** Nein | **AST-Knoten:** `EnumDecl`, `VariantDecl`

### Kurzbeschreibung

Legt einen Typ an, der genau eine von mehreren Varianten ist. Jede Variante darf eigene Felder haben. `sealed enum` verlangt, dass `match` alle Varianten behandelt.

### Syntax

```text
[sealed] enum <Name>[<Typparameter>]:
    <Variante>[(<Feld>: <Typ> {, <Feld>: <Typ>})] {, <Variante>}
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `sealed` | Attr | Schlüsselwort | nein | offen | Fehlt in `match` eine Variante, ist das ein Fehler. Ohne `sealed` ist es eine Warnung. |
| `Name` | Positional | Bezeichner | ja | keiner | Typname. |
| `Typparameter` | Positional | Namen | nein | keine | Platzhalter für Typen. |
| `Variante` | Positional | Bezeichner mit großem Anfang | mindestens eine | keiner | Mehrere Varianten pro Zeile trennst du mit Komma. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Beim Laden des Moduls.
- **Nebeneffekte/Events:** Keine.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
sealed enum Aktion:
    Warten
    Laufen(weite: Int), Reden(text: String)

def kosten(a: Aktion) -> Int:
    return match a:
        Warten => 0
        Laufen(w) => w * 2
        Reden(_) => 1

def beispiel() -> Int = kosten(Laufen(3))

label start:
    return
```

### Typische Fehler und Hinweise

- `Option` und `Result` sind nicht eingebaut. Leg sie bei Bedarf selbst als `enum` an.
- Im Muster braucht eine Variante einen großen Anfangsbuchstaben. Ein kleiner Name wäre eine neue Bindung.
- Ein leeres Enum ist ein Fehler.

### Siehe auch

- [`match`](#match)
- [`?`-Operator](#ergebnis)
- [`@derive`](#derive)

## `trait`

**Kategorie:** Deklaration | **Kontext:** Kernsprache, oberste Ebene | **Visual-Graph-Support:** Nein | **AST-Knoten:** `TraitDecl`, `MethodSig`

### Kurzbeschreibung

Beschreibt Methoden, die ein Typ anbieten kann. Eine Methode mit Rumpf ist eine Vorgabe, die `impl` weglassen darf.

### Syntax

```text
trait <Name>:
    def <Methode>([self,] [<Parameter>]) [-> <Typ>]
    def <Methode>([self,] [<Parameter>]) [-> <Typ>] = <Ausdruck>
    def <Methode>([self,] [<Parameter>]) [-> <Typ>]:
        <Anweisungen>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Name` | Positional | Bezeichner | ja | keiner | Name des Traits. |
| `Methode` | Positional | `def` mit Name | mindestens eine | keiner | Methoden schreibst du hier nur mit `def`, nicht mit `fn`. |
| `self` | Positional | der Wert selbst | nein | immer vorhanden | Darfst du als ersten Parameter hinschreiben oder weglassen. |
| `Self` | Positional | Typ | nein | keiner | Steht für den Typ, der den Trait umsetzt. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Methoden laufen beim Aufruf `wert.methode()`.
- **Nebeneffekte/Events:** Nur die des Rumpfs.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
trait Beschreibbar:
    def name() -> String
    def gruss() -> String = "Ich bin " + self.name()

record Held(titel: String)

impl Beschreibbar for Held:
    def name() -> String = self.titel

def beispiel() -> String = Held("Mia").gruss()

label start:
    return
```

### Typische Fehler und Hinweise

- Eingebaute Traits: `Comparable` mit `compare(other: Self) -> Int` für `Int`, `Float` und `String`. `Clone` mit `clone() -> Self` für `Int`, `Float`, `Bool` und `String`.
- Traits mit Typparametern gibt es nicht.

### Siehe auch

- [`impl`](#impl)
- [`extend`](#extend)
- [`compare`](../functions/kernsprache-builtins.md#compare)

## `impl`

**Kategorie:** Deklaration | **Kontext:** Kernsprache, oberste Ebene | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ImplDecl`, `MethodSig`

### Kurzbeschreibung

Setzt einen Trait für einen Typ um.

### Syntax

```text
impl <Trait> for <Typ>:
    def <Methode>([<Parameter>]) [-> <Typ>] = <Ausdruck>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Trait` | Positional | Name eines Traits | ja | keiner | Trait, der erfüllt wird. |
| `for` | Named | Typ | ja | keiner | Typ, der die Methoden bekommt. |
| `Methode` | Positional | `def` mit Rumpf | für jede Methode ohne Vorgabe | Vorgabe aus dem Trait | Umsetzung der Methode. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Methoden laufen beim Aufruf.
- **Nebeneffekte/Events:** Nur die des Rumpfs.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
record Karte(wert: Int)

impl Comparable for Karte:
    def compare(other: Karte) -> Int = self.wert.compare(other.wert)

def hoehere[T: Comparable](a: T, b: T) -> T = if a.compare(b) > 0 then a else b

def beispiel() -> Karte = hoehere(Karte(3), Karte(8))

label start:
    return
```

### Typische Fehler und Hinweise

- Der Trait oder der Typ muss aus diesem Modul stammen. Sonst: `ORPHAN_IMPL_FORBIDDEN`.
- Fehlt eine Methode ganz: `MISSING_TRAIT_METHOD`.
- Steht im `impl` nur der Kopf ohne Rumpf, fällt das erst beim Aufruf auf: `Methode 'f' ist für 'Int' nicht implementiert`.
- Passen zwei Traits mit gleicher Methode: `AMBIGUOUS_METHOD`.

### Siehe auch

- [`trait`](#trait)
- [`extend`](#extend)

## `extend`

**Kategorie:** Deklaration | **Kontext:** Kernsprache, oberste Ebene | **Visual-Graph-Support:** Nein | **AST-Knoten:** `TraitDecl`, `ImplDecl`

### Kurzbeschreibung

Gibt einem vorhandenen Typ neue Methoden, auch einem eingebauten wie `Int`.

### Syntax

```text
extend <Typ>:
    def <Methode>([<Parameter>]) [-> <Typ>] = <Ausdruck>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Typ` | Positional | Typ | ja | keiner | Typ, der erweitert wird. |
| `Methode` | Positional | `def` mit Rumpf | mindestens eine | keiner | Jede Methode braucht einen Rumpf. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Methoden laufen beim Aufruf.
- **Nebeneffekte/Events:** Intern entstehen ein namenloser Trait und seine Umsetzung.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
extend Int:
    def doppelt() -> Int = self * 2

def beispiel() -> Int = 4.doppelt()

label start:
    return
```

### Typische Fehler und Hinweise

- Eine Methode ohne Rumpf ist ein Parserfehler.

### Siehe auch

- [`trait`](#trait)
- [`impl`](#impl)

## `typealias`

**Kategorie:** Deklaration | **Kontext:** Kernsprache, oberste Ebene | **Visual-Graph-Support:** Nein | **AST-Knoten:** `TypeAliasDecl`

### Kurzbeschreibung

Gibt einem Typ einen zweiten Namen. Beide Namen sind austauschbar.

### Syntax

```text
typealias <Name>[<Typparameter>] = <Typ>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Name` | Positional | Bezeichner | ja | keiner | Neuer Name. |
| `Typparameter` | Positional | Namen in `[ ]` | nein | keine | Platzhalter für Typen. |
| `Typ` | Positional | Typ | ja | keiner | Typ, für den der Name steht. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Nur bei der Typprüfung.
- **Nebeneffekte/Events:** Keine.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
typealias Position = (Int, Int)
typealias Paare[T] = List[(T, T)]

def start() -> Position = (3, 4)
def beispiel() -> Paare[String] = [("a", "b")]

label start:
    return
```

### Typische Fehler und Hinweise

- Willst du Verwechslungen verhindern, nimm [`newtype`](#newtype).

### Siehe auch

- [`newtype`](#newtype)
- [Typen](../vjava-specification.md#typen-der-kernsprache)

## `newtype`

**Kategorie:** Deklaration | **Kontext:** Kernsprache, oberste Ebene | **Visual-Graph-Support:** Nein | **AST-Knoten:** `NewtypeDecl`

### Kurzbeschreibung

Macht aus einem vorhandenen Typ einen eigenen, nicht austauschbaren Typ. So verwechselst du zum Beispiel Gold nicht mit Leben.

### Syntax

```text
newtype <Name> = <Typ>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Name` | Positional | Bezeichner | ja | keiner | Neuer Typ und zugleich Konstruktor. |
| `Typ` | Positional | Typ | ja | keiner | Typ des Inhalts. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Zur Laufzeit gibt es keine Hülle. Der Wert ist der Inhalt selbst.
- **Nebeneffekte/Events:** Keine.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
newtype Gold = Int

def plus(a: Gold, b: Gold) -> Gold = Gold(a.value + b.value)

def beispiel() -> Int = plus(Gold(3), Gold(4)).value

label start:
    return
```

### Typische Fehler und Hinweise

- An den Inhalt kommst du mit `.value`.
- Ein `newtype` darf nicht in einem Union-Typ oder einem Typmuster stehen, weil er zur Laufzeit nicht erkennbar ist.
- Typparameter sind nicht erlaubt.

### Siehe auch

- [`typealias`](#typealias)
- [`record`](#record)

## `defmacro`

**Kategorie:** Deklaration | **Kontext:** Kernsprache, oberste Ebene | **Visual-Graph-Support:** Nein | **AST-Knoten:** keiner, wird vor der Typprüfung ersetzt

### Kurzbeschreibung

Legt ein Makro an: eine Vorlage aus Anweisungen, die an der Aufrufstelle eingesetzt wird. Eigene Variablen der Vorlage stoßen nicht mit deinen Variablen zusammen.

### Syntax

```text
defmacro <Name>([<Parameter> {, <Parameter>}]):
    quote:
        <Anweisungen mit unquote(<Parameter>)>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Name` | Positional | Bezeichner | ja | keiner | Name des Makros. |
| `Parameter` | Positional | Namen ohne Typ | nein | keine | Stehen für ganze Ausdrücke, nicht für Werte. |
| `quote` | Named | Block | ja | keiner | Die Vorlage. |
| `unquote` | Named | ein Parameter | nein | keiner | Setzt den übergebenen Ausdruck an dieser Stelle ein. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Beim Einlesen. Zur Laufzeit gibt es das Makro nicht mehr.
- **Nebeneffekte/Events:** Nur die der eingesetzten Anweisungen.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
defmacro mehrfach(ziel, anzahl, schritt):
    quote:
        var i = 0
        while i < unquote(anzahl):
            unquote(ziel) = unquote(ziel) + unquote(schritt)
            i = i + 1

def beispiel() -> Int:
    var summe = 0
    mehrfach(summe, 3, 5)
    return summe

label start:
    return
```

### Typische Fehler und Hinweise

- Ein Makro rufst du nur als eigene Anweisung auf, nicht mitten in einem Ausdruck.
- Makros dürfen Makros benutzen, höchstens 32 Ebenen tief.
- `macro` der Geschichtensprache ist etwas anderes: Es ersetzt Text. Siehe [Spezifikation](../vjava-specification.md#vorverarbeitung).

### Siehe auch

- [`def`](#def)

## Anweisungen

Die folgenden Einträge beschreiben Anweisungen. Sie stehen im Rumpf einer Funktion. Der Rumpf ist eingerückt, üblich sind vier Leerzeichen.

## `name = wert`

**Kategorie:** Anweisung | **Kontext:** Kernsprache, Funktionsrumpf | **Visual-Graph-Support:** Nein | **AST-Knoten:** `AssignStmt`

### Kurzbeschreibung

Gibt einer vorhandenen Variablen einen neuen Wert.

### Syntax

```text
<Name> = <Ausdruck>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Name` | Positional | mit `var` angelegte Variable, lokal oder im Modul | ja | keiner | Ziel. |
| `Ausdruck` | Positional | Ausdruck mit dem Typ der Variablen | ja | keiner | Neuer Wert. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Wenn die Zeile erreicht wird.
- **Nebeneffekte/Events:** Ändert die Variable. Lambdas und lokale Funktionen, die sie benutzen, sehen den neuen Wert.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
def beispiel() -> Int:
    var a = 1
    let lies = () => a + 1
    a = 10
    return lies()

label start:
    return
```

### Typische Fehler und Hinweise

- Das Ergebnis ist `11`.
- Unbekannter Name: `UNKNOWN_SYMBOL`. Eine Zuweisung legt nie eine Variable an.
- Ziel ist ein `let`: `IMMUTABLE_ASSIGNMENT`.

### Siehe auch

- [`var`](#var)
- [Feldzuweisung](#wertfeld--wert)

## `wert.feld = wert`

**Kategorie:** Anweisung | **Kontext:** Kernsprache, Funktionsrumpf | **Visual-Graph-Support:** Nein | **AST-Knoten:** `FieldAssignStmt`

### Kurzbeschreibung

Ändert ein Feld eines `struct`.

### Syntax

```text
<Ausdruck>.<Feld> = <Ausdruck>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Ausdruck` (links) | Positional | Wert eines `struct` | ja | keiner | Wert, dessen Feld sich ändert. |
| `Feld` | Positional | Feldname | ja | keiner | Ziel. |
| `Ausdruck` (rechts) | Positional | Typ des Felds | ja | keiner | Neuer Wert. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Wenn die Zeile erreicht wird.
- **Nebeneffekte/Events:** Alle Namen, die auf denselben `struct` zeigen, sehen die Änderung.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
struct Tuer(offen: Bool)

def beispiel() -> Bool:
    let t = Tuer(false)
    t.offen = true
    return t.offen

label start:
    return
```

### Typische Fehler und Hinweise

- Bei einem `record`: `IMMUTABLE_ASSIGNMENT`.
- Eine `invariant` wird hier nicht geprüft.

### Siehe auch

- [`struct`](#struct)

## `return`

**Kategorie:** Anweisung | **Kontext:** Kernsprache, Funktionsrumpf | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ReturnStmt`

### Kurzbeschreibung

Beendet die Funktion und liefert einen Wert.

### Syntax

```text
return [<Ausdruck>]
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Ausdruck` | Positional | Rückgabetyp der Funktion | nein | `()`, also `Unit` | Ergebnis. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Sofort. Danach laufen nur noch Prüfungen mit `ensures`.
- **Nebeneffekte/Events:** Keine.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
def betrag(x: Int) -> Int:
    if x < 0:
        return -x
    return x

def beispiel() -> Int = betrag(-4)

label start:
    return
```

### Typische Fehler und Hinweise

- Bei der Kurzform `def f() = ausdruck` brauchst du kein `return`.
- `return await f()` ist nicht erlaubt: `AWAIT_POSITION`. Schreib erst `let x = await f()` und dann `return x`.

### Siehe auch

- [`def`](#def)
- [`ensures`](#ensures)

## `if`

**Kategorie:** Anweisung | **Kontext:** Kernsprache, Funktionsrumpf | **Visual-Graph-Support:** Nein | **AST-Knoten:** `IfStmt`, `CondBranch`

### Kurzbeschreibung

Führt je nach Bedingung einen von mehreren Blöcken aus.

### Syntax

```text
if <Bedingung>:
    <Anweisungen>
elif <Bedingung>:
    <Anweisungen>
else:
    <Anweisungen>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Bedingung` | Positional | Ausdruck vom Typ `Bool` | ja | keiner | Zahlen oder Texte gelten nicht als Bedingung. |
| `elif` | Named | weitere Bedingung | nein | keiner | Beliebig oft. |
| `else` | Named | Block | nein | keiner | Läuft, wenn nichts passt. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Bedingungen von oben nach unten. Nur der erste passende Block läuft.
- **Nebeneffekte/Events:** Keine.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
def stufe(punkte: Int) -> String:
    if punkte >= 90:
        return "Gold"
    elif punkte >= 50:
        return "Silber"
    else:
        return "Bronze"

def beispiel() -> String = stufe(60)

label start:
    return
```

### Typische Fehler und Hinweise

- Kein `Bool`: `TYPE_MISMATCH`.
- Nach `if x == null: return` weiß der Prüfer, dass `x` danach nicht mehr `null` ist. Das klappt nur bei Namen, die sich nicht ändern.

### Siehe auch

- [`if then else`](#if-then-else)
- [`match`](#match)

## `while`

**Kategorie:** Anweisung | **Kontext:** Kernsprache, Funktionsrumpf | **Visual-Graph-Support:** Nein | **AST-Knoten:** `WhileStmt`

### Kurzbeschreibung

Wiederholt einen Block, solange die Bedingung wahr ist.

### Syntax

```text
while <Bedingung>:
    <Anweisungen>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Bedingung` | Positional | Ausdruck vom Typ `Bool` | ja | keiner | Wird vor jeder Runde geprüft. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Bei falscher Bedingung läuft der Block gar nicht.
- **Nebeneffekte/Events:** Eine Endlosschleife blockiert das Programm, außer in `async def` mit `await` oder in `gen fn` mit `yield`.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
def beispiel() -> Int:
    var n = 1
    while n < 100:
        n = n * 2
    return n

label start:
    return
```

### Typische Fehler und Hinweise

- Es gibt weder `break` noch `continue`. Nimm `return` oder eine zusätzliche Bedingung.
- Eine `for`-Anweisung gibt es nicht.

### Siehe auch

- [`@hot`](#hot)
- [Listenabstraktion](#x-for-x-in-liste)

## `def (lokal)`

**Kategorie:** Anweisung | **Kontext:** Kernsprache, Funktionsrumpf | **Visual-Graph-Support:** Nein | **AST-Knoten:** `LocalFunStmt`

### Kurzbeschreibung

Legt eine Funktion in einer Funktion an. Sie sieht die Variablen der äußeren Funktion.

### Syntax

```text
def <Name>([<Parameter>]) [-> <Typ>]:
    <Anweisungen>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Name` | Positional | Bezeichner | ja | keiner | Gilt ab dieser Zeile im Block. |
| `Parameter` | Positional | Name und Typ | nein | keine | Eingaben ohne Standardwerte. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Der Rumpf läuft beim Aufruf.
- **Nebeneffekte/Events:** Nur die des Rumpfs.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
def beispiel() -> Int:
    def fakultaet(n: Int) -> Int:
        if n == 0:
            return 1
        return n * fakultaet(n - 1)
    return fakultaet(5)

label start:
    return
```

### Typische Fehler und Hinweise

- Rekursion ist erlaubt.
- Standardwerte wirken hier nicht. Fehlt beim Aufruf ein Argument: `ARITY_MISMATCH`.
- `async` ist hier nicht erlaubt.

### Siehe auch

- [`def`](#def)
- [Lambda](#x--ausdruck)

## `pass`

**Kategorie:** Anweisung | **Kontext:** Kernsprache, Funktionsrumpf | **Visual-Graph-Support:** Nein | **AST-Knoten:** keiner, der Block bleibt leer

### Kurzbeschreibung

Tut nichts. Du brauchst es, wenn ein Block leer sein soll.

### Syntax

```text
pass
```

### Argumente

Keine Argumente.

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Wenn die Zeile erreicht wird.
- **Nebeneffekte/Events:** Keine.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
def beispiel(x: Int) -> Int:
    if x > 3:
        pass
    return x

label start:
    return
```

### Typische Fehler und Hinweise

- Ein Block ganz ohne Zeile ist ein Parserfehler.

### Siehe auch

- [`if`](#if)

## `ausdruck als anweisung`

**Kategorie:** Anweisung | **Kontext:** Kernsprache, Funktionsrumpf | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ExprStmt`

### Kurzbeschreibung

Ein Ausdruck, meist ein Aufruf, steht allein in einer Zeile. Sein Ergebnis wird verworfen.

### Syntax

```text
<Ausdruck>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Ausdruck` | Positional | Ausdruck | ja | keiner | Wird berechnet. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Wenn die Zeile erreicht wird.
- **Nebeneffekte/Events:** Nur die des Aufrufs.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
def beispiel() -> Unit:
    print("Hallo")

label start:
    return
```

### Typische Fehler und Hinweise

- `print` schreibt nicht auf die Bühne. Der Text landet in `VJavaCoreInterpreter.output()`.

### Siehe auch

- [`print`](../functions/kernsprache-builtins.md#print)

## `yield`

**Kategorie:** Anweisung | **Kontext:** Kernsprache, Rumpf von `gen fn` oder `@async_iter` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ExprStmt`

### Kurzbeschreibung

Liefert in einem Generator den nächsten Wert und pausiert.

### Syntax

```text
yield <Ausdruck>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Ausdruck` | Positional | Elementtyp des Generators | ja | keiner | Gelieferter Wert. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Pausiert, bis der nächste Wert abgeholt wird. Mit `@async_iter` sendet `yield` den Wert stattdessen in den Kanal.
- **Nebeneffekte/Events:** Keine.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
gen fn paare() -> Int:
    yield 2
    yield 4

def beispiel() -> List[Int] = take(paare(), 10)

label start:
    return
```

### Typische Fehler und Hinweise

- Endet der Generator früher, liefert `take` nur die vorhandenen Werte.
- Erlaubt nur in `gen fn` und in Funktionen mit `@async_iter`.

### Siehe auch

- [`gen fn`](#gen-fn)
- [`@async_iter`](#async_iter)

## `requires`

**Kategorie:** Anweisung, Vertrag | **Kontext:** Kernsprache, Funktionsrumpf | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ExprStmt`

### Kurzbeschreibung

Verlangt beim Start der Funktion eine Bedingung. So einen Teil nennt man Vorbedingung.

### Syntax

```text
requires <Bedingung>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Bedingung` | Positional | `Bool`-Ausdruck über die Parameter | ja | keiner | Muss wahr sein. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Beim Aufruf, bevor der übrige Rumpf läuft.
- **Nebeneffekte/Events:** Verletzt: `ContractViolationException` mit `Vertrag verletzt: requires (datei:zeile)`.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
def halb(n: Int) -> Int:
    requires n >= 0
    return n / 2

def beispiel() -> Int = halb(9)

label start:
    return
```

### Typische Fehler und Hinweise

- Java-Code kann alle Verträge mit `VJavaContracts.release(unit)` entfernen, zum Beispiel für eine Veröffentlichung.
- Schreib keine Nebenwirkungen in die Bedingung. Sie verschwinden sonst mit.

### Siehe auch

- [`ensures`](#ensures)
- [`invariant`](#record)

## `ensures`

**Kategorie:** Anweisung, Vertrag | **Kontext:** Kernsprache, Funktionsrumpf | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ExprStmt`

### Kurzbeschreibung

Verspricht eine Bedingung für das Ergebnis. So einen Teil nennt man Nachbedingung.

### Syntax

```text
ensures <Bedingung>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Bedingung` | Positional | `Bool`-Ausdruck | ja | keiner | `result` steht für den Rückgabewert. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Bei jedem `return`.
- **Nebeneffekte/Events:** Verletzt: `ContractViolationException` mit `Vertrag verletzt: ensures (datei:zeile)`.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
def halb(n: Int) -> Int:
    ensures result * 2 <= n
    return n / 2

def beispiel() -> Int = halb(5)

label start:
    return
```

### Typische Fehler und Hinweise

- `result` gibt es nur in `ensures`.

### Siehe auch

- [`requires`](#requires)
- [`return`](#return)

## Nebenläufigkeit

Eine Aufgabe (Task) ist ein Aufruf einer `async def`. Aufgaben laufen nicht auf mehreren Threads. Der `CoroutineScheduler` wechselt an jedem Wartepunkt zwischen ihnen. Ein Kanal (`Channel[T]`) reicht Werte von einer Aufgabe zur anderen.

```mermaid
sequenceDiagram
    participant S as Scheduler
    participant A as Aufgabe A
    participant B as Aufgabe B
    S->>A: update(dt)
    A->>S: await recv(kanal)
    S->>B: update(dt)
    B->>S: await send(kanal, 7)
    S->>A: weiter mit 7
```

## `await`

**Kategorie:** Nebenläufigkeit | **Kontext:** Kernsprache, Rumpf von `async def` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `Await`

### Kurzbeschreibung

Wartet auf das Ergebnis einer Aufgabe. Andere Aufgaben laufen solange weiter.

### Syntax

```text
await <Ausdruck>
let <Name> = await <Ausdruck>
<Name> = await <Ausdruck>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Ausdruck` | Positional | Wert vom Typ `Async[T]` | ja | keiner | Aufruf einer `async def` oder eine Funktion wie `sleep`, `frame`, `send`, `recv`, `await_all`, `await_race`. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Pausiert die Aufgabe, bis das Ergebnis da ist. Weiter geht es bei einem späteren `update(dt)`.
- **Nebeneffekte/Events:** Startet die Aufgabe, falls sie noch nicht läuft.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
async def lade() -> Int:
    await sleep(0.5)
    return 3

async def beispiel() -> Int:
    let wert = await lade()
    return wert * 2

label start:
    return
```

### Typische Fehler und Hinweise

- `await` steht nur in diesen drei Formen. Mitten im Ausdruck, etwa `return await lade()` oder `1 + await lade()`: `AWAIT_POSITION`.
- Außerhalb von `async def`: `AWAIT_OUTSIDE_ASYNC`.

### Siehe auch

- [`async def`](#async-def)
- [`task_scope`](#task_scope)

## `task_scope`

**Kategorie:** Nebenläufigkeit | **Kontext:** Kernsprache, Rumpf von `async def` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `TaskScopeStmt`

### Kurzbeschreibung

Öffnet einen Bereich für mehrere Aufgaben. Der Bereich endet erst, wenn alle Aufgaben darin fertig oder abgebrochen sind. Keine Aufgabe läuft unbemerkt weiter.

### Syntax

```text
task_scope <Name>:
    <Anweisungen>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Name` | Positional | Bezeichner | ja | keiner | Wert vom Typ `TaskScope`. Du gibst ihn an `spawn` und `cancel`. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Der Block läuft durch. Am Ende wartet er auf alle Aufgaben, die mit `spawn` gestartet wurden.
- **Nebeneffekte/Events:** Scheitert eine Aufgabe, scheitert der ganze Bereich mit deren Fehler.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
async def arbeite(n: Int) -> Int:
    await sleep(0.2)
    return n * 10

async def beispiel() -> Int:
    var summe = 0
    task_scope s:
        let a = spawn(s, arbeite(1))
        let b = spawn(s, arbeite(2))
        let werte = await await_all([a, b])
        summe = fold(werte, 0, (x, y) => x + y)
    return summe

label start:
    return
```

### Typische Fehler und Hinweise

- Nur in `async def`.
- `cancel(s)` bricht alle Aufgaben des Bereichs ab und beendet ihn.
- Eine Aufgabe lässt sich nur einmal mit `spawn` starten.

### Siehe auch

- [`spawn`](../functions/kernsprache-builtins.md#spawn)
- [`await_all`](../functions/kernsprache-builtins.md#await_all)
- [`cancel`](../functions/kernsprache-builtins.md#cancel)

## `select`

**Kategorie:** Nebenläufigkeit | **Kontext:** Kernsprache, Rumpf von `async def` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `SelectStmt`, `SelectArm`, `SelectKind`

### Kurzbeschreibung

Wartet auf mehrere Kanäle zugleich und führt den ersten bereiten Zweig aus.

### Syntax

```text
select:
    recv(<Kanal>) [as <Name>]:
        <Anweisungen>
    send(<Kanal>, <Wert>):
        <Anweisungen>
    else:
        <Anweisungen>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `recv` | Named | `Channel[T]` | mindestens ein Zweig | keiner | Bereit, wenn der Kanal einen Wert hat oder geschlossen ist. |
| `as` | Named | Bezeichner | nein | Wert wird verworfen | Name für den empfangenen Wert vom Typ `T?`. Bei geschlossenem Kanal ist er `null`. |
| `send` | Named | Kanal und Wert | mindestens ein Zweig | keiner | Bereit, wenn der Kanal den Wert annimmt. |
| `else` | Named | Block | nein | ohne `else`: warten | Läuft, wenn gerade kein Zweig bereit ist. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Mit `else` wartet `select` nie. Ohne `else` pausiert die Aufgabe, bis ein Zweig bereit ist.
- **Nebeneffekte/Events:** Empfängt oder sendet genau einen Wert.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
async def beispiel() -> Int:
    let kanal: Channel[Int] = channel(1)
    var ergebnis = 0
    select:
        recv(kanal) as wert:
            ergebnis = wert ?: 0
        else:
            ergebnis = -1
    return ergebnis

label start:
    return
```

### Typische Fehler und Hinweise

- Das Ergebnis ist `-1`, weil der Kanal leer ist.
- Nur in `async def`.

### Siehe auch

- [`channel`](../functions/kernsprache-builtins.md#channel)
- [`recv`](../functions/kernsprache-builtins.md#recv)
- [`send`](../functions/kernsprache-builtins.md#send)

## Ausdrücke

Ein Ausdruck liefert einen Wert. Der Vorrang der Operatoren steht in der [Spezifikation](../vjava-specification.md#operatoren-der-kernsprache).

## `literale`

**Kategorie:** Ausdruck | **Kontext:** Kernsprache, überall wo ein Ausdruck steht | **Visual-Graph-Support:** Nein | **AST-Knoten:** `IntLit`, `FloatLit`, `StringLit`, `BoolLit`, `UnitLit`, `NullLit`

### Kurzbeschreibung

Feste Werte, direkt im Quelltext geschrieben.

### Syntax

```text
42                  Int (64 Bit, nur dezimal)
1.5   1e3           Float
true  false         Bool
"Text"              String
"""mehrere Zeilen"""  String, roh, gemeinsame Einrückung entfällt
()                  Unit, der leere Wert
null                kein Wert, Typ T?
r"[a-z]+"           String ohne Escapes, als regulärer Ausdruck geprüft
regex"[a-z]+"       Regex
path"M 0 0 L 1 1"   SvgPath
color"#FF8800"      Color, auch mit Alpha: "#FF8800CC"
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `r` | Attr | Präfix | nein | keiner | Roher Text. |
| `regex` | Attr | Präfix | nein | keiner | Regulärer Ausdruck, beim Einlesen geprüft. |
| `path` | Attr | Präfix | nein | keiner | SVG-Pfad. Muss mit `M` beginnen. Befehle: `M`, `L`, `T`, `H`, `V`, `C`, `S`, `Q`, `A`, `Z`. |
| `color` | Attr | Präfix | nein | keiner | Farbe als `#RRGGBB` oder `#RRGGBBAA`. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Präfix-Literale werden beim Einlesen geprüft, nicht erst beim Ausführen.
- **Nebeneffekte/Events:** Keine.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
def zahl() -> Float = 1e3
def farbe() = color"#FF8800"
def text() -> String = """
    Erste Zeile
    Zweite Zeile
    """

label start:
    return
```

### Typische Fehler und Hinweise

- Im normalen Text wirken `\n` und `\t`. Nach jedem anderen `\` bleibt das folgende Zeichen stehen.
- Einfache Anführungszeichen gibt es hier nicht.
- Hexadezimale Zahlen und Endungen wie `5L` gibt es nur in Ausdrücken der Geschichte, nicht in der Kernsprache.
- `Regex`, `SvgPath` und `Color` kannst du nicht als Typnamen schreiben (`UNKNOWN_TYPE`). Lass den Typ weg, dann wird er ermittelt.

### Siehe auch

- [Lexik](../vjava-specification.md#literale)

## `name`

**Kategorie:** Ausdruck | **Kontext:** Kernsprache, überall wo ein Ausdruck steht | **Visual-Graph-Support:** Nein | **AST-Knoten:** `Name`

### Kurzbeschreibung

Liest einen Wert über seinen Namen.

### Syntax

```text
<Name>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Name` | Positional | Bezeichner | ja | keiner | Lokaler Name, Name des Moduls, importierter Name oder eingebaute Funktion. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Der Wert wird im Moment des Lesens geholt.
- **Nebeneffekte/Events:** Keine.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
let k = 3

def beispiel() -> Int:
    let k = 5
    return k

label start:
    return
```

### Typische Fehler und Hinweise

- Gesucht wird in dieser Reihenfolge: lokal, Modul, Importe, eingebaut.
- Unbekannt: `UNKNOWN_SYMBOL`.

### Siehe auch

- [Namensauflösung](../vjava-specification.md#namensauflösung-in-der-kernsprache)

## `wert.feld`

**Kategorie:** Ausdruck | **Kontext:** Kernsprache, überall wo ein Ausdruck steht | **Visual-Graph-Support:** Nein | **AST-Knoten:** `FieldAccess`

### Kurzbeschreibung

Liest ein Feld eines Records, eines Structs oder den Inhalt eines Newtypes. Mit Modulname davor liest du einen exportierten Namen.

### Syntax

```text
<Ausdruck>.<Feld>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Ausdruck` | Positional | Wert oder Modulname | ja | keiner | Quelle. |
| `Feld` | Positional | Feldname | ja | keiner | Gesuchtes Feld. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Beim Auswerten.
- **Nebeneffekte/Events:** Keine.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
record Punkt(x: Int, y: Int)

def beispiel() -> Int = Punkt(3, 4).y

label start:
    return
```

### Typische Fehler und Hinweise

- Unbekanntes Feld: `UNKNOWN_FIELD`. Kennt der Prüfer den Typ noch nicht und passen mehrere Records: `AMBIGUOUS_FIELD`. Schreib dann einen Typ dazu.
- Der Wert könnte `null` sein: `NULLABLE_DEREF`.

### Siehe auch

- [`?.`](#wertfeld-1)

## `wert?.feld`

**Kategorie:** Ausdruck | **Kontext:** Kernsprache, überall wo ein Ausdruck steht | **Visual-Graph-Support:** Nein | **AST-Knoten:** `SafeFieldAccess`

### Kurzbeschreibung

Liest ein Feld nur, wenn der Wert nicht `null` ist. Sonst ist das Ergebnis `null`.

### Syntax

```text
<Ausdruck>?.<Feld>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Ausdruck` | Positional | Wert vom Typ `T?` | ja | keiner | Quelle. |
| `Feld` | Positional | Feldname | ja | keiner | Gesuchtes Feld. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Beim Auswerten.
- **Nebeneffekte/Events:** Keine.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
record Held(name: String?)

def beispiel() -> String:
    let h: Held? = null
    return h?.name ?: "niemand"

label start:
    return
```

### Typische Fehler und Hinweise

- Das Ergebnis ist immer nullbar. Kombiniere es mit `?:`.

### Siehe auch

- [`?:`](#wert--ersatz)

## `wert ?: ersatz`

**Kategorie:** Ausdruck | **Kontext:** Kernsprache, überall wo ein Ausdruck steht | **Visual-Graph-Support:** Nein | **AST-Knoten:** `Elvis`

### Kurzbeschreibung

Nimmt den linken Wert, außer er ist `null`. Dann gilt der rechte. Der Name dafür ist Elvis-Operator.

### Syntax

```text
<Ausdruck> ?: <Ausdruck>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| links | Positional | `T?` | ja | keiner | Wert, der `null` sein darf. |
| rechts | Positional | `T` | ja | keiner | Ersatzwert. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Der rechte Teil wird nur bei `null` berechnet.
- **Nebeneffekte/Events:** Keine.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
def beispiel(x: Int?) -> Int = x ?: 0

label start:
    return
```

### Typische Fehler und Hinweise

- Mehrere hintereinander gelten von rechts: `a ?: b ?: c`.

### Siehe auch

- [Typ `T?`](../vjava-specification.md#typen-der-kernsprache)

## `funktion(argumente)`

**Kategorie:** Ausdruck | **Kontext:** Kernsprache, überall wo ein Ausdruck steht | **Visual-Graph-Support:** Nein | **AST-Knoten:** `Call`

### Kurzbeschreibung

Ruft eine Funktion, einen Konstruktor oder eine Methode auf.

### Syntax

```text
<Funktion>([<Argument> {, <Argument>}])
<Wert>.<Methode>([<Argument> {, <Argument>}])
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Argument` | Positional | Ausdruck | nach Bedarf der Funktion | Standardwert des Parameters | Eingabe. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Argumente von links nach rechts, dann der Rumpf.
- **Nebeneffekte/Events:** Nur die des Rumpfs.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
def plus(a: Int, b: Int = 10) -> Int = a + b

def beispiel() -> Int = plus(1) + plus(1, 2)

label start:
    return
```

### Typische Fehler und Hinweise

- `name: wert` und `..liste` als Argument gehen nur beim direkten Einlesen mit `VJavaCoreParser`. In einer Projektdatei: Parserfehler `Benannte und gespreizte Argumente sind nur beim direkten Aufruf einer Funktion desselben Moduls möglich`.

### Siehe auch

- [`def`](#def)

## `x => ausdruck`

**Kategorie:** Ausdruck | **Kontext:** Kernsprache, überall wo ein Ausdruck steht | **Visual-Graph-Support:** Nein | **AST-Knoten:** `Lambda`

### Kurzbeschreibung

Eine Funktion ohne Namen, kurz Lambda. Sie sieht die Variablen ihrer Umgebung.

### Syntax

```text
<Name> => <Ausdruck>
([<Parameter> {, <Parameter>}]) => <Ausdruck>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Parameter` | Positional | Name, optional mit Typ, oder ein Muster | nein | keine | Eingaben. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Der Rumpf läuft beim Aufruf.
- **Nebeneffekte/Events:** Nur die des Rumpfs.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
def beispiel() -> List[Int] = map([1, 2, 3], x => x * x)
def addiere() -> Int = ((a: Int, b: Int) => a + b)(2, 3)

label start:
    return
```

### Typische Fehler und Hinweise

- Der Rumpf ist genau ein Ausdruck. Für mehrere Zeilen nimm eine lokale Funktion.

### Siehe auch

- [Lokale Funktion](#def-lokal)

## `links + rechts`

**Kategorie:** Ausdruck | **Kontext:** Kernsprache, überall wo ein Ausdruck steht | **Visual-Graph-Support:** Nein | **AST-Knoten:** `Binary`

### Kurzbeschreibung

Rechnet, vergleicht oder verknüpft zwei Werte.

### Syntax

```text
<Ausdruck> <Operator> <Ausdruck>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `+` | Positional | `Int`, `Float`, `String` | nein | keiner | Plus oder Texte verbinden. |
| `-` | Positional | `Int`, `Float` | nein | keiner | Minus. |
| `*` | Positional | `Int`, `Float` | nein | keiner | Mal. |
| `/` | Positional | `Int`, `Float` | nein | keiner | Geteilt. Bei `Int` ohne Rest. |
| `%` | Positional | `Int`, `Float` | nein | keiner | Rest. Das Vorzeichen folgt der linken Zahl. |
| `==` | Positional | gleiche Typen | nein | keiner | Gleich, bei Records und Listen nach Inhalt. |
| `!=` | Positional | gleiche Typen | nein | keiner | Ungleich. |
| `<` | Positional | `Int`, `Float`, `String` | nein | keiner | Kleiner. |
| `<=` | Positional | `Int`, `Float`, `String` | nein | keiner | Kleiner oder gleich. |
| `>` | Positional | `Int`, `Float`, `String` | nein | keiner | Größer. |
| `>=` | Positional | `Int`, `Float`, `String` | nein | keiner | Größer oder gleich. |
| `&&` | Positional | `Bool` | nein | keiner | Und. Rechts wird nur bei Bedarf berechnet. |
| `\|\|` | Positional | `Bool` | nein | keiner | Oder. Rechts wird nur bei Bedarf berechnet. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Links vor rechts.
- **Nebeneffekte/Events:** Keine.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
def beispiel() -> Bool = 7 / 2 == 3 && "a" + "b" == "ab"

label start:
    return
```

### Typische Fehler und Hinweise

- `1 + 1.0` ist ein `TYPE_MISMATCH`. Wandle mit `toFloat` oder `toInt` um.
- `7 / 0` mit `Int` wirft `ArithmeticException`. `1.0 / 0.0` ergibt `Infinity`.
- Zu große `Int`-Ergebnisse laufen über und werden negativ.

### Siehe auch

- [Operatoren](../vjava-specification.md#operatoren-der-kernsprache)

## `-wert und !wert`

**Kategorie:** Ausdruck | **Kontext:** Kernsprache, überall wo ein Ausdruck steht | **Visual-Graph-Support:** Nein | **AST-Knoten:** `Unary`

### Kurzbeschreibung

Dreht das Vorzeichen (`-`) oder den Wahrheitswert (`!`) um.

### Syntax

```text
-<Ausdruck>
!<Ausdruck>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `-` | Positional | `Int`, `Float` | nein | keiner | Vorzeichen umdrehen. |
| `!` | Positional | `Bool` | nein | keiner | Nicht. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Beim Auswerten.
- **Nebeneffekte/Events:** Keine.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
def beispiel() -> Bool = !(-3 > 0)

label start:
    return
```

### Typische Fehler und Hinweise

- `not` gibt es in der Kernsprache nicht.

### Siehe auch

- [Zweistellige Operatoren](#links--rechts)

## `if then else`

**Kategorie:** Ausdruck | **Kontext:** Kernsprache, überall wo ein Ausdruck steht | **Visual-Graph-Support:** Nein | **AST-Knoten:** `IfExpr`

### Kurzbeschreibung

Wählt einen von zwei Werten.

### Syntax

```text
if <Bedingung> then <Ausdruck> else <Ausdruck>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Bedingung` | Positional | `Bool` | ja | keiner | Entscheidet. |
| `then` | Named | Ausdruck | ja | keiner | Wert bei wahr. |
| `else` | Named | Ausdruck | ja | keiner | Wert bei falsch. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Nur der gewählte Teil wird berechnet.
- **Nebeneffekte/Events:** Keine.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
def beispiel(n: Int) -> String = if n > 9 then "viel" else "wenig"

label start:
    return
```

### Typische Fehler und Hinweise

- Beide Teile brauchen denselben Typ.
- `? :` gibt es nur in Ausdrücken der Geschichte.

### Siehe auch

- [`if`-Anweisung](#if)

## `match`

**Kategorie:** Ausdruck | **Kontext:** Kernsprache, überall wo ein Ausdruck steht | **Visual-Graph-Support:** Nein | **AST-Knoten:** `Match`, `MatchArm`

### Kurzbeschreibung

Vergleicht einen Wert nacheinander mit Mustern und liefert den Wert des ersten passenden Zweigs.

### Syntax

```text
match <Ausdruck>:
    <Muster> [when <Bedingung>] => <Ausdruck>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Ausdruck` | Positional | beliebiger Wert | ja | keiner | Wert, der geprüft wird. |
| `Muster` | Positional | siehe [Muster](#muster) | ja | keiner | Form, die passen muss. |
| `when` | Named | `Bool` | nein | immer wahr | Zusatzbedingung. Sie darf die Namen aus dem Muster benutzen. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Von oben nach unten bis zum ersten Treffer.
- **Nebeneffekte/Events:** Kein Treffer: `ScriptExecutionException` mit `Kein passender match-Zweig für` und dem Wert.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
def beispiel() -> String:
    let paar = (3, true)
    return match paar:
        (0, _) => "null"
        (n, true) when n > 2 => "gross und wahr"
        _ => "anderes"

label start:
    return
```

### Typische Fehler und Hinweise

- Rechts von `=>` steht genau ein Ausdruck.
- Fehlende Fälle bei `sealed enum` und Union-Typen: Fehler `NON_EXHAUSTIVE_MATCH`. Bei allen anderen Typen: Warnung mit diesem Code.
- Ein Zweig, der nie drankommt: Warnung `UNREACHABLE_MATCH_ARM`.
- Für Werte vom Typ `T?` ist `match` ungeeignet. Nach einem Zweig `null` bleibt der Name im nächsten Zweig nullbar, und der Prüfer hält diesen Zweig fälschlich für unerreichbar. Nimm `?:` oder `if x != null`.
- Die Anweisung [`match`](kontrollfluss.md#match) in einem `label` hat eine andere Form mit `case`.

### Siehe auch

- [Muster](#muster)
- [`enum`](#enum)

## `(a, b)`

**Kategorie:** Ausdruck | **Kontext:** Kernsprache, überall wo ein Ausdruck steht | **Visual-Graph-Support:** Nein | **AST-Knoten:** `TupleLit`

### Kurzbeschreibung

Fasst mehrere Werte mit verschiedenen Typen zusammen, genannt Tupel.

### Syntax

```text
(<Ausdruck>, <Ausdruck> {, <Ausdruck>})
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Ausdruck` | Positional | beliebig | mindestens zwei | keiner | Teile des Tupels. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Teile von links nach rechts.
- **Nebeneffekte/Events:** Keine.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
def beispiel() -> Int:
    let (a, b) = (1, "x")
    return a

label start:
    return
```

### Typische Fehler und Hinweise

- An die Teile kommst du nur über ein Muster, nicht mit einer Nummer.
- `(a)` ist nur eine Klammer, kein Tupel.

### Siehe auch

- [Tupelmuster](#p-q)

## `[a, b]`

**Kategorie:** Ausdruck | **Kontext:** Kernsprache, überall wo ein Ausdruck steht | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ListLit`

### Kurzbeschreibung

Erzeugt eine unveränderliche Liste. Alle Teile haben denselben Typ.

### Syntax

```text
[[<Ausdruck> {, <Ausdruck>}]]
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Ausdruck` | Positional | gleicher Typ | nein | leere Liste | Elemente. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Elemente von links nach rechts.
- **Nebeneffekte/Events:** Keine.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
def beispiel() -> Int = fold([1, 2, 3], 0, (s, x) => s + x)

label start:
    return
```

### Typische Fehler und Hinweise

- Einen Zugriff `liste[0]` gibt es nicht. Nimm ein Listenmuster oder `fold`.
- Verschiedene Typen: `TYPE_MISMATCH`.

### Siehe auch

- [Listenmuster](#p-rest)
- [Listenabstraktion](#x-for-x-in-liste)

## `[x for x in liste]`

**Kategorie:** Ausdruck | **Kontext:** Kernsprache, überall wo ein Ausdruck steht | **Visual-Graph-Support:** Nein | **AST-Knoten:** `Call`, `Lambda`

### Kurzbeschreibung

Baut aus einer Liste eine neue. Das heißt Listenabstraktion. Intern wird daraus Filtern und Umrechnen.

### Syntax

```text
[<Ausdruck> for <Name> in <Liste> [if <Bedingung>]]
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Ausdruck` | Positional | beliebig | ja | keiner | Neues Element. |
| `for` | Named | Bezeichner | ja | keiner | Name für das aktuelle Element. |
| `in` | Named | `List[T]` | ja | keiner | Quelle. |
| `if` | Named | `Bool` | nein | alle Elemente | Filter. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Sofort, ein Element nach dem anderen.
- **Nebeneffekte/Events:** Keine.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
def beispiel() -> List[Int] = [n * n for n in [1, 2, 3, 4] if n % 2 == 0]

label start:
    return
```

### Typische Fehler und Hinweise

- Genau ein `for` und höchstens ein `if`.

### Siehe auch

- [`map`](../functions/kernsprache-builtins.md#map)
- [`filter`](../functions/kernsprache-builtins.md#filter)

## `wert |> funktion`

**Kategorie:** Ausdruck | **Kontext:** Kernsprache, überall wo ein Ausdruck steht | **Visual-Graph-Support:** Nein | **AST-Knoten:** `Call`

### Kurzbeschreibung

Reicht einen Wert als erstes Argument weiter, genannt Pipeline. So liest sich eine Kette von links nach rechts.

### Syntax

```text
<Ausdruck> |> <Funktion oder Aufruf>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| links | Positional | beliebig | ja | keiner | Erstes Argument. |
| rechts | Positional | Funktion oder Aufruf | ja | keiner | Bei `f(b)` wird daraus `f(links, b)`. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Links zuerst.
- **Nebeneffekte/Events:** Nur die der Funktionen.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
def beispiel() -> List[Int] = [3, 1] |> map(x => x + 1) |> filter(x => x > 2)

label start:
    return
```

### Typische Fehler und Hinweise

- Schwächster Operator von allen.

### Siehe auch

- [`>>`](#f--g)

## `f >> g`

**Kategorie:** Ausdruck | **Kontext:** Kernsprache, überall wo ein Ausdruck steht | **Visual-Graph-Support:** Nein | **AST-Knoten:** `Lambda`

### Kurzbeschreibung

Verbindet zwei Funktionen zu einer neuen: erst `f`, dann `g`.

### Syntax

```text
<Funktion> >> <Funktion>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| links | Positional | Funktion mit einem Parameter | ja | keiner | Läuft zuerst. |
| rechts | Positional | Funktion mit einem Parameter | ja | keiner | Bekommt das Ergebnis. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Die neue Funktion läuft erst beim Aufruf.
- **Nebeneffekte/Events:** Keine.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
def plus_eins(x: Int) -> Int = x + 1
def doppelt(x: Int) -> Int = x * 2

def beispiel() -> Int = (plus_eins >> doppelt)(5)

label start:
    return
```

### Typische Fehler und Hinweise

- `>>` ist kein Bit-Operator.

### Siehe auch

- [`|>`](#wert--funktion)

## `ergebnis?`

**Kategorie:** Ausdruck | **Kontext:** Kernsprache, überall wo ein Ausdruck steht | **Visual-Graph-Support:** Nein | **AST-Knoten:** `Match`, `ReturnStmt`

### Kurzbeschreibung

Packt ein Ergebnis aus oder beendet die Funktion sofort mit dem Fehlerwert.

### Syntax

```text
<Ausdruck>?
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Ausdruck` | Positional | selbst angelegter Typ namens `Result` oder `Option` | ja | keiner | Bei `Ok(x)` oder `Some(x)` ist das Ergebnis `x`. Sonst kehrt die Funktion mit diesem Wert zurück. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Beim Auswerten.
- **Nebeneffekte/Events:** Kann die Funktion vorzeitig beenden.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
enum Result[T, E]:
    Ok(value: T), Err(error: E)

def teile(a: Int, b: Int) -> Result[Int, String] = if b == 0 then Err("durch null") else Ok(a / b)

def beispiel() -> Result[Int, String]:
    let x = teile(8, 2)?
    let y = teile(x, 0)?
    return Ok(y)

label start:
    return
```

### Typische Fehler und Hinweise

- Das Ergebnis ist `Err(error=durch null)`.
- Die Funktion muss selbst `Result` oder `Option` liefern. Sonst: `INVALID_TRY_OPERATOR`.
- `?` muss der zuerst ausgewertete Teil der Anweisung sein.

### Siehe auch

- [`enum`](#enum)

## Muster

Ein Muster beschreibt die Form eines Werts. Es steht links von `=>` in [`match`](#match). In `let` und in Parametern darfst du Muster benutzen, die den Wert nur zerlegen. Ein Name mit kleinem Anfang legt eine neue Bindung an. Ein Name mit großem Anfang meint eine Variante oder einen Konstruktor.

## `_`

**Kategorie:** Muster | **Kontext:** Kernsprache, `match`-Zweig, `let` und Parameter | **Visual-Graph-Support:** Nein | **AST-Knoten:** `WildcardPattern`

### Kurzbeschreibung

Passt auf alles und merkt sich nichts.

### Syntax

```text
_
```

### Argumente

Keine Argumente.

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Beim Vergleich im jeweiligen Zweig.
- **Nebeneffekte/Events:** Keine.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
def beispiel(n: Int) -> Bool:
    return match n:
        0 => true
        _ => false

label start:
    return
```

### Typische Fehler und Hinweise

- Setz `_` immer ans Ende. Zweige danach laufen nie.

### Siehe auch

- [`match`](#match)

## `name (muster)`

**Kategorie:** Muster | **Kontext:** Kernsprache, `match`-Zweig, `let` und Parameter | **Visual-Graph-Support:** Nein | **AST-Knoten:** `BindPattern`

### Kurzbeschreibung

Passt auf alles und gibt dem Wert einen Namen.

### Syntax

```text
<name>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `name` | Positional | Bezeichner mit kleinem Anfang | ja | keiner | Neue Bindung, gültig in `when` und im Ergebnis. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Beim Vergleich im jeweiligen Zweig.
- **Nebeneffekte/Events:** Keine.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
def beispiel(n: Int) -> Int:
    return match n:
        0 => 100
        rest => rest * 2

label start:
    return
```

### Typische Fehler und Hinweise

- Der Name vergleicht nicht mit einer vorhandenen Variablen. Er verdeckt sie. Zum Vergleichen nimm `when`.

### Siehe auch

- [`_`](#_)

## `literal (muster)`

**Kategorie:** Muster | **Kontext:** Kernsprache, `match`-Zweig | **Visual-Graph-Support:** Nein | **AST-Knoten:** `LiteralPattern`

### Kurzbeschreibung

Passt, wenn der Wert gleich dem Literal ist.

### Syntax

```text
<Zahl> | -<Zahl> | "<Text>" | true | false | null
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Literal` | Positional | `Int`, `Float`, `String`, `Bool`, `null` | ja | keiner | Vergleichswert. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Beim Vergleich im jeweiligen Zweig.
- **Nebeneffekte/Events:** Keine.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
def beispiel(n: Int) -> String:
    return match n:
        -1 => "minus eins"
        42 => "Antwort"
        _ => "andere Zahl"

label start:
    return
```

### Typische Fehler und Hinweise

- Das Literal muss zum Typ des Werts passen: `TYPE_MISMATCH`.
- `true` und `false` zusammen decken `Bool` vollständig ab.

### Siehe auch

- [Literale](#literale)

## `Name(muster)`

**Kategorie:** Muster | **Kontext:** Kernsprache, `match`-Zweig, `let` und Parameter | **Visual-Graph-Support:** Nein | **AST-Knoten:** `CtorPattern`

### Kurzbeschreibung

Passt auf eine Variante oder einen Record und zerlegt die Felder.

### Syntax

```text
<Name>[(<Muster> {, <Muster>})]
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Name` | Positional | Variante, Record oder aktives Muster | ja | keiner | Beginnt groß. |
| `Muster` | Positional | Muster | eins pro Feld | keiner | In der Reihenfolge der Felder. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Beim Vergleich im jeweiligen Zweig.
- **Nebeneffekte/Events:** Keine.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
enum Form:
    Kreis(r: Int), Rechteck(b: Int, h: Int)

def flaeche(f: Form) -> Int:
    return match f:
        Kreis(r) => 3 * r * r
        Rechteck(b, h) => b * h

def beispiel() -> Int = flaeche(Rechteck(2, 5))

label start:
    return
```

### Typische Fehler und Hinweise

- Falsche Anzahl: `ARITY_MISMATCH`.
- Unbekannter Name: `UNKNOWN_SYMBOL` mit `Unbekannter Konstruktor`.

### Siehe auch

- [`enum`](#enum)
- [`Name.unapply`](#nameunapply)

## `(p, q)`

**Kategorie:** Muster | **Kontext:** Kernsprache, `match`-Zweig, `let` und Parameter | **Visual-Graph-Support:** Nein | **AST-Knoten:** `TuplePattern`

### Kurzbeschreibung

Zerlegt ein Tupel.

### Syntax

```text
(<Muster>, <Muster> {, <Muster>})
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Muster` | Positional | Muster | eins pro Teil | keiner | Teilmuster. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Beim Vergleich im jeweiligen Zweig.
- **Nebeneffekte/Events:** Keine.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
def beispiel() -> Int = summe((3, 4))

def summe((a, b): (Int, Int)) -> Int = a + b

label start:
    return
```

### Typische Fehler und Hinweise

- Mit `..rest` am Ende, also `(a, ..rest)`, wird daraus ein Listenmuster. Es passt dann nur auf Listen, nicht auf Tupel.

### Siehe auch

- [Tupel](#a-b)

## `[p, ..rest]`

**Kategorie:** Muster | **Kontext:** Kernsprache, `match`-Zweig, `let` und Parameter | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ListPattern`

### Kurzbeschreibung

Zerlegt eine Liste. `..rest` sammelt die übrigen Elemente.

### Syntax

```text
[]
[<Muster> {, <Muster>}]
[<Muster> {, <Muster>}, ..<Name>]
[<Muster> {, <Muster>}, ..]
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Muster` | Positional | Muster | nein | leere Liste | Elemente am Anfang. |
| `..` | Attr | optional mit Name | nein | Länge muss genau passen | Beliebig viele weitere Elemente, auch keine. Nur am Ende erlaubt. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Beim Vergleich im jeweiligen Zweig.
- **Nebeneffekte/Events:** Keine.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
def summe(xs: List[Int]) -> Int:
    return match xs:
        [] => 0
        [kopf, ..rest] => kopf + summe(rest)

def beispiel() -> Int = summe([1, 2, 3])

label start:
    return
```

### Typische Fehler und Hinweise

- `[]` und `[kopf, ..rest]` zusammen decken alle Listen ab.

### Siehe auch

- [Liste](#a-b-1)
- [`fold`](../functions/kernsprache-builtins.md#fold)

## `name: Typ`

**Kategorie:** Muster | **Kontext:** Kernsprache, `match`-Zweig | **Visual-Graph-Support:** Nein | **AST-Knoten:** `TypePattern`

### Kurzbeschreibung

Passt, wenn der Wert eines Union-Typs gerade diesen Typ hat.

### Syntax

```text
<name>: <Typ>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `name` | Positional | Bezeichner | ja | keiner | Bindung mit dem genauen Typ. |
| `Typ` | Positional | Mitglied des Union-Typs | ja | keiner | Gesuchter Typ. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Beim Vergleich im jeweiligen Zweig.
- **Nebeneffekte/Events:** Keine.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
def zeige(x: Int | String) -> String:
    return match x:
        n: Int => "Zahl " + str(n)
        s: String => "Text " + s

def beispiel() -> String = zeige(3)

label start:
    return
```

### Typische Fehler und Hinweise

- Fehlt ein Mitglied: Fehler `NON_EXHAUSTIVE_MATCH`.
- `newtype` geht hier nicht.

### Siehe auch

- [Union-Typen](../vjava-specification.md#typen-der-kernsprache)

## Annotationen und Effekte

Eine Annotation steht vor einer Funktion oder einem Datentyp und beginnt mit `@`. Sie darf in einer eigenen Zeile stehen. Mehrere hintereinander sind erlaubt. Eine unbekannte Annotation bricht das Einlesen ab und nennt die erlaubten Namen.

## `@tailrec`

**Kategorie:** Annotation | **Kontext:** Kernsprache, vor `def` oder `fn` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `FunctionDecl`

### Kurzbeschreibung

Verlangt, dass der Selbstaufruf der letzte Schritt ist. Dann läuft die Rekursion als Schleife und braucht keinen Stapelspeicher.

### Syntax

```text
@tailrec
def <Name>(<Parameter>) = <Ausdruck>
```

### Argumente

Keine Argumente.

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Prüfung vor dem Start, Wirkung im Interpreter und im Bytecode.
- **Nebeneffekte/Events:** Keine.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
@tailrec
def summe(n: Int, bisher: Int) -> Int = if n == 0 then bisher else summe(n - 1, bisher + n)

def beispiel() -> Int = summe(1000000, 0)

label start:
    return
```

### Typische Fehler und Hinweise

- Rechnest du nach dem Selbstaufruf noch weiter: `INVALID_TAILREC`.

### Siehe auch

- [`def`](#def)

## `@inline`

**Kategorie:** Annotation | **Kontext:** Kernsprache, vor `def` oder `fn` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `FunctionDecl`

### Kurzbeschreibung

Bittet darum, eine kleine Funktion direkt an der Aufrufstelle einzusetzen.

### Syntax

```text
@inline
def <Name>(<Parameter>) = <Ausdruck>
```

### Argumente

Keine Argumente.

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Nur beim Übersetzen mit `VJavaBytecodeEmitter`.
- **Nebeneffekte/Events:** Keine. Der Interpreter beachtet sie nicht.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
@inline
def quadrat(x: Int) -> Int = x * x

label start:
    return
```

### Typische Fehler und Hinweise

- Am Ergebnis ändert sich nichts.

### Siehe auch

- [`@hot`](#hot)

## `@pure`

**Kategorie:** Annotation | **Kontext:** Kernsprache, vor `def` oder `fn` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `FunctionDecl`

### Kurzbeschreibung

Verspricht, dass die Funktion keine Modulvariable ändert. Der Prüfer kontrolliert das, auch über aufgerufene Funktionen hinweg.

### Syntax

```text
@pure
def <Name>(<Parameter>) = <Ausdruck>
```

### Argumente

Keine Argumente.

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Beim Einlesen und Prüfen.
- **Nebeneffekte/Events:** Keine.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
let faktor = 3

@pure
def mal(x: Int) -> Int = x * faktor

label start:
    return
```

### Typische Fehler und Hinweise

- Schreibzugriff auf eine Modulvariable: `IMPURE_IN_PURE_FN`.
- Lesen ist erlaubt. `print` wird nicht beanstandet.

### Siehe auch

- [Effekte](#effekt)

## `@serializable`

**Kategorie:** Annotation | **Kontext:** Kernsprache, vor `def` oder `fn` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `FunctionDecl`

### Kurzbeschreibung

Wird gelesen und gespeichert, hat aber derzeit keine Wirkung.

### Syntax

```text
@serializable
def <Name>(<Parameter>) = <Ausdruck>
```

### Argumente

Keine Argumente.

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Nur beim Einlesen.
- **Nebeneffekte/Events:** Keine.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
@serializable
def eins() -> Int = 1

label start:
    return
```

### Typische Fehler und Hinweise

- Für JSON gibt es [`@derive(Json)`](#derive).

### Siehe auch

- [`@derive`](#derive)

## `@deprecated`

**Kategorie:** Annotation | **Kontext:** Kernsprache, vor `def` oder `fn` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `FunctionDecl`

### Kurzbeschreibung

Kennzeichnet eine Funktion als veraltet. Wer sie benutzt, bekommt eine Warnung mit deinem Hinweis.

### Syntax

```text
@deprecated("<Hinweis>")
@deprecated
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Hinweis` | Positional | Text in `"` | nein | keiner | Steht in der Warnung. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Beim Einlesen und Prüfen.
- **Nebeneffekte/Events:** Keine.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
@deprecated("nimm neu")
def alt() -> Int = 1

def neu() -> Int = 2

label start:
    return
```

### Typische Fehler und Hinweise

- Jede Benutzung ergibt die Warnung `DEPRECATED_SYMBOL`. Diese Warnung zeigt auch der Linter.
- Ohne Hinweistext gibt es keine Warnung.

### Siehe auch

- [Diagnosen](../diagnostics-and-lints.md)

## `@hot`

**Kategorie:** Annotation | **Kontext:** Kernsprache, vor `def` oder `fn` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `FunctionDecl`

### Kurzbeschreibung

Kennzeichnet eine Funktion, die sehr oft läuft. Kurze Zählschleifen darin werden ausgerollt, also als einzelne Schritte hintereinander geschrieben.

### Syntax

```text
@hot
def <Name>(<Parameter>):
    <Anweisungen>
```

### Argumente

Keine Argumente.

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Nur auf dem Weg zum Bytecode, über `VJavaLoopUnroller`.
- **Nebeneffekte/Events:** Keine. Der Interpreter beachtet sie nicht.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
@hot
def summe() -> Int:
    var s = 0
    var i = 0
    while i < 8:
        s = s + i
        i = i + 1
    return s

label start:
    return
```

### Typische Fehler und Hinweise

- Ausgerollt wird nur die Form `var i = 0`, `while i < N:`, letzte Zeile `i = i + 1`, mit höchstens 16 Runden und ohne neue Namen im Rumpf.

### Siehe auch

- [`while`](#while)

## `@async_iter`

**Kategorie:** Annotation | **Kontext:** Kernsprache, vor `async def` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `FunctionDecl`

### Kurzbeschreibung

Macht aus einer asynchronen Funktion eine Quelle: Jedes `yield` sendet in einen Kanal. Am Ende wird der Kanal geschlossen.

### Syntax

```text
@async_iter
async def <Name>(<Kanal>: Channel[<Typ>]):
    <Anweisungen mit yield>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Kanal` | Positional | Parameter vom Typ `Channel[T]` | ja | keiner | Ziel der Werte. Weitere Parameter sind erlaubt. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Pausiert bei jedem `yield`, bis der Wert angenommen ist.
- **Nebeneffekte/Events:** Schließt den Kanal am Ende.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
@async_iter
async def zaehle(n: Int, ziel: Channel[Int]):
    var i = 0
    while i < n:
        yield i
        i = i + 1

async def beispiel() -> Int:
    let kanal: Channel[Int] = channel(0)
    var summe = 0
    task_scope s:
        spawn(s, zaehle(4, kanal))
        var wert = await recv(kanal)
        while wert != null:
            summe = summe + (wert ?: 0)
            wert = await recv(kanal)
    return summe

label start:
    return
```

### Typische Fehler und Hinweise

- Ohne `async def` oder ohne Kanal-Parameter: `@async_iter erwartet 'async def' mit einem Parameter vom Typ Channel[T]`.

### Siehe auch

- [`gen fn`](#gen-fn)
- [`channel`](../functions/kernsprache-builtins.md#channel)

## `@trace`

**Kategorie:** Annotation | **Kontext:** Kernsprache, vor `def` oder `fn` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `FunctionDecl`

### Kurzbeschreibung

Schreibt bei jedem Eintritt in die Funktion ein Ereignis mit, um Abläufe zu untersuchen.

### Syntax

```text
@trace
def <Name>(<Parameter>) = <Ausdruck>
```

### Argumente

Keine Argumente.

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Nur im Bytecode und nur, wenn `VJavaBytecodeEmitter.emit(checked, module, optimize, true)` benutzt wird.
- **Nebeneffekte/Events:** Ein JSON-Ereignis, abholbar mit `VJavaTraceHooks.drain()`.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
@trace
def schritt(n: Int) -> Int = n + 1

label start:
    return
```

### Typische Fehler und Hinweise

- Im Interpreter passiert nichts.
- Nicht verwechseln mit der Funktion [`trace`](../functions/kernsprache-builtins.md#trace).

### Siehe auch

- [`trace`](../functions/kernsprache-builtins.md#trace)

## `@derive`

**Kategorie:** Annotation | **Kontext:** Kernsprache, vor `record`, `struct` und `enum` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `RecordDecl`, `EnumDecl`

### Kurzbeschreibung

Bittet um fertige Hilfen für einen Datentyp.

### Syntax

```text
@derive(<Name> {, <Name>})
record <Name>(<Felder>)
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Eq` | Positional | fester Name | nein | keiner | Vergleich. |
| `Hash` | Positional | fester Name | nein | keiner | Hashwert. |
| `Json` | Positional | fester Name | nein | keiner | Umwandlung nach und aus JSON. |
| `Debug` | Positional | fester Name | nein | keiner | Lesbarer Text. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Erst wenn Java-Code `VJavaDerive.elaborate(unit)` aufruft.
- **Nebeneffekte/Events:** Keine.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
@derive(Eq, Hash, Json, Debug)
record Punkt(x: Int, y: Int)

label start:
    return
```

### Typische Fehler und Hinweise

- Im Skript entstehen dadurch keine neuen Methoden. Die Hilfen (`eq`, `hash`, `debug`, `toJson`, `fromJson`) gibt es nur in Java.
- `==` und `str` funktionieren bei Records auch ohne diese Annotation.
- Anderer Name: `Unbekanntes Derive-Trait oder Annotation`.

### Siehe auch

- [`record`](#record)
- [`enum`](#enum)

## `!effekt`

**Kategorie:** Effekt | **Kontext:** Kernsprache, Kopf von `def` oder `fn` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `FunctionDecl`

### Kurzbeschreibung

Macht Nebenwirkungen sichtbar. Wer eine Funktion mit Effekt aufruft, muss den Effekt selbst angeben.

### Syntax

```text
def <Name>(<Parameter>) -> <Typ> !<Effekt> {!<Effekt>} = <Ausdruck>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Effekt` | Positional | Bezeichner | ja | keiner | Frei wählbar, üblich sind `io`, `scene` und `state`. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt/Lebenszyklus:** Nur bei der Prüfung.
- **Nebeneffekte/Events:** Keine zur Laufzeit.
- **Persistenz im Savegame:** Keine. Werte der Kernsprache gehören nicht zum Spielstand.

### Minimalbeispiel

```vjava
def melde(text: String) -> Unit !io = print(text)

def beispiel() -> Unit !io = melde("Hallo")

label start:
    return
```

### Typische Fehler und Hinweise

- Fehlt der Effekt beim Aufrufer: `UNDECLARED_EFFECT`.
- Eingebaute Funktionen wie `print` tragen keinen Effekt. Du musst ihn selbst angeben.

### Siehe auch

- [`@pure`](#pure)
