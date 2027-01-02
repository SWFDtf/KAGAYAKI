# UI-Elemente

Diese Seite beschreibt alles, was du in einem `screen` in `.vjava` verwenden kannst: Elemente, Attribute, Actions und die Blöcke `startup` und `theme`. Farben, Größen und Bindungen erklärt [Styling und CSS-Unterstützung](styling-and-css-support.md). Tasten und Fokus erklärt [Eingabe und Fokus](input-and-focus.md).

## Grundregeln

- Ein Screen wird **einmal** aufgebaut: beim Start des Spiels und nach einem Live-Reload. Beim Öffnen wird er nicht neu aufgebaut.
- `[variable]` in Texten, `if`, `elif`, `else` und `VariableValue` werden nur bei diesem Aufbau gelesen. Laufende Werte brauchen eine [Bindung](styling-and-css-support.md#bindungen).
- Alle Zahlen sind logische Pixel. Die Standardfläche ist 1920 mal 1080 und wird auf das Fenster skaliert.
- Attribute stehen in derselben Zeile (`name wert` oder `name=wert`) oder als eigene Zeilen im eingerückten Block (`name wert`, `name=wert` oder `name: wert`).
- Ein Wort ohne Wert am Ende der Zeile bekommt den Wert `true`.
- Ein unbekanntes Element führt nicht zu einem Fehler. Es wird ein leerer Container.
- Unbekannte Attribute werden ohne Meldung ignoriert.
- Screens, Fokus, Bildlauf und offene Reiter stehen nicht im Spielstand. Variablen, die ein Widget schreibt, stehen darin.
- Der Visual-Graph des Studios zeigt keine Screens. Skripte mit Screens lassen sich dort nicht als Blöcke bearbeiten.

### Übersicht

| Gruppe | Elemente |
|---|---|
| Container | [`vbox`](#vbox), [`hbox`](#hbox), [`grid`](#grid), [`gridbox`](#gridbox), [`fixed`](#fixed), [`frame`](#frame), [`window`](#window), [`viewport`](#viewport), [`vpgrid`](#vpgrid), [`flexbox`](#flexbox), [`cssgrid`](#cssgrid), [`tabpanel`](#tabpanel), [`tab`](#tab), [`imagemap`](#imagemap), [`draggroup`](#draggroup) |
| Anzeige | [`text`](#text), [`label`](#label), [`bar`](#bar), [`vbar`](#vbar), [`hotbar`](#hotbar) |
| Eingabe | [`textbutton`](#textbutton), [`button`](#button), [`imagebutton`](#imagebutton), [`slider`](#slider), [`input`](#input), [`selectbox`](#selectbox), [`checkbox`](#checkbox), [`toggleswitch`](#toggleswitch), [`hotspot`](#hotspot), [`drag`](#drag) |
| Eigenes Zeichnen | [`custom`](#custom), [`draw`](#draw) |
| Verhalten und Steuerung | [`key`](#key), [`timer`](#timer), [`if`](#if), [`elif`](#elif), [`else`](#else) |
| Bewegung | [`transition`](styling-and-css-support.md#transition), [`keyframes`](styling-and-css-support.md#keyframes) |

## `screen`

**Kategorie:** Deklaration | **Kontext:** Oberste Ebene der Datei | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenDef`

### Kurzbeschreibung

Legt eine Oberfläche mit einem Namen an, zum Beispiel ein Menü oder eine Statusanzeige.

### Syntax

```text
screen <Name>[(<Parameter>)]:
    [modal true|false]
    [zorder <Ganzzahl>]
    <Elemente>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
|---|---|---|---|---|---|
| Name | Positional | Bezeichner | ja | keiner | Unter diesem Namen öffnest du den Screen. |
| Parameter | Positional | Liste in Klammern | nein | leer | Wird gelesen, aber nicht ausgewertet. Ein Parameter hat im Screen keinen Wert. |
| `modal` | Attr | `true` \| `false` | nein | `false` | `true` sperrt die Eingabe für alle Screens darunter. Andere Werte sind ein Parserfehler. |
| `zorder` | Attr | Ganzzahl | nein | `200` | Reihenfolge. Größere Werte liegen weiter oben. Der Wert `0` wird wie „nicht angegeben“ behandelt und ergibt 200. |

### Laufzeit-, Event- und Savegame-Verhalten

Es gibt keine Anweisung im Label, die einen Screen öffnet. Diese Wege gibt es:

| Weg | Wann sichtbar |
|---|---|
| Name `persistent_hud` | Vom Start der Engine an. |
| `config: overlay_screen = "<Name>"` | Solange gespielt wird, auch nach dem Laden. |
| Action `ShowMenu("<Name>")` oder `show_screen:<Name>` | Nach dem Auslösen, bis der Screen geschlossen wird. |
| Java: `ScreenManager.showScreen("<Name>")` | Nach dem Aufruf. |

Gebräuchliche Ebenen: Dialog und normale Screens 200, Schnellmenü 210, Auswahl 300, Menüs 400, kurze Meldungen 500. Offene Screens stehen nicht im Spielstand.

### Minimalbeispiel

```vjava
config:
    overlay_screen = "hud"

default gold = 5

screen hud():
    text bind("Gold: " + $gold) xpos 40 ypos 40

label start:
    "Oben links steht dein Gold."
    return
```

### Typische Fehler und Hinweise

- Ein modaler Screen ohne `zorder` liegt mit 200 unter Schnellmenü und Auswahl. Beide nehmen dann weiter Eingaben an. Setze `zorder 400` oder höher.
- `background` oder `tag` direkt im Screen haben keine Wirkung. Lege für eine Fläche einen `frame` an.
- `@media` und `@container` direkt im Screen sind ein Parserfehler. Sie gehören in ein Element.
- Ein `java:`-Block im Screen wird gelesen, aber nicht ausgeführt.
- Die Verschachtelung ist auf 64 Ebenen begrenzt.

### Siehe auch

- [Actions](#actions)
- [Eingebaute Screens](#eingebaute-screens)
- [UI und Themes bauen](../../how-to/build-ui-and-themes.md)

## Gemeinsame Attribute

Diese Attribute gelten für alle sichtbaren Elemente.

| Name | Typ/Wertebereich | Standardwert | Beschreibung |
|---|---|---|---|
| `id` | Text | keiner | Kennung. Dient auch als letzter Ersatzname für die Sprachausgabe. |
| `xsize` | Zahl oder [Größenausdruck](styling-and-css-support.md#größen-und-einheiten) | nach Inhalt | Breite. |
| `width` | wie `xsize` | nach Inhalt | Anderer Name für `xsize`. |
| `ysize` | Zahl oder Größenausdruck | nach Inhalt | Höhe. |
| `height` | wie `ysize` | nach Inhalt | Anderer Name für `ysize`. |
| `aspect-ratio` | `16/9`, `16:9` oder Dezimalzahl | keiner | Seitenverhältnis. |
| `aspect_ratio` | wie `aspect-ratio` | keiner | Anderer Name für `aspect-ratio`. |
| `xpos` | Zahl | `0` | Linke Kante. Nur direkt im Screen, in `fixed` und bei `drag`. |
| `ypos` | Zahl | `0` | Obere Kante. Gleiche Einschränkung. |
| `xalign` | Zahl `0.0` bis `1.0` | `0.0` | Waagerechte Lage im verfügbaren Platz. Nur direkt im Screen und in `fixed`. |
| `yalign` | Zahl `0.0` bis `1.0` | `0.0` | Senkrechte Lage. Gleiche Einschränkung. |
| `z-index` | Ganzzahl | `0` | Reihenfolge unter Geschwistern. |
| `z_index` | Ganzzahl | `0` | Anderer Name für `z-index`. |
| `padding` | eine Zahl, zwei Zahlen oder vier Zahlen | je Element | Innenabstand. Zwei Zahlen: waagerecht, senkrecht. Vier Zahlen: links, oben, rechts, unten. Drei Zahlen werden ignoriert. |
| `xpadding` | Zahl | je Element | Innenabstand links und rechts. |
| `ypadding` | Zahl | je Element | Innenabstand oben und unten. |
| `background` | Farbe mit `#` oder `var(--t)` | je Element | Hintergrundfarbe. Bildpfade werden ignoriert. |
| `border_color` | Hex-Farbe oder `var(--t)` | je Element | Rahmenfarbe. |
| `border_thickness` | Zahl | je Element | Rahmenbreite. |
| `corner_radius` | Zahl | je Element | Eckenradius. |
| `alpha` | Zahl `0.0` bis `1.0` | `1.0` | Deckkraft. |
| `sensitive` | `true` \| `false` oder `bind(<Ausdruck>)` | `true` | Ob das Element bedienbar ist. Geht `enabled` vor. |
| `enabled` | `true` \| `false` oder `bind(<Ausdruck>)` | `true` | Anderer Name für `sensitive`. |
| `visible` | `bind(<Ausdruck>)` oder `expr(<Ausdruck>)` | `true` | Sichtbarkeit. Unsichtbare Elemente brauchen keinen Platz. **`visible false` als fester Wert hat keine Wirkung.** |
| `tooltip` | Text | keiner | Hinweis nach 0,4 Sekunden unter dem Zeiger. Dient auch als Name für die Sprachausgabe. |
| `stagger` | Zeit in `ms` oder `s` | aus, sonst `35ms` | Blendet die Kinder nacheinander ein. Der Wert ist der Versatz. |
| `duration` | Zeit in `ms` oder `s` | `150ms` | Dauer der Einblendung je Kind bei `stagger`. |
| `cap` | Zeit in `ms` oder `s` | `280ms` | Obergrenze für den gesamten Versatz bei `stagger`. |
| `--<token>` | Text | keiner | Überschreibt einen Theme-Wert für dieses Element und seine Kinder. |

Dazu kommen die Blöcke `:hover:`, `:focus:`, `:focus-visible:`, `:checked:`, `:invalid:`, `@media`, `@container`, `transition` und `keyframes`. Sie stehen in [Styling und CSS-Unterstützung](styling-and-css-support.md).

## Actions

Eine Action ist ein Text, der beim Auslösen ausgeführt wird. Möglich ist genau eine Action je Attribut. Namen unterscheiden Groß- und Kleinschreibung.

| Action | Argument | Wirkung |
|---|---|---|
| `Start()` oder `start` | Keine Argumente. | Beginnt ein neues Spiel. |
| `Quit()` oder `quit` | Keine Argumente. | Beendet das Spiel. |
| `Jump("<label>")` | Name eines Labels | Schließt das Hauptmenü und springt zum Label. |
| `jump:<label>` | Name eines Labels | Springt zum Label. Das Hauptmenü bleibt offen. |
| `ShowMenu("<name>")` | Name eines Screens | Öffnet den Screen. `save_screen` und `load_screen` öffnen `save_load`, `preferences_screen` öffnet `preferences`. |
| `show_screen:<name>` | Name eines Screens | Öffnet den Screen. |
| `Hide("<name>")` | Name eines Screens | Schließt den Screen. |
| `hide_screen:<name>` | Name eines Screens | Schließt den Screen. |
| `Return()` | Keine Argumente. | Schließt den obersten modalen Screen, aber nicht `main_menu`. |
| `QuickSave()` | Keine Argumente. | Speichert in den Schnellspeicherplatz. |
| `QuickLoad()` | Keine Argumente. | Lädt den Schnellspeicherplatz, wenn es ihn gibt. |
| `SetTheme("<name>")` | Name eines Themes | Wechselt das Theme sofort. |
| `<methode>(<argumente>)` | Ausdrücke der Skriptsprache | Ruft eine Methode aus dem Java-Code des Projekts auf. Geht nur, wenn das Projekt Java-Code hat. |

Hinweise:

- Der Name in `Jump`, `ShowMenu`, `Hide` und `SetTheme` braucht doppelte Anführungszeichen. Schreibe `action "Jump(\"start\")"` oder `action 'Jump("start")'`.
- Eine unbekannte Action wird ohne Meldung ignoriert. Das gilt auch für `Refresh()` und für `hide_screen` ohne Namen.
- `ShowMenu("save_screen")` und `ShowMenu("load_screen")` öffnen denselben Screen und schalten nicht zwischen Speichern und Laden um.

## `vbox`

**Kategorie:** Container | **Kontext:** Screen | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Ordnet Kinder untereinander an.

### Syntax

```text
vbox [<Attribute>]:
    <Kinder>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
|---|---|---|---|---|---|
| `spacing` | Attr | Zahl oder `var(--t)` | nein | `0` | Abstand zwischen den Kindern in logischen Pixeln. |
| `fill_width` | Attr | `true` \| `false` | nein | `false` | `true` zieht alle Kinder auf die Breite der Box. |
| `xalign` | Attr | Zahl `0.0` bis `1.0` | nein | `0.0` | Lage der Box in einem `fixed`. Der Wert `0.5` zentriert zusätzlich die Kinder waagerecht. |

### Laufzeit-, Event- und Savegame-Verhalten

Das Layout wird bei jeder Aktualisierung neu berechnet. Der Zustand des Widgets steht nicht im Spielstand.

### Minimalbeispiel

```vjava
screen menue():
    vbox xpos 100 ypos 80 spacing 12:
        text "Erste Zeile"
        text "Zweite Zeile"

label start:
    "Der Screen ist geladen."
    return
```

### Typische Fehler und Hinweise

- `spacing 8px` ergibt 0. Schreibe `spacing 8` oder nutze `var(--t)`.
- `xpos` und `ypos` an Kindern einer `vbox` haben keine Wirkung. Sie gelten nur in `fixed` und direkt im Screen.

### Siehe auch

- [`hbox`](#hbox)
- [`flexbox`](#flexbox)
- [Gemeinsame Attribute](#gemeinsame-attribute)

## `hbox`

**Kategorie:** Container | **Kontext:** Screen | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Ordnet Kinder nebeneinander an.

### Syntax

```text
hbox [<Attribute>]:
    <Kinder>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
|---|---|---|---|---|---|
| `spacing` | Attr | Zahl oder `var(--t)` | nein | `0` | Abstand zwischen den Kindern in logischen Pixeln. |
| `yalign` | Attr | Zahl `0.0` bis `1.0` | nein | `0.0` | Lage der Box in einem `fixed`. Der Wert `0.5` zentriert zusätzlich die Kinder senkrecht. |

### Laufzeit-, Event- und Savegame-Verhalten

Das Layout wird bei jeder Aktualisierung neu berechnet. Der Zustand des Widgets steht nicht im Spielstand. Bei einer Sprache von rechts nach links wird die Reihenfolge gespiegelt.

### Minimalbeispiel

```vjava
screen leiste():
    hbox xpos 100 ypos 80 spacing 20:
        text "Links"
        text "Rechts"

label start:
    "Der Screen ist geladen."
    return
```

### Typische Fehler und Hinweise

- Es gibt keinen automatischen Umbruch. Dafür ist `flexbox wrap wrap` da.

### Siehe auch

- [`vbox`](#vbox)
- [`flexbox`](#flexbox)
- [Gemeinsame Attribute](#gemeinsame-attribute)

## `grid`

**Kategorie:** Container | **Kontext:** Screen | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Raster mit gleich großen Zellen.

### Syntax

```text
grid [<Spalten> <Zeilen>] [<Attribute>]:
    <Kinder>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
|---|---|---|---|---|---|
| `cols` | Positional oder Attr | Ganzzahl ab 1 | nein | `1` | Zahl der Spalten. |
| `rows` | Positional oder Attr | Ganzzahl ab 0 | nein | `0` | Zahl der Zeilen. `0` heißt: so viele wie nötig. |
| `spacing` | Attr | Zahl | nein | `0` | Abstand zwischen den Kindern in logischen Pixeln. |
| `xspacing` | Attr | Zahl | nein | Wert von `spacing` | Waagerechter Abstand. |
| `yspacing` | Attr | Zahl | nein | Wert von `spacing` | Senkrechter Abstand. |

### Laufzeit-, Event- und Savegame-Verhalten

Das Layout wird bei jeder Aktualisierung neu berechnet. Der Zustand des Widgets steht nicht im Spielstand.

### Minimalbeispiel

```vjava
screen inventar():
    grid 2 2 spacing 10 xpos 100 ypos 100:
        text "A"
        text "B"
        text "C"
        text "D"

label start:
    "Der Screen ist geladen."
    return
```

### Typische Fehler und Hinweise

- Für ungleiche Spalten nimm [`cssgrid`](#cssgrid).

### Siehe auch

- [`gridbox`](#gridbox)
- [`vpgrid`](#vpgrid)
- [Gemeinsame Attribute](#gemeinsame-attribute)

## `gridbox`

**Kategorie:** Container | **Kontext:** Screen | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Raster mit fester Spaltenzahl, das die ganze verfügbare Fläche füllt.

### Syntax

```text
gridbox [<Attribute>]:
    <Kinder>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
|---|---|---|---|---|---|
| `cols` | Attr | Ganzzahl ab 1 | nein | `3` | Zahl der Spalten. Kann in `@media` und `@container` geändert werden. |
| `spacing` | Attr | Zahl oder `var(--t)` | nein | `8` | Abstand zwischen den Kindern in logischen Pixeln. |
| `xspacing` | Attr | Zahl | nein | Wert von `spacing` | Waagerechter Abstand. |
| `yspacing` | Attr | Zahl | nein | Wert von `spacing` | Senkrechter Abstand. |

### Laufzeit-, Event- und Savegame-Verhalten

Das Layout wird bei jeder Aktualisierung neu berechnet. Der Zustand des Widgets steht nicht im Spielstand.

### Minimalbeispiel

```vjava
screen karten():
    gridbox cols 2 spacing 12 xsize 600 ysize 300 xpos 100 ypos 100:
        text "A"
        text "B"

label start:
    "Der Screen ist geladen."
    return
```

### Typische Fehler und Hinweise

- Ohne `xsize` und `ysize` nimmt die Box den gesamten Platz des Elternelements ein.

### Siehe auch

- [`grid`](#grid)
- [Styling und CSS-Unterstützung](styling-and-css-support.md)
- [Gemeinsame Attribute](#gemeinsame-attribute)

## `fixed`

**Kategorie:** Container | **Kontext:** Screen | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Freie Fläche. Kinder stehen an der Stelle, die du angibst. Der Screen selbst ist auch ein `fixed`.

### Syntax

```text
fixed [<Attribute>]:
    <Kinder mit xpos, ypos, xalign, yalign>
```

### Argumente

Keine Argumente.

### Laufzeit-, Event- und Savegame-Verhalten

Pro Achse gewinnt `xpos` vor `xalign` und `ypos` vor `yalign`. Die Ausrichtung rechnet `(innere Größe - Größe des Kindes) * Wert`. Das Layout wird bei jeder Aktualisierung neu berechnet. Der Zustand des Widgets steht nicht im Spielstand.

### Minimalbeispiel

```vjava
screen buehne():
    fixed xsize 800 ysize 400:
        text "Oben links" xpos 10 ypos 10
        text "Mitte" xalign 0.5 yalign 0.5

label start:
    "Der Screen ist geladen."
    return
```

### Typische Fehler und Hinweise

- Kinder ohne Lageangabe liegen alle oben links übereinander.
- Prozentwerte in `xpos` und `ypos` ergeben 0. Für relative Lagen nimm `xalign` und `yalign`.

### Siehe auch

- [Gemeinsame Attribute](#gemeinsame-attribute)

## `frame`

**Kategorie:** Container | **Kontext:** Screen | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Kasten mit Hintergrund und Rahmen.

### Syntax

```text
frame [<Attribute>]:
    <Kind>
```

### Argumente

Keine Argumente.

### Laufzeit-, Event- und Savegame-Verhalten

Standard: Hintergrund `#161822`, Rahmen `#2e334a`, Rahmenbreite `1`, Eckenradius `8`. Jedes Kind füllt die ganze Innenfläche. Das Layout wird bei jeder Aktualisierung neu berechnet. Der Zustand des Widgets steht nicht im Spielstand.

### Minimalbeispiel

```vjava
screen kasten():
    frame xpos 100 ypos 100 xsize 400 ysize 160 padding 16:
        vbox spacing 8:
            text "Titel"
            text "Inhalt"

label start:
    "Der Screen ist geladen."
    return
```

### Typische Fehler und Hinweise

- Mehrere direkte Kinder liegen übereinander. Lege eine `vbox` oder `hbox` in den Rahmen.

### Siehe auch

- [`window`](#window)
- [Gemeinsame Attribute](#gemeinsame-attribute)

## `window`

**Kategorie:** Container | **Kontext:** Screen | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Kasten mit Titelleiste.

### Syntax

```text
window ["<Titel>"] [<Attribute>]:
    <Kind>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
|---|---|---|---|---|---|
| `title` | Positional oder Attr | Text, `[variable]` wird einmal eingesetzt | nein | leer | Text der Titelleiste. |

### Laufzeit-, Event- und Savegame-Verhalten

Die Titelleiste ist 40 Pixel hoch, der Titel hat Schriftgröße 20. Die Innenbreite ist mindestens 180 Pixel, der Eckenradius 10. Kinder füllen den Körper unter der Leiste. Das Layout wird bei jeder Aktualisierung neu berechnet. Der Zustand des Widgets steht nicht im Spielstand.

### Minimalbeispiel

```vjava
screen fenster():
    window "Notizen" xpos 200 ypos 120 xsize 500 ysize 300 padding 12:
        text "Noch keine Einträge."

label start:
    "Der Screen ist geladen."
    return
```

### Typische Fehler und Hinweise

- Das Fenster lässt sich nicht verschieben und hat keinen Schließen-Knopf.
- Mehrere direkte Kinder liegen übereinander.

### Siehe auch

- [`frame`](#frame)
- [Gemeinsame Attribute](#gemeinsame-attribute)

## `viewport`

**Kategorie:** Container | **Kontext:** Screen | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Ausschnitt mit Bildlauf für hohen Inhalt.

### Syntax

```text
viewport [<Attribute>]:
    <Kinder>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
|---|---|---|---|---|---|
| `scrollbars` | Attr | `none` und `false` blenden aus, jeder andere Wert zeigt | nein | sichtbar | Laufleiste am rechten Rand, 8 Pixel breit. |
| `yinitial` | Attr | Zahl | nein | `0` | Gelesen, aber ohne Wirkung: Der Wert wird vor dem ersten Layout auf 0 begrenzt. |

### Laufzeit-, Event- und Savegame-Verhalten

Kinder werden untereinander gestapelt und am Rand abgeschnitten. Bildlauf: Mausrad (48 Pixel je Schritt), Ziehen des Inhalts mit Nachlauf, Laufleiste, rechter Stick am Gamepad. Die Lage steht nicht im Spielstand.

### Minimalbeispiel

```vjava
screen liste():
    viewport xpos 100 ypos 100 xsize 400 ysize 120:
        vbox spacing 8:
            text "Zeile 1"
            text "Zeile 2"
            text "Zeile 3"
            text "Zeile 4"
            text "Zeile 5"

label start:
    "Der Screen ist geladen."
    return
```

### Typische Fehler und Hinweise

- Ohne `ysize` ist der Ausschnitt so hoch wie der verfügbare Platz und rollt dann oft gar nicht.
- Waagerechter Bildlauf ist nicht vorgesehen.

### Siehe auch

- [`vpgrid`](#vpgrid)
- [Eingabe und Fokus](input-and-focus.md)
- [Gemeinsame Attribute](#gemeinsame-attribute)

## `vpgrid`

**Kategorie:** Container | **Kontext:** Screen | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Rollbares Raster mit festen Zellen. Nur sichtbare Zeilen werden bearbeitet.

### Syntax

```text
vpgrid [<Attribute>]:
    <Kinder>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
|---|---|---|---|---|---|
| `cols` | Attr | Ganzzahl ab 1 | nein | `2` | Zahl der Spalten. |
| `cell_width` | Attr | Zahl | nein | `240` | Breite einer Zelle. |
| `xsize` | Attr | Zahl | nein | `240` | Zellbreite, wenn `cell_width` fehlt. Setzt zugleich die Breite des ganzen Widgets. |
| `cell_height` | Attr | Zahl | nein | `160` | Höhe einer Zelle. |
| `ysize` | Attr | Zahl | nein | `160` | Zellhöhe, wenn `cell_height` fehlt. Setzt zugleich die Höhe des ganzen Widgets. |
| `spacing` | Attr | Zahl | nein | `0` | Abstand zwischen den Kindern in logischen Pixeln. |
| `xspacing` | Attr | Zahl | nein | Wert von `spacing` | Waagerechter Abstand. |
| `yspacing` | Attr | Zahl | nein | Wert von `spacing` | Senkrechter Abstand. |

### Laufzeit-, Event- und Savegame-Verhalten

Das Mausrad rollt 64 Pixel je Schritt. Die Lage steht nicht im Spielstand.

### Minimalbeispiel

```vjava
screen bilder():
    vpgrid cols 2 cell_width 200 cell_height 60 spacing 8 xsize 420 ysize 200 xpos 100 ypos 100:
        text "1"
        text "2"
        text "3"
        text "4"

label start:
    "Der Screen ist geladen."
    return
```

### Typische Fehler und Hinweise

- Gib `cell_width` und `cell_height` immer an, wenn du auch `xsize` und `ysize` setzt.

### Siehe auch

- [`viewport`](#viewport)
- [`grid`](#grid)
- [Gemeinsame Attribute](#gemeinsame-attribute)

## `flexbox`

**Kategorie:** Container | **Kontext:** Screen | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Verteilt Kinder nach dem Flexbox-Modell aus CSS auf einer Achse, auf Wunsch mit Umbruch.

### Syntax

```text
flexbox [<Attribute>]:
    <Kinder mit flex, flex_grow, flex_shrink, flex_basis, align_self>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
|---|---|---|---|---|---|
| `direction` | Attr | `row` \| `row-reverse` \| `column` \| `column-reverse` | nein | `row` | Hauptachse und Richtung. |
| `wrap` | Attr | `nowrap` \| `wrap` \| `wrap-reverse` | nein | `nowrap` | Umbruch in weitere Zeilen. |
| `justify` | Attr | `flex-start` \| `start` \| `flex-end` \| `end` \| `center` \| `space-between` \| `space-around` \| `space-evenly` | nein | `flex-start` | Verteilung auf der Hauptachse. |
| `align_items` | Attr | `auto` \| `normal` \| `stretch` \| `flex-start` \| `start` \| `flex-end` \| `end` \| `center` | nein | `stretch` | Ausrichtung quer zur Hauptachse. `auto` und `normal` bedeuten `stretch`. |
| `align_content` | Attr | `auto` \| `normal` \| `stretch` \| `flex-start` \| `start` \| `flex-end` \| `end` \| `center` \| `space-between` \| `space-around` \| `space-evenly` | nein | `stretch` | Verteilung mehrerer Zeilen. |
| `gap` | Attr | Zahl | nein | `0` | Abstand in beide Richtungen. |
| `row_gap` | Attr | Zahl | nein | Wert von `gap` | Abstand zwischen Zeilen. |
| `column_gap` | Attr | Zahl | nein | Wert von `gap` | Abstand zwischen Spalten. |
| `flex` | Attr am Kind | `"<grow> <shrink> <basis>"` | nein | nicht gesetzt | Kurzform für die drei folgenden Werte. |
| `flex_grow` | Attr am Kind | Zahl ab 0 | nein | `0` | Anteil am freien Platz. |
| `flex_shrink` | Attr am Kind | Zahl ab 0 | nein | `1` | Anteil beim Schrumpfen. |
| `flex_basis` | Attr am Kind | `auto`, Zahl oder Zahl mit `px` | nein | `auto` | Ausgangsgröße auf der Hauptachse. |
| `align_self` | Attr am Kind | Werte wie `align_items` | nein | `auto` | Ausrichtung nur für dieses Kind. |

### Laufzeit-, Event- und Savegame-Verhalten

Unterstrich und Bindestrich sind in den Werten austauschbar. Das Layout wird bei jeder Aktualisierung neu berechnet. Der Zustand des Widgets steht nicht im Spielstand.

### Minimalbeispiel

```vjava
screen leiste():
    flexbox xsize 900 ysize 80 gap 12 align_items center:
        text "Links"
        frame flex 1 ysize 20
        text "Rechts"

label start:
    "Der Screen ist geladen."
    return
```

### Typische Fehler und Hinweise

- Ein unbekannter Wert, etwa `direction foo`, bricht den Aufbau des Screens mit einer Ausnahme ab.
- In einem anderen Container braucht `flexbox` einen Doppelpunkt am Zeilenende. Sonst liest der Parser die Zeile als Attribut des Containers.
- Nicht vorhanden: `order`, Grundlinien-Ausrichtung und automatische Außenabstände.

### Siehe auch

- [`cssgrid`](#cssgrid)
- [Styling und CSS-Unterstützung](styling-and-css-support.md)
- [Gemeinsame Attribute](#gemeinsame-attribute)

## `cssgrid`

**Kategorie:** Container | **Kontext:** Screen | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Raster nach dem Grid-Modell aus CSS mit Spuren, Flächen und Spannen.

### Syntax

```text
cssgrid [<Attribute>]:
    <Kinder mit grid_area, grid_column, grid_row>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
|---|---|---|---|---|---|
| `columns` | Attr | Liste aus Zahl, `px`, `%`, `fr`, `auto`, `min-content`, `max-content`, `minmax(a, b)`, `repeat(n, <Liste>)`, `repeat(auto-fill, <Liste>)`, `repeat(auto-fit, <Liste>)` | nein | keine | Spaltenspuren. `min-content` und `max-content` wirken wie `auto`, `auto-fit` wie `auto-fill`. |
| `rows` | Attr | wie `columns` | nein | keine | Zeilenspuren. |
| `areas` | Attr | Zeilen in Anführungszeichen oder durch `\|` getrennt | nein | keine | Benannte Flächen. Jede Fläche muss ein Rechteck sein. |
| `auto_columns` | Attr | eine Spur | nein | `auto` | Größe zusätzlich nötiger Spalten. |
| `auto_rows` | Attr | eine Spur | nein | `auto` | Größe zusätzlich nötiger Zeilen. |
| `gap` | Attr | Zahl | nein | `0` | Abstand in beide Richtungen. |
| `row_gap` | Attr | Zahl | nein | Wert von `gap` | Abstand zwischen Zeilen. |
| `column_gap` | Attr | Zahl | nein | Wert von `gap` | Abstand zwischen Spalten. |
| `grid_area` | Attr am Kind | Name aus `areas` | nein | automatisch | Setzt das Kind in eine Fläche. |
| `grid_column` | Attr am Kind | `"2"`, `"1 / 3"`, `"1 / span 2"`, `"span 2"` | nein | automatisch | Spalte oder Spanne, gezählt ab 1. |
| `grid_row` | Attr am Kind | wie `grid_column` | nein | automatisch | Zeile oder Spanne, gezählt ab 1. |

### Laufzeit-, Event- und Savegame-Verhalten

Kinder ohne Platzangabe füllen das Raster zeilenweise. Jedes Kind wird auf seine Zelle gestreckt. Das Layout wird bei jeder Aktualisierung neu berechnet. Der Zustand des Widgets steht nicht im Spielstand.

### Minimalbeispiel

```vjava
screen aufbau():
    cssgrid columns "200px 1fr" rows "60px 1fr" areas "'kopf kopf' 'menu inhalt'" gap 10 xsize 900 ysize 500:
        frame grid_area kopf
        frame grid_area menu
        frame grid_area inhalt

label start:
    "Der Screen ist geladen."
    return
```

### Typische Fehler und Hinweise

- Eine unbekannte oder nicht rechteckige Fläche löst eine Ausnahme aus.
- Pro Liste ist nur ein `repeat(auto-fill, <Liste>)` erlaubt.
- In einem anderen Container braucht `cssgrid` einen Doppelpunkt am Zeilenende.

### Siehe auch

- [`flexbox`](#flexbox)
- [Styling und CSS-Unterstützung](styling-and-css-support.md)
- [Gemeinsame Attribute](#gemeinsame-attribute)

## `text`

**Kategorie:** Anzeige | **Kontext:** Screen | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Zeigt Text. Text-Tags wie `{b}` und Tasten-Tags wie `{action:Advance}` werden ausgewertet.

### Syntax

```text
text "<Text>" [<Attribute>]
text bind(<Ausdruck>) [<Attribute>]
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
|---|---|---|---|---|---|
| `text` | Positional oder Attr | Text; `[variable]` und `[engine.name]` werden einmal eingesetzt; `bind(<Ausdruck>)` bleibt aktuell | nein | leer | Inhalt. |
| `size` | Attr | Zahl oder `var(--t)` | nein | `24` | Schriftgröße in logischen Pixeln. |
| `color` | Attr | Hex-Farbe oder `var(--t)` | nein | `#f0f6fc` | Textfarbe. |
| `drop_shadow` | Attr | `true` \| `false` | nein | `false` | Schatten, um 2 Pixel nach rechts und unten versetzt, Farbe `#000000b3`. |
| `cps` | Attr | Zahl ab 0 | nein | `0` | Zeichen je Sekunde. `0` zeigt alles sofort. |
| `fade_overflow` | Attr | `true` \| `false` | nein | `false` | Einzeilig; Überlänge blendet am Leseende aus. |
| `path` | Attr | vier Punkte `x,y`, durch Leerzeichen getrennt | nein | keiner | Setzt den Text entlang einer Bézier-Kurve, relativ zur linken oberen Ecke. |

### Laufzeit-, Event- und Savegame-Verhalten

`[variable]` wird nur beim Aufbau des Screens eingesetzt. Für laufende Werte brauchst du `bind`. Der Zeilenabstand ist das 1,15-Fache der Schriftgröße. Der Zustand des Widgets steht nicht im Spielstand.

### Minimalbeispiel

```vjava
default gold = 10

screen hud():
    text "Willkommen" size 32 color "#58a6ff" xpos 40 ypos 40
    text bind("Gold: " + $gold) xpos 40 ypos 100

label start:
    "Der Screen ist geladen."
    return
```

### Typische Fehler und Hinweise

- `text "Gold: [gold]"` zeigt immer den Stand beim Laden.
- Eine Zeile `text: "Wert"` ohne `bind` erzeugt keinen Text, sondern einen leeren Container.
- Kinder eines Textes werden nicht angezeigt.

### Siehe auch

- [Bindungen](styling-and-css-support.md#bindungen)
- [Gemeinsame Attribute](#gemeinsame-attribute)

## `label`

**Kategorie:** Anzeige | **Kontext:** Screen | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Anderer Name für [`text`](#text) mit demselben Verhalten.

### Syntax

```text
label "<Text>" [<Attribute>]
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
|---|---|---|---|---|---|
| `text` | Positional oder Attr | Text; `[variable]` und `[engine.name]` werden einmal eingesetzt; `bind(<Ausdruck>)` bleibt aktuell | nein | leer | Inhalt. |
| `size` | Attr | Zahl oder `var(--t)` | nein | `24` | Schriftgröße in logischen Pixeln. |
| `color` | Attr | Hex-Farbe oder `var(--t)` | nein | `#f0f6fc` | Textfarbe. |
| `drop_shadow` | Attr | `true` \| `false` | nein | `false` | Schatten, um 2 Pixel nach rechts und unten versetzt, Farbe `#000000b3`. |
| `cps` | Attr | Zahl ab 0 | nein | `0` | Zeichen je Sekunde. `0` zeigt alles sofort. |
| `fade_overflow` | Attr | `true` \| `false` | nein | `false` | Einzeilig; Überlänge blendet am Leseende aus. |
| `path` | Attr | vier Punkte `x,y`, durch Leerzeichen getrennt | nein | keiner | Setzt den Text entlang einer Bézier-Kurve, relativ zur linken oberen Ecke. |

### Laufzeit-, Event- und Savegame-Verhalten

Wie bei [`text`](#text). In einem Screen ist `label` ein Widget und kein Sprungziel.

### Minimalbeispiel

```vjava
screen info():
    label "Hinweis" size 20 xpos 40 ypos 40

label start:
    "Der Screen ist geladen."
    return
```

### Typische Fehler und Hinweise

- Sprungziele heißen auch `label`, stehen aber auf oberster Ebene der Datei.

### Siehe auch

- [`text`](#text)
- [Kontrollfluss](../statements/kontrollfluss.md)

## `textbutton`

**Kategorie:** Eingabe | **Kontext:** Screen | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Knopf mit Text.

### Syntax

```text
textbutton "<Text>" action "<Action>" [<Attribute>]
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
|---|---|---|---|---|---|
| `text` | Positional oder Attr | Text; `[variable]` einmalig, `bind(<Ausdruck>)` laufend | nein | leer | Beschriftung. |
| `action` | Attr | [Action](#actions) | nein | keine | Wird beim Auslösen ausgeführt. |
| `submit` | Attr | `true` \| `false` | nein | `false` | `true` führt `action` nur aus, wenn alle [validierten Textfelder](#formulare-prüfen) des Screens gültig sind. Ausstehende `debounce`- und `throttle`-Werte werden vorher geschrieben. |
| `selected` | Attr | `true` \| `false` | nein | `false` | Zeigt den Knopf als ausgewählt. Der Wert ist fest. |
| `size` | Attr | Zahl oder `var(--t)` | nein | `22` | Schriftgröße. |

### Laufzeit-, Event- und Savegame-Verhalten

Löst beim Loslassen der linken Maustaste über dem Knopf aus, mit Fokus auch bei Enter oder Leertaste. Mindesthöhe 40, Innenabstand 16 waagerecht und 10 senkrecht, Eckenradius 6, Rahmenbreite 1. Der Zustand des Widgets steht nicht im Spielstand.

### Minimalbeispiel

```vjava
screen menue():
    textbutton "Los" action "Jump(\"start\")" xpos 100 ypos 100

label start:
    "Der Screen ist geladen."
    return
```

### Typische Fehler und Hinweise

- `color` direkt am Knopf wirkt nicht. Setze die Schriftfarbe in einem Zustandsblock wie `:hover:`.
- Anführungszeichen in `action` schreibst du als `\"`, oder du setzt die ganze Action in einfache Anführungszeichen.

### Siehe auch

- [Actions](#actions)
- [`imagebutton`](#imagebutton)
- [Gemeinsame Attribute](#gemeinsame-attribute)

## `button`

**Kategorie:** Eingabe | **Kontext:** Screen | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Anderer Name für [`textbutton`](#textbutton) mit demselben Verhalten.

### Syntax

```text
button "<Text>" action "<Action>" [<Attribute>]
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
|---|---|---|---|---|---|
| `text` | Positional oder Attr | Text; `[variable]` einmalig, `bind(<Ausdruck>)` laufend | nein | leer | Beschriftung. |
| `action` | Attr | [Action](#actions) | nein | keine | Wird beim Auslösen ausgeführt. |
| `submit` | Attr | `true` \| `false` | nein | `false` | `true` führt `action` nur aus, wenn alle [validierten Textfelder](#formulare-prüfen) des Screens gültig sind. Ausstehende `debounce`- und `throttle`-Werte werden vorher geschrieben. |
| `selected` | Attr | `true` \| `false` | nein | `false` | Zeigt den Knopf als ausgewählt. Der Wert ist fest. |
| `size` | Attr | Zahl oder `var(--t)` | nein | `22` | Schriftgröße. |

### Laufzeit-, Event- und Savegame-Verhalten

Wie bei [`textbutton`](#textbutton).

### Minimalbeispiel

```vjava
screen menue():
    button "Speichern" action "QuickSave()" xpos 100 ypos 100

label start:
    "Der Screen ist geladen."
    return
```

### Typische Fehler und Hinweise

- `button` ist kein Container. Beschriftung gehört in den Text.

### Siehe auch

- [`textbutton`](#textbutton)

## `imagebutton`

**Kategorie:** Eingabe | **Kontext:** Screen | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Knopf aus Bildern.

### Syntax

```text
imagebutton idle "<Bild>" [hover "<Bild>"] action "<Action>" [<Attribute>]
imagebutton auto "<Bild mit %s>" action "<Action>"
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
|---|---|---|---|---|---|
| `auto` | Attr | Bildpfad mit `%s` | nein | keiner | Setzt `%s` nacheinander auf `idle`, `hover` und `insensitive`. Einzelangaben gehen vor. |
| `idle` | Attr | Bildpfad | ja, wenn `auto` fehlt | keiner | Bild im Ruhezustand. |
| `hover` | Attr | Bildpfad | nein | `idle` | Bild unter dem Zeiger, mit Fokus oder gedrückt. |
| `disabled` | Attr | Bildpfad | nein | `insensitive` | Bild im gesperrten Zustand. |
| `insensitive` | Attr | Bildpfad | nein | `idle`, halb durchsichtig | Anderer Name für `disabled`. |
| `action` | Attr | [Action](#actions) | nein | keine | Wird beim Auslösen ausgeführt. |
| `mirrorOnRtl` | Attr | `true` \| `false` | nein | `false` | Spiegelt das Bild im Rechts-nach-links-Layout. |

### Laufzeit-, Event- und Savegame-Verhalten

Standardgröße 200 mal 64. Auslösen wie bei [`textbutton`](#textbutton). Der Zustand des Widgets steht nicht im Spielstand.

### Minimalbeispiel

<!-- verify: skip Das Beispiel braucht Bilddateien des Projekts. -->
```vjava
screen menue():
    imagebutton idle "assets/images/start.png" hover "assets/images/start_hover.png" action "Start()" xsize 240 ysize 80 xpos 100 ypos 100

label start:
    "Der Screen ist geladen."
    return
```

### Typische Fehler und Hinweise

- Die Größe des Bildes wird nicht übernommen. Setze `xsize` und `ysize`.
- Ein Bild direkt hinter `imagebutton` ohne `idle` wird ignoriert.
- Ohne `tooltip` oder `id` hat der Knopf für die Sprachausgabe keinen Namen.

### Siehe auch

- [`textbutton`](#textbutton)
- [`hotspot`](#hotspot)
- [Gemeinsame Attribute](#gemeinsame-attribute)

## `bar`

**Kategorie:** Anzeige | **Kontext:** Screen | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Waagerechter Balken.

### Syntax

```text
bar value <Wert> range <Maximum> [<Attribute>]
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
|---|---|---|---|---|---|
| `value` | Attr | Zahl, `VariableValue("<Variable>"[, <Maximum>])` oder `bind(<Ausdruck>)` | nein | `0` | Füllstand. |
| `range` | Attr | Zahl | nein | `1` | Wert für volle Füllung. |
| `color` | Attr | Hex-Farbe oder `var(--t)` | nein | `#388bfd` | Füllfarbe. |

### Laufzeit-, Event- und Savegame-Verhalten

Größe ohne Angabe: 300 mal 24, Eckenradius 6. `VariableValue` wird nur beim Aufbau gelesen. Mit `bind` folgt der Balken der Variablen. Der Zustand des Widgets steht nicht im Spielstand.

### Minimalbeispiel

```vjava
default leben = 80

screen hud():
    bar value bind($leben) range 100 color "#3fb950" xpos 40 ypos 40

label start:
    "Der Screen ist geladen."
    return
```

### Typische Fehler und Hinweise

- Ein Balken, der sich nicht bewegt, benutzt meist `VariableValue` statt `bind`.

### Siehe auch

- [`vbar`](#vbar)
- [`hotbar`](#hotbar)
- [Bindungen](styling-and-css-support.md#bindungen)
- [Gemeinsame Attribute](#gemeinsame-attribute)

## `vbar`

**Kategorie:** Anzeige | **Kontext:** Screen | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Senkrechter Balken, der sich von unten füllt.

### Syntax

```text
vbar value <Wert> range <Maximum> [<Attribute>]
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
|---|---|---|---|---|---|
| `value` | Attr | Zahl, `VariableValue("<Variable>"[, <Maximum>])` oder `bind(<Ausdruck>)` | nein | `0` | Füllstand. |
| `range` | Attr | Zahl | nein | `1` | Wert für volle Füllung. |
| `color` | Attr | Hex-Farbe oder `var(--t)` | nein | `#388bfd` | Füllfarbe. |

### Laufzeit-, Event- und Savegame-Verhalten

Größe ohne Angabe: 24 mal 200, Eckenradius 6. Sonst wie [`bar`](#bar).

### Minimalbeispiel

```vjava
default mut = 3

screen hud():
    vbar value bind($mut) range 10 xpos 40 ypos 80

label start:
    "Der Screen ist geladen."
    return
```

### Typische Fehler und Hinweise

- Wie bei [`bar`](#bar).

### Siehe auch

- [`bar`](#bar)
- [Gemeinsame Attribute](#gemeinsame-attribute)

## `slider`

**Kategorie:** Eingabe | **Kontext:** Screen | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Schieberegler für eine Zahl.

### Syntax

```text
slider value <Bindung> range <Maximum> [min <Minimum>] [step <Schritt>]
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
|---|---|---|---|---|---|
| `value` | Attr | Zahl, `VariableValue("<Variable>"[, <Maximum>])`, `twoWay($<Variable>)` oder `bind(<Ausdruck>)` | nein | `0` | Wert. Mit Variable wird jede Änderung zurückgeschrieben. |
| `range` | Attr | Zahl | nein | `1` | Größter Wert. |
| `min` | Attr | Zahl | nein | `0` | Kleinster Wert. |
| `step` | Attr | Zahl ab 0 | nein | `0` | Raster. `0` heißt stufenlos; die Pfeiltasten gehen dann um 5 Prozent der Spanne weiter. |
| `debounce` | Attr | Ganze Millisekunden ab 1, etwa `250ms` oder `250` | nein | aus | Schreibt den Wert erst in die Variable, wenn so lange keine Änderung mehr kam. |
| `throttle` | Attr | wie `debounce` | nein | aus | Schreibt höchstens einmal je Zeitfenster: die erste Änderung sofort, die letzte am Ende des Fensters. Steht auch `debounce` da, gilt nur `debounce`. |

### Laufzeit-, Event- und Savegame-Verhalten

Größe 300 mal 28. Schreibt eine Kommazahl in die Variable. Diese Variable steht im Spielstand. `VariableValue` liest nur beim Aufbau, `twoWay` folgt auch Änderungen aus dem Skript.

### Minimalbeispiel

```vjava
default tempo = 50

screen optionen():
    slider value twoWay($tempo) range 100 step 5 xpos 100 ypos 100

label start:
    "Der Screen ist geladen."
    return
```

### Typische Fehler und Hinweise

- `twoWay` erlaubt nur einen einfachen Pfad wie `$tempo`, keine Rechnung.

### Siehe auch

- [`bar`](#bar)
- [Bindungen](styling-and-css-support.md#bindungen)
- [Gemeinsame Attribute](#gemeinsame-attribute)

## `input`

**Kategorie:** Eingabe | **Kontext:** Screen | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Einzeiliges Textfeld.

### Syntax

```text
input value VariableInputValue("<Variable>") [<Attribute>]
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
|---|---|---|---|---|---|
| `value` | Attr | `VariableInputValue("<Variable>")` oder `twoWay($<Variable>)` | nein | keiner | Variable für den Text. |
| `default` | Attr | Text | nein | leer | Anfangstext, wenn die Variable fehlt. |
| `length` | Attr | Ganzzahl ab 0 | nein | `0` | Größte Länge. `0` heißt unbegrenzt. |
| `allow` | Attr | Zeichenliste | nein | alle | Nur diese Zeichen sind erlaubt. |
| `placeholder` | Attr | Text | nein | leer | Hinweis im leeren Feld. |
| `action` | Attr | [Action](#actions) | nein | keine | Läuft bei Enter. In einem validierten Feld nur, wenn alle validierten Felder des Screens gültig sind. |
| `required` | Attr | `true` \| `false` | nein | `false` | `true` lehnt eine leere Eingabe oder eine nur aus Leerzeichen ab. |
| `required_message` | Attr | Text | nein | `Pflichtfeld` | Meldung zu `required`. |
| `pattern` | Attr | Regulärer Ausdruck (Java) | nein | keiner | Die ganze Eingabe muss passen. Eine leere Eingabe wird nicht geprüft. |
| `pattern_message` | Attr | Text | nein | `Ungültiges Format` | Meldung zu `pattern`. |
| `min` | Attr | Zahl | nein | keine Untergrenze | Die Eingabe muss eine Zahl ab diesem Wert sein. Eine leere Eingabe wird nicht geprüft. |
| `max` | Attr | Zahl | nein | keine Obergrenze | Die Eingabe muss eine Zahl bis zu diesem Wert sein. Eine leere Eingabe wird nicht geprüft. |
| `range_message` | Attr | Text | nein | `Außerhalb des Bereichs` | Meldung zu `min` und `max`, auch wenn die Eingabe keine Zahl ist. |
| `validate` | Attr | `true` \| `false` | nein | `false` | Macht das Feld zu einem validierten Feld, auch ohne eine der Regeln oben, etwa für Regeln aus Java. |
| `error` | Attr | Name einer Variablen | nein | keiner | In diese Variable schreibt ein validiertes Feld die aktuelle Meldung, sonst einen leeren Text. |
| `debounce` | Attr | Ganze Millisekunden ab 1, etwa `250ms` oder `250` | nein | aus | Schreibt den Text erst in die Variable, wenn so lange keine Änderung mehr kam. |
| `throttle` | Attr | wie `debounce` | nein | aus | Schreibt höchstens einmal je Zeitfenster: die erste Änderung sofort, die letzte am Ende des Fensters. Steht auch `debounce` da, gilt nur `debounce`. |

### Laufzeit-, Event- und Savegame-Verhalten

Größe 340 mal 44, Schriftgröße 20. Ohne `debounce` und `throttle` schreibt jeder Tastendruck in die Variable, auch wenn die Eingabe ungültig ist. Enter schreibt immer sofort. Diese Variable steht im Spielstand.

#### Formulare prüfen

Ein Textfeld ist validiert, wenn es `required true`, `validate true`, `pattern`, `min` oder `max` hat. Die Regeln laufen in der Reihenfolge `required`, `pattern`, Zahlenbereich; die erste Meldung gewinnt. Ein ungültiges Feld bekommt den Zustand [`:invalid:`](styling-and-css-support.md). Enter in einem validierten Feld und ein Knopf mit `submit true` lösen ihre Action nur aus, wenn jedes validierte Feld des Screens gültig ist.

Weitere Regeln, auch Eindeutigkeit und asynchrone Prüfungen, hängst du in Java an: `Screen.getValidator("<id>")` liefert die Regelkette des Felds mit dieser `id`. Siehe [`FieldValidatorChain`](../api/pakete/index.md). Solange eine asynchrone Prüfung läuft, wird nicht abgeschickt.

### Minimalbeispiel

```vjava
default spielername = "Aki"

screen name():
    modal true
    zorder 400
    input value VariableInputValue("spielername") length 12 placeholder "Name" action "Hide(\"name\")" xalign 0.5 yalign 0.5

label start:
    "Der Screen ist geladen."
    return
```

### Typische Fehler und Hinweise

- Setze ein Textfeld in einen Screen mit `modal true`. Sonst lösen Buchstaben auch Spieltasten wie S zum Schnellspeichern aus.
- Ein ungültiger Ausdruck in `pattern` oder ein Wert wie `1s` bei `debounce` bricht den Aufbau des Screens mit einer Ausnahme ab.
- Kopieren, Einfügen und Markieren gibt es nicht.
- Hintergrund und Rahmen kommen immer aus der eingebauten Palette.

Mit Prüfung und Absenden:

```vjava
default spielername = ""
default fehler = ""

screen anmeldung():
    modal true
    zorder 400
    vbox xpos 100 ypos 100 spacing 8:
        input value VariableInputValue("spielername") required true required_message "Bitte einen Namen eingeben" error fehler debounce 250ms
        text bind($fehler)
        textbutton "Weiter" action "Hide(\"anmeldung\")" submit true

label start:
    "Der Screen ist geladen."
    return
```

### Siehe auch

- [Eingabe und Fokus](input-and-focus.md)
- [Gemeinsame Attribute](#gemeinsame-attribute)

## `selectbox`

**Kategorie:** Eingabe | **Kontext:** Screen | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Auswahlliste zum Aufklappen.

### Syntax

```text
selectbox options "<a>, <b>" value VariableValue("<Variable>") [default "<a>"]
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
|---|---|---|---|---|---|
| `options` | Attr | Texte, durch Komma getrennt | ja | leer | Auswahlmöglichkeiten. |
| `value` | Attr | `VariableValue("<Variable>")` oder `twoWay($<Variable>)` | nein | keiner | Variable für die Auswahl. |
| `default` | Attr | Text aus `options` | nein | erster Eintrag | Startwert. Wird in die Variable geschrieben, wenn sie noch fehlt. |

### Laufzeit-, Event- und Savegame-Verhalten

Größe 240 mal 44. Schreibt den gewählten Text in die Variable. Diese steht im Spielstand.

### Minimalbeispiel

```vjava
default schwere = "Normal"

screen optionen():
    selectbox options "Leicht, Normal, Schwer" value twoWay($schwere) xpos 100 ypos 100

label start:
    "Der Screen ist geladen."
    return
```

### Typische Fehler und Hinweise

- Ein Komma innerhalb eines Eintrags ist nicht möglich.

### Siehe auch

- [`checkbox`](#checkbox)
- [Gemeinsame Attribute](#gemeinsame-attribute)

## `checkbox`

**Kategorie:** Eingabe | **Kontext:** Screen | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Kästchen für Ja oder Nein.

### Syntax

```text
checkbox "<Text>" value VariableValue("<Variable>")
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
|---|---|---|---|---|---|
| `text` | Positional oder Attr in derselben Zeile | Text ohne Einsetzen von Variablen | nein | leer | Beschriftung. |
| `value` | Attr | `VariableValue("<Variable>")` oder `twoWay($<Variable>)` | nein | `false` | Variable für den Zustand. |

### Laufzeit-, Event- und Savegame-Verhalten

Größe 240 mal 38. Schreibt `true` oder `false` in die Variable. Diese steht im Spielstand.

### Minimalbeispiel

```vjava
default hinweise = true

screen optionen():
    checkbox "Hinweise zeigen" value twoWay($hinweise) xpos 100 ypos 100

label start:
    "Der Screen ist geladen."
    return
```

### Typische Fehler und Hinweise

- `text "Name"` als eigene Zeile im Block erzeugt ein Kind und keine Beschriftung.
- `[variable]` in der Beschriftung wird nicht eingesetzt.

### Siehe auch

- [`toggleswitch`](#toggleswitch)
- [Gemeinsame Attribute](#gemeinsame-attribute)

## `toggleswitch`

**Kategorie:** Eingabe | **Kontext:** Screen | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Schalter für An oder Aus.

### Syntax

```text
toggleswitch "<Text>" value VariableValue("<Variable>")
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
|---|---|---|---|---|---|
| `text` | Positional oder Attr in derselben Zeile | Text ohne Einsetzen von Variablen | nein | leer | Beschriftung. |
| `value` | Attr | `VariableValue("<Variable>")` oder `twoWay($<Variable>)` | nein | `false` | Variable für den Zustand. |

### Laufzeit-, Event- und Savegame-Verhalten

Wie bei [`checkbox`](#checkbox), nur mit anderem Aussehen.

### Minimalbeispiel

```vjava
default nacht = false

screen optionen():
    toggleswitch "Nacht" value twoWay($nacht) xpos 100 ypos 100

label start:
    "Der Screen ist geladen."
    return
```

### Typische Fehler und Hinweise

- Wie bei [`checkbox`](#checkbox).

### Siehe auch

- [`checkbox`](#checkbox)
- [Gemeinsame Attribute](#gemeinsame-attribute)

## `tabpanel`

**Kategorie:** Container | **Kontext:** Screen | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Fläche mit Reitern. Nur der Inhalt des gewählten Reiters ist sichtbar.

### Syntax

```text
tabpanel [<Attribute>]:
    tab "<Titel>":
        <Kinder>
```

### Argumente

Keine Argumente.

### Laufzeit-, Event- und Savegame-Verhalten

Größe 480 mal 280. Mit Strg+Tab und Strg+Umschalt+Tab wechselt der erste sichtbare Reiterkasten. Der gewählte Reiter steht nicht im Spielstand.

### Minimalbeispiel

```vjava
screen buch():
    tabpanel xpos 100 ypos 100 xsize 600 ysize 300:
        tab "Karte":
            text "Norden"
        tab "Notizen":
            text "Leer"

label start:
    "Der Screen ist geladen."
    return
```

### Typische Fehler und Hinweise

- Andere Kinder als `tab` werden nicht angezeigt.

### Siehe auch

- [`tab`](#tab)
- [Gemeinsame Attribute](#gemeinsame-attribute)

## `tab`

**Kategorie:** Container | **Kontext:** `tabpanel` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Ein Reiter in einem [`tabpanel`](#tabpanel).

### Syntax

```text
tab "<Titel>":
    <Kinder>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
|---|---|---|---|---|---|
| `title` | Positional oder Attr als eigene Zeile | Text | nein | `Tab` | Beschriftung des Reiters. |

### Laufzeit-, Event- und Savegame-Verhalten

Die Kinder liegen in einer `vbox` mit `padding` 10 und `spacing` 6. Der Zustand des Widgets steht nicht im Spielstand.

### Minimalbeispiel

```vjava
screen buch():
    tabpanel xpos 100 ypos 100:
        tab "Karte":
            text "Norden"

label start:
    "Der Screen ist geladen."
    return
```

### Typische Fehler und Hinweise

- `tab title "Karte":` in einer Zeile liest das Wort `title` als Beschriftung. Schreibe `tab "Karte":`.
- Außerhalb von `tabpanel` ist `tab` nur ein leerer Container.

### Siehe auch

- [`tabpanel`](#tabpanel)

## `imagemap`

**Kategorie:** Container | **Kontext:** Screen | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Bild mit klickbaren Flächen.

### Syntax

```text
imagemap ground "<Bild>" [hover "<Bild>"] xsize <Breite> ysize <Höhe>:
    hotspot (<x>, <y>, <Breite>, <Höhe>) action "<Action>"
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
|---|---|---|---|---|---|
| `ground` | Attr | Bildpfad | ja | keiner | Grundbild. |
| `hover` | Attr | Bildpfad | nein | keiner | Bild, dessen Ausschnitt über einer Fläche unter dem Zeiger erscheint. |

### Laufzeit-, Event- und Savegame-Verhalten

Nur Kinder vom Typ [`hotspot`](#hotspot) und [`hotbar`](#hotbar) nutzen Koordinaten relativ zum Bild. Der Zustand des Widgets steht nicht im Spielstand.

### Minimalbeispiel

<!-- verify: skip Das Beispiel braucht Bilddateien des Projekts. -->
```vjava
screen karte():
    imagemap ground "assets/images/karte.png" xsize 1920 ysize 1080:
        hotspot (200, 300, 160, 120) action "Jump(\"start\")" tooltip "Dorf"

label start:
    "Der Screen ist geladen."
    return
```

### Typische Fehler und Hinweise

- `background` hat hier keine Wirkung.

### Siehe auch

- [`hotspot`](#hotspot)
- [`hotbar`](#hotbar)
- [Gemeinsame Attribute](#gemeinsame-attribute)

## `hotspot`

**Kategorie:** Eingabe | **Kontext:** Screen | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Unsichtbare klickbare Fläche.

### Syntax

```text
hotspot (<x>, <y>, <Breite>, <Höhe>) action "<Action>"
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
|---|---|---|---|---|---|
| Rechteck | Positional | `(x, y, breite, höhe)` | ja | `0` | Lage und Größe. `x` und `y` gelten nur in einer `imagemap`. |
| `action` | Attr | [Action](#actions) | nein | keine | Wird beim Auslösen ausgeführt. |
| `hovered_color` | Attr | Hex-Farbe | nein | keine | Farbe der Fläche unter dem Zeiger. |

### Laufzeit-, Event- und Savegame-Verhalten

Löst wie ein Knopf aus: Maustaste, Enter oder Leertaste mit Fokus. Der Zustand des Widgets steht nicht im Spielstand.

### Minimalbeispiel

```vjava
screen zimmer():
    hotspot (0, 0, 200, 400) xpos 900 ypos 400 action "Jump(\"start\")" hovered_color "#ffffff33" tooltip "Tür"

label start:
    "Der Screen ist geladen."
    return
```

### Typische Fehler und Hinweise

- Außerhalb einer `imagemap` brauchst du `xpos` und `ypos`.
- Gib mit `tooltip` einen Namen für die Sprachausgabe an.

### Siehe auch

- [`imagemap`](#imagemap)
- [Gemeinsame Attribute](#gemeinsame-attribute)

## `hotbar`

**Kategorie:** Anzeige | **Kontext:** Screen | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Balken als Teil einer Bildkarte.

### Syntax

```text
hotbar (<x>, <y>, <Breite>, <Höhe>) value VariableValue("<Variable>") range <Maximum>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
|---|---|---|---|---|---|
| Rechteck | Positional | `(x, y, breite, höhe)` | ja | `0` | Lage und Größe. `x` und `y` gelten nur in einer `imagemap`. |
| `value` | Attr | Zahl oder `VariableValue("<Variable>"[, <Maximum>])` | nein | `0` | Füllstand. |
| `range` | Attr | Zahl | nein | `1` | Wert für volle Füllung. |

### Laufzeit-, Event- und Savegame-Verhalten

Anders als [`bar`](#bar) liest `hotbar` die Variable in jedem Bild neu. Der Zustand des Widgets steht nicht im Spielstand.

### Minimalbeispiel

```vjava
default leben = 60

screen status():
    hotbar (0, 0, 400, 24) xpos 40 ypos 80 value VariableValue("leben") range 100

label start:
    "Der Screen ist geladen."
    return
```

### Typische Fehler und Hinweise

- Die Füllfarbe ist nicht einstellbar.

### Siehe auch

- [`bar`](#bar)
- [`imagemap`](#imagemap)
- [Gemeinsame Attribute](#gemeinsame-attribute)

## `draggroup`

**Kategorie:** Container | **Kontext:** Screen | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Fläche für Elemente, die man mit der Maus zieht.

### Syntax

```text
draggroup:
    drag "<Name>" xpos <x> ypos <y>:
        <Kinder>
```

### Argumente

Keine Argumente.

### Laufzeit-, Event- und Savegame-Verhalten

Ziehen mit der linken Maustaste, Abbruch mit der rechten. Loslassen außerhalb eines Ziels bricht ebenfalls ab. Der Zustand des Widgets steht nicht im Spielstand.

### Minimalbeispiel

```vjava
screen tisch():
    draggroup:
        drag "schluessel" payload "key" xpos 200 ypos 200:
            text "Schlüssel"
        drag "schloss" draggable false droppable true xpos 600 ypos 200:
            text "Schloss"

label start:
    "Der Screen ist geladen."
    return
```

### Typische Fehler und Hinweise

- Aus `.vjava` gibt es keine Action für ein abgelegtes Element. Darauf reagiert nur Java über `setOnDrop`.

### Siehe auch

- [`drag`](#drag)
- [Gemeinsame Attribute](#gemeinsame-attribute)

## `drag`

**Kategorie:** Eingabe | **Kontext:** `draggroup` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Ein ziehbares Element oder ein Ziel in einer [`draggroup`](#draggroup).

### Syntax

```text
drag "<Name>" [<Attribute>]:
    <Kinder>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
|---|---|---|---|---|---|
| `drag_name` | Positional oder Attr | Text | nein | `drag` | Kennung des Elements. |
| `payload` | Attr | Text | nein | keiner | Beliebige Nutzdaten. |
| `draggable` | Attr | `true` \| `false` | nein | `true` | Ob es sich ziehen lässt. |
| `droppable` | Attr | `true` \| `false` | nein | `false` | Ob andere Elemente darauf abgelegt werden können. |
| `drop_target` | Attr | `true` \| `false` | nein | `false` | Anderer Name für `droppable`. Gewinnt, wenn beide stehen. |
| `snappable` | Attr | `true` \| `false` | nein | `true` | Ob es am Ziel einrastet. |
| `xpos` | Attr | Zahl | nein | `0` | Lage in logischen Pixeln des Bildschirms. |
| `ypos` | Attr | Zahl | nein | `0` | Lage in logischen Pixeln des Bildschirms. |

### Laufzeit-, Event- und Savegame-Verhalten

Größe ohne Angabe: 96 mal 96. Der Zustand des Widgets steht nicht im Spielstand.

### Minimalbeispiel

```vjava
screen tisch():
    draggroup:
        drag "muenze" xpos 200 ypos 200 xsize 80 ysize 80:
            text "1"

label start:
    "Der Screen ist geladen."
    return
```

### Typische Fehler und Hinweise

- `xpos` und `ypos` beziehen sich nicht auf die Gruppe.

### Siehe auch

- [`draggroup`](#draggroup)

## `custom`

**Kategorie:** Eigenes Zeichnen | **Kontext:** Screen | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Bindet eine eigene Java-Klasse als Widget ein.

### Syntax

```text
custom <Klassenname> [<Attribute>]
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
|---|---|---|---|---|---|
| Klasse | Positional | Klassenname | ja | keiner | Klasse mit leerem Konstruktor, die `de.swfdtf.graphics.CustomDisplayable` umsetzt. |

### Laufzeit-, Event- und Savegame-Verhalten

Die Klasse kommt aus dem Java-Code des Projekts oder vom Klassenpfad. `update` und `render` laufen in jedem Bild. Der Zustand des Widgets steht nicht im Spielstand.

### Minimalbeispiel

```vjava
screen effekt():
    custom FunkenWidget xpos 100 ypos 100 xsize 300 ysize 200

label start:
    "Der Screen ist geladen."
    return
```

### Typische Fehler und Hinweise

- Kann die Klasse nicht erzeugt werden, bleibt die Fläche ohne Meldung leer.
- Setze `xsize` und `ysize`, weil die bevorzugte Größe standardmäßig 0 ist.

### Siehe auch

- [`draw`](#draw)
- [Java in Skripten](../api/embedded-java-scope.md)

## `draw`

**Kategorie:** Eigenes Zeichnen | **Kontext:** Screen | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Zeichenfläche für Java-Methoden mit `@Draw("<Name>")`.

### Syntax

```text
draw "<Name>" [<Attribute>]
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
|---|---|---|---|---|---|
| Name | Positional | Text | ja | keiner | Name aus der Annotation `@Draw`. |

### Laufzeit-, Event- und Savegame-Verhalten

Die Methode bekommt ein `GameCanvas` und läuft in jedem Bild, solange gespielt wird. Methoden mit `@Draw` ohne Namen zeichnen über das ganze Spiel. Der Zustand des Widgets steht nicht im Spielstand.

### Minimalbeispiel

```vjava
screen persistent_hud():
    draw "minikarte" xpos 1500 ypos 60 xsize 360 ysize 240

label start:
    "Der Screen ist geladen."
    return
```

### Typische Fehler und Hinweise

- Setze `xsize` und `ysize`. Sonst nimmt die Fläche den ganzen verfügbaren Platz ein.
- `pressed` und `clicked` verbrauchen die Eingabe, sodass sie nicht mehr im Spiel ankommt.

### Siehe auch

- [Eigenes Zeichnen mit draw](../../how-to/build-ui-and-themes.md#rezept-6-eigenes-zeichnen-mit-draw)
- [Paket de.swfdtf.game](../api/pakete/de.swfdtf.game.md)

## `key`

**Kategorie:** Verhalten | **Kontext:** Screen | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Bindet eine Taste an eine Action.

### Syntax

```text
key <Taste> action "<Action>"
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
|---|---|---|---|---|---|
| Taste | Positional | `ESCAPE`, `ESC`, `RETURN`, `ENTER`, `SPACE`, `TAB`, `BACKSPACE`, `LEFT`, `RIGHT`, `UP`, `DOWN`, `A` bis `Z`; auch mit `K_` davor | ja | keiner | Groß- und Kleinschreibung ist egal. |
| `action` | Attr | [Action](#actions) | ja | keine | Läuft beim Drücken. |

### Laufzeit-, Event- und Savegame-Verhalten

Gilt, solange der Screen sichtbar ist und kein modaler Screen darüber liegt. Die Taste wirkt vor den Widgets, auch während in ein Textfeld getippt wird. Umschalt, Strg und Alt werden nicht geprüft. Der Zustand des Widgets steht nicht im Spielstand.

### Minimalbeispiel

```vjava
screen hud():
    key K_M action "ShowMenu(\"karte\")"

screen karte():
    modal true
    zorder 400
    textbutton "Zu" action "Hide(\"karte\")" xalign 0.5 yalign 0.5

label start:
    "Der Screen ist geladen."
    return
```

### Typische Fehler und Hinweise

- Ziffern, F-Tasten und andere Namen werden ohne Meldung ignoriert.
- `ESCAPE` erreicht den Screen im Spiel normalerweise nicht, weil das Spiel die Taste zuerst auswertet.

### Siehe auch

- [Eingabe und Fokus](input-and-focus.md)

## `timer`

**Kategorie:** Verhalten | **Kontext:** Screen | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Führt nach einer Zeit eine Action aus.

### Syntax

```text
timer <Sekunden> [repeat true] action "<Action>"
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
|---|---|---|---|---|---|
| Sekunden | Positional | Zahl | nein | `1.0` | Wartezeit. |
| `repeat` | Attr | `true` \| `false` | nein | `false` | Wiederholt die Action. |
| `action` | Attr | [Action](#actions) | ja | keine | Läuft nach Ablauf. |

### Laufzeit-, Event- und Savegame-Verhalten

Die Zeit läuft nur, solange der Screen sichtbar ist. Ein Timer ohne `repeat` läuft nach dem Aufbau genau einmal. Der Zustand des Widgets steht nicht im Spielstand.

### Minimalbeispiel

```vjava
screen meldung():
    text "Gespeichert" xalign 0.5 yalign 0.1
    timer 2.0 repeat true action "Hide(\"meldung\")"

label start:
    "Der Screen ist geladen."
    return
```

### Typische Fehler und Hinweise

- Soll ein Screen sich bei jedem Öffnen wieder schließen, nimm `repeat true`. Ohne `repeat` ist der Timer nach dem ersten Mal verbraucht.

### Siehe auch

- [Actions](#actions)

## `if`

**Kategorie:** Steuerung | **Kontext:** Screen | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Baut Kinder nur auf, wenn eine Bedingung gilt.

### Syntax

```text
if <Bedingung>:
    <Kinder>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
|---|---|---|---|---|---|
| Bedingung | Positional | Ausdruck der Skriptsprache | ja | keiner | Wie im Spielskript. |

### Laufzeit-, Event- und Savegame-Verhalten

Die Auswertung passiert **einmal**, wenn der Screen beim Start aufgebaut wird. Ein Fehler in der Bedingung zählt als `false`. Spätere Änderungen der Variablen wirken nicht. Der Zustand des Widgets steht nicht im Spielstand.

### Minimalbeispiel

```vjava
default bonus = true

screen info():
    if bonus:
        text "Bonus aktiv"
    else:
        text "Kein Bonus"

label start:
    "Der Screen ist geladen."
    return
```

### Typische Fehler und Hinweise

- Für Teile, die sich im Spiel ein- und ausblenden, nimm `visible: bind(<Ausdruck>)`.

### Siehe auch

- [Bindungen](styling-and-css-support.md#bindungen)
- [Kontrollfluss](../statements/kontrollfluss.md)

## `elif`

**Kategorie:** Steuerung | **Kontext:** Screen | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Weitere Bedingung nach `if`.

### Syntax

```text
elif <Bedingung>:
    <Kinder>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
|---|---|---|---|---|---|
| Bedingung | Positional | Ausdruck der Skriptsprache | ja | keiner | Wie im Spielskript. |

### Laufzeit-, Event- und Savegame-Verhalten

Die Auswertung passiert **einmal**, wenn der Screen beim Start aufgebaut wird. Ein Fehler in der Bedingung zählt als `false`. Spätere Änderungen der Variablen wirken nicht. Der Zustand des Widgets steht nicht im Spielstand.

### Minimalbeispiel

```vjava
default rang = 2

screen info():
    if rang == 1:
        text "Gold"
    elif rang == 2:
        text "Silber"

label start:
    "Der Screen ist geladen."
    return
```

### Typische Fehler und Hinweise

- Für Teile, die sich im Spiel ein- und ausblenden, nimm `visible: bind(<Ausdruck>)`.

### Siehe auch

- [Bindungen](styling-and-css-support.md#bindungen)
- [Kontrollfluss](../statements/kontrollfluss.md)

## `else`

**Kategorie:** Steuerung | **Kontext:** Screen | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Zweig, wenn keine Bedingung davor galt.

### Syntax

```text
else:
    <Kinder>
```

### Argumente

Keine Argumente.

### Laufzeit-, Event- und Savegame-Verhalten

Die Auswertung passiert **einmal**, wenn der Screen beim Start aufgebaut wird. Ein Fehler in der Bedingung zählt als `false`. Spätere Änderungen der Variablen wirken nicht. Der Zustand des Widgets steht nicht im Spielstand.

### Minimalbeispiel

```vjava
default rang = 5

screen info():
    if rang == 1:
        text "Gold"
    else:
        text "Teilnahme"

label start:
    "Der Screen ist geladen."
    return
```

### Typische Fehler und Hinweise

- Für Teile, die sich im Spiel ein- und ausblenden, nimm `visible: bind(<Ausdruck>)`.

### Siehe auch

- [Bindungen](styling-and-css-support.md#bindungen)
- [Kontrollfluss](../statements/kontrollfluss.md)

## Schlüsselwörter ohne Wirkung

Der Parser kennt diese Wörter in einem Screen. Beim Aufbau entsteht aber nur ein leerer Container. Eingerückte Kinder werden darin einmal aufgebaut.

| Schlüsselwort | Was stattdessen geht |
|---|---|
| `for` | Es gibt keine Schleife im Screen. Schreibe feste Zeilen mit `visible` und `bind`, oder zeichne mit [`draw`](#draw). |
| `use` | Ein anderer Screen wird nicht eingefügt. Kopiere den Inhalt. |
| `add` | Kein Bild. Nimm [`imagebutton`](#imagebutton) ohne `action`, [`imagemap`](#imagemap) oder [`draw`](#draw). |
| `null` | Kein Abstandhalter. Nimm `spacing` oder ein `frame` mit fester Größe. |
| `side` | Keine Aufteilung nach Rändern. Nimm [`cssgrid`](#cssgrid). |
| `mousearea` | Keine Mausfläche. Nimm [`hotspot`](#hotspot). |
| `on` | Keine Ereignisse beim Öffnen oder Schließen. Nimm [`timer`](#timer). |
| `slot`, `component` | Nur als Java-Klasse `ComponentSlotCompiler` vorhanden, im Spiel nicht angeschlossen. |

## `startup`

**Kategorie:** Deklaration | **Kontext:** Oberste Ebene der Datei | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScriptFileAst` (Werte in `configValues`)

### Kurzbeschreibung

Stellt den Startbildschirm ein, der beim Laden des Spiels erscheint.

### Syntax

```text
startup:
    <Schlüssel> [=] <Wert>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
|---|---|---|---|---|---|
| `enabled` | Named | `true`, `on`, `yes`, `false`, `off`, `no` | nein | `true` | Zeigt den Startbildschirm. |
| `title` | Named | Text | nein | Titel des Projekts | Überschrift. |
| `subtitle` | Named | Text | nein | leer | Zeile darunter. |
| `logo` | Named | Bildpfad im Projekt | nein | leer | Logo. |
| `background` | Named | `#rrggbb`, `#rrggbbaa` oder Bildpfad | nein | `#0d0e15` | Hintergrund. |
| `min_duration` | Named | `0` bis `30` Sekunden, auch mit `s` am Ende | nein | `1.5` | Mindestdauer. |
| `progress_bar` | Named | `true`, `on`, `yes`, `false`, `off`, `no` | nein | `true` | Zeigt den Ladebalken. |
| `skip_key` | Named | `space`, `enter`, `escape`, `any`, `none` | nein | `space` | Taste zum Überspringen. |
| `reduced_motion` | Named | `auto`, `on`, `off`, `true`, `false` | nein | `auto` | Weniger Bewegung. `auto` folgt der Einstellung des Systems. |

### Laufzeit-, Event- und Savegame-Verhalten

Gilt nur beim Start des Spiels. Nichts davon steht im Spielstand. Ein unbekannter Schlüssel oder ein ungültiger Wert ist ein Fehler.

### Minimalbeispiel

```vjava
startup:
    title = "Nachtzug"
    subtitle = "Eine kurze Geschichte"
    background = "#101820"
    min_duration = 2.0
    skip_key = "any"

label start:
    "Der Zug fährt an."
    return
```

### Typische Fehler und Hinweise

- `min_duration` über 30 ist ungültig.
- Der Startbildschirm ist kein `screen`. Elemente wie `text` gibt es dort nicht.

### Siehe auch

- [Konfiguration und Dateiformate](../config-and-file-formats.md)
- [Rezept Startbildschirm](../../how-to/build-ui-and-themes.md#rezept-1-startbildschirm-und-hauptmenü)

## `theme`

**Kategorie:** Deklaration | **Kontext:** Oberste Ebene der Datei | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScriptFileAst` (Werte in `configValues`)

### Kurzbeschreibung

Sammelt benannte Werte (Tokens), die Screens mit `var(--name)` lesen.

### Syntax

```text
theme <Name> [extends <Eltern-Theme>]:
    --<token> [=] <Wert>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
|---|---|---|---|---|---|
| Name | Positional | Bezeichner ohne Punkt | ja | keiner | Name des Themes. |
| `extends` | Named | Name eines Themes | nein | keiner | Fehlende Tokens kommen aus diesem Theme. |
| `--<token>` | Named | Text, Farbe oder Zahl | nein | keiner | Ein Token. Der Name muss mit `--` beginnen. |

### Laufzeit-, Event- und Savegame-Verhalten

Aktiv ist das Theme aus `config: theme = "<Name>"`. Fehlt die Angabe, gilt das Theme `default`, sonst das erste in alphabetischer Reihenfolge. `SetTheme("<Name>")` wechselt im laufenden Spiel. Der Wechsel steht nicht im Spielstand.

### Minimalbeispiel

```vjava
config:
    theme = "nacht"

theme basis:
    --rand = "8"
    --akzent = "#1d4ed8"

theme nacht extends basis:
    --akzent = "#58a6ff"

screen titel():
    text "Nachtzug" color "var(--akzent)" xpos 40 ypos 40

label start:
    "Der Zug fährt an."
    return
```

### Typische Fehler und Hinweise

- Ein Name ohne `--` ist ein Parserfehler.
- Eingebaute Widgets und eingebaute Screens lesen deine Tokens nicht von selbst. Nur Attribute mit `var()` tun das.

### Siehe auch

- [Themes und Tokens](styling-and-css-support.md#themes-und-tokens)
- [Rezept Theme](../../how-to/build-ui-and-themes.md#rezept-2-theme-mit-umschalter)

## Eingebaute Screens

Die Spalte „Ersetzbar“ sagt, was passiert, wenn du einen eigenen Screen mit demselben Namen anlegst. „Ja“ heißt: Wer den Screen über seinen Namen öffnet, bekommt deinen. „Nein“ heißt: Das Spiel benutzt intern weiter den eingebauten.

| Name | Ebene | Modal | Ersetzbar | Inhalt |
|---|---|---|---|---|
| `main_menu` | 400 | ja | nur über die Projektdatei, siehe unten | Hauptmenü |
| `save_load` | 400 | ja | ja, über den Namen; die View-Taste am Gamepad öffnet den eingebauten | Speichern und Laden |
| `preferences` | 400 | ja | ja, beim Öffnen über den Namen | Einstellungen |
| `controls` | 400 | ja | ja, beim Öffnen über den Namen | Tastenbelegung |
| `about` | 400 | ja | ja, beim Öffnen über den Namen | Über das Spiel |
| `history_log` | 400 | ja | ja, über den Namen; Taste H und Y am Gamepad öffnen den eingebauten | Textverlauf |
| `gallery` | 400 | ja | ja, beim Öffnen über den Namen | Bildergalerie |
| `music_room` | 400 | ja | ja, beim Öffnen über den Namen | Musikraum |
| `endings_tree` | 400 | ja | ja, beim Öffnen über den Namen | Enden |
| `achievements` | 400 | ja | ja, beim Öffnen über den Namen | Erfolge |
| `codex` | 460 | ja | ja, beim Öffnen über den Namen | Lexikon |
| `chapter_select` | 460 | ja | ja, beim Öffnen über den Namen | Kapitelauswahl |
| `relationships` | 460 | ja | ja, beim Öffnen über den Namen | Beziehungen |
| `quote_book` | 460 | ja | ja, beim Öffnen über den Namen | Gemerkte Zitate |
| `confirm_dialog` | 950 | ja | nein | Rückfrage |
| `adv_dialogue` | 200 | nein | nein | Dialogfenster |
| `nvl_dialogue` | 200 | nein | nein | Dialog als Textseite |
| `bubble_dialogue` | 200 | nein | nein | Sprechblasen |
| `quick_menu` | 210 | nein | nein | Schnellmenü. Mit `quick_menu = false` als Variable ausgeblendet. |
| `choice_menu` | 300 | nein | nein | Auswahl aus `menu` |
| `input_overlay` | 300 | ja | nein | Texteingabe im Skript |
| `action_prompt` | 230 | nein | nein | Hinweis auf eine Aktionstaste |
| `notification_toast` | 500 | nein | nein | Kurze Meldung |
| `closed_captions` | 490 | nein | nein | Untertitel für Geräusche |
| `gamepad_hint` | 490 | nein | nein | Tastenhinweise am Gamepad |
| `stage3d_debug` | 495 | nein | nein | Kamerawerte, nur im Studio mit F4 |
| `safe_area_mask` | 10000 | nein | nein | Sicherer Bereich, Umschalt+F7 |
| `_tooltip_overlay` | 9999 | nein | nein | Tooltips |
| `_game_draw` | 250 | nein | nein | Zeichnungen aus `@Draw` ohne Namen |

### Eigenes Hauptmenü

Setze in `project.vjava.json` diese Werte:

```json
{
  "useCustomMainMenuScreen": true,
  "customMainMenuScreenName": "template_main_menu"
}
```

Gesucht wird erst der eingestellte Name, dann `template_main_menu`, dann `main_menu`. Escape öffnet im Spiel trotzdem das eingebaute Hauptmenü.

Die Namen `template_save_screen` und `template_load_screen` haben eine Sonderrolle: Die Engine hängt an die erste `vbox` darin vier Knöpfe für die Speicherplätze `slot_1` bis `slot_4` an.

## Unterschiede im Browser

Der Web-Export zeichnet Screens als HTML und kennt nur einen Teil der Elemente. Alles andere meldet er einmal in der Konsole des Browsers.

| Bereich | Im Browser vorhanden |
|---|---|
| Elemente | `frame`, `vbox`, `hbox`, `fixed`, `grid`, `text`, `label`, `textbutton`, `button`, `bar`, `slider`, `checkbox`, `draw`, `key`, `if`, `elif`, `else` |
| Attribute | `visible`, `xpos`, `ypos`, `size`, `width`, `xsize`, `spacing`, `padding`, `corner_radius`, `border_thickness`, `color`, `background`, `border_color`, `value`, `action`; `height` und `ysize` nur bei `draw` |
| Actions | `show_screen:`, `hide_screen:`, `jump:`, `Jump`, `ShowMenu`, `Hide`, `Return`, `QuickSave`, `QuickLoad` |
| Eingebauter Screen | nur `achievements` |

Abweichungen:

- `if` und `VariableValue` werden im Browser laufend neu ausgewertet. `visible false` wirkt dort auch als fester Wert.
- `fixed` stapelt Kinder ohne Lageangabe wie `vbox`.
- `bar` liest nur `VariableValue`, nicht `bind`. Das Maximum steht als zweites Argument, `range` wird nicht gelesen.
- `slider` geht immer von 0 bis 1 in Schritten von 0,05.
- Themes, `var()`, `@media`, `@container`, `transition` und `keyframes` fehlen.
- Ein modaler Screen ohne Schließen-Knopf bekommt automatisch einen.

Mehr dazu steht in [Grenzen der Plattformen](../../explanation/platform-constraints.md).

## Widgets nur für Java

Einige Oberflächenklassen im Paket `de.swfdtf.ui` haben kein Schlüsselwort in `.vjava`. Dazu gehören zum Beispiel `AccordionGroupWidget`, `RadialMenuWidget`, `MinimapWidget`, `CompassBarWidget`, `InventoryMatrixWidget`, `QuestTrackerHud`, `SkillTreeCanvasWidget` und `SnapCarouselWidget`. Du kannst sie nur aus Java verwenden. Alle Klassen stehen in der [Java-API nach Paketen](../api/pakete/index.md).
