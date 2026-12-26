# 3D-Bühne

Diese Seite beschreibt alle 3D-Deklarationen und 3D-Anweisungen von vJava, die Steuerung der begehbaren Welt und die Einstellungen `world3d.*`. Die 3D-Bühne liegt hinter der Oberfläche: Dialoge, Menüs und Screens stehen immer davor.

## Grundlagen der 3D-Bühne

### Einheiten und Achsen

| Größe | Regel |
| :--- | :--- |
| Länge | Meter |
| Achsen | `+Y` ist oben. Die Kamera blickt bei Drehung 0 nach `-Z`. Die Vorderseite eines Modells zeigt nach `+Z`, wie bei glTF üblich. |
| Winkel | Grad. Positive Drehung um Y dreht nach links. |
| Drehreihenfolge | erst Z, dann X, dann Y (jeweils um die Achsen des Objekts) |
| Position eines Objekts | Mitte der Grundfläche, also der Fußpunkt |
| Zeit | Sekunden |
| Farbe | `"#rrggbb"` in Anführungszeichen |

### Werte in Anweisungen

- Ein Zahlenwert ist genau ein Wort. Variablen sind erlaubt: `spawn3d k cube at x 0 -2`.
- Ein Ausdruck mit Leerzeichen gehört in Klammern: `spawn3d k cube at x (y * 2) -1`.
- Farben stehen in Anführungszeichen. Ohne sie beginnt bei `#` ein Kommentar.
- In `object3d` und bei `floor` sind nur feste Werte erlaubt, keine Variablen.
- `material3d` nimmt `roughness` und `metallic` nur als feste Zahl, `fog3d` ebenso `falloff`. Auch `wasd3d_init` nimmt nur feste Zahlen.

### Startwerte der Bühne

`scene3d` und ein neues Spiel stellen diese Werte her:

| Wert | Startwert |
| :--- | :--- |
| Kameraposition | `0 1.7 5` |
| Kamerablick | geradeaus nach `-Z` |
| Senkrechter Öffnungswinkel | 70 Grad |
| Sonne | Richtung `-0.4 -1 -0.3`, Farbe `#fff4e0`, Stärke 1, Schatten an |
| Umgebungslicht | `#505868` |
| Himmel | `#87a8d0`, kein Bild |
| Nebel | Farbe `#87a8d0`, Dichte 0 (aus) |
| Bloom | aus |

### Eingebaute Körper

Diese Vorlagen brauchen kein `object3d`. Alle sind weiß, fest und unbeweglich.

| Name | Form | Maße |
| :--- | :--- | :--- |
| `cube` | Quader | 1 x 1 x 1 |
| `sphere` | Kugel | Durchmesser 1 |
| `cylinder` | Zylinder | Durchmesser 1, Höhe 1 |
| `plane` | waagerechte Fläche | 1 x 1 |

Ein Modellpfad geht ebenfalls direkt, etwa `spawn3d "modelle/sarg.glb" at 0 0 0`. Als Modellpfad zählt jeder Name mit `/` oder mit der Endung `.glb`, `.gltf` oder `.obj`.

### Eingebaute Figur `@figure`

`@figure` braucht keine Datei. Sie ist knapp 1,8 m hoch, ihre Füße stehen im Ursprung und sie blickt bei Drehung 0 nach `+Z`, also zur Startkamera. Sie hat die Animationen `idle` (läuft von Anfang an) und `walk`. Du kannst sie platzieren wie jede Vorlage: `spawn3d wache @figure at 2 0 -3`.

### Eingebaute Räume

| Name | Inhalt | ids der Objekte |
| :--- | :--- | :--- |
| `hall` | Boden 12 x 20 m, vier Säulen (Durchmesser 0,8 m, Höhe 4 m) | `hall`, `hall_pillar1`, `hall_pillar2`, `hall_pillar3`, `hall_pillar4` |
| `courtyard` | Boden 16 x 16 m, drei Mauern (Höhe 3 m) hinten, links und rechts | `courtyard`, `courtyard_wall1`, `courtyard_wall2`, `courtyard_wall3` |
| `arena` | Boden 30 x 30 m | `arena` |
| `default` | Boden 10 x 10 m | `default` |
| `empty` | nichts | keine |

Der Boden trägt immer den Raumnamen als id. So färbst du ihn: `material3d courtyard tint "#dceeff"`.

### Modelle, Bilder und Animationen

- Gezeichnet werden `.glb`, `.gltf` und einfache `.obj`. Zu `.obj` wird eine `.mtl` mit `Kd` und `map_Kd` gelesen, falls sie da ist.
- Pfade werden der Reihe nach gesucht: relativ zum Projekt, in `assets/`, in `assets/images/`, in `assets/models/`.
- `.glb` und `.gltf` spielen Skelettanimationen und starre Knotenanimationen in Schleife, mit den Verfahren `LINEAR`, `STEP` und `CUBICSPLINE`.
- Beim Wechsel der Animation wird 0,25 s überblendet. Der Schatten folgt der Haltung.
- Ein unbekannter Animationsname wird einmal gemeldet (mit den vorhandenen Namen). Das Modell zeigt dann die Ruhehaltung.
- Morph-Targets (Formänderungen des Netzes) werden nicht abgespielt.
- Ein Teilnetz darf höchstens 64 Gelenke bewegen. Sonst wird gewarnt und es bleibt starr.
- Fehlt ein Modell oder Bild beim Zeichnen, steht eine Warnung im Protokoll. Das Spiel läuft weiter.

### Objekte im Skript lesen und ändern

Ein platziertes Objekt ist unter seiner id lesbar. Eine Variable gleichen Namens hat Vorrang.

| Eigenschaft | Lesen | Setzen mit `$` | Bedeutung |
| :--- | :--- | :--- | :--- |
| `x`, `y`, `z` | ja | ja | Position |
| `position.x`, `position.y`, `position.z` | ja | ja | Position |
| `rotation.x`, `rotation.y`, `rotation.z` | ja | ja | Drehung in Grad |
| `scale` | ja | ja | Skalierung zusätzlich zur Vorlage |
| `visible` | ja | ja | Sichtbarkeit |
| `color` | ja | ja | Farbton, leer ohne eigene Farbe |
| `animation` | ja | ja | laufende Animation, leer ohne |

```vjava
label start:
    scene3d courtyard
    spawn3d kiste cube at 0 0 -3
    $ kiste.y = 1.0
    $ kiste.scale += 0.5
    $ kiste.rotation.y = 45
    if kiste.position.y > 0.5 && kiste.visible:
        "Die Kiste schwebt."
    "Fertig."
```

- Ein Setzen mit `$` beendet einen laufenden Übergang derselben Eigenschaft.
- Eine unbekannte Eigenschaft meldet `Unknown 3D property '…' of '…'`.
- Kommt die id irgendwo im Projekt in einem `spawn3d` vor, ist aber gerade nicht platziert, bricht der Zugriff mit `Unknown 3D id '…' (not placed)` ab.
- In Ausdrücken innerhalb von `screen` sind Objekte nicht lesbar. Kopiere den Wert vorher in eine Variable.

### Variablen der 3D-Welt

| Variable | Wer schreibt | Bedeutung |
| :--- | :--- | :--- |
| `world3d_target` | die Laufzeit, in jedem Bild | id des Objekts, das `E` jetzt auslösen würde, sonst leer |
| `scene3d.wasd.speed` | `wasd3d_init` | Laufgeschwindigkeit in m/s. Werte über 0 gehen `world3d.speed` vor. |
| `scene3d.wasd.fov` | `wasd3d_init` | zuletzt gesetzter Öffnungswinkel. Die Variable selbst zu ändern dreht nichts an der Kamera. |

### Hot-Reload

Mit `--studio` werden geänderte, neue und gelöschte Modelle, Texturen und ihre Nebendateien etwa zweimal je Sekunde erkannt und neu geladen. Wenn du eine `.vjava`-Datei mit `object3d` oder `room3d` speicherst, werden die Skripte neu geladen und der Spielstand bleibt.

Ein gezeigter Raum wird neu aufgebaut, wenn sich sein Block geändert hat. Seine Objekte stehen dann wieder wie beschrieben. Auch eingefügte Zeilen über dem Block zählen als Änderung. Kamera und Objekte außerhalb des Raums bleiben.

## `object3d`

**Kategorie:** 3D-Bühne | **Kontext:** oberste Ebene | **Visual-Graph-Support:** Nein | **AST-Knoten:** `Object3DDecl`

### Kurzbeschreibung

Deklariert eine Vorlage für 3D-Objekte: Form, Aussehen und Verhalten. Mit `spawn3d` platzierst du sie beliebig oft.

### Syntax

```text
object3d <name>:
    <form>
    [texture "<bild>"]
    [color "<#rrggbb>"]
    [repeat <zahl>]
    [scale <zahl>]
    [solid true|false]
    [dynamic true|false]
    [mass <zahl>]
    [animation "<name>"]
    [on_click jump <label>]
```

Der Name besteht aus Buchstaben, Ziffern und `_` und beginnt nicht mit einer Ziffer. Der Block braucht mindestens eine Zeile.

### Argumente

Form (höchstens eine, ohne Angabe entsteht `box 1 1 1`):

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `mesh` | Eigenschaft | Pfad (`.glb`, `.gltf`, `.obj`) | Nein | keiner | Modell aus einer Datei |
| `box` | Eigenschaft | 3 Zahlen | Nein | `1 1 1` | Quader: Breite, Höhe, Tiefe |
| `sphere` | Eigenschaft | 1 Zahl | Nein | keiner | Kugel: Durchmesser |
| `cylinder` | Eigenschaft | 2 Zahlen | Nein | keiner | Zylinder: Durchmesser, Höhe |
| `plane` | Eigenschaft | 2 Zahlen | Nein | keiner | waagerechte Fläche: Breite, Tiefe |
| `billboard` | Eigenschaft | 2 Zahlen | Nein | keiner | aufrechtes Bild: Breite, Höhe. Es dreht sich um die Hochachse zur Kamera. |

Aussehen und Verhalten:

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `texture` | Eigenschaft | Bildpfad | Nein | leer | Bild auf der Oberfläche. Bei `mesh` ersetzt es die Bilder des Modells. |
| `color` | Eigenschaft | `"#rrggbb"` | Nein | `#ffffff` | Farbton, wird mit dem Bild multipliziert |
| `repeat` | Eigenschaft | Zahl über 0 | Nein | `1` | Wiederholungen des Bildes je Meter bei Grundkörpern. Bei `mesh` streckt der Wert die Bildkoordinaten. Bei `billboard` wirkt er nicht. Werte bis 0 zählen als 1. |
| `scale` | Eigenschaft | Zahl | Nein | `1` | Skalierung. Mit 0 wird nichts gezeichnet und nichts blockiert. |
| `solid` | Eigenschaft | `true`, `false` | Nein | `true` | blockiert die Figur und andere Körper |
| `dynamic` | Eigenschaft | `true`, `false` | Nein | `false` | wird von der Physik bewegt. Braucht `solid true` und `world3d.physics = on`. |
| `mass` | Eigenschaft | Zahl | Nein | `1` | Masse für die Physik. Unter 0,01 zählt sie als 0,01. |
| `animation` | Eigenschaft | Name | Nein | leer | Animation, die beim Platzieren läuft |
| `on_click` | Eigenschaft | `jump <label>` | Nein | keiner | macht das Objekt anklickbar und springt zum Label |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt:** Die Vorlage wird beim Laden des Projekts registriert. Eine eigene Vorlage mit dem Namen eines eingebauten Körpers ersetzt diesen.
- **Nebeneffekte:** `on_click` wirkt nur beim Erkunden, siehe [`explore3d`](#explore3d). Eine gleichnamige Animation des Modells läuft in Schleife.
- **Persistenz im Savegame:** Vorlagen gehören zum Projekt und stehen nicht im Spielstand. Platzierte Objekte werden mit dem Vorlagennamen gespeichert.

### Minimalbeispiel

```vjava
object3d truhe:
    box 1.2 0.7 0.6
    color "#885533"
    on_click jump truhe_auf

label start:
    scene3d courtyard
    spawn3d truhe at 0 0 -2
    "Vor dir steht eine Truhe."
    explore3d

label truhe_auf:
    "Die Truhe ist leer."
    explore3d
```

### Typische Fehler und Hinweise

- Zwei Formen in einem Block melden `'object3d …' has more than one shape`.
- Ein falscher Name in der Zeile meldet `Unknown property in 'object3d': …`.
- `solid true` heißt nicht, dass das Objekt anklickbar ist. Dafür brauchst du `on_click` oder `@OnClick` in eingebettetem Java.
- Ein Objekt mit `solid false` und ohne Klickziel ist reine Zierde. Es blockiert nicht und bewegt sich auch mit `dynamic true` nicht.
- Bei einem `billboard` wird das Bild einmal ganz gezeigt. Durchsichtige Stellen (Deckkraft unter 50 %) bleiben frei. Beim Begehen zählt es als runder Körper.
- Der Linter meldet fehlende Dateien, fehlende Klickziele (`MISSING_JUMP_TARGET`) und Modelle mit mehr als 100 000 Eckpunkten (`HIGH_POLY_MESH`).

### Siehe auch

- [`spawn3d`](#spawn3d), [`room3d`](#room3d), [`set3d`](#set3d)
- [Assets und Konventionen](../assets-and-conventions.md)

## `room3d`

**Kategorie:** 3D-Bühne | **Kontext:** oberste Ebene | **Visual-Graph-Support:** Nein | **AST-Knoten:** `Room3DDecl`

### Kurzbeschreibung

Deklariert einen Raum: einen Boden und eine Liste von 3D-Anweisungen. `scene3d <name>` baut ihn auf.

### Syntax

```text
room3d <name>:
    [floor <breite> <tiefe> [texture "<bild>"] [color "<#rrggbb>"]]
    <3D-Anweisung>
```

Der Block braucht mindestens eine Zeile. Erlaubte Anweisungen: `spawn3d`, `despawn3d`, `set3d`, `camera3d`, `fog3d`, `material3d`, `light3d`, `sun3d`, `sky3d`, `bloom3d`, `zone3d`.

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Name | positional | Buchstaben, Ziffern, `_` | Ja | keiner | Name des Raums, zugleich id des Bodens |
| `floor` | Zeile, höchstens eine | 2 feste Zahlen | Nein | kein Boden | Breite (X) und Tiefe (Z) in Metern, Mitte bei `0 0 0` |
| `texture` | Option von `floor` | Bildpfad | Nein | leer | Bodenbild, eine Wiederholung je Meter |
| `color` | Option von `floor` | `"#rrggbb"` | Nein | `#ffffff` | Farbton des Bodens |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt:** erst bei `scene3d <name>`. Zuerst entsteht der Boden, dann laufen die Anweisungen von oben nach unten.
- **Nebeneffekte:** wie bei den enthaltenen Anweisungen.
- **Persistenz im Savegame:** Der Raum selbst wird nicht gespeichert. Gespeichert wird die Bühne mit allen Objekten.

### Minimalbeispiel

```vjava
object3d wand:
    box 10 3 0.3
    color "#9a9288"

room3d huette:
    floor 10 10 color "#885533"
    light3d lampe at 0 2.5 0 color "#ffcc88" strength 1 range 6
    spawn3d wand_hinten wand at 0 0 -5
    camera3d move 0 1.7 4

label start:
    scene3d huette
    "Die Hütte ist warm."
```

### Typische Fehler und Hinweise

- `scene3d`, `hide3d`, `explore3d` und `wasd3d_init` sind hier nicht erlaubt. Der Parser meldet `Not allowed in 'room3d': …`.
- Ein zweites `floor` meldet `'room3d …' has more than one floor`.
- Wände gibt es nicht als eigenes Schlüsselwort. Baue sie als `object3d` mit `box`.
- Ein eigener Raum mit dem Namen eines eingebauten Raums geht vor.

### Siehe auch

- [`scene3d`](#scene3d), [`object3d`](#object3d)

## `scene3d`

**Kategorie:** 3D-Bühne | **Kontext:** Label | **Visual-Graph-Support:** Nein | **AST-Knoten:** `Scene3DStatement`

### Kurzbeschreibung

Leert die Bühne und baut einen Raum auf.

### Syntax

```text
scene3d <raum>
scene3d "<modell>"
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Raum | positional | Name oder Pfad | Ja | keiner | ein eigener `room3d`, ein eingebauter Raum (`hall`, `courtyard`, `arena`, `default`, `empty`), eine Vorlage oder ein Modellpfad |

Die Suche geht in dieser Reihenfolge: eigener Raum, eingebauter Raum, Vorlage, Modellpfad.

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt:** sofort, das Skript läuft weiter.
- **Nebeneffekte:** Alle Objekte (auch `player`), Lichter, Zonen, Übergänge und Physikkörper verschwinden. Kamera, Öffnungswinkel, Sonne, Himmel, Nebel und Bloom gehen auf die Startwerte. Die Bühne wird sichtbar. Ein laufendes Erkunden geht weiter, die Figur entsteht neu unter der Kamera.
- **Persistenz im Savegame:** Die Bühne wird gespeichert. Rollback stellt sie wieder her.

### Minimalbeispiel

```vjava
label start:
    scene3d hall
    camera3d look_at 0 1 -6
    "Eine leere Halle."
```

### Typische Fehler und Hinweise

- Ein unbekannter Name meldet zur Laufzeit `Unknown 3D room '…'` mit Datei und Zeile.
- Weitere Wörter hinter dem Namen werden ohne Meldung übergangen.
- Ein Modell als Raum bekommt den Pfad als id. Es zählt beim Begehen immer nach seinen Dreiecken, auch bei `world3d.collision = boxes`.
- `wasd3d_init fov` vor `scene3d` geht verloren, weil der Öffnungswinkel zurückgestellt wird. Schreibe es dahinter.

### Siehe auch

- [`room3d`](#room3d), [`hide3d`](#hide3d), [Eingebaute Räume](#eingebaute-räume)

## `spawn3d`

**Kategorie:** 3D-Bühne | **Kontext:** Label, `room3d` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `Spawn3DStatement`

### Kurzbeschreibung

Platziert ein Objekt auf der Bühne.

### Syntax

```text
spawn3d [<id>] <objekt> at <x> <y> <z>
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| id | positional | Wort | Nein | Name des Objekts | Name des platzierten Objekts |
| Objekt | positional | Vorlage, eingebauter Körper, `@figure` oder Modellpfad | Ja | keiner | was platziert wird |
| `at` | Schlüsselwort | 3 Zahlen oder Ausdrücke | Ja | keiner | Position X, Y, Z des Fußpunkts |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt:** sofort.
- **Nebeneffekte:** Eine vorhandene id wird ersetzt, ihre Übergänge enden. Die Bühne wird sichtbar, auch nach `hide3d`.
- **Persistenz im Savegame:** Wird gespeichert (Position, Drehung, Skalierung, Sichtbarkeit, Farbe, Animation und deren Zeit).

### Minimalbeispiel

```vjava
label start:
    scene3d arena
    spawn3d kugel sphere at 0 0 -3
    spawn3d wache @figure at 2 0 -3
    "Eine Kugel und eine Wache."
```

### Typische Fehler und Hinweise

- `Unknown 3D object '…'` heißt: keine Vorlage, kein eingebauter Körper, kein Modellpfad.
- Zwei Objekte derselben Vorlage brauchen verschiedene ids. Sonst ersetzt das zweite das erste.
- Die id `player` ist die Spielfigur. `spawn3d player held at 0 0 3` legt ihr Aussehen und ihren Startpunkt fest.
- Heißt ein Objekt wie die sprechende Figur, hängt im Dialogmodus `BUBBLE` die Sprechblase über ihm. Eine gleichnamige 2D-Figur geht vor.

### Siehe auch

- [`despawn3d`](#despawn3d), [`set3d`](#set3d), [`object3d`](#object3d)

## `despawn3d`

**Kategorie:** 3D-Bühne | **Kontext:** Label, `room3d` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `Despawn3DStatement`

### Kurzbeschreibung

Entfernt ein platziertes Objekt.

### Syntax

```text
despawn3d <id>
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| id | positional | Wort | Ja | keiner | id des Objekts |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt:** sofort. Laufende Übergänge des Objekts enden.
- **Persistenz im Savegame:** Das Objekt fehlt im nächsten Spielstand. Rollback holt es zurück.

### Minimalbeispiel

```vjava
label start:
    scene3d arena
    spawn3d kiste cube at 0 0 -3
    "Gleich ist die Kiste weg."
    despawn3d kiste
    "Weg."
```

### Typische Fehler und Hinweise

- Eine nicht platzierte id bricht mit `Unknown 3D id '…'` ab.
- `despawn3d player` hilft beim Erkunden nicht: Die Figur entsteht im nächsten Bild neu. Beende vorher mit `explore3d off`.
- Lichter und Zonen entfernst du mit `light3d <id> off` und `zone3d <id> off`.

### Siehe auch

- [`spawn3d`](#spawn3d)

## `set3d`

**Kategorie:** 3D-Bühne | **Kontext:** Label, `room3d` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `Set3DStatement`

### Kurzbeschreibung

Ändert eine Eigenschaft eines platzierten Objekts, sofort oder als Übergang.

### Syntax

```text
set3d <id> position <x> <y> <z> [duration <s>]
set3d <id> rotation <x> <y> <z> [duration <s>]
set3d <id> scale <faktor> [duration <s>]
set3d <id> color "<#rrggbb>" [duration <s>]
set3d <id> visible <wahrheitswert>
set3d <id> animation "<name>"
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| id | positional | Wort | Ja | keiner | id des Objekts |
| `position` | Eigenschaft | 3 Zahlen | eine Eigenschaft ist Pflicht | keiner | neue Position |
| `rotation` | Eigenschaft | 3 Zahlen, Grad | siehe oben | keiner | neue Drehung um X, Y, Z |
| `scale` | Eigenschaft | 1 Zahl | siehe oben | keiner | Faktor zusätzlich zur Skalierung der Vorlage |
| `color` | Eigenschaft | `"#rrggbb"` oder Variable | siehe oben | keiner | Farbton statt der Farbe der Vorlage |
| `visible` | Eigenschaft | `true`, `false`, Zahl oder Ausdruck | siehe oben | keiner | Sichtbarkeit. Unsichtbare Objekte blockieren nicht und sind nicht anklickbar. |
| `animation` | Eigenschaft | Name oder Variable | siehe oben | keiner | Animation, beginnt von vorn |
| `duration` | benannt | Zahl in Sekunden | Nein | `0` | Dauer des Übergangs. Nur bei `position`, `rotation`, `scale` und `color`. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt:** sofort. Das Skript wartet nicht auf das Ende des Übergangs.
- **Nebeneffekte:** Ein neuer Übergang ersetzt einen laufenden derselben Eigenschaft und beginnt beim aktuellen Stand. Die Bewegung startet und endet weich.
- **Persistenz im Savegame:** Werte und laufende Übergänge werden gespeichert.

### Minimalbeispiel

```vjava
label start:
    scene3d arena
    spawn3d kiste cube at 0 0 -4
    set3d kiste position 2 0 -4 duration 1.5
    set3d kiste color "#ff8844" duration 1.5
    "Die Kiste rutscht nach rechts."
```

### Typische Fehler und Hinweise

- `duration` bei `visible` oder `animation` meldet `'set3d … visible' has no duration`.
- Eine Drehung läuft geradlinig zwischen den Zahlen. Von 350 auf 10 dreht sie also 340 Grad zurück.
- Ein Animationsname ohne Anführungszeichen wird zuerst als Variable gesucht.
- Zum Warten auf das Ende nimm [`pause`](buehne-2d.md#pause) mit derselben Dauer.

### Siehe auch

- [Objekte im Skript lesen und ändern](#objekte-im-skript-lesen-und-ändern), [`material3d`](#material3d)

## `camera3d`

**Kategorie:** 3D-Bühne | **Kontext:** Label, `room3d` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `Camera3DStatement`

### Kurzbeschreibung

Fährt die Kamera an einen Punkt oder richtet sie auf einen Punkt.

### Syntax

```text
camera3d move <x> <y> <z> [duration <s>]
camera3d look_at <x> <y> <z> [duration <s>]
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `move` | Modus | 3 Zahlen | einer der beiden | keiner | neue Position der Kamera |
| `look_at` | Modus | 3 Zahlen | einer der beiden | keiner | Punkt, auf den die Kamera blickt |
| `duration` | benannt | Zahl in Sekunden | Nein | `0` | Dauer der Fahrt oder des Schwenks |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt:** sofort. Das Skript wartet nicht.
- **Nebeneffekte:** `move` und `look_at` dürfen gleichzeitig laufen. Der Schwenk rechnet dann mit dem Ziel der Fahrt und nimmt den kürzeren Drehweg.
- **Persistenz im Savegame:** Lage und laufende Fahrten werden gespeichert.

### Minimalbeispiel

```vjava
label start:
    scene3d hall
    spawn3d kiste cube at 0 0 -5
    camera3d move 3 2 2 duration 2
    camera3d look_at 0 0.5 -5 duration 2
    "Die Kamera fährt um die Kiste."
```

### Typische Fehler und Hinweise

- Beim Erkunden führt die Steuerung die Kamera. `camera3d` wirkt nur davor und danach. Der Blick vor `explore3d` wird übernommen.
- Ein anderer Modus meldet `Unknown camera3d mode '…', expected 'move' or 'look_at'`.
- Den Öffnungswinkel stellst du mit [`wasd3d_init`](#wasd3d_init) ein.

### Siehe auch

- [`explore3d`](#explore3d)

## `wasd3d_init`

**Kategorie:** 3D-Bühne | **Kontext:** Label | **Visual-Graph-Support:** Nein | **AST-Knoten:** `Wasd3DInitStatement`

### Kurzbeschreibung

Setzt Laufgeschwindigkeit und Öffnungswinkel der Kamera. Es startet das Laufen nicht, dafür gibt es `explore3d`.

### Syntax

```text
wasd3d_init [speed <m/s>] [fov <grad>]
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `speed` | benannt | feste Zahl | Nein | `5.0` | Laufgeschwindigkeit in m/s. Bei 0 oder weniger gilt `world3d.speed`. |
| `fov` | benannt | feste Zahl in Grad | Nein | `70.0` | senkrechter Öffnungswinkel. Der Wert wird nicht geprüft, sinnvoll sind etwa 40 bis 100. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt:** sofort.
- **Nebeneffekte:** Schreibt die Variablen `scene3d.wasd.speed` und `scene3d.wasd.fov`. Fehlt ein Argument, wird sein Standardwert gesetzt, nicht der alte Wert behalten.
- **Persistenz im Savegame:** Die Variablen und der Öffnungswinkel werden gespeichert. `scene3d` setzt den Winkel auf 70 zurück, die Geschwindigkeit bleibt.

### Minimalbeispiel

```vjava
label start:
    scene3d arena
    wasd3d_init speed 4.5 fov 75
    "Lauf los."
    explore3d
```

### Typische Fehler und Hinweise

- Unbekannte Optionen und ein Name ohne Wert werden ohne Meldung übergangen. Prüfe die Schreibweise.
- Schon `wasd3d_init fov 80` allein setzt die Geschwindigkeit auf 5 m/s und überdeckt damit `world3d.speed`.

### Siehe auch

- [`explore3d`](#explore3d), [Einstellungen `world3d`](#einstellungen-world3d)

## `fog3d`

**Kategorie:** 3D-Bühne | **Kontext:** Label, `room3d` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `Fog3DStatement`

### Kurzbeschreibung

Setzt Farbe und Dichte des Nebels.

### Syntax

```text
fog3d "<#rrggbb>" [density <dichte>] [falloff <wert>]
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Farbe | positional | `"#rrggbb"` oder Variable | Ja | keiner | Nebelfarbe |
| `density` | benannt | Zahl oder Ausdruck | Nein | `0.03` | Dichte je Meter. 0 oder weniger schaltet den Nebel aus. |
| `falloff` | benannt | feste Zahl | Nein | `0` | Höhenabfall. Wird gelesen, wirkt aber nicht. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt:** sofort, ohne Übergang.
- **Nebeneffekte:** Der Anteil des Nebels ist `1 - e^(-density * Abstand)`. Der Himmel bekommt keinen Nebel.
- **Persistenz im Savegame:** Farbe und Dichte werden gespeichert.

### Minimalbeispiel

```vjava
label start:
    scene3d arena
    sky3d "#c0c8d0"
    fog3d "#c0c8d0" density 0.08
    "Nebel zieht auf."
```

### Typische Fehler und Hinweise

- Nimm für Himmel und Nebel dieselbe Farbe. Sonst siehst du am Horizont eine Kante.
- Nebel aus: `fog3d "#ffffff" density 0`.

### Siehe auch

- [`sky3d`](#sky3d)

## `material3d`

**Kategorie:** 3D-Bühne | **Kontext:** Label, `room3d` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `Material3DStatement`

### Kurzbeschreibung

Färbt ein platziertes Objekt sofort um.

### Syntax

```text
material3d <id> tint "<#rrggbb>" [roughness <r>] [metallic <m>]
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| id | positional | Wort ohne Anführungszeichen | Ja | keiner | id des Objekts |
| `tint` | benannt | `"#rrggbb"` oder Variable | Nein | `#ffffff` | neuer Farbton |
| `roughness` | benannt | feste Zahl | Nein | `-1` (nicht gesetzt) | Rauheit. Wird gelesen, wirkt aber nicht. |
| `metallic` | benannt | feste Zahl | Nein | `-1` (nicht gesetzt) | Metallanteil. Wird gelesen, wirkt aber nicht. |

Mindestens eine Option muss angegeben sein.

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt:** sofort. Ein laufender Farbübergang des Objekts endet.
- **Persistenz im Savegame:** Der Farbton wird gespeichert.

### Minimalbeispiel

```vjava
label start:
    scene3d courtyard
    material3d courtyard tint "#dceeff"
    "Der Hof liegt im Schnee."
```

### Typische Fehler und Hinweise

- Ohne `tint` wird das Objekt weiß, auch wenn du nur `roughness` angibst.
- Für einen weichen Farbwechsel nimm `set3d <id> color "<#rrggbb>" duration <s>`.

### Siehe auch

- [`set3d`](#set3d)

## `light3d`

**Kategorie:** 3D-Bühne | **Kontext:** Label, `room3d` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `Light3DStatement`

### Kurzbeschreibung

Setzt, ersetzt oder entfernt ein Punktlicht.

### Syntax

```text
light3d <id> at <x> <y> <z> [color "<#rrggbb>"] [strength <s>] [range <r>]
light3d <id> off
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| id | positional | Wort | Ja | keiner | Name des Lichts |
| `at` | Schlüsselwort | 3 Zahlen oder Ausdrücke | Ja, außer bei `off` | keiner | Position |
| `color` | benannt | `"#rrggbb"` oder Variable | Nein | `"#ffffff"` | Lichtfarbe |
| `strength` | benannt | Zahl oder Ausdruck | Nein | `1` | Helligkeit. Bei 0 oder weniger leuchtet das Licht nicht. |
| `range` | benannt | Zahl in Metern | Nein | `8` | Reichweite. Am Rand ist das Licht 0. |
| `off` | Schlüsselwort | ohne Wert | Nein | keiner | entfernt das Licht |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt:** sofort, ohne Übergang.
- **Nebeneffekte:** Es wirken höchstens 8 Punktlichter gleichzeitig, und zwar die 8 nächsten zur Kamera. Punktlichter werfen keinen Schatten.
- **Persistenz im Savegame:** Wird gespeichert.

### Minimalbeispiel

```vjava
label start:
    scene3d hall
    sun3d strength 0 ambient "#202028"
    light3d fackel at 0 2 -3 color "#ffaa55" strength 2 range 9
    "Eine Fackel brennt."
    light3d fackel off
    "Es wird dunkel."
```

### Typische Fehler und Hinweise

- `light3d <id> off` für ein unbekanntes Licht meldet `Unknown light3d id '…'`.
- Dieselbe id ersetzt das Licht ganz. Weggelassene Werte gehen auf den Standard zurück.

### Siehe auch

- [`sun3d`](#sun3d)

## `sun3d`

**Kategorie:** 3D-Bühne | **Kontext:** Label, `room3d` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `Sun3DStatement`

### Kurzbeschreibung

Stellt Sonne und Umgebungslicht ein. Nur genannte Werte ändern sich.

### Syntax

```text
sun3d [direction <x> <y> <z>] [color "<#rrggbb>"] [strength <s>] [shadows on|off] [ambient "<#rrggbb>"]
```

### Argumente

Mindestens eine Angabe ist Pflicht.

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `direction` | benannt | 3 Zahlen | Nein | bleibt (Start `-0.4 -1 -0.3`) | Richtung, in die das Licht fällt. `0 -1 0` scheint senkrecht nach unten. |
| `color` | benannt | `"#rrggbb"` oder Variable | Nein | bleibt (Start `#fff4e0`) | Farbe der Sonne |
| `strength` | benannt | Zahl oder Ausdruck | Nein | bleibt (Start 1) | Helligkeit. 0 schaltet die Sonne aus. |
| `shadows` | benannt | `on`, `off` | Nein | bleibt (Start `on`) | Schattenwurf |
| `ambient` | benannt | `"#rrggbb"` oder Variable | Nein | bleibt (Start `#505868`) | Umgebungslicht, das überall gleich wirkt |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt:** sofort, ohne Übergang.
- **Nebeneffekte:** In großen Szenen reicht der Schatten nur 30 m um die Kamera.
- **Persistenz im Savegame:** Wird gespeichert.

### Minimalbeispiel

```vjava
label start:
    scene3d courtyard
    sun3d direction -1 -0.4 0 color "#ff9955" strength 0.9 ambient "#403848"
    "Die Sonne geht unter."
```

### Typische Fehler und Hinweise

- `shadows true` ist falsch. Der Parser meldet `Expected on or off, got 'true'`.
- Eine Richtung `0 0 0` schaltet die Sonne aus.

### Siehe auch

- [`light3d`](#light3d), [`sky3d`](#sky3d)

## `sky3d`

**Kategorie:** 3D-Bühne | **Kontext:** Label, `room3d` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `Sky3DStatement`

### Kurzbeschreibung

Setzt den Himmel als Farbe oder als Rundumbild.

### Syntax

```text
sky3d "<#rrggbb>" [texture "<bild>"]
sky3d texture "<bild>"
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Farbe | positional | `"#rrggbb"` oder Variable | eine der beiden Angaben | bleibt | Himmelsfarbe |
| `texture` | benannt | Bildpfad | eine der beiden Angaben | leer | Panoramabild (Rundumbild im Verhältnis 2:1, die Bildmitte liegt bei `-Z`) |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt:** sofort, ohne Übergang.
- **Nebeneffekte:** Mit Bild ist die Farbe nicht zu sehen. `sky3d` ohne `texture` entfernt ein vorhandenes Bild. Der Himmel beleuchtet die Szene nicht.
- **Persistenz im Savegame:** Wird gespeichert.

### Minimalbeispiel

```vjava
label start:
    scene3d arena
    sky3d "#101830"
    "Die Nacht bricht herein."
```

### Typische Fehler und Hinweise

- Die Farbe braucht Anführungszeichen. `sky3d #101830` ist für den Parser eine leere Anweisung mit Kommentar.
- Kann das Bild nicht geladen werden, steht eine Warnung im Protokoll und die Farbe ist zu sehen.

### Siehe auch

- [`sun3d`](#sun3d), [`fog3d`](#fog3d)

## `bloom3d`

**Kategorie:** 3D-Bühne | **Kontext:** Label, `room3d` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `Bloom3DStatement`

### Kurzbeschreibung

Schaltet Bloom ein oder aus. Bloom lässt sehr helle Flächen überstrahlen.

### Syntax

```text
bloom3d on|off
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Schalter | positional | `on`, `off` | Ja | keiner | an oder aus |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt:** sofort.
- **Nebeneffekte:** Es strahlen nur Anteile über einer Helligkeit von 0,85. Stärke und Schwelle sind fest.
- **Persistenz im Savegame:** Wird gespeichert.

### Minimalbeispiel

```vjava
label start:
    scene3d hall
    light3d kristall at 0 1 -3 color "#88ccff" strength 5 range 6
    bloom3d on
    "Der Kristall strahlt."
```

### Typische Fehler und Hinweise

- Ohne helle Flächen siehst du keinen Unterschied. Erhöhe `strength` eines Lichts.

### Siehe auch

- [`light3d`](#light3d)

## `hide3d`

**Kategorie:** 3D-Bühne | **Kontext:** Label | **Visual-Graph-Support:** Nein | **AST-Knoten:** `Hide3DStatement`

### Kurzbeschreibung

Blendet die 3D-Bühne aus. Ihr Inhalt bleibt erhalten.

### Syntax

```text
hide3d
```

### Argumente

Keine Argumente.

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt:** sofort. Danach ist wieder die 2D-Szene zu sehen.
- **Nebeneffekte:** Figur, Physik und Zonen stehen still. Laufende Übergänge gehen weiter.
- **Persistenz im Savegame:** Wird gespeichert, samt dem verborgenen Inhalt.

### Minimalbeispiel

```vjava
label start:
    scene3d arena
    "In der Arena."
    hide3d
    "Zurück in der 2D-Szene."
```

### Typische Fehler und Hinweise

- Wieder sichtbar wird die Bühne durch `scene3d`, `spawn3d` oder `explore3d`. `scene3d` leert sie dabei.

### Siehe auch

- [`scene3d`](#scene3d), [`scene`](buehne-2d.md#scene)

## `explore3d`

**Kategorie:** 3D-Bühne | **Kontext:** Label | **Visual-Graph-Support:** Nein | **AST-Knoten:** `Explore3DStatement`

### Kurzbeschreibung

Übergibt die Steuerung an den Spieler. Er läuft durch die Bühne, klickt Objekte an und betritt Zonen. `explore3d off` nimmt die Steuerung zurück.

### Syntax

```text
explore3d [first|third]
explore3d off
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Modus | positional | `first`, `third`, `off` | Nein | zuletzt gewählte Kamera, sonst `world3d.camera` | `first` ist die Ich-Perspektive, `third` die Kamera hinter der Figur, `off` beendet das Erkunden |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ablauf bei `world3d.flow = exclusive` (Standard):** Das Skript hält an. Es geht nur über einen Klick oder eine Zone weiter, wie mit `jump`. Zeilen nach `explore3d` laufen nie. Das Ziel-Label ruft `explore3d` erneut auf, um weiterlaufen zu lassen. Tut es das nicht, endet das Erkunden.
- **Ablauf bei `world3d.flow = together`:** Das Skript läuft weiter. Gelaufen wird auch bei Dialogen, nicht bei Auswahlmenüs und Eingaben. Klick und Zone unterbrechen die laufende Zeile.
- **Beim Beenden:** Figur und Kamera bleiben stehen, wo sie sind.
- **Offenes Menü:** Figur und Physik stehen.
- **Persistenz im Savegame:** Figur, Blick, Kameramodus, Zonen, Wege und Physik werden gespeichert. Bei `exclusive` führt Rollback zu der Stelle zurück, an der geklickt oder die Zone betreten wurde. Bei `together` setzen Klick und Zone keinen eigenen Rollback-Punkt.

### Minimalbeispiel

```vjava
label start:
    scene3d courtyard
    zone3d tor at 0 0 -6 size 4 2 2 jump am_tor
    "Geh zum hinteren Rand des Hofs."
    explore3d third

label am_tor:
    "Hier ist die Mauer."
    explore3d
```

### Typische Fehler und Hinweise

- In `exclusive` ohne Zone und ohne anklickbares Objekt kommt der Spieler nicht weiter.
- `explore3d off` gehört in das Ziel-Label oder zu `together`. Hinter einem `explore3d` in `exclusive` wird es nie erreicht.
- Einzelheiten zu Figur, Kamera, Kollision und Tasten stehen unter [Begehen](#begehen).

### Siehe auch

- [`zone3d`](#zone3d), [Begehen](#begehen), [Einstellungen `world3d`](#einstellungen-world3d)

## `zone3d`

**Kategorie:** 3D-Bühne | **Kontext:** Label, `room3d` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `Zone3DStatement`

### Kurzbeschreibung

Legt einen unsichtbaren Kasten an. Betritt die Figur ihn, springt das Skript zu einem Label.

### Syntax

```text
zone3d <id> at <x> <y> <z> size <breite> <höhe> <tiefe> jump <label>
zone3d <id> off
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| id | positional | Wort | Ja | keiner | Name der Zone |
| `at` | Schlüsselwort | 3 Zahlen oder Ausdrücke | Ja, außer bei `off` | keiner | Mitte der Unterkante |
| `size` | Schlüsselwort | 3 Zahlen oder Ausdrücke | Ja, außer bei `off` | keiner | Breite (X), Höhe (Y), Tiefe (Z) |
| `jump` | Schlüsselwort | Labelname | Ja, außer bei `off` | keiner | Sprungziel |
| `off` | Schlüsselwort | ohne Wert | Nein | keiner | entfernt die Zone |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt:** Die Zone gilt sofort. Geprüft wird nur beim Laufen.
- **Nebeneffekte:** Sie löst beim Betreten einmal aus. Erst nach dem Verlassen kann sie wieder auslösen. Steht die Figur beim Anlegen schon darin, löst sie beim nächsten Schritt aus. Eine Methode mit `@OnZone` in eingebettetem Java wird ebenfalls aufgerufen.
- **Persistenz im Savegame:** Wird gespeichert, auch in welchen Zonen die Figur steht. `scene3d` löscht alle Zonen.

### Minimalbeispiel

```vjava
label start:
    scene3d arena
    zone3d kreis at 0 0 0 size 3 2 3 jump im_kreis
    "Geh in die Mitte."
    explore3d

label im_kreis:
    zone3d kreis off
    "Du stehst in der Mitte."
    explore3d
```

### Typische Fehler und Hinweise

- Die Reihenfolge `at`, `size`, `jump` ist fest.
- Es zählt der Mittelpunkt der Figur (Breite und Tiefe) und ihre Höhe von 1,8 m.
- `zone3d <id> off` für eine unbekannte Zone meldet `Unknown zone3d id '…'`.
- Ein fehlendes Label meldet der Linter als `MISSING_TRIGGER_TARGET`.

### Siehe auch

- [`explore3d`](#explore3d), [Ereignisse und Hooks](../api/events-and-hooks.md)

## Begehen

### Figur

- Die Figur ist das Objekt `player`. Ohne `spawn3d player …` entsteht sie beim ersten Erkunden unter der Kamera.
- Ihr Aussehen kommt von `object3d player`, sonst ist es `@figure`.
- Sie spielt beim Laufen `walk`, sonst `idle`. Läuft gerade eine andere Animation, bleibt diese.
- Beim Laufen zeigt die `+Z`-Seite eines Modells nach vorn, wie bei glTF üblich.
- In der Ich-Perspektive ist die Figur unsichtbar und bleibt es nach dem Erkunden. `set3d player visible true` zeigt sie.
- `$ player.x` und die anderen Eigenschaften lesen und setzen sie wie jedes Objekt.

### Kameras

| Modus | Verhalten |
| :--- | :--- |
| `first` | Augenhöhe 1,65 m über den Füßen |
| `third` | hinter der Figur, Drehpunkt in 1,5 m Höhe, Abstand `world3d.distance`. Vor festen Hindernissen rückt die Kamera heran. |

Der Blick geht höchstens 80 Grad nach oben und unten.

### Kollision

- Die Figur ist ein Zylinder mit Radius 0,3 m und Höhe 1,8 m. Sie steigt Stufen bis 0,35 m.
- Ein Quader blockiert als Kasten. Nur seine Drehung um Y zählt.
- Zylinder, Kugel und `billboard` blockieren rund. `plane` ist ein Boden.
- Ein Modell zählt als Kasten um seine Ecken. Mit `world3d.collision = mesh` zählen seine Dreiecke. Flächen flacher als etwa 45 Grad sind dann begehbar.
- Wer unter -30 m fällt, steht wieder am Startpunkt.
- Gibt es kein festes Objekt, gilt der Boden `y = 0`.

### Physik

Mit `world3d.physics = on` fallen feste Objekte mit `dynamic true`, werden geschoben und stapeln sich. Sie verschieben sich nur, kippen und rollen nicht. Gelenke gibt es nicht. Die Figur zählt beim Schieben 70 kg, schwere Objekte bremsen sie. Gerechnet wird mit festem Zeitschritt von 1/60 s, das Ergebnis ist bei gleichen Eingaben gleich. Die Physik läuft auch, wenn gerade nicht erkundet wird.

### Steuerung

| Gerät | Laufen | Umsehen | Interagieren |
| :--- | :--- | :--- | :--- |
| Tastatur und Maus | WASD, Pfeiltasten | Maus bewegen | `E` oder Klick auf das Objekt unter dem Fadenkreuz |
| Gamepad | linker Stick, Steuerkreuz | rechter Stick | A oder X |
| Finger | Stick unten links, Ziel antippen | wischen | Objekt antippen |

Weitere Tasten:

| Taste | Wirkung |
| :--- | :--- |
| `Shift` | sprinten, 1,7-fache Geschwindigkeit |
| Leertaste | springen, etwa 1 m hoch |
| `T` | wechselt zwischen Ich-Perspektive und Kamera hinter der Figur |

Solange gelaufen wird, gehören WASD der Figur. `S` speichert dann nicht und `A` schaltet kein Auto ein. `E` und `T` sind als Aktionen `Interact` und `Camera` umbelegbar.

**Ziel.** `E`, A, X und der Klick bei gefangener Maus wirken auf das anklickbare Objekt unter dem Fadenkreuz, wenn es höchstens 2 m entfernt ist. Sonst nehmen sie das nächste anklickbare Objekt in Blickrichtung innerhalb von 2 m. Seine id steht in `world3d_target`. Tastenhinweise schreibst du als `{action:interact}`. Sie zeigen `[E]` oder `[A]`.

**Maus und Fadenkreuz.** Beim Laufen ist die Maus gefangen und in der Bildmitte steht ein Fadenkreuz. Frei ist sie bei Menü, Screen mit Vorrang, Auswahlmenü, Eingabefeld, im Menümodus, in der Debug-Flugkamera und außerhalb des Erkundens. Bei `flow = together` bleibt sie im Dialog gefangen, ein Klick blättert weiter. Mit `world3d.mouselock = off` ziehst du mit gehaltener linker Taste und klickst Objekte direkt an, auch über mehr als 2 m.

**Finger.** Der Stick entsteht, wo der Finger in den linken 40 Prozent der unteren Bildhälfte aufsetzt. Als Antippen zählt ein Kontakt bis 0,3 s ohne Wischen. Antippen eines freien Punktes lässt die Figur um feste Hindernisse herum dorthin laufen.

**Menümodus am Gamepad.** Solange die Bühne steht, bewegen Stick, Steuerkreuz und Pfeiltasten keinen Knopf-Fokus. `L3` (linken Stick drücken) wechselt in den Menümodus: Laufen ist gesperrt, die Maus ist frei, Stick und Steuerkreuz gehen durch die Knöpfe von HUD und Schnellleiste, A oder X wählt. `B` oder `L3` geht zurück. `Start` öffnet das Spielmenü. X wirkt auf der Bühne wie A und schaltet kein Auto um.

### Debug-Ansicht

Nur mit `--studio`:

| Taste | Wirkung |
| :--- | :--- |
| `F4` | zeigt Kollisionskästen und Koordinaten und löst eine Flugkamera. Noch einmal `F4` beendet sie. |
| WASD, Ziehen | Flugkamera bewegen und drehen |
| `E`, `Q` | Flugkamera hoch und runter |
| `C` | kopiert die Lage als vJava-Zeilen (`camera3d move …` und `camera3d look_at …`) |

Die Flugkamera wird nie gespeichert. Die Kästen erscheinen als grüne Linien, auch durch Wände.

## Einstellungen `world3d`

Diese Schlüssel stehen im Block `config:` und gelten für das ganze Projekt.

| Schlüssel | Werte | Standardwert | Wirkung |
| :--- | :--- | :--- | :--- |
| `world3d.camera` | `first`, `third` | `first` | Kamera beim ersten Erkunden |
| `world3d.collision` | `boxes`, `mesh` | `boxes` | Modelle als Kasten oder genau nach Dreiecken |
| `world3d.physics` | `on`, `off`, `true`, `false` | `off` | Physik für Objekte mit `dynamic true` |
| `world3d.flow` | `exclusive`, `together` | `exclusive` | Skript hält beim Erkunden an oder läuft weiter |
| `world3d.touch` | `stick`, `tap`, `both` | `both` | Laufen mit Stick, durch Antippen oder beides |
| `world3d.speed` | Zahl über 0 bis 100 | `3` | Laufgeschwindigkeit in m/s. `wasd3d_init speed` geht vor. |
| `world3d.mouselock` | `on`, `off`, `true`, `false` | `on` | Maus beim Laufen fangen, Fadenkreuz zeigen |
| `world3d.distance` | Zahl über 0 bis 100 | `3.5` | Abstand der Kamera hinter der Figur in Metern |

Dazu passt der Schlüssel `overlay_screen`: Er nennt einen Screen, der beim Spielen immer steht, auch nach dem Laden. Das ist praktisch für ein HUD.

```vjava
config:
    world3d.camera = third
    world3d.physics = on
    world3d.speed = 4

object3d kiste:
    box 0.8 0.8 0.8
    dynamic true
    mass 10

label start:
    scene3d arena
    spawn3d kiste at 0 0 0
    zone3d rand at 0 0 -10 size 30 2 2 jump ende
    "Schieb die Kiste und geh dann nach hinten."
    explore3d

label ende:
    "Geschafft."
```

Ein unbekannter Schlüssel mit `world3d.` oder ein ungültiger Wert ist ein Fehler. Der Linter meldet ihn als `INVALID_WORLD3D_SETTING`.

## Unterschiede je Plattform

| Thema | Desktop | Browser (auch WebView-Apps) |
| :--- | :--- | :--- |
| Grafik | OpenGL 3.3 | WebGL 2 auf einer eigenen Fläche, derselbe Renderer |
| Auflösung | wie das Fenster | regelt sich nach der Bildzeit, Pixelverhältnis höchstens 2 |
| Maus fangen | sobald gelaufen wird | erst nach einem Klick, `Esc` gibt frei. Lehnt der Browser ab, ziehst du zum Umsehen und klickst zum Hinlaufen. |
| Finger | Stick, Wischen, Antippen | dazu Knöpfe für Aktion, Kamera und Menü |
| Dateien | werden bei Bedarf geladen | alle Modelle und die beim Namen genannten Bilder werden vor dem Start geladen |
| Debug-Ansicht `F4` | mit `--studio` | nein |
| Hot-Reload | mit `--studio` | nein |

- Der Web-Build nimmt Bilder nur mit, wenn `texture "…"`, `map_Kd` oder eine `.gltf` sie beim Namen nennt. Ein erst im Spiel zusammengesetzter Bildpfad fehlt.
- Im Browser verdeckt die Bühne die 2D-Fläche dahinter. Startmenü, Screens und Sprechblasen liegen darüber.
- In der nativen Android-App gibt es Knöpfe für Aktion, Kamera, Menü und Speichern. Hinweise im Projekt zeigen weiter die Tasten der Tastatur.
- Kann ein Gerät die 3D-Grafik nicht aufbauen, steht `3D abgeschaltet: …` im Protokoll und das Spiel läuft in 2D weiter.
- Ältere Spielstände ohne 3D-Teil laden mit leerer Bühne. Spielstände ohne Begeh-Teil laden ohne Erkunden.

Mehr dazu: [Plattformgrenzen](../../explanation/platform-constraints.md) und [Bauen und Verteilen](../../how-to/build-and-distribute.md).
