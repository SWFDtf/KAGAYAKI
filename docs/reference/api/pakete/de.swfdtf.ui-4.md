# `de.swfdtf.ui`: OneHandedAccessibilityMode bis SkillTreeCanvasWidget.Node

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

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
| `void setOnDone(Runnable action)` | Wird mit der Start-Taste aufgerufen, um die Tastatur zu schließen. | `action`: Aktion | – | – |
| `void gamepad(InputManager input)` | Bedient die Tastatur per Gamepad (`#1921`). Rechter Stick wählt das Blütenblatt, A/B/X/Y das Zeichen, LB Umschalt, RB nächste Seite, Steuerkreuz links Löschen (gehalten wiederholt), rechts Leertaste, Start fertig. Beim Öffnen gehaltene Tasten zählen erst nach dem Loslassen. | `input`: Eingaben | – | – |
| `void rearm()` | Vergisst gehaltene Tasten, wenn die Tastatur neu geöffnet wird. | – | – | – |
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

## `PhotoModeHudScreen`

```text
final class PhotoModeHudScreen extends Screen
```

Foto-Modus (`#1963`): Drittelregel-Gitter, Schärfentiefe, Farbfilter, Rahmen und Sticker. Der Schnappschuss entsteht vor dem Zeichnen der Oberfläche und enthält deshalb nur die Szene, den gewählten Rahmen und die Sticker. Schärfentiefe (waagerechtes Schärfeband) und Filter wirken auf die gespeicherte Datei, nicht auf die Vorschau.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"photo_mode"` | Screen-Name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PhotoModeHudScreen(PhotoModeController controller, ScreenManager screens)` | Erzeugt den Foto-Modus. | `controller`: Zustand des Foto-Modus (Blende, Aktivität)<br>`screens`: Screen-Stapel | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onShow()` | – | – | – | – |
| `void onHide()` | – | – | – | – |
| `void setFilter(PhotoModeHudScreen.Filter value)` | Wählt den Farbfilter. | `value`: Filter | – | – |
| `void setBorder(PhotoModeHudScreen.Border value)` | Wählt den Rahmen. | `value`: Rahmen | – | – |
| `void setStickerText(String text)` | Beschriftung der Logo-Sticker. | `text`: Text | – | – |
| `void addSticker(float x, float y)` | Stempelt einen Logo-Sticker. | `x`: Mitte, Canvas-X<br>`y`: Mitte, Canvas-Y | – | – |
| `void requestCapture()` | Bestellt einen Schnappschuss; er entsteht im nächsten `captureIfRequested`. | – | – | – |
| `Path captureIfRequested(RenderPipeline2D pipeline, FontManager fonts, TextureManager textures, Path directory)` | Im Render-Schritt nach der Szene und vor der Oberfläche aufzurufen. | `pipeline`: Pipeline mit der fertigen Szene<br>`fonts`: Schriften<br>`textures`: Texturen<br>`directory`: Zielordner | geschriebene Datei oder `null`, wenn nichts bestellt war | `IOException`: wenn die Datei nicht geschrieben werden kann |

## `PhotoModeHudScreen.Border`

```text
static final enum PhotoModeHudScreen.Border
```

Bildrahmen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Keiner. |
| `PASSEPARTOUT` | Weißes Passepartout. |
| `CINEMA` | Kinobalken oben und unten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PhotoModeHudScreen.Border[] values()` | – | – | – | – |
| `static PhotoModeHudScreen.Border valueOf(String name)` | – | `name` | – | – |

## `PhotoModeHudScreen.Filter`

```text
static final enum PhotoModeHudScreen.Filter
```

Farbfilter.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Unverändert. |
| `MONO` | Schwarzweiß. |
| `SEPIA` | Sepia. |
| `WARM` | Warm. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PhotoModeHudScreen.Filter[] values()` | – | – | – | – |
| `static PhotoModeHudScreen.Filter valueOf(String name)` | – | `name` | – | – |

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

## `PlayerHudCustomizerScreen`

```text
final class PlayerHudCustomizerScreen extends Screen
```

Spieler ordnen ihr HUD selbst (`#1967`): Elemente mit der Maus auf einem Raster ziehen, mit `+`/`-` skalieren, mit `H` ausblenden, mit `R` zurücksetzen. Gespeichert werden in `PreferencesState` relative Anker: 0 heißt am linken bzw. oberen Rand, 1 am rechten bzw. unteren, unabhängig von der Auflösung.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"hud_customizer"` | Screen-Name. |
| `GRID` | `float` | `24.0` | Rasterweite in Pixeln. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlayerHudCustomizerScreen(PreferencesState preferences, float canvasWidth, float canvasHeight)` | Erzeugt den Editor. | `preferences`: Ablage der Anordnung<br>`canvasWidth`: logische Breite<br>`canvasHeight`: logische Höhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(String id, UiNode node, float width, float height, PlayerHudCustomizerScreen.Placement fallback)` | Meldet ein HUD-Element an. | `id`: Kennung, z. B. `minimap`<br>`node`: Widget<br>`width`: Breite bei Größe 1<br>`height`: Höhe bei Größe 1<br>`fallback`: Lage, solange der Spieler nichts geändert hat | – | – |
| `PlayerHudCustomizerScreen.Placement placement(String id)` | Gespeicherte Lage. | `id`: Kennung | Lage | – |
| `void setPlacement(String id, PlayerHudCustomizerScreen.Placement value)` | Setzt und speichert die Lage. | `id`: Kennung<br>`value`: Lage | – | – |
| `Rect2f boundsOf(String id, Rect2f area)` | Rechteck eines Elements auf einer Fläche. | `id`: Kennung<br>`area`: Fläche | Rechteck | – |
| `UiNode createHudLayer()` | Ebene, die alle angemeldeten Elemente nach der gespeicherten Anordnung legt; dasselbe Widget kann nur in einer solchen Ebene stecken. | – | Wurzelknoten für den HUD-Screen | – |

## `PlayerHudCustomizerScreen.Placement`

```text
static final record PlayerHudCustomizerScreen.Placement
```

Lage eines Elements.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `anchorX` | `float` | waagerechter Anker in `[0, 1]` |
| `anchorY` | `float` | senkrechter Anker in `[0, 1]` |
| `scale` | `float` | Größenfaktor in `[0.5, 2]` |
| `visible` | `boolean` | ob es gezeigt wird |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Placement(float anchorX, float anchorY, float scale, boolean visible)` | Klemmt die Werte. | `anchorX`<br>`anchorY`<br>`scale`<br>`visible` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float anchorX()` | – | – | – | – |
| `float anchorY()` | – | – | – | – |
| `float scale()` | – | – | – | – |
| `boolean visible()` | – | – | – | – |

## `PlayerJournalScratchpad`

```text
final class PlayerJournalScratchpad extends Screen
```

Notizblock und Skizzenblatt im Spiel (`#1972`): Text tippen, Karten mit gedrückter Maustaste zeichnen. Der Inhalt steht in `ScriptSession#getJournal()` und damit in jedem Spielstand; Zurückrollen ändert ihn nicht.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"player_journal"` | Screen-Name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlayerJournalScratchpad(ScriptSession session, ScreenManager screens)` | Erzeugt den Notizblock. | `session`: Sitzung, deren Spielstände ihn tragen<br>`screens`: Screen-Stapel | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onShow()` | – | – | – | – |
| `void update(double dt)` | – | `dt` | – | – |
| `TextInput notes()` | Textfeld. | – | Feld | – |
| `List<List<Vec2f>> strokes()` | Gezeichnete Striche, Punkte als Anteile der Blattfläche. | – | Kopie | – |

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

## `QuakeStyleDevConsole`

```text
final class QuakeStyleDevConsole extends Screen
```

Entwickler-Konsole, die vom oberen Rand einklappt (`#1964`): Befehle mit Tab-Vervollständigung, Verlauf auf den Pfeiltasten, farbige Log-Zeilen mit Filter (F2) und Blick in den Spielzustand. Befehle antworten sofort.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"dev_console"` | Screen-Name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QuakeStyleDevConsole(ScreenManager screens, Supplier<? extends StateStore> state, EngineLogger logger)` | Erzeugt die Konsole. | `screens`: Screen-Stapel<br>`state`: Spielzustand<br>`logger`: Engine-Log, dessen Zeilen mitlaufen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onShow()` | – | – | – | – |
| `void update(double dt)` | – | `dt` | – | – |
| `TextInput input()` | Eingabefeld. | – | Feld | – |
| `List<QuakeStyleDevConsole.Line> lines()` | Zeilen, die der Filter durchlässt. | – | Zeilen, älteste zuerst | – |
| `void setFilter(QuakeStyleDevConsole.Level level)` | Zeigt Log-Zeilen erst ab dieser Stufe. | `level`: `Level#INFO`, `Level#WARN` oder `Level#ERROR` | – | – |
| `void execute(String command)` | Führt einen Befehl aus. | `command`: Befehl mit Argument | – | – |

## `QuakeStyleDevConsole.Level`

```text
static final enum QuakeStyleDevConsole.Level
```

Art einer Zeile; bestimmt Farbe und Filter.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OUTPUT` | Ausgabe eines Befehls, immer sichtbar. |
| `INFO` | Log: Hinweis. |
| `WARN` | Log: Warnung. |
| `ERROR` | Log: Fehler. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static QuakeStyleDevConsole.Level[] values()` | – | – | – | – |
| `static QuakeStyleDevConsole.Level valueOf(String name)` | – | `name` | – | – |
| `String color()` | Farbe der Zeile. | – | Hex-Farbe | – |

## `QuakeStyleDevConsole.Line`

```text
static final record QuakeStyleDevConsole.Line
```

Eine Zeile.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `level` | `QuakeStyleDevConsole.Level` | Art |
| `text` | `String` | Inhalt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Line(QuakeStyleDevConsole.Level level, String text)` | – | `level`<br>`text` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `QuakeStyleDevConsole.Level level()` | – | – | – | – |
| `String text()` | – | – | – | – |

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

## `RadialLoadoutCustomizer`

```text
final class RadialLoadoutCustomizer
```

Spieler-belegbare Radial-Schnellwahl mit 4 bis 12 Sektoren (`#1952`). Die Belegung liegt je Profil unter `radial.loadout.<profil>` im `StateStore` und wird in den `PersistentAccess` gespiegelt; beim Neustart füllt der Konstruktor den neuen `StateStore`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RadialLoadoutCustomizer(StateStore store, PersistentAccess persistent, String profile, int count)` | Lädt oder erzeugt die Belegung eines Profils. | `store`: Sitzungszustand<br>`persistent`: sitzungsübergreifender Speicher<br>`profile`: Profilname<br>`count`: Sektoren, 4 bis 12 | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void assign(int sector, String entry)` | Belegt einen Sektor (Slot-Picker). | `sector`: Sektor ab 0<br>`entry`: Gegenstand, Zauber oder Emote; leer räumt den Sektor | – | – |
| `void swap(int a, int b)` | Tauscht zwei Sektoren. | `a`: erster Sektor<br>`b`: zweiter Sektor | – | – |
| `List<String> sectors()` | Liefert die Belegung. | – | Einträge je Sektor, leer wenn frei | – |
| `List<RadialMenuWidget.Item> menuItems(Consumer<String> onSelect)` | Menüeinträge für `RadialMenuWidget`. | `onSelect`: Aktion je Eintrag | ein Eintrag je Sektor | – |
| `DragGroup editor(List<String> catalog, float centerX, float centerY, float radius)` | Baut den Drag-and-Drop-Editor: Katalog links, Sektoren im Ring. Ablegen belegt den Sektor. | `catalog`: wählbare Einträge<br>`centerX`: Ringmitte X<br>`centerY`: Ringmitte Y<br>`radius`: Ringradius | Gruppe mit den Sektor-Items zuerst, danach den Katalog-Items | – |

## `RadialMenuWidget`

```text
class RadialMenuWidget extends UiNode
```

Modales Sektor-Radialmenü mit Maus- und Analogstick-Auswahl, Totzone, Winkel-Hysterese, Zeitlupen-Dämpfung und Untermenü-Ringen (`#1838`). Sektor 0 liegt mittig oben, die weiteren folgen im Uhrzeigersinn. Eine bestehende Auswahl wechselt erst, wenn der Zeigewinkel die Sektorgrenze um mehr als die Hysterese überschreitet. Innerhalb der Totzone bleibt die Auswahl unverändert. Der Aufrufer multipliziert sein Spiel-Delta mit `getTimeScale()`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RadialMenuWidget(List<RadialMenuWidget.Item> items)` | Erzeugt das Menü (zunächst geschlossen). | `items`: Einträge des ersten Rings | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void open()` | Öffnet das Menü im ersten Ring ohne Auswahl. | – | – | – |
| `void close()` | Schließt das Menü. | – | – | – |
| `boolean isOpen()` | Liefert, ob das Menü offen ist. | – | `true` wenn offen | – |
| `void setDeadZone(float radius)` | Setzt die Totzone des Analogsticks. | `radius`: Auslenkung in `[0, 0.95]` | – | – |
| `void setHysteresisDegrees(float degrees)` | Setzt die Winkel-Hysterese. | `degrees`: Grad jenseits der Sektorgrenze | – | – |
| `void setSlowMotionScale(float scale)` | Setzt den Zeitfaktor, auf den bei offenem Menü gedämpft wird. | `scale`: Faktor in `[0, 1]` | – | – |
| `float getTimeScale()` | Liefert den aktuellen Spiel-Zeitfaktor. | – | Faktor zwischen Zeitlupe und `1` | – |
| `int getSelectedIndex()` | Liefert den gewählten Sektor. | – | Index oder `-1` | – |
| `List<RadialMenuWidget.Item> getCurrentItems()` | Liefert die Einträge des aktiven Rings. | – | Einträge | – |
| `int getDepth()` | Liefert die Ringtiefe. | – | `0` im ersten Ring | – |
| `void applyStick(float x, float y)` | Verarbeitet eine Stick-Auslenkung (GLFW-Konvention: `y` positiv nach unten). | `x`: horizontale Achse<br>`y`: vertikale Achse | – | – |
| `void pollGamepad(InputManager input)` | Liest linken Stick sowie A (bestätigen) und B (zurück) des aktiven Gamepads. | `input`: Eingabezustand | – | – |
| `void confirm()` | Bestätigt die Auswahl: öffnet ein Untermenü oder führt die Aktion aus und schließt. | – | – | – |
| `void back()` | Geht einen Ring zurück bzw. schließt im ersten Ring. | – | – | – |
| `void update(double dt)` | – | `dt` | – | – |

## `RadialMenuWidget.Item`

```text
static final record RadialMenuWidget.Item
```

Eintrag eines Rings.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `label` | `String` | Beschriftung |
| `action` | `Runnable` | Aktion bei Bestätigung (nur bei Blättern) |
| `children` | `List<RadialMenuWidget.Item>` | Untermenü, leer bei Blättern |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Item(String label, Runnable action, List<RadialMenuWidget.Item> children)` | Kopiert die Kinderliste. | `label`<br>`action`<br>`children` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String label()` | – | – | – | – |
| `Runnable action()` | – | – | – | – |
| `List<RadialMenuWidget.Item> children()` | – | – | – | – |

## `RadialPinLayout`

```text
final class RadialPinLayout
```

Speichert, welche Befehls-Aktionen auf Toolbar-Slots und auf die Sektoren kontextbezogener Radialmenüs gepinnt sind (`#1370`). Nur Aktionen aus der übergebenen Menge bekannter Befehle lassen sich pinnen. Jedes Radialmenü-Profil umfasst genau `ContextRadialMenu#SECTOR_COUNT` Sektoren, leere Sektoren werden mit `null` gehalten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RadialPinLayout(Set<String> knownActions)` | Erzeugt ein leeres Pin-Layout. | `knownActions`: Befehls-Ids der Command-Palette, die gepinnt werden dürfen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void pinToolbar(int slot, String action)` | Pinnt eine Aktion auf einen Toolbar-Slot und ersetzt einen vorhandenen Pin dort. | `slot`: Slot-Index, nicht negativ<br>`action`: bekannte Befehls-Id | – | – |
| `void unpinToolbar(int slot)` | Entfernt den Pin eines Toolbar-Slots. | `slot`: Slot-Index | – | – |
| `Optional<String> toolbarAction(int slot)` | Liefert die gepinnte Aktion eines Toolbar-Slots. | `slot`: Slot-Index | Befehls-Id oder leer | – |
| `void defineRadialProfile(String context)` | Legt ein Radialmenü-Profil für einen Kontext an, alle Sektoren zunächst leer. | `context`: Kontextname, z. B. `"scene"` oder `"script"` | – | – |
| `void pinRadial(String context, int sector, String action)` | Pinnt eine Aktion auf einen Sektor eines Kontext-Profils. | `context`: Kontextname, muss vorher definiert sein<br>`sector`: Sektor `0` bis `SECTOR_COUNT - 1`<br>`action`: bekannte Befehls-Id | – | – |
| `List<String> radialActions(String context)` | Liefert die gepinnten Aktionen eines Kontexts in Sektorreihenfolge. | `context`: Kontextname | Liste mit acht Einträgen, leere Sektoren als `null` | – |

## `ReadableDocumentOverlay`

```text
final class ReadableDocumentOverlay extends Screen
```

Brief oder Zeitung (`#1970`): als Blatt mit Verschieben (Ziehen, Pfeile) und Zoomen (Rad, `+`/`-`) oder mit `T` als Klartext. Der Klartext nimmt Sprache und Schriftgröße aus den Einstellungen wie der Dialog und geht an die Sprachausgabe.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"document"` | Screen-Name. |
| `TEXT_SIZE` | `float` | `28.0` | Grundgröße des Dialogtexts; die Textskalierung der Einstellungen wirkt darauf. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReadableDocumentOverlay(ScreenManager screens, PreferencesState preferences)` | Erzeugt den Inspektor. | `screens`: Screen-Stapel<br>`preferences`: Barrierefreiheits-Einstellungen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void open(Map<String, String> textByLanguage, String image)` | Öffnet ein Dokument. | `textByLanguage`: Klartext je Sprache; der erste Eintrag gilt, wenn die eingestellte fehlt<br>`image`: Bild des Blatts oder leer: dann wird der Text als Blatt gesetzt | – | – |
| `String text()` | Klartext in der eingestellten Sprache. | – | Text | – |
| `void setPlainMode(boolean value)` | Schaltet zwischen Blatt und Klartext. | `value`: Klartext | – | – |
| `TextWidget plainText()` | Klartext-Widget. | – | Widget | – |
| `void zoomBy(float factor)` | Vergrößert das Blatt. | `factor`: Faktor | – | – |
| `void movePage(float dx, float dy)` | Verschiebt das Blatt. | `dx`: Pixel nach rechts<br>`dy`: Pixel nach unten | – | – |
| `float zoom()` | Aktueller Zoom. | – | Faktor | – |
| `Rect2f sheetBounds()` | Sichtbarer Ausschnitt des Blatts. | – | verschobenes und vergrößertes Blattrechteck | – |

## `ReadingModeController`

```text
final class ReadingModeController
```

Lesemodus für `.vjava`-Editoren mit reiner Ansichtswirkung (`#1372`). Der Modus schaltet nur Wortumbruch und Farb-Spans um; Text, Cursor, Auswahl und Zeilennummern des `RichCodeTextArea` bleiben unverändert. Kontrollfluss-Schlüsselwörter werden gedämpft dargestellt. Die Schlüsselwortliste folgt den reservierten Wörtern des Parsers, ist aber lokal definiert, weil der Parser keine öffentliche Liste exportiert.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CONTROL_FLOW` | `Set<String>` | – | Reservierte Kontrollfluss-Wörter, die im Lesemodus gedämpft werden. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReadingModeController()` | Erzeugt einen ausgeschalteten Lesemodus mit Serifenprofil. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isEnabled()` | Liefert, ob der Lesemodus aktiv ist. | – | `true` wenn aktiv | – |
| `ReadingModeController.Typeface typeface()` | Liefert das gewählte Schriftprofil. | – | Schriftprofil | – |
| `void setTypeface(ReadingModeController.Typeface value)` | Wählt das Schriftprofil für den Lesemodus. | `value`: Profil | – | – |
| `void setEnabled(RichCodeTextArea area, boolean on)` | Schaltet den Lesemodus um und wendet ihn auf den Editor an. | `area`: Editor, dessen Text und Caret unverändert bleiben<br>`on`: `true` zum Aktivieren | – | – |
| `static List<RichCodeTextArea.Span> dimControlFlow(String text)` | Ermittelt die gedämpften Spans der Kontrollfluss-Wörter in einem Text. | `text`: Quelltext | Spans nach Startposition sortiert | – |

## `ReadingModeController.Typeface`

```text
static final enum ReadingModeController.Typeface
```

Gewählte Schriftprofile des Lesemodus.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SERIF` | Serifenschrift für Fließtext. |
| `DYSLEXIC` | Dyslexie-freundliche Schrift. |
| `SPACED` | Serifenlose Schrift mit weiterem Zeilenabstand. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ReadingModeController.Typeface[] values()` | – | – | – | – |
| `static ReadingModeController.Typeface valueOf(String name)` | – | `name` | – | – |

## `ReadingRulerOverlay`

```text
final class ReadingRulerOverlay extends Screen
```

Leselineal mit optionaler Umgebungsabdunklung (`#1906`). Das Band folgt der Maus und springt bei jedem Zeilenwechsel des verfolgten Textes (Schreibmaschine im Dialog, `Alt+Auf/Ab` im Codex) mittig auf die Grundlinie der aktiven Zeile.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"__reading_ruler_overlay__"` | Registername. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReadingRulerOverlay(float bandHeight)` | Erzeugt das Overlay. | `bandHeight`: Bandhöhe in logischen Pixeln | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void follow(TextWidget widget)` | Verfolgt einen Text; ohne Schreibmaschine gilt die per `setActiveLine(int)` gewählte Zeile. | `widget`: Dialog- oder Codex-Text | – | – |
| `void setActiveLine(int line)` | Wählt die aktive Zeile (geklemmt). | `line`: Zeilenindex | – | – |
| `Rect2f band()` | Aktives Band. | – | Rechteck in Canvas-Koordinaten | – |
| `void setDimAlpha(float alpha)` | Schaltet die Abdunklung der Umgebung. | `alpha`: Deckkraft `[0, 1]`, `0` schaltet ab | – | – |
| `void update(double dt)` | – | `dt` | – | – |

## `ReadingRulerScreen`

```text
final class ReadingRulerScreen extends Screen
```

Optionales Leselineal (`#1835`): ein nicht-modales Overlay, das eine halbtransparente Zeile in Höhe des Mauszeigers hervorhebt, ohne Eingaben zu schlucken.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"__reading_ruler__"` | Screen-Name im `ScreenManager`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReadingRulerScreen(float bandHeight)` | Erzeugt das Overlay. | `bandHeight`: Höhe der hervorgehobenen Zeile in logischen Pixeln | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Rect2f band()` | Aktuelles Band. | – | Rechteck in Canvas-Koordinaten | – |

## `RecordSchemaFormBuilder`

```text
final class RecordSchemaFormBuilder<T extends Record>
```

Erzeugt aus einer Record-Struktur ein validiertes Formular (`#1932`). Jede Änderung baut über den kanonischen Konstruktor eine neue unveränderliche Kopie; lehnt er ab oder passt die Eingabe nicht zum Typ, bleibt der alte Wert und der Fehler wird angezeigt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RecordSchemaFormBuilder(T initial, Consumer<T> onChange)` | Baut das Formular. | `initial`: Ausgangswert<br>`onChange`: erhält jede neue Kopie | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `UiNode root()` | Wurzelknoten. | – | Formular | – |
| `T value()` | Aktuelle Kopie. | – | Wert | – |
| `String error()` | Letzter Fehler. | – | Text oder leer | – |
| `UiNode field(String path)` | Bedienelement eines Felds. | `path`: Feldpfad, verschachtelt mit Punkt | Widget oder `null` | – |
| `boolean set(String path, Object raw)` | Schreibt einen Wert (Zahl, Text, Boolean oder Enum) typsicher in eine neue Kopie. | `path`: Feldpfad<br>`raw`: neuer Wert | `true` bei Erfolg | – |

## `ReferenceListPanel`

```text
final class ReferenceListPanel extends UiNode
```

Ergebnisliste der Verweissuche, gruppiert nach Datei (`#1249`). Ein Klick auf eine Fundstelle springt hin.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ROW_HEIGHT` | `float` | `18.0` | Zeilenhöhe in logischen Pixeln. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReferenceListPanel(MultiModeCommandPalette.Navigator navigator)` | Erzeugt eine leere Liste. | `navigator`: Empfänger der Sprünge | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void show(Map<Path, List<ProjectSymbolIndex.Occurrence>> references)` | Zeigt Fundstellen an. | `references`: Verweise je Datei | – | – |
| `List<String> rowTexts()` | Angezeigte Zeilen. | – | Gruppenköpfe und Fundstellen in Reihenfolge | – |

## `ReferenceOverlayNode`

```text
class ReferenceOverlayNode extends UiNode
```

Schwebendes Referenz-Overlay über dem Studio-Arbeitsbereich mit Click-Through-Umschaltung (`#1376`). Ist Click-Through aktiv, verbraucht das Overlay keine Mausklicks: der `ScreenManager` reicht sie an den Screen darunter weiter. Ohne Click-Through liegt das Overlay über dem Canvas und fängt Klicks in seinen Grenzen ab. Die Deckkraft wird als Alpha des Knotens gesetzt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReferenceOverlayNode()` | Erzeugt ein Overlay ohne Click-Through. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isClickThrough()` | Liefert, ob Mausklicks durch das Overlay hindurchgehen. | – | `true` bei Click-Through | – |
| `void setClickThrough(boolean enabled)` | Schaltet das Click-Through um. | `enabled`: `true` leitet Klicks an den darunterliegenden Canvas weiter | – | – |
| `void setOpacity(float opacity)` | Setzt die Deckkraft des Overlays. | `opacity`: Wert in `[0, 1]`, außerhalb wird begrenzt | – | – |

## `RelationshipOverviewScreen`

```text
class RelationshipOverviewScreen extends Screen
```

Character Relationship &amp; Affinity overview modal screen (`Z = 460`) displaying character scores, `RelationshipAffinityTracker.RelationshipTier` badges, and progress `Bar`s.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"relationships"` | Canonical screen registry name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RelationshipOverviewScreen(RelationshipAffinityTracker tracker, ScreenManager screenManager)` | Creates a `RelationshipOverviewScreen`. | `tracker`: relationship affinity tracker<br>`screenManager`: UI screen manager | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onShow()` | – | – | – | – |
| `void refreshRelationships()` | Rebuilds character affinity rows and progress bars from `RelationshipAffinityTracker`. | – | – | – |

## `ReorderableVirtualList`

```text
final class ReorderableVirtualList extends VirtualScrollView implements GamepadNavigationCapture
```

Virtuelle Liste mit Umsortieren (`#1864`), gebunden an eine Liste im `StateStore`. Ziehen mit der Maus oder Greifmodus (`Enter`/Gamepad-Bestätigen, Hoch/Runter, erneut Bestätigen; `Escape`/Abbrechen verwirft) verschiebt einen Eintrag in eine Lücke `0..n`; beim Loslassen wird die neue Liste mit genau einem `StateStore#set` geschrieben. Am Rand scrollt die Liste selbst.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ROW_HEIGHT` | `float` | `40.0` | Zeilenhöhe in logischen Pixeln. |
| `EDGE` | `float` | `40.0` | Randzone für das automatische Scrollen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ReorderableVirtualList bind(StateStore store, String key, Function<Object, String> label)` | Erzeugt die Liste. | `store`: Zustandsspeicher<br>`key`: Schlüssel mit einer `List`<br>`label`: Beschriftung je Eintrag | Liste | – |
| `int grabbedIndex()` | Gegriffene Zeile. | – | Index oder `-1` | – |
| `int targetGap()` | Ziel-Lücke (`i` = vor Eintrag `i`). | – | Lücke oder `-1` | – |
| `void cancel()` | Verwirft das Greifen ohne Änderung. | – | – | – |
| `void update(double dt)` | – | `dt` | – | – |
| `boolean navigate(GamepadNavigationRouter.NavigationDirection direction)` | – | `direction` | – | – |
| `int cursorIndex()` | Zeile des Tastatur-/Gamepad-Cursors. | – | Index | – |
| `void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, double elapsedSeconds)` | – | `pipeline`<br>`fontManager`<br>`textureManager`<br>`elapsedSeconds` | – | – |

## `RichCodeTextArea`

```text
class RichCodeTextArea extends UiNode
```

Mehrzeiliges Code- und Rich-Edit-Eingabefeld (`#1844`) mit Zeilennummern, Undo/Redo-Kommandostack, Wortumbruch, Selektion, Syntax-Token-Spans und IME-Preedit-Positionierung. Das Raster ist nichtproportional: eine Zelle ist `CELL_WIDTH` breit, CJK-Zeichen und andere breite Zeichen belegen zwei Zellen, kombinierende Akzente keine, ein Tabulator vier. Damit lassen sich Cursor, Auswahl und Umbruch exakt in logischen Pixeln berechnen. `imeRect()` liefert das Rechteck, das dem Betriebssystem als Cursor-Rechteck für das Kandidatenfenster gemeldet wird: Es sitzt an der Preedit-Cursor-Zelle, und seine Unterkante liegt exakt auf der Grundlinie der Cursor-Zeile (`BASELINE`). Tasten: Pfeile (mit `Shift` auswählen, mit `Ctrl`/`Cmd` wortweise), Pos1/Ende, Bild auf/ab, `Backspace`/`Entf`, `Enter`, `Ctrl+A`, `Ctrl+Z`, `Ctrl+Shift+Z` und `Ctrl+Y`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LINE_HEIGHT` | `float` | `18.0` | Höhe einer Zeile in logischen Pixeln. |
| `CELL_WIDTH` | `float` | `8.0` | Breite einer Zelle in logischen Pixeln. |
| `BASELINE` | `float` | `14.0` | Abstand der Grundlinie von der Oberkante der Zeile. |
| `TAB_CELLS` | `int` | `4` | Zellen eines Tabulators. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RichCodeTextArea()` | Erzeugt ein leeres Eingabefeld. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setText(String value)` | Ersetzt den Inhalt; der Undo-Verlauf wird verworfen. | `value`: neuer Text (`\r\n` wird zu `\n`) | – | – |
| `String getText()` | Liefert den Inhalt. | – | Text mit `\n` als Zeilenende | – |
| `int length()` | Liefert die Länge des Inhalts. | – | Länge in UTF-16-Einheiten | – |
| `void setWordWrap(boolean enabled)` | Schaltet den Wortumbruch. | `enabled`: `true` für Umbruch an der Feldbreite | – | – |
| `boolean isWordWrap()` | Liefert, ob Wortumbruch aktiv ist. | – | `true` bei Umbruch | – |
| `void setLineNumbers(boolean enabled)` | Schaltet die Zeilennummern. | `enabled`: `true` für Zeilennummern am linken Rand | – | – |
| `void setClock(LongSupplier nanoClock)` | Ersetzt die Zeitquelle für das Zusammenfassen von Tipp-Befehlen (Tests). | `nanoClock`: Uhr in Nanosekunden | – | – |
| `void setSpans(List<RichCodeTextArea.Span> newSpans)` | Setzt feste Syntax-Spans (werden bei Änderungen des Textes nicht verschoben; besser `setHighlighter`). | `newSpans`: Spans, nach Beginn sortiert | – | – |
| `void setHighlighter(Function<String, List<RichCodeTextArea.Span>> function)` | Setzt einen Highlighter, der nach jeder Änderung die Spans neu berechnet. | `function`: Text zu Spans (nach Beginn sortiert, überlappungsfrei) | – | – |
| `List<RichCodeTextArea.Span> spans()` | Liefert die aktuellen Syntax-Spans. | – | unveränderliche Liste | – |
| `void setEditListener(RichCodeTextArea.EditListener listener)` | Setzt den Änderungs-Beobachter, z. B. für inkrementelles Parsen. | `listener`: Beobachter oder `null` | – | – |
| `static int cellWidth(int codePoint)` | Liefert die Zellenbreite eines Zeichens. | `codePoint`: Unicode-Zeichen | `0` für kombinierende Zeichen, `2` für breite (CJK u. a.), `{@value #TAB_CELLS}` für Tabulator, sonst `1` | – |
| `int rowCount()` | Liefert die Anzahl der Anzeigezeilen (nach Umbruch). | – | Zeilenanzahl | – |
| `String rowText(int row)` | Liefert den Text einer Anzeigezeile. | `row`: Anzeigezeile ab `0` | Text ohne Zeilenende | – |
| `int logicalLineOfRow(int row)` | Liefert die logische Zeile (`0`-basiert) einer Anzeigezeile. | `row`: Anzeigezeile | logische Zeile | – |
| `int rowOfOffset(int offset)` | Liefert die Anzeigezeile eines Zeichenindex. | `offset`: Zeichenindex | Anzeigezeile | – |
| `int caret()` | Liefert die Cursor-Position. | – | Zeichenindex | – |
| `int anchor()` | Liefert den Ankerpunkt der Selektion. | – | Zeichenindex (gleich `caret()` ohne Auswahl) | – |
| `void setSelection(int newAnchor, int newCaret)` | Setzt Anker und Cursor. | `newAnchor`: Ankerindex<br>`newCaret`: Cursorindex | – | – |
| `String selectedText()` | Liefert den ausgewählten Text. | – | Auswahl oder leerer Text | – |
| `boolean hasSelection()` | Liefert, ob etwas ausgewählt ist. | – | `true` bei Auswahl | – |
| `void insert(String value)` | Fügt Text an der Cursor-Position ein und ersetzt eine vorhandene Auswahl. | `value`: einzufügender Text | – | – |
| `void deleteBackward()` | Löscht die Auswahl oder das Zeichen (samt kombinierender Akzente) vor dem Cursor. | – | – | – |
| `void deleteForward()` | Löscht die Auswahl oder das Zeichen hinter dem Cursor. | – | – | – |
| `boolean undo()` | Macht den letzten Befehl rückgängig. | – | `false`, wenn nichts rückgängig zu machen ist | – |
| `boolean redo()` | Stellt den zuletzt rückgängig gemachten Befehl wieder her. | – | `false`, wenn nichts wiederherzustellen ist | – |
| `int undoDepth()` | Liefert die Tiefe des Undo-Stapels. | – | Anzahl rückgängig machbarer Befehle | – |
| `int redoDepth()` | Liefert die Tiefe des Redo-Stapels. | – | Anzahl wiederherstellbarer Befehle | – |
| `void attachIme(RichCodeTextArea.ImeBridge bridge)` | Verbindet die IME-Anbindung; sie erhält bei jeder Änderung von Cursor, Preedit oder Layout das Rechteck. | `bridge`: Empfänger oder `null` | – | – |
| `void setPreedit(String value, int caretInValue)` | Setzt den aktuellen Preedit-Text (Zeichen, die die IME noch nicht eingefügt hat). | `value`: Preedit-Text; leer beendet die Komposition<br>`caretInValue`: Cursorposition im Preedit (UTF-16-Index, `0..length`) | – | – |
| `String preedit()` | Liefert den aktuellen Preedit-Text. | – | Preedit oder leerer Text | – |
| `void clearPreedit()` | Beendet die Komposition ohne Einfügen. | – | – | – |
| `Rect2f imeRect()` | Liefert das Cursor-Rechteck für die IME in logischen Koordinaten: Breite `1`, Höhe `BASELINE`; die Oberkante ist die Zeilenoberkante, die Unterkante die Grundlinie. Mit aktivem Preedit steht es am Preedit-Cursor. | – | Rechteck in logischen Koordinaten | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |
| `int topRow()` | Liefert die oberste sichtbare Anzeigezeile. | – | Zeile ab `0` | – |
| `void setKeyInterceptor(RichCodeTextArea.KeyInterceptor interceptor)` | Setzt die Tastaturbelegung. | `interceptor`: Belegung oder `null` für die Standardbelegung | – | – |
| `int offsetAtPoint(float lx, float ly)` | Liefert den Zeichenindex unter einem Punkt. | `lx`: logische X-Koordinate<br>`ly`: logische Y-Koordinate | nächstgelegener Zeichenindex | – |
| `List<RichCodeTextArea.Span> spansOfRow(int row)` | Liefert eine Kopie der Zeilen-Spans zur Diagnose: alle Spans, die die Anzeigezeile berühren. | `row`: Anzeigezeile | Spans der Zeile | – |
| `Rect2f caretRect(int offset)` | Liefert das Cursor-Rechteck eines Zeichenindex. | `offset`: Zeichenindex | Rechteck in logischen Koordinaten (Breite `1`, Höhe `LINE_HEIGHT`) | – |
| `void centerOnLine(int line)` | Scrollt so, dass eine logische Zeile möglichst in der Mitte steht; der Cursor bleibt unverändert. | `line`: logische Zeile ab `0` | – | – |

## `RichCodeTextArea.EditListener`

```text
static interface RichCodeTextArea.EditListener
```

Meldet jede Textänderung (Tippen, Löschen, Einfügen, Undo, Redo, `setText`) (`#1232`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void edited(int offset, int removedLength, String inserted)` | Text wurde geändert. | `offset`: Beginn der Änderung<br>`removedLength`: Anzahl ersetzter Zeichen<br>`inserted`: eingefügter Text | – | – |

## `RichCodeTextArea.ImeBridge`

```text
static interface RichCodeTextArea.ImeBridge
```

Empfänger für das Cursor-Rechteck der IME (z. B. `GlfwImeBridge`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setPreeditCursorRectangle(Rect2f logicalRect)` | Meldet das Cursor-Rechteck in logischen Koordinaten. | `logicalRect`: Rechteck; die Unterkante ist die Grundlinie der Cursor-Zeile | – | – |

## `RichCodeTextArea.KeyInterceptor`

```text
static interface RichCodeTextArea.KeyInterceptor
```

Fängt Tasten vor der Standardbehandlung ab (modale Tastaturbelegungen, `#1362`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean keyPressed(int key, int mods)` | Behandelt eine Funktions- oder Steuertaste. | `key`: GLFW-Tastencode<br>`mods`: GLFW-Modifikatoren | `true`, wenn die Taste verbraucht ist | – |
| `boolean charTyped(char ch)` | Behandelt ein getipptes Zeichen. | `ch`: Zeichen | `true`, wenn das Zeichen verbraucht ist | – |

## `RichCodeTextArea.Span`

```text
static final record RichCodeTextArea.Span
```

Farbspanne eines Syntax-Tokens.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `start` | `int` | erster Zeichenindex (UTF-16, einschließlich) |
| `end` | `int` | Zeichenindex hinter dem Token (ausschließlich) |
| `colorHex` | `String` | Farbe als `#RRGGBB` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Span(int start, int end, String colorHex)` | – | `start`<br>`end`<br>`colorHex` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int start()` | – | – | – | – |
| `int end()` | – | – | – | – |
| `String colorHex()` | – | – | – | – |

## `RtlLayoutMirror`

```text
final class RtlLayoutMirror
```

Spiegelt einen fertig berechneten (LTR-)Layoutbaum bei rechts-nach-links-Sprachen (`#2634`). Der Durchlauf arbeitet nachgelagert auf den Layout-Rechtecken: Jedes sichtbare Kind eines Containers (`HBox`, `Grid`, `Fixed`, `AnchorLayout` …) wird an der vertikalen Mittelachse seines Elternknotens gespiegelt, `x' = links + rechts - (x + breite)`, samt aller Nachfahren; danach wird rekursiv jeder Teilbaum an seiner eigenen Achse gespiegelt. Dadurch kehrt sich die Reihenfolge horizontaler Container und das Raster um, und `LEFT`-Anker landen rechts. Beim `AnchorLayout` ist die Achse die Mitte der Safe-Zone, weil physische Sicherheitsränder nicht mitwandern. Die logische Fokus-/Kindreihenfolge bleibt unverändert. Alle Knoten erhalten `UiNode#isMirrored()`; Fortschrittsbalken (`Bar`) laufen dann von rechts, die `Viewport`-Scrollbar sitzt links, und reine Pfeil-Beschriftungen von `TextButton` werden gespiegelt (`mirrorNavigationGlyphs(String)`). Der Durchlauf ist je Layout-Lauf genau einmal anzuwenden (macht `Screen#layout(float, float)`), da das Layout die LTR-Rechtecke vorher neu berechnet.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void apply(UiNode root, UiLayoutDirection direction)` | Wendet die Layoutrichtung auf einen frisch berechneten Baum an. | `root`: Wurzel des (LTR-)Layouts, darf `null` sein<br>`direction`: gewünschte Richtung; bei `UiLayoutDirection#LTR` werden nur Spiegel-Flags gelöscht | – | – |
| `static String mirrorNavigationGlyphs(String text)` | Spiegelt eine reine Pfeil-Beschriftung (`<`, `>`, `◀`, `▶`, `←`, `→`, `‹`, `›`, `«`, `»`, auch wiederholt oder mit Leerzeichen). Text mit anderen Zeichen bleibt unverändert. | `text`: Beschriftung, darf `null` sein | gespiegelte Beschriftung oder der unveränderte Text | – |

## `RubyAnnotationRenderer`

```text
class RubyAnnotationRenderer extends TextWidget
```

Textwidget für Furigana/Pinyin (`#1884`), Markup `{ruby:漢|かん}`. Zeilen mit Lesehilfe erhalten zusätzliche Kopfhöhe; Satz und Zeichnen übernimmt `StyledTextLayout`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RubyAnnotationRenderer(String markup)` | Erzeugt das Widget. | `markup`: Text mit Ruby-Markup | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<StyledTextLayout.RubyLayout> annotations()` | Platzierte Lesehilfen. | – | je Basis-Glyphfolge eine zentrierte Anmerkung | – |

## `SafeAreaMaskScreen`

```text
class SafeAreaMaskScreen extends Screen
```

Zuschaltbare Safe-Area-Maske über Fenster B (`#1347`): 90-%-Action- und 80-%-Title-Rahmen, gerechnet auf der logischen Spielfläche. Weil diese als Ganzes skaliert und gelettert wird, gelten die Anteile bei jeder Fenstergröße.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"safe_area_mask"` | Screen-Name. |
| `ACTION_SAFE` | `float` | `0.9` | Anteil des Action-Safe-Rahmens. |
| `TITLE_SAFE` | `float` | `0.8` | Anteil des Title-Safe-Rahmens. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SafeAreaMaskScreen()` | Erzeugt die Maske (nicht modal, oberste Ebene). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Rect2f frame(Rect2f content, float fraction)` | Zentrierter Rahmen mit einem Anteil der Breite und Höhe. | `content`: sichtbare Spielfläche<br>`fraction`: Anteil in `(0, 1]` | Rahmen | – |

## `SafeMenuHoverTriangle`

```text
final record SafeMenuHoverTriangle
```

Gedämpftes Schutzdreieck zwischen Zeiger und offenem Untermenü (`#1948`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `apexX` | `float` | Spitze X (Zeiger beim Verlassen des Eintrags, um `{@value #SLACK}` px zurückgesetzt) |
| `apexY` | `float` | Spitze Y |
| `edgeX` | `float` | X der zugewandten Untermenü-Kante |
| `top` | `float` | obere Ecke |
| `bottom` | `float` | untere Ecke |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SLACK` | `float` | `12.0` | Toleranz in Pixeln, die Treppenschritte ganzzahliger Mauspositionen abfängt. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SafeMenuHoverTriangle(float apexX, float apexY, float edgeX, float top, float bottom)` | – | `apexX`<br>`apexY`<br>`edgeX`<br>`top`<br>`bottom` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SafeMenuHoverTriangle between(float x, float y, Rect2f submenu)` | Baut das Dreieck zur nächstliegenden Untermenü-Kante. | `x`: Zeiger X<br>`y`: Zeiger Y<br>`submenu`: Untermenü | Dreieck | – |
| `boolean contains(float x, float y)` | Prüft, ob der Zeiger noch im Korridor liegt. | `x`: Zeiger X<br>`y`: Zeiger Y | `true` innerhalb des Dreiecks | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float apexX()` | – | – | – | – |
| `float apexY()` | – | – | – | – |
| `float edgeX()` | – | – | – | – |
| `float top()` | – | – | – | – |
| `float bottom()` | – | – | – | – |

## `SaveLoadScreen`

```text
class SaveLoadScreen extends Screen
```

Dual-mode Save/Load screen (`Z = 400`, modal) supporting paginated 6-slot grids across 5 pages, Quick Save / Auto Save filter tabs, custom save naming, PNG thumbnail previews, metadata display, and slot deletion.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"save_load"` | Canonical screen registry name. |
| `SLOTS_PER_PAGE` | `int` | `6` | Number of save cards rendered per page. |
| `TOTAL_PAGES` | `int` | `5` | Number of manual save pages (`1..5`). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SaveLoadScreen(ScriptSession session, ScreenManager screenManager)` | Creates a `SaveLoadScreen` bound to `session` and `screenManager`. | `session`: active script session<br>`screenManager`: UI screen manager | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void applyLocalizedLabels()` | Updates header, filter tabs, and action labels from `LocalizationManager`. | – | – | – |
| `void toggleKeyboard()` | Öffnet oder schließt die Bildschirmtastatur für den Spielstandnamen (`#1921`). Solange sie offen ist, ersetzt sie die Slot-Liste und hat den Fokus. | – | – | – |
| `OnScreenVirtualKeyboard getVirtualKeyboard()` | Die offene Bildschirmtastatur. | – | Tastatur oder `null` | – |
| `void onHide()` | – | – | – | – |
| `void update(double dt)` | – | `dt` | – | – |
| `void onShow()` | – | – | – | – |
| `void setMode(SaveLoadScreen.Mode mode)` | Switches between `Mode#SAVE` and `Mode#LOAD` and refreshes slots. | `mode`: target mode | – | – |
| `SaveLoadScreen.Mode getMode()` | Returns the mode value. | – | the resulting value | – |
| `void setFilterTab(SaveLoadScreen.FilterTab tab)` | Selects the active slot filter tab (`MANUAL`, `QUICK`, or `AUTO`). | `tab`: target slot category tab | – | – |
| `SaveLoadScreen.FilterTab getFilterTab()` | Returns the active slot filter tab. | – | active `FilterTab` | – |
| `void setPage(int pageIndex)` | Navigates to a 0-based page index in `[0, TOTAL_PAGES - 1]`. | `pageIndex`: target 0-based page index | – | – |
| `int getCurrentPage()` | Returns the 0-based current save page index. | – | current page index | – |
| `void refreshSlots()` | Reloads slot metadata from `SaveManager` and rebuilds the slot grid. | – | – | – |
| `void handleSlotAction(String slotId)` | Executes save or load for the given `slotId` according to the active `Mode`. | `slotId`: save slot identifier | – | – |
| `void handleSlotDelete(String slotId)` | Deletes `slotId` from disk and refreshes the grid. | `slotId`: save slot identifier | – | – |
| `List<SaveLoadScreen.SlotCardView> getVisibleCards()` | Returns the visibleCards value. | – | the resulting value | – |
| `TextInput getCustomNameInput()` | Returns the customNameInput value. | – | the resulting value | – |
| `List<TextButton> getPageButtons()` | Returns the pageButtons value. | – | the resulting value | – |

## `SaveLoadScreen.FilterTab`

```text
static final enum SaveLoadScreen.FilterTab
```

Slot filter category tab.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MANUAL` | Manual option. |
| `QUICK` | Quick option. |
| `AUTO` | Auto option. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SaveLoadScreen.FilterTab[] values()` | – | – | – | – |
| `static SaveLoadScreen.FilterTab valueOf(String name)` | – | `name` | – | – |

## `SaveLoadScreen.Mode`

```text
static final enum SaveLoadScreen.Mode
```

Active interaction mode.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SAVE` | Save option. |
| `LOAD` | Load option. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SaveLoadScreen.Mode[] values()` | – | – | – | – |
| `static SaveLoadScreen.Mode valueOf(String name)` | – | `name` | – | – |

## `SaveLoadScreen.SlotCardView`

```text
static final class SaveLoadScreen.SlotCardView
```

Interactive slot card model exposed for UI binding and verification.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String getSlotId()` | Returns the slotId value. | – | the resulting value | – |
| `Frame getCardNode()` | Returns the cardNode value. | – | the resulting value | – |
| `TextWidget getTitleLabel()` | Returns the titleLabel value. | – | the resulting value | – |
| `TextWidget getMetaLabel()` | Returns the metaLabel value. | – | the resulting value | – |
| `TextWidget getPreviewTextLabel()` | Returns the previewTextLabel value. | – | the resulting value | – |
| `TextButton getActionButton()` | Returns the actionButton value. | – | the resulting value | – |
| `TextButton getDeleteButton()` | Returns the deleteButton value. | – | the resulting value | – |
| `boolean isOccupied()` | Returns whether occupied is active. | – | the resulting value | – |
| `boolean hasThumbnail()` | Executes `hasThumbnail`. | – | the resulting value | – |
| `int getThumbnailWidth()` | Returns the thumbnailWidth value. | – | the resulting value | – |
| `int getThumbnailHeight()` | Returns the thumbnailHeight value. | – | the resulting value | – |

## `SaveModMismatchPanel`

```text
final class SaveModMismatchPanel
```

Hilfen für die Mod-Liste im Spielstand (`#5850`): aktive Mods in die Spielstand-Form bringen und beim Laden eine Warnung mit Mod-Namen anzeigen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `WARNING_ID` | `String` | `"save-mod-warning"` | ID des Warnungs-Widgets, damit Tests und Oberflächen es finden. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<SaveSlotData.SavedMod> activeMods(List<InstalledMod> loadOrder)` | Aktive Mods in Ladereihenfolge als Spielstand-Einträge. Fehlt ein Anzeigename, wird die ID verwendet. | `loadOrder`: aktive Mods | Einträge für `SaveSlotData#activeMods()` | – |
| `static VBox panel(List<String> warnings)` | Warnungen als sichtbare Textelemente. Ohne Warnungen ist das Ergebnis leer. | `warnings`: Warnungen aus `SaveModCompatibility.warnings` | Container mit einem Textelement je Warnung | – |

## `SceneTimeline`

```text
final class SceneTimeline
```

Gemeinsames Datenmodell von Dope-Sheet und Kurven-Editor (`#1233`, `#1234`): Zeitspuren mit Keyframes. Jeder Keyframe trägt die Kontrollpunkte der kubischen Bezier-Kurve zum nachfolgenden Keyframe.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SceneTimeline()` | Erzeugt eine leere Zeitleiste. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SceneTimeline.Track addTrack(SceneTimeline.TrackKind kind, String target, String property)` | Fügt eine Spur hinzu. | `kind`: Art<br>`target`: Zielobjekt<br>`property`: Eigenschaft oder `null` | Spur | – |
| `List<SceneTimeline.Track> tracks()` | Liefert die Spuren. | – | unveränderliche Sicht | – |
| `void addMarker(double time)` | Setzt einen Marker als Fangpunkt (`#1268`). | `time`: Sekunden | – | – |
| `List<Double> markers()` | Liefert die Marker. | – | Zeiten | – |
| `boolean isAudible(SceneTimeline.Track track)` | Prüft, ob eine Spur wirkt: nicht stumm und, falls irgendeine Spur solo ist, selbst solo. | `track`: Spur | `true`, wenn hörbar bzw. sichtbar | – |

## `SceneTimeline.Keyframe`

```text
static final class SceneTimeline.Keyframe
```

Ein veränderlicher Keyframe.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double time()` | Liefert die Zeit. | – | Sekunden | – |
| `float value()` | Liefert den Wert. | – | Wert | – |
| `float x1()` | Liefert den ersten Kontrollpunkt, Zeitanteil. | – | Wert in `[0, 1]` | – |
| `float y1()` | Liefert den ersten Kontrollpunkt, Wertanteil. | – | Anteil (darf überschwingen) | – |
| `float x2()` | Liefert den zweiten Kontrollpunkt, Zeitanteil. | – | Wert in `[0, 1]` | – |
| `float y2()` | Liefert den zweiten Kontrollpunkt, Wertanteil. | – | Anteil (darf überschwingen) | – |
| `void setValue(float newValue)` | Setzt den Wert. | `newValue`: Wert | – | – |
| `void setEase(float p1x, float p1y, float p2x, float p2y)` | Setzt die Kurve zum nächsten Keyframe; die Zeitanteile werden auf `[0, 1]` geklemmt. | `p1x`: erster Punkt, Zeit<br>`p1y`: erster Punkt, Wert<br>`p2x`: zweiter Punkt, Zeit<br>`p2y`: zweiter Punkt, Wert | – | – |

## `SceneTimeline.Track`

```text
static final class SceneTimeline.Track
```

Eine Spur. Spuren ohne Eigenschaft (Audio, Say) werden nicht interpoliert.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SceneTimeline.TrackKind kind()` | Liefert die Art. | – | Art | – |
| `String target()` | Liefert das Zielobjekt. | – | Name | – |
| `String property()` | Liefert die animierte Eigenschaft. | – | `xpos`, `ypos`, `zoom`, `alpha`, `rotate` oder `null` | – |
| `List<SceneTimeline.Keyframe> keys()` | Liefert die Keyframes in Zeitreihenfolge. | – | unveränderliche Sicht | – |
| `SceneTimeline.Keyframe add(double time, float value)` | Fügt einen Keyframe mit linearer Kurve ein. | `time`: Sekunden (`>= 0`)<br>`value`: Wert | Keyframe | – |
| `boolean isMuted()` | Prüft, ob die Spur stummgeschaltet ist (`#1269`). | – | `true`, wenn stumm | – |
| `void setMuted(boolean value)` | Schaltet die Spur stumm. | `value`: neuer Zustand | – | – |
| `boolean isSolo()` | Prüft, ob die Spur isoliert ist. | – | `true` bei Solo | – |
| `void setSolo(boolean value)` | Isoliert die Spur. | `value`: neuer Zustand | – | – |
| `boolean isLocked()` | Prüft, ob die Spur schreibgeschützt ist. | – | `true`, wenn gesperrt | – |
| `void setLocked(boolean value)` | Sperrt die Spur gegen Zeitänderungen. | `value`: neuer Zustand | – | – |

## `SceneTimeline.TrackKind`

```text
static final enum SceneTimeline.TrackKind
```

Art einer Spur.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CHARACTER` | Charakter. |
| `CAMERA` | Kamera. |
| `AUDIO` | Audio-Cue. |
| `LIGHT` | Licht. |
| `SAY` | Say-Segment. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SceneTimeline.TrackKind[] values()` | – | – | – | – |
| `static SceneTimeline.TrackKind valueOf(String name)` | – | `name` | – | – |

## `SceneTimelineEvaluator`

```text
final class SceneTimelineEvaluator
```

Wertet eine `SceneTimeline` zu einem Zeitpunkt aus und exportiert sie als ATL-Transform (`#1234`). Der Auswerter hält keinen Cache: Änderungen an Keyframes oder Tangenten wirken beim nächsten Aufruf. Er rechnet wie die ATL-Laufzeit (`Easing.cubicBezier` auf `float`-Fortschritt), und der Export schreibt dieselben `float`-Kontrollpunkte als `warp cubic_bezier(...)`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PROPERTIES` | `List<String>` | – | Animierbare Eigenschaften. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SceneTimelineEvaluator(SceneTimeline timeline)` | Erzeugt einen Auswerter. | `timeline`: Zeitleiste | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float sample(SceneTimeline.Track track, double time)` | Liefert den Wert einer Spur. | `track`: Spur mit mindestens einem Keyframe<br>`time`: Sekunden | interpolierter Wert; vor dem ersten bzw. nach dem letzten Keyframe dessen Wert | – |
| `void apply(String target, double time, Transform2D out)` | Überträgt alle animierten Eigenschaften eines Ziels auf eine Transformation. | `target`: Zielobjekt<br>`time`: Sekunden<br>`out`: Transformation | – | – |
| `String exportAtl(String transformName, String target)` | Exportiert die Spuren eines Ziels als vJava-ATL. | `transformName`: Name des Transforms<br>`target`: Zielobjekt | `transform`-Definition mit je einem parallelen Block pro Eigenschaft | – |

## `Screen`

```text
class Screen
```

Declarative UI screen container holding a root `UiNode` tree, Z-order, modal flag, screen-scoped keyboard shortcuts, and periodic timers.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Screen(String name)` | Creates a non-modal screen with default Z-order. | `name`: canonical screen name | – |
| `Screen(String name, int zOrder, boolean modal)` | Creates a screen with explicit Z-order and modality. | `name`: canonical screen name<br>`zOrder`: render layer Z-order<br>`modal`: whether the screen blocks lower input | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onShow()` | Refreshes screen contents from backing state before layout/display. | – | – | – |
| `void onHide()` | Invoked when the screen is hidden or dismissed. | – | – | – |
| `Screen keepUnscaled()` | Nimmt den Screen von UI-Skalierung und Rändern aus, etwa weil er in Bühnenkoordinaten zeichnet. | – | `this` | – |
| `float uiScale()` | Wirksamer UI-Skalierungsfaktor dieses Screens (`#1960`). | – | Faktor | – |
| `float localX(float x)` | Rechnet eine Canvas-Koordinate in die Layoutkoordinaten dieses Screens um. | `x`: Canvas-X | Layout-X | – |
| `float localY(float y)` | Wie `localX(float)` für die Senkrechte. | `y`: Canvas-Y | Layout-Y | – |
| `void layout(float logicalWidth, float logicalHeight)` | Resolves layout of the root `UiNode` tree within the logical viewport. | `logicalWidth`: logical viewport width<br>`logicalHeight`: logical viewport height | – | – |
| `UiLayoutDirection getLayoutDirection()` | Liefert die Layoutrichtung dieses Screens (`#2634`). | – | `UiLayoutDirection#LTR` (Standard) oder `UiLayoutDirection#RTL` | – |
| `Screen setLayoutDirection(UiLayoutDirection layoutDirection)` | Setzt die Layoutrichtung; wirksam ab dem nächsten `layout(float, float)` (`#2634`). | `layoutDirection`: neue Richtung (`null` wird als `UiLayoutDirection#LTR` behandelt) | `this` | – |
| `void update(double dt)` | Advances timers and root UI animations. | `dt`: delta time in seconds | – | – |
| `FieldValidatorChain getValidator(String inputId)` | Regelkette eines validierten Eingabefelds (`#1858`), etwa für Eindeutigkeits- oder asynchrone Regeln. | `inputId`: `id` des Eingabefelds | Kette oder `null` | – |
| `boolean trySubmit()` | Liefert ausstehende Bindungen aus, prüft alle Formularfelder und sagt, ob abgeschickt werden darf. | – | `true`, wenn jedes Feld gültig und keine Prüfung offen ist | – |
| `AnimationTrack.Player getKeyframePlayer(String id)` | Abspieler einer `keyframes`-Timeline: Pause, Richtung, Tempo und die nicht automatisch angewandten Werte (`scale`, `translate`, `rotate`, `color`). | `id`: Name | Abspieler oder `null` | – |
| `void addAnimator(DoubleConsumer animator)` | Registriert eine Animation, die nach dem Widget-Update mit `dt` fortgeschrieben wird. | `animator`: Fortschreibung in Spielzeit | – | – |
| `SpringTransitionEngine getSpringTransitions()` | Liefert die Federphysik-Transitions dieses Screens (`#1826`) und legt sie bei Bedarf an; sie werden in `update(double)` fortgeschrieben. | – | Transition-Engine des Screens | – |
| `void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, double elapsedSeconds)` | Renders this screen if visible. | `pipeline`: 2D render pipeline<br>`fontManager`: font manager<br>`textureManager`: texture manager<br>`elapsedSeconds`: total elapsed clock seconds | – | – |
| `Screen addKeyBinding(int glfwKey, Runnable action)` | Registers a key binding with no required modifier mask. | `glfwKey`: GLFW key code<br>`action`: action callback | `this` | – |
| `Screen addKeyBinding(int glfwKey, int requiredModsMask, Runnable action)` | Registers a key binding with an explicit modifier bitmask. | `glfwKey`: GLFW key code<br>`requiredModsMask`: required modifier bitmask<br>`action`: action callback | `this` | – |
| `Screen addTimer(double intervalSeconds, boolean repeat, Runnable action)` | Registers a periodic or one-shot timer on this screen. | `intervalSeconds`: trigger interval in seconds<br>`repeat`: whether to repeat<br>`action`: callback action | `this` | – |
| `boolean triggerKeyBindings(int key, int mods)` | Dispatches matching key bindings for the given GLFW key event. | `key`: GLFW key code<br>`mods`: active GLFW modifier flags | `true` if a binding matched and ran | – |
| `List<Screen.KeyBinding> getKeyBindings()` | Returns an unmodifiable view of registered key bindings. | – | list of key bindings | – |
| `String getName()` | Returns the canonical screen name. | – | screen name | – |
| `int getZOrder()` | Returns the screen Z-order. | – | Z-order | – |
| `Screen setZOrder(int zOrder)` | Sets the screen Z-order. | `zOrder`: Z-order layer value | `this` | – |
| `boolean isModal()` | Returns whether this screen is modal. | – | `true` if modal | – |
| `Screen setModal(boolean modal)` | Sets whether this screen is modal. | `modal`: modal flag | `this` | – |
| `boolean isVisible()` | Returns whether this screen is visible. | – | `true` if visible | – |
| `Screen setVisible(boolean visible)` | Sets screen visibility. | `visible`: visibility flag | `this` | – |
| `UiNode getRoot()` | Returns the root UI node. | – | root node (nullable) | – |
| `Screen setRoot(UiNode root)` | Sets the root UI node. | `root`: root node | `this` | – |
| `double getTransitionDurationSeconds()` | Returns the configured fade show/hide duration in seconds (`0.0` means instant). | – | transition duration in seconds | – |
| `Screen setTransitionDurationSeconds(double seconds)` | Sets the fade show/hide duration in seconds (`<= 0` disables animation). | `seconds`: transition duration in seconds | `this` | – |
| `boolean isTransitioning()` | Returns whether this screen is currently animating a show or hide transition. | – | `true` if transitioning | – |
| `boolean isHidingTransition()` | Returns whether this screen is currently fading out before hiding. | – | `true` when fading out | – |

## `Screen.KeyBinding`

```text
static final record Screen.KeyBinding
```

Screen-scoped keyboard shortcut binding.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `glfwKey` | `int` | GLFW key code |
| `requiredModsMask` | `int` | required modifier bitmask |
| `action` | `Runnable` | callback to run when triggered |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `KeyBinding(int glfwKey, int requiredModsMask, Runnable action)` | – | `glfwKey`<br>`requiredModsMask`<br>`action` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int glfwKey()` | – | – | – | – |
| `int requiredModsMask()` | – | – | – | – |
| `Runnable action()` | – | – | – | – |

## `Screen.ScreenTimer`

```text
static final class Screen.ScreenTimer
```

Screen-scoped timer entry.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScreenTimer(double intervalSeconds, boolean repeat, Runnable action)` | Creates a screen timer. | `intervalSeconds`: timer interval in seconds<br>`repeat`: whether the timer repeats after firing<br>`action`: callback invoked on trigger | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void update(double dt)` | Advances elapsed timer time and triggers actions when the interval completes. | `dt`: delta seconds | – | – |
| `boolean isFinished()` | Returns whether this one-shot timer has completed. | – | `true` if finished | – |

## `ScreenAstBuilder`

```text
final class ScreenAstBuilder
```

Instantiates a live `Screen` and its full `UiNode` container/widget tree directly from a parsed `VJavaAst.ScreenDef` AST node.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Screen build(VJavaAst.ScreenDef def, ScriptRuntime runtimeOrNull, Consumer<String> actionDispatcher)` | Builds a runnable `Screen` from `def`, wiring text interpolation, conditional branches, `StateStore` variable bindings for sliders/inputs/bars, and UI actions. | `def`: parsed screen AST definition<br>`runtimeOrNull`: optional active `ScriptRuntime` for variable lookup/mutation<br>`actionDispatcher`: callback receiving action expressions (e.g. `"Return()"`, `"Jump(\"town\")"`) | constructed `Screen` | – |
| `static Screen build(VJavaAst.ScreenDef def, ScriptRuntime runtimeOrNull, Consumer<String> actionDispatcher, UiThemeTokenSheet themes)` | Wie `build(VJavaAst.ScreenDef, ScriptRuntime, Consumer)`, meldet den Widget-Baum aber am Theme-Sheet an, sodass `var(--token)`-Bindungen einem Theme-Wechsel ohne Neubau folgen (`#1842`). | `def`: parsed screen AST definition<br>`runtimeOrNull`: optional active `ScriptRuntime`<br>`actionDispatcher`: callback receiving action expressions<br>`themes`: Token-Sheet | constructed `Screen` | – |

## `ScreenMagnifierOverlay`

```text
class ScreenMagnifierOverlay extends Screen
```

Bildschirmlupe (`#1880`), umschaltbar mit `Strg+M`, mit der Maus verschiebbar, Zoom 2x bis 4x per Mausrad. Als oberster Screen kopiert sie das fertige Bild (Spielfeld und UI) in ein eigenes Ziel und zeichnet erst danach vergrößert zurück; die Linse ist so nie Teil ihrer eigenen Quelle.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"screen_magnifier"` | Screen-Name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScreenMagnifierOverlay()` | Erzeugt die ausgeschaltete Lupe. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void toggle()` | Schaltet die Linse um. | – | – | – |
| `boolean isActive()` | Ob die Linse sichtbar ist. | – | Zustand | – |
| `Rect2f lensBounds()` | Linsenrechteck in logischen Koordinaten. | – | Rechteck | – |
| `void moveTo(float x, float y)` | Verschiebt die Linse. | `x`: linke Kante<br>`y`: obere Kante | – | – |
| `float zoom()` | Vergrößerung. | – | 2 bis 4 | – |
| `void setZoom(float zoom)` | Setzt die Vergrößerung. | `zoom`: wird auf 2 bis 4 begrenzt | – | – |
| `void layout(float logicalWidth, float logicalHeight)` | – | `logicalWidth`<br>`logicalHeight` | – | – |
| `void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, double elapsedSeconds)` | – | `pipeline`<br>`fontManager`<br>`textureManager`<br>`elapsedSeconds` | – | – |
| `void magnify(int logicalW, int logicalH)` | Vergrößert im aktuell gebundenen Framebuffer (nach allen anderen Zeichenaufrufen). | `logicalW`: logische Breite des Ziels<br>`logicalH`: logische Höhe des Ziels | – | – |
| `void dispose()` | Gibt das Kopierziel frei (GL-Thread). | – | – | – |

## `ScreenManager`

```text
final class ScreenManager
```

Manages the active stack of UI `Screen`s sorted by Z-order, handling modal input blocking, mouse/keyboard/gamepad focus traversal, and rendering.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TOOLTIP_OVERLAY_NAME` | `String` | `"_tooltip_overlay"` | Internal non-modal overlay screen name used for delayed hover tooltips. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScreenManager()` | Creates an empty `ScreenManager`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setLogicalSize(float width, float height)` | Executes `setLogicalSize`. | `width`: the width argument<br>`height`: the height argument | – | – |
| `void setLayoutDirection(UiLayoutDirection direction)` | Setzt die Layoutrichtung aller Screens (`#2634`); wirksam ab dem nächsten Layout-Lauf. | `direction`: neue Richtung (`null` wird als `UiLayoutDirection#LTR` behandelt) | – | – |
| `void setLayoutLanguage(String language)` | Setzt die Layoutrichtung anhand einer Sprachkennung, z. B. `ar_SA` (`#2634`). | `language`: Sprach-/Locale-Kennung | – | – |
| `void setActionGlyphResolver(ActionGlyphResolver resolver)` | Setzt den Resolver für `{action:name}`-Tags in Textwidgets (`#2442`); er wertet in jedem `update(double, InputManager)` die Eingabe aus und wird an alle `TextWidget`s sichtbarer Screens gebunden, sodass ein Gerätewechsel im selben Frame sichtbar wird. | `resolver`: Resolver oder `null` | – | – |
| `ActionGlyphResolver getActionGlyphResolver()` | Liefert den Prompt-Symbol-Resolver. | – | Resolver oder `null` | – |
| `UiLayoutDirection getLayoutDirection()` | Liefert die aktuelle Layoutrichtung. | – | Richtung | – |
| `void setUiScale(float scale)` | Skaliert das Layout-Koordinatensystem aller Screens außer den mit `Screen#keepUnscaled()` ausgenommenen (`#1960`). | `scale`: Faktor, geklemmt auf `GlobalUiScaleSlider#MIN` bis `GlobalUiScaleSlider#MAX` | – | – |
| `float getUiScale()` | Wirksamer UI-Skalierungsfaktor. | – | Faktor | – |
| `void setSafeInsets(float left, float top, float right, float bottom)` | Hält die Oberfläche von den Rändern fern (`#1958`). | `left`: links in Canvas-Pixeln<br>`top`: oben<br>`right`: rechts<br>`bottom`: unten | – | – |
| `void registerScreen(Screen screen)` | Executes `registerScreen`. | `screen`: the screen argument | – | – |
| `void showScreen(Screen screen)` | Executes `showScreen`. | `screen`: the screen argument | – | – |
| `void pushSubScreen(Screen subScreen)` | Pushes a sub-menu screen onto the LIFO navigation breadcrumb stack and shows it (`#0378`). | `subScreen`: sub-menu screen to show | – | – |
| `boolean popSubScreen()` | Pops and hides the top sub-menu screen from the LIFO breadcrumb stack (`#0378`). | – | `true` if a sub-screen was popped and hidden | – |
| `int getBreadcrumbDepth()` | Returns current sub-screen breadcrumb stack depth. | – | number of open sub-screens on stack | – |
| `void replaceScreen(Screen updatedScreen)` | Replaces an existing live-reloaded screen cleanly without duplicate entries (`#0395`). | `updatedScreen`: replacement screen instance | – | – |
| `void resetFocusForReload()` | Clears any stale widget focus/hover pointers cleanly across live script reloads (`#0420`). | – | – | – |
| `boolean showScreen(String name)` | Executes `showScreen`. | `name`: the name argument | the resulting value | – |
| `boolean hideScreen(String name)` | Executes `hideScreen`. | `name`: the name argument | the resulting value | – |
| `boolean hideScreenImmediate(String name)` | Hides a screen immediately without playing any fade-out transition. | `name`: canonical screen name | `true` if the screen is registered | – |
| `boolean toggleScreen(String name)` | Executes `toggleScreen`. | `name`: the name argument | the resulting value | – |
| `Screen getScreen(String name)` | Executes `getScreen`. | `name`: the name argument | the resulting value | – |
| `List<Screen> getVisibleScreensSorted()` | Returns the visibleScreensSorted value. | – | the resulting value | – |
| `Screen getTopModalScreen()` | Returns the topModalScreen value. | – | the resulting value | – |
| `boolean isModalActive()` | Returns whether modalActive is active. | – | the resulting value | – |
| `List<Screen> getInputEligibleScreensTopDown()` | Returns visible screens eligible for input in top-to-bottom order (stopping at the topmost modal screen). | – | immutable-order list of visible input-eligible screens | – |
| `void setMotionMatrix(MotionSensitivityMatrix matrix)` | Setzt die Bewegungs-Präferenzen (`#1911`); sie wirken ab dem nächsten Frame. | `matrix`: Matrix oder `null` | – | – |
| `void update(double dt, InputManager input)` | Executes `update`. | `dt`: the dt argument<br>`input`: the input argument | – | – |
| `TooltipLockManager tooltips()` | Verzögerungs- und Gruppenregeln der Tooltips (`#1961`). | – | Verwalter | – |
| `void requestFocus(UiNode node)` | Gibt einem Widget den Fokus. | `node`: Widget | – | – |
| `void setReservedKey(int key)` | Reserviert eine Taste für eine Eingabehilfe (Switch-Scanning, `#1881`): sie erreicht weder Screen-Belegungen noch Widgets. | `key`: GLFW-Tastencode oder `-1` | – | – |
| `void routeInput(InputManager input)` | Executes `routeInput`. | `input`: the input argument | – | – |
| `void dispatchMouseMove(float lx, float ly)` | Meldet die Zeigerposition an alle bedienbaren Screens. | `lx`: Canvas-X<br>`ly`: Canvas-Y | – | – |
| `boolean dispatchMouseDown(float lx, float ly, int button)` | Executes `dispatchMouseDown`. | `lx`: the lx argument<br>`ly`: the ly argument<br>`button`: the button argument | the resulting value | – |
| `boolean dispatchMouseUp(float lx, float ly, int button)` | Executes `dispatchMouseUp`. | `lx`: the lx argument<br>`ly`: the ly argument<br>`button`: the button argument | the resulting value | – |
| `boolean dispatchMouseScroll(float lx, float ly, double scrollY)` | Executes `dispatchMouseScroll`. | `lx`: the lx argument<br>`ly`: the ly argument<br>`scrollY`: the scrollY argument | the resulting value | – |
| `boolean dispatchKeyPressed(int key, int mods)` | Executes `dispatchKeyPressed`. | `key`: the key argument<br>`mods`: the mods argument | the resulting value | – |
| `void setOneHandedMode(OneHandedAccessibilityMode mode)` | Setzt den Einhand-Modus mit einrastenden Modifiern (`#1907`). | `mode`: Modus oder `null` | – | – |
| `boolean dispatchCharTyped(char ch)` | Executes `dispatchCharTyped`. | `ch`: the ch argument | the resulting value | – |
| `void cycleFocus(Screen screen, boolean reverse)` | Executes `cycleFocus`. | `screen`: the screen argument<br>`reverse`: the reverse argument | – | – |
| `void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, double elapsedSeconds)` | Executes `render`. | `pipeline`: the pipeline argument<br>`fontManager`: the fontManager argument<br>`textureManager`: the textureManager argument<br>`elapsedSeconds`: the elapsedSeconds argument | – | – |
| `void suppressWidgetKeyPress(int key)` | Verhindert, dass `routeInput(InputManager)` die Flanke dieser Taste im laufenden Frame an den Widget-Baum (fokussierte Buttons usw.) weiterreicht; Screen-Tastenbelegungen und Fokus-Navigation bleiben unberührt. Die Markierung gilt bis zum Ende des nächsten `update(double, InputManager)` (P0-Welle 9b, #2427: die Weiter-Taste wirkt mit fokussiertem Widget genauso wie ohne). | `key`: GLFW-Tastencode; Werte außerhalb des verfolgten Bereichs werden ignoriert | – | – |
| `UiNode getFocusedNode()` | Returns the focusedNode value. | – | the resulting value | – |
| `GamepadNavigationRouter getGamepadRouter()` | Returns the integrated `GamepadNavigationRouter` used for UI focus navigation. | – | gamepad navigation router | – |
| `float getLogicalWidth()` | Returns the logicalWidth value. | – | the resulting value | – |
| `void setFocusNarrator(Consumer<String> focusNarrator)` | Configures optional accessibility focus narration listener (e.g., wired to TTS interrupt) (`#0388`). | `focusNarrator`: consumer receiving newly focused widget descriptions | – | – |
| `void setUiAudio(SpatialUiAudioCueEngine engine)` | Schaltet die räumlichen UI-Klänge zu (`#1938`, `#1946`). | `engine`: Cue-Engine oder `null` | – | – |
| `void setHaptics(HapticUiBoundaryFeedback feedback)` | Schaltet die Rumble-Rückmeldung an UI-Grenzen zu (`#1975`). | `feedback`: Tor oder `null` | – | – |
| `void addKeyObserver(IntConsumer observer)` | Meldet jeden Tastendruck mit, ohne ihn zu verbrauchen (`#1939`). | `observer`: Empfänger des GLFW-Tastencodes | – | – |
| `void setSoundCueListener(Consumer<UiPolishAndServices.UiCue> soundCueListener)` | Configures optional UI sound cue listener for hover/back cues (`#0381`). | `soundCueListener`: listener notified on focus/back transitions | – | – |
| `float getLogicalHeight()` | Returns the logicalHeight value. | – | the resulting value | – |

## `ScriptOutline`

```text
final class ScriptOutline
```

Einrückungsbasierte Blockstruktur eines vJava-Skripts (`#1255`, `#1256`). Die Analyse arbeitet auch auf unvollständigem Text, wie er beim Tippen entsteht. Ein Block beginnt mit einer Zeile, die auf `:` endet, und reicht bis vor die nächste nicht leere Zeile mit gleicher oder kleinerer Einrückung.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ScriptOutline of(String source)` | Analysiert ein Skript. | `source`: Quelltext | Blockstruktur | – |
| `List<ScriptOutline.Block> blocks()` | Liefert alle Blöcke in Zeilenreihenfolge. | – | Blöcke | – |
| `List<ScriptOutline.Block> blocksOfKind(String kind)` | Liefert alle Blöcke einer Art, etwa alle Labels. | `kind`: Schlüsselwort | Blöcke in Zeilenreihenfolge | – |
| `List<ScriptOutline.Block> path(int line)` | Liefert die Blöcke, die eine Zeile umschließen (einschließlich der Kopfzeile selbst), von außen nach innen. | `line`: Zeile ab `0` | Pfad | – |
| `String statement(int line)` | Liefert eine Zeile ohne Einrückung. | `line`: Zeile ab `0` | Anweisung oder leerer Text | – |

## `ScriptOutline.Block`

```text
static final record ScriptOutline.Block
```

Ein Block.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `String` | Schlüsselwort (`label`, `if`, `menu`, `choice` …) |
| `name` | `String` | Kopfzeile ohne Einrückung und Doppelpunkt |
| `line` | `int` | Zeile der Kopfzeile, ab `0` |
| `end` | `int` | letzte Zeile des Blocks |
| `indent` | `int` | Einrückung der Kopfzeile in Zeichen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Block(String kind, String name, int line, int end, int indent)` | – | `kind`<br>`name`<br>`line`<br>`end`<br>`indent` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String kind()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `int end()` | – | – | – | – |
| `int indent()` | – | – | – | – |

## `ScriptOutlinePanel`

```text
final class ScriptOutlinePanel extends UiNode
```

Outline eines `.vjava`-Skripts (`#1298`): `define`, `label`, `menu`, `screen`, `transform` und `@->{}<<`-Blöcke, filterbar und dem Cursor folgend.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScriptOutlinePanel(SplitEditorPane editor)` | Erzeugt das Panel. | `editor`: beobachtete Editor-Ansicht | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<ScriptOutlinePanel.Symbol> parse(String source)` | Zerlegt ein Skript in Symbole. | `source`: Skripttext | Symbole in Dokumentreihenfolge | – |
| `void refresh()` | Liest Text und Cursor neu; `update(double)` ruft dies in jedem Frame auf. | – | – | – |
| `void update(double dt)` | – | `dt` | – | – |
| `ScriptOutlinePanel.Symbol current()` | Liefert das den Cursor umschließende Symbol. | – | Symbol oder `null` | – |
| `void setFilter(String text)` | Setzt den Filter (Teilzeichenkette von Art oder Name). | `text`: Filter, leer = alles | – | – |
| `List<ScriptOutlinePanel.Symbol> visibleSymbols()` | Liefert die sichtbaren Symbole samt ihrer Eltern. | – | gefilterte Symbole | – |

## `ScriptOutlinePanel.Symbol`

```text
static final record ScriptOutlinePanel.Symbol
```

Symbol.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `String` | Art (`define`, `label`, `menu`, `screen`, `transform`, `java`) |
| `name` | `String` | Anzeigename |
| `start` | `int` | erste Zeile (0-basiert) |
| `end` | `int` | letzte Zeile (inklusive) |
| `depth` | `int` | Verschachtelungstiefe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Symbol(String kind, String name, int start, int end, int depth)` | – | `kind`<br>`name`<br>`start`<br>`end`<br>`depth` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String kind()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `int start()` | – | – | – | – |
| `int end()` | – | – | – | – |
| `int depth()` | – | – | – | – |

## `SegmentedControl`

```text
class SegmentedControl extends UiNode
```

Compact segmented switch / split-button bar (`#0407`) for multi-choice toggles such as `Windowed / Fullscreen / Borderless` or `2D / 3D`, with smooth animated selection highlight (or instant snap when `reduceMotion` is active).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SegmentedControl(List<String> options, BiConsumer<Integer, String> onSelect)` | Creates a `SegmentedControl` with the provided option labels. | `options`: segment labels<br>`onSelect`: callback receiving `(selectedIndex, selectedLabel)` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SegmentedControl setOptions(List<String> options)` | Replaces available segment labels and clamps the active index. | `options`: segment labels | `this` | – |
| `List<String> getOptions()` | Returns immutable view of option labels. | – | option labels | – |
| `SegmentedControl setSelectedIndex(int index)` | Selects a segment index and notifies the change callback if changed. | `index`: segment index | `this` | – |
| `int getSelectedIndex()` | Returns active selected segment index. | – | selected index | – |
| `String getSelectedOption()` | Returns currently selected option label, or empty string if empty. | – | selected option label | – |
| `float getAnimatedIndex()` | Returns animated floating-point highlight index in `[0, options.size() - 1]`. | – | animated segment position | – |
| `SegmentedControl setReduceMotion(boolean reduceMotion)` | Enables or disables smooth highlight sliding. | `reduceMotion`: `true` to snap instantly without interpolation | `this` | – |
| `boolean isReduceMotion()` | Returns whether reduced motion is enabled. | – | `true` if instant snap is active | – |
| `void update(double dt)` | – | `dt` | – | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |

## `SelectBox`

```text
class SelectBox extends UiNode
```

Interactive dropdown selector widget supporting keyboard and mouse option picking.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SelectBox()` | Creates an empty `SelectBox`. | – | – |
| `SelectBox(List<String> options)` | Creates a `SelectBox` initialized with the given options. | `options`: initial option strings | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SelectBox setOptions(List<String> newOptions)` | Replaces all selectable options and resets selection to index `0` when non-empty. | `newOptions`: ordered list of option strings | `this` | – |
| `List<String> getOptions()` | Returns an unmodifiable view of available options. | – | option strings | – |
| `SelectBox setSelectedOption(String value)` | Selects an option matching `value` if present without firing `onChanged`. | `value`: option text to select | `this` | – |
| `String getSelectedOption()` | Returns the currently selected option text, or `""` if none is selected. | – | selected option text | – |
| `boolean isExpanded()` | Returns whether the dropdown option list is currently expanded. | – | `true` if expanded | – |
| `SelectBox setExpanded(boolean expanded)` | Expands or collapses the dropdown option list. | `expanded`: target expanded state | `this` | – |
| `SelectBox setOnChanged(Consumer<String> onChanged)` | Registers a callback invoked when the selected option changes via interaction. | `onChanged`: change listener (nullable) | `this` | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |
| `boolean dispatchMouseDown(float lx, float ly, int button)` | – | `lx`<br>`ly`<br>`button` | – | – |
| `boolean dispatchMouseUp(float lx, float ly, int button)` | – | `lx`<br>`ly`<br>`button` | – | – |
| `UiNode dispatchMouseMove(float lx, float ly)` | – | `lx`<br>`ly` | – | – |
| `boolean dispatchKeyPressed(int key, int mods)` | – | `key`<br>`mods` | – | – |

## `ShaderMaskUiNode`

```text
final class ShaderMaskUiNode extends UiShaderEffectNode
```

Weiche Schnittmaske für Widgets (`#1949`), z. B. ausgefranste Pergamentkanten: der Rotkanal einer Graustufen- oder Radial-Wipe-Textur, auf die Fläche gestreckt, gibt die Deckkraft des Teilbaums an.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShaderMaskUiNode(int maskTexture)` | Erzeugt die Maske. | `maskTexture`: GL-Textur mit linearem Filter; Zeile 0 ist oben | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setMaskTexture(int texture)` | Wechselt die Maske, etwa je Bild eines Wipes. | `texture`: GL-Textur | – | – |

## `ShortcutCollisionAuditor`

```text
final class ShortcutCollisionAuditor
```

Meldet Tastenkürzel, die auf gleichzeitig aktiven Screen-Ebenen mehrdeutig belegt sind (`#1950`). Geprüft wird mit derselben Regel wie `Screen#triggerKeyBindings`: zusätzliche Modifikatoren werden toleriert, `Ctrl+S` passt also auch auf `Ctrl+Shift+S`. Screens unterhalb eines modalen Screens sind nicht aktiv.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<ShortcutCollisionAuditor.Conflict> audit(ScreenManager manager, List<ShortcutCollisionAuditor.Layer> extra)` | Prüft die eingabefähigen Screens und optional weitere gleichzeitig aktive Ebenen (Studio-Panels). | `manager`: Screen-Stapel<br>`extra`: zusätzliche Ebenen, z. B. eine Studio-Tastenbelegung | Kollisionen, oberste Ebene zuerst | – |
| `static List<ShortcutCollisionAuditor.Conflict> audit(List<ShortcutCollisionAuditor.Layer> layers)` | Prüft gleichzeitig aktive Ebenen paarweise. | `layers`: Ebenen, oberste zuerst | Kollisionen | – |

## `ShortcutCollisionAuditor.Binding`

```text
static final record ShortcutCollisionAuditor.Binding
```

Belegung einer Ebene.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `key` | `int` | GLFW-Taste |
| `mods` | `int` | geforderte Modifikatoren |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Binding(int key, int mods)` | – | `key`<br>`mods` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int key()` | – | – | – | – |
| `int mods()` | – | – | – | – |

## `ShortcutCollisionAuditor.Conflict`

```text
static final record ShortcutCollisionAuditor.Conflict
```

Kollision.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `chord` | `String` | Anschlag, der beide Belegungen auslösen würde, z. B. `Ctrl+S` |
| `firstLayer` | `String` | obere Ebene (gewinnt) |
| `secondLayer` | `String` | verdeckte Ebene |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Conflict(String chord, String firstLayer, String secondLayer)` | – | `chord`<br>`firstLayer`<br>`secondLayer` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String chord()` | – | – | – | – |
| `String firstLayer()` | – | – | – | – |
| `String secondLayer()` | – | – | – | – |

## `ShortcutCollisionAuditor.Layer`

```text
static final record ShortcutCollisionAuditor.Layer
```

Aktive Ebene.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `bindings` | `List<ShortcutCollisionAuditor.Binding>` | Belegungen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Layer(String name, List<ShortcutCollisionAuditor.Binding> bindings)` | – | `name`<br>`bindings` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `List<ShortcutCollisionAuditor.Binding> bindings()` | – | – | – | – |

## `SignLanguagePipWidget`

```text
final class SignLanguagePipWidget extends UiNode
```

Gebärdensprach-Bild-in-Bild (`#1933`): verschieb-, skalier- und spiegelbar, folgt den Dialogzeilen über Zeitmarken je Zeilenkennung. Skip und Sprachwechsel berechnen das Bild direkt aus Zeile und Zeit, ohne Drift.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SignLanguagePipWidget(Rect2f screen)` | Erzeugt das Overlay unten rechts. | `screen`: Bildschirmfläche | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addClip(String code, SignLanguagePipWidget.Clip clip)` | Legt den Clip einer Sprache ab; die erste Sprache wird aktiv. | `code`: Sprache<br>`clip`: Clip | – | – |
| `void showLine(String lineId)` | Neue Dialogzeile (auch beim Text-Skip): springt an deren Startmarke. | `lineId`: Zeilenkennung | – | – |
| `void setLanguage(String code)` | Sprachwechsel: dieselbe Zeile im anderen Clip, an gleicher relativer Stelle. | `code`: Sprache | – | – |
| `int frameIndex()` | Anzuzeigendes Bild. | – | Index oder -1 ohne Zeile; nach Zeilenende bleibt das letzte Bild der Zeile | – |
| `void setFlipped(boolean value)` | Spiegelt horizontal. | `value`: gespiegelt | – | – |
| `void setReducedMotion(boolean reduced)` | Reduzierte Bewegung: kein Nachfedern am Rand. | `reduced`: an oder aus | – | – |
| `void setPipWidth(float value)` | Setzt die Breite (Seitenverhältnis folgt dem Clip). | `value`: Pixel | – | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |
| `void update(double dt)` | – | `dt` | – | – |
| `void dispose()` | Gibt die Textur frei. | – | – | – |

## `SignLanguagePipWidget.Clip`

```text
static final record SignLanguagePipWidget.Clip
```

Frei anspringbarer Clip einer Sprache.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |
| `fps` | `double` | Bildrate |
| `frames` | `List<byte[]>` | RGBA-Bilder |
| `cues` | `Map<String, SignLanguagePipWidget.Cue>` | Zeilenkennung zu Zeitmarke |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Clip(int width, int height, double fps, List<byte[]> frames, Map<String, SignLanguagePipWidget.Cue> cues)` | – | `width`<br>`height`<br>`fps`<br>`frames`<br>`cues` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SignLanguagePipWidget.Clip decode(VideoPlayer.FrameSource source, int maxFrames, Map<String, SignLanguagePipWidget.Cue> cues)` | Dekodiert eine kurze Bildquelle vollständig (wahlfreier Zugriff). | `source`: Quelle, z. B. `VideoPlayer.FfmpegProcessFrameSource`<br>`maxFrames`: Obergrenze<br>`cues`: Zeitmarken | Clip | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `double fps()` | – | – | – | – |
| `List<byte[]> frames()` | – | – | – | – |
| `Map<String, SignLanguagePipWidget.Cue> cues()` | – | – | – | – |

## `SignLanguagePipWidget.Cue`

```text
static final record SignLanguagePipWidget.Cue
```

Zeitmarke einer Dialogzeile im Clip.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `start` | `double` | Sekunden |
| `end` | `double` | Sekunden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Cue(double start, double end)` | – | `start`<br>`end` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double start()` | – | – | – | – |
| `double end()` | – | – | – | – |

## `SimulatedGlWindowBackend`

```text
final class SimulatedGlWindowBackend implements NativeWindowBackend
```

Headless Referenz-Implementierung von `NativeWindowBackend` (`#1223`). Bildet die für Multi-Monitor-Abdocken relevante OpenGL-3.3-Core-Semantik nach: Texturen und Puffer leben in der Share-Group (für alle geteilten Kontexte sichtbar), VAOs nur im erzeugenden Kontext; ein in einem fremden Kontext erzeugtes VAO, nicht erzeugte Namen oder Aufrufe ohne aktuellen Kontext liefern `GL_INVALID_OPERATION`, ungültige Größen `GL_INVALID_VALUE`. Die Framebuffer-Größe ergibt sich aus dem DPI-Faktor des Monitors, auf dem der Fenstermittelpunkt liegt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SimulatedGlWindowBackend(List<NativeWindowBackend.MonitorDescriptor> monitors)` | Erzeugt einen simulierten Desktop. | `monitors`: Monitore (mindestens einer) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<NativeWindowBackend.MonitorDescriptor> monitors()` | – | – | – | – |
| `long createWindow(String title, int x, int y, int width, int height, long shareWith)` | – | `title`<br>`x`<br>`y`<br>`width`<br>`height`<br>`shareWith` | – | – |
| `void destroyWindow(long window)` | – | `window` | – | – |
| `void setWindowPosition(long window, int x, int y)` | – | `window`<br>`x`<br>`y` | – | – |
| `int[] framebufferSize(long window)` | – | `window` | – | – |
| `void makeContextCurrent(long window)` | – | `window` | – | – |
| `void swapBuffers(long window)` | – | `window` | – | – |
| `int createTexture(int width, int height)` | – | `width`<br>`height` | – | – |
| `int createBuffer(float[] data)` | – | `data` | – | – |
| `int createVertexArray(int buffer)` | – | `buffer` | – | – |
| `void viewport(int x, int y, int width, int height)` | – | `x`<br>`y`<br>`width`<br>`height` | – | – |
| `void drawTextured(int vertexArray, int texture, int vertexCount)` | – | `vertexArray`<br>`texture`<br>`vertexCount` | – | – |
| `int getError()` | – | – | – | – |
| `int drawCalls(long window)` | Liefert die Zahl erfolgreicher Zeichenaufrufe im Kontext eines Fensters (Testhilfe). | `window`: Handle | Zeichenaufrufe | – |
| `int swapCount(long window)` | Liefert die Zahl präsentierter Frames eines Fensters (Testhilfe). | `window`: Handle | Swaps | – |
| `int[] viewportOf(long window)` | Liefert den zuletzt gesetzten Viewport eines Fensters (Testhilfe). | `window`: Handle | `{x, y, breite, höhe}` | – |
| `List<Long> openWindows()` | Liefert die Handles aller offenen Fenster. | – | Handles | – |
| `boolean closeRequested(long window)` | – | `window` | – | – |
| `void requestClose(long window)` | Simuliert den Schließen-Knopf des Betriebssystems. | `window`: Handle | – | – |
| `void setMonitorListener(Runnable listener)` | – | `listener` | – | – |
| `void setWindowSize(long window, int width, int height)` | – | `window`<br>`width`<br>`height` | – | – |
| `void disconnectMonitor(int index)` | Simuliert das Abstecken eines Monitors. | `index`: `MonitorDescriptor#index()` des Monitors | – | – |

## `SkeletonShimmerNode`

```text
class SkeletonShimmerNode extends UiNode
```

Lade-Platzhalter mit Lichtverlauf (`#1895`). Die reservierte Höhe `Zeilen * Zeilenhöhe` bleibt nach dem Laden exakt gleich, so dass nachfolgende Elemente nicht springen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SkeletonShimmerNode(int rows, float rowHeight)` | Erzeugt den Platzhalter. | `rows`: reservierte Zeilen<br>`rowHeight`: Zeilenhöhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void load(List<? extends UiNode> content)` | Ersetzt die Platzhalter durch Inhalt. | `content`: höchstens so viele Zeilen wie reserviert | – | – |
| `boolean isLoaded()` | Ob Inhalt geladen ist. | – | Zustand | – |
| `void setReduceMotion(boolean reduce)` | Bewegung reduzieren: statischer Platzhalter. | `reduce`: Schalter | – | – |
| `float shimmerPhase()` | Lage des Lichtstreifens. | – | 0..1, bei reduzierter Bewegung 0 | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |
| `void update(double dt)` | – | `dt` | – | – |

## `SkillTreeCanvasWidget`

```text
final class SkillTreeCanvasWidget extends UiNode
```

Knoten- und Skill-Tree-Canvas (`#1915`): unendliches Pan/Zoom, Bezierkanten, leuchtender Voraussetzungspfad zum gewählten Knoten, Suchsprung und Mini-Übersichtskarte. Nur sichtbare Elemente werden gezeichnet, alle Flächen in einem Draw-Call.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SkillTreeCanvasWidget()` | Erzeugt ein leeres Canvas. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addNode(SkillTreeCanvasWidget.Node node)` | Fügt einen Knoten ein oder ersetzt ihn. | `node`: Knoten | – | – |
| `void addEdge(String from, String to)` | Fügt eine Kante ein. | `from`: Voraussetzung<br>`to`: Folgeknoten | – | – |
| `void select(String id)` | Wählt einen Knoten und bestimmt alle Kanten seiner Voraussetzungskette. | `id`: Knoten oder `null` | – | – |
| `Set<SkillTreeCanvasWidget.Edge> prerequisitePath()` | Kanten des leuchtenden Pfads. | – | Kanten | – |
| `Optional<SkillTreeCanvasWidget.Node> search(String query)` | Suchsprung auf den ersten Knoten, dessen Kennung oder Beschriftung den Text enthält. | `query`: Suchtext | gefundener Knoten | – |
| `void setReducedMotion(boolean reduced)` | Reduzierte Bewegung: Sprünge ohne Feder, kein Pulsieren. | `reduced`: an oder aus | – | – |
| `void setView(float centerX, float centerY, float scale)` | Setzt den Ausschnitt. | `centerX`: Welt-X in der Mitte<br>`centerY`: Welt-Y in der Mitte<br>`scale`: Zoom | – | – |
| `float zoom()` | Zoom. | – | Pixel je Welteinheit | – |
| `float centerX()` | Welt-X in der Bildmitte. | – | X | – |
| `float centerY()` | Welt-Y in der Bildmitte. | – | Y | – |
| `int drawnNodes()` | Zuletzt gezeichnete Knoten. | – | Anzahl | – |
| `int drawnEdges()` | Zuletzt gezeichnete Kanten. | – | Anzahl | – |
| `Rect2f minimapBounds()` | Fläche der Übersichtskarte. | – | unten rechts | – |
| `void update(double dt)` | – | `dt` | – | – |
| `void dispose()` | Gibt GL-Ressourcen frei. | – | – | – |

## `SkillTreeCanvasWidget.Edge`

```text
static final record SkillTreeCanvasWidget.Edge
```

Kante von der Voraussetzung zum Folgeknoten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `from` | `String` | Voraussetzung |
| `to` | `String` | Folgeknoten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Edge(String from, String to)` | – | `from`<br>`to` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String from()` | – | – | – | – |
| `String to()` | – | – | – | – |

## `SkillTreeCanvasWidget.Node`

```text
static final record SkillTreeCanvasWidget.Node
```

Knoten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Kennung |
| `label` | `String` | Beschriftung |
| `x` | `float` | Welt-X (Mitte) |
| `y` | `float` | Welt-Y (Mitte) |
| `unlocked` | `boolean` | freigeschaltet |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Node(String id, String label, float x, float y, boolean unlocked)` | – | `id`<br>`label`<br>`x`<br>`y`<br>`unlocked` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String label()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `boolean unlocked()` | – | – | – | – |
