# Deklarationen

Diese Seite beschreibt alles, was in einer `.vjava`-Datei ganz links am Zeilenanfang steht: Figuren, Variablen, Bilder, Animationen, Screens, Übersetzungen, Labels und Einstellungen. Eine Deklaration legt etwas fest. Die Handlung selbst steht in Labels.

## Aufbau einer Datei

### Welche Dateien gelesen werden

Die Engine liest alle Dateien `*.vjava` unterhalb des Projektordners, auch in Unterordnern. Sie sortiert sie nach dem relativen Pfad und fügt sie zu einem Projekt zusammen. Diese Ordner überspringt sie: `.git`, `build`, `.gradle`, `saves`, `out`, `dist`.

Du brauchst deshalb kein `include`. Ein Label aus `kapitel/eins.vjava` ist in `main.vjava` sofort bekannt.

Gibt es denselben Namen zweimal, gewinnt die später gelesene Deklaration. Das gilt für Figuren, `image`, `layeredimage`, `transform`, `label`, `screen`, `object3d` und `room3d`. Im Protokoll steht dann `Duplicate <art> '<name>' at <ort> overrides previous definition at <ort>`. Bei `config` ersetzt der spätere Wert den früheren.

### Zeichen, Einrückung und Kommentare

| Regel | Verhalten |
| :--- | :--- |
| Zeichensatz | UTF-8. Ein BOM (unsichtbare Kennung am Dateianfang) wird entfernt. |
| Einrückung | Leerzeichen oder Tabulatoren. Ein Tabulator zählt bis zu 4 Spalten. Nutze am besten nur 4 Leerzeichen. |
| Rückkehr auf eine unbekannte Einrückung | Fehler `Invalid dedent alignment: expected X indentation columns, but found Y` |
| Eingerückte Zeile ohne Kopf darüber | Fehler `Unexpected indentation at top level` |
| Größte Verschachtelung | 64 Ebenen, je für Anweisungen, ATL und Screens |
| Kommentar | `#` oder `//` bis zum Zeilenende, außerhalb von Anführungszeichen |
| Zeichenkette | `"text"` oder `'text'`. Dialogzeilen brauchen doppelte Anführungszeichen. |
| Escapes in Zeichenketten | `\"`, `\'`, `\\`, `\n`, `\t`, `\r`. Andere Folgen bleiben stehen. |

Eine Farbe wie `#ff0000` ohne Anführungszeichen beginnt einen Kommentar. Schreibe `"#ff0000"`.

### Übersicht der Formen

Die Engine kennt am linken Rand diese Formen:

| Form | Beschrieben in |
| :--- | :--- |
| `@Java import`, Java-Block, `$`, `define`, `default`, `image`, `layeredimage`, `transform`, `screen`, `translate`, `label`, `config`, `startup`, `include`, `theme`, `macro` | dieser Seite |
| `object3d`, `room3d` | [3D-Bühne](buehne-3d.md) |
| `music_graph`, `dsp_bus`, `dsp_node`, `audio_zone` | [Audio](audio.md) |
| `input_set`, `combo`, `trigger_profile`, `body` mit seinen Annotationen, `tilemap` mit seinen Annotationen, `behavior`, `goap_action` | [Eingabe, Körper, Tilemap](eingabe-koerper-tilemap.md) |
| `module`, `import`, `from`, `export`, `pub`, `def`, `async`, `record`, `struct`, `enum`, `sealed`, `let`, `var`, `trait`, `impl`, `typealias`, `newtype`, `fn`, `gen`, `extend`, `defmacro` | [Kernsprache](kernsprache.md) |
| `@tailrec`, `@inline`, `@pure`, `@serializable`, `@deprecated`, `@hot`, `@async_iter`, `@trace`, `@derive(...)` | [Kernsprache](kernsprache.md) |

Alles andere bricht mit `Unexpected top-level declaration: '<text>'` ab. Ein Schlüsselwort `style` gibt es nicht. Aussehen legst du über [`theme`](#theme) und die Eigenschaften der Widgets fest.

### Reihenfolge beim Spielstart

```mermaid
flowchart TD
    A[Bilder, Ebenenbilder und Transforms anmelden] --> B["default, define mit Wert und $ am linken Rand"]
    B --> C[Java-Blöcke am linken Rand]
    C --> D[Start-Label]
```

Das Start-Label heißt `start`. Du kannst es in `project.vjava.json` mit `entryLabel` ändern.

### Einträge im Visual-Graph

Der Visual-Graph-Editor zeigt nur Labels als Knoten. Alles vor dem ersten Label behält er unverändert als Vorspann. Deklarationen zwischen oder nach Labels gehen beim Export aus dem Graphen verloren. Schreibe Deklarationen deshalb vor das erste Label, wenn du mit dem Graphen arbeitest.

## `define`

**Kategorie:** Deklaration | **Kontext:** linker Rand der Datei | **Visual-Graph-Support:** Nein (bleibt im Vorspann erhalten) | **AST-Knoten:** `CharacterDef`, `SetVarStatement`

### Kurzbeschreibung

Legt eine Figur mit Name und Farbe an. Mit einem anderen Ausdruck als `Character(...)` setzt `define` den Startwert einer Variable.

### Syntax

```text
define <id> = Character("<name>", <schlüssel>=<wert>, <schlüssel>=<wert>)
define <id> = Character(name="<name>", <schlüssel>=<wert>)
define <name> = <ausdruck>
```

Zwischen den Argumenten steht ein Komma.

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<id>` | Positional | Bezeichner | ja | keiner | Kürzel, das vor einer Dialogzeile steht. |
| `<name>` | Positional | Zeichenkette, `None` oder `null` | nein | leer | Angezeigter Name. Darf `[variable]` enthalten. `None` und `null` ergeben einen leeren Namen. |
| `name` | Named | Zeichenkette | nein | leer | Wie das Positionsargument. |
| `color` | Named | Farbe, etwa `"#58a6ff"` | nein | Farbe der Oberfläche | Farbe des Namens. |
| `who_color` | Named | Farbe | nein | keiner | Alias für `color`. |
| `image` | Named | Bild-Tag oder Bildpfad | nein | keiner | Bild neben dem Textfenster im ADV-Modus. Zuerst wird ein `image` mit diesem Namen gesucht, sonst gilt der Wert als Pfad. |
| `outline_color` | Named | Farbe | nein | keiner | Wird gelesen und gespeichert, aber nirgends ausgewertet. |
| `who_outline_color` | Named | Farbe | nein | keiner | Alias für `outline_color`, ebenso ohne Wirkung. |
| `voice_tag` | Named | Zeichenkette | nein | keiner | Wird gelesen, aber nirgends ausgewertet. |
| `textbox` | Named | Zeichenkette | nein | keiner | Wird gelesen, aber nirgends ausgewertet. |
| `voice_bleep` | Named | Zeichenkette | nein | keiner | Wird gelesen, aber nirgends ausgewertet. Die Tonhöhe des Tippgeräuschs ergibt sich aus der Figuren-`<id>`. |
| jeder andere Schlüssel | Named | Zeichenkette | nein | keiner | Landet in `properties()` der Figur. Die Engine selbst wertet ihn nicht aus. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Figuren stehen fest, sobald das Projekt geladen ist. `define <name> = <ausdruck>` läuft beim Spielstart wie [`default`](#default).
- **Nebeneffekte / Ausgelöste Events:** Keine.
- **Persistenz im Savegame:** Figuren stehen im Skript, nicht im Spielstand. Eine mit `define` gesetzte Variable wird gespeichert wie jede andere. Sie ist keine Konstante.

### Minimalbeispiel

```vjava
define lena = Character("Lena", color="#58a6ff")
define erzaehler = Character(None)
define maximal = 10

label start:
    lena "Hallo! Du kannst [maximal] Dinge tragen."
    erzaehler "Diese Zeile hat keinen Namen."
    return
```

### Typische Fehler und Hinweise

- `Expected '=' in define declaration: <zeile>`: Das Gleichheitszeichen fehlt.
- `Unexpected extra positional argument in Character(): <zeile>`: Nur der Name darf ohne Schlüssel stehen.
- Farben brauchen Anführungszeichen, sonst beginnt bei `#` ein Kommentar.
- Eine Figur ohne `define` geht auch. Dann steht das Kürzel selbst als Name da, und der Linter (Prüfprogramm) meldet einen unbekannten Sprecher.

### Siehe auch

- [Dialogzeile](dialog-und-text.md#say)
- [`default`](#default)

## `default`

**Kategorie:** Deklaration | **Kontext:** linker Rand der Datei | **Visual-Graph-Support:** Eingeschränkt (Blockeditor: nur ganze Zahlen; Graph: Vorspann) | **AST-Knoten:** `SetVarStatement`

### Kurzbeschreibung

Gibt einer Variable ihren Startwert. So ist sie überall bekannt, auch wenn ein Label sie noch nie gesetzt hat.

### Syntax

```text
default <variable> = <ausdruck>
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<variable>` | Positional | Bezeichner | ja | keiner | Name der Variable. |
| `<ausdruck>` | Positional | Ausdruck, etwa Zahl, Text, `true`, Liste | ja | keiner | Startwert. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Einmal bei jedem neuen Spiel, vor dem Start-Label. Die Reihenfolge ist die Lesereihenfolge der Dateien und Zeilen. Gesetzt wird nur, wenn die Variable noch fehlt.
- **Nebeneffekte / Ausgelöste Events:** Keine.
- **Persistenz im Savegame:** Die Variable wird gespeichert und mit dem Zurückblättern zurückgesetzt. Beim Laden laufen `default`-Zeilen nicht erneut. Kommt eine Variable erst in einer neuen Spielversion dazu, fehlt sie in alten Spielständen, bis das Skript sie setzt.

### Minimalbeispiel

```vjava
default gold = 5
default name = "Alex"
default inventar = ["Seil", "Karte"]

label start:
    "[name] hat [gold] Münzen und [inventar.size()] Dinge."
    return
```

### Typische Fehler und Hinweise

- Ein `default` darf nur Variablen nutzen, die weiter oben gesetzt sind. `default a = b` vor `default b = 1` ergibt für `a` den Wert `null` (kein Wert).
- Gibt es `default x` zweimal, gilt der zuerst gelesene Wert.

### Siehe auch

- [`$`-Zuweisung im Label](kontrollfluss.md#-zuweisung)
- [Interpolation](dialog-und-text.md#interpolation)

## `$` am linken Rand

**Kategorie:** Deklaration | **Kontext:** linker Rand der Datei | **Visual-Graph-Support:** Nein (bleibt im Vorspann erhalten) | **AST-Knoten:** `SetVarStatement`

### Kurzbeschreibung

Eine Zuweisung außerhalb eines Labels. Sie verhält sich genau wie [`default`](#default).

### Syntax

```text
$ <variable> = <ausdruck>
$ <variable> += <ausdruck>
$ <variable> -= <ausdruck>
$ <variable> *= <ausdruck>
$ <variable> /= <ausdruck>
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<variable>` | Positional | Bezeichner | ja | keiner | Name der Variable. |
| `<ausdruck>` | Positional | Ausdruck | ja | keiner | Startwert. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Beim Spielstart, zusammen mit den `default`-Zeilen in Lesereihenfolge. Gesetzt wird nur, wenn die Variable noch fehlt.
- **Nebeneffekte / Ausgelöste Events:** Keine.
- **Persistenz im Savegame:** Wie bei `default`.

### Minimalbeispiel

```vjava
$ punkte = 3

label start:
    "Du hast [punkte] Punkte."
    return
```

### Typische Fehler und Hinweise

- `default x = 1` und danach `$ x = 2` ergibt 1. Auch `$ x += 1` ändert am linken Rand keine vorhandene Variable. Ändere Werte in einem Label.
- Nutze für Startwerte lieber `default`. Dann ist klar, was gemeint ist.

### Siehe auch

- [`$`-Zuweisung im Label](kontrollfluss.md#-zuweisung)

## `image`

**Kategorie:** Deklaration | **Kontext:** linker Rand der Datei | **Visual-Graph-Support:** Nein (bleibt im Vorspann erhalten) | **AST-Knoten:** `ImageDef`

### Kurzbeschreibung

Gibt einer Bilddatei einen kurzen Namen für `scene` und `show`. Ein Name besteht aus einem Tag (dem Grundnamen) und beliebig vielen Attributen, etwa `lena happy`.

### Syntax

```text
image <tag> = "<pfad>"
image <tag> <attribut> <attribut> = "<pfad>"
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<tag>` | Positional | Bezeichner | ja | keiner | Grundname. Auf der Bühne steht je Tag nur ein Bild. |
| `<attribut>` | Positional | Bezeichner, beliebig viele | nein | keiner | Variante, etwa ein Gesichtsausdruck. |
| `<pfad>` | Positional | Zeichenkette | ja | keiner | Pfad ab dem Projektordner. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Steht fest, sobald das Projekt geladen ist. Ein Bild erscheint erst durch `scene` oder `show`.
- **Nebeneffekte / Ausgelöste Events:** Keine.
- **Persistenz im Savegame:** Die Deklaration nicht. Welches Bild gerade zu sehen ist, speichert die Bühne.

Bei `show lena happy` sucht die Engine in dieser Reihenfolge:

1. das `image` mit dem Namen `lena happy`,
2. das `image` mit dem Namen `lena`,
3. den Tag selbst als Pfad, wenn er `/` enthält oder auf `.png`, `.jpg` oder `.webp` endet,
4. eine Datei `lena.png` oder `lena_happy.png` in `assets/images/`, `assets/images/bg/`, `assets/images/char/` und `assets/images/sprites/`.

### Minimalbeispiel

<!-- verify: skip Bilddateien fehlen im Prüfprojekt -->
```vjava
image bg_hof = "assets/images/bg/hof.png"
image lena = "assets/images/char/lena.png"
image lena happy = "assets/images/char/lena_happy.png"

label start:
    scene bg_hof
    show lena happy at center
    "Lena lächelt."
    return
```

### Typische Fehler und Hinweise

- `Expected '=' in image declaration`: Das Gleichheitszeichen fehlt.
- Fehlt die Datei, meldet der Linter `MISSING_ASSET`.
- Die Reihenfolge der Attribute zählt: `lena happy nah` und `lena nah happy` sind zwei Namen.

### Siehe auch

- [`show`](buehne-2d.md#show)
- [`layeredimage`](#layeredimage)
- [Assets und Konventionen](../assets-and-conventions.md)

## `layeredimage`

**Kategorie:** Deklaration | **Kontext:** linker Rand der Datei | **Visual-Graph-Support:** Nein (bleibt im Vorspann erhalten) | **AST-Knoten:** `LayeredImageDef`, `AlwaysLayerEntry`, `GroupLayerEntry`, `AttributeEntry`, `ConditionalLayerEntry`

### Kurzbeschreibung

Baut eine Figur aus mehreren Bildebenen zusammen, etwa Körper, Kleidung und Gesicht. So brauchst du nicht für jede Kombination ein eigenes Bild.

### Syntax

```text
layeredimage <tag>:
    always "<pfad>"
    always:
        "<pfad>"
        "<pfad>"
        if <bedingung>:
            "<pfad>"
    group <name>:
        attribute <name> "<pfad>"
        attribute <name> default "<pfad>"
        attribute <name> if <bedingung> "<pfad>"
        attribute <name> default if <bedingung> "<pfad>"
        attribute <name>:
            "<pfad>"
    attribute <name> "<pfad>"
    if <bedingung>:
        "<pfad>"
    elif <bedingung>:
        "<pfad>"
    else:
        "<pfad>"
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<tag>` | Positional | Bezeichner | ja | keiner | Name für `show`. |
| `always` | Attr | Pfad oder Block mit Pfaden | nein | keiner | Ebene, die immer gezeichnet wird. Im Block sind mehrere Pfade und `if`-Blöcke erlaubt. |
| `group` | Attr | Name und Block | nein | keiner | Gruppe, aus der höchstens ein Attribut sichtbar ist. Darin ist nur `attribute` erlaubt. |
| `attribute` | Attr | Name und Pfad | nein | keiner | Ebene, die `show` über ihren Namen wählt. Geht in einer Gruppe und direkt im `layeredimage`. |
| `default` | Attr | Schalter an `attribute` | nein | aus | Dieses Attribut gilt, wenn kein passendes angefordert ist. Darf vor oder nach der Bedingung stehen. |
| `if` | Attr | Bedingung | nein | keiner | Zeichnet die Ebene nur, wenn die Bedingung stimmt. |
| `elif` | Attr | Bedingung | nein | keiner | Wird zur Laufzeit wie ein eigenes `if` behandelt, siehe Hinweise. |
| `else` | Attr | keiner | nein | keiner | Wird zur Laufzeit immer gezeichnet, siehe Hinweise. |
| `<pfad>` | Positional | Zeichenkette oder Ausdruck | ja | leer | Bilddatei. Enthält der Text `+` oder `?`, gilt er als Ausdruck. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Bedingungen werden bei jedem `show` dieses Tags geprüft, nicht in jedem Bild. Änderst du eine Variable, rufe `show` erneut auf. Schlägt eine Bedingung fehl, gilt sie als falsch.
- **Nebeneffekte / Ausgelöste Events:** Wechselt ein Attribut innerhalb einer Gruppe, blendet die Engine 0,20 Sekunden über. Ist kein Attribut der Gruppe `mouth` angefordert, steuert die Lippenbewegung diese Gruppe. Sie nutzt die Attribute `closed`, `half` oder `half_open` und `open`.
- **Persistenz im Savegame:** Gespeichert werden Tag und angeforderte Attribute mit der Bühne, nicht die Deklaration.

Die Ebenen liegen in der Reihenfolge übereinander, in der sie im Block stehen. Die erste liegt ganz hinten. Werden mehrere Attribute einer Gruppe angefordert, gewinnt das letzte, dessen Bedingung stimmt. Unbekannte Attribute werden ohne Meldung übergangen.

### Minimalbeispiel

<!-- verify: skip Bilddateien fehlen im Prüfprojekt -->
```vjava
default hat_hut = true

layeredimage lena:
    always "assets/images/char/lena_koerper.png"
    group outfit:
        attribute alltag default "assets/images/char/lena_alltag.png"
        attribute robe "assets/images/char/lena_robe.png"
    group gesicht:
        attribute neutral default "assets/images/char/lena_neutral.png"
        attribute froh "assets/images/char/lena_froh.png"
    if hat_hut:
        "assets/images/char/lena_hut.png"

label start:
    show lena robe froh at center
    "Lena trägt die Robe."
    return
```

### Typische Fehler und Hinweise

- **`elif` und `else` schließen sich nicht aus.** Jeder Zweig wird für sich geprüft. `elif` fragt nicht, ob der Zweig davor schon galt, und `else` wird immer gezeichnet. Schreibe die Bedingungen deshalb selbst vollständig, etwa `if hut:` und `if hut == false:`.
- In einem Block unter `attribute <name>:`, `if`, `elif` oder `else` zählt nur die erste Zeile.
- Ein Pfad auf derselben Zeile braucht Anführungszeichen.
- `Expected 'attribute' inside layeredimage group, found: <zeile>`: In einer Gruppe steht etwas anderes als `attribute`.
- `Unexpected entry in layeredimage: <zeile>`: Die Zeile ist keine der oben genannten Formen.

### Siehe auch

- [`image`](#image)
- [`show`](buehne-2d.md#show)

## `transform`

**Kategorie:** Deklaration | **Kontext:** linker Rand der Datei | **Visual-Graph-Support:** Nein (bleibt im Vorspann erhalten) | **AST-Knoten:** `TransformDef`, `AtlStep`

### Kurzbeschreibung

Beschreibt Lage und Bewegung eines Bildes unter einem Namen. Die Sprache im Block heißt ATL (Animation and Transformation Language). Derselbe Block geht auch direkt an `show <tag>:`.

### Syntax

```text
transform <name>:
    <eigenschaft> <wert> <eigenschaft> <wert>
    <eigenschaft>=<wert>
    <kurve> <sekunden> <eigenschaft> <wert>
    <kurve> <sekunden>:
        <eigenschaft> <wert>
    warp <kurve> <sekunden> <eigenschaft> <wert>
    pause <sekunden>
    repeat
    repeat <anzahl>
    pass
    parallel:
        <schritte>
    block:
        <schritte>
    contains:
        <schritte>
    choice:
        <schritte>
    on <ereignis>:
        <schritte>
```

Benutzt wird der Name mit `show <tag> at <name>`.

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<name>` | Positional | Bezeichner | ja | keiner | Name für `at`. Eine Parameterliste in Klammern dahinter wird gelesen, aber verworfen. |

Zahlen in ATL sind feste Zahlen. Variablen und Rechnungen gehen nicht.

#### Eigenschaften

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `xpos` | Named | Pixel im Raster 1920 x 1080 | nein | 0 | Waagerechte Lage. Hebt `xalign` auf. |
| `ypos` | Named | Pixel | nein | 0 | Senkrechte Lage. Hebt `yalign` auf. |
| `pos` | Named | `(x, y)` | nein | keiner | Setzt `xpos` und `ypos`. |
| `xanchor` | Named | 0 = links im Bild, 1 = rechts | nein | 0 | Punkt im Bild, der auf der Lage sitzt. |
| `yanchor` | Named | 0 = oben im Bild, 1 = unten | nein | 0 | Punkt im Bild, der auf der Lage sitzt. |
| `anchor` | Named | `(x, y)` | nein | keiner | Setzt `xanchor` und `yanchor`. |
| `xalign` | Named | Zahl, 0 = links, 1 = rechts; `none`, `null`, `nan` | nein | nicht gesetzt | Waagerechte Ausrichtung. `none`, `null` und `nan` heben sie auf. |
| `yalign` | Named | Zahl, 0 = oben, 1 = unten; `none`, `null`, `nan` | nein | nicht gesetzt | Senkrechte Ausrichtung. |
| `align` | Named | `(x, y)` | nein | keiner | Setzt `xalign` und `yalign`. |
| `zoom` | Named | Faktor | nein | 1 | Größe in beide Richtungen. |
| `xzoom` | Named | Faktor | nein | 1 | Breite. |
| `yzoom` | Named | Faktor | nein | 1 | Höhe. |
| `rotate` | Named | Grad | nein | 0 | Drehung. |
| `alpha` | Named | 0 bis 1 | nein | 1 | Deckkraft. |
| `blur` | Named | Zahl | nein | 0 | Unschärfe. |
| `parallax_x` | Named | Faktor | nein | 0 | Wie stark sich das Bild waagerecht mit der Maus verschiebt. |
| `parallaxx` | Named | Faktor | nein | keiner | Alias für `parallax_x`. |
| `parallax_y` | Named | Faktor | nein | 0 | Wie stark sich das Bild senkrecht mit der Maus verschiebt. |
| `parallaxy` | Named | Faktor | nein | keiner | Alias für `parallax_y`. |
| `crop` | Named | `(x, y, breite, höhe)`, `none`, `null` | nein | kein Ausschnitt | Zeigt nur einen Ausschnitt. |
| `matrixcolor` | Named | Farbfunktionen, siehe unten | nein | keiner | Färbt das Bild um. |

Andere Namen, etwa `subpixel` oder `xoffset`, werden ohne Meldung übergangen.

#### Farbfunktionen für `matrixcolor`

Mehrere Funktionen verbindest du mit `*`. Groß- und Kleinschreibung ist egal.

| Funktion | Alias | Argumente | Wirkung |
| :--- | :--- | :--- | :--- |
| `identity()` | `IdentityMatrix()` | keine | Keine Änderung. |
| `brightness(x)` | `BrightnessMatrix(x)` | 1 Zahl | Helligkeit. |
| `contrast(x)` | `ContrastMatrix(x)` | 1 Zahl | Kontrast. |
| `saturation(x)` | `SaturationMatrix(x)` | 1 Zahl | Farbsättigung. |
| `hue(x)` | `huerotate(x)`, `hue_rotate(x)`, `HueMatrix(x)` | 1 Zahl, Grad | Dreht den Farbton. |
| `opacity(x)` | `OpacityMatrix(x)` | 1 Zahl | Deckkraft. |
| `invert()` | `InvertMatrix()` | 0 oder 1 Zahl | Kehrt die Farben um. |
| `tint(f)` | `TintMatrix(f)` | 1 Farbe oder Zahl, 3 Zahlen oder 4 Zahlen | Färbt ein. |

Ein unbekannter Name führt zu `Unknown matrixcolor operation`.

#### Kurven

Eine Kurve bestimmt, wie schnell sich ein Wert über die Zeit ändert. Die Bewegung beginnt beim aktuellen Wert.

| Kurve | Alias | Verlauf |
| :--- | :--- | :--- |
| `linear` | keiner | gleichmäßig |
| `ease` | keiner | sanfter Anfang und sanftes Ende |
| `easein` | `ease_in` | langsamer Anfang |
| `easeout` | `ease_out` | langsames Ende |
| `easeinout` | `ease_in_out` | langsamer Anfang und langsames Ende |
| `smoothstep` | keiner | weicher Übergang an beiden Enden |
| `ease_back` | keiner | schießt kurz über das Ziel hinaus |
| `ease_bounce` | keiner | wird gelesen, läuft aber wie `linear` |
| `ease_elastic` | keiner | wird gelesen, läuft aber wie `linear` |

`warp` nimmt jede dieser Kurven als Namen. Dazu kommen `ease-in`, `ease-out`, `ease-in-out`, `easeback` und eigene Kurven als `cubic_bezier(a,b,c,d)`, `cubicbezier(a,b,c,d)` oder `bezier(a,b,c,d)`. Ein unbekannter Name läuft wie `linear`.

#### Befehle

| Befehl | Argument | Wirkung |
| :--- | :--- | :--- |
| `pause` | Sekunden, ohne Angabe 0 | Wartet bis zum nächsten Schritt. |
| `repeat` | keins, `infinite`, `forever` oder Anzahl | Wiederholt alle Schritte davor im selben Block. Die Anzahl zählt alle Durchläufe. Ohne Zahl, bei 0 und darunter endlos. |
| `pass` | keins | Tut nichts. |
| `parallel:` | Block | Startet jedes direkte Kind zugleich. Mehrere Schritte nacheinander in einem Zweig fasst du mit `block:` zusammen. |
| `block:` | Block | Führt die Schritte nacheinander aus. |
| `contains:` | Block | Wirkt wie `block:`. |
| `choice:` | Block | Führt ein zufälliges direktes Kind aus. |
| `on <ereignis>:` | Ereignisname und Block | Wird gelesen, aber nie als Ereignis ausgeführt. |
| `warp` | Kurve, Sekunden, Eigenschaften | Bewegung mit frei gewählter Kurve. |

#### Eingebaute Transforms

Diese Namen gehen in `at` ohne eigene Deklaration:

| Name | Lage |
| :--- | :--- |
| `left` | `xalign 0.15`, `yalign 1.0` |
| `center` | `xalign 0.5`, `yalign 1.0` |
| `truecenter` | `xalign 0.5`, `yalign 0.5` |
| `right` | `xalign 0.85`, `yalign 1.0` |
| `offscreenleft` | `xpos -600` |
| `offscreenright` | `xpos 2520` |
| `reset` | Ausgangslage |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Beginnt mit `show` und läuft weiter, während das Skript fortfährt. Das nächste `show` desselben Tags ersetzt die Animation, `hide` beendet sie. `time_scale` ändert auch ihr Tempo.
- **Nebeneffekte / Ausgelöste Events:** Keine. Das Skript wartet nicht auf das Ende.
- **Persistenz im Savegame:** Die Deklaration nicht. Die Bühne speichert, welche Bilder zu sehen sind.

### Minimalbeispiel

<!-- verify: skip Bilddateien fehlen im Prüfprojekt -->
```vjava
image lena = "assets/images/char/lena.png"

transform auftritt:
    xalign 0.5 yalign 1.0 alpha 0.0
    parallel:
        linear 0.6 alpha 1.0
        block:
            easeout 0.3 zoom 1.1
            easein 0.3 zoom 1.0

transform schweben:
    xalign 0.5 yalign 0.8
    ease 1.0 yalign 0.75
    pause 0.2
    ease 1.0 yalign 0.8
    repeat

label start:
    show lena at auftritt
    "Lena erscheint."
    show lena at schweben
    "Lena schwebt."
    return
```

### Typische Fehler und Hinweise

- `Invalid float for ATL property 'xpos': 100 - 50`: Rechnungen gehen in ATL nicht. Der Fehler kommt erst beim `show`.
- Paare wie `(0.5, 1.0)` brauchen ihre Klammern.
- `ATL '<befehl>' requires ':' followed by indented steps`: Nach `parallel`, `block`, `contains` und `choice` fehlen Doppelpunkt oder Block.
- `ATL 'on <event>:' requires event name and indented block`: Name oder Block fehlt.
- `ATL 'warp' requires warper expression and duration`: Kurve oder Dauer fehlt.
- `ATL '<kurve>' requires a duration in seconds`: Die Dauer fehlt.
- `Unexpected ':' in ATL property line`: Eine Zeile mit Eigenschaften darf nicht mit einem Doppelpunkt enden.
- Meide `on`. Seine Schritte laufen nicht ab, aber Eigenschaften darin können die Ausgangslage verändern.

### Siehe auch

- [`show`](buehne-2d.md#show)
- [Bewegung und Physik](bewegung-und-physik.md)

## `screen`

**Kategorie:** Deklaration | **Kontext:** linker Rand der Datei | **Visual-Graph-Support:** Nein (bleibt im Vorspann erhalten) | **AST-Knoten:** `ScreenDef`, `ScreenItem`

### Kurzbeschreibung

Beschreibt eine eigene Oberfläche, etwa eine Anzeige oder ein Menü. Dieser Eintrag behandelt nur den Rahmen. Alle Bausteine darin stehen unter [UI-Elemente](../ui/elements.md).

### Syntax

```text
screen <name>:
    modal <true|false>
    zorder <zahl>
    <widgets>

screen <name>(<parameter>, <parameter>):
    <widgets>
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<name>` | Positional | Bezeichner | ja | keiner | Name für Aktionen wie `show_screen:<name>`. |
| `<parameter>` | Positional | Bezeichner | nein | keiner | Namen, die der Screen nutzen kann. |
| `modal` | Attr | `true`, `false` | nein | `false` | Sperrt Eingaben für alles darunter. |
| `zorder` | Attr | ganze Zahl | nein | `0` | Höhere Screens liegen weiter vorn. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Screens werden beim Laden gebaut und bleiben zunächst verborgen.
- **Nebeneffekte / Ausgelöste Events:** Keine durch die Deklaration.
- **Persistenz im Savegame:** Keine.

Es gibt keine Anweisung im Label, die einen Screen zeigt. Sichtbar wird er so:

- durch eine Aktion in einem anderen Screen, etwa `action "show_screen:inventar"`,
- durch einen Textlink `{a=screen:inventar}` im ADV-Modus,
- durch [`overlay_screen`](#config) in `config`,
- aus Java,
- durch einen besonderen Namen aus der nächsten Tabelle.

| Name | Bedeutung |
| :--- | :--- |
| `template_main_menu` | Hauptmenü, wenn `project.vjava.json` keinen anderen Namen in `customMainMenuScreenName` nennt. |
| `main_menu` | Hauptmenü, wenn es `template_main_menu` nicht gibt. |
| `persistent_hud` | Wird von Anfang an gezeigt. |
| `template_save_screen` | Speicherfenster. Die Engine ergänzt vier Knöpfe für Spielstände. |
| `template_load_screen` | Ladefenster. Die Engine ergänzt vier Knöpfe für Spielstände. |

### Minimalbeispiel

```vjava
default gold = 5

config:
    overlay_screen = "anzeige"

screen anzeige:
    zorder 50
    frame xpos 40 ypos 40:
        text "Gold: [gold]" size 28

label start:
    "Oben links steht dein Gold."
    $ gold += 10
    "Jetzt ist es mehr."
    return
```

### Typische Fehler und Hinweise

- `Expected screen name after 'screen'`: Der Name fehlt.
- `Invalid boolean for modal`: Nur `true` und `false` sind erlaubt.
- `Invalid integer for zorder`: Es muss eine ganze Zahl sein.
- `@media` und `@container` gehen nur in einem Widget, nicht direkt im Screen.

### Siehe auch

- [UI-Elemente](../ui/elements.md)
- [Aussehen und CSS](../ui/styling-and-css-support.md)
- [Eingabe und Fokus](../ui/input-and-focus.md)

## `translate`

**Kategorie:** Deklaration | **Kontext:** linker Rand der Datei | **Visual-Graph-Support:** Nein (bleibt im Vorspann erhalten) | **AST-Knoten:** `TranslateBlock`, `TranslateEntry`

### Kurzbeschreibung

Enthält Übersetzungen für eine Sprache. Ein Block übersetzt eine Dialogzeile oder viele einzelne Texte.

### Syntax

```text
translate <sprache> <id>:
    # <sprecher> "<original>"
    <sprecher> "<übersetzung>"

translate <sprache> <id>:
    # "<original>"
    "<übersetzung>"

translate <sprache> strings:
    old "<original>"
    new "<übersetzung>"
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<sprache>` | Positional | Sprachname, etwa `en` | ja | keiner | Groß- und Kleinschreibung ist egal. |
| `<id>` | Positional | `<label>_<zeilennummer>`, Zeilen-ID oder `strings` | ja | keiner | Sagt, welche Dialogzeile gemeint ist. `strings` steht für reine Textpaare. |
| `old` | Attr | Zeichenkette | nein | keiner | Originaltext eines Paares. |
| `new` | Attr | Zeichenkette | nach `old` | keiner | Übersetzung zum `old` davor. |

Der Kommentar mit dem Original ist wichtig: Der Parser liest ihn mit und findet die Zeile dann auch über ihren Text.

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Die Engine sucht die Übersetzung, wenn eine Zeile erscheint. Zuerst gilt `<label>_<zeilennummer>`, dann die Zeilen-ID `<datei>:<zeile>:<prüfwert>`, dann der Originaltext. Fragen und Optionen in Menüs sowie `input`-Fragen werden über den Originaltext gefunden. Platzhalter wie `[name]` werden erst nach der Übersetzung ersetzt.
- **Nebeneffekte / Ausgelöste Events:** Keine.
- **Persistenz im Savegame:** Keine. Die gewählte Sprache steht in den Einstellungen des Spielers, die Ausgangssprache als `defaultLanguage` in `project.vjava.json`.

### Minimalbeispiel

```vjava
define lena = Character("Lena")
default name = "Alex"

label start:
    lena "Guten Morgen, [name]!"
    menu:
        "Weiter" -> ende

label ende:
    return

translate en start_5:
    # lena "Guten Morgen, [name]!"
    lena "Good morning, [name]!"

translate en strings:
    old "Weiter"
    new "Continue"
```

### Typische Fehler und Hinweise

- Eine leere Übersetzung zählt nicht. Dann erscheint das Original.
- Fügst du Zeilen ein, ändern sich Zeilennummern. Mit dem Kommentar davor findet die Engine die Zeile trotzdem über den Text.
- Auch [`macro`](#macro) verschiebt die Zeilennummern der Zeilen darunter.
- Der Kopf braucht genau zwei Wörter nach `translate`.

### Siehe auch

- [Dialogzeile](dialog-und-text.md#say)
- [Konfiguration und Dateiformate](../config-and-file-formats.md)

## `label`

**Kategorie:** Deklaration | **Kontext:** linker Rand der Datei | **Visual-Graph-Support:** Ja (jedes Label ist ein Knoten) | **AST-Knoten:** `LabelNode`

### Kurzbeschreibung

Ein benannter Abschnitt der Geschichte. Du erreichst ihn mit [`jump`](kontrollfluss.md#jump), [`call`](kontrollfluss.md#call) oder über ein Menü.

### Syntax

```text
label <name>:
    <anweisungen>

label <bereich>.<name>:
    <anweisungen>

label <name>(<parameter>, <parameter>):
    <anweisungen>
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<name>` | Positional | Bezeichner, auch mit Punkten | ja | keiner | Name des Abschnitts. |
| `<bereich>` | Positional | Bezeichner | nein | keiner | Gruppiert Labels. Innerhalb von `kap.eins` findest du `kap.zwei` auch als `zwei` oder `.zwei`. |
| `<parameter>` | Positional | Bezeichner | nein | keiner | Wird gelesen, aber verworfen. Es entstehen keine Variablen. Werte kommen über `_call_args` an. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Läuft, wenn es angesprungen oder aufgerufen wird. Am Ende gilt dasselbe wie bei `return`: Es geht zurück zum `call`, oder das Spiel endet. **Es geht nicht im nächsten Label weiter.**
- **Nebeneffekte / Ausgelöste Events:** Keine.
- **Persistenz im Savegame:** Gespeichert wird, in welchem Label und an welcher Stelle das Spiel steht. Benennst du ein Label um, passen alte Spielstände nicht mehr dazu.

### Minimalbeispiel

```vjava
label start:
    "Der Weg teilt sich."
    call helfer.gruss("Alex")
    jump ende

label helfer.gruss:
    $ wer = _call_args[0]
    "Hallo, [wer]!"
    return

label ende:
    "Schluss."
    return
```

### Typische Fehler und Hinweise

- `Expected ':' at end of line: <zeile>`: Der Doppelpunkt fehlt.
- Ein Label darf leer sein.
- Schreibe an das Ende eines Labels immer `jump` oder `return`. Dann sieht man, wie es weitergeht.

### Siehe auch

- [`call`](kontrollfluss.md#call)
- [`return`](kontrollfluss.md#return)

## `config`

**Kategorie:** Deklaration | **Kontext:** linker Rand der Datei | **Visual-Graph-Support:** Nein (bleibt im Vorspann erhalten) | **AST-Knoten:** keiner, die Werte liegen in `ProjectAst` unter `configValues`

### Kurzbeschreibung

Setzt Einstellungen für das ganze Projekt. Der Block kann mehrmals vorkommen.

### Syntax

```text
config:
    <schlüssel> = <wert>
    <schlüssel> <wert>
```

### Argumente

Diese Schlüssel wertet die Engine aus:

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `theme` | Named | Name eines `theme`-Blocks | nein | `default` | Aktives Theme. Gibt es den Namen nicht, gilt das alphabetisch erste Theme. |
| `overlay_screen` | Named | Name eines `screen` | nein | keiner | Screen, der während des Spielens sichtbar bleibt. Im Hauptmenü und nach dem Ende ist er weg. |
| `world3d.camera` | Named | `first`, `third` | nein | `first` | Sicht aus den Augen oder von hinten. |
| `world3d.collision` | Named | `boxes`, `mesh` | nein | `boxes` | Zusammenstoß mit Quadern oder mit der genauen Form. |
| `world3d.physics` | Named | `on`, `off`, `true`, `false` | nein | `off` | Physik der 3D-Welt. |
| `world3d.flow` | Named | `exclusive`, `together` | nein | `exclusive` | Ob Gehen und Dialog getrennt sind oder zugleich laufen. |
| `world3d.touch` | Named | `stick`, `tap`, `both` | nein | `both` | Steuerung auf Touch-Geräten. |
| `world3d.speed` | Named | größer 0 bis 100 | nein | `3` | Gehtempo in Metern je Sekunde. |
| `world3d.distance` | Named | größer 0 bis 100 | nein | `3.5` | Abstand der Kamera hinter der Figur in Metern. |
| `world3d.mouselock` | Named | `on`, `off`, `true`, `false` | nein | `on` | Ob die Maus beim Umsehen gefangen wird. |
| `theme.<name>.<--token>` | Named | Zeichenkette | nein | keiner | Setzt ein Token. Kurzform dafür ist [`theme`](#theme). |
| `theme.<name>.extends` | Named | Name eines Themes | nein | keiner | Setzt das Eltern-Theme. |
| `startup.<schlüssel>` | Named | siehe [`startup`](#startup) | nein | siehe dort | Setzt eine Einstellung des Startbildschirms. |

Der Editor für Neun-Felder-Rahmen im Studio schreibt außerdem `nineslice.<name>` mit dem Wert `"links oben rechts unten"`. Das laufende Spiel wertet diesen Schlüssel nicht aus.

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Gilt, sobald das Projekt geladen ist. Kommt ein Schlüssel mehrfach vor, gewinnt die zuletzt gelesene Datei.
- **Nebeneffekte / Ausgelöste Events:** Keine.
- **Persistenz im Savegame:** Keine.

### Minimalbeispiel

```vjava
config:
    theme = "nacht"
    world3d.speed = 2.5
    world3d.mouselock = off

theme nacht:
    --flaeche = "#101020"

label start:
    "Alles eingestellt."
    return
```

### Typische Fehler und Hinweise

- `Expected '<key> = <value>' in config block`: Zum Schlüssel fehlt der Wert.
- `Unexpected header text after 'config:'`: Hinter `config` darf nichts stehen.
- `Unknown setting '<text>'`: Ein Schlüssel mit `world3d.` ist falsch geschrieben.
- Jeder andere Schlüssel wird gespeichert und hat keine Wirkung. Das gilt auch für `title` und `rollback_enabled`. Der Titel des Projekts steht in `project.vjava.json`.
- Werte sind feste Texte. Ausdrücke und Variablen gehen nicht.

### Siehe auch

- [3D-Bühne](buehne-3d.md)
- [Konfiguration und Dateiformate](../config-and-file-formats.md)

## `startup`

**Kategorie:** Deklaration | **Kontext:** linker Rand der Datei `main.vjava` | **Visual-Graph-Support:** Nein (bleibt im Vorspann erhalten) | **AST-Knoten:** keiner, die Werte liegen in `ProjectAst` unter `configValues`

### Kurzbeschreibung

Gestaltet den Startbildschirm, der beim Öffnen des Spiels erscheint.

### Syntax

```text
startup:
    <schlüssel> = <wert>
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `enabled` | Named | `true`, `on`, `yes`, `false`, `off`, `no` | nein | `true` | Schaltet den Startbildschirm an oder aus. |
| `title` | Named | Zeichenkette | nein | Titel des Projekts, sonst `KAGAYAKI` | Große Zeile. |
| `subtitle` | Named | Zeichenkette | nein | leer | Kleine Zeile. |
| `logo` | Named | Bildpfad | nein | leer | Logo. |
| `background` | Named | `"#rrggbb"`, `"#rrggbbaa"` oder Bildpfad | nein | `#0d0e15` | Hintergrund. |
| `min_duration` | Named | 0 bis 30 Sekunden, auch mit `s` am Ende | nein | `1.5` | So lange bleibt das Bild mindestens stehen. |
| `progress_bar` | Named | `true`, `on`, `yes`, `false`, `off`, `no` | nein | `true` | Zeigt den Ladebalken. |
| `skip_key` | Named | `space`, `enter`, `escape`, `any`, `none` | nein | `space` | Taste zum Überspringen. |
| `reduced_motion` | Named | `auto`, `on`, `true`, `off`, `false` | nein | `auto` | Weniger Bewegung. `auto` richtet sich nach dem System. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Nur beim Öffnen des Programms. Die Engine liest dafür allein die Datei `main.vjava` im Projektordner. In anderen Dateien wirkt der Block nicht.
- **Nebeneffekte / Ausgelöste Events:** Keine.
- **Persistenz im Savegame:** Keine.

### Minimalbeispiel

```vjava
startup:
    title = "Der Hof"
    subtitle = "Eine kurze Geschichte"
    background = "#101020"
    min_duration = 2s
    skip_key = any

label start:
    "Es geht los."
    return
```

### Typische Fehler und Hinweise

- `Unknown startup key: startup.<name>`: Der Schlüssel ist falsch geschrieben.
- Eine Farbe ohne Anführungszeichen wird als Kommentar gelesen. Dann fehlt der Wert.

### Siehe auch

- [`config`](#config)

## `include`

**Kategorie:** Deklaration | **Kontext:** linker Rand der Datei | **Visual-Graph-Support:** Nein (bleibt im Vorspann erhalten) | **AST-Knoten:** keiner, die Pfade liegen in `ScriptFileAst` unter `includes`

### Kurzbeschreibung

Nennt eine andere Skriptdatei. Zur Laufzeit hat die Zeile keine Wirkung, weil ohnehin alle `.vjava`-Dateien des Projekts geladen werden.

### Syntax

```text
include "<pfad>"
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<pfad>` | Positional | Zeichenkette | ja | keiner | Pfad der Datei. `\` wird zu `/`. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Wird nur gelesen und gemerkt. Es ändert weder, was geladen wird, noch die Reihenfolge.
- **Nebeneffekte / Ausgelöste Events:** Keine.
- **Persistenz im Savegame:** Keine.

### Minimalbeispiel

<!-- verify: skip Zweite Datei fehlt im Prüfprojekt -->
```vjava
include "kapitel/eins.vjava"

label start:
    "Los geht es."
    return
```

### Typische Fehler und Hinweise

- `Expected script path after 'include'`: Der Pfad fehlt.
- Eine Datei außerhalb des Projektordners lädst du damit nicht.

### Siehe auch

- [Welche Dateien gelesen werden](#welche-dateien-gelesen-werden)

## `textstyle`

**Kategorie:** Deklaration | **Kontext:** linker Rand der Datei | **Visual-Graph-Support:** Nein (bleibt im Vorspann erhalten) | **AST-Knoten:** keiner, die Werte liegen in `ProjectAst` unter `configValues`

### Kurzbeschreibung

Gestaltet den Dialogtext: mehrere Schatten, Kontur, innerer Schein und Verlauf. Der Stil `dialogue` gilt für alle Dialogboxen und wird beim Neuladen der Skripte übernommen.

### Syntax

```text
textstyle <name>:
    shadow = "<dx> <dy> <farbe>; <dx> <dy> <farbe>"
    outline = "<pixel> <farbe>"
    glow = "<pixel> <farbe>"
    gradient = "<farbe links> <farbe rechts>"
```

Alle Zeilen sind freiwillig. Die Kontur geht bis 8 Pixel, der Schein bis 8.

## `theme`

**Kategorie:** Deklaration | **Kontext:** linker Rand der Datei | **Visual-Graph-Support:** Nein (bleibt im Vorspann erhalten) | **AST-Knoten:** keiner, die Werte liegen in `ProjectAst` unter `configValues`

### Kurzbeschreibung

Sammelt Farben und andere Werte für Screens unter Namen. Solche benannten Werte heißen Tokens. In Screens nutzt du sie mit `var(--name)`.

### Syntax

```text
theme <name>:
    --<token> = <wert>

theme <name> extends <eltern>:
    --<token> = <wert>
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<name>` | Positional | Bezeichner ohne Punkt | ja | keiner | Name des Themes. |
| `extends` | Named | Name eines Themes | nein | keiner | Übernimmt alle Tokens, die hier fehlen. |
| `--<token>` | Named | Zeichenkette | nein | keiner | Ein Wert. Der Name muss mit `--` beginnen. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Themes werden beim Laden gelesen. Aktiv ist das Theme aus `config: theme`, sonst `default`, sonst das alphabetisch erste.
- **Nebeneffekte / Ausgelöste Events:** Keine.
- **Persistenz im Savegame:** Keine.

### Minimalbeispiel

```vjava
theme default:
    --flaeche = "#20242c"
    --schrift = "#ffffff"

theme warm extends default:
    --flaeche = "#3a2418"

config:
    theme = "warm"

screen tafel:
    frame background "var(--flaeche)":
        text "Willkommen" color "var(--schrift)"

label start:
    "Das Theme ist geladen."
    return
```

### Typische Fehler und Hinweise

- `Theme tokens must start with '--': <zeile>`: Vor dem Namen fehlen die zwei Striche.
- `Expected 'theme <name> [extends <parent>]:', got: <zeile>`: Der Kopf ist falsch, oder der Name enthält einen Punkt.
- Farben brauchen Anführungszeichen.
- Ein unbekanntes Eltern-Theme gibt keinen Fehler. Es liefert nur keine Werte.

### Siehe auch

- [Tokens und Aussehen](../ui/styling-and-css-support.md)
- [Oberflächen und Themes bauen](../../how-to/build-ui-and-themes.md)

## `macro`

**Kategorie:** Deklaration | **Kontext:** linker Rand der Datei | **Visual-Graph-Support:** Nein (bleibt im Vorspann erhalten) | **AST-Knoten:** keiner, die Ersetzung geschieht vor dem Parsen

### Kurzbeschreibung

Eine Textvorlage für wiederkehrende Zeilen. Jeder Aufruf wird vor dem Lesen des Skripts durch den Text der Vorlage ersetzt.

### Syntax

```text
macro <name>(<parameter>, <parameter>):
    <zeilen>

<name>(<wert>, <wert>)
{{<name>(<wert>, <wert>)}}
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<name>` | Positional | Bezeichner | ja | keiner | Name der Vorlage. Die Klammern dahinter sind Pflicht, auch ohne Parameter. |
| `<parameter>` | Positional | Bezeichner | nein | keiner | Platzhalter. Wird als ganzes Wort oder als `{{<parameter>}}` ersetzt. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Nur beim Laden. Ein Makro gilt in seiner eigenen Datei, davor und danach.
- **Nebeneffekte / Ausgelöste Events:** Keine.
- **Persistenz im Savegame:** Keine.

### Minimalbeispiel

```vjava
define lena = Character("Lena")
define tom = Character("Tom")

macro gruss(wer, inhalt):
    wer inhalt
    wer "Schön, dich zu sehen."

label start:
    gruss(lena, "Hallo!")
    gruss(tom, "Guten Tag!")
    return
```

### Typische Fehler und Hinweise

- `Macro '<name>' expects 2 arguments, got 1`: Die Zahl der Werte passt nicht.
- `Macro expansion exceeded maximum depth (16) at '<text>'`: Makros rufen sich im Kreis auf.
- Parameter werden **auch in Texten** ersetzt. Ein Parameter `name` trifft jedes Wort `name` im Block.
- Der Aufruf steht allein in seiner Zeile.
- Die Zeilen des Makros verschwinden aus dem Text. Zeilennummern in Fehlern und Übersetzungen darunter verschieben sich.
- Rücke mit Leerzeichen ein. Tabulatoren zählen hier nicht als Einrückung.

### Siehe auch

- [`call`](kontrollfluss.md#call)
- [Kernsprache](kernsprache.md)

## `@Java import`

**Kategorie:** Deklaration | **Kontext:** Anfang der Datei | **Visual-Graph-Support:** Nein (bleibt im Vorspann erhalten) | **AST-Knoten:** keiner, die Namen gehören zur Datei

### Kurzbeschreibung

Macht Java-Klassen aus deinem Projekt im Skript bekannt. Danach kannst du ihre Methoden in Ausdrücken und als eigene Zeile aufrufen.

### Syntax

```text
@Java import {<Klasse>, <paket>.<Klasse>}
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<Klasse>` | Positional | Klassenname, auch mit Paket, durch Komma getrennt | ja | keiner | Klasse, die du nutzen willst. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Die Klassen werden beim Start aus den `.java`-Dateien des Projekts übersetzt. Der Import gilt nur in dieser Datei.
- **Nebeneffekte / Ausgelöste Events:** Keine durch den Import.
- **Persistenz im Savegame:** Keine durch den Import.

### Minimalbeispiel

<!-- verify: skip Java-Klasse fehlt im Prüfprojekt -->
```vjava
@Java import {Wuerfel, spiel.Laden}

label start:
    $ wurf = Wuerfel.wirf(6)
    "Du hast eine [wurf] gewürfelt."
    Laden.oeffnen()
    return
```

### Typische Fehler und Hinweise

- `'@Java import' must be at the start of the file`: Vor der Zeile dürfen nur Kommentare und weitere `@Java import`-Zeilen stehen.
- `Expected '@Java import {Name, paket.Name}'`: Die geschweiften Klammern fehlen.
- `Invalid class name in '@Java import'`: Ein Name ist kein gültiger Klassenname.
- Bibliotheken aus `lib/*.jar` gehen nur mit `"java": {"fullAccess": true}` in `project.vjava.json`.

### Siehe auch

- [Java einbetten](../../how-to/embed-java.md)
- [Klassenaufruf als Zeile](kontrollfluss.md#klassenaufruf)

## Java-Block am linken Rand

**Kategorie:** Deklaration | **Kontext:** linker Rand der Datei | **Visual-Graph-Support:** Nein (bleibt im Vorspann erhalten) | **AST-Knoten:** `JavaBlockNode`

### Kurzbeschreibung

Java-Code, der einmal je neuem Spiel läuft. Er eignet sich, um Werte vorzubereiten.

### Syntax

```text
@->{
    <java>
}<<

:: <beschreibung> @->{
    <java>
}<<

:: <beschreibung>
@->{
    <java>
}<<

@->{ <java> }<<
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<beschreibung>` | Positional | Text | nein | leer | Steht in Fehlermeldungen. |
| `<java>` | Positional | Java-Code | ja | keiner | Kennt die Namen `state`, `persistent`, `engine` und `scene`. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Nach allen `default`-Zeilen und vor dem Start-Label. Beim Laden eines Spielstands läuft er nicht erneut.
- **Nebeneffekte / Ausgelöste Events:** Was der Java-Code auslöst.
- **Persistenz im Savegame:** Was der Code mit `state.set(...)` setzt, wird gespeichert.

### Minimalbeispiel

```vjava
default gold = 5

:: Startbonus @->{
    state.set("gold", state.getInt("gold", 0) + 10);
}<<

label start:
    "Du startest mit [gold] Münzen."
    return
```

### Typische Fehler und Hinweise

- `Unterminated native Java block '@->{' (missing closing '}<<')`: Das Ende `}<<` fehlt.
- `Expected '@->{' after '::' Java block header`: Nach der Beschreibung kommt kein Block.
- `Unexpected content after '}<<': <zeile>`: Hinter `}<<` darf nichts mehr stehen.
- Ein `}<<` in einem Java-Text oder Java-Kommentar beendet den Block nicht.

### Siehe auch

- [Java-Block im Label](kontrollfluss.md#java-block)
- [Namen im eingebetteten Java](../api/embedded-java-scope.md)

## Doc-Kommentare

**Kategorie:** Kommentar | **Kontext:** direkt über einer Deklaration | **Visual-Graph-Support:** Nein (bleibt im Vorspann erhalten) | **AST-Knoten:** keiner

### Kurzbeschreibung

Kommentare mit drei Schrägstrichen beschreiben die Deklaration darunter. Der Editor zeigt sie beim Darüberfahren mit der Maus. Der Doku-Generator schreibt daraus HTML-Seiten.

### Syntax

```text
/// <text in Markdown>
/// @param <name> <text>
/// @returns <text>
/// [[<label>]]
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `@param` | Attr | Name und Text | nein | keiner | Beschreibt einen Parameter. Der Text darf in der nächsten Zeile weitergehen. |
| `@returns` | Attr | Text | nein | keiner | Beschreibt die Rückgabe. |
| `@return` | Attr | Text | nein | keiner | Alias für `@returns`. |
| `[[<label>]]` | Attr | Name einer Deklaration | nein | keiner | Verweis. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Das Spiel behandelt sie wie jeden anderen Kommentar.
- **Nebeneffekte / Ausgelöste Events:** Keine.
- **Persistenz im Savegame:** Keine.

### Minimalbeispiel

```vjava
/// Begrüßt eine Person.
/// @param name Name der Person, kommt über _call_args
/// @returns 1, wenn alles klappt. Siehe [[start]].
label gruss(name):
    return 1

label start:
    call gruss("Alex")
    return
```

### Typische Fehler und Hinweise

- Zwischen Kommentar und Deklaration darf keine Leerzeile stehen.

### Siehe auch

- [Werkzeuge einrichten](../../how-to/setup-tooling-and-linting.md)

## `@platform`

**Kategorie:** Vorverarbeitung | **Kontext:** nur über die Java-Schnittstelle des Parsers | **Visual-Graph-Support:** Nein | **AST-Knoten:** keiner

### Kurzbeschreibung

Markiert Zeilen für bestimmte Zielsysteme. **Beim normalen Laden eines Projekts wird diese Form nicht verarbeitet und führt zu einem Fehler.**

### Syntax

```text
@platform(<ziel>, <ziel>) {
    <zeilen>
}
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<ziel>` | Positional | `desktop`, `macos`, `linux`, `windows`, `web`, `mobile`, `android`, `ios` | ja | keiner | `desktop` umfasst `macos`, `linux` und `windows`. `mobile` umfasst `android` und `ios`. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt / Lebenszyklus:** Nur wenn Java-Code `VJavaParser.parse(pfad, quelltext, zielId)` aufruft. Dann entfernt der Parser Blöcke für andere Ziele. Weder Studio noch Spielstart noch die Ausgabe des Spiels tun das.
- **Nebeneffekte / Ausgelöste Events:** Keine.
- **Persistenz im Savegame:** Keine.

### Minimalbeispiel

Der Block ist nur mit Zielangabe gültig, siehe oben:

```text
@platform(desktop) {
default hinweis = "Drücke die Leertaste."
}
@platform(mobile) {
default hinweis = "Tippe auf den Bildschirm."
}

label start:
    "[hinweis]"
    return
```

### Typische Fehler und Hinweise

- Fehlen Klammern, Ziele oder `{`, meldet der Filter einen Fehler.

### Siehe auch

- [Grenzen der Plattformen](../../explanation/platform-constraints.md)
