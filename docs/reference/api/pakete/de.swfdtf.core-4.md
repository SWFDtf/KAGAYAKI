# `de.swfdtf.core`: KeybindingRemapper bis PipelineStateCache

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `KeybindingRemapper`

```text
final class KeybindingRemapper
```

Rebindable registry mapping logical action names to GLFW key codes with conflict detection, default restoration, `InputManager` state queries, and Gson JSON serialization.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `KeybindingRemapper()` | Creates a new empty `KeybindingRemapper`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void registerDefault(String action, int keyCode)` | Registers a default keybinding for a logical action and binds it if not yet active. | `action`: logical action name (must not be null or blank)<br>`keyCode`: GLFW key code in `[0, InputManager.KEY_COUNT)` | – | `IllegalStateException`: if another action already defaults to or uses `keyCode`<br>`IllegalArgumentException`: if `action` is blank or `keyCode` is out of range |
| `void bind(String action, int keyCode)` | Binds `action` to `keyCode`, throwing if another action is already bound to `keyCode`. | `action`: registered logical action name<br>`keyCode`: target GLFW key code in `[0, InputManager.KEY_COUNT)` | – | `IllegalArgumentException`: if `action` is not registered or `keyCode` is out of range<br>`IllegalStateException`: if another action is already bound to `keyCode` |
| `void rebind(String action, int newKeyCode)` | Rebinds `action` to `newKeyCode`, throwing if another action is already bound to `newKeyCode`. | `action`: registered logical action name<br>`newKeyCode`: target GLFW key code in `[0, InputManager.KEY_COUNT)` | – | `IllegalArgumentException`: if `action` is not registered or `newKeyCode` is out of range<br>`IllegalStateException`: if another action is already bound to `newKeyCode` |
| `Optional<String> rebindAllowingSwap(String action, int newKeyCode)` | Rebinds `action` to `newKeyCode`, swapping key codes if another action currently occupies `newKeyCode`. | `action`: registered logical action name<br>`newKeyCode`: target GLFW key code in `[0, InputManager.KEY_COUNT)` | optional name of the conflicting action whose key was swapped, or `Optional#empty()` if uncontested | `IllegalArgumentException`: if `action` is not registered or `newKeyCode` is out of range |
| `Optional<String> conflictFor(String action, int keyCode)` | Checks whether binding `action` to `keyCode` would conflict with a different action. | `action`: registered logical action name<br>`keyCode`: candidate GLFW key code | optional conflicting action name, or `Optional#empty()` if no other action holds `keyCode` | – |
| `Optional<String> findActionForKey(int keyCode)` | Finds the logical action currently bound to `keyCode`. | `keyCode`: GLFW key code | optional action name bound to `keyCode` | – |
| `Optional<Integer> getKeyCode(String action)` | Returns the currently bound GLFW key code for `action`. | `action`: logical action name (must not be null or blank) | optional GLFW key code | – |
| `boolean isActionDown(String action, InputManager input)` | Returns whether the key currently bound to `action` is held down in `input`. | `action`: logical action name (must not be null or blank)<br>`input`: input manager to query (must not be null) | `true` if `action` is bound and its key is currently down | – |
| `boolean isActionJustPressed(String action, InputManager input)` | Returns whether primary, alternate keys, or mouse buttons bound to `action` were pressed this frame (`#0626`, `#0645`). | `action`: logical action name<br>`input`: input manager to query | `true` if just pressed on any bound input source | – |
| `void addAlternateKeyBinding(String action, int keyCode)` | Adds secondary or tertiary keyboard key bindings for `action` (`#0626`). | `action`: registered action name<br>`keyCode`: GLFW key code | – | – |
| `void addMouseBinding(String action, int mouseButton)` | Adds a mouse button binding (including side buttons `BUTTON_4`..`BUTTON_8`) (`#0645`). | `action`: registered action name<br>`mouseButton`: GLFW mouse button index in `[0, InputManager.MOUSE_BUTTON_COUNT)` | – | – |
| `void setActionContext(String action, String context)` | Assigns an input context (e.g., `"UI"`, `"GAMEPLAY"`, `"ARENA"`) so actions in distinct contexts can share keys cleanly (`#0670`). | `action`: action name<br>`context`: context identifier | – | – |
| `Optional<String> findContextConflict(String action, int keyCode)` | Checks whether assigning `keyCode` to `action` conflicts with another action inside the SAME input context (`#0670`). | `action`: candidate action name<br>`keyCode`: candidate GLFW key code | conflicting action name inside the same context, or `Optional#empty()` | – |
| `void resetAction(String action)` | Resets only `action` back to its default key binding while preserving all other actions (`#0643`). | `action`: registered action name | – | – |
| `void applyProjectDefaults(Map<String, Integer> projectDefaults)` | Applies project-defined default keybindings from `project.vjava.json` without overwriting any player-customized bindings already modified from defaults (`#0637`). | `projectDefaults`: map of action name to GLFW key code | – | – |
| `static String localizeKeyName(int keyCode, String language)` | Returns localized display name for common GLFW key caps (`DE` vs `EN`) (`#0653`). | `keyCode`: GLFW key constant<br>`language`: locale name (e.g. `"deutsch"`, `"english"`) | human-readable localized key label | – |
| `void resetToDefaults()` | Restores all registered actions to their default key codes. | – | – | – |
| `Map<String, Integer> snapshotBindings()` | Returns an unmodifiable snapshot of the active action-to-keycode bindings. | – | unmodifiable map of action names to GLFW key codes | – |
| `String toJson()` | Serializes all active keybindings to a formatted JSON object string. | – | JSON representation of active keybindings | – |
| `void loadJson(String json)` | Deserializes keybindings from a JSON object string, starting from registered defaults and validating all action names, key code ranges, and uniqueness constraints atomically. | `json`: JSON object mapping action names to integer GLFW key codes (must not be null) | – | `IllegalArgumentException`: if JSON is malformed, not an object, or contains unknown actions or invalid keys<br>`IllegalStateException`: if two actions resolve to the same key code |

## `KioskResetCombo`

```text
final class KioskResetCombo
```

Nicht überschreibbarer Akkord Select+Start+L1+R1: drei Sekunden halten setzt den Messestand zurück (`#2560`). Direkt am Gerätezustand lesen, damit kein Modal ihn verschlucken kann.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `KioskResetCombo(EngineEventBus bus, boolean kioskMode)` | Erstellt den Akkord. | `bus`: Ziel für `KioskResetEvent`<br>`kioskMode`: nur dann wirksam | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void update(IntPredicate buttonDown, long timeMs)` | Einmal je Frame aufrufen. | `buttonDown`: Zustand der Gamepad-Tasten, z. B. `input::isGamepadButtonDown`<br>`timeMs`: monotone Zeit | – | – |

## `KioskResetEvent`

```text
final record KioskResetEvent implements EngineEvent
```

Der Notfall-Akkord wurde im Kiosk-Betrieb gehalten (`#2560`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `KioskResetEvent()` | – | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |

## `Kshader`

```text
final record Kshader
```

Ergebnis des Prototyp-Compilers für die engine-eigene Shader-Sprache `kshader` (`#5602`). `shader Tint { param float strength = 0.5 range(0.0, 1.0); param color tint = vec4(1.0, 0.0, 0.0, 1.0); param texture2d albedo; attribute vec2 position; varying vec2 uv; vertex { uv = position; return vec4(position, 0.0, 1.0); } fragment { let base = sample(albedo, uv); return mix(base, tint, strength); } }` Typen: `float`, `vec2..vec4`, `color` (= `vec4`), `texture2d` (nur als `param`). Anweisungen: `let`, `var`, Zuweisung, `if/else`, `return`. `sample` ist nur auf oberster Ebene des Fragment-Blocks vor dem ersten `if` erlaubt (WGSL verlangt uniformen Kontrollfluss). Bezeichner erhalten in beiden Ausgaben den Vorsatz `k_`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name des Shaders |
| `parameters` | `List<Kshader.Parameter>` | typisierte Materialparameter in Deklarationsreihenfolge |
| `glslVertex` | `String` | GLSL-Vertex-Rumpf ohne `#version` (Vorspann: `ShaderDialect#apply(String)`) |
| `glslFragment` | `String` | GLSL-Fragment-Rumpf ohne `#version` |
| `wgsl` | `String` | WGSL-Modul mit den Einstiegspunkten `vs_main` und `fs_main` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Kshader(String name, List<Kshader.Parameter> parameters, String glslVertex, String glslFragment, String wgsl)` | Kopiert die Parameterliste. | `name`<br>`parameters`<br>`glslVertex`<br>`glslFragment`<br>`wgsl` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Kshader compile(String source)` | Übersetzt einen `kshader`-Quelltext nach GLSL und WGSL. | `source`: Quelltext | Ergebnis | `KshaderException`: bei Syntax- oder Typfehlern |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `List<Kshader.Parameter> parameters()` | – | – | – | – |
| `String glslVertex()` | – | – | – | – |
| `String glslFragment()` | – | – | – | – |
| `String wgsl()` | – | – | – | – |

## `Kshader.Parameter`

```text
static final record Kshader.Parameter
```

Typisierter Materialparameter.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name im Quelltext (Uniform-Name ist `k_name`) |
| `type` | `String` | `float`, `vec2`, `vec3`, `vec4` oder `texture2d` |
| `defaults` | `List<Double>` | Vorgabewerte je Komponente, leer ohne Vorgabe |
| `min` | `double` | untere Grenze oder `Double#NEGATIVE_INFINITY` |
| `max` | `double` | obere Grenze oder `Double#POSITIVE_INFINITY` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Parameter(String name, String type, List<Double> defaults, double min, double max)` | Kopiert die Vorgabewerte. | `name`<br>`type`<br>`defaults`<br>`min`<br>`max` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String type()` | – | – | – | – |
| `List<Double> defaults()` | – | – | – | – |
| `double min()` | – | – | – | – |
| `double max()` | – | – | – | – |

## `KshaderException`

```text
final class KshaderException extends IllegalArgumentException
```

Übersetzungsfehler eines `kshader`-Quelltexts mit Zeilennummer (`#5602`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int line()` | Zeile des Fehlers. | – | 1-basierte Zeilennummer | – |

## `LeftHandedMirror`

```text
final class LeftHandedMirror
```

Spiegelt Belegungen für Linkshänder: WASD und Pfeile, Maus links/rechts, linker und rechter Stick (`#2508`). Die Touch-Bedienelemente spiegelt `ui.VirtualTouchOverlay.setLeftHandedMode`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String mirrorControl(String controlId)` | Spiegelt ein Steuerelement; doppeltes Spiegeln ergibt wieder das Original. | `controlId`: ID wie in `InputActionStack` | Gegenstück oder die ID selbst | – |
| `static InputActionSet mirror(InputActionSet set)` | Spiegelt alle Belegungen eines Action-Sets. | `set`: Ausgangs-Set | gespiegeltes Set mit gleichem Namen, Rang und Verhalten | – |

## `LightmapBakeCoordinator`

```text
final class LightmapBakeCoordinator implements AutoCloseable
```

Steuert einen progressiven Lightmap-Bake im Hintergrund (`#1754`). Die Samples laufen blockweise auf einem einzigen Hintergrund-Thread über `PathTracedLightmapBaker#accumulate(int)`. Der Baker nutzt absolute Sample-Indizes, daher ist das Ergebnis blockweise gebackener Samples bitgleich zu einem einzelnen Durchlauf. `image()` ist erst nach Abschluss des Jobs verfügbar; `cancel()` bricht zwischen zwei Blöcken ab. Die UV2-Atlas-Packung (`tools.LightmapUvGenerator`) ist hier bewusst nicht verdrahtet: `core` darf `tools` laut Architekturregel nicht importieren.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LightmapBakeCoordinator(PathTracedLightmapBaker baker)` | Erzeugt einen Koordinator für einen Baker. | `baker`: Baker; wird ausschließlich vom Hintergrund-Thread verändert | `NullPointerException`: wenn `baker` `null` ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void start(int totalSamples, int batchSamples)` | Startet den Bake von `totalSamples` Samples je Texel in Blöcken. | `totalSamples`: Samples je Texel insgesamt<br>`batchSamples`: Samples je Block | – | `IllegalStateException`: wenn bereits ein Job läuft<br>`IllegalArgumentException`: wenn eine Anzahl nicht positiv ist |
| `int completedSamples()` | Liefert die bereits gebackenen Samples je Texel. | – | Samples je Texel | – |
| `void cancel()` | Bricht den Job nach dem laufenden Block ab. | – | – | – |
| `boolean await(long timeout, TimeUnit unit)` | Wartet auf das Ende des Jobs (regulär oder durch Abbruch). | `timeout`: Wartezeit<br>`unit`: Zeiteinheit | `true`, wenn kein Job läuft oder er beendet ist | `InterruptedException`: wenn der Aufrufer unterbrochen wird<br>`IllegalStateException`: wenn der Job mit einem Fehler endete |
| `float[] image()` | Liefert das Lightmap-Bild, sobald kein Job mehr läuft. | – | Bild wie `PathTracedLightmapBaker#image()` | `IllegalStateException`: wenn noch ein Job läuft |
| `void close()` | Bricht laufende Jobs ab und beendet den Hintergrund-Thread. | – | – | – |

## `LocalWebSocketServer`

```text
final class LocalWebSocketServer implements AutoCloseable
```

Kleiner WebSocket-Server (RFC 6455) in reinem Java für Browser-Gegenstellen (`#5079`, `#5080`, `#2015`). Normale `GET`-Anfragen können zusätzlich eine eingebettete Seite ausliefern. Verbindungen mit fremdem `Origin` werden abgewiesen: erlaubt sind Aufrufer ohne `Origin` (keine Browser), Seiten von Loopback-Adressen und Seiten, die dieser Server selbst ausgeliefert hat. Jede Verbindung läuft in einem eigenen virtuellen Thread.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_MESSAGE_BYTES` | `int` | `1048576` | Größte angenommene Nachricht in Bytes. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LocalWebSocketServer(int port, Consumer<LocalWebSocketServer.Connection> handler)` | Startet den Server auf dem Loopback-Interface ohne eingebettete Seite. | `port`: Port; `0` wählt einen freien Port<br>`handler`: Sitzung je Verbindung; endet mit der Rückkehr | `IOException`: wenn der Port nicht gebunden werden kann |
| `LocalWebSocketServer(InetAddress bind, int port, Function<String, LocalWebSocketServer.Resource> pages, Consumer<LocalWebSocketServer.Connection> handler)` | Startet den Server. | `bind`: Adresse; außerhalb von Loopback muss der Aufrufer selbst authentifizieren<br>`port`: Port; `0` wählt einen freien Port<br>`pages`: Datei zu einem Pfad (beginnt mit `/`) oder `null`<br>`handler`: Sitzung je Verbindung | `IOException`: wenn der Port nicht gebunden werden kann |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int port()` | Gebundener Port. | – | Port | – |
| `void close()` | – | – | – | `IOException` |

## `LocalWebSocketServer.Connection`

```text
static final class LocalWebSocketServer.Connection implements AutoCloseable
```

Eine offene Verbindung. Senden ist thread-sicher, Empfangen erfolgt von genau einem Thread.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void sendText(String text)` | Sendet eine Textnachricht. | `text`: Text | – | `IOException`: bei Schreibfehlern |
| `void sendBinary(byte[] data, int length)` | Sendet eine Binärnachricht. | `data`: Puffer<br>`length`: Anzahl Bytes ab Index 0 | – | `IOException`: bei Schreibfehlern |
| `LocalWebSocketServer.Message receive()` | Wartet auf die nächste Nachricht; Ping und Fragmente werden intern behandelt. | – | Nachricht oder `null` nach dem Schließen | `IOException`: bei Protokoll- oder Lesefehlern |
| `void close()` | – | – | – | `IOException` |

## `LocalWebSocketServer.Message`

```text
static final record LocalWebSocketServer.Message
```

Empfangene Nachricht.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `text` | `boolean` | `true` für Textnachrichten |
| `payload` | `byte[]` | Nutzdaten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Message(boolean text, byte[] payload)` | – | `text`<br>`payload` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String asText()` | Nutzdaten als UTF-8-Text. | – | Text | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean text()` | – | – | – | – |
| `byte[] payload()` | – | – | – | – |

## `LocalWebSocketServer.Resource`

```text
static final record LocalWebSocketServer.Resource
```

Ausgelieferte Datei.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `contentType` | `String` | MIME-Typ |
| `body` | `byte[]` | Inhalt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Resource(String contentType, byte[] body)` | – | `contentType`<br>`body` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String contentType()` | – | – | – | – |
| `byte[] body()` | – | – | – | – |

## `LockFreeRingBuffer`

```text
interface LockFreeRingBuffer<E>
```

Gemeinsamer Vertrag für begrenzte, lock-freie Ringpuffer ohne `synchronized`-Blöcke (`#3433`). Implementierungen trennen Producer- und Consumer-Indizes über Cache-Line-Padding (128 Byte für x86-64 und Apple Silicon), um False Sharing zwischen Audio-, Input- und Render-Threads auszuschließen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean offer(E element)` | Fügt ein Element ein, sofern Kapazität frei ist. | `element`: einzufügendes Element (nicht `null`) | `true` bei Erfolg, `false` wenn der Ringpuffer voll ist | `NullPointerException`: wenn `element` `null` ist |
| `E poll()` | Entnimmt das älteste Element in FIFO-Reihenfolge. | – | ältestes Element oder `null`, wenn der Ringpuffer leer ist | – |
| `E peek()` | Liest das älteste Element, ohne es zu entnehmen. | – | ältestes Element oder `null`, wenn der Ringpuffer leer ist | – |
| `int drain(Consumer<? super E> consumer, int limit)` | Entnimmt bis zu `limit` vorliegende Elemente und übergibt sie an `consumer`. | `consumer`: Empfänger der Elemente<br>`limit`: maximale Anzahl zu entnehmender Elemente (&gt;= 0) | Anzahl tatsächlich übergebener Elemente | `NullPointerException`: wenn `consumer` `null` ist<br>`IllegalArgumentException`: wenn `limit < 0` |
| `int capacity()` | Liefert die feste Nutzkapazität des Ringpuffers in Elementen (Zweierpotenz). | – | Kapazität | – |
| `int size()` | Liefert die aktuelle (unter Nebenläufigkeit näherungsweise) Elementanzahl. | – | Anzahl gespeicherter Elemente in `[0, capacity()]` | – |
| `boolean isEmpty()` | Prüft, ob der Ringpuffer leer ist. | – | `true`, wenn aktuell keine Elemente vorliegen | – |

## `LockstepValidator`

```text
final class LockstepValidator
```

Vergleicht die Eingabespuren zweier Koop-Clients (`#2557`) und meldet den ersten abweichenden Tick mit den betroffenen Aktionen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Optional<LockstepValidator.Mismatch> compare(InputReplayStream a, InputReplayStream b)` | Liefert: leer, wenn beide Spuren übereinstimmen. | `a`: Spur von Client A<br>`b`: Spur von Client B | leer, wenn beide Spuren übereinstimmen | – |

## `LockstepValidator.Mismatch`

```text
static final record LockstepValidator.Mismatch
```

Erste Abweichung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tick` | `long` | betroffener Tick |
| `onlyA` | `List<InputReplayStream.Event>` | Ereignisse, die nur Client A in diesem Tick hat |
| `onlyB` | `List<InputReplayStream.Event>` | Ereignisse, die nur Client B in diesem Tick hat |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Mismatch(long tick, List<InputReplayStream.Event> onlyA, List<InputReplayStream.Event> onlyB)` | – | `tick`<br>`onlyA`<br>`onlyB` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String describe()` | Liefert: lesbare Meldung mit Aktion und Wert je Seite. | – | lesbare Meldung mit Aktion und Wert je Seite | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long tick()` | – | – | – | – |
| `List<InputReplayStream.Event> onlyA()` | – | – | – | – |
| `List<InputReplayStream.Event> onlyB()` | – | – | – | – |

## `LodMeshSimplifier`

```text
final class LodMeshSimplifier
```

Automatische LOD-Stufen per Quadric-Error-Metrics und Kantenkollaps (`#1709`). Die Topologie ist der Index-Mesh: UV-Nähte und Materialgrenzen liegen als getrennte Vertices vor (wie in glTF/OBJ). Randkanten (genau ein Dreieck), Kanten zwischen Materialien und nicht-mannigfaltige Kanten sperren ihre Endpunkte. Gesperrte Vertices werden nie entfernt oder bewegt, daher bleibt die Menge der Randkanten unverändert und das Ergebnis ist rissfrei. Ein Kollaps zieht eine Kante auf einen der beiden vorhandenen Endpunkte zusammen (keine Interpolation). Er wird verworfen, wenn die Verbindungsbedingung verletzt ist, wenn ein Dreieck umklappt (Normale oder UV-Fläche) oder wenn sich die UV des entfernten Vertex um mehr als `maxUvStep` ändern würde. Auswahl und Reihenfolge sind deterministisch (Kosten, dann Vertex-Indizes). Die Klasse ist unabhängig von `world.HlodProxyBuilder` (dort ist der Simplifier privat). Nicht thread-sicher.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LodMeshSimplifier.Result simplify(float[] positions, float[] uvs, int[] indices, int[] materials, double ratio, double maxUvStep)` | Vereinfacht einen Mesh auf einen Anteil seiner Dreiecke. | `positions`: Positionen (3 Floats je Vertex)<br>`uvs`: UV-Koordinaten (2 Floats je Vertex)<br>`indices`: Dreiecksindizes (3 je Dreieck)<br>`materials`: Material je Dreieck<br>`ratio`: Zielanteil der Dreiecke in `(0, 1]`<br>`maxUvStep`: größte erlaubte UV-Verschiebung eines entfernten Vertex (Abstand im UV-Raum) | vereinfachtes Netz | `NullPointerException`: wenn ein Array `null` ist<br>`IllegalArgumentException`: bei ungültigen Längen, Indizes, Anteil oder Schwelle |

## `LodMeshSimplifier.Result`

```text
static final record LodMeshSimplifier.Result
```

Ergebnis: Vertexdaten (kompaktiert) und Dreiecke.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `positions` | `float[]` | Positionen (3 Floats je Vertex) |
| `uvs` | `float[]` | UV-Koordinaten (2 Floats je Vertex) |
| `indices` | `int[]` | Dreiecksindizes (3 je Dreieck) |
| `materials` | `int[]` | Material je Dreieck |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(float[] positions, float[] uvs, int[] indices, int[] materials)` | Kopiert alle Arrays. | `positions`: Positionen (3 Floats je Vertex)<br>`uvs`: UV-Koordinaten (2 Floats je Vertex)<br>`indices`: Dreiecksindizes (3 je Dreieck)<br>`materials`: Material je Dreieck | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float[] positions()` | – | – | – | – |
| `float[] uvs()` | – | – | – | – |
| `int[] indices()` | – | – | – | – |
| `int[] materials()` | – | – | – | – |

## `LongTermArchive`

```text
final class LongTermArchive
```

Prototyp eines Langzeitarchivierungs-Profils (`#5616`): ein ZIP-Archiv mit Projekt, Engine-Klassenpfad, eigener per `jlink` erzeugter Java-Laufzeit, Emulationsdokumentation und SHA-256-Manifest. `launch` entpackt das Archiv in eine leere Sandbox, prüft jede Datei gegen das Manifest und startet das Projekt ausschließlich mit den archivierten Dateien: eigene Laufzeit, eigener Klassenpfad, leere Umgebung sowie `user.home` und `java.io.tmpdir` in der Sandbox. Nicht isoliert werden Kernel, Systembibliotheken und Netzwerk; dafür nennt die Emulationsdokumentation die nötige Plattform.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MANIFEST` | `String` | `"ARCHIVE.manifest"` | Name des Manifests im Archiv. |
| `EMULATION_DOC` | `String` | `"EMULATION.md"` | Name der Emulationsdokumentation im Archiv. |
| `FORMAT_VERSION` | `int` | `1` | Version des Archivformats. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void create(Path projectDir, List<Path> classpath, String mainClass, Path archive)` | Erzeugt das Archiv. | `projectDir`: Projektverzeichnis<br>`classpath`: Jars und Klassenverzeichnisse der Laufzeit, in Suchreihenfolge<br>`mainClass`: Einstiegsklasse aus dem Klassenpfad<br>`archive`: Zieldatei | – | `IOException`: bei Lese-, Schreib- oder `jlink`-Fehlern |
| `static LongTermArchive.LaunchResult launch(Path archive, Path sandbox, List<String> arguments, long timeoutSeconds)` | Entpackt, prüft und startet das Archiv in einer isolierten Sandbox. | `archive`: Archivdatei<br>`sandbox`: leeres oder noch nicht vorhandenes Verzeichnis<br>`arguments`: Programmargumente; `{project}` wird durch den Projektpfad der Sandbox ersetzt<br>`timeoutSeconds`: Zeitlimit des Kindprozesses | Ergebnis des Laufs | `IOException`: bei beschädigtem Archiv, Zeitüberschreitung oder Startfehler<br>`InterruptedException`: wenn das Warten unterbrochen wird |

## `LongTermArchive.LaunchResult`

```text
static final record LongTermArchive.LaunchResult
```

Ergebnis eines Starts aus dem Archiv.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `exitCode` | `int` | Exit-Code des Kindprozesses |
| `output` | `String` | Standard- und Fehlerausgabe |
| `javaCommand` | `Path` | verwendete, archivierte `java`-Datei |
| `command` | `List<String>` | vollständige Kommandozeile |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LaunchResult(int exitCode, String output, Path javaCommand, List<String> command)` | – | `exitCode`<br>`output`<br>`javaCommand`<br>`command` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int exitCode()` | – | – | – | – |
| `String output()` | – | – | – | – |
| `Path javaCommand()` | – | – | – | – |
| `List<String> command()` | – | – | – | – |

## `LowBatteryWarningEvent`

```text
final record LowBatteryWarningEvent implements EngineEvent
```

Der Controller-Akku ist fast leer (`#2487`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `percent` | `int` | Ladestand in Prozent |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LowBatteryWarningEvent(int percent)` | – | `percent` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int percent()` | – | – | – | – |

## `LowMemoryProfile`

```text
final record LowMemoryProfile
```

Niedrigspeicher-Profil für sehr speicherknappe Ziele (`#5581`): begrenzt Texturauflösung, Textur-Cache und den Vorpuffer dekodierter Audiodaten. Vor `EngineApplication#initialize()` per `EngineAPI#registerService(Class, Object)` registrieren; die Laufzeit wendet die Grenzen dann auf Textur-Loader und Audio-Engine an.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `maxTextureDimension` | `int` | größte Kantenlänge hochgeladener Texturen in Pixeln |
| `textureCacheBytes` | `long` | Budget des LRU-Textur-Caches in Bytes |
| `audioCacheBytes` | `long` | Budget dekodierter Audiodaten in Bytes |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MB_512` | `LowMemoryProfile` | – | Profil für Geräte mit 512 MB Arbeitsspeicher. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LowMemoryProfile(int maxTextureDimension, long textureCacheBytes, long audioCacheBytes)` | Prüft die Grenzen. | `maxTextureDimension`<br>`textureCacheBytes`<br>`audioCacheBytes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int maxTextureDimension()` | – | – | – | – |
| `long textureCacheBytes()` | – | – | – | – |
| `long audioCacheBytes()` | – | – | – | – |

## `MemoryBudgetGuard`

```text
final class MemoryBudgetGuard
```

Memory-Budget-Wächter und Leak-Detektor für native Speicher-Arenen (`#3449`). Java 21 führt `java.lang.foreign.Arena` nur als Preview; der Wächter verwaltet daher eigene `TrackedArena`-Instanzen, die nativen Speicher über `MemoryUtil#memAlloc(int)` beziehen und beim `TrackedArena#close()` gesammelt freigeben – dieselbe Lebensdauer-Semantik wie eine begrenzte Arena. • Tracking: Jede offene Arena ist registriert; `usedBytes()` summiert alle lebenden Allokationen. • Hartes Budget: Eine Allokation, die das Budget überschreiten würde, wird vor dem `malloc` mit `BudgetExceededException` abgewiesen. • Stacktrace-Capture (Debug-Build): Im Debug-Modus speichert jede Arena den Stacktrace ihrer Öffnung und jeder Allokation (per `StackWalker`, ohne interne Frames des Wächters). • Shutdown-Report: `shutdown()` gibt nicht geschlossene Arenen frei und liefert einen `LeakReport` mit den exakten Allokations-Stacktraces.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEBUG_PROPERTY` | `String` | `"kagayaki.debug"` | System-Property, die den Debug-Modus (Stacktrace-Capture) standardmäßig aktiviert. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MemoryBudgetGuard(long budgetBytes)` | Erzeugt einen Wächter; Debug-Modus gemäß `{@value #DEBUG_PROPERTY}` oder aktivierten Assertions. | `budgetBytes`: hartes Budget in Bytes | – |
| `MemoryBudgetGuard(long budgetBytes, boolean debug)` | Erzeugt einen Wächter. | `budgetBytes`: hartes Budget in Bytes (&gt; 0)<br>`debug`: Stacktrace-Capture aktivieren | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `MemoryBudgetGuard.TrackedArena openArena(String name)` | Öffnet eine neue, nachverfolgte Arena. | `name`: Name für Reports | Arena | – |
| `long usedBytes()` | Summe aller lebenden Allokationen. | – | Bytes | – |
| `long peakBytes()` | Spitzenbelegung. | – | Bytes | – |
| `long budgetBytes()` | Budget. | – | Bytes | – |
| `boolean debug()` | Gibt an, ob Stacktraces erfasst werden. | – | Debug-Modus | – |
| `int openArenaCount()` | Anzahl offener Arenen. | – | Anzahl | – |
| `MemoryBudgetGuard.LeakReport shutdown()` | Beendet den Wächter: erstellt den Report über alle nicht geschlossenen Arenen und gibt deren Speicher frei. | – | Shutdown-Report | – |

## `MemoryBudgetGuard.Allocation`

```text
static final record MemoryBudgetGuard.Allocation
```

Eine Allokation innerhalb einer Arena.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `bytes` | `long` | Größe in Bytes |
| `stackTrace` | `List<StackTraceElement>` | Allokations-Stacktrace (leer außerhalb des Debug-Modus) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Allocation(long bytes, List<StackTraceElement> stackTrace)` | Kanonischer Konstruktor. | `bytes`: Größe<br>`stackTrace`: Stacktrace | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long bytes()` | – | – | – | – |
| `List<StackTraceElement> stackTrace()` | – | – | – | – |

## `MemoryBudgetGuard.BudgetExceededException`

```text
static final class MemoryBudgetGuard.BudgetExceededException extends KagayakiException
```

Abweisung einer Allokation wegen Budgetüberschreitung.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BudgetExceededException(String message)` | Erzeugt die Exception. | `message`: Beschreibung | – |

## `MemoryBudgetGuard.LeakedArena`

```text
static final record MemoryBudgetGuard.LeakedArena
```

Eine beim Shutdown nicht geschlossene Arena.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name der Arena |
| `bytes` | `long` | noch belegte Bytes |
| `openedAt` | `List<StackTraceElement>` | Stacktrace der Öffnung (leer außerhalb des Debug-Modus) |
| `allocations` | `List<MemoryBudgetGuard.Allocation>` | alle noch lebenden Allokationen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LeakedArena(String name, long bytes, List<StackTraceElement> openedAt, List<MemoryBudgetGuard.Allocation> allocations)` | Kanonischer Konstruktor. | `name`: Name<br>`bytes`: Bytes<br>`openedAt`: Öffnungs-Stacktrace<br>`allocations`: Allokationen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `long bytes()` | – | – | – | – |
| `List<StackTraceElement> openedAt()` | – | – | – | – |
| `List<MemoryBudgetGuard.Allocation> allocations()` | – | – | – | – |

## `MemoryBudgetGuard.LeakReport`

```text
static final record MemoryBudgetGuard.LeakReport
```

Shutdown-Report.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `leaks` | `List<MemoryBudgetGuard.LeakedArena>` | nicht geschlossene Arenen |
| `peakBytes` | `long` | Spitzenbelegung während der Laufzeit |
| `budget` | `long` | Budget in Bytes |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LeakReport(List<MemoryBudgetGuard.LeakedArena> leaks, long peakBytes, long budget)` | Kanonischer Konstruktor. | `leaks`: Lecks<br>`peakBytes`: Spitzenbelegung<br>`budget`: Budget | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean clean()` | Gibt an, ob keine Lecks vorliegen. | – | `true` ohne Lecks | – |
| `String format()` | Formatiert den Report als lesbaren Text inklusive aller Stacktraces. | – | Report-Text | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<MemoryBudgetGuard.LeakedArena> leaks()` | – | – | – | – |
| `long peakBytes()` | – | – | – | – |
| `long budget()` | – | – | – | – |

## `MemoryBudgetGuard.TrackedArena`

```text
final class MemoryBudgetGuard.TrackedArena implements AutoCloseable
```

Eine nachverfolgte Arena; Speicher lebt bis `close()`. Thread-sicher über den Wächter.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Name der Arena. | – | Name | – |
| `ByteBuffer allocate(int size)` | Allokiert nativen Speicher (nicht initialisiert) innerhalb dieser Arena. | `size`: Größe in Bytes (&gt; 0) | nativer Puffer, gültig bis `close()` | `BudgetExceededException`: wenn das Budget überschritten würde<br>`IllegalStateException`: wenn die Arena geschlossen ist |
| `long allocatedBytes()` | Belegte Bytes dieser Arena. | – | Bytes | – |
| `boolean isClosed()` | Gibt an, ob die Arena geschlossen ist. | – | `true` nach `close()` | – |
| `void close()` | Gibt den gesamten Speicher der Arena frei (idempotent). | – | – | – |

## `MicMuteToggle`

```text
final class MicMuteToggle
```

Stumm-Taste des Mikrofons (`#2585`): Jeder neue Druck kehrt den Zustand um.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MicMuteToggle()` | Erzeugt den Zustand mit offenem Mikrofon. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean update(boolean down)` | Wertet die Taste aus. | `down`: Taste gedrückt | ob sich der Zustand geändert hat | – |
| `boolean micMuted()` | Liefert den Zustand. | – | ob stumm | – |

## `MicroHaptics`

```text
final class MicroHaptics
```

Kurze Haptik-Klicks für Menüs und Regler (`#2501`). Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MICRO_TICK` | `InputDeviceAndAccessibilityServices.RumbleEffect` | – | Der Impuls je Raste: 10 ms, schwach, nur der feine Motor. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MicroHaptics(Consumer<InputDeviceAndAccessibilityServices.RumbleEffect> output)` | Erstellt den Geber. | `output`: Ziel, z. B. das Rumble des Controllers | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void sliderMoved(float before, float after)` | Meldet eine Regleränderung; beim Wechsel in eine andere 10-%-Raste folgt genau ein Impuls. | `before`: alter Wert in `[0, 1]`<br>`after`: neuer Wert in `[0, 1]` | – | – |
| `void focusMoved()` | Meldet, dass der Fokus auf einen anderen Knopf oder eine Auswahl gewandert ist. | – | – | – |

## `MicroRuntimeBundler`

```text
final class MicroRuntimeBundler
```

Baut ein beschnittenes, startbares JAR: nur Klassen, die vom Einstiegspunkt aus erreichbar sind, plus alle Ressourcen und nativen Bibliotheken (`#5609`, Prototyp). Ein JRE ist nicht enthalten. Erreichbarkeit: jede UTF-8-Konstante einer Klasse, die einen vorhandenen Klassennamen oder Deskriptor nennt, zählt als Verweis (auch Zeichenketten für `Class.forName`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MicroRuntimeBundler.Report build(List<Path> classpath, String mainClass, Set<String> excluded, Path target)` | Baut das JAR. | `classpath`: Verzeichnisse und JARs<br>`mainClass`: Einstiegspunkt (Punktschreibweise)<br>`excluded`: Klassen, die samt ihrer nur darüber erreichbaren Verweise entfallen<br>`target`: Ausgabedatei | Ergebnis | `IOException`: bei Lese- oder Schreibfehlern |

## `MicroRuntimeBundler.Report`

```text
static final record MicroRuntimeBundler.Report
```

Ergebnis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `classes` | `int` | enthaltene Klassen |
| `availableClasses` | `int` | Klassen in den Eingaben |
| `bytes` | `long` | Größe des JARs |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(int classes, int availableClasses, long bytes)` | – | `classes`<br>`availableClasses`<br>`bytes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int classes()` | – | – | – | – |
| `int availableClasses()` | – | – | – | – |
| `long bytes()` | – | – | – | – |

## `MidiNoteMapper`

```text
final class MidiNoteMapper
```

Bildet MIDI-Noten auf Aktionen mit Anschlagstärke ab (`#2522`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MidiNoteMapper()` | Erzeugt eine leere Zuordnung. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void map(int note, String action)` | Belegt eine Note. | `note`: Notennummer<br>`action`: Aktion | – | – |
| `Optional<MidiNoteMapper.Hit> receive(int status, int note, int velocity)` | Wertet eine kurze MIDI-Nachricht aus. | `status`: Statusbyte<br>`note`: Notennummer<br>`velocity`: Anschlag; `0` gilt als Loslassen | Treffer nur bei `NoteOn` auf belegter Note | – |

## `MidiNoteMapper.Hit`

```text
static final record MidiNoteMapper.Hit
```

Ausgelöste Aktion.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `action` | `String` | Name |
| `strength` | `float` | Anschlag in `(0, 1]` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Hit(String action, float strength)` | – | `action`<br>`strength` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String action()` | – | – | – | – |
| `float strength()` | – | – | – | – |

## `MipStreamingController`

```text
final class MipStreamingController
```

Mip-Streaming mit Budget und Distanzpriorisierung (`#1708`). Neue Texturen starten nur mit dem Basislevel, dessen größte Kante höchstens 64 Pixel misst. Die Stufen darüber werden pro `step()` innerhalb eines Byte-Budgets nachgeladen, Anforderungen in der Reihenfolge von `MipPriorityQueue` (Vordergrund vor Hintergrund, dann Fläche, dann Distanz). Eine einzelne Stufe, die größer als das gesamte Budget ist, wird trotzdem allein geladen, damit das Streaming nicht stecken bleibt. Der Controller arbeitet nur auf CPU-Seite und meldet, welche Stufen hochzuladen sind. Die GL-Umsetzung setzt `GL_TEXTURE_BASE_LEVEL` und lädt die Stufe per `glTexImage2D`. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MipStreamingController(long budgetPerStep)` | Erzeugt einen Controller. | `budgetPerStep`: Byte-Budget je `step()` | `IllegalArgumentException`: wenn das Budget nicht positiv ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(String id, int width, int height)` | Registriert eine Textur und lädt nur ihr Basislevel. | `id`: Kennung<br>`width`: Breite des vollen Levels in Pixeln<br>`height`: Höhe des vollen Levels in Pixeln | – | `IllegalArgumentException`: wenn die Kennung bereits existiert oder eine Größe nicht positiv ist |
| `void request(String id, double distance, double screenArea, boolean foreground)` | Fordert eine Textur an. Die Zielstufe ergibt sich aus `MipPriorityQueue#mipLevelFor`. | `id`: Kennung der Textur<br>`distance`: Kameradistanz<br>`screenArea`: Bildschirmfläche in Pixeln<br>`foreground`: `true` für sichtbare Vordergrundobjekte (volle Auflösung) | – | `IllegalArgumentException`: wenn die Textur unbekannt ist oder Werte ungültig sind |
| `List<MipStreamingController.Upload> step()` | Lädt innerhalb des Budgets die fehlenden Stufen der angeforderten Texturen in Prioritätsreihenfolge. | – | geladene Stufen in Reihenfolge | – |
| `long residentBytes()` | Liefert die Bytes aller geladenen Stufen. | – | residente Bytes | – |
| `long fullBytes()` | Liefert die Bytes aller vollen Mip-Ketten der registrierten Texturen. | – | Bytes bei vollständigem Streaming | – |
| `int baseLevel(String id)` | Liefert das aktuelle Basislevel einer Textur. | `id`: Kennung | Basislevel (0 = volle Auflösung) | `IllegalArgumentException`: wenn die Textur unbekannt ist |
| `int levelCount(String id)` | Liefert die Anzahl Stufen einer Textur. | `id`: Kennung | Stufenanzahl | `IllegalArgumentException`: wenn die Textur unbekannt ist |

## `MipStreamingController.Upload`

```text
static final record MipStreamingController.Upload
```

Eine nachzuladende Stufe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `texture` | `String` | Kennung der Textur |
| `level` | `int` | geladene Mip-Stufe |
| `bytes` | `long` | Bytes dieser Stufe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Upload(String texture, int level, long bytes)` | – | `texture`<br>`level`<br>`bytes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String texture()` | – | – | – | – |
| `int level()` | – | – | – | – |
| `long bytes()` | – | – | – | – |

## `ModeShiftModifier`

```text
final class ModeShiftModifier
```

Schaltet beim Halten einer Modifikatortaste einen `InputActionLayer` zu, der D-Pad oder Stick neu belegt (`#2464`). Vor jedem `InputActionStack#resolve` aufrufen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ModeShiftModifier(String modifierControl, InputActionLayer layer)` | Erstellt einen Mode-Shift. | `modifierControl`: Steuerelement-ID, z. B. `"pad:4"` für L1 (siehe `InputActionStack#gamepadButton(int)`)<br>`layer`: Belegung, die gilt, solange der Modifikator gehalten wird | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean update(InputActionStack stack, InputActionStack.ControlReader reader)` | Schaltet den Layer passend zum Modifikator. | `stack`: Action-Stack<br>`reader`: aktuelle Eingabewerte | `true`, solange der Mode-Shift aktiv ist | – |

## `ModJsonPatchEngine`

```text
final class ModJsonPatchEngine
```

Strukturelle JSON-Patch-Hooks für Mods (`#2840`): Mods erweitern Daten-JSONs (Dialogknoten, Item-Tabellen, UI-Styles) über `*.vpatch.json`-Dateien, statt ganze Dateien zu überschreiben. Format einer Patch-Datei: \{ "target": "data/items.json", "patch": \[ \{ "op": "add", "path": "/potion/heal", "value": 50 \} \] \} RFC 6902 (JSON Patch) \{ "target": "data/items.json", "merge": \{ "sword": \{ "damage": 12 \} \} \} RFC 7386 (JSON Merge Patch) Unterstützt alle RFC-6902-Operationen (`add`, `remove`, `replace`, `move`, `copy`, `test`) mit JSON-Pointern nach RFC 6901 (inkl. `~0`/`~1` und `-` für Array-Anhang). Jeder Patch ist atomar: Schlägt eine Operation fehl, bleibt das Dokument für diesen Mod unverändert. Konflikte entstehen nur, wenn zwei verschiedene Mods denselben Pfad oder einen Vorfahren/Nachfahren davon berühren; sie werden gemeldet (Reihenfolge der Mods entscheidet, letzter gewinnt).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PATCH_SUFFIX` | `String` | `".vpatch.json"` | Dateiendung von Mod-Patches. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<ModJsonPatchEngine.ModPatch> loadModPatches(Path modsRoot)` | Lädt alle Patches unterhalb von `modsRoot/<modId>/**``{@value #PATCH_SUFFIX}`; Mods in alphabetischer Reihenfolge, innerhalb eines Mods nach Dateipfad. | `modsRoot`: Wurzel der Mod-Verzeichnisse | Patches | `IOException`: wenn Dateien nicht lesbar sind |
| `static ModJsonPatchEngine.Result apply(JsonElement base, String target, List<ModJsonPatchEngine.ModPatch> patches)` | Wendet alle Patches für `target` der Reihe nach auf eine Kopie von `base` an. | `base`: Ausgangsdokument (bleibt unverändert)<br>`target`: Ziel-Datei; Patches anderer Ziele werden ignoriert<br>`patches`: Patches aller Mods | Ergebnis mit Dokument, Konflikten und Fehlschlägen | – |
| `static JsonElement applyJsonPatch(JsonElement document, JsonArray operations)` | Wendet einen RFC-6902-JSON-Patch atomar an. | `document`: Ausgangsdokument (bleibt unverändert)<br>`operations`: Operationen | neues Dokument | `IllegalArgumentException`: wenn eine Operation ungültig ist, ein Pfad fehlt oder `test` fehlschlägt |
| `static JsonElement applyMergePatch(JsonElement target, JsonElement patch)` | Wendet einen RFC-7386-JSON-Merge-Patch an (`null` löscht Schlüssel, Objekte werden rekursiv gemischt, alles andere ersetzt). | `target`: Ausgangsdokument (bleibt unverändert)<br>`patch`: Merge-Dokument | neues Dokument | – |
| `static JsonElement get(JsonElement document, String pointer)` | Liest den Wert an einem JSON-Pointer (RFC 6901). | `document`: Dokument<br>`pointer`: Pointer, z. B. `/potion/heal` | Wert | `IllegalArgumentException`: wenn der Pfad nicht existiert |

## `ModJsonPatchEngine.Conflict`

```text
static final record ModJsonPatchEngine.Conflict
```

Konflikt zweier Mods auf überlappenden Pfaden.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `target` | `String` | Ziel-Datei |
| `path` | `String` | Pfad des späteren Mods |
| `firstMod` | `String` | früherer Mod |
| `secondMod` | `String` | späterer Mod (gewinnt) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Conflict(String target, String path, String firstMod, String secondMod)` | – | `target`<br>`path`<br>`firstMod`<br>`secondMod` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String target()` | – | – | – | – |
| `String path()` | – | – | – | – |
| `String firstMod()` | – | – | – | – |
| `String secondMod()` | – | – | – | – |

## `ModJsonPatchEngine.ModPatch`

```text
static final record ModJsonPatchEngine.ModPatch
```

Ein Patch eines Mods für eine Zieldatei.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `modId` | `String` | Mod-Kennung |
| `target` | `String` | Ziel-Datei (relativer Pfad, z. B. `items.json`) |
| `operations` | `JsonArray` | RFC-6902-Operationen oder `null` |
| `merge` | `JsonElement` | RFC-7386-Merge-Dokument oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ModPatch(String modId, String target, JsonArray operations, JsonElement merge)` | Validiert den Patch. | `modId`: Mod-Kennung<br>`target`: Ziel-Datei<br>`operations`: RFC-6902-Operationen<br>`merge`: Merge-Dokument | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ModJsonPatchEngine.ModPatch parse(String modId, String json)` | Liest einen Patch aus seiner JSON-Darstellung. | `modId`: Mod-Kennung<br>`json`: Inhalt einer `*.vpatch.json` | Patch | `IllegalArgumentException`: bei ungültigem Format |
| `List<String> touchedPaths()` | Liefert alle vom Patch berührten JSON-Pointer. | – | Pfade | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String modId()` | – | – | – | – |
| `String target()` | – | – | – | – |
| `JsonArray operations()` | – | – | – | – |
| `JsonElement merge()` | – | – | – | – |

## `ModJsonPatchEngine.Result`

```text
static final record ModJsonPatchEngine.Result
```

Ergebnis der Anwendung aller Patches einer Zieldatei.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `document` | `JsonElement` | gepatchtes Dokument |
| `appliedMods` | `List<String>` | erfolgreich angewandte Mods in Reihenfolge |
| `conflicts` | `List<ModJsonPatchEngine.Conflict>` | erkannte Konflikte |
| `failures` | `List<String>` | fehlgeschlagene Patches (Mod: Grund), deren Änderungen verworfen wurden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(JsonElement document, List<String> appliedMods, List<ModJsonPatchEngine.Conflict> conflicts, List<String> failures)` | Kopiert die Listen. | `document`: Dokument<br>`appliedMods`: angewandte Mods<br>`conflicts`: Konflikte<br>`failures`: Fehlschläge | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `JsonElement document()` | – | – | – | – |
| `List<String> appliedMods()` | – | – | – | – |
| `List<ModJsonPatchEngine.Conflict> conflicts()` | – | – | – | – |
| `List<String> failures()` | – | – | – | – |

## `ModScriptSandbox`

```text
final class ModScriptSandbox
```

Gehärtete `ClassLoader`-Sandbox für nicht vertrauenswürdige Mod-Skripte (`#3235`). Erzwingt Defense-in-Depth aus zwei Schichten: • Statische JVMS-§4.4-Bytecode-Prüfung vor dem Definieren jeder Klasse (prüft Konstantenpool, Feld-/Methodendeskriptoren, `ACC_NATIVE`-Verbot sowie Verbot von `Object.getClass()`, `java.lang.Class`, `java.io.*`, `java.nio.file.*`, `java.net.*`, `java.lang.reflect.*`, `java.lang.invoke.*`, `java.lang.foreign.*`, `System`/`Runtime`/`ProcessBuilder`/`Thread`). • Restriktiver `SandboxClassLoader` ohne Eltern-Delegation, der zur Laufzeit ausschließlich eine minimale Allowlist sicherer Wert-/Collection-Klassen sowie `de.swfdtf.core.api.*` auflöst und jeden Zugriff auf sonstige Pakete oder Ressourcen mit `ModSandboxException` abweist.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ModScriptSandbox()` | Erzeugt eine Sandbox mit Standard-Allowlist (ausschließlich `de.swfdtf.core.api.*` als Host-API). | – | – |
| `ModScriptSandbox(Set<String> allowedApiPackages, ClassLoader hostApiClassLoader)` | Erzeugt eine Sandbox mit explizit erlaubten Host-API-Paketpräfixen. | `allowedApiPackages`: Paketpräfixe im Punkt- oder Slash-Format (z. B. `"de.swfdtf.core.api."`)<br>`hostApiClassLoader`: Klassenlader zum Auflösen erlaubter Host-API-Typen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<ModScriptSandbox.Violation> scanBytecode(byte[] classBytes, Set<String> modInternalNames)` | Prüft ein Klassendatei-Byte-Array gegen die Sandbox-Allowlist ohne die Klasse zu laden. | `classBytes`: rohe `.class`-Bytes<br>`modInternalNames`: alle internen Klassennamen dieses Mod-Pakets (dürfen sich untereinander referenzieren) | unveränderliche Liste gefundener Verstöße (leer, wenn zulässig) | `IOException`: bei ungültiger Klassendatei |
| `ModScriptSandbox.SandboxClassLoader createClassLoader(Map<String, byte[]> modClasses)` | Erzeugt einen gehärteten `SandboxClassLoader` aus einem Satz roher Klassendateien (binärer Name → Bytes). Prüft vor dem Laden alle Klassen statisch und wirft bei dem ersten Verstoß `ModSandboxException`. | `modClasses`: Map von binärem Klassennamen (z. B. `"mod.Example"`) auf `.class`-Bytes | isolierter `SandboxClassLoader` | `IOException`: bei beschädigtem Bytecode<br>`ModSandboxException`: bei Verletzung der Sandbox-Allowlist |
| `<T> T loadAndInstantiate(String binaryClassName, byte[] classBytes, Class<T> expectedType)` | Lädt und instanziiert eine einzelne Mod-Klasse über ihre no-arg-Konstruktorsignatur in einer frischen Sandbox. | `binaryClassName`: binärer Klassenname<br>`classBytes`: rohe `.class`-Bytes<br>`expectedType`: erwarteter Basistyp / API-Interface | neu erzeugte Mod-Instanz | `IOException`: bei ungültigen Klassendaten<br>`ModSandboxException`: bei Verstoß gegen die Sandbox |

## `ModScriptSandbox.ModSandboxException`

```text
static final class ModScriptSandbox.ModSandboxException extends SecurityException
```

Ausnahme bei blockiertem Sandbox-Zugriff oder verbotener Bytecode-Referenz.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ModSandboxException(String message)` | Erzeugt eine Sandbox-Ausnahme. | `message`: Beschreibung des Verstoßes | – |
| `ModSandboxException(String message, Throwable cause)` | Erzeugt eine Sandbox-Ausnahme mit Ursache. | `message`: Beschreibung des Verstoßes<br>`cause`: ursprüngliche Ausnahme | – |

## `ModScriptSandbox.SandboxClassLoader`

```text
static final class ModScriptSandbox.SandboxClassLoader extends ClassLoader
```

Isolierter `ClassLoader` für Mod-Skripte mit deaktivierter Eltern-Delegation und strikter Allowlist.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `URL getResource(String name)` | – | `name` | – | – |
| `Enumeration<URL> getResources(String name)` | – | `name` | – | – |
| `InputStream getResourceAsStream(String name)` | – | `name` | – | – |

## `ModScriptSandbox.Violation`

```text
static final record ModScriptSandbox.Violation
```

Dokumentierter Bytecode-Verstoß gegen die Mod-Sandbox-Allowlist.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `className` | `String` | interner Name der geprüften Mod-Klasse |
| `detail` | `String` | konkrete Beschreibung der blockierten Referenz |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Violation(String className, String detail)` | – | `className`<br>`detail` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String className()` | – | – | – | – |
| `String detail()` | – | – | – | – |

## `MotionInputMatcher`

```text
final class MotionInputMatcher
```

Bewegungssequenz- und Fighting-Motion-Recognizer im 64-Tick-Ringpuffer (`#2433`). Erkennt klassische Numpad-Bewegungsmuster (`236` Quarter-Circle, `623` Dragon-Punch, `41236` Half-Circle, `4~6` Charge sowie freie Sequenzen) auf Basis der Blickrichtung (`facingRight`) und eines konfigurierbaren `ToleranceProfile`s. Die Numpad-Notation orientiert sich an einer rechtsblickenden Figur: `2` = Unten, `3` = Unten-Vorne, `6` = Vorne, `4` = Hinten, `1` = Unten-Hinten, `5` = Neutral. Blickt die Figur nach links (`facingRight == false`), werden Eingaben automatisch horizontal gespiegelt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_BUFFER_CAPACITY` | `int` | `64` | Standardtiefe des Ringpuffers (Ticks). |
| `DEFAULT_WINDOW_NANOS` | `long` | `180000000` | Standard-Zeitfenster für Sequenzen: 180 ms. |
| `DEFAULT_CHARGE_NANOS` | `long` | `500000000` | Standard-Ladedauer für Charge-Motions: 500 ms. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MotionInputMatcher()` | Erzeugt einen Matcher mit 64-Tick-Puffer und `ToleranceProfile#STRICT`. | – | – |
| `MotionInputMatcher(MotionInputMatcher.ToleranceProfile profile)` | Erzeugt einen Matcher mit 64-Tick-Puffer und wählbarem Profil. | `profile`: Toleranzprofil | – |
| `MotionInputMatcher(int capacity, MotionInputMatcher.ToleranceProfile profile)` | Erzeugt einen Matcher mit wählbarer Puffergröße und Profil. | `capacity`: Ringpufferkapazität (`>= 8`)<br>`profile`: Toleranzprofil | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `MotionInputMatcher register(MotionInputMatcher.MotionSpec spec)` | Registriert eine Motion-Spezifikation. | `spec`: Motion-Spezifikation | dieser Matcher | – |
| `void setLockout(String motionName, boolean locked)` | Sperrt eine Bewegung vorübergehend (z. B. „DP-Lockout“), damit die nächstrangige greift (`#2519`). | `motionName`: Name<br>`locked`: gesperrt | – | – |
| `void setProfile(MotionInputMatcher.ToleranceProfile profile)` | Aktualisiert das Toleranzprofil. | `profile`: neues Profil | – | – |
| `MotionInputMatcher.ToleranceProfile profile()` | Aktuelles Toleranzprofil. | – | Profil | – |
| `void setFacingRight(boolean facingRight)` | Legt die Blickrichtung der Figur fest (`true` = nach rechts). | `facingRight`: `true` für rechts, `false` für links | – | – |
| `boolean isFacingRight()` | Ob die Figur nach rechts blickt. | – | `true` für rechts | – |
| `int bufferCapacity()` | Pufferkapazität in Ticks. | – | Kapazität | – |
| `int bufferedTicks()` | Aktuell gepufferte Tick-Anzahl (`0..capacity`). | – | Anzahl | – |
| `void reset()` | Leert den Ringpuffer und setzt laufende Charge-Zähler zurück. | – | – | – |
| `static int numpadFromCardinals(boolean left, boolean right, boolean down, boolean up)` | Wandelt digitale Kardinalrichtungen in Numpad-Notation (`1..9`, neutral `5`) um. | `left`: Links<br>`right`: Rechts<br>`down`: Unten<br>`up`: Oben | Numpad-Richtung `1..9` | – |
| `static int numpadFromAxes(float x, float y, float deadzone)` | Wandelt analoge Stick-Achsen in Numpad-Notation (`1..9`, neutral `5`) um. | `x`: horizontale Achse (`-1..1`)<br>`y`: vertikale Achse (`-1..1`, positiv = oben)<br>`deadzone`: Schwellwert je Achse | Numpad-Richtung `1..9` | – |
| `static int mirrorHorizontal(int dir)` | Spiegelt eine Numpad-Richtung horizontal (`1↔3, 4↔6, 7↔9`). | `dir`: Numpad-Richtung `1..9` | gespiegelte Richtung | – |
| `Optional<MotionInputMatcher.Match> record(int numpadDirection, String button, long timestampNanos)` | Zeichnet einen Tick mit einer einzelnen Numpad-Richtung und optional einer gedrückten Taste auf. | `numpadDirection`: Numpad-Richtung `1..9`<br>`button`: gedrückte Taste oder `null`<br>`timestampNanos`: monotoner Zeitstempel in Nanosekunden | erkannte Motion mit höchster Priorität oder leer | – |
| `Optional<MotionInputMatcher.Match> record(int numpadDirection, Collection<String> heldButtons, long timestampNanos)` | Zeichnet einen Tick mit einer einzelnen Numpad-Richtung und allen gehaltenen Tasten auf. | `numpadDirection`: Numpad-Richtung `1..9`<br>`heldButtons`: aktuell gehaltene Tasten<br>`timestampNanos`: monotoner Zeitstempel in Nanosekunden | erkannte Motion mit höchster Priorität oder leer | – |
| `Optional<MotionInputMatcher.Match> recordTransition(int dirA, int dirB, Collection<String> heldButtons, long timestampNanos)` | Zeichnet einen Übergangs-Tick mit zwei aktiven Numpad-Richtungen (z. B. `23` als Übergang `(2, 3)`) auf. | `dirA`: erste Richtung `1..9`<br>`dirB`: zweite Richtung `1..9`<br>`heldButtons`: aktuell gehaltene Tasten<br>`timestampNanos`: monotoner Zeitstempel in Nanosekunden | erkannte Motion mit höchster Priorität oder leer | – |
| `Optional<MotionInputMatcher.Match> recordDirectionMask(int rawDirectionMask, Collection<String> heldButtons, long timestampNanos)` | Zeichnet einen Tick mit beliebiger Richtungs-Bitmaske (`1 << dir`) und gehaltenen Tasten auf. | `rawDirectionMask`: Richtungs-Bitmaske (`1 << 1 .. 1 << 9`)<br>`heldButtons`: aktuell gehaltene Tasten<br>`timestampNanos`: monotoner Zeitstempel in Nanosekunden | erkannte Motion mit höchster Priorität oder leer | – |

## `MotionInputMatcher.Match`

```text
static final record MotionInputMatcher.Match
```

Erkannte Motion mit Auslösezeitpunkt und Gesamtdauer der Sequenz.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `motionName` | `String` | Name der erkannten Motion |
| `triggerTimeNanos` | `long` | Zeitstempel des Auslöse-Ticks |
| `elapsedNanos` | `long` | Dauer vom ersten Sequenzschritt bis zur Auslösung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Match(String motionName, long triggerTimeNanos, long elapsedNanos)` | – | `motionName`<br>`triggerTimeNanos`<br>`elapsedNanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String motionName()` | – | – | – | – |
| `long triggerTimeNanos()` | – | – | – | – |
| `long elapsedNanos()` | – | – | – | – |

## `MotionInputMatcher.MotionSpec`

```text
static final record MotionInputMatcher.MotionSpec
```

Beschreibung einer erkennbaren Motion.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Aktionsname (z. B. `"FIREBALL"`) |
| `directions` | `int[]` | Numpad-Richtungsfolge für Sequenzen (leer bei Charge-Motions) |
| `chargeDirection` | `int` | Numpad-Laderichtung `1..9` (0 bei Sequenz-Motions) |
| `releaseDirection` | `int` | Numpad-Auslöserichtung `1..9` (0 bei Sequenz-Motions) |
| `minChargeNanos` | `long` | erforderliche Ladedauer in ns (0 bei Sequenz-Motions) |
| `button` | `String` | erforderliche Auslösetaste (frisch gedrückt) oder `null` für reine Bewegung |
| `windowNanos` | `long` | eigenes Zeitfenster in ns (`<= 0` nutzt Profilstandard) |
| `priority` | `int` | Priorität (höher gewinnt bei gleichzeitigem Treffer) |
| `releaseTrigger` | `boolean` | löst auch beim Loslassen der Taste aus (`#2459`) |
| `minHeldTicks` | `int` | Mindesthaltedauer in Ticks für das Loslassen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MotionSpec(String name, int[] directions, int chargeDirection, int releaseDirection, long minChargeNanos, String button, long windowNanos, int priority, boolean releaseTrigger, int minHeldTicks)` | Validiert und kopiert das Richtungsfeld. | `name`: Aktionsname<br>`directions`: Richtungsfolge<br>`chargeDirection`: Laderichtung<br>`releaseDirection`: Auslöserichtung<br>`minChargeNanos`: Mindestladedauer<br>`button`: Auslösetaste<br>`windowNanos`: Zeitfenster<br>`priority`: Priorität<br>`releaseTrigger`<br>`minHeldTicks` | – |
| `MotionSpec(String name, int[] directions, int chargeDirection, int releaseDirection, long minChargeNanos, String button, long windowNanos, int priority)` | Spezifikation, die nur beim Drücken auslöst. | `name`: Name der Bewegung<br>`directions`: Richtungsfolge<br>`chargeDirection`: Ladrichtung oder 0<br>`releaseDirection`: Auslöserichtung der Ladebewegung<br>`minChargeNanos`: Mindestladezeit<br>`button`: Taste oder `null`<br>`windowNanos`: Zeitfenster<br>`priority`: Rang bei Überschneidung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `MotionInputMatcher.MotionSpec withReleaseTrigger(int minTicks)` | Liefert eine Kopie, die zusätzlich beim Loslassen der Taste auslöst (Negative Edge, `#2459`). | `minTicks`: so viele `record`-Aufrufe muss die Taste mindestens gehalten worden sein | Spezifikation mit Release-Trigger | – |
| `boolean isCharge()` | Ob es sich um eine Charge-Motion handelt. | – | `true` bei Charge-Motion | – |
| `static MotionInputMatcher.MotionSpec quarterCircleForward(String name, String button)` | Quarter-Circle Forward (`236`). | `name`: Aktionsname<br>`button`: Auslösetaste | Spezifikation | – |
| `static MotionInputMatcher.MotionSpec quarterCircleForward(String name, String button, long windowNanos)` | Quarter-Circle Forward (`236`) mit explizitem Zeitfenster. | `name`: Aktionsname<br>`button`: Auslösetaste<br>`windowNanos`: Zeitfenster in ns (`<= 0` nutzt Profilstandard) | Spezifikation | – |
| `static MotionInputMatcher.MotionSpec quarterCircleBack(String name, String button)` | Quarter-Circle Back (`214`). | `name`: Aktionsname<br>`button`: Auslösetaste | Spezifikation | – |
| `static MotionInputMatcher.MotionSpec quarterCircleBack(String name, String button, long windowNanos)` | Quarter-Circle Back (`214`) mit explizitem Zeitfenster. | `name`: Aktionsname<br>`button`: Auslösetaste<br>`windowNanos`: Zeitfenster in ns | Spezifikation | – |
| `static MotionInputMatcher.MotionSpec dragonPunch(String name, String button)` | Dragon-Punch (`623`). | `name`: Aktionsname<br>`button`: Auslösetaste | Spezifikation | – |
| `static MotionInputMatcher.MotionSpec dragonPunch(String name, String button, long windowNanos)` | Dragon-Punch (`623`) mit explizitem Zeitfenster. | `name`: Aktionsname<br>`button`: Auslösetaste<br>`windowNanos`: Zeitfenster in ns | Spezifikation | – |
| `static MotionInputMatcher.MotionSpec halfCircleForward(String name, String button)` | Half-Circle Forward (`41236`). | `name`: Aktionsname<br>`button`: Auslösetaste | Spezifikation | – |
| `static MotionInputMatcher.MotionSpec halfCircleForward(String name, String button, long windowNanos)` | Half-Circle Forward (`41236`) mit explizitem Zeitfenster. | `name`: Aktionsname<br>`button`: Auslösetaste<br>`windowNanos`: Zeitfenster in ns | Spezifikation | – |
| `static MotionInputMatcher.MotionSpec halfCircleBack(String name, String button)` | Half-Circle Back (`63214`). | `name`: Aktionsname<br>`button`: Auslösetaste | Spezifikation | – |
| `static MotionInputMatcher.MotionSpec halfCircleBack(String name, String button, long windowNanos)` | Half-Circle Back (`63214`) mit explizitem Zeitfenster. | `name`: Aktionsname<br>`button`: Auslösetaste<br>`windowNanos`: Zeitfenster in ns | Spezifikation | – |
| `static MotionInputMatcher.MotionSpec charge(String name, int chargeDirection, int releaseDirection, long minChargeNanos, String button, long windowNanos)` | Charge-Motion (z. B. `4~6`). | `name`: Aktionsname<br>`chargeDirection`: Laderichtung (`1..9`, nicht `5`)<br>`releaseDirection`: Auslöserichtung (`1..9`, nicht `5`)<br>`minChargeNanos`: Mindestladedauer in ns<br>`button`: Auslösetaste<br>`windowNanos`: Übergangs-Zeitfenster zwischen Laden und Auslösen in ns | Spezifikation | – |
| `static MotionInputMatcher.MotionSpec sequence(String name, int[] directions, String button, long windowNanos, int priority)` | Allgemeine Sequenz-Motion. | `name`: Aktionsname<br>`directions`: Numpad-Richtungsfolge<br>`button`: Auslösetaste (oder `null`)<br>`windowNanos`: Zeitfenster in ns (`<= 0` nutzt Profilstandard)<br>`priority`: Priorität | Spezifikation | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int[] directions()` | – | – | – | – |
| `int chargeDirection()` | – | – | – | – |
| `int releaseDirection()` | – | – | – | – |
| `long minChargeNanos()` | – | – | – | – |
| `String button()` | – | – | – | – |
| `long windowNanos()` | – | – | – | – |
| `int priority()` | – | – | – | – |
| `boolean releaseTrigger()` | – | – | – | – |
| `int minHeldTicks()` | – | – | – | – |

## `MotionInputMatcher.ToleranceProfile`

```text
static final record MotionInputMatcher.ToleranceProfile
```

Toleranzprofil für die Sequenzauswertung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `requireDiagonals` | `boolean` | ob Diagonalen (z. B. `3` in `236`) zwingend vorhanden sein müssen |
| `maxIntermediateNoise` | `int` | maximal erlaubte fremde Zwischenrichtungsticks |
| `defaultWindowNanos` | `long` | Standard-Zeitfenster in Nanosekunden |
| `buttonBufferNanos` | `long` | zulässiger Abstand zwischen letzter Richtung und Auslösetaste |
| `allowDiagonalCharge` | `boolean` | ob angrenzende Diagonalen (z. B. `1`/`7` bei `4`) mitladen |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `STRICT` | `MotionInputMatcher.ToleranceProfile` | – | Striktes Profil: exakte Diagonalen, kein Rauschen, 180-ms-Fenster. |
| `LENIENT` | `MotionInputMatcher.ToleranceProfile` | – | Großzügiges Profil: fehlende Diagonalen erlaubt, bis zu 2 Störticks, 220-ms-Fenster. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ToleranceProfile(boolean requireDiagonals, int maxIntermediateNoise, long defaultWindowNanos, long buttonBufferNanos, boolean allowDiagonalCharge)` | Validiert die Profilparameter. | `requireDiagonals`: Diagonalpflicht<br>`maxIntermediateNoise`: max. Rauschticks (`>= 0`)<br>`defaultWindowNanos`: Standardfenster in ns (`> 0`)<br>`buttonBufferNanos`: Tastenpuffer in ns (`>= 0`)<br>`allowDiagonalCharge`: Diagonal-Charge erlaubt | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean requireDiagonals()` | – | – | – | – |
| `int maxIntermediateNoise()` | – | – | – | – |
| `long defaultWindowNanos()` | – | – | – | – |
| `long buttonBufferNanos()` | – | – | – | – |
| `boolean allowDiagonalCharge()` | – | – | – | – |

## `MpscRingBuffer`

```text
final class MpscRingBuffer<E> extends MpscPad4<E> implements LockFreeRingBuffer<E>
```

Lock-freier Multi-Producer / Single-Consumer-Ringpuffer mit 128-Byte-Cache-Line-Padding (`#3433`). Beliebig viele Producer-Threads dürfen gleichzeitig `offer(Object)` aufrufen; genau ein Consumer-Thread darf `poll()`, `relaxedPoll()`, `peek()` oder `drain(Consumer, int)` aufrufen. Verwendet ausschließlich atomare `VarHandle`-CAS- und Acquire/Release-Operationen ohne jegliche `synchronized`-Blöcke.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MpscRingBuffer(int requestedCapacity)` | Erzeugt einen MPSC-Ringpuffer mit mindestens der gewünschten Kapazität (aufgerundet auf die nächste Zweierpotenz, mindestens 2). | `requestedCapacity`: Mindestkapazität (&gt;= 1) | `IllegalArgumentException`: wenn `requestedCapacity < 1` oder `> SpscRingBuffer.MAX_CAPACITY` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean offer(E element)` | `{@inheritDoc}` | `element` | – | – |
| `E poll()` | `{@inheritDoc}` | – | – | – |
| `E relaxedPoll()` | Nicht-spinnende Variante von `poll()`: liefert sofort `null`, falls der Puffer leer ist oder ein Producer seinen bereits reservierten Slot noch nicht sichtbar geschrieben hat. | – | ältestes Element oder `null` | – |
| `E peek()` | `{@inheritDoc}` | – | – | – |
| `int drain(Consumer<? super E> consumer, int limit)` | `{@inheritDoc}` | `consumer`<br>`limit` | – | – |
| `int capacity()` | `{@inheritDoc}` | – | – | – |
| `int size()` | `{@inheritDoc}` | – | – | – |
| `boolean isEmpty()` | `{@inheritDoc}` | – | – | – |

## `MultiClientLauncher`

```text
final class MultiClientLauncher implements AutoCloseable
```

Multi-Instanz-Testmodus für das Studio (`#5050`). Startet einen Server und mehrere Clients als getrennte JVM-Prozesse , die jeweils ein `NetScriptBindings`-Skript ausführen. Der Server bindet einen freien Loopback-Port und meldet ihn per `{@value NetScriptBindings#HOSTED_PREFIX}`…; sobald diese Zeile erscheint, werden die Clients mit diesem Port gestartet und verbinden sich automatisch. Die Ausgaben aller Prozesse laufen in eine gemeinsame, zeitlich geordnete `SharedLogView` (Quelle `server`, `client-1`, …), die das Studio an seine Log-Konsole hängt. `launchLocalSession(int)` ist die Ein-Klick-Aktion (Studio-Palette `net.multiclient`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LOBBY_RESOURCE` | `String` | `"/de/swfdtf/core/netscript/multi_client_lobby.vjava"` | Klassenpfad-Ressource des eingebauten Lobby-Skripts. |
| `SERVER_SOURCE` | `String` | `"server"` | Quellname des Servers in der Log-Ansicht. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MultiClientLauncher()` | Erzeugt einen Launcher mit 30 s Skript-Zeitlimit je Instanz. | – | – |
| `MultiClientLauncher(Duration scriptTimeout)` | Erzeugt einen Launcher. | `scriptTimeout`: Zeitlimit, das jede Instanz für `join`/`await` erhält | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `MultiClientLauncher.SharedLogView logView()` | Liefert die gemeinsame Log-Ansicht. | – | Log-Ansicht | – |
| `MultiClientLauncher.SharedLogView launchLocalSession(int clientCount)` | Ein-Klick-Aktion: startet einen Server und `clientCount` Clients mit dem eingebauten Lobby-Skript; alle Clients verbinden sich automatisch. | `clientCount`: Anzahl Clients (≥ 1) | gemeinsame Log-Ansicht | `IOException`: wenn Skript oder Prozesse nicht angelegt werden können |
| `MultiClientLauncher.SharedLogView launch(Path script, int clientCount, Map<String, String> extraParams)` | Startet Server und Clients für ein beliebiges Netz-Skript. Der Server erhält `role=host port=0`, jeder Client `role=client port=<server-port>`, alle zusätzlich `extraParams`. | `script`: Skriptdatei<br>`clientCount`: Anzahl Clients (≥ 1)<br>`extraParams`: weitere Skript-Parameter | gemeinsame Log-Ansicht | `IOException`: wenn der Server-Prozess nicht startet |
| `List<Process> processes()` | Liefert alle gestarteten Prozesse (Server zuerst). | – | Prozesse | – |
| `boolean awaitAll(Duration timeout)` | Wartet, bis alle gestarteten Prozesse beendet sind. | `timeout`: Zeitlimit | `true`, wenn alle beendet sind | `InterruptedException`: bei Unterbrechung |
| `void close()` | Beendet alle noch laufenden Instanzen. | – | – | – |

## `MultiClientLauncher.LogLine`

```text
static final record MultiClientLauncher.LogLine
```

Zeile der gemeinsamen Log-Ansicht.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `nanos` | `long` | Empfangszeitpunkt (`System#nanoTime()`) |
| `source` | `String` | Prozessquelle (`server`, `client-1`, …) |
| `text` | `String` | Ausgabezeile |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LogLine(long nanos, String source, String text)` | – | `nanos`<br>`source`<br>`text` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String format()` | Formatiert die Zeile als `[quelle] text`. | – | formatierte Zeile | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long nanos()` | – | – | – | – |
| `String source()` | – | – | – | – |
| `String text()` | – | – | – | – |

## `MultiClientLauncher.SharedLogView`

```text
static final class MultiClientLauncher.SharedLogView
```

Thread-sichere, gemeinsame Log-Ansicht aller gestarteten Instanzen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SharedLogView()` | Erzeugt eine leere Ansicht. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void append(String source, String text)` | Hängt eine Zeile an und benachrichtigt Listener. | `source`: Quelle<br>`text`: Text | – | – |
| `void addListener(Consumer<MultiClientLauncher.LogLine> listener)` | Registriert einen Listener für neue Zeilen. | `listener`: Listener | – | – |
| `List<MultiClientLauncher.LogLine> lines()` | Liefert eine Momentaufnahme aller Zeilen in Empfangsreihenfolge. | – | Zeilen | – |
| `List<String> linesFrom(String source)` | Liefert die Zeilen einer Quelle. | `source`: Quelle | Texte | – |
| `boolean await(Predicate<MultiClientLauncher.LogLine> predicate, int count, Duration timeout)` | Wartet, bis `count` Zeilen das Prädikat erfüllen. | `predicate`: Prädikat<br>`count`: benötigte Anzahl<br>`timeout`: Zeitlimit | `true`, wenn erreicht | `InterruptedException`: bei Unterbrechung |

## `MultiTriggerInputNode`

```text
final class MultiTriggerInputNode
```

Deterministischer Tap-, Hold- und Double-Tap-Multiplexer pro Input-Kontext (`#2443`). Erlaubt es, einer Taste innerhalb eines benannten Input-Kontexts bis zu drei getrennte Aktionen (`ShortTap`, `Hold > 220 ms`, `DoubleTap < 260 ms`) zuzuordnen. Bei Loslassen vor der Hold-Schwelle wird der Hold-Pfad sauber abgebrochen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_HOLD_THRESHOLD_NANOS` | `long` | `220000000` | Standard-Hold-Schwelle: 220 ms (`elapsed > 220 ms`). |
| `DEFAULT_DOUBLE_TAP_WINDOW_NANOS` | `long` | `260000000` | Standard-Double-Tap-Fenster: 260 ms (`secondPress - firstPress < 260 ms`). |
| `DEFAULT_CONTEXT` | `String` | `"default"` | Standard-Kontextname für einfache Einzelkonfigurationen. |
| `DEFAULT_CONTROL` | `String` | `"default"` | Standard-Steuer-ID für Einzel-Tasten-Überladungen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MultiTriggerInputNode()` | Erzeugt einen leeren Multiplexer mit aktivem Standard-Kontext `"default"`. | – | – |
| `MultiTriggerInputNode(MultiTriggerInputNode.Binding defaultBinding)` | Erzeugt einen Multiplexer mit einer Standardbelegung für `"default"` / `"default"`. | `defaultBinding`: Standardbelegung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `MultiTriggerInputNode bind(String context, String controlId, MultiTriggerInputNode.Binding binding)` | Registriert eine Tastenbelegung für einen bestimmten Input-Kontext. | `context`: Kontextname<br>`controlId`: Steuer-ID<br>`binding`: Aktionsbelegung | dieser Multiplexer | – |
| `void setActiveContext(String context)` | Wechselt den aktiven Input-Kontext und setzt laufende Zustandsautomaten sauber auf `State#IDLE` zurück. | `context`: neuer Kontextname | – | – |
| `String activeContext()` | Aktiver Input-Kontext. | – | Kontextname | – |
| `void reset()` | Setzt die Zustände aller Steuer-Kanäle auf `State#IDLE` zurück. | – | – | – |
| `List<MultiTriggerInputNode.TriggerEvent> press(long timestampNanos)` | Verarbeitet einen Tastendruck auf `DEFAULT_CONTROL`. | `timestampNanos`: monotoner Zeitstempel in Nanosekunden | ausgelöste Ereignisse | – |
| `List<MultiTriggerInputNode.TriggerEvent> press(String controlId, long timestampNanos)` | Verarbeitet einen Tastendruck auf einer bestimmten Steuer-ID. | `controlId`: Steuer-ID<br>`timestampNanos`: monotoner Zeitstempel in Nanosekunden | ausgelöste Ereignisse | – |
| `List<MultiTriggerInputNode.TriggerEvent> release(long timestampNanos)` | Verarbeitet das Loslassen auf `DEFAULT_CONTROL`. | `timestampNanos`: monotoner Zeitstempel in Nanosekunden | ausgelöste Ereignisse | – |
| `List<MultiTriggerInputNode.TriggerEvent> release(String controlId, long timestampNanos)` | Verarbeitet das Loslassen auf einer bestimmten Steuer-ID. | `controlId`: Steuer-ID<br>`timestampNanos`: monotoner Zeitstempel in Nanosekunden | ausgelöste Ereignisse | – |
| `List<MultiTriggerInputNode.TriggerEvent> poll(long timestampNanos)` | Wertet zeitabhängige Übergänge (Hold-Schwelle und Double-Tap-Ablauf) für alle Kanäle aus. | `timestampNanos`: aktueller monotoner Zeitstempel in Nanosekunden | ausgelöste Ereignisse in Kanalreihenfolge | – |
| `MultiTriggerInputNode.State state()` | Zustand von `DEFAULT_CONTROL`. | – | Zustand | – |
| `MultiTriggerInputNode.State state(String controlId)` | Zustand einer bestimmten Steuer-ID. | `controlId`: Steuer-ID | Zustand | – |
| `boolean isHolding()` | Ob sich `DEFAULT_CONTROL` im `State#HOLDING` befindet. | – | `true` bei aktivem Hold | – |
| `boolean isHolding(String controlId)` | Ob sich eine Steuer-ID im `State#HOLDING` befindet. | `controlId`: Steuer-ID | `true` bei aktivem Hold | – |

## `MultiTriggerInputNode.Binding`

```text
static final record MultiTriggerInputNode.Binding
```

Aktionsbelegung für bis zu drei Auslösepfade einer Taste.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `shortTapAction` | `String` | Aktion für kurzes Tippen (oder `null`) |
| `holdAction` | `String` | Aktion für langes Halten (oder `null`) |
| `doubleTapAction` | `String` | Aktion für Doppeltipp (oder `null`) |
| `holdThresholdNanos` | `long` | Hold-Schwelle in Nanosekunden (`> 0`) |
| `doubleTapWindowNanos` | `long` | Double-Tap-Fenster in Nanosekunden (`> 0`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Binding(String shortTapAction, String holdAction, String doubleTapAction, long holdThresholdNanos, long doubleTapWindowNanos)` | Validiert Schwellwerte und Aktionen. | `shortTapAction`: ShortTap-Aktion<br>`holdAction`: Hold-Aktion<br>`doubleTapAction`: DoubleTap-Aktion<br>`holdThresholdNanos`: Hold-Schwelle in ns<br>`doubleTapWindowNanos`: DoubleTap-Fenster in ns | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MultiTriggerInputNode.Binding of(String shortTapAction, String holdAction, String doubleTapAction)` | Erzeugt eine Belegung mit Standard-Schwellen (220 ms Hold / 260 ms Double-Tap). | `shortTapAction`: ShortTap-Aktion (oder `null`)<br>`holdAction`: Hold-Aktion (oder `null`)<br>`doubleTapAction`: DoubleTap-Aktion (oder `null`) | Belegung | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String shortTapAction()` | – | – | – | – |
| `String holdAction()` | – | – | – | – |
| `String doubleTapAction()` | – | – | – | – |
| `long holdThresholdNanos()` | – | – | – | – |
| `long doubleTapWindowNanos()` | – | – | – | – |

## `MultiTriggerInputNode.State`

```text
static final enum MultiTriggerInputNode.State
```

Zustand des deterministischen Zustandsautomaten pro Taste.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `IDLE` | Ruhezustand, Taste unbetätigt. |
| `PRESSED_FIRST` | Erster Druck aktiv, Warten auf Hold-Schwelle oder Loslassen. |
| `HOLDING` | Hold wurde ausgelöst, Taste wird noch gehalten. |
| `AWAITING_SECOND_TAP` | Erster Tap wurde losgelassen; warte auf zweiten Druck bis Fensterende. |
| `PRESSED_SECOND` | Zweiter Druck aktiv nach bereits ausgelöstem Double-Tap. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MultiTriggerInputNode.State[] values()` | – | – | – | – |
| `static MultiTriggerInputNode.State valueOf(String name)` | – | `name` | – | – |

## `MultiTriggerInputNode.TriggerEvent`

```text
static final record MultiTriggerInputNode.TriggerEvent
```

Ausgelöstes Multiplexer-Ereignis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `context` | `String` | aktiver Input-Kontext |
| `controlId` | `String` | Steuer-ID |
| `kind` | `MultiTriggerInputNode.TriggerKind` | ausgelöster Pfad |
| `action` | `String` | Aktionsname aus dem `Binding` |
| `timestampNanos` | `long` | Zeitstempel der Auslösung in Nanosekunden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TriggerEvent(String context, String controlId, MultiTriggerInputNode.TriggerKind kind, String action, long timestampNanos)` | – | `context`<br>`controlId`<br>`kind`<br>`action`<br>`timestampNanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String context()` | – | – | – | – |
| `String controlId()` | – | – | – | – |
| `MultiTriggerInputNode.TriggerKind kind()` | – | – | – | – |
| `String action()` | – | – | – | – |
| `long timestampNanos()` | – | – | – | – |

## `MultiTriggerInputNode.TriggerKind`

```text
static final enum MultiTriggerInputNode.TriggerKind
```

Ausgelöster Aktionspfad.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SHORT_TAP` | Kurzes Tippen nach Ablauf/ohne Double-Tap-Fenster. |
| `HOLD` | Gehaltene Eingabe über die Hold-Schwelle hinaus. |
| `DOUBLE_TAP` | Zweiter Druck innerhalb des Double-Tap-Fensters. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MultiTriggerInputNode.TriggerKind[] values()` | – | – | – | – |
| `static MultiTriggerInputNode.TriggerKind valueOf(String name)` | – | `name` | – | – |

## `NativeGlRenderDevice`

```text
final class NativeGlRenderDevice implements RenderDevice
```

Echtes OpenGL-Backend des `RenderDevice` (`#3226`): führt einen `RenderCommandBuffer` auf der GPU in einem Offscreen-Framebuffer aus und liest das Ergebnis per `glReadPixels` in das `RenderTarget` zurück (GPU-Frame-Capture). Benötigt beim Erzeugen und bei jedem `submit` einen aktuellen OpenGL-3.3-Core-Kontext (oder neuer). Mischmodi: `RenderBlendMode#REPLACE` ohne Blending, vormultipliziertes Alpha `(ONE, ONE_MINUS_SRC_ALPHA)`, additiv `(ONE, ONE)` — identisch zur Semantik des `SoftwareRasterizer`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NativeGlRenderDevice()` | Erzeugt das Gerät im aktuellen GL-Kontext. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String backendName()` | – | – | – | – |
| `ShaderDialect shaderDialect()` | – | – | – | – |
| `int maxTextureSize()` | – | – | – | – |
| `boolean supportsRenderTargetFormat(RenderTargetFormat format)` | – | `format` | – | – |
| `void submit(RenderCommandBuffer commands, RenderTarget target)` | – | `commands`<br>`target` | – | – |
| `void dispose()` | Gibt Programm und Puffer frei (Kontext muss aktuell sein). | – | – | – |

## `NativeResourceLeakDetector`

```text
final class NativeResourceLeakDetector
```

Detektor für nicht freigegebene LWJGL-Native-Memory-Allokationen, Direct-`ByteBuffer` sowie OpenGL-/OpenAL-Handles (`#3234`). Kann über `beginScope(String)` / `endScope(Scope)` pro JUnit-Testlauf aktiviert werden, stellt instrumentierte Wrapper für `MemoryUtil` und `GL11`/`AL10` sowie einen `TrackingMemoryAllocator` bereit und protokolliert verbleibende Ressourcen beim Shutdown über `reportOnShutdown(EngineLogger)`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NativeResourceLeakDetector()` | Erzeugt eine isolierte Detektor-Instanz (z. B. für dedizierte Allocator-Tests). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NativeResourceLeakDetector global()` | Liefert die globale Detektor-Instanz für Engine- und JUnit-Integration. | – | globale Instanz | – |
| `void setGlobalTrackingEnabled(boolean enabled)` | Aktiviert oder deaktiviert die globale Erfassung auch außerhalb expliziter Test-Scopes. | `enabled`: `true` für dauerhafte Shutdown-Überwachung | – | – |
| `boolean isTrackingEnabled()` | Prüft, ob aktuell mindestens ein Scope aktiv ist oder globale Erfassung eingeschaltet wurde. | – | `true`, wenn Ressourcen verfolgt werden | – |
| `NativeResourceLeakDetector.Scope beginScope(String name)` | Öffnet einen neuen Überwachungs-Scope und aktiviert die Ressourcenverfolgung. | `name`: Name des Scopes (z. B. Testmethodenname) | geöffneter `Scope` | – |
| `NativeResourceLeakDetector.LeakReport endScope(NativeResourceLeakDetector.Scope scope)` | Beendet einen Scope, entfernt alle ihm zugeordneten Einträge aus dem aktiven Bestand und liefert den Bericht. | `scope`: zu schließender Scope | Bericht über alle noch offenen Ressourcen dieses Scopes | – |
| `ByteBuffer allocByteBuffer(int capacity, String label)` | Alloziert einen verfolgten nativen `ByteBuffer` über `MemoryUtil#memAlloc(int)`. | `capacity`: Größe in Bytes (`>= 0`)<br>`label`: Diagnosebezeichnung | direkt alloziierter `ByteBuffer` | – |
| `ByteBuffer callocByteBuffer(int num, int size, String label)` | Alloziert einen genullten, verfolgten nativen `ByteBuffer` über `MemoryUtil#memCalloc(int, int)`. | `num`: Elementanzahl<br>`size`: Elementgröße in Bytes<br>`label`: Diagnosebezeichnung | direkt alloziierter `ByteBuffer` | – |
| `void free(Buffer buffer)` | Trägt die Freigabe aus und gibt den Puffer über `MemoryUtil#memFree(Buffer)` frei. | `buffer`: freizugebender Direct-Buffer (darf `null` sein) | – | – |
| `void trackDirectBuffer(ByteBuffer buffer, String label)` | Registriert einen bereits alloziierten Direct-`ByteBuffer` zur Überwachung. | `buffer`: Direct-Buffer<br>`label`: Diagnosebezeichnung | – | – |
| `void releaseDirectBuffer(Buffer buffer)` | Markiert einen überwachten Direct-`Buffer` als freigegeben. | `buffer`: freigegebener Buffer | – | – |
| `int glGenTexture(String label)` | Erzeugt eine OpenGL-Textur via `GL11#glGenTextures()` und registriert deren ID. | `label`: Diagnosebezeichnung | erzeugte OpenGL-Textur-ID | – |
| `void glDeleteTexture(int textureId)` | Entfernt die Überwachung und löscht die OpenGL-Textur via `GL11#glDeleteTextures(int)`. | `textureId`: Textur-ID | – | – |
| `void trackGlTexture(int textureId, String label)` | Registriert eine OpenGL-Textur-ID zur Leak-Überwachung. | `textureId`: Textur-ID (`> 0`)<br>`label`: Diagnosebezeichnung | – | – |
| `void releaseGlTexture(int textureId)` | Markiert eine OpenGL-Textur-ID als freigegeben. | `textureId`: Textur-ID | – | – |
| `void trackGlHandle(String subType, int handle, String label)` | Registriert ein allgemeines OpenGL-Handle (z. B. VBO, VAO, FBO, Shader). | `subType`: Typbezeichnung<br>`handle`: GL-Objekt-ID (`> 0`)<br>`label`: Diagnosebezeichnung | – | – |
| `void releaseGlHandle(String subType, int handle)` | Markiert ein allgemeines OpenGL-Handle als freigegeben. | `subType`: Typbezeichnung<br>`handle`: GL-Objekt-ID | – | – |
| `int alGenBuffer(String label)` | Erzeugt einen OpenAL-Buffer via `AL10#alGenBuffers()` und registriert ihn. | `label`: Diagnosebezeichnung | OpenAL-Buffer-ID | – |
| `void alDeleteBuffer(int bufferId)` | Löscht einen OpenAL-Buffer via `AL10#alDeleteBuffers(int)` und gibt die Überwachung frei. | `bufferId`: OpenAL-Buffer-ID | – | – |
| `void trackAlBuffer(int bufferId, String label)` | Registriert ein OpenAL-Buffer-Handle. | `bufferId`: OpenAL-Buffer-ID<br>`label`: Diagnosebezeichnung | – | – |
| `void releaseAlBuffer(int bufferId)` | Markiert ein OpenAL-Buffer-Handle als freigegeben. | `bufferId`: OpenAL-Buffer-ID | – | – |
| `void trackAlSource(int sourceId, String label)` | Registriert ein OpenAL-Source-Handle. | `sourceId`: OpenAL-Source-ID<br>`label`: Diagnosebezeichnung | – | – |
| `void releaseAlSource(int sourceId)` | Markiert ein OpenAL-Source-Handle als freigegeben. | `sourceId`: OpenAL-Source-ID | – | – |
| `static List<NativeResourceLeakDetector.ResourceLeak> collectLwjglDebugAllocatorLeaks()` | Liest optional aktive LWJGL-DebugAllocator-Leaks per `MemoryUtil#memReport`, sofern `Configuration.DEBUG_MEMORY_ALLOCATOR` aktiv ist. | – | gefundene LWJGL-Debug-Leaks (leer, wenn Debug-Allocator deaktiviert) | – |
| `NativeResourceLeakDetector.LeakReport snapshotAllLeaks()` | Erzeugt einen Schnappschuss aller aktuell nicht freigegebenen Ressourcen dieses Detektors. | – | aktueller `LeakReport` | – |
| `NativeResourceLeakDetector.LeakReport reportOnShutdown(EngineLogger logger)` | Protokolliert alle verbliebenen Ressourcen beim Shutdown über `EngineLogger` und liefert den Bericht. | `logger`: Ziel-Logger (darf `null` sein, dann Ausgabe nur über Rückgabewert) | Shutdown-`LeakReport` | – |
| `Thread installShutdownHook(EngineLogger logger)` | Registriert einen JVM-Shutdown-Hook zur automatischen Protokollierung nicht freigegebener nativer Ressourcen. | `logger`: Logger für die Shutdown-Ausgabe | erzeugter Shutdown-Thread (noch registriert) | – |
| `void clearTrackedEntries()` | Leert alle internen Tracking-Einträge (nur für isolierte Test-Bereinigung). | – | – | – |

## `NativeResourceLeakDetector.LeakReport`

```text
static final record NativeResourceLeakDetector.LeakReport
```

Abschlussbericht eines Überwachungs-Scopes oder Shutdown-Checks.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `scopeName` | `String` | Name des geprüften Scopes |
| `leaks` | `List<NativeResourceLeakDetector.ResourceLeak>` | unveränderliche Liste aller nicht freigegebenen Ressourcen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LeakReport(String scopeName, List<NativeResourceLeakDetector.ResourceLeak> leaks)` | Normalisiert die Leak-Liste. | `scopeName`: Scope-Name<br>`leaks`: gefundene Leaks | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean hasLeaks()` | Prüft, ob mindestens ein Leak vorliegt. | – | `true` bei mindestens einer nicht freigegebenen Ressource | – |
| `int totalLeaks()` | Gesamtanzahl nicht freigegebener Ressourcen. | – | Leak-Anzahl | – |
| `long leakedByteBufferCount()` | Anzahl nicht freigegebener `ByteBuffer`/Native-Memory-Blöcke. | – | Anzahl geleakter Buffer | – |
| `long leakedGlTextureCount()` | Anzahl nicht freigegebener OpenGL-Textur-IDs. | – | Anzahl geleakter GL-Texturen | – |
| `long leakedGlHandleCount()` | Anzahl sonstiger nicht freigegebener OpenGL-Handles. | – | Anzahl geleakter GL-Handles | – |
| `long leakedAlHandleCount()` | Anzahl nicht freigegebener OpenAL-Handles. | – | Anzahl geleakter AL-Handles | – |
| `String formatReport()` | Erstellt einen mehrzeiligen Menschen-lesbaren Diagnosebericht. | – | Berichtstext | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String scopeName()` | – | – | – | – |
| `List<NativeResourceLeakDetector.ResourceLeak> leaks()` | – | – | – | – |

## `NativeResourceLeakDetector.ResourceKind`

```text
static final enum NativeResourceLeakDetector.ResourceKind
```

Kategorie einer überwachten nativen Ressource.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DIRECT_BYTE_BUFFER` | Nativer `ByteBuffer` oder über `MemoryUtil` allozierter Speicherblock. |
| `GL_TEXTURE` | OpenGL-2D-Textur-Handle (`glGenTextures`). |
| `GL_HANDLE` | Sonstiges OpenGL-Objekt-Handle (VBO, VAO, FBO, Shader, Query). |
| `AL_HANDLE` | OpenAL-Objekt-Handle (Buffer oder Source). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NativeResourceLeakDetector.ResourceKind[] values()` | – | – | – | – |
| `static NativeResourceLeakDetector.ResourceKind valueOf(String name)` | – | `name` | – | – |

## `NativeResourceLeakDetector.ResourceLeak`

```text
static final record NativeResourceLeakDetector.ResourceLeak
```

Datensatz einer nicht freigegebenen Ressource inklusive Allokations-Stacktrace.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `NativeResourceLeakDetector.ResourceKind` | Ressourcenkategorie |
| `subType` | `String` | Untertyp (z. B. `"ByteBuffer"`, `"GL_TEXTURE_2D"`, `"AL_SOURCE"`) |
| `handle` | `long` | nativer Zeiger bzw. GL-/AL-Objekt-ID |
| `bytes` | `long` | Größe in Bytes (`0` bei reinen GL-/AL-Handles) |
| `label` | `String` | optionale Diagnosebezeichnung |
| `threadName` | `String` | Name des allozierenden Threads |
| `stackTrace` | `List<String>` | gekürzter Allokations-Stacktrace |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ResourceLeak(NativeResourceLeakDetector.ResourceKind kind, String subType, long handle, long bytes, String label, String threadName, List<String> stackTrace)` | – | `kind`<br>`subType`<br>`handle`<br>`bytes`<br>`label`<br>`threadName`<br>`stackTrace` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String formatLine()` | Formatiert das Leak einzeilig inklusive erstem relevanten Stack-Frame. | – | Diagnosezeile | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `NativeResourceLeakDetector.ResourceKind kind()` | – | – | – | – |
| `String subType()` | – | – | – | – |
| `long handle()` | – | – | – | – |
| `long bytes()` | – | – | – | – |
| `String label()` | – | – | – | – |
| `String threadName()` | – | – | – | – |
| `List<String> stackTrace()` | – | – | – | – |

## `NativeResourceLeakDetector.Scope`

```text
final class NativeResourceLeakDetector.Scope implements AutoCloseable
```

Geöffneter Überwachungs-Scope, der beim Schließen `endScope(Scope)` ausführt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Scope-Bezeichnung. | – | Name | – |
| `NativeResourceLeakDetector.LeakReport report()` | Liefert den beim Beenden erzeugten Bericht (oder den aktuellen Stand bei noch offenem Scope). | – | aktueller bzw. finaler `LeakReport` | – |
| `void close()` | – | – | – | – |

## `NativeResourceLeakDetector.TrackingMemoryAllocator`

```text
static final class NativeResourceLeakDetector.TrackingMemoryAllocator implements MemoryUtil.MemoryAllocator
```

Instrumentierter `MemoryUtil.MemoryAllocator`, der jede `malloc`/`calloc`/ `realloc`/`aligned_alloc`-Allokation im zugehörigen `NativeResourceLeakDetector` erfasst.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TrackingMemoryAllocator(NativeResourceLeakDetector detector)` | Erzeugt einen Tracking-Allocator auf Basis des Standard-LWJGL-Allocators. | `detector`: Ziel-Detektor | – |
| `TrackingMemoryAllocator(MemoryUtil.MemoryAllocator delegate, NativeResourceLeakDetector detector)` | Erzeugt einen Tracking-Allocator mit explizitem Ziel-Allocator. | `delegate`: zugrundeliegender Allocator<br>`detector`: Ziel-Detektor | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long getMalloc()` | – | – | – | – |
| `long getCalloc()` | – | – | – | – |
| `long getRealloc()` | – | – | – | – |
| `long getFree()` | – | – | – | – |
| `long getAlignedAlloc()` | – | – | – | – |
| `long getAlignedFree()` | – | – | – | – |
| `long malloc(long size)` | – | `size` | – | – |
| `long calloc(long num, long size)` | – | `num`<br>`size` | – | – |
| `long realloc(long ptr, long size)` | – | `ptr`<br>`size` | – | – |
| `void free(long ptr)` | – | `ptr` | – | – |
| `long aligned_alloc(long alignment, long size)` | – | `alignment`<br>`size` | – | – |
| `void aligned_free(long ptr)` | – | `ptr` | – | – |

## `NativeSlabAllocator`

```text
final class NativeSlabAllocator implements AutoCloseable
```

Größenklassen-basierter Off-Heap-Slab-Allocator für Puffer von `64 B` bis `4 MiB` (`#3439`). Eliminiert `malloc`-Fragmentierung und Heap-Allokationen auf dem Hot-Path durch: • 249 Größenklassen (8-Byte-Schritte bis 128 B, danach 16 Unterteilungen je Zweierpotenz-Oktave bis 4 MiB; mittlerer Klassen-Verschnitt ~2,0 %), • 8-MiB-DirectBuffer-Chunks , intern verwaltet über 4-KiB-Seitenläufe mit O(1)-Coalescing und 60-Bin-Segregated-Free-List (kleine/mittlere Klassen `<= 64 KiB` nutzen Multi-Slot-Slabs, große Klassen `> 64 KiB` direkt 4-KiB-alignierte Seitenläufe), • primitive `long`-Handles ohne Objektallokation pro `alloc(int)`/`free(long)` mit 26-Bit-Generation-Tag zur sofortigen Erkennung veralteter Handles und Double-Frees.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_ALLOCATION_BYTES` | `int` | `64` | Kleinste unterstützte Allokationsklasse (64 Byte). |
| `MAX_ALLOCATION_BYTES` | `int` | `4194304` | Größte unterstützte Allokationsklasse (4 MiB). |
| `SIZE_CLASS_COUNT` | `int` | `249` | Anzahl der Größenklassen von 64 B bis einschließlich 4 MiB. |
| `INVALID_HANDLE` | `long` | `0` | Ungültiges Handle (entspricht `null` / Fehlerfall). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NativeSlabAllocator ofConfined()` | Erzeugt einen thread-gebundenen Slab-Allocator ohne Lock-Overhead. | – | neuer `Mode#CONFINED`-Allocator | – |
| `static NativeSlabAllocator ofShared()` | Erzeugt einen thread-sicheren Slab-Allocator für den Zugriff durch mehrere Threads. | – | neuer `Mode#SHARED`-Allocator | – |
| `static int sizeClassFor(int requestedBytes)` | Bestimmt die Größenklassen-Nummer (`0 .. SIZE_CLASS_COUNT - 1`) in O(1). | `requestedBytes`: angeforderte Größe in `[1, MAX_ALLOCATION_BYTES]` | Klassenindex | `IllegalArgumentException`: wenn `requestedBytes <= 0` oder `> MAX_ALLOCATION_BYTES` |
| `static int classSize(int classIndex)` | Liefert die Blockgröße einer Größenklasse in Bytes. | `classIndex`: Klassenindex in `[0, SIZE_CLASS_COUNT - 1]` | Blockgröße in Bytes | – |
| `long alloc(int requestedBytes)` | Alloziert einen Off-Heap-Puffer für mindestens `requestedBytes` Bytes. | `requestedBytes`: gewünschte Nutzgröße in `[1, MAX_ALLOCATION_BYTES]` | primitives Allokations-Handle | `IllegalArgumentException`: bei ungültiger Größe<br>`IllegalStateException`: wenn der Allocator geschlossen ist oder ein Fremd-Thread auf einen `Mode#CONFINED`-Allocator zugreift |
| `void free(long handle)` | Gibt ein zuvor per `alloc(int)` erhaltenes Handle wieder frei. | `handle`: Allokations-Handle | – | `IllegalArgumentException`: bei ungültigem, veraltetem oder bereits freigegebenem Handle<br>`IllegalStateException`: wenn der Allocator geschlossen ist oder ein Fremd-Thread auf einen `Mode#CONFINED`-Allocator zugreift |
| `ByteBuffer slabBuffer(long handle)` | Liefert den zugrundeliegenden direkten `ByteBuffer` für dieses Handle (zur Null-Allokations-Nutzung zusammen mit `byteOffset(long)`). | `handle`: gültiges Allokations-Handle | zugrundeliegender direkter `ByteBuffer` in nativer Byte-Order | – |
| `int byteOffset(long handle)` | Liefert den Byte-Offset dieser Allokation innerhalb von `slabBuffer(long)`. | `handle`: gültiges Allokations-Handle | Byte-Offset (mindestens 8-Byte-aligniert, ab 1 KiB mindestens 64-Byte-aligniert) | – |
| `int requestedSize(long handle)` | Liefert die ursprünglich angeforderte Nutzgröße in Bytes. | `handle`: gültiges Allokations-Handle | angeforderte Größe | – |
| `int blockCapacity(long handle)` | Liefert die tatsächliche Klassen-Blockgröße dieses Handles in Bytes. | `handle`: gültiges Allokations-Handle | Blockkapazität in Bytes | – |
| `ByteBuffer slice(long handle)` | Erzeugt einen direkten `ByteBuffer`-Slice exakt über die angeforderte Nutzlänge des Handles. | `handle`: gültiges Allokations-Handle | Slice der Länge `requestedSize(long)` | – |
| `long liveRequestedBytes()` | Summe aller aktuell aktiv angeforderten Nutzbytes. | – | aktive Nutzbytes | – |
| `long liveAllocatedBytes()` | Summe der belegten Klassen-Blockgrößen aller aktiven Allokationen. | – | belegte Blockbytes | – |
| `long reservedBytes()` | Aktuell insgesamt vom OS/DirectBuffer-Pool reservierte Off-Heap-Bytes. | – | reservierte Bytes | – |
| `double internalOverheadRatio()` | Relativer interner Klassen-Verschnitt `(liveAllocatedBytes - liveRequestedBytes) / liveRequestedBytes`. | – | interner Overhead-Anteil (&gt;= 0) | – |
| `double totalOverheadRatio()` | Relativer Gesamt-Speicher-Overhead `(reservedBytes - liveRequestedBytes) / liveRequestedBytes`. | – | Gesamt-Overhead-Anteil (&gt;= 0) | – |
| `long peakLiveRequestedBytes()` | Höchststand der gleichzeitig aktiv angeforderten Nutzbytes über die Lebensdauer (bis `close()`). | – | maximal gleichzeitig belegte Nutzbytes | – |
| `double peakOverheadRatio()` | Relativer Speicher-Overhead bezogen auf den Höchststand der angeforderten Nutzbytes `(reservedBytes - peakLiveRequestedBytes) / peakLiveRequestedBytes`. | – | Spitzen-Overhead-Anteil (&gt;= 0) | – |
| `long liveAllocationCount()` | Anzahl aktuell aktiver Allokationen. | – | aktive Allokationen | – |
| `int activeSlabCount()` | Anzahl aktuell aktiver Multi-Slot-Slabs (`<= 64 KiB`). | – | aktive Slabs | – |
| `long totalAllocations()` | Gesamtzahl bisher durchgeführter `alloc(int)`-Aufrufe. | – | Allokationszähler | – |
| `long totalFrees()` | Gesamtzahl bisher durchgeführter `free(long)`-Aufrufe. | – | Freigabezähler | – |
| `long trimEmptySlabs()` | Gibt alle vollständig leeren Chunks im Warm-Cache sofort frei. | – | Anzahl freigegebener Bytes | – |
| `void close()` | Schließt den Allocator und verwirft alle internen Chunk- und Slab-Referenzen. | – | – | – |

## `NativeSlabAllocator.Mode`

```text
static final enum NativeSlabAllocator.Mode
```

Thread-Sicherheitsmodell des Allocators.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CONFINED` | Nur für den erzeugenden Thread (ohne Lock-Overhead). |
| `SHARED` | Thread-sicher über internen `ReentrantLock`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NativeSlabAllocator.Mode[] values()` | – | – | – | – |
| `static NativeSlabAllocator.Mode valueOf(String name)` | – | `name` | – | – |

## `NetRole`

```text
final record NetRole
```

Netzwerk-Rollenmodell (`#5027`): einheitliche Abstraktion für Autorität, Besitz und Ausführungskontext eines Prozesses/Peers, sodass Gameplay-Code ausschließlich über `isServer()`, `hasAuthority(int)`, `isLocallyOwned(int)` und `shouldRun(Execution, int)` entscheidet – unabhängig davon, ob die Sitzung als Dedicated-Server, Listen-Server, Peer-to-Peer oder offline läuft. Regeln: • `Topology#DEDICATED_SERVER` / `Topology#LISTEN_SERVER`: Peer `SERVER_PEER` (0) ist der Server und besitzt die Autorität über alle Objekte; Clients (Peer ≥ 1) haben keine Autorität, steuern aber ihre eigenen Objekte (`isLocallyOwned(int)`). Ein Dedicated-Server hat keinen lokalen Spieler und keine Präsentation, ein Listen-Server beides. • `Topology#PEER_TO_PEER`: Jeder Peer hat die Autorität über seine eigenen Objekte; über unbesessene Objekte (`UNOWNED`) und Welt-Logik entscheidet der Sitzungs-Autoritäts-Peer (deterministisch der kleinste Peer-Index). `isServer()` ist nur auf diesem Peer `true`, damit „einmal pro Sitzung“-Logik genau einmal läuft. • `Topology#STANDALONE`: ein einziger Prozess, der alles darf.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `topology` | `NetRole.Topology` | Topologie der Sitzung |
| `localPeerId` | `int` | Index dieses Peers (`0` = Server bzw. Sitzungs-Autorität) |
| `authorityPeerId` | `int` | Peer mit Server-/Sitzungsautorität |
| `hasLocalPlayer` | `boolean` | ob auf diesem Peer ein Spieler sitzt (Input, Präsentation) |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SERVER_PEER` | `int` | `0` | Peer-Index des Servers bzw. der Sitzungs-Autorität. |
| `UNOWNED` | `int` | `-1` | Besitzer-Kennung für Objekte ohne Besitzer (Welt-Objekte). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NetRole(NetRole.Topology topology, int localPeerId, int authorityPeerId, boolean hasLocalPlayer)` | Validiert die Rolle. | `topology`<br>`localPeerId`<br>`authorityPeerId`<br>`hasLocalPlayer` | `IllegalArgumentException`: bei inkonsistenten Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NetRole standalone()` | Offline-Rolle. | – | Rolle | – |
| `static NetRole dedicatedServer()` | Rolle eines Dedicated-Servers. | – | Rolle | – |
| `static NetRole dedicatedClient(int peerId)` | Rolle eines Clients an einem Dedicated-Server. | `peerId`: Client-Index (≥ 1) | Rolle | – |
| `static NetRole listenServerHost()` | Rolle des Hosts eines Listen-Servers. | – | Rolle | – |
| `static NetRole listenServerClient(int peerId)` | Rolle eines Clients an einem Listen-Server. | `peerId`: Client-Index (≥ 1) | Rolle | – |
| `static NetRole peer(int peerId)` | Rolle eines Peers in einer Peer-to-Peer-Sitzung; Sitzungs-Autorität ist Peer 0. | `peerId`: Peer-Index (≥ 0) | Rolle | – |
| `boolean isServer()` | Ob dieser Peer Server bzw. Sitzungs-Autorität ist (Welt-Logik läuft genau hier). | – | `true` auf Server, Listen-Host, P2P-Autoritäts-Peer und offline | – |
| `boolean isClient()` | Ob dieser Peer ein reiner Client ist. | – | `true`, wenn nicht `isServer()` | – |
| `boolean hasPresentation()` | Ob dieser Peer Grafik/Audio/UI darstellt. | – | `true` außer auf einem Dedicated-Server | – |
| `boolean isServerAuthoritative()` | Ob die Topologie autoritativ über einen Server läuft. | – | `true` bei Dedicated- und Listen-Server | – |
| `boolean hasAuthority(int ownerPeerId)` | Ob dieser Peer die Autorität über ein Objekt mit dem gegebenen Besitzer hat. | `ownerPeerId`: Besitzer-Peer oder `UNOWNED` | `true`, wenn Zustandsänderungen an dem Objekt hier verbindlich sind | – |
| `int authorityFor(int ownerPeerId)` | Peer, der die Autorität über ein Objekt mit dem gegebenen Besitzer hält (Adressat von Eingabe-Absichten). | `ownerPeerId`: Besitzer-Peer oder `UNOWNED` | Peer-Index der Autorität | – |
| `boolean isLocallyOwned(int ownerPeerId)` | Ob ein Objekt diesem Peer gehört (lokale Steuerung, Input-Erzeugung). | `ownerPeerId`: Besitzer-Peer oder `UNOWNED` | `true`, wenn der Besitzer dieser Peer ist | – |
| `boolean shouldRun(NetRole.Execution execution, int ownerPeerId)` | Entscheidet, ob ein Codeblock mit dem gegebenen Ausführungskontext für ein Objekt hier laufen soll. | `execution`: Ausführungskontext<br>`ownerPeerId`: Besitzer des betroffenen Objekts oder `UNOWNED` | `true`, wenn der Block auf diesem Peer ausgeführt wird | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `NetRole.Topology topology()` | – | – | – | – |
| `int localPeerId()` | – | – | – | – |
| `int authorityPeerId()` | – | – | – | – |
| `boolean hasLocalPlayer()` | – | – | – | – |

## `NetRole.Execution`

```text
static final enum NetRole.Execution
```

Ausführungskontext eines Codeblocks.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `EVERYWHERE` | Läuft überall. |
| `SERVER_ONLY` | Nur auf dem Server bzw. der Sitzungs-Autorität (genau einmal pro Sitzung). |
| `AUTHORITY` | Nur dort, wo die Autorität über das Objekt liegt. |
| `OWNER` | Nur beim Besitzer des Objekts (lokale Steuerung, Input). |
| `PRESENTATION` | Nur auf Peers mit Präsentation (Grafik, Audio, UI); nie auf einem Dedicated-Server. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NetRole.Execution[] values()` | – | – | – | – |
| `static NetRole.Execution valueOf(String name)` | – | `name` | – | – |

## `NetRole.Topology`

```text
static final enum NetRole.Topology
```

Topologie einer Netzwerksitzung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STANDALONE` | Offline, ein Prozess. |
| `DEDICATED_SERVER` | Server ohne lokalen Spieler, Clients verbinden sich. |
| `LISTEN_SERVER` | Server mit lokalem Spieler (Host), weitere Clients verbinden sich. |
| `PEER_TO_PEER` | Gleichberechtigte Peers, Autorität je Besitz. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NetRole.Topology[] values()` | – | – | – | – |
| `static NetRole.Topology valueOf(String name)` | – | `name` | – | – |

## `NetScriptBindings`

```text
final class NetScriptBindings
```

Multiplayer-Skriptbefehle für `.vjava` (`#5049`). Ein Netz-Skript läuft vollständig ohne Java-Code: Es deklariert typisierte Parameter, server-autoritative `@replicated`-Variablen und RPCs, startet per `host`/`join` eine TCP-Sitzung und wartet mit `await` auf Lobby- oder Zustandsbedingungen. Die Syntax folgt vJava (Einrückungsblöcke mit `:`, `$`-Zuweisungen, `//`-Kommentare): param string role param int port &#64;replicated int ja = 0 rpc abstimmen(bool stimme): if stimme: $ ja = ja + 1 if role == "host": host port else: join "127.0.0.1", port await lobby.players == 2 rpc abstimmen(true) log "Ja-Stimmen: " + ja Befehle: `param <typ> <name>`, `@replicated <typ> <name> = <ausdruck>`, `default <name> = <ausdruck>` (lokal), `$ <name> = <ausdruck>`, `if/elif/else`, `rpc <name>(<typ> <p>, …):` (Definition), `rpc <name>(<args>)` (Aufruf), `host <port>`, `join <adresse>, <port>`, `await <bedingung>`, `log <ausdruck>`. Typen: `int`, `bool`, `string`. Lobby-Abfragen: `lobby.players`, `lobby.playerId`, `lobby.isHost`, `lobby.connected`; in RPC-Rümpfen zusätzlich `rpc.sender`. Typprüfung: `compile(String, String)` prüft statisch Zuweisungs-, Bedingungs- und RPC-Argumenttypen, unbekannte Namen und schreibgeschützte Ziele und meldet Fehler mit Zeilennummer als `NetScriptException`. Der Host prüft eingehende RPC-Argumente zur Laufzeit erneut gegen die Signatur. Semantik: RPCs laufen immer auf dem Host (Server-Autorität). Nur der Host schreibt `@replicated`-Variablen; jede Änderung wird an alle Clients gesendet. Wire-Format: UTF-8-Zeilen (`WELCOME`, `LOBBY`, `SET`, `RPC`, `ERR`) über TCP.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `HOSTED_PREFIX` | `String` | `"HOSTED port="` | Log-Präfix, mit dem der Host seinen gebundenen Port meldet (`HOSTED port=1234`). |
| `DEFAULT_TIMEOUT` | `Duration` | – | Standard-Zeitlimit für `await`, `join` und das Warten des Hosts auf Client-Abmeldungen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NetScriptBindings.Script compile(String name, String source)` | Kompiliert und typprüft ein Netz-Skript. | `name`: Skriptname für Meldungen<br>`source`: Quelltext | ausführbares Skript | `NetScriptException`: bei Syntax- oder Typfehlern |
| `static void main(String[] args)` | Startet ein Netz-Skript als eigenständigen Prozess: `<skript.vjava> [key=value …] [--timeout=sek]`. Ausgaben gehen zeilenweise auf `System.out`. | `args`: Kommandozeile | – | `IOException`: wenn die Skriptdatei nicht lesbar ist |

## `NetScriptBindings.NetScriptException`

```text
static final class NetScriptBindings.NetScriptException extends RuntimeException
```

Typ- oder Laufzeitfehler eines Netz-Skripts mit Zeilennummer.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NetScriptException(int line, String message)` | Erzeugt einen Fehler. | `line`: 1-basierte Zeile (`0` = unbekannt)<br>`message`: Beschreibung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int line()` | Liefert die Zeilennummer. | – | 1-basierte Zeile | – |

## `NetScriptBindings.Options`

```text
static final record NetScriptBindings.Options
```

Laufzeitoptionen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `timeout` | `Duration` | Zeitlimit je `await`/`join` und für das Abmelden der Clients am Host-Ende |
| `log` | `Consumer<String>` | Senke für `log`-Ausgaben und Sitzungsmeldungen |
| `onHosted` | `IntConsumer` | Rückruf mit dem tatsächlich gebundenen Host-Port |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Options(Duration timeout, Consumer<String> log, IntConsumer onHosted)` | Normalisiert `null`-Werte. | `timeout`<br>`log`<br>`onHosted` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NetScriptBindings.Options defaults()` | Standardoptionen ohne Log-Senke. | – | Optionen | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Duration timeout()` | – | – | – | – |
| `Consumer<String> log()` | – | – | – | – |
| `IntConsumer onHosted()` | – | – | – | – |

## `NetScriptBindings.RunResult`

```text
static final record NetScriptBindings.RunResult
```

Ergebnis eines Skriptlaufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `replicated` | `Map<String, Object>` | Endstand aller `@replicated`-Variablen |
| `playerId` | `int` | eigene Spieler-ID (`0` = Host) |
| `host` | `boolean` | ob diese Instanz Host war |
| `log` | `List<String>` | alle `log`-Ausgaben in Reihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RunResult(Map<String, Object> replicated, int playerId, boolean host, List<String> log)` | Kopiert die Sammlungen unveränderlich. | `replicated`<br>`playerId`<br>`host`<br>`log` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, Object> replicated()` | – | – | – | – |
| `int playerId()` | – | – | – | – |
| `boolean host()` | – | – | – | – |
| `List<String> log()` | – | – | – | – |

## `NetScriptBindings.Script`

```text
static final class NetScriptBindings.Script
```

Kompiliertes, typgeprüftes Netz-Skript; jeder `run`-Aufruf ist eine eigene Netzwerk-Instanz.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Liefert den Skriptnamen. | – | Name | – |
| `Map<String, NetScriptBindings.ValueType> parameterTypes()` | Liefert die deklarierten Parametertypen. | – | Parametername → Typ | – |
| `Map<String, List<NetScriptBindings.ValueType>> rpcSignatures()` | Liefert die RPC-Signaturen. | – | RPC-Name → Parametertypen | – |
| `NetScriptBindings.RunResult run(Map<String, String> paramValues, NetScriptBindings.Options options)` | Führt das Skript blockierend aus. | `paramValues`: Parameterwerte als Text (werden gegen die deklarierten Typen geprüft)<br>`options`: Laufzeitoptionen | Endstand | `NetScriptException`: bei Laufzeitfehlern, Zeitüberschreitung oder Typfehlern in Parametern |

## `NetScriptBindings.ValueType`

```text
static final enum NetScriptBindings.ValueType
```

Skript-Werttypen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INT` | Ganzzahl (`long`). |
| `BOOL` | Wahrheitswert. |
| `STRING` | Zeichenkette. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NetScriptBindings.ValueType[] values()` | – | – | – | – |
| `static NetScriptBindings.ValueType valueOf(String name)` | – | `name` | – | – |

## `OctagonGuide`

```text
final class OctagonGuide
```

Meldet, wann der Stick eine der 45°-Achsen überquert, damit ein 5-ms-Tick vibriert (`#2534`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TICK_MILLIS` | `int` | `5` | Dauer des Ticks in Millisekunden. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OctagonGuide()` | Erzeugt die eingeschaltete Führung. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setEnabled(boolean value)` | Schaltet die Führung. | `value`: eingeschaltet | – | – |
| `boolean update(float x, float y)` | Wertet die Stellung aus. | `x`: Stick X<br>`y`: Stick Y | ob gerade eine Achse überquert wurde | – |

## `OffHeapBlockPool`

```text
final class OffHeapBlockPool implements AutoCloseable
```

Thread-sicherer Pool gleich großer, alignierter Off-Heap-Speicherblöcke (`#3426`, genutzt von den ECS-Archetype-Chunks aus `#3423`). Blöcke werden in Slabs (ein großer Direct-Buffer) reserviert und als alignierte Slices herausgegeben. Freigegebene Blöcke wandern zurück in eine Freiliste und werden wiederverwendet, sodass der reservierte Off-Heap-Speicher (RSS) nach der Aufwärmphase konstant bleibt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OffHeapBlockPool(int blockSize, int alignment, int blocksPerSlab)` | Erzeugt einen Pool. | `blockSize`: Blockgröße in Bytes (Vielfaches von `alignment`)<br>`alignment`: Alignment jedes Blocks (Zweierpotenz)<br>`blocksPerSlab`: Anzahl Blöcke pro Slab-Reservierung (mindestens 1) | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ByteBuffer acquire()` | Entnimmt einen Block (reserviert bei Bedarf einen neuen Slab). Der Block ist genullt, hat Position 0, Limit = Kapazität = Blockgröße und native Byte-Order. | – | alignierter Off-Heap-Block | `IllegalStateException`: wenn der Pool geschlossen ist |
| `void release(ByteBuffer block)` | Gibt einen Block an den Pool zurück. | `block`: zuvor per `acquire()` erhaltener Block | – | `IllegalArgumentException`: wenn der Block nicht passt oder bereits freigegeben wurde |
| `int blockSize()` | Liefert die Blockgröße. | – | Blockgröße in Bytes | – |
| `int alignment()` | Liefert das Block-Alignment. | – | Alignment in Bytes | – |
| `long reservedBytes()` | Liefert den insgesamt reservierten Off-Heap-Speicher. | – | reservierte Bytes (inkl. Alignment-Verschnitt) | – |
| `int totalBlocks()` | Liefert die Anzahl aller jemals reservierten Blöcke. | – | Gesamtanzahl Blöcke | – |
| `int freeBlockCount()` | Liefert die Anzahl der aktuell freien Blöcke. | – | freie Blöcke | – |
| `void close()` | Schließt den Pool und verwirft die Freiliste; der native Speicher wird mit den Buffern freigegeben. | – | – | – |

## `OneStickComboNav`

```text
final class OneStickComboNav
```

Bedienung mit einem Stick (`#2572`): Wer vor einer Figur stehen bleibt, bekommt die Taste `A` als Interaktion angeboten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OneStickComboNav()` | Erzeugt den Zustand in Bewegung. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String update(float stickMagnitude, boolean facingNpc, double dtSeconds)` | Wertet einen Tick aus. | `stickMagnitude`: Auslenkung<br>`facingNpc`: eine Figur steht davor<br>`dtSeconds`: Tick-Dauer | Tastenbeschriftung des Prompts oder leer | – |

## `OscAxisInput`

```text
final class OscAxisInput
```

Virtuelle Achsen aus OSC-Paketen mit einem Float (`#2523`). Das Empfangen übernimmt der Aufrufer.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OscAxisInput()` | Erzeugt die Eingabe ohne Achsen. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void bind(String address, String axis)` | Legt eine Achse an. | `address`: OSC-Adresse, etwa `/spotlight`<br>`axis`: Achsenname | – | – |
| `boolean accept(byte[] packet)` | Wertet ein Paket aus; ungültige oder unbekannte Pakete werden verworfen. | `packet`: Datagramm | ob eine Achse gesetzt wurde | – |
| `float value(String axis)` | Liefert den letzten Wert. | `axis`: Achsenname | Wert oder `0` | – |

## `OuterRingAction`

```text
final class OuterRingAction
```

Löst eine Aktion aus, wenn der Stick den äußeren (oder invertiert: inneren) Ring erreicht, mit Hysterese (`#2465`). Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_PRESS` | `float` | `0.88` | Standardschwelle zum Auslösen. |
| `DEFAULT_RELEASE` | `float` | `0.85` | Standardschwelle zum Loslassen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OuterRingAction()` | Äußerer Ring mit den Standardschwellen. | – | – |
| `OuterRingAction(float press, float release, boolean inner)` | Erstellt einen Ring. | `press`: Auslöseschwelle des Betrags<br>`release`: Loslass-Schwelle; beim äußeren Ring unter, beim inneren über `press`<br>`inner`: `true` für einen inneren Ring (aktiv bei kleinem, von null verschiedenem Ausschlag) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean update(float x, float y)` | Verarbeitet eine Stick-Stellung. | `x`: horizontale Achse<br>`y`: vertikale Achse | `true`, solange die Aktion gehalten wird | – |
| `boolean isActive()` | Liefert den Zustand der letzten `update`-Auswertung. | – | `true`, wenn die Aktion gehalten wird | – |

## `PackageSignatureVerifier`

```text
final class PackageSignatureVerifier
```

Prüfung abgetrennter Ed25519-Signaturen für `.vpak`-Archive und Plugin-Module (`#3225`). Neben jeder signierten Datei liegt eine Signaturdatei `<datei>.sig`. Sie enthält ein Herausgeber-Zertifikat (öffentlicher Ed25519-Schlüssel, Ablaufdatum, signiert von einem Wurzelschlüssel des `TrustStore`) und eine Ed25519-Signatur des Herausgebers über ein Signatur-Manifest: SHA-256 des Kopfbereichs (die ersten `headerLength` Bytes), SHA-256 der gesamten Datei und die Dateilänge. Die Prüfung erfolgt vor dem Mounten bzw. Laden in dieser Reihenfolge: Zertifikat gegen den Trust-Store, Manifest-Signatur, dann der Kopfbereich — eine Abweichung dort führt sofort, ohne den Rest der Datei zu lesen oder irgendetwas zu extrahieren, zu einer `SecurityException` — und zuletzt der Hash über die gesamte Datei. Kryptographie ausschließlich über `java.security` (Ed25519 seit JDK 15).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SIGNATURE_SUFFIX` | `String` | `".sig"` | Dateiendung der abgetrennten Signatur. |
| `DEFAULT_HEADER_LENGTH` | `int` | `4096` | Standardlänge des gesondert gehashten Kopfbereichs in Bytes. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PackageSignatureVerifier(PackageSignatureVerifier.TrustStore trustStore, Clock clock)` | Erzeugt einen Verifier. | `trustStore`: vertrauenswürdige Wurzelschlüssel<br>`clock`: Uhr für die Ablaufprüfung der Zertifikate | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String keyId(PublicKey key)` | Schlüssel-ID: die ersten 16 Hex-Zeichen von SHA-256 des X.509-kodierten Schlüssels. | `key`: öffentlicher Schlüssel | Schlüssel-ID | – |
| `static Path signFile(Path file, int headerLength, PackageSignatureVerifier.PublisherCertificate certificate, PrivateKey publisherKey)` | Signiert eine Datei und schreibt `<datei>.sig`. | `file`: zu signierende Datei<br>`headerLength`: Länge des gesondert gehashten Kopfbereichs<br>`certificate`: Herausgeber-Zertifikat<br>`publisherKey`: privater Herausgeber-Schlüssel | Pfad der Signaturdatei | `IOException`: bei Dateifehlern<br>`GeneralSecurityException`: bei Kryptofehlern |
| `static byte[] sign(InputStream data, int headerLength, PackageSignatureVerifier.PublisherCertificate certificate, PrivateKey publisherKey)` | Erzeugt eine abgetrennte Signatur für einen Datenstrom. | `data`: Daten<br>`headerLength`: Länge des Kopfbereichs (`> 0`)<br>`certificate`: Herausgeber-Zertifikat<br>`publisherKey`: privater Herausgeber-Schlüssel | Signaturdatei-Inhalt | `IOException`: bei Lesefehlern<br>`GeneralSecurityException`: bei Kryptofehlern |
| `static Path signatureFileFor(Path file)` | Pfad der abgetrennten Signatur einer Datei. | `file`: Datei | `<datei>.sig` | – |
| `PackageSignatureVerifier.VerifiedPackage verifyFile(Path file)` | Prüft eine Datei gegen ihre abgetrennte Signatur `<datei>.sig`. | `file`: Datei | Prüfergebnis | `SecurityException`: wenn Signatur fehlt, ungültig ist oder die Datei manipuliert wurde |
| `PackageSignatureVerifier.VerifiedPackage verify(InputStream data, byte[] detachedSignature)` | Prüft einen Datenstrom gegen eine abgetrennte Signatur. Bei manipuliertem Kopfbereich wird nach dem Lesen der ersten `headerLength` Bytes abgebrochen. | `data`: Daten<br>`detachedSignature`: Inhalt der Signaturdatei | Prüfergebnis | `IOException`: bei Lesefehlern<br>`SecurityException`: bei ungültiger Signatur, unbekanntem Aussteller, abgelaufenem Zertifikat oder abweichenden Bytes |

## `PackageSignatureVerifier.PublisherCertificate`

```text
static final record PackageSignatureVerifier.PublisherCertificate
```

Herausgeber-Zertifikat: bindet einen Ed25519-Schlüssel an einen Namen, signiert von einem Wurzelschlüssel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `subject` | `String` | Herausgebername |
| `publicKey` | `byte[]` | X.509-kodierter öffentlicher Ed25519-Schlüssel des Herausgebers |
| `notAfter` | `long` | Ablaufzeitpunkt (Epoch-Sekunden) |
| `issuerKeyId` | `String` | Schlüssel-ID des ausstellenden Wurzelschlüssels |
| `signature` | `byte[]` | Ed25519-Signatur des Ausstellers über die übrigen Felder |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PublisherCertificate(String subject, byte[] publicKey, long notAfter, String issuerKeyId, byte[] signature)` | Kopiert die Byte-Felder. | `subject`: Herausgebername<br>`publicKey`: öffentlicher Schlüssel<br>`notAfter`: Ablaufzeitpunkt<br>`issuerKeyId`: Aussteller-ID<br>`signature`: Signatur | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PackageSignatureVerifier.PublisherCertificate issue(String subject, PublicKey publisherKey, Instant notAfter, PublicKey rootPublic, PrivateKey rootPrivate)` | Stellt ein Zertifikat mit einem Wurzelschlüssel aus. | `subject`: Herausgebername<br>`publisherKey`: öffentlicher Schlüssel des Herausgebers<br>`notAfter`: Ablaufzeitpunkt<br>`rootPublic`: öffentlicher Wurzelschlüssel<br>`rootPrivate`: privater Wurzelschlüssel | Zertifikat | `GeneralSecurityException`: bei Kryptofehlern |
| `byte[] publicKey()` | Öffentlicher Schlüssel als Kopie. | – | X.509-kodierter Schlüssel | – |
| `byte[] signature()` | Signatur als Kopie. | – | Signatur | – |
| `boolean equals(Object other)` | – | `other` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |
| `String subject()` | – | – | – | – |
| `long notAfter()` | – | – | – | – |
| `String issuerKeyId()` | – | – | – | – |

## `PackageSignatureVerifier.TrustStore`

```text
static final class PackageSignatureVerifier.TrustStore
```

Vertrauenswürdige Ed25519-Wurzelschlüssel nach Schlüssel-ID.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TrustStore()` | Erzeugt einen leeren Trust-Store. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PackageSignatureVerifier.TrustStore addRoot(PublicKey rootKey)` | Nimmt einen Wurzelschlüssel auf. | `rootKey`: öffentlicher Ed25519-Schlüssel | dieser Trust-Store | – |
| `PublicKey root(String keyId)` | Sucht einen Wurzelschlüssel. | `keyId`: Schlüssel-ID (`keyId(PublicKey)`) | Schlüssel oder `null` | – |

## `PackageSignatureVerifier.VerifiedPackage`

```text
static final record PackageSignatureVerifier.VerifiedPackage
```

Ergebnis einer erfolgreichen Prüfung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `publisher` | `String` | Herausgebername aus dem Zertifikat |
| `fileSha256` | `String` | SHA-256 der Datei (hex) |
| `bytesRead` | `long` | gelesene Bytes |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VerifiedPackage(String publisher, String fileSha256, long bytesRead)` | – | `publisher`<br>`fileSha256`<br>`bytesRead` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String publisher()` | – | – | – | – |
| `String fileSha256()` | – | – | – | – |
| `long bytesRead()` | – | – | – | – |

## `PasteSanitizer`

```text
final class PasteSanitizer
```

Bereinigt eingefügten Text (`#2571`): Richtungs- und Steuerzeichen entfallen, Zeilenenden werden `\n`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String clean(String text)` | Bereinigt den Text. | `text`: Inhalt der Zwischenablage | sicherer Text | – |

## `PathCanon`

```text
final class PathCanon
```

Kanonische Pfadnormalisierung (`#5433`). `canonical(String)` vereinheitlicht Trennzeichen (`\` → `/`), entfernt doppelte Trenner, `.`-Segmente und führende `/`, löst `..` auf (ohne die Wurzel zu verlassen) und normalisiert nach Unicode-NFC (macOS liefert Dateinamen als NFD). `findCaseCollisions(Collection)` meldet Pfade, die sich nur in Groß-/Kleinschreibung oder Unicode-Form unterscheiden – auf case-insensitiven Dateisystemen (macOS/Windows) überschreiben sie sich gegenseitig unbemerkt, auf Linux und in `.vpak`-Archiven sind es zwei verschiedene Dateien. Das Studio meldet solche Funde als Lint-Warnung `{@value #CASE_COLLISION}`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CASE_COLLISION` | `String` | `"CASE_COLLISION"` | Stabiler Diagnose-Code für Groß-/Kleinschreibungskollisionen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String canonical(String path)` | Kanonisiert einen relativen Pfad. | `path`: Rohpfad | kanonischer Pfad (`/`-getrennt, NFC, ohne `.`/`..`, ohne führenden `/`) | `IllegalArgumentException`: wenn `..` die Wurzel verlassen würde |
| `static String caseKey(String path)` | Liefert den Vergleichsschlüssel für case-insensitive Dateisysteme (kanonisch, NFC, Unicode-Kleinschreibung). | `path`: Rohpfad | Schlüssel | – |
| `static List<PathCanon.CaseCollision> findCaseCollisions(Collection<String> paths)` | Sucht Kollisionen in einer Pfadmenge. | `paths`: Pfade (beliebige Trenner/Unicode-Form) | Kollisionsgruppen, sortiert nach Schlüssel | – |
| `static List<PathCanon.CaseCollision> scan(VfsSource source)` | Sucht Kollisionen in allen Dateien einer `VfsSource` (z. B. `.vpak`-Archiv). | `source`: Quelle | Kollisionsgruppen | `IOException`: bei Lesefehlern |
| `static List<PathCanon.CaseCollision> scan(Path root)` | Sucht Kollisionen in allen regulären Dateien unterhalb eines Verzeichnisses. | `root`: Wurzel | Kollisionsgruppen (Pfade relativ zur Wurzel) | `IOException`: bei Lesefehlern |

## `PathCanon.CaseCollision`

```text
static final record PathCanon.CaseCollision
```

Eine Gruppe kollidierender Pfade.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `directory` | `String` | kanonischer Elternordner (`""` = Wurzel) |
| `paths` | `List<String>` | die kollidierenden Pfade (Struktur vereinheitlicht, Unicode-Form erhalten, sortiert) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CaseCollision(String directory, List<String> paths)` | Kopiert die Pfadliste unveränderlich. | `directory`<br>`paths` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String message()` | Menschenlesbare Meldung. | – | Meldung | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String directory()` | – | – | – | – |
| `List<String> paths()` | – | – | – | – |

## `PieceTable`

```text
final class PieceTable
```

Unveränderlicher Piece-Table-Textpuffer (`#1224`) für den Studio-Editor. Der Text wird als Folge von Stücken (`piece`) über zwei Puffer beschrieben: den unveränderlichen Originalpuffer und einen nur angehängten Add-Puffer. Die Stücke liegen in einem persistenten Treap mit Teilbaum-Aggregaten (Länge, Zeilenumbrüche); jede Änderung (`insert`, `delete`) liefert eine neue Instanz in erwartet `O(log n)` und teilt alle unveränderten Knoten mit der Vorgängerversion. Damit sind alte Versionen (Undo-Schnappschüsse) kostenlos und bytegenau erhalten. Der Zeilenstart-Index entsteht aus den Aggregaten und den sortierten `'\n'`-Positionen je Puffer: `lineStart(int)` und `lineOfOffset(int)` laufen in `O(log n)`. Die Puffer werden zwischen allen Versionen einer Dokumentfamilie geteilt; Instanzen sind daher nicht thread-sicher.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PieceTable of(String text)` | Erzeugt einen Puffer mit `text` als Originalinhalt. | `text`: Anfangstext | neuer Puffer | – |
| `int length()` | Liefert die Textlänge in `char`s. | – | Länge | – |
| `int lineCount()` | Liefert die Zeilenanzahl (`'\n'`-Anzahl + 1). | – | Zeilenanzahl | – |
| `int pieceCount()` | Liefert die Anzahl der Stücke (Diagnose). | – | Stückzahl | – |
| `PieceTable insert(int offset, String text)` | Fügt `text` an `offset` ein. | `offset`: Einfügeposition `0..length()`<br>`text`: einzufügender Text | neue Version | `IndexOutOfBoundsException`: bei ungültigem Offset |
| `PieceTable delete(int offset, int length)` | Löscht `length` Zeichen ab `offset`. | `offset`: Startposition<br>`length`: Anzahl Zeichen | neue Version | `IndexOutOfBoundsException`: bei ungültigem Bereich |
| `char charAt(int offset)` | Liefert das Zeichen an `offset`. | `offset`: Position | Zeichen | – |
| `String substring(int start, int end)` | Liefert den Text im Bereich `[start, end)`. | `start`: Startposition<br>`end`: exklusives Ende | Teiltext | – |
| `String text()` | Liefert den gesamten Text. | – | Text | – |
| `int lineStart(int line)` | Liefert den Offset des Zeilenanfangs (0-basierte Zeile). | `line`: Zeile `0..lineCount()-1` | Offset des ersten Zeichens der Zeile | – |
| `int lineOfOffset(int offset)` | Liefert die 0-basierte Zeile, in der `offset` liegt. | `offset`: Position `0..length()` | Zeile | – |
| `String line(int line)` | Liefert den Inhalt einer Zeile ohne Zeilenumbruch. | `line`: 0-basierte Zeile | Zeileninhalt | – |

## `PieceTableEditor`

```text
final class PieceTableEditor
```

Editor-Dokument auf Basis von `PieceTable` mit gruppierten Edit-Transaktionen und Undo-Reduktion (`#1224`). Jede Transaktion merkt sich nur die unveränderlichen Versionen vor und nach der Änderung (strukturell geteilt), Undo/Redo sind daher `O(1)` und bytegenau. Explizite Transaktionen (`beginTransaction(String)`/`commitTransaction()`) bündeln beliebig viele Änderungen zu einem Undo-Schritt. Einzeländerungen außerhalb einer Transaktion werden reduziert: zusammenhängendes Tippen bzw. zusammenhängendes Rückwärtslöschen (Backspace) verschmilzt mit dem vorherigen Undo-Schritt, bis ein Zeilenumbruch eingefügt wird, die Richtung wechselt oder `MAX_COALESCED_EDITS` erreicht ist.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_COALESCED_EDITS` | `int` | `256` | Maximale Zahl von Einzeländerungen, die zu einem Undo-Schritt verschmolzen werden. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PieceTableEditor(PieceTable initial)` | Erzeugt einen Editor mit unbegrenzter Undo-Tiefe. | `initial`: Anfangsversion | – |
| `PieceTableEditor(PieceTable initial, int maxUndo)` | Erzeugt einen Editor. | `initial`: Anfangsversion<br>`maxUndo`: maximale Zahl aufbewahrter Undo-Schritte (`>= 1`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PieceTable current()` | Liefert die aktuelle Version. | – | Version | – |
| `void insert(int offset, String text)` | Fügt Text ein. | `offset`: Position<br>`text`: Text | – | – |
| `void delete(int offset, int length)` | Löscht Text. | `offset`: Startposition<br>`length`: Anzahl Zeichen | – | – |
| `void replace(int offset, int length, String text)` | Ersetzt einen Bereich als ein Undo-Schritt. | `offset`: Startposition<br>`length`: zu ersetzende Länge<br>`text`: neuer Text | – | – |
| `void beginTransaction(String label)` | Öffnet eine explizite Transaktion; alle folgenden Änderungen bilden einen Undo-Schritt. | `label`: Beschriftung | – | `IllegalStateException`: falls bereits eine Transaktion offen ist |
| `void commitTransaction()` | Schließt die offene Transaktion ab (leere Transaktionen werden verworfen). | – | – | `IllegalStateException`: ohne offene Transaktion |
| `void rollbackTransaction()` | Verwirft die offene Transaktion und stellt die Version vor ihrem Beginn wieder her. | – | – | `IllegalStateException`: ohne offene Transaktion |
| `void seal()` | Beendet die laufende Undo-Reduktion; die nächste Änderung beginnt einen neuen Undo-Schritt. | – | – | – |
| `boolean undo()` | Macht den letzten Undo-Schritt rückgängig. | – | `true`, falls etwas rückgängig gemacht wurde | – |
| `boolean redo()` | Wiederholt den zuletzt rückgängig gemachten Schritt. | – | `true`, falls etwas wiederholt wurde | – |
| `int undoDepth()` | Liefert die Zahl verfügbarer Undo-Schritte. | – | Undo-Tiefe | – |
| `int redoDepth()` | Liefert die Zahl verfügbarer Redo-Schritte. | – | Redo-Tiefe | – |

## `PieceTableEditor.Transaction`

```text
static final record PieceTableEditor.Transaction
```

Ein abgeschlossener Undo-Schritt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `label` | `String` | Beschriftung |
| `before` | `PieceTable` | Version vor der Transaktion |
| `after` | `PieceTable` | Version nach der Transaktion |
| `edits` | `int` | Anzahl enthaltener Einzeländerungen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Transaction(String label, PieceTable before, PieceTable after, int edits)` | – | `label`<br>`before`<br>`after`<br>`edits` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String label()` | – | – | – | – |
| `PieceTable before()` | – | – | – | – |
| `PieceTable after()` | – | – | – | – |
| `int edits()` | – | – | – | – |

## `PipelineStateCache`

```text
final class PipelineStateCache
```

Persistenter Pipeline-Zustands-Cache je Gerät (`#5516`, API-neutraler Anteil): merkt sich die verwendeten Pipeline-Beschreibungen, damit ein späterer Start sie beim Laden vorwärmt statt beim ersten Effektaufruf. Die Datei liegt je Geräteschlüssel (SHA-256 der Gerätekennung) im Cache-Verzeichnis; beschädigte oder fremde Dateien werden verworfen. Den binären `VkPipelineCache` speichert `de.swfdtf.graphics.PipelineCacheStore`. Nicht thread-sicher.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PipelineStateCache open(Path directory, String deviceId)` | Öffnet den Cache eines Geräts. | `directory`: Cache-Verzeichnis<br>`deviceId`: Gerätekennung samt Treiberversion | Cache, leer bei fehlender oder beschädigter Datei | – |
| `void record(PipelineStateCache.Description description)` | Merkt eine Beschreibung (gleiche ID ersetzt). | `description`: Beschreibung | – | – |
| `List<PipelineStateCache.Description> descriptions()` | Alle Beschreibungen in Aufzeichnungsreihenfolge. | – | unveränderliche Liste | – |
| `int prewarm(Consumer<PipelineStateCache.Description> factory)` | Übergibt jede Beschreibung dem Erzeuger; aufzurufen während des Ladens. | `factory`: erzeugt und wärmt die Pipeline; wirft er, wird der Eintrag verworfen | Anzahl erfolgreich vorgewärmter Pipelines | – |
| `void save()` | Schreibt den Cache atomar. | – | – | `UncheckedIOException`: bei Schreibfehlern |
