# Eingebaute Funktionen der Kernsprache

Diese Funktionen kennt die [Kernsprache](../statements/kernsprache.md) ohne Import. Sie gelten nicht für Ausdrücke in einem `label`, denn die Geschichte führt keine Kernfunktionen aus. Dort gilt [Ausdrücke, Methoden und Funktionen](ausdruecke-und-methoden.md).

Eine eigene Funktion mit demselben Namen verdeckt die eingebaute. `T`, `A` und `B` stehen für beliebige Typen. `Async[T]` ist eine Aufgabe, deren Ergebnis du mit [`await`](../statements/kernsprache.md#await) abholst.

| Gruppe | Funktionen |
| :--- | :--- |
| Ausgabe und Umwandlung | `print`, `str`, `toFloat`, `toInt`, `trace` |
| Rechnen | `sqrt`, `atan2` |
| Listen und Generatoren | `map`, `filter`, `fold`, `take` |
| Zeit | `frame`, `sleep` |
| Kanäle | `channel`, `send`, `recv`, `close` |
| Aufgaben | `spawn`, `cancel`, `cancel_task`, `is_cancelled`, `await_all`, `await_race` |
| Methoden einfacher Typen | `compare`, `clone` |

## `print`

**Kategorie:** Ausgabe | **Kontext:** Kernsprache, überall wo ein Ausdruck steht | **Visual-Graph-Support:** Nein

**Herkunft:** eingebaut (`VJavaCoreInterpreter`) | **Thread-Safety:** Nicht threadsicher. Ein Interpreter gehört zu einem Thread.

### Kurzbeschreibung

Schreibt einen Wert in das Protokoll des Interpreters. Auf der Bühne erscheint nichts.

### Signaturen & Überladungen

```text
print[A](wert: A) -> Unit
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `wert` | `A` | beliebig | ja | keiner | Wird wie mit `str` in Text umgewandelt. |

### Rückgabewert

- **Typ:** `Unit`
- **Bedeutung:** kein Wert, geschrieben `()`

### Fehler / Exceptions

Keine eigenen Fehler.

### Beispiel

```vjava
def beispiel() -> Unit:
    print("Punkte: " + str(3))

label start:
    return
```

Java-Code liest das Protokoll mit `VJavaCoreInterpreter.output()`.

## `str`

**Kategorie:** Umwandlung | **Kontext:** Kernsprache, überall wo ein Ausdruck steht | **Visual-Graph-Support:** Nein

**Herkunft:** eingebaut (`VJavaCoreInterpreter`) | **Thread-Safety:** Nicht threadsicher. Ein Interpreter gehört zu einem Thread.

### Kurzbeschreibung

Macht aus jedem Wert einen Text.

### Signaturen & Überladungen

```text
str[A](wert: A) -> String
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `wert` | `A` | beliebig | ja | keiner | Wert. |

### Rückgabewert

- **Typ:** `String`
- **Bedeutung:** zum Beispiel `[1, 2]`, `(1, a)`, `Punkt(x=1, y=2)`, `()` oder `null`

### Fehler / Exceptions

Keine eigenen Fehler.

### Beispiel

```vjava
def beispiel() -> String = str([1, 2]) + str(true)

label start:
    return
```

## `toFloat`

**Kategorie:** Umwandlung | **Kontext:** Kernsprache, überall wo ein Ausdruck steht | **Visual-Graph-Support:** Nein

**Herkunft:** eingebaut (`VJavaCoreInterpreter`) | **Thread-Safety:** Nicht threadsicher. Ein Interpreter gehört zu einem Thread.

### Kurzbeschreibung

Macht aus einer ganzen Zahl eine Kommazahl.

### Signaturen & Überladungen

```text
toFloat(wert: Int) -> Float
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `wert` | `Int` | beliebig | ja | keiner | Ganze Zahl. |

### Rückgabewert

- **Typ:** `Float`
- **Bedeutung:** gleicher Wert als Kommazahl

### Fehler / Exceptions

Keine eigenen Fehler.

### Beispiel

```vjava
def beispiel() -> Float = toFloat(7) / 2.0

label start:
    return
```

Eine automatische Umwandlung gibt es nicht.

## `toInt`

**Kategorie:** Umwandlung | **Kontext:** Kernsprache, überall wo ein Ausdruck steht | **Visual-Graph-Support:** Nein

**Herkunft:** eingebaut (`VJavaCoreInterpreter`) | **Thread-Safety:** Nicht threadsicher. Ein Interpreter gehört zu einem Thread.

### Kurzbeschreibung

Macht aus einer Kommazahl eine ganze Zahl. Nachkommastellen fallen weg.

### Signaturen & Überladungen

```text
toInt(wert: Float) -> Int
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `wert` | `Float` | beliebig | ja | keiner | Kommazahl. |

### Rückgabewert

- **Typ:** `Int`
- **Bedeutung:** `2.9` wird `2`. Zu große Werte werden zur größten `Int`-Zahl, `NaN` wird `0`.

### Fehler / Exceptions

Keine eigenen Fehler.

### Beispiel

```vjava
def beispiel() -> Int = toInt(2.9)

label start:
    return
```

## `trace`

**Kategorie:** Ausgabe | **Kontext:** Kernsprache, überall wo ein Ausdruck steht | **Visual-Graph-Support:** Nein

**Herkunft:** eingebaut (`VJavaCoreInterpreter`) | **Thread-Safety:** Nicht threadsicher. Ein Interpreter gehört zu einem Thread.

### Kurzbeschreibung

Merkt sich eine Zahl für Tests und Messungen.

### Signaturen & Überladungen

```text
trace(wert: Int) -> Unit
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `wert` | `Int` | beliebig | ja | keiner | Zahl. |

### Rückgabewert

- **Typ:** `Unit`
- **Bedeutung:** kein Wert, geschrieben `()`

### Fehler / Exceptions

Keine eigenen Fehler.

### Beispiel

```vjava
def beispiel() -> Unit:
    trace(1)
    trace(2)

label start:
    return
```

Java-Code liest die Zahlen mit `traceSnapshot()` und leert sie mit `clearTrace()`. Die Annotation [`@trace`](../statements/kernsprache.md#trace) ist etwas anderes.

## `sqrt`

**Kategorie:** Rechnen | **Kontext:** Kernsprache, überall wo ein Ausdruck steht | **Visual-Graph-Support:** Nein

**Herkunft:** eingebaut (`VJavaCoreInterpreter`) | **Thread-Safety:** Nicht threadsicher. Ein Interpreter gehört zu einem Thread.

### Kurzbeschreibung

Quadratwurzel.

### Signaturen & Überladungen

```text
sqrt(wert: Float) -> Float
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `wert` | `Float` | beliebig | ja | keiner | Kommazahl. |

### Rückgabewert

- **Typ:** `Float`
- **Bedeutung:** Wurzel, bei negativen Zahlen `NaN`

### Fehler / Exceptions

Keine eigenen Fehler.

### Beispiel

```vjava
def beispiel() -> Float = sqrt(16.0)

label start:
    return
```

## `atan2`

**Kategorie:** Rechnen | **Kontext:** Kernsprache, überall wo ein Ausdruck steht | **Visual-Graph-Support:** Nein

**Herkunft:** eingebaut (`VJavaCoreInterpreter`) | **Thread-Safety:** Nicht threadsicher. Ein Interpreter gehört zu einem Thread.

### Kurzbeschreibung

Winkel vom Nullpunkt zu einem Punkt.

### Signaturen & Überladungen

```text
atan2(y: Float, x: Float) -> Float
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `y` | `Float` | beliebig | ja | keiner | Höhe. Sie steht zuerst. |
| `x` | `Float` | beliebig | ja | keiner | Breite. |

### Rückgabewert

- **Typ:** `Float`
- **Bedeutung:** Winkel in Radiant von -π bis π

### Fehler / Exceptions

Keine eigenen Fehler.

### Beispiel

```vjava
def beispiel() -> Float = atan2(1.0, 1.0)

label start:
    return
```

## `map`

**Kategorie:** Listen | **Kontext:** Kernsprache, überall wo ein Ausdruck steht | **Visual-Graph-Support:** Nein

**Herkunft:** eingebaut (`VJavaCoreInterpreter`) | **Thread-Safety:** Nicht threadsicher. Ein Interpreter gehört zu einem Thread.

### Kurzbeschreibung

Wendet eine Funktion auf jedes Element an.

### Signaturen & Überladungen

```text
map[A, B](liste: List[A], f: (A) -> B) -> List[B]
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `liste` | `List[A]` | beliebig | ja | keiner | Quelle. |
| `f` | `(A) -> B` | beliebig | ja | keiner | Umrechnung. |

### Rückgabewert

- **Typ:** `List[B]`
- **Bedeutung:** neue Liste mit gleicher Länge

### Fehler / Exceptions

Keine eigenen Fehler.

### Beispiel

```vjava
def beispiel() -> List[Int] = map([1, 2, 3], x => x * 10)

label start:
    return
```

## `filter`

**Kategorie:** Listen | **Kontext:** Kernsprache, überall wo ein Ausdruck steht | **Visual-Graph-Support:** Nein

**Herkunft:** eingebaut (`VJavaCoreInterpreter`) | **Thread-Safety:** Nicht threadsicher. Ein Interpreter gehört zu einem Thread.

### Kurzbeschreibung

Behält nur Elemente, für die eine Bedingung gilt.

### Signaturen & Überladungen

```text
filter[A](liste: List[A], f: (A) -> Bool) -> List[A]
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `liste` | `List[A]` | beliebig | ja | keiner | Quelle. |
| `f` | `(A) -> Bool` | beliebig | ja | keiner | Bedingung. |

### Rückgabewert

- **Typ:** `List[A]`
- **Bedeutung:** neue Liste in gleicher Reihenfolge

### Fehler / Exceptions

Keine eigenen Fehler.

### Beispiel

```vjava
def beispiel() -> List[Int] = filter([1, 2, 3], x => x > 1)

label start:
    return
```

## `fold`

**Kategorie:** Listen | **Kontext:** Kernsprache, überall wo ein Ausdruck steht | **Visual-Graph-Support:** Nein

**Herkunft:** eingebaut (`VJavaCoreInterpreter`) | **Thread-Safety:** Nicht threadsicher. Ein Interpreter gehört zu einem Thread.

### Kurzbeschreibung

Fasst eine Liste zu einem Wert zusammen, zum Beispiel zu einer Summe.

### Signaturen & Überladungen

```text
fold[A, B](liste: List[A], start: B, f: (B, A) -> B) -> B
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `liste` | `List[A]` | beliebig | ja | keiner | Quelle. |
| `start` | `B` | beliebig | ja | keiner | Startwert, zugleich Ergebnis bei leerer Liste. |
| `f` | `(B, A) -> B` | beliebig | ja | keiner | Bekommt den bisherigen Wert und das nächste Element. |

### Rückgabewert

- **Typ:** `B`
- **Bedeutung:** letzter Zwischenstand

### Fehler / Exceptions

Keine eigenen Fehler.

### Beispiel

```vjava
def beispiel() -> Int = fold([1, 2, 3], 0, (summe, x) => summe + x)

label start:
    return
```

So zählst du die Elemente: `fold(liste, 0, (n, x) => n + 1)`. Eine Funktion für die Länge gibt es nicht.

## `take`

**Kategorie:** Generatoren | **Kontext:** Kernsprache, überall wo ein Ausdruck steht | **Visual-Graph-Support:** Nein

**Herkunft:** eingebaut (`VJavaCoreInterpreter`) | **Thread-Safety:** Nicht threadsicher. Ein Interpreter gehört zu einem Thread.

### Kurzbeschreibung

Holt die nächsten Werte aus einem Generator.

### Signaturen & Überladungen

```text
take[A](quelle: Gen[A], anzahl: Int) -> List[A]
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `quelle` | `Gen[A]` | beliebig | ja | keiner | Aufruf einer `gen fn`. |
| `anzahl` | `Int` | 0 oder weniger ergibt eine leere Liste | ja | keiner | Höchstzahl der Werte. |

### Rückgabewert

- **Typ:** `List[A]`
- **Bedeutung:** höchstens `anzahl` Werte, weniger wenn der Generator endet

### Fehler / Exceptions

Keine eigenen Fehler.

### Beispiel

```vjava
gen fn gerade() -> Int:
    var n = 2
    while true:
        yield n
        n = n + 2

def beispiel() -> List[Int] = take(gerade(), 3)

label start:
    return
```

Der Generator behält seinen Stand. Ein zweites `take` macht dort weiter.

## `frame`

**Kategorie:** Zeit | **Kontext:** Kernsprache, Aufruf überall, Warten nur in `async def` | **Visual-Graph-Support:** Nein

**Herkunft:** eingebaut (`VJavaCoreInterpreter`) | **Thread-Safety:** Nicht threadsicher. Ein Interpreter gehört zu einem Thread.

### Kurzbeschreibung

Wartet bis zum nächsten Bild.

### Signaturen & Überladungen

```text
frame() -> Async[Float]
```

### Argumente (`args`)

Keine Argumente.

### Rückgabewert

- **Typ:** `Async[Float]`
- **Bedeutung:** vergangene Zeit in Sekunden, also das `dt` des letzten `update(dt)`

### Fehler / Exceptions

Keine eigenen Fehler.

### Beispiel

```vjava
async def warte_drei_bilder() -> Float:
    var zeit = 0.0
    var n = 0
    while n < 3:
        let dt = await frame()
        zeit = zeit + dt
        n = n + 1
    return zeit

label start:
    return
```

## `sleep`

**Kategorie:** Zeit | **Kontext:** Kernsprache, Aufruf überall, Warten nur in `async def` | **Visual-Graph-Support:** Nein

**Herkunft:** eingebaut (`VJavaCoreInterpreter`) | **Thread-Safety:** Nicht threadsicher. Ein Interpreter gehört zu einem Thread.

### Kurzbeschreibung

Wartet eine Zeit lang, ohne andere Aufgaben anzuhalten.

### Signaturen & Überladungen

```text
sleep(sekunden: Float) -> Async[Unit]
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `sekunden` | `Float` | beliebig | ja | keiner | Wartezeit in Sekunden. |

### Rückgabewert

- **Typ:** `Async[Unit]`
- **Bedeutung:** kein Wert

### Fehler / Exceptions

Keine eigenen Fehler.

### Beispiel

```vjava
async def beispiel() -> Int:
    await sleep(0.5)
    return 1

label start:
    return
```

Die Zeit zählt über `CoroutineScheduler.update(dt)`, nicht über die Uhr. Ohne `update` vergeht keine Zeit.

## `channel`

**Kategorie:** Kanäle | **Kontext:** Kernsprache, überall wo ein Ausdruck steht | **Visual-Graph-Support:** Nein

**Herkunft:** eingebaut (`VJavaCoreInterpreter`) | **Thread-Safety:** Nicht threadsicher. Ein Interpreter gehört zu einem Thread.

### Kurzbeschreibung

Legt einen Kanal an, über den Aufgaben Werte austauschen.

### Signaturen & Überladungen

```text
channel[A](platz: Int) -> Channel[A]
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `platz` | `Int` | ab 0 | ja | keiner | So viele Werte passen hinein, ohne dass jemand empfängt. Bei `0` treffen sich Sender und Empfänger direkt. |

### Rückgabewert

- **Typ:** `Channel[A]`
- **Bedeutung:** neuer, offener Kanal

### Fehler / Exceptions

| Fehler | Wann |
| :--- | :--- |
| `ScriptExecutionException`: `Kanalkapazität darf nicht negativ sein` | `platz` kleiner als 0 |

### Beispiel

```vjava
async def beispiel() -> Int:
    let kanal: Channel[Int] = channel(1)
    await send(kanal, 7)
    let wert = await recv(kanal)
    return wert ?: 0

label start:
    return
```

Schreib den Typ dazu, wenn er sich nicht aus der Benutzung ergibt.

## `send`

**Kategorie:** Kanäle | **Kontext:** Kernsprache, Aufruf überall, Warten nur in `async def` | **Visual-Graph-Support:** Nein

**Herkunft:** eingebaut (`VJavaCoreInterpreter`) | **Thread-Safety:** Nicht threadsicher. Ein Interpreter gehört zu einem Thread.

### Kurzbeschreibung

Legt einen Wert in einen Kanal.

### Signaturen & Überladungen

```text
send[A](kanal: Channel[A], wert: A) -> Async[Unit]
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `kanal` | `Channel[A]` | beliebig | ja | keiner | Ziel. |
| `wert` | `A` | beliebig | ja | keiner | Wert. |

### Rückgabewert

- **Typ:** `Async[Unit]`
- **Bedeutung:** fertig, sobald der Kanal den Wert angenommen hat

### Fehler / Exceptions

| Fehler | Wann |
| :--- | :--- |
| `ScriptExecutionException`: `send auf einem geschlossenen Kanal` | Der Kanal ist geschlossen oder wird beim Warten geschlossen |

### Beispiel

```vjava
async def beispiel() -> Int:
    let kanal: Channel[Int] = channel(2)
    await send(kanal, 1)
    await send(kanal, 2)
    let a = await recv(kanal)
    return a ?: 0

label start:
    return
```

## `recv`

**Kategorie:** Kanäle | **Kontext:** Kernsprache, Aufruf überall, Warten nur in `async def` | **Visual-Graph-Support:** Nein

**Herkunft:** eingebaut (`VJavaCoreInterpreter`) | **Thread-Safety:** Nicht threadsicher. Ein Interpreter gehört zu einem Thread.

### Kurzbeschreibung

Holt den nächsten Wert aus einem Kanal.

### Signaturen & Überladungen

```text
recv[A](kanal: Channel[A]) -> Async[A?]
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `kanal` | `Channel[A]` | beliebig | ja | keiner | Quelle. |

### Rückgabewert

- **Typ:** `Async[A?]`
- **Bedeutung:** nächster Wert. `null`, wenn der Kanal geschlossen und leer ist.

### Fehler / Exceptions

Keine eigenen Fehler.

### Beispiel

```vjava
async def beispiel() -> Int:
    let kanal: Channel[Int] = channel(1)
    await send(kanal, 5)
    close(kanal)
    let a = await recv(kanal)
    let b = await recv(kanal)
    return (a ?: 0) + (b ?: 100)

label start:
    return
```

Das Ergebnis im Beispiel ist `105`.

## `close`

**Kategorie:** Kanäle | **Kontext:** Kernsprache, überall wo ein Ausdruck steht | **Visual-Graph-Support:** Nein

**Herkunft:** eingebaut (`VJavaCoreInterpreter`) | **Thread-Safety:** Nicht threadsicher. Ein Interpreter gehört zu einem Thread.

### Kurzbeschreibung

Schließt einen Kanal. Vorhandene Werte lassen sich noch abholen.

### Signaturen & Überladungen

```text
close[A](kanal: Channel[A]) -> Unit
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `kanal` | `Channel[A]` | beliebig | ja | keiner | Kanal. |

### Rückgabewert

- **Typ:** `Unit`
- **Bedeutung:** kein Wert, geschrieben `()`

### Fehler / Exceptions

Keine eigenen Fehler.

### Beispiel

```vjava
async def beispiel() -> Bool:
    let kanal: Channel[Int] = channel(1)
    close(kanal)
    let wert = await recv(kanal)
    return wert == null

label start:
    return
```

Zweimal schließen schadet nicht.

## `spawn`

**Kategorie:** Aufgaben | **Kontext:** Kernsprache, Block von `task_scope` | **Visual-Graph-Support:** Nein

**Herkunft:** eingebaut (`VJavaCoreInterpreter`) | **Thread-Safety:** Nicht threadsicher. Ein Interpreter gehört zu einem Thread.

### Kurzbeschreibung

Startet eine Aufgabe in einem Bereich, ohne auf sie zu warten.

### Signaturen & Überladungen

```text
spawn[A](bereich: TaskScope, aufgabe: Async[A]) -> Async[A]
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `bereich` | `TaskScope` | beliebig | ja | keiner | Name aus `task_scope`. |
| `aufgabe` | `Async[A]` | beliebig | ja | keiner | Aufruf einer `async def`. |

### Rückgabewert

- **Typ:** `Async[A]`
- **Bedeutung:** dieselbe Aufgabe, für `await`, `await_all` oder `cancel_task`

### Fehler / Exceptions

| Fehler | Wann |
| :--- | :--- |
| `ScriptExecutionException`: `ist bereits gestartet oder gebunden` | Die Aufgabe läuft schon |

### Beispiel

```vjava
async def arbeite() -> Int:
    await sleep(0.2)
    return 5

async def beispiel() -> Int:
    var ergebnis = 0
    task_scope s:
        let aufgabe = spawn(s, arbeite())
        ergebnis = await aufgabe
    return ergebnis

label start:
    return
```

## `cancel`

**Kategorie:** Aufgaben | **Kontext:** Kernsprache, Block von `task_scope` | **Visual-Graph-Support:** Nein

**Herkunft:** eingebaut (`VJavaCoreInterpreter`) | **Thread-Safety:** Nicht threadsicher. Ein Interpreter gehört zu einem Thread.

### Kurzbeschreibung

Bricht alle Aufgaben eines Bereichs ab und beendet den Bereich.

### Signaturen & Überladungen

```text
cancel(bereich: TaskScope) -> Unit
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `bereich` | `TaskScope` | beliebig | ja | keiner | Name aus `task_scope`. |

### Rückgabewert

- **Typ:** `Unit`
- **Bedeutung:** kein Wert, geschrieben `()`

### Fehler / Exceptions

Keine eigenen Fehler.

### Beispiel

```vjava
async def endlos() -> Int:
    while true:
        await sleep(1.0)
    return 0

async def beispiel() -> Int:
    task_scope s:
        spawn(s, endlos())
        cancel(s)
    return 1

label start:
    return
```

## `cancel_task`

**Kategorie:** Aufgaben | **Kontext:** Kernsprache, überall wo ein Ausdruck steht | **Visual-Graph-Support:** Nein

**Herkunft:** eingebaut (`VJavaCoreInterpreter`) | **Thread-Safety:** Nicht threadsicher. Ein Interpreter gehört zu einem Thread.

### Kurzbeschreibung

Bricht eine einzelne Aufgabe ab.

### Signaturen & Überladungen

```text
cancel_task[A](aufgabe: Async[A]) -> Unit
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `aufgabe` | `Async[A]` | beliebig | ja | keiner | Aufgabe aus `spawn`. |

### Rückgabewert

- **Typ:** `Unit`
- **Bedeutung:** kein Wert, geschrieben `()`

### Fehler / Exceptions

Keine eigenen Fehler.

### Beispiel

```vjava
async def endlos() -> Int:
    while true:
        await sleep(1.0)
    return 0

async def beispiel() -> Bool:
    var abgebrochen = false
    task_scope s:
        let aufgabe = spawn(s, endlos())
        cancel_task(aufgabe)
        abgebrochen = is_cancelled(aufgabe)
    return abgebrochen

label start:
    return
```

## `is_cancelled`

**Kategorie:** Aufgaben | **Kontext:** Kernsprache, überall wo ein Ausdruck steht | **Visual-Graph-Support:** Nein

**Herkunft:** eingebaut (`VJavaCoreInterpreter`) | **Thread-Safety:** Nicht threadsicher. Ein Interpreter gehört zu einem Thread.

### Kurzbeschreibung

Fragt, ob eine Aufgabe abgebrochen wurde.

### Signaturen & Überladungen

```text
is_cancelled[A](aufgabe: Async[A]) -> Bool
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `aufgabe` | `Async[A]` | beliebig | ja | keiner | Aufgabe. |

### Rückgabewert

- **Typ:** `Bool`
- **Bedeutung:** `true` nach einem Abbruch

### Fehler / Exceptions

Keine eigenen Fehler.

### Beispiel

```vjava
async def kurz() -> Int:
    await sleep(0.1)
    return 1

async def beispiel() -> Bool:
    var abgebrochen = true
    task_scope s:
        let aufgabe = spawn(s, kurz())
        let wert = await aufgabe
        abgebrochen = is_cancelled(aufgabe)
    return abgebrochen

label start:
    return
```

## `await_all`

**Kategorie:** Aufgaben | **Kontext:** Kernsprache, Aufruf überall, Warten nur in `async def` | **Visual-Graph-Support:** Nein

**Herkunft:** eingebaut (`VJavaCoreInterpreter`) | **Thread-Safety:** Nicht threadsicher. Ein Interpreter gehört zu einem Thread.

### Kurzbeschreibung

Wartet, bis alle Aufgaben einer Liste fertig sind.

### Signaturen & Überladungen

```text
await_all[A](aufgaben: List[Async[A]]) -> Async[List[A]]
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `aufgaben` | `List[Async[A]]` | beliebig | ja | keiner | Aufgaben mit gleichem Ergebnistyp. |

### Rückgabewert

- **Typ:** `Async[List[A]]`
- **Bedeutung:** Ergebnisse in der Reihenfolge der Liste

### Fehler / Exceptions

| Fehler | Wann |
| :--- | :--- |
| Fehler der Aufgabe | Eine Aufgabe scheitert |

### Beispiel

```vjava
async def nach(sekunden: Float, wert: Int) -> Int:
    await sleep(sekunden)
    return wert

async def beispiel() -> List[Int]:
    let werte = await await_all([nach(0.3, 1), nach(0.1, 2)])
    return werte

label start:
    return
```

Das Ergebnis ist `[1, 2]`, obwohl die zweite Aufgabe zuerst fertig ist.

## `await_race`

**Kategorie:** Aufgaben | **Kontext:** Kernsprache, Aufruf überall, Warten nur in `async def` | **Visual-Graph-Support:** Nein

**Herkunft:** eingebaut (`VJavaCoreInterpreter`) | **Thread-Safety:** Nicht threadsicher. Ein Interpreter gehört zu einem Thread.

### Kurzbeschreibung

Wartet auf die erste erfolgreiche Aufgabe und bricht die anderen ab.

### Signaturen & Überladungen

```text
await_race[A](aufgaben: List[Async[A]]) -> Async[A]
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `aufgaben` | `List[Async[A]]` | beliebig | ja | keiner | Aufgaben mit gleichem Ergebnistyp. |

### Rückgabewert

- **Typ:** `Async[A]`
- **Bedeutung:** Ergebnis der schnellsten Aufgabe

### Fehler / Exceptions

| Fehler | Wann |
| :--- | :--- |
| `ScriptExecutionException`: `await_race: kein Task wurde erfolgreich beendet` | Alle scheitern oder die Liste ist leer |

### Beispiel

```vjava
async def nach(sekunden: Float, wert: Int) -> Int:
    await sleep(sekunden)
    return wert

async def beispiel() -> Int:
    let wert = await await_race([nach(0.3, 1), nach(0.1, 2)])
    return wert

label start:
    return
```

## `compare`

**Kategorie:** Methode einfacher Typen | **Kontext:** Kernsprache, überall wo ein Ausdruck steht | **Visual-Graph-Support:** Nein

**Herkunft:** eingebaut (`VJavaCoreInterpreter`) | **Thread-Safety:** Nicht threadsicher. Ein Interpreter gehört zu einem Thread.

### Kurzbeschreibung

Vergleicht zwei Werte nach ihrer Reihenfolge. Gehört zum eingebauten Trait `Comparable`.

### Signaturen & Überladungen

```text
wert.compare(other: Self) -> Int

für Int, Float und String
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `other` | `Self` | gleicher Typ wie `wert` | ja | keiner | Vergleichswert. |

### Rückgabewert

- **Typ:** `Int`
- **Bedeutung:** kleiner als 0, 0 oder größer als 0

### Fehler / Exceptions

| Fehler | Wann |
| :--- | :--- |
| `UNSATISFIED_TYPE_BOUND` | Ein Typ ohne `Comparable` steht für `T: Comparable` |

### Beispiel

```vjava
def groesser[T: Comparable](a: T, b: T) -> T = if a.compare(b) > 0 then a else b

def beispiel() -> Int = groesser(3, 5)

label start:
    return
```

Eigene Typen bekommen die Methode mit [`impl`](../statements/kernsprache.md#impl).

## `clone`

**Kategorie:** Methode einfacher Typen | **Kontext:** Kernsprache, überall wo ein Ausdruck steht | **Visual-Graph-Support:** Nein

**Herkunft:** eingebaut (`VJavaCoreInterpreter`) | **Thread-Safety:** Nicht threadsicher. Ein Interpreter gehört zu einem Thread.

### Kurzbeschreibung

Liefert eine Kopie. Gehört zum eingebauten Trait `Clone`.

### Signaturen & Überladungen

```text
wert.clone() -> Self

für Int, Float, Bool und String
```

### Argumente (`args`)

Keine Argumente.

### Rückgabewert

- **Typ:** `Self`
- **Bedeutung:** gleicher Wert

### Fehler / Exceptions

Keine eigenen Fehler.

### Beispiel

```vjava
def beispiel() -> Int = 3.clone()

label start:
    return
```

In Ausdrücken der Geschichte ist `clone` dagegen gesperrt.
