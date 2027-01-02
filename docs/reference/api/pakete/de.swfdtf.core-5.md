# `de.swfdtf.core`: PipelineStateCache.Description bis ResourceProvider

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `PipelineStateCache.Description`

```text
static final record PipelineStateCache.Description
```

Beschreibung einer Pipeline.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutiger Name |
| `stages` | `Map<String, String>` | Shader-Quellen oder Zustände je Stufen-Name (z. B. `vertex`, `fragment`, `blend`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Description(String id, Map<String, String> stages)` | Kopiert die Stufen unveränderlich. | `id`: Name<br>`stages`: Stufen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `Map<String, String> stages()` | – | – | – | – |

## `PlatformBlockFilter`

```text
final class PlatformBlockFilter
```

Plattformbedingte vJava-Blöcke `@platform(web, mobile) { … }` (`#5461`). Der Filter läuft als Quelltext-Vorverarbeitung vor Lexer und Java-Block-Compiler: Passt das Ziel zu einem der genannten Tags, wird der Block durch seinen Inhalt ersetzt (Klammern entfallen); sonst wird der gesamte Block entfernt. Entfernte Zeilen werden als Leerzeilen erhalten, damit Zeilennummern in Diagnosen stabil bleiben. Zeichenketten, Textblöcke und Kommentare werden beim Klammerabgleich übersprungen; verschachtelte `@platform`-Blöcke werden rekursiv aufgelöst. Tags je Ziel-ID (`<os>-<arch>`): `macos`/`linux`/`windows` → `desktop` plus das Betriebssystem; `web` → `web`; `android` → `mobile`, `android`; `ios` → `mobile`, `ios`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Set<String> tagsFor(String targetId)` | Ermittelt die Plattform-Tags einer Ziel-ID. | `targetId`: Ziel-ID, z. B. `web-wasm32` oder `android-arm64` | unveränderliche Menge kleingeschriebener Tags | `IllegalArgumentException`: bei leerer Ziel-ID |
| `static String filter(String source, String targetId)` | Wertet alle `@platform`-Blöcke für ein Ziel aus. | `source`: vJava-Quelltext (auch Java-Blockinhalt)<br>`targetId`: Ziel-ID, z. B. `web-wasm32` | Quelltext ohne `@platform`-Blöcke fremder Ziele | `IllegalArgumentException`: bei fehlender Tag-Liste, fehlendem Block oder unausgeglichenen Klammern |
| `static String filter(String source, Set<String> tags)` | Wertet alle `@platform`-Blöcke für eine Tag-Menge aus. | `source`: vJava-Quelltext<br>`tags`: aktive Tags (kleingeschrieben) | Quelltext ohne `@platform`-Blöcke fremder Ziele | `IllegalArgumentException`: bei fehlender Tag-Liste, fehlendem Block oder unausgeglichenen Klammern |

## `PlatformConfigMerger`

```text
final class PlatformConfigMerger
```

Berechnet die wirksamen Konfigurationswerte für ein Ziel (`#5484`). Plattformabschnitte wie `[platform.web]` überschreiben die Basiswerte; Schlüssel ohne Überschreibung bleiben unverändert. Die Klasse arbeitet auf bereits geparsten Abschnitten. Das Einlesen aus `kagayaki.toml` ist nicht Teil dieser Klasse.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Map<String, String> effective(Map<String, String> base, Map<String, Map<String, String>> sections, String platform)` | Liefert die Effektivwerte für eine Plattform. | `base`: Basiswerte aus dem Hauptabschnitt<br>`sections`: Plattformabschnitte, Schlüssel ist der Plattformname (z. B. `web`); darf leer sein<br>`platform`: Zielplattform, z. B. `desktop` oder `web` | neue, unveränderliche Sicht mit den Effektivwerten in Schlüsselreihenfolge der Basis | – |

## `PlatformDefaults`

```text
final record PlatformDefaults
```

Plattformabhängige Startwerte für Textgeschwindigkeit, Schriftgröße und Lautstärke (`#5593`). Sie gelten nur beim Erststart, also solange keine Einstellungsdatei existiert. Maßgeblich ist ein registrierter Dienst dieses Typs, sonst die Plattform eines registrierten `SafeAreaProvider`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `textSpeedCps` | `float` | Zeichen pro Sekunde |
| `uiTextScale` | `float` | globaler Schriftfaktor |
| `masterVolume` | `float` | Gesamtlautstärke in `[0, 1]` |
| `musicVolume` | `float` | Musiklautstärke in `[0, 1]` |
| `soundVolume` | `float` | Effektlautstärke in `[0, 1]` |
| `voiceVolume` | `float` | Sprachlautstärke in `[0, 1]` |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DESKTOP` | `PlatformDefaults` | – | Desktop: entspricht den bisherigen Engine-Standardwerten. |
| `MOBILE` | `PlatformDefaults` | – | Mobilgeräte: größere Schrift, ruhigeres Tempo, leisere Musik für kleine Lautsprecher. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlatformDefaults(float textSpeedCps, float uiTextScale, float masterVolume, float musicVolume, float soundVolume, float voiceVolume)` | – | `textSpeedCps`<br>`uiTextScale`<br>`masterVolume`<br>`musicVolume`<br>`soundVolume`<br>`voiceVolume` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PlatformDefaults forPlatform(SafeAreaProvider.Platform platform)` | Wählt die Startwerte zur Plattform. | `platform`: Plattformfamilie | `MOBILE` für iOS und Android, sonst `DESKTOP` | – |
| `static Optional<PlatformDefaults> resolve(EngineAPI api)` | Ermittelt die Startwerte der laufenden Engine. | `api`: Engine-API | Startwerte oder leer, wenn weder Dienst noch Geräteprofil registriert ist | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float textSpeedCps()` | – | – | – | – |
| `float uiTextScale()` | – | – | – | – |
| `float masterVolume()` | – | – | – | – |
| `float musicVolume()` | – | – | – | – |
| `float soundVolume()` | – | – | – | – |
| `float voiceVolume()` | – | – | – | – |

## `PlayerSlotInputRouter`

```text
final class PlayerSlotInputRouter
```

Lokaler Mehrspieler-Slot-Router für bis zu vier Spieler (`P1..P4`) (`#2441`). Ordnet physische Gamepads, geteilte Tastaturzonen und Touch-Profile dynamisch getrennten `InputContext`-Instanzen mit eigenem `InputActionStack` zu, unterstützt Hot-Swap-Lobbys und verhindert jegliches Cross-Talk zwischen Spielern.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_PLAYERS` | `int` | `4` | Maximal unterstützte Spieleranzahl. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlayerSlotInputRouter()` | Erzeugt einen neuen Router für bis zu vier lokale Spieler. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setJoinGamepadButton(int glfwGamepadButton)` | Legt die Gamepad-Join-Taste fest (Standard `GLFW#GLFW_GAMEPAD_BUTTON_START`). | `glfwGamepadButton`: GLFW-Gamepad-Tastencode | – | – |
| `void setHotSwapReclaimEnabled(boolean enabled)` | Aktiviert oder deaktiviert die Hot-Swap-Übernahme getrennter Slots durch neu beitretende Geräte. | `enabled`: `true` für Hot-Swap-Übernahme (Standard) | – | – |
| `void setDefaultActionSetSupplier(Supplier<InputActionSet> supplier)` | Setzt eine optionale Fabrik für das initiale `InputActionSet` neu beitretender Spieler. | `supplier`: Lieferant oder `null` | – | – |
| `PlayerSlotInputRouter registerKeyboardZone(PlayerSlotInputRouter.KeyboardZoneDevice zone)` | Registriert eine geteilte Tastaturzone für Lobby-Beitritte und Eingabe-Routing. | `zone`: Tastaturzone | dieser Router | – |
| `PlayerSlotInputRouter registerTouchProfile(PlayerSlotInputRouter.TouchProfileDevice profile)` | Registriert ein Touch-Profil für Lobby-Beitritte und Eingabe-Routing. | `profile`: Touch-Profil | dieser Router | – |
| `void setTouchControl(String profileId, String controlId, float value)` | Setzt einen virtuellen Touch-Steuerwert innerhalb eines isolierten Touch-Profils. | `profileId`: Profil-ID<br>`controlId`: Steuer-ID<br>`value`: Wert (`0..1` bzw. `-1..1`) | – | – |
| `void clearTouchControls(String profileId)` | Setzt alle Touch-Steuerwerte eines Profils auf Neutral zurück. | `profileId`: Profil-ID | – | – |
| `void addSlotChangeListener(PlayerSlotInputRouter.SlotChangeListener listener)` | Registriert einen Listener für Slot-Ereignisse. | `listener`: Listener | – | – |
| `List<PlayerSlotInputRouter.PlayerId> pollLobbyJoin(InputManager input)` | Prüft alle verbundenen Gamepads, registrierten Tastaturzonen und Touch-Profile auf frische Join-Signale und weist beitretenden Geräten freie (bzw. per Hot-Swap getrennte) Slots `P1..P4` zu. | `input`: aktueller `InputManager` | Liste neu zugewiesener oder übernommener `PlayerId`s in Beitrittsreihenfolge | – |
| `PlayerSlotInputRouter.InputContext assign(PlayerSlotInputRouter.PlayerId playerId, PlayerSlotInputRouter.DeviceSource device)` | Ordnet ein Gerät explizit einem Spieler-Slot zu und legt eine neue `InputContext`-Instanz an. | `playerId`: Ziel-Slot<br>`device`: Eingabequelle | angelegter oder aktualisierter `InputContext` | – |
| `boolean unassign(PlayerSlotInputRouter.PlayerId playerId)` | Gibt einen belegten Spieler-Slot frei. | `playerId`: Spieler-Slot | `true`, wenn der Slot belegt war | – |
| `boolean swapPlayers(PlayerSlotInputRouter.PlayerId a, PlayerSlotInputRouter.PlayerId b)` | Tauscht die gebundenen Eingabegeräte zweier Spieler-Slots. | `a`: erster Slot<br>`b`: zweiter Slot | `true`, wenn mindestens ein Slot belegt war und getauscht wurde | – |
| `void update(InputManager input)` | Aktualisiert Verbindungszustände und löst den `InputActionStack` jedes Spielers strikt isoliert auf. | `input`: aktueller `InputManager` | – | – |
| `Optional<PlayerSlotInputRouter.InputContext> context(PlayerSlotInputRouter.PlayerId playerId)` | Liefert den `InputContext` eines Spielers. | `playerId`: Spieler-Slot | Kontext oder leer | – |
| `Optional<PlayerSlotInputRouter.PlayerId> playerForDevice(PlayerSlotInputRouter.DeviceSource device)` | Sucht den Spieler-Slot eines bestimmten Geräts. | `device`: Eingabequelle | zugewiesener Spieler-Slot oder leer | – |
| `Map<PlayerSlotInputRouter.PlayerId, PlayerSlotInputRouter.InputContext> assignedContexts()` | Unveränderliche Sicht auf alle belegten Spieler-Slots. | – | Zuordnung `PlayerId` → `InputContext` | – |
| `int assignedCount()` | Anzahl aktuell belegter Spieler-Slots. | – | Anzahl `0..4` | – |

## `PlayerSlotInputRouter.DeviceSource`

```text
static sealed interface PlayerSlotInputRouter.DeviceSource
```

Physische oder logische Eingabequelle eines Spielers.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String deviceId()` | Eindeutige Geräte-Kennung. | – | Geräte-ID | – |

## `PlayerSlotInputRouter.GamepadDevice`

```text
static final record PlayerSlotInputRouter.GamepadDevice implements PlayerSlotInputRouter.DeviceSource
```

Physisches Gamepad auf einem GLFW-Joystick-Slot.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `joystickId` | `int` | Joystick-Slot (`0..``InputManager#MAX_JOYSTICKS``- 1`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GamepadDevice(int joystickId)` | Validiert den Joystick-Slot. | `joystickId`: Slot-Index | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String deviceId()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int joystickId()` | – | – | – | – |

## `PlayerSlotInputRouter.InputContext`

```text
static final class PlayerSlotInputRouter.InputContext
```

Isolierter Eingabekontext genau eines zugewiesenen Spielers (`P1..P4`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PlayerSlotInputRouter.PlayerId playerId()` | Zugehöriger Spieler-Slot. | – | Spieler-ID | – |
| `PlayerSlotInputRouter.DeviceSource device()` | Aktuell gebundene Eingabequelle. | – | Gerät | – |
| `boolean isConnected()` | Ob das gebundene Gerät derzeit aktiv verbunden ist. | – | `true`, wenn verbunden | – |
| `InputActionStack actionStack()` | Isolierter `InputActionStack` dieses Spielers. | – | Action-Stack | – |
| `void pushActionSet(InputActionSet set)` | Fügt diesem Spieler ein `InputActionSet` hinzu. | `set`: Action-Set | – | – |
| `InputActionSet popActionSet()` | Entfernt das oberste `InputActionSet` dieses Spielers. | – | entferntes Set | – |
| `void enableActionLayer(InputActionLayer layer)` | Aktiviert einen `InputActionLayer` ausschließlich für diesen Spieler. | `layer`: Action-Layer | – | – |
| `boolean disableActionLayer(String name)` | Deaktiviert einen `InputActionLayer` dieses Spielers. | `name`: Layer-Name | `true`, wenn aktiv war | – |
| `InputActionStack.Resolution lastResolution()` | Letztes Auflösungsergebnis dieses Spielers. | – | letzte `InputActionStack.Resolution` | – |
| `boolean isActionActive(String action)` | Ob eine Aktion dieses Spielers im letzten Update aktiv war. | `action`: Aktionsname | `true`, wenn aktiv | – |
| `boolean wasActionJustPressed(String action)` | Ob eine Aktion dieses Spielers im letzten Update frisch ausgelöst wurde. | `action`: Aktionsname | `true`, wenn gerade gedrückt | – |
| `float actionValue(String action)` | Aufgelöster Steuerwert einer Aktion dieses Spielers. | `action`: Aktionsname | Wert (0, wenn inaktiv/nicht definiert) | – |

## `PlayerSlotInputRouter.KeyboardZoneDevice`

```text
static final record PlayerSlotInputRouter.KeyboardZoneDevice implements PlayerSlotInputRouter.DeviceSource
```

Geteilte Tastaturzone mit eigener Join-Taste und isolierten Steuer-ID-Zuordnungen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `zoneId` | `String` | eindeutige Zonen-ID (z. B. `"wasd"` oder `"arrows"`) |
| `joinKey` | `int` | GLFW-Tastencode zum Beitreten in der Lobby |
| `controlToGlfwKey` | `Map<String, Integer>` | Zuordnung Steuer-ID → GLFW-Tastencode |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `KeyboardZoneDevice(String zoneId, int joinKey, Map<String, Integer> controlToGlfwKey)` | Validiert und kopiert die Tastenbelegung unveränderlich. | `zoneId`: Zonen-ID<br>`joinKey`: Join-Taste<br>`controlToGlfwKey`: Steuer-Zuordnung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String deviceId()` | – | – | – | – |
| `static PlayerSlotInputRouter.KeyboardZoneDevice wasdZone()` | Standard-WASD-Zone (Join per `Space`, Richtungen `W/A/S/D`, Bestätigen `F`). | – | WASD-Tastaturzone | – |
| `static PlayerSlotInputRouter.KeyboardZoneDevice arrowZone()` | Standard-Pfeiltasten-Zone (Join per `Enter`, Richtungen Pfeiltasten, Bestätigen `Right Shift`). | – | Pfeiltasten-Zone | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String zoneId()` | – | – | – | – |
| `int joinKey()` | – | – | – | – |
| `Map<String, Integer> controlToGlfwKey()` | – | – | – | – |

## `PlayerSlotInputRouter.PlayerId`

```text
static final enum PlayerSlotInputRouter.PlayerId
```

Spieler-Slot-Bezeichner (`P1..P4`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `P1` | Spieler 1 (`"Player1"`). |
| `P2` | Spieler 2 (`"Player2"`). |
| `P3` | Spieler 3 (`"Player3"`). |
| `P4` | Spieler 4 (`"Player4"`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PlayerSlotInputRouter.PlayerId[] values()` | – | – | – | – |
| `static PlayerSlotInputRouter.PlayerId valueOf(String name)` | – | `name` | – | – |
| `int slotIndex()` | Nullbasierter Slot-Index `0..3`. | – | Slot-Index | – |
| `String displayName()` | Anzeigename (`"Player1"`..`"Player4"`). | – | Anzeigename | – |

## `PlayerSlotInputRouter.SlotChangeListener`

```text
static interface PlayerSlotInputRouter.SlotChangeListener
```

Listener für Slot-Zuweisungen, Trennungen und Hot-Swap-Ereignisse.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onSlotChanged(PlayerSlotInputRouter.SlotEvent event)` | Wird bei jeder Änderung einer Spieler-Zuordnung aufgerufen. | `event`: Ereignisdetails | – | – |

## `PlayerSlotInputRouter.SlotEvent`

```text
static final record PlayerSlotInputRouter.SlotEvent
```

Benachrichtigungsereignis bei Slot-Änderungen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `PlayerSlotInputRouter.SlotEventKind` | Ereignisart |
| `playerId` | `PlayerSlotInputRouter.PlayerId` | betroffener Spieler-Slot |
| `device` | `PlayerSlotInputRouter.DeviceSource` | beteiligte Eingabequelle |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SlotEvent(PlayerSlotInputRouter.SlotEventKind kind, PlayerSlotInputRouter.PlayerId playerId, PlayerSlotInputRouter.DeviceSource device)` | – | `kind`<br>`playerId`<br>`device` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `PlayerSlotInputRouter.SlotEventKind kind()` | – | – | – | – |
| `PlayerSlotInputRouter.PlayerId playerId()` | – | – | – | – |
| `PlayerSlotInputRouter.DeviceSource device()` | – | – | – | – |

## `PlayerSlotInputRouter.SlotEventKind`

```text
static final enum PlayerSlotInputRouter.SlotEventKind
```

Art eines Slot-Lebenszyklusereignisses.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `JOINED` | Gerät ist einem freien Slot beigetreten. |
| `LEFT` | Slot wurde explizit freigegeben. |
| `DISCONNECTED` | Verbundenes Gerät wurde getrennt (Slot bleibt für Hot-Swap reserviert). |
| `RECONNECTED` | Getrenntes Gerät hat sich erneut verbunden. |
| `REASSIGNED` | Neues Gerät hat per Hot-Swap einen getrennten Slot übernommen. |
| `SWAPPED` | Zwei Spieler-Slots wurden getauscht. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PlayerSlotInputRouter.SlotEventKind[] values()` | – | – | – | – |
| `static PlayerSlotInputRouter.SlotEventKind valueOf(String name)` | – | `name` | – | – |

## `PlayerSlotInputRouter.TouchProfileDevice`

```text
static final record PlayerSlotInputRouter.TouchProfileDevice implements PlayerSlotInputRouter.DeviceSource
```

Virtuelles Touch-Profil (z. B. Splitscreen-Touch-Bereich auf Tablets).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `profileId` | `String` | eindeutige Profil-ID |
| `joinControl` | `String` | Steuer-ID, die in diesem Touch-Profil den Lobby-Beitritt auslöst |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TouchProfileDevice(String profileId, String joinControl)` | Validiert die Profil-Parameter. | `profileId`: Profil-ID<br>`joinControl`: Join-Steuer-ID | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String deviceId()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String profileId()` | – | – | – | – |
| `String joinControl()` | – | – | – | – |

## `PluginAndRuntimeLifecycleServices`

```text
final class PluginAndRuntimeLifecycleServices
```

Chapter 10 plugin sandboxing/manifest validation, fault-isolated plugin lifecycle events, custom DSL command delegation, forward-compatible plugin serializers, UI menu extension slots, rotating log persistence, clean background-thread/child-process shutdown coordination, and forward-compatible descriptor extension preservation (`#0785`, `#0796`, `#0797`, `#0806`, `#0814`, `#0822`, `#0824`, `#0831`, `#0833`, `#0839`).

## `PluginAndRuntimeLifecycleServices.PluginCommandHandler`

```text
static interface PluginAndRuntimeLifecycleServices.PluginCommandHandler
```

Extensible `.vjava` DSL command handler interface (no `I`-prefix) (`#0797`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String prefix()` | Returns registered lowercase command keyword/prefix. | – | command prefix (e.g. `"weather_fx"`) | – |
| `Optional<String> execute(String rawArgs)` | Executes plugin command with raw argument tail. | `rawArgs`: argument tail following command prefix | optional string outcome or feedback | – |

## `PluginAndRuntimeLifecycleServices.PluginCommandRouter`

```text
static final class PluginAndRuntimeLifecycleServices.PluginCommandRouter
```

Routes unknown plugin-prefixed DSL statements cleanly without modifying core parser (`#0797`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PluginCommandRouter()` | Creates an empty `PluginCommandRouter`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(PluginAndRuntimeLifecycleServices.PluginCommandHandler handler)` | Registers a plugin command handler by its prefix. | `handler`: command handler | – | – |
| `Optional<String> tryDispatch(String statementLine)` | Attempts to route a full command statement `"<prefix> <args>"` to a registered handler. | `statementLine`: raw command statement | result if a plugin handled the statement, empty if prefix unrecognized | – |

## `PluginAndRuntimeLifecycleServices.PluginLifecycleDispatcher`

```text
static final class PluginAndRuntimeLifecycleServices.PluginLifecycleDispatcher
```

Fault-isolated dispatcher invoking registered `PluginLifecycleListener`s safely (`#0796`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PluginLifecycleDispatcher(Consumer<String> faultReporter)` | Creates a `PluginLifecycleDispatcher` logging faults to `faultReporter`. | `faultReporter`: optional consumer receiving fault messages | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(PluginAndRuntimeLifecycleServices.PluginLifecycleListener listener)` | Registers a lifecycle listener. | `listener`: plugin listener | – | – |
| `void fireLoad(EngineAPI api)` | Dispatches `onLoad` safely across all registered listeners isolating exceptions. | `api`: engine API | – | – |
| `void fireSessionStart(EngineAPI api)` | Dispatches `onSessionStart` safely isolating plugin faults. | `api`: engine API | – | – |
| `void fireSceneChange(EngineAPI api, String sceneName)` | Dispatches `onSceneChange` safely isolating plugin faults. | `api`: engine API<br>`sceneName`: active label/scene name | – | – |
| `void fireDispose(EngineAPI api)` | Dispatches `onDispose` safely isolating plugin faults. | `api`: engine API | – | – |

## `PluginAndRuntimeLifecycleServices.PluginLifecycleListener`

```text
static interface PluginAndRuntimeLifecycleServices.PluginLifecycleListener
```

Structured plugin lifecycle listener interface (no `I`-prefix) (`#0796`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String pluginId()` | Returns owning plugin ID. | – | plugin identifier | – |
| `void onLoad(EngineAPI api)` | Invoked when plugin finishes loading. | `api`: engine API facade | – | – |
| `void onSessionStart(EngineAPI api)` | Invoked when a new play session starts. | `api`: engine API facade | – | – |
| `void onSceneChange(EngineAPI api, String sceneName)` | Invoked when active script label/scene changes. | `api`: engine API facade<br>`sceneName`: target scene or label name | – | – |
| `void onDispose(EngineAPI api)` | Invoked when engine shuts down or plugin is unloaded. | `api`: engine API facade | – | – |

## `PluginAndRuntimeLifecycleServices.PluginManifest`

```text
static final record PluginAndRuntimeLifecycleServices.PluginManifest
```

Parsed `plugin.json` capability and compatibility manifest (`#0785`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | unique plugin identifier |
| `displayName` | `String` | human-readable display title |
| `version` | `String` | plugin semantic version |
| `minEngineApiVersion` | `String` | minimum required engine API version (e.g. `"1.0.0"`) |
| `permissions` | `Set<PluginAndRuntimeLifecycleServices.PluginPermission>` | declared `PluginPermission`s |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PluginManifest(String id, String displayName, String version, String minEngineApiVersion, Set<PluginAndRuntimeLifecycleServices.PluginPermission> permissions)` | Defensively copies permissions set. | `id`<br>`displayName`<br>`version`<br>`minEngineApiVersion`<br>`permissions` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String displayName()` | – | – | – | – |
| `String version()` | – | – | – | – |
| `String minEngineApiVersion()` | – | – | – | – |
| `Set<PluginAndRuntimeLifecycleServices.PluginPermission> permissions()` | – | – | – | – |

## `PluginAndRuntimeLifecycleServices.PluginManifestValidator`

```text
static final class PluginAndRuntimeLifecycleServices.PluginManifestValidator
```

Parses and validates `plugin.json` compatibility against running engine API version (`#0785`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PluginManifestValidator()` | Creates a `PluginManifestValidator`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PluginAndRuntimeLifecycleServices.PluginManifest parseManifestJson(String jsonText)` | Parses JSON string into immutable `PluginManifest`. | `jsonText`: raw `plugin.json` UTF-8 content | validated `PluginManifest` | – |
| `static void assertCompatible(PluginAndRuntimeLifecycleServices.PluginManifest manifest, String currentEngineVersion)` | Validates that `currentEngineVersion` meets `manifest.minEngineApiVersion()` (`#0785`). | `manifest`: parsed plugin manifest<br>`currentEngineVersion`: active engine version string | – | `IllegalStateException`: if plugin requires a newer engine API version |

## `PluginAndRuntimeLifecycleServices.PluginPermission`

```text
static final enum PluginAndRuntimeLifecycleServices.PluginPermission
```

Declared capability permissions checked against `plugin.json` before loading (`#0785`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UI` | Allows contributing custom UI buttons/screens. |
| `AUDIO` | Allows registering or modifying audio cues/filters. |
| `STATE` | Allows registering state serializers or store hooks. |
| `FILESYSTEM` | Allows sandboxed reads from mod/plugin bundle files. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PluginAndRuntimeLifecycleServices.PluginPermission[] values()` | – | – | – | – |
| `static PluginAndRuntimeLifecycleServices.PluginPermission valueOf(String name)` | – | `name` | – | – |

## `PluginAndRuntimeLifecycleServices.PluginSerializerRegistry`

```text
static final class PluginAndRuntimeLifecycleServices.PluginSerializerRegistry
```

Registry preserving raw fallback maps cleanly if the owning plugin serializer is unloaded (`#0814`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PluginSerializerRegistry()` | Creates an empty `PluginSerializerRegistry`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(PluginAndRuntimeLifecycleServices.PluginTypeSerializer serializer)` | Registers a `PluginTypeSerializer`. | `serializer`: serializer instance | – | – |
| `void unregister(String typeTag)` | Unregisters a serializer by type tag (simulating plugin unload). | `typeTag`: type tag to remove | – | – |
| `Object deserializeOrFallback(String typeTag, Map<String, Object> payload)` | Deserializes tagged payload or falls back cleanly to immutable map copy if unloaded (`#0814`). | `typeTag`: registered type discriminator<br>`payload`: serialized fields map | deserialized domain object or defensive fallback map | – |

## `PluginAndRuntimeLifecycleServices.PluginTypeSerializer`

```text
static interface PluginAndRuntimeLifecycleServices.PluginTypeSerializer
```

Custom plugin type serializer interface (no `I`-prefix) (`#0814`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String typeTag()` | Returns unique type discriminator tag written inside saved payloads. | – | discriminator type tag | – |
| `Map<String, Object> serialize(Object instance)` | Serializes a custom plugin object into a plain JSON-safe map. | `instance`: custom object instance | string-keyed serialized property map | – |
| `Object deserialize(Map<String, Object> payload)` | Reconstructs object from serialized map. | `payload`: serialized property map | reconstructed instance | – |

## `PluginAndRuntimeLifecycleServices.PluginUiSlotRegistry`

```text
static final class PluginAndRuntimeLifecycleServices.PluginUiSlotRegistry
```

Priority-sorted menu button extension slot for plugins (`#0806`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PluginUiSlotRegistry()` | Creates an empty `PluginUiSlotRegistry`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void registerButton(PluginAndRuntimeLifecycleServices.PluginUiSlotRegistry.MenuButtonContribution contribution)` | Registers a custom button extension safely. | `contribution`: button contribution descriptor | – | – |
| `List<PluginAndRuntimeLifecycleServices.PluginUiSlotRegistry.MenuButtonContribution> getButtonsForSlot(String menuSlot)` | Returns priority-ordered button contributions matching `menuSlot`. | `menuSlot`: menu slot filter | sorted immutable list of `MenuButtonContribution`s | – |

## `PluginAndRuntimeLifecycleServices.PluginUiSlotRegistry.MenuButtonContribution`

```text
static final record PluginAndRuntimeLifecycleServices.PluginUiSlotRegistry.MenuButtonContribution
```

Menu slot contribution descriptor (`#0806`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `pluginId` | `String` | originating plugin ID |
| `menuSlot` | `String` | target UI menu slot (e.g. `"MAIN_MENU"`, `"PAUSE_MENU"`) |
| `label` | `String` | button label text |
| `priority` | `int` | ascending display priority index |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MenuButtonContribution(String pluginId, String menuSlot, String label, int priority)` | – | `pluginId`<br>`menuSlot`<br>`label`<br>`priority` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String pluginId()` | – | – | – | – |
| `String menuSlot()` | – | – | – | – |
| `String label()` | – | – | – | – |
| `int priority()` | – | – | – | – |

## `PluginAndRuntimeLifecycleServices.ProjectExtensionsPreserver`

```text
static final class PluginAndRuntimeLifecycleServices.ProjectExtensionsPreserver
```

Preserves unknown forward-compatible extension fields in `project.vjava.json` across Studio saves (`#0831`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProjectExtensionsPreserver()` | Creates a `ProjectExtensionsPreserver`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String mergePreservingUnknownFields(String originalJson, Map<String, Object> updates)` | Saves updated descriptor fields on top of `originalJson`, keeping any unrecognized extension properties intact (`#0831`). | `originalJson`: existing `project.vjava.json` string<br>`updates`: map of updated standard properties | merged formatted JSON preserving unknown properties | – |

## `PluginAndRuntimeLifecycleServices.RotatingLogWriter`

```text
static final class PluginAndRuntimeLifecycleServices.RotatingLogWriter
```

Rolling log file writer capping size and file count (default 5 files x 5 MiB) (`#0833`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RotatingLogWriter(Path logsDir)` | Creates a `RotatingLogWriter` with 5 MiB cap and 5 files retention (`#0833`). | `logsDir`: directory containing `kagayaki.log` | – |
| `RotatingLogWriter(Path baseLogFile, long maxBytesPerFile, int maxRotatedFiles)` | Creates a `RotatingLogWriter` with configurable byte limit and retention count. | `baseLogFile`: primary log path<br>`maxBytesPerFile`: byte threshold before rotating<br>`maxRotatedFiles`: max archive count (`>= 1`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void appendLine(String line)` | Appends `line` to the primary log, rotating `.1 .. .N` beforehand if needed. | `line`: log entry line | – | `IOException`: if file write or rotation fails |

## `PluginAndRuntimeLifecycleServices.ShutdownResourceCoordinator`

```text
static final class PluginAndRuntimeLifecycleServices.ShutdownResourceCoordinator
```

Tracks background executors and spawned OS child processes for guaranteed sub-second teardown on shutdown / `SIGTERM` (`#0824`, `#0839`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShutdownResourceCoordinator()` | Creates a `ShutdownResourceCoordinator`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void registerExecutor(ExecutorService executor)` | Registers a background `ExecutorService` for managed shutdown. | `executor`: executor to manage | – | – |
| `void registerChildProcess(Process process)` | Registers a spawned OS child `Process` (e.g. TTS subprocess) for cleanup (`#0839`). | `process`: subprocess handle | – | – |
| `boolean shutdownAll(long timeoutMillis)` | Terminates all registered child processes and stops background executors cleanly (`#0824`). | `timeoutMillis`: max grace time per executor | `true` if all executors terminated cleanly within budget | – |

## `PluginBytecodeVerifier`

```text
final class PluginBytecodeVerifier
```

Statischer Bytecode-Verifier für isolierte Plugins (`#2823`). Liest den Konstantenpool jeder `.class`-Datei eines Plugin-Moduls (eigener Parser nach JVMS §4.4, ohne ASM) und gleicht alle Klassen-, Methoden-, Feld- und Methoden-Handle-Referenzen mit einer Regeltabelle ab (z. B. `java/nio/file/Files` → `fs.read`, `java/net/Socket` → `net.http`). Jede Referenz, deren Capability das Manifest nicht gewährt, führt beim Laden zu einer `PluginSecurityException` — bevor eine einzige Plugin-Klasse definiert wird. Reflexive Zugriffe über Zeichenketten (z. B. `Class.forName("java.net.Socket")`) erkennt eine reine Konstantenpool-Analyse nicht; sie werden über die Klassenlader-Isolation und die Capability-Proxys der Host-Dienste begrenzt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<PluginBytecodeVerifier.Violation> scan(byte[] classBytes, Set<PluginCapability> granted)` | Analysiert eine Klassendatei und liefert alle Referenzen, die eine nicht gewährte Capability erfordern. | `classBytes`: Inhalt der `.class`-Datei<br>`granted`: gewährte Capabilities | Verstöße in Konstantenpool-Reihenfolge (leer, wenn zulässig) | `IOException`: wenn die Klassendatei beschädigt ist |
| `static void verifyClass(String pluginId, byte[] classBytes, Set<PluginCapability> granted)` | Prüft eine Klassendatei und wirft beim ersten Verstoß. | `pluginId`: Kennung des Plugins (für die Fehlermeldung)<br>`classBytes`: Inhalt der `.class`-Datei<br>`granted`: gewährte Capabilities | – | `IOException`: wenn die Klassendatei beschädigt ist<br>`PluginSecurityException`: wenn eine nicht gewährte Capability referenziert wird |
| `static int verifyModule(String pluginId, ModuleReference module, Set<PluginCapability> granted)` | Prüft alle Klassendateien eines Moduls (inklusive versionierter Einträge von Multi-Release-JARs). | `pluginId`: Kennung des Plugins<br>`module`: aufgelöste Modulreferenz<br>`granted`: gewährte Capabilities | Anzahl geprüfter Klassendateien | `IOException`: wenn das Modul nicht gelesen werden kann<br>`PluginSecurityException`: beim ersten Verstoß |

## `PluginBytecodeVerifier.Violation`

```text
static final record PluginBytecodeVerifier.Violation
```

Eine gefundene, nicht gewährte Referenz.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `className` | `String` | interne Name der verweisenden Klasse (z. B. `plugin/a/Main`) |
| `owner` | `String` | interner Name der referenzierten Klasse |
| `member` | `String` | Name des referenzierten Members oder `null` bei reiner Klassenreferenz |
| `capability` | `PluginCapability` | benötigte Capability |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Violation(String className, String owner, String member, PluginCapability capability)` | – | `className`<br>`owner`<br>`member`<br>`capability` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String describe()` | Liefert eine lesbare Beschreibung. | – | Beschreibung, z. B. `plugin/a/Main -> java/net/Socket.<init> erfordert net.http` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String className()` | – | – | – | – |
| `String owner()` | – | – | – | – |
| `String member()` | – | – | – | – |
| `PluginCapability capability()` | – | – | – | – |

## `PluginIpcEventBus`

```text
final class PluginIpcEventBus implements PluginEventBus
```

Core-vermittelter IPC-Ereignisbus zwischen Plugins in getrennten `ModuleLayer`s (`#2848`). Ablauf: `publish(Record)` kodiert das Ereignis in einen neutralen Wertbaum (`encode(Object)`: `Map`/`List`/`String`/Wrapper, keine Plugin-Klassen) und rekonstruiert es für jeden registrierten Empfänger mit dessen eigener Record-Klasse (`decode(Object, Class, Type)`). Thema ist der einfache Record-Name. Fehler einzelner Empfänger werden protokolliert und unterbrechen die Zustellung an die übrigen nicht. Die Zustellung erfolgt synchron im Thread des Senders. Voraussetzung für Plugins: Listener-Klasse und Ereignis-Record sind öffentlich und liegen in einem dem Host exportierten Paket (der `PluginModuleLayerLoader` exportiert das Einstiegspaket).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PluginIpcEventBus(EngineLogger logger)` | Erzeugt einen Bus. | `logger`: Log für Zustellfehler | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int subscribe(Object listener)` | – | `listener` | – | – |
| `int unsubscribe(Object listener)` | – | `listener` | – | – |
| `int publish(Record event)` | – | `event` | – | – |
| `int listenerCount()` | Anzahl registrierter Listener-Methoden. | – | Anzahl | – |
| `static Object encode(Object value)` | Kodiert einen Wert in den neutralen Wertbaum: Records → `Map` (Komponentenname → Wert, plus `@type` = einfacher Name), Enums → Name, Listen → `List`, Wrapper und `String` unverändert. | `value`: zu kodierender Wert | Wertbaum aus ausschließlich `java.lang`/`java.util`-Typen | `IllegalArgumentException`: bei nicht serialisierbaren Typen |
| `static Object decode(Object wire, Class<?> target, Type genericType)` | Rekonstruiert einen Wert aus dem Wertbaum im Zieltyp des Empfängers. | `wire`: Wertbaum aus `encode(Object)`<br>`target`: Zielklasse<br>`genericType`: generischer Zieltyp (für Listen-Elemente) | rekonstruierter Wert | `IllegalArgumentException`: wenn Wertbaum und Zieltyp nicht zusammenpassen |

## `PluginLoader`

```text
final class PluginLoader
```

Discovers, loads, and enables runtime `EnginePlugin` implementations from `plugins/*.jar` via `ServiceLoader` without crashing engine startup when individual plugin archives are malformed or fail to initialize.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<URLClassLoader> loadFromDirectory(Path pluginsDir, PluginRegistry registry, EngineLogger logger)` | Scans `pluginsDir` for `*.jar` archives, loads `EnginePlugin` services via `ServiceLoader`, and registers/enables them in `registry`. Corrupt JARs, missing service classes, or failing plugin hooks are logged as warnings and skipped safely so the engine keeps booting cleanly. | `pluginsDir`: directory scanned for plugin JARs (may be `null` or absent)<br>`registry`: target `PluginRegistry` (must not be `null`)<br>`logger`: logger for diagnostics and isolation warnings (must not be `null`) | list of opened `URLClassLoader` handles that should be closed on shutdown | – |

## `PluginModuleLayerLoader`

```text
final class PluginModuleLayerLoader implements AutoCloseable
```

Lädt Plugins isoliert in je einen eigenen `ModuleLayer` (`#2822`) und prüft sie vorher mit dem `PluginBytecodeVerifier` gegen ihre Manifest-Capabilities (`#2823`). Aufbau eines Plugin-Verzeichnisses: &lt;plugin&gt;/kagayaki-plugin.properties id, version, module, entry, capabilities &lt;plugin&gt;/modules/\*.jar Plugin-Modul plus eigene Bibliotheksmodule (z. B. com.google.gson) Klassenlader-Graph: Jede Schicht erhält einen eigenen Lader, dessen Eltern-Lader ausschließlich das Paket `{@value #API_PACKAGE}` des Hosts sichtbar macht; alles andere (`de.swfdtf.*`-Interna, die Gson-Version des Hosts) bleibt unsichtbar. Die Schicht hat nur die Boot-Schicht als Elternteil, sodass zwei Plugins gleichnamige Module in verschiedenen Versionen mitbringen können. Kanten: Das Plugin-Modul liest das API-Modul des Hosts (`Controller.addReads`), und das Einstiegspaket wird genau dem Host exportiert (`Controller.addExports`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MANIFEST_FILE` | `String` | `"kagayaki-plugin.properties"` | Dateiname des Plugin-Manifests. |
| `MODULES_DIR` | `String` | `"modules"` | Unterverzeichnis mit den Modul-JARs eines Plugins. |
| `API_PACKAGE` | `String` | `"de.swfdtf.core.api"` | Einziges Host-Paket, das Plugins sehen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PluginModuleLayerLoader(EngineLogger logger)` | Erzeugt einen Loader. | `logger`: Host-Log für Diagnose und `PluginContext#log(String)` | – |
| `PluginModuleLayerLoader(EngineLogger logger, PackageSignatureVerifier signatureVerifier)` | Erzeugt einen Loader, der vor dem Auflösen jedes Modul-JAR gegen seine abgetrennte Ed25519-Signatur (`<jar>.sig`) prüft (`#3225`). | `logger`: Host-Log<br>`signatureVerifier`: Signaturprüfer oder `null` (keine Signaturpflicht) | – |
| `PluginModuleLayerLoader(EngineLogger logger, PackageSignatureVerifier signatureVerifier, PluginTrustPolicy trustPolicy)` | Erzeugt einen Loader, der zusätzlich die Vertrauensstufen-Policy (`#2850`) vor allem anderen durchsetzt: Fordert ein Plugin eine Capability oberhalb seiner Signatur-Stufe an, wird es abgewiesen. | `logger`: Host-Log<br>`signatureVerifier`: Signaturprüfer oder `null` (keine Signaturpflicht)<br>`trustPolicy`: Vertrauensstufen-Policy oder `null` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `<T> void registerService(Class<T> type, T implementation)` | Registriert einen Host-Dienst, den Plugins über `PluginContext#service(Class)` als Capability-Proxy erhalten. | `type`: Dienst-Interface (Methoden ggf. mit `RequiresCapability` annotiert)<br>`implementation`: Implementierung | – | – |
| `List<PluginModuleLayerLoader.LoadedPlugin> loadAll(Path pluginsRoot)` | Lädt alle Plugin-Verzeichnisse (mit Manifest) unterhalb von `pluginsRoot` in alphabetischer Reihenfolge. | `pluginsRoot`: Wurzelverzeichnis | geladene Plugins | `IOException`: wenn ein Verzeichnis nicht gelesen werden kann |
| `PluginModuleLayerLoader.LoadedPlugin load(Path pluginDir)` | Lädt, verifiziert und startet ein Plugin in einer eigenen Modulschicht. | `pluginDir`: Plugin-Verzeichnis mit Manifest und `modules/` | geladenes Plugin | `IOException`: wenn Manifest oder Module nicht lesbar sind<br>`PluginSecurityException`: wenn der Bytecode nicht gewährte Capabilities nutzt oder die Vertrauensstufen-Policy verletzt ist<br>`SecurityException`: wenn Signaturen gefordert sind und ein Modul-JAR unsigniert oder manipuliert ist<br>`IllegalStateException`: wenn die Kennung bereits geladen ist oder die Einstiegsklasse ungültig ist |
| `PluginModuleLayerLoader.LoadedPlugin get(String id)` | Liefert ein geladenes Plugin. | `id`: Plugin-Kennung | Plugin oder `null` | – |
| `List<PluginModuleLayerLoader.LoadedPlugin> plugins()` | Liefert alle geladenen Plugins in Ladereihenfolge. | – | unveränderliche Liste | – |
| `void close()` | Stoppt alle Plugins in umgekehrter Ladereihenfolge; Fehler einzelner Plugins werden protokolliert. | – | – | – |

## `PluginModuleLayerLoader.LoadedPlugin`

```text
static final record PluginModuleLayerLoader.LoadedPlugin
```

Ein geladenes, gestartetes Plugin samt seiner Schicht.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `manifest` | `PluginModuleLayerLoader.Manifest` | Manifest |
| `layer` | `ModuleLayer` | eigene Modulschicht |
| `module` | `Module` | Wurzelmodul in der Schicht |
| `plugin` | `IsolatedPlugin` | gestartete Plugin-Instanz |
| `verifiedClasses` | `int` | Anzahl vom Verifier geprüfter Klassendateien |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LoadedPlugin(PluginModuleLayerLoader.Manifest manifest, ModuleLayer layer, Module module, IsolatedPlugin plugin, int verifiedClasses)` | – | `manifest`<br>`layer`<br>`module`<br>`plugin`<br>`verifiedClasses` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ClassLoader classLoader()` | Liefert den Klassenlader der Plugin-Schicht. | – | Klassenlader des Wurzelmoduls | – |
| `Class<?> loadVisibleClass(String className)` | Lädt eine Klasse aus Sicht des Plugins (z. B. dessen Gson-Version). | `className`: voll qualifizierter Klassenname | Klasse aus der Plugin-Schicht | `ClassNotFoundException`: wenn das Plugin die Klasse nicht sieht |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `PluginModuleLayerLoader.Manifest manifest()` | – | – | – | – |
| `ModuleLayer layer()` | – | – | – | – |
| `Module module()` | – | – | – | – |
| `IsolatedPlugin plugin()` | – | – | – | – |
| `int verifiedClasses()` | – | – | – | – |

## `PluginModuleLayerLoader.Manifest`

```text
static final record PluginModuleLayerLoader.Manifest
```

Plugin-Manifest.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutige Plugin-Kennung |
| `version` | `String` | Plugin-Version |
| `module` | `String` | Name des Wurzelmoduls |
| `entryClass` | `String` | voll qualifizierter Name der `IsolatedPlugin`-Implementierung |
| `capabilities` | `Set<PluginCapability>` | gewährte Capabilities |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Manifest(String id, String version, String module, String entryClass, Set<PluginCapability> capabilities)` | Validiert und kopiert die Felder. | `id`: eindeutige Plugin-Kennung<br>`version`: Plugin-Version<br>`module`: Name des Wurzelmoduls<br>`entryClass`: Einstiegsklasse<br>`capabilities`: gewährte Capabilities | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PluginModuleLayerLoader.Manifest read(Path file)` | Liest ein Manifest im Properties-Format (`capabilities` kommagetrennt, z. B. `fs.read, net.http`). | `file`: Manifest-Datei | Manifest | `IOException`: wenn die Datei fehlt oder unvollständig ist |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String version()` | – | – | – | – |
| `String module()` | – | – | – | – |
| `String entryClass()` | – | – | – | – |
| `Set<PluginCapability> capabilities()` | – | – | – | – |

## `PluginQuotaWatchdog`

```text
final class PluginQuotaWatchdog implements AutoCloseable
```

Ressourcen-Quota-Wächter für Sandbox-Plugins (`#2839`): führt jeden Plugin-Tick (bzw. Event-Handler) auf einem eigenen Worker-Thread des Plugins aus, misst CPU-Zeit und Heap-Allokationen per `ThreadMXBean` (`com.sun.management`-Erweiterung, falls vorhanden) und suspendiert Plugins, die ihr Budget überschreiten. Der aufrufende Thread (Renderloop) wartet höchstens das CPU-Budget (Standard 16 ms) auf einen Tick. Läuft der Tick länger, wird der Worker unterbrochen (`Thread#interrupt()`), das Plugin `Status#SUSPENDED` und alle weiteren Ticks sofort übersprungen; der Renderloop blockiert also nie länger als ein Budget. Allokationsbudget: Ein Tick, dessen Thread mehr als das Heap-Budget allokiert, suspendiert das Plugin nach Tick-Ende. Einschränkung: Java 21 kann Threads nicht erzwungen beenden (`Thread.stop` wirft `UnsupportedOperationException`). Eine Schleife, die das Unterbrechungsflag ignoriert, rechnet auf dem verwaisten Daemon-Worker weiter (mit minimaler Priorität), blockiert aber weder den Renderloop noch andere Plugins.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_CPU_BUDGET_NANOS` | `long` | `16000000` | Standard-CPU-Budget pro Tick: 16 ms (ein 60-Hz-Frame). |
| `DEFAULT_HEAP_BUDGET_BYTES` | `long` | `8388608` | Standard-Allokationsbudget pro Tick: 8 MiB. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PluginQuotaWatchdog(EngineLogger logger)` | Erzeugt einen Wächter mit Standardbudgets (16 ms CPU, 8 MiB Allokation pro Tick). | `logger`: Log für Suspendierungen | – |
| `PluginQuotaWatchdog(EngineLogger logger, long cpuBudgetNanos, long heapBudgetBytes)` | Erzeugt einen Wächter. | `logger`: Log für Suspendierungen<br>`cpuBudgetNanos`: Zeitbudget pro Tick in ns (&gt; 0)<br>`heapBudgetBytes`: Allokationsbudget pro Tick in Bytes (&gt; 0) | `IllegalArgumentException`: bei nicht positiven Budgets |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PluginQuotaWatchdog.TickReport tick(String pluginId, Runnable handler)` | Führt einen Tick des Plugins unter Quota-Überwachung aus. Blockiert höchstens das CPU-Budget. | `pluginId`: Plugin-Kennung (Worker wird bei Bedarf angelegt)<br>`handler`: Tick- bzw. Event-Handler des Plugins | Messwerte und Ergebnis | – |
| `PluginQuotaWatchdog.Status status(String pluginId)` | Status eines Plugins (`Status#ACTIVE`, wenn es noch nie tickte). | `pluginId`: Plugin-Kennung | Status | – |
| `boolean awaitWorkerTermination(String pluginId, long timeoutMillis)` | Wartet, bis der Worker-Thread eines Plugins beendet ist (z. B. nach Unterbrechung). | `pluginId`: Plugin-Kennung<br>`timeoutMillis`: maximale Wartezeit in ms | `true`, wenn kein Worker (mehr) läuft | `InterruptedException`: wenn der Aufrufer unterbrochen wird |
| `void close()` | Unterbricht alle Worker. | – | – | – |

## `PluginQuotaWatchdog.Outcome`

```text
static final enum PluginQuotaWatchdog.Outcome
```

Ergebnis eines Ticks.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `COMPLETED` | Innerhalb aller Budgets beendet. |
| `CPU_BUDGET_EXCEEDED` | Zeitbudget überschritten; Worker unterbrochen, Plugin suspendiert. |
| `HEAP_BUDGET_EXCEEDED` | Allokationsbudget überschritten; Plugin suspendiert. |
| `FAILED` | Handler warf eine Ausnahme; Plugin suspendiert. |
| `SKIPPED_SUSPENDED` | Plugin ist suspendiert; Tick wurde nicht ausgeführt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PluginQuotaWatchdog.Outcome[] values()` | – | – | – | – |
| `static PluginQuotaWatchdog.Outcome valueOf(String name)` | – | `name` | – | – |

## `PluginQuotaWatchdog.Status`

```text
static final enum PluginQuotaWatchdog.Status
```

Zustand eines überwachten Plugins.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ACTIVE` | Tickt normal. |
| `SUSPENDED` | Wegen Budgetverletzung oder Fehler angehalten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PluginQuotaWatchdog.Status[] values()` | – | – | – | – |
| `static PluginQuotaWatchdog.Status valueOf(String name)` | – | `name` | – | – |

## `PluginQuotaWatchdog.TickReport`

```text
static final record PluginQuotaWatchdog.TickReport
```

Messwerte eines Ticks.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `pluginId` | `String` | Plugin-Kennung |
| `outcome` | `PluginQuotaWatchdog.Outcome` | Ergebnis |
| `wallNanos` | `long` | Wartezeit des Aufrufers in ns |
| `cpuNanos` | `long` | CPU-Zeit des Workers in ns (`-1`, falls nicht messbar) |
| `allocatedBytes` | `long` | allokierte Bytes des Workers (`-1`, falls nicht messbar oder abgebrochen) |
| `error` | `Throwable` | Ausnahme des Handlers oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TickReport(String pluginId, PluginQuotaWatchdog.Outcome outcome, long wallNanos, long cpuNanos, long allocatedBytes, Throwable error)` | – | `pluginId`<br>`outcome`<br>`wallNanos`<br>`cpuNanos`<br>`allocatedBytes`<br>`error` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String pluginId()` | – | – | – | – |
| `PluginQuotaWatchdog.Outcome outcome()` | – | – | – | – |
| `long wallNanos()` | – | – | – | – |
| `long cpuNanos()` | – | – | – | – |
| `long allocatedBytes()` | – | – | – | – |
| `Throwable error()` | – | – | – | – |

## `PluginRegistry`

```text
final class PluginRegistry
```

Thread-safe registry managing `EnginePlugin` registration and enable/disable lifecycle callbacks against an `EngineAPI`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PluginRegistry(EngineAPI api)` | Creates a `PluginRegistry` bound to the given `EngineAPI`. | `api`: engine facade passed to plugin lifecycle hooks (must not be null) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(EnginePlugin plugin)` | Registers a plugin in disabled state. | `plugin`: plugin instance to register (must not be null; `EnginePlugin#id()` must be non-blank) | – | `IllegalStateException`: if a plugin with the same id is already registered<br>`IllegalArgumentException`: if the plugin id is blank |
| `boolean unregister(String id)` | Unregisters the plugin identified by `id`, disabling it first if currently enabled. | `id`: unique plugin identifier (must not be null or blank) | `true` if a plugin was removed, `false` if no plugin matched `id` | – |
| `void enable(String id)` | Enables the registered plugin with `id`, invoking `EnginePlugin#onEnable(EngineAPI)` if it was previously disabled. | `id`: unique plugin identifier (must not be null or blank) | – | `IllegalArgumentException`: if no plugin is registered with `id` |
| `void disable(String id)` | Disables the registered plugin with `id`, invoking `EnginePlugin#onDisable(EngineAPI)` if it was previously enabled. | `id`: unique plugin identifier (must not be null or blank) | – | `IllegalArgumentException`: if no plugin is registered with `id` |
| `boolean isEnabled(String id)` | Returns whether a plugin with `id` is currently registered and enabled. | `id`: unique plugin identifier (must not be null or blank) | `true` if registered and enabled | – |
| `Optional<EnginePlugin> findPlugin(String id)` | Looks up a registered plugin by its unique identifier. | `id`: unique plugin identifier (must not be null) | optional matching `EnginePlugin` | – |
| `List<EnginePlugin> listAll()` | Returns an unmodifiable snapshot of all registered plugins in registration order. | – | unmodifiable list of all registered plugins | – |
| `List<EnginePlugin> listEnabled()` | Returns an unmodifiable snapshot of all currently enabled plugins in registration order. | – | unmodifiable list of enabled plugins | – |

## `PluginTrustPolicy`

```text
final class PluginTrustPolicy
```

Signierte Plugin-Vertrauensstufen (`#2850`): bewertet die abgetrennten Ed25519-Signaturen (`<jar>.sig`, `PackageSignatureVerifier`) aller Modul-JARs eines Plugins und gibt gefährliche Capabilities nur ab einer Mindeststufe frei. Stufen: `TrustLevel#OFFICIAL_SIGNED`, wenn jedes JAR gegen den offiziellen Trust-Store gültig ist; `TrustLevel#COMMUNITY_SIGNED`, wenn jedes JAR mindestens gegen den Community-Trust-Store gültig ist; sonst `TrustLevel#UNSIGNED` (fehlende, abgelaufene oder ungültige Signatur). Standardregeln: `ffi.native` und `net.raw` erfordern `TrustLevel#OFFICIAL_SIGNED`; alle übrigen Capabilities sind auf jeder Stufe erlaubt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PluginTrustPolicy(PackageSignatureVerifier official, PackageSignatureVerifier community)` | Erzeugt eine Policy mit den Standardregeln (`ffi.native`, `net.raw` → offiziell signiert). | `official`: Prüfer mit den offiziellen Wurzelschlüsseln<br>`community`: Prüfer mit den Community-Wurzelschlüsseln oder `null` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PluginTrustPolicy require(PluginCapability capability, PluginTrustPolicy.TrustLevel minimum)` | Setzt die Mindeststufe für eine Capability. | `capability`: Capability<br>`minimum`: Mindeststufe | diese Policy | – |
| `PluginTrustPolicy.TrustLevel minimumLevel(PluginCapability capability)` | Mindeststufe einer Capability. | `capability`: Capability | Mindeststufe (`TrustLevel#UNSIGNED`, falls frei) | – |
| `PluginTrustPolicy.Decision evaluate(PluginModuleLayerLoader.Manifest manifest, Path pluginDir)` | Bewertet ein Plugin anhand seines Manifests und der Signaturen in `modules/`. | `manifest`: Plugin-Manifest<br>`pluginDir`: Plugin-Verzeichnis | Bewertung | `IOException`: wenn das Modulverzeichnis nicht lesbar ist |
| `PluginTrustPolicy.Decision enforce(PluginModuleLayerLoader.Manifest manifest, Path pluginDir)` | Bewertet ein Plugin und weist es bei Policy-Verletzungen ab. | `manifest`: Plugin-Manifest<br>`pluginDir`: Plugin-Verzeichnis | Bewertung eines zulässigen Plugins | `IOException`: wenn das Modulverzeichnis nicht lesbar ist<br>`PluginSecurityException`: bei der ersten Policy-Verletzung (Meldung nennt Stufe und Capability) |

## `PluginTrustPolicy.Decision`

```text
static final record PluginTrustPolicy.Decision
```

Bewertung eines Plugins.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `pluginId` | `String` | Plugin-Kennung |
| `level` | `PluginTrustPolicy.TrustLevel` | ermittelte Vertrauensstufe |
| `signers` | `List<String>` | Herausgeber je Modul-JAR (leer bei `TrustLevel#UNSIGNED`) |
| `violations` | `List<String>` | Policy-Verletzungen (leer = zulässig) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Decision(String pluginId, PluginTrustPolicy.TrustLevel level, List<String> signers, List<String> violations)` | Kopiert die Listen. | `pluginId`: Plugin-Kennung<br>`level`: Vertrauensstufe<br>`signers`: Herausgeber<br>`violations`: Verletzungen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean allowed()` | Ob das Plugin laut Policy geladen werden darf. | – | `true` ohne Verletzungen | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String pluginId()` | – | – | – | – |
| `PluginTrustPolicy.TrustLevel level()` | – | – | – | – |
| `List<String> signers()` | – | – | – | – |
| `List<String> violations()` | – | – | – | – |

## `PluginTrustPolicy.TrustLevel`

```text
static final enum PluginTrustPolicy.TrustLevel
```

Vertrauensstufe eines Plugins (aufsteigend geordnet).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNSIGNED` | Keine oder keine gültige Signatur. |
| `COMMUNITY_SIGNED` | Von einem Community-Herausgeber signiert. |
| `OFFICIAL_SIGNED` | Von einem offiziellen Herausgeber signiert. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PluginTrustPolicy.TrustLevel[] values()` | – | – | – | – |
| `static PluginTrustPolicy.TrustLevel valueOf(String name)` | – | `name` | – | – |

## `PortableBinaryReader`

```text
final class PortableBinaryReader
```

Liest Datensätze im portablen Binärformat von `PortableBinaryWriter` (`#5448`). Der Konstruktor prüft Kennung, Formatversion und CRC-32; Feldzugriffe prüfen die verbleibende Länge. Jeder Formatfehler wird als `SaveCorruptionException` gemeldet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PortableBinaryReader(byte[] data)` | Öffnet einen Datensatz und prüft Header und Prüfsumme. | `data`: vollständiges Byteabbild inklusive Trailer | `SaveCorruptionException`: bei falscher Kennung, unbekannter Formatversion, Kürzung oder CRC-Fehler |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int formatVersion()` | Liefert die Containerformat-Version. | – | Formatversion | – |
| `int schemaVersion()` | Liefert die Schemaversion der Nutzlast. | – | Schemaversion | – |
| `String schemaTag()` | Liefert die Schemakennung. | – | Tag | – |
| `int remaining()` | Liefert die noch ungelesenen Nutzlastbytes. | – | verbleibende Bytes vor dem Trailer | – |
| `int readU8()` | Liest ein vorzeichenloses Byte. | – | Wert `0..255` | `SaveCorruptionException`: bei Kürzung |
| `byte readI8()` | Liest ein vorzeichenbehaftetes Byte. | – | Wert | `SaveCorruptionException`: bei Kürzung |
| `boolean readBool()` | Liest einen Wahrheitswert. | – | Wert | `SaveCorruptionException`: bei Kürzung oder ungültigem Byte |
| `int readU16()` | Liest eine vorzeichenlose 16-Bit-Ganzzahl. | – | Wert `0..65535` | `SaveCorruptionException`: bei Kürzung |
| `short readI16()` | Liest eine vorzeichenbehaftete 16-Bit-Ganzzahl. | – | Wert | `SaveCorruptionException`: bei Kürzung |
| `long readU32()` | Liest eine vorzeichenlose 32-Bit-Ganzzahl. | – | Wert `0..4294967295` | `SaveCorruptionException`: bei Kürzung |
| `int readI32()` | Liest eine vorzeichenbehaftete 32-Bit-Ganzzahl. | – | Wert | `SaveCorruptionException`: bei Kürzung |
| `long readI64()` | Liest eine vorzeichenbehaftete 64-Bit-Ganzzahl. | – | Wert | `SaveCorruptionException`: bei Kürzung |
| `float readF32()` | Liest eine 32-Bit-Gleitkommazahl. | – | Wert | `SaveCorruptionException`: bei Kürzung |
| `double readF64()` | Liest eine 64-Bit-Gleitkommazahl. | – | Wert | `SaveCorruptionException`: bei Kürzung |
| `String readString()` | Liest eine UTF-8-Zeichenkette. | – | Zeichenkette | `SaveCorruptionException`: bei Kürzung |
| `byte[] readBytes()` | Liest ein längenpräfixiertes Bytefeld. | – | Bytes | `SaveCorruptionException`: bei Kürzung oder negativer Länge |

## `PortableBinaryWriter`

```text
final class PortableBinaryWriter
```

Portable Binärserialisierung für Spielstände und Caches (`#5448`). Das Layout ist unabhängig von Plattform, JVM und nativer Bytereihenfolge fest definiert: Header : "KPB1" (4 Byte ASCII) · u16 Formatversion · u16 Schemaversion · u16 Taglänge · Tag (UTF-8) Nutzlast: Felder in Schreibreihenfolge, jede Ganzzahl Little-Endian mit expliziter Breite Trailer: u32 CRC-32 (IEEE) über Header und Nutzlast Gleitkommazahlen werden als IEEE-754-Bitmuster geschrieben, `NaN` kanonisch (`Float#floatToIntBits(float)`/`Double#doubleToLongBits(double)`). Zeichenketten sind `u32 Länge + UTF-8`. Die Klasse nutzt bewusst weder `ByteBuffer` noch native Bytereihenfolge, Reflexion oder Dateisystem-APIs und kommt mit Java-8-Sprachmitteln aus, damit dieselbe Quelle unverändert auf x86\_64, ARM64 und in einem WebAssembly-Build (TeaVM) übersetzt werden kann. Gegenstück: `PortableBinaryReader`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAGIC` | `String` | `"KPB1"` | Magische Kennung am Dateianfang (`"KPB1"`). |
| `FORMAT_VERSION` | `int` | `1` | Version des Containerformats. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PortableBinaryWriter(String schemaTag, int schemaVersion)` | Beginnt einen neuen Datensatz und schreibt den Versions-Header. | `schemaTag`: frei wählbare Schemakennung (z. B. `"save"`), höchstens 65535 UTF-8-Byte<br>`schemaVersion`: Version des Nutzlast-Schemas (`0..65535`) | `IllegalArgumentException`: bei zu langem Tag oder ungültiger Schemaversion |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PortableBinaryWriter writeU8(int value)` | Schreibt ein vorzeichenloses Byte. | `value`: Wert `0..255` | dieser Writer | `IllegalArgumentException`: außerhalb des Wertebereichs |
| `PortableBinaryWriter writeI8(byte value)` | Schreibt ein vorzeichenbehaftetes Byte. | `value`: Wert | dieser Writer | – |
| `PortableBinaryWriter writeBool(boolean value)` | Schreibt einen Wahrheitswert als ein Byte (`0`/`1`). | `value`: Wert | dieser Writer | – |
| `PortableBinaryWriter writeU16(int value)` | Schreibt eine vorzeichenlose 16-Bit-Ganzzahl (Little-Endian). | `value`: Wert `0..65535` | dieser Writer | `IllegalArgumentException`: außerhalb des Wertebereichs |
| `PortableBinaryWriter writeI16(short value)` | Schreibt eine vorzeichenbehaftete 16-Bit-Ganzzahl (Little-Endian). | `value`: Wert | dieser Writer | – |
| `PortableBinaryWriter writeU32(long value)` | Schreibt eine vorzeichenlose 32-Bit-Ganzzahl (Little-Endian). | `value`: Wert `0..4294967295` | dieser Writer | `IllegalArgumentException`: außerhalb des Wertebereichs |
| `PortableBinaryWriter writeI32(int value)` | Schreibt eine vorzeichenbehaftete 32-Bit-Ganzzahl (Little-Endian, Zweierkomplement). | `value`: Wert | dieser Writer | – |
| `PortableBinaryWriter writeI64(long value)` | Schreibt eine vorzeichenbehaftete 64-Bit-Ganzzahl (Little-Endian, Zweierkomplement). | `value`: Wert | dieser Writer | – |
| `PortableBinaryWriter writeF32(float value)` | Schreibt eine 32-Bit-Gleitkommazahl als IEEE-754-Bitmuster (`NaN` kanonisch). | `value`: Wert | dieser Writer | – |
| `PortableBinaryWriter writeF64(double value)` | Schreibt eine 64-Bit-Gleitkommazahl als IEEE-754-Bitmuster (`NaN` kanonisch). | `value`: Wert | dieser Writer | – |
| `PortableBinaryWriter writeString(String value)` | Schreibt eine Zeichenkette als `u32 Bytelänge + UTF-8`. | `value`: Zeichenkette | dieser Writer | – |
| `PortableBinaryWriter writeBytes(byte[] value)` | Schreibt ein Bytefeld als `u32 Länge + Rohbytes`. | `value`: Bytes | dieser Writer | – |
| `int size()` | Liefert die aktuelle Größe aus Header und Nutzlast (ohne Trailer). | – | Anzahl geschriebener Bytes | – |
| `byte[] toByteArray()` | Schließt den Datensatz mit der CRC-32 ab und liefert das vollständige Byteabbild. Der Writer bleibt unverändert; weitere Felder können angehängt werden. | – | Header, Nutzlast und Trailer | – |

## `PortraitLayout`

```text
final record PortraitLayout
```

Geometrie des Hochformat-VN-Layouts (`#5592`) in logischen Koordinaten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `stage` | `Rect2f` | Bereich der Bühne am oberen Rand (Seitenverhältnis des Querformats) |
| `textbox` | `Rect2f` | Bereich der Textbox am unteren Rand |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PortraitLayout(Rect2f stage, Rect2f textbox)` | – | `stage`<br>`textbox` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PortraitLayout of(int landscapeWidth, int landscapeHeight)` | Berechnet das Layout zum Querformat-Canvas; der Hochformat-Canvas ist dessen Transponierte. | `landscapeWidth`: Breite des Querformat-Canvas<br>`landscapeHeight`: Höhe des Querformat-Canvas | Layout | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Rect2f stage()` | – | – | – | – |
| `Rect2f textbox()` | – | – | – | – |

## `PowerState`

```text
final class PowerState
```

Energiezustandsmodell (`#5445`). Wertet einen `Snapshot` (Netz-/Akkubetrieb, Energiesparmodus, Ladestand) aus und stellt Frame-Limit und Effektqualität ein: • Netzbetrieb ohne Energiesparmodus → Monitorrate, `EffectQuality#HIGH` • Netzbetrieb mit Energiesparmodus → `min(Monitorrate, 60)`, `EffectQuality#MEDIUM` • Akkubetrieb → `{@value #BATTERY_FRAME_LIMIT}` FPS, `EffectQuality#MEDIUM` • Akkubetrieb mit Energiesparmodus oder Ladestand ≤ `{@value #LOW_CHARGE_PERCENT}` % → `{@value #BATTERY_FRAME_LIMIT}` FPS, `EffectQuality#LOW` Änderungen werden an die Senken gemeldet, z. B. `FramePacer::setTargetFps`. Echte Erkennung liefert `systemProbe()` (macOS `pmset -g batt`/`pmset -g`, Linux `/sys/class/power_supply`); Tests speisen simulierte Zustände direkt über `update(Snapshot)` ein.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BATTERY_FRAME_LIMIT` | `int` | `30` | Frame-Limit im Akkubetrieb. |
| `LOW_CHARGE_PERCENT` | `int` | `20` | Ladestand, ab dem im Akkubetrieb die Effektqualität auf `EffectQuality#LOW` fällt. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PowerState(int monitorRefreshHz, IntConsumer frameLimitSink, Consumer<PowerState.EffectQuality> qualitySink)` | Erzeugt das Modell im Netzbetrieb und meldet den Startzustand sofort an die Senken. | `monitorRefreshHz`: Monitorrate (&gt; 0)<br>`frameLimitSink`: Senke für das Frame-Limit (z. B. `FramePacer::setTargetFps`)<br>`qualitySink`: Senke für die Effektqualität | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void update(PowerState.Snapshot next)` | Übernimmt einen neuen Zustand und meldet geänderte Werte an die Senken. | `next`: neuer Zustand | – | – |
| `void poll(PowerState.Probe probe)` | Liest den Zustand aus einer Probe und übernimmt ihn. | `probe`: Probe | – | – |
| `int frameLimit()` | Liefert das aktuelle Frame-Limit. | – | FPS-Limit | – |
| `PowerState.EffectQuality effectQuality()` | Liefert die aktuelle Effektqualität. | – | Qualität | – |
| `PowerState.Snapshot snapshot()` | Liefert den zuletzt übernommenen Zustand. | – | Zustand | – |
| `int monitorRefreshHz()` | Liefert die Monitorrate. | – | Hz | – |
| `static PowerState.Snapshot parsePmset(String batt, String settings)` | Wertet die Ausgaben von `pmset -g batt` und `pmset -g` (macOS) aus. | `batt`: Ausgabe von `pmset -g batt`<br>`settings`: Ausgabe von `pmset -g` (`lowpowermode 1` = Energiesparmodus), darf leer sein | Zustand | – |
| `static PowerState.Snapshot parseLinuxSysfs(Path powerSupplyDir)` | Wertet `/sys/class/power_supply` (Linux) aus: ein Netzteil mit `online=1` bedeutet Netzbetrieb, sonst Akkubetrieb, sobald eine Batterie existiert. | `powerSupplyDir`: Verzeichnis `/sys/class/power_supply` (oder Testkopie) | Zustand | `IOException`: bei Lesefehlern |
| `static PowerState.Probe systemProbe()` | Liefert eine Probe für das Host-System (macOS per `pmset`, Linux per sysfs, sonst `UNKNOWN`). Fehler beim Abfragen ergeben `PowerSource#UNKNOWN` statt einer Ausnahme. | – | Probe | – |

## `PowerState.EffectQuality`

```text
static final enum PowerState.EffectQuality
```

Effektqualitätsstufe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HIGH` | Volle Qualität. |
| `MEDIUM` | Reduzierte Partikel/Post-Effekte. |
| `LOW` | Minimal. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PowerState.EffectQuality[] values()` | – | – | – | – |
| `static PowerState.EffectQuality valueOf(String name)` | – | `name` | – | – |

## `PowerState.PowerSource`

```text
static final enum PowerState.PowerSource
```

Energiequelle.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AC` | Netzteil. |
| `BATTERY` | Akku. |
| `UNKNOWN` | Unbekannt (wird wie Netzbetrieb behandelt). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PowerState.PowerSource[] values()` | – | – | – | – |
| `static PowerState.PowerSource valueOf(String name)` | – | `name` | – | – |

## `PowerState.Probe`

```text
static interface PowerState.Probe
```

Quelle für Energiezustände.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PowerState.Snapshot sample()` | Liest den aktuellen Zustand. | – | Zustand | – |

## `PowerState.Snapshot`

```text
static final record PowerState.Snapshot
```

Gemessener Energiezustand.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `source` | `PowerState.PowerSource` | Energiequelle |
| `powerSaving` | `boolean` | ob der Energiesparmodus aktiv ist |
| `chargePercent` | `int` | Ladestand in Prozent (`-1` = unbekannt) |
| `charging` | `boolean` | ob der Akku gerade lädt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Snapshot(PowerState.PowerSource source, boolean powerSaving, int chargePercent, boolean charging)` | Validiert die Quelle. | `source`<br>`powerSaving`<br>`chargePercent`<br>`charging` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PowerState.Snapshot mains()` | Netzbetrieb ohne Energiesparmodus. | – | Zustand | – |
| `static PowerState.Snapshot battery(int chargePercent)` | Akkubetrieb. | `chargePercent`: Ladestand | Zustand | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `PowerState.PowerSource source()` | – | – | – | – |
| `boolean powerSaving()` | – | – | – | – |
| `int chargePercent()` | – | – | – | – |
| `boolean charging()` | – | – | – | – |

## `PrecisionQualifierInjector`

```text
final class PrecisionQualifierInjector
```

Präzisionsqualifizierer-Injektion für mobile GPUs (`#5482`). Arbeitet auf GLSL-ES-300-Quelltext (z. B. Ausgabe des `ShaderDialectTranslator`): • Ergänzt fehlende `precision`-Angaben: Fragment-Stufe `precision <default> float;` (Pflicht in ES) und `precision highp <sampler>;` für jeden benutzten Sampler-Typ (Standard wäre `lowp`, was Texturwerte auf 8 Bit begrenzt). • Markiert Varyings per Heuristik: Gleitkomma-Varyings mit Präzisionsbedarf (Koordinaten, Positionen, Distanzen, Verläufe; oder als Argument von `texture*`/`mix`/`smoothstep`/`step`) erhalten `highp`, reine Farb-/Alpha-Varyings `mediump`. Bereits qualifizierte Varyings bleiben unverändert. • Standard-Fließkommagenauigkeit der Fragment-Stufe: `mediump` (schnell auf Mali/Adreno), aber `highp`, sobald `gl_FragCoord` gelesen wird; Uniforms mit Namen wie `time`, `pos`, `offset`, `resolution` werden ebenfalls `highp` markiert.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PrecisionQualifierInjector.Result inject(String es300Source)` | Injiziert Präzisionsangaben. | `es300Source`: GLSL-ES-300-Quelltext mit `#version 300 es` | Ergebnis mit neuem Quelltext und den getroffenen Entscheidungen | `IllegalArgumentException`: wenn der Quelltext keine `#version 300 es`-Zeile enthält |

## `PrecisionQualifierInjector.Result`

```text
static final record PrecisionQualifierInjector.Result
```

Ergebnis der Injektion.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `source` | `String` | Quelltext mit injizierten Präzisionsangaben |
| `fragment` | `boolean` | `true` für Fragment-, `false` für Vertex-Shader |
| `defaultFloatPrecision` | `String` | ergänzte Standardpräzision für `float` (leer, wenn nichts ergänzt wurde) |
| `highpVaryings` | `List<String>` | als `highp` markierte Varyings |
| `mediumpVaryings` | `List<String>` | als `mediump` markierte Varyings |
| `highpUniforms` | `List<String>` | als `highp` markierte Uniforms |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(String source, boolean fragment, String defaultFloatPrecision, List<String> highpVaryings, List<String> mediumpVaryings, List<String> highpUniforms)` | Erzeugt unveränderliche Kopien der Listen. | `source`<br>`fragment`<br>`defaultFloatPrecision`<br>`highpVaryings`<br>`mediumpVaryings`<br>`highpUniforms` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String source()` | – | – | – | – |
| `boolean fragment()` | – | – | – | – |
| `String defaultFloatPrecision()` | – | – | – | – |
| `List<String> highpVaryings()` | – | – | – | – |
| `List<String> mediumpVaryings()` | – | – | – | – |
| `List<String> highpUniforms()` | – | – | – | – |

## `PredictiveNameInput`

```text
final class PredictiveNameInput
```

Namenseingabe per Controller mit acht Buchstabengruppen und Wortvorschlägen (`#2498`). L1 schaltet die Großschreibung um, R1 löscht, Y setzt ein Leerzeichen. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PredictiveNameInput(List<String> words)` | Erstellt die Eingabe. | `words`: Wortliste für Vorschläge, häufigste zuerst | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void pressGroup(int group)` | Wählt eine Buchstabengruppe (z. B. Stick-Richtung plus A). | `group`: 0 bis 7 | – | – |
| `static int groupOf(char letter)` | Liefert die Gruppe eines Buchstabens. | `letter`: Buchstabe A bis Z | Gruppe oder -1 | – |
| `List<String> suggestions()` | Liefert bis zu drei Wörter, die zu den bisherigen Gruppen passen. | – | Vorschläge | – |
| `void accept(int index)` | Übernimmt einen Vorschlag. | `index`: Position in `suggestions()` | – | – |
| `void dictate(String text)` | Diktat-Anbindung: übernimmt erkannten Text ohne Steuerzeichen. | `text`: erkannter Text | – | – |
| `void handleButton(int button)` | Schnelltasten. | `button`: GLFW-Gamepad-Taste | – | – |
| `String text()` | Liefert den Text. | – | fertiger Teil plus die ersten Buchstaben der offenen Gruppen | – |

## `PredictiveScanOrder`

```text
final class PredictiveScanOrder
```

Sortiert die Buchstaben fürs Switch-Scanning nach der Wahrscheinlichkeit nach dem vorigen Buchstaben (`#2546`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PredictiveScanOrder(List<String> words)` | Lernt Buchstabenfolgen aus einer Wortliste, z. B. den Texten des Spiels. | `words`: Wörter | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<Character> order(char previous)` | Liefert die Scan-Reihenfolge. | `previous`: zuletzt eingegebener Buchstabe | A bis Z, wahrscheinlichste zuerst, sonst alphabetisch | – |

## `PrefabLibrary`

```text
final class PrefabLibrary
```

Registry der `PrefabTemplate`s mit Auflösung der Variant-Inheritance (`#1705`). `put(PrefabTemplate)` prüft, dass die Basis existiert, dass die Vererbungskette nicht in einen Zyklus läuft und dass jedes Delta einen vorhandenen Knoten der aufgelösten Basis überschreibt. Eine Änderung eines Basiswerts wirkt beim nächsten `resolve(String)` auf alle Varianten und Instanzen, die diesen Wert nicht selbst überschrieben haben. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PrefabLibrary()` | Erzeugt eine leere Bibliothek. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void put(PrefabTemplate template)` | Legt ein Template an oder ersetzt es. | `template`: Template | – | `NullPointerException`: wenn `template` `null` ist<br>`IllegalArgumentException`: wenn die Basis fehlt, ein Zyklus entsteht oder ein Delta einen unbekannten Knoten betrifft |
| `PrefabTemplate get(String id)` | Liefert ein registriertes Template. | `id`: Template-ID | Template | `IllegalArgumentException`: wenn das Template unbekannt ist |
| `Map<String, Map<String, String>> resolve(String id)` | Löst ein Template über seine gesamte Vererbungskette auf. | `id`: Template-ID | Knotenname zu Eigenschaften (unveränderlich) | `IllegalArgumentException`: wenn das Template unbekannt ist |
| `Map<String, Map<String, String>> resolveInstance(String templateId, Map<String, Map<String, String>> instanceOverrides)` | Löst eine Instanz auf: zuerst das Template, danach die Instanz-Overrides (sie gewinnen). Ein Instanz-Override bleibt auch dann erhalten, wenn sein Wert dem späteren Basiswert entspricht, weil er als eigener Eintrag gespeichert wird. | `templateId`: Template-ID<br>`instanceOverrides`: Instanz-Deltas je Knotenname | Knotenname zu Eigenschaften (unveränderlich) | `IllegalArgumentException`: wenn das Template unbekannt ist oder ein Delta einen unbekannten Knoten betrifft |

## `PrefabTemplate`

```text
final record PrefabTemplate
```

Vererbbares 3D-Raumgruppen-Template mit Property-Deltas (`#1705`). Ein Template ist entweder eine Basis (mit `Node`-Liste, z. B. Laterne, Punktlicht, Partikel und Collider) oder eine Variante (`baseId()` gesetzt). Eine Variante enthält keine eigenen Knoten, sondern nur `overrides()`: Eigenschaftswerte je Knotenname, die den geerbten Wert der Basis überschreiben. Die Auflösung läuft über `PrefabLibrary#resolve(String)`. Ein explizit gesetzter Wert bleibt auch dann erhalten, wenn er zufällig dem Basiswert entspricht, weil er als Eintrag im Delta-Map steht.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutige Template-ID |
| `baseId` | `String` | ID des Basis-Templates oder `null` für eine Basis |
| `nodes` | `List<PrefabTemplate.Node>` | Knoten einer Basis (leer bei Varianten) |
| `overrides` | `Map<String, Map<String, String>>` | Eigenschafts-Deltas je Knotenname (nur bei Varianten sinnvoll) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PrefabTemplate(String id, String baseId, List<PrefabTemplate.Node> nodes, Map<String, Map<String, String>> overrides)` | Kopiert alle Listen und Maps unveränderlich. | `id`: Template-ID<br>`baseId`: Basis-ID oder `null`<br>`nodes`: Knoten<br>`overrides`: Deltas je Knotenname | `NullPointerException`: wenn `id`, `nodes` oder `overrides` `null` sind |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PrefabTemplate base(String id, List<PrefabTemplate.Node> nodes)` | Erzeugt eine Basis-Vorlage ohne Vererbung. | `id`: Template-ID<br>`nodes`: Knoten | neue Basis | – |
| `static PrefabTemplate variant(String id, String baseId, Map<String, Map<String, String>> overrides)` | Erzeugt eine Variante mit Property-Deltas. | `id`: Template-ID<br>`baseId`: ID der Basis oder der Eltern-Variante<br>`overrides`: Deltas je Knotenname | neue Variante | – |
| `String toJson()` | Serialisiert das Template als JSON. | – | JSON-Text | – |
| `static PrefabTemplate fromJson(String json)` | Liest ein Template aus JSON. | `json`: JSON-Text | Template | `IllegalArgumentException`: wenn der Text kein gültiges Template beschreibt |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String baseId()` | – | – | – | – |
| `List<PrefabTemplate.Node> nodes()` | – | – | – | – |
| `Map<String, Map<String, String>> overrides()` | – | – | – | – |

## `PrefabTemplate.Node`

```text
static final record PrefabTemplate.Node
```

Ein Knoten des Templates mit seinen Eigenschaften (z. B. `color`, `intensity`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | eindeutiger Knotenname innerhalb des Templates |
| `properties` | `Map<String, String>` | Eigenschaften als Text |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Node(String name, Map<String, String> properties)` | Kopiert die Eigenschaften unveränderlich. | `name`: Knotenname<br>`properties`: Eigenschaften | `NullPointerException`: wenn ein Argument `null` ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `Map<String, String> properties()` | – | – | – | – |

## `PrivacyFilter`

```text
final class PrivacyFilter
```

Maskiert private Angaben in Log- und Fenstertexten während einer Studio-Übertragung (`#1385`). Ersetzt absolute Home-Verzeichnisse durch `<workspace>` (macOS, Linux und Windows), Werte hinter `token`, `secret`, `password` oder `api_key` durch `<redacted>` und `@spoiler`-Markierungen durch `<spoiler>`. Der Filter ist abschaltbar; ausgeschaltet gibt `apply` den Originaltext unverändert zurück.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `WORKSPACE` | `String` | `"<workspace>"` | Ersatz für das Home-Verzeichnis. |
| `REDACTED` | `String` | `"<redacted>"` | Ersatz für geheime Werte. |
| `SPOILER` | `String` | `"<spoiler>"` | Ersatz für `@spoiler`-Labels. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PrivacyFilter(String homeDirectory)` | Erzeugt einen ausgeschalteten Filter für das angegebene Home-Verzeichnis. | `homeDirectory`: exakter Home-Pfad, der zusätzlich ersetzt wird; `null` oder leer für keinen | – |
| `PrivacyFilter()` | Erzeugt einen ausgeschalteten Filter für das Home-Verzeichnis des Benutzers. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setEnabled(boolean on)` | Schaltet den Filter ein oder aus. | `on`: `true` zum Maskieren | – | – |
| `boolean isEnabled()` | Liefert, ob der Filter maskiert. | – | `true` wenn aktiv | – |
| `String apply(String text)` | Maskiert einen Text, wenn der Filter aktiv ist. | `text`: Originaltext, `null` bleibt `null` | maskierter oder unveränderter Text | – |

## `ProceduralHapticSynth`

```text
final class ProceduralHapticSynth
```

Erzeugt Vibrations-Texturen für zwei Motoren aus LFO, Hüllkurve und Rauschen ohne Audiodateien (`#2528`). Gleicher Seed und gleiche Zeit ergeben immer dieselben Werte.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProceduralHapticSynth(long seed)` | Erzeugt die Instanz. | `seed`: Startwert des Rauschens | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void sample(ProceduralHapticSynth.Texture texture, double timeSeconds, float gain, float[] out)` | Berechnet die Motorstärken. | `texture`: Textur<br>`timeSeconds`: Zeit seit Beginn<br>`gain`: Stärke in `[0, 1]`<br>`out`: Ziel `[lowFreq, highFreq]`, Werte in `[0, 1]` | – | – |

## `ProceduralHapticSynth.Texture`

```text
static final enum ProceduralHapticSynth.Texture
```

Fertige Texturen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RAIN` | Prasselnder Regen. |
| `HEARTBEAT` | Herzschlag mit Doppelpuls. |
| `ENGINE` | Motorendröhnen. |
| `GRAVEL` | Schritte auf Kies. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ProceduralHapticSynth.Texture[] values()` | – | – | – | – |
| `static ProceduralHapticSynth.Texture valueOf(String name)` | – | `name` | – | – |

## `ProjectDescriptor`

```text
final class ProjectDescriptor
```

Gson-serializable metadata descriptor persisted as `project.vjava.json` in the root of every KAGAYAKI visual novel project.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FILE_NAME` | `String` | `"project.vjava.json"` | Standard file name of the project descriptor within a project directory. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProjectDescriptor()` | Creates a descriptor initialized with default settings (used by Gson during deserialization). | – | – |
| `ProjectDescriptor(String title, String version, String author, String renderMode, int logicalWidth, int logicalHeight, String entryLabel, String defaultLanguage, String dialogueMode, String windowTitle, String iconPath)` | Creates a fully specified `ProjectDescriptor`. | `title`: project title<br>`version`: semantic version string<br>`author`: author or studio name<br>`renderMode`: render mode (`"2D"` or `"3D"`)<br>`logicalWidth`: logical canvas width<br>`logicalHeight`: logical canvas height<br>`entryLabel`: initial `.vjava` label name<br>`defaultLanguage`: default translation language code<br>`dialogueMode`: default dialogue presentation mode (`"ADV"`, `"NVL"`, or `"BUBBLE"`)<br>`windowTitle`: window title override<br>`iconPath`: relative path to window icon asset | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ProjectDescriptor createDefault(String title)` | Creates a default `ProjectDescriptor` for a newly created project. | `title`: project title (falls back to `"Untitled KAGAYAKI Project"` if null or blank) | initialized project descriptor | – |
| `static ProjectDescriptor load(Path projectDir)` | Loads and validates `project.vjava.json` from the specified project directory. | `projectDir`: root directory containing `project.vjava.json` | deserialized and normalized `ProjectDescriptor` | `IOException`: if the file does not exist, cannot be read, or contains invalid JSON |
| `static ProjectDescriptor parseJson(String json)` | Deserializes and normalizes a `ProjectDescriptor` from a UTF-8 JSON string. | `json`: JSON representation of `project.vjava.json` | parsed and normalized `ProjectDescriptor` | `IOException`: if `json` is empty, oversized, too deeply nested, or malformed |
| `static void save(Path projectDir, ProjectDescriptor descriptor)` | Saves the specified `ProjectDescriptor` as formatted JSON to `projectDir/project.vjava.json`. | `projectDir`: root directory of the project<br>`descriptor`: descriptor instance to serialize | – | `IOException`: if creating directories or writing the file fails |
| `void normalizeDefaults()` | Ensures all optional or invalid fields fall back to safe project defaults. | – | – | – |
| `String getTitle()` | Returns the project title. | – | project title | – |
| `void setTitle(String title)` | Sets the project title. | `title`: project title | – | – |
| `String getVersion()` | Returns the project version string. | – | project version | – |
| `void setVersion(String version)` | Sets the project version string. | `version`: project version | – | – |
| `String getAuthor()` | Returns the project author name. | – | author name | – |
| `void setAuthor(String author)` | Sets the project author name. | `author`: author name | – | – |
| `String getRenderMode()` | Returns the configured render mode (`"2D"` or `"3D"`). | – | render mode string | – |
| `void setRenderMode(String renderMode)` | Sets the render mode (`"2D"` or `"3D"`). | `renderMode`: render mode string | – | – |
| `int getLogicalWidth()` | Returns the logical canvas width. | – | logical width in pixels | – |
| `void setLogicalWidth(int logicalWidth)` | Sets the logical canvas width. | `logicalWidth`: logical width in pixels | – | – |
| `int getLogicalHeight()` | Returns the logical canvas height. | – | logical height in pixels | – |
| `void setLogicalHeight(int logicalHeight)` | Sets the logical canvas height. | `logicalHeight`: logical height in pixels | – | – |
| `String getEntryLabel()` | Returns the initial entry label in `.vjava` scripts. | – | entry label name | – |
| `void setEntryLabel(String entryLabel)` | Sets the initial entry label in `.vjava` scripts. | `entryLabel`: entry label name | – | – |
| `String getDefaultLanguage()` | Returns the default language identifier. | – | default language | – |
| `void setDefaultLanguage(String defaultLanguage)` | Sets the default language identifier. | `defaultLanguage`: default language | – | – |
| `String getDialogueMode()` | Returns the default dialogue presentation mode (`"ADV"`, `"NVL"`, or `"BUBBLE"`). | – | dialogue mode | – |
| `void setDialogueMode(String dialogueMode)` | Sets the default dialogue presentation mode. | `dialogueMode`: dialogue mode | – | – |
| `String getWindowTitle()` | Returns the game window title. | – | window title | – |
| `void setWindowTitle(String windowTitle)` | Sets the game window title. | `windowTitle`: window title | – | – |
| `String getIconPath()` | Returns the relative path to the window icon image. | – | icon asset path | – |
| `void setIconPath(String iconPath)` | Sets the relative path to the window icon image. | `iconPath`: icon asset path | – | – |
| `String getVpakEncryptionKey()` | Returns the optional encryption key used for AES-CTR `.vpak` packaging. | – | encryption key string (empty when unencrypted) | – |
| `void setVpakEncryptionKey(String vpakEncryptionKey)` | Sets the optional encryption key used when exporting encrypted `.vpak` archives. | `vpakEncryptionKey`: encryption key string (empty or `null` to disable encryption) | – | – |
| `String getAccentColorHex()` | Returns optional project UI accent color hex override (`#0409`). | – | custom accent hex string or empty when default Dark Slate accent applies | – |
| `void setAccentColorHex(String accentColorHex)` | Sets optional project UI accent color hex override (`#0409`). | `accentColorHex`: hex color string (empty or null restores default) | – | – |
| `boolean isUseCustomMainMenuScreen()` | Returns whether a custom `.vjava` screen (such as `template_main_menu`) takes precedence over the built-in Dark Slate main menu (`#0341`). | – | `true` when custom `.vjava` main menu screen leads | – |
| `void setUseCustomMainMenuScreen(boolean useCustomMainMenuScreen)` | Sets whether a custom `.vjava` screen takes precedence over the built-in Dark Slate main menu (`#0341`). | `useCustomMainMenuScreen`: `true` to use custom `.vjava` main menu | – | – |
| `String getCustomMainMenuScreenName()` | Returns the custom `.vjava` main menu screen identifier (`"template_main_menu"` by default) used when `isUseCustomMainMenuScreen()` is `true` (`#0341`). | – | custom main menu screen name | – |
| `void setCustomMainMenuScreenName(String customMainMenuScreenName)` | Sets the custom `.vjava` main menu screen identifier (`#0341`). | `customMainMenuScreenName`: screen identifier (null/blank resets to `"template_main_menu"`) | – | – |
| `boolean equals(Object obj)` | – | `obj` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |
| `boolean isJavaFullAccess()` | Ob eigene `.java`-Dateien ohne Sperre laufen duerfen (`"java": {"fullAccess": true}`). | – | ob die Sperre aufgehoben ist | – |
| `void setJavaFullAccess(boolean fullAccess)` | Setzt die Freischaltung fuer eigene Java-Klassen. | `fullAccess`: ob die Sperre aufgehoben ist | – | – |

## `ProjectResourceAudit`

```text
final class ProjectResourceAudit
```

Abhängigkeitsgraph und Audit verwaister Ressourcen vor Release-Builds (`#1789`). Wurzeln sind alle `.vjava`-Skripte sowie alle übrigen Textdateien außerhalb von `assets/` (z. B. `project.vjava.json`). Von dort wird rekursiv allen Zeichenketten gefolgt, die als Datei im Projekt existieren: relativ zum Projektwurzelverzeichnis oder zum Verzeichnis der referenzierenden Datei. Jede Datei unter `assets/`, die so nicht erreicht wird, gilt als verwaist. Die CLI `run(String[], PrintStream, PrintStream)` liefert Exit-Code `0` bei einem sauberen Projekt, `1` bei verwaisten Assets (Liste der Pfade auf der Standardausgabe) und `2` bei Ein-/Ausgabefehlern. Binärdateien wie `.glb` werden nicht geparst, nur als erreichbar oder verwaist gewertet.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `EXIT_CLEAN` | `int` | `0` | Exit-Code: kein verwaistes Asset. |
| `EXIT_ORPHANS` | `int` | `1` | Exit-Code: mindestens ein verwaistes Asset gefunden. |
| `EXIT_ERROR` | `int` | `2` | Exit-Code: Ein-/Ausgabe- oder Aufrufefehler. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ProjectResourceAudit.Report analyze(Path projectRoot)` | Analysiert ein Projektverzeichnis. | `projectRoot`: Projektwurzel | Audit-Bericht | `IOException`: bei Lesefehlern |
| `static int run(String[] args, PrintStream out, PrintStream err)` | Führt die CLI aus. | `args`: optional Projektverzeichnis (Standard: aktuelles Verzeichnis)<br>`out`: Standardausgabe für die Liste verwaister Pfade<br>`err`: Fehlerausgabe | Exit-Code `EXIT_CLEAN`, `EXIT_ORPHANS` oder `EXIT_ERROR` | – |
| `static void main(String[] args)` | Einstiegspunkt der CLI; beendet die JVM mit dem Exit-Code aus `run(String[], PrintStream, PrintStream)`. | `args`: Projektverzeichnis (optional) | – | – |

## `ProjectResourceAudit.Report`

```text
static final record ProjectResourceAudit.Report
```

Ergebnis einer Audit-Analyse.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `assetCount` | `int` | Anzahl der Dateien unter `assets/` |
| `reachableCount` | `int` | Anzahl der davon erreichbaren Dateien |
| `orphans` | `List<String>` | verwaiste Asset-Pfade relativ zur Projektwurzel, sortiert, mit `/` als Trenner |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(int assetCount, int reachableCount, List<String> orphans)` | Erstellt einen unveränderlichen Bericht. | `assetCount`: Anzahl der Assets<br>`reachableCount`: Anzahl der erreichbaren Assets<br>`orphans`: verwaiste Pfade | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isClean()` | Gibt an, ob kein Asset verwaist ist. | – | `true` bei leerer Orphan-Liste | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int assetCount()` | – | – | – | – |
| `int reachableCount()` | – | – | – | – |
| `List<String> orphans()` | – | – | – | – |

## `PropertyCheck`

```text
final class PropertyCheck
```

Minimales, abhängigkeitsfreies Property-Based-Testing (`#3228`): seed-basierte Generatoren mit wachsender Größe und `forAll(long, int, Gen, Predicate)`, das bei einem Fehlschlag Seed, Versuch und Gegenbeispiel meldet (reproduzierbar mit demselben Seed). Ersetzt `jqwik`, ohne eine Bibliothek einzubinden; Shrinking erfolgt nur über die Größe (frühe Versuche sind klein).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static <T> int forAll(long seed, int tries, PropertyCheck.Gen<T> gen, Predicate<? super T> property)` | Prüft eine Eigenschaft für `tries` erzeugte Werte; die Größe wächst linear von 0 bis `100`. | `seed`: Seed<br>`tries`: Anzahl Versuche (&gt; 0)<br>`gen`: Generator<br>`property`: Eigenschaft (`false` oder Ausnahme = verletzt) | Anzahl bestandener Versuche (`== tries`) | `PropertyFailure`: beim ersten Gegenbeispiel |
| `static PropertyCheck.Gen<Integer> ints(int min, int max)` | Ganzzahlen inkl. Randwerte. | `min`: Minimum (inklusive)<br>`max`: Maximum (inklusive) | Generator | – |
| `static PropertyCheck.Gen<Long> longs()` | Beliebige `long`s mit Randwerten. | – | Generator | – |
| `static PropertyCheck.Gen<Double> finiteDoubles()` | Endliche `double`s inkl. `-0.0`, Subnormalen und Extremwerten. | – | Generator | – |
| `static PropertyCheck.Gen<Boolean> booleans()` | Wahrheitswerte. | – | Generator | – |
| `static PropertyCheck.Gen<String> strings()` | Unicode-Zeichenketten (ASCII, Umlaute, Steuerzeichen, CJK, Emoji als Surrogatpaare) mit Länge bis `size`. | – | Generator | – |
| `static <T> PropertyCheck.Gen<List<T>> listOf(PropertyCheck.Gen<? extends T> element, int maxLength)` | Listen mit Länge bis `min(size, maxLength)`. | `element`: Elementgenerator<br>`maxLength`: Maximallänge | Generator | – |
| `static <K, V> PropertyCheck.Gen<Map<K, V>> mapOf(PropertyCheck.Gen<? extends K> key, PropertyCheck.Gen<? extends V> value, int maxEntries)` | Maps mit eindeutigen Schlüsseln und Größe bis `min(size, maxEntries)`. | `key`: Schlüsselgenerator<br>`value`: Wertgenerator<br>`maxEntries`: Maximalgröße | Generator (Einfügereihenfolge bleibt erhalten) | – |
| `static <T> PropertyCheck.Gen<T> oneOf(PropertyCheck.Gen<? extends T>... gens)` | Wählt gleichverteilt einen der Generatoren. | `gens`: Generatoren | Generator | – |
| `static <T> PropertyCheck.Gen<T> nullable(PropertyCheck.Gen<T> gen, int oneIn)` | Generator, der mit Wahrscheinlichkeit 1/`oneIn` `null` liefert. | `gen`: Generator<br>`oneIn`: Kehrwert der `null`-Wahrscheinlichkeit | Generator | – |

## `PropertyCheck.Gen`

```text
static interface PropertyCheck.Gen<T>
```

Generator für Werte vom Typ `T`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `T generate(SplittableRandom random, int size)` | Erzeugt einen Wert. | `random`: Zufallsquelle (deterministisch aus dem Seed)<br>`size`: aktuelle Größe (`0..maxSize`), steuert Länge und Tiefe | Wert | – |
| `<R> PropertyCheck.Gen<R> map(Function<? super T, ? extends R> mapper)` | Bildet erzeugte Werte ab. | `mapper`: Abbildung | abgeleiteter Generator | – |

## `PropertyCheck.PropertyFailure`

```text
static final class PropertyCheck.PropertyFailure extends AssertionError
```

Gegenbeispiel einer verletzten Eigenschaft.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PropertyFailure(long seed, int attempt, Object counterexample, Throwable cause)` | Erzeugt den Fehler. | `seed`: Seed des Laufs<br>`attempt`: Versuch (0-basiert)<br>`counterexample`: Gegenbeispiel<br>`cause`: Ausnahme der Eigenschaft oder `null` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long seed()` | Seed zum Reproduzieren. | – | Seed | – |
| `int attempt()` | Fehlgeschlagener Versuch. | – | Versuch (0-basiert) | – |
| `Object counterexample()` | Gegenbeispiel. | – | Wert | – |

## `PropertyShrinker`

```text
final class PropertyShrinker
```

Schrumpft Gegenbeispiele von Listen-Eigenschaften (`#1163`), die `PropertyCheck` erzeugt hat.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static <T> List<T> shrinkList(List<T> failing, Predicate<? super List<T>> holds)` | Entfernt einzelne Elemente, solange die Eigenschaft weiterhin verletzt ist. Das Ergebnis ist lokal minimal: das Entfernen eines beliebigen Elements macht die Eigenschaft wieder wahr. | `failing`: Gegenbeispiel, für das `holds` `false` liefert<br>`holds`: Eigenschaft; `true` bedeutet erfüllt | kleinstes lokal minimales, weiterhin verletzendes Gegenbeispiel | – |

## `QteAssist`

```text
final enum QteAssist
```

Barrierefreiheits-Regler für Quick-Time-Events (`#2478`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NORMAL` | Normales Zeitlimit. |
| `HALF_SPEED` | Halbes Tempo. |
| `QUARTER_SPEED` | Viertel-Tempo. |
| `AUTO_PASS` | Kein Fehlschlag: bei Zeitablauf gilt das Ereignis als bestanden. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static QteAssist[] values()` | – | – | – | – |
| `static QteAssist valueOf(String name)` | – | `name` | – | – |
| `double timeLimit(double seconds)` | Liefert das wirksame Zeitlimit. | `seconds`: Limit des Spiels | gedehntes Limit | – |
| `boolean passesOnTimeout()` | Gibt an, ob der Zeitablauf trotzdem als Erfolg zählt. | – | `true` nur bei `AUTO_PASS` | – |

## `QualityPreset`

```text
final record QualityPreset
```

Automatische Qualitätsvoreinstellung (`#5541`): Auflösung, Partikeldichte und Nachbearbeitung als Startwerte je `DeviceTierClassifier.Tier`. Der Spieler kann jeden Wert mit `withOverrides(Double, Integer, Boolean)` überschreiben; nicht gesetzte Werte bleiben erhalten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `resolutionScale` | `double` | Anteil der Fensterauflösung für die Szenen-Pässe, `0.25..1.0` |
| `particleDensityPercent` | `int` | Anteil der maximalen Partikelzahl in Prozent, `0..100` |
| `postProcessing` | `boolean` | `true`, wenn die Nachbearbeitung läuft |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QualityPreset(double resolutionScale, int particleDensityPercent, boolean postProcessing)` | Prüft die Wertebereiche. | `resolutionScale`<br>`particleDensityPercent`<br>`postProcessing` | `IllegalArgumentException`: bei Auflösung außerhalb von `0.25..1.0` oder Dichte außerhalb von `0..100` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static QualityPreset forTier(DeviceTierClassifier.Tier tier)` | Liefert die Startwerte einer Geräteklasse. | `tier`: Leistungsklasse | Voreinstellung | – |
| `int particleCount(int maxParticles)` | Liefert die Partikelobergrenze, die diese Voreinstellung bei gegebenem Maximum zulässt. | `maxParticles`: Partikelzahl bei 100 % Dichte | gerundete Partikelzahl, mindestens `0` | – |
| `QualityPreset withOverrides(Double scale, Integer densityPct, Boolean postProcess)` | Liefert eine Kopie mit den gesetzten Überschreibungen; `null` lässt den Startwert stehen. | `scale`: neue Auflösung oder `null`<br>`densityPct`: neue Partikeldichte in Prozent oder `null`<br>`postProcess`: neue Nachbearbeitung oder `null` | überschriebene Voreinstellung | `IllegalArgumentException`: bei ungültigen Werten (siehe Konstruktor) |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double resolutionScale()` | – | – | – | – |
| `int particleDensityPercent()` | – | – | – | – |
| `boolean postProcessing()` | – | – | – | – |

## `QuickTurn`

```text
final class QuickTurn
```

180°-Drehung mit abbremsender Kurve in genau 180 ms (`#2580`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QuickTurn()` | Erzeugt den Zustand ohne laufende Drehung. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void trigger(float yawDegrees)` | Startet die Drehung, wenn keine läuft. | `yawDegrees`: aktueller Yaw | – | – |
| `boolean isTurning()` | Liefert den Drehzustand. | – | ob gedreht wird | – |
| `float update(float yawDegrees, double dtSeconds)` | Rechnet die Drehung weiter. | `yawDegrees`: aktueller Yaw, falls nicht gedreht wird<br>`dtSeconds`: Tick-Dauer | neuer Yaw | – |

## `RadixSorter`

```text
final class RadixSorter
```

Stabiler LSD-Radix-Sort für vorzeichenlose 64-Bit-Schlüssel mit Nutzlast (`#1751`). Die Sortierung läuft über acht Byte-Pässe, niederwertigstes Byte zuerst, und ist damit unsigniert aufsteigend (`Long#compareUnsigned(long, long)`). Pässe, bei denen alle Schlüssel dasselbe Byte haben, werden übersprungen. Alle Puffer werden im Konstruktor angelegt, `sort(long[], int[], int)` allokiert nichts. Nicht thread-sicher; eine Instanz pro Render-Thread.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RadixSorter(int capacity)` | Erzeugt einen Sorter mit vorallokierten Puffern. | `capacity`: größte Anzahl Schlüssel, die `sort(long[], int[], int)` verarbeitet | `IllegalArgumentException`: wenn `capacity` negativ ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void sort(long[] keys, int[] payload, int count)` | Sortiert die ersten `count` Schlüssel aufsteigend (unsigniert) und ordnet die Nutzlast mit. | `keys`: Schlüssel, werden in place sortiert<br>`payload`: Nutzlast je Schlüssel, wird mitsortiert<br>`count`: Anzahl zu sortierender Einträge | – | `NullPointerException`: wenn ein Array `null` ist<br>`IllegalArgumentException`: wenn `count` außerhalb der Arrays oder der Kapazität liegt |

## `RemoteStickPredictor`

```text
final class RemoteStickPredictor
```

Überbrückt fehlende Stick-Pakete eines Mitspielers (`#2531`) durch Fortschreiben von Tempo und Krümmung der letzten drei Proben. Vorhandene Pakete werden unverändert übernommen, es entsteht also keine Verzögerung.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RemoteStickPredictor()` | Erzeugt einen leeren Vorhersager. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void receive(long tick, float x, float y)` | Nimmt ein empfangenes Paket auf; veraltete Pakete werden ignoriert. | `tick`: Spiel-Tick<br>`x`: Stick X<br>`y`: Stick Y | – | – |
| `Vector2f predict(long tick)` | Liefert: geschätzte Stellung, auf den Einheitskreis begrenzt. | `tick`: gewünschter Tick nach dem letzten Paket | geschätzte Stellung, auf den Einheitskreis begrenzt | – |

## `RenderBackendSwitcher`

```text
final class RenderBackendSwitcher
```

Wechselt das `RenderDevice` einer laufenden Szene ohne Neustart (`#5613`, Prototyp). Alle über den Umschalter erzeugten Targets werden auf dem neuen Gerät neu aufgebaut und ihr Inhalt übernommen. Der Szenenzustand selbst liegt außerhalb des Geräts und bleibt unberührt. Ein Vulkan-Backend gibt es noch nicht.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RenderBackendSwitcher(RenderDevice initial, Consumer<RenderDevice> release)` | Erzeugt den Umschalter. | `initial`: erstes Gerät<br>`release`: gibt die nativen Ressourcen eines abgelösten Geräts frei | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `RenderDevice device()` | Aktives Gerät. | – | Gerät | – |
| `void createTarget(String name, int width, int height, RenderTargetFormat format)` | Legt ein benanntes Target an. | `name`: Name<br>`width`: Breite<br>`height`: Höhe<br>`format`: Format | – | – |
| `RenderTarget target(String name)` | Liefert das aktuelle Target; nach einem Wechsel ist es ein neues Objekt. | `name`: Name | Target | `IllegalArgumentException`: bei unbekanntem Namen |
| `void submit(String name, RenderCommandBuffer commands)` | Führt Befehle auf einem benannten Target aus. | `name`: Target<br>`commands`: Befehle | – | – |
| `void switchTo(Supplier<? extends RenderDevice> factory)` | Wechselt das Gerät. Scheitert der Aufbau, bleibt das alte Gerät unverändert aktiv. | `factory`: erzeugt das neue Gerät | – | – |

## `RenderBlendMode`

```text
final enum RenderBlendMode
```

Mischmodus für Zeichenbefehle eines `RenderCommandBuffer` (`#5423`). Alle Farben gelten als vormultipliziert (Premultiplied Alpha), passend zu `RenderPipeline2D`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `REPLACE` | Quelle ersetzt das Ziel. |
| `PREMULTIPLIED_ALPHA` | `dst = src + dst · (1 − srcA)`. |
| `ADDITIVE` | `dst = src + dst`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RenderBlendMode[] values()` | – | – | – | – |
| `static RenderBlendMode valueOf(String name)` | – | `name` | – | – |

## `RenderBudgetProfile`

```text
final enum RenderBudgetProfile
```

Gebündelte Render-Budgets für Zielgerätklassen (`#1791`): Cluster-Gitter, Volumetric-Samples, Shadow-Cascades, LOD-Bias und Auflösungsfaktor der Render-Pässe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HANDHELD` | Mobile bzw. Handheld-Geräte: kleinste Budgets, stärkerer LOD-Bias. |
| `LAPTOP` | Notebooks: mittlere Budgets. |
| `DESKTOP_ULTRA` | Leistungsstarke Desktop-Systeme: volle Budgets ohne LOD-Bias. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RenderBudgetProfile[] values()` | – | – | – | – |
| `static RenderBudgetProfile valueOf(String name)` | – | `name` | – | – |
| `int clusterTilesX()` | Anzahl Cluster-Kacheln in X-Richtung. | – | Kacheln X | – |
| `int clusterTilesY()` | Anzahl Cluster-Kacheln in Y-Richtung. | – | Kacheln Y | – |
| `int clusterDepthSlices()` | Anzahl Tiefenscheiben der Cluster. | – | Tiefenscheiben | – |
| `int volumetricSamples()` | Stichprobenanzahl für Volumetric-Fog bzw. Volumetric-Licht. | – | Samples je Strahl | – |
| `int shadowCascades()` | Anzahl der Schatten-Cascades. | – | Cascades | – |
| `float lodBias()` | LOD-Verschiebung; positive Werte wählen gröbere Detailstufen. | – | LOD-Bias | – |
| `double passResolutionScale()` | Faktor, mit dem die Auflösung aller Render-Pässe relativ zur Basisauflösung skaliert wird. | – | Auflösungsfaktor im Bereich (0, 1\] | – |

## `RenderBudgetSwitcher`

```text
final class RenderBudgetSwitcher implements AutoCloseable
```

Wendet ein `RenderBudgetProfile` auf alle Render-Pass-Ziele gebündelt an (`#1791`). Ein Wechsel erzeugt zuerst alle geänderten Ziele neu und gibt danach nur die ersetzten Ziele frei. Schlägt die Erzeugung fehl, wird das bisherige Profil mit seinen Zielen beibehalten und die bereits neu erzeugten Ziele werden wieder freigegeben. Ziele, deren Größe sich nicht ändert, bleiben unverändert erhalten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RenderBudgetSwitcher(List<RenderBudgetSwitcher.PassTarget> passes, RenderBudgetSwitcher.TargetAllocator allocator, RenderBudgetProfile initial)` | Erzeugt alle Ziele für das Startprofil. | `passes`: Render-Pass-Ziele<br>`allocator`: Ressourcen-Allokator<br>`initial`: Startprofil | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int apply(RenderBudgetProfile profile)` | Wendet ein Profil an. Geänderte Ziele werden neu erzeugt, unveränderte bleiben bestehen. | `profile`: Zielprofil | Anzahl der neu erzeugten Ziele | `IllegalStateException`: wenn die Erzeugung eines Ziels fehlschlägt; das bisherige Profil bleibt aktiv |
| `RenderBudgetProfile active()` | Liefert das aktive Profil. | – | aktives Profil | – |
| `int[] sizeOf(String pass)` | Liefert die aktuelle Größe eines Pass-Ziels. | `pass`: Pass-Name | Breite und Höhe in Pixeln, oder `null` bei unbekanntem Pass | – |
| `void close()` | Gibt alle aktiven Ziele frei. | – | – | – |

## `RenderBudgetSwitcher.PassTarget`

```text
static final record RenderBudgetSwitcher.PassTarget
```

Render-Pass-Ziel mit Basisauflösung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | eindeutiger Pass-Name |
| `baseWidth` | `int` | Basisbreite in Pixeln |
| `baseHeight` | `int` | Basishöhe in Pixeln |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PassTarget(String name, int baseWidth, int baseHeight)` | Validiert Name und Basisgröße. | `name`<br>`baseWidth`<br>`baseHeight` | `IllegalArgumentException`: bei leerem Namen oder Größe kleiner 1 |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int baseWidth()` | – | – | – | – |
| `int baseHeight()` | – | – | – | – |

## `RenderBudgetSwitcher.TargetAllocator`

```text
static interface RenderBudgetSwitcher.TargetAllocator
```

Erzeugt und gibt GPU-Ziele frei; die Implementierung ist für Tests austauschbar.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Object create(String pass, int width, int height)` | Erzeugt ein Ziel. | `pass`: Pass-Name<br>`width`: Breite in Pixeln<br>`height`: Höhe in Pixeln | Handle des Ziels | – |
| `void release(Object handle)` | Gibt ein zuvor erzeugtes Ziel frei. | `handle`: Handle aus `create(String, int, int)` | – | – |

## `RenderCommandBuffer`

```text
final class RenderCommandBuffer
```

Backend-neutraler Befehlspuffer für `RenderDevice#submit(RenderCommandBuffer, RenderTarget)` (`#5423`). Engine-Code zeichnet ausschließlich über diesen Puffer; welches Backend (GL 3.3, GLES 3, WebGL 2) die Befehle ausführt, entscheidet allein das übergebene `RenderDevice`. Vertexpositionen liegen in normalisierten Gerätekoordinaten (`[-1, 1]`, y nach oben), Farben sind vormultipliziert.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FLOATS_PER_VERTEX` | `int` | `6` | Anzahl Floats pro Vertex: `x, y, r, g, b, a`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RenderCommandBuffer()` | Erzeugt einen leeren Befehlspuffer. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `RenderCommandBuffer clear(float r, float g, float b, float a)` | Zeichnet einen Clear-Befehl auf. | `r`: Rot<br>`g`: Grün<br>`b`: Blau<br>`a`: Alpha | dieser Puffer | – |
| `RenderCommandBuffer viewport(int x, int y, int width, int height)` | Zeichnet einen Viewport-Befehl auf. | `x`: linke Kante<br>`y`: untere Kante<br>`width`: Breite<br>`height`: Höhe | dieser Puffer | – |
| `RenderCommandBuffer scissor(int x, int y, int width, int height)` | Aktiviert den Scissor-Test für ein Rechteck. | `x`: linke Kante<br>`y`: untere Kante<br>`width`: Breite<br>`height`: Höhe | dieser Puffer | – |
| `RenderCommandBuffer disableScissor()` | Deaktiviert den Scissor-Test. | – | dieser Puffer | – |
| `RenderCommandBuffer blend(RenderBlendMode mode)` | Setzt den Mischmodus. | `mode`: Mischmodus | dieser Puffer | – |
| `RenderCommandBuffer drawTriangles(float... vertices)` | Zeichnet Dreiecke auf. | `vertices`: Vertexdaten (`x, y, r, g, b, a` je Vertex) | dieser Puffer | – |
| `List<RenderCommandBuffer.Command> commands()` | Unveränderliche Sicht auf die aufgezeichneten Befehle. | – | Befehle in Aufzeichnungsreihenfolge | – |
| `void reset()` | Verwirft alle Befehle (Wiederverwendung pro Frame). | – | – | – |

## `RenderCommandBuffer.Blend`

```text
static final record RenderCommandBuffer.Blend implements RenderCommandBuffer.Command
```

Setzt den Mischmodus folgender Zeichenbefehle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `mode` | `RenderBlendMode` | Mischmodus |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Blend(RenderBlendMode mode)` | – | `mode` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `RenderBlendMode mode()` | – | – | – | – |

## `RenderCommandBuffer.Clear`

```text
static final record RenderCommandBuffer.Clear implements RenderCommandBuffer.Command
```

Löscht Viewport-/Scissor-unabhängig das gesamte Target mit einer Farbe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `r` | `float` | Rot |
| `g` | `float` | Grün |
| `b` | `float` | Blau |
| `a` | `float` | Alpha |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Clear(float r, float g, float b, float a)` | – | `r`<br>`g`<br>`b`<br>`a` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float r()` | – | – | – | – |
| `float g()` | – | – | – | – |
| `float b()` | – | – | – | – |
| `float a()` | – | – | – | – |

## `RenderCommandBuffer.Command`

```text
static sealed interface RenderCommandBuffer.Command
```

Ein aufgezeichneter Befehl.

## `RenderCommandBuffer.DrawTriangles`

```text
static final record RenderCommandBuffer.DrawTriangles implements RenderCommandBuffer.Command
```

Zeichnet Dreiecke aus einer Vertexliste (`FLOATS_PER_VERTEX` Floats je Vertex).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `vertices` | `float[]` | Vertexdaten (Kopie) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DrawTriangles(float[] vertices)` | Validiert und kopiert die Vertexdaten. | `vertices`: Vertexdaten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float[] vertices()` | Kopie der Vertexdaten. | – | Vertexdaten | – |
| `int triangleCount()` | Anzahl der Dreiecke. | – | Dreiecke | – |
| `boolean equals(Object other)` | – | `other` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |

## `RenderCommandBuffer.Scissor`

```text
static final record RenderCommandBuffer.Scissor implements RenderCommandBuffer.Command
```

Aktiviert oder deaktiviert den Scissor-Test.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `enabled` | `boolean` | ob der Test aktiv ist |
| `x` | `int` | linke Kante |
| `y` | `int` | untere Kante |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Scissor(boolean enabled, int x, int y, int width, int height)` | – | `enabled`<br>`x`<br>`y`<br>`width`<br>`height` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean enabled()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |

## `RenderCommandBuffer.Viewport`

```text
static final record RenderCommandBuffer.Viewport implements RenderCommandBuffer.Command
```

Setzt den Viewport in Pixeln (Ursprung unten links).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `int` | linke Kante |
| `y` | `int` | untere Kante |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Viewport(int x, int y, int width, int height)` | – | `x`<br>`y`<br>`width`<br>`height` | – |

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

## `RenderDevice`

```text
interface RenderDevice
```

Render-Geräte-Abstraktion, die Engine-Code von einer konkreten Grafik-API entkoppelt (`#5423`). Engine-Systeme zeichnen über einen `RenderCommandBuffer` und übergeben ihn mit `submit(RenderCommandBuffer, RenderTarget)`; das Backend (`Gl33RenderDevice`, `Gles3RenderDevice`, `WebGl2RenderDevice`) übersetzt in seinen Dialekt. Die mitgelieferten Backends führen headless auf dem `SoftwareRasterizer` aus und bilden dabei die Präzisions- und Formatunterschiede ihres Ziel-APIs nach; ein natives GPU-Backend implementiert dieselbe Schnittstelle.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String backendName()` | Name des Backends (z. B. `"GL33"`). | – | Backend-Name | – |
| `ShaderDialect shaderDialect()` | Shader-Dialekt dieses Backends. | – | Dialekt | – |
| `int maxTextureSize()` | Maximale Texturkantenlänge in Pixeln. | – | maximale Texturgröße | – |
| `boolean supportsRenderTargetFormat(RenderTargetFormat format)` | Gibt an, ob in ein Target dieses Formats gerendert werden kann. | `format`: Format | `true`, wenn das Format farbrenderbar ist | – |
| `RenderTarget createRenderTarget(int width, int height, RenderTargetFormat format)` | Erzeugt ein Render-Target. | `width`: Breite<br>`height`: Höhe<br>`format`: Format | neues Target | `IllegalArgumentException`: bei nicht unterstütztem Format oder ungültiger Größe |
| `void submit(RenderCommandBuffer commands, RenderTarget target)` | Führt einen Befehlspuffer auf einem Target aus. | `commands`: Befehle<br>`target`: Ziel (von diesem Gerät erzeugt) | – | – |
| `String translateShader(String body)` | Übersetzt einen backend-neutralen Shader-Rumpf in den Dialekt dieses Geräts. | `body`: Shader-Rumpf ohne `#version` | Quelltext im Dialekt | – |

## `RenderSnapshot`

```text
final class RenderSnapshot
```

Unveränderliche Sicht auf einen extrahierten 3D-Frame (`#1623`). Ein Snapshot liegt vollständig in einer `FrameLinearArena` (Off-Heap): ein Kopf mit Kamera-Matrizen und je Instanz ein Block aus Entity-ID, Mesh-ID, Material-ID und Modellmatrix (Spaltenhauptordnung). Die Simulation füllt ihn über den `Writer` des `RenderSnapshotBuffer`; der Render-Thread liest ihn nach `RenderSnapshotBuffer#acquire()` ausschließlich über die Getter dieser Klasse. Alle Getter sind absolute Pufferzugriffe ohne Heap-Allokation. Zur Diagnose von Data-Races trägt jeder Snapshot eine beim Veröffentlichen berechnete Prüfsumme über seinen gesamten Inhalt (`verifyChecksum()`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MATRIX_FLOATS` | `int` | `16` | Floats einer 4×4-Matrix. |
| `INSTANCE_BYTES` | `int` | `80` | Bytes je Instanz: Entity-ID (8), Mesh-ID (4), Material-ID (4), Modellmatrix (64). |
| `HEADER_BYTES` | `int` | `128` | Bytes des Kopfes: View- und Projektionsmatrix. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean verifyChecksum()` | Prüft die Prüfsumme gegen den aktuellen Inhalt (Data-Race-Diagnose; allokationsfrei). | – | `true`, wenn der Inhalt seit dem Veröffentlichen unverändert ist | – |
| `long checksum()` | Liefert die beim Veröffentlichen berechnete Prüfsumme. | – | Prüfsumme | – |
| `long frameIndex()` | Liefert die fortlaufende Frame-Nummer der Extraktion. | – | Frame-Index | – |
| `long simulationTick()` | Liefert den Simulations-Tick, aus dem der Snapshot extrahiert wurde. | – | Tick | – |
| `int instanceCount()` | Liefert die Anzahl der Instanzen. | – | Anzahl | – |
| `int maxInstances()` | Liefert die maximale Instanzzahl. | – | Kapazität | – |
| `float viewMatrix(int element)` | Liefert ein Element der View-Matrix. | `element`: Index `0..15` (Spaltenhauptordnung) | Wert | – |
| `float projectionMatrix(int element)` | Liefert ein Element der Projektionsmatrix. | `element`: Index `0..15` (Spaltenhauptordnung) | Wert | – |
| `long entityId(int instance)` | Liefert die Entity-ID einer Instanz. | `instance`: Instanzindex | Entity-ID | – |
| `int meshId(int instance)` | Liefert die Mesh-ID einer Instanz. | `instance`: Instanzindex | Mesh-ID | – |
| `int materialId(int instance)` | Liefert die Material-ID einer Instanz. | `instance`: Instanzindex | Material-ID | – |
| `float modelMatrix(int instance, int element)` | Liefert ein Element der Modellmatrix einer Instanz. | `instance`: Instanzindex<br>`element`: Index `0..15` (Spaltenhauptordnung) | Wert | – |
| `void copyModelMatrix(int instance, float[] out, int offset)` | Kopiert die Modellmatrix einer Instanz (z. B. in einen Instanzpuffer). | `instance`: Instanzindex<br>`out`: Ziel<br>`offset`: Startindex im Ziel | – | – |

## `RenderSnapshot.Writer`

```text
final class RenderSnapshot.Writer
```

Schreibzugang der Simulation; nur zwischen `RenderSnapshotBuffer#beginWrite(long)` und `RenderSnapshotBuffer#publish()` gültig.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setCamera(float[] view, float[] projection)` | Setzt die Kamera-Matrizen (Spaltenhauptordnung). | `view`: View-Matrix (16 Floats)<br>`projection`: Projektionsmatrix (16 Floats) | – | `IllegalStateException`: außerhalb der Schreibphase |
| `int addInstance(long entityId, int meshId, int materialId, float[] model)` | Hängt eine Instanz an. | `entityId`: Entity-ID<br>`meshId`: Mesh-ID<br>`materialId`: Material-ID<br>`model`: Modellmatrix (16 Floats, Spaltenhauptordnung) | Instanzindex | `IllegalStateException`: außerhalb der Schreibphase oder bei voller Kapazität |
| `int instanceCount()` | Liefert die Anzahl bisher geschriebener Instanzen. | – | Anzahl | – |

## `RenderSnapshotBuffer`

```text
final class RenderSnapshotBuffer
```

Double-Buffered Übergabe unveränderlicher `RenderSnapshot`s von der Simulation an den Render-Thread (`#1623`). Zwei vorab allokierte Snapshots (je eine eigene `FrameLinearArena`) wechseln sich ab. Der gesamte Übergabezustand steckt in einem einzigen `AtomicInteger`: zuletzt veröffentlichter Slot und vom Render-Thread gehaltener Slot. Daraus folgen die Garantien: • Die Simulation schreibt immer den Slot, der nicht zuletzt veröffentlicht wurde; hält der Render-Thread genau diesen Slot noch, wartet `beginWrite(long)`, bis er ihn freigibt (höchstens ein Render-Frame). Ein gelesener Snapshot wird also nie gleichzeitig beschrieben. • Der Render-Thread erhält mit `acquire()` stets den neuesten vollständigen Snapshot; die Veröffentlichung per CAS stellt die Happens-Before-Beziehung zu allen Schreibzugriffen her. • `acquire()`, `release(RenderSnapshot)` und alle Getter des Snapshots allozieren nichts auf dem Heap. Protokoll: genau ein Simulations-Thread (`beginWrite → Writer → publish`) und genau ein Render-Thread (`acquire → lesen → release`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RenderSnapshotBuffer(int maxInstances)` | Erzeugt einen Puffer mit zwei Snapshots. | `maxInstances`: maximale Instanzzahl je Snapshot | `IllegalArgumentException`: wenn `maxInstances <= 0` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `RenderSnapshot.Writer beginWrite(long simulationTick)` | Beginnt die Extraktion eines neuen Frames (Simulations-Thread). Wartet, falls der Render-Thread den Zielslot noch hält. | `simulationTick`: Simulations-Tick, aus dem extrahiert wird | Schreibzugang des Zielsnapshots | `IllegalStateException`: wenn bereits ein Frame in Arbeit ist |
| `void publish()` | Veröffentlicht den beschriebenen Snapshot; er ist danach unveränderlich. | – | – | `IllegalStateException`: ohne vorheriges `beginWrite(long)` |
| `RenderSnapshot acquire()` | Übernimmt den neuesten veröffentlichten Snapshot (Render-Thread); allokationsfrei. | – | Snapshot oder `null`, solange noch keiner veröffentlicht wurde | `IllegalStateException`: wenn der Render-Thread noch einen Snapshot hält |
| `void release(RenderSnapshot snapshot)` | Gibt einen mit `acquire()` übernommenen Snapshot frei (Render-Thread); allokationsfrei. | `snapshot`: freizugebender Snapshot | – | `IllegalStateException`: wenn `snapshot` nicht der gehaltene ist |
| `long writerWaits()` | Liefert die Anzahl der Fälle, in denen `beginWrite(long)` auf den Render-Thread warten musste. | – | Wartefälle (nur vom Simulations-Thread zu lesen) | – |
| `long framesWritten()` | Liefert die Anzahl bisher begonnener Frames. | – | Frames (nur vom Simulations-Thread zu lesen) | – |

## `RenderSortKey`

```text
final class RenderSortKey
```

Kodiert Render-Befehle in 64-Bit-Sortierschlüssel (`#1751`), damit ein `RadixSorter` sie nach Zustandswechseln ordnet. Opake Befehle (`opaque`) sortieren nach Layer, Shader, Material und danach Tiefe von vorn nach hinten: \[63..56\] layer | \[55\] 0 | \[54..39\] shader | \[38..23\] material | \[22..0\] tiefe Transparente Befehle (`transparent`) sortieren nach Layer, Tiefe von hinten nach vorn, dann Shader und Material: \[63..56\] layer | \[55\] 1 | \[54..32\] (2²³−1 − tiefe) | \[31..16\] shader | \[15..0\] material Die Tiefe ist ein Wert in `[0, 1]` und wird auf 23 Bit quantisiert. Shader- und Material-IDs müssen in 16 Bit passen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_DEPTH` | `int` | `8388607` | Größter quantisierter Tiefenwert (23 Bit). |
| `MAX_ID` | `int` | `65535` | Größte Shader- und Material-ID (16 Bit). |
| `MAX_LAYER` | `int` | `255` | Größter Layer (8 Bit). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static long opaque(int layer, int shader, int material, float depth)` | Kodiert einen opaken Befehl. | `layer`: Render-Layer (0 bis 255)<br>`shader`: Shader-ID (0 bis 65535)<br>`material`: Material-ID (0 bis 65535)<br>`depth`: Tiefe in `[0, 1]` (0 = vorn) | Sortierschlüssel | `IllegalArgumentException`: wenn eine ID oder der Layer außerhalb des Bereichs liegt |
| `static long transparent(int layer, int shader, int material, float depth)` | Kodiert einen transparenten Befehl (hinten zuerst). | `layer`: Render-Layer (0 bis 255)<br>`shader`: Shader-ID (0 bis 65535)<br>`material`: Material-ID (0 bis 65535)<br>`depth`: Tiefe in `[0, 1]` (0 = vorn) | Sortierschlüssel | `IllegalArgumentException`: wenn eine ID oder der Layer außerhalb des Bereichs liegt |
| `static int layer(long key)` | Liefert den Layer eines Schlüssels. | `key`: Sortierschlüssel | Layer | – |
| `static int shader(long key)` | Liefert die Shader-ID eines Schlüssels. | `key`: Sortierschlüssel | Shader-ID | – |
| `static boolean isTransparent(long key)` | Liefert, ob der Schlüssel einen transparenten Befehl beschreibt. | `key`: Sortierschlüssel | `true` bei transparent | – |

## `RenderTarget`

```text
final class RenderTarget
```

Farbziel eines `RenderDevice` mit Pixelursprung unten links (OpenGL-Konvention) (`#5423`). Die Pixel werden als vormultiplizierte RGBA-Gleitkommawerte gehalten und beim Schreiben auf die Genauigkeit des `RenderTargetFormat` quantisiert (8 Bit bzw. FP16).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int width()` | Breite in Pixeln. | – | Breite | – |
| `int height()` | Höhe in Pixeln. | – | Höhe | – |
| `RenderTargetFormat format()` | Pixelformat. | – | Format | – |
| `float channel(int x, int y, int channel)` | Liest einen Kanal eines Pixels. | `x`: Spalte (`0` = links)<br>`y`: Zeile (`0` = unten)<br>`channel`: Kanal `0..3` (R, G, B, A) | Kanalwert im Format des Targets | – |
| `float[] pixels()` | Kopie aller Pixel als RGBA-Gleitkommawerte, zeilenweise von unten nach oben. | – | Pixelkopie | – |
| `byte[] toRgba8()` | Liest das Target als RGBA8 aus (geklemmt auf `[0, 1]`, gerundet), wie `glReadPixels`. | – | `width · height · 4` Bytes, Zeile 0 = unten | – |
| `void upload(byte[] rgba)` | Übernimmt von einem GPU-Backend ausgelesene Pixel (Gegenstück zu `toRgba8()`). | `rgba`: `width · height · 4` Bytes, Zeile 0 = unten | – | `IllegalArgumentException`: bei abweichender Länge |

## `RenderTargetFormat`

```text
final enum RenderTargetFormat
```

Pixelformat eines `RenderTarget` (`#5423`, `#5425`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RGBA8` | 8 Bit je Kanal, normalisiert auf `[0, 1]`. |
| `RGBA16F` | 16-Bit-Gleitkomma je Kanal (HDR), nicht auf `[0, 1]` begrenzt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RenderTargetFormat[] values()` | – | – | – | – |
| `static RenderTargetFormat valueOf(String name)` | – | `name` | – | – |

## `ReplayRecorder`

```text
final class ReplayRecorder
```

Run-Length-kodierter Replay-Rekorder für `InputFramePacket`s (`#2244`). Jeder Logik-Frame liefert ein Paket mit Tastatur-, Maus-, Gamepad- und Choice-Zustand. Der Rekorder schreibt nur Frame-Deltas in einen wachsenden Byte-Ringpuffer (FIFO, per `drainTo(OutputStream)` leerbar): • unveränderte Frames werden zu einem Leerlauf-Lauf zusammengefasst (`tag 0` + Varint-Länge), • geänderte Frames tragen ein Feld-Bitmaske-Tag und nur die geänderten Felder (XOR- bzw. ZigZag-Varint-Deltas). Dateiformat `.vreplay` (unverschlüsselt): Magic `VRPL`, Version, Tickrate (Varint), Frame-Anzahl (Varint), Delta-Strom, End-Tag `0xFF`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAGIC` | `byte[]` | – | Datei-Magic `VRPL`. |
| `VERSION` | `int` | `1` | Formatversion. |
| `AXES` | `int` | `6` | Anzahl der aufgezeichneten Gamepad-Achsen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReplayRecorder(int tickRate, int initialCapacity)` | Erzeugt einen Rekorder. | `tickRate`: Logik-Tickrate (z. B. 60)<br>`initialCapacity`: Startkapazität des Ringpuffers in Bytes | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void record(ReplayRecorder.InputFramePacket packet)` | Zeichnet den Eingabezustand des nächsten Frames auf. | `packet`: Frame-Zustand | – | – |
| `long frameCount()` | Liefert die Anzahl aufgezeichneter Frames. | – | Frame-Anzahl | – |
| `int bufferedBytes()` | Liefert die aktuell im Ringpuffer liegenden Bytes (ohne offenen Leerlauf-Lauf). | – | gepufferte Bytes | – |
| `int drainTo(OutputStream out)` | Schließt einen offenen Leerlauf-Lauf ab und verschiebt alle gepufferten Delta-Bytes in `out`. | `out`: Ziel (z. B. Hintergrund-Writer) | Anzahl geschriebener Bytes | `IOException`: bei Schreibfehlern |
| `void writeVreplay(OutputStream out)` | Schreibt die komplette Aufnahme als `.vreplay`. Setzt voraus, dass noch nichts per `drainTo(OutputStream)` entnommen wurde. | `out`: Ziel-Stream | – | `IOException`: bei Schreibfehlern |
| `static List<ReplayRecorder.InputFramePacket> readVreplay(InputStream in)` | Liest eine `.vreplay`-Datei und rekonstruiert alle Frames. | `in`: Quell-Stream | Frame-Pakete in Aufnahmereihenfolge | `IOException`: bei ungültigem Format |

## `ReplayRecorder.InputFramePacket`

```text
static final record ReplayRecorder.InputFramePacket
```

Eingabezustand eines Logik-Frames.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `keys` | `long` | Bitmaske der gehaltenen logischen Tasten (bis 64) |
| `mouseX` | `int` | logische Maus-X-Koordinate |
| `mouseY` | `int` | logische Maus-Y-Koordinate |
| `mouseButtons` | `int` | Bitmaske der Maustasten |
| `padButtons` | `int` | Bitmaske der Gamepad-Tasten |
| `axes` | `short[]` | `{@value #AXES}` quantisierte Gamepad-Achsen |
| `choice` | `int` | in diesem Frame gewählte Choice (`-1` = keine) |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `IDLE` | `ReplayRecorder.InputFramePacket` | – | Leerer Ruhezustand. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InputFramePacket(long keys, int mouseX, int mouseY, int mouseButtons, int padButtons, short[] axes, int choice)` | Prüft und kopiert die Achsen. | `keys`<br>`mouseX`<br>`mouseY`<br>`mouseButtons`<br>`padButtons`<br>`axes`<br>`choice` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `short[] axes()` | Liefert eine Kopie der Achsen. | – | Achsenwerte | – |
| `boolean equals(Object o)` | – | `o` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |
| `long keys()` | – | – | – | – |
| `int mouseX()` | – | – | – | – |
| `int mouseY()` | – | – | – | – |
| `int mouseButtons()` | – | – | – | – |
| `int padButtons()` | – | – | – | – |
| `int choice()` | – | – | – | – |

## `ReplayScrubber`

```text
final class ReplayScrubber
```

Rekonstruiert die an einem Tick gehaltenen Aktionen und Stick-Werte einer Aufzeichnung (`#2543`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReplayScrubber(InputReplayStream stream)` | Erzeugt die Instanz. | `stream`: Aufzeichnung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Map<Integer, Integer> stateAt(long tick)` | Liefert den Zustand nach allen Eingaben bis einschließlich `tick`. | `tick`: Ziel, vorwärts oder rückwärts | Aktionen mit Wert ungleich `0` | – |

## `ReplayTrack`

```text
final class ReplayTrack
```

Frame-genauer Replay-Track für Kamera-Posen, Blend-Gewichte und Licht-Zustände (`#1706`). Jeder Frame besteht aus einer Kamerapose (16 Floats, spaltenweise 4×4), `blendChannels` Blend-Gewichten und `lightFloats` Floats Licht-Zustand. Alle Werte werden als rohe IEEE-754-Bits gespeichert, daher sind Checksummen über Speichern und Laden hinweg stabil. `checksum(int)` hasht die Zustandsbits eines Frames (XXH3-64); `pixelChecksum(int, int, int)` rasterisiert den Frame headless über `SoftwareRasterizer` und hasht die Pixel. Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `POSE_FLOATS` | `int` | `16` | Floats der Kamerapose je Frame. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReplayTrack(int blendChannels, int lightFloats)` | Erzeugt einen leeren Track. | `blendChannels`: Anzahl Blend-Gewichte je Frame<br>`lightFloats`: Floats Licht-Zustand je Frame | `IllegalArgumentException`: wenn ein Wert negativ ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void record(float[] pose, float[] blend, float[] lights)` | Hängt einen Frame an. | `pose`: Kamerapose (16 Floats)<br>`blend`: Blend-Gewichte (`blendChannels` Floats)<br>`lights`: Licht-Zustand (`lightFloats` Floats) | – | `NullPointerException`: wenn ein Argument `null` ist<br>`IllegalArgumentException`: wenn eine Länge nicht passt |
| `int frameCount()` | Liefert die Anzahl Frames. | – | Frame-Anzahl | – |
| `ReplayTrack.Frame frame(int index)` | Liefert einen Frame als Kopie. | `index`: Frame-Index | Frame | `IndexOutOfBoundsException`: wenn `index` außerhalb liegt |
| `long checksum(int index)` | Berechnet die Zustands-Checksumme eines Frames über die rohen Float-Bits. | `index`: Frame-Index | XXH3-64 | `IndexOutOfBoundsException`: wenn `index` außerhalb liegt |
| `long[] playChecksums()` | Spielt den gesamten Track ab und liefert die Zustands-Checksumme jedes Frames. | – | Checksummen in Frame-Reihenfolge | – |
| `long pixelChecksum(int index, int width, int height)` | Rasterisiert einen Frame headless und liefert die Checksumme der RGBA8-Pixel. Die Kamerapose projiziert ein Einheitsquadrat in den Clip-Raum; Blend-Gewichte 0 bis 2 färben es. | `index`: Frame-Index<br>`width`: Bildbreite in Pixeln<br>`height`: Bildhöhe in Pixeln | XXH3-64 über die Pixel | `IndexOutOfBoundsException`: wenn `index` außerhalb liegt |
| `byte[] toBytes()` | Serialisiert den Track im portablen Binärformat (rohe Float-Bits). | – | Binärdaten | – |
| `static ReplayTrack fromBytes(byte[] bytes)` | Liest einen Track aus Binärdaten. | `bytes`: Binärdaten aus `toBytes()` | Track | `SaveCorruptionException`: wenn das Schema, der Header oder die Länge nicht passt |

## `ReplayTrack.Frame`

```text
static final record ReplayTrack.Frame
```

Ein aufgelöster Frame mit Kopien aller Werte.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `pose` | `float[]` | Kamerapose (16 Floats) |
| `blend` | `float[]` | Blend-Gewichte |
| `lights` | `float[]` | Licht-Zustand |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Frame(float[] pose, float[] blend, float[] lights)` | Kopiert die Arrays. | `pose`: Kamerapose<br>`blend`: Blend-Gewichte<br>`lights`: Licht-Zustand | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float[] pose()` | Liefert eine Kopie der Kamerapose. | – | Pose (16 Floats) | – |
| `float[] blend()` | Liefert eine Kopie der Blend-Gewichte. | – | Blend-Gewichte | – |
| `float[] lights()` | Liefert eine Kopie des Licht-Zustands. | – | Licht-Zustand | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |

## `ResourceProvider`

```text
interface ResourceProvider extends AutoCloseable
```

Abstraction for read-only access to packed or filesystem-backed project resources (`project.vjava.json`, `.vjava` scripts, textures, audio, and translations).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean contains(String relativePath)` | Checks whether a resource exists at `relativePath`. | `relativePath`: relative Unix-style path inside the project root or archive | `true` if the resource is present | – |
| `byte[] readBytes(String relativePath)` | Reads and returns all bytes of the resource at `relativePath`. | `relativePath`: relative Unix-style path inside the project root or archive | decoded resource payload bytes | `IOException`: if the resource is missing, cannot be decrypted, or fails integrity verification |
| `List<String> listPaths()` | Returns an immutable list of all normalized relative resource paths known to this provider. | – | immutable list of resource paths | – |
| `String getSourceDescription()` | Returns a short human-readable description of the backing source (e.g. `"game.vpak"`). | – | backing source label | – |
| `void verifyIntegrity()` | Performs full integrity verification across all entries supplied by this provider. | – | – | `IOException`: if any entry is corrupt or fails cryptographic/checksum validation |
| `void close()` | – | – | – | `IOException` |
