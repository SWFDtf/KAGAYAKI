# `de.swfdtf.ui`: Hotspot bis QuoteBookScreen

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `Hotspot`

```text
class Hotspot extends UiNode
```

Clickable rectangular region typically placed inside an `Imagemap` or `Fixed` container.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Hotspot(Rect2f area, Runnable onClick)` | Creates a `Hotspot` covering `area` with an optional click handler. | `area`: hotspot rectangle relative to parent `Imagemap` or logical canvas<br>`onClick`: click callback (nullable) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Rect2f getArea()` | Returns configured hotspot area rectangle. | – | configured hotspot area rectangle | – |
| `Hotspot setArea(Rect2f area)` | Updates the hotspot area rectangle. | `area`: hotspot rectangle | `this` | – |
| `Hotspot setOnClick(Runnable onClick)` | Sets the click callback. | `onClick`: click callback (nullable) | `this` | – |
| `Runnable getOnClick()` | Returns configured click callback. | – | configured click callback | – |
| `Hotspot setHoveredColorHex(String hoveredColorHex)` | Sets an optional overlay tint color drawn when this hotspot is hovered. | `hoveredColorHex`: hex color string (nullable) | `this` | – |
| `String getHoveredColorHex()` | Returns hover highlight hex color, or `null`. | – | hover highlight hex color, or `null` | – |
| `boolean isInside(float lx, float ly)` | Tests whether logical coordinate `(lx, ly)` falls inside this hotspot's resolved bounds. | `lx`: logical X coordinate<br>`ly`: logical Y coordinate | `true` if inside | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |

## `HoverPreviewPopover`

```text
final class HoverPreviewPopover extends UiNode
```

Vorschau-Popover über Bezeichnern und Pfaden mit Miniatur, Wellenform, Charakterkarte oder Label-Auszug (`#1258`). Laden geschieht vollständig auf Hintergrund-Threads; Miniaturen liegen im Cache des `AsyncImageStreamer`, dessen `beginFrame()` der Render-Thread wie gewohnt aufruft.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DWELL_NANOS` | `long` | `300000000` | Verweildauer bis zur Anzeige in Nanosekunden. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HoverPreviewPopover(AsyncImageStreamer images, HoverPreviewResolver resolver, Executor executor, LongSupplier clock)` | Erzeugt das Popover. | `images`: Bild-Streamer (bestimmt die Miniaturgröße über seine Maximalkante)<br>`resolver`: Zielauflösung<br>`executor`: Hintergrund-Ausführung für Audio<br>`clock`: Uhr in Nanosekunden | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void pointAt(String text, int offset, float x, float y)` | Meldet die Mausposition; ein neues Ziel stößt sofort das Laden im Hintergrund an. | `text`: Quelltext<br>`offset`: Zeichenindex unter der Maus<br>`x`: logische X-Koordinate<br>`y`: logische Y-Koordinate | – | – |
| `Optional<HoverPreviewResolver.Target> shown()` | Liefert das angezeigte Ziel. | – | Ziel, sobald die Verweildauer erreicht ist | – |
| `Optional<AsyncImageStreamer.Entry> thumbnail()` | Liefert die Miniatur. | – | Eintrag oder leer | – |
| `Optional<CompletableFuture<HoverPreviewPopover.Waveform>> waveform()` | Liefert die Wellenform. | – | laufende oder fertige Dekodierung, oder leer | – |
| `boolean dispatchMouseDown(float lx, float ly, int button)` | – | `lx`<br>`ly`<br>`button` | – | – |

## `HoverPreviewPopover.Waveform`

```text
static final record HoverPreviewPopover.Waveform
```

Audiovorschau.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `seconds` | `double` | Länge |
| `peaks` | `float[]` | Spitzenwerte in `[0, 1]` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Waveform(double seconds, float[] peaks)` | – | `seconds`<br>`peaks` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double seconds()` | – | – | – | – |
| `float[] peaks()` | – | – | – | – |

## `HoverPreviewResolver`

```text
final class HoverPreviewResolver
```

Ordnet Bezeichner und Pfade unter dem Mauszeiger einem Vorschauziel zu (`#1258`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HoverPreviewResolver(Path root, List<String> sources)` | Indiziert Projektdateien und Deklarationen. | `root`: Projektverzeichnis<br>`sources`: Skriptquellen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<HoverPreviewResolver.Target> resolve(String text, int offset)` | Liefert das Ziel an einem Zeichenindex. | `text`: Quelltext<br>`offset`: Zeichenindex | Ziel oder leer | – |

## `HoverPreviewResolver.Kind`

```text
static final enum HoverPreviewResolver.Kind
```

Art eines Ziels.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `IMAGE` | Bild. |
| `AUDIO` | Audiodatei. |
| `CHARACTER` | Charakterkarte. |
| `LABEL` | Label-Zusammenfassung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static HoverPreviewResolver.Kind[] values()` | – | – | – | – |
| `static HoverPreviewResolver.Kind valueOf(String name)` | – | `name` | – | – |

## `HoverPreviewResolver.Target`

```text
static final record HoverPreviewResolver.Target
```

Ein Vorschauziel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `HoverPreviewResolver.Kind` | Art |
| `name` | `String` | Bezeichner oder Pfad wie im Skript |
| `file` | `Path` | Asset-Datei oder `null` |
| `lines` | `List<String>` | Textzeilen der Karte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Target(HoverPreviewResolver.Kind kind, String name, Path file, List<String> lines)` | – | `kind`<br>`name`<br>`file`<br>`lines` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `HoverPreviewResolver.Kind kind()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `Path file()` | – | – | – | – |
| `List<String> lines()` | – | – | – | – |

## `HudMarkerOcclusionSolver`

```text
final class HudMarkerOcclusionSolver
```

Entzerrt schwebende Weltmarker und hält Sperrzonen (Dialogbox, Kompass) frei (`#1923`). Ziele werden deterministisch nach Marker-Kennung auf den nächsten freien Platz gelegt; die angezeigte Position folgt mit kritisch gedämpfter Feder und ist nach 0,2 s überlappungsfrei.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HudMarkerOcclusionSolver(Rect2f screen)` | Erzeugt den Solver. | `screen`: nutzbare Bildschirmfläche | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setExclusions(List<Rect2f> zones)` | Setzt die Sperrzonen. | `zones`: Rechtecke, die frei bleiben | – | – |
| `void setReducedMotion(boolean reduced)` | Reduzierte Bewegung: Marker springen direkt an ihr Ziel. | `reduced`: an oder aus | – | – |
| `Map<String, Vec2f> update(List<HudMarkerOcclusionSolver.Marker> markers, double dt)` | Rechnet Ziele neu und führt die Dämpfung fort. | `markers`: Marker dieses Frames<br>`dt`: Sekunden seit dem letzten Aufruf | Mittelpunkte je Kennung | – |

## `HudMarkerOcclusionSolver.Marker`

```text
static final record HudMarkerOcclusionSolver.Marker
```

Weltmarker in Bildschirmkoordinaten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Kennung |
| `x` | `float` | Ankerpunkt X (Mitte) |
| `y` | `float` | Ankerpunkt Y (Mitte) |
| `width` | `float` | Breite |
| `height` | `float` | Höhe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Marker(String id, float x, float y, float width, float height)` | – | `id`<br>`x`<br>`y`<br>`width`<br>`height` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float width()` | – | – | – | – |
| `float height()` | – | – | – | – |

## `IconThemeManager`

```text
final class IconThemeManager implements AutoCloseable
```

Icon- und Cursor-Theme des Studios für Skalierungen von 100 % bis 300 % (`#1357`): je physischer Größe eine eigene Rasterung. Alle GL-/GLFW-Aufrufe gehören auf den Hauptthread.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_SCALE` | `float` | `1.0` | Kleinste Skalierung. |
| `MAX_SCALE` | `float` | `3.0` | Größte Skalierung. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IconThemeManager()` | Erzeugt das helle Standard-Theme. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setColor(int rgb)` | Wechselt die Theme-Farbe und verwirft die Rasterungen. | `rgb`: `0xRRGGBB` | – | – |
| `static int devicePixels(float logical, float scale)` | Physische Kantenlänge eines Icons. | `logical`: logische Größe<br>`scale`: Skalierung, wird auf 1 bis 3 begrenzt | Gerätepixel | – |
| `Texture texture(VectorIcon icon, int pixels)` | Liefert die Textur eines Icons in der Zielauflösung. | `icon`: Icon<br>`pixels`: Gerätepixel | Textur | – |
| `long createCursor(VectorIcon icon, float scale)` | Erzeugt einen GLFW-Cursor des Themes mit Hotspot oben links (`VectorIcon#ARROW`) bzw. in der Mitte. | `icon`: Cursor-Form<br>`scale`: Skalierung | Cursor-Handle für `glfwSetCursor` | – |
| `void close()` | – | – | – | – |

## `IconToolbar`

```text
class IconToolbar extends UiNode
```

Werkzeugleiste mit Vektor-Icons, gerastert in der Gerätedichte (`#1357`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ICON` | `float` | `24.0` | Logische Icon-Größe. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IconToolbar(IconThemeManager theme)` | Erzeugt eine leere Leiste. | `theme`: Icon-Theme | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void add(VectorIcon icon, Runnable action)` | Fügt ein Werkzeug an. | `icon`: Icon<br>`action`: Aktion | – | – |
| `void setScale(float value)` | Setzt die Skalierung; muss der Pixeldichte der Pipeline entsprechen. | `value`: Skalierung 1 bis 3 | – | – |
| `List<Rect2f> iconBounds()` | Liefert die auf ganze Gerätepixel gelegten Icon-Flächen. | – | Rechtecke in logischen Einheiten | – |

## `ImageButton`

```text
class ImageButton extends UiNode
```

Interactive image-backed button supporting distinct idle, hover, selected, and disabled asset paths.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ImageButton(String idlePath, String hoverPath, Runnable onClick)` | Creates an `ImageButton` with idle/hover image paths and click handler. | `idlePath`: idle image asset path<br>`hoverPath`: hover/focus image asset path (nullable; falls back to `idlePath`)<br>`onClick`: click callback (nullable) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ImageButton setDisabledPath(String disabledPath)` | Configures the texture asset path shown while disabled. | `disabledPath`: disabled image path (nullable) | `this` | – |
| `String getDisabledPath()` | Returns disabled image path, or `null`. | – | disabled image path, or `null` | – |
| `ImageButton setIdlePath(String idlePath)` | Sets the idle image asset path. | `idlePath`: idle image path | `this` | – |
| `String getIdlePath()` | Returns idle image path. | – | idle image path | – |
| `ImageButton setHoverPath(String hoverPath)` | Sets the hover/focus image asset path. | `hoverPath`: hover image path | `this` | – |
| `String getHoverPath()` | Returns hover image path. | – | hover image path | – |
| `ImageButton setSelectedPath(String selectedPath)` | Sets an optional selected/pressed image asset path. | `selectedPath`: selected image path (nullable) | `this` | – |
| `String getSelectedPath()` | Returns selected image path. | – | selected image path | – |
| `ImageButton setSelected(boolean selected)` | Sets the selected state. | `selected`: `true` if selected | `this` | – |
| `boolean isSelected()` | Returns `true` if selected. | – | `true` if selected | – |
| `ImageButton setOnClick(Runnable onClick)` | Sets the click callback. | `onClick`: click callback (nullable) | `this` | – |
| `Runnable getOnClick()` | Returns click callback. | – | click callback | – |
| `String getCurrentImagePath()` | Resolves which image asset path should currently be displayed based on enabled, selected, pressed, hovered, and focused state. | – | active image asset path | – |
| `void click()` | Invokes the click callback if enabled. | – | – | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |

## `Imagemap`

```text
class Imagemap extends UiNode
```

Image-map container combining a `ground` base image, an optional `hover` overlay texture, and positioned `Hotspot` / `Hotbar` child regions.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Imagemap(String groundPath, String hoverPath)` | Creates an `Imagemap` with base ground and optional hover-state image paths. | `groundPath`: base image asset path<br>`hoverPath`: hover overlay image asset path (nullable) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String getGroundPath()` | Returns ground image asset path. | – | ground image asset path | – |
| `Imagemap setGroundPath(String groundPath)` | Sets the ground image asset path. | `groundPath`: ground asset path | `this` | – |
| `String getHoverPath()` | Returns hover image asset path, or `null`. | – | hover image asset path, or `null` | – |
| `Imagemap setHoverPath(String hoverPath)` | Sets the hover overlay image asset path. | `hoverPath`: hover asset path (nullable) | `this` | – |
| `Hotspot addHotspot(Rect2f area, Runnable onClick)` | Creates, registers, and returns a clickable `Hotspot` within this imagemap. | `area`: hotspot region relative to this imagemap's content box<br>`onClick`: click callback | created `Hotspot` | – |
| `Hotbar addHotbar(Rect2f area, Supplier<Float> valueSupplier, float maxValue)` | Creates, registers, and returns a `Hotbar` gauge within this imagemap. | `area`: hotbar region relative to this imagemap's content box<br>`valueSupplier`: dynamic value supplier<br>`maxValue`: maximum gauge value | created `Hotbar` | – |
| `UiNode addChild(UiNode child)` | – | `child` | – | – |
| `boolean removeChild(UiNode child)` | – | `child` | – | – |
| `void clearChildren()` | – | – | – | – |
| `List<Hotspot> getHotspots()` | Returns unmodifiable list of registered `Hotspot`s. | – | unmodifiable list of registered `Hotspot`s | – |
| `List<Hotbar> getHotbars()` | Returns unmodifiable list of registered `Hotbar`s. | – | unmodifiable list of registered `Hotbar`s | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |

## `InputModality`

```text
final class InputModality
```

Merkt die letzte Eingabeart für `:focus-visible` (`#1861`): Tab, Pfeiltasten und Gamepad-Navigation zeigen den Fokus, ein Mausklick blendet ihn aus. Gemeldet wird vom `ScreenManager`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean keyboardNavigation()` | Liefert, ob zuletzt per Tastatur oder Gamepad navigiert wurde. | – | `true` bei Tastatur-/Gamepad-Navigation | – |
| `static void pointerUsed()` | Meldet eine Zeigereingabe. | – | – | – |
| `static void navigationUsed()` | Meldet eine Gamepad-Navigation. | – | – | – |
| `static void keyUsed(int key)` | Meldet eine Taste; nur Navigationstasten schalten auf Tastaturbedienung. | `key`: GLFW-Tastencode | – | – |

## `InputOverlayScreen`

```text
class InputOverlayScreen extends Screen
```

Modal text input overlay screen (`Z = 300`) rendering `ScriptRuntime.InputPrompt` with a `TextInput` field and Confirm `TextButton`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"input_overlay"` | Canonical screen registry name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InputOverlayScreen(ScriptSession session)` | Creates an `InputOverlayScreen` bound to `session`. | `session`: active script session | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onShow()` | – | – | – | – |
| `void update(double dt)` | – | `dt` | – | – |
| `void syncFromRuntime(boolean force)` | Synchronizes prompt text, default value, allowed characters, and max length from runtime. | `force`: `true` to force UI refresh even if prompt is unchanged | – | – |
| `void submitCurrentText(String text)` | Submits the current input text to `ScriptSession#submitInput(String)`. | `text`: submitted value | – | – |
| `TextWidget getPromptLabel()` | Returns the promptLabel value. | – | the resulting value | – |
| `TextInput getTextInput()` | Returns the textInput value. | – | the resulting value | – |
| `TextButton getConfirmButton()` | Returns the confirmButton value. | – | the resulting value | – |

## `InterruptibleGestureTracker`

```text
final class InterruptibleGestureTracker
```

Wisch- und Schubladengeste entlang einer Achse (`#1869`). Beim Ziehen folgt der Wert dem Zeiger 1:1 mit dem Greifversatz (außerhalb der Haltepunkte mit Gummiband-Widerstand). Beim Loslassen wird die gemessene Endgeschwindigkeit an eine Feder der `SpringTransitionEngine` übergeben; das Ziel ist der Haltepunkt nahe der Schwungprojektion. Ein erneuter Griff übernimmt den angezeigten Wert ohne Sprung.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InterruptibleGestureTracker(double extent, double initial, double... snaps)` | Erzeugt den Tracker. | `extent`: Länge der Schublade (Maß für den Randwiderstand)<br>`initial`: Startwert<br>`snaps`: Haltepunkte, z. B. `0` (offen) und `extent` (geschlossen) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setReduceMotion(boolean reduce)` | Schaltet „Bewegung reduzieren“: Loslassen springt direkt zum Ziel. | `reduce`: `true` für keine Bewegung | – | – |
| `void press(double pointer, double time)` | Greift die Schublade, auch mitten in einer Animation. | `pointer`: Zeigerposition auf der Achse<br>`time`: Zeitstempel in Sekunden | – | – |
| `void drag(double pointer, double time)` | Zeigerbewegung während des Griffs. | `pointer`: Zeigerposition<br>`time`: Zeitstempel in Sekunden | – | – |
| `double release(double time)` | Lässt los und übergibt die Geschwindigkeit an die Feder. | `time`: Zeitstempel in Sekunden | gewählter Haltepunkt | – |
| `void animateTo(double target)` | Fährt programmatisch (z. B. Schließen-Knopf) zu einem Haltepunkt, vom angezeigten Wert aus. | `target`: Zielwert | – | – |
| `void update(double dt)` | Schreibt die Feder fort. | `dt`: Sekunden | – | – |
| `double value()` | Angezeigter Wert. | – | Position auf der Achse | – |
| `double velocity()` | Aktuelle Federgeschwindigkeit. | – | Einheiten je Sekunde | – |
| `boolean isDragging()` | Wird gerade gezogen? | – | `true` zwischen Griff und Loslassen | – |

## `InventoryMatrixWidget`

```text
class InventoryMatrixWidget extends UiNode
```

Mehrzelliges Matrix-Inventar mit rechteckigen Item-Flächen, Stapeln, Schnelltransfer, Auto-Sort und Kategorie-Filter (`#1839`). Die Belegung liegt als Zellenraster vor: Platzierungs- und Kollisionsprüfung eines `w×h`-Items liest höchstens `w*h` Zellen, unabhängig von der Anzahl bereits abgelegter Items. Bedienung: Linksklick nimmt auf bzw. legt ab (gleiche Items werden gestapelt), Rechtsklick halbiert einen Stapel, `Shift+Klick` überträgt in das Ziel-Inventar, `Escape` legt zurück.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InventoryMatrixWidget(int columns, int rows, float cellSize)` | Erzeugt ein leeres Inventar. | `columns`: Spalten<br>`rows`: Zeilen<br>`cellSize`: Zellengröße in logischen Pixeln | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean canPlace(int width, int height, int x, int y)` | Prüft, ob eine Fläche frei ist. | `width`: Breite in Zellen<br>`height`: Höhe in Zellen<br>`x`: linke Spalte<br>`y`: obere Zeile | `true` wenn die Fläche im Raster liegt und frei ist | – |
| `int getLastProbeCount()` | Liefert die Zahl der bei der letzten Prüfung gelesenen Zellen. | – | Zellzugriffe | – |
| `int place(InventoryMatrixWidget.Item item, int x, int y)` | Legt einen Stapel an eine feste Position. | `item`: Stapel<br>`x`: linke Spalte<br>`y`: obere Zeile | Handle oder `0` bei Ablehnung | – |
| `int add(InventoryMatrixWidget.Item item)` | Fügt Items ein: erst vorhandene Stapel auffüllen, dann freie Flächen zeilenweise belegen. | `item`: Stapel | nicht untergebrachte Anzahl | – |
| `InventoryMatrixWidget.Item remove(int handle)` | Entfernt einen Stapel. | `handle`: Handle | entfernter Stapel oder `null` | – |
| `boolean move(int handle, int x, int y)` | Verschiebt einen Stapel. | `handle`: Handle<br>`x`: linke Spalte<br>`y`: obere Zeile | `false` bei Überlappung oder unbekanntem Handle (Raster bleibt unverändert) | – |
| `boolean split(int handle, int amount)` | Teilt einen Stapel; der abgetrennte Teil landet auf der ersten freien Fläche. | `handle`: Handle<br>`amount`: abzutrennende Anzahl | `false` bei ungültiger Anzahl oder fehlendem Platz | – |
| `int quickTransfer(int handle, InventoryMatrixWidget target)` | Überträgt einen Stapel (ganz oder soweit Platz ist) in ein anderes Inventar. | `handle`: Handle<br>`target`: Ziel | übertragene Anzahl | – |
| `boolean autoSort()` | Sortiert deterministisch (Fläche, Höhe, Kategorie, ID, Anzahl) und packt zeilenweise neu. | – | `false`, wenn die Neupackung nicht aufgeht; dann bleibt alles unverändert | – |
| `void setCategoryFilter(String category)` | Setzt den Kategorie-Filter; ausgefilterte Items sind abgedunkelt und nicht anklickbar. | `category`: Kategorie oder `null` für alle | – | – |
| `List<InventoryMatrixWidget.Placement> getVisiblePlacements()` | Liefert die zum Filter passenden Stapel. | – | Platzierungen | – |
| `List<InventoryMatrixWidget.Placement> getPlacements()` | Liefert alle Stapel. | – | Platzierungen | – |
| `InventoryMatrixWidget.Placement placementAt(int x, int y)` | Liefert den Stapel an einer Zelle. | `x`: Spalte<br>`y`: Zeile | Platzierung oder `null` | – |
| `void setTransferTarget(InventoryMatrixWidget target)` | Setzt das Ziel für `Shift+Klick`. | `target`: Ziel-Inventar oder `null` | – | – |
| `int getHeldHandle()` | Liefert den gerade aufgenommenen Stapel. | – | Handle oder `0` | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |

## `InventoryMatrixWidget.Item`

```text
static final record InventoryMatrixWidget.Item
```

Unveränderlicher Item-Stapel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Item-Typ (gleiche IDs sind stapelbar) |
| `category` | `String` | Kategorie für den Filter |
| `width` | `int` | Breite in Zellen |
| `height` | `int` | Höhe in Zellen |
| `count` | `int` | Anzahl im Stapel |
| `maxStack` | `int` | maximale Stapelgröße |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Item(String id, String category, int width, int height, int count, int maxStack)` | Prüft Maße und Anzahl. | `id`<br>`category`<br>`width`<br>`height`<br>`count`<br>`maxStack` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `InventoryMatrixWidget.Item withCount(int newCount)` | Liefert denselben Typ mit anderer Anzahl. | `newCount`: Anzahl | neuer Stapel | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String category()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `int count()` | – | – | – | – |
| `int maxStack()` | – | – | – | – |

## `InventoryMatrixWidget.Placement`

```text
static final record InventoryMatrixWidget.Placement
```

Abgelegter Stapel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `handle` | `int` | stabile Kennung innerhalb dieses Inventars |
| `item` | `InventoryMatrixWidget.Item` | Stapel |
| `x` | `int` | linke Spalte |
| `y` | `int` | obere Zeile |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Placement(int handle, InventoryMatrixWidget.Item item, int x, int y)` | – | `handle`<br>`item`<br>`x`<br>`y` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int handle()` | – | – | – | – |
| `InventoryMatrixWidget.Item item()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |

## `KanbanBoardWidget`

```text
class KanbanBoardWidget extends UiNode
```

Kanban-Board mit vertikal virtualisierten Spalten, Spaltenlimits und Drag-Transfer (`#1944`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `KanbanBoardWidget()` | Erzeugt ein leeres Board. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int addColumn(String title, int limit)` | Fügt eine Spalte an. | `title`: Titel<br>`limit`: maximale Karten, `0` unbegrenzt | Spaltenindex | – |
| `boolean addCard(int column, KanbanBoardWidget.Card card)` | Legt eine Karte ab. | `column`: Spalte<br>`card`: Karte | `false` bei voller Spalte | – |
| `boolean move(String cardId, int to)` | Verschiebt eine Karte; beide Zähler stehen vor jedem Listener fest. | `cardId`: Karte<br>`to`: Zielspalte | `false` (ohne Änderung), wenn die Karte fehlt oder die Spalte voll ist | – |
| `void addMoveListener(Runnable listener)` | Meldet abgeschlossene Verschiebungen. | `listener`: Rückruf | – | – |
| `int count(int column)` | Liefert den Spaltenzähler. | `column`: Spalte | Kartenzahl | – |
| `String headerText(int column)` | Liefert den Spaltenkopf. | `column`: Spalte | z. B. `Offen (2/5)` | – |
| `VirtualScrollView view(int column)` | Liefert die virtualisierte Kartenliste. | `column`: Spalte | Liste | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |
| `void layout(Rect2f resolved)` | – | `resolved` | – | – |

## `KanbanBoardWidget.Card`

```text
static final record KanbanBoardWidget.Card
```

Karte.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutige Kennung |
| `title` | `String` | Beschriftung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Card(String id, String title)` | – | `id`<br>`title` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String title()` | – | – | – | – |

## `KeyframeEditing`

```text
final class KeyframeEditing
```

Einrasten, proportionales Strecken und Ripple-Verschieben von Keyframes (`#1268`). Gesperrte Spuren bleiben stets unverändert (`#1269`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double snap(double time, Collection<Double> candidates, double tolerance)` | Rastet eine Zeit am nächsten Kandidaten ein. | `time`: Sekunden<br>`candidates`: Zeiten von Nachbar-Keys und Markern<br>`tolerance`: Fangbereich in Sekunden | Kandidat innerhalb des Fangbereichs, sonst `time` | – |
| `static void move(SceneTimeline timeline, Map<SceneTimeline.Keyframe, Double> origins, Set<SceneTimeline.Keyframe> selected, double delta, boolean ripple)` | Verschiebt die Auswahl gemeinsam. | `timeline`: Zeitleiste<br>`origins`: Ausgangszeiten aller Keys<br>`selected`: Auswahl<br>`delta`: Sekunden<br>`ripple`: `true`: alle Folge-Keys rücken nach | – | – |
| `static void stretch(SceneTimeline timeline, Map<SceneTimeline.Keyframe, Double> origins, Set<SceneTimeline.Keyframe> selected, double pivot, double factor, boolean ripple)` | Skaliert die Abstände der Auswahl um einen festen Drehpunkt. | `timeline`: Zeitleiste<br>`origins`: Ausgangszeiten aller Keys<br>`selected`: Auswahl<br>`pivot`: ruhende Zeit<br>`factor`: Streckfaktor (`>= 0`)<br>`ripple`: `true`: Folge-Keys rücken um die Längenänderung nach | – | – |

## `LiveLayoutBoxInspector`

```text
class LiveLayoutBoxInspector extends Screen
```

Debug-Overlay (`#1886`) über dem laufenden Spiel: Margin, Padding, Gaps, Grid-Linien und Flex-Achsen des Widgets unter dem Zeiger samt exakten Maßen. Werte werden je Zugriff neu aus dem Layout gelesen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"layout_inspector"` | Screen-Name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LiveLayoutBoxInspector(ScreenManager screens)` | Erzeugt das zunächst verborgene Overlay. | `screens`: beobachteter Screen-Stack | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `LiveLayoutBoxInspector.Measurement hovered()` | Widget unter dem Zeiger. | – | Maße oder `null` | – |
| `static List<Rect2f> gaps(UiNode container)` | Lücken zwischen aufeinanderfolgenden Kindern. | `container`: Container | Rechtecke der Gaps | – |
| `static List<Rect2f> gridLines(UiNode container)` | Grid-Linien (als 1 Pixel breite Rechtecke) eines Grid-Containers. | `container`: Container | Linien, leer außerhalb von Grids | – |
| `static List<Rect2f> flexAxes(UiNode container)` | Haupt- und Querachse eines Flex-Containers. | `container`: Container | Hauptachse, Querachse; leer außerhalb von Flexboxen | – |

## `LiveLayoutBoxInspector.Measurement`

```text
static final record LiveLayoutBoxInspector.Measurement
```

Maße eines Widgets.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `node` | `UiNode` | Widget |
| `bounds` | `Rect2f` | Rechteck |
| `margin` | `float[]` | links, oben, rechts, unten |
| `padding` | `float[]` | links, oben, rechts, unten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Measurement(UiNode node, Rect2f bounds, float[] margin, float[] padding)` | – | `node`<br>`bounds`<br>`margin`<br>`padding` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String label()` | Anzeigetext. | – | Maße, Margin und Padding | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `UiNode node()` | – | – | – | – |
| `Rect2f bounds()` | – | – | – | – |
| `float[] margin()` | – | – | – | – |
| `float[] padding()` | – | – | – | – |

## `LockScrollLink`

```text
final class LockScrollLink
```

Koppelt das Scrollen zweier Editor-Ansichten (`#1253`), wahlweise über den Zeilenabstand oder über übereinstimmende `label`-/Say-Anker. Im Anker-Modus werden Übersetzungsblöcke (`translate <sprache> <id>:` mit Originalkommentar bzw. `old`-Zeilen) den Say-Zeilen des Originals zugeordnet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LockScrollLink(SplitEditorPane left, SplitEditorPane right)` | Verbindet zwei Ansichten; die Kopplung ist zunächst aus. | `left`: linke Ansicht<br>`right`: rechte Ansicht | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean toggle()` | Schaltet die Kopplung um; beim Einschalten wird der aktuelle Zeilenabstand gemerkt. | – | `true`, wenn jetzt gekoppelt | – |
| `void setMode(LockScrollLink.Mode value)` | Setzt die Kopplungsart. | `value`: Art | – | – |
| `static List<LockScrollLink.Anchor> anchors(String text)` | Liefert die Anker eines Skripts. | `text`: Quelltext | Anker in Zeilenreihenfolge | – |

## `LockScrollLink.Anchor`

```text
static final record LockScrollLink.Anchor
```

Ein Anker.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `line` | `int` | Zeile ab `0` |
| `key` | `String` | Schlüssel, der in beiden Dokumenten denselben Block bezeichnet |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Anchor(int line, String key)` | – | `line`<br>`key` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int line()` | – | – | – | – |
| `String key()` | – | – | – | – |

## `LockScrollLink.Mode`

```text
static final enum LockScrollLink.Mode
```

Kopplungsart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LINE` | Fester Abstand der Zeilennummern. |
| `ANCHOR` | Übereinstimmende Anker. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LockScrollLink.Mode[] values()` | – | – | – | – |
| `static LockScrollLink.Mode valueOf(String name)` | – | `name` | – | – |

## `MainMenuScreen`

```text
class MainMenuScreen extends Screen
```

Built-in Dark-Slate Main Menu screen (`Z = 400`, modal) providing game launch, newest-save Continue, Load, Gallery, Music Room, Endings, Achievements, Preferences, Controls, About, and Quit actions.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"main_menu"` | Canonical screen registry name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MainMenuScreen(ScriptSession session, ScreenManager screenManager)` | Creates a `MainMenuScreen` bound to `session` and `screenManager`. | `session`: active script session<br>`screenManager`: screen manager for navigating sub-screens | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void applyLocalizedLabels()` | Updates all main-menu button labels from the active `LocalizationManager` locale. | – | – | – |
| `void onShow()` | – | – | – | – |
| `void refreshContinueState()` | Scans saved slots (manual, quick, auto) to locate the newest save for the Continue button. | – | – | – |
| `String getNewestSaveSlotId()` | Returns the slot identifier of the newest detected save, if any. | – | slot id or `null` | – |
| `TextWidget getTitleBanner()` | Returns the titleBanner value. | – | the resulting value | – |
| `TextButton getStartButton()` | Returns the startButton value. | – | the resulting value | – |
| `TextButton getContinueButton()` | Returns the continueButton value. | – | the resulting value | – |
| `TextButton getLoadButton()` | Returns the loadButton value. | – | the resulting value | – |
| `TextButton getGalleryButton()` | Returns the galleryButton value. | – | the resulting value | – |
| `TextButton getMusicRoomButton()` | Returns the musicRoomButton value. | – | the resulting value | – |
| `TextButton getEndingsButton()` | Returns the endingsButton value. | – | the resulting value | – |
| `TextButton getAchievementsButton()` | Returns the achievementsButton value. | – | the resulting value | – |
| `TextButton getPreferencesButton()` | Returns the preferencesButton value. | – | the resulting value | – |
| `TextButton getControlsButton()` | Returns the controlsButton value. | – | the resulting value | – |
| `TextButton getAboutButton()` | Returns the aboutButton value. | – | the resulting value | – |
| `TextButton getQuitButton()` | Returns the quitButton value. | – | the resulting value | – |

## `MapClusterLayer`

```text
final class MapClusterLayer extends UiNode
```

Kartenebene mit beschrifteten Sammel-Badges aus `MapMarkerClusterSolver` (`#1930`); ein Klick auf ein Badge zoomt unterbrechbar per Feder bis zu dessen Auflösung.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MapClusterLayer(MapMarkerClusterSolver solver, float startZoom, float startX, float startY)` | Erzeugt die Ebene. | `solver`: Cluster-Solver<br>`startZoom`: Pixel je Welteinheit<br>`startX`: Kartenmitte X<br>`startY`: Kartenmitte Y | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setReducedMotion(boolean reduced)` | Reduzierte Bewegung: Zoom springt ohne Feder. | `reduced`: an oder aus | – | – |
| `float zoom()` | Aktuelle Zoomstufe. | – | Pixel je Welteinheit | – |
| `List<MapMarkerClusterSolver.Cluster> clusters()` | Aktuell sichtbare Badges. | – | Cluster | – |
| `float[] screenPosition(MapMarkerClusterSolver.Cluster c)` | Bildschirmposition eines Badges. | `c`: Badge | `{x, y}` | – |
| `void update(double dt)` | – | `dt` | – | – |

## `MapMarkerClusterSolver`

```text
final class MapMarkerClusterSolver
```

Räumliches Clustering von Kartenpins über einen einmal aufgebauten Quadtree (`#1930`). Je Zoomstufe wird nur abgefragt: Knoten, die auf dem Bildschirm kleiner als der Clusterradius sind, ergeben ein Sammel-Badge; danach verschmelzen Nachbarn über Zellgrenzen hinweg.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MapMarkerClusterSolver(List<MapMarkerClusterSolver.Pin> pins)` | Baut den Quadtree. | `pins`: Kartenpins | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int size()` | Anzahl der Pins. | – | Anzahl | – |
| `List<MapMarkerClusterSolver.Cluster> cluster(float zoom, float radiusPixels)` | Clustert für eine Zoomstufe. | `zoom`: Bildschirmpixel je Welteinheit (`> 0`)<br>`radiusPixels`: Verschmelzungsradius in Bildschirmpixeln | Badges und Einzelpins | – |
| `float expansionZoom(MapMarkerClusterSolver.Cluster cluster, float zoom, float radiusPixels)` | Zoomstufe, bei der sich ein Badge auflöst (Klick-Zoom). | `cluster`: angeklicktes Badge<br>`zoom`: aktuelle Zoomstufe<br>`radiusPixels`: Verschmelzungsradius | neue Zoomstufe, höchstens 2^20-fach | – |

## `MapMarkerClusterSolver.Cluster`

```text
static final record MapMarkerClusterSolver.Cluster
```

Sammel-Badge oder Einzelpin.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `float` | Schwerpunkt X (Welt) |
| `y` | `float` | Schwerpunkt Y (Welt) |
| `count` | `int` | Anzahl enthaltener Pins |
| `bounds` | `Rect2f` | Weltrechteck der enthaltenen Pins |
| `pin` | `int` | Einzelpin-Kennung bei `count == 1`, sonst -1 |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Cluster(float x, float y, int count, Rect2f bounds, int pin)` | – | `x`<br>`y`<br>`count`<br>`bounds`<br>`pin` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String label()` | Beschriftung des Badges. | – | Anzahl, ab 1000 gekürzt | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `int count()` | – | – | – | – |
| `Rect2f bounds()` | – | – | – | – |
| `int pin()` | – | – | – | – |

## `MapMarkerClusterSolver.Pin`

```text
static final record MapMarkerClusterSolver.Pin
```

Kartenpin in Weltkoordinaten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | Kennung |
| `x` | `float` | Welt-X |
| `y` | `float` | Welt-Y |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Pin(int id, float x, float y)` | – | `id`<br>`x`<br>`y` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |

## `MaskedTextField`

```text
class MaskedTextField extends UiNode
```

Maskiertes Eingabefeld (`#1891`). Platzhalter: `0` Ziffer, `H` Hex (groß), `A` Buchstabe (groß), `*` Buchstabe oder Ziffer (groß); alle anderen Zeichen sind Literale und werden übersprungen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DATE_MASK` | `String` | `"00.00.0000"` | Datum `TT.MM.JJJJ`. |
| `HEX_COLOR_MASK` | `String` | `"#HHHHHH"` | Hex-Farbe. |
| `PORT_MASK` | `String` | `"00000"` | Netzwerk-Port. |
| `SAVE_CODE_MASK` | `String` | `"****-****-****"` | Speicher-Code. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MaskedTextField(String mask)` | Erzeugt ein Feld. | `mask`: Eingabemaske | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `MaskedTextField setClipboard(Supplier<String> reader)` | Setzt die Quelle für `Strg/Cmd+V`. | `reader`: Zwischenablage | `this` | – |
| `void insert(String input)` | Fügt Text ein (Tippen wie Einfügen); Literale werden übersprungen, unpassende Zeichen verworfen. Füllt der Text allein die ganze Maske, ersetzt er den bisherigen Inhalt. | `input`: Eingabe | – | – |
| `String getText()` | Angezeigter Text samt Literalen. | – | formatierter Text, leer ohne Eingabe | – |
| `boolean isComplete()` | Ob alle Platzhalter gefüllt sind. | – | `true` bei vollständiger Eingabe | – |
| `void clear()` | Leert das Feld. | – | – | – |

## `MasonryLayoutContainer`

```text
class MasonryLayoutContainer extends UiNode
```

Masonry-Layout (`#1854`): Jede sichtbare Karte kommt in die aktuell kürzeste Spalte. Bliebe die Differenz der Spaltenhöhen dabei bei mindestens `BALANCE_LIMIT` mittleren Kartenhöhen, wird stattdessen mit den höchsten Karten zuerst verteilt; innerhalb einer Spalte bleibt die Kind-Reihenfolge erhalten.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BALANCE_LIMIT` | `float` | `1.2` | Zulässige Spaltendifferenz in mittleren Kartenhöhen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MasonryLayoutContainer()` | Erzeugt einen leeren Container mit drei Spalten. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `MasonryLayoutContainer setColumns(int count, float spacing)` | Setzt Spaltenzahl und Abstand. | `count`: Spalten (`>= 1`)<br>`spacing`: Abstand zwischen Karten und Spalten | `this` | – |
| `float[] columnHeights()` | Liefert die Spaltenhöhen des letzten Layouts ohne Innenrand. | – | Kopie der Höhen | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |

## `MiniInspectorScreen`

```text
class MiniInspectorScreen extends Screen
```

Kompakte Leiste über Fenster B bei minimiertem Studio (`#1354`): Play/Pause, Variablen-Watch und Hot-Reload. Während der Pause ist sie modal, damit Eingaben das Spiel nicht weiterschalten.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"mini_inspector"` | Screen-Name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MiniInspectorScreen(BooleanSupplier paused, Consumer<Boolean> pause, Supplier<Map<String, Object>> variables, Runnable hotReload)` | Erzeugt die Leiste. | `paused`: aktueller Pausenzustand<br>`pause`: setzt die Pause<br>`variables`: Momentaufnahme der Spielvariablen<br>`hotReload`: lädt die Skripte neu | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void update(double dt)` | – | `dt` | – | – |
| `TextButton playPauseButton()` | Liefert die Play/Pause-Schaltfläche. | – | Schaltfläche | – |
| `TextButton reloadButton()` | Liefert die Hot-Reload-Schaltfläche. | – | Schaltfläche | – |
| `String watchText()` | Liefert den angezeigten Watch-Text. | – | Zeilen `name = wert` | – |

## `MinimapWidget`

```text
final class MinimapWidget extends UiNode
```

Minimap-HUD mit Kachel- oder Vektorkarte, Fog-of-War, Blickkegel, Quest-Markern und stufenlosem Zoom (`#1836`). Weltkoordinaten entsprechen Texeln der `FogOfWarMask` (Ursprung oben links). Die Karte wird nur nach Änderungen neu gerastert, die Maske nur im geänderten Rechteck hochgeladen. Der GL-Kontext muss beim Rendern und bei `dispose()` aktuell sein.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_ZOOM` | `float` | `1.0` | Kleinster Zoom (ganze Karte). |
| `MAX_ZOOM` | `float` | `8.0` | Größter Zoom. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MinimapWidget(int worldWidth, int worldHeight)` | Erzeugt eine Minimap über einer Karte von `worldWidth × worldHeight` Einheiten. | `worldWidth`: Breite der Fog-Maske<br>`worldHeight`: Höhe der Fog-Maske | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `FogOfWarMask fog()` | Fog-of-War-Maske. | – | Maske | – |
| `void setTileMap(int columns, int rows, int[] indices, String[] colors)` | Setzt eine Kachelkarte, die die gesamte Welt abdeckt. | `columns`: Spalten<br>`rows`: Zeilen<br>`indices`: Kachelindizes zeilenweise (`columns * rows`)<br>`colors`: Hex-Farbe je Index | – | – |
| `void addVectorLine(float x0, float y0, float x1, float y1, float width, String colorHex)` | Fügt eine Linie der Vektorkarte hinzu (wird über die Kacheln gezeichnet). | `x0`: Start x<br>`y0`: Start y<br>`x1`: Ende x<br>`y1`: Ende y<br>`width`: Strichbreite in Welteinheiten<br>`colorHex`: Farbe | – | – |
| `void setPlayer(float x, float y, float heading, float revealRadius)` | Setzt Position und Blickrichtung des Spielers und deckt den Umkreis auf. | `x`: Welt-x<br>`y`: Welt-y<br>`heading`: Grad im Uhrzeigersinn, 0 = nach oben<br>`revealRadius`: Sichtradius in Welteinheiten | – | – |
| `void setViewCone(float halfAngleDegrees, float length)` | Konfiguriert den Blickkegel. | `halfAngleDegrees`: halber Öffnungswinkel<br>`length`: Länge in Welteinheiten | – | – |
| `void putMarker(MinimapWidget.QuestMarker marker)` | Setzt oder ersetzt einen Quest-Marker. | `marker`: Marker | – | – |
| `void removeMarker(String id)` | Entfernt einen Quest-Marker. | `id`: Kennung | – | – |
| `void setZoom(float value)` | Setzt den Zoom stufenlos. | `value`: Faktor, auf `MIN_ZOOM`..`MAX_ZOOM` begrenzt | – | – |
| `float zoom()` | Aktueller Zoom. | – | Faktor | – |
| `Rect2f viewRect()` | Sichtbarer Weltausschnitt: um den Spieler zentriert, an den Kartenrändern geklemmt. | – | Ausschnitt in Welteinheiten | – |
| `float[] markerScreenPosition(String id)` | Bildschirmposition eines Markers; außerhalb des Ausschnitts wird er an den Rand geklemmt. | `id`: Kennung | Mittelpunkt in Canvas-Koordinaten oder `null`, wenn unbekannt | – |
| `void uploadFog()` | Lädt nur die geänderte Masken-Region hoch (beim ersten Mal die ganze Textur). Wird von `render` aufgerufen und braucht einen aktuellen GL-Kontext. | – | – | – |
| `void dispose()` | Gibt Texturen und nativen Puffer frei. | – | – | – |

## `MinimapWidget.QuestMarker`

```text
static final record MinimapWidget.QuestMarker
```

Quest-Marker.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutige Kennung |
| `x` | `float` | Welt-x |
| `y` | `float` | Welt-y |
| `colorHex` | `String` | Farbe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QuestMarker(String id, float x, float y, String colorHex)` | – | `id`<br>`x`<br>`y`<br>`colorHex` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `String colorHex()` | – | – | – | – |

## `ModBrowserScreen`

```text
final class ModBrowserScreen extends Screen
```

Mod-Browser im Spiel (`#5849`): je Mod Name, Bewertung, Größe, Kurzvorschau und ein Installationsknopf. Die Installation wirkt sofort über `ModBrowser#install`, ohne Neustart. Fehler erscheinen als Text, nicht als Absturz.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"mod_browser"` | Name des Bildschirms im Screen-Stack. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ModBrowserScreen(ModBrowser browser)` | Baut den Bildschirm aus dem Katalog auf. | `browser`: Browser-Logik | `IOException`: bei Lesefehlern des Katalogs |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void refresh()` | Liest den Katalog neu ein und baut die Liste neu auf. | – | – | `IOException`: bei Zugriffsfehlern |

## `ModMenuScreen`

```text
final class ModMenuScreen extends Screen
```

Mod-Menü: je Mod ein Umschaltknopf, darüber Warnungen zu Konflikten (`#5845`) und Auflösungsproblemen. Jede Änderung wirkt sofort auf die `ModOverlay`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ModMenuScreen(ModLibrary library, ModOverlay overlay)` | Baut das Menü aus dem Stand auf der Platte und wendet die aktiven Mods an. | `library`: installierte Mods<br>`overlay`: Überlagerung | `IOException`: bei Lesefehlern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void refresh()` | Liest die Mods neu ein und baut das Menü neu auf. | – | – | `IOException`: bei Lesefehlern |

## `MotionSensitivityMatrix`

```text
final class MotionSensitivityMatrix
```

Feinstufige Bewegungs-Präferenzen (`#1911`): jeder Effekt ist einzeln abwählbar, „Reduzierte Bewegung“ sperrt alle. Die Matrix liest live aus den `PreferencesState`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MotionSensitivityMatrix(PreferencesState preferences)` | Erzeugt die Matrix. | `preferences`: Einstellungen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isAllowed(MotionSensitivityMatrix.Effect effect)` | Prüft, ob ein Effekt laufen darf. | `effect`: Effekt | `true`, wenn erlaubt | – |
| `void setAllowed(MotionSensitivityMatrix.Effect effect, boolean allowed)` | Wählt einen Effekt an oder ab. | `effect`: Effekt<br>`allowed`: `true` für erlaubt | – | – |

## `MotionSensitivityMatrix.Effect`

```text
static final enum MotionSensitivityMatrix.Effect
```

Einzeln abwählbare Bewegungsarten.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STAGE_SHAKE` | Bühnen-Erschütterung. |
| `UI_PARALLAX` | Parallaxe der Oberfläche. |
| `AUTO_SCROLL` | Selbsttätiges Scrollen. |
| `SPRING_OVERSHOOT` | Überschwingen von UI-Federn. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MotionSensitivityMatrix.Effect[] values()` | – | – | – | – |
| `static MotionSensitivityMatrix.Effect valueOf(String name)` | – | `name` | – | – |

## `MultiCursorModel`

```text
final class MultiCursorModel
```

Beliebig viele aktive Carets mit eigenem Clipboard-Stack je Caret (`#1254`). Das Modell kennt den Text nur als Parameter: jede ändernde Operation liefert den neuen Text zurück und führt alle Carets nach. Die Carets stehen stets in Dokumentreihenfolge und überlappen sich nicht.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MultiCursorModel(int caret)` | Erzeugt ein Modell mit einem Caret. | `caret`: Position | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void reset(int anchor, int caret)` | Verwirft alle Carets bis auf einen. | `anchor`: Anker<br>`caret`: Cursor | – | – |
| `void add(int anchor, int caret)` | Fügt ein Caret hinzu; ein vorhandenes, sich überschneidendes Caret wird ersetzt. | `anchor`: Anker<br>`caret`: Cursor | – | – |
| `List<MultiCursorModel.Cursor> cursors()` | Liefert die Carets in Dokumentreihenfolge. | – | unveränderliche Liste | – |
| `MultiCursorModel.Cursor primary()` | Liefert das zuletzt gesetzte Caret. | – | Haupt-Caret | – |
| `boolean isMulti()` | Prüft, ob mehr als ein Caret aktiv ist. | – | `true` bei mehreren Carets | – |
| `boolean selectNextOccurrence(String text)` | `Ctrl+D`: ohne Auswahl wird das Wort am Haupt-Caret ausgewählt, sonst das nächste freie Vorkommen. | `text`: Quelltext | `true`, wenn sich die Carets geändert haben | – |
| `void columnSelect(String text, int anchorLine, int anchorColumn, int caretLine, int caretColumn)` | Vertikale Blockauswahl: je Zeile ein Caret mit den Spalten `anchorColumn..caretColumn`. | `text`: Quelltext<br>`anchorLine`: Startzeile<br>`anchorColumn`: Startspalte<br>`caretLine`: Endzeile<br>`caretColumn`: Endspalte | – | – |
| `String insert(String text, String insert)` | Ersetzt jede Auswahl durch denselben Text. | `text`: Quelltext<br>`insert`: Einfügung | neuer Text | – |
| `String paste(String text, String clipboard)` | Fügt Zwischenablage-Zeilen ein: passt die Zeilenzahl zur Zahl der Carets, erhält Caret `i` genau Zeile `i`; sonst erhält jedes Caret den ganzen Text. | `text`: Quelltext<br>`clipboard`: Inhalt der Zwischenablage | neuer Text | – |
| `String copy(String text)` | Legt jede Auswahl auf den Stack ihres Carets. | `text`: Quelltext | alle Auswahlen, zeilenweise verbunden (für die System-Zwischenablage) | – |
| `String pasteOwn(String text)` | Fügt je Caret den obersten Eintrag seines eigenen Stacks ein. | `text`: Quelltext | neuer Text | – |
| `String deleteBackward(String text)` | Löscht Auswahlen oder je ein Zeichen vor den Carets. | `text`: Quelltext | neuer Text | – |
| `String deleteForward(String text)` | Löscht Auswahlen oder je ein Zeichen hinter den Carets. | `text`: Quelltext | neuer Text | – |
| `void move(String text, int delta, boolean extend)` | Bewegt alle Carets zeichenweise. | `text`: Quelltext<br>`delta`: `-1` oder `1`<br>`extend`: `true`, um die Auswahl zu erweitern | – | – |

## `MultiCursorModel.Cursor`

```text
static final class MultiCursorModel.Cursor
```

Ein Caret mit Selektion und Clipboard-Stack.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int anchor()` | Liefert den Anker. | – | Zeichenindex | – |
| `int caret()` | Liefert die Cursorposition. | – | Zeichenindex | – |
| `int start()` | Liefert den Selektionsbeginn. | – | Zeichenindex | – |
| `int end()` | Liefert das Selektionsende. | – | Zeichenindex hinter der Auswahl | – |

## `MultiModeCommandPalette`

```text
final class MultiModeCommandPalette extends UiNode
```

Tastatur-Palette mit den Modi `>` (Befehle), `@` (Symbole), `:` (Zeile) und `#` (Asset-Tags) samt Frecency-Ranking (`#1247`). `@name:n` springt zur `n`-ten Zeile des gefundenen Symbols : Die Definitionszeile (z. B. `label shop:`) ist Zeile 1. `:n` allein springt zur Zeile `n` der aktuellen Datei. Eingaben ohne Präfix gelten als Befehle. Treffer werden zuerst nach Trefferart (exakt, Präfix, Teilstring, Teilfolge), innerhalb derselben Art nach Frecency und danach alphabetisch sortiert.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `HALF_LIFE_MILLIS` | `long` | `259200000` | Halbwertszeit der Frecency-Gewichtung in Millisekunden (3 Tage). |
| `MAX_ROWS` | `int` | `10` | Maximal angezeigte Treffer. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MultiModeCommandPalette(MultiModeCommandPalette.Navigator navigator, LongSupplier clock)` | Erzeugt eine geschlossene Palette. | `navigator`: Empfänger der Sprünge<br>`clock`: Zeitquelle in Millisekunden (für die Frecency) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addEntry(MultiModeCommandPalette.Entry entry)` | Registriert oder ersetzt einen Eintrag (Schlüssel: Modus und Name). | `entry`: Eintrag | – | – |
| `void addSymbols(ProjectSymbolIndex index)` | Übernimmt Labels, Charaktere, Screens und Transforms als `@`- sowie Assets als `#`-Einträge. | `index`: Projektindex | – | – |
| `void setCurrentFile(Path file)` | Setzt die Datei, auf die sich `:n` bezieht. | `file`: aktuelle Datei | – | – |
| `void open(String initialQuery)` | Öffnet die Palette. | `initialQuery`: Vorbelegung, z. B. `">"` | – | – |
| `void close()` | Schließt die Palette. | – | – | – |
| `String query()` | Aktuelle Eingabe. | – | Eingabetext | – |
| `MultiModeCommandPalette.Mode mode()` | Modus der Eingabe. | – | Modus laut Präfix | – |
| `void setPriority(ToIntFunction<MultiModeCommandPalette.Entry> value)` | Setzt eine Rollen-Priorität (`#1333`): Höhere Werte stehen bei gleicher Trefferklasse weiter oben. | `value`: Priorität je Eintrag | – | – |
| `List<MultiModeCommandPalette.Entry> results()` | Treffer zur aktuellen Eingabe in Ranking-Reihenfolge. | – | Einträge (im Zeilenmodus leer) | – |
| `boolean accept()` | Führt die aktuelle Auswahl aus (wie Enter). | – | `true`, wenn etwas ausgeführt oder angesprungen wurde | – |

## `MultiModeCommandPalette.Entry`

```text
static final record MultiModeCommandPalette.Entry
```

Ein wählbarer Eintrag.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `mode` | `MultiModeCommandPalette.Mode` | Modus, in dem der Eintrag erscheint |
| `name` | `String` | Suchbegriff und Anzeige |
| `file` | `Path` | Zieldatei oder `null` |
| `line` | `int` | 1-basierte Zielzeile (nur mit Datei) |
| `action` | `Runnable` | Aktion für Befehle oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(MultiModeCommandPalette.Mode mode, String name, Path file, int line, Runnable action)` | Prüft Pflichtfelder. | `mode`<br>`name`<br>`file`<br>`line`<br>`action` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `MultiModeCommandPalette.Mode mode()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `Path file()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `Runnable action()` | – | – | – | – |

## `MultiModeCommandPalette.Mode`

```text
static final enum MultiModeCommandPalette.Mode
```

Palettenmodus.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `COMMAND` | Befehle. |
| `SYMBOL` | Symbole und Labels. |
| `LINE` | Zeilensprung. |
| `ASSET` | Asset-Tags. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MultiModeCommandPalette.Mode[] values()` | – | – | – | – |
| `static MultiModeCommandPalette.Mode valueOf(String name)` | – | `name` | – | – |

## `MultiModeCommandPalette.Navigator`

```text
static interface MultiModeCommandPalette.Navigator
```

Empfänger eines Sprungziels.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void goTo(Path file, int line)` | Springt zu einer Stelle. | `file`: Datei<br>`line`: 1-basierte Zeile | – | – |

## `MultiMonitorWindowManager`

```text
final class MultiMonitorWindowManager
```

Multi-Monitor-Fenstermanager für abgedockte Studio-Panels (`#1223`). Das Studio-Hauptfenster besitzt den Primärkontext, in dem geteilte Ressourcen (Texturen, Vertex-Puffer, Font-Atlanten) einmalig angelegt werden. Abgedockte Panels erhalten über `NativeWindowBackend` eigene native Fenster, deren Kontexte in derselben Share-Group liegen; kontextgebundene VAOs werden je Fenster beim ersten Frame aus den geteilten Puffern neu aufgebaut (isolierte VAOs). Der Viewport folgt stets der Framebuffer-Größe des Monitors, auf dem das Fenster liegt (DPI-Faktor). Beim Abdocken wird das Panel aus dem `DockLayoutEngine`-Baum entfernt und beim Zurückdocken wieder als Reiter in seinen ursprünglichen Tab-Container (bzw. den ersten verfügbaren) eingefügt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MultiMonitorWindowManager(NativeWindowBackend backend, String title, int width, int height)` | Erzeugt den Manager und das Studio-Hauptfenster (Primärkontext) auf Monitor 0. | `backend`: Fenster-Backend<br>`title`: Titel des Hauptfensters<br>`width`: Breite<br>`height`: Höhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<String> reattachOrphanedWindows()` | Holt abgedockte Fenster zurück, die nicht mehr vollständig in einem Arbeitsbereich liegen (`#1252`): sie werden auf den primären Monitor geschoben und bei Bedarf verkleinert, mit Platz für die Titelleiste. Wird bei Monitoränderungen automatisch aufgerufen. | – | verschobene Panels | – |
| `long primaryWindow()` | Liefert das Handle des Hauptfensters. | – | Handle | – |
| `int registerSharedTexture(String key, MultiMonitorWindowManager.SharedKind kind, int width, int height)` | Legt eine Textur bzw. einen Font-Atlas im Primärkontext (Share-Group) an. | `key`: Schlüssel<br>`kind`: `SharedKind#TEXTURE` oder `SharedKind#FONT_ATLAS`<br>`width`: Breite<br>`height`: Höhe | GL-Name | – |
| `int registerSharedBuffer(String key, float[] data)` | Legt einen Vertex-Puffer im Primärkontext (Share-Group) an. | `key`: Schlüssel<br>`data`: Vertexdaten (vec2) | GL-Name | – |
| `MultiMonitorWindowManager.PanelWindow undock(DockLayoutEngine dock, String panelId, int monitorIndex, int width, int height)` | Löst ein Panel aus dem Docking-Baum und öffnet es zentriert auf dem Zielmonitor in einem eigenen Fenster. | `dock`: Docking-Baum (`null` = ohne Baum)<br>`panelId`: Panel<br>`monitorIndex`: Zielmonitor (wird geklemmt)<br>`width`: Breite in Bildschirmkoordinaten<br>`height`: Höhe in Bildschirmkoordinaten | Fensterzustand | – |
| `MultiMonitorWindowManager.PanelWindow moveToMonitor(String panelId, int monitorIndex)` | Verschiebt ein abgedocktes Fenster auf einen anderen Monitor (Framebuffer folgt dem DPI-Faktor). | `panelId`: Panel<br>`monitorIndex`: Zielmonitor | neuer Fensterzustand | – |
| `MultiMonitorWindowManager.FrameReport renderFrame(String panelId, MultiMonitorWindowManager.PanelPainter painter)` | Rendert einen Frame eines abgedockten Panels in dessen Kontext: Kontext aktivieren, Viewport auf die aktuelle Framebuffer-Größe setzen, fehlende VAOs aus geteilten Puffern anlegen, zeichnen, präsentieren. | `panelId`: Panel<br>`painter`: Zeichenlogik | Frame-Bericht inkl. erstem GL-Fehler | – |
| `Optional<String> redock(DockLayoutEngine dock, String panelId)` | Schließt das Fenster eines Panels (kontextlokale VAOs verfallen) und dockt es wieder als Reiter an. | `dock`: Docking-Baum (`null` = ohne Baum)<br>`panelId`: Panel | ID des Tab-Containers, in den zurückgedockt wurde, oder leer ohne Baum | – |
| `List<MultiMonitorWindowManager.PanelWindow> undockedWindows()` | Liefert die abgedockten Fenster. | – | Fensterzustände | – |
| `void dispose()` | Schließt alle abgedockten Fenster und das Hauptfenster. | – | – | – |

## `MultiMonitorWindowManager.FrameReport`

```text
static final record MultiMonitorWindowManager.FrameReport
```

Ergebnis eines gerenderten Panel-Frames.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `panelId` | `String` | Panel |
| `frameIndex` | `long` | 1-basierte Frame-Nummer des Fensters |
| `framebufferWidth` | `int` | Framebuffer-Breite in Pixeln |
| `framebufferHeight` | `int` | Framebuffer-Höhe in Pixeln |
| `glError` | `int` | erster in diesem Frame aufgetretener GL-Fehler oder `NativeWindowBackend#GL_NO_ERROR` |
| `vaosCreated` | `int` | in diesem Frame neu angelegte kontextlokale VAOs |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FrameReport(String panelId, long frameIndex, int framebufferWidth, int framebufferHeight, int glError, int vaosCreated)` | – | `panelId`<br>`frameIndex`<br>`framebufferWidth`<br>`framebufferHeight`<br>`glError`<br>`vaosCreated` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String panelId()` | – | – | – | – |
| `long frameIndex()` | – | – | – | – |
| `int framebufferWidth()` | – | – | – | – |
| `int framebufferHeight()` | – | – | – | – |
| `int glError()` | – | – | – | – |
| `int vaosCreated()` | – | – | – | – |

## `MultiMonitorWindowManager.PanelFrame`

```text
static interface MultiMonitorWindowManager.PanelFrame
```

Zugriff eines `PanelPainter` auf den aktuellen Fensterkontext.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void draw(String vertexBufferKey, String textureKey, int vertexCount)` | Zeichnet einen geteilten Vertex-Puffer über das kontextlokale VAO mit einer geteilten Textur. | `vertexBufferKey`: Schlüssel eines `SharedKind#VERTEX_BUFFER`<br>`textureKey`: Schlüssel einer `SharedKind#TEXTURE` oder `SharedKind#FONT_ATLAS`<br>`vertexCount`: Vertexanzahl | – | – |
| `int framebufferWidth()` | Liefert die Framebuffer-Breite. | – | Breite in Pixeln | – |
| `int framebufferHeight()` | Liefert die Framebuffer-Höhe. | – | Höhe in Pixeln | – |

## `MultiMonitorWindowManager.PanelPainter`

```text
static interface MultiMonitorWindowManager.PanelPainter
```

Zeichenbefehl eines Panels: welche geteilten Ressourcen mit wie vielen Vertices gezeichnet werden.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void paint(MultiMonitorWindowManager.PanelFrame frame)` | Zeichnet den Panelinhalt. | `frame`: Frame-Kontext | – | – |

## `MultiMonitorWindowManager.PanelWindow`

```text
static final record MultiMonitorWindowManager.PanelWindow
```

Zustand eines abgedockten Panel-Fensters.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `panelId` | `String` | Panel |
| `window` | `long` | natives Handle |
| `monitorIndex` | `int` | Zielmonitor |
| `x` | `int` | linke Kante |
| `y` | `int` | obere Kante |
| `width` | `int` | Breite in Bildschirmkoordinaten |
| `height` | `int` | Höhe in Bildschirmkoordinaten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PanelWindow(String panelId, long window, int monitorIndex, int x, int y, int width, int height)` | – | `panelId`<br>`window`<br>`monitorIndex`<br>`x`<br>`y`<br>`width`<br>`height` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String panelId()` | – | – | – | – |
| `long window()` | – | – | – | – |
| `int monitorIndex()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |

## `MultiMonitorWindowManager.SharedKind`

```text
static final enum MultiMonitorWindowManager.SharedKind
```

Art einer geteilten Ressource.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TEXTURE` | Textur (z. B. Panel-Inhalt, Icon-Atlas). |
| `VERTEX_BUFFER` | Vertex-Puffer. |
| `FONT_ATLAS` | Font-Atlas-Textur. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MultiMonitorWindowManager.SharedKind[] values()` | – | – | – | – |
| `static MultiMonitorWindowManager.SharedKind valueOf(String name)` | – | `name` | – | – |

## `MultiSelectChipField`

```text
class MultiSelectChipField extends UiNode
```

Suchbare Mehrfachauswahl mit löschbaren Tag-Chips (`#1890`); Chips und Eingabe umbrechen im Rahmen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MultiSelectChipField(List<String> options)` | Erzeugt das Feld. | `options`: wählbare Tags | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<String> getSelected()` | Gewählte Tags in Auswahlreihenfolge. | – | Kopie | – |
| `String getQuery()` | Aktueller Filtertext. | – | Eingabe | – |
| `List<String> suggestions()` | Gefilterte, noch nicht gewählte Tags. | – | Vorschläge | – |
| `void select(String option)` | Wählt ein Tag. | `option`: Tag aus den Optionen | – | – |
| `List<Rect2f> chipAndInputBounds()` | Lage der Chips, danach das Eingaberechteck. | – | Rechtecke in Bildkoordinaten | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |

## `MusicMoodCaptionBadge`

```text
final class MusicMoodCaptionBadge extends UiNode
```

Untertitel-Plakette für Musik- und Stimmungswechsel mit gezeichnetem Noten-Icon am oberen oder unteren Rand (`#1908`). Wiederholte Meldungen desselben Tracks innerhalb von `{@value #DEBOUNCE_SECONDS}` s entfallen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEBOUNCE_SECONDS` | `double` | `3.0` | Entprell-Fenster in Sekunden. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MusicMoodCaptionBadge()` | Erzeugt eine leere Plakette. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setEdge(MusicMoodCaptionBadge.Edge value)` | Wählt den Rand. | `value`: Rand | – | – |
| `boolean report(String trackId, String mood)` | Meldet einen Musikwechsel. | `trackId`: Track<br>`mood`: Beschreibung, z. B. „Bedrohliche Streicher setzen ein“ | `false`, wenn entprellt | – |
| `String caption()` | Angezeigter Text. | – | Text oder leer nach Ablauf | – |
| `int acceptedCount()` | Anzahl angenommener Meldungen. | – | Anzahl | – |
| `Rect2f badgeBounds()` | Rechteck der Plakette. | – | am gewählten Rand zentriert | – |
| `void update(double dt)` | – | `dt` | – | – |

## `MusicMoodCaptionBadge.Edge`

```text
static final enum MusicMoodCaptionBadge.Edge
```

Bildschirmrand.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TOP` | Oben. |
| `BOTTOM` | Unten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MusicMoodCaptionBadge.Edge[] values()` | – | – | – | – |
| `static MusicMoodCaptionBadge.Edge valueOf(String name)` | – | `name` | – | – |

## `MusicRoomScreen`

```text
class MusicRoomScreen extends Screen
```

Built-in Dark-Slate Music Room screen (`Z = 400`, modal) listing unlocked music tracks from `de.swfdtf.state.PersistentAccess#getUnlockedTracks()`, controlling playback via `AudioEngine`, and rendering real-time 16-band frequency `VBar` visualizers from `AudioEngine#getMusicSpectrumBands(int)`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"music_room"` | Canonical screen registry name. |
| `SPECTRUM_BAND_COUNT` | `int` | `16` | Number of logarithmic frequency bands rendered in the visualizer. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MusicRoomScreen(ScriptSession session, ScreenManager screenManager)` | Creates a `MusicRoomScreen` bound to `session` and `screenManager`. | `session`: active script session<br>`screenManager`: UI screen manager | – |
| `MusicRoomScreen(ScriptSession session, ScreenManager screenManager, AudioEngine audioEngine)` | Creates a `MusicRoomScreen` with an explicit `AudioEngine`. | `session`: active script session<br>`screenManager`: UI screen manager<br>`audioEngine`: explicit audio engine (nullable) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void registerTrackTitle(String trackId, String displayName)` | Registers a friendly display title for a track asset ID. | `trackId`: track identifier matching `de.swfdtf.state.PersistentAccess#unlockTrack(String)`<br>`displayName`: human-readable track title | – | – |
| `void onShow()` | – | – | – | – |
| `void update(double dt)` | – | `dt` | – | – |
| `void refreshTracks()` | Rebuilds the track list from `de.swfdtf.state.PersistentState#getUnlockedTracks()`. | – | – | – |
| `void playTrack(String trackId)` | Plays the given unlocked track on `AudioEngine#CHANNEL_MUSIC`. | `trackId`: track path or identifier | – | – |
| `void stopPlayback()` | Stops active music playback. | – | – | – |
| `void setAudioEngine(AudioEngine audioEngine)` | Sets the audioEngine value. | `audioEngine`: the audioEngine argument | – | – |
| `float[] getSpectrumBands()` | Returns the spectrumBands value. | – | the resulting value | – |
| `String getCurrentTrackId()` | Returns the currentTrackId value. | – | the resulting value | – |
| `TextWidget getNowPlayingLabel()` | Returns the nowPlayingLabel value. | – | the resulting value | – |
| `TextButton getStopButton()` | Returns the stopButton value. | – | the resulting value | – |
| `List<TextButton> getTrackButtons()` | Returns the trackButtons value. | – | the resulting value | – |
| `List<VBar> getSpectrumBars()` | Returns unmodifiable list of the 16 spectrum `VBar` visualizer widgets. | – | unmodifiable list of the 16 spectrum `VBar` visualizer widgets | – |

## `NativeAccessibilityBackends`

```text
final class NativeAccessibilityBackends
```

Plattform-Backends der Accessibility-Brücke (`#1827`) für macOS (NSAccessibility), Windows (UI Automation) und Linux (AT-SPI2). Jedes Backend übersetzt den plattformneutralen Baum in das Vokabular seiner Plattform (Rollen, Attribut- namen, Ereignis-IDs, Live-Region-Prioritäten), hält einen gespiegelten Plattform-Baum (Knoten → Attribute) und reicht jedes Ereignis an einen `NativeSink` weiter. Der eigentliche native Aufruf (JNI bzw. FFM auf `NSAccessibilityPostNotification`, `UiaRaiseAutomationEvent`, D-Bus `org.a11y.atspi.Event`) ist bewusst nicht Teil dieses Moduls: Java 21 ohne Preview bietet kein stabiles FFM, und das Projekt nimmt keine nativen Abhängigkeiten auf. Der Standard-Sink ist headless und zeichnet die Ereignisse auf.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NativeAccessibilityBackends.MappedBackend forCurrentOs(NativeAccessibilityBackends.NativeSink sink)` | Wählt das Backend für das laufende Betriebssystem (`os.name`). | `sink`: nativer Sink | Backend für macOS, Windows oder (sonst) Linux | – |

## `NativeAccessibilityBackends.LinuxAtSpiBackend`

```text
static final class NativeAccessibilityBackends.LinuxAtSpiBackend extends NativeAccessibilityBackends.MappedBackend
```

Linux AT-SPI2 (Orca).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LinuxAtSpiBackend(NativeAccessibilityBackends.NativeSink sink)` | Erzeugt das Backend. | `sink`: nativer Sink | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String politenessAttribute()` | – | – | – | – |
| `String politenessValue(PlatformAccessibilityBridge.Politeness politeness)` | – | `politeness` | – | – |

## `NativeAccessibilityBackends.MacOsBackend`

```text
static final class NativeAccessibilityBackends.MacOsBackend extends NativeAccessibilityBackends.MappedBackend
```

macOS NSAccessibility (VoiceOver).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MacOsBackend(NativeAccessibilityBackends.NativeSink sink)` | Erzeugt das Backend. | `sink`: nativer Sink | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String politenessAttribute()` | – | – | – | – |
| `String politenessValue(PlatformAccessibilityBridge.Politeness politeness)` | – | `politeness` | – | – |

## `NativeAccessibilityBackends.MappedBackend`

```text
abstract static class NativeAccessibilityBackends.MappedBackend implements AccessibilityBackend
```

Gemeinsame Basis: Rollen-/Attribut-Abbildung und gespiegelter Plattform-Baum.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String platform()` | – | – | – | – |
| `String platformRole(AccessibilityRole role)` | Liefert den Rollennamen der Plattform. | `role`: neutrale Rolle | Plattformrolle | – |
| `String attribute(int nodeId, String attribute)` | Liefert ein Attribut des gespiegelten Plattform-Baums. | `nodeId`: Knoten<br>`attribute`: Attributname im Plattform-Vokabular | Wert oder `null` | – |
| `int nodeCount()` | Liefert die Anzahl der Knoten im gespiegelten Plattform-Baum. | – | Knotenanzahl | – |
| `String roleAttribute()` | Liefert den Attributnamen der Rolle. | – | z. B. `"AXRole"` | – |
| `String valueAttribute()` | Liefert den Attributnamen des Werts. | – | z. B. `"AXValue"` | – |
| `String nameAttribute()` | Liefert den Attributnamen des Namens. | – | z. B. `"AXTitle"` | – |
| `String focusEvent()` | Liefert den Ereignisnamen für Fokuswechsel. | – | Ereignis | – |
| `String valueChangedEvent()` | Liefert den Ereignisnamen für Wertänderungen. | – | Ereignis | – |
| `String liveRegionEvent()` | Liefert den Ereignisnamen für Live-Region-Änderungen. | – | Ereignis | – |
| `String announcementEvent()` | Liefert den Ereignisnamen für explizite Ansagen. | – | Ereignis | – |
| `abstract String politenessValue(PlatformAccessibilityBridge.Politeness politeness)` | Liefert den Plattformwert der Live-Region-Priorität. | `politeness`: Höflichkeit | Plattformwert | – |
| `abstract String politenessAttribute()` | Liefert den Attributnamen der Live-Region-Priorität. | – | Attributname | – |
| `void nodeCreated(AccessibilityNode node)` | – | `node` | – | – |
| `void nodeUpdated(AccessibilityNode before, AccessibilityNode after)` | – | `before`<br>`after` | – | – |
| `void nodeRemoved(int id)` | – | `id` | – | – |
| `void focusChanged(AccessibilityNode node)` | – | `node` | – | – |
| `void announce(int sourceId, String text, PlatformAccessibilityBridge.Politeness politeness)` | – | `sourceId`<br>`text`<br>`politeness` | – | – |

## `NativeAccessibilityBackends.NativeSink`

```text
static interface NativeAccessibilityBackends.NativeSink
```

Austauschpunkt für die native Anbindung.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void post(NativeAccessibilityBackends.PlatformEvent event)` | Übergibt ein Ereignis an die native Plattform-API. | `event`: Ereignis | – | – |

## `NativeAccessibilityBackends.PlatformEvent`

```text
static final record NativeAccessibilityBackends.PlatformEvent
```

Ein an die Plattform gemeldetes Ereignis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `platform` | `String` | Plattform |
| `event` | `String` | plattformspezifischer Ereignisname bzw. -ID |
| `nodeId` | `int` | Knoten-ID (`-1` für Ansagen ohne Quelle) |
| `attributes` | `Map<String, String>` | Ereignis- bzw. Knotenattribute im Plattform-Vokabular |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlatformEvent(String platform, String event, int nodeId, Map<String, String> attributes)` | Kopiert die Attribute defensiv. | `platform`<br>`event`<br>`nodeId`<br>`attributes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String platform()` | – | – | – | – |
| `String event()` | – | – | – | – |
| `int nodeId()` | – | – | – | – |
| `Map<String, String> attributes()` | – | – | – | – |

## `NativeAccessibilityBackends.RecordingSink`

```text
static final class NativeAccessibilityBackends.RecordingSink implements NativeAccessibilityBackends.NativeSink
```

Headless-Sink, der alle Ereignisse aufzeichnet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RecordingSink()` | Erzeugt einen leeren Recorder. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void post(NativeAccessibilityBackends.PlatformEvent event)` | – | `event` | – | – |
| `List<NativeAccessibilityBackends.PlatformEvent> events()` | Liefert alle aufgezeichneten Ereignisse. | – | Kopie der Ereignisliste | – |
| `List<NativeAccessibilityBackends.PlatformEvent> events(String event)` | Liefert die Ereignisse eines Typs. | `event`: Ereignisname | passende Ereignisse | – |
| `void clear()` | Verwirft alle Ereignisse. | – | – | – |

## `NativeAccessibilityBackends.WindowsUiaBackend`

```text
static final class NativeAccessibilityBackends.WindowsUiaBackend extends NativeAccessibilityBackends.MappedBackend
```

Windows UI Automation (NVDA, Narrator). Rollen sind UIA-`ControlType`-IDs.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WindowsUiaBackend(NativeAccessibilityBackends.NativeSink sink)` | Erzeugt das Backend. | `sink`: nativer Sink | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String politenessAttribute()` | – | – | – | – |
| `String politenessValue(PlatformAccessibilityBridge.Politeness politeness)` | – | `politeness` | – | – |

## `NativeWindowBackend`

```text
interface NativeWindowBackend
```

SPI für native Fenster mit gemeinsam genutzter OpenGL-Share-Group (`#1223`). Fenster, die mit `shareWith` erzeugt werden, teilen sich Textur-, Puffer- (VBO/IBO) und damit Font-Atlas-Objekte mit dem Hauptkontext; Container-Objekte wie Vertex-Array-Objekte (VAOs) sind dagegen je Kontext isoliert und müssen pro Fenster neu angelegt werden. Implementierungen: `GlfwNativeWindowBackend` (GLFW/OpenGL 3.3 Core) und `SimulatedGlWindowBackend` (headless Referenz mit GL-Fehlersemantik).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `GL_NO_ERROR` | `int` | `0` | OpenGL-Fehlercode „kein Fehler“. |
| `GL_INVALID_VALUE` | `int` | `1281` | OpenGL-Fehlercode für ungültige Werte. |
| `GL_INVALID_OPERATION` | `int` | `1282` | OpenGL-Fehlercode für ungültige Operationen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<NativeWindowBackend.MonitorDescriptor> monitors()` | Liefert die angeschlossenen Monitore. | – | Monitore (primärer zuerst) | – |
| `long createWindow(String title, int x, int y, int width, int height, long shareWith)` | Erzeugt ein sichtbares Fenster mit eigenem GL-Kontext in der Share-Group von `shareWith`. | `title`: Fenstertitel<br>`x`: linke Kante in Bildschirmkoordinaten<br>`y`: obere Kante in Bildschirmkoordinaten<br>`width`: Breite in Bildschirmkoordinaten<br>`height`: Höhe in Bildschirmkoordinaten<br>`shareWith`: Fenster, dessen Kontext geteilt wird (`0` = keine Share-Group) | Fenster-Handle (`!= 0`) | – |
| `void destroyWindow(long window)` | Zerstört ein Fenster samt Kontext (kontextlokale Objekte wie VAOs verfallen). | `window`: Handle | – | – |
| `void setWindowPosition(long window, int x, int y)` | Verschiebt ein Fenster (ggf. auf einen anderen Monitor mit anderem DPI-Faktor). | `window`: Handle<br>`x`: linke Kante<br>`y`: obere Kante | – | – |
| `int[] framebufferSize(long window)` | Liefert die Framebuffer-Größe in Pixeln (Bildschirmkoordinaten × DPI-Faktor). | `window`: Handle | `{breite, höhe}` | – |
| `void makeContextCurrent(long window)` | Macht den Kontext eines Fensters aktuell. | `window`: Handle | – | – |
| `void swapBuffers(long window)` | Präsentiert den Backbuffer. | `window`: Handle | – | – |
| `int createTexture(int width, int height)` | Erzeugt eine Textur in der Share-Group des aktuellen Kontexts. | `width`: Breite<br>`height`: Höhe | Texturname | – |
| `int createBuffer(float[] data)` | Erzeugt einen Vertex-Puffer in der Share-Group des aktuellen Kontexts. | `data`: Vertexdaten | Puffername | – |
| `int createVertexArray(int buffer)` | Erzeugt ein kontextlokales VAO, das `buffer` als Attribut 0 (vec2) bindet. | `buffer`: geteilter Vertex-Puffer | VAO-Name im aktuellen Kontext | – |
| `void viewport(int x, int y, int width, int height)` | Setzt den Viewport. | `x`: X<br>`y`: Y<br>`width`: Breite<br>`height`: Höhe | – | – |
| `void drawTextured(int vertexArray, int texture, int vertexCount)` | Zeichnet Dreiecke aus einem VAO mit gebundener Textur. | `vertexArray`: VAO im aktuellen Kontext<br>`texture`: geteilte Textur<br>`vertexCount`: Vertexanzahl | – | – |
| `int getError()` | Liest und löscht den ältesten GL-Fehler des aktuellen Kontexts. | – | Fehlercode oder `GL_NO_ERROR` | – |
| `void setMonitorListener(Runnable listener)` | Meldet Änderungen der Monitorkonfiguration (Anschließen, Abstecken) (`#1252`). | `listener`: Rückruf auf dem Hauptthread | – | – |
| `void setWindowSize(long window, int width, int height)` | Ändert die Fenstergröße. | `window`: Handle<br>`width`: Breite in Bildschirmkoordinaten<br>`height`: Höhe in Bildschirmkoordinaten | – | – |
| `boolean closeRequested(long window)` | Hat der Nutzer das Schließen dieses Fensters verlangt? | `window`: Handle | `true`, wenn das Fenster geschlossen werden soll | – |

## `NativeWindowBackend.MonitorDescriptor`

```text
static final record NativeWindowBackend.MonitorDescriptor
```

Beschreibung eines angeschlossenen Monitors im virtuellen Desktop.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `index` | `int` | 0-basierter Index |
| `name` | `String` | Anzeigename |
| `x` | `int` | linke Kante im virtuellen Desktop (Bildschirmkoordinaten) |
| `y` | `int` | obere Kante im virtuellen Desktop |
| `width` | `int` | Arbeitsbereichsbreite in Bildschirmkoordinaten |
| `height` | `int` | Arbeitsbereichshöhe in Bildschirmkoordinaten |
| `contentScaleX` | `float` | DPI-Faktor X (z. B. 2,0 auf Retina) |
| `contentScaleY` | `float` | DPI-Faktor Y |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MonitorDescriptor(int index, String name, int x, int y, int width, int height, float contentScaleX, float contentScaleY)` | – | `index`<br>`name`<br>`x`<br>`y`<br>`width`<br>`height`<br>`contentScaleX`<br>`contentScaleY` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int index()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `float contentScaleX()` | – | – | – | – |
| `float contentScaleY()` | – | – | – | – |

## `NestedInspectTooltip`

```text
class NestedInspectTooltip extends Screen
```

Verschachtelte Codex-Tooltips (`#1893`): Text mit `{a=Begriff}...{/a}`-Verweisen; ein Klick stapelt eine weitere Karte (höchstens vier). Karten bleiben offen, solange der Zeiger in der Kette ist oder `Alt` gehalten wird; `Escape` und das Verlassen der Kette schließen von oben nach unten.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"nested_tooltip"` | Screen-Name. |
| `MAX_DEPTH` | `int` | `4` | Größte Stapeltiefe. |
| `WIDTH` | `float` | `360.0` | Kartenbreite. |
| `HEIGHT` | `float` | `120.0` | Kartenhöhe. |
| `LEAVE_SECONDS` | `double` | `0.25` | Gnadenfrist je Karte nach dem Verlassen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NestedInspectTooltip(Map<String, String> glossary)` | Erzeugt das Overlay. | `glossary`: Begriff zu Markup-Text | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void attach(InputManager input)` | Liest `Alt` aus der Eingabe. | `input`: Eingabe | – | – |
| `void setAltSupplier(BooleanSupplier supplier)` | Quelle des Halte-Zustands. | `supplier`: `true`, solange `Alt` gedrückt ist | – | – |
| `void open(String term, Rect2f source)` | Öffnet die erste Karte zu einem Begriff. | `term`: Begriff<br>`source`: Rechteck des Auslösers | – | – |
| `void closeTop()` | Schließt die oberste Karte. | – | – | – |
| `List<String> terms()` | Offene Begriffe von unten nach oben. | – | Begriffe | – |
| `TextWidget textOf(int level)` | Textknoten einer Karte. | `level`: Ebene ab 0 | Text | – |
| `Rect2f cardBounds(int level)` | Lage einer Karte. | `level`: Ebene ab 0 | Rechteck | – |
| `void layout(float logicalWidth, float logicalHeight)` | – | `logicalWidth`<br>`logicalHeight` | – | – |
| `void update(double dt)` | – | `dt` | – | – |

## `NewsFeedPanel`

```text
final class NewsFeedPanel
```

Anzeige der Ankündigungen aus dem signierten Feed (`#5851`). Je Eintrag ein Textelement mit der ID `ITEM_ID`; ohne Einträge (etwa bei ungültiger Signatur) bleibt die Liste leer.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ITEM_ID` | `String` | `"news-item"` | ID der Textelemente für Ankündigungen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VBox panel(List<NewsItem> items)` | Baut die Liste der Ankündigungen. | `items`: bereinigte Einträge aus dem Feed | Container mit einem Textelement je Eintrag | – |

## `NineSliceEdgeEditorWidget`

```text
final class NineSliceEdgeEditorWidget extends UiNode
```

NineSlice-Rand-Editor mit ziehbaren Schnittlinien und Vorschau in zwei Zielgrößen (`#1899`). Gezogene Ränder werden als `config`-Eintrag `nineslice.<slot> = "left top right bottom"` geschrieben; die Vorschau unterschreitet nie die Summe der Ränder, Ecken behalten so ihre Texturgröße.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NineSliceEdgeEditorWidget(String slot, int textureId, int textureWidth, int textureHeight, Consumer<String> writer)` | Erzeugt den Editor. | `slot`: Skin-Name (`[A-Za-z0-9_]+`)<br>`textureId`: GL-Textur<br>`textureWidth`: Breite in Pixeln<br>`textureHeight`: Höhe in Pixeln<br>`writer`: erhält nach jedem Ziehen den `.vjava`-Text | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int inset(NineSliceEdgeEditorWidget.Edge edge)` | Rand in Texturpixeln. | `edge`: Linie | Rand | – |
| `void setInset(NineSliceEdgeEditorWidget.Edge edge, int value)` | Setzt einen Rand, geklemmt auf die Texturgröße abzüglich des Gegenrands. | `edge`: Linie<br>`value`: Pixel | – | – |
| `void setPreviewSizes(Vec2f first, Vec2f second)` | Setzt die beiden Vorschaugrößen. | `first`: erste Größe<br>`second`: zweite Größe | – | – |
| `String toScript()` | Skin-Werte als `.vjava`-Text. | – | `config`-Block | – |
| `static Optional<NineSliceDrawable> fromConfig(Map<String, String> config, String slot, int textureId, int textureWidth, int textureHeight)` | Liest Skin-Werte aus der Projekt-Konfiguration. | `config`: Konfiguration<br>`slot`: Skin-Name<br>`textureId`: GL-Textur<br>`textureWidth`: Breite<br>`textureHeight`: Höhe | Drawable oder leer ohne Eintrag | – |
| `List<NineSliceDrawable.SliceQuad> preview(int index)` | Neun Teilflächen einer Vorschau. | `index`: `0` oder `1` | Teilflächen | – |
| `Rect2f previewBounds(int index)` | Rechteck einer Vorschau. | `index`: `0` oder `1` | Rechteck | – |
| `float linePosition(NineSliceEdgeEditorWidget.Edge edge)` | Bildschirmposition einer Linie (`x` für links/rechts, `y` für oben/unten). | `edge`: Linie | Koordinate | – |

## `NineSliceEdgeEditorWidget.Edge`

```text
static final enum NineSliceEdgeEditorWidget.Edge
```

Schnittlinie.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT` | Links. |
| `TOP` | Oben. |
| `RIGHT` | Rechts. |
| `BOTTOM` | Unten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NineSliceEdgeEditorWidget.Edge[] values()` | – | – | – | – |
| `static NineSliceEdgeEditorWidget.Edge valueOf(String name)` | – | `name` | – | – |

## `NotificationToastOverlay`

```text
class NotificationToastOverlay extends Screen
```

Non-modal notification toast overlay (`Z = 500`) polling `AchievementManager#pollToast()` for animated achievement banners and displaying a live Skip / Auto status pill.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"notification_toast"` | Canonical screen registry name. |
| `DEFAULT_TOAST_DURATION` | `double` | `4.0` | Total display duration for a single toast banner in seconds. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NotificationToastOverlay(ScriptSession session, ScreenManager screenManager)` | Creates a `NotificationToastOverlay` bound to `session` and `screenManager`. | `session`: active script session<br>`screenManager`: UI screen manager (nullable) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void update(double dt)` | – | `dt` | – | – |
| `void setLiveRegions(AriaLiveRegionManager manager)` | Sagt Toasts als `polite` über die Warteschlange an (`#1904`). | `manager`: Warteschlange oder `null` | – | – |
| `void pushToast(String title, String subtitle)` | Pushes a custom toast notification banner onto the display queue. | `title`: banner headline<br>`subtitle`: banner detail text | – | – |
| `void setSkipPillActive(boolean active)` | Sets the skipPillActive value. | `active`: the active argument | – | – |
| `void setAutoPillActive(boolean active)` | Sets the autoPillActive value. | `active`: the active argument | – | – |
| `boolean isToastVisible()` | Returns whether toastVisible is active. | – | the resulting value | – |
| `NotificationToastOverlay.ToastPayload getActiveToast()` | Returns the activeToast value. | – | the resulting value | – |
| `int getPendingToastCount()` | Returns the pendingToastCount value. | – | the resulting value | – |
| `Frame getToastCard()` | Returns the toastCard value. | – | the resulting value | – |
| `Frame getStatusPill()` | Returns the statusPill value. | – | the resulting value | – |
| `TextWidget getStatusPillText()` | Returns the statusPillText value. | – | the resulting value | – |
| `void pushStackedToast(String title, String subtitle, float progressRatio, String iconBadge)` | Pushes a toast onto the non-overlapping vertical toast stack (`#0373`). | `title`: toast headline<br>`subtitle`: toast subtitle<br>`progressRatio`: progress indicator ratio `[0..1]`<br>`iconBadge`: optional icon tag | – | – |
| `List<NotificationToastOverlay.StackedToast> getVisibleStackedToasts()` | Returns immutable snapshot of active non-overlapping stacked toasts (`#0373`). | – | currently visible stacked toasts | – |

## `NotificationToastOverlay.StackedToast`

```text
static final record NotificationToastOverlay.StackedToast
```

Stacked multi-toast entry with icon badge, progress bar ratio, and computed vertical Y slot (`#0373`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `title` | `String` | headline text |
| `subtitle` | `String` | body description |
| `progressRatio` | `float` | normalized progress in `[0, 1]` |
| `iconBadge` | `String` | optional icon tag |
| `slotY` | `float` | non-overlapping logical Y position |
| `ageSeconds` | `double` | elapsed display seconds |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StackedToast(String title, String subtitle, float progressRatio, String iconBadge, float slotY, double ageSeconds)` | – | `title`<br>`subtitle`<br>`progressRatio`<br>`iconBadge`<br>`slotY`<br>`ageSeconds` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String title()` | – | – | – | – |
| `String subtitle()` | – | – | – | – |
| `float progressRatio()` | – | – | – | – |
| `String iconBadge()` | – | – | – | – |
| `float slotY()` | – | – | – | – |
| `double ageSeconds()` | – | – | – | – |

## `NotificationToastOverlay.ToastPayload`

```text
static final record NotificationToastOverlay.ToastPayload
```

Queued toast notification payload.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `title` | `String` | headline text |
| `subtitle` | `String` | body description |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ToastPayload(String title, String subtitle)` | – | `title`<br>`subtitle` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String title()` | – | – | – | – |
| `String subtitle()` | – | – | – | – |

## `NvlDialogueScreen`

```text
class NvlDialogueScreen extends Screen
```

Full-screen NVL (Novel) cumulative dialogue presentation screen (`Z = 200`). Covers the stage with a translucent dark overlay (`ThemePalette#PANEL_GLASS`) and accumulates multi-paragraph speaker and narration entries from `ScriptRuntime#getNvlLines()` inside a scrollable `Viewport` until an `nvl clear` statement empties the buffer.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"nvl_dialogue"` | Canonical screen registry name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NvlDialogueScreen(ScriptSession session)` | Creates an `NvlDialogueScreen` bound to `session`. | `session`: active script session | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onShow()` | – | – | – | – |
| `void update(double dt)` | – | `dt` | – | – |
| `void handlePrimaryAdvance()` | Finishes the newest paragraph's typewriter reveal, or advances the script if complete. | – | – | – |
| `void syncFromRuntime(boolean force)` | Synchronizes accumulated paragraphs with `ScriptRuntime#getNvlLines()`. | `force`: `true` to rebuild paragraph widgets unconditionally | – | – |
| `List<String> getEntries()` | Returns immutable snapshot of currently displayed NVL paragraph strings. | – | immutable snapshot of currently displayed NVL paragraph strings | – |
| `int getEntryCount()` | Returns number of accumulated NVL paragraphs currently shown. | – | number of accumulated NVL paragraphs currently shown | – |
| `boolean isLatestTypewriterFinished()` | Returns `true` if the latest NVL paragraph has finished typing. | – | `true` if the latest NVL paragraph has finished typing | – |
| `Viewport getViewport()` | Returns the viewport value. | – | the resulting value | – |
| `VBox getParagraphContainer()` | Returns the paragraphContainer value. | – | the resulting value | – |
| `List<TextWidget> getParagraphWidgets()` | Returns the paragraphWidgets value. | – | the resulting value | – |

## `OklchColor`

```text
final record OklchColor
```

Farbe im OKLCH-Raum mit sRGB-Umrechnung (`#1330`). Werte außerhalb von sRGB werden durch Verringern der Buntheit eingepasst, Helligkeit und Farbton bleiben erhalten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `lightness` | `double` | Helligkeit `[0, 1]` |
| `chroma` | `double` | Buntheit `>= 0` |
| `hue` | `double` | Farbton in Grad |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OklchColor(double lightness, double chroma, double hue)` | Normalisiert die Werte. | `lightness`<br>`chroma`<br>`hue` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static OklchColor fromHex(String hex)` | Liest `#rrggbb`. | `hex`: Hex-Farbe | OKLCH-Farbe | – |
| `static OklchColor fromHsb(double hueDegrees, double saturation, double brightness)` | Wandelt HSB in OKLCH. | `hueDegrees`: Farbton<br>`saturation`: Sättigung `[0, 1]`<br>`brightness`: Helligkeit `[0, 1]` | Farbe | – |
| `String toHex()` | Liefert die nächstliegende darstellbare sRGB-Farbe. | – | `#rrggbb` | – |
| `double distance(OklchColor other)` | Wahrnehmungsabstand (OKLab). | `other`: andere Farbe | Abstand | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double lightness()` | – | – | – | – |
| `double chroma()` | – | – | – | – |
| `double hue()` | – | – | – | – |

## `OneHandedAccessibilityMode`

```text
final class OneHandedAccessibilityMode
```

Einhand-Bedienung (`#1907`): `Shift`, `Ctrl` und `Alt` rasten beim Drücken ein und gelten für genau die nächste Taste (erneutes Drücken löst). Die Modifier- und Schnellaktions-Leiste liegt wahlweise links oder rechts.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BAR_SCREEN_NAME` | `String` | `"__one_handed_bar__"` | Registername der Leiste. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OneHandedAccessibilityMode()` | Erzeugt den aktiven Modus. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isEnabled()` | Aktivzustand. | – | `true`, wenn aktiv | – |
| `void setEnabled(boolean value)` | Schaltet den Modus; Abschalten löst alle Modifier. | `value`: aktiv | – | – |
| `void setSide(OneHandedAccessibilityMode.Side value)` | Wählt die Seite der Leiste. | `value`: Seite | – | – |
| `int latchedMods()` | Eingerastete Modifier. | – | GLFW-Maske | – |
| `boolean latch(int key)` | Rastet eine Modifier-Taste ein oder löst sie. | `key`: GLFW-Taste | `true`, wenn es eine Modifier-Taste war | – |
| `int consume(int mods)` | Verbraucht die eingerasteten Modifier. | `mods`: tatsächlich gehaltene Modifier | vereinigte Maske | – |
| `Screen createBar(Map<String, Runnable> actions, float logicalWidth)` | Erzeugt die Leiste aus Modifier-Tasten und Schnellaktionen. | `actions`: Schnellaktionen in Anzeigereihenfolge<br>`logicalWidth`: Canvas-Breite | nicht-modaler Screen | – |
| `Rect2f barArea(float logicalWidth, float logicalHeight)` | Fläche, die die Leiste belegt. | `logicalWidth`: Canvas-Breite<br>`logicalHeight`: Canvas-Höhe | Streifen an der gewählten Seite | – |

## `OneHandedAccessibilityMode.Side`

```text
static final enum OneHandedAccessibilityMode.Side
```

Bildschirmseite.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT` | Links. |
| `RIGHT` | Rechts. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static OneHandedAccessibilityMode.Side[] values()` | – | – | – | – |
| `static OneHandedAccessibilityMode.Side valueOf(String name)` | – | `name` | – | – |

## `OnionSkin`

```text
final class OnionSkin
```

Onion-Skinning beim Scrubben (`#1270`): Geisterposen der Keyframes vor und nach der Abspielposition. Die Geister entstehen in einer eigenen Ebene; der Spiel-Framebuffer wird nie beschrieben.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OnionSkin()` | Erzeugt ein deaktiviertes Onion-Skinning mit ±2 Keys. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setEnabled(boolean on)` | Schaltet Onion-Skinning ein oder aus. | `on`: neuer Zustand | – | – |
| `boolean isEnabled()` | Prüft, ob Onion-Skinning aktiv ist. | – | Zustand | – |
| `void setRange(int keysBefore, int keysAfter, int keyStride)` | Setzt Anzahl und Schrittweite der Geister. | `keysBefore`: Geister davor<br>`keysAfter`: Geister danach<br>`keyStride`: jeder wievielte Key (mindestens 1) | – | – |
| `void setTint(String previousHex, String nextHex, float alpha)` | Setzt die Farbtönung. | `previousHex`: Farbe der Vorgänger<br>`nextHex`: Farbe der Nachfolger<br>`alpha`: Deckkraft des nächstliegenden Geists in `[0, 1]` | – | – |
| `List<OnionSkin.Ghost> ghosts(SceneTimeline timeline, String target, double now)` | Berechnet die Geisterposen eines Ziels. | `timeline`: Zeitleiste<br>`target`: Zielobjekt<br>`now`: Abspielposition in Sekunden | Geister, fernste Vorgänger zuerst; leer, falls deaktiviert | – |
| `static OnionSkin.Silhouette box(float width, float height)` | Liefert eine rechteckige Silhouette der angegebenen Größe an der Pose. | `width`: Breite in logischen Pixeln<br>`height`: Höhe in logischen Pixeln | Zeichner | – |
| `void renderLayer(RenderPipeline2D pipeline, Framebuffer layer, List<OnionSkin.Ghost> ghosts, OnionSkin.Silhouette silhouette)` | Zeichnet die Geister in eine eigene, zuvor geleerte Ebene und stellt die vorige Bindung wieder her. | `pipeline`: initialisierte Pipeline, deren Frame abgeschlossen ist<br>`layer`: Geister-Ebene, niemals der Spiel-Framebuffer<br>`ghosts`: Posen<br>`silhouette`: Zeichner | – | – |
| `void composite(RenderPipeline2D pipeline, Framebuffer layer)` | Blendet die Geister-Ebene über das fertige Bild im Fenster-Framebuffer von Window B. | `pipeline`: Pipeline nach `endFrame()`<br>`layer`: gefüllte Geister-Ebene | – | – |

## `OnionSkin.Ghost`

```text
static final record OnionSkin.Ghost
```

Geisterpose.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `time` | `double` | Keyframe-Zeit in Sekunden |
| `offset` | `int` | Abstand in Schritten, negativ = vor der Abspielposition |
| `pose` | `Transform2D` | ausgewertete Pose |
| `rgba` | `float[]` | Tönung mit Deckkraft |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Ghost(double time, int offset, Transform2D pose, float[] rgba)` | – | `time`<br>`offset`<br>`pose`<br>`rgba` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double time()` | – | – | – | – |
| `int offset()` | – | – | – | – |
| `Transform2D pose()` | – | – | – | – |
| `float[] rgba()` | – | – | – | – |

## `OnionSkin.Silhouette`

```text
static interface OnionSkin.Silhouette
```

Zeichnet die Silhouette einer Geisterpose in die gebundene Ebene.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void paint(RenderPipeline2D pipeline, OnionSkin.Ghost ghost)` | Zeichnet eine Silhouette. | `pipeline`: initialisierte Pipeline<br>`ghost`: Pose und Tönung | – | – |

## `OnScreenVirtualKeyboard`

```text
final class OnScreenVirtualKeyboard extends UiNode
```

Bildschirmtastatur für Gamepad und Touch (`#1921`) in QWERTZ, QWERTY oder Kana. Touch/Maus: ein Tipp je Zeichen. Gamepad: Daisywheel: Stick wählt eines von acht Blütenblättern, eine der vier Aktionstasten das Zeichen; Shift, Seite und Löschen liegen auf eigenen Tasten. Doppelter Shift rastet ein, langes Löschen entfernt Wörter.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OnScreenVirtualKeyboard(TextInput target, OnScreenVirtualKeyboard.Layout layout)` | Erzeugt die Tastatur. | `target`: Eingabefeld<br>`layout`: Belegung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static OnScreenVirtualKeyboard.Layout layoutFor(String language)` | Übliche Belegung einer Sprache. | `language`: Sprachcode, z. B. `de` | Belegung | – |
| `void setLocalization(LocalizationManager manager)` | Übersetzt die Beschriftungen der Sondertasten. | `manager`: Lokalisierung | – | – |
| `void setInputMode(OnScreenVirtualKeyboard.InputMode value)` | Wählt die Eingabeart. | `value`: Art | – | – |
| `OnScreenVirtualKeyboard.Shift shift()` | Umschaltzustand. | – | Zustand | – |
| `int pageCount()` | Seitenzahl der Belegung. | – | Anzahl | – |
| `int page()` | Aktuelle Seite. | – | Index | – |
| `String wheelCharacters()` | Zeichen der aktuellen Seite in Blütenblatt-Reihenfolge. | – | Zeichen (höchstens 32) | – |
| `void pressShift()` | Umschalttaste: aus, einmalig, fest, aus. | – | – | – |
| `void nextPage()` | Nächste Seite (Zeichen, Kana). | – | – | – |
| `void previousPage()` | Vorige Seite. | – | – | – |
| `void type(char ch)` | Schreibt ein Zeichen mit dem aktuellen Umschaltzustand. | `ch`: Zeichen | – | – |
| `void backspace()` | Löscht ein Zeichen. | – | – | – |
| `void pressDelete()` | Löschtaste gedrückt: löscht sofort und wiederholt beim Halten. | – | – | – |
| `void releaseDelete()` | Löschtaste losgelassen. | – | – | – |
| `void stick(float x, float y)` | Rechter Stick (Daisywheel): wählt ein Blütenblatt; in der Totzone bleibt die Wahl. | `x`: Achse<br>`y`: Achse (positiv nach unten) | – | – |
| `boolean face(int index)` | Aktionstaste (0 = A, 1 = B, 2 = X, 3 = Y) schreibt das Zeichen des gewählten Blütenblatts. | `index`: 0 bis 3 | `true`, wenn ein Zeichen geschrieben wurde | – |
| `void move(int dx, int dy)` | Steuerkreuz im Raster. | `dx`: Spalten<br>`dy`: Zeilen | – | – |
| `void activate()` | Bestätigt die Rasterauswahl. | – | – | – |
| `Rect2f keyBounds(char ch)` | Fläche einer Zeichentaste der aktuellen Seite. | `ch`: Zeichen | Rechteck oder `null` | – |
| `void update(double dt)` | – | `dt` | – | – |

## `OnScreenVirtualKeyboard.InputMode`

```text
static final enum OnScreenVirtualKeyboard.InputMode
```

Eingabeart mit Controller.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GRID` | Tastenraster (Touch, Maus, Steuerkreuz). |
| `DAISYWHEEL` | Zwei-Stick-Daisywheel. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static OnScreenVirtualKeyboard.InputMode[] values()` | – | – | – | – |
| `static OnScreenVirtualKeyboard.InputMode valueOf(String name)` | – | `name` | – | – |

## `OnScreenVirtualKeyboard.Layout`

```text
static final enum OnScreenVirtualKeyboard.Layout
```

Belegung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `QWERTZ` | Deutsch. |
| `QWERTY` | Englisch. |
| `KANA` | Hiragana. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static OnScreenVirtualKeyboard.Layout[] values()` | – | – | – | – |
| `static OnScreenVirtualKeyboard.Layout valueOf(String name)` | – | `name` | – | – |

## `OnScreenVirtualKeyboard.Shift`

```text
static final enum OnScreenVirtualKeyboard.Shift
```

Umschaltzustand.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OFF` | Klein. |
| `ONCE` | Nur nächstes Zeichen groß. |
| `LOCK` | Feststellen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static OnScreenVirtualKeyboard.Shift[] values()` | – | – | – | – |
| `static OnScreenVirtualKeyboard.Shift valueOf(String name)` | – | `name` | – | – |

## `PhotosensitiveSafetyPass`

```text
final class PhotosensitiveSafetyPass
```

GPU-Luminanzlimiter (`#1882`): je Pixel werden Helligkeitswechsel (Sprung über 10 % seit dem letzten Extremwert) gezählt. Ab mehr als etwa 3 Blitzen pro Sekunde wird das Pixel durch sein gleitendes Mittel ersetzt. Einzelne Schnitte und langsame Überblendungen bleiben unverändert. Die Erkennung braucht rund vier Wechsel Vorlauf.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PhotosensitiveSafetyPass()` | Erzeugt den Pass; GL-Objekte entstehen beim ersten `apply`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void apply(int w, int h, double dt)` | Filtert den linken unteren Bereich des gebundenen Framebuffers in-place; als letzter Post-Process aufrufen. | `w`: Breite in Pixeln<br>`h`: Höhe in Pixeln<br>`dt`: Frame-Dauer in Sekunden | – | – |
| `void dispose()` | Gibt alle GL-Objekte frei und vergisst den Verlauf. | – | – | – |

## `PlatformAccessibilityBridge`

```text
final class PlatformAccessibilityBridge
```

Brücke zwischen dem `UiNode`-Baum und den Screenreadern des Betriebssystems (`#1827`). `sync()` baut pro Frame aus den sichtbaren Screens des `ScreenManager` einen semantischen Accessibility-Tree (Screens → `AccessibilityRole#WINDOW`, Widgets → Rollen, reine Layout-Container werden flachgeklopft), vergleicht ihn mit dem vorigen Stand und meldet nur die Differenzen (neu, geändert, entfernt), Fokuswechsel sowie Live-Region-Ansagen an ein `AccessibilityBackend`. Knoten-IDs sind je `UiNode` stabil. Aktionen von Hilfstechnologien (Drücken, Erhöhen, Verringern, Fokussieren) werden auf den `AccessibilityInputBus` aus Welle 8 abgebildet (Fallback ohne Bus: direkte Tastenereignisse), damit sie denselben Weg wie Schalter-, Blick- und Sprachsteuerung nehmen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlatformAccessibilityBridge(ScreenManager screenManager, AccessibilityBackend backend)` | Erzeugt die Brücke. | `screenManager`: Quelle des UI-Baums<br>`backend`: Plattform-Backend | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setInputBus(AccessibilityInputBus bus)` | Verbindet den Barrierefreiheits-Input-Bus für Plattform-Aktionen. | `bus`: Bus oder `null` | – | – |
| `void setLiveRegion(UiNode node, PlatformAccessibilityBridge.Politeness politeness)` | Markiert einen Knoten als Live-Region: Änderungen von Name oder Wert werden angesagt. | `node`: Knoten<br>`politeness`: Dringlichkeit oder `null` zum Entfernen | – | – |
| `void announce(String text, PlatformAccessibilityBridge.Politeness politeness)` | Sagt einen Text unabhängig vom Baum an. | `text`: Text<br>`politeness`: Dringlichkeit | – | – |
| `AccessibilityBackend getBackend()` | Liefert das Backend. | – | Backend | – |
| `Map<Integer, AccessibilityNode> tree()` | Liefert den zuletzt synchronisierten Baum. | – | ID → Knoten in Dokumentreihenfolge | – |
| `int idOf(UiNode node)` | Liefert die stabile ID eines `UiNode` (vergibt sie bei Bedarf). | `node`: Knoten | ID | – |
| `int focusedId()` | Liefert die ID des fokussierten Knotens. | – | ID oder `-1` | – |
| `long syncCount()` | Liefert die Anzahl der Synchronisationen. | – | Anzahl | – |
| `void sync()` | Synchronisiert den Plattform-Baum mit dem aktuellen UI-Zustand (einmal pro Frame aufrufen). | – | – | – |
| `boolean performAction(int nodeId, PlatformAccessibilityBridge.PlatformAction action)` | Führt eine Aktion einer Hilfstechnologie auf einem Knoten aus. Der Knoten wird zuerst fokussiert; Drücken, Erhöhen und Verringern laufen dann als `CONFIRM`, `NAV_RIGHT` bzw. `NAV_LEFT` über den `AccessibilityInputBus` (ohne Bus: Enter/Rechts/Links an den Knoten). | `nodeId`: Knoten-ID aus dem letzten `sync()`<br>`action`: Aktion | `true`, wenn der Knoten existiert und fokussiert werden konnte | – |

## `PlatformAccessibilityBridge.PlatformAction`

```text
static final enum PlatformAccessibilityBridge.PlatformAction
```

Aktion einer Hilfstechnologie.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FOCUS` | Fokus setzen. |
| `PRESS` | Standardaktion (`AXPress`, UIA `Invoke`, AT-SPI `doAction(0)`). |
| `INCREMENT` | Wert erhöhen (`AXIncrement`). |
| `DECREMENT` | Wert verringern (`AXDecrement`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PlatformAccessibilityBridge.PlatformAction[] values()` | – | – | – | – |
| `static PlatformAccessibilityBridge.PlatformAction valueOf(String name)` | – | `name` | – | – |

## `PlatformAccessibilityBridge.Politeness`

```text
static final enum PlatformAccessibilityBridge.Politeness
```

Dringlichkeit einer Ansage bzw. Live-Region.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `POLITE` | Ansage nach laufender Ausgabe (`aria-live=polite`). |
| `ASSERTIVE` | Unterbricht die laufende Ausgabe (`aria-live=assertive`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PlatformAccessibilityBridge.Politeness[] values()` | – | – | – | – |
| `static PlatformAccessibilityBridge.Politeness valueOf(String name)` | – | `name` | – | – |

## `PoseLibraryPanel`

```text
final class PoseLibraryPanel extends DragGroup
```

Pose-Bibliothek mit Drag-and-Drop auf die Zeitleiste und auf Charakter-Slots (`#1315`). Ein Drop erzeugt eine `show`-Spur (Art `SceneTimeline.TrackKind#CHARACTER` ohne Eigenschaft, Ziel = vollständiger `show`-Ausdruck) und je eine Keyframe-Spur für `xpos`, `ypos`, `zoom`, `rotate` und `alpha`. Auf der Zeitleiste gilt die Drop-Position (auf 0,05 s gerastet), auf einem Slot der Abspielkopf. Der Tint steht im `show`-Ausdruck.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PoseLibraryPanel(SceneTimeline timeline, DopeSheetView sheet)` | Erzeugt die Bibliothek. | `timeline`: Zielzeitleiste<br>`sheet`: Dope-Sheet derselben Zeitleiste | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean dispatchMouseDown(float lx, float ly, int button)` | – | `lx`<br>`ly`<br>`button` | – | – |
| `boolean dispatchMouseUp(float lx, float ly, int button)` | – | `lx`<br>`ly`<br>`button` | – | – |
| `void setPixelsPerSecond(float value)` | Setzt den Zeitmaßstab für Dope-Sheet und Drop. | `value`: Pixel je Sekunde | – | – |
| `DragItem addPose(PoseLibraryPanel.Pose pose)` | Fügt eine Pose als ziehbaren Eintrag hinzu. | `pose`: Pose | Eintrag | – |
| `DragItem addCharacterSlot(String character)` | Fügt einen Charakter-Slot hinzu. | `character`: Bild-Tag | Slot | – |
| `void apply(PoseLibraryPanel.Pose pose, String character, double time)` | Legt eine Pose ab. | `pose`: Pose<br>`character`: Bild-Tag<br>`time`: Sekunden | – | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |

## `PoseLibraryPanel.Pose`

```text
static final record PoseLibraryPanel.Pose
```

Wiederverwendbare Charakter-Kombination.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `character` | `String` | Bild-Tag |
| `expression` | `String` | Ausdruck |
| `outfit` | `String` | Outfit |
| `xpos` | `float` | X |
| `ypos` | `float` | Y |
| `zoom` | `float` | Zoom |
| `rotate` | `float` | Drehung in Grad |
| `alpha` | `float` | Deckkraft |
| `tint` | `String` | Shader-Tint als Hex-Farbe oder leer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Pose(String name, String character, String expression, String outfit, float xpos, float ypos, float zoom, float rotate, float alpha, String tint)` | Prüft die Texte. | `name`<br>`character`<br>`expression`<br>`outfit`<br>`xpos`<br>`ypos`<br>`zoom`<br>`rotate`<br>`alpha`<br>`tint` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String showExpression(String tag)` | Liefert den `show`-Ausdruck für einen Charakter. | `tag`: Bild-Tag | Ausdruck | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String character()` | – | – | – | – |
| `String expression()` | – | – | – | – |
| `String outfit()` | – | – | – | – |
| `float xpos()` | – | – | – | – |
| `float ypos()` | – | – | – | – |
| `float zoom()` | – | – | – | – |
| `float rotate()` | – | – | – | – |
| `float alpha()` | – | – | – | – |
| `String tint()` | – | – | – | – |

## `PreferencesScreen`

```text
class PreferencesScreen extends Screen
```

Built-in Dark-Slate Preferences screen (`Z = 400`, modal) exposing live audio sliders, text speed &amp; auto-advance sliders, display/skip toggles, Dialogue Mode &amp; Render Mode controls, live `LocalizationManager` language switching, accessibility controls, and disk persistence.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"preferences"` | Canonical screen registry name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PreferencesScreen(ScriptSession session, ScreenManager screenManager)` | Creates a `PreferencesScreen` bound to `session` and `screenManager`. | `session`: active script session<br>`screenManager`: UI screen manager | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onShow()` | – | – | – | – |
| `void refreshFromPreferences()` | Synchronizes all sliders and toggle labels from `PreferencesState`. | – | – | – |
| `void cycleDialogueMode()` | Cycles through `ADV`, `NVL`, and `BUBBLE` dialogue modes. | – | – | – |
| `void cycleLanguage()` | Cycles through available languages in `LocalizationManager` and updates live. | – | – | – |
| `void selectLanguage(String language)` | Sets a specific translation language live on both `LocalizationManager` and `PreferencesState`. | `language`: target language code | – | – |
| `void toggleRenderMode()` | Toggles the configured render mode between `"2D"` and `"3D"`. | – | – | – |
| `void savePreferences()` | Persists `PreferencesState` to disk in the session's saves directory. | – | – | – |
| `void setFontManager(FontManager fontManager)` | Sets the fontManager value. | `fontManager`: the fontManager argument | – | – |
| `Slider getMasterSlider()` | Returns the masterSlider value. | – | the resulting value | – |
| `Slider getMusicSlider()` | Returns the musicSlider value. | – | the resulting value | – |
| `Slider getSfxSlider()` | Returns the sfxSlider value. | – | the resulting value | – |
| `Slider getVoiceSlider()` | Returns the voiceSlider value. | – | the resulting value | – |
| `Slider getAmbientSlider()` | Returns the ambientSlider value. | – | the resulting value | – |
| `Slider getTextSpeedSlider()` | Returns the textSpeedSlider value. | – | the resulting value | – |
| `Slider getAutoDelaySlider()` | Returns the autoDelaySlider value. | – | the resulting value | – |
| `Slider getUiScaleSlider()` | Returns the uiScaleSlider value. | – | the resulting value | – |
| `Slider getGamepadDeadzoneSlider()` | Returns the gamepadDeadzoneSlider value. | – | the resulting value | – |
| `TextButton getFullscreenToggle()` | Returns the fullscreenToggle value. | – | the resulting value | – |
| `TextButton getSkipUnreadToggle()` | Returns the skipUnreadToggle value. | – | the resulting value | – |
| `TextButton getSkipAfterChoicesToggle()` | Returns the skipAfterChoicesToggle value. | – | the resulting value | – |
| `TextButton getDialogueModeButton()` | Returns the dialogueModeButton value. | – | the resulting value | – |
| `TextButton getLanguageButton()` | Returns the languageButton value. | – | the resulting value | – |
| `TextButton getRenderModeButton()` | Returns the renderModeButton value. | – | the resulting value | – |
| `TextButton getSelfVoicingToggle()` | Returns the selfVoicingToggle value. | – | the resulting value | – |
| `TextButton getDyslexiaFontToggle()` | Returns the dyslexiaFontToggle value. | – | the resulting value | – |

## `ProgressSpinnerModal`

```text
class ProgressSpinnerModal extends Screen
```

Modal asynchronous progress spinner overlay (`#0404`) for background \`.vpak\` exports or integrity audits, updating smoothly without blocking the render loop.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"progress_spinner_modal"` | Canonical screen registry name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProgressSpinnerModal()` | Creates a modal progress spinner overlay (`Z = 940`). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void startJob(String title, boolean indeterminate)` | Starts an asynchronous progress modal. | `title`: task headline<br>`indeterminate`: `true` if percentage is unknown | – | – |
| `void updateProgress(float value, String status)` | Updates normalized progress `[0, 1]` and status caption from worker feedback. | `value`: progress fraction<br>`status`: optional status line | – | – |
| `void completeJob()` | Completes and closes this modal overlay cleanly. | – | – | – |
| `void update(double dt)` | – | `dt` | – | – |
| `boolean isJobActive()` | Returns whether an async job modal is active. | – | `true` if active | – |
| `boolean isIndeterminate()` | Returns whether the job runs in indeterminate mode. | – | `true` if indeterminate | – |
| `float getSpinnerAngleDegrees()` | Returns current spinner rotation angle in degrees `[0, 360)`. | – | spinner angle | – |
| `float getProgress()` | Returns current job progress in `[0, 1]`. | – | progress fraction | – |

## `ProjectScratchpad`

```text
final class ProjectScratchpad
```

Projektbezogenes Notizbuch unter `.kagayaki/scratch.md` mit anklickbaren Verweisen (`#1389`). `@name` verweist auf ein Label, `#name` auf ein Asset. Die Auflösung nutzt den `ProjectSymbolIndex`, der Klick selbst liefert nur Zeile und Spalte.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `RELATIVE_PATH` | `String` | `".kagayaki/scratch.md"` | Relativer Pfad der Notizdatei im Projektwurzelverzeichnis. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Path fileFor(Path projectRoot)` | Liefert die Notizdatei eines Projekts. | `projectRoot`: Projektwurzel | `projectRoot/.kagayaki/scratch.md` | – |
| `static String load(Path projectRoot)` | Lädt den Notizinhalt, fehlt die Datei, ist er leer. | `projectRoot`: Projektwurzel | Inhalt | `IOException`: bei Lesefehlern |
| `static void save(Path projectRoot, String text)` | Speichert den Notizinhalt und legt bei Bedarf `.kagayaki` an. | `projectRoot`: Projektwurzel<br>`text`: Inhalt | – | `IOException`: bei Schreibfehlern |
| `static Optional<ProjectSymbolIndex.Occurrence> resolveAt(ProjectSymbolIndex index, String text, int line, int column)` | Ermittelt die Definition hinter dem Verweis an einer Klickposition. | `index`: Symbolindex des Projekts<br>`text`: Notizinhalt<br>`line`: 1-basierte Zeile<br>`column`: 0-basierte Spalte des Klicks | Definition des Verweises, leer wenn kein bekannter Verweis getroffen wurde | – |

## `ProjectSymbolIndex`

```text
final class ProjectSymbolIndex
```

Projektweiter Index von Definitionen und Verweisen auf Labels, Charaktere, Screens, Transforms und Assets (`#1249`). Gescannt wird zeilenweise und ohne vollständiges Parsen, damit auch Dateien mit Syntaxfehlern auffindbar bleiben. Kommentare, Zeichenketteninhalte und Java-Blöcke zählen nicht als Code; Ausnahmen sind Screen-Aktionen (`action "Jump(…)"`, `"jump:…"`) und Asset-Pfade. Dynamische Ziele (`jump expression …`) und Aufrufe aus Java-Code sind nicht erfasst.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProjectSymbolIndex()` | Erzeugt einen leeren Index. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ProjectSymbolIndex scan(Path root)` | Indiziert alle `.vjava`-Dateien unterhalb eines Ordners. | `root`: Projektordner | Index | `IOException`: bei Lesefehlern |
| `void putFile(Path file, String text)` | (Neu-)Indiziert eine Datei. | `file`: Datei<br>`text`: Inhalt | – | – |
| `List<ProjectSymbolIndex.Occurrence> definitions()` | Alle Definitionen; Asset-Pfade ohne `image`-Deklaration erscheinen mit ihrer ersten Verwendung. | – | Definitionen nach Datei und Zeile | – |
| `Optional<ProjectSymbolIndex.Occurrence> definition(ProjectSymbolIndex.Kind kind, String name)` | Definition eines Symbols. Für Asset-Pfade ist dies die Zeile, die den Pfad als `image` deklariert, sonst die erste Verwendung. | `kind`: Art<br>`name`: Name | Definition, falls bekannt | – |
| `List<ProjectSymbolIndex.Occurrence> references(ProjectSymbolIndex.Kind kind, String name)` | Alle Verweise (ohne die Definition). | `kind`: Art<br>`name`: Name | Verweise nach Datei und Zeile | – |
| `Map<Path, List<ProjectSymbolIndex.Occurrence>> referencesByFile(ProjectSymbolIndex.Kind kind, String name)` | Verweise gruppiert nach Datei. | `kind`: Art<br>`name`: Name | Datei → Verweise | – |
| `Optional<ProjectSymbolIndex.Occurrence> occurrenceAt(Path file, int line, int column)` | Symbol an einer Textposition. | `file`: Datei<br>`line`: 1-basierte Zeile<br>`column`: 0-basierte Spalte | Fundstelle, deren Name die Spalte überdeckt | – |

## `ProjectSymbolIndex.Kind`

```text
static final enum ProjectSymbolIndex.Kind
```

Symbolart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LABEL` | `label`. |
| `CHARACTER` | `define x = Character(…)`. |
| `SCREEN` | `screen`. |
| `TRANSFORM` | `transform`. |
| `ASSET` | `image`/`layeredimage`-Alias oder Asset-Datei. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ProjectSymbolIndex.Kind[] values()` | – | – | – | – |
| `static ProjectSymbolIndex.Kind valueOf(String name)` | – | `name` | – | – |

## `ProjectSymbolIndex.Occurrence`

```text
static final record ProjectSymbolIndex.Occurrence
```

Eine Fundstelle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `ProjectSymbolIndex.Kind` | Symbolart |
| `name` | `String` | Symbolname |
| `file` | `Path` | Datei |
| `line` | `int` | 1-basierte Zeile |
| `column` | `int` | 0-basierte Spalte des Namens |
| `definition` | `boolean` | `true` für Definitionen |
| `via` | `String` | Konstrukt (`jump`, `call`, `menu`, `action`, …) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Occurrence(ProjectSymbolIndex.Kind kind, String name, Path file, int line, int column, boolean definition, String via)` | – | `kind`<br>`name`<br>`file`<br>`line`<br>`column`<br>`definition`<br>`via` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `ProjectSymbolIndex.Kind kind()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `Path file()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `int column()` | – | – | – | – |
| `boolean definition()` | – | – | – | – |
| `String via()` | – | – | – | – |

## `PseudoLocaleStressMode`

```text
final class PseudoLocaleStressMode
```

Pseudo-Lokalisierung im Testlauf (`#1951`): UI-Texte werden akzentuiert, um 40 % verlängert und geklammert; danach meldet der Lauf Textboxen, die den Text abschneiden.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String pseudo(String text)` | Verwandelt einen String; Platzhalter und Tags bleiben unverändert. | `text`: Original | `[Ťéxť ééé]` | – |
| `static List<PseudoLocaleStressMode.Clip> run(ScreenManager manager)` | Ersetzt alle Texte der sichtbaren Screens, legt neu aus und meldet Überläufe. Verändert die Widgets; nur für Testläufe. | `manager`: Screen-Stapel | abgeschnittene Textboxen | – |

## `PseudoLocaleStressMode.Clip`

```text
static final record PseudoLocaleStressMode.Clip
```

Abgeschnittene Textbox.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `screen` | `String` | Screen |
| `nodeId` | `String` | Widget-ID |
| `text` | `String` | Pseudo-Text |
| `needed` | `Vec2f` | benötigte Größe |
| `bounds` | `Rect2f` | verfügbare Box |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Clip(String screen, String nodeId, String text, Vec2f needed, Rect2f bounds)` | – | `screen`<br>`nodeId`<br>`text`<br>`needed`<br>`bounds` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String screen()` | – | – | – | – |
| `String nodeId()` | – | – | – | – |
| `String text()` | – | – | – | – |
| `Vec2f needed()` | – | – | – | – |
| `Rect2f bounds()` | – | – | – | – |

## `QuestJournalPanel`

```text
final class QuestJournalPanel extends VBox
```

Widget zum `QuestJournalViewModel` (`#4044`): zeigt die Quests einer Kategorie mit Pin-Schalter, darunter je Phase (neueste zuerst) die Log-Einträge und die Ziel-Häkchen. Baut sich bei jeder Änderung neu auf.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QuestJournalPanel(QuestJournalViewModel model)` | Erzeugt das Panel für die Kategorie `ACTIVE`. | `model`: ViewModel | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void showCategory(QuestJournalViewModel.Category category)` | Wechselt die angezeigte Kategorie. | `category`: Kategorie | – | – |

## `QuestJournalViewModel`

```text
final class QuestJournalViewModel
```

Reaktives ViewModel des Quest-Journals (`#4044`). Es hört auf die Ausgangsereignisse des `QuestJournal` und führt je Quest eine Kategorie, den Log-Verlauf pro Phase (neueste Phase und neuester Eintrag zuerst), die Ziel-Häkchen und den Tracking-Pin. Es muss vor dem Start der Quests erzeugt werden, da frühere Ereignisse nicht nachgeholt werden.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QuestJournalViewModel(QuestJournal journal, QuestEventBus bus)` | Erzeugt das ViewModel und abonniert die Journal-Ereignisse. | `journal`: Quest-Laufzeit<br>`bus`: Ereignisbus des Journals | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addChangeListener(Runnable listener)` | Registriert einen Beobachter, der nach jeder Änderung aufgerufen wird. | `listener`: Beobachter | – | – |
| `List<QuestJournalViewModel.QuestView> quests(QuestJournalViewModel.Category category)` | Liefert die Quests einer Kategorie, angeheftete zuerst. | `category`: Kategorie | Momentaufnahmen | – |
| `boolean togglePin(String questId)` | Schaltet den Tracking-Pin um. | `questId`: im Journal sichtbare Quest | neuer Pin-Zustand | `IllegalArgumentException`: bei unbekannter Quest |

## `QuestJournalViewModel.Category`

```text
static final enum QuestJournalViewModel.Category
```

Journal-Kategorie.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ACTIVE` | Laufende Quests. |
| `COMPLETED` | Abgeschlossene Quests. |
| `FAILED` | Gescheiterte Quests. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static QuestJournalViewModel.Category[] values()` | – | – | – | – |
| `static QuestJournalViewModel.Category valueOf(String name)` | – | `name` | – | – |

## `QuestJournalViewModel.ObjectiveView`

```text
static final record QuestJournalViewModel.ObjectiveView
```

Ein Ziel mit Häkchen-Zustand.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `objectiveId` | `String` | Ziel-ID |
| `title` | `String` | Titel |
| `optional` | `boolean` | optionales Ziel |
| `progress` | `int` | Zählerstand |
| `target` | `int` | Zielwert |
| `checked` | `boolean` | abgeschlossen |
| `failed` | `boolean` | gescheitert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ObjectiveView(String objectiveId, String title, boolean optional, int progress, int target, boolean checked, boolean failed)` | – | `objectiveId`<br>`title`<br>`optional`<br>`progress`<br>`target`<br>`checked`<br>`failed` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String objectiveId()` | – | – | – | – |
| `String title()` | – | – | – | – |
| `boolean optional()` | – | – | – | – |
| `int progress()` | – | – | – | – |
| `int target()` | – | – | – | – |
| `boolean checked()` | – | – | – | – |
| `boolean failed()` | – | – | – | – |

## `QuestJournalViewModel.PhaseView`

```text
static final record QuestJournalViewModel.PhaseView
```

Verlauf einer Phase.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `phaseId` | `String` | Phasen-ID |
| `log` | `List<String>` | Log-Einträge, neuester zuerst |
| `objectives` | `List<QuestJournalViewModel.ObjectiveView>` | sichtbare Ziele der Phase |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PhaseView(String phaseId, List<String> log, List<QuestJournalViewModel.ObjectiveView> objectives)` | – | `phaseId`<br>`log`<br>`objectives` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String phaseId()` | – | – | – | – |
| `List<String> log()` | – | – | – | – |
| `List<QuestJournalViewModel.ObjectiveView> objectives()` | – | – | – | – |

## `QuestJournalViewModel.QuestView`

```text
static final record QuestJournalViewModel.QuestView
```

Momentaufnahme einer Quest.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `questId` | `String` | Quest-ID |
| `category` | `QuestJournalViewModel.Category` | Kategorie |
| `pinned` | `boolean` | für das Tracking angeheftet |
| `phases` | `List<QuestJournalViewModel.PhaseView>` | Phasen, neueste zuerst |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QuestView(String questId, QuestJournalViewModel.Category category, boolean pinned, List<QuestJournalViewModel.PhaseView> phases)` | – | `questId`<br>`category`<br>`pinned`<br>`phases` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String questId()` | – | – | – | – |
| `QuestJournalViewModel.Category category()` | – | – | – | – |
| `boolean pinned()` | – | – | – | – |
| `List<QuestJournalViewModel.PhaseView> phases()` | – | – | – | – |

## `QuestTrackerHud`

```text
final class QuestTrackerHud extends UiNode
```

Zusammenklappbarer Quest-Tracker (`#1870`). Zeigt je Quest (erste = Haupt-, weitere = Nebenquests) die Teilziele der aktuellen Phase mit Häkchen und Distanz. Ein Abschluss spielt zuerst die Häkchen-Transition, dann gleitet das Ziel ans Ende seiner Quest. Während Dialogen blendet sich das HUD aus. Klick auf die Kopfzeile klappt es zu.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CHECK_SECONDS` | `double` | `0.35` | Dauer der Häkchen-Transition in Sekunden. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QuestTrackerHud()` | Erzeugt das Widget ohne Inhalt. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void bind(QuestJournalViewModel model)` | Verbindet das HUD mit dem Journal und übernimmt jede Änderung. | `model`: Journal-ViewModel | – | – |
| `void show(List<QuestJournalViewModel.QuestView> quests)` | Übernimmt eine Momentaufnahme. | `quests`: aktive Quests, die Hauptquest zuerst | – | – |
| `void setDistanceProvider(Function<String, OptionalDouble> provider)` | Setzt die Distanzquelle je Teilziel-ID. | `provider`: Meter, leer = keine Anzeige | – | – |
| `void setDialogueActive(boolean active)` | Meldet, ob ein Dialog läuft; das HUD blendet sich dann aus. | `active`: `true` während des Dialogs | – | – |
| `void setCollapsed(boolean value)` | Klappt das HUD auf oder zu. | `value`: `true` = nur Kopfzeile | – | – |
| `boolean isCollapsed()` | Ist das HUD zugeklappt? | – | Zustand | – |
| `void setReduceMotion(boolean reduce)` | Schaltet „Bewegung reduzieren“: Ziele springen statt zu gleiten. | `reduce`: `true` für keine Bewegung | – | – |
| `double visibility()` | Sichtbarkeit (Dialog-Ausblendung). | – | `[0, 1]` | – |
| `double rowY(String questId, String objectiveId)` | Angezeigte y-Position eines Teilziels relativ zur Oberkante. | `questId`: Quest<br>`objectiveId`: Teilziel | y | – |
| `double checkProgress(String questId, String objectiveId)` | Fortschritt der Häkchen-Transition. | `questId`: Quest<br>`objectiveId`: Teilziel | `[0, 1]` | – |
| `void update(double dt)` | – | `dt` | – | – |

## `QuickMenuScreen`

```text
class QuickMenuScreen extends Screen
```

Floating Dark-Slate QuickMenu HUD bar (`Z = 210`) providing one-click access to Rollback, History, Skip, Auto, Save, Quick-Save, Quick-Load, and Preferences.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"quick_menu"` | Canonical screen registry name. |
| `VISIBLE_VARIABLE` | `String` | `"quick_menu"` | vJava-Variable der unteren Leiste; `$ quick_menu = false` blendet sie aus. |
| `Z_ORDER` | `int` | `210` | Z-order immediately above dialogue screens (`210`). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QuickMenuScreen(ScriptSession session, ScreenManager screenManager)` | Creates a `QuickMenuScreen` bound to `session` and `screenManager`. | `session`: active script session<br>`screenManager`: UI screen manager | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void update(double dt)` | – | `dt` | – | – |
| `TextButton getSkipChoiceButton()` | Returns the Skip-to-Choice action button. | – | skip-to-choice button | – |
| `FlexBox getBarBox()` | Returns the button bar container (Flexbox: row in landscape, single column in portrait, `#1846`). | – | the button bar | – |
| `TextButton getBackButton()` | Returns the backButton value. | – | the resulting value | – |
| `TextButton getHistoryButton()` | Returns the historyButton value. | – | the resulting value | – |
| `TextButton getSkipButton()` | Returns the skipButton value. | – | the resulting value | – |
| `TextButton getAutoButton()` | Returns the autoButton value. | – | the resulting value | – |
| `TextButton getSaveButton()` | Returns the saveButton value. | – | the resulting value | – |
| `TextButton getQuickSaveButton()` | Returns the quickSaveButton value. | – | the resulting value | – |
| `TextButton getQuickLoadButton()` | Returns the quickLoadButton value. | – | the resulting value | – |
| `TextButton getPrefsButton()` | Returns the prefsButton value. | – | the resulting value | – |

## `QuickSwitchOverlay`

```text
final class QuickSwitchOverlay extends UiNode
```

`Ctrl+Tab`-Overlay über zuletzt fokussierte Dokumente und Werkzeugfenster (`#1299`). Loslassen von `Ctrl` aktiviert das markierte Ziel und übergibt den Fokus.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QuickSwitchOverlay()` | Erzeugt das geschlossene Overlay. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(String id, String title, UiNode node, Runnable activate)` | Registriert ein Ziel. | `id`: Kennung<br>`title`: Anzeigetitel<br>`node`: Knoten, der den Tastaturfokus erhält<br>`activate`: holt das Ziel nach vorn | – | – |
| `void touched(String id)` | Meldet, dass ein Ziel fokussiert wurde. | `id`: Kennung | – | – |
| `List<String> order()` | Liefert die Kennungen, zuletzt fokussierte zuerst. | – | MRU-Liste | – |
| `String selection()` | Liefert die markierte Kennung. | – | Kennung oder `null`, falls geschlossen | – |
| `void setKeyState(IntPredicate isKeyDown)` | Setzt die Tastenabfrage (z. B. `input::isKeyDown`), über die `update(double)` das Loslassen von `Ctrl` erkennt. | `isKeyDown`: Abfrage je GLFW-Taste | – | – |
| `boolean dispatchKeyPressed(int key, int mods)` | – | `key`<br>`mods` | – | – |
| `void keyReleased(int key)` | Verarbeitet das Loslassen einer Taste. | `key`: GLFW-Taste | – | – |
| `void update(double dt)` | – | `dt` | – | – |

## `QuoteBookScreen`

```text
class QuoteBookScreen extends Screen
```

Quote-Book modal screen (`Z = 460`) displaying player-bookmarked dialogue lines.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"quote_book"` | Canonical screen registry name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QuoteBookScreen(QuoteBook quoteBook, ScreenManager screenManager)` | Creates a `QuoteBookScreen`. | `quoteBook`: persistent quote-book store<br>`screenManager`: UI screen manager | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onShow()` | – | – | – | – |
| `void refreshQuotes()` | Rebuilds visible quote cards from `QuoteBook`. | – | – | – |
