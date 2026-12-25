# Netzwerk-Skripte

Ein Netz-Skript ist eine eigene kleine Sprache für einfache Mehrspieler-Abläufe: Ein Host verwaltet gemeinsame Werte, andere treten bei und rufen Funktionen beim Host auf. Ausgeführt wird es von `NetScriptBindings`, nicht von der Geschichte.

## Einordnung

- In einem `label` gibt es diese Befehle **nicht**. Auch die [Kernsprache](../statements/kernsprache.md) kennt sie nicht.
- `VJavaParser` liest Netz-Skripte nicht. Leg solche Dateien deshalb nicht in den Skriptordner deines Spiels, sonst meldet der Projektscan Fehler.
- Der Host lauscht nur auf dem eigenen Rechner (Loopback). Spiele über das Internet gehen damit nicht. Dafür gibt es die Pakete unter [`de.swfdtf.net`](../api/pakete/index.md).
- Kommentare beginnen mit `//`. Blöcke sind eingerückt. Ein Block ohne Inhalt ist ein Fehler.

So startest du ein Skript aus Java:

```java
class NetzStart {
    static void start(String quelltext) {
        var skript = de.swfdtf.core.NetScriptBindings.compile("lobby", quelltext);
        var ergebnis = skript.run(java.util.Map.of("port", "0"),
                de.swfdtf.core.NetScriptBindings.Options.defaults());
        System.out.println(ergebnis.replicated());
    }
}
```

Als eigenes Programm: `java -cp <klassenpfad> de.swfdtf.core.NetScriptBindings <skript> port=5000 --timeout=30`. Am Ende steht `FINISHED player=<nummer> replicated=<werte>` oder `FAILED <fehler>`.

### Vollständiges Beispiel

Dasselbe Skript läuft beim Host mit `rolle=host` und beim Gast mit `rolle=gast`.

```text
param string rolle
param int port
@replicated int punkte = 0
@replicated bool fertig = false

rpc treffer(int wert):
    $ punkte = punkte + wert
    log "Spieler " + rpc.sender + " trifft: " + wert
    if punkte >= 10:
        $ fertig = true

if rolle == "host":
    host port
    await lobby.players >= 2
    await fertig
else:
    join "127.0.0.1", port
    rpc treffer(4)
    rpc treffer(6)
    await fertig
log "Endstand " + punkte
```

### Typen und Operatoren

| Typ | Werte |
| :--- | :--- |
| `int` | ganze Zahl mit 64 Bit |
| `bool` | `true`, `false` |
| `string` | Text in `"` |

Von schwach nach stark: `||` oder `or`, `&&` oder `and`, `==` `!=` `<` `<=` `>` `>=` (nur ein Vergleich pro Ausdruck, nicht verkettet), `+` `-`, `*` `/` `%`, davor `!`, `not` und `-`. `+` verbindet Texte, sobald ein Teil ein Text ist. Alle Typen werden vor dem Start geprüft.

## `param`

**Kategorie:** Netz-Anweisung | **Kontext:** Netz-Skript, oberste Ebene | **Visual-Graph-Support:** Nein

**Herkunft:** eingebaut (`de.swfdtf.core.NetScriptBindings`) | **Thread-Safety:** Ein Lauf blockiert seinen Thread. Jeder `run`-Aufruf ist eine eigene Sitzung.

### Kurzbeschreibung

Legt einen Wert fest, den der Start von außen mitgibt.

### Signaturen & Überladungen

```text
param <typ> <name>
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `typ` | Schlüsselwort | `int`, `bool`, `string` | ja | keiner | Typ des Werts. |
| `name` | Bezeichner | neu | ja | keiner | Name, danach nur lesbar. |

### Rückgabewert

- **Typ:** keiner
- **Bedeutung:** Die Anweisung liefert keinen Wert.

### Fehler / Exceptions

| Fehler | Wann |
| :--- | :--- |
| `NetScriptException`: `Parameter 'x' fehlt` | Beim Start fehlt der Wert |
| `NetScriptException`: `Parameter 'x' ist kein int` | Text ist keine ganze Zahl |
| `NetScriptException`: `Parameter 'x' ist kein bool` | Text ist nicht `true` oder `false` |
| `NetScriptException`: `'x' ist schreibgeschützt` | Zuweisung an einen Parameter |

### Beispiel

```text
param int port
log port
```

## `@replicated`

**Kategorie:** Netz-Anweisung | **Kontext:** Netz-Skript, oberste Ebene | **Visual-Graph-Support:** Nein

**Herkunft:** eingebaut (`de.swfdtf.core.NetScriptBindings`) | **Thread-Safety:** Ein Lauf blockiert seinen Thread. Jeder `run`-Aufruf ist eine eigene Sitzung.

### Kurzbeschreibung

Legt eine gemeinsame Variable an. Ändert der Host sie, bekommen alle Gäste den neuen Wert.

### Signaturen & Überladungen

```text
@replicated <typ> <name> = <startwert>
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `typ` | Schlüsselwort | `int`, `bool`, `string` | ja | keiner | Typ. |
| `name` | Bezeichner | neu | ja | keiner | Name. |
| `startwert` | passend zum Typ | Ausdruck | ja | keiner | Wert am Anfang. |

### Rückgabewert

- **Typ:** keiner
- **Bedeutung:** Die Anweisung liefert keinen Wert.

### Fehler / Exceptions

| Fehler | Wann |
| :--- | :--- |
| `NetScriptException`: `@replicated braucht einen Startwert` | `=` fehlt |
| `NetScriptException`: `Nur der Host darf @replicated-Variable 'x' setzen` | Ein Gast weist einen Wert zu. Ruf stattdessen ein RPC auf. |
| `NetScriptException`: `'x' doppelt deklariert` | Name schon vergeben |

### Beispiel

```text
@replicated int punkte = 0
log punkte
```

## `rpc`

**Kategorie:** Netz-Anweisung | **Kontext:** Netz-Skript, Definition nur auf oberster Ebene | **Visual-Graph-Support:** Nein

**Herkunft:** eingebaut (`de.swfdtf.core.NetScriptBindings`) | **Thread-Safety:** Ein Lauf blockiert seinen Thread. Jeder `run`-Aufruf ist eine eigene Sitzung.

### Kurzbeschreibung

Legt eine Funktion an, die beim Host läuft, oder ruft sie auf. RPC heißt "Aufruf aus der Ferne". Ein Gast schickt den Aufruf zum Host. Beim Host und ohne Verbindung läuft die Funktion direkt.

### Signaturen & Überladungen

```text
rpc <name>(<typ> <name> {, <typ> <name>}):
    <anweisungen>

rpc <name>(<wert> {, <wert>})
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `name` | Bezeichner | Ausdruck | ja | keiner | Name der Funktion. Mit `:` am Ende ist es die Definition, ohne ist es der Aufruf. |
| `typ` | Schlüsselwort | `int`, `bool`, `string` | in der Definition | keiner | Typ eines Parameters. |
| `wert` | passend zum Parameter | Ausdruck | im Aufruf | keiner | Argument. |

### Rückgabewert

- **Typ:** keiner
- **Bedeutung:** Der Aufruf wartet nicht auf ein Ergebnis. Warte mit `await` auf eine gemeinsame Variable.

### Fehler / Exceptions

| Fehler | Wann |
| :--- | :--- |
| `NetScriptException`: `Unbekannter RPC 'x'` | Definition fehlt |
| `NetScriptException`: `RPC 'x' erwartet` | Anzahl der Argumente passt nicht |
| `NetScriptException`: `RPC 'x' doppelt definiert` | Zweite Definition |
| `NetScriptException`: `rpc 'x' ohne Verbindung` | Verbindung verloren |

### Beispiel

```text
@replicated int punkte = 0
rpc plus(int n):
    $ punkte = punkte + n
rpc plus(3)
log punkte
```

## `default`

**Kategorie:** Netz-Anweisung | **Kontext:** Netz-Skript | **Visual-Graph-Support:** Nein

**Herkunft:** eingebaut (`de.swfdtf.core.NetScriptBindings`) | **Thread-Safety:** Ein Lauf blockiert seinen Thread. Jeder `run`-Aufruf ist eine eigene Sitzung.

### Kurzbeschreibung

Legt eine eigene Variable an, die nur auf diesem Rechner gilt.

### Signaturen & Überladungen

```text
default <name> = <wert>
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `name` | Bezeichner | neu im Block | ja | keiner | Name. |
| `wert` | beliebig | Ausdruck | ja | keiner | Startwert, bestimmt den Typ. |

### Rückgabewert

- **Typ:** keiner
- **Bedeutung:** Die Anweisung liefert keinen Wert.

### Fehler / Exceptions

| Fehler | Wann |
| :--- | :--- |
| `NetScriptException`: `'x' ist bereits deklariert` | Name schon vergeben |

### Beispiel

```text
default runde = 1
log runde
```

## `$`

**Kategorie:** Netz-Anweisung | **Kontext:** Netz-Skript | **Visual-Graph-Support:** Nein

**Herkunft:** eingebaut (`de.swfdtf.core.NetScriptBindings`) | **Thread-Safety:** Ein Lauf blockiert seinen Thread. Jeder `run`-Aufruf ist eine eigene Sitzung.

### Kurzbeschreibung

Gibt einer Variablen einen neuen Wert.

### Signaturen & Überladungen

```text
$ <name> = <wert>
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `name` | Bezeichner | Ausdruck | ja | keiner | Eigene oder gemeinsame Variable. |
| `wert` | gleicher Typ | Ausdruck | ja | keiner | Neuer Wert. |

### Rückgabewert

- **Typ:** keiner
- **Bedeutung:** Die Anweisung liefert keinen Wert.

### Fehler / Exceptions

| Fehler | Wann |
| :--- | :--- |
| `NetScriptException`: `Unbekannte Variable 'x'` | Vorher kein `default` oder `@replicated` |
| `NetScriptException`: `Typfehler in` | Typ passt nicht |

### Beispiel

```text
default runde = 1
$ runde = runde + 1
log runde
```

## `if`

**Kategorie:** Netz-Anweisung | **Kontext:** Netz-Skript | **Visual-Graph-Support:** Nein

**Herkunft:** eingebaut (`de.swfdtf.core.NetScriptBindings`) | **Thread-Safety:** Ein Lauf blockiert seinen Thread. Jeder `run`-Aufruf ist eine eigene Sitzung.

### Kurzbeschreibung

Führt einen Block nur bei wahrer Bedingung aus.

### Signaturen & Überladungen

```text
if <bedingung>:
    <anweisungen>
elif <bedingung>:
    <anweisungen>
else:
    <anweisungen>
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `bedingung` | `bool` | Ausdruck | ja | keiner | Entscheidet. |

### Rückgabewert

- **Typ:** keiner
- **Bedeutung:** Die Anweisung liefert keinen Wert.

### Fehler / Exceptions

| Fehler | Wann |
| :--- | :--- |
| `NetScriptException`: `'elif' ohne vorheriges if` | Einzelnes `elif` oder `else` |

### Beispiel

```text
default n = 3
if n > 2:
    log "viel"
else:
    log "wenig"
```

## `host`

**Kategorie:** Netz-Anweisung | **Kontext:** Netz-Skript | **Visual-Graph-Support:** Nein

**Herkunft:** eingebaut (`de.swfdtf.core.NetScriptBindings`) | **Thread-Safety:** Ein Lauf blockiert seinen Thread. Jeder `run`-Aufruf ist eine eigene Sitzung.

### Kurzbeschreibung

Öffnet eine Sitzung. Danach ist dieser Rechner der Host mit der Spielernummer 0. Am Skriptende wartet der Host, bis alle Gäste weg sind, höchstens bis zum Zeitlimit.

### Signaturen & Überladungen

```text
host <port>
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `port` | `int` | 0 bis 65535 | ja | keiner | Netzwerk-Anschluss. Bei `0` sucht das System einen freien aus. |

### Rückgabewert

- **Typ:** keiner
- **Bedeutung:** Die Anweisung liefert keinen Wert.

### Fehler / Exceptions

| Fehler | Wann |
| :--- | :--- |
| `NetScriptException`: `Sitzung bereits aktiv` | Schon Host oder Gast |
| `NetScriptException`: `host fehlgeschlagen` | Anschluss belegt |

### Beispiel

```text
host 0
log lobby.isHost
```

## `join`

**Kategorie:** Netz-Anweisung | **Kontext:** Netz-Skript | **Visual-Graph-Support:** Nein

**Herkunft:** eingebaut (`de.swfdtf.core.NetScriptBindings`) | **Thread-Safety:** Ein Lauf blockiert seinen Thread. Jeder `run`-Aufruf ist eine eigene Sitzung.

### Kurzbeschreibung

Tritt einer Sitzung bei und wartet auf die Verbindung.

### Signaturen & Überladungen

```text
join <adresse>, <port>
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `adresse` | `string` | Ausdruck | ja | keiner | Adresse des Hosts, meist `"127.0.0.1"`. |
| `port` | `int` | 1 bis 65535 | ja | keiner | Anschluss des Hosts. |

### Rückgabewert

- **Typ:** keiner
- **Bedeutung:** Die Anweisung liefert keinen Wert.

### Fehler / Exceptions

| Fehler | Wann |
| :--- | :--- |
| `NetScriptException`: `Sitzung bereits aktiv` | Schon Host oder Gast |
| `NetScriptException`: `join fehlgeschlagen` | Bis zum Zeitlimit kein Host erreichbar |
| `NetScriptException`: `Zeitüberschreitung bei Verbindungsaufbau` | Der Host antwortet nicht |

### Beispiel

```text
param int port
join "127.0.0.1", port
log lobby.playerId
```

## `await`

**Kategorie:** Netz-Anweisung | **Kontext:** Netz-Skript | **Visual-Graph-Support:** Nein

**Herkunft:** eingebaut (`de.swfdtf.core.NetScriptBindings`) | **Thread-Safety:** Ein Lauf blockiert seinen Thread. Jeder `run`-Aufruf ist eine eigene Sitzung.

### Kurzbeschreibung

Wartet, bis eine Bedingung wahr ist.

### Signaturen & Überladungen

```text
await <bedingung>
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `bedingung` | `bool` | Ausdruck | ja | keiner | Wird bei jeder Änderung neu geprüft. |

### Rückgabewert

- **Typ:** keiner
- **Bedeutung:** Die Anweisung liefert keinen Wert.

### Fehler / Exceptions

| Fehler | Wann |
| :--- | :--- |
| `NetScriptException`: `Zeitüberschreitung bei await` | Zeitlimit erreicht, Vorgabe 20 Sekunden |

### Beispiel

```text
host 0
await lobby.players >= 1
```

## `log`

**Kategorie:** Netz-Anweisung | **Kontext:** Netz-Skript | **Visual-Graph-Support:** Nein

**Herkunft:** eingebaut (`de.swfdtf.core.NetScriptBindings`) | **Thread-Safety:** Ein Lauf blockiert seinen Thread. Jeder `run`-Aufruf ist eine eigene Sitzung.

### Kurzbeschreibung

Schreibt eine Zeile in das Protokoll.

### Signaturen & Überladungen

```text
log <wert>
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `wert` | beliebig | Ausdruck | ja | keiner | Ausgabe. |

### Rückgabewert

- **Typ:** keiner
- **Bedeutung:** Die Anweisung liefert keinen Wert.

### Fehler / Exceptions

Keine eigenen Fehler.

### Beispiel

```text
log "Hallo"
```

## `lobby und rpc.sender`

**Kategorie:** Eingebaute Namen | **Kontext:** Netz-Skript | **Visual-Graph-Support:** Nein

**Herkunft:** eingebaut (`de.swfdtf.core.NetScriptBindings`) | **Thread-Safety:** Ein Lauf blockiert seinen Thread. Jeder `run`-Aufruf ist eine eigene Sitzung.

### Kurzbeschreibung

Feste Namen mit Angaben zur Sitzung. Du kannst sie nur lesen.

### Signaturen & Überladungen

```text
lobby.players     -> int
lobby.playerId    -> int
lobby.isHost      -> bool
lobby.connected   -> bool
rpc.sender        -> int
```

### Argumente (`args`)

Keine Argumente.

### Rückgabewert

- **Typ:** `int` oder `bool`
- **Bedeutung:** `lobby.players` Zahl der Spieler samt Host. `lobby.playerId` eigene Nummer, Host ist 0. `lobby.isHost` ist dieser Rechner der Host. `lobby.connected` steht die Verbindung. `rpc.sender` Nummer des Aufrufers.

### Fehler / Exceptions

| Fehler | Wann |
| :--- | :--- |
| `NetScriptException`: `Unbekannter Name 'rpc.sender'` | Benutzung außerhalb einer `rpc`-Definition |
| `NetScriptException`: `'lobby.players' ist schreibgeschützt` | Zuweisung |

### Beispiel

```text
host 0
log "Spieler: " + lobby.players
```

## Weitere Fehler

Alle Fehler sind `NetScriptException`. Der Text beginnt mit `Zeile <nummer>:`, und `line()` liefert die Nummer.

| Meldung | Ursache |
| :--- | :--- |
| `Unbekannter Typ` | Anderes Wort als `int`, `bool`, `string` |
| `Unbekannter Befehl` | Zeile beginnt mit einem unbekannten Wort |
| `Unerwartete Einrückung` | Zeile zu weit eingerückt |
| `Leerer Block nach ':'` | Nach `:` fehlt ein eingerückter Block |
| `muss mit ':' enden` | Doppelpunkt fehlt |
| `nur auf oberster Ebene erlaubt` | `param`, `@replicated` oder eine `rpc`-Definition steht in einem Block |
| `Ungültiger Name` | Name enthält unerlaubte Zeichen |
| `Ausdruck erwartet` | Wert fehlt |
| `')' erwartet` | Klammer fehlt |
| `Nicht abgeschlossene Zeichenkette` | Anführungszeichen fehlt |
| `Unerwartetes Zeichen` | Zeichen gehört nicht zur Sprache |
| `Unbekannter Name` | Variable gibt es nicht |
| `Typfehler` | Typ passt nicht |
| `Division durch 0` | Teiler ist 0 bei `/` oder `%` |
