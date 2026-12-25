# Eingabe und Fokus

Diese Seite nennt alle Tasten und Knöpfe je Situation und erklärt, welches [UI-Element](elements.md) eine Eingabe bekommt. „Fokus“ heißt: Ein Element ist ausgewählt und reagiert auf Tastatur oder Gamepad.

## Wer die Eingabe bekommt

```mermaid
flowchart TD
    A[Eingabe] --> B{Esc?}
    B -- ja --> C[Obersten modalen Screen schließen<br>oder Hauptmenü öffnen]
    B -- nein --> D[Screens von oben nach unten]
    D --> E[key-Zeilen des Screens]
    E --> F[Element mit Fokus oder unter dem Zeiger]
    F --> G{Screen modal?}
    G -- ja --> H[Screens darunter bekommen nichts]
    G -- nein --> D
```

- Screens werden nach `zorder` von oben nach unten gefragt.
- Beim ersten Screen mit `modal true` ist Schluss. Alles darunter bekommt keine Eingabe.
- Eine [`key`](elements.md#key)-Zeile wirkt vor den Elementen, auch während jemand in ein Textfeld tippt.
- Die Spieltasten unten wirken auch, wenn ein Textfeld in einem **nicht** modalen Screen den Fokus hat. Setze Textfelder deshalb in modale Screens.

## Tastatur im Spiel

### Änderbare Tasten

Diese Tasten ändert man im Screen `controls`. Ist eine Taste schon vergeben, tauschen die beiden Aktionen ihre Tasten. Escape bricht die Eingabe ab. Kombinationen mit Umschalt, Strg oder Alt sind nicht möglich. Die Änderungen werden nicht gespeichert und gelten nur bis zum Ende des Programms.

| Aktion | Standardtaste | Wirkung |
|---|---|---|
| `Advance` | Leertaste | Weiter im Dialog. Enter wirkt zusätzlich, solange die Leertaste eingestellt ist. |
| `QuickSave` | S | Schnell speichern. |
| `QuickLoad` | L | Schnell laden. |
| `Auto` | A | Automatisch weiter. |
| `Skip` | Strg links | Text überspringen. |
| `History` | H | Textverlauf öffnen. |
| `Rollback` | Bild auf | Einen Schritt zurück. |
| `RollForward` | Bild ab | Einen Schritt vor. |
| `SelfVoicing` | V | Sprachausgabe ein und aus. |
| `Up` | W | Nach oben oder vorwärts. |
| `Down` | Pfeil ab | Nach unten oder zurück. |
| `Left` | Pfeil links | Nach links. |
| `Right` | D | Nach rechts. |
| `Jump` | Pfeil auf | Springen in 2D. |
| `Interact` | E | Benutzen. |
| `Camera` | T | Kamera wechseln. |

Bei der Bewegung von Figuren in 2D wirken zusätzlich S für unten, A für links und Pfeil rechts für rechts, solange `QuickSave`, `Auto` und `Right` ihre Standardtaste haben. Gesprungen wird in 2D auch mit der Taste von `Up` und mit der Leertaste.

Läuft gerade eine Steuerung mit W, A, S und D, dann lösen S, A, L und D keine Kurzbefehle aus.

### Feste Tasten

| Taste | Situation | Wirkung |
|---|---|---|
| Esc | Modaler Screen offen | Schließt den obersten modalen Screen. |
| Esc | Im Spiel | Öffnet das eingebaute Hauptmenü. |
| B | Dialogzeile sichtbar | Merkt die Zeile als Zitat. |
| Umschalt+B | Im Spiel | Öffnet den Editor für Sprechblasen. |
| F9 | Im Spiel | Zeigt Kollisionsflächen. |
| Umschalt+F7 | Überall | Zeigt den sicheren Bildbereich. |
| Umschalt | 3D-Bühne | Rennen. |
| Leertaste | 3D-Bühne | Springen. |
| E und Q | 3D-Bühne mit passender Steuerung | Steigen und sinken oder drehen. |

### Nur im Studio

| Taste | Wirkung |
|---|---|
| Umschalt+R | Projekt neu laden |
| D | Live-Regie |
| Umschalt+I | Style-Inspektor ein und aus |
| Umschalt+C | Koordinaten auf der Bühne ablesen, ein und aus |
| Umschalt+O | Konsole ein und aus. Esc schließt sie. |
| F4 | Kamerawerte der 3D-Bühne. C kopiert die Pose. |

## Tastatur in Screens

| Taste | Wirkung |
|---|---|
| Tab | Nächstes Element in der Reihenfolge der Datei |
| Umschalt+Tab | Voriges Element |
| Pfeiltasten | Nächstes Element in dieser Richtung. Am Rand geht es auf der anderen Seite weiter. |
| Strg+Tab | Nächster Reiter im ersten [`tabpanel`](elements.md#tabpanel) |
| Strg+Umschalt+Tab | Voriger Reiter |

| Element mit Fokus | Tasten |
|---|---|
| `textbutton`, `button`, `imagebutton`, `hotspot` | Enter, Enter im Ziffernblock und Leertaste lösen aus. |
| `checkbox`, `toggleswitch` | Enter, Enter im Ziffernblock und Leertaste schalten um. |
| `slider` | Pfeil links und rechts ändern den Wert um `step` oder um 5 Prozent der Spanne. |
| `selectbox` | Leertaste und Enter klappen auf und zu. Pfeil auf und ab wählen. Esc klappt zu. |
| `input` | Pfeil links und rechts, Pos1, Ende, Rücktaste und Entf bearbeiten. Enter löst `action` aus. |
| Eingebaute Galerie | Pfeil links und rechts zeigen Varianten. |

## Maus

| Eingabe | Wirkung |
|---|---|
| Linke Taste | Knöpfe lösen beim Loslassen über dem Knopf aus. Regler, Felder, Kästchen und Listen bekommen dabei auch den Fokus. |
| Mausrad | Rollt `viewport` (48 Pixel je Schritt) und `vpgrid` (64 Pixel je Schritt). |
| Ziehen in `viewport` | Rollt den Inhalt mit Nachlauf. |
| Ziehen eines `drag` | Bewegt das Element. Die rechte Taste bricht ab. |
| Zeiger 0,4 Sekunden über einem Element | Zeigt den `tooltip`. |

Der Screen `controls` nennt weitere Mausfunktionen: rechte Taste für das Schnellmenü, mittlere Taste zum Ausblenden der Oberfläche und Mausrad zum Zurückblättern. Sie sind im Spiel nicht umgesetzt.

## Gamepad

### Im Spiel

| Knopf (Xbox-Name) | Wirkung |
|---|---|
| A | Weiter im Dialog |
| X | Automatisch weiter. Auf der 3D-Bühne wie A. |
| Y | Textverlauf |
| RB | Schnell speichern |
| LB | Schnell laden |
| View (Back) | Speichern und Laden |
| Start | Hauptmenü |
| Linken Stick drücken | Auf der 3D-Bühne zwischen Laufen und Bedienen der Oberfläche wechseln |
| B | Verlässt diesen Bedienmodus |

Die Tabelle im Screen `controls` nennt für X, Y, LB und RB andere Funktionen. Es gilt die Tabelle hier.

### In Menüs

| Knopf | Wirkung |
|---|---|
| Steuerkreuz, linker Stick | Fokus bewegen. Beim Halten erste Wiederholung nach 0,4 Sekunden, dann alle 0,12 Sekunden. |
| A | Löst das Element mit Fokus aus, wie Enter. |
| B | Schließt den obersten modalen Screen, aber nicht `main_menu`. Ohne modalen Screen geht der Fokus weg. |
| Rechter Stick | Rollt den ersten sichtbaren `viewport`. |

Solange das Gamepad das zuletzt benutzte Gerät ist, zeigt der Screen `gamepad_hint` passende Hinweise.

## Fokusregeln

- Fokus bekommen: `textbutton`, `button`, `imagebutton`, `slider`, `input`, `selectbox`, `checkbox`, `toggleswitch`, `hotspot`, `drag` und die Köpfe von `tabpanel`.
- Das Element muss sichtbar und bedienbar sein.
- Der Fokus geht in den obersten erlaubten Screen, der solche Elemente hat.
- Beim Öffnen eines Screens hat nichts den Fokus. Erst Tab, eine Pfeiltaste oder das Gamepad setzt ihn.
- Ein modaler Screen merkt sich den alten Fokus und stellt ihn beim Schließen wieder her.
- `:focus-visible` gilt nur nach Tastatur oder Gamepad. Ein Mausklick beendet diesen Zustand.
- Eine eigene Reihenfolge für Tab gibt es nur in Java. In `.vjava` zählt die Reihenfolge der Zeilen.

## Attribute für Eingabe

| Attribut | Wirkung |
|---|---|
| [`action`](elements.md#actions) | Was beim Auslösen passiert |
| `sensitive`, `enabled` | Sperrt das Element. Es bekommt dann keinen Fokus. |
| `visible` mit `bind` | Blendet aus. Das Element bekommt dann keinen Fokus. |
| `tooltip` | Hinweis und Name für die Sprachausgabe |
| `modal` am Screen | Sperrt alles darunter |
| `zorder` am Screen | Reihenfolge der Eingabe |

```vjava
default schluessel = false

screen tuer():
    modal true
    zorder 400
    vbox xalign 0.5 yalign 0.5 spacing 12:
        textbutton "Aufschließen" action "Jump(\"offen\")" tooltip "Braucht den Schlüssel":
            enabled: bind($schluessel)
        textbutton "Zurück" action "Hide(\"tuer\")"

screen hud():
    key K_M action "ShowMenu(\"tuer\")"

config:
    overlay_screen = "hud"

label start:
    "Drücke M."
    return

label offen:
    "Die Tür geht auf."
    return
```

## Tasten in Texten anzeigen

`{action:<Name>}` und `{btn:<Name>}` zeigen die Taste zum gerade benutzten Gerät. Das geht in `text` und in Dialogen. Bekannt sind die Namen der änderbaren Tasten sowie `Cancel`, `Save`, `Menu`, `MenuMode` und `interact`. Mit `interact` erscheint am Gamepad der Knopf A und an der Tastatur E. Für einen unbekannten Namen erscheint er in eckigen Klammern.

```vjava
config:
    overlay_screen = "hilfe"

screen hilfe():
    text "{action:Interact} Benutzen" xpos 40 ypos 40

label start:
    "Drücke {action:Advance}, um weiterzulesen."
    return
```

## Touch

- Auf dem Desktop kommt eine Berührung als Mausklick an. Ziehen rollt einen `viewport`.
- Für die 3D-Bühne nimmt die Engine Berührungen getrennt an. Das nutzt der Web-Export.
- Die Java-Klassen `VirtualTouchOverlay` und `OnScreenVirtualKeyboard` sind im Spiel nicht angeschlossen. Es gibt also keine eingebaute Bildschirmtastatur.
- Die Einstellung für Touch-Steuerung in den Vorgaben hat keine Wirkung.

Was im Browser anders ist, steht unter [Unterschiede im Browser](elements.md#unterschiede-im-browser).

## Barrierefreiheit

| Funktion | Verhalten |
|---|---|
| Sprachausgabe (V) | Sagt beim Fokus die Art, den Namen und „deaktiviert“ an. Der Name kommt aus `text`, der Beschriftung oder `placeholder`, sonst aus `tooltip`, sonst aus `id`. |
| Textgröße | Einstellung von 0,75 bis 1,75 |
| Schrift | Kontrastreiche Schrift für Menschen mit Leseschwäche |
| Farbsehen | `none`, `protanopia`, `deuteranopia`, `tritanopia` |
| Weniger Bewegung | Federn in [`transition`](styling-and-css-support.md#transition) schwingen nicht über. |

Tipps für eigene Screens:

- Gib `imagebutton` und `hotspot` immer einen `tooltip`.
- Zeige den Fokus mit `:focus-visible:` deutlich an.
- Nutze Farbe nie als einziges Zeichen.

Einhandmodus, Schaltersteuerung, Bildschirmlupe und Mauszeiger am Gamepad gibt es nur als Java-Klassen. Das Spiel startet sie nicht.

## Bekannte Lücken

Diese Einstellungen gibt es in den Vorgaben, aber das Spiel liest sie nicht: Verhalten der rechten Maustaste, Zurückblättern mit dem Mausrad, Zifferntasten für Auswahlen, Touch-Steuerung, Mauszeiger am Gamepad ausblenden und Kamera senkrecht umkehren.

## Siehe auch

- [UI-Elemente](elements.md)
- [Eingabe, Körper und Tilemap](../statements/eingabe-koerper-tilemap.md)
- [Grenzen der Plattformen](../../explanation/platform-constraints.md)
