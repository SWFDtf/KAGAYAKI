# UI und Themes bauen

Du willst eigene Menüs, eine Statusanzeige und ein einheitliches Aussehen für dein Spiel. Diese Anleitung setzt voraus, dass du ein Projekt mit einem `label start:` hast. Alle Attribute stehen in der [Referenz der UI-Elemente](../reference/ui/elements.md).

## Rezept 1: Startbildschirm und Hauptmenü

Aufgabe: Beim Start soll dein Titel erscheinen, danach dein eigenes Hauptmenü.

1. Lege den Ladebildschirm mit [`startup`](../reference/ui/elements.md#startup) an.
2. Baue einen Screen `template_main_menu` mit `modal true` und `zorder 400`.

```vjava
startup:
    title = "Nachtzug"
    subtitle = "Eine kurze Geschichte"
    background = "#101820"
    min_duration = 2.0

screen template_main_menu():
    modal true
    zorder 400
    frame background "#101820" xpos 0 ypos 0 xsize 100% ysize 100%
    vbox xalign 0.5 yalign 0.5 spacing 16:
        text "Nachtzug" size 64
        textbutton "Neues Spiel" action "Jump(\"start\")" xsize 320
        textbutton "Laden" action "ShowMenu(\"save_load\")" xsize 320
        textbutton "Einstellungen" action "ShowMenu(\"preferences\")" xsize 320
        textbutton "Beenden" action "Quit()" xsize 320

label start:
    "Der Zug fährt an."
    return
```

3. Schalte das Menü in `project.vjava.json` ein:

```json
{
  "useCustomMainMenuScreen": true,
  "customMainMenuScreenName": "template_main_menu"
}
```

Escape öffnet im laufenden Spiel weiterhin das eingebaute Hauptmenü.

## Rezept 2: Theme mit Umschalter

Aufgabe: Farben stehen an einer Stelle, und man kann zwischen hell und dunkel wechseln.

```vjava
config:
    theme = "dunkel"
    overlay_screen = "titelleiste"

theme basis:
    --rand = "8"
    --abstand = "12"

theme dunkel extends basis:
    --flaeche = "#161822"
    --schrift = "#f0f6fc"

theme hell extends basis:
    --flaeche = "#ffffff"
    --schrift = "#0f172a"

screen titelleiste():
    frame background "var(--flaeche)" corner_radius "var(--rand)" padding 16 xpos 40 ypos 40 xsize 520 ysize 90:
        hbox spacing "var(--abstand)":
            text "Nachtzug" color "var(--schrift)"
            textbutton "Hell" action "SetTheme(\"hell\")"
            textbutton "Dunkel" action "SetTheme(\"dunkel\")"

label start:
    "Wechsle das Theme mit den Knöpfen."
    return
```

Die Wahl steht nicht im Spielstand. Nach dem nächsten Start gilt wieder der Wert aus `config`. Die eingebauten Screens ändern sich durch dein Theme nicht.

## Rezept 3: HUD mit Bindung

Aufgabe: Eine Statusanzeige (HUD) zeigt laufend Leben und Gold.

```vjava
config:
    overlay_screen = "hud"

default leben = 80
default gold = 5

screen hud():
    frame xpos 40 ypos 40 xsize 360 ysize 150 padding 16 background "#161822d9":
        vbox spacing 8:
            text bind("Leben: " + $leben)
            bar value bind($leben) range 100 color "#3fb950"
            text bind("Gold: " + $gold)
    text "Du brauchst Hilfe!" color "#f85149" xpos 40 ypos 210:
        visible: bind($leben < 30)

label start:
    "Alles gut."
    $ leben = 20
    $ gold = 12
    "Die Anzeige hat sich geändert."
    return
```

`overlay_screen` zeigt den Screen nur, solange gespielt wird. Nenne ihn `persistent_hud`, wenn er immer da sein soll.

## Rezept 4: Einstellungen für dein Spiel

Aufgabe: Eigene Optionen, die im Spielstand landen.

```vjava
config:
    overlay_screen = "hud"

default schwere = "Normal"
default hinweise = true
default tempo = 50

screen hud():
    textbutton "Optionen" action "ShowMenu(\"optionen\")" xpos 1700 ypos 40

screen optionen():
    modal true
    zorder 400
    window "Optionen" xalign 0.5 yalign 0.5 xsize 560 ysize 420 padding 20:
        vbox spacing 16:
            selectbox options "Leicht, Normal, Schwer" value twoWay($schwere)
            checkbox "Hinweise zeigen" value twoWay($hinweise)
            text bind("Tempo: " + $tempo)
            slider value twoWay($tempo) range 100 step 5
            textbutton "Fertig" action "Hide(\"optionen\")"

label start:
    "Öffne die Optionen oben rechts."
    if hinweise:
        "Tipp: Du kannst Hinweise abschalten."
    return
```

Lautstärke und Textgröße gehören in den eingebauten Screen `preferences`. Öffne ihn mit `ShowMenu("preferences")`.

## Rezept 5: Responsives Layout

Aufgabe: Das Menü steht im Querformat nebeneinander und im Hochformat untereinander.

```vjava
config:
    overlay_screen = "auswahl"

screen auswahl():
    flexbox xalign 0.5 yalign 0.1 xsize 90% ysize 60% gap 16 align_items stretch:
        @media (orientation: portrait):
            direction column
        frame flex 1 padding 16:
            text "Dorf"
        frame flex 1 padding 16:
            text "Wald"
        frame flex 1 padding 16:
            text "Hafen"

label start:
    "Drei Orte zur Wahl."
    return
```

`@media` prüft die logische Fläche und nicht das Fenster. Alle Merkmale stehen unter [`@media`](../reference/ui/styling-and-css-support.md#media).

## Rezept 6: Eigenes Zeichnen mit draw

Aufgabe: Eine kleine Karte, die kein fertiges Element darstellen kann.

Lege im Projekt die Datei `Karte.java` an:

```java
import de.swfdtf.game.*;

public class Karte {
    @Draw("minikarte")
    public void zeichne(GameCanvas c) {
        c.rect(0, 0, c.width(), c.height(), "#161822");
        c.line(0, c.height() / 2, c.width(), c.height() / 2, 4, "#2e334a");
        c.rect(c.width() / 2 - 6, c.height() / 2 - 6, 12, 12, "#f0883e");
        c.text("Bahnhof", 12, 36, "#f0f6fc");
    }
}
```

Binde sie im Skript ein:

<!-- verify: skip Das Beispiel braucht die Datei Karte.java aus dem Schritt davor. -->
```vjava
@Java import {Karte}

screen persistent_hud():
    draw "minikarte" xpos 1500 ypos 60 xsize 360 ysize 240

label start:
    "Oben rechts steht die Karte."
    return
```

- `x` und `y` zählen ab der linken oberen Ecke der Zeichenfläche. Bei `text` ist `y` die Grundlinie der Schrift.
- `mouseX`, `mouseY`, `clicked` und `pressed` lesen Eingaben. `pressed` kennt `left`, `right`, `up`, `down`, `confirm` und `cancel`.
- Die Methode läuft in jedem Bild. Rechne dort nichts Aufwendiges.

## Troubleshooting

| Problem | Ursache | Lösung |
|---|---|---|
| Der Text zeigt immer den alten Wert. | `[variable]` wird nur beim Aufbau eingesetzt. | `text bind("Gold: " + $gold)` |
| Der Balken bewegt sich nicht. | `VariableValue` wird nur beim Aufbau gelesen. | `bar value bind($leben) range 100` |
| `if` im Screen reagiert nicht. | Bedingungen gelten nur beim Aufbau. | `visible: bind(<Ausdruck>)` |
| `visible false` versteckt nichts. | Feste Werte wirken hier nicht. | `visible expr: false` oder `bind` |
| Elemente liegen übereinander. | Kinder von `frame`, `window` und dem Screen werden nicht gestapelt. | Eine `vbox` oder `hbox` dazwischen |
| Der Knopf tut nichts. | Die Action ist falsch geschrieben. Es gibt keine Meldung. | Mit der [Liste der Actions](../reference/ui/elements.md#actions) vergleichen |
| Das Menü reagiert, aber die Auswahl darunter auch. | Der modale Screen liegt zu tief. | `zorder 400` setzen |
| Beim Tippen wird gespeichert. | Das Textfeld steht in einem nicht modalen Screen. | `modal true` setzen |
| `spacing 8px` ergibt keinen Abstand. | Dieses Attribut nimmt nur Zahlen. | `spacing 8` |
| Eine `flexbox` in einer `vbox` fehlt. | Der Doppelpunkt am Zeilenende fehlt. | `flexbox:` mit eingerückten Kindern |
| Das Theme ändert nichts. | Das Attribut kennt kein `var()`, oder der Name ist falsch. | [Tabelle der Style-Attribute](../reference/ui/styling-and-css-support.md#style-attribute) prüfen |
| Im Browser fehlt ein Element. | Der Web-Export kennt nur einen Teil. | [Unterschiede im Browser](../reference/ui/elements.md#unterschiede-im-browser) prüfen |

## Siehe auch

- [Styling und CSS-Unterstützung](../reference/ui/styling-and-css-support.md)
- [Eingabe und Fokus](../reference/ui/input-and-focus.md)
- [Rezepte für das Gameplay](gameplay-recipes.md)
