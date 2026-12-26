# Dialog und Text

Diese Seite beschreibt alle Anweisungen, die Text zeigen oder Eingaben des Spielers annehmen: Dialogzeilen, NVL-Seiten, Eingabefelder und Menüs. Danach folgen Platzhalter, Sonderzeichen, Mehrzahlformen und alle Text-Tags.

## Überblick

### Drei Arten, Dialoge zu zeigen

| Modus | Darstellung |
| :--- | :--- |
| `ADV` | Ein Textfenster unten im Bild. Jede Zeile ersetzt die vorige. |
| `NVL` | Eine ganze Seite Text. Neue Zeilen kommen unten dazu. |
| `BUBBLE` | Eine Sprechblase über der Figur. |

So wird der Modus gewählt:

- Den Ausgangswert setzt `dialogueMode` in `project.vjava.json`. Ohne Angabe gilt `ADV`.
- Der Spieler kann den Modus in seinen Einstellungen ändern. Seine Wahl geht vor.
- [`nvl show`](#nvl) zeigt die NVL-Seite, solange der Spieler nicht `BUBBLE` gewählt hat.

Im Modus `BUBBLE` sitzt die Blase über dem Bild, dessen Tag dem Kürzel der Figur gleicht. Bei aktiver 3D-Bühne geht auch ein 3D-Objekt mit dieser ID. Gibt es beides nicht, steht die Blase unten in der Mitte. Eigene Positionen speichert die Engine in `saves/bubble_layouts.json`.

### Bedienung

| Eingabe | Wirkung |
| :--- | :--- |
| Leertaste, Eingabetaste, Klick | Text sofort zeigen, danach weiter |
| `A` | Automatisch weiter |
| `Strg` | Überspringen |
| `H` | Verlauf |
| `Bild auf` | Zurückblättern |
| `Bild ab` | Wieder vorblättern |
| `S` | Schnell speichern |
| `L` | Schnell laden |
| `V` | Vorlesen an oder aus |

Das ist die Grundbelegung. Der Spieler kann die Tasten ändern. Läuft eine Figur mit `W`, `A`, `S`, `D`, lösen `A` und `S` kein automatisches Weiter und kein Speichern aus.

### Reihenfolge der Textverarbeitung

```mermaid
flowchart LR
    A[Text im Skript] --> B[Übersetzung]
    B --> C[Mehrzahl und Auswahl]
    C --> D["Platzhalter [name]"]
    D --> E[Text-Tags]
    E --> F[Anzeige]
```

## `say`

**Kategorie:** Dialog | **Kontext:** im Label | **Visual-Graph-Support:** Eingeschränkt (`with` geht verloren) | **AST-Knoten:** `SayStatement`

### Kurzbeschreibung

Zeigt eine Zeile Text und wartet, bis der Spieler weiterklickt. Ein Schlüsselwort `say` schreibst du nicht. Die Zeile beginnt mit dem Text oder mit dem Kürzel der Figur.

### Syntax

```text
"<text>"
"<text>" with <übergang>
<sprecher> "<text>"
<sprecher> "<text>" with <übergang>
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<sprecher>` | Positional | Kürzel aus [`define`](deklarationen.md#define) | nein | keiner (Erzähler) | Wer spricht. Ein unbekanntes Kürzel erscheint selbst als Name. |
| `<text>` | Positional | Zeichenkette in `"` | ja | keiner | Darf Platzhalter und Text-Tags enthalten. |
| `with` | Named | `vpunch`, `hpunch` oder ein anderer Ausdruck | nein | keiner | `vpunch` lässt das Bild senkrecht wackeln, `hpunch` waagerecht. Andere Übergänge werden an dieser Stelle gelesen, aber nicht abgespielt. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Das Skript hält an. Der Status ist `WAITING_DIALOGUE`. Der erste Klick zeigt den ganzen Text, der nächste geht weiter.
- **Nebeneffekte / Ausgelöste Events:** Die Zeile kommt in den Verlauf und gilt danach als gelesen. Gelesene Zeilen merkt sich die Engine über alle Spielstände hinweg. Vor der Zeile entsteht ein Punkt zum Zurückblättern.
- **Persistenz im Savegame:** Gespeichert werden Stelle, Text, Sprecher, NVL-Zeilen und Pfad der Sprachaufnahme. Nach dem Laden erscheint dieselbe Zeile wieder.

### Minimalbeispiel

```vjava
define lena = Character("Lena", color="#58a6ff")

label start:
    "Es klopft an der Tür."
    lena "Hallo! Ist da jemand?"
    "Die Tür fällt zu!" with vpunch
    return
```

### Typische Fehler und Hinweise

- Dialogzeilen brauchen doppelte Anführungszeichen. Eine Zeile in `'` wird nicht erkannt.
- Anführungszeichen im Text schreibst du als `\"`.
- `Unexpected trailing tokens in dialogue line: <zeile>`: Hinter dem Text steht etwas anderes als `with`.
- `Expected transition expression after 'with'`: Hinter `with` fehlt der Übergang.
- Ein Gesichtsausdruck in der Dialogzeile geht nicht, etwa `lena happy "Hallo"`. Schreibe davor `show lena happy`.

### Siehe auch

- [`define`](deklarationen.md#define)
- [Text-Tags](#text-tags)
- [`voice`](audio.md#voice)
- [`translate`](deklarationen.md#translate)

## `nvl`

**Kategorie:** Dialog | **Kontext:** im Label | **Visual-Graph-Support:** Nein | **AST-Knoten:** `NvlStatement`

### Kurzbeschreibung

Schaltet die Darstellung als Textseite ein und aus oder leert die Seite. So wirkt der Text wie in einem Buch.

### Syntax

```text
nvl show
nvl hide
nvl clear
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `show` | Positional | Schlüsselwort | eines der drei | keiner | Schaltet NVL ein. Ab jetzt sammelt die Seite jede Dialogzeile. |
| `hide` | Positional | Schlüsselwort | eines der drei | keiner | Schaltet NVL aus. Die gesammelten Zeilen bleiben erhalten. |
| `clear` | Positional | Schlüsselwort | eines der drei | keiner | Leert die Seite. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Wirkt sofort und hält das Skript nicht an.
- **Nebeneffekte / Ausgelöste Events:** Zeilen einer Figur erscheinen als `Name: Text`. Die neueste Zeile ist hell, ältere sind blasser.
- **Persistenz im Savegame:** Modus und Zeilen werden gespeichert.

### Minimalbeispiel

```vjava
define lena = Character("Lena")

label start:
    nvl clear
    nvl show
    "Der Winter kam früh in diesem Jahr."
    lena "Ich erinnere mich gut."
    nvl clear
    "Eine neue Seite beginnt."
    nvl hide
    "Wieder im normalen Textfenster."
    return
```

### Typische Fehler und Hinweise

- `Expected 'nvl show', 'nvl hide', or 'nvl clear'`: Das zweite Wort fehlt oder ist falsch.
- Die Seite wird nicht von selbst geleert. Rufe `nvl clear` rechtzeitig auf.

### Siehe auch

- [`say`](#say)

## `window`

**Kategorie:** Dialog | **Kontext:** im Label | **Visual-Graph-Support:** Nein | **AST-Knoten:** `WindowStatement`

### Kurzbeschreibung

Merkt sich einen Wunsch für das Textfenster. **Die mitgelieferten Oberflächen werten ihn nicht aus. Die Anweisung hat deshalb keine sichtbare Wirkung.**

### Syntax

```text
window show
window hide
window auto
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `show` | Positional | Schlüsselwort | eines der drei | keiner | Merkt sich `show`. |
| `hide` | Positional | Schlüsselwort | eines der drei | keiner | Merkt sich `hide`. |
| `auto` | Positional | Schlüsselwort | eines der drei | keiner | Merkt sich `auto`. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Wirkt sofort und hält das Skript nicht an.
- **Nebeneffekte / Ausgelöste Events:** Setzt die Engine-Eigenschaft `dialogueWindowAction`. Java-Code kann sie dort oder mit `getWindowAction()` lesen.
- **Persistenz im Savegame:** Wird nicht gespeichert.

### Minimalbeispiel

```vjava
label start:
    window hide
    "Das Textfenster ist trotzdem zu sehen."
    window auto
    return
```

### Typische Fehler und Hinweise

- Willst du das Bild ohne Text zeigen, nutze [`pause`](buehne-2d.md#pause) statt einer Dialogzeile.

### Siehe auch

- [2D-Bühne](buehne-2d.md)

## Sprachaufnahmen

Eine Aufnahme zu einer Dialogzeile spielst du mit `voice`. Alles dazu steht unter [`voice`](audio.md#voice).

## `input`

**Kategorie:** Dialog | **Kontext:** im Label | **Visual-Graph-Support:** Nein | **AST-Knoten:** `InputStatement`

### Kurzbeschreibung

Fragt den Spieler nach einem Text und legt ihn in einer Variable ab.

### Syntax

```text
input <variable> "<frage>"
input <variable> "<frage>" default "<text>" allow "<zeichen>" length <zahl>
input <variable> "<frage>" default="<text>" allow="<zeichen>" length=<zahl>
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<variable>` | Positional | Bezeichner | ja | keiner | Bekommt die Antwort als Text. |
| `<frage>` | Positional | Zeichenkette | ja | keiner | Text über dem Eingabefeld. Wird übersetzt, Platzhalter werden ersetzt. |
| `default` | Named | Zeichenkette | nein | leer | Steht schon im Feld. Platzhalter werden ersetzt. |
| `allow` | Named | Zeichenkette | nein | alle Zeichen | Liste der erlaubten Zeichen. Alle anderen werden entfernt. |
| `length` | Named | ganze Zahl | nein | `0` (keine Grenze) | Höchstzahl der Zeichen. Der Rest wird abgeschnitten. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Das Skript hält an, bis der Spieler bestätigt. Der Status ist `WAITING_INPUT`.
- **Nebeneffekte / Ausgelöste Events:** Setzt die Variable.
- **Persistenz im Savegame:** Die Variable wird gespeichert. Wird während der Frage gespeichert, erscheint die Frage nach dem Laden erneut.

### Minimalbeispiel

```vjava
default name = "Alex"
default pin = ""

label start:
    input name "Wie heißt du?" default "Alex" length 12
    input pin "Gib vier Ziffern ein." allow "0123456789" length 4
    if name == "":
        $ name = "Alex"
    "Willkommen, [name]!"
    return
```

### Typische Fehler und Hinweise

- Die Antwort ist immer Text, auch wenn nur Ziffern erlaubt sind.
- Löscht der Spieler den Vorschlag, bleibt die Antwort leer. `default` springt dann nicht ein. Prüfe auf `""`.
- `Expected 'input <var> "<prompt>"'`: Variable oder Frage fehlt.
- `Unknown option in 'input' statement: <option>`: Es gibt nur `default`, `allow` und `length`.

### Siehe auch

- [`if`](kontrollfluss.md#if)
- [Eingabefeld in Screens](../ui/elements.md)

## `menu`

**Kategorie:** Dialog | **Kontext:** im Label | **Visual-Graph-Support:** Eingeschränkt (nur Optionen mit Sprungziel; Frage, Bedingungen und Zeitgrenze gehen verloren) | **AST-Knoten:** `MenuStatement`, `MenuChoice`

### Kurzbeschreibung

Lässt den Spieler wählen. Jede Option springt zu einem Label oder führt einen eigenen Block aus.

### Syntax

```text
menu:
menu "<frage>":
    "<frage>"
    timeout <sekunden> -> <label>
    timeout <sekunden> -> jump <label>
    timeout <sekunden>:
        jump <label>
    "<option>" -> <label>
    "<option>" -> jump <label>
    "<option>":
        <anweisungen>
    "<option>" if <bedingung>:
        <anweisungen>
    "<option>" disabled:
        <anweisungen>
    "<option>" disabled if <bedingung>:
        <anweisungen>
    "<option>" if <bedingung> disabled:
        <anweisungen>
```

`if` und `disabled` gehen auch vor `->`. Die Frage steht entweder im Kopf oder als erste Zeile im Block.

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<frage>` | Positional | Zeichenkette | nein | keine | Text über den Optionen. |
| `<option>` | Positional | Zeichenkette | ja, mindestens eine | keiner | Beschriftung. Wird übersetzt, Platzhalter werden ersetzt. |
| `->` | Attr | Name eines Labels | `->` oder Block | keiner | Springt zum Label. Das Wort `jump` davor ist freiwillig. Ausdrücke gehen hier nicht. |
| `jump` | Attr | Name eines Labels | nein | keiner | Freiwilliges Wort hinter `->`. Im Block von `timeout` Pflicht. |
| `if` | Attr | Bedingung | nein | keine | Die Option erscheint nur, wenn die Bedingung wahr ist. |
| `disabled` | Attr | Schalter | nein | aus | Zeigt die Option auch dann, wenn sie nicht wählbar ist. |
| `timeout` | Attr | Sekunden | nein | keine Grenze | Nach dieser Zeit springt das Spiel zum angegebenen Label. |

So wirken die Zusätze zusammen:

| Form | Bedingung wahr | Bedingung falsch |
| :--- | :--- | :--- |
| ohne Zusatz | sichtbar, wählbar | entfällt |
| `if <bedingung>` | sichtbar, wählbar | unsichtbar |
| `disabled` | immer sichtbar, nie wählbar | entfällt |
| `disabled if <bedingung>` | sichtbar, **wählbar** | sichtbar, ausgegraut |
| `if <bedingung> disabled` | sichtbar, **wählbar** | sichtbar, ausgegraut |

Lies `disabled if gold >= 10` also als „ausgegraut zeigen, solange `gold >= 10` nicht stimmt“.

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Das Skript hält an. Der Status ist `WAITING_MENU`. Bedingungen und Texte werden einmal beim Öffnen berechnet. Nach einem Block geht es unter dem Menü weiter.
- **Nebeneffekte / Ausgelöste Events:** Mit `timeout` setzt die Engine laufend `_menu_timeout_remaining` (Restzeit in Sekunden) und `_menu_timeout_progress` (von 1 bis 0). Die Zeit läuft in echten Sekunden, `time_scale` ändert sie nicht.
- **Persistenz im Savegame:** Ein offenes Menü ist nach dem Laden wieder offen. Die Zeitgrenze beginnt dann von vorn.

### Minimalbeispiel

```vjava
default gold = 5

label start:
    menu "Was willst du kaufen?":
        "Brot für 3" if gold >= 3:
            $ gold -= 3
            "Du isst das Brot."
        "Schwert für 20" disabled if gold >= 20:
            $ gold -= 20
            "Du hast ein Schwert."
        "Gehen" -> ende
    "Du hast noch [gold] Münzen."
    jump ende

label ende:
    menu:
        "Schnell! Links oder rechts?"
        timeout 5 -> zu_spaet
        "Links":
            "Du gehst nach links."
        "Rechts":
            "Du gehst nach rechts."
    return

label zu_spaet:
    "Du hast zu lange gezögert."
    return
```

### Typische Fehler und Hinweise

- Achte darauf, dass immer mindestens eine Option wählbar ist. Sonst kommt der Spieler nicht weiter.
- Im Block von `timeout` zählt nur das `jump`. Andere Anweisungen darin werden übergangen.
- `Menu choice must end with '-> jump <label>' or ':'`: Einer Option fehlt Ziel oder Block.
- `Menu choice must specify '-> jump <label>' or ':' block`: Ebenso, nach einem Zusatz.
- `Expected '-> jump <label>' or ':' in menu timeout`: Der Zeitgrenze fehlt das Ziel.
- `Menu 'timeout:' block must contain a 'jump <label>' statement`: Im Block fehlt `jump`.
- `Unexpected entry inside 'menu:'`: Eine Zeile ist weder Option noch `timeout`.
- `Expected 'if <condition>' or 'disabled' on menu choice`: Der Zusatz ist unbekannt.

### Siehe auch

- [`jump`](kontrollfluss.md#jump)
- [`if`](kontrollfluss.md#if)

## `block_rollback`

**Kategorie:** Dialog | **Kontext:** im Label | **Visual-Graph-Support:** Nein | **AST-Knoten:** `BlockRollbackStatement`

### Kurzbeschreibung

Verhindert, dass der Spieler über diese Stelle zurückblättert. So bleibt eine Entscheidung endgültig.

### Syntax

```text
block_rollback
```

### Argumente

Keine Argumente.

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Wirkt sofort. Die Sperre sitzt vor der nächsten Stelle, an der das Spiel wartet.
- **Nebeneffekte / Ausgelöste Events:** Auch ein Sprung aus dem Verlauf kommt nicht mehr hinter die Sperre zurück.
- **Persistenz im Savegame:** Ältere Spielstände kann der Spieler weiterhin laden.

### Minimalbeispiel

```vjava
label start:
    menu "Unterschreibst du?":
        "Ja":
            $ vertrag = true
        "Nein":
            $ vertrag = false
    block_rollback
    "Das ist jetzt entschieden."
    return
```

### Typische Fehler und Hinweise

- `Unexpected arguments after 'block_rollback'`: Dahinter darf nichts stehen.

### Siehe auch

- [Speichern und Sicherheit](../../explanation/persistence-and-security.md)

## Interpolation

Ein Platzhalter in eckigen Klammern wird durch einen Wert ersetzt. Das gilt in Dialogen, Figurennamen, Menüs, Eingabefragen und Screen-Texten.

### Formen

| Form | Wirkung |
| :--- | :--- |
| `[name]` | Wert der Variable `name`. |
| `[name:<format>]` | Wert als Zahl in einem bestimmten Format. |
| `[liste.size()]` | Ausdruck. Er braucht einen Punkt oder eine runde Klammer. |
| `[(gold + 1)]` | Rechnung. Die runden Klammern sind Pflicht. |
| `[Klasse.methode()]` | Aufruf einer importierten Java-Klasse. |
| `[engine.version]` | Version der Engine. |
| `[engine.vjava]` | Version der Sprache vJava. |

Die Engine sucht einen Namen zuerst im Spielstand, dann in den dauerhaften Daten (`persistent`), dann in den eingebauten Werten. Erst danach wertet sie ihn als Ausdruck aus.

### Zahlenformate

Ein Format besteht aus freiwilligen Zeichen, Breite, Nachkommastellen und einem Buchstaben. Das Dezimalzeichen ist immer ein Punkt.

| Teil | Werte | Bedeutung |
| :--- | :--- | :--- |
| Zeichen | `0`, `+`, `,`, `-`, Leerzeichen | mit Nullen füllen, Vorzeichen zeigen, Tausender trennen, linksbündig, Platz für das Vorzeichen |
| Breite | Zahl | Mindestzahl der Zeichen |
| Nachkommastellen | `.` und Zahl | Stellen nach dem Punkt |
| Art | `d`, `D` | ganze Zahl |
| Art | `f`, `F` | Kommazahl |
| Art | `s` | Text |
| Art | `%` | Prozent. Der Wert wird mit 100 malgenommen. |

```vjava
default gold = 5
default anteil = 0.256
default liste = ["Seil", "Karte"]

label start:
    "Gold: [gold], dreistellig: [gold:03d], mit Komma: [gold:.2f]"
    "Anteil: [anteil:.1%]"
    "Nächste Münze: [(gold + 1)], Dinge: [liste.size()]"
    "Engine [engine.version], Sprache [engine.vjava]"
    return
```

### Was nicht ersetzt wird

- Unbekannte Namen und Variablen ohne Wert bleiben wörtlich stehen, etwa `[fehlt]`.
- `[gold + 1]` ohne runde Klammern bleibt stehen.
- `[liste[0]]` bleibt stehen, weil Klammern in Klammern nicht gehen. Nutze `[liste.get(0)]` oder lege den Wert vorher in eine Variable.

## Sonderzeichen im Text

| Schreibweise | Ergebnis |
| :--- | :--- |
| `\"` | Anführungszeichen |
| `\'` | einfaches Anführungszeichen |
| `\\` | umgekehrter Schrägstrich |
| `\n` | neue Zeile |
| `\t` | Tabulator |
| `\r` | Wagenrücklauf |
| `[[` | eine eckige Klammer `[` |
| `{{` | eine geschweifte Klammer `{` |

Eine schließende Klammer schreibst du einfach. `]]` und `}}` werden nicht zusammengefasst: Aus `{{b}}` wird `{b}}`.

```vjava
label start:
    "Sie sagte: \"Drücke [[X], um {{fett} zu sehen.\""
    return
```

## Mehrzahl und Auswahl

Texte können sich nach einem Wert richten. Die Schreibweise folgt ICU, einem verbreiteten Standard für Übersetzungen.

### Mehrzahl mit `plural`

```text
{<variable>, plural, =<zahl> {<text>} one {<text>} other {<text>}}
```

| Zweig | Gilt für |
| :--- | :--- |
| `=<zahl>` | genau diese Zahl. Hat Vorrang. |
| `one` | Einzahl. Meist die 1, auf Französisch 0 bis 1. Japanisch hat keine. |
| `few` | kleine Mengen im Polnischen |
| `many` | große Mengen im Polnischen |
| `other` | alles andere. Bitte immer angeben. |

`#` steht für die Zahl. Ist der Wert keine Zahl, gilt 0. Welche Zweige zählen, hängt von der eingestellten Sprache ab. Die Zweige `zero` und `two` werden in keiner Sprache gewählt. Schreibe dafür `=0` und `=2`.

### Auswahl mit `select`

```text
{<variable>, select, <wert> {<text>} other {<text>}}
```

Es gewinnt der Zweig, der wie der Wert heißt. Groß- und Kleinschreibung ist zweitrangig. Passt keiner, gilt `other`. Fehlt auch `other`, gilt der erste Zweig.

```vjava
default aepfel = 3
default wetter = "regen"

label start:
    "Du hast {aepfel, plural, =0 {keine Äpfel} one {einen Apfel} other {# Äpfel}}."
    "{wetter, select, sonne {Die Sonne scheint.} regen {Es regnet.} other {Es ist grau.}}"
    return
```

### Grenzen

- Die Formen `number`, `date` und `selectordinal` sowie `offset:` kennt nur das Werkzeug, das Texte für Übersetzer sammelt. Im Spiel bleiben sie wörtlich stehen.
- Zweige dürfen weitere `plural`- und `select`-Formen enthalten.

## Text-Tags

Tags in geschweiften Klammern ändern Aussehen und Ablauf eines Textes. Ein Tag gilt bis zu seinem Ende-Tag oder bis zum Ende der Zeile. Tags dürfen ineinander stehen, und Groß- und Kleinschreibung ist egal.

Ein unbekannter oder falscher Tag bleibt als Text stehen. Der Editor meldet zusätzlich diese Codes:

| Code | Bedeutung |
| :--- | :--- |
| `UNCLOSED_TAG` | Ein Tag wird nicht geschlossen. |
| `UNEXPECTED_CLOSE` | Ein Ende-Tag ohne Anfang. |
| `UNTERMINATED_TAG` | Die Klammer `}` fehlt. |
| `EMPTY_TAG` | Der Tag ist leer. |
| `INVALID_TAG` | Name oder Wert ist ungültig. |
| `UNTERMINATED_INTERPOLATION` | Die Klammer `]` fehlt. |

### Aussehen

| Tag | Ende | Wert | Wirkung |
| :--- | :--- | :--- | :--- |
| `{b}` | `{/b}` | keiner | Fett. |
| `{i}` | `{/i}` | keiner | Kursiv. |
| `{u}` | `{/u}` | keiner | Unterstrichen. |
| `{s}` | `{/s}` | keiner | Durchgestrichen. |
| `{sc}` | `{/sc}` | keiner | Kapitälchen (kleine Großbuchstaben). |
| `{plain}` | keins | keiner | Setzt alle Formate zurück. |
| `{color=#ff5555}` | `{/color}` | `#rgb`, `#rgba`, `#rrggbb`, `#rrggbbaa`, das `#` ist freiwillig | Textfarbe. Namen wie `red` gehen nicht. |
| `{alpha=0.5}` | `{/alpha}` | 0 bis 1 | Deckkraft. Werte außerhalb werden begrenzt. |
| `{size=36}` | `{/size}` | Pixel, größer als 0 | Feste Schriftgröße. |
| `{size=+8}`, `{size=-4}` | `{/size}` | Zahl mit Vorzeichen | Größer oder kleiner als bisher. |
| `{font=<pfad>}` | `{/font}` | Schriftdatei oder angemeldeter Name | Schriftart. |
| `{k=2.5}` | `{/k}` | Pixel | Zusätzlicher Abstand zwischen den Zeichen. |
| `{gradient=#ff0000,#0000ff}` | `{/gradient}` | zwei Farben, getrennt mit `,`, `;` oder Leerzeichen | Farbverlauf. |
| `{ot=smcp,onum,-liga}` | `{/ot}` | Liste von OpenType-Funktionen | Schaltet Funktionen der Schrift. An: `tag`, `+tag`, `tag=1`. Aus: `-tag`, `tag=0`. |
| `{axis=wght:650,wdth:90}` | `{/axis}` | Liste `<achse>:<zahl>` | Stellt Achsen einer variablen Schrift ein, etwa die Strichstärke. |

### Bewegung

| Tag | Ende | Wirkung |
| :--- | :--- | :--- |
| `{wave}` | `{/wave}` | Buchstaben bewegen sich wie eine Welle. |
| `{jitter}` | `{/jitter}` | Buchstaben zittern. |
| `{shake}` | `{/shake}` | Alias für `{jitter}`. |

### Ablauf

| Tag | Ende | Wirkung |
| :--- | :--- | :--- |
| `{w}` | keins | Wartet mitten im Text auf einen Klick. |
| `{w=1.5}` | keins | Wartet 1,5 Sekunden. |
| `{p}` | keins | Neue Zeile, dann Warten auf einen Klick. |
| `{p=0.5}` | keins | Neue Zeile, dann 0,5 Sekunden warten. |
| `{fast}` | keins | Zeigt alles davor sofort. |
| `{cps=20}` | `{/cps}` | Tempo in Zeichen je Sekunde. 0 zeigt den Text sofort. |
| `{nw}` | keins | Soll ohne Klick weitergehen. Wird gelesen, aber von den mitgelieferten Dialogfenstern nicht ausgewertet. |

### Lesehilfen über dem Text

Furigana sind kleine Zeichen über einem Wort. Sie zeigen seine Aussprache.

| Tag | Wirkung |
| :--- | :--- |
| `{rb}<text>{/rb}{rt}<lesung>{/rt}` | Setzt die Lesung über den Text. |
| `{ruby=<lesung>}<text>{/ruby}` | Kurzform mit der Lesung im Tag. |
| `{ruby:<text>\|<lesung>}` | Kurzform ohne Ende-Tag. |

### Bilder und Links

| Tag | Ende | Wirkung |
| :--- | :--- | :--- |
| `{image=<pfad>}` | keins | Kleines Bild mitten im Text. |
| `{a=codex:<id>}` | `{/a}` | Öffnet einen Eintrag im Codex (Nachschlagewerk des Spiels). |
| `{a=jump:<label>}` | `{/a}` | Springt zu einem Label. |
| `{a=screen:<name>}` | `{/a}` | Zeigt einen Screen. |

Andere Ziele in `{a=<ziel>}` tun nichts. Klicks auf Links wirken nur im Modus `ADV`.

### Beispiel

```vjava
define lena = Character("Lena", color="#58a6ff")

label start:
    lena "{b}Fett{/b}, {i}kursiv{/i}, {u}unterstrichen{/u} und {s}gestrichen{/s}."
    lena "{color=#ff5555}Rot{/color}, {size=+8}groß{/size}, {alpha=0.5}blass{/alpha}, {k=3}weit{/k}."
    lena "{gradient=#ff0000,#0000ff}Verlauf{/gradient}, {wave}Welle{/wave}, {shake}Zittern{/shake}."
    lena "Moment.{w} Noch einer.{w=0.5} {cps=15}Ganz langsam.{/cps}{p}Neue Zeile."
    lena "{ruby=かんじ}漢字{/ruby} und {rb}日本{/rb}{rt}にほん{/rt}."
    lena "Willst du {a=jump:garten}in den Garten{/a}?"
    return

label garten:
    "Du bist im Garten."
    return
```

### Hinweise

- Eine wörtliche `{` schreibst du als `{{`.
- Tags wirken auch in Menüs, Eingabefragen und Screen-Texten. Die Warte-Tags gehören in Dialogzeilen.

## Siehe auch

- [Kontrollfluss](kontrollfluss.md)
- [Deklarationen](deklarationen.md)
- [Audio](audio.md)
- [UI-Elemente](../ui/elements.md)
