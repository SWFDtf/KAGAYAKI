# `de.swfdtf.ui`: GlfwWindowSnapper bis OklchColor

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `GlfwWindowSnapper`

```text
final class GlfwWindowSnapper
```

Wendet `WindowSnapGrid` auf echte GLFW-Fenster an (`#1339`); gerechnet wird mit dem Außenrahmen samt Titelleiste, damit dekorierte Fenster ohne Lücke schließen. Nur auf dem Hauptthread aufrufen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlfwWindowSnapper()` | Erzeugt einen Snapper ohne Fenster. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(long window)` | Nimmt ein Fenster in das magnetische Raster auf. | `window`: GLFW-Handle | – | – |
| `static DockLayoutEngine.PixelRect outerBounds(long window)` | Liefert das Außenrechteck eines Fensters. | `window`: GLFW-Handle | Position und Größe inklusive Rahmen | – |
| `Set<WindowSnapGrid.Edge> snap(long window, DockLayoutEngine.PixelRect workArea)` | Rastet ein Fenster nach dem Verschieben ein. | `window`: GLFW-Handle<br>`workArea`: Arbeitsbereich des Monitors | Kanten, an denen das Fenster keinen eigenen Rahmen zeichnet | – |
| `void tile(long window, DockLayoutEngine.PixelRect workArea, WindowSnapGrid.Edge side)` | Ein-Klick-Verteilung auf eine Bildschirmhälfte. | `window`: GLFW-Handle<br>`workArea`: Arbeitsbereich<br>`side`: `WindowSnapGrid.Edge#LEFT` oder `WindowSnapGrid.Edge#RIGHT` | – | – |

## `GlobalUiScaleSlider`

```text
final class GlobalUiScaleSlider extends Slider
```

Regler für die stufenlose UI-Skalierung von 75 bis 175 Prozent (`#1960`), unabhängig von der Auflösung. Der Wert wirkt über `ScreenManager#setUiScale(float)`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN` | `float` | `0.75` | Kleinster Faktor. |
| `MAX` | `float` | `1.75` | Größter Faktor. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlobalUiScaleSlider(float scale, Consumer<Float> onChanged)` | Erzeugt den Regler. | `scale`: Startwert<br>`onChanged`: Empfänger | – |

## `Grid`

```text
class Grid extends UiNode
```

Uniform cell grid layout container arranging visible children in row-major order.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Grid(int columns, int rows)` | Creates a `Grid` with the specified column and row counts. | `columns`: number of grid columns (`>= 1`)<br>`rows`: number of grid rows (`<= 0` computes row count dynamically from children) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Grid setSpacing(float h, float v)` | Configures horizontal and vertical gaps between grid cells. | `h`: horizontal spacing in pixels (`>= 0`)<br>`v`: vertical spacing in pixels (`>= 0`) | `this` | – |
| `int getColumns()` | Returns configured column count. | – | configured column count | – |
| `int getRows()` | Returns configured row count (`0` for automatic). | – | configured row count (`0` for automatic) | – |
| `float getHorizontalSpacing()` | Returns horizontal cell spacing in pixels. | – | horizontal cell spacing in pixels | – |
| `float getVerticalSpacing()` | Returns vertical cell spacing in pixels. | – | vertical cell spacing in pixels | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |

## `GridBox`

```text
class GridBox extends UiNode
```

Matrix grid layout container arranging visible children automatically across `cols` columns.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GridBox()` | Creates a 3-column `GridBox` with default `8px` spacing. | – | – |
| `GridBox(int cols)` | Creates a `GridBox` with the specified column count. | `cols`: number of columns (`>= 1`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `GridBox setCols(int cols)` | Sets column count (clamped to `>= 1`). | `cols`: column count | `this` | – |
| `int getCols()` | Returns configured column count. | – | column count | – |
| `GridBox setSpacing(float spacing)` | Sets uniform horizontal and vertical cell spacing. | `spacing`: spacing in logical pixels (`>= 0`) | `this` | – |
| `GridBox setSpacing(float xspacing, float yspacing)` | Sets horizontal and vertical cell spacing. | `xspacing`: horizontal gap in logical pixels (`>= 0`)<br>`yspacing`: vertical gap in logical pixels (`>= 0`) | `this` | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |

## `GridLayoutSolver`

```text
final class GridLayoutSolver
```

Zweidimensionale CSS-Grid-Layout-Engine (`#1823`) nach CSS Grid Layout Level 1 (vereinfachter Track-Sizing-Algorithmus, Kapitel 11/12). Unterstützt explizite Tracks (`px`, `%`, `fr`, `auto`, `minmax()`, `repeat(n, …)`, `repeat(auto-fill, …)`), implizite Tracks (`grid-auto-rows`/ `grid-auto-columns`), `grid-template-areas`, Linien-Platzierung mit `span` (`grid-column`/`grid-row`) und dünn besetzte zeilenweise Auto-Platzierung. Spalten werden vor den Zeilen dimensioniert, damit Elemente mit breitenabhängiger Höhe (`Item#heightForWidth`) im zweiten Schritt korrekt gemessen werden. Elemente werden in ihren Grid-Bereich gestreckt (`stretch`). Vereinfachungen gegenüber der Spezifikation: `min-content`/`max-content` werden wie `auto` behandelt, keine benannten Linien, kein `dense`-Packing, keine Ausrichtung außer `stretch`/ `start`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GridLayoutSolver()` | Erzeugt einen zustandslosen Solver. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `GridLayoutSolver.Result solve(GridLayoutSolver.Template template, float width, float height, List<GridLayoutSolver.Item> items)` | Berechnet das Layout. | `template`: Vorlage<br>`width`: Containerbreite (definit)<br>`height`: Containerhöhe oder `NaN` für `auto`<br>`items`: Elemente | Track-Größen und Element-Bereiche | – |
| `static GridLayoutSolver.TrackList parseTrackList(String css)` | Parst eine CSS-Track-Liste, z. B. `"200px 1fr minmax(100px, 2fr) repeat(auto-fill, 80px)"`. | `css`: Track-Liste (leer = keine expliziten Tracks) | Track-Liste | `IllegalArgumentException`: bei Syntaxfehlern |
| `static GridLayoutSolver.Track parseSingleTrack(String css)` | Parst eine einzelne Track-Größe (`100px`, `25%`, `2fr`, `auto`, `minmax(a, b)`). | `css`: Track | Track | `IllegalArgumentException`: bei Syntaxfehlern |
| `static int[] parsePlacement(String css)` | Parst `grid-column`/`grid-row`. | `css`: z. B. `"2"`, `"1 / 3"`, `"1 / span 2"`, `"span 3"` | `[startLinie (1-basiert, 0 = auto), span]` | `IllegalArgumentException`: bei Syntaxfehlern |

## `GridLayoutSolver.Area`

```text
static final record GridLayoutSolver.Area
```

Benannter Grid-Bereich (0-basierte, exklusive Enden).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `rowStart` | `int` | Startzeile |
| `colStart` | `int` | Startspalte |
| `rowEnd` | `int` | Endzeile (exklusiv) |
| `colEnd` | `int` | Endspalte (exklusiv) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Area(int rowStart, int colStart, int rowEnd, int colEnd)` | – | `rowStart`<br>`colStart`<br>`rowEnd`<br>`colEnd` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int rowStart()` | – | – | – | – |
| `int colStart()` | – | – | – | – |
| `int rowEnd()` | – | – | – | – |
| `int colEnd()` | – | – | – | – |

## `GridLayoutSolver.Item`

```text
static final class GridLayoutSolver.Item
```

Veränderbares Grid-Element.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Item()` | Erzeugt ein auto-platziertes Element ohne Inhaltsgröße. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `GridLayoutSolver.Item area(String name)` | Platziert das Element in einem benannten Bereich (`grid-area`). | `name`: Bereichsname | dieses Element | – |
| `GridLayoutSolver.Item column(String css)` | Setzt `grid-column` in CSS-Syntax (`"2"`, `"1 / 3"`, `"1 / span 2"`, `"span 2"`). | `css`: Platzierung | dieses Element | – |
| `GridLayoutSolver.Item row(String css)` | Setzt `grid-row` in CSS-Syntax. | `css`: Platzierung | dieses Element | – |
| `GridLayoutSolver.Item content(float w, float h)` | Setzt die Inhaltsgröße (Beitrag zu `auto`-Tracks). | `w`: Breite<br>`h`: Höhe | dieses Element | – |
| `GridLayoutSolver.Item heightForWidth(DoubleUnaryOperator function)` | Setzt eine breitenabhängige Inhaltshöhe (z. B. umbrechender Text). | `function`: Breite des Grid-Bereichs → Höhe | dieses Element | – |

## `GridLayoutSolver.Kind`

```text
static final enum GridLayoutSolver.Kind
```

Art einer Track-Grenze.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FIXED` | Feste Länge in Pixeln. |
| `PERCENT` | Prozent der Containergröße (nur bei definiter Größe, sonst `auto`). |
| `AUTO` | Inhaltsbasiert. |
| `FLEX` | Flexibler Anteil (`fr`, nur als Maximum). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GridLayoutSolver.Kind[] values()` | – | – | – | – |
| `static GridLayoutSolver.Kind valueOf(String name)` | – | `name` | – | – |

## `GridLayoutSolver.Result`

```text
static final record GridLayoutSolver.Result
```

Ergebnis eines Layout-Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `float` | Containerbreite |
| `height` | `float` | Containerhöhe |
| `columnSizes` | `float[]` | Spaltenbreiten |
| `rowSizes` | `float[]` | Zeilenhöhen |
| `items` | `List<Rect2f>` | Bereich je Element (Eingabereihenfolge), relativ zum Container |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(float width, float height, float[] columnSizes, float[] rowSizes, List<Rect2f> items)` | Kopiert die Daten defensiv. | `width`<br>`height`<br>`columnSizes`<br>`rowSizes`<br>`items` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean equals(Object o)` | – | `o` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |
| `float width()` | – | – | – | – |
| `float height()` | – | – | – | – |
| `float[] columnSizes()` | – | – | – | – |
| `float[] rowSizes()` | – | – | – | – |
| `List<Rect2f> items()` | – | – | – | – |

## `GridLayoutSolver.Template`

```text
static final class GridLayoutSolver.Template
```

Veränderbarer Grid-Container-Stil.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Template()` | Erzeugt eine leere Vorlage. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `GridLayoutSolver.Template columns(String css)` | Setzt `grid-template-columns`. | `css`: Track-Liste in CSS-Syntax | diese Vorlage | – |
| `GridLayoutSolver.Template rows(String css)` | Setzt `grid-template-rows`. | `css`: Track-Liste in CSS-Syntax | diese Vorlage | – |
| `GridLayoutSolver.Template areas(String... rowStrings)` | Setzt `grid-template-areas`. | `rowStrings`: je Zeile ein String mit durch Leerzeichen getrennten Namen (`.` = leer) | diese Vorlage | `IllegalArgumentException`: bei ungleichen Zeilenlängen oder nicht rechteckigen Bereichen |
| `GridLayoutSolver.Template autoTracks(String autoCols, String autoRowsCss)` | Setzt `grid-auto-columns`/`grid-auto-rows`. | `autoCols`: CSS-Track für implizite Spalten<br>`autoRowsCss`: CSS-Track für implizite Zeilen | diese Vorlage | – |
| `GridLayoutSolver.Template gap(float row, float column)` | Setzt `row-gap` und `column-gap`. | `row`: Zeilenabstand<br>`column`: Spaltenabstand | diese Vorlage | – |
| `Map<String, GridLayoutSolver.Area> namedAreas()` | Liefert die benannten Bereiche. | – | Name → Bereich | – |

## `GridLayoutSolver.Track`

```text
static final record GridLayoutSolver.Track
```

Track-Größenfunktion `minmax(min, max)`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `minKind` | `GridLayoutSolver.Kind` | Art der Untergrenze |
| `minValue` | `float` | Wert der Untergrenze |
| `maxKind` | `GridLayoutSolver.Kind` | Art der Obergrenze |
| `maxValue` | `float` | Wert der Obergrenze |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Track(GridLayoutSolver.Kind minKind, float minValue, GridLayoutSolver.Kind maxKind, float maxValue)` | Validiert die Grenzen (`fr` ist als Untergrenze unzulässig und wird zu `auto`). | `minKind`<br>`minValue`<br>`maxKind`<br>`maxValue` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GridLayoutSolver.Track px(float px)` | Feste Pixelgröße. | `px`: Pixel | Track | – |
| `static GridLayoutSolver.Track fr(float fr)` | Flexibler Track `n fr` (= `minmax(auto, n fr)`). | `fr`: Anteil | Track | – |
| `static GridLayoutSolver.Track auto()` | Inhaltsbasierter Track `auto`. | – | Track | – |
| `static GridLayoutSolver.Track minmax(GridLayoutSolver.Track min, GridLayoutSolver.Track max)` | `minmax(min, max)` aus zwei einfachen Tracks (es zählt jeweils deren Unter- bzw. Obergrenze). | `min`: Track für die Untergrenze<br>`max`: Track für die Obergrenze | Track | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `GridLayoutSolver.Kind minKind()` | – | – | – | – |
| `float minValue()` | – | – | – | – |
| `GridLayoutSolver.Kind maxKind()` | – | – | – | – |
| `float maxValue()` | – | – | – | – |

## `GridLayoutSolver.TrackList`

```text
static final record GridLayoutSolver.TrackList
```

Unveränderliche Track-Liste mit optionalem `repeat(auto-fill, …)`-Block.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `before` | `List<GridLayoutSolver.Track>` | Tracks vor dem Auto-Fill-Block |
| `autoFill` | `List<GridLayoutSolver.Track>` | wiederholter Block (leer = keiner) |
| `after` | `List<GridLayoutSolver.Track>` | Tracks nach dem Auto-Fill-Block |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TrackList(List<GridLayoutSolver.Track> before, List<GridLayoutSolver.Track> autoFill, List<GridLayoutSolver.Track> after)` | Kopiert die Listen defensiv. | `before`<br>`autoFill`<br>`after` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GridLayoutSolver.TrackList of(GridLayoutSolver.Track... tracks)` | Liste ohne Auto-Fill. | `tracks`: Tracks | Track-Liste | – |
| `List<GridLayoutSolver.Track> expand(float available, float gap)` | Expandiert die Liste für eine Containergröße. | `available`: definite Größe oder `NaN`<br>`gap`: Abstand zwischen Tracks | explizite Tracks | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<GridLayoutSolver.Track> before()` | – | – | – | – |
| `List<GridLayoutSolver.Track> autoFill()` | – | – | – | – |
| `List<GridLayoutSolver.Track> after()` | – | – | – | – |

## `GroupedVirtualListView`

```text
final class GroupedVirtualListView extends UiNode
```

Virtualisierte Liste mit einklappbaren Gruppen und mitlaufendem Gruppenkopf (`#1909`). Ein äußerer `FenwickTree` hält je Gruppe die Höhe aus Kopf und Körper, ein innerer je Gruppe die Zeilenhöhen. Ein- und Ausklappen ist damit ein einziges äußeres Update in `O(log n)`, unabhängig von der Gruppengröße.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GroupedVirtualListView(List<GroupedVirtualListView.Group> groups, float headerHeight, float rowHeight)` | Erzeugt die Liste. | `groups`: Gruppen<br>`headerHeight`: Kopfhöhe<br>`rowHeight`: Zeilenhöhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setCollapsed(int group, boolean value)` | Klappt eine Gruppe ein oder aus. | `group`: Gruppe<br>`value`: `true` für eingeklappt | – | – |
| `boolean isCollapsed(int group)` | Zustand einer Gruppe. | `group`: Gruppe | `true`, wenn eingeklappt | – |
| `double contentHeight()` | Gesamthöhe des Inhalts. | – | Höhe | – |
| `long outerUpdates()` | Anzahl der Updates des äußeren Baums (Messgröße). | – | Updates | – |
| `void setScrollY(double value)` | Setzt den Scroll-Offset (geklemmt). | `value`: Offset | – | – |
| `double getScrollY()` | Scroll-Offset. | – | Offset | – |
| `List<GroupedVirtualListView.Row> visibleRows()` | Sichtbare Zeilen in Zeichenreihenfolge ohne den mitlaufenden Kopf. | – | Zeilen | – |
| `GroupedVirtualListView.Row stickyHeader()` | Mitlaufender Kopf der obersten Gruppe; der nächste Kopf schiebt ihn hinaus. | – | Kopf oder `null` bei leerer Liste | – |

## `GroupedVirtualListView.Group`

```text
static final record GroupedVirtualListView.Group
```

Gruppe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `title` | `String` | Kopftext |
| `items` | `List<String>` | Einträge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Group(String title, List<String> items)` | Kopiert die Einträge. | `title`<br>`items` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String title()` | – | – | – | – |
| `List<String> items()` | – | – | – | – |

## `GroupedVirtualListView.Row`

```text
static final record GroupedVirtualListView.Row
```

Sichtbare Zeile.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `group` | `int` | Gruppe |
| `item` | `int` | Eintrag oder `-1` für den Kopf |
| `y` | `float` | Oberkante in Canvas-Koordinaten |
| `height` | `float` | Höhe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Row(int group, int item, float y, float height)` | – | `group`<br>`item`<br>`y`<br>`height` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int group()` | – | – | – | – |
| `int item()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float height()` | – | – | – | – |

## `HandheldPowerBadgeWidget`

```text
final class HandheldPowerBadgeWidget extends Screen
```

Akkustand und Lade-Symbol in der unteren linken Ecke (`#1978`). Ohne Akku bleibt die Ecke leer. Fällt der Stand im Akkubetrieb unter `{@value #WARN_BELOW_PERCENT}` %, kommt einmal je Sitzung ein Hinweis zum Speichern.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"power_badge"` | Screen-Name. |
| `WARN_BELOW_PERCENT` | `int` | `15` | Grenze des Speicher-Hinweises in Prozent. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HandheldPowerBadgeWidget(PowerState.Probe probe, Executor executor, BiConsumer<String, String> toast)` | Erzeugt die Anzeige. | `probe`: Energiezustand<br>`executor`: führt die Abfrage aus; sie kann ein Fremdprogramm starten<br>`toast`: Empfänger des Hinweises (Titel, Text) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void update(double dt)` | – | `dt` | – | – |
| `String badgeText()` | Angezeigter Text. | – | z. B. `"42 %"`; leer ohne Akku | – |
| `boolean chargingShown()` | Ob das Lade-Symbol gezeigt wird. | – | ob der Akku lädt | – |

## `HapticUiBoundaryFeedback`

```text
final class HapticUiBoundaryFeedback
```

Leichte Rumble-Impulse an Grenzen der Oberfläche (`#1975`): Slider-Raste, gesperrtes Element, Ende einer Rollfläche. Alle Impulse gehen durch dieses Tor; ist die Einstellung aus, erreicht keiner den Empfänger. GLFW kennt kein Rumble, den Motor bedient erst ein Empfänger, den die Plattform mit `setSink` einsetzt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HapticUiBoundaryFeedback(BooleanSupplier enabled)` | Erzeugt das Tor. | `enabled`: Einstellung der Barrierefreiheit | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setSink(Consumer<InputDeviceAndAccessibilityServices.RumbleEffect> value)` | Setzt den Empfänger. | `value`: Ausgabe an den Controller | – | – |
| `void detent()` | Ein Slider ist auf eine neue Raste gesprungen. | – | – | – |
| `void denied()` | Ein gesperrtes Element wurde gedrückt. | – | – | – |
| `void scrollEnd()` | Eine Rollfläche ist am Ende. | – | – | – |

## `HBox`

```text
class HBox extends UiNode
```

Horizontal stacking layout container measuring children and assigning sequential horizontal bounds.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HBox()` | Creates an empty `HBox`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `HBox setSpacing(float spacing)` | Sets horizontal spacing in logical pixels between consecutive visible children. | `spacing`: spacing in pixels (`>= 0`) | `this` | – |
| `float getSpacing()` | Returns horizontal spacing between children. | – | horizontal spacing between children | – |
| `HBox setAlignCenterY(boolean alignCenterY)` | Configures whether children are vertically centered within the content box. | `alignCenterY`: `true` to center children vertically | `this` | – |
| `boolean isAlignCenterY()` | Returns `true` if children are vertically centered. | – | `true` if children are vertically centered | – |
| `HBox setFillHeight(boolean fillHeight)` | Configures whether children stretch vertically to match the content box height. | `fillHeight`: `true` to stretch children vertically | `this` | – |
| `boolean isFillHeight()` | Returns `true` if children stretch vertically. | – | `true` if children stretch vertically | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |

## `HeroTransitionCoordinator`

```text
final class HeroTransitionCoordinator extends UiNode
```

Shared-Element-Übergang zwischen Screens (`#1865`). Widgets werden mit einer `heroId` registriert. `begin(UiNode, UiNode)` paart gleiche IDs zweier bereits gelayouteter Bäume. Während des Flugs sind Quelle und Ziel unsichtbar und dieser Knoten zeichnet genau eine deckende Kopie, die Position, Größe und Eckenradius interpoliert. Am Ende wird im selben Update das Ziel wieder sichtbar und der Flug entfernt, sodass weder eine Lücke noch eine Doppelung entsteht. Der Knoten gehört in ein Overlay über beiden Screens.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HeroTransitionCoordinator()` | Erzeugt das Widget ohne Inhalt. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(UiNode node, String heroId, float cornerRadius, HeroTransitionCoordinator.HeroPainter painter)` | Registriert ein Widget als Hero-Element. | `node`: Widget<br>`heroId`: gemeinsame Kennung<br>`cornerRadius`: Eckenradius in diesem Screen<br>`painter`: Zeichner | – | – |
| `void setReduceMotion(boolean reduce)` | Schaltet „Bewegung reduzieren“: kein Flug, das Ziel erscheint sofort. | `reduce`: `true` für keine Bewegung | – | – |
| `int begin(UiNode fromRoot, UiNode toRoot)` | Startet die Übergänge für alle gemeinsamen IDs. Läuft eine ID bereits, startet sie vom angezeigten Wert. | `fromRoot`: Quellbaum<br>`toRoot`: Zielbaum | Anzahl gestarteter Flüge | – |
| `Rect2f flightBounds(String heroId)` | Aktuelles Rechteck eines Flugs. | `heroId`: Kennung | Rechteck oder `null`, wenn kein Flug läuft | – |
| `boolean isRunning()` | Läuft mindestens ein Flug? | – | `true` während des Übergangs | – |
| `void update(double dt)` | – | `dt` | – | – |

## `HeroTransitionCoordinator.HeroPainter`

```text
static interface HeroTransitionCoordinator.HeroPainter
```

Zeichnet das Hero-Element in ein beliebiges Rechteck.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void paint(RenderPipeline2D pipeline, TextureManager textureManager, Rect2f area, float cornerRadius)` | Zeichnet das Element. | `pipeline`: 2D-Pipeline<br>`textureManager`: Texturen (darf `null` sein)<br>`area`: aktuelles Rechteck<br>`cornerRadius`: aktueller Eckenradius | – | – |

## `HistoryLogScreen`

```text
class HistoryLogScreen extends Screen
```

Scrollable Dialogue History Backlog screen (`Z = 400`, modal) listing `HistoryLog` entries with speaker color, dialogue text, per-line `Replay Voice` via `AudioEngine`, and `Jump Back` via `ScriptSession#jumpToHistoryEntry(HistoryLog.HistoryEntry)`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"history_log"` | Canonical screen registry name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HistoryLogScreen(ScriptSession session, ScreenManager screenManager)` | Creates a `HistoryLogScreen` bound to `session` and `screenManager`. | `session`: active script session<br>`screenManager`: UI screen manager | – |
| `HistoryLogScreen(ScriptSession session, ScreenManager screenManager, AudioEngine audioEngine)` | Creates a `HistoryLogScreen` with an optional explicit `AudioEngine`. | `session`: active script session<br>`screenManager`: UI screen manager<br>`audioEngine`: explicit audio engine (nullable) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onShow()` | – | – | – | – |
| `void refreshEntries()` | Rebuilds row cards from `ScriptSession#getHistoryLog()`. | – | – | – |
| `void replayVoice(String voicePath)` | Replays a voice clip via `AudioEngine#voice(String)`. | `voicePath`: path to the voice audio file | – | – |
| `boolean jumpBackTo(HistoryLog.HistoryEntry entry)` | Jumps back to `entry`'s checkpoint and closes the history log on success. | `entry`: target history entry | `true` if rollback succeeded | – |
| `static String formatCopyableEntry(HistoryLog.HistoryEntry entry)` | Formats a history entry into clean copyable plain text (`"Speaker: Text"`) (`#0399`). | `entry`: history entry to format | formatted clipboard string | – |
| `void setAudioEngine(AudioEngine audioEngine)` | Sets the audioEngine value. | `audioEngine`: the audioEngine argument | – | – |
| `List<HistoryLogScreen.HistoryRowView> getRowViews()` | Returns the rowViews value. | – | the resulting value | – |
| `Viewport getViewport()` | Returns the viewport value. | – | the resulting value | – |

## `HistoryLogScreen.HistoryRowView`

```text
static final class HistoryLogScreen.HistoryRowView
```

Row view model for a rendered history entry.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `HistoryLog.HistoryEntry getEntry()` | Returns the entry value. | – | the resulting value | – |
| `TextWidget getSpeakerLabel()` | Returns the speakerLabel value. | – | the resulting value | – |
| `TextWidget getTextLabel()` | Returns the textLabel value. | – | the resulting value | – |
| `TextButton getReplayVoiceButton()` | Returns the replayVoiceButton value. | – | the resulting value | – |
| `TextButton getJumpBackButton()` | Returns the jumpBackButton value. | – | the resulting value | – |

## `HoldConfirmButton`

```text
final class HoldConfirmButton extends UiNode
```

Halten-zum-Bestätigen-Button für kritische Aktionen (`#1878`). Die Aktion löst erst nach `{@value #HOLD_SECONDS}` s ununterbrochenem Halten genau einmal aus. Loslassen oder Verlassen bricht ab, der Ring läuft weich zurück. Maus über die Ereignisse des Knotens; andere Geräte rufen `press()` und `release()` selbst, weil das UI kein Loslassen von Tasten zustellt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `HOLD_SECONDS` | `double` | `0.8` | Haltedauer in Sekunden. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HoldConfirmButton(String label, Runnable action)` | Erzeugt den Button. | `label`: Beschriftung<br>`action`: kritische Aktion | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void press()` | Beginnt das Halten. | – | – | – |
| `void release()` | Bricht das Halten ab. | – | – | – |
| `double progress()` | Sichtbarer Ringfortschritt. | – | `[0, 1]` | – |
| `void update(double dt)` | – | `dt` | – | – |

## `Hotbar`

```text
class Hotbar extends UiNode
```

Region-based progress bar inside an `Imagemap` or `Fixed` container driven by a live value `Supplier`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Hotbar(Rect2f area, Supplier<Float> valueSupplier, float maxValue)` | Creates a `Hotbar` widget. | `area`: bar region relative to parent `Imagemap`<br>`valueSupplier`: dynamic value supplier (nullable; defaults to `0`)<br>`maxValue`: maximum range value (`> 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Rect2f getArea()` | Returns configured hotbar area. | – | configured hotbar area | – |
| `Hotbar setArea(Rect2f area)` | Updates the hotbar area rectangle. | `area`: new area | `this` | – |
| `float getMaxValue()` | Returns maximum range value. | – | maximum range value | – |
| `Hotbar setMaxValue(float maxValue)` | Sets the maximum range value. | `maxValue`: maximum value (`> 0`) | `this` | – |
| `float getCurrentValue()` | Returns current supplied value clamped to `[0, maxValue]`. | – | current supplied value clamped to `[0, maxValue]` | – |
| `float getNormalizedRatio()` | Returns normalized fill fraction in `[0, 1]`. | – | normalized fill fraction in `[0, 1]` | – |
| `Hotbar setFillColorHex(String fillColorHex)` | Sets the fill color hex string. | `fillColorHex`: hex color | `this` | – |
| `String getFillColorHex()` | Returns fill color hex string. | – | fill color hex string | – |
| `Hotbar setTrackColorHex(String trackColorHex)` | Sets the background track color hex string. | `trackColorHex`: hex color | `this` | – |
| `String getTrackColorHex()` | Returns track color hex string. | – | track color hex string | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |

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

## `IdleAttractDemoOverlay`

```text
final class IdleAttractDemoOverlay extends Screen
```

Attract-Modus über dem Hauptmenü (`#1962`): nach `idleSeconds` ohne Eingabe laufen Folien (Galeriebilder oder Demo-Sätze) durch, bis Maus, Taste oder Gamepad sich rühren. Der Screen ist modal, die weckende Eingabe trifft deshalb nichts darunter.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"idle_attract"` | Screen-Name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IdleAttractDemoOverlay(ScreenManager screens, double idleSeconds, Supplier<List<IdleAttractDemoOverlay.Slide>> source)` | Erzeugt den Attract-Modus. | `screens`: Screen-Stapel<br>`idleSeconds`: Ruhezeit bis zum Einblenden, größer als null<br>`source`: Folien, bei jedem Einblenden neu gefragt | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String currentText()` | Zeile der sichtbaren Folie. | – | Text | – |
| `boolean activity(InputManager input)` | Prüft die Eingaben eines Frames; vor `ScreenManager#update` aufrufen, solange sie noch vorliegen. | `input`: Eingaben | ob sich etwas gerührt hat | – |
| `void advance(double dt, boolean active, boolean mainMenu)` | Führt die Ruhezeit; nach `ScreenManager#update` aufrufen. | `dt`: Sekunden<br>`active`: Ergebnis von `activity`<br>`mainMenu`: ob gerade das Hauptmenü ohne Untermenü offen ist | – | – |

## `IdleAttractDemoOverlay.Slide`

```text
static final record IdleAttractDemoOverlay.Slide
```

Eine Folie.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `image` | `String` | Bildpfad oder leer |
| `text` | `String` | Zeile darunter oder leer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Slide(String image, String text)` | – | `image`<br>`text` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String image()` | – | – | – | – |
| `String text()` | – | – | – | – |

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

## `InGameBugReportModal`

```text
final class InGameBugReportModal extends Screen
```

Fehlerbericht im Spiel (`#1986`): Bildschirmfoto mit Schwärzungs-Pinsel, Kommentar, aktuelle Dialogzeile und Spielzustand als ZIP im Speicherordner. Es wird nichts verschickt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"bug_report"` | Screen-Name. |
| `BRUSH_RADIUS` | `int` | `24` | Radius des Pinsels in Bildpixeln. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InGameBugReportModal(ScreenManager screens, Path directory)` | Erzeugt das Modal. | `screens`: Screen-Stapel<br>`directory`: Zielordner der Berichte | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void open(int shotWidth, int shotHeight, byte[] rgba, String dialogueLine, Map<String, ?> variables)` | Öffnet das Modal mit dem Stand im Moment des Aufrufs. | `shotWidth`: Breite des Bildschirmfotos<br>`shotHeight`: Höhe<br>`rgba`: Pixel, oberste Zeile zuerst<br>`dialogueLine`: aktuelle Dialogzeile<br>`variables`: Spielzustand | – | – |
| `TextInput comment()` | Kommentarfeld. | – | Feld | – |
| `void redact(Vec2f from, Vec2f to)` | Schwärzt entlang einer Strecke in Bildkoordinaten. | `from`: Anfang<br>`to`: Ende | – | – |
| `Path saveReport()` | Schreibt den Bericht. | – | ZIP-Datei | `UncheckedIOException`: wenn er nicht geschrieben werden kann |
| `void onHide()` | – | – | – | – |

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

## `LocaleOpticalScaleTable`

```text
final class LocaleOpticalScaleTable
```

Schriftfaktor je Sprache (`#1980`). CJK-Zeichen füllen das Geviert und wirken größer als lateinische Buchstaben gleicher Punktgröße, arabische kleiner. Die Werte sind Schätzungen, nicht an mitgelieferten Schriften gemessen; Projekte überschreiben sie mit `set(String, float)`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LocaleOpticalScaleTable()` | Erzeugt die Tabelle mit den Vorgaben. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void set(String language, float factor)` | Setzt den Faktor einer Sprache. | `language`: Sprachname oder Kürzel<br>`factor`: Faktor (`> 0`) | – | – |
| `float factorFor(String language)` | Faktor einer Sprache. | `language`: Sprachname oder Kürzel | Faktor, `1` für nicht genannte Sprachen | – |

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

## `LottieUiNode`

```text
class LottieUiNode extends UiNode implements AutoCloseable
```

Spielt eine Lottie-/Bodymovin-JSON-Animation als Vektorpfade ab (`#1936`), eingepasst in die Knotengrenzen und in Schleife. Teilmenge: Shape-Ebenen mit Elternebene, Gruppen, Rechteck, Ellipse, Pfad, einfarbige Füllung und Kontur, Transformationen und Keyframes mit Bézier-Tempo oder Halten. Nicht unterstützt und nur in `ignored` vermerkt: andere Ebenenarten (Bild, Text, Vorkomposition), Verläufe, Trim-Paths, Masken, Mattes, Effekte, Expressions und getrennte X/Y-Positionen. Gruppendeckkraft gilt je Form, nicht für die Gruppe als Bild.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LottieUiNode(String json)` | Liest eine Animation. | `json`: Lottie-JSON | `IllegalArgumentException`: wenn Größe, Bildrate, Dauer oder Ebenen fehlen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float frame()` | Aktuelles Bild der Animation. | – | Frame-Nummer | – |
| `Set<String> ignored()` | Beim Zeichnen übergangene Bestandteile. | – | Kennungen wie `layer:5` oder `shape:gf` | – |
| `void update(double dt)` | – | `dt` | – | – |
| `void close()` | – | – | – | – |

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
| `void addMenuEntry(String label, Runnable action)` | Hängt einen Menüpunkt vor „Quit“ an. | `label`: Beschriftung<br>`action`: Aktion | – | – |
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

## `MathExpressionSpinBox`

```text
final class MathExpressionSpinBox extends TextInput
```

Numerisches Eingabefeld, das beim Bestätigen Rechenausdrücke wie `1920/2` oder `(100+50)/2` auswertet (`#1959`). Pfeil hoch und runter ändern den Wert um eine Schrittweite. Ungültige Eingaben stellen den bisherigen Wert wieder her.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MathExpressionSpinBox(float value, float min, float max, Consumer<Float> onCommit)` | Erzeugt das Feld. | `value`: Startwert<br>`min`: Untergrenze<br>`max`: Obergrenze<br>`onCommit`: Empfänger des bestätigten Werts (darf `null` sein) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float getValue()` | Gebundener Wert. | – | Wert | – |
| `void setValue(float newValue)` | Setzt Wert und Anzeige ohne Rückruf. | `newValue`: Wert, wird auf die Grenzen geklemmt | – | – |
| `void setStep(float newStep)` | Schrittweite der Pfeiltasten. | `newStep`: Schritt | – | – |
| `boolean commit()` | Wertet den Text aus und übernimmt das Ergebnis. | – | `false`, wenn der Ausdruck ungültig war | – |

## `MinigameOverlayContainer`

```text
final class MinigameOverlayContainer extends Screen
```

Abgeschottete Fläche für eingebettete Minispiele (`#1983`). Solange eines läuft, ist sie modal, der Dialog steht, und Tasten und Klicks erreichen nur die hier angemeldeten Empfänger. `finish()`, Escape (`abort()`) und jedes Ausblenden räumen alle Empfänger und Aufräum-Aufgaben ab.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"minigame"` | Screen-Name. |
| `AREA` | `Rect2f` | – | Zeichenfläche innerhalb der Leinwand. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MinigameOverlayContainer(ScreenManager screens, Runnable pause, Runnable resume)` | Erzeugt die Fläche. | `screens`: Screen-Stapel<br>`pause`: hält den Dialog an<br>`resume`: lässt ihn weiterlaufen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void start(MinigameOverlayContainer.Minigame next)` | Startet ein Minispiel. | `next`: Minispiel | – | `IllegalStateException`: wenn schon eines läuft |
| `void onKey(IntConsumer listener)` | Tastendrücke empfangen. | `listener`: Empfänger des GLFW-Codes | – | – |
| `void onClick(BiConsumer<Float, Float> listener)` | Linksklicks auf die Fläche empfangen. | `listener`: Empfänger der Koordinaten | – | – |
| `void addCleanup(Runnable cleanup)` | Aufgabe für das Ende, z. B. um einen Empfänger bei einem anderen Dienst abzumelden. | `cleanup`: Aufgabe | – | – |
| `void finish()` | Beendet das Minispiel nach Abschluss. | – | – | – |
| `void abort()` | Bricht das Minispiel ab. | – | – | – |
| `boolean running()` | Ob ein Minispiel läuft. | – | ob eines läuft | – |
| `int listenerCount()` | Zahl der angemeldeten Empfänger und Aufgaben. | – | Zahl | – |
| `void onHide()` | – | – | – | – |
| `void update(double dt)` | – | `dt` | – | – |
| `boolean triggerKeyBindings(int key, int mods)` | – | `key`<br>`mods` | – | – |

## `MinigameOverlayContainer.Minigame`

```text
static interface MinigameOverlayContainer.Minigame
```

Ein Minispiel.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void start(MinigameOverlayContainer sandbox)` | Meldet Empfänger an. | `sandbox`: Fläche | – | – |
| `void update(double dt)` | Ein Zeitschritt. | `dt`: Sekunden | – | – |
| `void draw(RenderPipeline2D pipeline, FontManager fonts, TextureManager textures)` | Zeichnet in `MinigameOverlayContainer#AREA`. | `pipeline`: Pipeline<br>`fonts`: Schriften<br>`textures`: Texturen | – | – |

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

## `ModLoadOrderScreen`

```text
final class ModLoadOrderScreen extends Screen
```

Mod-Manager (`#1984`): Umschalter, Reihenfolge per Ziehen, Warnung bei fehlenden Abhängigkeiten und Dateikonflikt-Marken. Erst „Anwenden“ schreibt in die `ModLibrary`. Zeilen heißen `mod-row-<id>`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"mod_load_order"` | Screen-Name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ModLoadOrderScreen(ModLibrary library, ScreenManager screens)` | Erzeugt den Screen. | `library`: installierte Mods<br>`screens`: Screen-Stapel | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onShow()` | – | – | – | – |
| `List<String> order()` | Reihenfolge der Arbeitskopie. | – | Mod-IDs, niedrigste Ebene zuerst | – |
| `UiNode row(String id)` | Zeile eines Mods. | `id`: Mod-ID | Zeile oder `null` | – |
| `TextButton applyButton()` | Anwenden-Knopf. | – | Knopf | – |
| `void toggle(String id)` | Schaltet einen Mod in der Arbeitskopie um. | `id`: Mod-ID | – | – |
| `void move(String id, int to)` | Verschiebt einen Mod. | `id`: Mod-ID<br>`to`: neue Position | – | – |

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
| `MultiMonitorWindowManager(NativeWindowBackend backend, long primaryWindow)` | Verwaltet Panel-Fenster zu einem schon vorhandenen Hauptfenster; es wird von `dispose()` nicht geschlossen (`#1920`). | `backend`: Fenster-Backend<br>`primaryWindow`: Handle des Hauptfensters | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void shareTexture(String key, int name)` | Macht eine im Hauptkontext angelegte Textur für die Panel-Fenster unter `key` zeichenbar. | `key`: Schlüssel<br>`name`: GL-Name | – | – |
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
| `NativeWindowBackend.Input input(long window)` | Liest die Eingaben eines Fensters. | `window`: Handle | Eingaben | – |

## `NativeWindowBackend.Input`

```text
static final record NativeWindowBackend.Input
```

Eingaben eines Fensters seit der letzten Abfrage.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | Zeiger X in Framebuffer-Pixeln |
| `y` | `double` | Zeiger Y |
| `down` | `boolean` | linke Maustaste gedrückt |
| `scroll` | `double` | Radweg |
| `keys` | `List<Integer>` | gedrückte Tasten (GLFW-Codes) |
| `typed` | `String` | getippte Zeichen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Input(double x, double y, boolean down, double scroll, List<Integer> keys, String typed)` | – | `x`<br>`y`<br>`down`<br>`scroll`<br>`keys`<br>`typed` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `boolean down()` | – | – | – | – |
| `double scroll()` | – | – | – | – |
| `List<Integer> keys()` | – | – | – | – |
| `String typed()` | – | – | – | – |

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
