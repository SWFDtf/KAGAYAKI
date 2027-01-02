# `de.swfdtf.ui`: ColorPickerPopover bis FoldingCodeView

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `ColorPickerPopover`

```text
final class ColorPickerPopover extends UiNode
```

Farbwähler mit Sättigungs-/Helligkeitsfeld, Farbton-Regler, Pipette, Hex-, RGBA- und OKLCH-Eingabe sowie WCAG-Kontrast-Plakette (`#1898`). Einzige Wahrheit sind OKLCH und Alpha; Hex und RGBA werden daraus abgeleitet. Eine Eingabe, die der angezeigten Farbe entspricht, ändert den OKLCH-Wert nicht.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ColorPickerPopover(Supplier<String> sampler)` | Erzeugt den Wähler. | `sampler`: liefert die Farbe unter der Pipette als `#rrggbb` oder `null` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `OklchColor color()` | Aktuelle Farbe. | – | OKLCH-Wert | – |
| `void setColor(OklchColor value)` | Setzt den OKLCH-Wert. | `value`: Farbe | – | – |
| `void setAlpha255(int value)` | Setzt die Deckkraft. | `value`: `0..255` | – | – |
| `String hex()` | Hex-Darstellung. | – | `#rrggbb`, bei Transparenz `#rrggbbaa` | – |
| `int[] rgba()` | RGBA-Darstellung. | – | vier Werte `0..255` | – |
| `boolean setHex(String value)` | Übernimmt eine Hex-Eingabe. | `value`: `#rrggbb` oder `#rrggbbaa` | `false` bei ungültiger Eingabe | – |
| `void setRgba(int r, int g, int b, int a)` | Übernimmt eine RGBA-Eingabe. | `r`: Rot<br>`g`: Grün<br>`b`: Blau<br>`a`: Alpha, jeweils `0..255` | – | – |
| `void setHsb(double hueDegrees, double saturation, double brightness)` | Setzt Sättigung und Helligkeit beim aktuellen HSB-Farbton. | `hueDegrees`: HSB-Farbton<br>`saturation`: `[0, 1]`<br>`brightness`: `[0, 1]` | – | – |
| `double[] hsb()` | Aktuelle HSB-Werte der angezeigten Farbe. | – | Farbton in Grad, Sättigung, Helligkeit | – |
| `void setContrastBackground(String hex)` | Setzt die Hintergrundfarbe der Kontrastprüfung. | `hex`: `#rrggbb` | – | – |
| `double contrastRatio()` | Kontrast der (auf den Hintergrund komponierten) Farbe. | – | Verhältnis | – |
| `String contrastBadge()` | Text der Kontrast-Plakette. | – | Verhältnis mit Stufe | – |
| `TextInput hexInput()` | Hex-Eingabefeld. | – | Feld | – |
| `TextInput rgbaInput()` | RGBA-Eingabefeld (`r, g, b, a`). | – | Feld | – |
| `TextInput oklchInput()` | OKLCH-Eingabefeld (`L C H`). | – | Feld | – |
| `Rect2f fieldBounds()` | Sättigungs-/Helligkeitsfeld. | – | Rechteck | – |
| `Rect2f hueBounds()` | Farbton-Regler. | – | Rechteck | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |

## `CompassBarWidget`

```text
class CompassBarWidget extends UiNode
```

Horizontales 360°-Kompassband (`#1837`). Azimute zählen im Uhrzeigersinn ab Norden (`-Z`), Osten ist `+X`. Das Band zeigt den Ausschnitt `Blickrichtung ± Sichtfeld/2`; alle Winkeldifferenzen laufen über den kürzesten Weg in `[-180°, 180°)`, daher gibt es beim Übergang `359.9° → 0.1°` keinen Sprung. Die angezeigte Blickrichtung folgt dem Ziel in `update(double)` exponentiell geglättet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CompassBarWidget()` | Erzeugt ein leeres Kompassband mit 180° Sichtfeld. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float normalize(float degrees)` | Normalisiert einen Winkel auf `[0°, 360°)`. | `degrees`: Winkel | normalisierter Winkel | – |
| `static float shortestDelta(float from, float to)` | Kürzeste vorzeichenbehaftete Differenz von `from` nach `to`. | `from`: Startwinkel<br>`to`: Zielwinkel | Differenz in `[-180°, 180°)` | – |
| `static float azimuthOf(float dx, float dz)` | Berechnet den Azimut einer Weltrichtung in der XZ-Ebene. | `dx`: Ost-Anteil<br>`dz`: Süd-Anteil | Azimut in `[0°, 360°)` | – |
| `void setHeading(float degrees)` | Setzt die Ziel-Blickrichtung; die Anzeige gleitet in `update(double)` dorthin. | `degrees`: Azimut | – | – |
| `void setForward(Vector3fc forward)` | Setzt die Ziel-Blickrichtung aus einem Kamera-Vorwärtsvektor. | `forward`: Vorwärtsrichtung in Weltkoordinaten | – | – |
| `void snapHeading(float degrees)` | Setzt die Blickrichtung ohne Glättung. | `degrees`: Azimut | – | – |
| `float getHeading()` | Liefert die angezeigte Blickrichtung. | – | Azimut in `[0°, 360°)` | – |
| `void setSmoothingRate(float rate)` | Setzt die Glättungsrate (größer = schneller). | `rate`: Rate pro Sekunde | – | – |
| `void setFieldOfView(float degrees)` | Setzt den sichtbaren Winkelausschnitt. | `degrees`: Sichtfeld in `[10°, 360°]` | – | – |
| `void setObserverPosition(Vector3fc position)` | Setzt die Position des Beobachters. | `position`: Weltposition | – | – |
| `void putMarker(String id, CompassBarWidget.MarkerKind kind, Vector3fc position)` | Legt einen Marker an oder verschiebt ihn. | `id`: eindeutige ID<br>`kind`: Art<br>`position`: Weltposition | – | – |
| `void removeMarker(String id)` | Entfernt einen Marker. | `id`: Marker-ID | – | – |
| `List<CompassBarWidget.Projection> visibleMarkers()` | Liefert die sichtbaren Marker mit Position im aktuellen Layout. | – | Projektionen in Einfügereihenfolge | – |
| `List<CompassBarWidget.Projection> visibleCardinals()` | Liefert die sichtbaren Himmelsrichtungen. | – | Projektionen | – |
| `float projectX(float azimuth)` | Projiziert einen Azimut auf das Band. | `azimuth`: Azimut | Bildschirm-X oder `NaN` außerhalb des Sichtfelds | – |
| `void update(double dt)` | – | `dt` | – | – |

## `CompassBarWidget.MarkerKind`

```text
static final enum CompassBarWidget.MarkerKind
```

Art eines Markers (bestimmt die Farbe).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WAYPOINT` | Wegpunkt. |
| `NPC` | Nicht-Spieler-Figur. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CompassBarWidget.MarkerKind[] values()` | – | – | – | – |
| `static CompassBarWidget.MarkerKind valueOf(String name)` | – | `name` | – | – |

## `CompassBarWidget.Projection`

```text
static final record CompassBarWidget.Projection
```

Sichtbarer Marker oder Himmelsrichtung im Band.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Marker-ID bzw. Himmelsrichtungskürzel |
| `x` | `float` | Bildschirm-X der Mitte |
| `badge` | `String` | Entfernungstext, leer bei Himmelsrichtungen |
| `distance` | `float` | Entfernung in Welteinheiten, `0` bei Himmelsrichtungen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Projection(String id, float x, String badge, float distance)` | – | `id`<br>`x`<br>`badge`<br>`distance` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `String badge()` | – | – | – | – |
| `float distance()` | – | – | – | – |

## `ComponentSlotCompiler`

```text
final class ComponentSlotCompiler
```

Wiederverwendbare `.vjava`-Komponenten mit Slot-Projektion (`#1931`). `@component Card(title):` definiert eine Vorlage; `component "Card" title="x":` setzt sie ein. `slot "name":` markiert die Einfügestelle (Kinder = Ersatzinhalt), `fill "name":` liefert Inhalt, übrige Kinder gehen in `slot "default":`. Parameter sind nur in der eigenen Vorlage sichtbar (`{title}` bzw. in `bind(...)`; `name=$player.name` bindet an den Zustand); Slot-Inhalt wird im Scope des Aufrufers aufgelöst. `style "textbutton":` gilt nur für die eigenen Knoten. `on "aktion" do="neu":` behandelt aufsteigende Aktionen (innen zuerst) und stoppt sie; mit `propagate=true` steigt die ursprüngliche Aktion weiter.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ComponentSlotCompiler parse(Path file, String source)` | Liest Komponenten und Screens aus einer Quelle. | `file`: Dateiname für Meldungen<br>`source`: `.vjava`-Text | Compiler | – |
| `VJavaAst.ScreenDef expand(String screenName)` | Löst alle Komponenten eines Screens auf. | `screenName`: Screen | Screen-Definition ohne Komponenten | – |
| `Screen build(String screenName, ScriptRuntime runtime, Consumer<String> dispatcher)` | Baut den Screen; Aktionen durchlaufen die Handler der umgebenden Komponenten. | `screenName`: Screen<br>`runtime`: Laufzeit oder `null`<br>`dispatcher`: Empfänger der Aktionen | Screen | – |

## `CompoundClip`

```text
final class CompoundClip
```

Wiederverwendbarer `sequence`-Clip mit mehreren Spuren, verschachtelten Unterclips und Zeit-Kurve (`#1336`). Gespeichert werden die Quellzeiten; die wirksamen Zeiten werden bei `flatten` daraus berechnet, also driftfrei. Kürzen auf 50 % halbiert damit alle inneren Zeitpunkte, auch die der Unterclips. Die Zeit-Kurve bildet den Quellfortschritt `[0,1]` stückweise linear auf den Wiedergabefortschritt `[0,1]` ab; eine flache Steigung beschleunigt, eine steile verlangsamt, eine fallende Kurve spielt rückwärts.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CompoundClip(String name, double sourceDuration)` | Erzeugt einen leeren Clip. | `name`: Name<br>`sourceDuration`: Quelldauer in Sekunden (`> 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CompoundClip of(String name, SceneTimeline timeline, double duration)` | Kapselt eine bestehende Zeitleiste. | `name`: Name<br>`timeline`: Spuren<br>`duration`: Dauer in Sekunden | Clip | – |
| `String name()` | Liefert den Namen. | – | Name | – |
| `double duration()` | Liefert die aktuelle Dauer. | – | Sekunden | – |
| `void setDuration(double seconds)` | Setzt die Dauer (Kürzen oder Strecken). | `seconds`: Sekunden (`> 0`) | – | – |
| `void nest(CompoundClip clip, double offset)` | Verschachtelt einen Unterclip. | `clip`: Unterclip<br>`offset`: Start in Quellsekunden dieses Clips | – | – |
| `void setCurve(List<CompoundClip.CurvePoint> points)` | Setzt die Zeit-Kurve. | `points`: Stützpunkte mit streng steigendem Quellfortschritt von 0 bis 1 | – | – |
| `SceneTimeline flatten(double start)` | Entfaltet den Clip in eine neue Zeitleiste. | `start`: Startzeit auf der Zielzeitleiste | Zeitleiste mit allen wirksamen Keyframes | – |

## `CompoundClip.CurvePoint`

```text
static final record CompoundClip.CurvePoint
```

Stützpunkt der Zeit-Kurve.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `source` | `double` | Quellfortschritt |
| `playback` | `double` | Wiedergabefortschritt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CurvePoint(double source, double playback)` | – | `source`<br>`playback` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double source()` | – | – | – | – |
| `double playback()` | – | – | – | – |

## `ConfirmationDialogScreen`

```text
class ConfirmationDialogScreen extends Screen
```

Reusable modal confirmation dialog screen (`Z = 950`) with Confirm / Cancel buttons and `Escape` cancellation support.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"confirm_dialog"` | Canonical screen registry name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ConfirmationDialogScreen(ScreenManager screenManager)` | Creates a `ConfirmationDialogScreen` managed by `screenManager`. | `screenManager`: UI screen manager | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ConfirmationDialogScreen configure(String title, String message, String confirmLabel, String cancelLabel, Runnable onConfirm, Runnable onCancel)` | Configures labels and callbacks before displaying this confirmation popup. | `title`: dialog heading text<br>`message`: body confirmation prompt<br>`confirmLabel`: confirm button label<br>`cancelLabel`: cancel button label<br>`onConfirm`: callback invoked on confirmation (nullable)<br>`onCancel`: callback invoked on cancellation (nullable) | `this` | – |
| `void confirm()` | Dismisses the modal and runs the configured confirm action. | – | – | – |
| `void cancel()` | Dismisses the modal and runs the configured cancel action. | – | – | – |
| `TextButton getConfirmButton()` | Returns the confirm action button. | – | confirm button | – |
| `TextButton getCancelButton()` | Returns the cancel action button. | – | cancel button | – |

## `ContextMenuOverlay`

```text
class ContextMenuOverlay extends Screen
```

Right-click contextual popup menu (`#0421`) clamped within the logical `1920x1080` viewport, closing cleanly when clicking outside or pressing `Escape`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"context_menu_overlay"` | Canonical screen registry name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ContextMenuOverlay()` | Creates a hidden modal context menu overlay (`Z = 960`). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void openAt(float anchorX, float anchorY, List<ContextMenuOverlay.MenuEntry> items)` | Populates entries and opens the context menu near `(anchorX, anchorY)`. | `anchorX`: desired X position in logical pixels<br>`anchorY`: desired Y position in logical pixels<br>`items`: ordered context menu actions | – | – |
| `Rect2f getSubmenuBounds()` | Liefert die Grenzen des offenen Untermenüs (`#1948`). | – | Rechteck oder `null` ohne Untermenü | – |
| `int getSubmenuOwner()` | Liefert den Index des Eintrags, dem das offene Untermenü gehört. | – | Index oder `-1` | – |
| `boolean handlePointerClick(float lx, float ly, int button)` | Handles a pointer click at `(lx, ly)`, closing immediately with zero leak-through if the click falls outside the popup frame. | `lx`: logical click X<br>`ly`: logical click Y<br>`button`: GLFW mouse button index | `true` if the overlay was open and consumed the click | – |
| `void close()` | Hides this context menu overlay cleanly. | – | – | – |
| `Rect2f getMenuBounds()` | Returns active menu bounds in logical pixels. | – | menu card `Rect2f` | – |
| `List<TextButton> getEntryButtons()` | Returns immutable list of rendered entry buttons. | – | context menu buttons | – |

## `ContextMenuOverlay.MenuEntry`

```text
static final record ContextMenuOverlay.MenuEntry
```

Single actionable entry shown in a `ContextMenuOverlay`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `label` | `String` | entry text (e.g., `"Load"`, `"Overwrite"`, `"Delete"`) |
| `enabled` | `boolean` | whether the action may be clicked |
| `action` | `Runnable` | callback executed when clicked |
| `children` | `List<ContextMenuOverlay.MenuEntry>` | submenu entries (empty for none) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MenuEntry(String label, boolean enabled, Runnable action, List<ContextMenuOverlay.MenuEntry> children)` | Kopiert die Untereinträge. | `label`<br>`enabled`<br>`action`<br>`children` | – |
| `MenuEntry(String label, boolean enabled, Runnable action)` | Eintrag ohne Untermenü. | `label`: Text<br>`enabled`: anklickbar<br>`action`: Rückruf | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String label()` | – | – | – | – |
| `boolean enabled()` | – | – | – | – |
| `Runnable action()` | – | – | – | – |
| `List<ContextMenuOverlay.MenuEntry> children()` | – | – | – | – |

## `ContextRadialMenu`

```text
final class ContextRadialMenu extends RadialMenuWidget
```

Kontextuelles 8-Sektoren-Radialmenü, das per Rechtsklick-Geste am Zeiger geöffnet wird (`#1370`). Ein Rechtsklick öffnet das Menü zentriert auf dem Zeiger. Bewegung des Zeigers wählt den Sektor, das Loslassen der rechten Taste führt die Aktion des gewählten Blatteintrags aus und schließt das Menü. Einträge mit Untermenü werden beim Loslassen nicht geöffnet, sondern nur geschlossen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SECTOR_COUNT` | `int` | `8` | Anzahl der Sektoren des Kontextmenüs. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ContextRadialMenu(List<RadialMenuWidget.Item> items, Rect2f canvas)` | Erzeugt das Menü über einer Arbeitsfläche, auf der Rechtsklicks ankommen sollen. | `items`: genau acht Einträge<br>`canvas`: Fläche, in der Rechtsklicks das Menü öffnen | `IllegalArgumentException`: wenn die Eintragszahl nicht `SECTOR_COUNT` ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean dispatchMouseUp(float lx, float ly, int button)` | – | `lx`<br>`ly`<br>`button` | – | – |

## `ControllerGlyphAtlas`

```text
final class ControllerGlyphAtlas
```

Vektorielle MSDF-Tastensymbole für Tastatur/Maus, Xbox, DualSense, Switch Pro und Steam Deck (`#1941`). Die Umrisse entstehen aus dem `ActionGlyphResolver.Glyph` (Rahmenform je Gerät, Beschriftung in einer eigenen 3×5-Blockschrift, PlayStation-Zeichen und Steuerkreuz-Pfeile als Formen) und werden je `atlasId` einmal mit `MsdfGlyphGenerator` gerastert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ControllerGlyphAtlas()` | Erzeugt einen leeren Atlas. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `MsdfGlyphGenerator.MsdfBitmap bitmap(ActionGlyphResolver.Glyph glyph)` | Liefert das MSDF-Bild eines Symbols. | `glyph`: aufgelöstes Symbol | MSDF-Bitmap, je `atlasId` nur einmal erzeugt | – |
| `static OpenTypeFontFile.GlyphOutline outline(ActionGlyphResolver.Glyph glyph)` | Baut den Vektorumriss eines Symbols. | `glyph`: aufgelöstes Symbol | Umriss im Raster 1000×1000 (Y nach oben) | – |

## `ControlsCheatSheetOverlay`

```text
final class ControlsCheatSheetOverlay extends Screen
```

Steuerungs-Spickzettel (`#1977`): ein Tastatur- und ein Controller-Diagramm mit den aktuellen Belegungen. Ändert sich eine Belegung, wird das Diagramm im nächsten Update neu aufgebaut. Kappen heißen `kb-<GLFW-Code>` bzw. `pad-<Knopf>`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"controls_cheat_sheet"` | Screen-Name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ControlsCheatSheetOverlay(KeybindingRemapper keys, InputActionStack pad, ActionGlyphResolver glyphs, ScreenManager screens)` | Erzeugt das Overlay. | `keys`: Tastaturbelegung<br>`pad`: Controller-Belegung<br>`glyphs`: liefert die Gerätefamilie für die Beschriftung<br>`screens`: Screen-Stapel | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onShow()` | – | – | – | – |
| `void update(double dt)` | – | `dt` | – | – |
| `void refresh()` | Baut die Diagramme neu auf, wenn sich Belegungen oder Gerät geändert haben. | – | – | – |

## `ControlsScreen`

```text
class ControlsScreen extends Screen
```

Built-in Dark-Slate Controls reference screen (`Z = 400`, modal) presenting a tabular overview of all Keyboard, Mouse, and Gamepad bindings.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"controls"` | Canonical screen registry name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ControlsScreen(ScreenManager screenManager)` | Creates a `ControlsScreen` optionally wired to `screenManager`. | `screenManager`: UI screen manager (nullable) | – |
| `ControlsScreen(ScreenManager screenManager, KeybindingRemapper keybindingRemapper)` | Creates a `ControlsScreen` optionally wired to interactive keybinding remapping. | `screenManager`: UI screen manager (nullable)<br>`keybindingRemapper`: optional live keybinding remapper (nullable) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onShow()` | – | – | – | – |
| `boolean triggerKeyBindings(int key, int mods)` | – | `key`<br>`mods` | – | – |
| `boolean isCapturingKey()` | Returns whether this screen is currently waiting for a key press to rebind an action. | – | `true` while capturing a keybinding | – |
| `static String formatKeyName(int keyCode)` | Formats a GLFW key code into a concise human-readable key badge label. | `keyCode`: GLFW key code | concise uppercase key label (e.g., `"E"`, `"F"`, `"SPACE"`) | – |
| `void setCategory(ControlsScreen.Category category)` | Filters the bindings table to `category`. | `category`: target device category filter | – | – |
| `ControlsScreen.Category getActiveCategory()` | Returns the active category filter. | – | active category | – |
| `List<ControlsScreen.BindingEntry> getVisibleBindings()` | Returns the immutable list of currently visible bindings. | – | visible binding entries | – |

## `ControlsScreen.BindingEntry`

```text
static final record ControlsScreen.BindingEntry
```

Immutable control binding descriptor.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `category` | `ControlsScreen.Category` | binding device category |
| `input` | `String` | key, mouse action, or gamepad button |
| `action` | `String` | in-game behavior description |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BindingEntry(ControlsScreen.Category category, String input, String action)` | – | `category`<br>`input`<br>`action` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `ControlsScreen.Category category()` | – | – | – | – |
| `String input()` | – | – | – | – |
| `String action()` | – | – | – | – |

## `ControlsScreen.Category`

```text
static final enum ControlsScreen.Category
```

Binding category filter.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ALL` | Show all binding categories. |
| `KEYBOARD` | Keyboard bindings only. |
| `MOUSE` | Mouse bindings only. |
| `GAMEPAD` | Gamepad bindings only. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ControlsScreen.Category[] values()` | – | – | – | – |
| `static ControlsScreen.Category valueOf(String name)` | – | `name` | – | – |

## `CrashRecoveryPromptScreen`

```text
final class CrashRecoveryPromptScreen extends Screen implements AutoCloseable
```

Wiederherstellung nach einem Absturz (`#1985`): Grafik zurücksetzen, Mods abschalten, Diagnose exportieren. Der Screen zeichnet sich selbst mit der eingebauten Bitmap-Schrift und festen Farben; Schriften, Theme und Bilder des Projekts braucht er nicht. Die Laufmarke `{@value #MARKER}` im Speicherordner erkennt den Absturz.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"crash_recovery"` | Screen-Name. |
| `MARKER` | `String` | `"session.running"` | Datei, die während eines Laufs existiert. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CrashRecoveryPromptScreen(Path savesDir, PreferencesState prefs, ModLibrary mods, ScreenManager screens, String previous)` | Erzeugt den Screen. | `savesDir`: Speicherordner<br>`prefs`: Einstellungen<br>`mods`: installierte Mods<br>`screens`: Screen-Stapel<br>`previous`: Inhalt der alten Laufmarke | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String markRunning(Path savesDir)` | Legt die Laufmarke an. | `savesDir`: Speicherordner | Inhalt der Marke des letzten Laufs oder `null`, wenn er sauber endete | `IOException`: bei Schreibfehlern |
| `static void markCrashed(Path savesDir, Throwable error)` | Hält den Fehler eines abstürzenden Laufs in der Marke fest. | `savesDir`: Speicherordner<br>`error`: Fehler | – | – |
| `static void markStopped(Path savesDir)` | Entfernt die Marke nach sauberem Ende. | `savesDir`: Speicherordner | – | `IOException`: bei Löschfehlern |
| `void resetGraphics()` | Setzt die Grafik-Einstellungen auf die Vorgaben und speichert sie. | – | – | – |
| `void disableMods()` | Schaltet alle Mods ab. | – | – | – |
| `Path exportDiagnostics()` | Schreibt das Diagnose-Bundle. | – | ZIP-Datei | – |
| `String status()` | Meldung der letzten Aktion. | – | Meldung | – |
| `void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, double elapsedSeconds)` | – | `pipeline`<br>`fontManager`<br>`textureManager`<br>`elapsedSeconds` | – | – |
| `void close()` | – | – | – | – |

## `CrashReportDialogScreen`

```text
final class CrashReportDialogScreen extends Screen
```

Absturzdialog mit Datenvorschau, optionalem Kommentarfeld und expliziter Wahl „Senden“ oder „Verwerfen“ (`#5833`). Ohne Klick auf „Senden“ verlässt kein Bericht das Gerät.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"crash_report_dialog"` | Name des Bildschirms im `ScreenManager`. |
| `PREVIEW_TEXT_ID` | `String` | `"crash-dialog-preview"` | Widget-ID der Datenvorschau. |
| `COMMENT_INPUT_ID` | `String` | `"crash-dialog-comment"` | Widget-ID des optionalen Kommentarfelds. |
| `SEND_BUTTON_ID` | `String` | `"crash-dialog-send"` | Widget-ID des Senden-Knopfs. |
| `DISCARD_BUTTON_ID` | `String` | `"crash-dialog-discard"` | Widget-ID des Verwerfen-Knopfs. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CrashReportDialogScreen(CrashDialogModel model, ConsentGatedTransport gate, ScreenManager screenManager)` | Erzeugt den Absturzdialog für ein `CrashDialogModel`. | `model`: Zustandsmodell mit Bericht und Kommentar<br>`gate`: Einwilligungs-Schranke für den Versand<br>`screenManager`: Screen-Manager (darf in Tests `null` sein) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void updateComment(String text)` | Aktualisiert den optionalen Kommentar und die Datenvorschau, ohne etwas zu senden. | `text`: eingegebener Kommentar | – | – |
| `void send()` | Sendet den Bericht über die Einwilligungs-Schranke und schließt den Dialog. | – | – | – |
| `void discard()` | Verwirft den Bericht ohne Netzwerkzugriff und schließt den Dialog. | – | – | – |
| `TextWidget getPreviewText()` | Liefert die aktuell im Dialog angezeigte Datenvorschau. | – | Vorschau-Textwidget | – |
| `TextInput getCommentInput()` | Liefert das Kommentar-Eingabefeld. | – | Texteingabe | – |
| `TextButton getSendButton()` | Liefert den Senden-Knopf. | – | Senden-Knopf | – |
| `TextButton getDiscardButton()` | Liefert den Verwerfen-Knopf. | – | Verwerfen-Knopf | – |
| `boolean isSent()` | Gibt an, ob der Bericht erfolgreich übertragen wurde. | – | `true` nach erfolgreichem Versand | – |
| `boolean isDiscarded()` | Gibt an, ob der Bericht verworfen wurde. | – | `true` nach Klick auf „Verwerfen“ oder `Escape` | – |

## `CreditsScreen`

```text
class CreditsScreen extends Screen
```

Smooth vertical scrolling credits screen (`#0374`) with fast-forward support and automatic completion callback invocation upon reaching the bottom of the credits roll.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"credits"` | Canonical screen registry name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CreditsScreen()` | Creates a modal `CreditsScreen` (`Z = 400`). | – | – |
| `CreditsScreen(Path projectRoot)` | Creates a modal `CreditsScreen` bound to a project root so AI-assisted assets from `.vmeta` sidecars are appended automatically (`#6043`). | `projectRoot`: project root directory (nullable) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `CreditsScreen setProjectRoot(Path projectRoot)` | Sets the project root directory used to automatically populate the `{@value AiCreditsSection#HEADING}` section from `.vmeta` provenance sidecars (`#6043`). | `projectRoot`: project root directory (nullable) | `this` | – |
| `CreditsScreen refreshAiCredits()` | Re-scans the configured project root for `.vmeta` AI provenance sidecars and updates the credits roll accordingly (`#6043`). | – | `this` | `IOException`: if the project directory or a sidecar cannot be read |
| `CreditsScreen setSections(List<CreditsScreen.CreditSection> newSections)` | Populates sections for the scrolling credits roll. If a project root with AI-provenance sidecars is configured, the `{@value AiCreditsSection#HEADING}` section is appended automatically after `newSections`. | `newSections`: ordered credits sections | `this` | – |
| `CreditsScreen setOnFinished(Runnable onFinished)` | Configures callback executed when scrolling finishes or user skips out. | `onFinished`: completion callback (nullable) | `this` | – |
| `CreditsScreen setScrollSpeed(double speedPxPerSec)` | Configures base vertical scroll speed in logical pixels per second. | `speedPxPerSec`: base speed (`> 0`) | `this` | – |
| `void setFastForward(boolean fastForward)` | Toggles 4x fast-forward scroll multiplier. | `fastForward`: `true` for 4x speed | – | – |
| `boolean isFastForward()` | Returns whether fast-forward scroll is active. | – | `true` if fast-forwarding | – |
| `void onShow()` | – | – | – | – |
| `void update(double dt)` | – | `dt` | – | – |
| `void finishNow()` | Marks credits as completed, hides the screen, and fires `onFinished`. | – | – | – |
| `float getCurrentOffsetY()` | Returns current vertical roll offset in logical pixels. | – | Y offset of credits column | – |
| `boolean isFinished()` | Returns whether the credits roll has finished. | – | `true` when completed | – |
| `List<CreditsScreen.CreditSection> getSections()` | Returns immutable list of configured credit sections. | – | credit sections | – |

## `CreditsScreen.CreditSection`

```text
static final record CreditsScreen.CreditSection
```

Single headed section inside the credits roll.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `heading` | `String` | section title (e.g. `"Engine & Architecture"`) |
| `entries` | `List<String>` | credited names/roles under that heading |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CreditSection(String heading, List<String> entries)` | – | `heading`<br>`entries` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String heading()` | – | – | – | – |
| `List<String> entries()` | – | – | – | – |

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

## `CursorClickRippleEffect`

```text
final class CursorClickRippleEffect extends Screen
```

Ringe um Klicks und eine Spur bei schnellen Zeigerbewegungen (`#1979`). Die Ebene nimmt keine Eingaben: sie verhält sich wie `pointerEvents: none`. Linksklick gelb, Rechtsklick blau, je mit dunklem Gegenring.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"cursor_ripples"` | Screen-Name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CursorClickRippleEffect()` | Erzeugt die Ebene. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void observe(InputManager input, double dt)` | Nimmt Klicks und Bewegung dieses Frames auf, ohne sie zu verbrauchen. | `input`: Eingabe<br>`dt`: Zeitschritt | – | – |
| `void update(double dt)` | – | `dt` | – | – |
| `List<CursorClickRippleEffect.Ripple> ripples()` | Sichtbare Ringe. | – | Kopie | – |

## `CursorClickRippleEffect.Ripple`

```text
static final record CursorClickRippleEffect.Ripple
```

Ein Ring.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `float` | Mitte |
| `y` | `float` | Mitte |
| `color` | `String` | Farbe |
| `life` | `double` | Lebensdauer in Sekunden |
| `age` | `double` | Alter in Sekunden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Ripple(float x, float y, String color, double life, double age)` | – | `x`<br>`y`<br>`color`<br>`life`<br>`age` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `String color()` | – | – | – | – |
| `double life()` | – | – | – | – |
| `double age()` | – | – | – | – |

## `CurvedTextWidget`

```text
final class CurvedTextWidget extends UiNode
```

Text entlang einer kubischen Bézier-Kurve (`#2716`) für Banner, Karten und Siegel. Im Screen: `text "Kapitel 1" path "0,80 100,0 300,0 400,80"`, Punkte relativ zur linken oberen Ecke.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CurvedTextWidget(String text, String path)` | Erzeugt das Widget. | `text`: Text mit Tags<br>`path`: vier Punkte `x,y` durch Leerzeichen getrennt | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `CurvedTextWidget setStyle(float size, String color)` | Schrift. | `size`: Pixelgröße<br>`color`: Hex-Farbe oder `null` | `this` | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |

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

Ausdocken von Studio-Panels in eigene GLFW-Fenster auf einem zweiten Monitor (`#1920`), aufbauend auf `MultiMonitorWindowManager` (geteilter GPU-Kontext). Ein mit `register` angemeldetes Widget verlässt beim Herausziehen seinen Container; schließt der Nutzer das Fenster, wandert es beim nächsten `poll()` an denselben Platz zurück.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DetachedWindowManager(NativeWindowBackend backend, MultiMonitorWindowManager windows, DockLayoutEngine dock)` | Erzeugt den Manager. | `backend`: Fenster-Backend<br>`windows`: Fensterverwaltung (dasselbe Backend)<br>`dock`: Docking-Baum des Haupt-Containers | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(String panelId, UiNode node)` | Meldet das Widget eines Panels an; ohne Anmeldung wird nur der Docking-Baum geändert. | `panelId`: Panel-ID im Docking-Baum<br>`node`: Widget mit Elternknoten | – | – |
| `boolean dragOut(String panelId, int x, int y, int mainX, int mainY, int mainW, int mainH)` | Zieht ein Panel heraus: Liegt der Loslasspunkt außerhalb des Hauptfensters, entsteht dort ein eigenes Fenster. | `panelId`: Panel<br>`x`: Bildschirm-X beim Loslassen<br>`y`: Bildschirm-Y<br>`mainX`: Hauptfenster X<br>`mainY`: Hauptfenster Y<br>`mainW`: Hauptfenster Breite<br>`mainH`: Hauptfenster Höhe | `true`, wenn abgedockt wurde | – |
| `String trackDrag(float lx, float ly, boolean down, int screenX, int screenY, int[] main)` | Verfolgt Ziehen an der Titelleiste eines angemeldeten `WindowBox`-Panels im Hauptfenster. | `lx`: Canvas-X im Hauptfenster<br>`ly`: Canvas-Y<br>`down`: linke Maustaste gedrückt<br>`screenX`: Bildschirm-X des Zeigers<br>`screenY`: Bildschirm-Y<br>`main`: Hauptfenster als `{x, y, breite, höhe}` | abgedocktes Panel oder `null` | – |
| `List<String> poll()` | Dockt alle Panels zurück, deren Fenster geschlossen werden sollen. | – | zurückgedockte Panel-IDs | – |
| `void redockAll()` | Dockt alles zurück und schließt die Fenster. | – | – | – |
| `void update(double dt)` | Stellt Maus, Rad und Tasten der Panel-Fenster an die Widgets zu und schreibt sie fort. | `dt`: Sekunden | – | – |
| `void render(FontManager fonts, TextureManager images, double seconds)` | Zeichnet jedes Panel in sein Fenster. Danach ist wieder der Kontext des Hauptfensters aktuell. | `fonts`: Schriften des Hauptkontexts<br>`images`: Texturen des Hauptkontexts<br>`seconds`: Laufzeit | – | – |

## `DeviceSafeAreaProfiles`

```text
final class DeviceSafeAreaProfiles
```

Voreinstellungen für Ränder und Skalierung je Gerät (`#1958`). Die Skalierung vergrößert das Layout, die Mindestschriftgröße sorgt dafür, dass auf dem Bildschirm mindestens `minReadablePx` Pixel ankommen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DESKTOP` | `DeviceSafeAreaProfiles.Profile` | – | Normaler Monitor. |
| `STEAM_DECK` | `DeviceSafeAreaProfiles.Profile` | – | Steam Deck, 16:10. |
| `ROG_ALLY` | `DeviceSafeAreaProfiles.Profile` | – | ROG Ally, 7 Zoll. |
| `ULTRAWIDE` | `DeviceSafeAreaProfiles.Profile` | – | Ultrawide 32:9: die Oberfläche bleibt in der Mitte. |
| `TV` | `DeviceSafeAreaProfiles.Profile` | – | Fernseher mit 5 % Overscan. |
| `ALL` | `List<DeviceSafeAreaProfiles.Profile>` | – | Alle Profile. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DeviceSafeAreaProfiles.Profile resolve(String name, int frameWidth, int frameHeight)` | Liefert das gewählte Profil; `auto` erkennt Steam Deck (1280x800) und 32:9 an der Auflösung. | `name`: Kennung oder `auto`<br>`frameWidth`: Framebuffer-Breite<br>`frameHeight`: Framebuffer-Höhe | Profil, unbekannte Namen ergeben `DESKTOP` | – |
| `static void apply(DeviceSafeAreaProfiles.Profile profile, float userScale, ScreenManager screens, FontManager fonts, float canvasWidth, float canvasHeight, int frameWidth, int frameHeight)` | Wendet Profil und UI-Skalierung des Spielers an. | `profile`: Profil<br>`userScale`: Skalierung aus den Einstellungen<br>`screens`: Oberfläche<br>`fonts`: Schriften (darf `null` sein)<br>`canvasWidth`: logische Canvas-Breite<br>`canvasHeight`: logische Canvas-Höhe<br>`frameWidth`: Framebuffer-Breite<br>`frameHeight`: Framebuffer-Höhe | – | – |

## `DeviceSafeAreaProfiles.Profile`

```text
static final record DeviceSafeAreaProfiles.Profile
```

Ein Geräteprofil.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Kennung in den Einstellungen |
| `width` | `int` | Bildschirmbreite in Pixeln |
| `height` | `int` | Bildschirmhöhe in Pixeln |
| `uiScale` | `float` | Skalierung des Layouts |
| `marginX` | `float` | Rand links und rechts als Anteil der Canvas-Breite |
| `marginY` | `float` | Rand oben und unten als Anteil der Canvas-Höhe |
| `minReadablePx` | `float` | kleinste Schrift in Bildschirmpixeln, `0` ohne Vorgabe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Profile(String name, int width, int height, float uiScale, float marginX, float marginY, float minReadablePx)` | – | `name`<br>`width`<br>`height`<br>`uiScale`<br>`marginX`<br>`marginY`<br>`minReadablePx` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `float uiScale()` | – | – | – | – |
| `float marginX()` | – | – | – | – |
| `float marginY()` | – | – | – | – |
| `float minReadablePx()` | – | – | – | – |

## `DialogueBranchGraphOverlay`

```text
final class DialogueBranchGraphOverlay extends Screen
```

Verzweigungs-Graph über dem Spiel (Studio bzw. Entwicklungsmodus, `Shift+G`, `#1998`): jedes Label ein Knoten, besuchte grün, das aktuelle hervorgehoben. Ein Klick springt im Spiel zum Label und öffnet im Studio dessen Zeile.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"branch_graph"` | Name in der Screen-Registry. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DialogueBranchGraphOverlay(DialogueBranchGraphOverlay.GraphSource source, Predicate<String> visited, Supplier<String> current, Consumer<DialogueBranchGraphOverlay.Node> jump, ScreenManager screens)` | Erzeugt das Overlay. | `source`: liefert den Graphen beim Öffnen<br>`visited`: ob ein Label schon betreten wurde<br>`current`: aktuelles Label<br>`jump`: Sprung zum Label<br>`screens`: Screen-Stack | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onShow()` | – | – | – | – |
| `TextButton nodeButton(String label)` | Knopf eines Labels. | `label`: Labelname | Knopf oder `null` | – |
| `void update(double dt)` | – | `dt` | – | – |

## `DialogueBranchGraphOverlay.Graph`

```text
static final record DialogueBranchGraphOverlay.Graph
```

Labels und Übergänge.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `nodes` | `List<DialogueBranchGraphOverlay.Node>` | Labels in Quellreihenfolge |
| `links` | `List<DialogueBranchGraphOverlay.Link>` | Übergänge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Graph(List<DialogueBranchGraphOverlay.Node> nodes, List<DialogueBranchGraphOverlay.Link> links)` | – | `nodes`<br>`links` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<DialogueBranchGraphOverlay.Node> nodes()` | – | – | – | – |
| `List<DialogueBranchGraphOverlay.Link> links()` | – | – | – | – |

## `DialogueBranchGraphOverlay.GraphSource`

```text
static interface DialogueBranchGraphOverlay.GraphSource
```

Liefert den Graphen; das Studio meldet ihn als Dienst an.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `DialogueBranchGraphOverlay.Graph graph()` | Liest den Graphen neu. | – | Graph | – |

## `DialogueBranchGraphOverlay.Link`

```text
static final record DialogueBranchGraphOverlay.Link
```

Übergang zwischen zwei Labels.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `from` | `String` | Quelle |
| `to` | `String` | Ziel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Link(String from, String to)` | – | `from`<br>`to` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String from()` | – | – | – | – |
| `String to()` | – | – | – | – |

## `DialogueBranchGraphOverlay.Node`

```text
static final record DialogueBranchGraphOverlay.Node
```

Ein Label.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `label` | `String` | Name |
| `file` | `String` | Skriptdatei oder `null` |
| `line` | `int` | 1-basierte Zeile |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Node(String label, String file, int line)` | – | `label`<br>`file`<br>`line` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String label()` | – | – | – | – |
| `String file()` | – | – | – | – |
| `int line()` | – | – | – | – |

## `DialogueBranchGraphOverlay.SourceOpener`

```text
static interface DialogueBranchGraphOverlay.SourceOpener
```

Öffnet im Studio die Zeile eines Labels.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void open(String file, int line)` | Öffnet eine Zeile. | `file`: Skriptdatei<br>`line`: 1-basierte Zeile | – | – |

## `DialogueToneWheelWidget`

```text
final class DialogueToneWheelWidget extends RadialMenuWidget
```

Tonfall-Rad für Antworten (`#1971`): jedes Segment liegt auf einer Zifferntaste (1 bis 8, oben beginnend im Uhrzeigersinn) und auf einem Stick-Winkel, mit einem Haltungs-Icon.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DialogueToneWheelWidget(List<DialogueToneWheelWidget.Tone> tones, Consumer<DialogueToneWheelWidget.Tone> onChoose)` | Erzeugt das Rad und öffnet es. | `tones`: angebotene Haltungen, 2 bis 8<br>`onChoose`: Empfänger der Wahl | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `DialogueToneWheelWidget.Tone highlighted()` | Vom Stick oder Zeiger markierte Haltung. | – | Haltung oder `null` | – |

## `DialogueToneWheelWidget.Tone`

```text
static final enum DialogueToneWheelWidget.Tone
```

Haltung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DIPLOMATIC` | Diplomatisch: Waage. |
| `DIRECT` | Direkt: Pfeil. |
| `HUMOROUS` | Humorvoll: Lachen. |
| `SKEPTICAL` | Skeptisch: schiefer Mund. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DialogueToneWheelWidget.Tone[] values()` | – | – | – | – |
| `static DialogueToneWheelWidget.Tone valueOf(String name)` | – | `name` | – | – |
| `String label()` | Anzeigename. | – | Name | – |

## `DiceRollCheckOverlay`

```text
final class DiceRollCheckOverlay extends Screen
```

Würfelprobe mit Modifikator-Chips, rollenden Würfeln und Schwellenbalken (`#1969`). Das Ergebnis steht beim Öffnen aus dem Startwert fest; die Animation zeigt es nur. Jede Taste oder ein Klick springt ans Ende, danach schließt die nächste Eingabe.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"dice_check"` | Screen-Name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DiceRollCheckOverlay(ScreenManager screens, int dice, int sides, List<DiceRollCheckOverlay.Modifier> modifiers, int threshold, long seed)` | Erzeugt die Probe. | `screens`: Screen-Stapel<br>`dice`: Zahl der Würfel<br>`sides`: Augen je Würfel<br>`modifiers`: Aufschläge<br>`threshold`: nötige Summe<br>`seed`: Startwert, etwa aus dem Spielzustand | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int[] faces()` | Gewürfelte Augen. | – | Kopie | – |
| `int total()` | Augen plus Modifikatoren. | – | Summe | – |
| `boolean success()` | Ob die Probe gelingt. | – | `total() >= threshold` | – |
| `boolean rolling()` | Ob die Würfel noch rollen. | – | läuft | – |
| `int shownFace(int die)` | Gezeigte Augen eines Würfels. | `die`: Index | während des Rollens wechselnd, danach das Ergebnis | – |
| `boolean triggerKeyBindings(int key, int mods)` | – | `key`<br>`mods` | – | – |
| `void update(double dt)` | – | `dt` | – | – |

## `DiceRollCheckOverlay.Modifier`

```text
static final record DiceRollCheckOverlay.Modifier
```

Ein Aufschlag oder Abzug.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `label` | `String` | Anlass |
| `value` | `int` | Wert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Modifier(String label, int value)` | – | `label`<br>`value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String label()` | – | – | – | – |
| `int value()` | – | – | – | – |

## `DiegeticSurfaceUiProjector`

```text
final class DiegeticSurfaceUiProjector implements AutoCloseable
```

Ein `UiNode`-Screen auf einer ebenen Fläche in der 3D-Welt, etwa Monitor oder Buchseite (`#1918`). Der Screen wird in ein eigenes Offscreen-Ziel gezeichnet und als Textur auf ein Rechteck gelegt; Mausereignisse laufen als Sehstrahl gegen dieselbe Fläche und kommen als Screen-Koordinaten an. Die Fläche liegt lokal in der XY-Ebene um den Ursprung, Vorderseite `+Z`; die Modellmatrix stellt sie in die Welt. Die Rückseite ist weder sichtbar noch anklickbar. Ob andere Geometrie davor liegt, prüft die Klasse nicht.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DiegeticSurfaceUiProjector(UiNode screen, int pixelWidth, int pixelHeight, float worldWidth, float worldHeight)` | Legt die Fläche an und setzt das Layout des Screens. | `screen`: Wurzel des Screens<br>`pixelWidth`: Auflösung des Screens<br>`pixelHeight`: Auflösung des Screens<br>`worldWidth`: Breite der Fläche in Welteinheiten<br>`worldHeight`: Höhe der Fläche in Welteinheiten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `DiegeticSurfaceUiProjector setTransform(Matrix4f transform)` | Stellt die Fläche in die Welt. | `transform`: Modellmatrix (wird kopiert) | `this` | – |
| `Optional<Vec2f> hit(Camera3D.Ray3D ray)` | Trifft der Sehstrahl die Vorderseite? | `ray`: Weltstrahl | Treffpunkt in Screen-Pixeln von oben links | – |
| `boolean mouseMove(Camera3D.Ray3D ray)` | Mausbewegung; neben der Fläche verliert der Screen den Hover. | `ray`: Weltstrahl unter dem Cursor | `true`, wenn die Fläche getroffen ist | – |
| `boolean mouseDown(Camera3D.Ray3D ray, int button)` | Maustaste gedrückt. | `ray`: Weltstrahl unter dem Cursor<br>`button`: GLFW-Taste | `true`, wenn der Screen das Ereignis verbraucht hat | – |
| `boolean mouseUp(Camera3D.Ray3D ray, int button)` | Maustaste losgelassen; neben der Fläche wird außerhalb des Screens losgelassen, ein Klick entsteht so nicht. | `ray`: Weltstrahl unter dem Cursor<br>`button`: GLFW-Taste | `true`, wenn der Screen das Ereignis verbraucht hat | – |
| `void renderScreen(FontManager fonts, TextureManager textures, double seconds)` | Zeichnet den Screen in sein Offscreen-Ziel; verlangt einen aktuellen GL-Kontext. | `fonts`: Schriften (darf `null` sein)<br>`textures`: Texturen (darf `null` sein)<br>`seconds`: Uhr | – | – |
| `void draw(Camera3D camera, int target, int width, int height)` | Legt das zuletzt gezeichnete Bild als Fläche in das Ziel; Tiefentest bleibt wie eingestellt. | `camera`: Kamera<br>`target`: Ziel-Framebuffer<br>`width`: Breite des Ziels<br>`height`: Höhe des Ziels | – | – |
| `void close()` | – | – | – | – |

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
| `void setEdgeMode(boolean enabled)` | Schaltet von der Radarscheibe auf Richtungspfeile am Bildschirmrand um (`#2082`); in diesem Modus entsprechen die Widget-Grenzen dem Bildschirm, und Quellen im Blickfeld werden nicht angezeigt. | `enabled`: Randmodus | – | – |
| `static Vector2f edgePosition(Rect2f screen, float bearingDegrees)` | Punkt am Rand eines Rechtecks in Richtung einer Quelle. | `screen`: Bildschirmrechteck (y nach unten)<br>`bearingDegrees`: Richtung im Uhrzeigersinn, `0` = vorn = oben | Mittelpunkt des Indikators, um `{@value #EDGE_MARGIN}` Pixel eingerückt | – |
| `List<DirectionalAudioRadarHud.Blip> offscreenBlips()` | Im Randmodus gezeigte Indikatoren. | – | Quellen außerhalb des Blickfelds (mehr als `{@value #VIEW_HALF_ANGLE}`° von vorn) | – |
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
| `EXPLOSION` | Explosion (Icon: Stern). |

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

## `FirstRunConsentDialogScreen`

```text
final class FirstRunConsentDialogScreen extends Screen
```

Gleichwertiger Erststart-Einwilligungsdialog (`#5852`): zeigt „Ablehnen“ und „Zustimmen“ exakt gleich groß und gleich prominent gestaltet, ohne vorausgewählte Opt-in-Optionen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"first_run_consent"` | Name des Bildschirms im `ScreenManager`. |
| `DECLINE_BUTTON_ID` | `String` | `"consent-decline"` | Widget-ID der Ablehnen-Schaltfläche. |
| `ACCEPT_BUTTON_ID` | `String` | `"consent-accept"` | Widget-ID der Zustimmen-Schaltfläche. |
| `BUTTON_WIDTH` | `float` | `240.0` | Einheitliche Breite beider Entscheidungsschaltflächen in logischen Pixeln. |
| `BUTTON_HEIGHT` | `float` | `48.0` | Einheitliche Höhe beider Entscheidungsschaltflächen in logischen Pixeln. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FirstRunConsentDialogScreen(ConsentManager consent, ScreenManager screenManager)` | Erzeugt den Erststart-Einwilligungsdialog mit Systemuhr. | `consent`: Einwilligungsverwaltung<br>`screenManager`: Screen-Manager (darf in isolierten Tests `null` sein) | – |
| `FirstRunConsentDialogScreen(ConsentManager consent, ScreenManager screenManager, LongSupplier clockMillis)` | Erzeugt den Erststart-Einwilligungsdialog mit austauschbarer Zeitquelle. | `consent`: Einwilligungsverwaltung<br>`screenManager`: Screen-Manager (darf in isolierten Tests `null` sein)<br>`clockMillis`: Zeitquelle für den Zustimmungszeitpunkt | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void declineAll()` | Lehnt alle optionalen Kategorien ab und schließt den Dialog. | – | – | – |
| `void acceptSelection()` | Übernimmt ausschließlich die ausdrücklich angehakten Kategorien und schließt den Dialog. | – | – | – |
| `Map<ConsentCategory, Checkbox> getCategoryCheckboxes()` | Liefert die unveränderliche Zuordnung der Kategorie-Checkboxen. | – | Checkboxen je Kategorie | – |
| `TextButton getDeclineButton()` | Liefert die Ablehnen-Schaltfläche. | – | Ablehnen-Schaltfläche | – |
| `TextButton getAcceptButton()` | Liefert die Zustimmen-Schaltfläche. | – | Zustimmen-Schaltfläche | – |
| `boolean isCompleted()` | Gibt an, ob der Dialog abgeschlossen wurde. | – | `true` nach Zustimmung oder Ablehnung | – |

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

## `FocusLossPauseOverlay`

```text
final class FocusLossPauseOverlay extends Screen
```

Pause bei Fokusverlust (`#2000`), Einstellung „Pause ohne Fokus“. Während sie steht, hält die Laufzeit Auto-Read, Timer und Minispiele an. Zurück im Fenster geht es je nach Einstellung erst nach Klick bzw. Enter oder sofort weiter.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"focus_pause"` | Name in der Screen-Registry. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FocusLossPauseOverlay(PreferencesState preferences)` | Erzeugt das Overlay. | `preferences`: Einstellungen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean observe(boolean focused)` | Meldet den Fensterfokus, einmal je Frame. | `focused`: ob das Fenster den Fokus hat | ob das Spiel gerade angehalten ist | – |
| `String bannerText()` | Aufschrift des Banners. | – | Text | – |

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
