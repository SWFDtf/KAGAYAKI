# `de.swfdtf.ui`: ScreenManager bis SubtitleTrack.KaraokeKind

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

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

## `StudioPerspectiveManager.WindowGeometry`

```text
static final record StudioPerspectiveManager.WindowGeometry
```

Position und Größe des Studio-Fensters.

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
| `WindowGeometry(int x, int y, int width, int height)` | – | `x`<br>`y`<br>`width`<br>`height` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |

## `StudioRoleProfile`

```text
final enum StudioRoleProfile
```

Produktionsrollen im Studio (`#1333`): ausgeblendete Docking-Panels, standardmäßig aktive Linter-Regeln und bevorzugte Befehle der Command-Palette.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WRITER` | Autorinnen und Autoren. |
| `ARTIST` | Grafik. |
| `ENGINEER` | Technik. |
| `QA` | Qualitätssicherung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StudioRoleProfile[] values()` | – | – | – | – |
| `static StudioRoleProfile valueOf(String name)` | – | `name` | – | – |
| `Set<String> hiddenPanels()` | Liefert die ausgeblendeten Panel-IDs. | – | IDs | – |
| `Set<String> lintRules()` | Liefert die standardmäßig aktiven Linter-Regel-Codes. | – | Codes | – |
| `int priority(String commandName)` | Priorität eines Befehls: früher genannte Stichworte zählen mehr. | `commandName`: Anzeigename | `0` ohne Bezug zur Rolle | – |
| `void apply(DockWorkspace workspace, String fullLayout, MultiModeCommandPalette palette)` | Wendet die Rolle auf Arbeitsfläche und Palette an. | `workspace`: Docking-Arbeitsfläche<br>`fullLayout`: Layout mit allen Panels als JSON (`DockLayoutEngine#toJson()`)<br>`palette`: Befehlspalette | – | – |

## `StudioTextField`

```text
class StudioTextField extends UiNode
```

Einzeiliges Studio-Textfeld mit Bidi-fähiger Caret-Navigation (`#2635`). Links/Rechts bewegen den Caret um genau ein angezeigtes Zeichen (visuelle Navigation, siehe `BidiTextModel`); Shift erweitert die Auswahl als lückenloses visuelles Intervall. An Richtungswechseln gehört der logische Einfügeoffset zu zwei Plätzen, dort liefert `caretView()` einen zweiten (geteilten) Caret. Eingaben ändern den logischen Text; Backspace/Entf löschen logisch (bzw. die ganze Auswahl). Das Widget ist eigenständig nutzbar, aber noch nicht in `tools.StudioWindowController` eingebaut.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_FONT_SIZE` | `float` | `20.0` | Vorgabeschriftgröße. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StudioTextField()` | Erzeugt ein leeres Textfeld mit Vorschubmessung über die Engine-Schrift. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `StudioTextField setAdvance(BidiTextModel.Advance advance)` | Ersetzt die Vorschubfunktion (Tests, Sonderschriften) und berechnet das Modell neu. | `advance`: Vorschub je Zeichen | `this` | – |
| `StudioTextField setText(String value)` | Setzt den Text; der Caret wandert ans Ende der Anzeige. | `value`: neuer Text (`null` wie leer) | `this` | – |
| `String getText()` | Liefert den logischen Text. | – | Text | – |
| `StudioTextField setFontSize(float size)` | Setzt die Schriftgröße. | `size`: Größe in Pixeln (`> 0`) | `this` | – |
| `StudioTextField setOnChanged(Consumer<String> onChanged)` | Registriert einen Beobachter für Textänderungen. | `onChanged`: Beobachter oder `null` | `this` | – |
| `BidiTextModel model()` | Liefert das Bidi-Modell des aktuellen Textes. | – | Modell | – |
| `int getCaretSlot()` | Liefert den visuellen Caret-Platz. | – | Platz `0..n` | – |
| `int getAnchorSlot()` | Liefert den visuellen Ankerplatz der Auswahl. | – | Platz `0..n` | – |
| `int getCaretOffset()` | Liefert den logischen Offset des Carets. | – | Offset `0..n` | – |
| `StudioTextField setCaretSlot(int slot, boolean extend)` | Setzt den Caret auf einen Platz. | `slot`: Platz `0..n`<br>`extend`: `true` behält den Anker (Auswahl erweitern) | `this` | – |
| `StudioTextField moveVisual(int delta, boolean extend)` | Bewegt den Caret visuell. | `delta`: `-1` = ein angezeigtes Zeichen nach links, `+1` nach rechts<br>`extend`: `true` erweitert die Auswahl | `this` | – |
| `StudioTextField.CaretView caretView()` | Liefert die Caret-Geometrie (aktiver und ggf. zweiter Caret). | – | Caret-Ansicht | – |
| `List<Rect2f> selectionRects(float height)` | Liefert die Auswahl als Rechteckliste relativ zum linken Textrand (höchstens ein, stets lückenloses Rechteck). | `height`: Höhe der Rechtecke | Rechtecke, leer ohne Auswahl | – |
| `boolean hasSelection()` | Liefert, ob eine Auswahl besteht. | – | `true` bei nicht leerer Auswahl | – |
| `String getSelectedText()` | Liefert den markierten Text in logischer Reihenfolge. | – | markierter Text, leer ohne Auswahl | – |
| `void insert(String inserted)` | Fügt Text am Caret ein (ersetzt eine bestehende Auswahl). | `inserted`: einzufügender Text | – | – |
| `void backspace()` | Löscht die Auswahl bzw. das logisch vorangehende Zeichen. | – | – | – |
| `void deleteForward()` | Löscht die Auswahl bzw. das logisch folgende Zeichen. | – | – | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |

## `StudioTextField.CaretView`

```text
static final record StudioTextField.CaretView
```

Sichtbare Caret-Geometrie.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `primaryX` | `float` | X des aktiven Carets relativ zum linken Textrand |
| `secondaryX` | `float` | X des zweiten Carets am Richtungswechsel, sonst `NaN` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CaretView(float primaryX, float secondaryX)` | – | `primaryX`<br>`secondaryX` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isSplit()` | Liefert, ob ein geteilter Caret gezeichnet wird. | – | `true` bei zwei Carets | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float primaryX()` | – | – | – | – |
| `float secondaryX()` | – | – | – | – |

## `StudioThemePipetteTool`

```text
final class StudioThemePipetteTool extends Screen
```

Pipette mit Kontrastprüfung für das Studio (`#1973`): scharfgestellt liegt sie unsichtbar über der Vorschau, der nächste Klick wählt das Pixel, und der Render-Schritt meldet dessen Kontrast zur gewählten Textfarbe nach WCAG für normalen Text (AA ab 4,5 : 1, AAA ab 7 : 1).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"theme_pipette"` | Screen-Name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StudioThemePipetteTool(ScreenManager screens)` | Erzeugt das Werkzeug. | `screens`: Screen-Stapel des Spiels | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void arm(String hex, Consumer<StudioThemePipetteTool.Result> onResult)` | Stellt die Pipette scharf. | `hex`: Textfarbe `#rrggbb`<br>`onResult`: Empfänger der Messung | – | `IllegalArgumentException`: wenn die Farbe ungültig ist |
| `boolean pending()` | Ob ein Klick auf seine Messung wartet. | – | wartet | – |
| `void sample(byte[] rgba, int width, int height, int logicalWidth)` | Wertet den Klick auf dem fertigen Bild aus. | `rgba`: RGBA8, obere Zeile zuerst<br>`width`: Bildbreite<br>`height`: Bildhöhe<br>`logicalWidth`: Canvas-Breite | – | – |

## `StudioThemePipetteTool.Result`

```text
static final record StudioThemePipetteTool.Result
```

Messung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `background` | `String` | Farbe des Pixels als `#rrggbb` |
| `text` | `String` | Textfarbe |
| `ratio` | `double` | Kontrastverhältnis |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(String background, String text, double ratio)` | – | `background`<br>`text`<br>`ratio` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean aa()` | WCAG AA. | – | bestanden | – |
| `boolean aaa()` | WCAG AAA. | – | bestanden | – |
| `String message()` | Zeile für die Anzeige. | – | Text | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String background()` | – | – | – | – |
| `String text()` | – | – | – | – |
| `double ratio()` | – | – | – | – |

## `StyledSubtitleRenderer`

```text
final class StyledSubtitleRenderer
```

Layout und Darstellung gestalteter ASS/SSA- und TTML-Untertitel (`#2046`). `layout(SubtitleTrack, long, int, int)` löst zu einem Zeitpunkt alle aktiven Ereignisse in ganzzahlige Pixelrechtecke auf: Skalierung von der Skriptauflösung auf die Zielauflösung (Schrift und Vertikales mit `H/PlayResY`, Horizontales mit `W/PlayResX`), Ausrichtung `\an1..9`, feste Positionen (`\pos`, `\move`), Ränder, Umbruch an Leerzeichen, Karaoke (`\k`, `\kf`, `\ko`), `\t`-Farbverläufe, Vier-Ecken-Verläufe (`\1vc`), Ein-/Ausblenden und Kollisionsvermeidung wie in libass: Ereignisse ohne feste Position weichen in derselben Ebene bereits platzierten Blöcken in Ausrichtungsrichtung aus (unten: nach oben, sonst nach unten), Ereignisse mit `\pos` bleiben exakt an ihrer Position und dürfen überlappen. Der Zeitpunkt ist rein funktional, es gibt keinen verborgenen Zustand. `rasterize(Frame)` zeichnet die Zellen deterministisch in einen `0xAARRGGBB`-Puffer (Schatten, Kontur, Füllung je Ereignis; Quelle-über-Ziel in Ganzzahlarithmetik) und ist die Grundlage der pixelgenauen Konformitätstests; `draw` zeichnet dasselbe Ergebnis mit Engine-Schrift. Nicht umgesetzt: Glyph-Konturen/Weichzeichnung (`\blur`), `\clip`, Rotationen, `BorderStyle=3` und das ausgleichende Umbruchverfahren von `WrapStyle=0` (es wird gierig umgebrochen).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StyledSubtitleRenderer()` | Erzeugt einen Renderer mit `MonospaceMetrics`. | – | – |
| `StyledSubtitleRenderer(StyledSubtitleRenderer.TextMetrics metrics)` | Erzeugt einen Renderer mit eigener Metrik. | `metrics`: Textmessung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `StyledSubtitleRenderer.Frame layout(SubtitleTrack track, long timeMs, int width, int height)` | Löst alle zum Zeitpunkt aktiven Ereignisse in Pixelgeometrie auf. | `track`: Spur<br>`timeMs`: Zeitpunkt in Millisekunden<br>`width`: Zielbreite in Pixeln<br>`height`: Zielhöhe in Pixeln | Frame mit Zeilen in Zeichenreihenfolge | – |
| `int[] rasterize(StyledSubtitleRenderer.Frame frame)` | Zeichnet einen Frame deterministisch in einen Puffer: je Ereignis Schatten, Kontur, Füllung (Zellrechtecke der Textstücke; Kontur = Rechteck um `outlinePx` erweitert, Schatten = Kontur um `shadowPx` versetzt). Quelle-über-Ziel in Ganzzahlarithmetik, Ebenen und Dateireihenfolge wie in `Frame`. | `frame`: Frame | `width * height` Pixel als `0xAARRGGBB` (nicht vormultipliziert, Start transparent) | – |
| `void draw(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, StyledSubtitleRenderer.Frame frame)` | Zeichnet einen Frame mit der Engine-Schrift: Schatten, Kontur (acht Versätze) und Füllung je Textstück, Karaoke-Teilfüllung per Scissor. | `pipeline`: 2D-Pipeline<br>`fontManager`: Schriften (kopflos `null`)<br>`textureManager`: Texturen<br>`frame`: Frame aus `layout` | – | – |

## `StyledSubtitleRenderer.EngineTextMetrics`

```text
static final class StyledSubtitleRenderer.EngineTextMetrics implements StyledSubtitleRenderer.TextMetrics
```

Metrik der Engine-Schrift (Kopfloser Rückfall inklusive).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EngineTextMetrics()` | Erzeugt die Engine-Metrik. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float advance(String text, float sizePx, boolean bold, boolean italic)` | – | `text`<br>`sizePx`<br>`bold`<br>`italic` | – | – |
| `float lineHeight(float sizePx)` | – | `sizePx` | – | – |

## `StyledSubtitleRenderer.Frame`

```text
static final record StyledSubtitleRenderer.Frame
```

Ergebnis eines Layoutlaufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Zielbreite in Pixeln |
| `height` | `int` | Zielhöhe in Pixeln |
| `lines` | `List<StyledSubtitleRenderer.LineItem>` | Zeilen in Zeichenreihenfolge (Ebene, dann Dateireihenfolge) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Frame(int width, int height, List<StyledSubtitleRenderer.LineItem> lines)` | Kopiert die Liste defensiv. | `width`: Zielbreite<br>`height`: Zielhöhe<br>`lines`: Zeilen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `List<StyledSubtitleRenderer.LineItem> lines()` | – | – | – | – |

## `StyledSubtitleRenderer.LineItem`

```text
static final record StyledSubtitleRenderer.LineItem
```

Eine gesetzte Zeile.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `cueIndex` | `int` | Index des Ereignisses in `SubtitleTrack#cues()` |
| `layer` | `int` | Ebene |
| `x` | `int` | linke Kante |
| `y` | `int` | obere Kante |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |
| `runs` | `List<StyledSubtitleRenderer.RunItem>` | Textstücke von links nach rechts |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LineItem(int cueIndex, int layer, int x, int y, int width, int height, List<StyledSubtitleRenderer.RunItem> runs)` | Kopiert die Liste defensiv. | `cueIndex`: Ereignisindex<br>`layer`: Ebene<br>`x`: linke Kante<br>`y`: obere Kante<br>`width`: Breite<br>`height`: Höhe<br>`runs`: Textstücke | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String text()` | Liefert den zusammengesetzten Zeilentext. | – | Text der Stücke | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int cueIndex()` | – | – | – | – |
| `int layer()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `List<StyledSubtitleRenderer.RunItem> runs()` | – | – | – | – |

## `StyledSubtitleRenderer.MonospaceMetrics`

```text
static final class StyledSubtitleRenderer.MonospaceMetrics implements StyledSubtitleRenderer.TextMetrics
```

Deterministische Metrik: Breite `0,5 em` je Zeichen, Zeilenhöhe `1 em`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MonospaceMetrics()` | Erzeugt die Standardmetrik. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float advance(String text, float sizePx, boolean bold, boolean italic)` | – | `text`<br>`sizePx`<br>`bold`<br>`italic` | – | – |
| `float lineHeight(float sizePx)` | – | `sizePx` | – | – |

## `StyledSubtitleRenderer.RunItem`

```text
static final record StyledSubtitleRenderer.RunItem
```

Ein Textstück mit Pixelgeometrie.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `text` | `String` | Text |
| `x` | `int` | linke Kante |
| `y` | `int` | obere Kante |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |
| `fill` | `int` | Füllfarbe (ARGB) |
| `secondary` | `int` | Farbe des noch nicht gefüllten Karaoke-Anteils |
| `outlineColor` | `int` | Konturfarbe |
| `shadowColor` | `int` | Schattenfarbe |
| `outlinePx` | `int` | Konturbreite in Pixeln |
| `shadowPx` | `int` | Schattenversatz in Pixeln |
| `filledWidth` | `int` | Breite des mit `fill` gefüllten Anteils von links (`0..width`) |
| `gradient` | `int[]` | Vier-Ecken-Verlauf der Füllung oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RunItem(String text, int x, int y, int width, int height, int fill, int secondary, int outlineColor, int shadowColor, int outlinePx, int shadowPx, int filledWidth, int[] gradient)` | Kopiert den Verlauf defensiv. | `text`: Text<br>`x`: linke Kante<br>`y`: obere Kante<br>`width`: Breite<br>`height`: Höhe<br>`fill`: Füllfarbe<br>`secondary`: Sekundärfarbe<br>`outlineColor`: Konturfarbe<br>`shadowColor`: Schattenfarbe<br>`outlinePx`: Konturbreite<br>`shadowPx`: Schattenversatz<br>`filledWidth`: gefüllte Breite<br>`gradient`: Verlauf oder `null` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String text()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `int fill()` | – | – | – | – |
| `int secondary()` | – | – | – | – |
| `int outlineColor()` | – | – | – | – |
| `int shadowColor()` | – | – | – | – |
| `int outlinePx()` | – | – | – | – |
| `int shadowPx()` | – | – | – | – |
| `int filledWidth()` | – | – | – | – |
| `int[] gradient()` | – | – | – | – |

## `StyledSubtitleRenderer.TextMetrics`

```text
static interface StyledSubtitleRenderer.TextMetrics
```

Textmessung; austauschbar, damit Tests und Engine dieselbe Geometrie ableiten können.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float advance(String text, float sizePx, boolean bold, boolean italic)` | Liefert die Breite eines Textes. | `text`: Text<br>`sizePx`: Schriftgröße in Pixeln<br>`bold`: fett<br>`italic`: kursiv | Breite in Pixeln | – |
| `float lineHeight(float sizePx)` | Liefert die Zeilenhöhe. | `sizePx`: Schriftgröße in Pixeln | Höhe in Pixeln | – |

## `SubtitleTrack`

```text
final record SubtitleTrack
```

Format-neutrales Datenmodell gestalteter Untertitel (`#2046`): Ergebnis von `AssSubtitleParser` (ASS/SSA) und `TtmlSubtitleParser` (TTML), Eingabe für `StyledSubtitleRenderer`. Alle Längen sind in den Koordinaten der Skriptauflösung (`playResX()` x `playResY()`); Farben sind `0xAARRGGBB` (Alpha `255` = deckend, also bereits in die übliche Richtung gewandelt; ASS speichert die Transparenz invertiert).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `playResX` | `int` | Breite der Skriptauflösung |
| `playResY` | `int` | Höhe der Skriptauflösung |
| `scaledBorderAndShadow` | `boolean` | `true`: Kontur und Schatten skalieren mit der Zielauflösung |
| `wrapStyle` | `int` | ASS-`WrapStyle` (`0..3`; `2` = kein automatischer Umbruch) |
| `styles` | `Map<String, SubtitleTrack.Style>` | benannte Stile |
| `cues` | `List<SubtitleTrack.Cue>` | Ereignisse in Dateireihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SubtitleTrack(int playResX, int playResY, boolean scaledBorderAndShadow, int wrapStyle, Map<String, SubtitleTrack.Style> styles, List<SubtitleTrack.Cue> cues)` | Kopiert die Collections defensiv. | `playResX`: Breite der Skriptauflösung<br>`playResY`: Höhe der Skriptauflösung<br>`scaledBorderAndShadow`: Kontur-/Schatten-Skalierung<br>`wrapStyle`: Umbruchstil<br>`styles`: Stile<br>`cues`: Ereignisse | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int playResX()` | – | – | – | – |
| `int playResY()` | – | – | – | – |
| `boolean scaledBorderAndShadow()` | – | – | – | – |
| `int wrapStyle()` | – | – | – | – |
| `Map<String, SubtitleTrack.Style> styles()` | – | – | – | – |
| `List<SubtitleTrack.Cue> cues()` | – | – | – | – |

## `SubtitleTrack.Cue`

```text
static final record SubtitleTrack.Cue
```

Ein Untertitel-Ereignis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `layer` | `int` | Ebene (höhere Ebenen liegen oben) |
| `startMs` | `long` | Beginn in Millisekunden |
| `endMs` | `long` | Ende in Millisekunden (ausschließlich) |
| `styleName` | `String` | Stilname |
| `alignment` | `int` | Ziffernblock-Ausrichtung `1..9` |
| `marginL` | `int` | linker Rand in Skript-Pixeln |
| `marginR` | `int` | rechter Rand in Skript-Pixeln |
| `marginV` | `int` | vertikaler Rand in Skript-Pixeln |
| `posX` | `Float` | feste X-Position (`\pos`) oder `null` |
| `posY` | `Float` | feste Y-Position oder `null` |
| `move` | `SubtitleTrack.Move` | Bewegung oder `null` |
| `fadeInMs` | `long` | Einblenddauer |
| `fadeOutMs` | `long` | Ausblenddauer |
| `wrapWidth` | `float` | Umbruchbreite in Skript-Pixeln bei fester Position oder `0` (Ränder gelten) |
| `lines` | `List<List<SubtitleTrack.Span>>` | Zeilen (`\N`) mit ihren Spans |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Cue(int layer, long startMs, long endMs, String styleName, int alignment, int marginL, int marginR, int marginV, Float posX, Float posY, SubtitleTrack.Move move, long fadeInMs, long fadeOutMs, float wrapWidth, List<List<SubtitleTrack.Span>> lines)` | Kopiert die Zeilenlisten defensiv. | `layer`: Ebene<br>`startMs`: Beginn<br>`endMs`: Ende<br>`styleName`: Stilname<br>`alignment`: Ausrichtung<br>`marginL`: linker Rand<br>`marginR`: rechter Rand<br>`marginV`: vertikaler Rand<br>`posX`: feste X-Position<br>`posY`: feste Y-Position<br>`move`: Bewegung<br>`fadeInMs`: Einblenddauer<br>`fadeOutMs`: Ausblenddauer<br>`wrapWidth`: Umbruchbreite<br>`lines`: Zeilen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isPositioned()` | Liefert, ob das Ereignis eine feste Position trägt (`\pos` oder `\move`) und deshalb keiner Kollisionsvermeidung unterliegt. | – | `true` bei fester Position | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int layer()` | – | – | – | – |
| `long startMs()` | – | – | – | – |
| `long endMs()` | – | – | – | – |
| `String styleName()` | – | – | – | – |
| `int alignment()` | – | – | – | – |
| `int marginL()` | – | – | – | – |
| `int marginR()` | – | – | – | – |
| `int marginV()` | – | – | – | – |
| `Float posX()` | – | – | – | – |
| `Float posY()` | – | – | – | – |
| `SubtitleTrack.Move move()` | – | – | – | – |
| `long fadeInMs()` | – | – | – | – |
| `long fadeOutMs()` | – | – | – | – |
| `float wrapWidth()` | – | – | – | – |
| `List<List<SubtitleTrack.Span>> lines()` | – | – | – | – |

## `SubtitleTrack.KaraokeKind`

```text
static final enum SubtitleTrack.KaraokeKind
```

Karaoke-Art einer Silbe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Kein Karaoke. |
| `K` | `\k`: Silbe springt zu Beginn auf die Füllfarbe. |
| `KF` | `\kf`/`\K`: Füllfarbe läuft während der Silbe von links nach rechts durch. |
| `KO` | `\ko`: wie `\k`, aber die Kontur erscheint erst zu Beginn der Silbe. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SubtitleTrack.KaraokeKind[] values()` | – | – | – | – |
| `static SubtitleTrack.KaraokeKind valueOf(String name)` | – | `name` | – | – |
