# `de.swfdtf.ui`: GamepadChordHintBar bis MultiModeCommandPalette.Entry

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `GamepadChordHintBar`

```text
final class GamepadChordHintBar extends Screen
```

Chord-Leiste für Gamepads (`#1990`): Solange `LB` oder `LT` gehalten wird, zeigt sie die Zweitbelegung und führt sie aus. Beim Loslassen verschwindet sie im selben Frame.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"chord_hints"` | Name in der Screen-Registry. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GamepadChordHintBar(List<GamepadChordHintBar.Chord> chords)` | Erzeugt die Leiste. | `chords`: Belegung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean observe(InputManager input, boolean act)` | Wertet das Gamepad aus: blendet ein und aus und löst Chords aus. | `input`: Eingaben dieses Frames<br>`act`: ob Chords auslösen dürfen (nicht über einem modalen Screen) | ob ein Modifikator gehalten wird (die Tasten gehören dann der Leiste) | – |
| `boolean tapped()` | Ob `LB` in diesem Frame ohne Chord losgelassen wurde; dann gilt die Tipp-Belegung. | – | `true` beim Tippen | – |
| `List<String> shownLabels()` | Aufschriften der gerade gezeigten Chords. | – | Texte, leer ohne Modifikator | – |

## `GamepadChordHintBar.Chord`

```text
static final record GamepadChordHintBar.Chord
```

Zweitbelegung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `modifier` | `GamepadChordHintBar.Modifier` | gehaltene Taste |
| `button` | `int` | GLFW-Gamepad-Taste |
| `label` | `String` | Aufschrift |
| `action` | `Runnable` | Aktion |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Chord(GamepadChordHintBar.Modifier modifier, int button, String label, Runnable action)` | – | `modifier`<br>`button`<br>`label`<br>`action` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `GamepadChordHintBar.Modifier modifier()` | – | – | – | – |
| `int button()` | – | – | – | – |
| `String label()` | – | – | – | – |
| `Runnable action()` | – | – | – | – |

## `GamepadChordHintBar.Modifier`

```text
static final enum GamepadChordHintBar.Modifier
```

Modifikatortaste.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LB` | Linke Schultertaste. |
| `LT` | Linker Trigger. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GamepadChordHintBar.Modifier[] values()` | – | – | – | – |
| `static GamepadChordHintBar.Modifier valueOf(String name)` | – | `name` | – | – |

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
| `void setFrameSize(int width, int height)` | Meldet die Framebuffer-Größe, nach der sich Geräteprofil und Mindestschrift richten (`#1958`). | `width`: Breite in Pixeln<br>`height`: Höhe in Pixeln | – | – |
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

## `GazeDwellInputAdapter`

```text
final class GazeDwellInputAdapter
```

Blick- und Verweil-Klick (`#1954`): nimmt Koordinaten eines Eye-Trackers oder einer Kopf-Maus, glättet das Zittern, hält die Fixation in einem `{@value #JITTER_RADIUS}` px-Radius fest und klickt nach der Verweilzeit über den `ScreenManager`. Ein Ring am Blickpunkt zeigt den Fortschritt. Nach einem Klick muss der Blick den Radius verlassen, ehe erneut ausgelöst wird.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `JITTER_RADIUS` | `float` | `24.0` | Zitter-Radius in logischen Pixeln. |
| `MIN_DWELL_SECONDS` | `double` | `0.3` | Kürzeste Verweilzeit. |
| `MAX_DWELL_SECONDS` | `double` | `2.0` | Längste Verweilzeit. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GazeDwellInputAdapter(ScreenManager screens, double dwellSeconds)` | Erzeugt den Adapter. | `screens`: Ziel der Klicks<br>`dwellSeconds`: Verweilzeit von 0,3 bis 2,0 s | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setDwellSeconds(double seconds)` | Ändert die Verweilzeit. | `seconds`: Sekunden | – | – |
| `double progress()` | Fortschritt der laufenden Fixation. | – | 0 bis 1 | – |
| `Screen indicator()` | Fortschrittsanzeige; vom Aufrufer beim `ScreenManager` zu zeigen. | – | Overlay | – |
| `boolean sample(float gazeX, float gazeY, double dt)` | Verarbeitet eine Messung. | `gazeX`: Canvas-X<br>`gazeY`: Canvas-Y<br>`dt`: Sekunden seit der letzten Messung | `true`, wenn jetzt geklickt wurde | – |
| `void lost()` | Der Tracker hat den Blick verloren. | – | – | – |

## `GazeEdgeScroller`

```text
final class GazeEdgeScroller
```

Blick in die unteren oder oberen 12 % einer Liste scrollt mit 180 px/s (`#2475`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GazeEdgeScroller(VirtualScrollView view)` | Erzeugt die Instanz. | `view`: gesteuerte Liste | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void update(float gazeX, float gazeY, double dtSeconds)` | Einmal pro Frame aufrufen. | `gazeX`: Blick X<br>`gazeY`: Blick Y<br>`dtSeconds`: Frame-Dauer | – | – |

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
| `NativeWindowBackend.Input input(long window)` | – | `window` | – | – |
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

## `HeadRotationKnob`

```text
final class HeadRotationKnob extends UiNode
```

Azimut-Regler im Audio-Inspector (`#2177`): Ziehen dreht den virtuellen Kopf des laufenden Decoders.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HeadRotationKnob(AmbisonicDecoder decoder)` | Erzeugt den Regler. | `decoder`: laufender Ambisonics-Decoder | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double azimuthDegrees()` | Blickrichtung. | – | Grad nach links, `-180..180` | – |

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

## `HoldDeleteButton`

```text
final class HoldDeleteButton extends TextButton
```

Textknopf mit Bestätigungsbalken für unwiderrufliche Aktionen (`#2592`): Maus, Finger, Taste oder Gamepad-A müssen so lange halten, wie `InputTiming` vorgibt. `click()` löst sofort aus; so bedienen Verweil-Klick und Switch-Scan den Knopf, die nicht halten können.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HoldDeleteButton(String label, Runnable action)` | Erzeugt den Knopf. | `label`: Beschriftung<br>`action`: Aktion nach vollem Halten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double holdSeconds()` | Nötige Haltedauer. | – | Sekunden | – |
| `double progress()` | Füllstand des Balkens. | – | `[0, 1]` | – |
| `void release()` | Bricht das Halten ab. | – | – | – |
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

## `InlineStickerPickerPopup`

```text
final class InlineStickerPickerPopup extends Screen
```

Sticker-Auswahl für Chat- und Handy-Screens (`#1999`): Kategorien und zuletzt Benutzte; Pfeiltasten wählen im Raster, Enter fügt ein, Tab wechselt die Kategorie. Eingefügt wird der animierte Text-Tag des Stickers. Im Skript öffnet ihn die Screen-Aktion `StickerPicker("variable")`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"sticker_picker"` | Name in der Screen-Registry. |
| `RECENT` | `String` | `"Zuletzt"` | Kategorie der zuletzt Benutzten. |
| `COLUMNS` | `int` | `4` | Spalten im Raster. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InlineStickerPickerPopup(ScreenManager screens, PersistentAccess store)` | Erzeugt die Auswahl mit den eingebauten Stickern. | `screens`: Screen-Stack<br>`store`: Profilspeicher für „Zuletzt“ | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void open(Consumer<String> onPick)` | Öffnet die Auswahl. | `onPick`: Empfänger des Sticker-Tags | – | – |
| `List<String> recent()` | Zuletzt benutzte Sticker, neuester zuerst. | – | Tags | – |
| `String category()` | Gezeigte Kategorie. | – | Name | – |
| `List<String> stickers()` | Sticker der gezeigten Kategorie. | – | Tags | – |
| `int selectedIndex()` | Gewählte Rasterposition. | – | Index | – |

## `InputHistoryOverlay`

```text
class InputHistoryOverlay extends UiNode
```

Eingabeverlauf wie im Trainingsmodus (`#2454`): je Zustand ein Eintrag mit Dauer in Ticks, höchstens 120. Gehaltene Eingaben erzeugen keine neuen Objekte.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_ENTRIES` | `int` | `120` | Größte Zahl der Einträge. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InputHistoryOverlay()` | Erzeugt einen leeren Verlauf. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void tick(String symbol)` | Einmal pro Tick aufrufen. | `symbol`: gehaltene Eingabe, etwa `"↓"`; leer für keine | – | – |
| `List<String> lines()` | Liefert die Zeilen, neueste zuerst. | – | Texte wie `[↓ 20]` | – |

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

## `InputTimingAccessibilityPanel`

```text
final class InputTimingAccessibilityPanel extends Screen
```

Regler für Doppelklick-Fenster, Tastenwiederholung und Long-Press (`#1996`). Jede Änderung gilt sofort.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"input_timing"` | Name in der Screen-Registry. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InputTimingAccessibilityPanel(PreferencesState preferences, ScreenManager screens)` | Erzeugt das Panel. | `preferences`: Einstellungen<br>`screens`: Screen-Stack | – |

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

## `KaraokeCaption`

```text
final class KaraokeCaption extends TextWidget
```

Untertitel mit Wort-für-Wort-Farbwischer (`#2129`) nach den Zeitmarken des Forced Alignment.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `KaraokeCaption(List<ForcedAligner.WordSpan> words, String colorHex)` | Erzeugt den Untertitel. | `words`: Wörter mit Start und Ende<br>`colorHex`: Farbe bereits gesprochener Zeichen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int filledCharacters(double seconds)` | Zahl der eingefärbten Zeichen zu einem Zeitpunkt; innerhalb eines Worts wächst sie gleichmäßig. | `seconds`: Wiedergabezeit | Zeichen ab Zeilenanfang | – |
| `void showAt(double seconds)` | Färbt die Zeile für die Wiedergabezeit. | `seconds`: Wiedergabezeit | – | – |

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

## `KeyRolloverTestWidget`

```text
final class KeyRolloverTestWidget
```

Prüft, ob die Tastatur `W+A+Leertaste+Umschalt` gleichzeitig meldet (`#2586`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `KeyRolloverTestWidget()` | Erzeugt den Test. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void observe(InputManager input)` | Übernimmt den Tastaturzustand. | `input`: Eingabe | – | – |
| `boolean isGreen(int index)` | Liefert den Zustand eines Felds. | `index`: 0 = W, 1 = A, 2 = Leertaste, 3 = Umschalt | ob grün | – |
| `String warning()` | Liefert den Hinweis zum Ergebnis. | – | Warnung, solange noch nie alle vier zugleich ankamen, sonst leer | – |

## `LatencyCalibrationPanel`

```text
final class LatencyCalibrationPanel extends VBox
```

Audio/video offset test (`#2109`): every second a flash and a click start together; the player taps to the click they hear, and the median distance of the taps from the flashes is stored as the offset.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TAPS_NEEDED` | `int` | `8` | Taps needed before the result counts. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LatencyCalibrationPanel(PreferencesState prefs, Runnable click)` | Creates the panel. | `prefs`: preferences receiving the offset<br>`click`: plays the reference click | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void reset()` | Restarts the measurement. | – | – | – |
| `void tap()` | Records one tap at the current time and stores the median offset once enough taps are in. | – | – | – |
| `void update(double dt)` | – | `dt` | – | – |

## `LipSyncPreviewPuppet`

```text
final class LipSyncPreviewPuppet extends UiNode
```

Vereinfachtes Gesicht neben der Wellenform (`#2158`), das die Mundform an der Abspielposition zeigt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LipSyncPreviewPuppet(Supplier<LipSyncAnalyzer.BakedLipSync> track)` | Erzeugt die Puppe. | `track`: liefert die aktuelle Spur, z. B. `LipSyncTimelineEditor#timeline()` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void showAt(double seconds)` | Zeigt die Mundform eines Zeitpunkts. | `seconds`: Position in der Aufnahme | – | – |
| `LipSyncAnalyzer.MouthShape shape()` | Angezeigte Mundform. | – | Mundform | – |

## `LipSyncTimelineEditor`

```text
final class LipSyncTimelineEditor extends UiNode
```

Lip-Sync-Zeitleiste (`#2093`): Wellenform, Phoneme und Mundform-Spur auf einer gemeinsamen Zeitachse. Durch Ziehen in der unteren Spur werden Mundformen von Hand gesetzt (oben offen, Mitte halb, unten zu).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LipSyncTimelineEditor(AudioDecoder.DecodedAudio audio, LipSyncAnalyzer.BakedLipSync baked, List<ForcedAligner.PhonemeSpan> phonemes)` | Erzeugt die Zeitleiste. | `audio`: Sprachaufnahme<br>`baked`: automatische oder geladene Mundformen<br>`phonemes`: erkannte Phoneme, darf leer sein | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `LipSyncAnalyzer.BakedLipSync timeline()` | Aktueller Stand einschließlich Handkorrekturen. | – | Mundform-Spur | – |
| `void save(Path file)` | Speichert die Spur als `.lipsync.json`; diese Datei hat beim Laden Vorrang vor der Analyse. | `file`: Zieldatei | – | `IOException`: wenn nicht geschrieben werden kann |
| `void setOnScrub(DoubleConsumer listener)` | Meldet die Position, wenn über Wellenform oder Phoneme gezogen wird. | `listener`: Empfänger in Sekunden | – | – |
| `float xOf(double seconds)` | Horizontale Position eines Zeitpunkts, für alle Spuren gleich. | `seconds`: Zeit | x in Widget-Koordinaten | – |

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

## `LoadingLoreCarouselWidget`

```text
final class LoadingLoreCarouselWidget extends UiNode
```

Welt-Tipps zum Durchblättern während des Ladens (`#1992`). Geladen wird auf einem eigenen Thread; Blättern und Fortschrittsbalken laufen im Spiel-Thread weiter. Es gibt keinen automatischen Textwechsel.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LoadingLoreCarouselWidget(List<LoadingLoreCarouselWidget.Tip> tips)` | Erzeugt das Karussell. | `tips`: Tipps, mindestens einer | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void start(List<Runnable> jobs)` | Startet das Laden. | `jobs`: Arbeitsschritte, laufen nacheinander auf dem Lade-Thread | – | – |
| `void page(int delta)` | Blättert um Seiten. | `delta`: `-1` zurück, `1` weiter | – | – |
| `int currentPage()` | Aktuelle Seite. | – | Index | – |
| `boolean paged()` | Ob der Spieler geblättert hat. | – | `true` nach dem ersten Blättern | – |
| `float progress()` | Fortschritt. | – | `[0, 1]` | – |
| `boolean finished()` | Ob alles geladen ist. | – | `true` am Ende | – |
| `void update(double dt)` | – | `dt` | – | – |
| `void layout(Rect2f resolved)` | – | `resolved` | – | – |
| `boolean dispatchKeyPressed(int key, int mods)` | – | `key`<br>`mods` | – | – |

## `LoadingLoreCarouselWidget.Tip`

```text
static final record LoadingLoreCarouselWidget.Tip
```

Ein Welt-Tipp.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `image` | `String` | Bildpfad im Projekt oder leer |
| `text` | `String` | Text |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Tip(String image, String text)` | – | `image`<br>`text` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String image()` | – | – | – | – |
| `String text()` | – | – | – | – |

## `LoadingLoreScreen`

```text
final class LoadingLoreScreen extends Screen
```

Ladebildschirm mit `LoadingLoreCarouselWidget` (`#1992`). Fertig geladen geht es von selbst weiter; wer gerade blättert, bestätigt mit „Weiter“.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"loading_lore"` | Name in der Screen-Registry. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LoadingLoreScreen(List<LoadingLoreCarouselWidget.Tip> tips, ScreenManager screens)` | Erzeugt den Screen. | `tips`: Tipps<br>`screens`: Screen-Stack | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void load(List<Runnable> jobs, Runnable done)` | Zeigt den Screen und lädt. | `jobs`: Arbeitsschritte für den Lade-Thread<br>`done`: läuft im Spiel-Thread nach dem Laden | – | – |
| `LoadingLoreCarouselWidget carousel()` | Das Karussell. | – | Widget | – |
| `void update(double dt)` | – | `dt` | – | – |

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

## `LoudnessAuditPanel`

```text
final class LoudnessAuditPanel extends UiNode
```

Lautheits-Prüfung aller Audiodateien eines Projekts (`#2130`): integrierte Lautheit und True Peak je Datei, sortierbar, mit Korrektur für WAV-Dateien.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PEAK_LIMIT_DBTP` | `double` | `-1.0` | Höchster zulässiger True Peak. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LoudnessAuditPanel(double targetLufs)` | Erzeugt das Panel. | `targetLufs`: Ziel-Lautheit, z. B. `-16` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void scan(Path project)` | Prüft alle `.wav`- und `.ogg`-Dateien. | `project`: Projektordner | – | `IOException`: wenn der Ordner nicht lesbar ist |
| `LoudnessAuditPanel.Row autoFix(LoudnessAuditPanel.Row row)` | Bringt eine WAV-Datei auf Ziel-Lautheit und unter die Peak-Grenze und überschreibt sie. | `row`: Zeile aus `rows()` | neue Messwerte | `IOException`: beim Lesen oder Schreiben<br>`IllegalArgumentException`: bei anderen Formaten |
| `void sortBy(LoudnessAuditPanel.Column column)` | Sortiert die Tabelle aufsteigend. | `column`: Spalte | – | – |
| `List<LoudnessAuditPanel.Row> rows()` | Tabelle. | – | Zeilen in aktueller Sortierung | – |
| `List<Path> unreadable()` | Dateien, die sich nicht dekodieren ließen. | – | Dateien | – |

## `LoudnessAuditPanel.Column`

```text
static final enum LoudnessAuditPanel.Column
```

Sortierspalte.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FILE` | Dateiname. |
| `LUFS` | Lautheit. |
| `PEAK` | True Peak. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LoudnessAuditPanel.Column[] values()` | – | – | – | – |
| `static LoudnessAuditPanel.Column valueOf(String name)` | – | `name` | – | – |

## `LoudnessAuditPanel.Row`

```text
static final record LoudnessAuditPanel.Row
```

Messwerte einer Datei.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `Path` | Datei |
| `lufs` | `double` | integrierte Lautheit, nicht endlich bei zu kurzen Klängen |
| `dbtp` | `double` | True Peak |
| `ok` | `boolean` | innerhalb beider Grenzen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Row(Path file, double lufs, double dbtp, boolean ok)` | – | `file`<br>`lufs`<br>`dbtp`<br>`ok` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path file()` | – | – | – | – |
| `double lufs()` | – | – | – | – |
| `double dbtp()` | – | – | – | – |
| `boolean ok()` | – | – | – | – |

## `LoudnessHistoryPanel`

```text
final class LoudnessHistoryPanel extends UiNode
```

EBU-R128-Verlauf (`#2092`): misst Stereo-Audio in 100-ms-Schritten und zeichnet Momentary (blau), Short-Term (grün) und Integrated (gelb). Zeitmarken mit True Peak über `{@value #LIMIT_DBTP}` dBTP sind rot und anklickbar.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LIMIT_DBTP` | `double` | `-1.0` | Grenze für True Peak. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LoudnessHistoryPanel(int sampleRate)` | Erzeugt das Panel. | `sampleRate`: Abtastrate des gemessenen Stereo-Signals | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setOnSelect(Consumer<LoudnessHistoryPanel.Point> listener)` | Reagiert auf angeklickte Zeitmarken. | `listener`: Empfänger | – | – |
| `void process(float[] left, float[] right)` | Misst einen Block. | `left`: linker Kanal<br>`right`: rechter Kanal gleicher Länge | – | – |
| `List<LoudnessHistoryPanel.Point> points()` | Verlauf. | – | ein Punkt je 100 ms | – |
| `LoudnessHistoryPanel.Point selected()` | Zuletzt angeklickte Übersteuerung. | – | Punkt oder `null` | – |
| `float xOf(int index)` | Horizontale Position eines Punkts. | `index`: Index in `points()` | x in Widget-Koordinaten | – |

## `LoudnessHistoryPanel.Point`

```text
static final record LoudnessHistoryPanel.Point
```

Messwerte am Ende eines 100-ms-Schritts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `seconds` | `double` | Zeit seit Messbeginn |
| `momentary` | `double` | Momentary-Lautheit in LUFS |
| `shortTerm` | `double` | Short-Term-Lautheit in LUFS |
| `integrated` | `double` | Integrated-Lautheit in LUFS |
| `range` | `double` | Loudness Range in LU |
| `truePeakDbtp` | `double` | True Peak dieses Schritts in dBTP |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Point(double seconds, double momentary, double shortTerm, double integrated, double range, double truePeakDbtp)` | – | `seconds`<br>`momentary`<br>`shortTerm`<br>`integrated`<br>`range`<br>`truePeakDbtp` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean over()` | Ob die Grenze überschritten ist. | – | `true` über `{@value LoudnessHistoryPanel#LIMIT_DBTP}` dBTP | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double seconds()` | – | – | – | – |
| `double momentary()` | – | – | – | – |
| `double shortTerm()` | – | – | – | – |
| `double integrated()` | – | – | – | – |
| `double range()` | – | – | – | – |
| `double truePeakDbtp()` | – | – | – | – |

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

## `MixerConsolePanel`

```text
final class MixerConsolePanel extends VBox
```

Mischpult über eine `AudioBusMatrix` (`#2146`): je Bus eine Zeile mit Solo, Mute und Spitzenpegel.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MixerConsolePanel(AudioBusMatrix matrix)` | Erzeugt das Pult. | `matrix`: gesteuerte Matrix | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void refresh()` | Übernimmt Schalter und Spitzenpegel der Matrix in die Anzeige. | – | – | – |
| `List<MixerConsolePanel.Strip> strips()` | Zeilen in Busreihenfolge. | – | Zeilen | – |

## `MixerConsolePanel.Strip`

```text
static final record MixerConsolePanel.Strip
```

Zeile eines Busses.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `bus` | `String` | Busname |
| `solo` | `TextButton` | Solo-Schalter |
| `mute` | `TextButton` | Stumm-Schalter |
| `level` | `TextWidget` | Name und Spitzenpegel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Strip(String bus, TextButton solo, TextButton mute, TextWidget level)` | – | `bus`<br>`solo`<br>`mute`<br>`level` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String bus()` | – | – | – | – |
| `TextButton solo()` | – | – | – | – |
| `TextButton mute()` | – | – | – | – |
| `TextWidget level()` | – | – | – | – |

## `ModalElevationShadowPass`

```text
final class ModalElevationShadowPass
```

Weiche Schlagschatten nach Höhenstufe 1 bis 5 (`#1994`): Breite, Versatz und Deckkraft wachsen mit der Stufe, der Verlauf wird zugleich flacher. Gezeichnet als gestapelte, größer werdende Rechtecke.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_ELEVATION` | `int` | `5` | Höchste Stufe. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ModalElevationShadowPass.Shadow shadow(int elevation)` | Schatten einer Stufe. | `elevation`: Stufe `1..5` | Form | – |
| `static void draw(RenderPipeline2D pipeline, Rect2f bounds, float radius, int elevation, float alpha)` | Zeichnet den Schatten unter eine Fläche. | `pipeline`: 2D-Pipeline<br>`bounds`: Fläche<br>`radius`: Eckenradius der Fläche<br>`elevation`: Stufe<br>`alpha`: Deckkraft des Knotens | – | – |

## `ModalElevationShadowPass.Shadow`

```text
static final record ModalElevationShadowPass.Shadow
```

Form eines Schattens.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `blur` | `float` | Breite des Verlaufs in Pixeln |
| `offsetY` | `float` | Versatz nach unten |
| `opacity` | `float` | Deckkraft im Kern |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Shadow(float blur, float offsetY, float opacity)` | – | `blur`<br>`offsetY`<br>`opacity` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float blur()` | – | – | – | – |
| `float offsetY()` | – | – | – | – |
| `float opacity()` | – | – | – | – |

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
