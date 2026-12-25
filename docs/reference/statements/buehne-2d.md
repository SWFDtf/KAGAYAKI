# Bühne in 2D

Diese Seite beschreibt alle Anweisungen, die Hintergrund und Sprites (Bilder auf der Bühne) zeigen, verbergen, anordnen und in Szene setzen. Am Ende stehen eigene Kapitel zu [Positionen](#positionen), [Transitions](#transitions) und [Easing-Funktionen](#easing-funktionen). Bewegung, Steuerung und Physik stehen auf der Seite [Bewegung und Physik](bewegung-und-physik.md).

## Grundlagen

- **Koordinaten:** Die Bühne ist logisch 1920 × 1080 Pixel groß. Der Ursprung liegt links oben, `x` wächst nach rechts, `y` nach unten.
- **Ankerpunkt:** `xpos`/`ypos` meinen den Ankerpunkt des Sprites. Ohne eigene Angabe ist das die **linke obere Ecke** des Bildes.
- **Tag:** Der Name, unter dem ein Sprite auf der Bühne steht. Jeden Tag gibt es höchstens einmal.
- **Zahlen:** Zahlen in den Anweisungen dieser Seite sind feste Werte. Variablen und Rechnungen sind dort nicht erlaubt; der Parser meldet sonst `Invalid number for ...`.
- **Ablauf:** Außer `pause` hält keine Anweisung dieser Seite das Skript an. Auch auf eine Transition wartet das Skript nicht.
- **Kontext „Label-Block“:** Die Anweisung steht eingerückt in einem `label` oder in einem Block darin, zum Beispiel in `if`, `menu` oder `repeat`.
- **Visual-Graph-Support:** Der Node-Editor (`VisualNodeGraphEditor`) kennt von dieser Seite nur `scene`. Alle anderen Anweisungen übernimmt er nicht: Beim Export aus dem Graphen fehlen sie. Die Block-Ansicht (`BlockScriptBridge`) lehnt Skripte mit diesen Anweisungen ab.

### Wie ein Bildname zur Datei wird

`scene`, `show` und `spawn` suchen die Bilddatei in dieser Reihenfolge:

1. Eine `image`- oder `layeredimage`-Definition mit Tag und allen Attributen, zum Beispiel `lena happy`.
2. Eine Definition nur mit dem Tag, zum Beispiel `lena`.
3. Der Name selbst, wenn er ein `/` enthält oder auf `.png`, `.jpg` oder `.webp` endet.
4. Eine PNG-Datei mit dem Namen `<tag>.png` oder `<tag>_<attribut>.png` (mehrere Attribute mit `_` verbunden) in `assets/images/`, `assets/images/bg/`, `assets/images/char/` und `assets/images/sprites/`.

Fehlt die Datei, zeigt die Engine ein Ersatzbild und schreibt eine Warnung ins Protokoll. Das Skript läuft weiter. Der Linter meldet fehlende Bilder bei `scene` und `show` als Fehler `MISSING_ASSET`; bei `spawn` prüft er nicht.

## `scene`

**Kategorie:** Bühne 2D | **Kontext:** Label-Block | **Visual-Graph-Support:** Eingeschränkt (nur das erste `scene` eines Labels, ohne Transition) | **AST-Knoten:** `SceneStatement`

### Kurzbeschreibung
Leert die Bühne und setzt einen neuen Hintergrund. Eine Transition darf dabeistehen, siehe aber den [Stand der Transitions](#transitions).

### Syntax
```text
scene <hintergrund> [with <transition>]
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<hintergrund>` | Positional | Bildname oder Pfad | Ja | – | Alles zwischen `scene` und `with`. Leerzeichen sind erlaubt und gehören zum Namen, zum Beispiel `scene bg hof` für `image bg hof`. |
| `with` | Named | [Transition](#transitions), `vpunch` oder `hpunch` | Nein | keine | Übergang vom alten zum neuen Bild. |

### Laufzeit-, Event- und Savegame-Verhalten
- **Ausführung:** sofort. Das Skript wartet nicht auf die Transition.
- **Nebeneffekte:** Alle Sprites verschwinden. Alle Einstellungen aus [Bewegung und Physik](bewegung-und-physik.md) werden gelöscht: Tweens, Steuerung, Physikkörper, Auslöser, Zonen, Wände, Masken und Hitboxen. Auch `camera follow`, `camera clamp`, `attach` und `anim_state` enden, und `time_scale` springt auf `1`. Erhalten bleiben `ysort` und laufende `after`-Timer.
- **Savegame:** Hintergrundname, Bildpfad und Lage des Hintergrunds werden gespeichert.

### Minimalbeispiel
<!-- verify: skip Bilddatei fehlt im Prüfprojekt -->
```vjava
image bg_hof = "assets/images/bg/hof.png"

label start:
    scene bg_hof with dissolve(0.8)
    "Der Hof."
    return
```

### Typische Fehler und Hinweise
- `Expected background tag after 'scene'`: Der Hintergrund fehlt.
- `Expected transition expression after 'with'`: Hinter `with` steht nichts.
- Das Bild wird links oben in seiner eigenen Pixelgröße gezeichnet. Nimm für einen vollen Hintergrund 1920 × 1080 Pixel.
- Richte Steuerung, Physik und Auslöser immer **nach** `scene` ein, sonst sind sie weg.

### Siehe auch
[`show`](#show), [Transitions](#transitions), [`image`](deklarationen.md#image), [Assets und Konventionen](../assets-and-conventions.md)

## `show`

**Kategorie:** Bühne 2D | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ShowStatement`

### Kurzbeschreibung
Zeigt einen Sprite oder tauscht Bild, Position und Animation eines schon sichtbaren Sprites aus.

### Syntax
```text
show <tag> [...<attribut>] [at <position>] [with <transition>]
show <tag> [...<attribut>] [at <position>] [with <transition>]:
    <ATL-Schritte>
```

`at` und `with` dürfen in beliebiger Reihenfolge stehen.

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<tag>` | Positional | Bildname oder Pfad ohne Leerzeichen | Ja | – | Name des Sprites auf der Bühne und erster Teil des Bildnamens. |
| `<attribut>` | Positional, variadisch | Wörter ohne Leerzeichen | Nein | keine | Wählt die Bildvariante, bei `layeredimage` die Ebenen. |
| `at` | Named | Ein Name: [eingebaute Position](#positionen) oder ein `transform` des Projekts | Nein | neuer Sprite: `center`; sichtbarer Sprite: Lage bleibt | Lage und Animation. |
| `with` | Named | [Transition](#transitions), `vpunch` oder `hpunch` | Nein | keine | Übergang zum neuen Bild. |
| `:` mit Block | Block | ATL-Schritte | Nein | keiner | Animation direkt an dieser Stelle. |

#### ATL-Block
ATL heißt „Animation and Transformation Language“. Ein Block besteht aus Zeilen mit diesen Formen:

| Schritt | Wirkung |
| :--- | :--- |
| `<eigenschaft> <wert>` | Setzt die Eigenschaft sofort. Mehrere Paare in einer Zeile sind erlaubt, auch als `eigenschaft=wert`. |
| `<kurve> <sekunden> <eigenschaft> <wert>` | Verändert die Eigenschaften in der angegebenen Zeit. Kurven siehe [Easing-Funktionen](#kurven-in-atl). Mit `:` am Ende dürfen die Eigenschaften in eingerückten Zeilen stehen. |
| `warp <kurve> <sekunden> <eigenschaft> <wert>` | Wie oben, aber auch mit `cubic_bezier(...)`. |
| `pause <sekunden>` | Wartet. Ohne Zahl `0`. |
| `repeat [<anzahl>]` | Startet den Block von vorn. Ohne Zahl, mit `0`, `infinite` oder `forever` endlos. Mit Zahl läuft der Block insgesamt so oft. |
| `parallel:` | Jede direkte Zeile darin ist ein eigener Zweig. Alle Zweige laufen gleichzeitig. |
| `block:` | Fasst Schritte zu einer Folge zusammen. |
| `contains:` | Wirkt wie `block:`. |
| `choice:` | Wählt zufällig eine direkte Zeile darin aus. |
| `on <ereignis>:` | Wird gelesen, tut zur Laufzeit aber nichts. |
| `pass` | Tut nichts. |

Eigenschaften: `xpos`, `ypos`, `pos (x, y)`, `xanchor`, `yanchor`, `anchor (x, y)`, `xalign`, `yalign`, `align (x, y)`, `zoom`, `xzoom`, `yzoom`, `rotate` (Grad), `alpha`, `blur`, `parallax_x`, `parallax_y`, `crop (x, y, breite, höhe)` und `matrixcolor`. Unbekannte Eigenschaften werden still übergangen. Mehr dazu unter [`transform`](deklarationen.md#transform).

### Laufzeit-, Event- und Savegame-Verhalten
- **Ausführung:** sofort. Animation und Transition laufen im Hintergrund weiter.
- **Nebeneffekte:** Ein sichtbarer Sprite mit demselben Tag wird ersetzt und kommt nach vorn. Steuerung, Physik und Auslöser hängen am Tag und bleiben bestehen. Eine laufende ATL-Animation endet. Hatte der Sprite ein `transform` mit Namen, startet es bei jedem `show` neu.
- **Savegame:** Tag, Attribute, Positionsname, Bildpfad und aktuelle Lage werden gespeichert. Ein `transform` mit Namen startet nach dem Laden von vorn. Ein ATL-Block direkt am `show` läuft nach dem Laden nicht weiter.

### Minimalbeispiel
<!-- verify: skip Bilddatei fehlt im Prüfprojekt -->
```vjava
define lena = Character("Lena")
image lena happy = "assets/images/char/lena_happy.png"

transform schweben:
    xalign 0.5
    ypos 100
    easeinout 1.0 ypos 80
    easeinout 1.0 ypos 100
    repeat

label start:
    show lena happy at left with dissolve(0.3)
    lena "Ich stehe links."
    show lena happy at schweben
    lena "Jetzt schwebe ich."
    show lena happy at center:
        alpha 0.0
        linear 0.5 alpha 1.0
    lena "Und jetzt blende ich mich ein."
    return
```

### Typische Fehler und Hinweise
- `Expected sprite tag after 'show'`, `Expected position expression after 'at'`, `Expected transition expression after 'with'`: Der genannte Teil fehlt.
- `at` nimmt genau einen Namen. `at left, wackeln` oder `at (100, 200)` findet keine Position. Dann schreibt die Engine die Warnung `Unknown position/transform`, und der Sprite steht links oben bei `0, 0`. Der Linter meldet unbekannte Namen als `UNKNOWN_TRANSFORM`.
- Für freie Koordinaten nimm [`move`](bewegung-und-physik.md#move) nach dem `show` oder [`spawn`](#spawn) mit `at <x> <y>`.
- Ein `transform` mit Namen setzt zuerst alle Werte zurück. Fehlen darin `xpos` oder `xalign`, steht der Sprite am linken Rand.

### Siehe auch
[`hide`](#hide), [Positionen](#positionen), [`image`](deklarationen.md#image), [`layeredimage`](deklarationen.md#layeredimage), [`transform`](deklarationen.md#transform)

## `hide`

**Kategorie:** Bühne 2D | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `HideStatement`

### Kurzbeschreibung
Nimmt einen Sprite von der Bühne.

### Syntax
```text
hide <tag> [with <transition>]
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<tag>` | Positional | Tag eines sichtbaren Sprites | Ja | – | Nur der Tag, ohne Attribute. |
| `with` | Named | [Transition](#transitions), `vpunch` oder `hpunch` | Nein | keine | Übergang zum Bild ohne den Sprite. |

### Laufzeit-, Event- und Savegame-Verhalten
- **Ausführung:** sofort.
- **Nebeneffekte:** Die ATL-Animation endet. Steuerung, Physik, Auslöser und laufende Tweens des Tags bleiben gespeichert und wirken wieder, sobald der Tag erneut gezeigt wird. Willst du alles entfernen, nimm [`despawn`](#despawn).
- **Savegame:** Der Sprite fehlt danach im Spielstand.

### Minimalbeispiel
```vjava
label start:
    spawn stern "assets/images/sprites/stern.png" at 900 300
    "Ein Stern."
    hide stern with dissolve(0.4)
    "Der Stern ist weg."
    return
```

### Typische Fehler und Hinweise
- Ist der Tag nicht sichtbar, passiert nichts. Es gibt keine Meldung, und auch die Transition startet nicht.
- `hide lena happy` sucht einen Tag namens `lena happy` und findet nichts. Schreibe `hide lena`.
- Verberge einen Sprite nicht, solange [`wait_move`](bewegung-und-physik.md#wait_move) auf ihn wartet. Der Tween steht dann still, und das Skript bleibt hängen.

### Siehe auch
[`show`](#show), [`despawn`](#despawn), [Transitions](#transitions)

## `with`

**Kategorie:** Bühne 2D | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `WithStatement`

### Kurzbeschreibung
Eigene Zeile für Bildschirmwackeln. Andere Transitions startet `with` als eigene Zeile **nicht**.

### Syntax
```text
with vpunch
with hpunch
with <transition>
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `vpunch` | Positional | Schlüsselwort | – | – | Das Bild wackelt senkrecht: 30 Pixel Ausschlag, klingt in 1 Sekunde ab. |
| `hpunch` | Positional | Schlüsselwort | – | – | Das Bild wackelt waagerecht: 30 Pixel Ausschlag, klingt in 1 Sekunde ab. |
| `<transition>` | Positional | beliebiger Text | – | – | Wird nur in der Engine-Eigenschaft `lastTransition` abgelegt. Zu sehen ist nichts. |

Genau eine der drei Angaben ist Pflicht.

### Laufzeit-, Event- und Savegame-Verhalten
- **Ausführung:** sofort, ohne zu warten.
- **Nebeneffekte:** `vpunch` und `hpunch` bewegen alle Ebenen unterhalb der Oberfläche, also Hintergrund, Sprites und Vordergrund. Dialogbox und Menüs bleiben ruhig. Ein neues Wackeln ersetzt das alte.
- **Savegame:** Flüchtig.

### Minimalbeispiel
```vjava
label start:
    "Achtung!"
    with vpunch
    "Es hat gerumpelt."
    return
```

### Typische Fehler und Hinweise
- `Expected arguments after 'with'`: Die Angabe fehlt.
- Schreibe `vpunch` und `hpunch` ohne Klammern.
- Eine Transition gehört an `scene`, `show` oder `hide`. Lies dazu den [Stand der Transitions](#transitions).

### Siehe auch
[Transitions](#transitions), [`shake`](#shake)

## `pause`

**Kategorie:** Bühne 2D | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `PauseStatement`

### Kurzbeschreibung
Hält das Skript an: bis zum Klick oder für eine feste Zeit.

### Syntax
```text
pause
pause hard
pause <sekunden>
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `hard` | Positional | Schlüsselwort | Nein | – | Gleiche Wirkung wie `pause` ohne Angabe. |
| `<sekunden>` | Positional | Zahl größer `0` | Nein | – | Dauer. Bei `0` oder einer negativen Zahl wartet das Skript auf einen Klick. |

### Laufzeit-, Event- und Savegame-Verhalten
- **Ausführung:** Das Skript steht, die Bühne läuft weiter: Tweens, Physik, Steuerung und Animationen arbeiten.
- **Klick:** Jede Pause lässt sich mit der Weiter-Eingabe überspringen, auch die mit Sekunden.
- **Zeit:** Die Dauer zählt in echter Zeit. `time_scale` ändert sie nicht.
- **Savegame:** Die Restzeit wird nicht gespeichert. Nach dem Laden wartet auch eine Pause mit Sekunden auf einen Klick.
- **In `spawn_cutscene`:** Dort wartet nur `pause <sekunden>`, und `time_scale` wirkt auf die Dauer. `pause` ohne Zahl wird übersprungen.

### Minimalbeispiel
```vjava
label start:
    "Warte kurz."
    pause 1.5
    "Weiter geht es."
    return
```

### Typische Fehler und Hinweise
- `pause hard` verhindert das Überspringen nicht.
- `pause hard 2` ist ein Fehler: `Invalid number for pause: 'hard 2'`.
- Willst du auf eine Bewegung warten, nimm [`wait_move`](bewegung-und-physik.md#wait_move).

### Siehe auch
[`time_scale`](#time_scale), [Kontrollfluss](kontrollfluss.md)

## `camera`

**Kategorie:** Bühne 2D | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `CameraFollowStatement`, `CameraClampStatement`

### Kurzbeschreibung
Verschiebt den Hintergrund passend zur Lage eines Sprites. So wirkt es, als folge eine Kamera der Figur.

### Syntax
```text
camera follow <tag> [smooth <faktor>]
camera clamp <x1> <y1> <x2> <y2>
camera stop
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `follow` | Unterform | Schlüsselwort | – | – | Startet die Verfolgung. Ein neues `follow` ersetzt das alte. |
| `<tag>` | Positional (`follow`) | Sprite-Tag | Ja | – | Sprite, dem die Kamera folgt. |
| `smooth` | Named (`follow`) | Zahl ab `0` | Nein | `5.0` | Tempo pro Sekunde. Größer heißt schneller. `0` oder weniger: Die Kamera sitzt sofort am Ziel. |
| `clamp` | Unterform | Schlüsselwort | – | – | Begrenzt den Kameraversatz. |
| `<x1>` `<y1>` `<x2>` `<y2>` | Positional (`clamp`) | Zahlen | Ja | – | Kleinster und größter Versatz in Pixeln. Vertauschte Werte ordnet die Engine selbst. |
| `stop` | Unterform | Schlüsselwort | – | – | Beendet die Verfolgung. |

### Laufzeit-, Event- und Savegame-Verhalten
- **Versatz:** Ziel ist `x − 960` und `y − 540`, gemessen am Ankerpunkt des Sprites. In jedem Schritt nähert sich der Versatz um den Anteil `1 − e^(−smooth · dt)`.
- **Wirkung:** Der Hintergrund rückt um den negativen Versatz. **Sprites, Zonen und Wände verschieben sich nicht.** Die verfolgte Figur läuft also weiter über den Bildschirm.
- **`clamp`:** Die Werte begrenzen den Versatz, nicht die Weltkoordinaten. Bei einem Hintergrund von 3840 × 1080 Pixeln passt `camera clamp 0 0 1920 0`. `clamp` wirkt nur zusammen mit `follow`.
- **`stop`:** Der Hintergrund bleibt an der letzten Stelle stehen. Zurück an den Anfang bringt ihn ein neues `scene`. Die Grenze aus `clamp` bleibt bis zum nächsten `scene` gesetzt.
- **Savegame:** Ziel, `smooth` und Versatz werden gespeichert. Die Grenze aus `clamp` wird **nicht** gespeichert. Setze sie nach dem Laden neu.

### Minimalbeispiel
```vjava
label start:
    spawn held "assets/images/sprites/held.png" at 200 700
    wasd_init held speed 300
    camera follow held smooth 4
    camera clamp 0 0 1920 0
    "Lauf nach rechts."
    camera stop
    return
```

### Typische Fehler und Hinweise
- `Expected 'camera follow <tag> [smooth <factor>]'`: Der Tag fehlt oder die Unterform ist unbekannt.
- `Expected 'camera clamp <x1> <y1> <x2> <y2>'`: Es sind nicht genau vier Zahlen.
- Ohne Hintergrund aus `scene` hat `camera` keine sichtbare Wirkung.

### Siehe auch
[`wasd_init`](bewegung-und-physik.md#wasd_init), [Bühne in 3D](buehne-3d.md)

## `shake`

**Kategorie:** Bühne 2D | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ShakeLayerStatement`

### Kurzbeschreibung
Startet das Wackeln einer einzelnen Ebene. Die Engine berechnet den Versatz, **zeichnet ihn aber derzeit nicht**. Für sichtbares Wackeln nimm [`with vpunch`](#with) oder `with hpunch`.

### Syntax
```text
shake <ebene> [amp <pixel>] [dur <sekunden>]
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<ebene>` | Positional | `background`, `master`, `foreground`, `screens`, `overlay`, `modal`, `toast`, `inspector` oder eine eigene Ebene | Ja | – | Name der Ebene. Sprites liegen in `master`. |
| `amp` | Named | Zahl ab `0` | Nein | `20` | Ausschlag in Pixeln waagerecht. Senkrecht sind es 70 % davon. Negative Werte zählen als `0`. |
| `dur` | Named | Zahl größer `0` | Nein | `0.4` | Dauer in Sekunden. `0` oder weniger beendet das Wackeln. |
| `duration` | Named | wie `dur` | Nein | `0.4` | Anderer Name für `dur`. |

### Laufzeit-, Event- und Savegame-Verhalten
- **Ausführung:** sofort. Der Versatz klingt ab und endet nach `dur`. Er ist nur über die Java-Methode `SceneGraph.getLayerShakeOffset` lesbar.
- **Zeit:** `time_scale` wirkt nicht.
- **Savegame:** Flüchtig.

### Minimalbeispiel
```vjava
label start:
    shake master amp 12 dur 0.6
    "Das Beben ist nur per Java lesbar."
    return
```

### Typische Fehler und Hinweise
- Eine unbekannte Ebene führt zu keiner Meldung.
- Ein Schlüsselwort ohne Wert am Zeilenende wird still übergangen.
- `Unknown option in 'shake'`: Erlaubt sind nur `amp`, `dur` und `duration`.

### Siehe auch
[`with`](#with)

## `time_scale`

**Kategorie:** Bühne 2D | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `TimeScaleStatement`

### Kurzbeschreibung
Stellt Zeitlupe oder Zeitraffer ein.

### Syntax
```text
time_scale <faktor>
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<faktor>` | Positional | Zahl ab `0` | Ja | `1.0` zu Spielbeginn | `0.5` ist halbes Tempo, `2` doppeltes, `0` hält an. Negative Zahlen zählen als `1`. |

### Laufzeit-, Event- und Savegame-Verhalten
- **Betroffen:** Tweens, Steuerung, Physik, Patrouille, Verfolgung, ATL-Animationen, `after`-Timer, `spawn_cutscene`, 3D-Bühne und Spielcode in Java.
- **Nicht betroffen:** `pause` im Hauptskript, Zeitlimit von Menüs, Transitions, Bildschirmwackeln und Ton.
- **Dauer:** bis zum nächsten `time_scale` oder `scene`.
- **Savegame:** Nicht gespeichert. Nach dem Laden gilt `1`.

### Minimalbeispiel
```vjava
label start:
    spawn ball "assets/images/sprites/ball.png" at 100 400
    time_scale 0.3
    move ball to 1500 400 duration 1.0
    wait_move ball
    time_scale 1.0
    "Zeitlupe vorbei."
    return
```

### Typische Fehler und Hinweise
- Mit `time_scale 0` endet kein Tween. Ein [`wait_move`](bewegung-und-physik.md#wait_move) wartet dann ewig.

### Siehe auch
[`pause`](#pause), [`after`](kontrollfluss.md#after)

## `attach`

**Kategorie:** Bühne 2D | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `AttachStatement`

### Kurzbeschreibung
Hängt einen Sprite an einen anderen, zum Beispiel ein Schwert an eine Hand.

### Syntax
```text
attach <kind> to <eltern> [offset <x> <y>]
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<kind>` | Positional | Sprite-Tag | Ja | – | Sprite, der folgt. |
| `to` | Schlüsselwort | – | Ja | – | Trennt Kind und Eltern. |
| `<eltern>` | Positional | Sprite-Tag | Ja | – | Sprite, dem gefolgt wird. |
| `offset` | Named | zwei Zahlen | Nein | `0 0` | Abstand der Ankerpunkte in Pixeln. Er dreht sich mit dem Eltern-Sprite. |

### Laufzeit-, Event- und Savegame-Verhalten
- **Ausführung:** sofort und danach in jedem Bewegungsschritt. Position und Drehung des Kindes werden dabei überschrieben. Größe und Deckkraft bleiben eigen.
- **Ende:** mit `scene`, mit `despawn` von Kind oder Eltern oder durch ein neues `attach` für dasselbe Kind.
- **Savegame:** Die Verbindung wird **nicht** gespeichert, nur die aktuelle Lage beider Sprites. Führe `attach` nach dem Laden erneut aus.

### Minimalbeispiel
```vjava
label start:
    spawn held "assets/images/sprites/held.png" at 300 500
    spawn schwert "assets/images/sprites/schwert.png" at 0 0
    attach schwert to held offset 60 40
    move held to 1200 500 duration 2.0
    "Das Schwert wandert mit."
    return
```

### Typische Fehler und Hinweise
- `Expected 'attach <child> to <parent> [offset <x> <y>]'`: `to` oder ein Tag fehlt.
- `offset` mit nur einer Zahl wird still übergangen. Dann gilt `0 0`.

### Siehe auch
[`spawn`](#spawn), [`rotate`](bewegung-und-physik.md#rotate)

## `ysort`

**Kategorie:** Bühne 2D | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `YSortStatement`

### Kurzbeschreibung
Zeichnet Sprites mit größerem `ypos` weiter vorn. Das passt für Spiele mit Blick von schräg oben.

### Syntax
```text
ysort <true|false>
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<true\|false>` | Positional | `true` oder `false`, Groß- und Kleinschreibung egal | Ja | `false` zu Spielbeginn | Schaltet die Sortierung ein oder aus. |

### Laufzeit-, Event- und Savegame-Verhalten
- **Ausführung:** sofort, für die Sprite-Ebene `master`. Ohne `ysort` liegt der zuletzt gezeigte Sprite vorn.
- **Dauer:** bis zum nächsten `ysort`. Auch `scene` ändert die Einstellung nicht.
- **Savegame:** Nicht gespeichert. Beim Laden bleibt die gerade aktive Einstellung stehen.

### Minimalbeispiel
```vjava
label start:
    ysort true
    spawn baum "assets/images/sprites/baum.png" at 600 300
    spawn held "assets/images/sprites/held.png" at 620 200
    wasd_init held
    "Lauf vor und hinter den Baum."
    return
```

### Typische Fehler und Hinweise
- Verglichen wird `ypos`, also der Ankerpunkt, nicht die Fußkante. Bei verschieden hohen Bildern setze den Anker mit einem `transform` und `yanchor 1.0` an die Füße.
- Sprites, die nur über `xalign`/`yalign` stehen (etwa `at left`), haben `ypos 0` und liegen hinten.

### Siehe auch
[`spawn`](#spawn), [Positionen](#positionen)

## `anim_state`

**Kategorie:** Bühne 2D | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `AnimStateStatement`

### Kurzbeschreibung
Wechselt das Bild eines Sprites von selbst, je nachdem ob er steht, läuft oder springt.

### Syntax
```text
anim_state <tag> [idle <attribut>] [walk <attribut>] [jump <attribut>]
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<tag>` | Positional | Sprite-Tag | Ja | – | Sprite, der gesteuert wird. |
| `idle` | Named | ein Attribut | Nein | `idle` | Bild im Stand. |
| `walk` | Named | ein Attribut | Nein | `walk` | Bild beim Laufen. |
| `jump` | Named | ein Attribut | Nein | `jump` | Bild in der Luft. |

### Laufzeit-, Event- und Savegame-Verhalten
- **Auswahl in dieser Reihenfolge:**
  1. `jump`: Der Sprite hat einen Körper aus `physics_init` und steht nicht auf dem Boden.
  2. `walk`: Die Steuerung aus `wasd_init` bewegt ihn waagerecht, oder ein `move`, `move_by` oder `move_path` läuft.
  3. `idle`: in allen anderen Fällen.
- **Bildwechsel:** Beim Wechsel wird das Bild `<tag> <attribut>` geladen. Bei `layeredimage` wird das Attribut gesetzt.
- **Savegame:** Die Zuordnung wird **nicht** gespeichert. Führe `anim_state` nach dem Laden erneut aus.

### Minimalbeispiel
<!-- verify: skip Bilddateien fehlen im Prüfprojekt -->
```vjava
image held steht = "assets/images/sprites/held_steht.png"
image held rennt = "assets/images/sprites/held_rennt.png"
image held springt = "assets/images/sprites/held_springt.png"

label start:
    show held steht
    wasd_init held auto_flip true
    physics_init held ground_y 700
    anim_state held idle steht walk rennt jump springt
    "Lauf und spring."
    return
```

### Typische Fehler und Hinweise
- Läuft der Sprite nur nach oben oder unten, bleibt es bei `idle`.
- `patrol` und `follow` zählen nicht als Laufen.
- Ein Schlüsselwort ohne Wert am Zeilenende wird still übergangen.

### Siehe auch
[`wasd_init`](bewegung-und-physik.md#wasd_init), [`physics_init`](bewegung-und-physik.md#physics_init), [`layeredimage`](deklarationen.md#layeredimage)

## `spawn`

**Kategorie:** Bühne 2D | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `SpawnStatement`

### Kurzbeschreibung
Setzt einen Sprite mit frei gewähltem Tag und Bild auf die Bühne, auf Wunsch gleich an Koordinaten.

### Syntax
```text
spawn <tag> <bild> [at <x> <y>]
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<tag>` | Positional | Name | Ja | – | Tag des neuen Sprites. |
| `<bild>` | Positional | Bildname oder Pfad, mit oder ohne Anführungszeichen | Ja | – | Bild. Der Name darf vom Tag abweichen. |
| `at` | Named | zwei Zahlen | Nein | unten in der Mitte | `xpos` und `ypos` der linken oberen Ecke. |

### Laufzeit-, Event- und Savegame-Verhalten
- **Ausführung:** sofort, ohne Transition.
- **Nebeneffekte:** Gibt es den Tag schon, wird er zuerst mit allen Einstellungen entfernt, wie bei [`despawn`](#despawn).
- **Savegame:** Tag, Bildpfad und Lage werden gespeichert. Beim Laden holt die Engine das Bild aber über den **Tag**. Heißt das Bild anders, erscheint das Ersatzbild. Lege deshalb für Sprites, die einen Spielstand überdauern sollen, eine `image`-Definition mit dem Namen des Tags an.

### Minimalbeispiel
```vjava
label start:
    spawn muenze1 "assets/images/sprites/muenze.png" at 400 600
    spawn muenze2 "assets/images/sprites/muenze.png" at 700 600
    "Zwei Münzen."
    despawn muenze1
    return
```

### Typische Fehler und Hinweise
- `Expected 'spawn <tag> <assetOrTag> [at <x> <y>]'`: Tag oder Bild fehlt.
- `at` mit nur einer Zahl wird still übergangen.
- Registriere Auslöser wie `on_overlap` erst **nach** `spawn`. Ein `spawn` löscht alle Einstellungen, die den Tag nennen.
- Der Linter prüft nicht, ob das Bild existiert.

### Siehe auch
[`despawn`](#despawn), [`show`](#show), [`attach`](#attach)

## `despawn`

**Kategorie:** Bühne 2D | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `DespawnStatement`

### Kurzbeschreibung
Entfernt einen Sprite samt allen Einstellungen, die an seinem Tag hängen.

### Syntax
```text
despawn <tag>
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<tag>` | Positional | Sprite-Tag | Ja | – | Sprite aus `spawn` oder `show`. |

### Laufzeit-, Event- und Savegame-Verhalten
- **Ausführung:** sofort, ohne Transition.
- **Nebeneffekte:** Entfernt Tweens, `wasd_init`, `physics_init`, `point_click_init`, `patrol`, `follow`, `attract`, `attach`, `anim_state`, `knockback`, Plattform, Maske, Hitbox und alle Auslöser aus `on_collide`, `on_overlap`, `on_interact` und `on_tween_end`, in denen der Tag vorkommt. Folgt die Kamera dem Tag, endet die Verfolgung. Wände und Zonen mit eigener ID bleiben.
- **Savegame:** Der Sprite fehlt danach im Spielstand.

### Minimalbeispiel
```vjava
label start:
    spawn stern "assets/images/sprites/stern.png" at 900 300
    "Nimm den Stern."
    despawn stern
    "Eingesammelt."
    return
```

### Typische Fehler und Hinweise
- `Expected 'despawn <tag>'`: Es ist genau ein Tag erlaubt.
- Ist der Tag nicht sichtbar, werden trotzdem seine Einstellungen gelöscht.

### Siehe auch
[`spawn`](#spawn), [`hide`](#hide)

## Positionen

`show <tag> at <name>` kennt sieben eingebaute Positionen. Groß- und Kleinschreibung ist egal. Ein `transform` des Projekts mit demselben Namen hat Vorrang.

`xalign` und `yalign` verteilen den freien Platz: `0` heißt linker oder oberer Rand, `0.5` Mitte, `1` rechter oder unterer Rand. Für die linke Kante gilt `x = xalign · (1920 − Bildbreite)`, für die obere `y = yalign · (1080 − Bildhöhe)`.

| Name | Waagerecht | Senkrecht | Lage |
| :--- | :--- | :--- | :--- |
| `left` | `xalign 0.15` | `yalign 1.0` | links, unten aufgesetzt |
| `center` | `xalign 0.5` | `yalign 1.0` | Mitte, unten aufgesetzt. Standard für neue Sprites |
| `truecenter` | `xalign 0.5` | `yalign 0.5` | genau in der Bildmitte |
| `right` | `xalign 0.85` | `yalign 1.0` | rechts, unten aufgesetzt |
| `offscreenleft` | `xpos -600` | `yalign 1.0` | links außerhalb. Bilder über 600 Pixel Breite ragen noch ins Bild |
| `offscreenright` | `xpos 2520` | `yalign 1.0` | rechts außerhalb |
| `reset` | `xpos 0` | `ypos 0` | links oben, alle Werte auf Anfang |

Eigene Positionen legst du mit [`transform`](deklarationen.md#transform) an:

<!-- verify: skip Bilddatei fehlt im Prüfprojekt -->
```vjava
image lena = "assets/images/char/lena.png"

transform fenster:
    xalign 0.7
    yalign 1.0
    zoom 0.8

label start:
    show lena at fenster
    "Lena steht am Fenster."
    return
```

Sobald eine Anweisung aus [Bewegung und Physik](bewegung-und-physik.md) den Sprite bewegt, rechnet die Engine `xalign`/`yalign` in feste `xpos`/`ypos` um. Der Sprite springt dabei nicht.

## Transitions

Eine Transition beschreibt, wie das alte Bild ins neue übergeht. Sie steht hinter `with` an `scene`, `show` und `hide`.

**Stand in Version 1.5.0:** Die Engine liest den Ausdruck, merkt sich das alte Bild und zählt die Zeit. Den Übergang **zeichnet sie auf dem Bildschirm noch nicht**: Der fertige Überblend-Schritt (`TransitionManager.renderComposite`) wird im Desktop-Spiel nirgends aufgerufen. Sichtbar ist deshalb ein harter Wechsel. Nur `vpunch` und `hpunch` sieht man. Die Spalte „Wirkung“ unten beschreibt, was der Überblend-Shader für jede Transition berechnet.

**Regeln:**

- Groß- und Kleinschreibung und Unterstriche im Namen sind egal: `wipeleft`, `WipeLeft` und `wipe_left` sind gleich.
- Ohne Klammern oder ohne Zahl gilt die Dauer `0.5` Sekunden. Negative Dauern zählen als `0`.
- Bei allen Transitions mit Dauer darfst du die Zahl auch benennen: `dissolve(time=0.8)` oder `dissolve(duration=0.8)`.
- Unbekannte benannte Argumente und überzählige Zahlen werden still übergangen.
- Ein ungültiger Ausdruck stoppt das Skript nicht. Die Engine schreibt die Warnung `Ignoring invalid transition expression` und setzt das neue Bild ohne Transition.
- Das Skript wartet nicht. Folgen zwei Transitions direkt aufeinander, ersetzt die zweite die erste. Schreibe `pause` dazwischen, wenn beide ablaufen sollen.
- An einer Dialogzeile und als eigene Zeile wirken nur `vpunch` und `hpunch`, siehe [`with`](#with).
- Farben gehören in **Anführungszeichen**: `"#ffffff"`. Ohne Anführungszeichen beginnt `#` einen Kommentar, der Rest der Zeile fällt weg und der Ausdruck ist ungültig. Ohne `#` geht es auch so: `fade(0.5, ffffff)`.
- Transitions sind flüchtig und stehen nicht im Savegame.

### Übersicht

| Ausdruck | Argumente | Wirkung |
| :--- | :--- | :--- |
| `none` | keine | Harter Wechsel. |
| `dissolve(t)` | Dauer | Gleichmäßige Überblendung. |
| `dissolvecurve(t)` | Dauer | Überblendung mit weichem Anfang und Ende, in der Mitte leicht aufgehellt. |
| `fade(...)` | siehe [`fade`](#fade) | Blendet zu einer Farbe und wieder auf. |
| `flashwhite(t)` | Dauer | Weißer Blitz nach 15 % der Zeit, dann erscheint das neue Bild. |
| `pixellate(t)`, `pixelate(t)` | Dauer | Das Bild wird grob gepixelt und wieder fein. |
| `move(t)` | Dauer | Überblendung mit der Kurve `ease_in_out`. Sprites wandern **nicht**. |
| `ease(t)` | Dauer | Überblendung mit der Kurve `ease`. |
| `easein(t)` | Dauer | Überblendung, die langsam beginnt. |
| `easeout(t)` | Dauer | Überblendung, die langsam endet. |
| `easeinout(t)` | Dauer | Überblendung, die langsam beginnt und endet. |
| `wipeleft(t)` | Dauer | Eine Kante läuft von rechts nach links und deckt das neue Bild auf. |
| `wiperight(t)` | Dauer | Kante von links nach rechts. |
| `wipeup(t)` | Dauer | Kante von unten nach oben. |
| `wipedown(t)` | Dauer | Kante von oben nach unten. |
| `slideleft(t)` | Dauer | Das neue Bild schiebt sich von rechts über das stehende alte. |
| `slideright(t)` | Dauer | Das neue Bild schiebt sich von links über das alte. |
| `pushleft(t)` | Dauer | Das neue Bild schiebt das alte nach links hinaus. |
| `pushright(t)` | Dauer | Das neue Bild schiebt das alte nach rechts hinaus. |
| `pushup(t)` | Dauer | Das neue Bild schiebt das alte nach oben hinaus. |
| `irisin(t)` | Dauer | Das alte Bild schrumpft in einem Kreis zur Mitte. |
| `irisout(t)` | Dauer | Das neue Bild wächst in einem Kreis aus der Mitte. |
| `blinds(t, n)` | siehe [`blinds` und `squares`](#blinds-und-squares) | Senkrechte Lamellen wie bei einer Jalousie. |
| `squares(t, n)` | siehe [`blinds` und `squares`](#blinds-und-squares) | Das neue Bild wächst aus vielen Quadraten. |
| `shatter(t)` | Dauer | Das alte Bild zerfällt in Scherben (8 Spalten) und fällt herab. |
| `imagedissolve(...)` | siehe [`imagedissolve`](#imagedissolve) | Überblendung nach einem Graustufenbild. |
| `multiple(...)` | siehe [`multiple`](#multiple) | Mehrere Transitions nacheinander. |
| `multipletransition(...)` | wie `multiple` | Anderer Name für `multiple`. |
| `vpunch` | keine | Bildschirmwackeln senkrecht, keine Überblendung. |
| `hpunch` | keine | Bildschirmwackeln waagerecht, keine Überblendung. |

Das gemeinsame Argument `t`:

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `t` | Positional oder Named (`time`, `duration`) | Sekunden, ab `0` | Nein | `0.5` | Gesamtdauer. Bei `0` wechselt das Bild sofort. |

### `fade`

```text
fade()
fade(<dauer>)
fade(<dauer>, <farbe>)
fade(<aus>, <ein>)
fade(<aus>, <halten>, <ein>)
fade(<aus>, <halten>, <ein>, <farbe>)
```

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<dauer>` | Positional oder Named (`time`, `duration`) | Sekunden | Nein | `0.5` | Gesamtdauer. |
| `<farbe>` | Positional oder Named (`color`) | Hex-Farbe, zum Beispiel `"#ff0000"` oder `ff0000` | Nein | `"#000000"` | Farbe in der Mitte des Übergangs. |
| `<aus>`, `<halten>`, `<ein>` | Positional | Sekunden | Nein | – | Werden zu einer Gesamtdauer addiert. Die Farbe ist immer genau zur Hälfte voll. Eine eigene Haltezeit gibt es nicht. |

### `blinds` und `squares`

```text
blinds([<dauer>] [, <anzahl>])
squares([<dauer>] [, <anzahl>])
```

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<dauer>` | Positional oder Named (`time`, `duration`) | Sekunden | Nein | `0.5` | Gesamtdauer. |
| `<anzahl>` | Positional oder Named (`slices`, `count`, `slicecount`) | ganze Zahl ab `1` | Nein | `16` | Zahl der Lamellen oder der Quadrate pro Zeile. Kleinere Werte zählen als `1`. |

### `imagedissolve`

```text
imagedissolve(<maske> [, <dauer>] [, <rampe>] [, <umkehren>])
```

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<maske>` | Positional oder Named (`image`, `mask`, `maskimage`) | Pfad in Anführungszeichen | Ja | – | Graustufenbild. Dunkle Stellen wechseln zuerst. Der Linter prüft, ob die Datei existiert. |
| `<dauer>` | Positional oder Named (`time`, `duration`) | Sekunden | Nein | `0.5` | Gesamtdauer. |
| `<rampe>` | Positional oder Named (`ramplen`, `ramp`, `ramplength`) | Graustufen `0` bis `255` | Nein | `8` | Breite der weichen Kante. |
| `<umkehren>` | Positional oder Named (`reverse`, `reversemask`) | `true` oder `false` | Nein | `false` | `true`: Helle Stellen wechseln zuerst. |

### `multiple`

```text
multiple(<transition>, ...<transition>)
multiple([<transition>, ...<transition>])
```

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<transition>` | Positional, variadisch | beliebige Transition außer `vpunch` und `hpunch` | Nein | – | Teile laufen nacheinander. Die Dauer ist die Summe. Jeder Teil blendet vom selben alten zum selben neuen Bild. Die Wörter `true` und `false` in der Liste werden übergangen. |

### Beispiel für Transitions

```vjava
label start:
    spawn held "assets/images/sprites/held.png" at 660 100
    spawn stern "assets/images/sprites/stern.png" at 200 200
    spawn mond "assets/images/sprites/mond.png" at 1500 200
    "Drei Bilder."
    hide stern with fade(1.0, "#ffffff")
    pause 1.0
    hide mond with blinds(0.8, 12)
    pause 0.8
    hide held with multiple(pixellate(0.4), dissolve(0.4))
    "Die Bühne ist leer."
    return
```

In Java heißt die Klasse [`Transition`](../api/pakete/de.swfdtf.graphics-14.md#transition). Dort lassen sich auch die Mitte von `irisin` und `irisout`, die Spaltenzahl von `shatter` und die Aufhellung von `dissolvecurve` einstellen. In vJava sind diese Werte fest.

## Easing-Funktionen

Eine Easing-Funktion bestimmt, wie sich eine Änderung über die Zeit verteilt. `t` ist der Zeitanteil von `0` bis `1`. vJava hat drei getrennte Sätze mit teils anderen Namen und Kurven.

### Kurven für Bewegung

Für `move`, `move_by`, `move_path`, `rotate` und `scale`, angegeben mit `ease` oder `easing`. Groß- und Kleinschreibung ist egal. Unbekannte Namen wirken wie `linear`; der Linter meldet `UNKNOWN_EASING`.

| Name | Formel | Verlauf |
| :--- | :--- | :--- |
| `linear` | `t` | Gleiches Tempo. Standard. |
| `ease_in` | `t²` | Beginnt langsam, endet schnell. |
| `ease_out` | `1 − (1 − t)²` | Beginnt schnell, endet langsam. |
| `ease_in_out` | bis zur Hälfte `2t²`, danach `1 − (2 − 2t)² / 2` | Beginnt und endet langsam. |
| `spring` | `1 − e^(−3.2t) · cos(1.5πt)` | Federt: schießt um knapp 15 % über das Ziel und kommt zurück. |

Die Schreibweisen ohne Unterstrich (`easein`, `easeout`, `easeinout`) gelten hier **nicht**.

### Kurven in ATL

Für Schritte in `transform` und im Block von `show`.

| Name im Schritt | Kurve | Verlauf |
| :--- | :--- | :--- |
| `linear` | `t` | Gleiches Tempo. |
| `ease` | `cubic-bezier(0.25, 0.1, 0.25, 1.0)` | Sanfter Anfang, langes Auslaufen. |
| `easein`, `ease_in` | `cubic-bezier(0.42, 0, 1, 1)` | Beginnt langsam. |
| `easeout`, `ease_out` | `cubic-bezier(0, 0, 0.58, 1)` | Endet langsam. |
| `easeinout`, `ease_in_out` | `cubic-bezier(0.42, 0, 0.58, 1)` | Beginnt und endet langsam. |
| `smoothstep` | `t² · (3 − 2t)` | Weicher Anfang und weiches Ende. |
| `ease_back` | `cubic-bezier(0.34, 1.56, 0.64, 1)` | Schießt leicht über das Ziel und kommt zurück. |
| `ease_bounce` | `t` | Der Name wird angenommen, läuft aber wie `linear`. |
| `ease_elastic` | `t` | Der Name wird angenommen, läuft aber wie `linear`. |

Mit `warp` gibt es zusätzlich freie Kurven. Sie gelten nur hinter `warp`:

| Name hinter `warp` | Bedeutung |
| :--- | :--- |
| `cubic_bezier(x1, y1, x2, y2)`, `cubicbezier(x1, y1, x2, y2)`, `bezier(x1, y1, x2, y2)` | Freie Bézier-Kurve. `x1` und `x2` müssen zwischen `0` und `1` liegen, sonst bricht das Skript ab. `y1` und `y2` dürfen darüber hinausgehen. |
| `ease-in`, `ease-out`, `ease-in-out`, `easeback` | Andere Schreibweisen der Kurven oben. |
| jeder andere Name | wirkt wie `linear` |

`warp` nimmt auch alle Namen der ersten Tabelle.

<!-- verify: skip Bilddatei fehlt im Prüfprojekt -->
```vjava
image ball = "assets/images/sprites/ball.png"

transform hopsen:
    xalign 0.5
    ypos 700
    warp cubic_bezier(0.2, 0.8, 0.4, 1.0) 0.5 ypos 300
    easein 0.5 ypos 700
    repeat 3

label start:
    show ball at hopsen
    "Der Ball hüpft dreimal."
    return
```

### Kurven in Transitions

Die Transitions `move`, `ease`, `easein`, `easeout` und `easeinout` nutzen dieselben Kurven wie ATL. Alle anderen Transitions laufen mit gleichem Tempo; `dissolvecurve` glättet mit `smoothstep`.
