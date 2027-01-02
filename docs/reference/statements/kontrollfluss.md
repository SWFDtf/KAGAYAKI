# Kontrollfluss

Diese Seite beschreibt alle Anweisungen, die den Weg durch die Geschichte steuern: Bedingungen, Schleifen, Sprünge, Variablen, Zeitgeber und Aufrufe von Java. Sie stehen immer eingerückt in einem [Label](deklarationen.md#label).

## Grundregeln

- Blöcke beginnen mit einem Doppelpunkt am Zeilenende und werden eingerückt. Fehlt der Block, kommt `Expected indented block after: <zeile>`.
- Eine Bedingung ist wahr bei `true`, bei Zahlen außer 0, bei nicht leeren Texten und bei jedem anderen vorhandenen Wert. Eine fehlende Variable hat den Wert `null` und gilt als falsch.
- Blöcke dürfen 64 Ebenen tief sein.
- Führt das Skript 100000 Schritte aus, ohne einmal auf den Spieler zu warten, bricht die Engine ab. Das schützt vor endlosen Sprüngen im Kreis.
- Eine unbekannte Zeile bricht das Laden mit `Unknown statement` ab.

## `if`

**Kategorie:** Kontrollfluss | **Kontext:** im Label | **Visual-Graph-Support:** Eingeschränkt (nur im Blockeditor und nur als Vergleich einer Variable mit einer ganzen Zahl) | **AST-Knoten:** `IfStatement`, `IfBranch`

### Kurzbeschreibung

Führt einen Block nur aus, wenn eine Bedingung stimmt. Mit `elif` prüfst du weitere Fälle, `else` fängt den Rest.

### Syntax

```text
if <bedingung>:
    <anweisungen>
elif <bedingung>:
    <anweisungen>
else:
    <anweisungen>
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<bedingung>` | Positional | Ausdruck | ja | keiner | Prüfung, etwa `gold >= 5 and hat_seil`. |
| `elif` | Attr | Bedingung und Block | nein, beliebig oft | keiner | Wird nur geprüft, wenn alles davor falsch war. |
| `else` | Attr | Block | nein, einmal | keiner | Läuft, wenn nichts davor gestimmt hat. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Der erste wahre Zweig läuft. Danach geht es unter dem ganzen Block weiter.
- **Nebeneffekte / Ausgelöste Events:** Keine.
- **Persistenz im Savegame:** Speichert der Spieler in einem Zweig, geht es nach dem Laden genau dort weiter.

### Minimalbeispiel

```vjava
default gold = 5

label start:
    if gold >= 10:
        "Du bist reich."
    elif gold > 0:
        "Du hast ein paar Münzen."
    else:
        "Du bist pleite."
    return
```

### Typische Fehler und Hinweise

- `Orphaned 'elif' without preceding 'if'` und `Orphaned 'else' without preceding 'if'`: Der Zweig steht ohne `if` oder falsch eingerückt.
- `Expected condition expression after 'if'` oder `after 'elif'`: Die Bedingung fehlt.
- `Unexpected expression after 'else'`: `else` nimmt keine Bedingung. Nutze `elif`.

### Siehe auch

- [`match`](#match)
- [Funktionen in Ausdrücken](../functions/index.md)

## `match`

**Kategorie:** Kontrollfluss | **Kontext:** im Label | **Visual-Graph-Support:** Nein | **AST-Knoten:** `MatchStatement`, `MatchCase`

### Kurzbeschreibung

Vergleicht einen Wert mit mehreren Möglichkeiten. Das ist kürzer als viele `elif`.

### Syntax

```text
match <ausdruck>:
    case <ausdruck>:
        <anweisungen>
    default:
        <anweisungen>
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<ausdruck>` | Positional | Ausdruck | ja | keiner | Wert, der verglichen wird. |
| `case` | Attr | Ausdruck und Block | mindestens `case` oder `default` | keiner | Läuft bei Gleichheit. Darf eine Rechnung sein, etwa `case 1 + 1:`. |
| `default` | Attr | Block | nein, höchstens einmal | keiner | Läuft, wenn kein `case` passt. Darf an jeder Stelle stehen. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Nur der erste passende `case` läuft. Es gibt kein Weiterfallen in den nächsten.
- **Nebeneffekte / Ausgelöste Events:** Keine.
- **Persistenz im Savegame:** Wie bei [`if`](#if).

### Minimalbeispiel

```vjava
default rolle = "magier"

label start:
    match rolle:
        case "ritter":
            "Du trägst ein Schwert."
        case "magier":
            "Du trägst einen Stab."
        default:
            "Du trägst nichts."
    return
```

### Typische Fehler und Hinweise

- `case` vergleicht nur auf Gleichheit. Muster und Zusatzbedingungen gibt es hier nicht. Zahlen gelten als gleich, wenn sie sich höchstens um 0,000000001 unterscheiden.
- `Empty 'match' block requires at least one 'case' or 'default' branch`: Der Block ist leer.
- `Expected pattern expression after 'case'`: Der Vergleichswert fehlt.
- `Duplicate 'default:' branch in 'match' statement`: Es gibt zwei `default`.
- `Orphaned 'case' outside 'match' block` und `Orphaned 'default' outside 'match' block`: Der Zweig steht nicht in einem `match`.

### Siehe auch

- [`if`](#if)
- [Kernsprache](kernsprache.md)

## `repeat`

**Kategorie:** Kontrollfluss | **Kontext:** im Label | **Visual-Graph-Support:** Nein | **AST-Knoten:** `RepeatStatement`

### Kurzbeschreibung

Führt einen Block mehrmals hintereinander aus.

### Syntax

```text
repeat <anzahl>:
    <anweisungen>
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<anzahl>` | Positional | Ausdruck, 0 bis 1000 | ja | keiner | Zahl der Durchläufe. Wird einmal am Anfang berechnet. Was keine Zahl ist, zählt als 0. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Der Block läuft so oft wie angegeben. Dialoge darin warten jedes Mal.
- **Nebeneffekte / Ausgelöste Events:** Keine.
- **Persistenz im Savegame:** Der Stand der Schleife wird gespeichert.

### Minimalbeispiel

```vjava
default nummer = 0

label start:
    repeat 3:
        $ nummer += 1
        "Schlag Nummer [nummer]."
    return
```

### Typische Fehler und Hinweise

- `Repeat loop count (1001) exceeds limit (1000)`: Mehr als 1000 Durchläufe sind nicht erlaubt.
- `break` und `continue` gibt es in Labels nicht. Mit [`jump`](#jump) verlässt du die Schleife.
- Eine Zählvariable gibt es nicht. Führe sie selbst mit.

### Siehe auch

- [`while`](#while)

## `while`

**Kategorie:** Kontrollfluss | **Kontext:** im Label | **Visual-Graph-Support:** Nein | **AST-Knoten:** `WhileStatement`

### Kurzbeschreibung

Wiederholt einen Block, solange eine Bedingung stimmt.

### Syntax

```text
while <bedingung>:
    <anweisungen>
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<bedingung>` | Positional | Ausdruck | ja | keiner | Wird vor jedem Durchlauf geprüft. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Ist die Bedingung gleich am Anfang falsch, läuft der Block nie.
- **Nebeneffekte / Ausgelöste Events:** Keine.
- **Persistenz im Savegame:** Der Stand der Schleife wird gespeichert.

### Minimalbeispiel

```vjava
default leben = 3

label start:
    while leben > 0:
        "Du hast noch [leben] Leben."
        $ leben -= 1
    "Vorbei."
    return
```

### Typische Fehler und Hinweise

- `While loop exceeded maximum iterations (1000) near label '<label>'`: Die Bedingung wird nie falsch.
- `break` und `continue` gibt es in Labels nicht.

### Siehe auch

- [`repeat`](#repeat)

## `random`

**Kategorie:** Kontrollfluss | **Kontext:** im Label | **Visual-Graph-Support:** Nein | **AST-Knoten:** `RandomStatement`, `RandomBranch`

### Kurzbeschreibung

Wählt zufällig einen von mehreren Blöcken. Gewichte bestimmen, wie wahrscheinlich jeder ist.

### Syntax

```text
random:
    weight <zahl>:
        <anweisungen>
    <zahl>:
        <anweisungen>
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `weight` | Attr | feste Zahl | ja, mindestens ein Zweig | keiner | Gewicht des Zweigs. Das Wort `weight` darf fehlen. Negative Zahlen zählen als 0. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Genau ein Zweig läuft. Bei den Gewichten 70 und 30 ist es der erste in 70 von 100 Fällen. Die Summe muss nicht 100 sein.
- **Nebeneffekte / Ausgelöste Events:** Keine.
- **Persistenz im Savegame:** Gespeichert wird die Stelle im gewählten Zweig.

### Minimalbeispiel

```vjava
default fund = ""

label start:
    random:
        weight 70:
            $ fund = "eine Münze"
        weight 30:
            $ fund = "einen Rubin"
    "Du findest [fund]."
    return
```

### Typische Fehler und Hinweise

- Variablen als Gewicht gehen nicht.
- Sind alle Gewichte 0, läuft der letzte Zweig.
- `Empty 'random:' block`: Es fehlt ein Zweig.
- `Unexpected arguments in 'random:' header`: Hinter `random` darf nur der Doppelpunkt stehen.

### Siehe auch

- [Funktionen in Ausdrücken](../functions/index.md)

## `jump`

**Kategorie:** Kontrollfluss | **Kontext:** im Label | **Visual-Graph-Support:** Eingeschränkt (Graph: nur der letzte Sprung im Label; Blockeditor: nicht mit `expression`) | **AST-Knoten:** `JumpStatement`

### Kurzbeschreibung

Springt zu einem anderen Label und kommt nicht zurück.

### Syntax

```text
jump <label>
jump expression <ausdruck>
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<label>` | Positional | Name eines Labels | ja | keiner | Ziel. In `kap.eins` geht für `kap.zwei` auch `zwei` oder `.zwei`. |
| `expression` | Named | Ausdruck | nein | keiner | Berechnet den Namen des Ziels. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Sofort. Der Sprung verlässt alle Blöcke und Schleifen.
- **Nebeneffekte / Ausgelöste Events:** Ein offener [`call`](#call) bleibt offen. Endet das Ziel, geht es nach diesem `call` weiter.
- **Persistenz im Savegame:** Gespeichert wird die neue Stelle.

### Minimalbeispiel

```vjava
default kapitel = 2

label start:
    "Wohin geht es?"
    jump expression "kapitel_" + kapitel

label kapitel_1:
    "Kapitel eins."
    return

label kapitel_2:
    "Kapitel zwei."
    return
```

### Typische Fehler und Hinweise

- `Unknown script label: '<label>'`: Das Ziel gibt es nicht. Der Linter findet das bei festen Namen vorher.
- `Expected target label after 'jump'` und `Expected target expression after 'jump expression'`: Das Ziel fehlt.

### Siehe auch

- [`call`](#call)
- [`label`](deklarationen.md#label)

## `call`

**Kategorie:** Kontrollfluss | **Kontext:** im Label | **Visual-Graph-Support:** Nein | **AST-Knoten:** `CallStatement`

### Kurzbeschreibung

Führt ein anderes Label aus und kehrt danach zurück. So nutzt du einen Abschnitt an mehreren Stellen.

### Syntax

```text
call <label>
call <label>(<wert>, <wert>)
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<label>` | Positional | Name eines Labels | ja | keiner | Ziel. |
| `<wert>` | Positional | Ausdruck, beliebig viele | nein | keiner | Landet als Liste in der Variable `_call_args`. |
| `expression` | Named | Ausdruck | nein | keiner | **Funktioniert nicht:** `call expression <ausdruck>` wird gelesen, aber der Ausdruck wird nicht berechnet. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Das Ziel läuft bis zu `return` oder bis zu seinem Ende. Dann geht es mit der Zeile nach dem `call` weiter.
- **Nebeneffekte / Ausgelöste Events:** Setzt `_call_args`, wenn Werte dabei sind. Ein `call` ohne Werte ändert `_call_args` nicht. Es können also alte Werte darin stehen.
- **Persistenz im Savegame:** Offene Aufrufe werden gespeichert. Das Zurückkehren klappt auch nach dem Laden.

### Minimalbeispiel

```vjava
label start:
    call addiere(3, 4)
    $ summe = _return
    "Die Summe ist [summe]."
    return

label addiere:
    local a = _call_args[0]
    local b = _call_args[1]
    return a + b
```

### Typische Fehler und Hinweise

- `call expression` endet mit `Unknown script label`. Nutze für berechnete Ziele [`jump expression`](#jump) in einem eigenen Label. Der `call` auf dieses Label bleibt dabei offen, das Ziel kehrt also richtig zurück.
- `Call stack overflow: maximum recursion depth 128 exceeded at label '<label>'`: Labels rufen sich zu tief gegenseitig auf.
- `Unclosed '(' in call statement`: Eine Klammer fehlt.
- Namen in `label addiere(a, b):` erzeugen keine Variablen. Lies `_call_args` aus.

### Siehe auch

- [`return`](#return)
- [`local`](#local)

## `return`

**Kategorie:** Kontrollfluss | **Kontext:** im Label | **Visual-Graph-Support:** Eingeschränkt (nur im Blockeditor und nur ohne Wert) | **AST-Knoten:** `ReturnStatement`

### Kurzbeschreibung

Beendet das Label. Nach einem `call` geht es beim Aufrufer weiter, sonst endet das Spiel.

### Syntax

```text
return
return <ausdruck>
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<ausdruck>` | Positional | Ausdruck | nein | keiner | Rückgabewert. Landet in der Variable `_return`. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Sofort, auch aus Blöcken und Schleifen heraus. Ohne offenen `call` wird der Status `ENDED`.
- **Nebeneffekte / Ausgelöste Events:** Setzt `_return`. Variablen aus [`local`](#local) bekommen ihren alten Wert zurück.
- **Persistenz im Savegame:** `_return` wird gespeichert wie jede Variable.

### Minimalbeispiel

```vjava
label start:
    call wuerfel
    if _return > 3:
        "Hoch gewürfelt."
    else:
        "Niedrig gewürfelt."
    return

label wuerfel:
    return 5
```

### Typische Fehler und Hinweise

- `return` ohne Wert löscht `_return` nicht. Dort steht dann noch der Wert des letzten `return` mit Wert.

### Siehe auch

- [`call`](#call)

## `pass`

**Kategorie:** Kontrollfluss | **Kontext:** im Label | **Visual-Graph-Support:** Nein | **AST-Knoten:** keiner, die Zeile wird beim Lesen verworfen

### Kurzbeschreibung

Tut nichts. Es füllt einen Block, der noch leer ist.

### Syntax

```text
pass
```

### Argumente

Keine Argumente.

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Zur Laufzeit gibt es diese Zeile nicht.
- **Nebeneffekte / Ausgelöste Events:** Keine.
- **Persistenz im Savegame:** Keine.

### Minimalbeispiel

```vjava
default gold = 5

label start:
    if gold > 3:
        pass
    else:
        "Du brauchst mehr Gold."
    return
```

### Typische Fehler und Hinweise

- Keine bekannten Stolperfallen.

### Siehe auch

- [`if`](#if)

## `$`-Zuweisung

**Kategorie:** Variablen | **Kontext:** im Label | **Visual-Graph-Support:** Eingeschränkt (nur im Blockeditor: ganze Zahl setzen, addieren oder abziehen) | **AST-Knoten:** `SetVarStatement`

### Kurzbeschreibung

Setzt oder ändert eine Variable.

### Syntax

```text
$ <variable> = <ausdruck>
$ <variable> += <ausdruck>
$ <variable> -= <ausdruck>
$ <variable> *= <ausdruck>
$ <variable> /= <ausdruck>
$ <variable> = await <ausdruck>
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<variable>` | Positional | Bezeichner | ja | keiner | Name der Variable. Sie entsteht beim ersten Setzen. |
| `=` | Attr | Ausdruck | einer der Operatoren | keiner | Setzt den Wert. |
| `+=` | Attr | Ausdruck | einer der Operatoren | keiner | Zählt dazu oder hängt Text an. |
| `-=` | Attr | Ausdruck | einer der Operatoren | keiner | Zieht ab. |
| `*=` | Attr | Ausdruck | einer der Operatoren | keiner | Nimmt mal. |
| `/=` | Attr | Ausdruck | einer der Operatoren | keiner | Teilt. |
| `await` | Attr | Ausdruck | nein | keiner | Wartet auf ein Ergebnis aus Java, siehe [`await`](#await). |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Sofort, ohne Warten.
- **Nebeneffekte / Ausgelöste Events:** Bei Objekten der 3D-Bühne ändert eine Zuweisung an ihre Eigenschaften das Objekt. Näheres steht unter [3D-Bühne](buehne-3d.md).
- **Persistenz im Savegame:** Die Variable wird gespeichert. Beim Zurückblättern bekommt sie ihren alten Wert.

### Minimalbeispiel

```vjava
default gold = 10

label start:
    $ gold += 5
    $ gold *= 2
    $ name = "Alex"
    "[name] hat [gold] Münzen."
    return
```

### Typische Fehler und Hinweise

- **Rechne bei `-=`, `*=` und `/=` mit Klammern.** `$ a *= 3 + 1` wird zu `a * 3 + 1`. Schreibe `$ a *= (3 + 1)`.
- **`%=` gibt es nicht.** `$ x %= 4` meldet keinen Fehler, sondern legt eine Variable mit dem Namen `x %` an. Schreibe `$ x = x % 4`.
- **Listen und Felder änderst du so nicht.** `$ liste[0] = 9` legt eine neue Variable mit dem Namen `liste[0]` an. Die Liste bleibt gleich.
- **`$ persistent.punkte = 1` speichert nicht dauerhaft.** Es entsteht eine normale Variable mit diesem Namen im Spielstand. Dauerhaft speicherst du in einem [Java-Block](#java-block) über `persistent`.
- `Empty '$' variable assignment`: Nach `$` steht nichts.
- `Expected '=' in variable assignment`: Das Gleichheitszeichen fehlt.
- `Invalid compound assignment`: Links vom Operator fehlt der Name.

### Siehe auch

- [`default`](deklarationen.md#default)
- [`set`](#set)
- [`local`](#local)

## `set`

**Kategorie:** Variablen | **Kontext:** im Label | **Visual-Graph-Support:** Nein | **AST-Knoten:** `SetBlockStatement`

### Kurzbeschreibung

Setzt mehrere Variablen auf einmal. Alle Werte werden zuerst berechnet und dann zugewiesen.

### Syntax

```text
set:
    <variable> = <ausdruck>
    $ <variable> = <ausdruck>
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<variable>` | Positional | Bezeichner | ja | keiner | Name. Das `$` davor ist freiwillig. |
| `<ausdruck>` | Positional | Ausdruck | ja | keiner | Neuer Wert. Auch `+=`, `-=`, `*=` und `/=` gehen. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Sofort. Jede Zeile rechnet mit den Werten von vor dem Block. So kannst du zwei Variablen tauschen.
- **Nebeneffekte / Ausgelöste Events:** Keine.
- **Persistenz im Savegame:** Wie bei der `$`-Zuweisung.

### Minimalbeispiel

```vjava
default a = 1
default b = 2

label start:
    set:
        a = b
        b = a
    "a ist jetzt [a], b ist jetzt [b]."
    return
```

### Typische Fehler und Hinweise

- Eine Zeile im Block sieht die Änderung der Zeile davor nicht. Brauchst du das, nutze einzelne `$`-Zeilen.
- `await` geht in diesem Block nicht.

### Siehe auch

- [`$`-Zuweisung](#-zuweisung)

## `local`

**Kategorie:** Variablen | **Kontext:** im Label | **Visual-Graph-Support:** Nein | **AST-Knoten:** `LocalVarStatement`

### Kurzbeschreibung

Setzt eine Variable nur bis zum Ende des aktuellen `call`. Danach gilt wieder der alte Wert.

### Syntax

```text
local <variable> = <ausdruck>
local $ <variable> = <ausdruck>
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<variable>` | Positional | Bezeichner | ja | keiner | Name. Das `$` davor ist freiwillig. |
| `<ausdruck>` | Positional | Ausdruck | ja | keiner | Wert. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Beim Zurückkehren bekommt die Variable ihren alten Wert. Gab es sie vorher nicht, wird sie gelöscht. Labels, die du von hier aus aufrufst, sehen den Wert auch.
- **Nebeneffekte / Ausgelöste Events:** Keine.
- **Persistenz im Savegame:** Der aktuelle Wert wird gespeichert, der alte Wert nicht. Speichert und lädt der Spieler mitten im Aufruf, wird der alte Wert beim Zurückkehren nicht wiederhergestellt.

### Minimalbeispiel

```vjava
default wert = 1

label start:
    call hilfe
    "Außen ist der Wert [wert]."
    return

label hilfe:
    local wert = 99
    "Innen ist der Wert [wert]."
    return
```

### Typische Fehler und Hinweise

- Ohne offenen `call` wirkt `local` wie eine normale Zuweisung und bleibt bis zum Ende des Spiels bestehen.

### Siehe auch

- [`call`](#call)

## `parallel`

**Kategorie:** Ablauf | **Kontext:** im Label | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ParallelStatement`

### Kurzbeschreibung

Startet mehrere Anweisungen im selben Augenblick. Gedacht ist der Block für Bewegungen, die gemeinsam laufen sollen.

### Syntax

```text
parallel:
    <anweisung>
    <anweisung>
```

### Argumente

Keine Argumente.

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Alle Zeilen laufen in einem Zug. Das Skript wartet nicht auf das Ende der Bewegungen.
- **Nebeneffekte / Ausgelöste Events:** Die der einzelnen Anweisungen.
- **Persistenz im Savegame:** Die der einzelnen Anweisungen.

### Minimalbeispiel

<!-- verify: skip Bilddateien fehlen im Prüfprojekt -->
```vjava
image tor = "assets/images/char/tor.png"

label start:
    show tor
    parallel:
        move tor to 400 200 duration 0.8
        scale tor to 1.2 duration 0.8
    "Das Tor bewegt sich."
    return
```

### Typische Fehler und Hinweise

- **Nutze nur Anweisungen, die nicht warten.** Bei zwei Dialogzeilen im Block erscheint nur die letzte, und die Anweisung nach dem Block wird übersprungen.
- Eine `pause` im Block wirkt erst, wenn alle anderen Zeilen gelaufen sind.
- Ein `if` im Block verliert seine erste Anweisung. Prüfe Bedingungen vor dem Block.
- `Unexpected header arguments in 'parallel:' statement`: Hinter `parallel` darf nur der Doppelpunkt stehen.

### Siehe auch

- [Bewegung und Physik](bewegung-und-physik.md)

## `after`

**Kategorie:** Ablauf | **Kontext:** im Label | **Visual-Graph-Support:** Nein | **AST-Knoten:** `AfterTimerStatement`

### Kurzbeschreibung

Startet einen Zeitgeber. Nach Ablauf springt das Spiel zu einem Label oder ruft es auf.

### Syntax

```text
after <sekunden> jump <label>
after <sekunden> call <label>
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<sekunden>` | Positional | feste Zahl | ja | keiner | Wartezeit. Variablen gehen nicht. |
| `jump` | Named | Name eines Labels | `jump` oder `call` | keiner | Springt und verwirft offene Aufrufe und Fragen. |
| `call` | Named | Name eines Labels | `jump` oder `call` | keiner | Unterbricht kurz. Danach erscheint die unterbrochene Zeile wieder. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Das Skript läuft sofort weiter. Die Zeit zählt auch, während ein Dialog wartet. `time_scale` ändert das Tempo.
- **Nebeneffekte / Ausgelöste Events:** Der Sprung kann mitten in einer Dialogzeile kommen.
- **Persistenz im Savegame:** Zeitgeber werden nicht gespeichert. Lädt der Spieler innerhalb eines laufenden Spiels, laufen alte Zeitgeber trotzdem weiter.

### Minimalbeispiel

```vjava
label start:
    after 3 call donner
    "Du wartest auf den Regen."
    "Er kommt bald."
    return

label donner:
    "Es donnert!" with vpunch
    return
```

### Typische Fehler und Hinweise

- `Expected 'after <seconds> <jump|call> <label>'`: Ein Teil fehlt.
- `Expected 'jump' or 'call' in 'after'`: Das Wort in der Mitte ist falsch.
- Gibt es das Label nicht, steht das nur als Warnung im Protokoll.
- Für eine Zeitgrenze in einem Menü nimm `timeout`, siehe [`menu`](dialog-und-text.md#menu).

### Siehe auch

- [`spawn_cutscene`](#spawn_cutscene)

## `on_event`

**Kategorie:** Ablauf | **Kontext:** im Label | **Visual-Graph-Support:** Nein | **AST-Knoten:** `OnEventStatement`

### Kurzbeschreibung

Verbindet ein Ereignis der Engine mit einem Label. **Im ausgelieferten Spiel feuert die Verbindung nicht von selbst.** Java-Code muss zuerst einen Ereignisbus anschließen.

### Syntax

```text
on_event "<name>" call <label>
on_event "<name>" jump <label>
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<name>` | Positional | Zeichenkette | ja | keiner | Name eines `ScriptNamedEvent` oder Name einer Ereignisklasse, kurz oder mit Paket. Groß- und Kleinschreibung ist egal. |
| `call` | Named | Name eines Labels | `call` oder `jump` | keiner | Ruft das Label auf und kehrt zurück. |
| `jump` | Named | Name eines Labels | `call` oder `jump` | keiner | Springt zum Label. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Die Verbindung gilt ab dieser Zeile bis zum Neustart des Spiels.
- **Nebeneffekte / Ausgelöste Events:** Reagiert nur, wenn Java `runtime.bindEventBus(bus)` aufgerufen hat. Eigene Ereignisse sendest du als `ScriptRuntime.ScriptNamedEvent(name, payload)` über diesen Bus.
- **Persistenz im Savegame:** Verbindungen werden nicht gespeichert.

### Minimalbeispiel

```vjava
label start:
    on_event "tor_offen" call reaktion
    "Du stehst vor dem Tor."
    return

label reaktion:
    "Das Tor geht auf."
    return
```

### Typische Fehler und Hinweise

- `Expected 'on_event "<name>" <call|jump> <label>'`: Ein Teil fehlt.
- `Expected 'call' or 'jump' in 'on_event'`: Das Wort nach dem Namen ist falsch.
- Ohne angeschlossenen Bus gibt es keine Meldung. Es passiert einfach nichts.

### Siehe auch

- [Events und Hooks](../api/events-and-hooks.md)

## `spawn_cutscene`

**Kategorie:** Ablauf | **Kontext:** im Label | **Visual-Graph-Support:** Nein | **AST-Knoten:** `SpawnCutsceneStatement`

### Kurzbeschreibung

Führt die Anweisungen eines Labels im Hintergrund aus, während die Geschichte weiterläuft. Das passt für Bewegungen am Rand, etwa ziehende Wolken.

### Syntax

```text
spawn_cutscene <label>
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<label>` | Positional | Name eines Labels | ja | keiner | Label mit den Anweisungen für den Hintergrund. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Startet sofort und hält das Skript nicht an. `pause <sekunden>` im Label wartet nur dort. `time_scale` ändert das Tempo. `pause` ohne Zeit und `pause hard` werden übergangen.
- **Nebeneffekte / Ausgelöste Events:** Die der Anweisungen im Label.
- **Persistenz im Savegame:** Hintergrundabläufe werden nicht gespeichert.

### Minimalbeispiel

<!-- verify: skip Bilddateien fehlen im Prüfprojekt -->
```vjava
image wolke = "assets/images/sprites/wolke.png"

label start:
    show wolke
    spawn_cutscene wolkenzug
    "Du schaust in den Himmel."
    return

label wolkenzug:
    move wolke to 300 100 duration 2.0
    pause 2.0
    move wolke to 1500 100 duration 6.0
    return
```

### Typische Fehler und Hinweise

- **Nutze im Hintergrund nur Anweisungen, die nicht warten, dazu `pause <sekunden>`.** Dialogzeilen, `menu`, `if` und `jump` stören den Hauptablauf. Eine Dialogzeile ersetzt dort die sichtbare Zeile, und die nächste Zeile der Geschichte kann ausfallen.
- Gibt es das Label nicht oder ist es leer, passiert ohne Meldung nichts.

### Siehe auch

- [`parallel`](#parallel)

## `preload`

**Kategorie:** Ablauf | **Kontext:** im Label | **Visual-Graph-Support:** Nein | **AST-Knoten:** `PreloadStatement`

### Kurzbeschreibung

Bittet darum, Dateien früher zu laden. **Engine und Studio melden dafür keinen Empfänger an. Ohne eigenen Java-Code passiert nichts.**

### Syntax

```text
preload chapter "<label>"
preload asset "<pfad>"
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `chapter` | Named | Name eines Labels | `chapter` oder `asset` | keiner | Meldet ein ganzes Kapitel. |
| `asset` | Named | Dateipfad | `chapter` oder `asset` | keiner | Meldet eine einzelne Datei. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Sofort, ohne Warten.
- **Nebeneffekte / Ausgelöste Events:** Ruft den `ScriptRuntime.PreloadHandler` auf, falls Java ihn mit `setPreloadHandler` gesetzt hat. Ein fertiger Empfänger ist [`SceneAssetSwitcher`](../api/pakete/de.swfdtf.assets-2.md#sceneassetswitcher).
- **Persistenz im Savegame:** Keine.

### Minimalbeispiel

```vjava
label start:
    preload chapter "kapitel_zwei"
    "Gleich geht es weiter."
    jump kapitel_zwei

label kapitel_zwei:
    "Kapitel zwei."
    return
```

### Typische Fehler und Hinweise

- `Expected 'preload chapter "<label>"' or 'preload asset "<path>"'`: Das Wort nach `preload` ist falsch.
- `Expected a name after 'preload chapter'` und `Expected a name after 'preload asset'`: Der Wert fehlt.

### Siehe auch

- [Leistung](../../explanation/performance-guide.md)

## `await`

**Kategorie:** Java | **Kontext:** im Label | **Visual-Graph-Support:** Nein | **AST-Knoten:** `SetVarStatement`, `HostCommandStatement`

### Kurzbeschreibung

Wartet, bis eine Java-Methode fertig ist. So kann eine Methode ein Minispiel oder eine lange Rechnung starten, während das Skript steht.

### Syntax

```text
$ <variable> = await <ausdruck>
await <Klasse>.<methode>(<wert>, <wert>)
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<variable>` | Positional | Bezeichner | nur bei `$` | keiner | Bekommt das Ergebnis. |
| `<ausdruck>` | Positional | Ausdruck | ja | keiner | Liefert ein `Await`-Objekt. Bei jedem anderen Wert geht es sofort weiter. |
| `<Klasse>` | Positional | importierte Klasse | nur bei der eigenen Zeile | keiner | Braucht [`@Java import`](deklarationen.md#java-import). |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Das Skript steht, bis das Ergebnis da ist. Ein Klick überspringt das Warten nicht.
- **Nebeneffekte / Ausgelöste Events:** Die der Java-Methode.
- **Persistenz im Savegame:** Speichert der Spieler während des Wartens, wird die Methode nach dem Laden erneut aufgerufen. Sie sollte das vertragen.

### Minimalbeispiel

<!-- verify: skip Java-Klasse fehlt im Prüfprojekt -->
```vjava
@Java import {Minispiel}

label start:
    $ punkte = await Minispiel.starte(3)
    "Du hast [punkte] Punkte erreicht."
    return
```

### Typische Fehler und Hinweise

- `await` geht nicht in `default`, `local`, `set` oder in Bedingungen. Lege das Ergebnis erst mit `$` ab.

### Siehe auch

- [Java einbetten](../../how-to/embed-java.md)

## Klassenaufruf

**Kategorie:** Java | **Kontext:** im Label, nur in Dateien mit `@Java import` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `HostCommandStatement`

### Kurzbeschreibung

Ruft eine Methode deiner Java-Klasse in einer eigenen Zeile auf. Ein Ergebnis wird dabei verworfen.

### Syntax

```text
<Klasse>.<methode>(<wert>, <wert>)
new <Klasse>(<wert>, <wert>)
await <Klasse>.<methode>(<wert>, <wert>)
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<Klasse>` | Positional | importierte Klasse | ja | keiner | Name aus `@Java import`. |
| `<methode>` | Positional | Methodenname | außer bei `new` | keiner | Statische Methode der Klasse. |
| `<wert>` | Positional | Ausdruck, beliebig viele | nein | keiner | Werte für die Methode. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Sofort. Ruft die Methode `game.jump` oder `game.call` auf, wirkt das vor der nächsten Anweisung.
- **Nebeneffekte / Ausgelöste Events:** Die der Java-Methode. Ein Fehler in der Klasse wird gemeldet, und das Skript geht mit der nächsten Zeile weiter.
- **Persistenz im Savegame:** Gespeichert wird, was die Methode im Spielstand ablegt.

### Minimalbeispiel

<!-- verify: skip Java-Klasse fehlt im Prüfprojekt -->
```vjava
@Java import {Laden}

default gold = 20

label start:
    Laden.kaufe("Seil", gold)
    "Der Kauf ist erledigt."
    return
```

### Typische Fehler und Hinweise

- Ohne `@Java import` in derselben Datei kommt `Unknown statement`.

### Siehe auch

- [`@Java import`](deklarationen.md#java-import)
- [Java einbetten](../../how-to/embed-java.md)

## Java-Block

**Kategorie:** Java | **Kontext:** im Label | **Visual-Graph-Support:** Eingeschränkt (der Graph behält den Block unverändert) | **AST-Knoten:** `JavaBlockStatement`

### Kurzbeschreibung

Führt Java-Code mitten in der Geschichte aus.

### Syntax

```text
@->{
    <java>
}<<

:: <beschreibung> @->{
    <java>
}<<

@->{ <java> }<<
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<beschreibung>` | Positional | Text | nein | leer | Steht in Fehlermeldungen. |
| `<java>` | Positional | Java-Code | ja | keiner | Kennt `state`, `persistent`, `engine` und `scene`. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Jedes Mal, wenn das Skript die Stelle erreicht. Das Skript wartet, bis der Code fertig ist.
- **Nebeneffekte / Ausgelöste Events:** Die des Java-Codes.
- **Persistenz im Savegame:** Werte in `state` stehen im Spielstand. Werte in `persistent` gelten über alle Spielstände hinweg.

### Minimalbeispiel

```vjava
default gold = 5

label start:
    :: Gold verdoppeln @->{
        int gold = state.getInt("gold", 0);
        state.set("gold", gold * 2);
    }<<
    "Du hast jetzt [gold] Münzen."
    return
```

### Typische Fehler und Hinweise

- `Error executing VJava block '<beschreibung>' (<datei>:<zeile>)`: Der Code hat zur Laufzeit einen Fehler geworfen. Das Skript bricht ab.
- Fehler beim Übersetzen findet schon der Linter als `JAVA_COMPILE_ERROR`.
- Die Regeln für `@->{` und `}<<` stehen unter [Java-Block am linken Rand](deklarationen.md#java-block-am-linken-rand).

### Siehe auch

- [Namen im eingebetteten Java](../api/embedded-java-scope.md)
- [EngineAPI](../api/engine-api.md)

## Host-Befehle

**Kategorie:** Erweiterung | **Kontext:** im Label | **Visual-Graph-Support:** Nein | **AST-Knoten:** `HostCommandStatement`

### Kurzbeschreibung

Reicht eine Zeile an Java-Code weiter, der dafür angemeldet ist. Eingebaut lesen kann der Parser die Befehle `vfx.*` für Partikeleffekte. **Einen Empfänger meldet die ausgelieferte Engine nicht an. Ohne ihn bricht das Skript an dieser Zeile ab.**

### Syntax

```text
vfx.play("<effekt>")
vfx.play("<effekt>", at = <objekt>.<knochen>, id = "<id>")
vfx.attach("<id>", <objekt>.<knochen>)
vfx.set("<id>", "<eigenschaft>", <wert>)
vfx.stop("<id>")
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `vfx.play` | Positional | Name des Effekts, vorher in Java mit `registerEffect` vergeben | ja | keiner | Startet einen Effekt. Läuft unter der ID schon einer, wird er ersetzt. |
| `at` | Named | `<objekt>.<knochen>` | nein | keiner | Hängt den Effekt beim Start an einen Knochen. Nur bei `vfx.play`. |
| `id` | Named | Zeichenkette | nein | Name des Effekts | Name für spätere Befehle. Nur bei `vfx.play`. |
| `vfx.attach` | Positional | `<id>` und `<objekt>.<knochen>` | ja | keiner | Hängt einen laufenden Effekt an einen Knochen. |
| `vfx.set` | Positional | `<id>`, Eigenschaft, Wert | ja | keiner | Ändert einen laufenden Effekt. |
| `rate` | Positional | Zahl | bei `vfx.set` eine der drei | keiner | Menge der Teilchen. |
| `sizeScale` | Positional | Zahl | bei `vfx.set` eine der drei | keiner | Größe der Teilchen. |
| `tint` | Positional | Liste `[r, g, b, a]` | bei `vfx.set` eine der drei | keiner | Farbe. |
| `vfx.stop` | Positional | `<id>` | ja | keiner | Beendet den Effekt. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Sofort, ohne Warten.
- **Nebeneffekte / Ausgelöste Events:** Ruft den Empfänger auf, den Java mit `runtime.setHostCommandHandler("vfx", api::execute)` angemeldet hat. Der passende Baustein ist [`VfxScriptApi`](../api/pakete/de.swfdtf.vfx-1.md#vfxscriptapi). Dein Code ruft dann in jedem Bild `api.update(dt)` auf und zeichnet die Partikel.
- **Persistenz im Savegame:** Keine durch die Zeile selbst.

### Minimalbeispiel

```vjava
label start:
    vfx.play("funken", at = held.hand_r, id = "f1")
    vfx.set("f1", "rate", 20)
    "Funken sprühen."
    vfx.stop("f1")
    return
```

### Eigene Befehle

Java-Code kann neue Zeilenformen anmelden, bevor das Projekt geladen wird:

```java
void anmelden() {
    de.swfdtf.parser.SyntaxExtensionRegistry.global().register("quest start {name:string}");
}
```

Ein Platzhalter hat die Form `{name:typ}`. Es gibt die Typen `string`, `ident` und `number`. Die ersten zwei Teile müssen feste Wörter sein. Das erste Wort ist der Name für den Empfänger, hier `setHostCommandHandler("quest", empfaenger)`. Ab Werk ist keine eigene Form angemeldet.

Diese Wörter sind vergeben und dürfen keine eigene Form beginnen: `if`, `elif`, `else`, `menu`, `jump`, `call`, `return`, `scene`, `show`, `hide`, `with`, `play`, `queue`, `stop`, `voice`, `pause`, `label`, `pass`, `define`, `default`, `screen`, `image`, `config`, `while`, `for`, `window`, `nvl`, `input`.

### Typische Fehler und Hinweise

- `No host handler for 'vfx.play' at <datei>:<zeile>`: Kein Empfänger ist angemeldet.

### Siehe auch

- [Als Bibliothek nutzen](../../how-to/use-as-library.md)
- [EngineAPI](../api/engine-api.md)
