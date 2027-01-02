# `de.swfdtf.ui`: SaveLoadScreen bis StudioPerspectiveManager.Perspective

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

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

## `ScanHighlightStyle`

```text
final class ScanHighlightStyle
```

Aussehen und Ansage des Scan-Rahmens (`#2505`). `highContrast()` schaltet auf 6 px in `#FFD600` und sagt das markierte Element an.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScanHighlightStyle(Consumer<String> speech)` | Erzeugt die Instanz. | `speech`: Sprachausgabe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void highContrast(String label)` | Schaltet den Hochkontrast ein. | `label`: Beschriftung des markierten Elements | – | – |
| `void highContrast()` | Schaltet den Hochkontrast ein, ohne Ansage eines Elements. | – | – | – |
| `void focus(String label)` | Meldet das neu markierte Element. | `label`: Beschriftung | – | – |
| `void setBlinkHertz(double hertz)` | Legt die Blinkfrequenz fest. | `hertz`: `0` = kein Blinken, höchstens 3 gegen Anfälle | – | – |
| `double blinkHertz()` | Liefert die Blinkfrequenz. | – | Hertz | – |
| `float borderWidth()` | Liefert die Rahmenbreite. | – | Pixel | – |
| `String color()` | Liefert die Rahmenfarbe. | – | Hex-Farbe | – |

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

## `SkipNavigationLink`

```text
final class SkipNavigationLink extends UiNode
```

Verstecktes Sprungziel wie „Direkt zum Dialog“ (`#1903`): steht in der Tab-Reihenfolge vor allen anderen Elementen, wird nur mit Tastaturfokus gezeichnet und setzt den Fokus bei Enter/Leertaste auf sein Ziel.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SkipNavigationLink(String label, UiNode target, ScreenManager screens)` | Erzeugt den Link. | `label`: Beschriftung<br>`target`: Sprungziel; ist es nicht fokussierbar, gilt sein erstes fokussierbares Kind<br>`screens`: Fokusverwaltung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String label()` | Beschriftung. | – | Text | – |
| `void activate()` | Springt zum Ziel. | – | – | – |

## `Slider`

```text
class Slider extends UiNode
```

Interactive horizontal slider supporting click-jump, continuous mouse dragging, step snapping, and keyboard Left/Right arrow adjustments.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_WIDTH` | `float` | `300.0` | Default preferred width in logical pixels. |
| `DEFAULT_HEIGHT` | `float` | `28.0` | Default preferred height in logical pixels. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Slider(float value, float min, float max, Consumer<Float> onChanged)` | Creates a horizontal `Slider`. | `value`: initial value<br>`min`: minimum range bound<br>`max`: maximum range bound (`>= min`)<br>`onChanged`: callback invoked whenever user interaction changes the value (nullable) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Slider setValue(float value)` | Sets the slider value programmatically (clamped and snapped to `getStep()` if positive) without invoking `onChanged`. | `value`: new value | `this` | – |
| `float getValue()` | Returns current slider value. | – | current slider value | – |
| `float getMin()` | Returns minimum bound. | – | minimum bound | – |
| `float getMax()` | Returns maximum bound. | – | maximum bound | – |
| `Slider setStep(float step)` | Configures discrete step snapping (`<= 0` disables snapping for continuous control). | `step`: step size in value units | `this` | – |
| `float getStep()` | Returns configured step size (`0` when continuous). | – | configured step size (`0` when continuous) | – |
| `boolean isDragging()` | Returns `true` while actively dragged by the pointer. | – | `true` while actively dragged by the pointer | – |
| `Slider setOnChanged(Consumer<Float> onChanged)` | Updates the change callback. | `onChanged`: change listener (nullable) | `this` | – |
| `float getNormalizedValue()` | Returns normalized slider position in `[0, 1]`. | – | normalized slider position in `[0, 1]` | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |

## `SmartCodeTextArea`

```text
class SmartCodeTextArea extends RichCodeTextArea
```

Code-Editor auf Basis von `RichCodeTextArea` mit Multi-Cursor (`#1254`), Sticky-Scroll (`#1255`), Inlay-Hints (`#1257`), Hover-Vorschau (`#1258`), Regenbogen-Klammern (`#1259`), Code-Lens (`#1260`) und Snippets (`#1261`). Wortumbruch ist aus, damit Spalten und Zusatzzeilen eindeutig bleiben. Tasten zusätzlich zur Basisklasse: `Ctrl+D` nächstes Vorkommen, `Ctrl+C/X/V`, `Esc` ein Caret, `Tab` Snippet; Maus: `Alt`-Klick weiteres Caret, `Alt`-Ziehen Blockauswahl.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SmartCodeTextArea()` | Erzeugt den Editor. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setClipboard(Supplier<String> reader, Consumer<String> writer)` | Verbindet die System-Zwischenablage. | `reader`: liest den Text<br>`writer`: schreibt den Text | – | – |
| `StickyScrollHeader stickyHeader()` | Liefert den Sticky-Scroll-Kopf. | – | Kopf | – |
| `MultiCursorModel cursorModel()` | Liefert die Carets. | – | Multi-Cursor-Modell | – |
| `SnippetSession snippetSession()` | Liefert die laufende Snippet-Sitzung. | – | Sitzung oder `null` | – |
| `int caretLine()` | Liefert die logische Zeile des Cursors. | – | Zeile ab `0` | – |
| `void revealLine(int line)` | Setzt den Cursor an den Beginn einer Zeile und zentriert sie. | `line`: logische Zeile ab `0` | – | – |
| `void setInlayHints(Function<String, List<EditorInlayHints.Hint>> source)` | Setzt die Quelle der Inlay-Hints. | `source`: Text zu Hinweisen | – | – |
| `void setInlayHintsEnabled(boolean enabled)` | Schaltet die Inlay-Hints. | `enabled`: `true` zum Anzeigen | – | – |
| `void setCodeLenses(Function<String, List<EditorCodeLens.Lens>> source, Consumer<String> startAtLabel)` | Setzt Code-Lenses und deren Testaktion. | `source`: Text zu Metazeilen<br>`startAtLabel`: erhält beim Klick auf „Ab hier testen“ den Labelnamen | – | – |
| `List<EditorInlayHints.Hint> inlayHints()` | Liefert die angezeigten Inlay-Hints. | – | Hinweise | – |
| `List<EditorCodeLens.Lens> codeLenses()` | Liefert die angezeigten Metazeilen. | – | Metazeilen | – |
| `Rect2f caretRect(int offset)` | – | `offset` | – | – |
| `int offsetAtPoint(float lx, float ly)` | – | `lx`<br>`ly` | – | – |
| `Rect2f testActionBounds(String label)` | Liefert das Rechteck der Aktion „Ab hier testen“ über einem Label. | `label`: Labelname | Rechteck oder `null`, wenn nicht vorhanden | – |
| `void setHoverPreview(HoverPreviewPopover popover)` | Verbindet die Hover-Vorschau. | `popover`: Popover | – | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |

## `SmartFocusMarqueeLabel`

```text
class SmartFocusMarqueeLabel extends UiNode
```

Überlange Titel mit Ellipsis; nur bei Fokus oder Hover langsames Hin-und-Her-Scrollen (`#1945`). Bei reduzierter Bewegung entfällt das Scrollen, stattdessen zeigt der `ScreenManager` den vollen Titel als Tooltip (bei Hover und Tastaturfokus).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SmartFocusMarqueeLabel(String text, float fontSize, BooleanSupplier reduceMotion)` | Erzeugt das Label. | `text`: Titel<br>`fontSize`: Schriftgröße<br>`reduceMotion`: live gelesen, z. B. `preferences::isReduceMotion` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isTruncated()` | Liefert, ob der Titel nicht passt. | – | `true` bei Überlänge | – |
| `String displayText()` | Liefert den aktuell gezeichneten Text. | – | voller Text beim Scrollen, sonst ggf. mit `…` gekürzt | – |
| `float scrollOffset()` | Liefert den Scroll-Versatz. | – | Pixel nach links | – |
| `void update(double dt)` | – | `dt` | – | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |

## `SnapCarouselWidget`

```text
final class SnapCarouselWidget extends UiNode
```

Virtualisiertes Karussell mit Einrasten (`#1863`). Beim Ziehen folgt die Spur dem Zeiger 1:1; beim Loslassen rastet sie mit einer Feder (Dämpfung 0,8, Reaktionszeit 0,4 s) und übergebener Geschwindigkeit zentriert ein. Ein schneller Wisch führt genau zur nächsten Karte. Nur Karten nahe der Mitte existieren als Kinder. Mit `setReducedMotion(boolean)` springt es ohne Überschwingen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SWIPE_VELOCITY` | `float` | `400.0` | Ab dieser Geschwindigkeit (Pixel/s) gilt das Loslassen als Wisch. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SnapCarouselWidget(int count, float cardWidth, float spacing, IntFunction<UiNode> factory)` | Erzeugt das Karussell. | `count`: Kartenzahl<br>`cardWidth`: Kartenbreite in Pixeln<br>`spacing`: Abstand<br>`factory`: erzeugt die Karte zu einem Index | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SnapCarouselWidget setLoop(boolean value)` | Schaltet die Endlosschleife. | `value`: `true` für Schleife | `this` | – |
| `SnapCarouselWidget setReducedMotion(boolean value)` | Schaltet reduzierte Bewegung. | `value`: `true` für Sprung statt Feder | `this` | – |
| `double position()` | Spurposition in Pixeln; `i * (cardWidth + spacing)` zentriert Karte `i`. | – | Position | – |
| `int currentPage()` | Zielkarte (bzw. aktuelle Karte), modulo Kartenzahl. | – | Index | – |
| `boolean isSettled()` | Liefert, ob die Spur ruht. | – | `true` ohne Bewegung | – |
| `int liveCards()` | Anzahl der existierenden Karten-Widgets. | – | Anzahl | – |
| `UiNode card(int index)` | Karte zum Index, falls sie gerade existiert. | `index`: Index | Widget oder `null` | – |
| `void showPage(int index)` | Rastet auf eine Karte ein. | `index`: Kartenindex (bei Schleife auch außerhalb von `0..count-1`) | – | – |
| `void beginDrag(float x, double timeSeconds)` | Beginnt das Ziehen; eine laufende Bewegung wird an der sichtbaren Stelle gegriffen. | `x`: Zeiger-X<br>`timeSeconds`: Zeitpunkt | – | – |
| `void dragTo(float x, double timeSeconds)` | Zieht die Spur. | `x`: Zeiger-X<br>`timeSeconds`: Zeitpunkt | – | – |
| `void endDrag(double timeSeconds)` | Lässt los und rastet ein. | `timeSeconds`: Zeitpunkt | – | – |
| `void update(double dt)` | – | `dt` | – | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |
| `void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, double elapsedSeconds)` | – | `pipeline`<br>`fontManager`<br>`textureManager`<br>`elapsedSeconds` | – | – |

## `SnippetSession`

```text
final class SnippetSession
```

Snippet mit Tab-Stopps und gespiegelten Platzhaltern (`#1261`). Vorlagen verwenden `$1`, `${1:Vorgabe}` und `$0` (Endposition). Alle Vorkommen derselben Nummer sind verknüpft: eine Änderung an einem wirkt synchron auf alle.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TEMPLATES` | `Map<String, String>` | – | Eingebaute Kürzel. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SnippetSession expand(String document, int from, int to, String template)` | Fügt ein Snippet ein; die Einrückung der Einfügezeile wird übernommen. | `document`: Text<br>`from`: Beginn des zu ersetzenden Kürzels<br>`to`: Ende des Kürzels<br>`template`: Vorlage | Sitzung; `text()` enthält das neue Dokument | – |
| `String text()` | Liefert das Dokument mit dem eingefügten Snippet. | – | Text | – |
| `int activeStop()` | Liefert die Nummer des aktiven Tab-Stopps. | – | Nummer (`0` = Endposition), `-1` ohne Stopps | – |
| `Optional<int[]> selection()` | Liefert den Bereich des aktiven Stopps (erstes Vorkommen). | – | `{start, ende}` oder leer | – |
| `List<int[]> ranges(int number)` | Liefert alle Bereiche einer Nummer. | `number`: Tab-Stopp | je `{start, ende}` | – |
| `boolean next()` | Springt zum nächsten Stopp. | – | `false`, wenn die Sitzung damit beendet ist (Endposition erreicht oder keine weiteren) | – |
| `Optional<Integer> edit(int from, int to, String value)` | Ersetzt einen Bereich innerhalb eines aktiven Platzhalters und spiegelt den neuen Wert. | `from`: Beginn<br>`to`: Ende<br>`value`: Einfügung | neue Cursorposition oder leer, wenn der Bereich außerhalb des aktiven Stopps liegt | – |

## `SparklineAndRadarChartWidget`

```text
final class SparklineAndRadarChartWidget extends UiNode
```

Linien-/Flächenverlauf mit LTTB-Downsampling und N-Achsen-Spinnennetz-Diagramm (`#1927`), gezeichnet in einem Draw-Call.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SparklineAndRadarChartWidget()` | Erzeugt ein leeres Diagramm. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setSeries(float[] values)` | Zeigt einen Verlauf. | `values`: Messwerte in zeitlicher Folge | – | – |
| `void setRadar(List<String> labels, float[] values)` | Zeigt ein Spinnennetz. | `labels`: Achsennamen (mindestens drei)<br>`values`: Werte je Achse in `[0, 1]` | – | – |
| `void setMaxPoints(int points)` | Begrenzt die gezeichneten Punkte. | `points`: mindestens 3 | – | – |
| `static int[] lttb(float[] values, int threshold)` | Largest-Triangle-Three-Buckets: wählt `threshold` Indizes und behält Anfang, Ende und Spitzen. | `values`: Messwerte (x ist der Index)<br>`threshold`: Zielanzahl (`>= 3`) | aufsteigende Indizes | – |
| `int lastVertexCount()` | Zuletzt gezeichnete Vertexzahl. | – | Anzahl | – |
| `void dispose()` | Gibt GL-Ressourcen frei. | – | – | – |

## `SparklineAndRadarChartWidget.Mode`

```text
static final enum SparklineAndRadarChartWidget.Mode
```

Darstellung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SPARKLINE` | Linie mit Fläche. |
| `RADAR` | Spinnennetz. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SparklineAndRadarChartWidget.Mode[] values()` | – | – | – | – |
| `static SparklineAndRadarChartWidget.Mode valueOf(String name)` | – | `name` | – | – |

## `SpatialFocusNavigator`

```text
final class SpatialFocusNavigator
```

Zweidimensionaler Fokus-Router für D-Pad und Pfeiltasten (`#1833`). Je Richtung gewinnt der Kandidat mit der kleinsten Kosten aus Abstand entlang der Richtung, Querversatz und Überlappungs-Bonus; Kandidaten im 45°-Strahlkegel oder mit Querüberlappung haben Vorrang, sonst zählt die Halbebene. Ohne Kandidat springt der Fokus auf die Gegenseite. Wäre dadurch ein Widget nicht erreichbar, folgen Links/Rechts stattdessen der Lesereihenfolge, sodass immer alle aktiven Widgets erreichbar sind.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SpatialFocusNavigator of(List<UiNode> focusables)` | Baut den Fokusgraphen über die gegebenen, bereits gelayouteten Widgets. | `focusables`: aktive Widgets | Router | – |
| `static List<UiNode> activeWidgets(UiNode root)` | Sammelt alle sichtbaren, aktivierten und fokussierbaren Knoten eines Teilbaums. | `root`: Wurzel | Widgets in Baumreihenfolge | – |
| `UiNode next(UiNode current, SpatialFocusNavigator.Direction direction)` | Nächstes Widget. | `current`: fokussiertes Widget oder `null`<br>`direction`: Richtung | Ziel; ohne bekannten Ausgangspunkt das erste Widget, bei leerer Liste `null` | – |
| `boolean usesReadingOrderFallback()` | Ob Links/Rechts auf die Lesereihenfolge zurückgefallen sind. | – | `true`, wenn die rein räumlichen Kanten nicht alles erreicht hätten | – |
| `boolean singleDirectionReachesAll(UiNode start, SpatialFocusNavigator.Direction direction)` | Ob wiederholtes Drücken einer einzigen Richtung jedes Widget erreicht (Sprach-/Ein-Tasten-Bedienung). | `start`: Ausgangswidget<br>`direction`: Richtung | `true`, wenn alle Widgets erreicht werden | – |

## `SpatialFocusNavigator.Direction`

```text
static final enum SpatialFocusNavigator.Direction
```

Navigationsrichtung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UP` | Nach oben. |
| `DOWN` | Nach unten. |
| `LEFT` | Nach links. |
| `RIGHT` | Nach rechts. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SpatialFocusNavigator.Direction[] values()` | – | – | – | – |
| `static SpatialFocusNavigator.Direction valueOf(String name)` | – | `name` | – | – |

## `SpatialUiAudioCueEngine`

```text
final class SpatialUiAudioCueEngine
```

Räumliche UI-Klänge (`#1938`): Panning aus der X-Position, Tonhöhe aus der Y-Position eines Widgets.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_PAN` | `float` | `0.65` | Größtes Panning; Widgets im äußeren Zehntel des Bildschirms erreichen es. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpatialUiAudioCueEngine(UiAudioThemeSheet theme, SpatialUiAudioCueEngine.CueSink sink, float width, float height)` | Erzeugt die Engine. | `theme`: Rollen-Zuordnung<br>`sink`: Audioausgabe<br>`width`: logische Bildschirmbreite<br>`height`: logische Bildschirmhöhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float panFor(float x)` | Panning für eine horizontale Position. | `x`: logische X-Koordinate | Panning in `[-0.65, 0.65]` | – |
| `float pitchFor(float y)` | Tonhöhen-Abstufung für eine vertikale Position (oben höher). | `y`: logische Y-Koordinate | Faktor in `[0.9, 1.1]` | – |
| `void cue(UiNode node, SpatialUiAudioCueEngine.Kind kind)` | Spielt den Klang eines Widgets. | `node`: Widget<br>`kind`: Bedienart | – | – |

## `SpatialUiAudioCueEngine.CueSink`

```text
static interface SpatialUiAudioCueEngine.CueSink
```

Ausgabe, in der Laufzeit `AudioEngine::playUiCue`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void play(String cue, float volume, float pan, float pitch, float duckGain, double duckSeconds)` | Spielt einen Klang. | `cue`: Klangschlüssel<br>`volume`: Lautstärke<br>`pan`: Panning<br>`pitch`: Tonhöhenfaktor<br>`duckGain`: Absenkfaktor<br>`duckSeconds`: Absenkdauer | – | – |

## `SpatialUiAudioCueEngine.Kind`

```text
static final enum SpatialUiAudioCueEngine.Kind
```

Art der Bedienung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HOVER` | Zeiger oder Fokus erreicht ein Widget. |
| `CLICK` | Aktivierung. |
| `SCROLL` | Scrollrad. |
| `TICK` | Reglerschritt. |
| `OPEN` | Modaler Screen öffnet sich. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SpatialUiAudioCueEngine.Kind[] values()` | – | – | – | – |
| `static SpatialUiAudioCueEngine.Kind valueOf(String name)` | – | `name` | – | – |

## `SpeakerCaptionStyler`

```text
final class SpeakerCaptionStyler
```

Sprecher-farbcodierte Barrierefreiheits-Captions (`#1849`): ordnet Sprechern eindeutige, WCAG-geprüfte Badge-Farben, optionale Namenspräfixe und Richtungspfeile (`<Links`, `Rechts>`) zu. Die Badge-Farbe ist die Schriftfarbe des Sprecherkürzels auf der gewählten `CaptionBox`. Sie wird für jede Box so erzeugt, dass `MIN_CONTRAST` (`7:1`, WCAG AAA) nach der Rundung auf `#RRGGBB` erreicht ist. Eine `CaptionBox` ist nur wählbar, wenn dieser Kontrast überhaupt erreichbar ist: bei Boxen mit Leuchtdichte zwischen `0.093` und `0.30` gibt es weder hell noch dunkel eine Farbe mit `7:1`; `register(CaptionBox)` lehnt sie ab. Boxen sind deckend (`#RRGGBB`), da ein transparenter Hintergrund keinen Kontrast garantieren kann.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_CONTRAST` | `double` | `7.0` | Geforderter Mindestkontrast (WCAG 2.1 AAA, normaler Text). |
| `DEFAULT_BOXES` | `List<SpeakerCaptionStyler.CaptionBox>` | – | Vorgegebene wählbare Boxen (alle erfüllen `MIN_CONTRAST` mit Farbe, Text und Pfeil). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpeakerCaptionStyler()` | Erzeugt einen Styler mit `DEFAULT_BOXES` und der Box `Dark Slate`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isSelectable(SpeakerCaptionStyler.CaptionBox box)` | Prüft, ob für die Box Farben mit `MIN_CONTRAST` existieren. | `box`: Box | `true`, wenn sie wählbar ist | – |
| `void register(SpeakerCaptionStyler.CaptionBox box)` | Nimmt eine zusätzliche Box in die Auswahl auf. | `box`: Box | – | `IllegalArgumentException`: wenn `7:1` nicht erreichbar ist |
| `List<SpeakerCaptionStyler.CaptionBox> selectableBoxes()` | Liefert alle wählbaren Boxen. | – | unveränderliche Liste | – |
| `void selectBox(SpeakerCaptionStyler.CaptionBox box)` | Wählt die aktive Box. | `box`: Box (muss registriert sein) | – | – |
| `SpeakerCaptionStyler.CaptionBox selectedBox()` | Liefert die aktive Box. | – | Box | – |
| `void setNamePrefix(boolean enabled)` | Schaltet den Namenspräfix ein oder aus. | `enabled`: `true` für `Name:` | – | – |
| `void setDirectionArrows(boolean enabled)` | Schaltet die Richtungspfeile ein oder aus. | `enabled`: `true` für `<` und `>` | – | – |
| `String badgeColor(String speaker)` | Liefert die Badge-Farbe eines Sprechers auf der aktiven Box. Sprecher erhalten in Reihenfolge ihres ersten Auftretens verschiedene Farbtöne (Goldener Winkel). | `speaker`: Sprecher-ID | `#RRGGBB` mit Kontrast `>= 7:1` zur aktiven Box | – |
| `String badgeColor(String speaker, SpeakerCaptionStyler.CaptionBox box)` | Liefert die Badge-Farbe eines Sprechers auf einer beliebigen wählbaren Box. | `speaker`: Sprecher-ID<br>`box`: Box (nach `isSelectable(CaptionBox)`) | `#RRGGBB` mit Kontrast `>= 7:1` zur Box | – |
| `static String textColor(SpeakerCaptionStyler.CaptionBox box)` | Liefert die Textfarbe der Zeile auf der Box (Schwarz oder Weiß, je nach größerem Kontrast). | `box`: Box | `#000000` oder `#ffffff` | – |
| `SpeakerCaptionStyler.StyledCaption style(String speaker, String text, SpeakerCaptionStyler.Direction direction)` | Stylt eine Caption-Zeile. | `speaker`: Sprecher-ID (leer: keine Sprecheranzeige)<br>`text`: gesprochener Text<br>`direction`: Richtung | gestylte Zeile | – |
| `List<String> verifyAll(List<String> speakers)` | Automatische Farbprüfung: erzeugt für alle gegebenen Sprecher auf jeder wählbaren Box die Badge-Farbe und liefert alle Verletzungen von `MIN_CONTRAST` oder der Eindeutigkeit. | `speakers`: Sprecher-IDs | Fehlermeldungen; leer, wenn alles in Ordnung ist | – |

## `SpeakerCaptionStyler.CaptionBox`

```text
static final record SpeakerCaptionStyler.CaptionBox
```

Wählbare, deckende Caption-Box.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Anzeigename |
| `backgroundHex` | `String` | Hintergrund als `#RRGGBB` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CaptionBox(String name, String backgroundHex)` | Prüft Name und Farbformat. | `name`<br>`backgroundHex` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String backgroundHex()` | – | – | – | – |

## `SpeakerCaptionStyler.Direction`

```text
static final enum SpeakerCaptionStyler.Direction
```

Anzeige der Sprecherrichtung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT` | Sprecher links im Bild: `<Name`. |
| `RIGHT` | Sprecher rechts im Bild: `Name>`. |
| `NONE` | Mittig oder unbekannt: kein Pfeil. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SpeakerCaptionStyler.Direction[] values()` | – | – | – | – |
| `static SpeakerCaptionStyler.Direction valueOf(String name)` | – | `name` | – | – |
| `static SpeakerCaptionStyler.Direction fromScreenX(float speakerX, float screenWidth)` | Leitet die Richtung aus der horizontalen Position des Sprechers ab. | `speakerX`: Mitte des Sprechers in Bildkoordinaten<br>`screenWidth`: Bildbreite | `LEFT` im linken, `RIGHT` im rechten Drittel, sonst `NONE` | – |

## `SpeakerCaptionStyler.StyledCaption`

```text
static final record SpeakerCaptionStyler.StyledCaption
```

Fertig gestylte Caption-Zeile.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `label` | `String` | Präfix aus Namen und Pfeil (leer ohne Präfix) |
| `body` | `String` | gesprochener Text |
| `badgeHex` | `String` | Farbe des Sprecher-Badges |
| `textHex` | `String` | Farbe des Zeilentextes |
| `boxHex` | `String` | Farbe der Caption-Box |
| `direction` | `SpeakerCaptionStyler.Direction` | Richtung |
| `badgeContrast` | `double` | Kontrast Badge zu Box |
| `textContrast` | `double` | Kontrast Text zu Box |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StyledCaption(String label, String body, String badgeHex, String textHex, String boxHex, SpeakerCaptionStyler.Direction direction, double badgeContrast, double textContrast)` | – | `label`<br>`body`<br>`badgeHex`<br>`textHex`<br>`boxHex`<br>`direction`<br>`badgeContrast`<br>`textContrast` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String text()` | Liefert den Anzeigetext inklusive Präfix und Pfeil. | – | Text ohne Auszeichnung | – |
| `String richText()` | Liefert den Text mit eingefärbtem Sprecher-Badge (`{color=…}`-Tag des Rich-Text-Parsers). | – | Text mit Auszeichnung | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String label()` | – | – | – | – |
| `String body()` | – | – | – | – |
| `String badgeHex()` | – | – | – | – |
| `String textHex()` | – | – | – | – |
| `String boxHex()` | – | – | – | – |
| `SpeakerCaptionStyler.Direction direction()` | – | – | – | – |
| `double badgeContrast()` | – | – | – | – |
| `double textContrast()` | – | – | – | – |

## `SpeechPreviewPanel`

```text
class SpeechPreviewPanel extends UiNode
```

Split-Screen-Spalte, die die Vorlesetexte des `FocusSpeechNarrator` mitlaufen lässt (`#1366`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpeechPreviewPanel(FocusSpeechNarrator narrator)` | Erzeugt die Spalte. | `narrator`: Quelle | – |

## `SplashScreen`

```text
class SplashScreen extends Screen
```

Cold-start boot splash and loading overlay (`#0382`) displaying the KAGAYAKI brand, `EngineVersion` banner, load progress bar, and click/key skip in quick-test/demo mode.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"splash_screen"` | Canonical screen registry name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SplashScreen()` | Creates a splash screen (`Z = 550`) showing engine version metadata and progress. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setProgress(float value, String message)` | Updates normalized load progress `[0, 1]` and status caption. | `value`: progress fraction<br>`message`: optional status message (null keeps existing) | – | – |
| `float getProgress()` | Returns current splash loading progress in `[0, 1]`. | – | progress fraction | – |
| `SplashScreen setSkippable(boolean skippable)` | Enables or disables skipping via click/Space/Enter (e.g., demo/quick-test mode). | `skippable`: `true` to allow skipping before progress reaches `1.0` | `this` | – |
| `boolean isSkippable()` | Returns whether skipping is permitted. | – | `true` if skippable | – |
| `SplashScreen setOnComplete(Runnable onComplete)` | Sets callback invoked once when splash loading finishes or is skipped. | `onComplete`: completion callback (nullable) | `this` | – |
| `boolean trySkip()` | Skips the splash screen if `isSkippable()` is `true`. | – | `true` if skipped now | – |
| `boolean isDismissed()` | Returns whether this splash screen has completed and dismissed. | – | `true` when dismissed | – |
| `String getVersionBannerText()` | Returns displayed version banner text. | – | formatted engine version string | – |

## `SplitEditorDocument`

```text
final class SplitEditorDocument
```

Ein geöffnetes Dokument, das sich beliebig viele Editor-Ansichten teilen (`#1228`). Alle Ansichten lesen denselben `PieceTableEditor`; eine Änderung ist damit ohne Kopie oder Nachrichten sofort sichtbar. Beobachter werden synchron innerhalb des Änderungsaufrufs informiert, um Cursor und Scroll-Anker nachzuführen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SplitEditorDocument(String path, String text)` | Öffnet ein Dokument. | `path`: Dateipfad (Identität und Reitertitel)<br>`text`: Anfangsinhalt | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String path()` | Liefert den Dateipfad. | – | Pfad | – |
| `PieceTable table()` | Liefert den aktuellen Textstand. | – | Piece-Table | – |
| `void replace(int offset, int length, String text)` | Ersetzt einen Bereich. | `offset`: Start<br>`length`: entfernte Zeichen<br>`text`: eingefügter Text | – | – |
| `boolean undo()` | Macht den letzten Schritt rückgängig. | – | `true`, falls etwas geändert wurde | – |
| `boolean redo()` | Stellt den zuletzt zurückgenommenen Schritt wieder her. | – | `true`, falls etwas geändert wurde | – |
| `void markSaved()` | Merkt den aktuellen Stand als gespeichert. | – | – | – |
| `boolean isDirty()` | Prüft, ob ungespeicherte Änderungen vorliegen. | – | `true`, falls geändert | – |

## `SplitEditorManager`

```text
final class SplitEditorManager extends UiNode
```

Split-Editor mit verschachtelten Editor-Gruppen und Tab-Leisten (`#1228`, `#1229`). Die Gruppen sind die `TabWellNode`s eines `DockLayoutEngine`-Baums, ein Reiter ist ein Panel darin. Jeder Reiter besitzt seine `SplitEditorPane`; beim Verschieben zwischen Gruppen wandert dieses Objekt mit, Cursor und Scroll-Position bleiben daher unverändert. Maus: Linksklick aktiviert, Ziehen sortiert um oder verschiebt in eine andere Gruppe, Mittelklick schließt (außer bei angehefteten Reitern), die Schaltfläche am rechten Rand öffnet die Liste der Reiter, die nicht in die Leiste passen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TAB_HEIGHT` | `float` | `26.0` | Höhe der Tab-Leiste. |
| `TAB_WIDTH` | `float` | `140.0` | Breite eines Reiters. |
| `OVERFLOW_WIDTH` | `float` | `24.0` | Breite der Überlauf-Schaltfläche. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SplitEditorManager()` | Erzeugt einen leeren Editor mit einer Gruppe. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<String> groups()` | Liefert die Gruppen-IDs in Baumreihenfolge. | – | IDs | – |
| `String activeGroup()` | Liefert die aktive Gruppe. | – | Gruppen-ID | – |
| `List<SplitEditorManager.Tab> tabs(String group)` | Liefert die Reiter einer Gruppe in Anzeigereihenfolge. | `group`: Gruppen-ID | Reiter | – |
| `Optional<SplitEditorManager.Tab> activeTab(String group)` | Liefert den aktiven Reiter einer Gruppe. | `group`: Gruppen-ID | Reiter oder leer | – |
| `SplitEditorManager.Tab open(SplitEditorDocument document, boolean preview)` | Öffnet ein Dokument in der aktiven Gruppe. Eine Vorschau ersetzt die bisherige Vorschau der Gruppe. | `document`: Dokument<br>`preview`: `true` für den Vorschaumodus | Reiter | – |
| `SplitEditorManager.Tab split(String tabId, SplitNode.Orientation orientation)` | Teilt die Gruppe eines Reiters und zeigt dessen Dokument in der neuen Gruppe in einer unabhängigen Ansicht. | `tabId`: Ausgangsreiter<br>`orientation`: `HORIZONTAL` = nebeneinander, `VERTICAL` = übereinander | Reiter der neuen Gruppe | – |
| `void activate(String tabId)` | Aktiviert einen Reiter und fokussiert seine Ansicht. | `tabId`: Reiter | – | – |
| `void setPinned(String tabId, boolean pinned)` | Heftet einen Reiter an (er rückt zu den angehefteten nach vorn) oder löst ihn. | `tabId`: Reiter<br>`pinned`: neuer Zustand | – | – |
| `boolean close(String tabId)` | Schließt einen Reiter; angeheftete Reiter sind geschützt. | `tabId`: Reiter | `true`, falls geschlossen | – |
| `void move(String tabId, String group, int index)` | Verschiebt einen Reiter an eine Position einer Gruppe (Umsortieren oder Gruppenwechsel). | `tabId`: Reiter<br>`group`: Zielgruppe<br>`index`: Zielposition | – | – |
| `Rect2f groupBounds(String group)` | Liefert den Bereich einer Gruppe (inklusive Tab-Leiste). | `group`: Gruppen-ID | Rechteck in logischen Koordinaten | – |
| `Optional<Rect2f> tabBounds(String tabId)` | Liefert das Rechteck eines in der Leiste sichtbaren Reiters. | `tabId`: Reiter | Rechteck oder leer, falls der Reiter im Überlauf liegt | – |
| `List<SplitEditorManager.Tab> visibleTabs(String group)` | Liefert die in der Leiste gezeigten Reiter; der aktive ist immer darunter. | `group`: Gruppen-ID | sichtbare Reiter | – |
| `List<SplitEditorManager.Tab> overflowTabs(String group)` | Liefert die Reiter der Überlauf-Liste. | `group`: Gruppen-ID | verdeckte Reiter | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |
| `boolean dispatchMouseDown(float lx, float ly, int button)` | – | `lx`<br>`ly`<br>`button` | – | – |
| `UiNode dispatchMouseMove(float lx, float ly)` | – | `lx`<br>`ly` | – | – |
| `boolean dispatchMouseUp(float lx, float ly, int button)` | – | `lx`<br>`ly`<br>`button` | – | – |
| `boolean dispatchCharTyped(char ch)` | – | `ch` | – | – |
| `boolean dispatchKeyPressed(int key, int mods)` | – | `key`<br>`mods` | – | – |
| `void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, double elapsedSeconds)` | – | `pipeline`<br>`fontManager`<br>`textureManager`<br>`elapsedSeconds` | – | – |
| `String groupOf(String tabId)` | Liefert die Gruppe eines Reiters. | `tabId`: Reiter | Gruppen-ID | – |

## `SplitEditorManager.Tab`

```text
static final class SplitEditorManager.Tab
```

Ein Reiter samt Ansicht.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String id()` | Liefert die Reiter-ID. | – | ID | – |
| `SplitEditorPane pane()` | Liefert die Ansicht. | – | Ansicht | – |
| `boolean pinned()` | Prüft, ob der Reiter angeheftet ist. | – | `true`, falls angeheftet | – |
| `boolean preview()` | Prüft, ob der Reiter im kursiven Vorschaumodus ist. | – | `true` für Vorschau | – |
| `String title()` | Liefert den Titel (Dateiname). | – | Titel | – |

## `SplitEditorPane`

```text
final class SplitEditorPane extends UiNode
```

Eine Ansicht auf ein `SplitEditorDocument` mit eigenem Cursor und eigener Scroll-Position (`#1228`, `#1229`). Die sichtbaren Zeilen werden bei jedem Zugriff aus dem gemeinsamen Dokument gelesen. Ändert eine andere Ansicht Zeilen oberhalb des eigenen Ausschnitts, wandert der Scroll-Anker mit, der Ausschnitt bleibt stehen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LINE_HEIGHT` | `float` | `18.0` | Zeilenhöhe in logischen Pixeln. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SplitEditorPane(SplitEditorDocument document)` | Erzeugt eine Ansicht. | `document`: geteiltes Dokument | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SplitEditorDocument document()` | Liefert das Dokument. | – | Dokument | – |
| `int cursor()` | Liefert die Cursor-Position als Zeichen-Offset. | – | Offset | – |
| `void setCursor(int offset)` | Setzt den Cursor (auf das Dokument geklemmt). | `offset`: Zeichen-Offset | – | – |
| `double scrollY()` | Liefert den vertikalen Scroll-Versatz. | – | Pixel | – |
| `double scrollX()` | Liefert den horizontalen Scroll-Versatz. | – | Pixel | – |
| `void scrollTo(double x, double y)` | Setzt beide Scroll-Versätze. | `x`: horizontal in Pixeln<br>`y`: vertikal in Pixeln | – | – |
| `int firstVisibleLine()` | Liefert die erste sichtbare Zeile. | – | Zeilenindex | – |
| `List<String> visibleLines()` | Liefert die aktuell sichtbaren Zeilen, direkt aus dem Dokument gelesen. | – | Zeilen ohne Zeilenumbruch | – |

## `SplitNode`

```text
final class SplitNode extends DockNode
```

Binäre Teilung des Docking-Baums (`#1222`) mit stufenlosem Teilungsverhältnis.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SplitNode(String id, SplitNode.Orientation orientation, double ratio, DockNode first, DockNode second)` | Erzeugt eine Teilung. | `id`: Knoten-ID<br>`orientation`: Richtung<br>`ratio`: Anteil des ersten Kindes am verfügbaren Platz (`0..1`)<br>`first`: erstes Kind (links bzw. oben)<br>`second`: zweites Kind (rechts bzw. unten) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SplitNode.Orientation orientation()` | Liefert die Richtung. | – | Richtung | – |
| `double ratio()` | Liefert das Teilungsverhältnis. | – | Anteil des ersten Kindes | – |
| `void setRatio(double ratio)` | Setzt das Teilungsverhältnis stufenlos. | `ratio`: Anteil `0..1` | – | – |
| `DockNode first()` | Liefert das erste Kind. | – | erstes Kind | – |
| `DockNode second()` | Liefert das zweite Kind. | – | zweites Kind | – |
| `int minWidth(int splitterThickness)` | – | `splitterThickness` | – | – |
| `int minHeight(int splitterThickness)` | – | `splitterThickness` | – | – |
| `int depth()` | – | – | – | – |

## `SplitNode.Orientation`

```text
static final enum SplitNode.Orientation
```

Teilungsrichtung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HORIZONTAL` | Kinder nebeneinander (vertikaler Splitter-Griff). |
| `VERTICAL` | Kinder übereinander (horizontaler Splitter-Griff). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SplitNode.Orientation[] values()` | – | – | – | – |
| `static SplitNode.Orientation valueOf(String name)` | – | `name` | – | – |

## `SplitPaneWidget`

```text
class SplitPaneWidget extends UiNode
```

Stufenloser Split-Pane-Container (`#1843`): teilt Arbeits- oder HUD-Bereiche in zwei Kind-Panels mit verschiebbarem Divider, `minSize`-Klemmen und Doppelklick-Reset. Das Teilungsverhältnis (`getRatio()`) bezieht sich auf den Platz abzüglich Divider und bleibt beim Verkleinern des Elternfensters erhalten; sichtbar geklemmt wird nur im Layout. Ein Kind-Panel unterschreitet seine `minSize` nie: Reicht der Platz für beide Mindestgrößen nicht, behalten beide ihre Mindestgröße und das zweite Panel ragt über den Rand hinaus (`isOverflowing()`; beim Rendern wird auf die Bounds beschnitten). Verschachtelte `SplitPaneWidget`s melden ihre Mindestgröße über `minimumSize()` an das Elternpanel weiter.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_DIVIDER_THICKNESS` | `float` | `6.0` | Standarddicke des Dividers in logischen Pixeln. |
| `DOUBLE_CLICK_NANOS` | `long` | `400000000` | Maximaler Abstand zweier Klicks für den Doppelklick-Reset in Nanosekunden. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SplitPaneWidget(SplitPaneWidget.Orientation orientation)` | Erzeugt einen Split-Pane mit Teilungsverhältnis `0.5`. | `orientation`: Richtung der Teilung | – |
| `SplitPaneWidget(SplitPaneWidget.Orientation orientation, double initialRatio)` | Erzeugt einen Split-Pane. | `orientation`: Richtung der Teilung<br>`initialRatio`: Anteil des ersten Panels am verfügbaren Platz (`0..1`); zugleich Reset-Wert | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SplitPaneWidget setPanes(UiNode firstPane, UiNode secondPane)` | Setzt beide Kind-Panels (ersetzt vorhandene). | `firstPane`: linkes bzw. oberes Panel<br>`secondPane`: rechtes bzw. unteres Panel | `this` | – |
| `UiNode getFirstPane()` | Liefert das erste Panel. | – | Panel oder `null` | – |
| `UiNode getSecondPane()` | Liefert das zweite Panel. | – | Panel oder `null` | – |
| `SplitPaneWidget.Orientation getOrientation()` | Liefert die Teilungsrichtung. | – | Richtung | – |
| `SplitPaneWidget setMinSizes(float firstMin, float secondMin)` | Setzt die Mindestgrößen der Panels entlang der Teilungsachse (die Querachse bleibt unbeschränkt). | `firstMin`: Mindestgröße des ersten Panels (`>= 0`)<br>`secondMin`: Mindestgröße des zweiten Panels (`>= 0`) | `this` | – |
| `SplitPaneWidget setMinSize(int pane, float width, float height)` | Setzt die Mindestgröße eines Panels in beiden Achsen. | `pane`: `0` für das erste, `1` für das zweite Panel<br>`width`: Mindestbreite (`>= 0`)<br>`height`: Mindesthöhe (`>= 0`) | `this` | – |
| `double getRatio()` | Liefert das Teilungsverhältnis. | – | Anteil des ersten Panels am Platz ohne Divider (`0..1`) | – |
| `SplitPaneWidget setRatio(double newRatio)` | Setzt das Teilungsverhältnis (wird beim Layout an die Mindestgrößen geklemmt). | `newRatio`: Anteil `0..1` | `this` | – |
| `SplitPaneWidget setDefaultRatio(double value)` | Setzt den Wert, auf den ein Doppelklick auf den Divider zurücksetzt. | `value`: Anteil `0..1` | `this` | – |
| `SplitPaneWidget resetRatio()` | Setzt das Teilungsverhältnis auf den Standardwert zurück. | – | `this` | – |
| `SplitPaneWidget setDividerThickness(float thickness)` | Setzt die Dicke des Dividers. | `thickness`: Dicke in logischen Pixeln (`>= 1`) | `this` | – |
| `float getDividerThickness()` | Liefert die Dicke des Dividers. | – | Dicke in logischen Pixeln | – |
| `SplitPaneWidget setClock(LongSupplier nanoClock)` | Ersetzt die Zeitquelle für die Doppelklick-Erkennung (Tests). | `nanoClock`: Zeitquelle in Nanosekunden | `this` | – |
| `boolean isOverflowing()` | Liefert, ob der Platz für beide Mindestgrößen fehlt und das zweite Panel überragt. | – | `true` bei Überlauf | – |
| `boolean isDragging()` | Liefert, ob der Divider gerade gezogen wird. | – | `true` beim Ziehen | – |
| `Vec2f minimumSize()` | Liefert die kleinste Größe, bei der beide Panels (samt verschachtelter Split-Panes) ihre Mindestgröße halten. | – | Mindestbreite und -höhe inklusive Padding | – |
| `float firstPaneSize(float mainLength)` | Liefert die geklemmte Größe des ersten Panels entlang der Teilungsachse für die gegebene Gesamtlänge. | `mainLength`: Länge des Inhaltsbereichs entlang der Teilungsachse | Größe des ersten Panels (mindestens dessen `minSize`) | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |
| `Rect2f dividerBounds()` | Liefert das Rechteck des Dividers im aktuellen Layout. | – | Divider-Bounds in logischen Koordinaten | – |
| `void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, double elapsedSeconds)` | – | `pipeline`<br>`fontManager`<br>`textureManager`<br>`elapsedSeconds` | – | – |
| `UiNode dispatchMouseMove(float lx, float ly)` | – | `lx`<br>`ly` | – | – |

## `SplitPaneWidget.Orientation`

```text
static final enum SplitPaneWidget.Orientation
```

Teilungsrichtung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HORIZONTAL` | Panels nebeneinander, vertikaler Divider. |
| `VERTICAL` | Panels übereinander, horizontaler Divider. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SplitPaneWidget.Orientation[] values()` | – | – | – | – |
| `static SplitPaneWidget.Orientation valueOf(String name)` | – | `name` | – | – |

## `SplitScreenHudLayout`

```text
final class SplitScreenHudLayout
```

Lokaler Split-Screen für 2 bis 4 Spieler (`#1942`): je Viewport ein eigener `ScreenManager` mit eigenem Fokus und eigenen Modal-Screens; Layout und Zeichnen bleiben im Viewport.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SplitScreenHudLayout(int players, float width, float height)` | Teilt die Fläche auf. | `players`: 2 bis 4<br>`width`: logische Breite<br>`height`: logische Höhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<Rect2f> partition(int players, float width, float height)` | Viewports ohne Überlappung: 2 nebeneinander, 3 oben einer und unten zwei, 4 im Raster. | `players`: 2 bis 4<br>`width`: Breite<br>`height`: Höhe | Rechtecke je Spieler | – |
| `int players()` | Liefert die Spielerzahl. | – | Anzahl | – |
| `Rect2f viewport(int player)` | Liefert den Viewport eines Spielers. | `player`: ab 0 | Rechteck | – |
| `ScreenManager manager(int player)` | Liefert den Screen-Stapel eines Spielers (eigener Fokus, eigene Modals). | `player`: ab 0 | Stapel | – |
| `void update(int player, double dt, InputManager input)` | Aktualisiert einen Spieler mit dessen Eingabe. | `player`: ab 0<br>`dt`: Sekunden<br>`input`: Eingabe dieses Spielers oder `null` | – | – |
| `void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, double elapsedSeconds)` | Zeichnet alle Spieler, jeweils auf den eigenen Viewport beschnitten. | `pipeline`: Pipeline<br>`fontManager`: Schriften<br>`textureManager`: Texturen<br>`elapsedSeconds`: Zeit | – | – |

## `SpoilerMaskSpanNode`

```text
final class SpoilerMaskSpanNode extends UiNode
```

Verdeckte Text- oder Bildpassage (`#1989`). Bis zum Aufdecken wird der Inhalt weder gezeichnet noch an Screenreader gemeldet; aufgedeckt wird erst nach einer zweiten, bestätigenden Betätigung (Klick oder Enter).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpoilerMaskSpanNode(UiNode content, Runnable onReveal)` | Verdeckt einen Inhalt. | `content`: Text- oder Bildknoten<br>`onReveal`: Aufruf nach dem Aufdecken, z. B. zum Neu-Anordnen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<SpoilerMaskSpanNode.Segment> parse(String text)` | Zerlegt `{spoiler}…{/spoiler}` und `{spoiler_image=pfad}`. | `text`: Text mit Markierungen | Abschnitte in Reihenfolge, ohne leere | – |
| `static String masked(String text)` | Text, in dem jede Spoiler-Passage durch `[Spoiler]` ersetzt ist. | `text`: Text mit Markierungen | Text ohne verdeckten Inhalt | – |
| `boolean isRevealed()` | Ob der Inhalt sichtbar ist. | – | `true` nach dem Aufdecken | – |
| `String label()` | Ansage und Aufschrift der verdeckten Kachel. | – | Text ohne Inhalt der Passage | – |
| `void activate()` | Erste Betätigung fragt nach, die zweite deckt auf. | – | – | – |
| `void reveal()` | Deckt ohne Rückfrage auf, etwa für bereits bestätigte Passagen. | – | – | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |
| `void setHoveredDeep(boolean hovered)` | – | `hovered` | – | – |
| `void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, double elapsedSeconds)` | – | `pipeline`<br>`fontManager`<br>`textureManager`<br>`elapsedSeconds` | – | – |

## `SpoilerMaskSpanNode.Segment`

```text
static final record SpoilerMaskSpanNode.Segment
```

Abschnitt eines Textes.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `text` | `String` | Text bzw. Bildpfad |
| `spoiler` | `boolean` | verdeckt |
| `image` | `boolean` | `text` ist ein Bildpfad |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Segment(String text, boolean spoiler, boolean image)` | – | `text`<br>`spoiler`<br>`image` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String text()` | – | – | – | – |
| `boolean spoiler()` | – | – | – | – |
| `boolean image()` | – | – | – | – |

## `SpringTransitionEngine`

```text
final class SpringTransitionEngine
```

Deklarative UI-State-Machine mit Federphysik-Transitions (`#1826`). Jeder gebundene `UiNode` befindet sich in genau einem `VisualState` (`normal`, `hover`, `pressed`, `focused`, `disabled`), abgeleitet aus seinen Flags. Für jede animierte Eigenschaft (`alpha`, `scale`, `offset_x`, `offset_y` oder frei benannt) zieht eine gedämpfte harmonische Feder (`m·x'' = −k·(x − Ziel) − c·x'`) den Wert zum Zielwert des aktuellen Zustands. `alpha` wird direkt auf `UiNode#setAlpha(float)` angewandt, alle anderen Werte sind über `value(UiNode, String)` für Renderer abrufbar. Bildratenunabhängigkeit: Die Integration erfolgt per klassischem Runge-Kutta 4. Ordnung in festen Teilschritten von `SUBSTEP_SECONDS` (1/720 s, gemeinsamer Teiler von 30, 60, 72, 90, 120, 144, 180, 240 Hz). Der nicht durch Teilschritte gedeckte Rest eines Frames wird als unverbindlicher RK4-Teilschritt vom letzten festen Zustand aus angezeigt, ohne den Zustand fortzuschreiben. Damit liegen alle Bildraten auf derselben Zielkurve.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SUBSTEP_SECONDS` | `double` | `0.001388888888888889` | Fester Integrations-Teilschritt in Sekunden. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpringTransitionEngine()` | Erzeugt eine leere Engine. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void bind(UiNode node, SpringTransitionEngine.TransitionSpec spec)` | Bindet eine Transition an einen Knoten (ersetzt eine bestehende Bindung). | `node`: Knoten<br>`spec`: Transition | – | – |
| `void setOvershootAllowed(boolean allowed)` | Erlaubt oder sperrt das Überschwingen aller laufenden und künftigen Federn (`#1911`). | `allowed`: `false` klemmt auf kritische Dämpfung | – | – |
| `SpringTransitionEngine.TransitionSpec specOf(UiNode node)` | Liefert die Transition eines Knotens. | `node`: Knoten | Transition oder `null` | – |
| `SpringTransitionEngine.VisualState stateOf(UiNode node)` | Liefert den aktuellen visuellen Zustand eines gebundenen Knotens. | `node`: Knoten | Zustand oder `null` | – |
| `double value(UiNode node, String property)` | Liefert den animierten Wert einer Eigenschaft. | `node`: Knoten<br>`property`: Eigenschaft | Wert oder `NaN`, falls nicht animiert | – |
| `long substeps()` | Liefert die Anzahl ausgeführter fester Teilschritte. | – | Teilschritte | – |
| `void update(double dt)` | Rückt alle Federn um `dt` Sekunden vor: Zustände auflösen, Ziele setzen, feste RK4-Teilschritte integrieren und den Rest als Vorschau anzeigen. | `dt`: Framezeit in Sekunden | – | – |

## `SpringTransitionEngine.Spring`

```text
static final class SpringTransitionEngine.Spring
```

Einzelne gedämpfte Feder mit RK4-Integration.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Spring(SpringTransitionEngine.SpringParams params, double start)` | Erzeugt eine ruhende Feder. | `params`: Parameter<br>`start`: Startwert (= Ziel) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setOvershootAllowed(boolean allowed)` | Erlaubt oder sperrt das Überschwingen (`#1911`); gesperrt gilt mindestens kritische Dämpfung. | `allowed`: `true` für die eigenen Parameter | – | – |
| `double dampingRatio()` | Wirksamer Dämpfungsgrad `zeta`. | – | `zeta` | – |
| `void setTarget(double value)` | Setzt den Zielwert. | `value`: Ziel | – | – |
| `double target()` | Liefert den Zielwert. | – | Ziel | – |
| `double value()` | Liefert die zuletzt angezeigte Position (inkl. Rest-Teilschritt). | – | Position | – |
| `double velocity()` | Liefert die Geschwindigkeit des letzten festen Zustands. | – | Geschwindigkeit | – |
| `void reset(double newPosition, double newVelocity)` | Übernimmt Position und Geschwindigkeit, z. B. nach einer Geste (`#1869`). Das Ziel bleibt. | `newPosition`: Position<br>`newVelocity`: Geschwindigkeit in Einheiten je Sekunde | – | – |
| `void step(double h)` | Integriert einen festen RK4-Schritt und übernimmt den Zustand. | `h`: Schrittweite in Sekunden | – | – |
| `void preview(double remainder)` | Berechnet den Anzeigewert `remainder` Sekunden nach dem letzten festen Zustand, ohne ihn zu übernehmen. | `remainder`: Rest in Sekunden (≥ 0) | – | – |
| `boolean isAtRest()` | Liefert, ob die Feder (nahezu) ruht. | – | `true`, wenn Abstand und Geschwindigkeit unter `1e-6` liegen | – |

## `SpringTransitionEngine.SpringParams`

```text
static final record SpringTransitionEngine.SpringParams
```

Federparameter.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `stiffness` | `double` | Federkonstante `k` (&gt; 0) |
| `damping` | `double` | Dämpfung `c` (≥ 0) |
| `mass` | `double` | Masse `m` (&gt; 0) |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT` | `SpringTransitionEngine.SpringParams` | – | Standard wie bei gängigen UI-Federn: `k = 170, c = 26, m = 1`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpringParams(double stiffness, double damping, double mass)` | Validiert die Parameter. | `stiffness`<br>`damping`<br>`mass` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double stiffness()` | – | – | – | – |
| `double damping()` | – | – | – | – |
| `double mass()` | – | – | – | – |

## `SpringTransitionEngine.TransitionSpec`

```text
static final class SpringTransitionEngine.TransitionSpec
```

Deklarative Transition (`.vjava`-Block `transition:`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TransitionSpec(SpringTransitionEngine.SpringParams params)` | Erzeugt eine Transition. | `params`: Federparameter | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SpringTransitionEngine.TransitionSpec set(SpringTransitionEngine.VisualState state, String property, double value)` | Setzt den Zielwert einer Eigenschaft in einem Zustand. | `state`: Zustand<br>`property`: Eigenschaft<br>`value`: Zielwert | diese Transition | – |
| `SpringTransitionEngine.SpringParams params()` | Liefert die Federparameter. | – | Parameter | – |
| `List<String> properties()` | Liefert alle animierten Eigenschaften. | – | Eigenschaftsnamen | – |
| `double targetFor(SpringTransitionEngine.VisualState state, String property)` | Liefert den Zielwert einer Eigenschaft im Zustand (Rückfall: `normal`, dann Eigenschafts-Default `1` für `alpha`/`scale`, sonst `0`). | `state`: Zustand<br>`property`: Eigenschaft | Zielwert | – |

## `SpringTransitionEngine.VisualState`

```text
static final enum SpringTransitionEngine.VisualState
```

Visueller Interaktionszustand.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NORMAL` | Ruhezustand. |
| `HOVER` | Maus über dem Element. |
| `PRESSED` | Gedrückt. |
| `FOCUSED` | Fokussiert (Tastatur/Gamepad). |
| `DISABLED` | Deaktiviert. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SpringTransitionEngine.VisualState[] values()` | – | – | – | – |
| `static SpringTransitionEngine.VisualState valueOf(String name)` | – | `name` | – | – |
| `static SpringTransitionEngine.VisualState of(UiNode node)` | Leitet den Zustand aus den Flags eines Knotens ab (Priorität: disabled, pressed, hover, focused, normal). | `node`: Knoten | Zustand | – |
| `static SpringTransitionEngine.VisualState parse(String name)` | Parst einen `.vjava`-Zustandsnamen. | `name`: z. B. `"hover"` | Zustand | `IllegalArgumentException`: bei unbekanntem Namen |

## `StaggeredChoreography`

```text
final class StaggeredChoreography
```

Gestaffelte Ein- und Ausblendung der Kinder eines Containers (`#1867`). Die Verzögerung je Kind ist höchstens `stagger`; reicht der Gesamtdeckel nicht, wird sie gestaucht, sodass die letzte Verzögerung plus Dauer nie über `cap` liegt. Eingaben werden nie gesperrt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StaggeredChoreography(UiNode container, StaggeredChoreography.Timing timing)` | Bindet die Choreografie an einen Container; sie startet beim ersten `update(double)` mit dem Einblenden. | `container`: Container<br>`timing`: Zeitwerte | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setReduceMotion(boolean reduce)` | Bei reduzierter Bewegung blenden alle Kinder gleichzeitig (ohne Versatz). | `reduce`: `true` ohne Versatz | – | – |
| `void enter()` | Startet das Einblenden vom angezeigten Wert aus. | – | – | – |
| `void exit()` | Startet das Ausblenden vom angezeigten Wert aus. | – | – | – |
| `double delayMillis(int index, int count)` | Startverzögerung eines Kindes. | `index`: Position<br>`count`: Anzahl der Kinder | Verzögerung in Millisekunden | – |
| `double totalMillis(int count)` | Zeit, bis die letzte Animation fertig ist; nie größer als der Deckel. | `count`: Anzahl der Kinder | Millisekunden | – |
| `boolean isFinished()` | Ist die laufende Choreografie abgeschlossen? | – | `true` nach der Gesamtzeit | – |
| `void update(double dt)` | Schreibt die Deckkraft fort. | `dt`: Sekunden | – | – |

## `StaggeredChoreography.Timing`

```text
static final record StaggeredChoreography.Timing
```

Zeitwerte in Millisekunden.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `staggerMillis` | `double` | Wunschversatz je Kind |
| `durationMillis` | `double` | Blenddauer je Kind |
| `capMillis` | `double` | Gesamtdeckel |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT` | `StaggeredChoreography.Timing` | – | Standard: `stagger 35ms`, Dauer 150 ms, Deckel 280 ms. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Timing(double staggerMillis, double durationMillis, double capMillis)` | Prüft die Werte. | `staggerMillis`<br>`durationMillis`<br>`capMillis` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StaggeredChoreography.Timing parse(Map<String, String> props)` | Liest deklarative Eigenschaften `stagger`, `duration`, `cap` (z. B. `35ms`). | `props`: Eigenschaften | Zeitwerte | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double staggerMillis()` | – | – | – | – |
| `double durationMillis()` | – | – | – | – |
| `double capMillis()` | – | – | – | – |

## `StatusBadge`

```text
final class StatusBadge extends UiNode
```

Statusanzeige, die Farbe (aus `StatusPalette`) und Form gemeinsam trägt (`#1834`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_SIZE` | `float` | `28.0` | Bevorzugte Kantenlänge in logischen Pixeln. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StatusBadge(StatusPalette.Status status)` | Erzeugt die Anzeige. | `status`: dargestellter Status | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `StatusBadge setAccessibilityMode(ColorBlindnessFilter.AccessibilityMode newMode)` | Schaltet die Palette um. | `newMode`: Barrierefreiheitsmodus | `this` | – |
| `String colorHex()` | Aktuell gezeichnete Farbe. | – | Hex-Farbe | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |

## `StatusEffectBarWidget`

```text
final class StatusEffectBarWidget extends UiNode
```

Buff-/Debuff-Leiste (`#1874`) mit Stapelzahl, Restsekunden und radialem Cooldown-Sweep. Der abgelaufene Anteil wird als Uhrzeigersektor gezeichnet und per GPU-Scissor auf das Icon beschnitten. Läuft ein Effekt aus, gleiten die Nachbarn per Feder nach, statt zu springen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ICON` | `float` | `48.0` | Kantenlänge eines Icons. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StatusEffectBarWidget()` | Erzeugt das Widget ohne Inhalt. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void apply(String id, String iconPath, String colorHex, double seconds, int stacks)` | Fügt einen Effekt hinzu oder erneuert ihn. | `id`: Kennung<br>`iconPath`: Texturpfad (darf `null` sein)<br>`colorHex`: Hintergrundfarbe<br>`seconds`: Dauer<br>`stacks`: Stapelzahl | – | – |
| `void setReduceMotion(boolean reduce)` | Schaltet „Bewegung reduzieren“: Nachbarn springen. | `reduce`: `true` für keine Bewegung | – | – |
| `List<String> activeIds()` | Aktive Effekte in Anzeigereihenfolge. | – | Kennungen | – |
| `double iconX(String id)` | Angezeigte x-Position eines Icons relativ zur Leiste. | `id`: Kennung | x | – |
| `float sweepDegrees(String id)` | Abgelaufener Winkel des Sweeps. | `id`: Kennung | Grad in `[0, 360]` | – |
| `String label(String id)` | Beschriftung: Restsekunden (aufgerundet) und Stapel. | `id`: Kennung | z. B. `"3s x2"` | – |
| `void update(double dt)` | – | `dt` | – | – |

## `StatusPalette`

```text
final class StatusPalette
```

Statusfarben je Farbfehlsichtigkeit (`#1834`). Für Protanopie, Deuteranopie und Tritanopie ersetzen hochkontrastige Paletten die Standardfarben; sie halten unter LMS-Simulation paarweise einen CIEDE2000-Abstand von mindestens 25 und gegen `ThemePalette#CANVAS_BG` einen Kontrast von mindestens 3:1. Zusätzlich trägt jeder Status eine eigene Form (`Status#symbolRows()`), damit die Farbe nie der einzige Träger ist.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StatusPalette forMode(ColorBlindnessFilter.AccessibilityMode mode)` | Palette zum Barrierefreiheitsmodus. | `mode`: Modus; alle außer den drei Dichromasien liefern die Standardfarben | Palette | – |
| `String color(StatusPalette.Status status)` | Farbe eines Status. | `status`: Status | Hex-Farbe | – |

## `StatusPalette.Status`

```text
static final enum StatusPalette.Status
```

Statusarten mit redundantem Symbol (7×7-Raster, `#` = gefüllt).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SUCCESS` | Erfolg: Haken. |
| `WARNING` | Warnung: Dreieck. |
| `ERROR` | Fehler: Kreuz. |
| `INFO` | Hinweis: i. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StatusPalette.Status[] values()` | – | – | – | – |
| `static StatusPalette.Status valueOf(String name)` | – | `name` | – | – |
| `String[] symbolRows()` | Symbolzeilen von oben nach unten. | – | Kopie des 7×7-Rasters | – |

## `StatusTelemetryBar`

```text
final class StatusTelemetryBar extends HBox
```

Statusleiste mit kompakten Telemetrie-Badges und Detail-Popups (`#1306`): Git, Linter, FPS/VRAM, Hot-Swap und Indexierung. Das Linter-Badge führt direkt zum obersten Fehler.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StatusTelemetryBar(StatusTelemetryBar.ProblemPanel problemPanel)` | Erzeugt die Leiste. | `problemPanel`: Ziel des Linter-Badges | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setGit(String branch, List<String> dirty)` | Setzt den Git-Status. | `branch`: Zweig<br>`dirty`: geänderte Dateien | – | – |
| `void setProblems(List<StatusTelemetryBar.Problem> problems)` | Setzt die Linter-Meldungen. | `problems`: Meldungen | – | – |
| `void setPerformance(double fps, long vramBytes)` | Setzt Leistungswerte. | `fps`: Bilder pro Sekunde<br>`vramBytes`: belegter Grafikspeicher | – | – |
| `void setHotSwap(String status)` | Setzt den Hot-Swap-Status. | `status`: Text | – | – |
| `void setIndexing(int done, int total)` | Setzt den Indexierungs-Fortschritt. | `done`: fertige Dateien<br>`total`: Dateien insgesamt | – | – |
| `List<String> popupLines()` | Liefert die Zeilen des offenen Popups. | – | Zeilen, leer ohne Popup | – |

## `StatusTelemetryBar.Badge`

```text
static final enum StatusTelemetryBar.Badge
```

Badge-Art.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GIT` | Git-Status. |
| `LINTER` | Linter-Zähler. |
| `PERFORMANCE` | Bildrate und Grafikspeicher. |
| `HOT_SWAP` | Hot-Swap-Status. |
| `INDEXING` | Indexierungs-Fortschritt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StatusTelemetryBar.Badge[] values()` | – | – | – | – |
| `static StatusTelemetryBar.Badge valueOf(String name)` | – | `name` | – | – |

## `StatusTelemetryBar.Problem`

```text
static final record StatusTelemetryBar.Problem
```

Linter-Meldung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `error` | `boolean` | Fehler (sonst Warnung) |
| `file` | `String` | Datei |
| `line` | `int` | Zeile |
| `message` | `String` | Text |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Problem(boolean error, String file, int line, String message)` | – | `error`<br>`file`<br>`line`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean error()` | – | – | – | – |
| `String file()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `StatusTelemetryBar.ProblemPanel`

```text
static final class StatusTelemetryBar.ProblemPanel extends UiNode
```

Problem-Panel: Fehler zuerst, je nach Datei und Zeile.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProblemPanel()` | Erzeugt ein geschlossenes Panel. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setProblems(List<StatusTelemetryBar.Problem> values)` | Setzt die Meldungen. | `values`: Meldungen | – | – |
| `void focusTop()` | Öffnet bzw. fokussiert das Panel und wählt den obersten Fehler. | – | – | – |
| `StatusTelemetryBar.Problem selected()` | Liefert die gewählte Meldung. | – | Meldung oder `null` | – |

## `StatusVignetteOverlay`

```text
final class StatusVignetteOverlay extends Screen
```

Randfärbung für kritische Gesundheit, Frost und Gift (`#1995`). Die Werte kommen aus den Skriptvariablen `status_health` (0 bis 100, kritisch ab 25), `status_frost` und `status_poison` (größer 0 oder `true`). Bei reduzierter Bewegung oder „Ruhige Status-Anzeige“ steht die Färbung still.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"_status_vignette"` | Name in der Screen-Registry (Unterstrich: kein Eintrag im Barrierefreiheits-Baum). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StatusVignetteOverlay(PreferencesState preferences, Supplier<Map<String, Object>> variables)` | Erzeugt die Anzeige. | `preferences`: Einstellungen<br>`variables`: aktuelle Skriptvariablen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `StatusVignetteOverlay.Status status()` | Gezeigter Zustand. | – | Zustand oder `null` ohne Färbung | – |
| `double pulseHertz()` | Pulsfrequenz. | – | Hertz, `0` bei statischer Anzeige | – |
| `float edgeAlpha()` | Deckkraft am äußersten Rand. | – | `[0, 1]` | – |
| `void update(double dt)` | – | `dt` | – | – |

## `StatusVignetteOverlay.Status`

```text
static final enum StatusVignetteOverlay.Status
```

Zustand mit Farbe und Pulsfrequenz.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CRITICAL_HEALTH` | Kritische Gesundheit. |
| `POISON` | Vergiftet. |
| `FROST` | Frost. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StatusVignetteOverlay.Status[] values()` | – | – | – | – |
| `static StatusVignetteOverlay.Status valueOf(String name)` | – | `name` | – | – |

## `StealthAwarenessArcWidget`

```text
final class StealthAwarenessArcWidget extends UiNode
```

Tarn- und Entdeckungsbogen um das Fadenkreuz (`#1877`). Mehrere Gegner werden auf die höchste Wahrnehmung aggregiert; deren Richtung liefert den Richtungsvektor. Ein optionaler Puls meldet sich ab `Level#SEARCHING` in kürzeren Abständen, je höher die Stufe ist.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StealthAwarenessArcWidget()` | Erzeugt das Widget ohne Inhalt. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setThreats(List<StealthAwarenessArcWidget.Threat> threats)` | Übernimmt alle Gegner eines Frames. | `threats`: Gegner | – | – |
| `void setPulse(Runnable sound)` | Setzt den akustischen Puls (`null` = aus). | `sound`: spielt den Ton | – | – |
| `double awareness()` | Höchste Wahrnehmung. | – | `[0, 1]` | – |
| `StealthAwarenessArcWidget.Level level()` | Stufe zur höchsten Wahrnehmung. | – | Stufe | – |
| `Vec2f direction()` | Richtungsvektor zur stärksten Bedrohung (Bildschirmkoordinaten, vorn = oben). | – | Einheitsvektor oder Nullvektor | – |
| `void update(double dt)` | – | `dt` | – | – |

## `StealthAwarenessArcWidget.Level`

```text
static final enum StealthAwarenessArcWidget.Level
```

Wahrnehmungsstufe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNAWARE` | Nichts bemerkt. |
| `SUSPICIOUS` | Misstrauisch. |
| `SEARCHING` | Sucht. |
| `ALERTED` | Alarmiert. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StealthAwarenessArcWidget.Level[] values()` | – | – | – | – |
| `static StealthAwarenessArcWidget.Level valueOf(String name)` | – | `name` | – | – |

## `StealthAwarenessArcWidget.Threat`

```text
static final record StealthAwarenessArcWidget.Threat
```

Wahrnehmung eines Gegners.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `awareness` | `double` | `0` bis `1` (alarmiert) |
| `bearingDegrees` | `double` | Richtung relativ zum Blick, im Uhrzeigersinn, `0` = vorn |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Threat(double awareness, double bearingDegrees)` | – | `awareness`<br>`bearingDegrees` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double awareness()` | – | – | – | – |
| `double bearingDegrees()` | – | – | – | – |

## `StickyScrollContainer`

```text
class StickyScrollContainer extends UiNode
```

Scroll-Container mit `position: sticky` (`#1853`): Sektionsüberschriften kleben am oberen Rand, bis die nächste sie hinausschiebt; die erste Tabellenspalte klebt beim waagerechten Scrollen am linken Rand. Die Scroll-Offsets werden auf ganze Pixel gerastet und alle Positionen daraus abgeleitet, damit nichts zittert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StickyScrollContainer()` | Erzeugt einen leeren Container. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `StickyScrollContainer addSection(UiNode header)` | Beginnt eine Sektion mit klebender Überschrift. | `header`: Überschrift mit bevorzugter Höhe | `this` | – |
| `StickyScrollContainer addRow(UiNode row)` | Fügt eine Zeile an. | `row`: Zeile mit bevorzugter Höhe | `this` | – |
| `StickyScrollContainer addRow(UiNode firstColumn, UiNode cells)` | Fügt eine Tabellenzeile mit klebender erster Spalte an. | `firstColumn`: erste Zelle; sollte einen Hintergrund haben<br>`cells`: übrige Zellen | `this` | – |
| `StickyScrollContainer setColumnWidths(float firstColumnWidth, float totalWidth)` | Legt die Spaltenmaße fest. | `firstColumnWidth`: Breite der ersten Spalte<br>`totalWidth`: Gesamtbreite inklusive erster Spalte (`0` = Sichtbreite) | `this` | – |
| `void setScroll(double x, double y)` | Setzt die Scroll-Offsets (geklemmt). | `x`: waagerecht<br>`y`: senkrecht | – | – |
| `double getScrollY()` | Senkrechter Offset. | – | Offset | – |
| `double getScrollX()` | Waagerechter Offset. | – | Offset | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |
| `void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, double elapsedSeconds)` | – | `pipeline`<br>`fontManager`<br>`textureManager`<br>`elapsedSeconds` | – | – |

## `StickyScrollHeader`

```text
final class StickyScrollHeader extends UiNode
```

Fixiert die umschließenden Block-Kopfzeilen am oberen Editorrand (`#1255`). Ein Klick springt zur Zeile. Bezugszeile ist die Cursorzeile; fixiert werden alle umschließenden Kopfzeilen, die oberhalb des sichtbaren Ausschnitts liegen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<ScriptOutline.Block> headers()` | Liefert die fixierten Kopfzeilen von außen nach innen. | – | Blöcke | – |
| `Rect2f headerBounds(int index)` | Liefert das Rechteck einer fixierten Zeile. | `index`: Position in `headers()` | Rechteck | – |
| `boolean dispatchMouseDown(float lx, float ly, int button)` | – | `lx`<br>`ly`<br>`button` | – | – |

## `StreamerPrivacyMaskMode`

```text
final class StreamerPrivacyMaskMode
```

Streamer- und Datenschutz-Modus (`#1966`): ersetzt Dateipfade und den Benutzernamen durch neutrale Angaben. Ab dem Beginn eines absoluten Pfads fällt der Rest der Zeile weg, damit auch Pfade mit Leerzeichen verschwinden.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PATH` | `String` | `"‹Pfad›"` | Ersatz für einen Pfad. |
| `USER` | `String` | `"‹Profil›"` | Ersatz für den Benutzernamen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String mask(String text)` | Maskiert einen Anzeigetext. | `text`: Text oder `null` | Text ohne Pfade und Benutzernamen | – |

## `StructuredQuery`

```text
final class StructuredQuery
```

Abfragesprache `rarity:epic tag:fire level>=10` (`#1926`). Fehlerhafte Tokens werden einzeln markiert und beim Filtern übersprungen; die übrigen gelten weiter. Freie Wörter suchen im Feld `name`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StructuredQuery parse(String text)` | Zerlegt eine Abfrage. | `text`: Eingabe | geparste Abfrage | – |
| `List<StructuredQuery.Token> tokens()` | Tokens in Textreihenfolge. | – | Tokens | – |
| `boolean matches(Map<String, ?> item)` | Prüft einen Datensatz; Sammlungen (z. B. Tags) passen, wenn ein Element passt. | `item`: Feldname zu Wert | `true`, wenn alle gültigen Tokens passen | – |

## `StructuredQuery.Token`

```text
static final record StructuredQuery.Token
```

Ein Token mit Quellposition.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `start` | `int` | Anfang im Text |
| `end` | `int` | Ende (exklusiv) |
| `field` | `String` | Feldname oder leer bei freiem Wort |
| `operator` | `String` | Operator oder leer |
| `value` | `String` | Wert ohne Anführungszeichen |
| `operatorStart` | `int` | Anfang des Operators oder -1 |
| `error` | `String` | Fehlertext oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Token(int start, int end, String field, String operator, String value, int operatorStart, String error)` | – | `start`<br>`end`<br>`field`<br>`operator`<br>`value`<br>`operatorStart`<br>`error` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean valid()` | Gültigkeit. | – | `true` ohne Fehler | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int start()` | – | – | – | – |
| `int end()` | – | – | – | – |
| `String field()` | – | – | – | – |
| `String operator()` | – | – | – | – |
| `String value()` | – | – | – | – |
| `int operatorStart()` | – | – | – | – |
| `String error()` | – | – | – | – |

## `StructuredQueryFilterBar`

```text
final class StructuredQueryFilterBar extends UiNode
```

Suchleiste mit Syntax-Einfärbung und Autocomplete-Dropdown für `StructuredQuery` (`#1926`). Feldnamen und Werte der Vorschläge stammen aus dem Schema; Pfeile wählen, Tab oder Enter übernehmen, Escape schließt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StructuredQueryFilterBar(Map<String, List<String>> schema)` | Erzeugt die Leiste. | `schema`: Feldname zu bekannten Werten (Reihenfolge bestimmt die Vorschläge) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setOnChange(Consumer<StructuredQuery> listener)` | Meldet Änderungen. | `listener`: Empfänger | – | – |
| `void setText(String value)` | Setzt den Text. | `value`: Abfrage | – | – |
| `String getText()` | Aktueller Text. | – | Text | – |
| `StructuredQuery query()` | Aktuelle Abfrage. | – | geparst | – |
| `List<StructuredQueryFilterBar.Span> spans()` | Farbabschnitte; nur das fehlerhafte Token ist `SpanKind#ERROR`. | – | Abschnitte | – |
| `List<String> suggestions()` | Vorschläge für das letzte Token. | – | vollständige Token-Texte | – |
| `boolean dispatchMouseDown(float lx, float ly, int button)` | – | `lx`<br>`ly`<br>`button` | – | – |

## `StructuredQueryFilterBar.Span`

```text
static final record StructuredQueryFilterBar.Span
```

Eingefärbter Abschnitt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `start` | `int` | Anfang |
| `end` | `int` | Ende (exklusiv) |
| `kind` | `StructuredQueryFilterBar.SpanKind` | Bedeutung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Span(int start, int end, StructuredQueryFilterBar.SpanKind kind)` | – | `start`<br>`end`<br>`kind` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int start()` | – | – | – | – |
| `int end()` | – | – | – | – |
| `StructuredQueryFilterBar.SpanKind kind()` | – | – | – | – |

## `StructuredQueryFilterBar.SpanKind`

```text
static final enum StructuredQueryFilterBar.SpanKind
```

Bedeutung eines eingefärbten Abschnitts.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TEXT` | Freies Wort. |
| `FIELD` | Feldname. |
| `OPERATOR` | Operator. |
| `VALUE` | Wert. |
| `ERROR` | Fehlerhaftes Token. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StructuredQueryFilterBar.SpanKind[] values()` | – | – | – | – |
| `static StructuredQueryFilterBar.SpanKind valueOf(String name)` | – | `name` | – | – |

## `StudioCueService`

```text
final class StudioCueService
```

Optionale Töne und Randblitze für Studio-Ereignisse (`#1363`). Ton und visueller Cue sind getrennt abschaltbar; bei deaktiviertem Audio wird der Tonausgang nie aufgerufen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StudioCueService(Consumer<StudioCueService.Event> sound)` | Erzeugt den Dienst; Audio ist zunächst aus. | `sound`: Tonausgang | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setAudioEnabled(boolean enabled)` | Schaltet die Töne. | `enabled`: `true` für Ton | – | – |
| `void setReduceMotion(boolean reduce)` | Bewegung reduzieren: ruhiger Rahmen ohne Ausblenden. | `reduce`: `true` zum Reduzieren | – | – |
| `void configure(StudioCueService.Event event, StudioCueService.VisualCue cue)` | Konfiguriert den visuellen Cue eines Ereignisses. | `event`: Ereignis<br>`cue`: Cue | – | – |
| `void signal(StudioCueService.Event event)` | Meldet ein Ereignis. | `event`: Ereignis | – | – |
| `void attach(ScriptDebugger debugger)` | Verbindet die Breakpoint-Treffer des Debuggers. | `debugger`: Debugger | – | – |
| `StudioCueService.VisualCue activeCue()` | Liefert den gerade sichtbaren Cue. | – | Cue oder `null` | – |
| `UiNode overlay()` | Liefert das Overlay, das den Randblitz zeichnet. | – | Widget, das die ganze Fläche bedecken soll | – |

## `StudioCueService.Event`

```text
static final enum StudioCueService.Event
```

Ereignis.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BUILD_FINISHED` | Build abgeschlossen. |
| `LINT_ERROR` | Linter-Fehler. |
| `BREAKPOINT_HIT` | Breakpoint erreicht. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StudioCueService.Event[] values()` | – | – | – | – |
| `static StudioCueService.Event valueOf(String name)` | – | `name` | – | – |

## `StudioCueService.VisualCue`

```text
static final record StudioCueService.VisualCue
```

Visueller Cue eines Ereignisses.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `colorHex` | `String` | Randfarbe |
| `seconds` | `double` | Dauer; `0` schaltet den Blitz ab |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VisualCue(String colorHex, double seconds)` | Prüft die Werte. | `colorHex`<br>`seconds` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String colorHex()` | – | – | – | – |
| `double seconds()` | – | – | – | – |

## `StudioKeymap`

```text
final class StudioKeymap
```

Tastenbelegung der Studio-Aktionen mit Mehrfach-Chords (`#1290`), z. B. `Ctrl+K Ctrl+C`. Kollisionen (gleiche Folge oder Präfix) werden gemeldet; `keybindings.json` ist die Persistenz.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StudioKeymap()` | Erzeugt eine leere Belegung. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StudioKeymap studioDefaults()` | Erzeugt die Vorgabebelegung der Studio-Aktionen. | – | Keymap | – |
| `static List<StudioKeymap.Stroke> parse(String chord)` | Zerlegt eine Folge wie `"Ctrl+K Ctrl+C"`. | `chord`: Text | Anschläge | – |
| `static String displayChord(String chord, Locale locale, IntFunction<String> keyName)` | Beschriftet eine Folge so, wie die Tasten auf dem Layout des Nutzers heißen (`#2704`). | `chord`: Folge wie `"Ctrl+Z"`<br>`locale`: Sprache der Oberfläche<br>`keyName`: Tastenname zum GLFW-Code, sonst `null`; im Spiel `glfwGetKeyName` | Beschriftung, z. B. `"Strg+Y"` unter deutschem Layout | – |
| `List<StudioKeymap.Conflict> bind(String action, String chord)` | Belegt eine Aktion neu. Die Belegung gilt auch bei Kollision; die Warnung steht im Ergebnis. | `action`: Aktion<br>`chord`: Folge | Kollisionen dieser Belegung | – |
| `List<StudioKeymap.Conflict> conflicts()` | Liefert alle Kollisionen. | – | Paare mit gleicher Folge oder Präfixbeziehung | – |
| `Optional<String> chordOf(String action)` | Liefert die Folge einer Aktion. | `action`: Aktion | Text oder leer | – |
| `Optional<String> press(int key, int mods)` | Verarbeitet einen Tastendruck. | `key`: GLFW-Taste<br>`mods`: GLFW-Modifikatoren | ausgelöste Aktion; leer bei Teilfolge oder unbelegter Taste | – |
| `boolean isChordPending()` | Prüft, ob eine Teilfolge aussteht. | – | `true` nach dem ersten Anschlag eines Chords | – |
| `void export(Path file)` | Exportiert die Belegung. | `file`: Zieldatei `keybindings.json` | – | `IOException`: bei Schreibfehlern |
| `void load(Path file)` | Lädt eine exportierte Belegung über die vorhandene. | `file`: Quelldatei | – | `IOException`: bei Lesefehlern |

## `StudioKeymap.Conflict`

```text
static final record StudioKeymap.Conflict
```

Kollision zweier Belegungen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `action` | `String` | Aktion |
| `other` | `String` | kollidierende Aktion |
| `chord` | `String` | Folge der kollidierenden Aktion |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Conflict(String action, String other, String chord)` | – | `action`<br>`other`<br>`chord` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String action()` | – | – | – | – |
| `String other()` | – | – | – | – |
| `String chord()` | – | – | – | – |

## `StudioKeymap.Stroke`

```text
static final record StudioKeymap.Stroke
```

Ein Anschlag.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `key` | `int` | GLFW-Taste |
| `mods` | `int` | GLFW-Modifikatoren (Ctrl, Shift, Alt, Super) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Stroke(int key, int mods)` | – | `key`<br>`mods` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int key()` | – | – | – | – |
| `int mods()` | – | – | – | – |

## `StudioPerspectiveManager`

```text
final class StudioPerspectiveManager extends UiNode
```

Perspektiven-Umschalter des Studios mit Toolbar, Kurzbefehlen und je Perspektive gemerktem Docking-Layout (`#1231`). Jede Perspektive behält ihren `DockLayoutEngine`-Baum, ihre Seitenleisten, ihre Werkzeugpalette und (falls Fenster-Zugriff gesetzt ist) ihre Fenstergeometrie. Umschalten per Toolbar-Button oder `Ctrl/Cmd+1` bis `Ctrl/Cmd+4`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TOOLBAR_HEIGHT` | `float` | `30.0` | Höhe der Toolbar. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StudioPerspectiveManager()` | Erzeugt den Umschalter mit den vier Standard-Layouts; aktiv ist `STORY`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `DockWorkspace workspace()` | Liefert die Docking-Fläche. | – | Fläche | – |
| `StudioPerspectiveManager.Perspective current()` | Liefert die aktive Perspektive. | – | Perspektive | – |
| `List<String> activeSidebars()` | Liefert die Seitenleisten der aktiven Perspektive. | – | Panel-IDs | – |
| `List<String> toolPalette()` | Liefert die Werkzeugpalette der aktiven Perspektive. | – | Werkzeug-IDs | – |
| `void configure(List<String> sidebars, List<String> tools)` | Ändert Seitenleisten und Werkzeugpalette der aktiven Perspektive. | `sidebars`: Seitenleisten<br>`tools`: Werkzeuge | – | – |
| `void setWindowAccess(Supplier<StudioPerspectiveManager.WindowGeometry> reader, Consumer<StudioPerspectiveManager.WindowGeometry> writer)` | Setzt den Zugriff auf das Studio-Fenster. | `reader`: liest die aktuelle Geometrie<br>`writer`: stellt eine Geometrie her | – | – |
| `TextButton button(StudioPerspectiveManager.Perspective perspective)` | Liefert den Toolbar-Button einer Perspektive. | `perspective`: Perspektive | Button | – |
| `void switchTo(StudioPerspectiveManager.Perspective perspective)` | Wechselt die Perspektive und stellt ihre zuletzt genutzte Geometrie wieder her. | `perspective`: Ziel | – | – |
| `String toJson()` | Serialisiert alle Perspektiven (über Neustarts hinweg). | – | JSON | – |
| `void restore(String json)` | Stellt den Zustand aus `toJson()` wieder her. | `json`: JSON | – | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |
| `boolean dispatchKeyPressed(int key, int mods)` | – | `key`<br>`mods` | – | – |

## `StudioPerspectiveManager.Perspective`

```text
static final enum StudioPerspectiveManager.Perspective
```

Die vier Perspektiven; die Reihenfolge entspricht den Kurzbefehlen 1 bis 4.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STORY` | Schreiben. |
| `DIRECTOR` | Inszenieren. |
| `DEBUGGER` | Fehlersuche. |
| `PROFILER` | Leistungsmessung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StudioPerspectiveManager.Perspective[] values()` | – | – | – | – |
| `static StudioPerspectiveManager.Perspective valueOf(String name)` | – | `name` | – | – |
