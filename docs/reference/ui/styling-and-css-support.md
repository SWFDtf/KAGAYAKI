# Styling und CSS-Unterstützung

Diese Seite beschreibt Farben, Größen, Themes, Zustände, responsive Regeln, Bindungen und Bewegungen für [UI-Elemente](elements.md). KAGAYAKI übernimmt einige Ideen aus CSS, ist aber kein Browser. Die [Differenzmatrix](#differenzmatrix-zu-css) zeigt genau, was fehlt.

## Style-Attribute

| Attribut | Wert | Einheit | Standardwert | `var()` | Gilt für |
|---|---|---|---|---|---|
| `background` | Farbe, die mit `#` beginnt | keine | je Element | ja | alle Elemente. `input` nimmt immer die eingebaute Palette. |
| `border_color` | Farbe | keine | je Element | ja | alle Elemente außer `input` |
| `border_thickness` | Zahl ab 0 | logische Pixel | je Element, `frame` 1 | ja | alle Elemente |
| `corner_radius` | Zahl ab 0 | logische Pixel | je Element, `frame` 8 | ja | alle Elemente |
| `color` | Farbe | keine | Text `#f0f6fc`, Balken `#388bfd` | ja | `text`, `label`, `bar`, `vbar`. Bei Knöpfen nur in Zustandsblöcken. |
| `alpha` | `0.0` bis `1.0` | keine | `1.0` | ja | alle Elemente |
| `padding` | 1, 2 oder 4 Zahlen | logische Pixel | je Element | ja, aber nur eine Zahl | alle Container |
| `xpadding` | Zahl | logische Pixel | je Element | ja | alle Container |
| `ypadding` | Zahl | logische Pixel | je Element | ja | alle Container |
| `spacing` | Zahl | logische Pixel | `0`, `gridbox` 8 | nur `vbox`, `hbox`, `gridbox` | Container mit Abstand |
| `size` | Zahl | logische Pixel | Text 24, Knopf 22 | ja | `text`, `label`, `textbutton`, `button` |
| `xsize`, `width` | Größenausdruck | siehe unten | nach Inhalt | ja | alle Elemente |
| `ysize`, `height` | Größenausdruck | siehe unten | nach Inhalt | ja | alle Elemente |
| `aspect-ratio`, `aspect_ratio` | `16/9`, `16:9`, Dezimalzahl | keine | keiner | nein | alle Elemente |
| `z-index`, `z_index` | Ganzzahl | keine | `0` | nein | alle Elemente |
| `hovered_color` | Farbe | keine | keine | nein | `hotspot` |
| `drop_shadow` | `true` \| `false` | keine | `false` | nein | `text`, `label` |

Zahlen mit `px` versteht nur ein Teil der Attribute: die Größen, `flex_basis`, die Spuren von `cssgrid` und jedes Attribut, das über `var()` gefüllt wird. In allen anderen Fällen gilt bei `8px` der Standardwert. `spacing 8px` ergibt also 0.

## Farben

| Form | Beispiel | Bedeutung |
|---|---|---|
| `#rgb` | `#fff` | Kurzform, jede Ziffer doppelt |
| `#rgba` | `#fff8` | Kurzform mit Deckkraft |
| `#rrggbb` | `#58a6ff` | Rot, Grün, Blau |
| `#rrggbbaa` | `#58a6ff80` | mit Deckkraft |

Farbnamen wie `red` sowie `rgb()` und `hsl()` gibt es nicht. Bei `background` ist das `#` Pflicht.

## Größen und Einheiten

`xsize`, `width`, `ysize` und `height` verstehen Zahlen und Größenausdrücke. Ein Ausdruck mit Leerzeichen steht in Anführungszeichen.

| Einheit oder Funktion | Bedeutung |
|---|---|
| ohne Einheit, `px`, `dp` | logische Pixel. Alle drei bedeuten dasselbe. |
| `%` | Anteil am verfügbaren Platz des Elternelements |
| `vw` | 1 Prozent der Breite der logischen Fläche |
| `vh` | 1 Prozent der Höhe der logischen Fläche |
| `rem` | 16 logische Pixel |
| `calc(<Ausdruck>)` | Rechnung mit `+`, `-`, `*`, `/`, Klammern und Vorzeichen |
| `min(<a>, <b>)` | kleinster Wert |
| `max(<a>, <b>)` | größter Wert |
| `clamp(<min>, <wert>, <max>)` | Wert zwischen zwei Grenzen |

Negative Ergebnisse werden zu 0. Ein Fehler in einer erkannten Funktion, zum Beispiel `calc(3 +)`, bricht den Aufbau des Screens ab. Ein unbekannter Name wie `foo(3)` wird ignoriert.

```vjava
screen kasten():
    frame xpos 40 ypos 40 xsize 50% ysize "calc(50vh - 10px)"
    frame xpos 40 ypos 600 xsize "clamp(200px, 30vw, 600px)" ysize 4rem

label start:
    "Zwei Kästen mit berechneter Größe."
    return
```

## Themes und Tokens

Ein Token ist ein benannter Wert in einem [`theme`](elements.md#theme). Du liest ihn mit `var(--name)` oder mit Ersatzwert als `var(--name, <Ersatz>)`. Der Ersatzwert darf keine Klammern enthalten.

Die Suche läuft in dieser Reihenfolge:

1. `--name` am Element selbst und an den Containern darum, von innen nach außen
2. das aktive Theme
3. die Themes über `extends`
4. der Ersatzwert

Findet sich nichts, bleibt das Attribut auf seinem Standard. Tokens dürfen auf andere Tokens verweisen, höchstens 16 Stufen tief.

`var()` wirkt nur in den Attributen, die in der Tabelle [Style-Attribute](#style-attribute) mit „ja“ stehen, und in `spacing` für die genannten Container.

```vjava
theme default:
    --flaeche = "#161822"
    --akzent = "#58a6ff"
    --abstand = "12"

screen hud():
    frame background "var(--flaeche)" xpos 40 ypos 40 xsize 400 ysize 160 padding 16:
        vbox spacing "var(--abstand)" --akzent "#f0883e":
            text "Kapitel 1" color "var(--akzent)"
            text "Der Bahnhof" color "var(--text, #ffffff)"

label start:
    "Der erste Text nutzt den lokalen Akzent."
    return
```

### Eingebaute Farben

Es gibt keine eingebauten Tokens, die du mit `var()` lesen kannst. Die eingebauten Widgets nutzen feste Farben aus der Java-Klasse `ThemePalette`. Übernimm die Werte in dein Theme, wenn deine Screens dazu passen sollen.

| Name in `ThemePalette` | Dunkel (Standard) | Hoher Kontrast | Hell |
|---|---|---|---|
| `CANVAS_BG` | `#0d0e15` | `#05060a` | `#edf1f7` |
| `PANEL_SURFACE` | `#161822` | `#0d1018` | `#ffffff` |
| `PANEL_GLASS` | `#161822d9` | `#0d1018e6` | `#ffffffe6` |
| `ELEVATED` | `#1f2232` | `#161b2a` | `#e2e8f0` |
| `BORDER` | `#2e334a` | `#4e5b7c` | `#cbd5e1` |
| `ACCENT_IDLE` | `#388bfd` | `#4ea1ff` | `#1d4ed8` |
| `ACCENT_HOVER` | `#58a6ff` | `#7cc0ff` | `#2563eb` |
| `ACTIVE_SELECTED` | `#f0883e` | `#ff9e44` | `#ea580c` |
| `TEXT_PRIMARY` | `#f0f6fc` | `#ffffff` | `#0f172a` |
| `TEXT_MUTED` | `#8b949e` | `#c2cbd6` | `#475569` |
| `SUCCESS` | `#3fb950` | `#46d160` | `#15803d` |
| `WARNING` | `#d29922` | `#f0b429` | `#b45309` |
| `ERROR` | `#f85149` | `#ff6b6b` | `#b91c1c` |

Dazu kommt `DISABLED` mit `#8b949e7f`. Die Spalten „Hoher Kontrast“ und „Hell“ gehören zum Java-Enum `ThemeVariant` mit den Werten `DARK_SLATE`, `MIDNIGHT_HIGH_CONTRAST` und `DAYLIGHT`. Aus `.vjava` lassen sie sich nicht auswählen.

## Zustandsblöcke

Ein Zustandsblock ändert das Aussehen, solange ein Zustand gilt.

| Block | Gilt, wenn |
|---|---|
| `:hover:` | der Zeiger über dem Element liegt |
| `:focus:` | das Element den Fokus hat |
| `:focus-visible:` | der Fokus über Tastatur oder Gamepad kam |
| `:checked:` | `checkbox` oder `toggleswitch` an ist |
| `:invalid:` | das Element als ungültig markiert ist: bei einem [validierten Textfeld](elements.md#formulare-prüfen) durch seine Regeln, sonst aus Java. |

Erlaubt sind darin `background`, `border_color`, `border_thickness` und `color`. `color` wirkt auf die Schrift von Knöpfen. Gelten mehrere Blöcke, gewinnt der später geschriebene. Ein unbekannter Zustand oder ein anderes Attribut bricht den Aufbau ab.

```vjava
screen menue():
    textbutton "Los" action "Jump(\"start\")" xpos 100 ypos 100:
        :hover:
            background "#1d4ed8"
            color "#ffffff"
        :focus-visible:
            border_color "#f0883e"
            border_thickness 3

label start:
    "Fahre mit der Maus über den Knopf."
    return
```

## `@media`

`@media` ändert Attribute abhängig von der Größe der logischen Fläche. Der Block steht in einem Element, nicht direkt im Screen.

```text
<Element>:
    @media (<Merkmal>: <Wert>) [and (<Merkmal>: <Wert>)]:
        <Attribut> <Wert>
```

| Merkmal | Wert | Gilt, wenn |
|---|---|---|
| `orientation` | `portrait`, `landscape`, `square` | Hochformat, Querformat oder Quadrat |
| `aspect` | `16:9`, `16/9` oder Dezimalzahl | das Seitenverhältnis passt, mit 2 Prozent Spielraum |
| `min-aspect` | wie `aspect` | das Verhältnis mindestens so groß ist |
| `max-aspect` | wie `aspect` | das Verhältnis höchstens so groß ist |
| `min-width` | Zahl, auch mit `px` | die Breite mindestens so groß ist |
| `max-width` | Zahl, auch mit `px` | die Breite höchstens so groß ist |
| `min-height` | Zahl, auch mit `px` | die Höhe mindestens so groß ist |
| `max-height` | Zahl, auch mit `px` | die Höhe höchstens so groß ist |

Diese Attribute kannst du überschreiben:

| Attribut | Gilt für |
|---|---|
| `direction`, `wrap`, `gap` | `flexbox` |
| `cols` | `gridbox` |
| `spacing` | `vbox`, `hbox` |
| `font_size` | `text`, `label`, `textbutton`, `button` |
| `visible` | alle Elemente, als `true` oder `false` |
| `alpha` | alle Elemente |
| `width`, `height` | alle Elemente, als Zahl oder in Prozent |
| `xalign`, `yalign` | Kinder von `fixed` oder des Screens, die schon eine Ausrichtung haben |

Passen mehrere Regeln, gewinnt die spätere. Passt keine mehr, gelten wieder die ursprünglichen Werte. Fehler in der Abfrage meldet die Prüfung als [VJ-UI-102](../diagnostics-and-lints.md).

```vjava
screen info():
    vbox xalign 0.5 yalign 0.1 spacing 24:
        @media (orientation: portrait):
            spacing 8
        text "Kapitel 1" size 40:
            @media (max-width: 900):
                font_size 28

label start:
    "Der Abstand hängt vom Format ab."
    return
```

- `width 400px` in einem solchen Block löst beim Layout eine Ausnahme aus. Schreibe `width 400`.
- `width` und `height` wirken nicht auf ein Element, das `xpos`, `ypos`, `xsize` und `ysize` fest gesetzt hat. Nimm dort `xalign` und `yalign`.
- Die logische Fläche ist normalerweise 1920 mal 1080. Ein kleineres Fenster ändert daran allein nichts.

## `@container`

`@container` prüft statt der ganzen Fläche den Inhaltsbereich des Elternelements. Merkmale, Attribute und Regeln sind dieselben wie bei [`@media`](#media).

```vjava
screen karte():
    fixed xsize 600 ysize 400:
        frame xalign 0.5 yalign 0.5 xsize 500 ysize 200:
            @container (max-width: 700):
                width 100%

label start:
    "Der Rahmen füllt die Breite seines Containers."
    return
```

Es gibt keine Namen für Container.

## `transition`

**Kategorie:** Bewegung | **Kontext:** Block in einem Element oder Screen | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Lässt Werte bei einem Zustandswechsel wie an einer Feder weich übergehen.

### Syntax

```text
transition:
    [stiffness <Zahl>]
    [damping <Zahl>]
    [mass <Zahl>]
    <Zustand>:
        <Eigenschaft> <Zahl>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
|---|---|---|---|---|---|
| `stiffness` | Attr | Zahl | nein | `170` | Härte der Feder. Größer heißt schneller. |
| `damping` | Attr | Zahl | nein | `26` | Dämpfung. Kleiner heißt mehr Nachschwingen. |
| `mass` | Attr | Zahl | nein | `1` | Trägheit. |
| `normal`, `hover`, `pressed`, `focused`, `disabled` | Attr (Block) | Block mit Eigenschaften | nein | keiner | Zielwerte je Zustand. Ein anderer Zustand löst eine Ausnahme aus. |
| `alpha` | Attr im Zustand | `0.0` bis `1.0` | nein | `1.0` | Deckkraft. |
| `scale` | Attr im Zustand | Zahl | nein | `1.0` | Wird berechnet, aber nicht gezeichnet. |
| `offset_x`, `offset_y` | Attr im Zustand | Zahl | nein | `0` | Wird berechnet, aber nicht gezeichnet. |

### Laufzeit-, Event- und Savegame-Verhalten

Gelten mehrere Zustände, gewinnt der erste aus `disabled`, `pressed`, `hover`, `focused`, `normal`. Ist in den Einstellungen Bewegung reduziert, schwingt die Feder nicht über. Der Zustand steht nicht im Spielstand.

### Minimalbeispiel

```vjava
screen menue():
    textbutton "Los" action "Jump(\"start\")" xpos 100 ypos 100:
        transition:
            stiffness 200
            damping 24
            normal:
                alpha 0.7
            hover:
                alpha 1.0

label start:
    "Der Knopf wird unter dem Zeiger heller."
    return
```

### Typische Fehler und Hinweise

- Sichtbar ist nur `alpha`.
- Es gibt keine Kurzform wie `transition: all 0.3s ease`.

### Siehe auch

- [`keyframes`](#keyframes)

## `keyframes`

**Kategorie:** Bewegung | **Kontext:** Block in einem Element oder Screen | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScreenItem`

### Kurzbeschreibung

Bewegt Werte über feste Zeitpunkte. Die Bewegung gilt für das Element, in dem der Block steht.

### Syntax

```text
keyframes "<Name>" [duration=<Sekunden>] [loop="<Art>"] [easing="<Kurve>"] [clock="<Uhr>"]:
    <Prozent>%:
        <Eigenschaft> <Wert>
```

### Argumente

| Name | Art | Typ/Wertebereich | Pflicht | Standardwert | Beschreibung |
|---|---|---|---|---|---|
| Name | Positional | Text | ja | keiner | Bezeichnung der Bewegung. |
| `duration` | Named | Sekunden | nein | `1.0` | Dauer eines Durchlaufs. |
| `loop` | Named | `none`, `loop`, `pingpong` | nein | `none` | Einmal, von vorn oder hin und zurück. |
| `easing` | Named | `linear`, `ease`, `cubic-bezier(a,b,c,d)` | nein | `linear` | Verlauf der Geschwindigkeit. |
| `clock` | Named | `game`, `real` | nein | `game` | Spielzeit oder echte Zeit. |
| `opacity` | Attr im Zeitpunkt | `0.0` bis `1.0` | nein | keiner | Deckkraft. Wird gezeichnet. |
| `scale`, `translate`, `translate_x`, `translate_y`, `rotate`, `color` | Attr im Zeitpunkt | Zahl; `translate` zwei Zahlen; `color` Farbe | nein | keiner | Werden gelesen, aber nicht gezeichnet. |

### Laufzeit-, Event- und Savegame-Verhalten

Läuft, solange der Screen sichtbar ist. Der Stand steht nicht im Spielstand.

### Minimalbeispiel

```vjava
screen hinweis():
    vbox xpos 100 ypos 100:
        keyframes "puls" duration=2.0 loop="pingpong" easing="ease":
            0%:
                opacity 0.3
            100%:
                opacity 1.0
        text "Bitte warten"

label start:
    "Der Hinweis pulsiert."
    return
```

### Typische Fehler und Hinweise

- Direkt im Screen gilt die Bewegung für den ganzen Screen.
- Sichtbar ist nur `opacity`.

### Siehe auch

- [`transition`](#transition)
- `stagger` unter [Gemeinsame Attribute](elements.md#gemeinsame-attribute)

## Bindungen

Eine Bindung verbindet ein Attribut mit Variablen des Spiels.

| Form | Wirkung |
|---|---|
| `bind(<Ausdruck>)` | Rechnet in jedem Bild neu. |
| `expr(<Ausdruck>)` | Rechnet einmal beim Aufbau. |
| `twoWay($<Pfad>)` | Liest und schreibt. Nur für `value` in `slider`, `input`, `checkbox`, `toggleswitch` und `selectbox`. |

Als eigene Zeile im Block geht auch `<attribut>: bind(<Ausdruck>)`, `<attribut> bind: <Ausdruck>` und `<attribut> expr: <Ausdruck>`.

| Attribut | Elemente | Ergebnis |
|---|---|---|
| `text` | `text`, `label`, `textbutton`, `button` | Text |
| `visible` | alle | Wahrheitswert |
| `enabled`, `sensitive` | alle | Wahrheitswert |
| `alpha` | alle | Zahl |
| `value` | `bar`, `vbar`, `slider` | Zahl |
| `value` | `input`, `selectbox` | Text |
| `value` | `checkbox`, `toggleswitch` | Wahrheitswert |

Andere Attribute, etwa `color` oder `xsize`, lassen sich nicht binden.

### Ausdrücke

| Baustein | Schreibweise |
|---|---|
| Variable | `$name`, bei Maps `$name.teil` |
| Zahl, Text, Wahrheitswert | `5`, `0.5`, `'Text'`, `"Text"`, `true`, `false` |
| Rechnen | `+`, `-`, `*`, `/`, `%`, Vorzeichen, Klammern |
| Vergleichen | `<`, `<=`, `>`, `>=`, `==`, `!=` |
| Verknüpfen | `&&`, `\|\|`, `!` |
| Auswahl | `<Bedingung> ? <a> : <b>` |

`+` verbindet zu Text, sobald eine Seite Text ist. Teilen durch 0 ergibt 0. Funktionsaufrufe gibt es nicht. Fehler meldet die Prüfung als [VJ-UI-101](../diagnostics-and-lints.md).

```vjava
default leben = 80
default hinweise = true

screen hud():
    vbox xpos 40 ypos 40 spacing 8:
        text bind("Leben: " + $leben)
        bar value bind($leben) range 100
        text "Vorsicht!" color "#f85149":
            visible: bind($leben < 30 && $hinweise)
        checkbox "Hinweise" value twoWay($hinweise)

label start:
    $ leben = 20
    "Jetzt erscheint die Warnung."
    return
```

## Differenzmatrix zu CSS

| CSS-Merkmal | Unterstützt | Abweichung oder nicht unterstützt |
|---|---|---|
| Stylesheets, Selektoren, Klassen | nein | Styles stehen direkt am Element. |
| Vererbung von Schrift und Farbe | nein | Nur Tokens gelten auch für Kinder. |
| `var()` und eigene Eigenschaften | teilweise | Nur in den genannten Attributen. Ersatzwert ohne Klammern. |
| `:hover`, `:focus`, `:focus-visible`, `:checked` | teilweise | Nur vier Attribute. Der spätere Block gewinnt. |
| `:invalid` | teilweise | Ausgelöst durch die Prüfung eines Textfelds oder aus Java. |
| `:active`, `:disabled`, `:nth-child`, `::before`, `::after` | nein | Für gedrückt und gesperrt gibt es Zustände in `transition`. |
| `calc()`, `min()`, `max()`, `clamp()` | teilweise | Nur für Breite und Höhe. |
| `px`, `%`, `vw`, `vh`, `rem` | teilweise | Nur für Breite und Höhe. `cssgrid` kennt `px` und `%`. `rem` ist immer 16. |
| `em`, `ch`, `pt`, `cm`, `vmin`, `vmax` | nein | keine |
| Hex-Farben | ja | keine |
| Farbnamen, `rgb()`, `hsl()` | nein | keine |
| Farbverläufe, Hintergrundbilder | nein | `background` nimmt nur eine Farbe. |
| `border` | teilweise | Eine Farbe und eine Breite für alle Seiten. |
| `border-radius` | teilweise | `corner_radius`, ein Wert für alle Ecken. |
| `box-shadow`, `filter`, `backdrop-filter` | nein | keine |
| `text-shadow` | teilweise | `drop_shadow` mit festem Versatz und fester Farbe. |
| `opacity` | ja | Heißt `alpha`, in `keyframes` `opacity`. |
| `margin` | nein | Nimm `spacing`, `gap` oder `padding`. |
| `padding` | teilweise | Reihenfolge ist links, oben, rechts, unten. Drei Werte gehen nicht. |
| `position: absolute` | teilweise | `xpos`, `ypos`, `xalign`, `yalign` in `fixed`. |
| `position: sticky` | nein | keine |
| `z-index` | ja | Nur unter Geschwistern. Für Screens gilt `zorder`. |
| `overflow` | teilweise | Nur `viewport` und `vpgrid` schneiden ab und rollen. |
| `display: none` | teilweise | `visible` mit `bind`, `expr` oder `@media`. Das Element braucht dann keinen Platz. |
| `aspect-ratio` | ja | keine |
| `min-width`, `max-width` | nein | Nimm `min()`, `max()` oder `clamp()`. |
| Flexbox | teilweise | Kein `order`, kein `baseline`, keine automatischen Außenabstände. Abstände nur als Zahl. |
| Grid | teilweise | Keine benannten Linien, kein `dense`, Kinder immer gestreckt. `min-content` und `max-content` wie `auto`. |
| `@media` | teilweise | Nur Größe, Format und Verhältnis. Nur im Element. Kein `or`, kein `not`. |
| `@container` | teilweise | Nur das direkte Elternelement, keine Namen. |
| `@supports`, `@font-face`, `@import` | nein | keine |
| `transition` | teilweise | Federmodell statt Dauer. Sichtbar ist nur `alpha`. |
| `@keyframes` | teilweise | Eigener Block `keyframes`. Sichtbar ist nur `opacity`. |
| `transform` | nein | `scale` und `translate` werden gelesen, aber nicht gezeichnet. |
| `direction: rtl` | teilweise | Automatisch bei den Sprachen `ar`, `he`, `iw`, `fa`, `ur`, `ps`, `sd`, `ug`, `yi`, `dv` und `ckb`. |
| `cursor` | nein | keine |

## Siehe auch

- [UI-Elemente](elements.md)
- [UI und Themes bauen](../../how-to/build-ui-and-themes.md)
