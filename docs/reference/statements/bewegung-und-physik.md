# Bewegung und Physik

Diese Seite beschreibt alle Anweisungen, die Sprites bewegen, steuern und aufeinander reagieren lassen. Bilder zeigst du vorher mit [`show`](buehne-2d.md#show) oder [`spawn`](buehne-2d.md#spawn).

## Grundlagen

- **Koordinaten:** Die Bühne ist logisch 1920 × 1080 Pixel groß, der Ursprung liegt links oben, `y` wächst nach unten.
- **Ankerpunkt:** Alle Positionen meinen den Ankerpunkt. Ohne eigene Angabe ist das die **linke obere Ecke** des Sprites. Mit einem `transform` und `yanchor 1.0` verlegst du ihn an die Füße.
- **Tween:** eine Bewegung von einem Start- zu einem Zielwert über eine feste Zeit.
- **Zahlen** sind feste Werte. Variablen und Rechnungen sind nicht erlaubt; der Parser meldet sonst `Invalid number for ...`.
- **Kein Warten:** Außer `wait_move` hält keine Anweisung das Skript an.
- **Reihenfolge:** Zeige zuerst den Sprite, dann richte ihn ein. Ein `spawn` löscht alle Einstellungen, die seinen Tag nennen. Ein `scene` löscht **alle** Einstellungen dieser Seite.
- **Kontext „Label-Block“:** Die Anweisung steht eingerückt in einem `label` oder in einem Block darin, zum Beispiel in `if`, `menu` oder `repeat`.
- **Visual-Graph-Support:** Der Node-Editor übernimmt keine Anweisung dieser Seite: Beim Export aus dem Graphen fehlen sie. Die Block-Ansicht lehnt Skripte damit ab.
- **Fehlersuche:** `F9` blendet im laufenden Spiel Hitboxen und Auslösezonen ein.

### Ablauf pro Bild

Die Engine teilt jedes Bild in gleiche Schritte von höchstens 1/120 Sekunde (maximal 64 Schritte). In jedem Schritt gilt diese Reihenfolge:

```mermaid
flowchart TD
    A[Tweens] --> B[Bewegliche Plattformen]
    B --> C[patrol] --> D[follow] --> E[attract]
    E --> F[wasd_init] --> G[knockback] --> H[physics_init]
    H --> I[attach] --> J[anim_state] --> K[camera follow]
    K --> L[on_interact] --> M[on_collide, on_overlap, trigger_zone]
```

`time_scale` wirkt auf alle diese Schritte. Die Bewegung läuft auch weiter, während eine Dialogzeile oder eine Pause steht.

### Tasten

| Aktion | Tasten ab Werk | Gamepad |
| :--- | :--- | :--- |
| nach oben | `W` | linker Stick nach oben |
| nach unten | `S`, `↓` | linker Stick nach unten |
| nach links | `A`, `←` | linker Stick nach links |
| nach rechts | `D`, `→` | linker Stick nach rechts |
| Sprung | Leertaste, `W`, `↑` | keine Taste |
| Interaktion | `E` | keine Taste |

Die Pfeiltaste `↑` springt, bewegt aber nicht nach oben. Der Stick kennt nur „an“ und „aus“: Jeder Ausschlag über 15 % ergibt volles Tempo. Solange ein modaler Screen offen ist, kommt keine Eingabe an; Physik und Tweens laufen dann trotzdem weiter. Die Leertaste schaltet zugleich den Dialog weiter.

### Labels als Reaktion

Mehrere Anweisungen starten ein Label:

- **`jump`** springt zum Label. Der Aufrufstapel wird geleert, eine offene Dialogzeile oder ein offenes Menü verschwindet.
- **`call`** führt das Label aus und kehrt mit `return` oder am Ende des Labels zurück. Danach steht der vorherige Zustand wieder da. Zeigt das Label selbst Dialog, erscheint anschließend die unterbrochene Zeile noch einmal.

Fehlt das Label, schreibt die Engine nur eine Warnung ins Protokoll. Der Linter prüft die Ziele von `on_collide` (`MISSING_COLLIDE_TARGET`), `on_overlap` (`MISSING_OVERLAP_TARGET`) und `trigger_zone` (`MISSING_TRIGGER_TARGET`).

### Speichern und Laden

Der Spielstand enthält alle sichtbaren Sprites mit ihrer aktuellen Lage. Von den Einstellungen dieser Seite überlebt nur ein Teil:

| Wird gespeichert | Wird nicht gespeichert |
| :--- | :--- |
| `wasd_init` (ohne `auto_flip` und `dash_key`) | laufende Tweens aus `move`, `move_by`, `move_path`, `rotate`, `scale` |
| `physics_init` samt Fallgeschwindigkeit | `on_tween_end`, `on_interact` |
| `on_collide`, `on_overlap`, `trigger_zone` | `patrol`, `attract`, `point_click_init` |
| `solid_platform` und die Plattform-Eigenschaft von `moving_platform` | die Bewegung von `moving_platform` |
| `collision_mask`, `hitbox` | `collider`, `climb_zone`, `surface_friction` |
| `follow` | `knockback`, `impulse` als laufender Schub |

Rollback nutzt dieselben Daten und verhält sich genauso. Lege die Einrichtung in ein eigenes Label und rufe es nach dem Laden erneut auf, wenn du die rechte Spalte brauchst.

## `move`

**Kategorie:** Bewegung | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `MoveStatement`

### Kurzbeschreibung
Bewegt einen Sprite geradlinig zu einem festen Punkt.

### Syntax
```text
move <tag> [to] <x> <y> [duration <sekunden>] [ease <kurve>]
move <tag> rel <x> <y> [duration <sekunden>] [ease <kurve>]
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<tag>` | Positional | Sprite-Tag | Ja | – | Sprite, der sich bewegt. |
| `to` | Schlüsselwort | – | Nein | – | Nur für die Lesbarkeit. |
| `rel` | Schlüsselwort | – | Nein | – | `<x>` und `<y>` sind Anteile der Bühne: `0.5 0.5` ist der Punkt 960, 540. |
| `<x>`, `<y>` | Positional | Zahlen | Ja | – | Ziel des Ankerpunkts in Pixeln, bei `rel` als Anteil. |
| `duration` | Named | Sekunden | Nein | `0` | Dauer. `0` oder weniger setzt den Sprite sofort ans Ziel. |
| `ease` | Named | `linear`, `ease_in`, `ease_out`, `ease_in_out`, `spring` | Nein | `linear` | [Easing-Kurve](buehne-2d.md#kurven-für-bewegung). |
| `easing` | Named | wie `ease` | Nein | `linear` | Anderer Name für `ease`. |

### Laufzeit-, Event- und Savegame-Verhalten
- **Ausführung:** Die Bewegung startet sofort an der aktuellen Lage.
- **Nebeneffekte:** Pro Tag läuft höchstens eine Positionsbewegung. Ein neues `move`, `move_by` oder `move_path` ersetzt die alte. Am Ende feuern `wait_move` und `on_tween_end`.
- **Sprite nicht sichtbar:** Die Bewegung wird vorgemerkt und beginnt, sobald der Tag erscheint.
- **Savegame:** Die aktuelle Lage wird gespeichert, der Tween nicht. Nach dem Laden bleibt der Sprite unterwegs stehen.

### Minimalbeispiel
```vjava
label start:
    spawn held "assets/images/sprites/held.png" at 200 500
    move held to 1400 500 duration 1.5 ease ease_in_out
    wait_move held
    move held rel 0.5 0.4 duration 1.0
    "Angekommen."
    return
```

### Typische Fehler und Hinweise
- `Expected coordinates '<x> <y>' in 'move' statement`: Es fehlt eine Zahl.
- `Unknown option in 'move' statement`: Erlaubt sind nur `duration`, `ease` und `easing`.
- Der Linter meldet negative Dauern (`INVALID_MOVE_DURATION`) und unbekannte Kurven (`UNKNOWN_EASING`). Unbekannte Kurven wirken wie `linear`.
- Tweens beachten keine Wände aus `collider`.

### Siehe auch
[`move_by`](#move_by), [`move_path`](#move_path), [`wait_move`](#wait_move), [`parallel`](kontrollfluss.md#parallel)

## `move_by`

**Kategorie:** Bewegung | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `MoveStatement`

### Kurzbeschreibung
Verschiebt einen Sprite um einen Abstand, ausgehend von seiner aktuellen Lage.

### Syntax
```text
move_by <tag> <dx> <dy> [duration <sekunden>] [ease <kurve>]
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<tag>` | Positional | Sprite-Tag | Ja | – | Sprite, der sich bewegt. |
| `<dx>`, `<dy>` | Positional | Zahlen | Ja | – | Abstand in Pixeln. Negativ heißt nach links oder oben. |
| `duration` | Named | Sekunden | Nein | `0` | Dauer. `0` oder weniger wirkt sofort. |
| `ease` | Named | `linear`, `ease_in`, `ease_out`, `ease_in_out`, `spring` | Nein | `linear` | [Easing-Kurve](buehne-2d.md#kurven-für-bewegung). |
| `easing` | Named | wie `ease` | Nein | `linear` | Anderer Name für `ease`. |

### Laufzeit-, Event- und Savegame-Verhalten
- **Ausführung und Savegame:** wie bei [`move`](#move). Der Startpunkt zählt in dem Moment, in dem die Bewegung beginnt.

### Minimalbeispiel
```vjava
label start:
    spawn stern "assets/images/sprites/stern.png" at 900 400
    move_by stern 0 -40 duration 0.3 ease ease_out
    wait_move stern
    move_by stern 0 40 duration 0.3 ease ease_in
    "Der Stern hüpft."
    return
```

### Typische Fehler und Hinweise
- `to` und `rel` sind hier nicht erlaubt: `Invalid number for move_by x: 'to'`.
- Startest du `move_by` mitten in einer laufenden Bewegung, zählt der Zwischenstand. Warte mit `wait_move`, wenn du exakte Endpunkte brauchst.

### Siehe auch
[`move`](#move), [`wait_move`](#wait_move)

## `move_path`

**Kategorie:** Bewegung | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `MovePathStatement`

### Kurzbeschreibung
Bewegt einen Sprite auf einer Bézier-Kurve, zum Beispiel für einen Wurf.

### Syntax
```text
move_path <tag> <x1> <y1> <x2> <y2> <x3> <y3> [duration <sekunden>] [ease <kurve>]
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<tag>` | Positional | Sprite-Tag | Ja | – | Sprite, der sich bewegt. |
| `<x1>`, `<y1>` | Positional | Zahlen | Ja | – | Erster Kontrollpunkt. Er zieht die Kurve an, liegt aber nicht auf ihr. |
| `<x2>`, `<y2>` | Positional | Zahlen | Ja | – | Zweiter Kontrollpunkt. |
| `<x3>`, `<y3>` | Positional | Zahlen | Ja | – | Endpunkt. |
| `duration` | Named | Sekunden | Nein | `0` | Dauer. `0` oder weniger setzt den Sprite sofort ans Ende. |
| `ease` | Named | `linear`, `ease_in`, `ease_out`, `ease_in_out`, `spring` | Nein | `linear` | [Easing-Kurve](buehne-2d.md#kurven-für-bewegung). |
| `easing` | Named | wie `ease` | Nein | `linear` | Anderer Name für `ease`. |

### Laufzeit-, Event- und Savegame-Verhalten
- **Ausführung und Savegame:** wie bei [`move`](#move). Startpunkt ist die aktuelle Lage. Der Sprite dreht sich nicht mit der Kurve.

### Minimalbeispiel
```vjava
label start:
    spawn ball "assets/images/sprites/ball.png" at 200 800
    move_path ball 500 100 1200 100 1600 800 duration 1.4
    wait_move ball
    "Gefangen."
    return
```

### Typische Fehler und Hinweise
- `Expected 'move_path <tag> <x1> <y1> <x2> <y2> <x3> <y3> ...`: Es sind weniger als sechs Zahlen.

### Siehe auch
[`move`](#move), [`rotate`](#rotate)

## `rotate`

**Kategorie:** Bewegung | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `RotateStatement`

### Kurzbeschreibung
Dreht einen Sprite auf dem kürzesten Weg zu einem Winkel.

### Syntax
```text
rotate <tag> [to] <grad> [duration <sekunden>] [ease <kurve>]
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<tag>` | Positional | Sprite-Tag | Ja | – | Sprite, der sich dreht. |
| `to` | Schlüsselwort | – | Nein | – | Nur für die Lesbarkeit. |
| `<grad>` | Positional | Zahl in Grad | Ja | – | Zielwinkel, kein Zusatzwinkel. |
| `duration` | Named | Sekunden | Nein | `0` | Dauer. `0` oder weniger dreht sofort. |
| `ease` | Named | `linear`, `ease_in`, `ease_out`, `ease_in_out`, `spring` | Nein | `linear` | [Easing-Kurve](buehne-2d.md#kurven-für-bewegung). |
| `easing` | Named | wie `ease` | Nein | `linear` | Anderer Name für `ease`. |

### Laufzeit-, Event- und Savegame-Verhalten
- **Ausführung:** läuft neben `move` und `scale`. Ein neues `rotate` ersetzt das alte.
- **Weg:** nie mehr als 180 Grad. Von `0` nach `270` dreht der Sprite um 90 Grad rückwärts.
- **Savegame:** Der aktuelle Winkel wird gespeichert, der Tween nicht.

### Minimalbeispiel
```vjava
label start:
    spawn rad "assets/images/sprites/rad.png" at 800 400
    rotate rad to 120 duration 0.5
    wait_move rad
    rotate rad to 240 duration 0.5
    wait_move rad
    rotate rad to 360 duration 0.5
    "Eine volle Drehung in drei Schritten."
    return
```

### Typische Fehler und Hinweise
- `rotate rad to 360` von `0` aus tut nichts, weil der kürzeste Weg null ist. Teile volle Drehungen auf.
- Eine Drehung ändert die Hitbox nicht. Kollisionen rechnen immer mit dem ungedrehten Rechteck.

### Siehe auch
[`scale`](#scale), [`wait_move`](#wait_move)

## `scale`

**Kategorie:** Bewegung | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ScaleStatement`

### Kurzbeschreibung
Vergrößert, verkleinert oder spiegelt einen Sprite.

### Syntax
```text
scale <tag> [to] <zoom> [duration <sekunden>] [ease <kurve>]
scale <tag> [to] <xzoom> <yzoom> [duration <sekunden>] [ease <kurve>]
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<tag>` | Positional | Sprite-Tag | Ja | – | Sprite, der seine Größe ändert. |
| `to` | Schlüsselwort | – | Nein | – | Nur für die Lesbarkeit. |
| `<zoom>` oder `<xzoom>` | Positional | Zahl | Ja | – | Faktor für die Breite. `1` ist die Originalgröße, ein negativer Wert spiegelt. |
| `<yzoom>` | Positional | Zahl | Nein | gleich `<xzoom>` | Faktor für die Höhe. |
| `duration` | Named | Sekunden | Nein | `0` | Dauer. `0` oder weniger wirkt sofort. |
| `ease` | Named | `linear`, `ease_in`, `ease_out`, `ease_in_out`, `spring` | Nein | `linear` | [Easing-Kurve](buehne-2d.md#kurven-für-bewegung). |
| `easing` | Named | wie `ease` | Nein | `linear` | Anderer Name für `ease`. |

### Laufzeit-, Event- und Savegame-Verhalten
- **Ausführung:** läuft neben `move` und `rotate`. Ein neues `scale` ersetzt das alte.
- **Nebeneffekte:** Setzt `xzoom` und `yzoom`. Ein `zoom` aus einem `transform` wird damit multipliziert. Hitboxen ohne eigene `hitbox` wachsen mit.
- **Savegame:** Die aktuelle Größe wird gespeichert, der Tween nicht.

### Minimalbeispiel
```vjava
label start:
    spawn herz "assets/images/sprites/herz.png" at 800 400
    scale herz to 1.4 duration 0.4 ease spring
    wait_move herz
    scale herz to 1.4 0.7 duration 0.2
    "Bumm."
    return
```

### Typische Fehler und Hinweise
- Mit dem üblichen Anker wächst der Sprite nach rechts unten. Für Wachstum aus der Mitte setze im `transform` `xanchor 0.5` und `yanchor 0.5`.

### Siehe auch
[`rotate`](#rotate), [`transform`](deklarationen.md#transform)

## `wait_move`

**Kategorie:** Bewegung | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `WaitMoveStatement`

### Kurzbeschreibung
Hält das Skript an, bis alle Tweens eines Sprites fertig sind.

### Syntax
```text
wait_move <tag>
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<tag>` | Positional | Sprite-Tag | Ja | – | Gewartet wird auf `move`, `move_by`, `move_path`, `rotate` und `scale` dieses Sprites. |

### Laufzeit-, Event- und Savegame-Verhalten
- **Ausführung:** Läuft kein Tween, geht es sofort weiter. Sonst wartet das Skript. Ein Klick überspringt das Warten **nicht**.
- **Savegame:** Lädst du einen Stand, der hier wartete, laufen die Tweens nicht mehr. Das Skript wartet dann auf einen Klick.

### Minimalbeispiel
```vjava
label start:
    spawn auto "assets/images/sprites/auto.png" at 0 700
    move auto to 1400 700 duration 2.0
    wait_move auto
    "Das Auto ist da."
    return
```

### Typische Fehler und Hinweise
- `patrol`, `follow`, `wasd_init` und Physik zählen nicht als Tween.
- Ist der Sprite nicht sichtbar, bleibt sein Tween stehen und das Skript hängt. Das passiert zum Beispiel, wenn ein Rückruf den Sprite mit `hide` verbirgt. `despawn` löscht dagegen den Tween und löst das Warten.
- Mit `time_scale 0` endet das Warten nie.
- In einem `parallel:`-Block laufen die Zeilen hinter `wait_move` trotzdem sofort. Gewartet wird erst nach dem Block.
- In einem Label aus `spawn_cutscene` hält `wait_move` nicht die Hintergrundszene an, sondern das Hauptskript. Nimm dort `pause` mit einer Zeit.

### Siehe auch
[`on_tween_end`](#on_tween_end), [`pause`](buehne-2d.md#pause)

## `on_tween_end`

**Kategorie:** Bewegung | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `OnTweenEndStatement`

### Kurzbeschreibung
Startet einmalig ein Label, sobald alle Tweens eines Sprites fertig sind.

### Syntax
```text
on_tween_end <tag> <jump|call> <label>
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<tag>` | Positional | Sprite-Tag | Ja | – | Sprite, der beobachtet wird. |
| `<jump\|call>` | Positional | `jump` oder `call` | Ja | – | Springen oder aufrufen, siehe [Labels als Reaktion](#labels-als-reaktion). |
| `<label>` | Positional | Label-Name | Ja | – | Ziel. |

### Laufzeit-, Event- und Savegame-Verhalten
- **Auslösung:** wenn der letzte laufende Tween des Tags endet. Danach ist der Auslöser verbraucht.
- **Mehrere Auslöser** für denselben Tag feuern alle in der Reihenfolge ihrer Anmeldung.
- **Savegame:** Nicht gespeichert.

### Minimalbeispiel
```vjava
default treffer = 0

label start:
    spawn pfeil "assets/images/sprites/pfeil.png" at 100 500
    move pfeil to 1500 500 duration 0.8
    on_tween_end pfeil call getroffen
    "Der Pfeil fliegt."
    "Treffer: [treffer]"
    return

label getroffen:
    $ treffer = treffer + 1
    despawn pfeil
    return
```

### Typische Fehler und Hinweise
- Eine Bewegung ohne `duration` ist sofort fertig. Melde den Auslöser in diesem Fall **vor** dem `move` an.
- Der Linter prüft das Ziel-Label hier nicht. Ein Tippfehler fällt erst im Protokoll auf.

### Siehe auch
[`wait_move`](#wait_move), [`call`](kontrollfluss.md#call)

## `wasd_init`

**Kategorie:** Steuerung | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `WasdInitStatement`

### Kurzbeschreibung
Lässt den Spieler einen Sprite mit Tastatur oder linkem Stick steuern.

### Syntax
```text
wasd_init <tag> [speed <px/s>] [bounds <x1> <y1> <x2> <y2>] [diagonal_norm <true|false>]
    [friction <rate>] [accel <rate>] [auto_flip <true|false>] [dash_key <taste>]
```

Alle Optionen stehen in einer Zeile. Ihre Reihenfolge ist frei.

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<tag>` | Positional | Sprite-Tag | Ja | – | Sprite, der gesteuert wird. |
| `speed` | Named | Pixel pro Sekunde | Nein | `260` | Höchsttempo. Werte unter `1` zählen als `1`. |
| `bounds` | Named | vier Zahlen: kleinstes x, kleinstes y, größtes x, größtes y | Nein | keine Grenze | Erlaubter Bereich für den Ankerpunkt. |
| `diagonal_norm` | Named | `true` oder `false` | Nein | `true` | `true`: Schräg ist der Sprite nicht schneller als gerade. |
| `friction` | Named | Rate pro Sekunde, ab `0` | Nein | `0` | Ausrollen nach dem Loslassen. `0` stoppt sofort, größer bremst schneller. |
| `accel` | Named | Rate pro Sekunde, ab `0` | Nein | `0` | Anfahren. `0` ergibt sofort volles Tempo, größer beschleunigt schneller. |
| `acceleration` | Named | wie `accel` | Nein | `0` | Anderer Name für `accel`. |
| `auto_flip` | Named | `true` oder `false` | Nein | `false` | Spiegelt das Bild beim Laufen nach links. Das Bild muss dafür nach rechts schauen. |
| `dash_key` | Named | Text | Nein | keiner | Wird gelesen und gemerkt, hat im Spiel aber **keine Wirkung**: Die Engine fragt die Taste nicht ab. |

### Laufzeit-, Event- und Savegame-Verhalten
- **Ausführung:** ab sofort, in jedem Schritt. Die Tasten stehen unter [Tasten](#tasten).
- **Mit Physik:** Hat der Sprite auch `physics_init`, wirken nur links und rechts. Hoch und runter gehen dann nur in einer `climb_zone`.
- **Wände:** Rechtecke aus `collider` halten den Sprite auf. Er gleitet an ihnen entlang, weil x und y einzeln geprüft werden.
- **Tastenkürzel:** Solange eine Steuerung aktiv ist, speichert `S` nicht mehr schnell, und das Studio öffnet mit `D` nicht den Live Director.
- **Savegame:** Wird gespeichert, mit Tempo, Grenzen, `friction`, `accel` und aktueller Geschwindigkeit. `auto_flip` und `dash_key` fehlen nach dem Laden.

### Minimalbeispiel
```vjava
label start:
    spawn held "assets/images/sprites/held.png" at 300 500
    wasd_init held speed 280 bounds 80 120 1700 900 friction 8 accel 10 auto_flip true
    "Steuere den Helden."
    wasd_stop held
    return
```

### Typische Fehler und Hinweise
- `Expected 'bounds <x1> <y1> <x2> <y2>'`: Es fehlen Zahlen.
- `Unknown option in 'wasd_init'`: Eine Option ist falsch geschrieben.
- Der Linter meldet `INVALID_WASD_SPEED` bei Tempo `0` oder weniger und `INVALID_WASD_BOUNDS`, wenn der kleinste Wert nicht unter dem größten liegt.
- `bounds` begrenzt auch die senkrechte Bewegung der Physik und den Rückstoß.

### Siehe auch
[`wasd_stop`](#wasd_stop), [`collider`](#collider), [`surface_friction`](#surface_friction), [Eingabe](eingabe-koerper-tilemap.md)

## `wasd_stop`

**Kategorie:** Steuerung | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `WasdStopStatement`

### Kurzbeschreibung
Beendet die Steuerung eines Sprites oder aller Sprites.

### Syntax
```text
wasd_stop [<tag>]
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<tag>` | Positional | Sprite-Tag | Nein | alle | Ohne Tag enden alle Steuerungen aus `wasd_init`. |

### Laufzeit-, Event- und Savegame-Verhalten
- **Ausführung:** sofort, auch mitten im Ausrollen. Physik und Auslöser bleiben bestehen.
- **Savegame:** Die Steuerung fehlt danach im Spielstand.

### Minimalbeispiel
```vjava
label start:
    spawn held "assets/images/sprites/held.png" at 300 500
    wasd_init held
    "Bewege dich."
    wasd_stop
    "Steuerung beendet."
    return
```

### Typische Fehler und Hinweise
- `Expected optional single sprite tag after 'wasd_stop'`: Nur ein Tag ist erlaubt.

### Siehe auch
[`wasd_init`](#wasd_init)

## `point_click_init`

**Kategorie:** Steuerung | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `PointClickInitStatement`

### Kurzbeschreibung
Merkt einen Sprite für „Klicken zum Gehen“ vor. **Im Spiel passiert dabei nichts von selbst:** Die Engine leitet Mausklicks derzeit nicht an diese Funktion weiter.

### Syntax
```text
point_click_init <tag> [speed <px/s>] [bounds <x1> <y1> <x2> <y2>]
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<tag>` | Positional | Sprite-Tag | Ja | – | Sprite, der gehen soll. |
| `speed` | Named | Pixel pro Sekunde | Nein | `260` | Tempo. Werte unter `1` zählen als `1`. |
| `bounds` | Named | vier Zahlen: kleinstes x, kleinstes y, größtes x, größtes y | Nein | keine Grenze | Das Ziel wird in diesen Bereich gerückt. |

### Laufzeit-, Event- und Savegame-Verhalten
- **Auslösung:** nur durch einen Aufruf der Java-Methode [`ObjectMotionController.handleStageClick(x, y)`](../api/pakete/de.swfdtf.graphics-8.md#objectmotioncontroller). Sie startet für jeden vorgemerkten Sprite ein `move` mit gleichmäßigem Tempo zum Klickpunkt.
- **Wegfindung:** keine. Der Sprite geht geradeaus und beachtet keine Wände.
- **Ende:** Es gibt keine eigene Anweisung zum Abschalten. `scene` und `despawn` entfernen die Vormerkung.
- **Savegame:** Nicht gespeichert.

### Minimalbeispiel
```vjava
label start:
    spawn held "assets/images/sprites/held.png" at 300 500
    point_click_init held speed 300 bounds 100 400 1700 900
    "Der Held wartet auf Klicks aus Java."
    return
```

### Typische Fehler und Hinweise
- `Unknown option in 'point_click_init'`: Eine Option ist falsch geschrieben, oder hinter `bounds` fehlen Zahlen.
- Für fertige Steuerung ohne Java nimm [`wasd_init`](#wasd_init).

### Siehe auch
[`move`](#move), [`wasd_init`](#wasd_init)

## `physics_init`

**Kategorie:** Physik | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `PhysicsInitStatement`

### Kurzbeschreibung
Gibt einem Sprite Schwerkraft, einen Boden und einen Sprung.

### Syntax
```text
physics_init <tag> [gravity <px/s²>] [jump_force <px/s>] [ground_y <y>]
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<tag>` | Positional | Sprite-Tag | Ja | – | Sprite, der fällt. |
| `gravity` | Named | Pixel pro Sekunde², ab `0` | Nein | `980` | Fallbeschleunigung. Negative Werte zählen als `0`. |
| `jump_force` | Named | Pixel pro Sekunde, ab `0` | Nein | `460` | Tempo beim Absprung. Negative Werte zählen als `0`. |
| `ground_y` | Named | Pixel | Nein | `920` | Tiefste Lage des **Ankerpunkts**. |

### Laufzeit-, Event- und Savegame-Verhalten
- **Ausführung:** ab sofort. Liegt der Sprite schon unter `ground_y`, wird er auf den Boden gesetzt.
- **Sprung:** mit den Tasten aus [Tasten](#tasten). Die Sprunghöhe ist etwa `jump_force² / (2 · gravity)`, mit den Standardwerten rund 108 Pixel.
- **Nachsicht:** Ein Sprung gelingt noch 0,1 Sekunden nach dem Verlassen einer Kante. Ein Druck bis 0,1 Sekunden vor der Landung zählt ebenfalls.
- **Plattformen:** Der Sprite landet auf Sprites mit `solid_platform` und `moving_platform`. Wände aus `collider` stoppen das Fallen nicht.
- **Savegame:** Wird samt Fallgeschwindigkeit und Bodenkontakt gespeichert.

### Minimalbeispiel
```vjava
label start:
    spawn held "assets/images/sprites/held.png" at 300 400
    wasd_init held
    physics_init held gravity 1400 jump_force 700 ground_y 780
    "Springe mit der Leertaste."
    physics_stop held
    return
```

### Typische Fehler und Hinweise
- `ground_y` meint ohne eigenen Anker die **Oberkante** des Bildes. Soll ein 200 Pixel hoher Sprite auf der Linie 980 stehen, schreibe `ground_y 780`. Mit `yanchor 1.0` im `transform` ist `ground_y` direkt die Fußlinie.
- Der Linter meldet `INVALID_PHYSICS_CONFIG` bei negativen Werten für `gravity` oder `jump_force`.
- Alle Sprites mit `physics_init` springen beim selben Tastendruck, auch solche ohne `wasd_init`.

### Siehe auch
[`physics_stop`](#physics_stop), [`solid_platform`](#solid_platform), [`impulse`](#impulse), [Körper und Tilemaps](eingabe-koerper-tilemap.md)

## `physics_stop`

**Kategorie:** Physik | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `PhysicsStopStatement`

### Kurzbeschreibung
Schaltet Schwerkraft und Sprung für einen Sprite oder für alle ab.

### Syntax
```text
physics_stop [<tag>]
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<tag>` | Positional | Sprite-Tag | Nein | alle | Ohne Tag enden alle Körper aus `physics_init`. |

### Laufzeit-, Event- und Savegame-Verhalten
- **Ausführung:** sofort. Der Sprite bleibt an seiner Stelle, auch in der Luft.
- **Savegame:** Der Körper fehlt danach im Spielstand.

### Minimalbeispiel
```vjava
label start:
    spawn held "assets/images/sprites/held.png" at 300 100
    physics_init held ground_y 700
    "Der Held fällt."
    physics_stop held
    "Schwerelos."
    return
```

### Typische Fehler und Hinweise
- `Expected optional single sprite tag after 'physics_stop'`: Nur ein Tag ist erlaubt.
- Körper aus einem `physics`-Block sind ein anderes System und bleiben unberührt, siehe [Körper und Tilemaps](eingabe-koerper-tilemap.md).

### Siehe auch
[`physics_init`](#physics_init)

## `solid_platform`

**Kategorie:** Physik | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `SolidPlatformStatement`

### Kurzbeschreibung
Macht einen Sprite zur Plattform, auf der Körper aus `physics_init` landen.

### Syntax
```text
solid_platform <tag> [one_way]
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<tag>` | Positional | Sprite-Tag | Ja | – | Sprite, der trägt. |
| `one_way` | Schalter | Schlüsselwort | Nein | aus | Von unten durchlässig. Ohne `one_way` stößt sich der Springer den Kopf. |

### Laufzeit-, Event- und Savegame-Verhalten
- **Wirkung:** nur auf Sprites mit `physics_init`, und nur von oben und unten. Seitlich läuft der Sprite hindurch.
- **Maße:** Es zählt das Bildrechteck beider Sprites. `hitbox` und `collision_mask` werden hier nicht beachtet.
- **Savegame:** Wird gespeichert.

### Minimalbeispiel
```vjava
label start:
    spawn steg "assets/images/sprites/steg.png" at 700 600
    solid_platform steg one_way
    spawn held "assets/images/sprites/held.png" at 750 100
    wasd_init held
    physics_init held ground_y 800
    "Du landest auf dem Steg."
    return
```

### Typische Fehler und Hinweise
- `Unknown option in 'solid_platform'`: Erlaubt ist nur `one_way`.
- Für seitliche Wände nimm zusätzlich [`collider`](#collider).

### Siehe auch
[`moving_platform`](#moving_platform), [`physics_init`](#physics_init)

## `moving_platform`

**Kategorie:** Physik | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `MovingPlatformStatement`

### Kurzbeschreibung
Lässt eine Plattform zwischen zwei Punkten pendeln und Mitfahrer tragen.

### Syntax
```text
moving_platform <tag> between <x1> <y1> <x2> <y2> [speed <px/s>] [one_way]
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<tag>` | Positional | Sprite-Tag | Ja | – | Sprite, der als Plattform dient. |
| `between` | Schlüsselwort | – | Ja | – | Leitet die beiden Punkte ein. |
| `<x1>`, `<y1>` | Positional | Zahlen | Ja | – | Startpunkt. Der Sprite wird sofort dorthin gesetzt. |
| `<x2>`, `<y2>` | Positional | Zahlen | Ja | – | Umkehrpunkt. |
| `speed` | Named | Pixel pro Sekunde | Nein | `120` | Tempo. Bei `0` oder weniger steht die Plattform. |
| `one_way` | Schalter | Schlüsselwort | Nein | aus | Von unten durchlässig. |

### Laufzeit-, Event- und Savegame-Verhalten
- **Ausführung:** pendelt endlos. Eine eigene Anweisung zum Anhalten gibt es nicht; ein neues `moving_platform` mit `speed 0` setzt sie an den Start und hält sie dort.
- **Mitfahrer:** Wer mit `physics_init` darauf steht, wird mitbewegt.
- **Savegame:** Die Plattform trägt nach dem Laden weiter, **bewegt sich aber nicht mehr**. Führe die Anweisung erneut aus.

### Minimalbeispiel
```vjava
label start:
    spawn floss "assets/images/sprites/floss.png" at 300 700
    moving_platform floss between 300 700 1300 700 speed 160 one_way
    spawn held "assets/images/sprites/held.png" at 340 200
    wasd_init held
    physics_init held ground_y 900
    "Fahr mit."
    return
```

### Typische Fehler und Hinweise
- `Expected 'moving_platform <tag> between <x1> <y1> <x2> <y2> [speed <s>] [one_way]'`: `between` oder eine Zahl fehlt.

### Siehe auch
[`solid_platform`](#solid_platform), [`patrol`](#patrol)

## `collider`

**Kategorie:** Physik | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ColliderWallStatement`

### Kurzbeschreibung
Legt unsichtbare Wände an, die mit `wasd_init` gesteuerte Sprites aufhalten.

### Syntax
```text
collider wall <id> <x> <y> <breite> <höhe>
collider wall <id>:
    box <x> <y> <breite> <höhe>
    rect <x> <y> <breite> <höhe>
    <x> <y> <breite> <höhe>
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `wall` | Schlüsselwort | – | Ja | – | Art der Wand. In der Blockform prüft der Parser das Wort nicht; schreibe trotzdem `wall`. |
| `<id>` | Positional | Name | Ja | – | Kennung. Dieselbe Kennung ersetzt die alte Wand. |
| `<x>`, `<y>` | Positional | Zahlen | Ja | – | Linke obere Ecke. |
| `<breite>`, `<höhe>` | Positional | Zahlen | Ja | – | Größe in Pixeln. |
| `box`, `rect` | Schlüsselwort im Block | – | Nein | – | Dürfen vor den vier Zahlen stehen. Beide bedeuten dasselbe. |

### Laufzeit-, Event- und Savegame-Verhalten
- **Wirkung:** nur auf die Bewegung aus `wasd_init`. Tweens, `patrol`, `follow`, `knockback` und das Fallen aus `physics_init` gehen hindurch.
- **Maße:** Es zählt die Hitbox des Sprites, ohne `hitbox` das Bildrechteck.
- **Ende:** Es gibt keine Anweisung zum Entfernen einer einzelnen Wand. `scene` entfernt alle.
- **Savegame:** Nicht gespeichert.

### Minimalbeispiel
```vjava
label start:
    spawn held "assets/images/sprites/held.png" at 300 500
    hitbox held rect 60 80
    wasd_init held
    collider wall mauer 900 0 60 1080
    collider wall haus:
        box 1200 300 300 200
        box 1300 500 100 200
    "Die Mauer hält dich auf."
    return
```

### Typische Fehler und Hinweise
- `Malformed 'collider' statement`: Die Zahl der Werte stimmt nicht, oder nach `:` fehlt der Block.
- Startet der Sprite in einer Wand, kommt er mit den Tasten nicht mehr heraus, solange der nächste Schritt ihn nicht ganz befreit.
- Setze große Bilder mit [`hitbox`](#hitbox) auf eine kleinere Fläche.

### Siehe auch
[`wasd_init`](#wasd_init), [`hitbox`](#hitbox), [Körper und Tilemaps](eingabe-koerper-tilemap.md)

## `climb_zone`

**Kategorie:** Physik | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ClimbZoneStatement`

### Kurzbeschreibung
Legt eine Leiter oder Ranke an: Darin ruht die Schwerkraft, und hoch und runter funktionieren.

### Syntax
```text
climb_zone <id> rect <x> <y> <breite> <höhe>
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<id>` | Positional | Name | Ja | – | Kennung. Dieselbe Kennung ersetzt die alte Zone. |
| `rect` | Schlüsselwort | – | Ja | – | Einzige Form. |
| `<x>`, `<y>` | Positional | Zahlen | Ja | – | Linke obere Ecke. |
| `<breite>`, `<höhe>` | Positional | Zahlen | Ja | – | Größe. Werte unter `1` zählen als `1`. |

### Laufzeit-, Event- und Savegame-Verhalten
- **Wirkung:** Sobald die Hitbox die Zone berührt, fällt der Sprite nicht mehr. Mit `wasd_init` klettert er im normalen Lauftempo. Ein Sprung aus der Zone heraus ist nicht möglich.
- **Ende:** `scene` entfernt alle Zonen.
- **Savegame:** Nicht gespeichert.

### Minimalbeispiel
```vjava
label start:
    spawn held "assets/images/sprites/held.png" at 300 700
    wasd_init held
    physics_init held ground_y 800
    climb_zone leiter rect 800 200 120 700
    "Klettere mit W und S."
    return
```

### Typische Fehler und Hinweise
- `Expected 'climb_zone <id> rect <x> <y> <w> <h>'`: Es sind genau vier Zahlen nötig.
- Ohne `physics_init` hat die Zone keine Wirkung, weil dann ohnehin nichts fällt.

### Siehe auch
[`physics_init`](#physics_init), [`wasd_init`](#wasd_init)

## `surface_friction`

**Kategorie:** Physik | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `SurfaceFrictionStatement`

### Kurzbeschreibung
Macht einen Bereich rutschig oder zäh.

### Syntax
```text
surface_friction <id> rect <x> <y> <breite> <höhe> factor <faktor>
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<id>` | Positional | Name | Ja | – | Kennung. Dieselbe Kennung ersetzt die alte Zone. |
| `rect` | Schlüsselwort | – | Ja | – | Einzige Form. |
| `<x>`, `<y>` | Positional | Zahlen | Ja | – | Linke obere Ecke. |
| `<breite>`, `<höhe>` | Positional | Zahlen | Ja | – | Größe. Werte unter `1` zählen als `1`. |
| `factor` | Named | Zahl größer `0` | Ja | – | Multipliziert `friction` und `accel`. Unter `1` ist es rutschig wie Eis, über `1` griffig. `0` oder weniger zählt als `1`. |

### Laufzeit-, Event- und Savegame-Verhalten
- **Wirkung:** nur auf Sprites mit `wasd_init`, und nur wenn dort `friction` oder `accel` größer als `0` ist. Das Höchsttempo ändert sich nicht.
- **Überlappung:** Es gilt die zuerst angelegte Zone.
- **Ende:** `scene` entfernt alle Zonen.
- **Savegame:** Nicht gespeichert.

### Minimalbeispiel
```vjava
label start:
    spawn held "assets/images/sprites/held.png" at 200 500
    wasd_init held friction 8 accel 8
    surface_friction eis rect 600 0 700 1080 factor 0.2
    "Auf dem Eis rutschst du."
    return
```

### Typische Fehler und Hinweise
- `Expected 'surface_friction <id> rect <x> <y> <w> <h> factor <f>'`: Die Reihenfolge ist fest.

### Siehe auch
[`wasd_init`](#wasd_init)

## `impulse`

**Kategorie:** Physik | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ImpulseStatement`

### Kurzbeschreibung
Gibt einem Sprite einen Stoß, zum Beispiel an einem Trampolin.

### Syntax
```text
impulse <tag> vx <x> vy <y>
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<tag>` | Positional | Sprite-Tag | Ja | – | Sprite, der den Stoß bekommt. |
| `vx` | Named | Pixel pro Sekunde | Ja | – | Waagerecht. Positiv heißt nach rechts. |
| `vy` | Named | Pixel pro Sekunde | Ja | – | Senkrecht. Negativ heißt nach oben. |

Der Parser verlangt zwei Paare. Fehlt eines der Wörter, weil das andere doppelt steht, gilt dafür `0`.

### Laufzeit-, Event- und Savegame-Verhalten
Die Wirkung hängt davon ab, was am Sprite eingerichtet ist:

| Einrichtung | `vx` | `vy` |
| :--- | :--- | :--- |
| nur `physics_init` | klingt ab, Weg etwa `vx / 6` Pixel | wird zur Fallgeschwindigkeit addiert |
| `physics_init` und `wasd_init` | wird zum Lauftempo addiert. Sichtbar nur mit `friction` größer `0` | wird zur Fallgeschwindigkeit addiert |
| nur `wasd_init` | wie oben | keine Wirkung |
| keines von beiden | klingt ab, Weg etwa `vx / 6` Pixel | klingt ebenso ab, aber nur wenn `vx` nicht `0` ist |

- **Savegame:** Die Fallgeschwindigkeit und das Lauftempo werden gespeichert, ein abklingender Schub nicht.

### Minimalbeispiel
```vjava
label start:
    spawn held "assets/images/sprites/held.png" at 300 780
    physics_init held ground_y 780
    impulse held vx 0 vy -900
    "Hoch hinaus."
    return
```

### Typische Fehler und Hinweise
- `Expected 'impulse <tag> vx <x> vy <y>'`: Es fehlen Angaben.
- Ein Stoß addiert sich. Fällt der Sprite schnell, hebt `vy -900` ihn weniger hoch.

### Siehe auch
[`knockback`](#knockback), [`physics_init`](#physics_init)

## `knockback`

**Kategorie:** Physik | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `KnockbackStatement`

### Kurzbeschreibung
Stößt einen Sprite zurück und lässt den Schub abklingen. Dazu läuft eine Zeit der Unverwundbarkeit.

### Syntax
```text
knockback <tag> vx <x> vy <y> [invuln <sekunden>]
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<tag>` | Positional | Sprite-Tag | Ja | – | Sprite, der gestoßen wird. |
| `vx` | Named | Pixel pro Sekunde | Ja | – | Anfangstempo waagerecht. |
| `vy` | Named | Pixel pro Sekunde | Ja | – | Anfangstempo senkrecht. |
| `invuln` | Named | Sekunden ab `0` | Nein | `0.5` | Dauer der Unverwundbarkeit. Negative Werte zählen als `0`. |

Der Parser verlangt mindestens zwei Paare. Ein fehlendes `vx` oder `vy` zählt als `0`.

### Laufzeit-, Event- und Savegame-Verhalten
- **Bewegung:** Das Tempo sinkt pro Sekunde auf das `e^(−6)`-Fache. Der Weg beträgt etwa ein Sechstel des Anfangstempos: `vx 600` schiebt rund 100 Pixel. Ein neues `knockback` ersetzt das alte.
- **Grenzen:** `bounds` aus `wasd_init` gilt, Wände aus `collider` nicht.
- **Unverwundbarkeit:** Die Engine merkt sich nur die Zeit. `on_collide` und `on_overlap` feuern weiter. Abfragen kannst du sie in Java mit [`ObjectMotionController.isInvulnerable(tag)`](../api/pakete/de.swfdtf.graphics-8.md#objectmotioncontroller).
- **Savegame:** Nicht gespeichert.

### Minimalbeispiel
```vjava
default leben = 3

label start:
    spawn held "assets/images/sprites/held.png" at 300 500
    spawn geist "assets/images/sprites/geist.png" at 1300 500
    hitbox held rect 80 80
    hitbox geist rect 80 80
    wasd_init held speed 400
    on_overlap held geist enter treffer
    "Berühre den Geist nicht."
    "Leben: [leben]"
    return

label treffer:
    $ leben = leben - 1
    knockback held vx -900 vy 0 invuln 1.0
    return
```

### Typische Fehler und Hinweise
- `Expected 'knockback <tag> vx <x> vy <y> [invuln <s>]'`: Es fehlen Angaben.
- `Unknown option in 'knockback'`: Eine Option ist falsch geschrieben.

### Siehe auch
[`impulse`](#impulse), [`on_overlap`](#on_overlap)

## `attract`

**Kategorie:** Physik | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `AttractStatement`

### Kurzbeschreibung
Zieht einen Sprite wie ein Magnet zu einem anderen, sobald dieser nah genug ist.

### Syntax
```text
attract <tag> target <ziel> [radius <pixel>] [speed <px/s>]
```

Mindestens eine der beiden Optionen muss dastehen.

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<tag>` | Positional | Sprite-Tag | Ja | – | Sprite, der gezogen wird, etwa eine Münze. |
| `target` | Named | Sprite-Tag | Ja | – | Sprite, der zieht. |
| `radius` | Named | Pixel ab `0` | siehe oben | `150` | Reichweite zwischen den Ankerpunkten. |
| `speed` | Named | Pixel pro Sekunde | siehe oben | `240` | Zugtempo. Werte unter `1` zählen als `1`. |

### Laufzeit-, Event- und Savegame-Verhalten
- **Ausführung:** dauerhaft. Verlässt das Ziel den Radius, bleibt der Sprite stehen.
- **Einsammeln:** Beim Ankommen passiert nichts von selbst. Verbinde `attract` mit `on_overlap`.
- **Ende:** mit `despawn` von Sprite oder Ziel oder mit `scene`.
- **Savegame:** Nicht gespeichert.

### Minimalbeispiel
```vjava
default muenzen = 0

label start:
    spawn held "assets/images/sprites/held.png" at 300 500
    spawn muenze "assets/images/sprites/muenze.png" at 900 500
    hitbox held rect 60 60
    hitbox muenze circle 20
    wasd_init held
    attract muenze target held radius 250 speed 400
    on_overlap held muenze enter sammeln
    "Hol dir die Münze."
    "Münzen: [muenzen]"
    return

label sammeln:
    $ muenzen = muenzen + 1
    despawn muenze
    return
```

### Typische Fehler und Hinweise
- `Expected 'attract <tag> target <player> radius <r> [speed <s>]'`: Es fehlt `target` oder jede Option.

### Siehe auch
[`follow`](#follow), [`on_overlap`](#on_overlap)

## `patrol`

**Kategorie:** Bewegung | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `PatrolStatement`

### Kurzbeschreibung
Lässt einen Sprite endlos zwischen zwei Punkten laufen.

### Syntax
```text
patrol <tag> between <x1> <y1> <x2> <y2> [speed <px/s>] [loop <true|false>]
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<tag>` | Positional | Sprite-Tag | Ja | – | Sprite, der läuft. |
| `between` | Schlüsselwort | – | Ja | – | Leitet die beiden Punkte ein. |
| `<x1>`, `<y1>` | Positional | Zahlen | Ja | – | Startpunkt. Der Sprite wird sofort dorthin gesetzt. |
| `<x2>`, `<y2>` | Positional | Zahlen | Ja | – | Endpunkt. |
| `speed` | Named | Pixel pro Sekunde | Nein | `150` | Tempo. Bei `0` oder weniger steht der Sprite. |
| `loop` | Named | `true` oder `false` | Nein | `false` | `false`: hin und zurück. `true`: Am Endpunkt springt der Sprite an den Start und läuft wieder los. |

### Laufzeit-, Event- und Savegame-Verhalten
- **Ausführung:** dauerhaft und geradeaus. Wände aus `collider` werden nicht beachtet.
- **Ende:** mit `despawn` oder `scene`. Zum Anhalten starte `patrol` neu mit `speed 0`; der Sprite steht dann am Startpunkt.
- **Savegame:** Nur die aktuelle Lage wird gespeichert. Nach dem Laden steht der Sprite still.

### Minimalbeispiel
```vjava
label start:
    spawn wache "assets/images/sprites/wache.png" at 400 500
    patrol wache between 400 500 1300 500 speed 180
    "Die Wache geht auf und ab."
    return
```

### Typische Fehler und Hinweise
- `loop true` heißt nicht „hin und zurück“, sondern „immer wieder von vorn“.
- `Unknown option in 'patrol'`: Eine Option ist falsch geschrieben oder ihr Wert fehlt.
- Läuft zugleich ein `move`, überschreibt `patrol` dessen Position.

### Siehe auch
[`follow`](#follow), [`moving_platform`](#moving_platform)

## `follow`

**Kategorie:** Bewegung | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `FollowStatement`

### Kurzbeschreibung
Lässt einen Sprite einem anderen nachlaufen, zum Beispiel einen Begleiter oder Gegner.

### Syntax
```text
follow <tag> target <ziel> [speed <px/s>] [stop_radius <pixel>] [resume_radius <pixel>]
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<tag>` | Positional | Sprite-Tag | Ja | – | Sprite, der folgt. |
| `target` | Named | Sprite-Tag | Ja | – | Sprite, dem gefolgt wird. |
| `speed` | Named | Pixel pro Sekunde | Nein | `180` | Tempo. Bei `0` oder weniger steht der Sprite. |
| `stop_radius` | Named | Pixel ab `0` | Nein | `60` | In diesem Abstand bleibt der Sprite stehen. |
| `resume_radius` | Named | Pixel | Nein | `90`, aber mindestens `stop_radius` + 20 | Erst über diesem Abstand läuft er wieder los. Werte unter `stop_radius` zählen als `stop_radius`. |

### Laufzeit-, Event- und Savegame-Verhalten
- **Ausführung:** dauerhaft. Die zwei Abstände verhindern, dass der Sprite am Rand zittert. Gemessen wird zwischen den Ankerpunkten.
- **Ende:** mit `despawn` von Sprite oder Ziel oder mit `scene`. Ein neues `follow` mit `speed 0` hält ihn an.
- **Savegame:** Wird gespeichert, auch ob der Sprite gerade läuft.

### Wegfindung
`follow` läuft **immer geradeaus**. Es sucht keinen Weg um Hindernisse und beachtet keine Wände aus `collider`. Für echte Wegfindung gibt es keine vJava-Anweisung. In Java stehen dafür Klassen bereit, zum Beispiel [`GridPathfinder2D`](../api/pakete/de.swfdtf.graphics-6.md#gridpathfinder2d) für Raster mit A* (einem Suchverfahren für kürzeste Wege).

### Minimalbeispiel
```vjava
label start:
    spawn held "assets/images/sprites/held.png" at 300 500
    spawn hund "assets/images/sprites/hund.png" at 1000 500
    wasd_init held speed 300
    follow hund target held speed 220 stop_radius 120 resume_radius 180
    "Der Hund läuft dir nach."
    return
```

### Typische Fehler und Hinweise
- `Expected 'follow <tag> target <targetTag> [speed <s>] [stop_radius <r>]'`: `target` fehlt.
- Schreibe `resume_radius` **hinter** `stop_radius`. Andersherum hebt `stop_radius` den Wert auf mindestens `stop_radius` + 20 an.
- `camera follow` ist etwas anderes, siehe [`camera`](buehne-2d.md#camera).

### Siehe auch
[`patrol`](#patrol), [`attract`](#attract)

## `hitbox`

**Kategorie:** Kollision | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `HitboxStatement`

### Kurzbeschreibung
Gibt einem Sprite eine eigene Fläche für Kollisionen, meist kleiner als das Bild.

### Syntax
```text
hitbox <tag> circle <radius>
hitbox <tag> rect <breite> <höhe>
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<tag>` | Positional | Sprite-Tag | Ja | – | Sprite, der die Fläche bekommt. |
| `circle` | Form | Schlüsselwort | eine Form | – | Kreis. |
| `<radius>` | Positional (`circle`) | Pixel größer `0` | Ja | – | Radius. |
| `rect` | Form | Schlüsselwort | eine Form | – | Rechteck. |
| `<breite>`, `<höhe>` | Positional (`rect`) | Pixel größer `0` | Ja | – | Größe. |

### Laufzeit-, Event- und Savegame-Verhalten
- **Lage:** immer mittig auf dem Bild. Größe und Drehung des Sprites ändern sie nicht.
- **Ohne `hitbox`:** Es gilt das Bildrechteck samt Skalierung.
- **Gilt für:** `on_collide`, `on_overlap`, `trigger_zone`, `collider`, `climb_zone` und `surface_friction`. Bei den letzten drei zählt ein Kreis als umschließendes Quadrat. Für Plattformen gilt sie nicht.
- **Savegame:** Wird gespeichert.

### Minimalbeispiel
```vjava
label start:
    spawn held "assets/images/sprites/held.png" at 300 500
    spawn falle "assets/images/sprites/falle.png" at 1000 500
    hitbox held rect 70 110
    hitbox falle circle 40
    wasd_init held
    on_collide held falle jump autsch
    "Geh der Falle aus dem Weg."
    return

label autsch:
    "Autsch!"
    return
```

### Typische Fehler und Hinweise
- `Hitbox circle radius must be positive` und `Hitbox rect dimensions must be positive`: Die Maße müssen größer als `0` sein.
- `Unsupported hitbox shape`: Es gibt nur `circle` und `rect`.

### Siehe auch
[`collision_mask`](#collision_mask), [`on_collide`](#on_collide)

## `collision_mask`

**Kategorie:** Kollision | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `CollisionMaskStatement`

### Kurzbeschreibung
Ordnet einen Sprite einer Schicht zu und legt fest, mit welchen Schichten er zusammenstößt.

### Syntax
```text
collision_mask <tag> <schicht> [collides_with <schicht> ...<schicht>]
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<tag>` | Positional | Sprite-Tag | Ja | – | Sprite, der eingeordnet wird. |
| `<schicht>` | Positional | freier Name | Ja | – | Eigene Schicht. |
| `collides_with` | Named, variadisch | ein oder mehrere Namen, getrennt durch Leerzeichen, Kommas erlaubt | Nein | alle Schichten | Schichten, die der Sprite treffen darf. |

### Laufzeit-, Event- und Savegame-Verhalten
- **Regel:** Zwei Sprites stoßen nur zusammen, wenn **beide** einander zulassen. Ein Sprite ohne Maske oder ohne `collides_with` lässt alle zu. Hat ein Sprite eine Liste und der andere keine Maske, stoßen sie nicht zusammen.
- **Gilt für:** nur `on_collide` und `on_overlap`. Zonen, Wände und Plattformen beachten die Maske nicht.
- **Savegame:** Wird gespeichert.

### Minimalbeispiel
```vjava
label start:
    spawn held "assets/images/sprites/held.png" at 300 500
    spawn geist "assets/images/sprites/geist.png" at 1100 500
    collision_mask held spieler collides_with gegner, muenze
    collision_mask geist gegner collides_with spieler
    wasd_init held
    on_collide held geist jump erwischt
    "Lauf weg."
    return

label erwischt:
    "Erwischt!"
    return
```

### Typische Fehler und Hinweise
- `Expected 'collides_with <mask>...' in 'collision_mask' statement`: Hinter `collides_with` fehlt ein Name, oder das Wort ist falsch geschrieben.
- Schichtnamen unterscheiden Groß- und Kleinschreibung.

### Siehe auch
[`hitbox`](#hitbox), [`on_collide`](#on_collide)

## `on_collide`

**Kategorie:** Kollision | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `OnCollideStatement`

### Kurzbeschreibung
Springt zu einem Label, sobald sich zwei Sprites berühren.

### Syntax
```text
on_collide <tagA> <tagB> jump <label>
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<tagA>`, `<tagB>` | Positional | Sprite-Tags | Ja | – | Die beiden Sprites. Die Reihenfolge ist egal. |
| `jump` | Schlüsselwort | – | Ja | – | Einzige Aktion. Für `call` nimm [`on_overlap`](#on_overlap). |
| `<label>` | Positional | Label-Name | Ja | – | Ziel. |

### Laufzeit-, Event- und Savegame-Verhalten
- **Auslösung:** beim Beginn einer Überlappung. Berühren sich die Sprites schon bei der Anmeldung, feuert der Auslöser im nächsten Bild.
- **Wiederholung:** Der Auslöser bleibt aktiv. Trennen sich die Sprites und treffen sich erneut, springt das Skript wieder.
- **Ende:** mit `scene` oder `despawn` eines der Sprites.
- **Savegame:** Wird gespeichert.

### Minimalbeispiel
```vjava
label arena:
    spawn held "assets/images/sprites/held.png" at 200 500
    spawn stern "assets/images/sprites/stern.png" at 1500 500
    wasd_init held speed 320
    on_collide held stern jump sieg
    "Erreiche den Stern!"
    return

label sieg:
    wasd_stop
    despawn stern
    "Geschafft!"
    return

label start:
    jump arena
```

### Typische Fehler und Hinweise
- `Expected 'on_collide <tagA> <tagB> jump <label>'`: Es sind genau vier Wörter erlaubt.
- Endet das Skript mit `return`, bevor die Sprites sich treffen, reagiert der Auslöser nicht mehr. Lass eine Dialogzeile oder `pause` stehen.
- Der Linter meldet doppelte Paare im selben Label als `DUPLICATE_COLLISION_TRIGGER`.

### Siehe auch
[`on_overlap`](#on_overlap), [`hitbox`](#hitbox), [`collision_mask`](#collision_mask)

## `on_overlap`

**Kategorie:** Kollision | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `OnOverlapStatement`

### Kurzbeschreibung
Ruft ein Label auf, wenn eine Überlappung zweier Sprites beginnt, andauert oder endet.

### Syntax
```text
on_overlap <tagA> <tagB> <enter|stay|exit> <label>
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<tagA>`, `<tagB>` | Positional | Sprite-Tags | Ja | – | Die beiden Sprites. |
| `enter` | Phase | Schlüsselwort | eine Phase | – | Einmal beim Beginn. |
| `stay` | Phase | Schlüsselwort | eine Phase | – | In jedem Schritt, solange die Überlappung dauert. Das sind etwa 120 Aufrufe pro Sekunde. |
| `exit` | Phase | Schlüsselwort | eine Phase | – | Einmal beim Ende. |
| `<label>` | Positional | Label-Name | Ja | – | Wird immer mit `call` gestartet. |

### Laufzeit-, Event- und Savegame-Verhalten
- **Wiederholung:** Der Auslöser bleibt aktiv.
- **`exit` fehlt:** Verschwindet einer der Sprites während der Überlappung, feuert `exit` nicht.
- **Ende:** mit `scene`, `despawn` oder einem neuen `spawn` eines der Sprites.
- **Savegame:** Wird gespeichert.

### Minimalbeispiel
```vjava
default im_licht = False

label start:
    spawn held "assets/images/sprites/held.png" at 200 500
    spawn lampe "assets/images/sprites/lampe.png" at 1000 500
    wasd_init held
    on_overlap held lampe enter hell
    on_overlap held lampe exit dunkel
    "Geh ins Licht."
    "Im Licht: [im_licht]"
    return

label hell:
    $ im_licht = True
    return

label dunkel:
    $ im_licht = False
    return
```

### Typische Fehler und Hinweise
- `Invalid overlap phase`: Erlaubt sind nur `enter`, `stay` und `exit`.
- Halte Labels für `stay` kurz und ohne Dialog.
- Melde den Auslöser erst an, wenn beide Sprites mit `spawn` erzeugt sind.

### Siehe auch
[`on_collide`](#on_collide), [`trigger_zone`](#trigger_zone)

## `trigger_zone`

**Kategorie:** Kollision | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `TriggerZoneStatement`

### Kurzbeschreibung
Legt eine unsichtbare Fläche an, die beim Betreten ein Label startet.

### Syntax
```text
trigger_zone <id> rect <x> <y> <breite> <höhe> <call|jump> <label>
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<id>` | Positional | Name | Ja | – | Kennung. Dieselbe Kennung ersetzt die alte Zone. |
| `rect` | Schlüsselwort | – | Ja | – | Einzige Form. |
| `<x>`, `<y>` | Positional | Zahlen | Ja | – | Linke obere Ecke. |
| `<breite>`, `<höhe>` | Positional | Zahlen größer `0` | Ja | – | Größe. |
| `<call\|jump>` | Positional | `call` oder `jump` | Ja | – | Aufrufen oder springen, siehe [Labels als Reaktion](#labels-als-reaktion). |
| `<label>` | Positional | Label-Name | Ja | – | Ziel. |

### Laufzeit-, Event- und Savegame-Verhalten
- **Wer löst aus:** alle Sprites mit `wasd_init` oder `physics_init`. Gibt es keinen solchen, zählt jeder sichtbare Sprite.
- **Berührung:** Mit eigener `hitbox` zählt deren Fläche. Ohne `hitbox` zählt nur der **Ankerpunkt**, also meist die linke obere Ecke.
- **Wiederholung:** bei jedem neuen Betreten. Erst wenn kein Auslöser mehr in der Zone ist, kann sie wieder feuern.
- **Ende:** `scene` entfernt alle Zonen.
- **Savegame:** Wird gespeichert.

### Minimalbeispiel
```vjava
label start:
    spawn held "assets/images/sprites/held.png" at 200 500
    hitbox held rect 80 120
    wasd_init held
    trigger_zone tuer rect 1500 300 200 600 jump haus
    "Geh zur Tür."
    return

label haus:
    wasd_stop
    "Du bist im Haus."
    return
```

### Typische Fehler und Hinweise
- `trigger_zone dimensions must be positive`: Breite und Höhe müssen größer als `0` sein.
- `trigger_zone action must be 'call' or 'jump'`: Die Aktion ist falsch geschrieben.
- Reagiert die Zone zu spät, fehlt meist eine `hitbox`.

### Siehe auch
[`on_overlap`](#on_overlap), [`on_interact`](#on_interact)

## `on_interact`

**Kategorie:** Kollision | **Kontext:** Label-Block | **Visual-Graph-Support:** Nein | **AST-Knoten:** `OnInteractStatement`

### Kurzbeschreibung
Startet ein Label, wenn der Spieler nah genug an einem Sprite die Interaktionstaste drückt.

### Syntax
```text
on_interact <tag> <abstand> <jump|call> <label>
```

### Argumente
| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `<tag>` | Positional | Sprite-Tag | Ja | – | Sprite, mit dem man spricht oder den man benutzt. |
| `<abstand>` | Positional | Pixel ab `0` | Ja | – | Größter Abstand der Ankerpunkte. Negative Werte zählen als `0`. |
| `<jump\|call>` | Positional | `jump` oder `call` | Ja | – | Springen oder aufrufen, siehe [Labels als Reaktion](#labels-als-reaktion). |
| `<label>` | Positional | Label-Name | Ja | – | Ziel. |

### Laufzeit-, Event- und Savegame-Verhalten
- **Spielfigur:** der zuerst eingerichtete Sprite mit `wasd_init`. Gibt es keinen, der erste mit `physics_init`. Ohne beides feuert nichts.
- **Taste:** Aktion `Interact`, ab Werk `E`. Die Eingabetaste zählt nicht.
- **Mehrere in Reichweite:** Es feuert nur der zuerst angemeldete, nicht der nächste.
- **Savegame:** Nicht gespeichert.

### Minimalbeispiel
```vjava
label start:
    spawn held "assets/images/sprites/held.png" at 300 500
    spawn truhe "assets/images/sprites/truhe.png" at 1000 500
    wasd_init held
    on_interact truhe 160 call oeffnen
    "Geh zur Truhe und drücke E."
    return

label oeffnen:
    "Die Truhe ist leer."
    return
```

### Typische Fehler und Hinweise
- `Expected 'jump' or 'call' in 'on_interact'`: Die Aktion ist falsch geschrieben.
- Bei verschieden großen Bildern liegen die Ankerpunkte weiter auseinander, als es aussieht. Wähle den Abstand großzügig.
- Der Linter prüft das Ziel-Label hier nicht.

### Siehe auch
[`trigger_zone`](#trigger_zone), [`wasd_init`](#wasd_init)
