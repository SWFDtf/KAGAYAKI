# Tutorial 3: 2D- und 3D-Grundlagen

In diesem Tutorial steuerst du erst eine Figur durch eine 2D-Szene und betrittst danach einen begehbaren 3D-Raum. Beides steht in einer einzigen Skriptdatei.

## Zielbild

Du läufst mit WASD zu einem Stern. Die Berührung öffnet eine Kammer in 3D. Dort klickst du einen Kristall an, er leuchtet und steigt auf, und am Ausgang kommst du zurück in den Hof.

```mermaid
flowchart LR
    A["Hof (2D)"] -->|Stern berührt| B["Kammer (3D)"]
    B -->|Kristall angeklickt| C["Kristall leuchtet"]
    C -->|Ausgang erreicht| D["Hof (2D), Ende"]
```

## Voraussetzungen

- Du hast [Tutorial 1](01-getting-started.md) abgeschlossen und arbeitest im selben Ordner `mein-spiel`.
- Eigene 3D-Modelle brauchst du nicht. Alle Körper entstehen im Skript.

## Schritt 1: Projekt anlegen

```bash
./gradlew createProject -Pdir=labor -Ptemplate=SANDBOX_2D_LAB
./gradlew runStudio -Pdir=labor
```

Lass das Studio offen. Nach jedem Schritt speicherst du `labor/main.vjava`, drückst im Vorschaufenster `Shift+R` und startest ein neues Spiel.

## Schritt 2: Figur und Ziel zeigen

Die logische Bildfläche ist 1920 mal 1080 Punkte groß. `x` wächst nach rechts, `y` nach unten. Eine Position meint die linke obere Ecke eines Bildes. Ersetze den Inhalt von `labor/main.vjava`:

<!-- verify: skip braucht Dateien des Projekts -->
```vjava
define lab = Character("Labor", color="#3fb950")

image bg_hof = "assets/images/bg/bg_akademie_nacht.png"
image held = "assets/images/sprites/player.png"
image stern = "assets/images/sprites/goal_star.png"

label start:
    scene bg_hof with fade(0.4)
    show held
    move held to 300 500
    show stern
    move stern to 1300 500
    lab "Da drüben liegt ein Stern."
    return
```

## Schritt 3: Figur steuern

Gib der Figur eine Steuerung und dem Stern eine Wirkung. Ersetze das Label `start` und füge ein zweites an:

<!-- verify: skip braucht Dateien des Projekts -->
```vjava
label start:
    scene bg_hof with fade(0.4)
    show held
    move held to 300 500
    show stern
    move stern to 1300 500
    wasd_init held speed 320 bounds 100 100 1800 640
    on_collide held stern jump stern_erreicht
    lab "Lauf mit WASD zum Stern."
    wasd_stop held
    lab "Du hast den Stern stehen lassen."
    return

label stern_erreicht:
    wasd_stop held
    lab "Geschafft."
    return
```

- `wasd_init` lässt dich `held` mit WASD bewegen, 320 Punkte pro Sekunde, innerhalb der angegebenen Grenzen.
- `on_collide` springt zum Label, sobald sich beide Bilder berühren.
- `wasd_stop` beendet die Steuerung.

Während die Dialogzeile „Lauf mit WASD zum Stern.“ steht, kannst du laufen. Klickst du sie weg, ohne den Stern zu berühren, läuft das Skript darunter weiter.

## Schritt 4: Ton dazu

Füge in `start` direkt nach der `scene`-Zeile ein:

<!-- verify: skip Ausschnitt aus dem Label start -->
```vjava
    play music "assets/audio/nachtwind.wav" fadein 1.0 volume 0.6
```

Und in `stern_erreicht` nach `wasd_stop held`:

<!-- verify: skip Ausschnitt aus dem Label stern_erreicht -->
```vjava
    play music "assets/audio/nachtwind.wav" crossfade 2.0 volume 0.3
```

Beim Berühren des Sterns blendet die Musik in zwei Sekunden auf eine leisere Fassung über.

## Schritt 5: 3D-Objekte und Raum beschreiben

In 3D sind Einheiten Meter, `y` zeigt nach oben, und die Blickrichtung ohne Drehung ist `-z`. Füge vor `label start:` ein:

<!-- verify: skip Ausschnitt ohne Label start -->
```vjava
object3d podest:
    cylinder 1.2 0.8
    color "#8b949e"
    solid true

object3d kristall:
    sphere 0.5
    color "#7aa2ff"
    solid true
    on_click jump kristall_ansehen

object3d wand:
    box 8 3 0.3
    color "#5b4a3a"
    solid true

room3d kammer:
    floor 8 12 color "#6b5a45"
    light3d lampe at 0 2.6 0 color "#ffcc88" strength 1 range 8
    spawn3d nord wand at 0 0 -6
    spawn3d sued wand at 0 0 6
    spawn3d podest at 0 0 -2
    spawn3d kristall at 0 1.05 -2

label kristall_ansehen:
    return
```

- `object3d` beschreibt eine Vorlage: Form, Farbe und ob man dagegenläuft (`solid true`).
- `room3d` baut daraus einen Raum mit Boden, Licht und platzierten Objekten.
- `on_click` nennt das Label, das beim Anklicken läuft. Den Platzhalter `kristall_ansehen` ersetzt du im nächsten Schritt.

## Schritt 6: Raum betreten

Ersetze jetzt den gesamten Inhalt der Datei. Neu sind der Block `config:`, die Variable `gefunden`, die `hide`-Zeilen und die drei Labels der Kammer:

<!-- verify: skip braucht Dateien des Projekts -->
```vjava
config:
    world3d.camera = first
    world3d.speed = 3

define lab = Character("Labor", color="#3fb950")

default gefunden = false

image bg_hof = "assets/images/bg/bg_akademie_nacht.png"
image held = "assets/images/sprites/player.png"
image stern = "assets/images/sprites/goal_star.png"

object3d podest:
    cylinder 1.2 0.8
    color "#8b949e"
    solid true

object3d kristall:
    sphere 0.5
    color "#7aa2ff"
    solid true
    on_click jump kristall_ansehen

object3d wand:
    box 8 3 0.3
    color "#5b4a3a"
    solid true

room3d kammer:
    floor 8 12 color "#6b5a45"
    light3d lampe at 0 2.6 0 color "#ffcc88" strength 1 range 8
    spawn3d nord wand at 0 0 -6
    spawn3d sued wand at 0 0 6
    spawn3d podest at 0 0 -2
    spawn3d kristall at 0 1.05 -2

label start:
    scene bg_hof with fade(0.4)
    play music "assets/audio/nachtwind.wav" fadein 1.0 volume 0.6
    show held
    move held to 300 500
    show stern
    move stern to 1300 500
    wasd_init held speed 320 bounds 100 100 1800 640
    on_collide held stern jump stern_erreicht
    lab "Lauf mit WASD zum Stern."
    wasd_stop held
    lab "Du hast den Stern stehen lassen."
    return

label stern_erreicht:
    wasd_stop held
    play music "assets/audio/nachtwind.wav" crossfade 2.0 volume 0.3
    lab "Geschafft. Der Stern öffnet einen Raum."
    hide held
    hide stern
    jump kammer_betreten

label kammer_betreten:
    scene3d kammer
    camera3d move 0 1.65 4
    camera3d look_at 0 1.2 -2 duration 1.5
    lab "Geh zum Kristall und drücke {action:interact}."
    spawn3d player "@figure" at 0 0 4
    zone3d ausgang at 0 0 5 size 3 2 1 jump ausgang_erreicht
    explore3d

label kristall_ansehen:
    $ gefunden = true
    set3d kristall color "#ffd166"
    set3d kristall position 0 1.5 -2 duration 1.0
    lab "Der Kristall leuchtet auf. Jetzt zurück zum Ausgang hinter dir."
    explore3d

label ausgang_erreicht:
    if !gefunden:
        lab "Noch nicht. Der Kristall wartet."
        explore3d
    explore3d off
    hide3d
    scene bg_hof with fade(0.4)
    lab "Du bist wieder im Hof."
    stop music fadeout 1.0
    return
```

Das passiert in der Kammer:

1. `hide` nimmt die 2D-Figuren weg. Sie lägen sonst vor dem 3D-Raum.
2. `scene3d kammer` baut den Raum auf.
3. `camera3d` stellt die Kamera auf und schwenkt sie zum Kristall.
4. `spawn3d player` stellt deine Figur hin.
5. `zone3d` legt am Eingang einen unsichtbaren Bereich an, der beim Betreten auslöst.
6. `explore3d` gibt dir die Steuerung. Das Skript wartet, bis du etwas anklickst oder eine Zone betrittst.
7. `hide3d` blendet die 3D-Bühne am Ende wieder aus.

## Schritt 7: Ausprobieren

| Taste | Wirkung in 3D |
| :-- | :-- |
| `W` `A` `S` `D` | Laufen |
| Maus | Umsehen |
| `E` oder Mausklick | Objekt unter dem Fadenkreuz benutzen, höchstens 2 m entfernt |
| `Shift` | Sprinten |
| Leertaste | Springen |
| `T` | Zwischen Ich-Sicht und Verfolgerkamera wechseln |

1. Lauf zum Stern, bis die Kammer erscheint.
2. Dreh dich um und lauf sofort zum Ausgang. Das Labor schickt dich zurück.
3. Lauf zum Kristall und drücke `E`. Er wird gelb und steigt auf.
4. Lauf zum Ausgang. Du bist wieder im Hof.

Klicke zum Schluss im Werkzeugfenster auf **Run Lint**. Erwartet werden 0 Fehler und 0 Warnungen.

## Geschafft

Du kannst Figuren in 2D bewegen, auf Berührung reagieren und einen 3D-Raum begehen.

- Fertige Bausteine für eigene Spiele: [Gameplay-Rezepte](../how-to/gameplay-recipes.md)
- Alle Optionen in 2D: [Bewegung und Physik](../reference/statements/bewegung-und-physik.md)
- Alle Optionen in 3D: [3D-Bühne](../reference/statements/buehne-3d.md)
- Ton im Detail: [Audio](../reference/statements/audio.md)
- Spiel weitergeben: [Bauen und verteilen](../how-to/build-and-distribute.md)
