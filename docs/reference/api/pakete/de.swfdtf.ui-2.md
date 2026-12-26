# `de.swfdtf.ui`: CssExpression bis Hotbar

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `CssExpression`

```text
final class CssExpression
```

Vorkompilierter CSS-Wertausdruck (`#1855`) mit `calc()`, `clamp()`, `min()`, `max()`, den Grundrechenarten und den Einheiten `%`, `dp`, `px`, `vw`, `vh` und `rem`. `parse(String)` baut den Syntaxbaum einmal, `evaluate` liest keinen Text mehr.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `REM` | `float` | `16.0` | Pixel je `rem`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isDynamic(String value)` | Liefert, ob der Wert ein Ausdruck oder eine Länge mit Einheit ist. | `value`: Rohwert (darf `null` sein) | `true`, wenn `parse(String)` zuständig ist | – |
| `static CssExpression parse(String text)` | Übersetzt einen Ausdruck. | `text`: Ausdruck, z. B. `clamp(280dp, 35vw, 560dp)` | Syntaxbaum | `IllegalArgumentException`: bei Syntaxfehlern |
| `float evaluate(CssExpression.Context context)` | Wertet den Baum aus. | `context`: Bezugsgrößen | Länge in logischen Pixeln, mindestens `0` | – |
| `String toString()` | – | – | – | – |

## `CssExpression.Context`

```text
static final record CssExpression.Context
```

Bezugsgrößen der Auswertung in logischen Pixeln; `dp` und `px` sind logische Pixel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `percentBase` | `float` | Bezug für `%` |
| `viewWidth` | `float` | Bezug für `vw` |
| `viewHeight` | `float` | Bezug für `vh` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Context(float percentBase, float viewWidth, float viewHeight)` | – | `percentBase`<br>`viewWidth`<br>`viewHeight` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float percentBase()` | – | – | – | – |
| `float viewWidth()` | – | – | – | – |
| `float viewHeight()` | – | – | – | – |

## `CssGridBox`

```text
class CssGridBox extends UiNode
```

CSS-Grid-Container (`#1823`, `.vjava`-Schlüsselwort `cssgrid`), der seine sichtbaren Kinder über `GridLayoutSolver` in benannte Bereiche, Linien-Spans oder per Auto-Platzierung legt. Die Inhaltsgröße eines Kindes stammt aus seiner bevorzugten Größe bzw. `measure(0, 0)`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CssGridBox()` | Erzeugt einen leeren Grid-Container (eine `auto`-Spalte). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `GridLayoutSolver.Template getTemplate()` | Liefert die veränderbare Grid-Vorlage. | – | Vorlage | – |
| `GridLayoutSolver.Item placement(UiNode child)` | Liefert (und erzeugt bei Bedarf) die Platzierung eines Kindes. | `child`: Kind | veränderbare Platzierung | – |
| `GridLayoutSolver.Result getLastResult()` | Liefert das Ergebnis des letzten Layout-Laufs. | – | Ergebnis oder `null` | – |
| `boolean removeChild(UiNode child)` | – | `child` | – | – |
| `void clearChildren()` | – | – | – | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |

## `CsvTableEditor`

```text
class CsvTableEditor extends DataTableWidget
```

Tabellen-Editor im Studio über `CsvTableModel` (`#1350`): Klick wählt eine Zelle, Tippen ersetzt ihren Inhalt, Enter übernimmt, Escape verwirft. Ungültige Zellen sind rot hinterlegt; Sortieren über die Kopfzeile.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CsvTableEditor(CsvTableModel data)` | Erzeugt den Editor. | `data`: Tabelle | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void beginEdit(int row, int column)` | Beginnt die Bearbeitung einer Zelle. | `row`: Modell-Zeile<br>`column`: Spalte | – | – |
| `void commit()` | Übernimmt die laufende Eingabe in das Modell. | – | – | – |
| `boolean save()` | Übernimmt die Eingabe und speichert. | – | `false`, wenn ungültige Zellen das Speichern verhindern | – |

## `CsvTableModel`

```text
final class CsvTableModel implements DataTableWidget.Model
```

Typisierte CSV-Tabelle (RFC 4180) für Item-, Quest- und Statistik-Daten (`#1350`). Ungültige Eingaben bleiben sichtbar in der Zelle, `save()` schreibt dann nichts.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CsvTableModel load(Path file, List<CsvTableModel.CellType> types)` | Lädt eine CSV-Datei mit Kopfzeile. | `file`: Datei (UTF-8)<br>`types`: Typ je Spalte; fehlende Spalten gelten als `CellType#TEXT` | Modell | `IOException`: bei Lesefehlern oder leerer Datei |
| `List<String> header()` | Liefert die Spaltennamen. | – | Kopfzeile | – |
| `CsvTableModel.CellType type(int column)` | Liefert den Spaltentyp. | `column`: Spalte | Typ | – |
| `int rowCount()` | – | – | – | – |
| `double number(int row, int column)` | – | `row`<br>`column` | – | – |
| `String text(int row, int column)` | – | `row`<br>`column` | – | – |
| `void set(int row, int column, String value)` | Setzt den Rohtext einer Zelle. | `row`: Zeile<br>`column`: Spalte<br>`value`: Eingabe | – | – |
| `boolean isValid(int row, int column)` | Prüft eine Zelle gegen ihren Spaltentyp. | `row`: Zeile<br>`column`: Spalte | `true`, wenn der Wert gültig ist | – |
| `boolean isValid()` | Liefert, ob alle Zellen gültig sind. | – | `true`, wenn gespeichert werden darf | – |
| `void onSaved(Consumer<Path> listener)` | Registriert den Empfänger für erfolgreiche Speicherungen (Live-Reload in Fenster B). | `listener`: erhält den geschriebenen Pfad | – | – |
| `boolean save()` | Schreibt die Tabelle atomar, sofern alle Zellen gültig sind. | – | `false`, wenn ungültige Zellen das Speichern verhindern | `UncheckedIOException`: bei Schreibfehlern |

## `CsvTableModel.CellType`

```text
static final enum CsvTableModel.CellType
```

Spaltentyp.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TEXT` | Beliebiger Text. |
| `INTEGER` | Ganzzahl im 64-Bit-Bereich. |
| `DECIMAL` | Endliche Dezimalzahl mit Punkt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CsvTableModel.CellType[] values()` | – | – | – | – |
| `static CsvTableModel.CellType valueOf(String name)` | – | `name` | – | – |

## `CustomDisplayableWidget`

```text
class CustomDisplayableWidget extends UiNode
```

UI widget wrapping any `CustomDisplayable` (such as `de.swfdtf.graphics.LayeredImage` or `de.swfdtf.graphics.ParticleSystem`) inside declarative UI layouts.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CustomDisplayableWidget(CustomDisplayable displayable)` | Creates a widget wrapping the given `CustomDisplayable`. | `displayable`: custom displayable instance (nullable) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `CustomDisplayable getDisplayable()` | Returns wrapped `CustomDisplayable`, or `null`. | – | wrapped `CustomDisplayable`, or `null` | – |
| `CustomDisplayableWidget setDisplayable(CustomDisplayable displayable)` | Replaces the wrapped `CustomDisplayable`. | `displayable`: custom displayable instance (nullable) | `this` | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |
| `void update(double dt)` | – | `dt` | – | – |

## `DataTableWidget`

```text
class DataTableWidget extends UiNode
```

Sortierbare Multi-Spalten-Datentabelle mit feststehender Kopfzeile, ziehbaren Spaltenbreiten und Bereichs-Selektion auf Basis von `VirtualScrollView` (`#1840`). Klick auf eine Kopfzelle sortiert nach dieser Spalte (erneut: Richtung umkehren), `Shift+Klick` ergänzt eine nachrangige Sortierspalte. Sortiert wird stabil per TimSort (`Arrays#sort(Object[], Comparator)`). Zeilen: Klick wählt, `Shift+Klick` wählt den Bereich ab dem Anker, `Strg+Klick` schaltet um.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DataTableWidget(DataTableWidget.Model model, List<DataTableWidget.Column> columns)` | Erzeugt die Tabelle in Modellreihenfolge. | `model`: Datenquelle<br>`columns`: Spalten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void notifyDataChanged()` | Liest die Daten neu ein; Selektion wird verworfen, die Sortierung neu angewendet. | – | – | – |
| `void sortBy(List<DataTableWidget.SortKey> keys)` | Sortiert nach den Schlüsseln in Rangfolge; leere Liste stellt die Modellreihenfolge her. | `keys`: Sortierschlüssel | – | – |
| `List<DataTableWidget.SortKey> getSortKeys()` | Liefert die aktiven Sortierschlüssel. | – | Schlüssel in Rangfolge | – |
| `int modelRowAt(int viewRow)` | Liefert die Modell-Zeile an einer Anzeigeposition. | `viewRow`: Anzeigeposition | Modell-Zeile | – |
| `List<Integer> getSelectedModelRows()` | Liefert die selektierten Modell-Zeilen. | – | aufsteigende Indizes | – |
| `float getColumnWidth(int column)` | Liefert die aktuelle Breite einer Spalte. | `column`: Spalte | Breite | – |
| `VirtualScrollView getBody()` | Liefert den virtualisierten Zeilenbereich. | – | Scroll-Ansicht | – |
| `Rect2f getHeaderBounds()` | Liefert den Bereich der feststehenden Kopfzeile. | – | Rechteck | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |
| `void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, double elapsedSeconds)` | – | `pipeline`<br>`fontManager`<br>`textureManager`<br>`elapsedSeconds` | – | – |

## `DataTableWidget.Column`

```text
static final record DataTableWidget.Column
```

Spaltendefinition.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `title` | `String` | Kopftext |
| `type` | `DataTableWidget.ColumnType` | Datentyp |
| `width` | `float` | Anfangsbreite |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Column(String title, DataTableWidget.ColumnType type, float width)` | Prüft Pflichtfelder. | `title`<br>`type`<br>`width` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String title()` | – | – | – | – |
| `DataTableWidget.ColumnType type()` | – | – | – | – |
| `float width()` | – | – | – | – |

## `DataTableWidget.ColumnType`

```text
static final enum DataTableWidget.ColumnType
```

Datentyp einer Spalte.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NUMBER` | Numerisch sortiert. |
| `TEXT` | Lexikografisch sortiert. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DataTableWidget.ColumnType[] values()` | – | – | – | – |
| `static DataTableWidget.ColumnType valueOf(String name)` | – | `name` | – | – |

## `DataTableWidget.Model`

```text
static interface DataTableWidget.Model
```

Datenquelle in Modell-Zeilenreihenfolge.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int rowCount()` | Liefert die Zeilenanzahl. | – | Anzahl | – |
| `double number(int row, int column)` | Liefert den Zahlenwert einer `ColumnType#NUMBER`-Zelle. | `row`: Modell-Zeile<br>`column`: Spalte | Wert | – |
| `String text(int row, int column)` | Liefert den Text einer `ColumnType#TEXT`-Zelle. | `row`: Modell-Zeile<br>`column`: Spalte | Text | – |

## `DataTableWidget.SortKey`

```text
static final record DataTableWidget.SortKey
```

Sortierschlüssel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `column` | `int` | Spalte |
| `ascending` | `boolean` | Richtung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SortKey(int column, boolean ascending)` | – | `column`<br>`ascending` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int column()` | – | – | – | – |
| `boolean ascending()` | – | – | – | – |

## `DelayedTrailResourceBar`

```text
final class DelayedTrailResourceBar extends UiNode
```

Statusbalken (HP, Ausdauer, Mana) mit verzögerter Schadens-Spur und Heilungsvorschau (`#1871`). Jeder Treffer lässt die Spur stehen und startet die Haltezeit neu; danach läuft sie gleichmäßig zum Wert. Die Spur springt nie zurück.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `HOLD_SECONDS` | `double` | `0.5` | Haltezeit der Spur nach einem Treffer in Sekunden. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DelayedTrailResourceBar(double max)` | Erzeugt einen vollen Balken. | `max`: Höchstwert (`> 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setColors(String fill, String ghost)` | Setzt Füll- und Spurfarbe. | `fill`: Füllfarbe<br>`ghost`: Spurfarbe (weiß oder rot) | – | – |
| `void setValue(double next)` | Setzt den Wert (Treffer oder Heilung). | `next`: neuer Wert, wird auf `[0, max]` begrenzt | – | – |
| `void setHealPreview(double amount)` | Zeigt, wie weit eine Heilung reichen würde. | `amount`: Heilmenge (`0` = aus) | – | – |
| `double value()` | Aktueller Wert. | – | Wert | – |
| `double trail()` | Wert am Ende der Spur. | – | Spur | – |
| `double previewEnd()` | Ende des Vorschausegments. | – | Wert plus Vorschau, höchstens `max` | – |
| `void update(double dt)` | – | `dt` | – | – |

## `DetachedWindowManager`

```text
final class DetachedWindowManager
```

Ausdocken von Studio-Panels in eigene GLFW-Fenster auf einem zweiten Monitor (`#1920`), aufbauend auf `MultiMonitorWindowManager` (geteilter GPU-Kontext). Schließt der Nutzer ein solches Fenster, wandert das Panel beim nächsten `poll()` an seinen Ursprungsplatz zurück.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DetachedWindowManager(NativeWindowBackend backend, MultiMonitorWindowManager windows, DockLayoutEngine dock)` | Erzeugt den Manager. | `backend`: Fenster-Backend<br>`windows`: Fensterverwaltung (dasselbe Backend)<br>`dock`: Docking-Baum des Haupt-Containers | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean dragOut(String panelId, int x, int y, int mainX, int mainY, int mainW, int mainH)` | Zieht ein Panel heraus: Liegt der Loslasspunkt außerhalb des Hauptfensters, entsteht dort ein eigenes Fenster. | `panelId`: Panel<br>`x`: Bildschirm-X beim Loslassen<br>`y`: Bildschirm-Y<br>`mainX`: Hauptfenster X<br>`mainY`: Hauptfenster Y<br>`mainW`: Hauptfenster Breite<br>`mainH`: Hauptfenster Höhe | `true`, wenn abgedockt wurde | – |
| `List<String> poll()` | Dockt alle Panels zurück, deren Fenster geschlossen werden sollen. | – | zurückgedockte Panel-IDs | – |

## `DirectionalAudioRadarHud`

```text
final class DirectionalAudioRadarHud extends UiNode
```

Richtungs-Audio-Radar für gehörlose Spieler (`#1879`). Liest Hörer und verfolgte OpenAL-Quellen des aktuellen Kontexts und zeichnet je spielender Quelle einen farb- und iconcodierten Bogen, dessen Mitte genau in der Richtung der Quelle liegt (nicht auf feste Sektoren gerundet).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DirectionalAudioRadarHud()` | Erzeugt das Widget ohne Inhalt. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void track(int source, DirectionalAudioRadarHud.Category category)` | Verfolgt eine Quelle. | `source`: OpenAL-Quellname<br>`category`: Art | – | – |
| `void untrack(int source)` | Beendet das Verfolgen. | `source`: OpenAL-Quellname | – | – |
| `static float bearing(Vector3f offset, Vector3f forward, Vector3f up)` | Richtung einer Position relativ zum Hörer in seiner Blickebene. | `offset`: Quelle minus Hörer<br>`forward`: Blickrichtung<br>`up`: Oben-Vektor | Grad in `(-180, 180]`, rechts positiv | – |
| `void sampleOpenAl()` | Liest Hörer und Quellen aus dem aktuellen OpenAL-Kontext. | – | – | – |
| `List<DirectionalAudioRadarHud.Blip> blips()` | Zuletzt gelesene Quellen. | – | Anzeigen | – |
| `void show(List<DirectionalAudioRadarHud.Blip> next)` | Setzt Anzeigen direkt (ohne OpenAL, z. B. Vorschau). | `next`: Anzeigen | – | – |

## `DirectionalAudioRadarHud.Blip`

```text
static final record DirectionalAudioRadarHud.Blip
```

Angezeigte Quelle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `source` | `int` | OpenAL-Quelle |
| `category` | `DirectionalAudioRadarHud.Category` | Art |
| `bearingDegrees` | `float` | Richtung im Uhrzeigersinn, `0` = vorn |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Blip(int source, DirectionalAudioRadarHud.Category category, float bearingDegrees)` | – | `source`<br>`category`<br>`bearingDegrees` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int source()` | – | – | – | – |
| `DirectionalAudioRadarHud.Category category()` | – | – | – | – |
| `float bearingDegrees()` | – | – | – | – |

## `DirectionalAudioRadarHud.Category`

```text
static final enum DirectionalAudioRadarHud.Category
```

Geräuschart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FOOTSTEPS` | Schritte (Icon: zwei Punkte). |
| `ALARM` | Alarm (Icon: Ausrufezeichen). |
| `DOOR` | Tür (Icon: Rahmen). |
| `SPEECH` | Sprache (Icon: drei Balken). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DirectionalAudioRadarHud.Category[] values()` | – | – | – | – |
| `static DirectionalAudioRadarHud.Category valueOf(String name)` | – | `name` | – | – |
| `String colorHex()` | Farbcode. | – | Hex-Farbe | – |

## `DisplayScaleContext`

```text
final class DisplayScaleContext
```

HiDPI-Skalierung mit Pixel-Snapping (`#1828`): rundet Layout-Kanten und Strichstärken (logische Einheiten) auf physische Pixelgrenzen. Verwendung auf dem Render-Thread: `configure(RenderPipeline2D)` vor `pipeline.init`, damit die Zeichenfläche in physischer Auflösung entsteht, und je Frame `try (var s = context.activate()) { … }`. Solange ein Kontext aktiv ist, zeichnet `UiNode` eckige Rahmen (Eckradius 0) als vier harte Rechtecke statt über den weichgezeichneten Rundrechteck-Shader. Abgerundete Rahmen bleiben absichtlich geglättet.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DisplayScaleContext of(float scale)` | Kontext für eine feste Skalierung. | `scale`: 1,0 = 100 % | Kontext | – |
| `static DisplayScaleContext fromWindow(long window)` | Liest die Content-Skalierung eines Fensters per `glfwGetWindowContentScale` (maßgeblich ist der größere der beiden Achsenwerte). | `window`: GLFW-Fensterhandle | Kontext | – |
| `float scale()` | Skalierung. | – | physische Pixel je logischer Einheit | – |
| `float snap(float logical)` | Rundet eine Koordinate auf die nächste physische Pixelgrenze. | `logical`: logische Koordinate | logische Koordinate auf Pixelgrenze | – |
| `Rect2f snap(Rect2f rect)` | Rundet alle vier Kanten (nicht Position und Größe getrennt, damit Nachbarn bündig bleiben). | `rect`: logisches Rechteck | gesnapptes Rechteck | – |
| `float strokeWidth(float logical)` | Strichstärke als ganze Zahl physischer Pixel (mindestens eines, wenn überhaupt ein Strich verlangt ist). | `logical`: logische Stärke | logische Stärke auf Pixelraster, 0 für keinen Strich | – |
| `void configure(RenderPipeline2D pipeline)` | Richtet die Pipeline auf physische Auflösung ein (vor `init` aufrufen). | `pipeline`: Pipeline | – | – |
| `DisplayScaleContext.Activation activate()` | Aktiviert den Kontext bis zum Schließen der Aktivierung. | – | Aktivierung | – |

## `DisplayScaleContext.Activation`

```text
static interface DisplayScaleContext.Activation extends AutoCloseable
```

Rücknahme einer Aktivierung.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void close()` | – | – | – | – |

## `DockLayoutEngine`

```text
final class DockLayoutEngine
```

Rekursive Binary-Space-Partitioning-Layout-Engine für das Studio-Docking (`#1222`). Der Baum besteht aus `SplitNode`s (genau zwei Kinder, stufenloses Verhältnis) und `TabWellNode`s. `layout(int, int)` verteilt ganzzahlige Pixel deterministisch: Jede Teilung zieht zuerst die Splitter-Dicke ab, rundet den Anteil des ersten Kindes, klemmt ihn auf die Mindestgrößen beider Teilbäume und gibt dem zweiten Kind exakt den Rest. Damit überdecken Tab-Container und Splitter-Griffe die Fläche lückenlos und überlappungsfrei. Verhältnisse werden als `double` gespeichert und verlustfrei als JSON serialisiert, so dass ein wiederhergestellter Baum bei gleicher Fenstergröße pixelgenau dasselbe Layout ergibt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_SPLITTER_THICKNESS` | `int` | `4` | Standarddicke der Splitter-Griffe in Pixeln. |
| `FORMAT_VERSION` | `int` | `1` | Aktuelle Version des JSON-Formats. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DockLayoutEngine(DockNode root)` | Erzeugt eine Engine mit Standard-Splitter-Dicke. | `root`: Wurzelknoten | – |
| `DockLayoutEngine(DockNode root, int splitterThickness)` | Erzeugt eine Engine. | `root`: Wurzelknoten<br>`splitterThickness`: Splitter-Dicke (`>= 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `DockNode root()` | Liefert die Wurzel. | – | Wurzel | – |
| `int splitterThickness()` | Liefert die Splitter-Dicke. | – | Dicke in Pixeln | – |
| `Optional<DockLayoutEngine.Layout> lastLayout()` | Liefert das zuletzt berechnete Layout. | – | Layout oder leer vor dem ersten Durchlauf | – |
| `DockLayoutEngine.Layout layout(int width, int height)` | Berechnet das Layout für eine Fenstergröße (Resize-Ereignis). | `width`: Breite in Pixeln (`>= 0`)<br>`height`: Höhe in Pixeln (`>= 0`) | Layout | – |
| `Optional<String> hitTestSplitter(int x, int y)` | Sucht den Splitter-Griff unter einem Punkt des letzten Layouts. | `x`: X<br>`y`: Y | Split-ID oder leer | – |
| `double dragSplitter(String splitId, double deltaPx)` | Verschiebt einen Splitter-Griff stufenlos um `deltaPx` (bezogen auf das letzte Layout) und klemmt auf die Mindestgrößen. | `splitId`: Split-ID<br>`deltaPx`: Verschiebung in Pixeln (positiv = nach rechts/unten) | neues Verhältnis | – |
| `Optional<DockNode> find(String id)` | Sucht einen Knoten per ID. | `id`: Knoten-ID | Knoten oder leer | – |
| `Optional<TabWellNode> wellOf(String panelId)` | Sucht den Tab-Container, der ein Panel enthält. | `panelId`: Panel-ID | Container oder leer | – |
| `String dock(String panelId, String targetWellId, DockLayoutEngine.DockSide side)` | Dockt ein Panel relativ zu einem Tab-Container an. Bei `DockSide#CENTER` wird es Reiter; sonst wird der Ziel-Container durch eine neue Teilung (Verhältnis 0,5) ersetzt. Ein bereits angedocktes Panel wird vorher entfernt. | `panelId`: Panel-ID<br>`targetWellId`: Ziel-Container<br>`side`: Seite | ID des Containers, der das Panel nun enthält | – |
| `String dock(String panelId, String targetWellId, DockLayoutEngine.DockSide side, double ratio)` | Wie `dock(String, String, DockSide)`, aber mit vorgegebenem Teilungsverhältnis (`#1230`). | `panelId`: Panel-ID<br>`targetWellId`: Ziel-Container<br>`side`: Seite<br>`ratio`: Anteil des ersten (linken bzw. oberen) Kindes einer neuen Teilung | ID des Containers, der das Panel nun enthält | – |
| `boolean removePanel(String panelId)` | Entfernt ein Panel; leere Tab-Container werden samt ihrer Teilung eingeklappt (das Geschwister rückt nach). Der letzte verbliebene Container bleibt auch leer erhalten. | `panelId`: Panel-ID | `true`, falls das Panel angedockt war | – |
| `String toJson()` | Serialisiert den Baum als JSON. | – | JSON-Text | – |
| `static DockLayoutEngine fromJson(String json)` | Stellt eine Engine aus JSON wieder her. | `json`: JSON-Text aus `toJson()` | Engine | `IllegalArgumentException`: bei ungültigem Format |

## `DockLayoutEngine.DockSide`

```text
static final enum DockLayoutEngine.DockSide
```

Seite, an die ein Panel relativ zu einem Tab-Container angedockt wird.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CENTER` | Als zusätzlicher Reiter im Ziel-Container. |
| `LEFT` | Links neben dem Ziel. |
| `RIGHT` | Rechts neben dem Ziel. |
| `TOP` | Über dem Ziel. |
| `BOTTOM` | Unter dem Ziel. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DockLayoutEngine.DockSide[] values()` | – | – | – | – |
| `static DockLayoutEngine.DockSide valueOf(String name)` | – | `name` | – | – |

## `DockLayoutEngine.Layout`

```text
static final record DockLayoutEngine.Layout
```

Ergebnis eines Layout-Durchlaufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Gesamtbreite |
| `height` | `int` | Gesamthöhe |
| `wells` | `Map<String, DockLayoutEngine.PixelRect>` | Rechteck je Tab-Container-ID (Baumreihenfolge) |
| `splitters` | `Map<String, DockLayoutEngine.PixelRect>` | Griff-Rechteck je Split-ID |
| `splits` | `Map<String, DockLayoutEngine.PixelRect>` | Gesamtrechteck je Split-ID |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Layout(int width, int height, Map<String, DockLayoutEngine.PixelRect> wells, Map<String, DockLayoutEngine.PixelRect> splitters, Map<String, DockLayoutEngine.PixelRect> splits)` | Kopiert die Tabellen unveränderlich. | `width`<br>`height`<br>`wells`<br>`splitters`<br>`splits` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `Map<String, DockLayoutEngine.PixelRect> wells()` | – | – | – | – |
| `Map<String, DockLayoutEngine.PixelRect> splitters()` | – | – | – | – |
| `Map<String, DockLayoutEngine.PixelRect> splits()` | – | – | – | – |

## `DockLayoutEngine.PixelRect`

```text
static final record DockLayoutEngine.PixelRect
```

Ganzzahliges Pixelrechteck (halboffen: `[x, x+width) × [y, y+height)`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `int` | linke Kante |
| `y` | `int` | obere Kante |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PixelRect(int x, int y, int width, int height)` | – | `x`<br>`y`<br>`width`<br>`height` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean overlaps(DockLayoutEngine.PixelRect o)` | Prüft, ob sich zwei Rechtecke mit positiver Fläche überschneiden. | `o`: anderes Rechteck | `true` bei Überlappung | – |
| `boolean contains(int px, int py)` | Prüft, ob ein Punkt im Rechteck liegt. | `px`: X<br>`py`: Y | `true`, falls enthalten | – |
| `long area()` | Liefert die Fläche. | – | Fläche in Pixeln | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |

## `DockLayoutManager`

```text
final class DockLayoutManager
```

Dockbares Mehrfenster-Layout (`#1889`): Werkzeugfenster an Nord/Süd/Ost/West oder als Tab-Gruppe, gespeichert als JSON. Fassade über `DockLayoutEngine`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DockLayoutManager(String centerPanelId)` | Erzeugt ein Layout mit einem Mittel-Panel. | `centerPanelId`: Panel der Mittelfläche | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void dock(String panelId, String anchorPanelId, DockLayoutManager.Zone zone, double share)` | Dockt ein Panel an eine Seite eines anderen Panels. | `panelId`: anzudockendes Panel<br>`anchorPanelId`: bereits angedocktes Bezugspanel<br>`zone`: Seite<br>`share`: Flächenanteil des neuen Panels (0..1) | – | – |
| `void dockAsTab(String panelId, String anchorPanelId)` | Legt ein Panel als Reiter in die Gruppe eines anderen. | `panelId`: Panel<br>`anchorPanelId`: Bezugspanel | – | – |
| `DockLayoutEngine engine()` | Zugrunde liegender Docking-Baum (Layout, Splitter, Entfernen). | – | Engine | – |
| `void save(Path file)` | Speichert die Geometrie als JSON. | `file`: Zieldatei | – | `UncheckedIOException`: bei Schreibfehlern |
| `static DockLayoutManager load(Path file)` | Stellt ein gespeichertes Layout wieder her. | `file`: Quelldatei | Layout | `UncheckedIOException`: bei Lesefehlern |

## `DockLayoutManager.Zone`

```text
static final enum DockLayoutManager.Zone
```

Andockzone relativ zur Mittelfläche.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NORTH` | Oben. |
| `SOUTH` | Unten. |
| `EAST` | Rechts. |
| `WEST` | Links. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DockLayoutManager.Zone[] values()` | – | – | – | – |
| `static DockLayoutManager.Zone valueOf(String name)` | – | `name` | – | – |

## `DockNode`

```text
abstract sealed class DockNode
```

Knoten des binären BSP-Docking-Baums (`#1222`): entweder eine Teilung `SplitNode` mit genau zwei Kindern oder ein Blatt `TabWellNode` mit Reitern.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String id()` | Liefert die Knoten-ID. | – | ID | – |
| `abstract int minWidth(int splitterThickness)` | Minimale Breite des Teilbaums in Pixeln. | `splitterThickness`: Dicke der Splitter-Griffe | Mindestbreite | – |
| `abstract int minHeight(int splitterThickness)` | Minimale Höhe des Teilbaums in Pixeln. | `splitterThickness`: Dicke der Splitter-Griffe | Mindesthöhe | – |
| `abstract int depth()` | Liefert die Tiefe des Teilbaums (Blatt = 0). | – | Tiefe | – |

## `DockWorkspace`

```text
final class DockWorkspace extends UiNode
```

Docking-Fläche mit ziehbaren Panel-Headern und Drop-Zonen-Overlay samt Live-Vorschau (`#1230`). Beim Ziehen eines Headers erscheinen über dem Tab-Container unter dem Zeiger fünf Zielzonen (Kompass). Die Vorschau entsteht, indem derselbe Andock-Vorgang auf einer Kopie des Baums ausgeführt wird; sie entspricht daher exakt dem Ergebnis beim Loslassen. Ein seitlich angedocktes Panel erhält 30 % der Zielausdehnung, mindestens aber seine gespeicherte Mindestgröße.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `HEADER_HEIGHT` | `float` | `24.0` | Höhe der Header-Leiste eines Tab-Containers. |
| `HEADER_TAB_WIDTH` | `float` | `110.0` | Breite eines Header-Reiters (bei Platzmangel gleichmäßig schmaler). |
| `DOCKED_SHARE` | `double` | `0.3` | Anteil, den ein seitlich angedocktes Panel erhält. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DockWorkspace(DockLayoutEngine dock)` | Erzeugt eine Docking-Fläche. | `dock`: Docking-Baum | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(String panelId, String title, UiNode content)` | Registriert Titel und Inhalt eines Panels. | `panelId`: Panel-ID<br>`title`: Header-Titel<br>`content`: Inhalt oder `null` | – | – |
| `void setMinimumSize(String panelId, int width, int height)` | Speichert die Mindestgröße eines Panels. | `panelId`: Panel-ID<br>`width`: Mindestbreite in Pixeln<br>`height`: Mindesthöhe in Pixeln | – | – |
| `DockLayoutEngine dock()` | Liefert den Docking-Baum. | – | Baum | – |
| `void setDock(DockLayoutEngine engine)` | Tauscht den Docking-Baum aus (Perspektivwechsel) und layoutet neu. | `engine`: neuer Baum | – | – |
| `Rect2f wellBounds(String wellId)` | Liefert den Bereich eines Tab-Containers. | `wellId`: Container-ID | Rechteck in logischen Koordinaten | – |
| `Rect2f headerBounds(String panelId)` | Liefert das Rechteck des Header-Reiters eines Panels. | `panelId`: Panel-ID | Rechteck | – |
| `Rect2f zoneBounds(String wellId, DockLayoutEngine.DockSide side)` | Liefert das Rechteck einer Zielzone über einem Tab-Container. | `wellId`: Container-ID<br>`side`: Zone | Rechteck | – |
| `Optional<Rect2f> previewBounds()` | Liefert die berechnete Ziel-Bounding-Box, solange der Zeiger auf einer Zone steht. | – | Vorschau oder leer | – |
| `boolean isOverlayVisible()` | Prüft, ob das Kompass-Overlay sichtbar ist. | – | `true` während eines Ziehvorgangs über einem gültigen Ziel | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |
| `boolean dispatchMouseDown(float lx, float ly, int button)` | – | `lx`<br>`ly`<br>`button` | – | – |
| `UiNode dispatchMouseMove(float lx, float ly)` | – | `lx`<br>`ly` | – | – |
| `boolean dispatchMouseUp(float lx, float ly, int button)` | – | `lx`<br>`ly`<br>`button` | – | – |
| `void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, double elapsedSeconds)` | – | `pipeline`<br>`fontManager`<br>`textureManager`<br>`elapsedSeconds` | – | – |

## `DopeSheetView`

```text
final class DopeSheetView extends UiNode
```

Multi-Track-Keyframe-Dope-Sheet mit Box-Selektion, gemeinsamem Verschieben und Scrub-Vorschau (`#1233`). Ziehen auf freier Fläche zieht einen Auswahlrahmen auf, Ziehen an einer ausgewählten Raute verschiebt die ganze Auswahl, Ziehen im Lineal bewegt den Abspielkopf. Jede dieser Aktionen wertet die Vorschau sofort neu aus.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LABEL_WIDTH` | `float` | `120.0` | Breite der Spurnamen-Spalte. |
| `RULER_HEIGHT` | `float` | `20.0` | Höhe des Zeitlineals. |
| `ROW_HEIGHT` | `float` | `22.0` | Höhe einer Spur. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DopeSheetView(SceneTimeline timeline)` | Erzeugt das Dope-Sheet. | `timeline`: Zeitleiste | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setPixelsPerSecond(float value)` | Setzt den Zeitmaßstab. | `value`: Pixel je Sekunde (`> 0`) | – | – |
| `void setBeatGrid(double bpm, int perBar)` | Blendet ein Takt-Raster ein, auf dessen Viertelnoten verschobene Keyframes einrasten (`#1267`). | `bpm`: Schläge je Minute; `0` schaltet das Raster ab<br>`perBar`: Schläge je Takt | – | – |
| `void setWaveform(TimelineWaveform value)` | Setzt die Wellenform der aktiven Musikspur als Hintergrund (`#1267`). | `value`: Wellenform oder `null` | – | – |
| `void setCues(TimelineCues markers, Consumer<TimelineCues.Cue> sink)` | Verbindet Marker mit dem Empfänger ihrer Ereignisse (`#1271`). | `markers`: Marker<br>`sink`: Empfänger, z. B. `bus::publish` | – | – |
| `void play()` | Startet die Wiedergabe am Abspielkopf. | – | – | – |
| `void pause()` | Hält die Wiedergabe an. | – | – | – |
| `void tick(double seconds)` | Rückt die Wiedergabe weiter und feuert die durchlaufenen Marker. | `seconds`: vergangene Zeit | – | – |
| `Set<SceneTimeline.Keyframe> selection()` | Liefert die Auswahl. | – | ausgewählte Keyframes | – |
| `double playhead()` | Liefert die Position des Abspielkopfs. | – | Sekunden | – |
| `void setPlayhead(double time)` | Bewegt den Abspielkopf und wertet die Vorschau aus. | `time`: Sekunden | – | – |
| `Map<String, Transform2D> preview()` | Liefert die Scrub-Vorschau am Abspielkopf. | – | Zustand je Zielobjekt | – |
| `void setRippleMode(boolean value)` | Schaltet den Ripple-Modus: Folge-Keys rücken beim Verschieben und Strecken nach (`#1268`). | `value`: neuer Zustand | – | – |
| `void setSnapSeconds(double seconds)` | Setzt den Fangbereich für Nachbar-Keys und Marker. | `seconds`: Sekunden; `0` schaltet das Einrasten aus | – | – |
| `Rect2f toggleBounds(int track, int toggle)` | Liefert das Rechteck eines Spur-Schalters (`#1269`). | `track`: Spurindex<br>`toggle`: `0` Mute, `1` Solo, `2` Lock | Rechteck | – |
| `float keyX(double time)` | Liefert die Mitte der Raute eines Keyframes. | `time`: Sekunden | X-Koordinate | – |
| `float rowY(int track)` | Liefert die vertikale Mitte einer Spur. | `track`: Spurindex | Y-Koordinate | – |

## `DragGroup`

```text
class DragGroup extends UiNode
```

Container coordinating drag-and-drop interactions across `DragItem` children: drag initiation, pointer tracking, target intersection snapping, and drop callbacks.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DragGroup()` | Creates an empty `DragGroup`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `DragGroup setMimeRegistry(DragPayloadMimeRegistry registry)` | Aktiviert die Typprüfung beim Ziehen (`#1943`). | `registry`: Regeln oder `null` | diese Gruppe | – |
| `DragGroup addDragItem(DragItem item)` | Registers a `DragItem` inside this group. | `item`: drag item or drop target | `this` | – |
| `UiNode addChild(UiNode child)` | – | `child` | – | – |
| `boolean removeChild(UiNode child)` | – | `child` | – | – |
| `void clearChildren()` | – | – | – | – |
| `List<DragItem> getItems()` | Returns unmodifiable list of `DragItem`s managed by this group. | – | unmodifiable list of `DragItem`s managed by this group | – |
| `DragItem getActiveDraggedItem()` | Returns currently dragged `DragItem`, or `null`. | – | currently dragged `DragItem`, or `null` | – |
| `DragItem findDropTargetAt(float lx, float ly, DragItem dragged)` | Finds the topmost eligible drop target containing logical coordinate `(lx, ly)`, excluding `dragged`. | `lx`: logical X coordinate<br>`ly`: logical Y coordinate<br>`dragged`: item currently being dragged (excluded from match) | matching drop target `DragItem`, or `null` | – |
| `DragItem findIntersectingDropTarget(DragItem dragged)` | Finds the drop target with the greatest overlapping area against `dragged`'s bounds. | `dragged`: dragged item | best intersecting drop target, or `null` | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |
| `UiNode dispatchMouseMove(float lx, float ly)` | – | `lx`<br>`ly` | – | – |
| `boolean dispatchMouseDown(float lx, float ly, int button)` | – | `lx`<br>`ly`<br>`button` | – | – |
| `boolean cancelActiveDrag()` | Cancels the currently active drag and snaps the item cleanly back to its pre-drag origin (`#0365`). | – | `true` if an active drag was cancelled | – |
| `boolean dispatchMouseUp(float lx, float ly, int button)` | – | `lx`<br>`ly`<br>`button` | – | – |
| `void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, double elapsedSeconds)` | – | `pipeline`<br>`fontManager`<br>`textureManager`<br>`elapsedSeconds` | – | – |

## `DragItem`

```text
class DragItem extends UiNode
```

Draggable item and/or drop-target widget managed by `DragGroup`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_SIZE` | `float` | `96.0` | Default item width when unconstrained. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DragItem(String id, Object payload)` | Creates a `DragItem` with identifier and optional payload object. | `id`: unique item identifier<br>`payload`: optional domain payload (nullable) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Object getPayload()` | Returns optional domain payload. | – | optional domain payload | – |
| `DragItem setPayload(Object payload)` | Sets the domain payload associated with this drag item. | `payload`: payload object (nullable) | `this` | – |
| `DragItem setDropTarget(boolean dropTarget)` | Configures whether this item acts as a drop target for dragged items. | `dropTarget`: `true` if drop target | `this` | – |
| `boolean isDropTarget()` | Returns `true` if this item accepts dropped items. | – | `true` if this item accepts dropped items | – |
| `DragItem setDraggable(boolean draggable)` | Configures whether this item can be picked up and dragged. | `draggable`: `true` if draggable | `this` | – |
| `boolean isDraggable()` | Returns `true` if draggable. | – | `true` if draggable | – |
| `DragItem setSnappable(boolean snappable)` | Configures whether this item snaps onto a matching drop target upon release. | `snappable`: `true` to snap on drop | `this` | – |
| `boolean isSnappable()` | Returns `true` if snapping is enabled. | – | `true` if snapping is enabled | – |
| `DragItem setOnDrop(BiConsumer<DragItem, DragItem> onDrop)` | Registers a drop callback invoked as `onDrop.accept(draggedItem, dropTarget)`. | `onDrop`: drop handler (nullable) | `this` | – |
| `BiConsumer<DragItem, DragItem> getOnDrop()` | Returns configured drop callback. | – | configured drop callback | – |
| `DragItem getSnappedTo()` | Returns the `DragItem` drop target this item is currently snapped onto, or `null`. | – | the `DragItem` drop target this item is currently snapped onto, or `null` | – |
| `DragItem setPayloadType(String type)` | Setzt den Datentyp, z. B. `item/weapon` (`#1943`). | `type`: MIME-artiger Typ oder `null` | dieses Item | – |
| `String getPayloadType()` | Liefert den Datentyp. | – | Typ oder `null` | – |
| `DragItem.DropFeedback getDropFeedback()` | Liefert die aktuelle Ablage-Rückmeldung. | – | Rückmeldung | – |
| `boolean isDragging()` | Returns `true` while currently being dragged. | – | `true` while currently being dragged | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |

## `DragItem.DropFeedback`

```text
static final enum DragItem.DropFeedback
```

Rückmeldung am Ziel während eines Zugs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Kein Zug darüber. |
| `ALLOWED` | Ablage möglich. |
| `FORBIDDEN` | Ablage verboten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DragItem.DropFeedback[] values()` | – | – | – | – |
| `static DragItem.DropFeedback valueOf(String name)` | – | `name` | – | – |

## `DragPayloadMimeRegistry`

```text
final class DragPayloadMimeRegistry
```

Typprüfung für Drag-and-Drop-Nutzlasten (`#1943`), z. B. `item/weapon` oder `save/slot`. Ein typisiertes Ziel nimmt denselben Typ und ausdrücklich freigegebene Typen an; untypisierte Ziele nehmen alles an (bisheriges Verhalten).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DragPayloadMimeRegistry()` | Erzeugt eine leere Regelmenge. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `DragPayloadMimeRegistry allow(String targetType, String dragType)` | Erlaubt zusätzlich einen Nutzlast-Typ auf einem Zieltyp; `item/*` passt auf alle Untertypen. | `targetType`: Typ des Ziels<br>`dragType`: erlaubter Typ oder Muster | diese Registry | – |
| `boolean accepts(String dragType, String targetType)` | Prüft eine Ablage. | `dragType`: Typ der gezogenen Nutzlast oder `null`<br>`targetType`: Typ des Ziels oder `null` | `true`, wenn abgelegt werden darf | – |

## `DualStickInventoryMode`

```text
class DualStickInventoryMode extends UiNode implements GamepadNavigationCapture
```

Zweistick-Inventar (`#1953`): linker Stick wählt Gitterzellen, rechter Stick scrollt die Beschreibung. Solange der rechte Stick ausgelenkt ist, bleibt die gewählte Zelle gesperrt. Der `ScreenManager` leitet beide Sticks an das fokussierte Widget.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DualStickInventoryMode(int columns, int rows, float cellSize, Function<InventoryMatrixWidget.Item, String> describe)` | Erzeugt Gitter und Infokasten. | `columns`: Spalten<br>`rows`: Zeilen<br>`cellSize`: Zellgröße<br>`describe`: Beschreibung eines Gegenstands | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `InventoryMatrixWidget grid()` | Liefert das Gitter zum Befüllen. | – | Inventar-Gitter | – |
| `Viewport infoCard()` | Liefert den Infokasten. | – | scrollbarer Bereich | – |
| `int selectedColumn()` | Liefert die gewählte Spalte. | – | Spalte | – |
| `int selectedRow()` | Liefert die gewählte Zeile. | – | Zeile | – |
| `void applyRightStick(float x, float y, double dt)` | Wertet den rechten Stick aus. | `x`: X-Auslenkung nach Deadzone<br>`y`: Y-Auslenkung nach Deadzone<br>`dt`: Sekunden | – | – |
| `boolean navigate(GamepadNavigationRouter.NavigationDirection direction)` | – | `direction` | – | – |
| `void select(int newColumn, int newRow)` | Wählt eine Zelle und zeigt ihre Beschreibung von oben. | `newColumn`: Spalte (wird begrenzt)<br>`newRow`: Zeile (wird begrenzt) | – | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |
| `void layout(Rect2f resolved)` | – | `resolved` | – | – |

## `DynamicReticleWidget`

```text
final class DynamicReticleWidget extends UiNode
```

Vektor-Fadenkreuz aus vier Linien um die Mitte (`#1901`). Bewegung, Rückstoß, Interaktions-Fokus und Zielen bestimmen eine Soll-Spreizung, der die Anzeige exponentiell und damit bildratenunabhängig folgt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DynamicReticleWidget()` | Erzeugt ein ruhendes Fadenkreuz. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setMovementSpeed(float normalized)` | Setzt die Bewegungsgeschwindigkeit. | `normalized`: Anteil der Höchstgeschwindigkeit `[0, 1]` | – | – |
| `void setInteractionFocus(boolean value)` | Setzt den Interaktions-Fokus. | `value`: `true` auf einem Interaktionspunkt | – | – |
| `void setAiming(boolean value)` | Setzt den Zielmodus. | `value`: `true` beim Zielen | – | – |
| `void addRecoil(float pixels)` | Fügt einen abklingenden Rückstoß hinzu. | `pixels`: zusätzliche Spreizung | – | – |
| `float targetSpread()` | Soll-Spreizung ohne Rückstoß. | – | Abstand zur Mitte | – |
| `float spread()` | Angezeigte Spreizung. | – | Abstand zur Mitte | – |
| `void update(double dt)` | – | `dt` | – | – |
| `List<Rect2f> lines()` | Die vier Linien (links, rechts, oben, unten). | – | Rechtecke | – |

## `DyslexiaTypographyProfile`

```text
final record DyslexiaTypographyProfile
```

Zentrales Lesbarkeitsprofil (`#1835`): OpenDyslexic-Wahl, Zeichen- und Wortabstand, Zeilenhöhe von mindestens 1,5 und optionales Leselineal. Aktivieren und Abschalten verwerfen alle Textlayouts, sodass beim nächsten Layout-Durchlauf neu umbrochen wird; Buttons und Texte wachsen dabei mit. OpenDyslexic wird nicht mitgeliefert: verwendet wird `fontPath` oder eine installierte Systemschrift, sonst bleibt die bisherige Schrift.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `letterSpacing` | `float` | Pixel zwischen Zeichen |
| `wordSpacing` | `float` | zusätzliche Pixel je Leerzeichen |
| `lineHeight` | `float` | Zeilenfaktor (`>= 1.5`) |
| `readingRuler` | `boolean` | ob das Leselineal gezeigt wird |
| `fontPath` | `Path` | Schriftdatei oder `null` für die Systemsuche |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT` | `DyslexiaTypographyProfile` | – | Standardprofil ohne Leselineal. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DyslexiaTypographyProfile(float letterSpacing, float wordSpacing, float lineHeight, boolean readingRuler, Path fontPath)` | Prüft die Mindestwerte. | `letterSpacing`<br>`wordSpacing`<br>`lineHeight`<br>`readingRuler`<br>`fontPath` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void activate(FontManager fonts, ScreenManager screens)` | Aktiviert das Profil. | `fonts`: Font-Manager, mit dem auch gerendert wird<br>`screens`: Screen-Manager für das Leselineal oder `null` | – | – |
| `static void deactivate(FontManager fonts, ScreenManager screens)` | Schaltet jedes Profil ab. | `fonts`: Font-Manager<br>`screens`: Screen-Manager oder `null` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float letterSpacing()` | – | – | – | – |
| `float wordSpacing()` | – | – | – | – |
| `float lineHeight()` | – | – | – | – |
| `boolean readingRuler()` | – | – | – | – |
| `Path fontPath()` | – | – | – | – |

## `EasingCurveEditorWidget`

```text
final class EasingCurveEditorWidget extends UiNode
```

Editor für Cubic-Bezier-Kurven und Federparameter (`#1917`) mit Vorschaukugel und Kopierfunktion. Die Kontrollpunkte sind auf drei Nachkommastellen gerastert, damit der exportierte Text exakt dem Zustand entspricht.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EasingCurveEditorWidget()` | Erzeugt den Editor. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setClipboard(Consumer<String> target)` | Ziel der Kopierfunktion (z. B. `glfwSetClipboardString`). | `target`: Empfänger | – | – |
| `void setControlPoints(float x1, float y1, float x2, float y2)` | Setzt die Kontrollpunkte; x wird auf `[0, 1]`, y auf `[-1, 2]` begrenzt. | `x1`: erster Punkt X<br>`y1`: erster Punkt Y<br>`x2`: zweiter Punkt X<br>`y2`: zweiter Punkt Y | – | – |
| `void setSpring(double dampingRatio, double responseSeconds)` | Stellt die Feder ein. | `dampingRatio`: Dämpfung (0,1 bis 2)<br>`responseSeconds`: Reaktionszeit (0,05 bis 2) | – | – |
| `float[] controlPoints()` | Aktuelle Kontrollpunkte. | – | `{x1, y1, x2, y2}` | – |
| `String export()` | Exportwert für `.vjava`. | – | `cubic-bezier(x1, y1, x2, y2)` bzw. `spring(damping, response)` | – |
| `void copy()` | Kopiert den Exportwert. | – | – | – |
| `double previewProgress()` | Fortschritt der Vorschaukugel. | – | 0 am Start, 1 am Ziel (mit Überschwingen möglich) | – |
| `float[] handlePosition(int index)` | Bildschirmposition eines Griffs. | `index`: 0 oder 1 | `{x, y}` | – |
| `void update(double dt)` | – | `dt` | – | – |
| `void dispose()` | Gibt GL-Ressourcen frei. | – | – | – |

## `EasingCurveEditorWidget.Mode`

```text
static final enum EasingCurveEditorWidget.Mode
```

Vorschauart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BEZIER` | Bezierkurve. |
| `SPRING` | Feder. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static EasingCurveEditorWidget.Mode[] values()` | – | – | – | – |
| `static EasingCurveEditorWidget.Mode valueOf(String name)` | – | `name` | – | – |

## `EditorCodeLens`

```text
final class EditorCodeLens
```

Metazeilen über `label`- und `screen`-Deklarationen (`#1260`): Referenzzahl, Testaktion und Wortzahl.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TEST_ACTION` | `String` | `"Ab hier testen"` | Text der Testaktion. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<EditorCodeLens.Lens> compute(String text, List<String> other)` | Berechnet die Metazeilen eines Skripts. | `text`: Quelltext der Datei<br>`other`: weitere Projektquellen, deren Verweise mitzählen | Metazeilen in Zeilenreihenfolge | – |

## `EditorCodeLens.Lens`

```text
static final record EditorCodeLens.Lens
```

Eine Metazeile.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `line` | `int` | Zeile der Deklaration ab `0` |
| `name` | `String` | Name des Labels bzw. Screens |
| `testable` | `boolean` | `true` für Labels (Einstiegspunkt) |
| `references` | `int` | Anzahl der Verweise |
| `words` | `int` | Wörter in Zeichenketten des Blocks |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Lens(int line, String name, boolean testable, int references, int words)` | – | `line`<br>`name`<br>`testable`<br>`references`<br>`words` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String referenceText()` | Liefert den Text vor der Testaktion. | – | Verweiszähler | – |
| `String title()` | Liefert die ganze Metazeile. | – | Anzeigetext | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int line()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `boolean testable()` | – | – | – | – |
| `int references()` | – | – | – | – |
| `int words()` | – | – | – | – |

## `EditorInlayHints`

```text
final class EditorInlayHints
```

Berechnet virtuelle Inline-Hinweise für Bildmaße, Audiodauern und abgeleitete Variablentypen (`#1257`). Die Hinweise sind reine Anzeigedaten; der Textpuffer wird nie verändert.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<EditorInlayHints.Hint> compute(String text, EditorInlayHints.AssetProbe probe)` | Berechnet die Hinweise eines Skripts. | `text`: Quelltext<br>`probe`: Asset-Zugriff | Hinweise in Dokumentreihenfolge | – |

## `EditorInlayHints.AssetProbe`

```text
static interface EditorInlayHints.AssetProbe
```

Liefert Eigenschaften von Asset-Dateien.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<int[]> dimensions(String path)` | Liefert die Bildmaße. | `path`: Pfad wie im Skript | `{breite, höhe}` oder leer | – |
| `Optional<Double> duration(String path)` | Liefert die Audiodauer. | `path`: Pfad wie im Skript | Sekunden oder leer | – |
| `static EditorInlayHints.AssetProbe files(Path root)` | Liest Asset-Dateien unterhalb der Wurzel; Ergebnisse werden gemerkt. | `root`: Projektverzeichnis | Probe | – |

## `EditorInlayHints.Hint`

```text
static final record EditorInlayHints.Hint
```

Ein Hinweis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `line` | `int` | Zeile ab `0` |
| `column` | `int` | Spalte hinter dem Token |
| `label` | `String` | Anzeigetext |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Hint(int line, int column, String label)` | – | `line`<br>`column`<br>`label` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int line()` | – | – | – | – |
| `int column()` | – | – | – | – |
| `String label()` | – | – | – | – |

## `EditorKeymap`

```text
final class EditorKeymap implements RichCodeTextArea.KeyInterceptor
```

Vim- und Emacs-Emulation für `RichCodeTextArea` (`#1362`). Vim: Normal, Insert, Visual und Ex-Befehlszeile (`:s`, `:%s`, `:w`); Bewegungen `h j k l w b e 0 $ gg G`, Operatoren `d c y` mit Bewegung, Zeilenverdopplung und Textobjekten `i"`/`iw`, `x p u i a A I o O`. Emacs: `C-f/b/n/p/a/e/d/k/y`, `M-f/b`, `C-/` (Rückgängig).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static EditorKeymap install(RichCodeTextArea editor, EditorKeymap.Style style)` | Schaltet die Belegung eines Editors um. | `editor`: Editor<br>`style`: Belegung | aktive Belegung | – |
| `static EditorKeymap.Style loadStyle(Path file, String profile)` | Liest die je Nutzerprofil gewählte Belegung. | `file`: JSON-Datei<br>`profile`: Profilname | Belegung, `Style#DEFAULT` ohne Eintrag | `IOException`: bei Lesefehlern |
| `static void saveStyle(Path file, String profile, EditorKeymap.Style style)` | Speichert die Belegung eines Nutzerprofils. | `file`: JSON-Datei<br>`profile`: Profilname<br>`style`: Belegung | – | `IOException`: bei Schreibfehlern |
| `EditorKeymap.Mode mode()` | Liefert den Modus. | – | Modus (bei Emacs immer `Mode#INSERT`) | – |
| `String commandLine()` | Liefert die angefangene Ex-Befehlszeile. | – | Text ohne Doppelpunkt | – |
| `void onWrite(Runnable action)` | Setzt die Aktion für `:w`. | `action`: Speichern | – | – |
| `boolean keyPressed(int key, int mods)` | – | `key`<br>`mods` | – | – |
| `boolean charTyped(char ch)` | – | `ch` | – | – |

## `EditorKeymap.Mode`

```text
static final enum EditorKeymap.Mode
```

Vim-Modus.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NORMAL` | Befehle. |
| `INSERT` | Texteingabe. |
| `VISUAL` | Auswahl. |
| `EX` | Ex-Befehlszeile. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static EditorKeymap.Mode[] values()` | – | – | – | – |
| `static EditorKeymap.Mode valueOf(String name)` | – | `name` | – | – |

## `EditorKeymap.Style`

```text
static final enum EditorKeymap.Style
```

Belegung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DEFAULT` | Standard. |
| `VIM` | Vim. |
| `EMACS` | Emacs. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static EditorKeymap.Style[] values()` | – | – | – | – |
| `static EditorKeymap.Style valueOf(String name)` | – | `name` | – | – |

## `EndingsTreeScreen`

```text
class EndingsTreeScreen extends Screen
```

Built-in Dark-Slate Endings Tree screen (`Z = 400`, modal) visualizing all registered `EndingsManager.EndingDef` story branches, parent-child links, unlock statuses, and overall completion percentage.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"endings_tree"` | Canonical screen registry name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EndingsTreeScreen(ScriptSession session, ScreenManager screenManager)` | Creates an `EndingsTreeScreen` bound to `session` and `screenManager`. | `session`: active script session<br>`screenManager`: UI screen manager | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onShow()` | – | – | – | – |
| `void refreshTree()` | Rebuilds the parent-child ending hierarchy and completion metrics from `EndingsManager`. | – | – | – |
| `List<EndingsTreeScreen.TreeNodeView> getNodeViews()` | Returns the nodeViews value. | – | the resulting value | – |
| `Bar getCompletionBar()` | Returns the completionBar value. | – | the resulting value | – |
| `TextWidget getCompletionLabel()` | Returns the completionLabel value. | – | the resulting value | – |

## `EndingsTreeScreen.TreeNodeView`

```text
static final record EndingsTreeScreen.TreeNodeView
```

Flattened tree node representation for rendering and verification.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `ending` | `EndingsManager.EndingDef` | backing ending definition |
| `depth` | `int` | hierarchy depth in the tree |
| `unlocked` | `boolean` | whether the ending is unlocked |
| `titleLabel` | `TextWidget` | title text widget |
| `statusLabel` | `TextWidget` | status badge text widget |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TreeNodeView(EndingsManager.EndingDef ending, int depth, boolean unlocked, TextWidget titleLabel, TextWidget statusLabel)` | – | `ending`<br>`depth`<br>`unlocked`<br>`titleLabel`<br>`statusLabel` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `EndingsManager.EndingDef ending()` | – | – | – | – |
| `int depth()` | – | – | – | – |
| `boolean unlocked()` | – | – | – | – |
| `TextWidget titleLabel()` | – | – | – | – |
| `TextWidget statusLabel()` | – | – | – | – |

## `EquipmentDollWidget`

```text
final class EquipmentDollWidget extends UiNode
```

Ausrüstungs-Paperdoll (`#1876`). Ein aufgenommenes Item (`carry(Item)`) wird beim Überfahren und Ablegen gegen den Slot-Typ geprüft: unpassend zeigt sofort ein rotes Sperrsymbol und wird nicht angenommen, passend zeigt die Stat-Differenzen mit Farbe und Pfeil.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EquipmentDollWidget()` | Erzeugt das Widget ohne Inhalt. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void carry(EquipmentDollWidget.Item item)` | Nimmt ein Item auf den Zeiger (`null` = keines). | `item`: Item | – | – |
| `EquipmentDollWidget.Item equipped(EquipmentDollWidget.Slot slot)` | Ausgerüstetes Item. | `slot`: Slot | Item oder `null` | – |
| `boolean equip(EquipmentDollWidget.Slot slot, EquipmentDollWidget.Item item)` | Legt ein Item an, wenn der Typ passt. | `slot`: Slot<br>`item`: Item | `false`, wenn der Slot-Typ nicht passt | – |
| `boolean isBlocked()` | Liegt das getragene Item über einem unpassenden Slot? | – | `true` = Sperrsymbol | – |
| `List<EquipmentDollWidget.Delta> comparison()` | Differenzen beim Anlegen des getragenen Items in den überfahrenen Slot. | – | nach Namen sortiert; leer ohne passenden Slot | – |
| `Rect2f slotBounds(EquipmentDollWidget.Slot slot)` | Fläche eines Slots. | `slot`: Slot | Rechteck | – |

## `EquipmentDollWidget.Delta`

```text
static final record EquipmentDollWidget.Delta
```

Differenz eines Werts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `stat` | `String` | Name |
| `delta` | `int` | Änderung (nie `0`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Delta(String stat, int delta)` | – | `stat`<br>`delta` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String text()` | Text wie `"+4 ATK"`. | – | Text | – |
| `String colorHex()` | Farbe: grün bei Gewinn, rot bei Verlust. | – | Hex-Farbe | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String stat()` | – | – | – | – |
| `int delta()` | – | – | – | – |

## `EquipmentDollWidget.Item`

```text
static final record EquipmentDollWidget.Item
```

Ausrüstbares Item.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Kennung |
| `slot` | `EquipmentDollWidget.Slot` | passender Slot |
| `stats` | `Map<String, Integer>` | Werte, z. B. `ATK -> 4` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Item(String id, EquipmentDollWidget.Slot slot, Map<String, Integer> stats)` | – | `id`<br>`slot`<br>`stats` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `EquipmentDollWidget.Slot slot()` | – | – | – | – |
| `Map<String, Integer> stats()` | – | – | – | – |

## `EquipmentDollWidget.Slot`

```text
static final enum EquipmentDollWidget.Slot
```

Slot-Typ.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HEAD` | Kopf. |
| `CHEST` | Brust. |
| `WEAPON` | Waffe. |
| `SHIELD` | Schild. |
| `LEGS` | Beine. |
| `FEET` | Füße. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static EquipmentDollWidget.Slot[] values()` | – | – | – | – |
| `static EquipmentDollWidget.Slot valueOf(String name)` | – | `name` | – | – |

## `ErrorLineCodeArea`

```text
final class ErrorLineCodeArea extends RichCodeTextArea
```

Code-Editor, der genau eine logische Zeile rot unterstreicht (`#1323`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ErrorLineCodeArea()` | Erzeugt den Editor ohne Zeilenumbruch. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setErrorLine(int line)` | Setzt die fehlerhafte Zeile. | `line`: Zeile ab 1 oder `0` für keine | – | – |
| `int errorLine()` | Liefert die unterstrichene Zeile. | – | Zeile ab 1 oder `0` | – |
| `Rect2f underline()` | Liefert das Rechteck der Unterstreichung. | – | Rechteck oder `null`, wenn keine Zeile sichtbar unterstrichen ist | – |

## `FenwickTree`

```text
final class FenwickTree
```

Fenwick-Tree (Binary Indexed Tree) über `double`-Werte für dynamische Zeilenhöhen-Summen (`#1825`): Punkt-Update, Präfixsumme und Offset → Index-Suche jeweils in `O(log n)`, Aufbau in `O(n)`; alle Abfragen sind allokationsfrei.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FenwickTree(double[] initialValues)` | Baut den Baum in `O(n)` aus Anfangswerten. | `initialValues`: Werte je Index (werden kopiert) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int size()` | Liefert die Anzahl der Einträge. | – | Größe | – |
| `double get(int index)` | Liefert den Wert an einem Index. | `index`: Index | Wert | – |
| `void set(int index, double value)` | Setzt den Wert an einem Index in `O(log n)`. | `index`: Index<br>`value`: neuer Wert | – | – |
| `double prefixSum(int count)` | Summe der Werte `[0, count)`. | `count`: Anzahl führender Einträge | Präfixsumme | – |
| `double total()` | Summe aller Werte. | – | Gesamtsumme | – |
| `int indexOf(double offset)` | Findet den Index, dessen Intervall `[prefixSum(i), prefixSum(i + 1))` den Offset enthält (Binary Lifting, `O(log n)`); setzt nicht-negative Werte voraus. | `offset`: Offset ≥ 0 | Index in `[0, size - 1]` (`size - 1` für Offsets hinter dem Ende, `-1` bei leerem Baum) | – |

## `Fixed`

```text
class Fixed extends UiNode
```

Explicit-coordinate layout container placing children at fixed offsets or normalized alignments inside its content bounds.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Fixed()` | Creates an empty `Fixed` container. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Fixed addChildAt(UiNode child, float x, float y, float width, float height)` | Adds a child positioned at explicit content-relative coordinates and dimensions. | `child`: child node<br>`x`: content-relative X coordinate<br>`y`: content-relative Y coordinate<br>`width`: assigned width (`<= 0` uses child's measured width)<br>`height`: assigned height (`<= 0` uses child's measured height) | `this` | – |
| `Fixed setChildAlignment(UiNode child, Fixed.AlignmentSpec spec)` | Associates alignment metadata with a child added to this `Fixed` container. | `child`: child node<br>`spec`: alignment specification | `this` | – |
| `boolean removeChild(UiNode child)` | – | `child` | – | – |
| `void clearChildren()` | – | – | – | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |

## `Fixed.AlignmentSpec`

```text
static final record Fixed.AlignmentSpec
```

Optional alignment placement for children without an explicit pixel rectangle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `xPos` | `float` | horizontal pixel offset |
| `yPos` | `float` | vertical pixel offset |
| `xAlign` | `float` | normalized horizontal alignment |
| `yAlign` | `float` | normalized vertical alignment |
| `hasXPos` | `boolean` | whether `xPos` is set |
| `hasYPos` | `boolean` | whether `yPos` is set |
| `hasXAlign` | `boolean` | whether `xAlign` is set |
| `hasYAlign` | `boolean` | whether `yAlign` is set |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AlignmentSpec(float xPos, float yPos, float xAlign, float yAlign, boolean hasXPos, boolean hasYPos, boolean hasXAlign, boolean hasYAlign)` | – | `xPos`<br>`yPos`<br>`xAlign`<br>`yAlign`<br>`hasXPos`<br>`hasYPos`<br>`hasXAlign`<br>`hasYAlign` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float xPos()` | – | – | – | – |
| `float yPos()` | – | – | – | – |
| `float xAlign()` | – | – | – | – |
| `float yAlign()` | – | – | – | – |
| `boolean hasXPos()` | – | – | – | – |
| `boolean hasYPos()` | – | – | – | – |
| `boolean hasXAlign()` | – | – | – | – |
| `boolean hasYAlign()` | – | – | – | – |

## `FlexBox`

```text
class FlexBox extends UiNode
```

CSS-Flexbox-Container (`#1822`, `.vjava`-Schlüsselwort `flexbox`), der seine sichtbaren Kinder über `FlexLayoutSolver` anordnet. Ohne expliziten `FlexLayoutSolver.ItemStyle` wird ein Kind mit `flex: 0 1 auto` behandelt; gesetzte bevorzugte Größen (`UiNode#getPreferredWidth()`) gelten als `width`/`height`, sonst liefert `measure(0, 0)` die Inhaltsgröße.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FlexBox()` | Erzeugt einen Flex-Container (`flex-direction: row`). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `FlexLayoutSolver.ContainerStyle getStyle()` | Liefert den veränderbaren Container-Stil (Größe wird bei `layout(Rect2f)` aus den Bounds gesetzt). | – | Container-Stil | – |
| `FlexLayoutSolver.ItemStyle itemStyle(UiNode child)` | Liefert (und erzeugt bei Bedarf) den Element-Stil eines Kindes. | `child`: Kind | veränderbarer Element-Stil | – |
| `FlexLayoutSolver.Result getLastResult()` | Liefert das Ergebnis des letzten Layout-Laufs. | – | Ergebnis oder `null` vor dem ersten Layout | – |
| `boolean removeChild(UiNode child)` | – | `child` | – | – |
| `void clearChildren()` | – | – | – | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |

## `FlexLayoutSolver`

```text
final class FlexLayoutSolver
```

CSS-Flexbox-Layout-Engine (`#1822`) nach dem Algorithmus aus CSS Flexible Box Layout Level 1, Kapitel 9. Unterstützt `flex-direction`, `flex-wrap`, `justify-content`, `align-items`/ `align-self`, `align-content`, `flex-grow`, `flex-shrink`, `flex-basis`, `row-gap`/`column-gap`, Min-/Max-Klemmung inklusive automatischer Mindestgröße (`min-width: auto`) und Margins. Die Berechnung läuft in zwei Pässen: Pass 1 ermittelt Flex-Basis, hypothetische Hauptgrößen und (bei `auto`-Containergröße) die intrinsische Containergröße; Pass 2 löst die flexiblen Längen je Zeile auf, misst die Quergröße abhängiger Inhalte mit der aufgelösten Hauptgröße neu (`ItemStyle#crossSizeForMain(DoubleUnaryOperator)`) und richtet Zeilen und Elemente aus. Nicht abgedeckt: `order`, `baseline`-Ausrichtung, `auto`-Margins und Writing-Modes. Alle Längen sind logische Pixel; `Float#NaN` steht für `auto`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `AUTO` | `float` | `NaN` | Wert für `auto`-Längen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FlexLayoutSolver()` | Erzeugt einen zustandslosen Solver. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `FlexLayoutSolver.Result solve(FlexLayoutSolver.ContainerStyle container, List<FlexLayoutSolver.ItemStyle> items)` | Berechnet das Layout. | `container`: Container-Stil<br>`items`: Element-Stile in Dokumentreihenfolge | Containergröße und Element-Rechtecke | – |

## `FlexLayoutSolver.Align`

```text
static final enum FlexLayoutSolver.Align
```

`align-items` bzw. `align-self`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AUTO` | Nur für `align-self`: übernimmt `align-items` des Containers. |
| `FLEX_START` | Am Querachsen-Anfang. |
| `FLEX_END` | Am Querachsen-Ende. |
| `CENTER` | Zentriert. |
| `STRETCH` | Auf Zeilenhöhe strecken (nur bei `auto`-Quergröße). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FlexLayoutSolver.Align[] values()` | – | – | – | – |
| `static FlexLayoutSolver.Align valueOf(String name)` | – | `name` | – | – |

## `FlexLayoutSolver.AlignContent`

```text
static final enum FlexLayoutSolver.AlignContent
```

`align-content`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FLEX_START` | Zeilen am Querachsen-Anfang. |
| `FLEX_END` | Zeilen am Querachsen-Ende. |
| `CENTER` | Zeilen zentriert. |
| `SPACE_BETWEEN` | Freiraum zwischen den Zeilen. |
| `SPACE_AROUND` | Freiraum um jede Zeile. |
| `SPACE_EVENLY` | Gleicher Freiraum überall. |
| `STRETCH` | Freiraum gleichmäßig auf die Zeilen verteilen (`normal`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FlexLayoutSolver.AlignContent[] values()` | – | – | – | – |
| `static FlexLayoutSolver.AlignContent valueOf(String name)` | – | `name` | – | – |

## `FlexLayoutSolver.ContainerStyle`

```text
static final class FlexLayoutSolver.ContainerStyle
```

Veränderbarer Container-Stil (Inhaltsbox, ohne Padding).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ContainerStyle()` | Erzeugt einen Stil mit CSS-Initialwerten. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `FlexLayoutSolver.ContainerStyle direction(FlexLayoutSolver.Direction value)` | Setzt `flex-direction`. | `value`: Richtung | dieser Stil | – |
| `FlexLayoutSolver.ContainerStyle wrap(FlexLayoutSolver.Wrap value)` | Setzt `flex-wrap`. | `value`: Umbruchmodus | dieser Stil | – |
| `FlexLayoutSolver.ContainerStyle justifyContent(FlexLayoutSolver.Justify value)` | Setzt `justify-content`. | `value`: Ausrichtung | dieser Stil | – |
| `FlexLayoutSolver.ContainerStyle alignItems(FlexLayoutSolver.Align value)` | Setzt `align-items`. | `value`: Ausrichtung (`Align#AUTO` wird als `Align#STRETCH` behandelt) | dieser Stil | – |
| `FlexLayoutSolver.ContainerStyle alignContent(FlexLayoutSolver.AlignContent value)` | Setzt `align-content`. | `value`: Ausrichtung | dieser Stil | – |
| `FlexLayoutSolver.ContainerStyle size(float w, float h)` | Setzt die Inhaltsbox-Größe; `AUTO` erzwingt intrinsische Größe. | `w`: Breite oder `AUTO`<br>`h`: Höhe oder `AUTO` | dieser Stil | – |
| `FlexLayoutSolver.ContainerStyle gap(float row, float column)` | Setzt `row-gap` und `column-gap`. | `row`: Abstand zwischen Zeilen (vertikal)<br>`column`: Abstand zwischen Spalten (horizontal) | dieser Stil | – |
| `FlexLayoutSolver.Direction direction()` | Liefert `flex-direction`. | – | Richtung | – |
| `FlexLayoutSolver.Wrap wrap()` | Liefert `flex-wrap`. | – | Umbruchmodus | – |
| `FlexLayoutSolver.Justify justifyContent()` | Liefert `justify-content`. | – | Ausrichtung | – |
| `FlexLayoutSolver.Align alignItems()` | Liefert `align-items`. | – | Ausrichtung | – |
| `FlexLayoutSolver.AlignContent alignContent()` | Liefert `align-content`. | – | Ausrichtung | – |
| `float width()` | Liefert die Breite. | – | Breite oder `AUTO` | – |
| `float height()` | Liefert die Höhe. | – | Höhe oder `AUTO` | – |
| `float rowGap()` | Liefert `row-gap`. | – | Zeilenabstand | – |
| `float columnGap()` | Liefert `column-gap`. | – | Spaltenabstand | – |

## `FlexLayoutSolver.Direction`

```text
static final enum FlexLayoutSolver.Direction
```

`flex-direction`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ROW` | Hauptachse horizontal, links nach rechts. |
| `ROW_REVERSE` | Hauptachse horizontal, rechts nach links. |
| `COLUMN` | Hauptachse vertikal, oben nach unten. |
| `COLUMN_REVERSE` | Hauptachse vertikal, unten nach oben. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FlexLayoutSolver.Direction[] values()` | – | – | – | – |
| `static FlexLayoutSolver.Direction valueOf(String name)` | – | `name` | – | – |

## `FlexLayoutSolver.ItemStyle`

```text
static final class FlexLayoutSolver.ItemStyle
```

Veränderbarer Element-Stil (Border-Box-Größen).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ItemStyle()` | Erzeugt einen Stil mit CSS-Initialwerten (`flex: 0 1 auto`). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `FlexLayoutSolver.ItemStyle flex(float growFactor, float shrinkFactor, float flexBasis)` | Setzt `flex-grow`, `flex-shrink` und `flex-basis`. | `growFactor`: Wachstumsfaktor (≥ 0)<br>`shrinkFactor`: Schrumpffaktor (≥ 0)<br>`flexBasis`: Basis oder `AUTO` | dieser Stil | – |
| `FlexLayoutSolver.ItemStyle grow(float value)` | Setzt `flex-grow`. | `value`: Wachstumsfaktor | dieser Stil | – |
| `FlexLayoutSolver.ItemStyle shrink(float value)` | Setzt `flex-shrink`. | `value`: Schrumpffaktor | dieser Stil | – |
| `FlexLayoutSolver.ItemStyle basis(float value)` | Setzt `flex-basis`. | `value`: Basis oder `AUTO` | dieser Stil | – |
| `FlexLayoutSolver.ItemStyle size(float w, float h)` | Setzt `width`/`height`. | `w`: Breite oder `AUTO`<br>`h`: Höhe oder `AUTO` | dieser Stil | – |
| `FlexLayoutSolver.ItemStyle minSize(float w, float h)` | Setzt `min-width`/`min-height`. | `w`: Mindestbreite oder `AUTO`<br>`h`: Mindesthöhe oder `AUTO` | dieser Stil | – |
| `FlexLayoutSolver.ItemStyle maxSize(float w, float h)` | Setzt `max-width`/`max-height`. | `w`: Maximalbreite oder `AUTO` (keine Grenze)<br>`h`: Maximalhöhe oder `AUTO` (keine Grenze) | dieser Stil | – |
| `FlexLayoutSolver.ItemStyle contentSize(float w, float h)` | Setzt die intrinsische Inhaltsgröße (max-content). | `w`: Inhaltsbreite<br>`h`: Inhaltshöhe | dieser Stil | – |
| `FlexLayoutSolver.ItemStyle margin(float left, float top, float right, float bottom)` | Setzt die Margins. | `left`: links<br>`top`: oben<br>`right`: rechts<br>`bottom`: unten | dieser Stil | – |
| `FlexLayoutSolver.ItemStyle alignSelf(FlexLayoutSolver.Align value)` | Setzt `align-self`. | `value`: Ausrichtung | dieser Stil | – |
| `FlexLayoutSolver.ItemStyle crossSizeForMain(DoubleUnaryOperator function)` | Setzt eine Inhaltsfunktion, die die Quergröße aus der aufgelösten Hauptgröße ableitet (z. B. Textumbruch: Höhe für Breite). Wird im zweiten Pass ausgewertet. | `function`: Hauptgröße → Quergröße oder `null` | dieser Stil | – |
| `float grow()` | Liefert `flex-grow`. | – | Faktor | – |
| `float shrink()` | Liefert `flex-shrink`. | – | Faktor | – |
| `float basis()` | Liefert `flex-basis`. | – | Basis oder `AUTO` | – |
| `FlexLayoutSolver.Align alignSelf()` | Liefert `align-self`. | – | Ausrichtung | – |

## `FlexLayoutSolver.Justify`

```text
static final enum FlexLayoutSolver.Justify
```

`justify-content`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FLEX_START` | Am Hauptachsen-Anfang. |
| `FLEX_END` | Am Hauptachsen-Ende. |
| `CENTER` | Zentriert. |
| `SPACE_BETWEEN` | Freiraum zwischen den Elementen. |
| `SPACE_AROUND` | Freiraum um jedes Element (halber Rand). |
| `SPACE_EVENLY` | Gleicher Freiraum überall. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FlexLayoutSolver.Justify[] values()` | – | – | – | – |
| `static FlexLayoutSolver.Justify valueOf(String name)` | – | `name` | – | – |

## `FlexLayoutSolver.Result`

```text
static final record FlexLayoutSolver.Result
```

Ergebnis eines Layout-Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `float` | aufgelöste Containerbreite (Inhaltsbox) |
| `height` | `float` | aufgelöste Containerhöhe (Inhaltsbox) |
| `items` | `List<Rect2f>` | Border-Box je Element relativ zur Inhaltsbox, in Eingabereihenfolge |
| `lines` | `int` | Anzahl der Flex-Zeilen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(float width, float height, List<Rect2f> items, int lines)` | Kopiert die Elementliste defensiv. | `width`<br>`height`<br>`items`<br>`lines` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float width()` | – | – | – | – |
| `float height()` | – | – | – | – |
| `List<Rect2f> items()` | – | – | – | – |
| `int lines()` | – | – | – | – |

## `FlexLayoutSolver.Wrap`

```text
static final enum FlexLayoutSolver.Wrap
```

`flex-wrap`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NOWRAP` | Einzeilig. |
| `WRAP` | Mehrzeilig, Zeilen in Querrichtung vorwärts. |
| `WRAP_REVERSE` | Mehrzeilig, Zeilen in Querrichtung rückwärts. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FlexLayoutSolver.Wrap[] values()` | – | – | – | – |
| `static FlexLayoutSolver.Wrap valueOf(String name)` | – | `name` | – | – |

## `FlipLayoutAnimator`

```text
final class FlipLayoutAnimator extends UiNode
```

FLIP-Animator (First-Last-Invert-Play) für einen Container (`#1866`). `reflow(Runnable)` merkt sich die angezeigten Rechtecke der Kinder, führt die Änderung aus, layoutet neu und lässt jedes verbliebene Kind per Feder von seiner alten auf seine neue Position gleiten. Der Versatz gilt nur beim Rendern; Layout und Trefferprüfung bleiben auf dem Ziel. Eine erneute Änderung mitten im Lauf startet vom angezeigten Wert mit der aktuellen Geschwindigkeit. Entfernte Kinder müssen aus dem Container entfernt werden.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FlipLayoutAnimator(UiNode content)` | Erzeugt den Animator um einen Layout-Container. | `content`: Container, dessen direkte Kinder animiert werden | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setReduceMotion(boolean reduce)` | Schaltet „Bewegung reduzieren“: Kinder springen direkt auf ihr Ziel. | `reduce`: `true` für keine Bewegung | – | – |
| `void reflow(Runnable mutation)` | Führt eine Änderung am Container aus und animiert den Reflow. | `mutation`: Filtern, Umsortieren usw. | – | – |
| `Rect2f displayedBounds(UiNode child)` | Angezeigtes Rechteck eines Kindes. | `child`: Kind des Containers | animiertes Rechteck, sonst das Layout-Rechteck | – |
| `boolean isAnimating()` | Läuft noch eine Bewegung? | – | `true`, solange Kinder gleiten | – |
| `void update(double dt)` | – | `dt` | – | – |
| `void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, double elapsedSeconds)` | – | `pipeline`<br>`fontManager`<br>`textureManager`<br>`elapsedSeconds` | – | – |

## `FloatingActionToolbar`

```text
final class FloatingActionToolbar extends HBox
```

Schwebende Mini-Toolbar über einer Code- oder Canvas-Auswahl (`#1295`) mit den Aktionen `Wrap in if`, `Extract label` und `Align center`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FloatingActionToolbar()` | Erzeugt eine zunächst unsichtbare Toolbar. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setLabelName(String name)` | Setzt den Namen für das nächste `Extract label`. | `name`: Label-Name | – | – |
| `void showForCode(SplitEditorDocument source, int first, int last, Rect2f anchor)` | Zeigt die Code-Aktionen über der Auswahl. | `source`: Dokument<br>`first`: erste markierte Zeile (0-basiert)<br>`last`: letzte markierte Zeile (inklusive)<br>`anchor`: Rechteck der Auswahl | – | – |
| `void showForCanvas(SplitEditorDocument source, int line, Rect2f anchor)` | Zeigt die Canvas-Aktion über dem selektierten Element. | `source`: Skript<br>`line`: 1-basierte Zeile des AST-Knotens<br>`anchor`: Rechteck des Elements | – | – |

## `FocusSpeechNarrator`

```text
final class FocusSpeechNarrator implements Consumer<String>
```

Vorlesetexte für das fokussierte Element (`#1366`): einheitlich `"<Art>: <Name>"`, abgeleitet aus denselben Rollen und Namen wie die Plattform-Barrierefreiheit. Dient der Laufzeit (über `TextToSpeechService`, also AVSpeech/`say`, SAPI bzw. Speech-Dispatcher) und der Studio-Vorschau.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FocusSpeechNarrator(ScreenManager screens, Consumer<String> speaker)` | Erzeugt den Vorleser. | `screens`: Screen-Verwaltung, deren Fokus beschrieben wird<br>`speaker`: Sprachausgabe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String describe(UiNode node)` | Beschreibt ein Widget. | `node`: Widget | Vorlesetext | – |
| `void accept(String fallbackLabel)` | Wird von `ScreenManager` bei jedem Fokuswechsel aufgerufen. | `fallbackLabel` | – | – |
| `void audition(String speakerName, String line)` | Audition einer Dialogzeile (Vorschau ohne Spielablauf). | `speakerName`: Sprecher oder `null`<br>`line`: Zeile | – | – |
| `List<String> history()` | Liefert die zuletzt vorgelesenen Texte (Inhalt der Vorschau-Spalte). | – | Verlauf, ältester zuerst | – |

## `FocusTrapContainer`

```text
class FocusTrapContainer extends UiNode
```

Fokus-Käfig für Modals, Popovers und Drawer (`#1841`). Solange der Container sichtbar und aktiv ist, bewegt der `ScreenManager` den Tastatur- und Gamepad-Fokus (Tab, `Shift+Tab`, Pfeile, D-Pad, Stick) ausschließlich innerhalb dieses Teilbaums; liegt der Fokus beim Aktivieren außerhalb, wird er hineingezogen. Bei mehreren aktiven Käfigen gewinnt der zuletzt hinzugefügte, bei Verschachtelung der innerste. Kinder füllen den Inhaltsbereich.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FocusTrapContainer()` | Erzeugt einen aktiven Fokus-Käfig. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setTrapActive(boolean active)` | Schaltet den Käfig ein oder aus (z. B. für einen eingeklappten, noch sichtbaren Drawer). | `active`: neuer Zustand | – | – |
| `boolean isTrapActive()` | Liefert, ob der Käfig eingeschaltet ist. | – | `true` wenn aktiv | – |
| `static FocusTrapContainer findActive(UiNode node)` | Sucht den wirksamen Käfig eines Baums. | `node`: Wurzel (darf `null` sein) | wirksamer Käfig oder `null` | – |

## `FogOfWarMask`

```text
final class FogOfWarMask
```

Fog-of-War-Maske (`#1836`): ein Byte je Texel (`255` = verdeckt, `0` = aufgedeckt). Aufdecken läuft nur über das Begrenzungsrechteck des Kreises und merkt sich die geänderte Region für den Teil-Upload.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FogOfWarMask(int width, int height)` | Erzeugt eine vollständig verdeckte Maske. | `width`: Breite in Texeln (`> 0`)<br>`height`: Höhe in Texeln (`> 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean reveal(float cx, float cy, float radius, float feather)` | Deckt einen Kreis auf; der Rand ist über `feather` Texel weich. Bereits aufgedeckte Texel werden nie wieder dunkler. | `cx`: Mittelpunkt x in Texeln<br>`cy`: Mittelpunkt y in Texeln<br>`radius`: Radius in Texeln<br>`feather`: Breite des weichen Rands in Texeln | `true`, wenn sich mindestens ein Texel geändert hat | – |
| `int[] consumeDirtyRegion()` | Liefert die seit dem letzten Aufruf geänderte Region und setzt sie zurück. | – | `{x, y, breite, höhe}` oder `null`, wenn nichts geändert wurde | – |
| `int fogAt(int x, int y)` | Verdeckungswert eines Texels. | `x`: Spalte<br>`y`: Zeile | `0..255` | – |
| `int width()` | Breite. | – | Texel | – |
| `int height()` | Höhe. | – | Texel | – |

## `FoldingCodeView`

```text
class FoldingCodeView extends UiNode
```

Code-Ansicht mit Gutter, Falten (`#1248`) sowie Go-to-Definition und Find-All-References (`#1249`). Die Ansicht dient der Navigation; sie bearbeitet den Text nicht. Zeilen sind 1-basiert, Spalten 0-basiert. Tasten: Pfeile, Pos1/Ende, Bild auf/ab; `Ctrl+[`/`]` klappt am Cursor zu/auf, `Ctrl+Shift+[`/`]` alles zu/auf; `F12` springt zur Definition, `Shift+F12` sucht alle Verweise (`Ctrl` darf auch `Cmd` sein). `Ctrl+Klick` springt zur Definition; da Mausereignisse keine Modifier tragen, liefert diese der `BooleanSupplier`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LINE_HEIGHT` | `float` | `18.0` | Zeilenhöhe in logischen Pixeln. |
| `GUTTER_WIDTH` | `float` | `56.0` | Breite der Gutter-Spalte. |
| `CELL_WIDTH` | `float` | `8.0` | Breite einer Textspalte. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FoldingCodeView()` | Erzeugt eine leere Ansicht. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setDocument(Path path, String text)` | Lädt ein Dokument und klappt alles auf. | `path`: Datei (darf `null` sein)<br>`text`: Inhalt | – | – |
| `void setNavigation(ProjectSymbolIndex symbols, MultiModeCommandPalette.Navigator target, BooleanSupplier controlKeys)` | Verbindet Projektindex und Sprungziel für `F12`/`Ctrl+Klick`. | `symbols`: Projektindex<br>`target`: Empfänger für Sprünge (auch in andere Dateien)<br>`controlKeys`: liefert, ob Ctrl/Cmd gedrückt ist | – | – |
| `Path file()` | Datei des Dokuments. | – | Pfad oder `null` | – |
| `List<String> lines()` | Dokumentzeilen. | – | unveränderliche Liste | – |
| `long documentVersion()` | Zähler, der bei jedem neuen Dokument steigt. | – | Version | – |
| `List<CodeFoldRange> folds()` | Faltbare Bereiche. | – | Bereiche nach Kopfzeile | – |
| `boolean isCollapsed(int startLine)` | Ist der Bereich mit dieser Kopfzeile zugeklappt? | `startLine`: Kopfzeile | `true`, wenn zugeklappt | – |
| `boolean toggleFold(int startLine)` | Klappt den Bereich mit dieser Kopfzeile um. | `startLine`: Kopfzeile | `false`, wenn dort kein Bereich beginnt | – |
| `void collapseAll()` | Klappt alle Bereiche zu. | – | – | – |
| `void expandAll()` | Klappt alle Bereiche auf. | – | – | – |
| `int[] visibleLines()` | Sichtbare Dokumentzeilen in Anzeigereihenfolge. | – | Kopie der Zeilennummern | – |
| `int caretLine()` | Cursorzeile. | – | 1-basierte Zeile | – |
| `int caretColumn()` | Cursorspalte. | – | 0-basierte Spalte | – |
| `void jumpTo(int line, int column)` | Springt zu einer Zeile (Linter-, Definitions- oder Palettensprung) und klappt dabei jeden Bereich auf, der sie verbirgt. | `line`: 1-basierte Zielzeile (wird auf das Dokument begrenzt)<br>`column`: Spalte | – | – |
| `void centerOn(int line)` | Zentriert die Ansicht auf eine Zeile, ohne Cursor oder Falten zu ändern. | `line`: 1-basierte Zeile | – | – |
| `int firstShownLine()` | Erste angezeigte Dokumentzeile. | – | 1-basierte Zeile | – |
| `int lastShownLine()` | Letzte angezeigte Dokumentzeile. | – | 1-basierte Zeile | – |
| `boolean goToDefinition()` | Springt zur Definition des Symbols an der Cursorposition. | – | `true`, wenn eine Definition gefunden wurde | – |
| `Map<Path, List<ProjectSymbolIndex.Occurrence>> findReferences()` | Sucht alle Verweise auf das Symbol an der Cursorposition. | – | Verweise gruppiert nach Datei (leer ohne Symbol) | – |
| `Map<Path, List<ProjectSymbolIndex.Occurrence>> references()` | Ergebnis der letzten Verweissuche. | – | Verweise gruppiert nach Datei | – |
| `List<String> shownText()` | Texte der aktuell angezeigten Zeilen, wie sie gezeichnet werden (zugeklappte mit Vorschau). | – | Zeilentexte von oben nach unten | – |

## `Frame`

```text
class Frame extends UiNode
```

Styled panel container defaulting to a Dark-Slate `ThemePalette#PANEL_SURFACE` rounded box with a 1px `ThemePalette#BORDER` outline, or rendering a custom `NineSliceDrawable`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_CORNER_RADIUS` | `float` | `8.0` | Default corner radius in logical pixels. |
| `DEFAULT_BORDER_THICKNESS` | `float` | `1.0` | Default border thickness in logical pixels. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Frame()` | Creates a `Frame` with Dark-Slate surface and border styling. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Frame setNineSlice(NineSliceDrawable nineSlice)` | Attaches a `NineSliceDrawable` texture frame (or `null` to revert to Dark-Slate box). | `nineSlice`: nine-slice drawable (nullable) | `this` | – |
| `NineSliceDrawable getNineSlice()` | Returns attached `NineSliceDrawable`, or `null`. | – | attached `NineSliceDrawable`, or `null` | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |

## `FrameBudgetGraph`

```text
final class FrameBudgetGraph extends UiNode
```

CPU-Frame-Budget-Graph über die letzten `{@value #HISTORY}` Frames mit zwei Budgetlinien (`#1244`). Oben stehen die Balken (neuester Frame rechts), unten der Call-Tree des per Klick eingefrorenen Ausreißers. Ausreißer sind Frames über dem Hauptbudget (rot); nur sie sind anklickbar. Die Auswahl hält eine eigene Referenz auf den Frame und bleibt deshalb auch bestehen, wenn dieser aus der Historie herausläuft.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `HISTORY` | `int` | `240` | Anzahl gehaltener Frames. |
| `GRAPH_FRACTION` | `float` | `0.5` | Anteil der Widget-Höhe, den die Balken belegen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FrameBudgetGraph()` | Erzeugt einen leeren Graphen mit den Budgets 16,6 ms und 8,3 ms. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `FrameBudgetGraph setBudgetsMillis(double budget, double strict)` | Setzt die beiden Budgetlinien. | `budget`: Hauptbudget in ms (darüber gilt ein Frame als Ausreißer)<br>`strict`: strengeres Budget in ms | `this` | `IllegalArgumentException`: wenn nicht `0 < strict <= budget` gilt |
| `void addFrame(long durationNanos, List<FrameBudgetGraph.Zone> zones)` | Nimmt einen Frame auf; der älteste fällt nach `{@value #HISTORY}` Frames heraus. | `durationNanos`: Frame-Dauer<br>`zones`: Wurzelzonen des Frames | – | – |
| `void addFrame(FrameProfiler profiler, long durationNanos)` | Übernimmt den zuletzt beendeten Frame eines `FrameProfiler`. | `profiler`: Profiler nach `FrameProfiler#endFrame()`<br>`durationNanos`: Frame-Dauer | – | – |
| `List<FrameBudgetGraph.FrameSample> frames()` | Frames der Historie, ältester zuerst. | – | Kopie | – |
| `String barColorHex(FrameBudgetGraph.FrameSample frame)` | Balkenfarbe eines Frames. | `frame`: Frame | Hex-Farbe: rot über dem Hauptbudget, gelb über dem strengen Budget, sonst grün | – |
| `Rect2f barBounds(int position)` | Bildschirmrechteck des Balkens eines Frames im aktuellen Layout. | `position`: Position in `frames()` | Rechteck in Canvas-Koordinaten | – |
| `Rect2f graphBounds()` | Fläche der Balken. | – | oberer Teil der Widget-Grenzen | – |
| `Optional<FrameBudgetGraph.FrameSample> frozenFrame()` | Eingefrorener Ausreißer. | – | Frame, falls per Klick gewählt | – |
| `List<String> culpritPath()` | Verursachende Zone des eingefrorenen Frames: die Zone mit der größten Eigenzeit. | – | Pfad von der Wurzel bis zur Zone; leer, wenn nichts eingefroren ist oder die meiste Zeit außerhalb aller Zonen liegt | – |
| `List<String> detailLines()` | Textzeilen des Call-Trees, wie sie unter dem Graphen gezeichnet werden. | – | Zeilen; die verursachende Zone trägt den Zusatz `<== Ursache` | – |

## `FrameBudgetGraph.FrameSample`

```text
static final record FrameBudgetGraph.FrameSample
```

Ein Frame der Historie.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `index` | `long` | fortlaufende Frame-Nummer |
| `durationNanos` | `long` | Frame-Dauer |
| `zones` | `List<FrameBudgetGraph.Zone>` | Wurzelzonen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FrameSample(long index, long durationNanos, List<FrameBudgetGraph.Zone> zones)` | Kopiert die Zonenliste. | `index`<br>`durationNanos`<br>`zones` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long index()` | – | – | – | – |
| `long durationNanos()` | – | – | – | – |
| `List<FrameBudgetGraph.Zone> zones()` | – | – | – | – |

## `FrameBudgetGraph.Zone`

```text
static final record FrameBudgetGraph.Zone
```

Eine gemessene Zone.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Subsystem-/Zonenname |
| `durationNanos` | `long` | Dauer inklusive Kindzonen |
| `children` | `List<FrameBudgetGraph.Zone>` | Kindzonen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Zone(String name, long durationNanos, List<FrameBudgetGraph.Zone> children)` | Kopiert die Kindliste. | `name`<br>`durationNanos`<br>`children` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long selfNanos()` | Eigenzeit ohne Kindzonen. | – | Nanosekunden | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `long durationNanos()` | – | – | – | – |
| `List<FrameBudgetGraph.Zone> children()` | – | – | – | – |

## `GalleryScreen`

```text
class GalleryScreen extends Screen
```

Built-in Dark-Slate CG Gallery screen (`Z = 400`, modal) powered by `GalleryManager`, supporting unlocked/locked CG cards, multi-variation cycling, and full-screen zoom mode.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"gallery"` | Canonical screen registry name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GalleryScreen(ScriptSession session, ScreenManager screenManager)` | Creates a `GalleryScreen` bound to `session` and `screenManager`. | `session`: active script session<br>`screenManager`: UI screen manager | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onShow()` | – | – | – | – |
| `void refreshGallery()` | Reloads gallery entries from `GalleryManager` and updates cards and viewer state. | – | – | – |
| `void selectEntry(GalleryManager.GalleryEntry entry)` | Selects an unlocked gallery entry and resets variation index to `0`. | `entry`: gallery entry to select | – | – |
| `void stepVariation(int delta)` | Cycles the active variation index by `delta` (`-1` or `+1`). | `delta`: relative step offset | – | – |
| `void toggleZoom()` | Toggles full-screen CG zoom mode when an entry is selected. | – | – | – |
| `void setZoomed(boolean zoomed)` | Sets the zoomed value. | `zoomed`: the zoomed argument | – | – |
| `boolean isZoomed()` | Returns whether zoomed is active. | – | the resulting value | – |
| `List<GalleryScreen.GalleryCardView> getCardViews()` | Returns the cardViews value. | – | the resulting value | – |
| `GalleryManager.GalleryEntry getSelectedEntry()` | Returns the selectedEntry value. | – | the resulting value | – |
| `int getVariationIndex()` | Returns the variationIndex value. | – | the resulting value | – |
| `String getActiveVariationPath()` | Returns the activeVariationPath value. | – | the resulting value | – |

## `GalleryScreen.GalleryCardView`

```text
static final class GalleryScreen.GalleryCardView
```

Card view model for a gallery entry.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `GalleryManager.GalleryEntry getEntry()` | Returns the entry value. | – | the resulting value | – |
| `boolean isUnlocked()` | Returns whether unlocked is active. | – | the resulting value | – |
| `TextButton getSelectButton()` | Returns the selectButton value. | – | the resulting value | – |
| `String getDisplayedAssetPath()` | Returns the displayedAssetPath value. | – | the resulting value | – |

## `GamepadHintScreen`

```text
final class GamepadHintScreen extends Screen
```

Tastensymbol-Leiste für das Gamepad am oberen Rand. Die `{action:…}`-Tags löst der `ActionGlyphResolver` passend zum Controller auf; sichtbar nur, solange ein Gamepad benutzt wird.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"gamepad_hint"` | Screen-Name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GamepadHintScreen()` | Erzeugt die Leiste (verdeckt keine Eingaben). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static InputActionStack padActions()` | Liefert die Gamepad-Belegung des Spiels als Action-Set-Stapel für die Symbolauflösung. | – | Stapel mit einem Set | – |

## `GamepadNavigationCapture`

```text
interface GamepadNavigationCapture
```

Fokussierte Widgets, die Gamepad-Navigation selbst verbrauchen (z. B. der Greifmodus, `#1864`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean navigate(GamepadNavigationRouter.NavigationDirection direction)` | Behandelt ein Navigationsereignis. | `direction`: Richtung, Bestätigen oder Abbrechen | `true`, wenn verbraucht; sonst verschiebt der `ScreenManager` den Fokus | – |

## `GamepadVirtualCursor`

```text
final class GamepadVirtualCursor
```

Magnetischer Gamepad-Virtual-Cursor (`#1850`): steuert einen optionalen Zeiger per Analogstick für Inventar-Rätsel und Weltkarten. Die Zeigergeschwindigkeit folgt der Stick-Auslenkung (`speed * deflection^curve`, Totzone abgezogen und neu skaliert). Über Interaktionszielen greift die Gravitationsdämpfung: Je näher der Zeiger einem Ziel-Rechteck kommt, desto stärker wird die Geschwindigkeit auf `getMinSpeedFactor()` reduziert (glatte Kurve, im Ziel konstant). Die Dämpfung ändert nur die Geschwindigkeit, nie die Richtung; der Zeiger lässt sich jederzeit aus dem Ziel herausbewegen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_SPEED` | `float` | `900.0` | Standardgeschwindigkeit bei voller Auslenkung in logischen Pixeln pro Sekunde. |
| `DEFAULT_DEAD_ZONE` | `float` | `0.15` | Standard-Totzone des Sticks. |
| `DEFAULT_MAGNET_RADIUS` | `float` | `60.0` | Standardradius der Dämpfungszone um ein Ziel. |
| `DEFAULT_MIN_SPEED_FACTOR` | `float` | `0.3` | Standardfaktor im Ziel (Restgeschwindigkeit). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GamepadVirtualCursor()` | Erzeugt einen Cursor in der Mitte der Standardfläche `1920x1080`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float getX()` | Liefert die X-Position. | – | logische X-Koordinate | – |
| `float getY()` | Liefert die Y-Position. | – | logische Y-Koordinate | – |
| `void setPosition(float newX, float newY)` | Setzt die Position (wird an die Fläche geklemmt). | `newX`: X-Koordinate<br>`newY`: Y-Koordinate | – | – |
| `void setArea(Rect2f newArea)` | Setzt die begehbare Fläche (typisch der logische Canvas). | `newArea`: Fläche | – | – |
| `void setSpeed(float pixelsPerSecond)` | Setzt die Geschwindigkeit bei voller Auslenkung. | `pixelsPerSecond`: Pixel pro Sekunde (`> 0`) | – | – |
| `void setDeadZone(float zone)` | Setzt die Totzone. | `zone`: Totzone in `[0, 1)` | – | – |
| `void setCurve(float exponent)` | Setzt den Exponenten der Auslenkungskurve (`1` linear, größer: feinere Kontrolle nahe der Mitte). | `exponent`: Exponent (`>= 1`) | – | – |
| `void setMagnetism(float radius, float minSpeedFactor)` | Konfiguriert die Gravitationsdämpfung. | `radius`: Radius der Dämpfungszone um ein Ziel (`>= 0`)<br>`minSpeedFactor`: Geschwindigkeitsfaktor im Ziel (`(0, 1]`) | – | – |
| `float getMinSpeedFactor()` | Liefert den Geschwindigkeitsfaktor im Ziel. | – | Faktor in `(0, 1]` | – |
| `float getMagnetRadius()` | Liefert den Radius der Dämpfungszone. | – | Radius in logischen Pixeln | – |
| `void setMagnetismEnabled(boolean enabled)` | Schaltet die Dämpfung ein oder aus. | `enabled`: `true` für magnetisches Verhalten | – | – |
| `boolean isMagnetismEnabled()` | Liefert, ob die Dämpfung aktiv ist. | – | `true`, wenn aktiv | – |
| `void setTargets(List<Rect2f> newTargets)` | Setzt feste Interaktionsziele. | `newTargets`: Ziel-Rechtecke in logischen Koordinaten | – | – |
| `void setTargetSource(Supplier<List<Rect2f>> source)` | Setzt eine Quelle, die vor jedem `update(double, float, float)` die Ziele liefert. | `source`: Lieferant der Ziel-Rechtecke | – | – |
| `static List<Rect2f> collectTargets(UiNode root)` | Sammelt die Bounds aller sichtbaren, aktiven, fokussierbaren Knoten unterhalb von `root` als Ziele. | `root`: Wurzelknoten eines Screens | Ziel-Rechtecke | – |
| `float distanceToNearestTarget()` | Liefert den Abstand des Zeigers zum nächsten Ziel (`0` innerhalb). | – | Abstand in logischen Pixeln oder `Float#POSITIVE_INFINITY` ohne Ziele | – |
| `Rect2f targetUnderCursor()` | Liefert das Ziel unter dem Zeiger. | – | Ziel-Rechteck oder `null` | – |
| `float currentSpeedFactor()` | Liefert den aktuellen Dämpfungsfaktor an der Zeigerposition. | – | Faktor in `[minSpeedFactor, 1]` | – |
| `void update(double dt, float stickX, float stickY)` | Bewegt den Zeiger um einen Zeitschritt. | `dt`: Zeitschritt in Sekunden<br>`stickX`: Stick-X in `[-1, 1]`<br>`stickY`: Stick-Y in `[-1, 1]`, GLFW-Konvention (positiv nach unten) | – | – |
| `boolean poll(double dt, InputManager input, UiNode root)` | Liest linken Stick und `A` des aktiven Gamepads, bewegt den Zeiger und klickt bei `A`. | `dt`: Zeitschritt in Sekunden<br>`input`: Eingabezustand<br>`root`: Wurzelknoten, an den der Klick gesendet wird (darf `null` sein) | `true`, wenn ein Klick ausgelöst und von einem Knoten verarbeitet wurde | – |
| `boolean click(UiNode root)` | Sendet einen linken Mausklick an der Zeigerposition an `root`. | `root`: Wurzelknoten | `true`, wenn der Klick verarbeitet wurde | – |
| `void setVisible(boolean show)` | Schaltet die Darstellung des Zeigers. | `show`: `true` für sichtbar | – | – |
| `void render(RenderPipeline2D pipeline)` | Zeichnet den Zeiger als Ring mit Mittelpunkt; im Ziel in Akzentfarbe. | `pipeline`: aktive 2D-Pipeline (darf `null` sein) | – | – |

## `GameRuntimeCoordinator`

```text
final class GameRuntimeCoordinator implements GameHost
```

Full gameplay runtime coordinator hosted by `EngineApplication`. Wires `ProjectScanner`, `ScriptSession`, `AudioEngine`, `LipSyncAnalyzer`, `TextToSpeechService`, `AnimationEngine`, `TransitionManager`, `FontManager`, `TextureManager`, `ScreenManager`, all three dialogue screens (ADV/NVL/Bubble), all built-in Dark-Slate screens, accessibility shortcuts, and (in Studio mode only) dynamic developer overlays.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GameRuntimeCoordinator()` | Creates a new `GameRuntimeCoordinator` instance. | – | – |
| `GameRuntimeCoordinator(boolean autoStartMainMenu)` | Creates a new `GameRuntimeCoordinator` instance. | `autoStartMainMenu`: the autoStartMainMenu argument | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void init(EngineApplication app, boolean glEnabled)` | – | `app`<br>`glEnabled` | – | – |
| `void dispatchScreenAction(String action)` | Dispatches a declarative screen action expression (`Start()`, `ShowMenu(...)`, `Jump(...)`, `QuickSave()`, `QuickLoad()`, `Return()`, `Quit()`). | `action`: action expression string (nullable) | – | – |
| `String resolvePrimaryMainMenuScreenName()` | Resolves which main menu screen leads (`MainMenuScreen.SCREEN_NAME` or a custom `.vjava` screen such as `template_main_menu`) according to `de.swfdtf.core.ProjectDescriptor#isUseCustomMainMenuScreen()` (`#0341`). | – | leading main menu screen identifier | – |
| `void showPrimaryMainMenu()` | Displays the leading main menu screen while ensuring any alternative built-in or custom main menu screen stays hidden so both never overlap (`#0341`). | – | – | – |
| `void setUseCustomMainMenuScreen(boolean useCustom)` | Toggles live between the built-in Dark Slate main menu and custom `.vjava` `template_main_menu` without double overlap (`#0341`). | `useCustom`: `true` to let custom `.vjava` main menu lead | – | – |
| `void setPlatformOverlayOpen(boolean open)` | – | `open` | – | – |
| `void update(double dt, InputManager input)` | – | `dt`<br>`input` | – | – |
| `void onOrientationChanged(ScreenOrientation orientation, int width, int height)` | – | `orientation`<br>`width`<br>`height` | – | – |
| `void setSimulationPaused(boolean paused)` | Hält die Spielsimulation an; die Oberfläche bleibt bedienbar (`#1354`). | `paused`: `true` zum Anhalten | – | – |
| `boolean isSimulationPaused()` | Liefert, ob die Simulation angehalten ist. | – | `true` bei Pause | – |
| `void setStudioMinimized(boolean minimized)` | – | `minimized` | – | – |
| `void renderUi(double elapsedSeconds)` | – | `elapsedSeconds` | – | – |
| `void onReload()` | – | – | – | – |
| `void dispose()` | – | – | – | – |
| `boolean stageWalking()` | Ob gerade mit Figur und Kamera in der 3D-Welt gespielt wird (Bildschirmknoepfe fuer Finger zeigen). | – | `true` beim Laufen ohne Menue | – |
| `boolean stageTakesTouch(float x, float y)` | Ob ein neu aufgesetzter Finger an dieser Stelle die Buehne steuert statt die Oberflaeche zu bedienen. Die Plattform entscheidet das beim Aufsetzen und behaelt es bis zum Abheben. | `x`: logische Koordinate, in schwarzen Balken auch ausserhalb<br>`y`: logische Koordinate | `true`: weiter mit `stageTouch`, sonst als Maus melden | – |
| `void stageTouch(long id, Stage3DInput.Phase phase, float x, float y)` | Ein Finger auf der Buehne, mehrere gleichzeitig (links Stick, rechts Wischen). Wirkt im naechsten Bild. | `id`: Finger, ab 1<br>`phase`: Art<br>`x`: logische Koordinate<br>`y`: logische Koordinate | – | – |
| `void releaseStageTouches()` | Bricht alle Finger auf der Buehne ab, ohne dass das als Antippen zaehlt. | – | – | – |
| `void stageInteract()` | Interagieren ueber einen Bildschirmknopf, wirkt wie `E`. | – | – | – |
| `void setStageQuality(Stage3DQuality quality)` | Regelt Aufloesung und Schatten der Buehne nach der Bildzeit; ohne Buehnenanzeige ohne Wirkung. | `quality`: Regler oder `null` | – | – |
| `ScriptSession getSession()` | Returns the session value. | – | the resulting value | – |
| `UiAudioThemeSheet getUiAudioTheme()` | Liefert das UI-Audio-Theme; Überschreiben wirkt sofort (`#1946`). | – | Audio-Theme | – |
| `UiThemeTokenSheet getThemeSheet()` | Liefert das Theme-Token-Sheet der `.vjava`-Screens (`#1842`). | – | Token-Sheet | – |
| `ScreenManager getScreenManager()` | Returns the screenManager value. | – | the resulting value | – |
| `AudioEngine getAudioEngine()` | Returns the audioEngine value. | – | the resulting value | – |
| `FontManager getFontManager()` | Returns the fontManager value. | – | the resulting value | – |
| `TextureManager getTextureManager()` | Returns the textureManager value. | – | the resulting value | – |
| `AnimationEngine getAnimationEngine()` | Returns the animationEngine value. | – | the resulting value | – |
| `TransitionManager getTransitionManager()` | Returns the transitionManager value. | – | the resulting value | – |
| `LipSyncAnalyzer getLipSyncAnalyzer()` | Returns the lipSyncAnalyzer value. | – | the resulting value | – |
| `TextToSpeechService getTtsService()` | Returns the ttsService value. | – | the resulting value | – |
| `MainMenuScreen getMainMenuScreen()` | Returns the mainMenuScreen value. | – | the resulting value | – |
| `AdvDialogueScreen getAdvScreen()` | Returns the advScreen value. | – | the resulting value | – |
| `NvlDialogueScreen getNvlScreen()` | Returns the nvlScreen value. | – | the resulting value | – |
| `BubbleDialogueScreen getBubbleScreen()` | Returns the bubbleScreen value. | – | the resulting value | – |
| `ChoiceMenuScreen getChoiceMenuScreen()` | Returns the choiceMenuScreen value. | – | the resulting value | – |
| `PreferencesScreen getPreferencesScreen()` | Returns the preferencesScreen value. | – | the resulting value | – |
| `NotificationToastOverlay getToastOverlay()` | Returns the toastOverlay value. | – | the resulting value | – |
| `AutoSaveScheduler getAutoSaveScheduler()` | Returns the wired auto-save scheduler instance. | – | active `AutoSaveScheduler`, or `null` before `init` | – |

## `GlfwImeBridge`

```text
final class GlfwImeBridge implements RichCodeTextArea.ImeBridge, AutoCloseable
```

Bindet `RichCodeTextArea` an die GLFW-IME-Schnittstelle (`#1844`): Preedit-Callbacks füllen den Preedit-Text des Feldes, und das Cursor-Rechteck des Feldes wird mit `glfwSetPreeditCursorRectangle` an das Betriebssystem gemeldet, damit es das Kandidatenfenster dort platziert. Die Umrechnung von logischen Koordinaten (Canvas, z. B. `1920x1080`) in GLFW-Fensterkoordinaten berücksichtigt Letterbox-Viewport und Retina-Skalierung (`toWindowRect`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlfwImeBridge(long window, Supplier<Rect2f> letterbox, float logicalWidth, float logicalHeight)` | Erzeugt die Anbindung. | `window`: GLFW-Fenster<br>`letterbox`: Lieferant des Letterbox-Viewports in Framebuffer-Pixeln (z. B. `RenderPipeline2D#getLastLetterboxViewport`)<br>`logicalWidth`: Breite des logischen Canvas<br>`logicalHeight`: Höhe des logischen Canvas | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int[] toWindowRect(Rect2f logical, Rect2f letterbox, float logicalW, float logicalH, int[] framebuffer, int[] windowSize)` | Rechnet ein logisches Rechteck in GLFW-Fensterkoordinaten (Bildschirmkoordinaten der Inhaltsfläche) um. | `logical`: Rechteck im logischen Canvas<br>`letterbox`: Viewport des Canvas im Framebuffer (Pixel)<br>`logicalW`: Breite des Canvas<br>`logicalH`: Höhe des Canvas<br>`framebuffer`: Framebuffer-Größe `{Breite, Höhe}` in Pixeln<br>`windowSize`: Fenstergröße `{Breite, Höhe}` in Bildschirmkoordinaten | `{x, y, Breite, Höhe}`; Breite und Höhe mindestens `1`; die Unterkante entspricht der umgerechneten Unterkante des Eingaberechtecks | – |
| `void install(RichCodeTextArea area)` | Schaltet die IME für das Fenster ein, registriert den Preedit-Callback und meldet das aktuelle Rechteck. | `area`: Eingabefeld, das Preedit-Text und Cursor-Rechteck liefert | – | – |
| `void setPreeditCursorRectangle(Rect2f logicalRect)` | – | `logicalRect` | – | – |
| `int[] lastReportedRect()` | Liefert das zuletzt an GLFW gemeldete Rechteck. | – | `{x, y, Breite, Höhe}` oder leeres Array vor der ersten Meldung | – |
| `void close()` | – | – | – | – |

## `GlfwNativeWindowBackend`

```text
final class GlfwNativeWindowBackend implements NativeWindowBackend
```

Native Implementierung von `NativeWindowBackend` über GLFW und OpenGL 3.3 Core (`#1223`). Jedes Fenster erhält einen eigenen Kontext, der per `glfwCreateWindow(..., share)` in die Share-Group des Studio-Hauptfensters aufgenommen wird; Texturen, Puffer und das Shader-Programm werden geteilt, VAOs je Kontext angelegt. GL-Funktionszeiger werden je Kontext über `GLCapabilities` verwaltet. GLFW muss initialisiert sein und alle Aufrufe müssen auf dem Hauptthread erfolgen (macOS: `-XstartOnFirstThread`). Headless nicht testbar; die Logik wird über `SimulatedGlWindowBackend` geprüft.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlfwNativeWindowBackend()` | Erzeugt das Backend (GLFW muss bereits initialisiert sein). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<NativeWindowBackend.MonitorDescriptor> monitors()` | – | – | – | – |
| `long createWindow(String title, int x, int y, int width, int height, long shareWith)` | – | `title`<br>`x`<br>`y`<br>`width`<br>`height`<br>`shareWith` | – | – |
| `boolean closeRequested(long window)` | – | `window` | – | – |
| `void destroyWindow(long window)` | – | `window` | – | – |
| `void setWindowPosition(long window, int x, int y)` | – | `window`<br>`x`<br>`y` | – | – |
| `void setWindowSize(long window, int width, int height)` | – | `window`<br>`width`<br>`height` | – | – |
| `void setMonitorListener(Runnable listener)` | – | `listener` | – | – |
| `int[] framebufferSize(long window)` | – | `window` | – | – |
| `void makeContextCurrent(long window)` | – | `window` | – | – |
| `void swapBuffers(long window)` | – | `window` | – | – |
| `int createTexture(int width, int height)` | – | `width`<br>`height` | – | – |
| `int createBuffer(float[] data)` | – | `data` | – | – |
| `int createVertexArray(int buffer)` | – | `buffer` | – | – |
| `void viewport(int x, int y, int width, int height)` | – | `x`<br>`y`<br>`width`<br>`height` | – | – |
| `void drawTextured(int vertexArray, int texture, int vertexCount)` | – | `vertexArray`<br>`texture`<br>`vertexCount` | – | – |
| `int getError()` | – | – | – | – |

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
