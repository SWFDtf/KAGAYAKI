# `de.swfdtf.ui`: AboutScreen bis CreditsScreen.CreditSection

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `AboutScreen`

```text
class AboutScreen extends Screen
```

Built-in Dark-Slate About screen (`Z = 400`, modal) displaying project title, version, author, `EngineAPI#ENGINE_VERSION`, render backend, graphics dimension (2D or 3D, derived from the project), and open-source library license attributions.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"about"` | Canonical screen registry name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AboutScreen(ScriptSession session, ScreenManager screenManager)` | Creates an `AboutScreen` bound to `session` and `screenManager`. | `session`: active script session<br>`screenManager`: UI screen manager (nullable) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onShow()` | – | – | – | – |
| `void refreshInfo()` | Refreshes displayed metadata from `ProjectDescriptor`, `EngineAPI`, and the loaded project. | – | – | – |
| `TextWidget getProjectTitleValue()` | Returns the project title widget. | – | title widget | – |
| `TextWidget getProjectVersionValue()` | Returns the project version widget. | – | version widget | – |
| `TextWidget getAuthorValue()` | Returns the author widget. | – | author widget | – |
| `TextWidget getEngineVersionValue()` | Returns the engine version widget. | – | engine version widget | – |
| `TextWidget getBackendValue()` | Returns the render backend widget. | – | backend widget | – |
| `TextWidget getRenderModeValue()` | Returns the active render mode widget. | – | render mode widget | – |
| `TextWidget getLicenseSummary()` | Returns the license summary widget. | – | license summary widget | – |

## `AccessibilityBackend`

```text
interface AccessibilityBackend
```

SPI für eine native Barrierefreiheits-Schnittstelle (`#1827`): NSAccessibility (VoiceOver/macOS), UI Automation (NVDA/Narrator/Windows) oder AT-SPI2 (Orca/Linux). `PlatformAccessibilityBridge` ruft die Methoden mit bereits berechneten Baum-Differenzen auf dem UI-Thread auf.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String platform()` | Liefert den Plattformnamen. | – | z. B. `"macos"` | – |
| `void nodeCreated(AccessibilityNode node)` | Ein Knoten ist neu im Baum (Eltern werden vor Kindern gemeldet). | `node`: Knoten | – | – |
| `void nodeUpdated(AccessibilityNode before, AccessibilityNode after)` | Ein Knoten hat sich geändert. | `before`: alter Zustand<br>`after`: neuer Zustand | – | – |
| `void nodeRemoved(int id)` | Ein Knoten wurde entfernt (Kinder vor Eltern). | `id`: ID | – | – |
| `void focusChanged(AccessibilityNode node)` | Der Tastaturfokus wechselte. | `node`: neu fokussierter Knoten | – | – |
| `void announce(int sourceId, String text, PlatformAccessibilityBridge.Politeness politeness)` | Sprachansage (Live-Region oder explizite Ansage). | `sourceId`: ID des auslösenden Knotens oder `-1`<br>`text`: anzusagender Text<br>`politeness`: Dringlichkeit | – | – |

## `AccessibilityInspectorScreen`

```text
class AccessibilityInspectorScreen extends Screen
```

Barrierefreiheits-Inspektor als Overlay (`#1342`): zeichnet Fokus-Reihenfolge samt Pfeilen und Screenreader-Beschreibungen und markiert die Befunde von `UiAccessibilityAuditRunner` rot auf dem Canvas.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"a11y_inspector"` | Screen-Name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AccessibilityInspectorScreen(ScreenManager screens)` | Erzeugt den Inspektor. | `screens`: zu prüfende Screen-Verwaltung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void refresh()` | Prüft alle sichtbaren Screens neu. | – | – | – |
| `List<AccessibilityInspectorScreen.Marker> markers()` | Liefert die aktuellen Markierungen. | – | Markierungen | – |
| `List<AccessibilityInspectorScreen.FocusStop> focusOrder()` | Liefert die Tab-Reihenfolge. | – | Stationen | – |
| `void update(double dt)` | – | `dt` | – | – |

## `AccessibilityInspectorScreen.FocusStop`

```text
static final record AccessibilityInspectorScreen.FocusStop
```

Station der Tab-Reihenfolge.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `bounds` | `Rect2f` | Rechteck |
| `description` | `String` | Screenreader-Text |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FocusStop(Rect2f bounds, String description)` | – | `bounds`<br>`description` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Rect2f bounds()` | – | – | – | – |
| `String description()` | – | – | – | – |

## `AccessibilityInspectorScreen.Marker`

```text
static final record AccessibilityInspectorScreen.Marker
```

Markierung eines Befunds.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `bounds` | `Rect2f` | Rechteck des Widgets |
| `finding` | `UiAccessibilityAuditRunner.Finding` | Befund |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Marker(Rect2f bounds, UiAccessibilityAuditRunner.Finding finding)` | – | `bounds`<br>`finding` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Rect2f bounds()` | – | – | – | – |
| `UiAccessibilityAuditRunner.Finding finding()` | – | – | – | – |

## `AccessibilityNode`

```text
final record AccessibilityNode
```

Unveränderlicher Schnappschuss eines Knotens im Accessibility-Tree (`#1827`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | sitzungsweit stabile ID |
| `parentId` | `int` | ID des Elternknotens (`-1` für Fenster) |
| `role` | `AccessibilityRole` | Rolle |
| `name` | `String` | zugänglicher Name (Beschriftung) |
| `value` | `String` | Wert als Text (Slider, Eingabe, Checkbox `"1"`/`"0"`, sonst leer) |
| `focused` | `boolean` | fokussiert |
| `enabled` | `boolean` | aktiv |
| `bounds` | `Rect2f` | Bildschirmrechteck in logischen Pixeln |
| `liveRegion` | `PlatformAccessibilityBridge.Politeness` | Live-Region-Höflichkeit oder `null` |
| `childIds` | `List<Integer>` | IDs der Kinder in Dokumentreihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AccessibilityNode(int id, int parentId, AccessibilityRole role, String name, String value, boolean focused, boolean enabled, Rect2f bounds, PlatformAccessibilityBridge.Politeness liveRegion, List<Integer> childIds)` | Validiert Pflichtfelder und kopiert die Kinderliste. | `id`<br>`parentId`<br>`role`<br>`name`<br>`value`<br>`focused`<br>`enabled`<br>`bounds`<br>`liveRegion`<br>`childIds` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |
| `int parentId()` | – | – | – | – |
| `AccessibilityRole role()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `String value()` | – | – | – | – |
| `boolean focused()` | – | – | – | – |
| `boolean enabled()` | – | – | – | – |
| `Rect2f bounds()` | – | – | – | – |
| `PlatformAccessibilityBridge.Politeness liveRegion()` | – | – | – | – |
| `List<Integer> childIds()` | – | – | – | – |

## `AccessibilityRole`

```text
final enum AccessibilityRole
```

Plattformneutrale Barrierefreiheits-Rolle eines `UiNode` (`#1827`); die Backends von `NativeAccessibilityBackends` übersetzen sie in `AXRole`, UIA-`ControlType` bzw. AT-SPI-Rollen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WINDOW` | Fenster bzw. Screen. |
| `GROUP` | Gruppierender Container. |
| `BUTTON` | Schaltfläche. |
| `CHECKBOX` | Ankreuzfeld oder Kippschalter. |
| `SLIDER` | Schieberegler. |
| `TEXT_FIELD` | Texteingabefeld. |
| `STATIC_TEXT` | Statischer Text. |
| `PROGRESS` | Fortschrittsanzeige. |
| `LIST` | Auswahlliste. |
| `LIST_ITEM` | Listeneintrag. |
| `COMBO_BOX` | Aufklappliste. |
| `TAB_LIST` | Reiter-Container. |
| `IMAGE` | Bild bzw. Bildschaltfläche ohne Text. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AccessibilityRole[] values()` | – | – | – | – |
| `static AccessibilityRole valueOf(String name)` | – | `name` | – | – |

## `AccessibleTableNavigator`

```text
final class AccessibleTableNavigator
```

Pfeilnavigation durch Tabellenzellen mit Zeilen- und Spaltenkopf für Screenreader (`#1940`). Wird an ein `DataTableWidget` gebunden; dessen Zellen erscheinen dann auch im Accessibility-Tree.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AccessibleTableNavigator(DataTableWidget table, String tableName, Consumer<String> announcer)` | Bindet den Navigator an eine Tabelle. | `table`: Tabelle<br>`tableName`: Name, z. B. `Inventar`<br>`announcer`: Sprachausgabe, z. B. `bridge.announce` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String describe(int viewRow, int col)` | Vollständiger Header-Pfad samt Wert einer Zelle. | `viewRow`: Zeile der Anzeige ab 0<br>`col`: Spalte ab 0 | z. B. `Inventar, Reihe 3, Gewicht: 2 kg` | – |
| `int row()` | Liefert die aktive Zeile. | – | Zeile ab 0 | – |
| `int column()` | Liefert die aktive Spalte. | – | Spalte ab 0 | – |

## `AccordionGroupWidget`

```text
class AccordionGroupWidget extends UiNode
```

Akkordeon (`#1896`) mit gefederter Höhe, Einzel- oder Mehrfach-Offen-Modus und drehendem Chevron. Offene Inhalte sind sofort fokussierbar, geschlossene nie.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `HEADER_HEIGHT` | `float` | `36.0` | Höhe einer Kopfzeile. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AccordionGroupWidget(boolean single)` | Erzeugt ein Akkordeon. | `single`: `true`: höchstens eine Sektion offen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int addSection(String title, UiNode content)` | Fügt eine Sektion an. | `title`: Kopfzeile<br>`content`: Inhalt mit bevorzugter Höhe | Index | – |
| `boolean isExpanded(int index)` | Ob eine Sektion offen ist. | `index`: Sektion | Zustand | – |
| `void setExpanded(int index, boolean expanded)` | Öffnet oder schließt eine Sektion; die Animation startet beim angezeigten Wert. | `index`: Sektion<br>`expanded`: Zielzustand | – | – |
| `UiNode header(int index)` | Fokussierbare Kopfzeile. | `index`: Sektion | Knoten | – |
| `float progress(int index)` | Sichtbarer Anteil der Sektion. | `index`: Sektion | 0..1 | – |
| `float chevronDegrees(int index)` | Drehwinkel des Chevrons. | `index`: Sektion | 0 (zu) bis 90 Grad (offen) | – |
| `void setReduceMotion(boolean reduce)` | Bewegung reduzieren. | `reduce`: Schalter | – | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |
| `void update(double dt)` | – | `dt` | – | – |

## `AchievementsScreen`

```text
class AchievementsScreen extends Screen
```

Built-in Dark-Slate Achievements screen (`Z = 400`, modal) displaying unlocked, locked, and masked hidden achievements from `AchievementManager`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"achievements"` | Canonical screen registry name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AchievementsScreen(ScriptSession session, ScreenManager screenManager)` | Creates an `AchievementsScreen` bound to `session` and `screenManager`. | `session`: active script session<br>`screenManager`: UI screen manager | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onShow()` | – | – | – | – |
| `void refreshAchievements()` | Reloads achievement definitions and unlock status from `AchievementManager`. | – | – | – |
| `List<AchievementsScreen.AchievementRowView> getRows()` | Returns the rendered achievement row views. | – | immutable list of achievement rows | – |
| `TextWidget getSummaryLabel()` | Returns the unlocked count summary label. | – | summary label | – |
| `Bar getProgressBar()` | Returns the overall achievement completion progress bar. | – | progress bar | – |

## `AchievementsScreen.AchievementRowView`

```text
static final record AchievementsScreen.AchievementRowView
```

View representation of a single achievement row.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `definition` | `AchievementManager.AchievementDef` | backing achievement definition |
| `unlocked` | `boolean` | whether the achievement is unlocked |
| `titleLabel` | `TextWidget` | title text widget |
| `descriptionLabel` | `TextWidget` | description text widget |
| `statusLabel` | `TextWidget` | status badge text widget |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AchievementRowView(AchievementManager.AchievementDef definition, boolean unlocked, TextWidget titleLabel, TextWidget descriptionLabel, TextWidget statusLabel)` | – | `definition`<br>`unlocked`<br>`titleLabel`<br>`descriptionLabel`<br>`statusLabel` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `AchievementManager.AchievementDef definition()` | – | – | – | – |
| `boolean unlocked()` | – | – | – | – |
| `TextWidget titleLabel()` | – | – | – | – |
| `TextWidget descriptionLabel()` | – | – | – | – |
| `TextWidget statusLabel()` | – | – | – | – |

## `ActionableSnackbarQueue`

```text
class ActionableSnackbarQueue extends Screen
```

Snackbar-Warteschlange (`#1894`) mit Aktionsknopf, Ablaufzeit, Pause bei Hover und Wegwischen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"actionable_snackbar"` | Screen-Name. |
| `WIDTH` | `float` | `520.0` | Kartenbreite. |
| `HEIGHT` | `float` | `56.0` | Kartenhöhe. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ActionableSnackbarQueue()` | Erzeugt die leere Warteschlange. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void push(ActionableSnackbarQueue.Snackbar snackbar)` | Reiht eine Meldung ein. | `snackbar`: Meldung | – | – |
| `ActionableSnackbarQueue.Snackbar active()` | Sichtbare Meldung. | – | Meldung oder `null` | – |
| `double remainingSeconds()` | Restzeit der sichtbaren Meldung. | – | Sekunden | – |
| `TextButton actionButton()` | Aktionsknopf der sichtbaren Meldung. | – | Knopf | – |
| `UiNode card()` | Die Snackbar-Karte. | – | Karte | – |
| `void setReduceMotion(boolean reduce)` | Bewegung reduzieren: Wegwischen entfernt ohne Flug. | `reduce`: Schalter | – | – |
| `void layout(float logicalWidth, float logicalHeight)` | – | `logicalWidth`<br>`logicalHeight` | – | – |
| `void update(double dt)` | – | `dt` | – | – |

## `ActionableSnackbarQueue.Snackbar`

```text
static final record ActionableSnackbarQueue.Snackbar
```

Eine Meldung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `message` | `String` | Text |
| `actionLabel` | `String` | Beschriftung des Knopfs |
| `action` | `Runnable` | Rückruf |
| `seconds` | `double` | Anzeigedauer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Snackbar(String message, String actionLabel, Runnable action, double seconds)` | Prüft die Werte. | `message`<br>`actionLabel`<br>`action`<br>`seconds` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String message()` | – | – | – | – |
| `String actionLabel()` | – | – | – | – |
| `Runnable action()` | – | – | – | – |
| `double seconds()` | – | – | – | – |

## `ActionGlyphResolver`

```text
final class ActionGlyphResolver
```

Kontextsensitive Auflösung von Eingabe-Prompt-Symbolen (`#2442`). Der Resolver kennt das zuletzt benutzte Eingabegerät (`DeviceFamily`) und den aktiven `InputActionStack` (oberster Kontext gewinnt). `resolve(String)` liefert für eine Aktion das Symbol der Steuerung, die im aktiven Action-Set zum Gerät passt, z. B. `[A]` (Xbox), `[R2]` (PlayStation-Trigger), `[L4]` (Steam-Deck-Griff), `[Touch]` oder `[Hold Space]` (Steuer-ID mit Präfix `hold:`). `expand(String, boolean)` ersetzt die Tags `{action:interact}` in `.vjava`-Textboxen; `TextWidget` baut seinen Text neu, sobald sich `revision()` ändert (spätestens im nächsten Frame). Steuer-IDs: `key:<glfw>`, `mouse:<n>`, `pad:<glfwButton>`, `pad:l4|r4|l5|r5`, `axis:<glfwAxis>`, `touch:<geste>`, optional mit `hold:`-Präfix. Jedes Symbol trägt eine Atlas-ID (`Glyph#atlasId()`) für ein MSDF-Icon-Atlas; solange kein Icon-Atlas existiert, wird die Beschriftung als Text gezeichnet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ActionGlyphResolver()` | Erzeugt einen Resolver ohne Action-Set (nur Tastatur-Fallback über `setKeybindings`). | – | – |
| `ActionGlyphResolver(InputActionStack stack)` | Erzeugt einen Resolver über einem Action-Set-Stapel. | `stack`: Stapel der aktiven Action-Sets | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ActionGlyphResolver setActionStack(InputActionStack newStack)` | Ersetzt den Action-Set-Stapel. | `newStack`: Stapel | `this` | – |
| `InputActionStack actionStack()` | Liefert den Action-Set-Stapel. | – | Stapel | – |
| `ActionGlyphResolver setKeybindings(KeybindingRemapper remapper)` | Setzt die Tastaturbelegung als Rückfall für Aktionen ohne Eintrag im Action-Set. | `remapper`: Belegung oder `null` | `this` | – |
| `ActionGlyphResolver.DeviceFamily activeDevice()` | Liefert das zuletzt benutzte Gerät. | – | Gerätefamilie | – |
| `int revision()` | Liefert den Änderungszähler; er steigt bei Gerätewechsel, Controller-Typwechsel und Action-Set-Wechsel. | – | Zähler | – |
| `void noteKeyboardMouse()` | Meldet Tastatur- oder Mausbenutzung. | – | – | – |
| `void noteTouch()` | Meldet Touch-Benutzung. | – | – | – |
| `void noteGamepad()` | Meldet Gamepad-Benutzung (Typ laut `setGamepadStyle`). | – | – | – |
| `void setGamepadStyle(InputDeviceAndAccessibilityServices.ControllerGlyphStyle style)` | Legt den Typ des angeschlossenen Controllers fest (z. B. aus `GamepadDeviceProfiles.detectGlyphStyle`); ist gerade ein Gamepad aktiv, wechselt es mit. | `style`: Stil | – | – |
| `void setGamepadName(String name)` | Erkennt die Controller-Familie am Gerätenamen (GLFW `glfwGetGamepadName`), auch Steam Deck. | `name`: Gerätename oder `null` | – | – |
| `void setGamepadFamily(ActionGlyphResolver.DeviceFamily family)` | Legt die Controller-Familie direkt fest (auch `DeviceFamily#STEAM_DECK`). | `family`: Gamepad-Familie | – | – |
| `void observe(InputManager input)` | Wertet einen Frame des `InputManager` aus: Tastendruck, Mausklick oder -bewegung wechseln auf Tastatur/Maus, Gamepad-Taste oder Stick-Ausschlag auf das Gamepad; danach wird der Action-Set-Stapel auf Änderungen geprüft. | `input`: Eingabe des aktuellen Frames | – | – |
| `void refresh()` | Prüft den Action-Set-Stapel auf Änderungen (Aktivierung/Deaktivierung von Sets und Layern). | – | – | – |
| `Optional<ActionGlyphResolver.Glyph> resolve(String action)` | Löst eine Aktion für das zuletzt benutzte Gerät auf. | `action`: Aktionsname, z. B. `interact` | Symbol, leer wenn keine passende Steuerung gebunden ist | – |
| `static Optional<ActionGlyphResolver.Glyph> glyphFor(String action, String control, ActionGlyphResolver.DeviceFamily family)` | Liefert das Symbol einer Steuer-ID für eine Gerätefamilie, sofern sie zu dieser Familie gehört. | `action`: Aktionsname<br>`control`: Steuer-ID<br>`family`: Gerätefamilie | Symbol oder leer, wenn die Steuerung nicht zur Familie passt oder unbekannt ist | – |
| `String expand(String text, boolean escapeBrackets)` | Ersetzt alle `{action:name}`-Tags eines Textes durch das aktuelle Symbol; unaufgelöste Aktionen erscheinen als `[name]`. | `text`: Text mit Tags<br>`escapeBrackets`: `true` schützt die öffnende Klammer für den `TextTagParser` (`[[A]`) | Text mit Symbolen | – |
| `static boolean containsTag(String text)` | Liefert, ob ein Text `{action:…}`-Tags enthält. | `text`: Text | `true` bei mindestens einem Tag | – |

## `ActionGlyphResolver.DeviceFamily`

```text
static final enum ActionGlyphResolver.DeviceFamily
```

Gerätefamilie des zuletzt benutzten Eingabegeräts.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `KEYBOARD_MOUSE` | Tastatur und Maus. |
| `XBOX` | Xbox-Controller. |
| `PLAYSTATION` | PlayStation-Controller (DualShock/DualSense). |
| `NINTENDO` | Nintendo-Controller. |
| `STEAM_DECK` | Steam Deck (Rückgriffe L4/L5/R4/R5). |
| `GENERIC_PAD` | Sonstiges Gamepad. |
| `TOUCH` | Touchscreen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ActionGlyphResolver.DeviceFamily[] values()` | – | – | – | – |
| `static ActionGlyphResolver.DeviceFamily valueOf(String name)` | – | `name` | – | – |
| `boolean isGamepad()` | Liefert, ob die Familie ein Gamepad ist. | – | `true` bei Gamepad-Familien | – |

## `ActionGlyphResolver.Glyph`

```text
static final record ActionGlyphResolver.Glyph
```

Aufgelöstes Symbol.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `action` | `String` | Aktionsname |
| `control` | `String` | Steuer-ID, aus der das Symbol stammt |
| `family` | `ActionGlyphResolver.DeviceFamily` | Gerätefamilie des Symbols |
| `label` | `String` | Beschriftung ohne Klammern, z. B. `Hold Space` |
| `hold` | `boolean` | `true` bei Halten-Steuerung |
| `atlasId` | `String` | Schlüssel im MSDF-Icon-Atlas |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Glyph(String action, String control, ActionGlyphResolver.DeviceFamily family, String label, boolean hold, String atlasId)` | – | `action`<br>`control`<br>`family`<br>`label`<br>`hold`<br>`atlasId` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String tag()` | Liefert das Inline-Tag. | – | `"[" + label + "]"` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String action()` | – | – | – | – |
| `String control()` | – | – | – | – |
| `ActionGlyphResolver.DeviceFamily family()` | – | – | – | – |
| `String label()` | – | – | – | – |
| `boolean hold()` | – | – | – | – |
| `String atlasId()` | – | – | – | – |

## `ActionPromptOverlayScreen`

```text
class ActionPromptOverlayScreen extends Screen
```

Non-modal floating world-interaction prompt badge (`Z = Z_SCREENS + 30`) displaying dynamic keybinding hints such as `"[E] Untersuchen"` near interactive WASD objects.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"action_prompt"` | Canonical screen registry name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ActionPromptOverlayScreen()` | Creates an initially hidden `ActionPromptOverlayScreen`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void updatePrompt(boolean visible, float anchorX, float anchorY, String keyLabel, String actionLabel)` | Updates visibility, screen position, and keybinding label of the world interaction badge. | `visible`: `true` to show the badge, `false` to hide it<br>`anchorX`: world/stage X coordinate near the interactive object<br>`anchorY`: world/stage Y coordinate near the interactive object<br>`keyLabel`: formatted key label from `KeybindingRemapper` (e.g., `"E"`)<br>`actionLabel`: human-readable interaction verb (e.g., `"Untersuchen"`) | – | – |
| `TextWidget getPromptText()` | Returns the badge label widget displaying `"[Key] Action"`. | – | prompt label widget | – |

## `AdaptiveHudVisibilityController`

```text
final class AdaptiveHudVisibilityController
```

Blendet unbenutzte HUD-Elemente bei Inaktivität und in Dialogen auf eine Rest-Deckkraft ab (`#1939`). Ein Schadensereignis oder eine zugeordnete Taste blendet nur das betroffene Element in `{@value #FADE_IN_SECONDS}` s wieder ein.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FADE_IN_SECONDS` | `double` | `0.1` | Dauer des Einblendens in Sekunden (unter den geforderten 0,12 s auch bei 30 fps). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AdaptiveHudVisibilityController(float restOpacity, double idleSeconds)` | Erzeugt den Controller. | `restOpacity`: Deckkraft im Ruhezustand in `[0, 1]`<br>`idleSeconds`: Zeit ohne Ereignis bis zum Abblenden | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AdaptiveHudVisibilityController register(String id, UiNode node, int... glfwKeys)` | Verwaltet ein Element, zunächst abgeblendet. | `id`: Kennung<br>`node`: HUD-Element<br>`glfwKeys`: Tasten, die es einblenden | dieser Controller | – |
| `AdaptiveHudVisibilityController attach(ScreenManager manager, Screen screen)` | Hängt den Controller an Frame-Schleife und Tastatur. | `manager`: Screen-Stapel<br>`screen`: HUD-Screen | dieser Controller | – |
| `void notifyDamage(String id)` | Meldet Schaden oder Benutzung. | `id`: Kennung | – | – |
| `void keyPressed(int glfwKey)` | Meldet einen Tastendruck. | `glfwKey`: Taste | – | – |
| `void setDialogueActive(boolean active)` | Blendet während Dialogen alles ab, was nicht gerade ein Ereignis hatte. | `active`: Dialog läuft | – | – |
| `void update(double dt)` | Schreitet die Blenden fort. | `dt`: Sekunden | – | – |
| `boolean isDialogueActive()` | Liefert, ob ein Dialog das HUD abblendet. | – | `true` im Dialog | – |

## `AdaptiveToolSuggester`

```text
final class AdaptiveToolSuggester
```

Lernt lokal aus Aktionsfolgen, welche Aktion typischerweise auf eine andere folgt (`#1417`). Das Modell zählt Übergänge `von -> nach` in einer Häufigkeitstabelle. Gleichstände werden lexikografisch aufgelöst, damit das Ergebnis reproduzierbar bleibt. Es gibt keinerlei Telemetrie oder Netzwerkzugriff; die Daten bleiben im Speicher des Prozesses.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AdaptiveToolSuggester()` | Erzeugt ein leeres Modell ohne gelernte Übergänge. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void recordAction(String action)` | Registriert den Übergang von der zuletzt beobachteten Aktion zu `action`. | `action`: ausgeführte Aktion, nicht leer | – | – |
| `void resetSequence()` | Vergisst die zuletzt beobachtete Aktion, ohne die gelernten Übergänge zu verwerfen. | – | – | – |
| `int transitionCount(String from, String to)` | Liefert die Anzahl beobachteter Übergänge `from -> to`. | `from`: Ausgangsaktion<br>`to`: Folgeaktion | Häufigkeit, `0` wenn unbekannt | – |
| `List<String> rank(String from)` | Ordnet die Folgeaktionen nach Häufigkeit absteigend, bei Gleichstand alphabetisch. | `from`: Ausgangsaktion | geordnete Folgeaktionen, leer wenn keine Übergänge bekannt sind | – |
| `Optional<String> topSuggestion(String from)` | Liefert die wahrscheinlichste Folgeaktion, die hervorgehoben werden soll. | `from`: Ausgangsaktion | beste Folgeaktion oder leer | – |

## `AdvDialogueScreen`

```text
class AdvDialogueScreen extends Screen
```

Classic ADV bottom-panel dialogue presentation screen (`Z = 200`). Features the canonical `(140, 790, 1640, 250)` dialogue box, elevated speaker badge, `PreferencesState#getTextSpeedCps()`-synced typewriter reveal, throttled character voice bleeps, Auto-Forward timer, Skip mode respecting `skipUnread` and `skipAfterChoices`, self-voicing TTS integration, and an embedded QuickMenu action row.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"adv_dialogue"` | Canonical screen registry name. |
| `TEXTBOX_QUICK_MENU_VARIABLE` | `String` | `"textbox_quick_menu"` | vJava-Variable für die Zweitleiste im Dialogkasten; `$ textbox_quick_menu = true` zeigt sie. |
| `PANEL_X` | `float` | `140.0` | Logical X coordinate of the bottom ADV dialogue box. |
| `PANEL_Y` | `float` | `790.0` | Logical Y coordinate of the bottom ADV dialogue box. |
| `PANEL_W` | `float` | `1640.0` | Logical width of the bottom ADV dialogue box. |
| `PANEL_H` | `float` | `250.0` | Logical height of the bottom ADV dialogue box. |
| `BLEEP_THROTTLE_SECONDS` | `double` | `0.055` | Minimum time in seconds between consecutive procedural voice bleeps. |
| `SKIP_STEP_SECONDS` | `double` | `0.05` | Step interval in seconds while fast-skipping dialogue lines. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AdvDialogueScreen(ScriptSession session, ScreenManager screenManager)` | Creates an `AdvDialogueScreen` bound to `session` and `screenManager`. | `session`: active script session<br>`screenManager`: UI screen manager for opening modal screens | – |
| `AdvDialogueScreen(ScriptSession session, ScreenManager screenManager, AudioEngine audioEngine, TextToSpeechService ttsService)` | Creates an `AdvDialogueScreen` with explicit audio/TTS dependencies (useful for testing). | `session`: active script session<br>`screenManager`: UI screen manager<br>`audioEngine`: optional audio engine override<br>`ttsService`: optional TTS service override | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void applySafeArea(SafeAreaProvider provider)` | Richtet Textbox, Sprecher-Badge und QuickMenu am sicheren Bereich des Geräts aus (`#5444`): Der Block aus Badge und Panel wird minimal in `SafeAreaProvider#safeRectLogical()` verschoben (bzw. verkleinert). Wird automatisch in `onShow()` angewendet, wenn ein `SafeAreaProvider` als Service registriert ist. | `provider`: Safe-Area-Anbieter (`null` stellt das kanonische Layout wieder her) | – | – |
| `void applyOrientation(ScreenOrientation target, PortraitLayout portrait)` | Setzt die Textbox für die Ausrichtung (`#5592`); Text, Schreibmaschinenstand und Skip/Auto bleiben. | `target`: Ausrichtung<br>`portrait`: Hochformat-Geometrie (nur bei `ScreenOrientation#PORTRAIT` benutzt) | – | – |
| `Rect2f getSpeakerBadgeBounds()` | Liefert das logische Rechteck des Sprecher-Badges oberhalb der Textbox. | – | Badge-Rechteck in logischen Koordinaten | – |
| `void onShow()` | – | – | – | – |
| `boolean triggerKeyBindings(int key, int mods)` | – | `key`<br>`mods` | – | – |
| `void update(double dt)` | – | `dt` | – | – |
| `void handlePrimaryAdvance()` | Advances the typewriter reveal to the next wait/end, or advances the script if finished. | – | – | – |
| `boolean toggleSkip()` | Toggles skip mode. | – | new skip state | – |
| `void setSkipActive(boolean active)` | Sets skip mode active or inactive. | `active`: desired skip state | – | – |
| `boolean toggleAuto()` | Toggles auto-advance mode. | – | new auto-advance state | – |
| `void setAutoActive(boolean active)` | Sets auto-advance mode active or inactive. | `active`: desired auto-advance state | – | – |
| `void setAutoSuspended(boolean suspended)` | Hält den Auto-Modus an, ohne ihn auszuschalten (z. B. bei offenem Plattform-Overlay, `#5497`). | `suspended`: `true` zum Anhalten | – | – |
| `boolean isSkipActive()` | Returns whether skip mode is currently active. | – | `true` if skip mode is currently active | – |
| `void startSkipToNextChoice()` | Activates skip-to-next-choice fast-forward mode regardless of `skipUnread` until a menu choice (`WAITING_MENU`) or script end is reached. | – | – | – |
| `boolean isSkipToChoiceActive()` | Returns whether skip-to-next-choice mode is currently active. | – | `true` if skipping to next choice | – |
| `UiNode getSidePortraitNode()` | Returns the speaker side-image portrait node. | – | side portrait `UiNode` | – |
| `boolean isAutoActive()` | Returns whether auto-advance mode is currently active. | – | `true` if auto-advance mode is currently active | – |
| `int getBleepCount()` | Returns the number of voice bleeps triggered so far. | – | number of voice bleeps triggered so far | – |
| `int getVisibleCharCount()` | Returns the current typewriter visible character count. | – | current typewriter visible character count | – |
| `boolean isTypewriterFinished()` | Returns whether the active line's typewriter reveal has finished. | – | `true` when the active line's typewriter reveal has finished | – |
| `Rect2f getDialogueBoxBounds()` | Returns the current logical bounds of the bottom ADV panel (canonical unless a safe area was applied). | – | logical bounds of the bottom ADV panel | – |
| `TextWidget getSpeakerNameWidget()` | Returns the speakerNameWidget value. | – | the resulting value | – |
| `TextWidget getDialogueTextWidget()` | Returns the dialogueTextWidget value. | – | the resulting value | – |
| `HBox getQuickMenuRow()` | Returns the quickMenuRow value. | – | the resulting value | – |
| `void setAudioEngine(AudioEngine audioEngine)` | Sets the audioEngine value. | `audioEngine`: the audioEngine argument | – | – |
| `void setTtsService(TextToSpeechService ttsService)` | Sets the ttsService value. | `ttsService`: the ttsService argument | – | – |
| `void syncFromRuntime(boolean force)` | Synchronizes speaker badge, dialogue text, typewriter speed, and TTS state from `ScriptRuntime`. | `force`: `true` to force refresh even if the active prompt reference is unchanged | – | – |

## `AnchorConstraints`

```text
final class AnchorConstraints
```

Anker eines Kindes in einem `AnchorLayout` (`#1830`): Kanten und Mitten werden an die Safe-Zone oder an ein Geschwister (per `UiNode#getId()`) gebunden, jeweils mit gemischtem Prozent- und DP-Offset. Offsets zählen in Koordinatenrichtung (rechts/unten positiv); Prozentwerte beziehen sich auf die Safe-Zone.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AnchorConstraints()` | Erzeugt leere Constraints (Kind liegt oben links in der Safe-Zone). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AnchorConstraints toParent(AnchorConstraints.Edge own, AnchorConstraints.Edge target, AnchorConstraints.Offset offset)` | Verankert eine eigene Kante an der Safe-Zone. | `own`: eigene Kante<br>`target`: Zielkante gleicher Achse<br>`offset`: Abstand | `this` | – |
| `AnchorConstraints toSibling(AnchorConstraints.Edge own, String siblingId, AnchorConstraints.Edge target, AnchorConstraints.Offset offset)` | Verankert eine eigene Kante an einem Geschwister. | `own`: eigene Kante<br>`siblingId`: ID des Geschwisters<br>`target`: Zielkante gleicher Achse<br>`offset`: Abstand | `this` | – |
| `AnchorConstraints size(AnchorConstraints.Offset newWidth, AnchorConstraints.Offset newHeight)` | Feste Größe; ohne Angabe gilt die gemessene Größe des Kindes. Zwei gegenüberliegende Anker haben Vorrang. | `newWidth`: Breite oder `null`<br>`newHeight`: Höhe oder `null` | `this` | – |

## `AnchorConstraints.Anchor`

```text
static final record AnchorConstraints.Anchor
```

Ein einzelner Anker.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `siblingId` | `String` | Geschwister-ID oder `null` für die Safe-Zone |
| `targetEdge` | `AnchorConstraints.Edge` | Kante des Ziels |
| `offset` | `AnchorConstraints.Offset` | Abstand |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Anchor(String siblingId, AnchorConstraints.Edge targetEdge, AnchorConstraints.Offset offset)` | Prüft die Pflichtfelder. | `siblingId`<br>`targetEdge`<br>`offset` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String siblingId()` | – | – | – | – |
| `AnchorConstraints.Edge targetEdge()` | – | – | – | – |
| `AnchorConstraints.Offset offset()` | – | – | – | – |

## `AnchorConstraints.Edge`

```text
static final enum AnchorConstraints.Edge
```

Kante oder Mitte eines Ziels bzw. des verankerten Kindes.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT` | Linke Kante. |
| `CENTER_X` | Waagerechte Mitte. |
| `RIGHT` | Rechte Kante. |
| `TOP` | Obere Kante. |
| `CENTER_Y` | Senkrechte Mitte. |
| `BOTTOM` | Untere Kante. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AnchorConstraints.Edge[] values()` | – | – | – | – |
| `static AnchorConstraints.Edge valueOf(String name)` | – | `name` | – | – |

## `AnchorConstraints.Offset`

```text
static final record AnchorConstraints.Offset
```

Gemischter Abstand.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `percent` | `float` | Anteil der Safe-Zone in Prozent |
| `dp` | `float` | dichteunabhängige Pixel |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ZERO` | `AnchorConstraints.Offset` | – | Kein Abstand. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Offset(float percent, float dp)` | – | `percent`<br>`dp` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AnchorConstraints.Offset dp(float dp)` | Reiner DP-Abstand. | `dp`: Pixel | Abstand | – |
| `static AnchorConstraints.Offset percent(float percent)` | Reiner Prozent-Abstand. | `percent`: Prozent | Abstand | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float percent()` | – | – | – | – |
| `float dp()` | – | – | – | – |

## `AnchoredPopoverOverlay`

```text
class AnchoredPopoverOverlay extends Screen
```

Schwebendes Popover an einem Ziel-Widget (`#1892`): bevorzugt darunter, sonst darüber, rechts oder links; immer vollständig im Bild. Blendet aus seinem Auslöser ein.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `GAP` | `float` | `8.0` | Abstand zum Ziel. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AnchoredPopoverOverlay(String name, UiNode content)` | Erzeugt ein verborgenes Popover. | `name`: Screen-Name<br>`content`: Inhalt mit bevorzugter Größe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AnchoredPopoverOverlay.Placement place(Rect2f anchor, float width, float height, float screenW, float screenH)` | Berechnet die Lage eines Popovers. | `anchor`: Ziel-Rechteck<br>`width`: Wunschbreite<br>`height`: Wunschhöhe<br>`screenW`: Bildbreite<br>`screenH`: Bildhöhe | vollständig sichtbare Lage | – |
| `void open(UiNode anchor)` | Öffnet das Popover am Ziel; die Einblendung startet vom aktuellen Wert. | `anchor`: Ziel-Widget | – | – |
| `void close()` | Schließt das Popover. | – | – | – |
| `void setReduceMotion(boolean reduce)` | Bewegung reduzieren. | `reduce`: `true`: ohne Einblendung | – | – |
| `AnchoredPopoverOverlay.Placement placement()` | Aktuelle Lage. | – | Lage oder `null` vor dem ersten Layout | – |
| `void layout(float logicalWidth, float logicalHeight)` | – | `logicalWidth`<br>`logicalHeight` | – | – |
| `void update(double dt)` | – | `dt` | – | – |

## `AnchoredPopoverOverlay.Placement`

```text
static final record AnchoredPopoverOverlay.Placement
```

Berechnete Lage.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `bounds` | `Rect2f` | Rechteck |
| `side` | `AnchoredPopoverOverlay.Side` | gewählte Seite |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Placement(Rect2f bounds, AnchoredPopoverOverlay.Side side)` | – | `bounds`<br>`side` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Rect2f bounds()` | – | – | – | – |
| `AnchoredPopoverOverlay.Side side()` | – | – | – | – |

## `AnchoredPopoverOverlay.Side`

```text
static final enum AnchoredPopoverOverlay.Side
```

Seite des Ziels.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BOTTOM` | Darunter. |
| `TOP` | Darüber. |
| `RIGHT` | Rechts. |
| `LEFT` | Links. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AnchoredPopoverOverlay.Side[] values()` | – | – | – | – |
| `static AnchoredPopoverOverlay.Side valueOf(String name)` | – | `name` | – | – |

## `AnchorLayout`

```text
final class AnchorLayout extends UiNode
```

Container, der Kinder nach `AnchorConstraints` innerhalb einer Safe-Zone platziert (`#1830`). Die Safe-Zone ist die Inhaltsfläche abzüglich der konfigurierten Ränder. Geschwister-Anker werden in Abhängigkeitsreihenfolge aufgelöst; Zyklen und unbekannte IDs sind Fehler.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AnchorLayout()` | Erzeugt ein leeres Anker-Layout ohne Safe-Zone-Ränder. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AnchorLayout add(UiNode child, AnchorConstraints spec)` | Fügt ein verankertes Kind hinzu. | `child`: Kind<br>`spec`: Anker | `this` | – |
| `AnchorLayout setSafeZone(AnchorConstraints.Offset left, AnchorConstraints.Offset top, AnchorConstraints.Offset right, AnchorConstraints.Offset bottom)` | Setzt die Ränder der Safe-Zone. | `left`: links<br>`top`: oben<br>`right`: rechts<br>`bottom`: unten | `this` | – |
| `AnchorLayout setDpScale(float scale)` | Pixel je DP (z. B. `DisplayScaleContext#scale()`). | `scale`: Faktor (`> 0`) | `this` | – |
| `Rect2f safeZone()` | Safe-Zone des letzten Layouts. | – | Rechteck in Canvas-Koordinaten | – |
| `boolean removeChild(UiNode child)` | – | `child` | – | – |
| `void clearChildren()` | – | – | – | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |

## `AnimationTrack`

```text
final class AnimationTrack
```

Keyframe-Timeline (`#1868`) mit `cubic-bezier()`-Easing und Loop-Modus. In `.vjava` als Block im Screen (ohne Parser-Erweiterung): `keyframes "pulse" duration=2.0 loop="pingpong":` mit Unterblöcken `0%:` / `100%:` und Zeilen wie `opacity 0.5`. Die Zeit wird in ganzen Nanosekunden gezählt, damit jede Frame-Zerlegung dasselbe Ergebnis liefert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AnimationTrack(double durationSeconds, AnimationTrack.LoopMode loop, String easing)` | Erzeugt eine Timeline. | `durationSeconds`: Dauer eines Durchlaufs (`> 0`)<br>`loop`: Wiederholung<br>`easing`: `linear`, `ease` oder `cubic-bezier(x1,y1,x2,y2)` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AnimationTrack key(double offset, AnimationTrack.Property property, double value)` | Fügt eine Stützstelle hinzu. | `offset`: Lage in `[0, 1]`<br>`property`: Eigenschaft<br>`value`: Wert | diese Timeline | – |
| `AnimationTrack key(double offset, String name, String value)` | Fügt eine Stützstelle aus Text hinzu: `opacity`, `scale`, `translate "x y"`, `rotate`, `color "#rrggbb"`. | `offset`: Lage<br>`name`: Eigenschaft<br>`value`: Wert | diese Timeline | – |
| `double sample(AnimationTrack.Property property, double progress, double fallback)` | Wert einer Eigenschaft. | `property`: Eigenschaft<br>`progress`: Fortschritt eines Durchlaufs in `[0, 1]`<br>`fallback`: Wert ohne Stützstellen | interpolierter Wert | – |

## `AnimationTrack.Clock`

```text
static final enum AnimationTrack.Clock
```

Zeitquelle.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GAME` | Spielzeit (`dt` des Screens, pausiert mit dem Spiel). |
| `REAL` | Realzeit. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AnimationTrack.Clock[] values()` | – | – | – | – |
| `static AnimationTrack.Clock valueOf(String name)` | – | `name` | – | – |

## `AnimationTrack.Keyframe`

```text
static final record AnimationTrack.Keyframe
```

Stützstelle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `offset` | `double` | Lage in `[0, 1]` |
| `property` | `AnimationTrack.Property` | Eigenschaft |
| `value` | `double` | Wert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Keyframe(double offset, AnimationTrack.Property property, double value)` | – | `offset`<br>`property`<br>`value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double offset()` | – | – | – | – |
| `AnimationTrack.Property property()` | – | – | – | – |
| `double value()` | – | – | – | – |

## `AnimationTrack.LoopMode`

```text
static final enum AnimationTrack.LoopMode
```

Wiederholungsart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Einmal; am Ende stehen bleiben. |
| `LOOP` | Von vorn. |
| `PINGPONG` | Vor und zurück. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AnimationTrack.LoopMode[] values()` | – | – | – | – |
| `static AnimationTrack.LoopMode valueOf(String name)` | – | `name` | – | – |

## `AnimationTrack.Player`

```text
static final class AnimationTrack.Player
```

Abspieler mit Pause, Richtung und Tempo.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Player(AnimationTrack track, AnimationTrack.Clock clock)` | Erzeugt einen Abspieler gegen die Spielzeit oder `System#nanoTime()`. | `track`: Timeline<br>`clock`: Zeitquelle | – |
| `Player(AnimationTrack track, AnimationTrack.Clock clock, LongSupplier realNanos)` | Erzeugt einen Abspieler mit eigener Realzeitquelle. | `track`: Timeline<br>`clock`: Zeitquelle<br>`realNanos`: Realzeit in Nanosekunden | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void advance(double gameDt)` | Schreibt die Zeit fort. Bei `Clock#REAL` zählt nur die Realzeitquelle, `gameDt` wird ignoriert. | `gameDt`: Spielzeit in Sekunden | – | – |
| `void setPaused(boolean pause)` | Pausiert oder setzt fort. | `pause`: `true` = anhalten | – | – |
| `void setReversed(boolean reverse)` | Legt die Laufrichtung fest. | `reverse`: `true` = rückwärts | – | – |
| `void setSpeed(double multiplier)` | Setzt den Geschwindigkeits-Multiplikator. | `multiplier`: `>= 0` | – | – |
| `void seek(double progress)` | Springt an eine Stelle. | `progress`: Fortschritt in `[0, 1]` | – | – |
| `double progress()` | Fortschritt im Durchlauf (bei PINGPONG auf dem Rückweg wieder fallend). | – | `[0, 1]` | – |
| `double value(AnimationTrack.Property property, double fallback)` | Aktueller Wert. | `property`: Eigenschaft<br>`fallback`: Wert ohne Stützstellen | Wert | – |

## `AnimationTrack.Property`

```text
static final enum AnimationTrack.Property
```

Animierbare Eigenschaft.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OPACITY` | Deckkraft. |
| `SCALE` | Skalierung. |
| `TRANSLATE_X` | Verschiebung in x. |
| `TRANSLATE_Y` | Verschiebung in y. |
| `ROTATE` | Drehung in Grad. |
| `COLOR` | Farbe als `0xRRGGBB`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AnimationTrack.Property[] values()` | – | – | – | – |
| `static AnimationTrack.Property valueOf(String name)` | – | `name` | – | – |

## `AriaLiveRegionManager`

```text
final class AriaLiveRegionManager
```

Warteschlange für Live-Region-Ansagen (`#1904`). `assertive` unterbricht eine laufende `polite`-Ansage; `polite` wartet immer. Das Ende einer Ansage meldet `speechFinished()`, ersatzweise schätzt `update(double)` die Sprechdauer.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AriaLiveRegionManager(BiConsumer<String, PlatformAccessibilityBridge.Politeness> sink)` | Erzeugt die Warteschlange. | `sink`: Sprachausgabe, z. B. `bridge::announce` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void announce(String text, PlatformAccessibilityBridge.Politeness politeness)` | Reiht eine Ansage ein. | `text`: Text<br>`politeness`: Dringlichkeit | – | – |
| `void speechFinished()` | Die laufende Ansage ist zu Ende; die nächste beginnt. | – | – | – |
| `void update(double dt)` | Schreitet die geschätzte Sprechdauer fort. | `dt`: Sekunden | – | – |
| `String speaking()` | Laufende Ansage. | – | Text oder leer | – |

## `AssetBulkInspector`

```text
final class AssetBulkInspector extends VBox
```

Bulk-Inspector des Asset-Browsers (`#1311`): gemeinsame Tags, Kompressionsprofil und Budget-Schwelle für alle markierten Assets; jede Änderung ist genau ein Undo-Schritt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AssetBulkInspector(CommandStack undo)` | Erzeugt den Inspektor samt Eingabefeldern (Tag, Profil, Budget). | `undo`: Undo-Stapel des Studios | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void select(Iterable<String> assets)` | Setzt die Mehrfachauswahl. | `assets`: Asset-Pfade | – | – |
| `AssetBulkInspector.AssetSettings settingsOf(String asset)` | Liefert die Metadaten eines Assets. | `asset`: Pfad | Metadaten | – |
| `Set<String> commonTags()` | Liefert die Tags, die alle markierten Assets tragen. | – | gemeinsame Tags | – |
| `void addTag(String tag)` | Ergänzt ein Tag. | `tag`: Tag | – | – |
| `void setCompression(String profile)` | Setzt das Kompressionsprofil. | `profile`: Profilname | – | – |
| `void setBudget(long bytes)` | Setzt die Budget-Schwelle. | `bytes`: Bytes | – | – |

## `AssetBulkInspector.AssetSettings`

```text
static final record AssetBulkInspector.AssetSettings
```

Metadaten eines Assets.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tags` | `Set<String>` | Tags |
| `compression` | `String` | Kompressionsprofil |
| `budgetBytes` | `long` | Budget-Schwelle, 0 = keine |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AssetSettings(Set<String> tags, String compression, long budgetBytes)` | Kopiert die Tags. | `tags`<br>`compression`<br>`budgetBytes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Set<String> tags()` | – | – | – | – |
| `String compression()` | – | – | – | – |
| `long budgetBytes()` | – | – | – | – |

## `AssetDropInserter`

```text
final class AssetDropInserter
```

Wandelt ein aus dem Asset-Browser gezogenes Bild, eine Audiodatei oder einen Font in einen passenden `.vjava`-Befehl um und fügt ihn an der Ablageposition im Editor ein (`#1361`). Eine Anweisung wird dabei nie zerteilt: Der Befehl landet immer in einer eigenen Zeile mit der Einrückung der Umgebung.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Optional<String> command(String assetPath)` | Erzeugt den Befehl zu einem Asset-Pfad. | `assetPath`: projektrelativer Pfad mit `/` | Befehl oder leer bei unbekanntem Dateityp | – |
| `static Optional<String> drop(RichCodeTextArea editor, float lx, float ly, String assetPath)` | Fügt den Befehl zum Asset an der Position unter dem Zeiger ein. | `editor`: Ziel-Editor<br>`lx`: x-Koordinate des Ablegens<br>`ly`: y-Koordinate des Ablegens<br>`assetPath`: projektrelativer Pfad | eingefügter Befehl oder leer, wenn nichts eingefügt wurde | – |

## `AssSubtitleParser`

```text
final class AssSubtitleParser
```

Parser für ASS- und SSA-Skripte (`#2046`) in das `SubtitleTrack`-Modell. Unterstützt `[Script Info]` (`PlayResX/Y`, `WrapStyle`, `ScaledBorderAndShadow`), `[V4+ Styles]`/`[V4 Styles]` und `[Events]` (Format-getrieben, `Layer` oder `Marked`) sowie die Override-Tags `pos`, `move`, `an`/`a`, `fad`, `c`/`1c` bis `4c`, `1a` bis `4a`/`alpha`, `bord`, `shad`, `fs`, `fscx`/`fscy`, `fsp`, `b`/`i`/`u`/`s`, `k`, `kf`/`K`, `ko`, `t(...)` (Farben, Größe, Kontur, Schatten), `1vc(...)` (Vier-Ecken-Farbverlauf) und `r` (jeweils mit führendem Backslash). Nicht ausgewertete Tags (z. B. `clip`, `frz`, `blur`) werden ignoriert.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SubtitleTrack parse(String script)` | Liest ein ASS-/SSA-Skript. | `script`: Skripttext (beliebige Zeilenenden, optionale BOM) | Spur; ohne `[Events]` mit leerer Ereignisliste | `IllegalArgumentException`: wenn `script` `null` ist |

## `AsyncImageStreamer`

```text
final class AsyncImageStreamer implements AutoCloseable
```

Textur-Streaming für `AsyncImageWidget` (`#1848`): dekodiert große Bilder (PNG/JPEG über STB) auf Worker-Threads, skaliert sie auf höchstens `maxEdge` Pixel herunter und lädt sie zeitbudgetiert auf die GPU. Alle Texturen unterliegen einem VRAM-Budget mit LRU-Verdrängung. Ablauf: `acquire(String, ImageSource)` (Render-Thread) markiert ein Bild als in diesem Frame benutzt und stößt bei Bedarf die Dekodierung an. Worker dekodieren die zuletzt angeforderten Bilder zuerst (LIFO), sodass beim schnellen Scrollen die gerade sichtbaren Karten Vorrang vor bereits vorbeigezogenen haben. `beginFrame()` führt die GPU-Uploads im Zeitbudget der `GpuUploadQueue` aus, verdrängt am längsten unbenutzte Texturen und bricht Anforderungen ab, die zwei Frames lang niemand mehr sehen wollte. Das Budget ist hart: Ein dekodiertes Bild wird erst hochgeladen, wenn es nach der Verdrängung unbenutzter Texturen in `vramBudgetBytes()` passt; bis dahin zeigt die Karte ihren Platzhalter. Texturen, die im aktuellen oder vorigen Frame benutzt wurden, werden nie verdrängt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AsyncImageStreamer(AsyncImageStreamer.TextureSink sink, int workerThreads, long vramBudgetBytes, int maxEdge)` | Erzeugt einen Streamer mit eigener GPU-Anbindung. | `sink`: GPU-Anbindung<br>`workerThreads`: Anzahl Dekodier-Threads (`>= 1`)<br>`vramBudgetBytes`: VRAM-Budget in Bytes (`> 0`)<br>`maxEdge`: größte Kantenlänge dekodierter Bilder in Pixeln (`>= 1`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AsyncImageStreamer forGpu(GpuUploadQueue queue, int workerThreads, long vramBudgetBytes, int maxEdge)` | Erzeugt einen Streamer für die echte GPU über eine `GpuUploadQueue`. | `queue`: Upload-Warteschlange (wird vom Render-Thread über `beginFrame()` geleert)<br>`workerThreads`: Anzahl Dekodier-Threads (`>= 1`)<br>`vramBudgetBytes`: VRAM-Budget in Bytes (`> 0`)<br>`maxEdge`: größte Kantenlänge dekodierter Bilder in Pixeln (`>= 1`) | Streamer | – |
| `long vramBudgetBytes()` | Liefert das VRAM-Budget. | – | Budget in Bytes | – |
| `long usedBytes()` | Liefert die aktuell belegten (oder reservierten) Texturbytes. | – | Bytes | – |
| `long peakUsedBytes()` | Liefert den höchsten je belegten Wert. | – | Spitzenbelegung in Bytes | – |
| `long evictionCount()` | Liefert die Anzahl verdrängter Texturen. | – | Anzahl | – |
| `long cancelledCount()` | Liefert die Anzahl abgebrochener Anforderungen (aus dem Sichtbereich gescrollt, bevor sie fertig waren). | – | Anzahl | – |
| `int entryCount()` | Liefert die Anzahl derzeit geladener oder ladender Bilder. | – | Anzahl Einträge | – |
| `AsyncImageStreamer.Entry acquire(String key, AsyncImageStreamer.ImageSource source)` | Markiert ein Bild als in diesem Frame benutzt und stößt bei Bedarf das Laden an (Render-Thread). | `key`: Bildschlüssel (Cache-Schlüssel)<br>`source`: Quelle der kodierten Bytes | Eintrag mit aktuellem Zustand | – |
| `AsyncImageStreamer.GpuImage placeholder(String blurHash)` | Liefert (und erzeugt bei Bedarf) die winzige Platzhalter-Textur zu einem BlurHash (Render-Thread). | `blurHash`: BlurHash | Platzhalter oder `null` bei ungültigem Hash | – |
| `void beginFrame()` | Beginnt einen Frame (Render-Thread): führt Uploads im Zeitbudget aus, verdrängt am längsten unbenutzte Texturen, gibt wartenden Bildern Platz und bricht verwaiste Anforderungen ab. | – | – | – |
| `void close()` | Gibt alle Texturen frei und beendet die Worker (Render-Thread). | – | – | – |

## `AsyncImageStreamer.Entry`

```text
static final class AsyncImageStreamer.Entry
```

Eintrag je Bildschlüssel.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String key()` | Liefert den Schlüssel. | – | Bildschlüssel | – |
| `AsyncImageStreamer.State state()` | Liefert den Zustand. | – | Zustand | – |
| `AsyncImageStreamer.GpuImage image()` | Liefert das hochgeladene Bild. | – | Bild oder `null`, solange nicht `State#READY` | – |

## `AsyncImageStreamer.GpuImage`

```text
static interface AsyncImageStreamer.GpuImage
```

Fertig hochgeladenes Bild auf der GPU.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int textureId()` | Liefert die OpenGL-Textur-ID. | – | Textur-ID | – |
| `int width()` | Liefert die Breite. | – | Breite in Pixeln | – |
| `int height()` | Liefert die Höhe. | – | Höhe in Pixeln | – |
| `void dispose()` | Gibt die GPU-Ressource frei (Render-Thread). | – | – | – |

## `AsyncImageStreamer.ImageSource`

```text
static interface AsyncImageStreamer.ImageSource
```

Lieferant der kodierten Bildbytes; läuft auf einem Worker-Thread.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] load()` | Lädt die kodierten Bildbytes (PNG, JPEG, ...). | – | kodierte Bytes | `IOException`: bei Lesefehlern |

## `AsyncImageStreamer.State`

```text
static final enum AsyncImageStreamer.State
```

Zustand eines Bildes.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LOADING` | Angefordert oder in Dekodierung bzw. wartet auf VRAM-Platz. |
| `READY` | Textur ist hochgeladen und zeichenbar. |
| `FAILED` | Dekodierung oder Upload ist fehlgeschlagen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AsyncImageStreamer.State[] values()` | – | – | – | – |
| `static AsyncImageStreamer.State valueOf(String name)` | – | `name` | – | – |

## `AsyncImageStreamer.TextureSink`

```text
static interface AsyncImageStreamer.TextureSink
```

Anbindung an die GPU; in Tests durch eine Attrappe ersetzbar.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `CompletableFuture<AsyncImageStreamer.GpuImage> upload(String name, int width, int height, byte[] straightRgba)` | Reiht einen Upload ein (beliebiger Thread); der Future wird auf dem Render-Thread abgeschlossen. | `name`: Diagnosename<br>`width`: Breite<br>`height`: Höhe<br>`straightRgba`: nicht vormultipliziertes RGBA8 | Future des hochgeladenen Bildes | – |
| `AsyncImageStreamer.GpuImage uploadNow(String name, int width, int height, byte[] straightRgba)` | Lädt sofort hoch (nur Render-Thread; für winzige Platzhalter). | `name`: Diagnosename<br>`width`: Breite<br>`height`: Höhe<br>`straightRgba`: nicht vormultipliziertes RGBA8 | hochgeladenes Bild | – |
| `void processFrame()` | Führt fällige Upload-Schritte im Zeitbudget aus (Render-Thread). | – | – | – |

## `AsyncImageWidget`

```text
class AsyncImageWidget extends UiNode
```

Asynchrones Textur-Streaming-Bildwidget (`#1848`) für Galerie-Karten, Thumbnails und CG-Karten. Das Widget fordert sein Bild nur an, solange es gezeichnet wird. Bis die Textur bereitsteht, zeigt es einen BlurHash-Platzhalter (`BlurHash`); danach blendet es das Bild mit weichem Alpha-Fade darüber (`setFadeSeconds(float)`). Dekodierung, Skalierung, Upload-Zeitbudget und LRU-VRAM-Budget übernimmt der gemeinsame `AsyncImageStreamer`. Das Bild füllt die Inhaltsfläche im `cover`-Modus (Seitenverhältnis bleibt erhalten, Überstand wird abgeschnitten).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_FADE_SECONDS` | `float` | `0.25` | Standarddauer des Einblendens in Sekunden. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AsyncImageWidget(AsyncImageStreamer streamer)` | Erzeugt ein Widget ohne Bild. | `streamer`: gemeinsamer Streamer | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AsyncImageWidget setImage(String imageKey, AsyncImageStreamer.ImageSource imageData, String hash)` | Setzt Bildquelle und Platzhalter; ein neuer Schlüssel startet den Einblendevorgang neu. | `imageKey`: Cache-Schlüssel (z. B. Dateipfad)<br>`imageData`: Quelle der kodierten Bytes<br>`hash`: BlurHash-Platzhalter (darf `null` sein) | `this` | – |
| `AsyncImageWidget setFadeSeconds(float seconds)` | Setzt die Dauer des Einblendens. | `seconds`: Sekunden (`>= 0`; `0` blendet sofort ein) | `this` | – |
| `float getFadeProgress()` | Liefert den aktuellen Einblendegrad des Bildes über dem Platzhalter. | – | Wert in `[0, 1]` | – |
| `boolean isImageReady()` | Liefert, ob die Bildtextur bereitsteht. | – | `true` im Zustand `AsyncImageStreamer.State#READY` | – |
| `boolean isRequested()` | Liefert, ob das Widget im letzten Frame ein Bild angefordert hat. | – | `true`, wenn angefordert | – |
| `AsyncImageStreamer.Entry touch()` | Fordert das Bild an und liefert den Eintrag; wird beim Zeichnen aufgerufen und ist für Layout-Tests offen. | – | Eintrag oder `null` ohne Quelle | – |
| `void update(double dt)` | – | `dt` | – | – |

## `AudioSpectrumHudWidget`

```text
final class AudioSpectrumHudWidget extends UiNode
```

Reaktive Balken oder Stimmwellenform aus den FFT-Bändern des Audio-Mixers (`#1928`), z. B. `() -> audio.getMusicSpectrumBands(32)`. Anstieg weich, Abfall linear: auch der höchste Balken ist nach höchstens 0,28 s bei exakt `0.0`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AudioSpectrumHudWidget(int bands, Supplier<float[]> source)` | Erzeugt die Anzeige. | `bands`: Balkenzahl<br>`source`: liefert Bandpegel in `[0, 1]` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setStyle(AudioSpectrumHudWidget.Style value)` | Setzt die Darstellung. | `value`: Stil | – | – |
| `float[] levels()` | Aktuell angezeigte Pegel. | – | Kopie | – |
| `void update(double dt)` | – | `dt` | – | – |
| `void dispose()` | Gibt GL-Ressourcen frei. | – | – | – |

## `AudioSpectrumHudWidget.Style`

```text
static final enum AudioSpectrumHudWidget.Style
```

Darstellung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BARS` | Balken vom unteren Rand. |
| `WAVEFORM` | Symmetrisch um die Mittellinie (Sprachausgabe). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AudioSpectrumHudWidget.Style[] values()` | – | – | – | – |
| `static AudioSpectrumHudWidget.Style valueOf(String name)` | – | `name` | – | – |

## `Bar`

```text
class Bar extends UiNode
```

Horizontal progress/gauge bar widget styled with the Dark-Slate `ThemePalette`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_WIDTH` | `float` | `300.0` | Default preferred width in logical pixels. |
| `DEFAULT_HEIGHT` | `float` | `24.0` | Default preferred height in logical pixels. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Bar(float value, float max)` | Creates a horizontal `Bar` with initial `value` and upper bound `max`. | `value`: initial value<br>`max`: maximum value (`> 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Bar setValue(float value)` | Sets the current bar value, clamped to `[0, max]`. | `value`: new value | `this` | – |
| `float getValue()` | Returns the current bar value. | – | current bar value | – |
| `Bar setRange(float max)` | Updates the upper bound `max` and re-clamps the current value. | `max`: maximum value (`> 0`) | `this` | – |
| `float getMax()` | Returns the maximum range value. | – | maximum range value | – |
| `float getNormalizedValue()` | Returns the normalized fill fraction in `[0, 1]`. | – | normalized fill fraction | – |
| `Bar setFillColorHex(String fillColorHex)` | Sets the fill color hex string. | `fillColorHex`: hex color | `this` | – |
| `String getFillColorHex()` | Returns the fill color hex string. | – | fill color hex string | – |
| `Bar setTrackColorHex(String trackColorHex)` | Sets the background track color hex string. | `trackColorHex`: hex color | `this` | – |
| `String getTrackColorHex()` | Returns the track color hex string. | – | track color hex string | – |
| `Rect2f getFillBounds()` | Liefert das gefüllte Teilrechteck des Balkens; bei gespiegeltem Layout (`isMirrored()`, RTL) läuft die Füllung vom rechten Rand (`#2634`). | – | Füllrechteck in Layout-Koordinaten (Breite `0` bei leerem Balken) | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |

## `BaselineRowAligner`

```text
final class BaselineRowAligner extends FlexBox
```

Flexbox-Zeile, die Texte, Icons, Tastensymbole und Badges an ihrer typografischen Grundlinie ausrichtet (`#1910`). Die Grundlinie stammt aus den Font-Metriken des Textlayouts; Elemente ohne Text stehen mit ihrer Unterkante auf der Linie, sofern sie nicht `Anchor` implementieren.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BaselineRowAligner()` | Erzeugt eine umbrechende Zeile. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float baselineOf(UiNode node)` | Liefert die Grundlinie eines bereits gelayouteten Elements. | `node`: Element | Abstand zur Oberkante des Elements | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |

## `BaselineRowAligner.Anchor`

```text
static interface BaselineRowAligner.Anchor
```

Elemente mit eigener Grundlinie (z. B. Icons mit Unterlänge).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float baselineOffset(float height)` | Abstand der Grundlinie von der Oberkante. | `height`: Höhe des Elements | Abstand in logischen Pixeln | – |

## `BezierCurveEditor`

```text
final class BezierCurveEditor extends UiNode
```

Kurven-Editor mit kubischen Bezier- und Hermite-Tangentengriffen auf einer gemeinsamen Wert-Zeit-Achse (`#1234`). Alle animierten Spuren der `SceneTimeline` liegen auf derselben Achse; Griffe zeigt die gewählte Spur. Im Hermite-Modus liegen die Griffe fest bei einem bzw. zwei Dritteln der Segmentdauer, nur die Steigung ist veränderlich. Bei gleichen Endwerten eines Segments hat der Wertanteil eines Griffs keine Wirkung (ATL interpoliert dort konstant) und bleibt unverändert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BezierCurveEditor(SceneTimeline timeline)` | Erzeugt den Editor und passt die Achsen an. | `timeline`: Zeitleiste | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void fit()` | Passt die gemeinsame Achse an alle Keyframes an. | – | – | – |
| `void setValueRange(float lowest, float highest)` | Zoomt die gemeinsame Werteachse, etwa um Kanäle mit kleinem Wertebereich wie `alpha` zu bearbeiten. | `lowest`: Wert am unteren Rand<br>`highest`: Wert am oberen Rand (`> lowest`) | – | – |
| `void select(SceneTimeline.Track track)` | Wählt die Spur, deren Griffe bearbeitet werden. | `track`: animierte Spur | – | – |
| `void setHermite(boolean enabled)` | Schaltet zwischen Bezier- und Hermite-Griffen um. | `enabled`: `true` für Hermite | – | – |
| `void onChange(Runnable action)` | Registriert eine Reaktion auf Griffbewegungen. | `action`: Aktion | – | – |
| `Vec2f toScreen(double time, float value)` | Liefert die Pixelposition eines Punktes der gemeinsamen Achse. | `time`: Sekunden<br>`value`: Wert | Position | – |
| `Vec2f handlePosition(int segment, int handle)` | Liefert die Position eines Tangentengriffs der gewählten Spur. | `segment`: Segmentindex<br>`handle`: 1 oder 2 | Position | – |

## `BidiTextModel`

```text
final class BidiTextModel
```

Anzeigereihenfolge und Caret-Geometrie gemischter LTR-/RTL-Texte (`#2635`). Die Reihenfolge stammt aus dem Unicode-Bidi-Algorithmus (`Bidi`, Absatzrichtung = erste starke Richtung, sonst LTR). Der Caret lebt auf visuellen Plätzen `0..n` (Platz `v` liegt links vom `v`-ten angezeigten Zeichen); Pfeiltasten verschieben ihn deshalb immer um genau ein angezeigtes Zeichen, unabhängig von der Textrichtung. Jeder Platz gehört zu einem logischen Einfügeoffset (`logicalOffsetAtSlot(int)`); an Richtungswechseln gehört ein logischer Offset zu zwei Plätzen (`slotsOfOffset(int)`), dort wird ein geteilter Caret gezeichnet. Die Auswahl ist ein visuelles Intervall und damit lückenlos. Zeichen sind UTF-16-Einheiten; Arabisch-Verbindungsformen (Shaping) übernimmt der Schriftrenderer nicht.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BidiTextModel(String text, BidiTextModel.Advance advance)` | Analysiert `text`. | `text`: Text (`null` wie leer)<br>`advance`: Vorschubfunktion | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String text()` | Liefert den analysierten Text. | – | logischer Text | – |
| `int length()` | Liefert die Zeichenanzahl. | – | Länge | – |
| `boolean isBaseRtl()` | Liefert, ob die Absatzrichtung rechts-nach-links ist. | – | `true` bei RTL-Absatz | – |
| `boolean isRtl(int logicalIndex)` | Liefert, ob ein Zeichen in einem RTL-Lauf liegt (ungerade Ebene). | `logicalIndex`: logischer Index | `true` bei RTL | – |
| `int visualIndexOf(int logicalIndex)` | Liefert den Anzeigeplatz eines logischen Zeichens. | `logicalIndex`: logischer Index | visueller Index (`0..n-1`) | – |
| `int logicalIndexAt(int visualIndex)` | Liefert das logische Zeichen an einer Anzeigeposition. | `visualIndex`: visueller Index | logischer Index | – |
| `String visualText()` | Liefert den Text in Anzeigereihenfolge (von links nach rechts). | – | Anzeigetext | – |
| `int slotCount()` | Liefert die Anzahl der Caret-Plätze. | – | `n + 1` | – |
| `float slotX(int slot)` | Liefert die X-Koordinate eines Caret-Platzes relativ zum linken Textrand. | `slot`: Platz `0..n` | X in Pixeln | – |
| `float width()` | Liefert die Gesamtbreite. | – | Breite in Pixeln | – |
| `int slotAtX(float x)` | Liefert den Platz mit dem geringsten Abstand zu `x`. | `x`: X relativ zum linken Textrand | Platz `0..n` | – |
| `int logicalOffsetAtSlot(int slot)` | Liefert den logischen Einfügeoffset eines Platzes. Unterscheiden sich die Offsets des linken und rechten Nachbarn (Richtungswechsel), gilt der Nachbar, dessen Ebenenparität der Absatzrichtung entspricht; sonst der linke. | `slot`: Platz `0..n` | Offset `0..n` | – |
| `int[] slotsOfOffset(int offset)` | Liefert alle Plätze eines logischen Offsets: einen im Inneren eines Laufs, zwei an Richtungswechseln. | `offset`: Offset `0..n` | aufsteigend sortierte Plätze (Länge 1 oder 2) | – |
| `String textInSlots(int fromSlot, int toSlot)` | Liefert den Text eines visuellen Intervalls in logischer Reihenfolge. | `fromSlot`: erster Platz (einschließlich)<br>`toSlot`: letzter Platz (ausschließlich) | Zeichen der Anzeigezellen `[fromSlot, toSlot)` | – |
| `String withoutSlots(int fromSlot, int toSlot)` | Entfernt die Zeichen eines visuellen Intervalls. | `fromSlot`: erster Platz (einschließlich)<br>`toSlot`: letzter Platz (ausschließlich) | Text ohne diese Zeichen | – |

## `BidiTextModel.Advance`

```text
static interface BidiTextModel.Advance
```

Vorschubbreite eines Zeichens in Layoutpixeln.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float of(char ch)` | Liefert den Vorschub. | `ch`: Zeichen | Breite in Pixeln (`>= 0`) | – |

## `BlurHash`

```text
final class BlurHash
```

BlurHash-Kodierung und -Dekodierung (`#1848`): winzige Platzhalter-Texte für Bilder, die noch laden (z. B. `LEHV6nWB2yk8pyo0adR*.7kCMdnj`). Reine Java-Umsetzung des öffentlich spezifizierten Formats (Basis-83, DCT-Komponenten in linearem sRGB).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isValid(String hash)` | Prüft, ob der Text ein gültiger BlurHash ist (Länge und Zeichensatz). | `hash`: Kandidat | `true` bei gültigem Hash | – |
| `static byte[] decode(String hash, int width, int height)` | Dekodiert einen BlurHash zu straightem RGBA8 (Alpha `255`). | `hash`: BlurHash<br>`width`: Zielbreite in Pixeln (`> 0`)<br>`height`: Zielhöhe in Pixeln (`> 0`) | RGBA-Bytes, Zeile für Zeile von oben | `IllegalArgumentException`: bei ungültigem Hash oder Maßen |
| `static String encode(byte[] rgba, int width, int height, int componentsX, int componentsY)` | Kodiert ein RGBA8-Bild zu einem BlurHash. | `rgba`: RGBA-Bytes (Alpha wird ignoriert), `width * height * 4` lang<br>`width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`componentsX`: horizontale Komponenten (`1..9`)<br>`componentsY`: vertikale Komponenten (`1..9`) | BlurHash der Länge `4 + 2 * componentsX * componentsY` | `IllegalArgumentException`: bei ungültigen Maßen |
| `static String averageColorHex(String hash)` | Liefert die mittlere Farbe eines BlurHashs (DC-Komponente) als `#RRGGBB`. | `hash`: gültiger BlurHash | Durchschnittsfarbe | – |

## `BossVitalBarWidget`

```text
final class BossVitalBarWidget extends UiNode
```

Boss-Lebensleiste mit Phasen-Kerben, Schildschicht und Namenstitel (`#1872`). Der Bildschirmrand (oben oder unten) ergibt sich aus `setAtBottom(boolean)`. Ein Phasenwechsel aktualisiert Badge und Aufblitzen im selben Aufruf.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BossVitalBarWidget(String title, double maxHealth, double... notches)` | Erzeugt die Leiste. | `title`: Boss-Name<br>`maxHealth`: Lebenspunkte<br>`notches`: Phasengrenzen als Anteile in `(0, 1)` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setAtBottom(boolean bottom)` | Setzt den Rand. | `bottom`: `true` = unterer Bildschirmrand | – | – |
| `void setPhaseListener(IntConsumer listener)` | Beobachter für Phasenwechsel. | `listener`: erhält die neue Phase ab 1 | – | – |
| `void setShield(double value, double max)` | Setzt die Rüstungsschicht. | `value`: Schild<br>`max`: Höchstwert | – | – |
| `void setHealth(double value)` | Setzt die Lebenspunkte und löst bei Überschreiten einer Kerbe den Phasenwechsel aus. | `value`: Lebenspunkte | – | – |
| `int phase()` | Aktuelle Phase ab 1. | – | Phase | – |
| `String badge()` | Badge-Text. | – | z. B. `"Phase 2/3"` | – |
| `double flash()` | Stärke des Kerben-Aufblitzens. | – | `[0, 1]` | – |
| `int flashedNotch()` | Index der blitzenden Kerbe (aufsteigend sortiert). | – | Index oder `-1` | – |
| `void update(double dt)` | – | `dt` | – | – |

## `BracketPairs`

```text
final class BracketPairs
```

Regenbogen-Klammerpaare und automatisches Schließen von Klammern, Anführungszeichen und `@->{ … }<<`-Blöcken (`#1259`). Klammern in Zeichenketten und Kommentaren zählen nicht.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<BracketPairs.Pair> pairs(CharSequence text)` | Findet alle Paare. | `text`: Quelltext | Paare, nach öffnender Klammer sortiert | – |
| `static List<RichCodeTextArea.Span> spans(String text)` | Liefert Farbspannen für `RichCodeTextArea#setHighlighter`; bei `@->{ }<<` werden die Delimiter mitgefärbt. | `text`: Quelltext | sortierte, überlappungsfreie Spannen | – |
| `static Optional<BracketPairs.Pair> activePair(CharSequence text, int caret)` | Liefert das aktive Paar: an oder direkt vor dem Cursor, sonst das innerste umschließende. | `text`: Quelltext<br>`caret`: Cursorposition | Paar oder leer | – |
| `static Optional<BracketPairs.AutoEdit> typed(String text, int caret, char typed)` | Berechnet das automatische Schließen für ein getipptes Zeichen. | `text`: Quelltext<br>`caret`: Cursorposition<br>`typed`: getipptes Zeichen | Änderung oder leer, wenn das Zeichen normal eingefügt werden soll | – |

## `BracketPairs.AutoEdit`

```text
static final record BracketPairs.AutoEdit
```

Ergebnis des automatischen Schließens.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `insert` | `String` | an der Cursorposition einzufügender Text (leer beim Überspringen) |
| `caretOffset` | `int` | Cursorbewegung relativ zur bisherigen Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AutoEdit(String insert, int caretOffset)` | – | `insert`<br>`caretOffset` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String insert()` | – | – | – | – |
| `int caretOffset()` | – | – | – | – |

## `BracketPairs.Pair`

```text
static final record BracketPairs.Pair
```

Ein zusammengehöriges Klammerpaar.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `open` | `int` | Index der öffnenden Klammer |
| `close` | `int` | Index der schließenden Klammer |
| `depth` | `int` | Verschachtelungsebene ab `0` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Pair(int open, int close, int depth)` | – | `open`<br>`close`<br>`depth` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int open()` | – | – | – | – |
| `int close()` | – | – | – | – |
| `int depth()` | – | – | – | – |

## `BrailleOutputAdapter`

```text
final class BrailleOutputAdapter implements AccessibilityBackend
```

Braille-Brücke (`#1902`): ein `AccessibilityBackend`, das sich vor das AT-SPI- bzw. UIA-Backend setzt und fokussierte Elemente und Ansagen gekürzt an dieses weitergibt. Die Braillezeile selbst bedient der Screenreader. Checkboxen tragen `[x]` bzw. `[ ]`, Menü-Entscheidungen ihre Position `(n/m)`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BrailleOutputAdapter(AccessibilityBackend delegate, int cells)` | Erzeugt die Brücke. | `delegate`: Plattform-Backend<br>`cells`: Zeichenzahl der Braillezeile (mindestens 10) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String format(AccessibilityNode node)` | Braille-Zeile eines Knotens. | `node`: Knoten | Statuszeichen und Text, gekürzt | – |
| `String platform()` | – | – | – | – |
| `void nodeCreated(AccessibilityNode node)` | – | `node` | – | – |
| `void nodeUpdated(AccessibilityNode before, AccessibilityNode after)` | – | `before`<br>`after` | – | – |
| `void nodeRemoved(int id)` | – | `id` | – | – |
| `void focusChanged(AccessibilityNode node)` | – | `node` | – | – |
| `void announce(int sourceId, String text, PlatformAccessibilityBridge.Politeness politeness)` | – | `sourceId`<br>`text`<br>`politeness` | – | – |

## `BreadcrumbBar`

```text
final class BreadcrumbBar extends UiNode
```

Brotkrumen-Leiste `Datei > Label > Block > Statement` über dem Editor (`#1256`). Ein Klick auf das Label-Segment öffnet die Liste der Geschwister-Labels; die Auswahl zentriert den Editor dort.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ROW_HEIGHT` | `float` | `22.0` | Höhe der Leiste und eines Menüeintrags. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BreadcrumbBar(SmartCodeTextArea editor, String file)` | Erzeugt die Leiste. | `editor`: Editor<br>`file`: Dateiname für das erste Segment | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<String> segments()` | Liefert die Segmente des Pfads zur Cursorzeile. | – | Datei, Label, Blöcke, Anweisung | – |
| `Rect2f segmentBounds(int index)` | Liefert das Rechteck eines Segments. | `index`: Position in `segments()` | Rechteck | – |
| `boolean isOpen()` | Prüft, ob die Label-Liste offen ist. | – | `true`, wenn offen | – |
| `Rect2f entryBounds(int index)` | Liefert das Rechteck eines Eintrags der offenen Label-Liste. | `index`: Position unter den Labels | Rechteck | – |
| `boolean dispatchMouseDown(float lx, float ly, int button)` | – | `lx`<br>`ly`<br>`button` | – | – |

## `BreadcrumbBarWidget`

```text
final class BreadcrumbBarWidget extends UiNode
```

Pfad-Leiste für tiefe Ordner- oder Codex-Pfade (`#1897`). Reicht der Platz nicht, wandern mittlere Segmente in ein `...`-Menü; erstes und letztes Segment bleiben bis zur `minimumWidth()` ungekürzt, erst darunter werden sie mit Auslassungszeichen beschnitten.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `OVERFLOW` | `String` | `"..."` | Text des Sammeleintrags. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BreadcrumbBarWidget(IntConsumer onSelect)` | Erzeugt die Leiste. | `onSelect`: erhält den gewählten Segmentindex | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setSegments(List<String> path)` | Setzt den Pfad. | `path`: Segmente | – | – |
| `float minimumWidth()` | Kleinste Breite, bei der erstes und letztes Segment ungekürzt sind. | – | Breite | – |
| `List<BreadcrumbBarWidget.Item> items()` | Sichtbare Einträge für die aktuelle Breite. | – | Einträge von links nach rechts | – |
| `List<Integer> hiddenSegments()` | Im Menü verborgene Segmente. | – | Segmentindizes | – |
| `boolean isOpen()` | Menüzustand. | – | `true`, wenn offen | – |
| `Rect2f menuBounds(int row)` | Rechteck eines Menüeintrags. | `row`: Position im Menü | Rechteck | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |
| `boolean dispatchMouseDown(float lx, float ly, int button)` | – | `lx`<br>`ly`<br>`button` | – | – |

## `BreadcrumbBarWidget.Item`

```text
static final record BreadcrumbBarWidget.Item
```

Sichtbarer Eintrag.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `text` | `String` | angezeigter Text |
| `segment` | `int` | Segmentindex, `-1` für das Menü |
| `bounds` | `Rect2f` | Rechteck |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Item(String text, int segment, Rect2f bounds)` | – | `text`<br>`segment`<br>`bounds` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String text()` | – | – | – | – |
| `int segment()` | – | – | – | – |
| `Rect2f bounds()` | – | – | – | – |

## `BubbleDialogueScreen`

```text
class BubbleDialogueScreen extends Screen
```

Comic/manga speech bubble dialogue screen (`Z = 200`) with dynamic sprite-targeting pointer tails, multi-bubble retain mode, and an integrated `Shift+B` interactive editor.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"bubble_dialogue"` | Canonical screen registry name. |
| `PRESETS_FILE_NAME` | `String` | `"bubble_layouts.json"` | Filename used to persist bubble layout overrides inside the saves directory. |
| `DEFAULT_BOX_W` | `float` | `540.0` | Default bubble width in logical pixels. |
| `DEFAULT_BOX_H` | `float` | `160.0` | Default bubble height in logical pixels. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BubbleDialogueScreen(ScriptSession session)` | Creates a `BubbleDialogueScreen` bound to `session` and loads saved presets if present. | `session`: active script session | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onShow()` | – | – | – | – |
| `void update(double dt)` | – | `dt` | – | – |
| `boolean toggleEditorMode()` | Toggles the integrated `Shift+B` bubble layout editor. | – | new editor active state | – |
| `void setEditorMode(boolean active)` | Enables or disables the integrated bubble layout editor. | `active`: editor active flag | – | – |
| `boolean isEditorActive()` | Returns whether the `Shift+B` bubble editor is currently active. | – | `true` if active | – |
| `void setRetainPreviousBubbles(boolean retainPreviousBubbles)` | Enables or disables retain mode (keeping prior speech bubbles visible simultaneously). | `retainPreviousBubbles`: `true` to retain prior bubbles | – | – |
| `boolean isRetainPreviousBubbles()` | Returns whether retain mode is active. | – | `true` if retain mode is active | – |
| `void clearRetainedBubbles()` | Clears all retained historical speech bubbles. | – | – | – |
| `void setLayoutPreset(String key, BubbleDialogueScreen.BubbleLayoutConfig config)` | Stores a layout preset by key (line ID or speaker ID) and updates the active bubble if matching. | `key`: line ID or speaker ID<br>`config`: layout coordinates | – | – |
| `BubbleDialogueScreen.BubbleLayoutConfig getLayoutPreset(String key)` | Retrieves a stored layout preset for `key`, or `null` if absent. | `key`: line ID or speaker ID | stored `BubbleLayoutConfig` or `null` | – |
| `Map<String, BubbleDialogueScreen.BubbleLayoutConfig> getLayoutPresets()` | Returns an unmodifiable view of all layout presets. | – | layout presets map | – |
| `BubbleDialogueScreen.BubbleEntry getActiveBubble()` | Returns the currently active speech bubble, or `null`. | – | active speech bubble | – |
| `List<BubbleDialogueScreen.BubbleEntry> getRetainedBubbles()` | Returns an unmodifiable list of retained prior speech bubbles (excluding current). | – | retained bubbles | – |
| `int getVisibleBubbleCount()` | Returns total visible bubbles (retained + active). | – | visible bubble count | – |
| `void handlePrimaryAdvance()` | Advances the active typewriter reveal or advances the script to the next line. | – | – | – |
| `void syncFromRuntime(boolean force)` | Synchronizes active and retained bubbles from `ScriptRuntime#getActiveDialogue()`. | `force`: `true` to rebuild even when prompt is unchanged | – | – |
| `BubbleDialogueScreen.BubbleLayoutConfig resolveLayoutForPrompt(ScriptRuntime.DialoguePrompt prompt)` | Computes the default or preset-overridden `BubbleLayoutConfig` for `prompt`. | `prompt`: dialogue prompt | resolved bubble layout configuration | – |
| `Vec2f resolveSpeakerAnchor(String speakerId)` | Resolves the logical screen anchor point for `speakerId` from `SceneController`. | `speakerId`: speaker character tag | screen-space tail target `Vec2f` | – |
| `void savePresetsToDisk()` | Persists current bubble layout presets to `savesDir/bubble_layouts.json`. | – | – | – |

## `BubbleDialogueScreen.BubbleEntry`

```text
static final record BubbleDialogueScreen.BubbleEntry
```

Rendered speech bubble entry (either currently active or retained from earlier lines).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `lineId` | `String` | dialogue line identifier |
| `speakerId` | `String` | speaker tag (nullable) |
| `speakerName` | `String` | resolved display name (nullable) |
| `speakerColorHex` | `String` | speaker accent hex color (nullable) |
| `text` | `String` | interpolated dialogue text |
| `layout` | `BubbleDialogueScreen.BubbleLayoutConfig` | bubble box and tail geometry |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BubbleEntry(String lineId, String speakerId, String speakerName, String speakerColorHex, String text, BubbleDialogueScreen.BubbleLayoutConfig layout)` | – | `lineId`<br>`speakerId`<br>`speakerName`<br>`speakerColorHex`<br>`text`<br>`layout` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String lineId()` | – | – | – | – |
| `String speakerId()` | – | – | – | – |
| `String speakerName()` | – | – | – | – |
| `String speakerColorHex()` | – | – | – | – |
| `String text()` | – | – | – | – |
| `BubbleDialogueScreen.BubbleLayoutConfig layout()` | – | – | – | – |

## `BubbleDialogueScreen.BubbleLayoutConfig`

```text
static final record BubbleDialogueScreen.BubbleLayoutConfig
```

Serializable speech bubble geometry and tail target coordinates in logical canvas pixels.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `boxX` | `float` | bubble left X |
| `boxY` | `float` | bubble top Y |
| `boxW` | `float` | bubble width |
| `boxH` | `float` | bubble height |
| `tailX` | `float` | tail tip X |
| `tailY` | `float` | tail tip Y |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BubbleLayoutConfig(float boxX, float boxY, float boxW, float boxH, float tailX, float tailY)` | – | `boxX`<br>`boxY`<br>`boxW`<br>`boxH`<br>`tailX`<br>`tailY` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean containsBox(float lx, float ly)` | Checks whether `(lx, ly)` falls inside the bubble rectangle. | `lx`: logical X coordinate<br>`ly`: logical Y coordinate | `true` if `(lx, ly)` falls inside the bubble rectangle | – |
| `boolean isNearTailTip(float lx, float ly, float radius)` | Checks whether `(lx, ly)` is within grab radius of the tail tip. | `lx`: logical X coordinate<br>`ly`: logical Y coordinate<br>`radius`: hit grab radius | `true` if `(lx, ly)` is within grab radius of the tail tip | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float boxX()` | – | – | – | – |
| `float boxY()` | – | – | – | – |
| `float boxW()` | – | – | – | – |
| `float boxH()` | – | – | – | – |
| `float tailX()` | – | – | – | – |
| `float tailY()` | – | – | – | – |

## `CameraRail`

```text
final class CameraRail
```

Kamerafahrt durch Stützpunkte als Catmull-Rom- oder kubische Bezier-Kurve in 3D (2D: `z = 0`), nach Bogenlänge parametrisiert (`#1324`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CameraRail(CameraRail.Kind kind, List<CameraRail.Anchor> anchors)` | Erzeugt eine Fahrt. | `kind`: Kurventyp<br>`anchors`: mindestens zwei Stützpunkte | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<CameraRail.Anchor> anchors()` | Liefert die Stützpunkte. | – | unveränderliche Kopie | – |
| `void setAnchor(int index, CameraRail.Anchor anchor)` | Ersetzt einen Stützpunkt und berechnet die Bogenlänge neu. | `index`: Index<br>`anchor`: neuer Punkt | – | – |
| `double length()` | Gesamtlänge der Fahrt. | – | Länge | – |
| `double[] positionAtParameter(double u)` | Parameterbereich ist `[0, Stützpunkte - 1]`. | `u`: Parameter | Position `{x, y, z}` | – |
| `double[] positionAtDistance(double distance)` | Position nach zurückgelegter Strecke. | `distance`: Strecke, wird auf die Länge begrenzt | Position | – |
| `double[] positionAtTime(double seconds, double speed)` | Position bei konstanter Zielgeschwindigkeit. | `seconds`: Zeit seit Start<br>`speed`: Einheiten je Sekunde | Position | – |

## `CameraRail.Anchor`

```text
static final record CameraRail.Anchor
```

Stützpunkt; Anfasser sind Versätze zum Punkt und wirken nur bei `Kind#BEZIER`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | x |
| `y` | `double` | y |
| `z` | `double` | z |
| `inX` | `double` | eingehender Anfasser x |
| `inY` | `double` | eingehender Anfasser y |
| `outX` | `double` | ausgehender Anfasser x |
| `outY` | `double` | ausgehender Anfasser y |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Anchor(double x, double y, double z, double inX, double inY, double outX, double outY)` | – | `x`<br>`y`<br>`z`<br>`inX`<br>`inY`<br>`outX`<br>`outY` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double z()` | – | – | – | – |
| `double inX()` | – | – | – | – |
| `double inY()` | – | – | – | – |
| `double outX()` | – | – | – | – |
| `double outY()` | – | – | – | – |

## `CameraRail.Kind`

```text
static final enum CameraRail.Kind
```

Kurventyp.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CATMULL_ROM` | Glatt durch alle Stützpunkte. |
| `BEZIER` | Kubisch mit freien Anfassern je Stützpunkt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CameraRail.Kind[] values()` | – | – | – | – |
| `static CameraRail.Kind valueOf(String name)` | – | `name` | – | – |

## `CameraRailEditor`

```text
class CameraRailEditor extends UiNode
```

Editor über der Bühnenvorschau (`#1324`): Stützpunkte und Bezier-Anfasser direkt ziehen (Koordinaten relativ zur linken oberen Ecke), darunter der Geschwindigkeits-Graph über der Fahrzeit.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `GRAPH_HEIGHT` | `float` | `80.0` | Höhe des Geschwindigkeits-Graphen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CameraRailEditor(CameraRail rail)` | Erzeugt den Editor. | `rail`: bearbeitete Fahrt | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setSpeed(double value)` | Setzt die Zielgeschwindigkeit. | `value`: Einheiten je Sekunde, größer 0 | – | – |
| `double[] speedGraph(int steps)` | Gemessene Geschwindigkeit der Vorschaufahrt in gleichen Zeitschritten (Daten des Graphen). | `steps`: Anzahl Schritte | Einheiten je Sekunde je Schritt | – |

## `ChapterBannerOverlay`

```text
class ChapterBannerOverlay extends Screen
```

Transient chapter title banner overlay (`#0366`, e.g., `"Kapitel 2 — Der dunkle Wald"`) fading out automatically after a configured duration and immediately skippable.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"chapter_banner"` | Canonical screen registry name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ChapterBannerOverlay()` | Creates a non-modal chapter banner overlay (`Z = 510`). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void showBanner(String title, String subtitle, double durationSec)` | Displays a chapter banner for `durationSec` seconds. | `title`: chapter headline<br>`subtitle`: optional chapter subtitle<br>`durationSec`: total visible duration in seconds | – | – |
| `void skip()` | Immediately hides the chapter banner (e.g. when player clicks Skip). | – | – | – |
| `void update(double dt)` | – | `dt` | – | – |
| `boolean isBannerActive()` | Returns whether a banner is currently displayed. | – | `true` if active and visible | – |
| `float getBannerAlpha()` | Returns current banner alpha in `[0, 1]`. | – | card opacity | – |

## `ChapterSelectScreen`

```text
class ChapterSelectScreen extends Screen
```

Chapter Selection modal screen (`Z = 460`) listing registered `ChapterRegistry` chapters, disabling locked chapters and jumping cleanly to unlocked chapter entry labels.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"chapter_select"` | Canonical screen registry name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ChapterSelectScreen(ChapterRegistry chapterRegistry, ScriptSession session, ScreenManager screenManager)` | Creates a `ChapterSelectScreen`. | `chapterRegistry`: chapter registry<br>`session`: active script session<br>`screenManager`: UI screen manager | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onShow()` | – | – | – | – |
| `void refreshChapters()` | Rebuilds interactive chapter buttons from `ChapterRegistry`. | – | – | – |

## `Checkbox`

```text
class Checkbox extends UiNode
```

Focusable boolean checkbox widget supporting mouse clicks and keyboard `Space`/`Enter`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Checkbox()` | Creates an unchecked `Checkbox` with an empty label. | – | – |
| `Checkbox(String label)` | Creates an unchecked `Checkbox` with the specified label. | `label`: display text | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String getLabel()` | Returns the display label. | – | display label | – |
| `Checkbox setLabel(String label)` | Sets the display label. | `label`: label text (null treated as empty string) | `this` | – |
| `boolean isChecked()` | Returns whether the checkbox is checked. | – | `true` if checked | – |
| `Checkbox setChecked(boolean checked)` | Sets checked state without invoking `onChanged`. | `checked`: target state | `this` | – |
| `Checkbox setChecked(boolean checked, boolean notify)` | Sets checked state and optionally notifies `onChanged`. | `checked`: target state<br>`notify`: whether to fire change listener | `this` | – |
| `boolean toggle()` | Toggles checked state if enabled and notifies `onChanged`. | – | updated checked state | – |
| `Checkbox setOnChanged(Consumer<Boolean> onChanged)` | Registers a callback invoked when checked state changes via interaction. | `onChanged`: change listener (nullable) | `this` | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |

## `ChoiceMenuScreen`

```text
class ChoiceMenuScreen extends Screen
```

Branching choice menu overlay screen (`Z = 300`) rendering `ScriptRuntime.MenuPrompt` options, hiding invisible options, graying out disabled options, and displaying a live `Bar` countdown timer for timed choices.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"choice_menu"` | Canonical screen registry name. |
| `LONG_LIST_THRESHOLD` | `int` | `4` | Ab dieser Anzahl sichtbarer Optionen ordnet das Querformat die Liste zweispaltig an. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ChoiceMenuScreen(ScriptSession session)` | Creates a `ChoiceMenuScreen` bound to `session`. | `session`: active script session | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onShow()` | – | – | – | – |
| `void update(double dt)` | – | `dt` | – | – |
| `void syncFromRuntime(boolean forceRebuild)` | Rebuilds visible choice buttons and updates the countdown `Bar` from `ScriptRuntime#getActiveMenu()`. | `forceRebuild`: `true` to force button reconstruction | – | – |
| `void setStatPreview(int optionIndex, List<ChoiceStatPreviewBadge.Effect> effects)` | Hinterlegt die angekündigten Wirkungen einer Option (`#1900`). | `optionIndex`: 0-basierter Optionsindex<br>`effects`: Wirkungen, leer entfernt den Hinweis | – | – |
| `void bindStatHintPreference(PreferencesState preferences)` | Koppelt die Hinweise an die Spoiler-Einstellung (`#1900`). | `preferences`: Einstellungen | – | – |
| `void layout(float logicalWidth, float logicalHeight)` | – | `logicalWidth`<br>`logicalHeight` | – | – |
| `List<TextButton> getOptionButtons()` | Returns an unmodifiable list of currently rendered visible choice buttons. | – | visible option buttons | – |
| `Bar getTimeoutBar()` | Returns the countdown timer progress bar widget. | – | timeout bar widget | – |
| `TextWidget getCaptionLabel()` | Returns the optional menu caption label widget. | – | caption label | – |
| `void setNumericHotkeysEnabled(boolean enabled)` | Enables or disables `1..9` numeric hotkeys for selecting visible options (`#0406`). | `enabled`: `true` to allow numeric choice shortcuts | – | – |
| `boolean isNumericHotkeysEnabled()` | Returns whether numeric choice hotkeys are enabled. | – | `true` if enabled | – |
| `boolean handleNumericHotkey(int digit1To9)` | Attempts to activate option `digit1To9` (1-based) via numeric hotkey (`#0406`). | `digit1To9`: key digit in `[1..9]` | `true` if a matching enabled option was triggered | – |
| `void setDisabledReason(int optionIndex, String reason)` | Configures an explanatory tooltip displayed on a disabled choice option (`#0390`). | `optionIndex`: original 0-based choice option index<br>`reason`: human-readable lock explanation (e.g., `"Requires Courage >= 20"`) | – | – |
| `void setChoiceBadge(int optionIndex, String badge)` | Configures an optional prefix badge icon/label next to a choice option (`#0405`). | `optionIndex`: original 0-based choice option index<br>`badge`: badge token (e.g., `"[♥]"` or `"[★]"`) | – | – |
| `void bindChoiceHistory(PersistentAccess persistent, String labelScope)` | Binds persistent choice history tracking for visual marking of previously chosen options (`#0422`). | `persistent`: persistent storage<br>`labelScope`: logical menu scope label | – | – |

## `ChoiceStatPreviewBadge`

```text
final class ChoiceStatPreviewBadge extends UiNode
```

Konsequenz- bzw. Affinitäts-Hinweis an einer Menü-Entscheidung (`#1900`). Die Plakette liegt innerhalb der Schaltfläche und belegt keinen Layout-Platz; die Sichtbarkeit folgt live der Spoiler-Einstellung.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ChoiceStatPreviewBadge(List<ChoiceStatPreviewBadge.Effect> effects, PreferencesState preferences)` | Erzeugt die Plakette. | `effects`: Wirkungen<br>`preferences`: Einstellungen mit dem Spoiler-Schalter | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String text()` | Angezeigter Text. | – | z. B. `"♥ Vertrauen +2"` | – |
| `boolean isVisible()` | – | – | – | – |

## `ChoiceStatPreviewBadge.Effect`

```text
static final record ChoiceStatPreviewBadge.Effect
```

Angekündigte Wirkung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `icon` | `String` | Symbol, z. B. `"♥"` |
| `stat` | `String` | Name des Werts |
| `delta` | `int` | Veränderung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Effect(String icon, String stat, int delta)` | – | `icon`<br>`stat`<br>`delta` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String icon()` | – | – | – | – |
| `String stat()` | – | – | – | – |
| `int delta()` | – | – | – | – |

## `ClosableTabBarWidget`

```text
class ClosableTabBarWidget extends UiNode
```

Reiterleiste (`#1888`) mit Drag-Umsortieren, Schließen per Mittelklick oder Kreuz, Schmutzig-Stern, horizontalem Scrollen und Überlauf-Menü. Inhalte hängen an der Tab-ID, nie am Index.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BAR_HEIGHT` | `float` | `36.0` | Höhe der Leiste. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ClosableTabBarWidget()` | Erzeugt eine leere Leiste. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addTab(String id, String title, UiNode content)` | Fügt einen Reiter hinten an. | `id`: eindeutige ID<br>`title`: Beschriftung<br>`content`: Inhalt | – | – |
| `void activate(String id)` | Aktiviert einen Reiter. | `id`: Tab-ID | – | – |
| `void close(String id)` | Schließt einen Reiter; der Nachbar wird aktiv. | `id`: Tab-ID | – | – |
| `void move(String id, int newIndex)` | Verschiebt einen Reiter. | `id`: Tab-ID<br>`newIndex`: Zielindex | – | – |
| `void setDirty(String id, boolean dirty)` | Setzt den Schmutzig-Stern. | `id`: Tab-ID<br>`dirty`: ungespeicherte Änderungen | – | – |
| `void setOnClose(Consumer<String> listener)` | Rückruf nach dem Schließen. | `listener`: erhält die Tab-ID | – | – |
| `List<String> tabIds()` | Tab-IDs in Anzeigereihenfolge. | – | IDs | – |
| `String activeId()` | Aktive Tab-ID. | – | ID, leer ohne Reiter | – |
| `UiNode contentOf(String id)` | Inhalt eines Reiters. | `id`: Tab-ID | Inhalt oder `null` | – |
| `UiNode headerOf(String id)` | Reiterkopf (fokussierbar). | `id`: Tab-ID | Kopf oder `null` | – |
| `String labelOf(String id)` | Beschriftung samt Schmutzig-Stern. | `id`: Tab-ID | Text | – |
| `boolean hasOverflow()` | Ob das Überlauf-Menü angeboten wird. | – | `true`, wenn nicht alle Reiter passen | – |
| `void toggleMenu()` | Öffnet oder schließt das Überlauf-Menü. | – | – | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |
| `void update(double dt)` | – | `dt` | – | – |

## `ClosedCaptionOverlayScreen`

```text
class ClosedCaptionOverlayScreen extends Screen
```

Non-modal bottom-anchored overlay (`Z = Z_TOAST - 10`) displaying up to `{@value #MAX_VISIBLE_CAPTIONS}` active closed captions from `ClosedCaptionQueue`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"closed_captions"` | Canonical screen registry name. |
| `MAX_VISIBLE_CAPTIONS` | `int` | `3` | Maximum number of caption lines displayed simultaneously. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ClosedCaptionOverlayScreen(ClosedCaptionQueue queue)` | Creates a `ClosedCaptionOverlayScreen` backed by `queue`. | `queue`: closed-caption queue supplying active captions (must not be `null`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void update(double dt)` | – | `dt` | – | – |
| `void syncFromQueue()` | Synchronizes displayed caption widgets with `ClosedCaptionQueue#getVisibleCaptions()`, retaining at most `{@value #MAX_VISIBLE_CAPTIONS}` newest captions and hiding when empty. | – | – | – |
| `List<TextWidget> getCaptionWidgets()` | Returns the immutable list of reusable caption row widgets. | – | caption row widgets | – |
| `void setStyler(SpeakerCaptionStyler captionStyler)` | Aktiviert sprecherfarbcodierte Captions (`#1849`); `null` stellt die bisherige Darstellung wieder her. | `captionStyler`: Styler oder `null` | – | – |

## `CodeFoldRange`

```text
final record CodeFoldRange
```

Faltbarer Bereich eines `.vjava`-Dokuments, berechnet aus dem fehlertoleranten Syntaxbaum (`#1248`): `label`, `menu`, `screen`, `transform` und Java-Blöcke `@->{ … }<<`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `startLine` | `int` | 1-basierte Kopfzeile (bleibt sichtbar) |
| `endLine` | `int` | letzte versteckte Zeile (inklusive) |
| `statements` | `int` | Anzahl der Statements im Bereich (bei Java-Blöcken: nicht leere Code-Zeilen) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CodeFoldRange(int startLine, int endLine, int statements)` | – | `startLine`<br>`endLine`<br>`statements` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String preview()` | Einzeilige Vorschau des zugeklappten Bereichs. | – | z. B. `... (14 Statements)` | – |
| `static List<CodeFoldRange> compute(String source)` | Berechnet alle faltbaren Bereiche. | `source`: Dokumenttext mit `\n`-Zeilenenden | Bereiche, nach Kopfzeile sortiert, je Kopfzeile höchstens einer | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int startLine()` | – | – | – | – |
| `int endLine()` | – | – | – | – |
| `int statements()` | – | – | – | – |

## `CodeMinimap`

```text
final class CodeMinimap extends UiNode
```

Verkleinerte Code-Übersicht rechts neben einer `FoldingCodeView` mit Fehler-, Breakpoint- und Git-Markierungen; Klicken und Ziehen scrollt den Editor (`#1250`). Code und Marker werden nur bei geändertem Dokument, Markern oder geänderter Größe in eine Textur gerastert (eine Texturzeile je Pixelzeile). Pro Frame entstehen daher unabhängig von der Dokumentlänge genau zwei Quads. Der GL-Kontext muss beim Rendern und bei `dispose()` aktuell sein.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_WIDTH` | `float` | `90.0` | Bevorzugte Breite in logischen Pixeln. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CodeMinimap(FoldingCodeView editor)` | Erzeugt die Minimap zu einem Editor. | `editor`: Editor, der gescrollt wird | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setMarkers(Collection<CodeMinimap.Marker> newMarkers)` | Setzt alle Markierungen. | `newMarkers`: Markierungen | – | – |
| `float pixelsPerLine()` | Höhe, die eine Dokumentzeile in der Minimap einnimmt. | – | logische Pixel (höchstens 2) | – |
| `int lineAt(float ly)` | Dokumentzeile unter einer y-Koordinate. | `ly`: y in Canvas-Koordinaten | 1-basierte, auf das Dokument begrenzte Zeile | – |
| `int bakeCount()` | Anzahl bisheriger Textur-Rasterungen (steigt nicht beim Scrollen). | – | Zähler | – |
| `void dispose()` | Gibt die Textur frei. | – | – | – |

## `CodeMinimap.Marker`

```text
static final record CodeMinimap.Marker
```

Markierung einer Zeile.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `line` | `int` | 1-basierte Zeile |
| `kind` | `CodeMinimap.MarkerKind` | Art |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Marker(int line, CodeMinimap.MarkerKind kind)` | – | `line`<br>`kind` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int line()` | – | – | – | – |
| `CodeMinimap.MarkerKind kind()` | – | – | – | – |

## `CodeMinimap.MarkerKind`

```text
static final enum CodeMinimap.MarkerKind
```

Art einer Markierung; spätere Werte überdecken frühere in derselben Spur.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GIT_ADDED` | Hinzugefügte Zeile (linke Spur). |
| `GIT_MODIFIED` | Geänderte Zeile (linke Spur). |
| `GIT_DELETED` | Gelöschte Zeile (linke Spur). |
| `WARNING` | Linter-Warnung (rechte Spur). |
| `BREAKPOINT` | Breakpoint (rechte Spur). |
| `ERROR` | Linter-Fehler (rechte Spur). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CodeMinimap.MarkerKind[] values()` | – | – | – | – |
| `static CodeMinimap.MarkerKind valueOf(String name)` | – | `name` | – | – |
| `String colorHex()` | Farbe der Markierung. | – | Hex-Farbe | – |

## `CodexScreen`

```text
class CodexScreen extends Screen
```

In-game Codex / Glossary modal screen (`Z = 460`) displaying unlocked lore entries, `"Neu"` unread badges cleared on selection, and locked placeholders without leaking content.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"codex"` | Canonical screen registry name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CodexScreen(CodexGlossaryManager codexManager, ScreenManager screenManager)` | Creates a `CodexScreen` bound to `codexManager` and `screenManager`. | `codexManager`: glossary state manager<br>`screenManager`: UI screen manager | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onShow()` | – | – | – | – |
| `void openEntry(String entryId)` | Selects an entry by ID if unlocked, marks it read, and refreshes displayed details. | `entryId`: target codex entry identifier | – | – |
| `void refreshEntries()` | Rebuilds the entry list and selected detail card from `CodexGlossaryManager`. | – | – | – |
| `TextWidget getDetailBodyWidget()` | Liefert den Volltext der Detailkarte (Ziel des Leselineals, `#1906`). | – | Text-Widget | – |

## `CollaborationPresence`

```text
final class CollaborationPresence extends UiNode implements AutoCloseable
```

Live-Präsenz im Editor (`#1317`): farbige Cursor, Markierungen und geöffnete Labels verbundener Autoren sowie ein Follow-Modus. Übertragung als JSON-Zeilen über TCP mit gemeinsamem Token.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CollaborationPresence(InetAddress host, int port, String token, SplitEditorManager editors, Function<String, SplitEditorDocument> loader)` | Verbindet mit einem Vermittler. | `host`: Adresse<br>`port`: Port<br>`token`: gemeinsames Geheimnis<br>`editors`: eigene Editorfläche<br>`loader`: öffnet ein Dokument zum Pfad | `IOException`: bei Verbindungsfehlern oder falschem Token |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void publish(CollaborationPresence.Presence presence)` | Sendet die eigene Präsenz. | `presence`: Meldung | – | – |
| `void follow(String author)` | Folgt einem Autor oder beendet das Folgen. | `author`: Name, `null` = aus | – | – |
| `Map<String, CollaborationPresence.Presence> others()` | Liefert die bekannten Teilnehmer. | – | Name zu letzter Meldung | – |
| `void pump()` | Wendet eingegangene Meldungen an; gehört in jeden Frame. | – | – | – |
| `void update(double dt)` | – | `dt` | – | – |
| `void close()` | – | – | – | `IOException` |

## `CollaborationPresence.Presence`

```text
static final record CollaborationPresence.Presence
```

Präsenzmeldung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `author` | `String` | Name |
| `color` | `String` | Farbe `#rrggbb` |
| `file` | `String` | offene Datei |
| `cursor` | `int` | Cursor-Offset |
| `selection` | `int` | Beginn der Markierung (gleich `cursor` = keine) |
| `label` | `String` | geöffnetes Label oder leer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Presence(String author, String color, String file, int cursor, int selection, String label)` | – | `author`<br>`color`<br>`file`<br>`cursor`<br>`selection`<br>`label` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String author()` | – | – | – | – |
| `String color()` | – | – | – | – |
| `String file()` | – | – | – | – |
| `int cursor()` | – | – | – | – |
| `int selection()` | – | – | – | – |
| `String label()` | – | – | – | – |

## `CollaborationPresence.Relay`

```text
static final class CollaborationPresence.Relay implements AutoCloseable
```

Vermittler zwischen den Teilnehmern.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Relay(InetAddress bind, int port, String token)` | Öffnet den Vermittler. | `bind`: Adresse, z. B. Loopback<br>`port`: Port, 0 = frei<br>`token`: gemeinsames Geheimnis | `IOException`: falls der Port nicht geöffnet werden kann |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int port()` | Liefert den Port. | – | Port | – |
| `void close()` | – | – | – | `IOException` |

## `ColorPickerDock`

```text
class ColorPickerDock extends UiNode
```

Schwebendes Farb- und Gradient-Dock (`#1330`): OKLCH-/HSB-Farbrad, Harmonien, Abgleich mit Charakter-Paletten und Kopieren der Gradient-Stops als Hex-Array, CSS oder Theme-Token.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ColorPickerDock(Consumer<String> clipboard)` | Erzeugt das Dock. | `clipboard`: Ziel der Kopierfunktion, z. B. die GLFW-Zwischenablage | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setColor(OklchColor value)` | Wählt die Grundfarbe und erzeugt die Stops neu. | `value`: Farbe | – | – |
| `void setHarmony(ColorPickerDock.Harmony value)` | Wählt die Harmonie. | `value`: Harmonie | – | – |
| `List<String> stops()` | Liefert die Gradient-Stops. | – | Hex-Farben | – |
| `void addPalette(String character, List<String> colors)` | Hinterlegt die Palette eines Charakters. | `character`: Name<br>`colors`: Hex-Farben | – | – |
| `Optional<ColorPickerDock.PaletteMatch> nearestPaletteColor()` | Sucht die ähnlichste Charakterfarbe zur Grundfarbe. | – | Treffer oder leer ohne Paletten | – |
| `String format(ColorPickerDock.Format format)` | Formatiert die Stops. | `format`: Format | Text | – |
| `void copy(ColorPickerDock.Format format)` | Kopiert die Stops. | `format`: Format | – | – |
| `List<TextButton> copyButtons()` | Liefert die Kopier-Schaltflächen in der Reihenfolge von `Format`. | – | Schaltflächen | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |
| `static ColorPickerDock forWindow(long window)` | Erzeugt ein Dock, das in die System-Zwischenablage kopiert. | `window`: GLFW-Fenster | Dock | – |

## `ColorPickerDock.Format`

```text
static final enum ColorPickerDock.Format
```

Kopierformat.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HEX_ARRAY` | JSON-Array aus Hex-Werten. |
| `CSS` | CSS `linear-gradient`. |
| `THEME_TOKENS` | `--gradient-n`-Token für `UiThemeTokenSheet`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ColorPickerDock.Format[] values()` | – | – | – | – |
| `static ColorPickerDock.Format valueOf(String name)` | – | `name` | – | – |

## `ColorPickerDock.Harmony`

```text
static final enum ColorPickerDock.Harmony
```

Farbharmonie.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `COMPLEMENT` | Komplementär. |
| `TRIAD` | Triade. |
| `ANALOGOUS` | Analog. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ColorPickerDock.Harmony[] values()` | – | – | – | – |
| `static ColorPickerDock.Harmony valueOf(String name)` | – | `name` | – | – |

## `ColorPickerDock.PaletteMatch`

```text
static final record ColorPickerDock.PaletteMatch
```

Nächste gespeicherte Charakterfarbe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `character` | `String` | Charakter |
| `hex` | `String` | Farbe |
| `distance` | `double` | OKLab-Abstand |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PaletteMatch(String character, String hex, double distance)` | – | `character`<br>`hex`<br>`distance` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String character()` | – | – | – | – |
| `String hex()` | – | – | – | – |
| `double distance()` | – | – | – | – |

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

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `CreditsScreen setSections(List<CreditsScreen.CreditSection> newSections)` | Populates sections for the scrolling credits roll. | `newSections`: ordered credits sections | `this` | – |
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
