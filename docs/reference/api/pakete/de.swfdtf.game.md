# `de.swfdtf.game`

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `Await`

```text
final class Await<T>
```

Ergebnis, auf das das Skript mit `$ x = await Klasse.methode()` wartet. Die Methode gibt es zurueck, die Klasse erfuellt es spaeter, etwa aus `EveryFrame` oder `Draw`. Kein Thread noetig.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Await()` | Erzeugt ein offenes Ergebnis. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void complete(T result)` | Nimmt an: Ergebnis; nur der erste Aufruf zaehlt. | `result`: Ergebnis; nur der erste Aufruf zaehlt | – | – |
| `boolean isDone()` | Liefert: ob erfuellt. | – | ob erfuellt | – |
| `T value()` | Liefert: Ergebnis oder `null`. | – | Ergebnis oder `null` | – |

## `Draw`

```text
@interface Draw
```

Zeichnet jedes Bild; Parameter `GameCanvas`. Ohne Namen ueber dem Spiel, mit Namen nur dort, wo ein Screen `draw "name" xpos=.. ypos=.. xsize=.. ysize=..` enthaelt; dann sind Masse und Zeiger die dieser Flaeche. Eine Eingabe, die der Zeichner nimmt, schaltet nicht auch den Dialog weiter: eine Aktion, sobald `GameCanvas#pressed` `true` lieferte, ein Klick, wenn `GameCanvas#clicked` `true` lieferte und unter dem Zeiger etwas gezeichnet wurde.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String value() default ""` | Liefert den Namen. | – | Name fuer das Einbetten in Screens; leer = ueber dem Spiel | – |

## `EveryFrame`

```text
@interface EveryFrame
```

Laeuft jeden Simulationsschritt; Parameter: nichts oder `double` Sekunden.

## `FakeGame`

```text
final class FakeGame implements Game
```

`Game` zum Testen eigener Klassen ohne Engine: `inject` setzt das `Game`-Feld, danach stehen alle Aufrufe in `events()`, Spruenge in `jumps()`; `advance` laesst `after`-Aufgaben laufen, `returnFrom` beendet einen `call`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FakeGame()` | Leere Engine ohne Variablen. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `<T> T inject(T target)` | Setzt alle Felder vom Typ `Game`. | `target`: Objekt | `target` | – |
| `List<String> events()` | Protokoll der Aufrufe, etwa `music theme.ogg` oder `background room`. | – | Eintraege in Reihenfolge | – |
| `List<String> jumps()` | Ziele von `jump`. | – | Labels | – |
| `void advance(double seconds)` | Laesst Spielzeit vergehen. | `seconds`: Sekunden | – | – |
| `void returnFrom(String label, Object value)` | Beendet das aufgerufene Label. | `label`: Ziel eines frueheren `call`<br>`value`: Rueckgabewert | – | – |
| `GameVars vars()` | – | – | – | – |
| `GameScene scene()` | – | – | – | – |
| `GameAudio audio()` | – | – | – | – |
| `GameStage stage3d()` | – | – | – | – |
| `GameLog log()` | – | – | – | – |
| `void jump(String label)` | – | `label` | – | – |
| `void call(String label, Consumer<Object> onReturn)` | – | `label`<br>`onReturn` | – | – |
| `void after(double seconds, Runnable task)` | – | `seconds`<br>`task` | – | – |

## `Game`

```text
interface Game
```

Die Engine aus Sicht eigener Java-Klassen. Ein Feld vom Typ `Game` setzt die Engine selbst, bevor die erste Methode laeuft.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `GameVars vars()` | Liefert: Skriptvariablen. | – | Skriptvariablen | – |
| `GameScene scene()` | Liefert: Bilder und Figuren auf der Buehne. | – | Bilder und Figuren auf der Buehne | – |
| `GameAudio audio()` | Liefert: Musik und Klaenge. | – | Musik und Klaenge | – |
| `GameStage stage3d()` | Liefert: 3D-Buehne. | – | 3D-Buehne | – |
| `GameLog log()` | Liefert: Protokoll. | – | Protokoll | – |
| `void jump(String label)` | Springt ohne Wiederkehr in ein Label, sobald der laufende Aufruf beendet ist. | `label`: Zielabel | – | – |
| `void call(String label, Consumer<Object> onReturn)` | Ruft ein Label als Unterprogramm auf. | `label`: Zielabel<br>`onReturn`: erhaelt den Rueckgabewert von `return` (auch `null`) | – | – |
| `void after(double seconds, Runnable task)` | Fuehrt `task` nach einer Spielzeit im Spiel-Takt aus. Offene Aufgaben werden nicht gespeichert. | `seconds`: Spielsekunden<br>`task`: Aufgabe | – | – |

## `GameAudio`

```text
interface GameAudio
```

Musik und Klaenge.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void music(String file)` | Nimmt an: Datei im Projekt. | `file`: Datei im Projekt | – | – |
| `void stopMusic()` | Haelt die Musik an. | – | – | – |
| `void sound(String file)` | Nimmt an: Datei im Projekt. | `file`: Datei im Projekt | – | – |

## `GameCanvas`

```text
interface GameCanvas
```

Zeichenflaeche in logischen Spielkoordinaten (Ursprung oben links) mit den Eingaben des Bildes. Welche Eingaben der Zeichner damit fuer sich behaelt, steht bei `Draw`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double width()` | Liefert: Breite. | – | Breite | – |
| `double height()` | Liefert: Hoehe. | – | Hoehe | – |
| `void rect(double x, double y, double w, double h, String color)` | Methode `rect`. | `x`: links<br>`y`: oben<br>`w`: Breite<br>`h`: Hoehe<br>`color`: `#rgb`, `#rrggbb` oder `#rrggbbaa` | – | – |
| `void line(double x1, double y1, double x2, double y2, double width, String color)` | Methode `line`. | `x1`: Anfang<br>`y1`: Anfang<br>`x2`: Ende<br>`y2`: Ende<br>`width`: Strichbreite<br>`color`: Farbe wie bei `rect` | – | – |
| `void image(String image, double x, double y, double w, double h)` | Methode `image`. | `image`: Bilddatei oder Bildname<br>`x`: links<br>`y`: oben<br>`w`: Breite<br>`h`: Hoehe | – | – |
| `void text(String text, double x, double y, String color)` | Methode `text`. | `text`: Text<br>`x`: links<br>`y`: Grundlinie<br>`color`: Farbe wie bei `rect` | – | – |
| `double mouseX()` | Liefert: Zeiger x. | – | Zeiger x | – |
| `double mouseY()` | Liefert: Zeiger y. | – | Zeiger y | – |
| `boolean clicked()` | Liefert: ob in diesem Bild geklickt oder getippt wurde. | – | ob in diesem Bild geklickt oder getippt wurde | – |
| `boolean pressed(String action)` | Methode `pressed`. | `action`: `left`, `right`, `up`, `down`, `confirm` oder `cancel` (Tastatur und Gamepad) | ob in diesem Bild neu gedrueckt | – |

## `GameLog`

```text
interface GameLog
```

Engine-Protokoll.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void info(String message)` | Nimmt an: Hinweis. | `message`: Hinweis | – | – |
| `void warn(String message)` | Nimmt an: Warnung. | `message`: Warnung | – | – |

## `GameScene`

```text
interface GameScene
```

Bilder und Figuren der 2D-Buehne.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void background(String image)` | Nimmt an: Bildname wie bei `scene`. | `image`: Bildname wie bei `scene` | – | – |
| `void show(String image, double x, double y)` | Methode `show`. | `image`: Bildname wie bei `show`<br>`x`: logische Position<br>`y`: logische Position | – | – |
| `void hide(String tag)` | Nimmt an: Bild-Tag wie bei `hide`. | `tag`: Bild-Tag wie bei `hide` | – | – |

## `GameStage`

```text
interface GameStage
```

3D-Buehne; ohne 3D-Szene bleiben die Aufrufe ohne Wirkung und Abfragen liefern Nullwerte.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void spawn(String model, String id, double x, double y, double z)` | Methode `spawn`. | `model`: Vorlage (`object3d`)<br>`id`: Id der neuen Instanz<br>`x`: Position<br>`y`: Position<br>`z`: Position | – | – |
| `void despawn(String id)` | Nimmt an: Instanz. | `id`: Instanz | – | – |
| `void move(String id, double x, double y, double z)` | Methode `move`. | `id`: Instanz<br>`x`: Position<br>`y`: Position<br>`z`: Position | – | – |
| `double[] position(String id)` | Methode `position`. | `id`: Instanz oder `"player"` beziehungsweise `"camera"` | `{x, y, z}` oder `null`, wenn unbekannt | – |

## `GameVars`

```text
interface GameVars
```

Skriptvariablen (`$ name = ...`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Object get(String name)` | Methode `get`. | `name`: Variable | Wert oder `null` | – |
| `void set(String name, Object value)` | Methode `set`. | `name`: Variable<br>`value`: Wert | – | – |
| `int getInt(String name, int fallback)` | Methode `getInt`. | `name`: Variable<br>`fallback`: Wert, wenn die Variable fehlt oder keine Zahl ist | ganzzahliger Wert | – |

## `Keep`

```text
@interface Keep
```

Name bleibt beim Obfuskieren erhalten.

## `OnClick`

```text
@interface OnClick
```

Laeuft, wenn das Objekt mit dieser Id angeklickt oder benutzt wird: ein 3D-Objekt oder ein sichtbares 2D-Sprite mit diesem Tag (Treffer im umschliessenden Rechteck, das oberste anklickbare gewinnt).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String value()` | Liefert den Wert. | – | Objekt-Id | – |

## `OnLabel`

```text
@interface OnLabel
```

Laeuft beim Betreten eines Labels.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String value() default ""` | Liefert den Wert. | – | Labelname; leer = jedes Label (Parameter `String`) | – |

## `OnLoad`

```text
@interface OnLoad
```

Laeuft nach dem Laden oder Zurueckrollen.

## `OnSave`

```text
@interface OnSave
```

Laeuft unmittelbar vor dem Speichern.

## `OnZone`

```text
@interface OnZone
```

Laeuft beim Betreten der Zone mit dieser Id.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String value()` | Liefert den Wert. | – | Zonen-Id | – |

## `Save`

```text
@interface Save
```

Feld wird mit dem Spielstand gesichert und beim Zurueckrollen wiederhergestellt.

## `VJava`

```text
@interface VJava
```

Methode ist aus `.vjava` aufrufbar (nur `public`).
