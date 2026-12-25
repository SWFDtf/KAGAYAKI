# `de.swfdtf.core`: InputDeviceAndAccessibilityServices.KeyRepeatController bis MotionInputMatcher.ToleranceProfile

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `InputDeviceAndAccessibilityServices.KeyRepeatController`

```text
static final class InputDeviceAndAccessibilityServices.KeyRepeatController
```

Keyboard/D-Pad hold-to-repeat timer generating an initial press at t=0, a 400 ms initial delay, followed by steady 80 ms repeat pulses (`#0605`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_INITIAL_DELAY_SEC` | `double` | `0.4` | Default delay before repeat starts (400 ms). |
| `DEFAULT_REPEAT_INTERVAL_SEC` | `double` | `0.08` | Default interval between repeat pulses (80 ms). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `KeyRepeatController()` | Creates a `KeyRepeatController` with 400 ms initial delay and 80 ms interval. | – | – |
| `KeyRepeatController(double initialDelaySeconds, double repeatIntervalSeconds)` | Creates a `KeyRepeatController` with custom timings. | `initialDelaySeconds`: delay before first repeat in seconds<br>`repeatIntervalSeconds`: repeat period in seconds | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int update(boolean isDown, double dtSeconds)` | Advances key-repeat state by `dtSeconds` and returns number of triggers fired this frame. | `isDown`: whether the directional key/button is held<br>`dtSeconds`: delta time in seconds | number of navigation trigger pulses emitted this frame | – |

## `InputDeviceAndAccessibilityServices.OneHandControlPreset`

```text
static final enum InputDeviceAndAccessibilityServices.OneHandControlPreset
```

One-handed accessibility control profiles (`#0608`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STANDARD` | Standard two-handed keyboard + mouse layout. |
| `MOUSE_ONLY` | Mouse-only layout exposing full navigation via mouse buttons and QuickMenu. |
| `LEFT_HAND_KEYBOARD` | Left-hand-only layout mapping advance, confirm, skip, and WASD around left keyboard cluster. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static InputDeviceAndAccessibilityServices.OneHandControlPreset[] values()` | – | – | – | – |
| `static InputDeviceAndAccessibilityServices.OneHandControlPreset valueOf(String name)` | – | `name` | – | – |
| `Map<String, Integer> buildActionKeyMap()` | Returns default key mapping for this one-hand preset. | – | immutable map of action name to GLFW key code | – |

## `InputDeviceAndAccessibilityServices.PointerEvent`

```text
static final record InputDeviceAndAccessibilityServices.PointerEvent
```

Unified pointer event supporting mouse, touch screen, and pen styli (`#0606`, `#0671`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `pointerId` | `int` | unique finger/stylus/mouse ID |
| `kind` | `String` | pointer kind (`"MOUSE"`, `"TOUCH"`, `"PEN"`) |
| `phase` | `String` | lifecycle phase (`"DOWN"`, `"MOVE"`, `"UP"`) |
| `logicalX` | `double` | logical X coordinate in `[0, 1920]` |
| `logicalY` | `double` | logical Y coordinate in `[0, 1080]` |
| `timestampMs` | `long` | monotonic timestamp in milliseconds |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PointerEvent(int pointerId, String kind, String phase, double logicalX, double logicalY, long timestampMs)` | – | `pointerId`<br>`kind`<br>`phase`<br>`logicalX`<br>`logicalY`<br>`timestampMs` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int pointerId()` | – | – | – | – |
| `String kind()` | – | – | – | – |
| `String phase()` | – | – | – | – |
| `double logicalX()` | – | – | – | – |
| `double logicalY()` | – | – | – | – |
| `long timestampMs()` | – | – | – | – |

## `InputDeviceAndAccessibilityServices.RumbleEffect`

```text
static final record InputDeviceAndAccessibilityServices.RumbleEffect
```

Immutable haptic vibration effect clamped to safe motor intensities and non-blocking duration (`#0620`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `lowFreqMotor` | `float` | left heavy motor intensity in `[0, 1]` |
| `highFreqMotor` | `float` | right precision motor intensity in `[0, 1]` |
| `durationSec` | `double` | clamped effect duration in seconds in `[0, 5.0]` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RumbleEffect(float lowFreqMotor, float highFreqMotor, double durationSec)` | Clamps fields safely. | `lowFreqMotor`<br>`highFreqMotor`<br>`durationSec` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float lowFreqMotor()` | – | – | – | – |
| `float highFreqMotor()` | – | – | – | – |
| `double durationSec()` | – | – | – | – |

## `InputDeviceAndAccessibilityServices.StickVector`

```text
static final record InputDeviceAndAccessibilityServices.StickVector
```

Normalized 2D stick vector or trigger value.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `float` | horizontal component in `[-1, 1]` |
| `y` | `float` | vertical component in `[-1, 1]` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StickVector(float x, float y)` | – | `x`<br>`y` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |

## `InputDeviceAndAccessibilityServices.TouchGesture`

```text
static final enum InputDeviceAndAccessibilityServices.TouchGesture
```

Recognized high-level touch gesture output (`#0606`, `#0671`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | No gesture completed. |
| `TAP_ADVANCE` | Primary single-finger tap / dialogue advance. |
| `TWO_FINGER_MENU` | Two-finger tap mapped cleanly to right-click / menu open. |
| `SWIPE_LEFT` | Horizontal swipe left (previous page). |
| `SWIPE_RIGHT` | Horizontal swipe right (next page). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static InputDeviceAndAccessibilityServices.TouchGesture[] values()` | – | – | – | – |
| `static InputDeviceAndAccessibilityServices.TouchGesture valueOf(String name)` | – | `name` | – | – |

## `InputDeviceAndAccessibilityServices.TouchGestureRecognizer`

```text
static final class InputDeviceAndAccessibilityServices.TouchGestureRecognizer
```

Recognizes 2-finger menu taps, horizontal page swipes (&gt;= 80 px within 400 ms), and evaluates optional on-screen touch WASD overlay visibility (`#0606`, `#0607`, `#0671`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TouchGestureRecognizer()` | Creates a new `TouchGestureRecognizer`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `InputDeviceAndAccessibilityServices.TouchGesture onPointerEvent(InputDeviceAndAccessibilityServices.PointerEvent event)` | Feeds a `PointerEvent` into the recognizer and returns any completed gesture. | `event`: pointer event | recognized `TouchGesture` | – |
| `static boolean isTouchOverlayVisible(boolean touchControlsEnabled, boolean hasActiveWasd)` | Determines whether the virtual touch D-Pad + Jump overlay should be displayed (`#0607`). | `touchControlsEnabled`: preference flag<br>`hasActiveWasd`: whether `wasd_init` arena control is active | `true` only when both touch controls are enabled and WASD is active | – |

## `InputFrameSnapshot`

```text
final record InputFrameSnapshot
```

Tickgestempelter, bit-gepackter Input-Zustand eines Simulations-Ticks (`#2423`): 64-Bit-Tastenmaske, auf 16 Bit quantisierte Achsen und eine CRC32 über Tick, Maske und Achsen. Unabhängig vom Render-Frame; Grundlage für Lockstep, Rollback und Replay. Binärformat (Big-Endian, `encodedSize(int)` Bytes): `tick:i64, mask:i64, axisCount:u16, axes:i16[axisCount], crc32:u32`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tick` | `long` | Simulations-Tick |
| `buttonMask` | `long` | Tastenmaske (Bit `i` = digitale Aktion `i` gedrückt) |
| `axes` | `short[]` | quantisierte Achsen (`-32767..32767`) |
| `crc32` | `int` | CRC32 über Tick, Maske und Achsen |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_AXES` | `int` | `255` | Maximale Achsenzahl je Snapshot. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InputFrameSnapshot(long tick, long buttonMask, short[] axes, int crc32)` | Kopiert die Achsen defensiv und prüft die Grenzen. | `tick`: Tick<br>`buttonMask`: Maske<br>`axes`: quantisierte Achsen<br>`crc32`: CRC32 | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static InputFrameSnapshot of(long tick, long buttonMask, short[] axes)` | Erzeugt einen Snapshot mit berechneter CRC32. | `tick`: Tick<br>`buttonMask`: Maske<br>`axes`: quantisierte Achsen | Snapshot | – |
| `static short quantize(float value)` | Quantisiert einen Achsenwert deterministisch auf 16 Bit (Klemmung auf `[-1, 1]`, NaN → 0). | `value`: Achsenwert | quantisierter Wert | – |
| `static float dequantize(short quantized)` | Rechnet einen quantisierten Wert zurück. | `quantized`: quantisierter Wert | Achsenwert in `[-1, 1]` | – |
| `static int encodedSize(int axisCount)` | Größe der Binärkodierung. | `axisCount`: Achsenzahl | Bytes | – |
| `boolean isDown(int bit)` | Ob die digitale Aktion `bit` gedrückt ist. | `bit`: Bitindex `0..63` | `true`, wenn gesetzt | – |
| `float axis(int index)` | Dequantisierte Achse. | `index`: Achsenindex | Wert in `[-1, 1]` | – |
| `short rawAxis(int index)` | Quantisierte Achse ohne Kopie. | `index`: Achsenindex | quantisierter Wert | – |
| `int axisCount()` | Achsenzahl. | – | Anzahl | – |
| `short[] axes()` | Liefert eine Kopie der quantisierten Achsen. | – | Kopie | – |
| `boolean isValid()` | Prüft die CRC32 gegen den Inhalt. | – | `true`, wenn gültig | – |
| `byte[] toBytes()` | Kodiert den Snapshot. | – | Bytes | – |
| `void writeTo(ByteBuffer out)` | Schreibt den Snapshot in einen Puffer. | `out`: Zielpuffer | – | – |
| `static InputFrameSnapshot fromBytes(byte[] data)` | Dekodiert und verifiziert einen Snapshot. | `data`: Bytes | Snapshot | `IllegalArgumentException`: bei falscher Länge oder CRC-Fehler |
| `static InputFrameSnapshot readFrom(ByteBuffer in)` | Liest und verifiziert einen Snapshot aus einem Puffer. | `in`: Quellpuffer | Snapshot | `IllegalArgumentException`: bei Unterlauf oder CRC-Fehler |
| `boolean equals(Object o)` | – | `o` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |
| `long tick()` | – | – | – | – |
| `long buttonMask()` | – | – | – | – |
| `int crc32()` | – | – | – | – |

## `InputLatencyTracker`

```text
final class InputLatencyTracker
```

End-to-End-Input-Latenz-Profiler mit Rolling-Ringpuffer und Histogramm-Auswertung (`#2446`). Misst pro Frame die Zeitspannen zwischen OS/HID-Poll (`beginPoll()`), Start der Tick-Verarbeitung (`markTickStart()`), Abschluss der Simulation (`markSimulationEnd()`) und Präsentation via `SwapBuffers` (`markSwapBuffers()`) und stellt Live-Perzentile (`P50`, `P95`, `P99`) in Millisekunden bereit.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_WINDOW_CAPACITY` | `int` | `512` | Standardkapazität des rollierenden Messfensters in Frames. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InputLatencyTracker()` | Erzeugt einen Profiler mit Standard-Fenstergröße (`{@value #DEFAULT_WINDOW_CAPACITY}`). | – | – |
| `InputLatencyTracker(int windowCapacity)` | Erzeugt einen Profiler mit wählbarer Fenstergröße. | `windowCapacity`: Größe des Rolling-Fensters in Frames (`>= 1`) | – |
| `InputLatencyTracker(int windowCapacity, LongSupplier nanoClock)` | Erzeugt einen Profiler mit konfigurierbarer Fenstergröße und injizierbarer Nanosekunden-Uhr. | `windowCapacity`: Größe des Rolling-Fensters (`>= 1`)<br>`nanoClock`: monotone Zeitquelle in Nanosekunden | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void beginPoll()` | Markiert den Start des OS-/HID-Input-Polls für den laufenden Frame. | – | – | – |
| `void beginPoll(long nanos)` | Markiert den Start des OS-/HID-Input-Polls mit explizitem Zeitstempel. | `nanos`: monotoner Zeitstempel in ns | – | – |
| `void markTickStart()` | Markiert den Beginn der Fixed-Timestep-Tick-Verarbeitung. | – | – | – |
| `void markTickStart(long nanos)` | Markiert den Beginn der Tick-Verarbeitung mit explizitem Zeitstempel. | `nanos`: monotoner Zeitstempel in ns | – | – |
| `void markSimulationEnd()` | Markiert das Ende der Simulationsschritte vor dem Rendern. | – | – | – |
| `void markSimulationEnd(long nanos)` | Markiert das Ende der Simulationsschritte mit explizitem Zeitstempel. | `nanos`: monotoner Zeitstempel in ns | – | – |
| `void markSwapBuffers()` | Schließt die Frame-Messung unmittelbar nach `SwapBuffers` ab. | – | – | – |
| `void markSwapBuffers(long nanos)` | Schließt die Frame-Messung nach `SwapBuffers` mit explizitem Zeitstempel ab. | `nanos`: monotoner Zeitstempel in ns | – | – |
| `void recordSample(long pollNanos, long tickStartNanos, long simEndNanos, long swapNanos)` | Erfasst einen vollständigen Vier-Phasen-Messpunkt direkt in das Rolling-Fenster. | `pollNanos`: Zeitstempel des Input-Polls<br>`tickStartNanos`: Zeitstempel des Tick-Starts<br>`simEndNanos`: Zeitstempel des Simulationsendes<br>`swapNanos`: Zeitstempel der Präsentation (`SwapBuffers`) | – | – |
| `void recordEndToEndNanos(long totalNanos)` | Erfasst eine reine End-to-End-Latenzdauer in Nanosekunden. | `totalNanos`: gesamte Latenzdauer (`>= 0`) | – | – |
| `InputLatencyTracker.LatencySnapshot snapshot()` | Berechnet `P50`, `P95`, `P99` und die Phasenmittelwerte über das aktive Rolling-Fenster. | – | aktueller `LatencySnapshot` | – |
| `int[] histogramBuckets(double bucketWidthMs, int bucketCount)` | Erzeugt ein Rolling-Histogramm der End-to-End-Latenzen über das aktuelle Fenster. Der letzte Bucket sammelt alle Überlaufwerte oberhalb `(bucketCount - 1) * bucketWidthMs`. | `bucketWidthMs`: Breite jedes Buckets in Millisekunden (`> 0`)<br>`bucketCount`: Anzahl Buckets (`>= 1`) | Häufigkeiten je Bucket | – |
| `int sampleCount()` | Aktuelle Anzahl Messpunkte im Rolling-Fenster. | – | Anzahl Samples | – |
| `int windowCapacity()` | Konfigurierte Kapazität des Rolling-Fensters. | – | Fenstergröße in Frames | – |
| `void reset()` | Löscht alle bisherigen Messwerte. | – | – | – |

## `InputLatencyTracker.LatencySnapshot`

```text
static final record InputLatencyTracker.LatencySnapshot
```

Unveränderlicher Perzentil- und Phasen-Schnappschuss über das aktuelle Rolling-Fenster.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sampleCount` | `int` | Anzahl aktiver Messpunkte im Fenster |
| `p50Ms` | `double` | 50.-Perzentil (Median) der End-to-End-Latenz in ms |
| `p95Ms` | `double` | 95.-Perzentil der End-to-End-Latenz in ms |
| `p99Ms` | `double` | 99.-Perzentil der End-to-End-Latenz in ms |
| `minMs` | `double` | Minimalwert in ms |
| `maxMs` | `double` | Maximalwert in ms |
| `meanMs` | `double` | arithmetischer Mittelwert in ms |
| `pollToTickMeanMs` | `double` | mittlere Dauer OS/HID-Poll bis Tick-Start in ms |
| `tickToSimMeanMs` | `double` | mittlere Dauer Tick-Start bis Simulationsende in ms |
| `simToSwapMeanMs` | `double` | mittlere Dauer Simulationsende bis SwapBuffers in ms |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `EMPTY` | `InputLatencyTracker.LatencySnapshot` | – | Leerer Schnappschuss ohne Messpunkte. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LatencySnapshot(int sampleCount, double p50Ms, double p95Ms, double p99Ms, double minMs, double maxMs, double meanMs, double pollToTickMeanMs, double tickToSimMeanMs, double simToSwapMeanMs)` | – | `sampleCount`<br>`p50Ms`<br>`p95Ms`<br>`p99Ms`<br>`minMs`<br>`maxMs`<br>`meanMs`<br>`pollToTickMeanMs`<br>`tickToSimMeanMs`<br>`simToSwapMeanMs` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String formatOverlayLine()` | Formatiert eine kompakte Statuszeile mit `P50`, `P95` und `P99` in ms für das Studio-Live-Overlay. | – | formatierte Overlay-Zeile | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int sampleCount()` | – | – | – | – |
| `double p50Ms()` | – | – | – | – |
| `double p95Ms()` | – | – | – | – |
| `double p99Ms()` | – | – | – | – |
| `double minMs()` | – | – | – | – |
| `double maxMs()` | – | – | – | – |
| `double meanMs()` | – | – | – | – |
| `double pollToTickMeanMs()` | – | – | – | – |
| `double tickToSimMeanMs()` | – | – | – | – |
| `double simToSwapMeanMs()` | – | – | – | – |

## `InputManager`

```text
final class InputManager
```

Centralized GLFW input tracker supporting keyboard states, modifiers, Unicode text input, letterbox-mapped logical mouse coordinates, scroll deltas, and gamepad polling. Event handlers may also be invoked directly in headless environments and unit tests without an active native GLFW window.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `KEY_COUNT` | `int` | `349` | Number of addressable GLFW keyboard slots (`0..GLFW_KEY_LAST`). |
| `MOUSE_BUTTON_COUNT` | `int` | `8` | Number of supported mouse buttons (`0..7`). |
| `MAX_JOYSTICKS` | `int` | `16` | Number of GLFW joystick slots (`0..GLFW_JOYSTICK_LAST`). |
| `GAMEPAD_BUTTON_COUNT` | `int` | `15` | Number of standardized GLFW gamepad buttons (`0..GLFW_GAMEPAD_BUTTON_LAST`). |
| `GAMEPAD_AXIS_COUNT` | `int` | `6` | Number of standardized GLFW gamepad axes (`0..GLFW_GAMEPAD_AXIS_LAST`). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InputManager()` | Creates a new `InputManager` with default logical viewport bounds. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void attachToWindow(long windowHandle)` | Attaches GLFW keyboard, character, mouse, scroll, and focus callbacks to the given window. Any previously attached callbacks managed by this instance are detached first. | `windowHandle`: native GLFW window handle (must not be `0L`) | – | – |
| `void detachCallbacks()` | Detaches and frees any GLFW callbacks currently owned by this `InputManager`. | – | – | – |
| `void dispose()` | Releases all native GLFW callback resources. | – | – | – |
| `void setRawPointerListener(InputManager.RawPointerListener listener)` | Setzt den Empfänger roher Maus-Ereignisse (`null` entfernt ihn). | `listener`: Empfänger oder `null` | – | – |
| `InputManager.RawPointerListener getRawPointerListener()` | Liefert den Empfänger roher Maus-Ereignisse. | – | Empfänger oder `null` | – |
| `void completeFrameInput()` | Meldet dem `RawPointerListener`, dass alle Ereignisse des Frames eingegangen sind (nach GLFW-Polling und Barrierefreiheits-Bus, vor der Spiellogik). | – | – | – |
| `void beginFrame()` | Begins a new input frame, clearing stale edge transitions if `endFrame()` was not called on the previous iteration and polling connected GLFW gamepads when attached. | – | – | – |
| `void endFrame()` | Completes the current input frame by clearing edge-triggered press/release flags, resetting unconsumed scroll deltas, and latching the mouse delta baseline. | – | – | – |
| `void holdFrame()` | Beendet ein Bild ohne Simulationsschritt: Druck- und Loslassflanken bleiben fuer das naechste Bild stehen. Ohne das gingen Tastendruecke auf Bildschirmen ueber der Taktrate verloren. | – | – | – |
| `void pollGamepads()` | Polls GLFW gamepad states for all joystick slots (`0..GLFW_JOYSTICK_LAST`). | – | – | – |
| `void setVirtualGamepadSlot(int joystickId, boolean virtual)` | Markiert einen Joystick-Slot als virtuelles Gamepad (z. B. `AccessibilityInputBus`). Virtuelle Slots werden von `pollGamepads()` nicht getrennt, wenn GLFW dort kein Gerät meldet, damit gehaltene virtuelle Tasten keine erneuten Flanken erzeugen. | `joystickId`: joystick index in `0..MAX_JOYSTICKS-1`<br>`virtual`: `true`, um den Slot als virtuell zu markieren | – | – |
| `void updateGamepadState(int joystickId, boolean connected, boolean[] buttons, float[] axes)` | Updates a gamepad slot directly (useful for automated headless tests). | `joystickId`: joystick index in `0..MAX_JOYSTICKS-1`<br>`connected`: whether the gamepad is connected<br>`buttons`: button press states (up to `GAMEPAD_BUTTON_COUNT`)<br>`axes`: axis values (up to `GAMEPAD_AXIS_COUNT`) | – | – |
| `void onKey(int key, int scancode, int action, int mods)` | Processes a GLFW keyboard event. | `key`: GLFW key code<br>`scancode`: platform scancode<br>`action`: `GLFW#GLFW_PRESS`, `GLFW#GLFW_RELEASE`, or `GLFW#GLFW_REPEAT`<br>`mods`: modifier bitmask | – | – |
| `void onChar(int codepoint)` | Processes a Unicode character event from GLFW. | `codepoint`: Unicode code point | – | – |
| `void onMouseButton(int button, int action, int mods)` | Processes a GLFW mouse button event. | `button`: button index (`0..7`)<br>`action`: `GLFW#GLFW_PRESS` or `GLFW#GLFW_RELEASE`<br>`mods`: modifier bitmask | – | – |
| `void onMouseButtonWithTimestampNanos(int button, int action, int mods, long timestampNanos)` | Processes a GLFW mouse button event with an explicit monotonic timestamp for deterministic double-click (`<= 350 ms`, `<= 6 px`) and mechanical debounce filtering (`#0612`, `#0628`, `#0675`). | `button`: button index (`0..7`)<br>`action`: `GLFW#GLFW_PRESS` or `GLFW#GLFW_RELEASE`<br>`mods`: modifier bitmask<br>`timestampNanos`: monotonic event timestamp in nanoseconds | – | – |
| `void onCursorPos(double windowX, double windowY)` | Processes a cursor position update in window coordinates and maps it into logical canvas space. | `windowX`: cursor X coordinate in window space<br>`windowY`: cursor Y coordinate in window space | – | – |
| `void onScroll(double xOffset, double yOffset)` | Processes a scroll wheel offset event. | `xOffset`: horizontal scroll delta<br>`yOffset`: vertical scroll delta | – | – |
| `void onWindowFocus(boolean focused)` | Handles window focus changes, releasing stuck held keys/buttons when focus is lost. | `focused`: `true` if the window gained focus | – | – |
| `void setCursorCaptureSupported(boolean supported)` | Ob der Zeiger gefangen werden kann. Von sich aus nur mit angehaengtem GLFW-Fenster; Hosts ohne Maus (Touch) bleiben unberuehrt. Fuer Tests und eigene Hosts setzbar. | `supported`: `true`, wenn es eine Maus zum Fangen gibt | – | – |
| `void setCursorCaptured(boolean captured)` | Faengt den Mauszeiger (`GLFW_CURSOR_DISABLED`) oder gibt ihn frei. Gefangen meldet die logische Zeigerposition die Flaechenmitte, die Bewegung sammelt `consumeLookDelta()`. Ohne Fensterfokus oder ohne Unterstuetzung bleibt der Zeiger frei. | `captured`: gewuenschter Zustand | – | – |
| `boolean isCursorCaptured()` | Ob der Zeiger gerade gefangen ist. | – | `true`, solange die Maus zum Umsehen dient | – |
| `double[] consumeLookDelta()` | Liefert die seit dem letzten Aufruf gesammelte Bewegung des gefangenen Zeigers und leert sie. | – | `{dx, dy}` in logischen Pixeln | – |
| `boolean isKeyDown(int key)` | Returns whether the specified GLFW key is currently held down. | `key`: GLFW key constant | `true` if held down | – |
| `boolean wasKeyJustPressed(int key)` | Returns whether the specified GLFW key transitioned from up to down during the current frame. | `key`: GLFW key constant | `true` if pressed this frame | – |
| `boolean wasKeyJustReleased(int key)` | Returns whether the specified GLFW key transitioned from down to up during the current frame. | `key`: GLFW key constant | `true` if released this frame | – |
| `boolean isShiftDown()` | Returns whether either Left or Right Shift is currently held. | – | `true` if Shift is pressed | – |
| `boolean isCtrlDown()` | Returns whether either Left or Right Control is currently held. | – | `true` if Control is pressed | – |
| `boolean isAltDown()` | Returns whether either Left or Right Alt is currently held. | – | `true` if Alt is pressed | – |
| `boolean isSuperDown()` | Returns whether either Left or Right Super (Command/Windows) is currently held. | – | `true` if Super is pressed | – |
| `String drainTypedChars()` | Drains and clears all queued Unicode characters typed since the previous drain. | – | typed Unicode characters in arrival order (empty string if none) | – |
| `void setLogicalSize(int logicalWidth, int logicalHeight)` | Sets the logical coordinate dimensions used for mouse viewport projection (default `1920x1080`). | `logicalWidth`: logical canvas width (must be `> 0`)<br>`logicalHeight`: logical canvas height (must be `> 0`) | – | – |
| `void setViewport(double vpX, double vpY, double vpW, double vpH)` | Sets the active viewport rectangle in window coordinates for letterbox/pillarbox mouse mapping. | `vpX`: viewport left edge in window coordinates<br>`vpY`: viewport top edge in window coordinates<br>`vpW`: viewport width in window coordinates<br>`vpH`: viewport height in window coordinates | – | – |
| `void updateLetterboxViewport(int windowWidth, int windowHeight)` | Computes and applies an aspect-preserving letterbox/pillarbox viewport for the given window size. | `windowWidth`: window width in window coordinates<br>`windowHeight`: window height in window coordinates | – | – |
| `double windowToLogicalX(double windowX)` | Maps a window-space X coordinate into logical canvas coordinates using the active viewport. | `windowX`: X coordinate in window space | corresponding logical X coordinate | – |
| `double windowToLogicalY(double windowY)` | Maps a window-space Y coordinate into logical canvas coordinates using the active viewport. | `windowY`: Y coordinate in window space | corresponding logical Y coordinate | – |
| `double getWindowMouseX()` | Returns the raw window-space cursor X coordinate. | – | window mouse X | – |
| `double getWindowMouseY()` | Returns the raw window-space cursor Y coordinate. | – | window mouse Y | – |
| `double getLogicalMouseX()` | Returns the cursor X coordinate mapped into logical canvas coordinates (`0..logicalWidth` inside viewport). | – | logical mouse X | – |
| `double getLogicalMouseY()` | Returns the cursor Y coordinate mapped into logical canvas coordinates (`0..logicalHeight` inside viewport). | – | logical mouse Y | – |
| `double getClampedLogicalMouseX()` | Returns the logical mouse X coordinate clamped to `[0, logicalWidth]`. | – | clamped logical mouse X | – |
| `double getClampedLogicalMouseY()` | Returns the logical mouse Y coordinate clamped to `[0, logicalHeight]`. | – | clamped logical mouse Y | – |
| `double getMouseDeltaX()` | Returns logical cursor movement along X since the previous frame. | – | logical mouse delta X | – |
| `double getMouseDeltaY()` | Returns logical cursor movement along Y since the previous frame. | – | logical mouse delta Y | – |
| `boolean isMouseInsideViewport()` | Returns whether the cursor is currently inside the active letterboxed canvas viewport. | – | `true` if inside `[0, logicalWidth] x [0, logicalHeight]` | – |
| `boolean isMouseButtonDown(int button)` | Returns whether the specified mouse button (`0..7`) is currently held down. | `button`: mouse button index (`0..7`) | `true` if held down | – |
| `boolean wasMouseButtonJustPressed(int button)` | Returns whether the specified mouse button (`0..7`) was pressed during this frame. | `button`: mouse button index (`0..7`) | `true` if pressed this frame | – |
| `boolean wasMouseButtonJustReleased(int button)` | Returns whether the specified mouse button (`0..7`) was released during this frame. | `button`: mouse button index (`0..7`) | `true` if released this frame | – |
| `double getScrollX()` | Returns the accumulated horizontal scroll delta without consuming it. | – | horizontal scroll delta | – |
| `double getScrollY()` | Returns the accumulated vertical scroll delta without consuming it. | – | vertical scroll delta | – |
| `double consumeScrollX()` | Returns and resets the accumulated horizontal scroll delta. | – | consumed horizontal scroll delta | – |
| `double consumeScrollY()` | Returns and resets the accumulated vertical scroll delta. | – | consumed vertical scroll delta | – |
| `boolean isGamepadConnected()` | Returns whether at least one GLFW-mapped gamepad is currently connected. | – | `true` if a gamepad is active | – |
| `boolean isGamepadConnected(int joystickId)` | Returns whether the specified joystick slot is connected as a recognized gamepad. | `joystickId`: joystick slot index (`0..15`) | `true` if connected | – |
| `int getActiveGamepadId()` | Returns the lowest connected gamepad joystick index, or `-1` if none is connected. | – | active gamepad index or `-1` | – |
| `boolean isGamepadButtonDown(int button)` | Returns whether a gamepad button is held down on the active gamepad. | `button`: GLFW gamepad button constant (`0..14`) | `true` if held down | – |
| `boolean isGamepadButtonDown(int joystickId, int button)` | Returns whether a gamepad button is held down on the specified joystick slot. | `joystickId`: joystick slot index (`0..15`)<br>`button`: GLFW gamepad button constant (`0..14`) | `true` if held down | – |
| `boolean wasGamepadButtonJustPressed(int button)` | Returns whether a gamepad button transitioned to pressed on the active gamepad this frame. | `button`: GLFW gamepad button constant (`0..14`) | `true` if pressed this frame | – |
| `boolean wasGamepadButtonJustReleased(int button)` | Returns whether a gamepad button transitioned to released on the active gamepad this frame. | `button`: GLFW gamepad button constant (`0..14`) | `true` if released this frame | – |
| `float getGamepadAxis(int axis)` | Returns the deadzone-filtered axis value on the active gamepad. | `axis`: GLFW gamepad axis constant (`0..5`) | axis value in `[-1.0, 1.0]`, or `0.0` inside deadzone or if disconnected | – |
| `float getGamepadAxis(int joystickId, int axis)` | Returns the deadzone-filtered axis value on the specified gamepad slot. | `joystickId`: joystick slot index (`0..15`)<br>`axis`: GLFW gamepad axis constant (`0..5`) | axis value in `[-1.0, 1.0]` with deadzone applied | – |
| `float getRawGamepadAxis(int joystickId, int axis)` | Returns the raw unfiltered axis value on the specified gamepad slot. | `joystickId`: joystick slot index (`0..15`)<br>`axis`: GLFW gamepad axis constant (`0..5`) | raw axis value or `0.0f` if invalid/disconnected | – |
| `void setGamepadDeadzone(float gamepadDeadzone)` | Sets the analog stick deadzone threshold used by `getGamepadAxis(int)`. | `gamepadDeadzone`: deadzone threshold in `[0.0, 1.0)` | – | – |
| `float getGamepadDeadzone()` | Returns the configured analog stick deadzone threshold. | – | deadzone threshold | – |
| `void reset()` | Resets all held keys, buttons, typed character buffer, scroll deltas, and gamepad states. | – | – | – |
| `boolean isMouseDoubleClicked(int button)` | Returns whether a double-click occurred on `button` in the current frame (within 350 ms and 6 px radius) (`#0612`). | `button`: mouse button index (`0..7`) | `true` if double-clicked this frame | – |
| `void setMinClickIntervalMs(int minClickIntervalMs)` | Sets minimum click interval for mechanical switch debounce in `[0, 80]` ms (`#0628`). | `minClickIntervalMs`: debounce interval in milliseconds | – | – |
| `int getMinClickIntervalMs()` | Returns active mouse debounce threshold in milliseconds (`#0628`). | – | debounce interval ms | – |
| `void armBootGhostSuppression(int... heldKeys)` | Suppresses keys currently held at engine boot (such as launch-command `Enter`) until released (`#0656`). | `heldKeys`: optional extra keys considered held at launch | – | – |
| `void onGamepadHotPlug(int joystickId, boolean connected, String deviceName)` | Processes a GLFW joystick hot-plug connect/disconnect notification (`#0600`). | `joystickId`: slot index (`0..MAX_JOYSTICKS-1`)<br>`connected`: `true` when connected, `false` when disconnected<br>`deviceName`: optional device display name | – | – |
| `void setGamepadConnectionListener(InputManager.GamepadConnectionListener listener)` | Registers a listener notified on gamepad hot-plug connect/disconnect (`#0600`). | `listener`: connection callback (nullable to clear) | – | – |
| `void setTraceEnabled(boolean enabled, Consumer<String> sink)` | Enables or disables zero-overhead input trace logging for `--trace-input` (`#0639`). | `enabled`: `true` to emit timestamped traces<br>`sink`: output consumer receiving formatted lines (nullable) | – | – |
| `boolean isTraceEnabled()` | Returns whether input tracing is currently enabled. | – | `true` if tracing is enabled | – |
| `List<InputManager.TimestampedInputEvent> getFrameInputEvents()` | Returns immutable list of sub-frame timestamped events recorded during the active frame (`#0675`). | – | timestamped frame input events | – |

## `InputManager.GamepadConnectionListener`

```text
static interface InputManager.GamepadConnectionListener
```

Callback receiving gamepad hot-plug connect/disconnect notifications (`#0600`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onConnectionChanged(int joystickId, boolean connected, String deviceName)` | Invoked when a gamepad is connected or disconnected. | `joystickId`: slot index<br>`connected`: `true` when connected<br>`deviceName`: resolved controller name | – | – |

## `InputManager.RawPointerListener`

```text
static interface InputManager.RawPointerListener
```

Optionaler Empfänger roher GLFW-Maus-Ereignisse in Fensterkoordinaten (Punkte), z. B. die `platform.GlfwPointerBridge` in die `PointerFrameStream`-Pipeline (P0-Welle 9b, `#2427`). Die Aufrufe erfolgen synchron aus den `on*`-Handlern dieses `InputManager`s; die bestehende Maus-Auswertung bleibt unverändert.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onCursor(double windowX, double windowY, int buttonMask, long timestampNanos)` | Cursor-Bewegung. | `windowX`: X in Fensterpunkten<br>`windowY`: Y in Fensterpunkten<br>`buttonMask`: gedrückte Maustasten als Bitmaske (`1 << button`)<br>`timestampNanos`: Zeitstempel | – | – |
| `void onButton(int button, boolean pressed, double windowX, double windowY, int buttonMask, long timestampNanos)` | Maustaste gedrückt oder losgelassen (nach Debounce-Filter). | `button`: Tastenindex<br>`pressed`: `true` beim Drücken<br>`windowX`: aktuelle Cursor-X in Fensterpunkten<br>`windowY`: aktuelle Cursor-Y in Fensterpunkten<br>`buttonMask`: gedrückte Maustasten nach dem Ereignis<br>`timestampNanos`: Zeitstempel | – | – |
| `void onWindowSize(int windowWidth, int windowHeight)` | Fenstergröße geändert (Letterbox-Neuberechnung). | `windowWidth`: Breite in Fensterpunkten<br>`windowHeight`: Höhe in Fensterpunkten | – | – |
| `void onFrameInputComplete()` | Alle Ereignisse des aktuellen Frames sind eingegangen (`completeFrameInput()`). | – | – | – |

## `InputManager.TimestampedInputEvent`

```text
static final record InputManager.TimestampedInputEvent
```

Sub-frame input event stamped for deterministic ordering and telemetry (`#0675`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `String` | event category (`"KEY"`, `"MOUSE"`, `"GAMEPAD"`) |
| `code` | `int` | key/button/slot code |
| `action` | `int` | GLFW action code |
| `timestampNanos` | `long` | monotonic timestamp in nanoseconds |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TimestampedInputEvent(String kind, int code, int action, long timestampNanos)` | – | `kind`<br>`code`<br>`action`<br>`timestampNanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String kind()` | – | – | – | – |
| `int code()` | – | – | – | – |
| `int action()` | – | – | – | – |
| `long timestampNanos()` | – | – | – | – |

## `InputReplayStream`

```text
final class InputReplayStream
```

Tick-genaue Aufzeichnung aller Spieler-Inputs, Choice-Indizes und PRNG-Abrufe eines `DeterministicGameLoop` (`#2227`). Events sind nach Tick sortiert und tragen einen 64-Bit-Wert. Das Binärformat `KIR1` ist kompakt (Tick-Deltas und ZigZag-Werte als LEB128-Varints) und plattformunabhängig.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InputReplayStream(long seed)` | Erzeugt einen leeren Stream. | `seed`: PRNG-Seed der Aufzeichnung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void recordInput(long tick, int action, int value)` | Zeichnet einen Spieler-Input auf. | `tick`: aktueller Tick<br>`action`: Aktions-Code<br>`value`: Aktions-Wert | – | – |
| `void recordChoice(long tick, int index)` | Zeichnet einen Choice-Index auf. | `tick`: aktueller Tick<br>`index`: gewählter Index | – | – |
| `void recordRandom(long tick, long value)` | Zeichnet einen PRNG-Abruf auf. | `tick`: aktueller Tick<br>`value`: gelieferter Wert | – | – |
| `void completeTick(long tick)` | Markiert einen Tick als vollständig aufgezeichnet. | `tick`: abgeschlossener Tick | – | – |
| `void append(InputReplayStream.Event event)` | Fügt ein Ereignis an (Ticks müssen monoton steigen). | `event`: Ereignis | – | – |
| `long seed()` | Seed der Aufzeichnung. | – | PRNG-Seed | – |
| `long tickCount()` | Anzahl vollständig aufgezeichneter Ticks. | – | Tick-Anzahl | – |
| `List<InputReplayStream.Event> events()` | Unveränderliche Sicht auf alle Ereignisse. | – | Ereignisse in Tick-Reihenfolge | – |
| `byte[] toBytes()` | Serialisiert den Stream (`KIR1`). | – | Binärdarstellung | – |
| `static InputReplayStream fromBytes(byte[] data)` | Liest einen serialisierten Stream. | `data`: Binärdarstellung | Stream | – |

## `InputReplayStream.Event`

```text
static final record InputReplayStream.Event
```

Ein aufgezeichnetes Ereignis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tick` | `long` | Logik-Tick |
| `kind` | `InputReplayStream.Kind` | Ereignisart |
| `value` | `long` | Ereigniswert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Event(long tick, InputReplayStream.Kind kind, long value)` | – | `tick`<br>`kind`<br>`value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int action()` | Aktions-Code eines `Kind#INPUT`-Events. | – | Aktions-Code | – |
| `int inputValue()` | Aktions-Wert eines `Kind#INPUT`-Events. | – | Wert (z. B. 1 = gedrückt, 0 = losgelassen, Achsenwert) | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long tick()` | – | – | – | – |
| `InputReplayStream.Kind kind()` | – | – | – | – |
| `long value()` | – | – | – | – |

## `InputReplayStream.Kind`

```text
static final enum InputReplayStream.Kind
```

Art eines aufgezeichneten Ereignisses.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INPUT` | Spieler-Input; Wert = `(action << 32) \| (value & 0xFFFFFFFF)`. |
| `CHOICE` | Gewählter Choice-Index. |
| `RANDOM` | Vom deterministischen PRNG gelieferter 64-Bit-Wert. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static InputReplayStream.Kind[] values()` | – | – | – | – |
| `static InputReplayStream.Kind valueOf(String name)` | – | `name` | – | – |

## `InputSnapshotRingBuffer`

```text
final class InputSnapshotRingBuffer
```

Deterministischer, bit-gepackter Input-Ringpuffer für Rollback-Snapshots (`#2423`). Hält die letzten `capacity()` Ticks (Standard `DEFAULT_DEPTH` = 64) als Struktur-von-Arrays: Tick, 64-Bit-Tastenmaske, 16-Bit-quantisierte Achsen und CRC32. `record(long, long, float[])` ist nach der Konstruktion allokationsfrei. Der Puffer wird pro Simulations-Tick befüllt, nicht pro Render-Frame; Lockstep-, Rollback- und Replay-Code liest über `snapshot(long)` bzw. allokationsfrei über `mask(long)` und `rawAxis(long, int)`. Serialisierung (`toBytes()`): `magic "KIRB", capacity:u16, axisCount:u16, count:u16` gefolgt von `count` Snapshots im Format von `InputFrameSnapshot` (ältester zuerst).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_DEPTH` | `int` | `64` | Standard-Tiefe (Ticks). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InputSnapshotRingBuffer(int axisCount)` | Erzeugt einen Puffer mit `DEFAULT_DEPTH` Ticks. | `axisCount`: Achsenzahl je Tick | – |
| `InputSnapshotRingBuffer(int capacity, int axisCount)` | Erzeugt einen Puffer. | `capacity`: Tiefe in Ticks (Zweierpotenz, `2..32768`)<br>`axisCount`: Achsenzahl je Tick (`0..``InputFrameSnapshot#MAX_AXES`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void record(long tick, long buttonMask, float[] axisValues)` | Zeichnet einen Tick auf (allokationsfrei). Ticks müssen streng monoton steigen; Lücken sind erlaubt. | `tick`: Simulations-Tick<br>`buttonMask`: Tastenmaske<br>`axisValues`: Achsenwerte (mindestens `axisCount()` Einträge) | – | `IllegalArgumentException`: bei nicht monotonem Tick oder zu wenigen Achsen |
| `void put(InputFrameSnapshot snapshot)` | Übernimmt einen bereits quantisierten, verifizierten Snapshot (z. B. vom Netzwerk oder aus einem Replay). | `snapshot`: Snapshot | – | `IllegalArgumentException`: bei CRC-Fehler, falscher Achsenzahl oder nicht monotonem Tick |
| `boolean contains(long tick)` | Ob der Tick noch im Puffer liegt. | `tick`: Tick | `true`, wenn verfügbar | – |
| `long mask(long tick)` | Tastenmaske eines Ticks (allokationsfrei). | `tick`: Tick | Maske | `IllegalArgumentException`: wenn der Tick nicht (mehr) vorliegt |
| `short rawAxis(long tick, int index)` | Quantisierte Achse eines Ticks (allokationsfrei). | `tick`: Tick<br>`index`: Achsenindex | quantisierter Wert | `IllegalArgumentException`: wenn der Tick nicht (mehr) vorliegt |
| `InputFrameSnapshot snapshot(long tick)` | Snapshot eines Ticks. | `tick`: Tick | Snapshot | `IllegalArgumentException`: wenn der Tick nicht (mehr) vorliegt |
| `long oldestTick()` | Ältester verfügbarer Tick oder `-1`. | – | Tick | – |
| `long newestTick()` | Neuester Tick oder `-1`. | – | Tick | – |
| `int size()` | Anzahl verfügbarer Ticks. | – | Anzahl | – |
| `int capacity()` | Tiefe. | – | Kapazität in Ticks | – |
| `int axisCount()` | Achsenzahl je Tick. | – | Achsenzahl | – |
| `byte[] toBytes()` | Serialisiert alle verfügbaren Ticks (ältester zuerst). | – | Bytes | – |
| `static InputSnapshotRingBuffer fromBytes(byte[] data)` | Stellt einen Puffer aus `toBytes()` wieder her; jeder Snapshot wird per CRC32 geprüft. | `data`: Bytes | Puffer | `IllegalArgumentException`: bei Formatfehlern oder CRC-Fehlern |

## `InputWorkflowAndMacroServices`

```text
final class InputWorkflowAndMacroServices
```

Input priority routing stack, \`.vinput\` deterministic macro recorder/player, UI &amp; dialogue input guards (anti-typo-skip, escape/right-click flow, UTF-32/IME sanitization, hotspot/grid/slider/radial/text interactions, Konami sequence detector, hover sound debounce, and tutorial hint fading) (`#0616`–`#0618`, `#0621`, `#0624`, `#0625`, `#0629`, `#0633`, `#0634`, `#0636`, `#0641`, `#0648`, `#0649`, `#0651`, `#0652`, `#0654`, `#0655`, `#0657`–`#0659`, `#0661`, `#0663`–`#0667`, `#0673`, `#0677`, `#0679`).

## `InputWorkflowAndMacroServices.DialogueAndUiInputGuards`

```text
static final class InputWorkflowAndMacroServices.DialogueAndUiInputGuards
```

Collection of UI/Dialogue input guards and ergonomic interactions covering `#0617`, `#0621`, `#0624`, `#0629`, `#0633`, `#0634`, `#0641`, `#0648`, `#0649`, `#0652`, `#0654`, `#0655`, `#0658`, `#0659`, `#0661`, `#0663`–`#0667`, `#0677`, `#0679`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DialogueAndUiInputGuards()` | Creates a `DialogueAndUiInputGuards` helper. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double clampSleepDelta(double dtSeconds)` | Clamps large delta-time spikes caused by laptop sleep/screensaver to `0.05 s` (`#0661`). | `dtSeconds`: raw elapsed seconds | safe physics/animation delta in `[0.0, 0.05]` | – |
| `static String sanitizePlayerTextInput(String rawInput, int maxChars)` | Filters out ISO/ASCII control characters (` ..`) while preserving valid UTF-32 codepoints including CJK/Emoji surrogate pairs (`#0624`, `#0652`). | `rawInput`: candidate player text input<br>`maxChars`: maximum permitted UTF-16 length | sanitized UTF-8/UTF-32 safe string | – |
| `static boolean isAdvanceAllowedAfterGuard(long msSinceTransition, long guardMs)` | Enforces a 250 ms post-typewriter-completion lock preventing accidental double-advance clicks (`#0617`), plus a 200 ms guard after opening a `menu:` choice screen (`#0629`). | `msSinceTransition`: elapsed ms since typewriter completion or menu open<br>`guardMs`: required lock duration (e.g. `250` or `200`) | `true` if advance/confirm is permitted | – |
| `static int resolveInitialChoiceFocus(boolean autoFocusFirstChoice, int choiceCount)` | Computes initial keyboard/gamepad choice focus index when opening `menu:` (`#0629`). | `autoFocusFirstChoice`: preference flag<br>`choiceCount`: number of visible choices | `0` when auto-focus enabled and choices exist, otherwise `-1` | – |
| `static double normalizeScrollDelta(double rawScrollDelta, double multiplier)` | Normalizes scroll deltas across macOS high-res trackpads (tiny +-0.1 deltas) and discrete mouse wheels (+-1.0) (`#0634`). | `rawScrollDelta`: raw GLFW scroll delta<br>`multiplier`: user sensitivity multiplier | normalized pixel/row scroll offset | – |
| `static int stepGridFocus(int currentIndex, int columns, int totalItems, int dCol, int dRow, boolean wrapAround)` | Computes 2D grid navigation step index supporting optional row wrap-around (`#0641`). | `currentIndex`: current 0-based slot index<br>`columns`: number of grid columns (`>= 1`)<br>`totalItems`: total visible items (`>= 1`)<br>`dCol`: column delta (-1, 0, +1)<br>`dRow`: row delta (-1, 0, +1)<br>`wrapAround`: whether moving past end of row wraps sequentially | next 0-based slot index | – |
| `static int resolveRadialSector(double dx, double dy, int sectorCount)` | Computes radial wheel sector index from vector `(dx, dy)` (`#0658`). | `dx`: horizontal vector from wheel center<br>`dy`: vertical vector from wheel center<br>`sectorCount`: number of sectors (`>= 2`) | selected sector index `[0, sectorCount)`, or `-1` inside dead center | – |
| `static double computeMagneticPointerSpeed(double baseSpeedPxSec, boolean nearHotspot)` | Applies 40% slowdown hotspot magnetism to virtual gamepad cursor speed near hotspots (`#0667`). | `baseSpeedPxSec`: nominal pointer speed<br>`nearHotspot`: `true` when within magnetism radius | adjusted pointer speed in px/s | – |

## `InputWorkflowAndMacroServices.DialogueAndUiInputGuards.MultilineCursorTracker`

```text
static final class InputWorkflowAndMacroServices.DialogueAndUiInputGuards.MultilineCursorTracker
```

Preserves preferred cursor column across vertical line moves in multiline notes (`#0666`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MultilineCursorTracker()` | Creates a `MultilineCursorTracker`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setHorizontal(int targetCol, List<String> lines)` | Moves cursor horizontally, updating preferred column. | `targetCol`: target horizontal column<br>`lines`: text lines | – | – |
| `void moveVertical(int deltaLines, List<String> lines)` | Moves cursor vertically while preserving `preferredColumn` across shorter lines (`#0666`). | `deltaLines`: vertical line step (-1 up, +1 down)<br>`lines`: text lines | – | – |
| `int getLine()` | Returns current 0-based line index. | – | line index | – |
| `int getColumn()` | Returns current 0-based column index. | – | column index | – |

## `InputWorkflowAndMacroServices.DialogueAndUiInputGuards.SecretSequenceDetector`

```text
static final class InputWorkflowAndMacroServices.DialogueAndUiInputGuards.SecretSequenceDetector
```

Matches Konami / secret code key sequences cleanly and notifies listener once completed (`#0665`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SecretSequenceDetector(int... targetSequence)` | Creates a `SecretSequenceDetector` for `targetSequence`. | `targetSequence`: expected ordered GLFW key code sequence | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean onKeyPressed(int keyCode)` | Feeds a newly pressed key code, returning `true` at exact sequence completion (`#0665`). | `keyCode`: GLFW key code pressed | `true` if complete sequence matched | – |

## `InputWorkflowAndMacroServices.DialogueAndUiInputGuards.SliderDragCapture`

```text
static final class InputWorkflowAndMacroServices.DialogueAndUiInputGuards.SliderDragCapture
```

Stateful slider drag tracker continuing drag capture smoothly even when cursor leaves bar (`#0655`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SliderDragCapture()` | Creates a `SliderDragCapture`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float update(boolean mouseDown, boolean pointerOver, double cursorX, double barX, double barWidth)` | Updates slider drag capture state. | `mouseDown`: current mouse down state<br>`pointerOver`: whether cursor hit slider on mouse press<br>`cursorX`: logical cursor X<br>`barX`: slider left X<br>`barWidth`: slider width | normalized value in `[0, 1]` | – |
| `boolean isDragging()` | Returns whether slider drag is currently captured. | – | `true` while dragging | – |

## `InputWorkflowAndMacroServices.DialogueAndUiInputGuards.StudioAndHudHelpers`

```text
static final class InputWorkflowAndMacroServices.DialogueAndUiInputGuards.StudioAndHudHelpers
```

Hover sound cue debouncer enforcing &gt;= 50 ms spacing (`#0664`), debug ADV/NVL toggle (`#0621`), studio middle-click inspector (`#0663`), Shift+G quick-jump filter (`#0654`), Tab studio column cycling (`#0679`), tutorial pill dimming (`#0677`), and ImageMap hotspot Tab cycle (`#0633`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StudioAndHudHelpers()` | Creates a `StudioAndHudHelpers` instance. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean tryPlayHoverCue(long nowMs)` | Checks 50 ms hover cue cooldown (`#0664`). | `nowMs`: current monotonic time ms | `true` if hover sound may play | – |
| `boolean updateArenaTutorialHint(double dx, double dy)` | Dims/hides WASD first-contact tutorial pill as soon as player moves (`dx != 0`) (`#0677`). | `dx`: horizontal movement delta<br>`dy`: vertical movement delta | `true` if tutorial hint remains highlighted | – |
| `static String toggleDialogueModeIfDebug(boolean isDebugMode, String currentMode)` | Evaluates debug-only ADV/NVL toggle returning target mode when debug mode is active (`#0621`). | `isDebugMode`: `true` only in studio/debug builds<br>`currentMode`: current mode (`"ADV"` or `"NVL"`) | toggled mode, or unchanged when in release mode | – |
| `static List<String> filterLabelsForQuickJump(List<String> allLabels, String query)` | Filters story labels case-insensitively for studio `Shift+G` quick-jump (`#0654`). | `allLabels`: available labels<br>`query`: search filter string | matching labels in order | – |
| `int cycleStudioPanelFocus(boolean reverse, int panelCount)` | Cycles focus across Studio panels via `Tab` / `Shift+Tab` (`#0679`) or ImageMap hotspots (`#0633`). | `reverse`: `true` for backward Shift+Tab<br>`panelCount`: total focusable panels | active 0-based panel index | – |
| `Optional<String> cycleHotspotFocus(boolean reverse, List<String> hotspotNames)` | Cycles keyboard Tab focus through defined `ImageMap` hotspots (`#0633`). | `reverse`: backward direction flag<br>`hotspotNames`: ordered hotspot labels | active hotspot screen-reader label | – |
| `static boolean inspectWidgetOnMiddleClick(boolean isStudioMode, String widgetName, String screenName, double logicalX, double logicalY, Consumer<String> logSink)` | Logs middle-click widget inspect details strictly inside studio debug mode (`#0663`). | `isStudioMode`: whether running inside studio preview<br>`widgetName`: hit widget identifier<br>`screenName`: active screen name<br>`logicalX`: logical X<br>`logicalY`: logical Y<br>`logSink`: studio console sink | `true` if logged | – |
| `static boolean isScreenshotHotkeyPressed(InputManager input)` | Checks screenshot hotkey (`F10` or `PrintScreen`) independently of QuickMenu (`#0648`). | `input`: input manager | `true` when screenshot should trigger this frame | – |
| `static InputWorkflowAndMacroServices.InputMacroRecorderAndPlayer.ArenaPosition alignDragHotspot(double logicalCursorX, double logicalCursorY, double hotspotOffsetX, double hotspotOffsetY)` | Aligns carried drag item relative to cursor hotspot in letterboxed logical space (`#0659`). | `logicalCursorX`: logical pointer X<br>`logicalCursorY`: logical pointer Y<br>`hotspotOffsetX`: item hotspot X offset<br>`hotspotOffsetY`: item hotspot Y offset | top-left aligned position as `InputMacroRecorderAndPlayer.ArenaPosition` | – |

## `InputWorkflowAndMacroServices.DialogueAndUiInputGuards.VirtualKeyboardState`

```text
static final class InputWorkflowAndMacroServices.DialogueAndUiInputGuards.VirtualKeyboardState
```

Controller-friendly on-screen virtual keyboard state for `input` prompts (`#0649`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VirtualKeyboardState()` | Creates an empty `VirtualKeyboardState`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void typeGlyph(String glyph, int maxChars)` | Inserts character filtered through `sanitizePlayerTextInput`. | `glyph`: selected glyph string<br>`maxChars`: maximum buffer length | – | – |
| `void backspace()` | Deletes last Unicode codepoint if non-empty. | – | – | – |
| `String confirm()` | Confirms current text buffer. | – | finalized sanitized text | – |
| `String getText()` | Returns current buffer contents. | – | buffer string | – |
| `boolean isConfirmed()` | Returns whether user confirmed virtual keyboard input. | – | `true` if confirmed | – |

## `InputWorkflowAndMacroServices.EscapeAction`

```text
static final enum InputWorkflowAndMacroServices.EscapeAction
```

Escape / right-click resolution action (`#0625`, `#0638`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RESTORE_HIDDEN_HUD` | Re-show hidden HUD before opening menu. |
| `CLOSE_MODAL` | Close topmost open modal/subscreen. |
| `TRIGGER_ROLLBACK` | Trigger dialogue rollback (when right-click behavior is ROLLBACK). |
| `OPEN_MENU` | Open game pause / main menu. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static InputWorkflowAndMacroServices.EscapeAction[] values()` | – | – | – | – |
| `static InputWorkflowAndMacroServices.EscapeAction valueOf(String name)` | – | `name` | – | – |

## `InputWorkflowAndMacroServices.InputLayer`

```text
static final enum InputWorkflowAndMacroServices.InputLayer
```

Layered input routing tiers ensuring modals block arena &amp; dialogue cleanly (`#0618`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SCREEN_MODAL` | Top modal overlay (Input dialog, Confirm modal, Settings overlay). |
| `DEBUG_OVERLAY` | Studio debug / flow-jump overlay. |
| `ARENA` | Interactive WASD / 3D arena gameplay. |
| `DIALOGUE` | Visual novel dialogue and choices. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static InputWorkflowAndMacroServices.InputLayer[] values()` | – | – | – | – |
| `static InputWorkflowAndMacroServices.InputLayer valueOf(String name)` | – | `name` | – | – |
| `int rank()` | Returns numeric priority rank where larger numbers win dispatch priority. | – | priority rank | – |

## `InputWorkflowAndMacroServices.InputMacroRecorderAndPlayer`

```text
static final class InputWorkflowAndMacroServices.InputMacroRecorderAndPlayer
```

Deterministic \`.vinput\` frame-by-frame input recording &amp; headless arena replay player (`#0616`, `#0673`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InputMacroRecorderAndPlayer()` | Creates a new `InputMacroRecorderAndPlayer`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void captureFrame(double dtSeconds, List<Integer> keysDown, double mouseX, double mouseY)` | Captures one frame of active input into the recording buffer. | `dtSeconds`: frame delta seconds<br>`keysDown`: keys held during frame<br>`mouseX`: logical cursor X<br>`mouseY`: logical cursor Y | – | – |
| `String exportVinputJson(String scenarioName)` | Serializes captured frames into \`.vinput\` UTF-8 JSON (`#0616`). | `scenarioName`: scenario identifier | \`.vinput\` JSON string | – |
| `static InputWorkflowAndMacroServices.InputMacroRecorderAndPlayer.MacroRecording parseVinputJson(String vinputJson)` | Parses a \`.vinput\` JSON recording (`#0616`). | `vinputJson`: \`.vinput\` JSON payload | parsed `MacroRecording` | – |
| `static InputWorkflowAndMacroServices.InputMacroRecorderAndPlayer.ArenaPosition replayArena(InputWorkflowAndMacroServices.InputMacroRecorderAndPlayer.MacroRecording recording, double speedPxSec, double startX, double startY)` | Replays a `MacroRecording` against an arena simulation deterministically (`#0616`, `#0673`). | `recording`: parsed macro recording<br>`speedPxSec`: player WASD movement speed in px/sec<br>`startX`: starting X<br>`startY`: starting Y | deterministic final `ArenaPosition` | – |

## `InputWorkflowAndMacroServices.InputMacroRecorderAndPlayer.ArenaPosition`

```text
static final record InputWorkflowAndMacroServices.InputMacroRecorderAndPlayer.ArenaPosition
```

Minimal deterministic 2D arena state for fast headless macro regression checks (`#0673`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | horizontal position in pixels |
| `y` | `double` | vertical position in pixels |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ArenaPosition(double x, double y)` | – | `x`<br>`y` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |

## `InputWorkflowAndMacroServices.InputMacroRecorderAndPlayer.MacroFrame`

```text
static final record InputWorkflowAndMacroServices.InputMacroRecorderAndPlayer.MacroFrame
```

Single recorded input frame.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `frameIndex` | `int` | zero-based frame counter |
| `dtSeconds` | `double` | fixed timestep delta in seconds |
| `keysDown` | `List<Integer>` | sorted list of pressed GLFW key codes |
| `mouseX` | `double` | logical mouse X |
| `mouseY` | `double` | logical mouse Y |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MacroFrame(int frameIndex, double dtSeconds, List<Integer> keysDown, double mouseX, double mouseY)` | Defensively copies keysDown. | `frameIndex`<br>`dtSeconds`<br>`keysDown`<br>`mouseX`<br>`mouseY` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int frameIndex()` | – | – | – | – |
| `double dtSeconds()` | – | – | – | – |
| `List<Integer> keysDown()` | – | – | – | – |
| `double mouseX()` | – | – | – | – |
| `double mouseY()` | – | – | – | – |

## `InputWorkflowAndMacroServices.InputMacroRecorderAndPlayer.MacroRecording`

```text
static final record InputWorkflowAndMacroServices.InputMacroRecorderAndPlayer.MacroRecording
```

Complete \`.vinput\` macro sequence.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `formatVersion` | `int` | schema version (1) |
| `scenarioName` | `String` | test/scenario name |
| `frames` | `List<InputWorkflowAndMacroServices.InputMacroRecorderAndPlayer.MacroFrame>` | ordered list of `MacroFrame`s |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MacroRecording(int formatVersion, String scenarioName, List<InputWorkflowAndMacroServices.InputMacroRecorderAndPlayer.MacroFrame> frames)` | Defensively copies frames. | `formatVersion`<br>`scenarioName`<br>`frames` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int formatVersion()` | – | – | – | – |
| `String scenarioName()` | – | – | – | – |
| `List<InputWorkflowAndMacroServices.InputMacroRecorderAndPlayer.MacroFrame> frames()` | – | – | – | – |

## `InputWorkflowAndMacroServices.InputPriorityStack`

```text
static final class InputWorkflowAndMacroServices.InputPriorityStack
```

Manages layered input blocking (`SCREEN_MODAL > DEBUG_OVERLAY > ARENA > DIALOGUE`), Escape/Right-Click priority, widget click absorption, dual-window isolation verification, and `input.isActionDown(name)` facade for Java blocks (`#0618`, `#0625`, `#0636`, `#0651`, `#0657`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InputPriorityStack()` | Creates a new `InputPriorityStack`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setModalActive(boolean modalActive)` | Sets whether a modal screen (e.g. `InputOverlayScreen`) is active (`#0618`). | `modalActive`: `true` if modal blocks lower layers | – | – |
| `void setDebugOverlayActive(boolean debugOverlayActive)` | Sets whether debug overlay is active. | `debugOverlayActive`: debug overlay toggle | – | – |
| `void setArenaActive(boolean arenaActive)` | Sets whether an interactive WASD arena is active. | `arenaActive`: arena toggle | – | – |
| `InputWorkflowAndMacroServices.InputLayer getTopLayer()` | Returns top-priority active `InputLayer`. | – | active `InputLayer` | – |
| `boolean canReceiveInput(InputWorkflowAndMacroServices.InputLayer targetLayer)` | Returns whether `targetLayer` can receive input right now. | `targetLayer`: layer requesting input | `true` when no higher layer blocks it | – |
| `static InputWorkflowAndMacroServices.EscapeAction resolveEscapeOrRightClick(boolean isRightClick, boolean hudHidden, boolean hasOpenModal, String rightClickBehavior)` | Resolves Escape/right-click consistently across phases: restores hidden HUD first (`#0625`). | `isRightClick`: `true` if right-click instead of Escape<br>`hudHidden`: whether HUD textbox is hidden<br>`hasOpenModal`: whether modal/subscreen is open<br>`rightClickBehavior`: user preference (`"MENU"` or `"ROLLBACK"`) | resolved `EscapeAction` | – |
| `static boolean shouldCanvasClickAdvance(boolean widgetConsumedClick, boolean clickJustPressed)` | Returns whether direct canvas click should advance dialogue, suppressing click-through when an overlay button/widget consumed the click (`#0651`). | `widgetConsumedClick`: `true` if cursor hit/clicked an interactive widget<br>`clickJustPressed`: whether left mouse button pressed this frame | `true` when dialogue should advance | – |
| `boolean isActionDown(String actionName, KeybindingRemapper remapper, InputManager input, InputWorkflowAndMacroServices.InputLayer layer)` | Queries abstract named action inside `@->{ ... }<<` blocks respecting `Remapper` and blocking when `ARENA` / `DIALOGUE` is covered by modal (`#0636`). | `actionName`: logical action name<br>`remapper`: active remapper<br>`input`: active input manager<br>`layer`: requesting layer | `true` if permitted and held down | – |
| `static boolean verifyDualWindowIsolation(InputManager studioInput, InputManager gameInput, int keyCode)` | Checks strict isolation between Studio Window A and Game Window B `InputManager` instances (`#0657`). | `studioInput`: Studio Window A input manager<br>`gameInput`: Game Window B input manager<br>`keyCode`: key to verify doesn't leak from A to B | `true` if isolated | – |

## `JavaBlockDryRunner`

```text
final class JavaBlockDryRunner
```

Dry-Run für `@->{ … }<<`-Java-Blöcke vor einem Hot-Swap (`#1335`). Der Block läuft in einem eigenen Daemon-Thread. Endet er innerhalb des Zeitlimits, wird sein Ergebnis gemeldet. Überschreitet er es, wird er per `Thread#interrupt()` zum Abbruch aufgefordert und als `Outcome#TIMEOUT` gemeldet, ohne dass der aufrufende Thread (etwa der Fensterthread) wartet. Grenze: Die JVM kann einen Thread nicht erzwingen zu beenden. Ein Block, der weder schläft noch auf Unterbrechung reagiert (etwa eine reine Busy-Schleife ohne Prüfung), läuft nach dem Timeout weiter, bis er selbst endet. Ein vollständig sicherer Abbruch braucht eine Instrumentierung des Blocks, die hier nicht enthalten ist.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static JavaBlockDryRunner.Result run(Runnable block, Duration timeout)` | Führt einen Java-Block mit Zeitlimit aus. | `block`: der zu prüfende Block<br>`timeout`: Zeitlimit, positiv | Ergebnis des Dry-Runs | `IllegalArgumentException`: wenn `timeout` nicht positiv ist<br>`NullPointerException`: wenn ein Argument `null` ist |

## `JavaBlockDryRunner.Outcome`

```text
static final enum JavaBlockDryRunner.Outcome
```

Ausgang eines Dry-Runs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OK` | Der Block endete im Zeitlimit ohne Ausnahme. |
| `EXCEPTION` | Der Block warf eine Ausnahme; sie steht in `Result#error()`. |
| `TIMEOUT` | Der Block überschritt das Zeitlimit und wurde zum Abbruch aufgefordert. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static JavaBlockDryRunner.Outcome[] values()` | – | – | – | – |
| `static JavaBlockDryRunner.Outcome valueOf(String name)` | – | `name` | – | – |

## `JavaBlockDryRunner.Result`

```text
static final record JavaBlockDryRunner.Result
```

Ergebnis eines Dry-Runs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `outcome` | `JavaBlockDryRunner.Outcome` | Ausgang |
| `error` | `Throwable` | Ursache bei `Outcome#EXCEPTION` oder `Outcome#TIMEOUT` (ansonsten `null`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(JavaBlockDryRunner.Outcome outcome, Throwable error)` | – | `outcome`<br>`error` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `JavaBlockDryRunner.Outcome outcome()` | – | – | – | – |
| `Throwable error()` | – | – | – | – |

## `JobHandle`

```text
final class JobHandle
```

Wait-free Completion-Handle mit atomarem Abhängigkeitszähler und lock-freier Continuation-Liste (`#3440`). Ein `JobHandle` zählt offene Vorbedingungen über einen atomaren `AtomicInteger` und verwaltet registrierte Continuations in einem lock-freien Treiber-Stack mit Abschluss-Sentinel. Beim Übergang des Zählers von `1 -> 0` werden alle wartenden Continuations genau einmal ohne verlorene Wakeups aktiviert. `await()` nutzt `LockSupport#park(Object)` und entkoppelt damit auf Java-21- Virtual-Threads die Continuation vom Träger-OS-Thread, ohne einen OS-Thread zu blockieren.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static JobHandle withCount(int dependencyCount)` | Erzeugt ein Handle mit `dependencyCount` offenen Abhängigkeiten. Bei `0` ist das Handle sofort abgeschlossen. | `dependencyCount`: Anzahl benötigter `signal()`-Aufrufe (&gt;= 0) | neues Handle | – |
| `static JobHandle single()` | Erzeugt ein Handle mit genau einer offenen Abhängigkeit (Zähler `1`). | – | neues Handle | – |
| `static JobHandle completed()` | Erzeugt ein bereits abgeschlossenes Handle. | – | fertiges Handle | – |
| `static JobHandle submit(Executor executor, Runnable body, JobHandle... dependencies)` | Reicht einen Job beim `executor` ein, der erst nach Abschluss aller `dependencies` per Continuation-Wakeup (ohne Thread-Blockade) gestartet wird. | `executor`: Ziel-Executor (z. B. `JobSystem` oder Virtual-Thread-Executor)<br>`body`: auszuführender Job-Rumpf<br>`dependencies`: optionale Vorbedingungen | Completion-Handle des neuen Jobs | – |
| `static void awaitAll(JobHandle... handles)` | Wartet auf den Abschluss aller angegebenen Handles. | `handles`: zu erwartende Handles | – | `CompletionException`: wenn eines der Handles fehlgeschlagen ist |
| `static void awaitAll(Collection<JobHandle> handles)` | Wartet auf den Abschluss aller Handles einer Collection. | `handles`: zu erwartende Handles | – | `CompletionException`: wenn eines der Handles fehlgeschlagen ist |
| `void addDependency()` | Erhöht den offenen Abhängigkeitszähler um 1, solange das Handle noch nicht abgeschlossen ist. | – | – | `IllegalStateException`: wenn das Handle bereits abgeschlossen ist |
| `boolean signal()` | Verringert den Abhängigkeitszähler atomar um 1 und weckt bei Erreichen von `0` alle registrierten Continuations und Wartenden auf. | – | `true`, wenn dieser Aufruf den Abschluss ausgelöst hat | `IllegalStateException`: wenn der Zähler bereits `0` war |
| `boolean fail(Throwable error)` | Registriert einen Fehler (nur der erste Fehler wird behalten) und verringert den Zähler wie `signal()`. | `error`: aufgetretener Fehler | `true`, wenn dieser Aufruf den Abschluss ausgelöst hat | – |
| `void onComplete(Runnable callback)` | Registriert eine Continuation, die beim Abschluss des Handles auf dem signalisierenden Thread (oder sofort bei bereits abgeschlossenem Handle) ausgeführt wird. | `callback`: Continuation | – | – |
| `void onComplete(Executor executor, Runnable callback)` | Registriert eine Continuation, die beim Abschluss des Handles über den angegebenen `Executor` gestartet wird (oder sofort, falls `executor == null` bzw. bereits abgeschlossen). | `executor`: Ziel-Executor (oder `null` für direkte Ausführung)<br>`callback`: Continuation | – | – |
| `void await()` | Wartet ohne OS-Thread-Blockade (Continuation-Parken auf Virtual-Threads) auf den Abschluss des Handles. | – | – | `CompletionException`: wenn das Handle mit einem Fehler abgeschlossen wurde |
| `boolean await(long timeout, TimeUnit unit)` | Wartet höchstens bis zum angegebenen Timeout auf den Abschluss des Handles. | `timeout`: Wartezeit<br>`unit`: Zeiteinheit | `true`, wenn das Handle innerhalb des Timeouts abgeschlossen wurde | `InterruptedException`: wenn der aufrufende Thread unterbrochen wurde<br>`CompletionException`: wenn das Handle mit einem Fehler abgeschlossen wurde |
| `boolean isDone()` | Prüft wait-free, ob alle Abhängigkeiten erfüllt sind und alle Wakeups ausgelöst wurden. | – | `true`, wenn abgeschlossen | – |
| `int remainingDependencies()` | Liefert die aktuelle Restanzahl offener Abhängigkeiten. | – | Restzähler (&gt;= 0) | – |
| `Throwable failure()` | Liefert den ersten registrierten Fehler oder `null`. | – | Fehler oder `null` | – |

## `JobSystem`

```text
final class JobSystem implements Executor, AutoCloseable
```

Work-Stealing-Job-System für feingranulare Frame-Jobs (`#3425`). Jeder Worker besitzt eine `ChaseLevDeque`; Jobs, die innerhalb eines Workers erzeugt werden, landen in dessen eigener Deque (LIFO, cache-warm), externe Einreichungen in einer lock-freien Injektions-Queue. Leerlaufende Worker stehlen zufällig von anderen Workern. Verschachtelte Jobs werden über `submitChild(JobHandle, Runnable)` an einen Eltern-Job gebunden, der erst als fertig gilt, wenn sein Rumpf und alle Kinder abgeschlossen sind. `waitFor(JobHandle)` hilft auf Worker-Threads aktiv mit (Helping-Wait) und kann dadurch nicht verklemmen. Fiber-Jobs (`startFiber(Runnable)`) laufen auf Java-21-Virtual-Threads, deren Continuations vom JDK-eigenen `ForkJoinPool`-Scheduler getragen werden; `fiberYield()` gibt den Träger-Thread kooperativ frei.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `JobSystem(int workerCount)` | Erzeugt ein Job-System mit der angegebenen Anzahl Worker-Threads. | `workerCount`: Anzahl der Worker (mindestens 1) | `IllegalArgumentException`: wenn `workerCount < 1` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int defaultWorkerCount()` | Empfohlene Worker-Anzahl: verfügbare Prozessoren minus Haupt-Thread, mindestens 1. | – | empfohlene Worker-Anzahl | – |
| `JobSystem.JobHandle submit(Runnable job)` | Reicht einen unabhängigen Job ein. | `job`: auszuführender Rumpf | Handle des Jobs | – |
| `JobSystem.JobHandle submitChild(JobSystem.JobHandle parent, Runnable job)` | Reicht einen verschachtelten Kind-Job ein; der Eltern-Job wird erst fertig, wenn das Kind fertig ist. Muss aufgerufen werden, solange der Eltern-Job noch nicht abgeschlossen ist (typisch: aus seinem Rumpf). | `parent`: Eltern-Handle<br>`job`: auszuführender Rumpf | Handle des Kind-Jobs | `IllegalStateException`: wenn der Eltern-Job bereits abgeschlossen ist |
| `JobSystem.JobHandle spawnChild(Runnable job)` | Reicht einen Kind-Job des gerade auf diesem Thread laufenden Jobs ein (siehe `currentJob()`). | `job`: auszuführender Rumpf | Handle des Kind-Jobs | `IllegalStateException`: wenn der aufrufende Thread gerade keinen Job dieses Systems ausführt |
| `JobSystem.JobHandle currentJob()` | Liefert den Job, den der aufrufende Thread gerade ausführt. | – | laufender Job oder `null` außerhalb eines Jobs | – |
| `void execute(Runnable command)` | `Executor`-Anbindung: entspricht `submit(Runnable)`. | `command`: auszuführender Rumpf | – | – |
| `void waitFor(JobSystem.JobHandle handle)` | Wartet auf einen Job. Auf Worker-Threads werden währenddessen andere Jobs ausgeführt (Helping-Wait). | `handle`: zu erwartender Job | – | `CompletionException`: wenn der Job oder ein Kind-Job mit einem Fehler endete |
| `JobSystem.JobHandle startFiber(Runnable body)` | Startet einen Fiber-Job auf einem Virtual-Thread (Continuation des JDK-`ForkJoinPool`-Schedulers). | `body`: Rumpf des Fibers; darf `fiberYield()` und blockierende Aufrufe nutzen | Handle, das nach Ende des Fibers fertig ist | – |
| `static void fiberYield()` | Gibt den Träger-Thread eines Fibers kooperativ frei (Fiber-Yield); auf Plattform-Threads ein Hinweis an den OS-Scheduler. | – | – | – |
| `int workerCount()` | Liefert die Anzahl der Worker-Threads. | – | Worker-Anzahl | – |
| `JobSystem.Stats stats()` | Liefert eine Auslastungs-Momentaufnahme über alle Worker. | – | Statistik | – |
| `void close()` | Beendet alle Worker; noch nicht gestartete Jobs werden verworfen. | – | – | – |

## `JobSystem.JobHandle`

```text
static final class JobSystem.JobHandle
```

Handle eines eingereichten Jobs inklusive Kind-Zählung für verschachtelte Jobs.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isDone()` | Prüft, ob Rumpf und alle Kind-Jobs abgeschlossen sind. | – | `true`, wenn der Job fertig ist | – |
| `Throwable failure()` | Liefert den ersten aufgetretenen Fehler dieses Jobs oder eines Kind-Jobs. | – | Fehler oder `null` | – |

## `JobSystem.Stats`

```text
static final record JobSystem.Stats
```

Unveränderliche Auslastungs-Momentaufnahme des Job-Systems.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `workerCount` | `int` | Anzahl der Worker-Threads |
| `executedJobs` | `long` | Anzahl der von Workern ausgeführten Jobs |
| `stolenJobs` | `long` | Anzahl der per Work-Stealing übernommenen Jobs |
| `busyNanos` | `long` | Summe der Nanosekunden, die Worker in Job-Ausführung verbrachten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Stats(int workerCount, long executedJobs, long stolenJobs, long busyNanos)` | – | `workerCount`<br>`executedJobs`<br>`stolenJobs`<br>`busyNanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int workerCount()` | – | – | – | – |
| `long executedJobs()` | – | – | – | – |
| `long stolenJobs()` | – | – | – | – |
| `long busyNanos()` | – | – | – | – |

## `JumpAssistTimer`

```text
final class JumpAssistTimer
```

Deterministischer Sprung-Assistent mit Input-Buffer und Coyote-Time (`#2451`); beide Fenster kommen bei jedem Update aus dem `AccessibilityTimingProfile`, sodass ein global geändertes Profil sofort wirkt. Ein Sprung löst aus, sobald ein gepufferter Druck jünger als das Action-Buffer-Fenster ist und der Körper steht oder den Boden vor höchstens der Coyote-Time verlassen hat. Zeiten sind Simulations-Nanosekunden (z. B. Tick-Zeitstempel und Eingabe-Zeitstempel), daher bitgleich reproduzierbar.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `JumpAssistTimer()` | Erzeugt einen Timer, der das globale Profil (`AccessibilityTimingProfile#global()`) nutzt. | – | – |
| `JumpAssistTimer(Supplier<AccessibilityTimingProfile> profile)` | Erzeugt einen Timer mit eigener Profilquelle. | `profile`: Profilquelle (wird bei jedem Update gelesen) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void pressJump(long nanos)` | Registriert einen Sprung-Tastendruck. | `nanos`: Zeitstempel des Drucks | – | – |
| `boolean update(long nanos, boolean grounded)` | Wertet einen Simulationsschritt aus. | `nanos`: Zeitstempel des Schritts<br>`grounded`: ob der Körper in diesem Schritt Bodenkontakt hat | `true`, wenn in diesem Schritt ein Sprung ausgelöst wird | – |
| `void reset()` | Verwirft gepufferte Drücke und Bodenkontakt. | – | – | – |

## `JumpSafeClock`

```text
final class JumpSafeClock
```

Monotone Uhr mit Sprungschutz (`#5500`): Ein Rückwärtssprung der Quelluhr (z. B. Systemzeit-Korrektur) wird absorbiert. Die Uhr liefert nie einen kleineren Wert als zuvor, daher bleiben Animationen und Timer frei von negativen Deltas. Die Quelle ist eine `LongSupplier` in Nanosekunden, typischerweise `System::nanoTime`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `JumpSafeClock(LongSupplier source)` | Erzeugt eine Uhr über einer Nanosekunden-Quelle. | `source`: monotone oder monoton-annähernde Nanosekunden-Quelle | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long nanoTime()` | Liefert den aktuellen Zeitpunkt; nie kleiner als der vorherige Rückgabewert. | – | Nanosekunden, nicht fallend | – |

## `KagayakiException`

```text
class KagayakiException extends RuntimeException
```

Common unchecked base exception hierarchy for KAGAYAKI engine subsystems (`#0974`). Allows UI crash boundaries and tooling diagnostics to distinguish structured engine failures (script syntax, Java block compilation, save corruption, and driver initialization) from unexpected internal bugs.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `KagayakiException(String message)` | Creates a `KagayakiException` with default error code `"ENGINE_ERROR"`. | `message`: human-readable error message | – |
| `KagayakiException(String message, Throwable cause)` | Creates a `KagayakiException` wrapping an underlying cause. | `message`: human-readable error message<br>`cause`: root cause throwable (nullable) | – |
| `KagayakiException(String errorCode, String message)` | Creates a `KagayakiException` with an explicit machine-readable error code. | `errorCode`: stable error code identifier<br>`message`: human-readable error message | – |
| `KagayakiException(String errorCode, String message, Throwable cause)` | Creates a `KagayakiException` with an explicit error code and underlying cause. | `errorCode`: stable error code identifier<br>`message`: human-readable error message<br>`cause`: root cause throwable (nullable) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String getErrorCode()` | Returns the stable machine-readable error category code. | – | non-blank error code string | – |

## `KernelCycleException`

```text
final class KernelCycleException extends IllegalStateException
```

Zyklische Abhängigkeit zwischen Subsystemen, erkannt beim Start des `EngineKernel` (`#6026`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `KernelCycleException(List<Class<?>> cycle)` | Erzeugt die Ausnahme. | `cycle`: Zyklus als Klassen, erstes Element am Ende wiederholt | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<String> cycle()` | Zyklus als voll qualifizierte Typnamen (erstes Element am Ende wiederholt). | – | Zykluspfad | – |

## `KernelSubsystem`

```text
interface KernelSubsystem
```

Lebenszyklus-Vertrag eines Subsystems im `EngineKernel` (`#6026`). Abhängigkeiten werden ausschließlich über den Konstruktor injiziert; `start()` wird erst aufgerufen, wenn alle Abhängigkeiten gestartet sind, `stop()` bevor eine Abhängigkeit gestoppt wird.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void start()` | Startet das Subsystem. | – | – | `Exception`: wenn der Start fehlschlägt (der Kern stoppt dann bereits gestartete Subsysteme) |
| `void stop()` | Stoppt das Subsystem. | – | – | `Exception`: wenn das Stoppen fehlschlägt (der Kern stoppt die übrigen trotzdem) |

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

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MotionSpec(String name, int[] directions, int chargeDirection, int releaseDirection, long minChargeNanos, String button, long windowNanos, int priority)` | Validiert und kopiert das Richtungsfeld. | `name`: Aktionsname<br>`directions`: Richtungsfolge<br>`chargeDirection`: Laderichtung<br>`releaseDirection`: Auslöserichtung<br>`minChargeNanos`: Mindestladedauer<br>`button`: Auslösetaste<br>`windowNanos`: Zeitfenster<br>`priority`: Priorität | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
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
