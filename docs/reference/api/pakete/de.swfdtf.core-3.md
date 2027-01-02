# `de.swfdtf.core`: HapticAudioBridge bis JavaBlockDryRunner.Result

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `HapticAudioBridge`

```text
final class HapticAudioBridge
```

Latenzarme DSP-Brücke von einem Sub-Bass-/Transienten-Audiobus (60–220 Hz) zu DualSense Voice-Coil-Haptik-Frames bei 3 kHz (`#2444`). Die Pipeline verarbeitet Mono- oder Stereo-Audioblöcke ohne Allokationen auf dem Filterpfad: Biquad-Hochpass (60 Hz) → Biquad-Tiefpass (220 Hz, zugleich Anti-Aliasing für 3 kHz) → fraktionelles 3-kHz-Downsampling → schneller Peak-Limiter (`<= 0.95`) → Paketizer (Standard: 12 Stereo-Frames = 4,0 ms je Paket).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_INPUT_SAMPLE_RATE` | `int` | `48000` | Standard-Eingangsabtastrate in Hz. |
| `HAPTIC_SAMPLE_RATE` | `int` | `3000` | Zielabtastrate der DualSense-Voice-Coil-Aktuatoren in Hz. |
| `DEFAULT_HIGHPASS_HZ` | `float` | `60.0` | Untere Grenzfrequenz des Bandpasses in Hz. |
| `DEFAULT_LOWPASS_HZ` | `float` | `220.0` | Obere Grenzfrequenz des Bandpasses in Hz. |
| `DEFAULT_PEAK_LIMIT` | `float` | `0.95` | Hartes Limiter-Dach für Haptik-PCM-Samples. |
| `DEFAULT_PACKET_FRAMES` | `int` | `12` | Standard-Paketgröße in 3-kHz-Frames (12 Frames = 4,0 ms). |
| `DEFAULT_SOURCE_BUS` | `String` | `"sfx"` | Standardname des überwachten Audiobusses. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HapticAudioBridge()` | Erzeugt eine Brücke mit Standardwerten (48 kHz Eingang, 3 kHz Haptik, 12-Frame-Pakete, Peak-Limit `0.95`, Bus `"sfx"`). | – | – |
| `HapticAudioBridge(int inputSampleRate, int packetFrames, float peakLimit, String sourceBusName)` | Erzeugt eine konfigurierbare Haptik-DSP-Brücke. | `inputSampleRate`: Eingangsabtastrate in Hz (`>= 3000`)<br>`packetFrames`: Frames je Haptik-Paket bei 3 kHz (`>= 1`)<br>`peakLimit`: Limiter-Obergrenze in `(0, 0.95]`<br>`sourceBusName`: Name des verarbeiteten Audiobusses | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<HapticAudioBridge.HapticPcmFrame> feedBus(String busName, float[] monoSamples, int offset, int length, long sourceTimestampNanos)` | Speist einen benannten Audiobus ein; fremde Busnamen werden ignoriert. | `busName`: Busname (z. B. `"sfx"`)<br>`monoSamples`: Mono-Sample-Puffer<br>`offset`: Startindex im Puffer<br>`length`: Anzahl zu verarbeitender Samples<br>`sourceTimestampNanos`: Zeitstempel des Quellblocks in ns | neu erzeugte Haptik-Pakete aus diesem Block | – |
| `List<HapticAudioBridge.HapticPcmFrame> feedMono(float[] samples, int offset, int length, long sourceTimestampNanos)` | Speist einen Mono-Audioblock (wird symmetrisch auf Links/Rechts gelegt) in die Haptik-Pipeline ein. | `samples`: Mono-Sample-Puffer<br>`offset`: Startindex<br>`length`: Anzahl Samples<br>`sourceTimestampNanos`: Zeitstempel des Quellblocks in ns | neu erzeugte Haptik-Pakete | – |
| `List<HapticAudioBridge.HapticPcmFrame> feedStereoInterleaved(float[] interleaved, int offset, int frames, long sourceTimestampNanos)` | Speist einen interleavten Stereo-Audioblock (`L0, R0, L1, R1, ...`) ein. | `interleaved`: interleavter Stereo-Puffer<br>`offset`: Startindex im Float-Array<br>`frames`: Anzahl Stereo-Frames<br>`sourceTimestampNanos`: Zeitstempel des Quellblocks in ns | neu erzeugte Haptik-Pakete | – |
| `Optional<HapticAudioBridge.HapticPcmFrame> pollFrame()` | Entnimmt das älteste gepufferte Haptik-Paket. | – | nächstes Paket oder leer | – |
| `List<HapticAudioBridge.HapticPcmFrame> drainFrames()` | Entnimmt alle aktuell gepufferten Haptik-Pakete in FIFO-Reihenfolge. | – | Liste der Pakete | – |
| `void reset()` | Setzt Filterzustände, Resampler, Limiter und Paketpuffer zurück. | – | – | – |
| `void setFrameSink(Consumer<HapticAudioBridge.HapticPcmFrame> frameSink)` | Registriert einen direkten Callback für neu fertige Haptik-Pakete. | `frameSink`: Empfänger oder `null` | – | – |
| `void setClock(LongSupplier nanoClock)` | Setzt die Zeitquelle (standardmäßig `System#nanoTime()`). | `nanoClock`: Nanosekunden-Uhr | – | – |
| `void setBusGain(float busGain)` | Setzt die Bus-Verstärkung. | `busGain`: linearer Gain (`>= 0`) | – | – |
| `void setTransientGain(float transientGain)` | Setzt die Transienten-Verstärkung. | `transientGain`: linearer Gain (`>= 0`) | – | – |
| `int inputSampleRate()` | Eingangsabtastrate in Hz. | – | Abtastrate | – |
| `int hapticSampleRate()` | Ausgangsabtastrate für Haptik in Hz. | – | `{@value #HAPTIC_SAMPLE_RATE}` | – |
| `int packetFrames()` | Paketgröße in 3-kHz-Frames. | – | Frames pro Paket | – |
| `float peakLimit()` | Eingestelltes Peak-Limit. | – | Limiter-Schwellwert | – |
| `String sourceBusName()` | Name des abgehörten Audiobusses. | – | Busname | – |
| `long emittedFrameCount()` | Anzahl bisher erzeugter Haptik-Pakete. | – | Paketzähler | – |

## `HapticAudioBridge.HapticPcmFrame`

```text
static final record HapticAudioBridge.HapticPcmFrame
```

Paketierter Stereo-Haptik-Frame bei 3 kHz für DualSense Voice-Coil-Aktuatoren.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sequenceNumber` | `long` | fortlaufende Paketnummer ab 0 |
| `sampleRateHz` | `int` | Abtastrate in Hz (`HAPTIC_SAMPLE_RATE`) |
| `frameCount` | `int` | Anzahl Stereo-Frames in diesem Paket |
| `leftPcm` | `float[]` | normalisierte linke Haptik-Samples in `[-0.95, 0.95]` |
| `rightPcm` | `float[]` | normalisierte rechte Haptik-Samples in `[-0.95, 0.95]` |
| `interleavedPcm16` | `short[]` | interleavtes 16-Bit-PCM (`L0, R0, L1, R1, ...`) |
| `peakAmplitude` | `float` | maximaler Betrag aller float-Samples dieses Pakets |
| `sourceTimestampNanos` | `long` | Zeitstempel des eingespeisten Quellblocks in ns |
| `emittedTimestampNanos` | `long` | Zeitstempel bei Ausgabe dieses Pakets in ns |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HapticPcmFrame(long sequenceNumber, int sampleRateHz, int frameCount, float[] leftPcm, float[] rightPcm, short[] interleavedPcm16, float peakAmplitude, long sourceTimestampNanos, long emittedTimestampNanos)` | Validiert und kopiert alle Array-Puffer defensiv. | `sequenceNumber`<br>`sampleRateHz`<br>`frameCount`<br>`leftPcm`<br>`rightPcm`<br>`interleavedPcm16`<br>`peakAmplitude`<br>`sourceTimestampNanos`<br>`emittedTimestampNanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long latencyNanos()` | Verstrichene Latenz zwischen Quellblock und Paketausgabe in Nanosekunden. | – | Latenz in ns (`>= 0`) | – |
| `double latencyMillis()` | Verstrichene Latenz zwischen Quellblock und Paketausgabe in Millisekunden. | – | Latenz in ms | – |
| `boolean isValid()` | Prüft Format-, Längen- und Limiter-Invarianten dieses Pakets. | – | `true`, wenn das Paket gültig ist und `peakAmplitude <= 0.95` einhält | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long sequenceNumber()` | – | – | – | – |
| `int sampleRateHz()` | – | – | – | – |
| `int frameCount()` | – | – | – | – |
| `float[] leftPcm()` | – | – | – | – |
| `float[] rightPcm()` | – | – | – | – |
| `short[] interleavedPcm16()` | – | – | – | – |
| `float peakAmplitude()` | – | – | – | – |
| `long sourceTimestampNanos()` | – | – | – | – |
| `long emittedTimestampNanos()` | – | – | – | – |

## `HapticClip`

```text
final class HapticClip
```

Haptik-Sequenz aus einer `.vhap`-Datei im JSON-Format (`#2473`): Stützpunkte für beide Motoren, zwischen denen linear interpoliert wird.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static HapticClip parse(String json)` | Liest eine Sequenz. | `json`: Inhalt der Datei, etwa `{"keys":[{"ms":0,"low":1,"high":0}]}` | Sequenz | `IllegalArgumentException`: bei leeren, ungeordneten oder ungültigen Stützpunkten |
| `int durationMillis()` | Liefert die Dauer. | – | Zeit des letzten Stützpunkts in Millisekunden | – |
| `float[] sample(double ms)` | Liefert die Motorstärken zu einem Zeitpunkt. | `ms`: Zeit seit Beginn | `[low, high]`, nach dem Ende und davor `0` | – |

## `HapticClip.Key`

```text
static final record HapticClip.Key
```

Stützpunkt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `ms` | `int` | Zeit seit Beginn |
| `low` | `float` | großer Motor in `[0, 1]` |
| `high` | `float` | kleiner Motor in `[0, 1]` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Key(int ms, float low, float high)` | – | `ms`<br>`low`<br>`high` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int ms()` | – | – | – | – |
| `float low()` | – | – | – | – |
| `float high()` | – | – | – | – |

## `HeadsetWatcher`

```text
final class HeadsetWatcher
```

Meldet Wechsel des Headset-Bits an den `EngineEventBus` (`#2584`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HeadsetWatcher(EngineEventBus bus)` | Erzeugt die Instanz. | `bus`: Ereignisbus | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void update(boolean headsetBit)` | Wertet das Bit eines Reports aus. | `headsetBit`: aktueller Zustand | – | – |

## `HoldToTrigger`

```text
final class HoldToTrigger
```

Kritische Kurzbefehle lösen erst nach durchgehendem Halten aus (`#2535`). Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_HOLD_MS` | `long` | `400` | Standard-Haltedauer. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HoldToTrigger()` | Erstellt die Sperre mit 400 ms. | – | – |
| `HoldToTrigger(long holdMs)` | Erstellt die Sperre. | `holdMs`: Haltedauer | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean update(boolean held, long timeMs)` | Verarbeitet den Zustand. | `held`: Taste oder Akkord vollständig gehalten<br>`timeMs`: monotone Zeit | `true` einmal je Halten, sobald die Dauer erreicht ist | – |

## `HostCallbackFrameDriver`

```text
final class HostCallbackFrameDriver implements FrameDriver
```

Host-getriebener `FrameDriver` (`#5427`): Der Host (Browser, iOS, Android) ruft pro VSync eine der `on…`-Methoden auf; `start(FrameCallback)` kehrt sofort zurück. Zeitbasen werden auf Nanosekunden vereinheitlicht: `requestAnimationFrame` liefert Millisekunden (`DOMHighResTimeStamp`), `CADisplayLink` Sekunden (`CFTimeInterval`), `Choreographer` Nanosekunden. Der Rückgabewert der `on…`-Methoden entspricht dem erneuten Anfordern des nächsten Frames.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HostCallbackFrameDriver()` | Erzeugt einen ruhenden Treiber. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void start(FrameDriver.FrameCallback callback)` | – | `callback` | – | – |
| `void stop()` | – | – | – | – |
| `boolean isRunning()` | – | – | – | – |
| `long frameCount()` | – | – | – | – |
| `boolean onChoreographerFrame(long frameTimeNanos)` | Host-Frame mit Zeitstempel in Nanosekunden (Android `Choreographer.FrameCallback#doFrame`). | `frameTimeNanos`: Frame-Zeit in Nanosekunden | `true`, wenn der Host den nächsten Frame anfordern soll | – |
| `boolean onAnimationFrame(double timestampMillis)` | Browser-Frame (`requestAnimationFrame`-Rückruf). | `timestampMillis`: `DOMHighResTimeStamp` in Millisekunden | `true`, wenn `requestAnimationFrame` erneut aufgerufen werden soll | – |
| `boolean onDisplayLink(double timestampSeconds)` | iOS-Frame (`CADisplayLink.timestamp`). | `timestampSeconds`: Zeitstempel in Sekunden | `true`, wenn der Display-Link aktiv bleiben soll | – |

## `HotasThrottleMapper`

```text
final record HotasThrottleMapper
```

Schubregler mit Nullpunkt-Raste, Schubumkehr und Nachbrenner sowie Dreh-Seitenruder (`#2483`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `reverseDetent` | `float` | Rohwert der Raste in `(-1, 1)` |
| `detentZone` | `float` | Totzone beiderseits der Raste |
| `afterburner` | `float` | Vorwärtsschub, ab dem der Nachbrenner zündet, in `(0, 1]` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HotasThrottleMapper(float reverseDetent, float detentZone, float afterburner)` | Prüft die Wertebereiche. | `reverseDetent`<br>`detentZone`<br>`afterburner` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `HotasThrottleMapper.Thrust thrust(float raw)` | Wertet den Schubregler aus. | `raw`: Rohwert in `[-1, 1]` | Schub | – |
| `static float rudder(float raw, float deadzone)` | Bereinigt die Drehachse des Sticks (Seitenruder). | `raw`: Rohwert in `[-1, 1]`<br>`deadzone`: Totzone in `[0, 1)` | Seitenruder in `[-1, 1]` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float reverseDetent()` | – | – | – | – |
| `float detentZone()` | – | – | – | – |
| `float afterburner()` | – | – | – | – |

## `HotasThrottleMapper.Thrust`

```text
static final record HotasThrottleMapper.Thrust
```

Ausgewerteter Schub.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `forward` | `float` | Vorwärtsschub in `[0, 1]` |
| `reverse` | `float` | Rückwärtsschub in `[0, 1]` |
| `afterburner` | `boolean` | `true` über der Nachbrenner-Schwelle |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Thrust(float forward, float reverse, boolean afterburner)` | – | `forward`<br>`reverse`<br>`afterburner` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float forward()` | – | – | – | – |
| `float reverse()` | – | – | – | – |
| `boolean afterburner()` | – | – | – | – |

## `HotSwapPatchEngine`

```text
final class HotSwapPatchEngine<P>
```

Hot-Swap-Patch-Engine für `.vjava`-Statements und `@->{...}<<`-Blöcke im Live-Lauf (`#1239`). Die Engine verwaltet benannte Quell-Einheiten (z. B. Label-Statements und Java-Block-Code) als XXH3-64-Inhaltshashes. Ein beliebiger Thread (Datei-Watcher, Studio) reicht mit `submit(Map, Object)` einen neuen Stand ein; die Engine berechnet die Differenz (geändert/neu/entfernt) und hält den Patch bereit. Der Haupt-Loop ruft `applyAtStepBoundary()` unmittelbar vor dem nächsten Skript-Step auf: erst dort wird der Patch über den `PatchApplier` (z. B. `ScriptRuntime#hotSwapProject`) eingespielt. Damit bleibt der Instruktionszeiger stabil und alle Laufzeitvariablen bleiben unangetastet; ein fehlschlagender Patch (Compile-Fehler) lässt den laufenden Stand unverändert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HotSwapPatchEngine(Map<String, String> initialUnits, HotSwapPatchEngine.PatchApplier<P> applier)` | Erzeugt eine Engine für den aktuell laufenden Stand. | `initialUnits`: Einheit → Quelltext des laufenden Stands<br>`applier`: spielt Patches an der Step-Grenze ein | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean submit(Map<String, String> units, P payload)` | Reicht einen neuen Quellstand ein (thread-sicher). Ein späterer Stand ersetzt einen noch nicht eingespielten früheren. | `units`: Einheit → Quelltext des neuen Stands<br>`payload`: Nutzlast für den `PatchApplier` | `true`, wenn sich mindestens eine Einheit unterscheidet und ein Patch bereitsteht | – |
| `boolean hasPending()` | Prüft, ob ein Patch auf die nächste Step-Grenze wartet. | – | `true` bei wartendem Patch | – |
| `Optional<HotSwapPatchEngine.PatchReport> applyAtStepBoundary()` | Spielt einen wartenden Patch ein; aufzurufen unmittelbar vor dem nächsten Skript-Step. | – | Bericht, oder leer, wenn kein Patch wartet | – |
| `long generation()` | Liefert die Anzahl erfolgreich eingespielter Patches. | – | Patch-Generation | – |

## `HotSwapPatchEngine.PatchApplier`

```text
static interface HotSwapPatchEngine.PatchApplier<P>
```

Spielt einen Patch atomar in die laufende Instanz ein.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void apply(P payload, Set<String> changedUnits)` | Kompiliert und tauscht die geänderten Einheiten ein. | `payload`: Patch-Nutzlast<br>`changedUnits`: geänderte, neue und entfernte Einheiten | – | `Exception`: wenn der Patch nicht eingespielt werden kann (Stand bleibt unverändert) |

## `HotSwapPatchEngine.PatchReport`

```text
static final record HotSwapPatchEngine.PatchReport
```

Ergebnis eines Patch-Versuchs an einer Step-Grenze.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `generation` | `long` | Patch-Generation nach dem Versuch |
| `changedUnits` | `Set<String>` | Einheiten mit geändertem Inhalt |
| `addedUnits` | `Set<String>` | neu hinzugekommene Einheiten |
| `removedUnits` | `Set<String>` | entfernte Einheiten |
| `applied` | `boolean` | `true`, wenn der Patch eingespielt wurde |
| `error` | `String` | Fehlermeldung bei Misserfolg, sonst leer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PatchReport(long generation, Set<String> changedUnits, Set<String> addedUnits, Set<String> removedUnits, boolean applied, String error)` | Erzwingt unveränderliche Mengen und eine nicht-leere Fehlerzeichenkette. | `generation`<br>`changedUnits`<br>`addedUnits`<br>`removedUnits`<br>`applied`<br>`error` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long generation()` | – | – | – | – |
| `Set<String> changedUnits()` | – | – | – | – |
| `Set<String> addedUnits()` | – | – | – | – |
| `Set<String> removedUnits()` | – | – | – | – |
| `boolean applied()` | – | – | – | – |
| `String error()` | – | – | – | – |

## `HttpVfsSource`

```text
final class HttpVfsSource implements VfsSource
```

Schreibgeschützte `VfsSource` über HTTP-Fetch (Web-Ziel: `fetch()` relativ zur Spiel-URL) (`#5424`). Der eigentliche Transport ist über `Fetcher` austauschbar (Browser-`fetch`, Mock in Tests, `urlConnectionFetcher(Duration)` auf dem Desktop). Erfolgreich geladene Dateien werden im Speicher zwischengespeichert. HTTP-Quellen sind nicht auflistbar; `list(String)` liefert nur bereits geladene Dateien.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HttpVfsSource(URI baseUri, HttpVfsSource.Fetcher fetcher)` | Erzeugt eine HTTP-Quelle. | `baseUri`: Basis-URI (wird um `/` ergänzt, falls nötig)<br>`fetcher`: Transport | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static HttpVfsSource.Fetcher urlConnectionFetcher(Duration timeout)` | Transport über `HttpURLConnection` (`java.base`, keine Zusatzmodule). | `timeout`: Verbindungs- und Lese-Timeout | Fetcher | – |
| `URI baseUri()` | Basis-URI. | – | Basis-URI mit abschließendem `/` | – |
| `String describe()` | – | – | – | – |
| `boolean exists(String path)` | – | `path` | – | `IOException` |
| `byte[] read(String path)` | – | `path` | – | `IOException` |
| `List<String> list(String directory)` | – | `directory` | – | – |

## `HttpVfsSource.Fetcher`

```text
static interface HttpVfsSource.Fetcher
```

Transport-Abstraktion für einen einzelnen GET-Abruf.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<byte[]> fetch(URI uri)` | Lädt eine Ressource. | `uri`: absolute URI | Inhalt oder leer bei HTTP 404 | `IOException`: bei anderen Fehlern |

## `HybridAimRouter`

```text
final class HybridAimRouter
```

Bewegen mit dem Finger, Zielen mit dem Stift (`#2590`): Beide Zeiger laufen unabhängig.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HybridAimRouter()` | Erzeugt den Zustand ohne Kontakte. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void down(int id, HybridAimRouter.Tool tool, float x, float y)` | Zeiger aufgesetzt. | `id`: Zeiger<br>`tool`: Art<br>`x`: X<br>`y`: Y | – | – |
| `void move(int id, float x, float y)` | Zeiger bewegt. | `id`: Zeiger<br>`x`: X<br>`y`: Y | – | – |
| `void up(int id)` | Zeiger abgehoben. | `id`: Zeiger | – | – |
| `Vector2f movement()` | Liefert die Bewegung. | – | Vektor im Einheitskreis | – |
| `Vector2f consumeAimDelta()` | Liefert und leert die seit dem letzten Aufruf gesammelte Zielbewegung. | – | Pixel | – |

## `HybridAimRouter.Tool`

```text
static final enum HybridAimRouter.Tool
```

Art des Zeigers.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TOUCH` | Finger. |
| `STYLUS` | Stift. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static HybridAimRouter.Tool[] values()` | – | – | – | – |
| `static HybridAimRouter.Tool valueOf(String name)` | – | `name` | – | – |

## `IdleFrameThrottler`

```text
final class IdleFrameThrottler
```

Leerlauf-Bildratendrosselung (`#5479`): erkennt statische Dialogszenen ohne Animation und lässt nur bei Zustandsänderung neu rendern. Pro Frame fragt die Render-Schleife `shouldRender(long, boolean)` mit einem Hash des sichtbaren Szenenzustands (Text, Sprites, Cursor-Phase …) und einem Flag, ob irgendeine Animation, Transition, ein Video oder Partikel läuft. Antwort `false` heißt: das zuletzt gerenderte Bild ist weiterhin gültig, die Schleife überspringt das GPU-Rendering (und kann schlafen). Gerendert wird beim ersten Frame, bei Animation, bei geändertem Hash, nach `invalidate()` (z. B. Resize, Fokusgewinn, verlorener Kontext) und optional nach höchstens `maxSkippedFrames` aufeinanderfolgenden Auslassungen (Keep-Alive). Die Klasse ist nicht thread-sicher; sie gehört dem Render-Thread.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IdleFrameThrottler()` | Erzeugt eine Drossel ohne Keep-Alive. | – | – |
| `IdleFrameThrottler(int maxSkippedFrames)` | Erzeugt eine Drossel mit Keep-Alive. | `maxSkippedFrames`: höchstens so viele aufeinanderfolgende Frames werden übersprungen, danach wird zwingend gerendert; `0` = unbegrenzt | `IllegalArgumentException`: bei negativem Wert |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean shouldRender(long stateHash, boolean animating)` | Entscheidet für den aktuellen Frame, ob gerendert werden muss. | `stateHash`: Hash des sichtbaren Szenenzustands<br>`animating`: `true`, wenn Animation, Transition, Video, Partikel o. Ä. aktiv sind | `true`, wenn neu gerendert werden muss; `false`, wenn das letzte Bild weiterverwendet wird | – |
| `void invalidate()` | Erzwingt das Rendern des nächsten Frames (Resize, Fokusgewinn, Kontextverlust). | – | – | – |
| `long renderedFrames()` | Anzahl gerenderter Frames. | – | Zähler | – |
| `long skippedFrames()` | Anzahl übersprungener Frames. | – | Zähler | – |
| `double skippedRatio()` | Anteil übersprungener Frames an allen Entscheidungen. | – | Wert in `[0, 1]`; `0`, wenn noch nichts entschieden wurde | – |

## `ImuFusionEstimator`

```text
final class ImuFusionEstimator
```

6-DoF-IMU-Sensorfusion (`#2426`): Madgwick-Gradientenabstiegsfilter (IMU-Variante, Madgwick 2010) auf JOML-`Quaternionf` mit zwei Erweiterungen. • Driftkompensation: erkennt Stillstand (Beschleunigungsbetrag ≈ 1 g, kleine Drehrate über `Config#stationarySamples()` Samples) und schätzt den Gyro-Bias aller drei Achsen per exponentiellem Mittel (zunächst schnell mit `Config#biasTauFast()`, nach einer Sekunde Stillstand langsam mit `Config#biasTauSlow()`). Damit bleibt auch die per Beschleunigung nicht beobachtbare Gierachse stabil. • Adaptive Korrekturverstärkung: liegt die gemessene Schwerkraftrichtung im Stillstand mehr als `Config#fastThresholdDeg()` von der Schätzung entfernt (z. B. nach Neuinitialisierung oder Stoß), wird `beta` stetig um `Config#fastGain()` · (Fehler − Schwelle) in rad erhöht; bei Bewegung und kleinem Fehler gilt `Config#beta()`. Konventionen: Gyroskop in rad/s, Beschleunigung in g, beides im Sensorrahmen; die Orientierung `q` bildet Sensor- auf Weltkoordinaten ab (Welt-Z = oben). `playerOrientation(Quaternionf)` liefert die Orientierung relativ zur per `recenter()` festgelegten Blickrichtung (Gier-Referenz).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ImuFusionEstimator()` | Erzeugt einen Schätzer mit `Config#defaults()`. | – | – |
| `ImuFusionEstimator(ImuFusionEstimator.Config config)` | Erzeugt einen Schätzer. | `config`: Parameter | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void reset()` | Setzt den Schätzer zurück; die erste Messung initialisiert die Neigung aus der Beschleunigung. | – | – | – |
| `void reset(Quaternionfc orientation)` | Setzt die Orientierung explizit (z. B. aus einem gespeicherten Zustand); Bias bleibt erhalten. | `orientation`: Sensor→Welt-Orientierung | – | – |
| `void update(float gx, float gy, float gz, float ax, float ay, float az, float dt)` | Verarbeitet ein Sample. | `gx`: Drehrate X (rad/s)<br>`gy`: Drehrate Y (rad/s)<br>`gz`: Drehrate Z (rad/s)<br>`ax`: Beschleunigung X (g)<br>`ay`: Beschleunigung Y (g)<br>`az`: Beschleunigung Z (g)<br>`dt`: Zeitschritt (s, `> 0`) | – | – |
| `void recenter()` | Legt die aktuelle Gier-Richtung als Player-Vorwärtsrichtung fest. | – | – | – |
| `float yawRadians()` | Gierwinkel der Welt-Orientierung (um Welt-Z). | – | Gier in rad | – |
| `Quaternionf worldOrientation(Quaternionf dest)` | Welt-Orientierung (Sensor → Welt). | `dest`: Ziel | `dest` | – |
| `Quaternionf playerOrientation(Quaternionf dest)` | Player-Space-Orientierung relativ zur `recenter()`-Referenz. | `dest`: Ziel | `dest` | – |
| `Vector3f gyroBias(Vector3f dest)` | Geschätzter Gyro-Bias. | `dest`: Ziel | `dest` in rad/s | – |
| `boolean isStationary()` | Ob aktuell Stillstand erkannt ist. | – | `true` bei Stillstand | – |
| `float gravityErrorDeg()` | Winkel zwischen gemessener und geschätzter Schwerkraftrichtung beim letzten Sample. | – | Grad | – |
| `boolean isInitialized()` | Ob die Orientierung initialisiert ist. | – | `true`, sobald eine gültige Beschleunigung verarbeitet oder `reset(Quaternionfc)` aufgerufen wurde | – |
| `static float angleBetweenDeg(Quaternionfc a, Quaternionfc b)` | Winkelabstand zweier Orientierungen. | `a`: erste Orientierung<br>`b`: zweite Orientierung | Winkel in Grad (`0..180`) | – |

## `ImuFusionEstimator.Config`

```text
static final record ImuFusionEstimator.Config
```

Filterparameter.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `beta` | `float` | Basis-Verstärkung des Gradientenschritts |
| `fastGain` | `float` | proportionale Zusatzverstärkung oberhalb der Fehlerschwelle (pro rad) |
| `fastThresholdDeg` | `float` | Fehlerschwelle in Grad, ab der die adaptive Verstärkung greift |
| `stationaryGyro` | `float` | maximale Drehrate (rad/s) für Stillstand |
| `stationaryAccel` | `float` | maximale Abweichung des Beschleunigungsbetrags von 1 g für Stillstand |
| `stationarySamples` | `int` | aufeinanderfolgende Samples bis zur Stillstandserkennung |
| `biasTauFast` | `float` | Zeitkonstante (s) der Bias-Schätzung in der ersten Sekunde Stillstand |
| `biasTauSlow` | `float` | Zeitkonstante (s) der Bias-Schätzung danach |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(float beta, float fastGain, float fastThresholdDeg, float stationaryGyro, float stationaryAccel, int stationarySamples, float biasTauFast, float biasTauSlow)` | – | `beta`<br>`fastGain`<br>`fastThresholdDeg`<br>`stationaryGyro`<br>`stationaryAccel`<br>`stationarySamples`<br>`biasTauFast`<br>`biasTauSlow` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ImuFusionEstimator.Config defaults()` | Standardwerte für Consumer-MEMS-IMUs mit 100–1000 Hz. | – | Konfiguration | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float beta()` | – | – | – | – |
| `float fastGain()` | – | – | – | – |
| `float fastThresholdDeg()` | – | – | – | – |
| `float stationaryGyro()` | – | – | – | – |
| `float stationaryAccel()` | – | – | – | – |
| `int stationarySamples()` | – | – | – | – |
| `float biasTauFast()` | – | – | – | – |
| `float biasTauSlow()` | – | – | – | – |

## `InertialScroller`

```text
final class InertialScroller
```

Schwung-Scrollen für Listen und Galerien mit exponentieller Reibung und elastischem Ende (`#2497`). Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InertialScroller(double scrollMax)` | Erstellt den Scroller. | `scrollMax`: größter Versatz (`>= 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setScrollMax(double max)` | Setzt das Listenende. | `max`: größter Versatz, negative Werte zählen als 0 | – | – |
| `void press(double pointer, double timeSeconds)` | Beginnt eine Berührung und hält die laufende Bewegung an. | `pointer`: Zeigerposition auf der Scrollachse<br>`timeSeconds`: monotone Zeit | – | – |
| `void drag(double pointer, double timeSeconds)` | Zieht die Liste mit; außerhalb der Grenzen nur mit halber Wirkung. | `pointer`: Zeigerposition<br>`timeSeconds`: monotone Zeit | – | – |
| `void release(double timeSeconds)` | Lässt los; die Geschwindigkeit folgt aus den letzten fünf Messpunkten. Wer vor dem Loslassen stillhält, löst keinen Schwung aus. | `timeSeconds`: Zeitpunkt des Loslassens | – | – |
| `void update(double dtSeconds)` | Lässt die Bewegung ausklingen. | `dtSeconds`: vergangene Zeit | – | – |
| `double offset()` | Liefert den Versatz. | – | Versatz, während einer Überdehnung außerhalb `[0, scrollMax]` | – |
| `double velocity()` | Liefert die Geschwindigkeit. | – | Einheiten je Sekunde | – |

## `InMemoryVfsSource`

```text
final class InMemoryVfsSource implements VfsSource
```

Thread-sichere, beschreibbare `VfsSource` im Speicher (`#5424`). Dient als Speicher für Plattformen ohne persistenten Schreibzugriff (Web: IndexedDB-/OPFS-Ersatz) und als Fallback, wenn `PlatformCapabilities` keinen Schreibzugriff meldet (`#5425`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InMemoryVfsSource(String name)` | Erzeugt eine leere Quelle. | `name`: Name für `describe()` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String describe()` | – | – | – | – |
| `boolean exists(String path)` | – | `path` | – | – |
| `byte[] read(String path)` | – | `path` | – | `NoSuchFileException` |
| `List<String> list(String directory)` | – | `directory` | – | – |
| `boolean writable()` | – | – | – | – |
| `void write(String path, byte[] data)` | – | `path`<br>`data` | – | – |
| `boolean delete(String path)` | – | `path` | – | – |

## `InputActionContext`

```text
sealed interface InputActionContext
```

Gemeinsamer Vertrag eines Input-Kontexts im `InputActionStack` (`#2422`): entweder ein gestapeltes `InputActionSet` (Gameplay, UI, Fahrzeug, Dialog …) oder ein additiver `InputActionLayer`, der einzelne Aktionen seines Eltern-Sets überschattet.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Eindeutiger Name des Kontexts. | – | Name | – |
| `int priority()` | Priorität; höhere Werte werden zuerst aufgelöst. | – | Priorität | – |
| `Map<String, List<String>> bindings()` | Aktionen in Deklarationsreihenfolge mit ihren Steuer-IDs (siehe `InputActionStack#key(int)` u. a.). | – | unveränderliche Zuordnung Aktion → Steuer-IDs | – |
| `boolean consumesInput()` | Ob ausgelöste Aktionen ihre Steuerelemente für tiefere Kontexte verbrauchen (Consume-Semantik). | – | `true`, wenn verbraucht wird | – |

## `InputActionLayer`

```text
final record InputActionLayer implements InputActionContext
```

Additiver Input-Layer (z. B. `AimingLayer`), der über einem Eltern-`InputActionSet` liegt und nur die selbst definierten Aktionen überschattet (`#2422`). Alle übrigen Aktionen des Eltern-Sets bleiben aktiv. Ein Layer wirkt nur, solange sein Eltern-Set im `InputActionStack` liegt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | eindeutiger Name |
| `parentSet` | `String` | Name des Eltern-Sets |
| `priority` | `int` | Priorität unter den Layern desselben Sets (höher = weiter oben) |
| `bindings` | `Map<String, List<String>>` | Aktion → Steuer-IDs in Deklarationsreihenfolge |
| `consumesInput` | `boolean` | ob ausgelöste Aktionen ihre Steuerelemente verbrauchen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InputActionLayer(String name, String parentSet, int priority, Map<String, List<String>> bindings, boolean consumesInput)` | Validiert und kopiert die Bindungen defensiv. | `name`: eindeutiger Name<br>`parentSet`: Eltern-Set<br>`priority`: Priorität<br>`bindings`: Aktion → Steuer-IDs<br>`consumesInput`: Consume-Semantik | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static InputActionLayer.Builder builder(String name, String parentSet)` | Startet einen Builder (Priorität 0, verbrauchend). | `name`: Name des Layers<br>`parentSet`: Name des Eltern-Sets | Builder | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String parentSet()` | – | – | – | – |
| `int priority()` | – | – | – | – |
| `Map<String, List<String>> bindings()` | – | – | – | – |
| `boolean consumesInput()` | – | – | – | – |

## `InputActionLayer.Builder`

```text
static final class InputActionLayer.Builder
```

Fluent-Builder für `InputActionLayer`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `InputActionLayer.Builder priority(int value)` | Setzt die Priorität. | `value`: Priorität | dieser Builder | – |
| `InputActionLayer.Builder consumesInput(boolean value)` | Setzt die Consume-Semantik. | `value`: `true`, wenn ausgelöste Aktionen Steuerelemente verbrauchen | dieser Builder | – |
| `InputActionLayer.Builder bind(String action, String... controls)` | Bindet eine Aktion an ein oder mehrere Steuerelemente (weitere Aufrufe ergänzen). | `action`: Aktionsname<br>`controls`: Steuer-IDs | dieser Builder | – |
| `InputActionLayer build()` | Erzeugt den Layer. | – | unveränderlicher Layer | – |

## `InputActionSet`

```text
final record InputActionSet implements InputActionContext
```

Gestapelter Input-Kontext (z. B. `Gameplay`, `UI`, `Vehicle`, `Dialogue`) für den `InputActionStack` (`#2422`). Ein Set ist entweder durchlässig (nicht definierte Aktionen werden an tiefere Sets weitergereicht) oder blockierend (tiefere Sets erhalten nichts mehr, typisch für modale Dialoge).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | eindeutiger Name |
| `priority` | `int` | Priorität (höher = weiter oben; bei Gleichstand gewinnt das zuletzt gepushte Set) |
| `bindings` | `Map<String, List<String>>` | Aktion → Steuer-IDs in Deklarationsreihenfolge |
| `consumesInput` | `boolean` | ob ausgelöste Aktionen ihre Steuerelemente verbrauchen |
| `blocking` | `boolean` | ob tiefere Sets blockiert werden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InputActionSet(String name, int priority, Map<String, List<String>> bindings, boolean consumesInput, boolean blocking)` | Validiert und kopiert die Bindungen defensiv. | `name`: eindeutiger Name<br>`priority`: Priorität<br>`bindings`: Aktion → Steuer-IDs<br>`consumesInput`: Consume-Semantik<br>`blocking`: blockierend | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static InputActionSet.Builder builder(String name)` | Startet einen Builder (Priorität 0, verbrauchend, durchlässig). | `name`: Name des Sets | Builder | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int priority()` | – | – | – | – |
| `Map<String, List<String>> bindings()` | – | – | – | – |
| `boolean consumesInput()` | – | – | – | – |
| `boolean blocking()` | – | – | – | – |

## `InputActionSet.Builder`

```text
static final class InputActionSet.Builder
```

Fluent-Builder für `InputActionSet`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `InputActionSet.Builder priority(int value)` | Setzt die Priorität. | `value`: Priorität | dieser Builder | – |
| `InputActionSet.Builder consumesInput(boolean value)` | Setzt die Consume-Semantik. | `value`: `true`, wenn ausgelöste Aktionen Steuerelemente verbrauchen | dieser Builder | – |
| `InputActionSet.Builder blocking(boolean value)` | Markiert das Set als blockierend. | `value`: `true` für blockierend | dieser Builder | – |
| `InputActionSet.Builder bind(String action, String... controls)` | Bindet eine Aktion an ein oder mehrere Steuerelemente (weitere Aufrufe ergänzen). | `action`: Aktionsname<br>`controls`: Steuer-IDs | dieser Builder | – |
| `InputActionSet build()` | Erzeugt das Set. | – | unveränderliches Set | – |

## `InputActionStack`

```text
final class InputActionStack
```

Hierarchische Action-Set- und Layer-Stack-Engine (`#2422`). Auflösung pro Frame (`resolve(ControlReader)`), deterministisch und unabhängig von Hash-Reihenfolgen: • Sets werden nach Priorität absteigend sortiert, bei Gleichstand gewinnt das später gepushte Set. • Direkt über jedem Set liegen seine aktiven `InputActionLayer` (Priorität absteigend, bei Gleichstand der später aktivierte zuerst). • Die Kontexte werden von oben nach unten durchlaufen. Die erste Definition einer Aktion besitzt sie (Überschattung); tiefere Definitionen derselben Aktion werden ignoriert, alle anderen Aktionen werden weitergereicht. • Löst eine Aktion eines verbrauchenden Kontexts aus, sind ihre betätigten Steuerelemente für alle tieferen Kontexte verbraucht (Consume-Semantik), z. B. Bestätigen im UI vs. Springen im Gameplay. • Ein blockierendes Set beendet die Auflösung nach sich selbst. Steuer-IDs sind Zeichenketten der Form `key:<glfw>`, `mouse:<glfw>`, `pad:<glfw>`, `axis:<glfw>`, `axis+:<glfw>` bzw. `axis-:<glfw>` (nur positive/negative Halbachse) oder beliebige virtuelle IDs, die ein eigener `ControlReader` beantwortet.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_ACTIVATION_THRESHOLD` | `float` | `0.25` | Standard-Schwelle, ab der ein Steuerwert eine Aktion auslöst. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InputActionStack()` | Erzeugt einen leeren Stack mit `DEFAULT_ACTIVATION_THRESHOLD`. | – | – |
| `InputActionStack(float activationThreshold)` | Erzeugt einen leeren Stack. | `activationThreshold`: Schwelle in `(0, 1]` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String key(int glfwKey)` | Steuer-ID einer GLFW-Taste. | `glfwKey`: GLFW-Tastencode | Steuer-ID | – |
| `static String mouseButton(int glfwButton)` | Steuer-ID einer GLFW-Maustaste. | `glfwButton`: GLFW-Maustaste | Steuer-ID | – |
| `static String gamepadButton(int glfwButton)` | Steuer-ID einer Gamepad-Taste des aktiven Gamepads. | `glfwButton`: GLFW-Gamepad-Taste | Steuer-ID | – |
| `static String gamepadAxis(int glfwAxis)` | Steuer-ID einer vollen Gamepad-Achse (`-1..1`). | `glfwAxis`: GLFW-Gamepad-Achse | Steuer-ID | – |
| `void pushSet(InputActionSet set)` | Pusht ein Set (Namen müssen im Stack eindeutig sein). | `set`: Set | – | `IllegalStateException`: wenn ein Set gleichen Namens bereits liegt |
| `InputActionSet popSet()` | Entfernt das zuletzt gepushte Set. | – | entferntes Set | `IllegalStateException`: wenn der Stack leer ist |
| `boolean removeSet(String name)` | Entfernt ein Set per Namen. | `name`: Set-Name | `true`, wenn entfernt | – |
| `void enableLayer(InputActionLayer layer)` | Aktiviert einen Layer (ein bereits aktiver Layer gleichen Namens wird ersetzt und rückt nach oben). | `layer`: Layer | – | – |
| `boolean disableLayer(String name)` | Deaktiviert einen Layer. | `name`: Layer-Name | `true`, wenn er aktiv war | – |
| `boolean isLayerEnabled(String name)` | Ob ein Layer aktiv ist. | `name`: Layer-Name | `true`, wenn aktiv | – |
| `List<InputActionContext> effectiveContexts()` | Wirksame Kontexte von oben nach unten (Layer ohne liegendes Eltern-Set entfallen; nach einem blockierenden Set wird abgeschnitten). | – | Kontexte in Auflösungsreihenfolge | – |
| `InputActionStack.Resolution resolve(InputActionStack.ControlReader reader)` | Löst alle Aktionen für den aktuellen Frame auf und aktualisiert die Flanken-Erkennung. | `reader`: Steuerwerte dieses Frames | Auflösung | – |
| `void assignCategory(String action, String category)` | Ordnet eine Aktion einer sperrbaren Gruppe zu, z. B. `"movement"` (`#2490`). | `action`: Aktion<br>`category`: Gruppe | – | – |
| `void lock(String category)` | Sperrt eine Gruppe, etwa während einer Zwischensequenz; andere Aktionen bleiben aktiv. | `category`: Gruppe | – | – |
| `void unlock(String category)` | Hebt die Sperre einer Gruppe auf. | `category`: Gruppe | – | – |
| `boolean isLocked(String category)` | Gibt an, ob eine Gruppe gesperrt ist. | `category`: Gruppe | `true`, wenn gesperrt | – |
| `boolean closeSet(String name, InputActionStack.ControlReader reader)` | Schließt ein Set (etwa ein Menü): seine Steuerelemente zählen erst wieder, nachdem sie losgelassen wurden, damit der Druck nicht ins Spiel durchschlägt (`#2480`). | `name`: Name des Sets<br>`reader`: Eingabewerte beim Schließen; nur jetzt Gehaltenes wird gesperrt | `true`, wenn das Set im Stack war | – |
| `int setCount()` | Anzahl gepushter Sets. | – | Anzahl | – |

## `InputActionStack.ControlReader`

```text
static interface InputActionStack.ControlReader
```

Liefert den aktuellen Wert eines Steuerelements (`0` = unbetätigt, digital `1`, analog `-1..1`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float value(String controlId)` | Wert eines Steuerelements. | `controlId`: Steuer-ID | aktueller Wert | – |
| `static InputActionStack.ControlReader of(Map<String, Float> values)` | Reader über einer festen Zuordnung (fehlende IDs = 0). | `values`: Steuer-ID → Wert | Reader | – |
| `static InputActionStack.ControlReader of(InputManager input)` | Reader über dem `InputManager` (Tastatur, Maus, aktives Gamepad). | `input`: Input-Manager | Reader | – |

## `InputActionStack.Resolution`

```text
static final record InputActionStack.Resolution
```

Ergebnis einer Auflösung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `actions` | `Map<String, InputActionStack.ResolvedAction>` | Aktionen in Auflösungsreihenfolge |
| `contextOrder` | `List<String>` | durchlaufene Kontexte von oben nach unten |
| `consumedControls` | `Set<String>` | in diesem Frame verbrauchte Steuer-IDs |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Resolution(Map<String, InputActionStack.ResolvedAction> actions, List<String> contextOrder, Set<String> consumedControls)` | Kopiert die Bestandteile unveränderlich. | `actions`: Aktionen<br>`contextOrder`: Kontexte<br>`consumedControls`: verbrauchte Steuer-IDs | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isActive(String action)` | Ob die Aktion aktiv ist. | `action`: Aktionsname | `true`, wenn aktiv | – |
| `boolean justPressed(String action)` | Ob die Aktion in diesem Frame aktiv wurde. | `action`: Aktionsname | `true`, wenn gerade gedrückt | – |
| `float value(String action)` | Wert der Aktion (0, wenn nicht definiert). | `action`: Aktionsname | Wert | – |
| `String owner(String action)` | Besitzender Kontext der Aktion oder `null`, wenn keine Ebene sie definiert bzw. sie blockiert ist. | `action`: Aktionsname | Kontextname oder `null` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, InputActionStack.ResolvedAction> actions()` | – | – | – | – |
| `List<String> contextOrder()` | – | – | – | – |
| `Set<String> consumedControls()` | – | – | – | – |

## `InputActionStack.ResolvedAction`

```text
static final record InputActionStack.ResolvedAction
```

Aufgelöster Zustand einer Aktion in einem Frame.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `action` | `String` | Aktionsname |
| `owner` | `String` | Name des besitzenden Kontexts |
| `value` | `float` | stärkster nicht verbrauchter Steuerwert (vorzeichenbehaftet) |
| `active` | `boolean` | ob die Aktivierungsschwelle überschritten ist |
| `justPressed` | `boolean` | ob die Aktion in diesem Frame aktiv wurde |
| `justReleased` | `boolean` | ob die Aktion in diesem Frame inaktiv wurde |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ResolvedAction(String action, String owner, float value, boolean active, boolean justPressed, boolean justReleased)` | – | `action`<br>`owner`<br>`value`<br>`active`<br>`justPressed`<br>`justReleased` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String action()` | – | – | – | – |
| `String owner()` | – | – | – | – |
| `float value()` | – | – | – | – |
| `boolean active()` | – | – | – | – |
| `boolean justPressed()` | – | – | – | – |
| `boolean justReleased()` | – | – | – | – |

## `InputDeviceAndAccessibilityServices`

```text
final class InputDeviceAndAccessibilityServices
```

Input device buffering, UI key-repeat timing, touch/pen gestures, one-hand accessibility profiles, physical keyboard scancode layout mapping, OS shortcut translation, gamepad hardware profiles, cursor/focus lifecycle management, and clipboard abstraction (`#0601`, `#0604`–`#0615`, `#0619`, `#0620`, `#0623`, `#0627`, `#0630`–`#0632`, `#0635`, `#0640`, `#0644`, `#0646`, `#0647`, `#0660`, `#0662`, `#0668`, `#0669`, `#0671`, `#0672`, `#0674`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static InputDeviceAndAccessibilityServices.StickVector scaleCameraLook(double deltaX, double deltaY, float sensitivity, boolean invertY, double dtSeconds)` | Scales pointer/look deltas in a frame-rate independent manner with Y-invert preference (`#0622`, `#0623`). | `deltaX`: horizontal movement or stick rate<br>`deltaY`: vertical movement or stick rate<br>`sensitivity`: user sensitivity multiplier clamped to `[0.2, 3.0]`<br>`invertY`: invert Y flag<br>`dtSeconds`: frame delta time in seconds | scaled `StickVector` | – |
| `static List<InputManager.TimestampedInputEvent> snapshotEvents(InputManager input)` | Returns immutable view list of recent sub-frame events from `input` safely for tooling tests. | `input`: source `InputManager` | list of `InputManager.TimestampedInputEvent` | – |

## `InputDeviceAndAccessibilityServices.AccessibilityHoldController`

```text
static final class InputDeviceAndAccessibilityServices.AccessibilityHoldController
```

Handles accessibility hold-vs-mash, toggle-vs-hold skip/sprint, 0.7 s hold-to-confirm bars, 300 ms gamepad skip delay, and hold-key paced auto-advance (`#0609`, `#0627`, `#0630`, `#0660`, `#0668`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AccessibilityHoldController()` | Creates an `AccessibilityHoldController`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double updateMashOrHold(boolean simplifyHoldInputs, boolean isHeld, boolean justPressed, double dtSeconds)` | Updates QTE/mash progress under either normal rapid tapping or accessibility hold (`#0609`). | `simplifyHoldInputs`: preference flag replacing mashing with hold<br>`isHeld`: whether action button is currently held<br>`justPressed`: whether action button transitioned to pressed this frame<br>`dtSeconds`: frame delta seconds | normalized completion progress in `[0.0, 1.0]` | – |
| `boolean updateSkipState(boolean toggleMode, boolean held, boolean justPressed)` | Evaluates hold-vs-toggle skip state (`#0603`, `#0627`). | `toggleMode`: whether toggle mode is active in preferences<br>`held`: whether skip key/bumper is held<br>`justPressed`: whether skip key/bumper was pressed this frame | `true` while skip mode is active | – |
| `boolean updateGamepadSkipWithDelay(boolean triggerHeld, double dtSeconds)` | Evaluates gamepad skip activation with a mandatory 300 ms hold threshold (`#0660`). | `triggerHeld`: whether gamepad skip trigger/bumper is held<br>`dtSeconds`: frame delta seconds | `true` only after held for `>= 0.300 s` | – |
| `boolean updateHoldToConfirm(boolean held, double dtSeconds)` | Updates destructive action confirmation hold bar (0.7 s required; cancels cleanly on early release) (`#0630`). | `held`: whether confirm button is held<br>`dtSeconds`: frame delta seconds | `true` only at the frame hold reaches 100% | – |
| `double getHoldConfirmProgress()` | Returns current normalized hold-to-confirm bar progress in `[0, 1]`. | – | progress fraction | – |
| `boolean updateHoldKeyAutoAdvance(boolean held, int wordCount, double wordsPerSec, double dtSeconds)` | Advances accessible paced auto-advance while Advance key is held, paced by word count (`#0668`). | `held`: whether Space/mouse hold auto-advance is active<br>`wordCount`: word count of visible line<br>`wordsPerSec`: configured reading pace (e.g. `4.0`)<br>`dtSeconds`: frame delta seconds | `true` when reading interval elapses and dialogue should advance once | – |

## `InputDeviceAndAccessibilityServices.ActionInputBuffer`

```text
static final class InputDeviceAndAccessibilityServices.ActionInputBuffer
```

Action buffering queue retaining recent jump/menu button presses for 120 ms so inputs pressed right before landing or screen activation trigger cleanly (`#0604`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_BUFFER_WINDOW_SECONDS` | `double` | `0.12` | Default action buffer lifetime (120 ms). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ActionInputBuffer()` | Creates an `ActionInputBuffer` with the default 120 ms window. | – | – |
| `ActionInputBuffer(double bufferWindowSeconds)` | Creates an `ActionInputBuffer` with custom retention duration. | `bufferWindowSeconds`: positive buffer window in seconds | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void enqueue(String action)` | Enqueues `action` with full buffer lifetime. | `action`: action identifier (e.g. `"jump"`, `"confirm"`) | – | – |
| `void update(double dtSeconds)` | Advances timers by `dtSeconds` and expires elapsed actions. | `dtSeconds`: delta time in seconds | – | – |
| `boolean consume(String action)` | Consumes `action` immediately when present in the active buffer window. | `action`: action identifier | `true` if buffered action was consumed | – |

## `InputDeviceAndAccessibilityServices.ClipboardBridge`

```text
static interface InputDeviceAndAccessibilityServices.ClipboardBridge
```

Platform clipboard abstraction without `I`-prefix supporting native GLFW or headless RAM mocks (`#0669`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String getClipboardString()` | Reads current clipboard UTF-8 string. | – | clipboard text (never null; empty if blank) | – |
| `void setClipboardString(String text)` | Writes UTF-8 string into clipboard. | `text`: clipboard content | – | – |

## `InputDeviceAndAccessibilityServices.ControllerGlyphStyle`

```text
static final enum InputDeviceAndAccessibilityServices.ControllerGlyphStyle
```

Controller family glyph sets auto-detected from USB VID/PID or device names (`#0672`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `XBOX` | Microsoft Xbox buttons (A/B/X/Y). |
| `PLAYSTATION` | Sony DualSense/DualShock PlayStation buttons (Cross/Circle/Square/Triangle). |
| `NINTENDO` | Nintendo Switch Pro buttons (B/A/Y/X). |
| `GENERIC_ABXY` | Generic ABXY fallback. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static InputDeviceAndAccessibilityServices.ControllerGlyphStyle[] values()` | – | – | – | – |
| `static InputDeviceAndAccessibilityServices.ControllerGlyphStyle valueOf(String name)` | – | `name` | – | – |

## `InputDeviceAndAccessibilityServices.CursorAndFocusPolicy`

```text
static final class InputDeviceAndAccessibilityServices.CursorAndFocusPolicy
```

Manages HiDPI retina letterbox coordinates, idle cursor auto-hide on gamepad, 3D cursor lock &amp; guaranteed shutdown unlock, mouse hover takeover suppression, window focus cleanup, fullscreen geometry restore, and dual-window focus requests (`#0613`–`#0615`, `#0631`, `#0632`, `#0635`, `#0662`, `#0674`, `#0678`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CursorAndFocusPolicy()` | Creates a `CursorAndFocusPolicy`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean updateCursorAutoHide(boolean hideCursorOnGamepad, double mouseDeltaPx, boolean gamepadUsed, double dtSeconds)` | Updates cursor visibility: hides cursor after 2 s without mouse motion when using gamepad, and reveals immediately once cursor delta exceeds 4 px (`#0614`). | `hideCursorOnGamepad`: preference toggle<br>`mouseDeltaPx`: cursor movement distance in logical px this frame<br>`gamepadUsed`: whether gamepad input occurred recently<br>`dtSeconds`: frame delta time | `true` if OS cursor should be hidden | – |
| `static boolean shouldMouseHoverTakeFocus(double mouseDeltaPx)` | Evaluates whether mouse hover may hijack keyboard focus (only when mouse intentionally moves over a widget, never when idle) (`#0635`). | `mouseDeltaPx`: mouse movement in pixels this frame | `true` if mouse cursor should take widget focus | – |
| `boolean updateRelativeMouseLock(boolean inWasd3dMode, boolean pauseOrMenuOpen)` | Configures relative 3D pointer lock, releasing immediately when menus/pause are open (`#0615`). | `inWasd3dMode`: whether 3D exploration mode is active<br>`pauseOrMenuOpen`: whether pause/escape modal is open | `true` if cursor should be disabled/locked (`GLFW_CURSOR_DISABLED`) | – |
| `void forceReleaseCursor()` | Guaranteed `finally`-safe release restoring normal visible OS cursor mode (`#0674`). | – | – | – |
| `boolean isRelativeMouseLocked()` | Returns whether relative 3D cursor lock is currently active. | – | `true` if locked | – |
| `Optional<InputDeviceAndAccessibilityServices.CursorAndFocusPolicy.WindowBounds> toggleFullscreen(InputDeviceAndAccessibilityServices.CursorAndFocusPolicy.WindowBounds currentBounds)` | Toggles fullscreen state while preserving windowed position and size for restore (`#0662`). | `currentBounds`: current window bounds when transitioning out of windowed mode | target `WindowBounds` when returning to windowed mode, or empty when entering fullscreen | – |
| `boolean isFullscreen()` | Returns whether fullscreen mode is currently active. | – | `true` if fullscreen | – |

## `InputDeviceAndAccessibilityServices.CursorAndFocusPolicy.WindowBounds`

```text
static final record InputDeviceAndAccessibilityServices.CursorAndFocusPolicy.WindowBounds
```

Saved windowed rectangle for clean F11/Alt+Enter fullscreen restoration (`#0662`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `int` | window X position |
| `y` | `int` | window Y position |
| `width` | `int` | window width in pixels |
| `height` | `int` | window height in pixels |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WindowBounds(int x, int y, int width, int height)` | – | `x`<br>`y`<br>`width`<br>`height` | – |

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

## `InputDeviceAndAccessibilityServices.GamepadDeviceProfiles`

```text
static final class InputDeviceAndAccessibilityServices.GamepadDeviceProfiles
```

SDL\_GameControllerDB mapping registry, proportional left-stick WASD vector scaling, trigger normalization `[-1..1] -> [0..1]`, D-Pad/Stick same-frame edge debouncing, controller glyph detection, disconnect auto-pause, and clamped haptics (`#0601`, `#0610`, `#0620`, `#0640`, `#0646`, `#0647`, `#0672`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GamepadDeviceProfiles()` | Creates a `GamepadDeviceProfiles` manager. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int loadSdlMappings(String dbText)` | Parses and registers SDL\_GameControllerDB lines (`#0610`). | `dbText`: text containing comma-separated SDL controller mapping lines | count of parsed controller mappings | – |
| `Optional<InputDeviceAndAccessibilityServices.GamepadDeviceProfiles.SdlControllerMapping> findByGuid(String guid)` | Looks up a loaded SDL controller mapping by GUID. | `guid`: controller GUID | matching `SdlControllerMapping` if present | – |
| `static InputDeviceAndAccessibilityServices.StickVector readProportionalLeftStick(InputManager input)` | Computes proportional WASD velocity vector from GLFW left analog stick respecting radial deadzone (`#0601`). | `input`: input manager | `StickVector` scaled linearly in `[0, 1]` magnitude (0.5 stick -&gt; 0.5 speed) | – |
| `static float normalizeTrigger(float rawTriggerAxis)` | Normalizes GLFW analog trigger axis from `[-1.0, 1.0]` into `[0.0, 1.0]` (`#0640`). | `rawTriggerAxis`: GLFW axis reading (`-1` unpressed, `+1` fully pressed) | normalized trigger travel in `[0.0, 1.0]` | – |
| `static InputDeviceAndAccessibilityServices.ControllerGlyphStyle detectGlyphStyle(int vendorId, int productId, String deviceName)` | Detects controller glyph style using standard USB Vendor/Product IDs or device name (`#0672`). | `vendorId`: USB vendor ID (e.g. `0x054C` Sony, `0x045E` Microsoft, `0x057E` Nintendo)<br>`productId`: USB product ID<br>`deviceName`: optional device name fallback | detected `ControllerGlyphStyle` | – |
| `static boolean shouldAutoPauseOnDisconnect(boolean wasGamepadActiveBefore, boolean isGamepadConnectedNow, boolean inActionOrWasdScene)` | Evaluates whether active gameplay/WASD should auto-pause upon controller disconnect (`#0646`). | `wasGamepadActiveBefore`: previous frame gamepad active status<br>`isGamepadConnectedNow`: current frame gamepad active status<br>`inActionOrWasdScene`: whether an interactive arena or timed scene is running | `true` if pause should activate immediately | – |
| `boolean pollCombinedDirectionEdge(boolean dpadDown, boolean stickActive, int dirIndex)` | Combines simultaneous D-Pad and left-stick navigation inputs with edge debouncing so pressing both in the same frame triggers at most ONE navigation step (`#0647`). | `dpadDown`: D-pad button state<br>`stickActive`: analog stick past threshold<br>`dirIndex`: 0=UP, 1=DOWN, 2=LEFT, 3=RIGHT | `true` on rising edge only | – |

## `InputDeviceAndAccessibilityServices.GamepadDeviceProfiles.SdlControllerMapping`

```text
static final record InputDeviceAndAccessibilityServices.GamepadDeviceProfiles.SdlControllerMapping
```

Parsed SDL GameControllerDB entry (`#0610`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `guid` | `String` | controller GUID string |
| `name` | `String` | device display name |
| `rawLine` | `String` | normalized SDL mapping line |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SdlControllerMapping(String guid, String name, String rawLine)` | – | `guid`<br>`name`<br>`rawLine` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String guid()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `String rawLine()` | – | – | – | – |

## `InputDeviceAndAccessibilityServices.InMemoryClipboardBridge`

```text
static final class InputDeviceAndAccessibilityServices.InMemoryClipboardBridge implements InputDeviceAndAccessibilityServices.ClipboardBridge
```

Pure-RAM `ClipboardBridge` for deterministic headless tests (`#0669`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InMemoryClipboardBridge()` | Creates an empty `InMemoryClipboardBridge`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String getClipboardString()` | – | – | – | – |
| `void setClipboardString(String text)` | – | `text` | – | – |

## `InputDeviceAndAccessibilityServices.KeyboardLayoutScancodeMapper`

```text
static final class InputDeviceAndAccessibilityServices.KeyboardLayoutScancodeMapper
```

Scancode-aware logical keyboard layout profiles mapping physical WASD positions across QWERTY, QWERTZ, AZERTY (`ZQSD`), and DVORAK (`,AOE`) (`#0611`) plus platform shortcuts (`#0619`, `#0644`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `KeyboardLayoutScancodeMapper()` | Creates a `KeyboardLayoutScancodeMapper`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Map<String, Integer> resolveDirectionalKeys(InputDeviceAndAccessibilityServices.KeyboardLayoutScancodeMapper.Layout layout)` | Returns default movement keys (up, left, down, right) for the given keyboard layout (`#0611`). | `layout`: target keyboard layout | immutable map of `"up"`, `"left"`, `"down"`, `"right"` to GLFW key codes | – |
| `static boolean isPlatformCommandDown(InputManager input, String osName)` | Checks whether the platform Studio command modifier (`Ctrl` or macOS `Super/Cmd`) is active (`#0619`). | `input`: input manager<br>`osName`: operating system name (`System.getProperty("os.name")`) | `true` if platform command modifier is pressed | – |
| `static boolean isStickyKeyFriendly(int binding, boolean requiresSimultaneousChord)` | Verifies sticky-key friendliness: gameplay action lists stay single-key without forced chords (`#0644`). | `binding`: action key code<br>`requiresSimultaneousChord`: whether caller wants a simultaneous multi-key chord | `true` when compliant with single-key sticky-key accessibility | – |

## `InputDeviceAndAccessibilityServices.KeyboardLayoutScancodeMapper.Layout`

```text
static final enum InputDeviceAndAccessibilityServices.KeyboardLayoutScancodeMapper.Layout
```

Supported physical layout presets.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `QWERTY` | Standard US QWERTY layout. |
| `QWERTZ` | German QWERTZ layout. |
| `AZERTY` | French AZERTY layout (ZQSD). |
| `DVORAK` | Dvorak layout (,AOE). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static InputDeviceAndAccessibilityServices.KeyboardLayoutScancodeMapper.Layout[] values()` | – | – | – | – |
| `static InputDeviceAndAccessibilityServices.KeyboardLayoutScancodeMapper.Layout valueOf(String name)` | – | `name` | – | – |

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

## `InputFairnessGuard`

```text
final class InputFairnessGuard
```

Regelsatz für Speedrun- und Turniermodus (`#2510`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InputFairnessGuard(InputFairnessGuard.TournamentRuleset ruleset)` | Aktiviert einen Regelsatz. | `ruleset`: Regelsatz | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean allows(VirtualActionSource source)` | Gibt an, ob eine virtuelle Quelle angemeldet werden darf. | `source`: Quelle | `false` für Makros, wenn der Regelsatz sie verbietet | – |
| `boolean turboAllowed()` | Gibt an, ob Turbo-Wiederholung erlaubt ist. | – | Regelwert | – |
| `SimultaneousOppositeCardinalFilter.Mode socdMode(SimultaneousOppositeCardinalFilter.Mode requested)` | Ersetzt einen verbotenen SOCD-Modus. | `requested`: gewünschter Modus | der Modus oder `NEUTRAL` | – |
| `void writeHeader(InputReplayStream replay)` | Schreibt den Regel-Hash an den Anfang eines Replays. | `replay`: noch leeres Replay | – | – |

## `InputFairnessGuard.TournamentRuleset`

```text
static final record InputFairnessGuard.TournamentRuleset
```

Was im Turnier erlaubt ist.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name des Regelsatzes |
| `allowMacros` | `boolean` | Makros erlaubt |
| `allowTurbo` | `boolean` | Turbo-Wiederholung erlaubt |
| `allowUpPriority` | `boolean` | SOCD „Oben gewinnt“ erlaubt |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `STRICT` | `InputFairnessGuard.TournamentRuleset` | – | Alles gesperrt. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TournamentRuleset(String name, boolean allowMacros, boolean allowTurbo, boolean allowUpPriority)` | Prüft den Namen. | `name`<br>`allowMacros`<br>`allowTurbo`<br>`allowUpPriority` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long hash()` | Fingerabdruck für das Replay. | – | CRC32 über Name und Schalter | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `boolean allowMacros()` | – | – | – | – |
| `boolean allowTurbo()` | – | – | – | – |
| `boolean allowUpPriority()` | – | – | – | – |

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

## `InputFuzzer`

```text
final class InputFuzzer
```

Headless-Fuzzer (`#2507`): deterministische Folgen aus Tasten, Akkorden, Fokusverlust und Trennen des Controllers. Nach jedem Tick wird geprüft, ob der `InputManager` eine Taste meldet, die nicht gehalten wird.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InputFuzzer(InputManager input, long seed)` | Erzeugt die Instanz. | `input`: geprüfter Eingabezustand<br>`seed`: Startwert der Folge | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `InputFuzzer.Report run(int ticks, Runnable system)` | Liefert: Bericht; der Lauf bricht nach der ersten Ausnahme ab. | `ticks`: Anzahl Ticks<br>`system`: Aufruf des geprüften Systems in jedem Tick | Bericht; der Lauf bricht nach der ersten Ausnahme ab | – |

## `InputFuzzer.Report`

```text
static final record InputFuzzer.Report
```

Ergebnis eines Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `ticks` | `int` | ausgeführte Ticks |
| `stuck` | `List<String>` | Ticks mit klemmender Taste |
| `failures` | `List<String>` | ungefangene Ausnahmen des geprüften Systems |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(int ticks, List<String> stuck, List<String> failures)` | – | `ticks`<br>`stuck`<br>`failures` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int ticks()` | – | – | – | – |
| `List<String> stuck()` | – | – | – | – |
| `List<String> failures()` | – | – | – | – |

## `InputJitterSimulator`

```text
final class InputJitterSimulator
```

Deterministische Frame-Dauern mit Poll-Jitter und Rucklern für Headless-Tests (`#2555`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InputJitterSimulator(long seed, double frameSeconds, double jitterSeconds, double spikeSeconds, double spikeChance)` | Erzeugt die Instanz. | `seed`: Startwert<br>`frameSeconds`: normale Frame-Dauer<br>`jitterSeconds`: größte Abweichung nach oben oder unten, kleiner als die Frame-Dauer<br>`spikeSeconds`: Dauer eines Ruckler-Frames<br>`spikeChance`: Anteil der Ruckler in `[0, 1]` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double nextFrameSeconds()` | Liefert: Dauer des nächsten Frames in Sekunden. | – | Dauer des nächsten Frames in Sekunden | – |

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
| `boolean isWindowFocused()` | Ob das Fenster den Fokus hat (`#2000`). | – | `true` mit Fokus | – |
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
| `void setStickOuterThreshold(float threshold)` | Ausschlag, ab dem ein Stick als voll gilt (`#2458`). | `threshold`: `(0.0, 1.0]` | – | – |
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

## `InputProfile`

```text
final record InputProfile
```

Portables Spielerprofil (`.vprofile.json`, Version v2) für Belegungen, Deadzones, Trigger, Touch-Layout und Barrierefreiheit (`#2479`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `version` | `String` | Schema-Version, immer `"v2"` |
| `bindings` | `Map<String, Integer>` | Aktion auf Tastencode |
| `deadzone` | `float` | Stick-Deadzone |
| `triggerPoint` | `float` | digitaler Auslösepunkt der Trigger |
| `stickCurve` | `String` | Name einer `StickCurveProfile.Type` |
| `touchLayout` | `String` | Name des Touch-Layouts |
| `accessibility` | `Map<String, Boolean>` | Schalter der Barrierefreiheit |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `VERSION` | `String` | `"v2"` | Unterstützte Version. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InputProfile(String version, Map<String, Integer> bindings, float deadzone, float triggerPoint, String stickCurve, String touchLayout, Map<String, Boolean> accessibility)` | Kopiert die Abbildungen. | `version`<br>`bindings`<br>`deadzone`<br>`triggerPoint`<br>`stickCurve`<br>`touchLayout`<br>`accessibility` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toJson()` | Exportiert das Profil. | – | JSON-Text | – |
| `InputProfile importJson(String json)` | Legt ein importiertes Profil über dieses: nur bekannte, vorhandene Felder ersetzen den bisherigen Wert. | `json`: Inhalt einer `.vprofile.json` | neues Profil | `IllegalArgumentException`: bei ungültigem JSON oder anderer Version |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String version()` | – | – | – | – |
| `Map<String, Integer> bindings()` | – | – | – | – |
| `float deadzone()` | – | – | – | – |
| `float triggerPoint()` | – | – | – | – |
| `String stickCurve()` | – | – | – | – |
| `String touchLayout()` | – | – | – | – |
| `Map<String, Boolean> accessibility()` | – | – | – | – |

## `InputProfileSlots`

```text
final class InputProfileSlots
```

Feste Plätze für Eingabeprofile (`#2587`): Die Wahl wendet Totzonen, Kurven und Belegung sofort an.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InputProfileSlots(Consumer<InputProfile> apply)` | Erzeugt die Instanz. | `apply`: übernimmt ein Profil in die laufende Eingabe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void store(int slot, InputProfile profile)` | Speichert ein Profil. | `slot`: Platz ab 1<br>`profile`: Profil | – | – |
| `boolean select(int slot)` | Wählt einen Platz. | `slot`: Platz ab 1 | `false`, wenn er leer ist | – |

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
| `RULESET` | Fingerabdruck des Turnier-Regelsatzes (`#2510`). |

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

## `InputStreamCompressor`

```text
final class InputStreamCompressor
```

Packt Eingabe-Frames verlustfrei (`#2494`): unveränderte Frames als Lauflänge, danach Deflate. Zstd wird nicht verwendet, weil dafür eine neue Bibliothek nötig wäre.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] compress(List<InputFrameSnapshot> frames)` | Packt aufeinanderfolgende Frames. | `frames`: Frames mit lückenlos steigendem Tick | komprimierte Bytes | – |
| `static List<InputFrameSnapshot> decompress(byte[] data)` | Entpackt Frames. | `data`: Ergebnis von `compress(List)` | Frames | – |

## `InputTiming`

```text
final class InputTiming
```

Eingabe-Zeitschwellen des Spielers (`#1996`). `0` heißt: nicht eingestellt, es gilt der Standard des jeweiligen Widgets bzw. des Betriebssystems. Prozessweit, damit eine Änderung sofort in allen Gesten wirkt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void apply(int doubleClick, int delay, int rate, int longPress)` | Übernimmt die Einstellungen. | `doubleClick`: Doppelklick-Fenster in ms<br>`delay`: Verzögerung der Tastenwiederholung in ms<br>`rate`: Wiederholungen je Sekunde<br>`longPress`: Long-Press-Dauer in ms | – | – |
| `static long doubleClickNanos(long standardNanos)` | Doppelklick-Fenster. | `standardNanos`: Standard des Aufrufers | Fenster in Nanosekunden | – |
| `static double longPressSeconds(double standardSeconds)` | Haltedauer für Long-Press-Gesten. | `standardSeconds`: Standard des Aufrufers | Sekunden | – |
| `static boolean ownsKeyRepeat()` | Ob die Engine die Tastenwiederholung selbst erzeugt und die des Betriebssystems verwirft. | – | `true`, sobald Verzögerung oder Rate eingestellt ist | – |
| `static double repeatDelaySeconds()` | Verzögerung bis zur ersten Wiederholung. | – | Sekunden, Standard `0.5` | – |
| `static double repeatIntervalSeconds()` | Abstand zwischen Wiederholungen. | – | Sekunden, Standard `1/30` | – |

## `InputUsageStats`

```text
final class InputUsageStats
```

Zählt Aktivierungen je Aktion einer Testsitzung (`#2568`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InputUsageStats()` | Erzeugt die leere Statistik. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void activated(String actionId)` | Zählt eine Aktivierung. | `actionId`: Aktion | – | – |
| `List<String> topLines()` | Liefert die häufigsten fünf als Zeilen für das Overlay. | – | etwa `"jump 12"`, häufigste zuerst | – |
| `String toCsv()` | Liefert den Export. | – | CSV mit allen Aktionen | – |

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
