# `de.swfdtf.core`: AccessibilityInputBus bis DwellClickController.DwellMode

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `AccessibilityInputBus`

```text
final class AccessibilityInputBus
```

Barrierefreiheits-Input-SPI (`#2427`): entkoppelt physische Eingabequellen (`VirtualActionSource`) vom Kern-`InputManager`. Quellen liefern nur abstrakte `VirtualAction`s. Der Bus übersetzt sie pro Frame (`pump`) in die Eingaben, die Menüs und Spielszenen bereits verstehen — ein virtuelles Gamepad im Slot `virtualGamepadSlot()` (D-Pad, A/B, linker Stick) sowie die Standardtasten für Weiter, Menü und Interaktion. Dadurch funktionieren alle bestehenden Screens, die `GamepadNavigationRouter`-Navigation und die WASD-Arena ohne Sonderpfade. Mehrere Quellen dürfen dieselbe Aktion gleichzeitig halten (Copilot); sie bleibt gedrückt, bis alle losgelassen haben. Einbindung: als Dienst `EngineAPI.registerService(AccessibilityInputBus.class, bus)` registrieren; `EngineApplication#stepOnce(double)` ruft `pump(InputManager)` nach dem Geräte-Polling auf.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_VIRTUAL_GAMEPAD_SLOT` | `int` | `15` | Standard-Slot des virtuellen Gamepads (letzter GLFW-Joystick-Slot). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AccessibilityInputBus()` | Erzeugt einen Bus mit `DEFAULT_VIRTUAL_GAMEPAD_SLOT`. | – | – |
| `AccessibilityInputBus(int virtualGamepadSlot)` | Erzeugt einen Bus. | `virtualGamepadSlot`: Joystick-Slot des virtuellen Gamepads | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AccessibilityInputBus register(VirtualActionSource source)` | Registriert eine Quelle (IDs müssen eindeutig sein). | `source`: Quelle | dieser Bus | – |
| `void setFairnessGuard(InputFairnessGuard guard)` | Setzt den Turnier-Regelsatz (`#2510`); bereits angemeldete verbotene Quellen werden entfernt. | `guard`: Regelsatz oder `null` für den normalen Betrieb | – | – |
| `boolean unregister(String sourceId)` | Entfernt eine Quelle. | `sourceId`: ID | `true`, wenn entfernt | – |
| `List<VirtualActionSource> sources()` | Registrierte Quellen. | – | unveränderliche Liste | – |
| `void publish(AccessibilityInputBus.VirtualAction action, AccessibilityInputBus.Phase phase)` | Speist eine Aktion direkt ein (wirksam beim nächsten `pump`). | `action`: Aktion<br>`phase`: Phase | – | – |
| `void pump(InputManager input)` | Ein Frame: löst Taps des Vorframes, fragt alle Quellen ab und überträgt die Ereignisse in den `InputManager`. Muss nach `InputManager#beginFrame()` und dem Geräte-Polling laufen. | `input`: Ziel | – | – |
| `void releaseAll(InputManager input)` | Lässt alle gehaltenen Aktionen los (z. B. beim Entfernen des Busses oder Fokusverlust). | `input`: Ziel | – | – |
| `boolean isHeld(AccessibilityInputBus.VirtualAction action)` | Ob eine Aktion aktuell gehalten wird. | `action`: Aktion | `true`, wenn mindestens eine Quelle sie hält | – |
| `List<AccessibilityInputBus.Event> history()` | Die letzten (max. 4096) übertragenen Ereignisse. | – | unveränderliche Kopie | – |
| `long totalEvents()` | Gesamtzahl übertragener Ereignisse. | – | Anzahl | – |
| `int virtualGamepadSlot()` | Slot des virtuellen Gamepads. | – | Slot | – |
| `long frame()` | Aktuelle Bus-Frame-Nummer. | – | Frame | – |

## `AccessibilityInputBus.Event`

```text
static final record AccessibilityInputBus.Event
```

Protokolliertes Ereignis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `frame` | `long` | Bus-Frame |
| `sourceId` | `String` | Quelle (`"direct"` bei `publish`) |
| `action` | `AccessibilityInputBus.VirtualAction` | Aktion |
| `phase` | `AccessibilityInputBus.Phase` | Phase |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Event(long frame, String sourceId, AccessibilityInputBus.VirtualAction action, AccessibilityInputBus.Phase phase)` | – | `frame`<br>`sourceId`<br>`action`<br>`phase` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long frame()` | – | – | – | – |
| `String sourceId()` | – | – | – | – |
| `AccessibilityInputBus.VirtualAction action()` | – | – | – | – |
| `AccessibilityInputBus.Phase phase()` | – | – | – | – |

## `AccessibilityInputBus.Phase`

```text
static final enum AccessibilityInputBus.Phase
```

Phase einer virtuellen Aktion.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PRESS` | Drücken und halten. |
| `RELEASE` | Loslassen. |
| `TAP` | Drücken in diesem Frame, Loslassen beim nächsten `pump`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AccessibilityInputBus.Phase[] values()` | – | – | – | – |
| `static AccessibilityInputBus.Phase valueOf(String name)` | – | `name` | – | – |

## `AccessibilityInputBus.VirtualAction`

```text
static final enum AccessibilityInputBus.VirtualAction
```

Abstrakte Aktionen, auf die sich alle Standard-Menüs und Arena-Szenen bedienen lassen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NAV_UP` | Fokus nach oben (D-Pad hoch). |
| `NAV_DOWN` | Fokus nach unten (D-Pad runter). |
| `NAV_LEFT` | Fokus nach links (D-Pad links). |
| `NAV_RIGHT` | Fokus nach rechts (D-Pad rechts). |
| `CONFIRM` | Bestätigen (Gamepad A). |
| `CANCEL` | Abbrechen/Zurück (Gamepad B). |
| `ADVANCE` | Dialog fortsetzen (Leertaste). |
| `MENU` | Hauptmenü öffnen bzw. Modal schließen (Escape). |
| `INTERACT` | Interagieren (E). |
| `MOVE_UP` | Bewegung hoch (linker Stick). |
| `MOVE_DOWN` | Bewegung runter (linker Stick). |
| `MOVE_LEFT` | Bewegung links (linker Stick). |
| `MOVE_RIGHT` | Bewegung rechts (linker Stick). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AccessibilityInputBus.VirtualAction[] values()` | – | – | – | – |
| `static AccessibilityInputBus.VirtualAction valueOf(String name)` | – | `name` | – | – |

## `AccessibilityMacro`

```text
final class AccessibilityMacro implements VirtualActionSource
```

Spielt auf einen Auslöser hin eine Aktionsfolge tickgenau über den `AccessibilityInputBus` ab (`#2504`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AccessibilityMacro(String id, List<AccessibilityMacro.Step> steps)` | Erstellt ein Makro. | `id`: eindeutiger Name<br>`steps`: Schritte | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void trigger()` | Startet die Folge beim nächsten Takt neu. | – | – | – |
| `boolean isRunning()` | Gibt an, ob die Folge noch läuft. | – | `true` bis zum letzten Schritt | – |
| `String id()` | – | – | – | – |
| `VirtualActionSource.Kind kind()` | – | – | – | – |
| `void poll(long frame, VirtualActionSource.Sink sink)` | – | `frame`<br>`sink` | – | – |

## `AccessibilityMacro.Step`

```text
static final record AccessibilityMacro.Step
```

Ein Schritt: nach `waitTicks` Takten wird `action` angetippt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `waitTicks` | `int` | Wartezeit seit dem vorigen Schritt in Takten |
| `action` | `AccessibilityInputBus.VirtualAction` | Aktion |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Step(int waitTicks, AccessibilityInputBus.VirtualAction action)` | Prüft den Schritt. | `waitTicks`<br>`action` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int waitTicks()` | – | – | – | – |
| `AccessibilityInputBus.VirtualAction action()` | – | – | – | – |

## `AccessibilityTimingProfile`

```text
final record AccessibilityTimingProfile
```

Barrierefreiheits-Erweiterungsprofil für Eingabe-Zeitfenster (`#2451`): ein globaler Faktor skaliert Action-Buffer (Basis 120 ms, begrenzt auf `120..500 ms`), Coyote-Time (Basis 80 ms, begrenzt auf `80..350 ms`) und QTE-Fenster, ohne dass Spielskripte ihre Werte ändern müssen. Skripte und Spiellogik fragen ihre Fenster immer über das Profil ab (z. B. `JumpAssistTimer` oder `scaleQteWindowNanos(long)` mit dem im Skript notierten Basiswert); mit `STANDARD` (Faktor `1.0`) ergeben sich exakt die Basiswerte. Alle Rechnungen erfolgen ganzzahlig in Nanosekunden und sind damit deterministisch.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `factor` | `double` | Erweiterungsfaktor `1.0..5.0` |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BASE_ACTION_BUFFER_NANOS` | `long` | `120000000` | Basis-Action-Buffer (120 ms). |
| `MAX_ACTION_BUFFER_NANOS` | `long` | `500000000` | Obergrenze Action-Buffer (500 ms). |
| `BASE_COYOTE_NANOS` | `long` | `80000000` | Basis-Coyote-Time (80 ms). |
| `MAX_COYOTE_NANOS` | `long` | `350000000` | Obergrenze Coyote-Time (350 ms). |
| `MIN_FACTOR` | `double` | `1.0` | Kleinster Faktor. |
| `MAX_FACTOR` | `double` | `5.0` | Größter Faktor. |
| `STANDARD` | `AccessibilityTimingProfile` | – | Standardprofil ohne Erweiterung. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AccessibilityTimingProfile(double factor)` | Validiert den Faktor. | `factor`: Erweiterungsfaktor | `IllegalArgumentException`: außerhalb von `1.0..5.0` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AccessibilityTimingProfile global()` | Aktives globales Profil (Standard: `STANDARD`). | – | globales Profil | – |
| `static AccessibilityTimingProfile setGlobal(AccessibilityTimingProfile profile)` | Setzt das globale Profil (z. B. aus den Barrierefreiheits-Einstellungen). | `profile`: neues Profil | vorheriges Profil | – |
| `long actionBufferNanos()` | Skaliertes Action-Buffer-Fenster. | – | Fenster in ns (`120..500 ms`) | – |
| `long coyoteNanos()` | Skalierte Coyote-Time. | – | Fenster in ns (`80..350 ms`) | – |
| `long scaleQteWindowNanos(long scriptWindowNanos)` | Skaliert ein im Skript festgelegtes QTE-Fenster. | `scriptWindowNanos`: Basisfenster aus dem Skript in ns (&ge; 0) | erweitertes Fenster in ns (nie kleiner als die Basis) | `IllegalArgumentException`: bei negativem Fenster |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double factor()` | – | – | – | – |

## `ActionLatch`

```text
final class ActionLatch
```

Unterscheidet nach einer Pause neu gedrückte von durchgehend gehaltenen Aktionen (`#2537`). Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ActionLatch()` | Erstellt eine leere Sperre. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onResume(Set<String> heldActions)` | Beim Fortsetzen aufrufen. | `heldActions`: Aktionen, deren Taste gerade gehalten wird | – | – |
| `boolean filter(String action, boolean held)` | Filtert den Zustand einer Aktion. | `action`: Aktion<br>`held`: Taste ist gedrückt | `true` nur, wenn die Aktion gilt | – |

## `AdaptiveBitrateController`

```text
final class AdaptiveBitrateController
```

Adaptive Bitrate mit Latenzmessung für Cloud-Streaming (`#6051`). Der Controller erhält periodische Empfängerberichte (`Feedback`), misst daraus Round-Trip-Zeit (Echo des Sendezeitstempels abzüglich Haltezeit beim Empfänger), Paketverlust und Empfangsrate und passt Ziel-Bitrate und Auflösungsstufe (`Rung`) fortlaufend an: • Überlast — RTT über `minRtt + max(15 ms, minRtt/4)` (Warteschlange wächst) oder Verlust über 10 %: Bitrate auf 85 % der gemessenen Empfangsrate, höchstens einmal je `max(200 ms, 2·sRTT)`. • Unterlast — RTT nahe `minRtt` und Verlust unter 2 %: multiplikativer Anstieg um 8 %/s, begrenzt auf das 1,5-Fache der Empfangsrate und `maxBps`. • sonst Halten. Die Auflösung folgt der Bitrate über die Leiter; ein Hochschalten verlangt 20 % Reserve (Hysterese).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LOSS_OVERUSE` | `double` | `0.1` | Verlustschwelle für Überlast. |
| `LOSS_INCREASE` | `double` | `0.02` | Verlustschwelle für Anstieg. |
| `DEFAULT_LADDER` | `List<AdaptiveBitrateController.Rung>` | – | Standard-Auflösungsleiter (1080p ab 6 Mbit/s, 720p ab 3, 540p ab 1,5, 360p darunter). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AdaptiveBitrateController(long initialBps, long minBps, long maxBps)` | Erzeugt den Controller mit `DEFAULT_LADDER`. | `initialBps`: Startbitrate<br>`minBps`: Untergrenze<br>`maxBps`: Obergrenze | – |
| `AdaptiveBitrateController(long initialBps, long minBps, long maxBps, List<AdaptiveBitrateController.Rung> ladder)` | Erzeugt den Controller. | `initialBps`: Startbitrate<br>`minBps`: Untergrenze (`> 0`)<br>`maxBps`: Obergrenze (`>= minBps`)<br>`ladder`: Auflösungsleiter (nicht leer, eine Stufe mit `minBitrate == 0`) | `IllegalArgumentException`: bei ungültigen Grenzen oder Leiter |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AdaptiveBitrateController.Decision onFeedback(long nowNanos, AdaptiveBitrateController.Feedback feedback)` | Verarbeitet einen Empfängerbericht und passt Bitrate und Auflösung an. | `nowNanos`: Ankunftszeit des Berichts (Senderuhr)<br>`feedback`: Bericht | Entscheidung | `IllegalArgumentException`: bei nicht positivem Intervall |
| `long bitrate()` | Liefert die aktuelle Ziel-Bitrate. | – | bit/s | – |
| `AdaptiveBitrateController.Rung rung()` | Liefert die aktuelle Auflösungsstufe. | – | Stufe | – |
| `long smoothedRttNanos()` | Liefert die geglättete Round-Trip-Zeit. | – | Nanosekunden (`0` vor dem ersten Bericht) | – |

## `AdaptiveBitrateController.Decision`

```text
static final record AdaptiveBitrateController.Decision
```

Entscheidung nach einem Bericht.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `bitrateBps` | `long` | neue Ziel-Bitrate in bit/s |
| `rung` | `AdaptiveBitrateController.Rung` | gewählte Auflösungsstufe |
| `trend` | `AdaptiveBitrateController.Trend` | Regelzustand |
| `rttNanos` | `long` | gemessene Round-Trip-Zeit |
| `minRttNanos` | `long` | kleinste bisher gemessene Round-Trip-Zeit |
| `lossFraction` | `double` | gemessener Verlustanteil `0..1` |
| `receiveBps` | `long` | gemessene Empfangsrate in bit/s |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Decision(long bitrateBps, AdaptiveBitrateController.Rung rung, AdaptiveBitrateController.Trend trend, long rttNanos, long minRttNanos, double lossFraction, long receiveBps)` | – | `bitrateBps`<br>`rung`<br>`trend`<br>`rttNanos`<br>`minRttNanos`<br>`lossFraction`<br>`receiveBps` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long bitrateBps()` | – | – | – | – |
| `AdaptiveBitrateController.Rung rung()` | – | – | – | – |
| `AdaptiveBitrateController.Trend trend()` | – | – | – | – |
| `long rttNanos()` | – | – | – | – |
| `long minRttNanos()` | – | – | – | – |
| `double lossFraction()` | – | – | – | – |
| `long receiveBps()` | – | – | – | – |

## `AdaptiveBitrateController.Feedback`

```text
static final record AdaptiveBitrateController.Feedback
```

Periodischer Empfängerbericht.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `echoedSendNanos` | `long` | Sendezeitstempel des zuletzt empfangenen Pakets (Senderuhr) |
| `receiverHoldNanos` | `long` | Zeit zwischen Empfang dieses Pakets und Absenden des Berichts |
| `packetsExpected` | `long` | im Intervall erwartete Pakete (aus Sequenzlücken) |
| `packetsReceived` | `long` | im Intervall empfangene Pakete |
| `bytesReceived` | `long` | im Intervall empfangene Bytes |
| `intervalNanos` | `long` | Länge des Berichtsintervalls (`> 0`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Feedback(long echoedSendNanos, long receiverHoldNanos, long packetsExpected, long packetsReceived, long bytesReceived, long intervalNanos)` | – | `echoedSendNanos`<br>`receiverHoldNanos`<br>`packetsExpected`<br>`packetsReceived`<br>`bytesReceived`<br>`intervalNanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long echoedSendNanos()` | – | – | – | – |
| `long receiverHoldNanos()` | – | – | – | – |
| `long packetsExpected()` | – | – | – | – |
| `long packetsReceived()` | – | – | – | – |
| `long bytesReceived()` | – | – | – | – |
| `long intervalNanos()` | – | – | – | – |

## `AdaptiveBitrateController.Rung`

```text
static final record AdaptiveBitrateController.Rung
```

Auflösungsstufe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Breite in Pixeln |
| `height` | `int` | Höhe in Pixeln |
| `minBitrate` | `long` | Mindestbitrate in bit/s, ab der die Stufe gewählt wird |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Rung(int width, int height, long minBitrate)` | – | `width`<br>`height`<br>`minBitrate` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `long minBitrate()` | – | – | – | – |

## `AdaptiveBitrateController.Trend`

```text
static final enum AdaptiveBitrateController.Trend
```

Regelzustand nach einem Bericht.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INCREASE` | Bitrate wird erhöht. |
| `HOLD` | Bitrate bleibt. |
| `DECREASE` | Bitrate wurde gesenkt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AdaptiveBitrateController.Trend[] values()` | – | – | – | – |
| `static AdaptiveBitrateController.Trend valueOf(String name)` | – | `name` | – | – |

## `AdaptiveTriggerProfile`

```text
final class AdaptiveTriggerProfile
```

DualSense-Adaptive-Trigger-Profil mit Serialisierung in den 11-Byte-Parameterblock je Trigger (`#2429`). Byte 0 ist der Effektmodus, Bytes 1–10 die Parameter, wie sie im Output-Report für L2 bzw. R2 stehen (Layout nach der verbreiteten Reverse-Engineering-Referenz „TriggerEffectGenerator“). Positionen sind die zehn Trigger-Zonen `[0..9]`, Kräfte/Amplituden `[0..8]` (`0` = keine Kraft). Profile sind unveränderlich; `Controller` ist die Zustandsmaschine pro Gamepad, die das aktive Profil je Trigger hält und nur bei Änderung einen neuen Parameterblock zum Senden meldet.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PARAMETER_BYTES` | `int` | `11` | Länge eines Parameterblocks in Bytes. |
| `ZONES` | `int` | `10` | Anzahl der Trigger-Zonen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AdaptiveTriggerProfile off()` | Profil ohne Effekt. | – | `OFF`-Profil | – |
| `static AdaptiveTriggerProfile feedback(int startZone, int force)` | Konstanter Widerstand ab `startZone`. | `startZone`: Startzone `[0..9]`<br>`force`: Kraft `[0..8]`, `0` ergibt `off()` | Profil | – |
| `static AdaptiveTriggerProfile weapon(int startZone, int endZone, int force)` | Abzugs-Widerstand: Kraft zwischen Snap-Zonen `startZone..endZone`. | `startZone`: Startzone `[2..7]`<br>`endZone`: Endzone `[startZone+1..8]`<br>`force`: Kraft `[0..8]`, `0` ergibt `off()` | Profil | – |
| `static AdaptiveTriggerProfile vibration(int startZone, int amplitude, int frequency)` | Vibration ab `startZone`. | `startZone`: Startzone `[0..9]`<br>`amplitude`: Amplitude `[0..8]`<br>`frequency`: Frequenz in Hz `[0..255]`; Amplitude oder Frequenz `0` ergibt `off()` | Profil | – |
| `static AdaptiveTriggerProfile slopeFeedback(int startZone, int endZone, int startForce, int endForce)` | Linear zwischen zwei Zonen interpolierter Widerstand; jenseits von `endZone` gilt `endForce`. | `startZone`: Startzone `[0..8]`<br>`endZone`: Endzone `[startZone+1..9]`<br>`startForce`: Kraft an der Startzone `[1..8]`<br>`endForce`: Kraft an der Endzone `[1..8]` | Profil | – |
| `static AdaptiveTriggerProfile multiPosVibration(int frequency, int... amplitudes)` | Vibration mit individueller Amplitude je Zone. | `frequency`: Frequenz in Hz `[0..255]`<br>`amplitudes`: zehn Amplituden `[0..8]`; nur Nullen oder Frequenz `0` ergeben `off()` | Profil | – |
| `AdaptiveTriggerProfile.Mode mode()` | Effektmodus. | – | Modus | – |
| `byte[] toBytes()` | Serialisiert das Profil in den Parameterblock. | – | Kopie der 11 Parameterbytes (Byte 0 = Moduscode) | – |
| `boolean equals(Object other)` | – | `other` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |

## `AdaptiveTriggerProfile.Controller`

```text
static final class AdaptiveTriggerProfile.Controller
```

Zustandsmaschine der beiden Trigger eines Gamepads: hält das aktive Profil je Trigger und meldet Änderungen, damit nur geänderte Parameterblöcke an den Controller gesendet werden.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Controller()` | Erzeugt einen Controller mit beiden Triggern im Zustand `OFF` (beide zum Senden markiert). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean apply(AdaptiveTriggerProfile.Trigger trigger, AdaptiveTriggerProfile profile)` | Wendet ein Profil auf einen Trigger an. | `trigger`: Trigger<br>`profile`: neues Profil | `true`, wenn sich der Zustand geändert hat | – |
| `AdaptiveTriggerProfile active(AdaptiveTriggerProfile.Trigger trigger)` | Aktives Profil eines Triggers. | `trigger`: Trigger | Profil | – |
| `byte[] parameterBytes(AdaptiveTriggerProfile.Trigger trigger)` | Parameterblock des aktiven Profils. | `trigger`: Trigger | 11 Bytes | – |
| `boolean needsSend(AdaptiveTriggerProfile.Trigger trigger)` | Ob seit dem letzten `markSent` eine Änderung zu senden ist. | `trigger`: Trigger | `true`, wenn der Block gesendet werden muss | – |
| `void markSent(AdaptiveTriggerProfile.Trigger trigger)` | Quittiert das Senden eines Blocks. | `trigger`: Trigger | – | – |

## `AdaptiveTriggerProfile.Mode`

```text
static final enum AdaptiveTriggerProfile.Mode
```

Effektmodi.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OFF` | Kein Widerstand. |
| `FEEDBACK` | Konstanter Widerstand ab einer Startzone. |
| `WEAPON` | Abzugs-Widerstand zwischen Start- und Endzone, der danach „durchbricht“. |
| `VIBRATION` | Vibration ab einer Startzone. |
| `SLOPE_FEEDBACK` | Linear interpolierter Widerstand zwischen zwei Zonen. |
| `MULTI_POS_VIBRATION` | Vibration mit eigener Amplitude je Zone. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AdaptiveTriggerProfile.Mode[] values()` | – | – | – | – |
| `static AdaptiveTriggerProfile.Mode valueOf(String name)` | – | `name` | – | – |

## `AdaptiveTriggerProfile.Trigger`

```text
static final enum AdaptiveTriggerProfile.Trigger
```

Die beiden adaptiven Trigger.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `L2` | Linker Trigger. |
| `R2` | Rechter Trigger. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AdaptiveTriggerProfile.Trigger[] values()` | – | – | – | – |
| `static AdaptiveTriggerProfile.Trigger valueOf(String name)` | – | `name` | – | – |

## `AimAssist`

```text
final record AimAssist
```

Motorische Zielhilfe: bremst Kamera oder Zeiger über Zielen und kann auf das nächste Ziel springen (`#2477`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `strength` | `float` | Anteil, um den die Geschwindigkeit auf Zielen sinkt, in `[0, 1]` |
| `competitive` | `boolean` | `true` schaltet die Hilfe für Bestenlisten ab |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AimAssist(float strength, boolean competitive)` | Begrenzt die Stärke. | `strength`<br>`competitive` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float slow(float delta, float x, float y, List<Rect2f> targets)` | Skaliert eine Bewegung. | `delta`: Bewegung oder Winkelgeschwindigkeit<br>`x`: Zielpunkt des Fadenkreuzes X<br>`y`: Zielpunkt Y<br>`targets`: Trefferflächen | verlangsamt über einem Ziel, sonst unverändert | – |
| `Optional<Vector2f> snap(float x, float y, float radius, List<Rect2f> targets)` | Sucht das nächste Ziel für den optionalen Sprung. | `x`: Zeiger X<br>`y`: Zeiger Y<br>`radius`: Fangradius<br>`targets`: Trefferflächen | Mittelpunkt des nächsten Ziels im Radius | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float strength()` | – | – | – | – |
| `boolean competitive()` | – | – | – | – |

## `ArchitectureFitness`

```text
final class ArchitectureFitness
```

ArchUnit-artige Fitness-Functions auf Bytecode-Ebene für Modul- und Schichtengrenzen (`#3222`). Liest kompilierte `.class`-Dateien mit einem eigenen Konstantenpool-Parser (JVMS §4.4, ohne ASM oder ArchUnit) und baut daraus einen Klassen- und Paket-Abhängigkeitsgraphen. Erfasst werden Klassenkonstanten, Feld-/Methodenreferenzen sowie alle Typen in Deskriptoren und generischen Signaturen (UTF-8-Einträge, die nicht nur Zeichenkettenkonstanten sind). Darauf laufen Regeln: azyklische Paketabhängigkeiten (Tarjan-SCC), Paket-Privatsphäre interner Klassen und Schichtentrennung (z. B. Logik-Pakete ohne Render-Thread-APIs).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ArchitectureFitness.ClassNode readClass(byte[] classBytes)` | Analysiert eine Klassendatei. | `classBytes`: Inhalt der `.class`-Datei | Klassenknoten | `IOException`: wenn die Datei keine gültige Klassendatei ist |
| `static ArchitectureFitness.ClassGraph scan(Path classesRoot)` | Liest alle Klassendateien unterhalb eines Klassenverzeichnisses. | `classesRoot`: Wurzel (z. B. `build/classes/java/main`) | Klassengraph | `IOException`: bei Lesefehlern oder beschädigten Klassendateien |
| `static List<ArchitectureFitness.Violation> evaluate(ArchitectureFitness.ClassGraph graph, List<ArchitectureFitness.Rule> rules)` | Wertet Regeln aus. | `graph`: Klassengraph<br>`rules`: Regeln | alle Verstöße in Regelreihenfolge | – |
| `static ArchitectureFitness.Rule acyclicPackages(String packagePrefix, List<Set<String>> frozenCycles)` | Regel: der Paketgraph unterhalb eines Präfixes ist azyklisch. Bekannte, bewusst eingefrorene Zyklen (vgl. ArchUnit-`FreezingArchRule`) dürfen bestehen bleiben, aber nicht wachsen; jeder neue oder vergrößerte Zyklus ist ein Verstoß. | `packagePrefix`: Paketpräfix (z. B. `de.swfdtf`)<br>`frozenCycles`: eingefrorene Zyklen (Paketmengen); leer = streng azyklisch | Regel | – |
| `static ArchitectureFitness.Rule packagePrivacy(String packageName, Set<String> internalClasses, Set<String> allowedPackages)` | Regel: interne Klassen eines Pakets werden außerhalb nur von erlaubten Paketen referenziert. Zusätzlich dürfen nicht-öffentliche Klassen des Pakets nie von außen referenziert werden (z. B. über eingeschleusten Bytecode oder gleichnamige Split-Pakete). | `packageName`: geschütztes Paket (z. B. `de.swfdtf.ecs`)<br>`internalClasses`: einfache Namen der internen Top-Level-Klassen<br>`allowedPackages`: Pakete außerhalb, die interne Klassen nutzen dürfen | Regel | – |
| `static ArchitectureFitness.Rule layerMustNotDependOn(String ruleName, Set<String> layerPackages, Set<String> forbiddenPrefixes)` | Regel: Klassen der angegebenen Schicht referenzieren keine Klassen mit verbotenem Präfix (z. B. Logik-Pakete ohne `org.lwjgl.opengl`/`org.lwjgl.glfw`, die nur auf dem Render-Thread gültig sind). | `ruleName`: Regelname<br>`layerPackages`: Pakete der geprüften Schicht (inklusive Unterpakete)<br>`forbiddenPrefixes`: verbotene Klassen- oder Paketpräfixe | Regel | – |

## `ArchitectureFitness.ClassGraph`

```text
static final class ArchitectureFitness.ClassGraph
```

Unveränderlicher Klassen- und Paketgraph.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ArchitectureFitness.ClassGraph of(List<ArchitectureFitness.ClassNode> nodes)` | Baut einen Graphen aus Klassenknoten. | `nodes`: Klassenknoten | Graph | – |
| `Map<String, ArchitectureFitness.ClassNode> classes()` | Alle Klassen nach Namen. | – | unveränderliche Abbildung | – |
| `Map<String, Set<String>> packageDependencies()` | Paketgraph: Paket → referenzierte Pakete innerhalb des Graphen (ohne Selbstkanten). | – | sortierte Abbildung | – |
| `List<Set<String>> packageCycles()` | Stark zusammenhängende Komponenten des Paketgraphen mit mehr als einem Paket (= Zyklen). | – | Zyklen als sortierte Paketmengen | – |

## `ArchitectureFitness.ClassNode`

```text
static final record ArchitectureFitness.ClassNode
```

Eine analysierte Klasse.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | voll qualifizierter Name mit Punkten (z. B. `de.swfdtf.core.Xxh3`) |
| `packageName` | `String` | Paketname |
| `publicClass` | `boolean` | ob die Klasse `public` ist |
| `dependencies` | `Set<String>` | referenzierte Klassen (Punkt-Notation, ohne die Klasse selbst, Arrays aufgelöst) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ClassNode(String name, String packageName, boolean publicClass, Set<String> dependencies)` | Kopiert die Abhängigkeitsmenge unveränderlich. | `name`: Klassenname<br>`packageName`: Paketname<br>`publicClass`: Sichtbarkeit<br>`dependencies`: Abhängigkeiten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String topLevelName()` | Name der äußersten Klasse (ohne `$Nested`-Suffixe). | – | Top-Level-Klassenname | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String packageName()` | – | – | – | – |
| `boolean publicClass()` | – | – | – | – |
| `Set<String> dependencies()` | – | – | – | – |

## `ArchitectureFitness.Rule`

```text
static interface ArchitectureFitness.Rule
```

Eine Fitness-Regel über einem `ClassGraph`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Name der Regel. | – | Regelname | – |
| `List<ArchitectureFitness.Violation> check(ArchitectureFitness.ClassGraph graph)` | Prüft den Graphen. | `graph`: analysierter Klassengraph | gefundene Verstöße (leer = erfüllt) | – |

## `ArchitectureFitness.Violation`

```text
static final record ArchitectureFitness.Violation
```

Ein Regelverstoß.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `rule` | `String` | Name der verletzten Regel |
| `detail` | `String` | Beschreibung (z. B. betroffene Klasse und Ziel) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Violation(String rule, String detail)` | – | `rule`<br>`detail` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String rule()` | – | – | – | – |
| `String detail()` | – | – | – | – |

## `ArenaAllocator`

```text
final class ArenaAllocator implements AutoCloseable
```

Off-Heap-Allokator für Frame-temporäre Puffer über `java.lang.foreign.Arena` (`#5524`). Ein einmal reservierter nativer Block wird per Zeiger-Bump vergeben und mit `reset()` je Frame geleert. `allocate(int, int)` liefert nur einen Offset in `buffer()` und erzeugt kein Java-Objekt. Gelesen und geschrieben wird mit den absoluten Methoden des Puffers. Nicht thread-sicher (ein Frame-Thread).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ArenaAllocator(int capacityBytes)` | Reserviert den nativen Block. | `capacityBytes`: Kapazität in Bytes, größer 0 | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int allocate(int bytes, int alignment)` | Vergibt einen Bereich im aktuellen Frame. | `bytes`: Größe, nicht negativ<br>`alignment`: Zweierpotenz bis 64 | Offset in `buffer()` | `KagayakiException`: wenn die Kapazität nicht reicht<br>`IllegalStateException`: nach `close()` |
| `ByteBuffer buffer()` | Gesamter nativer Block in nativer Byte-Reihenfolge (direkter Puffer, auch für GL-Uploads). | – | Puffer | – |
| `void reset()` | Gibt alle Vergaben des Frames frei. | – | – | – |
| `int used()` | Belegte Bytes seit dem letzten `reset()`. | – | Bytes | – |
| `int highWaterMark()` | Höchste Belegung seit der Erzeugung. | – | Bytes | – |
| `void close()` | – | – | – | – |

## `AspectRatioPolicy`

```text
final class AspectRatioPolicy
```

Plattformneutrale Seitenverhältnis-Richtlinie (`#5511`). Berechnet für ein beliebiges Fenster (4:3 bis 32:9 sowie Hochformat) einheitlich über alle Ziele, wie der logische Canvas dargestellt wird. Die Richtlinie ist eine reine Funktion von Fenstergröße und Konfiguration; sie greift weder auf GLFW noch auf eine Plattform-API zu. Der sichere Bühnenbereich (`safeStage`, logische Koordinaten, Standard `1920×1080`) bleibt in jedem Modus vollständig sichtbar, weil der Skalierungsfaktor immer so gewählt wird, dass er in den Viewport passt. Der Viewport erhält ein Seitenverhältnis aus dem Intervall `[minAspect, maxAspect]`, das dem des Fensters am nächsten liegt. Liegt das Fenster außerhalb, entstehen Balken: `Bars#LETTERBOX` oben/unten (Fenster höher als der Viewport) bzw. `Bars#PILLARBOX` links/rechts (Fenster breiter). Innerhalb des Intervalls füllt der Viewport das Fenster, und das Sichtfeld wird über die Bühne hinaus erweitert.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_STAGE` | `Rect2f` | – | Standard-Bühne `1920×1080`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AspectRatioPolicy fit(Rect2f safeStage)` | Festes Seitenverhältnis der Bühne: Letterbox oder Pillarbox, nie erweitertes Sichtfeld. | `safeStage`: sicherer Bühnenbereich in logischen Koordinaten | Richtlinie | – |
| `static AspectRatioPolicy extended(Rect2f safeStage)` | Erweitertes Sichtfeld ohne Balken für jedes Fenster. | `safeStage`: sicherer Bühnenbereich in logischen Koordinaten | Richtlinie | – |
| `static AspectRatioPolicy extendedBetween(Rect2f safeStage, float minAspect, float maxAspect)` | Erweitertes Sichtfeld innerhalb eines Seitenverhältnis-Intervalls; außerhalb Balken. | `safeStage`: sicherer Bühnenbereich in logischen Koordinaten<br>`minAspect`: kleinstes Breite/Höhe-Verhältnis ohne Balken (z. B. `4/3`)<br>`maxAspect`: größtes Breite/Höhe-Verhältnis ohne Balken (z. B. `21/9`) | Richtlinie | – |
| `AspectRatioPolicy.Layout layout(int windowWidth, int windowHeight)` | Berechnet das Layout für ein Fenster. | `windowWidth`: Fensterbreite in Pixeln (`> 0`)<br>`windowHeight`: Fensterhöhe in Pixeln (`> 0`) | Layout | – |

## `AspectRatioPolicy.Bars`

```text
static final enum AspectRatioPolicy.Bars
```

Art der Balken um den Viewport.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Keine Balken: Viewport füllt das Fenster. |
| `LETTERBOX` | Balken oben und unten (Fenster ist höher als der Viewport). |
| `PILLARBOX` | Balken links und rechts (Fenster ist breiter als der Viewport). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AspectRatioPolicy.Bars[] values()` | – | – | – | – |
| `static AspectRatioPolicy.Bars valueOf(String name)` | – | `name` | – | – |

## `AspectRatioPolicy.Layout`

```text
static final record AspectRatioPolicy.Layout
```

Ergebnis der Layout-Berechnung für eine Fenstergröße.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `viewportPx` | `Rect2f` | Zeichenbereich im Fenster in Pixeln |
| `visibleLogical` | `Rect2f` | sichtbarer Ausschnitt des logischen Canvas (kann über die Bühne hinausreichen) |
| `safeStagePx` | `Rect2f` | sicherer Bühnenbereich in Fensterpixeln |
| `scale` | `float` | Pixel pro logischer Einheit |
| `bars` | `AspectRatioPolicy.Bars` | Balkenart |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Layout(Rect2f viewportPx, Rect2f visibleLogical, Rect2f safeStagePx, float scale, AspectRatioPolicy.Bars bars)` | – | `viewportPx`<br>`visibleLogical`<br>`safeStagePx`<br>`scale`<br>`bars` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float[] toPixel(float logicalX, float logicalY)` | Bildet einen logischen Punkt in Fensterpixel ab. | `logicalX`: logische x-Koordinate<br>`logicalY`: logische y-Koordinate | `{x, y}` in Pixeln | – |
| `String snapshot()` | Stabile Textdarstellung für Layout-Snapshot-Tests (`Locale#ROOT`). | – | eine Zeile mit allen Werten | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Rect2f viewportPx()` | – | – | – | – |
| `Rect2f visibleLogical()` | – | – | – | – |
| `Rect2f safeStagePx()` | – | – | – | – |
| `float scale()` | – | – | – | – |
| `AspectRatioPolicy.Bars bars()` | – | – | – | – |

## `AssetJobScope`

```text
final class AssetJobScope implements AutoCloseable
```

Strukturierter Concurrency-Scope für parallele Asset-Ladevorgänge (Texturen, Shader, `.vjava`-Skripte) mit Cancel-Propagation und automatischem Schließen temporärer `FrameLinearArena`-Instanzen (`#3434`). Hinweis zu Java 21: `java.util.concurrent.StructuredTaskScope` ist in Java 21 noch Preview-API; da KAGAYAKI ohne `--enable-preview` baut, bildet `AssetJobScope` die `StructuredTaskScope`- Semantik exakt auf Java-21-Virtual-Threads ab. Jeder geforkte Ladejob erhält eine auf seinen Virtual-Thread beschränkte temporäre `FrameLinearArena`, die beim regulären Abschluss ebenso wie beim Abbruch eines Parent-Scopes deterministisch im `finally`-Block des Worker-Threads geschlossen wird.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_TEMP_ARENA_BYTES` | `int` | `65536` | Standardgröße einer temporären `FrameLinearArena` pro Ladejob: 64 KiB. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AssetJobScope open(String name)` | Öffnet einen neuen Scope mit `ShutdownPolicy#SHUTDOWN_ON_FAILURE`. | `name`: beschreibender Name des Ladescopes | geöffneter Scope | – |
| `static AssetJobScope open(String name, AssetJobScope.ShutdownPolicy policy)` | Öffnet einen neuen Scope mit expliziter Fehler-Strategie. | `name`: beschreibender Name des Ladescopes<br>`policy`: Fehler-Strategie | geöffneter Scope | – |
| `AssetJobScope openChildScope(String childName)` | Öffnet einen untergeordneten Child-Scope, dessen Lebenszyklus und Abbruch direkt an diesen Parent-Scope gekoppelt sind. | `childName`: Name des Child-Scopes | geöffneter Child-Scope | `IllegalStateException`: wenn dieser Parent-Scope bereits geschlossen ist |
| `<T> AssetJobScope.Subtask<T> forkTexture(String assetId, AssetJobScope.AssetTask<T> task)` | Startet einen Textur-Ladejob auf einem Virtual-Thread. | `assetId`: Asset-Pfad oder -ID<br>`task`: Ladelogik | Subtask-Handle | – |
| `<T> AssetJobScope.Subtask<T> forkTexture(String assetId, int tempArenaBytes, AssetJobScope.AssetTask<T> task)` | Startet einen Textur-Ladejob mit benutzerdefinierter temporärer Arena-Größe. | `assetId`: Asset-Pfad oder -ID<br>`tempArenaBytes`: Größe der temporären Arena in Bytes<br>`task`: Ladelogik | Subtask-Handle | – |
| `<T> AssetJobScope.Subtask<T> forkShader(String assetId, AssetJobScope.AssetTask<T> task)` | Startet einen Shader-Ladejob auf einem Virtual-Thread. | `assetId`: Asset-Pfad oder -ID<br>`task`: Ladelogik | Subtask-Handle | – |
| `<T> AssetJobScope.Subtask<T> forkScript(String assetId, AssetJobScope.AssetTask<T> task)` | Startet einen `.vjava`-Skript-Ladejob auf einem Virtual-Thread. | `assetId`: Asset-Pfad oder -ID<br>`task`: Ladelogik | Subtask-Handle | – |
| `<T> AssetJobScope.Subtask<T> fork(AssetJobScope.AssetKind kind, String assetId, AssetJobScope.AssetTask<T> task)` | Startet einen beliebigen Asset-Ladejob mit Standard-Arena-Größe. | `kind`: Asset-Typ<br>`assetId`: Asset-Pfad oder -ID<br>`task`: Ladelogik | Subtask-Handle | – |
| `<T> AssetJobScope.Subtask<T> fork(AssetJobScope.AssetKind kind, String assetId, int tempArenaBytes, AssetJobScope.AssetTask<T> task)` | Startet einen Asset-Ladejob mit eigener temporärer `FrameLinearArena` auf einem Virtual-Thread. | `kind`: Asset-Typ<br>`assetId`: Asset-Pfad oder -ID<br>`tempArenaBytes`: Kapazität der temporären Arena in Bytes (&gt; 0)<br>`task`: Ladelogik | Subtask-Handle | `IllegalStateException`: wenn der Scope bereits geschlossen ist<br>`IllegalArgumentException`: wenn `tempArenaBytes <= 0` |
| `void cancel()` | Bricht diesen Scope sowie rekursiv alle Child-Scopes und laufenden Subtasks ab. | – | – | – |
| `void shutdown()` | Alias für `cancel()` analog zu `StructuredTaskScope.shutdown()`. | – | – | – |
| `boolean isCancelled()` | Prüft, ob ein Abbruch angefordert wurde. | – | `true`, wenn `cancel()` aufgerufen oder ausgelöst wurde | – |
| `AssetJobScope join()` | Wartet auf den Abschluss aller geforkten Subtasks und Child-Scopes. | – | dieser Scope für flüssige Verkettung | `InterruptedException`: wenn der aufrufende Thread unterbrochen wird |
| `AssetJobScope joinUntil(Instant deadline)` | Wartet höchstens bis zum angegebenen Zeitpunkt auf den Abschluss aller Subtasks und Child-Scopes. | `deadline`: spätester Zeitpunkt | dieser Scope | `InterruptedException`: wenn der aufrufende Thread unterbrochen wird<br>`TimeoutException`: wenn die Frist abgelaufen ist, bevor alle Jobs beendet waren |
| `void throwIfFailed()` | Wirft die erste fehlgeschlagene Ausnahme, falls ein Subtask im Zustand `SubtaskState#FAILED` endete. | – | – | `ExecutionException`: wenn mindestens ein Subtask fehlgeschlagen ist |
| `void close()` | Schließt den Scope: falls noch nicht gejoint wurde oder aktive Jobs laufen, werden alle Jobs und Child-Scopes abgebrochen und bis zu deren vollständigem Beenden (inklusive Arena-Freigabe) gewartet. | – | – | – |
| `String name()` | Liefert den Namen dieses Scopes. | – | Scope-Name | – |
| `int activeJobCount()` | Liefert die Anzahl aktuell noch laufender Subtasks (inklusive Child-Scopes). | – | aktive Jobs | – |
| `List<FrameLinearArena> trackedArenas()` | Liefert alle in diesem Scope und seinen Child-Scopes erzeugten temporären `FrameLinearArena`-Instanzen. | – | unveränderliche Liste der Arenen | – |
| `int openArenaCount()` | Zählt, wie viele der getrackten temporären Arenen aktuell noch nicht geschlossen sind. | – | Anzahl offener Arenen | – |

## `AssetJobScope.AssetKind`

```text
static final enum AssetJobScope.AssetKind
```

Art des zu ladenden Assets.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TEXTURE` | Bild-/Texturdaten (z. B. PNG/DDS-Dekodierung). |
| `SHADER` | Shader-Quellen oder -Bytecode. |
| `VJAVA_SCRIPT` | `.vjava`-Skriptdatei oder -Modul. |
| `GENERIC` | Sonstige Asset-Daten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AssetJobScope.AssetKind[] values()` | – | – | – | – |
| `static AssetJobScope.AssetKind valueOf(String name)` | – | `name` | – | – |

## `AssetJobScope.AssetTask`

```text
static interface AssetJobScope.AssetTask<T>
```

Funktionaler Vertrag für einen strukturierten Asset-Ladejob.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `T load(AssetJobScope.JobContext context)` | Führt den Ladevorgang im angegebenen `JobContext` aus. | `context`: Ausführungskontext mit Abbruchprüfung und temporärer Arena | geladenes Asset-Ergebnis | `Exception`: bei Lade- oder Abbruchfehler |

## `AssetJobScope.JobContext`

```text
static final class AssetJobScope.JobContext
```

Ausführungskontext innerhalb eines geforkten Ladejobs.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AssetJobScope.AssetKind assetKind()` | Liefert die Asset-Kategorie dieses Jobs. | – | Asset-Typ | – |
| `String assetId()` | Liefert die Kennung bzw. den Pfad des Assets. | – | Asset-ID | – |
| `FrameLinearArena tempArena()` | Liefert die primäre temporäre `FrameLinearArena` dieses Jobs (nur für diesen Virtual-Thread). | – | temporäre Arena | – |
| `FrameLinearArena allocateTempArena(int capacityBytes)` | Alloziert eine weitere temporäre `FrameLinearArena` für diesen Job, die beim Job-Ende oder Scope-Abbruch ebenfalls automatisch geschlossen wird. | `capacityBytes`: Kapazität in Bytes (&gt; 0) | neu erzeugte `FrameLinearArena` | `CancellationException`: wenn der Scope bereits abgebrochen wurde |
| `boolean isCancelled()` | Prüft, ob dieser Scope (oder ein übergeordneter Parent-Scope) abgebrochen oder der Thread unterbrochen wurde. | – | `true` bei Abbruch | – |
| `void checkCancelled()` | Wirft eine `CancellationException`, falls der Scope abgebrochen wurde. | – | – | `CancellationException`: bei aktivem Abbruch |

## `AssetJobScope.ShutdownPolicy`

```text
static final enum AssetJobScope.ShutdownPolicy
```

Fehlerbehandlungs-Strategie analog zu `StructuredTaskScope`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SHUTDOWN_ON_FAILURE` | Bricht bei erstem Fehler eines Subtasks automatisch alle Geschwister- und Child-Scopes ab. |
| `WAIT_ALL` | Wartet auf alle Subtasks und sammelt eventuelle Fehler. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AssetJobScope.ShutdownPolicy[] values()` | – | – | – | – |
| `static AssetJobScope.ShutdownPolicy valueOf(String name)` | – | `name` | – | – |

## `AssetJobScope.Subtask`

```text
static final class AssetJobScope.Subtask<T>
```

Handle auf einen geforkten Asset-Ladejob innerhalb eines `AssetJobScope`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AssetJobScope.AssetKind assetKind()` | Liefert die Asset-Kategorie. | – | Asset-Typ | – |
| `String assetId()` | Liefert die Asset-Kennung. | – | Asset-ID | – |
| `AssetJobScope.SubtaskState state()` | Liefert den aktuellen Zustand dieses Subtasks. | – | Zustand | – |
| `boolean isDone()` | Prüft, ob der Subtask vollständig beendet ist (inklusive Arena-Bereinigung). | – | `true`, sobald fertig | – |
| `T get()` | Liefert das Ergebnis nach erfolgreichem Abschluss. | – | Ladeergebnis | `IllegalStateException`: wenn der Subtask nicht im Zustand `SubtaskState#SUCCESS` ist |
| `Throwable exception()` | Liefert die aufgetretene Ausnahme bei `SubtaskState#FAILED` oder `SubtaskState#CANCELLED`. | – | Ausnahme oder `null` | – |

## `AssetJobScope.SubtaskState`

```text
static final enum AssetJobScope.SubtaskState
```

Lebenszyklus-Zustand eines geforkten Ladejobs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNAVAILABLE` | Läuft noch oder wurde noch nicht abgeschlossen. |
| `SUCCESS` | Erfolgreich abgeschlossen. |
| `FAILED` | Mit Ausnahme fehlgeschlagen. |
| `CANCELLED` | Durch Scope-Abbruch oder Thread-Interrupt beendet. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AssetJobScope.SubtaskState[] values()` | – | – | – | – |
| `static AssetJobScope.SubtaskState valueOf(String name)` | – | `name` | – | – |

## `AuthoritativeGameLoop`

```text
final class AuthoritativeGameLoop
```

Server-autoritative Spielsitzung (`#5045`): headless Serverloop mit festem Tick, Eingabe-Warteschlange je Client und Snapshot-Versand nach Relevanz. • Fester Tick: `run(long)` plant jeden Tick auf die absolute Frist `start + n·Periode` und schläft dazwischen per `LockSupport#parkNanos(long)` (kein Spinnen, damit der Server wenig CPU belegt). Verspätete Ticks werden ohne Drift nachgeholt; `Stats` meldet Rate, Verspätung und Thread-CPU-Zeit. • Eingaben: `submitInput(int, long, int, float, float)` ist thread-sicher (Netzwerk-Threads) und legt die Eingabe in den begrenzten Primitiv-Ringpuffer des Clients; der Tick wendet alle Eingaben mit `inputTick ≤ aktueller Tick` in Ankunftsreihenfolge an. Überlauf verwirft die neue Eingabe und zählt sie. • Relevanz: Pro Client werden Entitäten innerhalb von `relevanceRadius` um seine Fokus-Entität in jedem Tick, alle übrigen nur jeden `farUpdateInterval`-ten Tick (gestaffelt nach Entitäts-ID) berücksichtigt; überschreitet das `maxEntitiesPerSnapshot`, gewinnen die nächsten (Quickselect). • Snapshot-Format: `long tick, int count`, dann je Entität die Bytes aus `Simulation#writeEntity(int, ByteBuffer)` (Little Endian). Der Puffer wird wiederverwendet; die `SnapshotSink` muss ihn vor der Rückkehr kopieren/versenden.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AuthoritativeGameLoop(AuthoritativeGameLoop.Config config, AuthoritativeGameLoop.Simulation simulation, AuthoritativeGameLoop.SnapshotSink sink)` | Erzeugt eine Sitzung. | `config`: Konfiguration<br>`simulation`: autoritative Simulation<br>`sink`: Snapshot-Transport | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int connect()` | Verbindet einen Client. | – | Client-ID | `IllegalStateException`: wenn alle Plätze belegt sind |
| `void disconnect(int clientId)` | Trennt einen Client und verwirft seine offenen Eingaben. | `clientId`: Client | – | – |
| `boolean submitInput(int clientId, long forTick, int buttons, float moveX, float moveY)` | Nimmt eine Eingabe entgegen (thread-sicher). | `clientId`: Client<br>`forTick`: Ziel-Tick<br>`buttons`: Tasten<br>`moveX`: Bewegung X<br>`moveY`: Bewegung Y | `false`, wenn verworfen (nicht verbunden oder Warteschlange voll) | – |
| `long tick()` | Aktueller Tick (Anzahl ausgeführter Ticks). | – | Tick | – |
| `void stop()` | Fordert das Ende von `run(long)` nach dem laufenden Tick an (thread-sicher). | – | – | – |
| `void runTick()` | Führt genau einen Tick aus (Eingaben → Simulation → Snapshots). Nur vom Server-Thread aufrufen. | – | – | – |
| `AuthoritativeGameLoop.Stats run(long ticks)` | Läuft im aufrufenden Thread mit fester Tickrate, bis `ticks` Ticks ausgeführt sind oder `stop()` aufgerufen wurde. | `ticks`: Anzahl Ticks (&gt; 0) | Statistik dieses Laufs | – |

## `AuthoritativeGameLoop.Config`

```text
static final record AuthoritativeGameLoop.Config
```

Konfiguration.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tickHz` | `double` | Tickrate (&gt; 0) |
| `maxClients` | `int` | maximale Clients (&gt; 0) |
| `inputQueueCapacity` | `int` | Kapazität der Eingabe-Warteschlange je Client (&gt; 0) |
| `relevanceRadius` | `float` | Radius für Voll-Updates (&gt; 0) |
| `maxEntitiesPerSnapshot` | `int` | Obergrenze je Snapshot (&gt; 0) |
| `farUpdateInterval` | `int` | Takt für entfernte Entitäten in Ticks (≥ 1) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(double tickHz, int maxClients, int inputQueueCapacity, float relevanceRadius, int maxEntitiesPerSnapshot, int farUpdateInterval)` | Validierender Konstruktor. | `tickHz`: Tickrate<br>`maxClients`: Clients<br>`inputQueueCapacity`: Kapazität<br>`relevanceRadius`: Radius<br>`maxEntitiesPerSnapshot`: Obergrenze<br>`farUpdateInterval`: Takt | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AuthoritativeGameLoop.Config defaults()` | Standardkonfiguration: 60 Hz, 64 Clients, 32 Eingaben, Radius 50, 64 Entitäten, entfernte alle 10 Ticks. | – | Konfiguration | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double tickHz()` | – | – | – | – |
| `int maxClients()` | – | – | – | – |
| `int inputQueueCapacity()` | – | – | – | – |
| `float relevanceRadius()` | – | – | – | – |
| `int maxEntitiesPerSnapshot()` | – | – | – | – |
| `int farUpdateInterval()` | – | – | – | – |

## `AuthoritativeGameLoop.Input`

```text
static final class AuthoritativeGameLoop.Input
```

Wiederverwendete Eingabe eines Clients.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `tick` | `long` | – | Tick, für den die Eingabe bestimmt ist. |
| `buttons` | `int` | – | Tasten-Bitmaske. |
| `moveX` | `float` | – | Bewegung X in `[-1, 1]`. |
| `moveY` | `float` | – | Bewegung Y in `[-1, 1]`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Input()` | Erzeugt eine leere Eingabe. | – | – |

## `AuthoritativeGameLoop.Simulation`

```text
static interface AuthoritativeGameLoop.Simulation
```

Spielsimulation, die der Server autoritativ fortschreibt (nur vom Server-Thread aufgerufen).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void applyInput(int clientId, AuthoritativeGameLoop.Input input)` | Wendet eine Client-Eingabe an. | `clientId`: Client<br>`input`: wiederverwendete Eingabe (nicht speichern) | – | – |
| `void step(long tick, double dtSeconds)` | Schreitet die Welt um einen Tick fort. | `tick`: Tick-Nummer<br>`dtSeconds`: feste Tickdauer | – | – |
| `int entityCount()` | Anzahl der Entitäten. | – | Anzahl | – |
| `float entityX(int entity)` | X-Position einer Entität. | `entity`: Index | X | – |
| `float entityY(int entity)` | Y-Position einer Entität. | `entity`: Index | Y | – |
| `int focusEntity(int clientId)` | Fokus-Entität (Avatar) eines Clients. | `clientId`: Client | Entitätsindex | – |
| `void writeEntity(int entity, ByteBuffer out)` | Serialisiert eine Entität in den Snapshot. | `entity`: Index<br>`out`: Zielpuffer | – | – |
| `int maxEntityBytes()` | Maximale Bytes je serialisierter Entität. | – | Bytes | – |

## `AuthoritativeGameLoop.SnapshotSink`

```text
static interface AuthoritativeGameLoop.SnapshotSink
```

Empfänger der Snapshots (Transport).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void send(int clientId, long tick, ByteBuffer snapshot)` | Versendet einen Snapshot. | `clientId`: Client<br>`tick`: Tick<br>`snapshot`: Puffer (Position 0 bis Limit), nur bis zur Rückkehr gültig | – | – |

## `AuthoritativeGameLoop.Stats`

```text
static final record AuthoritativeGameLoop.Stats
```

Laufzeitstatistik.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `ticks` | `long` | ausgeführte Ticks |
| `wallNanos` | `long` | Wanduhrzeit des Laufs |
| `cpuNanos` | `long` | CPU-Zeit des Server-Threads im Lauf (`-1`, wenn nicht messbar) |
| `maxLatenessNanos` | `long` | größte Verspätung eines Tickstarts gegenüber seiner Frist |
| `lateTicks` | `long` | Ticks, die mehr als eine Periode zu spät starteten |
| `snapshotsSent` | `long` | versendete Snapshots |
| `entitiesSent` | `long` | versendete Entitätseinträge |
| `inputsApplied` | `long` | angewendete Eingaben |
| `inputsDropped` | `long` | wegen Überlauf verworfene Eingaben |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Stats(long ticks, long wallNanos, long cpuNanos, long maxLatenessNanos, long lateTicks, long snapshotsSent, long entitiesSent, long inputsApplied, long inputsDropped)` | – | `ticks`<br>`wallNanos`<br>`cpuNanos`<br>`maxLatenessNanos`<br>`lateTicks`<br>`snapshotsSent`<br>`entitiesSent`<br>`inputsApplied`<br>`inputsDropped` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double achievedHz()` | Erreichte Tickrate. | – | Ticks pro Sekunde | – |
| `double coreUtilization()` | Anteil eines CPU-Kerns. | – | CPU-Zeit / Wanduhrzeit (`-1`, wenn nicht messbar) | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long ticks()` | – | – | – | – |
| `long wallNanos()` | – | – | – | – |
| `long cpuNanos()` | – | – | – | – |
| `long maxLatenessNanos()` | – | – | – | – |
| `long lateTicks()` | – | – | – | – |
| `long snapshotsSent()` | – | – | – | – |
| `long entitiesSent()` | – | – | – | – |
| `long inputsApplied()` | – | – | – | – |
| `long inputsDropped()` | – | – | – | – |

## `AutoSaveSafetyLock`

```text
final class AutoSaveSafetyLock
```

Verschiebt automatische Speicherungen, solange ein QTE- oder Combo-Fenster läuft, höchstens 2 s (`#2506`). Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_DELAY_MS` | `long` | `2000` | Längste Verzögerung. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AutoSaveSafetyLock()` | Erstellt die Sperre. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setCriticalInputWindow(boolean inWindow)` | Öffnet oder schließt das kritische Fenster; beim Schließen läuft eine wartende Speicherung sofort. | `inWindow`: `true` während des Fensters | – | – |
| `boolean inCriticalInputWindow()` | Gibt an, ob ein kritisches Fenster läuft. | – | `true` im Fenster | – |
| `void request(Runnable save, long timeMs)` | Fordert eine Speicherung an; mehrere Anforderungen im Fenster werden zur letzten zusammengefasst. | `save`: Speicheraktion<br>`timeMs`: monotone Zeit in Millisekunden | – | – |
| `void update(long timeMs)` | Führt eine zu lange wartende Speicherung aus. | `timeMs`: monotone Zeit in Millisekunden | – | – |

## `BatteryMonitor`

```text
final class BatteryMonitor
```

Meldet je Sitzung einmal einen fast leeren Controller-Akku (`#2487`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `WARNING_PERCENT` | `int` | `15` | Unter diesem Ladestand wird gewarnt. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BatteryMonitor(EngineEventBus bus)` | Erstellt den Monitor. | `bus`: Ziel für `LowBatteryWarningEvent` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void acceptDualSenseStatus(int status)` | Verarbeitet das Statusbyte eines DualSense-Input-Reports: untere vier Bit Ladestand in Zehnerschritten, obere vier Bit Ladezustand (0 = entlädt). | `status`: Statusbyte | – | – |
| `void accept(int level, boolean charging)` | Verarbeitet einen Ladestand. | `level`: Stufe `0..10`<br>`charging`: `true`, solange das Gerät lädt | – | – |

## `BinaryScanner`

```text
final class BinaryScanner
```

Auswahl durch Halbieren für Schalterbedienung (`#2598`): 32 Felder brauchen 5 Entscheidungen und eine Bestätigung.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BinaryScanner(int size)` | Erzeugt die Instanz. | `size`: Anzahl der Felder, mindestens 1 | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int low()` | Liefert den Anfang des markierten Bereichs. | – | erstes Feld, ab 0 | – |
| `int middle()` | Liefert die Grenze zwischen beiden Hälften. | – | erstes Feld der oberen Hälfte | – |
| `void choose(boolean upper)` | Wählt eine Hälfte. | `upper`: obere Hälfte | – | – |
| `int confirm()` | Bestätigt das übrig gebliebene Feld und beginnt von vorn. | – | Feld oder `-1`, solange noch mehrere markiert sind | – |
| `int activations()` | Liefert die Zahl der Schalterbetätigungen. | – | Betätigungen seit Beginn | – |

## `BindingConflictDialogModel`

```text
final record BindingConflictDialogModel
```

Daten für den Konflikt-Dialog beim Neubelegen (`#2500`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `action` | `String` | Aktion, die neu belegt wird |
| `setName` | `String` | ihr Action-Set |
| `control` | `String` | gewünschtes Steuerelement |
| `conflicts` | `List<BindingConflictDialogModel.Conflict>` | bereits belegte Stellen in allen geprüften Sets |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BindingConflictDialogModel(String action, String setName, String control, List<BindingConflictDialogModel.Conflict> conflicts)` | Kopiert die Konfliktliste. | `action`<br>`setName`<br>`control`<br>`conflicts` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Optional<BindingConflictDialogModel> check(List<InputActionSet> sets, String setName, String action, String control)` | Prüft eine neue Belegung gegen alle Sets. | `sets`: übergeordnete und parallele Sets einschließlich des eigenen<br>`setName`: Set der Aktion<br>`action`: Aktion<br>`control`: gewünschtes Steuerelement | Dialogdaten, leer ohne Konflikt | – |
| `List<InputActionSet> apply(List<InputActionSet> sets, BindingConflictDialogModel.Choice choice)` | Wendet die Auswahl an. | `sets`: dieselben Sets wie bei `check`<br>`choice`: Auswahl | neue Sets in gleicher Reihenfolge | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String action()` | – | – | – | – |
| `String setName()` | – | – | – | – |
| `String control()` | – | – | – | – |
| `List<BindingConflictDialogModel.Conflict> conflicts()` | – | – | – | – |

## `BindingConflictDialogModel.Choice`

```text
static final enum BindingConflictDialogModel.Choice
```

Auswahl im Dialog.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SWAP` | Tauschen: die andere Aktion bekommt die bisherige Belegung. |
| `DUPLICATE` | Doppelt belegen. |
| `CANCEL` | Abbrechen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BindingConflictDialogModel.Choice[] values()` | – | – | – | – |
| `static BindingConflictDialogModel.Choice valueOf(String name)` | – | `name` | – | – |

## `BindingConflictDialogModel.Conflict`

```text
static final record BindingConflictDialogModel.Conflict
```

Eine bestehende Belegung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `setName` | `String` | Action-Set |
| `action` | `String` | Aktion |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Conflict(String setName, String action)` | – | `setName`<br>`action` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String setName()` | – | – | – | – |
| `String action()` | – | – | – | – |

## `BlenderViewportPreset`

```text
final class BlenderViewportPreset
```

Viewport-Belegung wie in Blender (`#2495`): Mittelklick dreht, `Shift+Mittelklick` verschiebt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BlenderViewportPreset.Action resolve(int button, int mods)` | Ordnet eine Maustaste zu. | `button`: GLFW-Maustaste<br>`mods`: GLFW-Modifikatoren | Aktion | – |

## `BlenderViewportPreset.Action`

```text
static final enum BlenderViewportPreset.Action
```

Auslösbare Viewport-Aktion.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Keine. |
| `ORBIT` | Kamera umkreisen. |
| `PAN` | Ansicht verschieben. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BlenderViewportPreset.Action[] values()` | – | – | – | – |
| `static BlenderViewportPreset.Action valueOf(String name)` | – | `name` | – | – |

## `BlinkSwitchAdapter`

```text
final class BlinkSwitchAdapter implements VirtualActionSource
```

Macht aus bewusstem Blinzeln einen Switch-Taster (`#2561`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `VOLUNTARY_MS` | `long` | `350` | Ab dieser Dauer gilt ein Lidschluss als Absicht. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BlinkSwitchAdapter()` | Erstellt den Adapter. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void blink(long durationMs)` | Meldet einen Lidschluss des Eye-Trackers oder der Kamera. | `durationMs`: Dauer | – | – |
| `String id()` | – | – | – | – |
| `VirtualActionSource.Kind kind()` | – | – | – | – |
| `void poll(long frame, VirtualActionSource.Sink sink)` | – | `frame`<br>`sink` | – | – |

## `BlockingLoopFrameDriver`

```text
final class BlockingLoopFrameDriver implements FrameDriver
```

Desktop-`FrameDriver`: klassische blockierende Schleife mit optionalem Frame-Pacing (`#5427`). Das Pacing arbeitet mit absoluten Deadlines (`start + n · frameNanos`), sodass Schlaf-Ungenauigkeiten nicht akkumulieren. Uhr und Schlaffunktion sind injizierbar, damit die Schleife headless und deterministisch testbar ist.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BlockingLoopFrameDriver(long targetFrameNanos)` | Erzeugt einen Treiber auf `System#nanoTime()` und `LockSupport#parkNanos(long)`. | `targetFrameNanos`: Ziel-Frame-Dauer (`0` = ungebremst, z. B. bei VSync durch Buffer-Swap) | – |
| `BlockingLoopFrameDriver(LongSupplier clock, LongConsumer sleeper, long targetFrameNanos)` | Erzeugt einen Treiber mit injizierter Uhr und Schlaffunktion. | `clock`: monotone Uhr in Nanosekunden<br>`sleeper`: schläft ungefähr die übergebene Anzahl Nanosekunden<br>`targetFrameNanos`: Ziel-Frame-Dauer (`0` = ungebremst) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void start(FrameDriver.FrameCallback callback)` | – | `callback` | – | – |
| `void stop()` | – | – | – | – |
| `boolean isRunning()` | – | – | – | – |
| `long frameCount()` | – | – | – | – |

## `BounceTelemetry`

```text
final class BounceTelemetry
```

Zählt prellende Tasten und schlägt eine Entprellzeit vor (`#2533`). Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BounceTelemetry()` | Erstellt die Zählung. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `OptionalInt press(int key, long timeMs)` | Meldet einen Tastendruck. | `key`: Taste<br>`timeMs`: monotone Zeit | beim fünften Preller in 10 s der Vorschlag für `minClickIntervalMs` | – |

## `CalligraphyNib`

```text
final class CalligraphyNib
```

Strichbreite aus Stiftdruck und Neigung (`#2559`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float width(float maxWidth, float pressure, float altitudeRadians)` | Berechnet die Breite als `maxWidth * pressure * sin(altitude)`. | `maxWidth`: Breite bei vollem Druck und senkrechtem Stift<br>`pressure`: Druck in `[0, 1]`<br>`altitudeRadians`: Winkel zwischen Stift und Fläche | Strichbreite | – |

## `CapabilityServiceProxy`

```text
final class CapabilityServiceProxy
```

Dynamische Service-Proxys, die Manifest-Capabilities zur Laufzeit erzwingen — ohne `SecurityManager` (`#2823`). Ein Host-Dienst wird Plugins nie direkt, sondern nur als `Proxy` übergeben. Vor jedem Aufruf prüft der Proxy die `RequiresCapability`-Annotation der Interface-Methode (bzw. des Interfaces) gegen die gewährten Capabilities und wirft andernfalls eine `PluginSecurityException`, ohne die Implementierung zu erreichen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static <T> T wrap(Class<T> serviceType, T target, String pluginId, Set<PluginCapability> granted)` | Umhüllt eine Dienst-Implementierung mit einem Capability-Proxy. | `serviceType`: Dienst-Interface<br>`target`: Implementierung des Hosts<br>`pluginId`: Kennung des aufrufenden Plugins<br>`granted`: gewährte Capabilities | Proxy, der jede geschützte Methode prüft | `IllegalArgumentException`: wenn `serviceType` kein Interface ist |
| `static Set<PluginCapability> requiredCapabilities(Class<?> serviceType, Method method)` | Liefert die Capabilities, die ein Aufruf von `method` erfordert. | `serviceType`: Dienst-Interface<br>`method`: Interface-Methode | benötigte Capabilities (leer = frei zugänglich) | – |

## `CborControlFrame`

```text
final record CborControlFrame
```

Liest CBOR-Frames selbstgebauter Controller (`#2539`): eine Map aus kurzen Textschlüsseln und vorzeichenlosen Ganzzahlen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `values` | `Map<String, Integer>` | Schlüssel und Werte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CborControlFrame(Map<String, Integer> values)` | – | `values` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CborControlFrame parse(byte[] data)` | Liest einen Frame. | `data`: Bytes des Frames | Frame | `IllegalArgumentException`: bei abgeschnittenen oder anderen Daten |
| `OptionalInt button()` | Liefert die gedrückte Taste. | – | Tastennummer aus `btn` | – |
| `float potentiometer()` | Liefert das Potentiometer aus `pot`. | – | Wert in `[0, 1]` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, Integer> values()` | – | – | – | – |

## `ChargeComboTracker`

```text
final class ChargeComboTracker
```

Ladebewegung mit Karenzzeit: lange genug zurück halten, dann kurz danach vorwärts plus Taste (`#2518`). Ein Aufruf je Tick. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ChargeComboTracker(int chargeTicks, int graceTicks)` | Erstellt den Tracker. | `chargeTicks`: Mindestladezeit in Ticks<br>`graceTicks`: Karenzzeit nach dem Loslassen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean tick(boolean charging, boolean forward, boolean buttonPressed)` | Verarbeitet einen Tick. | `charging`: Laderichtung gehalten<br>`forward`: Auslöserichtung gehalten<br>`buttonPressed`: Taste in diesem Tick gedrückt | `true`, wenn die Kombination auslöst | – |

## `ChaseLevDeque`

```text
final class ChaseLevDeque<T>
```

Lock-freie Work-Stealing-Deque nach Chase/Lev (`#3425`). Genau ein Besitzer-Thread darf `push(Object)` und `pop()` am unteren Ende aufrufen; beliebig viele Diebe-Threads entnehmen per `steal()` am oberen Ende. Der Ringpuffer wächst bei Bedarf (Zweierpotenzen), Konflikte um das letzte Element werden per CAS auf `top` aufgelöst.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `INITIAL_CAPACITY` | `int` | `64` | Minimale (und initiale) Kapazität des Ringpuffers. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ChaseLevDeque()` | Erzeugt eine leere Deque. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void push(T item)` | Legt ein Element am unteren Ende ab (nur Besitzer-Thread). | `item`: abzulegendes Element, nicht `null` | – | `NullPointerException`: wenn `item` `null` ist |
| `T pop()` | Entnimmt das zuletzt abgelegte Element am unteren Ende (nur Besitzer-Thread, LIFO). | – | Element oder `null`, wenn die Deque leer ist oder ein Dieb das letzte Element gewann | – |
| `T steal()` | Stiehlt das älteste Element am oberen Ende (beliebiger Thread, FIFO). | – | gestohlenes Element oder `null`, wenn leer oder ein anderer Thread schneller war | – |
| `int sizeEstimate()` | Liefert eine (unter Nebenläufigkeit nur näherungsweise) Elementanzahl. | – | geschätzte Anzahl abgelegter Elemente, nie negativ | – |
| `boolean isEmpty()` | Prüft, ob die Deque (näherungsweise) leer ist. | – | `true`, wenn keine Elemente sichtbar sind | – |
| `int capacity()` | Liefert die aktuelle Kapazität des Ringpuffers. | – | Kapazität in Elementen | – |

## `ChoiceArcLayout`

```text
final class ChoiceArcLayout
```

Ordnet Auswahlmöglichkeiten für Einhandbedienung auf einem 110°-Bogen in einer unteren Ecke an (`#2594`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ARC_DEGREES` | `float` | `110.0` | Bogenweite in Grad. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<Vector2f> positions(int count, float width, float height, float radius, boolean rightThumb)` | Berechnet die Mittelpunkte. | `count`: Anzahl der Möglichkeiten<br>`width`: Breite der Fläche<br>`height`: Höhe der Fläche<br>`radius`: Bogenradius<br>`rightThumb`: ob rechts unten angeordnet wird | Mittelpunkte vom waagerechten zum senkrechten Ende | – |

## `ChordResolver`

```text
final class ChordResolver
```

Chord-Disambiguierung für gleichzeitige Tastenkombinationen (`#2432`). Eine Chord-Regel (z. B. `L1+R1`) feuert, sobald alle ihre Tasten gehalten werden und zwischen erstem und letztem Druck höchstens das Slop-Fenster liegt (Standard 32 ms, inklusive). Einzelaktionen von Tasten, die in einer Regel vorkommen, behandelt die Regel-`Policy`: • `Policy#HOLD`: Die Einzelaktion wird zurückgehalten und erst nach Ablauf des Fensters (bzw. beim Loslassen) gefeuert; kommt der Chord zustande, entfällt sie vollständig. • `Policy#SPECULATIVE`: Die Einzelaktion feuert sofort; kommt der Chord zustande, wird sie per `Kind#CANCEL` zurückgenommen. Tasten ohne Regel feuern sofort. Zeitstempel sind Nanosekunden einer monotonen Uhr; der Aufrufer ruft `poll(long)` einmal pro Frame/Tick auf.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_SLOP_NANOS` | `long` | `32000000` | Standard-Slop-Fenster: 32 ms. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ChordResolver()` | Resolver mit 32-ms-Fenster. | – | – |
| `ChordResolver(long slopNanos)` | Resolver mit eigenem Fenster. | `slopNanos`: Slop-Fenster in ns (`>= 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ChordResolver addChord(String name, Collection<String> buttons, ChordResolver.Policy policy)` | Registriert eine Chord-Regel. Größere Chords haben bei gleichzeitiger Erfüllung Vorrang. | `name`: Aktionsname des Chords (z. B. `"A+B"`)<br>`buttons`: mindestens zwei verschiedene Tasten<br>`policy`: Umgang mit den Einzelaktionen | dieser Resolver | – |
| `List<ChordResolver.Event> press(String button, long timeNanos)` | Verarbeitet einen Tastendruck. | `button`: Taste<br>`timeNanos`: Zeitpunkt | ausgelöste Ereignisse in Reihenfolge | – |
| `List<ChordResolver.Event> release(String button, long timeNanos)` | Verarbeitet ein Loslassen; eine noch zurückgehaltene Einzelaktion (kurzer Tipp) feuert jetzt. | `button`: Taste<br>`timeNanos`: Zeitpunkt | ausgelöste Ereignisse | – |
| `List<ChordResolver.Event> poll(long timeNanos)` | Feuert zurückgehaltene Einzelaktionen, deren Fenster abgelaufen ist (`now - press > slop`). | `timeNanos`: aktuelle Zeit | ausgelöste Ereignisse in Druckreihenfolge | – |

## `ChordResolver.Event`

```text
static final record ChordResolver.Event
```

Aufgelöstes Ereignis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `ChordResolver.Kind` | Art |
| `action` | `String` | Aktionsname (Taste oder Chord-Name) |
| `timeNanos` | `long` | Zeitpunkt der Auflösung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Event(ChordResolver.Kind kind, String action, long timeNanos)` | – | `kind`<br>`action`<br>`timeNanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `ChordResolver.Kind kind()` | – | – | – | – |
| `String action()` | – | – | – | – |
| `long timeNanos()` | – | – | – | – |

## `ChordResolver.Kind`

```text
static final enum ChordResolver.Kind
```

Ereignisart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FIRE` | Aktion auslösen. |
| `CANCEL` | Spekulativ ausgelöste Aktion zurücknehmen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ChordResolver.Kind[] values()` | – | – | – | – |
| `static ChordResolver.Kind valueOf(String name)` | – | `name` | – | – |

## `ChordResolver.Policy`

```text
static final enum ChordResolver.Policy
```

Umgang mit Einzelaktionen einer Chord-Taste.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HOLD` | Einzelaktion bis zum Ablauf des Fensters unterdrücken. |
| `SPECULATIVE` | Einzelaktion sofort feuern und beim Chord zurücknehmen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ChordResolver.Policy[] values()` | – | – | – | – |
| `static ChordResolver.Policy valueOf(String name)` | – | `name` | – | – |

## `CircularMotionSolver`

```text
final class CircularMotionSolver
```

Erkennt ganze Kreisbewegungen (360 und 720 Grad) mit Toleranz: sechs von acht Oktanten je Umdrehung (`#2517`). Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CircularMotionSolver(int turns, long windowMs)` | Erstellt den Erkenner. | `turns`: 1 für 360 Grad, 2 für 720 Grad<br>`windowMs`: Zeitfenster für die ganze Bewegung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean update(int direction, long timeMs)` | Verarbeitet eine Richtung. | `direction`: Numpad-Richtung 1 bis 9<br>`timeMs`: monotone Zeit | `true` genau dann, wenn der Kreis vollständig wird | – |

## `ClipRecorder`

```text
final class ClipRecorder
```

Speichert auf Knopfdruck ein Bildschirmfoto zusammen mit den letzten 300 Eingabe-Frames (`#2576`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAMES` | `int` | `300` | Zahl der behaltenen Frames. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ClipRecorder()` | Erzeugt den leeren Rekorder. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void record(InputFrameSnapshot frame)` | Merkt einen Frame. | `frame`: Eingabe-Frame | – | – |
| `Path save(Path projectDir, String name, byte[] png)` | Schreibt beide Dateien nach `clips/`; entsteht nur eine, wird keine behalten. | `projectDir`: Projektordner<br>`name`: Dateiname ohne Endung und ohne Pfadanteile<br>`png`: Bildschirmfoto | Pfad des Bildes; die Eingaben liegen daneben mit Endung `.vinput` | `IOException`: wenn nicht geschrieben werden kann |

## `CoinCredit`

```text
final class CoinCredit
```

Kreditzähler für Automaten (`#2569`): Ein Münzimpuls erhöht den Kredit, Start ist nur mit Kredit möglich.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CoinCredit()` | Erzeugt den Zähler ohne Kredit. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void coin(boolean coinDown)` | Wertet die Münzleitung aus; gezählt wird nur die steigende Flanke. | `coinDown`: Zustand von `Coin1` | – | – |
| `boolean start()` | Verbraucht einen Kredit für `Player1Start`. | – | ob gestartet werden darf | – |
| `int credits()` | Liefert den Stand. | – | Kredite | – |

## `CommandStack`

```text
final class CommandStack
```

Bounded undo/redo command history stack for Studio authoring tools and reversible engine operations. Executing a new `EngineCommand` clears any pending redo history and trims the oldest undo entry whenever the configured `maxDepth` is exceeded.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_MAX_DEPTH` | `int` | `100` | Default maximum number of retained undo commands. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CommandStack()` | Creates a `CommandStack` with `DEFAULT_MAX_DEPTH`. | – | – |
| `CommandStack(int maxDepth)` | Creates a `CommandStack` with a custom maximum undo depth. | `maxDepth`: maximum number of undoable commands retained (must be `>= 1`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int getMaxDepth()` | Returns the configured maximum undo history depth. | – | maximum undo stack depth | – |
| `void execute(EngineCommand command)` | Executes `command`, pushes it onto the undo stack, clears the redo stack, and trims the oldest undo entry if `getMaxDepth()` is exceeded. | `command`: command to execute (must not be null) | – | – |
| `boolean canUndo()` | Returns whether at least one command is available to undo. | – | `true` if `undo()` can revert a command | – |
| `boolean canRedo()` | Returns whether at least one previously undone command is available to redo. | – | `true` if `redo()` can re-execute a command | – |
| `boolean undo()` | Undoes the most recently executed command and moves it to the redo stack. | – | `true` if a command was undone, or `false` if the undo stack was empty | – |
| `boolean redo()` | Re-executes the most recently undone command and moves it back to the undo stack. | – | `true` if a command was redone, or `false` if the redo stack was empty | – |
| `Optional<String> nextUndoDescription()` | Returns the description of the next command that would be reverted by `undo()`. | – | optional undo description | – |
| `Optional<String> nextRedoDescription()` | Returns the description of the next command that would be re-applied by `redo()`. | – | optional redo description | – |
| `List<String> undoHistoryDescriptions()` | Returns an unmodifiable snapshot of undo command descriptions in execution order from oldest to most recent. | – | unmodifiable list of undo descriptions | – |
| `int undoSize()` | Returns the number of commands currently on the undo stack. | – | undo stack size | – |
| `int redoSize()` | Returns the number of commands currently on the redo stack. | – | redo stack size | – |
| `void clear()` | Clears both the undo and redo stacks. | – | – | – |

## `ConnectSpikeGate`

```text
final class ConnectSpikeGate
```

Hält Analogwerte nach Verbindung, Aufwachen oder Fokusverlust für einige Frames zurück (`#2589`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SETTLE_FRAMES` | `int` | `3` | Zahl der verworfenen Frames. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ConnectSpikeGate()` | Erzeugt eine Sperre, die wie nach einem Verbinden startet. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void arm()` | Nach Verbinden, Aufwachen oder Fokusrückkehr aufrufen. | – | – | – |
| `Vector2f filter(float x, float y)` | Einmal pro Frame aufrufen. | `x`: Rohwert X<br>`y`: Rohwert Y | `(0,0)` während der Einschwingzeit, sonst die Rohwerte | – |

## `ContentionSampler`

```text
final class ContentionSampler
```

Momentaufnahme blockierter Threads für den Thread- und Lock-Contention-Monitor (`#1352`). Liest über `ThreadMXBean` alle Threads, die auf einen Monitor oder Synchronizer warten, und liefert je Wartestelle den wartenden Thread, den Lock, dessen Besitzer und den Stacktrace des Wartenden. Die Anzeige im Studio (rote Spanne) baut auf diesen Daten auf; die Auswertung selbst ist von der Darstellung getrennt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ContentionSampler()` | Erstellt einen Sampler über die JVM-eigene Thread-Verwaltung und aktiviert die Contention-Messung. | – | – |
| `ContentionSampler(ThreadMXBean bean)` | Erstellt einen Sampler über einem gegebenen `ThreadMXBean` und aktiviert dort die Contention-Messung, sofern die JVM sie unterstützt. | `bean`: Thread-Verwaltung der JVM | `NullPointerException`: wenn `bean` `null` ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<ContentionSampler.Span> sample(int maxDepth)` | Sammelt alle aktuell blockierten Threads mit Lock-Information. | `maxDepth`: maximale Stacktiefe je Thread, mindestens 1 | Wartestellen in der Reihenfolge der Thread-IDs | `IllegalArgumentException`: wenn `maxDepth` kleiner als 1 ist |

## `ContentionSampler.Span`

```text
static final record ContentionSampler.Span
```

Eine Wartestelle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `blockedThread` | `String` | Name des wartenden Threads |
| `lockName` | `String` | Bezeichnung des Locks, auf den gewartet wird |
| `ownerThread` | `String` | Name des Threads, der den Lock hält (leer, wenn unbekannt) |
| `blockedMillis` | `long` | bisherige Wartezeit in Millisekunden (nur mit aktiver Contention-Messung, sonst `-1`) |
| `stack` | `List<StackTraceElement>` | Stacktrace des wartenden Threads, oberste Frames zuerst |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Span(String blockedThread, String lockName, String ownerThread, long blockedMillis, List<StackTraceElement> stack)` | Kopie der Stacktrace-Liste, damit der Datensatz unveränderlich bleibt. | `blockedThread`<br>`lockName`<br>`ownerThread`<br>`blockedMillis`<br>`stack` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String blockedThread()` | – | – | – | – |
| `String lockName()` | – | – | – | – |
| `String ownerThread()` | – | – | – | – |
| `long blockedMillis()` | – | – | – | – |
| `List<StackTraceElement> stack()` | – | – | – | – |

## `ControllerConnectToast`

```text
final class ControllerConnectToast
```

Meldung beim Anstecken eines weiteren Controllers (`#2573`), sichtbar für 2,5 s.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ControllerConnectToast()` | Erzeugt den Zustand ohne Meldung. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void connected(int slot, String device, String profile)` | Zeigt die Meldung. | `slot`: Spielerplatz ab 1<br>`device`: Gerätename<br>`profile`: Name des Belegungsprofils | – | – |
| `void update(double dtSeconds)` | Rechnet die Zeit weiter. | `dtSeconds`: Tick-Dauer | – | – |
| `String text()` | Liefert die sichtbare Meldung. | – | Text oder leer | – |

## `ControllerHeadsetChangedEvent`

```text
final record ControllerHeadsetChangedEvent implements EngineEvent
```

Headset am Controller an- oder abgesteckt (`#2584`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `plugged` | `boolean` | angesteckt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ControllerHeadsetChangedEvent(boolean plugged)` | – | `plugged` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean plugged()` | – | – | – | – |

## `CopilotInputCombiner`

```text
final class CopilotInputCombiner
```

Copilot-Controller-Merger für assistiertes oder einhändiges Spielen (`#2448`). Verschmilzt zwei physische Eingabequellen (zwei Gamepads oder Tastatur + Gamepad) deterministisch zu einem einzigen logischen `Player1`-Eingabestrom: analoge Stick-Achsen werden additiv summiert und komponentenweise sowie radial auf `[-1, 1]` geclampt; Tasten werden per logischem ODER inklusive sauberer Flankenerkennung zusammengeführt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_PLAYER_ID` | `String` | `"Player1"` | Standard-Zielspieler-ID. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CopilotInputCombiner(String playerId, CopilotInputCombiner.InputSource primary, CopilotInputCombiner.InputSource secondary)` | Erzeugt einen Copilot-Combiner mit wählbarer Spieler-ID und zwei Eingabequellen. | `playerId`: logische Spieler-ID<br>`primary`: erste Eingabequelle<br>`secondary`: zweite Eingabequelle | – |
| `CopilotInputCombiner(String playerId, CopilotInputCombiner.InputSource primary, CopilotInputCombiner.InputSource secondary, int jumpButton, int dashButton, int interactButton)` | Erzeugt einen Copilot-Combiner mit konfigurierbaren Aktions-Button-Zuordnungen. | `playerId`: logische Spieler-ID<br>`primary`: erste Eingabequelle<br>`secondary`: zweite Eingabequelle<br>`jumpButton`: Gamepad-Button für Sprung<br>`dashButton`: Gamepad-Button für Dash<br>`interactButton`: Gamepad-Button für Interaktion | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CopilotInputCombiner twoGamepads(int slotA, int slotB)` | Erzeugt einen Combiner für zwei physische Gamepad-Slots als `{@value #DEFAULT_PLAYER_ID}`. | `slotA`: erster Gamepad-Slot<br>`slotB`: zweiter Gamepad-Slot | konfigurierter Combiner | – |
| `static CopilotInputCombiner keyboardAndGamepad(int gamepadSlot)` | Erzeugt einen Combiner aus Standard-Tastatur und einem Gamepad-Slot als `{@value #DEFAULT_PLAYER_ID}`. | `gamepadSlot`: Gamepad-Slot | konfigurierter Combiner | – |
| `CopilotInputCombiner.MergedState combine(InputManager input)` | Liest beide Quellen aus `input` und verschmilzt sie für diesen Frame zu einem `MergedState`. | `input`: aktueller `InputManager` | kombinierter Eingabezustand | – |
| `CopilotInputCombiner.MergedState applyToInputManager(InputManager input, InputManager target, int virtualGamepadSlot)` | Kombiniert beide Quellen und schreibt das Ergebnis in einen virtuellen Gamepad-Slot von `target`. | `input`: Quell-`InputManager`<br>`target`: Ziel-`InputManager`<br>`virtualGamepadSlot`: Ziel-Slot (`0..15`) | erzeugter `MergedState` | – |
| `void reset()` | Setzt den internen Flankenzustand zurück. | – | – | – |
| `String playerId()` | Logische Spieler-ID. | – | Spieler-ID | – |
| `CopilotInputCombiner.InputSource primary()` | Erste Eingabequelle. | – | Primärquelle | – |
| `CopilotInputCombiner.InputSource secondary()` | Zweite Eingabequelle. | – | Sekundärquelle | – |

## `CopilotInputCombiner.InputSource`

```text
static final record CopilotInputCombiner.InputSource
```

Konfiguration einer der beiden gekoppelten Eingabequellen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `CopilotInputCombiner.SourceKind` | Quellentyp |
| `gamepadSlot` | `int` | Gamepad-Index (`0..15`) bei `SourceKind#GAMEPAD` |
| `keyboardProfile` | `CopilotInputCombiner.KeyboardProfile` | Tastaturbelegung bei `SourceKind#KEYBOARD` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InputSource(CopilotInputCombiner.SourceKind kind, int gamepadSlot, CopilotInputCombiner.KeyboardProfile keyboardProfile)` | Validiert die Quellenkonfiguration. | `kind`<br>`gamepadSlot`<br>`keyboardProfile` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CopilotInputCombiner.InputSource gamepad(int gamepadSlot)` | Erzeugt eine Gamepad-Quelle für den angegebenen Slot. | `gamepadSlot`: Slot-Index (`0..15`) | Gamepad-Quelle | – |
| `static CopilotInputCombiner.InputSource keyboard()` | Erzeugt eine Tastatur-Quelle mit `KeyboardProfile#DEFAULT`. | – | Tastatur-Quelle | – |
| `static CopilotInputCombiner.InputSource keyboard(CopilotInputCombiner.KeyboardProfile profile)` | Erzeugt eine Tastatur-Quelle mit eigenem `KeyboardProfile`. | `profile`: Tastenbelegung | Tastatur-Quelle | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `CopilotInputCombiner.SourceKind kind()` | – | – | – | – |
| `int gamepadSlot()` | – | – | – | – |
| `CopilotInputCombiner.KeyboardProfile keyboardProfile()` | – | – | – | – |

## `CopilotInputCombiner.KeyboardProfile`

```text
static final record CopilotInputCombiner.KeyboardProfile
```

Tastenbelegung für eine Tastaturquelle im Copilot-Verbund.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `upKey` | `int` | Taste für Hoch / D-Pad-Up |
| `downKey` | `int` | Taste für Runter / D-Pad-Down |
| `leftKey` | `int` | Taste für Links / D-Pad-Left |
| `rightKey` | `int` | Taste für Rechts / D-Pad-Right |
| `jumpKey` | `int` | Taste für Sprung (`A`) |
| `dashKey` | `int` | Taste für Dash / Zurück (`B`) |
| `interactKey` | `int` | Taste für Interaktion (`X`) |
| `startKey` | `int` | Taste für Start/Menü |
| `includeArrows` | `boolean` | ob Pfeiltasten zusätzlich als Richtungseingabe zählen |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT` | `CopilotInputCombiner.KeyboardProfile` | – | Standard-WASD-Profil plus Leertaste (Sprung), Shift (Dash), E (Interaktion), Escape (Start). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `KeyboardProfile(int upKey, int downKey, int leftKey, int rightKey, int jumpKey, int dashKey, int interactKey, int startKey, boolean includeArrows)` | – | `upKey`<br>`downKey`<br>`leftKey`<br>`rightKey`<br>`jumpKey`<br>`dashKey`<br>`interactKey`<br>`startKey`<br>`includeArrows` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int upKey()` | – | – | – | – |
| `int downKey()` | – | – | – | – |
| `int leftKey()` | – | – | – | – |
| `int rightKey()` | – | – | – | – |
| `int jumpKey()` | – | – | – | – |
| `int dashKey()` | – | – | – | – |
| `int interactKey()` | – | – | – | – |
| `int startKey()` | – | – | – | – |
| `boolean includeArrows()` | – | – | – | – |

## `CopilotInputCombiner.MergedState`

```text
static final record CopilotInputCombiner.MergedState
```

Verschmolzener Eingabezustand für einen Frame.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `playerId` | `String` | logische Spieler-ID (Standard `{@value #DEFAULT_PLAYER_ID}`) |
| `axes` | `float[]` | kombinierte und geclampte Achsenwerte (`InputManager#GAMEPAD_AXIS_COUNT`) |
| `buttonsDown` | `boolean[]` | kombinierter Halte-Status (`InputManager#GAMEPAD_BUTTON_COUNT`) |
| `buttonsJustPressed` | `boolean[]` | kombinierte steigende Flanken |
| `buttonsJustReleased` | `boolean[]` | kombinierte fallende Flanken |
| `jumpButton` | `int` | zugeordneter Gamepad-Button für Sprung |
| `dashButton` | `int` | zugeordneter Gamepad-Button für Dash |
| `interactButton` | `int` | zugeordneter Gamepad-Button für Interaktion |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MergedState(String playerId, float[] axes, boolean[] buttonsDown, boolean[] buttonsJustPressed, boolean[] buttonsJustReleased, int jumpButton, int dashButton, int interactButton)` | Kopiert alle Arrays defensiv. | `playerId`<br>`axes`<br>`buttonsDown`<br>`buttonsJustPressed`<br>`buttonsJustReleased`<br>`jumpButton`<br>`dashButton`<br>`interactButton` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float leftStickX()` | Kombinierte horizontale Links-Stick-Achse in `[-1, 1]`. | – | X-Auslenkung | – |
| `float leftStickY()` | Kombinierte vertikale Links-Stick-Achse in `[-1, 1]`. | – | Y-Auslenkung | – |
| `float rightStickX()` | Kombinierte horizontale Rechts-Stick-Achse in `[-1, 1]`. | – | X-Auslenkung | – |
| `float rightStickY()` | Kombinierte vertikale Rechts-Stick-Achse in `[-1, 1]`. | – | Y-Auslenkung | – |
| `float axis(int glfwAxis)` | Liefert den kombinierten Wert einer GLFW-Gamepad-Achse. | `glfwAxis`: Achsencode | Wert in `[-1, 1]` | – |
| `boolean isButtonDown(int button)` | Ob eine kombinierte Gamepad-Taste gehalten wird. | `button`: GLFW-Gamepad-Button | `true`, wenn gedrückt | – |
| `boolean wasButtonJustPressed(int button)` | Ob eine kombinierte Gamepad-Taste in diesem Frame neu gedrückt wurde. | `button`: GLFW-Gamepad-Button | `true` bei steigender Flanke | – |
| `boolean wasButtonJustReleased(int button)` | Ob eine kombinierte Gamepad-Taste in diesem Frame losgelassen wurde. | `button`: GLFW-Gamepad-Button | `true` bei fallender Flanke | – |
| `boolean jumpDown()` | Ob die kombinierte Sprungtaste gehalten wird. | – | `true`, wenn Sprung gedrückt | – |
| `boolean jumpJustPressed()` | Ob die kombinierte Sprungtaste in diesem Frame neu gedrückt wurde. | – | `true` bei steigender Flanke | – |
| `boolean dashJustPressed()` | Ob die kombinierte Dash-Taste in diesem Frame neu gedrückt wurde. | – | `true` bei steigender Flanke | – |
| `boolean interactJustPressed()` | Ob die kombinierte Interaktionstaste in diesem Frame neu gedrückt wurde. | – | `true` bei steigender Flanke | – |
| `InputActionStack.ControlReader toControlReader()` | Stellt den verschmolzenen Zustand als `InputActionStack.ControlReader` bereit (`pad:*`, `axis:*`, `axis+:*`, `axis-:*`). | – | ControlReader über den kombinierten Zustand | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String playerId()` | – | – | – | – |
| `float[] axes()` | – | – | – | – |
| `boolean[] buttonsDown()` | – | – | – | – |
| `boolean[] buttonsJustPressed()` | – | – | – | – |
| `boolean[] buttonsJustReleased()` | – | – | – | – |
| `int jumpButton()` | – | – | – | – |
| `int dashButton()` | – | – | – | – |
| `int interactButton()` | – | – | – | – |

## `CopilotInputCombiner.SourceKind`

```text
static final enum CopilotInputCombiner.SourceKind
```

Art einer Eingabequelle.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GAMEPAD` | Physischer oder virtueller Gamepad-Slot im `InputManager`. |
| `KEYBOARD` | Tastaturprofil über `InputManager`-Tastenstatus. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CopilotInputCombiner.SourceKind[] values()` | – | – | – | – |
| `static CopilotInputCombiner.SourceKind valueOf(String name)` | – | `name` | – | – |

## `DancePadProfile`

```text
final class DancePadProfile
```

Tanzmatten-Slot mit vier oder acht Feldern (`#2564`): Gegenüberliegende Richtungen bleiben gleichzeitig aktiv, es läuft also kein `SimultaneousOppositeCardinalFilter`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DancePadProfile(int panelCount)` | Erzeugt die Instanz. | `panelCount`: 4 oder 8 | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void update(Set<DancePadProfile.Panel> pressed)` | Übernimmt die aktuell betretenen Felder. Diagonalfelder zählen nur auf der 8er-Matte. | `pressed`: betretene Felder | – | – |
| `boolean isActive(DancePadProfile.Panel panel)` | Liefert: ob es gerade betreten ist. | `panel`: Feld | ob es gerade betreten ist | – |

## `DancePadProfile.Panel`

```text
static final enum DancePadProfile.Panel
```

Trittfelder.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT` | Links. |
| `RIGHT` | Rechts. |
| `DOWN` | Unten. |
| `UP` | Oben. |
| `UP_LEFT` | Oben links. |
| `UP_RIGHT` | Oben rechts. |
| `DOWN_LEFT` | Unten links. |
| `DOWN_RIGHT` | Unten rechts. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DancePadProfile.Panel[] values()` | – | – | – | – |
| `static DancePadProfile.Panel valueOf(String name)` | – | `name` | – | – |

## `DesyncInspector`

```text
final class DesyncInspector
```

Desync-Diff-Analyse (`#5044`): vergleicht zwei Simulationszustände feldweise und benennt die erste abweichende Komponente samt dem System, das sie zuletzt geschrieben hat, und dessen Callstack. Vergleich (`firstDifference(Object, Object)`): deterministische Tiefensuche über Records (Komponentenreihenfolge), Arrays und Listen (Index), Maps (sortierte Schlüssel, sonst Einfügereihenfolge) und sonstige Objekte (Instanzfelder in Deklarationsreihenfolge, Oberklassen zuerst). Gleitkommazahlen werden bitgenau verglichen (`-0.0 ≠ 0.0`), da genau das Desyncs verursacht. Pfade haben die Form `entities[2].health` bzw. `score[alice]`. Schreib-Protokoll (`WriteLog`): Systeme melden Schreibzugriffe mit Systemname und Feldpfad; im Debug-Modus wird der Callstack erfasst. `inspect(Object, WriteLog, Object, WriteLog)` ordnet dem abweichenden Feld den letzten Schreiber über die längste Pfad-Präfix-Übereinstimmung zu (ein Schreibzugriff auf `entities[2]` deckt `entities[2].health` ab).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Optional<DesyncInspector.DesyncReport> inspect(Object local, DesyncInspector.WriteLog localLog, Object remote, DesyncInspector.WriteLog remoteLog)` | Sucht die erste Abweichung und ordnet ihr die Schreiber zu. | `local`: lokaler Zustand<br>`localLog`: lokales Schreibprotokoll (darf `null` sein)<br>`remote`: entfernter Zustand<br>`remoteLog`: entferntes Schreibprotokoll (darf `null` sein) | Report oder leer, wenn identisch | – |
| `static Optional<DesyncInspector.FieldDiff> firstDifference(Object local, Object remote)` | Vergleicht zwei Zustände feldweise. | `local`: lokaler Zustand<br>`remote`: entfernter Zustand | erste Abweichung oder leer | – |

## `DesyncInspector.DesyncReport`

```text
static final record DesyncInspector.DesyncReport
```

Ergebnis der Desync-Analyse.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `diff` | `DesyncInspector.FieldDiff` | erstes abweichendes Feld |
| `localWriter` | `DesyncInspector.WriteRecord` | letzter lokaler Schreiber (oder `null`) |
| `remoteWriter` | `DesyncInspector.WriteRecord` | letzter entfernter Schreiber (oder `null`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DesyncReport(DesyncInspector.FieldDiff diff, DesyncInspector.WriteRecord localWriter, DesyncInspector.WriteRecord remoteWriter)` | – | `diff`<br>`localWriter`<br>`remoteWriter` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String systemName()` | Verantwortlicher Systemname: lokaler Schreiber, sonst entfernter, sonst `"<unbekannt>"`. | – | Systemname | – |
| `String format()` | Formatiert den Report für Konsole/Overlay. | – | Text | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `DesyncInspector.FieldDiff diff()` | – | – | – | – |
| `DesyncInspector.WriteRecord localWriter()` | – | – | – | – |
| `DesyncInspector.WriteRecord remoteWriter()` | – | – | – | – |

## `DesyncInspector.FieldDiff`

```text
static final record DesyncInspector.FieldDiff
```

Erste Abweichung zwischen zwei Zuständen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `path` | `String` | Feldpfad (leer = Wurzel) |
| `localValue` | `Object` | lokaler Wert (bei Container-Abweichungen Größe/Klasse) |
| `remoteValue` | `Object` | entfernter Wert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FieldDiff(String path, Object localValue, Object remoteValue)` | – | `path`<br>`localValue`<br>`remoteValue` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String path()` | – | – | – | – |
| `Object localValue()` | – | – | – | – |
| `Object remoteValue()` | – | – | – | – |

## `DesyncInspector.WriteLog`

```text
static final class DesyncInspector.WriteLog
```

Protokoll der Schreibzugriffe einer Simulation (letzter Schreiber je Pfad). Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WriteLog(boolean captureStacks)` | Erzeugt ein Protokoll. | `captureStacks`: Callstacks erfassen (Debug; kostet Zeit) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void record(String systemName, String path, long tick)` | Meldet einen Schreibzugriff. | `systemName`: Name des Systems<br>`path`: Feldpfad im Format von `firstDifference(Object, Object)`<br>`tick`: Simulations-Tick | – | – |
| `Optional<DesyncInspector.WriteRecord> lastWriterOf(String fieldPath)` | Liefert den letzten Schreiber eines Feldes (längste Präfix-Übereinstimmung auf Segmentgrenzen). | `fieldPath`: Feldpfad | Schreibzugriff, falls bekannt | – |
| `void clear()` | Leert das Protokoll (z. B. je bestätigtem Tick). | – | – | – |
| `int size()` | Anzahl protokollierter Pfade. | – | Anzahl | – |

## `DesyncInspector.WriteRecord`

```text
static final record DesyncInspector.WriteRecord
```

Ein protokollierter Schreibzugriff.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `systemName` | `String` | Name des schreibenden Systems |
| `path` | `String` | geschriebener Feldpfad |
| `tick` | `long` | Simulations-Tick |
| `callstack` | `List<StackTraceElement>` | Callstack des Schreibzugriffs (leer ohne Stack-Capture) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WriteRecord(String systemName, String path, long tick, List<StackTraceElement> callstack)` | Kanonischer Konstruktor. | `systemName`: System<br>`path`: Pfad<br>`tick`: Tick<br>`callstack`: Callstack | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String systemName()` | – | – | – | – |
| `String path()` | – | – | – | – |
| `long tick()` | – | – | – | – |
| `List<StackTraceElement> callstack()` | – | – | – | – |

## `Deterministic`

```text
@interface Deterministic
```

Markiert eine Klasse, deren Logik bitgenau reproduzierbar sein muss (Lockstep, Replays, Rollback) (`#2247`). `DeterministicMathGuard` prüft den Bytecode solcher Klassen und meldet Iterationen über `java.util.HashMap`/`java.util.HashSet` (Regel `KDET001`) als Build-Fehler.

## `DeterministicCollections`

```text
final class DeterministicCollections
```

Fabriken für Collections mit garantierter Iterationsreihenfolge (`#2247`). Erzwingt `LinkedHashMap`/`LinkedHashSet` (Einfügereihenfolge) statt `HashMap`/`HashSet`, deren Iterationsreihenfolge von Hashcodes, Kapazität und JVM-Version abhängt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static <K, V> Map<K, V> newMap()` | Neue Map in Einfügereihenfolge. | – | leere `LinkedHashMap` | – |
| `static <K, V> Map<K, V> linkedCopy(Map<? extends K, ? extends V> source)` | Kopie einer Map in deren aktueller Iterationsreihenfolge. | `source`: Quelle | neue `LinkedHashMap` | – |
| `static <E> Set<E> newSet()` | Neues Set in Einfügereihenfolge. | – | leeres `LinkedHashSet` | – |
| `static <E> Set<E> linkedCopy(Collection<? extends E> source)` | Kopie einer Collection als Set in deren Iterationsreihenfolge. | `source`: Quelle | neues `LinkedHashSet` | – |
| `static <K extends Comparable<? super K>> List<K> sortedKeys(Map<K, ?> map)` | Liefert die Schlüssel einer beliebigen Map in natürlicher Sortierung — sichere Iteration auch über `HashMap`-Instanzen fremder APIs. | `map`: Quelle | sortierte Schlüsselliste | – |

## `DeterministicGameLoop`

```text
final class DeterministicGameLoop
```

Headless deterministischer Game-Loop aus `FrameClock` und `InputReplayStream` (`#2227`). Render-Frames liefern nur Echtzeit; die Logik läuft ausschließlich in festen Ticks. Im Aufnahmemodus werden Live-Inputs, Choices und alle PRNG-Abrufe tick-genau aufgezeichnet; im Wiedergabemodus stammen sie aus dem Stream, PRNG-Werte werden gegen die Aufzeichnung geprüft (Desync → `IllegalStateException`). Nach jedem Tick wird der Zustand per `Xxh3` gehasht, sodass Läufe unter beliebiger Framerate bitgenau verglichen werden können.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DeterministicGameLoop recording(DeterministicGameLoop.Simulation simulation, FrameClock clock, long seed, DeterministicGameLoop.LiveInput liveInput, long tickLimit)` | Erzeugt einen aufzeichnenden Loop. | `simulation`: Spiellogik<br>`clock`: Logik-Uhr<br>`seed`: PRNG-Seed<br>`liveInput`: Live-Input-Quelle<br>`tickLimit`: maximale Anzahl Ticks | Loop im Aufnahmemodus | – |
| `static DeterministicGameLoop replaying(DeterministicGameLoop.Simulation simulation, FrameClock clock, InputReplayStream stream)` | Erzeugt einen wiedergebenden Loop. | `simulation`: Spiellogik (frischer Ausgangszustand)<br>`clock`: Logik-Uhr<br>`stream`: Aufzeichnung | Loop im Wiedergabemodus | – |
| `int runFrame(long frameNanos)` | Verarbeitet einen Render-Frame: führt alle fälligen Logik-Ticks aus. | `frameNanos`: Frame-Dauer in Nanosekunden | Anzahl ausgeführter Ticks | – |
| `boolean finished()` | Prüft, ob das Tick-Limit (bzw. Stream-Ende) erreicht ist. | – | `true`, wenn alle Ticks ausgeführt sind | – |
| `long tick()` | Anzahl ausgeführter Ticks. | – | Tick-Zähler | – |
| `long[] stateHashes()` | XXH3-64-Zustandshashes nach jedem ausgeführten Tick. | – | Kopie der Hash-Folge | – |
| `InputReplayStream stream()` | Aufgezeichneter bzw. abgespielter Stream. | – | Stream | – |
| `FrameClock clock()` | Feste Logik-Uhr dieses Loops. | – | Uhr | – |

## `DeterministicGameLoop.LiveInput`

```text
static interface DeterministicGameLoop.LiveInput
```

Quelle für Live-Inputs im Aufnahmemodus.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void sample(long tick, InputReplayStream stream)` | Fragt die Inputs eines Ticks ab und zeichnet sie über `stream.recordInput/recordChoice` auf. | `tick`: aktueller Tick<br>`stream`: Aufzeichnungs-Stream | – | – |

## `DeterministicGameLoop.Simulation`

```text
static interface DeterministicGameLoop.Simulation
```

Deterministische Spiellogik.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void step(DeterministicGameLoop.TickContext context)` | Führt einen festen Logik-Tick aus. | `context`: Tick-Kontext mit Inputs, Choice und PRNG | – | – |
| `byte[] snapshot()` | Liefert eine kanonische Byte-Darstellung des Zustands für das Hashing. | – | Zustands-Bytes | – |

## `DeterministicGameLoop.TickContext`

```text
final class DeterministicGameLoop.TickContext
```

Kontext eines einzelnen Logik-Ticks (nur innerhalb von `Simulation#step` gültig).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long tick()` | Aktueller Tick. | – | Tick-Index | – |
| `double tickSeconds()` | Feste Schrittweite in Sekunden. | – | Tick-Dauer | – |
| `List<InputReplayStream.Event> inputs()` | Inputs dieses Ticks in Aufzeichnungsreihenfolge. | – | unveränderliche Input-Liste | – |
| `int choice()` | In diesem Tick gewählter Choice-Index. | – | Index oder `-1` | – |
| `long nextLong()` | Aufgezeichneter/geprüfter 64-Bit-PRNG-Wert (SplitMix64). | – | Zufallswert | – |
| `int nextInt(int bound)` | Aufgezeichnete/geprüfte Zufallszahl in `[0, bound)`. | `bound`: obere Schranke (exklusiv, &gt; 0) | Zufallszahl | – |

## `DeterministicMath`

```text
final class DeterministicMath
```

Plattformunabhängige Mathematik für deterministische Simulationen (`#2247`). Alle transzendenten Funktionen delegieren an `StrictMath` (fdlibm-Ergebnisse, bitgleich auf jeder JVM und CPU), niemals an `Math`, dessen Intrinsics je nach Plattform im letzten ULP abweichen dürfen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double sin(double radians)` | Sinus (Bogenmaß). | `radians`: Winkel | `StrictMath.sin(radians)` | – |
| `static double cos(double radians)` | Kosinus (Bogenmaß). | `radians`: Winkel | `StrictMath.cos(radians)` | – |
| `static double atan2(double y, double x)` | Arkustangens mit Quadrantenkorrektur. | `y`: Ordinate<br>`x`: Abszisse | Winkel in `[-π, π]` | – |
| `static double sqrt(double value)` | Quadratwurzel. | `value`: Wert | `StrictMath.sqrt(value)` | – |
| `static double pow(double base, double exponent)` | Potenz. | `base`: Basis<br>`exponent`: Exponent | `StrictMath.pow(base, exponent)` | – |
| `static double exp(double value)` | Exponentialfunktion. | `value`: Exponent | `StrictMath.exp(value)` | – |
| `static double log(double value)` | Natürlicher Logarithmus. | `value`: Argument | `StrictMath.log(value)` | – |
| `static double hypot(double x, double y)` | Euklidische Länge ohne Zwischenüberlauf. | `x`: erste Komponente<br>`y`: zweite Komponente | `StrictMath.hypot(x, y)` | – |
| `static double toRadians(double degrees)` | Grad → Bogenmaß. | `degrees`: Winkel in Grad | Winkel im Bogenmaß | – |
| `static double toDegrees(double radians)` | Bogenmaß → Grad. | `radians`: Winkel im Bogenmaß | Winkel in Grad | – |
| `static double wrapDegrees(double degrees)` | Normalisiert einen Winkel auf `(-180°, 180°]`. | `degrees`: Winkel in Grad | normalisierter Winkel | – |

## `DeterministicMathGuard`

```text
final class DeterministicMathGuard
```

Statischer Bytecode-Check gegen nichtdeterministische JVM-Nebeneffekte (`#2247`). Regel `KDET001`: In Klassen mit `Deterministic` darf nicht über eine `java.util.HashMap` oder `java.util.HashSet` iteriert werden (`iterator`, `forEach`, `stream`, `keySet`/`values`/`entrySet`, `toArray` …), weil deren Reihenfolge von Hashcodes, Kapazität und JVM-Version abhängt. Der Check liest Klassendateien mit einem eigenen Parser (JVMS §4, ohne ASM) und verfolgt pro Methode einen vereinfachten Operandenstack: Ein Wert gilt als „Hash-Collection“, wenn er aus `new HashMap/HashSet`, einem Aufruf/Feld mit Typ `HashMap`/`HashSet`, einer damit belegten lokalen Variable oder einem damit belegten Feld der Klasse stammt. Unbekannte Instruktionen verwerfen den Stack-Zustand (konservativ: lieber eine Iteration übersehen als Fehlalarme). Reflexion und Werte über Methodengrenzen hinweg (Parameter) werden nicht verfolgt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `KDET001` | `String` | `"KDET001"` | Regelkennung für unsortierte Hash-Iterationen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<DeterministicMathGuard.Violation> scan(byte[] classBytes)` | Analysiert eine Klassendatei. Klassen ohne `Deterministic` liefern immer eine leere Liste. | `classBytes`: Inhalt der `.class`-Datei | gefundene `KDET001`-Verstöße | `IOException`: bei beschädigter Klassendatei |
| `static List<DeterministicMathGuard.Violation> scanDirectory(Path classesRoot)` | Analysiert rekursiv alle Klassendateien unterhalb eines Verzeichnisses (sortiert, reproduzierbar). | `classesRoot`: Wurzel, z. B. `build/classes/java/main` | alle Verstöße | `IOException`: bei Lesefehlern oder beschädigten Klassendateien |
| `static void requireClean(Path classesRoot)` | Build-Gate: wirft bei mindestens einem Verstoß. | `classesRoot`: Wurzel der kompilierten Klassen | – | `IOException`: bei Lesefehlern<br>`IllegalStateException`: mit allen `KDET001`-Meldungen, falls Verstöße existieren |

## `DeterministicMathGuard.Violation`

```text
static final record DeterministicMathGuard.Violation
```

Ein gefundener Verstoß.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `rule` | `String` | Regelkennung (z. B. `KDET001`) |
| `className` | `String` | interner Klassenname |
| `method` | `String` | Methodenname |
| `bytecodeOffset` | `int` | Offset der Instruktion im Code-Attribut |
| `call` | `String` | aufgerufene Methode (`Owner.name`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Violation(String rule, String className, String method, int bytecodeOffset, String call)` | – | `rule`<br>`className`<br>`method`<br>`bytecodeOffset`<br>`call` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String describe()` | Lesbare Build-Meldung. | – | z. B. `KDET001 de/x/Foo.run@12: unsortierte Hash-Iteration über java/util/Map.entrySet` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String rule()` | – | – | – | – |
| `String className()` | – | – | – | – |
| `String method()` | – | – | – | – |
| `int bytecodeOffset()` | – | – | – | – |
| `String call()` | – | – | – | – |

## `DeterministicReplayHarness`

```text
final class DeterministicReplayHarness
```

Deterministisches PRNG-Seed-Replay-Harness für Kampf- und Partikelsysteme (`#3242`). Zeichnet Spieler-Inputs, Choices und alle PRNG-Abrufe über `DeterministicGameLoop` im kompakten `KIR1`-Format (`InputReplayStream`) auf und verifiziert beim erneuten Abspielen bit-identische `Xxh3`- und `RollingStateHasher`-Zustands-Checksummen unabhängig von Render-Framerate und JIT-/Interpreter-Modus.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ACTION_ATTACK` | `int` | `1` | Eingabeaktion: normaler Angriff. |
| `ACTION_SKILL` | `int` | `2` | Eingabeaktion: Spezial-Skill mit Partikel-Burst. |
| `ACTION_DEFEND` | `int` | `3` | Eingabeaktion: Verteidigungshaltung. |
| `ACTION_ITEM` | `int` | `4` | Eingabeaktion: Heiltrank. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DeterministicGameLoop.LiveInput defaultCombatScript()` | Erstellt ein deterministisches Standard-Kampfskript für `recordRun(long, int, DeterministicGameLoop.LiveInput)`. | – | reproduzierbare Input-Quelle | – |
| `static DeterministicReplayHarness.ReplayArtifact recordRun(long seed, int ticks, DeterministicGameLoop.LiveInput script)` | Zeichnet einen vollständigen Kampf- und Partikel-Lauf bei 60 Hz auf und serialisiert ihn in `KIR1`. | `seed`: PRNG-Seed<br>`ticks`: Anzahl Ticks (`> 0`)<br>`script`: Eingabequelle | vollständiges Replay-Artefakt | – |
| `static DeterministicReplayHarness.ReplayArtifact replayRun(byte[] streamBytes, long[] frameNanosSchedule)` | Spielt einen serialisierten `KIR1`-Stream mit beliebigem Render-Frame-Zeitplan erneut ab. | `streamBytes`: serialisierter `InputReplayStream`<br>`frameNanosSchedule`: zyklische Liste von Render-Frame-Dauern in Nanosekunden | Replay-Artefakt mit Endzustand-Checksumme | – |
| `static boolean verifyBitIdentical(DeterministicReplayHarness.ReplayArtifact expected, DeterministicReplayHarness.ReplayArtifact actual)` | Prüft, ob zwei Replay-Läufe bit-identische Tick-Hashes, Endzustand-Checksummen und rollierende Hashes liefern. | `expected`: erwartetes Artefakt<br>`actual`: verglichenes Artefakt | `true` bei vollständiger Bit-Identität | – |
| `static void main(String[] args)` | CLI-Einstiegspunkt zur Cross-JVM-/Cross-Architektur-Verifikation: gibt `os.arch`, `finalChecksum` und `rollingChecksum` als Hex-Werte aus. | `args`: optional `<seed> <ticks>` | – | – |

## `DeterministicReplayHarness.CombatParticleSimulation`

```text
static final class DeterministicReplayHarness.CombatParticleSimulation implements DeterministicGameLoop.Simulation
```

Deterministische Kampf- und Partikelsimulation ohne Heap-Collection-Iteration oder plattformabhängige `Math.sin`/`Math.cos`-Intrinsics (nutzt `KagayakiMath2D`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CombatParticleSimulation()` | Erzeugt die Simulation mit frischem Ausgangszustand. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void step(DeterministicGameLoop.TickContext context)` | – | `context` | – | – |
| `byte[] snapshot()` | – | – | – | – |
| `long rollingChecksum()` | Rollierender Hash des zuletzt ausgeführten Ticks. | – | 64-Bit-Hash | – |
| `int particleCount()` | Aktuelle Anzahl lebender Partikel. | – | Partikelzahl | – |

## `DeterministicReplayHarness.ReplayArtifact`

```text
static final record DeterministicReplayHarness.ReplayArtifact
```

Ergebnis eines aufgenommenen oder wiedergegebenen Replay-Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `seed` | `long` | verwendeter PRNG-Seed |
| `streamBytes` | `byte[]` | serialisierter `KIR1`-Replay-Stream |
| `tickHashes` | `long[]` | `Xxh3`-64-Zustandshashes nach jedem Tick |
| `finalChecksum` | `long` | abschließender `Xxh3`-64-Hash des Endzustands |
| `rollingChecksum` | `long` | abschließender `RollingStateHasher`-Hash über alle Ticks |
| `osArch` | `String` | Systemarchitektur des ausführenden Rechners (`os.arch`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReplayArtifact(long seed, byte[] streamBytes, long[] tickHashes, long finalChecksum, long rollingChecksum, String osArch)` | Defensiv kopierter Konstruktor. | `seed`: PRNG-Seed<br>`streamBytes`: Stream-Bytes<br>`tickHashes`: Tick-Hashes<br>`finalChecksum`: Endzustand-Checksumme<br>`rollingChecksum`: rollierende Checksumme<br>`osArch`: Architekturkennung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long seed()` | – | – | – | – |
| `byte[] streamBytes()` | – | – | – | – |
| `long[] tickHashes()` | – | – | – | – |
| `long finalChecksum()` | – | – | – | – |
| `long rollingChecksum()` | – | – | – | – |
| `String osArch()` | – | – | – | – |

## `DeviceTextScale`

```text
final record DeviceTextScale
```

Gerätebedingter Schriftfaktor als Engine-Dienst (`#5553`); wirkt zusätzlich zur Spielereinstellung. Vor `EngineApplication#run()` per `EngineAPI#registerService(Class, Object)` registrieren.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `factor` | `float` | Faktor größer 0 (1,0 = unverändert) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DeviceTextScale(float factor)` | Prüft den Faktor. | `factor` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float factor()` | – | – | – | – |

## `DeviceTierClassifier`

```text
final class DeviceTierClassifier
```

Geräteklassen-Einstufung (`#5540`): ordnet ein Gerät anhand der GPU-Kennung, des physischen Arbeitsspeichers und eines Kurzbenchmarks in `Tier#LOW`, `Tier#MID` oder `Tier#HIGH` ein. Die Einstufung ist die Minimalklasse aller drei Merkmale: eine schwache Komponente senkt das Gerät, eine starke hebt es nicht über die schwächste hinaus. `classify(Profile, double)` ist eine reine Funktion und liefert für gleiche Eingaben immer dasselbe Ergebnis; der Kurzbenchmark `cpuBenchmark()` nimmt das Bestwert-Ergebnis aus drei Läufen, damit einzelne Störungen die Klasse nicht verschieben.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DeviceTierClassifier.Tier classify(DeviceTierClassifier.Profile profile, double cpuScore)` | Stuft ein Gerät anhand seiner Merkmale und des Benchmark-Ergebnisses ein. | `profile`: gemessene Gerätemerkmale<br>`cpuScore`: Benchmark-Durchsatz aus `cpuBenchmark()` (Iterationen pro Sekunde) | Leistungsklasse, die kleinste der Einzelklassen | – |
| `static DeviceTierClassifier.Tier classifyDevice(String gpuRenderer)` | Misst das Gerät vollständig (Kennung übergeben, Speicher und CPU selbst gemessen) und liefert die Klasse. | `gpuRenderer`: `GL_RENDERER` der aktiven GPU oder `null` | Leistungsklasse | – |
| `static double cpuBenchmark()` | Liefert den Durchsatz des Kurzbenchmarks (fester Ganzzahl-Workload, bester Lauf aus drei). | – | Iterationen pro Sekunde | – |

## `DeviceTierClassifier.Profile`

```text
static final record DeviceTierClassifier.Profile
```

Gemessene Gerätemerkmale.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `gpuRenderer` | `String` | `GL_RENDERER`-Kennung, leer wenn unbekannt |
| `physicalMemory` | `long` | physischer Arbeitsspeicher in Byte, `0` wenn unbekannt |
| `cpuCores` | `int` | Anzahl logischer CPU-Kerne |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Profile(String gpuRenderer, long physicalMemory, int cpuCores)` | Normalisiert eine fehlende GPU-Kennung zu einer leeren Zeichenkette. | `gpuRenderer`<br>`physicalMemory`<br>`cpuCores` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String gpuRenderer()` | – | – | – | – |
| `long physicalMemory()` | – | – | – | – |
| `int cpuCores()` | – | – | – | – |

## `DeviceTierClassifier.Tier`

```text
static final enum DeviceTierClassifier.Tier
```

Leistungsklassen eines Geräts, von schwach nach stark.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LOW` | Schwaches Gerät: integrierte Grafik, wenig Speicher oder langsame CPU. |
| `MID` | Mittleres Gerät. |
| `HIGH` | Starkes Gerät: dedizierte oder moderne Unified-Memory-Grafik, viel Speicher, schnelle CPU. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DeviceTierClassifier.Tier[] values()` | – | – | – | – |
| `static DeviceTierClassifier.Tier valueOf(String name)` | – | `name` | – | – |

## `DirectionalDoubleTapDetector`

```text
final class DirectionalDoubleTapDetector
```

Erkennt das doppelte Antippen einer Richtung (Numpad-Notation 1–9, 5 = neutral) mit Neutral-Rückkehr (`#2460`). Ein gehaltener Ausschlag löst nie aus. Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_WINDOW_MS` | `long` | `200` | Standard-Zeitfenster zwischen beiden Antippern in Millisekunden. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DirectionalDoubleTapDetector()` | Erstellt einen Detektor mit 200 ms Zeitfenster. | – | – |
| `DirectionalDoubleTapDetector(long windowMs)` | Erstellt einen Detektor. | `windowMs`: Zeitfenster, wird auf `[120, 300]` begrenzt | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `OptionalInt update(int direction, long timeMs)` | Verarbeitet die aktuelle Richtung. | `direction`: Numpad-Richtung 1–9<br>`timeMs`: monotone Zeit in Millisekunden | die Dash-Richtung genau im Tick des zweiten Antippens, sonst leer | – |

## `DirectoryVfsSource`

```text
final class DirectoryVfsSource implements VfsSource
```

`VfsSource` auf einem Verzeichnis des Host-Dateisystems (`#5424`). Alle Pfade werden relativ zur Wurzel aufgelöst; ein Ausbruch aus der Wurzel ist ausgeschlossen. Schreiben erfolgt atomar über Temporärdatei und `ATOMIC_MOVE`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DirectoryVfsSource(Path root, boolean writable)` | Erzeugt eine Verzeichnisquelle. | `root`: Wurzelverzeichnis (muss nicht existieren, wird bei Bedarf beim Schreiben angelegt)<br>`writable`: ob Schreiben erlaubt ist | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Path root()` | Wurzelverzeichnis. | – | absolute, normalisierte Wurzel | – |
| `String describe()` | – | – | – | – |
| `boolean exists(String path)` | – | `path` | – | – |
| `byte[] read(String path)` | – | `path` | – | `IOException` |
| `List<String> list(String directory)` | – | `directory` | – | `IOException` |
| `boolean writable()` | – | – | – | – |
| `void write(String path, byte[] data)` | – | `path`<br>`data` | – | `IOException` |
| `boolean delete(String path)` | – | `path` | – | `IOException` |

## `DirtyTransformTree`

```text
final class DirtyTransformTree
```

ECS-kompatible Transform-Hierarchie mit Dirty-Flag-Propagierung (`#1704`). Jeder Knoten trägt eine lokale Matrix (spaltenweise 4×4), eine Weltmatrix und eine Normalmatrix. Eine Änderung über `setLocal(int, float[])` markiert nur den Knoten und trägt ihn in eine Dirty-Liste ein; es gibt keinen Vollscan über alle Knoten. `update()` berechnet nur die obersten geänderten Knoten (`Dirty-Wurzeln`) neu: Jeder Teilbaum wird genau einmal durchlaufen, auch wenn darin weitere Knoten geändert wurden. Die Normalmatrix ist die Kofaktormatrix der oberen 3×3-Weltmatrix. Sie entspricht `det(M)·(M⁻¹)ᵀ` und liefert nach Normalisierung dieselbe Richtung wie die Inverse-Transponierte, ist aber auch für singuläre Matrizen definiert. Nicht thread-sicher; gedacht für den Simulations-Thread.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MATRIX_FLOATS` | `int` | `16` | Floats je 4×4-Matrix. |
| `NORMAL_FLOATS` | `int` | `9` | Floats je Normalmatrix (3×3). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DirtyTransformTree(int capacity)` | Erzeugt eine leere Hierarchie. | `capacity`: maximale Knotenanzahl | `IllegalArgumentException`: wenn `capacity < 1` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int addRoot(long entity)` | Legt einen Wurzelknoten mit Einheitsmatrix an. | `entity`: zugehörige Entity | Knoten-ID | `IllegalStateException`: wenn die Kapazität erschöpft ist |
| `int addChild(long entity, int parent)` | Legt einen Kindknoten mit Einheitsmatrix an. | `entity`: zugehörige Entity<br>`parent`: Knoten-ID des Elternknotens | Knoten-ID | `IllegalArgumentException`: wenn `parent` nicht existiert<br>`IllegalStateException`: wenn die Kapazität erschöpft ist |
| `int nodeCount()` | Liefert die Anzahl Knoten. | – | Knotenanzahl | – |
| `long entity(int node)` | Liefert die Entity eines Knotens. | `node`: Knoten-ID | Entity-Handle | – |
| `int parent(int node)` | Liefert den Elternknoten. | `node`: Knoten-ID | Eltern-ID oder `-1` für Wurzeln | – |
| `void setLocal(int node, float[] matrix)` | Setzt die lokale Matrix und markiert den Knoten als geändert. | `node`: Knoten-ID<br>`matrix`: 16 Floats (spaltenweise 4×4) | – | `NullPointerException`: wenn `matrix` `null` ist<br>`IllegalArgumentException`: wenn `matrix` nicht 16 Floats enthält |
| `void local(int node, float[] out)` | Liefert die aktuell gespeicherte lokale Matrix. | `node`: Knoten-ID<br>`out`: Ziel (16 Floats) | – | – |
| `int dirtyCount()` | Liefert die Anzahl der Knoten, die seit dem letzten Aufruf von `update()` in der Dirty-Liste stehen. | – | Anzahl geänderter Knoten | – |
| `int update()` | Berechnet alle geänderten Teilbäume neu. Ohne Änderungen geschieht nichts. | – | Anzahl der neu berechneten Teilbäume (oberste geänderte Knoten) | – |
| `int lastRootCount()` | Liefert die Anzahl der Teilbäume des letzten `update()`-Aufrufs. | – | Teilbaumanzahl | – |
| `int lastNodeCount()` | Liefert die Anzahl der im letzten `update()` neu berechneten Knoten. | – | Knotenanzahl | – |
| `void worldMatrix(int node, float[] out)` | Kopiert die Weltmatrix eines Knotens. | `node`: Knoten-ID<br>`out`: Ziel (16 Floats) | – | – |
| `void normalMatrix(int node, float[] out)` | Kopiert die Normalmatrix eines Knotens (Kofaktormatrix der oberen 3×3-Weltmatrix, spaltenweise). | `node`: Knoten-ID<br>`out`: Ziel (9 Floats) | – | – |
| `static void multiply(float[] a, int ao, float[] b, int bo, float[] out, int oo)` | Multipliziert zwei spaltenweise 4×4-Matrizen: `out = a * b`. Die Bereiche von `out` und `a`/`b` dürfen sich nicht überlappen. | `a`: linke Matrix<br>`ao`: Offset in `a`<br>`b`: rechte Matrix<br>`bo`: Offset in `b`<br>`out`: Ziel<br>`oo`: Offset in `out` | – | – |

## `DpadDiagonalFilter`

```text
final class DpadDiagonalFilter
```

Macht aus einem schwammigen D-Pad- oder Stick-Vektor eine Numpad-Richtung; Diagonalen zählen nur in einem Sektor um 45°, der mit der Strenge schmaler wird (`#2503`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DpadDiagonalFilter(float diagonalStrictness)` | Erstellt einen Filter. | `diagonalStrictness`: `0` = acht gleich breite Sektoren, `1` = nur exakte Diagonalen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int toNumpad(float x, float y)` | Bestimmt die Richtung. | `x`: rechts positiv<br>`y`: oben positiv | Numpad-Richtung 1–9, 5 für neutral | – |

## `DriftDetector`

```text
final class DriftDetector
```

Erkennt einen driftenden Stick aus Ruhewerten und schlägt eine Totzone vor (`#2552`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DriftDetector()` | Erzeugt einen Detektor ohne Proben. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `OptionalDouble sample(float x, float y)` | Nimmt eine Probe je Frame auf. | `x`: Stick X<br>`y`: Stick Y | vorgeschlagene Totzone, sobald der Stick zwei Sekunden lang leicht ausgelenkt ruht | – |

## `DualSenseLightController`

```text
final class DualSenseLightController
```

Zustand von Lightbar, Spieler-LEDs und Mute-LED (`#2456`). Die Ausgabe an das Gerät übernimmt `platform.DualSenseReportCodec`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DualSenseLightController()` | Erstellt den Zustand: alles aus, volle Helligkeit. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setBrightness(float value)` | Setzt die Helligkeit aus den Einstellungen. | `value`: Wert in `[0, 1]` | – | – |
| `void setSpeakerColor(String hex)` | Übernimmt die Akzentfarbe des Sprechers. | `hex`: Farbe als `#RRGGBB` | – | – |
| `void setHealth(float fraction)` | Lässt die Lightbar bei wenig Lebenspunkten pulsieren. | `fraction`: Lebenspunkte in `[0, 1]`; unter 0,25 wird gepulst | – | – |
| `void setPlayerSlot(int slot)` | Zeigt den Spieler-Slot an. | `slot`: 1 bis 4 | – | – |
| `void setMuteLed(boolean on)` | Schaltet die Mute-LED. | `on`: an | – | – |
| `int[] lightbarRgb(double seconds)` | Liefert die gedimmte Farbe. | `seconds`: Zeit für den Puls | Rot, Grün, Blau je 0 bis 255 | – |
| `int playerLeds()` | Liefert das Muster der fünf Spieler-LEDs. | – | Bitmaske | – |
| `boolean muteLed()` | Gibt an, ob die Mute-LED leuchtet. | – | `true`, wenn an | – |

## `DualSenseTouchpadMapper`

```text
final class DualSenseTouchpadMapper
```

Dekodiert die zwei Kontaktpunkte des DualSense-Touchpads (1920 × 942) und erkennt Wische (`#2455`). Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DualSenseTouchpadMapper()` | Erstellt den Treiber ohne Wisch-Belegung. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DualSenseTouchpadMapper.Contact decode(byte[] report, int offset)` | Dekodiert einen 4-Byte-Kontaktblock des Input-Reports. | `report`: Report<br>`offset`: Beginn des Blocks | Kontakt | – |
| `static boolean isLeftZone(DualSenseTouchpadMapper.Contact contact)` | Gibt an, auf welcher Hälfte geklickt wurde. | `contact`: Kontakt beim Klick | `true` für die linke Hälfte | – |
| `void bind(DualSenseTouchpadMapper.Swipe swipe, String action)` | Belegt einen Wisch. | `swipe`: Richtung<br>`action`: Aktionsname, z. B. `"HistoryLogScreen"` | – | – |
| `Optional<String> update(DualSenseTouchpadMapper.Contact contact, long timeMs)` | Verfolgt den ersten Finger. | `contact`: Kontakt<br>`timeMs`: monotone Zeit | die belegte Aktion beim Abheben nach einem Wisch | – |

## `DualSenseTouchpadMapper.Contact`

```text
static final record DualSenseTouchpadMapper.Contact
```

Ein Kontaktpunkt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `active` | `boolean` | Finger liegt auf |
| `id` | `int` | Kontaktnummer |
| `x` | `int` | 0 bis 1919 |
| `y` | `int` | 0 bis 941 |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Contact(boolean active, int id, int x, int y)` | – | `active`<br>`id`<br>`x`<br>`y` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean active()` | – | – | – | – |
| `int id()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |

## `DualSenseTouchpadMapper.Swipe`

```text
static final enum DualSenseTouchpadMapper.Swipe
```

Wischrichtung.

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
| `static DualSenseTouchpadMapper.Swipe[] values()` | – | – | – | – |
| `static DualSenseTouchpadMapper.Swipe valueOf(String name)` | – | `name` | – | – |

## `DwellClickController`

```text
final class DwellClickController
```

Dwell-Click- und Fixations-Aktivierungs-Engine für Blick- bzw. Verweilsteuerung (`#2447`). Verbleibt der Zeiger/Blickpunkt mindestens `dwellSeconds` (`0.3..2.5 s`) innerhalb eines Stabilitätsradius (`12..40 px`), wird abhängig vom Modus ein `PointerClick` (Linksklick, Rechtsklick oder Drag-Start/-Ende) ausgelöst und unmittelbar durch eine Cooldown-Sperre (sowie optionales Verlassen des Fixationsradius) gegen Mehrfachauslösung geschützt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_DWELL_SECONDS` | `double` | `0.3` | Minimal zulässige Verweildauer in Sekunden. |
| `MAX_DWELL_SECONDS` | `double` | `2.5` | Maximal zulässige Verweildauer in Sekunden. |
| `DEFAULT_DWELL_SECONDS` | `double` | `0.8` | Standard-Verweildauer in Sekunden (800 ms). |
| `MIN_STABILITY_RADIUS_PX` | `float` | `12.0` | Minimal zulässiger Stabilitätsradius in logischen Pixeln. |
| `MAX_STABILITY_RADIUS_PX` | `float` | `40.0` | Maximal zulässiger Stabilitätsradius in logischen Pixeln. |
| `DEFAULT_STABILITY_RADIUS_PX` | `float` | `20.0` | Standard-Stabilitätsradius in logischen Pixeln. |
| `DEFAULT_COOLDOWN_SECONDS` | `double` | `0.5` | Standard-Cooldown nach einem ausgelösten Klick in Sekunden. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DwellClickController()` | Erzeugt einen Controller mit Standardwerten (0,8 s Verweilzeit, 20 px Radius, 0,5 s Cooldown). | – | – |
| `DwellClickController(double dwellSeconds, float stabilityRadiusPx, double cooldownSeconds)` | Erzeugt einen konfigurierbaren Dwell-Click-Controller. | `dwellSeconds`: Verweildauer in `[0.3..2.5]` s<br>`stabilityRadiusPx`: Stabilitätsradius in `[12..40]` px<br>`cooldownSeconds`: Cooldown-Sperrzeit nach Auslösung in s (`>= 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<DwellClickController.PointerClick> update(float gazeX, float gazeY, double dtSeconds)` | Verarbeitet eine neue Blick-/Pointer-Position über `dtSeconds` und liefert ggf. einen ausgelösten `PointerClick`. | `gazeX`: aktuelle logische X-Koordinate<br>`gazeY`: aktuelle logische Y-Koordinate<br>`dtSeconds`: verstrichene Zeit in Sekunden (`>= 0`) | ausgelöster Klick oder leer | – |
| `Optional<DwellClickController.PointerClick> update(float gazeX, float gazeY, double dtSeconds, long timestampNanos)` | Verarbeitet eine neue Blick-/Pointer-Position mit explizitem Zeitstempel. | `gazeX`: aktuelle logische X-Koordinate<br>`gazeY`: aktuelle logische Y-Koordinate<br>`dtSeconds`: verstrichene Zeit in Sekunden (`>= 0`)<br>`timestampNanos`: Zeitstempel in Nanosekunden | ausgelöster Klick oder leer | – |
| `static void applyToInputManager(InputManager input, DwellClickController.PointerClick click)` | Überträgt einen ausgelösten `PointerClick` direkt auf einen `InputManager`. | `input`: Ziel-`InputManager`<br>`click`: ausgelöstes Ereignis | – | – |
| `void setRestZone(Rect2f zone)` | Legt eine Ruhezone fest, in der der Blick nie klickt (`#2591`). | `zone`: Fläche oder `null` | – | – |
| `void setTargetTest(BiPredicate<Float, Float> hit)` | Beschränkt das Verweilen auf bedienbare Flächen (`#2474`): Über leerem Hintergrund steht der Ring still. | `hit`: ob an einer Position etwas anklickbar ist, oder `null` für überall | – | – |
| `void setSceneAdvanceDwell(boolean enabled)` | Erlaubt das Weiterschalten der Szene durch Verweilen auf dem Hintergrund. | `enabled`: eingeschaltet | – | – |
| `void gazeLost()` | Meldet Verlust des Blicksignals (bricht laufende Fixation ab, erhält aber aktiven Cooldown). | – | – | – |
| `void reset()` | Setzt Fixation, Cooldown und Drag-Status vollständig zurück. | – | – | – |
| `double dwellProgress()` | Normierter Verweilfortschritt in `[0, 1]`. | – | Fortschritt | – |
| `boolean isCooldownActive()` | Ob eine Cooldown- oder Exit-Sperre aktuell einen erneuten Klick blockiert. | – | `true`, wenn Sperre aktiv | – |
| `double cooldownRemainingSeconds()` | Verbleibende Cooldown-Zeit in Sekunden. | – | Restzeit in s | – |
| `boolean isDragging()` | Ob sich der Controller im aktiven Drag-Zustand befindet. | – | `true` nach `DRAG_START` bis `DRAG_END` | – |
| `long emittedCount()` | Gesamtzahl bisher ausgelöster Klicks. | – | Zähler | – |
| `double getDwellSeconds()` | Konfigurierte Verweildauer in Sekunden. | – | Verweildauer | – |
| `void setDwellSeconds(double dwellSeconds)` | Setzt die Verweildauer in Sekunden (`0.3..2.5`). | `dwellSeconds`: Verweildauer | – | – |
| `float getStabilityRadiusPx()` | Konfigurierter Stabilitätsradius in logischen Pixeln. | – | Radius | – |
| `void setStabilityRadiusPx(float stabilityRadiusPx)` | Setzt den Stabilitätsradius in logischen Pixeln (`12..40`). | `stabilityRadiusPx`: Radius in px | – | – |
| `double getCooldownSeconds()` | Konfigurierte Cooldown-Dauer in Sekunden. | – | Cooldown in s | – |
| `void setCooldownSeconds(double cooldownSeconds)` | Setzt die Cooldown-Dauer in Sekunden (`>= 0`). | `cooldownSeconds`: Cooldown in s | – | – |
| `DwellClickController.DwellMode getMode()` | Aktiver Klickmodus. | – | Modus | – |
| `void setMode(DwellClickController.DwellMode mode)` | Setzt den Klickmodus (`DwellMode#LEFT_CLICK`, `DwellMode#RIGHT_CLICK`, `DwellMode#DRAG`). | `mode`: neuer Modus | – | – |
| `boolean isRequireExitToRearm()` | Ob nach einem Klick der Stabilitätsradius verlassen werden muss, bevor erneut ausgelöst wird. | – | `true`, wenn Exit-Rearm aktiv | – |
| `void setRequireExitToRearm(boolean requireExitToRearm)` | Konfiguriert, ob der Punkt zum erneuten Scharfschalten verlassen werden muss. | `requireExitToRearm`: `true` für Exit-Sperre | – | – |
| `void setClickListener(Consumer<DwellClickController.PointerClick> clickListener)` | Registriert einen Listener für ausgelöste Klicks. | `clickListener`: Listener oder `null` | – | – |
| `void setClock(LongSupplier nanoClock)` | Setzt die Zeitquelle für Zeitstempel. | `nanoClock`: Zeitquelle in ns | – | – |
| `float getLastGazeX()` | Letzte gemeldete X-Position. | – | X-Koordinate | – |
| `float getLastGazeY()` | Letzte gemeldete Y-Position. | – | Y-Koordinate | – |

## `DwellClickController.ClickKind`

```text
static final enum DwellClickController.ClickKind
```

Konkrete Klickart eines ausgelösten `PointerClick`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT_CLICK` | Primärer Mausklick. |
| `RIGHT_CLICK` | Sekundärer Mausklick. |
| `DRAG_START` | Beginn eines Drag-Vorgangs (Maustaste gedrückt halten). |
| `DRAG_END` | Abschluss eines Drag-Vorgangs (Maustaste loslassen). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DwellClickController.ClickKind[] values()` | – | – | – | – |
| `static DwellClickController.ClickKind valueOf(String name)` | – | `name` | – | – |

## `DwellClickController.DwellMode`

```text
static final enum DwellClickController.DwellMode
```

Aktionsmodus bei Ablauf der Verweildauer.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT_CLICK` | Normaler primärer Linksklick. |
| `RIGHT_CLICK` | Sekundärer Rechtsklick (Kontextmenü). |
| `DRAG` | Umschalten zwischen Drag-Start und Drag-Ende. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DwellClickController.DwellMode[] values()` | – | – | – | – |
| `static DwellClickController.DwellMode valueOf(String name)` | – | `name` | – | – |
